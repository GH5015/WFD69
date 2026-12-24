package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2025: jogadores nascidos em 2007. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2025 {
    private DraftClass2025() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Lamine Yamal", "Espanha", "RW", null, 83, 81, 38, 94, 94, 97);
        add(players, "Pau Cubarsí", "Espanha", "CB", null, 41, 77, 85, 94, 60, 91);
        add(players, "Estêvão Willian", "Brasil", "RW", "CAM", 76, 75, 34, 89, 92, 91);
        add(players, "Franco Mastantuono", "Argentina", "CAM", "RW", 75, 87, 39, 79, 93, 89);
        add(players, "Luka Vušković", "Croácia", "CB", null, 42, 62, 80, 93, 55, 88);
        add(players, "Ayyoub Bouaddi", "Marrocos", "CDM", "CM", 53, 80, 74, 92, 71, 88);
        add(players, "Marc Bernal", "Espanha", "CDM", "CM", 51, 78, 71, 89, 65, 87);
        add(players, "Rodrigo Mora", "Portugal", "CAM", "CF", 71, 82, 40, 76, 92, 87);
        add(players, "Geovany Quenda", "Portugal", "RW", "LW", 71, 72, 31, 85, 92, 86);
        add(players, "Konstantinos Karetsas", "Grécia", "CAM", "RW", 72, 79, 38, 75, 91, 86);
        add(players, "Ethan Nwaneri", "Inglaterra", "CAM", "RW", 71, 81, 38, 73, 90, 86);
        add(players, "Álvaro Montoro", "Argentina", "CAM", "CM", 64, 78, 34, 72, 88, 84);
        add(players, "Kendry Páez", "Equador", "CAM", "CM", 70, 81, 39, 76, 92, 84);
        add(players, "Karim Coulibaly", "Alemanha", "CB", null, 38, 54, 71, 91, 53, 84);
        add(players, "Kerim Alajbegović", "Bósnia", "LW", "CAM", 67, 67, 31, 75, 84, 84);
        add(players, "Chris Rigg", "Inglaterra", "CM", "CAM", 63, 73, 67, 94, 78, 83);
        add(players, "Josh King", "Inglaterra", "CAM", "CM", 68, 72, 39, 84, 81, 83);
        add(players, "Mateus Mané", "Portugal", "CAM", "LW", 66, 76, 36, 68, 82, 83);
        add(players, "Charalampos Kostoulas", "Grécia", "ST", "CF", 72, 53, 30, 91, 71, 83);
        add(players, "Andrija Maksimović", "Sérvia", "CAM", "CM", 69, 79, 34, 71, 90, 83);
        add(players, "Mikey Moore", "Inglaterra", "LW", "RW", 65, 66, 31, 79, 84, 82);
        add(players, "Khalis Merah", "França", "CAM", "CM", 66, 75, 35, 68, 83, 82);
        add(players, "Mohamed Kader Meïté", "Costa do Marfim", "ST", null, 68, 54, 29, 92, 68, 82);
        add(players, "Veljko Milosavljević", "Sérvia", "CB", null, 38, 53, 73, 90, 50, 82);
        add(players, "Harrison Armstrong", "Inglaterra", "CM", "CDM", 58, 70, 63, 91, 72, 81);
        add(players, "Mathys Detourbet", "França", "LW", "RW", 64, 59, 34, 87, 72, 81);
        add(players, "Wojciech Mońka", "Polônia", "CB", null, 39, 56, 70, 85, 49, 81);
        add(players, "Ian Subiabre", "Argentina", "RW", "LW", 64, 59, 31, 89, 75, 81);
        add(players, "Kacper Potulski", "Polônia", "CB", null, 38, 52, 71, 84, 45, 81);
        add(players, "Robinio Vaz", "França", "ST", null, 71, 50, 30, 89, 66, 81);
        add(players, "João Simões", "Portugal", "CM", "CDM", 55, 76, 61, 78, 69, 80);
        add(players, "Francis Onyeka", "Alemanha", "CAM", "CM", 65, 73, 31, 66, 85, 80);
        add(players, "Quentin Ndjantou", "França", "LW", "ST", 63, 63, 28, 75, 82, 80);
        add(players, "Thiago Pitarch", "Espanha", "CM", "CAM", 54, 76, 58, 79, 68, 80);
        add(players, "Tomás Aranda", "Argentina", "CAM", "CM", 63, 72, 34, 67, 82, 80);
        add(players, "Jorge Salinas", "Espanha", "LB", null, 45, 60, 64, 88, 63, 79);
        add(players, "Mihajlo Cvetković", "Sérvia", "ST", null, 69, 51, 30, 86, 63, 79);
        add(players, "Oumar Camara", "França", "RW", "LW", 65, 59, 30, 70, 77, 79);
        add(players, "Montrell Culbreath", "Alemanha", "RB", "RM", 45, 57, 68, 88, 59, 79);
        add(players, "Matias Siltanen", "Finlândia", "CDM", "CM", 44, 70, 63, 77, 57, 79);
        add(players, "Divine Mukasa", "Inglaterra", "CAM", "CM", 64, 69, 31, 64, 83, 79);
        add(players, "Harry Amass", "Inglaterra", "LB", "LWB", 49, 60, 65, 88, 65, 79);
        add(players, "Mathys Niflore", "França", "GK", null, 10, 35, 71, 83, 15, 79);
        add(players, "Buba Sangaré", "Espanha", "RB", null, 47, 56, 65, 87, 62, 78);
        add(players, "Davinchi", "Espanha", "LB", "LWB", 50, 56, 64, 85, 64, 78);
        add(players, "Joane Gadou", "França", "CB", null, 38, 52, 70, 82, 47, 78);
        add(players, "Mattia Liberali", "Itália", "CAM", "RW", 63, 72, 34, 64, 83, 78);
        add(players, "Artem Stepanov", "Ucrânia", "ST", null, 68, 53, 32, 87, 61, 78);
        add(players, "Peyton Miller", "EUA", "LB", "LW", 47, 58, 64, 86, 63, 78);
        add(players, "Noham Kamara", "França", "CB", null, 35, 48, 67, 82, 45, 78);
        add(players, "Aaron Bouwman", "Holanda", "CB", null, 34, 48, 69, 79, 47, 78);
        add(players, "Jesse Derry", "Inglaterra", "LW", null, 62, 58, 28, 70, 78, 78);
        add(players, "Trey Nyoni", "Inglaterra", "CM", "CAM", 52, 75, 61, 76, 71, 77);
        add(players, "Xavi Espart", "Espanha", "RB", "CM", 42, 64, 67, 80, 60, 77);
        add(players, "Bohdan Popov", "Ucrânia", "ST", null, 68, 50, 32, 81, 59, 77);
        add(players, "Nazar Domchak", "Ucrânia", "GK", null, 9, 35, 69, 79, 14, 77);
        add(players, "Genesis Antwi", "Suécia", "RB", "CB", 47, 56, 65, 87, 62, 77);
        add(players, "Axel Tape", "França", "CB", "RB", 35, 51, 67, 84, 47, 77);
        add(players, "Hugo Camberos", "México", "RW", "LW", 60, 58, 25, 71, 76, 76);
        add(players, "Otto Stange", "Alemanha", "ST", null, 65, 49, 31, 83, 60, 76);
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
