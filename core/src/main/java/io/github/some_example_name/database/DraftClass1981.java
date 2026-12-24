package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1981. */
public final class DraftClass1981 {

    private DraftClass1981() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Ronald Koeman", "Holanda", Position.CB, Position.CDM, 18, 55, 76, 77, 83, 68, 90));
        players.add(createPlayer("Enzo Francescoli", "Uruguai", Position.CAM, Position.CF, 20, 77, 83, 33, 77, 88, 89));
        players.add(createPlayer("Ian Rush", "País de Gales", Position.ST, null, 20, 81, 60, 29, 87, 73, 89));
        players.add(createPlayer("Carlos Valderrama", "Colômbia", Position.CAM, Position.CM, 20, 63, 86, 39, 69, 85, 87));
        players.add(createPlayer("John Barnes", "Inglaterra", Position.LW, Position.LM, 18, 70, 71, 34, 85, 87, 88));
        players.add(createPlayer("Jean-Pierre Papin", "França", Position.ST, Position.CF, 18, 72, 57, 27, 81, 71, 90));
        players.add(createPlayer("Giuseppe Bergomi", "Itália", Position.CB, Position.RB, 18, 40, 62, 79, 87, 57, 88));
        players.add(createPlayer("Emilio Butragueño", "Espanha", Position.ST, Position.CF, 18, 69, 67, 28, 74, 83, 88));
        players.add(createPlayer("Dunga", "Brasil", Position.CDM, Position.CM, 18, 49, 69, 70, 85, 62, 86));
        players.add(createPlayer("Roberto Donadoni", "Itália", Position.RW, Position.CM, 18, 68, 75, 43, 79, 84, 87));
        players.add(createPlayer("Peter Schmeichel", "Dinamarca", Position.GK, null, 18, 12, 41, 78, 89, 18, 91));
        players.add(createPlayer("Andoni Zubizarreta", "Espanha", Position.GK, null, 20, 12, 41, 82, 85, 17, 86));
        players.add(createPlayer("Júlio César", "Brasil", Position.CB, Position.SW, 18, 38, 63, 76, 86, 59, 85));
        players.add(createPlayer("Míchel", "Espanha", Position.RM, Position.RW, 18, 64, 74, 42, 78, 77, 87));
        players.add(createPlayer("Aleksandr Zavarov", "URSS", Position.CAM, Position.CM, 20, 66, 78, 43, 76, 81, 84));
        players.add(createPlayer("Peter Beardsley", "Inglaterra", Position.CF, Position.CAM, 20, 73, 74, 32, 75, 85, 86));
        players.add(createPlayer("Manuel Amoros", "França", Position.RB, Position.LB, 19, 51, 68, 73, 85, 71, 86));
        players.add(createPlayer("Mark Hughes", "País de Gales", Position.ST, Position.CF, 18, 71, 57, 31, 88, 67, 86));
        players.add(createPlayer("Renato Gaúcho", "Brasil", Position.RW, Position.CF, 19, 72, 69, 35, 85, 82, 85));
        players.add(createPlayer("Guido Buchwald", "Alemanha Ocidental", Position.CB, Position.CDM, 20, 41, 65, 76, 88, 57, 84));
        players.add(createPlayer("Ally McCoist", "Escócia", Position.ST, null, 19, 72, 52, 27, 81, 66, 82));
        players.add(createPlayer("Bruno Bellone", "França", Position.LW, Position.ST, 19, 68, 62, 30, 82, 77, 79));
        players.add(createPlayer("Erwin Koeman", "Holanda", Position.CM, Position.LM, 20, 57, 73, 59, 78, 71, 80));
        players.add(createPlayer("Steve Hodge", "Inglaterra", Position.CM, Position.LM, 19, 55, 67, 53, 78, 66, 79));
        players.add(createPlayer("Uwe Rahn", "Alemanha Ocidental", Position.CAM, Position.CF, 19, 63, 67, 37, 75, 72, 80));
        players.add(createPlayer("Charlie Nicholas", "Escócia", Position.ST, Position.CF, 20, 73, 59, 28, 76, 72, 78));
        players.add(createPlayer("Jorge da Silva", "Uruguai", Position.ST, null, 20, 71, 53, 27, 80, 66, 77));
        players.add(createPlayer("Héctor Enrique", "Argentina", Position.CM, Position.CDM, 19, 52, 67, 59, 78, 64, 79));
        players.add(createPlayer("Carlos Tapia", "Argentina", Position.CAM, Position.CM, 19, 57, 68, 37, 67, 71, 76));
        players.add(createPlayer("Romerito", "Paraguai", Position.CAM, Position.CF, 21, 73, 76, 38, 81, 82, 84));
        players.add(createPlayer("Gary Stevens", "Inglaterra", Position.RB, Position.RM, 18, 46, 60, 67, 80, 62, 81));
        players.add(createPlayer("Jan Mølby", "Dinamarca", Position.CM, Position.CDM, 18, 51, 68, 59, 77, 63, 81));
        players.add(createPlayer("Ian Wright", "Inglaterra", Position.ST, null, 18, 59, 44, 23, 73, 61, 86));
        players.add(createPlayer("David Seaman", "Inglaterra", Position.GK, null, 18, 11, 39, 74, 84, 17, 87));
        players.add(createPlayer("Bernard Lama", "França", Position.GK, null, 18, 12, 40, 74, 85, 19, 85));
        players.add(createPlayer("Ivan Hašek", "Tchecoslováquia", Position.CM, Position.CDM, 18, 49, 63, 59, 76, 62, 80));
        players.add(createPlayer("Kalusha Bwalya", "Zâmbia", Position.RW, Position.CF, 18, 66, 62, 29, 79, 77, 82));
        players.add(createPlayer("Stanislav Cherchesov", "URSS", Position.GK, null, 18, 11, 34, 68, 78, 15, 79));
        players.add(createPlayer("Oleksiy Mykhaylychenko", "URSS", Position.CM, Position.CAM, 18, 62, 71, 61, 91, 73, 85));
        players.add(createPlayer("Lajos Détári", "Hungria", Position.CAM, Position.CM, 18, 67, 75, 38, 73, 87, 84));
        players.add(createPlayer("Trevor Steven", "Inglaterra", Position.RM, Position.CM, 18, 60, 72, 48, 80, 76, 83));
        players.add(createPlayer("Raimond Aumann", "Alemanha Ocidental", Position.GK, null, 18, 12, 38, 71, 85, 18, 83));
        players.add(createPlayer("Oleh Kuznetsov", "URSS", Position.CB, null, 18, 34, 50, 69, 85, 47, 83));
        players.add(createPlayer("Hennadiy Lytovchenko", "URSS", Position.CM, Position.RM, 18, 54, 79, 59, 79, 71, 83));
        players.add(createPlayer("Casagrande", "Brasil", Position.ST, null, 18, 70, 54, 27, 89, 68, 81));
        players.add(createPlayer("Sergio Goycochea", "Argentina", Position.GK, null, 18, 12, 39, 68, 80, 16, 82));
        players.add(createPlayer("Mark Wright", "Inglaterra", Position.CB, Position.SW, 18, 36, 52, 70, 88, 53, 82));
        players.add(createPlayer("Tanju Çolak", "Turquia", Position.ST, null, 18, 68, 50, 31, 86, 59, 80));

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
