package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.LeagueExpansionService;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.OffseasonPhase;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayoffSeries;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.world.StadiumBackdrop;
import io.github.some_example_name.world.StadiumScene;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Painel da off season: a base da carreira entre a final e a nova temporada. */
public class OffSeasonScreen implements Screen {
    private static final Locale BRAZIL = new Locale("pt", "BR");
    private static final int ROSTER = 26;

    private final Main game;
    private final Club club;
    private final Stage stage;
    /** Só planos de trás dos gols: nas laterais, coberturas e refletores tapam o campo. */
    private static final float[] CAMERA_YAWS = {92f, 270f, 116f, 292f, 100f, 256f, 120f, 280f, 108f, 264f};
    private final StadiumBackdrop backdrop = new StadiumBackdrop();

    public OffSeasonScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override
    public void show() {
        if (LeagueExpansionService.isPending(game.league)) {
            LeagueExpansionService.prepare(game.league, game.league.getCurrentSeason() + 1);
        }
        Gdx.input.setInputProcessor(stage);
        // A abertura desce do alto até o estádio do clube, aceso e vazio depois do campeonato.
        backdrop.stadium(StadiumScene.Spec.of(club, game.league.getCurrentSeason()), .06f, true)
            .dim(.08f, .94f).shadeLeft(.86f).pace(.8f, 1.4f).shot(-30f, 46f, 1.05f, .07f, .10f).cut();
        refreshUI();
        IncomingTradeOfferDialog.showPending(stage, game, club);
    }

    // ---------------------------------------------------------------- montagem

    private void refreshUI() {
        ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        OffseasonPhase phase = currentPhase();
        backdrop.setFillParent(true);
        stage.addActor(backdrop);
        // Cada etapa tem o seu plano: ao avançar, a câmera voa de um para o outro.
        int step = phase.ordinal();
        backdrop.shot(CAMERA_YAWS[step % CAMERA_YAWS.length], 30f + step % 3 * 5f, .54f + step % 4 * .05f, .07f, .20f);

        Table page = ScreenUI.createPage(true);
        page.setFillParent(true);
        stage.addActor(page);
        TextButton advance = ScreenUI.createPrimaryButton(game.skin,
            phase == OffseasonPhase.NEW_SEASON ? "INICIAR TEMPORADA" : "AVANÇAR À PRÓXIMA ETAPA");
        advance.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        onClick(advance, () -> CareerOverlay.continueCareer(game, club, stage));
        advance.setWidth(315f);
        page.add(ScreenUI.createHeader(game.skin, "OFF SEASON " + (game.league.getCurrentSeason() + 1), today(), null, advance))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        page.add(createHero(phase)).growX().height(352f).padBottom(12f).row();
        page.add(createPhaseStrip(phase)).growX().height(178f).padBottom(12f).row();
        Table body = new Table();
        body.add(createFranchisePanel()).grow().uniformX().minWidth(0f).padRight(12f);
        body.add(createExpiringPlayers()).grow().uniformX().minWidth(0f).padRight(12f);
        body.add(createRosterNeeds()).grow().uniformX().minWidth(0f);
        page.add(body).grow().minHeight(0f);
        NavigationDrawer.attach(stage, game, club, NavigationDrawer.OFFSEASON_HOME);
        ScrollPositionMemory.restore(stage, getClass().getName());
        showActiveTask();
    }

    private String today() {
        Date date = game.league.getCurrentDate();
        if (date == null) return "";
        Calendar opening = Calendar.getInstance();
        opening.clear();
        opening.set(game.league.getCurrentSeason() + 1, Calendar.JANUARY, 1, 12, 0, 0);
        long days = Math.max(0L, Math.round((opening.getTimeInMillis() - date.getTime()) / 86_400_000d));
        return new SimpleDateFormat("d 'DE' MMMM", BRAZIL).format(date).toUpperCase(BRAZIL)
            + (days == 0 ? "" : days == 1 ? "  •  FALTA 1 DIA PARA A TEMPORADA" : "  •  FALTAM " + days + " DIAS PARA A TEMPORADA");
    }

    // ---------------------------------------------------------------- abertura

