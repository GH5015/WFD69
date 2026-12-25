package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.world.AthleteFace;
import io.github.some_example_name.world.PitchCast;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Como cada jogador é: a mesma ficha vale para o retrato das telas e para o atleta das cenas 3D.
 * Vem do que o usuário ajustou, da tabela de jogadores reais ou, para os fictícios, do país e do nome.
 */
public final class PlayerAppearance {
    public static final String TABLE = "jogadores/aparencias.txt";
    private static final String PREFERENCES = "worldfd69-aparencias";

    /** Da pele mais clara à mais escura. */
    public static final Color[] SKINS = colors("F0D2BE", "E6C0A4", "D8AC8C", "C49576", "AB7E60", "90664C", "7A5038", "65422E", "533424", "42291C");
    public static final Color[] HAIRS = colors("12100E", "241A15", "45301F", "6B4A2F", "9A7A4E", "C6A978", "83401F", "8A8884", "D2CFC9");
    public static final Color[] EYES = colors("4A2A14", "6E4522", "666A42", "5A7488", "7F8E94", "9A6A28", "4F7F78", "34506E", "86A6BC", "24140C");

    /** O que o editor deixa mudar, na ordem do código da ficha. */
    public enum Trait {
        SKIN("Pele", "Muito clara", "Clara", "Clara dourada", "Morena clara", "Morena", "Parda", "Marrom", "Negra", "Negra escura", "Retinta"),
        CUT("Cabelo", "Careca", "Raspado", "Curto", "Topete", "Para trás", "Tigela", "Comprido", "Cacheado", "Black power", "Mullet",
            "Dreads", "Coque", "Só nas laterais", "Tranças", "Com entradas", "Degradê"),
        HAIR("Cor do cabelo", "Preto", "Castanho-escuro", "Castanho", "Castanho-claro", "Louro-escuro", "Louro", "Ruivo", "Grisalho", "Branco"),
        BEARD("Barba", "Sem barba", "Por fazer", "Bigode", "Cavanhaque", "Cheia", "Comprida", "Costeletas"),
        EYES("Cor dos olhos", "Castanho-escuros", "Castanhos", "Verdes", "Azuis", "Cinzentos", "Âmbar", "Verde-azulados", "Azul-escuros", "Azul-claros", "Quase pretos"),
        CURL("Fio", "Liso", "Crespo"),
        WIDTH("Largura do rosto", "Muito fino", "Fino", "Médio", "Largo", "Muito largo"),
        JAW("Largura da mandíbula", "Muito fina", "Fina", "Média", "Marcada", "Muito marcada"),
        CHIN("Altura do queixo", "Muito curto", "Curto", "Médio", "Longo", "Muito longo"),
        NOSE("Largura do nariz", "Muito fino", "Fino", "Médio", "Largo", "Muito largo"),
        TIP("Ponta do nariz", "Muito curta", "Curta", "Média", "Longa", "Muito longa"),
        LIPS("Volume dos lábios", "Muito finos", "Finos", "Médios", "Grossos", "Muito grossos"),
        LIDS("Abertura dos olhos", "Muito fechados", "Fechados", "Média", "Abertos", "Muito abertos"),
        // modelos de cada parte, na ordem de AthleteFace
        EYE_MODEL("Modelo dos olhos", "Amendoados", "Redondos", "Puxados", "Com prega", "Caídos", "Felinos", "Fundos", "Saltados", "Pálpebra pesada",
            "Juntos", "Afastados", "Grandes", "Pequenos", "Semicerrados", "Com olheiras", "Alongados"),
        BROW_MODEL("Sobrancelhas", "Naturais", "Finas", "Grossas", "Arqueadas", "Retas", "Franzidas", "Caídas", "Baixas", "Altas", "Monocelha", "Curtas", "Marcadas"),
        NOSE_MODEL("Modelo do nariz", "Reto", "Aquilino", "Romano", "Arrebitado", "De batata", "Achatado", "Asas largas", "Afilado", "Comprido", "Curto",
            "Ponta caída", "Proeminente", "Côncavo", "De boxeador", "Largo e forte", "Pequeno", "Largo e curto", "Pontudo"),
        MOUTH_MODEL("Modelo da boca", "Natural", "Larga", "Pequena", "Carnuda", "Fina", "Lábio de baixo cheio", "Lábio de cima cheio", "Coração",
            "Cantos para cima", "Cantos para baixo", "Larga e carnuda", "Larga e fina", "Projetada", "Recolhida", "Lábio de baixo à frente", "Lábio de cima à frente"),
        JAW_MODEL("Mandíbula", "Oval", "Quadrada", "Em V", "Redonda", "Angulosa", "Comprida", "Curta", "Pesada", "Projetada", "Recuada", "De boxeador", "Estreita"),
        MAXILLA("Maxilar", "Médio", "Avançado", "Recuado", "Largo", "Estreito", "Longo", "Curto", "Saliente"),
        CHEEKS("Bochechas", "Naturais", "Fundas", "Cheias", "Maçãs altas", "Maçãs largas", "Planas", "Ossudas", "Bochechudas", "Caídas", "Maçãs baixas",
            "Salientes", "Magras"),
        CHIN_MODEL("Queixo", "Arredondado", "Quadrado", "Pontudo", "Proeminente", "Discreto", "Marcado", "Largo", "Comprido", "Duplo", "Em bola"),
        FOREHEAD("Testa", "Média", "Saliente", "Inclinada", "Larga", "Estreita", "Arcada forte", "Lisa", "Alta"),
        EARS("Orelhas", "Médias", "Pequenas", "Grandes", "De abano", "Coladas", "Altas", "Baixas", "Grandes e abertas");

