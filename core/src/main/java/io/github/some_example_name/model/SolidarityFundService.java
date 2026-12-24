package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Fundo de Solidariedade da WFL, aplicado uma vez no fechamento da temporada.
 *
 * O caixa parado acima da reserva livre paga contribuição; o valor vai para os
 * clubes solventes abaixo da reserva, dos mais pobres para os menos pobres.
 * O que sobra custeia a liga. Assim nenhum clube acumula dinheiro sem limite.
 * Clubes com caixa negativo não recebem: a sanção financeira continua valendo.
 */
public final class SolidarityFundService {
    public static final long FREE_RESERVE = 60_000_000L;
    public static final double CONTRIBUTION_RATE = .25d;
    public static final long MAXIMUM_AID = 4_000_000L;

    private SolidarityFundService() { }

    public static long getFreeReserve() { return LeagueEconomy.scale(FREE_RESERVE); }
    public static long getMaximumAid() { return LeagueEconomy.scale(MAXIMUM_AID); }

    public static void closeSeason(League league) {
        if (league == null) return;
        long fund = 0L;
        List<Club> recipients = new ArrayList<>();
        for (Club club : league.getClubs()) {
            ClubFinance finance = club.getFinance();
            long contribution = calculateContribution(finance.getBalance());
            finance.applySolidarityAdjustment(-contribution);
            fund += contribution;
            if (finance.getBalance() >= 0L && finance.getBalance() < getFreeReserve()) recipients.add(club);
        }

        recipients.sort(Comparator.comparingLong(club -> club.getFinance().getBalance()));
        for (Club club : recipients) {
            long aid = Math.min(fund, Math.min(getMaximumAid(), getFreeReserve() - club.getFinance().getBalance()));
            if (aid <= 0L) break;
            club.getFinance().applySolidarityAdjustment(aid);
            fund -= aid;
        }

        for (Club club : league.getClubs()) if (club.isUserControlled()) notifyUser(league, club);
    }

    /** 25% somente sobre o que passa da reserva livre. */
    public static long calculateContribution(long balance) {
        return Math.round(Math.max(0L, balance - getFreeReserve()) * CONTRIBUTION_RATE);
    }

    private static void notifyUser(League league, Club club) {
        long amount = club.getFinance().getLastSolidarityAdjustment();
        if (amount == 0L) return;
        String value = Money.format(Math.abs(amount));
        league.postInboxMessage(new InboxMessage(
            "solidarity:" + league.getCurrentSeason() + ":" + club.getName(), league.getCurrentDate(), "FINANÇAS",
            amount < 0L ? "Contribuição ao Fundo de Solidariedade" : "Repasse do Fundo de Solidariedade",
            amount < 0L
                ? "O clube contribuiu com " + value + ": 25% do caixa acima de "
                    + Money.format(getFreeReserve()) + ". Investir no estádio, nas estruturas e na equipe reduz a próxima contribuição."
                : "O clube recebeu " + value + " do fundo formado pelas franquias mais ricas da liga.",
            null, null));
    }
}
