package io.github.some_example_name;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import java.util.*;

public final class DraftClass1992RegressionTest {
    public static void main(String[] args) {
        require(DraftClassRepository.hasHistoricalClass(1992), "1992 not registered as historical");
        List<Player> players = io.github.some_example_name.database.DraftClass1992.getPlayers();
        require(players.size() == 60, "1992 should provide the 60 historical prospects exactly");
        Map<String, Player> byName = new HashMap<>();
        for (Player player : players) {
            require(player.getAge() == 18, player.getName() + " should enter at age 18");
            require(byName.put(player.getName(), player) == null, "Duplicate " + player.getName());
        }
        expect(byName, "Alessandro Del Piero", Position.CF, 76, 79, 29, 77, 89, 92);
        expect(byName, "Paul Scholes", Position.CM, 63, 81, 55, 79, 80, 90);
        expect(byName, "Sol Campbell", Position.CB, 37, 61, 81, 92, 55, 88);
        expect(byName, "Ariel Ortega", Position.CAM, 69, 76, 32, 77, 88, 86);
        expect(byName, "Hans-Jörg Butt", Position.GK, 19, 47, 74, 85, 18, 83);
        expect(byName, "Nuno Espírito Santo", Position.GK, 10, 35, 66, 78, 16, 76);
        require(byName.get("Alessandro Del Piero").getSecondaryPosition() == Position.CAM,
            "Del Piero secondary position");
        require(byName.get("Sol Campbell").getSecondaryPosition() == null,
            "Sol Campbell secondary position");
        System.out.println("Draft class 1992: 60 historical prospects, attributes, positions and registration OK.");
    }

    private static void expect(Map<String, Player> players, String name, Position pos,
                               int a, int p, int d, int f, int dr, int potential) {
        Player player = players.get(name);
        require(player != null && player.getPrimaryPosition() == pos && player.getPotential() == potential
            && player.getTechnicalAttributes().getAtaque() == a && player.getTechnicalAttributes().getPasse() == p
            && player.getTechnicalAttributes().getDefesa() == d && player.getTechnicalAttributes().getFisico() == f
            && player.getTechnicalAttributes().getDrible() == dr, "Incorrect data for " + name);
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
