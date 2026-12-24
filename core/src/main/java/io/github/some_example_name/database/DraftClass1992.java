package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1992. */
public final class DraftClass1992 {
    private DraftClass1992() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Alessandro Del Piero", "Itália", "CF", "CAM", 76, 79, 29, 77, 89, 92);
        add(players, "Paul Scholes", "Inglaterra", "CM", "CAM", 63, 81, 55, 79, 80, 90);
        add(players, "Sol Campbell", "Inglaterra", "CB", null, 37, 61, 81, 92, 55, 88);
        add(players, "Ariel Ortega", "Argentina", "CAM", "RW", 69, 76, 32, 77, 88, 86);
        add(players, "Marcelo Salas", "Chile", "ST", "CF", 76, 58, 29, 85, 73, 86);
        add(players, "Gaizka Mendieta", "Espanha", "CM", "RM", 61, 76, 58, 84, 76, 88);
        add(players, "Zé Roberto", "Brasil", "LM", "LB", 62, 75, 64, 87, 81, 88);
        add(players, "Claudio López", "Argentina", "ST", "LW", 74, 60, 28, 90, 79, 86);
        add(players, "Sávio", "Brasil", "LW", "CAM", 66, 72, 34, 80, 84, 84);
        add(players, "Márcio Amoroso", "Brasil", "ST", "CF", 74, 59, 28, 83, 77, 85);
        add(players, "Sylvain Wiltord", "França", "RW", "ST", 70, 62, 30, 86, 76, 85);
        add(players, "Serhiy Rebrov", "Ucrânia", "ST", "CAM", 70, 63, 30, 79, 74, 83);
        add(players, "Nolberto Solano", "Peru", "RM", "RB", 59, 71, 58, 77, 72, 83);
        add(players, "Jens Nowotny", "Alemanha", "CB", null, 35, 61, 76, 86, 52, 84);
        add(players, "Sylvinho", "Brasil", "LB", "LM", 51, 68, 69, 82, 72, 84);
        add(players, "Nii Lamptey", "Gana", "CAM", "RW", 55, 60, 28, 64, 70, 72);
        add(players, "Vincenzo Montella", "Itália", "ST", "CF", 73, 54, 27, 79, 71, 86);
        add(players, "Robert Kovač", "Croácia", "CB", null, 35, 59, 74, 86, 53, 83);
        add(players, "Jens Jeremies", "Alemanha", "CDM", "CM", 48, 64, 70, 87, 58, 83);
        add(players, "Sérgio Conceição", "Portugal", "RW", "RM", 66, 66, 34, 85, 77, 83);
        add(players, "Costinha", "Portugal", "CDM", "CM", 46, 66, 69, 84, 59, 83);
        add(players, "Vampeta", "Brasil", "CM", "CDM", 55, 69, 61, 76, 69, 82);
        add(players, "Karim Bagheri", "Irã", "CM", "CDM", 56, 67, 62, 81, 63, 78);
        add(players, "Hans-Jörg Butt", "Alemanha", "GK", null, 19, 47, 74, 85, 18, 83);
        add(players, "Carsten Ramelow", "Alemanha", "CDM", "CB", 43, 62, 68, 83, 57, 82);
        add(players, "Taribo West", "Nigéria", "CB", "LB", 35, 54, 71, 86, 50, 79);
        add(players, "Jordi Cruyff", "Holanda", "CAM", "CF", 61, 66, 36, 72, 70, 79);
        add(players, "Jesper Blomqvist", "Suécia", "LW", "LM", 63, 64, 34, 83, 78, 79);
        add(players, "Olivier Dacourt", "França", "CM", "CDM", 51, 66, 66, 83, 61, 83);
        add(players, "Nuno Valente", "Portugal", "LB", "LWB", 44, 61, 68, 79, 60, 81);
        add(players, "Iván Campo", "Espanha", "CB", "CDM", 39, 60, 69, 83, 54, 80);
        add(players, "Stéphane Henchoz", "Suíça", "CB", null, 33, 57, 73, 82, 48, 81);
        add(players, "Gary Kelly", "Irlanda", "RB", "RWB", 45, 59, 66, 83, 61, 79);
        add(players, "Stelios Giannakopoulos", "Grécia", "RW", "CAM", 64, 67, 38, 79, 75, 81);
        add(players, "Nick Barmby", "Inglaterra", "CAM", "LM", 61, 67, 37, 72, 72, 80);
        add(players, "Ulises de la Cruz", "Equador", "RB", "RM", 50, 59, 62, 82, 63, 76);
        add(players, "Julio Ricardo Cruz", "Argentina", "ST", null, 70, 53, 28, 86, 62, 81);
        add(players, "Muzzy Izzet", "Turquia", "CM", "CAM", 54, 68, 49, 75, 67, 80);
        add(players, "Matt Holland", "Irlanda", "CM", "CDM", 52, 63, 56, 78, 62, 79);
        add(players, "Agustín Delgado", "Equador", "ST", null, 66, 49, 27, 83, 60, 77);
        add(players, "Mark Fish", "África do Sul", "CB", null, 33, 55, 67, 81, 49, 77);
        add(players, "Vladimir Beschastnykh", "Rússia", "ST", null, 65, 49, 26, 79, 61, 78);
        add(players, "Tümer Metin", "Turquia", "CAM", "RW", 59, 68, 36, 73, 71, 80);
        add(players, "Denis Caniza", "Paraguai", "CB", "RB", 36, 57, 66, 80, 53, 77);
        add(players, "Jörg Böhme", "Alemanha", "LM", "LB", 55, 64, 52, 80, 69, 79);
        add(players, "Roman Berezovsky", "Armênia", "GK", null, 10, 36, 69, 79, 16, 77);
        add(players, "Khalilou Fadiga", "Senegal", "LM", "CAM", 60, 68, 40, 77, 75, 80);
        add(players, "Lee Carsley", "Irlanda", "CDM", "CM", 46, 61, 63, 80, 57, 79);
        add(players, "Robbie Savage", "País de Gales", "CM", "CDM", 49, 61, 56, 80, 60, 78);
        add(players, "Yaw Preko", "Gana", "ST", "RW", 59, 51, 26, 74, 62, 72);
        add(players, "Daniel Nannskog", "Suécia", "ST", null, 61, 46, 23, 73, 58, 74);
        add(players, "Hámilton Ricard", "Colômbia", "ST", null, 64, 48, 25, 81, 59, 76);
        add(players, "Pascal Cygan", "França", "CB", null, 31, 53, 67, 82, 46, 78);
        add(players, "Ivo Ulich", "Tchéquia", "LM", "CAM", 54, 61, 38, 71, 65, 74);
        add(players, "Bernard Diomède", "França", "LW", "LM", 59, 60, 35, 79, 70, 77);
        add(players, "Dominic Matteo", "Escócia", "LB", "CB", 38, 57, 64, 79, 53, 78);
        add(players, "Dejan Stefanović", "Iugoslávia", "CB", "RB", 35, 57, 66, 80, 52, 78);
        add(players, "Sander Westerveld", "Holanda", "GK", null, 11, 37, 72, 83, 16, 80);
        add(players, "Mario Frick", "Liechtenstein", "ST", "CF", 60, 48, 25, 76, 57, 73);
        add(players, "Nuno Espírito Santo", "Portugal", "GK", null, 10, 35, 66, 78, 16, 76);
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
