package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FieldSector;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.model.SetPiece;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;

public class MiniTacticalField extends Actor {

    private enum BallState {
        CARRIED,
        IN_PASS
    }

    /** Choque, defesa ou chute no travessão: um anel que abre e some. */
    private static final class Impact {
        private float x, y, age = Float.MAX_VALUE;
        private Color color = Color.WHITE;
    }

    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    private Club homeClub;
    private Club awayClub;
    private MatchPhase currentPhase = MatchPhase.CONSTRUCAO;

    private String homeFormation = "4-3-3";
    private String awayFormation = "4-3-3";

    private final Vector2[] homePlayers = new Vector2[11];
    private final Vector2[] homeTargets = new Vector2[11];
    private final Vector2[] homeActionLockPositions = new Vector2[11];
    private final boolean[] homeActionLocks = new boolean[11];

    private final Vector2[] awayPlayers = new Vector2[11];
    private final Vector2[] awayTargets = new Vector2[11];
    private final Vector2[] awayActionLockPositions = new Vector2[11];
    private final boolean[] awayActionLocks = new boolean[11];

    private final Vector2 ballPos = new Vector2(0.5f, 0.5f);
    private final Vector2 passStartPos = new Vector2();
    private final Vector2 passTargetPos = new Vector2();
    private final Vector2 actionControlPos = new Vector2();
    private final Vector2 curveSampleA = new Vector2();
    private float passProgress = 0f;
    private BallState ballState = BallState.CARRIED;

    private boolean isHomeBallPossession = true;
    private int currentCarrierIndex = 9;
    private int targetReceiverIndex = -1;

    private float targetHomePossessionPercent = 50.0f;
    private float currentDisplayedPossession = 50.0f;

    private float timeUntilNextPass = 1.8f;
    private boolean showActionVector = false;
    private float animationSpeed = 1.0f;
    private float organicTimer = 0f;

    private float passSpeedMultiplier = 1.0f;
    private Runnable onPassCompletedCallback = null;
    private boolean releaseActionLocksWhenPassCompletes = false;
    private boolean eventSequenceRunning = false;
    private boolean animationPaused = false;
    private int actionSequenceId = 0;
    private float sequenceTempoMultiplier = 1.0f;
    private float sequencePhaseSpeedMultiplier = 1.0f;
    private int duelOpponentSlot = -1;
    private boolean duelOpponentIsHome = false;

    private float dangerFocusAmount = 0f;
    private float dangerFocusTarget = 0f;
    /** Para onde a câmera olha quando aproxima: acompanha a bola, sem perder o gol de vista. */
    private final Vector2 camera = new Vector2(.5f, .5f);

    /** Roteiro em andamento: enquanto existe, é ele quem move os atletas e a bola. */
    private PitchPlay play;
    private float playTempo = 1f;
    private boolean flying, flyingShot;
    private float ballHeight, flightStartHeight, flightPeak, flightEndHeight, passHeight;
    private final float[][] lifts = new float[2][11];
    private final Impact[] impacts = {new Impact(), new Impact(), new Impact()};
    private int nextImpact;
    private float netTimer = Float.MAX_VALUE, netY;
    private boolean netRight;
    private float incidentAge;
    private final Vector2 refereePos = new Vector2();
    private boolean refereeVisible, fallenHome, cardHome, cardRed, sentOffHome;
    private int fallenSlot = -1, cardSlot = -1, sentOffSlot = -1, sentOffNumber;
    private float sentOffAlpha;

    /** Quem mostra o mesmo lance de dentro do campo; nulo quando só existe este desenho. */
    interface Audience {
        void scene(PitchPlay.Cue cue, boolean home, int slot);
        void announced(String text, Color color);
    }

    private Audience audience;
    /** Ritmo do roteiro enquanto a cena 3D está aberta; zero mantém o deste campo. */
    private float watchedTempo;
    private boolean held;
    private final PlayTape tape = new PlayTape();
    private final boolean[] wall = new boolean[11];
    private boolean wallHome;

    /** A simulação segue com o mandante atacando para a direita; só o desenho troca de lado. */
    private boolean endsChanged;
    private boolean isGoalFrozen = false;
    private float goalAnimationTimer = 0f;
    private float shakeIntensity = 0f;

    static final float MARGIN_X = 26f, MARGIN_Y = 18f;
    private static final float ANNOUNCEMENT_TIME = 1.5f, IMPACT_TIME = .55f, NET_TIME = 1.1f;
    /** Meia altura do gol em relação ao campo. */
    static final float GOAL_HALF = .10f;
    private static final int TRAIL = 14;
    private static final Color COLOR_HIGHLIGHT = StyleFactory.PLAYOFF_GOLD;
    private static final Color[] KEEPERS = {
        Color.valueOf("F2D13B"), Color.valueOf("22C7B5"), Color.valueOf("F07AB8"), Color.valueOf("A8B0B8")};

    private final ClubColors[] colors;
    private final Color[] keepers = new Color[2];
    private final Texture plainDisc = PitchArt.disc(false), shadedDisc = PitchArt.disc(true);
    private final Texture glow = PitchArt.glow(), ring = PitchArt.ring();
    private final Drawable solid = StyleFactory.createSolid(Color.WHITE);
    private Texture pitch;
    private final float[] trailX = new float[TRAIL], trailY = new float[TRAIL];
    private int trailHead;
    private float trailTimer;
    private float targetMomentum, displayedMomentum;
    private String announcement;
    private Color announcementColor = Color.WHITE;
    private float announcementAge;
    private boolean announcementBelow;

    MiniTacticalField(BitmapFont font, ClubColors[] colors) {
        this.font = font;
        this.colors = colors;
        keepers[0] = keeperColor(null);
        keepers[1] = keeperColor(keepers[0]);

        for (int i = 0; i < 11; i++) {
            homePlayers[i] = new Vector2();
            homeTargets[i] = new Vector2();
            homeActionLockPositions[i] = new Vector2();
            awayPlayers[i] = new Vector2();
            awayTargets[i] = new Vector2();
            awayActionLockPositions[i] = new Vector2();
        }

        applyFormations();
        snapToTargets();
    }

    private Color keeperColor(Color taken) {
        for (Color candidate : KEEPERS) {
            if (candidate != taken && !ClubColors.similar(candidate, colors[0].shirt)
                && !ClubColors.similar(candidate, colors[1].shirt)) return candidate;
        }
        return KEEPERS[3];
    }

    public void setTeams(Club home, Club away) {
        this.homeClub = home;
        this.awayClub = away;

        if (home != null) home.ensureSquadNumbers();
        if (away != null) away.ensureSquadNumbers();

        if (home != null && home.getFormation() != null) {
            this.homeFormation = home.getFormation().toString();
        }
        if (away != null && away.getFormation() != null) {
            this.awayFormation = away.getFormation().toString();
        }

        applyFormations();
        // Voltar das táticas no meio de um lance não teleporta ninguém.
        if (play == null && !eventSequenceRunning) snapToTargets();
    }

    public void setHomeFormation(String formation) {
        if (formation != null && !formation.isEmpty()) {
            this.homeFormation = formation;
            applyFormations();
        }
    }

    public void setAwayFormation(String formation) {
        if (formation != null && !formation.isEmpty()) {
            this.awayFormation = formation;
            applyFormations();
        }
    }

    public void setMatchPhase(MatchPhase phase) {
        this.currentPhase = phase;
        applyFormations();
    }

    public void applyFormations() {
        MatchPhase homePhase = isHomeBallPossession ? currentPhase : MatchPhase.DEFESA;
        MatchPhase awayPhase = !isHomeBallPossession ? currentPhase : MatchPhase.DEFESA;

        Vector2[] hPositions = TacticalFormations.getPositions(homeFormation, homePhase);
        Vector2[] aPositions = TacticalFormations.getPositions(awayFormation, awayPhase);

        for (int i = 0; i < 11; i++) {
            float homeX = hPositions[i].x;
            if (!isHomeBallPossession) {
                homeX = Math.max(0.05f, homeX * 0.82f);
            } else if (currentPhase == MatchPhase.ATAQUE) {
                homeX = Math.min(0.88f, homeX * 1.15f);
            }

            homeTargets[i].set(MathUtils.clamp(homeX, 0.05f, 0.88f), hPositions[i].y);

            float mirroredX = 1.0f - aPositions[i].x;
            if (isHomeBallPossession) {
                mirroredX = 1.0f - ((1.0f - mirroredX) * 0.82f);
            } else if (currentPhase == MatchPhase.ATAQUE) {
                mirroredX = Math.max(0.18f, mirroredX * 0.85f);
            }

            awayTargets[i].set(MathUtils.clamp(mirroredX, 0.18f, 0.95f), aPositions[i].y);
        }

        applyTacticalShape(homeTargets, homeClub, true, !isHomeBallPossession);
        applyTacticalShape(awayTargets, awayClub, false, isHomeBallPossession);
    }