        public final String label;
        private final String[] options;
        Trait(String label, String... options) { this.label = label; this.options = options; }
        public int count() { return options.length; }
        public String option(int value) { return options[value]; }
    }

    private static final int FACE = Trait.WIDTH.ordinal(), MODELS = Trait.EYE_MODEL.ordinal();

    private static final Set<String> AFRICA = set("nigéria", "camarões", "gana", "senegal", "costa do marfim", "angola", "moçambique", "mali",
        "guiné", "togo", "benim", "burkina faso", "congo", "rd congo", "zaire", "zâmbia", "libéria", "serra leoa", "gabão", "gâmbia", "jamaica",
        "haiti", "trinidad e tobago", "quênia", "zimbábue", "cabo verde", "guiné-bissau", "república centro-africana");
    private static final Set<String> MIXED = set("brasil", "colômbia", "equador", "venezuela", "panamá", "honduras", "cuba", "eua",
        "estados unidos", "frança", "holanda", "inglaterra", "bélgica", "portugal", "suriname", "áfrica do sul", "canadá", "uruguai", "costa rica");
    private static final Set<String> TAN = set("méxico", "marrocos", "argélia", "tunísia", "egito", "irã", "iraque", "arábia saudita", "índia",
        "indonésia", "tailândia", "turquia", "israel", "bolívia", "paraguai", "chile", "peru", "guatemala");
    private static final Set<String> EAST = set("japão", "coreia do sul", "china", "vietnã", "singapura");
    private static final Set<String> NORTH = set("suécia", "dinamarca", "noruega", "finlândia", "islândia", "irlanda", "irlanda do norte", "escócia",
        "país de gales", "inglaterra", "holanda", "alemanha", "alemanha ocidental", "alemanha oriental", "polônia", "rússia", "ucrânia", "urss",
        "tchéquia", "tchecoslováquia", "eslováquia", "áustria", "suíça", "bélgica", "austrália", "nova zelândia", "canadá", "eua", "letônia", "estônia");

    private static final Map<String, String> KNOWN = new HashMap<>(), COUNTRY = new HashMap<>();
    private static final Map<String, PlayerAppearance> CACHE = new HashMap<>();
    private static boolean loaded;
    private static int revision;

    private final int[] values;
    /** Traços que não mudam no editor: espessura, assimetria e sardas. */
    private final int seed;

    private PlayerAppearance(int[] values, int seed) { this.values = values; this.seed = seed; }

    // ---------------------------------------------------------------- consulta

    public static PlayerAppearance of(Player player) {
        return player == null ? of("", "") : of(player.getName(), player.getNationality());
    }

    /** @param country pode ser nulo: aí vale o país do jogador real de mesmo nome */
    public static PlayerAppearance of(String name, String country) {
        load();
        String who = name == null ? "" : name, from = country != null ? country : COUNTRY.containsKey(who) ? COUNTRY.get(who) : "";
        String key = who + "|" + from;
        PlayerAppearance found = CACHE.get(key);
        if (found == null) {
            found = original(who, from);
            String own = Gdx.app == null ? "" : preferences().getString(key, "");
            if (!own.isEmpty()) found = found.with(own);
            CACHE.put(key, found);
        }
        return found;
    }

    /** A ficha sem os ajustes do usuário. */
    public static PlayerAppearance original(String name, String country) {
        load();
        int seed = seed(name);
        PlayerAppearance base = invent(country == null ? "" : country.toLowerCase(Locale.ROOT), seed);
        String known = KNOWN.get(name + "|" + country);
        return known == null ? base : base.with(known);
    }

