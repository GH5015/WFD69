package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/** Centro de treinamento: cada estrutura cresce um pouco a cada nível, sempre mantendo o que já tinha. */
public final class CampusScene extends Scene {
    public static final String FIELD = "CAMPO", TRAINING = "TRAINING", MEDICAL = "MEDICAL", SCOUTING = "SCOUTING";
    private static final int TOP = 5;

    /** Nível atual e obra de cada estrutura, na ordem treinamento, médico e prospecção. */
    public static final class Spec {
        public final int[] levels = {3, 3, 3};
        /** Avanço da obra de 0 a 1; negativo quando não há obra. */
        public final float[] progress = {-1f, -1f, -1f};
        /** Estrutura cujo próximo nível aparece em luz dourada; -1 para nenhuma. */
        public int preview = -1;
        public int seed, season = 1969;
        /** Clube dono do centro: dele saem a paisagem e a cidade ao longe. */
        public String club = "";
        public Color shirt = Color.WHITE, trim = Color.DARK_GRAY;

        String signature() {
            StringBuilder text = new StringBuilder().append(preview).append('/').append(seed).append('/').append(season).append('/').append(club);
            for (int i = 0; i < 3; i++) text.append('/').append(levels[i]).append(':').append(Math.round(progress[i] * 50f));
            return text.toString();
        }
        @Override public boolean equals(Object other) { return other instanceof Spec && signature().equals(((Spec) other).signature()); }
        @Override public int hashCode() { return signature().hashCode(); }
    }

    private static final Color BRICK = Color.valueOf("B98A68"), CREAM = Color.valueOf("DDD3BC"), CLINIC = Color.valueOf("EDEFEA"),
        RED = Color.valueOf("C93A32"), SLATE = Color.valueOf("5E6B72"), POOL = Color.valueOf("3FA6BE"), GLASS = Color.valueOf("9FC0C8");

    private final Spec spec;
    private int facility;
    /** Tamanho da maquete sem o bosque, que recua quando o clube cresce. */
    final int structures;

    public CampusScene(Spec spec) {
        this.spec = spec;
        radius = 122f;
        flood = 175f;
        homeDistance = 272f;
        homeYaw = 24f;
        homePitch = 36f;
        homeTarget.set(2f, 0f, 4f);
        nearest = 38f;
        SceneParts.base(solid, radius);
        grounds();
        training();
        medical();
        scouting();
        structures = solid.vertices();
        trees();
        SceneSurroundings.country(this, spec.club, spec.seed, spec.season, radius);
    }

    /** Malha em que a peça do nível entra: pronta, em projeto ou nenhuma. */
    private SceneMesh part(int level) {
        if (level <= spec.levels[facility]) return solid.home();
        boolean project = spec.preview == facility || spec.progress[facility] >= 0f;
        return project && level == spec.levels[facility] + 1 ? ghost.home() : null;
    }

    private boolean exists(int level) { return level <= spec.levels[facility]; }

    /** Canteiro no lugar em que o próximo nível vai aparecer. */
    private void site(float[][] places) {
        int next = spec.levels[facility] + 1;
        if (spec.progress[facility] < 0f || next > TOP) return;
        float[] p = places[next];
        float height = Math.max(3f, p[4] * MathUtils.clamp(spec.progress[facility] + .15f, .2f, 1f));
        SceneParts.scaffold(solid, p[0], p[1], p[2], p[3], height);
        SceneParts.crane(solid, p[0] + p[2] / 2f + 6f, p[1] - p[3] / 2f - 5f, p[4] + 20f, 30f, 150f);
        solid.home().paint(SceneParts.EARTH, SceneMesh.GROUND, 0f).cone(p[0] - p[2] / 2f - 5f, 0f, p[1] + p[3] / 2f + 4f, 3.4f, .2f, 2.2f, 9);
        for (int i = 0; i < 4; i++) SceneParts.person(solid, p[0] - 4f + i * 3f, .1f, p[1] + p[3] / 2f + 4f, SceneParts.CRANE, SLATE, i * 1.9f, .5f);
    }

    // ---------------------------------------------------------------- terreno

