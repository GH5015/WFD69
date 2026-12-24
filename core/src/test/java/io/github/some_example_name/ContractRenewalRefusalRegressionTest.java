package io.github.some_example_name;

import io.github.some_example_name.model.*;

/** Garante que usuário e IA respeitem a decisão do atleta de não renovar. */
public final class ContractRenewalRefusalRegressionTest {
    public static void main(String[] args) {
        Club user = club("Clube do usuário", true);
        Player unhappy = player(user, "Atleta insatisfeito", 24, 88);
        unhappy.setMorale(10);
        user.getStartingXI().add(unhappy);

        ContractRenewalService.RenewalInterest refusal =
            ContractRenewalService.assessRenewalInterest(unhappy, user, 1970);
        require(!refusal.willingToRenew, "Moral crítica não produziu recusa de renovação");
        ContractRenewalService.Demand demand = ContractRenewalService.calculateDemand(unhappy, user, 1970);
        ContractRenewalService.Decision userDecision = ContractRenewalService.evaluateProposal(
            unhappy, user, 1970, demand.maximumComfortableAnnualSalary, 5);
        require(userDecision.outcome == ContractRenewalService.Outcome.FREE_AGENCY,
            "Oferta alta anulou a vontade do jogador de sair");
        require(userDecision.estimatedAcceptanceChance == 0 && userDecision.message.contains("não deseja renovar"),
            "Recusa não informou decisão e motivo ao usuário");

        League league = new League("WFL", 1970);
        Club ai = club("Clube da IA", false);
        Player aiRefusal = player(ai, "Atleta que quer sair", 25, 86);
        aiRefusal.setMorale(8);
        ai.getStartingXI().add(aiRefusal);
        league.addClub(ai);
        league.setCurrentStage("OFFSEASON");
        require(AiContractRenewalService.renewExpiringContracts(league) == 0,
            "IA ignorou a recusa pessoal do atleta");
        require(aiRefusal.getContractEndYear() == 1971,
            "IA renovou contrato de jogador que decidiu sair");

        Club stable = club("Projeto estável", true);
        stable.setReputation(95);
        Player loyal = player(stable, "Titular satisfeito", 27, 88);
        guaranteeWillingness(stable, loyal);
        require(ContractRenewalService.assessRenewalInterest(loyal, stable, 1970).willingToRenew,
            "Titular satisfeito em projeto forte recusou sem justificativa");

        System.out.println("Contract renewal refusal: player choice is stable and respected by user and AI OK.");
    }

    /**
     * A vontade de renovar depende de um hash do id, que é aleatório. Titular,
     * moral máxima e campanha vencedora passam de 95 pontos mesmo no pior caso,
     * e a partir daí a regra dispensa o sorteio.
     */
    private static void guaranteeWillingness(Club club, Player player) {
        club.getStartingXI().add(player);
        player.setMorale(100);
        for (int game = 0; game < 8; game++) club.recordMatchResult(1, 0);
    }

    private static Club club(String name, boolean userControlled) {
        Club club = new Club(name, "Brasil", "Ocidental", 90, 50_000_000, "Arena", "santos.png");
        club.setUserControlled(userControlled);
        return club;
    }

    private static Player player(Club club, String name, int age, int quality) {
        Player player = new Player(name, "Brasil", Position.CM, null, age,
            new TechnicalAttributes(quality, quality, quality, quality, quality, 60), 92, 300_000);
        player.transferTo(club);
        player.renewContract(300_000, 1, 1970);
        player.setContractEndYear(1971);
        return player;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
