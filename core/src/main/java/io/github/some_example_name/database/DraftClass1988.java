package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1988. */
public final class DraftClass1988 {
    private DraftClass1988() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Cafu", "Brasil", "RB", "RWB", 56, 70, 73, 90, 76, 91);
        add(players, "Alan Shearer", "Inglaterra", "ST", null, 79, 57, 30, 90, 70, 90);
        add(players, "Edwin van der Sar", "Holanda", "GK", null, 12, 46, 79, 87, 20, 90);
        add(players, "Frank de Boer", "Holanda", "CB", "LB", 44, 72, 78, 84, 63, 88);
        add(players, "Luis Enrique", "Espanha", "CM", "RW", 68, 73, 58, 87, 77, 87);
        add(players, "Emmanuel Petit", "França", "CDM", "CM", 54, 73, 73, 87, 67, 87);
        add(players, "Diego Simeone", "Argentina", "CDM", "CM", 58, 69, 73, 88, 66, 86);
        add(players, "Mehmet Scholl", "Alemanha Ocidental", "CAM", "LM", 65, 78, 38, 73, 84, 86);
        add(players, "Alen Bokšić", "Iugoslávia", "ST", "CF", 73, 58, 28, 86, 74, 85);
        add(players, "Christian Karembeu", "França", "CDM", "RM", 49, 66, 68, 89, 63, 83);
        add(players, "Ronald de Boer", "Holanda", "CF", "CAM", 70, 72, 38, 81, 81, 86);
        add(players, "Phillip Cocu", "Holanda", "CM", "LM", 58, 72, 66, 84, 71, 86);
        add(players, "Angelo Peruzzi", "Itália", "GK", null, 11, 40, 79, 88, 18, 86);
        add(players, "Ciriaco Sforza", "Suíça", "CM", "CAM", 56, 73, 55, 77, 70, 82);
        add(players, "Noureddine Naybet", "Marrocos", "CB", null, 37, 60, 75, 85, 53, 83);
        add(players, "Patrick M'Boma", "Camarões", "ST", "CF", 69, 55, 27, 83, 66, 81);
        add(players, "Enrico Chiesa", "Itália", "ST", "RW", 72, 60, 29, 83, 74, 84);
        add(players, "Gareth Southgate", "Inglaterra", "CB", "CDM", 38, 64, 73, 82, 56, 83);
        add(players, "Marco Etcheverry", "Bolívia", "CAM", "CF", 62, 73, 33, 71, 79, 80);
        add(players, "Roberto Di Matteo", "Itália", "CM", "CDM", 56, 70, 61, 78, 67, 82);
        add(players, "Gianluca Pessotto", "Itália", "LB", "RB", 45, 62, 69, 80, 62, 81);
        add(players, "David James", "Inglaterra", "GK", null, 11, 37, 74, 87, 17, 82);
        add(players, "Alexi Lalas", "EUA", "CB", null, 34, 52, 65, 79, 48, 75);
        add(players, "Tugay Kerimoğlu", "Turquia", "CM", "CDM", 54, 72, 56, 76, 70, 82);
        add(players, "Alain Boghossian", "França", "CM", "CDM", 52, 66, 60, 81, 62, 81);
        add(players, "Pär Zetterberg", "Suécia", "CAM", "CM", 56, 73, 39, 70, 74, 81);
        add(players, "Stéphane Guivarc'h", "França", "ST", null, 56, 41, 22, 65, 51, 77);
        add(players, "Tony Vidmar", "Austrália", "LB", "CB", 38, 53, 61, 74, 53, 74);
        add(players, "Winston Bogarde", "Holanda", "CB", "LB", 34, 56, 67, 83, 53, 77);
        add(players, "Celso Ayala", "Paraguai", "CB", null, 39, 61, 72, 86, 53, 82);
        add(players, "Gert Verheyen", "Bélgica", "RW", "ST", 63, 59, 32, 78, 68, 78);
        add(players, "Igor Cvitanović", "Iugoslávia", "ST", null, 63, 47, 23, 70, 59, 73);
        add(players, "Cobi Jones", "EUA", "RW", "RM", 59, 59, 35, 79, 70, 74);
        add(players, "Sergei Kiriakov", "URSS", "ST", "LW", 63, 58, 27, 75, 69, 76);
        add(players, "Roar Strand", "Noruega", "CM", "RM", 50, 61, 52, 76, 60, 74);
        add(players, "Yves Vanderhaeghe", "Bélgica", "CDM", "CM", 44, 59, 62, 79, 55, 76);
        add(players, "Chris Coleman", "País de Gales", "CB", "RB", 35, 55, 66, 80, 50, 77);
        add(players, "David Weir", "Escócia", "CB", null, 33, 56, 68, 80, 48, 78);
        add(players, "Barry van Galen", "Holanda", "CAM", "CM", 55, 64, 37, 68, 70, 74);
        add(players, "Gaston Taument", "Holanda", "RW", "RM", 61, 60, 33, 79, 73, 77);
        add(players, "Kevin Campbell", "Inglaterra", "ST", null, 65, 48, 27, 81, 60, 78);
        add(players, "Miguel Ramírez", "Chile", "CB", "LB", 35, 55, 63, 76, 51, 74);
        add(players, "Rodrigo Barrera", "Chile", "ST", "RW", 59, 50, 25, 73, 62, 72);
        add(players, "Mark Pembridge", "País de Gales", "CM", "LM", 48, 59, 47, 70, 58, 72);
        add(players, "Chris Henderson", "EUA", "RM", "CM", 49, 57, 41, 72, 61, 70);
        add(players, "Mark Chung", "EUA", "LM", "CM", 49, 57, 39, 69, 60, 69);
        add(players, "Erik ten Hag", "Holanda", "CB", "CDM", 32, 53, 58, 68, 47, 69);
        add(players, "Fernando Vergara", "Chile", "ST", "CF", 56, 46, 23, 69, 56, 69);
        add(players, "Mike Lapper", "EUA", "CB", null, 29, 49, 59, 71, 43, 69);
        add(players, "Guido Alvarenga", "Paraguai", "CAM", "CM", 52, 62, 38, 67, 64, 73);
        add(players, "Kim Byung-ji", "Coreia do Sul", "GK", null, 11, 37, 65, 78, 18, 76);
        add(players, "Daniel Borimirov", "Bulgária", "CM", "RM", 51, 61, 48, 73, 61, 75);
        add(players, "Óscar Córdoba", "Colômbia", "GK", null, 9, 37, 72, 83, 19, 84);
        add(players, "Albert Ferrer", "Espanha", "RB", null, 52, 60, 73, 90, 61, 84);
        add(players, "Florin Răducioiu", "Romênia", "ST", null, 72, 55, 29, 89, 68, 81);
        add(players, "Bryan Roy", "Holanda", "LW", null, 64, 64, 31, 78, 83, 81);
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

