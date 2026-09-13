package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;

public final class DynamicClubStrategyRegressionTest {
    private static final int SEASON = 1976;

    public static void main(String[] args) {
        Club emerging = club("Projeto jovem", 79, 23, 91, 82, 35_000_000L, 300_000L);
        require(
            ClubNeedEvaluator.getTeamPhase(emerging) == ClubNeedEvaluator.TeamPhase.BUYER,
            "elenco jovem, competitivo e com flexibilidade deveria ser comprador"
        );

        Club rebuilding = club("Reconstrução", 72, 21, 87, 68, 24_000_000L, 180_000L);
        rebuilding.getDraftPicks().add(new DraftPick(SEASON + 1, 1, rebuilding, 4));
        rebuilding.getDraftPicks().add(new DraftPick(SEASON + 1, 2, rebuilding, 4));
        require(
            ClubNeedEvaluator.getTeamPhase(rebuilding) == ClubNeedEvaluator.TeamPhase.REBUILDING,
            "elenco fraco e jovem com picks deveria entrar em reconstrução"
        );

        Club falling = club("Ex-candidato", 86, 28, 88, 88, 42_000_000L, 1_200_000L);
        Club opponent = club("Rival", 80, 26, 84, 78, 30_000_000L, 500_000L);
        League league = new League("WFL", SEASON);
        league.addClub(falling);
        league.addClub(opponent);

        require(
            ClubNeedEvaluator.refreshTeamPhase(league, falling, true)
                == ClubNeedEvaluator.TeamPhase.CONTENDER,
            "elenco de elite deveria começar como candidato ao título"
        );

        falling.getFinance().setBalance(-1_000_000L);
        for (Player player : falling.getSquad()) player.setContractEndYear(SEASON);

        addLoss(league, falling, opponent);
        addLoss(league, falling, opponent);
        require(
            ClubNeedEvaluator.refreshTeamPhase(league, falling, false)
                == ClubNeedEvaluator.TeamPhase.CONTENDER,
            "estratégia oscilou antes da janela estável de três partidas"
        );

        addLoss(league, falling, opponent);
        ClubNeedEvaluator.TeamPhase changedPhase = ClubNeedEvaluator.refreshTeamPhase(league, falling, false);
        require(
            changedPhase == ClubNeedEvaluator.TeamPhase.SELLER,
            "campanha ruim, caixa negativo e veteranos expirando não mudaram o clube para vendedor: "
                + changedPhase + ", jogos=" + league.getFullStandings(null).get(1).matches
                + ", revisão=" + falling.getMarketStrategyMatches()
        );
        require(
            "SELLER".equals(falling.getMarketStrategy())
                && falling.getMarketStrategySeason() == SEASON
                && falling.getMarketStrategyMatches() == 3,
            "a nova estratégia não foi persistida com seu ponto de revisão"
        );

        System.out.println("Dynamic club strategy: roster, performance, finance, draft assets and review cadence OK.");
    }

    private static Club club(
        String name,
        int overall,
        int age,
        int potential,
        int reputation,
        long balance,
        long salary
    ) {
        Club club = new Club(name, "País", "Ocidental", reputation, balance, "Arena", "logo.png");
        club.getFinance().setBalance(balance);
        for (int index = 0; index < 11; index++) {
            TechnicalAttributes attributes = new TechnicalAttributes(
                overall, overall, overall, overall, overall, overall
            );
            Player player = new Player(
                name + " Jogador " + index,
                "País",
                Position.CM,
                null,
                age,
                attributes,
                potential,
                salary
            );
            player.setContractEndYear(SEASON + 3);
            player.transferTo(club);
        }
        return club;
    }

    private static void addLoss(League league, Club loser, Club winner) {
        Match match = new Match(loser, winner);
        match.setHomeGoals(0);
        match.setAwayGoals(2);
        match.setPlayed(true);
        league.getSchedule().add(match);
        loser.recordMatchResult(0, 2);
        winner.recordMatchResult(2, 0);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
