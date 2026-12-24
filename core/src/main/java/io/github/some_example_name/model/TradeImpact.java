package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.List;

/** O que a troca muda dentro de campo e na folha de um dos clubes. */
public final class TradeImpact {
    private static final String[] DEFAULT_SLOTS = {"GK", "LB", "CB", "CB", "RB", "CDM", "CM", "CAM", "LW", "ST", "RW"};

    private final double before;
    private final double after;
    private final long payrollDelta;
    private final String highlight;
    private final boolean improves;

    private TradeImpact(double before, double after, long payrollDelta, String highlight, boolean improves) {
        this.before = before;
        this.after = after;
        this.payrollDelta = payrollDelta;
        this.highlight = highlight;
        this.improves = improves;
    }

    public double getElevenBefore() { return before; }
    public double getElevenAfter() { return after; }
    public double getElevenDelta() { return after - before; }
    public long getPayrollDelta() { return payrollDelta; }
    /** Frase curta com o efeito esportivo mais importante. */
    public String getHighlight() { return highlight; }
    public boolean improves() { return improves; }

    public static TradeImpact forClub(Club club, List<Player> leaving, List<Player> arriving) {
        List<Player> squad = new ArrayList<>(club.getSquad());
        List<String> slots = slots(club);
        List<Player> current = eleven(slots, squad);
        squad.removeAll(leaving);
        squad.addAll(arriving);
        List<Player> future = eleven(slots, squad);
        double before = average(slots, current), after = average(slots, future);

        long payroll = arriving.stream().mapToLong(Player::getAnnualSalary).sum()
            - leaving.stream().mapToLong(Player::getAnnualSalary).sum();
        String highlight = "O time titular não muda";
        boolean improves = after >= before;
        int biggest = 0;
        for (int slot = 0; slot < slots.size(); slot++) {
            int change = effective(slots.get(slot), future.get(slot)) - effective(slots.get(slot), current.get(slot));
            if (Math.abs(change) <= Math.abs(biggest)) continue;
            biggest = change;
            highlight = (change > 0 ? "Reforça " : "Enfraquece ") + slots.get(slot) + ": "
                + effective(slots.get(slot), current.get(slot)) + " → " + effective(slots.get(slot), future.get(slot));
        }
        if (biggest == 0) {
            for (Player player : arriving) if (player.getAge() <= 22) highlight = player.getName() + " é aposta para o futuro";
        }
        return new TradeImpact(before, after, payroll, highlight, improves);
    }

    private static List<String> slots(Club club) {
        List<String> slots = new ArrayList<>();
        List<Player> lineup = club.getStartingXI();
        if (lineup != null) for (Player player : lineup) if (player != null) slots.add(player.getPosition());
        if (slots.size() != 11) {
            slots.clear();
            for (String slot : DEFAULT_SLOTS) slots.add(slot);
        }
        return slots;
    }

    /** Cada vaga fica com quem rende mais nela; a mesma regra vale para o antes e o depois. */
    private static List<Player> eleven(List<String> slots, List<Player> squad) {
        List<Player> free = new ArrayList<>(squad), chosen = new ArrayList<>();
        for (String slot : slots) {
            Player best = null;
            for (Player player : free) {
                if (best == null || effective(slot, player) > effective(slot, best)) best = player;
            }
            chosen.add(best);
            free.remove(best);
        }
        return chosen;
    }

    private static double average(List<String> slots, List<Player> eleven) {
        double total = 0d;
        for (int slot = 0; slot < slots.size(); slot++) total += effective(slots.get(slot), eleven.get(slot));
        return total / slots.size();
    }

    private static int effective(String slot, Player player) {
        if (player == null) return 40;
        if (slot.equals(player.getPosition())) return player.getOverall();
        if (player.getSecondaryPosition() != null && slot.equals(player.getSecondaryPosition().name())) return player.getOverall() - 1;
        boolean sameArea = TradeRosterImpactEvaluator.positionGroup(slot)
            .equals(TradeRosterImpactEvaluator.positionGroup(player.getPosition()));
        return player.getOverall() - (sameArea ? 5 : 18);
    }
}
