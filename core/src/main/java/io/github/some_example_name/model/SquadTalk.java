package io.github.some_example_name.model;

/** Assuntos de uma conversa individual. O efeito depende da fase do atleta. */
public enum SquadTalk {
    PRAISE("ELOGIAR", "Bom para quem vem jogando bem; soa falso em má fase."),
    DEMAND("COBRAR", "Acorda quem está em má fase; magoa quem já está abatido."),
    EXPLAIN_ROLE("EXPLICAR O PAPEL", "Quem joga pouco reclama menos por alguns jogos.");

    private final String label, hint;

    SquadTalk(String label, String hint) { this.label = label; this.hint = hint; }

    public String getLabel() { return label; }
    public String getHint() { return hint; }
}