    private void grounds() {
        SceneMesh mesh = solid.home();
        mesh.paint(SceneParts.ASPHALT, SceneMesh.GROUND, 0f);
        mesh.plate(6f, .06f, 88f, 9f, 76f).plate(43f, .05f, 60f, 82f, 8f).plate(48f, .055f, -4f, 7f, 130f).plate(-3f, .05f, 60f, 26f, 8f);
        mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(8f, .09f, 32f, 50f, 34f).plate(4f, .07f, -8f, 62f, 50f)
            .plate(66f, .08f, 26f, 30f, 46f).plate(66f, .075f, -42f, 34f, 30f);
        mesh.paint(spec.shirt).disc(8f, .16f, 32f, 10.6f, 40);
        mesh.paint(SceneParts.WHITE).disc(8f, .20f, 32f, 9.9f, 40);
        mesh.paint(Color.WHITE, SceneMesh.CREST, 0f).plate(8f, .31f, 32f, 17f, 17f);
        // portaria
        for (int s = -1; s <= 1; s += 2) mesh.paint(spec.shirt).box(6f + s * 7f, 0f, 104f, 2f, 8f, 2f);
        mesh.paint(spec.trim).box(6f, 8f, 104f, 16f, 1.4f, 2f);
        mesh.paint(Color.WHITE, SceneMesh.CREST, .6f).quad(3.4f, 8.6f, 105.2f, 8.6f, 8.6f, 105.2f, 8.6f, 13.8f, 105.2f, 3.4f, 13.8f, 105.2f, -1f, -1f, 1f, 1f);
        SceneParts.bus(mesh, 22f, 65.5f, 0f, spec.shirt, spec.trim);
        for (int i = 0; i < 9; i++) if (i != 4) SceneParts.car(mesh, 38f + i * 3.4f, 66.5f, 90f, (int) (SceneParts.random(i + 3) * 70f));
        for (int i = 0; i < 4; i++) SceneParts.flag(mesh, -8f + i * 10f, 50f, 10f, i % 2 == 0 ? spec.shirt : spec.trim);
        float[][] lights = {{0f, 78f}, {12f, 90f}, {30f, 55f}, {60f, 55f}, {-14f, 24f}, {28f, 22f}, {43f, -30f}, {53f, 14f}, {43f, 6f}};
        for (float[] at : lights) SceneParts.streetLamp(this, at[0], at[1]);
        for (int i = 0; i < 6; i++) SceneParts.person(mesh, -8f + i * 6f, .1f, 22f + SceneParts.random(i) * 18f, i % 2 == 0 ? spec.shirt : SceneParts.WHITE, SLATE, i * 1.3f, i % 3);
    }

    private void trees() {
        int many = PhotoLibrary.trees().size > 0 ? 480 : 210; // as fotografadas pesam bem menos que as modeladas
        for (int i = 0; i < many; i++) {
            float angle = SceneParts.random(i + 60) * 360f, r = radius * (.30f + .66f * (float) Math.sqrt(SceneParts.random(i + 900)));
            float x = MathUtils.cosDeg(angle) * r, z = MathUtils.sinDeg(angle) * r;
            // o bosque recua conforme as estruturas chegam
            int level = spec.levels[0] + (spec.progress[0] >= 0f || spec.preview == 0 ? 1 : 0);
            boolean fields = x < -20f && x > -112f && z < 70f && z > (level >= 4 ? -98f : level >= 2 ? -45f : 8f);
            boolean center = Math.abs(x - 14f) < 48f && z < 72f && z > (level >= 5 ? -90f : -34f);
            boolean east = x > 40f && x < 108f && z > -76f && z < 72f, gate = Math.abs(x - 6f) < 12f && z > 0f;
            if (fields || center || east || gate) continue;
            SceneParts.tree(solid, x, z, i);
        }
    }

    // ---------------------------------------------------------------- treinamento

