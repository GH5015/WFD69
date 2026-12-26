package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

/** Peças usadas pelas duas maquetes. */
final class SceneParts {
    static final Color LINE = Color.valueOf("F1F3EA"), GRASS = Color.valueOf("3C7433"), LAWN = Color.valueOf("4B6E38"),
        CONCRETE = Color.valueOf("B9B4A6"), DARK_CONCRETE = Color.valueOf("8C887D"), ASPHALT = Color.valueOf("4A4D4F"),
        PAVING = Color.valueOf("A69C86"), STEEL = Color.valueOf("9AA3A8"), WHITE = Color.valueOf("EFEFEA"),
        CRANE = Color.valueOf("E8B023"), EARTH = Color.valueOf("5C4631"), LAMP = Color.valueOf("FFF6DC");
    private static final Color[] CARS = {Color.valueOf("B23A2E"), Color.valueOf("2F5F92"), Color.valueOf("E8E4D8"),
        Color.valueOf("3A3D42"), Color.valueOf("D3A63A"), Color.valueOf("5B8C6A"), Color.valueOf("8FA3AE")};
    private static final Color[] LEAVES = {Color.valueOf("3E6B34"), Color.valueOf("4C7A3A"), Color.valueOf("35602F"), Color.valueOf("5E8640")};
    private static final Color TRUNK = Color.valueOf("6A4B30");

    private SceneParts() { }

    private static final int LARGEST = 49999;

    /** Número fixo entre 0 e 1 para cada índice: a mesma maquete sai igual toda vez. */
    static float random(int seed) {
        // a tabela de seno estoura com ângulos enormes e passaria a devolver sempre o mesmo valor
        if (seed > LARGEST || seed < -LARGEST) seed %= LARGEST;
        float value = MathUtils.sin(seed * 12.9898f + 4.1414f) * 43758.547f;
        return value - (float) Math.floor(value);
    }

    /** Terreno do clube, em cima do chão da cidade. */
    static void base(SceneMesh mesh, float radius) {
        mesh.home().paint(LAWN, SceneMesh.GROUND, 0f).disc(0f, 0f, 0f, radius, 96);
        mesh.paint(CONCRETE).cone(0f, -.6f, 0f, radius + .3f, radius + .2f, .56f, 96);
    }

    /** Campo com marcações, metas e desgaste (0 = novo). O centro fica na origem atual da malha. */
    static void pitch(SceneMesh mesh, float length, float width, float wear, boolean apron) {
        if (apron) mesh.paint(GRASS.cpy().mul(.88f, .88f, .88f, 1f), SceneMesh.GROUND, 0f).plate(0f, .08f, 0f, length + 12f, width + 11f);
        mesh.paint(GRASS, SceneMesh.GRASS, wear).plate(0f, .16f, 0f, length, width);
        mesh.paint(LINE);
        float a = length / 2f, b = width / 2f, k = length / 105f, t = .34f, y = .28f;
        frame(mesh, 0f, 0f, a, b, y, t);
        mesh.plate(0f, y, 0f, t, width);
        ring(mesh, 0f, 0f, 9.15f * k, 0f, 360f, y, t);
        mesh.disc(0f, y, 0f, .5f * k + .1f, 10);
        for (int side = -1; side <= 1; side += 2) {
            mesh.paint(LINE);
            box(mesh, side, a, 16.5f * k, Math.min(b - 1f, 20.15f * k), y, t);
            box(mesh, side, a, 5.5f * k, 9.16f * k, y, t);
            mesh.disc(side * (a - 11f * k), y, 0f, .45f * k + .1f, 8);
            ring(mesh, side * (a - 11f * k), 0f, 9.15f * k, side > 0 ? 127f : -53f, 106f, y, t);
            goal(mesh, side * a, side, k);
        }
    }

    private static void frame(SceneMesh mesh, float x, float z, float a, float b, float y, float t) {
        mesh.plate(x, y, z - b, a * 2f + t, t).plate(x, y, z + b, a * 2f + t, t);
        mesh.plate(x - a, y, z, t, b * 2f).plate(x + a, y, z, t, b * 2f);
    }

