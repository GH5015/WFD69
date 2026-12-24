package io.github.some_example_name.model;

/** Conversa de vestiário no intervalo. A frase certa depende do placar. */
public enum TeamTalk {
    PRAISE("ELOGIAR", "Dá confiança a quem está na frente; soa falso para quem perde."),
    DEMAND("COBRAR", "Mexe com quem está atrás ou empata; irrita quem está vencendo."),
    FOCUS("CORRIGIR", "Ajuste sereno: ganho pequeno, sem risco.");

    private final String label, hint;

    TeamTalk(String label, String hint) { this.label = label; this.hint = hint; }

    public String getLabel() { return label; }
    public String getHint() { return hint; }

    /** Embalo com que o time volta do vestiário. */
    public float momentumFor(int goalDifference) {
        if (this == FOCUS) return .12f;
        if (this == PRAISE) return goalDifference > 0 ? .30f : goalDifference == 0 ? .10f : -.18f;
        return goalDifference < 0 ? .34f : goalDifference == 0 ? .20f : -.18f;
    }

    public String reactionFor(int goalDifference) {
        float effect = momentumFor(goalDifference);
        if (effect >= .25f) return "O vestiário comprou a ideia. O time volta voando!";
        if (effect >= .15f) return "Olhares firmes. O time volta mais ligado.";
        if (effect > 0f) return "O grupo ouviu e volta concentrado.";
        return "A conversa caiu mal. O time volta desconfiado.";
    }

    public static TeamTalk best(int goalDifference) { return goalDifference > 0 ? PRAISE : DEMAND; }
}
