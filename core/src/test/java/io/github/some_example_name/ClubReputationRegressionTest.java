package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubReputationService;
import io.github.some_example_name.model.InboxMessage;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.StandingsRow;

import java.util.List;

/** A reputação acompanha a campanha, aos poucos e sem inflar a liga. */
public final class ClubReputationRegressionTest {
    public static void main(String[] args) {
        require(ClubReputationService.calculateChange(80, 1, 20, 8) == 4, "Campeão pequeno cresce no máximo 4.");
        require(ClubReputationService.calculateChange(95, 20, 20, 0) == -3, "Gigante na lanterna perde prestígio.");
        require(ClubReputationService.calculateChange(97, 1, 20, 0) == 0, "Quem confirma o esperado fica onde está.");
        require(ClubReputationService.calculateChange(98, 6, 20, 8) > 0, "Campeão não termina menor.");
        require(ClubReputationService.calculateChange(99, 1, 20, 8) == 0, "O teto é 99.");
        int fallen = 95;
        for (int year = 0; year < 40; year++) fallen += ClubReputationService.calculateChange(fallen, 20, 20, 0);
        require(fallen >= 78 && fallen <= 84, "Anos ruins levam ao patamar da campanha: " + fallen);

        GameDatabase database = new GameDatabase();
        League league = new League("Teste", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        List<Club> clubs = league.getClubs();
        Club underdog = clubs.get(17);
        Club giant = clubs.get(0);
        underdog.setUserControlled(true);
        for (Club club : clubs) {
            if (club != underdog) finished(league, underdog, club, 3, 0);
            if (club != giant && club != underdog) finished(league, club, giant, 2, 0);
        }
        List<StandingsRow> table = league.getFullStandings(null);
        require(table.get(0).club == underdog, "O azarão deveria liderar.");

        int before = underdog.getReputation(), giantBefore = giant.getReputation();
        long tv = underdog.getFinance().getTvRevenue();
        league.beginOffseason();
        require(underdog.getReputation() == before + underdog.getLastReputationChange() && underdog.getLastReputationChange() > 0,
            "A campanha não elevou o clube.");
        require(giant.getReputation() < giantBefore, "O gigante não perdeu reputação.");
        require(underdog.getFinance().getTvRevenue() > tv, "A cota de TV deveria crescer junto.");
        require(underdog.describeReputation().contains("+" + underdog.getLastReputationChange()), "A tela não mostra a variação.");
        int messages = 0;
        for (InboxMessage message : league.getInbox()) if (message.getId().startsWith("reputation:")) messages++;
        require(messages == 1, "Só o clube do usuário recebe o aviso: " + messages);
        int after = underdog.getReputation();
        league.beginOffseason();
        require(underdog.getReputation() == after, "A mesma temporada não pode contar duas vezes.");
        System.out.println("Reputação dos clubes: OK.");
    }

    private static void finished(League league, Club home, Club away, int homeGoals, int awayGoals) {
        Match match = new Match(home, away);
        match.setStage("REGULAR");
        match.setDate(league.getCurrentDate());
        match.setResult(homeGoals, awayGoals);
        league.getSchedule().add(match);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
