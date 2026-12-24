package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1995. */
public final class DraftClass1995 {
    private DraftClass1995() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Thierry Henry", "França", "ST", "LW", 79, 69, 30, 89, 87, 94);
        add(players, "Raúl", "Espanha", "CF", "ST", 80, 71, 31, 83, 84, 91);
        add(players, "David Trezeguet", "França", "ST", null, 78, 56, 28, 87, 70, 88);
        add(players, "Gianluca Zambrotta", "Itália", "RB", "LM", 59, 69, 73, 90, 76, 88);
        add(players, "Deco", "Portugal", "CAM", "CM", 68, 82, 49, 79, 85, 89);
        add(players, "Alex de Souza", "Brasil", "CAM", "CF", 71, 82, 37, 76, 86, 87);
        add(players, "Mark van Bommel", "Holanda", "CDM", "CM", 59, 75, 71, 88, 69, 86);
        add(players, "Hidetoshi Nakata", "Japão", "CAM", "CM", 63, 77, 44, 80, 80, 85);
        add(players, "Fredrik Ljungberg", "Suécia", "RM", "CAM", 66, 70, 43, 88, 80, 86);
        add(players, "Antonio Di Natale", "Itália", "ST", "LW", 64, 57, 24, 72, 69, 86);
        add(players, "Luca Toni", "Itália", "ST", null, 65, 47, 26, 79, 56, 86);
        add(players, "William Gallas", "França", "CB", "LB", 38, 61, 77, 91, 55, 87);
        add(players, "Hasan Salihamidžić", "Bósnia", "RM", "RB", 61, 66, 61, 89, 75, 84);
        add(players, "Massimo Ambrosini", "Itália", "CDM", "CM", 50, 67, 69, 87, 61, 84);
        add(players, "David Albelda", "Espanha", "CDM", "CM", 47, 66, 72, 85, 59, 85);
        add(players, "Willy Sagnol", "França", "RB", "RWB", 50, 68, 71, 85, 65, 85);
        add(players, "Maniche", "Portugal", "CM", "CAM", 59, 72, 58, 83, 69, 84);
        add(players, "Benni McCarthy", "África do Sul", "ST", "CF", 72, 59, 28, 82, 71, 83);
        add(players, "Olof Mellberg", "Suécia", "CB", "RB", 35, 58, 74, 89, 51, 83);
        add(players, "Frédéric Kanouté", "Mali", "ST", "CF", 72, 62, 30, 90, 72, 85);
        add(players, "Denílson de Oliveira", "Brasil", "LW", "LM", 63, 66, 29, 83, 84, 81);
        add(players, "Fabio Grosso", "Itália", "LB", "LM", 44, 56, 59, 70, 57, 82);
        add(players, "Simone Perrotta", "Itália", "CM", "CAM", 57, 69, 61, 84, 67, 83);
        add(players, "Mehdi Mahdavikia", "Irã", "RM", "RB", 60, 64, 50, 85, 73, 80);
        add(players, "Marek Jankulovski", "Tchéquia", "LB", "LM", 56, 68, 65, 83, 71, 82);
        add(players, "Mikaël Silvestre", "França", "LB", "CB", 41, 58, 69, 85, 58, 83);
        add(players, "Lauren", "Camarões", "RB", "RM", 53, 64, 68, 85, 67, 83);
        add(players, "Levan Kobiashvili", "Geórgia", "LB", "LM", 51, 65, 63, 80, 67, 80);
        add(players, "Lee Young-pyo", "Coreia do Sul", "LB", "RB", 48, 62, 65, 81, 66, 79);
        add(players, "Kim Nam-il", "Coreia do Sul", "CDM", "CM", 42, 60, 63, 78, 55, 77);
        add(players, "Ian Harte", "Irlanda", "LB", "LM", 50, 65, 63, 77, 60, 79);
        add(players, "Phil Neville", "Inglaterra", "RB", "CDM", 42, 59, 66, 82, 58, 80);
        add(players, "Jesper Grønkjær", "Dinamarca", "LW", "RW", 62, 62, 33, 85, 76, 79);
        add(players, "Danny Murphy", "Inglaterra", "CM", "CAM", 57, 69, 50, 75, 67, 81);
        add(players, "Lee Bowyer", "Inglaterra", "CM", "RM", 55, 64, 57, 83, 64, 81);
        add(players, "Pablo García", "Uruguai", "CDM", "CM", 46, 61, 63, 80, 56, 77);
        add(players, "Hakan Yakin", "Suíça", "CAM", "CF", 60, 69, 35, 69, 72, 79);
        add(players, "Marek Mintál", "Eslováquia", "CAM", "ST", 63, 68, 36, 74, 71, 80);
        add(players, "Morgan De Sanctis", "Itália", "GK", null, 11, 38, 73, 83, 16, 82);
        add(players, "Christian Abbiati", "Itália", "GK", null, 11, 38, 75, 88, 17, 84);
        add(players, "Robert Enke", "Alemanha", "GK", null, 11, 39, 74, 85, 17, 83);
        add(players, "Luís Boa Morte", "Portugal", "LW", "ST", 63, 60, 34, 85, 73, 80);
        add(players, "Quinton Fortune", "África do Sul", "LM", "LB", 52, 61, 55, 80, 65, 77);
        add(players, "Sun Jihai", "China", "RB", "CB", 41, 55, 62, 77, 55, 76);
        add(players, "Raphaël Wicky", "Suíça", "CDM", "LB", 43, 58, 62, 77, 56, 77);
        add(players, "Iván Kaviedes", "Equador", "ST", "CF", 64, 51, 24, 74, 64, 76);
        add(players, "Fatih Tekke", "Turquia", "ST", null, 66, 51, 27, 78, 63, 79);
        add(players, "Francesco Coco", "Itália", "LB", "LWB", 46, 60, 64, 81, 63, 80);
        add(players, "Sylvain Distin", "França", "CB", "LB", 34, 57, 69, 88, 49, 82);
        add(players, "Manuel Almunia", "Espanha", "GK", null, 10, 35, 69, 81, 16, 80);
        add(players, "Noel Valladares", "Honduras", "GK", null, 10, 33, 65, 75, 15, 73);
        add(players, "Artur Wichniarek", "Polônia", "ST", null, 63, 48, 25, 76, 58, 75);
        add(players, "Fatih Akyel", "Turquia", "RB", "CB", 39, 54, 61, 77, 52, 76);
        add(players, "Marco Storari", "Itália", "GK", null, 10, 34, 67, 79, 16, 78);
        add(players, "Richard Wright", "Inglaterra", "GK", null, 10, 34, 65, 76, 15, 76);
        add(players, "Arnold Bruggink", "Holanda", "CAM", "CF", 55, 63, 35, 70, 65, 77);
        add(players, "Tarik Sektioui", "Marrocos", "RW", "CAM", 60, 63, 33, 76, 72, 77);
        add(players, "Kiki Musampa", "Holanda", "LM", "CAM", 56, 62, 39, 74, 68, 77);
        add(players, "Adriano Gabiru", "Brasil", "CAM", "RM", 55, 62, 35, 69, 67, 74);
        add(players, "Roy Carroll", "Irlanda do Norte", "GK", null, 10, 34, 66, 80, 16, 77);
        return players;
    }

    private static void add(List<Player> players, String name, String nationality, String primary,
                            String secondary, int attack, int passing, int defense, int physical,
                            int dribbling, int potential) {
        Map<String, Integer> attributes = new HashMap<>();
        attributes.put("ataque", attack); attributes.put("passe", passing);
        attributes.put("defesa", defense); attributes.put("fisico", physical);
        attributes.put("drible", dribbling);
        double salary = 8_000d + Math.max(0, potential - 78) * 800d;
        players.add(new Player(name, nationality, Position.valueOf(primary),
            secondary == null ? null : Position.valueOf(secondary), 18,
            new TechnicalAttributes(attributes), potential, salary));
    }
}
