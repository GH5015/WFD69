package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class SmartTradeEvaluator {

    /**
     * Calcula o valor real percebido por um clube específico ao receber um jogador.
     */
    public static long getPerceivedPlayerValue(Club receivingClub, Player player) {
        return perceived(receivingClub, player, -1);
    }

    public static long getPerceivedPlayerValue(Club receivingClub, Player player, int currentSeasonYear) {
        return TradeValueCache.value(receivingClub, player, currentSeasonYear,
            () -> perceived(receivingClub, player, currentSeasonYear));
    }

    /** A mesma conta de {@link #getPerceivedPlayerValue}, aberta em parcelas para a tela. */
    public static TradeValueBreakdown explain(Club receivingClub, Player player, int currentSeasonYear) {
        return TradeValueBreakdown.of(receivingClub, player, currentSeasonYear,
            TradeValueCalculator.factors(player, currentSeasonYear), clubFactors(receivingClub, player));
    }

    private static long perceived(Club receivingClub, Player player, int currentSeasonYear) {
        return Math.round(TradeValueCalculator.product(TradeValueCalculator.factors(player, currentSeasonYear))
            * TradeValueCalculator.product(clubFactors(receivingClub, player)));
    }

    /** Encaixe, projeto, peso no elenco atual e raridade, nesta ordem. */
    private static double[] clubFactors(Club receivingClub, Player player) {
        boolean own = player.getCurrentClub() == receivingClub;
        return new double[]{
            own ? retentionNeed(receivingClub, player) : arrivalNeed(receivingClub, player),
            phaseMultiplier(receivingClub, player),
            own ? TradeRosterImpactEvaluator.getRetentionPremium(receivingClub, player) : 1d,
            player.getOverall() >= 92 ? 1.12d : 1d
        };
    }

    private static double retentionNeed(Club club, Player player) {
        switch (ClubNeedEvaluator.calculateNeedAfterRemoving(club, player)) {
            case 5: return 1.28d;
            case 4: return 1.16d;
            case 3: return 1.05d;
            case 2: return 1d;
            default: return 0.95d;
        }
    }

    /** A carência da posição diz se o clube procura; o ganho sobre o titular diz quanto isso muda o time. */
    private static double arrivalNeed(Club club, Player player) {
        Map<String, Integer> needs = ClubNeedEvaluator.calculatePositionNeeds(club);
        int stars = needs.getOrDefault(player.getPosition(), 3);
        if (player.getSecondaryPosition() != null) {
            // A segunda posição ajuda, mas vale menos que a de origem.
            stars = Math.max(stars, needs.getOrDefault(player.getSecondaryPosition().name(), 1) - 1);
        }
        double scarcity = stars >= 5 ? 1.24d : stars == 4 ? 1.13d : stars == 3 ? 1.03d : stars == 2 ? 0.90d : 0.78d;
        int best = TradeRosterImpactEvaluator.getExpectedReplacementOverall(club, player);
        // Quem chega para compor elenco perde pouco: quase toda troca real passa por reservas.
        double upgrade = best <= 0 ? 10d : player.getOverall() - best;
        return scarcity * (1d + Math.max(-0.08d, Math.min(0.14d, upgrade * 0.016d)));
    }

    private static double phaseMultiplier(Club receivingClub, Player player) {
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(receivingClub);

        // 2. Multiplicador do Momento da Franquia
        double phaseMultiplier = 1.0;
        switch (phase) {
            case CONTENDER:
                if (player.getOverall() >= 88 && player.getAge() <= 32) phaseMultiplier = 1.30;
                else if (player.getOverall() >= 84) phaseMultiplier = 1.18;
                else if (player.getAge() <= 21 && player.getOverall() < 76) phaseMultiplier = 0.72;
                break;

            case BUYER:
                if (player.getOverall() >= 84 && player.getAge() <= 29) phaseMultiplier = 1.20;
                else if (player.getOverall() >= 80 && player.getAge() <= 27) phaseMultiplier = 1.12;
                else if (player.getAge() >= 32) phaseMultiplier = 0.80;
                break;

            case SELLER:
                if (player.getAge() <= 23 && player.getTruePotential() - player.getOverall() >= 6) phaseMultiplier = 1.28;
                else if (player.getAge() >= 31) phaseMultiplier = 0.86;
                break;

            case REBUILDING:
                if (player.getAge() <= 21 && player.getTruePotential() >= 86) phaseMultiplier = 1.55;
                else if (player.getAge() <= 23 || player.getTruePotential() >= 88) phaseMultiplier = 1.34;
                else if (player.getAge() >= 31) phaseMultiplier = 0.68;
                else if (player.getAge() >= 29) phaseMultiplier = 0.80;
                break;
        }

        // 3. Fator Reputação do Clube vs Atração de Superstars
        if (receivingClub.getReputation() < 60 && player.getOverall() >= 85) {
            phaseMultiplier *= 1.10;
        }

        return phaseMultiplier;
    }

    /**
     * Calcula o valor percebido total de um pacote completo (Jogadores + Picks).
     */
    public static long calculateTotalPerceivedValue(Club evaluatingClub, List<Player> players, List<DraftPick> picks, int currentSeasonYear) {
        List<Long> playerValues = new ArrayList<>();
        for (Player player : players) {
            playerValues.add(getPerceivedPlayerValue(evaluatingClub, player, currentSeasonYear));
        }
        List<Long> pickValues = new ArrayList<>();
        for (DraftPick pick : picks) {
            pickValues.add(DraftPickEvaluator.getPerceivedPickValue(evaluatingClub, pick, currentSeasonYear));
        }
        return combineValues(playerValues, pickValues);
    }

    private static final double[] PLAYER_WEIGHTS = {1d, 0.68d, 0.50d, 0.38d, 0.30d};
    private static final double[] PICK_WEIGHTS = {1d, 0.88d, 0.78d, 0.70d, 0.64d};

    /**
     * Vários reservas não substituem uma estrela e ainda consomem vagas
     * de elenco. Cada ativo adicional sofre retorno decrescente.
     */
    static long combineValues(List<Long> playerValues, List<Long> pickValues) {
        return weighted(playerValues, PLAYER_WEIGHTS) + weighted(pickValues, PICK_WEIGHTS);
    }

    private static long weighted(List<Long> values, double[] weights) {
        List<Long> sorted = new ArrayList<>(values);
        sorted.sort(Comparator.reverseOrder());
        long total = 0L;
        for (int i = 0; i < sorted.size(); i++) {
            total += Math.round(sorted.get(i) * weights[Math.min(i, weights.length - 1)]);
        }
        return total;
    }
}
