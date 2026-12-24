package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubHonours;
import io.github.some_example_name.model.ClubProfile;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.PlayoffSeries;
import java.lang.reflect.Field;
import java.util.Map;

/** Sala de troféus e campanhas arquivadas ao fim da temporada. */
public final class ClubHonoursRegressionTest {
    private ClubHonoursRegressionTest() { }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        League league = new League("WFL", 1969);
        new GameDatabase().getClubs().forEach(league::addClub);
        Club champion = league.getClubs().get(3), runnerUp = league.getClubs().get(1), semifinalist = league.getClubs().get(5);
        Field field = League.class.getDeclaredField("playoffSeries");
        field.setAccessible(true);
        Map<String, PlayoffSeries> series = (Map<String, PlayoffSeries>) field.get(league);
        play(series, "SF1", "SEMIFINAIS", champion, semifinalist, 3);
        play(series, "QF1", "QUARTAS", semifinalist, league.getClubs().get(7), 3);
        play(series, "PIW1", "PLAY_IN", semifinalist, league.getClubs().get(8), 1);
        play(series, "F", "FINAL", champion, runnerUp, 1);

        int inherited = ClubProfile.forClub(champion).wflTitles;
        check(ClubHonours.of(league, champion).leagues() == inherited, "Só o acervo histórico antes da primeira final");
        // O jogo faz este vínculo ao iniciar a carreira.
        for (Club club : league.getClubs()) club.getSquad().forEach(player -> player.setCurrentClub(club));
        champion.getSquad().get(0).addGoal();
        league.getHistory().captureSeason(league);
        league.getHistory().captureSeason(league);

        ClubHonours winner = ClubHonours.of(league, champion);
        check(winner.careerLeagues == 1 && winner.leagues() == inherited + 1 && winner.careerRunnerUps == 0, "Título não entrou na sala");
        check(winner.finals.get(0).year == 1969 && winner.finals.get(0).detail.contains(runnerUp.getName()), "Placa da final");
        check(ClubHonours.of(league, runnerUp).careerRunnerUps == 1 && ClubHonours.of(league, runnerUp).careerLeagues == 0, "Vice contado como título");
        check(winner.awards.stream().anyMatch(entry -> entry.title.equals("ARTILHEIRO")), "Prêmio do artilheiro: " + league.getHistory().findSeason(1969).getTopScorer() + " x " + champion.getSquad().get(0).getName() + " " + champion.getSquad().get(0).getCurrentClub());

        campaign(champion, "Campeão");
        campaign(runnerUp, "Vice-campeão");
        campaign(semifinalist, "Semifinal");
        campaign(league.getClubs().get(7), "Quartas de final");
        campaign(league.getClubs().get(8), "Play-in");
        campaign(league.getClubs().get(12), "Fora dos playoffs");
        System.out.println("Club honours: trophy room and archived campaigns OK.");
    }

    private static void play(Map<String, PlayoffSeries> all, String id, String round, Club winner, Club loser, int bestOf) {
        PlayoffSeries series = new PlayoffSeries(id, round, winner, loser, bestOf);
        while (!series.isComplete()) series.recordGame(winner);
        all.put(id, series);
    }

    private static void campaign(Club club, String expected) {
        check(club.getSeasonHistories().size() == 1, "Campanha repetida ou ausente: " + club.getName());
        check(expected.equals(club.getSeasonHistories().get(0).getCopaResult()), club.getName() + ": " + club.getSeasonHistories().get(0).getCopaResult());
        check(club.getSeasonHistories().get(0).getLigaResult().contains("º • "), "Classificação ausente");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
