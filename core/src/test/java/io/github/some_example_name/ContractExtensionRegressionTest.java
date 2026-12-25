package io.github.some_example_name;

import io.github.some_example_name.model.*;

public final class ContractExtensionRegressionTest {
    public static void main(String[] args) {
        Club club = new Club("Casa", "Brasil", "Ocidental", 80, 40_000_000, "Arena", "santos.png");
        Player player = new Player("Atleta", "Brasil", Position.CM, null, 25,
            new TechnicalAttributes(70, 70, 65, 72, 68, 60), 82, 20_000);
        player.transferTo(club);
        player.signContract(300_000, 2, 1970);
        require(player.getContractEndYear() == 1972, "Initial contract end is wrong");

        player.renewContract(420_000, 3, 1970);
        require(player.getContractEndYear() == 1975, "Renewal replaced instead of extending the current term");
        require(player.getRemainingContractYears(1970) == 5, "Remaining duration did not include the extension");
        require(player.getNextContractNegotiationYear() == 1973, "Next negotiation window ignores extended end year");

        player.transferTo(null);
        player.signContract(500_000, 2, 1971);
        require(player.getContractEndYear() == 1973, "New free-agent deal inherited the previous contract term");

        // Somando o que resta, nenhum contrato passa de cinco temporadas.
        player.renewContract(500_000, 5, 1971);
        require(player.getRemainingContractYears(1971) == 5 && player.getContractYears() == 5, "Contract longer than five years");
        player.signContract(500_000, 2, 1971);
        require(player.getMaxExtensionYears(1971) == 3, "Wrong extension limit");
        ContractRenewalService.Demand demand = ContractRenewalService.calculateDemand(player, club, 1971);
        require(demand.preferredYears <= 3, "Player asks for an impossible duration");
        player.transferTo(club);
        for (int years = 4; years <= 5; years++) require(ContractRenewalService.evaluateProposal(player, club, 1971, 9_000_000, years).outcome
            != ContractRenewalService.Outcome.ACCEPTED, "Renewal above the limit accepted");
        League league = new League("WFL", 1971);
        league.addClub(club);
        // Na Off Season a contagem começa na temporada seguinte: cinco anos continuam sendo cinco.
        league.setCurrentStage("OFFSEASON");
        require(league.getContractSeason() == 1972, "Off season still counts the finished year");
        player.renewContract(500_000, 5, 1971, league.getContractSeason());
        require(player.getRemainingContractYears(league.getContractSeason()) == 5, "Off season renewal lost or gained a year");
        player.setContractEndYear(1979);
        league.capContractLengths();
        require(player.getContractEndYear() == 1977, "Old long contracts are not shortened");
        System.out.println("Contracts: five-year ceiling, renewals extend the existing term; new signings start from the current year OK.");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
