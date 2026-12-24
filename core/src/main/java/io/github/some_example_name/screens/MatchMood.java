package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** O que o placar significou para quem comanda o clube: manchete, frase e cor. */
final class MatchMood {
    final String headline, detail;
    final Color color;
    final boolean celebrate;

    private MatchMood(String headline, String detail, Color color, boolean celebrate) {
        this.headline = headline;
        this.detail = detail;
        this.color = color;
        this.celebrate = celebrate;
    }

    static MatchMood of(League league, Match match, Club club) {
        boolean home = match.getHomeTeam() == club;
        if (club == null || !home && match.getAwayTeam() != club) {
            Club winner = match.getWinningClub();
            return new MatchMood("FIM DE JOGO", winner == null ? "Tudo igual no placar." : winner.getName() + " levou a melhor.",
                StyleFactory.GOLD, false);
        }
        Club rival = home ? match.getAwayTeam() : match.getHomeTeam();
        int scored = home ? match.getHomeGoals() : match.getAwayGoals(), conceded = home ? match.getAwayGoals() : match.getHomeGoals();
        double created = home ? match.getHomeXG() : match.getAwayXG(), allowed = home ? match.getAwayXG() : match.getHomeXG();
        boolean derby = league.getRivalries().level(club, rival) >= 3;
        int margin = scored - conceded;

        if (match.hasPenaltyShootout()) {
            boolean won = match.getWinningClub() == club;
            return won ? new MatchMood("NOS PÊNALTIS!", "Sofrimento até a última cobrança, mas a vaga é sua.", ScreenUI.SUCCESS, true)
                : new MatchMood("FORA NOS PÊNALTIS", "A eliminação veio no detalhe mais cruel do futebol.", ScreenUI.DANGER, false);
        }
        if (margin > 0) {
            String headline = match.isFinalMatch() ? "CAMPEÃO!" : margin >= 4 ? "GOLEADA!" : derby ? "O CLÁSSICO É SEU!"
                : match.isPlayoffs() ? "VITÓRIA NOS PLAYOFFS!" : "VITÓRIA!";
            String detail = margin >= 4 ? "Uma atuação para a torcida contar por anos."
                : club.getWinStreak() >= 3 ? club.getWinStreak() + " vitórias seguidas. O time pegou embalo."
                : created < allowed - .5d ? "Sofreu mais do que queria, mas soube decidir."
                : conceded == 0 ? "Defesa sólida e três pontos na conta."
                : margin == 1 ? "No sufoco também vale." : "O resultado que a torcida veio buscar.";
            return new MatchMood(headline, detail, ScreenUI.SUCCESS, margin >= 2 || derby || match.isPlayoffs());
        }
        if (margin < 0) {
            String headline = margin <= -4 ? "NOITE PARA ESQUECER" : derby ? "DERROTA NO CLÁSSICO" : "DERROTA";
            String detail = club.getLossStreak() >= 3 ? club.getLossStreak() + " derrotas seguidas. A pressão aumenta."
                : margin <= -4 ? "Nada funcionou. O vestiário precisa de resposta."
                : created > allowed + .5d ? "Criou o bastante para sair com outro placar."
                : margin == -1 ? "Faltou pouco. Fica a lição para a próxima." : "O adversário foi melhor hoje.";
            return new MatchMood(headline, detail, ScreenUI.DANGER, false);
        }
        return new MatchMood("EMPATE", created > allowed + .5d ? "Dominou, mas deixou dois pontos pelo caminho."
            : created < allowed - .5d ? "Um ponto ganho em jogo difícil."
            : scored >= 2 ? "Jogo aberto, com gols dos dois lados." : "Ninguém conseguiu quebrar o equilíbrio.", StyleFactory.SOFT_YELLOW, false);
    }
}
