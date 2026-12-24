package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1974. */
public final class DraftClass1974 {

    private DraftClass1974() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Paolo Rossi", "Itália", Position.ST, null, 18, 72, 57, 27, 73, 72, 89));
        players.add(createPlayer("Liam Brady", "Irlanda", Position.CAM, Position.CM, 18, 62, 79, 39, 70, 83, 88));
        players.add(createPlayer("Toninho Cerezo", "Brasil", Position.CM, Position.CDM, 19, 61, 76, 69, 84, 71, 88));
        players.add(createPlayer("Edinho", "Brasil", Position.CB, Position.LB, 19, 39, 61, 76, 84, 57, 84));
        players.add(createPlayer("Oscar", "Brasil", Position.CB, null, 20, 38, 60, 78, 86, 54, 86));
        players.add(createPlayer("Amaral", "Brasil", Position.CB, null, 20, 36, 59, 79, 87, 52, 82));
        players.add(createPlayer("Hans van Breukelen", "Holanda", Position.GK, null, 18, 12, 38, 75, 79, 17, 85));
        players.add(createPlayer("Frank Stapleton", "Irlanda", Position.ST, null, 18, 66, 53, 31, 79, 63, 82));
        players.add(createPlayer("Peter Reid", "Inglaterra", Position.CM, Position.CDM, 18, 50, 62, 63, 80, 58, 83));
        players.add(createPlayer("Miroslav Votava", "Alemanha Ocidental", Position.CDM, Position.CM, 18, 45, 61, 65, 78, 55, 81));
        players.add(createPlayer("Tschen La Ling", "Holanda", Position.RW, null, 18, 63, 61, 30, 74, 77, 79));
        players.add(createPlayer("Martin Jol", "Holanda", Position.CM, null, 18, 48, 61, 55, 73, 58, 76));
        players.add(createPlayer("Alan Devonshire", "Inglaterra", Position.LM, Position.LW, 18, 61, 67, 38, 76, 77, 81));
        players.add(createPlayer("Gerry Peyton", "Irlanda", Position.GK, null, 18, 10, 32, 67, 71, 15, 74));
        players.add(createPlayer("Engin Verel", "Turquia", Position.LW, Position.RW, 18, 59, 59, 31, 70, 71, 74));
        players.add(createPlayer("Juanito", "Espanha", Position.RW, Position.CF, 19, 70, 68, 32, 82, 83, 86));
        players.add(createPlayer("Enzo Ferrero", "Argentina", Position.LW, null, 21, 72, 69, 31, 82, 85, 80));
        players.add(createPlayer("Perico Alonso", "Espanha", Position.CM, Position.CDM, 21, 54, 69, 66, 85, 64, 82));
        players.add(createPlayer("Daniel Bertoni", "Argentina", Position.RW, Position.ST, 19, 75, 67, 33, 85, 82, 85));
        players.add(createPlayer("Ricardo Bochini", "Argentina", Position.CAM, null, 20, 69, 83, 32, 69, 87, 88));
        players.add(createPlayer("Osvaldo Ardiles", "Argentina", Position.CM, null, 21, 59, 77, 56, 80, 81, 87));
        players.add(createPlayer("Daniel Passarella", "Argentina", Position.CB, null, 21, 51, 68, 83, 88, 59, 91));
        players.add(createPlayer("Batista", "Brasil", Position.CDM, Position.CM, 19, 49, 66, 71, 84, 61, 83));
        players.add(createPlayer("Rosemiro", "Brasil", Position.RB, null, 20, 46, 59, 68, 83, 62, 76));
        players.add(createPlayer("Carlos", "Brasil", Position.GK, null, 18, 12, 36, 72, 79, 17, 82));
        players.add(createPlayer("Joãozinho", "Brasil", Position.LW, null, 20, 70, 67, 32, 79, 84, 81));
        players.add(createPlayer("Rodolfo Rodríguez", "Uruguai", Position.GK, null, 18, 12, 39, 78, 85, 17, 86));
        players.add(createPlayer("Darío Pereyra", "Uruguai", Position.CB, null, 18, 39, 62, 76, 84, 56, 86));
        players.add(createPlayer("Jorge Valdano", "Argentina", Position.ST, null, 18, 67, 57, 28, 78, 68, 86));
        players.add(createPlayer("Fernando Gomes", "Portugal", Position.ST, null, 18, 76, 59, 33, 90, 68, 86));
        players.add(createPlayer("Franky Vercauteren", "Bélgica", Position.LM, Position.LW, 18, 63, 73, 44, 79, 80, 84));
        players.add(createPlayer("Velimir Zajec", "Iugoslávia", Position.CDM, Position.CB, 18, 46, 70, 66, 82, 64, 84));
        players.add(createPlayer("Ilie Balaci", "Romênia", Position.CAM, Position.CM, 18, 69, 78, 38, 75, 89, 85));
        players.add(createPlayer("Nenad Stojković", "Iugoslávia", Position.CB, null, 18, 38, 51, 69, 86, 46, 81));
        players.add(createPlayer("Simon Tahamata", "Holanda", Position.LW, null, 18, 62, 61, 30, 72, 81, 81));
        players.add(createPlayer("Ernie Brandts", "Holanda", Position.CB, null, 18, 36, 49, 71, 81, 48, 81));
        players.add(createPlayer("Frank Arnesen", "Dinamarca", Position.CAM, Position.RM, 18, 64, 74, 36, 68, 86, 84));
        players.add(createPlayer("Thomas N'Kono", "Camarões", Position.GK, null, 18, 13, 38, 75, 86, 19, 86));
        players.add(createPlayer("Andoni Goikoetxea", "Espanha", Position.CB, null, 18, 35, 50, 69, 84, 48, 82));
        players.add(createPlayer("José Ramón Alexanko", "Espanha", Position.CB, null, 18, 33, 51, 67, 86, 49, 82));
        players.add(createPlayer("Ivan Nielsen", "Dinamarca", Position.CB, null, 18, 37, 49, 68, 80, 44, 80));
        players.add(createPlayer("Mahmoud El-Khatib", "Egito", Position.CF, Position.CAM, 20, 78, 73, 30, 77, 88, 84));
        players.add(createPlayer("Alfredo Tena", "México", Position.CB, null, 18, 34, 47, 68, 81, 44, 78));
        players.add(createPlayer("Adílio", "Brasil", Position.CM, Position.CAM, 18, 58, 73, 54, 79, 73, 82));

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
