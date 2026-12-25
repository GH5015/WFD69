package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encontra os onze que rendem mais juntos. A nota de cada atleta em cada vaga é a média entre o nível
 * dele naquela posição e a condição física; a combinação das onze vagas é resolvida de uma vez só,
 * para que preencher uma posição não estrague outra.
 */
public final class BestLineup {
    /** Peso da condição física na média; o restante é o nível na posição. */
    public static final double CONDITION_SHARE = .15d;
    /** Abaixo disto o risco de lesão e a queda no segundo tempo pesam mais. */
    private static final int EXHAUSTED = 60;
    private static final double EXHAUSTION_PENALTY = .15d;
    private static final double NATURAL = 1.2d, SECONDARY = .7d, RELATED = .25d;
    private static final double EMPTY = -1_000d;

    public static final class Choice {
        /** Vaga e titular; vagas sem ninguém disponível não aparecem. */
        public final Map<Integer, Player> players = new HashMap<>();
        public double score;
    }

    private final List<Player> available = new ArrayList<>();
    private final Map<String, double[]> scores = new HashMap<>();
    private final boolean conditionMatters;

    public BestLineup(List<Player> squad) { this(squad, true); }

    private BestLineup(List<Player> squad, boolean conditionMatters) {
        this.conditionMatters = conditionMatters;
        for (Player player : squad) if (player != null && player.canPlay() && !available.contains(player)) available.add(player);
    }

    /** Titulares que só ficaram fora do melhor time por causa do cansaço. */
    public static List<Player> rested(List<Player> squad, Formation formation) {
        List<Player> result = new ArrayList<>(new BestLineup(squad, false).pick(formation).players.values());
        result.removeAll(new BestLineup(squad).pick(formation).players.values());
        result.removeIf(player -> player.getFatigue() >= 90);
        result.sort((a, b) -> Integer.compare(b.getOverall(), a.getOverall()));
        return result;
    }

    /** Nota do atleta na vaga, na escala do Overall. */
    public static double rate(Player player, String position) { return rate(player, position, true); }

    private static double rate(Player player, String position, boolean conditionMatters) {
        double level = player.getEffectiveOverallForPosition(position) + player.getOverall() * .01d + affinity(player, position);
        if (!conditionMatters) return level;
        int condition = player.getFatigue();
        return level * (1d - CONDITION_SHARE) + condition * CONDITION_SHARE - Math.max(0, EXHAUSTED - condition) * EXHAUSTION_PENALTY;
    }

    private static double affinity(Player player, String target) {
        String primary = player.getPrimaryPosition() == null ? "" : player.getPrimaryPosition().name();
        String secondary = player.getSecondaryPosition() == null ? "" : player.getSecondaryPosition().name();
        return primary.equalsIgnoreCase(target) ? NATURAL : secondary.equalsIgnoreCase(target) ? SECONDARY
            : isRelatedPosition(primary, target) ? RELATED : 0d;
    }

    public Choice pick(Formation formation) {
        Choice choice = new Choice();
        List<String> slots = formation.getPositionSlots();
        int size = Math.min(11, slots.size());
        double[][] table = new double[size][];
        for (int slot = 0; slot < size; slot++) table[slot] = scores.computeIfAbsent(slots.get(slot), this::rateAll);
        int[] chosen = assign(table, Math.max(size, available.size()));
        for (int slot = 0; slot < size; slot++) {
            if (chosen[slot] < available.size()) {
                choice.players.put(slot, available.get(chosen[slot]));
                choice.score += table[slot][chosen[slot]];
            } else choice.score += EMPTY;
        }
        return choice;
    }

    private double[] rateAll(String position) {
        double[] result = new double[available.size()];
        for (int index = 0; index < result.length; index++) result[index] = rate(available.get(index), position, conditionMatters);
        return result;
    }

    /** Método húngaro: a coluna escolhida para cada linha com a maior soma possível. */
    private static int[] assign(double[][] value, int columns) {
        int rows = value.length;
        double[] rowPrice = new double[rows + 1], columnPrice = new double[columns + 1];
        int[] owner = new int[columns + 1], previous = new int[columns + 1];
        for (int row = 1; row <= rows; row++) {
            owner[0] = row;
            int column = 0;
            double[] slack = new double[columns + 1];
            boolean[] visited = new boolean[columns + 1];
            Arrays.fill(slack, Double.MAX_VALUE);
            do {
                visited[column] = true;
                int current = owner[column], next = 0;
                double step = Double.MAX_VALUE;
                for (int j = 1; j <= columns; j++) {
                    if (visited[j]) continue;
                    double[] line = value[current - 1];
                    double cost = -(j <= line.length ? line[j - 1] : EMPTY) - rowPrice[current] - columnPrice[j];
                    if (cost < slack[j]) { slack[j] = cost; previous[j] = column; }
                    if (slack[j] < step) { step = slack[j]; next = j; }
                }
                for (int j = 0; j <= columns; j++) {
                    if (visited[j]) { rowPrice[owner[j]] += step; columnPrice[j] -= step; }
                    else slack[j] -= step;
                }
                column = next;
            } while (owner[column] != 0);
            while (column != 0) {
                owner[column] = owner[previous[column]];
                column = previous[column];
            }
        }
        int[] result = new int[rows];
        for (int j = 1; j <= columns; j++) if (owner[j] != 0) result[owner[j] - 1] = j - 1;
        return result;
    }

    private static boolean isRelatedPosition(
        String playerPosition,
        String targetPosition
    ) {
        if (
            playerPosition == null ||
            targetPosition == null
        ) {
            return false;
        }

        String from =
            playerPosition
                .trim()
                .toUpperCase();

        String to =
            targetPosition
                .trim()
                .toUpperCase();

        if (from.equals(to)) {
            return true;
        }

        // Goleiro nunca é adaptado para a linha ou vice-versa.
        if (
            from.equals("GK") ||
            to.equals("GK")
        ) {
            return false;
        }

        switch (from) {
            case "LB":
                return
                    to.equals("LWB") ||
                    to.equals("LM");

            case "LWB":
                return
                    to.equals("LB") ||
                    to.equals("LM") ||
                    to.equals("LW");

            case "RB":
                return
                    to.equals("RWB") ||
                    to.equals("RM");

            case "RWB":
                return
                    to.equals("RB") ||
                    to.equals("RM") ||
                    to.equals("RW");

            case "CB":
                return
                    to.equals("CDM");

            case "CDM":
                return
                    to.equals("CM") ||
                    to.equals("CB");

            case "CM":
                return
                    to.equals("CDM") ||
                    to.equals("CAM") ||
                    to.equals("LM") ||
                    to.equals("RM");

            case "CAM":
                return
                    to.equals("CM") ||
                    to.equals("CF");

            case "LM":
                return
                    to.equals("LW") ||
                    to.equals("CM") ||
                    to.equals("LWB");

            case "RM":
                return
                    to.equals("RW") ||
                    to.equals("CM") ||
                    to.equals("RWB");

            case "LW":
                return
                    to.equals("LM") ||
                    to.equals("CF");

            case "RW":
                return
                    to.equals("RM") ||
                    to.equals("CF");

            case "CF":
                return
                    to.equals("ST") ||
                    to.equals("CAM") ||
                    to.equals("LW") ||
                    to.equals("RW");

            case "ST":
                return
                    to.equals("CF");

            default:
                return false;
        }
    }
}
