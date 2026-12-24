package io.github.some_example_name.screens;

import com.badlogic.gdx.scenes.scene2d.Stage;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.BoardObjectiveService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.InboxMessage;

import java.util.Calendar;
import java.util.Date;

/** Relatórios persistentes de início, meio de temporada e Trade Deadline. */
public final class BoardReviewDialog {
    private BoardReviewDialog() { }

    public static boolean showDue(Stage stage, Main game, Club club) {
        if (stage == null || game == null || game.league == null || club == null
            || !"REGULAR".equals(game.league.getCurrentStage())) return false;

        int season = game.league.getCurrentSeason();
        club.beginBoardSeason(season);
        int played = regularMatches(club, game, true);
        int total = regularMatches(club, game, false);

        String checkpoint = null;
        if (!club.hasShownBoardReview(season, "INICIO") && played == 0) {
            checkpoint = "INICIO";
        } else if (!club.hasShownBoardReview(season, "MEIO")
            && total > 0 && played >= Math.max(1, (int) Math.ceil(total / 2d))) {
            checkpoint = "MEIO";
        } else if (!club.hasShownBoardReview(season, "DEADLINE")
            && reachedTradeDeadline(game.league.getCurrentDate())) {
            checkpoint = "DEADLINE";
        }

        if (checkpoint == null) return false;
        BoardObjectiveService.Evaluation evaluation = BoardObjectiveService.evaluate(game.league, club, game.managerCareer);
        club.markBoardReviewShown(season, checkpoint);
        club.recordBoardCheckpoint(season, checkpoint, evaluation.getConfidence());
        if (!"INICIO".equals(checkpoint)) club.updateBoardConfidence(evaluation.getConfidence());
        game.league.postInboxMessage(new InboxMessage(
            "board:" + season + ":" + checkpoint + ":" + club.getName(),
            game.league.getCurrentDate(), "DIRETORIA", title(checkpoint, season),
            message(checkpoint, evaluation) + " Confira os objetivos na tela da Diretoria.",
            "BOARD", null));
        return true;
    }

    private static int regularMatches(Club club, Main game, boolean onlyPlayed) {
        int count = 0;
        for (Match match : game.league.getSchedule()) {
            if (!"REGULAR".equals(match.getStage())) continue;
            if (match.getHomeTeam() != club && match.getAwayTeam() != club) continue;
            if (!onlyPlayed || match.isPlayed()) count++;
        }
        return count;
    }

    private static boolean reachedTradeDeadline(Date date) {
        if (date == null) return false;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        return month > Calendar.SEPTEMBER || (month == Calendar.SEPTEMBER && day >= 15);
    }

    private static String title(String checkpoint, int season) {
        if ("INICIO".equals(checkpoint)) return "OBJETIVOS " + season;
        if ("MEIO".equals(checkpoint)) return "AVALIAÇÃO DA DIRETORIA • MEIO DA TEMPORADA";
        return "AVALIAÇÃO DA DIRETORIA • TRADE DEADLINE";
    }

    private static String message(String checkpoint, BoardObjectiveService.Evaluation evaluation) {
        if ("INICIO".equals(checkpoint)) {
            return "A diretoria definiu o que espera da temporada. As prioridades críticas pesam mais.";
        }
        String confidence = "Confiança: " + evaluation.getStatus() + " (" + evaluation.getConfidence() + "%), com "
            + evaluation.getCompleted() + " de " + evaluation.getObjectives().size() + " objetivos cumpridos. ";
        return "DEADLINE".equals(checkpoint) && evaluation.getConfidence() < 45
            ? confidence + "Esta é a última grande janela para ajustar o elenco."
            : confidence + evaluation.getDescription();
    }
}
