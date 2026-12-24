package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe definitiva do WFL Draft de 1971. */
public final class DraftClass1971 {

    private DraftClass1971() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT, salário.
        players.add(createPlayer("Kevin Keegan", "Inglaterra", Position.CF, Position.RW, 20, 77, 73, 40, 89, 83, 90, 22000));
        players.add(createPlayer("Peter Shilton", "Inglaterra", Position.GK, null, 21, 12, 43, 89, 86, 17, 89, 22000));
        players.add(createPlayer("Hans-Jürgen Dörner", "Alemanha Oriental", Position.CB, Position.CDM, 20, 41, 67, 81, 81, 58, 87, 20000));
        players.add(createPlayer("Andrzej Szarmach", "Polônia", Position.ST, null, 20, 77, 57, 30, 85, 69, 86, 19000));
        players.add(createPlayer("Joachim Streich", "Alemanha Oriental", Position.ST, null, 20, 79, 62, 28, 81, 70, 85, 19000));
        players.add(createPlayer("Nelinho", "Brasil", Position.RB, null, 21, 63, 72, 71, 85, 72, 86, 19000));
        players.add(createPlayer("Zdeněk Nehoda", "Tchecoslováquia", Position.ST, null, 19, 72, 60, 29, 82, 69, 85, 18000));
        players.add(createPlayer("José Velásquez", "Peru", Position.CDM, Position.CM, 19, 52, 70, 72, 84, 64, 81, 18000));
        players.add(createPlayer("Kazimierz Kmiecik", "Polônia", Position.ST, null, 20, 75, 58, 27, 77, 69, 78, 17000));
        players.add(createPlayer("Juan Carlos Oblitas", "Peru", Position.LW, null, 20, 75, 69, 35, 79, 82, 81, 17000));
        players.add(createPlayer("Joe Jordan", "Escócia", Position.ST, null, 19, 68, 51, 33, 88, 58, 82, 17000));
        players.add(createPlayer("Dudu Georgescu", "Romênia", Position.ST, null, 20, 73, 54, 29, 84, 65, 82, 19000));
        players.add(createPlayer("Vicente del Bosque", "Espanha", Position.CM, Position.CDM, 20, 56, 73, 68, 79, 65, 83, 15000));
        players.add(createPlayer("Dirceu", "Brasil", Position.CM, Position.LW, 19, 65, 74, 46, 77, 78, 85, 19000));
        players.add(createPlayer("Waldir Peres", "Brasil", Position.GK, null, 20, 13, 41, 81, 79, 18, 82, 17000));
        players.add(createPlayer("Mirandinha", "Brasil", Position.ST, null, 19, 69, 54, 28, 78, 66, 77, 14000));
        players.add(createPlayer("Abel Braga", "Brasil", Position.CB, null, 19, 34, 53, 70, 80, 47, 76, 13000));
        players.add(createPlayer("Gil", "Brasil", Position.RW, Position.ST, 20, 72, 62, 31, 85, 78, 80, 15000));
        players.add(createPlayer("Ralf Edström", "Suécia", Position.ST, null, 18, 69, 55, 30, 86, 61, 82, 20000));
        players.add(createPlayer("Roland Sandberg", "Suécia", Position.ST, Position.LW, 19, 68, 60, 33, 79, 73, 79, 15000));
        players.add(createPlayer("Per Røntved", "Dinamarca", Position.CB, Position.SW, 21, 39, 66, 78, 87, 57, 80, 18000));
        players.add(createPlayer("Johnny Hansen", "Dinamarca", Position.RB, Position.CB, 18, 40, 55, 67, 77, 55, 78, 12000));
        players.add(createPlayer("Teitur Þórðarson", "Islândia", Position.ST, null, 19, 63, 50, 27, 74, 59, 75, 11000));
        players.add(createPlayer("Don Givens", "Irlanda", Position.ST, null, 21, 71, 56, 31, 83, 66, 79, 13000));
        players.add(createPlayer("Liam O'Kane", "Irlanda do Norte", Position.LB, null, 19, 41, 53, 64, 72, 55, 72, 11000));
        players.add(createPlayer("Martin Buchan", "Escócia", Position.CB, null, 21, 34, 61, 79, 84, 52, 82, 16000));
        players.add(createPlayer("John Robertson", "Escócia", Position.LW, null, 18, 67, 67, 33, 75, 80, 85, 17000));
        players.add(createPlayer("David Hay", "Escócia", Position.CM, Position.RB, 23, 56, 71, 71, 82, 64, 79, 15000));
        players.add(createPlayer("John Blackley", "Escócia", Position.CB, null, 23, 33, 57, 75, 81, 47, 74, 13000));
        players.add(createPlayer("Alan Rough", "Escócia", Position.GK, null, 19, 12, 35, 73, 76, 17, 78, 13000));
        players.add(createPlayer("Trevor Cherry", "Inglaterra", Position.LB, Position.CB, 23, 44, 61, 76, 84, 56, 79, 13000));
        players.add(createPlayer("Phil Thompson", "Inglaterra", Position.CB, null, 17, 30, 55, 67, 70, 46, 84, 18000));
        players.add(createPlayer("Ray Kennedy", "Inglaterra", Position.ST, Position.CM, 19, 73, 68, 43, 87, 70, 84, 18000));
        players.add(createPlayer("David Nish", "Inglaterra", Position.LB, null, 23, 49, 66, 74, 80, 62, 77, 13000));
        players.add(createPlayer("John Richards", "Inglaterra", Position.ST, null, 20, 69, 52, 26, 76, 64, 78, 14000));
        players.add(createPlayer("Alan Sunderland", "Inglaterra", Position.RW, Position.ST, 18, 60, 56, 32, 74, 68, 78, 14000));
        players.add(createPlayer("Brian Talbot", "Inglaterra", Position.CM, null, 18, 49, 59, 53, 74, 56, 78, 13000));
        players.add(createPlayer("Felix Magath", "Alemanha Ocidental", Position.CAM, Position.CM, 18, 60, 74, 42, 70, 75, 85, 18000));
        players.add(createPlayer("Bernd Hölzenbein", "Alemanha Ocidental", Position.LW, Position.ST, 25, 79, 70, 41, 85, 77, 83, 16000));
        players.add(createPlayer("Paul Mariner", "Inglaterra", Position.ST, null, 18, 61, 47, 28, 79, 56, 81, 15000));

        return players;
    }

    private static Player createPlayer(String name, String nationality, Position primaryPos, Position secondaryPos,
                                       int age, int atk, int pas, int def, int fis, int dri,
                                       int potential, double salary) {
        Map<String, Integer> attrs = new HashMap<>();
        attrs.put("ataque", atk);
        attrs.put("passe", pas);
        attrs.put("defesa", def);
        attrs.put("fisico", fis);
        attrs.put("drible", dri);

        return new Player(name, nationality, primaryPos, secondaryPos, age,
            new TechnicalAttributes(attrs), potential, salary);
    }
}
