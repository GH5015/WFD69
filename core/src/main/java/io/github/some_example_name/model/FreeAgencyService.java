package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import io.github.some_example_name.utils.NameGenerator;

/**
 * Mercado enxuto de agentes livres. A proposta do usuário é processada no
 * próximo avanço de dia para que salário não seja o único fator da decisão.
 */
public class FreeAgencyService implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public enum OfferStatus {
        PENDING("AGUARDANDO"),
        ACCEPTED("ACEITOU"),
        COUNTER_OFFER("CONTRAOFERTA"),
        REJECTED("RECUSOU");

        private final String label;

        OfferStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public static final class Offer implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final Player player;
        private final long annualSalary;
        private final int years;
        private final int interestStars;
        private final int estimatedChance;
        private final int competingOffers;
        private OfferStatus status;
        private String decisionMessage;
        private long counterAnnualSalary;
        private int counterYears;
        /** Proposta rival a cobrir; nulo enquanto a conversa é só com o usuário. */
        private Club rivalClub;
        private long rivalSalary;
        private int rivalYears;
        private double rivalScore;
        /** A disputa com os outros clubes já foi sorteada: cobrir o valor pedido fecha o negócio. */
        private boolean contested;
        private int replyDays;
        public Club getRivalClub() { return rivalClub; }
        public long getRivalSalary() { return rivalSalary; }
        /** Avanços de dia até a contraproposta vencer. */
        public int getReplyDays() { return replyDays; }
        public long getCounterAnnualSalary() { return counterAnnualSalary; }
        public int getCounterYears() { return counterYears; }

        private Offer(
            Player player,
            long annualSalary,
            int years,
            int interestStars,
            int estimatedChance,
            int competingOffers
        ) {
            this.player = player;
            this.annualSalary = annualSalary;
            this.years = years;
            this.interestStars = interestStars;
            this.estimatedChance = estimatedChance;
            this.competingOffers = competingOffers;
            this.status = OfferStatus.PENDING;
            this.decisionMessage = "Aguardando a decisão do atleta.";
        }

