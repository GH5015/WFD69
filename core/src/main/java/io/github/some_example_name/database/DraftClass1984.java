package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1984. */
public final class DraftClass1984 {

    private DraftClass1984() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Romário", "Brasil", Position.ST, Position.CF, 18, 81, 63, 26, 79, 87, 94));
        players.add(createPlayer("Hristo Stoichkov", "Bulgária", Position.LW, Position.ST, 18, 76, 70, 34, 87, 83, 92));
        players.add(createPlayer("George Weah", "Libéria", Position.ST, Position.CF, 18, 73, 58, 28, 92, 77, 92));
        players.add(createPlayer("Eric Cantona", "França", Position.CF, Position.CAM, 18, 73, 74, 34, 88, 82, 90));
        players.add(createPlayer("Thomas Häßler", "Alemanha Ocidental", Position.CAM, Position.CM, 18, 63, 79, 46, 77, 85, 87));
        players.add(createPlayer("Gianfranco Zola", "Itália", Position.CF, Position.CAM, 18, 69, 74, 29, 72, 86, 89));
        players.add(createPlayer("Tony Adams", "Inglaterra", Position.CB, null, 18, 34, 59, 78, 90, 50, 88));
        players.add(createPlayer("David Platt", "Inglaterra", Position.CM, Position.CAM, 18, 62, 71, 57, 83, 70, 86));
        players.add(createPlayer("Teddy Sheringham", "Inglaterra", Position.ST, Position.CF, 18, 71, 65, 30, 78, 70, 86));
        players.add(createPlayer("Stefan Reuter", "Alemanha Ocidental", Position.RB, Position.RM, 18, 50, 65, 71, 89, 67, 85));
        players.add(createPlayer("José Mari Bakero", "Espanha", Position.CAM, Position.CF, 21, 69, 75, 49, 83, 75, 84));
        players.add(createPlayer("Txiki Begiristain", "Espanha", Position.LW, Position.RW, 20, 69, 71, 33, 80, 83, 83));
        players.add(createPlayer("Flemming Povlsen", "Dinamarca", Position.ST, Position.RW, 18, 66, 55, 29, 80, 67, 78));
        players.add(createPlayer("Miguel Ángel Nadal", "Espanha", Position.CB, Position.CDM, 18, 42, 62, 72, 88, 58, 83));
        players.add(createPlayer("Thomas Doll", "Alemanha Oriental", Position.CAM, Position.CF, 18, 63, 69, 37, 77, 76, 81));
        players.add(createPlayer("Rommel Fernández", "Panamá", Position.ST, null, 18, 67, 48, 26, 83, 60, 78));
        players.add(createPlayer("Rob Witschge", "Holanda", Position.LM, Position.CM, 18, 56, 68, 45, 73, 72, 79));
        players.add(createPlayer("Guillermo Sanguinetti", "Uruguai", Position.RB, Position.CB, 18, 38, 52, 62, 73, 52, 72));
        players.add(createPlayer("Henk Fräser", "Holanda", Position.CB, Position.RB, 18, 34, 55, 68, 82, 49, 77));
        players.add(createPlayer("Albeiro Usuriaga", "Colômbia", Position.ST, Position.RW, 18, 65, 53, 26, 82, 71, 77));
        players.add(createPlayer("Vladimir Quesada", "Costa Rica", Position.RB, Position.CB, 18, 38, 51, 59, 70, 52, 70));
        players.add(createPlayer("Ramiro Castillo", "Bolívia", Position.CAM, Position.CM, 18, 54, 63, 35, 67, 68, 74));
        players.add(createPlayer("Wilfred Agbonavbare", "Nigéria", Position.GK, null, 18, 10, 32, 67, 78, 15, 72));
        players.add(createPlayer("Byron Tenorio", "Equador", Position.LB, Position.CB, 18, 34, 48, 56, 68, 47, 68));
        players.add(createPlayer("Miguel Miranda", "Peru", Position.GK, null, 18, 10, 32, 63, 71, 15, 70));
        players.add(createPlayer("Michel van Oostrum", "Holanda", Position.ST, null, 18, 59, 44, 22, 68, 55, 69));
        players.add(createPlayer("Massimo Brambati", "Itália", Position.CB, Position.RB, 18, 32, 51, 60, 72, 47, 71));
        players.add(createPlayer("José Luis Carranza", "Peru", Position.CDM, Position.CM, 20, 43, 59, 64, 80, 56, 74));
        players.add(createPlayer("Stefano Borgonovo", "Itália", Position.ST, null, 20, 68, 51, 26, 80, 64, 77));
        players.add(createPlayer("Danny Wallace", "Inglaterra", Position.LW, Position.ST, 20, 65, 59, 30, 81, 74, 75));
        players.add(createPlayer("Dean Saunders", "País de Gales", Position.ST, null, 20, 71, 54, 28, 86, 65, 80));
        players.add(createPlayer("Clayton Blackmore", "País de Gales", Position.LB, Position.RB, 20, 46, 61, 66, 81, 62, 77));
        players.add(createPlayer("Ernesto Valverde", "Espanha", Position.LW, Position.CF, 20, 65, 63, 31, 76, 74, 76));
        players.add(createPlayer("Alberigo Evani", "Itália", Position.LM, Position.CM, 21, 59, 73, 54, 79, 74, 81));
        players.add(createPlayer("Srečko Katanec", "Iugoslávia", Position.CDM, Position.CB, 21, 47, 68, 73, 87, 61, 82));
        players.add(createPlayer("Neil Webb", "Inglaterra", Position.CM, Position.CAM, 21, 62, 74, 56, 82, 72, 80));
        players.add(createPlayer("Roland Nilsson", "Suécia", Position.RB, Position.CB, 21, 46, 64, 71, 85, 64, 81));
        players.add(createPlayer("Dražen Ladić", "Iugoslávia", Position.GK, null, 21, 11, 40, 78, 85, 18, 81));
        players.add(createPlayer("Stan Valckx", "Holanda", Position.CB, Position.RB, 21, 38, 60, 71, 84, 55, 77));
        players.add(createPlayer("Mario Been", "Holanda", Position.CAM, Position.CM, 21, 58, 69, 40, 73, 74, 74));
        players.add(createPlayer("Dejan Savićević", "Iugoslávia", Position.CAM, Position.CF, 18, 72, 78, 39, 76, 89, 89));
        players.add(createPlayer("Paulo Futre", "Portugal", Position.LW, Position.ST, 18, 73, 73, 34, 84, 89, 88));
        players.add(createPlayer("Enzo Scifo", "Bélgica", Position.CAM, Position.CM, 18, 67, 87, 44, 82, 86, 87));
        players.add(createPlayer("Krasimir Balakov", "Bulgária", Position.CAM, Position.CM, 18, 60, 80, 38, 74, 79, 86));
        players.add(createPlayer("Anthony Yeboah", "Gana", Position.ST, null, 18, 72, 52, 29, 89, 70, 85));
        players.add(createPlayer("Abel Balbo", "Argentina", Position.ST, null, 18, 70, 51, 29, 88, 66, 84));
        players.add(createPlayer("Miroslav Đukić", "Iugoslávia", Position.CB, null, 18, 34, 62, 67, 80, 52, 84));
        players.add(createPlayer("Les Ferdinand", "Inglaterra", Position.ST, null, 18, 65, 51, 28, 86, 63, 84));
        players.add(createPlayer("Wim Jonk", "Holanda", Position.CM, Position.CDM, 18, 54, 74, 57, 79, 72, 84));
        players.add(createPlayer("Martin Keown", "Inglaterra", Position.CB, Position.CDM, 18, 35, 49, 71, 85, 49, 83));
        players.add(createPlayer("François Omam-Biyik", "Camarões", Position.ST, null, 18, 67, 53, 27, 90, 64, 81));
        players.add(createPlayer("Kim Joo-sung", "Coreia do Sul", Position.LW, Position.CB, 18, 64, 58, 35, 83, 75, 81));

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
