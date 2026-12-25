package io.github.some_example_name;

import io.github.some_example_name.model.*;

/** Hall da Fama: critérios, caminho até lá e a ligação com a carreira arquivada. */
public final class HallOfFameRegressionTest {
    public static void main(String[] args) {
        League league = new League("WFL", 1969);
        for (int i = 0; i < 2; i++) league.addClub(new Club("Clube" + i, "Brasil", i == 0 ? "Ocidental" : "Oriental", 80, 90_000_000, "Arena", "santos.png"));
        Player scorer = player("Artilheiro", 82), reserve = player("Reserva", 60);
        scorer.transferTo(league.getClubs().get(0));
        reserve.transferTo(league.getClubs().get(1));
        LeagueHistory history = league.getHistory();
        float before = -1f;
        for (int season = 0; season < 3; season++) {
            for (int goal = 0; goal < 60; goal++) scorer.addGoal();
            history.captureSeason(league);
            LeagueHistory.PlayerCareer career = history.findCareer("Artilheiro", league.getCurrentSeason());
            require(career != null && career.getSeasons().size() == season + 1, "Carreira não encontrada pelo nome e ano");
            require(LeagueHistory.hallProgress(career) > before || before == 1f, "O caminho até o Hall não avançou");
            before = LeagueHistory.hallProgress(career);
            league.startNewSeason();
        }
        LeagueHistory.PlayerCareer star = history.findCareer("Artilheiro", 1969), other = history.findCareer("Reserva", 1969);
        require(history.findCareer("Artilheiro", 1950) == null, "Achou carreira fora do período");
        require(LeagueHistory.HallCriterion.GOALS.progress(star) == 1f && LeagueHistory.hallProgress(star) == 1f, "180 gols deveriam bastar");
        require(LeagueHistory.hallProgress(other) < 1f, "Reserva sem jogos com vaga garantida");
        require(history.getHonours(star).stream().filter(honour -> honour.endsWith("ARTILHEIRO")).count() == 3, "Prêmios fora da carreira: " + history.getHonours(star));
        history.considerForHallOfFame(scorer, 1972);
        history.considerForHallOfFame(reserve, 1972);
        history.considerForHallOfFame(scorer, 1973);
        require(history.getHallOfFame().size() == 1 && history.getHallEntry(star.getPlayerId()).getInductionYear() == 1972, "Hall da Fama errado");
        require(history.getHallEntry(other.getPlayerId()) == null && history.getHallEntry(null) == null, "Entrada inexistente");
        System.out.println("Hall of Fame: criteria, progress, honours and career links OK.");
    }

    private static Player player(String name, int level) {
        return new Player(name, "Brasil", Position.ST, null, 25, new TechnicalAttributes(level, level, level, level, level, 20), level + 2, 10_000);
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
