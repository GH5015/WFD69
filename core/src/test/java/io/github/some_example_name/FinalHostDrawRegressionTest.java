package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FinalHostCityCatalog;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.PlayoffSeries;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

public final class FinalHostDrawRegressionTest {
    public static void main(String[] args) throws Exception {
        require(FinalHostCityCatalog.candidates().size() == 6, "Candidate count changed");
        Set<String> names = new HashSet<>();
        for (FinalHostCityCatalog.Candidate candidate : FinalHostCityCatalog.candidates()) {
            require(names.add(candidate.name), "Duplicate candidate");
            require(candidate.capacity >= 70000, "Venue below minimum capacity: " + candidate.name);
            require(candidate.imagePath.endsWith(".png"), "Missing city artwork path");
        }

        League league = new League("WFL", 1969);
        Club first = club("Primeiro");
        Club second = club("Segundo");
        league.addClub(first);
        league.addClub(second);
        league.drawFinalHostCity();
        String selected = league.getFinalHostCity();
        FinalHostCityCatalog.Candidate host = FinalHostCityCatalog.find(selected);
        require(host != null, "Draw selected a city outside the catalog");
        league.drawFinalHostCity();
        require(selected.equals(league.getFinalHostCity()), "Draw was repeated in the same offseason");

        Method addGame = League.class.getDeclaredMethod("addNextSeriesGame", PlayoffSeries.class);
        addGame.setAccessible(true);
        addGame.invoke(league, new PlayoffSeries("F", "FINAL", first, second, 1));
        Match finalMatch = league.getSchedule().get(0);
        require(finalMatch.isFinalMatch(), "Created match is not the final");
        require(finalMatch.getVenueName().contains(host.venue), "Drawn venue was not applied to the final");
        require(finalMatch.getVenueName().contains(host.displayName), "Host city is absent from match venue");
        System.out.println("Final host draw: six accredited cities, idempotent result and neutral final venue OK.");
    }

    private static Club club(String name) {
        return new Club(name, "Brasil", "Ocidental", 80, 50_000_000, "Arena", "santos.png");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
