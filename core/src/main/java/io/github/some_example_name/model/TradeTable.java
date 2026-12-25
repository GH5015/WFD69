package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Conversa do usuário com a direção de outro clube. Usa a mesma régua de
 * {@link TradeNegotiator} e acrescenta o que a mesa precisa mostrar: por que o
 * clube respondeu assim, o que mudaria a resposta e quanta paciência resta.
 */
public final class TradeTable {
    private static final int MAX_REASONS = 4;
    /** Abaixo desta fração do valor exigido, a proposta soa como provocação. */
    private static final double INSULT = .40d;
    private static final double PRESS_FROM = .88d;

    private TradeTable() { }

    // =========================================================
    // RESPOSTA
    // =========================================================

    public static final class Reason {
        private final boolean positive;
        private final String text;
        private final double weight;

        private Reason(boolean positive, String text, double weight) {
            this.positive = positive;
            this.text = text;
            this.weight = weight;
        }

        public boolean isPositive() { return positive; }
        public String getText() { return text; }
    }

    /** Caminho pronto que o clube aceita, com o que muda em relação à proposta. */
    public static final class Idea {
        private final String title;
        private final String change;
        private final TradeOffer offer;

        private Idea(String title, String change, TradeOffer offer) {
            this.title = title;
            this.change = change;
            this.offer = offer;
        }

        public String getTitle() { return title; }
        public String getChange() { return change; }
        public TradeOffer getOffer() { return offer; }
    }

    public static final class Response {
        private final TradeDecision decision;
        private final List<Reason> reasons;
        private final List<Idea> ideas;
        private final int interest;
        private final int patience;
        private final int daysClosed;
        private final int pressChance;

        private Response(TradeDecision decision, List<Reason> reasons, List<Idea> ideas,
                         int interest, int patience, int daysClosed, int pressChance) {
            this.decision = decision;
            this.reasons = reasons;
            this.ideas = ideas;
            this.interest = interest;
            this.patience = patience;
            this.daysClosed = daysClosed;
            this.pressChance = pressChance;
        }

        public TradeDecision getDecision() { return decision; }
        public List<Reason> getReasons() { return reasons; }
        public List<Idea> getIdeas() { return ideas; }
        public int getInterest() { return interest; }
        public int getPatience() { return patience; }
        public int getDaysClosed() { return daysClosed; }
        /** Chance, em %, de o clube ceder se o usuário bater o pé; zero quando não cabe insistir. */
        public int getPressChance() { return pressChance; }
    }

    /** Apresenta a proposta. Recusas desgastam a paciência do clube. */
    public static Response present(League league, TradeOffer offer) {
        TradeDesk desk = league.getTradeDesk();
        Club club = offer.getTargetClub();
        Date today = league.getCurrentDate();
        if (desk.isClosed(club, today)) return closed(desk, club, today);

        int interest = interest(offer, league.getCurrentSeason());
        TradeDecision decision = TradeNegotiator.analyzeProposal(offer, league.getCurrentSeason());
        boolean valid = TradeRulesValidator.validateRules(offer, league).isValid;
        if (valid && decision.getStatus() == TradeDecision.Status.REJECTED) {
            desk.strike(club, today, ratio(offer, league.getCurrentSeason()) < INSULT ? 2 : 1);
        }
        boolean accepted = decision.getStatus() == TradeDecision.Status.ACCEPTED;
        List<Idea> ideas = accepted || desk.isClosed(club, today) ? Collections.<Idea>emptyList() : ideas(league, offer);
        return new Response(decision, reasons(offer, league.getCurrentSeason()), ideas, interest,
            desk.patience(club, today), desk.daysClosed(club, today),
            valid && !accepted ? pressChance(offer, league.getCurrentSeason()) : 0);
    }

    /** Bate o pé na proposta atual: o clube cede ou perde dois pontos de paciência. */
    public static boolean press(League league, TradeOffer offer, Random random) {
        Date today = league.getCurrentDate();
        TradeDesk desk = league.getTradeDesk();
        if (desk.isClosed(offer.getTargetClub(), today)
            || !TradeRulesValidator.validateRules(offer, league).isValid) return false;
        int chance = pressChance(offer, league.getCurrentSeason());
        if (chance > 0 && random.nextInt(100) < chance) return true;
        desk.strike(offer.getTargetClub(), today, 2);
        return false;
    }

    private static Response closed(TradeDesk desk, Club club, Date today) {
        int days = desk.daysClosed(club, today);
        return new Response(new TradeDecision(TradeDecision.Status.REJECTED,
            club.getName() + " deixou a mesa. Voltamos a conversar em " + days + (days == 1 ? " dia." : " dias."),
            0L, 0L, null), Collections.<Reason>emptyList(), Collections.<Idea>emptyList(), 0, 0, days, 0);
    }

