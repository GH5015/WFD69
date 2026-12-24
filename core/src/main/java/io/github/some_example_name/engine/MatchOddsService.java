package io.github.some_example_name.engine;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Probabilidades pré-jogo calculadas a partir da escalação realmente disponível. */
public final class MatchOddsService {
    private static final int MAX_GOALS = 10;

    public static final class Probabilities {
        public final int homeWinPercent;
        public final int drawPercent;
        public final int awayWinPercent;
        public final double homeExpectedGoals;
        public final double awayExpectedGoals;

        private Probabilities(int homeWinPercent, int drawPercent, int awayWinPercent,
                              double homeExpectedGoals, double awayExpectedGoals) {
            this.homeWinPercent = homeWinPercent;
            this.drawPercent = drawPercent;
            this.awayWinPercent = awayWinPercent;
            this.homeExpectedGoals = homeExpectedGoals;
            this.awayExpectedGoals = awayExpectedGoals;
        }

        public int[] asPercentages() {
            return new int[] {homeWinPercent, drawPercent, awayWinPercent};
        }
    }

    private static final class TeamSnapshot {
        double overall;
        double attack;
        double midfield;
        double defense;
        double form;
    }

    private MatchOddsService() { }

    public static Probabilities calculate(Club home, Club away) {
        return calculate(home, away, false);
    }

    /** @param neutralVenue true na final, disputada em sede sorteada */
    public static Probabilities calculate(Club home, Club away, boolean neutralVenue) {
        TeamSnapshot homeTeam = snapshot(home);
        TeamSnapshot awayTeam = snapshot(away);

        double formDifference = homeTeam.form - awayTeam.form;
        double homeLogStrength =
            (homeTeam.attack - awayTeam.defense) / 48d
                + (homeTeam.midfield - awayTeam.midfield) / 110d
                + (homeTeam.overall - awayTeam.overall) / 150d
                + formDifference / 35d
                + (neutralVenue ? 0d : .08d);
        double awayLogStrength =
            (awayTeam.attack - homeTeam.defense) / 48d
                + (awayTeam.midfield - homeTeam.midfield) / 110d
                + (awayTeam.overall - homeTeam.overall) / 150d
                - formDifference / 35d
                - (neutralVenue ? 0d : .04d);

        double homeExpectedGoals = clamp((neutralVenue ? 1.275d : 1.35d) * Math.exp(homeLogStrength), .25d, 3.60d);
        double awayExpectedGoals = clamp((neutralVenue ? 1.275d : 1.20d) * Math.exp(awayLogStrength), .25d, 3.60d);
        double[] raw = poissonOutcomes(homeExpectedGoals, awayExpectedGoals, 0);
        int[] percentages = roundedPercentages(raw);
        return new Probabilities(percentages[0], percentages[1], percentages[2],
            homeExpectedGoals, awayExpectedGoals);
    }

    /**
     * Chances de quem vence a partir de agora: placar atual somado ao que ainda
     * pode acontecer no tempo restante, com o xG já criado e as expulsões.
     */
    public static Probabilities live(Match match, int minute) {
        Probabilities start = calculate(match.getHomeTeam(), match.getAwayTeam(), match.isFinalMatch());
        double played = clamp(minute / 90d, 0d, 1d), remaining = 1d - played;
        // Quanto mais jogo jogado, mais o que se viu em campo pesa sobre o favoritismo.
        double observed = played * .45d;
        double homeRate = start.homeExpectedGoals * (1d - observed)
            + (played > 0d ? match.getHomeXG() / Math.max(.25d, played) : 0d) * observed;
        double awayRate = start.awayExpectedGoals * (1d - observed)
            + (played > 0d ? match.getAwayXG() / Math.max(.25d, played) : 0d) * observed;
        double flow = match.getFlow().getMomentum() * .18d;
        double homeLeft = clamp(homeRate * (1d + flow), .15d, 4.5d) * remaining;
        double awayLeft = clamp(awayRate * (1d - flow), .15d, 4.5d) * remaining;
        double[] raw = poissonOutcomes(homeLeft, awayLeft, match.getHomeGoals() - match.getAwayGoals());
        int[] percentages = roundedPercentages(raw);
        return new Probabilities(percentages[0], percentages[1], percentages[2], homeLeft, awayLeft);
    }

