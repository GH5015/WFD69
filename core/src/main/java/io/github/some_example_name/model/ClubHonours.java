package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Conquistas de um clube: os títulos da WFL e de conferência vencidos desde 1969 e, à parte, os de antes da liga. */
public final class ClubHonours {
    /** Uma linha do mural: ano, conquista e se foi título. */
    public static final class Entry {
        public final int year;
        public final String title;
        public final String detail;
        public final boolean champion;

        private Entry(int year, String title, String detail, boolean champion) {
            this.year = year;
            this.title = title;
            this.detail = detail;
            this.champion = champion;
        }
    }

    /** Conquistas anteriores à criação da liga. */
    public final ClubProfile before;
    public final int leagues;
    public final int conferences;
    public final int runnerUps;
    /** Finais da WFL disputadas, da mais recente para a mais antiga. */
    public final List<Entry> finals;
    /** Finais da WFL e títulos de conferência, do mais recente para o mais antigo. */
    public final List<Entry> campaign;
    /** Prêmios individuais recebidos por atletas que defendiam o clube. */
    public final List<Entry> awards;

    private ClubHonours(ClubProfile profile, List<Entry> finals, List<Entry> conferenceTitles, List<Entry> awards) {
        this.before = profile;
        this.finals = finals;
        this.awards = awards;
        int titles = 0;
        for (Entry entry : finals) if (entry.champion) titles++;
        this.leagues = titles;
        this.runnerUps = finals.size() - titles;
        this.conferences = conferenceTitles.size();
        this.campaign = new ArrayList<>(finals);
        campaign.addAll(conferenceTitles);
        campaign.sort((a, b) -> Integer.compare(b.year, a.year)); // estável: a final vem antes no mesmo ano
    }

    public static ClubHonours of(League league, Club club) {
        List<Entry> finals = new ArrayList<>(), awards = new ArrayList<>(), conferences = new ArrayList<>();
        String conference = club.getConference();
        LeagueHistory history = league == null ? null : league.getHistory();
        if (history != null) {
            String name = club.getName();
            Map<String, Boolean> played = new LinkedHashMap<>();
            for (LeagueHistory.PlayerCareer career : history.getPlayerCareers()) {
                for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
                    if (name.equals(season.getClubName())) played.put(season.getYear() + career.getPlayerName(), true);
                }
            }
            List<LeagueHistory.SeasonRecord> seasons = history.getSeasons();
            seasons.sort((a, b) -> Integer.compare(b.getYear(), a.getYear()));
            for (LeagueHistory.SeasonRecord season : seasons) {
                int year = season.getYear();
                if (name.equals(season.getChampion())) finals.add(new Entry(year, "CAMPEÃO DA WFL", "Final contra " + season.getRunnerUp(), true));
                else if (name.equals(season.getRunnerUp())) finals.add(new Entry(year, "VICE-CAMPEÃO", "Título de " + season.getChampion(), false));
                if (name.equals(LeagueHistory.conferenceChampion(league, season, conference))) conferences.add(conferenceTitle(year, conference));
                String[][] winners = {{"MVP DA TEMPORADA", season.getMvp()}, {"ARTILHEIRO", season.getTopScorer()},
                    {"LÍDER EM ASSISTÊNCIAS", season.getAssistLeader()}, {"MELHOR JOVEM", season.getBestYoung()},
                    {"ESTREANTE DO ANO", season.getRookieOfYear()}, {"MELHOR GOLEIRO", season.getBestGoalkeeper()},
                    {"MELHOR DEFENSOR", season.getBestDefender()}};
                for (String[] winner : winners) {
                    if (winner[1] != null && played.containsKey(year + winner[1])) awards.add(new Entry(year, winner[0], winner[1], true));
                }
            }
        }
        // A taça sai no fim da fase regular, antes de a temporada ser arquivada.
        if (league != null && (history == null || history.findSeason(league.getCurrentSeason()) == null)
            && league.getConferenceChampion(conference) == club) {
            conferences.add(conferenceTitle(league.getCurrentSeason(), conference));
        }
        return new ClubHonours(ClubProfile.forClub(club), finals, conferences, awards);
    }

    private static Entry conferenceTitle(int year, String conference) {
        return new Entry(year, "CAMPEÃO DA CONFERÊNCIA", "Conferência " + conference, true);
    }
}
