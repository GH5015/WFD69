package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2023: jogadores nascidos em 2005. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2023 {
    private DraftClass2023() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Désiré Doué", "França", "RW", "CAM", 78, 77, 33, 88, 93, 92);
        add(players, "Kenan Yıldız", "Turquia", "LW", "CAM", 72, 72, 35, 85, 90, 90);
        add(players, "Arda Güler", "Turquia", "CAM", "CM", 69, 91, 43, 85, 90, 90);
        add(players, "Kobbie Mainoo", "Inglaterra", "CM", "CDM", 62, 83, 64, 90, 78, 87);
        add(players, "Dean Huijsen", "Espanha", "CB", null, 39, 68, 74, 89, 55, 87);
        add(players, "Nico O'Reilly", "Inglaterra", "LB", "CM", 52, 63, 70, 94, 68, 86);
        add(players, "Leny Yoro", "França", "CB", null, 41, 60, 76, 94, 54, 86);
        add(players, "Mike Penders", "Bélgica", "GK", null, 11, 40, 77, 88, 17, 86);
        add(players, "Johan Manzambi", "Suíça", "CM", "CAM", 60, 73, 65, 93, 71, 85);
        add(players, "Ibrahim Maza", "Argélia", "CAM", "CM", 70, 77, 34, 73, 87, 85);
        add(players, "Guillaume Restes", "França", "GK", null, 13, 41, 78, 88, 16, 85);
        add(players, "Francesco Pio Esposito", "Itália", "ST", null, 73, 55, 31, 93, 70, 85);
        add(players, "Tom Bischof", "Alemanha", "CM", "CAM", 58, 79, 64, 81, 73, 84);
        add(players, "Antonio Nusa", "Noruega", "LW", "RW", 67, 65, 33, 77, 87, 84);
        add(players, "Can Uzun", "Turquia", "CAM", "CF", 67, 77, 35, 72, 87, 84);
        add(players, "Marco Palestra", "Itália", "RB", "RWB", 48, 60, 70, 93, 68, 84);
        add(players, "Mika Godts", "Bélgica", "LW", null, 67, 66, 29, 75, 82, 84);
        add(players, "Jérémy Jacquet", "França", "CB", null, 35, 54, 71, 89, 51, 84);
        add(players, "Mathys Tel", "França", "LW", "ST", 66, 61, 36, 90, 80, 83);
        add(players, "Matias Fernandez-Pardo", "Bélgica", "ST", "LW", 71, 50, 27, 90, 68, 83);
        add(players, "Malick Fofana", "Bélgica", "LW", "RW", 66, 67, 31, 77, 84, 83);
        add(players, "Álex Jiménez", "Espanha", "RB", "LB", 47, 60, 70, 91, 63, 82);
        add(players, "Afonso Moreira", "Portugal", "LW", "RW", 63, 58, 30, 85, 74, 82);
        add(players, "Jobe Bellingham", "Inglaterra", "CM", "CDM", 60, 70, 62, 91, 72, 82);
        add(players, "Jack Hinshelwood", "Inglaterra", "CDM", "RB", 47, 63, 68, 90, 61, 82);
        add(players, "Chemsdine Talbi", "Marrocos", "RW", "LW", 65, 62, 30, 75, 82, 82);
        add(players, "Carlos Espí", "Espanha", "ST", null, 69, 49, 28, 88, 63, 82);
        add(players, "Yarek Gasiorowski", "Espanha", "CB", "LB", 38, 53, 70, 87, 52, 82);
        add(players, "Mamadou Sarr", "Senegal", "CB", null, 35, 55, 71, 86, 48, 82);
        add(players, "Vitor Roque", "Brasil", "ST", null, 75, 55, 30, 93, 73, 82);
        add(players, "Ismaëlo Ganiou", "França", "CB", "CDM", 36, 51, 67, 86, 48, 81);
        add(players, "Jacobo Ramón", "Espanha", "CB", null, 36, 50, 71, 84, 49, 81);
        add(players, "Assane Diao", "Senegal", "LW", "RW", 64, 60, 35, 87, 79, 81);
        add(players, "Jesús Rodríguez", "Espanha", "LW", "RW", 65, 65, 31, 72, 79, 81);
        add(players, "Aleksandar Stanković", "Sérvia", "CDM", "CM", 48, 68, 66, 80, 62, 81);
        add(players, "Paul Wanner", "Áustria", "CAM", "CM", 66, 77, 35, 68, 85, 81);
        add(players, "Jean-Mattéo Bahoya", "França", "LW", null, 64, 62, 31, 84, 77, 81);
        add(players, "Arthur Vermeeren", "Bélgica", "CM", "CDM", 56, 80, 60, 84, 74, 81);
        add(players, "Jair Cunha", "Brasil", "CB", null, 36, 53, 69, 85, 49, 80);
        add(players, "Valentin Atangana", "França", "CDM", "CM", 48, 60, 65, 88, 59, 80);
        add(players, "Matthieu Epolo", "RD Congo", "GK", null, 13, 36, 71, 83, 19, 80);
        add(players, "Samir El Mourabet", "Marrocos", "CM", "CDM", 58, 68, 59, 84, 67, 80);
        add(players, "Dženan Pejčinović", "Alemanha", "ST", null, 68, 50, 29, 86, 62, 80);
        add(players, "Dário Essugo", "Portugal", "CDM", null, 49, 60, 72, 90, 55, 80);
        add(players, "El Chadaille Bitshiabu", "França", "CB", null, 36, 52, 72, 86, 45, 80);
        add(players, "Conrad Harder", "Dinamarca", "ST", null, 71, 52, 33, 85, 64, 80);
        add(players, "Saël Kumbedi", "França", "RB", null, 50, 59, 67, 93, 62, 79);
        add(players, "Arijon Ibrahimović", "Alemanha", "CAM", "LW", 63, 76, 32, 69, 82, 79);
        add(players, "Eliesse Ben Seghir", "Marrocos", "CAM", "LW", 66, 75, 36, 68, 83, 79);
        add(players, "Nathan Zézé", "França", "CB", null, 36, 54, 68, 84, 48, 79);
        add(players, "Joaquin Seys", "Bélgica", "LB", "RB", 49, 61, 64, 86, 63, 79);
        add(players, "Roony Bardghji", "Suécia", "RW", null, 63, 64, 27, 74, 81, 79);
        add(players, "Adam Daghim", "Dinamarca", "RW", "LW", 59, 61, 29, 72, 80, 79);
        add(players, "Davide Bartesaghi", "Itália", "LB", "CB", 49, 59, 66, 85, 64, 79);
        add(players, "Oscar Højlund", "Dinamarca", "CM", "CDM", 55, 67, 56, 86, 68, 78);
        add(players, "Semih Kılıçsoy", "Turquia", "ST", "CF", 70, 53, 26, 91, 64, 78);
        add(players, "Ezechiel Banzuzi", "Holanda", "CM", "CDM", 53, 68, 56, 88, 67, 78);
        add(players, "Milton Delgado", "Argentina", "CM", "CDM", 51, 74, 58, 76, 65, 78);
        add(players, "Alex Tóth", "Hungria", "CM", "CAM", 57, 66, 57, 85, 69, 78);
        add(players, "Joel Roca", "Espanha", "LW", "RW", 58, 61, 30, 71, 79, 78);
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
