package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.ClubLogoAssets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.ClubFacility;
import io.github.some_example_name.model.AiFacilityService;
import io.github.some_example_name.model.AiTradeService;
import io.github.some_example_name.model.AiStadiumRenovationService;
import io.github.some_example_name.model.IncomingTradeOfferService;
import io.github.some_example_name.model.LockerRoomService;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.InboxMessage;
import io.github.some_example_name.model.ScoutTarget;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.utils.DayAdvanceTransition;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * HUD persistente da carreira.
 *
 * Exibe:
 *
 * - Temporada
 * - Data
 * - Próxima partida
 * - Adversário
 * - Botão de avançar/jogar
 *
 * Também processa:
 *
 * - avanço diário
 * - scouting
 * - recuperação física
 * - partidas da IA
 * - fechamento financeiro mensal
 */
public final class CareerOverlay
    extends WidgetGroup {

    private static final Map<String, Texture> LOGOS =
        new HashMap<>();

    private final Main game;
    private final Club club;

    private final Table matchCard;
    private final Table dateCard;

    private final ImageTextButton advanceButton;
    private int lastUnreadCount = -1;

    // =========================================================
    // DIMENSÕES
    // =========================================================

    private static final float MATCH_WIDTH =
        390f;

    private static final float MATCH_HEIGHT =
        114f;

    private static final float DATE_WIDTH =
        205f;

    private static final float DATE_HEIGHT =
        58f;

    private static final float BUTTON_WIDTH =
        330f;

    private static final int MAX_CONTINUE_DAYS = 31;

    private static final float BUTTON_HEIGHT =
        64f;

    /** Largura que a tela deve deixar livre à direita do cabeçalho. */
    public static final float MATCH_CARD_RESERVE = 400f;

    private static final float SCREEN_MARGIN =
        18f;

    // =========================================================
    // CONSTRUTOR
    // =========================================================

    public CareerOverlay(
        Main game,
        Club club
    ) {

        this.game =
            game;

        this.club =
            club;

        setTouchable(
            Touchable.childrenOnly
        );

        setSize(
            ResponsiveViewport.DESIGN_WIDTH,
            ResponsiveViewport.DESIGN_HEIGHT
        );

        // =====================================================
        // CARD DA PARTIDA
        // =====================================================

        matchCard =
            new Table();

        matchCard.setSize(
            MATCH_WIDTH,
            MATCH_HEIGHT
        );

        addActor(
            matchCard
        );

        // =====================================================
        // CARD DE DATA
        // =====================================================

        dateCard =
            new Table();

        dateCard.setSize(
            DATE_WIDTH,
            DATE_HEIGHT
        );

        addActor(
            dateCard
        );

        // =====================================================
        // BOTÃO PRINCIPAL
        // =====================================================

        advanceButton =
            IconTextButton.create(
                "CONTINUAR ▶",
                game.skin,
                "Icons8/icons8-login-arredondado-à-direita-50.png"
            );
        advanceButton.setName("career-continue-button");

        advanceButton.setSize(
            BUTTON_WIDTH,
            BUTTON_HEIGHT
        );

        advanceButton
            .getLabel()
            .setFontScale(ScreenUI.TEXT_SUBTITLE);

        advanceButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {
                    if (hasImmediateAttention() || isMatchDay(game, club)) {
                        advanceFromButton();
                        return;
                    }
                    DayAdvanceTransition.playUntilEvent(
                        getStage(),
                        game,
                        daysToNextMatch(),
                        new Runnable() {
                            @Override
                            public void run() {
                                advanceFromButton();
                            }
                        }
                    );
                }
            }
        );

        addActor(
            advanceButton
        );

        updatePositions();

        refresh();
    }

    /** Espaço avança o dia em toda tela que mostra este painel. */
    @Override
    protected void setStage(Stage stage) {
        boolean entering = stage != null && stage != getStage();
        super.setStage(stage);
        if (entering && advanceButton != null) KeyboardShortcuts.bind(stage, Input.Keys.SPACE, advanceButton);
    }

    private void advanceFromButton() {
        /*
         * Guardamos a tela anterior. Se o avanço abrir a PreMatchScreen,
         * não reconstruímos a nova tela por cima dela.
         */
        Screen screenBefore = game.getScreen();

        boolean summaryShown = continueUntilAttention(game, club, getStage());

        Screen screenAfter = game.getScreen();

        if (!summaryShown && screenBefore == screenAfter) {
            if (screenAfter != null) {
                screenAfter.show();
            } else {
                refresh();
            }
        }
    }

    private boolean hasImmediateAttention() {
        return game.league.getPendingIncomingTradeOffer() != null
            || game.league.hasPendingRoundSummary()
            || game.league.getUnreadInboxCount() > 0;
    }

    private int daysToNextMatch() {
        Match next = game.league.getNextMatchForClub(club);
        Date now = game.league.getCurrentDate();
        if (next == null || next.getDate() == null || now == null) return MAX_CONTINUE_DAYS;
        Calendar date = Calendar.getInstance();
        date.setTime(now);
        int days = 0;
        while (date.getTime().before(next.getDate()) && days < MAX_CONTINUE_DAYS) {
            date.add(Calendar.DAY_OF_MONTH, 1);
            days++;
        }
        return Math.max(1, days);
    }

    /** Process each day normally and stop at the first event requiring attention. */
    public static boolean continueUntilAttention(Main game, Club club, Stage stage) {
        for (int day = 0; day < MAX_CONTINUE_DAYS; day++) {
            if (game.league.getUnreadInboxCount() > 0
                && game.league.getPendingIncomingTradeOffer() == null
                && !game.league.hasPendingRoundSummary()) {
                game.setScreen(new InboxScreen(game, club));
                return false;
            }
            Screen before = game.getScreen();
            Date previousDate = game.league.getCurrentDate();
            String previousStage = game.league.getCurrentStage();
            int unreadBefore = game.league.getUnreadInboxCount();
            boolean dialogShown = advanceOneDayAndShowRoundSummary(game, club, stage);
            if (dialogShown && game.league.getPendingIncomingTradeOffer() != null) return true;
            if (game.league.getUnreadInboxCount() > unreadBefore) {
                game.setScreen(new InboxScreen(game, club));
                return false;
            }
            if (dialogShown || game.getScreen() != before) return dialogShown;
            if (!previousStage.equals(game.league.getCurrentStage())) return false;
            Date currentDate = game.league.getCurrentDate();
            if (currentDate == null || currentDate.equals(previousDate)) return false;
        }
        return false;
    }

    // =========================================================
    // ATTACH
    // =========================================================

    public static CareerOverlay attach(
        Stage stage,
        Main game,
        Club club
    ) {
        return attach(stage, game, club, true);
    }

    public static CareerOverlay attach(
        Stage stage,
        Main game,
        Club club,
        boolean showNextMatchCard
    ) {

        // A Off Season possui uma interface própria, sem próximos jogos,
        // escalação ou botões de simulação da temporada regular.
        if (game != null && game.league != null
            && "OFFSEASON".equals(game.league.getCurrentStage())) {
            return null;
        }

        CareerOverlay overlay =
            new CareerOverlay(
                game,
                club
            );

        overlay.matchCard.setVisible(showNextMatchCard);

        stage.addActor(
            overlay
        );

        return overlay;
    }

    // =========================================================
    // RESPONSIVIDADE
    // =========================================================

    @Override
    public void act(
        float delta
    ) {

        if (getStage() != null) {
            setSize(
                getStage().getWidth(),
                getStage().getHeight()
            );
        }

        updatePositions();

        int unread = game.league.getUnreadInboxCount();
        if (unread != lastUnreadCount) refreshMatchCard();

        super.act(
            delta
        );
    }

    private void updatePositions() {

        float width =
            getWidth();

        float height =
            getHeight();

        // =====================================================
        // PRÓXIMA PARTIDA NO TOPO DIREITO
        // =====================================================

        matchCard.setPosition(
            Math.max(
                12f,
                width -
                    MATCH_WIDTH -
                    SCREEN_MARGIN
            ),
            Math.max(
                12f,
                height -
                    MATCH_HEIGHT -
                    10f
            )
        );

        // =====================================================
        // TEMPORADA / DATA NO CANTO INFERIOR ESQUERDO
        // =====================================================

        dateCard.setPosition(
            ScreenUI.PAGE_LEFT_OPEN + 8f,
            SCREEN_MARGIN
        );

        // =====================================================
        // AVANÇAR NO CANTO INFERIOR DIREITO
        // =====================================================

        advanceButton.setPosition(
            Math.max(
                12f,
                width -
                    BUTTON_WIDTH -
                    SCREEN_MARGIN
            ),
            SCREEN_MARGIN
        );
    }

    // =========================================================
    // REFRESH
    // =========================================================

    private void refresh() {

        refreshDateCard();

        refreshMatchCard();
    }

    // =========================================================
    // CARD TEMPORADA / DATA
    // =========================================================

    private void refreshDateCard() {

        dateCard.clear();

        dateCard.background(
            StyleFactory.createRoundedPanel(
                new Color(
                    0.025f,
                    0.070f,
                    0.050f,
                    0.98f
                ),
                StyleFactory.GOLD
            )
        );

        dateCard.pad(
            7f,
            14f,
            7f,
            14f
        );

        Label seasonLabel =
            new Label(
                "TEMPORADA " +
                    game.league
                        .getCurrentSeason(),
                game.skin,
                "font-bold"
            );

        seasonLabel.setFontScale(ScreenUI.TEXT_HEADING);

        seasonLabel.setColor(
            StyleFactory.GOLD
        );

        seasonLabel.setAlignment(
            Align.left
        );

        dateCard
            .add(seasonLabel)
            .left()
            .row();

        Date currentDate =
            game.league
                .getCurrentDate();

        String dateString =
            currentDate != null
                ? new SimpleDateFormat(
                "dd/MM/yyyy",
                new Locale(
                    "pt",
                    "BR"
                )
            ).format(
                currentDate
            )
                : "DATA N/A";

        Label dateLabel =
            new Label(
                dateString,
                game.skin
            );

        dateLabel.setFontScale(ScreenUI.TEXT_VALUE);

        dateLabel.setColor(
            Color.WHITE
        );

        dateCard
            .add(dateLabel)
            .left()
            .padTop(2f);
    }

    // =========================================================
    // CARD DA PARTIDA
    // =========================================================

    private void refreshMatchCard() {

        lastUnreadCount = game.league.getUnreadInboxCount();

        matchCard.clear();

        matchCard.background(
            StyleFactory.createRoundedPanel(
                new Color(
                    0.020f,
                    0.060f,
                    0.045f,
                    0.985f
                ),
                StyleFactory.GOLD
            )
        );

        matchCard.pad(
            8f,
            12f,
            8f,
            12f
        );

        if (hasImmediateAttention()) {
            Label attention = ScreenUI.createBoldValue(game.skin,
                game.league.getPendingIncomingTradeOffer() != null
                    ? "⚠ OFERTA DE TROCA PENDENTE"
                    : game.league.hasPendingRoundSummary()
                        ? "⚠ RESUMO DA RODADA"
                        : "⚠ CAIXA DE ENTRADA: " + game.league.getUnreadInboxCount(),
                StyleFactory.SOFT_YELLOW, Align.center);
            attention.setFontScale(ScreenUI.TEXT_HEADING);
            matchCard.add(attention).growX().center().row();
            matchCard.add(ScreenUI.createSubtitle(game.skin, "CONTINUAR para revisar antes de avançar"))
                .center().padTop(6f);
            advanceButton.setText("REVISAR ⚠");
            advanceButton.setDisabled(false);
            return;
        }

        Match next =
            game.league
                .getNextMatchForClub(
                    club
                );

        // =====================================================
        // SEM PRÓXIMA PARTIDA
        // =====================================================

        if (
            next == null
        ) {

            boolean playoffs =
                "PLAYOFFS".equals(
                    game.league
                        .getCurrentStage()
                );

            boolean offseason =
                "OFFSEASON".equals(
                    game.league
                        .getCurrentStage()
                );

            boolean leagueStillPlaying =
                game.league
                    .getNextMatch() != null;

            Label status =
                new Label(
                    hasImmediateAttention()
                        ? "⚠ DECISÃO PENDENTE"
                    : offseason
                        ? "OFFSEASON • MERCADO E DRAFT"
                        : playoffs
                        ? leagueStillPlaying
                            ? "PLAYOFFS EM ANDAMENTO"
                            : "PLAYOFFS FINALIZADOS"
                        : "FASE REGULAR CONCLUÍDA",
                    game.skin,
                    "font-bold"
                );

            status.setFontScale(ScreenUI.TEXT_HEADING);

            status.setColor(
                StyleFactory.SOFT_YELLOW
            );

            status.setAlignment(
                Align.center
            );

            matchCard
                .add(status)
                .expand()
                .center();

            advanceButton.setText(hasImmediateAttention() ? "REVISAR ⚠" : "CONTINUAR ▶");

            advanceButton.setDisabled(
                false
            );

            return;
        }

        // =====================================================
        // CLUBES
        // =====================================================

        Label nextEvent = ScreenUI.createSubtitle(game.skin,
            hasImmediateAttention() ? "⚠ DECISÃO PENDENTE" : "PRÓXIMO EVENTO");
        nextEvent.setColor(hasImmediateAttention() ? ScreenUI.WARNING : StyleFactory.SOFT_YELLOW);
        matchCard.add(nextEvent).colspan(3).center().padBottom(2f).row();

        Table homeCell =
            createTeamCell(
                next.getHomeTeam(),
                "CASA"
            );

        Table awayCell =
            createTeamCell(
                next.getAwayTeam(),
                "FORA"
            );

        matchCard
            .add(homeCell)
            .width(150f)
            .center();

        // =====================================================
        // VS
        // =====================================================

        Table middle =
            new Table();

        Label vs =
            new Label(
                "VS",
                game.skin,
                "font-bold"
            );

        vs.setFontScale(ScreenUI.TEXT_SUBTITLE);

        vs.setColor(
            StyleFactory.GOLD
        );

        middle
            .add(vs)
            .center()
            .row();

        String matchDate =
            next.getDate() != null
                ? new SimpleDateFormat(
                "dd/MM",
                new Locale(
                    "pt",
                    "BR"
                )
            ).format(
                next.getDate()
            )
                : "";

        Label date =
            new Label(
                matchDate,
                game.skin
            );

        date.setFontScale(ScreenUI.TEXT_CAPTION);

        date.setColor(
            ScreenUI.MUTED_TEXT
        );

        middle
            .add(date)
            .center()
            .padTop(2f);

        matchCard
            .add(middle)
            .width(54f)
            .center();

        matchCard
            .add(awayCell)
            .width(150f)
            .center();

        // =====================================================
        // BOTÃO
        // =====================================================

        advanceButton.setText(hasImmediateAttention() ? "REVISAR ⚠" : "CONTINUAR ▶");

        advanceButton.setDisabled(
            false
        );
    }

    // =========================================================
    // TIME NO CARD
    // =========================================================

    private Table createTeamCell(
        Club team,
        String venue
    ) {

        Table cell =
            new Table();

        Image logo =
            new Image(
                new TextureRegionDrawable(
                    logo(
                        team
                    )
                )
            );

        logo.setScaling(
            Scaling.fit
        );

        cell
            .add(logo)
            .size(
                68f,
                50f
            )
            .center()
            .row();

        Label name =
            new Label(
                ScreenUI.shorten(
                    team.getName(),
                    20
                ),
                game.skin,
                "font-bold"
            );

        name.setFontScale(ScreenUI.TEXT_BODY);

        name.setAlignment(
            Align.center
        );

        name.setColor(
            StyleFactory.CREME_AGED
        );

        cell
            .add(name)
            .width(145f)
            .center()
            .padTop(3f)
            .row();

        Label venueLabel = new Label(venue, game.skin, "font-bold");
        venueLabel.setFontScale(ScreenUI.TEXT_CAPTION);
        venueLabel.setColor(ScreenUI.MUTED_TEXT);
        venueLabel.setAlignment(Align.center);
        cell.add(venueLabel).width(145f).center().padTop(1f);

        return cell;
    }

    // =========================================================
    // MATCH DAY
    // =========================================================

    private boolean isMatchDay(
        Match ignored
    ) {

        return isMatchDay(
            game,
            club
        );
    }

    public static boolean isMatchDay(
        Main game,
        Club club
    ) {

        Match userMatch =
            game.league
                .getNextMatchForClub(
                    club
                );

        if (
            userMatch == null ||
                game.league
                    .getCurrentDate() ==
                    null
        ) {

            return false;
        }

        Match nextGlobal =
            game.league
                .getNextMatch();

        boolean dateReached =
            !game.league
                .getCurrentDate()
                .before(
                    userMatch.getDate()
                );

        return
            nextGlobal ==
                userMatch &&
                dateReached;
    }

    // =========================================================
    // AVANÇO DE DATA
    // =========================================================

    /**
     * Compatibilidade para fluxos sem Stage (por exemplo, a Off Season).
     * Na carreira regular o overload abaixo recebe o Stage e abre o resumo.
     */
    public static void advanceOneDay(
        Main game,
        Club club
    ) {
        advanceOneDayAndShowRoundSummary(
            game,
            club,
            null
        );
    }

    /**
     * Avança a carreira e, quando a rodada anterior terminou, abre seu
     * resumo no clique seguinte de "Avançar dia". O retorno impede que a
     * tela atual seja reconstruída por cima do diálogo recém-criado.
     */
    public static boolean advanceOneDayAndShowRoundSummary(
        Main game,
        Club club,
        Stage stage
    ) {
        if (IncomingTradeOfferDialog.showPending(stage, game, club)) {
            return true;
        }

        if (
            RoundSummaryDialog.showPending(
                stage,
                game,
                club
            )
        ) {
            return true;
        }

        if (BoardReviewDialog.showDue(stage, game, club)) {
            return true;
        }

        if (WflNewsDialog.showPending(stage, game)) {
            return true;
        }

        Match userMatch =
            game.league
                .getNextMatchForClub(
                    club
                );

        // =====================================================
        // FIM DA FASE
        // =====================================================

        if (
            userMatch == null &&
                game.league.getNextMatch() == null
        ) {

            if (
                "OFFSEASON".equals(
                    game.league.getCurrentStage()
                )
            ) {

                advanceOffseasonDay(
                    game,
                    club
                );

                return false;
            }

            if ("PLAYOFFS".equals(game.league.getCurrentStage())) {
                game.setScreen(new BoardFinalEvaluationScreen(game, club));
                return false;
            }

            game.league.checkAndAdvanceStage();

            if ("PLAYOFFS".equals(game.league.getCurrentStage())) {
                game.setScreen(StandingsScreen.openPlayoffs(game, club));
                return false;
            }

            if ("OFFSEASON".equals(game.league.getCurrentStage())) {
                if (game.freeAgencyService != null) {
                    game.freeAgencyService.releaseExpiredContractsAtOffseasonStart();
                }
                game.requestAutosave();
                game.setScreen(new SeasonSummaryScreen(game, club));
            }

            return false;
        }

        // =====================================================
        // DIA DA PARTIDA
        // =====================================================

        if (
            isMatchDay(
                game,
                club
            )
        ) {

            game.setScreen(
                new PreMatchScreen(
                    game,
                    userMatch,
                    club
                )
            );

            return false;
        }

        // =====================================================
        // DATA ANTERIOR
        // =====================================================

        Date previousDate =
            game.league
                .getCurrentDate();

        // =====================================================
        // AVANÇA UM DIA
        // =====================================================

        game.league
            .advanceDateOneDay();

        Date newDate =
            game.league
                .getCurrentDate();

        processDailyActivities(
            game,
            club,
            previousDate,
            newDate
        );

        // =====================================================
        // JOGOS DA IA
        // =====================================================

        processDueMatches(
            game,
            club
        );

        if (IncomingTradeOfferDialog.showPending(stage, game, club)) {
            return true;
        }

        if (game.freeAgencyService != null) game.collectFreeAgencyDecisions();

        /*
         * Se a última partida da rodada foi simulada agora, a League acabou
         * de enfileirar o resumo. Como este é o clique solicitado pelo
         * jogador, ele deve aparecer imediatamente, sem exigir outro avanço.
         */
        if (RoundSummaryDialog.showPending(stage, game, club)) return true;
        return WflNewsDialog.showPending(stage, game);
    }

    /** A offseason também avança dia a dia para movimentações e scouting. */
    private static void advanceOffseasonDay(
        Main game,
        Club club
    ) {
        if (io.github.some_example_name.model.LeagueExpansionService.isPending(game.league)) {
            game.setScreen(new OffSeasonScreen(game, club));
            return;
        }
        Date previousDate = game.league.getCurrentDate();
        game.league.advanceDateOneDay();
        Date newDate = game.league.getCurrentDate();
        processDailyActivities(game, club, previousDate, newDate);

        if (isFirstDayOfNewSeason(game, newDate)) {
            if (game.freeAgencyService != null) {
                game.freeAgencyService.enforceRosterLimitsForNewSeason();
            }
            // A virada apaga jogos, trocas e Draft: conta antes o que faltar.
            game.syncCareerBook();
            game.league.startNewSeason();
            // A nova temporada abre o ciclo de scouting do Draft seguinte.
            game.loadDraftClassForYear(game.league.getCurrentSeason() + 1);
            game.seasonSimulator.createSchedule(game.league);
            if (!game.league.getSchedule().isEmpty()) {
                game.league.setLastProcessedDate(game.league.getSchedule().get(0).getDate());
            }
            game.requestAutosave();
        } else if (changedWeek(previousDate, newDate)) {
            game.requestAutosave();
        }
    }

    private static void processDailyActivities(
        Main game,
        Club club,
        Date previousDate,
        Date newDate
    ) {
        if (changedMonth(previousDate, newDate)) {
            processMonthlyFinances(game);
            AiFacilityService.processMonthly(game.league);
            AiStadiumRenovationService.processMonthly(game.league);
        }
        if (game.draftScoutManager != null) {
            game.draftScoutManager.syncWith(club);
            java.util.Set<String> completedBefore = new java.util.HashSet<>();
            for (ScoutTarget target : game.draftScoutManager.getCompletedTargets()) {
                completedBefore.add(target.getPlayer().getId());
            }
            game.draftScoutManager.advanceDay();
            for (ScoutTarget target : game.draftScoutManager.getCompletedTargets()) {
                Player prospect = target.getPlayer();
                if (completedBefore.contains(prospect.getId())) continue;
                game.league.postInboxMessage(new InboxMessage(
                    "scout:" + game.draftClassYear + ":" + prospect.getId(), newDate,
                    "SCOUTING", "Relatório concluído: " + prospect.getName(),
                    "A equipe concluiu a observação de " + prospect.getName()
                        + ". OVR estimado: " + target.getDisplayOverall()
                        + ". POT estimado: " + target.getDisplayPotential() + ".",
                    "SCOUTING", prospect.getId()));
            }
        }
        recoverAllPlayers(game, 1);
        for (Club team : game.league.getClubs()) {
            for (Player player : team.getSquad()) player.advanceTradeEligibilityDay();
            team.advanceStadiumRenovationDay();
            ClubFacility delivered = team.advanceFacilityDay();
            if (delivered != null && team == club) {
                int level = club.getFacilityLevel(delivered);
                game.league.postInboxMessage(new InboxMessage(
                    "facility:" + delivered.name() + ":" + newDate.getTime(), newDate, "CLUBE",
                    "Obra entregue: " + delivered.getLabel(),
                    "A estrutura chegou ao nível " + level + ". A manutenção passa a ser de "
                        + Money.format(delivered.getAnnualCost(level)) + " por ano.",
                    "STAFF", null));
            }
        }
        if (changedWeek(previousDate, newDate) && game.developmentEngine != null) {
            game.developmentEngine.updateWeekly(game.league);
            applyMedicalRecovery(game);
        }
        if (changedWeek(previousDate, newDate)) {
            for (Club team : game.league.getClubs()) {
                int staffQuality = team.getStaffLevel(StaffRole.COACH);
                for (Player player : team.getSquad()) {
                    player.applyWeeklyMoraleMaintenance(game.league.getCurrentSeason(), staffQuality);
                }
            }
            LockerRoomService.processWeekly(game.league, club);
            AiTradeService.processWeeklyTrade(game.league, club);
            IncomingTradeOfferService.processWeeklyOffer(game.league, club);
            game.league.generateWeeklyNewsIfNeeded();
        }
        if (game.freeAgencyService != null) {
            game.freeAgencyService.processPendingOffers(club, game.league.getCurrentSeason());
            game.freeAgencyService.processAiFreeAgentSignings(
                club,
                game.league.getCurrentSeason()
            );
        }
        queueMatchBriefing(game, club, newDate);
    }

    private static void queueMatchBriefing(Main game, Club club, Date date) {
        if (date == null || club == null || "OFFSEASON".equals(game.league.getCurrentStage())) return;
        Match next = game.league.getNextMatchForClub(club);
        if (next == null || next.getDate() == null) return;
        long untilKickoff = next.getDate().getTime() - date.getTime();
        if (untilKickoff < 0L || untilKickoff > 36L * 60L * 60L * 1000L) return;
        Club opponent = next.getHomeTeam() == club ? next.getAwayTeam() : next.getHomeTeam();
        int unavailable = 0;
        int tired = 0;
        for (Player player : club.getSquad()) {
            if (!player.canPlay()) unavailable++;
            else if (player.getFatigue() < 65) tired++;
        }
        String advice = "Próximo adversário: " + opponent.getName() + ". "
            + (unavailable > 0 ? unavailable + " atleta(s) indisponível(is). " : "Elenco disponível. ")
            + (tired > 0 ? tired + " atleta(s) com condição física baixa. Revise a escalação."
                : "Revise a formação e a escalação antes do jogo.");
        game.league.postInboxMessage(new InboxMessage(
            "briefing:" + next.getDate().getTime() + ":" + club.getName(), date,
            "COMISSÃO TÉCNICA", "Pré-jogo contra " + opponent.getName(),
            advice, "TACTICS", null));
    }

    private static boolean isFirstDayOfNewSeason(Main game, Date date) {
        if (date == null) return false;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        return calendar.get(Calendar.MONTH) == Calendar.JANUARY
            && calendar.get(Calendar.DAY_OF_MONTH) == 1
            && calendar.get(Calendar.YEAR) > game.league.getCurrentSeason();
    }

    // =========================================================
    // MUDANÇA DE MÊS
    // =========================================================

    private static boolean changedMonth(
        Date previousDate,
        Date newDate
    ) {

        if (
            previousDate == null ||
                newDate == null
        ) {

            return false;
        }

        Calendar previous =
            Calendar.getInstance();

        previous.setTime(
            previousDate
        );

        Calendar current =
            Calendar.getInstance();

        current.setTime(
            newDate
        );

        return
            previous.get(
                Calendar.MONTH
            )
                !=
                current.get(
                    Calendar.MONTH
                )
                ||
                previous.get(
                    Calendar.YEAR
                )
                    !=
                    current.get(
                        Calendar.YEAR
                    );
    }

    private static boolean changedWeek(
        Date previousDate,
        Date newDate
    ) {

        if (
            previousDate == null ||
                newDate == null
        ) {

            return false;
        }

        Calendar previous = Calendar.getInstance();
        previous.setTime(previousDate);
        Calendar current = Calendar.getInstance();
        current.setTime(newDate);

        return previous.get(Calendar.WEEK_OF_YEAR) != current.get(Calendar.WEEK_OF_YEAR) ||
            previous.get(Calendar.YEAR) != current.get(Calendar.YEAR);
    }

    // =========================================================
    // FINANÇAS MENSAIS
    // =========================================================

    private static void processMonthlyFinances(
        Main game
    ) {

        if (
            game == null ||
                game.league == null
        ) {

            return;
        }

        for (
            Club team :
            game.league
                .getClubs()
        ) {

            if (
                team != null &&
                    team.getFinance() != null
            ) {

                team.getFinance()
                    .applyMonthlyBalance(game.league.getCurrentDate());
            }
        }
    }

    // =========================================================
    // SIMULA PARTIDAS DA IA
    // =========================================================

    private static void processDueMatches(
        Main game,
        Club playerClub
    ) {

        Match due =
            game.league
                .getNextMatch();

        Match userMatch =
            game.league
                .getNextMatchForClub(
                    playerClub
                );

        while (
            due != null &&
                due != userMatch &&
                game.league
                    .getCurrentDate() != null &&
                !due.getDate()
                    .after(
                        game.league
                            .getCurrentDate()
                    )
        ) {

            game.matchEngine
                .simulate(
                    due
                );

            game.league
                .advanceMatch();

            due =
                game.league
                    .getNextMatch();

            userMatch =
                game.league
                    .getNextMatchForClub(
                        playerClub
                    );
        }
    }

    // =========================================================
    // RECUPERAÇÃO DOS JOGADORES
    // =========================================================

    private static void recoverAllPlayers(
        Main game,
        int days
    ) {

        for (
            Club team :
            game.league
                .getClubs()
        ) {

            for (
                Player player :
                team.getSquad()
            ) {

                player.recover(
                    days,
                    team.getFitnessRecoveryMultiplier()
                );
                player.recoverFromInjury(days);
                player.advanceRelapseWindowDay();
            }
        }
    }

    private static void applyMedicalRecovery(Main game) {
        for (Club team : game.league.getClubs()) {
            int extraRecovery = team.getMedicalRecoveryBonus();
            for (Player player : team.getSquad()) {
                player.recoverFromInjury(extraRecovery);
            }
        }
    }

    // =========================================================
    // LOGOS
    // =========================================================

    private static Texture logo(
        Club team
    ) {

        String path =
            team != null
                ? team.getLogoPath()
                : null;

        String key =
            path != null
                ? path
                : "__fallback__";

        Texture texture =
            LOGOS.get(
                key
            );

        if (
            texture != null
        ) {

            return texture;
        }

        try {

            if (
                path != null &&
                    Gdx.files
                        .internal(path)
                        .exists()
            ) {

                texture =
                    ClubLogoAssets.load(path);

            } else {

                texture =
                    new Texture(
                        Gdx.files.internal(
                            "libgdx.png"
                        )
                    );
            }

        } catch (
            Exception e
        ) {

            texture =
                new Texture(
                    Gdx.files.internal(
                        "libgdx.png"
                    )
                );
        }

        LOGOS.put(
            key,
            texture
        );

        return texture;
    }

    // =========================================================
    // DISPOSE
    // =========================================================

    public static void disposeAssets() {

        for (
            Texture texture :
            LOGOS.values()
        ) {

            texture.dispose();
        }

        LOGOS.clear();
    }
}
