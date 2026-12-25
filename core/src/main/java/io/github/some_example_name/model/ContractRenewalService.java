package io.github.some_example_name.model;

/**
 * Regras de negociação de renovação de contratos.
 * A avaliação é deliberadamente uma estimativa: a tela mostra a leitura do
 * staff, enquanto a resposta final considera salário, duração, desempenho e
 * espaço no teto salarial.
 */
public final class ContractRenewalService {

    public enum Outcome {
        ACCEPTED,
        COUNTER_OFFER,
        REJECTED,
        FREE_AGENCY
    }

    public static final class Demand {
        public final long minimumAnnualSalary;
        public final long desiredAnnualSalary;
        public final long maximumComfortableAnnualSalary;
        public final int preferredYears;
        public final int interestStars;
        public final String performanceSummary;

        private Demand(
            long minimumAnnualSalary,
            long desiredAnnualSalary,
            long maximumComfortableAnnualSalary,
            int preferredYears,
            int interestStars,
            String performanceSummary
        ) {
            this.minimumAnnualSalary = minimumAnnualSalary;
            this.desiredAnnualSalary = desiredAnnualSalary;
            this.maximumComfortableAnnualSalary = maximumComfortableAnnualSalary;
            this.preferredYears = preferredYears;
            this.interestStars = interestStars;
            this.performanceSummary = performanceSummary;
        }
    }

    public static final class Decision {
        public final Outcome outcome;
        public final String message;
        public final long counterAnnualSalary;
        public final int counterYears;
        public final int estimatedAcceptanceChance;

        private Decision(
            Outcome outcome,
            String message,
            long counterAnnualSalary,
            int counterYears,
            int estimatedAcceptanceChance
        ) {
            this.outcome = outcome;
            this.message = message;
            this.counterAnnualSalary = counterAnnualSalary;
            this.counterYears = counterYears;
            this.estimatedAcceptanceChance = estimatedAcceptanceChance;
        }
    }

    /** Decisão pessoal do atleta, independente do valor que será oferecido. */
    public static final class RenewalInterest {
        public final boolean willingToRenew;
        public final int willingnessScore;
        public final String reason;

        private RenewalInterest(boolean willingToRenew, int willingnessScore, String reason) {
            this.willingToRenew = willingToRenew;
            this.willingnessScore = willingnessScore;
            this.reason = reason;
        }
    }

    private ContractRenewalService() {
    }

    public static Demand calculateDemand(Player player, Club club, int currentYear) {
        return calculateDemand(player, club, currentYear, currentYear);
    }

    /** @param contractSeason limita a duração: o vínculo todo, com o que resta, não passa de cinco anos */
    public static Demand calculateDemand(Player player, Club club, int currentYear, int contractSeason) {
        double performanceFactor =
            calculatePerformanceFactor(
                player
            );

        int tradeValue =
            TradeValueCalculator.calculateTradeValue(
                player
            );

        double marketFactor =
            Math.max(
                -0.04,
                Math.min(
                    0.08,
                    (tradeValue - 50) *
                        0.0016
                )
            );

        double ageFactor =
            calculateAgeDemandFactor(
                player
            );

        double moraleFactor =
            (player.getMorale() - 50) *
                0.0008;

        double desiredMultiplier =
            1.06 +
                performanceFactor +
                marketFactor +
                ageFactor +
                moraleFactor;

        long desired =
            roundAnnual(
                Math.max(
                    player.getAnnualSalary() *
                        getSalaryFloorMultiplier(
                            player
                        ),
                    Math.max(player.getAnnualSalary(), player.getMarketAnnualSalary()) *
                        desiredMultiplier
                )
            );

        int preferredYears =
            Math.max(1, Math.min(
                calculatePreferredYears(player),
                player.getMaxExtensionYears(contractSeason)
            ));

        long minimum =
            roundAnnual(
                desired *
                    0.90
            );

        long maximumComfortable =
            roundAnnual(
                desired *
                    1.10
            );

        int remainingYears =
            player.getRemainingContractYears(
                currentYear
            );

        RenewalInterest renewalInterest = assessRenewalInterest(player, club, currentYear);
        int interest = renewalInterest.willingToRenew
            ? 1 + (int) Math.round(renewalInterest.willingnessScore / 25d)
            : 1;
        if (remainingYears <= 1 && renewalInterest.willingToRenew) interest++;

        interest =
            Math.max(
                1,
                Math.min(
                    5,
                    interest
                )
            );

        return new Demand(
            minimum,
            desired,
            maximumComfortable,
            preferredYears,
            interest,
            getPerformanceSummary(
                player
            )
        );
    }