    /** Verdadeiro para quem está na tabela de jogadores reais. */
    public static boolean isKnown(String name, String country) { load(); return KNOWN.containsKey(name + "|" + country); }
    /** Muda sempre que alguém é editado, para as telas trocarem o retrato. */
    public static int revision() { return revision; }

    /** Guarda o ajuste; vale para todas as carreiras. Igual ao original, apaga o ajuste. */
    public static void save(Player player, PlayerAppearance look) {
        String key = player.getName() + "|" + player.getNationality();
        Preferences preferences = preferences();
        if (look == null || look.equals(original(player.getName(), player.getNationality()))) preferences.remove(key);
        else preferences.putString(key, look.code());
        preferences.flush();
        CACHE.remove(key);
        revision++;
    }

    // ---------------------------------------------------------------- ficha

    public int get(Trait trait) { return values[trait.ordinal()]; }

    public PlayerAppearance with(Trait trait, int value) {
        int[] copy = values.clone();
        copy[trait.ordinal()] = Math.floorMod(value, trait.count());
        return new PlayerAppearance(copy, seed);
    }

    /** Um dígito por traço; código curto mexe só no começo da ficha e código estragado é ignorado. */
    public PlayerAppearance with(String code) {
        int[] copy = values.clone();
        Trait[] traits = Trait.values();
        for (int i = 0; i < Math.min(code.length(), traits.length); i++) {
            int value = Character.digit(code.charAt(i), 36);
            if (value >= 0 && value < traits[i].count()) copy[i] = value;
        }
        return new PlayerAppearance(copy, seed);
    }

    /** Outro rosto para a mesma pessoa: pele, cabelo, barba e cor dos olhos ficam. */
    public PlayerAppearance shuffled(int turn) {
        int[] copy = values.clone();
        for (int i = FACE; i < copy.length; i++) {
            int count = Trait.values()[i].count();
            copy[i] = i < MODELS ? 1 + (int) (roll(turn, 6 + i) * 2.99f) : roll(turn, 80 + i) < .25f ? 0 : (int) (roll(turn, 60 + i) * (count - .01f));
        }
        return new PlayerAppearance(copy, seed);
    }

    public String code() {
        StringBuilder code = new StringBuilder();
        for (int value : values) code.append(Character.forDigit(value, 36));
        return code.toString();
    }

    @Override public boolean equals(Object other) {
        return other instanceof PlayerAppearance && seed == ((PlayerAppearance) other).seed && Arrays.equals(values, ((PlayerAppearance) other).values);
    }
    @Override public int hashCode() { return seed * 31 + Arrays.hashCode(values); }

    /** Passa a ficha para o atleta 3D. */
    public void apply(PitchCast.Figure figure, int age) {
        int tone = get(Trait.SKIN);
        figure.look = seed % 997;
        figure.skin = SKINS[tone];
        int color = get(Trait.HAIR);
        figure.hair = age >= 37 && color < 6 && seed / 7 % 3 == 0 ? mix(HAIRS[color], HAIRS[7]) : HAIRS[color];
        figure.eyes = EYES[get(Trait.EYES)];
        figure.hairStyle = get(Trait.CUT);
        figure.beard = get(Trait.BEARD);
        figure.curly = get(Trait.CURL) == 1;
        figure.age = Math.max(0f, Math.min(1f, (age - 19) / 21f));
        figure.freckles = color == 6 ? .85f : tone == 0 && seed / 11 % 5 == 0 ? .45f : 0f;
        for (int i = 0; i < figure.face.length; i++) figure.face[i] = (values[FACE + i] - 2) * .5f + (roll(seed, 20 + i) - .5f) * .30f;
        int[] picks = new int[AthleteFace.groups()];
        float[] force = new float[picks.length];
        for (int i = 0; i < picks.length; i++) {
            picks[i] = values[MODELS + i];
            force[i] = .80f + .30f * roll(seed, 40 + i);
        }
        AthleteFace.build(picks, force, figure.morph, figure.brow);
    }

    /** O jogador em campo, com a altura dele; vaga sem nome recebe alguém qualquer, sempre o mesmo. */
    public static void apply(PitchCast.Figure figure, Player player, int fallback) {
        if (player == null) {
            of("#" + fallback, "").apply(figure, 25);
            figure.height = 1f;
            return;
        }
        of(player).apply(figure, player.getAge());
        double height = player.getHeight() > 3d ? player.getHeight() / 100d : player.getHeight();
        figure.height = height < 1.4d || height > 2.2d ? 1f : (float) (height / 1.80d);
    }

    // ---------------------------------------------------------------- fictícios