    /** O estádio do clube aparece inteiro aqui; o texto fica à esquerda e os cartões à direita. */
    private Table createHero(final OffseasonPhase phase) {
        ClubColors colors = ClubColors.of(club);
        Table hero = new Table();
        hero.setName("offseason-hero");
        hero.pad(6f, 12f, 10f, 4f);
        ClubCrest crest = new ClubCrest(club).glow(new Color(colors.accent.r, colors.accent.g, colors.accent.b, .42f));
        Motion.reveal(crest, .1f);
        hero.add(crest).size(270f).padRight(26f);

        Table copy = new Table();
        copy.left();
        Table chip = new Table();
        chip.background(StyleFactory.createRoundedPanel(new Color(.02f, .05f, .04f, .86f), colors.accent));
        chip.add(text(phase == OffseasonPhase.NEW_SEASON ? "TUDO PRONTO" : "ETAPA ATUAL  •  " + phase.date, ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left)).pad(5f, 14f, 5f, 14f);
        copy.add(chip).left().row();
        Label title = new Label(phase.title, game.skin, "font-title");
        title.setFontScale(1.35f);
        title.setColor(Color.WHITE);
        title.setEllipsis(true);
        copy.add(title).growX().minWidth(0f).padTop(4f).padBottom(2f).row();
        Label description = text(phase == OffseasonPhase.EXPANSION && club.getStartYear() == game.league.getCurrentSeason() + 1
            ? "Monte o primeiro elenco da sua franquia antes da estreia na WFL." : phase.description, ScreenUI.TEXT_VALUE, StyleFactory.CREME_AGED, Align.left);
        description.setEllipsis(false);
        description.setWrap(true);
        copy.add(description).growX().minWidth(0f).padBottom(16f).row();
        if (phase != OffseasonPhase.NEW_SEASON) {
            TextButton action = ScreenUI.createPrimaryButton(game.skin, phaseAvailable(phase) ? actionLabel(phase) : "ETAPA CONCLUÍDA");
            action.setName("offseason-open-phase");
            action.setDisabled(!phaseAvailable(phase));
            onClick(action, () -> openPhase(phase));
            copy.add(action).minWidth(340f).height(56f).left();
        }
        Motion.reveal(copy, .28f);
        hero.add(copy).growX().minWidth(0f).padRight(20f);

        Table cards = new Table();
        cards.add(createChampionCard()).growX().height(154f).padBottom(12f).row();
        cards.add(createNextCard(phase)).growX().height(154f);
        Motion.reveal(cards, .46f);
        hero.add(cards).width(400f);
        return hero;
    }

