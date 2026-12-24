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
import com.badlogic.gdx.utils.Timer;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FieldSector;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;

public class MiniTacticalField extends Actor {

    private enum BallState {
        CARRIED,
        IN_PASS,
        IN_SHOT
    }

    private enum PenaltyPhase {
        NONE,
        SETUP,
        RUN_UP,
        SHOT,
        RESULT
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
    private boolean pendingPossessionChange = false;
    private int currentCarrierIndex = 9;
    private int targetReceiverIndex = -1;

    private float targetHomePossessionPercent = 50.0f;
    private float currentDisplayedPossession = 50.0f;

    private float timeUntilNextPass = 1.8f;
    private boolean showActionVector = false;
    private float animationSpeed = 1.0f;
    private float organicTimer = 0f;

    private float shotSpeedMultiplier = 1.0f;
    private float passSpeedMultiplier = 1.0f;
    private Runnable onPassCompletedCallback = null;
    private Runnable onShotCompletedCallback = null;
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

    private PenaltyPhase penaltyPhase = PenaltyPhase.NONE;
    private boolean penaltyHomeKicker;
    private boolean penaltyScored;
    private float penaltyPhaseTimer;
    private final Vector2 penaltyKickerStart = new Vector2();
    private final Vector2 penaltyKickerContact = new Vector2();
    private final Vector2 penaltyKeeperStart = new Vector2();
    private final Vector2 penaltyKeeperTarget = new Vector2();
    private Runnable onPenaltyCompletedCallback;

    private boolean isGoalFrozen = false;
    private float goalAnimationTimer = 0f;
    private float shakeIntensity = 0f;

    static final float MARGIN_X = 26f, MARGIN_Y = 18f;
    private static final float ANNOUNCEMENT_TIME = 1.5f;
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
        snapToTargets();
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
        if (currentPhase == MatchPhase.ESCANTEIO) {
            applyCornerKickFormations();
            return;
        }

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

    private void applyCornerKickFormations() {
        boolean homeAttacking = isHomeBallPossession;
        float targetBoxX = homeAttacking ? 0.88f : 0.12f;

        if (homeAttacking) {
            homeTargets[10].set(0.98f, 0.05f);
            for (int i = 1; i < 10; i++) {
                homeTargets[i].set(targetBoxX + MathUtils.random(-0.08f, 0.02f), 0.35f + (i * 0.035f));
                awayTargets[i].set(targetBoxX + MathUtils.random(-0.04f, 0.04f), 0.35f + (i * 0.035f));
            }
        } else {
            awayTargets[10].set(0.02f, 0.95f);
            for (int i = 1; i < 10; i++) {
                awayTargets[i].set(targetBoxX + MathUtils.random(-0.02f, 0.08f), 0.35f + (i * 0.035f));
                homeTargets[i].set(targetBoxX + MathUtils.random(-0.04f, 0.04f), 0.35f + (i * 0.035f));
            }
        }
    }

    private void snapToTargets() {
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
        this.shakeIntensity = 10.0f;
    }

    public void resumeFromGoal() {
        this.isGoalFrozen = false;
        this.shakeIntensity = 0f;
        showActionVector = false;
        applyFormations();
        snapToTargets();
    }

    /**
     * Apresenta uma cobrança completa no radar: posicionamento, corrida,
     * batida, salto do goleiro e a reação visual do resultado.
     */
    public void animatePenaltyKick(boolean homeKicker, boolean scored, Runnable onComplete) {
        cancelCurrentActionSequence();
        isGoalFrozen = false;
        shakeIntensity = 0f;
        penaltyHomeKicker = homeKicker;
        penaltyScored = scored;
        penaltyPhase = PenaltyPhase.SETUP;
        penaltyPhaseTimer = 0f;
        onPenaltyCompletedCallback = onComplete;
        isHomeBallPossession = homeKicker;
        currentCarrierIndex = 9;
        eventSequenceRunning = true;
        ballState = BallState.CARRIED;
        showActionVector = false;
        setDangerFocus(true);
        arrangePenaltyFormation();
    }

