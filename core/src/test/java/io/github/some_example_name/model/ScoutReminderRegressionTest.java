package io.github.some_example_name.model;

import io.github.some_example_name.database.GameDatabase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Aviso de observação parada, preenchimento das vagas e estimativas que não mudam sozinhas. */
public final class ScoutReminderRegressionTest {
    public static void main(String[] args) throws Exception {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        league.setCurrentDate(new java.util.GregorianCalendar(1969, 5, 1).getTime());
        List<Player> draftClass = new ArrayList<>(league.getClubs().get(3).getSquad());

        reminder(league, draftClass);
        filling(league, draftClass);
        estimates(draftClass);
        System.out.println("ScoutReminderRegressionTest: OK");
    }

    private static void reminder(League league, List<Player> draftClass) throws Exception {
        DraftScoutManager scouts = new DraftScoutManager(3);
        Date today = league.getCurrentDate();
        require(scouts.isIdle(league, draftClass) && scouts.isReminderDue(league, draftClass), "Equipe parada sem aviso");
        require(!scouts.isIdle(league, Collections.<Player>emptyList()), "Aviso sem prospectos na classe");
        scouts.silenceReminder(today);
        require(scouts.isIdle(league, draftClass) && !scouts.isReminderDue(league, draftClass), "O aviso não respeitou a escolha");
        scouts = copy(scouts);
        require(!scouts.isReminderDue(league, draftClass), "O save perdeu a escolha");
        advance(league, 6);
        require(!scouts.isReminderDue(league, draftClass), "O aviso voltou antes de uma semana");
        advance(league, 1);
        require(scouts.isReminderDue(league, draftClass), "O aviso não voltou depois de uma semana");
        scouts.addTarget(draftClass.get(0));
        require(!scouts.isIdle(league, draftClass), "Aviso com prospecto em observação");
        for (int day = 0; day < 200; day++) scouts.advanceDay();
        require(scouts.isIdle(league, draftClass), "Relatório pronto deveria pedir outro prospecto");
        require(!scouts.isIdle(league, draftClass.subList(0, 1)), "Aviso com a classe toda observada");
    }

    private static void filling(League league, List<Player> draftClass) {
        DraftScoutManager scouts = new DraftScoutManager(3);
        int total = scouts.getMaxScoutedPlayers();
        Player favorite = draftClass.get(draftClass.size() - 1);
        scouts.toggleFavorite(favorite);
        require(scouts.fillFreeSlots(draftClass) == total && scouts.getFreeSlots() == 0, "Vagas não preenchidas");
        require(scouts.findTarget(favorite) != null, "A alta prioridade ficou de fora");
        require(scouts.findTarget(draftClass.get(0)) != null, "O mais cotado ficou de fora");
        require(scouts.fillFreeSlots(draftClass) == 0, "Preencheu além do limite");

        ScoutTarget target = scouts.findTarget(favorite);
        int days = scouts.daysUntil(0d, 100d);
        for (int day = 1; day < days; day++) scouts.advanceDay();
        require(!target.isFullyScouted(), "Relatório antes do previsto");
        scouts.advanceDay();
        require(target.isFullyScouted(), "Relatório depois do previsto");
    }

    private static void estimates(List<Player> draftClass) {
        for (Player player : draftClass) {
            DraftScoutManager scouts = new DraftScoutManager(3);
            scouts.addTarget(player);
            ScoutTarget target = scouts.findTarget(player);
            for (int day = 0; day < 60; day++) {
                scouts.advanceDay();
                String overall = target.getDisplayOverall(), potential = target.getDisplayPotential();
                for (int again = 0; again < 10; again++) {
                    require(overall.equals(target.getDisplayOverall()) && potential.equals(target.getDisplayPotential()),
                        "A estimativa mudou sem observação nova");
                }
            }
        }
    }

    private static void advance(League league, int days) {
        for (int day = 0; day < days; day++) league.advanceDateOneDay();
    }

    private static DraftScoutManager copy(DraftScoutManager original) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) { output.writeObject(original); }
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (DraftScoutManager) input.readObject();
        }
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
