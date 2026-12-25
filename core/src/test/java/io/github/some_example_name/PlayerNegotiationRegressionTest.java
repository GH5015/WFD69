package io.github.some_example_name;

import io.github.some_example_name.model.*;
import java.util.*;

public final class PlayerNegotiationRegressionTest {
    public static void main(String[] args) {
        int reduced = 0, firm = 0, acceptedDiscount = 0;
        for (int i = 0; i < 100; i++) {
            PlayerNegotiation.Session session = new PlayerNegotiation.Session();
            PlayerNegotiation.Response first = PlayerNegotiation.respond(session, 1_000_000, 950_000, 4, 4, 4, "player" + i);
            if (first.salary < 1_000_000) reduced++; else firm++;
            require(PlayerNegotiation.respond(session, 1_000_000, 950_000, 4, 4, 4, "player" + i) == first, "Identical offer rerolled");
            require(session.rounds == (first.accepted ? 0 : 1), "Identical offer used another round");
            for (int round = 0; round < 12; round++)
                PlayerNegotiation.respond(session, 1_000_000, 760_000 + round * 1000, 4, 4, 5, "player" + i);
            require(session.askingRatio >= .80 && session.askingRatio < 1, "Discount limits: " + session.askingRatio);
            PlayerNegotiation.Response accept = PlayerNegotiation.respond(session, 1_000_000,
                PlayerNegotiation.askingSalary(session, 1_000_000), 4, 4, 4, "player" + i);
            require(accept.accepted, "Player refused own latest terms");
            PlayerNegotiation.Response discount = PlayerNegotiation.respond(new PlayerNegotiation.Session(),
                1_000_000, 990_000, 4, 4, 5, "discount" + i);
            if (discount.accepted) acceptedDiscount++;
        }
        require(reduced == 100 && firm == 0 && acceptedDiscount > 0, "Missing varied responses");
        PlayerNegotiation.Response duration = PlayerNegotiation.respond(new PlayerNegotiation.Session(),
            1_000_000, 950_000, 1, 5, 5, "duration");
        require(!duration.accepted && duration.years == 1 && duration.salary > 1_000_000 && duration.salary < 1_160_000
            && duration.message.contains("Com 5 anos"), "Short deals should cost more, not end the talk: " + duration.salary);

        // A chance mostrada na mesa precisa bater com o que a regra faz.
        for (long offer : new long[] {800_000, 840_000, 880_000, 920_000, 965_000, 1_000_000}) {
            int shown = PlayerNegotiation.acceptanceChance(new PlayerNegotiation.Session(), 1_000_000, offer, 4, 4, 5), closed = 0;
            for (int i = 0; i < 4000; i++)
                if (PlayerNegotiation.respond(new PlayerNegotiation.Session(), 1_000_000, offer, 4, 4, 5, "odds" + i * 7919L).accepted) closed++;
            require(Math.abs(shown - closed / 40d) <= 4d, "Offer " + offer + " shows " + shown + "% but closes " + closed / 40d + "%");
        }
        require(PlayerNegotiation.acceptanceChance(new PlayerNegotiation.Session(), 1_000_000, 1_000_000, 1, 4, 5) < 100
            && PlayerNegotiation.acceptanceChance(new PlayerNegotiation.Session(), 1_000_000, 1_130_000, 1, 4, 5) == 100, "Duration premium not shown");
        PlayerNegotiation.Session falling = new PlayerNegotiation.Session();
        require(!PlayerNegotiation.respond(falling, 1_000_000, 800_000, 4, 4, 5, "falling").accepted, "Offer should wait");
        require(PlayerNegotiation.acceptanceChance(falling, 1_000_000, 800_000, 4, 4, 5) == 0, "Repeated offer shown as open");
        falling.askingRatio = .80d;
        require(PlayerNegotiation.acceptanceChance(falling, 1_000_000, 800_000, 4, 4, 5) == 100
            && PlayerNegotiation.respond(falling, 1_000_000, 800_000, 4, 4, 5, "falling").accepted, "Old refusal blocks a matched demand");

        League league = new League("WFL", 1969);
        Club club = new Club("Casa", "Brasil", "Ocidental", 85, 40_000_000, "Arena", "santos.png");
        league.addClub(club); club.setUserControlled(true);
        FreeAgencyService market = new FreeAgencyService(league);
        Player player = new Player("Livre", "Brasil", Position.ST, null, 24,
            new TechnicalAttributes(80,80,80,80,80,60), 90, 10_000);
        market.addUndraftedFreeAgents(Collections.singletonList(player));
        long ask = market.getRequestedAnnualSalary(player);
        require(market.submitOffer(club, player, ask * 85 / 100, 4).isAccepted(), "Initial submission failed");
        market.processPendingOffers(club, 1969);
        FreeAgencyService.Offer counter = market.findOffer(player);
        require(counter.getStatus() == FreeAgencyService.OfferStatus.COUNTER_OFFER && player.getCurrentClub() == null,
            "Counteroffer should leave player free");
        require(market.submitOffer(club, player, counter.getCounterAnnualSalary(), counter.getCounterYears()).isAccepted(), "Counter response failed");
        require(market.findOffer(player).getStatus() == FreeAgencyService.OfferStatus.PENDING, "Latest offer not found");
        require(market.findOffer(player).getAnnualSalary() == counter.getCounterAnnualSalary(), "Counter salary rounded away");
        require(!market.submitOffer(club, player, ask, 4).isAccepted(), "Duplicate pending offer allowed");
        market.processPendingOffers(club, 1969);
        require(market.findOffer(player).getStatus() != FreeAgencyService.OfferStatus.PENDING, "Response never processed");
        margins();
        rivals();
        System.out.println("Player negotiation: concessions, firm demands, discounted acceptance, duration, limited rounds, repeated offers and FA counter workflow OK.");
    }
    /** Entre pagar tudo e perder o negócio precisa haver meio-termo, maior para quem quer mais vir. */
    private static void margins() {
        double[] paid = new double[6];
        for (int interest = 1; interest <= 5; interest++) for (int i = 0; i < 400; i++) {
            PlayerNegotiation.Session session = PlayerNegotiation.open("margem" + i);
            double offer = .85d;
            for (int round = 0; round < 12; round++) {
                PlayerNegotiation.Response answer = PlayerNegotiation.respond(session, 2_000_000, Math.round(2_000_000 * offer), 3, 3, interest, "m" + i);
                if (answer.accepted) break;
                require(!answer.rejected && answer.salary <= 2_000_000 && answer.salary > 2_000_000 * offer, "Conversa sem saída");
                // Sobe até a metade da diferença, como faria quem usa o botão de meio-termo.
                offer = round >= 6 ? answer.salary / 2_000_000d : (offer + answer.salary / 2_000_000d) / 2d;
            }
            paid[interest] += offer / 400d;
        }
        System.out.printf("Pago sobre a pedida, por interesse: %.3f %.3f %.3f %.3f %.3f%n", paid[1], paid[2], paid[3], paid[4], paid[5]);
        require(paid[1] < .985 && paid[5] < paid[1] - .03 && paid[5] > .82, "Margem de negociação fora do esperado");
    }

