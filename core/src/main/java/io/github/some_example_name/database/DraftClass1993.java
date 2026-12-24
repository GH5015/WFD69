package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1993, sem nomes usados em anos anteriores. */
public final class DraftClass1993 {
    private DraftClass1993() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "David Beckham", "Inglaterra", "RM", "CM", 18, 69, 85, 48, 81, 81, 90);
        add(players, "Juan Sebastián Verón", "Argentina", "CM", "CAM", 18, 66, 84, 59, 83, 80, 88);
        add(players, "Hernán Crespo", "Argentina", "ST", "CF", 18, 79, 61, 28, 86, 76, 89);
        add(players, "Juninho Pernambucano", "Brasil", "CAM", "CM", 18, 67, 82, 46, 76, 84, 87);
        add(players, "Edgar Davids", "Holanda", "CDM", "CM", 20, 61, 77, 76, 90, 79, 89);
        add(players, "Robbie Fowler", "Inglaterra", "ST", "CF", 18, 78, 59, 28, 83, 75, 86);
        add(players, "Roy Makaay", "Holanda", "ST", null, 18, 74, 58, 28, 84, 72, 87);
        add(players, "Giovanni van Bronckhorst", "Holanda", "LB", "LM", 18, 57, 72, 67, 83, 75, 85);
        add(players, "Gary Neville", "Inglaterra", "RB", "CB", 18, 44, 64, 73, 86, 61, 86);
        add(players, "Míchel Salgado", "Espanha", "RB", "RWB", 18, 47, 63, 72, 88, 65, 85);
        add(players, "Christian Wörns", "Alemanha", "CB", null, 21, 38, 63, 79, 90, 55, 84);
        add(players, "Marc-Vivien Foé", "Camarões", "CM", "CDM", 18, 54, 66, 64, 86, 62, 81);
        add(players, "Mark Viduka", "Austrália", "ST", "CF", 18, 72, 58, 30, 87, 68, 83);
        add(players, "Stefano Fiore", "Itália", "CM", "CAM", 18, 59, 73, 47, 73, 74, 82);
        add(players, "Nicky Butt", "Inglaterra", "CDM", "CM", 18, 48, 65, 69, 83, 61, 82);
        add(players, "Dario Šimić", "Croácia", "RB", "CB", 18, 40, 59, 71, 83, 56, 81);
        add(players, "Kevin Phillips", "Inglaterra", "ST", "CF", 20, 65, 48, 24, 73, 61, 82);
        add(players, "Laurent Robert", "França", "LW", "LM", 18, 66, 69, 33, 82, 79, 81);
        add(players, "Jussi Jääskeläinen", "Finlândia", "GK", null, 18, 11, 38, 74, 86, 17, 82);
        add(players, "John Hartson", "País de Gales", "ST", null, 18, 69, 52, 29, 87, 61, 80);
        add(players, "Craig Moore", "Austrália", "CB", null, 18, 35, 56, 68, 82, 49, 78);
        add(players, "George Boateng", "Holanda", "CDM", "CM", 18, 47, 64, 66, 84, 61, 80);
        add(players, "Andrés Palop", "Espanha", "GK", null, 20, 11, 40, 76, 87, 17, 82);
        add(players, "Paul Okon", "Austrália", "CDM", "CB", 21, 48, 68, 68, 81, 63, 76);
        add(players, "Keith Gillespie", "Irlanda do Norte", "RW", "RM", 18, 62, 62, 34, 82, 75, 77);
        add(players, "Valérien Ismaël", "França", "CB", null, 18, 35, 58, 69, 85, 50, 80);
        add(players, "Fábio Luciano", "Brasil", "CB", null, 18, 36, 57, 68, 81, 51, 80);
        add(players, "Oktay Derelioğlu", "Turquia", "ST", "CF", 18, 65, 51, 24, 76, 65, 77);
        add(players, "İlhan Mansız", "Turquia", "ST", null, 18, 66, 51, 26, 79, 65, 78);
        add(players, "Quim", "Portugal", "GK", null, 18, 10, 36, 71, 81, 16, 79);
        add(players, "Dimitar Ivankov", "Bulgária", "GK", null, 18, 10, 35, 67, 78, 16, 76);
        add(players, "Aleksandrs Koļinko", "Letônia", "GK", null, 18, 10, 34, 65, 77, 16, 74);
        add(players, "Bartosz Bosacki", "Polônia", "CB", null, 18, 32, 53, 64, 77, 47, 75);
        add(players, "Ivaylo Petkov", "Bulgária", "LB", "CB", 18, 39, 54, 60, 74, 54, 74);
        add(players, "Marek Špilár", "Eslováquia", "CB", null, 18, 30, 51, 61, 73, 44, 73);
        add(players, "Ieroklis Stoltidis", "Grécia", "CDM", "CM", 18, 44, 59, 61, 77, 55, 74);
        add(players, "Josip Skoko", "Austrália", "CM", "CAM", 18, 52, 65, 52, 75, 65, 76);
        add(players, "Jonatan Johansson", "Finlândia", "ST", "RW", 18, 62, 54, 25, 77, 66, 76);
        add(players, "Kaba Diawara", "Guiné", "ST", null, 18, 64, 52, 25, 79, 64, 76);
        add(players, "Christopher Wreh", "Libéria", "ST", "CF", 18, 60, 47, 24, 75, 59, 73);
        add(players, "Bruno Ribeiro", "Portugal", "LB", "LM", 18, 43, 57, 58, 71, 59, 72);
        add(players, "Alessandro Pistone", "Itália", "LB", "CB", 18, 43, 58, 64, 79, 59, 77);
        add(players, "Ivan Jurić", "Croácia", "CM", "CDM", 18, 49, 62, 56, 76, 60, 75);
        add(players, "Darren Eadie", "Inglaterra", "LW", "LM", 18, 61, 62, 33, 80, 74, 77);
        add(players, "Paul Agostino", "Austrália", "ST", null, 18, 63, 49, 26, 78, 60, 75);
        add(players, "Bruce Dyer", "Inglaterra", "ST", null, 18, 60, 46, 24, 77, 57, 72);
        add(players, "Rick Hoogendorp", "Holanda", "ST", "CF", 18, 60, 46, 23, 69, 58, 71);
        add(players, "Joakim Persson", "Suécia", "CDM", "CM", 18, 44, 55, 55, 71, 54, 70);
        add(players, "Dennis Gentenaar", "Holanda", "GK", null, 18, 10, 32, 63, 73, 15, 73);
        add(players, "Erol Bulut", "Turquia", "LB", "LM", 18, 42, 56, 58, 74, 57, 73);
        add(players, "Walid Regragui", "Marrocos", "RB", null, 18, 38, 53, 59, 73, 52, 73);
        add(players, "Washington", "Brasil", "ST", null, 18, 61, 46, 23, 73, 56, 82);
        add(players, "Yusuf Şimşek", "Turquia", "CAM", "CM", 18, 57, 65, 39, 70, 69, 76);
        add(players, "Dele Adebola", "Nigéria", "ST", null, 18, 59, 45, 25, 77, 55, 71);
        add(players, "Corrado Grabbi", "Itália", "ST", "CF", 18, 59, 47, 23, 70, 58, 73);
        add(players, "Bengt Sæternes", "Noruega", "ST", null, 18, 60, 45, 25, 75, 55, 71);
        add(players, "Fabio Celestini", "Suíça", "CM", "CDM", 18, 47, 62, 56, 72, 59, 75);
        add(players, "José Manuel Pinto", "Espanha", "GK", null, 18, 10, 36, 68, 77, 16, 77);
        add(players, "Henrique Hilário", "Portugal", "GK", null, 18, 10, 33, 63, 75, 15, 74);
        add(players, "Marc Overmars", "Holanda", "LW", "RW", 20, 71, 69, 38, 90, 85, 87);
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
