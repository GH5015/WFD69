package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** O botão de melhor time: nível e condição física juntos, sem desperdiçar ninguém. */
public final class BestLineupRegressionTest {
    public static void main(String[] args) {
        Club club = new Club("Teste", "Brasil", "Ocidental", 80, 40_000_000, "Arena", "santos.png");
        List<Player> squad = new ArrayList<>();
        String[] positions = {"GK", "RB", "CB", "CB", "LB", "CDM", "CM", "CAM", "RW", "LW", "ST"};
        for (String position : positions) { squad.add(player(position + " titular " + squad.size(), position, 84)); squad.add(player(position + " reserva " + squad.size(), position, 78)); }
        club.setSquad(squad);
        club.setFormation(Formation.F_433);
        club.autoSelectXI();
        require(club.getStartingXI().size() == 11 && club.getStartingXI().stream().allMatch(p -> p.getName().contains("titular")), "Descansados, os melhores jogam");
        require(BestLineup.rested(squad, Formation.F_433).isEmpty(), "Ninguém deveria ser poupado");

        Player striker = squad.get(20);
        tire(striker, 85);
        club.autoSelectXI();
        require(club.getStartingXI().contains(striker), "Cansaço leve não tira o melhor");
        tire(striker, 45);
        club.autoSelectXI();
        require(!club.getStartingXI().contains(striker), "Exausto deveria ser poupado");
        require(BestLineup.rested(squad, Formation.F_433).contains(striker), "Poupado não informado");
        for (Player player : squad) tire(player, 45);
        club.autoSelectXI();
        require(club.getStartingXI().contains(striker), "Com todos cansados, vale a qualidade");

        // A soma das onze vagas nunca perde para trocas simples, em elencos e condições variados.
        Random random = new Random(69);
        for (int round = 0; round < 60; round++) {
            List<Player> mixed = new ArrayList<>();
            for (int i = 0; i < 24; i++) {
                Player player = player("J" + i, i < 2 ? "GK" : positions[1 + random.nextInt(10)], 60 + random.nextInt(35));
                tire(player, 40 + random.nextInt(61));
                mixed.add(player);
            }
            for (Formation formation : Formation.values()) {
                BestLineup.Choice choice = new BestLineup(mixed).pick(formation);
                List<String> slots = formation.getPositionSlots();
                require(choice.players.size() == 11 && choice.players.values().stream().distinct().count() == 11, "Time incompleto");
                for (int a = 0; a < 11; a++) {
                    Player one = choice.players.get(a);
                    require((one.getPrimaryPosition() == Position.GK) == "GK".equals(slots.get(a)), "Goleiro na linha");
                    for (int b = a + 1; b < 11; b++) {
                        Player two = choice.players.get(b);
                        double now = BestLineup.rate(one, slots.get(a)) + BestLineup.rate(two, slots.get(b));
                        require(now + 1e-6 >= BestLineup.rate(two, slots.get(a)) + BestLineup.rate(one, slots.get(b)), "Troca melhoraria o time");
                    }
                    for (Player other : mixed) if (!choice.players.containsValue(other))
                        require(BestLineup.rate(one, slots.get(a)) + 1e-6 >= BestLineup.rate(other, slots.get(a)), "Reserva melhor ficou fora");
                }
            }
        }
        require(new BestLineup(squad.subList(0, 7)).pick(Formation.F_442).players.size() == 7, "Elenco curto");
        System.out.println("Best lineup: level and condition average, rested players and optimal assignment OK.");
    }

    private static void tire(Player player, int condition) { set(player, "fatigue", condition); }

    private static Player player(String name, String position, int overall) {
        Player player = new Player(name, "Brasil", Position.valueOf(position), null, 25,
            new TechnicalAttributes(overall, overall, overall, overall, overall, overall), overall, 100_000d);
        set(player, "overall", overall);
        return player;
    }

    private static void set(Player player, String field, int value) {
        try {
            java.lang.reflect.Field target = Player.class.getDeclaredField(field);
            target.setAccessible(true);
            target.setInt(player, value);
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
