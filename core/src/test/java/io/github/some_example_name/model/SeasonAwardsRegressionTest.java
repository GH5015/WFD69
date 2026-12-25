package io.github.some_example_name.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;

/** Finalistas e vencedores dos prêmios anuais: coerentes entre si, com quem jogou e com saves antigos. */
public final class SeasonAwardsRegressionTest {
    public static void main(String[] args) throws Exception {
        League league = new League("WFL", 1969);
        Position[] positions = {Position.GK, Position.LB, Position.CB, Position.CB, Position.RB, Position.CM, Position.CM,
            Position.CAM, Position.LW, Position.RW, Position.ST};
        for (int club = 0; club < 4; club++) {
            Club team = new Club("Clube " + club, "Brasil", "Ocidental", 70, 1_000_000, "Campo", "logo.png");
            league.addClub(team);
            for (int index = 0; index < positions.length; index++) {
                Player player = player("Jogador " + club + "-" + index, positions[index], index == 5 ? 19 : 25, 70 + club);
                team.addPlayerToSquad(player);
                play(player, 20, 6d + club * .3d + index * .02d);
                for (int goal = 0; goal < index * (club + 1); goal++) player.addGoal();
                for (int assist = 0; assist < (11 - index) * (club + 1); assist++) player.addAssist();
            }
        }
        // Craque, goleiro e novato que não entraram em campo: o overall não pode dar prêmio.
        Club first = league.getClubs().get(0);
        first.addPlayerToSquad(player("Banco GK", Position.GK, 25, 99));
        first.addPlayerToSquad(player("Banco ST", Position.ST, 18, 99));

        LeagueHistory history = league.getHistory();
        history.captureSeason(league);
        LeagueHistory.SeasonRecord record = history.findSeason(1969);
        for (AwardCategory category : AwardCategory.values()) check(history, record, category);
        for (LeagueHistory.TeamOfYearMember member : record.getTeamOfYear())
            require(!member.getPlayerName().startsWith("Banco"), "Reserva sem jogos na seleção: " + member.getPlayerName());
        require(record.getTeamOfYear().size() == 11, "Seleção incompleta: " + record.getTeamOfYear().size());

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(history); }
        LeagueHistory loaded;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) { loaded = (LeagueHistory) in.readObject(); }
        LeagueHistory.SeasonRecord saved = loaded.findSeason(1969);
        for (AwardCategory category : AwardCategory.values()) check(loaded, saved, category);

        // Save anterior à cerimônia: só o vencedor, tirado da carreira.
        java.lang.reflect.Field field = LeagueHistory.SeasonRecord.class.getDeclaredField("nominees");
        field.setAccessible(true);
        field.set(saved, null);
        for (AwardCategory category : AwardCategory.values()) {
            List<LeagueHistory.AwardNominee> old = loaded.getNominees(saved, category);
            require(old.size() == 1 && old.get(0).getPlayerName().equals(saved.winnerOf(category)), "Save antigo perdeu o vencedor de " + category);
            require(old.get(0).getAppearances() == 20, "Save antigo perdeu os números de " + category);
        }
        System.out.println("Season awards: finalists, winners, bench players and old saves OK.");
    }

    private static void check(LeagueHistory history, LeagueHistory.SeasonRecord record, AwardCategory category) {
        List<LeagueHistory.AwardNominee> nominees = history.getNominees(record, category);
        require(nominees.size() == 3, category + ": finalistas " + nominees.size());
        require(nominees.get(0).getPlayerName().equals(record.winnerOf(category)), category + ": o vencedor não é o primeiro finalista");
        java.util.Set<String> names = new java.util.HashSet<>();
        for (LeagueHistory.AwardNominee nominee : nominees) {
            require(names.add(nominee.getPlayerName()), category + ": finalista repetido");
            require(nominee.getAppearances() > 0, category + ": finalista que não jogou");
        }
    }

    private static void play(Player player, int matches, double rating) {
        for (int match = 0; match < matches; match++) {
            player.addSeasonAppearance();
            player.addSeasonMinutes(90);
            player.addSeasonRating(rating);
        }
    }

    private static Player player(String name, Position position, int age, int overall) {
        return new Player(name, "Brasil", position, null, age,
            new TechnicalAttributes(overall, overall, overall, overall, overall, overall), 90, 10_000);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
