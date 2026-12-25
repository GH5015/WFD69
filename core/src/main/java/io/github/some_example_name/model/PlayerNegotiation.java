package io.github.some_example_name.model;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Barganha de jogadores e comissão técnica. Quem negocia tem uma pedida e um limite que não
 * conta: entre os dois há margem, e cada oferta séria aproxima os lados. Consultas não sorteiam
 * respostas, e a mesma oferta sempre recebe a mesma resposta.
 */
public final class PlayerNegotiation {
    /** Rodadas em que a outra parte ainda pode ceder. */
    public static final int MAX_ROUNDS = 5;
    /** Abaixo desta parte da pedida a oferta ofende e não abre conversa. */
    public static final double INSULT_RATIO = .75d;
    /** Cada ano longe da duração preferida custa um pouco mais de salário. */
    private static final double YEAR_PREMIUM = .04d;

    private PlayerNegotiation() { }

    public static class Session implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public double askingRatio = 1d;
        public int rounds;
        /** Personalidade: positivo segura mais o preço, negativo cede mais. */
        public double toughness;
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

    /** Conversa nova, com a personalidade fixa de quem está do outro lado. */
    public static Session open(String identity) {
        Session session = new Session();
        session.toughness = (Math.floorMod((identity + ":PERSONALITY").hashCode(), 7) - 3) * .01d;
        return session;
    }

    public static long askingSalary(Session session, long base) { return salaryAt(base, session.askingRatio); }

    /** Pedida atual para uma duração: longe da preferida, custa mais. */
    public static long askingSalary(Session session, long base, int years, int preferred) {
        return askingSalary(session, termBase(base, years, preferred));
    }

    private static long termBase(long base, int years, int preferred) {
        return Math.round(base * (1d + YEAR_PREMIUM * Math.abs(years - preferred)));
    }

    private static long salaryAt(long base, double ratio) {
        return Math.max(12_000L, Math.round(base * ratio / 1000d) * 1000L);
    }

    /** O mínimo que ainda fecha negócio: quem quer muito vir desconta até uns 20%. */
    static double floorRatio(Session session, int interest) {
        return Math.min(session.askingRatio, .95d - .03d * (clampInterest(interest) - 1) + session.toughness);
    }

    private static int clampInterest(int interest) { return Math.max(1, Math.min(5, interest)); }

    private static boolean validTerms(long base, long offer, int years) {
        return offer > 0 && years >= 1 && years <= Player.MAX_CONTRACT_YEARS && offer >= base * INSULT_RATIO;
    }

    /** Entre o limite e a pedida, quanto mais perto da pedida maior a chance de fechar já. */
    private static double closingChance(Session session, long base, long offer, int interest) {
        double floor = floorRatio(session, interest), ratio = offer / (double) base;
        if (session.rounds >= MAX_ROUNDS || ratio < floor) return 0d;
        double position = (ratio - floor) / Math.max(.01d, session.askingRatio - floor);
        return Math.max(.10d, Math.min(.92d, .12d + .62d * position + .04d * (clampInterest(interest) - 1)));
    }

    /** Chance, de 0 a 100, de esta oferta fechar na próxima resposta, pela mesma regra de {@link #respond}. */
    public static int acceptanceChance(Session session, long base, long offer, int years, int preferred, int interest) {
        long terms = termBase(base, years, preferred);
        if (!validTerms(terms, offer, years)) return 0;
        if (offer >= askingSalary(session, terms)) return 100;
        if (session.responses.containsKey(key(base, offer, years))) return 0;
        return (int) Math.round(100d * closingChance(session, terms, offer, interest));
    }

    private static String key(long base, long offer, int years) { return base + ":" + offer + ":" + years; }

    public static Response respond(Session session, long base, long offer, int years,
                                   int preferred, int interest, String identity) {
        String key = key(base, offer, years);
        Response cached = session.responses.get(key);
        long terms = termBase(base, years, preferred);
        long ask = askingSalary(session, terms);
        // Uma recusa antiga não vale mais se a pedida já desceu até esta oferta.
        if (cached != null && (cached.accepted || cached.rejected || offer < ask)) {
            if (!cached.accepted) cached.salary = ask;
            return cached;
        }
        Response result = new Response();
        result.salary = ask;
        result.years = years;
        if (!validTerms(terms, offer, years)) {
            result.rejected = true;
            result.message = "A oferta está distante demais das expectativas. Assim não há o que conversar.";
        } else if (offer >= ask) {
            result.accepted = true;
            result.salary = offer;
            result.message = "Os termos atendem ao que foi pedido. Negócio fechado.";
        } else {
            Random random = new Random(((long) identity.hashCode() << 32) ^ key.hashCode() ^ session.rounds);
            if (random.nextDouble() < closingChance(session, terms, offer, interest)) {
                result.accepted = true;
                result.salary = offer;
                result.message = "Não era o valor pedido, mas a proposta convenceu.";
            } else {
                boolean lastWord = session.rounds >= MAX_ROUNDS;
                if (!lastWord) {
                    // Encontra você no meio do caminho; a cada rodada o passo encolhe.
                    double share = Math.max(.12d, .30d + .05d * clampInterest(interest) - .07d * session.rounds) + random.nextDouble() * .08d;
                    double ratio = offer / (double) terms;
                    session.askingRatio = Math.max(floorRatio(session, interest), session.askingRatio - (session.askingRatio - ratio) * share);
                }
                result.salary = askingSalary(session, terms);
                session.rounds++;
                if (offer >= result.salary) {
                    result.accepted = true;
                    result.salary = offer;
                    result.message = "Faltava muito pouco. Negócio fechado.";
                } else result.message = lastWord ? "Já cedi o que podia. Esta é a última palavra."
                    : result.salary >= ask ? "Não consigo baixar mais do que isso."
                    : session.rounds >= MAX_ROUNDS ? "Baixo mais uma vez, e daqui não passo."
                    : "Dá para conversar. Baixei a pedida para chegarmos a um acordo.";
                if (!result.accepted && years != preferred) result.message += " Com " + preferred + (preferred == 1 ? " ano" : " anos")
                    + ", o valor cairia para " + Money.format(askingSalary(session, base)) + ".";
            }
        }
        session.responses.put(key, result);
        return result;
    }
}
