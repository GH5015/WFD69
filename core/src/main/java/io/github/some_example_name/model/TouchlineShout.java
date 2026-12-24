package io.github.some_example_name.model;

/** Ordens gritadas da beira do campo. Valem por alguns minutos e têm sempre um preço. */
public enum TouchlineShout {
    PRESS("PRA CIMA!", "Mais força no ataque; a defesa se expõe e o time cansa mais.",
        "manda o time para cima!", 2.2d, -2.2d, 1.35d),
    HOLD("SEGURA!", "Defesa mais firme; o time quase não ataca.",
        "pede para segurar o jogo.", -2.0d, 2.0d, .90d),
    ENCOURAGE("ACREDITA!", "Empurra o time inteiro. Rende mais atrás no placar e nada com vantagem folgada.",
        "incendeia o time: \"Acredita!\"", .8d, .8d, 1.10d),
    CALM("CALMA!", "Esfria a partida quando o rival está embalado e poupa pernas.",
        "acalma o time e esfria o jogo.", 0d, .5d, .85d);

    private final String label, effect, narration;
    private final double attack, defense, fatigue;

    TouchlineShout(String label, String effect, String narration, double attack, double defense, double fatigue) {
        this.label = label; this.effect = effect; this.narration = narration;
        this.attack = attack; this.defense = defense; this.fatigue = fatigue;
    }

    public String getLabel() { return label; }
    public String getEffect() { return effect; }
    public String getNarration() { return narration; }

    /** Pontos somados aos duelos do time quando ele ataca ou defende. */
    double duelPoints(boolean attacking, int goalDifference) {
        double points = attacking ? attack : defense;
        if (this != ENCOURAGE) return points;
        return goalDifference >= 2 ? 0d : goalDifference < 0 ? points * 2d : points;
    }

    double getFatigueMultiplier() { return fatigue; }
}
