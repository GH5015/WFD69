package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2022: jogadores nascidos em 2004. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2022 {
    private DraftClass2022() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "João Neves", "Portugal", "CM", "CDM", 67, 80, 72, 95, 83, 91);
        add(players, "Nico Paz", "Argentina", "CAM", "CM", 71, 80, 39, 77, 92, 90);
        add(players, "Aleksandar Pavlović", "Alemanha", "CDM", "CM", 50, 75, 69, 86, 66, 87);
        add(players, "Gavi", "Espanha", "CM", "CAM", 67, 82, 71, 94, 81, 87);
        add(players, "Abdukodir Khusanov", "Uzbequistão", "CB", "RB", 38, 55, 72, 89, 52, 86);
        add(players, "Adam Wharton", "Inglaterra", "CDM", "CM", 51, 72, 73, 85, 66, 86);
        add(players, "Lewis Hall", "Inglaterra", "LB", "LM", 52, 65, 71, 92, 70, 85);
        add(players, "Robin Risser", "França", "GK", null, 10, 38, 74, 83, 19, 85);
        add(players, "Carlos Baleba", "Camarões", "CDM", "CM", 49, 65, 72, 92, 62, 85);
        add(players, "Michael Kayode", "Itália", "RB", null, 46, 61, 70, 91, 62, 84);
        add(players, "Mateus Fernandes", "Portugal", "CM", "CAM", 63, 70, 63, 91, 72, 84);
        add(players, "Andrey Santos", "Brasil", "CM", "CDM", 62, 72, 62, 93, 75, 84);
        add(players, "Samu Aghehowa", "Espanha", "ST", null, 74, 56, 31, 89, 67, 84);
        add(players, "Lamine Camara", "Senegal", "CM", "CDM", 57, 79, 61, 80, 72, 84);
        add(players, "Savinho", "Brasil", "RW", "LW", 67, 66, 33, 76, 84, 84);
        add(players, "Noah Sadiki", "RD Congo", "CDM", "CM", 50, 62, 67, 92, 58, 83);
        add(players, "Yankuba Minteh", "Gâmbia", "RW", "LW", 62, 62, 33, 88, 76, 83);
        add(players, "Andreas Schjelderup", "Noruega", "LW", null, 66, 66, 30, 73, 81, 83);
        add(players, "Valentín Barco", "Argentina", "CM", "LB", 61, 76, 56, 80, 78, 83);
        add(players, "Leon Avdullahu", "Kosovo", "CDM", "CM", 48, 71, 65, 79, 61, 83);
        add(players, "Roméo Lavia", "Bélgica", "CDM", "CM", 47, 73, 69, 84, 63, 83);
        add(players, "Cristhian Mosquera", "Espanha", "CB", "RB", 35, 54, 71, 89, 52, 83);
        add(players, "Diego Moreira", "Bélgica", "LB", "LW", 52, 63, 67, 89, 64, 82);
        add(players, "Bilal El Khannouss", "Marrocos", "CAM", "CM", 67, 75, 32, 67, 83, 81);
        add(players, "Wilson Odobert", "França", "LW", "RW", 65, 63, 28, 74, 83, 81);
        add(players, "Patrick Dorgu", "Dinamarca", "LB", "LM", 51, 61, 67, 89, 64, 81);
        add(players, "Anan Khalaili", "Israel", "RB", "RM", 49, 58, 67, 89, 63, 81);
        add(players, "Julio César Enciso", "Paraguai", "CAM", "CF", 64, 76, 36, 67, 83, 81);
        add(players, "Yehor Yarmoliuk", "Ucrânia", "CDM", "CM", 49, 61, 67, 88, 60, 81);
        add(players, "Samson Baidoo", "Áustria", "CB", "RB", 34, 52, 69, 84, 50, 81);
        add(players, "El Hadji Malick Diouf", "Senegal", "LB", "LWB", 50, 58, 67, 87, 66, 81);
        add(players, "Brajan Gruda", "Alemanha", "CAM", "RW", 62, 74, 31, 66, 83, 80);
        add(players, "Rico Lewis", "Inglaterra", "RB", "CM", 46, 68, 69, 86, 65, 80);
        add(players, "Alejandro Garnacho", "Argentina", "LW", "RW", 67, 62, 31, 87, 76, 80);
        add(players, "Habib Diarra", "Senegal", "CM", "CAM", 59, 68, 59, 87, 69, 80);
        add(players, "Jamie Gittens", "Inglaterra", "LW", "RW", 65, 61, 28, 72, 83, 80);
        add(players, "Mio Backhaus", "Alemanha", "GK", null, 12, 36, 70, 77, 15, 80);
        add(players, "Arsène Kouassi", "Burkina Faso", "LB", "LWB", 51, 58, 64, 88, 62, 80);
        add(players, "Wouter Goes", "Holanda", "CB", null, 36, 53, 67, 83, 46, 80);
        add(players, "Oscar Gloukh", "Israel", "CAM", "CM", 64, 74, 31, 67, 84, 80);
        add(players, "Hugo Larsson", "Suécia", "CM", "CDM", 60, 70, 60, 88, 69, 80);
        add(players, "Matte Smets", "Bélgica", "CB", null, 34, 49, 67, 82, 43, 79);
        add(players, "Joel Ordoñez", "Equador", "CB", null, 33, 49, 66, 83, 46, 79);
        add(players, "Gustavo Sá", "Portugal", "CAM", "CM", 63, 69, 34, 75, 75, 79);
        add(players, "Iván Fresneda", "Espanha", "RB", "RWB", 48, 56, 67, 89, 60, 79);
        add(players, "Lesley Ugochukwu", "França", "CDM", "CM", 44, 59, 63, 88, 59, 79);
        add(players, "Ângelo Gabriel", "Brasil", "RW", "LW", 65, 64, 27, 70, 78, 79);
        add(players, "Lautaro Di Lollo", "Argentina", "CB", null, 34, 48, 67, 82, 47, 79);
        add(players, "Ernest Poku", "Holanda", "RW", "LW", 61, 58, 30, 83, 73, 79);
        add(players, "Williot Swedberg", "Suécia", "LW", "CAM", 62, 60, 27, 70, 81, 79);
        add(players, "Anton Kade", "Alemanha", "RM", "LM", 59, 64, 46, 84, 67, 78);
        add(players, "Gonzalo García", "Espanha", "ST", "CF", 68, 48, 29, 84, 61, 78);
        add(players, "Ilias Akhomach", "Marrocos", "RW", "LW", 60, 58, 28, 69, 80, 78);
        add(players, "Abdul Fatawu", "Gana", "RW", "RM", 61, 59, 27, 70, 78, 78);
        add(players, "Carlos Forbs", "Portugal", "LW", "RW", 59, 58, 29, 81, 73, 78);
        add(players, "Nicolò Tresoldi", "Alemanha", "ST", "CF", 67, 46, 29, 84, 64, 78);
        add(players, "Álvaro Rodríguez", "Uruguai", "ST", null, 66, 49, 31, 85, 60, 78);
        add(players, "Christopher Bonsu Baah", "Gana", "RW", "LW", 62, 60, 27, 70, 77, 78);
        add(players, "Evan Ferguson", "Irlanda", "ST", null, 70, 54, 29, 89, 65, 77);
        add(players, "Facundo Buonanotte", "Argentina", "CAM", "RW", 63, 72, 32, 66, 80, 77);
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
