package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/** Memória persistente das temporadas, carreiras, recordes e lendas da WFL. */
public class LeagueHistory implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final List<SeasonRecord> seasons = new ArrayList<>();
    private final Map<String, PlayerCareer> playerCareers = new LinkedHashMap<>();
    private final Map<Integer, DraftRecord> firstOverallPicks = new LinkedHashMap<>();
    private final List<HallOfFameEntry> hallOfFame = new ArrayList<>();

    /** Melhores campanhas arquivadas; null em saves sem temporada encerrada desde esta versão. */
    private ClubSeasonMark bestPoints;
    private ClubSeasonMark bestGoals;

    public ClubSeasonMark getBestPoints() { return bestPoints; }
    public ClubSeasonMark getBestGoals() { return bestGoals; }

    /** O recorde só muda de mãos quando é superado; empate mantém o dono. */
    static ClubSeasonMark better(ClubSeasonMark current, Club club, int value, int year) {
        if (value <= 0 || current != null && current.value >= value) return current;
        return new ClubSeasonMark(club.getName(), value, year);
    }

    public static final class ClubSeasonMark implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final String clubName;
        private final int value;
        private final int year;
        private ClubSeasonMark(String clubName, int value, int year) { this.clubName = clubName; this.value = value; this.year = year; }
        public String getClubName() { return clubName; }
        public int getValue() { return value; }
        public int getYear() { return year; }
    }

    /** Até onde o clube foi no mata-mata da temporada que está sendo encerrada. */
    private static String playoffResult(League league, Club club, Club champion) {
        if (club == champion) return "Campeão";
        String result = "Fora dos playoffs";
        int best = 0;
        for (PlayoffSeries series : league.getPlayoffSeries()) {
            if (series.getFirstSeed() != club && series.getSecondSeed() != club) continue;
            int stage = "FINAL".equals(series.getRound()) ? 4 : "SEMIFINAIS".equals(series.getRound()) ? 3
                : "QUARTAS".equals(series.getRound()) ? 2 : 1;
            if (stage <= best) continue;
            best = stage;
            result = stage == 4 ? "Vice-campeão" : stage == 3 ? "Semifinal" : stage == 2 ? "Quartas de final" : "Play-in";
        }
        return result;
    }

    public void captureSeason(League league) {
        if (league == null || findSeason(league.getCurrentSeason()) != null) return;

        int year = league.getCurrentSeason();
        Club champion = null;
        Club runnerUp = null;
        for (PlayoffSeries series : league.getPlayoffSeries()) {
            if (!"FINAL".equals(series.getRound()) || !series.isComplete()) continue;
            champion = series.getWinner();
            runnerUp = champion == series.getFirstSeed() ? series.getSecondSeed() : series.getFirstSeed();
            break;
        }
        List<StandingsRow> standings = league.getFullStandings(null);
        if (champion == null && !standings.isEmpty()) champion = standings.get(0).club;
        if (runnerUp == null && standings.size() > 1) runnerUp = standings.get(1).club;
        if (champion != null) champion.applySeasonMoraleEvent(10, "Título da WFL");
        if (runnerUp != null) runnerUp.applySeasonMoraleEvent(-4, "Derrota na decisão da WFL");

        for (StandingsRow row : standings) {
            bestPoints = better(bestPoints, row.club, row.points, year);
            bestGoals = better(bestGoals, row.club, row.goalsFor, year);
        }
        for (int i = 0; i < standings.size(); i++) {
            StandingsRow row = standings.get(i);
            row.club.archiveSeason(year, (i + 1) + "º • " + row.points + " pts", playoffResult(league, row.club, champion));
        }

        List<Player> players = new ArrayList<>();
        for (Club club : league.getClubs()) players.addAll(club.getSquad());
        // Sem nota na temporada a pontuação cai no overall: quem não jogou não concorre com quem jogou.
        List<Player> regulars = regulars(players);
        Player mvp = regulars.stream().max(Comparator.comparingDouble(this::mvpScore)).orElse(null);
        Player topScorer = players.stream().max(Comparator
            .comparingInt(Player::getSeasonGoals)
            .thenComparingDouble(Player::getSeasonAverageRating)
            .thenComparingInt(Player::getOverall)).orElse(null);
        Player assistLeader = players.stream().max(Comparator
            .comparingInt(Player::getSeasonAssists)
            .thenComparingDouble(Player::getSeasonAverageRating)
            .thenComparingInt(Player::getOverall)).orElse(null);
        Player bestYoung = regulars.stream().filter(player -> player.getAge() <= 21).max(Comparator
            .comparingDouble(this::youngPlayerScore)).orElse(null);
        Player rookie = regulars.stream()
            .filter(player -> player.getDraftedYear() == year)
            .max(Comparator.comparingDouble(this::youngPlayerScore)).orElse(null);
        if (rookie == null) {
            rookie = regulars.stream().filter(player -> player.getAge() <= 20)
                .max(Comparator.comparingDouble(this::youngPlayerScore)).orElse(bestYoung);
        }
        Player bestGoalkeeper = regulars.stream()
            .filter(player -> player.getPrimaryPosition() == Position.GK)
            .max(Comparator.comparingDouble(this::goalkeeperScore)).orElse(null);
        Player bestDefender = regulars.stream()
            .filter(player -> isDefender(player.getPrimaryPosition()))
            .max(Comparator.comparingDouble(this::defenderScore)).orElse(null);
        List<TeamOfYearMember> teamOfYear = buildTeamOfYear(regulars);
        final Player rookieWinner = rookie;
        java.util.EnumMap<AwardCategory, ArrayList<AwardNominee>> nominees = new java.util.EnumMap<>(AwardCategory.class);
        nominees.put(AwardCategory.ROOKIE, nominees(regulars, rookie, player ->
            rookieWinner != null && rookieWinner.getDraftedYear() == year ? player.getDraftedYear() == year : player.getAge() <= 21,
            Comparator.comparingDouble(this::youngPlayerScore)));
        nominees.put(AwardCategory.GOALKEEPER, nominees(regulars, bestGoalkeeper,
            player -> player.getPrimaryPosition() == Position.GK, Comparator.comparingDouble(this::goalkeeperScore)));
        nominees.put(AwardCategory.DEFENDER, nominees(regulars, bestDefender,
            player -> isDefender(player.getPrimaryPosition()), Comparator.comparingDouble(this::defenderScore)));
        nominees.put(AwardCategory.ASSISTS, nominees(players, assistLeader, player -> true, Comparator
            .comparingInt(Player::getSeasonAssists).thenComparingDouble(Player::getSeasonAverageRating)));
        nominees.put(AwardCategory.SCORER, nominees(players, topScorer, player -> true, Comparator
            .comparingInt(Player::getSeasonGoals).thenComparingDouble(Player::getSeasonAverageRating)));
        nominees.put(AwardCategory.MVP, nominees(regulars, mvp, player -> true, Comparator.comparingDouble(this::mvpScore)));

        for (Player player : players) {
            PlayerCareer career = playerCareers.computeIfAbsent(playerKey(player), key ->
                new PlayerCareer(key, player.getName(), player.getNationality()));
            Club club = player.getCurrentClub();
            career.addSeason(new PlayerSeason(
                year,
                club != null ? club.getName() : "Sem clube",
                player.getSeasonAppearances(),
                player.getSeasonGoals(),
                player.getSeasonAssists(),
                player.getSeasonCleanSheets(),
                player.getSeasonYellowCards(),
                player.getSeasonRedCards(),
                player.getSeasonAverageRating(),
                player.getOverall(),
                player.getAge()
            ));
            if (club == champion) career.titles++;
        }
        careerOf(mvp).incrementMvp();
        careerOf(topScorer).incrementTopScorerAwards();

        // O Draft exibido no resumo é o realizado na Off Season imediatamente
        // posterior (temporada 1970 -> Draft 1971).
        DraftRecord firstPick = firstOverallPicks.get(year + 1);
        List<StandingsRow> west = league.getFullStandings("Ocidental"), east = league.getFullStandings("Oriental");
        SeasonRecord record = new SeasonRecord(
            year,
            nameOf(champion),
            nameOf(runnerUp),
            nameOf(mvp),
            nameOf(topScorer),
            topScorer != null ? topScorer.getSeasonGoals() : 0,
            nameOf(bestYoung),
            nameOf(assistLeader),
            assistLeader != null ? assistLeader.getSeasonAssists() : 0,
            nameOf(rookie),
            nameOf(bestGoalkeeper),
            nameOf(bestDefender),
            teamOfYear,
            firstPick
        );
        record.nominees = nominees;
        record.westChampion = west.isEmpty() ? null : west.get(0).club.getName();
        record.eastChampion = east.isEmpty() ? null : east.get(0).club.getName();
        seasons.add(record);
        seasons.sort(Comparator.comparingInt(SeasonRecord::getYear).reversed());
    }

    /**
     * Campeão de uma conferência em uma temporada arquivada. Registros anteriores ao
     * título de conferência usam a classificação guardada por cada clube; null se não houver.
     */
    public static String conferenceChampion(League league, SeasonRecord season, String conference) {
        String stored = "Ocidental".equals(conference) ? season.westChampion : season.eastChampion;
        if (stored != null || league == null) return stored;
        int best = Integer.MAX_VALUE;
        for (Club club : league.getClubs()) {
            if (!conference.equals(club.getConference())) continue;
            for (SeasonHistory history : club.getSeasonHistories()) {
                String result = history.getLigaResult();
                if (history.getYear() != season.year || result == null || !result.matches("\\d+º.*")) continue;
                int rank = Integer.parseInt(result.substring(0, result.indexOf('º')));
                if (rank < best) { best = rank; stored = club.getName(); }
            }
        }
        return stored;
    }

    public void recordDraftSelection(DraftPick pick, Player player) {
        if (pick == null || player == null || pick.getRound() != 1 || pick.getProjectedPosition() != 1) return;
        Club owner = pick.getCurrentOwner();
        Club original = pick.getOriginalOwner();
        DraftRecord draftRecord = new DraftRecord(
            pick.getYear(), player.getName(), nameOf(owner), nameOf(original)
        );
        firstOverallPicks.putIfAbsent(pick.getYear(), draftRecord);
        SeasonRecord completedSeason = findSeason(pick.getYear() - 1);
        if (completedSeason != null && completedSeason.firstOverallPick == null) {
            completedSeason.firstOverallPick = draftRecord;
        }
    }

    public void considerForHallOfFame(Player player, int inductionYear) {
        PlayerCareer career = playerCareers.get(playerKey(player));
        if (career == null || findHallEntry(career.getPlayerId()) != null) return;
        if (hallProgress(career) < 1f) return;
        int legacy = career.getLegacyPoints();
        hallOfFame.add(new HallOfFameEntry(career.getPlayerId(), career.getPlayerName(), inductionYear, legacy));
        hallOfFame.sort(Comparator.comparingInt(HallOfFameEntry::getInductionYear).reversed()
            .thenComparing(Comparator.comparingInt(HallOfFameEntry::getLegacyPoints).reversed()));
    }

    /** Uma das portas de entrada do Hall da Fama: basta cumprir uma até a aposentadoria. */
    public enum HallCriterion {
        LEGACY("Pontos de legado", 500), TITLES("Títulos da WFL", 3), MVP("Prêmios de MVP", 2),
        GOALS("Gols na carreira", 150), APPEARANCES("Jogos na carreira", 320);

        private final String label;
        private final int goal;
        HallCriterion(String label, int goal) { this.label = label; this.goal = goal; }
        public String getLabel() { return label; }
        public int getGoal() { return goal; }
        public int valueOf(PlayerCareer career) {
            switch (this) {
                case LEGACY: return career.getLegacyPoints();
                case TITLES: return career.getTitles();
                case MVP: return career.getMvpAwards();
                case GOALS: return career.getGoals();
                default: return career.getAppearances();
            }
        }
        /** De 0 a 1. */
        public float progress(PlayerCareer career) { return Math.min(1f, valueOf(career) / (float) goal); }
    }

    /** A porta mais perto de ser aberta. */
    public static HallCriterion closestToHall(PlayerCareer career) {
        HallCriterion best = HallCriterion.LEGACY;
        for (HallCriterion criterion : HallCriterion.values()) if (criterion.progress(career) > best.progress(career)) best = criterion;
        return best;
    }

    /** De 0 a 1; com 1 o jogador entra no Hall da Fama quando se aposentar. */
    public static float hallProgress(PlayerCareer career) { return closestToHall(career).progress(career); }

    public HallOfFameEntry getHallEntry(String playerId) { return playerId == null ? null : findHallEntry(playerId); }

    /** Carreira de quem disputou uma temporada; o arquivo das temporadas guarda só o nome. */
    public PlayerCareer findCareer(String name, int year) {
        PlayerCareer best = null;
        if (name == null) return null;
        for (PlayerCareer career : playerCareers.values()) {
            if (!name.equals(career.getPlayerName()) || career.seasonOf(year) == null) continue;
            if (best == null || career.getLegacyPoints() > best.getLegacyPoints()) best = career;
        }
        return best;
    }

    /** Prêmios e seleções do ano de um jogador, do mais recente para o mais antigo. */
    public List<String> getHonours(PlayerCareer career) {
        List<String> honours = new ArrayList<>();
        for (SeasonRecord season : seasons) {
            PlayerSeason played = career.seasonOf(season.year);
            if (played == null) continue;
            if (played.clubName.equals(season.champion)) honours.add(season.year + "|Campeão da WFL com " + played.clubName);
            AwardCategory[] categories = AwardCategory.values();
            for (int i = categories.length - 1; i >= 0; i--)
                if (career.playerName.equals(season.winnerOf(categories[i]))) honours.add(season.year + "|" + categories[i].getTitle());
            for (TeamOfYearMember member : season.teamOfYear)
                if (career.playerName.equals(member.playerName) && played.clubName.equals(member.clubName)) { honours.add(season.year + "|Seleção do ano"); break; }
        }
        return honours;
    }

    /** Quem esteve em pelo menos um terço dos jogos de quem mais jogou; todos, se ninguém jogou. */
    static List<Player> regulars(List<Player> players) {
        int most = 0;
        for (Player player : players) most = Math.max(most, player.getSeasonAppearances());
        List<Player> result = new ArrayList<>();
        for (Player player : players) if (player.getSeasonAppearances() * 3 >= most) result.add(player);
        return result;
    }

    /** Os três finalistas, sempre com quem venceu na frente. */
    private static ArrayList<AwardNominee> nominees(List<Player> players, Player winner,
                                                    java.util.function.Predicate<Player> eligible, Comparator<Player> order) {
        ArrayList<AwardNominee> result = new ArrayList<>();
        if (winner == null) return result;
        result.add(new AwardNominee(winner));
        players.stream().filter(player -> player != winner && eligible.test(player)).sorted(order.reversed()).limit(2)
            .forEach(player -> result.add(new AwardNominee(player)));
        return result;
    }

    /**
     * Finalistas de um prêmio, com o vencedor na frente. Temporadas arquivadas antes de
     * os finalistas existirem devolvem só o vencedor, com os números da carreira dele.
     */
    public List<AwardNominee> getNominees(SeasonRecord season, AwardCategory category) {
        if (season.nominees != null && season.nominees.get(category) != null) {
            return new ArrayList<>(season.nominees.get(category));
        }
        List<AwardNominee> result = new ArrayList<>();
        String name = season.winnerOf(category);
        if (name == null || "—".equals(name)) return result;
        PlayerSeason best = null;
        for (PlayerCareer career : playerCareers.values()) {
            if (!name.equals(career.getPlayerName())) continue;
            for (PlayerSeason played : career.getSeasons()) {
                if (played.year == season.year && (best == null || played.averageRating > best.averageRating)) best = played;
            }
        }
        result.add(new AwardNominee(name, best));
        return result;
    }

    private double mvpScore(Player player) {
        double rating = player.getSeasonAverageRating() > 0 ? player.getSeasonAverageRating() : player.getOverall() / 10.0;
        return rating * 10d + player.getSeasonGoals() * .42d + player.getSeasonAssists() * .30d
            + player.getSeasonAppearances() * .06d + player.getOverall() * .04d;
    }

    private double youngPlayerScore(Player player) {
        return mvpScore(player) + player.getPotential() * .12d + (22 - player.getAge()) * .8d;
    }

    private double goalkeeperScore(Player player) {
        return mvpScore(player) + player.getSeasonCleanSheets() * 1.8d;
    }

    private double defenderScore(Player player) {
        return mvpScore(player) + player.getSeasonCleanSheets() * .55d;
    }

    private boolean isDefender(Position position) {
        return position != null && position.name().matches("CB|SW|LB|RB|LWB|RWB");
    }

    private List<TeamOfYearMember> buildTeamOfYear(List<Player> players) {
        Position[] formation = {
            Position.GK, Position.RB, Position.CB, Position.CB, Position.LB,
            Position.CM, Position.CM, Position.CAM, Position.RW, Position.ST, Position.LW
        };
        List<TeamOfYearMember> result = new ArrayList<>();
        Set<Player> selected = new HashSet<>();
        for (Position slot : formation) {
            Player choice = players.stream().filter(player -> !selected.contains(player))
                .max(Comparator.comparingDouble(player -> mvpScore(player) + positionFit(player.getPrimaryPosition(), slot)))
                .orElse(null);
            if (choice == null) continue;
            selected.add(choice);
            result.add(new TeamOfYearMember(slot.name(), choice.getName(), nameOf(choice.getCurrentClub()),
                choice.getOverall(), choice.getSeasonAverageRating()));
        }
        return result;
    }

    private double positionFit(Position actual, Position slot) {
        if (actual == slot) return 100d;
        if (actual == null) return -100d;
        String a = actual.name();
        String s = slot.name();
        if (s.equals("CB") && a.matches("SW|LB|RB|CDM")) return 65d;
        if (s.equals("RB") && a.matches("RWB|CB")) return 65d;
        if (s.equals("LB") && a.matches("LWB|CB")) return 65d;
        if (s.equals("CM") && a.matches("CDM|CAM|LM|RM")) return 65d;
        if (s.equals("CAM") && a.matches("CM|CF|LM|RM")) return 65d;
        if (s.equals("RW") && a.matches("RM|CF|ST")) return 60d;
        if (s.equals("LW") && a.matches("LM|CF|ST")) return 60d;
        if (s.equals("ST") && a.matches("CF|RW|LW")) return 60d;
        return -80d;
    }

    private PlayerCareer careerOf(Player player) {
        return player == null ? PlayerCareer.EMPTY : playerCareers.getOrDefault(playerKey(player), PlayerCareer.EMPTY);
    }

    static String playerKey(Player player) {
        if (player == null) return "";
        return player.getId() != null ? player.getId() : player.getName();
    }

    private static String nameOf(Club club) { return club != null ? club.getName() : "—"; }
    private static String nameOf(Player player) { return player != null ? player.getName() : "—"; }

    public SeasonRecord findSeason(int year) {
        for (SeasonRecord record : seasons) if (record.year == year) return record;
        return null;
    }

    private HallOfFameEntry findHallEntry(String playerId) {
        for (HallOfFameEntry entry : hallOfFame) if (entry.playerId.equals(playerId)) return entry;
        return null;
    }

    public List<SeasonRecord> getSeasons() { return new ArrayList<>(seasons); }
    public List<HallOfFameEntry> getHallOfFame() { return new ArrayList<>(hallOfFame); }
    public DraftRecord getFirstOverallPick(int year) { return firstOverallPicks.get(year); }

    public List<PlayerCareer> getPlayerCareers() {
        List<PlayerCareer> result = new ArrayList<>(playerCareers.values());
        result.sort(Comparator.comparingInt(PlayerCareer::getLegacyPoints).reversed()
            .thenComparing(PlayerCareer::getPlayerName));
        return result;
    }

    public PlayerCareer getPlayerCareer(String playerId) { return playerCareers.get(playerId); }


    public static final class SeasonRecord implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final int year;
        private final String champion;
        private final String runnerUp;
        private final String mvp;
        private final String topScorer;
        private final int topScorerGoals;
        private final String bestYoung;
        private final String assistLeader;
        private final int assistLeaderAssists;
        private final String rookieOfYear;
        private final String bestGoalkeeper;
        private final String bestDefender;
        private final List<TeamOfYearMember> teamOfYear;
        private DraftRecord firstOverallPick;
        /** Nulos em saves anteriores ao título de conferência. */
        private String westChampion;
        private String eastChampion;
        /** Nulo em saves anteriores à cerimônia; ver {@link LeagueHistory#getNominees}. */
        private java.util.EnumMap<AwardCategory, ArrayList<AwardNominee>> nominees;

        private SeasonRecord(int year, String champion, String runnerUp, String mvp, String topScorer,
                             int topScorerGoals, String bestYoung, String assistLeader, int assistLeaderAssists,
                             String rookieOfYear, String bestGoalkeeper, String bestDefender,
                             List<TeamOfYearMember> teamOfYear, DraftRecord firstOverallPick) {
            this.year = year;
            this.champion = champion;
            this.runnerUp = runnerUp;
            this.mvp = mvp;
            this.topScorer = topScorer;
            this.topScorerGoals = topScorerGoals;
            this.bestYoung = bestYoung;
            this.assistLeader = assistLeader;
            this.assistLeaderAssists = assistLeaderAssists;
            this.rookieOfYear = rookieOfYear;
            this.bestGoalkeeper = bestGoalkeeper;
            this.bestDefender = bestDefender;
            this.teamOfYear = new ArrayList<>(teamOfYear);
            this.firstOverallPick = firstOverallPick;
        }
        public int getYear() { return year; }
        public String getChampion() { return champion; }
        public String getRunnerUp() { return runnerUp; }
        public String getMvp() { return mvp; }
        public String getTopScorer() { return topScorer; }
        public int getTopScorerGoals() { return topScorerGoals; }
        public String getBestYoung() { return bestYoung; }
        public String getAssistLeader() { return assistLeader; }
        public int getAssistLeaderAssists() { return assistLeaderAssists; }
        public String getRookieOfYear() { return rookieOfYear; }
        public String getBestGoalkeeper() { return bestGoalkeeper; }
        public String getBestDefender() { return bestDefender; }
        public String winnerOf(AwardCategory category) {
            switch (category) {
                case ROOKIE: return rookieOfYear;
                case GOALKEEPER: return bestGoalkeeper;
                case DEFENDER: return bestDefender;
                case ASSISTS: return assistLeader;
                case SCORER: return topScorer;
                default: return mvp;
            }
        }
        public List<TeamOfYearMember> getTeamOfYear() { return new ArrayList<>(teamOfYear); }
        public DraftRecord getFirstOverallPick() { return firstOverallPick; }
    }

    /** Retrato de quem concorreu a um prêmio, com os números daquela temporada. */
    public static final class AwardNominee implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final String playerName;
        private final String clubName;
        private final String position;
        private final int shirt;
        private final int age;
        private final int overall;
        private final int appearances;
        private final int goals;
        private final int assists;
        private final int cleanSheets;
        private final double averageRating;
        private AwardNominee(Player player) {
            playerName = player.getName();
            clubName = nameOf(player.getCurrentClub());
            position = player.getPosition();
            shirt = player.getSquadNumber();
            age = player.getAge();
            overall = player.getOverall();
            appearances = player.getSeasonAppearances();
            goals = player.getSeasonGoals();
            assists = player.getSeasonAssists();
            cleanSheets = player.getSeasonCleanSheets();
            averageRating = player.getSeasonAverageRating();
        }
        private AwardNominee(String name, PlayerSeason season) {
            playerName = name;
            clubName = season != null ? season.clubName : null;
            position = null;
            shirt = 0;
            age = season != null ? season.age : 0;
            overall = season != null ? season.overall : 0;
            appearances = season != null ? season.appearances : 0;
            goals = season != null ? season.goals : 0;
            assists = season != null ? season.assists : 0;
            cleanSheets = season != null ? season.cleanSheets : 0;
            averageRating = season != null ? season.averageRating : 0d;
        }
        public String getPlayerName() { return playerName; }
        /** Nulo quando a temporada arquivada não guardou o clube. */
        public String getClubName() { return clubName; }
        /** Nulo nas temporadas arquivadas antes de os finalistas existirem. */
        public String getPosition() { return position; }
        /** Zero quando não foi guardado. */
        public int getShirt() { return shirt; }
        public int getAge() { return age; }
        public int getOverall() { return overall; }
        public int getAppearances() { return appearances; }
        public int getGoals() { return goals; }
        public int getAssists() { return assists; }
        public int getCleanSheets() { return cleanSheets; }
        public double getAverageRating() { return averageRating; }
    }

    public static final class TeamOfYearMember implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final String slot;
        private final String playerName;
        private final String clubName;
        private final int overall;
        private final double averageRating;
        private TeamOfYearMember(String slot, String playerName, String clubName, int overall, double averageRating) {
            this.slot = slot;
            this.playerName = playerName;
            this.clubName = clubName;
            this.overall = overall;
            this.averageRating = averageRating;
        }
        public String getSlot() { return slot; }
        public String getPlayerName() { return playerName; }
        public String getClubName() { return clubName; }
        public int getOverall() { return overall; }
        public double getAverageRating() { return averageRating; }
    }

    public static final class DraftRecord implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final int year;
        private final String playerName;
        private final String ownerClub;
        private final String originalClub;
        private DraftRecord(int year, String playerName, String ownerClub, String originalClub) {
            this.year = year;
            this.playerName = playerName;
            this.ownerClub = ownerClub;
            this.originalClub = originalClub;
        }
        public int getYear() { return year; }
        public String getPlayerName() { return playerName; }
        public String getOwnerClub() { return ownerClub; }
        public String getOriginalClub() { return originalClub; }
        public boolean isViaTrade() { return !ownerClub.equals(originalClub); }
    }

    public static final class PlayerSeason implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final int year;
        private final String clubName;
        private final int appearances;
        private final int goals;
        private final int assists;
        private final int cleanSheets;
        private final int yellowCards;
        private final int redCards;
        private final double averageRating;
        private final int overall;
        private final int age;
        private PlayerSeason(int year, String clubName, int appearances, int goals, int assists, int cleanSheets,
                             int yellowCards, int redCards, double averageRating, int overall, int age) {
            this.year = year;
            this.clubName = clubName;
            this.appearances = appearances;
            this.goals = goals;
            this.assists = assists;
            this.cleanSheets = cleanSheets;
            this.yellowCards = yellowCards;
            this.redCards = redCards;
            this.averageRating = averageRating;
            this.overall = overall;
            this.age = age;
        }
        public int getYear() { return year; }
        public String getClubName() { return clubName; }
        public int getAppearances() { return appearances; }
        public int getGoals() { return goals; }
        public int getAssists() { return assists; }
        public int getCleanSheets() { return cleanSheets; }
        public int getYellowCards() { return yellowCards; }
        public int getRedCards() { return redCards; }
        public double getAverageRating() { return averageRating; }
        public int getOverall() { return overall; }
        public int getAge() { return age; }
    }

    public static final class PlayerCareer implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private static final PlayerCareer EMPTY = new PlayerCareer("", "", "");
        private final String playerId;
        private final String playerName;
        private final String nationality;
        private final List<PlayerSeason> seasons = new ArrayList<>();
        private int titles;
        private int mvpAwards;
        private int topScorerAwards;
        private PlayerCareer(String playerId, String playerName, String nationality) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.nationality = nationality;
        }
        private void addSeason(PlayerSeason season) {
            seasons.removeIf(existing -> existing.year == season.year);
            seasons.add(season);
            seasons.sort(Comparator.comparingInt(PlayerSeason::getYear));
        }
        public PlayerSeason seasonOf(int year) {
            for (PlayerSeason season : seasons) if (season.year == year) return season;
            return null;
        }
        public PlayerSeason getLastSeason() { return seasons.isEmpty() ? null : seasons.get(seasons.size() - 1); }
        private void incrementMvp() { if (this != EMPTY) mvpAwards++; }
        private void incrementTopScorerAwards() { if (this != EMPTY) topScorerAwards++; }
        public String getPlayerId() { return playerId; }
        public String getPlayerName() { return playerName; }
        public String getNationality() { return nationality; }
        public List<PlayerSeason> getSeasons() { return new ArrayList<>(seasons); }
        public int getTitles() { return titles; }
        public int getMvpAwards() { return mvpAwards; }
        public int getTopScorerAwards() { return topScorerAwards; }
        public int getAppearances() { return seasons.stream().mapToInt(PlayerSeason::getAppearances).sum(); }
        public int getGoals() { return seasons.stream().mapToInt(PlayerSeason::getGoals).sum(); }
        public int getAssists() { return seasons.stream().mapToInt(PlayerSeason::getAssists).sum(); }
        public int getLegacyPoints() {
            return getAppearances() + getGoals() * 4 + getAssists() * 3 + titles * 40
                + mvpAwards * 55 + topScorerAwards * 35 + seasons.size() * 5;
        }
    }

    public static final class HallOfFameEntry implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final String playerId;
        private final String playerName;
        private final int inductionYear;
        private final int legacyPoints;
        private HallOfFameEntry(String playerId, String playerName, int inductionYear, int legacyPoints) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.inductionYear = inductionYear;
            this.legacyPoints = legacyPoints;
        }
        public String getPlayerId() { return playerId; }
        public String getPlayerName() { return playerName; }
        public int getInductionYear() { return inductionYear; }
        public int getLegacyPoints() { return legacyPoints; }
    }
}
