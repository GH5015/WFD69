package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DraftClass1970 {

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Mapeamento dos jogadores da Draft Class 1970 (Nome, País, Primária, Secundária, Idade, ATA, PAS, DEF, FIS, DRI, Potencial, Salário)
        players.add(createPlayer("Neeskens", "Holanda", Position.CM, Position.CDM, 18, 77, 80, 75, 87, 75, 90, 15000));
        players.add(createPlayer("Hoeneß", "Alemanha", Position.ST, Position.CF, 18, 78, 70, 45, 88, 79, 87, 14000));
        players.add(createPlayer("Simonsen", "Dinamarca", Position.RW, Position.CF, 17, 74, 75, 35, 72, 91, 88, 13000));
        players.add(createPlayer("Rep", "Holanda", Position.RW, Position.CF, 18, 76, 65, 34, 81, 83, 86, 12000));
        players.add(createPlayer("Bonhof", "Alemanha", Position.CDM, Position.CM, 18, 67, 75, 62, 90, 68, 87, 12000));
        players.add(createPlayer("Causio", "Itália", Position.RW, Position.RM, 21, 80, 83, 38, 72, 87, 86, 18000));
        players.add(createPlayer("Deyna", "Polônia", Position.CAM, Position.CM, 22, 79, 89, 45, 70, 79, 89, 20000));
        players.add(createPlayer("Haan", "Holanda", Position.CDM, Position.CB, 21, 66, 79, 68, 79, 66, 85, 15000));
        players.add(createPlayer("Chinaglia", "Itália", Position.ST, Position.CF, 23, 85, 56, 32, 90, 67, 85, 17000));
        players.add(createPlayer("Trésor", "França", Position.CB, Position.CDM, 20, 44, 63, 82, 85, 59, 87, 16000));
        players.add(createPlayer("Brooking", "Inglaterra", Position.CM, Position.CAM, 22, 67, 81, 43, 68, 77, 83, 15000));
        players.add(createPlayer("Clemence", "Inglaterra", Position.GK, null, 21, 18, 40, 89, 80, 20, 87, 16000));
        players.add(createPlayer("Leão", "Brasil", Position.GK, null, 20, 14, 37, 88, 79, 18, 87, 17000));
        players.add(createPlayer("Bettega", "Itália", Position.ST, Position.CF, 19, 75, 54, 31, 76, 66, 87, 14000));
        players.add(createPlayer("Cubillas", "Peru", Position.CAM, Position.CF, 20, 83, 80, 35, 75, 86, 88, 21000));
        players.add(createPlayer("Ahumada", "Argentina", Position.CDM, Position.CM, 20, 56, 58, 34, 71, 59, 77, 11000));
        players.add(createPlayer("Kapellmann", "Alemanha", Position.CM, Position.CDM, 21, 58, 70, 62, 80, 60, 80, 12000));
        players.add(createPlayer("Buljan", "Iugoslávia", Position.CB, Position.CDM, 22, 40, 56, 83, 88, 55, 81, 14000));
        players.add(createPlayer("Dalglish", "Escócia", Position.CF, Position.ST, 18, 71, 70, 31, 72, 81, 91, 18000));
        players.add(createPlayer("Croy", "Alemanha Oriental", Position.GK, null, 23, 14, 38, 90, 81, 17, 86, 18000));
        players.add(createPlayer("Herzog", "Alemanha Oriental", Position.CM, Position.CAM, 23, 66, 60, 36, 75, 60, 77, 10000));
        players.add(createPlayer("R. van de Kerkhof", "Holanda", Position.RW, Position.RM, 18, 67, 61, 31, 89, 80, 84, 13000));
        players.add(createPlayer("W. van de Kerkhof", "Holanda", Position.RM, Position.RW, 18, 57, 64, 53, 84, 69, 82, 13000));
        players.add(createPlayer("Lato", "Polônia", Position.RW, Position.CF, 19, 71, 61, 34, 93, 78, 89, 16000));
        players.add(createPlayer("Zé Maria", "Brasil", Position.RB, Position.RM, 21, 50, 61, 79, 88, 66, 82, 15000));
        players.add(createPlayer("McQueen", "Escócia", Position.CB, Position.CDM, 17, 32, 43, 75, 84, 40, 82, 10000));
        players.add(createPlayer("Okudera", "Japão", Position.RM, Position.CM, 18, 48, 55, 38, 72, 59, 78, 9000));
        players.add(createPlayer("Rote Jr.", "EUA", Position.RM, Position.CM, 21, 54, 48, 31, 76, 67, 71, 8000));
        players.add(createPlayer("Hellström", "Suécia", Position.GK, null, 20, 12, 37, 84, 79, 18, 84, 14000));
        players.add(createPlayer("Panenka", "Tchecoslováquia", Position.CAM, Position.CM, 21, 68, 90, 31, 69, 74, 85, 16000));
        players.add(createPlayer("Džajić", "Iugoslávia", Position.LW, Position.CF, 23, 84, 80, 32, 78, 93, 89, 21000));
        players.add(createPlayer("M. Olsen", "Dinamarca", Position.CB, Position.CDM, 20, 41, 65, 71, 81, 58, 84, 13000));
        players.add(createPlayer("Lund", "Dinamarca", Position.LW, Position.CF, 21, 76, 70, 28, 74, 81, 77, 13000));
        players.add(createPlayer("Bonev", "Bulgária", Position.CAM, Position.CF, 23, 83, 85, 35, 74, 84, 85, 17000));
        players.add(createPlayer("Asensi", "Espanha", Position.CM, Position.CAM, 20, 59, 74, 47, 68, 70, 83, 12000));
        players.add(createPlayer("António Oliveira", "Portugal", Position.CAM, Position.CM, 17, 41, 63, 30, 56, 63, 80, 9000));
        players.add(createPlayer("Morena", "Uruguai", Position.ST, Position.CF, 18, 65, 49, 26, 72, 64, 85, 11000));
        players.add(createPlayer("Caszely", "Chile", Position.ST, Position.CF, 20, 75, 53, 30, 85, 71, 83, 14000));
        players.add(createPlayer("Oleg Blokhin", "URSS", Position.LW, Position.ST, 18, 70, 67, 35, 90, 84, 90, 17600));
        players.add(createPlayer("Marinho Chagas", "Brasil", Position.LB, Position.LWB, 18, 52, 65, 69, 91, 71, 85, 13600));

        return players;
    }

    private static Player createPlayer(String name, String nationality, Position primaryPos, Position secondaryPos,
                                       int age, int atk, int pas, int def, int fis, int dri,
                                       int pot, double salary) {
        Map<String, Integer> attrs = new HashMap<>();
        attrs.put("ataque", atk);
        attrs.put("passe", pas);
        attrs.put("defesa", def);
        attrs.put("fisico", fis);
        attrs.put("drible", dri);

        return new Player(name, nationality, primaryPos, secondaryPos, age, new TechnicalAttributes(attrs), pot, salary);
    }
}
