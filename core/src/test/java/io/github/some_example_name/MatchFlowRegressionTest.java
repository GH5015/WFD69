package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.engine.MatchOddsService;
import io.github.some_example_name.simulation.SeasonSimulator;
import io.github.some_example_name.model.*;

/** Embalo, ordens do banco, conversa do intervalo e chance de vitória ao vivo. */
public final class MatchFlowRegressionTest {
    public static void main(String[] args) {
        MatchFlow flow = new MatchFlow();
        flow.beginMinute(10);
        require(flow.shout(true, TouchlineShout.PRESS, 10), "Ordem recusada");
        require(!flow.shout(true, TouchlineShout.HOLD, 15), "Ordem antes do intervalo mínimo");
        require(flow.shout(false, TouchlineShout.HOLD, 15), "Um banco não pode bloquear o outro");
        require(flow.attackEdge(true, 0) != 0d, "A ordem não mexeu nos duelos");
        int minute = 10;
        for (int order = 2; order <= MatchFlow.SHOUTS_PER_MATCH; order++) {
            minute += MatchFlow.MINUTES_BETWEEN_SHOUTS;
            flow.beginMinute(minute);
            require(flow.shout(true, TouchlineShout.CALM, minute), "Ordem " + order + " recusada");
        }
        require(!flow.shout(true, TouchlineShout.CALM, 90) && flow.remainingShouts(true) == 0, "Limite de ordens ignorado");
        for (int index = 0; index < 50; index++) flow.push(true, .5f);
        require(flow.getMomentum() <= 1f && flow.getMomentum(false) == -flow.getMomentum(true), "Embalo fora dos limites");
        require(flow.teamTalk(true, TeamTalk.FOCUS, 0) && !flow.teamTalk(true, TeamTalk.PRAISE, 2), "Duas conversas no mesmo intervalo");

        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        DraftOrderService.initializeDraftPicks(league, 1970);
        new SeasonSimulator().createSchedule(league);
        Match match = league.getSchedule().get(0);
        MatchEngine engine = new MatchEngine(league);
        for (int played = 1; played <= 90; played++) {
            engine.simulateMinute(match, played);
            MatchOddsService.Probabilities live = MatchOddsService.live(match, played);
            require(Math.abs(live.homeWinPercent + live.drawPercent + live.awayWinPercent - 100) <= 2, "Chances não somam 100% no minuto " + played);
        }
        match.setHomeGoals(match.getAwayGoals() + 2);
        require(MatchOddsService.live(match, 89).homeWinPercent > 97, "Dois gols à frente no fim precisam valer quase certeza");
        System.out.println("Match flow: momentum, shouts, team talk and live odds OK.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
