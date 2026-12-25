package io.github.some_example_name;

import io.github.some_example_name.database.HistoricalStaff;
import io.github.some_example_name.database.StaffDatabase;
import io.github.some_example_name.model.*;
import java.util.*;

public final class StaffMarketRegressionTest {
    public static void main(String[] args) {
        testSalaryScale();
        testHistoricalStaff();
        League league = new League("WFL", 1990);
        for (int i = 0; i < 30; i++) league.addClub(new Club("Employer " + i, "Brasil", "Ocidental", 80,
            40_000_000, "Arena", "santos.png"));
        Club user = league.getClubs().get(0);
        require(StaffDatabase.getMarketSize() == 260 + HistoricalStaff.size(), "Market expansion missing");
        // Deliberately occupy 30 distinct candidates in every role, rather than relying on random replacements.
        Set<String> employed = new HashSet<>();
        for (Club club : league.getClubs()) for (StaffRole role : StaffRole.values()) {
            StaffMember hire = StaffDatabase.getOffseasonCandidates(role, 1990, league.getClubs(), club, 1).get(0);
            club.hireStaff(hire);
            require(employed.add(hire.getName()), "Duplicate employed identity");
        }
        for (int year : new int[]{1969, 1990, 2020}) for (StaffRole role : StaffRole.values()) {
            List<StaffMember> available = StaffDatabase.getOffseasonCandidates(role, year, league.getClubs(), user, 15);
            require(available.size() == 15, "Too few free candidates: " + role);
            Set<String> unique = new HashSet<>();
            for (StaffMember member : available) {
                require(unique.add(member.getName()) && !employed.contains(member.getName()), "Unavailable/duplicate candidate");
                require(member.getRole() == role, "Wrong role");
                require(member.getAnnualSalary() == StaffSalaryScale.annualSalary(role, member.getQuality()), "Market salary does not follow quality");
            }
            require(available.get(0).getName().equals(StaffDatabase.getOffseasonCandidates(role, year, league.getClubs(), user, 15).get(0).getName()), "Unstable refresh");
        }
        StaffMember candidate = StaffDatabase.getOffseasonCandidates(StaffRole.COACH, 1990, league.getClubs(), user, 15).get(0);
        StaffMember original = user.getStaffMember(StaffRole.COACH);
        long payroll = user.getFinance().getAnnualStaffPayroll();
        long balance = user.getFinance().getBalance();
        require(!StaffNegotiationService.submit(league, user, candidate, 2_000_000, 3).accepted, "In-season signing allowed");
        league.setCurrentStage("OFFSEASON");
        StaffNegotiationService.Result low = StaffNegotiationService.submit(league, user, candidate, 10_000, 4);
        require(!low.accepted && low.counterSalary > 10_000, "Missing counteroffer");
        require(user.getStaffMember(StaffRole.COACH) == original, "Rejected offer changed staff");
        require(!StaffNegotiationService.submit(league, user, candidate, -1, 3).accepted, "Negative salary accepted");
        require(!StaffNegotiationService.submit(league, user, candidate, Long.MAX_VALUE, 3).accepted, "Overflow salary accepted");
        require(!StaffNegotiationService.submit(league, user, candidate, 2_000_000, 6).accepted, "Invalid duration accepted");
        require(StaffNegotiationService.requestedSalary(candidate, 1990, 5) <= StaffNegotiationService.requestedSalary(candidate, 1990, 1), "Duration does not affect negotiation");
        require(StaffNegotiationService.submit(league, user, candidate, low.counterSalary, 4).accepted, "Counteroffer refused");
        StaffMember signed = user.getStaffMember(StaffRole.COACH);
        require(signed.getAnnualSalary() == low.counterSalary && signed.getContractEndYear() == 1994, "Negotiated terms lost");
        require(signed.getQuality() == candidate.getQuality() && signed.getSpecialty().equals(candidate.getSpecialty()), "Identity lost");
        long expected = payroll - original.getAnnualSalary() + low.counterSalary;
        require(user.getFinance().getAnnualStaffPayroll() == expected && user.getFinance().getStaffExpense() == expected / 12, "Real staff expenses incorrect");
        require(user.getFinance().getBalance() == balance, "Salary unexpectedly charged upfront");
        require(!StaffNegotiationService.submit(league, league.getClubs().get(1), candidate, 3_000_000, 3).accepted, "Stale candidate hired twice");
        require(StaffDatabase.getOffseasonCandidates(StaffRole.COACH, 1990, league.getClubs(), user, 100).stream().noneMatch(s -> s.getName().equals(signed.getName())), "Hired professional still on market");
        bargaining();
        System.out.println("Staff market: fictional and historical profiles, 15 available per role after 150 hires, negotiation/counteroffers, validation and actual expenses OK.");
    }
    /** A comissão também negocia: cede a cada oferta séria, dentro de um limite. */
    private static void bargaining() {
        League league = new League("WFL", 1990);
        Club club = new Club("Mesa", "Brasil", "Ocidental", 85, 40_000_000, "Arena", "santos.png");
        league.addClub(club); club.setUserControlled(true);
        league.setCurrentStage("OFFSEASON");
        int discounts = 0, talks = 0;
        for (StaffRole role : StaffRole.values()) for (StaffMember candidate : StaffDatabase.getOffseasonCandidates(role, 1990, league.getClubs(), club, 15)) {
            long requested = StaffNegotiationService.requestedSalary(candidate, 1990, 3), asking = requested;
            talks++;
            for (int round = 0; round < 10; round++) {
                long offer = round >= 6 ? asking : (requested * 85 / 100 + asking) / 2_000 * 1_000;
                int chance = StaffNegotiationService.acceptanceChance(league, club, candidate, offer, 3);
                StaffNegotiationService.Result result = StaffNegotiationService.submit(league, club, candidate, offer, 3);
                require(chance != 100 || result.accepted, "Pedida atendida e recusada");
                if (result.accepted) {
                    require(club.getStaffMember(role).getAnnualSalary() == offer, "Contrato fora do combinado");
                    if (offer < requested) discounts++;
                    break;
                }
                require(result.counterSalary <= asking && result.counterSalary > offer && round < 9, "Conversa sem avanço");
                asking = result.counterSalary;
            }
        }
        require(discounts > talks * 9 / 10, "Barganhar quase nunca compensa: " + discounts + " de " + talks);
    }
    /** Figuras reais só na época delas, com todos os níveis à venda e aposentadoria no fim. */
    private static void testHistoricalStaff() {
        List<Club> none = Collections.emptyList();
        for (int year = 1969; year <= 2036; year++) for (StaffRole role : StaffRole.values()) {
            Set<Float> levels = new HashSet<>();
            int historical = 0, elite = 0, cheap = 0;
            for (StaffMember member : StaffDatabase.getOffseasonCandidates(role, year, none, null, 20)) {
                HistoricalStaff.Figure figure = HistoricalStaff.find(member.getName());
                levels.add(member.getDisplayRating());
                if (member.getQuality() < 80) cheap++;
                if (figure == null) { require(member.getQuality() <= 91, "Fictício acima das lendas: " + member.getName()); continue; }
                historical++;
                if (member.getQuality() >= 88) elite++;
                require(figure.role == role && figure.isActive(year), figure.name + " fora da época em " + year);
                require(member.getContractEndYear() > year, "Contrato vazio: " + figure.name);
            }
            require(historical >= 5 && historical <= 8, role + " com " + historical + " históricos em " + year);
            require(levels.size() >= 4 && cheap >= 3, role + " sem variedade em " + year + ": " + levels);
        }
        HistoricalStaff.Figure ferguson = HistoricalStaff.find("Alex Ferguson");
        require(ferguson.qualityIn(1974) == 89 && ferguson.qualityIn(1979) == 99, "Estreante já chega no auge");

        Club ajax = new Club("Amsterdã Total", "Holanda", "Ocidental", 85, 40_000_000, "Arena", "ajax.png");
        StaffMember michels = ajax.getStaffMember(StaffRole.COACH);
        require("Rinus Michels".equals(michels.getName()) && "Futebol total".equals(michels.getSpecialty()) && "Holanda".equals(michels.getNationality()), "Comissão inicial sem a figura histórica");
        require(ajax.staffRenewalTerms(StaffRole.COACH, 1980) != null && ajax.staffRenewalTerms(StaffRole.COACH, 1992) == null, "Aposentadoria não respeitada");
        ajax.hireStaff(new StaffMember(StaffRole.COACH, "Alex Ferguson", 89, 1_000_000, 1977));
        require(ajax.staffRenewalTerms(StaffRole.COACH, 1977).getQuality() == 95, "Profissional não amadureceu na renovação");
    }

