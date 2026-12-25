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
        public Color shirt = Color.WHITE, trim = Color.DARK_GRAY;

        /** O estádio de um clube como ele está hoje. */
        public static Spec of(io.github.some_example_name.model.Club club, int season) {
            io.github.some_example_name.utils.ClubColors colors = io.github.some_example_name.utils.ClubColors.of(club);
            Spec spec = new Spec();
            spec.capacity = club.getStadiumCapacity();
            spec.condition = club.getStadiumCondition();
            spec.season = season;
            spec.seed = Math.abs(club.getName().hashCode() % 97);
            spec.shirt = colors.shirt;
            spec.trim = colors.trim;
            return spec;
        }

        String signature() { return capacity + "/" + projectCapacity + "/" + condition + "/" + season + "/" + Math.round(progress * 50f) + "/" + seed + "/" + matchday; }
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
    /** Fileiras prontas e em projeto de cada anel de cada setor. */
    private final int[][] built = new int[SECTORS][3], planned = new int[SECTORS][3];
    private final boolean[] works = new boolean[SECTORS];

    public StadiumScene(Spec spec) {
        this.spec = spec;
        fill(built, spec.capacity);
        fill(planned, Math.max(spec.capacity, spec.projectCapacity));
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
        }
        radius = HALF_X + reach + 57f;
        flood = HALF_X + reach + 6f;
        homeDistance = radius * 2.36f;
        homePitch = 33f + top * .15f;
        homeTarget.set(0f, top * .15f, 12f);
        insideDistance = 62f;
        insidePitch = 9f;
        nearest = 40f;
        if (spec.matchday) matchField();
        else {
            SceneParts.base(solid, radius);
            surroundings(reach);
            field();
        }
        for (int sector = 0; sector < SECTORS; sector++) stand(sector);
        lights();
        cranes();
        if (!spec.matchday) hotspots(reach, top);
    }

    // ---------------------------------------------------------------- capacidade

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

    private static void fill(int[][] rows, int capacity) {
        double left = Math.min(capacity, FULL_CAPACITY) + 1d;
        for (int[] block : ORDER) for (int row = block[2]; row < block[3]; row++) {
            left -= seats(block[0], block[1], row) * SCALE;
            if (left < 0d) return;
            rows[block[0]][block[1]] = row + 1;
        }
    }

    /** Lugares que o desenho mostra, para conferir com a capacidade do clube. */
    public static int modelledSeats(int capacity) {
        int[][] rows = new int[SECTORS][3];
        fill(rows, capacity);
        double total = 0d;
        for (int sector = 0; sector < SECTORS; sector++) for (int tier = 0; tier < 3; tier++)
            for (int row = 0; row < rows[sector][tier]; row++) total += seats(sector, tier, row) * SCALE;
        return (int) Math.round(total);
    }

    /** Quantos anéis já têm alguma arquibancada. */
    public static int tiers(int capacity) {
        int[][] rows = new int[SECTORS][3];
        fill(rows, capacity);
        int tiers = 0;
        for (int tier = 0; tier < 3; tier++) for (int sector = 0; sector < SECTORS; sector++) if (rows[sector][tier] > 0) tiers = tier + 1;
        return tiers;
    }

    // ---------------------------------------------------------------- perfil

    private static float rowHeight(int tier, int row) { return BASE[tier] + RISE[tier] * row + GROWTH[tier] * row * (row - 1) / 2f; }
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

    private static float height(int[][] rows, int sector) {
        int tier = highest(rows, sector);
        return tier < 0 ? 0f : rowHeight(tier, rows[sector][tier]) + 1f;
    }

    /** Ponto do setor: {@code s} de 0 a 1 ao longo dele, {@code d} metros para fora do campo. */
    private static void place(int sector, float s, float d, Vector3 out, float y) {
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

    private static int steps(int sector) { return sector < CORNER ? 1 : 9; }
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
            if (tier == 0) {
                mesh.paint(SceneParts.WHITE);
                strip(mesh, sector, START[0], 0f, START[0], BASE[0] + .9f, 1f, 0f, 1f);
            } else {
                // parapeito com as cores do clube e laje por baixo
                float lip = BASE[tier] - 1.5f;
                mesh.paint(tier == 1 ? spec.shirt : spec.trim, spec.season >= 2000 ? SceneMesh.LIGHT : SceneMesh.PLAIN, 0f);
                strip(mesh, sector, START[tier] - .1f, lip, START[tier] - .1f, BASE[tier] + .9f, 1f, 0f, 1f);
                mesh.paint(SceneParts.DARK_CONCRETE);
                strip(mesh, sector, START[tier], lip, edge(tier, rows), rowHeight(tier, rows) - 2.2f, 1f, 0f, 1f);
            }
        }
        back(mesh, sector, top);
        roof(mesh, sector, top);
        project(sector);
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
                strip(mesh, sector, d + .5f, y, d + .5f, y + 1.35f, .62f, 0f, 1f);
            }
            mesh.paint(SceneParts.CONCRETE);
            float floor = tier == 0 ? 0f : BASE[tier] - 1.5f + (rowHeight(tier, row) - BASE[tier]) * .96f;
            for (int s = 0; s < 2; s++) side(mesh, sector, s, d, d + DEPTH[tier], floor, floor, y, y);
        }
    }

    /** Galeria entre os anéis, corredor de cima e fachada. */
    private void back(SceneMesh mesh, int sector, int top) {
        float out = outer(built, sector), peak = height(built, sector), last = edge(top, built[sector][top]);
        float crest = rowHeight(top, built[sector][top]);
        for (int tier = 0; tier < top; tier++) {
            float d = edge(tier, built[sector][tier]), y = rowHeight(tier, built[sector][tier]);
            float ceiling = BASE[tier + 1] - 1.5f + Math.max(0f, d - START[tier + 1]) / DEPTH[tier + 1] * RISE[tier + 1];
            mesh.paint(SceneParts.DARK_CONCRETE, SceneMesh.WINDOWS, 3f);
            strip(mesh, sector, d, y, d, ceiling, 1f, 0f, ceiling - y);
        }
        mesh.paint(SceneParts.DARK_CONCRETE);
        strip(mesh, sector, last, crest, out, crest, 1f, 0f, 1f);
        int style = spec.season < 1985 ? 0 : spec.season < 2005 ? 1 : 2;
        Color wall = style == 2 ? SceneParts.WHITE : spec.seed % 3 == 0 ? Color.valueOf("B9A58A") : spec.seed % 3 == 1 ? Color.valueOf("CFC9BA") : Color.valueOf("B57A5C");
        mesh.paint(wall, SceneMesh.FACADE, style);
        strip(mesh, sector, out, 0f, out, peak, 1f, 0f, peak);
        mesh.paint(spec.shirt);
        strip(mesh, sector, out + .15f, peak - 1.4f, out + .15f, peak + .5f, 1f, 0f, 1f);
        // laterais atrás da arquibancada
        mesh.paint(SceneParts.CONCRETE);
        float inner = edge(0, built[sector][0]);
        for (int s = 0; s < 2; s++) {
            if (top == 0) side(mesh, sector, s, inner, out, 0f, 0f, crest, crest);
            else {
                float slab = BASE[top] - 1.5f + (crest - BASE[top]) * .96f;
                side(mesh, sector, s, inner, last, 0f, 0f, BASE[1] + (inner - START[1]) * .7f, slab);
                side(mesh, sector, s, last, out, 0f, 0f, crest, crest);
            }
        }
    }

    /** Cobertura: primeiro a tribuna principal; as outras acompanham o tamanho e a época. */
    private boolean covered(int[][] rows, int sector) {
        if (highest(rows, sector) < 0 || works[sector]) return false;
        if (sector == MAIN) return true;
        int capacity = spec.capacity;
        if (sector == OPPOSITE) return capacity >= 38_000 || spec.season >= 1980;
        if (sector < CORNER) return capacity >= 55_000 && spec.season >= 1975 || spec.season >= 1990;
        return capacity >= 55_000 && spec.season >= 1990 || spec.season >= 2002;
    }

    private void roof(SceneMesh mesh, int sector, int top) {
        if (!covered(built, sector)) return;
        float out = outer(built, sector), back = height(built, sector) + 6.5f;
        float inner = Math.max(START[top] + 2f, edge(top, built[sector][top]) - (top == 0 ? 17f : 21f)), front = back + 2.6f;
        boolean modern = spec.season >= 2000;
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
            float out = Math.max(outer(built, corner), 30f) + 5f;
            place(corner, .5f, out, a, 0f);
            SceneParts.floodlight(this, a.x, a.z, Math.max(38f, height(built, corner) + 20f), 9.5f, 0f, 0f);
        }
    }

    // ---------------------------------------------------------------- campo e entorno

    private void field() {
        SceneMesh mesh = solid.home();
        mesh.paint(Color.valueOf("8F4F3A"), SceneMesh.GROUND, 0f).plate(0f, .04f, 0f, (HALF_X + 9.9f) * 2f, (HALF_Z + 9.9f) * 2f);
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
        mesh.paint(Color.WHITE, SceneMesh.MOVING, 0f);
        mesh.quad(-.4f, .2f, .4f, .4f, .2f, .4f, .4f, 1f, .4f, -.4f, 1f, .4f, 1.7f, 4f, 1.7f, 4f);
        mesh.quad(-.4f, 1f, .4f, .4f, 1f, .4f, .4f, 1f, -.4f, -.4f, 1f, -.4f, 1.7f, 4f, 1.7f, 4f);
    }

    /** Placas numeradas de baixo para cima na textura de anúncios. */
    static final int BOARDS = 8;

    private void matchField() {
        SceneMesh mesh = solid.home();
        mesh.paint(Color.valueOf("8F4F3A"), SceneMesh.GROUND, 0f).plate(0f, .02f, 0f, (HALF_X + 10f) * 2f, (HALF_Z + 10f) * 2f);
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
            for (int i = 0; i < 9; i++) mesh.paint(spec.trim).box(s * 14f - 4.2f + i * 1.05f, .5f, -40.1f, .7f, .5f, .6f);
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
        // gramado alto o bastante para aparecer perto da câmera
        for (int i = 0; i < 20000; i++) {
            float x = (SceneParts.random(i * 3 + 1) - .5f) * 10f, z = (SceneParts.random(i * 3 + 2) - .5f) * 10f;
            float angle = SceneParts.random(i * 3 + 3) * MathUtils.PI2, tall = .026f + SceneParts.random(i + 71) * .034f;
            blade(mesh, x, z, MathUtils.cos(angle), MathUtils.sin(angle), tall, .82f + SceneParts.random(i + 913) * .40f);
        }
    }

    /** Anúncio lido de dentro do campo, da esquerda (0) para a direita (1). */
    private void board(SceneMesh mesh, float x0, float z0, float x1, float z1, int ad, float glow) {
        int cell = Math.floorMod(ad, BOARDS);
        float bottom = 1f - 2f * cell / BOARDS, top = 1f - 2f * (cell + 1f) / BOARDS;
        mesh.paint(Color.WHITE, SceneMesh.CREST, glow).quad(x0, .10f, z0, x1, .10f, z1, x1, 1.12f, z1, x0, 1.12f, z0, -1f, bottom, 1f, top);
        float ox = Math.signum(x0) * (z0 == z1 ? 0f : .12f), oz = Math.signum(z0) * (z0 == z1 ? .12f : 0f);
        mesh.paint(SceneParts.DARK_CONCRETE).box((x0 + x1) / 2f + ox, .06f, (z0 + z1) / 2f + oz, Math.abs(x1 - x0) + .16f, 1.08f, Math.abs(z1 - z0) + .16f);
    }

    private static void blade(SceneMesh mesh, float x, float z, float cos, float sin, float tall, float tone) {
        Color root = SceneParts.GRASS.cpy().mul(tone, tone, tone * .9f, 1f), tip = root.cpy();
        root.a = 0f;
        float half = .0045f, bend = tall * .45f;
        mesh.paint(root, SceneMesh.BLADES, 0f).vertex(-cos * half, 0f, -sin * half, 0f, 1f, 0f, x, z);
        mesh.vertex(cos * half, 0f, sin * half, 0f, 1f, 0f, x, z);
        mesh.paint(tip, SceneMesh.BLADES, 0f).vertex(-sin * bend, tall, cos * bend, 0f, 1f, 0f, x, z);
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
        for (int i = 0; i < 230; i++) {
            float angle = SceneParts.random(i) * 360f, r = radius * (.62f + .35f * (float) Math.sqrt(SceneParts.random(i + 400)));
            float tx = MathUtils.cosDeg(angle) * r, tz = MathUtils.sinDeg(angle) * r;
            if (distance(tx, tz) < reach + 26f || tz > 0f && Math.abs(tx) < 40f || tx > 0f && Math.abs(tz - z * .15f) < 34f && tx < x + 56f) continue;
            SceneParts.tree(mesh, tx, tz, i);
        }
    }

    /** Distância do ponto até o retângulo central, a mesma medida usada pelas arquibancadas. */
    private static float distance(float x, float z) {
        float dx = Math.max(0f, Math.abs(x) - HALF_X), dz = Math.max(0f, Math.abs(z) - HALF_Z);
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    private void ringRoad(SceneMesh mesh, float from, float width, float y, Color color) {
        mesh.paint(color, SceneMesh.GROUND, 0f);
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
            float height = height(planned, sector), out = outer(planned, sector);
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
        float d = distance(x, z);
        if (d > standReach + 3f) return 14f;
        if (d < START[0]) return 2f;
        // dentro da arquibancada a câmera acompanha a inclinação; sob os anéis superiores ela passa por cima
        if (d < 31f) return rowHeight(0, Math.round((d - START[0]) / DEPTH[0])) + 2f;
        return standTop + 14f;
    }
}
