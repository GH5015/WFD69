package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubHonours;
import io.github.some_example_name.model.ClubProfile;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.model.Match;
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

        for (Club club : league.getClubs()) {
            ClubHonours start = ClubHonours.of(league, club);
            check(start.leagues == 0 && start.conferences == 0 && start.campaign.isEmpty(), "Ninguém começa 1969 com título da liga: " + club.getName());
        }
        check(ClubProfile.all().get("Santos Atlântico").worldTitles == 2 && ClubProfile.all().get("Madrid Castilla").continentalTitles == 6,
            "Conquistas de antes da WFL trocadas");
        conferenceTitleComesWithRegularSeason();
        // O jogo faz este vínculo ao iniciar a carreira.
        for (Club club : league.getClubs()) club.getSquad().forEach(player -> player.setCurrentClub(club));
        champion.getSquad().get(0).addGoal();
        league.getHistory().captureSeason(league);
        league.getHistory().captureSeason(league);

        ClubHonours winner = ClubHonours.of(league, champion);
        check(winner.leagues == 1 && winner.runnerUps == 0, "Título não entrou na sala");
        check(winner.finals.get(0).year == 1969 && winner.finals.get(0).detail.contains(runnerUp.getName()), "Placa da final");
        check(ClubHonours.of(league, runnerUp).runnerUps == 1 && ClubHonours.of(league, runnerUp).leagues == 0, "Vice contado como título");
        check(winner.awards.stream().anyMatch(entry -> entry.title.equals("ARTILHEIRO")), "Prêmio do artilheiro: " + league.getHistory().findSeason(1969).getTopScorer() + " x " + champion.getSquad().get(0).getName() + " " + champion.getSquad().get(0).getCurrentClub());

        int conferenceTitles = 0;
        for (Club club : league.getClubs()) conferenceTitles += ClubHonours.of(league, club).conferences;
        check(conferenceTitles == 2, "Cada conferência tem um campeão por ano: " + conferenceTitles);
        LeagueHistory.SeasonRecord record = league.getHistory().findSeason(1969);
        for (String[] item : new String[][]{{"westChampion", "Ocidental"}, {"eastChampion", "Oriental"}}) {
            String expected = LeagueHistory.conferenceChampion(league, record, item[1]);
            Field stored = LeagueHistory.SeasonRecord.class.getDeclaredField(item[0]);
            stored.setAccessible(true);
            stored.set(record, null);
            check(expected != null && expected.equals(LeagueHistory.conferenceChampion(league, record, item[1])), "Save antigo perdeu o título de conferência");
        }

        campaign(champion, "Campeão");
        campaign(runnerUp, "Vice-campeão");
        campaign(semifinalist, "Semifinal");
        campaign(league.getClubs().get(7), "Quartas de final");
        campaign(league.getClubs().get(8), "Play-in");
        campaign(league.getClubs().get(12), "Fora dos playoffs");
        System.out.println("Club honours: trophy room and archived campaigns OK.");
    }

    private static void conferenceTitleComesWithRegularSeason() {
        League league = new League("WFL", 1969);
        new GameDatabase().getClubs().forEach(league::addClub);
        league.setCurrentDate(new java.util.GregorianCalendar(1969, java.util.Calendar.SEPTEMBER, 28).getTime());
        Club west = null, east = null;
        for (Club club : league.getClubs()) {
            if ("Ocidental".equals(club.getConference())) west = club; else east = club;
        }
        Match match = new Match(west, east);
        match.setStage("REGULAR");
        match.setResult(1, 1);
        league.getSchedule().add(match);
        west.setUserControlled(true);
        check(ClubHonours.of(league, west).conferences == 0, "Título antes do fim da fase regular");
        int morale = east.getSquad().get(0).getPersonalMorale();
        league.beginPlayoffs();
        check(league.getConferenceChampion("Ocidental") == west && league.getConferenceChampion("Oriental") == east, "Campeão de conferência errado");
        check(ClubHonours.of(league, west).conferences == 1 && ClubHonours.of(league, east).conferences == 1, "A taça não entrou na sala");
        check(east.getSquad().get(0).getPersonalMorale() == morale + 4, "O título não animou o elenco");
        check(league.getInbox().stream().filter(message -> message.getId().startsWith("conference:")).count() == 2, "Faltou a notícia do título");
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
