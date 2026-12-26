package io.github.some_example_name.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import io.github.some_example_name.world.PitchCast.Figure;
import io.github.some_example_name.world.PitchCast.Mood;

/**
 * Como um atleta se mexe. Escolhe o movimento (passada, chute, salto, defesa, festa...), passa de um para
 * outro sem tranco, crava no chão o pé de apoio e leva olhos, mãos e pés até a bola. Só muda o desenho:
 * onde cada um está e o que acontece com a bola já vêm decididos.
 */
final class AthleteMotion {
    private enum Act { MOVE, KICK, AIR, SET, DIVE, DOWN, GET_UP, KNEEL, SLIDE, WALL, JUBILEE, SORROW, CARD, WHISTLE, CLAP, HUG, SIT, SIGNAL, COACH, CROUCH, GUARD, TACKLE, THROW, SPREAD, FLIP }

    /** Segundos do começo de cada trecho até o pé encontrar a bola. */
    private static final float SHOT_HIT = .642f, STRIKE_HIT = .717f, PASS_HIT = .758f, TAP_HIT = .633f, BLAST_HIT = .758f, DRIVE_HIT = .725f;
    /** Quanto antes da batida o corpo começa a armar a perna. */
    private static final float WIND_UP = .40f, FOLLOW = .58f;
    private static final float SOLE = .034f;

    /** Pose que aparece em cena e quanto o corpo está no ar. */
    final AthletePose body = new AthletePose();
    float air;

    private final AthletePose raw = new AthletePose(), other = new AthletePose();
    private final Quaternion[] residue = new Quaternion[AthletePose.PARTS];
    private final Quaternion q = new Quaternion();
    private final Vector3 p = new Vector3(), v = new Vector3(), w = new Vector3();
    private float residueX, residueY, residueZ, residueAge, residueSpan = 1f;

    private Act act = Act.MOVE;
    /** Tempo no movimento atual e desde a última visita ao chão. */
    private float time, phase, legs, lookYaw, lookPitch, leanX, leanZ, lastMoveX, lastMoveZ, lastYaw, turnRate;
    private float kick = 9f, struckSpeed, shiftX, shiftZ, lastAir, landed = 9f, side, shuffle, ready;
    private boolean leftFooted, powerful, held;
    private Mood lastMood = Mood.PLAY;
    private float restX, restZ, offsetX, offsetZ;
    private final float[] lockX = new float[2], lockZ = new float[2], slipX = new float[2], slipZ = new float[2];
    private final boolean[] locked = new boolean[2];

    AthleteMotion() {
        for (int i = 0; i < residue.length; i++) residue[i] = new Quaternion();
        body.stand(2f, 3f, 6f, 1f, 5f, 5f, 0f).arm(1, 4f, 11f, 16f).arm(-1, 4f, 11f, 16f);
        // de frente para a câmera dos retratos, sem inclinação
        body.turn[AthletePose.HEAD].idt();
    }

    float x(Figure who) { return who.x + offsetX + shiftX; }
    float z(Figure who) { return who.z + offsetZ + shiftZ; }

    void cut() {
        act = null;
        kick = 9f;
        landed = 9f;
        shiftX = shiftZ = offsetX = offsetZ = 0f;
        held = false;
        locked[0] = locked[1] = false;
        slipX[0] = slipX[1] = slipZ[0] = slipZ[1] = 0f;
        turnRate = leanX = leanZ = 0f;
        lastMood = null;
    }

    /** Relógio do próprio corpo, para o tecido não tremer igual em todos. */
    float beat() { return clock; }
    private float clock;

    boolean isKicking() { return kick < FOLLOW; }
    boolean hasStruck() { return kick >= 0f && kick < FOLLOW; }
    /** Deitado, ajoelhado ou no meio de um voo ninguém gira para olhar a bola. */
    boolean holdsDirection() { return act == Act.DIVE || act == Act.DOWN || act == Act.GET_UP || act == Act.KNEEL || act == Act.SLIDE || act == Act.TACKLE || act == Act.FLIP; }
    boolean isSaving() { return act == Act.DIVE || act == Act.SPREAD || act == Act.GET_UP; }

    void struck(Figure who, float ballSpeed) {
        struckSpeed = ballSpeed;
        if (act == Act.KICK && kick < .20f) { kick = Math.max(kick, 0f); return; }
        begin(who, ballSpeed > 13f);
        kick = 0f;
    }

    private void begin(Figure who, boolean hard) {
        powerful = hard;
        strikes++;
        float cos = MathUtils.cosDeg(who.yaw), sin = MathUtils.sinDeg(who.yaw), dx = who.strikeAt.x - who.x, dz = who.strikeAt.z - who.z;
        float across = dx * cos - dz * sin;
        boolean prefersLeft = SceneParts.random(who.look * 5 + 11) < .24f;
        leftFooted = Math.abs(across) > .12f ? across > 0f : prefersLeft;
    }

    // =========================================================
    // PASSO
    // =========================================================

    void update(Figure who, PitchCast cast, float delta, boolean first) {
        fall(who, delta, first);
        settle(who, delta, first);
        float ballX = cast.ball.x - x(who), ballZ = cast.ball.z - z(who), far = (float) Math.sqrt(ballX * ballX + ballZ * ballZ);
        track(who, delta, first);
        time += delta;
        clock += delta;
        landed += delta;
        if (kick < 5f) kick += delta;
        Act next = choose(who, cast, far);
        if (next != act) {
            boolean abrupt = act == null || first;
            if (act == Act.KICK && next != Act.KICK) kick = 9f;
            Act before = act;
            act = next;
            time = 0f;
            compose(who, cast, delta, far);
            if (abrupt) residueAge = residueSpan = 1f;
            else carry(before == Act.KICK || next == Act.KICK ? .20f : next == Act.DIVE || next == Act.SPREAD || next == Act.TACKLE ? .16f : next == Act.AIR || next == Act.SET ? .22f : next == Act.GET_UP ? .55f : .38f);
        } else compose(who, cast, delta, far);
        lastMood = who.mood;

        residueAge += delta;
        float left = 1f - Math.min(1f, residueAge / residueSpan);
        left = left * left * (3f - 2f * left);
        body.set(raw);
        if (left > 0f) {
            for (int i = 0; i < residue.length; i++) {
                AthletePose.mix(q.idt(), residue[i], left);
                body.turn[i].mulLeft(q);
            }
            body.hipX += residueX * left; body.hipY += residueY * left; body.hipZ += residueZ * left;
        }
        aim(who, cast, delta, far, first);
        if (act == Act.KICK) boot(who);
        if (act == Act.SET || act == Act.DIVE || act == Act.AIR || act == Act.THROW) gloves(who, cast, far);
        stand(who, delta);
        lastAir = air;
    }

    /** Guarda a diferença entre o que estava em cena e o movimento novo, que some aos poucos. */
    private void carry(float span) {
        for (int i = 0; i < residue.length; i++) {
            residue[i].set(raw.turn[i]).conjugate().mulLeft(body.turn[i]).nor();
            if (residue[i].w < 0f) residue[i].mul(-1f);
        }
        residueX = body.hipX - raw.hipX; residueY = body.hipY - raw.hipY + (lastAir - air); residueZ = body.hipZ - raw.hipZ;
        residueAge = 0f;
        residueSpan = span;
    }

    /** Parado, o corpo não obedece aos pequenos ajustes de quem dirige a cena: fica plantado até valer um passo. */
    private void settle(Figure who, float delta, boolean first) {
        if (first) { restX = who.x; restZ = who.z; held = false; offsetX = offsetZ = 0f; }
        boolean calm = who.speed < .95f && who.lift < .02f && act != Act.KICK && act != Act.DIVE;
        if (held) {
            float dx = restX - who.x, dz = restZ - who.z;
            if (!calm || dx * dx + dz * dz > .30f * .30f) held = false;
            else { offsetX = dx; offsetZ = dz; }
        } else {
            float keep = (float) Math.exp(-delta * 3.2f);
            offsetX *= keep; offsetZ *= keep;
            if (calm && who.speed < .7f && offsetX * offsetX + offsetZ * offsetZ < .01f) { held = true; restX = who.x + offsetX; restZ = who.z + offsetZ; }
        }
        if (held) { who.pace = 0f; return; }
        who.pace = who.speed;
    }

    /** Quando o roteiro para no meio de um salto, o corpo termina de cair sozinho. */
    private void fall(Figure who, float delta, boolean first) {
        boolean same = !first && who.lift > 0f && Math.abs(who.lift - lastLift) < .0001f;
        lastLift = who.lift;
        hung = same ? hung + delta : 0f;
        float drop = Math.max(0f, hung - .08f);
        who.lift = Math.max(0f, who.lift - 4.9f * drop * drop);
    }
    private float lastLift, hung;

