package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.*;

public final class AttendanceRegressionTest {
    public static void main(String[] args) {
        Club home = team("Casa", 90), away = team("Visitante", 80);
        require(home.getSupporterInterest() == 100d, "New clubs must start at historical supporter interest");
        Match regular = new Match(home, away);
        regular.setStage("REGULAR");
        int base = AttendanceService.estimateDemand(null, regular);
        require(base >= 18_000 && base <= 24_000, "Regular demand outside stricter baseline: " + base);
        require(base == AttendanceService.estimateDemand(null, regular), "Preview changed without simulation changes");
        int reference = home.getSuggestedTicketPrice();
        home.setAverageTicketPrice(reference * 2);
        int expensive = AttendanceService.estimateDemand(null, regular);
        require(expensive < base * .4, "High prices should substantially reduce demand");
        home.setAverageTicketPrice(10);
        require(AttendanceService.estimateDemand(null, regular) <= base * 1.09, "Discounts gave excessive attendance");
        int previous = Integer.MAX_VALUE;
        for (int price = 10; price <= 100; price++) {
            home.setAverageTicketPrice(price);
            int demand = AttendanceService.estimateDemand(null, regular);
            require(demand <= previous && demand >= 1_000, "Price response must be monotonic and bounded");
            previous = demand;
        }
        home.setAverageTicketPrice(reference);
        home.recordMatchResult(2, 0);
        require(home.getSupporterInterest() > 100d && home.getSupporterInterest() < 102d,
            "A single win must move supporter interest gradually");
        int firstWin = AttendanceService.estimateDemand(null, regular);
        require(firstWin > base && firstWin - base < 2_000, "One win should not create an instant attendance boom");
        for (int i = 1; i < 10; i++) home.recordMatchResult(2, 0);
        require(AttendanceService.estimateDemand(null, regular) > firstWin, "Sustained success must attract fans");
        Match finalMatch = new Match(home, away);
        finalMatch.setStage("FINAL");
        AttendanceService.ensureAttendance(null, finalMatch);
        require(finalMatch.getAttendance() == 40_000, "Strong finals should still be capable of selling out");
        home.setAverageTicketPrice(100);
        AttendanceService.ensureAttendance(null, finalMatch);
        require(finalMatch.getAttendance() == 40_000 && finalMatch.getAverageTicketPrice() == reference,
            "Already calculated attendance must stay frozen");
        require(home.getStadiumCapacity() == 40_000, "Rebalance changed stadium capacity");
        Club losing = team("Casa", 90);
        for (int i = 0; i < 10; i++) losing.recordMatchResult(0, 2);
        require(AttendanceService.estimateDemand(null, new Match(losing, away)) < base, "Poor form must reduce attendance");
        require(losing.getSupporterInterest() < 100d && losing.getSupporterInterest() >= 65d,
            "Poor form must reduce interest without destroying the supporter base");
        home.setSupporterInterest(1_000d);
        require(home.getSupporterInterest() == 145d, "Supporter interest upper bound failed");
        home.setSupporterInterest(-1d);
        require(home.getSupporterInterest() == 65d, "Supporter interest lower bound failed");
        require(AttendanceService.estimateDemand(null, null) == 0, "Missing match must be safe");

        Club small = team("Pequeno", "Chile", 82, 25_000, 10_000);
        Club large = team("Gigante", "Itália", 82, 90_000, 50_000);
        Club neutralAway = team("Neutro", "Canadá", 82, 40_000, 20_000);
        int smallDemand = AttendanceService.estimateDemand(null, new Match(small, neutralAway));
        int largeDemand = AttendanceService.estimateDemand(null, new Match(large, neutralAway));
        require(largeDemand > smallDemand * 4,
            "Demand must preserve meaningful differences between supporter bases");

        Club appealHome = team("Apelo Casa", "Canadá", 85, 60_000, 25_000);
        Club weakVisitor = team("Visitante modesto", "Japão", 70, 30_000, 10_000);
        Club eliteVisitor = team("Visitante estrela", "Japão", 98, 70_000, 45_000);
        require(AttendanceService.estimateDemand(null, new Match(appealHome, eliteVisitor))
                > AttendanceService.estimateDemand(null, new Match(appealHome, weakVisitor)) * 1.20d,
            "Opponent reputation and travelling support must affect demand");

        Club santosDemand = team("Santos Atlântico", "Brasil", 88, 60_000, 28_500);
        Club rioRival = team("Rio Imperial", "Brasil", 88, 70_000, 30_000);
        Club brazilNeutral = team("Brasil Neutral", "Brasil", 88, 70_000, 30_000);
        Match rivalry = new Match(santosDemand, rioRival);
        Match neutral = new Match(santosDemand, brazilNeutral);
        require(AttendanceService.estimateDemand(null, rivalry)
                > AttendanceService.estimateDemand(null, neutral) * 1.12d,
            "Historic rivalries must create a clear demand premium");

        Match importantRegular = new Match(large, neutralAway);
        importantRegular.setStage("REGULAR");
        Match importantFinal = new Match(large, neutralAway);
        importantFinal.setStage("FINAL");
        require(AttendanceService.estimateDemand(null, importantFinal)
                > AttendanceService.estimateDemand(null, importantRegular) * 1.60d,
            "A final must proportionally mobilize every supporter base");

        GameDatabase database = new GameDatabase();
        Club rio = find(database, "Rio Imperial");
        Club santos = find(database, "Santos Atlântico");
        Club belfast = find(database, "Belfast Northern Stars");
        require(rio.getInitialAverageAttendance() == 62_000, "Rio historical attendance was not loaded");
        require(santos.getInitialAverageAttendance() == 28_500, "Santos historical attendance was not loaded");
        require(rio.getInitialAverageAttendance() > santos.getInitialAverageAttendance()
                && santos.getInitialAverageAttendance() > belfast.getInitialAverageAttendance(),
            "Historical club profiles did not create distinct attendance levels");
        for (Club club : database.getClubs()) {
            require(club.getInitialAverageAttendance() <= club.getStadiumCapacity(),
                "Initial attendance exceeds capacity for " + club.getName());
        }
        System.out.println("Attendance: historical bases, interest, context, prices and proportional finals OK.");
    }

    private static Club find(GameDatabase database, String name) {
        return database.getClubs().stream()
            .filter(club -> name.equals(club.getName()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing club: " + name));
    }

    private static Club team(String name, int reputation) {
        return team(name, "Brasil", reputation, 40_000, 0);
    }

    private static Club team(String name, String country, int reputation, int capacity, int initialAttendance) {
        Club club = new Club(name, country, "Ocidental", reputation, 40_000_000, "Arena", "santos.png");
        club.setStadiumCapacity(capacity);
        if (initialAttendance > 0) club.setInitialAverageAttendance(initialAttendance);
        return club;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
