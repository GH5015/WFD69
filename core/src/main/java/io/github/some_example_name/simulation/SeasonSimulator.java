package io.github.some_example_name.simulation;

import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.model.StaffImpact;
import io.github.some_example_name.utils.NameGenerator;

import java.util.*;

public class SeasonSimulator {
    private MatchEngine matchEngine;
    private Random random = new Random();

    public SeasonSimulator() {
        this.matchEngine = new MatchEngine();
    }

    public void createSchedule(League league) {
        if (league == null) return;
        List<Club> clubs = new ArrayList<>(league.getClubs());
        if (clubs.size() < 2) {
            league.setSchedule(new ArrayList<Match>());
            return;
        }

        /*
         * O método do círculo cria todos os confrontos de um turno. Um time
         * nulo funciona como folga quando a liga tem quantidade ímpar de
         * participantes. O mando é escolhido depois, de modo que o desenho
         * dos confrontos não force um clube a atravessar metade da temporada
         * jogando apenas em casa ou apenas fora.
         */
        List<List<FixturePair>> firstLegPairs = createRoundRobinPairs(clubs);
        Map<Club, VenueBalance> balances = new HashMap<>();
        for (Club club : clubs) balances.put(club, new VenueBalance());

        List<List<Match>> firstLeg = new ArrayList<>();
        for (int round = 0; round < firstLegPairs.size(); round++) {
            List<Match> matches = new ArrayList<>();
            int fixtureIndex = 0;
            for (FixturePair pair : firstLegPairs.get(round)) {
                boolean firstAtHome = shouldFirstClubHost(
                    pair.first, pair.second, balances, round, fixtureIndex++
                );
                Club home = firstAtHome ? pair.first : pair.second;
                Club away = firstAtHome ? pair.second : pair.first;
                matches.add(new Match(home, away));
                balances.get(home).record(true);
                balances.get(away).record(false);
            }
            firstLeg.add(matches);
        }
        optimizeFirstLegVenues(firstLeg, clubs);

        int roundsPerTurn = firstLeg.size();
        int totalRounds = roundsPerTurn * 2;
        List<Match> fullSchedule = new ArrayList<>();

        for (int round = 0; round < roundsPerTurn; round++) {
            Date roundDate = regularRoundDate(league.getCurrentSeason(), round, totalRounds);
            for (Match match : firstLeg.get(round)) {
                match.setDate(roundDate);
                fullSchedule.add(match);
            }
        }

        /*
         * O returno usa os mesmos pares com mando invertido, garantindo que
         * cada confronto tenha uma visita a cada estádio. Em vez de espelhar
         * a última rodada logo na abertura do returno (o que criaria revanche
         * imediata), deslocamos a ordem em meio turno. Assim os reencontros
         * ficam distribuídos pelo calendário e a virada continua natural.
         */
        int returnRoundOffset = chooseReturnRoundOffset(firstLeg, clubs);
        for (int round = 0; round < roundsPerTurn; round++) {
            Date roundDate = regularRoundDate(
                league.getCurrentSeason(), roundsPerTurn + round, totalRounds
            );
            List<Match> mirroredRound = firstLeg.get((round + returnRoundOffset) % roundsPerTurn);
            for (Match match : mirroredRound) {
                Match returnMatch = new Match(match.getAwayTeam(), match.getHomeTeam());
                returnMatch.setDate(roundDate);
                fullSchedule.add(returnMatch);
            }
        }

        league.setSchedule(fullSchedule);
    }

    /** Ajuste global: corrige os raros conflitos que a escolha rodada a rodada não enxerga. */
    private void optimizeFirstLegVenues(List<List<Match>> firstLeg, List<Club> clubs) {
        int bestScore = firstLegVenueScore(firstLeg, clubs);
        int fixtureCount = 0;
        for (List<Match> round : firstLeg) fixtureCount += round.size();

        for (int pass = 0; pass < fixtureCount * 3; pass++) {
            List<Match> bestRound = null;
            int bestIndex = -1;
            int candidateBestScore = bestScore;
            for (List<Match> round : firstLeg) {
                for (int index = 0; index < round.size(); index++) {
                    Match match = round.get(index);
                    round.set(index, new Match(match.getAwayTeam(), match.getHomeTeam()));
                    int score = firstLegVenueScore(firstLeg, clubs);
                    round.set(index, match);
                    if (score < candidateBestScore) {
                        candidateBestScore = score;
                        bestRound = round;
                        bestIndex = index;
                    }
                }
            }
            if (bestRound == null) return;
            Match match = bestRound.get(bestIndex);
            bestRound.set(bestIndex, new Match(match.getAwayTeam(), match.getHomeTeam()));
            bestScore = candidateBestScore;
        }
    }

    private int firstLegVenueScore(List<List<Match>> firstLeg, List<Club> clubs) {
        Map<Club, VenueBalance> balances = new HashMap<>();
        for (Club club : clubs) balances.put(club, new VenueBalance());
        int longestRun = 0;
        int extraVenueRuns = 0;
        for (List<Match> round : firstLeg) {
            for (Match match : round) {
                VenueBalance home = balances.get(match.getHomeTeam());
                VenueBalance away = balances.get(match.getAwayTeam());
                home.record(true);
                away.record(false);
                longestRun = Math.max(longestRun, Math.max(home.sameVenueRun, away.sameVenueRun));
                extraVenueRuns += Math.max(0, home.sameVenueRun - 2)
                    + Math.max(0, away.sameVenueRun - 2);
            }
        }
        int imbalance = 0;
        for (VenueBalance balance : balances.values()) {
            imbalance += Math.abs(balance.homeGames * 2 - balance.games);
        }
        return imbalance * 100_000 + longestRun * 100 + extraVenueRuns;
    }