    /** Aceleração, curva e a direção das pernas em relação ao tronco. */
    private void track(Figure who, float delta, boolean first) {
        float cos = MathUtils.cosDeg(who.yaw), sin = MathUtils.sinDeg(who.yaw);
        float ax = (who.moveX - lastMoveX) / delta, az = (who.moveZ - lastMoveZ) / delta;
        lastMoveX = who.moveX; lastMoveZ = who.moveZ;
        float turned = ((who.yaw - lastYaw) % 360f + 540f) % 360f - 180f;
        lastYaw = who.yaw;
        if (first) { ax = az = turned = 0f; }
        float pull = Math.min(1f, delta * 7f);
        turnRate = MathUtils.lerp(turnRate, turned / delta, pull);
        leanZ = MathUtils.lerp(leanZ, MathUtils.clamp((ax * sin + az * cos) * 1.5f, -9f, 13f), pull);
        float curve = MathUtils.clamp(who.speed * turnRate * MathUtils.degreesToRadians * 3.2f, -13f, 13f);
        leanX = MathUtils.lerp(leanX, MathUtils.clamp((ax * cos - az * sin) * .9f, -7f, 7f) + curve, pull);
        // positivo quando ele se desloca para a própria esquerda
        side = MathUtils.lerp(side, who.moveX * cos - who.moveZ * sin, Math.min(1f, delta * 14f));
        float ahead = who.moveX * sin + who.moveZ * cos;
        float wanted = who.pace < .3f ? 0f : MathUtils.atan2(who.moveX * cos - who.moveZ * sin, ahead) * MathUtils.radiansToDegrees;
        backwards = Math.abs(wanted) > (backwards ? 88f : 112f);
        if (backwards) wanted -= Math.signum(wanted) * 180f;
        legs = MathUtils.lerp(legs, MathUtils.clamp(wanted, -75f, 75f), first ? 1f : Math.min(1f, delta * 9f));
    }
    private boolean backwards;

    // =========================================================
    // ESCOLHA
    // =========================================================

    private Act choose(Figure who, PitchCast cast, float far) {
        boolean keeper = who.mood == Mood.KEEPER;
        if (act == Act.KICK && kick < FOLLOW) return Act.KICK;
        if ((who.mood == Mood.PLAY || keeper) && who.strikeIn < WIND_UP && who.strikeIn > 0f && act != Act.KICK) {
            begin(who, who.strikeHard);
            kick = -who.strikeIn;
            return Act.KICK;
        }
        if (kick >= 0f && kick < FOLLOW * .5f) return Act.KICK;

        if (keeper) {
            if (act == Act.DIVE) {
                // depois do voo ele fica no chão um instante e só então se levanta
                if (who.lift > .05f || landed < .75f && who.speed < 5f) return Act.DIVE;
                return who.speed < 2.5f && MotionClips.get() != null ? Act.GET_UP : Act.SET;
            }
            if (who.lift > .05f) return Math.abs(side) > .6f ? Act.DIVE : Act.AIR;
            if (act == Act.SPREAD && time < .55f) return Act.SPREAD;
            if (cast.getBallSpeed() > 9f && far < 2.3f && cast.ball.y < .62f && act == Act.SET) return Act.SPREAD;
            if (act == Act.GET_UP && time < 1.05f && who.speed < 2.5f) return Act.GET_UP;
            return who.speed > 5f || far > 45f ? Act.MOVE : Act.SET;
        }
        if (who.mood == Mood.FALLEN) return Act.DOWN;
        if (who.mood == Mood.TACKLE) return Act.TACKLE;
        if (who.mood == Mood.THROW) return Act.THROW;
        if ((act == Act.DOWN || act == Act.TACKLE || act == Act.GET_UP && time < 1.6f) && who.speed < 1.6f && who.mood != Mood.KNEEL && MotionClips.get() != null) return Act.GET_UP;
        switch (who.mood) {
            case WALL: return Act.WALL;
            case KNEEL: return who.speed < 1f ? Act.KNEEL : Act.SORROW;
            case DEJECTED: return Act.SORROW;
            case CARD: return Act.CARD;
            case WHISTLE: return Act.WHISTLE;
            case CLAP: return Act.CLAP;
            case HUG: return Act.HUG;
            case SIT: return Act.SIT;
            case SIGNAL: return who.speed > 1.2f ? Act.MOVE : Act.SIGNAL;
            case COACH: return Act.COACH;
            case SHOOT_PHOTO: return Act.CROUCH;
            case GUARD: return Act.GUARD;
            case FLY: case CELEBRATE:
                if (act == Act.FLIP && time < tumble(who).length - .05f) return Act.FLIP;
                // de vez em quando alguém dá um mortal ou uma estrela antes do abraço
                if (who.mood == Mood.FLY) tumbles = fancy(who) && MotionClips.get() != null;
                else if (tumbles && act == Act.JUBILEE && who.speed < 1.3f) { tumbles = false; return Act.FLIP; }
                if (act == Act.SLIDE && time < 2.6f && who.speed < 7f) return Act.SLIDE;
                // o autor do gol, correndo, freia de joelhos no gramado
                if ((who.party == KNEES || who.party < 0 && festive(who, 3, 8) == 0) && act == Act.JUBILEE && lastMood == Mood.FLY && who.speed < 4.6f && who.speed > 2f && leanZ < 0f && time > .5f) return Act.SLIDE;
                return Act.JUBILEE;
            default: return who.lift > .06f || act == Act.AIR && landed < .30f && who.speed < 5f ? Act.AIR : Act.MOVE;
        }
    }

    /** Jeito próprio de cada um, sempre o mesmo. */
    private static int style(Figure who, int which, int options) { return (int) (SceneParts.random(who.look * 17 + which * 31 + 5) * options) % options; }

    /** Comemoração de joelhos na grama. */
    static final int KNEES = 20;
    /** Mortal ou estrela ao chegar. */
    static final int ACROBAT = 21;
    private boolean tumbles;

    /** Festa muda também de gol para gol. */
    private static int festive(Figure who, int which, int options) { return (int) (SceneParts.random(who.look * 17 + which * 31 + who.flair * 53 + 5) * options) % options; }
    private static boolean fancy(Figure who) { return who.party == ACROBAT || who.party < 0 && festive(who, 13, 5) == 0; }
    private static MotionClips.Clip tumble(Figure who) { return festive(who, 14, 2) == 0 ? MotionClips.get().flip : MotionClips.get().cartwheel; }

    private void compose(Figure who, PitchCast cast, float delta, float far) {
        float t = cast.clock + who.seed;
        MotionClips clips = MotionClips.get();
        air = who.lift;
        if (air > .03f) landed = 0f;
        switch (act) {
            case KICK: swing(who, cast, clips, delta); break;
            case AIR: leap(who, cast, clips, t); break;
            case SET: guard(who, delta, t); break;
            case DIVE: dive(who, delta); break;
            case DOWN:
                if (clips != null) {
                    clips.seated.read(clips.seated.length * (.5f - .5f * MathUtils.cos(t * 1.1f)), raw);
                    raw.knee(1, p);
                    raw.reach(1, p.x + .03f, p.y + .03f, p.z + .10f, .85f).reach(-1, p.x - .07f, p.y - .02f, p.z + .12f, .85f);
                    raw.rotate(1f, 0f, 0f, 10f + 5f * MathUtils.sin(t * 2.3f), AthletePose.CHEST, AthletePose.HEAD);
                } else {
                    raw.stand(-20f, 118f, 82f, 104f, 52f, 9f, 5f).arm(1, 40f, 16f, 60f).arm(-1, 40f, 20f, 72f).ground();
                }
                break;
            case GET_UP:
                if (who.mood == Mood.KEEPER && strikes + who.look % 2 == 0 || style(who, 15, 3) == 0) clips.push.read(who.mood == Mood.KEEPER ? .75f + time * 1.7f : .3f + time * 1.6f, raw);
                else clips.rise.read(who.mood == Mood.KEEPER ? 1.35f + time * 1.35f : time * 1.75f, raw);
                break;
            case KNEEL: kneel(who, t); break;
            case SIT: sit(who, cast, t); break;
            case SIGNAL: still(clips, t); raw.arm(-1, 174f, 6f, 4f); break;
            case COACH: instruct(who, cast, clips, delta, t); break;
            case CROUCH: crouch(who, t); break;
            case GUARD:
                still(clips, t);
                raw.hip(1, p);
                raw.reach(1, .04f, p.y - .02f, .15f, .44f, 1.04f, .02f, .9f).reach(-1, -.04f, p.y - .01f, .17f, -.44f, 1.04f, .02f, .9f);
                break;
            case SLIDE: slide(t); break;
            case TACKLE: tackle(who, t); break;
            case THROW: hurl(who, cast, clips, t); break;
            case SPREAD: spread(who, cast); break;
            case FLIP: tumble(who).read(time, raw); air = 0f; break;
            case WALL: wall(who, t); break;
            case JUBILEE: jubilee(who, clips, delta, t); break;
            case SORROW: sorrow(who, clips, delta, t); break;
            case CARD: card(clips, t); break;
            case WHISTLE: whistle(clips, t); break;
            case CLAP: {
                walkOrIdle(who, clips, delta, t);
                float beat = Math.abs(MathUtils.sin(time * 7.4f)), apart = .02f + .13f * beat;
                boolean overhead = style(who, 5, 3) == 0;
                raw.chest(0f, overhead ? 1.72f : 1.26f, overhead ? .16f : .34f, p);
                raw.reach(1, p.x + apart, p.y - .02f, p.z, .42f, overhead ? 1.2f : .85f, .12f, 1f).reach(-1, p.x - apart, p.y + .02f, p.z, -.42f, overhead ? 1.2f : .85f, .12f, 1f);
                break;
            }
            case HUG: {
                walkOrIdle(who, clips, delta, t);
                raw.rotate(1f, 0f, 0f, 9f, AthletePose.CHEST, AthletePose.HEAD);
                boolean high = style(who, 6, 2) == 0;
                float pat = .03f * Math.max(0f, MathUtils.sin(time * 8f));
                raw.chest(0f, 1.30f, 0f, p);
                raw.reach(1, .10f, p.y + (high ? .10f : -.10f), .47f, .55f, p.y - .12f, .20f, 1f);
                raw.reach(-1, -.08f, p.y + (high ? -.06f : .08f), .47f + pat, -.55f, p.y - .10f, .20f, 1f);
                raw.rotate(0f, 0f, 1f, high ? -9f : 9f, AthletePose.HEAD, AthletePose.HEAD);
                break;
            }
            default: walkOrIdle(who, clips, delta, t); brake(who, clips); alert(who, far, delta, t); dribble(who, cast, far, t); call(who, clips, far, t); break;
        }
    }

