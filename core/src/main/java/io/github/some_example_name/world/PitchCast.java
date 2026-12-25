package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Quem está em campo na cena 3D, em metros a partir do centro. Quem dirige a cena
 * só informa onde cada um está e o que sente; a passada, o chute, o salto e a
 * direção do corpo saem do próprio movimento.
 */
public final class PitchCast {
    /** Altura do gramado na maquete do estádio. */
    public static final float GROUND = .10f;
    public static final float HALF_LENGTH = 52.5f, HALF_WIDTH = 34f, GOAL_HALF = 3.66f, GOAL_HEIGHT = 2.44f, BALL = .11f;

    public enum Mood { PLAY, KEEPER, WALL, CELEBRATE, FLY, DEJECTED, KNEEL, FALLEN, CARD, WHISTLE, CLAP, HUG }

    static final int LEAN = 0, HIP_L = 1, KNEE_L = 2, HIP_R = 3, KNEE_R = 4, SPREAD = 5, ARM_L = 6, OUT_L = 7, ELBOW_L = 8,
        ARM_R = 9, OUT_R = 10, ELBOW_R = 11, HEAD = 12, ROLL = 13, PITCH = 14, RISE = 15, ANGLES = 16;

    /** Uniforme já pronto para pintar. */
    public static final class Kit {
        final Color shirt, trim, shorts, socks, number, gloves;
        /** Desenho da camisa do clube; nulo deixa a camisa lisa. */
        public String print;
        public Kit(Color shirt, Color trim, Color shorts, Color socks, Color number, Color gloves) {
            this.shirt = shirt; this.trim = trim; this.shorts = shorts; this.socks = socks; this.number = number; this.gloves = gloves;
        }
    }

    public static final class Figure {
        public boolean visible;
        public float x, z, lift, yaw;
        public Kit kit;
        public Color skin = Color.TAN, hair = Color.BLACK, eyes = Color.BROWN, card;
        /** Corte de cabelo, um dos {@code AthleteModel.STYLES}. */
        public int hairStyle = 2, number;
        /** 0 sem barba, 1 por fazer, 2 bigode, 3 cavanhaque, 4 cheia, 5 comprida, 6 costeletas. */
        public int beard;
        /** Fio crespo ou cacheado nos cortes que aceitam os dois. */
        public boolean curly;
        /** Rosto, de -1 a 1: largura, mandíbula, queixo, largura do nariz, ponta do nariz, lábios e abertura dos olhos. */
        public final float[] face = new float[7];
        /** De 0 (jovem) a 1 (veterano), e a força das sardas. */
        public float age = .2f, freckles;
        /** Semente do rosto e do porte físico. */
        public int look;
        public float height = 1f;
        public Mood mood = Mood.PLAY;
        /** Para onde olha parado; nulo acompanha a bola. */
        public Vector3 gaze;

        final float[] pose = new float[ANGLES], goal = new float[ANGLES];
        float seed, speed, moveX, moveZ, stride, kick = 9f, dive;
        private float lastX, lastZ;
        private boolean placed;

        public void at(float x, float z) { this.x = x; this.z = z; }
        public float getSpeed() { return speed; }
        public boolean isKicking() { return kick < .5f; }
    }

    public final Figure[] figures = new Figure[23];
    public final Vector3 ball = new Vector3(0f, GROUND + BALL, 0f);
    public boolean ballVisible = true;
    private final Vector3 lastBall = new Vector3();
    float ballSpin, clock;
    private float ballSpeed;
    private boolean fresh = true;
    /** Rede balançando: gol de qual lado, onde e há quanto tempo. */
    float netSide, netY, netZ, netAge = 99f;

    public PitchCast() {
        for (int i = 0; i < figures.length; i++) {
            figures[i] = new Figure();
            figures[i].look = i;
            figures[i].seed = SceneParts.random(i * 7 + 3) * 6f;
        }
    }

    public Figure team(boolean home, int slot) { return figures[(home ? 0 : 11) + slot]; }
    public Figure referee() { return figures[22]; }
    public float getBallSpeed() { return ballSpeed; }