    /** Faz os controles táticos alterarem o desenho que o usuário vê. */
    private void applyTacticalShape(
        Vector2[] targets,
        Club club,
        boolean home,
        boolean defending
    ) {
        if (club == null) return;

        float widthScale = 0.72f + club.getWidth() / 100f * 0.56f;
        float mentalityOffset = (club.getMentalityValue() - 50f) / 50f * 0.075f;
        float pressureAdvance = defending
            ? club.getPressure() / 100f * (currentPhase == MatchPhase.CONSTRUCAO ? 0.13f : 0.085f)
            : 0f;
        float direction = home ? 1f : -1f;

        for (int i = 0; i < targets.length; i++) {
            if (i != 0) {
                targets[i].y = MathUtils.clamp(
                    0.50f + (targets[i].y - 0.50f) * widthScale,
                    0.06f,
                    0.94f
                );
            }

            float shift = direction * (mentalityOffset + pressureAdvance);
            // O goleiro acompanha a linha, mas de forma muito mais contida.
            if (i == 0) shift *= 0.25f;
            targets[i].x = MathUtils.clamp(targets[i].x + shift, 0.04f, 0.96f);
        }
    }

    private void snapToTargets() {
        tape.clear();
        releaseActionLocks();
        for (int i = 0; i < 11; i++) {
            homePlayers[i].set(homeTargets[i]);
            awayPlayers[i].set(awayTargets[i]);
        }
        Vector2[] team = isHomeBallPossession ? homePlayers : awayPlayers;
        ballPos.set(team[currentCarrierIndex]);
    }

    public void triggerGoalCelebration() {
        this.isGoalFrozen = true;
        this.goalAnimationTimer = 0f;
        if (play == null) shake(8f);
    }

    /** O banner saiu: quem sofreu o gol recomeça do centro. */
    public void resumeFromGoal() {
        boolean conceded = ballPos.x < .5f;
        cancelCurrentActionSequence();
        this.isGoalFrozen = false;
        this.shakeIntensity = 0f;
        kickOff(conceded, false);
    }

    // =========================================================
    // ROTEIROS
    // =========================================================

    private void startPlay(PitchPlay next, float tempo) {
        play = next;
        playTempo = tempo;
        ballState = BallState.CARRIED;
        showActionVector = false;
        releaseActionLocks();
    }

    /** Bola parada resolvida pelo motor. O retorno só chega depois do desfecho. */
    void playSetPiece(MatchEvent event, Runnable onWhistle, Runnable onComplete) {
        SetPiece piece = event.getSetPiece();
        cancelCurrentActionSequence();
        eventSequenceRunning = true;
        setDangerFocus(piece.getKind().isDangerous());
        Runnable finished = () -> {
            eventSequenceRunning = false;
            setDangerFocus(false);
            hideIncident();
            applyFormations();
            if (onComplete != null) onComplete.run();
        };
        switch (piece.getKind()) {
            case CORNER:
                // Depois de uma defesa a bola já saiu; no duelo da ponta, a disputa aparece antes.
                startPlay(PitchPlay.corner(this, piece, event.getPossessionSequence() == null, finished), 1f);
                break;
            case FREE_KICK:
                startPlay(PitchPlay.freeKick(this, piece, "GOL".equals(event.type), finished), 1f);
                break;
            default:
                startPlay(PitchPlay.foul(this, piece, onWhistle, finished), 1f);
                break;
        }
    }

    /** Rede balançando e abraço; o banner entra em seguida. */
    void celebrateGoal(boolean home, int scorerSlot, Runnable onBanner) {
        cancelCurrentActionSequence();
        if (!Motion.isEnabled()) {
            onBanner.run();
            return;
        }
        eventSequenceRunning = true;
        setCarrier(home, scorerSlot > 0 ? validSlot(scorerSlot) : Math.max(1, currentCarrierIndex));
        startPlay(PitchPlay.celebration(this, home, currentCarrierIndex, onBanner), 1f);
    }

    /** @param opening início de tempo: os times já aparecem posicionados */
    void kickOff(boolean home, boolean opening) {
        if (!Motion.isEnabled()) {
            setCarrier(home, 9);
            applyFormations();
            snapToTargets();
            return;
        }
        cancelCurrentActionSequence();
        startPlay(PitchPlay.kickOff(this, home, opening), 1f);
    }

    /** Segundo tempo: cada time passa a defender o gol que atacava. */
    void changeEnds() {
        endsChanged = true;
        java.util.Arrays.fill(trailX, .5f);
        java.util.Arrays.fill(trailY, .5f);
        announce("OS TIMES TROCAM DE LADO", COLOR_HIGHLIGHT);
    }

    void goalKick(boolean home) {
        if (!Motion.isEnabled() || eventSequenceRunning) return;
        cancelCurrentActionSequence();
        startPlay(PitchPlay.goalKick(this, home), 1f);
    }

    /** Interrompe o lance em curso sem avisar ninguém: a partida foi pulada. */
    void stopAction() {
        held = false;
        watchedTempo = 0f;
        cancelCurrentActionSequence();
        isGoalFrozen = false;
        applyFormations();
        snapToTargets();
    }

    /** Caminhada, corrida, batida, salto do goleiro e reação. */
    public void animatePenaltyKick(boolean homeKicker, boolean scored, int kickerSlot, Runnable onComplete) {
        cancelCurrentActionSequence();
        isGoalFrozen = false;
        shakeIntensity = 0f;
        eventSequenceRunning = true;
        setDangerFocus(true);
        startPlay(PitchPlay.penalty(this, homeKicker, scored, kickerSlot, () -> {
            eventSequenceRunning = false;
            setDangerFocus(false);
            if (onComplete != null) onComplete.run();
        }), 1f);
    }

    private void followBall(float delta) {
        float pull = Math.min(1f, delta * 3.2f);
        camera.x = MathUtils.lerp(camera.x, MathUtils.clamp(.5f + (ballPos.x - .5f) * 1.9f, 0f, 1f), pull);
        camera.y = MathUtils.lerp(camera.y, MathUtils.clamp(.5f + (ballPos.y - .5f) * 1.15f, 0f, 1f), pull);
    }

    private void actPlay(float delta) {
        PitchPlay active = play;
        for (float[] team : lifts) java.util.Arrays.fill(team, 0f);
        if (active.act(delta) || play != active) return;
        play = null;
        landBall();
        for (float[] team : lifts) java.util.Arrays.fill(team, 0f);
        active.finish();
    }

    // ---- O que a cena dentro do campo enxerga daqui ----

    void setAudience(Audience audience) { this.audience = audience; }
    /** @param tempo ritmo do roteiro na cena aberta; zero volta ao ritmo do campo tático */
    void watch(float tempo) { watchedTempo = tempo; }
    /** Segura os atletas onde estão enquanto a repetição é exibida. */
    void hold(boolean held) { this.held = held; }
    PlayTape tape() { return tape; }
    /** Chute prestes a sair no roteiro em andamento; nulo quando não há. */
    PitchPlay.Strike nextStrike(float horizon) { return play == null ? null : play.nextStrike(horizon); }
    boolean hasChangedEnds() { return endsChanged; }
    float ballHeight() { return ballHeight; }
    float lift(boolean home, int slot) { return lifts[home ? 0 : 1][slot]; }
    boolean isInWall(boolean home, int slot) { return wall[slot] && home == wallHome; }
    boolean isFallen(boolean home, int slot) { return slot == fallenSlot && home == fallenHome; }
    boolean isSentOff(boolean home, int slot) { return slot == sentOffSlot && home == sentOffHome; }
    int sentOffNumber() { return sentOffNumber; }
    boolean isCardRed() { return cardRed; }
    Color[] keeperColors() { return keepers; }

    // ---- O que os roteiros enxergam do campo ----

    void cue(PitchPlay.Cue cue, int slot, boolean home) { if (audience != null) audience.scene(cue, home, slot); }
    void setWall(boolean home, boolean[] men) { wallHome = home; System.arraycopy(men, 0, wall, 0, wall.length); }

    Vector2[] team(boolean home) { return home ? homePlayers : awayPlayers; }
    Vector2[] shape(boolean home) { return home ? homeTargets : awayTargets; }
    Vector2 ball() { return ballPos; }

    boolean isAvailable(boolean home, int slot) {
        Club club = home ? homeClub : awayClub;
        return club == null || club.getTacticsMap() == null || club.getTacticsMap().isEmpty() || club.getTacticsMap().get(slot) != null;
    }

    /** Largura do gramado para cada altura: o campo é mais comprido que largo. */
    float aspect() {
        float width = getWidth() - MARGIN_X * 2f, height = getHeight() - MARGIN_Y * 2f;
        return width > 0f && height > 0f ? width / height : 2.5f;
    }

