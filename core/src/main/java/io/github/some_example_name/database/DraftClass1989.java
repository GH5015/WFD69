package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1989 (sem repetir Thomas Helmer, já usado em 1986). */
public final class DraftClass1989 {
    private DraftClass1989() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Roy Keane", "Irlanda", "CM", "CDM", 58, 71, 73, 92, 67, 90);
        add(players, "Pep Guardiola", "Espanha", "CDM", "CM", 48, 78, 68, 73, 68, 87);
        add(players, "Jari Litmanen", "Finlândia", "CAM", "CF", 71, 80, 40, 78, 85, 88);
        add(players, "Henrik Larsson", "Suécia", "ST", "CF", 75, 63, 29, 85, 78, 88);
        add(players, "Demetrio Albertini", "Itália", "CM", "CDM", 54, 77, 64, 78, 69, 86);
        add(players, "Carlos Gamarra", "Paraguai", "CB", null, 36, 63, 78, 87, 55, 87);
        add(players, "Fabien Barthez", "França", "GK", null, 12, 44, 79, 88, 20, 88);
        add(players, "Francesco Toldo", "Itália", "GK", null, 11, 40, 78, 90, 17, 88);
        add(players, "Edmundo", "Brasil", "CF", "ST", 75, 68, 28, 83, 85, 87);
        add(players, "Zlatko Zahovič", "Iugoslávia", "CAM", "CF", 65, 75, 34, 74, 79, 83);
        add(players, "Paolo Montero", "Uruguai", "CB", "LB", 41, 62, 77, 91, 56, 85);
        add(players, "Patrik Andersson", "Suécia", "CB", "SW", 39, 65, 76, 86, 57, 84);
        add(players, "Andy Cole", "Inglaterra", "ST", null, 75, 55, 27, 86, 72, 86);
        add(players, "Dwight Yorke", "Trinidad e Tobago", "ST", "CF", 72, 65, 29, 84, 78, 85);
        add(players, "Marcelinho Carioca", "Brasil", "CAM", "RM", 65, 77, 38, 73, 82, 84);
        add(players, "Finidi George", "Nigéria", "RW", "RM", 67, 67, 37, 86, 79, 83);
        add(players, "Luigi Di Biagio", "Itália", "CM", "CDM", 52, 68, 65, 81, 62, 83);
        add(players, "Thomas Helveg", "Dinamarca", "RB", "RM", 48, 64, 68, 83, 63, 81);
        add(players, "Hakan Şükür", "Turquia", "ST", null, 72, 54, 29, 87, 66, 84);
        add(players, "Johan Mjällby", "Suécia", "CB", "CDM", 37, 58, 69, 84, 51, 79);
        add(players, "Niko Kovač", "Iugoslávia", "CM", "CDM", 53, 67, 64, 81, 63, 82);
        add(players, "Mustapha Hadji", "Marrocos", "CAM", "RW", 61, 68, 35, 75, 77, 81);
        add(players, "Yoo Sang-chul", "Coreia do Sul", "CM", "CB", 56, 63, 63, 83, 62, 80);
        add(players, "Francisco Arce", "Paraguai", "RB", "RWB", 50, 70, 69, 81, 67, 83);
        add(players, "Antonis Nikopolidis", "Grécia", "GK", null, 11, 37, 73, 82, 17, 82);
        add(players, "Ulrich van Gobbel", "Holanda", "RB", "CB", 39, 53, 63, 82, 56, 76);
        add(players, "Giuseppe Pancaro", "Itália", "LB", "RB", 45, 61, 67, 80, 61, 81);
        add(players, "Jörg Albertz", "Alemanha", "CM", "LM", 58, 70, 56, 82, 68, 81);
        add(players, "Allan Nielsen", "Dinamarca", "CM", "RM", 52, 64, 54, 78, 62, 78);
        add(players, "Joachim Björklund", "Suécia", "CB", null, 33, 55, 68, 80, 47, 78);
        add(players, "Gilles De Bilde", "Bélgica", "ST", "CF", 67, 57, 26, 76, 68, 78);
        add(players, "Håkan Mild", "Suécia", "CM", "CDM", 47, 60, 58, 77, 56, 76);
        add(players, "Neil Lennon", "Irlanda do Norte", "CDM", "CM", 43, 62, 64, 78, 55, 79);
        add(players, "Sergi Barjuán", "Espanha", "LB", "LWB", 51, 68, 71, 86, 70, 84);
        add(players, "Niclas Alexandersson", "Suécia", "RM", "RB", 56, 63, 49, 80, 68, 78);
        add(players, "Jorge Costa", "Portugal", "CB", null, 34, 57, 73, 89, 48, 84);
        add(players, "Theodoros Zagorakis", "Grécia", "CM", "CDM", 51, 66, 62, 82, 62, 82);
        add(players, "José Francisco Cevallos", "Equador", "GK", null, 10, 34, 67, 77, 15, 75);
        add(players, "Miguel Calero", "Colômbia", "GK", null, 12, 38, 72, 84, 18, 80);
        add(players, "Mikel Lasa", "Espanha", "LB", "RB", 42, 57, 63, 75, 57, 76);
        add(players, "Martin Reim", "Estônia", "CM", "RM", 48, 58, 45, 68, 58, 71);
        add(players, "Jerzy Brzęczek", "Polônia", "CM", "RM", 48, 59, 47, 71, 59, 72);
        add(players, "Liviu Ciobotariu", "Romênia", "CB", null, 32, 53, 64, 77, 47, 74);
        add(players, "Francisco Gabriel de Anda", "México", "CB", "CDM", 35, 54, 61, 75, 48, 72);
        add(players, "Enrique Romero", "Espanha", "LB", null, 43, 58, 63, 79, 58, 76);
        add(players, "Edílson", "Brasil", "ST", "RW", 70, 60, 27, 81, 77, 83);
        add(players, "Jovan Stanković", "Iugoslávia", "LM", "LW", 56, 61, 34, 72, 67, 73);
        add(players, "Bert Konterman", "Holanda", "CB", "CDM", 36, 59, 65, 78, 53, 76);
        add(players, "Jesper Jansson", "Suécia", "CB", "CDM", 34, 56, 60, 72, 51, 71);
        add(players, "Juan Carlos Plata", "Guatemala", "ST", null, 60, 46, 23, 69, 57, 71);
        add(players, "Slobodan Komljenović", "Iugoslávia", "CB", "RB", 34, 53, 62, 76, 50, 73);
        add(players, "Elivélton", "Brasil", "LW", "LM", 61, 63, 32, 75, 74, 77);
        add(players, "João Vieira Pinto", "Portugal", "CF", "CAM", 76, 76, 30, 76, 90, 84);
        add(players, "Dino Baggio", "Itália", "CM", "CDM", 59, 71, 62, 92, 75, 83);
        add(players, "Brad Friedel", "EUA", "GK", null, 12, 36, 71, 82, 17, 84);
        add(players, "Lee Sharpe", "Inglaterra", "LW", "LB", 64, 63, 35, 90, 75, 79);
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

