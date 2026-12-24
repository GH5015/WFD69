package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2007: nascidos em 1989. */
public final class DraftClass2007 {
    private DraftClass2007() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Gareth Bale", "País de Gales", "LW", "LB", 74, 73, 56, 95, 84, 90);
        add(players, "Alexandre Pato", "Brasil", "ST", "CF", 79, 63, 26, 89, 85, 84);
        add(players, "Thomas Müller", "Alemanha", "CF", "CAM", 71, 68, 36, 83, 70, 88);
        add(players, "Marco Reus", "Alemanha", "CAM", "LW", 70, 72, 35, 84, 81, 90);
        add(players, "Pierre-Emerick Aubameyang", "Gabão", "ST", "LW", 73, 58, 27, 93, 75, 88);
        add(players, "Henrikh Mkhitaryan", "Armênia", "CAM", "RW", 64, 71, 44, 80, 76, 85);
        add(players, "Jordi Alba", "Espanha", "LB", "LM", 54, 68, 64, 88, 74, 87);
        add(players, "César Azpilicueta", "Espanha", "RB", "CB", 43, 63, 71, 86, 62, 86);
        add(players, "Toby Alderweireld", "Bélgica", "CB", "RB", 40, 67, 75, 87, 56, 87);
        add(players, "Javier Pastore", "Argentina", "CAM", "CM", 63, 75, 35, 75, 82, 85);
        add(players, "Ivan Perišić", "Croácia", "LW", "LM", 67, 66, 44, 91, 76, 86);
        add(players, "Axel Witsel", "Bélgica", "CM", "CDM", 56, 70, 63, 85, 70, 84);
        add(players, "Paulo Henrique Ganso", "Brasil", "CAM", "CM", 58, 73, 33, 68, 75, 82);
        add(players, "Stevan Jovetić", "Montenegro", "CF", "CAM", 67, 65, 29, 75, 76, 82);
        add(players, "Theo Walcott", "Inglaterra", "RW", "ST", 71, 64, 32, 95, 81, 82);
        add(players, "Carlos Vela", "México", "RW", "CF", 68, 65, 29, 80, 80, 83);
        add(players, "Shinji Kagawa", "Japão", "CAM", "LM", 63, 70, 40, 77, 76, 84);
        add(players, "Simon Kjær", "Dinamarca", "CB", null, 37, 61, 72, 87, 53, 84);
        add(players, "Daniel Sturridge", "Inglaterra", "ST", "RW", 70, 56, 26, 85, 75, 83);
        add(players, "Marko Arnautović", "Áustria", "ST", "LW", 68, 62, 30, 87, 75, 82);
        add(players, "Idrissa Gueye", "Senegal", "CDM", "CM", 49, 65, 70, 89, 65, 85);
        add(players, "Sergio Asenjo", "Espanha", "GK", null, 11, 38, 73, 85, 16, 84);
        add(players, "Lars Bender", "Alemanha", "CDM", "RB", 51, 65, 69, 88, 64, 83);
        add(players, "Morgan Schneiderlin", "França", "CDM", "CM", 48, 66, 67, 85, 62, 82);
        add(players, "Chris Smalling", "Inglaterra", "CB", "RB", 36, 55, 71, 91, 52, 84);
        add(players, "Gylfi Sigurðsson", "Islândia", "CAM", "CM", 64, 71, 43, 78, 69, 82);
        add(players, "Moussa Sissoko", "França", "CM", "RM", 56, 62, 59, 89, 66, 82);
        add(players, "Giovani dos Santos", "México", "CAM", "RW", 62, 66, 32, 76, 78, 81);
        add(players, "Marko Marin", "Alemanha", "LW", "CAM", 61, 64, 30, 73, 78, 79);
        add(players, "Éverton Ribeiro", "Brasil", "CAM", "RW", 60, 69, 39, 74, 76, 82);
        add(players, "Dejan Lovren", "Croácia", "CB", null, 36, 57, 70, 88, 51, 82);
        add(players, "Jasper Cillessen", "Holanda", "GK", null, 11, 42, 71, 83, 17, 83);
        add(players, "Andriy Yarmolenko", "Ucrânia", "RW", "ST", 67, 63, 36, 86, 75, 82);
        add(players, "Yevhen Konoplyanka", "Ucrânia", "LW", "LM", 64, 66, 36, 84, 78, 82);
        add(players, "Dani Parejo", "Espanha", "CM", "CAM", 60, 75, 53, 76, 75, 86);
        add(players, "Charles Aránguiz", "Chile", "CM", "CDM", 58, 68, 62, 83, 68, 82);
        add(players, "Sven Bender", "Alemanha", "CDM", "CB", 44, 62, 69, 87, 58, 82);
        add(players, "André Ayew", "Gana", "LW", "CF", 65, 62, 39, 86, 73, 80);
        add(players, "Holger Badstuber", "Alemanha", "CB", "LB", 36, 63, 67, 81, 52, 80);
        add(players, "Matteo Darmian", "Itália", "RB", "LB", 45, 60, 66, 85, 64, 82);
        add(players, "Ki Sung-yueng", "Coreia do Sul", "CM", "CDM", 50, 66, 55, 75, 63, 78);
        add(players, "Eduardo Vargas", "Chile", "ST", "RW", 65, 58, 30, 82, 72, 79);
        add(players, "Domagoj Vida", "Croácia", "CB", "RB", 38, 53, 66, 88, 50, 79);
        add(players, "Enner Valencia", "Equador", "ST", "RW", 58, 48, 28, 79, 60, 80);
        add(players, "Sofiane Feghouli", "Argélia", "RW", "CAM", 61, 66, 42, 82, 75, 81);
        add(players, "Salomón Rondón", "Venezuela", "ST", null, 67, 52, 28, 90, 62, 80);
        add(players, "Ron-Robert Zieler", "Alemanha", "GK", null, 9, 38, 68, 81, 15, 80);
        add(players, "Andy Carroll", "Inglaterra", "ST", null, 67, 49, 29, 88, 56, 78);
        add(players, "Jozy Altidore", "EUA", "ST", null, 62, 49, 26, 84, 60, 74);
        add(players, "Eric Maxim Choupo-Moting", "Camarões", "ST", "LW", 66, 58, 31, 87, 71, 80);
        add(players, "Sandro", "Brasil", "CDM", "CM", 47, 59, 66, 86, 59, 79);
        add(players, "Daryl Janmaat", "Holanda", "RB", "RWB", 49, 60, 63, 84, 64, 80);
        add(players, "Fabian Delph", "Inglaterra", "CM", "LB", 53, 62, 57, 82, 65, 79);
        add(players, "Freddy Adu", "EUA", "CAM", "RW", 52, 54, 24, 64, 66, 69);
        add(players, "Nacer Chadli", "Bélgica", "LM", "CAM", 61, 62, 40, 82, 70, 80);
        add(players, "Siem de Jong", "Holanda", "CAM", "ST", 60, 63, 43, 74, 64, 78);
        add(players, "Yaroslav Rakitskiy", "Ucrânia", "CB", "LB", 40, 63, 66, 80, 54, 80);
        add(players, "Maxime Gonalons", "França", "CDM", "CB", 44, 63, 66, 82, 56, 80);
        add(players, "Nicolás Lodeiro", "Uruguai", "CAM", "CM", 57, 67, 41, 75, 72, 79);
        add(players, "Emiliano Insúa", "Argentina", "LB", "LWB", 46, 59, 62, 81, 62, 78);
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