    float distance(float x1, float y1, float x2, float y2) {
        float dx = (x1 - x2) * aspect(), dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    void shapeFor(boolean homePossession) {
        isHomeBallPossession = homePossession;
        setMatchPhase(MatchPhase.CONSTRUCAO);
    }

    void setCarrier(boolean home, int slot) {
        isHomeBallPossession = home;
        currentCarrierIndex = validSlot(slot);
    }

    /** @param bend desvio lateral da curva; @param peak altura máxima, em corpos de jogador */
    void fly(float targetX, float targetY, float bend, float peak, float endHeight, boolean shot) {
        passStartPos.set(ballPos);
        passTargetPos.set(targetX, targetY);
        float dx = targetX - ballPos.x, dy = targetY - ballPos.y;
        float length = Math.max(.001f, (float) Math.sqrt(dx * dx + dy * dy));
        actionControlPos.set((ballPos.x + targetX) * .5f - dy / length * bend, (ballPos.y + targetY) * .5f + dx / length * bend);
        passProgress = 0f;
        flightStartHeight = ballHeight;
        flightPeak = peak;
        flightEndHeight = endHeight;
        flying = true;
        flyingShot = shot;
    }

    void flight(float progress) {
        passProgress = progress;
        evaluateTrajectory(progress, ballPos);
        ballHeight = MathUtils.lerp(flightStartHeight, flightEndHeight, progress) + 4f * flightPeak * progress * (1f - progress);
    }

    void landBall() {
        flying = false;
        flyingShot = false;
        ballHeight = 0f;
    }

    void ballHeight(float height) { ballHeight = height; flying = false; }
    void lift(boolean home, int slot, float height) { lifts[home ? 0 : 1][validSlot(slot)] = height; }

    void impact(float x, float y, Color color) {
        Impact impact = impacts[nextImpact];
        nextImpact = (nextImpact + 1) % impacts.length;
        impact.x = x;
        impact.y = y;
        impact.color = color;
        impact.age = 0f;
    }

    void hitNet() {
        flying = false;
        flyingShot = false;
        netTimer = 0f;
        netRight = ballPos.x > .5f;
        netY = ballPos.y;
        impact(ballPos.x, ballPos.y, COLOR_HIGHLIGHT);
        shake(6f);
    }

    private void shake(float intensity) { if (Motion.isEnabled()) shakeIntensity = intensity; }

    void fallen(boolean home, int slot) { fallenHome = home; fallenSlot = slot; }
    void referee(float x, float y) { refereePos.set(x, y); refereeVisible = true; }
    void showCard(boolean home, int slot, boolean red) { cardHome = home; cardSlot = slot; cardRed = red; incidentAge = 0f; }
    /** Quem é expulso já saiu da escalação, mas ainda precisa ser visto deixando o campo. */
    void showSentOff(boolean home, int slot, int number) { sentOffHome = home; sentOffSlot = slot; sentOffNumber = number; sentOffAlpha = 1f; }
    void fadeSentOff(float alpha) { sentOffAlpha = alpha; }

    void hideIncident() {
        refereeVisible = false;
        fallenSlot = -1;
        cardSlot = -1;
        sentOffSlot = -1;
        java.util.Arrays.fill(wall, false);
    }

    @Override
    public void act(float delta) {
        if (animationPaused || held) return;

        super.act(delta);
        announcementAge += delta;
        displayedMomentum = MathUtils.lerp(displayedMomentum, targetMomentum, Math.min(1f, delta * 1.5f));
        trailTimer += delta;
        if (trailTimer >= 0.022f) {
            trailTimer = 0f;
            trailHead = (trailHead + 1) % TRAIL;
            trailX[trailHead] = ballPos.x;
            trailY[trailHead] = ballPos.y;
        }

        shakeIntensity = Math.max(0f, shakeIntensity - delta * 8f);
        netTimer += delta;
        incidentAge += delta;
        for (Impact impact : impacts) impact.age += delta;

        if (isGoalFrozen) {
            goalAnimationTimer += delta;
            followBall(delta);
            if (play != null) actPlay(watchedTempo > 0f ? delta * watchedTempo : delta);
            return;
        }

        organicTimer += delta * 1.1f;

        dangerFocusAmount = MathUtils.lerp(
            dangerFocusAmount,
            dangerFocusTarget,
            Math.min(1f, delta * (dangerFocusTarget > dangerFocusAmount ? 5.5f : 7f))
        );

        followBall(delta);

        currentDisplayedPossession = MathUtils.lerp(
            currentDisplayedPossession,
            targetHomePossessionPercent,
            Math.min(1.0f, delta * 1.2f * animationSpeed)
        );

        if (play != null) {
            float step = watchedTempo > 0f ? delta * watchedTempo : delta * animationSpeed * playTempo;
            actPlay(step);
            tape.record(this, step);
            return;
        }
        tape.record(this, delta * animationSpeed);

        float lerpFactor = Math.min(1.0f, delta * 1.8f * animationSpeed);

        float homeAdvance = 0f;
        float awayAdvance = 0f;

        if (currentPhase == MatchPhase.ATAQUE) {
            homeAdvance = isHomeBallPossession ? 0.07f : -0.06f;
            awayAdvance = !isHomeBallPossession ? -0.07f : 0.06f;
        } else if (currentPhase == MatchPhase.CONSTRUCAO) {
            homeAdvance = isHomeBallPossession ? 0.04f : -0.03f;
            awayAdvance = !isHomeBallPossession ? -0.04f : 0.03f;
        }

        for (int i = 0; i < 11; i++) {
            float waveX = MathUtils.sin(organicTimer * 1.1f + i * 1.7f) * 0.006f;
            float waveY = MathUtils.cos(organicTimer * 1.3f + i * 1.3f) * 0.008f;

            // O goleiro fecha o ângulo: acompanha a bola sobre a linha.
            if (i == 0) { waveX = 0f; waveY = (ballPos.y - .5f) * .24f; }

            float extraHomeDef = (!isHomeBallPossession && i >= 1 && i <= 4) ? -0.03f : 0f;
            float extraAwayDef = (isHomeBallPossession && i >= 1 && i <= 4) ? 0.03f : 0f;

            float hX = MathUtils.clamp(homeTargets[i].x + waveX + homeAdvance + extraHomeDef, 0.05f, 0.85f);
            float hY = MathUtils.clamp(homeTargets[i].y + waveY, 0.05f, 0.95f);
            if (!homeActionLocks[i]) {
                homePlayers[i].lerp(new Vector2(hX, hY), lerpFactor);
            }

            float aX = MathUtils.clamp(awayTargets[i].x + waveX + awayAdvance + extraAwayDef, 0.18f, 0.95f);
            float aY = MathUtils.clamp(awayTargets[i].y + waveY, 0.05f, 0.95f);
            if (!awayActionLocks[i]) {
                awayPlayers[i].lerp(new Vector2(aX, aY), lerpFactor);
            }
        }

        float minDist = 0.038f;
        resolvePlayerCollisions(homePlayers, minDist);
        resolvePlayerCollisions(awayPlayers, minDist);
        resolveInterTeamCollisions(homePlayers, awayPlayers, minDist);
        restoreActionLockPositions();

        Vector2[] teamInPossession = isHomeBallPossession ? homePlayers : awayPlayers;
        Vector2 currentCarrierPos = teamInPossession[currentCarrierIndex];

        if (ballState == BallState.CARRIED) {
            float dribbleOffsetX = (isHomeBallPossession ? 0.01f : -0.01f) * MathUtils.sin(organicTimer * 4f);
            float dribbleOffsetY = 0.005f * MathUtils.cos(organicTimer * 3f);

            Vector2 targetBallFootPos = new Vector2(currentCarrierPos.x + dribbleOffsetX, currentCarrierPos.y + dribbleOffsetY);
            // Bola fora ou na rede fica onde parou até o reinício.
            boolean dead = eventSequenceRunning && (ballPos.x < 0f || ballPos.x > 1f);
            if (!dead) ballPos.lerp(targetBallFootPos, Math.min(1.0f, delta * 10f));

            float activePossession = isHomeBallPossession ? targetHomePossessionPercent : (100f - targetHomePossessionPercent);
            float passDelayFactor = MathUtils.clamp(2.5f - (activePossession / 50f), 0.8f, 2.0f);

            timeUntilNextPass -= delta * animationSpeed;
            if (!eventSequenceRunning && timeUntilNextPass <= 0) {
                timeUntilNextPass = passDelayFactor;
                triggerSmartPass();
            }
        }
        else if (ballState == BallState.IN_PASS) {
            passTargetPos.set(teamInPossession[targetReceiverIndex]);
            passProgress += delta * 0.85f * passSpeedMultiplier * animationSpeed;
            float progressClamped = Math.min(1.0f, passProgress);

            float alpha = Interpolation.pow2Out.apply(progressClamped);
            evaluateTrajectory(alpha, ballPos);
            ballHeight = MathUtils.sin(alpha * MathUtils.PI) * passHeight;

            if (passProgress >= 1.0f) {
                ballPos.set(passTargetPos);
                ballHeight = 0f;
                currentCarrierIndex = targetReceiverIndex;
                ballState = BallState.CARRIED;
                passSpeedMultiplier = 1.0f;
                boolean releaseLocks = releaseActionLocksWhenPassCompletes;
                releaseActionLocksWhenPassCompletes = false;

                if (releaseLocks) {
                    releaseActionLocks();
                }

                if (onPassCompletedCallback != null) {
                    Runnable callback = onPassCompletedCallback;
                    onPassCompletedCallback = null;
                    callback.run();
                }
            }
        }
    }

    public void setHomePossessionPercent(float percent) {
        this.targetHomePossessionPercent = MathUtils.clamp(percent, 0f, 100f);

        boolean dominantIsHome = targetHomePossessionPercent >= 50f;
        if (this.isHomeBallPossession != dominantIsHome && MathUtils.randomBoolean(0.3f)) {
            triggerDisarmEvent();
        }
    }

    private void resolvePlayerCollisions(Vector2[] players, float minDist) {
        for (int i = 0; i < players.length; i++) {
            for (int j = i + 1; j < players.length; j++) {
                float dist = players[i].dst(players[j]);
                if (dist < minDist && dist > 0) {
                    float overlap = (minDist - dist) * 0.5f;
                    Vector2 pushDir = new Vector2(players[i]).sub(players[j]).nor();

                    players[i].add(pushDir.x * overlap, pushDir.y * overlap);
                    players[j].sub(pushDir.x * overlap, pushDir.y * overlap);
                }
            }
        }
    }

    private void resolveInterTeamCollisions(Vector2[] home, Vector2[] away, float minDist) {
        for (int i = 0; i < home.length; i++) {
            for (int j = 0; j < away.length; j++) {
                float dist = home[i].dst(away[j]);
                if (dist < minDist && dist > 0) {
                    float overlap = (minDist - dist) * 0.5f;
                    Vector2 pushDir = new Vector2(home[i]).sub(away[j]).nor();

                    home[i].add(pushDir.x * overlap, pushDir.y * overlap);
                    away[j].sub(pushDir.x * overlap, pushDir.y * overlap);
                }
            }
        }
    }

    public void triggerDisarmEvent() {
        if (ballState != BallState.CARRIED) return;

        showActionVector = false;

        Vector2[] currentTeam = isHomeBallPossession ? homePlayers : awayPlayers;
        Vector2[] defendingTeam = isHomeBallPossession ? awayPlayers : homePlayers;

        Vector2 carrierPos = currentTeam[currentCarrierIndex];

        int tacklerIndex = 1;
        float minDistance = Float.MAX_VALUE;

        for (int i = 1; i < defendingTeam.length; i++) {
            float dist = defendingTeam[i].dst(carrierPos);
            if (dist < minDistance) {
                minDistance = dist;
                tacklerIndex = i;
            }
        }

        final int winner = tacklerIndex;
        defendingTeam[winner].lerp(carrierPos, 0.65f);
        impact(carrierPos.x, carrierPos.y, StyleFactory.WARNING);
        switchPossession();
        currentCarrierIndex = winner;

        // Fila do próprio campo, e não um relógio à parte: respeita a pausa e o próximo lance.
        final int sequenceId = actionSequenceId;
        addAction(Actions.sequence(Actions.delay(0.25f), Actions.run(() -> {
            if (sequenceId != actionSequenceId || play != null || ballState != BallState.CARRIED) return;
            int receiver = MathUtils.random(1, 6);
            startPass(winner, receiver == winner ? winner % 10 + 1 : receiver, 1.1f);
        })));
    }

    public void triggerSmartPass() {
        if (ballState != BallState.CARRIED || play != null) return;

        // Perto da linha, a marcação às vezes manda para fora: lateral.
        if (Motion.isEnabled() && Math.abs(ballPos.y - .5f) > .33f && MathUtils.randomBoolean(.16f)) {
            startPlay(PitchPlay.throwIn(this, isHomeBallPossession), 1f);
            return;
        }

        int receiver;

        if (currentCarrierIndex <= 4) {
            receiver = MathUtils.randomBoolean(0.7f) ? MathUtils.random(5, 7) : MathUtils.random(1, 4);
        } else if (currentCarrierIndex <= 7) {
            float rand = MathUtils.random();
            if (rand < 0.30f) {
                receiver = MathUtils.random(1, 4);
            } else if (rand < 0.70f) {
                receiver = MathUtils.random(5, 7);
            } else {
                receiver = MathUtils.random(8, 10);
            }
        } else {
            receiver = MathUtils.randomBoolean(0.6f) ? MathUtils.random(5, 7) : MathUtils.random(8, 10);
        }

        if (receiver == currentCarrierIndex) {
            receiver = (currentCarrierIndex % 10) + 1;
        }

        startPass(currentCarrierIndex, receiver, 0.85f);
    }

    public void startPass(int fromIndex, int toIndex, float speedMultiplier) {
        startPass(fromIndex, toIndex, speedMultiplier, null);
    }

    private void startPass(
        int fromIndex,
        int toIndex,
        float speedMultiplier,
        Runnable onComplete
    ) {
        startPass(
            fromIndex,
            toIndex,
            speedMultiplier,
            PossessionSequence.VisualCue.SHORT_PASS,
            onComplete
        );
    }

    private void startPass(
        int fromIndex,
        int toIndex,
        float speedMultiplier,
        PossessionSequence.VisualCue visualCue,
        Runnable onComplete
    ) {
        Vector2[] team = isHomeBallPossession ? homePlayers : awayPlayers;
        applyPassCueMovement(fromIndex, toIndex, visualCue);
        currentCarrierIndex = fromIndex;
        targetReceiverIndex = toIndex;

        passStartPos.set(team[fromIndex]);
        lockActionPlayer(isHomeBallPossession, fromIndex, passStartPos);
        passTargetPos.set(team[toIndex]);
        configureTrajectory(passCurveForCue(visualCue));
        passHeight = passHeightForCue(visualCue);
        passProgress = 0f;
        this.passSpeedMultiplier = speedMultiplier * passSpeedForCue(visualCue);
        this.onPassCompletedCallback = onComplete;
        this.releaseActionLocksWhenPassCompletes = !eventSequenceRunning;
        ballState = BallState.IN_PASS;
        showActionVector = false;
    }

    private void applyPassCueMovement(
        int fromIndex,
        int toIndex,
        PossessionSequence.VisualCue cue
    ) {
        Vector2[] targets = isHomeBallPossession ? homeTargets : awayTargets;
        Vector2[] players = isHomeBallPossession ? homePlayers : awayPlayers;
        float direction = isHomeBallPossession ? 1f : -1f;
        PossessionSequence.VisualCue safeCue = cue == null
            ? PossessionSequence.VisualCue.SHORT_PASS
            : cue;

        switch (safeCue) {
            case ONE_TWO:
                targets[fromIndex].x = MathUtils.clamp(
                    targets[fromIndex].x + direction * .052f, .06f, .94f
                );
                break;
            case THROUGH_BALL:
                targets[toIndex].x = MathUtils.clamp(
                    targets[toIndex].x + direction * .055f, .06f, .94f
                );
                break;
            case LONG_PASS:
            case SWITCH_PLAY:
                targets[toIndex].x = MathUtils.clamp(
                    targets[toIndex].x + direction * .035f, .06f, .94f
                );
                break;
            case CROSS:
                targets[toIndex].x = MathUtils.clamp(
                    targets[toIndex].x + direction * .030f, .06f, .94f
                );
                targets[toIndex].y = MathUtils.lerp(targets[toIndex].y, .50f, .72f);
                break;
            case CUTBACK:
                targets[toIndex].x = MathUtils.clamp(
                    players[fromIndex].x - direction * .055f, .08f, .92f
                );
                targets[toIndex].y = MathUtils.lerp(players[fromIndex].y, .50f, .68f);
                break;
            case SECOND_BALL:
                targets[toIndex].x = MathUtils.clamp(
                    targets[toIndex].x + direction * .025f, .06f, .94f
                );
                break;
            default:
                break;
        }
    }

    private float passCurveForCue(PossessionSequence.VisualCue cue) {
        if (cue == null) return .028f;
        switch (cue) {
            case THROUGH_BALL: return .010f;
            case ONE_TWO: return .014f;
            case LONG_PASS: return .070f;
            case SWITCH_PLAY: return .110f;
            case CROSS: return .120f;
            case CUTBACK: return .038f;
            case SECOND_BALL: return .060f;
            default: return .028f;
        }
    }

    /** Passe rasteiro quase não sai do chão; cruzamento e virada viajam por cima. */
    private float passHeightForCue(PossessionSequence.VisualCue cue) {
        if (cue == null) return .2f;
        switch (cue) {
            case CROSS: case SWITCH_PLAY: return 2.8f;
            case LONG_PASS: return 2.4f;
            case SECOND_BALL: return 1.4f;
            default: return .2f;
        }
    }

    private float passSpeedForCue(PossessionSequence.VisualCue cue) {
        if (cue == null) return 1f;
        switch (cue) {
            case THROUGH_BALL: return 1.18f;
            case ONE_TWO: return 1.15f;
            case LONG_PASS: return .86f;
            case SWITCH_PLAY: return .76f;
            case CROSS: return .82f;
            case CUTBACK: return 1.08f;
            case SECOND_BALL: return .72f;
            default: return 1f;
        }
    }

    /** Quanto mais clara a chance, mais provável que ela chegue à pequena área; na média, um chute em 25. */
    private static boolean isCloseRange(float xG) { return MathUtils.random() < xG * xG * xG * CLOSE_RANGE_SHARE; }

    private static final float CLOSE_RANGE_SHARE = 1.5f;

    private void startShot(int shooter, PossessionSequence.VisualCue cue, String outcome, boolean closeRange, Runnable onComplete) {
        currentCarrierIndex = shooter;
        startPlay(PitchPlay.shot(this, isHomeBallPossession, shooter, cue, PitchPlay.Ending.of(outcome), closeRange, onComplete), 1f);
    }

    /**
     * Define uma curva quadrática. O desvio lateral deixa os passes mais
     * orgânicos.
     */
    private void configureTrajectory(float curveAmount) {

        float dx = passTargetPos.x - passStartPos.x;
        float dy = passTargetPos.y - passStartPos.y;
        float length = Math.max(0.001f, (float) Math.sqrt(dx * dx + dy * dy));
        float direction = MathUtils.randomBoolean() ? 1f : -1f;

        float lateralX = -dy / length * curveAmount * direction;
        float lateralY = dx / length * curveAmount * direction;

        actionControlPos.set(
            (passStartPos.x + passTargetPos.x) * 0.5f + lateralX,
            (passStartPos.y + passTargetPos.y) * 0.5f + lateralY
        );

    }

    /** Avalia a curva de Bézier quadrática no ponto solicitado. */
    private Vector2 evaluateTrajectory(
        float progress,
        Vector2 output
    ) {

        float inverse = 1f - progress;
        return output.set(
            inverse * inverse * passStartPos.x
                + 2f * inverse * progress * actionControlPos.x
                + progress * progress * passTargetPos.x,
            inverse * inverse * passStartPos.y
                + 2f * inverse * progress * actionControlPos.y
                + progress * progress * passTargetPos.y
        );
    }

    private void switchPossession() {
        isHomeBallPossession = !isHomeBallPossession;
        currentCarrierIndex = 0;
        ballState = BallState.CARRIED;
    }

    public float getHomePossessionPercent() { return currentDisplayedPossession; }
    public void setPossessionPercent(float homePercent) { this.targetHomePossessionPercent = MathUtils.clamp(homePercent, 10.0f, 90.0f); }
    public void setAnimationSpeed(float speed) { this.animationSpeed = speed; }
    public void setAnimationPaused(boolean paused) { this.animationPaused = paused; }

    /** Ativa o pequeno zoom usado somente no trecho decisivo da jogada. */
    public void setDangerFocus(boolean active) {
        dangerFocusTarget = active ? 1f : 0f;
    }

    public interface SequenceStepListener {
        void onStep(PossessionSequence.Step step);
    }

    /** Reproduz exatamente os passos criados pelo motor, sem passes aleatórios. */
    public void onPossessionSequence(
        MatchEvent event,
        SequenceStepListener stepListener,
        Runnable onComplete
    ) {
        PossessionSequence sequence = event == null ? null : event.getPossessionSequence();
        if (sequence == null || sequence.getSteps().isEmpty()) {
            onMatchEvent(event, onComplete);
            return;
        }

        cancelCurrentActionSequence();
        final int sequenceId = ++actionSequenceId;
        eventSequenceRunning = true;
        isHomeBallPossession = sequence.isHomeTeam();
        Club attackingClub = sequence.isHomeTeam() ? homeClub : awayClub;
        sequenceTempoMultiplier = attackingClub == null
            ? 1f
            : 0.72f + attackingClub.getTempo() / 100f * 0.70f;

        PossessionSequence.Step first = sequence.getSteps().get(0);
        currentCarrierIndex = validSlot(first.getFromSlot());
        setMatchPhase(visualPhase(first.getPhase()));
        applySequenceSectorTargets(sequence, first);
        Runnable begin = () -> playPossessionStep(sequence, event, 0, sequenceId, stepListener, onComplete);
        Vector2 starter = carrierPosition();
        if (distance(ballPos.x, ballPos.y, starter.x, starter.y) < .12f) begin.run();
        else bringBallTo(currentCarrierIndex, begin);
    }

    /** A bola rola até quem começa a jogada, em vez de aparecer no pé dele. */
    private void bringBallTo(int slot, Runnable next) {
        targetReceiverIndex = slot;
        passStartPos.set(ballPos);
        passTargetPos.set(carrierPosition());
        configureTrajectory(.02f);
        passProgress = 0f;
        passHeight = .3f;
        passSpeedMultiplier = 2.6f;
        onPassCompletedCallback = next;
        releaseActionLocksWhenPassCompletes = false;
        ballState = BallState.IN_PASS;
    }

    private void playPossessionStep(
        PossessionSequence sequence,
        MatchEvent event,
        int index,
        int sequenceId,
        SequenceStepListener stepListener,
        Runnable onComplete
    ) {
        if (sequenceId != actionSequenceId) return;
        List<PossessionSequence.Step> steps = sequence.getSteps();
        if (index >= steps.size()) {
            eventSequenceRunning = false;
            duelOpponentSlot = -1;
            releaseActionLocks();
            if (onComplete != null) onComplete.run();
            return;
        }

        PossessionSequence.Step step = steps.get(index);
        if (stepListener != null) stepListener.onStep(step);
        setMatchPhase(visualPhase(step.getPhase()));
        applySequenceSectorTargets(sequence, step);
        duelOpponentSlot = step.getOpponentSlot();
        duelOpponentIsHome = !sequence.isHomeTeam();

        boolean decisivePhase = isDecisivePhase(step.getPhase());
        setDangerFocus(decisivePhase);
        // O ritmo do clube ainda diferencia as equipes, mas o último terço
        // recebe uma desaceleração editorial para criar expectativa.
        sequencePhaseSpeedMultiplier = decisivePhase ? 0.64f : 1f;

        final Runnable next = () -> playPossessionStep(
            sequence, event, index + 1, sequenceId, stepListener, onComplete
        );
        float actionSpeed = sequenceTempoMultiplier * sequencePhaseSpeedMultiplier;

        switch (step.getAction()) {
            case PASS:
                startPass(
                    validSlot(step.getFromSlot()),
                    validSlot(step.getToSlot()),
                    actionSpeed,
                    step.getVisualCue(),
                    next
                );
                break;
            case CARRY:
                startSequenceCarry(step, sequenceId, next);
                break;
            case SHOT:
                startShot(validSlot(step.getFromSlot()), step.getVisualCue(), sequence.getOutcome(),
                    isCloseRange(sequence.getXG()), next);
                break;
            case RESULT:
                scheduleSequenceBeat(sequenceId, 0.18f, next);
                break;
            case RECOVER:
            default:
                currentCarrierIndex = validSlot(step.getFromSlot());
                Vector2[] team = isHomeBallPossession ? homePlayers : awayPlayers;
                Vector2[] recoveryTargets = isHomeBallPossession ? homeTargets : awayTargets;
                ballPos.set(team[currentCarrierIndex]);
                ballState = BallState.CARRIED;
                boolean quickRecovery = step.getVisualCue()
                    == PossessionSequence.VisualCue.QUICK_RECOVERY;
                if (quickRecovery) {
                    float direction = isHomeBallPossession ? 1f : -1f;
                    recoveryTargets[currentCarrierIndex].x = MathUtils.clamp(
                        recoveryTargets[currentCarrierIndex].x + direction * .030f,
                        .06f,
                        .94f
                    );
                }
                scheduleSequenceBeat(sequenceId, quickRecovery ? .15f : .28f, next);
                break;
        }
    }

    private MatchPhase visualPhase(PossessionSequence.Phase phase) {
        if (phase == PossessionSequence.Phase.RECUPERACAO
            || phase == PossessionSequence.Phase.CONSTRUCAO) {
            return MatchPhase.CONSTRUCAO;
        }
        return MatchPhase.ATAQUE;
    }

    private boolean isDecisivePhase(PossessionSequence.Phase phase) {
        return phase == PossessionSequence.Phase.ULTIMO_TERCO
            || phase == PossessionSequence.Phase.CRIACAO
            || phase == PossessionSequence.Phase.FINALIZACAO
            || phase == PossessionSequence.Phase.RESULTADO;
    }

    /**
     * Converte a grade 3x3 resolvida pelo motor em pontos-guia. Os atletas
     * continuam se movendo organicamente, mas o portador, o recebedor e o
     * marcador representam exatamente as zonas registradas na posse.
     */
    private void applySequenceSectorTargets(
        PossessionSequence sequence,
        PossessionSequence.Step step
    ) {
        boolean homeAttacking = sequence.isHomeTeam();
        Vector2[] attackingTargets = homeAttacking ? homeTargets : awayTargets;
        int fromSlot = validSlot(step.getFromSlot());
        int toSlot = validSlot(step.getToSlot());
        Vector2 fromPoint = sectorPoint(step.getFromSector(), homeAttacking);
        Vector2 toPoint = sectorPoint(step.getToSector(), homeAttacking);

        if (fromSlot == toSlot) {
            moveTargetWithinFormationRadius(attackingTargets[fromSlot], toPoint, .115f);
        } else {
            moveTargetWithinFormationRadius(attackingTargets[fromSlot], fromPoint, .080f);
            moveTargetWithinFormationRadius(attackingTargets[toSlot], toPoint, .105f);
        }

        if (step.getOpponentSlot() >= 0) {
            Vector2[] defendingTargets = homeAttacking ? awayTargets : homeTargets;
            int opponentSlot = validSlot(step.getOpponentSlot());
            float defensiveOffset = homeAttacking ? .035f : -.035f;
            Vector2 duelPoint = new Vector2(
                MathUtils.clamp(toPoint.x + defensiveOffset, .06f, .94f),
                MathUtils.clamp(toPoint.y + (toPoint.y < .5f ? .035f : -.035f), .08f, .92f)
            );
            // O marcador aproxima e fecha o espaço, mas não abandona sua linha
            // para perseguir a bola por toda a zona visual.
            moveTargetWithinFormationRadius(defendingTargets[opponentSlot], duelPoint, .060f);
        }
    }

    private void moveTargetWithinFormationRadius(
        Vector2 formationTarget,
        Vector2 desiredPoint,
        float maximumDistance
    ) {
        float dx = desiredPoint.x - formationTarget.x;
        float dy = desiredPoint.y - formationTarget.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance <= .0001f) return;
        float appliedDistance = Math.min(maximumDistance, distance);
        formationTarget.add(dx / distance * appliedDistance, dy / distance * appliedDistance);
        formationTarget.x = MathUtils.clamp(formationTarget.x, .05f, .95f);
        formationTarget.y = MathUtils.clamp(formationTarget.y, .06f, .94f);
    }