    public static int estimateAcceptanceChance(
        Player player,
        Club club,
        int currentYear,
        long offeredAnnualSalary,
        int offeredYears
    ) {
        if (!assessRenewalInterest(player, club, currentYear).willingToRenew) return 0;

        Demand demand =
            calculateDemand(
                player,
                club,
                currentYear
            );

        long projectedPayroll =
            club.getFinance()
                .getAnnualPayroll() -
                player.getAnnualSalary() +
                offeredAnnualSalary;

        if (!club.getFinance().isWithinHardCap(projectedPayroll)) {
            return 0;
        }

        double salaryScore =
            (offeredAnnualSalary -
                (demand.minimumAnnualSalary *
                    0.75)) /
                (double) Math.max(
                    1L,
                    demand.desiredAnnualSalary -
                        (demand.minimumAnnualSalary *
                            0.75)
                );

        int chance =
            (int) Math.round(
                15 +
                    (Math.max(
                        0.0,
                        Math.min(
                            1.0,
                            salaryScore
                        )
                    ) * 65.0)
            );

        chance +=
            Math.max(
                -16,
                12 -
                    (Math.abs(
                        offeredYears -
                            demand.preferredYears
                    ) * 8)
            );

        chance +=
            (demand.interestStars - 3) *
                5;

        /* Veteranos tendem a aceitar redução para manter estabilidade. */
        if (
            offeredAnnualSalary <=
                player.getAnnualSalary()
        ) {
            chance += getVeteranSalaryFlexibility(
                player
            );
        }

        return Math.max(
            1,
            Math.min(
                98,
                chance
            )
        );
    }

    public static Decision evaluateProposal(
        Player player, Club club, int currentYear, long offeredAnnualSalary, int offeredYears
    ) {
        return evaluateProposal(player, club, currentYear, currentYear, offeredAnnualSalary, offeredYears);
    }

    public static Decision evaluateProposal(
        Player player, Club club, int currentYear, int contractSeason, long offeredAnnualSalary, int offeredYears
    ) {
        RenewalInterest renewalInterest = assessRenewalInterest(player, club, currentYear);
        if (!renewalInterest.willingToRenew) {
            return new Decision(
                Outcome.FREE_AGENCY,
                player.getName() + " não deseja renovar. " + renewalInterest.reason,
                0,
                0,
                0
            );
        }
        Demand demand = calculateDemand(player, club, currentYear, contractSeason);
        int chance = estimateAcceptanceChance(player, club, currentYear, offeredAnnualSalary, offeredYears);
        long payroll = club.getFinance().getAnnualPayroll() - player.getAnnualSalary() + offeredAnnualSalary;
        if (!club.getFinance().isWithinHardCap(payroll) || offeredAnnualSalary <= 0 || offeredYears < 1 || offeredYears > 5) {
            return new Decision(Outcome.REJECTED, "Proposta inválida ou acima do Hard Cap.", 0, 0, 0);
        }
        if (offeredYears > player.getMaxExtensionYears(contractSeason)) {
            return new Decision(Outcome.REJECTED, "O contrato somado não pode passar de " + Player.MAX_CONTRACT_YEARS + " anos.", 0, 0, 0);
        }
        PlayerNegotiation.Response response = PlayerNegotiation.respond(
            player.negotiationSession(club, currentYear, "RENEWAL"),
            demand.desiredAnnualSalary, offeredAnnualSalary, offeredYears, demand.preferredYears,
            demand.interestStars, player.getId() + ":" + club.getName() + ":" + currentYear
        );
        Outcome outcome = response.accepted ? Outcome.ACCEPTED
            : response.rejected ? Outcome.REJECTED : Outcome.COUNTER_OFFER;
        return new Decision(outcome, player.getName() + ": " + response.message,
            response.salary, response.years, chance);
    }

