package io.github.some_example_name.model;

/** Tamanhos de promessa de minutos. Quanto maior a meta, maior o ganho e o custo de quebrar. */
public enum PlayingTimeGoal {
    SHORT(3, 5, 3, 4, 10),
    MEDIUM(5, 8, 4, 6, 13),
    LONG(8, 12, 5, 8, 16);

    private final int starts, matches, trust, reward, penalty;

    PlayingTimeGoal(int starts, int matches, int trust, int reward, int penalty) {
        this.starts = starts;
        this.matches = matches;
        this.trust = trust;
        this.reward = reward;
        this.penalty = penalty;
    }

    public int getStarts() { return starts; }
    /** Partidas do clube, com o atleta disponível, dentro do prazo. */
    public int getMatches() { return matches; }
    /** Moral ganha ao ouvir a promessa. */
    public int getTrust() { return trust; }
    public int getReward() { return reward; }
    public int getPenalty() { return penalty; }
}