    /** Corte de cena: ninguém corre do lugar antigo para o novo. */
    public void cut() {
        fresh = true;
        netAge = 99f;
        for (Figure figure : figures) { figure.placed = false; figure.kick = 9f; figure.dive = 0f; }
    }

    public void shakeNet(float side, float y, float z) { netSide = side; netY = y; netZ = z; netAge = 0f; }
    public boolean isNetMoving() { return netAge < 2.5f; }

    /** Descobre velocidade, direção e gesto de cada um a partir do que mudou desde o último passo. */
    public void update(float delta) {
        if (delta <= 0f) return;
        clock += delta;
        netAge += delta;
        float before = ballSpeed;
        if (fresh) { lastBall.set(ball); before = ballSpeed = 0f; }
        else ballSpeed = lastBall.dst(ball) / delta;
        ballSpin += ballSpeed * delta / BALL * MathUtils.radiansToDegrees * .5f;
        boolean struck = !fresh && ballSpeed > 8f && before < ballSpeed * .55f && ball.y < 1.2f;
        Figure striker = null;
        if (struck) {
            float nearest = 2.4f * 2.4f;
            for (Figure figure : figures) {
                float dx = figure.x - lastBall.x, dz = figure.z - lastBall.z, d = dx * dx + dz * dz;
                if (figure.visible && figure != referee() && d < nearest) { nearest = d; striker = figure; }
            }
        }
        for (Figure figure : figures) if (figure.visible) move(figure, delta, figure == striker);
        lastBall.set(ball);
        fresh = false;
    }

    private void move(Figure who, float delta, boolean strikes) {
        boolean first = !who.placed;
        if (first) { who.lastX = who.x; who.lastZ = who.z; who.moveX = who.moveZ = who.speed = 0f; who.placed = true; }
        float pull = Math.min(1f, delta * 10f);
        who.moveX = MathUtils.lerp(who.moveX, (who.x - who.lastX) / delta, pull);
        who.moveZ = MathUtils.lerp(who.moveZ, (who.z - who.lastZ) / delta, pull);
        who.speed = (float) Math.sqrt(who.moveX * who.moveX + who.moveZ * who.moveZ);
        who.lastX = who.x; who.lastZ = who.z;
        who.kick = strikes ? 0f : who.kick + delta;
        // passada curta andando e longa correndo
        who.stride += Math.min(who.speed, 9f) * delta / MathUtils.lerp(.75f, 1.35f, MathUtils.clamp(who.speed / 7f, 0f, 1f)) * 180f;

        float lookX = who.gaze != null ? who.gaze.x - who.x : ball.x - who.x, lookZ = who.gaze != null ? who.gaze.z - who.z : ball.z - who.z;
        boolean keeper = who.mood == Mood.KEEPER, still = who.mood == Mood.FALLEN || who.mood == Mood.KNEEL;
        boolean running = who.speed > (keeper ? 6f : 1.1f) && who.dive < .05f && who.mood != Mood.WALL;
        if (running) { lookX = who.moveX; lookZ = who.moveZ; }
        if (!still && lookX * lookX + lookZ * lookZ > .04f) {
            float wanted = MathUtils.atan2(lookX, lookZ) * MathUtils.radiansToDegrees;
            float turn = ((wanted - who.yaw) % 360f + 540f) % 360f - 180f;
            who.yaw += first ? turn : turn * Math.min(1f, delta * (running ? 9f : 6f));
        }

        aim(who);
        float quick = who.kick < .5f ? 26f : who.mood == Mood.CARD || who.mood == Mood.WHISTLE ? 9f : 15f;
        float blend = first ? 1f : Math.min(1f, delta * quick);
        for (int i = 0; i < ANGLES; i++) who.pose[i] = MathUtils.lerp(who.pose[i], who.goal[i], blend);
    }

