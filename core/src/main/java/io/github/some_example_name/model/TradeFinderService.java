package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Procura propostas prontas envolvendo um ativo escolhido pelo usuário.
 * Todas as sugestões passam pelas mesmas regras, cap e avaliação da Central.
 */
public final class TradeFinderService {
    private static final int DEFAULT_LIMIT = 10;

    private TradeFinderService() {
    }

    public static List<Result> findForPlayer(
        League league,
        Club userClub,
        Player player
    ) {
        if (player == null) return new ArrayList<>();
        if (league == null) return new ArrayList<>();
        return TradeValueCache.during(league.getCurrentSeason(), () -> find(league, userClub, player, null, DEFAULT_LIMIT));
    }

    public static List<Result> findForPick(
        League league,
        Club userClub,
        DraftPick pick
    ) {
        if (pick == null) return new ArrayList<>();
        if (league == null) return new ArrayList<>();
        return TradeValueCache.during(league.getCurrentSeason(), () -> find(league, userClub, null, pick, DEFAULT_LIMIT));
    }

    /**
     * Procura trocas que envolvam todos os ativos escolhidos ao mesmo tempo.
     * Os do usuário entram no que ele envia; os de um outro clube, no que ele
     * recebe. A busca completa os lados até {@link TradeOffer#MAX_ASSETS_PER_SIDE}.
     *
     * @return vazio se houver ativos de mais de um clube além do usuário
     */
    public static List<Result> findForPackage(
        League league,
        Club userClub,
        List<Player> players,
        List<DraftPick> picks
    ) {
        if (league == null || userClub == null || players.size() + picks.size() == 0) return new ArrayList<>();
        if (players.size() + picks.size() == 1) {
            return players.isEmpty() ? findForPick(league, userClub, picks.get(0)) : findForPlayer(league, userClub, players.get(0));
        }
        return TradeValueCache.during(league.getCurrentSeason(), () -> findPackage(league, userClub, players, picks));
    }

    private static List<Result> findPackage(League league, Club userClub, List<Player> players, List<DraftPick> picks) {
        List<Asset> sent = new ArrayList<>(), wanted = new ArrayList<>();
        Club target = null;
        List<Asset> chosen = new ArrayList<>();
        for (Player player : players) chosen.add(new Asset(player, null));
        for (DraftPick pick : picks) chosen.add(new Asset(null, pick));
        for (Asset asset : chosen) {
            Club owner = asset.player != null ? resolvePlayerOwner(league, asset.player) : asset.pick.getCurrentOwner();
            if (owner == null) return new ArrayList<>();
            if (owner == userClub) {
                sent.add(asset);
                continue;
            }
            if (target != null && target != owner) return new ArrayList<>();
            target = owner;
            wanted.add(asset);
        }

        List<Result> matches = new ArrayList<>();
        List<Asset> userPool = wanted.isEmpty() ? new ArrayList<>() : eligibleAssets(userClub, league);
        for (Club partner : league.getClubs()) {
            if (partner == null || partner == userClub || target != null && partner != target) continue;
            if (!SeasonCalendar.isTradeWindowOpen(league, userClub)
                || !SeasonCalendar.isTradeWindowOpen(league, partner)) continue;
            // Quem só quer contratar completa com o que é seu; pedir mais do outro clube fugiria do pedido.
            List<Asset> partnerPool = sent.isEmpty() ? new ArrayList<>() : eligibleAssets(partner, league);
            for (Package candidate : completePackages(league, userClub, partner, sent, wanted, userPool, partnerPool)) {
                evaluateOffer(matches, league, candidate.toOffer(userClub, partner),
                    wanted.isEmpty() ? .82d : .62d, !wanted.isEmpty());
            }
        }
        return best(matches, DEFAULT_LIMIT, wanted.isEmpty() ? 2 : DEFAULT_LIMIT);
    }

    private static final int PACKAGE_BEAM = 24;
    private static final int PACKAGES_PER_CLUB = 20;