    private static PlayerAppearance invent(String country, int seed) {
        float pick = roll(seed, 1);
        int skin = AFRICA.contains(country) ? 7 + (int) (pick * 2.99f)
            : MIXED.contains(country) ? new int[]{0, 1, 1, 2, 2, 3, 4, 5, 7, 8}[(int) (pick * 9.99f)]
            : TAN.contains(country) ? 2 + (int) (pick * 2.99f)
            : EAST.contains(country) ? 1 + (int) (pick * 1.99f)
            : NORTH.contains(country) ? (int) (pick * 1.99f) : 1 + (int) (pick * 1.99f);
        boolean dark = skin >= 6, black = skin >= 4 || EAST.contains(country) || TAN.contains(country);
        int[] cuts = dark ? new int[]{1, 1, 1, 7, 8, 13, 15, 10, 0} : new int[]{2, 2, 2, 3, 4, 5, 1, 7, 9, 14, 6, 15};
        int cut = cuts[(int) (roll(seed, 2) * (cuts.length - .01f))];
        int hair = black ? 0 : NORTH.contains(country) ? (int) (roll(seed, 3) * 5.99f) : (int) (roll(seed, 3) * 2.99f);
        int[] beards = EAST.contains(country) ? new int[]{0} : new int[]{0, 0, 0, 1, 1, 2, 3, 4};
        int[] values = new int[Trait.values().length];
        values[Trait.SKIN.ordinal()] = skin;
        values[Trait.CUT.ordinal()] = cut;
        values[Trait.HAIR.ordinal()] = hair;
        values[Trait.BEARD.ordinal()] = beards[(int) (roll(seed, 4) * (beards.length - .01f))];
        values[Trait.EYES.ordinal()] = black ? 0 : NORTH.contains(country) ? 1 + (int) (roll(seed, 5) * 2.99f) : (int) (roll(seed, 5) * 1.99f);
        values[Trait.CURL.ordinal()] = dark || cut == 7 ? 1 : 0;
        for (int i = FACE; i < MODELS; i++) values[i] = 1 + (int) (roll(seed, 6 + i) * 2.99f);
        for (int i = MODELS; i < values.length; i++) values[i] = roll(seed, 80 + i) < .45f ? 0 : (int) (roll(seed, 60 + i) * (Trait.values()[i].count() - .01f));
        // o conjunto lembra a origem, sem virar regra: dois em cada três seguem os modelos mais comuns
        int[][] common = EAST.contains(country) ? new int[][]{{2, 3, 3, 13}, {0, 5, 12, 15, 16}, {0, 2, 4, 7}}
            : dark ? new int[][]{{0, 1, 7, 8, 11}, {5, 6, 14, 16, 4}, {3, 10, 5, 12, 6}} : null;
        Trait[] marked = {Trait.EYE_MODEL, Trait.NOSE_MODEL, Trait.MOUTH_MODEL};
        for (int i = 0; common != null && i < marked.length; i++)
            if (roll(seed, 110 + i) < .67f) values[marked[i].ordinal()] = common[i][(int) (roll(seed, 115 + i) * (common[i].length - .01f))];
        return new PlayerAppearance(values, seed);
    }

    private static int seed(String name) { return Math.abs((name.toLowerCase(Locale.ROOT).hashCode() * 31) ^ 0x5F3759DF) & 0x3FFFFFFF; }

    private static float roll(int seed, int salt) {
        int mixed = seed * 0x9E3779B1 + salt * 0x85EBCA6B;
        mixed = (mixed ^ mixed >>> 15) * 0x2C1B3C6D;
        mixed = (mixed ^ mixed >>> 12) * 0x297A2D39;
        return ((mixed ^ mixed >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }

    private static void load() {
        if (loaded || Gdx.files == null) return;
        loaded = true;
        FileHandle file = Gdx.files.internal(TABLE);
        if (!file.exists()) return;
        for (String line : file.readString("UTF-8").split("\\r?\\n")) {
            int first = line.indexOf('|'), second = line.indexOf('|', first + 1);
            if (line.startsWith("#") || first < 1 || second < 0) continue;
            KNOWN.put(line.substring(0, second), line.substring(second + 1).trim());
            if (!COUNTRY.containsKey(line.substring(0, first))) COUNTRY.put(line.substring(0, first), line.substring(first + 1, second));
        }
    }

    private static Preferences preferences() { return Gdx.app.getPreferences(PREFERENCES); }
    private static Color mix(Color one, Color other) { return new Color(one).lerp(other, .55f); }
    private static Set<String> set(String... values) { return new HashSet<>(Arrays.asList(values)); }
    private static Color[] colors(String... values) {
        Color[] result = new Color[values.length];
        for (int i = 0; i < values.length; i++) result[i] = Color.valueOf(values[i]);
        return result;
    }
}
