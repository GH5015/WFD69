package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1987. */
public final class DraftClass1987 {
    private DraftClass1987() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Dennis Bergkamp", "Holanda", "CF", "CAM", 77, 80, 30, 77, 89, 92);
        add(players, "Gabriel Batistuta", "Argentina", "ST", null, 79, 58, 29, 89, 73, 91);
        add(players, "Fernando Redondo", "Argentina", "CDM", "CM", 52, 79, 74, 82, 76, 89);
        add(players, "Oliver Kahn", "Alemanha Ocidental", "GK", null, 11, 41, 80, 90, 18, 92);
        add(players, "Brian Laudrup", "Dinamarca", "RW", "CF", 72, 75, 31, 85, 86, 88);
        add(players, "Robert Prosinečki", "Iugoslávia", "CAM", "CM", 63, 80, 40, 70, 85, 86);
        add(players, "Predrag Mijatović", "Iugoslávia", "ST", "CF", 74, 65, 28, 80, 78, 87);
        add(players, "Siniša Mihajlović", "Iugoslávia", "CB", "LB", 47, 70, 73, 86, 61, 86);
        add(players, "Bixente Lizarazu", "França", "LB", "LM", 50, 67, 73, 86, 70, 87);
        add(players, "Andrei Kanchelskis", "URSS", "RW", "RM", 68, 66, 36, 88, 81, 84);
        add(players, "Antonio Conte", "Itália", "CM", "CDM", 53, 67, 64, 83, 62, 84);
        add(players, "Hong Myung-bo", "Coreia do Sul", "CB", "SW", 41, 69, 75, 81, 59, 84);
        add(players, "Gary Speed", "País de Gales", "LM", "CM", 59, 68, 55, 81, 68, 82);
        add(players, "Santiago Cañizares", "Espanha", "GK", null, 11, 39, 77, 85, 17, 86);
        add(players, "Jens Lehmann", "Alemanha Ocidental", "GK", null, 12, 42, 78, 88, 18, 87);
        add(players, "Valery Karpin", "URSS", "RM", "CM", 61, 71, 48, 82, 74, 84);
        add(players, "Tomas Brolin", "Suécia", "CF", "CAM", 69, 69, 33, 79, 78, 83);
        add(players, "Stéphane Chapuisat", "Suíça", "ST", "CF", 72, 61, 29, 81, 73, 84);
        add(players, "Ali Daei", "Irã", "ST", null, 68, 50, 27, 81, 61, 80);
        add(players, "Viktor Onopko", "URSS", "CB", "SW", 37, 61, 71, 81, 55, 82);
        add(players, "Ilie Dumitrescu", "Romênia", "LW", "CAM", 64, 67, 30, 76, 78, 80);
        add(players, "Igor Shalimov", "URSS", "CAM", "CM", 59, 72, 42, 72, 75, 81);
        add(players, "Pierluigi Casiraghi", "Itália", "ST", null, 69, 53, 29, 84, 63, 82);
        add(players, "Marc Wilmots", "Bélgica", "CAM", "CF", 63, 66, 46, 84, 68, 81);
        add(players, "Lucas Radebe", "África do Sul", "CB", "CDM", 38, 61, 73, 87, 54, 83);
        add(players, "Carlos Roa", "Argentina", "GK", null, 10, 36, 72, 79, 16, 80);
        add(players, "Kasey Keller", "EUA", "GK", null, 11, 36, 73, 82, 16, 81);
        add(players, "Steve Staunton", "Irlanda", "LB", "CB", 45, 62, 67, 79, 61, 80);
        add(players, "Paulo Bento", "Portugal", "CDM", "CM", 45, 64, 65, 78, 58, 80);
        add(players, "Leonardo", "Brasil", "LB", "LM", 57, 73, 66, 80, 79, 86);
        add(players, "Fernando Cáceres", "Argentina", "CB", "RB", 36, 58, 69, 79, 52, 80);
        add(players, "Luís Oliveira", "Bélgica", "ST", "CF", 66, 58, 27, 77, 70, 79);
        add(players, "Earnie Stewart", "EUA", "RW", "ST", 60, 56, 30, 75, 67, 75);
        add(players, "Dariusz Wosz", "Alemanha Oriental", "CAM", "CM", 55, 69, 37, 66, 73, 78);
        add(players, "Ilya Tsymbalar", "URSS", "CAM", "LM", 58, 69, 38, 69, 74, 78);
        add(players, "Sergey Yuran", "URSS", "ST", null, 66, 50, 27, 79, 63, 77);
        add(players, "Stig Inge Bjørnebye", "Noruega", "LB", null, 41, 59, 63, 75, 58, 77);
        add(players, "Arthur Numan", "Holanda", "LB", "CB", 44, 61, 66, 79, 61, 81);
        add(players, "Thomas Linke", "Alemanha Ocidental", "CB", null, 33, 56, 69, 83, 48, 81);
        add(players, "Stefan Schwarz", "Suécia", "CM", "CDM", 49, 65, 60, 80, 60, 80);
        add(players, "Pontus Kåmark", "Suécia", "RB", "CB", 39, 54, 62, 74, 53, 75);
        add(players, "Eric Wynalda", "EUA", "ST", "CF", 61, 51, 25, 73, 61, 73);
        add(players, "Tony Meola", "EUA", "GK", null, 10, 33, 66, 76, 15, 74);
        add(players, "Túlio Maravilha", "Brasil", "ST", null, 67, 49, 24, 77, 63, 78);
        add(players, "Pierre van Hooijdonk", "Holanda", "ST", null, 69, 53, 27, 83, 63, 81);
        add(players, "Dion Dublin", "Inglaterra", "ST", "CB", 64, 49, 38, 83, 58, 78);
        add(players, "Dean Windass", "Inglaterra", "CF", "CAM", 57, 53, 29, 72, 60, 71);
        add(players, "Jörg Heinrich", "Alemanha Oriental", "LB", "LM", 47, 63, 63, 81, 64, 80);
        add(players, "Juan Reynoso", "Peru", "CB", null, 32, 52, 63, 74, 46, 74);
        add(players, "Motohiro Yamaguchi", "Japão", "CM", "CDM", 46, 59, 53, 68, 57, 72);
        add(players, "Wagner Lopes", "Brasil", "ST", "CF", 59, 50, 24, 70, 61, 71);
        add(players, "Viola", "Brasil", "ST", null, 63, 47, 24, 77, 59, 76);
        add(players, "Vítor Baía", "Portugal", "GK", null, 11, 42, 78, 90, 19, 87);
        add(players, "Vladimir Jugović", "Iugoslávia", "CM", "CDM", 58, 72, 65, 90, 73, 85);
        add(players, "Faustino Asprilla", "Colômbia", "ST", "LW", 74, 59, 24, 81, 74, 84);
        add(players, "Fernando Couto", "Portugal", "CB", null, 39, 57, 69, 90, 50, 84);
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

