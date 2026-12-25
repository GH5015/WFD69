package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A conta do valor de troca de um atleta para um clube, parcela por parcela, na mesma ordem da avaliação. */
public final class TradeValueBreakdown {
    public static final class Part {
        private final String label;
        private final String detail;
        private final long points;

        private Part(String label, String detail, long points) {
            this.label = label;
            this.detail = detail;
            this.points = points;
        }

        public String getLabel() { return label; }
        public String getDetail() { return detail; }
        /** Pontos somados ou retirados; na primeira parcela, a base inteira. */
        public long getPoints() { return points; }
    }

    private final List<Part> parts = new ArrayList<>();
    private double running;
    private long marketPoints;

    static TradeValueBreakdown of(Club club, Player player, int season, double[] market, double[] fit) {
        TradeValueBreakdown breakdown = new TradeValueBreakdown();
        int years = Math.max(0, player.getRemainingContractYears(season));
        breakdown.add("NÍVEL ATUAL", player.getOverall() + " de OVR", market[TradeValueCalculator.LEVEL]);
        breakdown.multiply("EVOLUÇÃO", player.getAge() <= 23 ? "jovem com margem para crescer" : "ainda pode crescer", market[TradeValueCalculator.GROWTH]);
        breakdown.multiply("IDADE", player.getAge() >= TradeValueCalculator.declineAge(player)
            ? player.getAge() + " anos, já em queda" : player.getAge() + " anos, queda à vista", market[TradeValueCalculator.AGE]);
        breakdown.multiply("POSIÇÃO", player.getPosition() + " é mais disputado", market[TradeValueCalculator.POSITION]);
        breakdown.multiply("CONTRATO", years == 0 ? "termina nesta temporada" : years == 1 ? "falta 1 ano"
            : "faltam " + years + " anos", market[TradeValueCalculator.CONTRACT]);
        breakdown.multiply("SALÁRIO", market[TradeValueCalculator.SALARY] >= 1d ? "abaixo do mercado" : "acima do mercado",
            market[TradeValueCalculator.SALARY]);
        breakdown.multiply("MOMENTO", moment(player), market[TradeValueCalculator.MOMENT]);
        breakdown.marketPoints = Math.max(2L, Math.round(breakdown.running));
        boolean own = player.getCurrentClub() == club;
        breakdown.multiply("ENCAIXE", own ? (fit[0] >= 1d ? "falta reposição no elenco" : "há reposição no elenco")
            : fit[0] >= 1d ? "melhora a posição" : "posição já bem servida", fit[0]);
        breakdown.multiply("PROJETO", phase(club), fit[1]);
        breakdown.multiply("PESO NO TIME", own ? "custo de abrir mão" : "talento raro", fit[2] * fit[3]);
        return breakdown;
    }

    private static String moment(Player player) {
        if (player.isInjured()) return "lesionado por " + player.getInjuryDaysRemaining() + " dias";
        if (player.getPersonalMorale() < 35) return "moral baixa";
        return player.getSeasonAverageRating() >= 6.6d ? "boa temporada" : "temporada abaixo";
    }

    private static String phase(Club club) {
        switch (ClubNeedEvaluator.getTeamPhase(club)) {
            case CONTENDER: return "clube briga pelo título";
            case BUYER: return "clube quer reforços prontos";
            case SELLER: return "clube renova o elenco";
            default: return "clube em reconstrução";
        }
    }

    private void add(String label, String detail, double points) {
        running = points;
        parts.add(new Part(label, detail, Math.round(points)));
    }

    private void multiply(String label, String detail, double multiplier) {
        long before = Math.round(running);
        running *= multiplier;
        long change = Math.round(running) - before;
        if (change != 0L) parts.add(new Part(label, detail, change));
    }

    public List<Part> getParts() { return Collections.unmodifiableList(parts); }
    public long getTotal() { return Math.round(running); }
    /** Valor antes de olhar o clube interessado. */
    public long getMarketPoints() { return marketPoints; }
    public int getGrade() { return TradeValueCalculator.toGrade(marketPoints); }
}
