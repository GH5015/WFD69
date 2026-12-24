package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;

import java.util.ArrayList;
import java.util.List;

/** O craque lidera a artilharia sem monopolizar os gols, e atacantes também dão passes. */
public final class ScorerSpreadRegressionTest {
    public static void main(String[] args) {
        GameDatabase database = new GameDatabase();
        League league = new League("Teste", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        List<Club> clubs = league.getClubs();
        MatchEngine engine = new MatchEngine(league);
        int matches = 0;
        // Três turnos de ida e volta: amostra grande o bastante para não oscilar.
        for (int round = 0; round < 3; round++) {
            for (Club home : clubs) {
                for (Club away : clubs) {
                    if (home == away) continue;
                    for (Club club : new Club[]{home, away}) {
                        for (Player player : club.getSquad()) {
                            player.recover(30, 1d);
                            player.recoverFromInjury(200);
                        }
                    }
                    engine.simulate(new Match(home, away));
                    matches++;
                }
            }
        }

        int goals = 0, assists = 0, forwardAssists = 0, supportGoals = 0;
        double highestShare = 0d;
        List<String> monopolies = new ArrayList<>();
        for (Club club : clubs) {
            int total = 0, best = 0, scorers = 0;
            for (Player player : club.getSquad()) {
                int scored = player.getSeasonGoals();
                total += scored;
                best = Math.max(best, scored);
                if (scored > 0) scorers++;
                goals += scored;
                assists += player.getSeasonAssists();
                if (player.getPosition().matches("ST|CF|LW|RW")) forwardAssists += player.getSeasonAssists();
                else supportGoals += scored;
            }
            double share = best / (double) Math.max(1, total);
            highestShare = Math.max(highestShare, share);
            if (share > .65d) monopolies.add(club.getName() + " " + share);
            require(scorers >= 6, club.getName() + " tem só " + scorers + " jogadores que marcam.");
        }
        double perMatch = goals / (double) matches;
        require(monopolies.isEmpty(), "Um só jogador concentra os gols: " + monopolies);
        require(highestShare > .22d, "O craque precisa se destacar: " + highestShare);
        require(perMatch > 2.3d && perMatch < 3.4d, "Média de gols fora do normal: " + perMatch);
        require(supportGoals > goals * .12d, "Meias e defensores quase não marcam: " + supportGoals + " de " + goals);
        require(assists > goals * .5d && assists < goals * .75d, "Assistências por gol: " + assists + " de " + goals);
        require(forwardAssists > assists * .15d, "Atacantes não dão passes: " + forwardAssists + " de " + assists);
        System.out.println("Gols e assistências distribuídos: OK (maior parcela " + Math.round(highestShare * 100) + "%).");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
