package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2009: jogadores nascidos em 1991. */
public final class DraftClass2009 {
    private DraftClass2009() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Kevin De Bruyne", "Bélgica", "CAM", "CM", 71, 88, 40, 80, 87, 93);
        add(players, "Eden Hazard", "Bélgica", "LW", "CAM", 75, 72, 36, 86, 92, 92);
        add(players, "Virgil van Dijk", "Holanda", "CB", null, 37, 52, 71, 83, 46, 91);
        add(players, "Antoine Griezmann", "França", "CF", "ST", 75, 75, 27, 77, 92, 90);
        add(players, "N'Golo Kanté", "França", "CDM", "CM", 47, 59, 65, 83, 57, 90);
        add(players, "Roberto Firmino", "Brasil", "CF", "CAM", 76, 72, 27, 75, 90, 89);
        add(players, "Kalidou Koulibaly", "Senegal", "CB", null, 38, 57, 73, 88, 47, 89);
        add(players, "Thiago Alcântara", "Espanha", "CM", "CDM", 63, 85, 64, 89, 77, 89);
        add(players, "James Rodríguez", "Colômbia", "CAM", "LW", 67, 83, 42, 80, 88, 88);
        add(players, "Lorenzo Insigne", "Itália", "LW", "CF", 66, 66, 29, 78, 84, 87);
        add(players, "Alex Sandro", "Brasil", "LB", "LM", 50, 63, 71, 92, 70, 86);
        add(players, "Yassine Bounou", "Marrocos", "GK", null, 13, 39, 75, 87, 18, 86);
        add(players, "Joël Matip", "Camarões", "CB", null, 37, 55, 75, 90, 48, 85);
        add(players, "Stefan Savić", "Montenegro", "CB", "RB", 39, 56, 73, 88, 50, 85);
        add(players, "Iñigo Martínez", "Espanha", "CB", null, 36, 67, 72, 83, 54, 85);
        add(players, "Danilo da Silva", "Brasil", "RB", "CB", 49, 63, 70, 92, 63, 84);
        add(players, "Kostas Manolas", "Grécia", "CB", null, 34, 53, 70, 88, 48, 84);
        add(players, "Oscar dos Santos", "Brasil", "CAM", "CM", 68, 76, 36, 74, 89, 84);
        add(players, "Duván Zapata", "Colômbia", "ST", null, 70, 50, 30, 89, 62, 84);
        add(players, "Andrej Kramarić", "Croácia", "CF", "ST", 71, 69, 28, 72, 89, 84);
        add(players, "Alessandro Florenzi", "Itália", "RB", "RM", 48, 59, 68, 90, 64, 83);
        add(players, "Xherdan Shaqiri", "Suíça", "RW", "CAM", 67, 66, 33, 75, 84, 83);
        add(players, "Luis Muriel", "Colômbia", "ST", "CF", 74, 56, 27, 82, 77, 83);
        add(players, "Danilo Pereira", "Portugal", "CDM", "CB", 49, 62, 70, 87, 55, 83);
        add(players, "Sergio Canales", "Espanha", "CM", "CAM", 59, 78, 61, 83, 75, 83);
        add(players, "Fabian Schär", "Suíça", "CB", null, 34, 60, 69, 79, 51, 82);
        add(players, "Pascal Groß", "Alemanha", "CM", "CDM", 54, 72, 56, 76, 68, 82);
        add(players, "Thomas Meunier", "Bélgica", "RB", "RWB", 45, 54, 64, 85, 56, 82);
        add(players, "Marten de Roon", "Holanda", "CDM", "CM", 47, 60, 64, 84, 53, 82);
        add(players, "Marc Bartra", "Espanha", "CB", null, 36, 61, 71, 81, 53, 82);
        add(players, "Ante Budimir", "Croácia", "ST", null, 65, 51, 28, 80, 58, 82);
        add(players, "Adem Ljajić", "Sérvia", "CAM", "LW", 65, 75, 35, 70, 84, 82);
        add(players, "Chris Wood", "Nova Zelândia", "ST", null, 71, 49, 28, 84, 63, 81);
        add(players, "Roberto Pereyra", "Argentina", "CM", "CAM", 58, 72, 56, 76, 76, 81);
        add(players, "Victor Wanyama", "Quênia", "CDM", "CM", 46, 60, 69, 86, 54, 81);
        add(players, "Aïssa Mandi", "Argélia", "CB", "RB", 32, 62, 68, 76, 52, 81);
        add(players, "Łukasz Skorupski", "Polônia", "GK", null, 9, 36, 71, 81, 18, 81);
        add(players, "Marcel Halstenberg", "Alemanha", "LB", "CB", 47, 60, 67, 82, 57, 81);
        add(players, "Salem Al-Dawsari", "Arábia Saudita", "LW", "RW", 61, 62, 29, 71, 80, 80);
        add(players, "Nathaniel Clyne", "Inglaterra", "RB", null, 48, 57, 67, 91, 63, 80);
        add(players, "Nemanja Gudelj", "Sérvia", "CDM", "CB", 45, 62, 68, 82, 53, 80);
        add(players, "Cenk Tosun", "Turquia", "ST", null, 66, 52, 28, 84, 61, 79);
        add(players, "Ricardo Goulart", "Brasil", "CAM", "ST", 61, 70, 28, 63, 79, 79);
        add(players, "Jordan Ayew", "Gana", "ST", "LW", 65, 52, 28, 87, 66, 79);
        add(players, "Clément Grenier", "França", "CAM", "CM", 60, 76, 34, 69, 75, 79);
        add(players, "Florian Lejeune", "França", "CB", null, 34, 60, 65, 75, 51, 79);
        add(players, "Mattia Destro", "Itália", "ST", null, 68, 51, 29, 87, 65, 78);
        add(players, "Martín Montoya", "Espanha", "RB", "LB", 47, 56, 64, 89, 60, 78);
        add(players, "Davide Santon", "Itália", "RB", "LB", 50, 61, 71, 92, 65, 77);
        add(players, "Emre Çolak", "Turquia", "CAM", "CM", 61, 70, 31, 67, 80, 77);
        add(players, "Facundo Ferreyra", "Argentina", "ST", null, 66, 50, 27, 82, 60, 77);
        add(players, "Ahmed Hegazi", "Egito", "CB", null, 35, 47, 67, 79, 43, 77);
        add(players, "Gaël Kakuta", "França", "LW", "CAM", 65, 63, 28, 76, 82, 77);
        add(players, "Łukasz Teodorczyk", "Polônia", "ST", null, 66, 47, 28, 84, 58, 77);
        add(players, "Fabio Borini", "Itália", "ST", "LW", 67, 50, 29, 83, 64, 76);
        add(players, "Timothée Kolodziejczak", "França", "CB", "LB", 35, 48, 66, 78, 42, 76);
        add(players, "Mathew Leckie", "Austrália", "RW", "LM", 57, 56, 31, 78, 71, 76);
        add(players, "Steven Caulker", "Inglaterra", "CB", null, 34, 49, 66, 83, 46, 75);
        add(players, "Renato Ibarra", "Equador", "RM", "RW", 56, 58, 45, 84, 67, 75);
        add(players, "Nélson Oliveira", "Portugal", "ST", null, 63, 48, 27, 83, 62, 74);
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