    private Vector2 sectorPoint(FieldSector sector, boolean homeAttacking) {
        FieldSector safeSector = sector == null ? FieldSector.MID_CENTER : sector;
        float x;
        switch (safeSector.getLine()) {
            case DEFENSE: x = .22f; break;
            case ATTACK: x = .79f; break;
            case MIDFIELD:
            default: x = .50f; break;
        }
        if (!homeAttacking) x = 1f - x;

        float y;
        switch (safeSector.getLane()) {
            case LEFT: y = .16f; break;
            case RIGHT: y = .84f; break;
            case CENTER:
            default: y = .50f; break;
        }
        return new Vector2(x, y);
    }

    private void startSequenceCarry(
        PossessionSequence.Step step,
        int sequenceId,
        Runnable onComplete
    ) {
        int slot = validSlot(step.getFromSlot());
        currentCarrierIndex = slot;
        ballState = BallState.CARRIED;
        Vector2[] targets = isHomeBallPossession ? homeTargets : awayTargets;
        float direction = isHomeBallPossession ? 1f : -1f;
        PossessionSequence.VisualCue cue = step.getVisualCue();
        boolean overlap = cue == PossessionSequence.VisualCue.OVERLAP;
        boolean secondBall = cue == PossessionSequence.VisualCue.SECOND_BALL;
        float advance = overlap ? .078f : secondBall ? .040f : .055f;
        targets[slot].x = MathUtils.clamp(
            targets[slot].x + direction * advance, .06f, .94f
        );
        if (overlap) {
            float touchline = step.getToSector().getLane() == FieldSector.Lane.LEFT ? .10f : .90f;
            targets[slot].y = MathUtils.lerp(targets[slot].y, touchline, .38f);
        } else if (secondBall) {
            float looseBallSide = slot % 2 == 0 ? -.035f : .035f;
            targets[slot].y = MathUtils.clamp(targets[slot].y + looseBallSide, .10f, .90f);
        } else {
            float inside = step.getToSector().getLane() == FieldSector.Lane.CENTER
                ? .50f
                : step.getToSector().getLane() == FieldSector.Lane.LEFT ? .34f : .66f;
            targets[slot].y = MathUtils.lerp(targets[slot].y, inside, .34f);
        }
        scheduleSequenceBeat(sequenceId, overlap ? .58f : secondBall ? .66f : .48f, onComplete);
    }

