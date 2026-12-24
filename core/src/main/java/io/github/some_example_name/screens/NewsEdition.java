package io.github.some_example_name.screens;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEra;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.StandingsRow;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** O conteúdo de uma edição semanal, igual em qualquer meio; cada era só muda a apresentação. */
final class NewsEdition {
    static final Locale PT_BR = new Locale("pt", "BR");

    final NewsEvent lead, featured, secondary;
    final List<Match> matches;
    final List<StandingsRow> standings;
    final NewsEra era;
    /** Primeira edição da liga neste meio. */
    final boolean debut;

    NewsEdition(Main game, List<NewsEvent> events) {
        lead = events.get(0);
        featured = selectOther(events, lead, null, NewsEvent.Category.DESTAQUE);
        secondary = selectOther(events, lead, featured, NewsEvent.Category.HISTORIA);
        matches = recentMatches(game, lead.getDate());
        standings = game.league.getFullStandings(null);
        era = NewsEra.of(lead.getDate(), game.league.getCurrentSeason());
        debut = era.isDebut(events, game.league.getNewsHistory());
    }

    String date() { return formatDate(lead.getDate()); }

    int year() {
        Calendar calendar = Calendar.getInstance();
        if (lead.getDate() != null) calendar.setTime(lead.getDate());
        return calendar.get(Calendar.YEAR);
    }

    static String score(Match match) {
        return match.getHomeTeam().getName() + " " + match.getHomeGoals() + " x " + match.getAwayGoals()
            + " " + match.getAwayTeam().getName();
    }

    static String upper(String text) { return text == null ? "" : text.toUpperCase(PT_BR); }

    /** Partidas, gols e empates da semana, em uma ou duas frases. */
    String weekLine() {
        if (matches.isEmpty()) return "A semana não teve partidas disputadas na WFL.";
        int goals = 0, draws = 0;
        for (Match match : matches) {
            goals += match.getHomeGoals() + match.getAwayGoals();
            if (match.getHomeGoals() == match.getAwayGoals()) draws++;
        }
        return matches.size() + (matches.size() == 1 ? " partida e " : " partidas e ")
            + goals + (goals == 1 ? " gol na semana. " : " gols na semana. ")
            + (draws == 0 ? "Nenhum empate registrado."
            : draws + (draws == 1 ? " confronto terminou empatado." : " confrontos terminaram empatados."));
    }

    boolean hasLeader() { return !standings.isEmpty() && standings.get(0).matches > 0; }

    String leaderLine() {
        if (!hasLeader()) return "A fase regular ainda não tem resultados registrados na classificação.";
        StandingsRow leader = standings.get(0);
        return leader.club.getName() + " lidera com " + leader.points + (leader.points == 1 ? " ponto em " : " pontos em ")
            + leader.matches + (leader.matches == 1 ? " jogo da fase regular." : " jogos da fase regular.");
    }

    /** Jogo da semana com mais gols, ou null se não houve partidas. */
    Match highestScoring() {
        return matches.stream().max(Comparator.comparingInt(m -> m.getHomeGoals() + m.getAwayGoals())).orElse(null);
    }

    /** Clube citado na matéria; na dúvida, o que aparece primeiro no texto. */
    Club clubIn(NewsEvent event) {
        if (event == null) return null;
        String text = upper(event.getHeadline() + " " + event.getBody());
        Club found = null;
        int first = Integer.MAX_VALUE;
        for (StandingsRow row : standings) {
            int at = text.indexOf(upper(row.club.getName()));
            if (at >= 0 && at < first) {
                first = at;
                found = row.club;
            }
        }
        return found;
    }

    private static List<Match> recentMatches(Main game, Date date) {
        Date end = date == null ? game.league.getCurrentDate() : date;
        List<Match> matches = new ArrayList<>();
        if (end == null) return matches;
        Calendar start = Calendar.getInstance();
        start.setTime(end);
        start.add(Calendar.DATE, -7);
        for (Match match : game.league.getSchedule()) {
            if (match.isPlayed() && match.getDate() != null
                && !match.getDate().before(start.getTime()) && !match.getDate().after(end)) matches.add(match);
        }
        matches.sort(Comparator.comparing(Match::getDate).reversed());
        return matches;
    }

    private static NewsEvent selectOther(List<NewsEvent> edition, NewsEvent lead, NewsEvent used, NewsEvent.Category preferred) {
        for (NewsEvent event : edition) if (event != lead && event != used && event.getCategory() == preferred) return event;
        for (NewsEvent event : edition) if (event != lead && event != used) return event;
        return null;
    }

    static String formatDate(Date date) {
        return date == null ? "WFL NEWS" : new SimpleDateFormat("dd 'de' MMMM 'de' yyyy", PT_BR).format(date).toUpperCase(PT_BR);
    }
}
