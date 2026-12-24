package io.github.some_example_name.model;

import java.io.Serializable;

/** Bola parada resolvida pelo motor: quem cobra e quem cometeu a falta, para o campo reproduzir. */
public final class SetPiece implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Kind {
        CORNER("ESCANTEIO"), FREE_KICK("FALTA PERIGOSA"), FOUL("FALTA"), YELLOW_CARD("CARTÃO AMARELO"), RED_CARD("CARTÃO VERMELHO");

        private final String label;
        Kind(String label) { this.label = label; }
        public String getLabel() { return label; }
        /** Perto do gol: a transmissão desacelera e aproxima a câmera. */
        public boolean isDangerous() { return this == CORNER || this == FREE_KICK; }
    }

    private final Kind kind;
    private final boolean homeTaking;
    private final int takerSlot;
    private final String takerName;
    private final int rivalSlot;
    private final int rivalNumber;

    /**
     * @param homeTaking se a cobrança é do mandante
     * @param takerSlot espaço de quem cobra ou sofreu a falta; -1 quando não se sabe
     * @param rival marcador ou autor da falta, mesmo que já tenha sido expulso
     */
    public SetPiece(Kind kind, boolean homeTaking, int takerSlot, Player taker, int rivalSlot, Player rival) {
        this.kind = kind;
        this.homeTaking = homeTaking;
        this.takerSlot = takerSlot;
        this.takerName = taker == null ? null : taker.getName();
        this.rivalSlot = rivalSlot;
        this.rivalNumber = rival == null ? 0 : rival.getSquadNumber();
    }

    public Kind getKind() { return kind; }
    public boolean isHomeTaking() { return homeTaking; }
    public int getTakerSlot() { return takerSlot; }
    public String getTakerName() { return takerName; }
    public int getRivalSlot() { return rivalSlot; }
    public int getRivalNumber() { return rivalNumber; }
}
