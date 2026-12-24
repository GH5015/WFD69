package io.github.some_example_name;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Potencial é o auge real de cada jogador: não há cota por posição na lista e a força varia por geração. */
public final class DraftPotentialBalanceRegressionTest {
    // Homônimos reais, não a mesma pessoa.
    private static final Set<String> NAMESAKES = new HashSet<>(Arrays.asList("ze maria", "luis suarez", "fred",
        "jose maria gimenez", "victor munoz"));

    public static void main(String[] args) throws Exception {
        Map<String, String> used = new HashMap<>();
        // Os reservas ganham nomes sorteados; só os fixos aparecem em todas as criações independentes.
        Set<String> authored = databaseNames();
        for (int sample = 0; sample < 11; sample++) authored.retainAll(databaseNames());
        for (String name : authored) used.put(name, "GameDatabase");
        // Mesma pessoa com o nome escrito de outro jeito.
        require(!authored.contains("hans-georg schwarzenbeck"), "Schwarzenbeck is twice in the initial squads");
        require(DraftClassRepository.getClassForYear(1976).stream().noneMatch(p -> p.getName().equals("Hans-Peter Müller")),
            "Hansi Müller is already in the 1975 class");

        Set<Integer> starsPerClass = new HashSet<>();
        int checked = 0;
        for (int year = 1970; year <= 2026; year++) {
            @SuppressWarnings("unchecked")
            List<Player> real = (List<Player>) Class.forName("io.github.some_example_name.database.DraftClass" + year)
                .getMethod("getPlayers").invoke(null);
            Map<String, Player> delivered = new HashMap<>();
            List<Player> complete = DraftClassRepository.getClassForYear(year);
            requireSorted(year, complete);
            require(complete.size() == real.size(), "Fictional prospects are filling the " + year + " class");
            for (Player player : complete) delivered.put(player.getName(), player);
            int stars = 0;
            for (Player player : real) {
                String label = player.getName() + " (" + year + ")";
                String before = used.put(key(player), "Draft " + year);
                require(before == null || NAMESAKES.contains(key(player)), label + " already used in " + before);
                Player inGame = delivered.get(player.getName());
                require(inGame != null && inGame.getTruePotential() == player.getTruePotential()
                    && inGame.getPotential() == player.getTruePotential(), "Real potential changed for " + label);
                require(player.getTruePotential() >= player.getOverall() + 3, "No room to grow: " + label);
                require(player.getTruePotential() <= 98, "Above the all-time ceiling: " + label);
                if (player.getTruePotential() >= 85) stars++;
                checked++;
            }
            starsPerClass.add(stars);
            for (Player player : complete)
                require(player.getTruePotential() >= player.getOverall(), "Potential below overall: " + player.getName());
        }
        require(starsPerClass.size() >= 8, "Every generation has the same strength: " + starsPerClass);

        // Referências conhecidas: craques acima dos bons, bons acima dos medianos.
        order(1978, "Diego Maradona", "Gary Lineker", "Steve Bruce", "Joachim Löw");
        order(1987, "Dennis Bergkamp", "Antonio Conte", "Gary Speed", "Dean Windass");
        order(1992, "Alessandro Del Piero", "Sylvinho", "Nii Lamptey");
        order(2005, "Lionel Messi", "Luis Suárez", "Dimitri Payet", "Danny Simpson");
        order(2006, "Robert Lewandowski", "Willian", "Kerlon");
        order(2007, "Gareth Bale", "Toby Alderweireld", "Alexandre Pato", "Freddy Adu");

        order(2010, "Neymar", "Koke", "Ahmed Musa");
        order(2016, "Kylian Mbappé", "Jules Koundé", "Musa Barrow");
        order(2020, "Pedri", "Nico Williams", "Ansu Fati");
        order(2025, "Lamine Yamal", "Ethan Nwaneri", "Otto Stange");

        Set<Integer> futureTops = new HashSet<>();
        for (int year = 2027; year < 2067; year++) {
            List<Player> future = DraftClassRepository.getClassForYear(year);
            requireSorted(year, future);
            futureTops.add(future.get(4).getTruePotential());
        }
        require(futureTops.size() >= 5, "Future generations never vary: " + futureTops);
        System.out.println("Draft potential: " + checked + " real players keep their real-life peak, no quotas, "
            + "generations of different strength OK.");
    }

    private static Set<String> databaseNames() {
        Set<String> names = new HashSet<>();
        for (Club club : new GameDatabase().getClubs())
            for (Player player : club.getSquad()) names.add(key(player));
        return names;
    }

    private static void order(int year, String... bestToWorst) {
        Map<String, Integer> potential = new HashMap<>();
        for (Player player : DraftClassRepository.getClassForYear(year)) potential.put(player.getName(), player.getTruePotential());
        for (int i = 1; i < bestToWorst.length; i++)
            require(potential.get(bestToWorst[i - 1]) > potential.get(bestToWorst[i]),
                bestToWorst[i - 1] + " should be above " + bestToWorst[i] + " in " + year);
    }

    private static void requireSorted(int year, List<Player> players) {
        for (int i = 1; i < players.size(); i++)
            require(players.get(i - 1).getTruePotential() >= players.get(i).getTruePotential(), "Order of " + year);
    }

    private static String key(Player player) {
        return Normalizer.normalize(player.getName(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