    /** 0 a 100, em que 100 é exatamente o ponto de aceite. */
    public static int interest(TradeOffer offer, int season) {
        if (offer.getUserAssetCount() == 0 || offer.getTargetAssetCount() == 0) return 0;
        int score = (int) Math.floor(Math.min(1d, ratio(offer, season)) * 100d + 1e-6d);
        return isBlocked(offer) ? Math.min(45, score) : score;
    }

    /** Barreira que nenhum valor compensa: Hard Cap estourado ou estrela por rotação. */
    private static boolean isBlocked(TradeOffer offer) {
        return !offer.getTargetClub().getFinance().isWithinHardCap(TradeNegotiator.projectedPayroll(offer))
            || TradeNegotiator.violatesCornerstoneProtection(offer, TradeNegotiator.cornerstone(offer));
    }

    /** Valor recebido sobre o valor exigido. */
    private static double ratio(TradeOffer offer, int season) {
        long received = SmartTradeEvaluator.calculateTotalPerceivedValue(
            offer.getTargetClub(), offer.getUserPlayers(), offer.getUserPicks(), season);
        return received / Math.max(1d, required(offer, season));
    }

    private static double required(TradeOffer offer, int season) {
        return SmartTradeEvaluator.calculateTotalPerceivedValue(offer.getTargetClub(),
            offer.getTargetPlayers(), offer.getTargetPicks(), season) * TradeNegotiator.requiredRatio(offer);
    }

    private static int pressChance(TradeOffer offer, int season) {
        double ratio = ratio(offer, season);
        if (isBlocked(offer) || ratio < PRESS_FROM || ratio >= 1d) return 0;
        return (int) Math.round(20d + (ratio - PRESS_FROM) / (1d - PRESS_FROM) * 50d);
    }

    // =========================================================
    // MOTIVOS
    // =========================================================

    static List<Reason> reasons(TradeOffer offer, int season) {
        List<Reason> reasons = new ArrayList<>();
        Club club = offer.getTargetClub();
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(club);
        boolean rebuilding = phase == ClubNeedEvaluator.TeamPhase.REBUILDING;
        Map<String, Integer> needs = ClubNeedEvaluator.calculatePositionNeeds(club);

        if (!club.getFinance().isWithinHardCap(TradeNegotiator.projectedPayroll(offer))) {
            reasons.add(new Reason(false, "Os salários que chegam estouram o nosso Hard Cap.", 100d));
        } else if (TradeNegotiator.projectedPayroll(offer) > club.getFinance().getLuxuryTaxThreshold()) {
            reasons.add(new Reason(false, "A troca nos deixa na Luxury Tax, e isso encarece o negócio.", 40d));
        }
        Player cornerstone = TradeNegotiator.cornerstone(offer);
        if (TradeNegotiator.violatesCornerstoneProtection(offer, cornerstone)) {
            reasons.add(new Reason(false, cornerstone.getName()
                + " só sai por outra estrela ou por uma escolha alta de 1ª rodada.", 95d));
        }

        for (Player player : offer.getTargetPlayers()) {
            if (TradeRosterImpactEvaluator.isUntouchable(club, player)) {
                reasons.add(new Reason(false, player.getName() + " é o rosto do projeto: o preço dele é maior.", 60d));
            } else if (TradeRosterImpactEvaluator.getLineupImpactPremium(club, player) >= 1.20d) {
                int replacement = TradeRosterImpactEvaluator.getExpectedReplacementOverall(club, player);
                reasons.add(new Reason(false, replacement > 0
                    ? "Sem " + player.getName() + " (" + player.getOverall() + "), o reserva da posição é " + replacement + "."
                    : "Não temos quem substitua " + player.getName() + ".", 50d));
            } else if (ClubNeedEvaluator.calculateNeedAfterRemoving(club, player) <= 2) {
                reasons.add(new Reason(true, "Estamos bem servidos de " + player.getPosition()
                    + " mesmo sem " + player.getName() + ".", 25d));
            }
        }

        for (Player player : offer.getUserPlayers()) {
            int need = needs.getOrDefault(player.getPosition(), 3);
            if (need >= 4) reasons.add(new Reason(true, player.getName() + " resolve a nossa carência de "
                + player.getPosition() + ".", 45d + need));
            else if (need <= 2) reasons.add(new Reason(false, "Já temos opções de " + player.getPosition() + ": "
                + player.getName() + " vale menos para nós.", 48d - need));
            if (rebuilding && player.getAge() >= 29) {
                reasons.add(new Reason(false, "Estamos em reconstrução; " + player.getName() + " (" + player.getAge()
                    + " anos) não acompanha o projeto.", 46d));
            } else if (rebuilding && player.getAge() <= 23) {
                reasons.add(new Reason(true, player.getName() + " tem a idade do nosso projeto.", 30d));
            } else if (phase == ClubNeedEvaluator.TeamPhase.CONTENDER && player.getAge() <= 21 && player.getOverall() < 76) {
                reasons.add(new Reason(false, "Brigamos pelo título agora; " + player.getName() + " ainda é uma promessa.", 42d));
            }
            if (player.getRemainingContractYears(season) <= 1) {
                reasons.add(new Reason(false, "O contrato de " + player.getName() + " está no fim.", 28d));
            }
        }
        if (offer.getUserPlayers().size() >= 3) {
            reasons.add(new Reason(false, "Quantidade não substitui qualidade: cada jogador a mais pesa menos.", 38d));
        }
        if (!offer.getUserPicks().isEmpty()) {
            if (rebuilding || phase == ClubNeedEvaluator.TeamPhase.SELLER) {
                reasons.add(new Reason(true, "Escolhas de Draft são o que mais procuramos.", 36d));
            } else {
                reasons.add(new Reason(false, "Queremos ganhar já: escolhas de Draft valem menos aqui.", 34d));
            }
        }
        reasons.sort(Comparator.comparingDouble((Reason reason) -> reason.weight).reversed());
        return new ArrayList<>(reasons.subList(0, Math.min(MAX_REASONS, reasons.size())));
    }

