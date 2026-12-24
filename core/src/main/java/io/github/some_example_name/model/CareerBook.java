package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conquistas da carreira. Lê resultados, contratações, trocas e escolhas que a
 * liga já registrou e conta cada um uma única vez; não decide nem altera nada.
 * Os nomes de Goal e Metric são gravados no save: podem crescer, não mudar.
 */
public final class CareerBook implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private static final int STAR_OVERALL = 86;

    public enum Tier {
        BRONZE("BRONZE", 10), SILVER("PRATA", 25), GOLD("OURO", 60), LEGEND("LENDA", 150);
        private final String label;
        private final int points;
        Tier(String label, int points) { this.label = label; this.points = points; }
        public String getLabel() { return label; }
        public int getPoints() { return points; }
    }

    public enum Group {
        FIELD("EM CAMPO"), GLORY("TÍTULOS E PLAYOFFS"), MARKET("MERCADO E FORMAÇÃO"), CAREER("LEGADO");
        private final String label;
        Group(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum Metric {
        WINS("vitória", "vitórias"), GOALS("gol", "gols"), CLEAN_SHEETS("jogo sem sofrer gol", "jogos sem sofrer gol"),
        WIN_STREAK("vitória seguida", "vitórias seguidas"), UNBEATEN("jogo invicto", "jogos invictos"),
        MARGIN("gol de diferença", "gols de diferença"), HAT_TRICKS("hat-trick", "hat-tricks"),
        PLAYOFF_WINS("vitória em playoffs", "vitórias em playoffs"),
        PLAYOFFS("classificação", "classificações"), TITLES("título", "títulos"),
        TITLE_STREAK("título seguido", "títulos seguidos"), TITLE_CLUBS("clube campeão", "clubes campeões"),
        SIGNINGS("contratação", "contratações"), STAR_SIGNINGS("craque contratado", "craques contratados"),
        TRADES("troca", "trocas"), DRAFTED("jogador draftado", "jogadores draftados"),
        DEVELOPED("jovem desenvolvido", "jovens desenvolvidos"),
        SEASONS("temporada", "temporadas"), REPUTATION("ponto de reputação", "pontos de reputação"),
        AWARDS("prêmio de técnico", "prêmios de técnico"), OBJECTIVES("meta cumprida", "metas cumpridas"),
        CLASSICS("clássico vencido", "clássicos vencidos"), REVENGES("revanche", "revanches"),
        RECORDS("recorde quebrado", "recordes quebrados");
        private final String one;
        private final String many;
        Metric(String one, String many) { this.one = one; this.many = many; }
        public String unit(int amount) { return amount == 1 ? one : many; }
    }

    public enum Goal {
        FIRST_WIN(Group.FIELD, Tier.BRONZE, Metric.WINS, 1, "Começo de história", "Vença sua primeira partida."),
        WINS_25(Group.FIELD, Tier.BRONZE, Metric.WINS, 25, "Time que engrena", "Chegue a 25 vitórias."),
        WINS_50(Group.FIELD, Tier.SILVER, Metric.WINS, 50, "Cinquentão", "Chegue a 50 vitórias."),
        WINS_100(Group.FIELD, Tier.SILVER, Metric.WINS, 100, "Centenário", "Chegue a 100 vitórias."),
        WINS_250(Group.FIELD, Tier.GOLD, Metric.WINS, 250, "Máquina de vencer", "Chegue a 250 vitórias."),
        STREAK_3(Group.FIELD, Tier.BRONZE, Metric.WIN_STREAK, 3, "Embalo", "Vença 3 partidas seguidas."),
        STREAK_6(Group.FIELD, Tier.SILVER, Metric.WIN_STREAK, 6, "Rolo compressor", "Vença 6 partidas seguidas."),
        STREAK_10(Group.FIELD, Tier.GOLD, Metric.WIN_STREAK, 10, "Imparável", "Vença 10 partidas seguidas."),
        UNBEATEN_8(Group.FIELD, Tier.SILVER, Metric.UNBEATEN, 8, "Casca-grossa", "Fique 8 jogos sem perder."),
        UNBEATEN_18(Group.FIELD, Tier.LEGEND, Metric.UNBEATEN, 18, "Os invencíveis", "Fique 18 jogos sem perder."),
        MARGIN_4(Group.FIELD, Tier.BRONZE, Metric.MARGIN, 4, "Goleada", "Vença por 4 gols de diferença."),
        MARGIN_8(Group.FIELD, Tier.GOLD, Metric.MARGIN, 8, "Massacre", "Vença por 8 gols de diferença."),
        HAT_TRICK(Group.FIELD, Tier.BRONZE, Metric.HAT_TRICKS, 1, "A bola é dele", "Tenha um jogador com 3 gols na mesma partida."),
        HAT_TRICK_30(Group.FIELD, Tier.GOLD, Metric.HAT_TRICKS, 30, "Coleção de bolas", "Some 30 hat-tricks."),
        CLEAN_10(Group.FIELD, Tier.BRONZE, Metric.CLEAN_SHEETS, 10, "Muralha", "Termine 10 jogos sem sofrer gol."),
        CLEAN_30(Group.FIELD, Tier.SILVER, Metric.CLEAN_SHEETS, 30, "Defesa de aço", "Termine 30 jogos sem sofrer gol."),
        CLEAN_60(Group.FIELD, Tier.GOLD, Metric.CLEAN_SHEETS, 60, "Cofre fechado", "Termine 60 jogos sem sofrer gol."),
        CLASSIC_1(Group.FIELD, Tier.BRONZE, Metric.CLASSICS, 1, "Clássico é clássico", "Vença um clássico."),
        CLASSIC_15(Group.FIELD, Tier.SILVER, Metric.CLASSICS, 15, "Dono do clássico", "Vença 15 clássicos."),
        CLASSIC_50(Group.FIELD, Tier.GOLD, Metric.CLASSICS, 50, "Pesadelo dos rivais", "Vença 50 clássicos."),
        GOALS_100(Group.FIELD, Tier.SILVER, Metric.GOALS, 100, "Rede cansada", "Marque 100 gols."),
        GOALS_250(Group.FIELD, Tier.SILVER, Metric.GOALS, 250, "Ataque dos sonhos", "Marque 250 gols."),
        GOALS_500(Group.FIELD, Tier.GOLD, Metric.GOALS, 500, "Futebol total", "Marque 500 gols."),

        PLAYOFF_WIN(Group.GLORY, Tier.BRONZE, Metric.PLAYOFF_WINS, 1, "Noite de decisão", "Vença uma partida de playoffs."),
        PLAYOFFS_1(Group.GLORY, Tier.BRONZE, Metric.PLAYOFFS, 1, "Entre os grandes", "Classifique o clube aos playoffs."),
        PLAYOFFS_3(Group.GLORY, Tier.BRONZE, Metric.PLAYOFFS, 3, "Cliente dos playoffs", "Chegue a 3 playoffs."),
        PLAYOFFS_5(Group.GLORY, Tier.SILVER, Metric.PLAYOFFS, 5, "Presença garantida", "Chegue a 5 playoffs."),
        TITLE_1(Group.GLORY, Tier.GOLD, Metric.TITLES, 1, "Campeão da WFL", "Conquiste a liga."),
        TITLE_3(Group.GLORY, Tier.GOLD, Metric.TITLES, 3, "Galeria cheia", "Conquiste 3 títulos."),
        TITLE_6(Group.GLORY, Tier.LEGEND, Metric.TITLES, 6, "Era de ouro", "Conquiste 6 títulos."),
        REPEAT_2(Group.GLORY, Tier.GOLD, Metric.TITLE_STREAK, 2, "Bicampeonato", "Vença a liga em duas temporadas seguidas."),
        REPEAT_3(Group.GLORY, Tier.LEGEND, Metric.TITLE_STREAK, 3, "Dinastia", "Vença a liga em três temporadas seguidas."),
        REVENGE_1(Group.GLORY, Tier.SILVER, Metric.REVENGES, 1, "Prato que se come frio", "Elimine um clube que já eliminou o seu."),
        REVENGE_4(Group.GLORY, Tier.GOLD, Metric.REVENGES, 4, "Contas acertadas", "Consuma 4 revanches nos playoffs."),
        TWO_CLUBS(Group.GLORY, Tier.LEGEND, Metric.TITLE_CLUBS, 2, "Campeão onde for", "Seja campeão por dois clubes diferentes."),

        SIGNING_1(Group.MARKET, Tier.BRONZE, Metric.SIGNINGS, 1, "Caneta na mão", "Contrate um jogador na Free Agency."),
        SIGNING_5(Group.MARKET, Tier.BRONZE, Metric.SIGNINGS, 5, "Agenda cheia", "Contrate 5 jogadores na Free Agency."),
        SIGNING_15(Group.MARKET, Tier.SILVER, Metric.SIGNINGS, 15, "Faro de mercado", "Contrate 15 jogadores na Free Agency."),
        STAR_1(Group.MARKET, Tier.SILVER, Metric.STAR_SIGNINGS, 1, "Galáctico", "Contrate um jogador com overall 86 ou mais."),
        TRADE_1(Group.MARKET, Tier.BRONZE, Metric.TRADES, 1, "Aperto de mãos", "Feche sua primeira troca."),
        TRADE_5(Group.MARKET, Tier.BRONZE, Metric.TRADES, 5, "Bom de conversa", "Feche 5 trocas."),
        TRADE_15(Group.MARKET, Tier.SILVER, Metric.TRADES, 15, "Rei das trocas", "Feche 15 trocas."),
        DRAFT_1(Group.MARKET, Tier.BRONZE, Metric.DRAFTED, 1, "Nome no envelope", "Selecione um jogador no Draft."),
        DRAFT_8(Group.MARKET, Tier.BRONZE, Metric.DRAFTED, 8, "Nova geração", "Selecione 8 jogadores no Draft."),
        DRAFT_20(Group.MARKET, Tier.SILVER, Metric.DRAFTED, 20, "Olho clínico", "Selecione 20 jogadores no Draft."),
        DEVELOPED_5(Group.MARKET, Tier.SILVER, Metric.DEVELOPED, 5, "Formador", "Desenvolva 5 jovens."),
        DEVELOPED_12(Group.MARKET, Tier.SILVER, Metric.DEVELOPED, 12, "Escola de futebol", "Desenvolva 12 jovens."),
        DEVELOPED_20(Group.MARKET, Tier.GOLD, Metric.DEVELOPED, 20, "Fábrica de craques", "Desenvolva 20 jovens."),

        SEASON_1(Group.CAREER, Tier.BRONZE, Metric.SEASONS, 1, "Primeiro ano", "Complete uma temporada."),
        SEASON_3(Group.CAREER, Tier.BRONZE, Metric.SEASONS, 3, "Projeto a longo prazo", "Complete 3 temporadas."),
        SEASON_5(Group.CAREER, Tier.SILVER, Metric.SEASONS, 5, "Veterano do banco", "Complete 5 temporadas."),
        SEASON_10(Group.CAREER, Tier.GOLD, Metric.SEASONS, 10, "Uma década de WFL", "Complete 10 temporadas."),
        OBJECTIVES_10(Group.CAREER, Tier.SILVER, Metric.OBJECTIVES, 10, "Palavra cumprida", "Cumpra 10 metas da diretoria."),
        AWARD_1(Group.CAREER, Tier.SILVER, Metric.AWARDS, 1, "Nota máxima", "Receba um prêmio de técnico."),
        REPUTATION_70(Group.CAREER, Tier.SILVER, Metric.REPUTATION, 70, "Consagrado", "Alcance 70 de reputação."),
        REPUTATION_85(Group.CAREER, Tier.GOLD, Metric.REPUTATION, 85, "Nome mundial", "Alcance 85 de reputação."),
        RECORD_1(Group.CAREER, Tier.SILVER, Metric.RECORDS, 1, "No livro da WFL", "Tenha um jogador que quebre um recorde da liga."),
        RECORD_3(Group.CAREER, Tier.LEGEND, Metric.RECORDS, 3, "Reescrevendo a história", "Quebre 3 recordes da liga.");

        private final Group group;
        private final Tier tier;
        private final Metric metric;
        private final int target;
        private final String title;
        private final String description;

        Goal(Group group, Tier tier, Metric metric, int target, String title, String description) {
            this.group = group; this.tier = tier; this.metric = metric;
            this.target = target; this.title = title; this.description = description;
        }
        public Group getGroup() { return group; }
        public Tier getTier() { return tier; }
        public Metric getMetric() { return metric; }
        public int getTarget() { return target; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
    }

    /** Aviso de tela ainda não mostrado; não vai para o save. */
    public static final class Notice {
        private final String heading;
        private final String title;
        private final String detail;
        private final Tier tier;
        Notice(String heading, String title, String detail, Tier tier) {
            this.heading = heading; this.title = title; this.detail = detail; this.tier = tier;
        }
        public String getHeading() { return heading; }
        public String getTitle() { return title; }
        public String getDetail() { return detail; }
        public Tier getTier() { return tier; }
    }

    private static final int[] LEVEL_POINTS = {0, 60, 180, 400, 800, 1300};
    private static final String[] LEVEL_NAMES = {"ESTREANTE", "PROMESSA", "ESTRATEGISTA", "VENCEDOR", "ÍDOLO", "LENDA DA WFL"};

    private final Map<String, Integer> totals = new HashMap<>();
    private final Map<String, Integer> unlockedSeason = new HashMap<>();
    private final Set<String> unseen = new HashSet<>();
    private final Set<String> brokenRecords = new HashSet<>();
    /** Fatos da temporada atual que já entraram na conta. */
    private final Set<String> counted = new HashSet<>();
    private int countedSeason;
    private String countedClub;
    private int winStreak;
    private int unbeatenStreak;
    private transient List<Notice> notices;

    /**
     * Conta o que aconteceu desde a última chamada. Pode ser chamado a qualquer
     * momento, quantas vezes for preciso, desde que antes da virada de temporada.
     */
    public void sync(League league, Club club, ManagerCareer career) {
        if (league == null || career == null) return;
        if (countedSeason != league.getCurrentSeason()) {
            countedSeason = league.getCurrentSeason();
            counted.clear();
        }
        if (club == null || career.isUnemployed()) countedClub = "";
        else {
            // O que o novo clube fez antes da chegada do técnico não é dele.
            boolean arriving = countedClub != null && !countedClub.equals(club.getName());
            if (arriving) { winStreak = 0; unbeatenStreak = 0; }
            countedClub = club.getName();
            boolean played = countMatches(league, club, arriving);
            countMarket(league, club, arriving);
            countDecisions(league, club, arriving);
            if (played && !arriving) detectRecords(league, club);
        }
        unlock(career);
    }

    private boolean countMatches(League league, Club club, boolean arriving) {
        boolean played = false;
        for (Match match : league.getSchedule()) {
            boolean home = match.getHomeTeam() == club;
            if (!match.isPlayed() || !home && match.getAwayTeam() != club) continue;
            String key = "M" + (match.getDate() == null ? 0L : match.getDate().getTime()) + ":"
                + match.getHomeTeam().getName() + ":" + match.getAwayTeam().getName();
            if (!counted.add(key) || arriving) continue;
            played = true;
            int scored = home ? match.getHomeGoals() : match.getAwayGoals();
            int conceded = home ? match.getAwayGoals() : match.getHomeGoals();
            boolean won = match.getWinningClub() == club;
            add(Metric.GOALS, scored);
            if (conceded == 0) add(Metric.CLEAN_SHEETS, 1);
            if (won) {
                add(Metric.WINS, 1);
                if (league.getRivalries().level(match.getHomeTeam(), match.getAwayTeam()) >= RivalryBook.CLASSIC_LEVEL) add(Metric.CLASSICS, 1);
                if (!"REGULAR".equals(match.getStage())) add(Metric.PLAYOFF_WINS, 1);
                best(Metric.MARGIN, scored - conceded);
            }
            winStreak = won ? winStreak + 1 : 0;
            unbeatenStreak = won || match.getWinningClub() == null ? unbeatenStreak + 1 : 0;
            best(Metric.WIN_STREAK, winStreak);
            best(Metric.UNBEATEN, unbeatenStreak);
            Map<Player, Integer> goals = new HashMap<>();
            Set<Player> own = match.getParticipantsForClub(club);
            for (Player scorer : match.getGoalScorers()) {
                if (own.contains(scorer) && goals.merge(scorer, 1, Integer::sum) == 3) add(Metric.HAT_TRICKS, 1);
            }
        }
        return played;
    }

    /** As listas da liga só crescem durante a temporada: a posição identifica o registro. */
    private void countMarket(League league, Club club, boolean arriving) {
        List<FreeAgencySigning> signings = league.getFreeAgencyHistory(countedSeason);
        for (int i = 0; i < signings.size(); i++) {
            FreeAgencySigning signing = signings.get(i);
            if (!club.getName().equals(signing.clubName) || !counted.add("S" + (signings.size() - i)) || arriving) continue;
            add(Metric.SIGNINGS, 1);
            if (signing.overall >= STAR_OVERALL) add(Metric.STAR_SIGNINGS, 1);
        }
        List<TradeRecord> trades = league.getTradeHistory();
        for (int i = 0; i < trades.size(); i++) {
            if (trades.get(i).involves(club) && counted.add("T" + (trades.size() - i)) && !arriving) add(Metric.TRADES, 1);
        }
        List<DraftSelection> drafted = league.getDraftSelections();
        for (int i = 0; i < drafted.size(); i++) {
            if (drafted.get(i).getPick().getCurrentOwner() == club && counted.add("D" + i) && !arriving) add(Metric.DRAFTED, 1);
        }
    }

    /** Cada série decisiva é um capítulo: avisa o rival que surge e reconhece a revanche. */
    private void countDecisions(League league, Club club, boolean arriving) {
        for (RivalryBook.Decision decision : league.getRivalries().decisionsOf(league, club, countedSeason)) {
            boolean won = decision.getWinner().equals(club.getName());
            String other = won ? decision.getLoser() : decision.getWinner();
            if (!counted.add("R" + decision.getRoundName() + ":" + other) || arriving) continue;
            RivalryBook.Rivalry rivalry = league.getRivalries().between(club.getName(), other);
            // A decisão seguinte na lista é a anterior no tempo.
            int index = rivalry.getDecisions().indexOf(decision);
            boolean owed = index + 1 < rivalry.getDecisions().size() && rivalry.getDecisions().get(index + 1).getWinner().equals(other);
            if (won && owed) add(Metric.REVENGES, 1);
            if (rivalry.getLevel() == 0 && !(won && owed)) continue;
            boolean born = rivalry.getDecisions().size() == 1 && ClubProfile.rivalryLevel(club.getName(), other) == 0;
            notices().add(new Notice(won && owed ? "REVANCHE CONSUMADA" : born ? "NASCE UMA RIVALIDADE" : "RIVALIDADE EM ALTA",
                club.getName() + " × " + other, decision.describe(), won ? Tier.GOLD : Tier.SILVER));
        }
    }

    private void detectRecords(League league, Club club) {
        for (RecordBook.Mark mark : RecordBook.brokenBy(league, club)) {
            if (!brokenRecords.add(mark.getCategory().name() + ":" + mark.getPlayerId()
                + (mark.getCategory().isSingleSeason() ? ":" + countedSeason : ""))) continue;
            add(Metric.RECORDS, 1);
            notices().add(new Notice("RECORDE DA LIGA QUEBRADO", mark.getName(),
                mark.getCategory().getTitle() + ": " + mark.getValue() + " " + mark.getCategory().getUnit(), Tier.LEGEND));
        }
        // O recorde do clube emociona, mas só o da liga vale conquista.
        for (RecordBook.Mark mark : RecordBook.clubRecordsBrokenBy(league, club)) {
            String key = mark.getCategory().name() + ":" + mark.getPlayerId() + ":" + countedSeason;
            if (brokenRecords.contains(key) || !brokenRecords.add("CLUB:" + key)) continue;
            notices().add(new Notice("RECORDE DO CLUBE QUEBRADO", mark.getName(),
                mark.getCategory().getTitle() + ": " + mark.getValue() + " " + mark.getCategory().getUnit(), Tier.GOLD));
        }
    }

    private void unlock(ManagerCareer career) {
        List<Goal> fresh = new ArrayList<>();
        for (Goal goal : Goal.values()) {
            if (isUnlocked(goal) || progress(career, goal.metric) < goal.target) continue;
            unlockedSeason.put(goal.name(), countedSeason);
            unseen.add(goal.name());
            fresh.add(goal);
        }
        // Um save antigo pode reconhecer muita coisa de uma vez: um aviso basta.
        if (fresh.size() > 3) {
            notices().add(new Notice("CONQUISTAS E RECORDES", fresh.size() + " conquistas desbloqueadas",
                "Sua carreira até aqui foi reconhecida", Tier.GOLD));
        } else for (Goal goal : fresh) {
            notices().add(new Notice("CONQUISTA DE " + goal.tier.label, goal.title, goal.description, goal.tier));
        }
    }

    /** Valor atual de uma métrica: contada aqui ou derivada do histórico do técnico. */
    public int progress(ManagerCareer career, Metric metric) {
        List<ManagerSeasonRecord> seasons = career.getHistory();
        int total = 0;
        switch (metric) {
            case SEASONS: return seasons.size();
            case TITLES: return career.getTitlesWon();
            case REPUTATION: return career.getReputation();
            case AWARDS: return career.getAwardsWon();
            case PLAYOFFS:
                for (ManagerSeasonRecord season : seasons) if (season.hasReachedPlayoffs()) total++;
                return total;
            case DEVELOPED:
                for (ManagerSeasonRecord season : seasons) total += season.getDevelopedPlayers();
                return total;
            case OBJECTIVES:
                for (ManagerSeasonRecord season : seasons) total += season.getObjectivesCompleted();
                return total;
            case TITLE_CLUBS:
                Set<String> clubs = new HashSet<>();
                for (ManagerSeasonRecord season : seasons) if (season.isChampion()) clubs.add(season.getClubName());
                return clubs.size();
            case TITLE_STREAK:
                int run = 0;
                int next = 0;
                for (ManagerSeasonRecord season : seasons) { // da mais recente para a mais antiga
                    run = !season.isChampion() ? 0 : run > 0 && season.getSeason() == next - 1 ? run + 1 : 1;
                    next = season.getSeason();
                    total = Math.max(total, run);
                }
                return total;
            default: return totals.getOrDefault(metric.name(), 0);
        }
    }

    public boolean isUnlocked(Goal goal) { return unlockedSeason.containsKey(goal.name()); }
    public int getUnlockedSeason(Goal goal) { return unlockedSeason.getOrDefault(goal.name(), 0); }
    public int getUnlockedCount() {
        int count = 0;
        for (Goal goal : Goal.values()) if (isUnlocked(goal)) count++;
        return count;
    }

    public boolean isUnseen(Goal goal) { return unseen.contains(goal.name()); }
    public int getUnseenCount() { return unseen.size(); }
    public void markSeen() { unseen.clear(); }

    public int getPoints() {
        int points = 0;
        for (Goal goal : Goal.values()) if (isUnlocked(goal)) points += goal.tier.points;
        return points;
    }

    private int level() {
        int level = 0;
        while (level + 1 < LEVEL_POINTS.length && getPoints() >= LEVEL_POINTS[level + 1]) level++;
        return level;
    }
    public String getLevelName() { return LEVEL_NAMES[level()]; }
    /** Pontos que faltam para o próximo nível; zero no último. */
    public int getPointsToNextLevel() {
        int level = level();
        return level + 1 == LEVEL_POINTS.length ? 0 : LEVEL_POINTS[level + 1] - getPoints();
    }
    public String getNextLevelName() { return LEVEL_NAMES[Math.min(LEVEL_NAMES.length - 1, level() + 1)]; }
    public float getLevelProgress() {
        int level = level();
        if (level + 1 == LEVEL_POINTS.length) return 1f;
        return (getPoints() - LEVEL_POINTS[level]) / (float) (LEVEL_POINTS[level + 1] - LEVEL_POINTS[level]);
    }

    /** Metas mais perto de sair, no máximo uma por métrica. */
    public List<Goal> closest(ManagerCareer career, int amount) {
        List<Goal> open = new ArrayList<>();
        Set<Metric> used = new HashSet<>();
        for (Goal goal : Goal.values()) if (!isUnlocked(goal) && used.add(goal.metric)) open.add(goal);
        open.sort((first, second) -> {
            int byProgress = Float.compare(ratio(career, second), ratio(career, first));
            return byProgress != 0 ? byProgress : Integer.compare(first.tier.points, second.tier.points);
        });
        return open.subList(0, Math.min(amount, open.size()));
    }

    public float ratio(ManagerCareer career, Goal goal) {
        // A reputação nasce em 50: o caminho andado conta a partir dali.
        int start = goal.metric == Metric.REPUTATION ? 50 : 0;
        return Math.max(0f, Math.min(1f, (progress(career, goal.metric) - start) / (float) (goal.target - start)));
    }

    /** Texto curto do que falta, como "Faltam 2 vitórias". */
    public String remaining(ManagerCareer career, Goal goal) {
        int current = progress(career, goal.metric);
        // Sequências e placares recomeçam: "faltam" enganaria.
        if (goal.metric == Metric.WIN_STREAK || goal.metric == Metric.UNBEATEN) {
            int now = goal.metric == Metric.WIN_STREAK ? winStreak : unbeatenStreak;
            return "Sequência atual: " + now + " de " + goal.target;
        }
        if (goal.metric == Metric.MARGIN) return "Sua maior vitória: " + current + " de diferença";
        int missing = Math.max(0, goal.target - current);
        return (missing == 1 ? "Falta 1 " : "Faltam " + missing + " ") + goal.metric.unit(missing);
    }

    public Notice pollNotice() { return notices().isEmpty() ? null : notices().remove(0); }

    private List<Notice> notices() {
        if (notices == null) notices = new ArrayList<>();
        return notices;
    }
    private void add(Metric metric, int amount) { totals.merge(metric.name(), amount, Integer::sum); }
    private void best(Metric metric, int value) { totals.merge(metric.name(), value, Math::max); }
}
