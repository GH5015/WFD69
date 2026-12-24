package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1973. */
public final class DraftClass1973 {

    private DraftClass1973() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Michel Platini", "França", Position.CAM, Position.CM, 18, 66, 80, 37, 68, 81, 95));
        players.add(createPlayer("Mario Kempes", "Argentina", Position.ST, Position.CF, 19, 77, 64, 30, 85, 79, 91));
        players.add(createPlayer("Marco Tardelli", "Itália", Position.CM, Position.CDM, 19, 58, 69, 73, 87, 67, 89));
        players.add(createPlayer("Hans Krankl", "Áustria", Position.ST, null, 20, 78, 55, 27, 85, 69, 87));
        players.add(createPlayer("Alan Hansen", "Escócia", Position.CB, null, 18, 38, 66, 74, 79, 62, 88));
        players.add(createPlayer("Steve Coppell", "Inglaterra", Position.RW, Position.RM, 18, 68, 68, 40, 84, 80, 84));
        players.add(createPlayer("Vladimir Petrović", "Iugoslávia", Position.CAM, Position.RW, 18, 68, 77, 37, 72, 83, 85));
        players.add(createPlayer("Safet Sušić", "Iugoslávia", Position.CAM, Position.CF, 18, 67, 76, 31, 73, 85, 88));
        players.add(createPlayer("Ivica Šurjak", "Iugoslávia", Position.LW, Position.LM, 20, 73, 69, 38, 83, 81, 84));
        players.add(createPlayer("Dražen Mužinić", "Iugoslávia", Position.CM, Position.CDM, 20, 53, 69, 69, 83, 65, 80));
        players.add(createPlayer("Aleksandar Trifunović", "Iugoslávia", Position.CM, null, 19, 54, 68, 58, 75, 66, 78));
        players.add(createPlayer("Jan Peters", "Holanda", Position.CM, Position.CAM, 19, 59, 73, 50, 75, 72, 81));
        players.add(createPlayer("Bruno Pezzey", "Áustria", Position.CB, Position.CDM, 18, 41, 62, 74, 85, 56, 85));
        players.add(createPlayer("Herbert Prohaska", "Áustria", Position.CM, Position.CAM, 18, 57, 75, 55, 74, 74, 87));
        players.add(createPlayer("Uli Stielike", "Alemanha Ocidental", Position.CDM, Position.CB, 18, 50, 69, 74, 85, 63, 88));
        players.add(createPlayer("Wolfgang Dremmler", "Alemanha Ocidental", Position.CDM, Position.CM, 19, 49, 66, 68, 84, 60, 81));
        players.add(createPlayer("Gabriele Oriali", "Itália", Position.CDM, Position.CM, 20, 49, 66, 73, 85, 60, 83));
        players.add(createPlayer("Francesco Graziani", "Itália", Position.ST, Position.CF, 20, 72, 58, 31, 86, 67, 85));
        players.add(createPlayer("Roberto Pruzzo", "Itália", Position.ST, null, 18, 68, 51, 27, 80, 63, 84));
        players.add(createPlayer("Patrizio Sala", "Itália", Position.CM, Position.CDM, 18, 48, 61, 58, 73, 58, 78));
        players.add(createPlayer("Christian Sarramagna", "França", Position.LW, null, 21, 68, 65, 38, 79, 77, 76));
        players.add(createPlayer("Jean-Paul Bertrand-Demanes", "França", Position.GK, null, 21, 13, 40, 81, 82, 18, 79));
        players.add(createPlayer("João Alves", "Portugal", Position.CAM, Position.CM, 20, 62, 76, 43, 71, 79, 83));
        players.add(createPlayer("Shéu Han", "Portugal", Position.CM, Position.CDM, 20, 53, 68, 62, 77, 65, 79));
        players.add(createPlayer("Jean Tigana", "França", Position.CM, Position.CDM, 18, 61, 68, 63, 89, 69, 87));
        players.add(createPlayer("Bruno Conti", "Itália", Position.RW, Position.RM, 18, 67, 65, 30, 77, 84, 88));
        players.add(createPlayer("Dominique Rocheteau", "França", Position.RW, Position.ST, 18, 69, 66, 33, 78, 87, 86));
        players.add(createPlayer("Claudio Gentile", "Itália", Position.CB, Position.RB, 20, 40, 60, 78, 91, 52, 87));
        players.add(createPlayer("Harald Schumacher", "Alemanha Ocidental", Position.GK, null, 19, 12, 43, 79, 90, 17, 88));
        players.add(createPlayer("Luis Arconada", "Espanha", Position.GK, null, 19, 14, 41, 78, 91, 18, 87));
        players.add(createPlayer("Trevor Francis", "Inglaterra", Position.ST, Position.CF, 19, 78, 62, 27, 88, 81, 85));
        players.add(createPlayer("Cha Bum-kun", "Coreia do Sul", Position.ST, Position.RW, 20, 77, 62, 29, 92, 76, 86));
        players.add(createPlayer("Tibor Nyilasi", "Hungria", Position.CM, Position.ST, 18, 63, 73, 66, 90, 70, 85));
        players.add(createPlayer("András Törőcsik", "Hungria", Position.CF, Position.ST, 18, 71, 70, 29, 71, 88, 83));
        players.add(createPlayer("Aleksandr Chivadze", "URSS", Position.CB, Position.SW, 18, 34, 62, 69, 82, 52, 84));
        players.add(createPlayer("Alberto Tarantini", "Argentina", Position.LB, Position.CB, 18, 51, 62, 69, 88, 67, 83));
        players.add(createPlayer("Américo Gallego", "Argentina", Position.CDM, null, 18, 47, 71, 66, 82, 60, 84));
        players.add(createPlayer("Jesús María Zamora", "Espanha", Position.CM, Position.CAM, 18, 55, 76, 59, 79, 71, 83));
        players.add(createPlayer("Alessandro Altobelli", "Itália", Position.ST, null, 18, 72, 50, 32, 87, 66, 86));
        players.add(createPlayer("Ásgeir Sigurvinsson", "Islândia", Position.CAM, Position.CM, 18, 64, 79, 41, 73, 83, 85));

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
