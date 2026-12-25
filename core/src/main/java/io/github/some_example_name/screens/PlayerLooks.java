package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.world.PitchCast;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Aparência de cada atleta na cena 3D. Sai do nome e do país, então é sempre a mesma. */
final class PlayerLooks {
    /** Da pele mais clara à mais escura. */
    static final Color[] SKINS = {Color.valueOf("EBC2A0"), Color.valueOf("DDAA83"), Color.valueOf("C48C64"), Color.valueOf("9A6442"),
        Color.valueOf("70452D"), Color.valueOf("4E3020")};
    static final Color[] HAIR = {Color.valueOf("17130F"), Color.valueOf("33221A"), Color.valueOf("5B3C22"), Color.valueOf("A57B42"), Color.valueOf("8D8A86")};

    private static final Set<String> AFRICA = set("nigéria", "camarões", "gana", "senegal", "costa do marfim", "angola", "moçambique", "mali",
        "guiné", "togo", "benim", "burkina faso", "congo", "rd congo", "zaire", "zâmbia", "libéria", "serra leoa", "gabão", "jamaica", "haiti",
        "trinidad e tobago", "quênia", "zimbábue", "cabo verde", "guiné-bissau");
    private static final Set<String> MIXED = set("brasil", "colômbia", "equador", "peru", "venezuela", "panamá", "costa rica", "honduras", "cuba",
        "estados unidos", "frança", "holanda", "inglaterra", "bélgica", "portugal", "suriname", "áfrica do sul");
    private static final Set<String> TAN = set("méxico", "marrocos", "argélia", "tunísia", "egito", "irã", "iraque", "arábia saudita", "índia",
        "indonésia", "tailândia", "turquia", "israel", "bolívia", "paraguai", "chile");
    /** Nomes que todo mundo reconhece e que o sorteio por país poderia errar. */
    private static final String[] LEGENDS = {"pelé", "eusébio", "jairzinho", "didi", "garrincha", "coutinho", "djalma santos", "mário coluna", "coluna",
        "ruud gullit", "frank rijkaard", "romário", "ronaldinho", "thierry henry", "didier drogba", "samuel eto'o", "george weah", "roger milla",
        "clarence seedorf", "patrick vieira", "marcel desailly", "lilian thuram", "claude makélélé", "vinícius", "kylian mbappé", "n'golo kanté",
        "jay-jay okocha", "nwankwo kanu", "yaya touré", "cafu", "paulo cézar caju", "cláudio adão", "dida", "robinho", "sadio mané", "romelu lukaku"};

    private PlayerLooks() { }

    static void apply(PitchCast.Figure figure, Player player, int fallback) {
        String name = player == null || player.getName() == null ? "" : player.getName().toLowerCase(Locale.ROOT);
        int seed = Math.abs((name.isEmpty() ? fallback * 7919 : name.hashCode() * 31) ^ 0x5F3759DF);
        int roll = seed % 100, tone = tone(player, name, roll);
        figure.look = seed % 997;
        figure.skin = SKINS[tone];
        figure.hair = tone >= 3 ? HAIR[0] : HAIR[Math.min(HAIR.length - 1, tone == 2 ? seed / 100 % 2 : seed / 100 % 4)];
        int style = seed / 1000 % 20;
        figure.hairStyle = style == 0 ? 0 : style < 13 ? 1 : tone >= 3 ? 3 : 2;
        if (player == null) { figure.height = 1f; return; }
        if (player.getAge() >= 34 && style % 3 == 0 && tone < 3) figure.hair = HAIR[4];
        double height = player.getHeight() > 3d ? player.getHeight() / 100d : player.getHeight();
        figure.height = height < 1.4d || height > 2.2d ? 1f : (float) (height / 1.80d);
    }

    private static int tone(Player player, String name, int roll) {
        for (String legend : LEGENDS) if (name.equals(legend) || name.startsWith(legend + " ")) return 4 + roll % 2;
        String country = player == null || player.getNationality() == null ? "" : player.getNationality().toLowerCase(Locale.ROOT);
        if (AFRICA.contains(country)) return roll < 45 ? 5 : 4;
        if (MIXED.contains(country)) return roll < 25 ? 0 : roll < 50 ? 1 : roll < 70 ? 2 : roll < 85 ? 3 : 4;
        if (TAN.contains(country)) return roll < 30 ? 1 : roll < 80 ? 2 : 3;
        return roll < 60 ? 0 : roll < 92 ? 1 : 2;
    }

    private static Set<String> set(String... values) { return new HashSet<>(Arrays.asList(values)); }
}
