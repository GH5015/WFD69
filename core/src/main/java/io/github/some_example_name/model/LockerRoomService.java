package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Conversas individuais, pedidos dos atletas e promessas de minutos do clube do usuário. */
public final class LockerRoomService {
    public static final int PLAYER_INTERVAL_DAYS = 14;
    public static final int TALKS_PER_WEEK = 3;
    public static final int MAXIMUM_PROMISES = 3;
    public static final int REQUEST_DEADLINE_DAYS = 21;
    static final int IGNORED_REQUEST_MORALE = -4;
    static final int EXPLAINED_MATCHES = 5;
    private static final int REQUEST_INTERVAL_DAYS = 42;
    /** Intervalo entre pedidos de atletas diferentes, para a caixa de entrada não virar rotina. */
    private static final int SQUAD_REQUEST_INTERVAL_DAYS = 21;
    private static final int REGULAR_STARTER_MINUTES = 60;
    private static final double GOOD_FORM = 6.4d;
    private static final double BAD_FORM = 5.6d;
    private static final String CATEGORY = "VESTIÁRIO";
    private static final String ACTION = "PLAYER_TALK";

    private LockerRoomService() { }

    public static final class Reaction {
        private final int moraleChange;
        private final String text;
        private Reaction(int moraleChange, String text) { this.moraleChange = moraleChange; this.text = text; }
        public int getMoraleChange() { return moraleChange; }
        public String getText() { return text; }
    }

    // ------------------------------------------------------------ conversas

    /** Null quando a conversa pode acontecer agora. */
    public static String talkBlock(League league, Club club, Player player) {
        if (player == null || player.getCurrentClub() != club) return "Ele não faz parte do elenco.";
        if ("OFFSEASON".equals(league.getCurrentStage())) return "As conversas voltam com a nova temporada.";
        Date today = league.getCurrentDate();
        Date last = player.getRelationship().lastTalk;
        if (last != null && daysBetween(last, today) < PLAYER_INTERVAL_DAYS) {
            return "Vocês conversaram há pouco. Nova conversa em "
                + days(PLAYER_INTERVAL_DAYS - daysBetween(last, today)) + ".";
        }
        if (talksLeft(league, club) <= 0) return "Você já fez " + TALKS_PER_WEEK + " conversas nesta semana.";
        return null;
    }

    public static int talksLeft(League league, Club club) {
        return Math.max(0, TALKS_PER_WEEK - club.countTalksSince(league.getCurrentDate(), 7));
    }

    public static Reaction talk(League league, Club club, Player player, SquadTalk topic) {
        String block = talkBlock(league, club, player);
        if (block != null) return new Reaction(0, block);
        PlayerRelationship relationship = player.getRelationship();
        Reaction reaction = topic == SquadTalk.PRAISE ? praise(player)
            : topic == SquadTalk.DEMAND ? demand(player) : explainRole(player);
        // Repetir o mesmo assunto rende menos.
        if (topic == relationship.lastTopic && reaction.moraleChange > 0) {
            reaction = new Reaction(reaction.moraleChange - 1, reaction.text + " Mas ele já ouviu isso da última vez.");
        }
        player.recordMoraleEvent(reaction.moraleChange, "Conversa: " + topic.getLabel().toLowerCase(java.util.Locale.ROOT));
        registerTalk(league, club, player, topic);
        return reaction;
    }

    private static Reaction praise(Player player) {
        double form = recentForm(player);
        if (Double.isNaN(form)) return new Reaction(0, "Ele agradece, mas lembra que quase não jogou.");
        if (form >= GOOD_FORM) return new Reaction(3, "Ele sai da sala sorrindo. O elogio veio na hora certa.");
        if (form >= BAD_FORM) return new Reaction(1, "Ele agradece e promete manter o ritmo.");
        return new Reaction(-2, "O elogio soou falso. Ele sabe que não vem jogando bem.");
    }

    private static Reaction demand(Player player) {
        if (player.getMorale() < 40) return new Reaction(-4, "Ele já estava abatido, e a cobrança piorou tudo.");
        double form = recentForm(player);
        if (Double.isNaN(form)) return new Reaction(-2, "Ele pergunta como pode render mais se quase não joga.");
        if (form >= GOOD_FORM) return new Reaction(-3, "Ele acha a cobrança injusta: vem sendo um dos melhores.");
        if (form >= BAD_FORM) return new Reaction(0, "Ele ouve em silêncio. Nada muda.");
        return new Reaction(3, "Ele admite a má fase e sai decidido a reagir.");
    }

