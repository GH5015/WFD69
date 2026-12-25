package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/**
 * O que existe em volta das maquetes: ruas, casas, prédios, parques, rio ou mar e o relevo do horizonte.
 * Tudo sai do nome do clube e da temporada: cada cidade é sempre a mesma e ganha andares com as décadas.
 */
final class SceneSurroundings {
    enum Style { TROPICAL, MEDITERRANEAN, BRICK, CONTINENTAL, DESERT, ASIAN, METROPOLIS }
    private enum Water { NONE, RIVER, SEA }

    /** Quarteirão, com o eixo das ruas nas bordas; o sombreador do chão usa as mesmas medidas. */
    static final float BLOCK_X = 78f, BLOCK_Z = 60f;
    private static final float KERB = 8.5f, AVENUE = 17f, EDGE = 1120f, HORIZON = 2300f;
    /** Até aqui os prédios são baixos, para a câmera poder girar em volta da maquete. */
    private static final float ORBIT = 640f, LOW = 34f;
    static final float CLEARANCE = LOW + 13f, FAR = 3200f;

    /** Uma cidade: arquitetura, água, relevo e altura do centro. */
    static final class Place {
        final Style style;
        private final Water water;
        /** 0 planície, 1 colinas, 2 montanhas; neve só nas mais altas. */
        final int relief;
        private final boolean snow;
        /** Quanto do centro é feito de torres quando a cidade chega à maturidade. */
        private final float towers;
        private final Color land;

        private Place(Style style, Water water, int relief, boolean snow, float towers, String land) {
            this.style = style; this.water = water; this.relief = relief; this.snow = snow; this.towers = towers;
            this.land = Color.valueOf(land);
        }

        static Place of(String club, int seed) {
            String name = club == null ? "" : club;
            for (int i = 0; i < NAMES.length; i++) if (name.startsWith(NAMES[i])) return PLACES[i];
            return PLACES[Math.floorMod(seed, PLACES.length)];
        }
    }

    private static final String[] NAMES = {"Santos", "Rio", "Milano", "Bavaria", "Manchester", "London", "Amsterd", "Madrid", "Barcelona", "Budapest",
        "Lisboa", "Buenos", "Montevideo", "Paris", "Belfast", "Tokyo", "Seoul", "Tehran", "Baghdad", "Tel Aviv", "Mexico", "Cairo", "Shanghai",
        "Sydney", "New York", "Riyadh", "Bangkok", "Bombay", "Marseille", "Jakarta"};
    private static final Place[] PLACES = {
        new Place(Style.TROPICAL, Water.SEA, 1, false, .55f, "5F8A3F"), new Place(Style.TROPICAL, Water.SEA, 2, false, .60f, "56863C"),
        new Place(Style.MEDITERRANEAN, Water.NONE, 2, true, .45f, "71854A"), new Place(Style.CONTINENTAL, Water.RIVER, 2, true, .20f, "5C8843"),
        new Place(Style.BRICK, Water.RIVER, 1, false, .35f, "5B8344"), new Place(Style.BRICK, Water.RIVER, 0, false, .75f, "5E8447"),
        new Place(Style.BRICK, Water.RIVER, 0, false, .25f, "5C8A45"), new Place(Style.MEDITERRANEAN, Water.NONE, 1, false, .45f, "8F8A55"),
        new Place(Style.MEDITERRANEAN, Water.SEA, 1, false, .35f, "7C8850"), new Place(Style.CONTINENTAL, Water.RIVER, 1, false, .15f, "63873F"),
        new Place(Style.MEDITERRANEAN, Water.SEA, 1, false, .20f, "80894F"), new Place(Style.METROPOLIS, Water.SEA, 0, false, .55f, "66883F"),
        new Place(Style.TROPICAL, Water.SEA, 0, false, .30f, "6B8A45"), new Place(Style.CONTINENTAL, Water.RIVER, 0, false, .30f, "668548"),
        new Place(Style.BRICK, Water.SEA, 1, false, .15f, "548A40"), new Place(Style.ASIAN, Water.SEA, 2, true, .85f, "5E8245"),
        new Place(Style.ASIAN, Water.RIVER, 2, false, .80f, "628344"), new Place(Style.DESERT, Water.NONE, 2, true, .45f, "A3905F"),
        new Place(Style.DESERT, Water.RIVER, 0, false, .15f, "A89562"), new Place(Style.MEDITERRANEAN, Water.SEA, 0, false, .60f, "94905A"),
        new Place(Style.TROPICAL, Water.NONE, 2, true, .50f, "7A8A4A"), new Place(Style.DESERT, Water.RIVER, 0, false, .35f, "AE9A66"),
        new Place(Style.ASIAN, Water.RIVER, 0, false, 1f, "648145"), new Place(Style.METROPOLIS, Water.SEA, 0, false, .75f, "6C8A48"),
        new Place(Style.METROPOLIS, Water.RIVER, 0, false, 1f, "64824A"), new Place(Style.DESERT, Water.NONE, 1, false, .65f, "B29C69"),
        new Place(Style.TROPICAL, Water.RIVER, 0, false, .70f, "5E8A40"), new Place(Style.TROPICAL, Water.SEA, 0, false, .55f, "728A48"),
        new Place(Style.MEDITERRANEAN, Water.SEA, 1, false, .20f, "8C8C58"), new Place(Style.TROPICAL, Water.SEA, 2, false, .60f, "548539")};

    private static final Color[][] WALLS = {
        colors("E9DDC4", "D9C49A", "C9D3CE", "E4B98C", "D8D6CB", "B9C7B4", "E8E4DA", "CFA58A"),
        colors("E5D2AE", "D9B98C", "E8DEC8", "CC9C72", "DDC7A2", "E9E2D2", "C98F68"),
        colors("8E4B38", "9C5A42", "7D4436", "A8674B", "B79C7E", "8A5142", "C9BCA4"),
        colors("E2D8BE", "D7CBAE", "E7E0CE", "C9B98F", "D9C7A8", "BFB49C"),
        colors("D9C39A", "CDB385", "E2D2B0", "C4A878", "DCCBA6", "E9DFC8"),
        colors("CFCBC2", "BDBDB8", "D9D6CC", "A9ADAF", "C8BBA6", "DDD9D0", "B5A698"),
        colors("B9AFA0", "9C8F80", "8C5A44", "C7C2B6", "A79F94", "7F868B", "D2C8B4")};
    private static final Color[][] ROOFS = {
        colors("A85A3C", "8E8A82", "B06A48"), colors("B5623E", "A6583A", "BF7049"), colors("4F5357", "5C4A42", "6A4A3E"),
        colors("5B626B", "8E4A38", "4F565E"), colors("C2AA7E", "B59C70"), colors("56636B", "7A7F80", "46525C"), colors("6E6C68", "57544F")};
    private static final Color GLASS = Color.valueOf("7FA0AE"), SMOKED = Color.valueOf("6E7B84"), SAND = Color.valueOf("DCC797"),
        SEA = Color.valueOf("2F6E86"), RIVER = Color.valueOf("4A6F70"), STONE = Color.valueOf("A79F8E"), KERBSTONE = Color.valueOf("AFA898");

