package io.github.some_example_name.engine;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;

public final class MatchOddsRegressionTest {
    public static void main(String[] args) {
        Club equalHome = team("Casa equilibrada", 75);
        Club equalAway = team("Fora equilibrado", 75);
        MatchOddsService.Probabilities equal = MatchOddsService.calculate(equalHome, equalAway);
        require(sum(equal) == 100, "Probabilidades equilibradas não somam 100%");
        require(equal.homeWinPercent > equal.awayWinPercent,
            "Mando de campo não trouxe uma vantagem moderada");
        require(equal.homeWinPercent <= 48 && equal.drawPercent >= 22,
            "Mando de campo ou empate estão exagerados em times iguais");

        Club strong = team("Forte", 88);
        Club weak = team("Fraco", 66);
        MatchOddsService.Probabilities strongAtHome = MatchOddsService.calculate(strong, weak);
        MatchOddsService.Probabilities strongAway = MatchOddsService.calculate(weak, strong);
        require(strongAtHome.homeWinPercent > 60, "Grande favorito em casa foi subestimado");
        require(strongAway.awayWinPercent > strongAway.homeWinPercent,
            "Mando de campo anulou indevidamente a superioridade do visitante");
        require(sum(strongAtHome) == 100 && sum(strongAway) == 100,
            "Arredondamento das probabilidades perdeu ou criou pontos percentuais");

        int healthyChance = MatchOddsService.calculate(strong, weak).homeWinPercent;
        Player keyPlayer = strong.getStartingXI().get(10);
        keyPlayer.injureForDays(30, "Lesão de teste");
        int injuredChance = MatchOddsService.calculate(strong, weak).homeWinPercent;
        require(injuredChance < healthyChance, "Desfalque real não reduziu o favoritismo");

        System.out.println("Match odds: lineup, home edge, strength, absences, Poisson draw and 100% rounding OK.");
    }

    private static Club team(String name, int quality) {
        Club club = new Club(name, "Brasil", "Ocidental", quality, 50_000_000, "Arena", "santos.png");
        club.setFormation(Formation.F_433);
        Position[] positions = {Position.GK, Position.LB, Position.CB, Position.CB, Position.RB,
            Position.CM, Position.CM, Position.CM, Position.LW, Position.ST, Position.RW};
        for (int index = 0; index < positions.length; index++) {
            Position position = positions[index];
            TechnicalAttributes attributes = position == Position.GK
                ? new TechnicalAttributes(15, 45, quality, quality, 20, quality)
                : new TechnicalAttributes(quality, quality, quality, quality, quality, 15);
            Player player = new Player(name + " " + index, "Brasil", position, null, 25,
                attributes, Math.min(99, quality + 5), 200_000);
            player.transferTo(club);
            club.getStartingXI().add(player);
            club.getTacticsMap().put(index, player);
        }
        return club;
    }

    private static int sum(MatchOddsService.Probabilities odds) {
        return odds.homeWinPercent + odds.drawPercent + odds.awayWinPercent;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