    /**
     * Acrescenta um ativo por vez, guardando só os pacotes mais equilibrados de
     * cada rodada. Testar todas as combinações de cinco peças seria inviável;
     * aqui apenas os melhores seguem para as regras e a avaliação completas.
     */
    private static List<Package> completePackages(
        League league,
        Club userClub,
        Club partner,
        List<Asset> sent,
        List<Asset> wanted,
        List<Asset> userPool,
        List<Asset> partnerPool
    ) {
        int season = league.getCurrentSeason();
        Map<Object, long[]> values = new HashMap<>();
        for (List<Asset> list : java.util.Arrays.asList(sent, wanted, userPool, partnerPool)) {
            for (Asset asset : list) {
                if (!values.containsKey(asset.key())) {
                    values.put(asset.key(), new long[]{asset.valueFor(userClub, season), asset.valueFor(partner, season)});
                }
            }
        }
        double minimumReturn = wanted.isEmpty() ? .82d : .62d;
        // Só com ativos do usuário na mesa, o outro clube precisa aceitar sem pedir mais nada.
        double minimumPartner = wanted.isEmpty() ? 1d : .65d;

        List<Package> beam = new ArrayList<>();
        beam.add(new Package(sent, wanted, userClub, partner, values));
        List<Package> complete = new ArrayList<>();
        Set<Set<Object>> seen = new HashSet<>();
        while (!beam.isEmpty()) {
            List<Package> next = new ArrayList<>();
            for (Package current : beam) {
                if (current.isPlayable(minimumReturn, minimumPartner)) complete.add(current);
                for (int side = 0; side < 2; side++) {
                    boolean userSide = side == 0;
                    if ((userSide ? current.sent : current.received).size() >= TradeOffer.MAX_ASSETS_PER_SIDE) continue;
                    for (Asset asset : userSide ? userPool : partnerPool) {
                        if (current.contains(asset)) continue;
                        Set<Object> keys = current.keys();
                        keys.add(asset.key());
                        if (!seen.add(keys)) continue;
                        next.add(current.with(asset, userSide));
                    }
                }
            }
            next.sort(Comparator.comparingDouble(candidate -> candidate.cost));
            beam = new ArrayList<>(next.subList(0, Math.min(PACKAGE_BEAM, next.size())));
        }
        complete.sort(Comparator.comparingDouble(candidate -> candidate.cost));
        return complete.subList(0, Math.min(PACKAGES_PER_CLUB, complete.size()));
    }

    /** Rascunho de troca com os valores já somados, para comparar muitos rapidamente. */
    private static final class Package {
        private final List<Asset> sent, received;
        private final Club userClub, partner;
        private final Map<Object, long[]> values;
        private final double userRatio, partnerRatio, cost;
        private final int rosterGap;

        private Package(List<Asset> sent, List<Asset> received, Club userClub, Club partner, Map<Object, long[]> values) {
            this.sent = sent;
            this.received = received;
            this.userClub = userClub;
            this.partner = partner;
            this.values = values;
            userRatio = ratio(total(received, 0), total(sent, 0));
            partnerRatio = ratio(total(sent, 1), total(received, 1));
            int change = playersIn(received) - playersIn(sent);
            rosterGap = outside(userClub.getSquad().size() + change) + outside(partner.getSquad().size() - change);
            // Um elenco fora do limite ainda pode ser acertado pela próxima peça; por isso só pesa.
            cost = Math.abs(Math.log(partnerRatio)) + Math.max(0d, -Math.log(userRatio)) * .5d
                + rosterGap * .22d + (sent.size() + received.size()) * .015d;
        }

        private static double ratio(long gained, long given) {
            return Math.max(.01d, Math.min(100d, Math.max(1L, gained) / (double) Math.max(1L, given)));
        }

        private long total(List<Asset> assets, int viewer) {
            List<Long> players = new ArrayList<>(), picks = new ArrayList<>();
            for (Asset asset : assets) (asset.player != null ? players : picks).add(values.get(asset.key())[viewer]);
            return SmartTradeEvaluator.combineValues(players, picks);
        }

        private static int playersIn(List<Asset> assets) {
            int amount = 0;
            for (Asset asset : assets) if (asset.player != null) amount++;
            return amount;
        }

        private static int outside(int roster) {
            return Math.max(0, TradeRulesValidator.MIN_ROSTER_SIZE - roster)
                + Math.max(0, roster - TradeRulesValidator.MAX_ROSTER_SIZE);
        }

        private boolean isPlayable(double minimumReturn, double minimumPartner) {
            return !sent.isEmpty() && !received.isEmpty() && rosterGap == 0
                && userRatio >= minimumReturn && partnerRatio >= minimumPartner;
        }

        private Set<Object> keys() {
            Set<Object> keys = new HashSet<>();
            for (Asset asset : sent) keys.add(asset.key());
            for (Asset asset : received) keys.add(asset.key());
            return keys;
        }

