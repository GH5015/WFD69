package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1975. */
public final class DraftClass1975 {

    private DraftClass1975() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Zbigniew Boniek", "Polônia", Position.CAM, Position.RW, 19, 71, 77, 43, 83, 83, 90));
        players.add(createPlayer("Karl-Heinz Rummenigge", "Alemanha Ocidental", Position.ST, Position.RW, 19, 75, 63, 31, 87, 78, 92));
        players.add(createPlayer("Bryan Robson", "Inglaterra", Position.CM, Position.CDM, 18, 59, 70, 69, 85, 67, 90));
        players.add(createPlayer("Rinat Dasayev", "URSS", Position.GK, null, 18, 11, 40, 78, 83, 17, 90));
        players.add(createPlayer("Antonio Cabrini", "Itália", Position.LB, Position.LWB, 18, 52, 68, 73, 83, 71, 88));
        players.add(createPlayer("Fulvio Collovati", "Itália", Position.CB, null, 18, 34, 58, 75, 82, 50, 85));
        players.add(createPlayer("Gordon Strachan", "Escócia", Position.CM, Position.RM, 18, 60, 73, 53, 79, 76, 85));
        players.add(createPlayer("Jean-Marie Pfaff", "Bélgica", Position.GK, null, 21, 12, 40, 81, 85, 18, 88));
        players.add(createPlayer("Jan Ceulemans", "Bélgica", Position.CAM, Position.CF, 18, 66, 70, 45, 86, 74, 86));
        players.add(createPlayer("Preben Elkjær", "Dinamarca", Position.ST, null, 18, 71, 56, 29, 89, 75, 87));
        players.add(createPlayer("John Wark", "Escócia", Position.CM, Position.CDM, 18, 55, 64, 64, 81, 60, 81));
        players.add(createPlayer("Mark Lawrenson", "Irlanda", Position.CB, Position.RB, 18, 39, 62, 74, 83, 58, 86));
        players.add(createPlayer("Bruce Grobbelaar", "Rodésia", Position.GK, null, 18, 12, 42, 75, 86, 20, 84));
        players.add(createPlayer("Stefano Tacconi", "Itália", Position.GK, null, 18, 11, 37, 74, 82, 17, 85));
        players.add(createPlayer("Giancarlo Galdiolo", "Itália", Position.CB, null, 21, 36, 57, 76, 84, 49, 75));
        players.add(createPlayer("Salvatore Bagni", "Itália", Position.CM, Position.CDM, 18, 54, 65, 65, 84, 63, 84));
        players.add(createPlayer("Evaristo Beccalossi", "Itália", Position.CAM, null, 19, 64, 75, 32, 67, 82, 82));
        players.add(createPlayer("Bruno Giordano", "Itália", Position.ST, null, 18, 69, 56, 27, 78, 72, 84));
        players.add(createPlayer("Sergio Brio", "Itália", Position.CB, null, 19, 34, 56, 74, 87, 48, 81));
        players.add(createPlayer("Davie Cooper", "Escócia", Position.LW, null, 19, 67, 69, 33, 76, 83, 81));
        players.add(createPlayer("Rüdiger Abramczik", "Alemanha Ocidental", Position.RW, Position.ST, 19, 69, 61, 31, 83, 77, 80));
        players.add(createPlayer("Stefan Majewski", "Polônia", Position.CB, Position.CDM, 19, 41, 61, 69, 82, 56, 79));
        players.add(createPlayer("László Kiss", "Hungria", Position.ST, null, 19, 67, 53, 27, 77, 65, 77));
        players.add(createPlayer("Antonio Alzamendi", "Uruguai", Position.ST, Position.RW, 19, 69, 60, 29, 85, 74, 82));
        players.add(createPlayer("Reinhold Hintermaier", "Áustria", Position.CM, null, 19, 51, 64, 52, 71, 64, 76));
        players.add(createPlayer("Faouzi Mansouri", "Argélia", Position.LB, Position.CB, 19, 38, 54, 62, 73, 52, 73));
        players.add(createPlayer("Kiyoshi Okuma", "Japão", Position.CB, null, 21, 32, 52, 63, 74, 45, 68));
        players.add(createPlayer("Rafael Gordillo", "Espanha", Position.LB, Position.LM, 18, 52, 65, 70, 91, 68, 86));
        players.add(createPlayer("Klaus Augenthaler", "Alemanha Ocidental", Position.CB, Position.SW, 18, 34, 63, 70, 83, 52, 86));
        players.add(createPlayer("Joël Bats", "França", Position.GK, null, 18, 12, 37, 71, 86, 15, 84));
        players.add(createPlayer("Hansi Müller", "Alemanha Ocidental", Position.CAM, Position.CM, 18, 64, 83, 37, 76, 83, 84));
        players.add(createPlayer("Ramaz Shengelia", "URSS", Position.ST, null, 18, 70, 49, 27, 88, 66, 83));
        players.add(createPlayer("Víctor Muñoz", "Espanha", Position.CDM, Position.CM, 18, 49, 61, 68, 87, 60, 83));
        players.add(createPlayer("Włodzimierz Smolarek", "Polônia", Position.LW, Position.ST, 18, 62, 59, 33, 87, 72, 82));
        players.add(createPlayer("Andrade", "Brasil", Position.CDM, Position.CM, 18, 45, 70, 65, 79, 62, 83));
        players.add(createPlayer("Vitaly Daraselia", "URSS", Position.CM, Position.LM, 18, 59, 69, 62, 89, 70, 81));
        players.add(createPlayer("Hipólito Rincón", "Espanha", Position.ST, null, 18, 69, 48, 29, 85, 61, 80));
        players.add(createPlayer("Renato Frederico", "Brasil", Position.CF, Position.CAM, 18, 65, 68, 27, 69, 82, 79));
        players.add(createPlayer("Manuel Sarabia", "Espanha", Position.CF, Position.ST, 18, 68, 64, 27, 69, 81, 79));
        players.add(createPlayer("Piet Wildschut", "Holanda", Position.RB, Position.CDM, 18, 43, 55, 67, 88, 58, 78));
        players.add(createPlayer("Paulo Victor", "Brasil", Position.GK, null, 18, 11, 38, 66, 80, 17, 78));
        players.add(createPlayer("Paul Steiner", "Alemanha Ocidental", Position.CB, null, 18, 33, 46, 65, 80, 45, 78));
        players.add(createPlayer("Robbie James", "País de Gales", Position.CM, Position.RB, 18, 57, 63, 60, 85, 65, 76));
        players.add(createPlayer("Petr Janečka", "Tchecoslováquia", Position.ST, null, 18, 66, 50, 24, 82, 61, 77));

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
