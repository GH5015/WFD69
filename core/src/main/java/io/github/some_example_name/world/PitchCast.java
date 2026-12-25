package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Quem está em campo na cena 3D, em metros a partir do centro. Quem dirige a cena
 * só informa onde cada um está, o que sente e, se souber, quem vai bater na bola
 * dali a instantes; a direção do corpo sai do próprio movimento e o resto é de {@link AthleteMotion}.
 */
public final class PitchCast {
    /** Altura do gramado na maquete do estádio. */
    public static final float GROUND = .10f;
    public static final float HALF_LENGTH = 52.5f, HALF_WIDTH = 34f, GOAL_HALF = 3.66f, GOAL_HEIGHT = 2.44f, BALL = .11f;

    public enum Mood { PLAY, KEEPER, WALL, CELEBRATE, FLY, DEJECTED, KNEEL, FALLEN, CARD, WHISTLE, CLAP, HUG, SIT, SIGNAL, COACH, SHOOT_PHOTO, GUARD, TACKLE, THROW }

    /** O que a pessoa veste: uniforme de jogo, agasalho ou terno. */
    public enum Dress { MATCH, TRACKSUIT, SUIT }

    /** Uniforme já pronto para pintar. */
    public static final class Kit {
        final Color shirt, trim, shorts, socks, number, gloves;
        /** Desenho da camisa do clube; nulo deixa a camisa lisa. */
        public String print;
        public Dress dress = Dress.MATCH;
        public Kit(Color shirt, Color trim, Color shorts, Color socks, Color number, Color gloves) {
            this.shirt = shirt; this.trim = trim; this.shorts = shorts; this.socks = socks; this.number = number; this.gloves = gloves;
        }
    }

    public static final class Figure {
        public boolean visible;
        public float x, z, lift, yaw;
        public Kit kit;
        public Color skin = Color.TAN, hair = Color.BLACK, eyes = Color.BROWN, card;
        /** Chuteira ou sapato; a braçadeira nula é de quem não é capitão e a bandeira, de quem não é assistente. */
        public Color boots = BLACK_BOOTS, armband, flag;
        public boolean longSleeves;
        /** Meião arriado, de 0 a 1. */
        public float socksDown;
        /** Corte de cabelo, um dos {@code AthleteModel.STYLES}. */
        public int hairStyle = 2, number;
        /** 0 sem barba, 1 por fazer, 2 bigode, 3 cavanhaque, 4 cheia, 5 comprida, 6 costeletas. */
        public int beard;
        /** Fio crespo ou cacheado nos cortes que aceitam os dois. */
        public boolean curly;
        /** Rosto, de -1 a 1: largura, mandíbula, queixo, largura do nariz, ponta do nariz, lábios e abertura dos olhos. */
        public final float[] face = new float[7];
        /** Modelos de olhos, nariz, boca, mandíbula e o resto, já somados por {@link AthleteFace}. */
        public final float[] morph = new float[AthleteFace.SIZE];
        /** Sobrancelha: grossura, inclinação, arco e comprimento. */
        public final float[] brow = {1f, 0f, 1f, 0f};
        /** De 0 (jovem) a 1 (veterano), e a força das sardas. */
        public float age = .2f, freckles;
        /** Semente do rosto e do porte físico. */
        public int look;
        public float height = 1f;
        public Mood mood = Mood.PLAY;
        /** Lado do gol que ele defende, -1 ou 1; zero para quem não é goleiro. O goleiro nunca dá as costas ao campo. */
        public float guards;
        /** Muda a cada gol, para a mesma pessoa não comemorar sempre igual. */
        public int flair;
        /** Comemoração combinada pelo roteiro: como corre e o que faz ao parar; -1 deixa cada um com a sua. */
        public int run = -1, party = -1;
        /** Para onde olha parado; nulo acompanha a bola. */
        public Vector3 gaze;

        final AthleteMotion motion = new AthleteMotion();
        /** Batida anunciada: em quantos segundos, onde a bola estará, para que lado e com que força. */
        float strikeIn = 9f, strikeYaw;
        boolean strikeHard;
        final Vector3 strikeAt = new Vector3();
        /** Velocidade lida do movimento e a que as pernas mostram, zero para quem só balança no lugar. */
        float seed, speed, pace, moveX, moveZ;
        /** Tecido solto: quanto a camisa e o cabelo ficam para trás do corpo, em metros. */
        final Vector3 sway = new Vector3();
        private final Vector3 swing = new Vector3();
        private float lastX, lastZ, lastHip;
        private boolean placed;

