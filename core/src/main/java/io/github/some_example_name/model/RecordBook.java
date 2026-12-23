package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Livro de recordes da WFL. Soma o arquivo das temporadas encerradas ao que está
 * acontecendo na temporada atual, sem guardar nem alterar nada.
 */
public final class RecordBook {
    public enum Category {
        CAREER_GOALS("MAIS GOLS NA CARREIRA", "gols", false),
        SEASON_GOALS("MAIS GOLS EM UMA TEMPORADA", "gols", true),
        CAREER_ASSISTS("MAIS ASSISTÊNCIAS NA CARREIRA", "assistências", false),
        SEASON_ASSISTS("MAIS ASSISTÊNCIAS EM UMA TEMPORADA", "assistências", true),
        CAREER_GAMES("MAIS JOGOS", "partidas", false),
        CAREER_TITLES("MAIS TÍTULOS", "títulos", false);
        private final String title;
        private final String unit;
        private final boolean singleSeason;
        Category(String title, String unit, boolean singleSeason) {
            this.title = title; this.unit = unit; this.singleSeason = singleSeason;
        }
        public String getTitle() { return title; }
        public String getUnit() { return unit; }
        public boolean isSingleSeason() { return singleSeason; }
    }

    public static final class Mark {
        private final Category category;
        private final String playerId;
        private final String name;
        private final String detail;
        private final int value;
        private final boolean active;
        Mark(Category category, String playerId, String name, String detail, int value, boolean active) {
            this.category = category; this.playerId = playerId; this.name = name;
            this.detail = detail; this.value = value; this.active = active;
        }
        public Category getCategory() { return category; }
        public String getPlayerId() { return playerId; }
        public String getName() { return name; }
        /** Clube atual, "carreira encerrada" ou clube e ano, conforme a categoria. */
        public String getDetail() { return detail; }
        public int getValue() { return value; }
        /** A marca ainda pode crescer: o jogador está em atividade na liga. */
        public boolean isActive() { return active; }
    }

    private RecordBook() { }

