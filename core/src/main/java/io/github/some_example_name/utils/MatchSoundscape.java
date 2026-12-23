package io.github.some_example_name.utils;

import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;

/**
 * Decide o que se ouve durante uma partida: quando o árbitro apita e como a
 * torcida reage. Não toca nada diretamente, só pede ao {@link Output}.
 */
public final class MatchSoundscape {
    public interface Output {
        void play(GameAudio.Cue cue, float volume);
        /** Volume contínuo da arquibancada, de 0 a 1. */
        void crowd(float level);
    }

    private static final float TENSION_LEVEL = .16f;
    private static final float PAUSED_FACTOR = .35f;
    private static final float SECONDS_BETWEEN_FOUL_WHISTLES = 1.5f;

    private final Output output;
    private final Match match;
    private final float baseLevel;
    private boolean tense;
    private boolean paused;
    private float surge;
    private float surgePerSecond;
    private float sinceFoul = SECONDS_BETWEEN_FOUL_WHISTLES;

    public MatchSoundscape(Output output, Match match) {
        this.output = output;
        this.match = match;
        baseLevel = .16f + .16f * occupancy(match);
    }

    public void kickoff() { output.play(GameAudio.Cue.KICKOFF, 1f); }

    public void halftime() {
        calmDown();
        output.play(GameAudio.Cue.HALFTIME, 1f);
    }

    public void fullTime() {
        calmDown();
        output.play(GameAudio.Cue.FULL_TIME, 1f);
        surge(.25f, 6f);
    }

    /** Ataque chegando ao último terço: a arquibancada sobe junto. */
    public void setTension(boolean tense) { this.tense = tense; }

    public void setPaused(boolean paused) { this.paused = paused; }

    /** Faltas, cartões e lances sem gol. O gol tem método próprio. */
    public void event(MatchEvent event) {
        if (event == null || event.type == null) return;
        switch (event.type) {
            case "FALTA":
            case "CARTAO":
                if (sinceFoul < SECONDS_BETWEEN_FOUL_WHISTLES) return;
                sinceFoul = 0f;
                output.play(GameAudio.Cue.FOUL, 1f);
                break;
            case "LESIONADO":
                output.play(GameAudio.Cue.FOUL, 1f);
                break;
            case "CHUTE":
            case "ESCANTEIO":
                output.play(GameAudio.Cue.CHANCE, support(event.isHomeTeam));
                surge(.12f, 3f);
                break;
            default:
                break;
        }
    }

    public void goal(boolean homeTeam) {
        float support = support(homeTeam);
        output.play(GameAudio.Cue.GOAL, support);
        // O gol visitante também se ouve pela decepção de quem é da casa.
        if (support < 1f) output.play(GameAudio.Cue.GROAN, .8f);
        surge(.55f * support, 8f);
    }

    /** Fora do tempo normal: cada cobrança decide se há festa ou lamento. */
    public void penaltyKick(boolean homeTeam, boolean scored) {
        if (scored) goal(homeTeam);
        else output.play(GameAudio.Cue.GROAN, support(homeTeam));
    }

    public void update(float delta) {
        if (!paused) {
            sinceFoul += delta;
            surge = Math.max(0f, surge - surgePerSecond * delta);
        }
        float level = baseLevel + (tense ? TENSION_LEVEL : 0f) + surge;
        output.crowd(paused ? level * PAUSED_FACTOR : level);
    }

    /** A partida saiu da tela. */
    public void stop() { output.crowd(0f); }

    private void calmDown() {
        tense = false;
        surge = 0f;
    }

    private void surge(float amount, float seconds) {
        surge = Math.max(surge, amount);
        surgePerSecond = surge / seconds;
    }

    /** A final é em campo neutro; nos outros jogos, a casa tem mais gente. */
    private float support(boolean homeTeam) {
        return homeTeam || match.isFinalMatch() ? 1f : .5f;
    }

    private static float occupancy(Match match) {
        if (!match.isAttendanceCalculated() || match.getHomeTeam() == null) return .7f;
        int capacity = Math.max(1, match.getHomeTeam().getOperationalStadiumCapacity());
        return Math.min(1f, match.getAttendance() / (float) capacity);
    }
}
