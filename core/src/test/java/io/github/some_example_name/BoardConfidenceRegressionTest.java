package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.simulation.SeasonSimulator;
import io.github.some_example_name.model.*;

/** Pontos de cada objetivo, próximo passo e avaliações registradas da diretoria. */
public final class BoardConfidenceRegressionTest {
    public static void main(String[] args) {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        DraftOrderService.initializeDraftPicks(league, 1970);
        new SeasonSimulator().createSchedule(league);
        for (Club club : league.getClubs()) {
            BoardObjectiveService.Evaluation evaluation = BoardObjectiveService.evaluate(league, club, new ManagerCareer());
            int worth = 0, earned = 0, bestGap = 0;
            for (BoardObjectiveService.ObjectiveProgress progress : evaluation.getObjectives()) {
                worth += evaluation.getWorth(progress);
                earned += evaluation.getEarned(progress);
                if (!progress.isMet()) bestGap = Math.max(bestGap, evaluation.getWorth(progress) - evaluation.getEarned(progress));
                require(!BoardObjectiveService.adviceFor(progress.getObjective()).isEmpty(), "Objetivo sem conselho");
            }
            require(Math.abs(worth - 100) <= 2, club.getName() + ": objetivos somam " + worth);
            require(Math.abs(earned - evaluation.getConfidence()) <= 3, club.getName() + ": pontos não batem com a confiança");
            BoardObjectiveService.ObjectiveProgress next = evaluation.getNextStep();
            require(next == null || evaluation.getWorth(next) - evaluation.getEarned(next) == bestGap, "Próximo passo errado");
        }
        for (Club owner : league.getClubs()) {
            for (BoardObjectiveService.ObjectiveProgress progress : BoardObjectiveService.evaluate(league, owner).getObjectives()) {
                if (progress.getObjective().getType() != BoardObjective.Type.STADIUM_PROJECT) continue;
                require(!progress.isMet(), "Obra cumprida sem nenhuma reforma");
                owner.beginBoardSeason(1969);
                owner.getFinance().setBalance(500_000_000L);
                require(owner.startStadiumRenovation(StadiumRenovationPlan.STANDS), "Reforma recusada");
                require(stadium(league, owner).isMet(), "Reforma iniciada não cumpriu o objetivo");
                while (owner.isStadiumRenovationInProgress()) owner.advanceStadiumRenovationDay();
                require(stadium(league, owner).isMet(), "Reforma concluída deixou de valer");
            }
        }
        Club club = league.getClubs().get(0);
        require(club.getBoardCheckpoint(1969, "MEIO") == -1, "Avaliação inventada");
        club.recordBoardCheckpoint(1969, "MEIO", 140);
        require(club.getBoardCheckpoint(1969, "MEIO") == 100 && club.getBoardCheckpoint(1970, "MEIO") == -1, "Avaliação na temporada errada");
        club.recordFinalBoardEvaluation(1969, 52, false);
        require(club.getBoardCheckpoint(1969, "FINAL") == 52, "Avaliação final não registrada");
        System.out.println("Board confidence: objective points, next step and checkpoints OK.");
    }

    private static BoardObjectiveService.ObjectiveProgress stadium(League league, Club club) {
        for (BoardObjectiveService.ObjectiveProgress progress : BoardObjectiveService.evaluate(league, club).getObjectives()) {
            if (progress.getObjective().getType() == BoardObjective.Type.STADIUM_PROJECT) return progress;
        }
        throw new AssertionError("Sem objetivo de estádio");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
