package io.github.some_example_name.model;

import io.github.some_example_name.database.StaffDatabase;

/**
 * Comissão técnica das franquias da IA. Quando um contrato termina, o clube
 * renova ou contrata no mesmo mercado do usuário, conforme o próprio caixa.
 * Quem não pode pagar recebe o substituto básico de Club.replaceExpiredStaff.
 */
public final class AiStaffService {
    private static final int CANDIDATES_CONSIDERED = 5;
    /** Salário anual máximo por função: 4% do caixa. */
    private static final long CASH_PER_SALARY = 25L;
    /** Trocar de profissional só compensa com um ganho claro de qualidade. */
    private static final int MINIMUM_IMPROVEMENT = 4;

    private AiStaffService() { }

    public static void renewExpiredStaff(League league) {
        if (league == null) return;
        int year = league.getCurrentSeason();
        for (Club club : league.getClubs()) {
            if (club.isUserControlled()) continue;
            for (StaffRole role : StaffRole.values()) {
                StaffMember current = club.getStaffMember(role);
                if (current != null && !current.isExpired(year)) continue;
                StaffMember chosen = choose(league, club, role, current, year);
                if (chosen != null) club.hireStaff(chosen);
            }
        }
    }

    private static StaffMember choose(League league, Club club, StaffRole role, StaffMember current, int year) {
        long budget = club.getFinance().getBalance() / CASH_PER_SALARY;
        StaffMember best = null;
        for (StaffMember candidate : StaffDatabase.getOffseasonCandidates(
            role, year, league.getClubs(), club, CANDIDATES_CONSIDERED)) {
            if (candidate.getAnnualSalary() > budget) continue;
            if (best == null || candidate.getQuality() > best.getQuality()) best = candidate;
        }
        // Temporada ruim no fim do contrato custa o cargo do treinador.
        boolean dismissed = role == StaffRole.COACH && AiTacticalIdentityService.hadPoorSeason(league, club);
        boolean canRenew = current != null && !dismissed && current.getAnnualSalary() <= budget;
        if (canRenew && (best == null || best.getQuality() < current.getQuality() + MINIMUM_IMPROVEMENT)) {
            return new StaffMember(role, current.getName(), current.getQuality(), current.getAnnualSalary(),
                year + 2, current.getNationality(), current.getSpecialty());
        }
        return best;
    }
}
