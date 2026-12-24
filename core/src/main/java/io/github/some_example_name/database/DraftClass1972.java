package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1972. */
public final class DraftClass1972 {

    private DraftClass1972() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Zico", "Brasil", Position.CAM, Position.CF, 19, 74, 83, 31, 69, 87, 94));
        players.add(createPlayer("Paulo Roberto Falcão", "Brasil", Position.CM, Position.CDM, 18, 67, 81, 71, 80, 75, 91));
        players.add(createPlayer("Gaetano Scirea", "Itália", Position.CB, Position.SW, 19, 38, 68, 77, 77, 61, 91));
        players.add(createPlayer("Ubaldo Fillol", "Argentina", Position.GK, null, 21, 12, 42, 85, 87, 17, 89));
        players.add(createPlayer("Roberto Dinamite", "Brasil", Position.ST, null, 18, 73, 56, 27, 79, 69, 87));
        players.add(createPlayer("José Reinaldo", "Brasil", Position.ST, null, 18, 68, 55, 25, 73, 74, 88));
        players.add(createPlayer("Władysław Żmuda", "Polônia", Position.CB, null, 18, 35, 60, 80, 85, 51, 86));
        players.add(createPlayer("Graeme Souness", "Escócia", Position.CM, Position.CDM, 19, 60, 73, 69, 87, 68, 89));
        players.add(createPlayer("Giancarlo Antognoni", "Itália", Position.CAM, null, 18, 66, 79, 38, 71, 80, 88));
        players.add(createPlayer("Júnior", "Brasil", Position.LB, Position.CM, 18, 53, 71, 67, 79, 74, 89));
        players.add(createPlayer("Sócrates", "Brasil", Position.CAM, Position.CM, 18, 59, 75, 43, 75, 73, 91));
        players.add(createPlayer("René Houseman", "Argentina", Position.RW, Position.LW, 18, 73, 68, 30, 80, 88, 84));
        players.add(createPlayer("Éder Aleixo", "Brasil", Position.LW, null, 18, 68, 63, 29, 81, 80, 85));
        players.add(createPlayer("Manfred Kaltz", "Alemanha Ocidental", Position.RB, null, 19, 50, 66, 70, 83, 65, 87));
        players.add(createPlayer("Dieter Müller", "Alemanha Ocidental", Position.ST, null, 18, 71, 52, 27, 81, 65, 84));
        players.add(createPlayer("Paulo Isidoro", "Brasil", Position.CM, Position.RW, 18, 58, 68, 47, 80, 75, 81));
        players.add(createPlayer("Wim Rijsbergen", "Holanda", Position.CB, Position.RB, 20, 40, 63, 79, 84, 56, 82));
        players.add(createPlayer("Antoni Szymanowski", "Polônia", Position.RB, null, 21, 48, 66, 76, 85, 64, 81));
        players.add(createPlayer("Ricardo Villa", "Argentina", Position.CM, Position.CAM, 19, 62, 74, 48, 75, 73, 81));
        players.add(createPlayer("Jorge Olguín", "Argentina", Position.RB, Position.CB, 20, 43, 62, 73, 81, 58, 81));
        players.add(createPlayer("César Cueto", "Peru", Position.CAM, Position.CM, 20, 67, 84, 38, 68, 83, 83));
        players.add(createPlayer("Guillermo La Rosa", "Peru", Position.ST, null, 20, 69, 55, 27, 81, 66, 77));
        players.add(createPlayer("Rubén Galván", "Argentina", Position.CM, Position.CDM, 20, 55, 70, 68, 82, 65, 80));
        players.add(createPlayer("Tarciso", "Brasil", Position.RW, Position.ST, 20, 73, 62, 35, 86, 76, 79));
        players.add(createPlayer("Jorge Mendonça", "Brasil", Position.CAM, Position.ST, 18, 64, 64, 28, 71, 72, 80));
        players.add(createPlayer("Romeu Cambalhota", "Brasil", Position.ST, Position.CF, 19, 65, 58, 27, 75, 69, 76));
        players.add(createPlayer("Hans Bongartz", "Alemanha Ocidental", Position.CAM, Position.CM, 20, 61, 72, 45, 73, 74, 78));
        players.add(createPlayer("Marek Kusto", "Polônia", Position.LW, Position.ST, 18, 60, 55, 29, 74, 69, 76));
        players.add(createPlayer("Ronald Worm", "Alemanha Ocidental", Position.ST, null, 18, 65, 52, 28, 77, 64, 77));
        players.add(createPlayer("Nílton Batata", "Brasil", Position.RW, Position.ST, 18, 63, 55, 27, 77, 74, 76));
        players.add(createPlayer("Miguel Oviedo", "Argentina", Position.CM, Position.CDM, 21, 50, 66, 63, 78, 62, 74));
        players.add(createPlayer("José Navarro", "Peru", Position.RB, null, 21, 42, 58, 68, 77, 56, 71));
        players.add(createPlayer("Mario Galindo", "Chile", Position.RB, null, 20, 43, 56, 68, 78, 56, 73));
        players.add(createPlayer("Juan Machuca", "Chile", Position.RB, null, 21, 41, 56, 70, 80, 55, 72));
        players.add(createPlayer("Christian Lopez", "França", Position.CB, null, 19, 37, 59, 73, 80, 53, 80));
        players.add(createPlayer("Franco Selvaggi", "Itália", Position.ST, null, 19, 64, 50, 26, 75, 63, 77));
        players.add(createPlayer("Jean-Louis Gasset", "França", Position.CM, null, 18, 44, 56, 45, 61, 57, 70));
        players.add(createPlayer("Alain Giresse", "França", Position.CAM, Position.CM, 20, 66, 83, 43, 80, 85, 88));
        players.add(createPlayer("Roger Milla", "Camarões", Position.ST, Position.CF, 20, 76, 62, 26, 84, 81, 86));
        players.add(createPlayer("Eric Gerets", "Bélgica", Position.RB, null, 18, 52, 63, 75, 88, 64, 86));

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
