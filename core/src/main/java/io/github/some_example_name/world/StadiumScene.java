package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Estádio montado a partir da capacidade. As arquibancadas crescem sempre na mesma ordem (anel inferior,
 * segundo anel, terceiro anel), então ampliar só acrescenta lugares ao que já existia.
 */
public final class StadiumScene extends Scene {
    public static final String PITCH = "GRAMADO", STANDS = "ARQUIBANCADAS", TICKETS = "BILHETERIA";
    static final int FULL_CAPACITY = 100_000;

    /** O que o desenho precisa saber do clube. */
    public static final class Spec {
        public int capacity, projectCapacity, condition = 100, season = 1969, seed;
        /** Avanço da obra de 0 a 1; negativo quando o projeto é só uma prévia. */
        public float progress = -1f;
        /** Dia de jogo visto de dentro: sem entorno nem gente fixa, com placas, túnel e gramado de perto. */
        public boolean matchday;
        /** Clube dono da casa: dele sai a cidade em volta. */
        public String club = "";
        /** Tipo de construção; nulo deixa a cidade do clube decidir. */
        public Architecture type;
        public Color shirt = Color.WHITE, trim = Color.DARK_GRAY;

        /** O estádio de um clube como ele está hoje. */
        public static Spec of(io.github.some_example_name.model.Club club, int season) {
            io.github.some_example_name.utils.ClubColors colors = io.github.some_example_name.utils.ClubColors.of(club);
            Spec spec = new Spec();
            spec.club = club.getName();
            spec.capacity = club.getStadiumCapacity();
            spec.condition = club.getStadiumCondition();
            spec.season = season;
            spec.seed = Math.abs(club.getName().hashCode() % 97);
            spec.shirt = colors.shirt;
            spec.trim = colors.trim;
            return spec;
        }

        /** Cidade sem inverno: ninguém joga de manga comprida em janeiro. */
        public static boolean isWarm(String club, int seed) {
            SceneSurroundings.Style style = SceneSurroundings.Place.of(club, seed).style;
            return style == SceneSurroundings.Style.TROPICAL || style == SceneSurroundings.Style.DESERT;
        }
        String signature() { return capacity + "/" + projectCapacity + "/" + condition + "/" + season + "/" + Math.round(progress * 50f) + "/" + seed + "/" + matchday + "/" + club + "/" + type; }
        @Override public boolean equals(Object other) { return other instanceof Spec && signature().equals(((Spec) other).signature()); }
        @Override public int hashCode() { return signature().hashCode(); }
    }

    // Setores: quatro lados retos e quatro curvas.
    private static final int MAIN = 0, OPPOSITE = 1, RIGHT = 2, LEFT = 3, CORNER = 4, SECTORS = 8;
    private static final float HALF_X = 50f, HALF_Z = 32f, SEAT = .5f;
    private static final int LOWER = 30, MIDDLE = 24, UPPER = 28, SMALLEST = 5;
    private static final float[] START = {10f, 32.4f, 48.6f}, DEPTH = {.85f, .80f, .80f}, BASE = {1.1f, 17.4f, 35.4f};
    private static final float[] RISE = {.30f, .56f, .69f}, GROWTH = {.0095f, .005f, .003f};
    private static final int[] ROWS = {LOWER, MIDDLE, UPPER};

    /** Blocos na ordem em que o estádio cresce: setor, anel, primeira e última fileira. */
    private static final int[][] ORDER = order();
    private static final double SCALE = scale();

    private final Spec spec;
    private final Architecture type;
    /** Perfil das arquibancadas deste estádio: pé, degrau e curvatura de cada anel. */
    private final float[] foot = new float[3], climb = new float[3], curve = new float[3];
    /** Distância a mais entre o campo e a arquibancada (pista de atletismo) e a barriga dos lados nos estádios ovais. */
    private final float gap, bow;
    /** Cobertura única que dá a volta, com a altura e o recuo do ponto mais alto e mais largo. */
    private boolean ringed;
    private float crown, rim;
    /** Fileiras prontas e em projeto de cada anel de cada setor. */
    private final int[][] built = new int[SECTORS][3], planned = new int[SECTORS][3];
    private final boolean[] works = new boolean[SECTORS];

    public StadiumScene(Spec spec) {
        this.spec = spec;
        type = spec.type != null ? spec.type : Architecture.of(spec.club);
        gap = type == Architecture.OLYMPIC ? 9.5f : 0f;
        bow = type == Architecture.COLISEUM ? 8f : type == Architecture.OLYMPIC ? 5f : type == Architecture.CUSHION ? 5f : 0f;
        float steep = type == Architecture.CAULDRON ? 1.32f : type == Architecture.TOWERS ? 1.12f : type == Architecture.OLYMPIC ? .84f : 1f;
        for (int tier = 0; tier < 3; tier++) {
            foot[tier] = BASE[0] + (BASE[tier] - BASE[0]) * steep;
            climb[tier] = RISE[tier] * steep;
            curve[tier] = GROWTH[tier] * steep;
        }
        fill(built, spec.capacity, type.order);
        fill(planned, Math.max(spec.capacity, spec.projectCapacity), type.order);
        // um anel de cima só aparece quando tem fileiras bastantes para ser uma arquibancada
        for (int sector = 0; sector < SECTORS; sector++) for (int tier = 1; tier < 3; tier++) {
            if (built[sector][tier] < SMALLEST) built[sector][tier] = 0;
            if (planned[sector][tier] < SMALLEST) planned[sector][tier] = 0;
        }
        float reach = 0f, top = 0f;
        for (int sector = 0; sector < SECTORS; sector++) {
            for (int tier = 0; tier < 3; tier++) works[sector] |= planned[sector][tier] > built[sector][tier];
            reach = Math.max(reach, outer(planned, sector));
            top = Math.max(top, height(planned, sector));
            crown = Math.max(crown, height(built, sector));
            rim = Math.max(rim, outer(built, sector));
        }
        ringed = spec.season >= type.ringSince;
        for (int sector = 0; sector < SECTORS; sector++) ringed &= highest(built, sector) >= 0 && !works[sector];
        reach += gap + bow + type.skirt;
        if (type == Architecture.QUARRY) reach = Math.max(reach, 54f);
        radius = HALF_X + reach + 57f;
        flood = HALF_X + reach + 6f;
        homeDistance = radius * 2.36f;
        homePitch = 33f + top * .15f;
        homeTarget.set(0f, top * .15f, 12f);
        insideDistance = 62f;
        insidePitch = 9f;
        nearest = 40f;
        if (spec.matchday) {
            matchField();
            float wall = top;
            for (int sector = 0; sector < SECTORS; sector++) wall = Math.min(wall, height(built, sector));
            SceneSurroundings.skyline(this, spec.club, spec.seed, spec.season, HALF_X + reach + 26f, wall);
        } else {
            SceneParts.base(solid, radius);
            surroundings(reach);
            field();
        }
        for (int sector = 0; sector < SECTORS; sector++) stand(sector);
        lights();
        scoreboard();
        landmark();
        cranes();
        if (spec.matchday) return;
        hotspots(reach, top);
        SceneSurroundings.city(this, spec.club, spec.seed, spec.season, radius);
    }

    // ---------------------------------------------------------------- capacidade

    /**
     * Doze escolas de estádio tiradas do mundo real, mais a tigela comum. Cada clube tem a sua desde o primeiro dia:
     * a ordem em que os setores nascem muda o desenho, mas os blocos são os mesmos e a conta de lugares não se altera.
     */
    public enum Architecture {
        /** Tigela retangular com cobertura conforme a época. */
        BOWL(9999, 0f), 
        /** Oval monumental com colunata e anel de cabos, como os grandes estádios sul-americanos dos anos 1950. */
        COLISEUM(1992, 6f),
        /** Quatro tribunas separadas, tijolo e frontões, à inglesa. */
        FOUR_STANDS(9999, 0f, 1),
        /** Torres redondas de rampas e vigas vermelhas gigantes sobre a cobertura, à italiana. */
        TOWERS(1986, 9f),
        /** Pista de atletismo, colunata, pira e torre da maratona. */
        OLYMPIC(1998, 6f),
        /** Um dos gols dá para o paredão de uma pedreira. */
        QUARRY(9999, 0f, 2),
        /** Caldeirão: três lados quase a pino e um prédio de camarotes no quarto. */
        CAULDRON(9999, 0f, 3),
        /** Lonas de cabos presas a mastros altos. */
        TENT(9999, 0f),
        /** Casco de almofadas infláveis que acendem na cor do clube. */
        CUSHION(1996, 8f),
        /** Uma arquibancada enorme atrás de um gol e pilares coloridos nos cantos. */
        WALL(9999, 4f, 4),
        /** Ferradura aberta para a paisagem, com torre e palmeiras. */
        HORSESHOE(9999, 0f, 2),
        /** Caixa com teto retrátil sobre o campo. */
        BOX(1974, 0f),
        /** Arco gigante de um lado ao outro; antes dele, as duas torres brancas da entrada. */
        ARCH(1990, 6f);

        final int ringSince;
        /** Quanto a construção sobra para fora da última fileira. */
        final float skirt;
        final int[][] order;
        Architecture(int ringSince, float skirt) { this(ringSince, skirt, 0); }
        Architecture(int ringSince, float skirt, int growth) { this.ringSince = ringSince; this.skirt = skirt; this.order = order(growth); }

        private static final String[] CITIES = {"Santos", "Rio", "Milano", "Bavaria", "Manchester", "London", "Amsterd", "Madrid", "Barcelona", "Budapest",
            "Lisboa", "Buenos", "Montevideo", "Paris", "Belfast", "Tokyo", "Seoul", "Tehran", "Baghdad", "Tel Aviv", "Mexico", "Cairo", "Shanghai",
            "Sydney", "New York", "Riyadh", "Bangkok", "Bombay", "Marseille", "Jakarta"};
        private static final Architecture[] SCHOOLS = {HORSESHOE, COLISEUM, TOWERS, CUSHION, FOUR_STANDS, ARCH, BOX, TOWERS, BOWL, OLYMPIC,
            WALL, CAULDRON, HORSESHOE, COLISEUM, FOUR_STANDS, OLYMPIC, TENT, OLYMPIC, QUARRY, CAULDRON, QUARRY, COLISEUM, CUSHION,
            ARCH, BOX, TENT, HORSESHOE, FOUR_STANDS, WALL, COLISEUM};

        public static Architecture of(String club) {
            if (club == null || club.isEmpty()) return BOWL;
            for (int i = 0; i < CITIES.length; i++) if (club.contains(CITIES[i])) return SCHOOLS[i];
            return values()[Math.floorMod(club.hashCode() / 97, values().length)];
        }
    }

    /**
     * A ordem de crescimento: 0 todos os lados juntos, 1 os cantos só depois das tribunas, 2 o lado direito por último,
     * 3 a tribuna principal pequena até o fim, 4 primeiro o paredão da esquerda.
     */
    static int[][] order(int growth) {
        if (growth == 0) return order();
        java.util.List<int[]> plain = java.util.Arrays.asList(order()), first = new java.util.ArrayList<>(), last = new java.util.ArrayList<>();
        for (int[] block : plain) {
            boolean later = growth == 1 ? block[0] >= CORNER : growth == 2 ? block[0] == RIGHT || block[0] == CORNER || block[0] == CORNER + 3
                : growth == 3 ? block[0] == MAIN && (block[1] > 0 || block[2] > 0) : block[0] != LEFT;
            (later ? last : first).add(block);
        }
        if (growth != 4) { first.addAll(last); return first.toArray(new int[0][]); }
        // o paredão vai um anel à frente dos outros
        java.util.List<int[]> mixed = new java.util.ArrayList<>();
        mixed.add(first.get(0)); mixed.add(first.get(1));
        for (int i = 0; i < last.size(); i++) {
            if (i == 7) mixed.add(first.get(2));
            if (i == 14) mixed.add(first.get(3));
            mixed.add(last.get(i));
        }
        return mixed.toArray(new int[0][]);
    }

    private static int[][] order() {
        java.util.List<int[]> blocks = new java.util.ArrayList<>();
        for (int row = 0; row < LOWER; row += 15) for (int sector = 0; sector < SECTORS; sector++) blocks.add(new int[]{sector, 0, row, row + 15});
        for (int tier = 1; tier < 3; tier++) for (int sector = 0; sector < SECTORS; sector++) blocks.add(new int[]{sector, tier, 0, ROWS[tier]});
        return blocks.toArray(new int[0][]);
    }

    private static double seats(int sector, int tier, int row) {
        float d = START[tier] + (row + .5f) * DEPTH[tier];
        return (sector < RIGHT ? HALF_X * 2f : sector < CORNER ? HALF_Z * 2f : MathUtils.HALF_PI * d) / SEAT;
    }

