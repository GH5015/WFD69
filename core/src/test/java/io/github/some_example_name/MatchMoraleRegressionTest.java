package io.github.some_example_name;

import io.github.some_example_name.model.*;
import java.util.*;

public final class MatchMoraleRegressionTest {
    public static void main(String[] args) {
        for (int goals : new int[]{0, 1, 2}) {
            Club home = team("Casa"), away = team("Visitante");
            Match match = new Match(home, away);
            match.recordStartingLineups(home.getStartingXI(), away.getStartingXI());
            Player out = home.getSquad().get(0), in = home.getSquad().get(11), late = home.getSquad().get(12);
            match.registerSubstitution(out, in, 60, home);
            match.registerSubstitution(home.getSquad().get(1), late, 90, home);
            match.registerPlayerExit(home.getSquad().get(2), 30);
            // A late change to the final lineup must not determine who gains morale.
            home.getTacticsMap().clear();
            home.getStartingXI().remove(out);
            home.getStartingXI().add(home.getSquad().get(15));
            match.finishPlayerMinuteTracking();
            match.setResult(goals, 1);
            match.applyPostMatchMorale();
            require(home.getSquad().get(15).getPersonalMorale() == 50, "One omission changed personal morale immediately");
            for (int i = 13; i < 23; i++) require(home.getSquad().get(i).getPersonalMorale() == 50, "Unused home player ignored the usage window");
            for (int i = 11; i < 23; i++) require(away.getSquad().get(i).getPersonalMorale() == 50, "Unused away player ignored the usage window");
            if (goals == 2) {
                for (int i = 0; i <= 12; i++) require(home.getSquad().get(i).getMorale() > 50, "Entrant did not benefit from win");
            } else if (goals == 0) require(out.getMorale() < 50, "Loss no longer affects participants");
            int morale = out.getMorale();
            match.applyPostMatchMorale();
            require(out.getMorale() == morale && home.getSquad().get(15).getPersonalMorale() == 50, "Morale applied twice");
            require(match.getParticipantsForClub(home).contains(late), "Last-minute entrant missing");
        }
        Club low = team("Limite"), rival = team("Outro");
        for (Player player : low.getSquad()) player.setMorale(1);
        Match bounds = new Match(low, rival); bounds.recordStartingLineups(low.getStartingXI(), rival.getStartingXI());
        low.getSquad().get(0).setMorale(99);
        bounds.setResult(2, 0); bounds.applyPostMatchMorale();
        require(low.getSquad().get(0).getMorale() == 100 && low.getSquad().get(22).getPersonalMorale() == 1, "Morale bounds exceeded");
        excusedAbsences();
        System.out.println("Match morale: real minutes, short-term usage memory, collective context, results and idempotence OK.");
    }
    /** Lesão, suspensão, expulsão e cansaço não viram queixa por minutos; ficar no banco inteiro, sim. */
    private static void excusedAbsences() {
        Club home = team("Ausentes"), away = team("Adversário");
        Player injured = home.getSquad().get(15), suspended = home.getSquad().get(16), tired = home.getSquad().get(17),
            benched = home.getSquad().get(18), sentOff = home.getSquad().get(0), hurt = home.getSquad().get(1);
        for (Player player : new Player[] {injured, suspended, tired, benched, sentOff, hurt}) player.setSquadRole(SquadRole.STAR);
        for (int round = 0; round < 6; round++) {
            injured.injureForDays(60, "Muscular"); suspended.suspend(3); tired.applyInMatchFatigue(60);
            Match match = new Match(home, away);
            match.recordStartingLineups(home.getStartingXI(), away.getStartingXI());
            match.registerPlayerExit(sentOff, 10); sentOff.suspend(1);
            match.registerPlayerExit(hurt, 5); hurt.injureForDays(1, "Pancada");
            match.finishPlayerMinuteTracking();
            match.setResult(1, 1); match.setPlayed(true);
            match.applyPostMatchMorale();
            for (int served = 0; served < 3; served++) { sentOff.decreaseSuspension(); }
            hurt.recoverFromInjury(1);
        }
        for (Player player : new Player[] {injured, suspended, tired, sentOff, hurt}) {
            require(Double.isNaN(player.getPlayingTimeSatisfactionRatio()), player.getName() + " cobra minutos de jogos em que não podia atuar");
            for (Player.MoraleEvent event : player.getRecentMoraleEvents())
                require(!event.getReason().contains("minutos"), player.getName() + " perdeu moral por não jogar");
        }
        require(injured.getPersonalMorale() == 50 && tired.missedMostOfSeason() && !benched.missedMostOfSeason(), "Ausência justificada mexeu na moral");
        require(benched.getPersonalMorale() < 50 && benched.getPlayingTimeSatisfactionRatio() == 0, "Reserva saudável deixou de se importar");
    }

    private static Club team(String name) {
        Club club = new Club(name, "Brasil", "Ocidental", 80, 40_000_000, "Arena", "santos.png");
        for (int i = 0; i < 23; i++) {
            Player player = new Player(name + i, "Brasil", Position.CM, null, 24,
                new TechnicalAttributes(70, 70, 70, 70, 70, 60), 90, 10_000);
            player.transferTo(club); player.setMorale(50);
            if (i < 11) { club.getStartingXI().add(player); club.getTacticsMap().put(i, player); }
        }
        return club;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