    /** Longe da bola e parado: pede o passe, aponta a marcação, bate palma para o time ou descansa as mãos na cintura. */
    private void call(Figure who, MotionClips clips, float far, float t) {
        if (who.mood != Mood.PLAY && who.mood != Mood.KEEPER || who.gaze != null || who.pace > 1f || far < 9f || kick < 1f) return;
        float at = t / 2.6f + who.look * .61f, inside = at - MathUtils.floor(at);
        int turn = MathUtils.floor(at) * 5 + who.look;
        if (Math.floorMod(turn, 31) > 7) return; // um gesto de vez em quando, nunca o time inteiro junto
        float share = MathUtils.clamp(Math.min(inside, 1f - inside) * 6f, 0f, 1f) * (1f - who.pace);
        share = share * share * (3f - 2f * share);
        switch (Math.floorMod(turn, 31)) {
            case 0: // braço para o alto
                other.set(raw).arm(1, 162f + 9f * MathUtils.sin(t * 7f), 14f, 14f);
                raw.blend(other, share, AthletePose.ARM_L, AthletePose.FOREARM_L);
                break;
            case 1:
                raw.shoulder(-1, v);
                raw.reach(-1, v.x - .24f, v.y - .04f + .04f * MathUtils.sin(t * 6f), v.z + .48f, -.6f, 1.1f, 0f, share);
                break;
            case 2: {
                float apart = .03f + .13f * Math.abs(MathUtils.sin(t * 6.2f));
                raw.chest(0f, 1.24f, .34f, p);
                raw.reach(1, p.x + apart, p.y, p.z, .42f, .85f, .12f, share).reach(-1, p.x - apart, p.y + .03f, p.z, -.42f, .85f, .12f, share);
                break;
            }
            case 3: // espreguiça os braços
                if (clips != null) { clips.stretch.read(inside * 2.55f, other); raw.blend(other, share, AthletePose.CHEST, AthletePose.FOREARM_R); }
                break;
            case 4: // puxa o meião
                other.set(raw).stand(58f, 74f, 72f, 20f, 40f, 6f, 40f);
                other.knee(1, p);
                other.reach(1, p.x + .06f, p.y - .10f, p.z + .02f, 1f).reach(-1, p.x - .06f, p.y - .10f, p.z + .02f, 1f);
                raw.blend(other, share);
                ground();
                break;
            case 5: // enxuga o rosto com o braço
                raw.head(.02f, 1.70f, .11f, p);
                raw.reach(-1, p.x + .04f * MathUtils.sin(t * 4f), p.y, p.z, -.45f, 1.45f, .22f, share);
                raw.rotate(1f, 0f, 0f, 10f * share, AthletePose.HEAD, AthletePose.HEAD);
                break;
            case 6: { // pede calma ao time, palmas para baixo
                float press = .05f * MathUtils.sin(t * 6f);
                raw.reach(1, .27f, 1.08f + press, .40f, .55f, 1.04f, .05f, share).reach(-1, -.27f, 1.08f + press, .40f, -.55f, 1.04f, .05f, share);
                break;
            }
            default:
                for (int side = 1; side >= -1; side -= 2) {
                    raw.hip(side, p);
                    raw.reach(side, side * .170f, p.y + .13f, .02f, side * .50f, 1.12f, -.16f, share);
                }
                break;
        }
    }

    // =========================================================
    // PASSADA
    // =========================================================

    private void walkOrIdle(Figure who, MotionClips clips, float delta, float t) { stride(who, clips, delta, t, clips == null ? null : clips.walk); }

    /** Parado, andando ou correndo. A passada avança pelo chão percorrido, então o pé acompanha o gramado. */
    private void stride(Figure who, MotionClips clips, float delta, float t, MotionClips.Clip slow) {
        float speed = who.pace / who.height;
        if (clips == null) { march(speed, delta, t); return; }
        clips.idle.read(t, raw);
        if (speed < .05f) return;
        if (backwards && speed < 4.6f) { retreat(clips, speed, delta); return; }
        float jog = clips.jog.speed, run = clips.run.speed;
        float amble = MathUtils.clamp((speed - slow.speed * 1.25f) / (jog - slow.speed * 1.25f), 0f, 1f), haste = MathUtils.clamp((speed - jog) / (run - jog), 0f, 1f);
        float sprint = MathUtils.clamp((speed - run) / 4.2f, 0f, 1f);
        float cycle = MathUtils.lerp(MathUtils.lerp(slow.cycle(), clips.jog.cycle(), amble), clips.run.cycle(), haste) * (1f + .52f * sprint);
        phase += (backwards ? -1f : 1f) * speed * delta / cycle;
        phase -= MathUtils.floor(phase);
        slow.read(phase * slow.length, other);
        float start = MathUtils.clamp(speed / .55f, 0f, 1f);
        raw.blend(other, start * start * (3f - 2f * start));
        if (amble > 0f) { clips.jog.read(phase * clips.jog.length, other); raw.blend(other, amble); }
        if (haste > 0f) { clips.run.read(phase * clips.run.length, other); raw.blend(other, haste); }
        if (sprint > 0f) {
            // no pique a passada abre, o joelho sobe e os braços puxam mais
            for (int side = 1; side >= -1; side -= 2) {
                int thigh = side > 0 ? AthletePose.THIGH_L : AthletePose.THIGH_R, arm = side > 0 ? AthletePose.ARM_L : AthletePose.ARM_R;
                float swing = pitch(raw.turn[thigh]), shin = pitch(raw.turn[thigh + 1]);
                raw.rotate(1f, 0f, 0f, -swing * .34f * sprint, thigh, thigh);
                raw.rotate(1f, 0f, 0f, (shin < 0f ? -shin * .26f : -shin * .22f) * sprint, thigh + 1, thigh + 2);
                raw.rotate(1f, 0f, 0f, -pitch(raw.turn[arm]) * .30f * sprint, arm, arm + 1);
            }
            raw.rotate(1f, 0f, 0f, 5f * sprint, AthletePose.CHEST, AthletePose.CHEST);
            float low = Math.min(raw.sole(1), raw.sole(-1));
            if (low < 0f) raw.hipY -= low;
        }
        // de lado ou de costas as pernas seguem o caminho e o peito continua virado para o jogo
        raw.rotate(0f, 1f, 0f, legs, AthletePose.THIGH_L, AthletePose.FOOT_R);
        raw.rotate(0f, 1f, 0f, legs * .55f, AthletePose.PELVIS, AthletePose.PELVIS);
        raw.rotate(0f, 1f, 0f, legs * .15f, AthletePose.CHEST, AthletePose.CHEST);
    }

    /** De costas: passos curtos e rápidos na ponta dos pés, tronco à frente e olhos no jogo. */
    private void retreat(MotionClips clips, float speed, float delta) {
        float haste = MathUtils.clamp((speed - .9f) / 2.8f, 0f, 1f), cycle = clips.back.cycle() * (1f + .95f * haste);
        phase += speed * delta / cycle;
        phase -= MathUtils.floor(phase);
        clips.back.read(phase * clips.back.length, other);
        for (int side = 1; side >= -1 && haste > 0f; side -= 2) {
            int thigh = side > 0 ? AthletePose.THIGH_L : AthletePose.THIGH_R, arm = side > 0 ? AthletePose.ARM_L : AthletePose.ARM_R;
            other.rotate(1f, 0f, 0f, -(pitch(other.turn[thigh]) * .70f + 12f) * haste, thigh, thigh);
            other.rotate(1f, 0f, 0f, 16f * haste, thigh + 1, thigh + 1);
            other.rotate(1f, 0f, 0f, -46f * haste, arm + 1, arm + 1);
        }
        other.rotate(1f, 0f, 0f, 5f + 9f * haste, AthletePose.CHEST, AthletePose.CHEST);
        float start = MathUtils.clamp(speed / .55f, 0f, 1f);
        raw.blend(other, start * start * (3f - 2f * start));
        ground();
        raw.rotate(0f, 1f, 0f, legs * .8f, AthletePose.THIGH_L, AthletePose.FOOT_R);
        raw.rotate(0f, 1f, 0f, legs * .4f, AthletePose.PELVIS, AthletePose.PELVIS);
    }