        private boolean contains(Asset asset) {
            for (Asset own : sent) if (own.key() == asset.key()) return true;
            for (Asset other : received) if (other.key() == asset.key()) return true;
            return false;
        }

        private Package with(Asset asset, boolean userSide) {
            List<Asset> grown = new ArrayList<>(userSide ? sent : received);
            grown.add(asset);
            return new Package(userSide ? grown : sent, userSide ? received : grown, userClub, partner, values);
        }

        private TradeOffer toOffer(Club userClub, Club partner) {
            TradeOffer offer = new TradeOffer(userClub, partner);
            for (Asset asset : sent) asset.addTo(offer, true);
            for (Asset asset : received) asset.addTo(offer, false);
            return offer;
        }
    }

    private static List<Result> find(
        League league,
        Club userClub,
        Player selectedPlayer,
        DraftPick selectedPick,
        int limit
    ) {
        List<Result> matches = new ArrayList<>();
        if (league == null || userClub == null) return matches;
        if (selectedPick != null && !selectedPick.isAvailableForTrade(league)) return matches;

        Club assetOwner = selectedPlayer != null
            ? resolvePlayerOwner(league, selectedPlayer)
            : selectedPick != null ? selectedPick.getCurrentOwner() : null;
        if (assetOwner == null) return matches;

        boolean offeringUserAsset = assetOwner == userClub;
        List<Club> partners = new ArrayList<>();
        if (offeringUserAsset) {
            for (Club club : league.getClubs()) {
                if (club != null && club != userClub) partners.add(club);
            }
        } else {
            partners.add(assetOwner);
        }

        int season = league.getCurrentSeason();
        for (Club partner : partners) {
            if (!SeasonCalendar.isTradeWindowOpen(league, userClub)
                || !SeasonCalendar.isTradeWindowOpen(league, partner)) {
                continue;
            }

            Club packageOwner = offeringUserAsset ? partner : userClub;
            List<Asset> pool = eligibleAssets(packageOwner, league);
            for (int first = 0; first < pool.size(); first++) {
                evaluatePackage(
                    matches, league, userClub, partner, offeringUserAsset,
                    selectedPlayer, selectedPick, pool.get(first), null, null
                );
                for (int second = first + 1; second < pool.size(); second++) {
                    evaluatePackage(
                        matches, league, userClub, partner, offeringUserAsset,
                        selectedPlayer, selectedPick, pool.get(first), pool.get(second), null
                    );
                    // Ao tentar adquirir um ativo da IA, pacotes com três peças
                    // são comuns. Para ativos do usuário mantemos dois por busca
                    // para não multiplicar o custo por todas as 19 franquias.
                    if (!offeringUserAsset) {
                        for (int third = second + 1; third < pool.size(); third++) {
                            evaluatePackage(
                                matches, league, userClub, partner, false,
                                selectedPlayer, selectedPick,
                                pool.get(first), pool.get(second), pool.get(third)
                            );
                        }
                    }
                }
            }
        }

        return best(matches, limit, offeringUserAsset ? 2 : limit);
    }

    private static List<Result> best(List<Result> matches, int limit, int limitPerClub) {
        matches.sort(Comparator
            .comparingDouble(Result::getScore).reversed()
            .thenComparing(Comparator.comparingLong(Result::getUserValueReceived).reversed()));

        List<Result> limited = new ArrayList<>();
        Map<Club, Integer> perClub = new HashMap<>();
        Set<String> signatures = new HashSet<>();
        for (Result result : matches) {
            if (!signatures.add(signature(result.offer))) continue;
            int amount = perClub.containsKey(result.partner) ? perClub.get(result.partner) : 0;
            if (amount >= limitPerClub) continue;
            perClub.put(result.partner, amount + 1);
            limited.add(result);
            if (limited.size() >= limit) break;
        }
        return limited;
    }

    private static void evaluatePackage(
        List<Result> matches,
        League league,
        Club userClub,
        Club partner,
        boolean offeringUserAsset,
        Player selectedPlayer,
        DraftPick selectedPick,
        Asset first,
        Asset second,
        Asset third
    ) {
        TradeOffer offer = new TradeOffer(userClub, partner);
        addSelectedAsset(offer, offeringUserAsset, selectedPlayer, selectedPick);
        first.addTo(offer, !offeringUserAsset);
        if (second != null) second.addTo(offer, !offeringUserAsset);
        if (third != null) third.addTo(offer, !offeringUserAsset);
        evaluateOffer(matches, league, offer, offeringUserAsset ? .82d : .62d, true);
    }

