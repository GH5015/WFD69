package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class ClubFinance implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    /** Parcela da bilheteria bruta que entra no caixa do clube mandante. */
    public static final double CLUB_GATE_REVENUE_SHARE = 0.45d;
    public static final long BASE_SALARY_CAP = 14_500_000L;
    public static final long LUXURY_TAX_OFFSET = 1_500_000L;
    public static final long HARD_CAP_OFFSET = 3_000_000L;
    public static final double LUXURY_TAX_RATE = 2.5d;
    private final Club club;
    private long balance = 48_250_000L;
    private int consecutiveNegativeSeasons;
    private int lastSolvencyReviewYear;

    public int getConsecutiveNegativeSeasons() { return consecutiveNegativeSeasons; }

    /** Uma avaliação por temporada; a sanção reinicia o ciclo de três anos. */
    public boolean closeSeasonSolvency(int year) {
        if (year <= lastSolvencyReviewYear) return false;
        if (lastSolvencyReviewYear != year - 1) consecutiveNegativeSeasons = 0;
        lastSolvencyReviewYear = year;
        consecutiveNegativeSeasons = balance < 0 ? consecutiveNegativeSeasons + 1 : 0;
        if (consecutiveNegativeSeasons < 3) return false;
        consecutiveNegativeSeasons = 0;
        return true;
    }

    // Acumulador de premiações conquistadas no ano esportivo
    private long seasonPrizeEarnings = 0;
    /** Prêmios do mês, já creditados no caixa no dia do jogo. */
    private long currentMonthPrizeEarnings;
    /** Fundo de Solidariedade da última temporada: negativo paga, positivo recebe. */
    private long lastSolidarityAdjustment;
    private long currentMonthTicketRevenue;
    private long previousMonthTicketRevenue;
    private long seasonTicketRevenue;
    private static final int HISTORY_MONTHS = 24;
    /** Nulo em saves anteriores ao histórico. */
    private ArrayList<MonthRecord> cashHistory;

    public ClubFinance(Club club) {
        this.club = club;
    }

    // --- REGRAS DE SALARY CAP DINÂMICO (WFL$) ---

    /**
     * Retorna a receita média estimada por clube na liga WFL.
     */
    public long getLeagueAverageRevenue() {
        return 100_000_000L; // Média base da WFL ($100M)
    }

    /**
     * Retorna o Multiplicador de Desempenho do clube (baseado na reputação e campanha).
     * Padrão = 1.0 (pode variar entre 0.95 e 1.10).
     */
    public double getPerformanceMultiplier() {
        // Exemplo: pequenas variações com base na reputação do clube
        double baseFactor = 0.95 + (club.getReputation() / 70.0) * 0.10;
        return Math.min(1.10, Math.max(0.95, baseFactor));
    }

    /**
     * CALCULA O SALARY CAP ANUAL PROPORCIONAL À RECEITA DA LIGA.
     * Travado para ficar firme em torno de WFL$ 45.000.000.
     */
    /** Teto-base igual para todas as franquias; qualidade do elenco não concede vantagem financeira. */
    public long getSalaryCap() {
        return BASE_SALARY_CAP;
    }

    // --- PREMIAÇÕES ESPORTIVAS (em WFL$) ---
    public static final long PRIZE_MATCH_WIN = 50_000L;
    public static final long PRIZE_PLAYOFFS_QUAL = 500_000L;
    public static final long PRIZE_FINAL_QUAL = 1_000_000L;
    public static final long PRIZE_CHAMPION = 3_000_000L;

    public void addPrizeMoney(long amount) {
        this.seasonPrizeEarnings += amount;
        this.currentMonthPrizeEarnings += amount;
        this.balance += amount;
    }

    public long getSeasonPrizeEarnings() { return seasonPrizeEarnings; }
    public void resetSeasonPrizes() {
        this.seasonPrizeEarnings = 0;
        this.currentMonthPrizeEarnings = 0;
    }

    public long getLastSolidarityAdjustment() { return lastSolidarityAdjustment; }

    void applySolidarityAdjustment(long amount) {
        lastSolidarityAdjustment = amount;
        balance += amount;
    }

    // --- RECEITAS MENSAIS (WFL$) ---
    public long getTicketRevenue() {
        return currentMonthTicketRevenue;
    }

    public long getPreviousMonthTicketRevenue() { return previousMonthTicketRevenue; }
    public long getSeasonTicketRevenue() { return seasonTicketRevenue; }

    /** Receita líquida do clube: 45% da arrecadação bruta da partida. */
    public void recordGateRevenue(long amount) {
        if (amount <= 0L) return;
        currentMonthTicketRevenue += amount;
        seasonTicketRevenue += amount;
    }

    public void resetSeasonTicketRevenue() {
        currentMonthTicketRevenue = 0L;
        previousMonthTicketRevenue = 0L;
        seasonTicketRevenue = 0L;
    }

    /**
     * Retorna a receita mensal de direitos de TV (em WFL$).
     * Cota de referência: WFL$ 500M anuais divididos por 20 clubes.
     * 70% dividido igualmente + 30% baseado na reputação do clube.
     */
    public long getTvRevenue() {
        int totalLeagueClubs = 20;
        long totalTvPoolMensal = 500_000_000L / 12; // ~WFL$ 41,7M/mês

        // Cota Igualitária (70%): ~WFL$ 1,46M/mês para cada clube
        long equalShare = (long) ((totalTvPoolMensal * 0.70) / totalLeagueClubs);

        // Cota de Mérito/Reputação (30%): Escala conforme o nível do clube
        double reputationFactor = club.getReputation() / 70.0;
        long meritShare = (long) (((totalTvPoolMensal * 0.30) / totalLeagueClubs) * reputationFactor);

        return equalShare + meritShare;
    }

    public long getShirtSalesRevenue() {
        double squadOverall = club.getOverall();
        return (long) (Math.pow(squadOverall, 2) * 222.22);
    }

    public long getPrizeMoneyRevenue() {
        return currentMonthPrizeEarnings;
    }

    public long getTotalMonthlyRevenue() {
        return getTicketRevenue() + getTvRevenue() + getShirtSalesRevenue() + getPrizeMoneyRevenue();
    }

    public long getTotalAnnualRevenue() {
        return seasonTicketRevenue + seasonPrizeEarnings
            + (getTvRevenue() + getShirtSalesRevenue()) * 12;
    }

    // --- DESPESAS (WFL$) ---
    public long getAnnualPayroll() {
        return club.getSquad().stream()
            .mapToLong(Player::getAnnualSalary)
            .sum();
    }

    public long getPlayerSalariesExpense() {
        return getAnnualPayroll() / 12;
    }

    public long getInfrastructureExpense() {
        return (long) (club.getReputation() * 12_000L);
    }

    public long getMedicalExpense() {
        return 420_000L;
    }

    public long getScoutingExpense() {
        return 250_000L;
    }

    /**
     * Estádios maiores custam mais. O multiplicador chega a 3x quando a
     * condição cai de 100% para 0%, representando reparos emergenciais.
     */
    public long getStadiumMaintenanceExpense() {
        long base = club.getStadiumCapacity() * 6L;
        double conditionMultiplier = 1d + (100 - club.getStadiumCondition()) / 50d;
        return Math.round(base * conditionMultiplier);
    }

    /** Folha anual real dos profissionais atualmente vinculados ao clube. */
    public long getAnnualStaffPayroll() {
        long annual = 0L;
        for (StaffRole role : StaffRole.values()) {
            StaffMember member = club.getStaffMember(role);
            if (member != null) annual += member.getAnnualSalary();
        }
        return annual;
    }

    public int getStaffMemberCount() {
        int count = 0;
        for (StaffRole role : StaffRole.values()) if (club.getStaffMember(role) != null) count++;
        return count;
    }

    public long getStaffExpense() { return getAnnualStaffPayroll() / 12L; }

    public long getTotalMonthlyExpenses() {
        return getPlayerSalariesExpense() + getInfrastructureExpense() + getMedicalExpense()
            + getScoutingExpense() + getStaffExpense() + getStadiumMaintenanceExpense()
            + getMonthlyLuxuryTaxExpense();
    }

    public long getMonthlyNetResult() {
        return getTotalMonthlyRevenue() - getTotalMonthlyExpenses();
    }

    // --- CONTROLE DE SALARY CAP ---
    public long getAvailableCapSpace() {
        return getSalaryCap() - getAnnualPayroll();
    }

    public long getLuxuryTaxThreshold() { return getSalaryCap() + LUXURY_TAX_OFFSET; }
    public long getHardCap() { return getSalaryCap() + HARD_CAP_OFFSET; }
    public long getAvailableHardCapSpace() { return getHardCap() - getAnnualPayroll(); }
    public boolean isWithinHardCap(long projectedPayroll) { return projectedPayroll <= getHardCap(); }

    public boolean canAffordSalary(long additionalAnnualSalary) {
        return isWithinHardCap(getAnnualPayroll() + additionalAnnualSalary);
    }

    /** Taxa anual pesada: 250% de tudo que exceder o limite de Luxury Tax. */
    public long getLuxuryTaxAmount(long projectedPayroll) {
        long taxable = Math.max(0L, projectedPayroll - getLuxuryTaxThreshold());
        return Math.round(taxable * LUXURY_TAX_RATE);
    }

    public long getAnnualLuxuryTax() { return getLuxuryTaxAmount(getAnnualPayroll()); }
    public long getMonthlyLuxuryTaxExpense() { return getAnnualLuxuryTax() / 12L; }

    public String getPayrollStatus(long projectedPayroll) {
        if (projectedPayroll > getHardCap()) return "HARD CAP EXCEDIDO";
        if (projectedPayroll > getLuxuryTaxThreshold()) return "LUXURY TAX";
        if (projectedPayroll > getSalaryCap()) return "ACIMA DO SOFT CAP";
        return "DENTRO DO SALARY CAP";
    }

    // --- SAÚDE FINANCEIRA ---
    public FinancialHealthState getHealthState() {
        long currentBalance = getBalance();
        long annualPayroll = getAnnualPayroll();
        long cap = getSalaryCap();
        long monthlyNet = getMonthlyNetResult();

        if (currentBalance < 0) {
            return FinancialHealthState.CRISIS;
        }

        long monthlyExpenses = getTotalMonthlyExpenses();
        if (currentBalance < monthlyExpenses || (monthlyNet < 0 && (currentBalance + (monthlyNet * 3)) < 0)) {
            return FinancialHealthState.CRITICAL;
        }

        double payrollUsage = (double) annualPayroll / cap;
        if (payrollUsage >= 0.90 || currentBalance < (monthlyExpenses * 3) || monthlyNet < 0) {
            return FinancialHealthState.WARNING;
        }

        return FinancialHealthState.HEALTHY;
    }

    // --- SALDO E CAIXA ---
    public long getBalance() { return balance; }
    public void setBalance(long balance) { this.balance = balance; }
    public void applyMonthlyBalance() { applyMonthlyBalance(null); }

    /** Fecha o mês que terminou na véspera de today e guarda o resultado no histórico. */
    public void applyMonthlyBalance(Date today) {
        club.autoMaintainStadiumPitch();
        long revenue = getTotalMonthlyRevenue(), expenses = getTotalMonthlyExpenses();
        // O prêmio aparece no resultado do mês, mas já entrou no caixa no dia do jogo.
        this.balance += getMonthlyNetResult() - currentMonthPrizeEarnings;
        currentMonthPrizeEarnings = 0L;
        previousMonthTicketRevenue = currentMonthTicketRevenue;
        currentMonthTicketRevenue = 0L;
        if (today != null) recordMonth(today, revenue, expenses);
    }

    private void recordMonth(Date today, long revenue, long expenses) {
        Calendar closed = Calendar.getInstance();
        closed.setTime(today);
        closed.add(Calendar.DAY_OF_MONTH, -1);
        int year = closed.get(Calendar.YEAR), month = closed.get(Calendar.MONTH);
        if (cashHistory == null) cashHistory = new ArrayList<>();
        if (!cashHistory.isEmpty()) {
            // O fechamento da temporada pode cair em um mês que já foi registrado.
            MonthRecord last = cashHistory.get(cashHistory.size() - 1);
            if (last.year == year && last.month == month) {
                cashHistory.remove(cashHistory.size() - 1);
                revenue += last.revenue;
                expenses += last.expenses;
            }
        }
        cashHistory.add(new MonthRecord(year, month, revenue, expenses, balance));
        while (cashHistory.size() > HISTORY_MONTHS) cashHistory.remove(0);
    }

    /** Meses fechados, do mais antigo para o mais recente; saves antigos começam vazios. */
    public List<MonthRecord> getCashHistory() {
        return cashHistory == null ? new ArrayList<>() : new ArrayList<>(cashHistory);
    }

    /** Resultado esperado de um mês comum: sem prêmios e com a melhor referência recente de bilheteria. */
    public long getProjectedMonthlyResult() {
        return Math.max(currentMonthTicketRevenue, previousMonthTicketRevenue)
            + getTvRevenue() + getShirtSalesRevenue() - getTotalMonthlyExpenses();
    }

    /** Um mês fechado; month segue Calendar.MONTH. */
    public static final class MonthRecord implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final int year, month;
        public final long revenue, expenses, balance;

        MonthRecord(int year, int month, long revenue, long expenses, long balance) {
            this.year = year;
            this.month = month;
            this.revenue = revenue;
            this.expenses = expenses;
            this.balance = balance;
        }
    }

    /** Débito único para investimentos do clube, sem permitir caixa negativo. */
    public boolean spend(long amount) {
        if (amount <= 0L || amount > balance) return false;
        balance -= amount;
        return true;
    }

    public long getClubValuation() {
        return EconomicPower.calculateClubValuation(club);
    }

    public String getFormattedEconomicPower() {
        return EconomicPower.getFormattedStars(club);
    }
}
