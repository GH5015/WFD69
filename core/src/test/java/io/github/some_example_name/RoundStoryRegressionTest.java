package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.RoundStory;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

/** A manchete da rodada precisa refletir a tabela e a sequência reais. */
public final class RoundStoryRegressionTest {
    private static League league;
    private static Club us, rival, third, fourth;

    public static void main(String[] args) {
        reset();
        require(RoundStory.of(league, us, day(1)) == null, "Clube sem jogo não tem história.");

        play(1, us, third, 0, 1);
        play(1, rival, fourth, 1, 0);
        RoundStory story = RoundStory.of(league, us, day(1));
        require(story.getTone() == RoundStory.Tone.BAD && story.getPreviousRank() == 0,
            "A estreia não pode inventar uma posição anterior.");

        play(2, us, fourth, 3, 0);
        play(2, third, rival, 0, 1);
        story = RoundStory.of(league, us, day(2));
        require(story.getRank() == 2 && story.getPreviousRank() > story.getRank(), "Posição antes/depois incorreta.");

        play(3, us, rival, 2, 0);
        story = RoundStory.of(league, us, day(3));
        require(story.getPreviousRank() == 2 && story.getRank() == 1, "Deveria subir do 2º para o 1º.");
        require(story.getTone() == RoundStory.Tone.GREAT && story.getHeadline().contains("liderança"),
            "Assumir a liderança deve ser a manchete.");
        require(RoundStory.of(league, us, day(2)).getRank() == 2, "Rever uma rodada antiga não usa jogos futuros.");

        play(4, third, us, 0, 1);
        story = RoundStory.of(league, us, day(4));
        require(story.getWinStreak() == 3 && story.getHeadline().contains("3 vitórias seguidas"),
            "Três vitórias seguidas devem aparecer.");

        play(5, us, fourth, 1, 2);
        require(RoundStory.of(league, us, day(5)).getWinStreak() == 0, "A derrota encerra a sequência.");

        Match next = new Match(rival, us);
        next.setStage("REGULAR");
        next.setDate(day(6));
        league.getSchedule().add(0, next);
        require(!RoundStory.nextStake(league, us).isEmpty(), "O confronto direto deve gerar expectativa.");
        System.out.println("Round story: standings, streaks and stakes OK.");
    }

    private static void reset() {
        league = new League("Histórias", 1969);
        us = club("Nosso Clube");
        rival = club("Rival");
        third = club("Terceiro");
        fourth = club("Quarto");
    }

    private static Club club(String name) {
        Club club = new Club(name, "Brasil", "Ocidental", 70, 10_000_000, "Estádio " + name, "");
        league.addClub(club);
        return club;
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