    /** Freada: o corpo senta para trás e as pernas seguram o chão. */
    private void brake(Figure who, MotionClips clips) {
        if (clips == null || leanZ > -3.5f || who.pace < 1.2f || backwards || who.mood != Mood.PLAY) return;
        clips.brake.read(.30f + .10f * MathUtils.sin(phase * MathUtils.PI2), other);
        raw.blend(other, MathUtils.clamp((-leanZ - 3.5f) / 5f, 0f, 1f) * .42f);
        ground();
    }

    /** Com a bola no pé: corpo baixo, braços abertos para proteger e, devagar, a ginga por cima dela. */
    private void dribble(Figure who, PitchCast cast, float far, float t) {
        boolean mine = who.mood == Mood.PLAY && who.gaze == null && far < 1.5f && cast.ball.y < .55f && kick > .6f && !backwards;
        ball = MathUtils.lerp(ball, mine ? 1f : 0f, .12f);
        if (ball < .02f) return;
        raw.rotate(1f, 0f, 0f, 7f * ball, AthletePose.CHEST, AthletePose.CHEST);
        raw.rotate(0f, 0f, 1f, 17f * ball, AthletePose.ARM_L, AthletePose.FOREARM_L);
        raw.rotate(0f, 0f, 1f, -17f * ball, AthletePose.ARM_R, AthletePose.FOREARM_R);
        raw.hipY -= .035f * ball;
        float slow = 1f - MathUtils.clamp((who.pace - 1.4f) / 1.2f, 0f, 1f), at = t / 1.25f + who.look * .37f, inside = at - MathUtils.floor(at);
        if (slow <= 0f || Math.floorMod(MathUtils.floor(at) + who.look, 3) == 0) return;
        // o pé passa por fora da bola e o ombro mente para o outro lado
        int side = MathUtils.floor(at) % 2 == 0 ? 1 : -1;
        float share = MathUtils.sin(MathUtils.clamp(inside * 1.6f, 0f, 1f) * MathUtils.PI) * slow * ball, turn = inside * 1.6f * MathUtils.PI;
        raw.rotate(0f, 0f, 1f, -side * 9f * share, AthletePose.CHEST, AthletePose.FOREARM_R);
        raw.rotate(0f, 1f, 0f, side * 14f * share, AthletePose.CHEST, AthletePose.FOREARM_R);
        raw.ankle(side, p);
        raw.step(side, p.x - side * .20f * MathUtils.cos(turn) * share, p.y + .13f * share, p.z + .30f * share, 1f);
    }
    private float ball;

    /** Ângulo do osso para a frente, em graus. */
    private float pitch(Quaternion bone) {
        bone.transform(w.set(0f, -1f, 0f));
        return MathUtils.atan2(w.z, Math.max(.05f, -w.y)) * MathUtils.radiansToDegrees;
    }

    /** Passada escrita à mão, para quando falta o arquivo de movimentos. */
    private void march(float speed, float delta, float t) {
        float run = MathUtils.clamp((speed - 1.6f) / 5f, 0f, 1f), go = Math.min(1f, speed / .8f);
        phase += speed * delta / MathUtils.lerp(1.5f, 3f, run);
        float s = MathUtils.sin(phase * MathUtils.PI2) * go, c = MathUtils.cos(phase * MathUtils.PI2) * go, swing = MathUtils.lerp(20f, 48f, run), bend = MathUtils.lerp(34f, 92f, run);
        float forward = MathUtils.lerp(2f, 12f, run);
        raw.stand(MathUtils.lerp(3f, 12f, run) + MathUtils.sin(t * 2f), s * swing + forward, 8f + Math.max(0f, c) * bend, -s * swing + forward, 8f + Math.max(0f, -c) * bend, 3f, 0f);
        float arm = MathUtils.lerp(18f, 48f, run), elbow = MathUtils.lerp(20f, 88f, run);
        raw.arm(1, -s * arm, 10f, elbow).arm(-1, s * arm, 10f, elbow);
    }

    /** Com a bola por perto ninguém espera de braços caídos: joelhos dobrados, na ponta dos pés. */
    private void alert(Figure who, float far, float delta, float t) {
        boolean wanted = who.mood == Mood.PLAY && who.gaze == null && far > 1.4f && far < 17f && who.pace < 1f;
        if (who.mood == Mood.PLAY && who.gaze == null && who.pace >= 1f && who.pace < 3.2f && far > 1.5f && far < 6f) {
            // marcando de perto: quadril baixo e braços abertos, sem dar o bote
            float close = MathUtils.clamp((6f - far) / 2f, 0f, 1f) * MathUtils.clamp((3.2f - who.pace) / .8f, 0f, 1f);
            raw.rotate(1f, 0f, 0f, 9f * close, AthletePose.CHEST, AthletePose.CHEST);
            raw.rotate(0f, 0f, 1f, 20f * close, AthletePose.ARM_L, AthletePose.FOREARM_L);
            raw.rotate(0f, 0f, 1f, -20f * close, AthletePose.ARM_R, AthletePose.FOREARM_R);
            raw.hipY -= .055f * close;
        }
        ready = MathUtils.lerp(ready, wanted ? MathUtils.clamp((17f - far) / 6f, 0f, 1f) : 0f, Math.min(1f, delta * 3f));
        if (ready < .02f) return;
        float bounce = MathUtils.sin(t * 3.1f + who.look), sway = MathUtils.sin(t * 1.3f);
        other.stand(20f + bounce, 27f + sway * 5f, 40f + bounce * 3f, 23f - sway * 5f, 38f + bounce * 3f, 11f, 2f);
        other.arm(1, 20f + bounce * 4f, 21f, 48f).arm(-1, 16f - bounce * 4f, 21f, 54f);
        raw.blend(other, ready * .72f);
        ground();
    }

    /** Depois de misturar poses, a sola mais baixa volta ao gramado. */
    private void ground() { raw.hipY -= Math.min(raw.sole(1), raw.sole(-1)); }

    // =========================================================
    // COM A BOLA
    // =========================================================

    private void swing(Figure who, PitchCast cast, MotionClips clips, float delta) {
        float yaw = who.strikeYaw;
        if (clips == null) {
            float k = kick, leg = k < 0f ? MathUtils.lerp(-42f, 10f, MathUtils.clamp(1f + k / .16f, 0f, 1f)) : k < .16f ? MathUtils.lerp(10f, 76f, k / .16f) : MathUtils.lerp(76f, 8f, (k - .16f) / .42f);
            raw.stand(k < .05f ? -9f : 8f, 8f, 18f, leg, k < 0f ? 70f * MathUtils.clamp(-k / .16f, .2f, 1f) : 10f, 6f, 16f);
            raw.arm(1, 58f, 56f, 18f).arm(-1, -44f, 48f, 16f);
        } else {
            // cada um tem o seu jeito de bater, e nem toda batida dele sai igual
            int way = Math.floorMod(who.look + strikes * 3, powerful ? 4 : 3);
            if (!powerful) (way == 0 ? clips.tap : clips.pass).read((way == 0 ? TAP_HIT : PASS_HIT) + kick, raw);
            else (way == 0 ? clips.shot : way == 1 ? clips.strike : way == 2 ? clips.blast : clips.drive).read((way == 0 ? SHOT_HIT : way == 1 ? STRIKE_HIT : way == 2 ? BLAST_HIT : DRIVE_HIT) + kick, raw);
        }
        if (leftFooted) raw.mirror();
        // chute forte leva o corpo por cima da bola e a perna sobe mais depois da batida
        if (powerful && kick > 0f) {
            float follow = MathUtils.sin(MathUtils.clamp(kick / .40f, 0f, 1f) * MathUtils.PI);
            int thigh = leftFooted ? AthletePose.THIGH_L : AthletePose.THIGH_R;
            raw.rotate(1f, 0f, 0f, -22f * follow, thigh, thigh + 2);
            raw.rotate(1f, 0f, 0f, 8f * follow, AthletePose.CHEST, AthletePose.CHEST);
        }
        if (who.strikeAt.y > .48f) {
            // de voleio: o tronco deita para o lado de fora e a perna gira na altura da bola
            float over = MathUtils.clamp((who.strikeAt.y - .48f) / .6f, 0f, 1f) * (1f - MathUtils.clamp(Math.abs(kick) / .42f, 0f, 1f)) * (leftFooted ? 1f : -1f);
            int thigh = leftFooted ? AthletePose.THIGH_L : AthletePose.THIGH_R;
            raw.rotate(0f, 0f, 1f, 30f * over, AthletePose.CHEST, AthletePose.FOREARM_R);
            raw.rotate(0f, 0f, 1f, 40f * over, thigh, thigh + 2);
        }
        if (Math.abs(who.strikeAt.x - who.x) < 2.4f && Math.abs(who.strikeAt.z - who.z) < 2.4f) {
            // o corpo chega ao lado da bola na hora certa, mesmo que a marca do roteiro fique um passo atrás
            raw.ankle(leftFooted ? 1 : -1, p);
            float cos = MathUtils.cosDeg(yaw), sin = MathUtils.sinDeg(yaw), fx = p.x, fz = Math.max(.28f, contactZ(clips, who));
            float wantX = who.strikeAt.x - sin * .20f - (fx * cos + fz * sin) * who.height, wantZ = who.strikeAt.z - cos * .20f - (-fx * sin + fz * cos) * who.height;
            float near = kick < 0f ? 1f - MathUtils.clamp(-kick / WIND_UP, 0f, 1f) : 1f - MathUtils.clamp((kick - .12f) / (FOLLOW - .12f), 0f, 1f);
            near = near * near * (3f - 2f * near);
            float dx = MathUtils.clamp(wantX - who.x, -1.3f, 1.3f), dz = MathUtils.clamp(wantZ - who.z, -1.3f, 1.3f);
            shiftX = dx * near; shiftZ = dz * near;
        }
    }

