package io.github.some_example_name.database;
import io.github.some_example_name.model.*;
import java.util.*;

/** Classe histórica do WFL Draft de 2012: jogadores nascidos em 1994. */
public final class DraftClass2012 {
    private DraftClass2012() { }

    public static List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        // Nome, país, primária, secundária, ATA, PAS, DEF, FIS, DRI, POT.
        add(players, "Bruno Fernandes", "Portugal", "CAM", "CM", 64, 81, 37, 74, 82, 90);
        add(players, "Marquinhos", "Brasil", "CB", "RB", 39, 73, 81, 92, 58, 89);
        add(players, "Bernardo Silva", "Portugal", "CAM", "CM", 67, 77, 35, 74, 88, 89);
        add(players, "Raheem Sterling", "Inglaterra", "LW", "RW", 73, 68, 37, 93, 85, 88);
        add(players, "João Cancelo", "Portugal", "RB", "LB", 56, 68, 73, 88, 75, 88);
        add(players, "Hakan Çalhanoğlu", "Turquia", "CM", "CAM", 61, 84, 66, 87, 75, 87);
        add(players, "Aymeric Laporte", "Espanha", "CB", "LB", 36, 68, 75, 88, 55, 87);
        add(players, "Andrew Robertson", "Escócia", "LB", "LWB", 48, 59, 67, 91, 65, 87);
        add(players, "John Stones", "Inglaterra", "CB", "CDM", 34, 66, 76, 85, 56, 86);
        add(players, "Jordan Pickford", "Inglaterra", "GK", null, 13, 42, 73, 87, 17, 85);
        add(players, "Rodrigo De Paul", "Argentina", "CM", "RM", 58, 77, 59, 82, 75, 85);
        add(players, "Memphis Depay", "Holanda", "CF", "LW", 75, 76, 28, 77, 91, 85);
        add(players, "Matthias Ginter", "Alemanha", "CB", "RB", 38, 56, 74, 89, 51, 84);
        add(players, "Stanislav Lobotka", "Eslováquia", "CDM", "CM", 47, 70, 65, 81, 58, 84);
        add(players, "Domenico Berardi", "Itália", "RW", null, 68, 64, 33, 78, 82, 84);
        add(players, "Marcel Sabitzer", "Áustria", "CM", "CAM", 54, 80, 62, 83, 71, 84);
        add(players, "Mateo Kovačić", "Croácia", "CM", "CDM", 67, 78, 62, 86, 82, 84);
        add(players, "Saúl Ñíguez", "Espanha", "CM", "CDM", 62, 75, 65, 90, 69, 84);
        add(players, "John McGinn", "Escócia", "CM", "CAM", 57, 65, 63, 84, 65, 83);
        add(players, "Amir Rrahmani", "Kosovo", "CB", null, 35, 50, 68, 80, 43, 83);
        add(players, "Corentin Tolisso", "França", "CM", "CDM", 58, 76, 58, 80, 74, 83);
        add(players, "Piotr Zieliński", "Polônia", "CM", "CAM", 54, 77, 62, 82, 70, 83);
        add(players, "Juan Musso", "Argentina", "GK", null, 13, 39, 71, 84, 15, 83);
        add(players, "Leandro Trossard", "Bélgica", "LW", "CAM", 63, 62, 30, 76, 80, 83);
        add(players, "Brice Samba", "França", "GK", null, 11, 36, 69, 78, 17, 83);
        add(players, "Anderson Talisca", "Brasil", "CAM", "ST", 66, 75, 34, 68, 84, 83);
        add(players, "Leandro Paredes", "Argentina", "CDM", "CM", 45, 72, 67, 80, 61, 83);
        add(players, "Robin Gosens", "Alemanha", "LB", "LM", 47, 57, 63, 85, 60, 83);
        add(players, "Kepa Arrizabalaga", "Espanha", "GK", null, 13, 37, 74, 84, 15, 83);
        add(players, "Ivan Provedel", "Itália", "GK", null, 12, 37, 67, 75, 16, 82);
        add(players, "Ricardo Horta", "Portugal", "LW", "CAM", 64, 64, 28, 73, 77, 82);
        add(players, "Emre Can", "Alemanha", "CDM", "CB", 50, 64, 73, 92, 57, 82);
        add(players, "Iñaki Williams", "Gana", "ST", "RW", 69, 50, 26, 87, 63, 82);
        add(players, "Guido Rodríguez", "Argentina", "CDM", "CB", 49, 59, 68, 86, 56, 82);
        add(players, "Federico Bernardeschi", "Itália", "RW", "RM", 66, 63, 28, 73, 82, 82);
        add(players, "Arkadiusz Milik", "Polônia", "ST", "CF", 72, 50, 29, 89, 65, 82);
        add(players, "Lucas Ocampos", "Argentina", "RW", "LW", 64, 60, 31, 85, 77, 82);
        add(players, "Vedat Muriqi", "Kosovo", "ST", null, 65, 46, 27, 82, 60, 82);
        add(players, "Maximilian Arnold", "Alemanha", "CM", "CDM", 57, 77, 59, 79, 73, 82);
        add(players, "Víctor Lindelöf", "Suécia", "CB", "RB", 33, 64, 68, 79, 52, 81);
        add(players, "Yerry Mina", "Colômbia", "CB", null, 34, 49, 70, 83, 46, 81);
        add(players, "Denis Bouanga", "Gabão", "LW", "RW", 59, 56, 30, 77, 69, 81);
        add(players, "Gerard Deulofeu", "Espanha", "RW", "LW", 66, 65, 32, 77, 85, 81);
        add(players, "Christian Nørgaard", "Dinamarca", "CDM", "CB", 46, 59, 65, 81, 53, 81);
        add(players, "Óliver Torres", "Espanha", "CM", "CAM", 63, 75, 59, 78, 79, 80);
        add(players, "Eric Dier", "Inglaterra", "CB", "CDM", 37, 54, 70, 84, 48, 80);
        add(players, "Miguel Almirón", "Paraguai", "RW", "CAM", 62, 58, 29, 85, 71, 80);
        add(players, "Jefferson Lerma", "Colômbia", "CDM", "CB", 48, 60, 66, 82, 53, 80);
        add(players, "Valentin Rongier", "França", "CDM", "CM", 43, 69, 62, 79, 59, 80);
        add(players, "Odysseas Vlachodimos", "Grécia", "GK", null, 11, 40, 69, 83, 18, 80);
        add(players, "Emerson Palmieri", "Itália", "LB", "LWB", 48, 58, 65, 84, 60, 79);
        add(players, "Reinildo Mandava", "Moçambique", "LB", "CB", 46, 53, 64, 80, 58, 79);
        add(players, "Michael Gregoritsch", "Áustria", "ST", "CAM", 68, 48, 32, 81, 61, 79);
        add(players, "Bruma", "Portugal", "LW", "RW", 63, 63, 30, 76, 83, 78);
        add(players, "M'Baye Niang", "Senegal", "ST", "LW", 70, 54, 28, 89, 66, 78);
        add(players, "Bruno Petković", "Croácia", "ST", "CF", 66, 53, 24, 73, 67, 78);
        add(players, "Paul Onuachu", "Nigéria", "ST", null, 64, 44, 28, 78, 56, 78);
        add(players, "Morgan Sanson", "França", "CM", "CAM", 56, 68, 56, 87, 64, 78);
        add(players, "Nathan Redmond", "Inglaterra", "RW", "LW", 61, 58, 31, 82, 73, 77);
        add(players, "Philip Zinckernagel", "Dinamarca", "RW", "LW", 59, 59, 27, 65, 74, 77);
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
