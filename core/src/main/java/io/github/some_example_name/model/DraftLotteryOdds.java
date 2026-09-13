package io.github.some_example_name.model;

import java.util.*;

/** Chances exatas de uma ou mais picks alcançarem as faixas sorteadas, sem reposição. */
public final class DraftLotteryOdds {
    private DraftLotteryOdds() { }
    public static double topThree(Map<Club, ? extends Number> weights, Collection<Club> targets) {
        return topPicks(weights, targets, 3);
    }
    public static double topFour(Map<Club, ? extends Number> weights, Collection<Club> targets) {
        return topPicks(weights, targets, 4);
    }
    private static double topPicks(Map<Club, ? extends Number> weights, Collection<Club> targets, int picks) {
        List<Club> clubs = new ArrayList<>(weights.keySet());
        double total = 0;
        for (Number weight : weights.values()) total += weight.doubleValue();
        return probability(clubs, weights, new HashSet<>(targets), new HashSet<>(), total, picks);
    }
    private static double probability(List<Club> clubs, Map<Club, ? extends Number> weights, Set<Club> targets,
                                      Set<Club> drawn, double total, int remaining) {
        if (remaining == 0 || total <= 0) return 0;
        double chance = 0;
        for (Club club : clubs) {
            if (drawn.contains(club)) continue;
            double weight = weights.get(club).doubleValue();
            if (weight <= 0) continue;
            double branch = weight / total;
            if (targets.contains(club)) chance += branch;
            else {
                drawn.add(club);
                chance += branch * probability(clubs, weights, targets, drawn, total - weight, remaining - 1);
                drawn.remove(club);
            }
        }
        return chance;
    }
}
