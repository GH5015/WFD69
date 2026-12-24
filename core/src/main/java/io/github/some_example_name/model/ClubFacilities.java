package io.github.some_example_name.model;

import java.util.EnumMap;
import java.util.Map;

/** Nível e obras das três estruturas de um clube. */
public final class ClubFacilities implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private static final int NEUTRAL_LEVEL = 3;
    /** Caixa médio das franquias fundadoras em 1969. */
    static final long FOUNDING_AVERAGE_CASH = 32_000_000L;

    private final Map<ClubFacility, Integer> levels = new EnumMap<>(ClubFacility.class);
    private final Map<ClubFacility, Integer> daysRemaining = new EnumMap<>(ClubFacility.class);

    ClubFacilities() {
        for (ClubFacility facility : ClubFacility.values()) levels.put(facility, NEUTRAL_LEVEL);
    }

    /**
     * Nível inicial: a tradição do clube em cada área e o caixa. Um clube rico
     * tem uma estrutura de ponta na sua maior tradição; um clube sem caixa não
     * consegue sustentar nem a estrutura que a própria história pediria.
     */
    static ClubFacilities fromHistory(Club club, long balance, double averageBalance) {
        ClubProfile profile = ClubProfile.forClub(club);
        ClubFacilities facilities = new ClubFacilities();
        boolean rich = balance >= averageBalance * 1.5d, poor = balance < averageBalance * .35d;
        ClubFacility tradition = profile.trainingRating >= profile.medicalRating
            && profile.trainingRating >= profile.academyRating ? ClubFacility.TRAINING
            : profile.medicalRating >= profile.academyRating ? ClubFacility.MEDICAL : ClubFacility.SCOUTING;
        for (ClubFacility facility : ClubFacility.values()) {
            int level = tradition(profile, facility) - 1 + (rich && facility == tradition ? 1 : 0) - (poor ? 1 : 0);
            facilities.levels.put(facility, ClubFacility.clamp(level));
        }
        return facilities;
    }

    private static int tradition(ClubProfile profile, ClubFacility facility) {
        return facility == ClubFacility.TRAINING ? profile.trainingRating
            : facility == ClubFacility.MEDICAL ? profile.medicalRating : profile.academyRating;
    }

    /** Nota histórica do clube naquela área, de 3 a 5. */
    static int traditionOf(Club club, ClubFacility facility) { return tradition(ClubProfile.forClub(club), facility); }

    /** Carreiras anteriores às estruturas: compara o caixa atual com a média da própria liga. */
    public static boolean initializeMissing(League league) {
        double average = league.getClubs().stream().mapToLong(club -> club.getFinance().getBalance()).average().orElse(0d);
        boolean created = false;
        for (Club club : league.getClubs()) {
            if (club.hasFacilities()) continue;
            club.setFacilities(fromHistory(club, club.getFinance().getBalance(), Math.max(1d, average)));
            created = true;
        }
        return created;
    }

    public int getLevel(ClubFacility facility) { return levels.getOrDefault(facility, NEUTRAL_LEVEL); }
    public int getDaysRemaining(ClubFacility facility) { return daysRemaining.getOrDefault(facility, 0); }
    public boolean isUpgrading(ClubFacility facility) { return getDaysRemaining(facility) > 0; }

    public boolean canUpgrade(ClubFacility facility) {
        return !isUpgrading(facility) && getLevel(facility) < ClubFacility.MAX_LEVEL;
    }

    public boolean canReduce(ClubFacility facility) {
        return !isUpgrading(facility) && getLevel(facility) > ClubFacility.MIN_LEVEL;
    }

    boolean startUpgrade(ClubFacility facility, ClubFinance finance) {
        int level = getLevel(facility);
        if (!canUpgrade(facility) || !finance.spend(ClubFacility.getUpgradeCost(level))) return false;
        daysRemaining.put(facility, ClubFacility.getUpgradeDays(level));
        return true;
    }

    /** Vale na hora e não devolve o dinheiro da obra. */
    boolean reduce(ClubFacility facility) {
        if (!canReduce(facility)) return false;
        levels.put(facility, getLevel(facility) - 1);
        return true;
    }

    /** Avança as obras em um dia e devolve a estrutura entregue, se houver. */
    ClubFacility advanceDay() {
        ClubFacility delivered = null;
        for (ClubFacility facility : ClubFacility.values()) {
            int days = getDaysRemaining(facility);
            if (days <= 0) continue;
            daysRemaining.put(facility, days - 1);
            if (days == 1) {
                levels.put(facility, ClubFacility.clamp(getLevel(facility) + 1));
                delivered = facility;
            }
        }
        return delivered;
    }

    void setLevel(ClubFacility facility, int level) { levels.put(facility, ClubFacility.clamp(level)); }
}
