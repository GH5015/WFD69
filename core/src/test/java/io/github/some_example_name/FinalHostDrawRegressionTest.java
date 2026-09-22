package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FinalHostCityCatalog;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.PlayoffSeries;
import io.github.some_example_name.model.ClubProfile;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

public final class FinalHostDrawRegressionTest {
    public static void main(String[] args) throws Exception {
        League league = new League("WFL", 1969);
        league.addClub(club("Rio Imperial", "Brasil", 100_000));
        league.addClub(club("Milano Calcio", "Itália", 85_000));
        league.addClub(club("Madrid Castilla", "Espanha", 100_000));
        league.addClub(club("Barcelona Mediterrâneo", "Espanha", 93_000));
        league.addClub(club("Budapest Danube", "Hungria", 100_000));
        league.addClub(club("Lisboa Atlântica", "Portugal", 70_000));
        league.addClub(club("Buenos Aires Plata", "Argentina", 70_000));
        Club expansionHost = club("Mexico City Aztecs", "México", 120_000);
        expansionHost.setStartYear(1970);
        league.addClub(expansionHost);

        require(FinalHostCityCatalog.candidates(league).size() == 6, "Candidate count changed");
        Set<String> names = new HashSet<>();
        for (FinalHostCityCatalog.Candidate candidate : FinalHostCityCatalog.candidates(league)) {
            require(names.add(candidate.name), "Duplicate candidate");
            require(candidate.capacity >= 70000, "Venue below minimum capacity: " + candidate.name);
            require(candidate.imagePath.endsWith(".png"), "Missing city artwork path");
            Club source = league.getClubs().stream()
                .filter(item -> item.getName().equals(candidate.clubName)).findFirst().orElse(null);
            require(source != null, "Candidate is not backed by an active club: " + candidate.name);
            require(ClubProfile.forClub(source).city.equals(candidate.name), "Candidate city differs from club profile");
            require(source.getStadiumName().equals(candidate.venue), "Candidate venue differs from club stadium");
        }
        require(names.contains("Cidade do México"), "Active expansion city did not enter the host pool");

        Club first = league.getClubs().get(0);
        Club second = league.getClubs().get(1);
        league.drawFinalHostCity();
        String selected = league.getFinalHostCity();
        FinalHostCityCatalog.Candidate host = league.getFinalHostCandidate();
        require(host != null, "Draw selected a city outside the catalog");
        require(host.clubName.equals(league.getFinalHostClubName()), "Host club was not persisted");
        league.drawFinalHostCity();
        require(selected.equals(league.getFinalHostCity()), "Draw was repeated in the same offseason");

        Method addGame = League.class.getDeclaredMethod("addNextSeriesGame", PlayoffSeries.class);
        addGame.setAccessible(true);
        addGame.invoke(league, new PlayoffSeries("F", "FINAL", first, second, 1));
        Match finalMatch = league.getSchedule().get(0);
        require(finalMatch.isFinalMatch(), "Created match is not the final");
        require(finalMatch.getVenueName().contains(host.venue), "Drawn venue was not applied to the final");
        require(finalMatch.getVenueName().contains(host.displayName), "Host city is absent from match venue");
        System.out.println("Final host draw: six club-backed cities, idempotent result and neutral final venue OK.");
    }

    private static Club club(String name, String country, int capacity) {
        Club club = new Club(name, country, "Ocidental", 80, 50_000_000, name + " Arena", "santos.png");
        club.setStadiumCapacity(capacity);
        return club;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
