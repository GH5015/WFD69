package io.github.some_example_name.model;

import java.util.Locale;

/** Formato único dos valores em todo o jogo: WFL$ 706 mil, WFL$ 1,42 mi, WFL$ 35,5 mi, WFL$ 5,57 bi. */
public final class Money {
    private static final Locale BRAZIL = Locale.forLanguageTag("pt-BR");

    private Money() { }

    public static String format(long amount) {
        long value = amount == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(amount);
        return (amount < 0 ? "-" : "") + "WFL$ " + shorten(value);
    }

    /** Com sinal também nos ganhos, para resultados e variações. */
    public static String signed(long amount) {
        return (amount > 0 ? "+" : "") + format(amount);
    }

    /** Valor inteiro, para quando o usuário escolhe um número exato. */
    public static String exact(long amount) {
        return (amount < 0 ? "-" : "") + "WFL$ " + String.format(BRAZIL, "%,d", Math.abs(amount));
    }

    private static String shorten(long value) {
        // Os limites consideram o arredondamento: 999.600 é 1,00 mi, e não 1000 mil.
        if (value >= 999_500_000L) return String.format(BRAZIL, "%.2f bi", value / 1_000_000_000d);
        if (value >= 9_995_000L) return String.format(BRAZIL, "%.1f mi", value / 1_000_000d);
        if (value >= 999_500L) return String.format(BRAZIL, "%.2f mi", value / 1_000_000d);
        if (value >= 1_000L) return String.format(BRAZIL, "%.0f mil", value / 1_000d);
        return String.valueOf(value);
    }
}
