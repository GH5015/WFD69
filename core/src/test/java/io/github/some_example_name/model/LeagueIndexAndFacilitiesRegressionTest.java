package io.github.some_example_name.model;

import io.github.some_example_name.database.GameDatabase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.GregorianCalendar;

/** Índice único da liga e estruturas dos clubes. */
public final class LeagueIndexAndFacilitiesRegressionTest {
    public static void main(String[] args) throws Exception {
        League league = newLeague();
        foundingLevels(league);
        everythingGrowsTogether(league);
        eraJumpIsSharedEqually();
        oldSavesStartAtOne();
        facilitiesChangeResults(newLeague());
        upgradesAndReductions(newLeague());
        aiInvestsAndCuts(newLeague());
        savedAndRestored(newLeague());
        System.out.println("LeagueIndexAndFacilitiesRegressionTest: OK");
    }

    private static League newLeague() {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        return league;
    }

    private static void foundingLevels(League league) {
        require(level(league, "Bavaria München", ClubFacility.TRAINING) == 5, "Clube rico e tradicional sem centro de ponta");
        require(level(league, "Baghdad Mesopotamia", ClubFacility.TRAINING) == 1, "Clube endividado com estrutura cara");
        require(level(league, "Lisboa Atlântica", ClubFacility.SCOUTING) == 4, "Tradição de scouting ignorada");
        require(level(league, "Tehran Lions", ClubFacility.MEDICAL) > level(league, "Tehran Lions", ClubFacility.TRAINING),
            "Níveis iguais apesar de tradições diferentes");
    }

    private static void everythingGrowsTogether(League league) {
        Club club = league.getClubs().get(0);
        Player star = club.getSquad().get(10);
        long contract = star.getAnnualSalary();
        double[] before = prices(club, star);
        club.setAverageTicketPrice(club.getSuggestedTicketPrice() * 2);
        for (int season = 1970; season <= 1976; season++) league.nextSeason();
        double index = league.getEconomicIndex();
        require(close(index, Math.pow(1.025d, 7), .001d), "Índice errado: " + index);
        double[] after = prices(club, star);
        for (int item = 0; item < before.length; item++) {
            require(close(after[item] / before[item], index, .04d), "Item " + item + " não acompanhou o índice");
        }
        require(star.getAnnualSalary() == contract, "Contrato assinado foi reajustado");
        require(close(club.getAverageTicketPrice() / (double) club.getSuggestedTicketPrice(), 2d, .08d),
            "O ingresso do usuário perdeu a relação com o sugerido");
    }

    private static double[] prices(Club club, Player player) {
        ClubFinance finance = club.getFinance();
        return new double[]{finance.getSalaryCap(), finance.getLuxuryTaxThreshold(), finance.getHardCap(), finance.getTvRevenue(),
            finance.getShirtSalesRevenue(), finance.getInfrastructureExpense(), finance.getTrainingExpense(), finance.getMedicalExpense(),
            finance.getScoutingExpense(), finance.getStadiumMaintenanceExpense(), StadiumRenovationPlan.STANDS.getCost(),
            ClubFacility.getUpgradeCost(3), club.getPitchTreatmentCost(), StaffSalaryScale.annualSalary(StaffRole.COACH, 90),
            player.getMarketAnnualSalary(), SolidarityFundService.getFreeReserve(), SolidarityFundService.getMaximumAid(),
            club.getSuggestedTicketPrice()};
    }

    private static void eraJumpIsSharedEqually() {
        League league = new League("WFL", 1976);
        Club big = club("Grande", 95, 40_000_000L), small = club("Pequeno", 60, 10_000_000L);
        league.addClub(big);
        league.addClub(small);
        long bigBefore = big.getFinance().getTvRevenue(), smallBefore = small.getFinance().getTvRevenue();
        league.nextSeason();
        require(close(league.getEconomicIndex(), 1.025d * 1.08d, .0001d) && league.isEraJumpSeason(), "Virada de era sem salto");
        double bigEra = big.getFinance().getTvRevenue() - bigBefore * 1.025d;
        double smallEra = small.getFinance().getTvRevenue() - smallBefore * 1.025d;
        require(close(bigEra, smallEra, 3d) && bigEra > 100_000d, "Salto de TV não foi dividido igualmente");
        require(close((bigEra + smallEra) / (1.025d * .08d), bigBefore + smallBefore, 100d), "Total do contrato de TV errado");
        league.nextSeason();
        require(!league.isEraJumpSeason(), "Salto repetido fora da virada");
    }

