package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classe histórica do WFL Draft de 1977. */
public final class DraftClass1977 {

    private DraftClass1977() {
    }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();

        // Nome, país, primária, secundária, idade, ATA, PAS, DEF, FIS, DRI, POT.
        players.add(createPlayer("Bernd Schuster", "Alemanha Ocidental", Position.CM, Position.CAM, 18, 63, 77, 61, 80, 78, 90));
        players.add(createPlayer("Anatoliy Demyanenko", "URSS", Position.LB, Position.LM, 18, 51, 66, 71, 85, 70, 86));
        players.add(createPlayer("Ramón Díaz", "Argentina", Position.ST, Position.CF, 18, 72, 59, 27, 81, 74, 86));
        players.add(createPlayer("Walter Schachner", "Áustria", Position.ST, null, 20, 73, 57, 28, 87, 71, 83));
        players.add(createPlayer("Vagiz Khidiyatullin", "URSS", Position.CB, Position.CDM, 18, 41, 62, 72, 84, 57, 83));
        players.add(createPlayer("Jean-François Domergue", "França", Position.LB, Position.CB, 20, 45, 62, 70, 81, 60, 79));
        players.add(createPlayer("José María Giménez", "Uruguai", Position.CM, null, 19, 52, 63, 53, 73, 63, 73));
        players.add(createPlayer("Rubén Paz", "Uruguai", Position.CAM, Position.CM, 18, 63, 75, 39, 73, 81, 85));
        players.add(createPlayer("Juan Ramón Carrasco", "Uruguai", Position.CAM, Position.CF, 21, 68, 74, 34, 75, 82, 82));
        players.add(createPlayer("Hugo de León", "Uruguai", Position.CB, null, 19, 40, 62, 76, 87, 55, 86));
        players.add(createPlayer("Alberto Bica", "Uruguai", Position.CM, Position.CAM, 19, 54, 65, 45, 70, 67, 74));
        players.add(createPlayer("Waldemar Victorino", "Uruguai", Position.ST, null, 21, 74, 55, 28, 85, 66, 81));
        players.add(createPlayer("Venancio Ramos", "Uruguai", Position.RW, Position.ST, 18, 67, 61, 31, 79, 77, 81));
        players.add(createPlayer("Zé Sérgio", "Brasil", Position.LW, null, 20, 68, 66, 32, 80, 83, 83));
        players.add(createPlayer("Jorginho Putinatti", "Brasil", Position.CAM, Position.LW, 18, 57, 67, 35, 71, 75, 80));
        players.add(createPlayer("Baltazar", "Brasil", Position.ST, null, 18, 67, 50, 26, 80, 63, 80));
        players.add(createPlayer("Michel Preud'homme", "Bélgica", Position.GK, null, 18, 14, 41, 77, 89, 18, 88));
        players.add(createPlayer("Fernando Chalana", "Portugal", Position.LW, Position.LM, 18, 71, 71, 32, 80, 89, 86));
        players.add(createPlayer("Fyodor Cherenkov", "URSS", Position.CAM, Position.CM, 18, 67, 75, 37, 74, 86, 85));
        players.add(createPlayer("Badou Zaki", "Marrocos", Position.GK, null, 18, 10, 40, 73, 81, 17, 84));
        players.add(createPlayer("Erwin Vandenbergh", "Bélgica", Position.ST, null, 18, 72, 54, 31, 89, 66, 83));
        players.add(createPlayer("Glenn Hysén", "Suécia", Position.CB, null, 18, 36, 54, 70, 85, 48, 83));
        players.add(createPlayer("Blaž Slišković", "Iugoslávia", Position.CAM, Position.CM, 18, 64, 75, 34, 70, 84, 82));
        players.add(createPlayer("Francisco José Carrasco", "Espanha", Position.RW, Position.LW, 18, 64, 65, 28, 73, 83, 82));
        players.add(createPlayer("Ricardo Gallego", "Espanha", Position.CM, Position.CDM, 18, 55, 75, 58, 78, 69, 82));
        players.add(createPlayer("Thomas Ravelli", "Suécia", Position.GK, null, 18, 9, 34, 71, 80, 19, 82));
        players.add(createPlayer("Gilmar Rinaldi", "Brasil", Position.GK, null, 18, 12, 38, 71, 80, 16, 81));
        players.add(createPlayer("Kevin Sheedy", "Irlanda", Position.LM, Position.CM, 18, 56, 71, 48, 77, 76, 82));
        players.add(createPlayer("Marcos Alonso", "Espanha", Position.RW, Position.LW, 18, 60, 59, 33, 86, 74, 80));
        players.add(createPlayer("Viktor Chanov", "URSS", Position.GK, null, 18, 10, 38, 71, 81, 18, 81));
        players.add(createPlayer("Andrzej Buncol", "Polônia", Position.CM, Position.CAM, 18, 55, 75, 59, 74, 66, 80));
        players.add(createPlayer("Juary", "Brasil", Position.ST, Position.RW, 18, 68, 52, 25, 87, 64, 79));
        players.add(createPlayer("Derek Statham", "Inglaterra", Position.LB, null, 18, 48, 61, 65, 88, 66, 79));
        players.add(createPlayer("Manuel Negrete", "México", Position.LM, Position.CAM, 18, 59, 67, 43, 76, 76, 80));
        players.add(createPlayer("Wolfgang Rolff", "Alemanha Ocidental", Position.CDM, Position.CM, 18, 43, 58, 64, 82, 55, 79));
        players.add(createPlayer("Biro-Biro", "Brasil", Position.CDM, Position.CM, 18, 46, 58, 66, 83, 58, 78));
        players.add(createPlayer("Marcel Coraș", "Romênia", Position.ST, Position.LW, 18, 66, 49, 27, 85, 62, 79));
        players.add(createPlayer("Sergei Gotsmanov", "URSS", Position.RM, Position.CM, 18, 57, 58, 47, 82, 68, 78));
        players.add(createPlayer("René Müller", "Alemanha Oriental", Position.GK, null, 18, 8, 34, 69, 77, 14, 79));
        players.add(createPlayer("Andrzej Iwan", "Polônia", Position.ST, Position.CAM, 18, 72, 57, 25, 76, 71, 78));
        players.add(createPlayer("Chaabane Merzekane", "Argélia", Position.RB, Position.RWB, 18, 46, 54, 67, 87, 61, 78));
        players.add(createPlayer("Ramón Calderé", "Espanha", Position.RM, Position.CM, 18, 55, 60, 44, 81, 66, 77));
        players.add(createPlayer("Michel Valke", "Holanda", Position.CM, null, 18, 52, 72, 54, 75, 66, 77));
        players.add(createPlayer("Daniel Xuereb", "França", Position.ST, null, 18, 65, 49, 31, 80, 56, 76));

        return players;
    }

    private static Player createPlayer(
        String name,
        String nationality,
        Position primaryPosition,
        Position secondaryPosition,
        int age,
        int attack,
        int passing,
        int defense,
        int physical,
        int dribbling,
        int potential
    ) {
        Map<String, Integer> attributes = new HashMap<>();
        attributes.put("ataque", attack);
        attributes.put("passe", passing);
        attributes.put("defesa", defense);
        attributes.put("fisico", physical);
        attributes.put("drible", dribbling);

        double salary = 8_000d + Math.max(0, potential - 78) * 800d;
        return new Player(
            name,
            nationality,
            primaryPosition,
            secondaryPosition,
            age,
            new TechnicalAttributes(attributes),
            potential,
            salary
        );
    }
}