    private static void box(SceneMesh mesh, int side, float a, float depth, float half, float y, float t) {
        mesh.plate(side * (a - depth), y, 0f, t, half * 2f);
        mesh.plate(side * (a - depth / 2f), y, -half, depth, t).plate(side * (a - depth / 2f), y, half, depth, t);
    }

    /** Coroa plana e contínua em volta da origem. */
    static void band(SceneMesh mesh, float in, float out, float y, int steps) { ring(mesh, 0f, 0f, (in + out) / 2f, 0f, 360f, y, out - in, steps); }

    static void ring(SceneMesh mesh, float x, float z, float radius, float from, float sweep, float y, float t) {
        ring(mesh, x, z, radius, from, sweep, y, t, Math.max(6, Math.round(sweep / 9f)));
    }

    static void ring(SceneMesh mesh, float x, float z, float radius, float from, float sweep, float y, float t, int steps) {
        for (int i = 0; i < steps; i++) {
            float p = from + sweep * i / steps, q = from + sweep * (i + 1) / steps, in = radius - t / 2f, out = radius + t / 2f;
            mesh.quad(x + MathUtils.cosDeg(p) * in, y, z + MathUtils.sinDeg(p) * in, x + MathUtils.cosDeg(q) * in, y, z + MathUtils.sinDeg(q) * in,
                x + MathUtils.cosDeg(q) * out, y, z + MathUtils.sinDeg(q) * out, x + MathUtils.cosDeg(p) * out, y, z + MathUtils.sinDeg(p) * out, 0f, 0f, 0f, 0f);
        }
    }

    private static void goal(SceneMesh mesh, float x, int side, float k) {
        float half = 3.9f * Math.max(k, .8f), height = 2.9f * Math.max(k, .8f), back = x + side * 2.4f, bar = .26f;
        mesh.paint(WHITE).box(x, 0f, -half, bar, height, bar).box(x, 0f, half, bar, height, bar).box(x, height - bar, 0f, bar, bar, half * 2f);
        mesh.paint(WHITE, SceneMesh.NET, 0f);
        mesh.quad(back, 0f, -half, back, 0f, half, x, height, half, x, height, -half, 0f, 0f, half * 2f, height * 1.3f);
        for (int s = -1; s <= 1; s += 2) mesh.quad(x, 0f, s * half, back, 0f, s * half, x, height, s * half, x, height, s * half, 0f, 0f, 2.4f, height);
    }

    /** Quem corre em campo; {@code roam} é o raio do trajeto, zero para quem fica parado. */
    static void person(SceneMesh mesh, float x, float y, float z, Color shirt, Color shorts, float phase, float roam) {
        int who = Math.abs(Math.round(phase * 10f)) + Math.round(Math.abs(x * 3f + z * 7f));
        Color skin = SKINS[who % SKINS.length], hair = HAIRS[who / 3 % HAIRS.length];
        float tall = .94f + random(who) * .14f;
        mesh.pin(phase, roam).paint(skin, SceneMesh.MOVING, 0f);
        for (int s = -1; s <= 1; s += 2) {
            mesh.cone(x + s * .13f, y, z + s * .10f, .08f, .11f, .48f * tall, 5);
            mesh.beam(x + s * .27f, y + 1.40f * tall, z, x + s * .36f, y + .88f * tall, z + s * .10f, .12f);
        }
        mesh.sphere(x, y + 1.66f * tall, z, .145f, 6);
        mesh.paint(hair, SceneMesh.MOVING, 0f).cone(x, y + 1.68f * tall, z, .155f, .09f, .12f, 6);
        mesh.paint(shorts, SceneMesh.MOVING, 0f);
        for (int s = -1; s <= 1; s += 2) mesh.cone(x + s * .12f, y + .46f * tall, z + s * .05f, .14f, .16f, .44f * tall, 5);
        mesh.paint(shirt, SceneMesh.MOVING, 0f).cone(x, y + .86f * tall, z, .22f, .27f, .50f * tall, 7).cone(x, y + 1.36f * tall, z, .27f, .09f, .12f * tall, 7);
        for (int s = -1; s <= 1; s += 2) mesh.beam(x + s * .22f, y + 1.44f * tall, z, x + s * .31f, y + 1.18f * tall, z, .17f);
        mesh.loose();
    }

