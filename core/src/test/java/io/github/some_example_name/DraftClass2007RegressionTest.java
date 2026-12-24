package io.github.some_example_name;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Classe de 2007: geração de 1989, sem repetidos em todo o histórico e dentro da curva oficial. */
public final class DraftClass2007RegressionTest {
    private static final int[][] BANDS = {{94, 99}, {89, 91}, {86, 88}, {83, 86}, {82, 84}, {79, 82}};

    public static void main(String[] args) {
        require(DraftClassRepository.hasHistoricalClass(2007), "not registered");
        // Só o nome, sem acentos: grafia ou país diferente não esconde um repetido.
        Map<String, String> used = new HashMap<>();
        for (Club club : new GameDatabase().getClubs())
            for (Player player : club.getSquad()) used.put(key(player), "GameDatabase");
        for (int year = 1970; year < 2007; year++)
            for (Player player : DraftClassRepository.getClassForYear(year)) used.put(key(player), "Draft " + year);

        List<Player> players = DraftClassRepository.getClassForYear(2007);
        require(players.size() == 60, "Expected 60, got " + players.size());
        Map<String, Player> byName = new HashMap<>();
        int previous = 99;
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            int potential = player.getPotential();
            require(player.getAge() == 18, "Age of " + player.getName());
            require(!used.containsKey(key(player)), player.getName() + " already used in " + used.get(key(player)));
            require(byName.put(player.getName(), player) == null, "Duplicate " + player.getName());
            require(potential >= BANDS[i / 10][0] && potential <= BANDS[i / 10][1], "Potential band of " + player.getName());
            require(potential <= previous, "Draft order at " + player.getName());
            require(potential > player.getOverall(), "No room to grow: " + player.getName());
            previous = potential;
        }
        expect(byName, "Gareth Bale", Position.LW, 74, 73, 56, 95, 84, 98);
        expect(byName, "Ivan Perišić", Position.LW, 69, 68, 45, 94, 78, 91);
        expect(byName, "Emiliano Insúa", Position.LB, 49, 63, 66, 86, 66, 79);
        System.out.println("Draft class 2007: 60 unique prospects born in 1989, within the official potential curve OK.");
    }

    private static String key(Player player) {
        return Normalizer.normalize(player.getName(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static void expect(Map<String, Player> players, String name, Position position,
                               int attack, int passing, int defense, int physical, int dribbling, int potential) {
        Player player = players.get(name);
        require(player != null && player.getPrimaryPosition() == position && player.getPotential() == potential
            && player.getTechnicalAttributes().getAtaque() == attack && player.getTechnicalAttributes().getPasse() == passing
            && player.getTechnicalAttributes().getDefesa() == defense && player.getTechnicalAttributes().getFisico() == physical
            && player.getTechnicalAttributes().getDrible() == dribbling, "Bad " + name);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