    private static void set(float[] pose, float lean, float hipL, float kneeL, float hipR, float kneeR, float spread) {
        pose[LEAN] = lean; pose[HIP_L] = hipL; pose[KNEE_L] = kneeL; pose[HIP_R] = hipR; pose[KNEE_R] = kneeR; pose[SPREAD] = spread;
        pose[HEAD] = pose[ROLL] = pose[PITCH] = pose[RISE] = 0f;
    }

    private static void arms(float[] pose, float armL, float outL, float elbowL, float armR, float outR, float elbowR) {
        pose[ARM_L] = armL; pose[OUT_L] = outL; pose[ELBOW_L] = elbowL; pose[ARM_R] = armR; pose[OUT_R] = outR; pose[ELBOW_R] = elbowR;
    }

    private void aim(Figure who) {
        float[] pose = who.goal;
        float t = clock + who.seed, breath = MathUtils.sin(t * 2.1f);
        gait(who, pose, t, breath);
        if (who.kick < .50f) { kick(who, pose); return; }
        switch (who.mood) {
            case KEEPER: keeper(who, pose, t); return;
            case FALLEN:
                set(pose, 14f, 62f + breath * 5f, 96f, 26f, 52f, 9f);
                arms(pose, 72f, 16f, 60f, 60f, 20f, 72f);
                pose[PITCH] = -86f; pose[ROLL] = 18f;
                return;
            case KNEEL:
                set(pose, 32f + breath * 3f, 6f, 96f, 6f, 96f, 8f);
                arms(pose, 40f, 10f, 66f, 40f, 10f, 66f);
                pose[HEAD] = 34f;
                return;
            case WALL:
                set(pose, 4f, 2f, 5f, 2f, 5f, 4f);
                arms(pose, 24f, -6f, 26f, 24f, -6f, 26f);
                break;
            case DEJECTED:
                if (who.speed < 1f) { // mãos na cintura, cabeça baixa
                    set(pose, 9f + breath * 2f, 5f, 9f, -3f, 4f, 7f);
                    if (((int) (who.seed * 10f)) % 3 == 0) arms(pose, 150f, 34f, 96f, 150f, 34f, 96f); // mãos na cabeça
                    else arms(pose, -14f, 42f, 74f, -14f, 42f, 74f);
                }
                pose[HEAD] = 30f;
                break;
            case CELEBRATE: {
                float beat = Math.abs(MathUtils.sin(t * 6.2f));
                if (who.speed < 2.2f) {
                    set(pose, -5f, 8f + beat * 16f, 14f + beat * 34f, 4f + beat * 10f, 12f + beat * 40f, 6f);
                    pose[RISE] = beat * .30f;
                }
                arms(pose, 166f + 8f * MathUtils.sin(t * 9f), 22f, 14f, 166f - 8f * MathUtils.sin(t * 9f), 22f, 14f);
                pose[HEAD] = -10f;
                break;
            }
            case FLY: // aviãozinho
                arms(pose, 6f, 84f, 4f, 6f, 84f, 4f);
                pose[ROLL] = 9f * MathUtils.sin(t * 2.6f);
                pose[HEAD] = -8f;
                break;
            case CLAP: {
                float clap = Math.abs(MathUtils.sin(t * 7f));
                arms(pose, 112f, 14f * clap - 4f, 40f, 112f, 14f * clap - 4f, 40f);
                break;
            }
            case HUG:
                pose[LEAN] = 12f;
                arms(pose, 84f, 12f, 34f, 84f, 12f, 34f);
                break;
            case CARD:
                set(pose, -3f, 2f, 4f, -4f, 4f, 7f);
                arms(pose, -6f, 12f, 22f, 172f, 8f, 4f);
                pose[HEAD] = 4f;
                break;
            case WHISTLE: // uma mão no apito, a outra aponta o centro
                set(pose, -2f, 3f, 5f, -4f, 5f, 7f);
                arms(pose, 74f, -10f, 104f, 128f, 26f, 6f);
                break;
            default:
                if (who.lift > .10f) { // subida de cabeça
                    float up = Math.min(1f, who.lift / .5f);
                    set(pose, -8f + 22f * up * (ball.y < 1.9f ? 1f : 0f), -8f * up, 52f * up, 14f * up, 40f * up, 7f);
                    arms(pose, 58f, 46f, 62f, 58f, 46f, 62f);
                    pose[HEAD] = -14f;
                }
        }
        if (who.mood == Mood.WALL && who.lift > .08f) {
            pose[KNEE_L] = 34f; pose[KNEE_R] = 34f; pose[HEAD] = -8f;
        }
    }

