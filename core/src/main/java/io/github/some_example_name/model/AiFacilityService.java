package io.github.some_example_name.model;

/** Investimentos e cortes nas estruturas das franquias da IA. */
public final class AiFacilityService {
    private static final int RESERVE_MONTHS = 6;
    private static final int CRISIS_MONTHS = 2;
    /** Parcela da mediana de caixa da liga que precisa sobrar depois da obra. */
    private static final double BUILD_SHARE = .9d;
    /** Abaixo desta parcela da mediana, o clube economiza em estrutura. */
    private static final double SAVING_SHARE = .5d;

    private AiFacilityService() { }

    /** Fechamento da temporada: receitas do ano completas e no máximo uma obra por clube. */
    public static void closeSeason(League league) {
        if (league == null) return;
        long median = medianBalance(league);
        for (Club club : league.getClubs()) {
            if (club.isUserControlled()) continue;
            if (club.getFinance().getBalance() < median * SAVING_SHARE) {
                cutOneLevel(club);
                continue;
            }
            ClubFacility facility = chooseUpgrade(club, Math.round(median * BUILD_SHARE));
            if (facility != null) club.startFacilityUpgrade(facility);
        }
    }

    /** Clube perto do vermelho corta um nível por mês até voltar a respirar. */
    public static void processMonthly(League league) {
        if (league == null) return;
        for (Club club : league.getClubs()) {
            if (club.isUserControlled() || !inTrouble(club)) continue;
            cutOneLevel(club);
        }
    }

    private static void cutOneLevel(Club club) {
        ClubFacility cut = null;
        for (ClubFacility facility : new ClubFacility[]{ClubFacility.SCOUTING, ClubFacility.MEDICAL, ClubFacility.TRAINING}) {
            if (!club.getFacilities().canReduce(facility)) continue;
            if (cut == null || club.getFacilityLevel(facility) > club.getFacilityLevel(cut)) cut = facility;
        }
        if (cut != null) club.reduceFacility(cut);
    }

    private static long medianBalance(League league) {
        long[] balances = league.getClubs().stream().mapToLong(club -> club.getFinance().getBalance()).sorted().toArray();
        return balances.length == 0 ? 0L : Math.max(0L, balances[balances.length / 2]);
    }

    static boolean inTrouble(Club club) {
        ClubFinance finance = club.getFinance();
        return finance.getBalance() < finance.getTotalMonthlyExpenses() * CRISIS_MONTHS;
    }

    /**
     * Só constrói quem continua perto da mediana de caixa da liga depois da obra,
     * para a estrutura não afundar os clubes menores, e fecha o ano no azul
     * já com a manutenção nova. A tradição limita o nível; passar dela em um
     * degrau exige sobra de caixa. O scouting serve ao usuário no Draft, então a
     * IA prioriza treinamento e medicina.
     */
    static ClubFacility chooseUpgrade(Club club, long leagueReserve) {
        ClubFacilities facilities = club.getFacilities();
        ClubFinance finance = club.getFinance();
        long annualResult = finance.getTotalAnnualRevenue() - finance.getTotalMonthlyExpenses() * 12L;
        ClubFacility best = null;
        for (ClubFacility facility : new ClubFacility[]{ClubFacility.TRAINING, ClubFacility.MEDICAL}) {
            if (!facilities.canUpgrade(facility)) continue;
            int level = facilities.getLevel(facility);
            int ceiling = ClubFacilities.traditionOf(club, facility)
                + (finance.getBalance() > SolidarityFundService.getFreeReserve() ? 1 : 0);
            if (level >= ceiling) continue;
            long upkeep = facility.getAnnualCost(level + 1) - facility.getAnnualCost(level);
            if (annualResult < upkeep) continue;
            long reserve = Math.max(leagueReserve, finance.getTotalMonthlyExpenses() * RESERVE_MONTHS);
            if (finance.getBalance() - ClubFacility.getUpgradeCost(level) < reserve) continue;
            if (best == null || level < facilities.getLevel(best)) best = facility;
        }
        return best;
    }
}