    private void training() {
        facility = 0;
        field(1, -66f, 40f, 0);
        field(2, -66f, -14f, 1);
        field(4, -64f, -67f, 2);
        SceneMesh mesh = part(1);
        mesh.paint(CREAM, SceneMesh.WINDOWS, 1f).box(-9f, 0f, -4f, 26f, 5.4f, 14f);
        mesh.paint(spec.shirt).box(-9f, 5.4f, -4f, 27.4f, .8f, 15.4f);
        if ((mesh = part(3)) != null) { // ginásio envidraçado
            mesh.paint(GLASS, SceneMesh.WINDOWS, 4f).box(17f, 0f, -8f, 25f, 10f, 24f);
            mesh.paint(spec.trim).box(17f, 10f, -8f, 26.4f, 1f, 25.4f);
            mesh.paint(SceneParts.STEEL).box(11f, 11f, -12f, 5f, 1.8f, 4f).box(21f, 11f, -5f, 6f, 1.6f, 4f);
        }
        if ((mesh = part(4)) != null) { // andar de performance sobre o vestiário
            mesh.paint(SceneParts.WHITE, SceneMesh.WINDOWS, 6f).box(-9f, 6.2f, -4f, 22f, 5f, 12f);
            mesh.paint(spec.shirt).box(-9f, 11.2f, -4f, 23.4f, .8f, 13.4f);
        }
        if ((mesh = part(5)) != null) dome(mesh, 6f, -62f, 60f, 38f, 17f);
        float[][] sites = {null, null, {-66f, -14f, 72f, 46f, 3f}, {17f, -8f, 25f, 24f, 11f}, {-9f, -4f, 26f, 14f, 12f}, {6f, -62f, 60f, 38f, 17f}};
        site(sites);
        hotspots.add(new Hotspot(TRAINING, "CENTRO DE TREINAMENTO", 4f, 19f, -6f).area(-24f, 0f, -22f, 31f, 13f, 6f)
            .area(-104f, 0f, -40f, -28f, 2f, 11f).area(-102f, 0f, -92f, -26f, 2f, -42f).area(-26f, 0f, -82f, 37f, 18f, -42f));
        hotspots.add(new Hotspot(FIELD, "CAMPO PRINCIPAL", -66f, 9f, 40f).area(-104f, 0f, 14f, -28f, 3f, 66f));
    }