    // =========================================================
    // O QUE FARIA DAR CERTO
    // =========================================================

    /**
     * Até três caminhos que o clube aceita na hora: somar escolha de Draft, somar
     * jogador e pedir menos. Cada um é o mais barato do seu tipo para o usuário.
     */
    public static List<Idea> ideas(League league, TradeOffer offer) {
        return TradeValueCache.during(league.getCurrentSeason(), () -> findIdeas(league, offer));
    }

    private static List<Idea> findIdeas(League league, TradeOffer offer) {
        List<Idea> ideas = new ArrayList<>();
        if (offer.getTargetAssetCount() == 0) return ideas;
        Search search = new Search(league, offer);

        TradeOffer picks = search.cheapest(search.picks);
        if (picks != null) ideas.add(new Idea("SOME ESCOLHA DE DRAFT", added(offer, picks), picks));
        TradeOffer players = search.cheapest(search.players);
        if (players != null) ideas.add(new Idea("SOME JOGADOR", added(offer, players), players));
        if (ideas.isEmpty()) {
            List<Object> everything = new ArrayList<>(search.picks);
            everything.addAll(search.players);
            TradeOffer mixed = search.cheapest(everything);
            if (mixed != null) ideas.add(new Idea("PACOTE COMPLETO", added(offer, mixed), mixed));
        }
        Idea smaller = search.askForLess();
        if (smaller != null) ideas.add(smaller);
        return ideas;
    }

    private static String added(TradeOffer before, TradeOffer after) {
        List<String> names = new ArrayList<>();
        for (Player player : after.getUserPlayers()) if (!before.getUserPlayers().contains(player)) names.add(describe(player));
        for (DraftPick pick : after.getUserPicks()) if (!before.getUserPicks().contains(pick)) names.add(describe(pick));
        return "+ " + String.join("  +  ", names);
    }

    public static String describe(Player player) {
        return player.getName() + " (" + player.getPosition() + " " + player.getOverall() + ")";
    }

    public static String describe(DraftPick pick) {
        Club origin = pick.getOriginalOwner();
        return pick.getRound() + "ª rodada de " + pick.getYear() + (origin == null ? "" : " (" + origin.getName() + ")");
    }

    private static final class Search {
        private final League league;
        private final TradeOffer offer;
        private final int season;
        private final Map<Object, Long> theirs = new IdentityHashMap<>();
        private final Map<Object, Long> mine = new IdentityHashMap<>();
        private final List<Object> players = new ArrayList<>();
        private final List<Object> picks = new ArrayList<>();

        private Search(League league, TradeOffer offer) {
            this.league = league;
            this.offer = offer;
            this.season = league.getCurrentSeason();
            Club user = offer.getUserClub();
            for (Player player : user.getSquad()) {
                if (offer.getUserPlayers().contains(player) || player.isFreeAgent(season)
                    || player.getTradeBlockedDays() > 0) continue;
                players.add(player);
            }
            for (DraftPick pick : user.getDraftPicks()) {
                if (pick == null || pick.getCurrentOwner() != user || offer.getUserPicks().contains(pick)
                    || !pick.isAvailableForTrade(league)) continue;
                picks.add(pick);
            }
            for (Object asset : players) remember(asset);
            for (Object asset : picks) remember(asset);
            for (Player player : offer.getUserPlayers()) remember(player);
            for (DraftPick pick : offer.getUserPicks()) remember(pick);
        }

        private void remember(Object asset) {
            theirs.put(asset, value(offer.getTargetClub(), asset));
            mine.put(asset, value(offer.getUserClub(), asset));
        }

