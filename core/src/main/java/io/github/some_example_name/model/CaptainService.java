package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Liderança e troca da braçadeira. */
public final class CaptainService {
    public static final int CHANGE_INTERVAL_DAYS = 30;
    static final int REMOVED_CAPTAIN_MORALE = -8;
    static final int NEW_CAPTAIN_MORALE = 3;
    private static final int RESPECTED = 55;

    private CaptainService() { }

    /** De 0 a 100: idade vale até 35, tempo de clube até 30 e moral até 35. */
    public static int leadership(Player player) {
        double age = Math.max(0d, Math.min(35d, (player.getAge() - 18) * 2.5d));
        int tenure = Math.min(6, player.getSeasonsWithClub()) * 5;
        return (int) Math.round(age + tenure + player.getPersonalMorale() * .35d);
    }

    /** Parcela das derrotas em que o ambiente do grupo deixa de cair um ponto. */
    static double relief(int leadership) {
        return leadership >= 75 ? .67d : leadership >= RESPECTED ? .5d : leadership >= 35 ? .34d : 0d;
    }

    public static String describeRelief(int leadership) {
        double relief = relief(leadership);
        return relief >= .6d ? "Segura o grupo em 2 de cada 3 derrotas"
            : relief >= .5d ? "Segura o grupo em 1 de cada 2 derrotas"
            : relief > 0d ? "Segura o grupo em 1 de cada 3 derrotas"
            : "Ainda não segura o grupo nas derrotas";
    }

    static Player naturalLeader(List<Player> squad) {
        List<Player> ranked = new ArrayList<>(squad);
        ranked.sort((left, right) -> {
            int leadership = Integer.compare(leadership(right), leadership(left));
            return leadership != 0 ? leadership : Integer.compare(right.getOverall(), left.getOverall());
        });
        return ranked.isEmpty() ? null : ranked.get(0);
    }

    /** Null quando a troca é possível. */
    public static String changeBlock(League league, Club club, Player player) {
        if (player == null || player.getCurrentClub() != club) return "Ele não faz parte do elenco.";
        if (club.getCaptain() == player && club.isCaptainChosen()) return "Ele já é o capitão.";
        if (!club.isCaptainChosen()) return null;
        int days = LockerRoomService.daysBetween(club.getCaptainSince(), league.getCurrentDate());
        return days >= CHANGE_INTERVAL_DAYS ? null
            : "A braçadeira mudou há pouco. Nova troca em " + LockerRoomService.days(CHANGE_INTERVAL_DAYS - days) + ".";
    }

    /** Quem usava a faixa só por antiguidade a devolve sem mágoa; um capitão escolhido, não. */
    public static boolean changeHurts(Club club, Player player) {
        return club.isCaptainChosen() && club.getCaptain() != null && club.getCaptain() != player;
    }

    /** O grupo também sente quando perde um líder respeitado para alguém com menos liderança. */
    public static boolean changeShakesSquad(Club club, Player player) {
        return changeHurts(club, player) && leadership(club.getCaptain()) >= RESPECTED
            && leadership(club.getCaptain()) > leadership(player);
    }

    public static boolean appoint(League league, Club club, Player player) {
        if (changeBlock(league, club, player) != null) return false;
        Player previous = club.getCaptain();
        boolean shakes = changeShakesSquad(club, player);
        if (changeHurts(club, player)) previous.recordMoraleEvent(REMOVED_CAPTAIN_MORALE, "Perdeu a braçadeira de capitão");
        if (shakes) club.adjustSquadMorale(-1);
        player.recordMoraleEvent(NEW_CAPTAIN_MORALE, "Escolha como capitão");
        Date today = league.getCurrentDate();
        club.chooseCaptain(player, today);
        return true;
    }
}
