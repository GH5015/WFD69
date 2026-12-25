package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/** Gera propostas espontâneas da IA pelo avanço semanal da carreira. */
public final class IncomingTradeOfferService {
    private static final double WEEKLY_OFFER_CHANCE = .48d;
    private static final double LISTED_PLAYER_BONUS = .10d;
    private static final double MAXIMUM_OFFER_CHANCE = .85d;
    private static final int PLAYER_ATTEMPTS = 3;
    private static final int PICK_ATTEMPTS = 2;

    private IncomingTradeOfferService() { }

    /** Procura e já coloca a proposta da semana na mesa. */
    public static boolean processWeeklyOffer(League league, Club userClub) {
        Supplier<TradeOffer> search = weeklySearch(league, userClub);
        return search != null && league.queueIncomingTradeOffer(search.get());
    }

    /**
     * A busca da semana, pronta para rodar; null quando ninguém vai ligar. Ela só lê a liga, por isso
     * pode correr fora da thread do jogo enquanto a tela de espera segue animada.
     */
    public static Supplier<TradeOffer> weeklySearch(League league, Club userClub) {
        if (league == null || userClub == null
            || league.getPendingIncomingTradeOffer() != null
            || !SeasonCalendar.isTradeWindowOpen(league, userClub)
            || !incomingOffersAreAvailable(league)) {
            return null;
        }

        Random random = new Random(buildWeeklySeed(league, userClub));
        List<Player> listed = league.getTradeDesk().listedPlayers(userClub);
        // Quem anuncia que quer negociar recebe mais telefonemas.
        double chance = Math.min(MAXIMUM_OFFER_CHANCE, WEEKLY_OFFER_CHANCE + listed.size() * LISTED_PLAYER_BONUS);
        if (random.nextDouble() > chance) return null;
        return () -> TradeValueCache.during(league.getCurrentSeason(), () -> findWeeklyOffer(league, userClub, random, listed));
    }

    private static TradeOffer findWeeklyOffer(League league, Club userClub, Random random, List<Player> listed) {
        int season = league.getCurrentSeason();
        List<Player> players = new ArrayList<>();
        for (Player player : userClub.getSquad()) {
            if (player == null || player.getCurrentClub() != userClub
                || player.isFreeAgent(season) || player.getTradeBlockedDays() > 0
                || player.getOverall() < 68 && !listed.contains(player)) {
                continue;
            }
            players.add(player);
        }
        Collections.shuffle(players, random);
        players.sort(Comparator.comparing((Player player) -> !listed.contains(player)));

        List<TradeFinderService.Result> possibilities = new ArrayList<>();
        for (int index = 0; index < Math.min(PLAYER_ATTEMPTS, players.size()); index++) {
            // Se já há interessados em alguém da lista, os demais ficam de fora.
            if (!listed.isEmpty() && !possibilities.isEmpty() && !listed.contains(players.get(index))) break;
            addBestResults(possibilities, TradeFinderService.findForPlayer(
                league, userClub, players.get(index)
            ));
        }

        List<DraftPick> picks = new ArrayList<>(userClub.getDraftPicks());
        picks.removeIf(pick -> pick == null || !pick.isAvailableForTrade(league));
        Collections.shuffle(picks, random);
        int pickAttempts = !listed.isEmpty() && !possibilities.isEmpty() ? 0 : PICK_ATTEMPTS;
        for (int index = 0; index < Math.min(pickAttempts, picks.size()); index++) {
            DraftPick pick = picks.get(index);
            if (pick == null || pick.getCurrentOwner() != userClub) continue;
            addBestResults(possibilities, TradeFinderService.findForPick(league, userClub, pick));
        }

        if (possibilities.isEmpty()) return null;
        possibilities.sort(Comparator.comparingDouble(TradeFinderService.Result::getScore).reversed());
        TradeFinderService.Result selected = possibilities.get(
            random.nextInt(Math.min(3, possibilities.size()))
        );
        return selected.getOffer();
    }

    /** Gera uma proposta específica pela escolha do usuário quando ela entra no relógio. */
    public static boolean processDraftPickOffer(League league, Club userClub, DraftPick currentPick) {
        Supplier<TradeOffer> search = draftPickSearch(league, userClub, currentPick);
        return search != null && queueDraftPickOffer(league, currentPick, search.get());
    }

    /** A busca pela escolha no relógio; null quando ela não se aplica ou já foi feita. Também só lê a liga. */
    public static Supplier<TradeOffer> draftPickSearch(League league, Club userClub, DraftPick currentPick) {
        if (league == null || userClub == null || currentPick == null
            || league.getPendingIncomingTradeOffer() != null
            || !"OFFSEASON".equals(league.getCurrentStage())
            || !SeasonCalendar.isDraftOpen(league)
            || league.isDraftFinalized()
            || league.hasGeneratedDraftTradeOffer(currentPick)
            || currentPick.getCurrentOwner() != userClub
            || !currentPick.isAvailableForTrade(league)) {
            return null;
        }
        return () -> {
            List<TradeFinderService.Result> possibilities = TradeFinderService.findForPick(league, userClub, currentPick);
            if (possibilities.isEmpty()) return null;
            Random random = new Random(buildWeeklySeed(league, userClub)
                + currentPick.getProjectedOverallPosition() * 997L);
            return possibilities.get(random.nextInt(Math.min(3, possibilities.size()))).getOffer();
        };
    }

    /** Cada escolha recebe uma única rodada de telefonemas, com ou sem proposta. */
    public static boolean queueDraftPickOffer(League league, DraftPick currentPick, TradeOffer offer) {
        return league.markDraftTradeOfferGenerated(currentPick) && league.queueIncomingTradeOffer(offer);
    }

    private static void addBestResults(
        List<TradeFinderService.Result> destination,
        List<TradeFinderService.Result> results
    ) {
        for (int index = 0; index < Math.min(2, results.size()); index++) {
            destination.add(results.get(index));
        }
    }

    private static long buildWeeklySeed(League league, Club userClub) {
        Date date = league.getCurrentDate();
        long day = date != null ? date.getTime() / 86_400_000L : 0L;
        return day * 131L + league.getCurrentSeason() * 10_009L + userClub.getName().hashCode();
    }

    private static boolean incomingOffersAreAvailable(League league) {
        if (!"OFFSEASON".equals(league.getCurrentStage())) return true;
        if (league.getCurrentDate() == null) return false;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(league.getCurrentDate());
        return league.isDraftFinalized()
            && calendar.get(Calendar.MONTH) == Calendar.DECEMBER
            && calendar.get(Calendar.DAY_OF_MONTH) >= 26;
    }
}
