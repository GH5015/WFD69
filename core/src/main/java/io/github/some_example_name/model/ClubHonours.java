package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Conquistas de um clube: o acervo histórico do catálogo somado ao que foi vencido nesta carreira. */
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

    public final int historicLeagues;
    public final int worldCups;
    public final int regionals;
    public final int careerLeagues;
    public final int careerRunnerUps;
    /** Decisões disputadas nesta carreira, da mais recente para a mais antiga. */
    public final List<Entry> finals;
    /** Prêmios individuais recebidos por atletas que defendiam o clube. */
    public final List<Entry> awards;

    private ClubHonours(ClubProfile profile, List<Entry> finals, List<Entry> awards) {
        this.historicLeagues = profile.wflTitles;
        this.worldCups = profile.worldCups;
        this.regionals = profile.regionalTitles;
        this.finals = finals;
        this.awards = awards;
        int titles = 0;
        for (Entry entry : finals) if (entry.champion) titles++;
        this.careerLeagues = titles;
        this.careerRunnerUps = finals.size() - titles;
    }

    public int leagues() { return historicLeagues + careerLeagues; }

    public static ClubHonours of(League league, Club club) {
        List<Entry> finals = new ArrayList<>(), awards = new ArrayList<>();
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
                String[][] winners = {{"MVP DA TEMPORADA", season.getMvp()}, {"ARTILHEIRO", season.getTopScorer()},
                    {"LÍDER EM ASSISTÊNCIAS", season.getAssistLeader()}, {"MELHOR JOVEM", season.getBestYoung()},
                    {"ESTREANTE DO ANO", season.getRookieOfYear()}, {"MELHOR GOLEIRO", season.getBestGoalkeeper()},
                    {"MELHOR DEFENSOR", season.getBestDefender()}};
                for (String[] winner : winners) {
                    if (winner[1] != null && played.containsKey(year + winner[1])) awards.add(new Entry(year, winner[0], winner[1], true));
                }
            }
        }
        return new ClubHonours(ClubProfile.forClub(club), finals, awards);
    }
}
