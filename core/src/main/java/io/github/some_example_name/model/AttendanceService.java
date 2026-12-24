package io.github.some_example_name.model;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

/** Calcula e congela o público oficial de cada partida da WFL. */
public final class AttendanceService {
    private static final double MIN_ORGANIC_FACTOR = .48d;
    private static final double MAX_ORGANIC_FACTOR = 2.60d;

    private AttendanceService() { }

    public static void ensureAttendance(League league, Match match) {
        if (match == null || match.isAttendanceCalculated()) return;
        int demand = estimateDemand(league, match);
        int capacity = match.getHomeTeam() == null ? 0 : match.getHomeTeam().getOperationalStadiumCapacity();
        int ticketPrice = match.getHomeTeam() == null ? 0 : match.getHomeTeam().getAverageTicketPrice();
        match.setAttendance(Math.min(capacity, demand), demand, ticketPrice);
    }

    public static int estimateDemand(League league, Match match) {
        if (match == null || match.getHomeTeam() == null || match.getAwayTeam() == null) return 0;
        Club home = match.getHomeTeam();
        Club away = match.getAwayTeam();
        int historicalBase = home.getInitialAverageAttendance();

        /*
         * Todos os efeitos são proporcionais à dimensão histórica do clube.
         * Assim, uma final mobiliza muito uma torcida pequena sem conceder a
         * ela, artificialmente, o mesmo bônus absoluto de uma torcida enorme.
         */
        double organicDemand = historicalBase * (home.getSupporterInterest() / 100d);
        organicDemand *= opponentAppealMultiplier(away);
        organicDemand *= performanceMultiplier(league, home);
        organicDemand *= recentFormMultiplier(home);
        organicDemand *= fixtureAffinityMultiplier(home, away, rivalryLevel(league, home, away));
        organicDemand *= importanceMultiplier(league, match);
        organicDemand *= calendarMultiplier(league, match);
        organicDemand += travellingSupport(home, away, rivalryLevel(league, home, away));
        organicDemand *= deterministicVariation(home, away, match);

        // Limites orgânicos evitam explosões irreais antes do efeito do preço.
        organicDemand = clamp(historicalBase * MIN_ORGANIC_FACTOR,
            historicalBase * MAX_ORGANIC_FACTOR, organicDemand);
        double pricedDemand = organicDemand * ticketDemandMultiplier(home);
        return Math.max(1_000, roundToHundred(pricedDemand));
    }

    /**
     * Descontos ajudam pouco; preços acima da referência reduzem a procura
     * proporcionalmente ao aumento, até um piso de 20% da demanda.
     */
    public static float ticketDemandMultiplier(Club club) {
        if (club == null) return 1f;
        double priceRatio = club.getAverageTicketPrice() / (double) club.getSuggestedTicketPrice();
        if (priceRatio <= 1d) return (float) Math.min(1.08d, 1d + (1d - priceRatio) * .20d);
        return (float) Math.max(.20d, Math.pow(priceRatio, -1.65d));
    }

    public static Match findNextHomeMatch(League league, Club club) {
        if (league == null || club == null) return null;
        for (Match match : league.getSchedule()) {
            if (!match.isPlayed() && match.getHomeTeam() == club) return match;
        }
        return null;
    }

    private static double opponentAppealMultiplier(Club away) {
        // Um visitante modesto ainda leva público; um gigante amplia o evento.
        return clamp(.88d, 1.16d, .90d + (away.getReputation() - 70) * .008d);
    }

    private static double performanceMultiplier(League league, Club home) {
        StandingsRow currentRow = null;
        int position = 0;
        int tableSize = 0;
        if (league != null) {
            List<StandingsRow> rows = league.getFullStandings(null);
            tableSize = rows.size();
            for (int index = 0; index < rows.size(); index++) {
                if (rows.get(index).club == home) {
                    currentRow = rows.get(index);
                    position = index + 1;
                    break;
                }
            }
        }

        int matches = currentRow == null ? home.getTotalGames() : currentRow.matches;
        int wins = currentRow == null ? home.getTotalWins() : currentRow.wins;
        int draws = currentRow == null ? home.getTotalDraws() : currentRow.draws;
        if (matches <= 0) return 1d;

        double pointsRate = (wins * 3d + draws) / (matches * 3d);
        double confidence = Math.min(1d, matches / 10d);
        double resultFactor = 1d + (pointsRate - .50d) * .18d * confidence;

        double tableFactor = 1d;
        if (currentRow != null && tableSize > 1) {
            double standingScore = 1d - (position - 1d) / (tableSize - 1d); // 1º = 1; último = 0
            tableFactor += (standingScore - .50d) * .18d * confidence;
        }
        return clamp(.82d, 1.20d, resultFactor * tableFactor);
    }

