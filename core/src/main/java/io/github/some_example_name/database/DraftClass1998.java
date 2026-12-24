package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1998. */
public final class DraftClass1998 {
    private DraftClass1998() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Ronaldinho", "Brasil", "CAM", "LW", 79, 83, 29, 82, 95, 95);
        add(players, "Xavi", "Espanha", "CM", "CAM", 62, 85, 55, 74, 84, 93);
        add(players, "Steven Gerrard", "Inglaterra", "CM", "CAM", 67, 80, 64, 89, 78, 91);
        add(players, "John Terry", "Inglaterra", "CB", null, 40, 64, 81, 92, 55, 90);
        add(players, "Ashley Cole", "Inglaterra", "LB", "LWB", 56, 71, 77, 92, 80, 89);
        add(players, "Esteban Cambiasso", "Argentina", "CDM", "CM", 53, 75, 75, 87, 69, 87);
        add(players, "Robbie Keane", "Irlanda", "ST", "CF", 75, 62, 28, 84, 79, 85);
        add(players, "Tomáš Rosický", "Tchéquia", "CAM", "CM", 64, 77, 41, 76, 82, 86);
        add(players, "Cristian Chivu", "Romênia", "CB", "LB", 47, 68, 76, 86, 63, 85);
        add(players, "Dirk Kuyt", "Holanda", "ST", "RW", 72, 60, 37, 90, 70, 85);
        add(players, "Seydou Keita", "Mali", "CM", "CDM", 58, 71, 67, 85, 68, 84);
        add(players, "Florent Malouda", "França", "LW", "LM", 68, 70, 38, 88, 81, 85);
        add(players, "Emre Belözoğlu", "Turquia", "CM", "CAM", 58, 74, 52, 77, 77, 83);
        add(players, "Luís Fabiano", "Brasil", "ST", "CF", 75, 56, 28, 87, 73, 86);
        add(players, "Ledley King", "Inglaterra", "CB", "CDM", 39, 63, 75, 89, 57, 84);
        add(players, "Sébastien Frey", "França", "GK", null, 11, 40, 79, 88, 18, 86);
        add(players, "Roman Weidenfeller", "Alemanha", "GK", null, 11, 39, 75, 88, 17, 85);
        add(players, "Diego Lugano", "Uruguai", "CB", null, 39, 59, 75, 90, 52, 84);
        add(players, "Christoph Metzelder", "Alemanha", "CB", null, 34, 59, 73, 87, 50, 83);
        add(players, "Christian Poulsen", "Dinamarca", "CDM", "CM", 46, 62, 67, 84, 58, 81);
        add(players, "John Arne Riise", "Noruega", "LB", "LM", 58, 66, 67, 87, 69, 83);
        add(players, "Sebastian Kehl", "Alemanha", "CDM", "CB", 46, 64, 68, 83, 60, 82);
        add(players, "Yossi Benayoun", "Israel", "CAM", "RM", 60, 72, 38, 72, 77, 82);
        add(players, "Scott Parker", "Inglaterra", "CM", "CDM", 51, 65, 65, 84, 62, 83);
        add(players, "Nikola Žigić", "Iugoslávia", "ST", null, 67, 50, 28, 87, 59, 80);
        add(players, "Alan Smith", "Inglaterra", "ST", "CM", 66, 55, 45, 83, 64, 81);
        add(players, "Enzo Maresca", "Itália", "CM", "CAM", 53, 68, 52, 75, 66, 81);
        add(players, "Zdeněk Grygera", "Tchéquia", "RB", "CB", 43, 58, 68, 82, 57, 81);
        add(players, "Jonathan Woodgate", "Inglaterra", "CB", null, 34, 59, 72, 83, 50, 81);
        add(players, "Wayne Bridge", "Inglaterra", "LB", "LM", 47, 62, 67, 82, 64, 81);
        add(players, "Artur Boruc", "Polônia", "GK", null, 11, 37, 73, 85, 16, 83);
        add(players, "Geovanni", "Brasil", "CAM", "RM", 60, 68, 35, 72, 74, 79);
        add(players, "Mancini", "Brasil", "RM", "RB", 63, 67, 52, 85, 78, 83);
        add(players, "Clemens Fritz", "Alemanha", "RB", "RM", 47, 60, 65, 82, 62, 81);
        add(players, "Sébastien Squillaci", "França", "CB", null, 33, 57, 70, 83, 48, 81);
        add(players, "Jan Kromkamp", "Holanda", "RB", "RM", 44, 58, 63, 78, 58, 78);
        add(players, "Paul Scharner", "Áustria", "CB", "CDM", 43, 60, 65, 86, 56, 79);
        add(players, "Jason Čulina", "Austrália", "CM", "RM", 52, 64, 50, 74, 64, 77);
        add(players, "Ricardo Osorio", "México", "RB", "CB", 40, 56, 63, 79, 56, 79);
        add(players, "Paulo Assunção", "Brasil", "CDM", "CM", 44, 62, 66, 82, 58, 82);
        add(players, "Federico Insúa", "Argentina", "CAM", "CM", 59, 69, 36, 69, 73, 79);
        add(players, "Steed Malbranque", "França", "CAM", "RM", 58, 68, 42, 73, 73, 81);
        add(players, "Cha Du-ri", "Coreia do Sul", "RB", "RM", 51, 57, 58, 83, 62, 76);
        add(players, "César Peixoto", "Portugal", "LB", "LM", 49, 61, 61, 76, 63, 77);
        add(players, "Ernesto Farías", "Argentina", "ST", null, 67, 50, 25, 76, 62, 79);
        add(players, "Luciano Galletti", "Argentina", "RW", "RM", 63, 63, 33, 82, 73, 79);
        add(players, "Javier Chevantón", "Uruguai", "ST", "CF", 68, 54, 26, 81, 67, 80);
        add(players, "Rade Prica", "Suécia", "ST", null, 63, 49, 26, 79, 59, 76);
        add(players, "Moisés Muñoz", "México", "GK", null, 10, 35, 67, 78, 15, 77);
        add(players, "Ceará", "Brasil", "RB", "RWB", 44, 58, 62, 78, 59, 78);
        add(players, "Ibrahim Yattara", "Guiné", "RW", "CAM", 61, 61, 31, 79, 71, 76);
        add(players, "Darius Vassell", "Inglaterra", "ST", "RW", 64, 51, 26, 85, 67, 79);
        add(players, "Marcin Wasilewski", "Polônia", "RB", "CB", 40, 54, 62, 82, 52, 77);
        add(players, "Keith Andrews", "Irlanda", "CM", "CDM", 47, 59, 53, 73, 57, 75);
        add(players, "Robbie Neilson", "Escócia", "RB", "CB", 37, 50, 57, 73, 49, 72);
        add(players, "Abdoulaye Méïté", "Costa do Marfim", "CB", null, 32, 52, 64, 83, 45, 76);
        add(players, "Zat Knight", "Inglaterra", "CB", null, 31, 51, 62, 85, 44, 76);
        add(players, "Amauri", "Brasil", "ST", null, 58, 45, 24, 74, 56, 81);
        add(players, "Robert Green", "Inglaterra", "GK", null, 10, 36, 69, 81, 16, 80);
        add(players, "Peer Kluge", "Alemanha", "CM", "CDM", 47, 60, 54, 73, 58, 76);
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
