package io.github.some_example_name.model;

import java.io.Serializable;

/**
 * Promessa de jogos como titular. O prazo é contado em partidas do clube, então
 * lesão, suspensão e cansaço empurram a data final em vez de gastar o prazo.
 */
public final class PlayingTimePromise implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status { ACTIVE, KEPT, BROKEN }

    private final PlayingTimeGoal goal;
    private int startsDone;
    private int matchesLeft;
    private int pausedMatches;
    private boolean riskWarned;

    PlayingTimePromise(PlayingTimeGoal goal) {
        this.goal = goal;
        this.matchesLeft = goal.getMatches();
    }

    /** Resolve assim que a meta é batida ou deixa de ser possível. */
    Status recordMatch(boolean started, boolean unavailable) {
        if (unavailable && !started) {
            pausedMatches++;
            return Status.ACTIVE;
        }
        matchesLeft = Math.max(0, matchesLeft - 1);
        if (started) startsDone++;
        if (startsDone >= goal.getStarts()) return Status.KEPT;
        return getStartsLeft() > matchesLeft ? Status.BROKEN : Status.ACTIVE;
    }

    /** Verdadeiro uma única vez, quando ele precisa começar todas as partidas restantes. */
    boolean consumeRiskWarning() {
        if (riskWarned || getStartsLeft() < matchesLeft) return false;
        riskWarned = true;
        return true;
    }

    public PlayingTimeGoal getGoal() { return goal; }
    public int getStartsDone() { return startsDone; }
    public int getStartsLeft() { return Math.max(0, goal.getStarts() - startsDone); }
    public int getMatchesLeft() { return matchesLeft; }
    public int getPausedMatches() { return pausedMatches; }
}
