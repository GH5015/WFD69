package io.github.some_example_name.model;

/**
 * Quanto um atleta vale em uma troca, antes de considerar quem está comprando.
 *
 * <p>O valor é o futebol que ele ainda deve entregar: a força projetada temporada a
 * temporada, com mais peso nas próximas e nas que o contrato já garante. Salário abaixo ou
 * acima do mercado, lesão, fase e moral corrigem o resultado. Cada parcela fica separada
 * para a tela poder explicar a nota sem refazer a conta de outro jeito.</p>
 */
public final class TradeValueCalculator {
    static final int LEVEL = 0, GROWTH = 1, AGE = 2, POSITION = 3, CONTRACT = 4, SALARY = 5, MOMENT = 6, FACTORS = 7;

    private static final int HORIZON = 5;
    private static final double SEASON_DISCOUNT = 0.80d;
    /** Temporadas fora do contrato ainda contam um pouco: o clube pode renovar. */
    private static final double RENEWAL_CHANCE = 0.35d;
    private static final int REFERENCE_CONTRACT = 3;
    private static final double[] LEVELS = new double[130];
    private static final double[] LEVEL_STEPS = new double[256];

    static {
        for (int overall = 0; overall < LEVELS.length; overall++) LEVELS[overall] = 8d * Math.pow(1.18d, overall - 65d);
        // Frações de ponto, para somar temporadas projetadas sem chamar pow a cada ativo avaliado.
        for (int step = 0; step < LEVEL_STEPS.length; step++) LEVEL_STEPS[step] = Math.pow(1.18d, step / 256d);
    }

    private TradeValueCalculator() {
    }

    /** Nota de 3 a 99 sem olhar o contrato; base da pedida salarial, por isso não pode ler o salário. */
    public static int calculateTradeValue(Player player) {
        return calculateTradeValue(player, -1);
    }

    /**
     * Nota visual de 3 a 99. A negociação usa {@link #calculateMarketPoints}
     * para não permitir que duas notas medianas sejam somadas como uma estrela.
     */
    public static int calculateTradeValue(Player player, int currentSeasonYear) {
        return toGrade(calculateMarketPoints(player, currentSeasonYear));
    }

    static int toGrade(double points) {
        double normalized = 4d + 95d * (1d - Math.exp(-points / 310d));
        return (int) Math.min(99, Math.max(3, Math.round(normalized)));
    }

    public static long calculateMarketPoints(Player player) {
        return calculateMarketPoints(player, -1);
    }

    /** Escala interna aberta: o salto de 88 para 94 vale muito mais que o de 74 para 80. */
    public static long calculateMarketPoints(Player player, int currentSeasonYear) {
        if (player == null) return 0L;
        return Math.max(2L, Math.round(product(factors(player, currentSeasonYear))));
    }

    static double product(double[] factors) {
        double value = 1d;
        for (double factor : factors) value *= factor;
        return value;
    }

    /** A primeira parcela é a base em pontos; as demais multiplicam. */
    static double[] factors(Player player, int season) {
        double[] factors = new double[FACTORS];
        double overall = Math.max(40, Math.min(99, player.getOverall()));
        int contract = season < 0 ? REFERENCE_CONTRACT : Math.max(0, player.getRemainingContractYears(season));

        double plain = 0d, grown = 0d, aged = 0d, weights = 0d, reference = 0d;
        double rising = overall, drop = 0d, discount = 1d;
        for (int year = 0; year < HORIZON; year++) {
            if (year > 0) {
                rising += yearlyGrowth(player, player.getAge() + year - 1, rising);
                drop += yearlyDecline(player, player.getAge() + year);
                discount *= SEASON_DISCOUNT;
            }
            double weight = discount * (year < contract ? 1d : RENEWAL_CHANCE);
            reference += discount * (year < REFERENCE_CONTRACT ? 1d : RENEWAL_CHANCE);
            weights += weight;
            plain += weight * level(overall);
            grown += weight * level(rising);
            aged += weight * level(rising - drop) * careerOdds(player, player.getAge() + year);
        }
        factors[LEVEL] = level(overall) * 1.10d;
        factors[GROWTH] = grown / plain;
        factors[AGE] = aged / grown;
        factors[POSITION] = positionMultiplier(player.getPosition());
        factors[CONTRACT] = weights / reference;
        factors[SALARY] = season < 0 ? 1d : salaryMultiplier(player, contract);
        factors[MOMENT] = momentMultiplier(player);
        return factors;
    }

    /** Projeção cautelosa: potencial é promessa, e os pontos de elite custam mais a chegar. */
    private static double yearlyGrowth(Player player, int age, double overall) {
        double gap = player.getTruePotential() - overall;
        if (gap <= 0d || age > 30) return 0d;
        double pace = age <= 19 ? 0.15d : age <= 21 ? 0.14d : age <= 23 ? 0.12d : age <= 25 ? 0.09d : age <= 27 ? 0.06d : 0.02d;
        return gap * pace * Math.max(0.45d, 1d - Math.max(0d, overall - 77d) * 0.045d);
    }

    /** Mesmo início do declínio no motor de evolução: 30 anos na linha, 33 no gol. */
    private static double yearlyDecline(Player player, int age) {
        int years = age - declineAge(player);
        return years < 0 ? 0d : 0.55d + years * 0.22d;
    }

    static int declineAge(Player player) {
        return player.getPrimaryPosition() != null && player.getPrimaryPosition().isGoalkeeper() ? 33 : 30;
    }

    /** Risco de parar ou perder o lugar de vez; cada temporada tardia tira a mesma proporção, sem degraus. */
    private static double careerOdds(Player player, int age) {
        int late = age - declineAge(player) - 3;
        return late <= 0 ? 1d : Math.max(0.15d, Math.pow(0.83d, late));
    }

    /** Em uma liga com teto, pagar menos que o mercado é patrimônio; salário inflado é peso. */
    private static double salaryMultiplier(Player player, int contract) {
        double market = player.getMarketAnnualSalary();
        if (market <= 0d) return 1d;
        double surplus = (market - player.getAnnualSalary()) / market;
        double exposure = Math.min(3, Math.max(1, contract)) / 3d;
        return 1d + Math.max(-0.24d, Math.min(0.14d, surplus * 0.28d)) * exposure;
    }

    /** Lesão, notas da temporada e moral mexem pouco: a troca olha anos, não semanas. */
    private static double momentMultiplier(Player player) {
        double multiplier = 1d - Math.min(0.20d, player.getInjuryDaysRemaining() / 900d);
        if (player.getSeasonRatingMatches() >= 6) {
            multiplier *= 1d + Math.max(-0.07d, Math.min(0.08d, (player.getSeasonAverageRating() - 6.6d) * 0.08d));
        }
        int morale = player.getPersonalMorale();
        if (morale < 35) multiplier *= 1d - (35 - morale) * 0.002d;
        return multiplier;
    }

    private static double level(double overall) {
        double bounded = Math.max(40d, Math.min(99d, overall));
        int whole = (int) bounded;
        return LEVELS[whole] * LEVEL_STEPS[(int) ((bounded - whole) * 256d)];
    }

    private static double positionMultiplier(String position) {
        if (position == null) return 1d;
        // Esta conta roda milhares de vezes por busca de troca: nada de expressão regular aqui.
        switch (position) {
            case "ST": case "CAM": case "CB": return 1.05d;
            case "RW": case "LW": case "CDM": case "GK": return 1.02d;
            default: return 1d;
        }
    }
}
