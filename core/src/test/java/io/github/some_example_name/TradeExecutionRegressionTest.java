package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.*;

import java.util.Calendar;
import java.util.HashSet;

/** Troca montada na central: ativos mudam de dono uma vez e a formação é mantida. */
public final class TradeExecutionRegressionTest {
    public static void main(String[] args) {
        League league = new League("WFL", 1969);
        league.setCurrentStage("OFFSEASON");
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(1969, Calendar.DECEMBER, 20);
        league.setCurrentDate(date.getTime());
        GameDatabase database = new GameDatabase();
        Club user = database.getClubs().get(0);
        Club rival = database.getClubs().get(1);
        for (Club club : database.getClubs()) league.addClub(club);
        for (Club club : new Club[] {user, rival}) {
            for (Player player : club.getSquad()) {
                player.setCurrentClub(club);
                player.setContractEndYear(1975);
            }
        }
        user.setFormation(Formation.F_433);
        rival.setFormation(Formation.F_442);
        user.autoSelectXI();

        TradeOffer empty = new TradeOffer(user, rival);
        require(!TradeExecutionService.executeKeepingFormation(league, empty), "Proposta vazia foi executada");
        require(league.getTradeHistory().isEmpty(), "Proposta recusada entrou no histórico");

        Player given = user.getStartingXI().get(5);
        Player received = rival.getSquad().get(3);
        DraftPick pick = new DraftPick(1971, 1, user, 5);
        user.getDraftPicks().add(pick);
        TradeOffer offer = new TradeOffer(user, rival);
        offer.addPlayerToGive(given);
        offer.addPickToGive(pick);
        offer.addPlayerToReceive(received);
        TradeRulesValidator.ValidationResult rules = TradeRulesValidator.validateRules(offer, league);
        require(rules.isValid, "Cenário inválido: " + rules.reason);
        int userSize = user.getSquad().size();

        require(TradeExecutionService.executeKeepingFormation(league, offer), "Troca válida foi recusada");
        require(league.getTradeHistory().size() == 1, "A troca deve entrar uma vez no histórico");
        require(user.getSquad().size() == userSize && user.getSquad().contains(received) && !user.getSquad().contains(given)
            && rival.getSquad().contains(given) && !rival.getSquad().contains(received), "Jogadores não trocaram de clube");
        require(given.getCurrentClub() == rival && received.getCurrentClub() == user, "Vínculo dos jogadores desatualizado");
        require(pick.getCurrentOwner() == rival && pick.getOriginalOwner() == user
            && rival.getDraftPicks().contains(pick) && !user.getDraftPicks().contains(pick), "Pick não mudou de dono");
        require(user.getFormation() == Formation.F_433 && rival.getFormation() == Formation.F_442, "A formação mudou com a troca");
        for (Club club : new Club[] {user, rival}) {
            require(club.getStartingXI().size() == 11 && new HashSet<>(club.getStartingXI()).size() == 11,
                "Escalação incompleta após a troca");
            require(club.getSquad().containsAll(club.getStartingXI()), "Titular que já saiu do clube");
        }
        require(!TradeExecutionService.executeKeepingFormation(league, offer), "A mesma troca foi executada duas vezes");
        System.out.println("Trade execution: ownership, history, formation and lineups OK.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