    private static final Color[] SKINS = {Color.valueOf("E3B48F"), Color.valueOf("8D5A3C"), Color.valueOf("C98F68"), Color.valueOf("5E3B28"), Color.valueOf("D8A27C")};
    private static final Color[] HAIRS = {Color.valueOf("241A14"), Color.valueOf("4A3323"), Color.valueOf("15110F"), Color.valueOf("8C6B42"), Color.valueOf("7D7A74")};

    // ---------------------------------------------------------------- plantas

    static final int BROAD = 0, CONIFER = 1, PALM = 2, CYPRESS = 3, POPLAR = 4;

    /** Árvore do lugar: cada cidade tem a sua mistura. */
    static int species(SceneSurroundings.Style style, int seed) {
        float one = random(seed * 3 + 17);
        switch (style) {
            case TROPICAL: return one < .34f ? PALM : BROAD;
            case DESERT: return one < .62f ? PALM : one < .74f ? CYPRESS : BROAD;
            case MEDITERRANEAN: return one < .28f ? CYPRESS : one < .38f ? PALM : BROAD;
            case CONTINENTAL: return one < .26f ? CONIFER : one < .40f ? POPLAR : BROAD;
            case ASIAN: return one < .30f ? CONIFER : BROAD;
            case BRICK: return one < .14f ? POPLAR : one < .22f ? CONIFER : BROAD;
            default: return one < .10f ? CONIFER : BROAD;
        }
    }

    static void tree(SceneMesh mesh, float x, float z, int seed) { tree(mesh, x, z, seed, SceneSurroundings.Style.CONTINENTAL); }
    static void tree(SceneMesh mesh, float x, float z, int seed, SceneSurroundings.Style style) { plant(mesh, x, 0f, z, .85f + random(seed) * .55f, seed, species(style, seed), 2); }

