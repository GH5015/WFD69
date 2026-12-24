package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1979. */
public final class DraftClass1979 {

    private DraftClass1979() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Lothar Matthäus", "Alemanha Ocidental", Position.CM, Position.CDM, 18, 62, 74, 70, 87, 73, 93));
        players.add(createPlayer("Rudi Völler", "Alemanha Ocidental", Position.ST, null, 19, 75, 57, 27, 85, 72, 88));
        players.add(createPlayer("Pierre Littbarski", "Alemanha Ocidental", Position.RW, Position.CAM, 19, 68, 74, 34, 77, 86, 87));
        players.add(createPlayer("Danny Blind", "Holanda", Position.CB, Position.RB, 18, 35, 63, 70, 83, 51, 86));
        players.add(createPlayer("Ronnie Whelan", "Irlanda", Position.CM, Position.LM, 18, 56, 79, 60, 79, 70, 84));
        players.add(createPlayer("Jesper Olsen", "Dinamarca", Position.LW, Position.LM, 18, 65, 68, 30, 75, 83, 83));
        players.add(createPlayer("Rune Bratseth", "Noruega", Position.CB, Position.SW, 18, 32, 49, 66, 83, 46, 84));
        players.add(createPlayer("Franky Van der Elst", "Bélgica", Position.CDM, Position.CM, 18, 45, 70, 67, 82, 63, 84));
        players.add(createPlayer("Daniele Massaro", "Itália", Position.ST, Position.RM, 18, 68, 53, 29, 86, 68, 83));
        players.add(createPlayer("Vasyl Rats", "URSS", Position.LM, Position.CM, 18, 57, 74, 48, 79, 73, 83));
        players.add(createPlayer("Sergei Aleinikov", "URSS", Position.CDM, Position.CB, 18, 48, 70, 66, 79, 63, 83));
        players.add(createPlayer("Steve Nicol", "Escócia", Position.RB, Position.CB, 18, 50, 59, 71, 90, 64, 84));
        players.add(createPlayer("Mark Hateley", "Inglaterra", Position.ST, null, 18, 71, 55, 27, 88, 67, 83));
        players.add(createPlayer("Dimitris Saravakos", "Grécia", Position.RW, Position.ST, 18, 64, 64, 32, 75, 81, 83));
        players.add(createPlayer("Clive Allen", "Inglaterra", Position.ST, null, 18, 73, 53, 31, 89, 65, 81));
        players.add(createPlayer("Steve McMahon", "Inglaterra", Position.CDM, Position.CM, 18, 49, 63, 69, 90, 57, 82));
        players.add(createPlayer("João Pinto", "Portugal", Position.RB, null, 18, 48, 58, 66, 90, 64, 82));
        players.add(createPlayer("Sebastiano Nela", "Itália", Position.LB, Position.RB, 18, 51, 63, 69, 88, 64, 82));
        players.add(createPlayer("Roberto Cabañas", "Paraguai", Position.ST, Position.CF, 18, 70, 52, 32, 87, 65, 81));
        players.add(createPlayer("Arnór Guðjohnsen", "Islândia", Position.CF, Position.ST, 18, 73, 68, 25, 72, 83, 80));
        players.add(createPlayer("Thomas von Heesen", "Alemanha Ocidental", Position.CM, Position.CAM, 18, 54, 73, 57, 76, 71, 80));
        players.add(createPlayer("Chendo", "Espanha", Position.RB, null, 18, 45, 57, 69, 87, 59, 81));
        players.add(createPlayer("Miguel Tendillo", "Espanha", Position.CB, null, 18, 35, 52, 69, 87, 45, 80));
        players.add(createPlayer("Josimar", "Brasil", Position.RB, Position.RWB, 18, 47, 55, 65, 85, 58, 79));
        players.add(createPlayer("Elzo", "Brasil", Position.CDM, null, 18, 45, 58, 65, 82, 53, 79));
        players.add(createPlayer("Patricio Yáñez", "Chile", Position.RW, Position.ST, 18, 63, 60, 31, 86, 75, 80));
        players.add(createPlayer("Wolfram Wuttke", "Alemanha Ocidental", Position.CAM, Position.CM, 18, 63, 73, 33, 68, 85, 80));
        players.add(createPlayer("Yannick Stopyra", "França", Position.ST, Position.LW, 18, 66, 48, 25, 86, 64, 79));
        players.add(createPlayer("John Sivebæk", "Dinamarca", Position.RB, Position.RWB, 18, 48, 57, 65, 86, 61, 79));
        players.add(createPlayer("Lars Olsen", "Dinamarca", Position.CB, null, 18, 29, 58, 66, 73, 49, 79));
        players.add(createPlayer("Dave Watson", "Inglaterra", Position.CB, null, 18, 34, 49, 69, 79, 45, 80));
        players.add(createPlayer("Gary Mabbutt", "Inglaterra", Position.CB, Position.CDM, 18, 36, 50, 69, 81, 45, 79));
        players.add(createPlayer("Bernard Casoni", "França", Position.CB, null, 18, 37, 49, 66, 80, 43, 79));
        players.add(createPlayer("Jorge Barrios", "Uruguai", Position.CM, Position.CDM, 18, 60, 68, 60, 88, 68, 79));
        players.add(createPlayer("Waldemar Matysik", "Polônia", Position.CDM, null, 18, 46, 59, 67, 83, 52, 78));
        players.add(createPlayer("Peter Larsson", "Suécia", Position.CB, null, 18, 34, 50, 68, 80, 45, 79));
        players.add(createPlayer("René van der Gijp", "Holanda", Position.RW, null, 18, 63, 60, 29, 68, 76, 78));
        players.add(createPlayer("Luis Flores", "México", Position.ST, null, 18, 68, 49, 29, 82, 62, 78));
        players.add(createPlayer("Dan Corneliusson", "Suécia", Position.ST, Position.RW, 18, 67, 50, 27, 83, 62, 77));
        players.add(createPlayer("José Luis Cuciuffo", "Argentina", Position.CB, Position.RB, 18, 32, 47, 64, 81, 48, 78));
        players.add(createPlayer("William Ayache", "França", Position.RB, null, 18, 47, 55, 64, 89, 62, 77));
        players.add(createPlayer("Gary Shaw", "Inglaterra", Position.ST, Position.CF, 18, 72, 55, 24, 77, 71, 78));
        players.add(createPlayer("Zoran Vulić", "Iugoslávia", Position.RB, Position.CB, 18, 46, 58, 65, 86, 60, 78));
        players.add(createPlayer("Kent Nielsen", "Dinamarca", Position.CB, null, 18, 34, 46, 65, 79, 45, 77));
        players.add(createPlayer("Rainer Ernst", "Alemanha Oriental", Position.CAM, Position.ST, 18, 58, 73, 37, 71, 74, 77));
        players.add(createPlayer("Jonny Otten", "Alemanha Ocidental", Position.LB, Position.CB, 18, 46, 57, 62, 86, 59, 76));
        players.add(createPlayer("Luděk Mikloško", "Tchecoslováquia", Position.GK, null, 18, 12, 38, 70, 82, 17, 82));
        players.add(createPlayer("Tony Coton", "Inglaterra", Position.GK, null, 18, 11, 40, 69, 79, 14, 80));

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
