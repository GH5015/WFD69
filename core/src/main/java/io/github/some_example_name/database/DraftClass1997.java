package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1997. */
public final class DraftClass1997 {
    private DraftClass1997() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Michael Owen", "Inglaterra", "ST", "CF", 81, 59, 27, 91, 82, 89);
        add(players, "Andrea Pirlo", "Itália", "CM", "CAM", 61, 82, 48, 74, 81, 91);
        add(players, "Diego Forlán", "Uruguai", "ST", "CF", 75, 66, 30, 86, 77, 88);
        add(players, "Rafael Márquez", "México", "CB", "CDM", 45, 69, 78, 86, 62, 87);
        add(players, "Pablo Aimar", "Argentina", "CAM", "CF", 67, 77, 34, 72, 85, 86);
        add(players, "Nicolas Anelka", "França", "ST", "CF", 78, 60, 28, 89, 79, 86);
        add(players, "Júlio César Soares", "Brasil", "GK", null, 12, 43, 80, 88, 18, 89);
        add(players, "Adrian Mutu", "Romênia", "CF", "LW", 69, 66, 30, 79, 79, 85);
        add(players, "Eric Abidal", "França", "LB", "CB", 41, 61, 71, 87, 59, 86);
        add(players, "Diego Milito", "Argentina", "ST", "CF", 73, 58, 29, 83, 71, 88);
        add(players, "Juan", "Brasil", "CB", null, 37, 64, 75, 85, 56, 85);
        add(players, "Damien Duff", "Irlanda", "LW", "RW", 67, 69, 34, 88, 83, 85);
        add(players, "Tim Cahill", "Austrália", "CAM", "CM", 55, 56, 50, 73, 57, 83);
        add(players, "Carlos Marchena", "Espanha", "CB", "CDM", 41, 64, 72, 84, 57, 84);
        add(players, "Simão", "Portugal", "RW", "LW", 68, 72, 34, 84, 83, 85);
        add(players, "Paulo Ferreira", "Portugal", "RB", "CB", 46, 62, 69, 83, 61, 84);
        add(players, "Sergei Ignashevich", "Rússia", "CB", null, 41, 62, 73, 84, 54, 83);
        add(players, "Tim Howard", "EUA", "GK", null, 12, 41, 75, 88, 18, 84);
        add(players, "John Carew", "Noruega", "ST", "CF", 68, 54, 28, 87, 65, 82);
        add(players, "Stiliyan Petrov", "Bulgária", "CM", "CAM", 57, 72, 56, 81, 71, 83);
        add(players, "Craig Bellamy", "País de Gales", "ST", "RW", 66, 58, 27, 86, 73, 82);
        add(players, "David Pizarro", "Chile", "CM", "CAM", 57, 75, 53, 75, 77, 83);
        add(players, "Arne Friedrich", "Alemanha", "CB", "RB", 37, 59, 71, 83, 55, 82);
        add(players, "Stipe Pletikosa", "Croácia", "GK", null, 10, 36, 69, 80, 16, 78);
        add(players, "Mickaël Landreau", "França", "GK", null, 12, 39, 74, 82, 17, 82);
        add(players, "Zoltán Gera", "Hungria", "CAM", "RM", 59, 68, 43, 77, 73, 79);
        add(players, "David Suazo", "Honduras", "ST", "RW", 69, 54, 26, 88, 70, 81);
        add(players, "Nihat Kahveci", "Turquia", "ST", "RW", 69, 59, 28, 82, 74, 83);
        add(players, "Wes Brown", "Inglaterra", "CB", "RB", 35, 58, 71, 83, 52, 81);
        add(players, "Richard Dunne", "Irlanda", "CB", null, 34, 56, 72, 87, 49, 82);
        add(players, "Fabian Ernst", "Alemanha", "CM", "CDM", 50, 65, 64, 81, 60, 81);
        add(players, "Brett Emerton", "Austrália", "RM", "RB", 57, 62, 56, 83, 69, 80);
        add(players, "Martin Petrov", "Bulgária", "LW", "LM", 65, 67, 36, 86, 79, 82);
        add(players, "Timo Hildebrand", "Alemanha", "GK", null, 10, 37, 72, 81, 16, 82);
        add(players, "Vyacheslav Malafeev", "Rússia", "GK", null, 10, 36, 71, 83, 16, 81);
        add(players, "Anthony Réveillère", "França", "RB", "LB", 46, 62, 67, 82, 62, 82);
        add(players, "Mariusz Lewandowski", "Polônia", "CDM", "CB", 44, 60, 64, 82, 57, 78);
        add(players, "Vincenzo Iaquinta", "Itália", "ST", "RW", 69, 55, 30, 86, 65, 82);
        add(players, "Grafite", "Brasil", "ST", "CF", 60, 48, 25, 75, 57, 82);
        add(players, "Alexander Frei", "Suíça", "ST", "CF", 68, 55, 26, 78, 66, 83);
        add(players, "Gerardo Torrado", "México", "CDM", "CM", 48, 63, 66, 83, 60, 79);
        add(players, "Steve Cherundolo", "EUA", "RB", "RWB", 43, 58, 63, 78, 58, 78);
        add(players, "Andy van der Meyde", "Holanda", "RW", "RM", 64, 64, 34, 82, 78, 80);
        add(players, "Pascal Chimbonda", "França", "RB", "CB", 44, 58, 65, 82, 59, 79);
        add(players, "Massimo Maccarone", "Itália", "ST", "CF", 64, 51, 26, 77, 63, 79);
        add(players, "Naohiro Takahara", "Japão", "ST", "CF", 63, 51, 26, 77, 64, 77);
        add(players, "Seol Ki-hyeon", "Coreia do Sul", "RW", "ST", 61, 57, 31, 81, 69, 76);
        add(players, "Daniel Aranzubia", "Espanha", "GK", null, 10, 36, 69, 80, 16, 80);
        add(players, "Matthew Upson", "Inglaterra", "CB", null, 33, 58, 68, 83, 50, 80);
        add(players, "David Jarolím", "Tchéquia", "CM", "RM", 51, 65, 54, 77, 64, 79);
        add(players, "Teemu Tainio", "Finlândia", "CM", "RM", 51, 63, 52, 75, 64, 77);
        add(players, "Ludovic Magnin", "Suíça", "LB", "LM", 44, 59, 63, 79, 59, 78);
        add(players, "Tobias Linderoth", "Suécia", "CDM", "CM", 45, 62, 63, 79, 57, 78);
        add(players, "Vince Grella", "Austrália", "CDM", "CM", 46, 61, 62, 80, 58, 78);
        add(players, "Jay DeMerit", "EUA", "CB", null, 31, 51, 61, 77, 45, 74);
        add(players, "Danny Gabbidon", "País de Gales", "CB", "RB", 34, 54, 64, 80, 49, 77);
        add(players, "Luke Young", "Inglaterra", "RB", "CB", 42, 58, 63, 79, 58, 79);
        add(players, "Kim Yong-dae", "Coreia do Sul", "GK", null, 9, 33, 62, 74, 15, 73);
        add(players, "Boubacar Barry", "Costa do Marfim", "GK", null, 10, 34, 64, 77, 16, 74);
        add(players, "Jean-Alain Boumsong", "França", "CB", null, 35, 57, 68, 86, 50, 80);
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