    /** @param detail 0 para o horizonte, 1 para as ruas, 2 para perto da câmera */
    static void plant(SceneMesh mesh, float x, float y, float z, float size, int seed, int kind, int detail) {
        if (photographed(mesh, x, y, z, size, seed, kind)) return;
        mesh.at(x, y, z, random(seed + 5) * 360f);
        Color leaf = LEAVES[Math.floorMod(seed, LEAVES.length)];
        int sides = detail == 0 ? 5 : detail == 1 ? 6 : 8;
        if (kind == PALM) {
            float tall = 7.5f * size, lean = (random(seed + 8) - .5f) * 1.8f;
            mesh.paint(Color.valueOf("8A7355"));
            if (detail == 0) mesh.cone(0f, 0f, 0f, .22f, .16f, tall, 3);
            else for (int i = 0; i < 3; i++) mesh.beam(lean * i * i / 9f, tall * i / 3f, 0f, lean * (i + 1) * (i + 1) / 9f, tall * (i + 1) / 3f, 0f, .42f - i * .06f);
            mesh.paint(PALMS[Math.floorMod(seed, PALMS.length)], SceneMesh.FOLIAGE, 1f);
            int fronds = detail == 0 ? 5 : detail == 1 ? 7 : 10;
            for (int i = 0; i < fronds; i++) {
                float a = 360f * i / fronds + random(seed + i) * 20f, c = MathUtils.cosDeg(a), s = MathUtils.sinDeg(a), out = (2.5f + random(seed + i * 3) * .7f) * size, wide = .55f * size, up = (.5f + .6f * random(seed + i * 7)) * size;
                mesh.quad(lean, tall, 0f, lean + c * out * .5f - s * wide, tall + up, s * out * .5f + c * wide, lean + c * out, tall - up * .9f, s * out, lean + c * out * .5f + s * wide, tall + up, s * out * .5f - c * wide, 0f, 0f, 1f, 1f);
            }
        } else if (kind == CONIFER) {
            float tall = 9.5f * size;
            mesh.paint(TRUNK).cone(0f, 0f, 0f, .32f * size, 0f, tall * .5f, 3);
            mesh.paint(PINES[Math.floorMod(seed, PINES.length)], SceneMesh.FOLIAGE, 0f);
            int layers = detail == 0 ? 1 : detail == 1 ? 2 : 4;
            for (int i = 0; i < layers; i++) {
                float from = .14f + .62f * i / layers, wide = 2.3f * size * (1f - .78f * i / layers);
                mesh.cone(0f, tall * from, 0f, wide, 0f, tall * Math.min(1f - from, detail == 0 ? .86f : 1.15f / layers + .12f), sides);
            }
        } else if (kind == CYPRESS || kind == POPLAR) {
            float tall = (kind == CYPRESS ? 8f : 11f) * size, wide = (kind == CYPRESS ? .95f : 1.6f) * size;
            mesh.paint(TRUNK).cone(0f, 0f, 0f, .24f * size, 0f, tall * .4f, 3);
            mesh.paint(kind == CYPRESS ? PINES[Math.floorMod(seed, PINES.length)] : leaf, SceneMesh.FOLIAGE, 0f);
            blob(mesh, 0f, tall * .56f, 0f, wide, tall * .46f, sides, detail == 2 ? 5 : 3, seed);
        } else {
            float tall = 7.6f * size, crown = 2.9f * size;
            mesh.paint(TRUNK).cone(0f, 0f, 0f, .34f * size, 0f, tall * .72f, detail == 2 ? 6 : 3);
            mesh.paint(leaf, SceneMesh.FOLIAGE, 0f);
            if (detail < 2) blob(mesh, 0f, tall * .66f, 0f, crown, crown * .92f, sides, 3, seed);
            else {
                blob(mesh, 0f, tall * .70f, 0f, crown * .84f, crown * .80f, 7, 4, seed);
                for (int i = 0; i < 3; i++) {
                    float a = 120f * i + random(seed + i * 9) * 60f, out = crown * (.50f + .2f * random(seed + i));
                    if (i == 2) mesh.paint(LEAVES[(Math.floorMod(seed, LEAVES.length) + 1) % LEAVES.length], SceneMesh.FOLIAGE, 0f);
                    blob(mesh, MathUtils.cosDeg(a) * out, tall * (.54f + .12f * random(seed + i * 4)), MathUtils.sinDeg(a) * out, crown * .56f, crown * .50f, 6, 3, seed + i);
                }
            }
        }
        mesh.home();
    }

    /** Altura de cada espécie com tamanho 1, em metros, na ordem dos tipos. */
    private static final float[] HEIGHTS = {8.8f, 10.5f, 8.8f, 9.6f, 12.2f};
    private static final Color SHADE = new Color();

    /** Planta uma das árvores fotografadas da espécie; falso quando não há nenhuma e a copa precisa ser modelada. */
    private static boolean photographed(SceneMesh mesh, float x, float y, float z, float size, int seed, int kind) {
        Array<PhotoLibrary.Tree> trees = PhotoLibrary.trees();
        int fit = 0;
        for (PhotoLibrary.Tree tree : trees) if (tree.kind == kind) fit++;
        if (fit == 0) return false;
        int pick = Math.min(fit - 1, (int) (random(seed * 11 + 29) * fit));
        for (PhotoLibrary.Tree tree : trees) {
            if (tree.kind != kind || pick-- > 0) continue;
            float tall = HEIGHTS[kind] * size, light = .43f + .13f * random(seed + 41), warm = (random(seed * 5 + 3) - .5f) * .07f;
            mesh.sprout(x, y, z, tall * tree.side, tall * tree.center, random(seed + 5) * MathUtils.PI2, tree.row, SHADE.set(light + warm, light, light - warm * .6f, 1f));
            return true;
        }
        return false;
    }

    private static final Color[] PALMS = {Color.valueOf("5C8436"), Color.valueOf("6B8F3E"), Color.valueOf("4F7A34")};
    private static final Color[] PINES = {Color.valueOf("2C4F32"), Color.valueOf("335A35"), Color.valueOf("27472F")};

