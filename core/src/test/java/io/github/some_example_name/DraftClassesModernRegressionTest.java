package io.github.some_example_name;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Classes de 2008 a 2026: 60 jogadores reais de 18 anos, com goleiros e todos os setores. */
public final class DraftClassesModernRegressionTest {
    public static void main(String[] args) {
        for (int year = 2008; year <= 2026; year++) {
            require(DraftClassRepository.hasHistoricalClass(year), year + " not registered");
            List<Player> players = DraftClassRepository.getClassForYear(year);
            require(players.size() == 60, year + ": expected 60, got " + players.size());
            Set<String> names = new HashSet<>();
            int keepers = 0;
            int centreBacks = 0;
            int strikers = 0;
            for (Player player : players) {
                require(names.add(player.getName()), "Duplicate " + player.getName());
                require(player.getAge() == 18, "Age of " + player.getName());
                require(player.getOverall() >= 52 && player.getOverall() <= 86, "Rookie overall of " + player.getName());
                if (player.getPrimaryPosition() == Position.GK) keepers++;
                if (player.getPrimaryPosition() == Position.CB) centreBacks++;
                if (player.getPrimaryPosition() == Position.ST) strikers++;
            }
            require(keepers >= 2 && centreBacks >= 5 && strikers >= 4, year + ": unbalanced positions "
                + keepers + "/" + centreBacks + "/" + strikers);
        }
        require(!DraftClassRepository.hasHistoricalClass(2027), "2027 should still be generated");
        System.out.println("Draft classes 2008-2026: 60 real prospects each, ages and positions OK.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