    /** Uma proposta rival vira contraproposta com prazo; cobrir fecha, ignorar perde o jogador. */
    private static void rivals() {
        int covered = 0, lost = 0, direct = 0, shown = 0, talks = 0;
        for (int i = 0; i < 60; i++) {
            League league = new League("WFL", 1969);
            Club club = new Club("Casa" + i, "Brasil", "Ocidental", 78 + i % 4 * 5, 400_000_000, "Arena", "santos.png");
            club.setUserControlled(true); league.addClub(club);
            for (int c = 0; c < 2 + i % 7; c++) league.addClub(new Club("Rival" + c, "Brasil", "Oriental", 88, 400_000_000, "Arena", "santos.png"));
            FreeAgencyService market = new FreeAgencyService(league);
            Player player = new Player("Disputado" + i, "Brasil", Position.ST, null, 24, new TechnicalAttributes(82,82,82,82,82,60), 90, 10_000);
            market.addUndraftedFreeAgents(Collections.singletonList(player));
            long ask = market.getAskingSalary(player, club, 4);
            shown += market.estimateAcceptanceChance(player, club, ask, 4); talks++;
            require(market.submitOffer(club, player, ask, 4).isAccepted(), "Oferta pela pedida recusada");
            market.processPendingOffers(club, 1969);
            if (player.getCurrentClub() == club) { direct++; continue; }
            FreeAgencyService.Offer rival = market.findOffer(player);
            require(rival.getStatus() == FreeAgencyService.OfferStatus.COUNTER_OFFER && player.getCurrentClub() == null, "Rival levou o jogador sem aviso");
            require(rival.getReplyDays() == FreeAgencyService.REPLY_DAYS && rival.getCounterAnnualSalary() > ask
                && rival.getCounterAnnualSalary() <= ask * 13 / 10, "Contraproposta sem prazo ou absurda");
            if (i % 2 == 0) {
                require(market.estimateAcceptanceChance(player, club, rival.getCounterAnnualSalary(), 4) == 100, "Cobrir deveria ser certo");
                require(market.submitOffer(club, player, rival.getCounterAnnualSalary(), 4).isAccepted(), "Cobertura não enviada");
                market.processPendingOffers(club, 1969);
                require(player.getCurrentClub() == club && player.getContractEndYear() == 1973, "Cobriu a oferta e mesmo assim perdeu");
                covered++;
            } else if (rival.getRivalClub() != null) {
                for (int day = 0; day < FreeAgencyService.REPLY_DAYS; day++) {
                    require(player.getCurrentClub() == null, "Assinou com o rival antes do prazo");
                    market.processAiFreeAgentSignings(club, 1969);
                    require(player.getCurrentClub() == null, "Outro clube atravessou a conversa");
                    market.processPendingOffers(club, 1969);
                }
                require(player.getCurrentClub() == rival.getRivalClub(), "O prazo venceu sem consequência");
                lost++;
            }
        }
        System.out.println("Disputas: direto " + direct + ", cobertas " + covered + ", perdidas " + lost + ", chance mostrada " + shown / talks + "%");
        require(covered > 0 && lost > 0 && direct > 0, "Faltou variedade nas disputas");
        require(Math.abs(shown / (double) talks - direct * 100d / talks) <= 18, "Chance mostrada longe do resultado");
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