    private void scheduleSequenceBeat(final int sequenceId, float baseDelay, final Runnable callback) {
        float delay = Math.max(
            0.08f,
            baseDelay / Math.max(
                0.25f,
                animationSpeed * sequenceTempoMultiplier * sequencePhaseSpeedMultiplier
            )
        );
        addAction(Actions.sequence(
            Actions.delay(delay),
            Actions.run(() -> {
                if (sequenceId == actionSequenceId && callback != null) callback.run();
            })
        ));
    }

    private int validSlot(int slot) {
        return Math.max(0, Math.min(10, slot));
    }

    public void onMatchEvent(MatchEvent event, Runnable onGoalNetHitCallback) {
        if (event == null) return;

        boolean isGoalEvent = "GOL".equals(event.type);

        /*
         * Um gol sempre tem prioridade visual: encerra uma animação menor
         * pendente para que a construção e a finalização do gol apareçam.
         */
        if (isGoalEvent) cancelCurrentActionSequence();
        // Não deixa uma nova narração cortar um passe, chute ou reinício ainda visível.
        else if (eventSequenceRunning || play != null || ballState != BallState.CARRIED) return;

        showActionVector = false;
        if (this.isHomeBallPossession != event.isHomeTeam) {
            this.isHomeBallPossession = event.isHomeTeam;
            this.currentCarrierIndex = MathUtils.random(6, 10);
            applyFormations();
        }

        if (isGoalEvent || "CHUTE".equals(event.type)) {
            setMatchPhase(MatchPhase.ATAQUE);
            eventSequenceRunning = true;
            int builder = MathUtils.random(5, 7), shooter = MathUtils.random(8, 10);
            bringBallTo(builder, () -> startPass(builder, shooter, 0.80f, () ->
                startShot(shooter, PossessionSequence.VisualCue.POWER_SHOT, isGoalEvent ? "gol" : "defesa do goleiro", false, () -> {
                    eventSequenceRunning = false;
                    if (onGoalNetHitCallback != null) onGoalNetHitCallback.run();
                })));
        }
        else if ("ROUBADA".equals(event.type) || "DESARME".equals(event.type) || "INTERCEPTACAO".equals(event.type)) {
            setMatchPhase(MatchPhase.CONSTRUCAO);
            triggerDisarmEvent();
        }
        else {
            setMatchPhase(MatchPhase.CONSTRUCAO);
            triggerSmartPass();
        }
    }

