package io.github.some_example_name.model;

/**
 * Índice único da economia da WFL. Todo valor em dinheiro do código está em
 * preços de 1969; receitas, gastos, salários novos e limites passam por aqui
 * para crescer juntos. Contratos assinados ficam no valor combinado.
 *
 * O índice pertence à {@link League} e é salvo com ela. Esta classe aponta
 * apenas para a liga em uso, porque jogadores e planos de obra não a conhecem.
 */
public final class LeagueEconomy {
    public static final double ANNUAL_GROWTH = 1.025d;
    /** Novo contrato de TV na virada de cada era de {@link NewsEra}. */
    public static final double ERA_JUMP = 1.08d;

    private static volatile League current;

    private LeagueEconomy() { }

    /** Chamado ao criar, carregar ou assumir uma liga. */
    public static void activate(League league) { current = league; }

    static League currentLeague() { return current; }

    /** Um novo mundo começa sempre em preços de 1969. */
    public static void reset() { current = null; }

    public static double index() {
        League league = current;
        return league == null ? 1d : league.getEconomicIndex();
    }

    public static long scale(double baseValue) { return Math.round(baseValue * index()); }

    /** Limites da liga são anunciados em valores redondos. */
    static long scaleRounded(long baseValue) { return Math.round(baseValue * index() / 10_000d) * 10_000L; }

    static boolean isEraChange(int fromYear, int toYear) { return NewsEra.of(fromYear) != NewsEra.of(toYear); }

    /** Índice que uma liga iniciada em fromYear terá em toYear. */
    public static double projectedIndex(int fromYear, int toYear) {
        double index = 1d;
        for (int year = fromYear + 1; year <= toYear; year++) {
            index *= ANNUAL_GROWTH * (isEraChange(year - 1, year) ? ERA_JUMP : 1d);
        }
        return index;
    }

    /** Passo dos botões de preço do ingresso, proporcional aos preços da época. */
    public static int ticketPriceStep() { return 5 * (int) Math.max(1L, Math.round(index())); }
}