        public Player getPlayer() { return player; }
        public long getAnnualSalary() { return annualSalary; }
        public int getYears() { return years; }
        public int getInterestStars() { return interestStars; }
        public int getEstimatedChance() { return estimatedChance; }
        public int getCompetingOffers() { return competingOffers; }
        public OfferStatus getStatus() { return status; }
        public String getDecisionMessage() { return decisionMessage; }
    }

    public static final class Submission {
        private final boolean accepted;
        private final String message;
        private final Offer offer;

        private Submission(boolean accepted, String message, Offer offer) {
            this.accepted = accepted;
            this.message = message;
            this.offer = offer;
        }

        public boolean isAccepted() { return accepted; }
        public String getMessage() { return message; }
        public Offer getOffer() { return offer; }
    }

    private static final int MIN_SQUAD_SIZE = TradeRulesValidator.MIN_ROSTER_SIZE;
    private static final int MAX_SQUAD_SIZE = TradeRulesValidator.MAX_ROSTER_SIZE;
    /** Dias que o jogador espera pela resposta a uma contraproposta, sem assinar com ninguém. */
    public static final int REPLY_DAYS = 3;
    /** Nota mínima para um jogador topar um clube, e o peso do salário nela. */
    private static final double MINIMUM_SCORE = 52d;
    private static final double SALARY_WEIGHT = 34d;
    private static final int MARKET_TARGET_SIZE = 50;
    private static final String[] MARKET_NATIONALITIES = {
        "Brasil", "Argentina", "Uruguai", "Chile", "Colômbia", "México",
        "Inglaterra", "Escócia", "Irlanda", "França", "Itália", "Espanha",
        "Portugal", "Holanda", "Alemanha", "Suécia", "Polônia", "Hungria",
        "Iugoslávia", "Grécia", "Turquia", "Japão", "Coreia do Sul", "Irã",
        "Nigéria", "Senegal", "Marrocos", "Gana", "Austrália", "Canadá"
    };
    private final League league;
    private final List<Player> freeAgents = new ArrayList<>();
    private final List<Offer> userOffers = new ArrayList<>();
    private final List<Offer> unshownUserDecisions = new ArrayList<>();
    private final Set<String> favourites = new HashSet<>();
    private final Random random = new Random(1969L);
    private OfferWindow window;
    /** Última temporada em que os jogadores sem clube envelheceram; 0 em carreiras antigas. */
    private int agedSeason = -1;

    public FreeAgencyService(League league) {
        this.league = league;
        collectExpiredPlayers();
        ensureMarketDepth();
    }

    public List<Player> getFreeAgents() {
        collectExpiredPlayers();
        ensureMarketDepth();
        return Collections.unmodifiableList(freeAgents);
    }

    /** Prospectos não escolhidos passam diretamente ao mercado de Free Agency. */
    public void addUndraftedFreeAgents(List<Player> players) {
        if (players == null) return;
        for (Player player : players) {
            if (player != null && player.getCurrentClub() == null && !freeAgents.contains(player)) freeAgents.add(player);
        }
    }

    public List<Offer> getUserOffers() {
        return Collections.unmodifiableList(userOffers);
    }

    /** Retorna somente decisões novas e impede que o mesmo pop-up reapareça. */
    public List<Offer> consumeUserDecisions() {
        List<Offer> decisions = new ArrayList<>(unshownUserDecisions);
        unshownUserDecisions.clear();
        return decisions;
    }

    public boolean isFavourite(Player player) {
        return player != null && favourites.contains(player.getId());
    }

    public void toggleFavourite(Player player) {
        if (player == null) return;
        if (!favourites.add(player.getId())) {
            favourites.remove(player.getId());
        }
    }

    public long getRequestedAnnualSalary(Player player) {
        if (player == null) return 0L;
        return roundAnnual(Math.max(LeagueEconomy.scale(360_000L),
            Math.round(Math.max(player.getAnnualSalary(), player.getMarketAnnualSalary()) * 1.08d)));
    }

    public int getPreferredYears(Player player) {
        if (player == null) return 3;
        if (player.getAge() <= 21) return 5;
        if (player.getAge() <= 27) return 4;
        if (player.getAge() <= 32) return 3;
        return 2;
    }

    public int getInterestStars(Player player, Club club) {
        if (player == null || club == null) return 1;
        double score = 2.15;
        score += (club.getReputation() - 85) / 20.0;
        score += (club.getOverall() - 75.0) / 24.0;
        score += (getStarterChance(player, club) - 50) / 85.0;
        score += ((Math.abs(player.getId().hashCode() + club.getName().hashCode()) % 5) - 2) * 0.22;
        return clamp((int) Math.round(score), 1, 5);
    }

    /** Probabilidade aproximada de o jogador ter minutos relevantes no clube. */
    public int getStarterChance(Player player, Club club) {
        if (player == null || club == null) return 0;
        int betterInRole = 0;
        for (Player squadPlayer : club.getSquad()) {
            if (sameRole(player, squadPlayer) && squadPlayer.getOverall() >= player.getOverall()) {
                betterInRole++;
            }
        }
        int chance = 92 - (betterInRole * 24);
        if (club.getSquad().size() < 18) chance += 8;
        return clamp(chance, 12, 96);
    }

    /** Chance de fechar na próxima resposta: ele precisa topar os termos e a oferta precisa vencer as rivais. */
    public int estimateAcceptanceChance(Player player, Club club, long annualSalary, int years) {
        if (player == null || club == null || annualSalary <= 0) return 0;
        int terms = PlayerNegotiation.acceptanceChance(session(player, club), getRequestedAnnualSalary(player), annualSalary,
            years, getPreferredYears(player), getInterestStars(player, club));
        if (terms == 0) return 0;
        if (SeasonCalendar.isOfferWindowOpen(league)) return windowChance(player, club, annualSalary, years, terms);
        Offer offer = findOffer(player);
        if (offer != null && offer.contested && offer.status == OfferStatus.COUNTER_OFFER)
            return annualSalary >= salaryToMatch(player, club, years, offer.rivalScore) ? terms : 0;
        double score = scoreOffer(player, club, annualSalary, years, 0d);
        boolean generous = annualSalary >= getRequestedAnnualSalary(player) * 1.25d;
        double[] targets = rivalTargets(player, club);
        int won = 0;
        for (double target : targets) if (generous || score >= target) won++;
        return (int) Math.round(terms * won / (double) targets.length);
    }

    private transient double[] cachedTargets;
    private transient String cachedTargetsKey;

    /** Disputas simuladas com os clubes que hoje poderiam entrar no leilão; não mexe no sorteio da carreira. */
    private double[] rivalTargets(Player player, Club club) {
        String key = player.getId() + ":" + club.getName() + ":" + league.getCurrentDate() + ":" + club.getSquad().size();
        if (key.equals(cachedTargetsKey)) return cachedTargets;
        Random local = new Random(key.hashCode());
        double[] targets = new double[160];
        for (int i = 0; i < targets.length; i++) {
            AiOffer best = strongest(buildCompetitors(player, club, local));
            targets[i] = Math.max(MINIMUM_SCORE, best == null ? 0d : best.score) - randomSwing(local);
        }
        cachedTargetsKey = key;
        return cachedTargets = targets;
    }

    public long getProjectedPayroll(Club club, long annualSalary) {
        return club == null ? 0L : club.getFinance().getAnnualPayroll() + Math.max(0L, annualSalary);
    }

    /** Folha com esta oferta e, durante a janela, com todas as outras que o clube já fez. */
    public long getProjectedPayroll(Club club, Player player, long annualSalary) {
        long projected = getProjectedPayroll(club, annualSalary);
        return club != null && SeasonCalendar.isOfferWindowOpen(league) ? projected + getCommittedSalaries(club, player) : projected;
    }

    // ---------------------------------------------------------------- janela de propostas

    /** A janela desta Off Season; as anteriores são descartadas. */
    public OfferWindow getOfferWindow() {
        if (window == null || window.season != league.getCurrentSeason()) window = new OfferWindow(league.getCurrentSeason());
        return window;
    }

    /** Ofertas por um jogador, da preferida dele para a última. */
    public List<OfferWindow.Bid> getBids(Player player) { return getOfferWindow().ranking(player, this); }

    public int getBidCount(Player player) { return getOfferWindow().of(player).size(); }

    /** Colocação da oferta do clube; 0 quando não há oferta. */
    public int getBidPlace(Player player, Club club) {
        List<OfferWindow.Bid> ranking = getBids(player);
        for (int i = 0; i < ranking.size(); i++) if (ranking.get(i).club == club) return i + 1;
        return 0;
    }

    public List<OfferWindow.Bid> getClubBids(Club club) { return getOfferWindow().by(club, null); }

    /** Salários já prometidos nas ofertas do clube, fora a que está sendo revista. */
    public long getCommittedSalaries(Club club, Player except) { return OfferWindow.committed(getOfferWindow().by(club, except)); }

    public boolean withdrawOffer(Club club, Player player) {
        if (!SeasonCalendar.isOfferWindowOpen(league) || getOfferWindow().of(player, club) == null) return false;
        getOfferWindow().remove(player, club);
        userOffers.removeIf(offer -> offer.player == player && offer.status == OfferStatus.PENDING);
        return true;
    }

    /** O salário que põe o clube na frente das ofertas atuais; -1 quando dinheiro sozinho não resolve. */
    public long getLeadingSalary(Player player, Club club, int years) {
        double best = 0d;
        for (OfferWindow.Bid bid : getOfferWindow().of(player)) if (bid.club != club) best = Math.max(best, scoreOf(bid));
        return salaryToBeat(player, club, years, Math.max(MINIMUM_SCORE, best));
    }

    /** Há assinaturas do dia 11 que o usuário ainda não viu. */
    public boolean hasUnseenSigningDay() { return window != null && window.decided && !window.seen && !window.getDecisions().isEmpty(); }

    public void markSigningDaySeen() { if (window != null) window.seen = true; }

    double scoreOf(OfferWindow.Bid bid) { return scoreOffer(bid.player, bid.club, bid.salary, bid.years, 0d); }

    boolean isUser(Club club) { return club.isUserControlled() || windowUser != null && windowUser == club; }

    private transient Club windowUser;

    long salaryToBeat(Player player, Club club, int years, double score) {
        double requested = getRequestedAnnualSalary(player);
        double ratio = (score + OfferWindow.LEAD - scoreOffer(player, club, 0L, years, 0d)) / SALARY_WEIGHT;
        if (ratio > 1.30d) return -1L;
        return (long) Math.ceil(requested * Math.max(.5d, ratio) / 1_000d) * 1_000L;
    }

    /** Folga na folha para uma oferta por este jogador, contando as demais. */
    long budgetFor(Club club, Player player) {
        return club.getFinance().getHardCap() - club.getFinance().getAnnualPayroll() - getCommittedSalaries(club, player);
    }

    java.util.Map<Player, Integer> windowTargets(Club club, boolean mandatory) {
        java.util.Map<Player, Integer> values = new java.util.LinkedHashMap<>();
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(club);
        for (Player player : freeAgents) {
            if (player == null || player.getCurrentClub() != null || !player.canPlay()) continue;
            if (mandatory || isMeaningfulUpgrade(club, player, phase)) values.put(player, windowValue(club, player, phase));
        }
        return values;
    }

    /** No leilão as lacunas pesam menos: um craque livre interessa até a quem já tem gente na posição. */
    private int windowValue(Club club, Player player, ClubNeedEvaluator.TeamPhase phase) {
        String need = role(player.getPosition());
        int deficit = Math.max(0, targetRoleCount(need) - countRole(club, need));
        return targetValue(club, player, phase) - deficit * 1_000 + Math.min(4, deficit) * 260
            + Math.max(0, player.getOverall() - 72) * 90;
    }

    /** Chance de vencer a disputa: a oferta precisa liderar, convencer e resistir à última resposta dos rivais. */
    private int windowChance(Player player, Club club, long annualSalary, int years, int terms) {
        double score = scoreOffer(player, club, annualSalary, years, 0d);
        if (score < MINIMUM_SCORE) return 0;
        double requested = getRequestedAnnualSalary(player), win = 1d;
        for (OfferWindow.Bid bid : getOfferWindow().of(player)) {
            if (bid.club == club) continue;
            if (scoreOf(bid) >= score) return 0;
            long needed = salaryToBeat(player, bid.club, bid.years, score);
            if (needed < 0L || budgetFor(bid.club, player) < needed) continue;
            double low = Math.max(OfferWindow.LOWEST_CEILING, bid.salary / requested), high = OfferWindow.HIGHEST_CEILING;
            double reach = low >= high ? 0d : Math.max(0d, Math.min(1d, (high - needed / requested) / (high - low)));
            win *= 1d - OfferWindow.RAISE_CHANCE * reach;
        }
        return (int) Math.round(terms * win);
    }

    /** Processa a janela até a data atual, uma vez por dia; devolve quantos assinaram se hoje foi a decisão. */
    public int runOfferWindow(Club userClub) {
        boolean open = SeasonCalendar.isOfferWindowOpen(league);
        OfferWindow current = getOfferWindow();
        if (current.decided || !SeasonCalendar.isFreeAgencyOpen(league) || !open && current.lastDay == 0) return 0;
        windowUser = userClub;
        java.util.Calendar date = java.util.Calendar.getInstance();
        date.setTime(league.getCurrentDate());
        int today = date.get(java.util.Calendar.DAY_OF_MONTH);
        if (open && today == current.lastDay) return 0;
        collectExpiredPlayers();
        ensureMarketDepth();
        if (!open) return settle(current, userClub);
        List<Club> clubs = new ArrayList<>();
        for (Club club : league.getClubs()) if (!isUser(club)) clubs.add(club);
        Collections.shuffle(clubs, random);
        current.bidDay(this, clubs, random);
        current.lastDay = today;
        return 0;
    }

    private int settle(OfferWindow current, Club userClub) {
        current.lastWord(this, random);
        List<Player> players = current.disputed();
        // As colocações valem como estavam na véspera: uma assinatura não derruba a oferta seguinte do mesmo clube.
        java.util.Map<Player, List<OfferWindow.Bid>> rankings = new java.util.HashMap<>();
        for (Player player : players) rankings.put(player, current.ranking(player, this));
        int signings = 0, season = league.getCurrentSeason();
        for (Player player : players) {
            List<OfferWindow.Bid> ranking = rankings.get(player);
            OfferWindow.Bid winner = null;
            int place = 0;
            boolean hesitated = false;
            for (int i = 0; i < ranking.size(); i++) {
                OfferWindow.Bid bid = ranking.get(i);
                boolean user = bid.club == userClub;
                if (user) place = i + 1;
                if (winner != null || bid.club.getSquad().size() >= MAX_SQUAD_SIZE || !bid.club.getFinance().canAffordSalary(bid.salary)) continue;
                if (scoreOf(bid) < MINIMUM_SCORE) continue;
                if (user && random.nextInt(100) >= PlayerNegotiation.acceptanceChance(session(player, userClub),
                    getRequestedAnnualSalary(player), bid.salary, bid.years, getPreferredYears(player), getInterestStars(player, userClub))) {
                    hesitated = true;
                    continue;
                }
                winner = bid;
            }
            current.record(new OfferWindow.Decision(player, winner == null ? null : winner.club, winner == null ? 0L : winner.salary,
                winner == null ? 0 : winner.years, ranking.size(), place));
            if (winner != null) {
                sign(player, winner.club, winner.salary, winner.years, season);
                signings++;
            }
            Offer offer = place == 0 ? null : findOffer(player);
            if (offer == null || offer.status != OfferStatus.PENDING) continue;
            if (winner != null && winner.club == userClub) {
                offer.status = OfferStatus.ACCEPTED;
                offer.decisionMessage = player.getName() + " escolheu você entre " + ranking.size() + (ranking.size() == 1 ? " proposta: " : " propostas: ")
                    + years(offer.years) + " por " + formatMillions(offer.annualSalary) + "/ano.";
            } else if (winner != null) {
                offer.status = OfferStatus.REJECTED;
                offer.decisionMessage = player.getName() + " assinou com " + winner.club.getName() + " por " + formatMillions(winner.salary)
                    + "/ano. " + (hesitated ? "Gostou do seu projeto, mas achou o salário baixo." : "Sua proposta terminou em " + place + "º lugar.");
            } else if (hesitated) {
                counter(offer, getAskingSalary(player, userClub, offer.years), "Preferiu não assinar por esse valor. Pede "
                    + formatMillions(getAskingSalary(player, userClub, offer.years)) + "/ano.");
            } else {
                offer.status = OfferStatus.REJECTED;
                offer.decisionMessage = player.getName() + " não assinou com ninguém e segue no mercado.";
            }
            queueUserDecision(offer);
        }
        current.close();
        if (signings > 0) ClubNeedEvaluator.refreshLeagueStrategies(league, true);
        return signings;
    }

    private void sign(Player player, Club club, long salary, int years, int season) {
        player.transferTo(club);
        player.signContract(salary, years, getContractStartYear(season));
        player.setTradeBlockedDays(60);
        league.recordFreeAgencySigning(player, club, salary, years);
        freeAgents.remove(player);
    }

    // ---------------------------------------------------------------- o tempo para quem está sem clube

    /** Um dia sem clube: descansa e trata lesões por conta própria. */
    public void advanceFreeAgentDay() {
        for (Player player : freeAgents) {
            player.recover(1);
            player.recoverFromInjury(1);
            player.advanceRelapseWindowDay();
        }
    }

    /** Uma vez por ano, quem passou a temporada sem clube envelhece como os demais e pode se aposentar. */
    private void ageFreeAgents() {
        int season = league.getCurrentSeason();
        // Carreira antiga carregada no meio da Off Season: não dá para saber quem já fez aniversário.
        boolean unknown = agedSeason == 0;
        if (agedSeason == season) return;
        agedSeason = season;
        if (unknown) return;
        for (Player player : new ArrayList<>(freeAgents)) {
            player.recover(30);
            player.recoverFromInjury(30);
            player.setAge(player.getAge() + 1);
            player.forgetOldSalary();
            if (league.retireFreeAgent(player)) {
                freeAgents.remove(player);
                league.getFinancialSanctionFreeAgents().remove(player);
                favourites.remove(player.getId());
            }
        }
        giveUp();
    }

    /** Quem nunca jogou na WFL e ficou para trás na fila desiste da carreira; sem isso a lista só cresceria. */
    private void giveUp() {
        List<Player> hopefuls = new ArrayList<>();
        for (Player player : freeAgents)
            if (!isFavourite(player) && league.getHistory().getPlayerCareer(LeagueHistory.playerKey(player)) == null) hopefuls.add(player);
        hopefuls.sort(Comparator.comparingInt((Player player) -> player.getOverall() * 2 + player.getPotential() - player.getAge()).reversed()
            .thenComparing(Player::getName));
        for (int i = MARKET_TARGET_SIZE; i < hopefuls.size(); i++) freeAgents.remove(hopefuls.get(i));
    }

    public long getLuxuryTax(Club club, long projectedPayroll) {
        if (club == null) return 0L;
        return club.getFinance().getLuxuryTaxAmount(projectedPayroll);
    }

    public Offer findOffer(Player player) {
        if (player == null) return null;
        for (int i = userOffers.size() - 1; i >= 0; i--) {
            Offer offer = userOffers.get(i);
            if (offer.player == player) return offer;
        }
        return null;
    }

    public Submission submitOffer(Club club, Player player, long annualSalary, int years) {
        if (!SeasonCalendar.isFreeAgentSigningOpen(league)) {
            return new Submission(false, "Jogadores sem contrato só podem ser contratados até o início dos playoffs.", null);
        }
        if (club == null || player == null || !freeAgents.contains(player)) {
            return new Submission(false, "Este jogador não está mais disponível no mercado.", null);
        }
        if (club.getSquad().size() >= MAX_SQUAD_SIZE) {
            return new Submission(false, "O elenco já atingiu o limite de " + MAX_SQUAD_SIZE + " jogadores.", null);
        }
        Offer existing = findOffer(player);
        if (existing != null && existing.status == OfferStatus.PENDING && !SeasonCalendar.isOfferWindowOpen(league)) {
            return new Submission(false, "Já existe uma proposta aguardando resposta para " + player.getName() + ".", existing);
        }
        if (years < 1 || years > Player.MAX_CONTRACT_YEARS
            || annualSalary < getRequestedAnnualSalary(player) * PlayerNegotiation.INSULT_RATIO) {
            return new Submission(false, "Muito abaixo do mercado. Nem vou responder a isso.", null);
        }
        boolean bidding = SeasonCalendar.isOfferWindowOpen(league);
        if (bidding && club.getSquad().size() + getOfferWindow().by(club, player).size() >= MAX_SQUAD_SIZE) {
            return new Submission(false, "Suas propostas já ocupam todas as vagas do elenco. Retire uma para abordar outro jogador.", null);
        }
        long projectedPayroll = getProjectedPayroll(club, player, annualSalary);
        if (!club.getFinance().isWithinHardCap(projectedPayroll)) {
            return new Submission(false, "A proposta ultrapassaria o Hard Cap de "
                + formatMillions(club.getFinance().getHardCap()) + (bidding ? ", somada às suas outras ofertas." : "."), null);
        }

        int safeYears = clamp(years, 1, 5);
        Offer offer = new Offer(
            player,
            annualSalary,
            safeYears,
            getInterestStars(player, club),
            estimateAcceptanceChance(player, club, annualSalary, safeYears),
            estimateCompetingOffers(player, club)
        );
        if (bidding) {
            // Uma oferta por jogador: a nova toma o lugar da anterior.
            userOffers.removeIf(old -> old.player == player && old.status == OfferStatus.PENDING);
            userOffers.add(offer);
            getOfferWindow().put(new OfferWindow.Bid(player, club, annualSalary, safeYears, 0d));
            int place = getBidPlace(player, club);
            offer.decisionMessage = "Decide no dia " + SeasonCalendar.SIGNING_DAY + " de novembro.";
            return new Submission(true, "Sua proposta está em " + place + "º lugar na lista de " + player.getName()
                + ". Ele decide no dia " + SeasonCalendar.SIGNING_DAY + " de novembro, e até lá os outros clubes podem responder.", offer);
        }
        if (existing != null && existing.status == OfferStatus.COUNTER_OFFER && existing.contested) {
            offer.contested = true;
            offer.rivalClub = existing.rivalClub;
            offer.rivalSalary = existing.rivalSalary;
            offer.rivalYears = existing.rivalYears;
            offer.rivalScore = existing.rivalScore;
        }
        userOffers.add(offer);
        return new Submission(true, player.getName() + " recebeu sua proposta e responderá após o próximo avanço de dia.", offer);
    }

    /** Resolve as propostas pendentes quando o calendário avança. */
    public void processPendingOffers(Club userClub, int currentYear) {
        if (!SeasonCalendar.isFreeAgentSigningOpen(league)) return;
        runOfferWindow(userClub);
        if (SeasonCalendar.isOfferWindowOpen(league)) return;
        collectExpiredPlayers();
        expireCounters(currentYear);
        for (Offer offer : userOffers) {
            if (offer.status != OfferStatus.PENDING || !freeAgents.contains(offer.player)) continue;
            if (userClub == null || userClub.getSquad().size() >= MAX_SQUAD_SIZE) {
                offer.status = OfferStatus.REJECTED;
                offer.decisionMessage = "A proposta expirou porque o elenco atingiu o limite de jogadores.";
                queueUserDecision(offer);
                continue;
            }
            if (!userClub.getFinance().isWithinHardCap(getProjectedPayroll(userClub, offer.annualSalary))) {
                offer.status = OfferStatus.REJECTED;
                offer.decisionMessage = "A proposta expirou porque a folha atingiu o Hard Cap.";
                queueUserDecision(offer);
                continue;
            }

            int preferred = getPreferredYears(offer.player);
            PlayerNegotiation.Response negotiation = PlayerNegotiation.respond(
                session(offer.player, userClub), getRequestedAnnualSalary(offer.player), offer.annualSalary, offer.years,
                preferred, getInterestStars(offer.player, userClub),
                offer.player.getId() + ":" + userClub.getName() + ":" + currentYear
            );
            if (!negotiation.accepted) {
                if (negotiation.rejected) {
                    offer.status = OfferStatus.REJECTED;
                    offer.decisionMessage = negotiation.message;
                } else {
                    counter(offer, negotiation.salary, negotiation.message + " Pede " + formatMillions(negotiation.salary)
                        + "/ano por " + years(offer.years) + ".");
                }
                queueUserDecision(offer);
                continue;
            }

            if (!offer.contested) {
                offer.contested = true;
                AiOffer best = strongest(buildCompetitors(offer.player, userClub, random));
                // O gosto pessoal pesa uma vez só; depois disso a disputa é por números que o usuário conhece.
                double swing = randomSwing(random);
                offer.rivalScore = Math.max(MINIMUM_SCORE, best == null ? 0d : best.score) - swing;
                if (offer.annualSalary < salaryToMatch(offer.player, userClub, offer.years, offer.rivalScore)) {
                    long needed = salaryToMatch(offer.player, userClub, offer.years, offer.rivalScore);
                    boolean rival = best != null && best.score >= MINIMUM_SCORE;
                    if (rival) {
                        offer.rivalClub = best.club;
                        offer.rivalSalary = best.salary;
                        offer.rivalYears = best.years;
                    }
                    counter(offer, needed, rival
                        ? "Gostou da conversa, mas " + best.club.getName() + " ofereceu " + formatMillions(best.salary)
                            + "/ano por " + years(best.years) + ". Com " + formatMillions(needed) + "/ano ele escolhe você."
                        : "Quer algo a mais para apostar neste projeto: " + formatMillions(needed) + "/ano.");
                    queueUserDecision(offer);
                    continue;
                }
            } else if (offer.annualSalary < salaryToMatch(offer.player, userClub, offer.years, offer.rivalScore)) {
                if (offer.rivalClub != null) signWithRival(offer, currentYear);
                else {
                    long needed = salaryToMatch(offer.player, userClub, offer.years, offer.rivalScore);
                    counter(offer, needed, "Ainda espera " + formatMillions(needed) + "/ano para apostar neste projeto.");
                    queueUserDecision(offer);
                }
                continue;
            }

            sign(offer.player, userClub, offer.annualSalary, offer.years, currentYear);
            offer.status = OfferStatus.ACCEPTED;
            offer.decisionMessage = offer.player.getName() + " aceitou: " + years(offer.years) + " por " + formatMillions(offer.annualSalary) + "/ano.";
            queueUserDecision(offer);
        }
    }

    private void counter(Offer offer, long salary, String message) {
        offer.status = OfferStatus.COUNTER_OFFER;
        offer.counterAnnualSalary = salary;
        offer.counterYears = offer.years;
        offer.replyDays = REPLY_DAYS;
        offer.decisionMessage = message + " Espera sua resposta por " + REPLY_DAYS + " dias.";
    }

    /** Conta o prazo das contrapropostas; vencido ele, quem tinha outra proposta assina com o rival. */
    private void expireCounters(int currentYear) {
        for (Offer offer : new ArrayList<>(userOffers)) {
            if (offer.status != OfferStatus.COUNTER_OFFER || offer.replyDays <= 0
                || findOffer(offer.player) != offer || !freeAgents.contains(offer.player)) continue;
            if (--offer.replyDays == 0 && offer.rivalClub != null) signWithRival(offer, currentYear);
        }
    }

    private void signWithRival(Offer offer, int currentYear) {
        Club rival = offer.rivalClub;
        offer.status = OfferStatus.REJECTED;
        if (rival.getSquad().size() < MAX_SQUAD_SIZE && rival.getFinance().canAffordSalary(offer.rivalSalary)) {
            sign(offer.player, rival, offer.rivalSalary, offer.rivalYears, currentYear);
            offer.decisionMessage = offer.player.getName() + " assinou com " + rival.getName() + " por "
                + formatMillions(offer.rivalSalary) + "/ano. Sua oferta não cobriu a deles.";
        } else {
            offer.decisionMessage = offer.player.getName() + " perdeu a proposta de " + rival.getName() + " e continua livre.";
        }
        queueUserDecision(offer);
    }

    private static String years(int years) { return years + (years == 1 ? " ano" : " anos"); }

    private static AiOffer strongest(List<AiOffer> offers) {
        AiOffer best = null;
        for (AiOffer offer : offers) if (best == null || offer.score > best.score) best = offer;
        return best;
    }

    /** Salário que iguala uma nota de proposta. Um bom dinheiro sempre resolve: o teto é 25% acima do mercado. */
    private long salaryToMatch(Player player, Club club, int years, double target) {
        long requested = getRequestedAnnualSalary(player);
        double ratio = (target - scoreOffer(player, club, 0L, years, 0d)) / SALARY_WEIGHT;
        return (long) Math.ceil(requested * Math.max(0d, Math.min(1.25d, ratio)) / 1_000d) * 1_000L;
    }

    private PlayerNegotiation.Session session(Player player, Club club) {
        return player.negotiationSession(club, league.getCurrentSeason(), "FREE_AGENCY");
    }

    /** O que ele pede hoje por esta duração, já contando uma proposta rival em cima da mesa. */
    public long getAskingSalary(Player player, Club club, int years) {
        long asking = PlayerNegotiation.askingSalary(session(player, club), getRequestedAnnualSalary(player), years, getPreferredYears(player));
        if (SeasonCalendar.isOfferWindowOpen(league)) return Math.max(asking, getLeadingSalary(player, club, years));
        Offer offer = findOffer(player);
        return offer == null || !offer.contested || offer.status != OfferStatus.COUNTER_OFFER ? asking
            : Math.max(asking, salaryToMatch(player, club, years, offer.rivalScore));
    }

    public int getRoundsLeft(Player player, Club club) {
        return Math.max(0, PlayerNegotiation.MAX_ROUNDS - session(player, club).rounds);
    }

    private void queueUserDecision(Offer offer) {
        if (offer != null && !unshownUserDecisions.contains(offer)) {
            unshownUserDecisions.add(offer);
            league.postInboxMessage(new InboxMessage(
                "contract:" + java.util.UUID.randomUUID(), league.getCurrentDate(),
                "CONTRATOS", offer.getPlayer().getName() + " respondeu à proposta",
                offer.getDecisionMessage(), "FREE_AGENCY", offer.getPlayer().getId()));
        }
    }

    /**
     * Permite que as franquias da IA iniciem suas próprias negociações. Cada
     * clube realiza no máximo uma contratação por dia; reposições de elenco
     * têm prioridade e somente duas melhorias opcionais podem ocorrer em toda
     * a liga no mesmo avanço.
     */
    public int processAiFreeAgentSignings(Club userClub, int currentYear) {
        if (!SeasonCalendar.isFreeAgentSigningOpen(league)) return 0;
        // A IA participa da mesma janela que o usuário, inclusive antes do
        // draft. O calendário já bloqueia playoffs e expansões pendentes.

        int settled = runOfferWindow(userClub);
        if (settled > 0 || SeasonCalendar.isOfferWindowOpen(league)) return settled;

        collectExpiredPlayers();
        ensureMarketDepth();

        List<Club> candidates = new ArrayList<>(league.getClubs());
        Collections.shuffle(candidates, random);

        int signings = 0;
        int optionalSignings = 0;
        boolean offseason = "OFFSEASON".equals(league.getCurrentStage());

        for (Club club : candidates) {
            if (
                club == null ||
                club == userClub ||
                club.isUserControlled() ||
                club.getSquad().size() >= MAX_SQUAD_SIZE
            ) {
                continue;
            }

            boolean rosterDeficit = club.getSquad().size() < MIN_SQUAD_SIZE;
            boolean availabilityEmergency = countAvailablePlayers(club) < 18;
            boolean optionalUpgrade = offseason &&
                optionalSignings < 2 &&
                allowsOptionalSigning(club) &&
                random.nextDouble() < 0.28;

            if (!rosterDeficit && !availabilityEmergency && !optionalUpgrade) {
                continue;
            }

            Player target = selectAiFreeAgent(
                club,
                rosterDeficit || availabilityEmergency
            );
            if (target == null) continue;

            long salary = roundAnnual((long) (
                getRequestedAnnualSalary(target) *
                (0.94 + random.nextDouble() * 0.17)
            ));
            if (!club.getFinance().canAffordSalary(salary)) continue;

            int years = clamp(
                getPreferredYears(target) + random.nextInt(3) - 1,
                1,
                5
            );
            double offerScore = scoreOffer(
                target,
                club,
                salary,
                years,
                randomSwing(random)
            );
            if (offerScore < 52.0) continue;

            sign(target, club, salary, years, currentYear);
            signings++;

            if (!rosterDeficit && !availabilityEmergency) {
                optionalSignings++;
            }
        }

        if (signings > 0) ClubNeedEvaluator.refreshLeagueStrategies(league, true);
        return signings;
    }

    private Player selectAiFreeAgent(Club club, boolean mandatorySigning) {
        Player best = null;
        int bestScore = Integer.MIN_VALUE;
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(club);

        for (Player player : freeAgents) {
            if (
                player == null ||
                player.getCurrentClub() != null ||
                !player.canPlay() ||
                isWaitingForUser(player)
            ) {
                continue;
            }

            long requested = getRequestedAnnualSalary(player);
            if (!club.getFinance().canAffordSalary(requested)) continue;
            if (!mandatorySigning && !isMeaningfulUpgrade(club, player, phase)) {
                continue;
            }

            int score = targetValue(club, player, phase);

            if (best == null || score > bestScore) {
                best = player;
                bestScore = score;
            }
        }

        return best;
    }

    /** O quanto um clube quer o jogador, pelo momento da franquia e pelas lacunas do elenco. */
    private int targetValue(Club club, Player player, ClubNeedEvaluator.TeamPhase phase) {
        int score = rosterNeedScore(club, player);
        switch (phase) {
            case CONTENDER:
                score += player.getOverall() * 18 - player.getAge() * 2;
                break;
            case BUYER:
                score += player.getOverall() * 13 + player.getPotential() * 5;
                break;
            case REBUILDING:
                score += player.getPotential() * 15 - player.getAge() * 8;
                break;
            case SELLER:
            default:
                score += player.getOverall() * 8 + player.getPotential() * 4;
                break;
        }
        return score + getInterestStars(player, club) * 35;
    }

    private boolean isMeaningfulUpgrade(
        Club club,
        Player candidate,
        ClubNeedEvaluator.TeamPhase phase
    ) {
        int weakestOverall = Integer.MAX_VALUE;
        String candidateRole = role(candidate.getPosition());
        for (Player player : club.getSquad()) {
            if (candidateRole.equals(role(player.getPosition()))) {
                weakestOverall = Math.min(weakestOverall, player.getOverall());
            }
        }

        if (weakestOverall == Integer.MAX_VALUE) return true;
        if (phase == ClubNeedEvaluator.TeamPhase.REBUILDING) {
            return candidate.getAge() <= 24 &&
                candidate.getPotential() >= weakestOverall + 5;
        }
        return candidate.getOverall() >= weakestOverall + 4;
    }

    boolean allowsOptionalSigning(Club club) {
        return ClubNeedEvaluator.getTeamPhase(club) !=
            ClubNeedEvaluator.TeamPhase.SELLER;
    }

    private int countAvailablePlayers(Club club) {
        int available = 0;
        for (Player player : club.getSquad()) {
            if (player != null && player.canPlay()) available++;
        }
        return available;
    }

    /** Proposta sem resposta ou contraproposta dentro do prazo: ninguém atravessa a conversa. */
    private boolean isWaitingForUser(Player player) {
        Offer offer = findOffer(player);
        return offer != null && (offer.status == OfferStatus.PENDING
            || offer.status == OfferStatus.COUNTER_OFFER && offer.replyDays > 0);
    }

    private int getContractStartYear(int currentYear) {
        return currentYear + league.getContractSeason() - league.getCurrentSeason();
    }

    public static String formatMillions(long amount) { return Money.format(amount); }

    private List<AiOffer> buildCompetitors(Player player, Club userClub, Random random) {
        List<Club> candidates = new ArrayList<>();
        for (Club club : league.getClubs()) {
            if (club != userClub && club.getSquad().size() < MAX_SQUAD_SIZE) candidates.add(club);
        }
        Collections.shuffle(candidates, random);
        List<AiOffer> offers = new ArrayList<>();
        int limit = Math.min(estimateCompetingOffers(player, userClub), candidates.size());
        for (int index = 0; index < candidates.size() && offers.size() < limit; index++) {
            Club club = candidates.get(index);
            long salary = roundAnnual((long) (getRequestedAnnualSalary(player) * (0.88 + random.nextDouble() * 0.35)));
            int years = clamp(getPreferredYears(player) + random.nextInt(3) - 1, 1, 5);
            if (!club.getFinance().canAffordSalary(salary)) continue;
            double score = scoreOffer(player, club, salary, years, randomSwing(random));
            if (score >= 55.0 || offers.isEmpty()) offers.add(new AiOffer(club, salary, years, score));
        }
        return offers;
    }

    private int estimateCompetingOffers(Player player, Club userClub) {
        int interest = getInterestStars(player, userClub);
        int count = 1 + Math.max(0, player.getOverall() - 73) / 7 + (interest >= 4 ? 1 : 0);
        return clamp(count, 1, 4);
    }

    private double scoreOffer(Player player, Club club, long salary, int years, double randomFactor) {
        double requested = Math.max(1L, getRequestedAnnualSalary(player));
        double salaryScore = Math.min(1.30, salary / requested) * SALARY_WEIGHT;
        double durationScore = Math.max(0.0, 12.0 - Math.abs(years - getPreferredYears(player)) * 4.0);
        double reputationScore = club.getReputation() * 0.13;
        double interestScore = getInterestStars(player, club) * 3.6;
        double starterScore = getStarterChance(player, club) * 0.13;
        double teamStrengthScore = club.getOverall() * 0.09;
        return salaryScore + durationScore + reputationScore + interestScore + starterScore + teamStrengthScore + randomFactor;
    }

    /**
     * Libera os contratos vencidos no instante em que a liga entra na Off Season.
     * O método é idempotente para poder ser chamado pela transição e pela tela
     * de Free Agency sem duplicar atletas no mercado.
     */
    public int releaseExpiredContractsAtOffseasonStart() {
        if (league == null) return 0;
        if (!"OFFSEASON".equals(league.getCurrentStage())) {
            if (agedSeason == 0) agedSeason = -1; // Carreira antiga: o próximo aniversário já é conhecido.
            return 0;
        }

        // Antes de receber quem acabou de sair dos clubes, que já envelheceu com o elenco.
        ageFreeAgents();
        // AI clubs get the same contractual negotiation rules before losing their players.
        AiContractRenewalService.renewExpiringContracts(league);

        int released = 0;
        int year = league.getCurrentSeason();
        for (Club club : league.getClubs()) {
            List<Player> expired = new ArrayList<>();
            for (Player player : club.getSquad()) {
                if (player.isContractExpiringAtSeasonEnd(year)) {
                    expired.add(player);
                }
            }

            for (Player player : expired) {
                // A saída precisa limpar também a escalação e o mapa tático;
                // transferTo remove o vínculo e o elenco do clube de origem.
                club.getStartingXI().remove(player);
                club.getTacticsMap().entrySet().removeIf(entry -> entry.getValue() == player);
                player.transferTo(null);

                if (!freeAgents.contains(player)) {
                    freeAgents.add(player);
                    released++;
                }
            }
        }
        return released;
    }

    private void collectExpiredPlayers() {
        if (league != null) addUndraftedFreeAgents(league.getFinancialSanctionFreeAgents());
        releaseExpiredContractsAtOffseasonStart();
    }

    /**
     * Barreira obrigatória para a virada de temporada. Todos os clubes,
     * inclusive o controlado pelo usuário, entram na temporada com 23–26
     * atletas. A Free Agency cobre qualquer lacuna que reste após as trocas
     * e negociações da Off Season.
     */
    public int enforceRosterLimitsForNewSeason() {
        if (league == null) return 0;

        collectExpiredPlayers();
        int moves = 0;

        // Elencos acima do teto liberam as opções menos necessárias ao mercado.
        for (Club club : league.getClubs()) {
            while (club.getSquad().size() > MAX_SQUAD_SIZE) {
                Player surplus = selectSurplusPlayer(club);
                if (surplus == null) break;
                releasePlayerToFreeAgency(club, surplus);
                moves++;
            }
        }

        // A cada clube com déficit, garante mercado suficiente e contrata uma
        // opção que prioriza a posição mais carente.
        for (Club club : league.getClubs()) {
            while (club.getSquad().size() < MIN_SQUAD_SIZE) {
                ensureMarketDepth();
                Player signing = selectBestRosterFill(club);
                if (signing == null) break;

                signing.transferTo(club);
                signing.signContract(
                    getRequestedAnnualSalary(signing),
                    Math.max(1, getPreferredYears(signing)),
                    getContractStartYear(league.getCurrentSeason())
                );
                signing.setTradeBlockedDays(60);
                league.recordFreeAgencySigning(signing, club, signing.getAnnualSalary(), signing.getContractYears());
                freeAgents.remove(signing);
                moves++;
            }
        }
        // Quem fica sem clube também começa o ano com a ficha limpa.
        for (Player player : freeAgents) player.resetSeasonStats();

        return moves;
    }

    private void releasePlayerToFreeAgency(Club club, Player player) {
        if (club == null || player == null) return;
        club.getStartingXI().remove(player);
        club.getTacticsMap().entrySet().removeIf(entry -> entry.getValue() == player);
        player.transferTo(null);
        if (!freeAgents.contains(player)) freeAgents.add(player);
    }

    private Player selectBestRosterFill(Club club) {
        Player best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Player candidate : freeAgents) {
            if (candidate == null || candidate.getCurrentClub() != null) continue;
            int score = rosterNeedScore(club, candidate);
            if (
                best == null ||
                score > bestScore ||
                (score == bestScore && candidate.getOverall() > best.getOverall())
            ) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    private Player selectSurplusPlayer(Club club) {
        Player surplus = null;
        int highestReleaseScore = Integer.MIN_VALUE;

        for (Player player : club.getSquad()) {
            int roleCount = countRole(club, role(player.getPosition()));
            int target = targetRoleCount(role(player.getPosition()));
            int releaseScore = Math.max(0, roleCount - target) * 1_000
                - player.getOverall() * 10
                + player.getAge();

            if (surplus == null || releaseScore > highestReleaseScore) {
                surplus = player;
                highestReleaseScore = releaseScore;
            }
        }
        return surplus;
    }

    private int rosterNeedScore(Club club, Player candidate) {
        String candidateRole = role(candidate.getPosition());
        int deficit = Math.max(0, targetRoleCount(candidateRole) - countRole(club, candidateRole));
        return deficit * 1_000 + candidate.getOverall() * 10 + candidate.getPotential() - candidate.getAge();
    }

    private int countRole(Club club, String targetRole) {
        int count = 0;
        for (Player player : club.getSquad()) {
            if (targetRole.equals(role(player.getPosition()))) count++;
        }
        return count;
    }

    private int targetRoleCount(String role) {
        if ("GK".equals(role)) return 2;
        if ("DEF".equals(role)) return 8;
        if ("MID".equals(role)) return 7;
        return 6;
    }

    /** Mantém uma lista inicial de cinquenta nomes sem inflar a qualidade do mercado. */
    private void ensureMarketDepth() {
        int attempts = 0;
        while (freeAgents.size() < MARKET_TARGET_SIZE && attempts++ < 250) {
            Player player = createRandomFreeAgent(freeAgents.size());
            if (player != null) freeAgents.add(player);
        }
    }

    private Player createRandomFreeAgent(int marketIndex) {
        Position position = Position.values()[random.nextInt(Position.values().length)];
        int targetOverall = 54 + random.nextInt(17); // 54–70; margem segura até OVR 73.
        int age = 18 + random.nextInt(17);
        int variation = random.nextInt(7) - 3;
        int attack = clamp(targetOverall + variation, 35, 73);
        int passing = clamp(targetOverall + random.nextInt(7) - 3, 35, 73);
        int defense = clamp(targetOverall + random.nextInt(7) - 3, 35, 73);
        int physical = clamp(targetOverall + random.nextInt(7) - 3, 42, 73);
        int dribbling = clamp(targetOverall + random.nextInt(7) - 3, 35, 73);
        int goalkeeper = position == Position.GK
            ? clamp(targetOverall + random.nextInt(5) - 2, 50, 73)
            : 25;
        int potential = clamp(targetOverall + 4 + random.nextInt(15), 60, 88);

        String nationality = MARKET_NATIONALITIES[marketIndex % MARKET_NATIONALITIES.length];
        String name = NameGenerator.generateName(nationality, random);
        int nameAttempts = 0;
        while (containsFreeAgentNamed(name) && nameAttempts++ < 20) {
            name = NameGenerator.generateName(nationality, random);
        }
        if (containsFreeAgentNamed(name)) return null;

        Player player = new Player(
            name,
            nationality,
            position,
            null,
            age,
            new TechnicalAttributes(attack, passing, defense, physical, dribbling, goalkeeper),
            potential,
            LeagueEconomy.scale(7_000 + random.nextInt(16_000))
        );
        return player.getOverall() <= 73 ? player : null;
    }

    private boolean containsFreeAgentNamed(String name) {
        for (Player player : freeAgents) {
            if (player.getName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    boolean sameRole(Player first, Player second) {
        return first != null && second != null && role(first.getPosition()).equals(role(second.getPosition()));
    }

    private String role(String position) {
        if ("GK".equals(position)) return "GK";
        if (position != null && position.matches("CB|LB|RB|LWB|RWB")) return "DEF";
        if (position != null && position.matches("CDM|CM|CAM|LM|RM")) return "MID";
        return "ATT";
    }

    private static double randomSwing(Random random) {
        return -3.0 + random.nextDouble() * 6.0;
    }

    long roundAnnual(long amount) {
        return Math.max(LeagueEconomy.scale(120_000L), Math.round(amount / 10_000.0) * 10_000L);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class AiOffer {
        private final Club club;
        private final long salary;
        private final int years;
        private final double score;

        private AiOffer(Club club, long salary, int years, double score) {
            this.club = club;
            this.salary = salary;
            this.years = years;
            this.score = score;
        }
    }
}