    /** Copa irregular com luz macia: a normal aponta para fora do centro, não para fora de cada face. */
    private static void blob(SceneMesh mesh, float x, float y, float z, float wide, float tall, int sides, int rings, int seed) {
        for (int i = 0; i < rings; i++) for (int s = 0; s < sides; s++) {
            if (i > 0) { leaf(mesh, x, y, z, wide, tall, sides, rings, seed, i, s + 1); leaf(mesh, x, y, z, wide, tall, sides, rings, seed, i, s); leaf(mesh, x, y, z, wide, tall, sides, rings, seed, i + 1, s); }
            if (i < rings - 1) { leaf(mesh, x, y, z, wide, tall, sides, rings, seed, i, s + (i == 0 ? 0 : 1)); leaf(mesh, x, y, z, wide, tall, sides, rings, seed, i + 1, s); leaf(mesh, x, y, z, wide, tall, sides, rings, seed, i + 1, s + 1); }
        }
    }

    private static void leaf(SceneMesh mesh, float x, float y, float z, float wide, float tall, int sides, int rings, int seed, int ring, int side) {
        int s = side % sides;
        float up = -90f + 180f * ring / rings, a = 360f * s / sides, flat = MathUtils.cosDeg(up), c = MathUtils.cosDeg(a) * flat, n = MathUtils.sinDeg(a) * flat, h = MathUtils.sinDeg(up);
        float swell = .84f + .32f * random(seed * 7 + ring * 13 + (ring == 0 || ring == rings ? 0 : s) * 5);
        mesh.vertex(x + c * wide * swell, y + h * tall * swell, z + n * wide * swell, c, h, n, 0f, 0f);
    }

    // ---------------------------------------------------------------- veículos

    static void car(SceneMesh mesh, float x, float z, float yaw, int seed) { car(mesh, x, z, yaw, seed, .12f); }

    static void car(SceneMesh mesh, float x, float z, float yaw, int seed, float ground) {
        mesh.at(x, ground, z, yaw);
        body(mesh, CARS[Math.floorMod(seed, CARS.length)], SceneMesh.PLAIN, 0f, Math.floorMod(seed / 7, 5) == 0);
        mesh.home();
    }

