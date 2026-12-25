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
        /** Estilo dos prédios; nulo deixa a cidade do clube decidir. */
        public Look look;
        public Color shirt = Color.WHITE, trim = Color.DARK_GRAY;

        String signature() {
            StringBuilder text = new StringBuilder().append(preview).append('/').append(seed).append('/').append(season).append('/').append(club).append('/').append(look);
            for (int i = 0; i < 3; i++) text.append('/').append(levels[i]).append(':').append(Math.round(progress[i] * 50f));
            return text.toString();
        }
        @Override public boolean equals(Object other) { return other instanceof Spec && signature().equals(((Spec) other).signature()); }
        @Override public int hashCode() { return signature().hashCode(); }
    }

    private static final Color CLINIC = Color.valueOf("EDEFEA"),
        RED = Color.valueOf("C93A32"), SLATE = Color.valueOf("5E6B72"), POOL = Color.valueOf("3FA6BE"), GLASS = Color.valueOf("9FC0C8");

    /** Escolas de arquitetura dos centros de treinamento, cada uma com telhado, paredes, campo coberto e anexos próprios. */
    public enum Look {
        /** Tijolo inglês, telhados de ardósia e chaminés. */ BRICKYARD,
        /** Casa de campo antiga, com cumeeiras altas, pilastras e gramado de jardim. */ MANOR,
        /** Madeira e pedra de montanha, beirais largos e varandas. */ ALPINE,
        /** Paredes claras, arcadas e telha de barro. */ COLONIAL,
        /** Concreto aparente, brises e lajes planas dos anos 1960. */ MODERNIST,
        /** Beirais curvos e varandas de madeira do Extremo Oriente. */ ORIENTAL,
        /** Paredes de barro, terraços com ameias e velas de sombra. */ OASIS,
        /** Vidro e cobertura ondulada, dos anos 1990 em diante. */ WAVE;

        private static final String[] CITIES = {"Santos", "Rio", "Milano", "Bavaria", "Manchester", "London", "Amsterd", "Madrid", "Barcelona", "Budapest",
            "Lisboa", "Buenos", "Montevideo", "Paris", "Belfast", "Tokyo", "Seoul", "Tehran", "Baghdad", "Tel Aviv", "Mexico", "Cairo", "Shanghai",
            "Sydney", "New York", "Riyadh", "Bangkok", "Bombay", "Marseille", "Jakarta"};
        private static final Look[] SCHOOLS = {COLONIAL, MODERNIST, MANOR, ALPINE, BRICKYARD, MANOR, WAVE, WAVE, COLONIAL, ALPINE,
            COLONIAL, MANOR, COLONIAL, MANOR, BRICKYARD, ORIENTAL, ORIENTAL, OASIS, OASIS, MODERNIST, COLONIAL, OASIS, ORIENTAL,
            WAVE, WAVE, OASIS, ORIENTAL, MODERNIST, MODERNIST, ORIENTAL};

        public static Look of(String club, int season) {
            Look look = BRICKYARD;
            if (club != null && !club.isEmpty()) {
                look = values()[Math.floorMod(club.hashCode() / 89, values().length)];
                for (int i = 0; i < CITIES.length; i++) if (club.contains(CITIES[i])) { look = SCHOOLS[i]; break; }
            }
            return look == WAVE && season < 1990 ? MODERNIST : look;
        }
        boolean pitched() { return this == BRICKYARD || this == MANOR || this == ALPINE || this == COLONIAL || this == ORIENTAL; }
    }

    // parede principal, parede clara, parede da prospecção, telhado, madeira ou coluna
    private static final Color[][] TONES = {tones("B4775A", "DDD3BC", "9C5C46", "59636A", "EDE7DA"), tones("CDBE9E", "D8CCB0", "BFAE8C", "5B5F63", "EFE8D6"),
        tones("E9E2D2", "F0EBDF", "A8784E", "6A4A36", "8A5E3C"), tones("F2E9D6", "F5F0E4", "E7C48F", "B4613F", "EFE6D2"),
        tones("C9C7BF", "E4E3DD", "B5B2A9", "8E8F8B", "D9D8D2"), tones("EFE9DC", "F3EFE6", "D9CDB6", "4A5157", "7A4A34"),
        tones("DDBE92", "E8D2AE", "CFA877", "C9A878", "8D6A48"), tones("DCE6EA", "F1F4F5", "B9CBD3", "E9EDEF", "C3CBD0")};

    private static Color[] tones(String... names) {
        Color[] list = new Color[names.length];
        for (int i = 0; i < names.length; i++) list[i] = Color.valueOf(names[i]);
        return list;
    }

    private final Look look;
    private final Color wall, light, office, tile, timber;
    private final Spec spec;
    private int facility;
    /** Tamanho da maquete sem o bosque, que recua quando o clube cresce. */
    final int structures;

    public CampusScene(Spec spec) {
        this.spec = spec;
        look = spec.look != null ? spec.look : Look.of(spec.club, spec.season);
        Color[] tones = TONES[look.ordinal()];
        wall = tones[0]; light = tones[1]; office = tones[2]; tile = tones[3]; timber = tones[4];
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
        annexes();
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

    // ---------------------------------------------------------------- arquitetura

    /** Cobertura do prédio no estilo do centro; devolve a altura do ponto mais alto. */
    private float roof(SceneMesh mesh, float x, float y, float z, float wide, float deep, Color accent) {
        if (!look.pitched()) {
            if (look == Look.WAVE) { // onda de metal que passa dos beirais
                int steps = 10;
                float over = 1.8f, before = y + 1f, half = deep / 2f + over;
                for (int i = 0; i < steps; i++) {
                    float x0 = x - wide / 2f - over + (wide + 2f * over) * i / steps, x1 = x0 + (wide + 2f * over) / steps, next = y + 1f + .9f * (1f - MathUtils.cosDeg(360f * 1.5f * (i + 1f) / steps));
                    mesh.paint(tile, SceneMesh.ROOF, 1f).quad(x0, before, z + half, x1, next, z + half, x1, next, z - half, x0, before, z - half, 0f, 0f, 1f, 3f);
                    mesh.paint(accent);
                    for (int s = -1; s <= 1; s += 2) mesh.quad(x0, before - .7f, z + s * half, x1, next - .7f, z + s * half, x1, next, z + s * half, x0, before, z + s * half, 0f, 0f, 1f, 1f);
                    before = next;
                }
                mesh.paint(SceneParts.WHITE).box(x, y, z, wide, 1f, deep);
                return y + 2.8f;
            }
            float over = look == Look.MODERNIST ? 3.4f : 1.2f;
            mesh.paint(look == Look.MODERNIST ? light : wall).box(x, y, z, wide + over, .8f, deep + over);
            mesh.paint(accent).box(x, y + .8f, z, wide * .96f, .25f, deep * .94f);
            if (look == Look.OASIS) { // ameias e uma vela de sombra
                mesh.paint(wall);
                for (int s = -1; s <= 1; s += 2) {
                    for (float at = -wide / 2f; at <= wide / 2f; at += 2.6f) mesh.box(x + at, y + .8f, z + s * (deep / 2f + .4f), 1.3f, .9f, .6f);
                    for (float at = -deep / 2f; at <= deep / 2f; at += 2.6f) mesh.box(x + s * (wide / 2f + .4f), y + .8f, z + at, .6f, .9f, 1.3f);
                }
            }
            return y + 1.05f;
        }
        // duas águas com a cumeeira no comprimento
        boolean along = wide >= deep;
        float over = look == Look.ALPINE ? 2.6f : look == Look.ORIENTAL ? 2.2f : look == Look.COLONIAL ? 1.4f : .8f;
        float length = (along ? wide : deep) / 2f + over, half = (along ? deep : wide) / 2f + over;
        float rise = Math.min(4.6f, half * (look == Look.MANOR ? .62f : look == Look.ALPINE ? .42f : look == Look.COLONIAL ? .34f : .48f));
        float hip = look == Look.COLONIAL || look == Look.MANOR ? half * .75f : 0f;
        int steps = look == Look.ORIENTAL ? 4 : 1;
        mesh.at(x, y, z, along ? 0f : 90f);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < steps; i++) {
                float p = i / (float) steps, q = (i + 1f) / steps, bend = look == Look.ORIENTAL ? 1.7f : 1f;
                float y0 = rise * (float) Math.pow(p, bend), y1 = rise * (float) Math.pow(q, bend), l0 = length - hip * p, l1 = length - hip * q;
                mesh.paint(tile, SceneMesh.ROOF, 0f).quad(-l0, y0, s * half * (1f - p), l0, y0, s * half * (1f - p), l1, y1, s * half * (1f - q), -l1, y1, s * half * (1f - q), 0f, 0f, 1f, 1f);
            }
            if (hip > 0f) mesh.quad(s * length, 0f, -half, s * length, 0f, half, s * (length - hip), rise, .01f, s * (length - hip), rise, -.01f, 0f, 0f, 1f, 1f);
            else mesh.paint(look == Look.ALPINE ? timber : wall).quad(s * (length - over), 0f, -half, s * (length - over), 0f, half, s * (length - over), rise, .01f, s * (length - over), rise, -.01f, 0f, 0f, 1f, 1f);
            mesh.paint(accent).box(0f, -.35f, s * half, length * 2f, .4f, .18f);
            if (look == Look.ORIENTAL) mesh.paint(tile).box(s * length, rise - .2f, 0f, .8f, 1.3f, .5f);
        }
        mesh.paint(tile).box(0f, rise - .15f, 0f, (length - hip) * 2f, .35f, .5f);
        if (look == Look.BRICKYARD || look == Look.MANOR) for (int s = -1; s <= 1; s += 2) {
            mesh.paint(office).box(s * (length - hip) * .7f, rise * .5f, half * .22f, 1.3f, rise * .5f + 2f, 1.1f);
            mesh.paint(SLATE).box(s * (length - hip) * .7f, rise + 2f, half * .22f, 1.6f, .3f, 1.4f);
        }
        mesh.paint(tile).box(0f, -.1f, 0f, length * 2f - .1f, .1f, half * 2f - .1f);
        mesh.home();
        return y + rise;
    }

    /** O que cada estilo põe na fachada da frente: arcadas, varandas, brises, pilastras ou velas. */
    private void dress(SceneMesh mesh, float x, float z, float wide, float high, float deep) {
        float front = z + deep / 2f;
        int bays = Math.max(4, Math.round(wide / 3.2f));
        switch (look) {
            case COLONIAL: case ORIENTAL:
                mesh.paint(tile, SceneMesh.ROOF, 0f).quad(x - wide / 2f - .4f, high * .60f, front + 3.4f, x + wide / 2f + .4f, high * .60f, front + 3.4f, x + wide / 2f + .4f, high * .86f, front, x - wide / 2f - .4f, high * .86f, front, 0f, 0f, 1f, 1f);
                for (int i = 0; i <= bays; i++) {
                    float at = x - wide / 2f + wide * i / bays;
                    mesh.paint(timber).box(at, 0f, front + 3.1f, look == Look.COLONIAL ? .55f : .3f, high * .60f, look == Look.COLONIAL ? .55f : .3f);
                    if (look == Look.COLONIAL && i < bays) for (int s = -1; s <= 1; s += 2) // o arco entre as colunas
                        mesh.beam(at + wide / bays * (.5f - s * .5f), high * .44f, front + 3.1f, at + wide / bays * (.5f - s * .16f), high * .59f, front + 3.1f, .36f);
                }
                mesh.paint(SceneParts.PAVING).box(x, 0f, front + 1.8f, wide + .8f, .22f, 3.6f);
                break;
            case ALPINE:
                mesh.paint(SceneParts.CONCRETE).box(x, 0f, z, wide + .3f, 1.3f, deep + .3f);
                mesh.paint(timber).box(x, high * .52f, front + .9f, wide, .25f, 1.8f).box(x, high * .74f, front + 1.7f, wide, .16f, .14f);
                for (int i = 0; i <= bays * 2; i++) mesh.box(x - wide / 2f + wide * i / (bays * 2f), high * .52f, front + 1.7f, .14f, high * .22f, .12f);
                for (int i = 0; i < bays; i++) mesh.paint(i % 2 == 0 ? spec.shirt : spec.trim).box(x - wide / 2f + wide * (i + .5f) / bays, high * .52f + .3f, front + 1.9f, 1.5f, .4f, .4f); // floreiras
                break;
            case MODERNIST:
                mesh.paint(timber);
                for (int i = 0; i <= bays * 2; i++) mesh.box(x - wide / 2f + wide * i / (bays * 2f), 0f, front + 1f, .22f, high, 1.5f);
                break;
            case MANOR: case BRICKYARD:
                mesh.paint(timber);
                for (int i = 0; i <= bays; i++) mesh.box(x - wide / 2f + wide * i / bays, 0f, front + .15f, .5f, high, .4f);
                mesh.box(x, 0f, front + 1.6f, 6f, .3f, 3f).box(x - 2.2f, 0f, front + 2.6f, .5f, high * .7f, .5f).box(x + 2.2f, 0f, front + 2.6f, .5f, high * .7f, .5f).box(x, high * .7f, front + 1.6f, 5.6f, .5f, 3f);
                mesh.quad(x - 2.8f, high * .7f + .5f, front + 3.1f, x + 2.8f, high * .7f + .5f, front + 3.1f, x + .01f, high * .7f + 2f, front + 3.1f, x - .01f, high * .7f + 2f, front + 3.1f, 0f, 0f, 1f, 1f);
                break;
            case OASIS:
                for (int i = 0; i < 3; i++) {
                    float at = x - wide / 3f + wide / 3f * i;
                    mesh.paint(i % 2 == 0 ? light : spec.shirt, SceneMesh.CLOTH, 0f).quad(at - 3.4f, high * .82f, front, at + 3.4f, high * .82f, front, at + 2.6f, high * .55f + i % 2, front + 6f, at - 3.4f, high * .68f, front + 5f, 0f, 0f, 1f, 1f);
                    mesh.paint(timber).beam(at + 2.6f, 0f, front + 6f, at + 2.6f, high * .55f + 1f, front + 6f, .2f).beam(at - 3.4f, 0f, front + 5f, at - 3.4f, high * .68f, front + 5f, .2f);
                }
                break;
            default: // colunas finas sob a cobertura de vidro
                mesh.paint(SceneParts.WHITE).box(x, high - .3f, front + 2.2f, wide + 3f, .3f, 4.4f);
                for (int i = 0; i <= bays / 2; i++) mesh.beam(x - wide / 2f + wide * i / (bays / 2), 0f, front + 3.8f, x - wide / 2f + wide * i / (bays / 2) + 1f, high, front + 3.8f, .22f);
        }
        mesh.home();
    }

    /** Campo coberto: abóbada, bolha inflada, galpão de madeira, ondas, tensoestrutura ou caixa de treliças. */
    private void indoor(SceneMesh mesh, float x, float z, float length, float width, float height) {
        switch (look) {
            case MODERNIST: dome(mesh, x, z, length, width, height); return;
            case BRICKYARD: { // bolha de ar com cintas
                int around = 28, up = 7;
                for (int i = 0; i < around; i++) for (int k = 0; k < up; k++) {
                    float[] p = bubble(i, k, around, up, length, width, height * .82f), q = bubble(i + 1, k, around, up, length, width, height * .82f),
                        u = bubble(i + 1, k + 1, around, up, length, width, height * .82f), v = bubble(i, k + 1, around, up, length, width, height * .82f);
                    mesh.paint(k == 0 ? spec.shirt : i % 4 == 0 ? Color.valueOf("DADFE0") : SceneParts.WHITE, SceneMesh.ROOF, 1f);
                    mesh.quad(x + p[0], p[1], z + p[2], x + q[0], q[1], z + q[2], x + u[0], u[1], z + u[2], x + v[0], v[1], z + v[2], 0f, 0f, 1f, 1f);
                }
                mesh.paint(GLASS, SceneMesh.WINDOWS, 7f).box(x, 0f, z + width / 2f + 1f, 8f, 4f, 5f);
                return;
            }
            case OASIS: { // lonas em pontas sobre mastros
                int bays = 4;
                for (int i = 0; i < bays; i++) for (int s = -1; s <= 1; s += 2) {
                    float x0 = x - length / 2f + length * i / bays, x1 = x0 + length / bays, mx = (x0 + x1) / 2f, peak = height + 2f, edge = 6f;
                    mesh.paint(i % 2 == 0 ? Color.valueOf("F1EBDD") : Color.valueOf("E3D6BC"), SceneMesh.ROOF, 1f);
                    mesh.quad(x0, edge, z + s * width / 2f, x1, edge, z + s * width / 2f, mx + .3f, peak, z, mx - .3f, peak, z, 0f, 0f, 1f, 1f);
                    mesh.quad(mx + s * length / bays / 2f, edge + 2f, z - width / 2f, mx + s * length / bays / 2f, edge + 2f, z + width / 2f, mx, peak, z + .3f, mx, peak, z - .3f, 0f, 0f, 1f, 1f);
                    mesh.paint(timber).beam(x0, 0f, z + s * width / 2f, x0, edge, z + s * width / 2f, .5f).beam(x1, 0f, z + s * width / 2f, x1, edge, z + s * width / 2f, .5f);
                    mesh.paint(spec.shirt).beam(mx, peak - 1f, z, mx, peak + 4f, z, .35f);
                }
                mesh.paint(Color.valueOf("4E8E3F"), SceneMesh.GROUND, 0f).plate(x, .1f, z, length, width);
                return;
            }
            case WAVE: { // três ondas de vidro e metal
                int steps = 24;
                float before = 6f;
                for (int i = 0; i < steps; i++) {
                    float x0 = x - length / 2f + length * i / steps, x1 = x0 + length / steps, next = height * .62f + height * .30f * MathUtils.sinDeg(360f * 1.5f * (i + 1f) / steps - 60f);
                    if (i == 0) before = height * .62f + height * .30f * MathUtils.sinDeg(-60f);
                    mesh.paint(SceneParts.WHITE, SceneMesh.ROOF, 1f).quad(x0, before, z + width / 2f + 2f, x1, next, z + width / 2f + 2f, x1, next, z - width / 2f - 2f, x0, before, z - width / 2f - 2f, 0f, 0f, 1f, 6f);
                    mesh.paint(GLASS, SceneMesh.WINDOWS, 7f);
                    for (int s = -1; s <= 1; s += 2) mesh.quad(x0, 0f, z + s * width / 2f, x1, 0f, z + s * width / 2f, x1, next, z + s * width / 2f, x0, before, z + s * width / 2f, x0, 0f, x1, next);
                    mesh.paint(spec.shirt).quad(x0, before - 1f, z + width / 2f + 2.05f, x1, next - 1f, z + width / 2f + 2.05f, x1, next, z + width / 2f + 2.05f, x0, before, z + width / 2f + 2.05f, 0f, 0f, 1f, 1f);
                    before = next;
                }
                for (int s = -1; s <= 1; s += 2) mesh.paint(GLASS, SceneMesh.WINDOWS, 7f).box(x + s * (length / 2f - .3f), 0f, z, .6f, height * .36f, width);
                return;
            }
            default: { // galpão de duas águas, com esteios de madeira ou de ferro
                float eaves = height * .45f, ridge = height * (look == Look.ALPINE ? .95f : .86f), over = 2.4f;
                mesh.paint(look == Look.ALPINE || look == Look.ORIENTAL ? timber : wall, SceneMesh.WINDOWS, 7f).box(x, 0f, z, length, eaves, width);
                for (int s = -1; s <= 1; s += 2) {
                    mesh.paint(tile, SceneMesh.ROOF, 0f).quad(x - length / 2f - over, eaves - .8f, z + s * (width / 2f + over), x + length / 2f + over, eaves - .8f, z + s * (width / 2f + over), x + length / 2f + over, ridge, z, x - length / 2f - over, ridge, z, 0f, 0f, 1f, 1f);
                    mesh.paint(GLASS, SceneMesh.WINDOWS, 7f).quad(x + s * length / 2f, eaves, z - width / 2f, x + s * length / 2f, eaves, z + width / 2f, x + s * length / 2f, ridge, z + .01f, x + s * length / 2f, ridge, z - .01f, 0f, 0f, 1f, 1f);
                    for (int i = 0; i <= 8; i++) mesh.paint(timber).box(x - length / 2f + length * i / 8f, 0f, z + s * (width / 2f + .3f), .8f, eaves - .3f, .8f);
                }
                mesh.paint(spec.shirt).box(x, ridge - .2f, z, length + over * 2f, .5f, 1f); // lanternim
                mesh.paint(light, SceneMesh.WINDOWS, 7f).box(x, 0f, z + width / 2f + 2f, 12f, 5f, 5f);
            }
        }
    }

    private static float[] bubble(int i, int k, int around, int up, float length, float width, float height) {
        float turn = 360f * i / around, lift = 90f * k / up, c = MathUtils.cosDeg(turn), s = MathUtils.sinDeg(turn), flat = (float) Math.pow(MathUtils.cosDeg(lift), .55f);
        // quase um retângulo no chão, redondo em cima
        float grow = 1f / (float) Math.pow(Math.pow(Math.abs(c), 5d) + Math.pow(Math.abs(s), 5d), .2d);
        return new float[]{c * grow * flat * length / 2f, MathUtils.sinDeg(lift) * height, s * grow * flat * width / 2f};
    }

    // ---------------------------------------------------------------- anexos

    /** Terrenos livres do centro: x, z, largura e fundo. */
    private static final float[][] LOTS = {{-46f, 91f, 48f, 28f}, {50f, 88f, 46f, 26f}, {74f, -82f, 36f, 18f}};
    private static final int LAKE = 0, SAND = 1, HILL = 2, ARENA = 3, HOSTEL = 4, SOLAR = 5, POOL_DECK = 6, CAGE = 7;
    /** O que cada estilo põe em cada terreno. */
    private static final int[][] ANNEXES = {{ARENA, HOSTEL, HILL}, {LAKE, HOSTEL, CAGE}, {LAKE, HOSTEL, HILL}, {SAND, POOL_DECK, HOSTEL}, {ARENA, SAND, SOLAR}, {LAKE, CAGE, HOSTEL}, {POOL_DECK, HOSTEL, SAND}, {ARENA, SOLAR, CAGE}};

    /** Anexos que chegam com o crescimento do centro: um a cada dois níveis somados. */
    private void annexes() {
        int total = spec.levels[0] + spec.levels[1] + spec.levels[2];
        for (int i = 0; i < 3; i++) {
            if (total < 5 + i * 3) return;
            float[] lot = LOTS[i];
            int kind = ANNEXES[look.ordinal()][i];
            if (kind == SOLAR && spec.season < 2004) kind = CAGE;
            annex(kind, lot[0], lot[1], lot[2], lot[3]);
            solid.home();
        }
    }

    private void annex(int kind, float x, float z, float wide, float deep) {
        SceneMesh mesh = solid.home();
        switch (kind) {
            case LAKE: { // lago com caminho em volta e deque
                int steps = 26;
                for (int ring = 0; ring < 2; ring++) {
                    mesh.paint(ring == 0 ? SceneParts.PAVING : POOL.cpy().lerp(SLATE, .45f), ring == 0 ? SceneMesh.GROUND : SceneMesh.WATER, 0f);
                    for (int i = 0; i < steps; i++) {
                        float p = 360f * i / steps, q = 360f * (i + 1) / steps, big = ring == 0 ? 1f : .86f;
                        float a = big * (1f + .10f * MathUtils.sinDeg(p * 3f)), b = big * (1f + .10f * MathUtils.sinDeg(q * 3f)), y = ring == 0 ? .08f : .14f;
                        mesh.quad(x, y, z, x, y, z, x + MathUtils.cosDeg(q) * b * wide * .44f, y, z + MathUtils.sinDeg(q) * b * deep * .44f, x + MathUtils.cosDeg(p) * a * wide * .44f, y, z + MathUtils.sinDeg(p) * a * deep * .44f, 0f, 0f, 1f, 1f);
                    }
                }
                mesh.paint(timber).box(x + 6f, .3f, z + deep * .28f, 3f, .3f, deep * .34f);
                for (int i = 0; i < 4; i++) SceneParts.person(mesh, x - wide * .3f + i * 9f, .1f, z - deep * .47f, i % 2 == 0 ? spec.shirt : spec.trim, SLATE, i * 1.7f, 2.4f);
                break;
            }
            case SAND:
                mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(x, .06f, z, wide, deep);
                for (int s = -1; s <= 1; s += 2) {
                    float at = x + s * wide * .24f, w = wide * .42f, d = Math.min(deep * .8f, 16f);
                    mesh.home().paint(Color.valueOf("E3CC97"), SceneMesh.GROUND, 0f).plate(at, .12f, z, w, d);
                    mesh.paint(spec.shirt).box(at, 0f, z - d / 2f, w, .4f, .3f).box(at, 0f, z + d / 2f, w, .4f, .3f);
                    mesh.paint(SceneParts.WHITE);
                    for (int t = -1; t <= 1; t += 2) { float gx = at + t * (w / 2f - 1f); mesh.beam(gx, 0f, z - 2.2f, gx, 2.2f, z - 2.2f, .16f).beam(gx, 0f, z + 2.2f, gx, 2.2f, z + 2.2f, .16f).beam(gx, 2.2f, z - 2.2f, gx, 2.2f, z + 2.2f, .16f); }
                    for (int i = 0; i < 6; i++) SceneParts.person(mesh, at - w * .3f + i * w * .12f, .1f, z + (SceneParts.random(i + s) - .5f) * d * .7f, i % 2 == 0 ? spec.shirt : spec.trim, SceneParts.WHITE, i * 1.3f, 1.6f);
                }
                break;
            case HILL: // rampas de corrida
                for (int i = 0; i < 3; i++) {
                    float at = x - wide * .30f + i * wide * .30f, high = 2.4f + i * 1.5f, w = wide * .24f, d = deep * .9f;
                    mesh.home().paint(i == 1 ? Color.valueOf("E0C68E") : SceneParts.LAWN, SceneMesh.GROUND, 0f);
                    mesh.quad(at - w / 2f, .05f, z + d / 2f, at + w / 2f, .05f, z + d / 2f, at + w / 2f, high, z - d * .15f, at - w / 2f, high, z - d * .15f, 0f, 0f, 1f, 1f);
                    mesh.quad(at - w / 2f, high, z - d * .15f, at + w / 2f, high, z - d * .15f, at + w / 2f, .05f, z - d / 2f, at - w / 2f, .05f, z - d / 2f, 0f, 0f, 1f, 1f);
                    mesh.paint(SceneParts.EARTH);
                    for (int s = -1; s <= 1; s += 2) mesh.quad(at + s * w / 2f, .05f, z + d / 2f, at + s * w / 2f, .05f, z - d / 2f, at + s * w / 2f, high, z - d * .15f, at + s * w / 2f, high, z - d * .15f, 0f, 0f, 1f, 1f);
                    SceneParts.person(mesh, at, high * .5f, z + d * .17f, spec.shirt, SLATE, i * 2f, 0f);
                }
                break;
            case ARENA: { // campo da base com arquibancadas cobertas
                mesh.at(x, 0f, z + 2f, 0f); SceneParts.pitch(mesh, wide * .80f, deep * .62f, .05f, true); mesh.home();
                for (int row = 0; row < 6; row++) mesh.paint(row % 2 == 0 ? spec.shirt : spec.trim).box(x, 0f, z - deep * .32f - row * .85f, wide * .74f, .8f + row * .62f, .85f);
                mesh.paint(tile, SceneMesh.ROOF, 0f).quad(x - wide * .39f, 8.4f, z - deep * .31f, x + wide * .39f, 8.4f, z - deep * .31f, x + wide * .39f, 7f, z - deep * .54f, x - wide * .39f, 7f, z - deep * .54f, 0f, 0f, 1f, 1f);
                for (int i = 0; i <= 5; i++) mesh.paint(SceneParts.STEEL).box(x - wide * .37f + wide * .74f * i / 5f, 0f, z - deep * .53f, .4f, 7f, .4f);
                for (int i = 0; i < 12; i++) SceneParts.person(mesh, x + (SceneParts.random(i + 70) - .5f) * wide * .66f, .1f, z + 2f + (SceneParts.random(i + 90) - .5f) * deep * .5f, i % 2 == 0 ? spec.shirt : Color.valueOf("E9D23A"), SceneParts.WHITE, i * 1.7f, 2.4f);
                break;
            }
            case HOSTEL: { // alojamento da base
                float d = Math.min(deep * .5f, 11f), w = wide * .8f;
                mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(x, .06f, z + 1f, wide, deep);
                mesh.paint(wall, SceneMesh.WINDOWS, 31f).box(x, 0f, z - deep * .16f, w, 8f, d);
                dress(mesh, x, z - deep * .16f, w, 8f, d);
                roof(mesh, x, 8f, z - deep * .16f, w, d, spec.shirt);
                for (int i = 0; i < 6; i++) SceneParts.person(mesh, x - w * .4f + i * w * .16f, .1f, z + deep * .36f, i % 2 == 0 ? spec.shirt : spec.trim, SLATE, i * 1.4f, 0f);
                break;
            }
            case SOLAR: // vagas cobertas por painéis
                mesh.paint(SceneParts.ASPHALT, SceneMesh.GROUND, 0f).plate(x, .06f, z, wide, deep);
                for (int row = -1; row <= 1; row += 2) {
                    float at = z + row * deep * .25f;
                    mesh.home().paint(Color.valueOf("24405E"), SceneMesh.WINDOWS, 5f).quad(x - wide * .46f, 3.2f, at + 3.4f, x + wide * .46f, 3.2f, at + 3.4f, x + wide * .46f, 4.6f, at - 3.4f, x - wide * .46f, 4.6f, at - 3.4f, 0f, 0f, wide, 6f);
                    for (int i = 0; i <= 5; i++) mesh.paint(SceneParts.WHITE).box(x - wide * .44f + wide * .88f * i / 5f, 0f, at, .3f, 3.8f, .3f);
                    for (int i = 0; i < (int) (wide / 3.6f); i++) if (SceneParts.random(i + row * 9 + 40) < .7f) SceneParts.car(mesh, x - wide * .42f + i * 3.4f, at, 90f, i * 7 + row + 3);
                }
                break;
            case POOL_DECK:
                mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(x, .06f, z, wide, deep);
                mesh.paint(SceneParts.WHITE).box(x, 0f, z, wide * .64f, .4f, deep * .56f);
                mesh.paint(POOL, SceneMesh.WATER, 0f).plate(x, .46f, z, wide * .60f, deep * .48f);
                for (int i = 1; i < 5; i++) mesh.paint(i % 2 == 0 ? spec.shirt : SceneParts.WHITE).box(x, .47f, z - deep * .24f + deep * .096f * i, wide * .58f, .06f, .16f);
                for (int i = 0; i < 7; i++) {
                    float at = x - wide * .40f + i * wide * .133f;
                    mesh.paint(SceneParts.WHITE).box(at, 0f, z + deep * .39f, .16f, 2.6f, .16f).box(at + 1.6f, .3f, z + deep * .39f, .9f, .25f, 2.2f);
                    mesh.paint(i % 2 == 0 ? spec.shirt : spec.trim).cone(at, 2.3f, z + deep * .39f, 1.9f, .05f, .9f, 8);
                }
                break;
            default: { // gaiolas de futsal
                mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(x, .05f, z, wide, deep);
                for (int s = -1; s <= 1; s += 2) {
                    float at = x + s * wide * .245f, w = wide * .44f, d = deep * .82f;
                    mesh.home().paint(s < 0 ? Color.valueOf("3C6FA0") : Color.valueOf("3F8A54"), SceneMesh.GROUND, 0f).plate(at, .10f, z, w, d);
                    mesh.paint(SceneParts.WHITE).plate(at, .14f, z, .14f, d * .94f); SceneParts.ring(mesh, at, z, 2.2f, 0f, 360f, .14f, .14f);
                    mesh.paint(SceneParts.STEEL, SceneMesh.NET, 1f);
                    for (int t = -1; t <= 1; t += 2) {
                        mesh.quad(at - w / 2f, .1f, z + t * d / 2f, at + w / 2f, .1f, z + t * d / 2f, at + w / 2f, 4.4f, z + t * d / 2f, at - w / 2f, 4.4f, z + t * d / 2f, 0f, 0f, w, 4.4f);
                        mesh.quad(at + t * w / 2f, .1f, z - d / 2f, at + t * w / 2f, .1f, z + d / 2f, at + t * w / 2f, 4.4f, z + d / 2f, at + t * w / 2f, 4.4f, z - d / 2f, 0f, 0f, d, 4.4f);
                    }
                    mesh.paint(spec.shirt);
                    for (int i = 0; i <= 4; i++) for (int t = -1; t <= 1; t += 2) mesh.box(at - w / 2f + w * i / 4f, 0f, z + t * d / 2f, .18f, 4.5f, .18f);
                    for (int i = 0; i < 6; i++) SceneParts.person(mesh, at + (SceneParts.random(i + s + 20) - .5f) * w * .8f, .1f, z + (SceneParts.random(i + s + 50) - .5f) * d * .8f, i % 2 == 0 ? spec.shirt : spec.trim, SceneParts.WHITE, i * 1.9f, 1.2f);
                }
            }
        }
        mesh.home();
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
            boolean annex = false;
            for (float[] lot : LOTS) annex |= Math.abs(x - lot[0]) < lot[2] / 2f + 3f && Math.abs(z - lot[1]) < lot[3] / 2f + 3f;
            if (fields || center || east || gate || annex) continue;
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
        mesh.paint(wall, SceneMesh.WINDOWS, 1f).box(-9f, 0f, -4f, 26f, 5.4f, 14f);
        dress(mesh, -9f, -4f, 26f, 5.4f, 14f);
        roof(mesh, -9f, 5.4f, -4f, 26f, 14f, spec.shirt);
        if ((mesh = part(3)) != null) { // ginásio envidraçado
            mesh.paint(look.pitched() || look == Look.OASIS ? light : GLASS, SceneMesh.WINDOWS, 4f).box(17f, 0f, -8f, 25f, 10f, 24f);
            roof(mesh, 17f, 10f, -8f, 25f, 24f, spec.trim);
            if (!look.pitched() && look != Look.WAVE) mesh.paint(SceneParts.STEEL).box(11f, 11f, -12f, 5f, 1.8f, 4f).box(21f, 11f, -5f, 6f, 1.6f, 4f);
        }
        if ((mesh = part(4)) != null) { // andar de performance sobre o vestiário
            mesh.paint(SceneParts.WHITE, SceneMesh.WINDOWS, 6f).box(-9f, 6.2f, -4f, 22f, 5f, 12f);
            roof(mesh, -9f, 11.2f, -4f, 22f, 12f, spec.shirt);
        }
        if ((mesh = part(5)) != null) indoor(mesh, 6f, -62f, 60f, 38f, 17f);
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
        Color clinic = CLINIC.cpy().lerp(light, .75f);
        SceneMesh mesh = part(1);
        mesh.paint(clinic, SceneMesh.WINDOWS, 11f).box(74f, 0f, 30f, 26f, 5f, 16f);
        dress(mesh, 74f, 30f, 26f, 5f, 16f);
        roof(mesh, 74f, 5f, 30f, 26f, 16f, RED);
        ambulance(solid, 64f, 45f);
        if ((mesh = part(2)) != null) {
            mesh.paint(clinic, SceneMesh.WINDOWS, 12f).box(93f, 0f, 24f, 12f, 5f, 28f);
            roof(mesh, 93f, 5f, 24f, 12f, 28f, RED);
        }
        if ((mesh = part(3)) != null) {
            mesh.paint(clinic, SceneMesh.WINDOWS, 13f).box(74f, 5.6f, 30f, 24f, 5f, 14f);
            roof(mesh, 74f, 10.6f, 30f, 24f, 14f, SceneParts.WHITE);
        }
        if ((mesh = part(4)) != null) { // hidroterapia
            mesh.paint(SceneParts.PAVING).box(74f, 0f, 9f, 24f, .7f, 14f);
            mesh.paint(POOL, SceneMesh.WATER, 0f).plate(74f, .85f, 9f, 19f, 8.4f);
            mesh.paint(SceneParts.WHITE);
            for (int i = 0; i < 5; i++) mesh.beam(63f + i * 5.5f, .7f, 2.4f, 63f + i * 5.5f, 6.4f, 2.4f, .4f).beam(63f + i * 5.5f, 6.4f, 2.4f, 63f + i * 5.5f, 5f, 15.6f, .35f);
        }
        if ((mesh = part(5)) != null) { // torre com heliponto
            mesh.paint(clinic, SceneMesh.WINDOWS, 14f).box(93f, 5.6f, 20f, 11f, 12f, 18f);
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
        mesh.paint(office, SceneMesh.WINDOWS, 21f).box(x, 0f, z, 24f, 5f, 18f);
        dress(mesh, x, z, 24f, 5f, 18f);
        roof(mesh, x, 5f, z, 24f, 18f, SLATE);
        if ((mesh = part(2)) != null) {
            mesh.paint(office, SceneMesh.WINDOWS, 22f).box(x, 5.7f, z, 20f, 5f, 15f);
            roof(mesh, x, 10.7f, z, 20f, 15f, SLATE);
        }
        if ((mesh = part(3)) != null) {
            mesh.paint(light, SceneMesh.WINDOWS, 23f).box(x - 20f, 0f, z + 4f, 14f, 7f, 12f);
            float ridge = roof(mesh, x - 20f, 7f, z + 4f, 14f, 12f, spec.shirt);
            dish(mesh, x - 20f, ridge - .4f, z + 4f, 4.2f);
        }
        if ((mesh = part(4)) != null) {
            boolean glazed = look == Look.MODERNIST || look == Look.WAVE;
            mesh.paint(glazed ? GLASS : look == Look.OASIS || look == Look.COLONIAL ? wall : office, SceneMesh.WINDOWS, 24f).box(x + 3f, 11.4f, z, 12f, 14f, 12f);
            mesh.paint(glazed ? SLATE : timber).box(x + 3f, 25.4f, z, 13f, .8f, 13f);
            if (!glazed) for (int c = 0; c < 4; c++) mesh.box(x + 3f + (c % 2 * 2 - 1) * 6f, 11.4f, z + (c / 2 * 2 - 1) * 6f, 1.1f, 14f, 1.1f);
        }
        if ((mesh = part(5)) != null && look != Look.MODERNIST && look != Look.WAVE) crownTower(mesh, x + 3f, 26.2f, z);
        else if (mesh != null) { // observatório com o globo da rede mundial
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

    /** Alto da torre nos estilos tradicionais: relógio e agulha, pagode ou captador de vento, com o globo da rede no topo. */
    private void crownTower(SceneMesh mesh, float x, float y, float z) {
        float top;
        if (look == Look.ORIENTAL) {
            for (int i = 0; i < 3; i++) {
                float size = 10f - i * 2.2f;
                mesh.paint(i % 2 == 0 ? light : timber, SceneMesh.WINDOWS, 25f).box(x, y + i * 4f, z, size, 2.6f, size);
                mesh.at(x, y + i * 4f + 2.6f, z, 45f).paint(tile, SceneMesh.ROOF, 0f).cone(0f, 0f, 0f, size * .98f, size * .62f, .8f, 4).cone(0f, .8f, 0f, size * .62f, size * .46f, .8f, 4);
                mesh.home();
            }
            top = y + 12.2f;
            mesh.at(x, top - .1f, z, 45f).paint(tile, SceneMesh.ROOF, 0f).cone(0f, 0f, 0f, 3.2f, .2f, 2.4f, 4).home();
            top += 2.2f;
        } else if (look == Look.OASIS) {
            mesh.paint(wall).box(x, y, z, 9f, 8.6f, 9f).box(x, y + 8.6f, z, 10.4f, 1f, 10.4f);
            for (int i = -2; i <= 2; i++) mesh.paint(Color.valueOf("4A382A")).box(x + i * 1.6f, y + 2.6f, z, .7f, 4.8f, 9.1f).box(x, y + 2.6f, z + i * 1.6f, 9.1f, 4.8f, .7f);
            mesh.paint(spec.shirt).sphere(x, y + 9.6f, z, 3.4f, 14);
            top = y + 13f;
        } else {
            mesh.paint(light).box(x, y, z, 9f, 6.4f, 9f).paint(timber).box(x, y + 6.4f, z, 10.4f, .7f, 10.4f);
            for (int side = 0; side < 4; side++) { // um relógio em cada face
                mesh.at(x, y + 3.2f, z, side * 90f).paint(SceneParts.WHITE).box(0f, -2f, 4.55f, 4f, 4f, .2f).paint(SLATE).box(0f, -.1f, 4.7f, .3f, 1.8f, .1f).box(.6f, -.15f, 4.7f, 1.3f, .3f, .1f);
                mesh.home();
            }
            float spire = look == Look.COLONIAL ? 3.6f : 8f;
            mesh.at(x, y + 7.1f, z, 45f).paint(tile, SceneMesh.ROOF, 0f).cone(0f, 0f, 0f, 7.4f, .2f, spire, 4).home();
            top = y + 7f + spire;
        }
        mesh.paint(io.github.some_example_name.utils.StyleFactory.GOLD).box(x, top - .4f, z, .25f, 2.6f, .25f).sphere(x, top + 2.6f, z, .9f, 10);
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
