package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Redistribui os mesmos atletas nos espaços de uma formação, sem trocar quem joga. */
public final class LineupArranger {
    private LineupArranger() { }

    /** Muda a formação levando cada titular para o espaço em que ele rende mais. */
    public static void changeFormation(Club club, Formation formation) {
        if (club == null || formation == null) return;
        Map<Integer, Player> arranged = arrange(formation.getPositionSlots(), club.getTacticsMap().values());
        club.setFormation(formation);
        club.getTacticsMap().clear();
        for (Map.Entry<Integer, Player> entry : arranged.entrySet()) {
            club.assignPlayerToSlot(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Combinação de maior soma de OVR efetivo. Com menos atletas do que espaços
     * (expulsão, lesão), os que menos fazem falta ficam vagos.
     */
    static Map<Integer, Player> arrange(List<String> slots, Collection<Player> lineup) {
        List<Player> players = new ArrayList<>();
        for (Player player : lineup) if (player != null) players.add(player);
        int slotCount = Math.min(11, slots.size());
        int playerCount = Math.min(slotCount, players.size());
        int[] best = new int[1 << slotCount];
        int[] chosen = new int[1 << slotCount];
        java.util.Arrays.fill(best, -1);
        best[0] = 0;
        int result = 0;
        for (int mask = 0; mask < best.length; mask++) {
            if (best[mask] < 0) continue;
            int player = Integer.bitCount(mask);
            if (player == playerCount) {
                if (Integer.bitCount(result) != playerCount || best[mask] > best[result]) result = mask;
                continue;
            }
            for (int slot = 0; slot < slotCount; slot++) {
                if ((mask & 1 << slot) != 0) continue;
                int next = mask | 1 << slot;
                int value = best[mask] + players.get(player).getEffectiveOverallForPosition(slots.get(slot));
                if (value > best[next]) {
                    best[next] = value;
                    chosen[next] = slot;
                }
            }
        }
        Map<Integer, Player> arranged = new HashMap<>();
        for (int player = playerCount - 1; player >= 0; player--) {
            arranged.put(chosen[result], players.get(player));
            result &= ~(1 << chosen[result]);
        }
        return arranged;
    }
}
