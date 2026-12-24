package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2013: jogadores nascidos em 1995. */
public final class DraftClass2013 {
    private DraftClass2013() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Joshua Kimmich", "Alemanha", "CDM", "RB", 52, 76, 73, 87, 68, 90);
        add(players, "Mike Maignan", "França", "GK", null, 11, 37, 75, 85, 20, 88);
        add(players, "David Raya", "Espanha", "GK", null, 13, 38, 70, 82, 18, 87);
        add(players, "Sergej Milinković-Savić", "Sérvia", "CM", "CAM", 64, 74, 67, 92, 70, 87);
        add(players, "Leon Goretzka", "Alemanha", "CM", "CDM", 65, 78, 66, 95, 77, 87);
        add(players, "Alejandro Grimaldo", "Espanha", "LB", "LWB", 48, 74, 69, 84, 69, 86);
        add(players, "Marcos Llorente", "Espanha", "RB", "CM", 51, 63, 73, 92, 64, 86);
        add(players, "Serge Gnabry", "Alemanha", "RW", "LW", 67, 62, 34, 90, 83, 86);
        add(players, "Milan Škriniar", "Eslováquia", "CB", null, 39, 56, 73, 88, 50, 86);
        add(players, "Adrien Rabiot", "França", "CM", "CDM", 65, 74, 65, 94, 75, 85);
        add(players, "Manuel Akanji", "Suíça", "CB", "RB", 34, 55, 70, 86, 52, 85);
        add(players, "Jack Grealish", "Inglaterra", "LW", "CAM", 67, 63, 29, 76, 86, 85);
        add(players, "José María Giménez", "Uruguai", "CB", null, 38, 60, 78, 91, 51, 85);
        add(players, "João Palhinha", "Portugal", "CDM", null, 48, 60, 68, 84, 52, 85);
        add(players, "Niklas Süle", "Alemanha", "CB", "RB", 39, 59, 75, 89, 51, 85);
        add(players, "Ollie Watkins", "Inglaterra", "ST", null, 65, 45, 25, 85, 63, 84);
        add(players, "André-Frank Zambo Anguissa", "Camarões", "CM", "CDM", 60, 69, 61, 92, 72, 84);
        add(players, "Alessio Romagnoli", "Itália", "CB", null, 37, 55, 76, 90, 52, 84);
        add(players, "Álex Remiro", "Espanha", "GK", null, 10, 36, 73, 83, 17, 84);
        add(players, "Nathan Aké", "Holanda", "CB", "LB", 34, 63, 73, 84, 53, 84);
        add(players, "José Luis Gayà", "Espanha", "LB", "LWB", 53, 64, 72, 91, 70, 84);
        add(players, "Anthony Martial", "França", "ST", "LW", 80, 58, 33, 93, 73, 84);
        add(players, "Alexander Sørloth", "Noruega", "ST", null, 69, 51, 30, 86, 63, 83);
        add(players, "Mattia Zaccagni", "Itália", "LW", "RW", 60, 58, 27, 71, 79, 83);
        add(players, "Ferland Mendy", "França", "LB", null, 46, 58, 66, 88, 62, 83);
        add(players, "Pierre-Emile Højbjerg", "Dinamarca", "CDM", "CM", 46, 71, 68, 81, 65, 83);
        add(players, "Luke Shaw", "Inglaterra", "LB", "CB", 52, 65, 74, 93, 69, 83);
        add(players, "Ángel Correa", "Argentina", "CF", "RW", 74, 70, 28, 74, 86, 83);
        add(players, "André Silva", "Portugal", "ST", null, 72, 53, 34, 91, 64, 83);
        add(players, "Thomas Lemar", "França", "LW", "CM", 65, 66, 31, 75, 83, 83);
        add(players, "Bryan Cristante", "Itália", "CDM", "CB", 50, 61, 73, 87, 55, 82);
        add(players, "Mario Hermoso", "Espanha", "CB", "LB", 35, 52, 69, 84, 44, 82);
        add(players, "Fredrik Aursnes", "Noruega", "CM", "RB", 55, 67, 59, 85, 66, 82);
        add(players, "Nicolas Pépé", "Costa do Marfim", "RW", "LW", 62, 61, 29, 69, 77, 82);
        add(players, "Otávio", "Portugal", "CAM", "RM", 63, 71, 39, 80, 76, 82);
        add(players, "Mario Pašalić", "Croácia", "CM", "CAM", 59, 70, 57, 88, 67, 82);
        add(players, "Julian Weigl", "Alemanha", "CDM", "CB", 50, 72, 71, 81, 65, 82);
        add(players, "Dominik Livaković", "Croácia", "GK", null, 13, 38, 71, 80, 19, 82);
        add(players, "Raphael Veiga", "Brasil", "CAM", "CM", 63, 72, 34, 65, 83, 82);
        add(players, "Mauro Arambarri", "Uruguai", "CM", "CDM", 56, 69, 63, 87, 66, 81);
        add(players, "Yeray Álvarez", "Espanha", "CB", null, 36, 52, 70, 81, 45, 81);
        add(players, "Gelson Martins", "Portugal", "RW", "LW", 63, 60, 34, 85, 78, 81);
        add(players, "Héctor Bellerín", "Espanha", "RB", "RWB", 49, 62, 75, 93, 69, 81);
        add(players, "Tim Kleindienst", "Alemanha", "ST", null, 64, 45, 26, 79, 53, 80);
        add(players, "Ramy Bensebaini", "Argélia", "LB", "CB", 48, 59, 65, 86, 63, 80);
        add(players, "Hidemasa Morita", "Japão", "CM", "CDM", 50, 72, 54, 73, 65, 80);
        add(players, "Marvin Schwäbe", "Alemanha", "GK", null, 11, 34, 69, 80, 17, 80);
        add(players, "Aleksey Miranchuk", "Rússia", "CAM", "RW", 63, 75, 35, 69, 82, 80);
        add(players, "Nahitan Nández", "Uruguai", "CM", "RB", 58, 66, 62, 90, 70, 80);
        add(players, "Ellyes Skhiri", "Tunísia", "CDM", "CM", 45, 58, 65, 86, 56, 80);
        add(players, "Predrag Rajković", "Sérvia", "GK", null, 10, 42, 72, 86, 16, 80);
        add(players, "Kenny Tete", "Holanda", "RB", null, 47, 58, 64, 90, 62, 79);
        add(players, "Giovanni Simeone", "Argentina", "ST", null, 70, 52, 25, 85, 64, 79);
        add(players, "Saïd Benrahma", "Argélia", "LW", "CAM", 59, 61, 29, 71, 78, 79);
        add(players, "Moses Simon", "Nigéria", "LW", "RW", 60, 59, 32, 81, 71, 79);
        add(players, "Thomas Strakosha", "Albânia", "GK", null, 11, 35, 72, 78, 15, 79);
        add(players, "Daniel Podence", "Portugal", "LW", "RW", 61, 63, 27, 71, 76, 79);
        add(players, "Hany Mukhtar", "Alemanha", "CAM", "CF", 62, 69, 32, 68, 79, 79);
        add(players, "Eldor Shomurodov", "Uzbequistão", "ST", "LW", 66, 47, 27, 84, 60, 77);
        add(players, "Carlos Vinícius", "Brasil", "ST", null, 64, 46, 29, 80, 59, 77);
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
