package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftOrderService;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.DraftSelection;
import io.github.some_example_name.model.IncomingTradeOfferService;
import io.github.some_example_name.model.LeagueExpansionService;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.ScoutTarget;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Noite do Draft: as escolhas saem uma a uma, e a tela para quando chega a vez do usuário. */
public class DraftScreen implements Screen {
    /** Intervalo entre as escolhas dos outros clubes, para dar tempo de ler cada anúncio. */
    private static final float PICK_INTERVAL = 1.1f;
    private static final int[] IDEAL_DEPTH = {2, 7, 7, 6};

    private final Main game;
    private final Club club;
    private final DraftScoutManager scout;
    private final Stage stage;
    private final Map<String, Texture> textures = new HashMap<>();
    private List<DraftPick> picks;
    private Player selected;
    private String filter = "TODOS";
    private boolean paused;

    public DraftScreen(Main game, Club club, DraftScoutManager scout) {
        this.game = game;
        this.club = club;
        this.scout = scout;
        stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() {
        if (LeagueExpansionService.isPending(game.league)) { game.setScreen(new OffSeasonScreen(game, club)); return; }
        Gdx.input.setInputProcessor(stage);
        refresh();
    }

    /** Prospectos na ordem do big board, que dá o número de cada um. */
    private List<Player> board = new ArrayList<>();
    private final TableSort<Player> sort = new TableSort<Player>()
        .column("#", Comparator.comparingInt((Player player) -> board.indexOf(player)))
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("POS", TableSort.POSITION)
        .column("IDADE", Comparator.comparingInt(Player::getAge))
        .column("OVR", Comparator.comparingDouble((Player player) -> TableSort.shownRating(displayOvr(player, target(player)))))
        .column("POT", Comparator.comparingDouble((Player player) -> TableSort.shownRating(displayPot(player, target(player)))))
        .column("SCOUT", Comparator.comparingDouble(this::knowledge))
        .column("ENCAIXE", Comparator.comparingInt(this::need))
        .column("PROJEÇÃO", Comparator.comparing(this::projection))
        .startWith("#", true);

    // ---------------------------------------------------------------- roteiro

    private void refresh() {
        if (game.league.isDraftFinalized()) { game.setScreen(new DraftSummaryScreen(game, club)); return; }
        // Com as animações reduzidas não há o que assistir: vai direto à próxima decisão.
        if (!Motion.isEnabled()) advanceAiPicks(Integer.MAX_VALUE);
        picks = DraftOrderService.getCurrentDraftOrder(game.league, game.league.getCurrentSeason() + 1);
        List<Player> available = available();
        if (selected == null || !available.contains(selected)) selected = available.isEmpty() ? null : available.get(0);
        DraftPick current = currentPick();
        if (current == null) {
            for (Player player : available) player.transferTo(null);
            game.freeAgencyService.addUndraftedFreeAgents(available);
            game.league.finalizeDraft();
            game.requestAutosave();
            game.setScreen(new DraftSummaryScreen(game, club));
            return;
        }
        boolean yours = current.getCurrentOwner() == club;

        ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        Table page = new Table();
        page.setFillParent(true);
        page.top().pad(14f, 20f, 14f, 20f);
        page.background(game.background);
        stage.addActor(page);
        page.add(clockBar(current, yours)).growX().height(148f).padBottom(12f).row();
        Table columns = new Table();
        ScrollPane order = orderPane();
        columns.add(panel("ORDEM DO DRAFT", order)).width(380f).growY().padRight(12f);
        columns.add(prospectPanel(available)).grow().minWidth(0f).padRight(12f);
        columns.add(reportPanel(current, yours)).width(470f).growY();
        page.add(columns).grow().minHeight(0f).row();
        page.add(yours ? offerBar(current) : recentBar()).growX().height(88f).padTop(12f).row();
        page.add(footer(current, yours)).growX().height(48f).padTop(10f);

        ScrollPositionMemory.restore(stage, getClass().getName());
        page.validate();
        showCurrentPick(order);
        if (yours) searchOffer(current);
        // Depois da restauração da rolagem, que também vale para esta lista.
        order.addAction(Actions.run(() -> showCurrentPick(order)));
        if (!yours && !paused) page.addAction(Actions.delay(PICK_INTERVAL, Actions.run(() -> { advanceAiPicks(1); refresh(); })));
    }

    /** Quando a escolha entra no relógio, os outros clubes ligam uma única vez. */
    private void searchOffer(DraftPick current) {
        java.util.function.Supplier<TradeOffer> search = IncomingTradeOfferService.draftPickSearch(game.league, club, current);
        if (search == null) return;
        TradeSearchDialog.run(stage, game, club, "SUA ESCOLHA ESTÁ NO RELÓGIO", true, search, offer -> {
            IncomingTradeOfferService.queueDraftPickOffer(game.league, current, offer);
            refresh();
        });
    }

    private void skipToTurn() {
        paused = false;
        advanceAiPicks(Integer.MAX_VALUE);
        refresh();
    }

    private void advanceAiPicks(int max) {
        int made = 0;
        for (DraftPick pick : DraftOrderService.getCurrentDraftOrder(game.league, game.league.getCurrentSeason() + 1)) {
            if (game.league.isDraftPickUsed(pick)) continue;
            if (pick.getCurrentOwner() == club || made >= max) break;
            List<Player> pool = available();
            if (pool.isEmpty()) break;
            Player choice = null;
            int best = Integer.MIN_VALUE;
            for (Player player : pool) {
                int score = draftScore(pick.getCurrentOwner(), player);
                if (score > best) { best = score; choice = player; }
            }
            game.league.recordDraftSelection(pick, choice);
            made++;
        }
    }

    // ---------------------------------------------------------------- no relógio

    /** Quem escolhe agora, o último anúncio e o que falta para a vez do usuário. */
    private Table clockBar(DraftPick current, boolean yours) {
        Table bar = new Table();
        bar.setName("draft-clock");
        bar.background(StyleFactory.createRoundedPanel(yours ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP, yours ? StyleFactory.GOLD : StyleFactory.BORDER_SOFT));
        bar.pad(8f, 20f, 8f, 20f);
        Table number = new Table();
        number.add(text("WFL DRAFT " + (game.league.getCurrentSeason() + 1), "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.center)).row();
        number.add(text("#" + overall(current), "font-title", 1.35f, StyleFactory.GOLD, Align.center)).row();
        number.add(text(current.getRound() + "ª RODADA", "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.center));
        bar.add(number).width(170f).padRight(10f);
        bar.add(crest(current.getCurrentOwner())).size(116f).padRight(16f);
        Table clock = new Table();
        clock.left();
        Label status = text(yours ? "É A SUA VEZ" : "NO RELÓGIO", "font-bold", ScreenUI.TEXT_VALUE, yours ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED, Align.left);
        if (yours) Motion.pulse(status);
        clock.add(status).left().row();
        Label owner = text(current.getCurrentOwner().getName().toUpperCase(Locale.ROOT), "font-title", .92f, StyleFactory.TEXT_PRIMARY, Align.left);
        owner.setEllipsis(true);
        clock.add(owner).growX().minWidth(0f).left().row();
        clock.add(text(waitText(current, yours), "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left)).left().padTop(2f);
        bar.add(clock).growX().minWidth(0f);
        bar.add(new Image(StyleFactory.createSolid(StyleFactory.BORDER_SOFT))).width(2f).height(104f).padLeft(12f).padRight(18f);
        // O aviso de conquista passa no alto da tela: o anúncio fica logo abaixo dele.
        bar.add(lastSelection(yours)).width(560f).padTop(28f);
        return bar;
    }

    private String waitText(DraftPick current, boolean yours) {
        if (yours) return current.getOriginalOwner() == club ? "Escolha um prospecto ou ouça propostas pela pick."
            : "Escolha obtida de " + current.getOriginalOwner().getName() + ".";
        int turns = turnsAhead(current);
        return turns < 0 ? "Sua franquia já fez todas as escolhas." : turns == 1 ? "Você escolhe em seguida."
            : "Você escolhe daqui a " + turns + " picks.";
    }

    /** Quantas escolhas faltam para a do usuário; -1 quando ele não escolhe mais. */
    private int turnsAhead(DraftPick current) {
        int index = picks.indexOf(current);
        for (int next = index; next < picks.size(); next++) if (picks.get(next).getCurrentOwner() == club) return next - index;
        return -1;
    }

    private Table lastSelection(boolean yours) {
        Table panel = new Table();
        panel.left();
        List<DraftSelection> selections = game.league.getDraftSelections();
        if (selections.isEmpty()) {
            panel.add(text("A NOITE VAI COMEÇAR", "font-heading", .8f, StyleFactory.TEXT_SECONDARY, Align.left)).left().row();
            panel.add(text(game.draftClass.size() + " prospectos esperam ouvir o próprio nome.", "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.left)).left();
            return panel;
        }
        DraftSelection choice = selections.get(selections.size() - 1);
        Player player = choice.getPlayer();
        panel.add(new PlayerPortrait(player, choice.getPick().getCurrentOwner())).size(92f).padRight(10f);
        panel.add(crest(choice.getPick().getCurrentOwner())).size(62f).padRight(14f);
        Table copy = new Table();
        copy.left();
        copy.add(text("ÚLTIMA ESCOLHA  •  #" + overall(choice.getPick()), "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.left)).left().row();
        Label name = text(player.getName(), "font-title", .74f, StyleFactory.SOFT_YELLOW, Align.left);
        name.setEllipsis(true);
        copy.add(name).growX().minWidth(0f).left().row();
        Table detail = new Table();
        detail.add(position(player)).width(52f).height(25f).padRight(8f);
        detail.add(text(player.getAge() + " anos  •  Big Board #" + bigBoardRank(player), "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left)).padRight(10f);
        String value = selectionValue(choice.getPick(), player);
        detail.add(ScreenUI.createBadge(game.skin, value, valueColor(value))).height(25f);
        copy.add(detail).left().padTop(2f);
        panel.add(copy).growX().minWidth(0f);
        if (!yours) Motion.reveal(copy, .05f);
        return panel;
    }

    // ---------------------------------------------------------------- ordem

    private ScrollPane orderPane() {
        Table rows = new Table();
        rows.top();
        DraftPick now = currentPick();
        int round = 0;
        for (DraftPick pick : picks) {
            if (pick.getRound() != round) {
                round = pick.getRound();
                rows.add(text(round + "ª RODADA", "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.left)).left().padTop(round > 1 ? 10f : 0f).padBottom(5f).row();
            }
            DraftSelection choice = selection(pick);
            boolean current = pick == now, mine = pick.getCurrentOwner() == club;
            Table row = new Table();
            row.pad(4f, 8f, 4f, 8f);
            row.background(current ? StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD)
                : mine ? StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.DARK_GOLD) : StyleFactory.createBadge(StyleFactory.SURFACE_RAISED));
            if (current) row.setName("draft-current-row");
            row.add(text(String.valueOf(overall(pick)), "font-heading", .66f, choice != null && !mine ? StyleFactory.TEXT_MUTED : StyleFactory.GOLD, Align.center)).width(40f);
            row.add(crest(pick.getCurrentOwner())).size(38f).padRight(9f);
            Table copy = new Table();
            copy.left();
            Label owner = text(choice != null ? choice.getPlayer().getName() : pick.getCurrentOwner().getName(), "font-bold", ScreenUI.TEXT_BODY,
                mine || current ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.left);
            owner.setEllipsis(true);
            copy.add(owner).growX().minWidth(0f).left().row();
            String detail = choice != null ? pick.getCurrentOwner().getName() : current ? mine ? "Sua vez" : "No relógio"
                : pick.getOriginalOwner() != pick.getCurrentOwner() ? "via " + pick.getOriginalOwner().getName() : mine ? "Sua escolha" : "Aguardando";
            Label line = text(detail, "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.left);
            line.setEllipsis(true);
            copy.add(line).growX().minWidth(0f).left();
            row.add(copy).growX().minWidth(0f);
            if (choice != null) row.add(position(choice.getPlayer())).width(50f).height(24f).padLeft(6f);
            rows.add(row).growX().height(54f).padBottom(4f).row();
        }
        ScrollPane scroll = new ScrollPane(rows, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        return scroll;
    }

    private static void showCurrentPick(ScrollPane order) {
        com.badlogic.gdx.scenes.scene2d.Actor row = ((Table) order.getActor()).findActor("draft-current-row");
        if (row == null) return;
        order.scrollTo(0f, row.getY(), row.getWidth(), row.getHeight(), false, true);
        order.updateVisualScroll();
    }

    private Table panel(String title, ScrollPane content) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, title)).left().padBottom(8f).row();
        panel.add(content).grow().minHeight(0f);
        return panel;
    }

    // ---------------------------------------------------------------- prospectos

    private Table prospectPanel(List<Player> available) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, "PROSPECTOS")).left().expandX();
        for (String option : new String[] {"TODOS", "GK", "DEF", "MEI", "ATA", "ALVOS"}) {
            TextButton button = button(ScreenUI.createInteractiveButton(option, game.skin), "draft-filter-" + option, () -> { filter = option; refresh(); });
            button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            ScreenUI.setSelected(button, option.equals(filter));
            heading.add(button).width(86f).height(36f).padLeft(5f);
        }
        panel.add(heading).growX().padBottom(8f).row();

        Table headers = ScreenUI.createTableHeaderRow();
        String[] labels = {"#", "JOGADOR", "POS", "IDADE", "OVR", "POT", "SCOUT", "ENCAIXE", "PROJEÇÃO"};
        float[] widths = {40f, 215f, 62f, 66f, 96f, 70f, 80f, 105f, 125f};
        for (int i = 0; i < labels.length; i++) headers.add(sort.header(game.skin, labels[i], i == 1 ? Align.left : Align.center, this::refresh)).width(widths[i]);
        Table list = new Table();
        list.top();
        list.add(headers).growX().height(36f).padBottom(3f).row();
        board = available;
        List<Player> listed = new ArrayList<>(available);
        sort.sort(listed);
        int line = 0;
        for (Player player : listed) {
            if (!matches(player)) continue;
            ScoutTarget target = target(player);
            boolean active = player == selected;
            Table row = ScreenUI.createRow(line++);
            if (active) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
            row.setTouchable(Touchable.enabled);
            row.add(cell(String.valueOf(available.indexOf(player) + 1), StyleFactory.TEXT_MUTED)).width(widths[0]);
            Label name = text((scout != null && scout.isFavorite(player) ? "★ " : "") + player.getName(), "font-bold", ScreenUI.TEXT_BODY,
                active ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            row.add(PlayerPortrait.beside(player, 34f, name)).width(widths[1]).left();
            Table badge = new Table();
            badge.add(position(player)).width(50f).height(25f);
            row.add(badge).width(widths[2]);
            row.add(cell(String.valueOf(player.getAge()), StyleFactory.TEXT_SECONDARY)).width(widths[3]);
            row.add(cell(displayOvr(player, target), target == null ? StyleFactory.TEXT_MUTED : StyleFactory.SOFT_YELLOW)).width(widths[4]);
            row.add(cell(displayPot(player, target), target == null ? StyleFactory.TEXT_MUTED : ScreenUI.SUCCESS)).width(widths[5]);
            row.add(cell(Math.round(knowledge(player)) + "%", target == null ? StyleFactory.TEXT_MUTED : StyleFactory.TEXT_PRIMARY)).width(widths[6]);
            row.add(cell(ScreenUI.formatStars(need(player)), StyleFactory.GOLD)).width(widths[7]);
            row.add(cell(projection(player), StyleFactory.TEXT_SECONDARY)).width(widths[8]);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { selected = player; refresh(); }
            });
            list.add(row).growX().height(46f).padBottom(2f).row();
        }
        ScreenUI.alignColumns(list, 1);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("draft-prospects");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    // ---------------------------------------------------------------- relatório

    private Table reportPanel(DraftPick current, boolean yours) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        if (selected == null) {
            panel.add(ScreenUI.createSubtitle(game.skin, "Nenhum prospecto disponível.")).expand().center();
            return panel;
        }
        ScoutTarget target = target(selected);
        Table identity = new Table();
        // o prospecto já com a camisa do seu clube
        identity.add(new PlayerPortrait(selected, club).large()).size(124f).padRight(12f);
        Table copy = new Table();
        copy.left();
        Label name = text(selected.getName().toUpperCase(Locale.ROOT), "font-title", .7f, StyleFactory.SOFT_YELLOW, Align.left);
        name.setWrap(true);
        copy.add(name).growX().minWidth(0f).left().row();
        Table detail = new Table();
        detail.add(position(selected)).width(54f).height(26f).padRight(8f);
        detail.add(text(selected.getAge() + " anos  •  " + selected.getNationality(), "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left));
        copy.add(detail).left().padTop(6f);
        identity.add(copy).growX().minWidth(0f);
        panel.add(identity).growX().row();

        Table ratings = new Table();
        ratings.add(ScreenUI.createStatusBox(game.skin, "OVR", displayOvr(selected, target), StyleFactory.SOFT_YELLOW)).growX().uniformX().height(74f).padRight(8f);
        ratings.add(ScreenUI.createStatusBox(game.skin, "POTENCIAL", displayPot(selected, target), ScreenUI.SUCCESS)).growX().uniformX().height(74f);
        panel.add(ratings).growX().padTop(8f).row();
        Table attributes = ScreenUI.createSubtlePanel();
        attributes.pad(8f);
        String[][] names = {{"ATA", "ataque"}, {"PAS", "passe"}, {"DEF", "defesa"}, {"FIS", "fisico"}, {"DRI", "drible"}};
        for (String[] attribute : names) {
            Table column = new Table();
            column.add(ScreenUI.createSubtitle(game.skin, attribute[0])).row();
            column.add(ScreenUI.createBoldValue(game.skin, attribute(selected, attribute[1], target), StyleFactory.SOFT_YELLOW, Align.center)).padTop(2f);
            attributes.add(column).growX().uniformX();
        }
        panel.add(attributes).growX().padTop(8f).row();

        double knowledge = knowledge(selected);
        Table known = new Table();
        known.add(ScreenUI.createSubtitle(game.skin, target == null ? "Seu scout não observou este jogador" : "Conhecimento do scout")).left().expandX();
        known.add(ScreenUI.createBoldValue(game.skin, Math.round(knowledge) + "%", knowledge > 0 ? ScreenUI.SUCCESS : StyleFactory.TEXT_MUTED, Align.right)).right().row();
        known.add(ScreenUI.createBlockProgress(game.skin, knowledge, 20, ScreenUI.SUCCESS)).colspan(2).growX().height(12f).padTop(4f);
        panel.add(known).growX().padTop(12f).row();

        Table analysis = new Table();
        fact(analysis, "Projeção", projection(selected), StyleFactory.SOFT_YELLOW);
        fact(analysis, "Big Board", "#" + bigBoardRank(selected), StyleFactory.TEXT_PRIMARY);
        fact(analysis, "Encaixe no elenco", ScreenUI.formatStars(need(selected)), StyleFactory.GOLD);
        String value = selectionValue(current, selected);
        if (yours) fact(analysis, "Valor nesta escolha", value, valueColor(value));
        DraftPick own = nextOwnPick();
        if (own != null) fact(analysis, "Contrato na pick #" + overall(own), io.github.some_example_name.model.League.rookieContractYears(own) + " anos  •  "
            + Money.format(io.github.some_example_name.model.League.calculateRookieAnnualSalary(own, selected)) + "/ano", ScreenUI.SUCCESS);
        panel.add(analysis).growX().padTop(8f).row();
        panel.add().expandY().row();

        final Player tip = recommended();
        if (tip != null && tip != selected) {
            Table advice = ScreenUI.createSubtlePanel();
            advice.pad(8f, 12f, 8f, 8f);
            Label words = text("O scout indica " + tip.getName() + " (" + tip.getPosition() + ")", "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left);
            words.setWrap(true);
            advice.add(words).growX().minWidth(0f).padRight(8f);
            TextButton see = button(ScreenUI.createInteractiveButton("VER", game.skin), "draft-tip", () -> { selected = tip; refresh(); });
            see.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            advice.add(see).width(80f).height(36f);
            panel.add(advice).growX().padBottom(10f).row();
        } else if (tip != null) {
            panel.add(text("É a indicação do seu scout.", "font-bold", ScreenUI.TEXT_BODY, ScreenUI.SUCCESS, Align.center)).padBottom(12f).row();
        }
        Table actions = new Table();
        TextButton favorite = button(ScreenUI.createInteractiveButton(scout != null && scout.isFavorite(selected) ? "★ FAVORITO" : "☆ FAVORITAR", game.skin), "draft-favorite",
            () -> { if (scout != null) scout.toggleFavorite(selected); refresh(); });
        favorite.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        actions.add(favorite).width(142f).height(56f).padRight(8f);
        TextButton draft = button(ScreenUI.createPrimaryButton(game.skin, yours ? "ESCOLHER COM A PICK #" + overall(current) : "AGUARDE SUA VEZ"), "draft-select",
            () -> { if (yours) confirmDraft(current); });
        draft.setDisabled(!yours);
        actions.add(draft).growX().height(56f);
        panel.add(actions).growX();
        return panel;
    }

    private void fact(Table table, String name, String value, Color color) {
        table.add(ScreenUI.createSubtitle(game.skin, name)).left().expandX().padTop(7f);
        table.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right().padTop(7f).row();
    }

    // ---------------------------------------------------------------- rodapé

    /** Na vez do usuário, a faixa mostra quem quer a escolha dele. */
    private Table offerBar(final DraftPick current) {
        Table bar = ScreenUI.createPanel();
        bar.pad(10f, 18f, 10f, 14f);
        final TradeOffer offer = game.league.getPendingIncomingTradeOffer();
        bar.add(offer != null ? crest(offer.getTargetClub()) : tradeIcon()).size(offer != null ? 58f : 32f).padRight(16f);
        Table copy = new Table();
        copy.left();
        copy.add(text(offer != null ? offer.getTargetClub().getName() + " quer a sua escolha" : "Trocar esta escolha", "font-bold", ScreenUI.TEXT_VALUE,
            offer != null ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.left)).left().row();
        Label detail = text(offer != null ? "Oferece " + assets(offer.getTargetPlayers(), offer.getTargetPicks()) + " pela pick #" + overall(current)
            : "Procure um clube disposto a subir para a pick #" + overall(current) + " e receba mais ativos.", "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.left);
        detail.setEllipsis(true);
        copy.add(detail).growX().minWidth(0f).left().padTop(3f);
        bar.add(copy).growX().minWidth(0f);
        bar.add(button(offer != null ? ScreenUI.createPrimaryButton(game.skin, "AVALIAR PROPOSTA") : ScreenUI.createSecondaryButton(game.skin, "ABRIR TROCAS"), "draft-trade", () -> {
            if (offer != null) IncomingTradeOfferDialog.showPending(stage, game, club, this::refresh);
            else game.setScreen(new TradeHubScreen(game, club));
        })).width(270f).height(48f);
        return bar;
    }

    /** As últimas escolhas, da mais recente para a mais antiga. */
    private Table recentBar() {
        Table bar = ScreenUI.createPanel();
        bar.pad(8f, 14f, 8f, 14f);
        List<DraftSelection> selections = game.league.getDraftSelections();
        if (selections.size() < 2) {
            bar.add(text("As escolhas anunciadas aparecem aqui.", "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.center));
            return bar;
        }
        for (int index = selections.size() - 2; index >= Math.max(0, selections.size() - 7); index--) {
            DraftSelection choice = selections.get(index);
            Table entry = new Table();
            entry.add(crest(choice.getPick().getCurrentOwner())).size(46f).padRight(9f);
            Table copy = new Table();
            copy.left();
            Label name = text(choice.getPlayer().getName(), "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            copy.add(name).growX().minWidth(0f).left().row();
            copy.add(text("#" + overall(choice.getPick()) + "  •  " + choice.getPlayer().getPosition(), "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.left)).left();
            entry.add(copy).growX().minWidth(0f);
            bar.add(entry).growX().uniformX().minWidth(0f).padRight(10f);
        }
        return bar;
    }

    private Table footer(DraftPick current, boolean yours) {
        Table footer = new Table();
        footer.add(button(ScreenUI.createSecondaryButton(game.skin, "VOLTAR À OFF SEASON"), "draft-back", () -> game.setScreen(new OffSeasonScreen(game, club)))).width(280f).height(46f).padRight(10f);
        footer.add(button(ScreenUI.createSecondaryButton(game.skin, "VER CLASSE COMPLETA"), "draft-class", () -> game.setScreen(new DraftScoutingScreen(game, club, scout)))).width(280f).height(46f);
        List<String> own = new ArrayList<>();
        for (DraftPick pick : picks) if (pick.getCurrentOwner() == club && !game.league.isDraftPickUsed(pick)) own.add("#" + overall(pick));
        footer.add(text(own.isEmpty() ? "Nenhuma escolha restante" : "Suas próximas escolhas: " + String.join(", ", own), "font-bold", ScreenUI.TEXT_BODY,
            StyleFactory.SOFT_YELLOW, Align.right)).right().expandX();
        if (!yours) {
            footer.add(button(ScreenUI.createSecondaryButton(game.skin, paused ? "CONTINUAR" : "PAUSAR"), "draft-pause", () -> { paused = !paused; refresh(); }))
                .width(190f).height(46f).padLeft(20f);
            footer.add(button(ScreenUI.createPrimaryButton(game.skin, turnsAhead(current) < 0 ? "PULAR ATÉ O FIM" : "PULAR ATÉ MINHA VEZ"), "draft-skip", this::skipToTurn))
                .width(300f).height(48f).padLeft(10f);
        }
        return footer;
    }

    private String assets(List<Player> players, List<DraftPick> offered) {
        List<String> names = new ArrayList<>();
        if (players != null) for (Player player : players) names.add(player.getName() + " (" + player.getPosition() + ")");
        if (offered != null) for (DraftPick pick : offered) names.add("pick de " + pick.getRound() + "ª rodada de " + pick.getYear());
        return names.isEmpty() ? "ativos" : String.join(" + ", names);
    }

    // ---------------------------------------------------------------- escolha

    private void confirmDraft(final DraftPick pick) {
        if (pick == null || selected == null) return;
        final Player choice = selected;
        final Dialog dialog = new GameDialog("CONFIRMAR ESCOLHA", game.skin);
        dialog.setName("draft-confirm");
        dialog.text("Com a pick #" + overall(pick) + ", " + club.getName() + " seleciona\n\n" + choice.getName().toUpperCase(Locale.ROOT) + "\n"
            + choice.getPrimaryPosition() + " • " + choice.getNationality() + " • " + choice.getAge() + " anos");
        TextButton confirm = button(ScreenUI.createPrimaryButton(game.skin, "CONFIRMAR"), "draft-confirm-yes", () -> {
            game.league.recordDraftSelection(pick, choice);
            game.requestAutosave();
            dialog.hide();
            Moments.draft(stage, game, club, choice, overall(pick), bigBoardRank(choice), selectionValue(pick, choice), this::refresh);
        });
        dialog.button("VOLTAR");
        dialog.button(confirm);
        dialog.show(stage);
        Motion.play(game, GameAudio.Cue.PAPER);
    }

    // ---------------------------------------------------------------- dados

    private List<Player> available() {
        java.util.Set<Player> taken = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (DraftSelection selection : game.league.getDraftSelections()) taken.add(selection.getPlayer());
        List<Player> list = new ArrayList<>();
        for (Player player : game.draftClass) if (!taken.contains(player)) list.add(player);
        list.sort(BIG_BOARD);
        return list;
    }

    private static final Comparator<Player> BIG_BOARD = Comparator.comparingInt((Player player) -> player.getOverall() + player.getPotential() / 3).reversed();

    private DraftPick currentPick() {
        for (DraftPick pick : picks) if (!game.league.isDraftPickUsed(pick)) return pick;
        return null;
    }

    private DraftPick nextOwnPick() {
        for (DraftPick pick : picks) if (pick.getCurrentOwner() == club && !game.league.isDraftPickUsed(pick)) return pick;
        return null;
    }

    private DraftSelection selection(DraftPick pick) {
        for (DraftSelection selection : game.league.getDraftSelections()) if (selection.getPick() == pick) return selection;
        return null;
    }

    private int overall(DraftPick pick) { return pick.getProjectedOverallPosition(); }

    private ScoutTarget target(Player player) {
        if (scout == null) return null;
        for (ScoutTarget target : scout.getActiveTargets()) if (target.getPlayer() == player) return target;
        for (ScoutTarget target : scout.getCompletedTargets()) if (target.getPlayer() == player) return target;
        return null;
    }

    private double knowledge(Player player) { ScoutTarget target = target(player); return target == null ? 0d : target.getKnowledgePercentage(); }
    private String displayOvr(Player player, ScoutTarget target) { return target == null ? "?" : target.getDisplayOverall(); }
    private String displayPot(Player player, ScoutTarget target) { return target == null ? "?" : target.getDisplayPotential(); }
    private String attribute(Player player, String key, ScoutTarget target) {
        return target == null ? "?" : target.getAttributeDisplay(player.getTechnicalAttributes().getAttributeByName(key));
    }

    private boolean matches(Player player) {
        if ("TODOS".equals(filter)) return true;
        if ("ALVOS".equals(filter)) return scout != null && scout.isFavorite(player);
        return new String[] {"GK", "DEF", "MEI", "ATA"}[group(player.getPrimaryPosition())].equals(filter);
    }

    /** 0 goleiro, 1 defesa, 2 meio-campo, 3 ataque. */
    private static int group(Position position) {
        String name = position.name();
        return "GK".equals(name) ? 0 : name.endsWith("B") ? 1 : name.contains("M") ? 2 : 3;
    }

    private int depth(Club team, int group) {
        int count = 0;
        for (Player player : team.getSquad()) if (group(player.getPrimaryPosition()) == group) count++;
        return count;
    }

    /** Quanto o elenco do usuário precisa do setor, de 1 a 5 estrelas. */
    private int need(Player player) {
        int group = group(player.getPrimaryPosition());
        return Math.max(1, Math.min(5, 3 + IDEAL_DEPTH[group] - depth(club, group)));
    }

    private int draftScore(Club drafting, Player player) {
        int need = Math.max(1, Math.min(5, 5 - depth(drafting, group(player.getPrimaryPosition()))));
        return player.getOverall() * 3 + player.getPotential() + need * 5 + (int) (Math.random() * 8);
    }

    /** Sem sorteio: a indicação não muda enquanto a tela se atualiza. */
    private Player recommended() {
        Player best = null;
        int highest = Integer.MIN_VALUE;
        for (Player player : available()) {
            int score = player.getOverall() * 3 + player.getPotential() + need(player) * 5;
            if (score > highest) { highest = score; best = player; }
        }
        return best;
    }

    private int bigBoardRank(Player player) {
        List<Player> ranked = new ArrayList<>(game.draftClass);
        ranked.sort(BIG_BOARD);
        return ranked.indexOf(player) + 1;
    }

    private String selectionValue(DraftPick pick, Player player) {
        int delta = bigBoardRank(player) - overall(pick);
        return delta <= -4 ? "ACHADO" : delta >= 5 ? "APOSTA" : "VALOR JUSTO";
    }

    private static Color valueColor(String value) {
        return "ACHADO".equals(value) ? ScreenUI.SUCCESS : "APOSTA".equals(value) ? ScreenUI.WARNING : StyleFactory.BORDER_STRONG;
    }

    private String projection(Player player) { return player.getPotential() >= 88 ? "Top 5" : "Titular futuro"; }

    // ---------------------------------------------------------------- peças

    private Table position(Player player) {
        String name = player.getPrimaryPosition().name();
        return ScreenUI.createBadge(game.skin, name, StyleFactory.getPositionColor(name));
    }

    private Label cell(String value, Color color) { return text(value, "font-bold", ScreenUI.TEXT_BODY, color, Align.center); }

    private Image crest(Club owner) {
        String path = owner.getLogoPath();
        if (path == null || !Gdx.files.internal(path).exists()) path = "logo.png";
        Image image = new Image(new TextureRegionDrawable(textures.computeIfAbsent(path, ClubLogoAssets::load)));
        image.setScaling(Scaling.fit);
        return image;
    }

    private Image tradeIcon() {
        Image icon = new Image(textures.computeIfAbsent("Icons8/icons8-partilhar-2-50.png", ScreenUI::loadTintableIcon));
        icon.setColor(StyleFactory.GOLD);
        return icon;
    }

    private Texture texture(String path) { return textures.computeIfAbsent(path, ClubUniformAssets::load); }

    private static TextButton button(TextButton button, String name, Runnable action) {
        button.setName(name);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!button.isDisabled()) action.run(); }
        });
        return button;
    }

    private Label text(String value, String style, float scale, Color color, int align) {
        Label label = new Label(value, game.skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(align);
        return label;
    }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0f, 0f, 0f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() {
        stage.dispose();
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
    }
}
