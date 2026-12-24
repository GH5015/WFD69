package io.github.some_example_name.model;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.simulation.SeasonSimulator;

import java.lang.reflect.Field;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

/** Rivalidades nascem de decisões, esfriam sem elas e nunca contam o mesmo jogo duas vezes. */
public final class RivalryRegressionTest {
    private static League league;
    private static Club us, them;

    public static void main(String[] args) throws Exception {
        rivalryIsBornHeatsAndCools();
        classicWeighsOnBothSides();
        revengeIsRecognised();
        fullSeasonAndOldSave();
        System.out.println("Rivalries: birth, cooling, classics, revenge and old saves OK.");
    }

    private static void rivalryIsBornHeatsAndCools() {
        reset("Clube Norte", "Clube Sul");
        RivalryBook book = league.getRivalries();
        book.record(1969, match(1, 2, 1, "REGULAR"), null);
        require(book.level(us, them) == 0 && book.between(us, them).getMatches() == 1, "Um jogo comum não cria rivalidade.");
        final1969(book, them);
        require(book.level(us, them) == 2 && book.of(league, us).size() == 1, "Uma final precisa criar rivalidade.");
        require(book.between(us, them).getOpenWound("Clube Norte", 1970) != null
            && book.between(them, us).getOpenWound("Clube Sul", 1970) == null
            && book.between(us, them).getOpenWound("Clube Norte", 1975) == null, "Só quem perdeu tem contas a acertar.");
        for (int year = 0; year < 6; year++) book.coolDown();
        require(book.level(us, them) == 0 && book.between(us, them).getDecisions().size() == 1, "Esfria, mas a história fica.");
        for (int year = 0; year < 9; year++) final1969(book, us);
        require(book.level(us, them) == 5 && book.between(us, them).getHeat() == 100, "A temperatura tem teto.");

        reset("Santos Atlântico", "Rio Imperial");
        for (int year = 0; year < 30; year++) league.getRivalries().coolDown();
        require(league.getRivalries().level(us, them) == 5
            && league.getRivalries().between(us, them).getLabel().equals("CLÁSSICO BRASILEIRO"), "O clássico cadastrado não esfria.");
    }

    private static void classicWeighsOnBothSides() {
        reset("Santos Atlântico", "Rio Imperial");
        double interest = us.getSupporterInterest();
        league.getRivalries().record(1969, match(1, 1, 0, "REGULAR"), null);
        require(us.getSquadMoraleModifier() == 1 && them.getSquadMoraleModifier() == -1, "O clássico mexe com os dois elencos.");
        require(us.getSupporterInterest() > interest && them.getSupporterInterest() < interest, "A torcida reage ao clássico.");
        league.getRivalries().record(1969, match(2, 1, 1, "REGULAR"), null);
        require(us.getSquadMoraleModifier() == 1, "Empate não premia ninguém.");

        reset("Clube Norte", "Clube Sul");
        Match cold = match(3, 0, 0, "REGULAR");
        int before = AttendanceService.estimateDemand(league, cold);
        final1969(league.getRivalries(), us);
        final1969(league.getRivalries(), them);
        require(AttendanceService.estimateDemand(league, cold) > before, "Rivalidade nova também leva público.");
    }

    private static void revengeIsRecognised() {
        reset("Clube Norte", "Clube Sul");
        ManagerCareer career = new ManagerCareer();
        career.startJob(us);
        CareerBook careerBook = career.getBook();
        careerBook.sync(league, us, career);
        final1969(league.getRivalries(), them);
        careerBook.sync(league, us, career);
        require(careerBook.pollNotice().getHeading().equals("NASCE UMA RIVALIDADE"), "O nascimento deve ser avisado.");
        league.getRivalries().coolDown();
        advanceYear();
        PlayoffSeries semi = series("SEMIFINAIS", us);
        league.getRivalries().record(1970, match(400, 2, 0, "SEMIFINAIS"), semi);
        careerBook.sync(league, us, career);
        careerBook.sync(league, us, career);
        require(careerBook.progress(career, CareerBook.Metric.REVENGES) == 1, "A revanche conta uma vez.");
        require(careerBook.isUnlocked(CareerBook.Goal.REVENGE_1), "A revanche vale conquista.");
    }

    /** Todos os jogos passam por advanceMatch; um save sem rivalidades precisa chegar ao mesmo retrospecto. */
    private static void fullSeasonAndOldSave() throws Exception {
        GameDatabase database = new GameDatabase();
        League season = new League("Liga Mundial", 1969);
        database.getClubs().forEach(season::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        DraftOrderService.initializeDraftPicks(season, 1970);
        new SeasonSimulator().createSchedule(season);
        MatchEngine engine = new MatchEngine(season);
        for (Match next; (next = season.getNextMatch()) != null; ) {
            engine.simulate(next);
            season.advanceMatch();
        }
        int played = 0;
        for (Match match : season.getSchedule()) if (match.isPlayed()) played++;
        int[] live = totals(season);
        require(live[0] == played, "Jogos registrados: " + live[0] + " de " + played);
        require(live[1] == season.getPlayoffSeries().size(), "Cada série decidida é um capítulo.");

        Field field = League.class.getDeclaredField("rivalries");
        field.setAccessible(true);
        field.set(season, null);
        int[] rebuilt = totals(season);
        require(java.util.Arrays.equals(live, rebuilt), "O save antigo reconstruiu outro retrospecto: "
            + java.util.Arrays.toString(live) + " / " + java.util.Arrays.toString(rebuilt));
    }

    private static int[] totals(League season) {
        int matches = 0, decisions = 0, heat = 0;
        for (int i = 0; i < season.getClubs().size(); i++) for (int j = i + 1; j < season.getClubs().size(); j++) {
            RivalryBook.Rivalry rivalry = season.getRivalries().between(season.getClubs().get(i), season.getClubs().get(j));
            matches += rivalry.getMatches();
            decisions += rivalry.getDecisions().size();
            heat += rivalry.getHeat();
        }
        return new int[]{matches, decisions, heat};
    }

    private static void final1969(RivalryBook book, Club winner) {
        book.record(1969, match(300, winner == us ? 1 : 0, winner == us ? 0 : 1, "FINAL"), series("FINAL", winner));
    }

    private static PlayoffSeries series(String round, Club winner) {
        PlayoffSeries series = new PlayoffSeries("S", round, us, them, 1);
        series.recordGame(winner);
        return series;
    }

    private static void advanceYear() {
        try {
            Field season = League.class.getDeclaredField("currentSeason");
            season.setAccessible(true);
            season.setInt(league, league.getCurrentSeason() + 1);
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private static void reset(String first, String second) {
        league = new League("Rivalidades", 1969);
        us = club(first);
        them = club(second);
    }

    private static Club club(String name) {
        Club club = new Club(name, "Brasil", "Ocidental", 70, 10_000_000, "Estádio " + name, "");
        league.addClub(club);
        return club;
    }

    private static Match match(int day, int ours, int theirs, String stage) {
        Match match = new Match(us, them);
        match.setStage(stage);
        match.setDate(day(day));
        match.setResult(ours, theirs);
        return match;
    }

    private static Date day(int day) { return new GregorianCalendar(1969, Calendar.JANUARY, day, 15, 0).getTime(); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
