package io.github.some_example_name;

import io.github.some_example_name.model.CareerBook;
import io.github.some_example_name.model.CareerBook.Goal;
import io.github.some_example_name.model.CareerBook.Metric;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.ManagerCareer;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.RecordBook;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;

/** Conquistas contam cada fato uma vez; recordes só caem quando superados. */
public final class CareerBookRegressionTest {
    private static League league;
    private static Club us, rival;
    private static ManagerCareer career;

    public static void main(String[] args) throws Exception {
        matchesCountOnce();
        saveKeepsProgress();
        newClubDoesNotInheritResults();
        recordsNeedToBeBeaten();
        System.out.println("Career book: achievements, saves, job changes and records OK.");
    }

    private static void matchesCountOnce() {
        reset();
        sync();
        require(career.getBook().getUnlockedCount() == 0, "Carreira nova não tem conquistas.");
        play(1, us, rival, 5, 0);
        sync();
        sync();
        require(value(Metric.WINS) == 1 && value(Metric.GOALS) == 5, "O mesmo jogo foi contado duas vezes.");
        require(career.getBook().isUnlocked(Goal.FIRST_WIN) && career.getBook().isUnlocked(Goal.MARGIN_4),
            "Primeira vitória e goleada deveriam sair juntas.");
        require(career.getBook().pollNotice() != null, "A conquista precisa ser anunciada.");
        while (career.getBook().pollNotice() != null) { }
        play(2, rival, us, 1, 1);
        play(3, us, rival, 1, 0);
        play(4, rival, us, 0, 2);
        play(5, us, rival, 3, 1);
        sync();
        require(value(Metric.WIN_STREAK) == 3 && value(Metric.UNBEATEN) == 5, "O empate encerra a sequência de vitórias, não a invicta.");
        play(6, us, rival, 0, 1);
        sync();
        require(value(Metric.WIN_STREAK) == 3 && career.getBook().isUnlocked(Goal.STREAK_3), "A melhor sequência não pode regredir.");
        require(career.getBook().closest(career, 3).size() == 3, "Sempre deve haver metas próximas.");
    }

    private static void saveKeepsProgress() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(new Object[]{league, us, career});
        out.flush();
        Object[] loaded = (Object[]) new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())).readObject();
        ManagerCareer copy = (ManagerCareer) loaded[2];
        int wins = value(Metric.WINS);
        copy.getBook().sync((League) loaded[0], (Club) loaded[1], copy);
        require(copy.getBook().progress(copy, Metric.WINS) == wins, "Carregar o save repetiu os resultados.");
        require(copy.getBook().pollNotice() == null, "Carregar o save anunciou conquistas antigas.");
        require(copy.getBook().getUnseenCount() > 0, "O indicador de conquistas novas precisa ser salvo.");
    }

    private static void newClubDoesNotInheritResults() {
        int wins = value(Metric.WINS);
        career.startJob(rival);
        career.getBook().sync(league, rival, career);
        require(value(Metric.WINS) == wins, "Vitórias anteriores à chegada não são do técnico.");
        play(7, rival, us, 2, 0);
        career.getBook().sync(league, rival, career);
        require(value(Metric.WINS) == wins + 1, "Vitórias pelo novo clube precisam contar.");
    }

    private static void recordsNeedToBeBeaten() {
        reset();
        Player ours = player("Nosso Artilheiro", us);
        Player theirs = player("Artilheiro Rival", rival);
        for (int i = 0; i < 10; i++) theirs.addGoal();
        for (int i = 0; i < 4; i++) ours.addGoal();
        play(1, us, rival, 4, 1);
        sync();
        require(value(Metric.RECORDS) == 0, "Na primeira temporada não há recorde a quebrar.");
        require(leader(RecordBook.Category.SEASON_GOALS).getValue() == 10, "O livro precisa mostrar a temporada em andamento.");
        league.getHistory().captureSeason(league);
        require(leader(RecordBook.Category.SEASON_GOALS).getValue() == 10
            && RecordBook.ranking(league, RecordBook.Category.SEASON_GOALS).size() == 2, "A temporada arquivada foi somada em dobro.");
        league.startNewSeason();

        for (int i = 0; i < 10; i++) ours.addGoal();
        play(1, us, rival, 1, 0);
        sync();
        require(value(Metric.RECORDS) == 0, "Igualar não é quebrar.");
        require(hasNotice("RECORDE DO CLUBE"), "Superar a marca do próprio clube deve ser avisado.");
        require(leader(RecordBook.Category.CAREER_GOALS).getValue() == 14, "A carreira soma arquivo e temporada atual.");
        ours.addGoal();
        play(2, us, rival, 1, 0);
        sync();
        ours.addGoal();
        play(3, us, rival, 1, 0);
        sync();
        require(hasNotice("RECORDE DA LIGA") && !hasNotice("RECORDE"), "Cada recorde é anunciado uma vez.");
        require(value(Metric.RECORDS) == 1, "O recorde da temporada deve ser contado uma única vez.");
        require(career.getBook().isUnlocked(Goal.RECORD_1), "Quebrar um recorde vale conquista.");
        List<RecordBook.ClubMark> clubs = RecordBook.clubRecords(league);
        require(clubs.size() == 5 && clubs.get(1).getClubName().equals(us.getName()), "Mais pontos na temporada é nosso.");
    }

    private static RecordBook.Mark leader(RecordBook.Category category) { return RecordBook.ranking(league, category).get(0); }
    private static int value(Metric metric) { return career.getBook().progress(career, metric); }
    /** Consome a fila de avisos procurando pelo título. */
    private static boolean hasNotice(String heading) {
        boolean found = false;
        for (CareerBook.Notice notice; (notice = career.getBook().pollNotice()) != null; ) found |= notice.getHeading().startsWith(heading);
        return found;
    }
    private static void sync() { career.getBook().sync(league, us, career); }

    private static void reset() {
        league = new League("Conquistas", 1969);
        us = club("Nosso Clube");
        rival = club("Rival");
        career = new ManagerCareer();
        career.startJob(us);
    }

    private static Club club(String name) {
        Club club = new Club(name, "Brasil", "Ocidental", 70, 10_000_000, "Estádio " + name, "");
        league.addClub(club);
        return club;
    }

    private static Player player(String name, Club club) {
        Player player = new Player(name, "Brasil", Position.ST, Position.CF, 24, null, 85, 1_000_000);
        player.transferTo(club);
        return player;
    }

    private static void play(int day, Club home, Club away, int homeGoals, int awayGoals) {
        Match match = new Match(home, away);
        match.setStage("REGULAR");
        match.setDate(day(day));
        match.setResult(homeGoals, awayGoals);
        league.getSchedule().add(match);
    }

    private static Date day(int day) { return new GregorianCalendar(1969, Calendar.FEBRUARY, day, 15, 0).getTime(); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