    private static void oldSavesStartAtOne() {
        League league = new League("Save antigo", 1990);
        require(league.getEconomicIndex() == 1d && LeagueEconomy.index() == 1d, "Carreira antiga ganhou salto repentino");
        require(ClubFinance.leagueSalaryCap() == ClubFinance.BASE_SALARY_CAP, "Teto inicial mudou");
        Club club = club("Santos Atlântico", 90, 40_000_000L);
        league.addClub(club);
        require(!club.hasFacilities() && club.getFacilityLevel(ClubFacility.MEDICAL) == 3, "Estrutura ausente não é neutra");
        require(ClubFacilities.initializeMissing(league) && club.hasFacilities(), "Estruturas não foram criadas");
        require(!ClubFacilities.initializeMissing(league), "Estruturas recriadas ao reabrir");
    }

    private static void facilitiesChangeResults(League league) {
        Club club = league.getClubs().get(0);
        club.setStaffLevel(StaffRole.DOCTOR, 1);
        set(club, 1);
        double worstInjury = club.getInjuryRiskMultiplier(), worstGrowth = club.getDevelopmentMultiplier();
        DraftScoutManager scouting = new DraftScoutManager(3);
        scouting.syncWith(club);
        int slots = scouting.getMaxScoutedPlayers();
        double pace = scouting.getDailyProgressRate();
        set(club, 5);
        scouting.syncWith(club);
        require(close(worstInjury, 1.265d, .001d) && close(club.getInjuryRiskMultiplier(), 1.012d, .001d), "Risco de lesão fora do combinado");
        require(club.getDevelopmentMultiplier() / worstGrowth > 1.12d && club.getDevelopmentMultiplier() / worstGrowth < 1.17d, "Evolução fora da faixa");
        require(scouting.getMaxScoutedPlayers() == slots + 3 && scouting.getDailyProgressRate() > pace * 1.5d, "Scouting ignorou a estrutura");
        set(club, 3);
        require(close(club.getInjuryRiskMultiplier(), StaffImpact.injuryRiskMultiplier(1), .0001d), "Nível 3 deveria ser neutro");
    }

    private static void upgradesAndReductions(League league) {
        Club club = league.getClubs().get(0);
        set(club, 3);
        club.getFinance().setBalance(20_000_000L);
        long before = club.getFinance().getMedicalExpense();
        require(club.startFacilityUpgrade(ClubFacility.MEDICAL), "Obra recusada");
        require(club.getFinance().getBalance() == 11_000_000L, "Custo da obra errado");
        require(!club.startFacilityUpgrade(ClubFacility.MEDICAL) && !club.reduceFacility(ClubFacility.MEDICAL), "Mudança durante a obra");
        for (int day = 1; day < 180; day++) require(club.advanceFacilityDay() == null, "Obra entregue antes do prazo");
        require(club.getFinance().getMedicalExpense() == before, "Manutenção nova antes da entrega");
        require(club.advanceFacilityDay() == ClubFacility.MEDICAL && club.getFacilityLevel(ClubFacility.MEDICAL) == 4, "Obra não entregue");
        require(club.getFinance().getMedicalExpense() > before, "Manutenção não subiu");
        require(!club.startFacilityUpgrade(ClubFacility.MEDICAL), "Obra sem caixa");
        long balance = club.getFinance().getBalance();
        for (int cut = 0; cut < 3; cut++) require(club.reduceFacility(ClubFacility.MEDICAL), "Redução recusada");
        require(!club.reduceFacility(ClubFacility.MEDICAL) && club.getFinance().getBalance() == balance, "Redução inválida ou com reembolso");
    }