    private static TeamSnapshot snapshot(Club club) {
        TeamSnapshot result = new TeamSnapshot();
        if (club == null) {
            result.overall = result.attack = result.midfield = result.defense = 60d;
            return result;
        }

        Map<Player, String> assignedPositions = new HashMap<>();
        List<Player> lineup = availableLineup(club, assignedPositions);
        if (lineup.isEmpty()) {
            result.overall = result.attack = result.midfield = result.defense = 45d;
            return result;
        }

        double overallTotal = 0d;
        double attackTotal = 0d, attackWeight = 0d;
        double midfieldTotal = 0d, midfieldWeight = 0d;
        double defenseTotal = 0d, defenseWeight = 0d;
        double goalkeeper = 35d;

        for (Player player : lineup) {
            String assigned = assignedPositions.get(player);
            String role = assigned != null ? assigned : player.getPosition();
            int effectiveOverall = assigned != null
                ? player.getEffectiveOverallForPosition(assigned)
                : player.getEffectiveOverall();
            double condition = conditionFactor(player);
            double adjustedOverall = effectiveOverall * condition;
            TechnicalAttributes attributes = player.getTechnicalAttributes();
            int attack = attributes != null ? attributes.getAtaque() : effectiveOverall;
            int passing = attributes != null ? attributes.getPasse() : effectiveOverall;
            int defense = attributes != null ? attributes.getDefesa() : effectiveOverall;
            int physical = attributes != null ? attributes.getFisico() : effectiveOverall;
            int dribbling = attributes != null ? attributes.getDrible() : effectiveOverall;

            overallTotal += adjustedOverall;
            double attackingWeight = attackingWeight(role);
            attackTotal += ((attack * .60d + dribbling * .20d + effectiveOverall * .20d) * condition)
                * attackingWeight;
            attackWeight += attackingWeight;

            double middleWeight = midfieldWeight(role);
            midfieldTotal += ((passing * .55d + dribbling * .20d + defense * .10d
                + effectiveOverall * .15d) * condition) * middleWeight;
            midfieldWeight += middleWeight;

            double defendingWeight = defendingWeight(role);
            defenseTotal += ((defense * .60d + physical * .18d + passing * .07d
                + effectiveOverall * .15d) * condition) * defendingWeight;
            defenseWeight += defendingWeight;

            if ("GK".equals(role) || player.getPrimaryPosition() == Position.GK) {
                int goalkeeperAttribute = attributes != null ? attributes.getGoleiro() : effectiveOverall;
                goalkeeper = (goalkeeperAttribute * .72d + effectiveOverall * .28d) * condition;
            }
        }

        int missingPlayers = Math.max(0, 11 - lineup.size());
        result.overall = overallTotal / lineup.size() - missingPlayers * 3.0d;
        result.attack = weightedAverage(attackTotal, attackWeight, result.overall) - missingPlayers * 2.4d;
        result.midfield = weightedAverage(midfieldTotal, midfieldWeight, result.overall) - missingPlayers * 2.7d;
        double outfieldDefense = weightedAverage(defenseTotal, defenseWeight, result.overall);
        result.defense = outfieldDefense * .78d + goalkeeper * .22d - missingPlayers * 3.0d;

        TacticalModifiers tactics = TacticalEngine.calculateModifiers(
            club.getTempo(), club.getMentalityValue(), club.getPassing(), club.getWidth(), club.getPressure());
        result.attack *= clamp(tactics.attackMultiplier, .94d, 1.06d);
        result.midfield *= clamp(tactics.possessionMultiplier * tactics.passRetentionMultiplier, .94d, 1.06d);
        result.defense *= clamp(tactics.defenseMultiplier * tactics.defensiveCoverageMultiplier, .94d, 1.06d);
        result.form = Math.min(5, club.getWinStreak()) * .65d
            - Math.min(4, club.getLossStreak()) * .85d;
        return result;
    }

