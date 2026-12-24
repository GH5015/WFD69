package io.github.some_example_name.engine;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.AiTacticalIdentityService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Banco da IA, disciplina e evolução da identidade tática. */
public final class MatchManagementRegressionTest {
    private static final int MATCHES = 600;

    public static void main(String[] args) {
        plansFollowTheScoreboard();
        trailingClubReactsAndUserClubDoesNot();
        disciplineStaysRealistic();
        fiveYellowsSuspendOnce();
        identityEvolvesOnlyForAiClubs();
        System.out.println("Match management: AI bench, plans, cards, suspensions and identity OK.");
    }

    private static void plansFollowTheScoreboard() {
        require(AiMatchManager.choosePlan(30, -1, 0, 0d) == AiMatchManager.Plan.BASE, "IA mudou cedo demais");
        require(AiMatchManager.choosePlan(60, -1, 0, 0d) == AiMatchManager.Plan.CHASE, "IA não buscou o empate");
        require(AiMatchManager.choosePlan(85, -1, 0, 0d) == AiMatchManager.Plan.ALL_OUT, "IA não arriscou no fim");
        require(AiMatchManager.choosePlan(80, 1, 0, 0d) == AiMatchManager.Plan.PROTECT, "IA não protegeu a vantagem");
        require(AiMatchManager.choosePlan(60, 3, 0, 0d) == AiMatchManager.Plan.CONTROL, "IA não administrou a goleada");
        require(AiMatchManager.choosePlan(20, 0, -1, 0d) == AiMatchManager.Plan.COMPACT, "IA ignorou a expulsão");
    }

    private static void trailingClubReactsAndUserClubDoesNot() {
        Club ai = club(0, false);
        Club user = club(1, true);
        Match match = match(ai, user);
        new MatchEngine().prepareMatchLineups(match);
        match.setAwayGoals(1);
        float aiMentality = ai.getMentalityValue();
        float userMentality = user.getMentalityValue();
        List<Player> userLineup = user.getStartingXI();
        AiMatchManager aiBench = new AiMatchManager(match, true, new Random(7));
        AiMatchManager userBench = new AiMatchManager(match, false, new Random(7));
        Set<Player> starters = new HashSet<>(ai.getStartingXI());
        Set<Player> entered = new HashSet<>(starters);
        boolean narratedPlan = false;
        for (int minute = 1; minute <= 90; minute++) {
            for (Player player : ai.getStartingXI()) player.applyInMatchFatigue(.5d);
            Set<Player> before = new HashSet<>(ai.getStartingXI());
            for (MatchEvent event : aiBench.beforeMinute(minute)) narratedPlan |= "TATICA".equals(event.type);
            for (Player player : ai.getStartingXI()) {
                if (!before.contains(player)) require(entered.add(player), "Jogador substituído voltou a campo");
            }
            for (Player player : before) {
                require(ai.getStartingXI().contains(player) || starters.contains(player), "IA tirou quem acabou de entrar");
            }
            require(userBench.beforeMinute(minute).isEmpty(), "Clube do usuário foi alterado pela IA");
        }
        require(narratedPlan && ai.getMentalityValue() > aiMentality, "IA perdendo não mudou a tática");
        require(aiBench.getSubstitutions() >= 2 && aiBench.getSubstitutions() <= AiMatchManager.MAX_SUBSTITUTIONS,
            "Trocas da IA fora do limite: " + aiBench.getSubstitutions());
        require(ai.getStartingXI().size() == 11, "IA terminou com escalação incompleta");
        require(user.getMentalityValue() == userMentality && user.getStartingXI().equals(userLineup),
            "Escolhas do usuário não foram preservadas");

        new MatchEngine().finalizeMatch(match);
        require(ai.getMentalityValue() == aiMentality, "Plano de emergência vazou para o próximo jogo");
    }

    private static void disciplineStaysRealistic() {
        Club home = club(0, false);
        Club away = club(1, false);
        double fouls = 0d, yellows = 0d, reds = 0d;
        for (int index = 0; index < MATCHES; index++) {
            rest(home);
            rest(away);
            Match match = match(home, away);
            new MatchEngine().simulate(match);
            fouls += match.getHomeFouls() + match.getAwayFouls();
            reds += match.getHomeRedCards() + match.getAwayRedCards();
        }
        for (Club club : new Club[] {home, away}) {
            for (Player player : club.getSquad()) yellows += player.getSeasonYellowCards();
        }
        fouls /= MATCHES; yellows /= MATCHES; reds /= MATCHES;
        require(fouls > 14d && fouls < 30d, "Faltas por jogo fora do esperado: " + fouls);
        require(yellows > 2d && yellows < 6d, "Amarelos por jogo fora do esperado: " + yellows);
        require(reds > .05d && reds < .35d, "Vermelhos por jogo fora do esperado: " + reds);
    }

    private static void fiveYellowsSuspendOnce() {
        Club home = club(0, false);
        Club away = club(1, false);
        Player player = home.getStartingXI().get(3);
        for (int card = 1; card <= Player.YELLOWS_PER_SUSPENSION; card++) {
            require(player.canPlay(), "Suspenso antes do quinto amarelo");
            player.addYellowCard();
            new MatchEngine().finalizeMatch(match(home, away));
        }
        require(player.getSuspendedMatches() == 1, "Quinto amarelo não suspendeu");
        require(player.getAccumulatedYellowCards() == 0, "Contagem não zerou após a punição");
        new MatchEngine().finalizeMatch(match(home, away));
        require(player.canPlay(), "Suspensão durou mais de um jogo");

        player.addYellowCard();
        player.addYellowCard();
        new MatchEngine().finalizeMatch(match(home, away));
        require(player.getSuspendedMatches() == 1 && player.getAccumulatedYellowCards() == 0,
            "Expulsão por dois amarelos também contou no acúmulo");
    }

    private static void identityEvolvesOnlyForAiClubs() {
        League league = new League("WFL", 1969);
        Club ai = club(0, false);
        Club user = club(1, true);
        league.addClub(ai);
        league.addClub(user);
        AiTacticalIdentityService.evolve(league);
        float userPassing = user.getPassing();
        setPlan(ai, 80f);
        ai.hireStaff(new StaffMember(StaffRole.COACH, "Novo Técnico", 80, 100_000L, 1999, "Brasil", "Posse e circulação"));
        AiTacticalIdentityService.evolve(league);
        float afterChange = ai.getPassing();
        require(afterChange < 65f, "Treinador novo não mudou a identidade: " + afterChange);
        AiTacticalIdentityService.evolve(league);
        require(ai.getPassing() < afterChange && afterChange - ai.getPassing() < 10f,
            "Continuidade do treinador deveria ajustar aos poucos");
        require(user.getPassing() == userPassing, "Identidade do usuário foi alterada");
    }

    private static void setPlan(Club club, float value) {
        club.setTempo(value);
        club.setMentalityValue(value);
        club.setPassing(value);
        club.setWidth(value);
        club.setPressure(value);
    }

    private static Match match(Club home, Club away) {
        Match match = new Match(home, away);
        match.setDate(new Date(0L));
        return match;
    }

    private static Club club(int index, boolean user) {
        Club club = new GameDatabase().getClubs().get(index);
        club.autoSelectBestFormationAndXI();
        club.setUserControlled(user);
        return club;
    }

    private static void rest(Club club) {
        club.resetSquadMorale();
        for (Player player : club.getSquad()) {
            player.recoverFromInjury(999);
            player.recover(60, 1d);
            while (player.isSuspended()) player.decreaseSuspension();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