    private static void body(SceneMesh mesh, Color paint, int material, float param, boolean van) {
        float roof = van ? 1.95f : 1.42f, front = van ? 1.35f : .62f, back = van ? -1.95f : -1.35f;
        mesh.paint(paint, material, param);
        // carroceria com capô e porta-malas mais baixos que a cabine
        mesh.quad(-2.1f, .28f, .85f, 2.1f, .28f, .85f, 2.05f, .80f, .82f, -2.05f, .88f, .82f, 0f, 0f, 1f, 1f);
        mesh.quad(2.1f, .28f, -.85f, -2.1f, .28f, -.85f, -2.05f, .88f, -.82f, 2.05f, .80f, -.82f, 0f, 0f, 1f, 1f);
        mesh.quad(2.1f, .28f, .85f, 2.1f, .28f, -.85f, 2.05f, .80f, -.82f, 2.05f, .80f, .82f, 0f, 0f, 1f, 1f);
        mesh.quad(-2.1f, .28f, -.85f, -2.1f, .28f, .85f, -2.05f, .88f, .82f, -2.05f, .88f, -.82f, 0f, 0f, 1f, 1f);
        mesh.quad(-2.05f, .88f, .82f, 2.05f, .80f, .82f, 2.05f, .80f, -.82f, -2.05f, .88f, -.82f, 0f, 0f, 1f, 1f);
        mesh.quad(back + .3f, roof, .62f, front - .1f, roof, .62f, front - .1f, roof, -.62f, back + .3f, roof, -.62f, 0f, 0f, 1f, 1f);
        mesh.paint(WINDSHIELD, material, param);
        mesh.quad(back, .86f, .80f, front + .45f, .82f, .80f, front - .1f, roof, .62f, back + .3f, roof, .62f, 0f, 0f, 1f, 1f);
        mesh.quad(front + .45f, .82f, -.80f, back, .86f, -.80f, back + .3f, roof, -.62f, front - .1f, roof, -.62f, 0f, 0f, 1f, 1f);
        mesh.quad(front + .45f, .82f, .80f, front + .45f, .82f, -.80f, front - .1f, roof, -.62f, front - .1f, roof, .62f, 0f, 0f, 1f, 1f);
        mesh.quad(back, .86f, -.80f, back, .86f, .80f, back + .3f, roof, .62f, back + .3f, roof, -.62f, 0f, 0f, 1f, 1f);
        mesh.paint(TYRE, material, param);
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) mesh.quad(s * 1.3f - .34f, .02f, t * .87f, s * 1.3f + .34f, .02f, t * .87f, s * 1.3f + .34f, .66f, t * .87f, s * 1.3f - .34f, .66f, t * .87f, 0f, 0f, 1f, 1f);
    }

    private static final Color WINDSHIELD = Color.valueOf("26323A"), TYRE = Color.valueOf("1B1D1F");

    /** Carro em movimento: {@code length} é o trecho reto que ele percorre ou, negativo, o raio da volta em torno da origem. */
    static void moving(SceneMesh mesh, float x, float z, float yaw, int seed, float phase, float length, float way) {
        mesh.at(x, -.40f, z, yaw).pin(phase, length);
        if (length < 0f) mesh.at(x, -.02f, z, yaw);
        body(mesh, CARS[Math.floorMod(seed, CARS.length)], SceneMesh.DRIVE, way, Math.floorMod(seed / 7, 4) == 0);
        mesh.paint(LAMP, SceneMesh.DRIVE, way);
        for (int s = -1; s <= 1; s += 2) mesh.quad(2.12f, .48f, s * .60f + .18f, 2.12f, .48f, s * .60f - .18f, 2.12f, .70f, s * .60f - .18f, 2.12f, .70f, s * .60f + .18f, 0f, 0f, 1f, 1f);
        mesh.loose().home();
    }

    /** Poste de rua com o braço virado para a pista. */
    static void roadLamp(SceneMesh mesh, float x, float z, float yaw) {
        mesh.at(x, 0f, z, yaw).paint(STEEL).cone(0f, -.4f, 0f, .16f, .09f, 8.4f, 4).beam(0f, 8f, 0f, 1.9f, 8.5f, 0f, .14f);
        mesh.paint(LAMP, SceneMesh.LIGHT, 0f).box(2.1f, 8.36f, 0f, .9f, .16f, .34f);
        mesh.home();
    }

    static void bus(SceneMesh mesh, float x, float z, float yaw, Color shirt, Color trim) {
        mesh.at(x, .12f, z, yaw);
        mesh.paint(shirt).box(0f, .5f, 0f, 12f, 1.5f, 2.7f);
        mesh.paint(Color.valueOf("26323A")).box(0f, 2f, 0f, 11.8f, 1.0f, 2.6f);
        mesh.paint(trim).box(0f, 3f, 0f, 12f, .35f, 2.7f);
        mesh.paint(Color.valueOf("202326")).box(-3.6f, 0f, 0f, 1.1f, .9f, 2.75f).box(3.8f, 0f, 0f, 1.1f, .9f, 2.75f);
        mesh.home();
    }

    static void streetLamp(Scene scene, float x, float z) {
        scene.solid.home().paint(STEEL).box(x, 0f, z, .28f, 6.5f, .28f);
        scene.solid.paint(LAMP, SceneMesh.LIGHT, 0f).box(x, 6.5f, z, 1f, .5f, 1f);
    }

    /** Torre de refletores virada para o centro do campo. */
    static void floodlight(Scene scene, float x, float z, float height, float size, float targetX, float targetZ) {
        SceneMesh mesh = scene.solid;
        float yaw = MathUtils.atan2(targetX - x, targetZ - z) * MathUtils.radiansToDegrees;
        mesh.at(x, 0f, z, yaw).paint(STEEL);
        lattice(mesh, 0f, 0f, 0f, size * .55f, height, height / 8f);
        mesh.paint(DARK_CONCRETE).box(0f, height, 0f, size * 1.7f, size * 1.15f, .8f);
        mesh.paint(LAMP, SceneMesh.LIGHT, 0f);
        for (int column = 0; column < 5; column++) for (int row = 0; row < 3; row++)
            mesh.box((column - 2) * size * .32f, height + size * (.10f + row * .34f), .55f, size * .22f, size * .24f, .3f);
        mesh.home();
        scene.lamps.add(new com.badlogic.gdx.math.Vector3(x, height + size * .5f, z));
    }

    /** Treliça de quatro pernas. */
    static void lattice(SceneMesh mesh, float x, float y, float z, float side, float height, float step) {
        float h = side / 2f, t = Math.max(.22f, side * .12f);
        for (int i = 0; i < 4; i++) mesh.box(x + (i % 2 == 0 ? -h : h), y, z + (i < 2 ? -h : h), t, height, t);
        for (float level = 0f; level + step <= height + .01f; level += step) for (int s = -1; s <= 1; s += 2) {
            mesh.beam(x - h, y + level, z + s * h, x + h, y + level + step, z + s * h, t * .6f);
            mesh.beam(x + s * h, y + level, z - h, x + s * h, y + level + step, z + h, t * .6f);
        }
    }

    static void crane(SceneMesh mesh, float x, float z, float height, float reach, float yaw) {
        mesh.at(x, 0f, z, yaw).paint(DARK_CONCRETE).box(0f, 0f, 0f, 6f, 1.2f, 6f);
        mesh.paint(CRANE);
        lattice(mesh, 0f, 1f, 0f, 2.2f, height, 4f);
        mesh.box(1.8f, height - 1f, 0f, 1.8f, 2.4f, 1.8f);
        mesh.beam(-reach * .32f, height + 1.6f, 0f, reach, height + 1.6f, 0f, 1f);
        mesh.beam(0f, height, 0f, 0f, height + 8f, 0f, 1.1f);
        mesh.beam(0f, height + 8f, 0f, reach * .72f, height + 2f, 0f, .35f);
        mesh.beam(0f, height + 8f, 0f, -reach * .30f, height + 2f, 0f, .35f);
        mesh.paint(DARK_CONCRETE).box(-reach * .30f, height - 1.6f, 0f, 4f, 3f, 2.6f);
        mesh.paint(STEEL).beam(reach * .7f, height + 1.4f, 0f, reach * .7f, height * .55f, 0f, .25f);
        mesh.paint(CONCRETE).box(reach * .7f, height * .55f - 1.4f, 0f, 5f, 1.4f, 1.8f);
        mesh.home();
    }

    /** Andaime em volta de uma caixa. */
    static void scaffold(SceneMesh mesh, float x, float z, float w, float d, float height) {
        mesh.home().paint(CRANE);
        float a = w / 2f + 1.2f, b = d / 2f + 1.2f;
        for (float level = 2.6f; level <= height + .1f; level += 2.6f) {
            mesh.beam(x - a, level, z - b, x + a, level, z - b, .22f).beam(x - a, level, z + b, x + a, level, z + b, .22f);
            mesh.beam(x - a, level, z - b, x - a, level, z + b, .22f).beam(x + a, level, z - b, x + a, level, z + b, .22f);
        }
        int across = Math.max(2, Math.round(w / 4f)), along = Math.max(2, Math.round(d / 4f));
        for (int i = 0; i <= across; i++) for (int s = -1; s <= 1; s += 2) mesh.box(x - a + 2f * a * i / across, 0f, z + s * b, .24f, height + 1.2f, .24f);
        for (int i = 0; i <= along; i++) for (int s = -1; s <= 1; s += 2) mesh.box(x + s * a, 0f, z - b + 2f * b * i / along, .24f, height + 1.2f, .24f);
    }

    static void flag(SceneMesh mesh, float x, float z, float height, Color color) {
        mesh.home().paint(WHITE).box(x, 0f, z, .3f, height, .3f);
        mesh.paint(color).quad(x + .1f, height - 3.2f, z, x + 5f, height - 3.5f, z + .7f, x + 5f, height - .5f, z + .7f, x + .1f, height - .2f, z, 0f, 0f, 1f, 1f);
    }
}