    private float contactZ(MotionClips clips, Figure who) { return !powerful ? .30f : .36f; }

    /** No instante da batida o peito do pé encontra a bola. */
    private void boot(Figure who) {
        float share = kick < 0f ? 1f - MathUtils.clamp(-kick / .11f, 0f, 1f) : 1f - MathUtils.clamp(kick / .07f, 0f, 1f);
        if (share <= 0f) return;
        local(who, who.strikeAt.x, who.strikeAt.y, who.strikeAt.z, p);
        int side = leftFooted ? 1 : -1;
        body.ankle(side, v);
        p.add(0f, .06f, -.17f);
        float miss = p.dst(v);
        if (miss > .75f) return;
        share = share * share * (3f - 2f * share);
        body.step(side, MathUtils.lerp(v.x, p.x, share), MathUtils.lerp(v.y, Math.max(.10f, p.y), share), MathUtils.lerp(v.z, p.z, share), 1f);
    }

    /** Subida de cabeça: agacha, sobe com os braços e ataca a bola com a testa. */
    private void leap(Figure who, PitchCast cast, MotionClips clips, float t) {
        if (clips == null) {
            float up = Math.min(1f, who.lift / .5f);
            raw.stand(-8f, 14f - 20f * up, 14f + 44f * up, 10f + 8f * up, 14f + 30f * up, 7f, -14f).arm(1, 58f, 46f, 62f).arm(-1, 58f, 46f, 62f);
        } else if (who.lift > .03f) {
            clips.jump.read(MathUtils.lerp(.64f, .80f, Math.min(1f, time / .22f)), raw);
            float up = Math.min(1f, who.lift / .35f);
            // pernas recolhidas para trás e braços abertos, para ganhar o espaço
            other.stand(-9f, -10f, 58f, 10f, 44f, 8f, -8f).arm(1, 22f, 66f, 44f).arm(-1, 28f, 62f, 50f);
            raw.blend(other, .75f * up);
            raw.hipY = .90f;
        } else {
            clips.jump.read(1.02f + landed * 1.3f, raw);
            raw.hipY -= Math.min(raw.sole(1), raw.sole(-1));
        }
        raw.head(0f, 1.62f, 0f, p);
        local(who, cast.ball.x, cast.ball.y, cast.ball.z, v);
        float near = 1f - MathUtils.clamp((v.dst(p) - .25f) / .9f, 0f, 1f);
        raw.rotate(1f, 0f, 0f, -16f * Math.min(1f, who.lift * 3f) + 40f * near, AthletePose.CHEST, AthletePose.HEAD);
    }

    // =========================================================
    // GOLEIRO
    // =========================================================

    private void guard(Figure who, float delta, float t) {
        float moving = Math.min(1f, Math.abs(side) / 1.2f), bounce = MathUtils.sin(t * 4.2f);
        shuffle += side * delta / .85f;
        float s = MathUtils.sin(shuffle * MathUtils.PI2), c = MathUtils.cos(shuffle * MathUtils.PI2);
        raw.stand(27f + bounce, 40f, 60f, 40f, 60f, 13f, -2f);
        raw.arm(1, 30f + bounce * 2f, 27f, 62f).arm(-1, 30f - bounce * 2f, 27f, 62f);
        float open = .235f + .012f * bounce;
        raw.hipY = .80f + .012f * bounce - .03f * moving;
        raw.hipX = s * .02f * moving;
        // passos laterais curtos: um pé abre, o outro fecha, sem cruzar
        float left = open + .11f * s * moving, right = -open + .11f * MathUtils.sin(shuffle * MathUtils.PI2 + 2.2f) * moving;
        float upL = Math.max(0f, c) * .07f * moving, upR = Math.max(0f, MathUtils.cos(shuffle * MathUtils.PI2 + 2.2f)) * .07f * moving;
        raw.step(1, left, AthleteRig.ANKLE + upL, .02f, 1f).step(-1, right, AthleteRig.ANKLE + upR, .02f, 1f);
        float forward = who.pace - Math.abs(side);
        if (forward > .6f) {
            stride(who, MotionClips.get(), delta, t, MotionClips.get() == null ? null : MotionClips.get().walk);
            // andando ou recuando, as mãos seguem prontas
            other.set(raw).arm(1, 34f + bounce * 3f, 24f, 66f).arm(-1, 34f - bounce * 3f, 24f, 66f);
            float hands = .7f * (1f - MathUtils.clamp((who.pace - 3.5f) / 2f, 0f, 1f));
            raw.blend(other, hands, AthletePose.ARM_L, AthletePose.FOREARM_R);
        }
    }

    /** Defesa com o pé: a perna do lado da bola abre rente ao chão e as mãos fecham o corpo. */
    private void spread(Figure who, PitchCast cast) {
        if (time == 0f) { local(who, cast.ball.x, cast.ball.y, cast.ball.z, p); way = p.x < 0f ? -1f : 1f; }
        float open = MathUtils.clamp(time / .14f, 0f, 1f) * (1f - MathUtils.clamp((time - .36f) / .19f, 0f, 1f));
        open = open * open * (3f - 2f * open);
        raw.stand(27f, 40f, 60f, 40f, 60f, 13f, 4f);
        raw.arm(1, 30f, 27f + 34f * open, 62f - 40f * open).arm(-1, 30f, 27f + 34f * open, 62f - 40f * open);
        raw.hipY = MathUtils.lerp(.80f, .56f, open);
        raw.hipX = way * .10f * open;
        int out = way > 0f ? 1 : -1;
        raw.step(out, out * MathUtils.lerp(.23f, .92f, open), AthleteRig.ANKLE + .02f, .10f * open, 1f).step(-out, -out * .22f, AthleteRig.ANKLE, -.04f, 1f);
        raw.rotate(0f, 0f, 1f, -out * 12f * open, AthletePose.CHEST, AthletePose.FOREARM_R);
    }

    /** Carrinho: uma perna esticada na bola, a outra dobrada por baixo e a mão apoiada na grama. */
    private void tackle(Figure who, float t) {
        float down = MathUtils.clamp(time / .24f, 0f, 1f);
        down = down * down * (3f - 2f * down);
        boolean left = style(who, 16, 2) == 0;
        raw.stand(MathUtils.lerp(16f, -44f, down), left ? MathUtils.lerp(40f, 84f, down) : MathUtils.lerp(62f, 122f, down), left ? MathUtils.lerp(60f, 9f, down) : MathUtils.lerp(100f, 90f, down),
            left ? MathUtils.lerp(62f, 122f, down) : MathUtils.lerp(40f, 84f, down), left ? MathUtils.lerp(100f, 90f, down) : MathUtils.lerp(60f, 9f, down), 10f, 14f);
        raw.arm(left ? 1 : -1, 46f, 58f, 24f).arm(left ? -1 : 1, -58f, 26f, 8f);
        raw.rotate(0f, 0f, 1f, (left ? -1f : 1f) * 14f * down, AthletePose.CHEST, AthletePose.FOREARM_R);
        raw.hipY = MathUtils.lerp(.78f, .155f, down);
        raw.hipY += Math.max(0f, .02f - Math.min(raw.sole(1), raw.sole(-1))); // nenhum pé entra no chão
        air = 0f;
    }

    /** Lateral com as duas mãos por trás da cabeça; o goleiro solta com uma só, por cima do ombro. */
    private void hurl(Figure who, PitchCast cast, MotionClips clips, float t) {
        still(clips, t);
        float dx = cast.ball.x - x(who), dz = cast.ball.z - z(who);
        boolean gone = dx * dx + dz * dz > .9f * .9f;
        if (!gone) released = 0f; else released += Math.min(.05f, time - before);
        before = time;
        float draw = MathUtils.clamp(time / .30f, 0f, 1f), whip = MathUtils.clamp(released / .16f, 0f, 1f), rest = MathUtils.clamp((released - .30f) / .5f, 0f, 1f);
        if (who.guards != 0f && clips != null) {
            clips.hurl.read(gone ? .76f + released : .60f * draw, other);
            raw.blend(other, 1f - rest);
            return;
        }
        other.stand(MathUtils.lerp(-13f * draw, 24f, whip), 14f, 16f, -12f, 12f, 5f, MathUtils.lerp(-6f, 6f, whip));
        other.head(0f, 1.80f, MathUtils.lerp(-.16f, .34f, whip), p);
        float high = MathUtils.lerp(p.y + .06f, 1.42f, whip);
        other.reach(1, .13f, high, p.z, .52f, 1.72f, .10f, 1f).reach(-1, -.13f, high, p.z, -.52f, 1.72f, .10f, 1f);
        raw.blend(other, draw * (1f - rest));
    }
    private float released, before;

