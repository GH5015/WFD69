package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.*;
import io.github.some_example_name.simulation.SeasonSimulator;

import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Trocas entre clubes da IA: os dois lados entregam o que o histórico registra e os elencos seguem legais. */
public final class AiTradeRegressionTest {
    public static void main(String[] args) {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        new FreeAgencyService(league).enforceRosterLimitsForNewSeason();
        DraftOrderService.initializeDraftPicks(league, 1970);
        new SeasonSimulator().createSchedule(league);

        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(1969, Calendar.JANUARY, 2);
        int swaps = 0;
        for (int week = 0; week < 36; week++) {
            league.setCurrentDate(date.getTime());
            date.add(Calendar.DATE, 7);
            Map<Club, Set<Player>> squads = new HashMap<>();
            Map<Club, Set<DraftPick>> picks = new HashMap<>();
            for (Club club : league.getClubs()) {
                squads.put(club, new HashSet<>(club.getSquad()));
                picks.put(club, new HashSet<>(club.getDraftPicks()));
            }
            int history = league.getTradeHistory().size();
            boolean traded = AiTradeService.processWeeklyTrade(league, null);
            require(league.getTradeHistory().size() == history + (traded ? 1 : 0), "Histórico diferente do que aconteceu");
            if (!traded) continue;

            TradeRecord record = league.getTradeHistory().get(0);
            Club first = record.getFirstClub(), second = record.getSecondClub();
            int sent = arrivals(second, squads, picks), received = arrivals(first, squads, picks);
            require(sent == record.getFirstClubAssets().size(), first.getName() + " não entregou tudo o que prometeu");
            require(received == record.getSecondClubAssets().size(), second.getName() + " não entregou tudo o que prometeu");
            for (Player player : second.getSquad()) if (squads.get(first).contains(player)) { swaps++; break; }

            Set<Player> seen = new HashSet<>();
            for (Club club : league.getClubs()) {
                int size = club.getSquad().size();
                require(size >= TradeRulesValidator.MIN_ROSTER_SIZE && size <= TradeRulesValidator.MAX_ROSTER_SIZE,
                    club.getName() + " ficou com " + size + " jogadores");
                for (Player player : club.getSquad()) {
                    require(seen.add(player) && player.getCurrentClub() == club, player.getName() + " está em dois clubes");
                }
            }
            for (Club club : new Club[] {first, second}) {
                require(club.getStartingXI().size() == 11 && club.getSquad().containsAll(club.getStartingXI()),
                    "Escalação inválida após a troca: " + club.getName());
            }
        }
        require(swaps > 0, "Nenhuma troca de jogador por jogador foi testada");
        System.out.println("AI trades: both sides delivered, rosters and lineups legal in " + swaps + " player swaps OK.");
    }

    /** Ativos que o clube tem agora e não tinha antes da troca. */
    private static int arrivals(Club club, Map<Club, Set<Player>> squads, Map<Club, Set<DraftPick>> picks) {
        int count = 0;
        for (Player player : club.getSquad()) if (!squads.get(club).contains(player)) count++;
        for (DraftPick pick : club.getDraftPicks()) {
            if (picks.get(club).contains(pick)) continue;
            require(pick.getCurrentOwner() == club, "Escolha com dono desatualizado");
            count++;
        }
        return count;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
