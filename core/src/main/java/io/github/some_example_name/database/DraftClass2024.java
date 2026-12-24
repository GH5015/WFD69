package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2024: jogadores nascidos em 2006. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2024 {
    private DraftClass2024() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Yan Diomande", "Costa do Marfim", "RW", "LW", 72, 72, 33, 83, 92, 90);
        add(players, "Warren Zaïre-Emery", "França", "CM", "RB", 70, 83, 71, 95, 86, 89);
        add(players, "Endrick", "Brasil", "ST", "CF", 81, 64, 32, 95, 78, 88);
        add(players, "Victor Froholdt", "Dinamarca", "CM", "CDM", 64, 76, 67, 93, 77, 87);
        add(players, "Eli Junior Kroupi", "França", "ST", "CAM", 76, 64, 26, 87, 79, 87);
        add(players, "Lucas Bergvall", "Suécia", "CM", "CAM", 66, 80, 63, 85, 83, 87);
        add(players, "Myles Lewis-Skelly", "Inglaterra", "LB", "CM", 54, 68, 77, 93, 73, 86);
        add(players, "Jorrel Hato", "Holanda", "CB", "LB", 37, 70, 77, 87, 58, 86);
        add(players, "Saïd El Mala", "Alemanha", "LW", "CAM", 68, 63, 31, 75, 85, 86);
        add(players, "Kees Smit", "Holanda", "CM", "CAM", 59, 82, 62, 86, 75, 86);
        add(players, "Senny Mayulu", "França", "CAM", "CM", 67, 77, 42, 88, 84, 85);
        add(players, "Rayan Vitor", "Brasil", "RW", "ST", 66, 63, 32, 92, 82, 85);
        add(players, "Jon Martín", "Espanha", "CB", null, 40, 56, 75, 88, 50, 85);
        add(players, "Archie Gray", "Inglaterra", "CDM", "RB", 50, 76, 75, 86, 66, 85);
        add(players, "Assan Ouédraogo", "Alemanha", "CAM", "CM", 71, 79, 40, 88, 83, 85);
        add(players, "Giovanni Leoni", "Itália", "CB", null, 40, 57, 75, 90, 51, 85);
        add(players, "Bazoumana Touré", "Costa do Marfim", "LW", null, 64, 67, 29, 76, 83, 84);
        add(players, "Lewis Miley", "Inglaterra", "CM", "CDM", 58, 83, 65, 87, 77, 84);
        add(players, "Christian Kofane", "Camarões", "ST", null, 75, 54, 32, 88, 64, 84);
        add(players, "Vitor Reis", "Brasil", "CB", null, 36, 55, 73, 92, 55, 84);
        add(players, "Givairo Read", "Holanda", "RB", null, 50, 61, 70, 93, 64, 84);
        add(players, "Christos Mouzakitis", "Grécia", "CDM", "CM", 46, 74, 70, 84, 65, 84);
        add(players, "Claudio Echeverri", "Argentina", "CAM", "CF", 70, 80, 39, 76, 89, 84);
        add(players, "Jaydee Canvot", "França", "CB", null, 36, 51, 69, 90, 49, 83);
        add(players, "Jan Virgili", "Espanha", "LW", "RW", 64, 65, 28, 76, 82, 83);
        add(players, "Finn Jeltsch", "Alemanha", "CB", null, 36, 64, 71, 84, 52, 83);
        add(players, "Josh Acheampong", "Inglaterra", "CB", "RB", 36, 56, 72, 87, 49, 83);
        add(players, "Stefanos Tzimas", "Grécia", "ST", null, 72, 55, 31, 92, 67, 83);
        add(players, "William Gomes", "Brasil", "RW", "LW", 66, 64, 28, 74, 82, 82);
        add(players, "Martim Fernandes", "Portugal", "RB", "RWB", 47, 60, 71, 91, 62, 82);
        add(players, "Gianluca Prestianni", "Argentina", "RW", "LW", 68, 67, 32, 76, 82, 82);
        add(players, "Ayden Heaven", "Inglaterra", "CB", "LB", 35, 56, 68, 89, 48, 82);
        add(players, "Dayann Methalie", "França", "LB", "LWB", 51, 61, 67, 91, 67, 82);
        add(players, "Tyler Dibling", "Inglaterra", "RW", "CAM", 65, 66, 30, 74, 85, 81);
        add(players, "Lucas Høgsberg", "Dinamarca", "CB", null, 35, 52, 71, 85, 45, 81);
        add(players, "Maher Carrizo", "Argentina", "RW", "LW", 64, 62, 27, 75, 81, 81);
        add(players, "Andrija Bulatović", "Montenegro", "CM", "CDM", 56, 69, 59, 87, 71, 80);
        add(players, "Juma Bah", "Serra Leoa", "CB", null, 37, 53, 67, 88, 49, 80);
        add(players, "Rayan Fofana", "França", "ST", "LW", 69, 50, 25, 84, 62, 80);
        add(players, "Nhoa Sangui", "França", "LB", "RB", 47, 58, 65, 85, 62, 79);
        add(players, "Noahkai Banks", "EUA", "CB", null, 36, 49, 68, 83, 47, 79);
        add(players, "Julien Duranville", "Bélgica", "LW", "RW", 65, 62, 28, 77, 84, 79);
        add(players, "George Ilenikhena", "Nigéria", "ST", null, 71, 50, 29, 90, 67, 79);
        add(players, "Tyrique George", "Inglaterra", "LW", "RW", 63, 58, 32, 82, 74, 79);
        add(players, "Christ Ravynel Inao Oulaï", "Costa do Marfim", "CM", "CDM", 56, 69, 59, 86, 66, 79);
        add(players, "Sidiki Chérif", "França", "ST", null, 69, 50, 28, 84, 63, 79);
        add(players, "Luis Guilherme", "Brasil", "RW", "CAM", 65, 63, 27, 75, 79, 79);
        add(players, "Héctor Fort", "Espanha", "RB", "LB", 50, 58, 68, 92, 60, 79);
        add(players, "Aladji Bamba", "França", "CM", "CDM", 59, 67, 57, 89, 66, 79);
        add(players, "Bence Dárdai", "Hungria", "CAM", "CM", 60, 76, 36, 68, 79, 78);
        add(players, "Samuel Amo-Ameyaw", "Inglaterra", "RW", "LW", 61, 60, 30, 84, 75, 78);
        add(players, "Kauã Elias", "Brasil", "ST", null, 67, 52, 26, 89, 64, 78);
        add(players, "Marc Guiu", "Espanha", "ST", null, 69, 51, 32, 87, 60, 78);
        add(players, "Yasin Özcan", "Turquia", "CB", "LB", 34, 50, 68, 83, 47, 77);
        add(players, "Simone Pafundi", "Itália", "CAM", "RW", 68, 75, 34, 72, 84, 77);
        add(players, "Nestory Irankunda", "Austrália", "RW", "LW", 62, 59, 33, 83, 74, 77);
        add(players, "Lennon Miller", "Escócia", "CM", "CDM", 53, 75, 61, 76, 71, 77);
        add(players, "Tommaso Martinelli", "Itália", "GK", null, 8, 35, 69, 80, 14, 77);
        add(players, "Áron Yaakobishvili", "Hungria", "GK", null, 9, 37, 67, 78, 16, 77);
        add(players, "Renato Marin", "Itália", "GK", null, 12, 35, 67, 80, 14, 77);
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