    private static void testSalaryScale() {
        for (StaffRole role : StaffRole.values()) {
            long previous = 0;
            for (int quality = 50; quality <= 100; quality++) {
                long salary = StaffSalaryScale.annualSalary(role, quality);
                require(salary >= previous && salary > 0 && salary % 10_000 == 0, "Invalid/non-monotonic salary curve");
                previous = salary;
            }
            require(StaffSalaryScale.annualSalary(role, 95) > StaffSalaryScale.annualSalary(role, 64) * 4, "Quality spread still too small");
            require(StaffSalaryScale.annualSalary(role, 100) - StaffSalaryScale.annualSalary(role, 95)
                > StaffSalaryScale.annualSalary(role, 60) - StaffSalaryScale.annualSalary(role, 55), "No elite premium");
            require(StaffSalaryScale.annualSalary(role, -1) == StaffSalaryScale.annualSalary(role, 50), "Lower quality boundary");
            require(StaffSalaryScale.annualSalary(role, 101) == StaffSalaryScale.annualSalary(role, 100), "Upper quality boundary");
            StaffMember interim = StaffDatabase.getAutomaticReplacement(role, "Santos Atlântico", 1990);
            require(interim.getAnnualSalary() == StaffSalaryScale.annualSalary(role, interim.getQuality()), "Replacement salary mismatch");
        }
        for (Club club : Arrays.asList(new Club(), new Club("Santos Atlântico", "Brasil", "Ocidental", 80,
            40_000_000, "Arena", "santos.png"))) {
            for (StaffRole role : StaffRole.values()) {
                StaffMember member = club.getStaffMember(role);
                require(member.getAnnualSalary() == StaffSalaryScale.annualSalary(role, member.getQuality()), "Initial salary mismatch");
            }
        }
        Club contracted = new Club();
        contracted.hireStaff(new StaffMember(StaffRole.COACH, "Contrato negociado", 95, 1_870_000, 1995));
        contracted.setStaffLevel(StaffRole.COACH, 4);
        require(contracted.getStaffMember(StaffRole.COACH).getAnnualSalary() == 1_870_000, "Signed salary changed with quality");
        System.out.println("Staff salary curve: quality, elite premium, role, initial staff, market and signed contract preservation OK.");
    }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