    public boolean isPenaltyAnimationRunning() {
        return penaltyPhase != PenaltyPhase.NONE;
    }

    private void arrangePenaltyFormation() {
        float direction = penaltyHomeKicker ? 1f : -1f;
        float kickerX = penaltyHomeKicker ? .79f : .21f;
        float contactX = penaltyHomeKicker ? .865f : .135f;
        float spotX = penaltyHomeKicker ? .89f : .11f;
        float keeperX = penaltyHomeKicker ? .965f : .035f;

        for (int slot = 0; slot < 11; slot++) {
            float row = slot % 5;
            float offsetY = .28f + row * .11f;
            float homeX = slot <= 5 ? .43f : .48f;
            float awayX = slot <= 5 ? .57f : .52f;
            homePlayers[slot].set(homeX, offsetY);
            awayPlayers[slot].set(awayX, offsetY + (slot >= 6 ? .025f : 0f));
            homeTargets[slot].set(homePlayers[slot]);
            awayTargets[slot].set(awayPlayers[slot]);
        }

        homePlayers[0].set(.035f, .50f);
        awayPlayers[0].set(.965f, .50f);
        homeTargets[0].set(homePlayers[0]);
        awayTargets[0].set(awayPlayers[0]);

        Vector2[] attacking = penaltyHomeKicker ? homePlayers : awayPlayers;
        Vector2[] attackingTargets = penaltyHomeKicker ? homeTargets : awayTargets;
        Vector2[] defending = penaltyHomeKicker ? awayPlayers : homePlayers;
        Vector2[] defendingTargets = penaltyHomeKicker ? awayTargets : homeTargets;

        penaltyKickerStart.set(kickerX, .50f);
        penaltyKickerContact.set(contactX, .50f);
        attacking[9].set(penaltyKickerStart);
        attackingTargets[9].set(penaltyKickerStart);

        penaltyKeeperStart.set(keeperX, .50f);
        float targetY = MathUtils.randomBoolean() ? MathUtils.random(.34f, .43f) : MathUtils.random(.57f, .66f);
        penaltyKeeperTarget.set(keeperX - direction * .006f, targetY);
        defending[0].set(penaltyKeeperStart);
        defendingTargets[0].set(penaltyKeeperStart);

        passStartPos.set(spotX, .50f);
        float targetX = penaltyScored
            ? (penaltyHomeKicker ? 1.018f : -.018f)
            : penaltyKeeperTarget.x;
        passTargetPos.set(targetX, targetY);
        configureTrajectory(penaltyScored ? .035f : .018f, true);
        passProgress = 0f;
        ballPos.set(passStartPos);
    }

    private void actPenalty(float delta) {
        penaltyPhaseTimer += delta * animationSpeed;
        Vector2[] attacking = penaltyHomeKicker ? homePlayers : awayPlayers;
        Vector2[] defending = penaltyHomeKicker ? awayPlayers : homePlayers;

        if (penaltyPhase == PenaltyPhase.SETUP) {
            ballPos.set(passStartPos);
            if (penaltyPhaseTimer >= .55f) {
                penaltyPhase = PenaltyPhase.RUN_UP;
                penaltyPhaseTimer = 0f;
            }
            return;
        }

        if (penaltyPhase == PenaltyPhase.RUN_UP) {
            float progress = MathUtils.clamp(penaltyPhaseTimer / .72f, 0f, 1f);
            attacking[9].set(penaltyKickerStart).lerp(penaltyKickerContact, Interpolation.sine.apply(progress));
            ballPos.set(passStartPos);
            if (progress >= 1f) {
                penaltyPhase = PenaltyPhase.SHOT;
                penaltyPhaseTimer = 0f;
                passProgress = 0f;
                ballState = BallState.IN_SHOT;
                showActionVector = true;
                lockActionPlayer(penaltyHomeKicker, 9, attacking[9]);
            }
            return;
        }

        if (penaltyPhase == PenaltyPhase.SHOT) {
            float progress = MathUtils.clamp(penaltyPhaseTimer / .68f, 0f, 1f);
            passProgress = progress;
            evaluateTrajectory(Interpolation.pow2Out.apply(progress), ballPos);
            float diveProgress = MathUtils.clamp((progress - .10f) / .76f, 0f, 1f);
            defending[0].set(penaltyKeeperStart).lerp(
                penaltyKeeperTarget,
                Interpolation.pow2Out.apply(diveProgress)
            );
            if (progress >= 1f) {
                ballPos.set(passTargetPos);
                ballState = BallState.CARRIED;
                showActionVector = false;
                penaltyPhase = PenaltyPhase.RESULT;
                penaltyPhaseTimer = 0f;
                if (penaltyScored) shakeIntensity = 3.5f;
            }
            return;
        }

        if (penaltyPhase == PenaltyPhase.RESULT
            && penaltyPhaseTimer >= (penaltyScored ? .90f : 1.05f)) {
            penaltyPhase = PenaltyPhase.NONE;
            eventSequenceRunning = false;
            shakeIntensity = 0f;
            setDangerFocus(false);
            releaseActionLocks();
            Runnable callback = onPenaltyCompletedCallback;
            onPenaltyCompletedCallback = null;
            if (callback != null) callback.run();
        }
    }

