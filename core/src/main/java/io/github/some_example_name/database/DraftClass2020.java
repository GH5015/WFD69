package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2020: jogadores nascidos em 2002. O potencial é projeção: a carreira ainda está no começo. */
public final class DraftClass2020 {
    private DraftClass2020() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Pedri", "Espanha", "CM", "CAM", 70, 91, 72, 93, 89, 94);
        add(players, "Nuno Mendes", "Portugal", "LB", "LWB", 60, 74, 79, 95, 80, 91);
        add(players, "Cole Palmer", "Inglaterra", "CAM", "RW", 72, 79, 36, 73, 90, 89);
        add(players, "Hugo Ekitiké", "França", "ST", "CF", 75, 58, 27, 85, 79, 87);
        add(players, "Ryan Gravenberch", "Holanda", "CDM", "CM", 51, 68, 76, 93, 68, 87);
        add(players, "Joško Gvardiol", "Croácia", "CB", "LB", 41, 59, 74, 94, 52, 87);
        add(players, "Bradley Barcola", "França", "LW", "RW", 67, 62, 36, 90, 79, 87);
        add(players, "Jérémy Doku", "Bélgica", "LW", "RW", 72, 69, 35, 82, 87, 87);
        add(players, "Nico Williams", "Espanha", "LW", "RW", 71, 68, 33, 81, 86, 87);
        add(players, "Morgan Rogers", "Inglaterra", "CAM", "LW", 63, 71, 39, 84, 82, 86);
        add(players, "Elliot Anderson", "Inglaterra", "CDM", "CM", 52, 65, 70, 91, 63, 86);
        add(players, "Piero Hincapié", "Equador", "CB", "LB", 37, 58, 73, 92, 53, 85);
        add(players, "Senne Lammens", "Bélgica", "GK", null, 13, 39, 73, 88, 15, 85);
        add(players, "Eduardo Camavinga", "França", "CM", "CDM", 66, 79, 69, 95, 83, 85);
        add(players, "Bart Verbruggen", "Holanda", "GK", null, 11, 38, 77, 85, 17, 85);
        add(players, "Murillo", "Brasil", "CB", null, 36, 53, 72, 88, 47, 84);
        add(players, "Riccardo Calafiori", "Itália", "LB", "CB", 53, 61, 69, 92, 68, 84);
        add(players, "Castello Lukeba", "França", "CB", null, 35, 66, 72, 84, 55, 84);
        add(players, "Tino Livramento", "Inglaterra", "RB", "LB", 52, 62, 71, 93, 66, 84);
        add(players, "Nick Woltemade", "Alemanha", "ST", "CF", 73, 55, 27, 81, 73, 84);
        add(players, "Giuliano Simeone", "Argentina", "RW", "RM", 63, 58, 32, 88, 74, 83);
        add(players, "Karim Adeyemi", "Alemanha", "LW", "ST", 65, 61, 35, 88, 80, 83);
        add(players, "Christos Tzolis", "Grécia", "LW", null, 65, 65, 29, 75, 81, 83);
        add(players, "Maghnes Akliouche", "França", "RW", "CAM", 66, 62, 28, 74, 83, 83);
        add(players, "Nico González Iglesias", "Espanha", "CDM", "CM", 49, 64, 71, 89, 58, 83);
        add(players, "Francisco Conceição", "Portugal", "RW", null, 63, 63, 29, 76, 84, 83);
        add(players, "Jarrad Branthwaite", "Inglaterra", "CB", null, 36, 54, 69, 88, 52, 83);
        add(players, "James Trafford", "Inglaterra", "GK", null, 11, 39, 72, 86, 17, 83);
        add(players, "Mamadou Sangaré", "Mali", "CM", "CDM", 59, 68, 59, 89, 68, 82);
        add(players, "Maximilian Beier", "Alemanha", "ST", "LW", 70, 53, 28, 90, 65, 82);
        add(players, "Noni Madueke", "Inglaterra", "RW", "LW", 63, 63, 28, 76, 84, 82);
        add(players, "Illia Zabarnyi", "Ucrânia", "CB", null, 37, 53, 72, 84, 48, 82);
        add(players, "Gabri Veiga", "Espanha", "CAM", "CM", 67, 73, 33, 70, 84, 82);
        add(players, "Yeremy Pino", "Espanha", "RW", "LW", 66, 63, 31, 76, 86, 82);
        add(players, "Destiny Udogie", "Itália", "LB", "LWB", 54, 62, 70, 93, 68, 82);
        add(players, "Amad Diallo", "Costa do Marfim", "RW", "RM", 66, 64, 30, 73, 82, 82);
        add(players, "Joaquín Panichelli", "Argentina", "ST", null, 71, 51, 30, 83, 62, 82);
        add(players, "Noah Atubolu", "Alemanha", "GK", null, 12, 36, 73, 83, 19, 82);
        add(players, "Ian Maatsen", "Holanda", "LB", "LWB", 47, 61, 67, 89, 65, 81);
        add(players, "Konstantinos Tzolakis", "Grécia", "GK", null, 12, 38, 71, 81, 18, 81);
        add(players, "Anthony Elanga", "Suécia", "RW", "LW", 62, 60, 35, 87, 77, 81);
        add(players, "Malik Tillman", "EUA", "CAM", "CM", 65, 73, 33, 67, 84, 81);
        add(players, "Dango Ouattara", "Burkina Faso", "RW", "ST", 64, 57, 33, 83, 77, 81);
        add(players, "Fisnik Asllani", "Kosovo", "ST", "CF", 72, 57, 25, 74, 72, 81);
        add(players, "Pape Matar Sarr", "Senegal", "CM", "CDM", 59, 71, 61, 89, 72, 81);
        add(players, "Brian Brobbey", "Holanda", "ST", null, 70, 54, 29, 90, 64, 81);
        add(players, "Georgiy Sudakov", "Ucrânia", "CAM", "CM", 64, 77, 37, 70, 81, 81);
        add(players, "Maarten Vandevoordt", "Bélgica", "GK", null, 12, 40, 73, 81, 16, 81);
        add(players, "Daniel Svensson", "Suécia", "LB", "LM", 47, 58, 66, 87, 64, 80);
        add(players, "Gerard Martín", "Espanha", "CB", "LB", 36, 49, 67, 79, 44, 80);
        add(players, "Fábio Silva", "Portugal", "ST", "CF", 74, 60, 24, 81, 75, 80);
        add(players, "Arnaud Kalimuendo", "França", "ST", "CF", 69, 54, 30, 87, 66, 80);
        add(players, "Rômulo Cardoso", "Brasil", "ST", null, 69, 47, 30, 84, 63, 80);
        add(players, "Eduardo Quaresma", "Portugal", "CB", "RB", 36, 53, 66, 86, 47, 80);
        add(players, "Tyler Morton", "Inglaterra", "CDM", "CM", 43, 68, 64, 77, 59, 80);
        add(players, "Enzo Millot", "França", "CAM", "CM", 63, 71, 33, 66, 84, 80);
        add(players, "Luka Sučić", "Croácia", "CM", "CAM", 55, 72, 60, 78, 68, 79);
        add(players, "Ansu Fati", "Espanha", "LW", "ST", 68, 68, 32, 77, 82, 78);
        add(players, "Adam Hložek", "Tchéquia", "ST", "CF", 71, 53, 32, 89, 64, 78);
        add(players, "Giovanni Reyna", "EUA", "CAM", "CM", 63, 74, 33, 66, 84, 76);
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
