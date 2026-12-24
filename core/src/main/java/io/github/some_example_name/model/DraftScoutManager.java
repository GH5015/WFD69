package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

public class DraftScoutManager implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final List<ScoutTarget> activeTargets;
    private final List<ScoutTarget> completedTargets;
    private int scoutStars = 3;
    /** Zero em saves anteriores às estruturas; vale como nível 3. */
    private int facilityLevel;
    private final Set<String> favoritePlayerIds = new HashSet<>();
    /** Dia até o qual o lembrete de observação fica calado; nulo quando ninguém o adiou. */
    private java.util.Date reminderSilentUntil;
    private static final long DAY = 86_400_000L;
    private static final int REMINDER_INTERVAL_DAYS = 7;

    public DraftScoutManager(int scoutStars) {
        this.activeTargets = new ArrayList<>();
        this.completedTargets = new ArrayList<>();
        this.scoutStars = Math.max(1, Math.min(5, scoutStars));
    }

    /** Ritmo diário: 1,0% a 2,1% conforme o scout, ajustado pela central de scouting. */
    public double getDailyProgressRate() {
        return StaffImpact.scoutingDailyProgress(scoutStars) * StaffImpact.facilityScoutingMultiplier(getFacilityLevel());
    }

    public void advanceDay() {
        double rate = getDailyProgressRate();
        Iterator<ScoutTarget> iterator = activeTargets.iterator();
        while (iterator.hasNext()) {
            ScoutTarget target = iterator.next();
            target.advanceKnowledge(rate);
            if (target.isFullyScouted()) {
                iterator.remove();
                completedTargets.add(target);
            }
        }
    }

    public boolean addTarget(Player player) {
        if (isFull()) return false;
        if (containsPlayer(player)) return false;
        activeTargets.add(new ScoutTarget(player, scoutStars));
        return true;
    }

    public void removeTarget(ScoutTarget target) {
        activeTargets.remove(target);
    }

    public int getOverallClassKnowledge(int totalDraftPlayers) {
        if (totalDraftPlayers == 0) return 0;
        double sum = 0;
        for (ScoutTarget target : activeTargets) {
            sum += target.getKnowledgePercentage();
        }
        for (ScoutTarget target : completedTargets) {
            sum += target.getKnowledgePercentage();
        }
        return (int) (sum / totalDraftPlayers);
    }

    public List<ScoutTarget> getActiveTargets() { return activeTargets; }
    public List<ScoutTarget> getCompletedTargets() { return completedTargets; }
    public boolean isFull() { return activeTargets.size() >= getMaxScoutedPlayers(); }
    public boolean isActiveTarget(ScoutTarget target) { return activeTargets.contains(target); }
    public boolean containsPlayer(Player player) {
        if (player == null) return false;
        for (ScoutTarget target : activeTargets) {
            if (target.getPlayer().getId().equals(player.getId())) return true;
        }
        for (ScoutTarget target : completedTargets) {
            if (target.getPlayer().getId().equals(player.getId())) return true;
        }
        return false;
    }
    public int getScoutStars() { return scoutStars; }
    public void setScoutStars(int stars) {
        scoutStars = Math.max(1, Math.min(5, stars));
        for (ScoutTarget target : activeTargets) target.setScoutStars(scoutStars);
        for (ScoutTarget target : completedTargets) target.setScoutStars(scoutStars);
    }
    public int getFacilityLevel() { return facilityLevel <= 0 ? 3 : facilityLevel; }
    /** Atualiza scout e central de scouting conforme o clube. */
    public void syncWith(Club club) {
        setScoutStars(club.getStaffLevel(StaffRole.SCOUT));
        facilityLevel = club.getFacilityLevel(ClubFacility.SCOUTING);
    }
    public int getMaxScoutedPlayers() {
        return Math.max(2, 2 + scoutStars + StaffImpact.facilityScoutingSlots(getFacilityLevel()));
    }
    public boolean isFavorite(Player player) { return player != null && favoritePlayerIds.contains(player.getId()); }
    public void toggleFavorite(Player player) { if (player == null) return; if (!favoritePlayerIds.add(player.getId())) favoritePlayerIds.remove(player.getId()); }
    public int getFreeSlots() { return Math.max(0, getMaxScoutedPlayers() - activeTargets.size()); }

    public ScoutTarget findTarget(Player player) {
        if (player == null) return null;
        for (ScoutTarget target : activeTargets) if (target.getPlayer().getId().equals(player.getId())) return target;
        for (ScoutTarget target : completedTargets) if (target.getPlayer().getId().equals(player.getId())) return target;
        return null;
    }

    /** Dias de observação até o conhecimento chegar ao percentual pedido. */
    public int daysUntil(double fromKnowledge, double percentage) {
        double rate = getDailyProgressRate();
        return rate <= 0d ? 0 : (int) Math.ceil(Math.max(0d, percentage - fromKnowledge) / rate - 1e-9);
    }

    /** A equipe está parada: ninguém em observação e ainda há prospecto sem relatório. */
    public boolean isIdle(League league, List<Player> draftClass) {
        if (!activeTargets.isEmpty() || draftClass == null || !SeasonCalendar.isScoutingOpen(league)) return false;
        for (Player player : draftClass) if (!containsPlayer(player)) return true;
        return false;
    }

    public boolean isReminderDue(League league, List<Player> draftClass) {
        return isIdle(league, draftClass) && league != null && league.getCurrentDate() != null
            && (reminderSilentUntil == null || !league.getCurrentDate().before(reminderSilentUntil));
    }

    /** Quem preferiu seguir sem observar volta a ser lembrado depois de uma semana. */
    public void silenceReminder(java.util.Date today) {
        if (today != null) reminderSilentUntil = new java.util.Date(today.getTime() + REMINDER_INTERVAL_DAYS * DAY);
    }

    /**
     * Preenche as observações livres, primeiro com a alta prioridade e depois
     * na ordem recebida.
     * @return quantos prospectos passaram a ser observados
     */
    public int fillFreeSlots(List<Player> ranking) {
        int added = 0;
        for (Player player : ranking) if (isFavorite(player) && addTarget(player)) added++;
        for (Player player : ranking) if (addTarget(player)) added++;
        return added;
    }
}
