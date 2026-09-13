package io.github.some_example_name;

import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.Match;

/** A bilheteria deve creditar 45% da receita bruta apenas ao mandante. */
public final class GateRevenueRegressionTest {
    public static void main(String[] args) {
        Club home = club("Mandante");
        Club away = club("Visitante");
        Match match = new Match(home, away);
        match.setAttendance(10_000, 10_000, 20);
        match.setHomeGoals(1);
        match.setAwayGoals(0);

        new MatchEngine().finalizeMatch(match);

        long gross = 200_000L;
        long expected = Math.round(gross * .45d);
        require(ClubFinance.CLUB_GATE_REVENUE_SHARE == .45d, "Gate share is not 45%");
        require(match.getGateRevenue() == expected, "Recorded gate revenue is not 45% of gross");
        require(home.getFinance().getTicketRevenue() == expected, "Home club did not receive the expected ticket revenue");
        require(away.getFinance().getTicketRevenue() == 0L, "Away club received home gate revenue");

        new MatchEngine().finalizeMatch(match);
        require(home.getFinance().getTicketRevenue() == expected, "Gate revenue was recorded twice");
        System.out.println("Gate revenue: home club receives 45% of gross ticket sales once.");
    }

    private static Club club(String name) {
        return new Club(name, "Brasil", "Ocidental", 75, 20_000_000L, "Arena", "santos.png");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