    /** @param allowCounter aceita a versão em que o outro clube pede algo mais do usuário */
    private static void evaluateOffer(
        List<Result> matches,
        League league,
        TradeOffer offer,
        double minimumUserReturn,
        boolean allowCounter
    ) {
        Club userClub = offer.getUserClub();
        Club partner = offer.getTargetClub();
        TradeRulesValidator.ValidationResult rules =
            TradeRulesValidator.validateRules(offer, league);
        if (!rules.isValid) return;

        TradeDecision decision = TradeNegotiator.analyzeProposal(
            offer,
            league.getCurrentSeason()
        );
        if (allowCounter && decision.getStatus() == TradeDecision.Status.CONSIDERED && decision.hasCounterOffer()) {
            TradeOffer counter = decision.getCounterOffer();
            TradeRulesValidator.ValidationResult counterRules =
                TradeRulesValidator.validateRules(counter, league);
            if (!counterRules.isValid) return;
            TradeDecision confirmation = TradeNegotiator.analyzeProposal(
                counter,
                league.getCurrentSeason()
            );
            if (confirmation.getStatus() != TradeDecision.Status.ACCEPTED) return;
            offer = counter;
        } else if (decision.getStatus() != TradeDecision.Status.ACCEPTED) {
            return;
        }

        int season = league.getCurrentSeason();
        long userSends = SmartTradeEvaluator.calculateTotalPerceivedValue(
            userClub, offer.getUserPlayers(), offer.getUserPicks(), season
        );
        long userReceives = SmartTradeEvaluator.calculateTotalPerceivedValue(
            userClub, offer.getTargetPlayers(), offer.getTargetPicks(), season
        );
        if (userSends <= 0L || userReceives < Math.ceil(userSends * minimumUserReturn)) return;

        long partnerReceives = SmartTradeEvaluator.calculateTotalPerceivedValue(
            partner, offer.getUserPlayers(), offer.getUserPicks(), season
        );
        long partnerSends = SmartTradeEvaluator.calculateTotalPerceivedValue(
            partner, offer.getTargetPlayers(), offer.getTargetPicks(), season
        );
        if (partnerSends <= 0L) return;

        double userRatio = (double) userReceives / userSends;
        double partnerRatio = (double) partnerReceives / partnerSends;
        double score = 100d
            - Math.abs(1d - Math.min(1.6d, userRatio)) * 42d
            - Math.abs(1d - Math.min(1.6d, partnerRatio)) * 34d;
        score += Math.min(8d, Math.max(0d, (userRatio - 1d) * 20d));

        // Uma proposta matematicamente equilibrada nem sempre resolve o que os
        // clubes precisam. O ranking final combina equilíbrio com encaixe dos
        // atletas recebidos por cada lado; picks recebem valor neutro.
        double userFit = packageFit(userClub, offer.getTargetPlayers(), offer.getTargetPicks());
        double partnerFit = packageFit(partner, offer.getUserPlayers(), offer.getUserPicks());
        double strategicFit = userFit * .58d + partnerFit * .42d;
        score = score * .78d + strategicFit * .22d;

        matches.add(new Result(
            offer,
            partner,
            Math.max(0d, Math.min(100d, score)),
            userSends,
            userReceives,
            partnerReceives,
            partnerSends,
            strategicFit
        ));
    }

    private static double packageFit(Club receiver, List<Player> players, List<DraftPick> picks) {
        if (receiver == null) return 0d;
        double total = 0d;
        int assets = 0;
        for (Player player : players) {
            total += TradeMarketSearchEvaluator.fitScore(receiver, player);
            assets++;
        }
        for (DraftPick ignored : picks) {
            ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(receiver);
            total += phase == ClubNeedEvaluator.TeamPhase.REBUILDING ? 76d
                : phase == ClubNeedEvaluator.TeamPhase.SELLER ? 68d : 52d;
            assets++;
        }
        return assets == 0 ? 0d : total / assets;
    }

    private static void addSelectedAsset(
        TradeOffer offer,
        boolean userSide,
        Player player,
        DraftPick pick
    ) {
        if (player != null) {
            if (userSide) offer.addPlayerToGive(player);
            else offer.addPlayerToReceive(player);
        } else if (pick != null) {
            if (userSide) offer.addPickToGive(pick);
            else offer.addPickToReceive(pick);
        }
    }