    private static Reaction explainRole(Player player) {
        double minutes = player.getPlayingTimeSatisfactionRatio();
        if (Double.isNaN(minutes) || minutes >= .68d) return new Reaction(0, "Ele já entende e aceita o papel que tem no elenco.");
        SquadRole role = player.getSquadRole();
        boolean leader = role == SquadRole.STAR || role == SquadRole.IMPORTANT;
        int patience = leader ? 3 : EXPLAINED_MATCHES;
        player.getRelationship().patienceMatches = patience;
        return leader
            ? new Reaction(1, "Ele aceita esperar " + patience + " jogos, mas deixa claro que quer ser titular.")
            : new Reaction(3, "Ele entende o plano e não vai reclamar dos minutos nos próximos " + patience + " jogos.");
    }

    private static void registerTalk(League league, Club club, Player player, SquadTalk topic) {
        PlayerRelationship relationship = player.getRelationship();
        relationship.lastTalk = league.getCurrentDate();
        relationship.lastTopic = topic;
        relationship.requestDate = null;
        club.recordTalk(league.getCurrentDate());
    }

    /** Média das três últimas notas, ou NaN para quem ainda não jogou. */
    public static double recentForm(Player player) {
        List<Double> ratings = player.getRecentMatchRatings();
        int count = Math.min(3, ratings.size());
        if (count == 0) return Double.NaN;
        double total = 0d;
        for (int index = 0; index < count; index++) total += ratings.get(index);
        return total / count;
    }

    public static String describeForm(Player player) {
        double form = recentForm(player);
        return Double.isNaN(form) ? "Ainda não jogou" : form >= GOOD_FORM ? "Em boa fase"
            : form >= BAD_FORM ? "Fase regular" : "Em má fase";
    }

    // ------------------------------------------------------------ promessas

    /** Null quando a promessa pode ser feita agora. */
    public static String promiseBlock(League league, Club club, Player player, PlayingTimeGoal goal) {
        String block = talkBlock(league, club, player);
        if (block != null) return block;
        PlayerRelationship relationship = player.getRelationship();
        if (relationship.promise != null) return "Já existe uma promessa em andamento.";
        if (relationship.remembersBrokenPromise(league.getCurrentSeason())) return "Ele não acredita mais em promessas suas.";
        if (player.getRecentAverageMinutes() >= REGULAR_STARTER_MINUTES
            || (Double.isNaN(player.getRecentAverageMinutes()) && club.getStartingXI().contains(player))) {
            return "Ele já joga com regularidade.";
        }
        if (activePromises(club) >= MAXIMUM_PROMISES) return "Você já tem " + MAXIMUM_PROMISES + " promessas em andamento.";
        if (!"REGULAR".equals(league.getCurrentStage()) || upcomingMatches(league, club).size() < goal.getMatches()) {
            return "Não há jogos suficientes nesta temporada.";
        }
        return null;
    }

    public static Reaction promise(League league, Club club, Player player, PlayingTimeGoal goal) {
        String block = promiseBlock(league, club, player, goal);
        if (block != null) return new Reaction(0, block);
        player.getRelationship().promise = new PlayingTimePromise(goal);
        player.getRelationship().patienceMatches = 0;
        player.recordMoraleEvent(goal.getTrust(), "Promessa de minutos");
        registerTalk(league, club, player, null);
        return new Reaction(goal.getTrust(), "Combinado: " + describeGoal(league, club, player.getRelationship().promise)
            + ". Ele vai cobrar.");
    }

    public static int activePromises(Club club) {
        int count = 0;
        for (Player player : club.getSquad()) if (player.getRelationship().promise != null) count++;
        return count;
    }

    /** Exemplo: "5 jogos como titular até 14 de agosto". */
    public static String describeGoal(League league, Club club, PlayingTimePromise promise) {
        return describeGoal(league, club, promise.getGoal(), promise.getMatchesLeft());
    }

    public static String describeGoal(League league, Club club, PlayingTimeGoal goal, int matchesLeft) {
        List<Match> upcoming = upcomingMatches(league, club);
        Date deadline = matchesLeft <= 0 || upcoming.size() < matchesLeft ? null : upcoming.get(matchesLeft - 1).getDate();
        return goal.getStarts() + " jogos como titular até " + (deadline == null ? "o fim da temporada"
            : new java.text.SimpleDateFormat("d 'de' MMMM", new java.util.Locale("pt", "BR")).format(deadline).replaceFirst("^1 ", "1º "));
    }

