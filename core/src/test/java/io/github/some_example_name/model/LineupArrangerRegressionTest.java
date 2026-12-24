package io.github.some_example_name.model;

import io.github.some_example_name.database.GameDatabase;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Mudar a formação mantém os onze e leva cada um ao espaço em que rende mais. */
public final class LineupArrangerRegressionTest {
    public static void main(String[] args) {
        List<Club> clubs = new GameDatabase().getClubs();
        for (Club club : clubs.subList(0, 6)) {
            club.setFormation(Formation.F_433);
            club.autoSelectXI();
            Set<Player> eleven = new HashSet<>(club.getTacticsMap().values());
            for (Formation formation : Formation.values()) {
                int untouched = total(club.getTacticsMap(), formation);
                LineupArranger.changeFormation(club, formation);
                check(club.getFormation() == formation, "Formação não aplicada");
                check(new HashSet<>(club.getTacticsMap().values()).equals(eleven), "Os titulares mudaram em " + formation);
                check(total(club.getTacticsMap(), formation) >= untouched, "Redistribuir piorou o time em " + formation);
                check("GK".equals(club.getTacticsMap().get(0).getPosition()), "Goleiro fora do gol em " + formation);
            }
        }
        // Com dez, o goleiro continua no gol e sobra exatamente uma vaga.
        Club club = clubs.get(0);
        club.assignPlayerToSlot(10, null);
        LineupArranger.changeFormation(club, Formation.F_442);
        check(club.getTacticsMap().size() == 10 && club.getTacticsMap().get(0) != null, "Dez jogadores mal distribuídos");
        LineupArranger.changeFormation(club, Formation.F_532);
        check(club.getTacticsMap().size() == 10, "A vaga do expulso foi preenchida");
        System.out.println("Lineup arranger: same eleven, best slots and ten men OK.");
    }

    private static int total(Map<Integer, Player> lineup, Formation formation) {
        int total = 0;
        for (Map.Entry<Integer, Player> entry : lineup.entrySet()) {
            total += entry.getValue().getEffectiveOverallForPosition(formation.getPositionSlots().get(entry.getKey()));
        }
        return total;
    }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
