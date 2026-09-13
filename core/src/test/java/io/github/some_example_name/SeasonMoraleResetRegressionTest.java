package io.github.some_example_name;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;

/** Verifica a neutralização anual da moral do elenco. */
public final class SeasonMoraleResetRegressionTest {
    public static void main(String[] args) {
        Player player = new Player(
            "Jogador de teste", "Brasil", Position.CM, null, 24,
            new TechnicalAttributes(65, 70, 62, 76, 68, 20), 82, 20_000
        );

        player.setMorale(12);
        player.resetSeasonStats();
        require(player.getMorale() == Player.DEFAULT_MORALE,
            "A nova temporada não restaurou a moral baixa ao valor padrão.");

        player.setMorale(100);
        player.resetSeasonStats();
        require(player.getMorale() == Player.DEFAULT_MORALE,
            "A nova temporada não restaurou a moral alta ao valor padrão.");

        System.out.println("Season morale reset: all morale states return to neutral OK.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