    private static List<Match> upcomingMatches(League league, Club club) {
        List<Match> matches = new ArrayList<>();
        for (Match match : league.getSchedule()) {
            if (!match.isPlayed() && (match.getHomeTeam() == club || match.getAwayTeam() == club)) matches.add(match);
        }
        return matches;
    }

    /** Chamado uma vez por partida encerrada. */
    public static void afterMatch(League league, Match match) {
        if (league == null || match == null) return;
        settlePromises(league, match, match.getHomeTeam());
        settlePromises(league, match, match.getAwayTeam());
    }

    private static void settlePromises(League league, Match match, Club club) {
        if (!club.isUserControlled()) return;
        for (Player player : club.getSquad()) {
            PlayerRelationship relationship = player.getRelationship();
            PlayingTimePromise promise = relationship.promise;
            if (promise == null) continue;
            PlayingTimePromise.Status status =
                promise.recordMatch(match.isStarter(player), match.wasUnavailable(player) || player.isTired());
            if (status == PlayingTimePromise.Status.KEPT) {
                relationship.promise = null;
                relationship.keptPromiseSeason = league.getCurrentSeason();
                player.recordMoraleEvent(promise.getGoal().getReward(), "Promessa de minutos cumprida");
                post(league, match, player, "kept", player.getName() + ": promessa cumprida",
                    "Ele fez os " + promise.getGoal().getStarts() + " jogos como titular que você prometeu. A moral subiu "
                        + promise.getGoal().getReward() + " pontos e a renovação ficou mais fácil nesta temporada.");
            } else if (status == PlayingTimePromise.Status.BROKEN) {
                relationship.promise = null;
                relationship.brokenPromiseSeason = league.getCurrentSeason();
                player.recordMoraleEvent(-promise.getGoal().getPenalty(), "Promessa de minutos quebrada");
                post(league, match, player, "broken", player.getName() + ": promessa quebrada",
                    "Já não dá para cumprir os " + promise.getGoal().getStarts() + " jogos como titular. A moral caiu "
                        + promise.getGoal().getPenalty() + " pontos, e ele vai lembrar disso na hora de renovar.");
            } else if (promise.consumeRiskWarning()) {
                post(league, match, player, "risk", player.getName() + ": promessa no limite",
                    "Ele precisa ser titular em " + (promise.getStartsLeft() == 1 ? "seu próximo jogo"
                        : "todos os próximos " + promise.getStartsLeft() + " jogos") + " para você cumprir a promessa.");
            }
        }
    }

    /** Só chega aqui com promessa aberta quem perdeu jogos por lesão, suspensão ou cansaço: ninguém é punido. */
    static void closeSeason(League league) {
        for (Club club : league.getClubs()) {
            for (Player player : club.getSquad()) {
                PlayerRelationship relationship = player.getRelationship();
                if (relationship.promise != null && club.isUserControlled()) {
                    league.postInboxMessage(new InboxMessage("promise:closed:" + player.getId() + ":" + league.getCurrentSeason(),
                        league.getCurrentDate(), CATEGORY, player.getName() + ": promessa encerrada",
                        "A temporada acabou antes do prazo, que parou enquanto ele esteve fora. Ele entende e não guarda mágoa.",
                        ACTION, player.getId()));
                }
                relationship.promise = null;
                relationship.requestDate = null;
            }
        }
    }

    private static void post(League league, Match match, Player player, String kind, String title, String body) {
        Date date = match.getDate() == null ? league.getCurrentDate() : match.getDate();
        league.postInboxMessage(new InboxMessage("promise:" + kind + ":" + player.getId() + ":"
            + (date == null ? 0L : date.getTime()), date, CATEGORY, title, body, ACTION, player.getId()));
    }

    // -------------------------------------------------------------- pedidos

