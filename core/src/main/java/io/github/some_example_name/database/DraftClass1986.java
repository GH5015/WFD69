package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1986. */
public final class DraftClass1986 {

    private DraftClass1986() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Paolo Maldini", "Itália", Position.LB, Position.CB, 18, 52, 68, 80, 87, 69, 94));
        players.add(createPlayer("Davor Šuker", "Iugoslávia", Position.ST, Position.CF, 18, 78, 62, 27, 82, 77, 88));
        players.add(createPlayer("Marcel Desailly", "França", Position.CB, Position.CDM, 18, 43, 65, 77, 90, 59, 90));
        players.add(createPlayer("Fernando Hierro", "Espanha", Position.CB, Position.CDM, 18, 50, 69, 76, 87, 62, 89));
        players.add(createPlayer("Zvonimir Boban", "Iugoslávia", Position.CAM, Position.CM, 18, 67, 79, 44, 77, 83, 87));
        players.add(createPlayer("Didier Deschamps", "França", Position.CDM, Position.CM, 18, 48, 70, 73, 86, 63, 87));
        players.add(createPlayer("Stefan Effenberg", "Alemanha Ocidental", Position.CM, Position.CAM, 18, 62, 78, 63, 85, 75, 88));
        players.add(createPlayer("Youri Djorkaeff", "França", Position.CAM, Position.CF, 18, 68, 75, 36, 78, 81, 87));
        players.add(createPlayer("Giuseppe Signori", "Itália", Position.ST, Position.LW, 18, 73, 62, 27, 81, 77, 86));
        players.add(createPlayer("Andreas Herzog", "Áustria", Position.CAM, Position.CM, 18, 58, 74, 41, 70, 76, 82));
        players.add(createPlayer("Cláudio Taffarel", "Brasil", Position.GK, null, 20, 12, 42, 81, 87, 18, 87));
        players.add(createPlayer("Raí", "Brasil", Position.CAM, Position.CM, 21, 70, 79, 44, 83, 80, 87));
        players.add(createPlayer("Aldair", "Brasil", Position.CB, Position.SW, 21, 41, 66, 77, 86, 59, 87));
        players.add(createPlayer("René Higuita", "Colômbia", Position.GK, null, 20, 26, 61, 77, 86, 44, 82));
        players.add(createPlayer("Rúben Sosa", "Uruguai", Position.ST, Position.LW, 20, 75, 64, 29, 86, 78, 85));
        players.add(createPlayer("Olaf Thon", "Alemanha Ocidental", Position.CM, Position.CAM, 20, 62, 75, 55, 80, 76, 83));
        players.add(createPlayer("Alessandro Costacurta", "Itália", Position.CB, null, 20, 34, 61, 77, 85, 53, 87));
        players.add(createPlayer("Gianluca Pagliuca", "Itália", Position.GK, null, 20, 11, 40, 78, 87, 17, 87));
        players.add(createPlayer("Néstor Sensini", "Argentina", Position.CB, Position.CDM, 20, 41, 66, 74, 86, 60, 84));
        players.add(createPlayer("Mazinho", "Brasil", Position.CM, Position.LB, 20, 55, 73, 68, 83, 72, 83));
        players.add(createPlayer("Müller", "Brasil", Position.ST, Position.RW, 20, 73, 62, 29, 88, 78, 83));
        players.add(createPlayer("Mario Basler", "Alemanha Ocidental", Position.RM, Position.CAM, 18, 63, 73, 41, 79, 77, 84));
        players.add(createPlayer("Oliver Bierhoff", "Alemanha Ocidental", Position.ST, null, 18, 61, 45, 26, 75, 54, 85));
        players.add(createPlayer("Fabrizio Ravanelli", "Itália", Position.ST, Position.CF, 18, 68, 53, 31, 85, 65, 83));
        players.add(createPlayer("Slaven Bilić", "Iugoslávia", Position.CB, null, 18, 36, 59, 71, 84, 52, 82));
        players.add(createPlayer("Dorinel Munteanu", "Romênia", Position.CM, Position.LM, 18, 55, 68, 56, 79, 66, 80));
        players.add(createPlayer("Klas Ingesson", "Suécia", Position.CM, Position.CDM, 18, 48, 61, 59, 80, 57, 79));
        players.add(createPlayer("Martin Dahlin", "Suécia", Position.ST, Position.CF, 18, 67, 55, 29, 83, 66, 82));
        players.add(createPlayer("Francesco Moriero", "Itália", Position.RW, Position.RM, 18, 62, 65, 35, 78, 77, 80));
        players.add(createPlayer("Thomas Strunz", "Alemanha Ocidental", Position.CDM, Position.RB, 18, 45, 62, 65, 80, 58, 81));
        players.add(createPlayer("Paolo Di Canio", "Itália", Position.CF, Position.LW, 18, 66, 67, 29, 77, 81, 84));
        players.add(createPlayer("Jorge Campos", "México", Position.GK, null, 20, 46, 56, 76, 83, 52, 81));
        players.add(createPlayer("Freddy Rincón", "Colômbia", Position.CM, Position.CAM, 20, 64, 71, 57, 90, 74, 83));
        players.add(createPlayer("Ulf Kirsten", "Alemanha Oriental", Position.ST, Position.RW, 21, 74, 58, 31, 87, 72, 84));
        players.add(createPlayer("Thomas Helmer", "Alemanha Ocidental", Position.CB, Position.CDM, 21, 40, 64, 73, 86, 58, 84));
        players.add(createPlayer("Franck Sauzée", "França", Position.CM, Position.CDM, 21, 58, 73, 67, 84, 68, 84));
        players.add(createPlayer("Pedro Troglio", "Argentina", Position.CM, Position.RM, 21, 56, 66, 57, 81, 66, 77));
        players.add(createPlayer("Massimo Crippa", "Itália", Position.CM, Position.CDM, 21, 52, 67, 64, 85, 63, 79));
        players.add(createPlayer("John Harkes", "EUA", Position.CM, Position.RM, 19, 51, 62, 50, 74, 63, 74));
        players.add(createPlayer("Osmar Donizete", "Brasil", Position.ST, Position.LW, 18, 64, 53, 26, 80, 68, 77));
        players.add(createPlayer("Mauro Silva", "Brasil", Position.CDM, null, 18, 48, 62, 71, 87, 59, 86));
        players.add(createPlayer("Aleksandr Mostovoi", "URSS", Position.CAM, null, 18, 65, 78, 38, 74, 84, 85));
        players.add(createPlayer("Matt Le Tissier", "Inglaterra", Position.CAM, Position.CF, 18, 69, 76, 38, 73, 87, 85));
        players.add(createPlayer("Robert Jarni", "Iugoslávia", Position.LB, Position.LWB, 18, 54, 62, 69, 90, 70, 83));
        players.add(createPlayer("Paul Merson", "Inglaterra", Position.CAM, Position.CF, 18, 67, 74, 36, 68, 83, 82));
        players.add(createPlayer("Antonio Benarrivo", "Itália", Position.LB, Position.RB, 18, 45, 56, 66, 85, 63, 82));
        players.add(createPlayer("Rafael Alkorta", "Espanha", Position.CB, Position.RB, 18, 37, 53, 72, 85, 48, 82));
        players.add(createPlayer("Claudio Suárez", "México", Position.CB, null, 18, 35, 50, 69, 85, 46, 82));
        players.add(createPlayer("Álex Aguinaga", "Equador", Position.CAM, Position.CM, 18, 63, 79, 39, 73, 78, 82));
        players.add(createPlayer("Slaviša Jokanović", "Iugoslávia", Position.CDM, null, 18, 46, 67, 64, 81, 62, 81));
        players.add(createPlayer("Pavel Kuka", "Tchecoslováquia", Position.ST, null, 18, 66, 52, 28, 83, 62, 80));
        players.add(createPlayer("Hwang Sun-hong", "Coreia do Sul", Position.ST, null, 18, 68, 52, 30, 84, 61, 80));
        players.add(createPlayer("Dmitri Kharine", "URSS", Position.GK, null, 18, 12, 38, 74, 86, 16, 80));
        players.add(createPlayer("Ioan Lupescu", "Romênia", Position.CM, Position.CDM, 18, 54, 75, 59, 79, 69, 80));
        players.add(createPlayer("Igor Kolyvanov", "URSS", Position.ST, Position.RW, 18, 72, 57, 27, 79, 71, 80));
        players.add(createPlayer("Adolfo Valencia", "Colômbia", Position.ST, null, 18, 67, 46, 24, 81, 64, 79));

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
