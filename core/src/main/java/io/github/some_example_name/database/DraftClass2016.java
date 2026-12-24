package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2016: jogadores nascidos em 1998. */
public final class DraftClass2016 {
    private DraftClass2016() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Kylian Mbappé", "França", "ST", "LW", 92, 68, 36, 95, 87, 95);
        add(players, "Achraf Hakimi", "Marrocos", "RB", "RWB", 57, 69, 81, 94, 73, 90);
        add(players, "Federico Valverde", "Uruguai", "CM", "RB", 66, 76, 68, 94, 79, 90);
        add(players, "Martin Ødegaard", "Noruega", "CAM", "CM", 68, 88, 44, 82, 89, 88);
        add(players, "Victor Osimhen", "Nigéria", "ST", null, 75, 57, 32, 94, 74, 88);
        add(players, "Dayot Upamecano", "França", "CB", null, 38, 58, 75, 93, 55, 87);
        add(players, "Viktor Gyökeres", "Suécia", "ST", null, 68, 53, 30, 87, 62, 87);
        add(players, "Jules Koundé", "França", "RB", "CB", 53, 63, 73, 94, 65, 87);
        add(players, "Alexis Mac Allister", "Argentina", "CM", "CAM", 56, 79, 61, 84, 76, 87);
        add(players, "Trent Alexander-Arnold", "Inglaterra", "RB", "CM", 54, 75, 75, 92, 72, 87);
        add(players, "Éder Militão", "Brasil", "CB", "RB", 38, 56, 75, 91, 52, 87);
        add(players, "Cristian Romero", "Argentina", "CB", null, 40, 54, 75, 88, 48, 87);
        add(players, "Marc Cucurella", "Espanha", "LB", "CB", 54, 64, 69, 92, 69, 86);
        add(players, "Tijjani Reijnders", "Holanda", "CM", "CAM", 60, 69, 63, 92, 70, 85);
        add(players, "Dani Olmo", "Espanha", "CAM", "LW", 69, 77, 37, 73, 87, 85);
        add(players, "Eberechi Eze", "Inglaterra", "CAM", "LW", 66, 73, 34, 67, 85, 85);
        add(players, "Lisandro Martínez", "Argentina", "CB", "LB", 36, 53, 71, 89, 49, 85);
        add(players, "Manuel Locatelli", "Itália", "CDM", "CM", 49, 73, 69, 84, 63, 84);
        add(players, "Christian Pulisic", "EUA", "RW", "LW", 70, 67, 32, 81, 87, 84);
        add(players, "Douglas Luiz", "Brasil", "CM", "CDM", 59, 77, 60, 81, 74, 84);
        add(players, "David Raum", "Alemanha", "LB", "LWB", 46, 58, 65, 88, 65, 83);
        add(players, "Exequiel Palacios", "Argentina", "CM", "CDM", 56, 77, 61, 83, 74, 83);
        add(players, "Vangelis Pavlidis", "Grécia", "ST", null, 71, 50, 29, 87, 64, 83);
        add(players, "Pedro Gonçalves", "Portugal", "CAM", "LW", 63, 75, 32, 67, 84, 83);
        add(players, "Roger Ibañez", "Brasil", "CB", null, 37, 52, 66, 88, 50, 82);
        add(players, "Matheus Nunes", "Portugal", "CM", "RB", 57, 67, 56, 86, 65, 82);
        add(players, "Ismaïla Sarr", "Senegal", "RW", "ST", 65, 61, 33, 88, 74, 82);
        add(players, "Joey Veerman", "Holanda", "CM", "CDM", 56, 74, 60, 76, 71, 82);
        add(players, "Weston McKennie", "EUA", "CM", "RB", 60, 69, 60, 90, 70, 81);
        add(players, "Merih Demiral", "Turquia", "CB", null, 39, 51, 69, 87, 48, 81);
        add(players, "Ritsu Dōan", "Japão", "RW", "RB", 66, 60, 30, 75, 79, 81);
        add(players, "Caoimhín Kelleher", "Irlanda", "GK", null, 10, 37, 70, 79, 15, 81);
        add(players, "Andrei Rațiu", "Romênia", "RB", "RWB", 46, 56, 63, 88, 57, 81);
        add(players, "Kiernan Dewsbury-Hall", "Inglaterra", "CM", "CAM", 52, 73, 56, 72, 66, 81);
        add(players, "Juan Foyth", "Argentina", "CB", "RB", 35, 50, 71, 82, 47, 80);
        add(players, "Sander Berge", "Noruega", "CDM", "CM", 47, 62, 68, 87, 58, 80);
        add(players, "Kerem Aktürkoğlu", "Turquia", "LW", "CAM", 60, 58, 26, 71, 76, 80);
        add(players, "Kevin Danso", "Áustria", "CB", null, 37, 50, 69, 84, 48, 80);
        add(players, "Armand Laurienté", "França", "LW", null, 60, 59, 28, 72, 78, 80);
        add(players, "Ermedin Demirović", "Bósnia", "ST", "CF", 66, 52, 32, 84, 62, 80);
        add(players, "Valentín Castellanos", "Argentina", "ST", null, 67, 51, 26, 85, 64, 80);
        add(players, "Federico Gatti", "Itália", "CB", null, 33, 43, 62, 73, 40, 80);
        add(players, "Anton Stach", "Alemanha", "CDM", "CM", 45, 57, 66, 79, 51, 80);
        add(players, "Teun Koopmeiners", "Holanda", "CM", "CAM", 56, 73, 59, 75, 68, 79);
        add(players, "Pervis Estupiñán", "Equador", "LB", "LWB", 45, 59, 63, 87, 62, 79);
        add(players, "Houssem Aouar", "Argélia", "CM", "CAM", 62, 71, 56, 78, 77, 79);
        add(players, "Rubén Vargas", "Suíça", "LW", null, 61, 61, 26, 71, 77, 79);
        add(players, "Dodô", "Brasil", "RB", "RWB", 46, 57, 64, 90, 63, 79);
        add(players, "Ayase Ueda", "Japão", "ST", null, 65, 45, 26, 80, 59, 79);
        add(players, "Yangel Herrera", "Venezuela", "CM", "CDM", 58, 70, 62, 87, 64, 79);
        add(players, "Nicolás Domínguez", "Argentina", "CM", "CDM", 57, 66, 61, 83, 67, 79);
        add(players, "Danilho Doekhi", "Holanda", "CB", null, 35, 50, 68, 80, 44, 79);
        add(players, "Anders Dreyer", "Dinamarca", "RW", "CAM", 62, 59, 27, 70, 77, 79);
        add(players, "Ridle Baku", "Alemanha", "RB", "RM", 45, 57, 66, 88, 62, 79);
        add(players, "Randal Kolo Muani", "França", "ST", "LW", 64, 50, 27, 87, 65, 78);
        add(players, "Aaron Ramsdale", "Inglaterra", "GK", null, 10, 38, 68, 82, 14, 78);
        add(players, "Philipp Köhn", "Suíça", "GK", null, 8, 37, 69, 76, 18, 78);
        add(players, "Musa Barrow", "Gâmbia", "LW", "ST", 58, 56, 33, 81, 74, 78);
        add(players, "Kristoffer Ajer", "Noruega", "CB", "RB", 36, 50, 64, 85, 49, 78);
        add(players, "Jon Moncayola", "Espanha", "CM", "CDM", 57, 67, 57, 84, 67, 78);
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
