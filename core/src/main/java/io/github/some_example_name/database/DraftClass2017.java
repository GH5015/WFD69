package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2017: jogadores nascidos em 1999. */
public final class DraftClass2017 {
    private DraftClass2017() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Gianluigi Donnarumma", "Itália", "GK", null, 15, 47, 88, 94, 20, 92);
        add(players, "Declan Rice", "Inglaterra", "CDM", "CM", 51, 69, 74, 94, 63, 89);
        add(players, "Alexander Isak", "Suécia", "ST", null, 81, 59, 29, 89, 81, 88);
        add(players, "Alessandro Bastoni", "Itália", "CB", "LB", 36, 69, 77, 85, 55, 88);
        add(players, "Nico Schlotterbeck", "Alemanha", "CB", null, 34, 66, 71, 85, 55, 87);
        add(players, "Diogo Costa", "Portugal", "GK", null, 9, 38, 75, 85, 17, 87);
        add(players, "Rafael Leão", "Portugal", "LW", "ST", 67, 66, 37, 92, 82, 87);
        add(players, "Matthijs de Ligt", "Holanda", "CB", null, 44, 66, 82, 94, 55, 86);
        add(players, "Kai Havertz", "Alemanha", "CAM", "ST", 73, 82, 40, 81, 93, 86);
        add(players, "Ronald Araújo", "Uruguai", "CB", "RB", 38, 54, 70, 92, 53, 86);
        add(players, "Mile Svilar", "Sérvia", "GK", null, 10, 39, 74, 86, 19, 85);
        add(players, "Reece James", "Inglaterra", "RB", "CM", 52, 63, 74, 93, 68, 85);
        add(players, "Ibrahima Konaté", "França", "CB", null, 38, 54, 73, 92, 53, 85);
        add(players, "Bryan Mbeumo", "Camarões", "RW", "ST", 62, 63, 31, 88, 76, 85);
        add(players, "Matheus Cunha", "Brasil", "CF", "CAM", 74, 72, 28, 71, 86, 85);
        add(players, "Martín Zubimendi", "Espanha", "CDM", "CM", 48, 71, 69, 83, 60, 85);
        add(players, "João Félix", "Portugal", "CF", "CAM", 79, 78, 29, 82, 93, 85);
        add(players, "Cody Gakpo", "Holanda", "LW", "ST", 66, 63, 33, 88, 79, 85);
        add(players, "Boubacar Kamara", "França", "CDM", "CB", 48, 71, 71, 83, 64, 84);
        add(players, "Pedro Porro", "Espanha", "RB", "RWB", 45, 68, 70, 83, 66, 84);
        add(players, "Morten Hjulmand", "Dinamarca", "CDM", "CM", 51, 60, 69, 89, 54, 84);
        add(players, "Edmond Tapsoba", "Burkina Faso", "CB", null, 32, 63, 70, 83, 51, 84);
        add(players, "Moussa Diaby", "França", "RW", "LW", 67, 61, 32, 89, 77, 84);
        add(players, "Omar Marmoush", "Egito", "CF", "LW", 69, 64, 31, 82, 78, 84);
        add(players, "Mason Mount", "Inglaterra", "CAM", "CM", 64, 80, 42, 76, 85, 84);
        add(players, "Donyell Malen", "Holanda", "ST", "RW", 70, 51, 28, 92, 65, 83);
        add(players, "Evan Ndicka", "Costa do Marfim", "CB", "LB", 39, 54, 71, 85, 48, 83);
        add(players, "Francisco Trincão", "Portugal", "CAM", "RW", 62, 73, 32, 70, 86, 83);
        add(players, "Matvey Safonov", "Rússia", "GK", null, 10, 40, 72, 82, 18, 83);
        add(players, "Éderson José", "Brasil", "CM", "CDM", 57, 70, 59, 87, 68, 83);
        add(players, "Christoph Baumgartner", "Áustria", "CAM", "CF", 65, 71, 36, 82, 75, 82);
        add(players, "Rodrigo Zalazar", "Uruguai", "CAM", "CM", 64, 71, 34, 66, 83, 82);
        add(players, "Dani Vivian", "Espanha", "CB", null, 37, 53, 68, 85, 45, 82);
        add(players, "Alessandro Buongiorno", "Itália", "CB", null, 34, 51, 70, 84, 44, 82);
        add(players, "Mateo Retegui", "Itália", "ST", null, 67, 50, 32, 85, 58, 82);
        add(players, "Brahim Díaz", "Marrocos", "CAM", "RW", 67, 76, 37, 73, 85, 82);
        add(players, "Hugo Duro", "Espanha", "ST", "CF", 67, 50, 28, 83, 63, 81);
        add(players, "Mattéo Guendouzi", "França", "CM", "CDM", 56, 77, 59, 81, 72, 81);
        add(players, "Óscar Mingueza", "Espanha", "RB", "CB", 45, 66, 67, 82, 65, 81);
        add(players, "Andriy Lunin", "Ucrânia", "GK", null, 11, 38, 72, 79, 18, 81);
        add(players, "Davide Frattesi", "Itália", "CM", "CAM", 57, 69, 60, 88, 67, 81);
        add(players, "Carlos Augusto", "Brasil", "LB", "CB", 49, 60, 65, 88, 66, 81);
        add(players, "Ferdi Kadıoğlu", "Turquia", "LB", "RB", 52, 67, 68, 80, 74, 81);
        add(players, "Youssouf Fofana", "França", "CDM", "CM", 44, 59, 65, 87, 55, 81);
        add(players, "Noa Lang", "Holanda", "LW", "CAM", 64, 63, 31, 72, 79, 80);
        add(players, "Đorđe Petrović", "Sérvia", "GK", null, 11, 35, 70, 80, 18, 80);
        add(players, "Tyler Adams", "EUA", "CDM", "RB", 49, 61, 65, 90, 61, 80);
        add(players, "Justin Kluivert", "Holanda", "CAM", "LW", 64, 75, 35, 67, 86, 80);
        add(players, "Evanilson", "Brasil", "ST", null, 66, 52, 28, 87, 65, 80);
        add(players, "Trevoh Chalobah", "Inglaterra", "CB", "RB", 37, 53, 68, 81, 45, 80);
        add(players, "Leonardo Balerdi", "Argentina", "CB", null, 35, 60, 68, 78, 48, 80);
        add(players, "Cucho Hernández", "Colômbia", "ST", "CF", 67, 52, 26, 88, 67, 80);
        add(players, "Alexis Saelemaekers", "Bélgica", "RM", "RB", 60, 64, 45, 86, 69, 80);
        add(players, "Mats Wieffer", "Holanda", "CDM", "RB", 47, 58, 65, 81, 53, 80);
        add(players, "Pape Gueye", "Senegal", "CDM", "CM", 49, 60, 67, 85, 53, 80);
        add(players, "Gianluca Scamacca", "Itália", "ST", null, 68, 51, 32, 84, 62, 79);
        add(players, "Samuel Chukwueze", "Nigéria", "RW", null, 63, 62, 29, 73, 79, 79);
        add(players, "Diogo Dalot", "Portugal", "RB", "LB", 47, 57, 66, 88, 63, 79);
        add(players, "Facundo Medina", "Argentina", "CB", "LB", 35, 51, 66, 83, 45, 79);
        add(players, "Nicolò Zaniolo", "Itália", "CAM", "RW", 64, 69, 37, 79, 79, 77);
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