    private void cancelCurrentActionSequence() {
        actionSequenceId++;
        eventSequenceRunning = false;
        sequencePhaseSpeedMultiplier = 1f;
        duelOpponentSlot = -1;
        setDangerFocus(false);
        onPassCompletedCallback = null;
        releaseActionLocksWhenPassCompletes = false;
        releaseActionLocks();
        showActionVector = false;
        passProgress = 0f;
        ballState = BallState.CARRIED;
        play = null;
        landBall();
        hideIncident();
        for (float[] team : lifts) java.util.Arrays.fill(team, 0f);
    }

    /** Mantém passadores e finalizadores exatamente no ponto em que soltaram a bola. */
    private void lockActionPlayer(boolean home, int slot, Vector2 position) {
        int safeSlot = validSlot(slot);
        boolean[] locks = home ? homeActionLocks : awayActionLocks;
        Vector2[] positions = home ? homeActionLockPositions : awayActionLockPositions;
        locks[safeSlot] = true;
        positions[safeSlot].set(position);
    }

    private void restoreActionLockPositions() {
        for (int slot = 0; slot < 11; slot++) {
            if (homeActionLocks[slot]) {
                homePlayers[slot].set(homeActionLockPositions[slot]);
            }
            if (awayActionLocks[slot]) {
                awayPlayers[slot].set(awayActionLockPositions[slot]);
            }
        }
    }

    private void releaseActionLocks() {
        for (int slot = 0; slot < 11; slot++) {
            homeActionLocks[slot] = false;
            awayActionLocks[slot] = false;
        }
    }