    private static List<Asset> eligibleAssets(Club owner, League league) {
        int season = league.getCurrentSeason();
        List<Asset> assets = new ArrayList<>();
        if (owner == null) return assets;
        for (Player player : owner.getSquad()) {
            if (player == null
                || player.getCurrentClub() != owner
                || player.isFreeAgent(season)
                || player.getTradeBlockedDays() > 0) {
                continue;
            }
            assets.add(new Asset(player, null));
        }
        for (DraftPick pick : owner.getDraftPicks()) {
            if (pick != null && pick.getCurrentOwner() == owner && pick.isAvailableForTrade(league)) {
                assets.add(new Asset(null, pick));
            }
        }
        return assets;
    }

    /**
     * Saves antigos podem conter o atleta no elenco correto, mas sem o vínculo
     * currentClub restaurado. O elenco é a fonte de verdade nesse caso; sem
     * esta reconciliação o Finder encerra a busca antes de avaliar propostas.
     */
    private static Club resolvePlayerOwner(League league, Player player) {
        if (player == null) return null;
        Club linked = player.getCurrentClub();
        if (linked != null && linked.getSquad().contains(player)) return linked;
        for (Club club : league.getClubs()) {
            if (club != null && club.getSquad().contains(player)) {
                player.setCurrentClub(club);
                return club;
            }
        }
        return null;
    }

    private static String signature(TradeOffer offer) {
        List<String> parts = new ArrayList<>();
        for (Player player : offer.getUserPlayers()) parts.add("UP:" + player.getId());
        for (DraftPick pick : offer.getUserPicks()) parts.add("UD:" + pickKey(pick));
        for (Player player : offer.getTargetPlayers()) parts.add("TP:" + player.getId());
        for (DraftPick pick : offer.getTargetPicks()) parts.add("TD:" + pickKey(pick));
        parts.sort(String::compareTo);
        return String.join("|", parts);
    }

    private static String pickKey(DraftPick pick) {
        String original = pick.getOriginalOwner() != null
            ? pick.getOriginalOwner().getName()
            : "?";
        return pick.getYear() + ":" + pick.getRound() + ":" + original;
    }

    private static final class Asset {
        private final Player player;
        private final DraftPick pick;

        private Asset(Player player, DraftPick pick) {
            this.player = player;
            this.pick = pick;
        }

        private Object key() { return player != null ? player : pick; }

        private long valueFor(Club club, int season) {
            return player != null
                ? SmartTradeEvaluator.getPerceivedPlayerValue(club, player, season)
                : DraftPickEvaluator.getPerceivedPickValue(club, pick, season);
        }

        private void addTo(TradeOffer offer, boolean userSide) {
            if (player != null) {
                if (userSide) offer.addPlayerToGive(player);
                else offer.addPlayerToReceive(player);
            } else if (pick != null) {
                if (userSide) offer.addPickToGive(pick);
                else offer.addPickToReceive(pick);
            }
        }
    }

    public static final class Result {
        private final TradeOffer offer;
        private final Club partner;
        private final double score;
        private final long userValueSent;
        private final long userValueReceived;
        private final long partnerValueReceived;
        private final long partnerValueSent;
        private final double strategicFit;

        private Result(
            TradeOffer offer,
            Club partner,
            double score,
            long userValueSent,
            long userValueReceived,
            long partnerValueReceived,
            long partnerValueSent,
            double strategicFit
        ) {
            this.offer = offer;
            this.partner = partner;
            this.score = score;
            this.userValueSent = userValueSent;
            this.userValueReceived = userValueReceived;
            this.partnerValueReceived = partnerValueReceived;
            this.partnerValueSent = partnerValueSent;
            this.strategicFit = strategicFit;
        }

        public TradeOffer getOffer() { return offer; }
        public Club getPartner() { return partner; }
        public double getScore() { return score; }
        public long getUserValueSent() { return userValueSent; }
        public long getUserValueReceived() { return userValueReceived; }
        public long getPartnerValueReceived() { return partnerValueReceived; }
        public long getPartnerValueSent() { return partnerValueSent; }
        public double getStrategicFit() { return strategicFit; }

        public String getBalanceLabel() {
            double ratio = userValueSent <= 0L ? 0d : (double) userValueReceived / userValueSent;
            if (ratio >= 1.08d) return "VANTAJOSA";
            if (ratio >= 0.94d) return "EQUILIBRADA";
            return "CUSTOSA";
        }
    }
}