    private static List<Player> availableLineup(Club club, Map<Player, String> assignedPositions) {
        List<Player> lineup = new ArrayList<>();
        Set<Player> seen = new HashSet<>();
        Formation formation = club.getFormation();
        List<String> slots = formation != null ? formation.getPositionSlots() : null;
        List<Map.Entry<Integer, Player>> tacticalEntries = new ArrayList<>(club.getTacticsMap().entrySet());
        tacticalEntries.sort(Comparator.comparingInt(Map.Entry::getKey));
        for (Map.Entry<Integer, Player> entry : tacticalEntries) {
            Player player = entry.getValue();
            if (player == null || !player.canPlay() || !seen.add(player)) continue;
            lineup.add(player);
            int slot = entry.getKey();
            if (slots != null && slot >= 0 && slot < slots.size()) assignedPositions.put(player, slots.get(slot));
        }
        if (lineup.isEmpty()) {
            for (Player player : club.getStartingXI()) {
                if (player != null && player.canPlay() && seen.add(player)) lineup.add(player);
            }
        }

        List<Player> reserves = new ArrayList<>(club.getSquad());
        reserves.sort(Comparator.comparingInt(Player::getEffectiveOverall).reversed());
        for (Player player : reserves) {
            if (lineup.size() >= 11) break;
            if (player != null && player.canPlay() && seen.add(player)) lineup.add(player);
        }
        return lineup;
    }

    private static double conditionFactor(Player player) {
        double fatigue = .88d + Math.max(0, Math.min(100, player.getFatigue())) * .0012d;
        // Moral não concede Overall virtual; níveis críticos só retiram consistência.
        int moraleValue = Math.max(0, Math.min(100, player.getMorale()));
        double morale = moraleValue >= 40 ? 1d : .96d + moraleValue * .001d;
        return fatigue * morale;
    }

    private static double attackingWeight(String role) {
        if (role == null) return .35d;
        if (role.matches("ST|CF|LW|RW|CAM")) return 1d;
        if (role.matches("LM|RM|CM")) return .55d;
        if (role.matches("LWB|RWB|CDM")) return .30d;
        return .12d;
    }

    private static double midfieldWeight(String role) {
        if (role == null) return .45d;
        if (role.matches("CM|CAM|CDM|LM|RM")) return 1d;
        if (role.matches("LW|RW|LWB|RWB|CF")) return .58d;
        if (role.matches("LB|RB|CB")) return .30d;
        return .08d;
    }

    private static double defendingWeight(String role) {
        if (role == null) return .40d;
        if (role.matches("CB|LB|RB|LWB|RWB|CDM")) return 1d;
        if (role.matches("CM|LM|RM")) return .55d;
        if (role.matches("CAM|LW|RW|CF|ST")) return .20d;
        return .10d;
    }

    private static double weightedAverage(double total, double weight, double fallback) {
        return weight > 0d ? total / weight : fallback;
    }

    private static double[] poissonOutcomes(double homeExpectedGoals, double awayExpectedGoals, int homeLead) {
        double[] homeGoals = poissonProbabilities(homeExpectedGoals);
        double[] awayGoals = poissonProbabilities(awayExpectedGoals);
        double homeWin = 0d, draw = 0d, awayWin = 0d;
        for (int home = 0; home <= MAX_GOALS; home++) {
            for (int away = 0; away <= MAX_GOALS; away++) {
                double probability = homeGoals[home] * awayGoals[away];
                if (home + homeLead > away) homeWin += probability;
                else if (home + homeLead == away) draw += probability;
                else awayWin += probability;
            }
        }
        double total = homeWin + draw + awayWin;
        return new double[] {homeWin / total, draw / total, awayWin / total};
    }

    private static double[] poissonProbabilities(double expectedGoals) {
        double[] probabilities = new double[MAX_GOALS + 1];
        probabilities[0] = Math.exp(-expectedGoals);
        for (int goals = 1; goals < MAX_GOALS; goals++) {
            probabilities[goals] = probabilities[goals - 1] * expectedGoals / goals;
        }
        double accumulated = 0d;
        for (int goals = 0; goals < MAX_GOALS; goals++) accumulated += probabilities[goals];
        probabilities[MAX_GOALS] = Math.max(0d, 1d - accumulated);
        return probabilities;
    }

    private static int[] roundedPercentages(double[] values) {
        int[] result = new int[values.length];
        double[] fractions = new double[values.length];
        int assigned = 0;
        for (int index = 0; index < values.length; index++) {
            double exact = values[index] * 100d;
            result[index] = (int) Math.floor(exact);
            fractions[index] = exact - result[index];
            assigned += result[index];
        }
        while (assigned < 100) {
            int best = 0;
            for (int index = 1; index < fractions.length; index++) {
                if (fractions[index] > fractions[best]) best = index;
            }
            result[best]++;
            fractions[best] = -1d;
            assigned++;
        }
        return result;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
