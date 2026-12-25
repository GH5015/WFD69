package io.github.some_example_name.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;

import static io.github.some_example_name.world.AthleteRig.*;

/**
 * Corpo de atleta esculpido por campos de distância: ossos e músculos viram volumes que se fundem,
 * e a superfície é extraída uma única vez, em três níveis de detalhe. Pele, camisa, calção, meião,
 * chuteira e cabelo são camadas separadas; o esqueleto de {@link AthleteRig} move cada vértice.
 */
final class AthleteModel {
    /** posição, normal, dois ossos, peso do segundo e a região. */
    static final int FLOATS = 10;
    static final int SKIN = 0, SHIRT = 1, SHORTS = 2, SOCK = 3, BOOT = 4, HAIR = 5, EYE = 6, COLLAR = 7;
    private static final float[] SCALES = {1f, 1.9f, 3.1f};
    static final int LEVELS = SCALES.length;
    private static final float DIAGONAL = MathUtils.sinDeg(REST_ARM), SLOPE = MathUtils.cosDeg(REST_ARM);

    private interface Shape { float at(float x, float y, float z); }
    /** Devolve o estágio da cadeia de ossos em {@link #chain}. */
    private interface Binder { void bind(float x, float y, float z); }

    static final class Level {
        final float[] vertices;
        final short[] indices;
        /** Início e quantidade de índices: corpo e, depois, os três cabelos. */
        final int[] starts, counts;
        Level(FloatArray vertices, IntArray indices, int[] starts, int[] counts) {
            this.vertices = vertices.toArray();
            this.indices = new short[indices.size];
            for (int i = 0; i < indices.size; i++) this.indices[i] = (short) indices.get(i);
            this.starts = starts; this.counts = counts;
        }
    }

    private static volatile Level[] ready;
    private static Thread sculptor;

    /** Começa a esculpir em segundo plano: a partida não espera por isso para abrir. */
    static synchronized void prepare() {
        if (ready != null || sculptor != null) return;
        sculptor = new Thread(() -> {
            Level[] levels = new Level[SCALES.length];
            for (int i = 0; i < levels.length; i++) levels[i] = new AthleteModel(SCALES[i], i).sculpt();
            ready = levels;
        }, "atletas");
        sculptor.setDaemon(true);
        sculptor.start();
    }

    static boolean isReady() { return ready != null; }

    static Level[] levels() {
        prepare();
        try { sculptor.join(); } catch (InterruptedException stop) { Thread.currentThread().interrupt(); }
        if (ready == null) throw new IllegalStateException("O modelo dos atletas não ficou pronto");
        return ready;
    }

    private final float scale;
    private final int level;
    private final FloatArray vertices = new FloatArray();
    private final IntArray indices = new IntArray();
    private int region, boneA, boneB, side = 1;
    private float weight;

    private AthleteModel(float scale, int level) { this.scale = scale; this.level = level; }

    private Level sculpt() {
        // braços e pernas são esculpidos de um lado e espelhados
        for (side = 1; side >= -1; side -= 2) {
            region = SKIN;
            net(axis(.150f, .765f, .0095f, .55f, .765f, .0052f), axis(-.085f, .085f, .0070f, -.040f, .030f, .0050f), axis(-.085f, .095f, .0070f, -.045f, .080f, .0050f),
                AthleteModel::armSkin, (x, y, z) -> armChain(x, 1f), true);
            net(axis(-.130f, .130f, .0100f), axis(.420f, .700f, .0110f), axis(-.120f, .125f, .0100f), AthleteModel::legSkin, (x, y, z) -> legChain(x, y), false);
            region = SOCK;
            net(axis(-.085f, .085f, .0085f), axis(.070f, .465f, .0105f), axis(-.105f, .090f, .0085f), AthleteModel::sock, (x, y, z) -> legChain(x, y), false);
            region = BOOT;
            net(axis(-.070f, .070f, .0075f), axis(-.004f, .118f, .0070f), axis(-.095f, .225f, .0085f), AthleteModel::boot, (x, y, z) -> legChain(x, y), false);
        }
        side = 1;
        region = SKIN;
        net(axis(-.110f, .110f, .0068f, -.056f, .056f, .0031f), axis(1.425f, 1.790f, .0075f, 1.545f, 1.695f, .0031f), axis(-.135f, .130f, .0075f, .045f, .130f, .0031f),
            AthleteModel::head, (x, y, z) -> headChain(y), false);
        region = EYE;
        if (level < 2) for (int eye = -1; eye <= 1; eye += 2) eyeball(eye);
        region = SHIRT;
        shirt();
        region = COLLAR;
        collar();
        region = SHORTS;
        net(axis(-.225f, .225f, .0115f), axis(.640f, 1.040f, .0120f), axis(-.165f, .175f, .0115f), AthleteModel::shorts, (x, y, z) -> shortsChain(x, y), false);

        int[] starts = new int[4], counts = new int[4];
        counts[0] = indices.size;
        region = HAIR;
        for (int style = 1; style <= 3; style++) {
            int cut = style;
            starts[style] = indices.size;
            float step = style == 1 ? .0078f : .0095f;
            net(axis(-.150f, .150f, step), axis(1.500f, 1.850f, step), axis(-.175f, .145f, step), (x, y, z) -> hair(x, y, z, cut), (x, y, z) -> headChain(y), false);
            counts[style] = indices.size - starts[style];
        }
        if (vertices.size / FLOATS > 65535) throw new IllegalStateException("Atleta detalhado demais: " + vertices.size / FLOATS);
        return new Level(vertices, indices, starts, counts);
    }