    /** Marcas em ordem decrescente; empates favorecem quem chegou primeiro ao arquivo. */
    public static List<Mark> ranking(League league, Category category) {
        Map<String, Player> active = activePlayers(league);
        boolean live = league.getHistory().findSeason(league.getCurrentSeason()) == null;
        List<Mark> marks = new ArrayList<>();
        for (LeagueHistory.PlayerCareer career : league.getHistory().getPlayerCareers()) {
            Player player = active.get(career.getPlayerId());
            if (category.singleSeason) {
                for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
                    add(marks, category, career.getPlayerId(), career.getPlayerName(),
                        season.getClubName() + " • " + season.getYear(), archived(category, season), false);
                }
                continue;
            }
            int value = category == Category.CAREER_TITLES ? career.getTitles() : 0;
            if (category != Category.CAREER_TITLES) for (LeagueHistory.PlayerSeason season : career.getSeasons()) value += archived(category, season);
            if (live && player != null) value += current(category, player);
            add(marks, category, career.getPlayerId(), career.getPlayerName(),
                player == null ? "Fora da liga" : clubOf(player), value, player != null);
        }
        if (live) for (Map.Entry<String, Player> entry : active.entrySet()) {
            Player player = entry.getValue();
            if (!category.singleSeason && league.getHistory().getPlayerCareer(entry.getKey()) != null) continue;
            add(marks, category, entry.getKey(), player.getName(),
                category.singleSeason ? clubOf(player) + " • " + league.getCurrentSeason() : clubOf(player),
                current(category, player), true);
        }
        marks.sort(Comparator.comparingInt(Mark::getValue).reversed());
        return marks;
    }

    /** Melhor marca entre os jogadores do clube, ou null se ninguém pontuou. */
    public static Mark bestOf(List<Mark> ranking, League league, Club club) {
        for (Mark mark : ranking) if (belongs(club, mark.playerId)) return mark;
        return null;
    }

    /**
     * Recordes que estão nas mãos de jogadores do clube por causa da temporada
     * atual. Sem temporada arquivada não há recorde: tudo seria inédito.
     */
    static List<Mark> brokenBy(League league, Club club) {
        List<Mark> broken = new ArrayList<>();
        LeagueHistory history = league.getHistory();
        int seasons = history.getSeasons().size();
        if (seasons == 0 || history.findSeason(league.getCurrentSeason()) != null) return broken;
        for (Category category : new Category[]{Category.SEASON_GOALS, Category.SEASON_ASSISTS, Category.CAREER_GOALS, Category.CAREER_ASSISTS}) {
            if (!category.singleSeason && seasons < 2) continue;
            List<Mark> ranking = ranking(league, category);
            if (ranking.size() < 2) continue;
            Mark leader = ranking.get(0);
            if (!leader.active || !belongs(club, leader.playerId)) continue;
            int previous = 0;
            for (LeagueHistory.PlayerCareer career : history.getPlayerCareers()) {
                int total = 0;
                for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
                    int value = archived(category, season);
                    total = category.singleSeason ? Math.max(total, value) : total + value;
                }
                previous = Math.max(previous, total);
                // Já era o dono do recorde de carreira: ampliar não é quebrar.
                if (!category.singleSeason && career.getPlayerId().equals(leader.playerId) && total >= ranking.get(1).value) previous = Integer.MAX_VALUE;
            }
            if (leader.value > previous && leader.value > ranking.get(1).value) broken.add(leader);
        }
        return broken;
    }

    /** Marcas da temporada atual acima de qualquer outra já arquivada pelo próprio clube. */
    static List<Mark> clubRecordsBrokenBy(League league, Club club) {
        List<Mark> broken = new ArrayList<>();
        if (league.getHistory().findSeason(league.getCurrentSeason()) != null) return broken;
        for (Category category : new Category[]{Category.SEASON_GOALS, Category.SEASON_ASSISTS}) {
            int previous = 0;
            for (LeagueHistory.PlayerCareer career : league.getHistory().getPlayerCareers()) {
                for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
                    if (season.getClubName().equals(club.getName())) previous = Math.max(previous, archived(category, season));
                }
            }
            if (previous == 0) continue;
            for (Mark mark : ranking(league, category)) {
                if (mark.value <= previous) break;
                if (!mark.active || !belongs(club, mark.playerId)) continue;
                broken.add(mark);
                break;
            }
        }
        return broken;
    }

    private static void add(List<Mark> marks, Category category, String id, String name, String detail, int value, boolean active) {
        if (value > 0) marks.add(new Mark(category, id, name, detail, value, active));
    }

    private static int archived(Category category, LeagueHistory.PlayerSeason season) {
        switch (category) {
            case CAREER_GOALS: case SEASON_GOALS: return season.getGoals();
            case CAREER_ASSISTS: case SEASON_ASSISTS: return season.getAssists();
            case CAREER_GAMES: return season.getAppearances();
            default: return 0;
        }
    }

    private static int current(Category category, Player player) {
        switch (category) {
            case CAREER_GOALS: case SEASON_GOALS: return player.getSeasonGoals();
            case CAREER_ASSISTS: case SEASON_ASSISTS: return player.getSeasonAssists();
            case CAREER_GAMES: return player.getSeasonAppearances();
            default: return 0;
        }
    }

    private static Map<String, Player> activePlayers(League league) {
        Map<String, Player> players = new java.util.LinkedHashMap<>();
        for (Club club : league.getClubs()) for (Player player : club.getSquad()) players.put(LeagueHistory.playerKey(player), player);
        return players;
    }

    private static boolean belongs(Club club, String playerId) {
        if (club != null) for (Player player : club.getSquad()) if (LeagueHistory.playerKey(player).equals(playerId)) return true;
        return false;
    }

    private static String clubOf(Player player) {
        return player.getCurrentClub() == null ? "Sem clube" : player.getCurrentClub().getName();
    }

    /** Recorde coletivo: título, clube dono e a marca já escrita. */
    public static final class ClubMark {
        private final String title;
        private final String clubName;
        private final String value;
        ClubMark(String title, String clubName, String value) { this.title = title; this.clubName = clubName; this.value = value; }
        public String getTitle() { return title; }
        public String getClubName() { return clubName; }
        public String getValue() { return value; }
    }

    public static List<ClubMark> clubRecords(League league) {
        LeagueHistory history = league.getHistory();
        LeagueHistory.ClubSeasonMark points = history.getBestPoints();
        LeagueHistory.ClubSeasonMark goals = history.getBestGoals();
        if (history.findSeason(league.getCurrentSeason()) == null) {
            for (StandingsRow row : league.getFullStandings(null)) {
                points = LeagueHistory.better(points, row.club, row.points, league.getCurrentSeason());
                goals = LeagueHistory.better(goals, row.club, row.goalsFor, league.getCurrentSeason());
            }
        }
        Club unbeaten = null;
        Club margin = null;
        for (Club club : league.getClubs()) {
            if (unbeaten == null || club.getMaxUnbeatenStreak() > unbeaten.getMaxUnbeatenStreak()) unbeaten = club;
            if (margin == null || club.getMaxWinMargin() > margin.getMaxWinMargin()) margin = club;
        }
        Map<String, Integer> titles = new HashMap<>();
        String champion = null;
        for (LeagueHistory.SeasonRecord season : history.getSeasons()) {
            titles.merge(season.getChampion(), 1, Integer::sum);
            if (champion == null || titles.get(season.getChampion()) > titles.get(champion)) champion = season.getChampion();
        }
        List<ClubMark> records = new ArrayList<>();
        records.add(mark("MAIS TÍTULOS", champion, champion == null ? 0 : titles.get(champion), champion != null && titles.get(champion) == 1 ? " título" : " títulos"));
        records.add(season("MAIS PONTOS EM UMA TEMPORADA", points, " pontos • "));
        records.add(season("MAIS GOLS EM UMA TEMPORADA", goals, " gols • "));
        records.add(mark("MAIOR INVENCIBILIDADE", unbeaten == null ? null : unbeaten.getName(), unbeaten == null ? 0 : unbeaten.getMaxUnbeatenStreak(), " jogos"));
        boolean anyWin = margin != null && margin.getMaxWinMargin() > 0;
        records.add(new ClubMark("MAIOR GOLEADA", anyWin ? margin.getName() : "—", anyWin ? margin.getBiggestWin() : "Sem registro"));
        return records;
    }

    private static ClubMark mark(String title, String club, int value, String unit) {
        return new ClubMark(title, value > 0 ? club : "—", value > 0 ? value + unit : "Sem registro");
    }
    private static ClubMark season(String title, LeagueHistory.ClubSeasonMark mark, String unit) {
        return new ClubMark(title, mark == null ? "—" : mark.getClubName(), mark == null ? "Sem registro" : mark.getValue() + unit + mark.getYear());
    }
}