    /**
     * Define uma intenção estável para aquela temporada. Moral, utilização,
     * ambição e fase esportiva pesam; o hash impede que abrir a tela ou
     * reenviar a mesma proposta sorteie uma personalidade diferente.
     */
    public static RenewalInterest assessRenewalInterest(Player player, Club club, int currentYear) {
        if (player == null || club == null || player.getCurrentClub() != club) {
            return new RenewalInterest(false, 0, "O jogador não possui vínculo com este clube.");
        }

        int score = 72;
        if (player.getMorale() >= 85) score += 14;
        else if (player.getMorale() >= 70) score += 7;
        else if (player.getMorale() < 30) score -= 42;
        else if (player.getMorale() < 45) score -= 28;
        else if (player.getMorale() < 55) score -= 14;

        PlayerRelationship relationship = player.getRelationship();
        boolean betrayed = relationship.remembersBrokenPromise(currentYear);
        if (betrayed) score -= 25;
        else if (relationship.remembersKeptPromise(currentYear)) score += 8;

        boolean starter = club.getTacticsMap().containsValue(player)
            || club.getStartingXI().contains(player);
        if (starter) score += 12;
        else if (player.getAge() >= 32) score -= 5;
        else if (lacksSpace(player)) score -= 18;
        else if (player.getSeasonAppearances() >= 15 && player.getSeasonMinutes() >= 900) score += 7;

        boolean ambitious = player.getAge() <= 27
            && (player.getTruePotential() >= 88 || player.getOverall() >= 86);
        if (ambitious && club.getReputation() < 84) score -= 18;
        if (player.getAge() <= 29 && player.getOverall() - club.getReputation() >= 8) score -= 12;

        if (club.getTotalGames() >= 8) {
            double winRate = club.getTotalWins() / (double) club.getTotalGames();
            if (winRate < .30d) score -= 14;
            else if (winRate >= .60d) score += 8;
        }
        if (player.getAge() >= 32) score += 15;
        if (club.getCountry() != null && club.getCountry().equals(player.getNationality())) score += 3;

        String identity = player.getId() + ":" + club.getName() + ":" + currentYear + ":RENEWAL_INTENT";
        int personalitySwing = Math.floorMod(identity.hashCode(), 21) - 10;
        score = Math.max(5, Math.min(98, score + personalitySwing));
        int decisionRoll = Math.floorMod((identity + ":DECISION").hashCode(), 100);
        boolean criticallyUnhappy = player.getMorale() < 25;
        boolean willing = !criticallyUnhappy
            && (score >= 95 || (score > 20 && decisionRoll < score));

        String reason;
        if (betrayed) {
            reason = "Ele não esqueceu a promessa de minutos que o clube quebrou.";
        } else if (player.getMorale() < 45) {
            reason = "Ele está insatisfeito com o ambiente atual e prefere sair ao fim do vínculo.";
        } else if (!starter && player.getAge() < 32 && lacksSpace(player)) {
            reason = "Ele quer buscar um clube em que tenha mais espaço e minutos em campo.";
        } else if (ambitious && club.getReputation() < 84) {
            reason = "Ele acredita que precisa de um projeto mais ambicioso para a próxima fase da carreira.";
        } else if (club.getTotalGames() >= 8
            && club.getTotalWins() / (double) club.getTotalGames() < .30d) {
            reason = "Ele não está convencido pelo momento esportivo do clube.";
        } else {
            reason = "Ele decidiu procurar um novo desafio quando o contrato terminar.";
        }
        return new RenewalInterest(willing, score, reason);
    }

    /** Pouco usado por escolha do clube; quem passou a temporada fora não cobra isso. */
    private static boolean lacksSpace(Player player) {
        return (player.getSeasonAppearances() <= 3 || player.getSeasonMinutes() < 180) && !player.missedMostOfSeason();
    }

    public static boolean isAttackingOrMidfieldPlayer(
        Player player
    ) {
        String position =
            player.getPosition();

        return position != null &&
            position.matches(
                "CM|CDM|CAM|LM|RM|LW|RW|CF|ST"
            );
    }

    public static String getPerformanceSummary(
        Player player
    ) {
        if (
            isAttackingOrMidfieldPlayer(
                player
            )
        ) {
            return count(player.getSeasonGoals(), "gol", "gols") + " • "
                + count(player.getSeasonAssists(), "assistência", "assistências");
        }

        return count(player.getSeasonCleanSheets(), "jogo sem sofrer gol", "jogos sem sofrer gol");
    }

    private static String count(int amount, String one, String many) {
        return amount + " " + (amount == 1 ? one : many);
    }

    private static double calculatePerformanceFactor(
        Player player
    ) {
        if (
            isAttackingOrMidfieldPlayer(
                player
            )
        ) {
            return Math.min(
                0.24,
                (player.getSeasonGoals() *
                    0.014) +
                    (player.getSeasonAssists() *
                        0.009)
            );
        }

        return Math.min(
            0.20,
            player.getSeasonCleanSheets() *
                0.014
        );
    }

    private static double calculateAgeDemandFactor(
        Player player
    ) {
        if (
            player.getAge() <= 21
        ) {
            return 0.08;
        }

        if (
            player.getAge() <= 25
        ) {
            return 0.04;
        }

        if (
            player.getAge() >= 35
        ) {
            return -0.20;
        }

        if (player.getAge() >= 34) {
            return -0.16;
        }

        if (player.getAge() >= 32) {
            return -0.11;
        }

        if (player.getAge() >= 31) {
            return -0.07;
        }

        return 0.0;
    }

    private static int calculatePreferredYears(
        Player player
    ) {
        if (
            player.getAge() <= 21
        ) {
            return 5;
        }

        if (
            player.getAge() <= 27
        ) {
            return 4;
        }

        if (
            player.getAge() <= 32
        ) {
            return 3;
        }

        return 2;
    }

    private static double getSalaryFloorMultiplier(
        Player player
    ) {
        if (player.getAge() >= 35) return 0.75;
        if (player.getAge() >= 34) return 0.80;
        if (player.getAge() >= 32) return 0.85;
        if (player.getAge() >= 31) return 0.89;
        return 0.92;
    }

    private static int getVeteranSalaryFlexibility(
        Player player
    ) {
        if (player.getAge() >= 35) return 18;
        if (player.getAge() >= 34) return 14;
        if (player.getAge() >= 32) return 9;
        if (player.getAge() >= 31) return 5;
        return 0;
    }

    private static long roundAnnual(
        double value
    ) {
        return Math.max(
            12_000L,
            Math.round(
                value / 1_000.0
            ) * 1_000L
        );
    }
}