    // ---------------------------------------------------------------- superfície

    private float[] axis(float from, float to, float step) { return axis(from, to, step, to, to, step); }

    /** Régua com um trecho mais fino, para o rosto e os dedos terem detalhe sem pesar no resto. */
    private float[] axis(float from, float to, float step, float fineFrom, float fineTo, float fine) {
        FloatArray marks = new FloatArray();
        span(marks, from, fineFrom, step * scale);
        span(marks, fineFrom, fineTo, fine * scale);
        span(marks, fineTo, to, step * scale);
        marks.add(to);
        return marks.toArray();
    }

    private static void span(FloatArray marks, float from, float to, float step) {
        if (to - from < 1e-5f) return;
        int count = Math.max(1, Math.round((to - from) / step));
        for (int i = 0; i < count; i++) marks.add(from + (to - from) * i / count);
    }

    /** Extrai a superfície onde a distância é zero: um vértice por célula cortada, um quadrado por aresta cortada. */
    private void net(float[] xs, float[] ys, float[] zs, Shape shape, Binder binder, boolean arm) {
        int nx = xs.length, ny = ys.length, nz = zs.length;
        float[] field = new float[nx * ny * nz];
        for (int k = 0; k < nz; k++) for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) field[(k * ny + j) * nx + i] = shape.at(xs[i], ys[j], zs[k]);
        int[] cells = new int[field.length];
        float[] corner = new float[8];
        for (int k = 0; k < nz - 1; k++) for (int j = 0; j < ny - 1; j++) for (int i = 0; i < nx - 1; i++) {
            int inside = 0, cell = (k * ny + j) * nx + i;
            for (int c = 0; c < 8; c++) {
                corner[c] = field[((k + (c >> 2)) * ny + j + (c >> 1 & 1)) * nx + i + (c & 1)];
                if (corner[c] < 0f) inside++;
            }
            if (inside == 0 || inside == 8) continue;
            float px = 0f, py = 0f, pz = 0f;
            int cuts = 0;
            for (int a = 0; a < 8; a++) for (int bit = 1; bit < 8; bit <<= 1) {
                int b = a | bit;
                if (b == a || corner[a] < 0f == corner[b] < 0f) continue;
                float t = corner[a] / (corner[a] - corner[b]);
                px += (a & 1) + (bit == 1 ? t : 0f); py += (a >> 1 & 1) + (bit == 2 ? t : 0f); pz += (a >> 2) + (bit == 4 ? t : 0f);
                cuts++;
            }
            float x = xs[i] + (xs[i + 1] - xs[i]) * px / cuts, y = ys[j] + (ys[j + 1] - ys[j]) * py / cuts, z = zs[k] + (zs[k + 1] - zs[k]) * pz / cuts;
            cells[cell] = 1 + emit(x, y, z, shape, binder, arm);
        }
        for (int k = 0; k < nz - 1; k++) for (int j = 0; j < ny - 1; j++) for (int i = 0; i < nx - 1; i++) {
            int at = (k * ny + j) * nx + i;
            boolean in = field[at] < 0f;
            if (j > 0 && k > 0 && in != field[at + 1] < 0f) quad(cells[at], cells[at - nx], cells[at - nx - nx * ny], cells[at - nx * ny]);
            if (i > 0 && k > 0 && in != field[at + nx] < 0f) quad(cells[at], cells[at - 1], cells[at - 1 - nx * ny], cells[at - nx * ny]);
            if (i > 0 && j > 0 && in != field[at + nx * ny] < 0f) quad(cells[at], cells[at - 1], cells[at - 1 - nx], cells[at - nx]);
        }
    }

    private void quad(int a, int b, int c, int d) {
        if (a == 0 || b == 0 || c == 0 || d == 0) return;
        if (region == SHIRT && beyond(a) && beyond(b) && beyond(c) && beyond(d)) return;
        indices.add(a - 1, b - 1, c - 1);
        indices.add(a - 1, c - 1, d - 1);
    }

    private int emit(float x, float y, float z, Shape shape, Binder binder, boolean arm) {
        float e = .0022f * scale;
        float nx = shape.at(x + e, y, z) - shape.at(x - e, y, z), ny = shape.at(x, y + e, z) - shape.at(x, y - e, z), nz = shape.at(x, y, z + e) - shape.at(x, y, z - e);
        float slope = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= Math.max(1e-7f, slope); ny /= Math.max(1e-7f, slope); nz /= Math.max(1e-7f, slope);
        // encosta o vértice na forma, para o contorno não herdar o degrau da grade
        float off = MathUtils.clamp(shape.at(x, y, z) / Math.max(.4f, slope / (2f * e)), -.004f * scale, .004f * scale);
        x -= nx * off; y -= ny * off; z -= nz * off;
        binder.bind(x, y, z);
        if (arm) { // do espaço do braço (ao longo, para fora, para a frente) para o corpo
            float along = x, out = y, bx = nx, by = ny;
            x = SHOULDER_X + along * DIAGONAL + out * SLOPE;
            y = SHOULDER_Y - along * SLOPE + out * DIAGONAL;
            nx = bx * DIAGONAL + by * SLOPE;
            ny = -bx * SLOPE + by * DIAGONAL;
        } else if (region == SOCK || region == BOOT || region == SKIN && y < 1f) x += HIP_X;
        int mirror = region == SHIRT ? 1 : side;
        return add(x * mirror, y, z, nx * mirror, ny, nz);
    }

    private int add(float x, float y, float z, float nx, float ny, float nz) {
        int index = vertices.size / FLOATS;
        vertices.addAll(x, y, z, nx, ny, nz, boneA, boneB, weight);
        vertices.add(region);
        return index;
    }

    // ---------------------------------------------------------------- ossos de cada vértice

    /** Entre dois ossos vizinhos de uma cadeia: 1,3 é 70% do osso 1 e 30% do 2. */
    private void chain(float stage, int... bones) {
        int from = MathUtils.clamp((int) stage, 0, bones.length - 2);
        boneA = bones[from];
        boneB = bones[from + 1];
        weight = MathUtils.clamp(stage - from, 0f, 1f);
        weight = weight * weight * (3f - 2f * weight);
    }

    private void armChain(float along, float share) {
        float stage = along < .010f ? ramp(-.060f, .010f, along) : along < .085f ? 1f + ramp(.010f, .085f, along)
            : along < UPPER_ARM ? 2f + ramp(UPPER_ARM - .055f, UPPER_ARM, along) : 3f + ramp(UPPER_ARM, UPPER_ARM + .055f, along);
        int first = side > 0 ? ARM_LEFT : ARM_RIGHT;
        chain(stage < 2f ? stage * share : stage, CHEST, first, first + 1, first + 2, first + 3);
    }

    private void legChain(float x, float y) {
        int first = side > 0 ? LEG_LEFT : LEG_RIGHT;
        float knee = HIP_Y - THIGH;
        float stage = y > knee ? 2f + ramp(knee + .070f, knee, y) : y > .2f ? 3f + ramp(knee, knee - .070f, y) : 4f + ramp(ANKLE + .030f, ANKLE - .012f, y);
        chain(stage, PELVIS, first, first + 1, first + 2, first + 3, first + 4);
    }

    private void shortsChain(float x, float y) {
        int first = x > 0f ? LEG_LEFT : LEG_RIGHT;
        float stage = (y > .915f ? ramp(.995f, .915f, y) : 1f + ramp(.915f, .830f, y)) * ramp(.004f, .050f, Math.abs(x));
        chain(stage, PELVIS, first, first + 1);
    }

    private void headChain(float y) { chain(ramp(1.455f, 1.545f, y), CHEST, HEAD_BONE); }

    private void torsoChain(float x, float y) {
        if (y < .955f) { // a barra acompanha um pouco a coxa que sobe
            int first = x > 0f ? LEG_LEFT : LEG_RIGHT;
            chain(.75f * ramp(.955f, .850f, y) * ramp(.01f, .08f, Math.abs(x)), PELVIS, first);
        } else chain(ramp(.985f, 1.235f, y), PELVIS, CHEST);
    }

    // ---------------------------------------------------------------- formas básicas

    private static float ramp(float from, float to, float value) { return MathUtils.clamp((value - from) / (to - from), 0f, 1f); }
    private static float soft(float from, float to, float value) { float t = ramp(from, to, value); return t * t * (3f - 2f * t); }

    private static float join(float a, float b, float k) {
        float h = Math.max(k - Math.abs(a - b), 0f) / k;
        return Math.min(a, b) - h * h * k * .25f;
    }

    private static float carve(float a, float b, float k) { return -join(-a, b, k); }

    private static float length(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }

    private static float blob(float x, float y, float z, float cx, float cy, float cz, float rx, float ry, float rz) {
        float px = x - cx, py = y - cy, pz = z - cz, k0 = length(px / rx, py / ry, pz / rz), k1 = length(px / (rx * rx), py / (ry * ry), pz / (rz * rz));
        return k1 < 1e-6f ? -Math.min(rx, Math.min(ry, rz)) : k0 * (k0 - 1f) / k1;
    }

    /** Cápsula que afina de uma ponta à outra. */
    private static float bone(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float ra, float rb) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, px = x - ax, py = y - ay, pz = z - az;
        float t = MathUtils.clamp((px * dx + py * dy + pz * dz) / (dx * dx + dy * dy + dz * dz), 0f, 1f);
        return length(px - dx * t, py - dy * t, pz - dz * t) - (ra + (rb - ra) * t);
    }

    // ---------------------------------------------------------------- anatomia

    /** x ao longo do braço, y para o lado de fora, z para a frente (onde fica o polegar). */
    private static float armSkin(float x, float y, float z) {
        float flat = MathUtils.lerp(1f, 1.32f, soft(.42f, .53f, x)), v = y * flat;
        float d = bone(x, v, z, 0f, 0f, 0f, UPPER_ARM, 0f, 0f, .050f, .039f);
        d = join(d, blob(x, v, z, .165f, -.002f, .016f, .088f, .034f, .036f), .030f);
        d = join(d, blob(x, v, z, .150f, .002f, -.020f, .095f, .034f, .034f), .030f);
        d = join(d, blob(x, v, z, UPPER_ARM + .004f, 0f, -.020f, .026f, .024f, .024f), .020f);
        d = join(d, bone(x, v, z, UPPER_ARM, 0f, 0f, WRIST, 0f, 0f, .039f, .0275f), .020f);
        d = join(d, blob(x, v, z, .348f, .004f, .012f, .082f, .035f, .036f), .030f);
        d = join(d, blob(x, v, z, .360f, -.004f, -.012f, .080f, .033f, .032f), .030f);
        if (x < WRIST - .05f) return d;
        // mão relaxada: palma, quatro dedos em curva e o polegar
        float palm = length(Math.max(0f, Math.abs(x - .598f) - .033f), Math.max(0f, Math.abs(y + .002f) - .004f), Math.max(0f, Math.abs(z) - .026f)) - .0135f;
        d = join(d / flat, palm, .022f);
        d = join(d, blob(x, y, z, .582f, -.010f, .026f, .030f, .014f, .016f), .016f);
        for (int i = 0; i < 4; i++) {
            float root = -.0295f + i * .0198f, reach = i == 0 ? .80f : i == 2 ? 1.08f : 1f, thick = i == 0 ? .0078f : .0090f, open = root * .22f;
            float ax = .638f, ay = -.002f, bx = ax + .041f * reach, by = ay - .013f * reach, cx = bx + .024f * reach, cy = by - .017f * reach, dx = cx + .010f * reach, dy = cy - .018f * reach;
            float finger = bone(x, y, z, ax, ay, root, bx, by, root + open, thick + .0006f, thick);
            finger = join(finger, bone(x, y, z, bx, by, root + open, cx, cy, root + open * 1.4f, thick, thick - .0006f), .004f);
            finger = join(finger, bone(x, y, z, cx, cy, root + open * 1.4f, dx, dy, root + open * 1.5f, thick - .0006f, thick - .0016f), .004f);
            d = join(d, finger, .007f);
        }
        float thumb = bone(x, y, z, .568f, -.008f, .030f, .604f, -.018f, .057f, .0135f, .0108f);
        thumb = join(thumb, bone(x, y, z, .604f, -.018f, .057f, .640f, -.027f, .062f, .0108f, .0086f), .005f);
        return join(d, thumb, .012f);
    }

    /** x para o lado de fora da perna (na esquerda), y a partir do chão. */
    private static float legSkin(float x, float y, float z) {
        float knee = HIP_Y - THIGH;
        float d = bone(x, y, z, 0f, HIP_Y, 0f, 0f, knee, .004f, .084f, .050f);
        d = join(d, blob(x, y, z, .012f, .725f, .024f, .062f, .175f, .056f), .040f);
        d = join(d, blob(x, y, z, .002f, .715f, -.026f, .062f, .170f, .054f), .040f);
        d = join(d, blob(x, y, z, -.028f, .575f, .020f, .026f, .052f, .030f), .024f);
        d = join(d, blob(x, y, z, .032f, .600f, .018f, .024f, .060f, .028f), .024f);
        d = join(d, blob(x, y, z, 0f, knee + .006f, .036f, .028f, .034f, .024f), .018f);
        d = join(d, bone(x, y, z, 0f, knee - .034f, .030f, 0f, knee - .052f, .030f, .017f, .016f), .018f);
        d = join(d, shin(x, y, z), .022f);
        return carve(d, blob(x, y, z, 0f, knee + .002f, -.078f, .022f, .050f, .024f), .024f); // dobra atrás do joelho
    }

    private static float shin(float x, float y, float z) {
        float knee = HIP_Y - THIGH;
        float d = bone(x, y, z, 0f, knee, 0f, 0f, ANKLE + .015f, -.004f, .047f, .031f);
        d = join(d, blob(x, y, z, -.016f, .378f, -.030f, .036f, .100f, .040f), .026f);
        d = join(d, blob(x, y, z, .018f, .392f, -.026f, .035f, .092f, .038f), .026f);
        d = join(d, bone(x, y, z, 0f, .215f, -.034f, 0f, .110f, -.040f, .015f, .012f), .026f);
        d = join(d, blob(x, y, z, -.030f, ANKLE + .012f, .002f, .014f, .018f, .017f), .014f);
        return join(d, blob(x, y, z, .031f, ANKLE + .006f, -.004f, .014f, .018f, .016f), .014f);
    }

    private static float sock(float x, float y, float z) {
        float guard = .004f * soft(.155f, .200f, y) * soft(.400f, .350f, y) * soft(0f, .03f, z);
        float fold = .0045f * soft(.424f, .430f, y);
        float slack = .0016f * MathUtils.sin(y * 310f + 2.4f * MathUtils.sin(x * 60f + z * 47f)) * soft(.20f, .13f, y);
        return shin(x, y, z) - .0050f - guard - fold - slack;
    }

    private static float boot(float x, float y, float z) {
        float d = blob(x, y, z, 0f, .044f, -.034f, .0345f, .050f, .042f);
        d = join(d, bone(x, y, z, 0f, .060f, .002f, .003f, .038f, .120f, .036f, .032f), .030f);
        d = join(d, blob(x, y, z, .004f, .030f, .148f, .0455f, .031f, .062f), .030f);
        d = join(d, bone(x, y, z, 0f, .075f, -.008f, 0f, .108f, -.010f, .037f, .0385f), .022f);
        d = join(d, blob(x, y, z, .002f, .086f, .040f, .020f, .016f, .036f), .016f); // lingueta
        float sole = blob(x, y, z, .003f, .010f, .058f, .0465f, .016f, .150f);
        sole = carve(sole, blob(x, y, z, -.052f, .010f, .040f, .024f, .040f, .046f), .016f);
        d = Math.max(d, .010f - y);
        d = Math.min(d, Math.max(sole, .0030f - y));
        for (int i = 0; i < 6; i++) { // travas
            float sx = i % 2 == 0 ? .024f : -.022f, sz = i < 2 ? -.050f : i < 4 ? .085f : .150f;
            d = Math.min(d, bone(x, y, z, sx, .012f, sz, sx, 0f, sz, .0095f, .0050f));
        }
        return d;
    }

    private static final float[][] TORSO = { // altura, meia largura, meia profundidade, centro em z
        {.840f, .184f, .126f, .000f}, {.940f, .178f, .124f, .002f}, {1.030f, .164f, .114f, .006f}, {1.120f, .163f, .113f, .004f}, {1.220f, .177f, .120f, .002f},
        {1.310f, .187f, .124f, .000f}, {1.370f, .180f, .114f, -.004f}, {1.420f, .148f, .096f, -.008f}, {1.455f, .092f, .076f, -.010f}, {1.500f, .062f, .060f, -.012f}, {1.60f, .055f, .055f, -.010f}};

    /** Perfil do tronco por uma curva que passa em todas as medidas sem marcar degraus. */
    private static float curve(int i, int column, float t) {
        float b = TORSO[i][column], c = TORSO[i + 1][column], a = i == 0 ? b : TORSO[i - 1][column], d = i + 2 < TORSO.length ? TORSO[i + 2][column] : c;
        return b + .5f * t * (c - a + t * (2f * a - 5f * b + 4f * c - d + t * (3f * (b - c) + d - a)));
    }

    private static float trunk(float x, float y, float z, float slack) {
        int i = 0;
        while (i < TORSO.length - 2 && y > TORSO[i + 1][0]) i++;
        float t = ramp(TORSO[i][0], TORSO[i + 1][0], y);
        float rx = curve(i, 1, t) - slack, rz = curve(i, 2, t) - slack, cz = curve(i, 3, t);
        // seção entre a elipse e o retângulo, como um tórax
        float px = Math.abs(x) / rx, pz = Math.abs(z - cz) / rz;
        float round = (float) Math.pow(Math.pow(px, 2.35) + Math.pow(pz, 2.35), 1.0 / 2.35);
        float d = (round - 1f) * Math.min(rx, rz) * MathUtils.lerp(1f, rx / rz, MathUtils.clamp(px - pz, 0f, 1f) * .8f);
        float m = Math.abs(x);
        d = join(d, blob(m, y, z, .070f, 1.300f, .066f, .072f, .056f, .052f - slack), .040f); // peitoral
        d = join(d, blob(m, y, z, .088f, 1.330f, -.066f, .062f, .090f, .050f - slack), .040f); // escápula
        d = join(d, bone(m, y, z, .045f, 1.445f, -.016f, .165f, 1.398f, -.010f, .046f - slack, .052f - slack), .045f); // trapézio
        return carve(d, bone(x, y, z, 0f, 1.38f, -.150f, 0f, 1.02f, -.142f, .022f, .020f), .050f); // coluna
    }

    private static float shorts(float x, float y, float z) {
        float m = Math.abs(x);
        float hips = Math.max((length(x / .172f, 0f, (z + .004f) / .122f) - 1f) * .135f, Math.max(y - 1.032f, .800f - y));
        hips = join(hips, blob(m, y, z, .070f, .900f, -.062f, .078f, .085f, .070f), .040f); // glúteo
        float fold = .0045f * MathUtils.sin(MathUtils.atan2(z, m - .10f) * 5f + y * 9f) * soft(.86f, .68f, y);
        float flare = MathUtils.lerp(.096f, .113f, soft(.88f, .64f, y));
        float leg = length((m - MathUtils.lerp(.090f, .102f, soft(.88f, .64f, y))) / .97f, 0f, (z - .004f) / 1.06f) - flare - fold;
        leg = Math.max(leg, y - .990f);
        // cada perna tem o seu lado: a costura do meio fica aberta embaixo
        leg = Math.max(leg, soft(.80f, .77f, y) * .006f - m + .001f);
        float d = join(hips, leg, .060f);
        // por dentro da camisa, o cós fica sempre abaixo do tecido
        return y < .850f ? d : Math.max(d, shirtShape(x, y, z) + MathUtils.lerp(-.02f, .010f, soft(.850f, .872f, y)));
    }

    /** Camisa folgada: tronco e mangas numa peça só, com dobras de tecido. */
    private static float shirtShape(float x, float y, float z) {
        float m = Math.abs(x), around = MathUtils.atan2(z, x);
        float drape = soft(1.24f, .92f, y);
        float folds = .0062f * drape * MathUtils.sin(around * 7f + 3f * MathUtils.sin(y * 9f + x * 5f)) + .0040f * soft(1.05f, .93f, y) * MathUtils.sin(y * 62f + 3f * MathUtils.sin(around * 2f + x * 11f));
        float body = trunk(x, y, z, -.004f) - .009f * drape - folds;
        body = join(body, blob(m, y, z, .072f, .905f, -.060f, .086f, .110f, .078f), .040f);
        return join(body, sleeve(m, y, z), .048f);
    }

    private static float alongArm(float m, float y) { return (m - SHOULDER_X) * DIAGONAL - (y - SHOULDER_Y) * SLOPE; }

    private static boolean onArm(float m, float y) { return (m - SHOULDER_X) * SLOPE + (y - SHOULDER_Y) * DIAGONAL > -.12f; }

    private static float sleeve(float m, float y, float z) {
        float along = alongArm(m, y), out = (m - SHOULDER_X) * SLOPE + (y - SHOULDER_Y) * DIAGONAL;
        float crease = .0040f * MathUtils.sin(along * 58f + 2.2f * MathUtils.sin(MathUtils.atan2(z, out) * 2f)) * soft(.03f, .12f, along);
        return bone(along, out / 1.02f, z / 1.04f, 0f, -.004f, 0f, CUFF + .05f, -.004f, 0f, .060f, .069f) - crease;
    }

    private void shirt() {
        net(axis(-.40f, .40f, .0110f), axis(.850f, 1.505f, .0110f), axis(-.165f, .175f, .0110f), AthleteModel::shirtShape, (x, y, z) -> {
            float m = Math.abs(x), arm = soft(.030f, -.030f, sleeve(m, y, z) - trunk(x, y, z, 0f));
            side = x > 0f ? 1 : -1;
            float along = alongArm(m, y);
            if (arm * ramp(-.06f, .01f, along) > .001f) armChain(along, arm);
            else torsoChain(x, y);
        }, false);
        side = 1;
        // punho reto: o que passou da barra da manga volta para ela
        for (int i = 0; i < vertices.size; i += FLOATS) {
            if (vertices.get(i + 9) != SHIRT) continue;
            float x = vertices.get(i), y = vertices.get(i + 1), over = alongArm(Math.abs(x), y) - CUFF;
            if (over > 0f && onArm(Math.abs(x), y)) { vertices.set(i, x - Math.signum(x) * over * DIAGONAL); vertices.set(i + 1, y + over * SLOPE); }
            float inside = opening(x, vertices.get(i + 2));
            if (inside < .965f && y > 1.34f && inside > .5f) { float push = .965f / inside; vertices.set(i, x * push); vertices.set(i + 2, (vertices.get(i + 2) - NECK_Z) * push + NECK_Z); vertices.set(i + 1, Math.min(y, collarAt(x * push * 1.06f, (vertices.get(i + 2) - NECK_Z) * 1.06f + NECK_Z) - .004f)); }
        }
    }

    /** Além do punho ou acima da gola: ali a camisa não existe. */
    private boolean beyond(int vertex) {
        int i = (vertex - 1) * FLOATS;
        float x = vertices.get(i), y = vertices.get(i + 1);
        return alongArm(Math.abs(x), y) > CUFF - 1e-4f && onArm(Math.abs(x), y) || y > 1.34f && opening(x, vertices.get(i + 2)) < .9655f;
    }

    private static final float NECK_RX = .074f, NECK_RZ = .070f, NECK_Z = -.006f;
    private static float opening(float x, float z) { return length(x / NECK_RX, (z - NECK_Z) / NECK_RZ, 0f); }

    /** Altura da camisa naquele ponto do decote. */
    private static float collarAt(float x, float z) {
        float low = 1.36f, high = 1.53f;
        for (int i = 0; i < 16; i++) { float y = (low + high) / 2f; if (shirtShape(x, y, z) < 0f) low = y; else high = y; }
        return low;
    }

    private void collar() {
        int around = level == 0 ? 40 : level == 1 ? 22 : 12, tube = level == 0 ? 8 : 5, first = vertices.size / FLOATS;
        for (int i = 0; i < around; i++) for (int j = 0; j < tube; j++) {
            float a = MathUtils.PI2 * i / around, b = MathUtils.PI2 * j / tube, cx = MathUtils.cos(a), cz = MathUtils.sin(a), out = MathUtils.cos(b), up = MathUtils.sin(b);
            float r = 1f + out * .0055f / .072f, ex = cx * NECK_RX, ez = cz * NECK_RZ;
            float z = ez * r + NECK_Z, x = ex * r, y = collarAt(ex * 1.02f, ez * 1.02f + NECK_Z) + up * .0130f + .001f;
            headChain(y);
            add(x, y, z, cx * out, up, cz * out);
        }
        for (int i = 0; i < around; i++) for (int j = 0; j < tube; j++) {
            int a = first + i * tube + j, b = first + i * tube + (j + 1) % tube, c = first + (i + 1) % around * tube + (j + 1) % tube, d = first + (i + 1) % around * tube + j;
            indices.add(a, b, c);
            indices.add(a, c, d);
        }
    }

    // ---------------------------------------------------------------- cabeça

    static final float EYE_X = .0315f, EYE_Y = 1.6560f, EYE_Z = .0705f, EYE_RADIUS = .0128f;

    private static float skull(float x, float y, float z) {
        float m = Math.abs(x);
        float d = blob(x, y, z, 0f, 1.684f, -.010f, .0755f, .0900f, .0960f);
        d = join(d, blob(x, y, z, 0f, 1.624f, .022f, .0595f, .0800f, .0660f), .034f);
        d = join(d, bone(m, y, z, .0470f, 1.604f, .004f, .0150f, 1.562f, .067f, .0170f, .0165f), .026f);
        return join(d, blob(x, y, z, 0f, 1.557f, .0735f, .0200f, .0160f, .0165f), .020f);
    }

    private static float head(float x, float y, float z) {
        float m = Math.abs(x);
        float d = skull(x, y, z);
        float neck = bone(x, y, z, 0f, 1.420f, -.014f, 0f, 1.600f, -.012f, .0565f, .0490f);
        neck = join(neck, bone(m, y, z, .0500f, 1.612f, -.020f, .0130f, 1.455f, .034f, .0125f, .0110f), .022f);
        neck = join(neck, blob(x, y, z, 0f, 1.522f, .0420f, .0110f, .0150f, .0120f), .018f);
        neck = join(neck, bone(m, y, z, .022f, 1.492f, -.034f, .090f, 1.425f, -.018f, .028f, .026f), .040f);
        d = join(d, neck, .022f);
        if (z > .02f) {
            d = join(d, blob(m, y, z, .0430f, 1.6330f, .0560f, .0210f, .0150f, .0200f), .022f); // maçã do rosto
            d = join(d, bone(m, y, z, .0100f, 1.6740f, .0800f, .0430f, 1.6745f, .0610f, .0090f, .0080f), .016f); // arco da sobrancelha
            d = carve(d, blob(m, y, z, .0300f, EYE_Y - .001f, .0890f, .0185f, .0115f, .0165f), .013f); // órbita
            // pálpebras em volta do globo, com a fenda aberta
            float lid = length(m - EYE_X, y - EYE_Y, z - EYE_Z) - EYE_RADIUS - .0022f;
            lid = carve(lid, blob(m, y, z, EYE_X, EYE_Y - .0004f, .0880f, .0126f, .0043f, .0140f), .0022f);
            d = join(d, lid, .0060f);
            d = join(d, bone(x, y, z, 0f, 1.6660f, .0790f, 0f, 1.6300f, .0990f, .0075f, .0092f), .012f); // nariz
            d = join(d, blob(x, y, z, 0f, 1.6260f, .1010f, .0098f, .0088f, .0095f), .008f);
            d = join(d, blob(m, y, z, .0112f, 1.6225f, .0900f, .0068f, .0068f, .0095f), .006f);
            d = carve(d, blob(m, y, z, .0062f, 1.6150f, .0960f, .0034f, .0046f, .0052f), .003f);
            d = join(d, blob(x, y, z, 0f, 1.5955f, .0790f, .0270f, .0150f, .0140f), .014f); // boca
            d = join(d, blob(x, y, z, 0f, 1.5995f, .0885f, .0215f, .0050f, .0070f), .006f);
            d = join(d, blob(x, y, z, 0f, 1.5898f, .0878f, .0190f, .0062f, .0078f), .006f);
            d = carve(d, bone(m, y, z, 0f, 1.5948f, .0985f, .0215f, 1.5945f, .0890f, .0014f, .0010f), .004f);
            d = carve(d, blob(x, y, z, 0f, 1.5775f, .0930f, .0140f, .0050f, .0070f), .008f); // sulco do queixo
        }
        if (m > .055f && z < .04f) {
            float ear = blob(m, y - z * .25f, z, .0780f, 1.6500f, -.0140f, .0085f, .0310f, .0175f);
            ear = carve(ear, blob(m, y - z * .25f, z, .0870f, 1.6530f, -.0090f, .0075f, .0200f, .0095f), .004f);
            d = join(d, ear, .008f);
        }
        return d;
    }

    private void eyeball(int eye) {
        int rings = level == 0 ? 12 : 6, around = level == 0 ? 16 : 8, first = vertices.size / FLOATS;
        chain(1f, CHEST, HEAD_BONE);
        for (int i = 0; i <= rings; i++) for (int j = 0; j < around; j++) {
            float a = MathUtils.PI * i / rings, b = MathUtils.PI2 * j / around, nx = MathUtils.sin(a) * MathUtils.cos(b), ny = MathUtils.sin(a) * MathUtils.sin(b), nz = MathUtils.cos(a);
            add(eye * EYE_X + nx * EYE_RADIUS, EYE_Y + ny * EYE_RADIUS, EYE_Z + nz * EYE_RADIUS, nx, ny, nz);
        }
        for (int i = 0; i < rings; i++) for (int j = 0; j < around; j++) {
            int a = first + i * around + j, b = first + i * around + (j + 1) % around;
            indices.add(a, b, b + around);
            indices.add(a, b + around, a + around);
        }
    }

    /** Altura em que o cabelo começa, dando a volta na cabeça: testa, têmpora, costeleta, orelha e nuca. */
    private static final float[][] HAIRLINE = {{0f, 1.7260f}, {28f, 1.7240f}, {46f, 1.7060f}, {62f, 1.6900f}, {74f, 1.6480f}, {88f, 1.6440f}, {98f, 1.6860f}, {116f, 1.6720f}, {130f, 1.6200f}, {180f, 1.5920f}};

    static float hairline(float x, float z) {
        float angle = Math.abs(MathUtils.atan2(x, z + .010f)) * MathUtils.radiansToDegrees;
        int i = 0;
        while (i < HAIRLINE.length - 2 && angle > HAIRLINE[i + 1][0]) i++;
        return MathUtils.lerp(HAIRLINE[i][1], HAIRLINE[i + 1][1], soft(HAIRLINE[i][0], HAIRLINE[i + 1][0], angle));
    }

    private static float hair(float x, float y, float z, int style) {
        float line = hairline(x, z), back = soft(.02f, -.06f, z), thick;
        if (style == 2) line -= .045f * back + .012f * soft(.05f, 0f, z);
        float tuft = .0022f * MathUtils.sin(x * 190f + 2f * MathUtils.sin(z * 95f)) * MathUtils.sin(z * 170f + 2f * MathUtils.sin(x * 80f + y * 60f));
        float rise = soft(line - .004f, line + (style == 1 ? .030f : style == 2 ? .024f : .058f), y);
        if (style == 1) thick = MathUtils.lerp(.0045f, .0125f, soft(1.70f, 1.77f, y));
        else if (style == 2) thick = MathUtils.lerp(.0230f, .0200f, soft(1.70f, 1.77f, y)) + .004f * back;
        else { thick = .0430f; tuft = .0036f * MathUtils.sin(x * 150f) * MathUtils.sin(y * 150f) * MathUtils.sin(z * 150f); }
        float base = join(skull(x, y, z), bone(x, y, z, 0f, 1.500f, -.014f, 0f, 1.600f, -.012f, .0520f, .0490f), .022f);
        return base - rise * (thick + tuft) + (1f - rise) * .0075f;
    }
}
