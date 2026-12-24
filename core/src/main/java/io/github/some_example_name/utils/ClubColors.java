package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubProfile;

import java.util.HashMap;
import java.util.Map;

/** Cores dos uniformes (as mesmas de tools/clubes/uniformes.js) para a partida ter a cara dos dois clubes. */
public final class ClubColors {
    private static final Map<String, String> KITS = new HashMap<>();
    static {
        String[] kits = {
            "santos f7f6f1 141414", "rio 7d1424 d8a63e", "milano a3132a 15131a", "bavaria 1f63b5 ffffff",
            "manchester a81c2c 2b2d33", "london 4b1f8f ffffff", "amsterdam f06a12 fbfaf6", "madrid fbf9f2 5b3a94",
            "barcelona 8f1230 17479b", "budapest 17603f ffffff", "lisboa 0b6b76 fdfaf0", "buenosaires 74b6e6 0d2546",
            "montevideo 5fb1e3 0a1a2b", "paris 14265c d8b45a", "belfast 0f7a4b ffffff", "tokyo fbfbf9 c3142d",
            "seoul 17409c c3202f", "tehran 0d7a63 f7f1df", "baghdad 16469b e0b85c", "telaviv fdfdfd 2a7fd0",
            "mexico 0e6b42 f7ecd2", "cairo 161412 d9a441", "shanghai c5161f f0c04a", "sidney 12336f e0b64f",
            "newyork 15264f ffffff", "riyadh 0c7a44 ffffff", "bangkok 7a1230 d6aa45", "bombay f07c1c 0f2454",
            "marseille fdfdfd 29a3dc", "jakarta b3131f ffffff"};
        for (String kit : kits) KITS.put(kit.substring(0, kit.indexOf(' ')), kit.substring(kit.indexOf(' ') + 1));
    }

    /** Camisa e detalhe para o campo; destaque legível sobre os painéis escuros. */
    public final Color shirt, trim, accent;

    private ClubColors(Color shirt, Color trim) {
        this.shirt = shirt;
        this.trim = trim;
        this.accent = readable(shirt, trim);
    }

    public static ClubColors of(Club club) {
        String kit = club == null ? null : KITS.get(ClubProfile.forClub(club).uniformKey);
        if (kit == null) return new ClubColors(Color.valueOf("3A6FB5"), Color.valueOf("FFFFFF"));
        String[] colors = kit.split(" ");
        return new ClubColors(Color.valueOf(colors[0]), Color.valueOf(colors[1]));
    }

    /** O visitante troca de camisa quando os dois times ficariam parecidos. */
    public static ClubColors[] forMatch(Club homeClub, Club awayClub) {
        ClubColors home = of(homeClub), away = of(awayClub);
        if (similar(home.shirt, away.shirt) || similar(home.accent, away.accent)) {
            ClubColors swapped = new ClubColors(away.trim, away.shirt);
            if (similar(home.shirt, swapped.shirt) || similar(home.accent, swapped.accent)) {
                // Terceiro uniforme: branco contra cor, ou amarelo contra branco.
                Color third = Color.valueOf(similar(home.accent, Color.WHITE) || similar(home.shirt, Color.WHITE)
                    ? "F2C230" : "F4F4F0");
                swapped = new ClubColors(third, away.accent.cpy());
            }
            away = swapped;
        }
        return new ClubColors[] {home, away};
    }

    public static boolean similar(Color first, Color second) {
        float red = first.r - second.r, green = first.g - second.g, blue = first.b - second.b;
        return red * red * .9f + green * green * 1.3f + blue * blue * .7f < .16f;
    }

    public static float luminance(Color color) { return .299f * color.r + .587f * color.g + .114f * color.b; }

    /** Texto preto ou branco, o que ficar mais legível sobre a cor. */
    public static Color textOn(Color background) {
        return luminance(background) > .58f ? Color.valueOf("101512") : Color.WHITE.cpy();
    }

    private static Color readable(Color shirt, Color trim) {
        float strength = luminance(shirt);
        // Camisa quase preta: o detalhe representa melhor o clube.
        if (strength < .10f && luminance(trim) > .35f) return trim.cpy();
        Color result = shirt.cpy();
        for (int step = 0; step < 12 && luminance(result) < .45f; step++) {
            float peak = Math.max(result.r, Math.max(result.g, result.b));
            if (peak < .92f) result.mul(1.12f, 1.12f, 1.12f, 1f);
            else result.lerp(Color.WHITE, .10f);
            result.clamp();
        }
        return result;
    }
}
