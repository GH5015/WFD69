package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2021: jogadores nascidos em 2003. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2021 {
    private DraftClass2021() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Jude Bellingham", "Inglaterra", "CAM", "CM", 81, 90, 47, 94, 94, 93);
        add(players, "Jamal Musiala", "Alemanha", "CAM", "LW", 77, 89, 44, 84, 93, 91);
        add(players, "Florian Wirtz", "Alemanha", "CAM", "LW", 80, 87, 44, 82, 93, 91);
        add(players, "Rayan Cherki", "França", "CAM", "RW", 75, 83, 38, 78, 92, 89);
        add(players, "Fermín López", "Espanha", "CAM", "CM", 65, 75, 38, 82, 84, 87);
        add(players, "Pablo Barrios", "Espanha", "CM", "CDM", 56, 79, 63, 83, 75, 86);
        add(players, "Benjamin Šeško", "Eslovênia", "ST", null, 75, 56, 29, 92, 72, 85);
        add(players, "Xavi Simons", "Holanda", "CAM", "LW", 70, 81, 35, 75, 89, 85);
        add(players, "Robin Roefs", "Holanda", "GK", null, 9, 40, 74, 84, 18, 85);
        add(players, "Jonas Urbig", "Alemanha", "GK", null, 12, 39, 74, 84, 16, 85);
        add(players, "Alberto Moleiro", "Espanha", "CAM", "LW", 67, 75, 37, 72, 88, 84);
        add(players, "Alejandro Balde", "Espanha", "LB", "LWB", 53, 67, 73, 92, 71, 84);
        add(players, "Ousmane Diomande", "Costa do Marfim", "CB", null, 36, 55, 72, 90, 50, 84);
        add(players, "Álvaro Carreras", "Espanha", "LB", "CB", 53, 64, 68, 91, 66, 84);
        add(players, "Nathaniel Brown", "Alemanha", "LB", "LM", 50, 62, 66, 92, 67, 84);
        add(players, "Alex Scott", "Inglaterra", "CM", "CDM", 59, 79, 62, 83, 72, 84);
        add(players, "Levi Colwill", "Inglaterra", "CB", "LB", 33, 62, 74, 84, 54, 84);
        add(players, "Milos Kerkez", "Hungria", "LB", "LWB", 50, 61, 71, 92, 65, 83);
        add(players, "Marc Pubill", "Espanha", "RB", "CB", 46, 58, 70, 91, 63, 83);
        add(players, "Matías Soulé", "Argentina", "RW", "CAM", 66, 64, 30, 74, 81, 83);
        add(players, "Giorgio Scalvini", "Itália", "CB", "CDM", 41, 56, 75, 88, 49, 83);
        add(players, "Mikel Jauregizar", "Espanha", "CM", "CDM", 57, 72, 60, 88, 68, 83);
        add(players, "Petar Sučić", "Croácia", "CM", "CAM", 54, 79, 59, 83, 70, 83);
        add(players, "Rasmus Højlund", "Dinamarca", "ST", null, 73, 51, 29, 89, 70, 83);
        add(players, "Wesley França", "Brasil", "RB", "RWB", 45, 59, 65, 91, 64, 82);
        add(players, "Martin Baturina", "Croácia", "CAM", "CM", 66, 73, 35, 69, 85, 82);
        add(players, "Malo Gusto", "França", "RB", "RWB", 49, 59, 69, 92, 66, 82);
        add(players, "Conor Bradley", "Irlanda do Norte", "RB", "RWB", 49, 61, 68, 92, 64, 82);
        add(players, "Giannis Konstantelias", "Grécia", "CAM", "LW", 64, 73, 35, 71, 86, 82);
        add(players, "Víctor Muñoz", "Espanha", "RW", "LW", 63, 57, 33, 82, 75, 82);
        add(players, "Lucas Beraldo", "Brasil", "CB", "CDM", 33, 61, 71, 79, 51, 81);
        add(players, "Yasin Ayari", "Suécia", "CM", "CDM", 58, 67, 61, 90, 69, 81);
        add(players, "Yoan Bonny", "Costa do Marfim", "ST", "CF", 68, 50, 32, 87, 64, 81);
        add(players, "Jhon Durán", "Colômbia", "ST", null, 72, 53, 27, 91, 65, 81);
        add(players, "Marcos Leonardo", "Brasil", "ST", null, 73, 53, 30, 89, 68, 81);
        add(players, "Zeno Debast", "Bélgica", "CB", "CDM", 36, 62, 70, 82, 52, 81);
        add(players, "Hákon Arnar Haraldsson", "Islândia", "CAM", "CM", 65, 72, 40, 81, 76, 81);
        add(players, "Raúl Asencio", "Espanha", "CB", "RB", 35, 50, 67, 86, 49, 81);
        add(players, "Renato Veiga", "Portugal", "CB", "LB", 34, 63, 69, 78, 51, 81);
        add(players, "Diego Gómez", "Paraguai", "CM", "RM", 57, 70, 61, 90, 70, 81);
        add(players, "Máximo Perrone", "Argentina", "CDM", "CM", 48, 68, 66, 80, 64, 81);
        add(players, "Alberto Costa", "Portugal", "RB", "LB", 48, 58, 67, 90, 60, 81);
        add(players, "Ricardo Pepi", "EUA", "ST", null, 72, 51, 33, 88, 62, 81);
        add(players, "Youri Baas", "Holanda", "CB", "LB", 32, 61, 71, 77, 49, 81);
        add(players, "Marc Casadó", "Espanha", "CDM", "CM", 44, 69, 67, 79, 61, 81);
        add(players, "Ilaix Moriba", "Guiné", "CM", "CDM", 60, 70, 63, 91, 69, 80);
        add(players, "Emanuel Emegha", "Holanda", "ST", null, 68, 48, 26, 88, 67, 80);
        add(players, "Carney Chukwuemeka", "Áustria", "CAM", "CM", 64, 73, 41, 79, 77, 80);
        add(players, "António Silva", "Portugal", "CB", null, 37, 54, 72, 90, 50, 80);
        add(players, "Javi Guerra", "Espanha", "CM", "CDM", 59, 69, 58, 88, 68, 80);
        add(players, "Ismaël Doukouré", "França", "CB", "CDM", 34, 54, 67, 86, 50, 80);
        add(players, "Antonín Kinský", "Tchéquia", "GK", null, 9, 38, 69, 81, 17, 80);
        add(players, "Jarell Quansah", "Inglaterra", "CB", "RB", 33, 49, 67, 86, 46, 80);
        add(players, "Leopold Querfeld", "Áustria", "CB", null, 38, 52, 69, 82, 45, 80);
        add(players, "Igor Matanović", "Croácia", "ST", null, 70, 49, 30, 84, 59, 80);
        add(players, "Harvey Elliott", "Inglaterra", "CAM", "RW", 66, 75, 34, 73, 86, 80);
        add(players, "Štěpán Chaloupek", "Tchéquia", "CB", null, 33, 49, 68, 81, 44, 79);
        add(players, "Fabio Miretti", "Itália", "CM", "CAM", 54, 76, 58, 77, 70, 78);
        add(players, "Musab Al-Juwayr", "Arábia Saudita", "CM", "CAM", 53, 73, 56, 75, 67, 78);
        add(players, "Wilfried Gnonto", "Itália", "LW", "ST", 60, 59, 31, 85, 76, 77);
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
