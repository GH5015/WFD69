package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2010: jogadores nascidos em 1992. */
public final class DraftClass2010 {
    private DraftClass2010() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Neymar", "Brasil", "LW", "CF", 80, 81, 38, 93, 95, 95);
        add(players, "Mohamed Salah", "Egito", "RW", "ST", 69, 68, 34, 93, 86, 92);
        add(players, "Alisson", "Brasil", "GK", null, 10, 40, 78, 90, 20, 91);
        add(players, "Thibaut Courtois", "Bélgica", "GK", null, 11, 43, 84, 93, 19, 91);
        add(players, "Casemiro", "Brasil", "CDM", "CM", 54, 68, 77, 93, 64, 90);
        add(players, "Sadio Mané", "Senegal", "LW", "RW", 68, 67, 33, 91, 80, 90);
        add(players, "Marc-André ter Stegen", "Alemanha", "GK", null, 11, 42, 81, 92, 21, 90);
        add(players, "Heung-min Son", "Coreia do Sul", "LW", "ST", 71, 65, 38, 93, 85, 89);
        add(players, "Philippe Coutinho", "Brasil", "CAM", "LW", 72, 83, 38, 75, 91, 88);
        add(players, "Christian Eriksen", "Dinamarca", "CAM", "CM", 71, 86, 40, 80, 90, 88);
        add(players, "Isco", "Espanha", "CAM", "LW", 68, 80, 38, 77, 91, 88);
        add(players, "Marco Verratti", "Itália", "CM", "CDM", 61, 86, 69, 91, 77, 88);
        add(players, "Dani Carvajal", "Espanha", "RB", null, 52, 62, 73, 92, 66, 87);
        add(players, "David Alaba", "Áustria", "CB", "LB", 37, 69, 78, 89, 56, 87);
        add(players, "Emiliano Martínez", "Argentina", "GK", null, 11, 41, 72, 87, 15, 87);
        add(players, "Stefan de Vrij", "Holanda", "CB", null, 42, 55, 78, 90, 52, 87);
        add(players, "Mario Götze", "Alemanha", "CAM", "CF", 69, 83, 36, 78, 90, 86);
        add(players, "Koke", "Espanha", "CM", "CDM", 59, 81, 64, 87, 75, 86);
        add(players, "Granit Xhaka", "Suíça", "CDM", "CM", 51, 74, 72, 84, 66, 86);
        add(players, "Marcelo Brozović", "Croácia", "CDM", "CM", 48, 74, 68, 82, 64, 86);
        add(players, "Édouard Mendy", "Senegal", "GK", null, 10, 36, 66, 78, 17, 85);
        add(players, "Álvaro Morata", "Espanha", "ST", "CF", 74, 54, 31, 93, 70, 85);
        add(players, "Gerard Moreno", "Espanha", "ST", "CF", 70, 57, 25, 78, 73, 84);
        add(players, "Koen Casteels", "Bélgica", "GK", null, 11, 36, 74, 85, 16, 84);
        add(players, "Luis Alberto", "Espanha", "CAM", "CM", 61, 77, 36, 70, 80, 84);
        add(players, "Wilfried Zaha", "Costa do Marfim", "LW", "RW", 64, 66, 33, 78, 85, 83);
        add(players, "Willi Orbán", "Hungria", "CB", null, 35, 49, 71, 83, 47, 83);
        add(players, "Lucas Moura", "Brasil", "RW", "LW", 69, 66, 31, 78, 85, 83);
        add(players, "Hans Vanaken", "Bélgica", "CAM", "CM", 59, 77, 37, 71, 78, 83);
        add(players, "Nicolás Tagliafico", "Argentina", "LB", "CB", 47, 61, 67, 84, 59, 83);
        add(players, "Erik Lamela", "Argentina", "RW", "CAM", 69, 67, 33, 75, 83, 82);
        add(players, "Shkodran Mustafi", "Alemanha", "CB", null, 35, 55, 71, 85, 47, 82);
        add(players, "Ricardo Rodríguez", "Suíça", "LB", "CB", 49, 71, 72, 83, 70, 82);
        add(players, "Serge Aurier", "Costa do Marfim", "RB", null, 48, 60, 69, 92, 63, 82);
        add(players, "Iker Muniain", "Espanha", "LW", "CAM", 70, 68, 30, 79, 85, 82);
        add(players, "Remo Freuler", "Suíça", "CDM", "CM", 48, 62, 68, 84, 55, 82);
        add(players, "Jonas Hofmann", "Alemanha", "RM", "CAM", 60, 63, 50, 88, 71, 82);
        add(players, "Callum Wilson", "Inglaterra", "ST", null, 66, 49, 27, 84, 63, 82);
        add(players, "Alex Telles", "Brasil", "LB", "LM", 49, 66, 68, 78, 68, 82);
        add(players, "Sergi Roberto", "Espanha", "RB", "CM", 49, 61, 68, 93, 62, 82);
        add(players, "Jack Wilshere", "Inglaterra", "CM", "CAM", 60, 81, 63, 86, 75, 80);
        add(players, "Phil Jones", "Inglaterra", "CB", "RB", 37, 57, 71, 90, 49, 79);
        add(players, "Mattia De Sciglio", "Itália", "RB", "LB", 51, 59, 67, 90, 63, 79);
        add(players, "Bernard", "Brasil", "LW", "CAM", 62, 65, 29, 76, 80, 79);
        add(players, "Santiago Arias", "Colômbia", "RB", null, 44, 57, 67, 89, 59, 79);
        add(players, "Konstantinos Fortounis", "Grécia", "CAM", "LW", 60, 76, 39, 69, 78, 79);
        add(players, "Lee Jae-sung", "Coreia do Sul", "CAM", "CM", 61, 68, 37, 78, 75, 79);
        add(players, "Hamari Traoré", "Mali", "RB", null, 45, 53, 64, 82, 56, 79);
        add(players, "Mislav Oršić", "Croácia", "LW", "RW", 57, 52, 30, 76, 70, 79);
        add(players, "Haris Seferović", "Suíça", "ST", null, 68, 53, 29, 84, 61, 79);
        add(players, "Joshua King", "Noruega", "ST", "LW", 66, 51, 28, 85, 62, 78);
        add(players, "Mohamed Elneny", "Egito", "CDM", "CM", 48, 60, 66, 83, 52, 78);
        add(players, "Kyriakos Papadopoulos", "Grécia", "CB", null, 38, 53, 71, 86, 49, 78);
        add(players, "Filip Đuričić", "Sérvia", "CAM", "LW", 64, 70, 33, 65, 85, 78);
        add(players, "Lucas Zelarayán", "Armênia", "CAM", "RW", 62, 70, 32, 65, 79, 78);
        add(players, "Marvin Plattenhardt", "Alemanha", "LB", "LM", 45, 65, 65, 78, 64, 78);
        add(players, "Alberto Moreno", "Espanha", "LB", null, 49, 60, 68, 87, 61, 78);
        add(players, "Johan Mojica", "Colômbia", "LB", "LM", 46, 56, 67, 86, 60, 78);
        add(players, "Ahmed Musa", "Nigéria", "LW", "ST", 64, 60, 31, 85, 72, 77);
        add(players, "Christian Atsu", "Gana", "LW", "RW", 60, 57, 30, 84, 73, 77);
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
