package io.github.some_example_name;

import io.github.some_example_name.model.*;
import java.util.*;

public final class DraftLotteryOddsRegressionTest {
    public static void main(String[] args) {
        Map<Club, Integer> odds = new LinkedHashMap<>();
        for (int i = 0; i < 4; i++) odds.put(new Club(), 25);
        List<Club> clubs = new ArrayList<>(odds.keySet());
        close(DraftLotteryOdds.topThree(odds, Collections.singleton(clubs.get(0))), .75);
        close(DraftLotteryOdds.topFour(odds, Collections.singleton(clubs.get(0))), 1);
        close(DraftLotteryOdds.topThree(odds, clubs.subList(0, 2)), 1);
        close(DraftLotteryOdds.topThree(odds, Collections.emptyList()), 0);
        odds.put(clubs.get(0), 70); odds.put(clubs.get(1), 10); odds.put(clubs.get(2), 10); odds.put(clubs.get(3), 10);
        // The only failure is all three 10% clubs being drawn first, in any order.
        close(DraftLotteryOdds.topThree(odds, Collections.singleton(clubs.get(0))), 1 - 6 * .1 * (10d / 90) * (10d / 80));
        double sum = 0; for (Club club : clubs) sum += DraftLotteryOdds.topThree(odds, Collections.singleton(club));
        close(sum, 3);
        odds.remove(clubs.get(3));
        close(DraftLotteryOdds.topThree(odds, Collections.singleton(clubs.get(0))), 1);
        close(DraftLotteryOdds.topThree(Collections.emptyMap(), clubs), 0);
        leagueSimulation();
        allNonPlayoffTeamsParticipate();
        System.out.println("Lottery odds: weighted chances, tied records, full non-playoff draw and final pick confidence OK.");
    }

    private static void leagueSimulation() {
        League league = new League("WFL", 1974);
        List<Club> participants = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            Club club = new Club("Clube " + index, "País", "Ocidental", 75, 20_000_000, "Arena", "logo.png");
            participants.add(club);
            league.addClub(club);
        }
        Club worst = participants.get(0);
        for (int index = 1; index < participants.size(); index++) {
            Match match = new Match(worst, participants.get(index));
            match.setHomeGoals(0);
            match.setAwayGoals(1);
            match.setPlayed(true);
            league.getSchedule().add(match);
        }

        Map<Club, Double> leagueOdds = league.getDraftLotteryOdds();
        close(leagueOdds.values().stream().mapToDouble(Double::doubleValue).sum(), 100d);
        for (int index = 2; index < participants.size(); index++) {
            close(leagueOdds.get(participants.get(1)), leagueOdds.get(participants.get(index)));
        }
        if (leagueOdds.get(worst) <= leagueOdds.get(participants.get(1))) {
            throw new AssertionError("a pior campanha não recebeu prioridade sobre o grupo empatado");
        }

        DraftOrderService.initializeDraftPicks(league, 1975);
        List<Club> firstDraw = league.runDraftLottery();
        if (firstDraw.size() != participants.size()) throw new AssertionError("ordem incompleta");
        if (!firstDraw.equals(league.runDraftLottery())) throw new AssertionError("repetir sorteio alterou o resultado salvo");

        DraftPick worstPick = worst.getDraftPicks().stream()
            .filter(pick -> pick.getYear() == 1975 && pick.getRound() == 1)
            .findFirst().orElseThrow(() -> new AssertionError("pick não inicializada"));
        close(worstPick.getProjectedPositionConfidence(), 1d);
    }

    private static void allNonPlayoffTeamsParticipate() {
        League league = new League("WFL completa", 1974);
        for (int index = 0; index < 20; index++) {
            String conference = index < 10 ? "Ocidental" : "Oriental";
            league.addClub(new Club(
                String.format("Clube %02d", index),
                "País",
                conference,
                75,
                20_000_000,
                "Arena",
                "logo.png"
            ));
        }

        league.beginPlayoffs();
        List<Club> participants = league.getDraftLotteryParticipants();
        if (participants.size() != 12) {
            throw new AssertionError("a loteria deveria ter todos os 12 clubes fora dos playoffs: " + participants.size());
        }
        for (Club participant : participants) {
            if (league.isInPlayoffQualificationZone(participant)) {
                throw new AssertionError("classificado incluído na loteria: " + participant.getName());
            }
        }

        List<Club> order = league.runDraftLottery();
        if (order.size() != 20) throw new AssertionError("ordem geral incompleta: " + order.size());
        if (!new HashSet<>(order.subList(0, participants.size())).equals(new HashSet<>(participants))) {
            throw new AssertionError("nem todos os não classificados foram sorteados antes dos playoffs");
        }
        for (Club playoffClub : order.subList(participants.size(), order.size())) {
            if (!league.isInPlayoffQualificationZone(playoffClub)) {
                throw new AssertionError("não classificado colocado depois do bloco da loteria: " + playoffClub.getName());
            }
        }
    }
    private static void close(double value, double expected) { if (Math.abs(value - expected) > 1e-9) throw new AssertionError(value + " != " + expected); }
}