    private void field(int level, float x, float z, int index) {
        if (part(level) == ghost) { ghost.at(x, 0f, z, 0f).box(0f, .1f, 0f, 72f, .8f, 46f); ghost.home(); return; }
        if (!exists(level)) return;
        solid.at(x, 0f, z, 0f);
        SceneParts.pitch(solid, 70f, 44f, .06f, true);
        Color bib = Color.valueOf(index == 1 ? "E8842B" : "E9D23A");
        for (int i = 0; i < 12; i++) {
            float px = -28f + SceneParts.random(i + index * 40) * 56f, pz = -17f + SceneParts.random(i + index * 40 + 7) * 34f;
            SceneParts.person(solid, px, .1f, pz, i % 2 == 0 ? spec.shirt : bib, i % 2 == 0 ? SceneParts.WHITE : SLATE, i * 1.7f + index, 2.4f + i % 3);
        }
        SceneParts.person(solid, -4f, .1f, 24.5f, SLATE, SLATE, 1f, 0f);
        solid.paint(Color.valueOf("E6632A"));
        for (int i = 0; i < 7; i++) solid.cone(-12f + i * 3f, .15f, -20f, .5f, .05f, 1f, 6);
        if (index == 0) { // arquibancada pequena ao lado do campo principal
            for (int row = 0; row < 4; row++) solid.paint(row % 2 == 0 ? spec.shirt : SceneParts.CONCRETE).box(0f, 0f, 27.2f + row * 1.1f, 36f, .8f + row * .7f, 1.1f);
        }
        solid.home();
        if (spec.levels[0] >= 2) for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2)
            if (index < 2) SceneParts.floodlight(this, x + s * 37f, z + t * 25f, 15f, 3.6f, x, z);
    }

    private void dome(SceneMesh mesh, float x, float z, float length, float width, float height) {
        mesh.paint(SceneParts.WHITE, SceneMesh.ROOF, 1f);
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            float p = 180f * i / steps, q = 180f * (i + 1) / steps;
            float z0 = z + MathUtils.cosDeg(p) * width / 2f, y0 = MathUtils.sinDeg(p) * height, z1 = z + MathUtils.cosDeg(q) * width / 2f, y1 = MathUtils.sinDeg(q) * height;
            mesh.quad(x - length / 2f, y0, z0, x + length / 2f, y0, z0, x + length / 2f, y1, z1, x - length / 2f, y1, z1, 0f, 0f, length, 4f);
            for (int s = -1; s <= 1; s += 2)
                mesh.quad(x + s * length / 2f, 0f, z, x + s * length / 2f, 0f, z, x + s * length / 2f, y0, z0, x + s * length / 2f, y1, z1, 0f, 0f, 1f, 1f);
        }
        mesh.paint(spec.shirt).box(x, 0f, z + width / 2f + .2f, length + .6f, 1.6f, .8f).box(x, 0f, z - width / 2f - .2f, length + .6f, 1.6f, .8f);
        mesh.paint(GLASS, SceneMesh.WINDOWS, 7f).box(x, 0f, z + width / 2f + 2f, 12f, 5f, 5f);
    }

    // ---------------------------------------------------------------- departamento médico

    private void medical() {
        facility = 1;
        SceneMesh mesh = part(1);
        mesh.paint(CLINIC, SceneMesh.WINDOWS, 11f).box(74f, 0f, 30f, 26f, 5f, 16f);
        mesh.paint(RED).box(74f, 5f, 30f, 27f, .6f, 17f);
        ambulance(solid, 64f, 45f);
        if ((mesh = part(2)) != null) {
            mesh.paint(CLINIC, SceneMesh.WINDOWS, 12f).box(93f, 0f, 24f, 12f, 5f, 28f);
            mesh.paint(RED).box(93f, 5f, 24f, 13f, .6f, 29f);
        }
        if ((mesh = part(3)) != null) {
            mesh.paint(CLINIC, SceneMesh.WINDOWS, 13f).box(74f, 5.6f, 30f, 24f, 5f, 14f);
            mesh.paint(SceneParts.WHITE).box(74f, 10.6f, 30f, 25f, .7f, 15f);
        }
        if ((mesh = part(4)) != null) { // hidroterapia
            mesh.paint(SceneParts.PAVING).box(74f, 0f, 9f, 24f, .7f, 14f);
            mesh.paint(POOL, SceneMesh.WATER, 0f).plate(74f, .85f, 9f, 19f, 8.4f);
            mesh.paint(SceneParts.WHITE);
            for (int i = 0; i < 5; i++) mesh.beam(63f + i * 5.5f, .7f, 2.4f, 63f + i * 5.5f, 6.4f, 2.4f, .4f).beam(63f + i * 5.5f, 6.4f, 2.4f, 63f + i * 5.5f, 5f, 15.6f, .35f);
        }
        if ((mesh = part(5)) != null) { // torre com heliponto
            mesh.paint(CLINIC, SceneMesh.WINDOWS, 14f).box(93f, 5.6f, 20f, 11f, 12f, 18f);
            mesh.paint(SLATE).box(93f, 17.6f, 20f, 17f, 1f, 19f);
            mesh.paint(SceneParts.WHITE);
            SceneParts.ring(mesh, 93f, 20f, 6.6f, 0f, 360f, 18.75f, .7f);
            mesh.plate(91f, 18.75f, 20f, .8f, 6f).plate(95f, 18.75f, 20f, .8f, 6f).plate(93f, 18.75f, 20f, 4f, .8f);
        }
        float crossY = exists(3) ? 11.3f : 5.6f;
        solid.home().paint(RED, SceneMesh.LIGHT, 0f).box(70f, crossY + 1.6f, 36.4f, 5.4f, 1.8f, .7f).box(70f, crossY - .2f, 36.4f, 1.8f, 5.4f, .7f);
        float[][] sites = {null, null, {93f, 24f, 12f, 28f, 6f}, {74f, 30f, 24f, 14f, 11.5f}, {74f, 9f, 24f, 14f, 5f}, {93f, 20f, 13f, 20f, 18f}};
        site(sites);
        hotspots.add(new Hotspot(MEDICAL, "DEPARTAMENTO MÉDICO", 80f, exists(5) ? 27f : 19f, 26f).area(58f, 0f, 1f, 102f, 20f, 47f));
    }

    private void ambulance(SceneMesh mesh, float x, float z) {
        mesh.at(x, .1f, z, 0f).paint(SceneParts.WHITE).box(-.8f, .5f, 0f, 4.6f, 2.3f, 2.2f).box(2.3f, .5f, 0f, 1.7f, 1.6f, 2.2f);
        mesh.paint(RED).box(-.8f, 1.4f, 0f, 4.7f, .4f, 2.3f).paint(RED, SceneMesh.LIGHT, 0f).box(.6f, 2.8f, 0f, .7f, .4f, 1.6f);
        mesh.home();
    }

    // ---------------------------------------------------------------- prospecção

    private void scouting() {
        facility = 2;
        float x = 78f, z = -44f;
        SceneMesh mesh = part(1);
        mesh.paint(BRICK, SceneMesh.WINDOWS, 21f).box(x, 0f, z, 24f, 5f, 18f);
        mesh.paint(SLATE).box(x, 5f, z, 25f, .7f, 19f);
        if ((mesh = part(2)) != null) {
            mesh.paint(BRICK, SceneMesh.WINDOWS, 22f).box(x, 5.7f, z, 20f, 5f, 15f);
            mesh.paint(SLATE).box(x, 10.7f, z, 21f, .7f, 16f);
        }
        if ((mesh = part(3)) != null) {
            mesh.paint(SceneParts.WHITE, SceneMesh.WINDOWS, 23f).box(x - 20f, 0f, z + 4f, 14f, 7f, 12f);
            mesh.paint(spec.shirt).box(x - 20f, 7f, z + 4f, 15f, .7f, 13f);
            dish(mesh, x - 20f, 7.7f, z + 3f, 4.2f);
        }
        if ((mesh = part(4)) != null) {
            mesh.paint(GLASS, SceneMesh.WINDOWS, 24f).box(x + 3f, 11.4f, z, 12f, 14f, 12f);
            mesh.paint(SLATE).box(x + 3f, 25.4f, z, 13f, .8f, 13f);
        }
        if ((mesh = part(5)) != null) { // observatório com o globo da rede mundial
            mesh.paint(GLASS, SceneMesh.WINDOWS, 25f).cone(x + 3f, 26.2f, z, 6.2f, 8f, 5f, 16);
            mesh.paint(spec.trim).cone(x + 3f, 31.2f, z, 8.4f, 8.4f, .8f, 16);
            mesh.paint(Color.valueOf("5BB7D6"), SceneMesh.WATER, 0f).sphere(x + 3f, 37.4f, z, 4.6f, 14);
            mesh.paint(io.github.some_example_name.utils.StyleFactory.GOLD);
            SceneParts.ring(mesh, x + 3f, z, 6f, 0f, 360f, 37.4f, .6f);
        }
        float mast = exists(5) ? 41f : exists(4) ? 26.2f : exists(2) ? 11.4f : 5.7f, mx = exists(4) ? x + 3f : x - 6f;
        if (!exists(5)) {
            solid.home().paint(SceneParts.STEEL);
            SceneParts.lattice(solid, mx, mast, z, 1.4f, 9f, 1.8f);
            solid.paint(RED, SceneMesh.LIGHT, 0f).box(mx, mast + 9f, z, .8f, .8f, .8f);
        }
        float[][] sites = {null, null, {x, z, 20f, 15f, 11.4f}, {x - 20f, z + 4f, 14f, 12f, 8f}, {x + 3f, z, 14f, 14f, 26f}, {x + 3f, z, 14f, 14f, 34f}};
        site(sites);
        hotspots.add(new Hotspot(SCOUTING, "CENTRAL DE PROSPECÇÃO", x - 2f, mast + (exists(5) ? 9f : 15f), z).area(x - 28f, 0f, z - 11f, x + 14f, mast + 2f, z + 12f));
    }

    private void dish(SceneMesh mesh, float x, float y, float z, float size) {
        mesh.paint(SceneParts.STEEL).box(x, y, z, .8f, 2.6f, .8f);
        mesh.paint(SceneParts.WHITE).cone(x, y + 2.4f, z, .4f, size, size * .5f, 16);
        mesh.paint(SceneParts.STEEL).beam(x, y + 2.6f, z, x, y + 2.6f + size * .95f, z, .3f);
    }

    /** Alturas aproximadas dos prédios, para a câmera não entrar neles. */
    @Override float heightAt(float x, float z) {
        if (x * x + z * z > radius * radius) return SceneSurroundings.CLEARANCE;
        if (x > 48f && z < -24f && z > -64f) return 48f;
        if (x > 56f && z > 0f && z < 48f) return 30f;
        if (x > -30f && x < 40f && z < 8f && z > -86f) return 26f;
        return 12f;
    }

}
