package io.github.some_example_name.engine;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DevelopmentCurve;
import io.github.some_example_name.model.DevelopmentFocus;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.model.StaffImpact;

import java.util.Random;

/** Aplica a evolução semanal dos atletas a partir de idade, uso e desempenho. */
public class DevelopmentEngine {
    private final Random random = new Random();

    public void updateWeekly(League league) {
        if (league == null) return;

        for (Club club : league.getClubs()) {
            for (Player player : club.getSquad()) {
                updateWeekly(player, league.getCurrentSeason(), club.getStaffLevel(StaffRole.COACH), club.getStaffLevel(StaffRole.DEVELOPMENT_DIRECTOR));
            }
        }
    }

    public void updateWeekly(Player player, int season) {
        updateWeekly(player, season, 3, 3);
    }

    private void updateWeekly(Player player, int season, int coachStars, int developmentDirectorStars) {
        if (player == null) return;

        int gap = Math.max(0, player.getTruePotential() - player.getOverall());
        boolean declining = player.getAge() >= 32 && random.nextDouble() < (0.20d + ((player.getAge() - 32) * 0.12d));
        double growth;

        if (declining) {
            growth = -0.035d * (1d + ((player.getAge() - 32) * 0.25d));
            if (player.getFatigue() < 55) growth *= 1.35d;
        } else {
            growth = 0.055d * (gap / 10d) * ageFactor(player.getAge());
            growth *= playingTimeDevelopmentFactor(player);
            growth *= performanceFactor(player);
            growth *= fatigueFactor(player);
            growth *= curveFactor(player.getDevelopmentCurve(), player.getAge());
            growth *= StaffImpact.developmentMultiplier(coachStars, developmentDirectorStars);
            growth *= 0.88d + (random.nextDouble() * 0.24d);
            if (player.isInjured()) growth *= 0.35d;
            if (gap == 0 || player.getAge() > 33) growth = 0d;
        }

        double[] weights = focusWeights(player.getDevelopmentFocus());
        player.applyDevelopmentGrowth(
            growth * weights[0],
            growth * weights[1],
            growth * weights[2],
            growth * weights[3],
            growth * weights[4],
            growth * (player.getPrimaryPosition().isGoalkeeper() ? 1.8d : 0.30d)
        );
        player.recordDevelopmentYear(season);
    }

    private double ageFactor(int age) {
        if (age <= 19) return 1.28d;
        if (age <= 23) return 1.06d;
        if (age <= 27) return 0.68d;
        if (age <= 30) return 0.32d;
        return 0.10d;
    }

    /**
     * Experiência competitiva necessária para transformar potencial em
     * atributos. Aparições contam, mas são ponderadas pelos minutos: uma
     * entrada curta desenvolve menos que uma partida completa.
     */
    static double playingTimeDevelopmentFactor(Player player) {
        int appearances = Math.max(0, player.getSeasonAppearances());
        int minutes = Math.max(0, player.getSeasonMinutes());

        if (appearances == 0) {
            // O treino mantém algum progresso, especialmente em atletas já
            // maduros, mas jovens sem jogos ficam bem atrás dos utilizados.
            if (player.getAge() <= 23) return 0.30d;
            if (player.getAge() <= 27) return 0.42d;
            return 0.55d;
        }

        double fullMatchEquivalents = Math.min(appearances, minutes / 90d);
        double meaningfulMatches = appearances * 0.40d + fullMatchEquivalents * 0.60d;
        double factor;
        if (meaningfulMatches < 2d) factor = 0.50d;
        else if (meaningfulMatches < 5d) factor = 0.70d;
        else if (meaningfulMatches < 9d) factor = 0.90d;
        else if (meaningfulMatches < 14d) factor = 1.08d;
        else if (meaningfulMatches < 20d) factor = 1.22d;
        else factor = 1.35d;

        double minutesPerAppearance = minutes / (double) appearances;
        if (minutesPerAppearance >= 75d) factor += 0.08d;
        else if (minutesPerAppearance >= 55d) factor += 0.04d;
        else if (minutesPerAppearance < 25d) factor -= 0.08d;
        return Math.max(0.30d, Math.min(1.43d, factor));
    }

    private double performanceFactor(Player player) {
        if (player.getSeasonRatingMatches() == 0) return 1.0d;
        double rating = player.getSeasonAverageRating();
        if (rating >= 7.5d) return 1.12d;
        if (rating >= 7.0d) return 1.06d;
        if (rating < 6.0d) return 0.92d;
        return 1.0d;
    }

    private double fatigueFactor(Player player) {
        return 0.62d + (0.42d * player.getFatigue() / 100d);
    }

    private double curveFactor(DevelopmentCurve curve, int age) {
        switch (curve) {
            case EARLY:
                return age <= 22 ? 1.16d : 0.88d;
            case LATE:
                return age >= 23 && age <= 29 ? 1.15d : 0.85d;
            case VOLATILE:
                return 0.80d + (random.nextDouble() * 0.42d);
            default:
                return 1.0d;
        }
    }

    private double[] focusWeights(DevelopmentFocus focus) {
        switch (focus) {
            case ATTACK:
                return new double[] { 1.85d, 1.12d, 0.72d, 0.92d, 1.15d };
            case PASSING:
                return new double[] { 1.00d, 1.85d, 0.78d, 0.88d, 1.20d };
            case DEFENSE:
                return new double[] { 0.72d, 0.85d, 1.85d, 1.15d, 0.72d };
            case PHYSICAL:
                return new double[] { 1.12d, 0.78d, 1.10d, 1.85d, 0.78d };
            case DRIBBLING:
                return new double[] { 1.16d, 1.10d, 0.70d, 0.86d, 1.85d };
            default:
                return new double[] { 1d, 1d, 1d, 1d, 1d };
        }
    }
}
