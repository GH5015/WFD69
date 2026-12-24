package io.github.some_example_name.engine;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Transforma o resultado de uma disputa já resolvida pelo motor na ordem de
 * cobranças que a transmissão mostra. Não altera a partida.
 */
public final class PenaltyShootoutScript {
    private PenaltyShootoutScript() { }

    public static final class Kick {
        public final boolean home;
        public final boolean scored;
        public final Player kicker;
        public final Player keeper;

        private Kick(boolean home, boolean scored, Player kicker, Player keeper) {
            this.home = home;
            this.scored = scored;
            this.kicker = kicker;
            this.keeper = keeper;
        }
    }

    public static List<Kick> build(Match match) {
        Club home = match.getHomeTeam();
        Club away = match.getAwayTeam();
        int rounds = match.getPenaltyShootoutRounds();
        boolean[][] results = distribute(rounds, match.getHomePenaltyGoals(), match.getAwayPenaltyGoals(),
            31L * home.getName().hashCode() + away.getName().hashCode());

        List<Player> homeKickers = kickers(home);
        List<Player> awayKickers = kickers(away);
        Player homeKeeper = goalkeeper(home);
        Player awayKeeper = goalkeeper(away);
        List<Kick> kicks = new ArrayList<>();
        for (int round = 0; round < rounds; round++) {
            kicks.add(new Kick(true, results[0][round], kicker(homeKickers, round), awayKeeper));
            kicks.add(new Kick(false, results[1][round], kicker(awayKickers, round), homeKeeper));
        }
        return kicks;
    }

    private static boolean[][] distribute(int rounds, int homeGoals, int awayGoals, long seed) {
        Random random = new Random(seed);
        if (rounds <= 5) return new boolean[][] {shuffled(rounds, homeGoals, random), shuffled(rounds, awayGoals, random)};

        // Morte súbita: tudo igual até a última rodada, que decide.
        boolean homeWins = homeGoals > awayGoals;
        boolean[] shared = shuffled(rounds - 1, Math.min(homeGoals, awayGoals), random);
        boolean[][] result = new boolean[2][rounds];
        System.arraycopy(shared, 0, result[0], 0, shared.length);
        System.arraycopy(shared, 0, result[1], 0, shared.length);
        result[0][rounds - 1] = homeWins;
        result[1][rounds - 1] = !homeWins;
        return result;
    }

    private static boolean[] shuffled(int kicks, int goals, Random random) {
        List<Boolean> values = new ArrayList<>();
        for (int index = 0; index < kicks; index++) values.add(index < goals);
        Collections.shuffle(values, random);
        boolean[] result = new boolean[kicks];
        for (int index = 0; index < kicks; index++) result[index] = values.get(index);
        return result;
    }

    private static List<Player> kickers(Club club) {
        List<Player> candidates = new ArrayList<>(club.getStartingXI());
        candidates.removeAll(Collections.singleton(null));
        if (candidates.isEmpty()) candidates.addAll(club.getSquad());
        candidates.sort((left, right) -> Integer.compare(
            right.getTechnicalAttributes().getAtaque(), left.getTechnicalAttributes().getAtaque()));
        return candidates;
    }

    private static Player kicker(List<Player> candidates, int round) {
        return candidates.isEmpty() ? null : candidates.get(round % candidates.size());
    }

    private static Player goalkeeper(Club club) {
        for (Player player : club.getStartingXI()) if (isGoalkeeper(player)) return player;
        for (Player player : club.getSquad()) if (isGoalkeeper(player)) return player;
        return null;
    }

    private static boolean isGoalkeeper(Player player) {
        return player != null && player.getPrimaryPosition().isGoalkeeper();
    }
}
