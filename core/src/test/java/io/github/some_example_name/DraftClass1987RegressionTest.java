package io.github.some_example_name;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import java.util.*;

public final class DraftClass1987RegressionTest {
    public static void main(String[] args) {
        require(DraftClassRepository.hasHistoricalClass(1987), "1987 not registered as historical");
        List<Player> players = io.github.some_example_name.database.DraftClass1987.getPlayers();
        require(players.size() == 52, "1987 has 52 source prospects before procedural supplementation");
        Map<String, Player> byName = new HashMap<>();
        for (Player player : players) {
            require(byName.put(player.getName(), player) == null, "Duplicated prospect " + player.getName());
        }
        expect(byName, "Dennis Bergkamp", Position.CF, 77, 80, 30, 77, 89, 92);
        expect(byName, "Gabriel Batistuta", Position.ST, 79, 58, 29, 89, 73, 91);
        expect(byName, "Oliver Kahn", Position.GK, 11, 41, 80, 90, 18, 92);
        expect(byName, "Hong Myung-bo", Position.CB, 41, 69, 75, 81, 59, 84);
        expect(byName, "Leonardo", Position.LB, 57, 73, 66, 80, 79, 86);
        for (String name : new String[]{"Dennis Bergkamp", "Gabriel Batistuta", "Fernando Redondo", "Oliver Kahn", "Brian Laudrup", "Viola"})
            require(byName.get(name).getAge() == 18, "Age convention broken for " + name);
        require(byName.get("Dennis Bergkamp").getSecondaryPosition() == Position.CAM, "Bergkamp secondary position");
        require(byName.get("Dion Dublin").getSecondaryPosition() == Position.CB, "Dublin secondary position");
        require(byName.get("Viola").getSecondaryPosition() == null, "Viola should have no secondary position");
        require(DraftClassRepository.getClassForYear(2090).size() >= 56 && !DraftClassRepository.hasHistoricalClass(2090),
            "Future procedural fallback broken");
        System.out.println("Draft class 1987: 52 historical prospects, attributes, positions, registration and procedural supplementation OK.");
    }
    private static void expect(Map<String, Player> players, String name, Position pos, int a, int p, int d, int f, int dr, int pot) {
        Player player = players.get(name);
        require(player != null && player.getPrimaryPosition() == pos && player.getPotential() == pot
            && player.getTechnicalAttributes().getAtaque() == a && player.getTechnicalAttributes().getPasse() == p
            && player.getTechnicalAttributes().getDefesa() == d && player.getTechnicalAttributes().getFisico() == f
            && player.getTechnicalAttributes().getDrible() == dr, "Incorrect data for " + name);
    }
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