    private static Color[] colors(String... names) {
        Color[] list = new Color[names.length];
        for (int i = 0; i < names.length; i++) list[i] = Color.valueOf(names[i]);
        return list;
    }

    private final Scene scene;
    private final SceneMesh mesh;
    private final Place place;
    private final int seed, season;
    /** Raio do terreno do clube, que fica livre. */
    private final float inner;
    /** Fora da cidade: campos, sítios e bosques em vez de quarteirões. */
    private final boolean rural;
    /** Visto de dentro do estádio só aparece o que passa por cima das arquibancadas. */
    private final boolean skyline;
    /** Inclinação mínima, vista do gramado, para passar por cima da arquibancada mais baixa. */
    private float over;
    /** Giro da malha de ruas, e a direção e a distância da margem. */
    private final float turn, turnCos, turnSin, waterCos, waterSin, shore, span;
    private final float[][] hills;

    private SceneSurroundings(Scene scene, String club, int seed, int season, float inner, boolean rural, boolean skyline) {
        this.scene = scene;
        this.seed = seed;
        this.season = season;
        this.inner = inner;
        this.rural = rural;
        this.skyline = skyline;
        mesh = scene.solid;
        place = Place.of(club, seed);
        turn = -24f + random(seed + 3) * 48f;
        turnCos = MathUtils.cosDeg(turn); turnSin = MathUtils.sinDeg(turn);
        // a água fica no fundo do enquadramento inicial, do lado esquerdo ou do direito
        float bearing = (seed % 2 == 0 ? 196f : 292f) + random(seed + 9) * 22f;
        waterCos = MathUtils.cosDeg(bearing); waterSin = MathUtils.sinDeg(bearing);
        shore = inner + (rural ? 210f : place.water == Water.SEA ? 128f : 78f) + random(seed + 14) * 60f;
        span = 66f + random(seed + 15) * 50f;
        hills = hills();
    }

    /** Cidade em volta do estádio, vista de cima. */
    static void city(Scene scene, String club, int seed, int season, float inner) {
        new SceneSurroundings(scene, club, seed, season, inner, false, false).build();
    }

    /** Campo aberto em volta do centro de treinamento, com a cidade ao longe. */
    static void country(Scene scene, String club, int seed, int season, float inner) {
        new SceneSurroundings(scene, club, seed, season, inner, true, false).build();
    }

    /** O que se vê por cima das arquibancadas em dia de jogo. */
    static void skyline(Scene scene, String club, int seed, int season, float inner, float wall) {
        SceneSurroundings around = new SceneSurroundings(scene, club, seed, season, inner, false, true);
        around.over = Math.max(.02f, (wall - 6f) / (inner + 20f)) * .8f;
        around.build();
        // árvores altas logo atrás dos setores baixos
        if (wall < 24f) for (int i = 0; i < 54; i++) {
            float angle = 360f * i / 54f + random(i + seed) * 6f, r = inner - 6f + random(i + 90) * 16f;
            SceneParts.plant(around.mesh, MathUtils.cosDeg(angle) * r, 0f, MathUtils.sinDeg(angle) * r, 1.7f + random(i + 7) * 1.1f, i + seed, SceneParts.species(around.place.style, i + seed), 1);
        }
    }

    private boolean hidden(float height, float r) { return skyline && height / Math.max(30f, r) < over; }

    private static float random(int seed) { return SceneParts.random(seed); }

    private void build() {
        mesh.at(0f, 0f, 0f, turn).paint(place.land, SceneMesh.CITY, rural ? 1f : 0f);
        float size = HORIZON;
        mesh.quad(-size, -.55f, size, size, -.55f, size, size, -.55f, -size, -size, -.55f, -size, -size, size, size, -size);
        mesh.home();
        if (!skyline) avenue();
        if (place.water != Water.NONE) water();
        for (float[] hill : hills) mound(hill[0], hill[1], hill[2], hill[3]);
        range();
        int reach = (int) Math.ceil(EDGE / BLOCK_Z);
        for (int i = -reach; i < reach; i++) for (int j = -reach; j < reach; j++) {
            float x = (i + .5f) * BLOCK_X, z = (j + .5f) * BLOCK_Z, r = (float) Math.sqrt(x * x + z * z);
            if (r > EDGE || r < inner - 30f) continue;
            int id = Math.floorMod(i * 7919 + j * 104729 + seed * 131, 99991);
            if (rural) meadow(x, z, r, id); else block(x, z, r, id);
        }
        if (!skyline) traffic();
        mesh.home();
    }

    // ---------------------------------------------------------------- terreno

    /** Quanto o ponto do mundo entra na água; negativo em terra firme. */
    private float wet(float x, float z) {
        if (place.water == Water.NONE) return -9999f;
        float into = x * waterCos + z * waterSin - shore;
        return place.water == Water.SEA ? into : Math.min(into, span - into);
    }

    private float worldX(float x, float z) { return x * turnCos + z * turnSin; }
    private float worldZ(float x, float z) { return -x * turnSin + z * turnCos; }

    /** O lote cabe aqui? As coordenadas são as da malha de ruas. */
    private boolean free(float x, float z, float half) {
        float r = (float) Math.sqrt(x * x + z * z);
        if (r - half < inner + AVENUE + 3f) return false;
        float wx = worldX(x, z), wz = worldZ(x, z);
        if (wet(wx, wz) > -half - (place.water == Water.SEA ? 34f : 13f)) return false;
        for (float[] hill : hills) {
            float dx = wx - hill[0], dz = wz - hill[1], limit = hill[2] * .92f + half;
            if (dx * dx + dz * dz < limit * limit) return false;
        }
        return true;
    }

