package io.github.some_example_name.engine;

import io.github.some_example_name.model.AiStaffService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.SolidarityFundService;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.model.TechnicalAttributes;

/** Prêmio contado uma vez, fundo que limita o caixa e curva de overall estável. */
public final class LeagueEconomyRegressionTest {
    public static void main(String[] args) {
        prizeIsCreditedOnce();
        solidarityFundMovesIdleCash();
        idleCashStopsGrowing();
        aiSpendsOnStaff();
        overallCurveSlowsAtTheTopAndDeclinesWithAge();
        System.out.println("League economy: single prize credit, solidarity fund and overall curve OK.");
    }

    private static void prizeIsCreditedOnce() {
        ClubFinance withPrize = club("Premiado", 40_000_000L).getFinance();
        ClubFinance withoutPrize = club("Premiado", 40_000_000L).getFinance();
        withPrize.addPrizeMoney(12_000_000L);
        require(withPrize.getPrizeMoneyRevenue() == 12_000_000L, "Prize missing from the month");
        for (int month = 0; month < 12; month++) {
            withPrize.applyMonthlyBalance();
            withoutPrize.applyMonthlyBalance();
        }
        require(withPrize.getBalance() - withoutPrize.getBalance() == 12_000_000L, "Prize credited more than once");
        require(withPrize.getPrizeMoneyRevenue() == 0L, "Prize repeated in later months");
        require(withPrize.getSeasonPrizeEarnings() == 12_000_000L, "Season prize total was lost");
        withPrize.resetSeasonPrizes();
        require(withPrize.getSeasonPrizeEarnings() == 0L, "Season prizes were not reset");
    }

    private static void solidarityFundMovesIdleCash() {
        League league = new League("WFL", 1970);
        Club rich = club("Rico", 160_000_000L);
        Club poor = club("Pobre", 5_000_000L);
        Club debtor = club("Devedor", -1L);
        rich.setUserControlled(true);
        league.addClub(rich);
        league.addClub(poor);
        league.addClub(debtor);
        int messages = league.getInbox().size();

        SolidarityFundService.closeSeason(league);

        require(rich.getFinance().getBalance() == 135_000_000L, "Contribution is not 25% above the reserve");
        require(rich.getFinance().getLastSolidarityAdjustment() == -25_000_000L, "Contribution not recorded");
        require(poor.getFinance().getBalance() == 5_000_000L + SolidarityFundService.MAXIMUM_AID, "Wrong aid");
        require(debtor.getFinance().getBalance() == -1L, "Fund erased a debt and its sanction");
        require(league.getInbox().size() == messages + 1, "User was not told about the contribution");
        require(SolidarityFundService.calculateContribution(SolidarityFundService.FREE_RESERVE) == 0L,
            "Reserve itself was charged");
    }

    /** Lucro fixo de 25M por ano não pode acumular para sempre. */
    private static void idleCashStopsGrowing() {
        long balance = 40_000_000L;
        for (int year = 0; year < 60; year++) {
            balance += 25_000_000L;
            balance -= SolidarityFundService.calculateContribution(balance);
        }
        require(balance < 140_000_000L, "Idle cash still grows without limit: " + balance);
    }

    private static void aiSpendsOnStaff() {
        League league = new League("WFL", 1980);
        Club rich = club("Rico", 80_000_000L);
        Club broke = club("Quebrado", -5_000_000L);
        Club user = club("Usuário", 80_000_000L);
        user.setUserControlled(true);
        for (Club club : new Club[]{rich, broke, user}) {
            league.addClub(club);
            for (StaffRole role : StaffRole.values()) {
                club.hireStaff(new StaffMember(role, club.getName() + role, 62, 300_000L, 1979));
            }
        }
        AiStaffService.renewExpiredStaff(league);
        int total = 0;
        for (StaffRole role : StaffRole.values()) {
            StaffMember hired = rich.getStaffMember(role);
            require(!hired.isExpired(1980), "Rich club left a role expired");
            total += hired.getQuality();
            require(broke.getStaffMember(role).isExpired(1980), "Club without cash hired staff");
            require(user.getStaffMember(role).isExpired(1980), "AI changed the user's staff");
        }
        require(total / (double) StaffRole.values().length > 72d, "Rich AI club still settles for basic staff");
    }

    private static void overallCurveSlowsAtTheTopAndDeclinesWithAge() {
        require(DevelopmentEngine.eliteGrowthFactor(75, 1d) == 1d, "Ordinary growth was changed");
        require(DevelopmentEngine.eliteGrowthFactor(82, .7d) < DevelopmentEngine.eliteGrowthFactor(79, .7d),
            "Elite growth does not get harder");
        require(DevelopmentEngine.eliteGrowthFactor(99, 1d) > 0d, "Elite growth was blocked");
        require(DevelopmentEngine.eliteGrowthFactor(88, 0d) == 1d, "No player can break through");
        Player sample = new Player("Atleta", "Brasil", Position.CM, null, 20,
            new TechnicalAttributes(80, 80, 80, 80, 80, 80), 90, 20_000);
        require(DevelopmentEngine.breakthroughResistance(sample) == DevelopmentEngine.breakthroughResistance(sample),
            "Resistance must be fixed for each player");

        double prime = yearlyChange(Position.CM, 27);
        double veteran = yearlyChange(Position.CM, 33);
        double old = yearlyChange(Position.CM, 36);
        double goalkeeper = yearlyChange(Position.GK, 33);
        require(prime >= 0d, "Prime player declined: " + prime);
        require(veteran < -.5d && veteran > -4d, "Unexpected decline at 33: " + veteran);
        require(old < veteran, "Decline does not accelerate with age");
        require(goalkeeper > veteran, "Goalkeepers should age later");
    }

    /** Variação média de overall em um ano para atletas já no próprio teto. */
    private static double yearlyChange(Position position, int age) {
        DevelopmentEngine engine = new DevelopmentEngine();
        int players = 200;
        int change = 0;
        for (int index = 0; index < players; index++) {
            Player player = new Player("Atleta " + index, "Brasil", position, null, age,
                new TechnicalAttributes(80, 80, 80, 80, 80, 80), 80, 20_000);
            int before = player.getOverall();
            for (int week = 0; week < 48; week++) engine.updateWeekly(player, 1970);
            change += player.getOverall() - before;
        }
        return change / (double) players;
    }

    private static Club club(String name, long balance) {
        Club club = new Club(name, "Brasil", "Ocidental", 80, balance, "Arena", "santos.png");
        club.getFinance().setBalance(balance);
        return club;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
