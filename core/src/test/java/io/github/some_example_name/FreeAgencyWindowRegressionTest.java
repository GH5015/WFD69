package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.*;
import java.util.*;

/** Janela de propostas da Free Agency e a passagem do tempo para quem está sem clube. */
public final class FreeAgencyWindowRegressionTest {
    public static void main(String[] args) {
        window();
        chances();
        aging();
        System.out.println("Free Agency window: open bids, raises, cap commitments, signing day, odds and free agent aging OK.");
    }

    private static League league() {
        GameDatabase database = new GameDatabase();
        League league = new League("WFL", 1969);
        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(1969);
        for (Club club : league.getClubs()) club.setUserControlled(false);
        return league;
    }

    private static void day(League league, int day) {
        league.setCurrentDate(new GregorianCalendar(league.getCurrentSeason(), Calendar.NOVEMBER, day, 12, 0).getTime());
    }

    private static void window() {
        League league = league();
        Club user = league.getClubs().get(3);
        user.setUserControlled(true);
        FreeAgencyService market = new FreeAgencyService(league);
        // Cada clube perde quatro jogadores, para haver o que disputar.
        for (Club club : league.getClubs()) for (int i = 0; i < 4; i++) release(market, club.getSquad().get(i * 3));
        league.setCurrentStage("OFFSEASON");
        day(league, 5);
        require(market.processAiFreeAgentSignings(user, 1969) == 0 && market.getClubBids(user).isEmpty(), "Bids before the window");
        day(league, 6);
        require(SeasonCalendar.isOfferWindowOpen(league) && OffseasonPhase.at(league.getCurrentDate()) == OffseasonPhase.OFFERS, "Window did not open");
        market.processPendingOffers(user, 1969);
        List<Player> free = new ArrayList<>(market.getFreeAgents());
        free.sort((a, b) -> b.getOverall() - a.getOverall());
        Player star = free.get(0);
        require(market.getBidCount(star) >= 2, "The best free agent should be disputed: " + market.getBidCount(star));
        int bidding = 0;
        for (Club club : league.getClubs()) if (!market.getClubBids(club).isEmpty()) bidding++;
        require(bidding >= league.getClubs().size() / 2, "Few clubs took part: " + bidding);

        long rich = Math.max(market.getAskingSalary(star, user, market.getPreferredYears(star)), market.getRequestedAnnualSalary(star));
        FreeAgencyService.Submission low = market.submitOffer(user, star, market.getRequestedAnnualSalary(star) * 80 / 100, 3);
        require(low.isAccepted() && market.getBidPlace(star, user) > 0, "Bid refused: " + low.getMessage());
        require(market.submitOffer(user, star, rich, market.getPreferredYears(star)).isAccepted(), "Raise refused");
        require(market.getClubBids(user).size() == 1 && market.getCommittedSalaries(user, null) == rich, "Raise left two bids");
        require(market.getUserOffers().size() == 1, "Raise left two offers");
        require(market.getCommittedSalaries(user, star) == 0L, "Own bid counted against itself");
        require(market.withdrawOffer(user, star) && market.getBidPlace(star, user) == 0 && market.findOffer(star) == null, "Withdrawal failed");
        require(market.submitOffer(user, star, rich, market.getPreferredYears(star)).isAccepted(), "Bid after withdrawal refused");

        boolean raised = false;
        for (int day = 7; day <= 10; day++) {
            day(league, day);
            market.processPendingOffers(user, 1969);
            require(market.processAiFreeAgentSignings(user, 1969) == 0, "Someone signed during the window");
            for (Player player : market.getFreeAgents()) for (OfferWindow.Bid bid : market.getBids(player)) raised |= bid.isRaised();
            for (Club club : league.getClubs()) require(club.getFinance().getAnnualPayroll() + market.getCommittedSalaries(club, null)
                <= club.getFinance().getHardCap() || club.getFinance().getAnnualPayroll() > club.getFinance().getHardCap(), "Bids above the cap");
            require(league.getFreeAgencyHistory(1969).isEmpty(), "Signing before the decision");
        }
        require(raised, "No club ever raised a bid");
        market = saved(market, league, user);
        day(league, 11);
        market.processPendingOffers(user, 1969);
        List<OfferWindow.Decision> decisions = market.getOfferWindow().getDecisions();
        require(market.hasUnseenSigningDay() && decisions.size() >= league.getClubs().size() * 2 / 3, "Signing day did not happen: " + decisions.size());
        int signed = 0;
        for (OfferWindow.Decision decision : decisions) if (decision.getClub() != null) {
            signed++;
            require(decision.getPlayer().getCurrentClub() == decision.getClub() && decision.getPlayer().getContractYears() <= 5, "Decision not applied");
        }
        require(league.getFreeAgencyHistory(1969).size() == signed && signed > decisions.size() / 2, "History does not match: " + signed);
        FreeAgencyService.Offer offer = market.findOffer(star);
        require(offer != null && offer.getStatus() != FreeAgencyService.OfferStatus.PENDING && decisions.stream().anyMatch(d -> d.getPlayer() == star && d.getUserPlace() > 0), "User got no answer");
        market.markSigningDaySeen();
        market.runOfferWindow(user);
        require(!market.hasUnseenSigningDay() && market.getOfferWindow().getDecisions().size() == decisions.size(), "Signing day repeated");
        for (Club club : league.getClubs()) require(club.getSquad().size() <= 26, "Roster above the limit");
        day(league, 12);
        market.processAiFreeAgentSignings(user, 1969);
        for (int i = 0; i < 8; i++) System.out.println("  " + decisions.get(i).getPlayer().getOverall() + " propostas " + decisions.get(i).getBids() + " " + (decisions.get(i).getClub() == null ? "ninguém" : decisions.get(i).getClub().getName() + " " + decisions.get(i).getAnnualSalary()));
        System.out.println("clubes na disputa=" + bidding + " decisões=" + decisions.size() + " assinaram=" + signed + " clubes=" + league.getClubs().size());
    }

