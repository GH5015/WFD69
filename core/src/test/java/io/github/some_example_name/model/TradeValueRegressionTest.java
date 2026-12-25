package io.github.some_example_name.model;

import io.github.some_example_name.database.GameDatabase;

/** O valor de troca responde a idade, contrato, salário e lesão, e a conta mostrada fecha com a usada. */
public final class TradeValueRegressionTest {
    private static final int SEASON = 1969;

    public static void main(String[] args) {
        long prime = market(player(Position.ST, 26, 82, 82), 3);
        long previous = Long.MAX_VALUE;
        for (int age = 26; age <= 38; age++) {
            long value = market(player(Position.ST, age, 82, 82), 3);
            require(value <= previous, "Valor subiu com a idade aos " + age);
            require(age == 26 || value > previous * 0.72d, "Degrau brusco aos " + age + ": " + previous + " para " + value);
            previous = value;
        }
        require(previous < prime * 0.5d, "Veterano vale quase o mesmo que no auge");
        require(market(player(Position.GK, 32, 82, 82), 3) > market(player(Position.ST, 32, 82, 82), 3) * 1.1d,
            "Goleiro envelhece como atacante");
        require(market(player(Position.ST, 19, 74, 90), 3) > market(player(Position.ST, 26, 74, 74), 3) * 1.3d,
            "Promessa não vale mais que o titular formado");

        previous = 0L;
        for (int years = 0; years <= 5; years++) {
            long value = market(player(Position.CM, 25, 82, 84), years);
            require(value > previous, "Contrato de " + years + " anos não vale mais que o anterior");
            previous = value;
        }

        Player fair = player(Position.CB, 26, 84, 84), cheap = player(Position.CB, 26, 84, 84), heavy = player(Position.CB, 26, 84, 84);
        long wage = fair.getMarketAnnualSalary();
        fair.signContract(wage, 4, SEASON);
        cheap.signContract(wage / 2, 4, SEASON);
        heavy.signContract(wage * 2, 4, SEASON);
        long fairValue = TradeValueCalculator.calculateMarketPoints(fair, SEASON);
        require(TradeValueCalculator.calculateMarketPoints(cheap, SEASON) > fairValue, "Contrato barato não vale mais");
        require(TradeValueCalculator.calculateMarketPoints(heavy, SEASON) < fairValue, "Contrato pesado não vale menos");
        fair.injureForDays(120, "Joelho");
        require(TradeValueCalculator.calculateMarketPoints(fair, SEASON) < fairValue, "Lesão longa não pesou");

        GameDatabase database = new GameDatabase();
        League league = new League("WFL", SEASON);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(SEASON);
        int checked = 0;
        for (Club viewer : league.getClubs().subList(0, 4)) {
            for (Club owner : league.getClubs().subList(0, 6)) {
                for (Player player : owner.getSquad()) {
                    TradeValueBreakdown breakdown = SmartTradeEvaluator.explain(viewer, player, SEASON);
                    long value = SmartTradeEvaluator.getPerceivedPlayerValue(viewer, player, SEASON);
                    long sum = breakdown.getParts().stream().mapToLong(TradeValueBreakdown.Part::getPoints).sum();
                    require(breakdown.getTotal() == value && sum == value,
                        "A conta mostrada não fecha: " + player.getName() + " " + sum + "/" + breakdown.getTotal() + "/" + value);
                    checked++;
                }
            }
        }
        System.out.println("TradeValueRegressionTest: OK (" + checked + " contas conferidas)");
    }

    /** Atributos iguais dão a mesma força em qualquer posição de linha; o ajuste acerta o alvo exato. */
    private static Player player(Position position, int age, int overall, int potential) {
        for (int attribute = 40; attribute <= 99; attribute++) {
            Player player = new Player("Atleta", "Brasil", position, null, age,
                new TechnicalAttributes(attribute, attribute, attribute, attribute, attribute, attribute), potential, 0d);
            if (player.getOverall() >= overall) {
                require(player.getOverall() == overall, "Força de teste " + player.getOverall());
                return player;
            }
        }
        throw new AssertionError("Força inalcançável");
    }

    private static long market(Player player, int years) {
        player.setContractYears(years);
        player.setContractEndYear(SEASON + years);
        require(player.getRemainingContractYears(SEASON) == years, "Contrato de teste errado: " + player.getRemainingContractYears(SEASON));
        return TradeValueCalculator.calculateMarketPoints(player, SEASON);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