    /** Morros soltos dentro da cidade: centro, raio e altura. */
    private float[][] hills() {
        if (place.relief == 0) return new float[0][];
        int count = place.relief + (rural || skyline ? 2 : 1);
        float[][] list = new float[count][];
        for (int i = 0; i < count; i++) {
            // longe da água e sem fechar a frente da maquete
            float angle = (seed % 2 == 0 ? 290f : 205f) + (i - (count - 1) / 2f) * 38f + random(seed + 31 + i) * 16f, size = 120f + random(seed + 37 + i) * 90f;
            float r = skyline ? inner + 190f + i % 2 * 160f + size : Math.max(560f, inner + 330f) + i % 2 * 190f + size;
            list[i] = new float[]{MathUtils.cosDeg(angle) * r, MathUtils.sinDeg(angle) * r, size, (place.relief == 2 ? 74f : 40f) * (.75f + random(seed + 43 + i) * .6f)};
        }
        return list;
    }

    private void mound(float x, float z, float radius, float height) {
        int rings = 7, sides = 22;
        mesh.home().paint(place.land, SceneMesh.TERRAIN, 0f);
        for (int i = 0; i < rings; i++) for (int s = 0; s < sides; s++) {
            float r0 = i / (float) rings, r1 = (i + 1f) / rings, a = 360f * s / sides, b = 360f * (s + 1) / sides;
            knoll(x, z, radius, height, r1, b); knoll(x, z, radius, height, r1, a); knoll(x, z, radius, height, r0, a);
            knoll(x, z, radius, height, r1, b); knoll(x, z, radius, height, r0, a); knoll(x, z, radius, height, r0, b);
        }
    }

    private void knoll(float x, float z, float radius, float height, float at, float angle) {
        float px = x + MathUtils.cosDeg(angle) * at * radius, pz = z + MathUtils.sinDeg(angle) * at * radius, e = 5f;
        float y = swell(px, pz, x, z, radius, height);
        slope(px, y, pz, swell(px + e, pz, x, z, radius, height) - y, swell(px, pz + e, x, z, radius, height) - y, e);
    }

    private float swell(float px, float pz, float x, float z, float radius, float height) {
        float d = Math.min(1f, (float) Math.sqrt((px - x) * (px - x) + (pz - z) * (pz - z)) / radius), dome = 1f - d * d;
        return height * dome * dome * (.72f + .56f * noise(px * .021f, pz * .021f)) - .8f;
    }

    private void slope(float x, float y, float z, float dx, float dz, float step) {
        float length = (float) Math.sqrt(dx * dx + dz * dz + step * step);
        mesh.vertex(x, y, z, -dx / length, step / length, -dz / length, x, z);
    }

    /** Relevo do horizonte: serra com neve, colinas ou só a linha baixa de árvores da planície. */
    private void range() {
        float[] radii = {EDGE + 40f, EDGE + 170f, EDGE + 330f, EDGE + 540f, EDGE + 800f, EDGE + 1100f};
        int sides = 96;
        mesh.home().paint(place.land, SceneMesh.TERRAIN, place.snow ? 1f : 0f);
        for (int s = 0; s < sides; s++) {
            float a = 360f * s / sides, b = 360f * (s + 1) / sides, middle = (a + b) / 2f;
            if (place.water == Water.SEA && wet(MathUtils.cosDeg(middle) * (EDGE + 300f), MathUtils.sinDeg(middle) * (EDGE + 300f)) > -140f) continue;
            for (int i = 0; i + 1 < radii.length; i++) {
                crest(radii[i], b); crest(radii[i], a); crest(radii[i + 1], a);
                crest(radii[i], b); crest(radii[i + 1], a); crest(radii[i + 1], b);
            }
        }
    }

    private void crest(float r, float angle) {
        float x = MathUtils.cosDeg(angle) * r, z = MathUtils.sinDeg(angle) * r, e = 24f, y = ridge(x, z);
        slope(x, y, z, ridge(x + e, z) - y, ridge(x, z + e) - y, e);
    }

    private float ridge(float x, float z) {
        float r = (float) Math.sqrt(x * x + z * z), rise = MathUtils.clamp((r - EDGE - 40f) / 700f, 0f, 1f);
        // as montanhas ocupam o lado oposto à água; no resto do círculo ficam só ondulações
        float side = place.water == Water.NONE ? .55f + .45f * MathUtils.sinDeg(MathUtils.atan2(z, x) * MathUtils.radiansToDegrees + 200f + seed)
            : MathUtils.clamp(.62f - .60f * (x * waterCos + z * waterSin) / r, 0f, 1f);
        float tall = place.relief == 2 ? 250f : place.relief == 1 ? 92f : 20f;
        float rough = noise(x * .0036f + seed, z * .0036f) * .62f + noise(x * .0105f, z * .0105f + seed) * .28f + noise(x * .031f, z * .031f) * .10f;
        return tall * rise * (.12f + .88f * side) * rough * 1.45f - 1.4f + (1f - Math.abs(rise * 2f - 1f)) * 7f;
    }

    private static float noise(float x, float y) {
        int i = MathUtils.floor(x), j = MathUtils.floor(y);
        float u = x - i, v = y - j;
        u = u * u * (3f - 2f * u); v = v * v * (3f - 2f * v);
        return MathUtils.lerp(MathUtils.lerp(cell(i, j), cell(i + 1, j), u), MathUtils.lerp(cell(i, j + 1), cell(i + 1, j + 1), u), v);
    }