    private void dive(Figure who, float delta) {
        // o passo de ajuste antes do voo pode ser para o outro lado: o rumo só se firma quando o corpo já partiu
        if (time == 0f || time < .22f && side * way < -.3f) way = side < 0f ? -1f : 1f;
        // bola rasteira: ele cai quase colado ao chão; no ângulo, voa mais em pé e com a mão de cima
        if (time == 0f) tall = aloft; else if (time < .26f) tall = MathUtils.lerp(tall, aloft, Math.min(1f, delta * 14f));
        tilt = time == 0f ? 0f : MathUtils.lerp(tilt, way, 1f - (float) Math.exp(-delta * 16f));
        float up = MathUtils.clamp(time / .24f, 0f, 1f), down = MathUtils.clamp(landed / .14f, 0f, 1f);
        up = up * up * (3f - 2f * up);
        boolean left = way > 0f;
        // a perna de baixo empurra e estica; a de cima sobe dobrada
        float low = MathUtils.lerp(46f, 4f, up), lowKnee = MathUtils.lerp(78f, 8f, up), high = MathUtils.lerp(40f, 52f, up), highKnee = MathUtils.lerp(56f, 74f, up);
        raw.stand(MathUtils.lerp(20f, 2f, up), left ? low : high, left ? lowKnee : highKnee, left ? high : low, left ? highKnee : lowKnee, MathUtils.lerp(10f, 0f, down), -8f);
        raw.arm(1, MathUtils.lerp(60f, 166f, up), left ? 4f : 10f, 14f).arm(-1, MathUtils.lerp(60f, 166f, up), left ? 10f : 4f, 14f);
        float roll = tilt * MathUtils.lerp(24f, MathUtils.lerp(86f, 66f, tall), up) + way * (7f + 14f * tall) * down;
        float stood = raw.hipY;
        raw.rotate(0f, 0f, 1f, -roll, 0, AthletePose.PARTS - 1);
        raw.rotate(0f, 1f, 0f, tilt * 10f * up, AthletePose.CHEST, AthletePose.FOREARM_R);
        raw.hipX = tilt * .22f * up;
        raw.hipY = MathUtils.lerp(stood * .92f, .165f + .10f * tall * (1f - down), up);
        air = who.lift * MathUtils.lerp(.35f, 1f, up);
    }
    private float way = 1f, tilt, tall, aloft;
    private int strikes;

    /** As mãos procuram a bola enquanto ela passa perto. */
    private void gloves(Figure who, PitchCast cast, float far) {
        aloft = MathUtils.clamp((cast.ball.y - .45f) / 1.5f, 0f, 1f);
        if (who.mood != Mood.KEEPER && who.mood != Mood.THROW || far > 3f) return;
        local(who, cast.ball.x, cast.ball.y - 0f, cast.ball.z, p);
        body.chest(0f, 1.34f, .05f, v);
        float gap = p.dst(v);
        float share = 1f - MathUtils.clamp((gap - .72f) / .75f, 0f, 1f);
        if (p.z < -.15f) share *= Math.max(0f, 1f + (p.z + .15f) / .3f);
        if (share <= 0f) return;
        share = share * share * (3f - 2f * share);
        // as palmas ficam atrás da bola, uma de cada lado
        boolean lying = act == Act.DIVE;
        float ax = lying ? 0f : .115f, ay = lying ? .105f : 0f;
        if (lying && tall > .72f && style(who, 17, 3) > 0) { body.reach(way > 0f ? -1 : 1, p.x, p.y - .06f, p.z - .05f, share); return; }
        body.reach(1, p.x + ax, p.y + ay * -way, p.z - .05f, share).reach(-1, p.x - ax, p.y - ay * -way, p.z - .05f, share);
    }

    // =========================================================
    // FESTA, TRISTEZA E ARBITRAGEM
    // =========================================================

    private void jubilee(Figure who, MotionClips clips, float delta, float t) {
        int style = who.run >= 0 ? who.run : festive(who, 3, 8), wave = who.party >= 0 && who.party < 12 ? who.party : festive(who, 4, 12);
        if (who.party >= 0) t -= who.seed; // ensaiado: todos no mesmo tempo
        boolean flying = who.mood == Mood.FLY;
        if (who.pace > 1.6f || flying) {
            stride(who, clips, delta, t, clips == null ? null : clips.strut);
            if (flying && style == 1) { // aviãozinho
                float bank = 13f * MathUtils.sin(t * 2.4f);
                raw.arm(1, 4f, 86f, 3f).arm(-1, 4f, 86f, 3f);
                raw.rotate(0f, 0f, 1f, bank, AthletePose.CHEST, AthletePose.FOREARM_R);
            } else if (flying && style == 2) { // dedo para o alto, correndo
                raw.arm(-1, 168f, 12f, 6f);
            } else if (flying && style == 3) { // dedo na boca, pedindo silêncio
                raw.head(0f, 1.52f, .17f, p);
                raw.reach(-1, p.x - .01f, p.y, p.z, -.46f, 1.22f, .18f, 1f);
                raw.arm(1, 30f, 46f, 30f);
            } else if (flying && style == 4) { // beija o escudo e mostra para a torcida
                float kiss = MathUtils.clamp(MathUtils.sin(t * 2.2f) * 3f + .5f, 0f, 1f);
                raw.chest(.06f, 1.30f, .15f, p);
                raw.head(0f, 1.51f, .17f, v);
                p.lerp(v, kiss);
                raw.reach(1, p.x, p.y, p.z, .50f, 1.14f, .16f, 1f);
                raw.arm(-1, 150f, 24f, 22f);
            } else if (flying && style == 5) cradle(t);
            else if (flying && style == 6) { // gira o braço como um moinho
                raw.arm(-1, t * 620f % 360f, 14f, 8f).arm(1, 40f, 50f, 30f);
            } else if (flying) { // braços abertos para a torcida
                float pump = MathUtils.sin(t * 5f) * 7f;
                raw.arm(1, 52f + pump, 58f, 18f).arm(-1, 52f + pump, 58f, 18f);
                raw.rotate(1f, 0f, 0f, -7f, AthletePose.CHEST, AthletePose.HEAD);
            } else if (wave % 5 < 3) raw.arm(1, 158f + 10f * MathUtils.sin(t * 9f), 22f, 16f).arm(-1, 158f - 10f * MathUtils.sin(t * 9f), 22f, 16f);
            else raw.arm(-1, 150f + 12f * MathUtils.sin(t * 8f), 12f, 40f);
            return;
        }
        // na roda da comemoração o corpo já pula sozinho
        air = 0f;
        if (wave == 0 && clips != null) { // soca o ar
            clips.idle.read(t, raw);
            float beat = MathUtils.sin(t * 6.5f), punch = Math.max(0f, beat);
            raw.rotate(1f, 0f, 0f, 14f - 16f * punch, AthletePose.CHEST, AthletePose.CHEST);
            raw.leg(1, 24f, 34f - 10f * punch, 12f).leg(-1, 14f, 30f - 10f * punch, 12f);
            raw.arm(1, 6f + 16f * punch, 22f, 84f).arm(-1, 14f + 150f * punch, 20f, 104f - 92f * punch);
            ground();
            return;
        }
        if (wave == 5 && clips != null) { clips.dance.read(t, raw); return; }
        if (wave == 6 && clips != null) { clips.wave.read(t, raw); return; }
        if (wave == 7) { still(clips, t); cradle(t); return; }
        if (wave == 8) { // coração com as mãos
            still(clips, t);
            raw.chest(0f, 1.42f, .36f, p);
            raw.reach(1, p.x + .045f, p.y, p.z, .52f, 1.12f, .20f, 1f).reach(-1, p.x - .045f, p.y, p.z, -.52f, 1.12f, .20f, 1f);
            return;
        }
        if (wave == 9) { // continência
            still(clips, t);
            raw.head(-.12f, 1.70f, .06f, p);
            raw.reach(-1, p.x - .02f, p.y, p.z, -.56f, 1.46f, .10f, 1f);
            return;
        }
        if (wave == 10) { // parado, braços cruzados e queixo erguido
            still(clips, t);
            fold(1f);
            raw.rotate(1f, 0f, 0f, -10f, AthletePose.HEAD, AthletePose.HEAD);
            return;
        }
        if (wave == 11) { // os dois dedos para o céu
            still(clips, t);
            raw.arm(1, 166f, 16f, 6f).arm(-1, 166f, 16f, 6f);
            raw.rotate(1f, 0f, 0f, -26f, AthletePose.HEAD, AthletePose.HEAD);
            return;
        }
        float hop = t * (5.4f + (who.look % 3) * .5f), up = Math.max(0f, MathUtils.sin(hop)), dip = Math.max(0f, -MathUtils.sin(hop));
        raw.stand(3f + dip * 14f - up * 5f, 8f + dip * 24f + up * 6f, 14f + dip * 44f + up * 34f, 6f + dip * 24f, 12f + dip * 44f + up * 20f, 7f, -8f);
        if (wave == 1) raw.arm(1, 150f + up * 22f, 26f, 30f - up * 22f).arm(-1, 150f + up * 22f, 26f, 30f - up * 22f);
        else if (wave == 2) raw.arm(1, 96f + up * 74f, 20f, 70f - up * 60f).arm(-1, 40f, 26f, 60f);
        else if (wave == 3) raw.arm(1, 70f, 60f, 22f).arm(-1, 160f + up * 12f, 16f, 12f);
        else raw.arm(1, 88f + up * 24f, 34f, 74f).arm(-1, 88f + up * 24f, 34f, 74f);
        air = up * (.17f + .02f * (who.look % 5));
    }