    /** A chance da tela precisa bater, no conjunto, com o que acontece no dia das assinaturas. */
    private static void chances() {
        double expected = 0, won = 0;
        int count = 0;
        for (int round = 0; round < 14; round++) {
            League league = league();
            Club user = league.getClubs().get(round * 2 % league.getClubs().size());
            user.setUserControlled(true);
            FreeAgencyService market = new FreeAgencyService(league);
            for (Club club : league.getClubs()) for (int i = 0; i < 4; i++) release(market, club.getSquad().get((i * 4 + round) % club.getSquad().size()));
            for (int i = 0; i < 6; i++) release(market, user.getSquad().get(user.getSquad().size() - 1));
            league.setCurrentStage("OFFSEASON");
            for (int day = 6; day <= 10; day++) { day(league, day); market.processPendingOffers(user, 1969); }
            List<Player> bids = new ArrayList<>();
            for (Player player : new ArrayList<>(market.getFreeAgents())) {
                if (market.getBidCount(player) == 0 || bids.size() == 6) continue;
                int years = market.getPreferredYears(player);
                long lead = market.getLeadingSalary(player, user, years);
                if (lead < 0) continue;
                if (market.submitOffer(user, player, Math.max(lead, market.getRequestedAnnualSalary(player) * (88 + bids.size() * 4) / 100), years).isAccepted()) bids.add(player);
            }
            for (Player player : bids) {
                OfferWindow.Bid bid = market.getOfferWindow() == null ? null : mine(market, player, user);
                expected += market.estimateAcceptanceChance(player, user, bid.getAnnualSalary(), bid.getYears()) / 100d;
                count++;
            }
            day(league, 11);
            market.processPendingOffers(user, 1969);
            for (Player player : bids) if (player.getCurrentClub() == user) won++;
        }
        System.out.println("propostas=" + count + " esperado=" + expected + " venceu=" + won);
        require(count > 40 && Math.abs(expected - won) / count < .14d, "Odds are off: expected " + expected + ", won " + won + " of " + count);
    }

    private static OfferWindow.Bid mine(FreeAgencyService market, Player player, Club user) {
        for (OfferWindow.Bid bid : market.getBids(player)) if (bid.getClub() == user) return bid;
        throw new AssertionError("Bid lost");
    }

    private static void aging() {
        League league = league();
        FreeAgencyService market = new FreeAgencyService(league);
        Player young = new Player("Jovem Livre", "Brasil", Position.ST, null, 22, new TechnicalAttributes(70, 70, 70, 70, 70, 20), 80, 10_000);
        Player old = new Player("Velho Livre", "Brasil", Position.ST, null, 40, new TechnicalAttributes(70, 70, 70, 70, 70, 20), 70, 10_000_000);
        young.applyInMatchFatigue(60);
        market.addUndraftedFreeAgents(Arrays.asList(young, old));
        Player squad = league.getClubs().get(0).getSquad().get(0);
        int age = squad.getAge();
        for (int i = 0; i < 40; i++) market.advanceFreeAgentDay();
        require(young.getFatigue() > 95, "Free agents never rest: " + young.getFatigue());
        league.setCurrentStage("PLAYOFFS");
        league.beginOffseason();
        market.releaseExpiredContractsAtOffseasonStart();
        market.releaseExpiredContractsAtOffseasonStart();
        market.getFreeAgents();
        require(young.getAge() == 23, "Free agent did not age exactly once: " + young.getAge());
        require(squad.getAge() == age + 1, "Released player aged twice: " + squad.getAge());
        require(!market.getFreeAgents().contains(old), "A 41-year-old is still waiting for a club");
        young.applyDevelopmentGrowth(0, 0, 0, 0, 0, 0);
        young.setAge(35);
        io.github.some_example_name.engine.DevelopmentEngine engine = new io.github.some_example_name.engine.DevelopmentEngine();
        int before = young.getOverall();
        for (int week = 0; week < 104; week++) engine.updateFreeAgents(market.getFreeAgents(), 1970);
        require(young.getOverall() < before, "Veterans without a club never decline");
    }

    private static void release(FreeAgencyService market, Player player) {
        player.transferTo(null);
        market.addUndraftedFreeAgents(Collections.singletonList(player));
    }

    /** O jogo salvo no meio da janela não pode perder as ofertas. */
    private static FreeAgencyService saved(FreeAgencyService market, League league, Club user) {
        int bids = market.getClubBids(user).size();
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(bytes);
            out.writeObject(market);
            out.close();
            FreeAgencyService copy = (FreeAgencyService) new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())).readObject();
            require(copy.getUserOffers().size() == bids, "Offers lost in the save");
        } catch (Exception error) { throw new AssertionError(error); }
        return market;
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
