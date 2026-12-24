package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2018: jogadores nascidos em 2000. */
public final class DraftClass2018 {
    private DraftClass2018() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Erling Haaland", "Noruega", "ST", null, 86, 65, 32, 95, 83, 94);
        add(players, "Vinícius Júnior", "Brasil", "LW", null, 74, 74, 36, 86, 90, 91);
        add(players, "Vitinha", "Portugal", "CM", "CDM", 62, 80, 64, 85, 75, 90);
        add(players, "Phil Foden", "Inglaterra", "CAM", "RW", 72, 84, 37, 77, 92, 89);
        add(players, "Julián Álvarez", "Argentina", "CF", "ST", 77, 72, 33, 87, 87, 88);
        add(players, "Dominik Szoboszlai", "Hungria", "CM", "CAM", 63, 76, 67, 93, 77, 87);
        add(players, "Giorgi Mamardashvili", "Geórgia", "GK", null, 13, 41, 76, 89, 16, 87);
        add(players, "Marco Carnesecchi", "Itália", "GK", null, 13, 40, 75, 83, 20, 86);
        add(players, "Sandro Tonali", "Itália", "CDM", "CM", 52, 69, 72, 93, 62, 86);
        add(players, "Aurélien Tchouaméni", "França", "CDM", "CB", 50, 68, 72, 93, 63, 86);
        add(players, "Alphonso Davies", "Canadá", "LB", "LM", 56, 73, 76, 94, 77, 86);
        add(players, "Marc Guéhi", "Inglaterra", "CB", null, 39, 56, 73, 88, 49, 85);
        add(players, "Jadon Sancho", "Inglaterra", "LW", "RW", 72, 71, 36, 85, 90, 85);
        add(players, "Antoine Semenyo", "Gana", "RW", "LW", 60, 58, 30, 82, 71, 84);
        add(players, "Ferran Torres", "Espanha", "LW", "ST", 69, 65, 35, 88, 78, 84);
        add(players, "Morgan Gibbs-White", "Inglaterra", "CAM", "CM", 67, 75, 37, 68, 85, 84);
        add(players, "Pedro Neto", "Portugal", "RW", "LW", 66, 63, 33, 88, 79, 84);
        add(players, "Mohammed Kudus", "Gana", "RW", "CAM", 65, 67, 31, 78, 84, 84);
        add(players, "Dušan Vlahović", "Sérvia", "ST", null, 75, 57, 33, 92, 68, 84);
        add(players, "Dejan Kulusevski", "Suécia", "RW", "CAM", 69, 62, 35, 90, 81, 84);
        add(players, "Jonathan David", "Canadá", "ST", "CF", 73, 57, 29, 92, 69, 84);
        add(players, "Felix Nmecha", "Alemanha", "CM", "CAM", 58, 68, 60, 89, 68, 83);
        add(players, "Maxence Lacroix", "França", "CB", null, 34, 55, 68, 89, 52, 83);
        add(players, "Oihan Sancet", "Espanha", "CAM", "CF", 64, 72, 32, 70, 85, 83);
        add(players, "Orkun Kökçü", "Turquia", "CM", "CAM", 57, 81, 61, 82, 72, 83);
        add(players, "Moise Kean", "Itália", "ST", null, 74, 56, 30, 91, 69, 83);
        add(players, "Mohamed Simakan", "França", "CB", "RB", 36, 54, 68, 91, 48, 82);
        add(players, "Jonathan Burkardt", "Alemanha", "ST", null, 67, 50, 27, 89, 68, 82);
        add(players, "Iliman Ndiaye", "Senegal", "CAM", "LW", 63, 72, 32, 68, 82, 82);
        add(players, "Jeremie Frimpong", "Holanda", "RB", "RM", 48, 62, 68, 92, 62, 82);
        add(players, "Pierre Kalulu", "França", "CB", "RB", 34, 54, 65, 88, 51, 82);
        add(players, "Antony dos Santos", "Brasil", "RW", null, 65, 66, 29, 74, 82, 82);
        add(players, "Sven Botman", "Holanda", "CB", null, 37, 56, 70, 86, 47, 82);
        add(players, "Jakub Kiwior", "Polônia", "CB", "LB", 35, 50, 70, 83, 47, 81);
        add(players, "Kaishū Sano", "Japão", "CDM", "CM", 48, 61, 62, 85, 56, 81);
        add(players, "Mario Gila", "Espanha", "CB", null, 36, 48, 69, 83, 43, 81);
        add(players, "Jan Paul van Hecke", "Holanda", "CB", null, 34, 60, 68, 78, 48, 81);
        add(players, "Maximiliano Araújo", "Uruguai", "LB", "LM", 48, 61, 67, 86, 64, 81);
        add(players, "Andrea Cambiaso", "Itália", "LB", "RB", 46, 59, 64, 87, 65, 81);
        add(players, "Amine Gouiri", "Argélia", "ST", "LW", 73, 56, 26, 81, 73, 81);
        add(players, "Mikkel Damsgaard", "Dinamarca", "CAM", "LW", 61, 76, 37, 71, 81, 81);
        add(players, "Loïs Openda", "Bélgica", "ST", "CF", 68, 53, 27, 90, 66, 81);
        add(players, "Josip Stanišić", "Croácia", "RB", "CB", 50, 58, 71, 85, 60, 81);
        add(players, "Barış Alper Yılmaz", "Turquia", "RW", "ST", 61, 59, 33, 80, 70, 80);
        add(players, "Wesley Fofana", "França", "CB", null, 38, 56, 67, 90, 49, 80);
        add(players, "Georges Mikautadze", "Geórgia", "ST", null, 68, 56, 26, 77, 73, 80);
        add(players, "Igor Paixão", "Brasil", "LW", null, 64, 59, 30, 69, 78, 80);
        add(players, "Azzedine Ounahi", "Marrocos", "CM", "CAM", 58, 69, 53, 75, 73, 80);
        add(players, "Mohamed Amoura", "Argélia", "ST", "LW", 68, 50, 28, 84, 63, 80);
        add(players, "Sergiño Dest", "EUA", "RB", "LB", 49, 59, 69, 90, 63, 79);
        add(players, "Conor Gallagher", "Inglaterra", "CM", "CDM", 55, 67, 59, 89, 68, 79);
        add(players, "Callum Hudson-Odoi", "Inglaterra", "LW", "RW", 66, 64, 32, 73, 85, 79);
        add(players, "Giacomo Raspadori", "Itália", "CF", "ST", 69, 67, 26, 67, 85, 79);
        add(players, "Wilfried Singo", "Costa do Marfim", "CB", "RB", 34, 49, 69, 85, 51, 79);
        add(players, "Fábio Vieira", "Portugal", "CAM", "RW", 61, 72, 34, 66, 80, 79);
        add(players, "Arthur Theate", "Bélgica", "CB", "LB", 36, 47, 69, 82, 46, 79);
        add(players, "Richard Ríos", "Colômbia", "CM", "CDM", 56, 66, 57, 84, 65, 79);
        add(players, "Ethan Ampadu", "País de Gales", "CDM", "CB", 47, 70, 65, 78, 58, 79);
        add(players, "Emile Smith Rowe", "Inglaterra", "CAM", "LW", 63, 72, 36, 67, 82, 78);
        add(players, "Dan Ndoye", "Suíça", "RW", "LW", 60, 57, 30, 83, 71, 78);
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