    private static float cell(int i, int j) {
        int h = i * 374761393 + j * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xffff) / 65535f;
    }

    /** Avenida que contorna o terreno do clube, com calçada, faixas, postes e árvores. */
    private void avenue() {
        float r = inner + AVENUE / 2f, half = rural ? 4.2f : 6.2f;
        mesh.home().paint(KERBSTONE, SceneMesh.GROUND, 0f);
        SceneParts.band(mesh, inner - 1f, inner + AVENUE, -.18f, 120);
        mesh.paint(SceneParts.ASPHALT, SceneMesh.GROUND, 0f);
        SceneParts.band(mesh, r - half, r + half, -.08f, 120);
        mesh.paint(SceneParts.LINE);
        int dashes = Math.round(MathUtils.PI2 * r / 9f);
        for (int i = 0; i < dashes; i++) SceneParts.ring(mesh, 0f, 0f, r, 360f * i / dashes, 360f / dashes * .45f, 0f, .32f, 1);
        int lamps = rural ? 14 : 30;
        for (int i = 0; i < lamps; i++) {
            float angle = 360f * i / lamps, x = MathUtils.cosDeg(angle), z = MathUtils.sinDeg(angle);
            SceneParts.roadLamp(mesh, x * (r + half + 1f), z * (r + half + 1f), -angle + 180f);
            if (!rural) for (int k = 1; k < 3; k++) {
                float at = angle + 360f / lamps * k / 3f;
                plant(MathUtils.cosDeg(at) * (r - half - 1f), MathUtils.sinDeg(at) * (r - half - 1f), i * 5 + k, .8f, 1);
            }
        }
    }

    private void water() {
        boolean sea = place.water == Water.SEA;
        float yaw = -MathUtils.atan2(waterSin, waterCos) * MathUtils.radiansToDegrees, far = HORIZON;
        mesh.at(0f, 0f, 0f, yaw);
        if (sea) {
            mesh.paint(SAND, SceneMesh.GROUND, 0f).quad(shore - 24f, -.12f, far, shore + 6f, -.42f, far, shore + 6f, -.42f, -far, shore - 24f, -.12f, -far, 0f, 0f, 1f, 1f);
            mesh.paint(KERBSTONE, SceneMesh.GROUND, 0f).quad(shore - 31f, -.10f, far, shore - 24f, -.10f, far, shore - 24f, -.10f, -far, shore - 31f, -.10f, -far, 0f, 0f, 1f, 1f);
            mesh.paint(SEA, SceneMesh.WATER, 1f).quad(shore, -.34f, far, far * 1.2f, -.34f, far, far * 1.2f, -.34f, -far, shore, -.34f, -far, 0f, far, far * 1.2f - shore, -far);
            if (!skyline) for (int i = 0; i < 70; i++) { // guarda-sóis e barcos
                float z = -420f + random(i + seed) * 840f;
                Color shade = i % 3 == 0 ? SceneParts.WHITE : i % 3 == 1 ? Color.valueOf("D8543C") : Color.valueOf("E3B23C");
                mesh.paint(shade).cone(shore - 5f - random(i + 71) * 14f, 1.7f, z, 1.5f, .05f, .7f, 6);
            }
            for (int i = 0; i < 9; i++) boat(shore + 70f + random(seed + i * 3) * 520f, -560f + random(seed + i * 5 + 1) * 1120f, random(i + seed) * 360f, i % 4 == 0 ? 5f : 1f);
            mesh.at(0f, 0f, 0f, yaw).paint(STONE); // molhe com farol
            float pier = random(seed + 2) > .5f ? 300f : -300f;
            mesh.box(shore + 62f, -.5f, pier, 140f, 2.2f, 6f);
            mesh.paint(SceneParts.WHITE).cone(shore + 128f, 1.6f, pier, 2.6f, 1.7f, 15f, 10);
            mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).cone(shore + 128f, 16.6f, pier, 1.5f, 1.2f, 2f, 8);
        } else {
            mesh.paint(KERBSTONE, SceneMesh.GROUND, 0f);
            for (int s = 0; s < 2; s++) {
                float at = s == 0 ? shore - 12f : shore + span;
                mesh.quad(at, -.10f, far, at + 12f, -.10f, far, at + 12f, -.10f, -far, at, -.10f, -far, 0f, 0f, 1f, 1f);
            }
            mesh.paint(RIVER, SceneMesh.WATER, 1f).quad(shore, -.05f, far, shore + span, -.05f, far, shore + span, -.05f, -far, shore, -.05f, -far, 90f, far, 90f + span, -far);
            mesh.paint(STONE).box(shore, -.6f, 0f, .9f, 1.6f, far).box(shore + span, -.6f, 0f, .9f, 1.6f, far);
            if (!skyline) {
                bridge(-150f - random(seed + 5) * 50f); bridge(190f + random(seed + 6) * 90f);
                for (int s = 0; s < 2; s++) for (int i = 0; i < 40; i++) {
                    float z = -500f + i * 25f, x = s == 0 ? shore - 6f : shore + span + 6f;
                    float wx = x * waterCos - z * waterSin, wz = x * waterSin + z * waterCos;
                    if (Math.sqrt(wx * wx + wz * wz) > inner + AVENUE + 4f) plant(wx, wz, i * 3 + s, .85f, 0);
                }
                for (int i = 0; i < 4; i++) { boat(shore + span * (.3f + .13f * i), -260f + i * 170f + random(seed + i) * 60f, 90f, i == 1 ? 2.6f : 1.2f); mesh.at(0f, 0f, 0f, yaw); }
            }
        }
        mesh.home();
    }

    private void bridge(float z) {
        float length = span + 44f, middle = shore + span / 2f, yaw = -MathUtils.atan2(waterSin, waterCos) * MathUtils.radiansToDegrees;
        mesh.at(0f, 0f, 0f, yaw).paint(STONE).box(middle, 3.4f, z, length, 1f, 13f).box(middle, 4.4f, z - 6.2f, length, 1.1f, .5f).box(middle, 4.4f, z + 6.2f, length, 1.1f, .5f);
        mesh.paint(SceneParts.ASPHALT, SceneMesh.GROUND, 0f).plate(middle, 4.46f, z, length, 9f);
        mesh.paint(STONE);
        for (int s = -1; s <= 1; s += 2) mesh.quad(middle + s * length / 2f, 4.4f, z - 6.4f, middle + s * length / 2f, 4.4f, z + 6.4f,
            middle + s * (length / 2f + 34f), -.1f, z + 6.4f, middle + s * (length / 2f + 34f), -.1f, z - 6.4f, 0f, 0f, 1f, 1f);
        int piers = Math.max(2, Math.round(span / 22f));
        for (int i = 1; i <= piers; i++) mesh.box(shore + span * i / (piers + 1f), -1f, z, 3f, 4.6f, 12f);
        for (int i = 0; i < 5; i++) mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).box(shore + span * i / 4f, 8.6f, z + (i % 2 == 0 ? 6f : -6f), .8f, .4f, .8f);
    }

    private void boat(float x, float z, float yaw, float size) {
        float wx = x * waterCos - z * waterSin, wz = x * waterSin + z * waterCos;
        mesh.at(wx, -.3f, wz, yaw).paint(size > 3f ? Color.valueOf("7A3A30") : SceneParts.WHITE).box(0f, 0f, 0f, 9f * size, 1.3f * size, 2.6f * size);
        mesh.paint(SceneParts.WHITE).box(-2.6f * size, 1.3f * size, 0f, 2.4f * size, 1.7f * size, 2f * size);
        if (size > 3f) for (int i = 0; i < 4; i++) mesh.paint(i % 2 == 0 ? Color.valueOf("3F6E8C") : Color.valueOf("C98A3C")).box((-.6f + i * 1.25f) * size, 1.3f * size, 0f, 1.1f * size, .9f * size, 2.2f * size);
        else if (size < 1.1f) mesh.paint(SceneParts.WHITE).quad(.4f, 1.6f, 0f, 3.8f, 1.6f, 0f, .4f, 9f, 0f, .4f, 9f, 0f, 0f, 0f, 1f, 1f);
        mesh.home();
    }

    // ---------------------------------------------------------------- cidade

    /** Altura típica cresce com os anos: a mesma rua ganha andares entre 1969 e 2010. */
    private float era() { return MathUtils.clamp((season - 1960f) / 50f, .1f, 1f); }

    private void block(float x, float z, float r, int id) {
        float wide = BLOCK_X - KERB * 2f, deep = BLOCK_Z - KERB * 2f, chance = random(id);
        int detail = r < inner + 190f ? 2 : r < ORBIT ? 1 : 0;
        // o centro alto fica fora do giro da câmera
        float center = MathUtils.clamp((r - ORBIT) / 120f, 0f, 1f) * place.towers * (.25f + .75f * era()) * (.55f + .45f * noise(x * .004f + seed, z * .004f) * 1.6f);
        if (chance < .075f) { park(x, z, wide, deep, id, detail); return; }
        if (chance < .10f && detail > 0) { temple(x, z, id); return; }
        if (chance < .15f && r > 380f && season < 1996) { factory(x, z, wide, deep, id); return; }
        if (random(id + 7) < center * .62f) { towers(x, z, wide, deep, id); return; }
        // de dentro do estádio a câmera não gira: os prédios altos podem chegar perto
        if (skyline && r < ORBIT + 60f && random(id + 8) < .10f + .55f * place.towers * era()) { towers(x, z, wide, deep, id); return; }
        if (detail == 0) {
            for (int i = 0; i < 3; i++) { float w = wide / 3f - 2f; house(x - wide / 2f + wide / 3f * (i + .5f), z + (random(id + i) - .5f) * 8f, w, deep * (.55f + .4f * random(id + i * 3)), floors(id + i, r), id + i, 0); }
            return;
        }
        boolean closed = place.style == Style.CONTINENTAL || place.style == Style.MEDITERRANEAN && id % 3 != 0;
        float depth = closed ? 12f : place.style == Style.BRICK ? 9.5f : 14f;
        for (int row = -1; row <= 1; row += 2) {
            float at = x - wide / 2f, end = x + wide / 2f, line = z + row * (deep / 2f - depth / 2f);
            for (int n = 0; at < end - 7f && n < 12; n++) {
                int one = id * 3 + n * 17 + row * 5;
                float w = lot(one) * (detail == 1 ? 1.5f : 1f), gap = closed || place.style == Style.BRICK && n % 5 != 4 ? 0f : 2.5f + random(one + 1) * 3.5f;
                if (end - at - w < 7f) w = end - at;
                float back = closed || place.style == Style.BRICK ? 0f : random(one + 4) * 3f * row;
                house(at + (w - gap) / 2f, line - back, w - gap, depth, floors(one, r), one, detail);
                at += w;
            }
        }
        if (closed && detail > 0) for (int s = -1; s <= 1; s += 2) house(x + s * (wide / 2f - 6f), z, 12f, deep - depth * 2f, floors(id + s, r), id + 40 + s, 1);
        else if (detail > 1) for (int i = 0; i < 4; i++) yard(x - wide / 2f + wide * (i + .5f) / 4f, z, id + i);
        if (detail > 1) street(x, z, id);
    }

    private float lot(int id) {
        switch (place.style) {
            case BRICK: return 7f + random(id + 3) * 3f;
            case DESERT: return 12f + random(id + 3) * 9f;
            case CONTINENTAL: return 14f + random(id + 3) * 8f;
            default: return 13f + random(id + 3) * 9f;
        }
    }

    private int floors(int id, float r) {
        float some = random(id + 11), era = era();
        float count;
        switch (place.style) {
            case BRICK: count = 2f + some * 1.4f + (some > .93f ? 5f * era : 0f); break;
            case CONTINENTAL: count = 4f + some * 1.9f; break;
            case MEDITERRANEAN: count = 2.6f + some * (2f + 2.4f * era); break;
            case DESERT: count = 1f + some * some * (2f + 5f * era); break;
            case ASIAN: count = 1.6f + some * some * (3f + 8f * era); break;
            case METROPOLIS: count = 2.4f + some * (3f + 6f * era); break;
            default: count = 1f + some * some * (3f + 8f * era);
        }
        return Math.max(1, Math.round(count * MathUtils.clamp(.85f + r / 2600f, .9f, 1.3f)));
    }

    /** Um prédio comum: parede com janelas, telhado do lugar e o que costuma ficar em cima dele. */
    private void house(float x, float z, float w, float d, int floors, int id, int detail) {
        float half = Math.max(w, d) / 2f, r = (float) Math.sqrt(x * x + z * z), h = floors * 3.2f + .6f;
        if (r < ORBIT + 60f) h = Math.min(h, LOW);
        if (!free(x, z, half) || hidden(h, r)) return;
        Color wall = WALLS[place.style.ordinal()][Math.floorMod(id, WALLS[place.style.ordinal()].length)];
        int kind = place.style == Style.BRICK && floors < 5 ? 3 : floors > 6 && random(id + 5) > .35f ? 1 : 0;
        boolean pitched = floors < 7 && (place.style == Style.BRICK || place.style == Style.CONTINENTAL || place.style == Style.MEDITERRANEAN && id % 4 != 0
            || place.style == Style.TROPICAL && floors < 3 || place.style == Style.ASIAN && floors < 3);
        mesh.at(0f, 0f, 0f, turn).paint(wall, SceneMesh.BUILDING, kind * 100f + id % 97);
        walls(x, -.5f, z, w, h + .5f + (pitched ? 0f : .9f), d);
        Color roof = ROOFS[place.style.ordinal()][Math.floorMod(id / 3, ROOFS[place.style.ordinal()].length)];
        if (pitched) {
            float rise = Math.min(w, d) * (place.style == Style.BRICK ? .42f : .30f);
            boolean along = place.style == Style.BRICK ? id % 7 != 0 : w > d;
            gable(x, h, z, w + .7f, d + .7f, rise, along, roof, wall);
            if (detail > 1 && place.style != Style.ASIAN && place.style != Style.TROPICAL)
                mesh.paint(place.style == Style.BRICK ? wall : STONE).box(x + w * .28f, h + rise * .3f, z + d * .12f, 1f, rise * .8f + 1f, 1f);
        } else {
            mesh.paint(roof, SceneMesh.BUILDING, 400f + id % 97).quad(x - w / 2f, h, z + d / 2f, x + w / 2f, h, z + d / 2f, x + w / 2f, h, z - d / 2f, x - w / 2f, h, z - d / 2f, 0f, 0f, w, d);
            if (detail > 1) {
                mesh.paint(wall).box(x + w * .2f, h, z - d * .15f, 3.4f, 2.6f, 3f);
                if (id % 3 == 0) mesh.paint(place.style == Style.METROPOLIS ? Color.valueOf("7A5A40") : SceneParts.CONCRETE).cone(x - w * .22f, h + 1.2f, z + d * .1f, 1.5f, 1.4f, 2.4f, 7);
            }
        }
        mesh.home();
    }

    private SceneMesh walls(float x, float y, float z, float w, float h, float d) {
        float x0 = x - w / 2f, x1 = x + w / 2f, z0 = z - d / 2f, z1 = z + d / 2f, top = y + h;
        mesh.quad(x0, y, z1, x1, y, z1, x1, top, z1, x0, top, z1, 0f, 0f, w, h);
        mesh.quad(x1, y, z0, x0, y, z0, x0, top, z0, x1, top, z0, 0f, 0f, w, h);
        mesh.quad(x1, y, z1, x1, y, z0, x1, top, z0, x1, top, z1, 0f, 0f, d, h);
        return mesh.quad(x0, y, z0, x0, y, z1, x0, top, z1, x0, top, z0, 0f, 0f, d, h);
    }

    /** Telhado de duas águas, com a cumeeira no comprimento ou na largura. */
    private void gable(float x, float y, float z, float w, float d, float rise, boolean along, Color roof, Color wall) {
        float a = w / 2f, b = d / 2f, top = y + rise;
        mesh.paint(roof, SceneMesh.BUILDING, 500f);
        if (along) {
            mesh.quad(x - a, y, z + b, x + a, y, z + b, x + a, top, z, x - a, top, z, 0f, 0f, w, b);
            mesh.quad(x + a, y, z - b, x - a, y, z - b, x - a, top, z, x + a, top, z, 0f, 0f, w, b);
            mesh.paint(wall);
            for (int s = -1; s <= 1; s += 2) mesh.quad(x + s * (a - .3f), y, z + b, x + s * (a - .3f), y, z - b, x + s * (a - .3f), top, z, x + s * (a - .3f), top, z, 0f, 0f, 0f, 0f);
        } else {
            mesh.quad(x + a, y, z + b, x + a, y, z - b, x, top, z - b, x, top, z + b, 0f, 0f, d, a);
            mesh.quad(x - a, y, z - b, x - a, y, z + b, x, top, z + b, x, top, z - b, 0f, 0f, d, a);
            mesh.paint(wall);
            for (int s = -1; s <= 1; s += 2) mesh.quad(x - a, y, z + s * (b - .3f), x + a, y, z + s * (b - .3f), x, top, z + s * (b - .3f), x, top, z + s * (b - .3f), 0f, 0f, 0f, 0f);
        }
    }

    private void towers(float x, float z, float wide, float deep, int id) {
        int count = 1 + id % 3;
        for (int i = 0; i < count; i++) {
            int one = id + i * 29;
            float w = Math.min(34f, wide / count - 6f) * (.7f + .3f * random(one)), d = Math.min(deep - 4f, 18f + random(one + 1) * 16f);
            float px = x - wide / 2f + wide * (i + .5f) / count, pz = z + (random(one + 2) - .5f) * 8f, r = (float) Math.sqrt(px * px + pz * pz);
            float peak = 38f + (40f + 120f * place.towers) * era() * random(one + 3) * MathUtils.clamp(1.25f - Math.abs(r - 860f) / 420f, .35f, 1f);
            if (skyline && r < ORBIT) peak = Math.min(peak, 26f + r * .11f);
            if (!free(px, pz, Math.max(w, d) / 2f) || hidden(peak, r)) continue;
            boolean glass = season > 1974 && random(one + 4) < .30f + .5f * era();
            Color wall = glass ? random(one + 5) > .5f ? GLASS : SMOKED : WALLS[place.style.ordinal()][Math.floorMod(one, WALLS[place.style.ordinal()].length)];
            mesh.at(0f, 0f, 0f, turn).paint(wall, SceneMesh.BUILDING, (glass ? 200f : 100f) + one % 97);
            boolean stepped = one % 3 == 0;
            float first = stepped ? peak * .62f : peak;
            walls(px, -.5f, pz, w, first + .5f, d);
            mesh.quad(px - w / 2f, first, pz + d / 2f, px + w / 2f, first, pz + d / 2f, px + w / 2f, first, pz - d / 2f, px - w / 2f, first, pz - d / 2f, 0f, 0f, w, d);
            if (stepped) {
                walls(px, first, pz, w * .66f, peak - first, d * .66f);
                mesh.quad(px - w * .33f, peak, pz + d * .33f, px + w * .33f, peak, pz + d * .33f, px + w * .33f, peak, pz - d * .33f, px - w * .33f, peak, pz - d * .33f, 0f, 0f, w, d);
            }
            mesh.paint(SceneParts.DARK_CONCRETE).box(px, peak, pz, w * .4f, 3f, d * .4f);
            if (one % 4 == 0) {
                mesh.paint(SceneParts.STEEL).box(px, peak + 3f, pz, .7f, 16f, .7f);
                mesh.paint(Color.valueOf("E0402F"), SceneMesh.LIGHT, 0f).box(px, peak + 19f, pz, 1.4f, 1.4f, 1.4f);
            }
        }
        mesh.home();
    }

    /** Igreja, templo ou mesquita do bairro, só pela silhueta. */
    private void temple(float x, float z, int id) {
        if (!free(x, z, 24f)) return;
        Color wall = place.style == Style.BRICK ? Color.valueOf("8B8272") : Color.valueOf("E6DCC4"), roof = ROOFS[place.style.ordinal()][0];
        mesh.at(0f, 0f, 0f, turn);
        if (skyline) return;
        if (place.style == Style.DESERT) {
            mesh.paint(wall, SceneMesh.BUILDING, 7f); walls(x, -.5f, z, 26f, 10f, 26f);
            mesh.paint(wall).plate(x, 9.4f, z, 26f, 26f).cone(x, 9.4f, z, 8.4f, 8.4f, 2.4f, 14);
            mesh.paint(Color.valueOf("5FA39A")).sphere(x, 11.8f, z, 8.2f, 14);
            for (int s = -1; s <= 1; s += 2) mesh.paint(wall).cone(x + s * 15f, 0f, z + 13f, 1.7f, 1.3f, 24f, 8).cone(x + s * 15f, 24f, z + 13f, 1.9f, .05f, 4.6f, 8);
        } else if (place.style == Style.ASIAN) {
            for (int i = 0; i < 4; i++) {
                float w = 15f - i * 2.6f, y = i * 5f;
                mesh.paint(Color.valueOf("A8432F")); walls(x, y - .3f, z, w * .72f, 4f, w * .72f);
                mesh.paint(roof).cone(x, y + 3.6f, z, w, w * .30f, 2f, 4);
            }
        } else {
            mesh.paint(wall, SceneMesh.BUILDING, 7f); walls(x, -.5f, z, 30f, 12f, 14f);
            gable(x, 11.5f, z, 31f, 15f, 7f, true, roof, wall);
            mesh.paint(wall, SceneMesh.BUILDING, 9f); walls(x + 18f, -.5f, z, 8f, 23f, 8f);
            mesh.paint(roof).cone(x + 18f, 22.5f, z, 5.8f, .05f, place.style == Style.TROPICAL ? 5f : 13f, 4);
        }
        mesh.home();
        for (int i = 0; i < 8; i++) grow(x - 28f + i * 8f, z + (i % 2 == 0 ? 17f : -17f), id + i, .9f, 1);
    }

    private void factory(float x, float z, float wide, float deep, int id) {
        if (!free(x, z, wide / 2f)) return;
        float h = 8f + random(id + 2) * 4f;
        if (hidden(30f, (float) Math.sqrt(x * x + z * z))) return;
        mesh.at(0f, 0f, 0f, turn).paint(Color.valueOf("97604A"), SceneMesh.BUILDING, 300f + id % 97);
        walls(x, -.5f, z, wide * .8f, h, deep * .7f);
        int teeth = 5;
        for (int i = 0; i < teeth; i++) { // telhado em dente de serra
            float a = x - wide * .4f + wide * .8f * i / teeth, b = a + wide * .8f / teeth, front = z + deep * .35f, back = z - deep * .35f, y = h - .5f;
            mesh.paint(SceneParts.DARK_CONCRETE).quad(a, y, front, b, y + 4f, front, b, y + 4f, back, a, y, back, 0f, 0f, 1f, 1f);
            mesh.paint(GLASS, SceneMesh.BUILDING, 200f).quad(b, y, front, b, y, back, b, y + 4f, back, b, y + 4f, front, 0f, 0f, deep * .7f, 4f);
        }
        for (int i = 0; i < 1 + id % 2; i++) mesh.paint(Color.valueOf("9A5A45")).cone(x - wide * .3f + i * 9f, 0f, z - deep * .42f, 2f, 1.3f, 32f, 9);
        mesh.home();
    }

    private void park(float x, float z, float wide, float deep, int id, int detail) {
        if (!free(x, z, 20f)) return;
        mesh.at(0f, 0f, 0f, turn);
        if (!skyline) {
            mesh.paint(place.style == Style.DESERT ? Color.valueOf("8A9250") : SceneParts.LAWN, SceneMesh.GROUND, 0f).plate(x, -.2f, z, wide, deep);
            mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(x, -.14f, z, wide, 3f).plate(x, -.13f, z, 3f, deep);
            if (id % 2 == 0) { // campinho de bairro
                mesh.paint(SceneParts.GRASS, SceneMesh.GRASS, .5f).plate(x + wide * .24f, -.10f, z, wide * .40f, deep * .5f);
                for (int s = -1; s <= 1; s += 2) mesh.paint(SceneParts.WHITE).box(x + wide * .24f + s * wide * .19f, 0f, z, .3f, 2.2f, 5f);
            } else mesh.paint(SEA, SceneMesh.WATER, 0f).disc(x + wide * .2f, -.08f, z + deep * .1f, 7f, 18);
        }
        mesh.home();
        int trees = detail == 2 ? 22 : detail == 1 ? 12 : 6;
        for (int i = 0; i < trees; i++) {
            float px = x + (random(id + i * 2) - .5f) * wide, pz = z + (random(id + i * 2 + 1) - .5f) * deep;
            if (id % 2 == 0 && Math.abs(px - x - wide * .24f) < wide * .22f && Math.abs(pz - z) < deep * .3f) continue;
            grow(px, pz, id + i, 1f, detail);
        }
    }

    private void yard(float x, float z, int id) {
        if (id % 3 != 0) grow(x + (random(id) - .5f) * 8f, z + (random(id + 1) - .5f) * 8f, id, .8f, 1);
    }

    /** Árvores e carros estacionados na calçada do quarteirão. */
    private void street(float x, float z, int id) {
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) {
            float px = x - BLOCK_X / 2f + 13f + i * 10.4f, pz = z + s * (BLOCK_Z / 2f - 6.9f);
            if (random(id + i * 3 + s) > .45f) grow(px, pz, id + i, .62f, 1);
            if (random(id + i * 5 + s + 60) > .5f && free(px + 5f, z + s * (BLOCK_Z / 2f - 4.2f), 2f)) {
                float cx = px + 5f, cz = z + s * (BLOCK_Z / 2f - 4.2f);
                SceneParts.car(mesh, worldX(cx, cz), worldZ(cx, cz), turn + (s > 0 ? 0f : 180f), id + i * 11 + s, -.35f);
            }
        }
    }

    // ---------------------------------------------------------------- campo

    private void meadow(float x, float z, float r, int id) {
        float chance = random(id), wide = BLOCK_X - 12f, deep = BLOCK_Z - 12f;
        int detail = r < inner + 230f ? 1 : 0;
        // a cidade aparece ao longe, só para um lado
        float side = (x * turnCos + z * turnSin) * .5f + (-x * turnSin + z * turnCos) * -.86f;
        if (r > 700f && side > r * .55f) {
            if (random(id + 7) < .30f + .5f * place.towers) towers(x, z, wide, deep, id);
            else for (int i = 0; i < 3; i++) house(x + (i - 1) * 21f, z, 18f, 24f, floors(id + i, r), id + i, 0);
            return;
        }
        if (chance < .34f) { // bosque
            int trees = detail > 0 ? 18 : 8;
            for (int i = 0; i < trees; i++) grow(x + (random(id + i * 2) - .5f) * wide, z + (random(id + i * 2 + 1) - .5f) * deep, id + i, 1.1f + random(id + i) * .4f, detail);
        } else if (chance < .58f && r < 760f) { // casas com quintal
            for (int i = 0; i < 4; i++) {
                float px = x - wide / 2f + wide * (i % 2 + .5f) / 2f + (random(id + i) - .5f) * 7f, pz = z + (i < 2 ? -1f : 1f) * deep * .27f;
                house(px, pz, 11f + random(id + i + 5) * 5f, 9f, 1 + (id + i) % 2, id + i, detail);
                grow(px + 11f, pz + 4f, id + i, .9f, detail);
                grow(px - 10f, pz - 6f, id + i + 9, .8f, detail);
            }
        } else if (chance < .64f) { // sítio com celeiro e silo
            house(x, z, 22f, 12f, 2, id * 4 + 1, 0);
            house(x - 21f, z + 12f, 11f, 9f, 1, id + 3, 0);
            for (int i = 0; i < 1 + id % 3; i++) {
                float px = x + 18f + i * 7.5f, tall = 9f + 4f * random(id + i * 17);
                if (!free(px, z, 5f)) continue;
                mesh.at(0f, 0f, 0f, turn).paint(SceneParts.STEEL).cone(px, 0f, z, 3f, 3f, tall, 12).cone(px, tall, z, 3f, .1f, 2f, 12);
                mesh.home();
            }
            for (int i = 0; i < 5; i++) grow(x - 26f + i * 11f, z - 14f, id + i, .9f, detail);
        } else if (chance < .72f && r < 760f) { // pomar em fileiras, mais ralo ao longe
            int along = detail > 0 ? 7 : 4, rows = detail > 0 ? 5 : 3;
            for (int i = 0; i < along; i++) for (int k = 0; k < rows; k++) {
                float px = x + (i + .5f - along / 2f) * wide / along, pz = z + (k + .5f - rows / 2f) * deep / rows;
                if (free(px, pz, 3f)) plant(worldX(px, pz), worldZ(px, pz), id, .62f, 0);
            }
        } else if (chance < .77f) { // estufas
            mesh.at(0f, 0f, 0f, turn);
            for (int i = 0; i < 3; i++) {
                float pz = z + (i - 1) * 13f;
                if (free(x, pz, 20f)) gable(x, -.5f, pz, 34f, 9f, 4.6f, true, GLASS, GLASS);
            }
            mesh.home();
        } else { // lavoura: fardos e a fileira de árvores que divide os terrenos
            for (int i = 0; i < 6; i++) grow(x - wide / 2f + i * wide / 5f, z + deep / 2f + 3f, id + i, .8f + .3f * random(id + i), detail);
            if (detail > 0 && free(x, z, 30f)) for (int i = 0; i < 6; i++) {
                float px = x + (random(id + i * 4) - .5f) * wide * .8f, pz = z + (random(id + i * 4 + 1) - .5f) * deep * .7f;
                mesh.at(worldX(px, pz), -.5f, worldZ(px, pz), random(id + i) * 360f).paint(Color.valueOf("CDB06A")).box(0f, 0f, 0f, 2.6f, 1.7f, 1.7f);
            }
        }
        mesh.home();
    }

    // ---------------------------------------------------------------- árvores e carros

    /** Planta em coordenadas da malha de ruas, se o lugar estiver livre. */
    private void grow(float x, float z, int id, float size, int detail) {
        if (free(x, z, 3f)) plant(worldX(x, z), worldZ(x, z), id, size, detail);
    }

    private void plant(float x, float z, int id, float size, int detail) {
        if (skyline) return;
        SceneParts.plant(mesh, x, -.5f, z, size * (detail == 0 && rural ? 1.3f : 1f) * (.8f + .45f * random(id + 2)), id, SceneParts.species(place.style, id), detail);
    }

    /** Carros que andam pelas ruas livres de obstáculos e pela avenida em volta do terreno. */
    private void traffic() {
        float r = inner + AVENUE / 2f;
        for (int i = 0; i < 22; i++) {
            boolean back = i % 2 == 0;
            mesh.home();
            SceneParts.moving(mesh, r + (back ? 2.6f : -2.6f), 0f, back ? 90f : -90f, i * 7 + seed, 45f * i + random(i) * 20f, -r, back ? 0f : 1f);
        }
        if (rural) return;
        int lanes = (int) (ORBIT / BLOCK_Z);
        for (int n = -lanes; n <= lanes; n++) for (int axis = 0; axis < 2; axis++) {
            float at = n * (axis == 0 ? BLOCK_Z : BLOCK_X);
            if (Math.abs(at) > ORBIT) continue;
            // maior trecho reto sem o estádio, sem água e sem morro no caminho
            float best = 0f, from = 0f, start = -ORBIT;
            for (float s = -ORBIT; s <= ORBIT; s += 10f) {
                boolean open = s < ORBIT && (axis == 0 ? free(s, at, 6f) : free(at, s, 6f));
                if (open) continue;
                if (s - start - 10f > best) { best = s - start - 10f; from = start + 10f; }
                start = s;
            }
            if (best < 160f) continue;
            for (int i = 0; i < Math.round(best / 130f); i++) for (int way = -1; way <= 1; way += 2) {
                float lane = at + way * 2.5f, begin = way > 0 ? from : from + best;
                float x = axis == 0 ? begin : lane, z = axis == 0 ? lane : begin, yaw = turn + (axis == 0 ? way > 0 ? 0f : 180f : way > 0 ? -90f : 90f);
                mesh.home();
                SceneParts.moving(mesh, worldX(x, z), worldZ(x, z), yaw, n * 13 + i * 5 + way + axis, best * (i + random(i + n * 3 + way)) / Math.max(1f, best / 130f), best, yaw);
            }
        }
        mesh.home();
    }
}
