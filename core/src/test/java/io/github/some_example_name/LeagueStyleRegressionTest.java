package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.AiTacticalIdentityService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;

import java.util.List;

/** Com os anos a liga não pode ficar toda com o mesmo estilo cauteloso. */
public final class LeagueStyleRegressionTest {
    private static final String[] SPECIALTIES = {
        "Posse e circulação", "Futebol total", "Transições ofensivas", "Organização defensiva",
        "Pressão e intensidade", "Gestão de elenco", "Equilíbrio tático", "Desenvolvimento coletivo"
    };

    public static void main(String[] args) {
        varietySurvivesThirtyYears();
        flattenedSaveRecovers();
        System.out.println("League style: average, variety, coaches and old saves OK.");
    }

    private static void varietySurvivesThirtyYears() {
        League league = league();
        Club user = league.getClubs().get(0);
        user.setUserControlled(true);
        float userMentality = user.getMentalityValue();
        for (int year = 0; year < 30; year++) {
            rotateCoaches(league, year);
            AiTacticalIdentityService.evolve(league);
        }
        requireVariedLeague(league, "após 30 anos");
        require(user.getMentalityValue() == userMentality, "O clube do usuário mudou de estilo");

        double attacking = 0d, defensive = 0d;
        int attackers = 0, defenders = 0;
        for (int index = 0; index < league.getClubs().size(); index++) hire(league, index, 30, SPECIALTIES[index % SPECIALTIES.length]);
        for (int year = 30; year < 36; year++) AiTacticalIdentityService.evolve(league);
        for (Club club : league.getClubs()) {
            if (club.isUserControlled()) continue;
            String specialty = club.getStaffMember(StaffRole.COACH).getSpecialty();
            if ("Futebol total".equals(specialty)) { attacking += club.getMentalityValue(); attackers++; }
            if ("Organização defensiva".equals(specialty)) { defensive += club.getMentalityValue(); defenders++; }
        }
        require(attacking / attackers > defensive / defenders + 15d, "O treinador deixou de definir o estilo: "
            + attacking / attackers + " x " + defensive / defenders);
        System.out.println("Mentalidade: Futebol total " + Math.round(attacking / attackers) + ", defensivos " + Math.round(defensive / defenders));
    }

    /** Saves de versões anteriores já chegam com todos no meio-termo. */
    private static void flattenedSaveRecovers() {
        League league = league();
        int index = 0;
        for (Club club : league.getClubs()) club.setMentalityValue(50f + index++ % 9);
        float previous = league.getClubs().get(3).getMentalityValue();
        for (int year = 0; year < 12; year++) {
            rotateCoaches(league, year);
            AiTacticalIdentityService.evolve(league);
            if (year == 0) {
                require(Math.abs(league.getClubs().get(3).getMentalityValue() - previous) < 35f, "Mudança brusca no save antigo");
            }
        }
        requireVariedLeague(league, "no save antigo");
    }

    private static void requireVariedLeague(League league, String when) {
        List<Club> clubs = league.getClubs();
        double mean = clubs.stream().mapToDouble(Club::getMentalityValue).average().orElse(0d);
        double deviation = Math.sqrt(clubs.stream()
            .mapToDouble(club -> Math.pow(club.getMentalityValue() - mean, 2d)).average().orElse(0d));
        require(mean > 54d && mean < 67d, "Mentalidade média " + when + ": " + mean);
        require(deviation > 16d && deviation < 30d, "Variedade de mentalidade " + when + ": " + deviation);
    }

    private static void rotateCoaches(League league, int year) {
        for (int index = 0; index < league.getClubs().size(); index++) {
            if ((index + year) % 4 != 0) continue;
            String specialty = SPECIALTIES[(index + year / 4) % SPECIALTIES.length];
            hire(league, index, year, specialty);
        }
    }

    private static void hire(League league, int index, int year, String specialty) {
        league.getClubs().get(index).hireStaff(new StaffMember(StaffRole.COACH,
            "Técnico " + index + "/" + year, 80, 100_000L, 2050, "Brasil", specialty));
    }

    private static League league() {
        League league = new League("WFL", 1969);
        for (Club club : new GameDatabase().getClubs()) {
            club.setUserControlled(false);
            league.addClub(club);
        }
        return league;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
