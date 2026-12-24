package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2019: jogadores nascidos em 2001. */
public final class DraftClass2019 {
    private DraftClass2019() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Michael Olise", "França", "RW", "CAM", 70, 69, 31, 85, 90, 91);
        add(players, "Khvicha Kvaratskhelia", "Geórgia", "LW", null, 70, 69, 32, 83, 88, 90);
        add(players, "William Saliba", "França", "CB", null, 39, 70, 79, 89, 58, 90);
        add(players, "Bukayo Saka", "Inglaterra", "RW", "LW", 75, 70, 36, 95, 88, 90);
        add(players, "Willian Pacho", "Equador", "CB", null, 41, 58, 74, 90, 52, 88);
        add(players, "Moisés Caicedo", "Equador", "CDM", "CM", 55, 66, 77, 93, 61, 88);
        add(players, "Joan García", "Espanha", "GK", null, 12, 40, 76, 87, 18, 88);
        add(players, "Enzo Fernández", "Argentina", "CM", "CDM", 59, 81, 64, 86, 76, 87);
        add(players, "Rodrygo", "Brasil", "RW", "LW", 69, 70, 31, 82, 89, 86);
        add(players, "Jurriën Timber", "Holanda", "RB", "CB", 54, 64, 74, 94, 69, 85);
        add(players, "João Pedro Junqueira", "Brasil", "CF", "ST", 74, 74, 31, 76, 90, 85);
        add(players, "Micky van de Ven", "Holanda", "CB", "LB", 39, 56, 70, 92, 54, 85);
        add(players, "Eric García", "Espanha", "CB", "RB", 34, 64, 74, 85, 56, 84);
        add(players, "Angelo Stiller", "Alemanha", "CDM", "CM", 49, 70, 70, 82, 60, 84);
        add(players, "Álex Baena", "Espanha", "CAM", "LW", 60, 79, 37, 73, 80, 84);
        add(players, "Mason Greenwood", "Inglaterra", "RW", "ST", 68, 66, 30, 82, 90, 84);
        add(players, "Anthony Gordon", "Inglaterra", "LW", null, 66, 62, 36, 88, 79, 84);
        add(players, "Lucas Chevalier", "França", "GK", null, 9, 39, 73, 88, 17, 84);
        add(players, "Gabriel Martinelli", "Brasil", "LW", "ST", 68, 63, 35, 91, 80, 84);
        add(players, "Ismael Saibari", "Marrocos", "CAM", "CM", 66, 69, 41, 80, 78, 83);
        add(players, "James Garner", "Inglaterra", "CM", "CDM", 56, 75, 59, 77, 68, 82);
        add(players, "Igor Thiago", "Brasil", "ST", null, 69, 47, 29, 83, 61, 82);
        add(players, "Amadou Onana", "Bélgica", "CDM", "CM", 49, 64, 68, 90, 54, 82);
        add(players, "Khéphren Thuram", "França", "CM", "CDM", 59, 70, 64, 89, 72, 82);
        add(players, "Manu Koné", "França", "CM", "CDM", 58, 71, 60, 91, 71, 82);
        add(players, "Rayan Aït-Nouri", "Argélia", "LB", "LWB", 51, 61, 66, 92, 68, 82);
        add(players, "Charles De Ketelaere", "Bélgica", "CAM", "CF", 67, 76, 34, 72, 88, 82);
        add(players, "Malick Thiaw", "Alemanha", "CB", null, 37, 52, 69, 90, 48, 82);
        add(players, "Abde Ezzalzouli", "Marrocos", "LW", null, 62, 61, 28, 73, 81, 82);
        add(players, "Nicolas Seiwald", "Áustria", "CDM", "CM", 50, 62, 66, 88, 61, 81);
        add(players, "Gonçalo Inácio", "Portugal", "CB", "LB", 34, 65, 70, 82, 51, 81);
        add(players, "Curtis Jones", "Inglaterra", "CM", "CAM", 55, 77, 60, 79, 69, 81);
        add(players, "Anatoliy Trubin", "Ucrânia", "GK", null, 9, 40, 73, 82, 17, 81);
        add(players, "Gonçalo Ramos", "Portugal", "ST", null, 69, 54, 26, 91, 69, 81);
        add(players, "Miguel Gutiérrez", "Espanha", "LB", "LWB", 46, 69, 67, 82, 66, 81);
        add(players, "Johnny Cardoso", "EUA", "CDM", "CM", 46, 64, 66, 88, 58, 81);
        add(players, "Alan Varela", "Argentina", "CDM", "CM", 44, 67, 69, 80, 61, 81);
        add(players, "Lee Kang-in", "Coreia do Sul", "RW", "CAM", 68, 66, 29, 74, 82, 81);
        add(players, "Takefusa Kubo", "Japão", "RW", "CAM", 67, 65, 30, 78, 84, 81);
        add(players, "Neco Williams", "País de Gales", "RB", "LB", 49, 58, 69, 92, 60, 81);
        add(players, "Folarin Balogun", "EUA", "ST", null, 71, 50, 26, 91, 67, 81);
        add(players, "Elia Caprile", "Itália", "GK", null, 9, 35, 71, 80, 19, 81);
        add(players, "Carlos Romero", "Espanha", "LB", "LM", 46, 56, 67, 87, 64, 81);
        add(players, "Bafodé Diakité", "França", "CB", "RB", 34, 54, 67, 86, 49, 80);
        add(players, "Nathan Collins", "Irlanda", "CB", null, 37, 49, 70, 83, 45, 80);
        add(players, "Odilon Kossounou", "Costa do Marfim", "CB", "RB", 37, 50, 67, 87, 48, 80);
        add(players, "Kevin Schade", "Alemanha", "LW", "ST", 63, 58, 33, 85, 72, 80);
        add(players, "Geny Catamo", "Moçambique", "RW", "RB", 61, 58, 31, 85, 72, 80);
        add(players, "Quinten Timber", "Holanda", "CM", "CDM", 57, 68, 59, 86, 67, 80);
        add(players, "Crysencio Summerville", "Holanda", "LW", "RW", 61, 63, 30, 71, 79, 79);
        add(players, "Brennan Johnson", "País de Gales", "RW", "LW", 62, 58, 32, 85, 74, 79);
        add(players, "Nicolò Rovella", "Itália", "CDM", "CM", 44, 70, 63, 76, 61, 79);
        add(players, "Samuele Ricci", "Itália", "CM", "CDM", 52, 75, 59, 75, 68, 79);
        add(players, "Thiago Almada", "Argentina", "CAM", "LW", 64, 73, 34, 71, 83, 79);
        add(players, "Nicolò Fagioli", "Itália", "CM", "CAM", 53, 75, 56, 76, 68, 77);
        add(players, "Largie Ramazani", "Bélgica", "LW", "RW", 61, 61, 26, 70, 75, 77);
        add(players, "Quilindschy Hartman", "Holanda", "LB", "LWB", 47, 55, 63, 84, 57, 76);
        add(players, "Can Bozdoğan", "Alemanha", "CM", null, 52, 71, 57, 72, 63, 75);
        add(players, "Armel Bella-Kotchap", "Alemanha", "CB", null, 35, 48, 65, 82, 46, 73);
        add(players, "Armando Broja", "Albânia", "ST", null, 68, 50, 28, 83, 58, 73);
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
