package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2015: jogadores nascidos em 1997. */
public final class DraftClass2015 {
    private DraftClass2015() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Ousmane Dembélé", "França", "RW", "ST", 73, 76, 35, 86, 93, 91);
        add(players, "Rúben Dias", "Portugal", "CB", null, 39, 60, 78, 91, 54, 89);
        add(players, "Lautaro Martínez", "Argentina", "ST", "CF", 77, 58, 32, 94, 72, 89);
        add(players, "Gabriel Magalhães", "Brasil", "CB", null, 39, 55, 74, 87, 49, 88);
        add(players, "Frenkie de Jong", "Holanda", "CM", "CDM", 60, 83, 64, 87, 75, 88);
        add(players, "Luis Díaz", "Colômbia", "LW", null, 60, 61, 34, 84, 74, 87);
        add(players, "Gregor Kobel", "Suíça", "GK", null, 10, 42, 74, 88, 20, 87);
        add(players, "Nicolò Barella", "Itália", "CM", null, 64, 75, 66, 93, 74, 87);
        add(players, "Bruno Guimarães", "Brasil", "CM", "CDM", 57, 77, 62, 84, 72, 87);
        add(players, "Theo Hernández", "França", "LB", "LWB", 50, 66, 72, 93, 69, 87);
        add(players, "Bremer", "Brasil", "CB", null, 36, 54, 72, 85, 46, 86);
        add(players, "Federico Dimarco", "Itália", "LB", "LWB", 49, 70, 67, 83, 69, 86);
        add(players, "Marcus Thuram", "França", "ST", "LW", 70, 54, 29, 90, 66, 86);
        add(players, "Unai Simón", "Espanha", "GK", null, 11, 38, 75, 84, 16, 86);
        add(players, "Christopher Nkunku", "França", "CF", "CAM", 76, 72, 27, 72, 88, 86);
        add(players, "Rúben Neves", "Portugal", "CDM", "CM", 49, 75, 74, 88, 67, 85);
        add(players, "Youri Tielemans", "Bélgica", "CM", "CDM", 60, 84, 66, 91, 79, 85);
        add(players, "Mikel Oyarzabal", "Espanha", "CF", "LW", 70, 80, 31, 79, 87, 85);
        add(players, "Marcus Rashford", "Inglaterra", "LW", "ST", 70, 66, 34, 93, 83, 85);
        add(players, "Federico Chiesa", "Itália", "RW", "LW", 64, 63, 32, 88, 80, 85);
        add(players, "Diogo Jota", "Portugal", "CF", "LW", 71, 71, 31, 84, 82, 85);
        add(players, "Konrad Laimer", "Áustria", "RB", "CM", 52, 60, 69, 94, 65, 84);
        add(players, "Ezri Konsa", "Inglaterra", "CB", "RB", 37, 53, 71, 83, 47, 84);
        add(players, "Ademola Lookman", "Nigéria", "LW", "CF", 63, 64, 28, 76, 79, 84);
        add(players, "Ben White", "Inglaterra", "CB", "RB", 35, 63, 70, 79, 54, 84);
        add(players, "Fikayo Tomori", "Inglaterra", "CB", null, 34, 53, 70, 88, 51, 84);
        add(players, "Gabriel Jesus", "Brasil", "ST", "LW", 80, 60, 26, 88, 80, 84);
        add(players, "Dávid Hancko", "Eslováquia", "CB", "LB", 34, 49, 70, 84, 45, 83);
        add(players, "Riccardo Orsolini", "Itália", "RW", null, 64, 62, 27, 71, 79, 82);
        add(players, "Malcom", "Brasil", "RW", "LW", 65, 64, 31, 72, 83, 82);
        add(players, "Dean Henderson", "Inglaterra", "GK", null, 10, 35, 71, 80, 17, 82);
        add(players, "Marcos Senesi", "Argentina", "CB", null, 33, 62, 68, 80, 52, 82);
        add(players, "Pau Torres", "Espanha", "CB", null, 35, 61, 68, 81, 49, 82);
        add(players, "Alex Meret", "Itália", "GK", null, 10, 38, 73, 83, 17, 82);
        add(players, "David Neres", "Brasil", "RW", "LW", 64, 63, 29, 74, 84, 82);
        add(players, "Jean-Philippe Mateta", "França", "ST", null, 66, 49, 28, 85, 61, 82);
        add(players, "Kaoru Mitoma", "Japão", "LW", "LM", 59, 57, 29, 66, 76, 82);
        add(players, "Maximilian Mittelstädt", "Alemanha", "LB", "LM", 47, 59, 64, 85, 62, 82);
        add(players, "Julián Quiñones", "México", "ST", "LW", 67, 50, 27, 83, 61, 82);
        add(players, "Harry Wilson", "País de Gales", "RW", "CAM", 59, 66, 30, 75, 77, 81);
        add(players, "Nikola Vlašić", "Croácia", "CAM", "CM", 67, 72, 38, 80, 78, 81);
        add(players, "Youssef En-Nesyri", "Marrocos", "ST", null, 69, 50, 26, 85, 67, 81);
        add(players, "Noussair Mazraoui", "Marrocos", "RB", "LB", 51, 66, 66, 79, 69, 81);
        add(players, "Nikola Milenković", "Sérvia", "CB", "RB", 35, 52, 72, 85, 48, 81);
        add(players, "Vanja Milinković-Savić", "Sérvia", "GK", null, 12, 38, 70, 80, 15, 81);
        add(players, "Michele Di Gregorio", "Itália", "GK", null, 13, 39, 69, 82, 16, 81);
        add(players, "Dodi Lukébakio", "Bélgica", "RW", "ST", 62, 59, 32, 85, 73, 81);
        add(players, "Joe Gomez", "Inglaterra", "CB", "RB", 37, 53, 71, 89, 52, 80);
        add(players, "Dominic Solanke", "Inglaterra", "ST", null, 70, 52, 29, 85, 60, 80);
        add(players, "Dominic Calvert-Lewin", "Inglaterra", "ST", null, 68, 53, 29, 87, 62, 80);
        add(players, "Carlos Soler", "Espanha", "CM", "CAM", 53, 76, 60, 76, 69, 80);
        add(players, "Artem Dovbyk", "Ucrânia", "ST", null, 65, 47, 28, 79, 57, 80);
        add(players, "Aaron Wan-Bissaka", "RD Congo", "RB", "LB", 46, 57, 67, 87, 63, 79);
        add(players, "Richarlison", "Brasil", "ST", "LW", 69, 50, 27, 90, 65, 79);
        add(players, "Steven Bergwijn", "Holanda", "LW", "ST", 64, 61, 31, 73, 79, 79);
        add(players, "Ibrahim Sangaré", "Costa do Marfim", "CDM", "CM", 48, 59, 66, 85, 51, 79);
        add(players, "Benjamin Henrichs", "Alemanha", "RB", "LB", 47, 57, 69, 89, 62, 79);
        add(players, "Xaver Schlager", "Áustria", "CM", "CDM", 58, 67, 57, 85, 70, 79);
        add(players, "Breel Embolo", "Suíça", "ST", "CF", 68, 51, 28, 87, 67, 78);
        add(players, "Allan Saint-Maximin", "França", "LW", "RW", 64, 60, 30, 68, 76, 77);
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