    private static double scale() {
        double total = 0d;
        for (int[] block : ORDER) for (int row = block[2]; row < block[3]; row++) total += seats(block[0], block[1], row);
        return FULL_CAPACITY / total;
    }

    private static void fill(int[][] rows, int capacity, int[][] order) {
        double left = Math.min(capacity, FULL_CAPACITY) + 1d;
        for (int[] block : order) for (int row = block[2]; row < block[3]; row++) {
            left -= seats(block[0], block[1], row) * SCALE;
            if (left < 0d) return;
            rows[block[0]][block[1]] = row + 1;
        }
    }

    /** Lugares que o desenho mostra, para conferir com a capacidade do clube. */
    public static int modelledSeats(int capacity) {
        int[][] rows = new int[SECTORS][3];
        fill(rows, capacity, ORDER);
        double total = 0d;
        for (int sector = 0; sector < SECTORS; sector++) for (int tier = 0; tier < 3; tier++)
            for (int row = 0; row < rows[sector][tier]; row++) total += seats(sector, tier, row) * SCALE;
        return (int) Math.round(total);
    }

    /** Quantos anéis já têm alguma arquibancada. */
    public static int tiers(int capacity) {
        int[][] rows = new int[SECTORS][3];
        fill(rows, capacity, ORDER);
        int tiers = 0;
        for (int tier = 0; tier < 3; tier++) for (int sector = 0; sector < SECTORS; sector++) if (rows[sector][tier] > 0) tiers = tier + 1;
        return tiers;
    }

    // ---------------------------------------------------------------- perfil

    private float rowHeight(int tier, int row) { return foot[tier] + climb[tier] * row + curve[tier] * row * (row - 1) / 2f; }
    private static float edge(int tier, int rows) { return START[tier] + rows * DEPTH[tier]; }

    private static int highest(int[][] rows, int sector) {
        for (int tier = 2; tier >= 0; tier--) if (rows[sector][tier] > 0) return tier;
        return -1;
    }

    private static float outer(int[][] rows, int sector) {
        int tier = highest(rows, sector);
        if (tier < 0) return 0f;
        float outer = 0f;
        for (int t = 0; t <= tier; t++) if (rows[sector][t] > 0) outer = Math.max(outer, edge(t, rows[sector][t]));
        return outer + 4.5f;
    }

    private float height(int[][] rows, int sector) {
        int tier = highest(rows, sector);
        return tier < 0 ? 0f : rowHeight(tier, rows[sector][tier]) + 1f;
    }

    /** Ponto do setor: {@code s} de 0 a 1 ao longo dele, {@code d} metros para fora do campo. */
    private void place(int sector, float s, float d, Vector3 out, float y) {
        d += gap;
        if (bow > 0f && sector < CORNER) d += (sector < RIGHT ? bow : bow * .7f) * .5f * (1f + MathUtils.cosDeg(180f * (2f * s - 1f)));
        switch (sector) {
            case MAIN: out.set(HALF_X * (1f - 2f * s), y, -HALF_Z - d); return;
            case OPPOSITE: out.set(HALF_X * (2f * s - 1f), y, HALF_Z + d); return;
            case RIGHT: out.set(HALF_X + d, y, HALF_Z * (1f - 2f * s)); return;
            case LEFT: out.set(-HALF_X - d, y, HALF_Z * (2f * s - 1f)); return;
            default:
                int corner = sector - CORNER; // 0: direita-frente, 1: esquerda-frente, 2: esquerda-fundo, 3: direita-fundo
                float angle = (corner + 1 - s) * 90f;
                out.set((corner == 0 || corner == 3 ? HALF_X : -HALF_X) + MathUtils.cosDeg(angle) * d, y,
                    (corner < 2 ? HALF_Z : -HALF_Z) + MathUtils.sinDeg(angle) * d);
        }
    }

    private int steps(int sector) { return sector < CORNER ? bow > 0f ? 12 : 1 : 9; }
    private static float along(int sector, float d) { return sector < RIGHT ? HALF_X * 2f : sector < CORNER ? HALF_Z * 2f : MathUtils.HALF_PI * d; }

    private final Vector3 a = new Vector3(), b = new Vector3(), c = new Vector3(), e = new Vector3();

    /** Faixa que acompanha o setor, ligando dois pontos do perfil. */
    private void strip(SceneMesh mesh, int sector, float d0, float y0, float d1, float y1, float unit, float v0, float v1) {
        int steps = steps(sector);
        float length = along(sector, Math.max(d0, d1)) / unit;
        for (int i = 0; i < steps; i++) {
            float s = i / (float) steps, t = (i + 1) / (float) steps;
            place(sector, s, d0, a, y0); place(sector, t, d0, b, y0); place(sector, t, d1, c, y1); place(sector, s, d1, e, y1);
            mesh.quad(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, e.x, e.y, e.z, length * s, v0, length * t, v1);
        }
    }

    /** Blocos de cadeiras do setor; entre eles sobem as escadas, sempre na mesma direção. */
    private static int blocks(int sector) { return sector < RIGHT ? 6 : sector < CORNER ? 4 : 3; }
    private static final float AISLE = .62f, CHAIR = .60f;

    /** Um trecho do setor, entre {@code from} e {@code to} (0 a 1), com a textura contada em cadeiras. */
    private void part(SceneMesh mesh, int sector, float from, float to, float d0, float y0, float d1, float y1, float u0, float u1) {
        int steps = sector < CORNER ? bow > 0f ? 2 : 1 : 3;
        for (int i = 0; i < steps; i++) {
            float s = MathUtils.lerp(from, to, i / (float) steps), t = MathUtils.lerp(from, to, (i + 1f) / steps);
            place(sector, s, d0, a, y0); place(sector, t, d0, b, y0); place(sector, t, d1, c, y1); place(sector, s, d1, e, y1);
            mesh.quad(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, e.x, e.y, e.z, MathUtils.lerp(u0, u1, i / (float) steps), 0f, MathUtils.lerp(u0, u1, (i + 1f) / steps), 1f);
        }
    }

    /** Fecha a lateral do setor entre duas distâncias e duas alturas. */
    private void side(SceneMesh mesh, int sector, float s, float d0, float d1, float y0, float y0b, float y1, float y1b) {
        place(sector, s, d0, a, y0); place(sector, s, d1, b, y0b); place(sector, s, d1, c, y1b); place(sector, s, d0, e, y1);
        mesh.quad(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, e.x, e.y, e.z, 0f, 0f, 1f, 1f);
    }

    // ---------------------------------------------------------------- arquibancadas

    private void stand(int sector) {
        SceneMesh mesh = solid.home();
        int top = highest(built, sector);
        if (top < 0) { project(sector); return; }
        boolean closed = works[sector] && spec.progress >= 0f;
        Color seats = seatColor(false), second = seatColor(true);
        for (int tier = 0; tier <= top; tier++) {
            int rows = built[sector][tier];
            if (rows == 0) continue;
            steps(mesh, sector, tier, 0, rows, seats, second, true, closed);
            gangways(mesh, sector, tier, rows);
            if (tier == 0) {
                mesh.paint(SceneParts.WHITE);
                strip(mesh, sector, START[0], 0f, START[0], foot[0] + .9f, 1f, 0f, 1f);
                front(mesh, sector);
            } else {
                // parapeito com as cores do clube e laje por baixo
                float lip = foot[tier] - 1.5f;
                mesh.paint(tier == 1 ? spec.shirt : spec.trim, spec.season >= 2000 ? SceneMesh.LIGHT : SceneMesh.PLAIN, 0f);
                strip(mesh, sector, START[tier] - .1f, lip, START[tier] - .1f, foot[tier] + .9f, 1f, 0f, 1f);
                mesh.paint(tier == 1 ? spec.trim : spec.shirt, SceneMesh.PLAIN, 0f);
                strip(mesh, sector, START[tier] - .16f, lip + .20f, START[tier] - .16f, lip + .62f, 1f, 0f, 1f);
                if (spec.matchday) banners(mesh, sector, START[tier] - .24f, foot[tier] + .75f);
                mesh.paint(SceneParts.DARK_CONCRETE);
                strip(mesh, sector, START[tier], lip, edge(tier, rows), rowHeight(tier, rows) - 2.2f, 1f, 0f, 1f);
            }
        }
        back(mesh, sector, top);
        roof(mesh, sector, top);
        project(sector);
    }

    /** Faixas da torcida penduradas no parapeito: listradas, em dois panos ou lisas, nunca duas iguais lado a lado. */
    private void banners(SceneMesh mesh, int sector, float out, float top) {
        int spots = Math.max(3, Math.round(along(sector, out) / 8.5f));
        for (int i = 0; i < spots; i++) {
            float luck = SceneParts.random(spec.seed * 31 + sector * 57 + i * 7);
            if (luck < .30f) continue;
            float half = (.24f + .16f * SceneParts.random(i * 13 + sector + spec.seed)) / spots, middle = (i + .5f) / spots, tall = 1.3f + .7f * SceneParts.random(i * 5 + spec.seed);
            int kind = (i + sector) % 3, parts = kind == 0 ? 5 : kind == 1 ? 2 : 1;
            for (int k = 0; k < parts; k++) {
                place(sector, middle - half + 2f * half * k / parts, out, a, top);
                place(sector, middle - half + 2f * half * (k + 1f) / parts, out, b, top);
                mesh.paint((k + i) % 2 == 0 ? spec.trim : spec.shirt, SceneMesh.CLOTH, 0f);
                mesh.quad(a.x, top - tall, a.z, b.x, top - tall, b.z, b.x, top, b.z, a.x, top, a.z, 0f, 0f, 1f, 1f);
            }
        }
    }

    private static final Color STAIR = Color.valueOf("D3CEBF"), RAIL = Color.valueOf("C9CED0"), DARK = Color.valueOf("14181A");

    /** Corrimões das escadas e as bocas por onde o público entra na arquibancada. */
    private void gangways(SceneMesh mesh, int sector, int tier, int rows) {
        int blocks = blocks(sector);
        for (int block = 0; block < blocks; block++) {
            if (block > 0) {
                float s = block / (float) blocks;
                mesh.paint(RAIL);
                for (int row = 2; row + 5 < rows; row += 7) {
                    place(sector, s, START[tier] + row * DEPTH[tier], a, rowHeight(tier, row) + 1f);
                    place(sector, s, START[tier] + (row + 5) * DEPTH[tier], b, rowHeight(tier, row + 5) + 1f);
                    mesh.beam(a.x, a.y, a.z, b.x, b.y, b.z, .07f).beam(a.x, a.y - 1f, a.z, a.x, a.y, a.z, .07f).beam(b.x, b.y - 1f, b.z, b.x, b.y, b.z, .07f);
                }
            }
            int row = tier == 0 ? 13 : 7;
            if (rows < row + 7 || (block + sector) % 2 != 0) continue;
            float s = (block + .5f) / blocks, d = START[tier] + row * DEPTH[tier], y = rowHeight(tier, row);
            place(sector, s, d + 1.3f, a, y); place(sector, s, d, b, y);
            float yaw = MathUtils.atan2(b.x - a.x, b.z - a.z) * MathUtils.radiansToDegrees;
            mesh.at(a.x, a.y, a.z, yaw).paint(SceneParts.CONCRETE).box(0f, -1f, 0f, 3.6f, 3.7f, 2.6f);
            mesh.paint(DARK).box(0f, 0f, 1.31f, 2.5f, 2.2f, .06f);
            mesh.paint(spec.trim).box(0f, 2.28f, 1.34f, 2.7f, .34f, .08f);
            mesh.paint(RAIL).box(-1.75f, 2.7f, 0f, .06f, .9f, 2.6f).box(1.75f, 2.7f, 0f, .06f, .9f, 2.6f);
            mesh.home();
        }
    }

