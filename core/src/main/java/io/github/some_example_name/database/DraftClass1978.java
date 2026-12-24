package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1978. */
public final class DraftClass1978 {

    private DraftClass1978() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Diego Maradona", "Argentina", Position.CAM, Position.CF, 18, 80, 84, 27, 76, 94, 98));
        players.add(createPlayer("Gary Lineker", "Inglaterra", Position.ST, null, 18, 73, 55, 25, 79, 69, 90));
        players.add(createPlayer("Careca", "Brasil", Position.ST, null, 18, 74, 59, 27, 83, 74, 89));
        players.add(createPlayer("Andreas Brehme", "Alemanha Ocidental", Position.LB, Position.LM, 18, 53, 68, 71, 82, 69, 88));
        players.add(createPlayer("Igor Belanov", "URSS", Position.ST, Position.RW, 18, 71, 61, 29, 89, 78, 86));
        players.add(createPlayer("Carlo Ancelotti", "Itália", Position.CM, Position.CDM, 19, 56, 73, 68, 81, 67, 87));
        players.add(createPlayer("Paul McGrath", "Irlanda", Position.CB, Position.CDM, 19, 38, 60, 74, 87, 55, 88));
        players.add(createPlayer("Chris Waddle", "Inglaterra", Position.RW, Position.LW, 18, 66, 69, 31, 78, 84, 86));
        players.add(createPlayer("Carlos Manuel", "Portugal", Position.CM, Position.CAM, 20, 61, 73, 58, 82, 72, 82));
        players.add(createPlayer("Joachim Löw", "Alemanha Ocidental", Position.CAM, Position.ST, 18, 58, 61, 29, 65, 66, 73));
        players.add(createPlayer("Kevin Ratcliffe", "País de Gales", Position.CB, null, 18, 34, 57, 72, 83, 49, 83));
        players.add(createPlayer("Steve Bruce", "Inglaterra", Position.CB, null, 18, 36, 56, 72, 86, 49, 84));
        players.add(createPlayer("Gary Gillespie", "Escócia", Position.CB, null, 18, 33, 57, 69, 78, 50, 79));
        players.add(createPlayer("John Lukic", "Inglaterra", Position.GK, null, 18, 11, 35, 72, 79, 16, 79));
        players.add(createPlayer("Craig Johnston", "Austrália", Position.RM, Position.CAM, 18, 59, 66, 40, 77, 74, 79));
        players.add(createPlayer("Uwe Bein", "Alemanha Ocidental", Position.CAM, Position.CM, 18, 57, 73, 37, 68, 75, 83));
        players.add(createPlayer("Alan Brazil", "Escócia", Position.ST, null, 19, 71, 54, 28, 82, 67, 78));
        players.add(createPlayer("Alex McLeish", "Escócia", Position.CB, null, 19, 34, 60, 75, 87, 51, 84));
        players.add(createPlayer("Mick McCarthy", "Irlanda", Position.CB, null, 19, 32, 55, 71, 85, 46, 78));
        players.add(createPlayer("Sammy Lee", "Inglaterra", Position.CM, Position.RM, 19, 55, 67, 53, 77, 66, 79));
        players.add(createPlayer("Nery Pumpido", "Argentina", Position.GK, null, 21, 12, 40, 79, 84, 18, 81));
        players.add(createPlayer("Hallvar Thoresen", "Noruega", Position.ST, Position.CF, 21, 71, 62, 31, 85, 71, 78));
        players.add(createPlayer("Neville Southall", "País de Gales", Position.GK, null, 20, 11, 38, 77, 87, 17, 88));
        players.add(createPlayer("Hugo Sánchez", "México", Position.ST, Position.CF, 20, 76, 59, 28, 82, 76, 91));
        players.add(createPlayer("Michael Robinson", "Irlanda", Position.ST, null, 20, 67, 54, 30, 84, 62, 75));
        players.add(createPlayer("Quique Setién", "Espanha", Position.CM, Position.CAM, 20, 56, 70, 49, 74, 69, 79));
        players.add(createPlayer("Garth Crooks", "Inglaterra", Position.ST, null, 20, 69, 52, 28, 82, 64, 77));
        players.add(createPlayer("Luther Blissett", "Inglaterra", Position.ST, null, 20, 70, 51, 27, 86, 64, 77));
        players.add(createPlayer("Victor Diogo", "Uruguai", Position.RB, null, 20, 48, 63, 71, 83, 64, 81));
        players.add(createPlayer("Jan Wouters", "Holanda", Position.CDM, Position.CM, 18, 49, 61, 68, 84, 57, 86));
        players.add(createPlayer("Mauro Tassotti", "Itália", Position.RB, Position.CB, 18, 46, 71, 70, 84, 68, 85));
        players.add(createPlayer("Eike Immel", "Alemanha Ocidental", Position.GK, null, 18, 9, 37, 75, 85, 19, 83));
        players.add(createPlayer("Glenn Strömberg", "Suécia", Position.CM, Position.CDM, 18, 57, 69, 62, 87, 68, 82));
        players.add(createPlayer("Hans Pflügler", "Alemanha Ocidental", Position.LB, Position.CB, 18, 46, 58, 67, 83, 61, 81));
        players.add(createPlayer("Mohamed Timoumi", "Marrocos", Position.CAM, Position.CM, 18, 63, 73, 34, 70, 80, 82));
        players.add(createPlayer("Aziz Bouderbala", "Marrocos", Position.RW, Position.CAM, 18, 63, 60, 28, 72, 81, 82));
        players.add(createPlayer("Mehmed Baždarević", "Iugoslávia", Position.CM, Position.CDM, 18, 54, 76, 59, 79, 67, 82));
        players.add(createPlayer("Ivan Gudelj", "Iugoslávia", Position.CDM, Position.CM, 18, 49, 65, 66, 90, 58, 82));
        players.add(createPlayer("Jozef Chovanec", "Tchecoslováquia", Position.CB, Position.CDM, 18, 35, 58, 69, 79, 51, 81));
        players.add(createPlayer("Gabriel Calderón", "Argentina", Position.LM, Position.LW, 18, 65, 71, 44, 78, 78, 81));
        players.add(createPlayer("Juan Simón", "Argentina", Position.CB, Position.SW, 18, 35, 64, 70, 82, 53, 81));
        players.add(createPlayer("Graeme Sharp", "Escócia", Position.ST, null, 18, 65, 51, 28, 85, 66, 80));
        players.add(createPlayer("Robert Prytz", "Suécia", Position.CM, Position.CAM, 18, 52, 74, 54, 76, 68, 79));
        players.add(createPlayer("Pat Bonner", "Irlanda", Position.GK, null, 18, 11, 37, 69, 82, 18, 80));
        players.add(createPlayer("Alain Geiger", "Suíça", Position.CB, Position.CDM, 18, 30, 58, 67, 77, 48, 79));
        players.add(createPlayer("Pedro Pasculli", "Argentina", Position.ST, null, 18, 68, 50, 29, 82, 60, 79));
        players.add(createPlayer("Rui Águas", "Portugal", Position.ST, null, 18, 65, 45, 28, 80, 59, 79));
        players.add(createPlayer("Pablo Larios", "México", Position.GK, null, 18, 9, 37, 67, 78, 14, 77));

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