        private long value(Club club, Object asset) {
            return asset instanceof Player
                ? SmartTradeEvaluator.getPerceivedPlayerValue(club, (Player) asset, season)
                : DraftPickEvaluator.getPerceivedPickValue(club, (DraftPick) asset, season);
        }

        /** Menor custo para o usuário entre somar um ou dois ativos do conjunto. */
        private TradeOffer cheapest(List<Object> pool) {
            double required = required(offer, season);
            List<Object[]> options = new ArrayList<>();
            for (int first = 0; first < pool.size(); first++) {
                consider(options, required, pool.get(first));
                for (int second = first + 1; second < pool.size(); second++) {
                    consider(options, required, pool.get(first), pool.get(second));
                }
            }
            options.sort(Comparator.comparingLong(this::cost));
            // Regras e salários só são conferidos nos mais baratos.
            for (int index = 0; index < Math.min(400, options.size()); index++) {
                TradeOffer candidate = copy();
                for (Object asset : options.get(index)) give(candidate, asset);
                if (accepted(candidate)) return candidate;
            }
            return null;
        }

        private void consider(List<Object[]> options, double required, Object... extra) {
            if (offer.getUserAssetCount() + extra.length > TradeOffer.MAX_ASSETS_PER_SIDE) return;
            List<Long> playerValues = new ArrayList<>(), pickValues = new ArrayList<>();
            for (Player player : offer.getUserPlayers()) playerValues.add(theirs.get(player));
            for (DraftPick pick : offer.getUserPicks()) pickValues.add(theirs.get(pick));
            for (Object asset : extra) (asset instanceof Player ? playerValues : pickValues).add(theirs.get(asset));
            if (SmartTradeEvaluator.combineValues(playerValues, pickValues) >= required) options.add(extra);
        }

        private long cost(Object[] assets) {
            long total = 0L;
            for (Object asset : assets) total += mine.get(asset);
            return total;
        }

        /** Retira um pedido ou troca o principal por um nome mais acessível da mesma posição. */
        private Idea askForLess() {
            if (offer.getUserAssetCount() == 0) return null;
            Idea best = null;
            long bestValue = -1L;
            if (offer.getTargetAssetCount() > 1) {
                List<Object> asked = new ArrayList<>(offer.getTargetPlayers());
                asked.addAll(offer.getTargetPicks());
                for (Object asset : asked) {
                    TradeOffer candidate = copy();
                    if (asset instanceof Player) candidate.removePlayerToReceive((Player) asset);
                    else candidate.removePickToReceive((DraftPick) asset);
                    long value = received(candidate);
                    if (value > bestValue && accepted(candidate)) {
                        bestValue = value;
                        best = new Idea("PEÇA MENOS", "Sem " + (asset instanceof Player
                            ? describe((Player) asset) : describe((DraftPick) asset)), candidate);
                    }
                }
            }
            Player wanted = TradeNegotiator.cornerstone(offer);
            if (best != null || wanted == null) return best;
            for (Player other : offer.getTargetClub().getSquad()) {
                if (offer.getTargetPlayers().contains(other) || !other.getPosition().equals(wanted.getPosition())
                    || other.isFreeAgent(season) || other.getTradeBlockedDays() > 0) continue;
                TradeOffer candidate = copy();
                candidate.removePlayerToReceive(wanted);
                candidate.addPlayerToReceive(other);
                long value = received(candidate);
                if (value > bestValue && accepted(candidate)) {
                    bestValue = value;
                    best = new Idea("LEVE OUTRO NOME", describe(other) + " no lugar de " + wanted.getName(), candidate);
                }
            }
            return best;
        }

        private long received(TradeOffer candidate) {
            return SmartTradeEvaluator.calculateTotalPerceivedValue(candidate.getUserClub(),
                candidate.getTargetPlayers(), candidate.getTargetPicks(), season);
        }

        private boolean accepted(TradeOffer candidate) {
            return !isBlocked(candidate) && TradeRulesValidator.validateRules(candidate, league).isValid
                && ratio(candidate, season) >= 1d
                && TradeNegotiator.analyzeProposal(candidate, season).getStatus() == TradeDecision.Status.ACCEPTED;
        }

        private TradeOffer copy() {
            TradeOffer copy = new TradeOffer(offer.getUserClub(), offer.getTargetClub());
            offer.getUserPlayers().forEach(copy::addPlayerToGive);
            offer.getUserPicks().forEach(copy::addPickToGive);
            offer.getTargetPlayers().forEach(copy::addPlayerToReceive);
            offer.getTargetPicks().forEach(copy::addPickToReceive);
            return copy;
        }

        private static void give(TradeOffer offer, Object asset) {
            if (asset instanceof Player) offer.addPlayerToGive((Player) asset);
            else offer.addPickToGive((DraftPick) asset);
        }
    }
}
