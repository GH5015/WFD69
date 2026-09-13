package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.simulation.SeasonSimulator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Exercita equilíbrio de mando, folgas e distância entre jogos de volta. */
public final class SeasonScheduleBalanceRegressionTest {
    public static void main(String[] args) {
        for (int count : new int[]{7, 20, 22, 24, 26, 28, 30}) verifyLeague(count);
        System.out.println("Season schedule: balanced home/away calendar OK.");
    }

    private static void verifyLeague(int clubCount) {
        League league = new League("Calendário " + clubCount, 1969);
        for (int index = 1; index <= clubCount; index++) {
            league.addClub(new Club(
                "Clube " + index, "Brasil", "Ocidental", 70, 10_000_000,
                "Estádio " + index, ""
            ));
        }

        new SeasonSimulator().createSchedule(league);
        List<Match> schedule = league.getSchedule();
        int roundsPerTurn = clubCount % 2 == 0 ? clubCount - 1 : clubCount;
        int totalRounds = roundsPerTurn * 2;
        int expectedMatches = clubCount * (clubCount - 1);
        require(schedule.size() == expectedMatches,
            clubCount + " clubes: quantidade total de jogos incorreta.");

        Map<Long, List<Match>> rounds = groupByDate(schedule);
        require(rounds.size() == totalRounds,
            clubCount + " clubes: quantidade de rodadas incorreta.");
        for (List<Match> round : rounds.values()) {
            require(round.size() == clubCount / 2,
                clubCount + " clubes: uma rodada não tem o número correto de partidas.");
        }

        Map<Club, Integer> homeGames = new HashMap<>();
        Map<Club, Integer> awayGames = new HashMap<>();
        Map<Club, List<Match>> clubMatches = new HashMap<>();
        Map<String, List<Match>> pairMeetings = new HashMap<>();
        for (Club club : league.getClubs()) clubMatches.put(club, new ArrayList<Match>());
        for (Match match : schedule) {
            homeGames.put(match.getHomeTeam(), homeGames.getOrDefault(match.getHomeTeam(), 0) + 1);
            awayGames.put(match.getAwayTeam(), awayGames.getOrDefault(match.getAwayTeam(), 0) + 1);
            clubMatches.get(match.getHomeTeam()).add(match);
            clubMatches.get(match.getAwayTeam()).add(match);
            pairMeetings.computeIfAbsent(pairKey(match), ignored -> new ArrayList<Match>()).add(match);
        }

        Map<Long, Integer> roundIndexByDate = roundIndexes(rounds);
        for (Club club : league.getClubs()) {
            int expectedPerVenue = clubCount - 1;
            require(homeGames.getOrDefault(club, 0) == expectedPerVenue,
                club.getName() + ": total de mandos em casa incorreto.");
            require(awayGames.getOrDefault(club, 0) == expectedPerVenue,
                club.getName() + ": total de jogos fora incorreto.");

            List<Match> matches = clubMatches.get(club);
            require(matches.size() == expectedPerVenue * 2,
                club.getName() + ": não joga contra todos duas vezes.");
            matches.sort(Comparator.comparing(Match::getDate));
            require(maxVenueStreak(club, matches) <= 3,
                club.getName() + ": sequência excessiva de mandos no calendário.");

            int firstLegHomeGames = 0;
            for (Match match : matches) {
                if (roundIndexByDate.get(match.getDate().getTime()) < roundsPerTurn
                    && match.getHomeTeam() == club) firstLegHomeGames++;
            }
            int firstLegGames = clubCount - 1;
            // Ligas ímpares têm uma folga por turno; aceitar 4x2 evita
            // sacrificar a alternância de mandos apenas para forçar 3x3.
            int maxFirstLegDifference = clubCount % 2 == 0 ? 1 : 2;
            require(Math.abs(firstLegHomeGames * 2 - firstLegGames) <= maxFirstLegDifference,
                club.getName() + ": primeiro turno desequilibrado entre casa e fora.");
        }

        require(pairMeetings.size() == clubCount * (clubCount - 1) / 2,
            clubCount + " clubes: há confrontos ausentes ou duplicados.");
        for (List<Match> meetings : pairMeetings.values()) {
            require(meetings.size() == 2, "Um confronto não tem ida e volta.");
            Match first = meetings.get(0);
            Match second = meetings.get(1);
            require(first.getHomeTeam() == second.getAwayTeam()
                    && first.getAwayTeam() == second.getHomeTeam(),
                "Os mandos de um confronto não foram invertidos no returno.");
            int gap = Math.abs(roundIndexByDate.get(first.getDate().getTime())
                - roundIndexByDate.get(second.getDate().getTime()));
            require(gap >= Math.max(2, roundsPerTurn / 2),
                "Houve revanche cedo demais no calendário.");
        }
    }

    private static Map<Long, List<Match>> groupByDate(List<Match> schedule) {
        Map<Long, List<Match>> rounds = new HashMap<>();
        for (Match match : schedule) {
            rounds.computeIfAbsent(match.getDate().getTime(), ignored -> new ArrayList<Match>()).add(match);
        }
        return rounds;
    }

    private static Map<Long, Integer> roundIndexes(Map<Long, List<Match>> rounds) {
        List<Long> dates = new ArrayList<>(rounds.keySet());
        Collections.sort(dates);
        Map<Long, Integer> indexes = new HashMap<>();
        for (int index = 0; index < dates.size(); index++) indexes.put(dates.get(index), index);
        return indexes;
    }

    private static int maxVenueStreak(Club club, List<Match> matches) {
        int longest = 0;
        int current = 0;
        Boolean lastAtHome = null;
        for (Match match : matches) {
            boolean atHome = match.getHomeTeam() == club;
            current = lastAtHome != null && lastAtHome == atHome ? current + 1 : 1;
            longest = Math.max(longest, current);
            lastAtHome = atHome;
        }
        return longest;
    }

    private static String pairKey(Match match) {
        String home = match.getHomeTeam().getName();
        String away = match.getAwayTeam().getName();
        return home.compareTo(away) < 0 ? home + "|" + away : away + "|" + home;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
