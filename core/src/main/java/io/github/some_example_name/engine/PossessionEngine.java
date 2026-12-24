package io.github.some_example_name.engine;

import io.github.some_example_name.model.Club;
import java.util.Random;

public class PossessionEngine {
    /** Apoio da torcida e familiaridade com o campo na disputa pela bola. */
    static final double HOME_POSSESSION_FACTOR = 1.05d;
    /** Quanto a superioridade no meio pesa na divisão da posse. */
    private static final double DOMINANCE_EXPONENT = 1.5d;
    private static final double MINIMUM_CHANCE = .25d;

    private static final Random random = new Random();

    /**
     * Chance de o mandante ter a bola no minuto, proporcional à força dos
     * dois meios-campos. Um bônus tático aumenta a fatia de posse, mas nunca
     * garante a bola em quase todos os minutos.
     *
     * @param homeContext treinador, condição física/mental e mando, quando houver
     * @param awayContext treinador e condição física/mental do visitante
     */
    public static double homePossessionChance(
        Club home, TacticalModifiers homeMods, double homeContext,
        Club away, TacticalModifiers awayMods, double awayContext
    ) {
        double homePower = power(home, homeMods) * homeContext;
        double awayPower = power(away, awayMods) * awayContext;
        double homeShare = Math.pow(Math.max(1d, homePower), DOMINANCE_EXPONENT);
        double awayShare = Math.pow(Math.max(1d, awayPower), DOMINANCE_EXPONENT);
        double chance = homeShare / (homeShare + awayShare);
        return Math.max(MINIMUM_CHANCE, Math.min(1d - MINIMUM_CHANCE, chance));
    }

    /** Sorteia quem tem a bola no minuto. */
    public static Club determinePossession(Club home, Club away, double homeChance) {
        return random.nextDouble() < homeChance ? home : away;
    }

    private static double power(Club club, TacticalModifiers modifiers) {
        return club.getMidfieldRating() * modifiers.possessionMultiplier * modifiers.passRetentionMultiplier;
    }
}
