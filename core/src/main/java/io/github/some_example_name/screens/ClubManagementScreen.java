package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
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
import io.github.some_example_name.model.BoardObjectiveService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.InfoTooltips;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Elenco: quem são os jogadores, como estão agora e o que pede uma decisão. */
public class ClubManagementScreen implements Screen {
    private static final float SIDE_WIDTH = 470f;
    private static final int FIELD_SIZE = 412;
    private static final int LOW_CONDITION = 65;
    private static final int LOW_MORALE = 45;
    private static final int MINIMUM_SQUAD = 23;

    /** Cada visão mostra um assunto; número, posição e nome estão em todas. */
    private static final String[] VIEWS = {"GERAL", "TEMPORADA", "CONTRATOS"};
    private static final String[][] COLUMNS = {
        {"SITUAÇÃO", "ID.", "OVR", "HOJE", "FÍSICO", "MORAL", "J", "G", "A", "NOTA"},
        {"J", "MIN", "G", "A", "CA", "CV", "NOTA", "EVOL."},
        {"ID.", "OVR", "PAPEL", "SALÁRIO/ANO", "ATÉ"}
    };

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Texture fieldTexture;
    private final Texture clubLogoTexture;

    private int view;
    private String positionFilter = "TODOS";
    private String playerSearch = "";
    private final TableSort<Player> sort = new TableSort<Player>()
        .column("#", Comparator.comparingInt(Player::getSquadNumber))
        .column("POS", TableSort.POSITION)
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("SITUAÇÃO", Comparator.comparingInt(this::situationOrder))
        .column("ID.", Comparator.comparingInt(Player::getAge))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("HOJE", Comparator.comparingInt(ClubManagementScreen::effective))
        .column("FÍSICO", Comparator.comparingInt(Player::getFatigue))
        .column("MORAL", Comparator.comparingInt(Player::getMorale))
        .column("J", Comparator.comparingInt(Player::getSeasonAppearances))
        .column("MIN", Comparator.comparingInt(Player::getSeasonMinutes))
        .column("G", Comparator.comparingInt(Player::getSeasonGoals))
        .column("A", Comparator.comparingInt(Player::getSeasonAssists))
        .column("CA", Comparator.comparingInt(Player::getSeasonYellowCards))
        .column("CV", Comparator.comparingInt(Player::getSeasonRedCards))
        .column("NOTA", Comparator.comparingDouble(Player::getSeasonAverageRating))
        .column("EVOL.", Comparator.comparingInt(Player::getSeasonOverallGrowth))
        .column("PAPEL", Comparator.comparing(Player::getSquadRole))
        .column("SALÁRIO/ANO", Comparator.comparingLong(Player::getAnnualSalary))
        .column("ATÉ", Comparator.comparingInt(Player::getContractEndYear))
        .startWith("OVR", false);

