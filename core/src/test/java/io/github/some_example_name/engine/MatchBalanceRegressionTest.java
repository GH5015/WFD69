package io.github.some_example_name.engine;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SetPiece;

import java.util.Date;

/**
 * Equilíbrio estatístico do motor: dois elencos idênticos se enfrentam muitas
 * vezes. As margens são folgadas para o acaso não derrubar a suíte.
 */
public final class MatchBalanceRegressionTest {
    private static final int BASELINE_MATCHES = 1200;
    private static final int EXTREME_MATCHES = 250;
    private static final float[] NEUTRAL = {50f, 50f, 50f, 50f, 50f};

    public static void main(String[] args) {
        possessionIsProportional();
        goalChanceFollowsXg();

        MatchOddsService.Probabilities finalOdds = MatchOddsService.calculate(
            club(new GameDatabase()), club(new GameDatabase()), true);
        require(Math.abs(finalOdds.homeWinPercent - finalOdds.awayWinPercent) <= 1,
            "Final em sede neutra favorece um dos lados");

        Series neutral = play(NEUTRAL, BASELINE_MATCHES);
        require(neutral.homeWins > neutral.awayWins * 1.05d,
            "Mando de campo não aparece nos resultados: " + neutral.homeWins + " x " + neutral.awayWins);
        require(neutral.homeWins < neutral.awayWins * 2.2d, "Mando de campo exagerado");
        double conversion = neutral.goals / neutral.xg;
        require(conversion > .80d && conversion < 1.25d, "Gols não acompanham o xG: " + conversion);
        require(neutral.goalsWithoutShot == 0, "Time marcou mais gols do que chutes no alvo");

        require(neutral.corners > 3000 && neutral.cornerShots > neutral.corners * .28d && neutral.cornerShots < neutral.corners * .50d,
            "Escanteios que viram finalização: " + neutral.cornerShots + " de " + neutral.corners);
        require(neutral.cornerGoals > neutral.corners * .022d && neutral.cornerGoals < neutral.corners * .065d,
            "Gols de escanteio: " + neutral.cornerGoals + " de " + neutral.corners);

        Series knockout = play(NEUTRAL, BASELINE_MATCHES, "QUARTAS");
        double caution = knockout.goals / neutral.goals;
        require(caution > .55d && caution < .92d, "Mata-mata sem cautela na medida: " + caution);

        // Ritmo, mentalidade, passe, amplitude e pressão; um extremo por vez.
        for (int slider = 0; slider < NEUTRAL.length; slider++) {
            for (float value : new float[] {0f, 100f}) {
                float[] tactics = NEUTRAL.clone();
                tactics[slider] = value;
                double points = play(tactics, EXTREME_MATCHES).pointsPerMatch();
                require(points < 1.95d, "Controle " + slider + " em " + value
                    + " domina um elenco igual: " + points + " pontos por jogo");
            }
        }
        System.out.println("Match balance: possession, home edge, xG, corners, knockouts and tactical extremes OK.");
    }

    private static void possessionIsProportional() {
        Club home = club(new GameDatabase());
        Club away = club(new GameDatabase());
        TacticalModifiers neutral = TacticalEngine.calculateModifiers(50f, 50f, 50f, 50f, 50f);
        TacticalModifiers shortPassing = TacticalEngine.calculateModifiers(50f, 50f, 0f, 50f, 50f);
        double even = PossessionEngine.homePossessionChance(
            home, neutral, PossessionEngine.HOME_POSSESSION_FACTOR, away, neutral, 1d);
        double favored = PossessionEngine.homePossessionChance(
            home, shortPassing, PossessionEngine.HOME_POSSESSION_FACTOR, away, neutral, 1d);
        require(even > .50d && even < .56d, "Posse do mandante fora do esperado: " + even);
        require(favored > even && favored < .70d, "Passe curto monopoliza a posse: " + favored);
    }

    private static void goalChanceFollowsXg() {
        double goals = MatchEngine.goalProbabilityOnTarget(.20d, 1d) * MatchEngine.REFERENCE_ON_TARGET_RATE;
        require(Math.abs(goals - .20d) < .0001d, "Chance no alvo não reproduz o xG do chute");
        require(MatchEngine.goalProbabilityOnTarget(.85d, 1.12d) < 1d, "Chute virou gol automático");
    }

    private static Series play(float[] tactics, int matches) { return play(tactics, matches, "REGULAR"); }

    private static Series play(float[] tactics, int matches, String stage) {
        Club tested = club(new GameDatabase());
        Club rival = club(new GameDatabase());
        apply(tested, tactics);
        apply(rival, NEUTRAL);
        Series series = new Series();
        for (int index = 0; index < matches; index++) {
            rest(tested);
            rest(rival);
            boolean atHome = index % 2 == 0;
            Match match = atHome ? new Match(tested, rival) : new Match(rival, tested);
            match.setDate(new Date(0L));
            match.setStage(stage);
            new MatchEngine() {
                @Override public MatchEvent simulateMinute(Match played, int minute) {
                    MatchEvent event = super.simulateMinute(played, minute);
                    SetPiece piece = event == null ? null : event.getSetPiece();
                    if (piece != null && piece.getKind() == SetPiece.Kind.CORNER) {
                        series.corners++;
                        if (piece.getFinish() != null) series.cornerShots++;
                        if (piece.getFinish() == SetPiece.Finish.GOAL) series.cornerGoals++;
                        require((piece.getFinish() == SetPiece.Finish.GOAL) == "GOL".equals(event.type),
                            "Escanteio e placar discordam: " + event.description);
                    }
                    return event;
                }
            }.simulate(match);
            series.add(match, atHome);
        }
        return series;
    }

    private static Club club(GameDatabase database) {
        Club club = database.getClubs().get(0);
        club.setUserControlled(false);
        club.autoSelectBestFormationAndXI();
        return club;
    }

    private static void apply(Club club, float[] tactics) {
        club.setTempo(tactics[0]);
        club.setMentalityValue(tactics[1]);
        club.setPassing(tactics[2]);
        club.setWidth(tactics[3]);
        club.setPressure(tactics[4]);
    }

    private static void rest(Club club) {
        club.resetSquadMorale();
        for (Player player : club.getSquad()) {
            player.recoverFromInjury(999);
            player.recover(60, 1d);
            while (player.isSuspended()) player.decreaseSuspension();
        }
    }

    private static final class Series {
        int homeWins, awayWins, points, matches, goalsWithoutShot, corners, cornerShots, cornerGoals;
        double goals, xg;

        void add(Match match, boolean testedAtHome) {
            int home = match.getHomeGoals();
            int away = match.getAwayGoals();
            matches++;
            goals += home + away;
            xg += match.getHomeXG() + match.getAwayXG();
            if (home > away) homeWins++;
            if (away > home) awayWins++;
            if (home > match.getHomeShotsOnTarget() || away > match.getAwayShotsOnTarget()) goalsWithoutShot++;
            if (home == away) points++;
            else if ((home > away) == testedAtHome) points += 3;
        }

        double pointsPerMatch() { return points / (double) matches; }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