    @Override
    public void act(float delta) {
        if (animationPaused) return;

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

        if (isGoalFrozen) {
            goalAnimationTimer += delta;
            if (shakeIntensity > 0) {
                shakeIntensity = Math.max(0, shakeIntensity - delta * 8f);
            }
            return;
        }

        organicTimer += delta * 1.1f;

        dangerFocusAmount = MathUtils.lerp(
            dangerFocusAmount,
            dangerFocusTarget,
            Math.min(1f, delta * (dangerFocusTarget > dangerFocusAmount ? 5.5f : 7f))
        );

        currentDisplayedPossession = MathUtils.lerp(
            currentDisplayedPossession,
            targetHomePossessionPercent,
            Math.min(1.0f, delta * 1.2f * animationSpeed)
        );

        if (penaltyPhase != PenaltyPhase.NONE) {
            actPenalty(delta);
            return;
        }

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

            if (i == 0) { waveX = 0f; waveY = 0f; }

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
            ballPos.lerp(targetBallFootPos, Math.min(1.0f, delta * 10f));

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

            if (passProgress >= 1.0f) {
                ballPos.set(passTargetPos);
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
        else if (ballState == BallState.IN_SHOT) {
            passProgress += delta * 0.55f * shotSpeedMultiplier * animationSpeed;
            float progressClamped = Math.min(1.0f, passProgress);

            float alpha = Interpolation.pow2Out.apply(progressClamped);
            evaluateTrajectory(alpha, ballPos);

            if (passProgress >= 1.0f) {
                ballPos.set(passTargetPos);
                ballState = BallState.CARRIED;
                showActionVector = false;

                if (onShotCompletedCallback != null) {
                    Runnable cb = onShotCompletedCallback;
                    onShotCompletedCallback = null;
                    cb.run();
                }

                if (pendingPossessionChange) {
                    switchPossession();
                    pendingPossessionChange = false;
                } else {
                    currentCarrierIndex = selectRealisticNextCarrier();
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

        final int winningPlayerIndex = tacklerIndex;

        defendingTeam[winningPlayerIndex].lerp(carrierPos, 0.65f);

        switchPossession();

        currentCarrierIndex = winningPlayerIndex;
        ballState = BallState.CARRIED;

        Timer.schedule(new Timer.Task() {
            @Override
            public void run() {
                targetReceiverIndex = MathUtils.random(1, 6);
                if (targetReceiverIndex == currentCarrierIndex) {
                    targetReceiverIndex = (currentCarrierIndex % 10) + 1;
                }

                passStartPos.set(ballPos);
                passTargetPos.set(currentTeam[targetReceiverIndex]);
                configureTrajectory(0.040f, false);
                passProgress = 0f;
                passSpeedMultiplier = 1.1f;
                ballState = BallState.IN_PASS;
            }
        }, 0.25f);
    }

    public void triggerSmartPass() {
        if (ballState != BallState.CARRIED) return;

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

    private int selectRealisticNextCarrier() {
        return MathUtils.random(1, 10);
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
        configureTrajectory(passCurveForCue(visualCue), false);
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

    private void startShot(int shooterIndex, float targetX, float targetY, float speedMultiplier, Runnable onComplete) {
        startShot(shooterIndex, targetX, targetY, speedMultiplier, true, onComplete);
    }

    private void startShot(
        int shooterIndex,
        float targetX,
        float targetY,
        float speedMultiplier,
        boolean finishEventOnShot,
        Runnable onComplete
    ) {
        startShot(
            shooterIndex,
            targetX,
            targetY,
            speedMultiplier,
            PossessionSequence.VisualCue.POWER_SHOT,
            finishEventOnShot,
            onComplete
        );
    }

    private void startShot(
        int shooterIndex,
        float targetX,
        float targetY,
        float speedMultiplier,
        PossessionSequence.VisualCue visualCue,
        boolean finishEventOnShot,
        Runnable onComplete
    ) {
        Vector2[] team = isHomeBallPossession ? homePlayers : awayPlayers;
        currentCarrierIndex = shooterIndex;

        passStartPos.set(team[shooterIndex]);
        lockActionPlayer(isHomeBallPossession, shooterIndex, passStartPos);
        passTargetPos.set(targetX, targetY);
        float shotCurve = visualCue == PossessionSequence.VisualCue.PLACED_SHOT
            ? .095f
            : visualCue == PossessionSequence.VisualCue.FIRST_TIME_SHOT
                ? .040f
                : .024f;
        configureTrajectory(shotCurve, true);
        passProgress = 0f;
        float cueSpeed = visualCue == PossessionSequence.VisualCue.POWER_SHOT
            ? 1.20f
            : visualCue == PossessionSequence.VisualCue.FIRST_TIME_SHOT ? 1.12f : .88f;
        this.shotSpeedMultiplier = speedMultiplier * cueSpeed;
        this.onShotCompletedCallback = () -> {
            if (finishEventOnShot) {
                eventSequenceRunning = false;
                releaseActionLocks();
            }
            if (onComplete != null) {
                onComplete.run();
            }
        };
        ballState = BallState.IN_SHOT;
        showActionVector = true;
    }

    /**
     * Define uma curva quadrática. O desvio lateral deixa os passes mais
     * orgânicos; nos chutes, um arco maior dá a sensação de efeito/elevação.
     */
    private void configureTrajectory(
        float curveAmount,
        boolean shot
    ) {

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

        if (shot) {
            // Chutes direcionados tendem a "subir" na visualização antes de cair no alvo.
            actionControlPos.y += MathUtils.random(-0.028f, 0.045f);
        }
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
        Vector2[] team = isHomeBallPossession ? homePlayers : awayPlayers;
        Vector2[] targets = isHomeBallPossession ? homeTargets : awayTargets;
        team[currentCarrierIndex].set(targets[currentCarrierIndex]);
        ballPos.set(team[currentCarrierIndex]);
        ballState = BallState.CARRIED;

        playPossessionStep(sequence, event, 0, sequenceId, stepListener, onComplete);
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
                float targetX = sequence.isHomeTeam() ? 1.025f : -0.025f;
                float targetY = shotTargetY(sequence.getOutcome(), step.getVisualCue());
                startShot(
                    validSlot(step.getFromSlot()), targetX, targetY,
                    0.92f * actionSpeed, step.getVisualCue(), false, next
                );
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

    private float shotTargetY(
        String outcome,
        PossessionSequence.VisualCue visualCue
    ) {
        String normalized = outcome == null ? "" : outcome.toLowerCase();
        if (normalized.contains("fora")) {
            return MathUtils.randomBoolean() ? 0.16f : 0.84f;
        }
        if (visualCue == PossessionSequence.VisualCue.PLACED_SHOT) {
            return MathUtils.randomBoolean() ? .42f : .58f;
        }
        if (visualCue == PossessionSequence.VisualCue.POWER_SHOT) {
            return MathUtils.random(.46f, .54f);
        }
        return MathUtils.random(0.40f, 0.60f);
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
        if (isGoalEvent && (eventSequenceRunning || ballState != BallState.CARRIED)) {
            cancelCurrentActionSequence();
        } else if (eventSequenceRunning || ballState != BallState.CARRIED) {
            // Não deixa uma nova narração cortar um passe ou chute ainda visível.
            return;
        }

        showActionVector = false;

        boolean eventHomeTeam = event.isHomeTeam;

        if (this.isHomeBallPossession != eventHomeTeam) {
            this.isHomeBallPossession = eventHomeTeam;
            this.currentCarrierIndex = MathUtils.random(6, 10);
            this.ballState = BallState.CARRIED;
            applyFormations();
        }

        if (isGoalEvent) {
            setMatchPhase(MatchPhase.ATAQUE);
            eventSequenceRunning = true;

            int defenderOrMid = MathUtils.random(2, 6);
            int builderIndex = MathUtils.random(5, 7);
            int shooterIndex = MathUtils.random(8, 10);

            startPass(defenderOrMid, builderIndex, 0.80f, () ->
                startPass(builderIndex, shooterIndex, 0.80f, () -> {
                    float goalTargetX = eventHomeTeam ? 1.035f : -0.035f;
                    float goalTargetY = MathUtils.random(0.42f, 0.58f);
                    startShot(shooterIndex, goalTargetX, goalTargetY, 0.95f, onGoalNetHitCallback);
                    pendingPossessionChange = true;
                })
            );
        }
        else if ("CHUTE".equals(event.type)) {
            setMatchPhase(MatchPhase.ATAQUE);
            eventSequenceRunning = true;

            int builderIndex = MathUtils.random(4, 7);
            int shooterIndex = MathUtils.random(7, 10);

            startPass(currentCarrierIndex, builderIndex, 0.80f, () -> {
                float shotTargetX = eventHomeTeam ? 0.97f : 0.03f;
                float shotTargetY = MathUtils.random(0.28f, 0.72f);
                startShot(shooterIndex, shotTargetX, shotTargetY, 0.95f, null);
                if (MathUtils.randomBoolean(0.6f)) pendingPossessionChange = true;
            });
        }
        // ANIMAÇÃO DE ESCANTEIO (Velocidade Cadenciada)
        else if ("ESCANTEIO".equals(event.type)) {
            setMatchPhase(MatchPhase.ESCANTEIO);
            eventSequenceRunning = true;

            float cornerX = eventHomeTeam ? 0.98f : 0.02f;
            float cornerY = MathUtils.randomBoolean() ? 0.05f : 0.95f;

            ballPos.set(cornerX, cornerY);
            currentCarrierIndex = 10;

            startPass(10, 9, 0.42f, () -> {
                float goalTargetX = eventHomeTeam ? 1.02f : -0.02f;
                float goalTargetY = MathUtils.random(0.40f, 0.60f);
                startShot(9, goalTargetX, goalTargetY, 0.65f, null);
            });
        }
        // ANIMAÇÃO DE TIRO LIVRE / FALTA (Velocidade Cadenciada)
        else if ("FALTA".equals(event.type) || "TIRO_LIVRE".equals(event.type)) {
            setMatchPhase(MatchPhase.ATAQUE);
            eventSequenceRunning = true;

            float freeKickX = eventHomeTeam ? 0.75f : 0.25f;
            float freeKickY = 0.50f + MathUtils.random(-0.18f, 0.18f);

            ballPos.set(freeKickX, freeKickY);
            currentCarrierIndex = 8;

            float goalTargetX = eventHomeTeam ? 1.02f : -0.02f;
            float goalTargetY = MathUtils.random(0.42f, 0.58f);
            startShot(8, goalTargetX, goalTargetY, 0.60f, null);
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
        onShotCompletedCallback = null;
        releaseActionLocksWhenPassCompletes = false;
        releaseActionLocks();
        pendingPossessionChange = false;
        showActionVector = false;
        passProgress = 0f;
        ballState = BallState.CARRIED;
        penaltyPhase = PenaltyPhase.NONE;
        penaltyPhaseTimer = 0f;
        onPenaltyCompletedCallback = null;

        Vector2[] team = isHomeBallPossession ? homePlayers : awayPlayers;
        currentCarrierIndex = MathUtils.clamp(currentCarrierIndex, 0, team.length - 1);
        ballPos.set(team[currentCarrierIndex]);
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

    @Override
    public void draw(Batch batch, float parentAlpha) {
        ensurePitch();
        float shakeX = shakeIntensity > 0f ? MathUtils.random(-shakeIntensity, shakeIntensity) : 0f;
        float shakeY = shakeIntensity > 0f ? MathUtils.random(-shakeIntensity, shakeIntensity) : 0f;
        float scale = 1f + dangerFocusAmount * 0.10f;
        float fullWidth = getWidth() * scale, fullHeight = getHeight() * scale;
        float left = getX() + shakeX - (fullWidth - getWidth()) * 0.5f;
        float bottom = getY() + shakeY - (fullHeight - getHeight()) * 0.5f;

        // O campo ocupa a área interna; a margem guarda as redes e o recuo da linha lateral.
        float x = left + MARGIN_X * scale, y = bottom + MARGIN_Y * scale;
        float w = fullWidth - MARGIN_X * 2f * scale, h = fullHeight - MARGIN_Y * 2f * scale;
        float radius = MathUtils.clamp(Math.min(w, h) * 0.0235f, 9f, 17f);

        if (dangerFocusAmount > 0.01f) {
            Color attack = isHomeBallPossession ? colors[0].accent : colors[1].accent;
            tint(batch, attack, 0.55f * dangerFocusAmount, parentAlpha);
            solid.draw(batch, left - 5f, bottom - 5f, fullWidth + 10f, fullHeight + 10f);
        }
        batch.setColor(1f, 1f, 1f, parentAlpha);
        batch.draw(pitch, left, bottom, fullWidth, fullHeight);
        drawPressureLight(batch, x, y, w, h, parentAlpha);

        float goalHeight = h * 0.20f, goalDepth = MARGIN_X * scale * 0.72f;
        drawGoal(batch, x - goalDepth, y + (h - goalHeight) * 0.5f, goalDepth, goalHeight, parentAlpha);
        drawGoal(batch, x + w, y + (h - goalHeight) * 0.5f, goalDepth, goalHeight, parentAlpha);

        drawPlayPath(batch, x, y, w, h, radius, parentAlpha);
        if (isGoalFrozen) {
            for (int wave = 0; wave < 3; wave++) {
                float progress = (goalAnimationTimer * 0.9f + wave / 3f) % 1f;
                glow(batch, scoringAccent(), x + ballPos.x * w, y + ballPos.y * h, 30f + progress * 190f, 0.75f * (1f - progress), parentAlpha);
            }
        }
        if (penaltyPhase == PenaltyPhase.RESULT) {
            Color result = penaltyScored ? COLOR_HIGHLIGHT : StyleFactory.INFO;
            glow(batch, result, x + ballPos.x * w, y + ballPos.y * h, 46f + MathUtils.sin(penaltyPhaseTimer * 9f) * 9f, 0.85f, parentAlpha);
        }

        drawPlayers(batch, x, y, w, h, radius, parentAlpha);
        drawBall(batch, x, y, w, h, radius, parentAlpha);
        drawNames(batch, x, y, w, h, radius, parentAlpha);
        drawAnnouncement(batch, left, bottom, fullWidth, fullHeight, parentAlpha);
        batch.setColor(Color.WHITE);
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
        float centerX = displayedMomentum > 0f ? x + w : x;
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

    private void drawGoal(Batch batch, float goalX, float goalY, float width, float height, float parentAlpha) {
        tint(batch, Color.BLACK, 0.28f, parentAlpha);
        solid.draw(batch, goalX, goalY, width, height);
        tint(batch, Color.WHITE, 0.30f, parentAlpha);
        for (float line = 0f; line <= width; line += 5f) solid.draw(batch, goalX + line, goalY, 0.8f, height);
        for (float line = 0f; line <= height; line += 7f) solid.draw(batch, goalX, goalY + line, width, 0.8f);
        tint(batch, Color.WHITE, 0.95f, parentAlpha);
        solid.draw(batch, goalX, goalY - 2f, width, 2.6f);
        solid.draw(batch, goalX, goalY + height, width, 2.6f);
    }

    /** Pontilhado do passe em curso e cauda luminosa do chute. */
    private void drawPlayPath(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        if (isGoalFrozen || ballState == BallState.CARRIED) return;
        Color color = isHomeBallPossession ? colors[0].accent : colors[1].accent;
        boolean shot = ballState == BallState.IN_SHOT || showActionVector;
        int dots = shot ? 34 : 26;
        for (int dot = 0; dot <= dots; dot++) {
            evaluateTrajectory(dot / (float) dots, curveSampleA);
            boolean travelled = dot / (float) dots <= passProgress;
            glow(batch, shot ? COLOR_HIGHLIGHT : color, x + curveSampleA.x * w, y + curveSampleA.y * h,
                shot ? 7f : 5f, travelled ? 0.95f : 0.45f, parentAlpha);
        }
        ring(batch, shot ? COLOR_HIGHLIGHT : Color.WHITE, x + passTargetPos.x * w, y + passTargetPos.y * h,
            radius * (1.35f + 0.18f * MathUtils.sin(organicTimer * 9f)), 0.85f, parentAlpha);
    }

    private void drawPlayers(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        for (int slot = 0; slot < 11; slot++) {
            shadow(batch, x + homePlayers[slot].x * w, y + homePlayers[slot].y * h, radius, parentAlpha);
            shadow(batch, x + awayPlayers[slot].x * w, y + awayPlayers[slot].y * h, radius, parentAlpha);
        }
        Vector2 carrier = carrierPosition();
        float carrierX = x + carrier.x * w, carrierY = y + carrier.y * h;
        glow(batch, COLOR_HIGHLIGHT, carrierX, carrierY, radius * 2.6f, 0.75f, parentAlpha);

        for (int slot = 0; slot < 11; slot++) {
            drawPlayer(batch, homeClub, slot, homePlayers[slot], slot == 0 ? keepers[0] : colors[0].shirt,
                slot == 0 ? StyleFactory.SURFACE_DEEP : colors[0].trim, x, y, w, h, radius, parentAlpha);
        }
        for (int slot = 0; slot < 11; slot++) {
            drawPlayer(batch, awayClub, slot, awayPlayers[slot], slot == 0 ? keepers[1] : colors[1].shirt,
                slot == 0 ? StyleFactory.SURFACE_DEEP : colors[1].trim, x, y, w, h, radius, parentAlpha);
        }
        if (duelOpponentSlot >= 0) {
            Vector2 rival = (duelOpponentIsHome ? homePlayers : awayPlayers)[validSlot(duelOpponentSlot)];
            ring(batch, StyleFactory.WARNING, x + rival.x * w, y + rival.y * h,
                radius * 1.6f + MathUtils.sin(organicTimer * 6f) * 1.5f, 0.95f, parentAlpha);
        }
        ring(batch, COLOR_HIGHLIGHT, carrierX, carrierY, radius * 1.55f + MathUtils.sin(organicTimer * 5f) * 1.5f, 1f, parentAlpha);
    }

    private void drawPlayer(Batch batch, Club club, int slot, Vector2 position, Color shirt, Color trim,
                            float x, float y, float w, float h, float radius, float parentAlpha) {
        // Vaga vazia é expulsão ou lesão sem reposição: o time joga com um a menos à vista.
        if (club != null && club.getTacticsMap() != null && !club.getTacticsMap().isEmpty()
            && club.getTacticsMap().get(slot) == null) return;
        float centerX = x + position.x * w, centerY = y + position.y * h;
        // Aro externo claro separa camisas escuras do gramado; o interno traz o detalhe do uniforme.
        disc(batch, plainDisc, ClubColors.luminance(shirt) > 0.62f ? StyleFactory.SURFACE_DEEP : Color.WHITE,
            centerX, centerY, radius * 1.16f, parentAlpha);
        disc(batch, plainDisc, trim, centerX, centerY, radius * 1.04f, parentAlpha);
        disc(batch, shadedDisc, shirt, centerX, centerY, radius * 0.86f, parentAlpha);
        text(batch, Integer.toString(squadNumberForSlot(club, slot)), centerX, centerY, radius * 0.92f, ClubColors.textOn(shirt), parentAlpha);
    }

    private void drawBall(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        float ballX = x + ballPos.x * w, ballY = y + ballPos.y * h, lift = 0f;
        if (ballState != BallState.CARRIED) {
            lift = MathUtils.sin(Math.min(1f, passProgress) * MathUtils.PI) * radius * (ballState == BallState.IN_SHOT ? 1.3f : 0.6f);
        }
        for (int age = TRAIL - 1; age > 0; age--) {
            int index = Math.floorMod(trailHead - age, TRAIL);
            float fade = 1f - age / (float) TRAIL;
            glow(batch, ballState == BallState.IN_SHOT ? COLOR_HIGHLIGHT : Color.WHITE,
                x + trailX[index] * w, y + trailY[index] * h, radius * (0.35f + 0.5f * fade), 0.55f * fade, parentAlpha);
        }
        shadow(batch, ballX + lift * 0.4f, ballY - lift * 0.3f, radius * 0.5f, parentAlpha);
        float size = radius * (isGoalFrozen ? 0.68f : 0.52f);
        disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, ballX, ballY + lift, size * 1.22f, parentAlpha);
        disc(batch, shadedDisc, Color.WHITE, ballX, ballY + lift, size, parentAlpha);
        disc(batch, plainDisc, StyleFactory.SURFACE_DEEP, ballX, ballY + lift, size * 0.34f, parentAlpha);
    }

    /** Só quem está com a bola e quem o enfrenta ganham nome: o resto do campo fica limpo. */
    private void drawNames(Batch batch, float x, float y, float w, float h, float radius, float parentAlpha) {
        if (penaltyPhase == PenaltyPhase.NONE && duelOpponentSlot >= 0 && dangerFocusAmount > 0.3f) {
            int slot = validSlot(duelOpponentSlot);
            Vector2 rival = (duelOpponentIsHome ? homePlayers : awayPlayers)[slot];
            drawName(batch, duelOpponentIsHome ? homeClub : awayClub, slot, duelOpponentIsHome ? 0 : 1,
                x + rival.x * w, y + rival.y * h - radius * 2.2f, radius, 0.8f * parentAlpha);
        }
        Vector2 carrier = carrierPosition();
        drawName(batch, isHomeBallPossession ? homeClub : awayClub, currentCarrierIndex, isHomeBallPossession ? 0 : 1,
            x + carrier.x * w, y + carrier.y * h + radius * 2.3f, radius, parentAlpha);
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
        float bandHeight = height * 0.17f * enter, centerY = bottom + height * 0.5f;
        tint(batch, StyleFactory.SURFACE_DEEP, 0.80f, alpha);
        solid.draw(batch, left, centerY - bandHeight * 0.5f, width, bandHeight);
        tint(batch, announcementColor, 1f, alpha);
        solid.draw(batch, left, centerY + bandHeight * 0.5f - 3f, width, 3f);
        solid.draw(batch, left, centerY - bandHeight * 0.5f, width, 3f);
        text(batch, announcement, left + width * 0.5f, centerY, height * 0.085f * enter, announcementColor, alpha);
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
        announcement = text;
        announcementColor = color;
        announcementAge = 0f;
    }

    /** De -1 (visitante) a 1 (mandante); muda a luz do gramado. */
    void setMomentum(float momentum) { targetMomentum = momentum; }

    private int squadNumberForSlot(Club team, int slot) {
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
