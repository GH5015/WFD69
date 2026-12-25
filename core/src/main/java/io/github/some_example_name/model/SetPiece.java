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

    /** Como terminou a finalização nascida da cobrança. */
    public enum Finish { GOAL, SAVE, WIDE }

    private final Kind kind;
    private final boolean homeTaking;
    private final int takerSlot;
    private final String takerName;
    private final int rivalSlot;
    private final int rivalNumber;
    /** Só escanteios que viram finalização; nulo nos demais e em saves antigos. */
    private Finish finish;
    private int finisherSlot;
    private String finishText;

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

    public SetPiece withFinish(Finish result, int slot, String text) {
        finish = result; finisherSlot = slot; finishText = text;
        return this;
    }

    public Finish getFinish() { return finish; }
    public int getFinisherSlot() { return finish == null ? -1 : finisherSlot; }
    public String getFinishText() { return finishText; }
    public Kind getKind() { return kind; }
    public boolean isHomeTaking() { return homeTaking; }
    public int getTakerSlot() { return takerSlot; }
    public String getTakerName() { return takerName; }
    public int getRivalSlot() { return rivalSlot; }
    public int getRivalNumber() { return rivalNumber; }
}
