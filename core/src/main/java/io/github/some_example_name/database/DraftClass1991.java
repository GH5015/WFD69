package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1991. */
public final class DraftClass1991 {
    private DraftClass1991() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Ryan Giggs", "País de Gales", "LW", "LM", 71, 76, 38, 87, 89, 90);
        add(players, "Roberto Carlos", "Brasil", "LB", "LWB", 61, 71, 74, 92, 80, 91);
        add(players, "Fabio Cannavaro", "Itália", "CB", null, 35, 60, 80, 89, 53, 92);
        add(players, "Claude Makélélé", "França", "CDM", "CM", 48, 70, 75, 87, 66, 89);
        add(players, "Jay-Jay Okocha", "Nigéria", "CAM", "RW", 67, 75, 32, 77, 89, 87);
        add(players, "Filippo Inzaghi", "Itália", "ST", null, 77, 53, 25, 80, 68, 87);
        add(players, "Robert Pirès", "França", "LW", "CAM", 68, 75, 39, 82, 84, 88);
        add(players, "Christian Vieri", "Itália", "ST", null, 77, 56, 29, 91, 68, 89);
        add(players, "Ole Gunnar Solskjær", "Noruega", "ST", "CF", 73, 59, 28, 80, 71, 85);
        add(players, "Sami Hyypiä", "Finlândia", "CB", null, 35, 63, 78, 89, 52, 87);
        add(players, "Roberto Ayala", "Argentina", "CB", null, 36, 62, 78, 88, 53, 88);
        add(players, "Jan Koller", "Tchecoslováquia", "ST", null, 62, 46, 25, 80, 53, 84);
        add(players, "Dida", "Brasil", "GK", null, 11, 42, 79, 88, 18, 88);
        add(players, "Juninho Paulista", "Brasil", "CAM", "CM", 65, 76, 36, 71, 83, 85);
        add(players, "Bernd Schneider", "Alemanha", "RM", "CAM", 62, 74, 48, 79, 78, 86);
        add(players, "Shota Arveladze", "URSS", "ST", "CF", 70, 57, 27, 79, 69, 82);
        add(players, "Patrik Berger", "Tchecoslováquia", "LM", "CAM", 64, 72, 42, 82, 78, 84);
        add(players, "Vladimír Šmicer", "Tchecoslováquia", "CAM", "RW", 62, 70, 35, 74, 75, 82);
        add(players, "Johan Micoud", "França", "CAM", "CM", 61, 75, 39, 70, 78, 84);
        add(players, "Cuauhtémoc Blanco", "México", "CF", "CAM", 67, 69, 30, 76, 80, 84);
        add(players, "Marco Materazzi", "Itália", "CB", null, 41, 60, 73, 91, 51, 85);
        add(players, "Mário Jardel", "Brasil", "ST", null, 75, 51, 27, 88, 63, 85);
        add(players, "Tore André Flo", "Noruega", "ST", null, 68, 54, 27, 83, 65, 81);
        add(players, "Victor Ikpeba", "Nigéria", "ST", "LW", 68, 56, 26, 83, 70, 80);
        add(players, "Tijjani Babangida", "Nigéria", "RW", null, 62, 60, 31, 87, 76, 79);
        add(players, "Michael Reiziger", "Holanda", "RB", "CB", 44, 60, 69, 83, 59, 82);
        add(players, "Vincent Candela", "França", "LB", "RB", 51, 66, 70, 84, 67, 84);
        add(players, "Tomáš Galásek", "Tchecoslováquia", "CDM", "CM", 46, 65, 67, 80, 58, 82);
        add(players, "Rogério Ceni", "Brasil", "GK", null, 22, 55, 76, 85, 24, 87);
        add(players, "Essam El-Hadary", "Egito", "GK", null, 12, 38, 74, 86, 18, 82);
        add(players, "Aílton", "Brasil", "ST", null, 70, 53, 26, 83, 67, 81);
        add(players, "Pauleta", "Portugal", "ST", null, 73, 54, 27, 84, 68, 86);
        add(players, "Martín Palermo", "Argentina", "ST", null, 72, 52, 28, 88, 62, 83);
        add(players, "Claudio Reyna", "EUA", "CM", "CAM", 53, 69, 53, 74, 67, 80);
        add(players, "Bart Goor", "Bélgica", "LM", "CM", 58, 66, 49, 79, 68, 80);
        add(players, "Oliver Neuville", "Alemanha", "ST", "CF", 69, 58, 28, 82, 70, 82);
        add(players, "Jared Borgetti", "México", "ST", null, 69, 50, 27, 85, 60, 81);
        add(players, "Jesús Arellano", "México", "RW", "RM", 60, 62, 33, 82, 73, 78);
        add(players, "Oswaldo Sánchez", "México", "GK", null, 10, 36, 71, 81, 16, 80);
        add(players, "Carlos Pavón", "Honduras", "ST", null, 65, 49, 25, 77, 61, 77);
        add(players, "Fabián O'Neill", "Uruguai", "CAM", "CM", 58, 70, 40, 72, 73, 80);
        add(players, "Milan Rapaić", "Iugoslávia", "LW", "CAM", 61, 66, 35, 76, 75, 79);
        add(players, "Demis Nikolaidis", "Grécia", "ST", "CF", 69, 55, 27, 79, 69, 81);
        add(players, "Chris Sutton", "Inglaterra", "ST", "CF", 69, 56, 34, 86, 64, 83);
        add(players, "Tomasz Radzinski", "Canadá", "ST", "RW", 65, 57, 26, 82, 69, 79);
        add(players, "Tony Popović", "Austrália", "CB", null, 33, 54, 65, 80, 48, 76);
        add(players, "Marcus Allbäck", "Suécia", "ST", null, 66, 52, 26, 79, 63, 80);
        add(players, "Steven Pressley", "Escócia", "CB", null, 31, 53, 65, 81, 45, 76);
        add(players, "Igli Tare", "Albânia", "ST", null, 60, 45, 25, 78, 54, 73);
        add(players, "Zisis Vryzas", "Grécia", "ST", "CF", 62, 49, 26, 78, 59, 77);
        add(players, "Rafael Dudamel", "Venezuela", "GK", null, 10, 35, 65, 76, 16, 74);
        add(players, "Pablo Paz", "Argentina", "CB", null, 31, 51, 62, 75, 45, 74);
        add(players, "Valerio Bertotto", "Itália", "RB", "CB", 39, 55, 64, 76, 54, 77);
        add(players, "Youssef Chippo", "Marrocos", "CM", "CDM", 48, 61, 55, 74, 59, 76);
        add(players, "Petar Miloševski", "Iugoslávia", "GK", null, 10, 33, 64, 74, 15, 73);
        add(players, "Lee Woon-jae", "Coreia do Sul", "GK", null, 10, 36, 69, 80, 16, 80);
        add(players, "Peter Hoekstra", "Holanda", "LW", "RW", 59, 60, 31, 75, 69, 76);
        add(players, "Zé Maria", "Brasil", "RB", "RWB", 46, 60, 66, 82, 62, 81);
        add(players, "Marcos", "Brasil", "GK", null, 11, 39, 75, 88, 17, 87);
        add(players, "Ray Parlour", "Inglaterra", "CM", "RM", 53, 64, 56, 82, 63, 81);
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

