package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1982. */
public final class DraftClass1982 {

    private DraftClass1982() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Marco van Basten", "Holanda", Position.ST, Position.CF, 18, 80, 65, 29, 83, 78, 94));
        players.add(createPlayer("Michael Laudrup", "Dinamarca", Position.CAM, Position.CF, 18, 71, 81, 34, 76, 87, 92));
        players.add(createPlayer("Jürgen Klinsmann", "Alemanha Ocidental", Position.ST, Position.CF, 18, 75, 58, 31, 87, 73, 89));
        players.add(createPlayer("Gianluca Vialli", "Itália", Position.ST, Position.CF, 18, 74, 60, 32, 88, 72, 88));
        players.add(createPlayer("Roberto Mancini", "Itália", Position.CF, Position.CAM, 18, 72, 74, 32, 78, 80, 88));
        players.add(createPlayer("Bebeto", "Brasil", Position.ST, Position.CF, 18, 74, 65, 28, 77, 82, 88));
        players.add(createPlayer("Abedi Pelé", "Gana", Position.CAM, Position.LW, 18, 67, 75, 35, 82, 85, 87));
        players.add(createPlayer("Oleg Protasov", "URSS", Position.ST, null, 18, 73, 54, 27, 83, 68, 84));
        players.add(createPlayer("Gerald Vanenburg", "Holanda", Position.RW, Position.CAM, 18, 65, 72, 37, 74, 84, 83));
        players.add(createPlayer("Thomas Berthold", "Alemanha Ocidental", Position.RB, Position.CB, 18, 46, 61, 71, 86, 62, 83));
        players.add(createPlayer("Giuseppe Giannini", "Itália", Position.CAM, Position.CM, 18, 60, 75, 43, 70, 77, 84));
        players.add(createPlayer("Gary McAllister", "Escócia", Position.CM, Position.CAM, 18, 56, 72, 57, 78, 69, 84));
        players.add(createPlayer("Marius Lăcătuș", "Romênia", Position.RW, Position.ST, 18, 68, 62, 35, 84, 76, 81));
        players.add(createPlayer("Luboš Kubík", "Tchecoslováquia", Position.CB, Position.CDM, 18, 41, 65, 70, 82, 58, 80));
        players.add(createPlayer("Salvatore Schillaci", "Itália", Position.ST, null, 18, 59, 43, 22, 67, 56, 83));
        players.add(createPlayer("Fernando De Napoli", "Itália", Position.CM, Position.CDM, 18, 50, 64, 64, 80, 59, 81));
        players.add(createPlayer("Valdo", "Brasil", Position.CM, Position.CAM, 18, 57, 73, 50, 74, 75, 83));
        players.add(createPlayer("Claudio Borghi", "Argentina", Position.CAM, Position.CF, 18, 62, 70, 28, 65, 79, 79));
        players.add(createPlayer("Eli Ohana", "Israel", Position.CF, Position.ST, 18, 65, 58, 27, 74, 71, 79));
        players.add(createPlayer("Lee Dixon", "Inglaterra", Position.RB, null, 18, 43, 61, 68, 83, 60, 83));
        players.add(createPlayer("Barry Venison", "Inglaterra", Position.RB, Position.CB, 18, 40, 57, 65, 78, 56, 77));
        players.add(createPlayer("Jan Heintze", "Dinamarca", Position.LB, Position.LM, 19, 49, 64, 68, 81, 67, 81));
        players.add(createPlayer("Riccardo Ferri", "Itália", Position.CB, Position.RB, 19, 38, 59, 74, 87, 52, 84));
        players.add(createPlayer("John van 't Schip", "Holanda", Position.RW, Position.RM, 19, 62, 67, 36, 77, 78, 78));
        players.add(createPlayer("Peter Bosz", "Holanda", Position.CDM, Position.CM, 19, 46, 64, 64, 79, 58, 77));
        players.add(createPlayer("Rashidi Yekini", "Nigéria", Position.ST, null, 19, 72, 50, 26, 88, 67, 82));
        players.add(createPlayer("Julio Salinas", "Espanha", Position.ST, null, 20, 72, 54, 28, 86, 64, 80));
        players.add(createPlayer("Stephen Keshi", "Nigéria", Position.CB, Position.CDM, 20, 41, 64, 73, 87, 58, 80));
        players.add(createPlayer("Ray Houghton", "Irlanda", Position.RM, Position.CM, 20, 61, 70, 52, 83, 72, 80));
        players.add(createPlayer("Wim Kieft", "Holanda", Position.ST, null, 20, 76, 53, 27, 86, 66, 81));
        players.add(createPlayer("Fandi Ahmad", "Singapura", Position.CF, Position.CAM, 20, 63, 63, 32, 74, 70, 72));
        players.add(createPlayer("Steve Bould", "Inglaterra", Position.CB, null, 20, 33, 57, 72, 87, 48, 80));
        players.add(createPlayer("Mark Bright", "Inglaterra", Position.ST, null, 20, 68, 51, 28, 84, 63, 76));
        players.add(createPlayer("Paul Walsh", "Inglaterra", Position.ST, Position.CF, 20, 67, 58, 28, 75, 71, 75));
        players.add(createPlayer("Bruno Martini", "França", Position.GK, null, 20, 11, 39, 77, 84, 17, 79));
        players.add(createPlayer("Jorginho", "Brasil", Position.RB, Position.CM, 18, 48, 71, 74, 86, 68, 87));
        players.add(createPlayer("Miodrag Belodedici", "Romênia", Position.CB, Position.SW, 18, 35, 68, 75, 85, 54, 86));
        players.add(createPlayer("Toni Polster", "Áustria", Position.ST, null, 18, 72, 55, 34, 89, 65, 84));
        players.add(createPlayer("Branco", "Brasil", Position.LB, null, 18, 49, 60, 70, 90, 67, 84));
        players.add(createPlayer("Ricardo Gomes", "Brasil", Position.CB, null, 18, 33, 65, 71, 83, 52, 84));
        players.add(createPlayer("Paul McStay", "Escócia", Position.CM, null, 18, 60, 80, 63, 83, 75, 83));
        players.add(createPlayer("Dieter Eilts", "Alemanha Ocidental", Position.CDM, null, 18, 45, 58, 65, 86, 54, 83));
        players.add(createPlayer("Carlos Aguilera", "Uruguai", Position.ST, Position.CF, 18, 71, 60, 26, 77, 76, 81));
        players.add(createPlayer("Geovani Silva", "Brasil", Position.CM, Position.CAM, 18, 57, 75, 62, 79, 74, 82));
        players.add(createPlayer("Miroslav Kadlec", "Tchecoslováquia", Position.CB, Position.SW, 18, 31, 59, 70, 78, 51, 82));
        players.add(createPlayer("Lorenzo Staelens", "Bélgica", Position.CB, Position.CDM, 18, 36, 49, 65, 85, 47, 82));
        players.add(createPlayer("Michael Rummenigge", "Alemanha Ocidental", Position.CF, Position.CAM, 18, 68, 67, 25, 70, 84, 79));
        players.add(createPlayer("Pavlo Yakovenko", "URSS", Position.CDM, Position.CM, 18, 47, 67, 66, 78, 62, 79));
        players.add(createPlayer("Ahmed Radhi", "Iraque", Position.ST, null, 18, 67, 52, 30, 81, 62, 78));
        players.add(createPlayer("Paul Parker", "Inglaterra", Position.RB, Position.CB, 18, 49, 57, 66, 88, 60, 80));
        players.add(createPlayer("Carlos Hermosillo", "México", Position.ST, null, 18, 67, 50, 31, 83, 61, 79));
        players.add(createPlayer("Jacques Songo'o", "Camarões", Position.GK, null, 18, 11, 36, 71, 81, 17, 82));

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
