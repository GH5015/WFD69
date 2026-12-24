package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1976. */
public final class DraftClass1976 {

    private DraftClass1976() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Glenn Hoddle", "Inglaterra", Position.CAM, Position.CM, 19, 66, 82, 41, 71, 83, 88));
        players.add(createPlayer("David O'Leary", "Irlanda", Position.CB, null, 18, 35, 62, 76, 82, 55, 85));
        players.add(createPlayer("Laurie Cunningham", "Inglaterra", Position.LW, Position.RW, 20, 72, 69, 31, 82, 88, 83));
        players.add(createPlayer("Ray Wilkins", "Inglaterra", Position.CM, Position.CDM, 20, 56, 76, 65, 80, 73, 85));
        players.add(createPlayer("Maxime Bossis", "França", Position.CB, Position.LB, 21, 43, 66, 76, 83, 62, 87));
        players.add(createPlayer("Karlheinz Förster", "Alemanha Ocidental", Position.CB, null, 18, 33, 57, 75, 84, 50, 87));
        players.add(createPlayer("Kenny Sansom", "Inglaterra", Position.LB, null, 18, 48, 64, 72, 82, 69, 86));
        players.add(createPlayer("Andy Gray", "Escócia", Position.ST, null, 21, 79, 56, 31, 90, 68, 82));
        players.add(createPlayer("Hans-Peter Briegel", "Alemanha Ocidental", Position.LB, Position.CM, 21, 56, 66, 74, 93, 64, 86));
        players.add(createPlayer("Klaus Allofs", "Alemanha Ocidental", Position.ST, Position.LW, 20, 73, 63, 29, 82, 75, 85));
        players.add(createPlayer("Terry Butcher", "Inglaterra", Position.CB, null, 18, 34, 58, 75, 87, 50, 86));
        players.add(createPlayer("Peter Barnes", "Inglaterra", Position.LW, Position.RW, 19, 68, 65, 32, 80, 80, 79));
        players.add(createPlayer("Cyrille Regis", "Inglaterra", Position.ST, null, 18, 65, 49, 28, 87, 63, 81));
        players.add(createPlayer("Willie Miller", "Escócia", Position.CB, null, 21, 36, 61, 78, 85, 54, 84));
        players.add(createPlayer("Bernd Förster", "Alemanha Ocidental", Position.CB, null, 20, 35, 59, 77, 86, 52, 82));
        players.add(createPlayer("Patrick Battiston", "França", Position.RB, Position.CB, 19, 45, 62, 71, 82, 59, 84));
        players.add(createPlayer("Viv Anderson", "Inglaterra", Position.RB, null, 20, 52, 65, 73, 87, 68, 82));
        players.add(createPlayer("Steve Archibald", "Escócia", Position.ST, null, 20, 73, 58, 29, 83, 71, 82));
        players.add(createPlayer("Tony Woodcock", "Inglaterra", Position.ST, Position.RW, 21, 74, 62, 31, 83, 73, 83));
        players.add(createPlayer("Graham Rix", "Inglaterra", Position.LM, Position.LW, 19, 63, 69, 39, 77, 78, 81));
        players.add(createPlayer("Gary Bailey", "Inglaterra", Position.GK, null, 18, 10, 34, 70, 77, 16, 79));
        players.add(createPlayer("Jean-François Larios", "França", Position.CM, Position.CAM, 20, 55, 70, 48, 73, 70, 79));
        players.add(createPlayer("Chris Hughton", "Irlanda", Position.LB, Position.RB, 18, 42, 57, 65, 77, 58, 79));
        players.add(createPlayer("Norbert Eder", "Alemanha Ocidental", Position.CDM, Position.CB, 21, 46, 63, 71, 85, 59, 79));
        players.add(createPlayer("Mal Donaghy", "Irlanda do Norte", Position.CB, Position.RB, 19, 38, 56, 67, 80, 54, 78));
        players.add(createPlayer("Hans-Peter Müller", "Alemanha Ocidental", Position.CM, null, 21, 52, 64, 56, 76, 62, 73));

        return players;
    }

    private static Player createPlayer(
        String name,
        String nationality,
        Position primaryPosition,
        Position secondaryPosition,
        int age,
        int attack,
        int passing,
        int defense,
        int physical,
        int dribbling,
        int potential
    ) {
        Map<String, Integer> attributes = new HashMap<>();
        attributes.put("ataque", attack);
        attributes.put("passe", passing);
        attributes.put("defesa", defense);
        attributes.put("fisico", physical);
        attributes.put("drible", dribbling);

        double salary = 8_000d + Math.max(0, potential - 78) * 800d;
        return new Player(
            name,
            nationality,
            primaryPosition,
            secondaryPosition,
            age,
            new TechnicalAttributes(attributes),
            potential,
            salary
        );
    }
}
