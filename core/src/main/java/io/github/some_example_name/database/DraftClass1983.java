package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1983. */
public final class DraftClass1983 {

    private DraftClass1983() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Gheorghe Hagi", "Romênia", Position.CAM, Position.RW, 18, 73, 83, 34, 75, 88, 91));
        players.add(createPlayer("Dragan Stojković", "Iugoslávia", Position.CAM, Position.CM, 18, 69, 81, 36, 73, 86, 87));
        players.add(createPlayer("Laurent Blanc", "França", Position.CB, Position.SW, 18, 43, 68, 76, 82, 61, 89));
        players.add(createPlayer("Jürgen Kohler", "Alemanha Ocidental", Position.CB, null, 18, 34, 57, 79, 89, 49, 89));
        players.add(createPlayer("José Luis Chilavert", "Paraguai", Position.GK, null, 18, 20, 56, 77, 85, 24, 87));
        players.add(createPlayer("Darko Pančev", "Iugoslávia", Position.ST, null, 18, 75, 52, 27, 81, 67, 84));
        players.add(createPlayer("Norman Whiteside", "Irlanda do Norte", Position.CAM, Position.CF, 18, 71, 72, 50, 90, 73, 82));
        players.add(createPlayer("Karl-Heinz Riedle", "Alemanha Ocidental", Position.ST, null, 18, 72, 54, 29, 86, 65, 85));
        players.add(createPlayer("Des Walker", "Inglaterra", Position.CB, null, 18, 33, 56, 77, 92, 52, 84));
        players.add(createPlayer("Denis Irwin", "Irlanda", Position.LB, Position.RB, 18, 49, 66, 73, 84, 67, 85));
        players.add(createPlayer("Trifon Ivanov", "Bulgária", Position.CB, null, 18, 36, 56, 74, 88, 50, 82));
        players.add(createPlayer("John Jensen", "Dinamarca", Position.CM, Position.CDM, 18, 51, 64, 60, 77, 60, 78));
        players.add(createPlayer("Anders Limpar", "Suécia", Position.LW, Position.CAM, 18, 63, 68, 34, 75, 80, 80));
        players.add(createPlayer("Tony Cottee", "Inglaterra", Position.ST, null, 18, 69, 51, 25, 75, 64, 79));
        players.add(createPlayer("Gary Pallister", "Inglaterra", Position.CB, null, 18, 33, 58, 74, 89, 51, 85));
        players.add(createPlayer("Leonel Álvarez", "Colômbia", Position.CDM, Position.CM, 18, 45, 63, 67, 81, 58, 80));
        players.add(createPlayer("Tony Dorigo", "Austrália", Position.LB, Position.LM, 18, 48, 61, 67, 79, 64, 79));
        players.add(createPlayer("Aykut Kocaman", "Turquia", Position.ST, Position.CF, 18, 65, 54, 26, 75, 66, 78));
        players.add(createPlayer("Colin Hendry", "Escócia", Position.CB, null, 18, 34, 54, 71, 88, 46, 82));
        players.add(createPlayer("Quique Sánchez Flores", "Espanha", Position.RB, Position.CB, 18, 42, 57, 66, 77, 57, 79));
        players.add(createPlayer("Gustavo Quinteros", "Bolívia", Position.CB, null, 18, 30, 50, 60, 73, 43, 71));
        players.add(createPlayer("John van Loen", "Holanda", Position.ST, null, 18, 65, 48, 27, 80, 58, 74));
        players.add(createPlayer("Carlos Luis Morales", "Equador", Position.GK, null, 18, 10, 33, 65, 73, 15, 71));
        players.add(createPlayer("Anthony Baffoe", "Gana", Position.CB, Position.RB, 18, 34, 52, 62, 75, 51, 72));
        players.add(createPlayer("Hansi Flick", "Alemanha Ocidental", Position.CM, Position.CDM, 18, 48, 61, 56, 71, 58, 75));
        players.add(createPlayer("Carlton Palmer", "Inglaterra", Position.CM, Position.CDM, 18, 43, 55, 59, 78, 52, 75));
        players.add(createPlayer("Iain Dowie", "Irlanda do Norte", Position.ST, null, 18, 60, 44, 26, 79, 54, 72));
        players.add(createPlayer("Robbie Earle", "Jamaica", Position.CM, Position.CAM, 18, 55, 62, 46, 75, 63, 76));
        players.add(createPlayer("Neil Redfearn", "Inglaterra", Position.CM, Position.CAM, 18, 52, 62, 47, 72, 61, 73));
        players.add(createPlayer("Gary Ablett", "Inglaterra", Position.LB, Position.CB, 18, 36, 53, 62, 73, 51, 74));
        players.add(createPlayer("Colin Calderwood", "Escócia", Position.CB, null, 18, 30, 51, 65, 79, 44, 75));
        players.add(createPlayer("Peter Beagrie", "Inglaterra", Position.LW, Position.LM, 18, 57, 60, 32, 71, 71, 73));
        players.add(createPlayer("Neil McDonald", "Inglaterra", Position.RB, Position.CM, 18, 41, 55, 58, 72, 54, 71));
        players.add(createPlayer("John Moshoeu", "África do Sul", Position.CAM, Position.CM, 18, 56, 65, 36, 68, 69, 76));
        players.add(createPlayer("Mika Aaltonen", "Finlândia", Position.CM, Position.CAM, 18, 47, 58, 43, 65, 59, 70));
        players.add(createPlayer("Manolo Sanchís", "Espanha", Position.CB, Position.CDM, 18, 36, 67, 75, 87, 54, 86));
        players.add(createPlayer("Rafael Martín Vázquez", "Espanha", Position.CAM, Position.CM, 18, 66, 74, 35, 73, 85, 84));
        players.add(createPlayer("Marc Degryse", "Bélgica", Position.CAM, Position.CF, 18, 66, 72, 36, 70, 84, 83));
        players.add(createPlayer("Zetti", "Brasil", Position.GK, null, 18, 9, 37, 71, 81, 16, 83));
        players.add(createPlayer("Evair", "Brasil", Position.ST, Position.CF, 18, 67, 63, 29, 82, 73, 83));
        players.add(createPlayer("Aljoša Asanović", "Iugoslávia", Position.CM, Position.CAM, 18, 56, 74, 58, 78, 69, 82));
        players.add(createPlayer("Tomáš Skuhravý", "Tchecoslováquia", Position.ST, null, 18, 69, 51, 26, 87, 64, 82));
        players.add(createPlayer("Ľubomír Moravčík", "Tchecoslováquia", Position.CAM, Position.LM, 18, 62, 74, 33, 69, 81, 82));
        players.add(createPlayer("Andreas Thom", "Alemanha Oriental", Position.CF, Position.ST, 18, 72, 71, 29, 72, 84, 82));
        players.add(createPlayer("Jon Andoni Goikoetxea", "Espanha", Position.RW, Position.LW, 18, 60, 69, 31, 77, 76, 82));
        players.add(createPlayer("Rui Barros", "Portugal", Position.CF, Position.CAM, 18, 65, 65, 26, 70, 80, 80));
        players.add(createPlayer("John Bosman", "Holanda", Position.ST, null, 18, 70, 54, 32, 89, 65, 81));
        players.add(createPlayer("Oliver Reck", "Alemanha Ocidental", Position.GK, null, 18, 12, 38, 72, 80, 17, 81));
        players.add(createPlayer("Pablo Bengoechea", "Uruguai", Position.CAM, null, 18, 59, 75, 36, 67, 77, 80));
        players.add(createPlayer("Johnny Ekström", "Suécia", Position.ST, null, 18, 67, 49, 28, 86, 64, 79));
        players.add(createPlayer("Silas", "Brasil", Position.CAM, Position.CM, 18, 63, 74, 33, 69, 84, 80));
        players.add(createPlayer("Manfred Binz", "Alemanha Ocidental", Position.CB, Position.SW, 18, 33, 62, 70, 77, 50, 80));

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
