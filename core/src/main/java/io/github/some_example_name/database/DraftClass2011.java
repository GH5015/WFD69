package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2011: jogadores nascidos em 1993. */
public final class DraftClass2011 {
    private DraftClass2011() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Harry Kane", "Inglaterra", "ST", "CF", 76, 57, 32, 94, 70, 92);
        add(players, "Jan Oblak", "Eslovênia", "GK", null, 14, 40, 81, 89, 17, 91);
        add(players, "Paulo Dybala", "Argentina", "CF", "CAM", 81, 79, 30, 77, 92, 89);
        add(players, "Ederson", "Brasil", "GK", null, 11, 39, 79, 87, 18, 89);
        add(players, "Raphaël Varane", "França", "CB", null, 39, 64, 82, 95, 59, 88);
        add(players, "Antonio Rüdiger", "Alemanha", "CB", null, 36, 57, 73, 93, 55, 88);
        add(players, "Romelu Lukaku", "Bélgica", "ST", null, 85, 60, 35, 94, 77, 88);
        add(players, "Paul Pogba", "França", "CM", "CDM", 68, 78, 72, 94, 81, 88);
        add(players, "Fabinho", "Brasil", "CDM", "CB", 50, 66, 73, 92, 61, 87);
        add(players, "Mauro Icardi", "Argentina", "ST", null, 76, 57, 34, 90, 69, 86);
        add(players, "Nabil Fekir", "França", "CAM", "CF", 67, 75, 34, 68, 83, 85);
        add(players, "Thomas Partey", "Gana", "CDM", "CM", 51, 60, 72, 89, 56, 85);
        add(players, "Yannick Carrasco", "Bélgica", "LW", "LM", 66, 69, 32, 77, 83, 84);
        add(players, "Giovanni Di Lorenzo", "Itália", "RB", "CB", 44, 54, 64, 85, 57, 84);
        add(players, "Lucas Digne", "França", "LB", "LWB", 47, 73, 72, 84, 67, 84);
        add(players, "Florian Thauvin", "França", "RW", "CAM", 66, 65, 33, 79, 84, 84);
        add(players, "Raphaël Guerreiro", "Portugal", "LB", "CM", 50, 71, 68, 84, 69, 84);
        add(players, "Harry Maguire", "Inglaterra", "CB", null, 36, 54, 71, 83, 45, 83);
        add(players, "Julian Draxler", "Alemanha", "LW", "CAM", 69, 65, 30, 81, 89, 83);
        add(players, "Ricardo Pereira", "Portugal", "RB", "RWB", 46, 60, 70, 92, 62, 83);
        add(players, "Leonardo Spinazzola", "Itália", "LB", "LM", 49, 60, 66, 88, 63, 82);
        add(players, "Matteo Politano", "Itália", "RW", "RM", 61, 62, 29, 73, 81, 82);
        add(players, "Ayoze Pérez", "Espanha", "ST", "LW", 70, 57, 24, 79, 70, 82);
        add(players, "Rafa Silva", "Portugal", "CAM", "LW", 65, 68, 40, 80, 77, 82);
        add(players, "David Soria", "Espanha", "GK", null, 12, 36, 71, 83, 15, 82);
        add(players, "Felipe Anderson", "Brasil", "RW", "LW", 67, 66, 30, 75, 85, 82);
        add(players, "Fred", "Brasil", "CM", "CDM", 56, 72, 63, 92, 71, 82);
        add(players, "Nélson Semedo", "Portugal", "RB", "RWB", 48, 55, 64, 89, 62, 82);
        add(players, "Diego Carlos", "Brasil", "CB", null, 36, 50, 66, 83, 43, 82);
        add(players, "José Sá", "Portugal", "GK", null, 9, 37, 70, 84, 16, 82);
        add(players, "Walter Benítez", "Argentina", "GK", null, 10, 40, 70, 81, 16, 82);
        add(players, "Davy Klaassen", "Holanda", "CM", "CAM", 57, 76, 59, 77, 71, 81);
        add(players, "Borja Iglesias", "Espanha", "ST", null, 66, 50, 29, 83, 58, 81);
        add(players, "Ayoub El Kaabi", "Marrocos", "ST", null, 63, 46, 28, 76, 53, 81);
        add(players, "Berat Djimsiti", "Albânia", "CB", null, 38, 50, 69, 81, 46, 81);
        add(players, "Geoffrey Kondogbia", "República Centro-Africana", "CDM", "CM", 52, 65, 74, 89, 58, 81);
        add(players, "Alphonse Areola", "França", "GK", null, 9, 39, 73, 84, 16, 81);
        add(players, "Wataru Endō", "Japão", "CDM", "CB", 45, 57, 67, 84, 54, 81);
        add(players, "Thorgan Hazard", "Bélgica", "LW", "CAM", 63, 64, 29, 76, 79, 81);
        add(players, "Diego Llorente", "Espanha", "CB", null, 35, 62, 68, 80, 52, 81);
        add(players, "Alassane Pléa", "França", "ST", "LW", 68, 50, 25, 89, 65, 81);
        add(players, "Juan Fernando Quintero", "Colômbia", "CAM", "CM", 60, 79, 40, 74, 79, 80);
        add(players, "Mario Lemina", "Gabão", "CDM", "CM", 46, 62, 66, 83, 54, 80);
        add(players, "Tyrone Mings", "Inglaterra", "CB", "LB", 35, 45, 62, 78, 40, 80);
        add(players, "Junya Itō", "Japão", "RW", "RM", 58, 54, 28, 79, 68, 80);
        add(players, "Michael Keane", "Inglaterra", "CB", null, 34, 47, 69, 83, 47, 80);
        add(players, "Manuel Lazzari", "Itália", "RB", "RM", 45, 54, 61, 82, 60, 80);
        add(players, "Christian Günter", "Alemanha", "LB", "LWB", 46, 57, 65, 86, 62, 80);
        add(players, "Manuel Lanzini", "Argentina", "CAM", "LW", 63, 72, 35, 68, 85, 80);
        add(players, "Álex Moreno", "Espanha", "LB", "LM", 45, 55, 63, 82, 63, 79);
        add(players, "Rodrigo Caio", "Brasil", "CB", "CDM", 38, 54, 69, 83, 47, 78);
        add(players, "Tomáš Holeš", "Tchéquia", "CB", "CDM", 33, 45, 66, 79, 43, 78);
        add(players, "Nicolae Stanciu", "Romênia", "CAM", "CM", 60, 70, 33, 63, 82, 78);
        add(players, "Jesé", "Espanha", "LW", "ST", 65, 63, 31, 76, 84, 77);
        add(players, "Mikael Ishak", "Suécia", "ST", null, 66, 48, 28, 83, 61, 77);
        add(players, "Oğuzhan Özyakup", "Turquia", "CAM", "CM", 59, 74, 38, 70, 78, 77);
        add(players, "Ibrahim Amadou", "França", "CDM", "CB", 45, 55, 66, 80, 54, 76);
        add(players, "Eder Álvarez Balanta", "Colômbia", "CB", "CDM", 37, 54, 69, 83, 47, 76);
        add(players, "Arthur Masuaku", "RD Congo", "LB", "LWB", 47, 55, 64, 82, 58, 76);
        add(players, "Danny da Costa", "Alemanha", "RB", "CB", 44, 55, 63, 85, 58, 76);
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
