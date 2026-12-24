package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1994. */
public final class DraftClass1994 {
    private DraftClass1994() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Ronaldo", "Brasil", "ST", "CF", 18, 84, 66, 28, 91, 93, 97);
        add(players, "Francesco Totti", "Itália", "CF", "CAM", 18, 75, 83, 35, 79, 87, 92);
        add(players, "Andriy Shevchenko", "Ucrânia", "ST", "LW", 18, 79, 63, 29, 89, 79, 91);
        add(players, "Clarence Seedorf", "Holanda", "CM", "CAM", 18, 66, 81, 66, 88, 83, 89);
        add(players, "Alessandro Nesta", "Itália", "CB", "SW", 18, 38, 63, 82, 89, 59, 92);
        add(players, "Patrick Vieira", "França", "CM", "CDM", 18, 53, 72, 76, 92, 68, 90);
        add(players, "Michael Ballack", "Alemanha", "CM", "CAM", 18, 64, 75, 68, 88, 72, 90);
        add(players, "Patrick Kluivert", "Holanda", "ST", "CF", 18, 79, 64, 30, 86, 78, 88);
        add(players, "Javier Zanetti", "Argentina", "RB", "RM", 21, 63, 75, 78, 92, 77, 90);
        add(players, "Ruud van Nistelrooy", "Holanda", "ST", null, 18, 78, 59, 28, 85, 73, 90);
        add(players, "Álvaro Recoba", "Uruguai", "CF", "CAM", 18, 71, 74, 29, 75, 84, 84);
        add(players, "Nwankwo Kanu", "Nigéria", "CF", "CAM", 18, 69, 67, 28, 82, 80, 85);
        add(players, "Guti", "Espanha", "CAM", "CM", 18, 62, 76, 42, 71, 78, 84);
        add(players, "Gilberto Silva", "Brasil", "CDM", "CM", 18, 53, 68, 72, 85, 64, 85);
        add(players, "Emerson", "Brasil", "CDM", "CM", 18, 58, 72, 73, 89, 70, 87);
        add(players, "Marcos Senna", "Brasil", "CDM", "CM", 18, 49, 63, 61, 73, 59, 85);
        add(players, "Juan Pablo Sorín", "Argentina", "LB", "LM", 18, 56, 70, 73, 87, 71, 85);
        add(players, "Iván Córdoba", "Colômbia", "CB", "RB", 18, 37, 59, 76, 89, 56, 85);
        add(players, "Samuel Kuffour", "Gana", "CB", null, 18, 39, 58, 76, 90, 55, 84);
        add(players, "Marcelo Gallardo", "Argentina", "CAM", "CM", 18, 61, 75, 40, 71, 79, 83);
        add(players, "Mauro Camoranesi", "Argentina", "RM", "RW", 18, 65, 70, 44, 82, 79, 85);
        add(players, "Boudewijn Zenden", "Holanda", "LM", "LB", 18, 63, 68, 47, 83, 76, 82);
        add(players, "Torsten Frings", "Alemanha", "CM", "CDM", 18, 57, 68, 64, 87, 66, 85);
        add(players, "Edmílson", "Brasil", "CB", "CDM", 18, 45, 65, 74, 86, 61, 84);
        add(players, "Roque Júnior", "Brasil", "CB", null, 18, 36, 57, 72, 85, 51, 81);
        add(players, "Fernando Morientes", "Espanha", "ST", null, 18, 73, 55, 30, 85, 66, 86);
        add(players, "Nuno Gomes", "Portugal", "ST", "CF", 18, 71, 58, 27, 80, 71, 84);
        add(players, "Jon Dahl Tomasson", "Dinamarca", "ST", "CF", 18, 68, 60, 33, 80, 68, 83);
        add(players, "Thomas Gravesen", "Dinamarca", "CM", "CDM", 18, 52, 64, 63, 85, 61, 82);
        add(players, "Shay Given", "Irlanda", "GK", null, 18, 11, 38, 77, 87, 17, 85);
        add(players, "Thomas Sørensen", "Dinamarca", "GK", null, 18, 10, 37, 73, 85, 16, 82);
        add(players, "Rigobert Song", "Camarões", "CB", "RB", 18, 38, 58, 73, 87, 54, 80);
        add(players, "Massimo Oddo", "Itália", "RB", "RWB", 18, 47, 64, 67, 80, 62, 83);
        add(players, "Juliano Belletti", "Brasil", "RB", "RM", 18, 51, 65, 66, 83, 68, 82);
        add(players, "Steve Finnan", "Irlanda", "RB", "RM", 18, 44, 62, 68, 82, 61, 83);
        add(players, "Paulo Wanchope", "Costa Rica", "ST", "CF", 18, 67, 52, 27, 83, 67, 79);
        add(players, "Sebastián Abreu", "Uruguai", "ST", null, 18, 66, 51, 26, 81, 60, 80);
        add(players, "Simone Inzaghi", "Itália", "ST", "CF", 18, 67, 50, 25, 75, 62, 81);
        add(players, "Diego Tristán", "Espanha", "ST", "CF", 18, 69, 57, 27, 80, 70, 84);
        add(players, "Iván de la Peña", "Espanha", "CM", "CAM", 18, 55, 75, 37, 67, 79, 82);
        add(players, "Anders Svensson", "Suécia", "CM", "CAM", 18, 56, 69, 50, 74, 68, 80);
        add(players, "Jacek Krzynówek", "Polônia", "LM", "LW", 18, 60, 65, 47, 82, 72, 80);
        add(players, "Denny Landzaat", "Holanda", "CM", "CDM", 18, 49, 66, 58, 74, 63, 79);
        add(players, "Lars Ricken", "Alemanha", "CAM", "CF", 18, 64, 69, 40, 80, 74, 80);
        add(players, "Santiago Solari", "Argentina", "LM", "CAM", 18, 61, 69, 48, 80, 75, 83);
        add(players, "Amado Guevara", "Honduras", "CAM", "CM", 18, 57, 67, 40, 70, 71, 77);
        add(players, "Francisco Rufete", "Espanha", "RW", "RM", 18, 61, 63, 34, 79, 73, 80);
        add(players, "Timmy Simons", "Bélgica", "CDM", "CB", 18, 45, 62, 67, 84, 58, 81);
        add(players, "Stephen Carr", "Irlanda", "RB", "RWB", 18, 45, 59, 68, 84, 60, 81);
        add(players, "Steffen Iversen", "Noruega", "ST", null, 18, 64, 50, 27, 80, 59, 78);
        add(players, "Stern John", "Trinidad e Tobago", "ST", null, 18, 62, 49, 25, 76, 59, 76);
        add(players, "Aliou Cissé", "Senegal", "CDM", "CB", 18, 41, 59, 62, 79, 54, 77);
        add(players, "Hasan Şaş", "Turquia", "LW", "RM", 18, 62, 62, 36, 81, 74, 80);
        add(players, "Pál Dárdai", "Hungria", "CM", "CDM", 18, 47, 62, 56, 75, 59, 78);
        add(players, "Krisztián Lisztes", "Hungria", "CAM", "CM", 18, 54, 66, 43, 69, 69, 76);
        add(players, "Ümit Özat", "Turquia", "RB", "LB", 18, 44, 59, 64, 79, 59, 78);
        add(players, "John Aloisi", "Austrália", "ST", null, 18, 64, 50, 27, 80, 60, 78);
        add(players, "Marcelo Bordon", "Brasil", "CB", null, 18, 39, 58, 70, 88, 52, 83);
        add(players, "Duilio Davino", "México", "CB", null, 18, 35, 54, 64, 80, 48, 78);
        add(players, "Seigo Narazaki", "Japão", "GK", null, 18, 10, 34, 67, 78, 15, 77);
        return players;
    }

    private static void add(List<Player> players, String name, String nationality, String primary,
                            String secondary, int age, int attack, int passing, int defense,
                            int physical, int dribbling, int potential) {
        Map<String, Integer> attributes = new HashMap<>();
        attributes.put("ataque", attack); attributes.put("passe", passing);
        attributes.put("defesa", defense); attributes.put("fisico", physical);
        attributes.put("drible", dribbling);
        double salary = 8_000d + Math.max(0, potential - 78) * 800d;
        players.add(new Player(name, nationality, Position.valueOf(primary),
            secondary == null ? null : Position.valueOf(secondary), age,
            new TechnicalAttributes(attributes), potential, salary));
    }
}
