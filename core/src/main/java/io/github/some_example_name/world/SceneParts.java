package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/** Peças usadas pelas duas maquetes. */
final class SceneParts {
    static final Color LINE = Color.valueOf("F1F3EA"), GRASS = Color.valueOf("3F8A3A"), LAWN = Color.valueOf("56803F"),
        CONCRETE = Color.valueOf("B9B4A6"), DARK_CONCRETE = Color.valueOf("8C887D"), ASPHALT = Color.valueOf("4A4D4F"),
        PAVING = Color.valueOf("C6BBA0"), STEEL = Color.valueOf("9AA3A8"), WHITE = Color.valueOf("EFEFEA"),
        CRANE = Color.valueOf("E8B023"), EARTH = Color.valueOf("5C4631"), LAMP = Color.valueOf("FFF6DC");
    private static final Color[] CARS = {Color.valueOf("B23A2E"), Color.valueOf("2F5F92"), Color.valueOf("E8E4D8"),
        Color.valueOf("3A3D42"), Color.valueOf("D3A63A"), Color.valueOf("5B8C6A"), Color.valueOf("8FA3AE")};
    private static final Color[] LEAVES = {Color.valueOf("3E6B34"), Color.valueOf("4C7A3A"), Color.valueOf("35602F"), Color.valueOf("5E8640")};
    private static final Color TRUNK = Color.valueOf("6A4B30");

    private SceneParts() { }

    /** Número fixo entre 0 e 1 para cada índice: a mesma maquete sai igual toda vez. */
    static float random(int seed) {
        float value = MathUtils.sin(seed * 12.9898f + 4.1414f) * 43758.547f;
        return value - (float) Math.floor(value);
    }

    /** Base redonda com a borda de terra aparente. */
    static void base(SceneMesh mesh, float radius) {
        mesh.home().paint(LAWN, SceneMesh.GROUND, 0f).disc(0f, 0f, 0f, radius, 96);
        mesh.paint(EARTH, SceneMesh.GROUND, 0f).cone(0f, -7f, 0f, radius * .985f, radius, 6.9f, 96);
        mesh.paint(CONCRETE).cone(0f, -8.5f, 0f, radius * .985f, radius * .985f, 1.5f, 96);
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

    static void ring(SceneMesh mesh, float x, float z, float radius, float from, float sweep, float y, float t) {
        int steps = Math.max(6, Math.round(sweep / 9f));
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
        body(mesh, x, y, z, .85f, .85f, .5f, shorts, phase, roam);
        body(mesh, x, y + .85f, z, 1.0f, .95f, .6f, shirt, phase, roam);
        body(mesh, x, y + 1.82f, z, .52f, .52f, .5f, SKINS[Math.abs(Math.round(phase * 10f)) % SKINS.length], phase, roam);
    }

    private static final Color[] SKINS = {Color.valueOf("E3B48F"), Color.valueOf("8D5A3C"), Color.valueOf("C98F68"), Color.valueOf("5E3B28")};

    private static void body(SceneMesh mesh, float x, float y, float z, float w, float h, float d, Color color, float phase, float roam) {
        mesh.paint(color, SceneMesh.MOVING, 0f);
        float x0 = x - w / 2f, x1 = x + w / 2f, z0 = z - d / 2f, z1 = z + d / 2f, top = y + h;
        mesh.quad(x0, y, z1, x1, y, z1, x1, top, z1, x0, top, z1, phase, roam, phase, roam);
        mesh.quad(x1, y, z0, x0, y, z0, x0, top, z0, x1, top, z0, phase, roam, phase, roam);
        mesh.quad(x1, y, z1, x1, y, z0, x1, top, z0, x1, top, z1, phase, roam, phase, roam);
        mesh.quad(x0, y, z0, x0, y, z1, x0, top, z1, x0, top, z0, phase, roam, phase, roam);
        mesh.quad(x0, top, z1, x1, top, z1, x1, top, z0, x0, top, z0, phase, roam, phase, roam);
    }

    static void tree(SceneMesh mesh, float x, float z, int seed) {
        float size = .8f + random(seed) * .7f, height = 6.2f * size;
        mesh.at(x, 0f, z, random(seed + 5) * 360f);
        mesh.paint(TRUNK).box(0f, 0f, 0f, .6f * size, 2.4f * size, .6f * size);
        mesh.paint(LEAVES[seed % LEAVES.length], SceneMesh.FOLIAGE, 0f);
        if (seed % 3 == 0) mesh.cone(0f, 1.6f * size, 0f, 2.3f * size, .1f, height * 1.25f, 7);
        else mesh.sphere(0f, 2.2f * size + height * .32f, 0f, height * .42f, 8);
        mesh.home();
    }

    static void car(SceneMesh mesh, float x, float z, float yaw, int seed) {
        mesh.at(x, .12f, z, yaw);
        mesh.paint(CARS[Math.floorMod(seed, CARS.length)]).box(0f, .3f, 0f, 4.3f, .75f, 1.85f);
        mesh.paint(Color.valueOf("2A3338")).box(-.2f, 1.05f, 0f, 2.3f, .62f, 1.6f);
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