    public ClubManagementScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        stage = new Stage(new ResponsiveViewport());
        fieldTexture = new Texture(Gdx.files.internal("campo.png"));
        clubLogoTexture = loadLogo(club);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
        // Lesões e expulsões da partida só aparecem depois de voltar ao elenco.
        showNextPostMatchSquadAlert();
    }

    // =========================================================
    // ALERTAS PÓS-PARTIDA
    // =========================================================

    private void showNextPostMatchSquadAlert() {
        final MatchEvent alert = game.consumeSquadAlert();

        if (alert == null) {
            BoardReviewDialog.showDue(stage, game, club);
            return;
        }

        final boolean injury =
            "LESIONADO".equals(alert.type);

        Dialog dialog = new GameDialog(
            "",
            game.skin
        ) {
            @Override
            protected void result(Object object) {
                if (Boolean.TRUE.equals(object)) {
                    game.setScreen(
                        new TacticsScreen(
                            game,
                            club
                        )
                    );
                    return;
                }

                /* Se houver mais de uma ocorrência, elas aparecem em ordem. */
                showNextPostMatchSquadAlert();
            }
        };

        dialog.setModal(true);
        dialog.setName(injury ? "post-match-medical-dialog" : "post-match-suspension-dialog");
        dialog.setMovable(false);
        dialog.setResizable(false);

        Color accent = injury
            ? ScreenUI.WARNING
            : ScreenUI.DANGER;

        Table content = dialog.getContentTable();
        content.clear();
        content.background(
            StyleFactory.createDialogBoard()
        );
        content.pad(28f, 36f, 24f, 36f);

        Label title = new Label(
            injury
                ? "DIAGNÓSTICO MÉDICO"
                : "EXPULSÃO CONFIRMADA",
            game.skin,
            "font-title"
        );
        title.setFontScale(ScreenUI.TEXT_TITLE);
        title.setColor(accent);
        title.setAlignment(Align.center);

        Label minute = new Label(
            "OCORRÊNCIA DA PARTIDA • " + alert.minute + "'",
            game.skin,
            "font-bold"
        );
        minute.setFontScale(ScreenUI.TEXT_BODY);
        minute.setColor(StyleFactory.SOFT_YELLOW);
        minute.setAlignment(Align.center);

        String injuredName = injury && alert.getInjuredPlayer() != null
            ? alert.getInjuredPlayer().getName().toUpperCase()
            : "JOGADOR DO ELENCO";
        String diagnosis = injury && alert.hasInjuryDiagnosis()
            ? injuredName + "\n\nDIAGNÓSTICO: " + alert.getDiagnosedInjury()
                + "\nPREVISÃO DE RETORNO: " + alert.getDiagnosedDaysOut()
                + (alert.getDiagnosedDaysOut() == 1 ? " DIA" : " DIAS")
            : alert.description != null
                ? alert.description
                : "Um jogador do seu clube sofreu uma ocorrência grave.";

        Label description = new Label(
            diagnosis,
            game.skin
        );
        description.setFontScale(ScreenUI.TEXT_VALUE);
        description.setColor(Color.WHITE);
        description.setAlignment(Align.center);
        description.setWrap(true);

        Label nextStep = new Label(
            injury
                ? "O laudo foi concluído após a partida. Ajuste a escalação se necessário."
                : "O jogador cumprirá suspensão; revise sua escalação antes da próxima partida.",
            game.skin
        );
        nextStep.setFontScale(ScreenUI.TEXT_BODY);
        nextStep.setColor(ScreenUI.MUTED_TEXT);
        nextStep.setAlignment(Align.center);
        nextStep.setWrap(true);

        content.add(title)
            .width(760f)
            .center()
            .padBottom(9f)
            .row();

        content.add(minute)
            .width(760f)
            .center()
            .padBottom(13f)
            .row();

        content.add(description)
            .width(730f)
            .center()
            .padBottom(13f)
            .row();

        content.add(nextStep)
            .width(730f)
            .center();

        TextButton continueButton = ScreenUI.createInteractiveButton(
            "CONTINUAR NO ELENCO",
            game.skin
        );
        continueButton.setName("medical-continue-button");
        continueButton.getLabel().setFontScale(ScreenUI.TEXT_VALUE);

        TextButton lineupButton = ScreenUI.createPrimaryButton(
            game.skin,
            "AJUSTAR ESCALAÇÃO"
        );
        lineupButton.setName("medical-lineup-button");
        lineupButton.getLabel().setFontScale(ScreenUI.TEXT_VALUE);

        dialog.getButtonTable().defaults().minWidth(245f).height(54f).pad(10f, 8f, 10f, 8f);
        dialog.button(continueButton, false);
        dialog.button(lineupButton, true);
        dialog.show(stage);
    }

    // =========================================================
    // PÁGINA
    // =========================================================

    private void refreshUI() {
        club.ensureSquadNumbers();
        ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        Table page = ScreenUI.createPage(true);
        page.setFillParent(true);
        page.background(game.background);
        stage.addActor(page);
        boolean offseason = "OFFSEASON".equals(game.league.getCurrentStage());
        // O cartão da próxima partida ocupa o canto direito do topo.
        page.add(ScreenUI.createHeader(game.skin, "ELENCO", club.getName().toUpperCase(Locale.ROOT), clubLogoTexture))
            .growX().height(ScreenUI.HEADER_HEIGHT).padRight(offseason ? 0f : CareerOverlay.MATCH_CARD_RESERVE).padBottom(14f).row();
        page.add(createStatusBar()).growX().height(68f).padBottom(12f).row();

        Table left = new Table();
        left.add(createBoardStrip()).growX().minWidth(0f).height(50f).padBottom(10f).row();
        left.add(createRosterPanel()).grow().minHeight(0f);
        Table right = new Table();
        right.add(createFieldPanel()).growX().padBottom(10f).row();
        right.add(createAttentionPanel()).grow().minHeight(0f);
        Table body = new Table();
        body.add(left).grow().minWidth(0f).padRight(12f);
        body.add(right).width(SIDE_WIDTH).growY();
        page.add(body).grow().minHeight(0f);

        NavigationDrawer.attach(stage, game, club, "ELENCO");
        CareerOverlay.attach(stage, game, club, true);
        ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createStatusBar() {
        List<Player> squad = club.getSquad();
        int unavailable = 0, condition = 0, morale = 0, age = 0;
        for (Player player : squad) {
            if (!player.canPlay()) unavailable++;
            condition += player.getFatigue();
            morale += player.getMorale();
            age += player.getAge();
        }
        int size = Math.max(1, squad.size());
        long payroll = club.getFinance().getAnnualPayroll(), cap = club.getFinance().getSalaryCap();
        Table bar = new Table();
        status(bar, "JOGADORES", squad.size() + " / 26", squad.size() >= MINIMUM_SQUAD ? ScreenUI.SUCCESS : ScreenUI.WARNING);
        status(bar, "OVERALL", String.valueOf(Math.round(club.getOverall())), StyleFactory.GOLD);
        status(bar, "IDADE MÉDIA", String.format(Locale.US, "%.1f", age / (float) size), StyleFactory.CREME_AGED);
        status(bar, "FÍSICO MÉDIO", condition / size + "%", level(condition / size, 80, 50));
        status(bar, "MORAL MÉDIA", String.valueOf(morale / size), level(morale / size, 70, LOW_MORALE));
        status(bar, "INDISPONÍVEIS", String.valueOf(unavailable), unavailable == 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER);
        bar.add(ScreenUI.createStatusBox(game.skin, "FOLHA / TETO", Money.format(payroll) + " / " + Money.format(cap),
            payroll <= cap ? ScreenUI.SUCCESS : ScreenUI.WARNING)).width(330f).growY().padLeft(8f);
        return bar;
    }

    private void status(Table bar, String title, String value, Color color) {
        bar.add(ScreenUI.createStatusBox(game.skin, title, value, color)).grow().uniformX().minWidth(0f)
            .padLeft(bar.getCells().size == 1 ? 0f : 8f);
    }

    /** Faixa de uma linha; o detalhe dos objetivos fica na tela da Diretoria. */
    private Table createBoardStrip() {
        BoardObjectiveService.Evaluation evaluation =
            BoardObjectiveService.evaluate(game.league, club, game.managerCareer);
        int confidence = evaluation.getConfidence();
        Color color = BoardScreen.confidenceColor(confidence);

        Table strip = ScreenUI.createPanel();
        strip.setName("board-strip");
        strip.pad(6f, 14f, 6f, 14f);
        strip.add(ScreenUI.createBoldValue(game.skin, "DIRETORIA", StyleFactory.SOFT_YELLOW, Align.left)).padRight(18f);
        strip.add(ScreenUI.createBoldValue(game.skin, evaluation.getStatus(), color, Align.left)).padRight(18f);
        strip.add(MatchBar.progress(color, confidence)).growX().minWidth(0f).height(10f).padRight(14f);
        strip.add(ScreenUI.createBoldValue(game.skin, confidence + "%", color, Align.right)).padRight(24f);
        strip.add(ScreenUI.createSubtitle(game.skin, evaluation.getCompleted() + " de "
            + evaluation.getObjectives().size() + " objetivos cumpridos")).padRight(24f);
        strip.add(ScreenUI.createBoldValue(game.skin, "VER OBJETIVOS  →", StyleFactory.CREME_AGED, Align.right));
        opens(strip, () -> new BoardScreen(game, club));
        return strip;
    }

    // =========================================================
    // TABELA
    // =========================================================

    private Table createRosterPanel() {
        Table panel = ScreenUI.createPanel();
        panel.pad(10f, 12f, 10f, 12f);
        panel.top();

        Table tools = new Table();
        for (int index = 0; index < VIEWS.length; index++) {
            final int option = index;
            TextButton tab = ScreenUI.createSecondaryButton(game.skin, VIEWS[index]);
            tab.setName("squad-view-" + VIEWS[index]);
            ScreenUI.setSelected(tab, index == view);
            tab.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { show(option); }
            });
            tools.add(tab).width(140f).height(38f).padRight(6f);
        }
        tools.add().expandX();
        final TextField search = new TextField(playerSearch, game.skin);
        search.setMessageText("Buscar jogador...");
        search.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                playerSearch = search.getText();
                ScrollPane list = stage.getRoot().findActor("squad-list");
                if (list != null) list.setActor(createSquadTable());
            }
        });
        tools.add(search).width(200f).height(38f).padRight(8f);
        final SelectBox<String> filter = ScreenUI.createSelectBox(game.skin);
        filter.setItems("TODOS", "TITULARES", "INDISPONÍVEIS", "GOLEIROS", "DEFESA", "MEIO-CAMPO", "ATAQUE");
        filter.setSelected(positionFilter);
        filter.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                positionFilter = filter.getSelected();
                refreshUI();
            }
        });
        tools.add(filter).width(190f).height(38f);
        panel.add(tools).growX().padBottom(8f).row();

        ScrollPane scroll = new ScrollPane(createSquadTable(), game.skin);
        scroll.setName("squad-list");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f);
        stage.setScrollFocus(scroll);
        return panel;
    }

    private void show(int option) {
        view = option;
        boolean kept = "#".equals(sort.getActive()) || "POS".equals(sort.getActive()) || "JOGADOR".equals(sort.getActive());
        for (String column : COLUMNS[view]) kept |= column.equals(sort.getActive());
        if (!kept) sort.select(view == 1 ? "NOTA" : "OVR", false);
        refreshUI();
    }

    private Table createSquadTable() {
        Table table = new Table();
        table.top();
        Table header = ScreenUI.createTableHeaderRow();
        header.add(sort.header(game.skin, "#", Align.center, this::refreshUI)).width(46f);
        header.add(sort.header(game.skin, "POS", Align.center, this::refreshUI)).width(64f);
        header.add(sort.header(game.skin, "JOGADOR", Align.left, this::refreshUI)).width(200f);
        for (String column : COLUMNS[view]) {
            header.add(sort.header(game.skin, column, Align.center, this::refreshUI)).width(columnWidth(column));
        }
        table.add(header).growX().height(42f).row();

        List<Player> players = new ArrayList<>();
        String query = playerSearch.trim().toLowerCase(Locale.ROOT);
        for (Player player : club.getSquad()) {
            if (player.getName().toLowerCase(Locale.ROOT).contains(query) && matchesFilter(player)) players.add(player);
        }
        sort.sort(players);
        for (int index = 0; index < players.size(); index++) {
            table.add(createPlayerRow(players.get(index), index)).growX().height(41f).row();
        }
        if (players.isEmpty()) {
            table.add(ScreenUI.createSubtitle(game.skin, "Ninguém no elenco corresponde a este filtro.")).pad(24f);
        }
        ScreenUI.alignColumns(table, 2);
        return table;
    }

    private Table createPlayerRow(final Player player, int index) {
        Table row = ScreenUI.createRow(index);
        row.add(bold(String.valueOf(player.getSquadNumber()), StyleFactory.SOFT_YELLOW)).width(46f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(64f).height(28f);
        Label name = ScreenUI.createBoldValue(game.skin, player.getName() + (club.getCaptain() == player ? "  (C)" : ""),
            player.canPlay() ? Color.WHITE : ScreenUI.DANGER, Align.left);
        name.setEllipsis(true);
        row.add(name).width(200f).padLeft(10f);
        for (String column : COLUMNS[view]) row.add(cell(player, column)).width(columnWidth(column));
        opens(row, () -> new PlayerProfileScreen(game, club, player));
        return row;
    }

    private static float columnWidth(String column) {
        switch (column) {
            case "SITUAÇÃO": return 118f;
            case "FÍSICO": return 118f;
            case "MORAL": return 72f;
            case "SALÁRIO/ANO": return 140f;
            case "PAPEL": return 170f;
            case "OVR": case "HOJE": case "NOTA": case "EVOL.": case "MIN": return 66f;
            case "ATÉ": return 92f;
            default: return 50f;
        }
    }

    private Actor cell(Player player, String column) {
        switch (column) {
            case "SITUAÇÃO": return situation(player);
            case "ID.": return plain(String.valueOf(player.getAge()));
            case "OVR": return bold(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW);
            case "HOJE":
                int today = effective(player);
                Label form = bold(String.valueOf(today), today < player.getOverall() ? ScreenUI.WARNING : Color.WHITE);
                form.setTouchable(Touchable.enabled);
                return InfoTooltips.attach(form, game.skin, "Rendimento hoje", today + " de " + player.getOverall(), "Condição física", "Moral");
            case "FÍSICO": return condition(player.getFatigue());
            case "MORAL":
                Label morale = bold(player.getMorale() + " " + player.getMoraleTrendSymbol(), level(player.getMorale(), 75, LOW_MORALE));
                morale.setTouchable(Touchable.enabled);
                return InfoTooltips.attach(morale, game.skin, "Moral", moraleTooltip(player));
            case "J": return plain(String.valueOf(player.getSeasonAppearances()));
            case "MIN": return plain(String.valueOf(player.getSeasonMinutes()));
            case "G": return plain(String.valueOf(player.getSeasonGoals()));
            case "A": return plain(String.valueOf(player.getSeasonAssists()));
            case "CA": return plain(String.valueOf(player.getSeasonYellowCards()));
            case "CV": return bold(String.valueOf(player.getSeasonRedCards()), player.getSeasonRedCards() > 0 ? ScreenUI.DANGER : Color.WHITE);
            case "NOTA":
                if (player.getSeasonRatingMatches() == 0) return bold("—", ScreenUI.MUTED_TEXT);
                double rating = player.getSeasonAverageRating();
                return bold(String.format(Locale.US, "%.1f", rating),
                    rating >= 7d ? ScreenUI.SUCCESS : rating >= 6d ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER);
            case "EVOL.":
                int growth = player.getSeasonOverallGrowth();
                return bold((growth > 0 ? "+" : "") + growth, growth > 0 ? ScreenUI.SUCCESS : growth < 0 ? ScreenUI.DANGER : ScreenUI.MUTED_TEXT);
            case "PAPEL": return plain(player.getSquadRole().getLabel());
            case "SALÁRIO/ANO": return plain(Money.format(player.getAnnualSalary()));
            default:
                int remaining = player.getContractEndYear() - game.league.getCurrentSeason();
                return bold(String.valueOf(player.getContractEndYear()),
                    remaining <= 0 ? ScreenUI.DANGER : remaining == 1 ? ScreenUI.WARNING : ScreenUI.SUCCESS);
        }
    }

    private Actor situation(Player player) {
        if (player.isInjured()) return ScreenUI.createBadge(game.skin, "LESÃO " + player.getInjuryDaysRemaining() + "D", StyleFactory.WINE_RED);
        if (player.isSuspended()) return ScreenUI.createBadge(game.skin, "SUSP. " + player.getSuspendedMatches() + "J", StyleFactory.WINE_RED);
        if (isStarter(player)) return bold("TITULAR", ScreenUI.SUCCESS);
        return club.getBenchPlayers().contains(player) ? bold("BANCO", StyleFactory.CREME_AGED) : bold("RESERVA", ScreenUI.MUTED_TEXT);
    }

    private int situationOrder(Player player) {
        if (!player.canPlay()) return 0;
        return isStarter(player) ? 3 : club.getBenchPlayers().contains(player) ? 2 : 1;
    }

    private Table condition(int value) {
        Color color = level(value, 80, 50);
        Table cell = new Table();
        cell.add(MatchBar.progress(color, value)).growX().minWidth(0f).height(7f).padRight(8f);
        cell.add(bold(value + "%", color)).width(48f);
        return cell;
    }

    private boolean matchesFilter(Player player) {
        switch (positionFilter) {
            case "TITULARES": return isStarter(player);
            case "INDISPONÍVEIS": return !player.canPlay();
            case "GOLEIROS": return player.getPositionWeight() == 1;
            case "DEFESA": return player.getPositionWeight() == 2;
            case "MEIO-CAMPO": return player.getPositionWeight() == 3;
            case "ATAQUE": return player.getPositionWeight() == 4;
            default: return true;
        }
    }

    // =========================================================
    // O QUE PEDE DECISÃO
    // =========================================================

    private interface Destination { Screen create(); }

    /** Só o que o jogador pode resolver agora, cada linha levando à tela certa. */
    private Table createAttentionPanel() {
        Table panel = ScreenUI.createPanel();
        panel.setName("squad-attention");
        panel.top().left();
        panel.pad(12f, 14f, 10f, 14f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "PRECISA DE ATENÇÃO")).growX().left().padBottom(8f).row();
        Table list = new Table();
        list.top();

        int out = 0, tired = 0, unhappy = 0, expiring = 0;
        for (Player player : club.getSquad()) {
            if (isStarter(player) && !player.canPlay()) out++;
            else if (isStarter(player) && player.getFatigue() < LOW_CONDITION) tired++;
            if (player.getMorale() < LOW_MORALE) unhappy++;
            if (player.getContractEndYear() <= game.league.getCurrentSeason()) expiring++;
        }
        DraftScoutManager scouts = game.draftScoutManager;
        int empty = club.getFormation() == null ? 11 : 0;
        for (int slot = 0; empty < 11 && slot < 11; slot++) if (club.getTacticsMap().get(slot) == null) empty++;
        if (empty > 0) attention(list, count(empty, "vaga sem titular", "vagas sem titular"), ScreenUI.DANGER, () -> new TacticsScreen(game, club));
        if (out > 0) attention(list, count(out, "titular indisponível", "titulares indisponíveis"), ScreenUI.DANGER, () -> new TacticsScreen(game, club));
        if (club.getSquad().size() < MINIMUM_SQUAD) attention(list, "Elenco abaixo de " + MINIMUM_SQUAD + " jogadores", ScreenUI.DANGER, () -> new FreeAgencyScreen(game, club));
        if (scouts != null && scouts.isIdle(game.league, game.draftClass)) {
            attention(list, "Ninguém em observação para o Draft", ScreenUI.WARNING, () -> new DraftScoutingScreen(game, club, scouts)).setName("squad-scouting-warning");
        }
        if (tired > 0) attention(list, count(tired, "titular cansado", "titulares cansados"), ScreenUI.WARNING, () -> new TacticsScreen(game, club));
        if (unhappy > 0) attention(list, count(unhappy, "jogador com moral baixa", "jogadores com moral baixa"), ScreenUI.WARNING, () -> new LockerRoomScreen(game, club));
        if (expiring > 0) attention(list, count(expiring, "contrato termina este ano", "contratos terminam este ano"), ScreenUI.WARNING, () -> new ContractRenewalScreen(game, club));
        if (scouts != null && !scouts.isIdle(game.league, game.draftClass) && scouts.getFreeSlots() > 0
            && io.github.some_example_name.model.SeasonCalendar.isScoutingOpen(game.league)) {
            attention(list, count(scouts.getFreeSlots(), "observação livre", "observações livres"), StyleFactory.CREME_AGED, () -> new DraftScoutingScreen(game, club, scouts));
        }
        if (list.getChildren().size == 0) {
            Label calm = ScreenUI.createBoldValue(game.skin, "Tudo em ordem por aqui.", ScreenUI.SUCCESS, Align.left);
            list.add(calm).growX().left().padTop(4f);
        }
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f).row();

        Player scorer = best(Comparator.comparingInt(Player::getSeasonGoals));
        Player assister = best(Comparator.comparingInt(Player::getSeasonAssists));
        if (scorer != null && scorer.getSeasonGoals() > 0) leader(panel, "ARTILHEIRO", scorer.getName() + "  •  " + scorer.getSeasonGoals());
        if (assister != null && assister.getSeasonAssists() > 0) leader(panel, "GARÇOM", assister.getName() + "  •  " + assister.getSeasonAssists());
        return panel;
    }

    private Table attention(Table list, String text, Color color, Destination destination) {
        Table row = new Table();
        row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.BORDER_SOFT));
        row.pad(4f, 12f, 4f, 12f);
        Label label = ScreenUI.createBoldValue(game.skin, text, color, Align.left);
        label.setFontScale(ScreenUI.TEXT_BODY);
        label.setEllipsis(true);
        row.add(label).growX().minWidth(0f).left();
        row.add(ScreenUI.createBoldValue(game.skin, "→", StyleFactory.CREME_AGED, Align.right));
        opens(row, destination);
        list.add(row).growX().height(38f).padBottom(5f).row();
        return row;
    }

    private void leader(Table panel, String title, String value) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, title)).left().padRight(10f);
        Label label = ScreenUI.createBoldValue(game.skin, value, StyleFactory.TEXT_PRIMARY, Align.right);
        label.setFontScale(ScreenUI.TEXT_BODY);
        label.setEllipsis(true);
        row.add(label).growX().minWidth(0f);
        panel.add(row).growX().height(27f).row();
    }

    private Player best(Comparator<Player> comparator) {
        return club.getSquad().stream().max(comparator).orElse(null);
    }

    private static String count(int amount, String one, String many) { return amount + " " + (amount == 1 ? one : many); }

    // =========================================================
    // ONZE INICIAL
    // =========================================================

    private Table createFieldPanel() {
        Table panel = ScreenUI.createPanel();
        panel.pad(10f, 14f, 12f, 14f);
        Formation formation = club.getFormation();
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, "TITULARES  •  " + (formation == null ? "SEM FORMAÇÃO" : formation.getName()))).left().expandX();
        TextButton edit = ScreenUI.createSecondaryButton(game.skin, "EDITAR");
        edit.setName("squad-edit-lineup");
        edit.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        opens(edit, () -> new TacticsScreen(game, club));
        heading.add(edit).width(104f).height(34f);
        panel.add(heading).growX().padBottom(8f).row();

        Stack field = new Stack();
        field.add(new Image(fieldTexture));
        if (formation == null) {
            Label label = new Label("Nenhuma formação escolhida.\nToque em EDITAR para montar o time.", game.skin, "font-bold");
            label.setFontScale(ScreenUI.TEXT_VALUE);
            label.setAlignment(Align.center);
            label.setColor(StyleFactory.SOFT_YELLOW);
            field.add(label);
        } else {
            Group players = new Group();
            List<String> slots = formation.getPositionSlots();
            for (int slot = 0; slot < Math.min(11, slots.size()); slot++) {
                players.addActor(createFieldPlayerCard(club.getTacticsMap().get(slot), slot, slots));
            }
            field.add(players);
        }
        panel.add(field).width(SIDE_WIDTH - 34f).height(FIELD_SIZE);
        return panel;
    }

    private Table createFieldPlayerCard(final Player player, int slot, List<String> slots) {
        String position = slots.get(slot);
        float width = SIDE_WIDTH - 34f;
        boolean problem = player == null || !player.canPlay();
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(new Color(.025f, .055f, .045f, .95f),
            problem ? ScreenUI.DANGER : player.getFatigue() < LOW_CONDITION ? ScreenUI.WARNING : StyleFactory.GOLD));
        card.setSize(86f, 48f);
        // O campo é estreito: o sobrenome identifica melhor que o começo do nome.
        String name = player == null ? "VAZIO" : player.getName().trim();
        card.add(fieldLabel(player == null ? name : name.substring(name.lastIndexOf(' ') + 1), Color.WHITE)).width(78f).row();
        card.add(fieldLabel(position + (player == null ? "" : "  " + player.getEffectiveOverallForPosition(position)), StyleFactory.SOFT_YELLOW)).width(78f);
        if (player != null) opens(card, () -> new PlayerProfileScreen(game, club, player));

        int line = line(position), before = 0, total = 0;
        for (int index = 0; index < slots.size(); index++) {
            if (line(slots.get(index)) != line) continue;
            if (index < slot) before++;
            total++;
        }
        float[] height = {.09f, .32f, .57f, .82f};
        card.setPosition((before + 1f) / (total + 1f) * width - card.getWidth() / 2f,
            height[line - 1] * FIELD_SIZE - card.getHeight() / 2f);
        return card;
    }

    private Label fieldLabel(String text, Color color) {
        Label label = bold(text, color);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.setEllipsis(true);
        return label;
    }

    private static int line(String position) {
        if ("GK".equals(position)) return 1;
        if (position.matches("CB|RB|LB|RWB|LWB")) return 2;
        return position.matches("CDM|CM|CAM|RM|LM") ? 3 : 4;
    }

    // =========================================================
    // APOIO
    // =========================================================

    private void opens(Actor actor, final Destination destination) {
        actor.setTouchable(Touchable.enabled);
        actor.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(destination.create()); }
        });
    }

    private boolean isStarter(Player player) { return club.getTacticsMap().containsValue(player); }

    private static int effective(Player player) { return player.getEffectiveOverallForPosition(player.getPosition()); }

    private static Color level(int value, int good, int bad) {
        return value >= good ? ScreenUI.SUCCESS : value >= bad ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    private Label bold(String text, Color color) { return ScreenUI.createBoldValue(game.skin, text, color, Align.center); }

    private Label plain(String text) { return ScreenUI.createValueLabel(game.skin, text, Color.WHITE, Align.center); }

    private String moraleTooltip(Player player) {
        StringBuilder text = new StringBuilder();
        text.append(player.getSquadRole().getLabel()).append(" • moral pessoal ").append(player.getPersonalMorale());
        int collective = club.getSquadMoraleModifier();
        text.append("\nAmbiente do elenco: ").append(collective >= 0 ? "+" : "").append(collective);
        List<Player.MoraleEvent> events = player.getRecentMoraleEvents();
        text.append(events.isEmpty() ? "\nSem alterações recentes." : "\n\nÚLTIMOS EVENTOS");
        for (Player.MoraleEvent event : events.subList(0, Math.min(5, events.size()))) {
            text.append("\n").append(event.getDelta() > 0 ? "+" : "").append(event.getDelta()).append("  ").append(event.getReason());
        }
        return text.toString();
    }

    private static Texture loadLogo(Club target) {
        String path = target.getLogoPath();
        return path != null && Gdx.files.internal(path).exists() ? ClubLogoAssets.load(path) : null;
    }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override public void dispose() {
        stage.dispose();
        fieldTexture.dispose();
        if (clubLogoTexture != null) clubLogoTexture.dispose();
    }
}
