package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1985. */
public final class DraftClass1985 {

    private DraftClass1985() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Roberto Baggio", "Itália", Position.CF, Position.CAM, 18, 77, 80, 29, 73, 90, 93));
        players.add(createPlayer("Matthias Sammer", "Alemanha Oriental", Position.CDM, Position.CB, 18, 52, 73, 78, 87, 68, 90));
        players.add(createPlayer("Paul Gascoigne", "Inglaterra", Position.CAM, Position.CM, 18, 65, 80, 46, 79, 87, 88));
        players.add(createPlayer("Claudio Caniggia", "Argentina", Position.RW, Position.ST, 18, 72, 67, 28, 92, 85, 86));
        players.add(createPlayer("Iván Zamorano", "Chile", Position.ST, null, 18, 73, 54, 29, 87, 67, 86));
        players.add(createPlayer("Andreas Möller", "Alemanha Ocidental", Position.CAM, Position.CM, 18, 65, 78, 41, 81, 83, 87));
        players.add(createPlayer("Ciro Ferrara", "Itália", Position.CB, Position.RB, 18, 37, 61, 77, 86, 54, 86));
        players.add(createPlayer("Bodo Illgner", "Alemanha Ocidental", Position.GK, null, 18, 11, 38, 77, 84, 17, 84));
        players.add(createPlayer("David Ginola", "França", Position.LW, Position.CAM, 18, 68, 71, 33, 83, 85, 86));
        players.add(createPlayer("Aron Winter", "Holanda", Position.CM, Position.CDM, 18, 51, 67, 64, 79, 66, 83));
        players.add(createPlayer("Paul Ince", "Inglaterra", Position.CDM, Position.CM, 18, 51, 65, 72, 89, 63, 85));
        players.add(createPlayer("Nicola Berti", "Itália", Position.CM, Position.RM, 18, 56, 67, 59, 83, 67, 82));
        players.add(createPlayer("Guillermo Amor", "Espanha", Position.CM, Position.CAM, 18, 56, 73, 54, 77, 72, 83));
        players.add(createPlayer("Andrés Escobar", "Colômbia", Position.CB, null, 18, 34, 59, 74, 82, 53, 82));
        players.add(createPlayer("Luc Nilis", "Bélgica", Position.ST, Position.CF, 18, 71, 62, 28, 77, 75, 84));
        players.add(createPlayer("Jocelyn Angloma", "França", Position.RB, Position.RWB, 18, 50, 64, 71, 87, 67, 83));
        players.add(createPlayer("José Luis Caminero", "Espanha", Position.CM, Position.CAM, 18, 58, 70, 53, 80, 72, 83));
        players.add(createPlayer("Philippe Albert", "Bélgica", Position.CB, Position.SW, 18, 41, 62, 72, 83, 56, 82));
        players.add(createPlayer("Michael Thomas", "Inglaterra", Position.CM, Position.RM, 18, 53, 62, 57, 78, 61, 78));
        players.add(createPlayer("Uche Okechukwu", "Nigéria", Position.CB, null, 18, 33, 55, 71, 84, 47, 80));
        players.add(createPlayer("Gus Poyet", "Uruguai", Position.CAM, Position.CM, 18, 62, 70, 50, 81, 70, 83));
        players.add(createPlayer("Igor Štimac", "Iugoslávia", Position.CB, null, 18, 36, 59, 72, 84, 52, 81));
        players.add(createPlayer("Kennet Andersson", "Suécia", Position.ST, null, 18, 67, 51, 30, 85, 59, 81));
        players.add(createPlayer("David Rocastle", "Inglaterra", Position.RM, Position.CM, 18, 59, 67, 47, 79, 76, 80));
        players.add(createPlayer("Kubilay Türkyılmaz", "Suíça", Position.ST, Position.CF, 18, 67, 56, 25, 77, 67, 79));
        players.add(createPlayer("Jan Åge Fjørtoft", "Noruega", Position.ST, null, 18, 64, 48, 26, 79, 59, 77));
        players.add(createPlayer("Kazuyoshi Miura", "Japão", Position.ST, Position.LW, 18, 63, 57, 26, 75, 70, 78));
        players.add(createPlayer("Bogdan Stelea", "Romênia", Position.GK, null, 18, 10, 36, 71, 80, 16, 78));
        players.add(createPlayer("Tim Flowers", "Inglaterra", Position.GK, null, 18, 11, 35, 71, 80, 16, 80));
        players.add(createPlayer("Zvonimir Soldo", "Iugoslávia", Position.CDM, Position.CB, 18, 45, 63, 68, 83, 58, 81));
        players.add(createPlayer("Palhinha", "Brasil", Position.CAM, Position.CF, 18, 61, 66, 32, 71, 72, 78));
        players.add(createPlayer("Aurelio Vidmar", "Austrália", Position.CAM, Position.CF, 18, 56, 60, 33, 70, 65, 74));
        players.add(createPlayer("Pieter Huistra", "Holanda", Position.LW, Position.LM, 18, 58, 61, 33, 75, 70, 75));
        players.add(createPlayer("Jorge Dely Valdés", "Panamá", Position.ST, null, 18, 61, 46, 24, 74, 57, 74));
        players.add(createPlayer("Carlos Muñoz", "Equador", Position.ST, null, 18, 60, 46, 22, 71, 57, 71));
        players.add(createPlayer("José del Solar", "Peru", Position.CDM, Position.CM, 18, 43, 59, 61, 74, 55, 75));
        players.add(createPlayer("Efan Ekoku", "Nigéria", Position.ST, null, 18, 61, 48, 26, 77, 59, 74));
        players.add(createPlayer("Stuart Ripley", "Inglaterra", Position.RW, Position.RM, 18, 57, 59, 35, 78, 68, 76));
        players.add(createPlayer("Ian Woan", "Inglaterra", Position.LM, Position.LW, 18, 55, 60, 34, 71, 65, 73));
        players.add(createPlayer("Nando", "Espanha", Position.CB, Position.LB, 18, 36, 57, 64, 76, 54, 76));
        players.add(createPlayer("Gheorghe Popescu", "Romênia", Position.CB, Position.CDM, 18, 33, 64, 73, 84, 56, 86));
        players.add(createPlayer("Basile Boli", "França", Position.CB, null, 18, 37, 57, 74, 89, 51, 84));
        players.add(createPlayer("Dan Petrescu", "Romênia", Position.RB, Position.RM, 18, 47, 67, 67, 84, 64, 83));
        players.add(createPlayer("Jonas Thern", "Suécia", Position.CM, Position.CDM, 18, 61, 70, 61, 90, 71, 83));
        players.add(createPlayer("Emil Kostadinov", "Bulgária", Position.RW, Position.ST, 18, 61, 58, 34, 88, 76, 83));
        players.add(createPlayer("Igor Dobrovolski", "URSS", Position.CAM, Position.RM, 18, 67, 76, 37, 73, 86, 82));
        players.add(createPlayer("Yordan Letchkov", "Bulgária", Position.CAM, Position.CM, 18, 63, 73, 33, 68, 81, 82));
        players.add(createPlayer("Zinho", "Brasil", Position.LM, Position.CM, 18, 57, 73, 47, 75, 74, 82));
        players.add(createPlayer("Meho Kodro", "Iugoslávia", Position.ST, null, 18, 70, 52, 28, 83, 62, 82));
        players.add(createPlayer("Alberto García Aspe", "México", Position.CM, Position.CDM, 18, 56, 73, 59, 79, 71, 81));
        players.add(createPlayer("Lorenzo Minotti", "Itália", Position.CB, Position.SW, 18, 31, 61, 70, 78, 53, 81));
        players.add(createPlayer("Alain Roche", "França", Position.CB, null, 18, 35, 51, 70, 86, 49, 81));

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
