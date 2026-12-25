package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Janela de propostas que abre a Free Agency: por alguns dias todos os clubes fazem ofertas à
 * vista de todos e ninguém assina. No dia das assinaturas cada jogador escolhe a melhor.
 */
public final class OfferWindow implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    /** Até quanto da pedida um clube da IA pode chegar: sorteado por oferta entre os dois limites. */
    static final double LOWEST_CEILING = 1d, HIGHEST_CEILING = 1.25d;
    /** Chance de um clube que perdeu a dianteira voltar com uma oferta maior no dia seguinte. */
    static final double RAISE_CHANCE = .6d;
    /** Uma oferta coberta precisa ser superada por esta folga na nota do jogador. */
    static final double LEAD = .25d;
    private static final int MOST_BIDS = 8;

    public static final class Bid implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        final Player player;
        final Club club;
        long salary;
        int years;
        double ceiling;
        boolean raised;

        Bid(Player player, Club club, long salary, int years, double ceiling) {
            this.player = player;
            this.club = club;
            this.salary = salary;
            this.years = years;
            this.ceiling = ceiling;
        }

        public Player getPlayer() { return player; }
        public Club getClub() { return club; }
        public long getAnnualSalary() { return salary; }
        public int getYears() { return years; }
        /** O clube aumentou a oferta no último avanço de dia. */
        public boolean isRaised() { return raised; }
    }

    /** O que um jogador disputado decidiu no dia das assinaturas; sem clube quando ninguém o convenceu. */
    public static final class Decision implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final Player player;
        private final Club club;
        private final long salary;
        private final int years, bids, userPlace;

        Decision(Player player, Club club, long salary, int years, int bids, int userPlace) {
            this.player = player;
            this.club = club;
            this.salary = salary;
            this.years = years;
            this.bids = bids;
            this.userPlace = userPlace;
        }

        public Player getPlayer() { return player; }
        public Club getClub() { return club; }
        public long getAnnualSalary() { return salary; }
        public int getYears() { return years; }
        public int getBids() { return bids; }
        /** Colocação da oferta do usuário na disputa, ou 0 se ele não participou. */
        public int getUserPlace() { return userPlace; }
    }

    final int season;
    /** Último dia já processado; 0 antes da abertura. */
    int lastDay;
    boolean decided, seen;
    private final Map<String, List<Bid>> bids = new HashMap<>();
    private final List<Decision> decisions = new ArrayList<>();

    OfferWindow(int season) { this.season = season; }

    public boolean isDecided() { return decided; }
    public List<Decision> getDecisions() { return Collections.unmodifiableList(decisions); }

    List<Bid> of(Player player) {
        List<Bid> found = player == null ? null : bids.get(player.getId());
        return found == null ? Collections.<Bid>emptyList() : found;
    }

    Bid of(Player player, Club club) {
        for (Bid bid : of(player)) if (bid.club == club) return bid;
        return null;
    }

    /** Ofertas da melhor para a pior aos olhos do jogador. */
    List<Bid> ranking(Player player, FreeAgencyService market) {
        final Map<Bid, Double> scores = new HashMap<>();
        List<Bid> ranked = new ArrayList<>(of(player));
        for (Bid bid : ranked) scores.put(bid, market.scoreOf(bid));
        ranked.sort((first, second) -> Double.compare(scores.get(second), scores.get(first)));
        return ranked;
    }

    List<Bid> by(Club club, Player except) {
        List<Bid> own = new ArrayList<>();
        for (List<Bid> list : bids.values()) for (Bid bid : list) if (bid.club == club && bid.player != except) own.add(bid);
        return own;
    }

    static long committed(List<Bid> own) {
        long total = 0L;
        for (Bid bid : own) total += bid.salary;
        return total;
    }

    void put(Bid bid) {
        remove(bid.player, bid.club);
        bids.computeIfAbsent(bid.player.getId(), key -> new ArrayList<>()).add(bid);
    }

    void remove(Player player, Club club) {
        List<Bid> list = bids.get(player.getId());
        if (list == null) return;
        list.removeIf(bid -> bid.club == club);
        if (list.isEmpty()) bids.remove(player.getId());
    }

    // ---------------------------------------------------------------- clubes da IA

    /** Um dia de leilão: quem foi superado aumenta ou desiste, e as vagas livres viram novas ofertas. */
    void bidDay(FreeAgencyService market, List<Club> clubs, Random random) {
        dropSigned();
        raise(market, random, lastDay > 0);
        for (Club club : clubs) openBids(market, club, random);
    }

    private void dropSigned() {
        for (List<Bid> list : new ArrayList<>(bids.values())) {
            Player player = list.get(0).player;
            if (player.getCurrentClub() != null) bids.remove(player.getId());
        }
    }

    /** Última resposta dos rivais antes das assinaturas: aqui ninguém mais desiste nem entra. */
    void lastWord(FreeAgencyService market, Random random) {
        dropSigned();
        raise(market, random, false);
    }

    private void raise(FreeAgencyService market, Random random, boolean mayQuit) {
        for (List<Bid> list : new ArrayList<>(bids.values())) {
            Player player = list.get(0).player;
            List<Bid> order = new ArrayList<>(list);
            Collections.shuffle(order, random);
            for (Bid bid : order) {
                bid.raised = false;
                if (market.isUser(bid.club)) continue;
                Bid leader = ranking(player, market).get(0);
                if (leader == bid) continue;
                long needed = market.salaryToBeat(player, bid.club, bid.years, market.scoreOf(leader));
                boolean reaches = needed > 0L && needed <= market.getRequestedAnnualSalary(player) * bid.ceiling
                    && market.budgetFor(bid.club, player) >= needed;
                if (reaches && random.nextDouble() < RAISE_CHANCE) {
                    bid.salary = Math.max(bid.salary, needed);
                    bid.raised = true;
                } else if (!reaches && mayQuit && random.nextDouble() < .45d) remove(player, bid.club);
            }
        }
    }

    private void openBids(FreeAgencyService market, Club club, Random random) {
        List<Bid> own = by(club, null);
        int size = club.getSquad().size(), deficit = TradeRulesValidator.MIN_ROSTER_SIZE - size;
        boolean mandatory = deficit > 0;
        int wanted = mandatory ? Math.min(MOST_BIDS, deficit + 2) : market.allowsOptionalSigning(club) ? 3 : 1;
        wanted = Math.min(wanted, TradeRulesValidator.MAX_ROSTER_SIZE - size) - own.size();
        if (wanted <= 0) return;
        final Map<Player, Integer> values = market.windowTargets(club, mandatory);
        while (wanted-- > 0 && !values.isEmpty()) {
            Player best = null;
            int bestValue = 0;
            for (Map.Entry<Player, Integer> entry : values.entrySet()) {
                // Uma posição já atendida por outra oferta, ou um jogador muito disputado, perde a vez.
                int value = entry.getValue() - of(entry.getKey()).size() * 80;
                for (Bid bid : own) if (market.sameRole(bid.player, entry.getKey())) value -= 600;
                if (best == null || value > bestValue) { best = entry.getKey(); bestValue = value; }
            }
            values.remove(best);
            if (of(best, club) != null) { wanted++; continue; }
            long salary = market.roundAnnual((long) (market.getRequestedAnnualSalary(best) * (.92d + random.nextDouble() * .12d)));
            if (market.budgetFor(club, best) < salary) { wanted++; continue; }
            int years = Math.max(1, Math.min(Player.MAX_CONTRACT_YEARS, market.getPreferredYears(best) + random.nextInt(3) - 1));
            Bid bid = new Bid(best, club, salary, years,
                LOWEST_CEILING + random.nextDouble() * (HIGHEST_CEILING - LOWEST_CEILING));
            put(bid);
            own.add(bid);
        }
    }

    // ---------------------------------------------------------------- dia das assinaturas

    /** Jogadores disputados, do melhor para o pior. */
    List<Player> disputed() {
        List<Player> players = new ArrayList<>();
        for (List<Bid> list : bids.values()) players.add(list.get(0).player);
        players.sort((first, second) -> first.getOverall() != second.getOverall()
            ? Integer.compare(second.getOverall(), first.getOverall()) : first.getName().compareTo(second.getName()));
        return players;
    }

    void record(Decision decision) { decisions.add(decision); }

    void close() {
        decided = true;
        bids.clear();
    }
}