    /** Parado, andando ou correndo, conforme a velocidade. */
    private void gait(Figure who, float[] pose, float t, float breath) {
        float speed = who.speed;
        if (speed < .45f) {
            float shift = MathUtils.sin(t * .9f) * 3f;
            set(pose, 5f + breath, 6f + shift, 12f, 2f - shift, 10f, 7f);
            arms(pose, 6f + breath * 2f, 13f, 24f, 4f - breath * 2f, 13f, 26f);
            return;
        }
        float run = MathUtils.clamp((speed - 1.6f) / 5f, 0f, 1f), swing = MathUtils.lerp(20f, 50f, run), s = MathUtils.sinDeg(who.stride), c = MathUtils.cosDeg(who.stride);
        // o joelho dobra quando a perna vem de trás para a frente
        float bend = MathUtils.lerp(34f, 98f, run), rest = MathUtils.lerp(4f, 16f, run);
        float forward = MathUtils.lerp(2f, 12f, run);
        set(pose, MathUtils.lerp(3f, 13f, run), s * swing + forward, rest + Math.max(0f, c) * bend, -s * swing + forward, rest + Math.max(0f, -c) * bend, 2.5f);
        float arm = MathUtils.lerp(18f, 48f, run), elbow = MathUtils.lerp(18f, 88f, run);
        arms(pose, -s * arm, 9f, elbow, s * arm, 9f, elbow);
        pose[RISE] = run * Math.abs(c) * .07f;
    }

    private static void kick(Figure who, float[] pose) {
        float k = who.kick / .50f, leg = k < .22f ? MathUtils.lerp(-34f, 74f, k / .22f) : MathUtils.lerp(74f, 8f, (k - .22f) / .78f);
        set(pose, k < .3f ? -9f : 4f, 8f, 18f, leg, k < .10f ? 58f : 10f, 6f);
        arms(pose, 58f, 56f, 18f, -44f, 48f, 16f);
        pose[HEAD] = 16f;
    }

    /** Goleiro: posição de espera e, com a bola vindo, o voo para o lado em que ele se desloca. */
    private void keeper(Figure who, float[] pose, float t) {
        float side = who.moveX * MathUtils.cosDeg(who.yaw) - who.moveZ * MathUtils.sinDeg(who.yaw);
        boolean flying = who.lift > .06f;
        if (flying && Math.abs(who.dive) < .05f) who.dive = Math.abs(side) > .5f ? Math.signum(side) : .001f;
        if (!flying) who.dive = 0f;
        if (flying && Math.abs(who.dive) > .5f) {
            float reach = MathUtils.clamp(who.lift / .30f, 0f, 1f);
            boolean left = who.dive > 0f;
            set(pose, -4f, left ? 34f : 4f, left ? 58f : 12f, left ? 4f : 34f, left ? 12f : 58f, 9f);
            arms(pose, 172f, left ? 6f : -8f, 6f, 172f, left ? -8f : 6f, 6f);
            pose[ROLL] = who.dive * 78f * reach;
            pose[HEAD] = -6f;
            return;
        }
        if (flying) { // sai do gol e busca a bola no alto
            set(pose, -4f, 40f, 70f, 2f, 10f, 5f);
            arms(pose, 168f, 4f, 10f, 168f, 4f, 10f);
            pose[HEAD] = -22f;
            return;
        }
        if (who.speed > 6f) return;
        float shuffle = MathUtils.sin(t * 8f) * Math.min(1f, who.speed) * 9f;
        set(pose, 24f, 34f + shuffle, 52f, 34f - shuffle, 52f, 13f);
        arms(pose, 34f, 32f, 56f, 34f, 32f, 56f);
        pose[HEAD] = -18f;
    }
}
