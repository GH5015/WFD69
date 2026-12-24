package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.simulation.SeasonSimulator;
import io.github.some_example_name.model.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Comparator;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Random;

/** Mesa de trocas: interesse alinhado ao aceite, caminhos aceitos, paciência e lista de trocas. */
public final class TradeTableRegressionTest {
    public static void main(String[] args) throws Exception {
        // 1969 fica antes da época do calendário; a paciência precisa funcionar nas duas eras.
        for (int year : new int[] {1969, 2007}) run(year);
        System.out.println("Trade table: interest, ideas, patience, press and transfer list OK.");
    }

    private static void run(int year) throws Exception {
        League league = league(year);
        Club user = league.getClubs().get(0);
        int accepted = 0, ideasFound = 0, withoutIdea = 0;
        for (Club partner : league.getClubs()) {
            if (partner == user) continue;
            for (int mine = 0; mine < 20; mine += 4) {
                for (int theirs = 1; theirs < 20; theirs += 6) {
                    TradeOffer offer = new TradeOffer(user, partner);
                    offer.addPlayerToGive(user.getSquad().get(mine));
                    offer.addPlayerToReceive(partner.getSquad().get(theirs));
                    if (!TradeRulesValidator.validateRules(offer, league).isValid) continue;
                    boolean yes = TradeNegotiator.analyzeProposal(offer, year).getStatus() == TradeDecision.Status.ACCEPTED;
                    int interest = TradeTable.interest(offer, year);
                    require(yes == (interest >= 100), "Barra em " + interest + " com aceite " + yes);
                    if (yes) accepted++;
                    if (yes || theirs != 1) continue;
                    java.util.List<TradeTable.Idea> ideas = TradeTable.ideas(league, offer);
                    if (ideas.isEmpty()) withoutIdea++;
                    for (TradeTable.Idea idea : ideas) {
                        ideasFound++;
                        require(TradeRulesValidator.validateRules(idea.getOffer(), league).isValid, "Sugestão contra o regulamento");
                        require(TradeNegotiator.analyzeProposal(idea.getOffer(), year).getStatus()
                            == TradeDecision.Status.ACCEPTED, "Sugestão que o clube recusa: " + idea.getChange());
                    }
                }
            }
            require(league.getTradeDesk().patience(partner, league.getCurrentDate()) == TradeDesk.MAX_PATIENCE,
                "Consultar caminhos gastou paciência");
        }
        require(accepted > 0 && ideasFound > withoutIdea, "Mercado travado: " + accepted + "/" + ideasFound + "/" + withoutIdea);

        // Provocações cansam o clube; ele volta depois do prazo.
        Club partner = league.getClubs().get(9);
        TradeOffer insult = new TradeOffer(user, partner);
        insult.addPlayerToGive(user.getSquad().stream().min(Comparator.comparingInt(Player::getOverall)).get());
        insult.addPlayerToReceive(partner.getSquad().stream().max(Comparator.comparingInt(Player::getOverall)).get());
        TradeTable.Response first = TradeTable.present(league, insult);
        require(first.getDecision().getStatus() == TradeDecision.Status.REJECTED && first.getPatience() == 1, "Provocação não pesou");
        require(!first.getReasons().isEmpty() && first.getPressChance() == 0, "Recusa sem motivo");
        TradeTable.Response second = TradeTable.present(league, insult);
        require(second.getDaysClosed() == 14 && TradeTable.present(league, insult).getReasons().isEmpty(), "O clube continuou na mesa");
        League saved = copy(league);
        require(saved.getTradeDesk().daysClosed(saved.getClubs().get(9), saved.getCurrentDate()) == 14, "O save perdeu a paciência");
        league.setCurrentDate(new Date(league.getCurrentDate().getTime() + 14L * 86_400_000L));
        require(league.getTradeDesk().patience(partner, league.getCurrentDate()) == TradeDesk.MAX_PATIENCE, "O clube não voltou à mesa");
        require(!TradeTable.press(league, insult, new Random(1)), "Bater o pé não pode salvar uma provocação");

        // Lista de trocas: limite, saída automática e propostas miradas.
        TradeDesk desk = league.getTradeDesk();
        for (int index = 0; index < 7; index++) desk.toggleListed(user, user.getSquad().get(index + 11));
        require(desk.listedPlayers(user).size() == TradeDesk.MAX_LISTED, "Limite da lista ignorado");
        Player gone = desk.listedPlayers(user).get(0);
        gone.transferTo(partner);
        require(!desk.listedPlayers(user).contains(gone) && !desk.isListed(gone), "Jogador trocado ficou na lista");
        int offers = 0, aimed = 0;
        for (int day = 0; day < 60; day++) {
            league.setCurrentDate(new Date(league.getCurrentDate().getTime() + 86_400_000L));
            if (!IncomingTradeOfferService.processWeeklyOffer(league, user)) continue;
            TradeOffer offer = league.getPendingIncomingTradeOffer();
            offers++;
            if (offer.getUserPlayers().stream().anyMatch(desk::isListed)) aimed++;
            league.clearPendingIncomingTradeOffer(offer);
        }
        require(offers > 0 && aimed * 10 >= offers * 7, "Propostas não miram a lista: " + aimed + "/" + offers);

        TradeImpact impact = TradeImpact.forClub(user, java.util.Collections.<Player>emptyList(), java.util.Collections.<Player>emptyList());
        require(impact.getElevenDelta() == 0d && impact.getPayrollDelta() == 0L, "Troca vazia mudou o time");
    }

    private static League league(int year) {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(league.getCurrentSeason());
        DraftOrderService.initializeDraftPicks(league, 1970);
        new SeasonSimulator().createSchedule(league);
        if (year == 1969) return league;
        // Mesmos elencos, com o relógio depois de 1970.
        try {
            java.lang.reflect.Field season = League.class.getDeclaredField("currentSeason");
            season.setAccessible(true);
            season.setInt(league, year);
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
        league.setCurrentDate(new GregorianCalendar(year, java.util.Calendar.MARCH, 1).getTime());
        DraftOrderService.initializeDraftPicks(league, year + 1);
        for (Club club : league.getClubs()) for (Player player : club.getSquad()) player.setContractEndYear(year + 3);
        return league;
    }

    private static League copy(League league) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new ObjectOutputStream(bytes).writeObject(league);
        return (League) new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())).readObject();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