    /** Do campo da simulação para a tela: no segundo tempo tudo aparece girado meia volta. */
    private float side(float coordinate) { return endsChanged ? 1f - coordinate : coordinate; }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        ensurePitch();
        // A aproximação e o tremor ficam dentro do quadro, sem invadir os painéis vizinhos.
        batch.flush();
        if (!clipBegin(getX(), getY(), getWidth(), getHeight())) return;
        drawField(batch, parentAlpha);
        batch.flush();
        clipEnd();
        if (dangerFocusAmount > 0.01f) {
            tint(batch, isHomeBallPossession ? colors[0].accent : colors[1].accent, dangerFocusAmount, parentAlpha);
            solid.draw(batch, getX() - 3f, getY() - 3f, getWidth() + 6f, 3f);
            solid.draw(batch, getX() - 3f, getY() + getHeight(), getWidth() + 6f, 3f);
            solid.draw(batch, getX() - 3f, getY(), 3f, getHeight());
            solid.draw(batch, getX() + getWidth(), getY(), 3f, getHeight());
        }
        batch.setColor(Color.WHITE);
    }

    private void drawField(Batch batch, float parentAlpha) {
        float shakeX = shakeIntensity > 0f ? MathUtils.random(-shakeIntensity, shakeIntensity) : 0f;
        float shakeY = shakeIntensity > 0f ? MathUtils.random(-shakeIntensity, shakeIntensity) : 0f;
        float scale = 1f + dangerFocusAmount * 0.18f;
        float fullWidth = getWidth() * scale, fullHeight = getHeight() * scale;
        float left = getX() + shakeX - (fullWidth - getWidth()) * side(camera.x);
        float bottom = getY() + shakeY - (fullHeight - getHeight()) * side(camera.y);

        // O campo ocupa a área interna; a margem guarda as redes e o recuo da linha lateral.
        float x = left + MARGIN_X * scale, y = bottom + MARGIN_Y * scale;
        float w = fullWidth - MARGIN_X * 2f * scale, h = fullHeight - MARGIN_Y * 2f * scale;
        float radius = MathUtils.clamp(Math.min(w, h) * 0.0235f, 9f, 17f);

        batch.setColor(1f, 1f, 1f, parentAlpha);
        batch.draw(pitch, left, bottom, fullWidth, fullHeight);
        drawPressureLight(batch, x, y, w, h, parentAlpha);

        float goalHeight = h * GOAL_HALF * 2f, goalDepth = MARGIN_X * scale * 0.72f;
        drawGoal(batch, x - goalDepth, y + (h - goalHeight) * 0.5f, goalDepth, goalHeight, y, h, false, parentAlpha);
        drawGoal(batch, x + w, y + (h - goalHeight) * 0.5f, goalDepth, goalHeight, y, h, true, parentAlpha);

        drawPlayPath(batch, x, y, w, h, radius, parentAlpha);
        if (isGoalFrozen) {
            for (int wave = 0; wave < 3; wave++) {
                float progress = (goalAnimationTimer * 0.9f + wave / 3f) % 1f;
                glow(batch, scoringAccent(), x + side(ballPos.x) * w, y + side(ballPos.y) * h, 30f + progress * 190f, 0.75f * (1f - progress), parentAlpha);
            }
        }
        for (Impact impact : impacts) {
            float progress = impact.age / IMPACT_TIME;
            if (progress >= 1f) continue;
            float impactX = x + side(impact.x) * w, impactY = y + side(impact.y) * h;
            glow(batch, impact.color, impactX, impactY, radius * (1.6f + progress * 2.6f), .8f * (1f - progress), parentAlpha);
            ring(batch, impact.color, impactX, impactY, radius * (1f + progress * 3.4f), 1f - progress, parentAlpha);
        }

        drawPlayers(batch, x, y, w, h, radius, parentAlpha);
        drawBall(batch, x, y, w, h, radius, parentAlpha);
        drawIncident(batch, x, y, w, h, radius, parentAlpha);
        drawNames(batch, x, y, w, h, radius, parentAlpha);
        drawAnnouncement(batch, getX(), getY(), getWidth(), getHeight(), parentAlpha);
    }

    private void ensurePitch() {
        int width = Math.max(64, Math.round(getWidth())), height = Math.max(64, Math.round(getHeight()));
        if (pitch != null && pitch.getWidth() == width && pitch.getHeight() == height) return;
        if (pitch != null) pitch.dispose();
        pitch = PitchArt.pitch(width, height, MARGIN_X, MARGIN_Y);
    }

    /** O lado que está sendo empurrado fica banhado pela cor de quem pressiona. */
    private void drawPressureLight(Batch batch, float x, float y, float w, float h, float parentAlpha) {
        float strength = Math.abs(displayedMomentum);
        if (strength < 0.08f) return;
        Color color = displayedMomentum > 0f ? colors[0].accent : colors[1].accent;
        float centerX = displayedMomentum > 0f != endsChanged ? x + w : x;
        float width = w * 0.55f;
        tint(batch, color, Math.min(0.42f, strength * 0.5f), parentAlpha);
        // Metade do clarão fica fora do campo; o recorte evita que ele cubra o painel.
        batch.flush();
        if (clipBegin(x, y, w, h)) {
            batch.draw(glow, centerX - width, y - h * 0.35f, width * 2f, h * 1.7f);
            batch.flush();
            clipEnd();
        }
    }

    private void drawGoal(Batch batch, float goalX, float goalY, float width, float height, float fieldY, float fieldHeight,
                          boolean right, float parentAlpha) {
        tint(batch, Color.BLACK, 0.28f, parentAlpha);
        solid.draw(batch, goalX, goalY, width, height);
        tint(batch, Color.WHITE, 0.30f, parentAlpha);
        for (float line = 0f; line <= height; line += 7f) solid.draw(batch, goalX, goalY + line, width, 0.8f);
        float bulge = netTimer < NET_TIME && right == (netRight != endsChanged)
            ? (1f - netTimer / NET_TIME) * MathUtils.cos(netTimer * 13f) * width * .55f : 0f;
        if (bulge == 0f) {
            for (float line = 0f; line <= width; line += 5f) solid.draw(batch, goalX + line, goalY, 0.8f, height);
        } else {
            // A malha estufa em volta do ponto em que a bola entrou.
            tint(batch, Color.WHITE, 0.75f, parentAlpha);
            float hitY = fieldY + side(netY) * fieldHeight;
            for (float line = 0f; line <= width; line += 5f) {
                float depth = right ? line / width : 1f - line / width;
                for (float segment = 0f; segment < height; segment += 4f) {
                    float away = (goalY + segment + 2f - hitY) / (height * .24f);
                    float push = bulge * depth * (float) Math.exp(-away * away);
                    solid.draw(batch, goalX + line + (right ? push : -push), goalY + segment, 1.2f, Math.min(4f, height - segment));
                }
            }
        }
        tint(batch, Color.WHITE, 0.95f, parentAlpha);
        solid.draw(batch, goalX, goalY - 2f, width, 2.6f);
        solid.draw(batch, goalX, goalY + height, width, 2.6f);
    }

    /** Pontilhado do passe em curso e cauda luminosa do chute. */
    private void drawPlayPath(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        if (isGoalFrozen || ballState == BallState.CARRIED && !flying) return;
        Color color = isHomeBallPossession ? colors[0].accent : colors[1].accent;
        boolean shot = flyingShot || showActionVector;
        int dots = shot ? 34 : 26;
        for (int dot = 0; dot <= dots; dot++) {
            boolean travelled = dot / (float) dots <= passProgress;
            // O chute só deixa rastro: mostrar o alvo entregaria o desfecho.
            if (shot && !travelled) break;
            evaluateTrajectory(dot / (float) dots, curveSampleA);
            glow(batch, shot ? COLOR_HIGHLIGHT : color, x + side(curveSampleA.x) * w, y + side(curveSampleA.y) * h,
                shot ? 7f : 5f, travelled ? 0.95f : 0.45f, parentAlpha);
        }
        if (shot) return;
        ring(batch, Color.WHITE, x + side(passTargetPos.x) * w, y + side(passTargetPos.y) * h,
            radius * (1.35f + 0.18f * MathUtils.sin(organicTimer * 9f)), 0.85f, parentAlpha);
    }

    private void drawPlayers(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        for (int slot = 0; slot < 11; slot++) {
            shadow(batch, x + side(homePlayers[slot].x) * w, y + side(homePlayers[slot].y) * h, radius, parentAlpha);
            shadow(batch, x + side(awayPlayers[slot].x) * w, y + side(awayPlayers[slot].y) * h, radius, parentAlpha);
        }
        Vector2 carrier = carrierPosition();
        float carrierX = x + side(carrier.x) * w, carrierY = y + side(carrier.y) * h;
        glow(batch, COLOR_HIGHLIGHT, carrierX, carrierY, radius * 2.6f, 0.75f, parentAlpha);

        for (int slot = 0; slot < 11; slot++) {
            drawPlayer(batch, homeClub, true, slot, homePlayers[slot], slot == 0 ? keepers[0] : colors[0].shirt,
                slot == 0 ? StyleFactory.SURFACE_DEEP : colors[0].trim, x, y, w, h, radius, parentAlpha);
        }
        for (int slot = 0; slot < 11; slot++) {
            drawPlayer(batch, awayClub, false, slot, awayPlayers[slot], slot == 0 ? keepers[1] : colors[1].shirt,
                slot == 0 ? StyleFactory.SURFACE_DEEP : colors[1].trim, x, y, w, h, radius, parentAlpha);
        }
        if (duelOpponentSlot >= 0) {
            Vector2 rival = (duelOpponentIsHome ? homePlayers : awayPlayers)[validSlot(duelOpponentSlot)];
            ring(batch, StyleFactory.WARNING, x + side(rival.x) * w, y + side(rival.y) * h,
                radius * 1.6f + MathUtils.sin(organicTimer * 6f) * 1.5f, 0.95f, parentAlpha);
        }
        ring(batch, COLOR_HIGHLIGHT, carrierX, carrierY, radius * 1.55f + MathUtils.sin(organicTimer * 5f) * 1.5f, 1f, parentAlpha);
    }

    private void drawPlayer(Batch batch, Club club, boolean home, int slot, Vector2 position, Color shirt, Color trim,
                            float x, float y, float w, float h, float radius, float parentAlpha) {
        boolean sentOff = slot == sentOffSlot && home == sentOffHome;
        // Vaga vazia é expulsão ou lesão sem reposição: o time joga com um a menos à vista.
        if (!sentOff && !isAvailable(home, slot)) return;
        float alpha = sentOff ? parentAlpha * sentOffAlpha : parentAlpha;
        float lift = lifts[home ? 0 : 1][slot];
        float centerX = x + side(position.x) * w, centerY = y + side(position.y) * h + lift * radius * .62f;
        float size = radius * (1f + lift * .13f);
        // Aro externo claro separa camisas escuras do gramado; o interno traz o detalhe do uniforme.
        Color rim = ClubColors.luminance(shirt) > 0.62f ? StyleFactory.SURFACE_DEEP : Color.WHITE;
        if (slot == fallenSlot && home == fallenHome) {
            // Caído no gramado: o corpo deita e o número some.
            body(batch, plainDisc, rim, centerX, centerY, size * 1.62f, size * .86f, alpha);
            body(batch, plainDisc, trim, centerX, centerY, size * 1.48f, size * .74f, alpha);
            body(batch, shadedDisc, shirt, centerX, centerY, size * 1.26f, size * .58f, alpha);
            return;
        }
        disc(batch, plainDisc, rim, centerX, centerY, size * 1.16f, alpha);
        disc(batch, plainDisc, trim, centerX, centerY, size * 1.04f, alpha);
        disc(batch, shadedDisc, shirt, centerX, centerY, size * 0.86f, alpha);
        int number = sentOff && sentOffNumber > 0 ? sentOffNumber : squadNumberForSlot(club, slot);
        text(batch, Integer.toString(number), centerX, centerY, size * 0.92f, ClubColors.textOn(shirt), alpha);
    }

    private static void body(Batch batch, Texture texture, Color color, float x, float y, float halfWidth, float halfHeight, float alpha) {
        tint(batch, color, 1f, alpha);
        batch.draw(texture, x - halfWidth, y - halfHeight, halfWidth * 2f, halfHeight * 2f);
    }

    /** Árbitro no local da falta e o cartão erguido sobre quem a cometeu. */
    private void drawIncident(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        if (refereeVisible) {
            float centerX = x + side(refereePos.x) * w, centerY = y + side(refereePos.y) * h;
            shadow(batch, centerX, centerY, radius * .8f, parentAlpha);
            disc(batch, plainDisc, StyleFactory.SOFT_YELLOW, centerX, centerY, radius * .88f, parentAlpha);
            disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, centerX, centerY, radius * .70f, parentAlpha);
        }
        if (cardSlot < 0) return;
        Vector2 player = team(cardHome)[validSlot(cardSlot)];
        float pop = Interpolation.swingOut.apply(MathUtils.clamp(incidentAge / .25f, 0f, 1f));
        float width = radius * 1.15f * pop, height = radius * 1.65f * pop;
        float left = x + side(player.x) * w - width * .5f, bottom = y + side(player.y) * h + radius * 1.5f;
        tint(batch, StyleFactory.SURFACE_DEEP, .9f, parentAlpha);
        solid.draw(batch, left - 2f, bottom - 2f, width + 4f, height + 4f);
        tint(batch, cardRed ? StyleFactory.DANGER : StyleFactory.SOFT_YELLOW, 1f, parentAlpha);
        solid.draw(batch, left, bottom, width, height);
    }

    private void drawBall(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        float ballX = x + side(ballPos.x) * w, ballY = y + side(ballPos.y) * h, lift = ballHeight * radius * .85f;
        for (int age = TRAIL - 1; age > 0; age--) {
            int index = Math.floorMod(trailHead - age, TRAIL);
            float fade = 1f - age / (float) TRAIL;
            glow(batch, flyingShot ? COLOR_HIGHLIGHT : Color.WHITE,
                x + side(trailX[index]) * w, y + side(trailY[index]) * h, radius * (0.35f + 0.5f * fade), 0.55f * fade, parentAlpha);
        }
        // A sombra fica no gramado; a distância até ela mostra a altura.
        shadow(batch, ballX + lift * 0.25f, ballY, radius * (0.5f + ballHeight * .05f), parentAlpha);
        float size = radius * (isGoalFrozen ? 0.68f : 0.52f) * (1f + ballHeight * .14f);
        disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, ballX, ballY + lift, size * 1.22f, parentAlpha);
        disc(batch, shadedDisc, Color.WHITE, ballX, ballY + lift, size, parentAlpha);
        disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, ballX, ballY + lift, size * 0.34f, parentAlpha);
    }

    /** Só quem está com a bola e quem o enfrenta ganham nome: o resto do campo fica limpo. */
    private void drawNames(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        if (duelOpponentSlot >= 0 && dangerFocusAmount > 0.3f) {
            int slot = validSlot(duelOpponentSlot);
            Vector2 rival = (duelOpponentIsHome ? homePlayers : awayPlayers)[slot];
            drawName(batch, duelOpponentIsHome ? homeClub : awayClub, slot, duelOpponentIsHome ? 0 : 1,
                x + side(rival.x) * w, y + side(rival.y) * h - radius * 2.2f, radius, 0.8f * parentAlpha);
        }
        Vector2 carrier = carrierPosition();
        drawName(batch, isHomeBallPossession ? homeClub : awayClub, currentCarrierIndex, isHomeBallPossession ? 0 : 1,
            x + side(carrier.x) * w, y + side(carrier.y) * h + radius * 2.3f, radius, parentAlpha);
    }

    private void drawName(Batch batch, Club club, int slot, int side, float centerX, float centerY, float radius, float alpha) {
        io.github.some_example_name.model.Player player = club == null || club.getTacticsMap() == null
            ? null : club.getTacticsMap().get(slot);
        if (player == null || player.getName() == null) return;
        String name = shortName(player.getName());
        float height = radius * 1.45f;
        float width = measure(name, radius * 0.86f) + 16f;
        tint(batch, StyleFactory.SURFACE_DEEP, 0.86f, alpha);
        solid.draw(batch, centerX - width * 0.5f, centerY - height * 0.5f, width, height);
        tint(batch, colors[side].accent, 1f, alpha);
        solid.draw(batch, centerX - width * 0.5f, centerY - height * 0.5f, 4f, height);
        text(batch, name, centerX + 2f, centerY, radius * 0.86f, Color.WHITE, alpha);
    }

    static String shortName(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String last = parts[parts.length - 1];
        // "Neto", "Júnior" e partículas não identificam ninguém sozinhos.
        if (parts.length > 1 && (last.length() <= 3 || last.matches("(?i)j[uú]nior|neto|filho|silva|santos")))
            return parts[parts.length - 2].length() <= 3 ? fullName.trim() : parts[parts.length - 2] + " " + last;
        return last;
    }

    private void drawAnnouncement(Batch batch, float left, float bottom, float width, float height, float parentAlpha) {
        if (announcement == null || announcementAge > ANNOUNCEMENT_TIME) return;
        float enter = Interpolation.swingOut.apply(MathUtils.clamp(announcementAge / 0.22f, 0f, 1f));
        float alpha = MathUtils.clamp((ANNOUNCEMENT_TIME - announcementAge) / 0.35f, 0f, 1f) * parentAlpha;
        // Longe da bola: a faixa comenta o lance sem tapar o desfecho.
        float bandHeight = height * 0.15f * enter, centerY = bottom + height * (announcementBelow ? 0.13f : 0.81f);
        tint(batch, StyleFactory.SURFACE_DEEP, 0.80f, alpha);
        solid.draw(batch, left, centerY - bandHeight * 0.5f, width, bandHeight);
        tint(batch, announcementColor, 1f, alpha);
        solid.draw(batch, left, centerY + bandHeight * 0.5f - 3f, width, 3f);
        solid.draw(batch, left, centerY - bandHeight * 0.5f, width, 3f);
        text(batch, announcement, left + width * 0.5f, centerY, height * 0.075f * enter, announcementColor, alpha);
    }

    private Vector2 carrierPosition() { return (isHomeBallPossession ? homePlayers : awayPlayers)[currentCarrierIndex]; }

    private Color scoringAccent() { return ballPos.x > 0.5f ? colors[0].accent : colors[1].accent; }

    private static void tint(Batch batch, Color color, float alpha, float parentAlpha) {
        batch.setColor(color.r, color.g, color.b, alpha * parentAlpha);
    }

    private void glow(Batch batch, Color color, float x, float y, float radius, float alpha, float parentAlpha) {
        tint(batch, color, alpha, parentAlpha);
        batch.draw(glow, x - radius, y - radius, radius * 2f, radius * 2f);
    }

    private void shadow(Batch batch, float x, float y, float radius, float parentAlpha) {
        tint(batch, Color.BLACK, 0.65f, parentAlpha);
        batch.draw(glow, x - radius * 1.5f + 3f, y - radius * 1.45f - 4f, radius * 3f, radius * 2.7f);
    }

    private void ring(Batch batch, Color color, float x, float y, float radius, float alpha, float parentAlpha) {
        tint(batch, color, alpha, parentAlpha);
        batch.draw(ring, x - radius, y - radius, radius * 2f, radius * 2f);
    }

    private static void disc(Batch batch, Texture texture, Color color, float x, float y, float radius, float parentAlpha) {
        tint(batch, color, 1f, parentAlpha);
        batch.draw(texture, x - radius, y - radius, radius * 2f, radius * 2f);
    }

    /** height: altura das maiúsculas. A fonte é a do jogo, por isso a escala volta ao que era. */
    private void text(Batch batch, String value, float centerX, float centerY, float height, Color color, float alpha) {
        float scaleX = font.getData().scaleX, scaleY = font.getData().scaleY;
        font.getData().setScale(1f);
        font.getData().setScale(Math.max(0.01f, height / font.getCapHeight()));
        layout.setText(font, value);
        font.setColor(color.r, color.g, color.b, alpha);
        font.draw(batch, value, centerX - layout.width * 0.5f, centerY + layout.height * 0.5f);
        font.setColor(Color.WHITE);
        font.getData().setScale(scaleX, scaleY);
    }

    private float measure(String value, float height) {
        float scaleX = font.getData().scaleX, scaleY = font.getData().scaleY;
        font.getData().setScale(1f);
        font.getData().setScale(height / font.getCapHeight());
        layout.setText(font, value);
        font.getData().setScale(scaleX, scaleY);
        return layout.width;
    }

    /** Frase curta que atravessa o campo: ordem do banco, defesa, chute para fora. */
    void announce(String text, Color color) {
        if (audience != null) audience.announced(text, color);
        announcement = text;
        announcementColor = color;
        announcementAge = 0f;
        announcementBelow = side(ballPos.y) > .5f;
    }

    /** De -1 (visitante) a 1 (mandante); muda a luz do gramado. */
    void setMomentum(float momentum) { targetMomentum = momentum; }

    int squadNumberForSlot(Club team, int slot) {
        if (team != null && team.getTacticsMap() != null) {
            io.github.some_example_name.model.Player player = team.getTacticsMap().get(slot);
            if (player != null && player.getSquadNumber() >= 1) {
                return player.getSquadNumber();
            }
        }
        return slot + 1;
    }

    public void dispose() {
        if (pitch != null) pitch.dispose();
        plainDisc.dispose();
        shadedDisc.dispose();
        glow.dispose();
        ring.dispose();
    }
}