        public void at(float x, float z) { this.x = x; this.z = z; }
        public float getSpeed() { return speed; }
        /** Onde o corpo está de fato: num salto ou carrinho ele se afasta da marca. */
        public float bodyX() { return motion.x(this); }
        public float bodyZ() { return motion.z(this); }
        public boolean isKicking() { return motion.isKicking(); }

        /**
         * Avisa que ele vai bater na bola, para o corpo armar o chute antes do contato.
         * @param seconds quanto falta, no tempo da cena
         */
        public void expectStrike(float seconds, Vector3 ball, float towardX, float towardZ, boolean hard) {
            if (motion.hasStruck()) return;
            strikeIn = seconds;
            strikeHard = hard;
            strikeAt.set(ball);
            float dx = towardX - ball.x, dz = towardZ - ball.z;
            if (dx * dx + dz * dz > .01f) strikeYaw = MathUtils.atan2(dx, dz) * MathUtils.radiansToDegrees;
        }
    }

    private static final Color BLACK_BOOTS = Color.valueOf("141416");
    /** Quem trabalha em volta do campo; não disputa a bola nem entra nas contas do jogo. */
    public static final int LINESMEN = 2, COACHES = 2, BENCH = 10, AROUND = 8;
    public final Figure[] figures = new Figure[23], extras = new Figure[LINESMEN + COACHES + BENCH + AROUND];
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
        for (int i = 0; i < extras.length; i++) {
            extras[i] = new Figure();
            extras[i].look = 400 + i * 3;
            extras[i].seed = SceneParts.random(i * 11 + 90) * 6f;
        }
    }

    public Figure team(boolean home, int slot) { return figures[(home ? 0 : 11) + slot]; }
    public Figure referee() { return figures[22]; }
    public Figure linesman(int side) { return extras[side]; }
    public Figure coach(boolean home) { return extras[LINESMEN + (home ? 0 : 1)]; }
    /** Reservas sentados: os primeiros são da casa. */
    public Figure bench(int seat) { return extras[LINESMEN + COACHES + seat]; }
    /** Fotógrafos atrás do gol e fiscais virados para a torcida. */
    public Figure around(int index) { return extras[LINESMEN + COACHES + BENCH + index]; }
    public float getBallSpeed() { return ballSpeed; }

    /** Corte de cena: ninguém corre do lugar antigo para o novo. */
    public void cut() {
        fresh = true;
        netAge = 99f;
        for (Figure figure : figures) { figure.placed = false; figure.strikeIn = 9f; figure.motion.cut(); }
        for (Figure figure : extras) { figure.placed = false; figure.motion.cut(); }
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
                if (figure.visible && figure != referee() && figure.mood != Mood.FALLEN && figure.mood != Mood.THROW && !blocks(figure, before) && d < nearest) { nearest = d; striker = figure; }
            }
        }
        if (striker != null) {
            striker.expectStrike(9f, lastBall, ball.x, ball.z, ballSpeed > 13f);
            striker.motion.struck(striker, ballSpeed);
        }
        for (int i = 0; i < figures.length; i++) for (int k = i + 1; k < figures.length; k++) apart(figures[i], figures[k]);
        for (Figure figure : figures) if (figure.visible) move(figure, delta);
        for (Figure figure : extras) if (figure.visible) move(figure, delta);
        lastBall.set(ball);
        fresh = false;
    }

    /** Bola que bate no goleiro e volta, ou que passa por ele, não é chute dele. */
    private boolean blocks(Figure who, float before) {
        if (who.mood != Mood.KEEPER || who.strikeIn < 1f) return false;
        return who.lift > .05f || before > 3f || who.motion.isSaving() || (ball.x - lastBall.x) * who.guards > 0f;
    }

    /** Quanto o goleiro pode se virar para os lados: menos ainda com a bola vindo. */
    private float swivel() { return ballSpeed > 9f ? 34f : 50f; }

    /** Dois corpos não ocupam o mesmo lugar: quem se encosta cede meio passo para cada lado. */
    private static void apart(Figure one, Figure two) {
        if (!solid(one) || !solid(two)) return;
        float room = one.mood == Mood.HUG || two.mood == Mood.HUG ? .50f : .64f;
        float dx = two.x - one.x, dz = two.z - one.z, far = (float) Math.sqrt(dx * dx + dz * dz);
        if (far >= room) return;
        if (far < .02f) { dx = .02f; dz = 0f; far = .02f; }
        float push = (room - far) * .5f / far;
        one.x -= dx * push; one.z -= dz * push;
        two.x += dx * push; two.z += dz * push;
    }

    private static boolean solid(Figure who) {
        return who.visible && who.lift < .05f && who.mood != Mood.WALL && who.mood != Mood.FALLEN && who.mood != Mood.KEEPER && who.mood != Mood.TACKLE && who.mood != Mood.THROW && who.strikeIn > .9f && !who.motion.isKicking();
    }

    private void move(Figure who, float delta) {
        boolean first = !who.placed;
        if (first) { who.lastX = who.x; who.lastZ = who.z; who.moveX = who.moveZ = who.speed = 0f; who.placed = true; }
        float pull = Math.min(1f, delta * 10f);
        who.moveX = MathUtils.lerp(who.moveX, (who.x - who.lastX) / delta, pull);
        who.moveZ = MathUtils.lerp(who.moveZ, (who.z - who.lastZ) / delta, pull);
        who.speed = (float) Math.sqrt(who.moveX * who.moveX + who.moveZ * who.moveZ);
        who.lastX = who.x; who.lastZ = who.z;
        if (who.strikeIn < 9f) who.strikeIn -= delta;
        if (who.strikeIn < -.2f) who.strikeIn = 9f;

        float lookX = who.gaze != null ? who.gaze.x - who.x : ball.x - who.x, lookZ = who.gaze != null ? who.gaze.z - who.z : ball.z - who.z;
        boolean keeper = who.mood == Mood.KEEPER, kicking = who.motion.isKicking() || who.strikeIn < .55f;
        boolean running = who.speed > (keeper ? 5f : 1.1f) && who.lift < .05f && who.mood != Mood.WALL;
        if (kicking) { lookX = MathUtils.sinDeg(who.strikeYaw); lookZ = MathUtils.cosDeg(who.strikeYaw); }
        else if (running) {
            // devagar ele anda meio de lado, sem perder a bola de vista; no pique olha para onde vai
            float share = who.mood == Mood.PLAY && who.gaze == null ? .75f * (1f - MathUtils.clamp((who.speed - 1.8f) / 2f, 0f, 1f)) : 0f;
            float length = (float) Math.sqrt(lookX * lookX + lookZ * lookZ) + .001f;
            lookX = lookX / length * share + who.moveX / who.speed * (1f - share);
            lookZ = lookZ / length * share + who.moveZ / who.speed * (1f - share);
        }
        if ((first || !who.motion.holdsDirection()) && lookX * lookX + lookZ * lookZ > .02f) {
            float wanted = MathUtils.atan2(lookX, lookZ) * MathUtils.radiansToDegrees;
            if (who.guards != 0f && (keeper || who.mood == Mood.PLAY || who.mood == Mood.DEJECTED || who.mood == Mood.THROW)) {
                // de frente para o campo sempre: para trás ele recua sem se virar, e a bola na rede ele só acompanha com a cabeça
                float field = who.guards > 0f ? -90f : 90f, off = ((wanted - field) % 360f + 540f) % 360f - 180f, most = kicking ? 78f : swivel();
                boolean beaten = (ball.x - who.x) * who.guards > .4f;
                wanted = field + (Math.abs(off) > 125f || beaten && !kicking ? MathUtils.clamp(off, -most, most) * .35f : MathUtils.clamp(off, -most, most));
            }
            float turn = ((wanted - who.yaw) % 360f + 540f) % 360f - 180f;
            float rate = kicking ? 11f : running ? 8f : 4.5f;
            who.yaw += first ? turn : MathUtils.clamp(turn * Math.min(1f, delta * rate), -640f * delta, 640f * delta);
        }
        who.motion.update(who, this, delta, first);
        billow(who, delta, first);
    }

    /** A camisa, o calção e o cabelo comprido atrasam em relação ao corpo e passam do ponto quando ele freia. */
    private static void billow(Figure who, float delta, boolean first) {
        float hip = who.motion.body.hipY + who.motion.air;
        if (first) { who.lastHip = hip; who.swing.setZero(); who.sway.setZero(); }
        float rise = MathUtils.clamp((hip - who.lastHip) / delta, -3f, 3f), wind = Math.min(1f, 7.5f / Math.max(.1f, who.speed)) * -.0072f;
        who.lastHip = hip;
        float left = Math.min(delta, .10f);
        while (left > 0f) { // passos curtos: a mola não explode quando o quadro demora
            float step = Math.min(left, .012f);
            left -= step;
            who.swing.x += ((who.moveX * wind - who.sway.x) * 190f - who.swing.x * 13f) * step;
            who.swing.y += ((-rise * .012f - who.sway.y) * 190f - who.swing.y * 13f) * step;
            who.swing.z += ((who.moveZ * wind - who.sway.z) * 190f - who.swing.z * 13f) * step;
            who.sway.mulAdd(who.swing, step);
        }
        who.sway.limit(.075f);
    }
}