    private Table createChampionCard() {
        Club champion = champion();
        Table card = glass(StyleFactory.GOLD);
        if (champion != null) card.add(new ClubCrest(champion).glow(new Color(1f, .82f, .35f, .35f))).size(118f).padRight(16f);
        Table copy = new Table();
        copy.add(text("CAMPEÃO DE " + game.league.getCurrentSeason(), ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        Label name = wrappedTitle(champion == null ? "A definir" : champion.getName());
        copy.add(name).growX().minWidth(0f).padTop(3f);
        card.add(copy).growX().minWidth(0f);
        return card;
    }

    private Table createNextCard(OffseasonPhase phase) {
        OffseasonPhase next = phase.next();
        Table card = glass(StyleFactory.BORDER_STRONG);
        Table copy = new Table();
        copy.add(text(phase == next ? "PRÓXIMO PASSO" : "A SEGUIR  •  " + next.date, ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        copy.add(wrappedTitle(phase == next ? "Começar a temporada" : next.title)).growX().minWidth(0f).padTop(3f).padBottom(3f).row();
        Label description = ScreenUI.createSubtitle(game.skin, next.description);
        description.setWrap(true);
        copy.add(description).growX().minWidth(0f);
        card.add(copy).growX().minWidth(0f);
        return card;
    }

    private Label wrappedTitle(String value) {
        Label label = new Label(value.toUpperCase(BRAZIL), game.skin, "font-title");
        label.setFontScale(ScreenUI.TEXT_HEADING);
        label.setColor(Color.WHITE);
        label.setWrap(true);
        return label;
    }

    // ---------------------------------------------------------------- etapas

    /** As etapas em ordem, como os capítulos de um filme; só a atual pode ser aberta. */
    private ScrollPane createPhaseStrip(OffseasonPhase active) {
        ClubColors colors = ClubColors.of(club);
        Table strip = new Table();
        strip.left();
        int number = 0;
        for (final OffseasonPhase phase : OffseasonPhase.values()) {
            if (phase == OffseasonPhase.EXPANSION && !LeagueExpansionService.isExpansionYear(game.league.getCurrentSeason() + 1)) continue;
            number++;
            boolean current = phase == active, complete = phase.ordinal() < active.ordinal();
            Table card = new Table();
            card.top().left();
            Color base = new Color(current ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP);
            base.a = current ? .97f : .86f;
            card.background(StyleFactory.createRoundedPanel(base, current ? StyleFactory.GOLD : complete ? StyleFactory.DARK_GOLD : StyleFactory.BORDER_SUBTLE));
            card.pad(12f, 16f, 10f, 16f);
            Table top = new Table();
            Label index = new Label(complete ? "✓" : String.valueOf(number), game.skin, complete ? "font-bold" : "font-title");
            index.setFontScale(complete ? ScreenUI.TEXT_SUBTITLE : ScreenUI.TEXT_TITLE);
            index.setColor(current ? StyleFactory.SOFT_YELLOW : complete ? ScreenUI.SUCCESS : StyleFactory.TEXT_MUTED);
            top.add(index).left().expandX();
            top.add(text(phase.date, ScreenUI.TEXT_BODY, current ? StyleFactory.SOFT_YELLOW : StyleFactory.CREME_AGED, Align.right)).right();
            card.add(top).growX().height(34f).row();
            Label title = text(phase.title, current ? ScreenUI.TEXT_HEADING : ScreenUI.TEXT_VALUE, complete ? StyleFactory.TEXT_SECONDARY : Color.WHITE, Align.left);
            title.setEllipsis(false);
            title.setWrap(true);
            card.add(title).growX().minWidth(0f).padTop(6f).row();
            if (current) {
                Label description = ScreenUI.createSubtitle(game.skin, phase.description);
                description.setColor(StyleFactory.CREME_AGED);
                description.setWrap(true);
                card.add(description).growX().minWidth(0f).padTop(4f).row();
            }
            card.add().expandY().row();
            card.add(text(current ? "EM ANDAMENTO" : complete ? "CONCLUÍDA" : "EM BREVE", ScreenUI.TEXT_CAPTION,
                current ? StyleFactory.SOFT_YELLOW : complete ? ScreenUI.SUCCESS : StyleFactory.TEXT_MUTED, Align.left)).left().row();
            card.add(new Image(StyleFactory.createSolid(current ? colors.accent : complete ? StyleFactory.GOLD : StyleFactory.TRACK)))
                .growX().height(5f).padTop(6f);
            if (current) {
                card.setName("offseason-active-task");
                card.setTouchable(Touchable.enabled);
                onClick(card, () -> { if (phase != OffseasonPhase.NEW_SEASON && phaseAvailable(phase)) openPhase(phase); });
            }
            strip.add(card).width(current ? 372f : 202f).growY().padRight(10f);
        }
        ScrollPane scroll = new ScrollPane(strip, game.skin);
        scroll.setName("offseason-tasks");
        scroll.setScrollingDisabled(false, true);
        scroll.setFadeScrollBars(true);
        return scroll;
    }

    /** A fila é mais larga que a tela: a etapa atual precisa aparecer sem rolar, com a anterior ao lado. */
    private void showActiveTask() {
        ScrollPane tasks = stage.getRoot().findActor("offseason-tasks");
        Actor card = stage.getRoot().findActor("offseason-active-task");
        if (tasks == null || card == null) return;
        ((Table) stage.getRoot().findActor(ScreenUI.CAREER_PAGE)).validate();
        tasks.validate();
        // A posição guardada de outra etapa não vale mais do que a etapa de agora.
        tasks.clearActions();
        tasks.setScrollX(card.getX() - 212f);
        tasks.updateVisualScroll();
    }

    // ---------------------------------------------------------------- situação do clube

    private Table createFranchisePanel() {
        ClubFinance finance = club.getFinance();
        int year = game.league.getCurrentSeason() + 1;
        Table panel = section("SUA FRANQUIA");
        fact(panel, "Caixa", Money.format(finance.getBalance()), finance.getBalance() < 0 ? ScreenUI.DANGER : ScreenUI.SUCCESS);
        meter(panel, "Folha salarial", Money.format(finance.getAnnualPayroll()) + " de " + Money.format(finance.getSalaryCap()),
            finance.getAnnualPayroll() / (float) Math.max(1L, finance.getSalaryCap()),
            finance.getAnnualPayroll() > finance.getSalaryCap() ? ScreenUI.DANGER : StyleFactory.GOLD);
        meter(panel, "Elenco", club.getSquad().size() + " de " + ROSTER, club.getSquad().size() / (float) ROSTER, StyleFactory.INFO);
        fact(panel, "Escolhas de " + year, "1ª rodada: " + picks(year, 1) + "   2ª rodada: " + picks(year, 2), StyleFactory.INFO);
        int change = club.getLastReputationChange();
        fact(panel, "Reputação", club.describeReputation(), change > 0 ? ScreenUI.SUCCESS : change < 0 ? ScreenUI.DANGER : StyleFactory.SOFT_YELLOW);
        int expiring = 0;
        for (StaffRole role : StaffRole.values()) {
            StaffMember member = club.getStaffMember(role);
            // Contratos que terminam nesta temporada já exigem decisão nesta Off Season.
            if (member != null && member.getContractEndYear() <= game.league.getCurrentSeason()) expiring++;
        }
        fact(panel, "Comissão técnica", expiring == 0 ? "Contratos em dia" : expiring + (expiring == 1 ? " contrato vencendo" : " contratos vencendo"),
            expiring == 0 ? ScreenUI.SUCCESS : ScreenUI.WARNING);
        return panel;
    }

    private long picks(int year, int round) {
        return club.getDraftPicks().stream().filter(pick -> pick.getYear() == year && pick.getRound() == round && pick.isAvailableForTrade(game.league)).count();
    }

    private void fact(Table panel, String name, String value, Color color) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, name)).left().padRight(10f);
        row.add(text(value, ScreenUI.TEXT_BODY, color, Align.right)).growX().minWidth(0f);
        panel.add(row).growX().expandY().row();
    }

    private void meter(Table panel, String name, String value, float share, Color color) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, name)).left().padRight(10f);
        row.add(text(value, ScreenUI.TEXT_BODY, Color.WHITE, Align.right)).growX().minWidth(0f).row();
        row.add(ExpansionStage.bar(share, 9f, color)).colspan(2).growX().height(9f).padTop(4f);
        panel.add(row).growX().expandY().row();
    }

    private Table createExpiringPlayers() {
        List<Player> players = new ArrayList<>();
        for (Player player : club.getSquad()) if (player.getRemainingContractYears(game.league.getContractSeason()) <= 1) players.add(player);
        players.sort(Comparator.comparingInt(Player::getOverall).reversed());
        Table panel = section("CONTRATOS A REVISAR (" + players.size() + ")");
        Table list = new Table();
        list.top();
        for (final Player player : players) {
            Table row = ScreenUI.createRow(list.getRows());
            row.pad(3f, 8f, 3f, 12f);
            row.add(new PlayerPortrait(player, club)).size(46f).padRight(10f);
            row.add(text(player.getName(), ScreenUI.TEXT_BODY, Color.WHITE, Align.left)).growX().minWidth(0f);
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(48f).height(23f);
            row.add(text(String.valueOf(player.getOverall()), ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.center)).width(48f);
            row.add(text(Money.format(player.getAnnualSalary()), ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED, Align.right)).width(112f);
            list.add(row).growX().height(52f).padBottom(3f).row();
        }
        if (players.isEmpty()) list.add(ScreenUI.createSubtitle(game.skin, "Nenhum contrato próximo do fim.")).pad(16f);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f).row();
        TextButton contracts = ScreenUI.createSecondaryButton(game.skin, "GERENCIAR CONTRATOS");
        contracts.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        onClick(contracts, () -> game.setScreen(new ContractRenewalScreen(game, club)));
        panel.add(contracts).growX().height(40f).padTop(8f);
        return panel;
    }

    private Table createRosterNeeds() {
        Table panel = section("COBERTURA DO ELENCO");
        String[] groups = {"GK", "DEF", "MEI", "ATA"}, names = {"Goleiros", "Defesa", "Meio-campo", "Ataque"};
        int[] targets = {2, 7, 6, 5};
        for (int index = 0; index < groups.length; index++) {
            final String group = groups[index];
            int count = 0, best = 0;
            for (Player player : club.getSquad()) {
                if (!player.canPlay() || !ExpansionStage.group(player).equals(group)) continue;
                count++;
                best = Math.max(best, player.getOverall());
            }
            boolean thin = count < targets[index];
            Table row = new Table();
            row.add(text(names[index], ScreenUI.TEXT_VALUE, Color.WHITE, Align.left)).left();
            row.add(ScreenUI.createSubtitle(game.skin, best == 0 ? "" : "melhor: " + best)).left().padLeft(12f).expandX();
            row.add(text(count + " de " + targets[index], ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED, Align.right)).padRight(14f);
            row.add(text(thin ? "REFORÇAR" : "COBERTO", ScreenUI.TEXT_CAPTION, thin ? ScreenUI.WARNING : ScreenUI.SUCCESS, Align.right)).width(92f).row();
            row.add(ExpansionStage.bar(count / (float) targets[index], 9f, thin ? ScreenUI.WARNING : ScreenUI.SUCCESS)).colspan(4).growX().height(9f).padTop(5f);
            panel.add(row).growX().expandY().row();
        }
        return panel;
    }

    private Table section(String title) {
        Table panel = glass(StyleFactory.BORDER_SOFT);
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, title)).growX().left().padBottom(8f).row();
        return panel;
    }

    /** Painel translúcido, para o estádio continuar aparecendo por trás. */
    private static Table glass(Color border) {
        Table panel = new Table();
        Color shade = new Color(StyleFactory.SURFACE_DEEP);
        shade.a = .86f;
        panel.background(StyleFactory.createRoundedPanel(shade, border));
        panel.pad(12f, 16f, 12f, 16f);
        return panel;
    }

    private Label text(String value, float scale, Color color, int align) { return ExpansionStage.text(game.skin, value, scale, color, align); }

    private static void onClick(final Actor actor, final Runnable action) {
        actor.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!(actor instanceof TextButton) || !((TextButton) actor).isDisabled()) action.run();
            }
        });
    }

    private Club champion() {
        for (PlayoffSeries series : game.league.getPlayoffSeries()) {
            if ("F".equals(series.getId()) && series.getWinner() != null) return series.getWinner();
        }
        return null;
    }

    // ---------------------------------------------------------------- andamento

    private OffseasonPhase currentPhase() { return OffseasonPhase.current(game.league); }

    private String actionLabel(OffseasonPhase phase) {
        switch (phase) {
            case EXPANSION: return club.getStartYear() == game.league.getCurrentSeason() + 1
                ? "FORMAR ELENCO / EXPANSION DRAFT" : "PROTEGER ELENCO / EXPANSION DRAFT";
            case STAFF: return "IR PARA STAFF";
            case TRADES: return "IR PARA TROCAS";
            case OFFERS: return "FAZER PROPOSTAS";
            case FREE_AGENCY: return "IR PARA FREE AGENCY";
            case LOTTERY: return "INICIAR LOTERIA";
            case SCOUTING: return "IR PARA PROSPECÇÃO";
            case WORKOUTS: return "IR PARA WORKOUTS";
            case DRAFT: return "IR PARA O DRAFT";
            case FINAL_HOST: return game.league.getFinalHostCity() == null ? "REALIZAR SORTEIO" : "VER RESULTADO";
            default: return "CONCLUÍDO";
        }
    }


    private boolean phaseAvailable(OffseasonPhase phase) {
        if (phase == OffseasonPhase.LOTTERY) return !game.league.isDraftLotteryCompleted();
        if (phase == OffseasonPhase.DRAFT) return game.league.isDraftLotteryCompleted() && !game.league.isDraftFinalized();
        if (phase == OffseasonPhase.FINAL_HOST) return game.league.isDraftFinalized();
        return true;
    }

    private void reviewDay() {
        game.collectFreeAgencyDecisions();
        if (game.league.getUnreadInboxCount() > 0)
            game.setScreen(new InboxScreen(game, club));
    }

    /** Usado pelo botão de continuar do menu lateral, a partir de qualquer tela. */
    void continueOffseason() {
        if (!IncomingTradeOfferDialog.showPending(stage, game, club)) advanceToNextPhase(currentPhase());
    }

    private void openPhase(OffseasonPhase phase) {
        switch (phase) {
            case EXPANSION: ExpansionDraftDialog.show(stage, game, club, this::refreshUI); break;
            case STAFF: game.setScreen(new StaffScreen(game, club)); break;
            case TRADES: game.setScreen(new TradeHubScreen(game, club)); break;
            case OFFERS:
            case FREE_AGENCY: game.setScreen(new FreeAgencyScreen(game, club)); break;
            case LOTTERY: game.setScreen(new DraftLotteryScreen(game, club)); break;
            case SCOUTING:
            case WORKOUTS: game.setScreen(new DraftScoutingScreen(game, club, game.draftScoutManager)); break;
            case DRAFT: game.setScreen(new DraftScreen(game, club, game.draftScoutManager)); break;
            case FINAL_HOST: game.setScreen(new FinalHostDrawScreen(game, club)); break;
            default: break;
        }
    }

    /** Avanço por marco: aplica todas as atividades diárias até o início da próxima fase. */
    private void advanceToNextPhase(OffseasonPhase phase) {
        if (LeagueExpansionService.isPending(game.league)) {
            openPhase(OffseasonPhase.EXPANSION);
            return;
        }
        if (phase == OffseasonPhase.LOTTERY && !game.league.isDraftLotteryCompleted()) {
            Dialog dialog = new GameDialog("LOTERIA OBRIGATÓRIA", game.skin) {
                @Override protected void result(Object object) {
                    if (Boolean.TRUE.equals(object)) game.setScreen(new DraftLotteryScreen(game, club));
                }
            };
            dialog.text("A ordem oficial do Draft precisa ser sorteada antes de avançar para os workouts.");
            dialog.button("IR PARA LOTERIA", true); dialog.button("VOLTAR", false);
            dialog.show(stage);
            return;
        }
        if (phase == OffseasonPhase.DRAFT && !game.league.isDraftFinalized()) {
            Dialog dialog = new GameDialog("DRAFT OBRIGATÓRIO", game.skin) {
                @Override protected void result(Object object) {
                    if (Boolean.TRUE.equals(object)) game.setScreen(new DraftScreen(game, club, game.draftScoutManager));
                }
            };
            dialog.text("Conclua o WFL Draft antes do sorteio da cidade da final.");
            dialog.button("IR PARA O DRAFT", true); dialog.button("VOLTAR", false);
            dialog.show(stage);
            return;
        }
        if (phase == OffseasonPhase.FINAL_HOST && game.league.getFinalHostCity() == null) {
            game.setScreen(new FinalHostDrawScreen(game, club));
            return;
        }
        Calendar target = Calendar.getInstance(); target.clear();
        int year = game.league.getCurrentSeason();
        switch (phase) {
            case STAFF: target.set(year, Calendar.NOVEMBER, 6, 12, 0, 0); break;
            case OFFERS: target.set(year, Calendar.NOVEMBER, io.github.some_example_name.model.SeasonCalendar.SIGNING_DAY, 12, 0, 0); break;
            case SCOUTING: target.set(year, Calendar.DECEMBER, 1, 12, 0, 0); break;
            case LOTTERY: target.set(year, Calendar.DECEMBER, 2, 12, 0, 0); break;
            case WORKOUTS: target.set(year, Calendar.DECEMBER, 20, 12, 0, 0); break;
            case DRAFT: target.set(year, Calendar.DECEMBER, 21, 12, 0, 0); break;
            case FINAL_HOST: target.set(year, Calendar.DECEMBER, 22, 12, 0, 0); break;
            case FREE_AGENCY: target.set(year, Calendar.DECEMBER, 26, 12, 0, 0); break;
            case TRADES: target.set(year + 1, Calendar.JANUARY, 1, 12, 0, 0); break;
            default: target.set(year + 1, Calendar.JANUARY, 1, 12, 0, 0); break;
        }
        while ("OFFSEASON".equals(game.league.getCurrentStage()) && game.league.getCurrentDate() != null && game.league.getCurrentDate().before(target.getTime())) {
            CareerOverlay.advanceOneDay(game, club);
        }
        if (game.freeAgencyService != null && game.freeAgencyService.hasUnseenSigningDay()) {
            game.setScreen(new FreeAgencyScreen(game, club));
            return;
        }
        if ("OFFSEASON".equals(game.league.getCurrentStage())) {
            refreshUI();
            if (!TradeSearchDialog.receiveOffer(stage, game, club, this::reviewDay)) reviewDay();
        } else {
            game.setScreen(new ClubManagementScreen(game, club));
        }
    }



    @Override public void render(float delta) { Gdx.gl.glClearColor(0f, 0f, 0f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() { stage.dispose(); backdrop.dispose(); }
}
