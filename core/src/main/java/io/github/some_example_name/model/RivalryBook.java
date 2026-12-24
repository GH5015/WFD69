package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rivalidades da liga. Os clássicos cadastrados em ClubProfile são o ponto de
 * partida; decisões e goleadas aquecem qualquer confronto, e o tempo esfria.
 * League registra cada partida uma única vez, ao avançar o calendário.
 */
public final class RivalryBook implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    /** Temperatura mínima dos níveis 1 a 5. */
    private static final int[] LEVEL_HEAT = {20, 28, 45, 65, 85};
    private static final int CLASSIC_BOOST_HEAT = 40;
    private static final double SEASON_COOLING = .72d;
    private static final int RECENT_MEETINGS = 5;
    /** Depois disso a derrota vira só história. */
    private static final int WOUND_SEASONS = 2;
    /** A partir deste nível o jogo é tratado como clássico. */
    public static final int CLASSIC_LEVEL = 3;

    /** Uma série eliminatória encerrada entre os dois. */
    public static final class Decision implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final int season;
        private final Date date;
        private final String round;
        private final String winner;
        private final String loser;
        Decision(int season, Date date, String round, String winner, String loser) {
            this.season = season; this.date = date; this.round = round; this.winner = winner; this.loser = loser;
        }
        public int getSeason() { return season; }
        public Date getDate() { return date; }
        public boolean isFinal() { return "FINAL".equals(round); }
        public String getWinner() { return winner; }
        public String getLoser() { return loser; }
        public String getRoundName() {
            if (isFinal()) return "Final";
            if ("SEMIFINAIS".equals(round)) return "Semifinal";
            return "PLAY_IN".equals(round) ? "Play-In" : "Quartas de final";
        }
        /** Frase completa, como "Santos venceu a final de 1971". */
        public String describe() {
            return isFinal() ? winner + " venceu a final de " + season
                : winner + " eliminou " + loser + " (" + getRoundName().toLowerCase(java.util.Locale.ROOT) + " de " + season + ")";
        }
    }

    public static final class Meeting implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final int season;
        private final String home;
        private final String away;
        private final int homeGoals;
        private final int awayGoals;
        private final String winner;
        private final boolean playoffs;
        Meeting(int season, Match match) {
            this.season = season;
            home = match.getHomeTeam().getName();
            away = match.getAwayTeam().getName();
            homeGoals = match.getHomeGoals();
            awayGoals = match.getAwayGoals();
            winner = match.getWinningClub() == null ? null : match.getWinningClub().getName();
            playoffs = match.isPlayoffs();
        }
        public int getSeason() { return season; }
        public String getHome() { return home; }
        public String getAway() { return away; }
        public int getHomeGoals() { return homeGoals; }
        public int getAwayGoals() { return awayGoals; }
        /** Null em empate; nos pênaltis, quem avançou. */
        public String getWinner() { return winner; }
        public boolean isPlayoffs() { return playoffs; }
    }

    /** Retrospecto entre dois clubes, na ordem em que o par foi criado. */
    public static final class Rivalry implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final String first;
        private final String second;
        private double heat;
        private int firstWins, secondWins, draws, firstGoals, secondGoals;
        private Meeting firstBest, secondBest;
        private final List<Meeting> meetings = new ArrayList<>();
        private final List<Decision> decisions = new ArrayList<>();

        private Rivalry(String first, String second) { this.first = first; this.second = second; }

        public String getFirst() { return first; }
        public String getSecond() { return second; }
        public String opponentOf(String club) { return first.equals(club) ? second : first; }
        public int getHeat() { return (int) Math.round(heat); }
        public int getMatches() { return firstWins + secondWins + draws; }
        public int getWins(String club) { return first.equals(club) ? firstWins : secondWins; }
        public int getGoals(String club) { return first.equals(club) ? firstGoals : secondGoals; }
        public int getDraws() { return draws; }
        /** Maior vitória do clube no confronto, ou null. */
        public Meeting getBiggestWin(String club) { return first.equals(club) ? firstBest : secondBest; }
        /** Do mais recente para o mais antigo. */
        public List<Meeting> getMeetings() { return Collections.unmodifiableList(meetings); }
        public List<Decision> getDecisions() { return Collections.unmodifiableList(decisions); }
        public int getDecisionsWon(String club) {
            int won = 0;
            for (Decision decision : decisions) if (decision.winner.equals(club)) won++;
            return won;
        }
        /** O clube perdeu a última decisão há pouco tempo: há contas a acertar. */
        public Decision getOpenWound(String club, int season) {
            Decision last = decisions.isEmpty() ? null : decisions.get(0);
            return last != null && last.loser.equals(club) && season - last.season <= WOUND_SEASONS ? last : null;
        }
        public int getLevel() {
            int base = ClubProfile.rivalryLevel(first, second);
            if (base > 0) return Math.min(5, base + (heat >= CLASSIC_BOOST_HEAT ? 1 : 0));
            int level = 0;
            while (level < LEVEL_HEAT.length && heat >= LEVEL_HEAT[level]) level++;
            return level;
        }
        public String getLabel() {
            String registered = ClubProfile.rivalryLabel(first, second);
            if (registered != null) return registered;
            switch (getLevel()) {
                case 5: return "CLÁSSICO DA WFL";
                case 4: return "CLÁSSICO MODERNO";
                case 3: return "RIVALIDADE DE DECISÕES";
                case 2: return "RIVALIDADE QUE ESQUENTA";
                default: return "RIVALIDADE EM FORMAÇÃO";
            }
        }

        private void heat(double amount) { heat = Math.min(100d, heat + amount); }

        private void add(Meeting meeting) {
            boolean home = first.equals(meeting.home);
            firstGoals += home ? meeting.homeGoals : meeting.awayGoals;
            secondGoals += home ? meeting.awayGoals : meeting.homeGoals;
            if (meeting.winner == null) draws++;
            else if (meeting.winner.equals(first)) { firstWins++; firstBest = bigger(firstBest, meeting); }
            else { secondWins++; secondBest = bigger(secondBest, meeting); }
            // Goleada só vira provocação entre quem já tem história.
            if (margin(meeting) >= 4 && (getLevel() > 0 || !decisions.isEmpty())) heat(4d);
            meetings.add(0, meeting);
            if (meetings.size() > RECENT_MEETINGS) meetings.remove(meetings.size() - 1);
        }

        private static Meeting bigger(Meeting best, Meeting candidate) {
            return best == null || margin(candidate) > margin(best) ? candidate : best;
        }
        private static int margin(Meeting meeting) { return Math.abs(meeting.homeGoals - meeting.awayGoals); }
    }

    private final Map<String, Rivalry> rivalries = new HashMap<>();

    /** Nunca null: confronto inédito devolve um retrospecto vazio, sem guardá-lo. */
    public Rivalry between(Club one, Club other) {
        return between(one.getName(), other.getName());
    }

    Rivalry between(String one, String other) {
        Rivalry known = rivalries.get(ClubProfile.rivalryKey(one, other));
        return known != null ? known : new Rivalry(one, other);
    }

    public int level(Club one, Club other) {
        return one == null || other == null || one == other ? 0 : between(one, other).getLevel();
    }

    /** Rivais do clube, do mais intenso ao mais frio. */
    public List<Rivalry> of(League league, Club club) {
        List<Rivalry> result = new ArrayList<>();
        for (Club other : league.getClubs()) if (other != club && level(club, other) > 0) result.add(between(club, other));
        result.sort(BY_INTENSITY);
        return result;
    }

    /** As maiores rivalidades da liga inteira. */
    public List<Rivalry> top(League league, int amount) {
        List<Rivalry> result = new ArrayList<>();
        List<Club> clubs = league.getClubs();
        for (int i = 0; i < clubs.size(); i++) for (int j = i + 1; j < clubs.size(); j++) {
            if (level(clubs.get(i), clubs.get(j)) > 0) result.add(between(clubs.get(i), clubs.get(j)));
        }
        result.sort(BY_INTENSITY);
        return new ArrayList<>(result.subList(0, Math.min(amount, result.size())));
    }

    private static final Comparator<Rivalry> BY_INTENSITY = Comparator.comparingInt(Rivalry::getLevel)
        .thenComparingDouble(rivalry -> rivalry.heat).thenComparingInt(Rivalry::getMatches).reversed()
        .thenComparing(Rivalry::getFirst).thenComparing(Rivalry::getSecond);

    /** Decisões encerradas no intervalo, da mais importante para a menos. */
    List<Decision> decisionsBetween(Date start, Date end) {
        List<Decision> result = new ArrayList<>();
        for (Rivalry rivalry : rivalries.values()) for (Decision decision : rivalry.decisions) {
            if (decision.date != null && decision.date.after(start) && !decision.date.after(end)) result.add(decision);
        }
        result.sort(Comparator.comparingInt((Decision decision) -> roundHeat(decision.round)).reversed()
            .thenComparing(Decision::getWinner));
        return result;
    }

    /** Todas as decisões de um clube na temporada, em ordem de data. */
    List<Decision> decisionsOf(League league, Club club, int season) {
        List<Decision> result = new ArrayList<>();
        for (Club other : league.getClubs()) {
            if (other == club) continue;
            for (Decision decision : between(club, other).decisions) if (decision.season == season && decision.date != null) result.add(decision);
        }
        result.sort(Comparator.comparing(Decision::getDate));
        return result;
    }

    /** Guarda o resultado e, em clássicos, leva o peso do jogo à torcida e ao elenco. */
    void record(int season, Match match, PlayoffSeries finishedSeries) {
        // A arquibancada reage à rivalidade como ela era antes do jogo.
        int level = level(match.getHomeTeam(), match.getAwayTeam());
        store(season, match, finishedSeries);
        Club winner = match.getWinningClub();
        if (level < CLASSIC_LEVEL || winner == null) return;
        winner.applyClassicResult(level, true);
        (winner == match.getHomeTeam() ? match.getAwayTeam() : match.getHomeTeam()).applyClassicResult(level, false);
    }

    /** Só a memória, sem efeitos; usado também para reconstruir saves antigos. */
    void store(int season, Match match, PlayoffSeries finishedSeries) {
        Rivalry rivalry = pair(match.getHomeTeam().getName(), match.getAwayTeam().getName());
        rivalry.add(new Meeting(season, match));
        if (finishedSeries == null || finishedSeries.getWinner() == null) return;
        Club winner = finishedSeries.getWinner();
        Club loser = winner == finishedSeries.getFirstSeed() ? finishedSeries.getSecondSeed() : finishedSeries.getFirstSeed();
        decide(new Decision(season, match.getDate(), finishedSeries.getRound(), winner.getName(), loser.getName()));
        // Série levada ao último jogo marca mais.
        if (finishedSeries.getBestOf() > 1 && finishedSeries.getGamesPlayed() == finishedSeries.getBestOf()) rivalry.heat(6d);
    }

    /** Final de temporada já arquivada, de quando as partidas não eram guardadas. */
    void storeArchivedFinal(int season, String champion, String runnerUp) {
        decide(new Decision(season, null, "FINAL", champion, runnerUp));
    }

    private void decide(Decision decision) {
        Rivalry rivalry = pair(decision.winner, decision.loser);
        rivalry.decisions.add(0, decision);
        rivalry.heat(roundHeat(decision.round));
    }

    /** Chamado na virada de temporada: sem novos capítulos, a rivalidade esfria. */
    void coolDown() {
        for (Rivalry rivalry : rivalries.values()) rivalry.heat *= SEASON_COOLING;
    }

    private Rivalry pair(String one, String other) {
        return rivalries.computeIfAbsent(ClubProfile.rivalryKey(one, other), key -> new Rivalry(one, other));
    }

    private static int roundHeat(String round) {
        if ("FINAL".equals(round)) return 30;
        if ("SEMIFINAIS".equals(round)) return 22;
        return "PLAY_IN".equals(round) ? 12 : 16;
    }
}
