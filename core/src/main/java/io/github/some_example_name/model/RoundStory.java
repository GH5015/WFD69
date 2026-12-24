package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * O que a rodada significou para um clube: posição antes e depois, sequência e
 * o que está em jogo na próxima partida. Só lê resultados; nada é salvo.
 */
public final class RoundStory {
    public enum Tone { GREAT, GOOD, NEUTRAL, BAD }

    private final int previousRank;
    private final int rank;
    private final int winStreak;
    private final String headline;
    private final Tone tone;

    private RoundStory(int previousRank, int rank, int winStreak, String headline, Tone tone) {
        this.previousRank = previousRank;
        this.rank = rank;
        this.winStreak = winStreak;
        this.headline = headline;
        this.tone = tone;
    }

    /** Null quando o clube não jogou na rodada. */
    public static RoundStory of(League league, Club club, Date roundDate) {
        if (league == null || club == null || roundDate == null) return null;
        List<Match> played = playedBy(league, club, roundDate);
        if (played.isEmpty()) return null;
        Match last = played.get(played.size() - 1);
        if (league.getRoundNumberForDate(last.getDate()) != league.getRoundNumberForDate(roundDate)) return null;

        int margin = margin(last, club);
        int wins = streak(played, club, 1, 3);
        int unbeaten = streak(played, club, 0, 3);
        int winless = streak(played, club, -99, 0);
        String conference = club.getConference();
        // Antes da segunda rodada não há posição anterior com significado.
        int before = played.size() > 1 ? rankOf(league.getStandingsBefore(conference, roundDate), club) : 0;
        int now = rankOf(league.getStandingsBefore(conference, dayAfter(roundDate)), club);
        int places = league.getConferencePlayoffPlaces(conference);
        String name = club.getName();

        if (before > 1 && now == 1)
            return new RoundStory(before, now, wins, name + " assume a liderança da conferência!", Tone.GREAT);
        if (wins >= 5)
            return new RoundStory(before, now, wins, wins + " vitórias seguidas: ninguém para o " + name + "!", Tone.GREAT);
        if (before > places && now <= places && now > 0)
            return new RoundStory(before, now, wins, name + " entra na zona de playoffs!", Tone.GREAT);
        RivalryBook.Rivalry rivalry = league.getRivalries().between(last.getHomeTeam(), last.getAwayTeam());
        if (margin != 0 && rivalry.getLevel() >= RivalryBook.CLASSIC_LEVEL) {
            String other = rivalry.opponentOf(name);
            return margin > 0
                ? new RoundStory(before, now, wins, (margin >= 4 ? "Goleada no clássico! " : "O clássico é nosso! ") + name + " bate " + other + ".", Tone.GREAT)
                : new RoundStory(before, now, wins, "Clássico perdido: " + other + " leva a melhor.", Tone.BAD);
        }
        if (wins >= 3)
            return new RoundStory(before, now, wins, name + " embala: " + wins + " vitórias seguidas!", Tone.GOOD);
        if (margin >= 4)
            return new RoundStory(before, now, wins, "Goleada! " + name + " vence por " + margin + " gols de diferença.", Tone.GOOD);
        if (before > 0 && before <= places && now > places)
            return new RoundStory(before, now, wins, name + " deixa a zona de playoffs.", Tone.BAD);
        if (before == 1 && now > 1)
            return new RoundStory(before, now, wins, name + " perde a liderança da conferência.", Tone.BAD);
        if (unbeaten >= 5)
            return new RoundStory(before, now, wins, name + " chega a " + unbeaten + " jogos sem perder.", Tone.GOOD);
        if (winless >= 4)
            return new RoundStory(before, now, wins, "Pressão: " + name + " não vence há " + winless + " jogos.", Tone.BAD);
        if (margin > 0)
            return new RoundStory(before, now, wins, name + " venceu sua partida.", Tone.GOOD);
        if (margin < 0)
            return new RoundStory(before, now, wins, name + " foi superado nesta rodada.", Tone.BAD);
        return new RoundStory(before, now, wins, name + " empatou sua partida.", Tone.NEUTRAL);
    }

    /** O que a próxima partida regular pode mudar; vazio quando nada se destaca. */
    public static String nextStake(League league, Club club) {
        Match next = league == null || club == null ? null : league.getNextMatchForClub(club);
        if (next == null || next.isPlayed() || !"REGULAR".equals(next.getStage())) return "";
        Club rival = next.getHomeTeam() == club ? next.getAwayTeam() : next.getHomeTeam();
        RivalryBook.Rivalry rivalry = league.getRivalries().between(club, rival);
        RivalryBook.Decision wound = rivalry.getOpenWound(club.getName(), league.getCurrentSeason());
        if (wound != null) return "Hora da revanche: " + wound.describe() + ".";
        if (rivalry.getLevel() >= RivalryBook.CLASSIC_LEVEL) return "Semana de clássico: " + rivalry.getLabel() + ".";
        String conference = club.getConference();
        List<StandingsRow> table = league.getFullStandings(conference);
        int rank = rankOf(table, club);
        if (rank == 0 || table.get(rank - 1).matches == 0) return "";
        StandingsRow own = table.get(rank - 1);
        int rivalRank = rankOf(table, rival);
        int places = league.getConferencePlayoffPlaces(conference);

        if (rank > 1 && own.points + 3 > table.get(0).points) return "Vencer pode valer a liderança.";
        if (rivalRank == 1) return "Pela frente, o líder da conferência.";
        if (rank > places && places > 0 && own.points + 3 > table.get(places - 1).points)
            return "Vencer pode valer a zona de playoffs.";
        if (rank == 1) return "Hora de defender a liderança.";
        if (rivalRank > 0 && Math.abs(table.get(rivalRank - 1).points - own.points) <= 3)
            return "Confronto direto na classificação.";
        return "";
    }

    public int getPreviousRank() { return previousRank; }
    public int getRank() { return rank; }
    public int getWinStreak() { return winStreak; }
    public String getHeadline() { return headline; }
    public Tone getTone() { return tone; }

    private static List<Match> playedBy(League league, Club club, Date until) {
        Date end = dayAfter(until);
        List<Match> played = new ArrayList<>();
        for (Match match : league.getSchedule()) {
            if (match.isPlayed() && "REGULAR".equals(match.getStage()) && match.getDate() != null
                && match.getDate().before(end) && (match.getHomeTeam() == club || match.getAwayTeam() == club)) {
                played.add(match);
            }
        }
        played.sort(Comparator.comparing(Match::getDate));
        return played;
    }

    /** Jogos seguidos, do mais recente para trás, com saldo entre min e max (3 = qualquer vitória). */
    private static int streak(List<Match> played, Club club, int min, int max) {
        int count = 0;
        for (int index = played.size() - 1; index >= 0; index--) {
            int margin = Math.min(3, margin(played.get(index), club));
            if (margin < min || margin > max) break;
            count++;
        }
        return count;
    }

    private static int margin(Match match, Club club) {
        int difference = match.getHomeGoals() - match.getAwayGoals();
        return match.getHomeTeam() == club ? difference : -difference;
    }

    private static int rankOf(List<StandingsRow> table, Club club) {
        for (int index = 0; index < table.size(); index++) if (table.get(index).club == club) return index + 1;
        return 0;
    }

    private static Date dayAfter(Date date) {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        calendar.add(java.util.Calendar.DATE, 1);
        return calendar.getTime();
    }
}