    /** Uma vez por semana: cobra pedidos esquecidos e, a cada três semanas, leva um insatisfeito à caixa de entrada. */
    public static void processWeekly(League league, Club club) {
        if (league == null || club == null || "OFFSEASON".equals(league.getCurrentStage())) return;
        Date today = league.getCurrentDate();
        reportCaptainVacancy(league, club);
        boolean recentRequest = false;
        Player next = null;
        for (Player player : club.getSquad()) {
            PlayerRelationship relationship = player.getRelationship();
            if (relationship.lastRequestDate != null
                && daysBetween(relationship.lastRequestDate, today) < SQUAD_REQUEST_INTERVAL_DAYS) recentRequest = true;
            if (relationship.requestDate != null) {
                if (daysBetween(relationship.requestDate, today) < REQUEST_DEADLINE_DAYS) continue;
                relationship.requestDate = null;
                player.recordMoraleEvent(IGNORED_REQUEST_MORALE, "Pedido de conversa ignorado");
                league.postInboxMessage(new InboxMessage("talk:ignored:" + player.getId() + ":" + today.getTime(), today,
                    CATEGORY, player.getName() + " cansou de esperar",
                    "Ele pediu uma conversa e ficou sem resposta. A moral caiu " + -IGNORED_REQUEST_MORALE + " pontos.",
                    ACTION, player.getId()));
                continue;
            }
            if (wantsToTalk(player, today) && (next == null || priority(player) < priority(next))) next = player;
        }
        if (next == null || recentRequest) return;
        PlayerRelationship relationship = next.getRelationship();
        relationship.requestDate = today;
        relationship.lastRequestDate = today;
        league.postInboxMessage(new InboxMessage("talk:request:" + next.getId() + ":" + today.getTime(), today,
            CATEGORY, next.getName() + " quer conversar", complaint(next) + " Responda em até "
                + REQUEST_DEADLINE_DAYS + " dias para ele não se sentir ignorado.", ACTION, next.getId()));
    }

    private static boolean wantsToTalk(Player player, Date today) {
        PlayerRelationship relationship = player.getRelationship();
        if (!player.canPlay() || player.isTired() || relationship.promise != null || relationship.patienceMatches > 0) return false;
        if (relationship.lastTalk != null && daysBetween(relationship.lastTalk, today) < PLAYER_INTERVAL_DAYS) return false;
        if (relationship.lastRequestDate != null
            && daysBetween(relationship.lastRequestDate, today) < REQUEST_INTERVAL_DAYS) return false;
        return player.getMorale() < 30 || (player.getMorale() < 40 && lacksMinutes(player));
    }

    private static boolean lacksMinutes(Player player) { return player.getPlayingTimeSatisfactionRatio() < .68d; }

    /** Os mais importantes falam primeiro; no mesmo papel, o mais abatido. */
    private static int priority(Player player) {
        SquadRole role = player.getSquadRole();
        int rank = role == SquadRole.STAR ? 0 : role == SquadRole.IMPORTANT ? 1 : role == SquadRole.ROTATION ? 2 : 3;
        return rank * 1000 + player.getMorale();
    }

    private static String complaint(Player player) {
        if (lacksMinutes(player)) {
            return player.getSquadRole() == SquadRole.PROSPECT
                ? "Ele acha que não vai evoluir sem entrar em campo e quer saber quais são os planos do clube."
                : "Ele esperava jogar mais e quer saber qual é o papel dele no elenco.";
        }
        return "Ele anda abatido com o momento da equipe e pediu para falar com você.";
    }

    private static void reportCaptainVacancy(League league, Club club) {
        Player acting = club.getCaptain();
        String former = club.consumeCaptainVacancy();
        if (former == null || acting == null) return;
        league.postInboxMessage(new InboxMessage("captain:vacancy:" + club.getName() + ":" + league.getCurrentDate().getTime(),
            league.getCurrentDate(), CATEGORY, "A braçadeira está vaga",
            former + " deixou o clube. " + acting.getName()
                + " assume a faixa provisoriamente. Escolha o novo capitão no vestiário.", ACTION, acting.getId()));
    }

    /** Carreiras salvas antes do capitão contam o tempo de clube pelas temporadas arquivadas. */
    public static void restoreTenure(League league) {
        for (Club club : league.getClubs()) {
            for (Player player : club.getSquad()) if (player.getSeasonsWithClub() > 0) return;
        }
        for (Club club : league.getClubs()) for (Player player : club.getSquad()) {
            LeagueHistory.PlayerCareer career = league.getHistory().getPlayerCareer(player.getId());
            if (career == null) continue;
            List<LeagueHistory.PlayerSeason> seasons = career.getSeasons();
            int tenure = 0;
            for (int index = seasons.size() - 1; index >= 0; index--) {
                if (!club.getName().equals(seasons.get(index).getClubName())) break;
                tenure++;
            }
            player.restoreSeasonsWithClub(tenure);
        }
    }

    static int daysBetween(Date from, Date to) {
        if (from == null || to == null) return Integer.MAX_VALUE;
        return (int) Math.max(0L, Math.round((to.getTime() - from.getTime()) / 86_400_000d));
    }

    static String days(int amount) { return amount + (amount == 1 ? " dia" : " dias"); }
}
