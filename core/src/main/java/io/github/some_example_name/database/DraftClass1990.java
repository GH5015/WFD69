package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1990, sem repetir Daniel Borimirov (1988). */
public final class DraftClass1990 {
    private DraftClass1990() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Zinedine Zidane", "França", "CAM", "CM", 71, 83, 42, 78, 89, 96);
        add(players, "Rivaldo", "Brasil", "CAM", "CF", 76, 78, 31, 82, 88, 93);
        add(players, "Luís Figo", "Portugal", "RW", "CAM", 71, 79, 36, 83, 87, 92);
        add(players, "Pavel Nedvěd", "Tchecoslováquia", "LM", "CM", 67, 76, 58, 90, 80, 91);
        add(players, "Lilian Thuram", "França", "RB", "CB", 44, 63, 79, 91, 62, 90);
        add(players, "Rui Costa", "Portugal", "CAM", "CM", 65, 82, 40, 74, 85, 89);
        add(players, "Jaap Stam", "Holanda", "CB", null, 34, 58, 79, 94, 51, 89);
        add(players, "Roberto Abbondanzieri", "Argentina", "GK", null, 11, 38, 77, 85, 18, 83);
        add(players, "Karel Poborský", "Tchecoslováquia", "RW", "RM", 67, 70, 38, 84, 83, 84);
        add(players, "Steve McManaman", "Inglaterra", "RW", "CAM", 67, 74, 38, 84, 85, 86);
        add(players, "Christian Ziege", "Alemanha", "LB", "LM", 53, 68, 71, 85, 69, 83);
        add(players, "Mauricio Pochettino", "Argentina", "CB", null, 35, 59, 72, 86, 52, 82);
        add(players, "Giuseppe Favalli", "Itália", "LB", "CB", 41, 60, 69, 81, 58, 82);
        add(players, "Christophe Dugarry", "França", "ST", "LW", 67, 61, 29, 79, 73, 81);
        add(players, "Darren Anderton", "Inglaterra", "RM", "CM", 61, 69, 46, 82, 75, 83);
        add(players, "Giovanni", "Brasil", "CAM", "CF", 68, 76, 33, 76, 81, 84);
        add(players, "Giovane Élber", "Brasil", "ST", "CF", 74, 59, 29, 86, 73, 86);
        add(players, "Haim Revivo", "Israel", "CAM", "LM", 62, 71, 35, 73, 78, 81);
        add(players, "Ugo Ehiogu", "Inglaterra", "CB", null, 35, 57, 72, 88, 49, 82);
        add(players, "Markus Babbel", "Alemanha", "RB", "CB", 42, 60, 70, 85, 58, 83);
        add(players, "Darío Silva", "Uruguai", "ST", "RW", 70, 55, 28, 87, 70, 81);
        add(players, "Mário Stanić", "Iugoslávia", "RM", "CM", 59, 66, 52, 83, 69, 80);
        add(players, "Eyal Berkovic", "Israel", "CAM", "CM", 57, 73, 37, 68, 74, 80);
        add(players, "Peter Møller", "Dinamarca", "ST", null, 66, 50, 27, 79, 61, 77);
        add(players, "Ebbe Sand", "Dinamarca", "ST", null, 72, 53, 28, 86, 65, 83);
        add(players, "Jimmy Floyd Hasselbaink", "Holanda", "ST", null, 75, 55, 28, 91, 68, 86);
        add(players, "Nuno Capucho", "Portugal", "RW", "RM", 61, 66, 38, 79, 73, 80);
        add(players, "Daniel Prodan", "Romênia", "CB", null, 31, 52, 66, 81, 45, 75);
        add(players, "Péter Lipcsei", "Hungria", "CM", "CAM", 51, 62, 46, 70, 62, 72);
        add(players, "Andriy Husin", "URSS", "CDM", "CM", 49, 62, 61, 80, 59, 75);
        add(players, "Marcus Hahnemann", "EUA", "GK", null, 10, 36, 70, 82, 16, 77);
        add(players, "Radosław Majdan", "Polônia", "GK", null, 10, 33, 66, 76, 15, 73);
        add(players, "João Carlos dos Santos", "Brasil", "CB", null, 33, 55, 66, 79, 49, 76);
        add(players, "Goran Vlaović", "Iugoslávia", "ST", null, 67, 51, 26, 78, 64, 79);
        add(players, "Esteban Valencia", "Chile", "CAM", "CM", 54, 64, 37, 69, 68, 73);
        add(players, "Ezra Hendrickson", "São Vicente e Granadinas", "RB", "CB", 34, 48, 56, 69, 48, 66);
        add(players, "Alen Peternac", "Iugoslávia", "ST", null, 64, 48, 25, 75, 61, 75);
        add(players, "Wilmer Velásquez", "Honduras", "ST", null, 60, 45, 23, 72, 58, 70);
        add(players, "Richard Sosa", "Uruguai", "CB", null, 34, 52, 61, 73, 48, 71);
        add(players, "Jean-Paul van Gastel", "Holanda", "CM", "CDM", 50, 63, 57, 76, 59, 77);
        add(players, "Darren Ferguson", "Escócia", "CM", null, 48, 58, 43, 67, 58, 71);
        add(players, "Gurban Gurbanov", "URSS", "ST", null, 59, 46, 23, 70, 56, 69);
        add(players, "Lê Huỳnh Đức", "Vietnã", "ST", null, 57, 44, 22, 70, 54, 67);
        add(players, "Manuel Martínez", "México", "CM", null, 45, 55, 45, 66, 55, 68);
        add(players, "Derlis Gómez", "Paraguai", "GK", null, 10, 33, 64, 74, 15, 71);
        add(players, "Eduardo Pereira", "Timor-Leste", "CB", null, 31, 49, 57, 70, 45, 67);
        add(players, "Ruben Bagger", "Dinamarca", "ST", null, 59, 45, 23, 71, 55, 71);
        add(players, "Yuri Drozdov", "URSS", "CM", "CDM", 46, 59, 53, 71, 56, 73);
        add(players, "Losseni Konaté", "Costa do Marfim", "GK", null, 9, 30, 60, 70, 14, 67);
        add(players, "Mariano Bombarda", "Argentina", "ST", null, 58, 44, 23, 70, 55, 70);
        add(players, "Christophe Revault", "França", "GK", null, 10, 35, 67, 77, 16, 74);
        add(players, "Abel Xavier", "Portugal", "RB", "CB", 45, 60, 66, 82, 61, 80);
        add(players, "Marc Hottiger", "Suíça", "RB", "CB", 41, 57, 65, 79, 57, 78);
        add(players, "Marco Osio", "Itália", "CM", "CAM", 53, 62, 44, 71, 63, 74);
        add(players, "Alfred Schreuder", "Holanda", "CM", "CDM", 42, 55, 52, 69, 52, 70);
        add(players, "Joseph Oosting", "Holanda", "CM", null, 43, 54, 44, 65, 53, 65);
        add(players, "Christos Kiourkos", "Grécia", "CB", null, 32, 49, 58, 70, 45, 68);
        add(players, "Gytis Padimanskas", "URSS", "GK", null, 9, 29, 56, 67, 13, 66);
        add(players, "Roberto Baldassari", "Suíça", "CB", null, 31, 48, 57, 69, 44, 67);
        add(players, "Daniel Amokachi", "Nigéria", "ST", "CF", 72, 55, 29, 88, 70, 81);
        return players;
    }

    private static void add(List<Player> players, String name, String nationality, String primary,
                            String secondary, int attack, int passing, int defense, int physical,
                            int dribbling, int potential) {
        Map<String, Integer> attributes = new HashMap<>();
        attributes.put("ataque", attack); attributes.put("passe", passing);
        attributes.put("defesa", defense); attributes.put("fisico", physical);
        attributes.put("drible", dribbling);
        double salary = 8_000d + Math.max(0, potential - 78) * 800d;
        players.add(new Player(name, nationality, Position.valueOf(primary),
            secondary == null ? null : Position.valueOf(secondary), 18,
            new TechnicalAttributes(attributes), potential, salary));
    }
}

