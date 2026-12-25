package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueExpansionService;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayerPotentialDisplay;
import io.github.some_example_name.model.TechnicalAttributes;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StageLights;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Cerimônia de expansão em turnos, com escolhas manuais da franquia do usuário. */
final class ExpansionRosterDialog {
    private static final float[] WIDTHS = {0f, 64f, 70f, 60f, 60f, 130f};

    private final Main game;
    private final Club user;
    private final Runnable completed;
    private final LeagueExpansionService.DraftSession session;
    private final Dialog dialog;
    private final StageLights lights = new StageLights();
    private final Container<Stack> band = new Container<>();
    private final Table sources = new Table(), rows = new Table(), details = new Table(), roster = new Table(), columns = new Table();
    private final Label error;
    private final SelectBox<String> filter;
    private final TextField search;
    private final TextButton choose, next, simulate;
    private final TableSort<Player> sort = new TableSort<Player>()
        .column("JOGADOR / CLUBE", Comparator.comparing(Player::getName))
        .column("POS", TableSort.POSITION)
        .column("IDADE", Comparator.comparingInt(Player::getAge))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("POT", Comparator.comparingDouble(this::shownPotential))
        .column("SALÁRIO", Comparator.comparingLong(Player::getAnnualSalary))
        .startWith("OVR", false);
    private Player selected;
    /** Escolhas já anunciadas; uma a mais no diário dispara a entrada em cena. */
    private int announced;

    static void show(Stage stage, Main game, Club club, Runnable completed) {
        show(stage, game, club, Collections.emptyList(), completed);
    }

    static void show(Stage stage, Main game, Club club, Collection<Player> protectedPlayers, Runnable completed) {
        new ExpansionRosterDialog(stage, game, club, protectedPlayers, completed);
    }

