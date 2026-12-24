package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1980. */
public final class DraftClass1980 {

    private DraftClass1980() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Ruud Gullit", "Holanda", Position.CAM, Position.CF, 18, 71, 76, 58, 89, 83, 93));
        players.add(createPlayer("Franco Baresi", "Itália", Position.CB, Position.SW, 20, 37, 70, 83, 81, 63, 94));
        players.add(createPlayer("Frank Rijkaard", "Holanda", Position.CDM, Position.CB, 18, 52, 71, 75, 85, 67, 91));
        players.add(createPlayer("Oscar Ruggeri", "Argentina", Position.CB, null, 18, 38, 58, 76, 88, 52, 87));
        players.add(createPlayer("Jorge Burruchaga", "Argentina", Position.CAM, Position.CF, 18, 68, 74, 39, 78, 79, 87));
        players.add(createPlayer("Walter Zenga", "Itália", Position.GK, null, 20, 12, 39, 79, 85, 17, 88));
        players.add(createPlayer("Pietro Vierchowod", "Itália", Position.CB, null, 21, 34, 56, 78, 91, 49, 87));
        players.add(createPlayer("Luis Fernández", "França", Position.CM, Position.CDM, 21, 54, 71, 71, 86, 67, 87));
        players.add(createPlayer("Mauro Galvão", "Brasil", Position.CB, Position.SW, 19, 37, 63, 76, 82, 57, 82));
        players.add(createPlayer("Ricardo Rocha", "Brasil", Position.CB, null, 18, 35, 58, 74, 85, 52, 85));
        players.add(createPlayer("Sergio Batista", "Argentina", Position.CDM, Position.CM, 18, 46, 65, 68, 82, 60, 83));
        players.add(createPlayer("Mozer", "Brasil", Position.CB, null, 20, 34, 57, 74, 88, 50, 85));
        players.add(createPlayer("Leandro", "Brasil", Position.RB, Position.CB, 21, 54, 69, 73, 84, 70, 87));
        players.add(createPlayer("Luigi De Agostini", "Itália", Position.LB, Position.LM, 19, 52, 66, 68, 82, 67, 83));
        players.add(createPlayer("Aldo Serena", "Itália", Position.ST, null, 20, 73, 53, 30, 88, 64, 82));
        players.add(createPlayer("Alemão", "Brasil", Position.CM, Position.CDM, 19, 54, 71, 68, 84, 67, 84));
        players.add(createPlayer("Andrea Carnevale", "Itália", Position.ST, null, 19, 69, 52, 28, 82, 64, 81));
        players.add(createPlayer("José Touré", "França", Position.CF, Position.RW, 19, 65, 64, 31, 80, 76, 80));
        players.add(createPlayer("Juan Barbas", "Argentina", Position.CM, Position.CAM, 21, 59, 72, 52, 78, 72, 79));
        players.add(createPlayer("Jean-Louis Zanon", "França", Position.CM, null, 20, 48, 63, 56, 73, 60, 73));
        players.add(createPlayer("Philippe Anziani", "França", Position.ST, null, 19, 62, 50, 26, 74, 59, 73));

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