    /** Embala um bebê nos braços, de um lado para o outro. */
    private void cradle(float t) {
        float sway = .13f * MathUtils.sin(t * 4.2f);
        raw.chest(0f, 1.14f, .34f, p);
        raw.reach(1, p.x + sway - .10f, p.y - .02f, p.z, .50f, .98f, .08f, 1f).reach(-1, p.x + sway + .10f, p.y + .03f, p.z + .03f, -.50f, .98f, .08f, 1f);
        raw.rotate(0f, 0f, 1f, -sway * 60f, AthletePose.CHEST, AthletePose.FOREARM_R);
    }

    private void slide(float t) {
        float down = MathUtils.clamp(time / .32f, 0f, 1f), breath = MathUtils.sin(t * 5f);
        down = down * down * (3f - 2f * down);
        raw.stand(-12f + 3f * breath, 12f, MathUtils.lerp(40f, 112f, down), 6f, MathUtils.lerp(30f, 108f, down), 13f, -14f);
        raw.arm(1, 34f + breath * 6f, 66f, 26f).arm(-1, 34f + breath * 6f, 66f, 26f);
        tuck();
    }

    private void kneel(Figure who, float t) {
        float breath = MathUtils.sin(t * 2f);
        if (style(who, 7, 2) == 0) {
            raw.stand(40f + breath * 2f, 34f, 146f, 34f, 146f, 9f, 34f);
            tuck();
            raw.knee(1, p); raw.reach(1, p.x, p.y + .07f, p.z - .06f, 1f);
            raw.knee(-1, p); raw.reach(-1, p.x, p.y + .07f, p.z - .06f, 1f);
        } else { // rosto entre as mãos
            raw.stand(30f + breath * 2f, 30f, 142f, 30f, 142f, 9f, 44f);
            tuck();
            raw.head(0f, 1.62f, .10f, p);
            raw.reach(1, p.x + .06f, p.y, p.z + .02f, .24f, .30f, .55f, 1f).reach(-1, p.x - .06f, p.y, p.z + .02f, -.24f, .30f, .55f, 1f);
        }
    }

    /** De joelhos o peito do pé encosta na grama. */
    private void tuck() {
        for (int foot = AthletePose.FOOT_L; foot <= AthletePose.FOOT_R; foot += AthletePose.FOOT_R - AthletePose.FOOT_L) raw.turn[foot].set(Vector3.X, 158f);
        raw.ground();
        raw.hipY -= .01f;
    }

    private void wall(Figure who, float t) {
        float up = Math.min(1f, who.lift / .25f), nerves = MathUtils.sin(t * 2.6f + who.look);
        raw.stand(9f + nerves - 8f * up, 9f + 5f * up, 18f + 32f * up, 9f, 18f + 24f * up, 3f, 2f - 10f * up);
        raw.hip(1, p);
        raw.reach(1, .035f, p.y - .03f, .17f, .42f, 1.02f, .06f, 1f).reach(-1, -.035f, p.y - .05f, .19f, -.42f, 1.02f, .06f, 1f);
    }

    private void sorrow(Figure who, MotionClips clips, float delta, float t) {
        stride(who, clips, delta, t, clips == null ? null : clips.trudge);
        int style = style(who, 8, 7);
        float still = 1f - MathUtils.clamp((who.pace - .1f) / .7f, 0f, 1f), breath = MathUtils.sin(t * 1.9f);
        if (still > 0f && style == 1) { // mãos na cabeça
            raw.head(0f, 1.74f, 0f, p);
            raw.reach(1, p.x + .085f, p.y, p.z, .55f, 1.62f, -.02f, still).reach(-1, p.x - .085f, p.y, p.z, -.55f, 1.62f, -.02f, still);
        } else if (still > 0f && style == 2) { // apoiado nos joelhos
            other.stand(56f + breath * 3f, 34f, 34f, 30f, 32f, 9f, 40f);
            other.knee(1, p); other.reach(1, p.x + .02f, p.y + .10f, p.z + .03f, 1f);
            other.knee(-1, p); other.reach(-1, p.x - .02f, p.y + .10f, p.z + .03f, 1f);
            raw.blend(other, still);
        } else if (still > 0f && style == 3 && clips != null) { // mãos na cintura
            clips.hips.read(t, other);
            for (int side = 1; side >= -1; side -= 2) {
                other.hip(side, p);
                other.reach(side, side * .165f, p.y + .13f, .02f, side * .50f, 1.12f, -.16f, 1f);
            }
            raw.blend(other, still);
        } else if (still > 0f && style == 4) { // de cócoras, olhando para o chão
            other.stand(38f + breath * 2f, 96f, 128f, 88f, 122f, 13f, 34f);
            other.knee(1, p); other.knee(-1, v);
            other.reach(1, p.x - .05f, p.y + .06f, p.z + .10f, 1f).reach(-1, v.x + .05f, v.y + .06f, v.z + .10f, 1f);
            raw.blend(other, still);
        } else if (still > 0f && style == 5) { // esconde o rosto na camisa
            raw.head(0f, 1.60f, .13f, p);
            raw.reach(1, p.x + .05f, p.y, p.z, .40f, 1.22f, .20f, still).reach(-1, p.x - .05f, p.y, p.z, -.40f, 1.22f, .20f, still);
        }
        raw.rotate(1f, 0f, 0f, style == 1 ? 4f : style == 6 ? -24f * still + 10f * (1f - still) : 17f, AthletePose.HEAD, AthletePose.HEAD);
        raw.rotate(1f, 0f, 0f, 4f + breath, AthletePose.CHEST, AthletePose.CHEST);
        if (still > 0f && who.lift < .01f) ground();
    }

    // ---- quem está em volta do campo ----

    /** Altura do assento do banco de reservas acima da sola. */
    static final float SEAT = .47f;

    /** Reserva no banco: recostado, de braços cruzados ou com os cotovelos nos joelhos, e o corpo acompanha o lance. */
    private void sit(Figure who, PitchCast cast, float t) {
        int style = style(who, 9, 4);
        float breath = MathUtils.sin(t * 1.7f), tap = style == 3 ? Math.max(0f, MathUtils.sin(t * 9f)) * 5f : 0f;
        raw.stand(style == 0 ? 38f + breath : style == 3 ? 30f + breath : -8f + breath, 84f, 92f, 86f, 78f + tap, style == 2 ? 13f : 7f, 0f);
        raw.hipY = SEAT + .09f;
        raw.knee(1, p); raw.knee(-1, v);
        if (style == 0 || style == 3) { // debruçado, mãos juntas à frente
            raw.reach(1, .03f, p.y + .10f, p.z + .04f, .34f, p.y + .05f, p.z - .10f, 1f).reach(-1, -.03f, p.y + .11f, p.z + .06f, -.34f, p.y + .05f, p.z - .10f, 1f);
        } else if (style == 1) fold(1f);
        else raw.reach(1, p.x, p.y + .09f, p.z - .08f, .42f, .80f, .10f, 1f).reach(-1, v.x, v.y + .09f, v.z - .08f, -.42f, .80f, .10f, 1f);
    }

    /** Braços cruzados no peito. */
    private void fold(float share) {
        raw.chest(0f, 1.20f, .19f, p);
        raw.reach(1, p.x - .13f, p.y + .02f, p.z + .02f, .40f, p.y - .08f, .06f, share).reach(-1, p.x + .13f, p.y - .01f, p.z + .055f, -.40f, p.y - .10f, .06f, share);
    }

    /** Técnico na área técnica: a cada poucos segundos muda de gesto, sempre passando pela postura de espera. */
    private void instruct(Figure who, PitchCast cast, MotionClips clips, float delta, float t) {
        walkOrIdle(who, clips, delta, t);
        float span = 3.4f, at = t / span + who.look * .37f, inside = at - MathUtils.floor(at);
        float share = MathUtils.clamp(Math.min(inside, 1f - inside) * 7f, 0f, 1f) * (1f - MathUtils.clamp((who.pace - .3f) / .8f, 0f, 1f));
        share = share * share * (3f - 2f * share);
        if (share <= 0f) return;
        switch (Math.floorMod(MathUtils.floor(at) * 7 + who.look, 8)) {
            case 0: fold(share); break;
            case 1: // mãos em concha para gritar
                raw.head(0f, 1.58f, .12f, p);
                raw.reach(1, p.x + .06f, p.y, p.z + .02f, .42f, 1.30f, .16f, share).reach(-1, p.x - .06f, p.y, p.z + .02f, -.42f, 1.30f, .16f, share);
                break;
            case 2: // aponta onde quer o time
                raw.shoulder(-1, v);
                raw.reach(-1, v.x - .22f, v.y + .06f + .05f * MathUtils.sin(t * 7f), v.z + .50f, -.6f, 1.2f, 0f, share);
                break;
            case 3: { // pede calma, com as palmas para baixo
                float press = .05f * MathUtils.sin(t * 6f);
                raw.reach(1, .26f, 1.10f + press, .42f, .55f, 1.06f, .05f, share).reach(-1, -.26f, 1.10f + press, .42f, -.55f, 1.06f, .05f, share);
                break;
            }
            case 4: // olha o relógio
                raw.chest(0f, 1.24f, .30f, p);
                raw.reach(1, p.x - .02f, p.y, p.z, .50f, 1.05f, .16f, share);
                raw.rotate(1f, 0f, 0f, 14f * share, AthletePose.HEAD, AthletePose.HEAD);
                break;
            case 5: // manda o time subir
                raw.shoulder(1, v);
                raw.reach(1, v.x + .10f, v.y + .10f + .26f * Math.abs(MathUtils.sin(t * 4.5f)), v.z + .36f, .6f, 1.1f, 0f, share);
                break;
            case 6: // braços abertos, sem acreditar
                other.set(raw).arm(1, 44f, 54f, 30f).arm(-1, 44f, 54f, 30f);
                raw.blend(other, share, AthletePose.ARM_L, AthletePose.FOREARM_R);
                raw.rotate(1f, 0f, 0f, -8f * share, AthletePose.HEAD, AthletePose.HEAD);
                break;
            default: // mãos na cintura
                for (int side = 1; side >= -1; side -= 2) {
                    raw.hip(side, p);
                    raw.reach(side, side * .175f, p.y + .12f, .03f, side * .52f, 1.12f, -.14f, share);
                }
                break;
        }
    }

