package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1996. */
public final class DraftClass1996 {
    private DraftClass1996() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Gianluigi Buffon", "Itália", "GK", null, 12, 44, 84, 90, 19, 93);
        add(players, "Juan Román Riquelme", "Argentina", "CAM", "CM", 70, 84, 33, 74, 89, 90);
        add(players, "Frank Lampard", "Inglaterra", "CM", "CAM", 66, 79, 57, 85, 76, 90);
        add(players, "Carles Puyol", "Espanha", "CB", "RB", 41, 62, 79, 91, 59, 90);
        add(players, "Rio Ferdinand", "Inglaterra", "CB", null, 42, 67, 78, 89, 63, 90);
        add(players, "Miroslav Klose", "Alemanha", "ST", null, 64, 50, 26, 75, 59, 88);
        add(players, "Didier Drogba", "Costa do Marfim", "ST", "CF", 65, 52, 26, 82, 62, 90);
        add(players, "Ricardo Carvalho", "Portugal", "CB", null, 37, 64, 78, 86, 57, 88);
        add(players, "Lúcio", "Brasil", "CB", "CDM", 47, 67, 78, 93, 66, 89);
        add(players, "Gennaro Gattuso", "Itália", "CDM", "CM", 48, 67, 74, 92, 63, 87);
        add(players, "Dejan Stanković", "Iugoslávia", "CM", "CAM", 62, 75, 59, 84, 76, 86);
        add(players, "Jamie Carragher", "Inglaterra", "CB", "RB", 36, 61, 74, 86, 52, 85);
        add(players, "Harry Kewell", "Austrália", "LW", "CAM", 69, 68, 34, 88, 82, 85);
        add(players, "Eiður Guðjohnsen", "Islândia", "CF", "CAM", 70, 68, 32, 83, 76, 85);
        add(players, "Claudio Pizarro", "Peru", "ST", "CF", 72, 57, 28, 88, 67, 84);
        add(players, "Kakha Kaladze", "Geórgia", "LB", "CB", 41, 61, 71, 84, 57, 82);
        add(players, "Ali Karimi", "Irã", "CAM", "RW", 63, 70, 34, 76, 80, 81);
        add(players, "Mohamed Aboutrika", "Egito", "CAM", "CF", 64, 74, 36, 74, 78, 82);
        add(players, "Joan Capdevila", "Espanha", "LB", "LM", 51, 65, 70, 85, 66, 84);
        add(players, "Daniel Van Buyten", "Bélgica", "CB", null, 40, 59, 75, 92, 53, 84);
        add(players, "Tomáš Ujfaluši", "Tchéquia", "CB", "RB", 41, 62, 72, 86, 57, 83);
        add(players, "Papa Bouba Diop", "Senegal", "CDM", "CM", 48, 60, 64, 86, 57, 79);
        add(players, "Mohammed Noor", "Arábia Saudita", "CM", "CAM", 53, 65, 47, 74, 67, 76);
        add(players, "Emile Heskey", "Inglaterra", "ST", "CF", 66, 52, 29, 88, 63, 81);
        add(players, "Barry Ferguson", "Escócia", "CM", "CDM", 55, 69, 57, 77, 67, 81);
        add(players, "Jérôme Rothen", "França", "LM", "LW", 59, 71, 38, 75, 75, 81);
        add(players, "Dennis Rommedahl", "Dinamarca", "RW", "RM", 62, 60, 30, 87, 74, 79);
        add(players, "Edu Gaspar", "Brasil", "CM", "CDM", 54, 67, 61, 78, 65, 81);
        add(players, "Yuji Nakazawa", "Japão", "CB", null, 35, 55, 69, 83, 51, 78);
        add(players, "Bonaventure Kalou", "Costa do Marfim", "LW", "CAM", 63, 59, 28, 79, 71, 79);
        add(players, "Josip Šimunić", "Croácia", "CB", null, 34, 58, 71, 87, 50, 80);
        add(players, "Kieron Dyer", "Inglaterra", "CM", "RM", 58, 62, 42, 84, 71, 80);
        add(players, "Nicolás Olivera", "Uruguai", "CAM", "LW", 57, 63, 27, 67, 69, 74);
        add(players, "Bogdan Lobonț", "Romênia", "GK", null, 11, 37, 70, 81, 17, 78);
        add(players, "Tinga", "Brasil", "CM", "RM", 53, 64, 57, 79, 66, 79);
        add(players, "Lionel Scaloni", "Argentina", "RB", "RM", 45, 59, 62, 78, 58, 77);
        add(players, "Luciano Zauri", "Itália", "RB", "LB", 46, 59, 64, 79, 60, 79);
        add(players, "Ivan Leko", "Croácia", "CM", "CAM", 50, 64, 49, 71, 64, 77);
        add(players, "Yazid Mansouri", "Argélia", "CDM", "CM", 47, 60, 59, 76, 57, 74);
        add(players, "Abdoulaye Faye", "Senegal", "CB", "CDM", 35, 54, 67, 88, 48, 79);
        add(players, "James Beattie", "Inglaterra", "ST", null, 67, 51, 29, 83, 61, 79);
        add(players, "Lucas Neill", "Austrália", "RB", "CB", 39, 57, 65, 83, 54, 79);
        add(players, "Marko Pantelić", "Iugoslávia", "ST", "CF", 66, 54, 28, 80, 66, 79);
        add(players, "Gerald Asamoah", "Alemanha", "ST", "RW", 64, 53, 29, 85, 65, 80);
        add(players, "Marcelo Zalayeta", "Uruguai", "ST", "CF", 64, 51, 26, 82, 62, 78);
        add(players, "Aimo Diana", "Itália", "RM", "RB", 50, 60, 58, 77, 64, 77);
        add(players, "Gustavo Munúa", "Uruguai", "GK", null, 10, 37, 68, 79, 16, 77);
        add(players, "Tim de Cler", "Holanda", "LB", null, 42, 58, 62, 75, 58, 77);
        add(players, "Erik Edman", "Suécia", "LB", null, 43, 59, 62, 75, 58, 77);
        add(players, "Eric Addo", "Gana", "CB", "CDM", 38, 58, 63, 80, 54, 75);
        add(players, "Mista", "Espanha", "ST", "CF", 63, 55, 26, 76, 65, 79);
        add(players, "Archie Thompson", "Austrália", "ST", "RW", 61, 51, 24, 78, 64, 73);
        add(players, "Jan Vennegoor of Hesselink", "Holanda", "ST", null, 66, 53, 28, 86, 62, 80);
        add(players, "Facundo Quiroga", "Argentina", "CB", "RB", 35, 56, 66, 81, 50, 77);
        add(players, "Mehdi Nafti", "Tunísia", "CDM", "CM", 45, 60, 59, 78, 56, 76);
        add(players, "Jimmy Bullard", "Inglaterra", "CM", "CAM", 46, 56, 44, 66, 57, 79);
        add(players, "Carlos Edwards", "Trinidad e Tobago", "RM", "RB", 50, 57, 46, 77, 63, 74);
        add(players, "Victor Agali", "Nigéria", "ST", null, 60, 47, 24, 78, 57, 74);
        add(players, "John Oster", "País de Gales", "RM", "CAM", 52, 61, 36, 68, 65, 72);
        add(players, "Michael Ricketts", "Inglaterra", "ST", null, 60, 46, 24, 78, 56, 73);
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
