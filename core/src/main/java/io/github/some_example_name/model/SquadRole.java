package io.github.some_example_name.model;

import java.io.Serializable;

/** Expectativa de utilização que orienta a satisfação do atleta no elenco. */
public enum SquadRole implements Serializable {
    STAR("ESTRELA", 81),
    IMPORTANT("IMPORTANTE", 68),
    ROTATION("ROTAÇÃO", 43),
    RESERVE("RESERVA", 18),
    PROSPECT("PROSPECTO", 27),
    DEPTH("PROFUNDIDADE", 8);

    private final String label;
    private final int expectedMinutesPerMatch;

    SquadRole(String label, int expectedMinutesPerMatch) {
        this.label = label;
        this.expectedMinutesPerMatch = expectedMinutesPerMatch;
    }

    public String getLabel() { return label; }
    public int getExpectedMinutesPerMatch() { return expectedMinutesPerMatch; }
}
