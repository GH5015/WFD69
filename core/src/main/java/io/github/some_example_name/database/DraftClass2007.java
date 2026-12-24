package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2007: nascidos em 1989, com potenciais já calibrados. */
public final class DraftClass2007 {
    private DraftClass2007() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Gareth Bale", "País de Gales", "LW", "LB", 74, 73, 56, 95, 84, 98);
        add(players, "Alexandre Pato", "Brasil", "ST", "CF", 80, 64, 26, 90, 86, 97);
        add(players, "Thomas Müller", "Alemanha", "CF", "CAM", 75, 72, 38, 88, 74, 97);
        add(players, "Marco Reus", "Alemanha", "CAM", "LW", 72, 74, 36, 86, 83, 96);
        add(players, "Pierre-Emerick Aubameyang", "Gabão", "ST", "LW", 75, 60, 28, 96, 77, 95);
        add(players, "Henrikh Mkhitaryan", "Armênia", "CAM", "RW", 69, 76, 47, 86, 82, 95);
        add(players, "Jordi Alba", "Espanha", "LB", "LM", 56, 71, 67, 92, 77, 95);
        add(players, "César Azpilicueta", "Espanha", "RB", "CB", 46, 67, 75, 91, 66, 95);
        add(players, "Toby Alderweireld", "Bélgica", "CB", "RB", 41, 69, 77, 89, 57, 94);
        add(players, "Javier Pastore", "Argentina", "CAM", "CM", 67, 79, 37, 79, 87, 94);
        add(players, "Ivan Perišić", "Croácia", "LW", "LM", 69, 68, 45, 94, 78, 91);
        add(players, "Axel Witsel", "Bélgica", "CM", "CDM", 59, 74, 67, 90, 74, 91);
        add(players, "Paulo Henrique Ganso", "Brasil", "CAM", "CM", 63, 80, 36, 74, 82, 91);
        add(players, "Stevan Jovetić", "Montenegro", "CF", "CAM", 73, 71, 32, 82, 83, 91);
        add(players, "Theo Walcott", "Inglaterra", "RW", "ST", 71, 64, 32, 95, 81, 90);
        add(players, "Carlos Vela", "México", "RW", "CF", 72, 69, 31, 84, 84, 90);
        add(players, "Shinji Kagawa", "Japão", "CAM", "LM", 67, 74, 42, 82, 81, 90);
        add(players, "Simon Kjær", "Dinamarca", "CB", null, 39, 64, 75, 91, 55, 90);
        add(players, "Daniel Sturridge", "Inglaterra", "ST", "RW", 74, 59, 27, 90, 79, 89);
        add(players, "Marko Arnautović", "Áustria", "ST", "LW", 72, 66, 32, 92, 79, 89);
        add(players, "Idrissa Gueye", "Senegal", "CDM", "CM", 50, 67, 72, 91, 67, 88);
        add(players, "Sergio Asenjo", "Espanha", "GK", null, 11, 40, 76, 89, 17, 88);
        add(players, "Lars Bender", "Alemanha", "CDM", "RB", 53, 68, 72, 92, 67, 88);
        add(players, "Morgan Schneiderlin", "França", "CDM", "CM", 51, 70, 71, 90, 66, 88);
        add(players, "Chris Smalling", "Inglaterra", "CB", "RB", 37, 57, 73, 94, 53, 87);
        add(players, "Gylfi Sigurðsson", "Islândia", "CAM", "CM", 68, 75, 46, 83, 73, 87);
        add(players, "Moussa Sissoko", "França", "CM", "RM", 60, 67, 64, 96, 71, 87);
        add(players, "Giovani dos Santos", "México", "CAM", "RW", 67, 71, 34, 82, 84, 87);
        add(players, "Marko Marin", "Alemanha", "LW", "CAM", 66, 70, 33, 80, 85, 87);
        add(players, "Éverton Ribeiro", "Brasil", "CAM", "RW", 64, 73, 41, 79, 81, 86);
        add(players, "Dejan Lovren", "Croácia", "CB", null, 38, 59, 73, 92, 53, 86);
        add(players, "Jasper Cillessen", "Holanda", "GK", null, 11, 44, 74, 87, 18, 86);
        add(players, "Andriy Yarmolenko", "Ucrânia", "RW", "ST", 70, 66, 37, 90, 78, 86);
        add(players, "Yevhen Konoplyanka", "Ucrânia", "LW", "LM", 67, 69, 37, 88, 81, 86);
        add(players, "Dani Parejo", "Espanha", "CM", "CAM", 61, 76, 54, 77, 76, 86);
        add(players, "Charles Aránguiz", "Chile", "CM", "CDM", 61, 71, 65, 87, 71, 85);
        add(players, "Sven Bender", "Alemanha", "CDM", "CB", 46, 65, 72, 91, 61, 85);
        add(players, "André Ayew", "Gana", "LW", "CF", 69, 66, 41, 91, 77, 85);
        add(players, "Holger Badstuber", "Alemanha", "CB", "LB", 38, 67, 71, 86, 55, 84);
        add(players, "Matteo Darmian", "Itália", "RB", "LB", 47, 63, 69, 89, 67, 84);
        add(players, "Ki Sung-yueng", "Coreia do Sul", "CM", "CDM", 56, 74, 61, 84, 70, 84);
        add(players, "Eduardo Vargas", "Chile", "ST", "RW", 70, 62, 32, 88, 77, 84);
        add(players, "Domagoj Vida", "Croácia", "CB", "RB", 41, 57, 71, 94, 54, 84);
        add(players, "Enner Valencia", "Equador", "ST", "RW", 70, 58, 33, 95, 72, 83);
        add(players, "Sofiane Feghouli", "Argélia", "RW", "CAM", 64, 69, 44, 86, 78, 83);
        add(players, "Salomón Rondón", "Venezuela", "ST", null, 71, 55, 30, 95, 66, 83);
        add(players, "Ron-Robert Zieler", "Alemanha", "GK", null, 10, 40, 72, 86, 16, 83);
        add(players, "Andy Carroll", "Inglaterra", "ST", null, 72, 53, 31, 95, 60, 83);
        add(players, "Jozy Altidore", "EUA", "ST", null, 70, 55, 29, 95, 67, 82);
        add(players, "Eric Maxim Choupo-Moting", "Camarões", "ST", "LW", 69, 61, 32, 91, 74, 82);
        add(players, "Sandro", "Brasil", "CDM", "CM", 50, 63, 70, 91, 63, 82);
        add(players, "Daryl Janmaat", "Holanda", "RB", "RWB", 52, 64, 67, 89, 68, 82);
        add(players, "Fabian Delph", "Inglaterra", "CM", "LB", 57, 67, 61, 88, 70, 82);
        add(players, "Freddy Adu", "EUA", "CAM", "RW", 64, 67, 30, 79, 82, 82);
        add(players, "Nacer Chadli", "Bélgica", "LM", "CAM", 65, 66, 42, 87, 74, 81);
        add(players, "Siem de Jong", "Holanda", "CAM", "ST", 66, 69, 47, 81, 70, 81);
        add(players, "Yaroslav Rakitskiy", "Ucrânia", "CB", "LB", 42, 66, 69, 84, 56, 81);
        add(players, "Maxime Gonalons", "França", "CDM", "CB", 46, 66, 69, 86, 59, 80);
        add(players, "Nicolás Lodeiro", "Uruguai", "CAM", "CM", 61, 71, 44, 80, 76, 80);
        add(players, "Emiliano Insúa", "Argentina", "LB", "LWB", 49, 63, 66, 86, 66, 79);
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
