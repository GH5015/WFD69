package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Timer;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.engine.AiMatchManager;
import io.github.some_example_name.engine.PenaltyShootoutScript;
import io.github.some_example_name.model.AutomaticInjurySubstitutionService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.model.SetPiece;
import io.github.some_example_name.model.TeamTalk;
import io.github.some_example_name.model.TouchlineShout;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.MatchSoundscape;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.SaveGameService;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Transmissão da partida. Esta classe conduz o relógio, as pausas e a passagem
 * de um momento a outro; cada parte visível fica em sua própria classe
 * ({@code Match*} neste pacote) e só recebe o que precisa mostrar.
 */
public class MatchScreen implements Screen {
    private static final int MAX_SUBSTITUTIONS = 5;
    /** No modo AUTO, a circulação corre e a jogada volta ao normal no último terço. */
    private static final float AUTO_CRUISE_SPEED = 2.5f;
    private static final float AUTO_DANGER_SPEED = 1.0f;
    private static final float BASE_INTERVAL = 0.5f;
    /** Tempo para a saída de bola ou o tiro de meta aparecerem antes do próximo minuto. */
    private static final float RESTART_INTERVAL = 1.9f;

    private final Main game;
    private final Match match;
    private final Club playerClub;
    private final Stage stage;
    private final Texture homeLogoTexture;
    private final Texture awayLogoTexture;
    private final MatchSoundscape sound;
    private final ClubColors[] colors;

    // Bancos
    private int substitutionsUsed;
    private final List<Player> substitutedPlayers = new ArrayList<>();
    private final List<Player> matchBenchPlayers = new ArrayList<>();
    /** Bancos da IA; o clube do usuário não tem um aqui. */
    private final List<AiMatchManager> aiManagers = new ArrayList<>();

    // Relógio e momentos da partida
    private Timer.Task matchTimerTask;
    private int currentMinute;
    private float currentInterval = BASE_INTERVAL;
    private float timeScale = AUTO_CRUISE_SPEED;
    private boolean automaticSpeed = true;
    private boolean paused;
    private boolean pausedBeforeBackground;
    private boolean goalFrozen;
    private boolean matchFinished;
    private boolean halftimeHandled;
    private boolean awaitingHalftimeLineup;
    private boolean awaitingInjurySubstitution;
    private boolean awaitingRedCardTactics;

    // Disputa de pênaltis
    /** Lance que o motor já resolveu e o campo ainda está mostrando. */
    private MatchEvent pendingEvent;
    private boolean penaltyShootoutAnimationRunning;
    private List<PenaltyShootoutScript.Kick> penaltyKicks = new ArrayList<>();
    private int nextPenaltyKick;
    private int shownPenaltyKicks;
    private int displayedHomePenaltyGoals;
    private int displayedAwayPenaltyGoals;

    // Partes da tela
    private MatchScoreboard scoreboard;
    private MatchStatsPanel stats;
    private MatchMomentumPanel momentum;
    private MatchNarrationPanel narration;
    private MatchControlBar controls;
    private MatchTacticalAssistant assistant;
    private MatchDangerFocus dangerFocus;
    private MatchCinema cinema;
    private MatchGoalOverlay goalOverlay;
    private ChampionCelebrationOverlay championCelebration;
    private MiniTacticalField tacticalField;
    private Club dangerFocusAttackingClub;

    public MatchScreen(Main game, Match match, Club playerClub) {
        this.game = game;
        this.match = match;
        this.playerClub = playerClub;
        this.stage = new Stage(new ResponsiveViewport());
        this.homeLogoTexture = loadLogo(match.getHomeTeam());
        this.awayLogoTexture = loadLogo(match.getAwayTeam());
        this.colors = ClubColors.forMatch(match.getHomeTeam(), match.getAwayTeam());
        this.sound = new MatchSoundscape(game.getAudio(), match);
    }

    public boolean isMatchInProgress() { return !matchFinished; }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        game.matchEngine.prepareMatchLineups(match);
        matchBenchPlayers.clear();
        if (playerClub != null) matchBenchPlayers.addAll(playerClub.getBenchPlayers());
        aiManagers.clear();
        if (!match.getHomeTeam().isUserControlled()) aiManagers.add(new AiMatchManager(match, true));
        if (!match.getAwayTeam().isUserControlled()) aiManagers.add(new AiMatchManager(match, false));

