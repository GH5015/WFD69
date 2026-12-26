package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
import io.github.some_example_name.world.PitchCast;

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

    /** Em cima cabem as placas e a primeira fila da torcida; embaixo, só o recuo da linha lateral. */
    static final float MARGIN_X = 26f, MARGIN_BOTTOM = 14f, MARGIN_TOP = 44f;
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
    private final PitchBall leather = new PitchBall();
    private final TextureRegion dot = new TextureRegion(plainDisc, 60, 60, 8, 8);
    private Texture pitch, crowd;
    /** Os atletas em miniatura; nulo ou sem quadro, o campo desenha as fichas. */
    private PitchMen men;
    private final Vector2[] homeSpeed = new Vector2[11], awaySpeed = new Vector2[11];
    private final Vector2 rolled = new Vector2(.5f, .5f), wish = new Vector2(), refereeSpot = new Vector2();
    /** 1 com a bola rolando à vontade, 0 quando o motor dita a jogada: aí ninguém sai do lugar combinado. */
    private float freedom = 1f;
    private int plannedReceiver = -1, celebrating, scorerSlot = -1;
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
            homeSpeed[i] = new Vector2();
            awaySpeed[i] = new Vector2();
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
            homeSpeed[i].setZero();
            awaySpeed[i].setZero();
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
        celebrating = home ? 1 : -1;
        this.scorerSlot = currentCarrierIndex;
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
    PitchPlay.Strike nextStrike(float horizon) {
        if (play != null) return play.nextStrike(horizon);
        if (eventSequenceRunning || ballState != BallState.CARRIED || timeUntilNextPass > horizon || timeUntilNextPass < .02f) return null;
        // quem vai passar já escolheu para quem: dá tempo de virar o corpo e armar a perna
        if (plannedReceiver < 0) plannedReceiver = chooseReceiver();
        Vector2 mate = team(isHomeBallPossession)[plannedReceiver];
        return new PitchPlay.Strike(timeUntilNextPass, isHomeBallPossession, currentCarrierIndex, false, mate.x, mate.y);
    }
    void setMen(PitchMen men) { this.men = men; }
    /** Raio da ficha sem a aproximação; é a medida de tudo que se desenha sobre o gramado. */
    float markRadius() { return MathUtils.clamp(Math.min(getWidth() - MARGIN_X * 2f, getHeight() - MARGIN_BOTTOM - MARGIN_TOP) * .0235f, 9f, 17f); }
    boolean isResting() { return animationPaused || held; }
    float pace() { return watchedTempo > 0f ? watchedTempo : animationSpeed * (play == null ? 1f : playTempo); }
    boolean isRefereeCalled() { return refereeVisible; }
    Vector2 refereeSpot() { return refereeSpot.set(refereePos); }
    Color shownCard() { return cardSlot < 0 || incidentAge > 2.6f ? null : cardRed ? StyleFactory.DANGER : StyleFactory.SOFT_YELLOW; }
    float sentOffAlpha() { return sentOffAlpha; }
    /** 1 com o mandante em festa, -1 com o visitante, 0 com a bola rolando. */
    int party() { return celebrating; }
    int scorer() { return scorerSlot; }
    boolean hasChangedEnds() { return endsChanged; }
    float ballHeight() { return ballHeight; }
    float lift(boolean home, int slot) { return lifts[home ? 0 : 1][slot]; }
    boolean isInWall(boolean home, int slot) { return wall[slot] && home == wallHome; }
    boolean isFallen(boolean home, int slot) { return slot == fallenSlot && home == fallenHome; }
    /** Fim do campo que o goleiro deste time defende no sentido da tela: -1 à esquerda, 1 à direita. */
    float guardedEnd(boolean home) { return home == endsChanged ? 1f : -1f; }

    // ---- gestos que duram pouco: carrinho, arremesso, tombo ----
    private final PitchCast.Mood[][] poses = new PitchCast.Mood[2][11];
    private final float[][] poseLeft = new float[2][11];
    void pose(boolean home, int slot, PitchCast.Mood mood, float seconds) {
        poses[home ? 0 : 1][validSlot(slot)] = mood;
        poseLeft[home ? 0 : 1][validSlot(slot)] = seconds;
    }
    PitchCast.Mood posed(boolean home, int slot) { return poseLeft[home ? 0 : 1][slot] > 0f ? poses[home ? 0 : 1][slot] : null; }
    private void agePoses(float step) { for (float[] team : poseLeft) for (int i = 0; i < team.length; i++) team[i] = Math.max(0f, team[i] - step); }

    // ---- comemoração combinada: como correm e o que fazem ao parar ----
    private int cheerRun = -1, cheerParty = -1, mateRun = -1, mateParty = -1;
    private PitchCast.Mood mateMood = PitchCast.Mood.CELEBRATE;
    void cheer(int run, int party, int matesRun, int matesParty, PitchCast.Mood matesMood) {
        cheerRun = run; cheerParty = party; mateRun = matesRun; mateParty = matesParty; mateMood = matesMood;
    }
    int cheerRun(int slot) { return slot == scorerSlot ? cheerRun : mateRun; }
    int cheerParty(int slot) { return slot == scorerSlot ? cheerParty : mateParty; }
    PitchCast.Mood cheerMood(int slot) { return slot == scorerSlot ? PitchCast.Mood.CELEBRATE : mateMood; }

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
        float width = getWidth() - MARGIN_X * 2f, height = getHeight() - MARGIN_BOTTOM - MARGIN_TOP;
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
        for (float[] team : poseLeft) java.util.Arrays.fill(team, 0f);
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
            for (int i = 0; i < 11; i++) { homeSpeed[i].set(homePlayers[i]); awaySpeed[i].set(awayPlayers[i]); }
            agePoses(step);
            actPlay(step);
            // sai do roteiro com o embalo que tinha, sem parar de repente
            for (int i = 0; i < 11; i++) {
                homeSpeed[i].sub(homePlayers[i]).scl(-1f / Math.max(.001f, step)).limit(.6f);
                awaySpeed[i].sub(awayPlayers[i]).scl(-1f / Math.max(.001f, step)).limit(.6f);
            }
            tape.record(this, step);
            return;
        }
        tape.record(this, delta * animationSpeed);

        float step = Math.min(delta * animationSpeed, .25f);
        agePoses(step);
        skill = Math.max(0f, skill - step);
        freedom = MathUtils.lerp(freedom, eventSequenceRunning ? 0f : 1f, Math.min(1f, step * 1.6f));
        moveTeam(true, step);
        moveTeam(false, step);

        float minDist = 0.038f;
        resolvePlayerCollisions(homePlayers, minDist);
        resolvePlayerCollisions(awayPlayers, minDist);
        resolveInterTeamCollisions(homePlayers, awayPlayers, minDist);
        restoreActionLockPositions();

        Vector2[] teamInPossession = isHomeBallPossession ? homePlayers : awayPlayers;
        Vector2 currentCarrierPos = teamInPossession[currentCarrierIndex];

        if (ballState == BallState.CARRIED) {
            ballAtFeet(currentCarrierPos);
            // Bola fora ou na rede fica onde parou até o reinício.
            boolean dead = eventSequenceRunning && (ballPos.x < 0f || ballPos.x > 1f);
            if (!dead) ballPos.lerp(wish, Math.min(1.0f, delta * 11f));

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

    /** Quanto o corpo demora para chegar ao lugar: arranca, embala e freia, em vez de sair já correndo. */
    private static final float EASE = 3.3f;

    /**
     * Cada um vai para o desenho tático corrigido pelo lance: o bloco desliza com a bola, o mais
     * próximo aperta quem a tem, outro cobre e os atacantes livres dão piques. Nada disso muda o
     * resultado, que já veio do motor; quem participa da jogada do motor não sai do lugar combinado.
     */
    private void moveTeam(boolean home, float step) {
        Vector2[] players = home ? homePlayers : awayPlayers, targets = home ? homeTargets : awayTargets, speed = home ? homeSpeed : awaySpeed;
        boolean[] locks = home ? homeActionLocks : awayActionLocks;
        boolean attacking = home == isHomeBallPossession;
        float way = home ? 1f : -1f, advance = 0f;
        if (currentPhase == MatchPhase.ATAQUE) advance = attacking ? .07f : -.06f;
        else if (currentPhase == MatchPhase.CONSTRUCAO) advance = attacking ? .04f : -.03f;

        Vector2 carrier = carrierPosition();
        int presser = -1, cover = -1;
        if (!attacking) {
            float nearest = Float.MAX_VALUE, next = Float.MAX_VALUE;
            for (int i = 1; i < 11; i++) {
                if (!isAvailable(home, i)) continue;
                float far = distance(players[i].x, players[i].y, carrier.x, carrier.y);
                if (far < nearest) { next = nearest; cover = presser; nearest = far; presser = i; }
                else if (far < next) { next = far; cover = i; }
            }
            if (nearest > .75f) presser = cover = -1; // longe demais: o time espera arrumado
        }

        for (int i = 0; i < 11; i++) {
            float waveX = MathUtils.sin(organicTimer * 1.1f + i * 1.7f) * .006f, waveY = MathUtils.cos(organicTimer * 1.3f + i * 1.3f) * .008f;
            // O goleiro fecha o ângulo: acompanha a bola sobre a linha.
            if (i == 0) { waveX = 0f; waveY = (ballPos.y - .5f) * .24f; }
            float x = targets[i].x + waveX + way * (advance + (!attacking && i >= 1 && i <= 4 ? -.03f : 0f)), y = targets[i].y + waveY;
            if (i > 0) {
                float slide = attacking ? freedom * .5f : 1f;
                y += (ballPos.y - y) * .17f * slide;
                x += (ballPos.x - .5f) * .08f * slide;
                if (i == presser) {
                    x = MathUtils.lerp(x, carrier.x - way * .024f, .82f);
                    y = MathUtils.lerp(y, carrier.y + (y > carrier.y ? .018f : -.018f), .82f);
                } else if (i == cover) {
                    x = MathUtils.lerp(x, carrier.x - way * .085f, .42f);
                    y = MathUtils.lerp(y, MathUtils.lerp(carrier.y, .5f, .35f), .42f);
                } else if (attacking) {
                    if (i == currentCarrierIndex) {
                        x += way * .045f * freedom;
                        // o corpo vai para um lado e, na caneta e no corte, sai pelo outro
                        if (skill > 0f) y += skillSide * (skillKind == 1 ? .055f : skillKind == 3 ? -.050f : .020f) * MathUtils.sin((1f - skill / SKILL) * MathUtils.PI);
                    }
                    else x += dash(home, i, way) * freedom;
                    if (i >= 8) y += (.5f - y) * .22f * freedom * Math.abs(dash(home, i, way)) / .06f;
                }
            }
            if (locks[i]) { speed[i].setZero(); continue; }
            wish.set(MathUtils.clamp(x, home ? .05f : .18f, home ? .85f : .95f), MathUtils.clamp(y, .05f, .95f));
            steer(players[i], speed[i], wish, step);
        }
    }

    /** Pique de quem está sem a bola: um de cada vez se oferece na frente e volta. */
    private float dash(boolean home, int slot, float way) {
        if (slot < 5) return 0f;
        float phase = organicTimer * .15f + slot * .381f + (home ? 0f : .5f), part = phase - MathUtils.floor(phase);
        return part > .42f ? 0f : way * (slot >= 8 ? .060f : .036f) * MathUtils.sin(MathUtils.PI * part / .42f);
    }

    /** Mola criticamente amortecida: não passa do ponto nem depende do tamanho do quadro. */
    private static void steer(Vector2 at, Vector2 speed, Vector2 to, float step) {
        if (step <= 0f) return;
        float k = EASE * step, fade = 1f / (1f + k + .48f * k * k + .235f * k * k * k);
        float dx = at.x - to.x, dy = at.y - to.y, tx = (speed.x + EASE * dx) * step, ty = (speed.y + EASE * dy) * step;
        speed.set((speed.x - EASE * tx) * fade, (speed.y - EASE * ty) * fade);
        at.set(to.x + (dx + tx) * fade, to.y + (dy + ty) * fade);
    }

    private static final float SKILL = .62f;
    private float skill, skillSide = 1f;
    private int skillKind;

    /** Ginga em cima do marcador; é só jeito de mostrar, quem ganha o duelo já veio decidido. */
    private void dribble() {
        if (!Motion.isEnabled()) return;
        skill = SKILL;
        skillKind = MathUtils.random(3);
        skillSide = MathUtils.randomSign();
    }

    /** Bola um palmo à frente de quem conduz, um toque de cada vez. */
    private void ballAtFeet(Vector2 carrier) {
        Vector2 speed = (isHomeBallPossession ? homeSpeed : awaySpeed)[currentCarrierIndex];
        float wide = aspect(), vx = speed.x * wide, vy = speed.y, fast = (float) Math.sqrt(vx * vx + vy * vy);
        float ahead = MathUtils.clamp(fast / .10f, 0f, 1f), nx = (isHomeBallPossession ? 1f : -1f) * (1f - ahead), ny = 0f;
        if (fast > .001f) { nx += vx / fast * ahead; ny += vy / fast * ahead; }
        float length = Math.max(.1f, (float) Math.sqrt(nx * nx + ny * ny));
        float touch = .021f + .016f * ahead * Math.abs(MathUtils.sin(organicTimer * 5.2f));
        wish.set(carrier.x + nx / length * touch / wide, carrier.y + ny / length * touch);
        if (skill <= 0f) return;
        // o drible: pedalada, corte, puxada com a sola ou caneta
        float in = 1f - skill / SKILL, arc = MathUtils.sin(in * MathUtils.PI), way = isHomeBallPossession ? 1f : -1f;
        switch (skillKind) {
            case 0: wish.y += skillSide * .016f * MathUtils.sin(in * MathUtils.PI2 * 1.5f); break;
            case 1: wish.y += skillSide * .040f * arc; break;
            case 2: wish.set(carrier.x - way * .020f * arc / wide * 2f, carrier.y + skillSide * .032f * arc); break;
            default: wish.x += way * .060f * arc / wide; break;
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
        // às vezes o bote é um carrinho, e às vezes quem perde a bola vai ao chão
        final boolean slide = Motion.isEnabled() && minDistance < .10f && MathUtils.randomBoolean(.45f);
        if (slide) pose(!isHomeBallPossession, winner, PitchCast.Mood.TACKLE, .60f);
        if (slide && MathUtils.randomBoolean(.5f)) pose(isHomeBallPossession, currentCarrierIndex, PitchCast.Mood.FALLEN, .75f);
        impact(carrierPos.x, carrierPos.y, StyleFactory.WARNING);
        switchPossession();
        currentCarrierIndex = winner;

        // Fila do próprio campo, e não um relógio à parte: respeita a pausa e o próximo lance.
        final int sequenceId = actionSequenceId;
        addAction(Actions.sequence(Actions.delay(slide ? .80f : .25f), Actions.run(() -> {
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

        int receiver = plannedReceiver >= 0 && plannedReceiver != currentCarrierIndex ? plannedReceiver : chooseReceiver();
        plannedReceiver = -1;
        startPass(currentCarrierIndex, receiver, 0.85f);
    }

    private int chooseReceiver() {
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
        return receiver;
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
        skill = 0f;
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
        plannedReceiver = -1;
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
        if (step.getOpponentSlot() >= 0 && !secondBall) dribble();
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
        celebrating = 0;
        plannedReceiver = -1;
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
    float side(float coordinate) { return endsChanged ? 1f - coordinate : coordinate; }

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
        float x = left + MARGIN_X * scale, y = bottom + MARGIN_BOTTOM * scale;
        float w = fullWidth - MARGIN_X * 2f * scale, h = fullHeight - (MARGIN_BOTTOM + MARGIN_TOP) * scale;
        float radius = markRadius() * scale;
        boolean alive = isAlive();

        batch.setColor(1f, 1f, 1f, parentAlpha);
        batch.draw(pitch, left, bottom, fullWidth, fullHeight);
        drawPressureLight(batch, x, y, w, h, parentAlpha);
        drawSurround(batch, left, fullWidth, y + h, bottom, scale, parentAlpha);
        if (alive) men.drawShade(batch, left, bottom, fullWidth, fullHeight, parentAlpha);

        for (int end = 0; end < 2; end++) drawNet(batch, x, y, w, h, scale, radius, end == 1, parentAlpha);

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

        if (alive) drawMen(batch, left, bottom, fullWidth, fullHeight, x, y, w, h, radius, parentAlpha);
        else drawPlayers(batch, x, y, w, h, radius, parentAlpha);
        for (int end = 0; end < 2; end++) drawFrame(batch, x, y, w, h, radius, end == 1, parentAlpha);
        drawBall(batch, x, y, w, h, radius, parentAlpha);
        drawIncident(batch, x, y, w, h, radius, parentAlpha);
        drawNames(batch, x, y, w, h, radius, parentAlpha);
        drawAnnouncement(batch, getX(), getY(), getWidth(), getHeight(), parentAlpha);
    }

    private void ensurePitch() {
        int width = Math.max(64, Math.round(getWidth())), height = Math.max(64, Math.round(getHeight()));
        float screen = getStage() == null ? 1f : getStage().getViewport().getScreenWidth() / Math.max(1f, getStage().getWidth());
        float scale = MathUtils.clamp(screen, 1f, 1.6f);
        if (pitch != null && pitch.getWidth() == Math.round(width * scale) && pitch.getHeight() == Math.round(height * scale)) return;
        if (pitch != null) pitch.dispose();
        if (crowd != null) crowd.dispose();
        pitch = PitchArt.pitch(width, height, scale, MARGIN_X, MARGIN_BOTTOM, MARGIN_TOP);
        crowd = PitchArt.crowd(Math.min(1400, width), Math.round(MARGIN_TOP - STAND), colors[0].shirt, colors[0].trim);
    }

    private boolean isAlive() { return men != null && men.isReady(); }

    /** Distância da linha lateral de cima até as placas e até a torcida. */
    private static final float BOARDS = 14f, BOARD = 11f, STAND = BOARDS + BOARD;
    private static final String[] ADS = {"CAFÉ MARUJO", "VELARDI MOTORI", "WFL", "ALCAZABA SEGUROS", "ARPOADOR MATE", "DUNAVOLT", "WORLD FOOTBALL LEAGUE"};
    private static final Color[] AD_COLORS = {Color.valueOf("E9E4D4"), Color.valueOf("A8262B"), Color.valueOf("14406E"), Color.valueOf("E0A92E"), Color.valueOf("1F2328"), Color.valueOf("1D6B45"), Color.valueOf("23519A")};

    /** Torcida e placas do lado de lá; do lado de cá só o dorso das placas. */
    private void drawSurround(Batch batch, float left, float width, float line, float bottom, float scale, float parentAlpha) {
        float stand = line + STAND * scale, tall = (MARGIN_TOP - STAND) * scale, fever = isGoalFrozen || celebrating != 0 ? 1f : dangerFocusAmount * .45f;
        int slices = 36;
        batch.setColor(1f, 1f, 1f, parentAlpha);
        for (int i = 0; i < slices; i++) { // a onda passa pela arquibancada, cada bloco no seu tempo
            float hop = fever * Math.abs(MathUtils.sin(organicTimer * 5f + goalAnimationTimer * 7f + i * 1.9f)) * 2.6f * scale;
            batch.draw(crowd, left + width * i / slices, stand - 2f * scale + hop, width / slices, tall + 2f * scale, i / (float) slices, 1f, (i + 1f) / slices, 0f);
        }
        tint(batch, Color.BLACK, .34f, parentAlpha);
        batch.draw(dot, left, line + (BOARDS - 3f) * scale, width, 3f * scale);
        float each = width / 9f;
        for (int i = 0; i < 9; i++) {
            int ad = (i * 3 + 1) % ADS.length;
            Color paper = AD_COLORS[ad];
            float x = left + each * i, y = line + BOARDS * scale;
            tint(batch, paper, 1f, parentAlpha);
            batch.draw(dot, x + .8f * scale, y, each - 1.6f * scale, BOARD * scale);
            tint(batch, Color.WHITE, .30f, parentAlpha);
            batch.draw(dot, x + .8f * scale, y + (BOARD - 1.4f) * scale, each - 1.6f * scale, 1.4f * scale);
            text(batch, ADS[ad], x + each * .5f, y + BOARD * .47f * scale, 5.6f * scale, ClubColors.textOn(paper), .92f * parentAlpha);
        }
        tint(batch, Color.valueOf("20262A"), 1f, parentAlpha);
        batch.draw(dot, left, bottom, width, 4f * scale);
        tint(batch, Color.WHITE, .22f, parentAlpha);
        batch.draw(dot, left, bottom + 4f * scale, width, 1f * scale);
    }

    private void stroke(Batch batch, float x1, float y1, float x2, float y2, float thick) {
        float dx = x2 - x1, dy = y2 - y1, length = (float) Math.sqrt(dx * dx + dy * dy);
        batch.draw(dot, x1, y1 - thick * .5f, 0f, thick * .5f, length, thick, 1f, 1f, MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees);
    }

    /** Altura da trave na tela: a vista é inclinada, então o que está no alto sobe no desenho. */
    private static float barHeight(float radius) { return PitchMen.rise(radius, 2.44f); }

    /** Rede em perfil: desce do travessão até a barra de trás; estufa em volta do ponto em que a bola entrou. */
    private void drawNet(Batch batch, float x, float y, float w, float h, float scale, float radius, boolean right, float parentAlpha) {
        float way = right ? 1f : -1f, line = right ? x + w : x, half = h * GOAL_HALF, middle = y + h * .5f, deep = MARGIN_X * scale * .78f, high = barHeight(radius);
        float bulge = netTimer < NET_TIME && right == (netRight != endsChanged) ? (1f - netTimer / NET_TIME) * (.55f + .45f * MathUtils.cos(netTimer * 13f)) : 0f;
        float hit = y + side(netY) * h;
        tint(batch, Color.BLACK, .26f, parentAlpha);
        batch.draw(dot, right ? line : line - deep, middle - half, deep, half * 2f);
        tint(batch, Color.WHITE, .34f + .30f * bulge, parentAlpha);
        int cords = 15, rungs = 7;
        for (int i = 0; i <= cords; i++) {
            float at = middle - half + 2f * half * i / cords, push = bulge * swell(at - hit, half);
            for (int k = 0; k < rungs; k++) {
                netPoint(k / (float) rungs, deep, high, push, wish);
                float ax = line + way * wish.x, ay = at + wish.y;
                netPoint((k + 1f) / rungs, deep, high, push, wish);
                stroke(batch, ax, ay, line + way * wish.x, at + wish.y, .9f * scale);
            }
        }
        for (int k = 1; k <= rungs; k++) for (int i = 0; i < cords; i++) {
            float a = middle - half + 2f * half * i / cords, b = middle - half + 2f * half * (i + 1f) / cords;
            netPoint(k / (float) rungs, deep, high, bulge * swell(a - hit, half), wish);
            float ax = line + way * wish.x, ay = a + wish.y;
            netPoint(k / (float) rungs, deep, high, bulge * swell(b - hit, half), wish);
            stroke(batch, ax, ay, line + way * wish.x, b + wish.y, .9f * scale);
        }
        tint(batch, Color.valueOf("AEB4B8"), .9f, parentAlpha);
        stroke(batch, line + way * deep, middle - half, line + way * deep, middle + half, 1.6f * scale);
        tint(batch, Color.WHITE, 1f, parentAlpha);
        stroke(batch, line, middle + half, line, middle + half + high, 2.8f * scale); // a trave de lá fica atrás dos jogadores
        for (int end = 0; end < 2; end++) flag(batch, line, y + h * end, scale, radius, end, parentAlpha);
    }

    private static float swell(float away, float half) { float d = away / (half * .42f); return (float) Math.exp(-d * d); }

    /** Um ponto do perfil da rede: 0 no travessão, 1 no chão atrás do gol. */
    private static void netPoint(float share, float deep, float high, float push, Vector2 out) {
        float shelf = .30f;
        if (share < shelf) out.set(deep * .45f * share / shelf, high * (1f - .05f * share / shelf));
        else {
            float down = (share - shelf) / (1f - shelf);
            out.set(deep * (.45f + .55f * down), high * .95f * (1f - down));
        }
        out.x += push * deep * .62f * MathUtils.sin(MathUtils.PI * share);
    }

    /** Travessão e a trave de cá, por cima de quem está dentro do gol. */
    private void drawFrame(Batch batch, float x, float y, float w, float h, float radius, boolean right, float parentAlpha) {
        float line = right ? x + w : x, half = h * GOAL_HALF, middle = y + h * .5f, high = barHeight(radius), thick = radius * .27f;
        tint(batch, Color.BLACK, .30f, parentAlpha);
        stroke(batch, line + 1.2f, middle - half, line + 1.2f, middle - half + high, thick);
        tint(batch, Color.WHITE, 1f, parentAlpha);
        stroke(batch, line, middle - half, line, middle - half + high, thick);
        stroke(batch, line, middle - half + high - thick * .3f, line, middle + half + high + thick * .3f, thick);
    }

    /** Bandeirinha de escanteio: haste em pé e um pano que treme. */
    private void flag(Batch batch, float x, float y, float scale, float radius, int end, float parentAlpha) {
        float high = PitchMen.rise(radius, 1.5f), wave = MathUtils.sin(organicTimer * 6f + x * .1f + end) * 1.6f * scale;
        tint(batch, Color.BLACK, .30f, parentAlpha);
        stroke(batch, x, y, x + high * .55f, y - high * .22f, 1.4f * scale);
        tint(batch, Color.valueOf("ECE7D8"), 1f, parentAlpha);
        stroke(batch, x, y, x, y + high, 1.5f * scale);
        tint(batch, colors[0].accent, 1f, parentAlpha);
        for (int i = 0; i < 4; i++) stroke(batch, x, y + high - (1.2f + i * 1.7f) * scale, x + (8.5f - i * .4f) * scale, y + high - (1.2f + i * 1.7f) * scale + wave * .8f, 2f * scale);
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
                shot ? 6f : 4.5f, travelled ? shot ? .75f : .55f : .34f, parentAlpha);
        }
        if (shot) return;
        hoop(batch, Color.WHITE, x + side(passTargetPos.x) * w, y + side(passTargetPos.y) * h,
            radius * (1.35f + 0.18f * MathUtils.sin(organicTimer * 9f)), .60f, parentAlpha);
    }

    /** Aro pintado no gramado; com os atletas em pé ele acompanha a inclinação da vista. */
    private void hoop(Batch batch, Color color, float x, float y, float radius, float alpha, float parentAlpha) {
        tint(batch, color, alpha, parentAlpha);
        float tall = radius * (isAlive() ? io.github.some_example_name.world.PitchMiniature.DEPTH : 1f);
        batch.draw(ring, x - radius, y - tall, radius * 2f, tall * 2f);
    }

    /** Atletas de corpo inteiro; o número vai numa placa aos pés de cada um, com a cor da camisa. */
    private void drawMen(Batch batch, float left, float bottom, float fullWidth, float fullHeight, float x, float y, float w, float h, float radius, float parentAlpha) {
        Vector2 carrier = carrierPosition();
        if (celebrating == 0) {
            float carrierX = x + side(carrier.x) * w, carrierY = y + side(carrier.y) * h;
            glow(batch, COLOR_HIGHLIGHT, carrierX, carrierY, radius * 2.1f, .34f, parentAlpha);
            hoop(batch, COLOR_HIGHLIGHT, carrierX, carrierY, radius * 1.45f + MathUtils.sin(organicTimer * 5f), .95f, parentAlpha);
        }
        if (duelOpponentSlot >= 0) {
            Vector2 rival = team(duelOpponentIsHome)[validSlot(duelOpponentSlot)];
            hoop(batch, StyleFactory.WARNING, x + side(rival.x) * w, y + side(rival.y) * h, radius * 1.4f + MathUtils.sin(organicTimer * 6f), .9f, parentAlpha);
        }
        men.draw(batch, left, bottom, fullWidth, fullHeight, parentAlpha);
        for (int team = 0; team < 2; team++) for (int slot = 0; slot < 11; slot++) {
            boolean home = team == 0, sentOff = slot == sentOffSlot && home == sentOffHome;
            if (!sentOff && !isAvailable(home, slot)) continue;
            Vector2 at = team(home)[slot];
            Color shirt = slot == 0 ? keepers[team] : colors[team].shirt;
            men.drift(home, slot, wish).scl(fullWidth / getWidth());
            float alpha = parentAlpha * (sentOff ? sentOffAlpha : 1f), centerX = x + side(at.x) * w + wish.x, centerY = y + side(at.y) * h + wish.y - radius * .98f, size = radius * .70f;
            Color rim = ClubColors.luminance(shirt) > .62f ? StyleFactory.SURFACE_DEEP : Color.WHITE;
            body(batch, plainDisc, rim, centerX, centerY, size * 1.18f, size * 1.02f, .88f * alpha);
            body(batch, plainDisc, shirt, centerX, centerY, size * 1.02f, size * .87f, alpha);
            int number = sentOff && sentOffNumber > 0 ? sentOffNumber : squadNumberForSlot(home ? homeClub : awayClub, slot);
            text(batch, Integer.toString(number), centerX, centerY, size * .98f, ClubColors.textOn(shirt), alpha);
        }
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
        if (refereeVisible && !isAlive()) {
            float centerX = x + side(refereePos.x) * w, centerY = y + side(refereePos.y) * h;
            shadow(batch, centerX, centerY, radius * .8f, parentAlpha);
            disc(batch, plainDisc, StyleFactory.SOFT_YELLOW, centerX, centerY, radius * .88f, parentAlpha);
            disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, centerX, centerY, radius * .70f, parentAlpha);
        }
        if (cardSlot < 0) return;
        Vector2 player = team(cardHome)[validSlot(cardSlot)];
        float pop = Interpolation.swingOut.apply(MathUtils.clamp(incidentAge / .25f, 0f, 1f));
        float width = radius * 1.15f * pop, height = radius * 1.65f * pop;
        float left = x + side(player.x) * w - width * .5f, bottom = y + side(player.y) * h + (isAlive() ? PitchMen.rise(radius, 2.1f) : radius * 1.5f);
        tint(batch, StyleFactory.SURFACE_DEEP, .9f, parentAlpha);
        solid.draw(batch, left - 2f, bottom - 2f, width + 4f, height + 4f);
        tint(batch, cardRed ? StyleFactory.DANGER : StyleFactory.SOFT_YELLOW, 1f, parentAlpha);
        solid.draw(batch, left, bottom, width, height);
    }

    private void drawBall(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        float ballX = x + side(ballPos.x) * w, ballY = y + side(ballPos.y) * h;
        float lift = isAlive() ? PitchMen.rise(radius, ballHeight * .94f) : ballHeight * radius * .85f;
        float size = radius * (isGoalFrozen ? .62f : .47f) * (1f + ballHeight * .10f);
        for (int age = TRAIL - 1; age > 0; age--) {
            int index = Math.floorMod(trailHead - age, TRAIL);
            float fade = 1f - age / (float) TRAIL;
            // o rastro acompanha a altura de agora: a bola alta não deixa risco no chão
            glow(batch, flyingShot ? COLOR_HIGHLIGHT : Color.WHITE,
                x + side(trailX[index]) * w, y + side(trailY[index]) * h + lift * fade, radius * (.30f + .35f * fade), (flyingShot ? .50f : .26f) * fade, parentAlpha);
        }
        // A sombra fica no gramado; a distância até ela mostra a altura.
        shadow(batch, ballX + lift * .25f, ballY + 3f, radius * (.40f + ballHeight * .05f), parentAlpha * MathUtils.clamp(1f - ballHeight * .12f, .35f, 1f));
        if (!isResting()) leather.roll((side(ballPos.x) - side(rolled.x)) * w / size, (side(ballPos.y) - side(rolled.y)) * h / size);
        rolled.set(ballPos);
        disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, ballX, ballY + lift + size * .55f, size * 1.16f, .55f * parentAlpha);
        batch.setColor(1f, 1f, 1f, parentAlpha);
        batch.draw(leather.texture(), ballX - size, ballY + lift - size * .45f, size * 2f, size * 2f);
    }

    /** Só quem está com a bola e quem o enfrenta ganham nome: o resto do campo fica limpo. */
    private void drawNames(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        if (duelOpponentSlot >= 0 && dangerFocusAmount > 0.3f) {
            int slot = validSlot(duelOpponentSlot);
            Vector2 rival = (duelOpponentIsHome ? homePlayers : awayPlayers)[slot];
            drawName(batch, duelOpponentIsHome ? homeClub : awayClub, slot, duelOpponentIsHome ? 0 : 1,
                x + side(rival.x) * w, y + side(rival.y) * h - radius * 2.7f, radius, 0.8f * parentAlpha);
        }
        Vector2 carrier = carrierPosition();
        drawName(batch, isHomeBallPossession ? homeClub : awayClub, currentCarrierIndex, isHomeBallPossession ? 0 : 1,
            x + side(carrier.x) * w, y + side(carrier.y) * h + (isAlive() ? PitchMen.rise(radius, 2.15f) + radius * .75f : radius * 2.3f), radius, parentAlpha);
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
        if (crowd != null) crowd.dispose();
        leather.dispose();
        plainDisc.dispose();
        shadedDisc.dispose();
        glow.dispose();
        ring.dispose();
    }
}
