package io.github.some_example_name.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Mesa de negociações do usuário: quem está à disposição e a paciência de cada clube. */
public final class TradeDesk implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final long DAY = 86_400_000L;

    public static final int MAX_PATIENCE = 3;
    public static final int MAX_LISTED = 5;
    /** Dias sem conversa depois que o clube perde a paciência. */
    static final int CLOSED_DAYS = 14;
    /** Um ponto de paciência volta a cada semana sem nova recusa. */
    static final int RECOVERY_DAYS = 7;

    private final Set<String> listed = new LinkedHashSet<>();
    private final Map<String, Talks> talks = new HashMap<>();

    private static final class Talks implements Serializable {
        private static final long serialVersionUID = 1L;
        private int strikes;
        private long lastDay;
        /** A carreira começa em 1969, antes da época do calendário: zero já seria uma data futura. */
        private long closedUntil = Long.MIN_VALUE;
    }

    public boolean isListed(Player player) { return player != null && listed.contains(player.getId()); }

    /** Inclui ou retira o jogador; devolve falso se a lista já estiver cheia. */
    public boolean toggleListed(Club club, Player player) {
        if (player == null || club == null) return false;
        if (listed.remove(player.getId())) return true;
        if (listedPlayers(club).size() >= MAX_LISTED) return false;
        return listed.add(player.getId());
    }

    /** Só quem continua no elenco; trocado ou dispensado, o jogador sai da lista sozinho. */
    public List<Player> listedPlayers(Club club) {
        List<Player> players = new ArrayList<>();
        if (club == null) return players;
        for (Player player : club.getSquad()) if (isListed(player)) players.add(player);
        Set<String> present = new LinkedHashSet<>();
        for (Player player : players) present.add(player.getId());
        listed.retainAll(present);
        return players;
    }

    public int patience(Club club, Date today) {
        if (isClosed(club, today)) return 0;
        Talks record = talks.get(key(club));
        if (record == null) return MAX_PATIENCE;
        long recovered = Math.max(0L, day(today) - record.lastDay) / RECOVERY_DAYS;
        return (int) Math.min(MAX_PATIENCE, MAX_PATIENCE - record.strikes + recovered);
    }

    public boolean isClosed(Club club, Date today) { return daysClosed(club, today) > 0; }

    public int daysClosed(Club club, Date today) {
        Talks record = talks.get(key(club));
        long now = day(today);
        return record == null || record.closedUntil <= now ? 0 : (int) (record.closedUntil - now);
    }

    /** Desgasta a conversa; zerada a paciência, o clube se retira por duas semanas. */
    void strike(Club club, Date today, int strikes) {
        int left = patience(club, today) - strikes;
        Talks record = talks.computeIfAbsent(key(club), ignored -> new Talks());
        record.lastDay = day(today);
        if (left > 0) {
            record.strikes = MAX_PATIENCE - left;
        } else {
            record.strikes = 0;
            record.closedUntil = day(today) + CLOSED_DAYS;
        }
    }

    /** Negócio fechado renova a boa vontade. */
    public void dealClosed(Club club) { talks.remove(key(club)); }

    private static String key(Club club) { return club == null ? "" : club.getName(); }
    private static long day(Date date) { return date == null ? 0L : Math.floorDiv(date.getTime(), DAY); }
}