    private ExpansionRosterDialog(Stage stage, Main game, Club club, Collection<Player> protectedPlayers, Runnable completed) {
        this.game = game;
        user = club;
        this.completed = completed;
        session = LeagueExpansionService.beginSession(game.league, club, protectedPlayers);
        announced = session.getLog().size();

        dialog = new GameDialog("", game.skin);
        dialog.setName("expansion-roster-dialog");
        dialog.setModal(true);
        Table content = dialog.getContentTable();
        content.pad(4f, 8f, 0f, 8f);
        content.add(band.fill()).growX().height(226f).padBottom(12f).row();

        search = new TextField("", game.skin);
        search.setMessageText("Buscar jogador ou clube");
        filter = ScreenUI.createSelectBox(game.skin);
        filter.setItems("TODOS", "GK", "DEF", "MEI", "ATA");

        Table body = new Table();
        Table left = panel("FRANQUIAS DE ORIGEM");
        left.add(scroll(sources)).grow().minHeight(0f);
        Table center = panel(null);
        Table controls = new Table();
        controls.add(ScreenUI.createSectionTitle(game.skin, "JOGADORES EXPOSTOS")).left().expandX();
        controls.add(search).width(320f).height(40f).padRight(8f);
        controls.add(filter).width(130f).height(40f);
        center.add(controls).growX().padBottom(8f).row();
        center.add(columns).growX().height(30f).row();
        ScrollPane available = scroll(rows);
        available.setName("expansion-roster-scroll");
        center.add(available).grow().minHeight(0f);
        Table right = new Table();
        right.add(details).growX().height(318f).padBottom(12f).row();
        Table rosterPanel = panel(null);
        rosterPanel.add(roster).grow().minHeight(0f);
        right.add(rosterPanel).grow().minHeight(0f);
        body.add(left).width(350f).growY().padRight(12f);
        body.add(center).grow().minWidth(0f).padRight(12f);
        body.add(right).width(500f).growY();
        content.add(body).grow().minHeight(0f).row();
        error = ExpansionStage.text(game.skin, "", ScreenUI.TEXT_BODY, ScreenUI.WARNING, Align.center);
        content.add(error).growX().height(30f);

        Table actions = dialog.getButtonTable();
        actions.pad(0f, 14f, 8f, 14f);
        add(actions, ScreenUI.createSecondaryButton(game.skin, "VOLTAR À OFF SEASON"), 290f, () -> dialog.hide());
        actions.add().expandX();
        simulate = add(actions, ScreenUI.createSecondaryButton(game.skin, session.getClubs().contains(user) ? "SIMULAR ATÉ MINHA VEZ" : "SIMULAR ATÉ O FIM"), 310f, () -> act(true));
        next = add(actions, ScreenUI.createSecondaryButton(game.skin, "REVELAR PRÓXIMA ESCOLHA"), 340f, () -> act(false));
        next.setName("expansion-next-pick");
        choose = add(actions, ScreenUI.createPrimaryButton(game.skin, "SELECIONAR JOGADOR"), 340f, this::choose);
        choose.setName("confirm-expansion-roster");

        ChangeListener change = new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) { refresh(); }
        };
        search.addListener(change);
        filter.addListener(change);
        refresh();
        dialog.show(stage);
        dialog.setSize(stage.getWidth() - 32f, stage.getHeight() - 32f);
        dialog.setPosition(16f, 16f);
    }

    private double shownPotential(Player player) { return TableSort.shownRating(PlayerPotentialDisplay.forViewer(player, user)); }

    private void choose() {
        try {
            if (session.currentClub() == null) {
                session.finish(game.league);
                game.requestAutosave();
                dialog.hide();
                completed.run();
                return;
            }
            session.choose(user, selected);
            selected = null;
            error.setText("");
            refresh();
        } catch (IllegalArgumentException failure) { error.setText(failure.getMessage()); }
    }

    private void act(boolean untilUser) {
        try {
            do {
                if (session.currentClub() == null || session.currentClub() == user) break;
                session.chooseAi();
            } while (untilUser);
            selected = null;
            error.setText("");
            refresh();
        } catch (IllegalArgumentException failure) { error.setText(failure.getMessage()); }
    }

    private void refresh() {
        Club current = session.currentClub();
        choose.setText(current == null ? "CONCLUIR EXPANSÃO" : "SELECIONAR JOGADOR");
        choose.setDisabled(current != null && (current != user || selected == null));
        next.setDisabled(current == null || current == user);
        simulate.setDisabled(current == null || current == user);
        List<Player> pool = session.available();
        refreshBand(current);
        refreshSources(pool);
        refreshPool(pool, current);
        refreshDetails();
        refreshRoster(session.getClubs().contains(user) ? user : current == null ? session.getClubs().get(0) : current);
        announced = session.getLog().size();
    }

    // ---------------------------------------------------------------- palco

    private void refreshBand(Club current) {
        Table content = new Table();
        content.pad(10f, 26f, 10f, 26f);
        if (current == null) {
            lights.setTint(StyleFactory.SOFT_YELLOW);
            content.add(copy("WFL EXPANSION DRAFT", "TODAS AS ESCOLHAS CONCLUÍDAS", "Confirme para levar os elencos à próxima temporada.")).growX().minWidth(0f);
        } else {
            ClubColors colors = ClubColors.of(current);
            content.add(new ClubCrest(current).glow(new Color(colors.accent.r, colors.accent.g, colors.accent.b, .45f))).size(192f).padRight(24f);
            content.add(copy("WFL EXPANSION DRAFT  •  ESCOLHA " + (session.getLog().size() + 1), current.getName().toUpperCase(Locale.ROOT),
                current == user ? "É a sua vez. Escolha um jogador da lista." : "Decidindo a próxima escolha.")).growX().minWidth(0f);
        }
        Table last = lastPick();
        if (last != null) content.add(last).width(480f).padLeft(16f);
        Table progress = new Table();
        for (Club newcomer : session.getClubs()) {
            int chosen = session.chosen(newcomer).size(), total = LeagueExpansionService.requiredSelections(newcomer);
            Table line = new Table();
            line.add(new ClubCrest(newcomer)).size(62f).padRight(12f);
            Table counts = new Table();
            counts.add(ExpansionStage.text(game.skin, chosen + " / " + total, ScreenUI.TEXT_VALUE, Color.WHITE, Align.left)).left().row();
            counts.add(ExpansionStage.bar(chosen / (float) Math.max(1, total), 9f, ClubColors.of(newcomer).accent)).width(150f).height(9f).padTop(4f);
            line.add(counts).left();
            progress.add(line).left().padBottom(8f).row();
        }
        content.add(progress).padLeft(24f);
        band.setActor(ExpansionStage.band(current, lights, content));
    }

    private Table copy(String over, String title, String under) {
        Table copy = new Table();
        copy.left();
        copy.add(ExpansionStage.text(game.skin, over, ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        copy.add(ExpansionStage.title(game.skin, title, 1f, Color.WHITE)).growX().minWidth(0f).padTop(2f).padBottom(2f).row();
        copy.add(ExpansionStage.text(game.skin, under, ScreenUI.TEXT_VALUE, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f);
        return copy;
    }

    /** O jogador recém-escolhido sobe ao palco já com a nova camisa. */
    private Table lastPick() {
        if (session.getLog().isEmpty()) return null;
        String entry = session.getLog().get(session.getLog().size() - 1);
        for (Club newcomer : session.getClubs()) {
            List<Player> chosen = session.chosen(newcomer);
            if (chosen.isEmpty()) continue;
            Player player = chosen.get(chosen.size() - 1);
            if (!entry.contains(newcomer.getName() + " ← " + player.getName() + " (")) continue;
            Table card = new Table();
            card.background(StyleFactory.createRoundedPanel(new Color(.02f, .05f, .04f, .86f), ClubColors.of(newcomer).accent));
            card.pad(8f, 12f, 8f, 16f);
            card.add(new PlayerPortrait(player, newcomer).large().bare()).size(176f).padRight(12f);
            Table facts = new Table();
            facts.left();
            facts.add(ExpansionStage.text(game.skin, "ESCOLHA " + session.getLog().size(), ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.left)).growX().row();
            Label name = ExpansionStage.title(game.skin, player.getName().toUpperCase(Locale.ROOT), ScreenUI.TEXT_HEADING, Color.WHITE);
            name.setEllipsis(false);
            name.setWrap(true);
            facts.add(name).growX().minWidth(0f).padTop(2f).row();
            facts.add(ExpansionStage.text(game.skin, player.getPosition() + "  •  " + player.getOverall() + " de OVR", ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED, Align.left)).growX().padTop(4f).row();
            Table from = new Table();
            from.add(new ClubCrest(session.source(player))).size(34f).padRight(8f);
            from.add(ExpansionStage.text(game.skin, "de " + session.source(player).getName(), ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.left)).growX().minWidth(0f);
            facts.add(from).growX().padTop(6f);
            card.add(facts).growX().minWidth(0f);
            if (session.getLog().size() > announced) {
                Motion.reveal(card, .05f);
                Motion.play(game, GameAudio.Cue.STAMP);
            }
            return card;
        }
        return null;
    }

    // ---------------------------------------------------------------- colunas

    private void refreshSources(List<Player> pool) {
        sources.clearChildren();
        sources.top();
        for (Club source : game.league.getClubs()) {
            if (session.getClubs().contains(source)) continue;
            long count = pool.stream().filter(player -> session.source(player) == source).count();
            int losses = session.losses(source);
            boolean closed = losses >= LeagueExpansionService.MAX_LOSSES_PER_CLUB;
            Table row = ScreenUI.createRow(sources.getRows());
            row.pad(4f, 8f, 4f, 10f);
            ClubCrest crest = new ClubCrest(source);
            if (closed) crest.getColor().a = .35f;
            row.add(crest).size(44f).padRight(10f);
            Table copy = new Table();
            copy.add(ExpansionStage.text(game.skin, source.getName(), ScreenUI.TEXT_BODY, closed ? StyleFactory.TEXT_MUTED : Color.WHITE, Align.left)).growX().minWidth(0f).row();
            Table state = new Table();
            state.add(ExpansionStage.pips(losses, LeagueExpansionService.MAX_LOSSES_PER_CLUB, 18f, ScreenUI.WARNING)).padRight(10f);
            state.add(ScreenUI.createSubtitle(game.skin, closed ? "limite atingido" : count + " expostos")).left().expandX();
            copy.add(state).growX().padTop(4f);
            row.add(copy).growX().minWidth(0f);
            sources.add(row).growX().height(62f).padBottom(3f).row();
        }
    }

    private void refreshPool(List<Player> pool, Club current) {
        String[] titles = {"JOGADOR / CLUBE", "POS", "IDADE", "OVR", "POT", "SALÁRIO"};
        columns.clearChildren();
        for (int index = 0; index < titles.length; index++) {
            Actor header = sort.header(game.skin, titles[index], index == 0 ? Align.left : Align.center, this::refresh);
            if (index == 0) columns.add(header).growX().minWidth(0f).padLeft(72f);
            else columns.add(header).width(WIDTHS[index]).padRight(index == titles.length - 1 ? 14f : 0f);
        }
        pool.sort(Comparator.comparing(Player::getName));
        sort.sort(pool);
        String query = search.getText().toLowerCase(Locale.ROOT).trim();
        rows.clearChildren();
        rows.top();
        for (final Player player : pool) {
            Club source = session.source(player);
            if (session.losses(source) >= LeagueExpansionService.MAX_LOSSES_PER_CLUB) continue;
            if (!(player.getName() + " " + source.getName()).toLowerCase(Locale.ROOT).contains(query)) continue;
            if (!"TODOS".equals(filter.getSelected()) && !ExpansionStage.group(player).equals(filter.getSelected())) continue;
            Table row = ScreenUI.createRow(rows.getRows());
            row.setName("expansion-player-" + player.getId());
            row.setTouchable(Touchable.enabled);
            if (player == selected) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
            row.pad(3f, 6f, 3f, 6f);
            row.add(new PlayerPortrait(player, source)).size(56f).padRight(10f);
            Table identity = new Table();
            identity.add(ExpansionStage.text(game.skin, player.getName(), ScreenUI.TEXT_VALUE, Color.WHITE, Align.left)).growX().minWidth(0f).row();
            Table origin = new Table();
            origin.add(new ClubCrest(source)).size(22f).padRight(6f);
            Label club = ScreenUI.createSubtitle(game.skin, source.getName());
            club.setEllipsis(true);
            origin.add(club).growX().minWidth(0f);
            identity.add(origin).growX().minWidth(0f).padTop(2f);
            row.add(identity).growX().minWidth(0f);
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(WIDTHS[1] - 10f).height(26f).pad(0f, 5f, 0f, 5f);
            cell(row, String.valueOf(player.getAge()), WIDTHS[2], Color.WHITE);
            cell(row, String.valueOf(player.getOverall()), WIDTHS[3], StyleFactory.SOFT_YELLOW);
            cell(row, PlayerPotentialDisplay.forViewer(player, user), WIDTHS[4], ScreenUI.SUCCESS);
            cell(row, Money.format(player.getAnnualSalary()), WIDTHS[5], StyleFactory.CREME_AGED);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { selected = player; refresh(); }
            });
            rows.add(row).growX().height(66f).padBottom(3f).row();
        }
        if (rows.getRows() == 0) rows.add(ScreenUI.createSubtitle(game.skin, current == null ? "Os elencos estão completos." : "Nenhum jogador com esse filtro.")).pad(30f);
    }

    private void cell(Table row, String value, float width, Color color) {
        row.add(ExpansionStage.text(game.skin, value, ScreenUI.TEXT_BODY, color, Align.center)).width(width);
    }

    private void refreshDetails() {
        details.clearChildren();
        details.top();
        Table content = new Table();
        Stack hero = new Stack();
        Club source = selected == null ? null : session.source(selected);
        Color base = new Color(StyleFactory.SURFACE_DEEP);
        if (source != null) base.lerp(ClubColors.of(source).shirt, .13f);
        hero.add(new Image(StyleFactory.createRoundedPanel(base, source == null ? StyleFactory.BORDER_SOFT : ClubColors.of(source).accent)));
        if (source == null) {
            content.add(ExpansionStage.text(game.skin, "ESCOLHA UM JOGADOR", ScreenUI.TEXT_HEADING, StyleFactory.SOFT_YELLOW, Align.center)).row();
            content.add(ScreenUI.createSubtitle(game.skin, "Os detalhes de quem você tocar na lista aparecem aqui.")).padTop(8f);
        } else {
            hero.add(new ClubCrest(source).watermark(.07f));
            content.pad(12f, 14f, 12f, 16f);
            content.add(new PlayerPortrait(selected, source).large().bare()).size(204f).top().padRight(12f);
            Table facts = new Table();
            facts.top().left();
            Label name = ExpansionStage.title(game.skin, selected.getName().toUpperCase(Locale.ROOT), ScreenUI.TEXT_HEADING, Color.WHITE);
            name.setEllipsis(false);
            name.setWrap(true);
            facts.add(name).growX().minWidth(0f).padBottom(6f).row();
            facts.add(ExpansionStage.text(game.skin, source.getName(), ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f).row();
            facts.add(ExpansionStage.text(game.skin, selected.getNationality() + "  •  " + selected.getAge() + " anos", ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f).padTop(4f).row();
            facts.add(ExpansionStage.text(game.skin, "OVR " + selected.getOverall() + "    POT " + PlayerPotentialDisplay.forViewer(selected, user), ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left)).growX().padTop(8f).row();
            facts.add(ExpansionStage.text(game.skin, Money.format(selected.getAnnualSalary()) + " por ano", ScreenUI.TEXT_BODY, ScreenUI.SUCCESS, Align.left)).growX().padTop(8f).row();
            facts.add(ExpansionStage.text(game.skin, "Contrato até " + selected.getContractEndYear(), ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED, Align.left)).growX().padTop(4f);
            content.add(facts).grow().minWidth(0f).row();
            TechnicalAttributes skills = selected.getTechnicalAttributes();
            boolean keeper = "GK".equals(ExpansionStage.group(selected));
            String[] names = {keeper ? "GOL" : "ATA", "PAS", "DRI", "DEF", "FIS"};
            int[] values = {keeper ? skills.getGoleiro() : skills.getAtaque(), skills.getPasse(), skills.getDrible(), skills.getDefesa(), skills.getFisico()};
            Table meters = new Table();
            for (int index = 0; index < names.length; index++) {
                Table meter = new Table();
                meter.add(ScreenUI.createSubtitle(game.skin, names[index])).left().expandX();
                meter.add(ExpansionStage.text(game.skin, String.valueOf(values[index]), ScreenUI.TEXT_BODY, Color.WHITE, Align.right)).row();
                meter.add(ExpansionStage.bar(values[index] / 100f, 7f, values[index] >= 80 ? ScreenUI.SUCCESS : values[index] >= 65 ? StyleFactory.GOLD : ScreenUI.WARNING))
                    .colspan(2).growX().height(7f).padTop(4f);
                meters.add(meter).growX().uniformX().padRight(index < names.length - 1 ? 12f : 0f);
            }
            content.add(meters).colspan(2).growX().padTop(8f);
        }
        hero.add(content);
        details.add(hero).grow();
    }

    private void refreshRoster(Club viewed) {
        roster.clearChildren();
        roster.top();
        int chosen = session.chosen(viewed).size(), total = LeagueExpansionService.requiredSelections(viewed);
        Table heading = new Table();
        heading.add(new ClubCrest(viewed)).size(54f).padRight(12f);
        Table copy = new Table();
        copy.add(ExpansionStage.text(game.skin, viewed.getName().toUpperCase(Locale.ROOT), ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        copy.add(ExpansionStage.text(game.skin, chosen + " de " + total + "  •  folha " + Money.format(session.payroll(viewed)) + " de "
            + Money.format(viewed.getFinance().getHardCap()), ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f).padTop(3f);
        heading.add(copy).growX().minWidth(0f);
        roster.add(heading).growX().padBottom(8f).row();
        Table needs = new Table();
        String[] groups = {"GK", "DEF", "MEI", "ATA"};
        for (String group : groups) {
            long count = session.chosen(viewed).stream().filter(player -> ExpansionStage.group(player).equals(group)).count();
            Table box = new Table();
            box.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE, count == 0 ? StyleFactory.BORDER_SUBTLE : StyleFactory.DARK_GOLD));
            box.add(ExpansionStage.text(game.skin, group + "  " + count, ScreenUI.TEXT_BODY, count == 0 ? StyleFactory.TEXT_MUTED : Color.WHITE, Align.center)).pad(4f);
            needs.add(box).growX().uniformX().height(32f).padRight(6f);
        }
        roster.add(needs).growX().padBottom(8f).row();
        Table list = new Table();
        list.top();
        List<Player> players = session.chosen(viewed);
        for (int index = players.size() - 1; index >= 0; index--) {
            Player player = players.get(index);
            Table row = ScreenUI.createRow(list.getRows());
            row.pad(2f, 6f, 2f, 10f);
            row.add(new PlayerPortrait(player, viewed)).size(38f).padRight(8f);
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(48f).height(22f).padRight(10f);
            row.add(ExpansionStage.text(game.skin, player.getName(), ScreenUI.TEXT_BODY, Color.WHITE, Align.left)).growX().minWidth(0f);
            row.add(ExpansionStage.text(game.skin, String.valueOf(player.getOverall()), ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.right)).width(40f);
            list.add(row).growX().height(44f).padBottom(2f).row();
        }
        if (players.isEmpty()) list.add(ScreenUI.createSubtitle(game.skin, "O elenco começa na primeira escolha.")).pad(16f);
        roster.add(scroll(list)).grow().minHeight(0f);
    }

    private Table panel(String title) {
        Table panel = ScreenUI.createPanel();
        panel.pad(12f, 14f, 10f, 10f);
        panel.top();
        if (title != null) panel.add(ScreenUI.createSectionTitle(game.skin, title)).growX().left().padBottom(8f).row();
        return panel;
    }

    private ScrollPane scroll(Table table) {
        ScrollPane scroll = new ScrollPane(table, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        return scroll;
    }

    private static TextButton add(Table actions, final TextButton button, float width, final Runnable action) {
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!button.isDisabled()) action.run(); }
        });
        actions.add(button).width(width).height(50f).padLeft(10f);
        return button;
    }
}