        game.getAudio().preloadMatch();
        buildUI();
        startTimer();
        sound.kickoff();
    }

    // =========================================================
    // MONTAGEM
    // =========================================================

    private void buildUI() {
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));
        Image darkOverlay = new Image(StyleFactory.createSolid(new Color(0f, 0.02f, 0.015f, 0.38f)));
        darkOverlay.setFillParent(true);
        root.add(darkOverlay);

        scoreboard = new MatchScoreboard(game, match, homeLogoTexture, awayLogoTexture, colors);
        stats = new MatchStatsPanel(game.skin, colors);
        momentum = new MatchMomentumPanel(game.skin, match, colors);
        narration = new MatchNarrationPanel(game.skin, match, colors);
        controls = new MatchControlBar(game.skin, controlActions());
        assistant = new MatchTacticalAssistant(game.skin, match, playerClub);

        Table rightColumn = new Table();
        rightColumn.top();
        rightColumn.add(stats.view()).growX().height(286f).padBottom(10f).row();
        rightColumn.add(narration.view()).grow();

        Table body = new Table();
        body.add(createFieldPanel()).grow().padRight(12f);
        body.add(rightColumn).width(440f).growY();

        Table main = new Table();
        main.setFillParent(true);
        main.pad(14f, 22f, 14f, 22f);
        main.add(scoreboard.view()).growX().height(196f).padBottom(10f).row();
        main.add(body).grow().padBottom(12f).row();
        main.add(controls.view()).growX().height(68f);
        root.add(main);
        root.add(assistant.view());

        dangerFocus = new MatchDangerFocus(game.skin, stage, tacticalField, narration.scroll(), colors);
        cinema = new MatchCinema(game.skin, stage, match, colors, tacticalField.keeperColors(), tacticalField, scoreboard, game.league.getCurrentSeason());
        cinema.setLiveBottom(14f + 68f + 8f);
        tacticalField.setAudience(cinema);
        tacticalField.setMen(cinema.men());
        goalOverlay = new MatchGoalOverlay(game.skin, match, colors, stage, this::requestTactics, this::toggleManualPause);
        controls.bindKeys(stage);
        if (playerClub == null) controls.hideShouts();
        else refreshShouts();
    }

    private Table createFieldPanel() {
        Table title = new Table();
        title.add(ScreenUI.createSectionTitle(game.skin, "CAMPO TÁTICO")).left().expandX();
        title.add(ScreenUI.createSubtitle(game.skin, MatchScoreboard.formationName(match.getHomeTeam())
            + "  •  " + MatchScoreboard.formationName(match.getAwayTeam()))).right();

        tacticalField = new MiniTacticalField(game.skin.get("font-bold", Label.LabelStyle.class).font, colors);
        tacticalField.setTeams(match.getHomeTeam(), match.getAwayTeam());
        tacticalField.setAnimationSpeed(1.1f);
        tacticalField.kickOff(true, true);

        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(title).growX().padBottom(8f).row();
        panel.add(tacticalField).grow().padBottom(8f).row();
        panel.add(momentum.view()).growX().height(136f);
        return panel;
    }

    private MatchControlBar.Actions controlActions() {
        return new MatchControlBar.Actions() {
            @Override public void openTactics() { requestTactics(); }
            @Override public void togglePause() { toggleManualPause(); }
            @Override public void simulateRemaining() { simulateRemainingMatch(); }

            @Override public void shout(TouchlineShout shout) { giveShout(shout); }

            @Override public void setFixedSpeed(float speed) {
                automaticSpeed = false;
                timeScale = speed;
                syncTacticalFieldSpeed();
            }

            @Override public void setAutomaticSpeed() {
                automaticSpeed = true;
                applyAutomaticPace(dangerFocus.isVisible());
                if (paused || goalFrozen) showAutomaticPauseStatus();
            }
        };
    }

    // =========================================================
    // PAUSA E RITMO
    // =========================================================

    /** Controles essenciais nunca ficam bloqueados por uma animação de lance. */
    private void toggleManualPause() {
        if (matchFinished) return;
        setPaused(!paused);
        controls.setPauseText(MatchControlBar.pauseLabel(paused));
        if (penaltyShootoutAnimationRunning) {
            showPenaltyScore(paused ? "PAUSADO" : null);
        } else {
            scoreboard.setState(paused ? "PAUSADO" : "EM JOGO", paused ? ScreenUI.WARNING : ScreenUI.SUCCESS);
        }
        if (paused) showAutomaticPauseStatus();
        else applyAutomaticPace(dangerFocus.isVisible());
    }

    /** Para o relógio, a animação do campo e o banner de gol juntos; o som acompanha em render(). */
    private void setPaused(boolean value) {
        paused = value;
        tacticalField.setAnimationPaused(value);
        goalOverlay.setPaused(value);
        cinema.setPaused(value);
    }

    /** Interrupção da própria partida: intervalo, ocorrência ou tela de táticas. */
    private void interrupt(String pauseText, String state, Color color) {
        setPaused(true);
        showAutomaticPauseStatus();
        controls.setPauseText(pauseText);
        scoreboard.setState(state, color);
    }

    private void resumePlay() {
        setPaused(false);
        applyAutomaticPace(false);
        controls.setPauseText(MatchControlBar.pauseLabel(false));
        scoreboard.setState("EM JOGO", ScreenUI.SUCCESS);
    }

    /**
     * No modo AUTO, trechos de circulação avançam em 2.5x e a jogada volta
     * para 1x ao alcançar o último terço. Gols e ocorrências críticas usam a
     * pausa já existente e apenas atualizam o estado visível do seletor.
     */
    private void applyAutomaticPace(boolean dangerousMoment) {
        if (!automaticSpeed) return;
        timeScale = dangerousMoment ? AUTO_DANGER_SPEED : AUTO_CRUISE_SPEED;
        controls.setAutomaticText(dangerousMoment ? "AUTO 1x" : "AUTO 2.5x");
        syncTacticalFieldSpeed();
    }

    private void showAutomaticPauseStatus() {
        if (automaticSpeed) controls.setAutomaticText("AUTO PAUSA");
    }

    private void syncTacticalFieldSpeed() {
        tacticalField.setAnimationSpeed((dangerFocus.isVisible() ? 0.92f : 1f) * timeScale);
        cinema.setSpeed(automaticSpeed ? 1f : timeScale);
    }

    private void showDanger() {
        dangerFocus.show();
        sound.setTension(true);
    }

    private void hideDanger() {
        dangerFocus.hide();
        sound.setTension(false);
    }

    // =========================================================
    // BEIRA DO CAMPO
    // =========================================================

    private boolean playerIsHome() { return playerClub == match.getHomeTeam(); }

    private void giveShout(TouchlineShout shout) {
        if (matchFinished || playerClub == null || penaltyShootoutAnimationRunning
            || !match.getFlow().shout(playerIsHome(), shout, currentMinute)) return;
        narration.addEvent(new MatchEvent(currentMinute,
            "O banco de " + playerClub.getName() + " " + shout.getNarration(), "TATICA", playerIsHome()));
        if (!goalFrozen) tacticalField.announce(shout.getLabel(), StyleFactory.PLAYOFF_GOLD);
        refreshShouts();
    }

    private void refreshShouts() {
        if (playerClub != null) controls.refreshShouts(match.getFlow(), playerIsHome(), currentMinute, !matchFinished);
    }

    // =========================================================
    // TÁTICAS
    // =========================================================

    private void requestTactics() {
        if (!matchFinished) openTacticsDialog();
    }

    private void openTacticsDialog() {
        interrupt(MatchControlBar.pauseLabel(true), "TÁTICAS", StyleFactory.GOLD);
        new TacticsDialog(game, playerClub, substitutionsUsed, substitutedPlayers, matchBenchPlayers,
            awaitingInjurySubstitution, this::closeTactics, this::substitute, this::applyTacticalChanges)
            .during(match, currentMinute).show(stage);
    }

    private void closeTactics() {
        applyTacticalChanges();
        resumePlay();
        if (awaitingHalftimeLineup) {
            awaitingHalftimeLineup = false;
            sound.kickoff();
            tacticalField.kickOff(false, true);
            tacticalField.changeEnds();
            scheduleNextMinute(RESTART_INTERVAL / timeScale);
        } else if (awaitingInjurySubstitution || awaitingRedCardTactics) {
            if (awaitingInjurySubstitution) awaitingInjurySubstitution = false;
            else awaitingRedCardTactics = false;
            scheduleNextMinute(BASE_INTERVAL / timeScale);
        }
    }

    private void substitute(Player outPlayer, Player inPlayer) {
        match.registerSubstitution(outPlayer, inPlayer, currentMinute, playerClub);
        countSubstitution(outPlayer);
        String description = outPlayer != null
            ? "Sai " + outPlayer.getName() + ", entra " + inPlayer.getName() + " (" + playerClub.getName() + ")."
            : "Substituição por lesão: entra " + inPlayer.getName() + " (" + playerClub.getName() + ").";
        narration.addEvent(new MatchEvent(currentMinute, description, "SUBSTITUICAO", playerClub == match.getHomeTeam()));
        applyTacticalChanges();
    }

    private void countSubstitution(Player outPlayer) {
        substitutionsUsed++;
        controls.setSubstitutions(substitutionsUsed);
        if (outPlayer != null && !substitutedPlayers.contains(outPlayer)) substitutedPlayers.add(outPlayer);
    }

    private void applyTacticalChanges() {
        if (playerClub == null) return;
        List<Player> starters = new ArrayList<>(playerClub.getTacticsMap().values());
        playerClub.getStartingXI().clear();
        playerClub.getStartingXI().addAll(starters);
        tacticalField.setTeams(match.getHomeTeam(), match.getAwayTeam());
        assistant.registerChange(currentMinute);
    }

    // =========================================================
    // RELÓGIO
    // =========================================================

    private void startTimer() {
        applyAutomaticPace(false);
        scheduleNextMinute(BASE_INTERVAL / timeScale);
    }

    private void scheduleNextMinute(float delay) {
        cancelTimer();
        matchTimerTask = Timer.schedule(new Timer.Task() {
            @Override public void run() { advanceClock(); }
        }, delay);
    }

    private void cancelTimer() {
        if (matchTimerTask != null) matchTimerTask.cancel();
    }

    private void advanceClock() {
        if (matchFinished) return;
        if (game.getSessionOverlay().isOpen()) {
            // Este tique já estava na fila quando a confirmação de saída abriu.
            scheduleNextMinute(currentInterval / timeScale);
            return;
        }
        if (currentMinute == 45 && !halftimeHandled) {
            showHalftime();
            return;
        }
        if (!paused && !goalFrozen && playMinute()) return;
        continueOrFinish(currentInterval / timeScale);
    }

    /** @return true se a transmissão segura o relógio e o devolve mais tarde */
    private boolean playMinute() {
        hideDanger();
        applyAutomaticPace(false);
        currentMinute++;
        scoreboard.setMinute(currentMinute + "'");
        refreshShouts();
        consultAiManagers();
        MatchEvent event = game.matchEngine.simulateMinute(match, currentMinute);

        /*
         * O motor atualiza o resultado no instante em que gera o evento. Na
         * transmissão, porém, o placar e a narração só podem avançar quando a
         * finalização tiver chegado à rede e o banner de gol estiver visível.
         */
        boolean goal = event != null && "GOL".equals(event.type);
        if (!goal) refreshLiveNumbers();
        if (event == null) return false;
        if (goal || event.getPossessionSequence() != null) {
            pendingEvent = event;
            processVisualEvent(event);
            return true;
        }

        if (event.getSetPiece() != null) {
            playSetPiece(event);
            return true;
        }

        narration.addEvent(event);
        sound.event(event);
        if (isCriticalMatchEvent(event)) {
            showIncident(event);
            return true;
        }
        processVisualEvent(event);
        return false;
    }

    private void continueOrFinish(float delay) {
        if (currentMinute >= 90) finishMatch();
        else scheduleNextMinute(delay);
    }

    /** A IA reage ao que já foi mostrado, antes de o próximo minuto ser jogado. */
    private void consultAiManagers() {
        for (AiMatchManager manager : aiManagers) {
            for (MatchEvent decision : manager.beforeMinute(currentMinute)) narration.addEvent(decision);
        }
    }

    private void refreshMatchStats() {
        scoreboard.refreshScore();
        scoreboard.refreshChances(currentMinute);
        stats.refresh(match);
        momentum.addSample(currentMinute);
        tacticalField.setMomentum(match.getFlow().getMomentum());
        tacticalField.setPossessionPercent(match.getHomePossession());
    }

    private void refreshLiveNumbers() {
        refreshMatchStats();
        assistant.observe(currentMinute);
        assistant.comment();
    }

    // =========================================================
    // LANCES
    // =========================================================

    private void processVisualEvent(MatchEvent event) {
        if (event.getPossessionSequence() != null) {
            goalFrozen = true;
            currentInterval = 1.4f;
            dangerFocusAttackingClub = attackingClub(event);
            tacticalField.setAnimationSpeed(0.92f * timeScale);
            tacticalField.onPossessionSequence(event, this::showSequenceStep, () -> finishPossessionSequence(event));
        } else if (event.getSetPiece() != null) {
            playSetPiece(event);
        } else if ("GOL".equals(event.type)) {
            // Bloqueia o relógio durante a jogada, mas deixa o campo concluir
            // os passes e a finalização antes do banner de gol.
            goalFrozen = true;
            tacticalField.setAnimationSpeed(0.78f * timeScale);
            tacticalField.onMatchEvent(event, () -> celebrateGoal(event));
        } else if ("CHUTE".equals(event.type)) {
            applyAutomaticPace(true);
            dangerFocusAttackingClub = attackingClub(event);
            showDanger();
            narrateDanger(currentMinute + "'", event.description, PossessionSequence.Phase.FINALIZACAO);
            currentInterval = 1.4f;
            tacticalField.setAnimationSpeed(0.85f * timeScale);
            tacticalField.onMatchEvent(event, null);
        } else {
            applyAutomaticPace(false);
            currentInterval = 0.22f;
            tacticalField.setAnimationSpeed(1.0f * timeScale);
            tacticalField.onMatchEvent(event, null);
        }
    }

    private Club attackingClub(MatchEvent event) {
        return event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
    }

    private void showSequenceStep(PossessionSequence.Step step) {
        if (step == null) return;
        String timestamp = String.format(Locale.ROOT, "%d:%02d", currentMinute, step.getSecond());
        boolean decisive = MatchDangerText.isDecisive(step.getPhase());
        applyAutomaticPace(decisive);
        if (decisive) {
            showDanger();
            narrateDanger(timestamp, step.getDescription(), step.getPhase());
        } else {
            hideDanger();
        }
        scoreboard.setMinute(timestamp);
        scoreboard.setState("●  " + step.getNarrativeCategory().getLabel(), StyleFactory.SOFT_YELLOW);
        narration.addSequenceStep(timestamp, step, dangerFocusAttackingClub == match.getHomeTeam());
    }

    private void narrateDanger(String timestamp, String commentary, PossessionSequence.Phase phase) {
        dangerFocus.narrate(dangerFocusAttackingClub, dangerFocusAttackingClub == match.getAwayTeam(),
            timestamp, commentary, phase);
    }

    private void finishPossessionSequence(MatchEvent event) {
        scoreboard.setMinute(currentMinute + "'");
        if ("GOL".equals(event.type)) {
            // O goleiro defendeu, mas o escanteio que nasceu dali terminou na rede.
            if (event.getSetPiece() != null) playSetPiece(event);
            else celebrateGoal(event);
            return;
        }
        pendingEvent = null;
        sound.event(event);
        refreshLiveNumbers();
        if (event.getSetPiece() != null) {
            // A defesa saiu pela linha de fundo: a cobrança vem na sequência.
            playSetPiece(event);
            return;
        }
        String outcome = event.getPossessionSequence().getOutcome();
        boolean wide = outcome != null && outcome.contains("fora");
        if (wide) tacticalField.goalKick(!event.isHomeTeam);
        returnToClock(wide ? RESTART_INTERVAL : BASE_INTERVAL);
    }

    private void returnToClock(float interval) {
        cinema.leave();
        hideDanger();
        dangerFocusAttackingClub = null;
        goalFrozen = false;
        currentInterval = BASE_INTERVAL;
        applyAutomaticPace(false);
        if (scoreboard.isFinalStretch()) scoreboard.setState("●  RETA FINAL", StyleFactory.DANGER);
        else scoreboard.setState("●  EM JOGO", ScreenUI.SUCCESS);
        continueOrFinish(interval / timeScale);
    }

    /** Escanteio, falta ou cartão: o relógio espera a cobrança terminar. */
    private void playSetPiece(MatchEvent event) {
        SetPiece piece = event.getSetPiece();
        boolean dangerous = piece.getKind().isDangerous();
        boolean afterSave = event.getPossessionSequence() != null;
        goalFrozen = true;
        if (!afterSave) pendingEvent = event;
        applyAutomaticPace(dangerous);
        scoreboard.setState("●  " + piece.getKind().getLabel(), StyleFactory.SOFT_YELLOW);
        if (dangerous) {
            Club attacker = piece.isHomeTaking() ? match.getHomeTeam() : match.getAwayTeam();
            dangerFocusAttackingClub = attacker;
            String taker = piece.getTakerName() == null ? "O cobrador" : piece.getTakerName();
            dangerFocus.show(piece.getKind().getLabel());
            sound.setTension(true);
            narrateDanger(currentMinute + "'", piece.getKind() == SetPiece.Kind.CORNER
                ? "Escanteio para " + attacker.getName() + ". " + taker + " vai para a cobrança."
                : "Falta perto da área para " + attacker.getName() + ". " + taker + " ajeita a bola.",
                PossessionSequence.Phase.FINALIZACAO);
        } else {
            hideDanger();
        }
        tacticalField.playSetPiece(event, () -> sound.event(event), () -> finishSetPiece(event, afterSave));
    }

    private void finishSetPiece(MatchEvent event, boolean alreadyNarrated) {
        if ("GOL".equals(event.type)) {
            celebrateGoal(event);
            return;
        }
        pendingEvent = null;
        SetPiece piece = event.getSetPiece();
        if (alreadyNarrated && piece.getFinish() != null) {
            narration.addEvent(new MatchEvent(event.minute, piece.getFinishText(), "CHUTE", event.isHomeTeam));
        }
        if (!alreadyNarrated) {
            narration.addEvent(event);
            if (piece.getKind().isDangerous()) sound.event(event);
            if (isCriticalMatchEvent(event)) {
                showIncident(event);
                return;
            }
        }
        boolean wide = "TIRO_LIVRE".equals(event.type) && piece.getTakerName() != null
            || piece.getFinish() == SetPiece.Finish.WIDE;
        if (wide) tacticalField.goalKick(!event.isHomeTeam);
        returnToClock(wide ? RESTART_INTERVAL : BASE_INTERVAL);
    }

    /** A rede balança e o time corre para o abraço; só então entra o banner. */
    private void celebrateGoal(MatchEvent event) {
        hideDanger();
        sound.goal(event.isHomeTeam);
        int scorer = slotOf(attackingClub(event), event.getGoalScorer());
        Runnable celebrate = () -> tacticalField.celebrateGoal(event.isHomeTeam, scorer, () -> triggerGoalFreeze(event));
        String name = event.getGoalScorer() == null ? null : event.getGoalScorer().getName();
        if (!cinema.goal(event.isHomeTeam, scorer, name, celebrate)) celebrate.run();
    }

    private static int slotOf(Club club, Player player) {
        for (Map.Entry<Integer, Player> entry : club.getTacticsMap().entrySet()) {
            if (player != null && entry.getValue() == player) return entry.getKey();
        }
        return -1;
    }

    private void triggerGoalFreeze(MatchEvent event) {
        goalFrozen = true;
        // Até a faixa sair, o gol ainda não foi narrado: quem pular a partida agora não pode perdê-lo.
        pendingEvent = event;
        showAutomaticPauseStatus();
        hideDanger();

        // A transmissão só confirma o gol depois de a animação terminar.
        // Assim placar e narração nunca antecipam o desfecho visual.
        goalOverlay.show(event, playerClub == null || attackingClub(event) == playerClub, () -> {
            pendingEvent = null;
            refreshMatchStats();
            assistant.observe(currentMinute);
            narration.addEvent(event);
            scoreboard.highlightGoal();
            tacticalField.resumeFromGoal();
            returnToClock(RESTART_INTERVAL);
        });
        tacticalField.triggerGoalCelebration();
        cinema.yieldToBanner();
    }

    // =========================================================
    // OCORRÊNCIAS: LESÃO E EXPULSÃO
    // =========================================================

    private static boolean isCriticalMatchEvent(MatchEvent event) {
        return MatchIncidentDialog.isInjury(event) || MatchIncidentDialog.isRedCard(event);
    }

    private boolean isPlayerClubEvent(MatchEvent event) {
        return playerClub != null && event.isHomeTeam == (playerClub == match.getHomeTeam());
    }

    private void showIncident(MatchEvent event) {
        boolean injury = MatchIncidentDialog.isInjury(event);
        boolean mine = isPlayerClubEvent(event);
        if (mine) game.queueSquadAlert(event);
        awaitingInjurySubstitution |= mine && injury && substitutionsUsed < MAX_SUBSTITUTIONS;
        awaitingRedCardTactics |= mine && !injury;
        boolean needsTactics = mine && (!injury || substitutionsUsed < MAX_SUBSTITUTIONS);

        goalFrozen = false;
        cinema.leave();
        interrupt("INTERRUPÇÃO", "OCORRÊNCIA", injury ? ScreenUI.WARNING : ScreenUI.DANGER);
        new MatchIncidentDialog(game.skin, match, event, needsTactics,
            this::openTacticsDialog, this::resumeAfterIncident).show(stage);
    }

    private void resumeAfterIncident() {
        awaitingInjurySubstitution = false;
        awaitingRedCardTactics = false;
        resumePlay();
        scheduleNextMinute(BASE_INTERVAL / timeScale);
    }

    // =========================================================
    // INTERVALO E SIMULAÇÃO
    // =========================================================

    private void showHalftime() {
        halftimeHandled = true;
        awaitingHalftimeLineup = true;
        refreshMatchStats();
        interrupt("INTERVALO", "INTERVALO", StyleFactory.SOFT_YELLOW);
        sound.halftime();
        Runnable report = () -> new MatchHalftimeDialog(game.skin, match, playerClub, colors, this::openTacticsDialog).show(stage);
        if (!cinema.halftime(report)) report.run();
    }

    /** Pula tudo o que falta, intervalo e pênaltis inclusive, e vai direto ao apito final. */
    private void simulateRemainingMatch() {
        if (matchFinished) return;
        cancelTimer();
        skipPendingEvent();
        setPaused(false);
        if (penaltyShootoutAnimationRunning) {
            tacticalField.stopAction();
            cinema.leave();
        } else {
            simulateUntil(90);
            if (needsPenaltyShootout()) {
                game.matchEngine.resolvePenaltyShootout(match);
                if (match.hasPenaltyShootout()) penaltyKicks = PenaltyShootoutScript.build(match);
            }
        }
        while (shownPenaltyKicks < penaltyKicks.size()) narratePenaltyKick(penaltyKicks.get(shownPenaltyKicks));
        penaltyShootoutAnimationRunning = false;
        finishMatch();
    }

    /** Pular a partida no meio de um lance registra o que ele já tinha decidido. */
    private void skipPendingEvent() {
        if (goalFrozen) {
            tacticalField.stopAction();
            goalOverlay.dismiss();
            cinema.leave();
            hideDanger();
            goalFrozen = false;
        }
        if (pendingEvent == null) return;
        narration.addEvent(pendingEvent);
        if (isCriticalMatchEvent(pendingEvent) && isPlayerClubEvent(pendingEvent)) game.queueSquadAlert(pendingEvent);
        pendingEvent = null;
    }

    private void simulateUntil(int lastMinute) {
        while (currentMinute < lastMinute) {
            currentMinute++;
            consultAiManagers();
            shoutForUser();
            if (currentMinute == 46 && !halftimeHandled) talkForUser();
            Map<Integer, Player> homeBefore = new HashMap<>(match.getHomeTeam().getTacticsMap());
            Map<Integer, Player> awayBefore = new HashMap<>(match.getAwayTeam().getTacticsMap());
            MatchEvent event = game.matchEngine.simulateMinute(match, currentMinute);
            momentum.addSample(currentMinute);
            if (event == null) continue;
            narration.addEvent(event);
            replaceInjuredPlayer(event, event.isHomeTeam ? homeBefore : awayBefore);
            if (isCriticalMatchEvent(event) && isPlayerClubEvent(event)) game.queueSquadAlert(event);
        }
        scoreboard.setMinute(lastMinute + "'");
        refreshMatchStats();
        refreshShouts();
    }

    /** Quem pula a partida deixa as ordens com o auxiliar, para não jogar em desvantagem. */
    private void shoutForUser() {
        if (playerClub == null) return;
        int difference = match.getHomeGoals() - match.getAwayGoals();
        match.getFlow().shout(playerIsHome(), match.getFlow().suggestShout(playerIsHome(),
            playerIsHome() ? difference : -difference, currentMinute), currentMinute);
    }

    /** O intervalo pulado também tem conversa: o banco adversário faz a dele. */
    private void talkForUser() {
        halftimeHandled = true;
        if (playerClub == null) return;
        int difference = match.getHomeGoals() - match.getAwayGoals();
        if (!playerIsHome()) difference = -difference;
        match.getFlow().teamTalk(playerIsHome(), TeamTalk.best(difference), difference);
    }

    /** Troca automática do clube do usuário quando ele pula a partida. */
    private void replaceInjuredPlayer(MatchEvent event, Map<Integer, Player> lineupBefore) {
        if (!MatchIncidentDialog.isInjury(event) || !isPlayerClubEvent(event) || substitutionsUsed >= MAX_SUBSTITUTIONS) return;
        AutomaticInjurySubstitutionService.Result result = AutomaticInjurySubstitutionService.replace(
            match, playerClub, lineupBefore, matchBenchPlayers, substitutedPlayers, currentMinute);
        if (result == null) return;
        countSubstitution(result.injured);
        matchBenchPlayers.remove(result.replacement);
        narration.addEvent(new MatchEvent(currentMinute,
            "Substituição automática por lesão: sai " + result.injured.getName()
                + ", entra " + result.replacement.getName() + " (" + playerClub.getName() + ").",
            "SUBSTITUICAO", event.isHomeTeam));
    }

    // =========================================================
    // FIM DE JOGO
    // =========================================================

    private void finishMatch() {
        if (matchFinished || penaltyShootoutAnimationRunning) return;
        if (needsPenaltyShootout()) {
            startPenaltyShootout();
            return;
        }

        matchFinished = true;
        setPaused(true);
        cancelTimer();
        scoreboard.setMinute("90'");
        scoreboard.setState("ENCERRADO", StyleFactory.GOLD);
        refreshMatchStats();
        refreshShouts();
        sound.fullTime();
        game.matchEngine.finalizeMatch(match);
        game.league.advanceMatch();

        boolean saved = autosaveCompletedUserMatch();
        Runnable ending = () -> {
            if (match.isFinalMatch() && match.getWinningClub() == playerClub) showChampionCelebration(saved);
            else showPostMatchReport(saved);
        };
        if (!cinema.fullTime(ending)) ending.run();
    }

    private void showChampionCelebration(boolean saved) {
        sound.goal(true);
        championCelebration = new ChampionCelebrationOverlay(game.skin, match, playerClub,
            playerClub == match.getHomeTeam() ? homeLogoTexture : awayLogoTexture,
            game.league.getCurrentSeason(), () -> showPostMatchReport(saved));
        stage.addActor(championCelebration);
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

    private void showPostMatchReport(boolean saved) {
        new MatchResultDialog(game, match, momentum.recap(game.skin)) {
            @Override protected void result(Object object) {
                game.setScreen(new ClubManagementScreen(game, playerClub));
            }
        }.show(stage);
        if (saved) return;
        Dialog warning = new GameDialog("SALVAMENTO AUTOMÁTICO NÃO CONCLUÍDO", game.skin);
        warning.text("O resultado está preservado nesta sessão, mas não foi salvo no disco.\n"
            + "Volte ao elenco e use Salvar jogo antes de fechar o jogo.");
        warning.button("ENTENDI");
        warning.show(stage);
    }

    // =========================================================
    // PÊNALTIS
    // =========================================================

    private boolean needsPenaltyShootout() {
        return match.isPlayoffs() && match.getHomeGoals() == match.getAwayGoals() && !match.hasPenaltyShootout();
    }

    private void startPenaltyShootout() {
        game.matchEngine.resolvePenaltyShootout(match);
        if (!match.hasPenaltyShootout()) {
            finishMatch();
            return;
        }
        penaltyShootoutAnimationRunning = true;
        penaltyKicks = PenaltyShootoutScript.build(match);
        nextPenaltyKick = 0;
        shownPenaltyKicks = 0;
        displayedHomePenaltyGoals = 0;
        displayedAwayPenaltyGoals = 0;
        goalFrozen = false;
        hideDanger();
        cancelTimer();
        setPaused(false);
        tacticalField.setAnimationSpeed(1f);
        scoreboard.setMinute("PÊNALTIS");
        controls.setPauseText(MatchControlBar.pauseLabel(false));
        showPenaltyScore(null);
        playNextPenaltyKick();
    }

    private void playNextPenaltyKick() {
        if (!penaltyShootoutAnimationRunning) return;
        if (nextPenaltyKick >= penaltyKicks.size()) {
            penaltyShootoutAnimationRunning = false;
            finishMatch();
            return;
        }
        PenaltyShootoutScript.Kick kick = penaltyKicks.get(nextPenaltyKick++);
        Club attacker = kick.home ? match.getHomeTeam() : match.getAwayTeam();
        sound.setTension(true);
        tacticalField.animatePenaltyKick(kick.home, kick.scored, slotOf(attacker, kick.kicker), () -> {
            showPenaltyResult(kick);
            Gdx.app.postRunnable(this::playNextPenaltyKick);
        });
    }

    private void showPenaltyResult(PenaltyShootoutScript.Kick kick) {
        sound.setTension(false);
        sound.penaltyKick(kick.home, kick.scored);
        narratePenaltyKick(kick);
        showPenaltyScore(null);
    }

    private void narratePenaltyKick(PenaltyShootoutScript.Kick kick) {
        shownPenaltyKicks++;
        Club attacker = kick.home ? match.getHomeTeam() : match.getAwayTeam();
        if (kick.scored) {
            if (kick.home) displayedHomePenaltyGoals++;
            else displayedAwayPenaltyGoals++;
        }
        String kicker = kick.kicker == null ? "O cobrador" : kick.kicker.getName();
        String description = kick.scored
            ? kicker + " converte para " + attacker.getName() + "."
            : (kick.keeper == null ? "O goleiro" : kick.keeper.getName())
                + " acerta o canto e defende a cobrança de " + kicker + "!";
        narration.addEvent(new MatchEvent(90, description, "PENALTI", kick.home));
    }

    private void showPenaltyScore(String override) {
        scoreboard.setState(
            override != null ? override : "PÊN.  " + displayedHomePenaltyGoals + " - " + displayedAwayPenaltyGoals,
            override != null ? ScreenUI.WARNING : StyleFactory.GOLD);
    }

    private static Texture loadLogo(Club club) {
        if (club == null || club.getLogoPath() == null) return null;
        try {
            if (!Gdx.files.internal(club.getLogoPath()).exists()) return null;
            Texture texture = ClubLogoAssets.load(club.getLogoPath());
            return texture;
        } catch (Exception ignored) {
            return null;
        }
    }

    // =========================================================
    // CICLO DE VIDA
    // =========================================================

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
        sound.setPaused(paused && !matchFinished || game.getSessionOverlay().isOpen());
        sound.update(delta);
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        if (dangerFocus != null && dangerFocus.isVisible()) dangerFocus.layout();
    }

    @Override
    public void pause() {
        pausedBeforeBackground = paused;
        if (tacticalField != null) setPaused(true);
    }

    /** Volta como estava: quem pausou à mão ou parou em um diálogo continua parado. */
    @Override
    public void resume() {
        if (tacticalField != null) setPaused(pausedBeforeBackground);
    }

    @Override
    public void hide() {
        cancelTimer();
        sound.stop();
    }

    @Override
    public void dispose() {
        cancelTimer();
        if (championCelebration != null) championCelebration.dispose();
        stage.dispose();
        if (homeLogoTexture != null) homeLogoTexture.dispose();
        if (awayLogoTexture != null) awayLogoTexture.dispose();
        if (tacticalField != null) tacticalField.dispose();
        if (momentum != null) momentum.dispose();
        if (goalOverlay != null) goalOverlay.dispose();
        if (cinema != null) cinema.dispose();
    }
}
