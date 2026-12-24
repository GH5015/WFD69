package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1977. */
public final class DraftClass1977 {

    private DraftClass1977() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Bernd Schuster", "Alemanha Ocidental", Position.CM, Position.CAM, 18, 63, 77, 61, 80, 78, 90));
        players.add(createPlayer("Anatoliy Demyanenko", "URSS", Position.LB, Position.LM, 18, 51, 66, 71, 85, 70, 86));
        players.add(createPlayer("Ramón Díaz", "Argentina", Position.ST, Position.CF, 18, 72, 59, 27, 81, 74, 86));
        players.add(createPlayer("Walter Schachner", "Áustria", Position.ST, null, 20, 73, 57, 28, 87, 71, 83));
        players.add(createPlayer("Vagiz Khidiyatullin", "URSS", Position.CB, Position.CDM, 18, 41, 62, 72, 84, 57, 83));
        players.add(createPlayer("Jean-François Domergue", "França", Position.LB, Position.CB, 20, 45, 62, 70, 81, 60, 79));
        players.add(createPlayer("José María Giménez", "Uruguai", Position.CM, null, 19, 52, 63, 53, 73, 63, 73));
        players.add(createPlayer("Rubén Paz", "Uruguai", Position.CAM, Position.CM, 18, 63, 75, 39, 73, 81, 85));
        players.add(createPlayer("Juan Ramón Carrasco", "Uruguai", Position.CAM, Position.CF, 21, 68, 74, 34, 75, 82, 82));
        players.add(createPlayer("Hugo de León", "Uruguai", Position.CB, null, 19, 40, 62, 76, 87, 55, 86));
        players.add(createPlayer("Alberto Bica", "Uruguai", Position.CM, Position.CAM, 19, 54, 65, 45, 70, 67, 74));
        players.add(createPlayer("Waldemar Victorino", "Uruguai", Position.ST, null, 21, 74, 55, 28, 85, 66, 81));
        players.add(createPlayer("Venancio Ramos", "Uruguai", Position.RW, Position.ST, 18, 67, 61, 31, 79, 77, 81));
        players.add(createPlayer("Zé Sérgio", "Brasil", Position.LW, null, 20, 68, 66, 32, 80, 83, 83));
        players.add(createPlayer("Jorginho Putinatti", "Brasil", Position.CAM, Position.LW, 18, 57, 67, 35, 71, 75, 80));
        players.add(createPlayer("Baltazar", "Brasil", Position.ST, null, 18, 67, 50, 26, 80, 63, 80));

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
