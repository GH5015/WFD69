package io.github.some_example_name.model;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Barganha limitada por jogador, clube e temporada; consultas não sorteiam respostas. */
public final class PlayerNegotiation {
    /** Rodadas em que o jogador ainda pode ceder. */
    public static final int MAX_ROUNDS = 4;
    private static final double LOWEST_RATIO = .88d;
    private PlayerNegotiation() { }
    public static class Session implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public double askingRatio = 1d;
        public int rounds;
        public Map<String, Response> responses = new HashMap<>();
    }
    public static class Response implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public boolean accepted;
        public boolean rejected;
        public long salary;
        public int years;
        public String message;
        public Response() { }
    }
    public static long askingSalary(Session session, long base) {
        return Math.max(12_000L, Math.round(base * session.askingRatio / 1000d) * 1000L);
    }
    private static double concessionChance(Session session, long ask, long offer, int durationGap, int interest) {
        double closeness = offer / (double) Math.max(1L, ask);
        return Math.max(.05d, Math.min(.80d,
            .20d + (interest - 1) * .10d + (closeness - .85d) * 1.2d - durationGap * .12d - session.rounds * .06d));
    }

    /** Chance, de 0 a 100, de esta oferta fechar na próxima resposta, pela mesma regra de {@link #respond}. */
    public static int acceptanceChance(Session session, long base, long offer, int years, int preferred, int interest) {
        long ask = askingSalary(session, base);
        int durationGap = Math.abs(years - preferred);
        if (offer <= 0 || years < 1 || years > 5 || offer < base * .75d || durationGap > 1) return 0;
        if (offer >= ask) return 100;
        double ratio = offer / (double) base;
        if (session.rounds >= MAX_ROUNDS || ratio < LOWEST_RATIO || session.responses.containsKey(base + ":" + offer + ":" + years)) return 0;
        // Quem cede baixa a pedida entre 2% e 5%: só fecha se isso alcançar a oferta.
        double reach = Math.max(0d, Math.min(1d, (.05d - (session.askingRatio - ratio)) / .03d));
        return (int) Math.round(100d * reach * concessionChance(session, ask, offer, durationGap, interest));
    }

    public static Response respond(Session session, long base, long offer, int years,
                                   int preferred, int interest, String identity) {
        String key = base + ":" + offer + ":" + years;
        Response cached = session.responses.get(key);
        long ask = askingSalary(session, base);
        int durationGap = Math.abs(years - preferred);
        // Uma recusa antiga não vale mais se a pedida já desceu até esta oferta.
        if (cached != null && (cached.accepted || offer < ask || durationGap > 1)) return cached;
        Response result = new Response();
        result.salary = ask; result.years = preferred;
        if (offer <= 0 || years < 1 || years > 5 || offer < base * .75d) {
            result.rejected = true;
            result.message = "A oferta está distante demais das expectativas do jogador.";
        } else if (offer >= ask && durationGap <= 1) {
            result.accepted = true; result.salary = offer; result.years = years;
            result.message = "O jogador concordou com os termos financeiros e a duração.";
        } else {
            double chance = concessionChance(session, ask, offer, durationGap, interest);
            Random random = new Random(((long) identity.hashCode() << 32) ^ key.hashCode() ^ session.rounds);
            boolean concedes = session.rounds < MAX_ROUNDS && offer < ask && durationGap <= 1 && random.nextDouble() < chance;
            if (concedes) {
                session.askingRatio = Math.max(LOWEST_RATIO, session.askingRatio - (.02d + random.nextDouble() * .03d));
                result.salary = askingSalary(session, base);
                if (offer >= result.salary) {
                    result.accepted = true; result.salary = offer; result.years = years;
                    result.message = "O jogador cedeu na pedida e aceitou sua proposta.";
                } else {
                    result.message = "O jogador reduziu a pedida e apresentou novos termos.";
                }
            } else {
                result.message = durationGap > 1
                    ? "O jogador quer outra duração de contrato e mantém a pedida."
                    : session.rounds >= MAX_ROUNDS ? "O jogador chegou ao limite da negociação e mantém sua última pedida."
                    : "O jogador ouviu a proposta, mas decidiu manter a pedida nesta rodada.";
            }
            session.rounds++;
        }
        session.responses.put(key, result);
        return result;
    }
}