    private static void aiInvestsAndCuts(League league) {
        Club rich = find(league, "Milano Calcio"), broke = find(league, "Madrid Castilla"), user = find(league, "Santos Atlântico");
        user.setUserControlled(true);
        set(rich, 2);
        rich.getFinance().setBalance(90_000_000L);
        rich.getFinance().recordGateRevenue(14_000_000L);
        broke.getFinance().setBalance(1_000_000L);
        user.getFinance().setBalance(-5_000_000L);
        int before = level(league, "Madrid Castilla", ClubFacility.TRAINING), own = user.getFacilityLevel(ClubFacility.TRAINING);
        Club modest = find(league, "Tehran Lions");
        set(modest, 2);
        modest.getFinance().setBalance(33_000_000L);
        modest.getFinance().recordGateRevenue(14_000_000L);
        for (Club club : league.getClubs()) {
            if (club != rich && club != broke && club != user && club != modest) club.getFinance().setBalance(40_000_000L);
        }
        AiFacilityService.closeSeason(league);
        require(!modest.getFacilities().isUpgrading(ClubFacility.TRAINING) && !modest.getFacilities().isUpgrading(ClubFacility.MEDICAL),
            "Clube menor construiu abaixo da mediana de caixa da liga");
        require(rich.getFacilities().isUpgrading(ClubFacility.TRAINING) && !rich.getFacilities().isUpgrading(ClubFacility.MEDICAL),
            "IA deveria iniciar uma obra por ano");
        require(!broke.getFacilities().isUpgrading(ClubFacility.TRAINING), "IA construiu sem reserva");
        AiFacilityService.processMonthly(league);
        require(broke.getFacilityLevel(ClubFacility.TRAINING) + broke.getFacilityLevel(ClubFacility.MEDICAL)
            < before + 4, "IA em crise não economizou");
        for (int month = 0; month < 12; month++) AiFacilityService.processMonthly(league);
        require(user.getFacilityLevel(ClubFacility.TRAINING) == own, "IA mexeu no clube do usuário");
        require(broke.getFacilityLevel(ClubFacility.TRAINING) == 1, "Cortes não chegaram ao mínimo");
    }

    private static void savedAndRestored(League league) throws Exception {
        league.setCurrentDate(new GregorianCalendar(1969, 5, 1).getTime());
        league.nextSeason();
        Club club = league.getClubs().get(0);
        club.getFinance().setBalance(60_000_000L);
        set(club, 2);
        club.startFacilityUpgrade(ClubFacility.SCOUTING);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) { output.writeObject(league); }
        new GameDatabase();
        require(LeagueEconomy.index() == 1d, "Novo mundo herdou os preços da carreira anterior");
        League restored;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (League) input.readObject();
        }
        LeagueEconomy.activate(restored);
        Club loaded = restored.getClubs().get(0);
        require(close(LeagueEconomy.index(), 1.025d, .0001d), "Índice não foi salvo");
        require(loaded.getFacilityLevel(ClubFacility.TRAINING) == 2 && loaded.getFacilities().isUpgrading(ClubFacility.SCOUTING),
            "Estruturas não foram salvas");
    }

    private static void set(Club club, int level) {
        for (ClubFacility facility : ClubFacility.values()) club.getFacilities().setLevel(facility, level);
    }

    private static Club find(League league, String name) {
        return league.getClubs().stream().filter(club -> name.equals(club.getName())).findFirst().get();
    }

    private static int level(League league, String name, ClubFacility facility) { return find(league, name).getFacilityLevel(facility); }

    private static Club club(String name, int reputation, long balance) {
        Club club = new Club(name, "Brasil", "Ocidental", reputation, balance, "Arena", "santos.png");
        club.getFinance().setBalance(balance);
        return club;
    }

    private static boolean close(double value, double expected, double tolerance) { return Math.abs(value - expected) <= tolerance; }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
