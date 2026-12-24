package io.github.some_example_name.model;

/** Estruturas do clube: definem quanto da qualidade de cada profissional aparece. */
public enum ClubFacility {
    TRAINING("Centro de treinamento", new long[]{1_600_000L, 2_800_000L, 4_000_000L, 5_600_000L, 7_600_000L}),
    MEDICAL("Departamento médico", new long[]{2_000_000L, 3_500_000L, 5_000_000L, 7_000_000L, 9_500_000L}),
    SCOUTING("Central de prospecção", new long[]{1_200_000L, 2_100_000L, 3_000_000L, 4_200_000L, 5_700_000L});

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;
    /** Custo e prazo para chegar ao nível 2, 3, 4 e 5. */
    private static final long[] UPGRADE_COST = {3_000_000L, 5_000_000L, 9_000_000L, 16_000_000L};
    private static final int[] UPGRADE_DAYS = {60, 120, 180, 240};

    private final String label;
    private final long[] annualCost;

    ClubFacility(String label, long[] annualCost) {
        this.label = label;
        this.annualCost = annualCost;
    }

    public String getLabel() { return label; }

    /** Manutenção anual em valores da época. */
    public long getAnnualCost(int level) { return LeagueEconomy.scale(annualCost[clamp(level) - 1]); }

    /** Obra para sair do nível informado; zero no nível máximo. */
    public static long getUpgradeCost(int fromLevel) {
        return fromLevel >= MAX_LEVEL ? 0L : LeagueEconomy.scale(UPGRADE_COST[clamp(fromLevel) - 1]);
    }

    public static int getUpgradeDays(int fromLevel) {
        return fromLevel >= MAX_LEVEL ? 0 : UPGRADE_DAYS[clamp(fromLevel) - 1];
    }

    static int clamp(int level) { return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level)); }

    /** Estrutura ligada a cada cargo; o treinador depende só da própria qualidade. */
    public static ClubFacility forRole(StaffRole role) {
        switch (role) {
            case SCOUT: return SCOUTING;
            case DOCTOR: return MEDICAL;
            case FITNESS_COACH:
            case DEVELOPMENT_DIRECTOR: return TRAINING;
            default: return null;
        }
    }
}
