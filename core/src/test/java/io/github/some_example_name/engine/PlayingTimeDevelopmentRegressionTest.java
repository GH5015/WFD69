package io.github.some_example_name.engine;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;

/** Confirma que experiência real de jogo dita o acesso ao potencial. */
public final class PlayingTimeDevelopmentRegressionTest {
    public static void main(String[] args) {
        Player idle = player("Sem jogos");
        Player cameo = player("Entradas curtas");
        Player rotation = player("Rotação");
        Player starter = player("Titular");

        addMatches(cameo, 20, 12);
        addMatches(rotation, 12, 60);
        addMatches(starter, 20, 90);

        double idleFactor = DevelopmentEngine.playingTimeDevelopmentFactor(idle);
        double cameoFactor = DevelopmentEngine.playingTimeDevelopmentFactor(cameo);
        double rotationFactor = DevelopmentEngine.playingTimeDevelopmentFactor(rotation);
        double starterFactor = DevelopmentEngine.playingTimeDevelopmentFactor(starter);

        require(idleFactor <= 0.30d, "Jovem sem jogos ainda evolui demais");
        require(idleFactor < cameoFactor, "Entrar em campo não melhorou o desenvolvimento");
        require(cameoFactor < rotationFactor, "Entradas curtas valeram como jogos relevantes");
        require(rotationFactor < starterFactor, "Titularidade frequente não trouxe vantagem");
        require(starterFactor >= 1.40d, "Sequência como titular tem impacto insuficiente");

        System.out.println("Playing time development: appearances and minutes meaningfully unlock potential OK.");
    }

    private static Player player(String name) {
        return new Player(name, "Brasil", Position.CM, null, 19,
            new TechnicalAttributes(62, 68, 58, 72, 67, 20), 92, 20_000);
    }

    private static void addMatches(Player player, int matches, int minutesPerMatch) {
        for (int index = 0; index < matches; index++) {
            player.addSeasonAppearance();
            player.addSeasonMinutes(minutesPerMatch);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