    /** Beira do campo: alambrado até os anos 1980, guarda-corpo depois, e as faixas penduradas pela torcida. */
    private void front(SceneMesh mesh, int sector) {
        float d = START[0] - .25f;
        if (spec.season < 1990) {
            mesh.paint(SceneParts.STEEL, SceneMesh.NET, 1f);
            strip(mesh, sector, d, foot[0] - .2f, d, foot[0] + 2.5f, 1f, 0f, 2.7f);
            mesh.paint(SceneParts.STEEL);
            int posts = Math.round(along(sector, d) / 4f);
            for (int i = 0; i <= posts; i++) { place(sector, i / (float) posts, d, a, 0f); mesh.box(a.x, 0f, a.z, .09f, foot[0] + 2.6f, .09f); }
        } else {
            mesh.paint(RAIL);
            strip(mesh, sector, START[0] - .02f, foot[0] + 1.25f, START[0] - .02f, foot[0] + 1.33f, 1f, 0f, 1f);
        }
        int cloths = sector < CORNER ? 7 : 3;
        for (int i = 0; i < cloths; i++) {
            int one = i * 7 + sector * 31 + spec.seed;
            if (SceneParts.random(one) < .30f) continue;
            float s = (i + .5f) / cloths, wide = (2.4f + SceneParts.random(one + 1) * 4f) / along(sector, d), tall = .75f + .25f * SceneParts.random(one + 4);
            boolean flip = SceneParts.random(one + 2) > .5f;
            mesh.paint(flip ? spec.shirt : spec.trim, SceneMesh.CLOTH, 0f);
            place(sector, s - wide / 2f, d - .06f, a, 0f); place(sector, s + wide / 2f, d - .06f, b, 0f);
            hang(mesh, .95f, .95f - tall, 0f, 1f);
            mesh.paint(flip ? spec.trim : spec.shirt, SceneMesh.CLOTH, 0f);
            place(sector, s - wide / 2f, d - .08f, a, 0f); place(sector, s + wide / 2f, d - .08f, b, 0f);
            hang(mesh, .95f - tall * .36f, .95f - tall * .64f, .06f, .94f);
        }
    }

    /** Pano esticado entre os pontos {@code a} e {@code b}. */
    private void hang(SceneMesh mesh, float top, float bottom, float from, float to) {
        float x0 = MathUtils.lerp(a.x, b.x, from), z0 = MathUtils.lerp(a.z, b.z, from), x1 = MathUtils.lerp(a.x, b.x, to), z1 = MathUtils.lerp(a.z, b.z, to), y = foot[0] - .1f;
        mesh.quad(x0, y + bottom, z0, x1, y + bottom, z1, x1, y + top, z1, x0, y + top, z0, 0f, 0f, 1f, 1f);
    }

    private Color seatColor(boolean second) {
        Color color = (second ? spec.trim : spec.shirt).cpy();
        return color.lerp(SceneParts.CONCRETE, spec.season < 1980 ? .34f : .12f);
    }

    private void steps(SceneMesh mesh, int sector, int tier, int from, int to, Color seats, Color second, boolean finished, boolean closed) {
        Color empty = seats.cpy(), other = second.cpy();
        empty.a = other.a = closed ? 0f : 1f;
        for (int row = from; row < to; row++) {
            float d = START[tier] + row * DEPTH[tier], y = rowHeight(tier, row), up = rowHeight(tier, row + 1);
            boolean striped = row % 10 >= 8;
            Color tone = (striped ? second : seats).cpy().lerp(SceneParts.CONCRETE, finished ? .55f : 1f);
            mesh.paint(closed && finished ? tone.lerp(SceneParts.DARK_CONCRETE, .5f) : tone);
            strip(mesh, sector, d, y, d + DEPTH[tier], y, 1f, 0f, 1f);
            strip(mesh, sector, d + DEPTH[tier], y, d + DEPTH[tier], up, 1f, 0f, 1f);
            if (finished) {
                mesh.paint(striped ? other : empty, SceneMesh.CROWD, row + tier * 40 + sector * 131);
                float length = along(sector, d), margin = AISLE / length;
                int blocks = blocks(sector);
                for (int block = 0; block < blocks; block++) {
                    float s = block / (float) blocks + margin, t = (block + 1f) / blocks - margin;
                    part(mesh, sector, s, t, d + .5f, y, d + .5f, y + 1.35f, block * 200f, block * 200f + Math.max(1, Math.round((t - s) * length / CHAIR)));
                }
                if (spec.matchday && (sector == 2 || sector == 3) && !closed && row % 5 == 3 && row < 26) for (int block = 0; block < blocks; block++) {
                    int one = sector * 97 + tier * 41 + row * 13 + block * 7;
                    if (SceneParts.random(one) > .42f) continue;
                    place(sector, (block + .2f + .6f * SceneParts.random(one + 1)) / blocks, d + .5f, a, y);
                    poles.add(new Vector3(a));
                }
                // meio degrau das escadas, mais claro que o cimento
                mesh.paint(STAIR);
                for (int block = 0; block <= blocks; block++) {
                    float s = Math.max(0f, block / (float) blocks - margin), t = Math.min(1f, block / (float) blocks + margin), half = y + (up - y) / 2f;
                    part(mesh, sector, s, t, d + DEPTH[tier] * .5f, y, d + DEPTH[tier] * .5f, half, 0f, 1f);
                    part(mesh, sector, s, t, d + DEPTH[tier] * .5f, half, d + DEPTH[tier], half, 0f, 1f);
                }
            }
            mesh.paint(SceneParts.CONCRETE);
            float floor = tier == 0 ? 0f : foot[tier] - 1.5f + (rowHeight(tier, row) - foot[tier]) * .96f;
            for (int s = 0; s < 2; s++) side(mesh, sector, s, d, d + DEPTH[tier], floor, floor, y, y);
        }
    }

    /** Galeria entre os anéis, corredor de cima e fachada. */
    private void back(SceneMesh mesh, int sector, int top) {
        float out = outer(built, sector), peak = height(built, sector), last = edge(top, built[sector][top]);
        float crest = rowHeight(top, built[sector][top]);
        for (int tier = 0; tier < top; tier++) {
            float d = edge(tier, built[sector][tier]), y = rowHeight(tier, built[sector][tier]);
            float ceiling = foot[tier + 1] - 1.5f + Math.max(0f, d - START[tier + 1]) / DEPTH[tier + 1] * climb[tier + 1];
            mesh.paint(SceneParts.DARK_CONCRETE, SceneMesh.WINDOWS, 3f);
            strip(mesh, sector, d, y, d, ceiling, 1f, 0f, ceiling - y);
        }
        mesh.paint(SceneParts.DARK_CONCRETE);
        strip(mesh, sector, last, crest, out, crest, 1f, 0f, 1f);
        int style = facade();
        Color wall = style == 2 || style == 5 ? SceneParts.WHITE : style == 3 ? Color.valueOf("96523C") : style == 4 ? Color.valueOf("BDB8AC")
            : spec.seed % 3 == 0 ? Color.valueOf("B9A58A") : spec.seed % 3 == 1 ? Color.valueOf("CFC9BA") : Color.valueOf("B57A5C");
        mesh.paint(wall, SceneMesh.FACADE, style);
        if (type == Architecture.CUSHION && style == 5) for (int i = 0; i < SHELL.length - 1; i++) // casco bojudo
            strip(mesh, sector, out + SHELL[i][0], peak * SHELL[i][1], out + SHELL[i + 1][0], peak * SHELL[i + 1][1], 1f, peak * SHELL[i][1], peak * SHELL[i + 1][1]);
        else strip(mesh, sector, out, 0f, out, peak, 1f, 0f, peak);
        if (!spec.matchday) dress(mesh, sector, out, peak);
        if (!spec.matchday) outside(mesh, sector, out, peak, style, wall);
        mesh.paint(spec.shirt);
        strip(mesh, sector, out + .15f, peak - 1.4f, out + .15f, peak + .5f, 1f, 0f, 1f);
        // laterais atrás da arquibancada
        mesh.paint(SceneParts.CONCRETE);
        float inner = edge(0, built[sector][0]);
        for (int s = 0; s < 2; s++) {
            if (top == 0) side(mesh, sector, s, inner, out, 0f, 0f, crest, crest);
            else {
                float slab = foot[top] - 1.5f + (crest - foot[top]) * .96f;
                side(mesh, sector, s, inner, last, 0f, 0f, foot[1] + (inner - START[1]) * .7f, slab);
                side(mesh, sector, s, last, out, 0f, 0f, crest, crest);
            }
        }
    }

    private static final float[][] SHELL = {{1f, 0f}, {4.6f, .16f}, {6.8f, .40f}, {6.6f, .66f}, {4.4f, .88f}, {.4f, 1f}};

    /** O que cada escola põe por cima da parede: colunatas, lâminas de concreto, faixas pintadas. */
    private void dress(SceneMesh mesh, int sector, float out, float peak) {
        if (type == Architecture.COLISEUM || type == Architecture.OLYMPIC || type == Architecture.ARCH && spec.season < 1990) {
            float high = Math.max(6f, peak * .80f);
            int columns = Math.max(3, Math.round(along(sector, out) / 6.5f));
            mesh.paint(Color.valueOf("D9D3C2"));
            for (int i = 0; i < columns; i++) { place(sector, (i + .5f) / columns, out + 4.6f, a, 0f); mesh.cone(a.x, 0f, a.z, .85f, .70f, high, 8); }
            strip(mesh, sector, out + 5.6f, high, out + 5.6f, high + 1.8f, 1f, 0f, 1f);
            strip(mesh, sector, out, high + 1.8f, out + 5.6f, high + 1.8f, 1f, 0f, 1f);
            strip(mesh, sector, out, high, out + 5.6f, high, 1f, 0f, 1f);
        } else if (type == Architecture.TOWERS) {
            for (float y = 4.4f; y + 1f < peak; y += 3.4f) { // lâminas das rampas, subindo em volta
                mesh.paint(SceneParts.CONCRETE);
                strip(mesh, sector, out + 2.6f, y, out + 2.6f, y + 1.5f, 1f, 0f, 1f);
                strip(mesh, sector, out, y + 1.5f, out + 2.6f, y + 1.5f, 1f, 0f, 1f);
                strip(mesh, sector, out, y, out + 2.6f, y, 1f, 0f, 1f);
            }
        } else if (type == Architecture.CAULDRON) {
            for (int i = 0; i < 4; i++) {
                mesh.paint(i % 2 == 0 ? spec.shirt : spec.trim);
                strip(mesh, sector, out + .12f, peak * (.20f + i * .19f), out + .12f, peak * (.20f + (i + 1) * .19f), 1f, 0f, 1f);
            }
        }
    }

    /** 0 arcos, 1 vidro, 2 malha de losangos, 3 tijolo com pilastras, 4 concreto aparente, 5 almofadas translúcidas. */
    private int facade() {
        switch (type) {
            case COLISEUM: return 0;
            case FOUR_STANDS: return 3;
            case TOWERS: case CAULDRON: case QUARRY: return 4;
            case OLYMPIC: return spec.season < 2000 ? 4 : 2;
            case CUSHION: return spec.season < 2000 ? 4 : 5;
            case BOX: return spec.season < 1974 ? 4 : 1;
            case ARCH: return spec.season < 1990 ? 0 : 1;
            case WALL: return spec.season < 1990 ? 4 : 1;
            case TENT: return 1;
            default: break;
        }
        int one = spec.seed % 3;
        if (spec.season < 1985) return one == 0 ? 4 : one == 1 ? 0 : 3;
        if (spec.season < 2005) return one == 0 ? 4 : one == 1 ? 1 : 3;
        return one == 0 ? 5 : one == 1 ? 2 : 1;
    }

