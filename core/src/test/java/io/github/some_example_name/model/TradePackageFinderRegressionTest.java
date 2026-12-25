package io.github.some_example_name.model;

import io.github.some_example_name.database.GameDatabase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.List;

/** Busca de trocas com vários ativos juntos: todos entram, e o outro clube aceita. */
public final class TradePackageFinderRegressionTest {
    private static final List<DraftPick> NO_PICKS = Collections.emptyList();
    private static final List<Long> remembered = new ArrayList<>();
    private static long slowest;

    public static void main(String[] args) {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        league.setCurrentDate(new GregorianCalendar(1969, 2, 1).getTime());

        int[] offered = new int[6], wanted = new int[4], mixed = new int[4];
        for (int index = 0; index < 4; index++) {
            Club user = league.getClubs().get(index * 4), other = league.getClubs().get(index * 4 + 1);
            for (int size = 2; size <= 5; size++) {
                if (check(league, user, squad(user, 8, size), NO_PICKS)) offered[size]++;
            }
            for (int size = 2; size <= 3; size++) {
                if (check(league, user, squad(other, 12, size), NO_PICKS)) wanted[size]++;
                List<Player> both = squad(user, 9, size);
                both.addAll(squad(other, 9, size - 1));
                if (check(league, user, both, NO_PICKS)) mixed[size]++;
            }
            if (!user.getDraftPicks().isEmpty()) {
                check(league, user, squad(user, 10, 1), Collections.singletonList(user.getDraftPicks().get(0)));
            }
        }
        System.out.println("Oferecendo 2-5: " + Arrays.toString(offered) + "  procurando 2-3: " + Arrays.toString(wanted)
            + "  misto: " + Arrays.toString(mixed) + "  mais lenta: " + slowest + " ms");
        for (int size = 2; size <= 5; size++) require(offered[size] >= 3, "Poucas trocas para " + size + " ativos oferecidos");
        for (int size = 2; size <= 3; size++) require(wanted[size] + mixed[size] >= 4, "Poucas trocas para " + size + " ativos procurados");

        Club user = league.getClubs().get(0);
        List<Player> two = squad(league.getClubs().get(1), 10, 1);
        two.addAll(squad(league.getClubs().get(2), 10, 1));
        require(TradeFinderService.findForPackage(league, user, two, NO_PICKS).isEmpty(), "Aceitou alvos de dois clubes");
        require(TradeFinderService.findForPackage(league, user, new ArrayList<>(), NO_PICKS).isEmpty(), "Busca vazia trouxe trocas");
        Player blocked = squad(user, 10, 1).get(0);
        blocked.setTradeBlockedDays(5);
        require(TradeFinderService.findForPackage(league, user, squad(user, 10, 2), NO_PICKS).isEmpty(), "Negociou jogador bloqueado");
        blocked.setTradeBlockedDays(0);

        // Com um ativo só, a busca continua a mesma de antes.
        Player one = squad(user, 12, 1).get(0);
        List<TradeFinderService.Result> single = TradeFinderService.findForPlayer(league, user, one);
        List<TradeFinderService.Result> alone = TradeFinderService.findForPackage(league, user, Collections.singletonList(one), NO_PICKS);
        require(single.size() == alone.size(), "Busca de um ativo mudou");
        // A memória da busca não muda nenhuma conta, e desliga sozinha ao terminar.
        DraftOrderService.initializeDraftPicks(league, 1970);
        TradeValueCache.during(1969, () -> {
            for (int pass = 0; pass < 2; pass++) for (Club viewer : league.getClubs().subList(0, 6)) for (Club owner : league.getClubs().subList(0, 6)) {
                for (Player player : owner.getSquad()) remembered.add(SmartTradeEvaluator.getPerceivedPlayerValue(viewer, player, 1969));
                for (DraftPick pick : owner.getDraftPicks()) remembered.add(DraftPickEvaluator.getPerceivedPickValue(viewer, pick, 1969));
            }
            return null;
        });
        int position = 0;
        for (int pass = 0; pass < 2; pass++) for (Club viewer : league.getClubs().subList(0, 6)) for (Club owner : league.getClubs().subList(0, 6)) {
            for (Player player : owner.getSquad())
                require(remembered.get(position++) == SmartTradeEvaluator.getPerceivedPlayerValue(viewer, player, 1969), "Valor guardado diferente: " + player.getName());
            for (DraftPick pick : owner.getDraftPicks())
                require(remembered.get(position++) == DraftPickEvaluator.getPerceivedPickValue(viewer, pick, 1969), "Valor guardado diferente em uma escolha");
        }
        System.out.println("TradePackageFinderRegressionTest: OK");
    }

    private static boolean check(League league, Club user, List<Player> players, List<DraftPick> picks) {
        long start = System.nanoTime();
        List<TradeFinderService.Result> results = TradeFinderService.findForPackage(league, user, players, picks);
        slowest = Math.max(slowest, (System.nanoTime() - start) / 1_000_000L);
        boolean onlyMine = players.stream().allMatch(player -> player.getCurrentClub() == user);
        int mine = (int) players.stream().filter(player -> player.getCurrentClub() == user).count() + picks.size();
        for (TradeFinderService.Result result : results) {
            TradeOffer offer = result.getOffer();
            List<Player> inside = new ArrayList<>(offer.getUserPlayers());
            inside.addAll(offer.getTargetPlayers());
            require(inside.containsAll(players) && offer.getUserPicks().containsAll(picks), "Um ativo escolhido ficou de fora");
            require(!onlyMine || offer.getUserAssetCount() == mine, "Pediu mais do que o usuário ofereceu");
            require(TradeRulesValidator.validateRules(offer, league).isValid, "Proposta fora do regulamento");
            require(TradeNegotiator.analyzeProposal(offer, league.getCurrentSeason()).getStatus() == TradeDecision.Status.ACCEPTED,
                "O outro clube recusaria a proposta");
        }
        return !results.isEmpty();
    }

    /** Jogadores vizinhos na ordem de força, sem goleiros. */
    private static List<Player> squad(Club club, int from, int amount) {
        List<Player> players = new ArrayList<>(club.getSquad());
        players.removeIf(player -> "GK".equals(player.getPosition()));
        players.sort(Comparator.comparingInt(Player::getOverall).reversed().thenComparing(Player::getName));
        return new ArrayList<>(players.subList(from, from + amount));
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