    /** Fotógrafo com um joelho no chão e a câmera no rosto. */
    private void crouch(Figure who, float t) {
        float breath = MathUtils.sin(t * 1.6f + who.look);
        raw.stand(9f + breath, 86f, 94f, -6f, 92f, 7f, 4f);
        raw.head(0f, 1.63f, .17f, p);
        raw.reach(1, p.x + .045f, p.y - .03f, p.z + .07f, .30f, .92f, .22f, 1f).reach(-1, p.x - .055f, p.y - .01f, p.z, -.36f, .98f, .10f, 1f);
    }

    /** Leva a mão ao bolso do peito e ergue o cartão. */
    private void card(MotionClips clips, float t) {
        still(clips, t);
        float draw = MathUtils.clamp(time / .22f, 0f, 1f), raise = MathUtils.clamp((time - .24f) / .30f, 0f, 1f);
        draw = draw * draw * (3f - 2f * draw);
        raise = raise * raise * (3f - 2f * raise);
        raw.rotate(1f, 0f, 0f, -4f * raise, AthletePose.CHEST, AthletePose.CHEST);
        raw.chest(.06f, 1.30f, .135f, p);
        raw.shoulder(-1, v);
        v.add(-.07f, .605f, .10f);
        p.lerp(v, raise);
        // por fora, para a mão não atravessar o rosto
        p.x -= MathUtils.sin(raise * MathUtils.PI) * .22f; p.z += MathUtils.sin(raise * MathUtils.PI) * .22f;
        raw.reach(-1, p.x, p.y, p.z, -.60f, MathUtils.lerp(1.10f, 1.5f, raise), .16f, draw);
    }

    /** Uma mão no apito, a outra aponta o centro do campo. */
    private void whistle(MotionClips clips, float t) {
        still(clips, t);
        raw.head(0f, 1.585f, .13f, p);
        raw.reach(1, p.x + .03f, p.y - .01f, p.z, .52f, 1.20f, .16f, 1f);
        float point = MathUtils.clamp((time - .35f) / .35f, 0f, 1f);
        point = point * point * (3f - 2f * point);
        raw.shoulder(-1, v);
        raw.reach(-1, v.x - .16f, v.y + .34f, v.z + .46f, -.5f, 1.2f, 0f, point);
    }

    private void still(MotionClips clips, float t) {
        if (clips == null) raw.stand(2f, 3f, 6f, 1f, 5f, 6f, 0f).arm(1, 4f, 11f, 16f).arm(-1, 4f, 11f, 16f);
        else clips.idle.read(t, raw);
    }

    // =========================================================
    // OLHAR, INCLINAÇÃO E PÉS
    // =========================================================

    private void aim(Figure who, PitchCast cast, float delta, float far, boolean first) {
        boolean lying = act == Act.DOWN || act == Act.GET_UP || act == Act.KNEEL || act == Act.DIVE || act == Act.CROUCH || act == Act.TACKLE || act == Act.FLIP;
        if (!lying) {
            float share = act == Act.KICK ? .5f : 1f, run = who.pace < .4f && act != Act.JUBILEE ? .4f : 1f;
            body.tilt(1f, 0f, leanZ * share * run).tilt(0f, 1f, -leanX * share * run);
        }
        boolean busy = lying || act == Act.SLIDE || act == Act.WHISTLE || act == Act.HUG || who.mood == Mood.DEJECTED || who.mood == Mood.CELEBRATE || who.mood == Mood.FLY;
        float yaw = 0f, pitch = 0f;
        if (!busy) {
            Vector3 to = who.gaze != null ? who.gaze : cast.ball;
            float y = who.gaze != null ? PitchCast.GROUND + 1.6f : Math.max(to.y, .3f);
            local(who, to.x, y, to.z, p);
            float flat = (float) Math.sqrt(p.x * p.x + p.z * p.z);
            yaw = MathUtils.clamp(MathUtils.atan2(p.x, p.z) * MathUtils.radiansToDegrees, -72f, 72f);
            if (p.z < -.2f && Math.abs(p.x) < 1f) yaw = 0f;
            pitch = MathUtils.clamp(MathUtils.atan2(1.62f - p.y, Math.max(.35f, flat)) * MathUtils.radiansToDegrees, -42f, 48f);
        }
        float pull = first ? 1f : Math.min(1f, delta * 7.5f);
        lookYaw = MathUtils.lerp(lookYaw, yaw, pull);
        lookPitch = MathUtils.lerp(lookPitch, pitch, pull);
        if (busy) return;
        boolean kicking = act == Act.KICK;
        float torso = kicking || act == Act.WALL ? 0f : lookYaw * .22f;
        body.rotate(0f, 1f, 0f, torso, AthletePose.CHEST, act == Act.CARD || act == Act.SIT ? AthletePose.CHEST : AthletePose.FOREARM_R);
        // os olhos completam o que o pescoço não gira
        q.set(Vector3.Y, lookYaw * .92f).mul(residueLook.set(Vector3.X, lookPitch * .78f));
        AthletePose.mix(body.turn[AthletePose.HEAD], q, kicking ? .6f : .82f);
    }
    private final Quaternion residueLook = new Quaternion();

    /** O pé que toca o chão fica onde pisou; o joelho absorve a diferença. */
    private void stand(Figure who, float delta) {
        if (act == Act.SIT) return;
        boolean planted = air < .03f && act != Act.CROUCH && act != Act.DOWN && act != Act.GET_UP && act != Act.DIVE && act != Act.KNEEL && act != Act.SLIDE && act != Act.TACKLE && act != Act.FLIP;
        if (!planted) { locked[0] = locked[1] = false; slipX[0] = slipX[1] = slipZ[0] = slipZ[1] = 0f; if (act == Act.GET_UP) lift(); return; }
        float cos = MathUtils.cosDeg(who.yaw), sin = MathUtils.sinDeg(who.yaw), size = who.height, x = x(who), z = z(who);
        float fade = (float) Math.exp(-delta * 13f), leash = who.pace > 4f ? .34f : .26f;
        for (int foot = 0; foot < 2; foot++) {
            int side = foot == 0 ? 1 : -1;
            body.pad(side, p);
            float worldX = x + (p.x * cos + p.z * sin) * size, worldZ = z + (-p.x * sin + p.z * cos) * size;
            boolean swinging = act == Act.KICK && side == (leftFooted ? 1 : -1);
            boolean touches = !swinging && p.y < (locked[foot] ? SOLE + .02f : SOLE);
            if (touches && locked[foot]) {
                float dx = lockX[foot] - worldX, dz = lockZ[foot] - worldZ;
                if (dx * dx + dz * dz > leash * leash) locked[foot] = false;
                else { slipX[foot] = dx; slipZ[foot] = dz; }
            } else if (touches && slipX[foot] * slipX[foot] + slipZ[foot] * slipZ[foot] < .004f) {
                locked[foot] = true;
                lockX[foot] = worldX + slipX[foot]; lockZ[foot] = worldZ + slipZ[foot];
            } else locked[foot] = false;
            if (!locked[foot]) { slipX[foot] *= fade; slipZ[foot] *= fade; }
            float dx = slipX[foot], dz = slipZ[foot], sole = body.sole(side), up = Math.max(0f, -sole);
            if (dx * dx + dz * dz < .000004f && up < .001f) continue;
            body.ankle(side, p);
            body.step(side, p.x + (dx * cos - dz * sin) / size, p.y + up, p.z + (dx * sin + dz * cos) / size, 1f);
        }
    }

    private void lift() {
        float low = Math.min(body.sole(1), body.sole(-1));
        if (low < 0f) body.hipY -= low;
    }

    /** Do campo para o corpo: +z à frente, pés em zero e tamanho 1. */
    private Vector3 local(Figure who, float x, float y, float z, Vector3 out) {
        float dx = x - x(who), dz = z - z(who), cos = MathUtils.cosDeg(who.yaw), sin = MathUtils.sinDeg(who.yaw);
        return out.set((dx * cos - dz * sin) / who.height, (y - PitchCast.GROUND - air) / who.height, (dx * sin + dz * cos) / who.height);
    }
}
