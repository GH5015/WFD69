package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2026: jogadores nascidos em 2008. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2026 {
    private DraftClass2026() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Lennart Karl", "Alemanha", "CAM", "RW", 77, 85, 40, 82, 93, 90);
        add(players, "Rio Ngumoha", "Inglaterra", "LW", "RW", 70, 71, 33, 83, 90, 87);
        add(players, "Gilberto Mora", "México", "CAM", "CM", 74, 83, 40, 78, 92, 87);
        add(players, "Ibrahim Mbaye", "Senegal", "RW", "LW", 70, 71, 31, 81, 89, 86);
        add(players, "Oskar Pietuszewski", "Polônia", "LW", "RW", 71, 68, 35, 82, 88, 86);
        add(players, "Dro Fernández", "Espanha", "CAM", "CM", 66, 80, 37, 72, 90, 86);
        add(players, "Honest Ahanor", "Itália", "CB", "LB", 37, 60, 76, 92, 52, 85);
        add(players, "Nathan De Cat", "Bélgica", "CDM", "CM", 49, 75, 73, 87, 66, 85);
        add(players, "Sean Steur", "Holanda", "CM", "CDM", 60, 81, 62, 82, 74, 84);
        add(players, "Wael Mohya", "Alemanha", "CAM", "LW", 67, 76, 38, 71, 86, 84);
        add(players, "Samuele Inácio", "Itália", "CAM", "CF", 66, 78, 33, 70, 88, 84);
        add(players, "Francesco Camarda", "Itália", "ST", null, 76, 60, 31, 94, 69, 84);
        add(players, "Rudy Matondo", "França", "CM", "CAM", 60, 72, 61, 93, 72, 83);
        add(players, "Tylel Tati", "França", "CB", null, 36, 56, 73, 85, 46, 83);
        add(players, "Dastan Satpayev", "Cazaquistão", "ST", "LW", 73, 55, 29, 91, 66, 83);
        add(players, "Jorthy Mokio", "RD Congo", "CDM", "LB", 52, 66, 69, 92, 63, 82);
        add(players, "Ruud Nijstad", "Holanda", "CB", null, 35, 52, 72, 86, 47, 82);
        add(players, "Alexis Vossah", "França", "CDM", "CM", 48, 60, 66, 91, 59, 81);
        add(players, "Rémi Himbert", "França", "ST", null, 69, 51, 26, 89, 66, 81);
        add(players, "Stephen Mfuni", "Inglaterra", "CB", "LB", 36, 51, 69, 86, 49, 81);
        add(players, "Kauã Prates", "Brasil", "LB", "LWB", 47, 59, 68, 86, 66, 80);
        add(players, "Luca Reggiani", "Itália", "CB", null, 34, 50, 68, 86, 44, 80);
        add(players, "Matteo Palma", "Alemanha", "CB", null, 38, 52, 67, 82, 46, 79);
        add(players, "Noah Fernandez", "Bélgica", "CAM", "CM", 64, 70, 30, 67, 81, 79);
        add(players, "Jesse Eugen Bisiwu", "Bélgica", "LW", "RW", 61, 59, 32, 83, 73, 79);
        add(players, "Benjamin Brantlind", "Suécia", "CM", "CDM", 58, 68, 56, 88, 67, 79);
        add(players, "Justin Lerma", "Equador", "CAM", "CM", 64, 71, 34, 67, 83, 79);
        add(players, "Bruninho", "Brasil", "RW", "LW", 63, 59, 26, 71, 79, 79);
        add(players, "Lushendry Martes", "Holanda", "RB", null, 47, 58, 63, 89, 57, 78);
        add(players, "Love Arrhov", "Suécia", "CAM", "CM", 60, 73, 35, 69, 75, 78);
        add(players, "Jacob Ambæk", "Dinamarca", "ST", null, 67, 50, 25, 85, 61, 78);
        add(players, "Alessandro Longoni", "Itália", "GK", null, 8, 35, 69, 76, 14, 78);
        add(players, "Christian Comotto", "Itália", "CM", "CDM", 51, 74, 55, 75, 68, 78);
        add(players, "Hamza Abdelkarim", "Egito", "ST", null, 67, 49, 28, 85, 62, 78);
        add(players, "Alexis Ciria", "Espanha", "LW", null, 59, 58, 27, 72, 80, 78);
        add(players, "Toni Fernández", "Espanha", "RW", "CAM", 64, 60, 28, 71, 81, 78);
        add(players, "Nacho Pérez", "Espanha", "RB", null, 44, 56, 64, 86, 59, 77);
        add(players, "Alejandro Gomes Rodríguez", "Inglaterra", "ST", null, 68, 48, 30, 84, 59, 77);
        add(players, "Malik Pimpong", "Dinamarca", "LW", "RW", 61, 56, 29, 81, 72, 77);
        add(players, "Louis Page", "Inglaterra", "CAM", "CM", 62, 67, 31, 64, 80, 77);
        add(players, "Viktor Daðason", "Islândia", "ST", null, 69, 53, 29, 84, 64, 77);
        add(players, "Mathis Jangéal", "França", "CAM", "LW", 60, 69, 29, 63, 81, 77);
        add(players, "Can Armando Güner", "Argentina", "RW", "CAM", 61, 61, 26, 69, 78, 77);
        add(players, "Ignacio Fernández", "Uruguai", "CB", null, 35, 49, 67, 78, 43, 77);
        add(players, "Reggie Walsh", "Inglaterra", "CM", "CDM", 55, 73, 56, 78, 70, 77);
        add(players, "Guille Fernández", "Espanha", "CM", "CAM", 57, 71, 54, 77, 74, 77);
        add(players, "Agustín Dos Santos", "Uruguai", "CM", "CDM", 56, 65, 60, 79, 61, 76);
        add(players, "Michael Noonan", "Irlanda", "ST", null, 66, 49, 32, 83, 63, 76);
        add(players, "Pharell Nash", "Holanda", "LW", "RW", 59, 56, 27, 69, 76, 76);
        add(players, "Reigan Heskey", "Inglaterra", "LW", "RW", 58, 55, 30, 83, 71, 76);
        add(players, "Daniel Banjaqui", "Portugal", "RB", null, 44, 54, 66, 87, 57, 76);
        add(players, "Anísio Cabral", "Portugal", "ST", null, 68, 48, 30, 84, 59, 76);
        add(players, "Bernardo Lima", "Portugal", "CM", "CDM", 50, 71, 58, 75, 68, 76);
        add(players, "Gabriel Índio", "Brasil", "CB", null, 34, 49, 65, 82, 43, 76);
        add(players, "Jaden Umeh", "Irlanda", "LW", "RW", 59, 58, 31, 82, 69, 76);
        add(players, "Harry Gray", "Inglaterra", "ST", "CF", 66, 49, 27, 86, 61, 76);
        add(players, "Dell", "Brasil", "ST", null, 67, 50, 26, 84, 61, 76);
        add(players, "Ryan Roberto", "Brasil", "LW", "RW", 60, 59, 27, 69, 77, 76);
        add(players, "Filip Matijašević", "Sérvia", "CAM", "CM", 60, 66, 31, 63, 79, 76);
        add(players, "Ilan Jourdren", "França", "GK", null, 12, 31, 66, 74, 14, 75);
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