    /** Pilares, portões e torres de rampa que quebram a parede lisa. */
    private void outside(SceneMesh mesh, int sector, float out, float peak, int style, Color wall) {
        int bays = Math.max(2, Math.round(along(sector, out) / (style == 4 ? 6f : 12f)));
        if (style != 2 && style != 5 && type != Architecture.TOWERS) for (int i = 0; i <= bays; i++) {
            place(sector, i / (float) bays, out + .5f, a, 0f); place(sector, i / (float) bays, out + 3f, b, 0f);
            mesh.at(a.x, 0f, a.z, MathUtils.atan2(b.x - a.x, b.z - a.z) * MathUtils.radiansToDegrees).paint(wall.cpy().mul(1.08f, 1.08f, 1.08f, 1f));
            if (style == 4) mesh.quad(-.3f, 0f, 2.6f, .3f, 0f, 2.6f, .3f, peak, .1f, -.3f, peak, .1f, 0f, 0f, 1f, 1f)
                .quad(.3f, 0f, 2.6f, .3f, 0f, -.4f, .3f, peak, -.4f, .3f, peak, .1f, 0f, 0f, 1f, 1f).quad(-.3f, 0f, -.4f, -.3f, 0f, 2.6f, -.3f, peak, .1f, -.3f, peak, -.4f, 0f, 0f, 1f, 1f);
            else mesh.box(0f, 0f, 0f, .9f, peak - 1.2f, 1f);
        }
        mesh.home();
        // portões numerados com marquise e catracas
        int gates = sector < CORNER ? 4 : 2;
        for (int i = 0; i < gates; i++) {
            place(sector, (i + .5f) / gates, out + .1f, a, 0f); place(sector, (i + .5f) / gates, out + 3f, b, 0f);
            mesh.at(a.x, 0f, a.z, MathUtils.atan2(b.x - a.x, b.z - a.z) * MathUtils.radiansToDegrees);
            mesh.paint(DARK).box(0f, 0f, .5f, 6.4f, 3.4f, 1f).paint(spec.shirt).box(0f, 3.5f, 1.7f, 8f, .5f, 3.4f).paint(spec.trim).box(0f, 4f, 3.2f, 8f, 1.1f, .3f);
            mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).box(0f, 3.38f, 1.6f, 6f, .1f, .4f);
            mesh.paint(SceneParts.STEEL);
            for (int k = -2; k <= 2; k++) mesh.box(k * 1.5f, 0f, 1.4f, .16f, 1.1f, 1.6f);
        }
        mesh.home();
        if (ramps() && sector >= CORNER) {
            place(sector, .5f, out + 3.4f, a, 0f);
            mesh.paint(style == 3 ? wall : SceneParts.CONCRETE).cone(a.x, 0f, a.z, 6.4f, 6.4f, peak + 1.6f, 20);
            mesh.paint(DARK);
            for (float y = 3.4f; y + 1.6f < peak; y += 4.2f) mesh.cone(a.x, y, a.z, 6.46f, 6.46f, 1.5f, 20);
            mesh.paint(spec.shirt).cone(a.x, peak + 1.6f, a.z, 6.7f, 6.7f, 1f, 20);
        }
    }

    /** Torres redondas de acesso nos cantos dos estádios grandes de algumas cidades. */
    private boolean ramps() { return type == Architecture.TOWERS || (type == Architecture.BOWL || type == Architecture.WALL) && spec.capacity >= 45_000 && spec.seed % 4 < 2 && spec.season >= 1966; }

    /** Cobertura: primeiro a tribuna principal; as outras acompanham o tamanho e a época. */
    private boolean covered(int[][] rows, int sector) {
        if (highest(rows, sector) < 0 || works[sector]) return false;
        if (rows == built && ringed) return true;
        if (type == Architecture.CAULDRON && sector == MAIN && palcos()) return false;
        if (type == Architecture.FOUR_STANDS && sector < CORNER) return sector < RIGHT || spec.season >= 1974 || spec.capacity >= 30_000;
        if (type == Architecture.WALL && sector == LEFT) return spec.season >= 1974;
        if (sector == MAIN) return true;
        int capacity = spec.capacity;
        if (sector == OPPOSITE) return capacity >= 38_000 || spec.season >= 1980;
        if (sector < CORNER) return capacity >= 55_000 && spec.season >= 1975 || spec.season >= 1990;
        return capacity >= 55_000 && spec.season >= 1990 || spec.season >= 2002;
    }

    private void roof(SceneMesh mesh, int sector, int top) {
        if (!covered(built, sector)) return;
        if (ringed) { ring(mesh, sector); return; }
        float out = outer(built, sector), back = height(built, sector) + 6.5f;
        float inner = Math.max(START[top] + 2f, edge(top, built[sector][top]) - (top == 0 ? 17f : 21f)), front = back + 2.6f;
        boolean modern = spec.season >= 2000;
        int style = canopy(sector);
        if (style == 1) { pediment(mesh, sector, inner, out, back); return; }
        if (style == 3) { membrane(mesh, sector, inner, out, back); return; }
        if (style == 2) arch(mesh, sector, inner, out, front, modern);
        mesh.paint(modern ? Color.valueOf("E9EEF0") : spec.season >= 1985 ? Color.valueOf("D5D9D8") : Color.valueOf("9DA29C"), SceneMesh.ROOF, modern ? 1f : 0f);
        strip(mesh, sector, inner, front, out + 1.5f, back, 1f, 0f, 1f);
        strip(mesh, sector, inner, front - .8f, out + 1.5f, back - .8f, 1f, 0f, 1f);
        mesh.paint(modern ? spec.trim : spec.shirt, modern ? SceneMesh.LIGHT : SceneMesh.PLAIN, 0f);
        strip(mesh, sector, inner - .05f, front - 1.3f, inner - .05f, front + .4f, 1f, 0f, 1f);
        strip(mesh, sector, out + 1.55f, back - 1.2f, out + 1.55f, back + .3f, 1f, 0f, 1f);
        mesh.paint(SceneParts.STEEL);
        int frames = Math.max(3, Math.round(along(sector, out) / 13f));
        for (int i = 0; i <= frames; i++) {
            float s = i / (float) frames;
            place(sector, s, out - .6f, a, height(built, sector) - 1f);
            place(sector, s, out - .6f, b, back + 5f);
            place(sector, s, inner + 1.5f, c, front + .2f);
            mesh.beam(a.x, a.y, a.z, b.x, b.y, b.z, .7f).beam(b.x, b.y, b.z, c.x, c.y, c.z, .42f);
            if (spec.season >= 1985 && i < frames) {
                place(sector, s + .5f / frames, inner + .4f, a, front + .6f);
                mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).box(a.x, a.y, a.z, 1.8f, .9f, 1.8f).paint(SceneParts.STEEL);
                lamps.add(new Vector3(a.x, a.y + .6f, a.z));
            }
        }
    }

    /** 0 balanço com mastros, 1 duas águas com frontão, 2 grande arco de aço, 3 lona tensionada. */
    private int canopy(int sector) {
        int one = spec.seed % 5;
        if (type == Architecture.TENT) return 3;
        if (type == Architecture.FOUR_STANDS) return sector < CORNER && (spec.season < 1992 || sector == MAIN) ? 1 : 0;
        if (type == Architecture.CUSHION && spec.season >= 1970) return 3;
        if (type != Architecture.BOWL) return 0;
        if (spec.season < 1978) return sector < CORNER && one % 2 == 0 ? 1 : 0;
        if (spec.season >= 1998 && one > 2) return 3;
        return sector < RIGHT && one % 2 == 1 ? 2 : 0;
    }

    /** Tribuna antiga: telhado inclinado sobre colunas e um frontão com o escudo no meio. */
    private void pediment(SceneMesh mesh, int sector, float inner, float out, float back) {
        float ridge = MathUtils.lerp(inner, out, .52f), top = back + 5f, eaves = back - .6f, length = along(sector, out);
        Color tile = Color.valueOf(spec.seed % 2 == 0 ? "6E3B30" : "56615F");
        mesh.paint(tile, SceneMesh.ROOF, 0f);
        strip(mesh, sector, inner, eaves, ridge, top, 1f, 0f, 1f);
        strip(mesh, sector, ridge, top, out + 1.5f, eaves, 1f, 0f, 1f);
        mesh.paint(SceneParts.DARK_CONCRETE);
        strip(mesh, sector, inner, eaves - .35f, out + 1.5f, eaves - .35f, 1f, 0f, 1f);
        mesh.paint(spec.shirt); strip(mesh, sector, inner - .06f, eaves - 1.2f, inner - .06f, eaves + .1f, 1f, 0f, 1f);
        mesh.paint(spec.trim); strip(mesh, sector, inner - .10f, eaves - .75f, inner - .10f, eaves - .45f, 1f, 0f, 1f);
        for (int s = 0; s < 2; s++) { mesh.paint(tile); side(mesh, sector, s, inner, ridge, eaves - .3f, eaves - .3f, eaves, top); side(mesh, sector, s, ridge, out + 1.5f, eaves - .3f, eaves - .3f, top, eaves); }
        int posts = Math.max(3, Math.round(length / 9f));
        for (int i = 0; i <= posts; i++) {
            place(sector, i / (float) posts, inner + 1.2f, a, 0f);
            int tier = highest(built, sector), row = Math.max(0, Math.round((inner + 1.2f - START[tier]) / DEPTH[tier]));
            float foot = rowHeight(tier, row);
            mesh.paint(SceneParts.WHITE).box(a.x, foot, a.z, .30f, eaves - foot, .30f);
        }
        place(sector, .5f, inner - .15f, a, 0f); place(sector, .5f, out, b, 0f);
        mesh.at(a.x, 0f, a.z, MathUtils.atan2(a.x - b.x, a.z - b.z) * MathUtils.radiansToDegrees);
        mesh.paint(SceneParts.WHITE).quad(-7.5f, eaves - .2f, 0f, 7.5f, eaves - .2f, 0f, 0f, top + 1.6f, 0f, 0f, top + 1.6f, 0f, 0f, 0f, 1f, 1f);
        mesh.paint(tile).quad(-8f, eaves - .3f, .3f, 0f, top + 2f, .3f, 0f, top + 1.2f, -9f, -8f, eaves, -9f, 0f, 0f, 1f, 1f).quad(0f, top + 2f, .3f, 8f, eaves - .3f, .3f, 8f, eaves, -9f, 0f, top + 1.2f, -9f, 0f, 0f, 1f, 1f);
        mesh.paint(spec.shirt).cone(0f, eaves + 1.9f, .02f, .1f, .1f, .1f, 4);
        if (!spec.matchday) mesh.paint(Color.WHITE, SceneMesh.CREST, .3f).quad(-1.9f, eaves + .3f, .12f, 1.9f, eaves + .3f, .12f, 1.9f, eaves + 4.1f, .12f, -1.9f, eaves + 4.1f, .12f, -1f, -1f, 1f, 1f);
        mesh.paint(SceneParts.WHITE).box(0f, top + 1.6f, 0f, .16f, 6f, .16f).paint(spec.shirt).quad(.1f, top + 5.4f, 0f, 3.4f, top + 5.2f, .4f, 3.4f, top + 7.2f, .4f, .1f, top + 7.4f, 0f, 0f, 0f, 1f, 1f);
        mesh.home();
    }

    /** Lona presa a mastros: cada vão sobe até uma ponta. */
    private void membrane(SceneMesh mesh, int sector, float inner, float out, float back) {
        boolean tent = type == Architecture.TENT || type == Architecture.CUSHION;
        int bays = Math.max(2, Math.round(along(sector, out) / (tent ? 24f : 15f))), folds = tent ? 8 : 4;
        float front = back + 1.6f, peak = tent ? 10f : 4.6f;
        for (int bay = 0; bay < bays; bay++) for (int i = 0; i < folds; i++) {
            float s = (bay + i / (float) folds) / bays, t = (bay + (i + 1f) / folds) / bays;
            float up = peak * (float) Math.pow(1f - Math.abs(i / (float) folds * 2f - 1f), 1.5f), next = peak * (float) Math.pow(1f - Math.abs((i + 1f) / folds * 2f - 1f), 1.5f);
            mesh.paint(Color.valueOf("F1F1EC"), SceneMesh.ROOF, 1f);
            float middle = MathUtils.lerp(inner, out, .55f);
            place(sector, s, inner, a, front + up * .25f); place(sector, t, inner, b, front + next * .25f); place(sector, t, middle, c, front + next); place(sector, s, middle, e, front + up);
            mesh.quad(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, e.x, e.y, e.z, 1f, 0f, 1f, 1f);
            place(sector, s, out + 2f, a, back - .6f + up * .2f); place(sector, t, out + 2f, b, back - .6f + next * .2f);
            mesh.quad(e.x, e.y, e.z, c.x, c.y, c.z, b.x, b.y, b.z, a.x, a.y, a.z, 1f, 0f, 1f, 1f);
        }
        mesh.paint(spec.trim, SceneMesh.LIGHT, 0f);
        strip(mesh, sector, inner - .05f, front - .7f, inner - .05f, front + .2f, 1f, 0f, 1f);
        for (int bay = 0; bay <= bays; bay++) {
            float s = bay / (float) bays;
            place(sector, s, out + .5f, a, 0f); place(sector, s, MathUtils.lerp(inner, out, .5f), b, back + (tent ? 24f : 11f)); place(sector, s, inner + .5f, c, front);
            mesh.paint(SceneParts.WHITE).beam(a.x, height(built, sector) - 2f, a.z, b.x, b.y, b.z, .55f).beam(b.x, b.y, b.z, c.x, c.y, c.z, .16f);
            if (bay == bays) break;
            place(sector, s + .5f / bays, inner + .5f, a, front + .2f);
            mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).box(a.x, a.y, a.z, 1.8f, .6f, 1.8f);
            lamps.add(new Vector3(a.x, a.y + .4f, a.z));
        }
    }

    /** Arco de treliça que segura a cobertura de ponta a ponta. */
    private void arch(SceneMesh mesh, int sector, float inner, float out, float front, boolean modern) {
        int steps = 18;
        float d = MathUtils.lerp(inner, out, .22f), rise = 15f;
        mesh.paint(modern ? SceneParts.WHITE : spec.shirt);
        for (int i = 0; i < steps; i++) {
            float s = i / (float) steps, t = (i + 1f) / steps;
            float y0 = front - 1f + rise * (1f - (2f * s - 1f) * (2f * s - 1f)), y1 = front - 1f + rise * (1f - (2f * t - 1f) * (2f * t - 1f));
            place(sector, s, d, a, y0); place(sector, t, d, b, y1); place(sector, s, d + 2.2f, c, y0); place(sector, t, d + 2.2f, e, y1);
            mesh.beam(a.x, a.y, a.z, b.x, b.y, b.z, .55f).beam(c.x, c.y, c.z, e.x, e.y, e.z, .55f).beam(a.x, a.y, a.z, e.x, e.y, e.z, .26f);
            mesh.beam(a.x, a.y + 1.8f, a.z, b.x, b.y + 1.8f, b.z, .4f).beam(a.x, a.y, a.z, b.x, b.y + 1.8f, b.z, .22f);
            if (i > 0 && i % 2 == 0) mesh.beam(a.x, a.y, a.z, a.x, front, a.z, .14f);
        }
    }

    /** O prédio de camarotes do caldeirão fica de pé enquanto a tribuna principal não cresce. */
    private boolean palcos() { return highest(planned, MAIN) <= 0 && planned[MAIN][0] <= LOWER / 2; }

    /** Cobertura que dá a volta inteira no estádio, na mesma altura. */
    private void ring(SceneMesh mesh, int sector) {
        boolean cables = type == Architecture.COLISEUM || type == Architecture.OLYMPIC, box = type == Architecture.BOX, cushion = type == Architecture.CUSHION;
        float inner = Math.max(START[0] + 5f, rim - (box ? 34f : 27f)), back = crown + 6f, front = cables ? back + 1.4f : back + 2.2f, edge = rim + (cushion ? 3f : 2f);
        int bays = Math.max(3, Math.round(along(sector, rim) / (cables ? 11f : 14f)));
        // parede que fecha o vão até a cobertura, para lados de alturas diferentes
        mesh.paint(SceneParts.DARK_CONCRETE, SceneMesh.WINDOWS, 5f);
        float own = height(built, sector), out = outer(built, sector);
        if (box) { mesh.paint(Color.valueOf("C9D2D6"), SceneMesh.FACADE, 1f); strip(mesh, sector, rim + 1f, own - 1f, rim + 1f, back + 3.4f, 1f, 0f, back - own + 4f); }
        for (int i = 0; i < bays; i++) {
            float s = i / (float) bays, t = (i + 1f) / bays;
            mesh.paint(cushion ? i % 2 == 0 ? Color.valueOf("F4F5F3") : spec.shirt.cpy().lerp(Color.WHITE, .72f) : cables ? Color.valueOf("EFEFE8") : Color.valueOf("DDE1E2"), cushion ? SceneMesh.LIGHT : SceneMesh.ROOF, cushion ? 0f : 1f);
            float puff = cushion ? 1.6f : 0f, middle = (inner + edge) / 2f;
            part(mesh, sector, s, t, inner, front, middle, (front + back) / 2f + puff, 0f, 1f);
            part(mesh, sector, s, t, middle, (front + back) / 2f + puff, edge, back, 0f, 1f);
            place(sector, s, out - .4f, a, own - 1f);
            place(sector, s, rim - .4f, b, back);
            mesh.paint(SceneParts.STEEL).beam(a.x, a.y, a.z, b.x, b.y, b.z, .55f);
            if (cables) { // raios de aço entre o anel de fora e o de dentro
                place(sector, s, edge, a, back + 5.5f); place(sector, s, inner, b, front + .8f); place(sector, s, edge, c, back - .5f);
                mesh.paint(SceneParts.WHITE).beam(c.x, c.y, c.z, a.x, a.y, a.z, .60f).beam(a.x, a.y, a.z, b.x, b.y, b.z, .16f).beam(c.x, c.y, c.z, b.x, b.y - .9f, b.z, .20f);
            }
            place(sector, (s + t) / 2f, inner + .6f, a, front + .3f);
            mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).box(a.x, a.y, a.z, 1.8f, .7f, 1.8f);
            lamps.add(new Vector3(a.x, a.y + .5f, a.z));
        }
        float thick = box ? 3.4f : 1.2f;
        mesh.paint(SceneParts.STEEL);
        strip(mesh, sector, inner, front - thick, edge, back - thick, 1f, 0f, 1f);
        mesh.paint(cables || cushion ? SceneParts.WHITE : spec.trim, spec.season >= 2000 ? SceneMesh.LIGHT : SceneMesh.PLAIN, 0f);
        strip(mesh, sector, inner - .05f, front - thick, inner - .05f, front + .5f, 1f, 0f, 1f);
        mesh.paint(cushion || box ? spec.shirt : SceneParts.WHITE);
        strip(mesh, sector, edge, back - thick, edge, back + .5f, 1f, 0f, 1f);
        if (cables) strip(mesh, sector, edge, back + 4.8f, edge, back + 6f, 1f, 0f, 1f);
    }

    /** A peça que faz reconhecer o estádio de longe. */
    private void landmark() {
        SceneMesh mesh = solid.home();
        switch (type) {
            case TOWERS: beams(mesh); break;
            case QUARRY: cliff(mesh); break;
            case CAULDRON: if (palcos()) suites(mesh); break;
            case WALL: pylons(mesh); break;
            case HORSESHOE: openEnd(mesh); break;
            case OLYMPIC: marathon(mesh); break;
            case BOX: if (ringed) panels(mesh); break;
            case ARCH: if (ringed) giantArch(mesh); else if (!spec.matchday) twinTowers(mesh); break;
            default: break;
        }
        mesh.home();
    }

    /** Vigas gigantes cruzadas por cima da cobertura, apoiadas nas torres dos cantos. */
    private void beams(SceneMesh mesh) {
        if (!ringed) return;
        float y = crown + 11f, dx = HALF_X + rim * .30f, dz = HALF_Z + rim * .30f, far = 9f;
        Color red = Color.valueOf("B23A2C");
        mesh.paint(red);
        for (int s = -1; s <= 1; s += 2) {
            mesh.box(0f, y, s * dz, (HALF_X + rim + far) * 2f, 4.6f, 3.4f);
            mesh.box(s * dx, y - 1.4f, 0f, 3.4f, 4.6f, (HALF_Z + rim + far) * 2f);
            for (int i = -8; i <= 8; i++) mesh.paint(red.cpy().mul(.72f, .72f, .72f, 1f)).box(i * (HALF_X + rim) / 8f, y + .7f, s * dz, .7f, 3.2f, 3.6f);
            mesh.paint(red);
            for (int t = -1; t <= 1; t += 2) { // onde as vigas descem sobre as torres
                place(s > 0 ? t > 0 ? CORNER : CORNER + 1 : t > 0 ? CORNER + 3 : CORNER + 2, .5f, outer(built, CORNER) + 3.4f, a, 0f);
                mesh.paint(SceneParts.CONCRETE).cone(a.x, 0f, a.z, 5.2f, 5.2f, y - 1f, 18).paint(red).cone(a.x, y - 1f, a.z, 5.4f, 5.4f, 1.2f, 18);
            }
        }
    }

    /** Paredão de granito cortado onde ficaria a arquibancada da direita. */
    private void cliff(SceneMesh mesh) {
        if (highest(planned, RIGHT) >= 0) return;
        int across = 26, up = 7;
        float half = 66f;
        float[][][] at = new float[across + 1][up + 2][];
        for (int i = 0; i <= across; i++) for (int k = 0; k <= up + 1; k++) {
            float z = -half + 2f * half * i / across, ends = 1f - (float) Math.pow(Math.abs(z) / half, 4f), rough = SceneParts.random(i * 13 + k * 71 + spec.seed);
            float high = k > up ? 1f : k / (float) up, top = (30f + 9f * SceneParts.random(i / 3 * 7 + spec.seed)) * (.25f + .75f * ends);
            at[i][k] = new float[]{HALF_X + 15f + high * 9f + (k == 0 ? 0f : rough * 4.6f) + (k > up ? 24f : 0f) + (1f - ends) * 6f, k > up ? top * .8f : high * top, z + (k == 0 ? 0f : (rough - .5f) * 2.4f)};
        }
        Color stone = Color.valueOf("9A9284"), dark = Color.valueOf("6F695F"), moss = Color.valueOf("6C7A4C");
        for (int i = 0; i < across; i++) for (int k = 0; k <= up; k++) {
            float[] p = at[i][k], q = at[i + 1][k], u = at[i + 1][k + 1], v = at[i][k + 1];
            mesh.paint(k == up ? moss : stone.cpy().lerp(dark, SceneParts.random(i * 5 + k * 17) * .35f), SceneMesh.GROUND, 0f);
            mesh.quad(p[0], p[1], p[2], q[0], q[1], q[2], u[0], u[1], u[2], v[0], v[1], v[2], 0f, 0f, 1f, 1f);
        }
        for (int i = 2; i < across - 1; i += 2) SceneParts.plant(mesh, at[i][up][0] + 5f, at[i][up][1] * .94f, at[i][up][2], .55f + .3f * SceneParts.random(i), i, 0, 1);
        // tirantes de aço que seguram o corte, e gente vendo de graça lá de cima
        mesh.home().paint(SceneParts.STEEL);
        for (int i = 3; i < across - 2; i += 3) for (int k = 2; k < up; k += 2) mesh.box(at[i][k][0] - .2f, at[i][k][1], at[i][k][2], .5f, .9f, .9f);
        for (int i = 6; i < across - 5; i++) SceneParts.person(mesh, at[i][up][0] + 1.2f, at[i][up][1] - .1f, at[i][up][2], i % 2 == 0 ? spec.shirt : spec.trim, SLACKS, i, 0f);
    }

    /** Prédio de camarotes encostado no campo, com sacadas de ponta a ponta. */
    private void suites(SceneMesh mesh) {
        float d = Math.max(16f, outer(built, MAIN) - 2f), z = -HALF_Z - d - 5f, high = MathUtils.clamp(crown * .92f, 15f, 38f), wide = HALF_X * 1.86f;
        int floors = Math.max(3, Math.round(high / 4.6f));
        float floor = high / floors;
        mesh.paint(SceneParts.WHITE, SceneMesh.WINDOWS, 4f).box(0f, 0f, z, wide, high, 9f);
        for (int i = 1; i <= floors; i++) {
            mesh.paint(i % 2 == 0 ? spec.shirt : spec.trim).box(0f, i * floor - .9f, z + 5.4f, wide, .9f, 2.6f);
            mesh.paint(SceneParts.DARK_CONCRETE).box(0f, i * floor - 1f, z + 5.2f, wide, .16f, 2.4f);
        }
        for (int i = 0; i <= 12; i++) mesh.paint(SceneParts.CONCRETE).box(-wide / 2f + wide * i / 12f, 0f, z + 5.2f, .5f, high, 2.4f);
        for (int i = 1; i < floors; i++) for (int k = 0; k < 24; k++) if (SceneParts.random(i * 41 + k) < .7f)
            SceneParts.person(mesh, -wide / 2f + 2f + k * (wide - 4f) / 23f, i * floor, z + 5.9f, k % 3 == 0 ? spec.trim : spec.shirt, SLACKS, k + i, 0f);
        mesh.home().paint(SceneParts.CONCRETE).box(0f, high, z + 1f, wide + 3f, .8f, 13f);
        mesh.paint(spec.shirt).box(0f, high + .8f, z + 7f, wide * .5f, 2.6f, .5f);
    }

    /** Pilares coloridos nos cantos, com cabos segurando a cobertura. */
    private void pylons(SceneMesh mesh) {
        if (spec.season < 1974) return;
        Color paint = io.github.some_example_name.utils.ClubColors.similar(spec.shirt, Color.WHITE) ? spec.trim : spec.shirt;
        for (int corner = CORNER; corner < SECTORS; corner++) {
            float out = Math.max(outer(built, corner), rim - 6f);
            place(corner, .5f, out + 5f, a, 0f);
            float top = crown + 26f;
            mesh.paint(paint).cone(a.x, 0f, a.z, 1.7f, 1.1f, top, 10).cone(a.x, top, a.z, .5f, .05f, 5f, 8);
            for (int k = 1; k <= 3; k++) mesh.cone(a.x, top * (.55f + k * .13f), a.z, 1.9f, 1.9f, .7f, 10);
            for (int side = 0; side < 2; side++) { // tirantes para as duas tribunas vizinhas
                int to = corner == CORNER ? side == 0 ? OPPOSITE : RIGHT : corner == CORNER + 1 ? side == 0 ? OPPOSITE : LEFT : corner == CORNER + 2 ? side == 0 ? MAIN : LEFT : side == 0 ? MAIN : RIGHT;
                if (!covered(built, to)) continue;
                for (int k = 1; k <= 3; k++) {
                    place(to, .5f, outer(built, to) - 9f, b, 0f);
                    float share = .22f * k, x = to < RIGHT ? MathUtils.lerp(a.x, 0f, share) : b.x, z = to < RIGHT ? b.z : MathUtils.lerp(a.z, 0f, share);
                    mesh.paint(paint).beam(a.x, top - k * 2.2f, a.z, x, height(built, to) + 8f, z, .22f);
                }
            }
        }
    }

    /** O lado sem arquibancada: palmeiras, mureta e a torre alta com as asas do clube. */
    private void openEnd(SceneMesh mesh) {
        if (highest(planned, RIGHT) >= 0) return;
        float x = HALF_X + 13f;
        mesh.paint(SceneParts.WHITE).box(x, 0f, 0f, .5f, 2.4f, HALF_Z * 2.5f).paint(spec.shirt).box(x - .28f, 1.5f, 0f, .1f, .5f, HALF_Z * 2.5f);
        SceneSurroundings.Style style = SceneSurroundings.Place.of(spec.club, spec.seed).style;
        for (int i = 0; i < 12; i++) if (i != 5 && i != 6) SceneParts.plant(mesh, x + 5f + i % 2 * 4f, 0f, -HALF_Z * 1.15f + i * HALF_Z * 2.3f / 11f, .85f + .25f * SceneParts.random(i), i, SceneParts.species(style, i), 1);
        float tx = HALF_X + 34f, tz = -HALF_Z * .62f, high = 46f;
        mesh.home().paint(SceneParts.WHITE).box(tx, 0f, tz, 5f, high, 5f).paint(SceneParts.CONCRETE).box(tx, 0f, tz, 13f, 4f, 13f);
        for (int i = 0; i < 9; i++) mesh.paint(DARK).box(tx - 2.56f, 7f + i * 4f, tz, .1f, 2.4f, 2.6f);
        for (int s = -1; s <= 1; s += 2) mesh.paint(spec.shirt).box(tx, high * .55f, tz + s * 4.4f, 1f, 1.1f, 6f).box(tx, high * .70f, tz + s * 3.8f, 1f, 1.1f, 4.6f);
        mesh.paint(spec.trim).box(tx, high, tz, 6.4f, 1.2f, 6.4f);
        SceneParts.flag(mesh, tx, tz, high + 12f, spec.shirt);
    }

    /** Torre da maratona e a pira olímpica acesa por cima da arquibancada. */
    private void marathon(SceneMesh mesh) {
        place(CORNER + 1, .5f, Math.max(24f, outer(planned, CORNER + 1)) + 9f, a, 0f);
        float high = Math.max(44f, crown + 26f);
        mesh.paint(SceneParts.CONCRETE).box(a.x, 0f, a.z, 4.4f, high, 3f).paint(DARK).box(a.x, 3f, a.z, 1.2f, high - 9f, 3.2f);
        mesh.paint(spec.shirt).box(a.x, high, a.z, 6f, 1.4f, 4.4f);
        float x = -HALF_X - gap - Math.max(12f, rim * .72f), base = Math.max(8f, height(built, LEFT)) + 2f;
        mesh.paint(SceneParts.WHITE).cone(x, 0f, HALF_Z * .5f, 1.6f, 1.1f, base + 8f, 12).cone(x, base + 8f, HALF_Z * .5f, .9f, 4f, 2.4f, 16);
        mesh.paint(Color.valueOf("FF9A32"), SceneMesh.LIGHT, 0f).cone(x, base + 10.2f, HALF_Z * .5f, 2.4f, .1f, 5f, 9);
    }

    /** As duas metades do teto, recolhidas sobre os gols, e os trilhos por onde correm. */
    private void panels(SceneMesh mesh) {
        float y = crown + 9.2f, inner = Math.max(START[0] + 5f, rim - 34f), z = HALF_Z + inner + 7f, x = HALF_X + inner + 6f, open = 27f;
        for (int s = -1; s <= 1; s += 2) {
            mesh.paint(Color.valueOf("AEB6BA")).box(0f, y - 1f, s * z, x * 2f + 24f, 2.6f, 2.6f);
            float from = s * open, to = s * (x + 10f), step = (to - from) / 5f;
            for (int i = 0; i < 5; i++) {
                float at = from + step * (i + .5f);
                mesh.paint(i % 2 == 0 ? Color.valueOf("ECEFEF") : Color.valueOf("D6DBDC"), SceneMesh.ROOF, 1f);
                mesh.box(at, y + 1.6f + (i % 2) * .3f, 0f, Math.abs(step), .8f, z * 2f);
                mesh.paint(SceneParts.STEEL).box(at, y + .2f, 0f, .7f, 1.4f, z * 2f);
            }
            mesh.paint(spec.shirt).box(from, y + .6f, 0f, .6f, 2.4f, z * 2f);
        }
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) mesh.paint(SceneParts.WHITE).box(s * (x + 11f), 0f, t * z, 4f, y + 1f, 4f);
    }

    /** O arco de treliça que passa por cima da cobertura, inclinado para o campo. */
    private void giantArch(SceneMesh mesh) {
        int steps = 34;
        float half = HALF_X + rim * .92f, rise = 66f, foot = crown + 4f, z = -HALF_Z - rim * .42f;
        float[][] before = null;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps * 2f - 1f, up = 1f - t * t, x = t * half, y = foot * .3f + rise * up, lean = z + 20f * up;
            float[][] now = new float[3][];
            for (int k = 0; k < 3; k++) now[k] = new float[]{x * (1f + .035f * MathUtils.cosDeg(k * 120f)), y + 2.4f * MathUtils.cosDeg(k * 120f), lean + 2.4f * MathUtils.sinDeg(k * 120f)};
            mesh.paint(SceneParts.WHITE);
            if (before != null) for (int k = 0; k < 3; k++) {
                float[] p = before[k], q = now[k], u = now[(k + 1) % 3];
                mesh.beam(p[0], p[1], p[2], q[0], q[1], q[2], .8f).beam(p[0], p[1], p[2], u[0], u[1], u[2], .36f);
            }
            if (i % 3 == 0 && up > .35f) mesh.beam(x, y, lean, x * .9f, foot + 4f, -HALF_Z - Math.max(START[0] + 6f, rim - 26f), .16f);
            before = now;
        }
    }

    /** As torres brancas da entrada, com cúpula e bandeira. */
    private void twinTowers(SceneMesh mesh) {
        for (int s = -1; s <= 1; s += 2) {
            place(OPPOSITE, .5f + s * .13f, Math.max(14f, outer(planned, OPPOSITE)) + 3.4f, a, 0f);
            float high = Math.max(24f, crown + 9f);
            mesh.home().paint(Color.valueOf("EDE9DC")).box(a.x, 0f, a.z, 9f, high * .72f, 8f).box(a.x, high * .72f, a.z, 7f, high * .28f, 6.4f);
            for (int i = 0; i < 4; i++) mesh.paint(DARK).box(a.x, 5f + i * high * .16f, a.z + 4.05f, 1.6f, 2.6f, .1f);
            mesh.paint(Color.valueOf("D8D2C0")).box(a.x, high * .72f, a.z, 9.8f, .8f, 8.8f).box(a.x, high, a.z, 7.8f, .8f, 7.2f);
            mesh.paint(Color.valueOf("E4DFCF")).sphere(a.x, high + 1f, a.z, 3.1f, 12);
            SceneParts.flag(mesh, a.x, a.z, high + 11f, s < 0 ? spec.shirt : spec.trim);
        }
    }

    /** Placar atrás de um dos gols: tábua pintada, depois lâmpadas, por fim um telão. */
    private void scoreboard() {
        int sector = spec.seed % 2 == 0 ? RIGHT : LEFT, top = highest(built, sector);
        if (highest(planned, RIGHT) < 0) { sector = RIGHT; top = -1; }
        if (top < 0 && sector != RIGHT || works[sector]) return;
        boolean open = top < 0;
        if (open && type != Architecture.QUARRY && type != Architecture.HORSESHOE) return;
        boolean roofed = covered(built, sector);
        float out = open ? type == Architecture.QUARRY ? 14.4f : 21f : outer(built, sector), base = open ? 9f : roofed ? height(built, sector) + 3.6f : height(built, sector) + 1.2f;
        float d = roofed ? Math.max(START[top] + 2f, edge(top, built[sector][top]) - (top == 0 ? 17f : 21f)) - .8f : out - 1.6f;
        float wide = roofed ? 13f : 17f, tall = roofed ? 4.6f : 7.4f;
        place(sector, .5f, d, a, 0f);
        SceneMesh mesh = solid.at(a.x, base, a.z, sector == RIGHT ? -90f : 90f);
        mesh.paint(SceneParts.STEEL);
        if (!roofed) for (int s = -1; s <= 1; s += 2) mesh.box(s * wide * .32f, open ? -base : -4f, -.5f, .6f, tall + (open ? base : 4f), .6f);
        mesh.paint(spec.season < 1980 ? Color.valueOf("1F3329") : DARK).box(0f, 0f, 0f, wide, tall, .7f);
        mesh.paint(spec.season < 1980 ? SceneParts.WHITE : spec.shirt).box(0f, tall, 0f, wide + .4f, .5f, .9f).box(0f, -.3f, 0f, wide + .4f, .3f, .9f);
        if (spec.season >= 1995) {
            mesh.paint(spec.shirt, SceneMesh.LIGHT, 0f).box(0f, .3f, .38f, wide - .6f, tall - .6f, .05f);
            mesh.paint(Color.WHITE, SceneMesh.CREST, 1f);
            if (spec.matchday) mesh.quad(-wide * .46f, tall * .16f, .43f, wide * .46f, tall * .16f, .43f, wide * .46f, tall * .84f, .43f, -wide * .46f, tall * .84f, .43f, -1f, .75f, 1f, .5f);
            else mesh.quad(-tall * .4f, tall * .1f, .43f, tall * .4f, tall * .1f, .43f, tall * .4f, tall * .9f, .43f, -tall * .4f, tall * .9f, .43f, -1f, -1f, 1f, 1f);
        } else {
            // anúncio pintado e o relógio
            mesh.paint(Color.WHITE, SceneMesh.CREST, spec.season < 1980 ? 0f : .7f);
            if (spec.matchday) mesh.quad(-wide * .47f, tall * .28f, .38f, wide * .17f, tall * .28f, .38f, wide * .17f, tall * .74f, .38f, -wide * .47f, tall * .74f, .38f, -1f, .75f, 1f, .5f);
            else mesh.quad(-wide * .15f - tall * .4f, tall * .1f, .38f, -wide * .15f + tall * .4f, tall * .1f, .38f, -wide * .15f + tall * .4f, tall * .9f, .38f, -wide * .15f - tall * .4f, tall * .9f, .38f, -1f, -1f, 1f, 1f);
            mesh.paint(SceneParts.WHITE).box(wide * .33f, tall * .2f, .38f, tall * .6f, tall * .6f, .05f);
            mesh.paint(DARK).box(wide * .33f, tall * .5f, .43f, tall * .03f, tall * .24f, .04f).box(wide * .33f + tall * .09f, tall * .49f, .43f, tall * .18f, tall * .03f, .04f);
        }
        mesh.home();
    }

    // ---------------------------------------------------------------- obra e projeto

    /** Lugares que ainda não existem: em obra sobem fileira a fileira; na prévia aparecem em luz dourada. */
    private void project(int sector) {
        if (!works[sector]) return;
        for (int tier = 0; tier < 3; tier++) {
            int from = built[sector][tier], to = planned[sector][tier];
            if (to <= from) continue;
            int ready = from + Math.round((to - from) * MathUtils.clamp(spec.progress, 0f, .92f));
            Color raw = SceneParts.CONCRETE;
            solid.home();
            steps(solid, sector, tier, from, ready, raw, raw, false, true);
            if (tier > 0 && ready > from) {
                solid.paint(SceneParts.DARK_CONCRETE);
                strip(solid, sector, edge(tier, from), Math.max(0f, rowHeight(tier, from) - 2.2f), edge(tier, ready), rowHeight(tier, ready) - 2.2f, 1f, 0f, 1f);
            }
            ghost.home();
            for (int row = ready; row < to; row++) {
                float d = START[tier] + row * DEPTH[tier], y = rowHeight(tier, row);
                strip(ghost, sector, d, y, d + DEPTH[tier], y, 1f, 0f, 1f);
                strip(ghost, sector, d + DEPTH[tier], y, d + DEPTH[tier], rowHeight(tier, row + 1), 1f, 0f, 1f);
            }
            if (spec.progress >= 0f) supports(sector, edge(tier, to) + 3f, rowHeight(tier, to) + 2f);
        }
        float out = outer(planned, sector), peak = height(planned, sector), old = highest(built, sector) < 0 ? 0f : height(built, sector);
        if (out > outer(built, sector) + .1f) old = 0f;
        strip(ghost, sector, out, old, out, peak, 1f, 0f, 1f);
    }

    /** Andaimes por fora do setor em obra. */
    private void supports(int sector, float d, float height) {
        solid.paint(SceneParts.CRANE);
        int posts = Math.max(3, Math.round(along(sector, d) / 9f));
        for (int i = 0; i <= posts; i++) {
            place(sector, i / (float) posts, d, a, 0f);
            solid.box(a.x, 0f, a.z, .5f, height, .5f);
            if (i == posts) break;
            place(sector, (i + 1f) / posts, d, b, 0f);
            for (float level = 4f; level < height; level += 4f) solid.beam(a.x, level, a.z, b.x, level, b.z, .32f);
            for (float level = 0f; level + 8f < height; level += 8f) solid.beam(a.x, level, a.z, b.x, level + 8f, b.z, .25f);
        }
    }

    private void cranes() {
        if (spec.progress < 0f) return;
        int placed = 0;
        for (int sector = 0; sector < SECTORS && placed < 3; sector++) {
            if (!works[sector]) continue;
            place(sector, sector == OPPOSITE ? .06f : .5f, outer(planned, sector) + 9f, a, 0f);
            float yaw = MathUtils.atan2(a.z, -a.x) * MathUtils.radiansToDegrees;
            SceneParts.crane(solid, a.x, a.z, height(planned, sector) + 24f, 44f, yaw + (placed % 2 == 0 ? 24f : -31f));
            placed++;
        }
    }

    private void lights() {
        for (int corner = CORNER; corner < SECTORS; corner++) {
            if (covered(built, corner) && spec.season >= 1985) continue;
            float out = Math.max(outer(built, corner), 30f) + (ramps() && highest(built, corner) >= 0 ? 15f : 5f);
            place(corner, .5f, out, a, 0f);
            SceneParts.floodlight(this, a.x, a.z, Math.max(38f, height(built, corner) + 20f), 9.5f, 0f, 0f);
        }
    }

    // ---------------------------------------------------------------- campo e entorno

    private void field() {
        SceneMesh mesh = solid.home();
        mesh.paint(Color.valueOf("8F4F3A"), SceneMesh.GROUND, 0f).plate(0f, .04f, 0f, (HALF_X + 9.9f + gap + bow) * 2f, (HALF_Z + 9.9f + gap + bow) * 2f);
        track(mesh);
        SceneParts.pitch(mesh, 105f, 68f, (100 - spec.condition) / 100f, true);
        Color[] boards = {spec.shirt, SceneParts.WHITE, Color.valueOf("C8322B"), spec.trim, Color.valueOf("1F5FA8"), Color.valueOf("E2B02E"), SceneParts.WHITE, Color.valueOf("1C7A4B")};
        int material = spec.season >= 2005 ? SceneMesh.LIGHT : SceneMesh.PLAIN;
        for (int i = 0; i < 13; i++) for (int s = -1; s <= 1; s += 2)
            mesh.paint(boards[(i * 3 + s + 1) % boards.length], material, 0f).box(-54f + i * 9f, .1f, s * 39.4f, 8.6f, 1.1f, .3f);
        for (int i = 0; i < 8; i++) for (int s = -1; s <= 1; s += 2) if (i < 3 || i > 4)
            mesh.paint(boards[(i * 5 + s + 2) % boards.length], material, 0f).box(s * 58f, .1f, -31.5f + i * 9f, .3f, 1.1f, 8.6f);
        for (int s = -1; s <= 1; s += 2) {
            mesh.paint(spec.shirt).box(s * 14f, .1f, -39.6f, 10f, 2.3f, 1.6f);
            mesh.paint(SceneParts.DARK_CONCRETE).box(s * 14f, .1f, -38.6f, 9.4f, .6f, .8f);
            for (int t = -1; t <= 1; t += 2) mesh.paint(spec.trim).box(s * 52.5f, .1f, t * 34f, .2f, 1.8f, .2f);
        }
        // onze contra onze, com o adversário na cor de detalhe
        float[][] team = {{-49f, 0f}, {-34f, -22f}, {-37f, -7f}, {-37f, 7f}, {-34f, 22f}, {-20f, -13f}, {-23f, 1f}, {-19f, 14f}, {-6f, -21f}, {-3f, 3f}, {-7f, 20f}};
        Color rival = io.github.some_example_name.utils.ClubColors.similar(spec.shirt, spec.trim) ? Color.valueOf("F2C230") : spec.trim;
        for (int i = 0; i < team.length; i++) {
            SceneParts.person(mesh, team[i][0], .1f, team[i][1], spec.shirt, SceneParts.WHITE, i * .7f, i == 0 ? .8f : 3.4f);
            SceneParts.person(mesh, -team[i][0] + 3f, .1f, team[i][1] + 2.5f, rival, Color.valueOf("23262B"), i * 1.1f + 2f, i == 0 ? .8f : 3.4f);
        }
        SceneParts.person(mesh, 4f, .1f, -6f, Color.valueOf("1B1B1D"), Color.valueOf("1B1B1D"), 4.4f, 5f);
        sideline(mesh);
        mesh.paint(Color.WHITE, SceneMesh.MOVING, 0f);
        mesh.quad(-.4f, .2f, .4f, .4f, .2f, .4f, .4f, 1f, .4f, -.4f, 1f, .4f, 1.7f, 4f, 1.7f, 4f);
        mesh.quad(-.4f, 1f, .4f, .4f, 1f, .4f, .4f, 1f, -.4f, -.4f, 1f, -.4f, 1.7f, 4f, 1.7f, 4f);
    }

    /** Quem trabalha em volta do campo: bandeirinhas, técnicos, fotógrafos, gandulas e fiscais. */
    private void sideline(SceneMesh mesh) {
        Color black = Color.valueOf("1B1B1D"), vest = Color.valueOf("D9E04A");
        SceneParts.person(mesh, -22f, .1f, 35.4f, black, black, 1.2f, 0f); SceneParts.person(mesh, 25f, .1f, -35.4f, black, black, 2.6f, 0f);
        for (int s = -1; s <= 1; s += 2) {
            SceneParts.person(mesh, s * 11f, .1f, -37f, SLACKS, SLACKS, 3.1f + s, 0f);
            for (int i = 0; i < 4; i++) {
                SceneParts.person(mesh, s * 56.6f, .1f, -13f + i * 8.6f + s, i % 2 == 0 ? vest : SLACKS, SLACKS, i * 1.9f + s, 0f);
                SceneParts.person(mesh, s * (17f + i * 9f), .1f, 40.9f, vest, SLACKS, i * 2.3f + s, 0f);
            }
            for (int i = 0; i < 7; i++) SceneParts.person(mesh, s * 14f - 4f + i * 1.3f, -.1f, -39f, i % 2 == 0 ? spec.trim : spec.shirt, SLACKS, i * .9f + s, 0f);
        }
    }

    /** Placas numeradas de baixo para cima na textura de anúncios. */
    static final int BOARDS = 8;

    private void matchField() {
        SceneMesh mesh = solid.home();
        mesh.paint(Color.valueOf("8F4F3A"), SceneMesh.GROUND, 0f).plate(0f, .02f, 0f, (HALF_X + 10f + gap + bow) * 2f, (HALF_Z + 10f + gap + bow) * 2f);
        track(mesh);
        mesh.paint(SceneParts.GRASS, SceneMesh.TURF, (100 - spec.condition) / 100f).plate(0f, PitchCast.GROUND, 0f, 117f, 79f);
        float shine = spec.season >= 2005 ? .85f : 0f;
        for (int i = 0; i < 13; i++) {
            float x = -54f + i * 9f;
            board(mesh, x + 4.3f, 39.4f, x - 4.3f, 39.4f, i * 3 + 1, shine);
            if (Math.abs(x) > 23f) board(mesh, x - 4.3f, -39.4f, x + 4.3f, -39.4f, i * 5 + 2, shine);
        }
        for (int i = 0; i < 8; i++) {
            float z = -31.5f + i * 9f;
            board(mesh, 58f, z - 4.3f, 58f, z + 4.3f, i * 3, shine);
            board(mesh, -58f, z + 4.3f, -58f, z - 4.3f, i * 5 + 3, shine);
        }
        for (int s = -1; s <= 1; s += 2) {
            // bancos de reservas cobertos
            mesh.paint(spec.shirt).box(s * 14f, .06f, -40.6f, 10f, 2.2f, .2f).box(s * 14f, 2.2f, -39.9f, 10.2f, .14f, 1.8f);
            for (int e = -1; e <= 1; e += 2) mesh.box(s * 14f + e * 5f, .06f, -39.9f, .14f, 2.2f, 1.6f);
            for (int i = 0; i < 9; i++) mesh.paint(spec.trim).box(s * 14f - 4.2f + i * 1.05f, .44f, -40.05f, .62f, .10f, .56f).box(s * 14f - 4.2f + i * 1.05f, .54f, -40.36f, .62f, .62f, .10f).paint(SceneParts.STEEL).box(s * 14f - 4.2f + i * 1.05f, .06f, -40.1f, .08f, .38f, .30f);
            for (int t = -1; t <= 1; t += 2) {
                mesh.paint(SceneParts.WHITE).box(s * 52.5f, .06f, t * 34f, .035f, 1.6f, .035f);
                mesh.paint(Color.valueOf("E2502B")).quad(s * 52.5f, 1.40f, t * 34f, s * 52.16f, 1.38f, t * 34.08f, s * 52.16f, 1.62f, t * 34.08f, s * 52.5f, 1.64f, t * 34f, 0f, 0f, 1f, 1f);
            }
        }
        // boca do túnel, sob a tribuna principal
        mesh.paint(Color.valueOf("0B0D0C")).box(0f, .06f, -42.1f, 5.6f, 2.9f, .7f);
        for (int s = -1; s <= 1; s += 2) mesh.paint(s < 0 ? spec.shirt : spec.trim).box(s * 3.0f, .06f, -40.6f, .5f, 3.1f, 3.4f);
        mesh.paint(spec.shirt).box(0f, 3.0f, -40.6f, 6.5f, .7f, 3.4f);
        mesh.paint(SceneParts.LAMP, SceneMesh.LIGHT, 0f).box(0f, 2.78f, -40.8f, 4.6f, .08f, .3f);
    }

    /** Anúncio lido de dentro do campo, da esquerda (0) para a direita (1). */
    private void board(SceneMesh mesh, float x0, float z0, float x1, float z1, int ad, float glow) {
        int cell = Math.floorMod(ad, BOARDS);
        float bottom = 1f - 2f * cell / BOARDS, top = 1f - 2f * (cell + 1f) / BOARDS;
        mesh.paint(Color.WHITE, SceneMesh.CREST, glow).quad(x0, .10f, z0, x1, .10f, z1, x1, 1.12f, z1, x0, 1.12f, z0, -1f, bottom, 1f, top);
        float ox = Math.signum(x0) * (z0 == z1 ? 0f : .12f), oz = Math.signum(z0) * (z0 == z1 ? .12f : 0f);
        mesh.paint(SceneParts.DARK_CONCRETE).box((x0 + x1) / 2f + ox, .06f, (z0 + z1) / 2f + oz, Math.abs(x1 - x0) + .16f, 1.08f, Math.abs(z1 - z0) + .16f);
    }

    private void surroundings(float reach) {
        SceneMesh mesh = solid.home();
        float x = HALF_X + reach, z = HALF_Z + reach;
        ringRoad(mesh, reach, 13f, .03f, SceneParts.PAVING);
        ringRoad(mesh, reach + 15f, 8f, .05f, SceneParts.ASPHALT);
        // praça de entrada, com o escudo no piso
        mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(0f, .07f, z + 14f, 62f, 30f);
        mesh.paint(spec.shirt).disc(0f, .15f, z + 15f, 10.6f, 40);
        mesh.paint(SceneParts.WHITE).disc(0f, .19f, z + 15f, 9.9f, 40);
        mesh.paint(Color.WHITE, SceneMesh.CREST, 0f).plate(0f, .30f, z + 15f, 17f, 17f);
        ticketOffice(mesh, -23f, z + 17f);
        shop(mesh, 24f, z + 17f);
        for (int s = -1; s <= 1; s += 2) {
            SceneParts.streetLamp(this, s * 13f, z + 25f);
            SceneParts.streetLamp(this, s * 36f, z + 9f);
            for (int i = 0; i < 3; i++) SceneParts.flag(mesh, s * (13f + i * 3.4f) - 2f, z + 4f, 11f, i % 2 == 0 ? spec.shirt : spec.trim);
        }
        parking(mesh, x + 39f, z * .15f);
        SceneParts.bus(mesh, -x - 8f, 8f, 90f, spec.shirt, spec.trim);
        SceneParts.bus(mesh, -x - 8f, -10f, 90f, SceneParts.WHITE, spec.trim);
        links(mesh, reach);
        precinct(mesh, reach, x, z);
    }

    /** Ruas que ligam o anel do estádio à avenida: pela praça, pelo estacionamento e pelos fundos. */
    private void links(SceneMesh mesh, float reach) {
        float road = reach + 19f;
        mesh.home().paint(SceneParts.ASPHALT, SceneMesh.GROUND, 0f);
        for (int s = -1; s <= 1; s += 2) {
            float from = HALF_Z + road, to = (float) Math.sqrt(radius * radius - 46f * 46f) + 4f;
            mesh.plate(s * 46f, .055f, (from + to) / 2f, 8f, to - from);
            from = HALF_X + road; to = radius + 4f;
            mesh.plate(s * (from + to) / 2f, .055f, -26f, to - from, 8f);
        }
        float back = HALF_Z + road, end = radius + 4f;
        mesh.plate(0f, .055f, -(back + end) / 2f, 8f, end - back);
        mesh.paint(SceneParts.PAVING, SceneMesh.GROUND, 0f).plate(0f, .045f, (HALF_Z + reach + 28f + radius) / 2f, 26f, radius - HALF_Z - reach - 28f);
    }

    private boolean blocked(float reach, float x, float z, float tx, float tz) {
        return distance(tx, tz) < reach + 26f || tx * tx + tz * tz > (radius - 3f) * (radius - 3f) || tz > 0f && Math.abs(tx) < 40f && tz < z + 34f || tz > 0f && Math.abs(tx) < 15f
            || tx > 0f && Math.abs(tz - z * .15f) < 34f && tx < x + 56f || Math.abs(Math.abs(tx) - 46f) < 7f && tz > 0f || Math.abs(tz + 26f) < 7f || Math.abs(tx) < 7f && tz < 0f;
    }

    /** Entorno imediato, conforme a cidade: parque arborizado, esplanada calçada ou grandes estacionamentos. */
    private void precinct(SceneMesh mesh, float reach, float x, float z) {
        SceneSurroundings.Style style = SceneSurroundings.Place.of(spec.club, spec.seed).style;
        int kind = spec.seed / 2 % 3;
        float inside = radius * .60f;
        if (kind == 0) {
            mesh.home().paint(SceneParts.PAVING, SceneMesh.GROUND, 0f); // caminhos do parque
            SceneParts.ring(mesh, 0f, 0f, radius * .90f, 100f, 340f, .035f, 2.4f, 60);
            for (int i = 0; i < 9; i++) {
                float angle = 128f + i * 36f, c = MathUtils.cosDeg(angle), s = MathUtils.sinDeg(angle), from = radius * .80f;
                if (distance(c * from, s * from) < reach + 22f) from = radius * .88f;
                mesh.at(c * (from + radius) / 2f, 0f, s * (from + radius) / 2f, -angle).plate(0f, .04f, 0f, radius - from, 2.2f);
            }
            mesh.home();
            for (int i = 0; i < 230; i++) {
                float angle = SceneParts.random(i) * 360f, r = inside + (radius - inside) * .97f * (float) Math.sqrt(SceneParts.random(i + 400));
                float tx = MathUtils.cosDeg(angle) * r, tz = MathUtils.sinDeg(angle) * r;
                if (!blocked(reach, x, z, tx, tz) && Math.abs(r - radius * .90f) > 2.6f) SceneParts.tree(mesh, tx, tz, i, style);
            }
            return;
        }
        Color floor = kind == 1 ? SceneParts.PAVING : SceneParts.ASPHALT;
        mesh.home().paint(floor, SceneMesh.GROUND, 0f);
        SceneParts.band(mesh, radius * .5f, radius - 2f, .012f, 96);
        float gap = kind == 1 ? 10.5f : 17f;
        int half = (int) (radius / gap) + 1;
        for (int i = -half; i <= half; i++) for (int j = -half; j <= half; j++) {
            float tx = i * gap + (kind == 1 ? (j & 1) * gap / 2f : 0f), tz = j * gap;
            if (blocked(reach, x, z, tx, tz) || blocked(reach, x, z, tx + 5f, tz + 3f)) continue;
            int one = i * 31 + j * 17 + 600;
            if (kind == 1) { // canteiros quadrados com árvores, bancos e gente a caminho do jogo
                if (SceneParts.random(one) > .72f) { SceneParts.person(mesh, tx, .05f, tz, one % 3 == 0 ? spec.trim : one % 3 == 1 ? spec.shirt : SceneParts.WHITE, SLACKS, one * .3f, 0f); continue; }
                mesh.home().paint(SceneParts.CONCRETE).box(tx, 0f, tz, 3.2f, .42f, 3.2f).paint(SceneParts.LAWN, SceneMesh.GROUND, 0f).plate(tx, .44f, tz, 2.7f, 2.7f);
                SceneParts.plant(mesh, tx, .2f, tz, .62f + SceneParts.random(one + 1) * .25f, one, SceneParts.species(style, one / 9), 1);
            } else { // fileiras de vagas
                mesh.home().paint(SceneParts.LINE);
                for (int k = 0; k < 6; k++) mesh.plate(tx - 7f + k * 2.8f, .03f, tz, .14f, 5f);
                for (int k = 0; k < 5; k++) if (SceneParts.random(one * 5 + k) < .62f) SceneParts.car(mesh, tx - 5.6f + k * 2.8f, tz, k % 2 == 0 ? 90f : 270f, one * 3 + k, .03f);
                if ((i + j) % 3 == 0) SceneParts.plant(mesh, tx + 8.4f, 0f, tz, .7f, one, SceneParts.species(style, one / 9), 1);
            }
        }
    }

    private static final Color SLACKS = Color.valueOf("2B3442");

    /** Distância do ponto até o retângulo central, a mesma medida usada pelas arquibancadas. */
    private static float distance(float x, float z) {
        float dx = Math.max(0f, Math.abs(x) - HALF_X), dz = Math.max(0f, Math.abs(z) - HALF_Z);
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    /** Pista de oito raias em volta do gramado. */
    private void track(SceneMesh mesh) {
        if (gap <= 0f) return;
        float inner = START[0] - gap + .6f, lane = 1.05f;
        mesh.paint(Color.valueOf(spec.season < 1980 ? "A0553C" : "B5482F"), SceneMesh.GROUND, 0f);
        for (int sector = 0; sector < SECTORS; sector++) strip(mesh, sector, inner, .07f, inner + lane * 8f, .07f, 1f, 0f, 1f);
        mesh.paint(SceneParts.WHITE);
        for (int i = 0; i <= 8; i++) for (int sector = 0; sector < SECTORS; sector++) strip(mesh, sector, inner + lane * i - .04f, .10f, inner + lane * i + .04f, .10f, 1f, 0f, 1f);
        for (int i = 0; i < 4; i++) part(mesh, MAIN, .12f + i * .07f, .122f + i * .07f, inner, .11f, inner + lane * 8f, .11f, 0f, 1f);
    }

    private void ringRoad(SceneMesh mesh, float from, float width, float y, Color color) {
        mesh.paint(color, SceneMesh.GROUND, 0f);
        from -= gap + bow;
        for (int sector = 0; sector < SECTORS; sector++) strip(mesh, sector, from, y, from + width, y, 1f, 0f, 1f);
    }

    private void ticketOffice(SceneMesh mesh, float x, float z) {
        mesh.home().paint(Color.valueOf("D8CDB4"), SceneMesh.WINDOWS, 9f).box(x, 0f, z, 15f, 4.4f, 7f);
        mesh.paint(spec.shirt).box(x, 4.4f, z, 17f, 1.3f, 9f);
        for (int i = 0; i < 4; i++) {
            float at = x - 5.4f + i * 3.6f;
            mesh.paint(Color.valueOf("2A3338"), SceneMesh.LIGHT, 0f).box(at, 1.3f, z + 3.55f, 2.2f, 1.7f, .2f);
            mesh.paint(spec.trim).box(at, 1.0f, z + 3.9f, 2.6f, .25f, .8f);
            for (int fan = 0; fan < 3 + (i * 5) % 4; fan++)
                SceneParts.person(mesh, at + SceneParts.random(fan + i * 9) * .8f, .1f, z + 5.4f + fan * 1.5f,
                    (fan + i) % 3 == 0 ? spec.trim : spec.shirt, Color.valueOf("2B3442"), fan * 1.3f + i, 0f);
        }
    }

    private void shop(SceneMesh mesh, float x, float z) {
        mesh.home().paint(SceneParts.WHITE, SceneMesh.WINDOWS, 2f).box(x, 0f, z, 16f, 6.8f, 8f);
        mesh.paint(spec.shirt).box(x, 6.8f, z, 16.8f, .9f, 8.8f);
        for (int i = 0; i < 6; i++) mesh.paint(i % 2 == 0 ? spec.shirt : spec.trim).box(x - 6.7f + i * 2.68f, 3.1f, z + 4.7f, 2.68f, .3f, 1.6f);
        mesh.paint(Color.WHITE, SceneMesh.CREST, 1f);
        mesh.quad(x - 2.2f, 7.9f, z + 3.6f, x + 2.2f, 7.9f, z + 3.6f, x + 2.2f, 12.3f, z + 3.6f, x - 2.2f, 12.3f, z + 3.6f, -1f, -1f, 1f, 1f);
        for (int i = 0; i < 6; i++) SceneParts.person(mesh, x - 7f + i * 2.7f, .1f, z + 8f + SceneParts.random(i) * 5f, i % 2 == 0 ? spec.shirt : SceneParts.WHITE, Color.valueOf("2B3442"), i, 0f);
    }

    private void parking(SceneMesh mesh, float x, float z) {
        mesh.home().paint(SceneParts.ASPHALT, SceneMesh.GROUND, 0f).plate(x, .08f, z, 28f, 58f);
        for (int row = 0; row < 3; row++) for (int i = 0; i < 17; i++) {
            float at = z - 27f + i * 3.2f, column = x - 9.6f + row * 9.6f;
            mesh.home().paint(SceneParts.LINE).plate(column, .14f, at + 1.6f, 5f, .16f);
            int seed = row * 31 + i * 7;
            if (SceneParts.random(seed) < .72f) SceneParts.car(mesh, column, at, SceneParts.random(seed + 1) < .5f ? 0f : 180f, (int) (SceneParts.random(seed + 2) * 70f));
        }
    }

    private void hotspots(float reach, float top) {
        hotspots.add(new Hotspot(PITCH, "GRAMADO", 0f, 3f, 0f).area(-HALF_X - 8f, 0f, -HALF_Z - 8f, HALF_X + 8f, 1f, HALF_Z + 8f));
        float z = HALF_Z + reach, x = HALF_X + reach;
        hotspots.add(new Hotspot(TICKETS, "BILHETERIA", -23f, 9f, z + 17f).area(-33f, 0f, z + 12f, -13f, 7f, z + 30f));
        int peak = MAIN;
        for (int sector = 0; sector < CORNER; sector++) if (height(planned, sector) > height(planned, peak) + 1f) peak = sector;
        place(peak, .5f, outer(planned, peak) * .8f, a, height(planned, peak) + 8f);
        Hotspot stands = new Hotspot(STANDS, "ARQUIBANCADAS", a.x, a.y, a.z);
        for (int sector = 0; sector < CORNER; sector++) {
            float height = height(planned, sector), out = outer(planned, sector) + gap;
            if (height <= 0f) continue;
            if (sector == MAIN) stands.area(-x, 1.2f, -HALF_Z - 12f, x, height, -HALF_Z - out);
            else if (sector == OPPOSITE) stands.area(-x, 1.2f, HALF_Z + 12f, x, height, HALF_Z + out);
            else if (sector == RIGHT) stands.area(HALF_X + 12f, 1.2f, -z, HALF_X + out, height, z);
            else stands.area(-HALF_X - 12f, 1.2f, -z, -HALF_X - out, height, z);
        }
        hotspots.add(stands);
        standTop = top;
        standReach = reach;
    }

    private float standTop, standReach;

    @Override float heightAt(float x, float z) {
        float d = distance(x, z) - gap;
        if (type == Architecture.QUARRY && x > HALF_X + 14f && Math.abs(z) < 70f && d < 58f) return 46f;
        if (x * x + z * z > radius * radius) return SceneSurroundings.CLEARANCE;
        if (d > standReach - gap + 3f) return 14f;
        if (d < START[0]) return 2f;
        // dentro da arquibancada a câmera acompanha a inclinação; sob os anéis superiores ela passa por cima
        if (d < 31f) return rowHeight(0, Math.round((d - START[0]) / DEPTH[0])) + 2f;
        return standTop + 14f;
    }
}
