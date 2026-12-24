package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica completa do WFL Draft de 1999. */
public final class DraftClass1999 {
    private DraftClass1999() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        add(players, "Zlatan Ibrahimović", "Suécia", "ST", "CF", 79, 69, 29, 90, 85, 92);
        add(players, "Samuel Eto'o", "Camarões", "ST", "RW", 80, 63, 28, 93, 83, 91);
        add(players, "Iker Casillas", "Espanha", "GK", null, 12, 44, 83, 89, 19, 91);
        add(players, "David Villa", "Espanha", "ST", "CF", 76, 63, 27, 84, 78, 89);
        add(players, "Xabi Alonso", "Espanha", "CM", "CDM", 55, 81, 67, 80, 71, 89);
        add(players, "Nemanja Vidić", "Iugoslávia", "CB", null, 37, 59, 80, 93, 51, 89);
        add(players, "Maicon", "Brasil", "RB", "RWB", 56, 68, 72, 91, 76, 88);
        add(players, "Andrea Barzagli", "Itália", "CB", null, 30, 53, 69, 76, 46, 88);
        add(players, "Patrice Evra", "França", "LB", "LM", 55, 68, 73, 90, 77, 87);
        add(players, "Dimitar Berbatov", "Bulgária", "ST", "CF", 74, 67, 26, 80, 80, 87);
        add(players, "Javier Saviola", "Argentina", "ST", "CF", 77, 66, 27, 89, 84, 84);
        add(players, "Joaquín", "Espanha", "RW", "RM", 66, 70, 35, 85, 84, 85);
        add(players, "Park Ji-sung", "Coreia do Sul", "RM", "CM", 59, 65, 53, 88, 70, 83);
        add(players, "Andrés D'Alessandro", "Argentina", "CAM", "CM", 63, 75, 35, 71, 82, 84);
        add(players, "Lucho González", "Argentina", "CM", "CAM", 60, 72, 57, 79, 71, 85);
        add(players, "Maxi Rodríguez", "Argentina", "RM", "RW", 66, 66, 46, 82, 74, 84);
        add(players, "Tiago Mendes", "Portugal", "CM", "CDM", 53, 70, 61, 79, 65, 83);
        add(players, "Júlio Baptista", "Brasil", "CAM", "CF", 62, 64, 52, 86, 67, 82);
        add(players, "Luisão", "Brasil", "CB", null, 38, 58, 74, 89, 50, 84);
        add(players, "Bruno Alves", "Portugal", "CB", null, 38, 60, 73, 89, 50, 83);
        add(players, "Heurelho Gomes", "Brasil", "GK", null, 10, 37, 72, 87, 17, 83);
        add(players, "Maxwell", "Brasil", "LB", "LM", 50, 67, 67, 81, 69, 83);
        add(players, "Elano", "Brasil", "CAM", "CM", 60, 70, 42, 71, 71, 82);
        add(players, "Andrei Arshavin", "Rússia", "CAM", "LW", 67, 71, 31, 84, 82, 86);
        add(players, "Michael Carrick", "Inglaterra", "CM", "CDM", 52, 75, 64, 78, 67, 86);
        add(players, "Joe Cole", "Inglaterra", "CAM", "LW", 64, 72, 36, 78, 81, 85);
        add(players, "Owen Hargreaves", "Inglaterra", "CDM", "CM", 48, 66, 69, 87, 63, 84);
        add(players, "Kolo Touré", "Costa do Marfim", "CB", "RB", 39, 60, 73, 90, 56, 85);
        add(players, "Nicolás Burdisso", "Argentina", "CB", "RB", 37, 59, 71, 84, 53, 82);
        add(players, "Roman Pavlyuchenko", "Rússia", "ST", null, 68, 53, 27, 83, 63, 82);
        add(players, "John O'Shea", "Irlanda", "CB", "RB", 40, 60, 66, 84, 56, 80);
        add(players, "Gareth Barry", "Inglaterra", "CM", "CDM", 51, 67, 63, 80, 62, 83);
        add(players, "Milan Baroš", "Tchéquia", "ST", "CF", 70, 56, 26, 85, 71, 82);
        add(players, "Djibril Cissé", "França", "ST", "RW", 70, 52, 26, 90, 70, 82);
        add(players, "Peter Crouch", "Inglaterra", "ST", null, 66, 55, 28, 84, 59, 82);
        add(players, "Roque Santa Cruz", "Paraguai", "ST", "CF", 67, 55, 28, 84, 64, 82);
        add(players, "Shaun Wright-Phillips", "Inglaterra", "RW", "RM", 63, 62, 33, 89, 78, 81);
        add(players, "El Hadji Diouf", "Senegal", "RW", "CF", 63, 62, 30, 83, 75, 80);
        add(players, "Andreas Isaksson", "Suécia", "GK", null, 10, 36, 71, 85, 16, 81);
        add(players, "Volkan Demirel", "Turquia", "GK", null, 10, 36, 71, 87, 16, 83);
        add(players, "Cristian Zaccardo", "Itália", "RB", "CB", 41, 56, 65, 78, 55, 79);
        add(players, "Khalid Boulahrouz", "Holanda", "CB", "RB", 34, 54, 68, 84, 48, 79);
        add(players, "Giourkas Seitaridis", "Grécia", "RB", "RWB", 46, 60, 64, 81, 60, 79);
        add(players, "Vicente Rodríguez", "Espanha", "LW", "LM", 66, 69, 36, 87, 81, 85);
        add(players, "Asier del Horno", "Espanha", "LB", "LWB", 48, 60, 65, 82, 61, 80);
        add(players, "Pablo Ibáñez", "Espanha", "CB", null, 32, 54, 67, 84, 46, 80);
        add(players, "Carlos Cuéllar", "Espanha", "CB", "RB", 34, 56, 67, 84, 49, 80);
        add(players, "Mahamadou Diarra", "Mali", "CDM", "CM", 48, 64, 68, 89, 59, 84);
        add(players, "Morten Gamst Pedersen", "Noruega", "LM", "LW", 59, 65, 42, 76, 70, 80);
        add(players, "Brede Hangeland", "Noruega", "CB", null, 33, 57, 69, 88, 48, 82);
        add(players, "Mirel Rădoi", "Romênia", "CB", "CDM", 39, 60, 66, 84, 54, 79);
        add(players, "Răzvan Raț", "Romênia", "LB", "LM", 46, 60, 64, 80, 61, 80);
        add(players, "Daisuke Matsui", "Japão", "CAM", "LM", 53, 62, 32, 68, 69, 75);
        add(players, "Mika Väyrynen", "Finlândia", "CM", "CAM", 50, 61, 46, 69, 61, 74);
        add(players, "Ebi Smolarek", "Polônia", "ST", "RW", 62, 52, 26, 78, 65, 77);
        add(players, "Mladen Petrić", "Croácia", "ST", "CF", 67, 59, 27, 80, 67, 82);
        add(players, "Johan Elmander", "Suécia", "ST", "RW", 64, 55, 28, 83, 63, 79);
        add(players, "Afonso Alves", "Brasil", "ST", null, 67, 50, 25, 79, 62, 79);
        add(players, "Humberto Suazo", "Chile", "ST", "CF", 58, 48, 23, 66, 57, 80);
        add(players, "Mauro Rosales", "Argentina", "RW", "RM", 60, 61, 32, 77, 69, 76);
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