    /**
     * Há várias ordens válidas para o returno. Escolhemos, entre as que
     * mantêm os reencontros afastados por pelo menos meio turno, a que reduz
     * as sequências de casa/fora na transição e no restante do ano.
     */
    private int chooseReturnRoundOffset(List<List<Match>> firstLeg, List<Club> clubs) {
        int roundsPerTurn = firstLeg.size();
        if (roundsPerTurn <= 1) return 1;

        int largestSafeOffset = Math.max(1, roundsPerTurn / 2);
        int bestOffset = 1;
        int bestScore = Integer.MAX_VALUE;
        for (int offset = 1; offset <= largestSafeOffset; offset++) {
            int score = returnOrderScore(firstLeg, clubs, offset);
            if (score < bestScore) {
                bestScore = score;
                bestOffset = offset;
            }
        }
        return bestOffset;
    }

    private int returnOrderScore(List<List<Match>> firstLeg, List<Club> clubs, int offset) {
        Map<Club, VenueBalance> balances = new HashMap<>();
        for (Club club : clubs) balances.put(club, new VenueBalance());

        int maxRun = 0;
        int excessRuns = 0;
        for (int round = 0; round < firstLeg.size() * 2; round++) {
            List<Match> matches = round < firstLeg.size()
                ? firstLeg.get(round)
                : firstLeg.get((round - firstLeg.size() + offset) % firstLeg.size());
            boolean inverted = round >= firstLeg.size();
            for (Match match : matches) {
                Club home = inverted ? match.getAwayTeam() : match.getHomeTeam();
                Club away = inverted ? match.getHomeTeam() : match.getAwayTeam();
                balances.get(home).record(true);
                balances.get(away).record(false);
                maxRun = Math.max(maxRun, Math.max(
                    balances.get(home).sameVenueRun, balances.get(away).sameVenueRun
                ));
                excessRuns += Math.max(0, balances.get(home).sameVenueRun - 2)
                    + Math.max(0, balances.get(away).sameVenueRun - 2);
            }
        }
        return maxRun * 10_000 + excessRuns;
    }

    private List<List<FixturePair>> createRoundRobinPairs(List<Club> clubs) {
        List<Club> rotation = new ArrayList<>(clubs);
        if (rotation.size() % 2 != 0) rotation.add(null); // folga

        int slots = rotation.size();
        List<List<FixturePair>> rounds = new ArrayList<>();
        for (int round = 0; round < slots - 1; round++) {
            List<FixturePair> fixtures = new ArrayList<>();
            for (int index = 0; index < slots / 2; index++) {
                Club first = rotation.get(index);
                Club second = rotation.get(slots - 1 - index);
                if (first != null && second != null) fixtures.add(new FixturePair(first, second));
            }
            rounds.add(fixtures);

            Club last = rotation.remove(slots - 1);
            rotation.add(1, last); // mantém o primeiro clube fixo
        }
        return rounds;
    }

    private boolean shouldFirstClubHost(
        Club first,
        Club second,
        Map<Club, VenueBalance> balances,
        int round,
        int fixtureIndex
    ) {
        VenueBalance firstBalance = balances.get(first);
        VenueBalance secondBalance = balances.get(second);
        double firstAtHomeScore = venueScore(firstBalance, true)
            + venueScore(secondBalance, false);
        double secondAtHomeScore = venueScore(firstBalance, false)
            + venueScore(secondBalance, true);

        if (Math.abs(firstAtHomeScore - secondAtHomeScore) < .001d) {
            // Alternância estável para desempates, sem beneficiar o primeiro
            // clube da lista ou o clube fixo do algoritmo circular.
            return (round + fixtureIndex) % 2 == 0;
        }
        return firstAtHomeScore < secondAtHomeScore;
    }

    private double venueScore(VenueBalance balance, boolean atHome) {
        int gamesAfter = balance.games + 1;
        int homesAfter = balance.homeGames + (atHome ? 1 : 0);
        double score = Math.abs(homesAfter - gamesAfter * .5d) * 100d;

        if (balance.lastAtHome != null && balance.lastAtHome == atHome) {
            // Duas partidas seguidas são normais; três já são exceção e quatro
            // só ocorrem se for matematicamente inevitável.
            score += balance.sameVenueRun >= 2 ? 1_000d : 14d;
        }
        return score;
    }

    private static final class FixturePair {
        final Club first;
        final Club second;

        FixturePair(Club first, Club second) {
            this.first = first;
            this.second = second;
        }
    }

    private static final class VenueBalance {
        int games;
        int homeGames;
        Boolean lastAtHome;
        int sameVenueRun;

        void record(boolean atHome) {
            games++;
            if (atHome) homeGames++;
            sameVenueRun = lastAtHome != null && lastAtHome == atHome ? sameVenueRun + 1 : 1;
            lastAtHome = atHome;
        }
    }

    private Date regularRoundDate(int year, int round, int totalRounds) {
        java.time.LocalDate start = java.time.LocalDate.of(year, 1, 2);
        long days = java.time.temporal.ChronoUnit.DAYS.between(start, java.time.LocalDate.of(year, 9, 15));
        java.time.LocalDate day = start.plusDays(Math.round(round * days / (double) Math.max(1, totalRounds - 1)));
        return Date.from(day.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant());
    }

    public void processEndSeason(League league) {
        for (Club club : league.getClubs()) {
            for (Player p : club.getSquad()) {
                p.recover(30, StaffImpact.fitnessRecoveryMultiplier(club.getStaffLevel(StaffRole.FITNESS_COACH)));
                p.recoverFromInjury(30 + StaffImpact.medicalRecoveryBonus(club.getStaffLevel(StaffRole.DOCTOR)) * 3);
                p.setAge(p.getAge() + 1);
            }
        }
        league.nextSeason();
    }
}
