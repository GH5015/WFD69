package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.SquadRole;
import io.github.some_example_name.model.TechnicalAttributes;

/** Contrato comportamental da moral pessoal, coletiva e baseada em utilização. */
public final class MoraleMemoryRegressionTest {
    public static void main(String[] args) {
        Club club = new Club("Teste", "Brasil", "Ocidental", 75, 20_000_000, "Arena", "santos.png");
        Player star = player("Estrela", club);
        Player depth = player("Profundidade", club);
        Player unavailable = player("Lesionado", club);
        star.setSquadRole(SquadRole.STAR);
        depth.setSquadRole(SquadRole.DEPTH);
        unavailable.setSquadRole(SquadRole.STAR);

        for (int match = 0; match < 3; match++) {
            star.recordMatchMorale(0, true, 0, 0, 0, 0, false);
            depth.recordMatchMorale(0, true, 0, 0, 0, 0, false);
            unavailable.recordMatchMorale(0, false, 0, 0, 0, 0, false);
        }
        require(star.getPersonalMorale() < depth.getPersonalMorale(),
            "Papéis diferentes reagiram igualmente à falta de minutos.");
        require(unavailable.getPersonalMorale() == Player.DEFAULT_MORALE,
            "Indisponibilidade foi tratada como preterição técnica.");
        require(star.getMoraleTrend() < 0 && !star.getRecentMoraleEvents().isEmpty(),
            "Tendência e memória de eventos não foram registradas.");

        int beforeRenewal = star.getPersonalMorale();
        star.recordSuccessfulRenewal();
        require(star.getPersonalMorale() == beforeRenewal + 6,
            "Renovação satisfatória não impactou a moral pessoal.");

        star.setMorale(90);
        for (int week = 0; week < 3; week++) star.applyWeeklyMoraleMaintenance(1970, 70);
        require(star.getPersonalMorale() < 90,
            "Moral alta não regrediu lentamente ao equilíbrio.");

        star.resetSeasonStats();
        require(star.getMorale() == Player.DEFAULT_MORALE && star.getMoraleTrend() == 0,
            "Virada de temporada não neutralizou moral e tendência.");
        System.out.println("Morale memory: roles, minutes, context, renewal, trend and equilibrium OK.");
    }

    private static Player player(String name, Club club) {
        Player player = new Player(name, "Brasil", Position.CM, null, 24,
            new TechnicalAttributes(70, 70, 70, 70, 70, 20), 82, 20_000);
        player.transferTo(club);
        return player;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
