package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2014: jogadores nascidos em 1996. */
public final class DraftClass2014 {
    private DraftClass2014() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Rodri Hernández", "Espanha", "CDM", "CM", 51, 75, 74, 86, 64, 92);
        add(players, "Raphinha", "Brasil", "LW", "RW", 64, 63, 32, 88, 77, 88);
        add(players, "Jonathan Tah", "Alemanha", "CB", null, 38, 59, 77, 90, 49, 87);
        add(players, "Leroy Sané", "Alemanha", "LW", "RW", 69, 64, 36, 93, 80, 87);
        add(players, "Scott McTominay", "Escócia", "CM", "CAM", 60, 68, 63, 86, 65, 86);
        add(players, "Fabián Ruiz", "Espanha", "CM", "CDM", 57, 78, 59, 80, 70, 86);
        add(players, "Kingsley Coman", "França", "LW", "RW", 70, 67, 37, 92, 82, 86);
        add(players, "Lucas Hernández", "França", "CB", "LB", 37, 59, 73, 93, 52, 86);
        add(players, "Serhou Guirassy", "Guiné", "ST", null, 69, 52, 31, 85, 62, 85);
        add(players, "Kim Min-jae", "Coreia do Sul", "CB", null, 35, 53, 68, 88, 51, 85);
        add(players, "Marco Asensio", "Espanha", "RW", "CAM", 71, 68, 31, 79, 87, 85);
        add(players, "André Onana", "Camarões", "GK", null, 11, 43, 75, 88, 18, 85);
        add(players, "Deniz Undav", "Alemanha", "ST", "CF", 66, 52, 23, 70, 69, 84);
        add(players, "Mikel Merino", "Espanha", "CM", "CDM", 61, 70, 66, 87, 68, 84);
        add(players, "Patrik Schick", "Tchéquia", "ST", "CF", 75, 60, 24, 82, 76, 84);
        add(players, "Denzel Dumfries", "Holanda", "RB", "RWB", 47, 58, 69, 88, 60, 84);
        add(players, "Jarrod Bowen", "Inglaterra", "RW", "ST", 60, 56, 31, 84, 71, 84);
        add(players, "James Maddison", "Inglaterra", "CAM", "CM", 59, 80, 36, 73, 78, 84);
        add(players, "Julian Brandt", "Alemanha", "CAM", "LW", 67, 84, 39, 75, 82, 84);
        add(players, "Benjamin Pavard", "França", "CB", "RB", 39, 51, 72, 85, 46, 84);
        add(players, "Wilfred Ndidi", "Nigéria", "CDM", null, 50, 66, 75, 90, 58, 84);
        add(players, "Gianluca Mancini", "Itália", "CB", "RB", 36, 51, 70, 82, 47, 83);
        add(players, "Waldemar Anton", "Alemanha", "CB", "RB", 37, 51, 69, 84, 47, 83);
        add(players, "Ivan Toney", "Inglaterra", "ST", null, 64, 47, 28, 79, 60, 83);
        add(players, "Denis Zakaria", "Suíça", "CDM", "CB", 49, 63, 66, 91, 61, 83);
        add(players, "Robin Le Normand", "Espanha", "CB", null, 34, 49, 69, 83, 44, 83);
        add(players, "Guglielmo Vicario", "Itália", "GK", null, 10, 32, 68, 78, 14, 83);
        add(players, "Giovani Lo Celso", "Argentina", "CAM", "CM", 62, 80, 37, 71, 79, 83);
        add(players, "Davinson Sánchez", "Colômbia", "CB", null, 38, 53, 71, 92, 53, 83);
        add(players, "Andreas Christensen", "Dinamarca", "CB", null, 33, 64, 73, 85, 52, 83);
        add(players, "Lorenzo Pellegrini", "Itália", "CAM", "CM", 62, 80, 35, 70, 79, 83);
        add(players, "Daniel Muñoz", "Colômbia", "RB", "RWB", 46, 56, 65, 89, 58, 82);
        add(players, "Pablo Fornals", "Espanha", "CM", "CAM", 56, 77, 61, 80, 73, 82);
        add(players, "Lucas Torreira", "Uruguai", "CDM", "CM", 48, 64, 70, 87, 57, 82);
        add(players, "Emiliano Buendía", "Argentina", "CAM", "RW", 65, 71, 36, 65, 81, 82);
        add(players, "Uğurcan Çakır", "Turquia", "GK", null, 10, 34, 71, 82, 18, 82);
        add(players, "Joelinton Lira", "Brasil", "CM", "LW", 58, 70, 62, 85, 66, 82);
        add(players, "Gonçalo Guedes", "Portugal", "LW", "ST", 64, 61, 35, 86, 75, 82);
        add(players, "Joachim Andersen", "Dinamarca", "CB", null, 35, 61, 68, 80, 53, 82);
        add(players, "Aleksandr Golovin", "Rússia", "CAM", "LW", 65, 74, 36, 69, 83, 82);
        add(players, "Nico Elvedi", "Suíça", "CB", "RB", 38, 53, 72, 85, 46, 82);
        add(players, "Jan Bednarek", "Polônia", "CB", null, 38, 51, 70, 83, 46, 81);
        add(players, "Moussa Niakhaté", "Senegal", "CB", "LB", 35, 47, 69, 83, 47, 81);
        add(players, "Omar Alderete", "Paraguai", "CB", "LB", 35, 52, 67, 81, 45, 81);
        add(players, "Nayef Aguerd", "Marrocos", "CB", null, 37, 52, 66, 82, 43, 81);
        add(players, "Alex Iwobi", "Nigéria", "CM", "LW", 59, 71, 63, 90, 69, 81);
        add(players, "Ruben Loftus-Cheek", "Inglaterra", "CM", "CAM", 60, 71, 62, 90, 71, 81);
        add(players, "Sofyan Amrabat", "Marrocos", "CDM", "CB", 46, 61, 70, 85, 54, 81);
        add(players, "Thilo Kehrer", "Alemanha", "CB", "RB", 36, 51, 72, 84, 45, 81);
        add(players, "Boulaye Dia", "Senegal", "ST", null, 64, 50, 24, 85, 61, 81);
        add(players, "Yoane Wissa", "RD Congo", "ST", "LW", 62, 47, 24, 79, 59, 80);
        add(players, "Ola Aina", "Nigéria", "RB", "LB", 47, 56, 65, 86, 61, 80);
        add(players, "Alexander Nübel", "Alemanha", "GK", null, 11, 35, 71, 77, 15, 80);
        add(players, "Mykola Matviienko", "Ucrânia", "CB", "LB", 33, 62, 66, 80, 48, 80);
        add(players, "Matthieu Udol", "França", "LB", "LWB", 42, 65, 65, 75, 63, 80);
        add(players, "Alfonso Pedraza", "Espanha", "LB", "LM", 50, 57, 64, 88, 65, 80);
        add(players, "Andrija Živković", "Sérvia", "RW", "LW", 64, 63, 29, 73, 85, 79);
        add(players, "Orbelín Pineda", "México", "CM", "LW", 58, 68, 53, 76, 75, 79);
        add(players, "Soufiane Rahimi", "Marrocos", "ST", "LW", 64, 44, 27, 81, 61, 79);
        add(players, "Alen Halilović", "Croácia", "CAM", "RW", 60, 71, 33, 65, 80, 72);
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