    private static double recentFormMultiplier(Club home) {
        int wins = Math.min(6, home.getWinStreak());
        int losses = Math.min(6, home.getLossStreak());
        // Ganhos marginais decrescentes: a sexta vitória pesa menos que a primeira.
        double winLift = wins == 0 ? 0d : .020d + Math.sqrt(wins - 1d) * .021d;
        double lossPenalty = losses == 0 ? 0d : .030d + Math.sqrt(losses - 1d) * .040d;
        return clamp(.84d, 1.08d, 1d + winLift - lossPenalty);
    }

    private static int rivalryLevel(League league, Club home, Club away) {
        return league == null ? ClubProfile.rivalryLevel(home, away) : league.getRivalries().level(home, away);
    }

    private static double fixtureAffinityMultiplier(Club home, Club away, int rivalry) {
        if (rivalry > 0) return 1d + rivalry * .045d;
        if (same(home.getCountry(), away.getCountry())) return 1.03d;
        if (same(home.getConference(), away.getConference())) return 1.015d;
        return 1d;
    }

    private static double importanceMultiplier(League league, Match match) {
        String stage = match.getStage() == null ? "REGULAR" : match.getStage().toUpperCase();
        double multiplier;
        if ("F".equals(stage) || "FINAL".equals(stage) || "FINALS".equals(stage)) {
            multiplier = 1.82d;
        } else if ("SF".equals(stage) || "SEMIFINAL".equals(stage) || "SEMIFINAIS".equals(stage)) {
            multiplier = 1.48d;
        } else if ("QUARTAS".equals(stage) || "QUARTERFINAL".equals(stage)) {
            multiplier = 1.32d;
        } else if (!"REGULAR".equals(stage)) {
            multiplier = 1.22d;
        } else {
            multiplier = league != null && league.getRoundNumberForDate(match.getDate()) >= 32 ? 1.07d : 1d;
        }
        if (!"REGULAR".equals(stage) && match.getPlayoffGameNumber() > 1) {
            multiplier *= 1d + Math.min(3, match.getPlayoffGameNumber() - 1) * .025d;
        }
        return multiplier;
    }

    private static double calendarMultiplier(League league, Match match) {
        Date date = match.getDate();
        if (date == null) return 1d;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int day = calendar.get(Calendar.DAY_OF_WEEK);
        double multiplier = day == Calendar.SATURDAY || day == Calendar.SUNDAY
            ? 1.035d : day == Calendar.FRIDAY ? 1.01d : .975d;

        if (league == null) return multiplier;
        long closestPreviousHomeMatch = Long.MAX_VALUE;
        for (Match candidate : league.getSchedule()) {
            if (candidate == match || !candidate.isPlayed() || candidate.getHomeTeam() != match.getHomeTeam()
                || candidate.getDate() == null || !candidate.getDate().before(date)) continue;
            closestPreviousHomeMatch = Math.min(closestPreviousHomeMatch,
                date.getTime() - candidate.getDate().getTime());
        }
        long daysSince = closestPreviousHomeMatch / (24L * 60L * 60L * 1_000L);
        if (daysSince <= 3L) multiplier *= .94d;
        else if (daysSince <= 5L) multiplier *= .97d;
        return multiplier;
    }

    private static double travellingSupport(Club home, Club away, int rivalry) {
        double visitors = away.getInitialAverageAttendance()
            * (.025d + Math.max(0, away.getReputation() - 75) * .0005d);
        if (same(home.getCountry(), away.getCountry())) visitors *= 1.30d;
        if (rivalry > 0) visitors *= 1.35d;
        return Math.min(home.getInitialAverageAttendance() * .14d, visitors);
    }

    private static double deterministicVariation(Club home, Club away, Match match) {
        String key = home.getName() + "|" + away.getName() + "|" + match.getDate()
            + "|" + match.getStage() + "|" + match.getPlayoffGameNumber();
        int basisPoints = Math.floorMod(key.hashCode(), 501) - 250;
        return 1d + basisPoints / 10_000d;
    }

    private static int roundToHundred(double value) {
        return (int) Math.round(value / 100d) * 100;
    }

    private static boolean same(String first, String second) {
        return first != null && second != null && first.equalsIgnoreCase(second);
    }

    private static double clamp(double minimum, double maximum, double value) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
