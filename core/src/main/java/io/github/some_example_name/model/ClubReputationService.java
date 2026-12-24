package io.github.some_example_name.model;

import java.util.List;

/**
 * Move a reputação de cada clube no fechamento da temporada.
 *
 * A campanha define a reputação que aquele ano mereceria; o clube anda uma
 * parte do caminho até ela. Por isso quem já é grande precisa seguir vencendo
 * para se manter, e a média da liga não sobe nem desce sem parar.
 */
public final class ClubReputationService {
    public static final int MINIMUM = 70;
    public static final int MAXIMUM = 99;
    public static final int MAXIMUM_CHANGE = 4;
    private static final double BEST_CAMPAIGN = 97d;
    private static final double WORST_CAMPAIGN = 80d;
    private static final double PACE = .2d;

    private ClubReputationService() { }

    public static void closeSeason(League league) {
        if (league == null) return;
        List<StandingsRow> standings = league.getFullStandings(null);
        for (int index = 0; index < standings.size(); index++) {
            Club club = standings.get(index).club;
            int current = club.getReputation();
            int change = calculateChange(current, index + 1, standings.size(), playoffBonus(league, club));
            club.setReputation(current + change);
            club.setLastReputationChange(change);
            if (club.isUserControlled()) notifyUser(league, club, current);
        }
    }

    /** Variação de uma temporada, já limitada por ano e pelos extremos da escala. */
    public static int calculateChange(int reputation, int position, int clubs, int playoffBonus) {
        double campaign = BEST_CAMPAIGN - (BEST_CAMPAIGN - WORST_CAMPAIGN) * (position - 1) / Math.max(1, clubs - 1);
        long change = Math.round((campaign + playoffBonus - reputation) * PACE);
        change = Math.max(-MAXIMUM_CHANGE, Math.min(MAXIMUM_CHANGE, change));
        // Quem foi campeão nunca sai do ano menor do que entrou.
        if (playoffBonus >= 8) change = Math.max(1, change);
        return (int) (Math.max(MINIMUM, Math.min(MAXIMUM, reputation + change)) - reputation);
    }

    private static int playoffBonus(League league, Club club) {
        int bonus = 0;
        for (PlayoffSeries series : league.getPlayoffSeries()) {
            if (series.getFirstSeed() != club && series.getSecondSeed() != club) continue;
            if ("FINAL".equals(series.getRound())) return series.getWinner() == club ? 8 : 4;
            if ("SEMIFINAIS".equals(series.getRound())) bonus = 2;
        }
        return bonus;
    }

    private static void notifyUser(League league, Club club, int previous) {
        int change = club.getLastReputationChange();
        if (change == 0) return;
        league.postInboxMessage(new InboxMessage(
            "reputation:" + league.getCurrentSeason() + ":" + club.getName(), league.getCurrentDate(), "CLUBE",
            change > 0 ? "A reputação do clube cresceu" : "A reputação do clube caiu",
            "De " + previous + " para " + club.getReputation() + " após a campanha de " + league.getCurrentSeason() + ". "
                + (change > 0
                    ? "Cota de TV, público e o interesse de jogadores em assinar melhoram na próxima temporada."
                    : "Cota de TV, público e o interesse de jogadores em assinar pioram até uma campanha melhor."),
            null, null));
    }
}
