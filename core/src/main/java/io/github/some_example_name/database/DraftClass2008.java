package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2008: jogadores nascidos em 1990. */
public final class DraftClass2008 {
    private DraftClass2008() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Toni Kroos", "Alemanha", "CM", "CAM", 62, 85, 68, 90, 80, 91);
        add(players, "David de Gea", "Espanha", "GK", null, 14, 43, 79, 91, 17, 90);
        add(players, "İlkay Gündoğan", "Alemanha", "CM", "CAM", 58, 80, 64, 83, 75, 88);
        add(players, "Miralem Pjanić", "Bósnia", "CM", "CAM", 59, 83, 67, 84, 78, 87);
        add(players, "Ciro Immobile", "Itália", "ST", null, 74, 53, 31, 90, 66, 87);
        add(players, "Wojciech Szczęsny", "Polônia", "GK", null, 13, 42, 75, 90, 19, 87);
        add(players, "Georginio Wijnaldum", "Holanda", "CM", "CAM", 65, 74, 67, 93, 74, 86);
        add(players, "Kyle Walker", "Inglaterra", "RB", "CB", 50, 62, 73, 93, 64, 86);
        add(players, "Jordan Henderson", "Inglaterra", "CM", "CDM", 62, 69, 63, 93, 74, 85);
        add(players, "Kieran Trippier", "Inglaterra", "RB", "LB", 45, 68, 69, 82, 64, 85);
        add(players, "Péter Gulácsi", "Hungria", "GK", null, 10, 40, 74, 85, 19, 85);
        add(players, "Wissam Ben Yedder", "França", "ST", "CF", 71, 56, 24, 80, 74, 85);
        add(players, "Douglas Costa", "Brasil", "LW", "RW", 69, 66, 29, 76, 86, 85);
        add(players, "Mario Balotelli", "Itália", "ST", "CF", 78, 59, 35, 93, 72, 84);
        add(players, "Christian Benteke", "Bélgica", "ST", null, 73, 54, 34, 88, 64, 84);
        add(players, "Aaron Ramsey", "País de Gales", "CM", "CAM", 64, 73, 66, 93, 73, 84);
        add(players, "Kevin Strootman", "Holanda", "CM", "CDM", 61, 73, 65, 89, 69, 84);
        add(players, "Daley Blind", "Holanda", "CB", "LB", 32, 64, 69, 83, 53, 84);
        add(players, "Nacho", "Espanha", "CB", "RB", 35, 54, 71, 86, 45, 84);
        add(players, "Kevin Trapp", "Alemanha", "GK", null, 13, 39, 74, 84, 19, 84);
        add(players, "Oliver Baumann", "Alemanha", "GK", null, 9, 38, 73, 84, 16, 84);
        add(players, "Grzegorz Krychowiak", "Polônia", "CDM", "CB", 50, 62, 70, 84, 53, 83);
        add(players, "André Schürrle", "Alemanha", "LW", "ST", 62, 61, 35, 85, 78, 83);
        add(players, "Marcos Alonso Mendoza", "Espanha", "LB", "CB", 49, 61, 70, 84, 59, 83);
        add(players, "Mamadou Sakho", "França", "CB", "LB", 39, 53, 73, 89, 51, 82);
        add(players, "Danny Rose", "Inglaterra", "LB", "LM", 46, 61, 67, 88, 61, 82);
        add(players, "Jonas Hector", "Alemanha", "LB", "CDM", 50, 59, 65, 83, 60, 82);
        add(players, "Luuk de Jong", "Holanda", "ST", null, 73, 52, 30, 86, 64, 82);
        add(players, "Sebastián Coates", "Uruguai", "CB", null, 36, 53, 70, 88, 49, 82);
        add(players, "Rafael Tolói", "Brasil", "CB", "RB", 38, 53, 72, 84, 47, 82);
        add(players, "Eduardo Salvio", "Argentina", "RW", "RM", 64, 61, 34, 88, 75, 82);
        add(players, "Nicolas N'Koulou", "Camarões", "CB", null, 38, 54, 75, 86, 50, 82);
        add(players, "Marcos Rojo", "Argentina", "CB", "LB", 38, 52, 70, 85, 46, 81);
        add(players, "Danny Welbeck", "Inglaterra", "ST", "LW", 72, 53, 29, 91, 68, 81);
        add(players, "Benjamin André", "França", "CDM", "CM", 49, 61, 65, 82, 54, 81);
        add(players, "Gabriel Paulista", "Brasil", "CB", null, 38, 52, 68, 82, 43, 81);
        add(players, "Yuri Berchiche", "Espanha", "LB", "LM", 49, 58, 63, 86, 63, 81);
        add(players, "Alex Teixeira", "Brasil", "CAM", "ST", 66, 72, 36, 68, 82, 81);
        add(players, "Ignacio Camacho", "Espanha", "CDM", "CB", 48, 62, 70, 86, 56, 80);
        add(players, "Victor Moses", "Nigéria", "RW", "RWB", 63, 58, 30, 83, 75, 80);
        add(players, "Yann M'Vila", "França", "CDM", "CM", 49, 62, 68, 87, 57, 80);
        add(players, "Sebastian Rudy", "Alemanha", "CDM", "RB", 45, 68, 66, 76, 62, 80);
        add(players, "Joe Allen", "País de Gales", "CM", "CDM", 53, 75, 61, 76, 70, 80);
        add(players, "Abderrazak Hamdallah", "Marrocos", "ST", null, 65, 49, 31, 84, 59, 80);
        add(players, "Rafael da Silva", "Brasil", "RB", "LB", 50, 59, 70, 92, 62, 79);
        add(players, "Josuha Guilavogui", "França", "CDM", "CB", 48, 60, 68, 81, 52, 79);
        add(players, "Lewis Holtby", "Alemanha", "CAM", "CM", 58, 79, 39, 70, 76, 78);
        add(players, "Gastón Ramírez", "Uruguai", "CAM", "CM", 60, 69, 33, 66, 82, 78);
        add(players, "Giuliano", "Brasil", "CAM", "CM", 60, 73, 35, 69, 75, 78);
        add(players, "Benjamin Stambouli", "França", "CDM", "CB", 47, 58, 68, 83, 53, 78);
        add(players, "Dedryck Boyata", "Bélgica", "CB", "RB", 34, 51, 67, 80, 46, 78);
        add(players, "Ryad Boudebouz", "Argélia", "CAM", "RW", 63, 73, 35, 65, 82, 78);
        add(players, "James McCarthy", "Irlanda", "CDM", "CM", 50, 62, 67, 84, 55, 78);
        add(players, "Bojan Krkić", "Espanha", "CF", "LW", 74, 71, 25, 72, 88, 77);
        add(players, "Abel Hernández", "Uruguai", "ST", "LW", 66, 48, 26, 86, 64, 77);
        add(players, "Sebastian Jung", "Alemanha", "RB", null, 46, 57, 69, 89, 61, 77);
        add(players, "Fábio da Silva", "Brasil", "LB", "RB", 50, 58, 66, 86, 63, 76);
        add(players, "Kim Young-gwon", "Coreia do Sul", "CB", "LB", 33, 47, 67, 78, 41, 76);
        add(players, "Víctor Ibarbo", "Colômbia", "LW", "ST", 56, 56, 28, 81, 70, 76);
        add(players, "Sotiris Ninis", "Grécia", "CAM", "RW", 61, 71, 31, 65, 83, 73);
        return players;
    }

    private static void add(List<Player> players, String name, String nationality, String primary, String secondary,
                            int attack, int passing, int defense, int physical, int dribbling, int potential) {
        Map<String, Integer> attributes = new HashMap<>();
        attributes.put("ataque", attack);
        attributes.put("passe", passing);
        attributes.put("defesa", defense);
        attributes.put("fisico", physical);
        attributes.put("drible", dribbling);
        players.add(new Player(name, nationality, Position.valueOf(primary),
            secondary == null ? null : Position.valueOf(secondary), 18, new TechnicalAttributes(attributes),
            potential, 8000d + Math.max(0, potential - 78) * 800d));
    }
}
