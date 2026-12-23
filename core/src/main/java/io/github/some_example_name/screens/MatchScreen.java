package io.github.some_example_name.screens;

import io.github.some_example_name.utils.ClubLogoAssets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.Timer;
import io.github.some_example_name.utils.ResponsiveViewport;
import java.util.Locale;

import io.github.some_example_name.Main;
import io.github.some_example_name.engine.AiMatchManager;
import io.github.some_example_name.engine.TacticalSuitabilityEvaluator;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.AutomaticInjurySubstitutionService;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.NarrativeCategory;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.MatchNarrator;
import io.github.some_example_name.utils.SaveGameService;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public class MatchScreen implements Screen {

    private final Main game;
    private final Match match;
    private final Club playerClub;

    private final Stage stage;

    // =========================================================
    // SUBSTITUIÇÕES
    // =========================================================

    private int substitutionsUsed =
        0;

    private final List<Player> substitutedPlayers =
        new ArrayList<>();

    private final List<Player> matchBenchPlayers =
        new ArrayList<>();

    /** Bancos da IA; o clube do usuário não tem um aqui. */
    private final List<AiMatchManager> aiManagers = new ArrayList<>();

    // =========================================================
    // CRONÔMETRO
    // =========================================================

    private int currentMinute =
        0;

    private boolean paused =
        false;

    private boolean goalFrozen =
        false;

    private boolean matchFinished =
        false;

    private boolean penaltyShootoutAnimationRunning = false;
    private final List<PenaltyKickVisual> penaltyKickVisuals = new ArrayList<>();
    private int penaltyKickVisualIndex = 0;
    private int displayedHomePenaltyGoals = 0;
    private int displayedAwayPenaltyGoals = 0;

    private boolean halftimeHandled =
        false;

    private boolean awaitingHalftimeLineup =
        false;

    private boolean awaitingInjurySubstitution =
        false;

    private boolean awaitingRedCardTactics =
        false;

    private boolean simulateAfterHalftime =
        false;

    private static final float AUTO_CRUISE_SPEED = 2.5f;
    private static final float AUTO_DANGER_SPEED = 1.0f;

    private boolean automaticSpeed =
        true;

    private float timeScale =
        AUTO_CRUISE_SPEED;

    private final float baseInterval =
        0.5f;

    private float currentInterval =
        0.5f;

    private Timer.Task matchTimerTask;

    // =========================================================
    // UI
    // =========================================================

    private Label scoreLabel;
    private Label minuteLabel;

    private Label homePossessionLabel;
    private Label awayPossessionLabel;
    private Label homeShotsLabel;
    private Label awayShotsLabel;
    private Label homeTargetShotsLabel;
    private Label awayTargetShotsLabel;
    private Label homeCornersLabel;
    private Label awayCornersLabel;
    private Label homeFoulsLabel;
    private Label awayFoulsLabel;
    private Label homeXgLabel;
    private Label awayXgLabel;

    private Label matchStateLabel;

    private MiniTacticalField tacticalField;

    private Table eventTable;
    private ScrollPane eventScroll;

    private Table momentumBars;
    private final List<Float> momentumHistory =
        new ArrayList<>();

    private Table goalOverlay;
    private Stack championCelebrationOverlay;
    private ChampionCelebrationActor championCelebrationActor;
    private boolean championCelebrationVisible = false;
    private boolean championAutosaveCompleted = true;
    private Table tacticalFeedbackHost;
    private Group dangerFocusLayer;
    private final Image[] dangerFocusShades = new Image[4];
    private Table dangerFocusBanner;
    private Table dangerFocusNarration;
    private Label dangerFocusClubLabel;
    private Label dangerFocusPhaseLabel;
    private Label dangerFocusHeadlineLabel;
    private Label dangerFocusCommentaryLabel;
    private boolean dangerFocusVisible = false;
    private Club dangerFocusAttackingClub;

    private int lastTacticalFeedbackMinute = -20;
    private int playerHighRegains = 0;
    private int opponentHighRegains = 0;
    private int playerTransitions = 0;
    private int opponentTransitions = 0;
    private TacticalDecisionSnapshot tacticalDecisionSnapshot;
    private String lastTacticalFeedbackText = "";

    private TextButton pauseButton;
    private TextButton goalPauseButton;
    private TextButton speed1xButton;
    private TextButton speed2xButton;
    private TextButton speedAutoButton;

    private Texture homeLogoTexture;
    private Texture awayLogoTexture;

    public MatchScreen(
        Main game,
        Match match,
        Club playerClub
    ) {

        this.game =
            game;

        this.match =
            match;

        this.playerClub =
            playerClub;

        this.stage =
            new Stage(
                new ResponsiveViewport()
            );

        homeLogoTexture =
            loadLogo(
                match.getHomeTeam()
            );

        awayLogoTexture =
            loadLogo(
                match.getAwayTeam()
            );
    }

    // =========================================================
    // SHOW
    // =========================================================

    @Override
    public void show() {

        Gdx.input.setInputProcessor(
            stage
        );

        game.matchEngine.prepareMatchLineups(match);

        initializeMatchBench();
        aiManagers.clear();
        if (!match.getHomeTeam().isUserControlled()) aiManagers.add(new AiMatchManager(match, true));
        if (!match.getAwayTeam().isUserControlled()) aiManagers.add(new AiMatchManager(match, false));

        buildUI();

        buildGoalOverlay();

        startTimer();
    }

    // =========================================================
    // UI
    // =========================================================

    private void buildUI() {

        stage.clear();

        Stack root =
            new Stack();

        root.setFillParent(
            true
        );

        stage.addActor(
            root
        );

        root.add(
            new Image(
                game.background
            )
        );

        Image darkOverlay =
            new Image(
                StyleFactory.createSolid(
                    new Color(
                        0f,
                        0.02f,
                        0.015f,
                        0.38f
                    )
                )
            );

        darkOverlay.setFillParent(
            true
        );

        root.add(
            darkOverlay
        );

        Table main =
            new Table();

        main.setFillParent(
            true
        );

        main.pad(
            14f,
            22f,
            14f,
            22f
        );

        // =====================================================
        // SCOREBOARD
        // =====================================================

        main
            .add(
                createScoreboard()
            )
            .growX()
            .height(196f)
            .padBottom(10f)
            .row();

        // =====================================================
        // MATCH BODY
        // =====================================================

        Table body =
            new Table();

        body
            .add(
                createFieldPanel()
            )
            .grow()
            .padRight(12f);

        body
            .add(
                createRightColumn()
            )
            .width(440f)
            .growY();

        main
            .add(body)
            .grow()
            .padBottom(12f)
            .row();

        // =====================================================
        // CONTROLS
        // =====================================================

        main
            .add(
                createControlBar()
            )
            .growX()
            .height(68f);

        root.add(
            main
        );

        Table feedbackLayer = new Table();
        feedbackLayer.top().left();
        feedbackLayer.pad(220f, 30f, 0f, 0f);
        feedbackLayer.setTouchable(Touchable.disabled);
        tacticalFeedbackHost = new Table();
        tacticalFeedbackHost.top().left();
        feedbackLayer.add(tacticalFeedbackHost).width(405f).top().left();
        root.add(feedbackLayer);

        buildDangerFocusOverlay();
    }

    // =========================================================
    // SCOREBOARD
    // =========================================================

    private Table createScoreboard() {

        Table board =
            ScreenUI.createPanel();

        board.pad(0f);

        Table leagueRibbon = new Table();
        leagueRibbon.setBackground(
            StyleFactory.createRoundedPanel(
                new Color(0.025f, 0.085f, 0.065f, 0.98f),
                StyleFactory.DARK_GOLD
            )
        );

        Label leagueLabel = ScreenUI.createBoldValue(
            game.skin,
            "WFL  •  TEMPORADA " + game.league.getCurrentSeason(),
            StyleFactory.SOFT_YELLOW,
            Align.center
        );
        leagueLabel.setFontScale(0.58f);
        leagueRibbon.add(leagueLabel).expandX().center();
        board.add(leagueRibbon).growX().height(30f).row();

        Table mainScore = new Table();
        mainScore.setBackground(
            StyleFactory.createRoundedPanel(
                new Color(0.018f, 0.075f, 0.055f, 0.99f),
                StyleFactory.GOLD
            )
        );
        mainScore.pad(5f, 20f, 5f, 20f);

        matchStateLabel =
            new Label(
                "●  EM JOGO",
                game.skin,
                "font-bold"
            );

        matchStateLabel.setFontScale(0.55f);
        matchStateLabel.setColor(StyleFactory.SOFT_YELLOW);

        Table stateBadge = ScreenUI.createSubtlePanel();
        stateBadge.add(matchStateLabel).pad(7f, 14f, 7f, 14f);

        // =====================================================
        // HOME
        // =====================================================

        Table home =
            createScoreTeam(
                match.getHomeTeam(),
                homeLogoTexture,
                true
            );

        mainScore
            .add(home)
            .width(650f)
            .right();

        // =====================================================
        // SCORE
        // =====================================================

        Table center =
            new Table();

        scoreLabel =
            new Label(
                match.getHomeGoals() +
                    "   -   " +
                    match.getAwayGoals(),
                game.skin,
                "font-title"
            );

        scoreLabel.setFontScale(1.72f);

        scoreLabel.setColor(
            StyleFactory.CREME_AGED
        );

        scoreLabel.setAlignment(
            Align.center
        );

        center
            .add(scoreLabel)
            .width(390f)
            .center()
            .row();

        minuteLabel =
            new Label(
                "00'",
                game.skin,
                "font-bold"
            );

        minuteLabel.setFontScale(0.80f);

        minuteLabel.setColor(
            StyleFactory.GOLD
        );

        Table minuteCard =
            ScreenUI.createSubtlePanel();

        minuteCard.add(minuteLabel).pad(4f, 28f, 4f, 28f);

        mainScore
            .add()
            .width(300f);

        // =====================================================
        // AWAY
        // =====================================================

        mainScore
            .add(
                createScoreTeam(
                    match.getAwayTeam(),
                    awayLogoTexture,
                    false
                )
            )
            .width(650f)
            .left()
            .padRight(0f);

        Table centeredScoreLayer = new Table();
        centeredScoreLayer.center();
        centeredScoreLayer.add(center).width(390f).center();

        Table stateLayer = new Table();
        stateLayer.top().right();
        stateLayer
            .add(stateBadge)
            .width(145f)
            .height(42f)
            .padTop(10f)
            .padRight(14f);

        Stack scoreArea = new Stack();
        scoreArea.add(mainScore);
        scoreArea.add(centeredScoreLayer);
        scoreArea.add(stateLayer);

        board.add(scoreArea).growX().height(130f).row();

        Table informationStrip = new Table();
        informationStrip.setBackground(
            StyleFactory.createRoundedPanel(
                new Color(0.025f, 0.075f, 0.060f, 0.98f),
                StyleFactory.DARK_GOLD
            )
        );
        informationStrip.pad(2f, 18f, 2f, 18f);

        Label stadium = ScreenUI.createBoldValue(
            game.skin,
            "◉  " + match.getVenueName().toUpperCase(Locale.ROOT),
            StyleFactory.CREME_AGED,
            Align.left
        );
        stadium.setFontScale(0.48f);
        stadium.getColor().a = 0.78f;

        Label round = ScreenUI.createBoldValue(
            game.skin,
            getMatchRoundLabel(),
            StyleFactory.CREME_AGED,
            Align.right
        );
        round.setFontScale(0.48f);
        round.getColor().a = 0.78f;

        informationStrip.add(stadium).width(760f).left();
        informationStrip.add(minuteCard).width(122f).center().padTop(-12f);
        informationStrip.add(round).width(760f).right();
        board.add(informationStrip).growX().height(34f);

        return board;
    }

    private String getMatchRoundLabel() {
        if ("REGULAR".equals(match.getStage())) {
            int round = game.league.getRoundNumberForDate(match.getDate());
            return round > 0 ? "▣  RODADA " + round : "▣  TEMPORADA REGULAR";
        }

        String stage = match.getStage() == null
            ? "PLAYOFFS"
            : match.getStage().replace('_', ' ');
        return "▣  " + stage.toUpperCase(Locale.ROOT);
    }

    private Table createScoreTeam(
        Club club,
        Texture logoTexture,
        boolean home
    ) {

        Table team =
            new Table();

        Table identity =
            new Table();

        Label name =
            createScoreName(
                club
            );

        Label formation =
            ScreenUI.createBoldValue(
                game.skin,
                getFormationName(club),
                StyleFactory.SOFT_YELLOW,
                home ? Align.right : Align.left
            );

        formation.setFontScale(0.56f);

        identity.add(name).expandX().right().row();
        identity.add(formation).expandX().right().padTop(2f);

        if (
            home
        ) {

            team
                .add(identity)
                .right()
                .padRight(14f);

            if (
                logoTexture != null
            ) {

                Image logo =
                    new Image(
                        new TextureRegionDrawable(
                            logoTexture
                        )
                    );

                logo.setScaling(
                    Scaling.fit
                );

                team
                    .add(logo)
                    .width(148f)
                    .height(116f);
            }

        } else {

            if (
                logoTexture != null
            ) {

                Image logo =
                    new Image(
                        new TextureRegionDrawable(
                            logoTexture
                        )
                    );

                logo.setScaling(
                    Scaling.fit
                );

                team
                    .add(logo)
                    .width(148f)
                    .height(116f);
            }

            identity.getCell(formation).align(Align.left);
            identity.getCell(name).align(Align.left);
            team
                .add(identity)
                .left()
                .padLeft(14f);
        }

        return team;
    }

    private Label createScoreName(
        Club club
    ) {

        Label label =
            new Label(
                ScreenUI.shorten(
                    club.getName()
                        .toUpperCase(),
                    25
                ),
                game.skin,
                "font-bold"
            );

        label.setFontScale(
            0.92f
        );

        label.setColor(
            StyleFactory.CREME_AGED
        );

        return label;
    }

    // =========================================================
    // FIELD
    // =========================================================

    private Table createFieldPanel() {

        Table panel =
            ScreenUI.createPanel();

        panel.top();

        Table title =
            new Table();

        title
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "CAMPO TÁTICO"
                )
            )
            .left()
            .expandX();

        Label formations =
            ScreenUI.createSubtitle(
                game.skin,
                getFormationName(
                    match.getHomeTeam()
                ) +
                    "  •  " +
                    getFormationName(
                        match.getAwayTeam()
                    )
            );

        title
            .add(formations)
            .right();

        panel
            .add(title)
            .growX()
            .padBottom(8f)
            .row();

        tacticalField =
            new MiniTacticalField();

        tacticalField.setTeams(
            match.getHomeTeam(),
            match.getAwayTeam()
        );

        tacticalField.setAnimationSpeed(
            1.1f
        );

        panel
            .add(tacticalField)
            .grow()
            .padBottom(8f)
            .row();

        panel
            .add(
                createMatchMomentumPanel()
            )
            .growX()
            .height(74f);

        return panel;
    }

    /**
     * Escurece somente a área fora do campo. Quatro faixas deixam uma janela
     * transparente ao redor do gramado, preservando a leitura da jogada.
     */
    private void buildDangerFocusOverlay() {
        dangerFocusLayer = new Group();
        dangerFocusLayer.setTouchable(Touchable.disabled);
        dangerFocusLayer.setVisible(false);
        dangerFocusLayer.getColor().a = 0f;

        for (int index = 0; index < dangerFocusShades.length; index++) {
            dangerFocusShades[index] = new Image(
                StyleFactory.createSolid(new Color(0f, 0.015f, 0.01f, 0.74f))
            );
            dangerFocusLayer.addActor(dangerFocusShades[index]);
        }

        dangerFocusBanner = new Table();
        dangerFocusBanner.setBackground(
            StyleFactory.createRoundedPanel(
                new Color(0.035f, 0.10f, 0.065f, 0.98f),
                StyleFactory.PLAYOFF_GOLD
            )
        );
        Label warning = ScreenUI.createBoldValue(
            game.skin,
            "⚠  ATAQUE PERIGOSO",
            StyleFactory.SOFT_YELLOW,
            Align.center
        );
        warning.setFontScale(0.62f);
        dangerFocusBanner.add(warning).pad(9f, 22f, 9f, 22f);
        dangerFocusLayer.addActor(dangerFocusBanner);

        dangerFocusNarration = new Table();
        dangerFocusNarration.setTransform(true);
        dangerFocusNarration.setOrigin(Align.center);
        dangerFocusNarration.setBackground(
            StyleFactory.createRoundedPanel(
                new Color(0.018f, 0.055f, 0.04f, 0.98f),
                StyleFactory.PLAYOFF_GOLD
            )
        );
        dangerFocusNarration.pad(9f, 12f, 10f, 12f);

        Table liveHeader = new Table();
        dangerFocusClubLabel = ScreenUI.createBoldValue(
            game.skin,
            "●  TRANSMISSÃO AO VIVO",
            ScreenUI.SUCCESS,
            Align.left
        );
        dangerFocusClubLabel.setFontScale(.42f);
        dangerFocusPhaseLabel = ScreenUI.createBoldValue(
            game.skin,
            "PERIGO 1/3",
            StyleFactory.SOFT_YELLOW,
            Align.right
        );
        dangerFocusPhaseLabel.setFontScale(.42f);
        liveHeader.add(dangerFocusClubLabel).growX().left();
        liveHeader.add(dangerFocusPhaseLabel).right();
        dangerFocusNarration.add(liveHeader).growX().padBottom(5f).row();

        dangerFocusHeadlineLabel = ScreenUI.createBoldValue(
            game.skin,
            "A JOGADA GANHA PERIGO",
            StyleFactory.SOFT_YELLOW,
            Align.left
        );
        dangerFocusHeadlineLabel.setFontScale(.44f);
        dangerFocusNarration.add(dangerFocusHeadlineLabel).growX().left().padBottom(3f).row();

        dangerFocusCommentaryLabel = new Label("", game.skin, "font-bold");
        dangerFocusCommentaryLabel.setFontScale(.55f);
        dangerFocusCommentaryLabel.setColor(Color.WHITE);
        dangerFocusCommentaryLabel.setAlignment(Align.left);
        dangerFocusCommentaryLabel.setWrap(true);
        dangerFocusNarration.add(dangerFocusCommentaryLabel).growX().height(49f).left();
        dangerFocusLayer.addActor(dangerFocusNarration);

        stage.addActor(dangerFocusLayer);
        layoutDangerFocusOverlay();
    }

    private void showDangerFocus() {
        if (dangerFocusLayer == null || tacticalField == null) return;

        layoutDangerFocusOverlay();
        tacticalField.setDangerFocus(true);
        if (dangerFocusVisible) return;

        dangerFocusVisible = true;
        dangerFocusLayer.clearActions();
        dangerFocusLayer.setVisible(true);
        dangerFocusLayer.getColor().a = 0f;
        dangerFocusLayer.addAction(Actions.fadeIn(0.20f, Interpolation.fade));

        dangerFocusBanner.clearActions();
        dangerFocusBanner.setTransform(true);
        dangerFocusBanner.setOrigin(Align.center);
        dangerFocusBanner.setScale(.96f);
        dangerFocusBanner.addAction(
            Actions.sequence(
                Actions.scaleTo(1.035f, 1.035f, .13f, Interpolation.sineOut),
                Actions.scaleTo(1f, 1f, .16f, Interpolation.sine)
            )
        );
    }

    private void hideDangerFocus() {
        if (tacticalField != null) tacticalField.setDangerFocus(false);
        if (dangerFocusLayer == null || !dangerFocusVisible) return;

        dangerFocusVisible = false;
        dangerFocusLayer.clearActions();
        dangerFocusLayer.addAction(
            Actions.sequence(
                Actions.fadeOut(0.16f, Interpolation.fade),
                Actions.visible(false)
            )
        );
    }

    private void layoutDangerFocusOverlay() {
        if (dangerFocusLayer == null || tacticalField == null) return;

        float worldWidth = stage.getViewport().getWorldWidth();
        float worldHeight = stage.getViewport().getWorldHeight();
        dangerFocusLayer.setBounds(0f, 0f, worldWidth, worldHeight);

        Vector2 fieldOrigin = tacticalField.localToStageCoordinates(new Vector2(0f, 0f));
        float margin = 34f;
        float fieldX = MathUtils.clamp(fieldOrigin.x - margin, 0f, worldWidth);
        float fieldY = MathUtils.clamp(fieldOrigin.y - margin, 0f, worldHeight);
        float fieldRight = MathUtils.clamp(
            fieldOrigin.x + tacticalField.getWidth() + margin,
            0f,
            worldWidth
        );
        float fieldTop = MathUtils.clamp(
            fieldOrigin.y + tacticalField.getHeight() + margin,
            0f,
            worldHeight
        );
        float fieldWidth = Math.max(0f, fieldRight - fieldX);
        float fieldHeight = Math.max(0f, fieldTop - fieldY);

        dangerFocusShades[0].setBounds(0f, 0f, worldWidth, fieldY);
        dangerFocusShades[1].setBounds(0f, fieldTop, worldWidth, Math.max(0f, worldHeight - fieldTop));
        dangerFocusShades[2].setBounds(0f, fieldY, fieldX, fieldHeight);
        dangerFocusShades[3].setBounds(fieldRight, fieldY, Math.max(0f, worldWidth - fieldRight), fieldHeight);

        dangerFocusBanner.pack();
        float bannerX = fieldX + (fieldWidth - dangerFocusBanner.getWidth()) * 0.5f;
        float bannerY = Math.max(fieldY + 10f, fieldTop - dangerFocusBanner.getHeight() - 12f);
        dangerFocusBanner.setPosition(bannerX, bannerY);

        if (dangerFocusNarration != null) {
            float narrationWidth = Math.min(418f, Math.max(300f, worldWidth - fieldRight - 28f));
            float narrationHeight = 120f;
            float narrationX = fieldRight + 12f;
            float narrationY = fieldY + Math.max(12f, fieldHeight - narrationHeight - 54f);

            if (eventScroll != null && eventScroll.getWidth() >= 290f) {
                Vector2 narrationOrigin = eventScroll.localToStageCoordinates(new Vector2(0f, 0f));
                narrationWidth = Math.min(418f, eventScroll.getWidth() - 12f);
                narrationX = narrationOrigin.x + 6f;
                narrationY = narrationOrigin.y
                    + Math.max(8f, eventScroll.getHeight() - narrationHeight - 8f);
            } else if (narrationX + narrationWidth > worldWidth - 8f) {
                narrationWidth = Math.min(700f, Math.max(300f, fieldWidth - 36f));
                narrationX = fieldX + (fieldWidth - narrationWidth) * .5f;
                narrationY = fieldY + 16f;
            }

            dangerFocusNarration.setBounds(narrationX, narrationY, narrationWidth, narrationHeight);
            dangerFocusNarration.invalidateHierarchy();
        }
    }

    private Table createMatchMomentumPanel() {

        Table panel =
            ScreenUI.createSubtlePanel();

        Table heading =
            new Table();

        Label title =
            ScreenUI.createSubtitle(
                game.skin,
                "IMPACTO DA PARTIDA"
            );

        title.setFontScale(0.48f);
        title.setColor(StyleFactory.CREME_AGED);

        heading.add(title).left().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, "DOMÍNIO AO VIVO")).right();

        panel.add(heading).growX().padBottom(3f).row();

        Table graph =
            new Table();

        if (homeLogoTexture != null) {
            Image homeLogo = new Image(new TextureRegionDrawable(homeLogoTexture));
            homeLogo.setScaling(Scaling.fit);
            graph.add(homeLogo).size(42f).padRight(9f);
        }

        momentumBars = new Table();
        momentumBars.bottom();
        graph.add(momentumBars).growX().height(35f);

        if (awayLogoTexture != null) {
            Image awayLogo = new Image(new TextureRegionDrawable(awayLogoTexture));
            awayLogo.setScaling(Scaling.fit);
            graph.add(awayLogo).size(42f).padLeft(9f);
        }

        panel.add(graph).growX().height(40f);
        renderMomentumBars();

        return panel;
    }

    private void addMomentumSample() {

        float homeControl =
            match.getHomePossession()
                + (float) (match.getHomeXG() * 15d)
                + match.getHomeShots() * 2f
                + match.getHomeShotsOnTarget() * 3f;

        float awayControl =
            match.getAwayPossession()
                + (float) (match.getAwayXG() * 15d)
                + match.getAwayShots() * 2f
                + match.getAwayShotsOnTarget() * 3f;

        float balance = Math.max(
            -1f,
            Math.min(
                1f,
                (homeControl - awayControl) / 35f
            )
        );

        momentumHistory.add(balance);

        if (momentumHistory.size() > 52) {
            momentumHistory.remove(0);
        }

        renderMomentumBars();
    }

    private void renderMomentumBars() {

        if (momentumBars == null) {
            return;
        }

        momentumBars.clearChildren();

        if (momentumHistory.isEmpty()) {
            for (int index = 0; index < 26; index++) {
                momentumHistory.add(0f);
            }
        }

        for (Float value : momentumHistory) {
            float magnitude = Math.abs(value);
            float height = 4f + magnitude * 28f;
            Color color = value > 0.08f
                ? homeStatColor()
                : value < -0.08f
                    ? awayStatColor()
                    : Color.valueOf("7A807A");

            Table column = new Table();
            column.bottom();

            Table bar = new Table();
            bar.background(StyleFactory.createSolid(color));

            column.add().expandY().row();
            column.add(bar).width(7f).height(height);

            momentumBars.add(column).width(9f).height(35f);
        }
    }

    // =========================================================
    // RIGHT COLUMN
    // =========================================================

    private Table createRightColumn() {

        Table column =
            new Table();

        column.top();

        column
            .add(
                createStatsPanel()
            )
            .growX()
            .height(276f)
            .padBottom(10f)
            .row();

        column
            .add(
                createEventsPanel()
            )
            .grow();

        return column;
    }

    // =========================================================
    // STATS
    // =========================================================

    private Table createStatsPanel() {

        Table panel =
            ScreenUI.createPanel();

        panel.top();

        panel
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "ESTATÍSTICAS"
                )
            )
            .left()
            .colspan(3)
            .padBottom(8f)
            .row();

        homePossessionLabel = createStatValue("50%", homeStatColor());
        awayPossessionLabel = createStatValue("50%", awayStatColor());
        homeShotsLabel = createStatValue("0", homeStatColor());
        awayShotsLabel = createStatValue("0", awayStatColor());
        homeTargetShotsLabel = createStatValue("0", homeStatColor());
        awayTargetShotsLabel = createStatValue("0", awayStatColor());
        homeCornersLabel = createStatValue("0", homeStatColor());
        awayCornersLabel = createStatValue("0", awayStatColor());
        homeFoulsLabel = createStatValue("0", homeStatColor());
        awayFoulsLabel = createStatValue("0", awayStatColor());
        homeXgLabel = createStatValue("0.00", homeStatColor());
        awayXgLabel = createStatValue("0.00", awayStatColor());

        addStatPair(panel, "POSSE", homePossessionLabel, awayPossessionLabel);
        addStatPair(panel, "FINALIZAÇÕES", homeShotsLabel, awayShotsLabel);
        addStatPair(panel, "NO ALVO", homeTargetShotsLabel, awayTargetShotsLabel);
        addStatPair(panel, "ESCANTEIOS", homeCornersLabel, awayCornersLabel);
        addStatPair(panel, "FALTAS", homeFoulsLabel, awayFoulsLabel);
        addStatPair(panel, "xG", homeXgLabel, awayXgLabel);

        return panel;
    }

    private Label createStatValue(
        String text,
        Color color
    ) {

        Label label =
            new Label(
                text,
                game.skin,
                "font-bold"
            );

        label.setFontScale(0.58f);
        label.setColor(color);
        label.setAlignment(Align.center);

        return label;
    }

    private void addStatPair(
        Table table,
        String title,
        Label homeValue,
        Label awayValue
    ) {

        Table row =
            ScreenUI.createSubtlePanel();

        Label category =
            ScreenUI.createSubtitle(
                game.skin,
                title
            );

        category.setFontScale(0.48f);
        category.setColor(StyleFactory.CREME_AGED);
        category.setAlignment(Align.center);

        row.add(homeValue).width(72f).left();
        row.add(category).expandX().center();
        row.add(awayValue).width(72f).right();

        table
            .add(row)
            .growX()
            .height(29f)
            .padBottom(3f)
            .row();
    }

    private Color homeStatColor() {

        return Color.valueOf("3A9BFF");
    }

    private Color awayStatColor() {

        return Color.valueOf("FF5959");
    }

    // =========================================================
    // EVENTS
    // =========================================================

    private Table createEventsPanel() {

        Table panel =
            ScreenUI.createPanel();

        panel.top();

        panel
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "NARRAÇÃO DA PARTIDA"
                )
            )
            .left()
            .padBottom(8f)
            .row();

        eventTable =
            new Table();

        eventTable.top();
        eventTable.left();

        Label kickoff =
            ScreenUI.createValueLabel(
                game.skin,
                "0'   A bola está rolando.",
                ScreenUI.MUTED_TEXT,
                Align.left
            );

        kickoff.setFontScale(0.50f);

        eventTable
            .add(kickoff)
            .growX()
            .left()
            .padBottom(5f)
            .row();

        eventScroll =
            new ScrollPane(
                eventTable,
                game.skin
            );

        eventScroll.setFadeScrollBars(
            false
        );

        panel
            .add(eventScroll)
            .grow();

        return panel;
    }

    // =========================================================
    // CONTROLS
    // =========================================================

    private Table createControlBar() {

        Table bar =
            ScreenUI.createPanel();

        ImageTextButton tactics =
            IconTextButton.create(
                "TÁTICAS",
                game.skin,
                "Icons8/icons8-estrutura-em-árvore-50.png"
            );

        tactics
            .getLabel()
            .setFontScale(
                0.58f
            );

        tactics.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    if (!matchFinished) {

                        openTacticsDialog();
                    }
                }
            }
        );

        bar
            .add(tactics)
            .width(155f)
            .height(42f)
            .padRight(8f);

        pauseButton =
            ScreenUI.createInteractiveButton(
                "PAUSAR",
                game.skin
            );

        pauseButton
            .getLabel()
            .setFontScale(
                0.58f
            );

        pauseButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    toggleManualPause();
                }
            }
        );

        bar
            .add(pauseButton)
            .width(135f)
            .height(42f)
            .padRight(8f);

        speed1xButton =
            ScreenUI.createInteractiveButton(
                "1x",
                game.skin
            );

        speed2xButton =
            ScreenUI.createInteractiveButton(
                "2.5x",
                game.skin
            );

        speedAutoButton =
            ScreenUI.createInteractiveButton(
                "AUTO 2.5x",
                game.skin
            );

        speed1xButton
            .getLabel()
            .setFontScale(
                0.54f
            );

        speed2xButton
            .getLabel()
            .setFontScale(
                0.54f
            );

        speedAutoButton
            .getLabel()
            .setFontScale(
                0.50f
            );

        speedAutoButton.setColor(
            StyleFactory.GOLD
        );

        speed1xButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    automaticSpeed = false;
                    timeScale = 1f;
                    syncTacticalFieldSpeed();

                    updateSpeedButtons(
                        speed1xButton
                    );
                }
            }
        );

        speed2xButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    automaticSpeed = false;
                    timeScale = 2.5f;
                    syncTacticalFieldSpeed();

                    updateSpeedButtons(
                        speed2xButton
                    );
                }
            }
        );

        speedAutoButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    automaticSpeed = true;
                    applyAutomaticPace(dangerFocusVisible);
                    if (paused || goalFrozen) showAutomaticPauseStatus();
                    updateSpeedButtons(speedAutoButton);
                }
            }
        );

        bar
            .add(speed1xButton)
            .width(58f)
            .height(42f)
            .padRight(4f);

        bar
            .add(speed2xButton)
            .width(68f)
            .height(42f)
            .padRight(4f);

        bar
            .add(speedAutoButton)
            .width(92f)
            .height(42f);

        bar
            .add()
            .expandX();

        Label substitutions =
            ScreenUI.createSubtitle(
                game.skin,
                "SUBSTITUIÇÕES: " +
                    substitutionsUsed +
                    "/5"
            );

        bar
            .add(substitutions)
            .padRight(15f);

        ImageTextButton simulate =
            IconTextButton.create(
                "SIMULAR RESTANTE",
                game.skin,
                "Icons8/icons8-ativa-modo-rápido-50.png"
            );

        simulate
            .getLabel()
            .setFontScale(
                0.58f
            );

        simulate.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    simulateRemainingMatch();
                }
            }
        );

        bar
            .add(simulate)
            .width(220f)
            .height(42f);

        return bar;
    }

    /** Controles essenciais nunca ficam bloqueados por uma animação de lance. */
    private void toggleManualPause() {
        if (matchFinished) return;

        paused = !paused;
        setVisualPlaybackPaused(paused);
        updatePauseButtonLabels();

        if (matchStateLabel != null) {
            if (penaltyShootoutAnimationRunning) {
                updatePenaltyShootoutState(paused ? "PÊNALTIS PAUSADOS" : null);
            } else {
                matchStateLabel.setText(paused ? "PAUSADO" : "EM JOGO");
                matchStateLabel.setColor(paused ? ScreenUI.WARNING : ScreenUI.SUCCESS);
            }
        }

        if (paused) {
            showAutomaticPauseStatus();
        } else {
            applyAutomaticPace(dangerFocusVisible);
        }
    }

    private void updatePauseButtonLabels() {
        String label = paused ? "CONTINUAR" : "PAUSAR";
        if (pauseButton != null) pauseButton.setText(label);
        if (goalPauseButton != null) goalPauseButton.setText(label);
    }

    private void setVisualPlaybackPaused(boolean visualPaused) {
        if (tacticalField != null) {
            tacticalField.setAnimationPaused(visualPaused);
        }
    }

    // =========================================================
    // TACTICS
    // =========================================================

    private void openTacticsDialog() {

        paused =
            true;

        setVisualPlaybackPaused(true);

        showAutomaticPauseStatus();

        if (
            pauseButton != null
        ) {
            updatePauseButtonLabels();
        }

        if (
            matchStateLabel != null
        ) {

            matchStateLabel.setText(
                "TÁTICAS"
            );

            matchStateLabel.setColor(
                StyleFactory.GOLD
            );
        }

        TacticsDialog dialog =
            new TacticsDialog(
                game,
                playerClub,
                substitutionsUsed,
                substitutedPlayers,
                matchBenchPlayers,
                awaitingInjurySubstitution,

                () -> {

                    applyTacticalChanges();

                    paused =
                        false;

                    setVisualPlaybackPaused(false);

                    applyAutomaticPace(false);

                    updatePauseButtonLabels();

                    matchStateLabel.setText(
                        "EM JOGO"
                    );

                    matchStateLabel.setColor(
                        ScreenUI.SUCCESS
                    );

                    if (
                        awaitingHalftimeLineup
                    ) {

                        awaitingHalftimeLineup =
                            false;

                        if (
                            simulateAfterHalftime
                        ) {

                            simulateAfterHalftime =
                                false;

                            simulateRemainingMatch();

                        } else {

                            scheduleNextMinute(
                                baseInterval /
                                    timeScale
                            );
                        }

                    } else if (
                        awaitingInjurySubstitution
                    ) {

                        awaitingInjurySubstitution =
                            false;

                        scheduleNextMinute(
                            baseInterval /
                                timeScale
                        );

                    } else if (
                        awaitingRedCardTactics
                    ) {

                        awaitingRedCardTactics =
                            false;

                        scheduleNextMinute(
                            baseInterval /
                                timeScale
                        );
                    }
                },

                (
                    outPlayer,
                    inPlayer
                ) -> {

                    match.registerSubstitution(
                        outPlayer,
                        inPlayer,
                        currentMinute,
                        playerClub
                    );

                    substitutionsUsed++;

                    if (
                        outPlayer != null &&
                            !substitutedPlayers
                                .contains(
                                    outPlayer
                                )
                    ) {

                        substitutedPlayers.add(
                            outPlayer
                        );
                    }

                    String description =
                        outPlayer != null
                            ? "Sai " +
                                outPlayer.getName() +
                                ", entra " +
                                inPlayer.getName() +
                                " (" +
                                playerClub.getName() +
                                ")."
                            : "Substituição por lesão: entra " +
                                inPlayer.getName() +
                                " (" +
                                playerClub.getName() +
                                ").";

                    MatchEvent substitution =
                        new MatchEvent(
                            currentMinute,
                            description,
                            "SUBSTITUICAO",
                            playerClub ==
                                match.getHomeTeam()
                        );

                    updateEvents(
                        substitution
                    );

                    applyTacticalChanges();
                },

                () ->
                    applyTacticalChanges()
            );

        dialog.show(
            stage
        );
    }

    private void initializeMatchBench() {
        matchBenchPlayers.clear();
        if (playerClub != null) matchBenchPlayers.addAll(playerClub.getBenchPlayers());
    }

    private void showHalftimeSequence() {

        halftimeHandled =
            true;

        awaitingHalftimeLineup =
            true;

        paused =
            true;

        setVisualPlaybackPaused(true);

        showAutomaticPauseStatus();

        refreshMatchStats();

        if (
            pauseButton != null
        ) {

            pauseButton.setText(
                "INTERVALO"
            );
        }

        if (
            matchStateLabel != null
        ) {

            matchStateLabel.setText(
                "INTERVALO"
            );

            matchStateLabel.setColor(
                StyleFactory.SOFT_YELLOW
            );
        }

        Dialog halftimeDialog =
            new Dialog(
                "",
                game.skin
            ) {

                @Override
                protected void result(
                    Object object
                ) {

                    if (
                        Boolean.TRUE.equals(
                            object
                        )
                    ) {

                        openTacticsDialog();
                    }
                }
            };

        halftimeDialog.setModal(
            true
        );

        Table content =
            halftimeDialog.getContentTable();

        content.pad(
            18f,
            24f,
            12f,
            24f
        );

        Label title =
            new Label(
                "INTERVALO",
                game.skin,
                "font-title"
            );

        title.setFontScale(
            0.88f
        );

        title.setColor(
            StyleFactory.PLAYOFF_GOLD
        );

        title.setAlignment(
            Align.center
        );

        content
            .add(title)
            .width(640f)
            .padBottom(10f)
            .row();

        String scoreText =
            ScreenUI.shorten(
                match.getHomeTeam()
                    .getName(),
                20
            ) +
                "   " +
                match.getHomeGoals() +
                "  -  " +
                match.getAwayGoals() +
                "   " +
                ScreenUI.shorten(
                    match.getAwayTeam()
                        .getName(),
                    20
                );

        Label score =
            new Label(
                scoreText,
                game.skin,
                "font-bold"
            );

        score.setFontScale(
            0.72f
        );

        score.setColor(
            StyleFactory.TEXT_PRIMARY
        );

        score.setAlignment(
            Align.center
        );

        content
            .add(score)
            .width(640f)
            .padBottom(14f)
            .row();

        Table summary =
            ScreenUI.createSubtlePanel();

        addHalftimeStat(
            summary,
            "POSSE",
            match.getHomePossession() +
                "%   -   " +
                match.getAwayPossession() +
                "%"
        );

        addHalftimeStat(
            summary,
            "FINALIZAÇÕES",
            match.getHomeShots() +
                "   -   " +
                match.getAwayShots()
        );

        addHalftimeStat(
            summary,
            "NO ALVO",
            match.getHomeShotsOnTarget() +
                "   -   " +
                match.getAwayShotsOnTarget()
        );

        addHalftimeStat(
            summary,
            "xG",
            String.format(
                Locale.US,
                "%.2f   -   %.2f",
                match.getHomeXG(),
                match.getAwayXG()
            )
        );

        content
            .add(summary)
            .width(500f)
            .padBottom(13f)
            .row();

        Label instruction =
            ScreenUI.createSubtitle(
                game.skin,
                "Confira a escalação e ajuste sua equipe antes do segundo tempo."
            );

        instruction.setAlignment(
            Align.center
        );

        content
            .add(instruction)
            .width(640f)
            .padBottom(4f)
            .row();

        TextButton lineupButton =
            ScreenUI.createPrimaryButton(
                game.skin,
                "VER ESCALAÇÃO"
            );

        lineupButton
            .getLabel()
            .setFontScale(
                0.58f
            );

        halftimeDialog.button(
            lineupButton,
            true
        );

        halftimeDialog.show(
            stage
        );
    }

    private void addHalftimeStat(
        Table table,
        String title,
        String value
    ) {

        table
            .add(
                ScreenUI.createSubtitle(
                    game.skin,
                    title
                )
            )
            .left()
            .expandX()
            .padBottom(6f);

        table
            .add(
                ScreenUI.createBoldValue(
                    game.skin,
                    value,
                    StyleFactory.SOFT_YELLOW,
                    Align.right
                )
            )
            .right()
            .padBottom(6f)
            .row();
    }

    private void applyTacticalChanges() {

        if (
            playerClub == null
        ) {

            return;
        }

        List<Player> starters =
            new ArrayList<>(
                playerClub
                    .getTacticsMap()
                    .values()
            );

        playerClub
            .getStartingXI()
            .clear();

        playerClub
            .getStartingXI()
            .addAll(
                starters
            );

        if (
            tacticalField != null
        ) {

            tacticalField.setTeams(
                match.getHomeTeam(),
                match.getAwayTeam()
            );
        }

        tacticalDecisionSnapshot = TacticalDecisionSnapshot.capture(
            match,
            playerClub,
            currentMinute,
            playerHighRegains,
            playerTransitions
        );
        showTacticalFeedback(
            "AJUSTE REGISTRADO",
            "Vou observar como a equipe responde nos próximos minutos.",
            StyleFactory.SOFT_YELLOW
        );
    }

    // =========================================================
    // AUXILIAR TÁTICO
    // =========================================================

    private void updateTacticalCounters() {
        if (playerClub == null) return;
        boolean home = match.getHomeTeam() == playerClub;
        playerHighRegains = home ? match.getHomeHighRegains() : match.getAwayHighRegains();
        opponentHighRegains = home ? match.getAwayHighRegains() : match.getHomeHighRegains();
        playerTransitions = home ? match.getHomeTransitions() : match.getAwayTransitions();
        opponentTransitions = home ? match.getAwayTransitions() : match.getHomeTransitions();
    }

    private void maybeShowTacticalFeedback() {
        if (playerClub == null || currentMinute < 8 || matchFinished) return;

        if (
            tacticalDecisionSnapshot != null &&
                currentMinute >= tacticalDecisionSnapshot.minute + 6
        ) {
            TacticalDecisionSnapshot snapshot = tacticalDecisionSnapshot;
            tacticalDecisionSnapshot = null;
            showDecisionEvaluation(snapshot);
            return;
        }

        if (currentMinute - lastTacticalFeedbackMinute < 12) return;

        TacticalSuitabilityEvaluator.Profile profile =
            TacticalSuitabilityEvaluator.evaluate(playerClub, playerClub.getStartingXI());
        double sustainability = TacticalSuitabilityEvaluator.calculateSustainability(
            profile.getEffectivePhysical(),
            playerClub.getTempo(),
            playerClub.getPressure(),
            currentMinute
        );

        int shotDifference = playerShots() - opponentShots();
        int possession = playerPossession();
        int scoreDifference = playerGoals() - opponentGoals();

        if (currentMinute >= 62 && sustainability < .84d) {
            showTacticalFeedback(
                "INTENSIDADE CAINDO",
                "Nossa capacidade física já não sustenta o ritmo e a pressão. Considere reduzir a carga ou renovar o fôlego.",
                ScreenUI.WARNING
            );
        } else if (opponentHighRegains >= 2 && playerClub.getPassing() <= 40f) {
            showTacticalFeedback(
                "SAÍDA SOB PRESSÃO",
                "Eles estão recuperando alto contra nosso passe curto. Um jogo mais direto pode escapar da primeira linha.",
                ScreenUI.WARNING
            );
        } else if (playerHighRegains >= 2 && playerClub.getPressure() >= 70f) {
            showTacticalFeedback(
                "PRESSÃO FUNCIONANDO",
                "Estamos recuperando a bola no campo ofensivo. A pressão está produzindo vantagem real.",
                ScreenUI.SUCCESS
            );
        } else if (playerTransitions >= 2 && playerClub.getTempo() >= 60f) {
            showTacticalFeedback(
                "ESPAÇO NAS TRANSIÇÕES",
                "Nossa aceleração após recuperar a bola está encontrando a defesa adversária aberta.",
                ScreenUI.SUCCESS
            );
        } else if (opponentTransitions >= playerTransitions + 3) {
            showTacticalFeedback(
                "TRANSIÇÃO DEFENSIVA EXPOSTA",
                "O adversário está escapando com frequência depois das nossas perdas. Precisamos proteger melhor a retaguarda.",
                ScreenUI.WARNING
            );
        } else if (possession >= 59 && shotDifference >= 0) {
            showTacticalFeedback(
                "CONTROLE DO JOGO",
                "Estamos circulando a bola com segurança e mantendo o adversário longe do controle da partida.",
                ScreenUI.SUCCESS
            );
        } else if (shotDifference >= 4) {
            showTacticalFeedback(
                "VANTAGEM TERRITORIAL",
                "A estrutura está criando finalizações com frequência. Temos " + shotDifference + " chutes de vantagem.",
                ScreenUI.SUCCESS
            );
        } else if (shotDifference <= -4) {
            showTacticalFeedback(
                "ESTAMOS CEDENDO ESPAÇO",
                "O adversário finaliza demais. Precisamos de mais cobertura ou menos jogadores comprometidos à frente.",
                ScreenUI.WARNING
            );
        } else if (scoreDifference > 0 && playerClub.getMentalityValue() >= 78f) {
            showTacticalFeedback(
                "ATENÇÃO À VANTAGEM",
                "Estamos vencendo, mas continuamos expondo muitos jogadores. Há risco desnecessário nas transições.",
                StyleFactory.SOFT_YELLOW
            );
        } else if (scoreDifference < 0 && currentMinute >= 68 && playerClub.getMentalityValue() <= 40f) {
            showTacticalFeedback(
                "POUCA PRESENÇA OFENSIVA",
                "Estamos atrás no placar e ainda comprometemos poucos jogadores com o ataque.",
                ScreenUI.WARNING
            );
        } else if (currentMinute <= 14) {
            int tacticalFit = profile.getOverallFitScore(playerClub);
            showTacticalFeedback(
                tacticalFit >= 76 ? "BOA EXECUÇÃO INICIAL" : "EXECUÇÃO EXIGENTE",
                tacticalFit >= 76
                    ? "O elenco iniciou confortável com as instruções. Adequação tática em " + tacticalFit + "%."
                    : "Algumas instruções não combinam bem com o XI atual. Adequação tática em " + tacticalFit + "%.",
                tacticalFit >= 76 ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW
            );
        }
    }

    private void showDecisionEvaluation(TacticalDecisionSnapshot snapshot) {
        int goalSwing = (playerGoals() - snapshot.playerGoals)
            - (opponentGoals() - snapshot.opponentGoals);
        int shotSwing = (playerShots() - snapshot.playerShots)
            - (opponentShots() - snapshot.opponentShots);
        int possessionGain = playerPossession() - snapshot.playerPossession;
        int newHighRegains = playerHighRegains - snapshot.playerHighRegains;
        int newTransitions = playerTransitions - snapshot.playerTransitions;

        if (goalSwing > 0) {
            showTacticalFeedback(
                "O AJUSTE FUNCIONOU",
                "A equipe respondeu à mudança e transformou a nova dinâmica em vantagem no placar.",
                ScreenUI.SUCCESS
            );
        } else if (shotSwing >= 2) {
            showTacticalFeedback(
                "RESPOSTA POSITIVA",
                "Depois da mudança, criamos " + shotSwing + " finalizações líquidas a mais que o adversário.",
                ScreenUI.SUCCESS
            );
        } else if (newHighRegains >= 2) {
            showTacticalFeedback(
                "PRESSÃO RESPONDEU",
                "O novo ajuste já gerou " + newHighRegains + " recuperações no campo ofensivo.",
                ScreenUI.SUCCESS
            );
        } else if (newTransitions >= 2) {
            showTacticalFeedback(
                "TRANSIÇÕES MELHORES",
                "A mudança abriu caminhos para acelerar após a recuperação da bola.",
                ScreenUI.SUCCESS
            );
        } else if (possessionGain >= 6) {
            showTacticalFeedback(
                "MAIS CONTROLE",
                "Ganhamos " + possessionGain + " pontos percentuais de posse desde o ajuste.",
                ScreenUI.SUCCESS
            );
        } else if (shotSwing <= -2) {
            showTacticalFeedback(
                "AJUSTE SEM RESPOSTA",
                "A mudança ainda não funcionou: o adversário criou mais e continua encontrando espaços.",
                ScreenUI.WARNING
            );
        } else {
            showTacticalFeedback(
                "EFEITO AINDA NEUTRO",
                "A partida se estabilizou, mas ainda não há evidência clara de vantagem com o novo ajuste.",
                ScreenUI.MUTED_TEXT
            );
        }
    }

    private void showTacticalFeedback(String titleText, String message, Color accent) {
        if (
            tacticalFeedbackHost == null ||
                message == null ||
                message.equals(lastTacticalFeedbackText)
        ) return;

        lastTacticalFeedbackText = message;
        lastTacticalFeedbackMinute = currentMinute;
        tacticalFeedbackHost.clear();

        Table card = ScreenUI.createSubtlePanel();
        card.pad(9f, 12f, 9f, 12f);
        card.setTouchable(Touchable.disabled);

        Table header = new Table();
        Label role = ScreenUI.createBoldValue(
            game.skin,
            "AUXILIAR TÁTICO • " + currentMinute + "'",
            accent,
            Align.left
        );
        role.setFontScale(.44f);
        header.add(role).growX().left();
        Label status = ScreenUI.createBoldValue(game.skin, titleText, accent, Align.right);
        status.setFontScale(.36f);
        status.setWrap(true);
        header.add(status).width(145f).right();
        card.add(header).growX().padBottom(5f).row();

        Label copy = ScreenUI.createSubtitle(game.skin, message);
        copy.setWrap(true);
        copy.setFontScale(.50f);
        copy.setColor(StyleFactory.CREME_AGED);
        card.add(copy).growX().width(370f).left();

        tacticalFeedbackHost.add(card).growX().top().left();
        card.getColor().a = 0f;
        card.moveBy(-18f, 0f);
        card.addAction(
            Actions.sequence(
                Actions.parallel(
                    Actions.fadeIn(.22f),
                    Actions.moveBy(18f, 0f, .22f, Interpolation.fade)
                ),
                Actions.delay(4.6f),
                Actions.fadeOut(.30f),
                Actions.removeActor()
            )
        );
    }

    private int playerGoals() {
        return match.getHomeTeam() == playerClub ? match.getHomeGoals() : match.getAwayGoals();
    }

    private int opponentGoals() {
        return match.getHomeTeam() == playerClub ? match.getAwayGoals() : match.getHomeGoals();
    }

    private int playerShots() {
        return match.getHomeTeam() == playerClub ? match.getHomeShots() : match.getAwayShots();
    }

    private int opponentShots() {
        return match.getHomeTeam() == playerClub ? match.getAwayShots() : match.getHomeShots();
    }

    private int playerPossession() {
        return match.getHomeTeam() == playerClub ? match.getHomePossession() : match.getAwayPossession();
    }

    // =========================================================
    // TIMER
    // =========================================================

    private void startTimer() {

        applyAutomaticPace(false);

        scheduleNextMinute(
            baseInterval /
                timeScale
        );
    }

    private void scheduleNextMinute(
        float delay
    ) {

        if (
            matchTimerTask != null
        ) {

            matchTimerTask.cancel();
        }

        matchTimerTask =
            Timer.schedule(
                new Timer.Task() {

                    @Override
                    public void run() {

                        if (
                            matchFinished
                        ) {

                            return;
                        }

                        if (
                            currentMinute ==
                                45 &&
                                !halftimeHandled
                        ) {

                            showHalftimeSequence();

                            return;
                        }

                        if (
                            !paused &&
                                !goalFrozen
                        ) {

                            hideDangerFocus();
                            applyAutomaticPace(false);

                            currentMinute++;

                            minuteLabel.setText(
                                currentMinute +
                                    "'"
                            );
                            consultAiManagers();

                            MatchEvent event =
                                game.matchEngine
                                    .simulateMinute(
                                        match,
                                        currentMinute
                                    );

                            boolean goalEvent =
                                event != null &&
                                    "GOL".equals(
                                        event.type
                                    );

                            boolean possessionSequenceEvent =
                                event != null &&
                                    event.getPossessionSequence() != null;

                            /*
                             * O motor atualiza o resultado no instante em
                             * que gera o evento. Na transmissão, porém, o
                             * placar e a narração só podem avançar quando a
                             * finalização tiver chegado à rede e o banner de
                             * gol estiver visível.
                             */
                            if (!goalEvent) {
                                refreshMatchStats();
                                updateTacticalCounters();
                                maybeShowTacticalFeedback();
                            }

                            if (
                                event != null
                            ) {

                                if (goalEvent || possessionSequenceEvent) {
                                    processVisualEvent(
                                        event
                                    );
                                    return;
                                }

                                updateEvents(
                                    event
                                );

                                boolean injuryNeedsTactics =
                                    shouldOpenInjuryTactics(
                                        event
                                    );

                                boolean redCardNeedsTactics =
                                    shouldOpenRedCardTactics(
                                        event
                                    );

                                if (injuryNeedsTactics) {
                                    awaitingInjurySubstitution =
                                        true;
                                }

                                if (redCardNeedsTactics) {
                                    awaitingRedCardTactics =
                                        true;
                                }

                                if (
                                    isCriticalMatchEvent(
                                        event
                                    )
                                ) {

                                    if (
                                        isPlayerClubEvent(
                                            event
                                        )
                                    ) {
                                        game.queueSquadAlert(
                                            event
                                        );
                                    }

                                    showCriticalEventPopup(
                                        event,
                                        injuryNeedsTactics ||
                                            redCardNeedsTactics
                                    );

                                    return;
                                }

                                processVisualEvent(
                                    event
                                );

                            }
                        }

                        if (
                            currentMinute >=
                                90
                        ) {

                            finishMatch();

                        } else {

                            scheduleNextMinute(
                                currentInterval /
                                    timeScale
                            );
                        }
                    }
                },
                delay
            );
    }

    // =========================================================
    // ALERTAS CRÍTICOS: LESÃO E EXPULSÃO
    // =========================================================

    private boolean isCriticalMatchEvent(
        MatchEvent event
    ) {
        return event != null &&
            (
                "LESIONADO".equals(
                    event.type
                ) ||
                isRedCardEvent(
                    event
                )
            );
    }

    private boolean isPlayerClubEvent(
        MatchEvent event
    ) {
        return event != null &&
            playerClub != null &&
            event.isHomeTeam ==
                (playerClub == match.getHomeTeam());
    }

    /** Mantém alertas do elenco também quando o restante é simulado. */
    private void queueCriticalEventForSquad(
        MatchEvent event
    ) {
        if (
            isCriticalMatchEvent(
                event
            ) &&
            isPlayerClubEvent(
                event
            )
        ) {
            game.queueSquadAlert(
                event
            );
        }
    }

    private boolean isRedCardEvent(
        MatchEvent event
    ) {
        if (
            event == null ||
                !"CARTAO".equals(
                    event.type
                )
        ) {
            return false;
        }

        String description =
            event.description != null
                ? event.description.toUpperCase()
                : "";

        return description.contains(
            "VERMELHO"
        ) || description.contains(
            "EXPULSO"
        );
    }

    /**
     * Pausa a simulação e informa qualquer evento grave. Para o clube do
     * usuário, o alerta oferece uma entrada direta para a tela de táticas.
     */
    private void showCriticalEventPopup(
        final MatchEvent event,
        final boolean needsTactics
    ) {
        paused = true;
        goalFrozen = false;
        setVisualPlaybackPaused(true);
        showAutomaticPauseStatus();

        if (pauseButton != null) {
            pauseButton.setText(
                "INTERRUPÇÃO"
            );
        }

        if (matchStateLabel != null) {
            matchStateLabel.setText(
                "OCORRÊNCIA"
            );
            matchStateLabel.setColor(
                "LESIONADO".equals(event.type)
                    ? ScreenUI.WARNING
                    : ScreenUI.DANGER
            );
        }

        Dialog dialog = new Dialog(
            "",
            game.skin
        ) {
            @Override
            protected void result(
                Object object
            ) {
                if (
                    Boolean.TRUE.equals(
                        object
                    ) && needsTactics
                ) {
                    openTacticsDialog();
                    return;
                }

                resumeAfterCriticalAlert();
            }
        };

        dialog.setModal(true);
        dialog.setMovable(false);
        dialog.setResizable(false);

        boolean injury = "LESIONADO".equals(event.type);
        Color accent = injury
            ? ScreenUI.WARNING
            : ScreenUI.DANGER;

        Table content = dialog.getContentTable();
        content.clear();
        content.background(
            StyleFactory.createMetallicBoard(
                720,
                360,
                Color.valueOf("151A17")
            )
        );
        content.pad(20f, 30f, 16f, 30f);

        String injuredName = injury && event.getInjuredPlayer() != null
            ? event.getInjuredPlayer().getName().toUpperCase()
            : "JOGADOR";

        Label title = new Label(
            injury
                ? injuredName + " CAI NO GRAMADO"
                : "CARTÃO VERMELHO!",
            game.skin,
            "font-title"
        );
        title.setFontScale(injury ? 0.72f : 0.96f);
        title.setColor(accent);
        title.setAlignment(Align.center);

        Label minute = new Label(
            injury ? event.minute + "'" : "MINUTO " + event.minute + "'",
            game.skin,
            "font-bold"
        );
        minute.setFontScale(0.47f);
        minute.setColor(StyleFactory.SOFT_YELLOW);
        minute.setAlignment(Align.center);

        Club affectedClub = event.isHomeTeam
            ? match.getHomeTeam()
            : match.getAwayTeam();

        Label club = new Label(
            affectedClub != null
                ? affectedClub.getName().toUpperCase()
                : "PARTIDA",
            game.skin,
            "font-bold"
        );
        club.setFontScale(0.52f);
        club.setColor(StyleFactory.CREME_AGED);
        club.setAlignment(Align.center);

        Label description = new Label(
            injury
                ? "Não parece conseguir continuar."
                : event.description != null
                    ? event.description
                    : "Ocorrência grave durante a partida.",
            game.skin
        );
        description.setFontScale(0.55f);
        description.setColor(Color.WHITE);
        description.setWrap(true);
        description.setAlignment(Align.center);

        content.add(title)
            .width(640f)
            .center()
            .padBottom(5f)
            .row();

        content.add(minute)
            .width(640f)
            .center()
            .padBottom(9f)
            .row();

        content.add(club)
            .width(640f)
            .center()
            .padBottom(12f)
            .row();

        content.add(description)
            .width(610f)
            .center()
            .padBottom(injury ? 8f : needsTactics ? 13f : 6f)
            .row();

        if (injury) {
            Label conditionLabel = new Label(
                "CONDIÇÃO",
                game.skin,
                "font-bold"
            );
            conditionLabel.setFontScale(0.48f);
            conditionLabel.setColor(ScreenUI.MUTED_TEXT);
            conditionLabel.setAlignment(Align.center);

            Label condition = new Label(
                event.getSuspectedInjury(),
                game.skin,
                "font-bold"
            );
            condition.setFontScale(0.58f);
            condition.setColor(accent);
            condition.setAlignment(Align.center);

            content.add(conditionLabel)
                .width(610f)
                .center()
                .padBottom(3f)
                .row();
            content.add(condition)
                .width(610f)
                .center()
                .padBottom(needsTactics ? 10f : 4f)
                .row();
        }

        if (needsTactics) {
            Label hint = new Label(
                injury
                    ? "A equipe médica recomenda avaliar uma substituição."
                    : "Seu time pode precisar de uma alteração na escalação.",
                game.skin
            );
            hint.setFontScale(0.48f);
            hint.setColor(ScreenUI.MUTED_TEXT);
            hint.setAlignment(Align.center);

            content.add(hint)
                .width(610f)
                .center()
                .padBottom(4f);
        }

        if (needsTactics && injury) {
            TextButton tacticsButton =
                ScreenUI.createPrimaryButton(
                    game.skin,
                    "SUBSTITUIR"
                );
            tacticsButton.getLabel().setFontScale(0.55f);
            dialog.button(tacticsButton, true);
        }

        TextButton continueButton =
            ScreenUI.createInteractiveButton(
                "CONTINUAR",
                game.skin
            );
        continueButton.getLabel().setFontScale(0.56f);
        dialog.button(continueButton, false);

        if (needsTactics && !injury) {
            TextButton tacticsButton =
                ScreenUI.createPrimaryButton(
                    game.skin,
                    "AJUSTAR TÁTICAS"
                );
            tacticsButton.getLabel().setFontScale(0.55f);
            dialog.button(tacticsButton, true);
        }

        dialog.show(stage);
    }

    private void resumeAfterCriticalAlert() {
        awaitingInjurySubstitution = false;
        awaitingRedCardTactics = false;
        paused = false;
        setVisualPlaybackPaused(false);
        applyAutomaticPace(false);

        if (pauseButton != null) {
            pauseButton.setText(
                "PAUSAR"
            );
        }

        if (matchStateLabel != null) {
            matchStateLabel.setText(
                "EM JOGO"
            );
            matchStateLabel.setColor(
                ScreenUI.SUCCESS
            );
        }

        scheduleNextMinute(
            baseInterval /
                timeScale
        );
    }

    // =========================================================
    // EVENT VISUALS
    // =========================================================

    private void processVisualEvent(
        MatchEvent event
    ) {

        if (event != null && event.getPossessionSequence() != null) {
            goalFrozen = true;
            currentInterval = 1.4f;
            dangerFocusAttackingClub = event.isHomeTeam
                ? match.getHomeTeam()
                : match.getAwayTeam();

            if (tacticalField == null) {
                finishPossessionSequence(event);
                return;
            }

            tacticalField.setAnimationSpeed(0.92f * timeScale);
            tacticalField.onPossessionSequence(
                event,
                this::updatePossessionStep,
                () -> finishPossessionSequence(event)
            );
            return;
        }

        if (
            "GOL".equals(
                event.type
            )
        ) {

            if (
                tacticalField != null
            ) {

                /*
                 * Bloqueia os controles durante a jogada, mas deixa o campo
                 * concluir os passes e a finalização antes do banner de gol.
                 */
                goalFrozen =
                    true;

                tacticalField
                    .setAnimationSpeed(
                        0.78f *
                            timeScale
                    );

                tacticalField
                    .onMatchEvent(
                        event,
                        () ->
                            triggerGoalFreeze(
                                event
                            )
                    );

            } else {

                triggerGoalFreeze(
                    event
                );
            }

            return;
        }

        if (
            tacticalField ==
                null
        ) {

            return;
        }

        if (
            "CHUTE".equals(
                event.type
            )
        ) {

            applyAutomaticPace(true);
            dangerFocusAttackingClub = event.isHomeTeam
                ? match.getHomeTeam()
                : match.getAwayTeam();
            showDangerFocus();
            updateDangerNarrationSpotlight(
                currentMinute + "'",
                event.description,
                PossessionSequence.Phase.FINALIZACAO
            );

            currentInterval =
                1.4f;

            tacticalField
                    .setAnimationSpeed(
                    0.85f *
                        timeScale
                );

            tacticalField
                .onMatchEvent(
                    event,
                    null
                );

        } else {

            applyAutomaticPace(false);

            currentInterval =
                0.22f;

            tacticalField
                    .setAnimationSpeed(
                    1.0f *
                        timeScale
                );

            tacticalField
                .onMatchEvent(
                    event,
                    null
                );
        }
    }

    private void finishPossessionSequence(MatchEvent event) {
        minuteLabel.setText(currentMinute + "'");
        hideDangerFocus();
        dangerFocusAttackingClub = null;

        if ("GOL".equals(event.type)) {
            triggerGoalFreeze(event);
            return;
        }

        refreshMatchStats();
        updateTacticalCounters();
        maybeShowTacticalFeedback();
        goalFrozen = false;
        currentInterval = baseInterval;
        applyAutomaticPace(false);
        matchStateLabel.setText("●  EM JOGO");
        matchStateLabel.setColor(ScreenUI.SUCCESS);

        if (currentMinute >= 90) {
            finishMatch();
        } else {
            scheduleNextMinute(baseInterval / timeScale);
        }
    }

    private boolean shouldOpenInjuryTactics(
        MatchEvent event
    ) {

        return event != null &&
            "LESIONADO".equals(
                event.type
            ) &&
            substitutionsUsed < 5 &&
            playerClub != null &&
            event.isHomeTeam ==
                (playerClub ==
                    match.getHomeTeam());
    }

    private boolean shouldOpenRedCardTactics(
        MatchEvent event
    ) {

        if (
            event == null ||
                !"CARTAO".equals(
                    event.type
                ) ||
                playerClub == null ||
                event.isHomeTeam !=
                    (playerClub ==
                        match.getHomeTeam())
        ) {

            return false;
        }

        return isRedCardEvent(
            event
        );
    }

    // =========================================================
    // STATS REFRESH
    // =========================================================

    private void refreshMatchStats() {

        scoreLabel.setText(
            match.getHomeGoals() +
                "   -   " +
                match.getAwayGoals()
        );

        homePossessionLabel.setText(match.getHomePossession() + "%");
        awayPossessionLabel.setText(match.getAwayPossession() + "%");
        homeShotsLabel.setText(String.valueOf(match.getHomeShots()));
        awayShotsLabel.setText(String.valueOf(match.getAwayShots()));
        homeTargetShotsLabel.setText(String.valueOf(match.getHomeShotsOnTarget()));
        awayTargetShotsLabel.setText(String.valueOf(match.getAwayShotsOnTarget()));
        homeCornersLabel.setText(String.valueOf(match.getHomeCorners()));
        awayCornersLabel.setText(String.valueOf(match.getAwayCorners()));
        homeFoulsLabel.setText(String.valueOf(match.getHomeFouls()));
        awayFoulsLabel.setText(String.valueOf(match.getAwayFouls()));
        homeXgLabel.setText(String.format(Locale.US, "%.2f", match.getHomeXG()));
        awayXgLabel.setText(String.format(Locale.US, "%.2f", match.getAwayXG()));

        addMomentumSample();

        if (
            tacticalField != null
        ) {

            tacticalField
                .setPossessionPercent(
                    match.getHomePossession()
                );
        }
    }

    // =========================================================
    // EVENTS
    // =========================================================

    private void updateEvents(
        MatchEvent event
    ) {

        if (
            event == null ||
                eventTable == null
        ) {

            return;
        }

        String commentary =
            MatchNarrator
                .generateCommentary(
                    event,
                    match
                );

        boolean dangerousNarration = isDangerousNarrationEvent(event);

        Table block = dangerousNarration
            ? new Table()
            : ScreenUI.createSubtlePanel();

        if (dangerousNarration) {
            block.setBackground(
                StyleFactory.createRoundedPanel(
                    new Color(.11f, .052f, .018f, .98f),
                    Color.valueOf("F5A623")
                )
            );
            block.setTransform(true);
            block.setOrigin(Align.center);
        }

        block.pad(6f, 8f, 6f, 8f);

        Color eventColor =
            getEventColor(
                event
            );

        Label minute =
            new Label(
                event.minute +
                    "'",
                game.skin,
                "font-bold"
            );

        minute.setFontScale(
            0.53f
        );

        minute.setColor(
            eventColor
        );

        Table minuteBadge =
            new Table();

        minuteBadge.background(
            StyleFactory.createRoundedPanel(
                Color.valueOf("18231C"),
                eventColor
            )
        );

        minuteBadge.add(minute).pad(4f, 5f, 4f, 5f);

        block
            .add(minuteBadge)
            .width(40f)
            .height(29f)
            .top()
            .left()
            .padRight(7f);

        Label text =
            new Label(
                commentary,
                game.skin
            );

        text.setFontScale(0.48f);

        text.setWrap(
            true
        );

        text.setColor(dangerousNarration ? StyleFactory.CREME_AGED : Color.WHITE);

        if (dangerousNarration) {
            Table narration = new Table();
            Label live = ScreenUI.createBoldValue(
                game.skin,
                "⚠  LANCE EM ALTA TENSÃO",
                Color.valueOf("FFB436"),
                Align.left
            );
            live.setFontScale(.39f);
            narration.add(live).growX().left().padBottom(2f).row();
            narration.add(text).growX().left();
            block.add(narration).growX().left();
            block.setScale(.985f);
            block.addAction(
                Actions.sequence(
                    Actions.scaleTo(1.015f, 1.015f, .11f, Interpolation.sineOut),
                    Actions.scaleTo(1f, 1f, .15f, Interpolation.sine)
                )
            );
        } else {
            block.add(text).growX().left();
        }

        eventTable
            .add(block)
            .growX()
            .padBottom(4f)
            .row();

        eventScroll.layout();

        eventScroll.setScrollPercentY(
            1f
        );
    }

    private void updatePossessionStep(PossessionSequence.Step step) {
        if (step == null || eventTable == null) return;

        String timestamp = String.format(
            Locale.ROOT,
            "%d:%02d",
            currentMinute,
            step.getSecond()
        );
        String phase = getSequencePhaseTitle(step.getPhase());
        NarrativeCategory category = step.getNarrativeCategory();

        boolean decisive = isDecisiveSequencePhase(step.getPhase());
        applyAutomaticPace(decisive);

        if (decisive) {
            showDangerFocus();
            updateDangerNarrationSpotlight(timestamp, step.getDescription(), step.getPhase());
        } else {
            hideDangerFocus();
        }

        minuteLabel.setText(timestamp);
        matchStateLabel.setText("●  " + category.getLabel());
        matchStateLabel.setColor(StyleFactory.SOFT_YELLOW);

        Table block = decisive ? new Table() : ScreenUI.createSubtlePanel();
        block.pad(5f, 7f, 5f, 7f);

        if (decisive) {
            block.setBackground(
                StyleFactory.createRoundedPanel(
                    new Color(.105f, .05f, .016f, .98f),
                    dangerColorForPhase(step.getPhase())
                )
            );
            block.setTransform(true);
            block.setOrigin(Align.center);
        }

        Label minute = new Label(timestamp, game.skin, "font-bold");
        minute.setFontScale(0.47f);
        minute.setColor(StyleFactory.SOFT_YELLOW);

        Table minuteBadge = new Table();
        minuteBadge.background(
            StyleFactory.createRoundedPanel(
                Color.valueOf("18231C"),
                StyleFactory.DARK_GOLD
            )
        );
        minuteBadge.add(minute).pad(4f, 4f, 4f, 4f);
        block.add(minuteBadge).width(52f).height(29f).top().left().padRight(7f);

        Label text = new Label(step.getDescription(), game.skin);
        text.setFontScale(decisive ? .49f : .46f);
        text.setWrap(true);
        text.setColor(decisive ? StyleFactory.CREME_AGED : Color.WHITE);

        Table narration = new Table();
        Label context = ScreenUI.createBoldValue(
            game.skin,
            decisive
                ? "⚠  " + dangerHeadlineForPhase(step.getPhase(), step.getDescription()) + "  •  " + phase
                : category.getIcon() + "  " + category.getLabel() + " / " + phase,
            decisive ? dangerColorForPhase(step.getPhase()) : StyleFactory.SOFT_YELLOW,
            Align.left
        );
        context.setFontScale(decisive ? .40f : .37f);
        narration.add(context).growX().left().padBottom(decisive ? 3f : 1f).row();
        narration.add(text).growX().left();
        block.add(narration).growX().left();

        if (decisive) {
            block.setScale(.985f);
            block.addAction(
                Actions.sequence(
                    Actions.scaleTo(1.012f, 1.012f, .10f, Interpolation.sineOut),
                    Actions.scaleTo(1f, 1f, .14f, Interpolation.sine)
                )
            );
        }

        eventTable.add(block).growX().padBottom(4f).row();
        eventScroll.layout();
        eventScroll.setScrollPercentY(1f);
    }

    private boolean isDecisiveSequencePhase(PossessionSequence.Phase phase) {
        return phase == PossessionSequence.Phase.ULTIMO_TERCO
            || phase == PossessionSequence.Phase.CRIACAO
            || phase == PossessionSequence.Phase.FINALIZACAO
            || phase == PossessionSequence.Phase.RESULTADO;
    }

    private boolean isDangerousNarrationEvent(MatchEvent event) {
        return event != null && (
            "CHUTE".equals(event.type)
                || event.getNarrativeCategory() == NarrativeCategory.CHANCE
        );
    }

    private void updateDangerNarrationSpotlight(
        String timestamp,
        String commentary,
        PossessionSequence.Phase phase
    ) {
        if (dangerFocusNarration == null || dangerFocusCommentaryLabel == null) return;

        Club attacker = dangerFocusAttackingClub;
        String clubName = attacker == null ? "ATAQUE EM CURSO" : attacker.getName().toUpperCase(Locale.ROOT);
        dangerFocusClubLabel.setText("●  AO VIVO  •  " + clubName + " ATACA");
        dangerFocusClubLabel.setColor(
            attacker == match.getAwayTeam() ? awayStatColor() : homeStatColor()
        );
        dangerFocusPhaseLabel.setText(dangerIntensityForPhase(phase));
        dangerFocusPhaseLabel.setColor(dangerColorForPhase(phase));
        dangerFocusHeadlineLabel.setText(dangerHeadlineForPhase(phase, commentary));
        dangerFocusHeadlineLabel.setColor(dangerColorForPhase(phase));
        dangerFocusCommentaryLabel.setText(
            (timestamp == null ? "" : timestamp + "  •  ")
                + (commentary == null ? "A jogada segue viva..." : commentary)
        );

        dangerFocusNarration.clearActions();
        dangerFocusNarration.setScale(.985f);
        dangerFocusNarration.addAction(
            Actions.sequence(
                Actions.scaleTo(1.018f, 1.018f, .11f, Interpolation.sineOut),
                Actions.scaleTo(1f, 1f, .17f, Interpolation.sine)
            )
        );
        dangerFocusCommentaryLabel.clearActions();
        dangerFocusCommentaryLabel.getColor().a = .55f;
        dangerFocusCommentaryLabel.addAction(Actions.fadeIn(.14f, Interpolation.fade));
    }

    private String dangerHeadlineForPhase(PossessionSequence.Phase phase, String commentary) {
        int variant = Math.floorMod(commentary == null ? 0 : commentary.hashCode(), 4);
        if (phase == PossessionSequence.Phase.FINALIZACAO) {
            String[] lines = {"É AGORA!", "VAI PARA O CHUTE!", "NA ZONA DE FINALIZAÇÃO!", "PRENDA A RESPIRAÇÃO!"};
            return lines[variant];
        }
        if (phase == PossessionSequence.Phase.RESULTADO) {
            String[] lines = {"DESFECHO DO LANCE", "TODOS OS OLHOS NA META", "A JOGADA CHEGA AO FIM", "O ESTÁDIO REAGE"};
            return lines[variant];
        }
        if (phase == PossessionSequence.Phase.CRIACAO) {
            String[] lines = {"A DEFESA ESTÁ SOB PRESSÃO", "O ÚLTIMO PASSE ENTRA", "HÁ ESPAÇO NA ÁREA", "A CHANCE ESTÁ MADURA"};
            return lines[variant];
        }
        String[] lines = {"A JOGADA GANHA PERIGO", "ATENÇÃO AO ÚLTIMO TERÇO", "O CAMPO SE ABRE", "A TORCIDA SE LEVANTA"};
        return lines[variant];
    }

    private String dangerIntensityForPhase(PossessionSequence.Phase phase) {
        if (phase == PossessionSequence.Phase.FINALIZACAO
            || phase == PossessionSequence.Phase.RESULTADO) return "PERIGO 3/3";
        if (phase == PossessionSequence.Phase.CRIACAO) return "PERIGO 2/3";
        return "PERIGO 1/3";
    }

    private Color dangerColorForPhase(PossessionSequence.Phase phase) {
        if (phase == PossessionSequence.Phase.FINALIZACAO) return Color.valueOf("FF5A3D");
        if (phase == PossessionSequence.Phase.RESULTADO) return StyleFactory.CREME_AGED;
        if (phase == PossessionSequence.Phase.CRIACAO) return Color.valueOf("FF962E");
        return StyleFactory.SOFT_YELLOW;
    }

    private String getSequencePhaseTitle(PossessionSequence.Phase phase) {
        if (phase == null) return "JOGADA";
        switch (phase) {
            case RECUPERACAO: return "RECUPERAÇÃO";
            case CONSTRUCAO: return "CONSTRUÇÃO";
            case PROGRESSAO: return "PROGRESSÃO";
            case ULTIMO_TERCO: return "ÚLTIMO TERÇO";
            case CRIACAO: return "CRIAÇÃO";
            case FINALIZACAO: return "FINALIZAÇÃO";
            case RESULTADO: return "DESFECHO";
            default: return "JOGADA";
        }
    }

    private Color getEventColor(
        MatchEvent event
    ) {
        NarrativeCategory category = event != null
            ? event.getNarrativeCategory()
            : NarrativeCategory.CONSTRUCAO;
        switch (category) {
            case GOL: return StyleFactory.SOFT_YELLOW;
            case TATICA:
            case PENALTI: return StyleFactory.GOLD;
            case FALTA: return Color.YELLOW;
            case LESAO: return ScreenUI.DANGER;
            case CHANCE: return StyleFactory.CREME_AGED;
            case PRESSAO: return ScreenUI.SUCCESS;
            case TRANSICAO:
            case SUBSTITUICAO: return Color.CYAN;
            case DUELO: return Color.valueOf("F0A448");
            case DEFESA: return Color.valueOf("75B9FF");
            case ERRO: return ScreenUI.WARNING;
            default: return Color.WHITE;
        }
    }

    // =========================================================
    // GOAL
    // =========================================================

    private void buildGoalOverlay() {

        goalOverlay =
            new Table() {
                @Override
                public void act(float delta) {
                    super.act(paused ? 0f : delta);
                }
            };

        goalOverlay.setFillParent(
            true
        );

        goalOverlay.setVisible(
            false
        );

        goalOverlay.setTransform(
            true
        );

        // O fundo escurece a transmissão, mas somente seus controles e o
        // banner capturam cliques. A barra normal permanece alcançável.
        goalOverlay.setTouchable(Touchable.childrenOnly);

        goalOverlay.setBackground(
            StyleFactory.createSolid(new Color(0.005f, 0.018f, 0.012f, 0.82f))
        );

        stage.addActor(
            goalOverlay
        );
    }

    private void triggerGoalFreeze(
        MatchEvent event
    ) {

        goalFrozen =
            true;
        showAutomaticPauseStatus();
        hideDangerFocus();

        // A transmissão só confirma o gol depois de a animação terminar.
        // Assim placar e narração nunca antecipam o desfecho visual.
        showGoalBanner(
            event,
            () -> {
                confirmGoalAfterAnimation(event);

                if (tacticalField != null) {
                    tacticalField.resumeFromGoal();
                }

                goalFrozen = false;
                currentInterval = baseInterval;
                applyAutomaticPace(false);

                if (currentMinute >= 90) {
                    finishMatch();
                } else {
                    scheduleNextMinute(baseInterval / timeScale);
                }
            }
        );

        if (
            tacticalField != null
        ) {

            tacticalField
                .triggerGoalCelebration();
        }

    }

    private void confirmGoalAfterAnimation(
        MatchEvent event
    ) {
        refreshMatchStats();
        updateTacticalCounters();
        updateEvents(event);

        scoreLabel.clearActions();
        scoreLabel.setColor(StyleFactory.PLAYOFF_GOLD);
        scoreLabel.addAction(
            Actions.sequence(
                Actions.scaleTo(1.28f, 1.28f, 0.18f, Interpolation.bounceOut),
                Actions.scaleTo(1f, 1f, 0.18f),
                Actions.color(Color.WHITE, 0.45f)
            )
        );
    }

    private void showGoalBanner(
        MatchEvent event,
        final Runnable onFinished
    ) {
        Player scorer = event.getGoalScorer();
        if (scorer == null && !match.getGoalScorers().isEmpty()) {
            scorer = match.getGoalScorers().get(match.getGoalScorers().size() - 1);
        }
        Club scoringClub = event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        String scorerName = scorer != null ? scorer.getName() : scoringClub.getName();
        int seasonGoals = event.getScorerSeasonGoals() > 0
            ? event.getScorerSeasonGoals()
            : scorer != null ? scorer.getSeasonGoals() : 0;

        goalOverlay.clearActions();
        goalOverlay.clear();

        goalOverlay.setVisible(
            true
        );

        goalOverlay
            .getColor()
            .a =
            0f;

        goalOverlay.setScale(
            0.82f
        );

        goalOverlay.setOrigin(
            Align.center
        );

        Table banner = new Table();
        banner.setBackground(
            StyleFactory.createRoundedPanel(
                Color.valueOf("07150F"),
                StyleFactory.PLAYOFF_GOLD
            )
        );

        banner.pad(
            18f,
            58f,
            20f,
            58f
        );

        Image topLine = new Image(StyleFactory.createSolid(StyleFactory.PLAYOFF_GOLD));
        banner.add(topLine).width(650f).height(2f).padBottom(12f).row();

        Label goal =
            new Label(
                "GOOOOOL",
                game.skin,
                "font-title"
            );

        goal.setFontScale(
            1.36f
        );

        goal.setColor(
            StyleFactory.PLAYOFF_GOLD
        );

        banner
            .add(goal)
            .center()
            .padBottom(5f)
            .row();

        Label scorerLabel = new Label(scorerName.toUpperCase(Locale.ROOT), game.skin, "font-title");
        scorerLabel.setFontScale(1.02f);
        scorerLabel.setColor(Color.WHITE);
        scorerLabel.setAlignment(Align.center);
        banner.add(scorerLabel).width(700f).center().row();

        Label goalMinute = new Label(event.minute + "'", game.skin, "font-bold");
        goalMinute.setFontScale(0.70f);
        goalMinute.setColor(StyleFactory.SOFT_YELLOW);
        banner.add(goalMinute).center().padTop(2f).padBottom(10f).row();

        String scoreText = match.getHomeTeam().getName().toUpperCase(Locale.ROOT)
            + "  " + match.getHomeGoals() + "  -  " + match.getAwayGoals() + "  "
            + match.getAwayTeam().getName().toUpperCase(Locale.ROOT);
        Label score = new Label(scoreText, game.skin, "font-bold");
        score.setFontScale(0.66f);
        score.setColor(StyleFactory.PLAYOFF_GOLD);
        score.setAlignment(Align.center);
        score.setWrap(true);
        banner.add(score).width(740f).center().padBottom(8f).row();

        Player assister = event.getGoalAssister();
        String assistText = assister != null
            ? "Assistência: " + assister.getName()
            : "Gol sem assistência";
        Label assist = new Label(assistText, game.skin);
        assist.setFontScale(0.52f);
        assist.setColor(StyleFactory.TEXT_SECONDARY);
        assist.setAlignment(Align.center);
        banner.add(assist).center().padBottom(11f).row();

        Image middleLine = new Image(StyleFactory.createSolid(Color.valueOf("7C6421")));
        banner.add(middleLine).width(520f).height(1f).padBottom(10f).row();

        Table scorerStat = new Table();
        scorerStat.getColor().a = 0f;
        Label scorerStatName = new Label(scorerName, game.skin, "font-bold");
        scorerStatName.setFontScale(0.56f);
        scorerStatName.setColor(Color.WHITE);
        Label scorerStatValue = new Label(
            seasonGoals + (seasonGoals == 1 ? " gol na temporada" : " gols na temporada"),
            game.skin
        );
        scorerStatValue.setFontScale(0.53f);
        scorerStatValue.setColor(ScreenUI.SUCCESS);
        scorerStat.add(scorerStatName).center().row();
        scorerStat.add(scorerStatValue).center().padTop(2f).row();

        if (event.hasCareerGoalMilestone()) {
            Label milestone = new Label(
                "⚽  " + event.getScorerCareerGoals() + "º GOL NA WFL",
                game.skin,
                "font-bold"
            );
            milestone.setFontScale(0.62f);
            milestone.setColor(StyleFactory.PLAYOFF_GOLD);
            scorerStat.add(milestone).center().padTop(8f).row();
            milestone.addAction(
                Actions.forever(
                    Actions.sequence(
                        Actions.alpha(0.58f, 0.40f),
                        Actions.alpha(1f, 0.40f)
                    )
                )
            );
        }

        banner.add(scorerStat).center().padBottom(11f).row();

        Image bottomLine = new Image(StyleFactory.createSolid(StyleFactory.PLAYOFF_GOLD));
        banner.add(bottomLine).width(650f).height(2f).row();

        scorerStat.addAction(
            Actions.sequence(
                Actions.delay(0.85f),
                Actions.fadeIn(0.24f, Interpolation.fade)
            )
        );

        goalOverlay
            .add(banner)
            .center()
            .row();

        Table goalControls = new Table();

        ImageTextButton goalTacticsButton = IconTextButton.create(
            "TÁTICAS",
            game.skin,
            "Icons8/icons8-estrutura-em-árvore-50.png"
        );
        goalTacticsButton.getLabel().setFontScale(0.56f);
        goalTacticsButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (!matchFinished) openTacticsDialog();
            }
        });

        goalPauseButton = ScreenUI.createInteractiveButton(
            paused ? "CONTINUAR" : "PAUSAR",
            game.skin
        );
        goalPauseButton.getLabel().setFontScale(0.56f);
        goalPauseButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                toggleManualPause();
            }
        });

        goalControls.add(goalTacticsButton).width(155f).height(42f).padRight(8f);
        goalControls.add(goalPauseButton).width(135f).height(42f);
        goalOverlay.add(goalControls).center().padTop(13f);

        goalOverlay.addAction(
            Actions.sequence(

                Actions.parallel(
                    Actions.fadeIn(
                        0.25f
                    ),
                    Actions.scaleTo(
                        1f,
                        1f,
                        0.25f,
                        Interpolation.swingOut
                    )
                ),

                Actions.delay(
                    2.15f
                ),

                Actions.parallel(
                    Actions.fadeOut(
                        0.30f
                    ),
                    Actions.scaleTo(
                        0.90f,
                        0.90f,
                        0.30f
                    )
                ),

                Actions.run(
                    () -> {
                        goalOverlay.setVisible(false);
                        goalPauseButton = null;
                        if (onFinished != null) onFinished.run();
                    }
                )
            )
        );
    }

    // =========================================================
    // SIMULATE
    // =========================================================

    private void simulateRemainingMatch() {

        if (
            matchFinished
        ) {

            return;
        }

        if (
            matchTimerTask != null
        ) {

            matchTimerTask.cancel();
        }

        paused =
            false;

        setVisualPlaybackPaused(false);

        if (
            currentMinute <
                45 &&
                !halftimeHandled
        ) {

            while (
                currentMinute <
                    45
            ) {

                currentMinute++;
                consultAiManagers();

                java.util.Map<Integer, Player> homeBeforeMinute = snapshotLineup(match.getHomeTeam());
                java.util.Map<Integer, Player> awayBeforeMinute = snapshotLineup(match.getAwayTeam());

                MatchEvent event =
                    game.matchEngine
                        .simulateMinute(
                            match,
                            currentMinute
                        );

                if (
                    event != null
                ) {

                    updateEvents(
                        event
                    );

                    handleAutomaticInjurySubstitution(event, homeBeforeMinute, awayBeforeMinute);

                    queueCriticalEventForSquad(
                        event
                    );
                }
            }

            minuteLabel.setText(
                "45'"
            );

            refreshMatchStats();

            simulateAfterHalftime =
                true;

            showHalftimeSequence();

            return;
        }

        while (
            currentMinute <
                90
        ) {

            currentMinute++;
            consultAiManagers();

            java.util.Map<Integer, Player> homeBeforeMinute = snapshotLineup(match.getHomeTeam());
            java.util.Map<Integer, Player> awayBeforeMinute = snapshotLineup(match.getAwayTeam());

            MatchEvent event =
                game.matchEngine
                    .simulateMinute(
                        match,
                        currentMinute
                    );

            if (
                event != null
            ) {

                updateEvents(
                    event
                );

                handleAutomaticInjurySubstitution(event, homeBeforeMinute, awayBeforeMinute);

                queueCriticalEventForSquad(
                    event
                );
            }
        }

        minuteLabel.setText(
            "90'"
        );

        refreshMatchStats();

        finishMatch();
    }

    private java.util.Map<Integer, Player> snapshotLineup(Club club) {
        return club == null ? new java.util.HashMap<>()
            : new java.util.HashMap<>(club.getTacticsMap());
    }

    /** A IA reage ao que já foi mostrado, antes de o próximo minuto ser jogado. */
    private void consultAiManagers() {
        for (AiMatchManager manager : aiManagers) {
            for (MatchEvent decision : manager.beforeMinute(currentMinute)) updateEvents(decision);
        }
    }

    public boolean isMatchInProgress() { return !matchFinished; }

    /** Troca automática do clube do usuário quando ele pula a partida. */
    private void handleAutomaticInjurySubstitution(
        MatchEvent event,
        java.util.Map<Integer, Player> homeBeforeMinute,
        java.util.Map<Integer, Player> awayBeforeMinute
    ) {
        if (event == null || !"LESIONADO".equals(event.type)) return;
        Club affected = event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        if (affected != playerClub || substitutionsUsed >= 5) return;

        java.util.Map<Integer, Player> before = event.isHomeTeam ? homeBeforeMinute : awayBeforeMinute;
        AutomaticInjurySubstitutionService.Result result =
            AutomaticInjurySubstitutionService.replace(
                match, affected, before, matchBenchPlayers, substitutedPlayers, currentMinute
            );
        if (result == null) return;

        substitutionsUsed++;
        if (!substitutedPlayers.contains(result.injured)) substitutedPlayers.add(result.injured);
        matchBenchPlayers.remove(result.replacement);

        MatchEvent substitution = new MatchEvent(
            currentMinute,
            "Substituição automática por lesão: sai " + result.injured.getName()
                + ", entra " + result.replacement.getName() + " (" + affected.getName() + ").",
            "SUBSTITUICAO",
            event.isHomeTeam
        );
        updateEvents(substitution);
    }

    // =========================================================
    // FINISH
    // =========================================================

    private void finishMatch() {

        if (
            matchFinished
        ) {

            return;
        }

        if (penaltyShootoutAnimationRunning) return;

        if (match.isPlayoffs()
            && match.getHomeGoals() == match.getAwayGoals()
            && !match.hasPenaltyShootout()) {
            startPenaltyShootoutPresentation();
            return;
        }

        matchFinished =
            true;

        paused =
            true;

        setVisualPlaybackPaused(true);

        if (
            matchTimerTask != null
        ) {

            matchTimerTask.cancel();
        }

        minuteLabel.setText(
            "90'"
        );

        matchStateLabel.setText(
            "ENCERRADO"
        );

        matchStateLabel.setColor(
            StyleFactory.GOLD
        );

        refreshMatchStats();

        game.matchEngine
            .finalizeMatch(
                match
            );

        game.league
            .advanceMatch();

        boolean saved = autosaveCompletedUserMatch();

        if (shouldCelebrateUserChampionship()) {
            showChampionCelebration(saved);
        } else {
            showPostMatchReport(saved);
        }
    }

    private boolean shouldCelebrateUserChampionship() {
        return match.isFinalMatch() && match.getWinningClub() == playerClub;
    }

    private void showChampionCelebration(boolean autosaveCompleted) {
        if (championCelebrationVisible) return;
        championCelebrationVisible = true;
        championAutosaveCompleted = autosaveCompleted;

        championCelebrationOverlay = new Stack();
        championCelebrationOverlay.setName("champion-celebration-overlay");
        championCelebrationOverlay.setFillParent(true);
        championCelebrationOverlay.setTouchable(Touchable.enabled);

        Image curtain = new Image(StyleFactory.createSolid(new Color(.005f, .035f, .022f, .96f)));
        curtain.setFillParent(true);
        championCelebrationOverlay.add(curtain);

        long seed = 47L * game.league.getCurrentSeason() + playerClub.getName().hashCode();
        championCelebrationActor = new ChampionCelebrationActor(seed);
        championCelebrationOverlay.add(championCelebrationActor);

        Table card = new Table();
        card.setTransform(true);
        card.background(StyleFactory.createRoundedPanel(Color.valueOf("071811F2"), StyleFactory.GOLD));
        card.pad(30f, 58f, 32f, 58f);

        Label eyebrow = new Label(
            "FINAL ENCERRADA  •  TEMPORADA " + game.league.getCurrentSeason(),
            game.skin,
            "font-bold"
        );
        eyebrow.setColor(StyleFactory.CREME_AGED);
        eyebrow.setFontScale(.55f);
        eyebrow.setAlignment(Align.center);

        Label title = new Label("CAMPEÃO DA WFL", game.skin, "font-title");
        title.setColor(StyleFactory.GOLD);
        title.setFontScale(1.34f);
        title.setAlignment(Align.center);

        Group trophy = createChampionTrophy();

        Texture championLogo = playerClub == match.getHomeTeam() ? homeLogoTexture : awayLogoTexture;
        Image logo = championLogo == null ? null : new Image(new TextureRegionDrawable(championLogo));
        if (logo != null) logo.setScaling(Scaling.fit);

        Label clubName = new Label(playerClub.getName().toUpperCase(Locale.ROOT), game.skin, "font-title");
        clubName.setColor(Color.WHITE);
        clubName.setFontScale(.86f);
        clubName.setAlignment(Align.center);

        Club opponent = playerClub == match.getHomeTeam() ? match.getAwayTeam() : match.getHomeTeam();
        String result = match.getHomeTeam().getName() + "  " + match.getHomeGoals()
            + "  —  " + match.getAwayGoals() + "  " + match.getAwayTeam().getName();
        if (match.hasPenaltyShootout()) {
            result += "\nPÊNALTIS  " + match.getHomePenaltyGoals() + "  —  " + match.getAwayPenaltyGoals();
        }
        Label score = new Label(result, game.skin, "font-bold");
        score.setColor(StyleFactory.CREME_AGED);
        score.setFontScale(.64f);
        score.setAlignment(Align.center);

        Label message = new Label(
            "Uma campanha para a história. " + opponent.getName() + " ficou pelo caminho na grande final.",
            game.skin
        );
        message.setColor(StyleFactory.TEXT_MUTED);
        message.setFontScale(.53f);
        message.setAlignment(Align.center);
        message.setWrap(true);

        final TextButton continueButton = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR PARA O RELATÓRIO");
        continueButton.setName("champion-celebration-continue");
        continueButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                finishChampionCelebration();
            }
        });

        card.add(eyebrow).growX().height(42f).row();
        card.add(title).growX().height(104f).padTop(4f).row();
        card.add(trophy).size(112f, 88f).padBottom(10f).row();
        if (logo != null) card.add(logo).size(142f).padBottom(12f).row();
        card.add(clubName).growX().height(66f).row();
        card.add(score).growX().height(match.hasPenaltyShootout() ? 78f : 52f).padTop(8f).row();
        card.add(message).width(680f).height(56f).padTop(10f).row();
        card.add(continueButton).width(410f).height(62f).padTop(22f);

        Container<Table> holder = new Container<>(card);
        holder.center();
        holder.maxWidth(900f);
        holder.maxHeight(830f);
        holder.pad(38f);
        championCelebrationOverlay.add(holder);
        stage.addActor(championCelebrationOverlay);

        card.getColor().a = 0f;
        card.setScale(.84f);
        card.addAction(Actions.parallel(
            Actions.fadeIn(.55f, Interpolation.fade),
            Actions.scaleTo(1f, 1f, .72f, Interpolation.swingOut)
        ));
        title.getColor().a = 0f;
        title.addAction(Actions.sequence(Actions.delay(.25f), Actions.fadeIn(.65f, Interpolation.fade)));
        trophy.setOrigin(Align.center);
        trophy.setScale(.25f);
        trophy.getColor().a = 0f;
        trophy.addAction(Actions.sequence(
            Actions.delay(.38f),
            Actions.parallel(Actions.fadeIn(.35f), Actions.scaleTo(1f, 1f, .62f, Interpolation.swingOut)),
            Actions.forever(Actions.sequence(
                Actions.scaleTo(1.06f, 1.06f, .75f, Interpolation.sine),
                Actions.scaleTo(1f, 1f, .75f, Interpolation.sine)
            ))
        ));
        if (logo != null) {
            logo.getColor().a = 0f;
            logo.setOrigin(Align.center);
            logo.setScale(.35f);
            logo.addAction(Actions.sequence(
                Actions.delay(.55f),
                Actions.parallel(Actions.fadeIn(.45f), Actions.scaleTo(1f, 1f, .70f, Interpolation.swingOut))
            ));
        }
        continueButton.getColor().a = 0f;
        continueButton.addAction(Actions.sequence(Actions.delay(1.15f), Actions.fadeIn(.45f)));
    }

    private Group createChampionTrophy() {
        Group trophy = new Group();
        trophy.setTransform(true);
        trophy.setSize(112f, 88f);
        com.badlogic.gdx.scenes.scene2d.utils.Drawable gold =
            StyleFactory.createSolid(StyleFactory.PLAYOFF_GOLD);
        com.badlogic.gdx.scenes.scene2d.utils.Drawable shade =
            StyleFactory.createSolid(StyleFactory.DARK_GOLD);

        addTrophyPiece(trophy, gold, 15f, 70f, 82f, 8f, 0f);
        addTrophyPiece(trophy, gold, 22f, 55f, 68f, 16f, 0f);
        addTrophyPiece(trophy, gold, 30f, 41f, 52f, 15f, 0f);
        addTrophyPiece(trophy, shade, 49f, 22f, 14f, 20f, 0f);
        addTrophyPiece(trophy, gold, 35f, 13f, 42f, 9f, 0f);
        addTrophyPiece(trophy, gold, 27f, 6f, 58f, 8f, 0f);
        addTrophyPiece(trophy, gold, 6f, 54f, 28f, 7f, -35f);
        addTrophyPiece(trophy, gold, 78f, 54f, 28f, 7f, 35f);
        return trophy;
    }

    private void addTrophyPiece(
        Group trophy,
        com.badlogic.gdx.scenes.scene2d.utils.Drawable drawable,
        float x,
        float y,
        float width,
        float height,
        float rotation
    ) {
        Image piece = new Image(drawable);
        piece.setBounds(x, y, width, height);
        piece.setOrigin(Align.center);
        piece.setRotation(rotation);
        trophy.addActor(piece);
    }

    private void finishChampionCelebration() {
        if (!championCelebrationVisible) return;
        championCelebrationVisible = false;
        final Stack overlay = championCelebrationOverlay;
        if (overlay == null) {
            showPostMatchReport(championAutosaveCompleted);
            return;
        }
        overlay.setTouchable(Touchable.disabled);
        overlay.addAction(Actions.sequence(
            Actions.fadeOut(.30f, Interpolation.fade),
            Actions.run(new Runnable() {
                @Override public void run() {
                    overlay.remove();
                    championCelebrationOverlay = null;
                    if (championCelebrationActor != null) {
                        championCelebrationActor.dispose();
                        championCelebrationActor = null;
                    }
                    showPostMatchReport(championAutosaveCompleted);
                }
            })
        ));
    }

    private void showPostMatchReport(boolean autosaveCompleted) {
        showMatchReportDialog();
        if (!autosaveCompleted) {
            Dialog warning = new Dialog("SALVAMENTO AUTOMÁTICO NÃO CONCLUÍDO", game.skin);
            warning.text("O resultado está preservado nesta sessão, mas não foi salvo no disco.\n"
                + "Volte ao elenco e use Salvar jogo antes de fechar o jogo.");
            warning.button("ENTENDI");
            warning.show(stage);
        }
    }

    private void startPenaltyShootoutPresentation() {
        game.matchEngine.resolvePenaltyShootout(match);
        if (!match.hasPenaltyShootout()) {
            finishMatch();
            return;
        }

        penaltyShootoutAnimationRunning = true;
        penaltyKickVisuals.clear();
        penaltyKickVisualIndex = 0;
        displayedHomePenaltyGoals = 0;
        displayedAwayPenaltyGoals = 0;
        paused = false;
        goalFrozen = false;
        hideDangerFocus();

        if (matchTimerTask != null) matchTimerTask.cancel();
        setVisualPlaybackPaused(false);
        tacticalField.setAnimationSpeed(1f);
        minuteLabel.setText("PÊNALTIS");
        updatePauseButtonLabels();

        int attemptsPerTeam = match.getPenaltyShootoutRounds();
        boolean[][] results = distributePenaltyResults(
            attemptsPerTeam,
            match.getHomePenaltyGoals(),
            match.getAwayPenaltyGoals(),
            31L * match.getHomeTeam().getName().hashCode() + match.getAwayTeam().getName().hashCode()
        );

        for (int round = 0; round < attemptsPerTeam; round++) {
            penaltyKickVisuals.add(new PenaltyKickVisual(
                true,
                results[0][round],
                penaltyKicker(match.getHomeTeam(), round)
            ));
            penaltyKickVisuals.add(new PenaltyKickVisual(
                false,
                results[1][round],
                penaltyKicker(match.getAwayTeam(), round)
            ));
        }

        updatePenaltyShootoutState(null);
        playNextPenaltyKick();
    }

    private boolean[][] distributePenaltyResults(
        int attempts,
        int homeGoals,
        int awayGoals,
        long seed
    ) {
        boolean[][] result = new boolean[2][attempts];
        Random random = new Random(seed);

        if (attempts > 5) {
            boolean homeWins = homeGoals > awayGoals;
            int tiedGoalsBeforeDecider = Math.min(homeGoals, awayGoals);
            List<Boolean> shared = new ArrayList<>();
            for (int index = 0; index < attempts - 1; index++) {
                shared.add(index < tiedGoalsBeforeDecider);
            }
            Collections.shuffle(shared, random);
            for (int index = 0; index < attempts - 1; index++) {
                result[0][index] = shared.get(index);
                result[1][index] = shared.get(index);
            }
            result[0][attempts - 1] = homeWins;
            result[1][attempts - 1] = !homeWins;
            return result;
        }

        fillPenaltyResults(result[0], homeGoals, random);
        fillPenaltyResults(result[1], awayGoals, random);
        return result;
    }

    private void fillPenaltyResults(boolean[] target, int goals, Random random) {
        List<Boolean> values = new ArrayList<>();
        int safeGoals = MathUtils.clamp(goals, 0, target.length);
        for (int index = 0; index < target.length; index++) values.add(index < safeGoals);
        Collections.shuffle(values, random);
        for (int index = 0; index < target.length; index++) target[index] = values.get(index);
    }

    private Player penaltyKicker(Club club, int round) {
        List<Player> candidates = new ArrayList<>(club.getStartingXI());
        candidates.removeAll(Collections.singleton(null));
        if (candidates.isEmpty()) candidates.addAll(club.getSquad());
        candidates.sort(new Comparator<Player>() {
            @Override public int compare(Player left, Player right) {
                return Integer.compare(
                    right.getTechnicalAttributes().getAtaque(),
                    left.getTechnicalAttributes().getAtaque()
                );
            }
        });
        return candidates.isEmpty() ? null : candidates.get(round % candidates.size());
    }

    private Player goalkeeper(Club club) {
        for (Player player : club.getStartingXI()) {
            if (player != null && player.getPrimaryPosition().isGoalkeeper()) return player;
        }
        for (Player player : club.getSquad()) {
            if (player != null && player.getPrimaryPosition().isGoalkeeper()) return player;
        }
        return null;
    }

    private void playNextPenaltyKick() {
        if (!penaltyShootoutAnimationRunning) return;
        if (penaltyKickVisualIndex >= penaltyKickVisuals.size()) {
            penaltyShootoutAnimationRunning = false;
            finishMatch();
            return;
        }

        final PenaltyKickVisual kick = penaltyKickVisuals.get(penaltyKickVisualIndex++);
        final Club attackingClub = kick.home ? match.getHomeTeam() : match.getAwayTeam();
        matchStateLabel.setText("COBRANÇA • " + attackingClub.getName().toUpperCase(Locale.ROOT));
        matchStateLabel.setColor(StyleFactory.GOLD);

        tacticalField.animatePenaltyKick(kick.home, kick.scored, new Runnable() {
            @Override public void run() {
                if (kick.scored) {
                    if (kick.home) displayedHomePenaltyGoals++;
                    else displayedAwayPenaltyGoals++;
                }

                Club defendingClub = kick.home ? match.getAwayTeam() : match.getHomeTeam();
                Player keeper = goalkeeper(defendingClub);
                String kickerName = kick.kicker == null ? "O cobrador" : kick.kicker.getName();
                String description = kick.scored
                    ? kickerName + " converte para " + attackingClub.getName() + "."
                    : (keeper == null ? "O goleiro" : keeper.getName())
                        + " acerta o canto e defende a cobrança de " + kickerName + "!";
                updateEvents(new MatchEvent(90, description, "PENALTI", kick.home));
                updatePenaltyShootoutState(null);
                Gdx.app.postRunnable(new Runnable() {
                    @Override public void run() { playNextPenaltyKick(); }
                });
            }
        });
    }

    private void updatePenaltyShootoutState(String override) {
        if (matchStateLabel == null) return;
        matchStateLabel.setText(override != null
            ? override
            : "PÊNALTIS  " + displayedHomePenaltyGoals + " - " + displayedAwayPenaltyGoals);
        matchStateLabel.setColor(override != null ? ScreenUI.WARNING : StyleFactory.GOLD);
    }

    private static final class PenaltyKickVisual {
        final boolean home;
        final boolean scored;
        final Player kicker;

        PenaltyKickVisual(boolean home, boolean scored, Player kicker) {
            this.home = home;
            this.scored = scored;
            this.kicker = kicker;
        }
    }

    /** O resultado, estatísticas e o calendário já foram consolidados neste ponto. */
    private boolean autosaveCompletedUserMatch() {
        try {
            SaveGameService.autosave(game);
            return true;
        } catch (Exception failure) {
            // Uma falha de disco nunca deve impedir o usuário de ver o resultado da partida.
            Gdx.app.error("WFL-AUTOSAVE", "Não foi possível salvar automaticamente após a partida.", failure);
            return false;
        }
    }

    private void showMatchReportDialog() {
        MatchResultDialog resultDialog = new MatchResultDialog(
            game,
            match
        ) {
            @Override
            protected void result(
                Object object
            ) {
                returnToSquadScreen();
            }
        };

        resultDialog.show(stage);
    }

    private void returnToSquadScreen() {
        game.setScreen(
            new ClubManagementScreen(
                game,
                playerClub
            )
        );
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private void updateSpeedButtons(
        TextButton active
    ) {

        speed1xButton.setColor(
            Color.WHITE
        );

        speed2xButton.setColor(
            Color.WHITE
        );

        speedAutoButton.setColor(
            Color.WHITE
        );

        active.setColor(
            StyleFactory.GOLD
        );
    }

    /**
     * No modo AUTO, trechos de circulação avançam em 2.5x e a jogada volta
     * para 1x ao alcançar o último terço. Gols e ocorrências críticas usam a
     * pausa já existente e apenas atualizam o estado visível do seletor.
     */
    private void applyAutomaticPace(boolean dangerousMoment) {
        if (!automaticSpeed) return;

        timeScale = dangerousMoment
            ? AUTO_DANGER_SPEED
            : AUTO_CRUISE_SPEED;

        if (speedAutoButton != null) {
            speedAutoButton.setText(
                dangerousMoment
                    ? "AUTO 1x"
                    : "AUTO 2.5x"
            );
        }

        syncTacticalFieldSpeed();
    }

    private void showAutomaticPauseStatus() {
        if (automaticSpeed && speedAutoButton != null) {
            speedAutoButton.setText("AUTO PAUSA");
        }
    }

    private void syncTacticalFieldSpeed() {
        if (tacticalField == null) return;

        float editorialMultiplier = dangerFocusVisible ? 0.92f : 1f;
        tacticalField.setAnimationSpeed(editorialMultiplier * timeScale);
    }

    private String getFormationName(
        Club club
    ) {

        return club.getFormation() != null
            ? club
            .getFormation()
            .getName()
            : "N/D";
    }

    private Texture loadLogo(
        Club club
    ) {

        if (
            club == null ||
                club.getLogoPath() ==
                    null
        ) {

            return null;
        }

        try {

            if (
                Gdx.files
                    .internal(
                        club.getLogoPath()
                    )
                    .exists()
            ) {

                Texture texture =
                    ClubLogoAssets.load(club.getLogoPath());

                texture.setFilter(
                    Texture.TextureFilter.Linear,
                    Texture.TextureFilter.Linear
                );

                return texture;
            }

        } catch (
            Exception ignored
        ) {
        }

        return null;
    }

    private static final class TacticalDecisionSnapshot {
        private final int minute;
        private final int playerGoals;
        private final int opponentGoals;
        private final int playerShots;
        private final int opponentShots;
        private final int playerPossession;
        private final int playerHighRegains;
        private final int playerTransitions;

        private TacticalDecisionSnapshot(
            int minute,
            int playerGoals,
            int opponentGoals,
            int playerShots,
            int opponentShots,
            int playerPossession,
            int playerHighRegains,
            int playerTransitions
        ) {
            this.minute = minute;
            this.playerGoals = playerGoals;
            this.opponentGoals = opponentGoals;
            this.playerShots = playerShots;
            this.opponentShots = opponentShots;
            this.playerPossession = playerPossession;
            this.playerHighRegains = playerHighRegains;
            this.playerTransitions = playerTransitions;
        }

        private static TacticalDecisionSnapshot capture(
            Match match,
            Club playerClub,
            int minute,
            int highRegains,
            int transitions
        ) {
            boolean home = match.getHomeTeam() == playerClub;
            return new TacticalDecisionSnapshot(
                minute,
                home ? match.getHomeGoals() : match.getAwayGoals(),
                home ? match.getAwayGoals() : match.getHomeGoals(),
                home ? match.getHomeShots() : match.getAwayShots(),
                home ? match.getAwayShots() : match.getHomeShots(),
                home ? match.getHomePossession() : match.getAwayPossession(),
                highRegains,
                transitions
            );
        }
    }

    // =========================================================
    // SCREEN
    // =========================================================

    @Override
    public void render(
        float delta
    ) {

        Gdx.gl.glClearColor(
            0f,
            0f,
            0f,
            1f
        );

        Gdx.gl.glClear(
            GL20.GL_COLOR_BUFFER_BIT
        );

        stage.act(
            delta
        );

        stage.draw();
    }

    @Override
    public void resize(
        int width,
        int height
    ) {

        stage
            .getViewport()
            .update(
                width,
                height,
                true
            );

        if (dangerFocusVisible) {
            layoutDangerFocusOverlay();
        }
    }

    @Override
    public void pause() {

        paused =
            true;

        setVisualPlaybackPaused(true);
    }

    @Override
    public void resume() {

        paused =
            false;

        setVisualPlaybackPaused(false);
    }

    @Override
    public void hide() {

        if (
            matchTimerTask != null
        ) {

            matchTimerTask.cancel();
        }
    }

    @Override
    public void dispose() {

        if (
            matchTimerTask != null
        ) {

            matchTimerTask.cancel();
        }

        if (championCelebrationActor != null) {
            championCelebrationActor.dispose();
            championCelebrationActor = null;
        }

        stage.dispose();

        if (
            homeLogoTexture != null
        ) {

            homeLogoTexture.dispose();
        }

        if (
            awayLogoTexture != null
        ) {

            awayLogoTexture.dispose();
        }

        if (
            tacticalField != null
        ) {

            tacticalField.dispose();
        }
    }
}
