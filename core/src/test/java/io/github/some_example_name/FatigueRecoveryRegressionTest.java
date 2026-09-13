package io.github.some_example_name;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.StaffImpact;
import io.github.some_example_name.model.TechnicalAttributes;

public final class FatigueRecoveryRegressionTest {
    public static void main(String[] args) {
        Player normal = tiredPlayer();
        normal.recover(1, StaffImpact.fitnessRecoveryMultiplier(3));
        require(normal.getFatigue() >= 68 && normal.getFatigue() <= 70,
            "One rest day recovered too much condition: " + normal.getFatigue());

        normal.recover(2, StaffImpact.fitnessRecoveryMultiplier(3));
        require(normal.getFatigue() >= 76 && normal.getFatigue() <= 80,
            "Three rest days should still require rotation: " + normal.getFatigue());

        normal.recover(4, StaffImpact.fitnessRecoveryMultiplier(3));
        require(normal.getFatigue() >= 91 && normal.getFatigue() <= 95,
            "Seven rest days should restore most, but not all, condition: " + normal.getFatigue());
        require(normal.getFatigue() < 100, "A full-match load was erased in one week");

        Player daily = tiredPlayer();
        Player batched = tiredPlayer();
        for (int i = 0; i < 7; i++) {
            daily.recover(1, StaffImpact.fitnessRecoveryMultiplier(3));
        }
        batched.recover(7, StaffImpact.fitnessRecoveryMultiplier(3));
        require(daily.getFatigue() == batched.getFatigue(),
            "Daily and batched calendar advances recovered different amounts");

        Player oneStar = tiredPlayer();
        Player fiveStars = tiredPlayer();
        oneStar.recover(7, StaffImpact.fitnessRecoveryMultiplier(1));
        fiveStars.recover(7, StaffImpact.fitnessRecoveryMultiplier(5));
        require(fiveStars.getFatigue() > oneStar.getFatigue(),
            "Fitness coach quality no longer has an effect");
        require(fiveStars.getFatigue() - oneStar.getFatigue() <= 4,
            "Fitness coach quality has an unrealistic recovery impact");

        System.out.println("Fatigue recovery: realistic 1, 3 and 7-day rest curves, batching and staff impact OK.");
    }

    private static Player tiredPlayer() {
        Player player = new Player(
            "Jogador Teste",
            "Brasil",
            Position.CM,
            null,
            25,
            new TechnicalAttributes(75, 75, 75, 75, 75, 25),
            85,
            10_000
        );
        player.applyInMatchFatigue(35d);
        require(player.getFatigue() == 65, "Test player did not start at 65 condition");
        return player;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
