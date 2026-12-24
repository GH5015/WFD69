package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * O embalo da partida: quem cria, marca ou recupera a bola ganha confiança e
 * disputa melhor os lances seguintes; sem novos lances, tudo volta ao normal.
 * Também guarda as ordens da beira do campo e os momentos que viraram história.
 * Só existe durante o jogo: não vai para o save.
 */
public final class MatchFlow {
    public static final int SHOUTS_PER_MATCH = 4;
    public static final int SHOUT_MINUTES = 10;
    public static final int MINUTES_BETWEEN_SHOUTS = 12;
    /** Embalo máximo vale menos que o mando de campo (2,5 pontos por duelo). */
    private static final double MOMENTUM_DUEL_POINTS = 1.8d;
    private static final float DECAY = .93f;

    public enum MomentType { GOAL, RED_CARD, BIG_CHANCE, INJURY, SHOUT }

    public static final class Moment {
        public final int minute;
        public final MomentType type;
        public final boolean home;
        public final String text;

        private Moment(int minute, MomentType type, boolean home, String text) {
            this.minute = minute; this.type = type; this.home = home; this.text = text;
        }
    }

    private static final class Bench {
        private TouchlineShout shout;
        private int shoutMinute = -MINUTES_BETWEEN_SHOUTS;
        private int used;
        private boolean talked;
    }

    private final Bench home = new Bench();
    private final Bench away = new Bench();
    private final List<Moment> moments = new ArrayList<>();
    /** De -1 (visitante embalado) a 1 (mandante embalado). */
    private float momentum;
    private int minute;

    public float getMomentum() { return momentum; }
    public List<Moment> getMoments() { return Collections.unmodifiableList(moments); }

    /** Embalo visto por um dos lados. */
    public float getMomentum(boolean homeSide) { return homeSide ? momentum : -momentum; }

    /** Chamado pelo motor antes de jogar o minuto. */
    public void beginMinute(int currentMinute) {
        minute = currentMinute;
        momentum *= DECAY;
        if (momentum < 0f && activeShout(true) == TouchlineShout.CALM
            || momentum > 0f && activeShout(false) == TouchlineShout.CALM) momentum *= .70f;
    }

    /** Move o embalo em direção a um dos lados. */
    public void push(boolean homeSide, float amount) {
        momentum = Math.max(-1f, Math.min(1f, momentum + (homeSide ? amount : -amount)));
    }

    public void remember(MomentType type, boolean homeSide, String text) {
        moments.add(new Moment(minute, type, homeSide, text));
    }

    /** Pontos de duelo que embalo e ordens dão ao time que ataca neste minuto. */
    public double attackEdge(boolean homeAttacking, int homeGoalDifference) {
        int attackerDifference = homeAttacking ? homeGoalDifference : -homeGoalDifference;
        TouchlineShout attack = activeShout(homeAttacking), defense = activeShout(!homeAttacking);
        double edge = getMomentum(homeAttacking) * MOMENTUM_DUEL_POINTS;
        if (attack != null) edge += attack.duelPoints(true, attackerDifference);
        if (defense != null) edge -= defense.duelPoints(false, -attackerDifference);
        return edge;
    }

    public double fatigueMultiplier(boolean homeSide) {
        TouchlineShout shout = activeShout(homeSide);
        return shout == null ? 1d : shout.getFatigueMultiplier();
    }

    public TouchlineShout activeShout(boolean homeSide) {
        Bench bench = homeSide ? home : away;
        return minute < bench.shoutMinute + SHOUT_MINUTES ? bench.shout : null;
    }

    public int remainingShouts(boolean homeSide) { return SHOUTS_PER_MATCH - (homeSide ? home : away).used; }

    /** Minutos até a próxima ordem ser ouvida; zero quando já pode gritar. */
    public int minutesUntilShout(boolean homeSide, int currentMinute) {
        Bench bench = homeSide ? home : away;
        return Math.max(0, bench.shoutMinute + MINUTES_BETWEEN_SHOUTS - currentMinute);
    }

    /** @return false quando as ordens acabaram ou a última ainda está fresca */
    public boolean shout(boolean homeSide, TouchlineShout shout, int currentMinute) {
        if (shout == null || remainingShouts(homeSide) <= 0 || minutesUntilShout(homeSide, currentMinute) > 0) return false;
        Bench bench = homeSide ? home : away;
        bench.shout = shout;
        bench.shoutMinute = currentMinute;
        bench.used++;
        minute = Math.max(minute, currentMinute);
        remember(MomentType.SHOUT, homeSide, shout.getLabel());
        return true;
    }

    /** Cada time conversa uma vez no intervalo. */
    public boolean teamTalk(boolean homeSide, TeamTalk talk, int goalDifference) {
        Bench bench = homeSide ? home : away;
        if (talk == null || bench.talked) return false;
        bench.talked = true;
        push(homeSide, talk.momentumFor(goalDifference));
        return true;
    }

    /** O que um banco atento pediria agora, ou null para deixar o jogo correr. */
    public TouchlineShout suggestShout(boolean homeSide, int goalDifference, int currentMinute) {
        if (remainingShouts(homeSide) <= 0 || minutesUntilShout(homeSide, currentMinute) > 0) return null;
        if (goalDifference < 0 && currentMinute >= 75) return TouchlineShout.PRESS;
        if (goalDifference == 1 && currentMinute >= 80) return TouchlineShout.HOLD;
        if (getMomentum(homeSide) <= -.45f) return TouchlineShout.CALM;
        if (goalDifference < 0 && currentMinute >= 50) return TouchlineShout.ENCOURAGE;
        return null;
    }
}
