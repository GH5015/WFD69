package io.github.some_example_name.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Player implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    /** Moral padrão aplicada quando uma nova temporada começa. */
    public static final int DEFAULT_MORALE = 60;
    private static final int MORALE_EQUILIBRIUM = 55;
    /** Ficar no banco incomoda, mas sozinho não leva ninguém abaixo daqui. */
    static final int PLAYING_TIME_FLOOR = 30;
    private Map<String, PlayerNegotiation.Session> negotiationSessions = new java.util.HashMap<>();
    public PlayerNegotiation.Session negotiationSession(Club club, int year, String type) {
        if (negotiationSessions == null) negotiationSessions = new java.util.HashMap<>();
        String key = year + ":" + type + ":" + club.getName();
        return negotiationSessions.computeIfAbsent(key, unused -> PlayerNegotiation.open(id + ":" + club.getName()));
    }
    private int morale = DEFAULT_MORALE; // Moral inicial padrão (0 a 100)
    private SquadRole squadRole;
    private Deque<Integer> recentEligibleMinutes = new ArrayDeque<>();
    private List<MoraleEvent> moraleEvents = new ArrayList<>();
    private int moraleTrend;
    private int moraleMaintenanceWeeks;
    private PlayerRelationship relationship;
    /** Jogos do clube nesta temporada em que ele não pôde ou pôde atuar; zero em saves antigos. */
    private int seasonMissedMatches;
    private int seasonAvailableMatches;
    /** Temporadas completas no clube atual. */
    private int seasonsWithClub;

    public PlayerRelationship getRelationship() {
        if (relationship == null) relationship = new PlayerRelationship();
        return relationship;
    }

    public int getSeasonsWithClub() { return seasonsWithClub; }
    /** Carreiras anteriores ao capitão recuperam o tempo de casa pelo histórico. */
    public void restoreSeasonsWithClub(int seasons) { seasonsWithClub = Math.max(seasonsWithClub, seasons); }
    private String id;
    private String name;
    private String nationality;
    private Position primaryPosition;
    private Position secondaryPosition;
    /** Número de camisa no clube atual. Zero identifica saves antigos ainda não normalizados. */
    private int squadNumber;
    private int age;
    private double height = 1.80;
    private TechnicalAttributes technicalAttributes;
    private int overall;
    private int potential;
    private PlayerDevelopment development;
    double salary;
    private double negotiatedMonthlySalary = -1.0;

    // --- VÍNCULO DE CLUB E CONTRATO ---
    private Club currentClub;
    private int contractYears;
    private int contractEndYear;

    private int seasonGoals = 0, seasonAssists = 0, seasonYellowCards = 0, seasonRedCards = 0;
    private int seasonAppearances = 0;
    private int seasonMinutes = 0;
    private int seasonCleanSheets = 0;
    private double seasonRatingTotal = 0.0;
    private int seasonRatingMatches = 0;
    private List<Double> recentMatchRatings = new ArrayList<>();
    private int nextContractNegotiationYear = 0;
    private int tradeBlockedDays = 0;
    private int seasonStartingOverall = 0;
    private int seasonTrackingYear = -1;
    private int draftedYear = -1;

    // --- CAMPOS PARA CARTÕES NA PARTIDA EM ANDAMENTO ---
    private int matchYellowCards = 0;
    private int matchRedCards = 0;

    private int fatigue = 100;
    /** Acumula frações de desgaste durante a partida sem arredondar cada minuto. */
    private transient double inMatchFatigueRemainder = 0d;
    /** Preserva frações da recuperação diária para não favorecer arredondamentos sucessivos. */
    private double fatigueRecoveryRemainder = 0d;

    // Sistema de Suspensão e Lesão
    private int suspendedMatches = 0;
    /** Amarelos desde a última suspensão automática; zero em saves antigos. */
    private int accumulatedYellowCards = 0;
    public static final int YELLOWS_PER_SUSPENSION = 5;
    // Nome preservado para compatibilidade com carreiras salvas; a unidade agora é dia.
    private int injuredMatches = 0;
    private String injuryType = null;
    private boolean injuredInCurrentMatch = false;
    private int relapseRiskDays = 0;

    // --- SISTEMA DE MORAL ---
    public int getMorale() {
        int collective = currentClub != null ? currentClub.getSquadMoraleModifier() : 0;
        return clampMorale(getPersonalMorale() + collective);
    }

    public void setMorale(int morale) {
        int collective = currentClub != null ? currentClub.getSquadMoraleModifier() : 0;
        this.morale = clampMorale(morale - collective);
    }

    public void adjustMorale(int delta) {
        recordMoraleEvent(delta, "Ajuste de moral");
    }

    public int getPersonalMorale() {
        return clampMorale(morale);
    }

    public String getMoraleStatus() {
        int value = getMorale();
        if (value >= 80) return "MUITO BOA";
        if (value >= 60) return "BOA";
        if (value >= 40) return "NEUTRA";
        if (value >= 20) return "BAIXA";
        return "MUITO BAIXA";
    }

    public int getMoraleTrend() { return Integer.compare(moraleTrend, 0); }
    public String getMoraleTrendSymbol() { return moraleTrend > 0 ? "↑" : moraleTrend < 0 ? "↓" : "→"; }

    public SquadRole getSquadRole() {
        if (squadRole == null) squadRole = inferSquadRole();
        return squadRole;
    }

    public void setSquadRole(SquadRole role) {
        squadRole = role;
        clearUsageMemory();
    }

    public List<MoraleEvent> getRecentMoraleEvents() {
        ensureMoraleCollections();
        return Collections.unmodifiableList(new ArrayList<>(moraleEvents));
    }

    public void recordMoraleEvent(int delta, String reason) {
        if (delta == 0) return;
        ensureMoraleCollections();
        int before = getPersonalMorale();
        morale = clampMorale(before + delta);
        int applied = morale - before;
        if (applied == 0) return;
        moraleTrend = Math.max(-9, Math.min(9, moraleTrend + applied));
        moraleEvents.add(0, new MoraleEvent(applied, reason));
        while (moraleEvents.size() > 8) moraleEvents.remove(moraleEvents.size() - 1);
    }

    /** Atualização pós-jogo: desempenho e uso têm memória; indisponibilidade não gera reclamação. */
    public void recordMatchMorale(int minutes, boolean eligible, int resultType,
                                  int goals, int assists, double rating, boolean bigWin) {
        int safeMinutes = Math.max(0, Math.min(120, minutes));
        if (eligible || safeMinutes > 0) seasonAvailableMatches++; else seasonMissedMatches++;
        if (eligible) {
            ensureMoraleCollections();
            recentEligibleMinutes.addLast(safeMinutes);
            while (recentEligibleMinutes.size() > 5) recentEligibleMinutes.removeFirst();
            applyPlayingTimeSatisfaction();
        }
        if (safeMinutes <= 0) return;

        if (resultType > 0) recordMoraleEvent(bigWin ? 2 : 1, bigWin ? "Grande vitória" : "Vitória da equipe");
        else if (resultType < 0) recordMoraleEvent(-1, "Derrota da equipe");

        int performance = goals >= 3 ? 3 : Math.min(2, goals) + Math.min(1, assists);
        if (rating >= 8.0) performance = Math.max(performance, 2);
        else if (rating >= 7.3) performance = Math.max(performance, 1);
        else if (rating < 5.5) performance -= 2;
        else if (rating < 6.0) performance--;
        if (performance != 0) {
            recordMoraleEvent(Math.max(-2, Math.min(3, performance)),
                performance > 0 ? "Boa atuação individual" : "Atuação abaixo do esperado");
        }
    }

    /** Ficou fora de mais jogos por lesão, suspensão ou cansaço do que os que pôde disputar. */
    public boolean missedMostOfSeason() { return seasonMissedMatches > seasonAvailableMatches; }

    /** Executado semanalmente: eventos antigos perdem força e a moral converge lentamente a 55. */
    public void applyWeeklyMoraleMaintenance(int currentYear, int staffQuality) {
        moraleMaintenanceWeeks++;
        moraleTrend += Integer.compare(0, moraleTrend);
        if (moraleMaintenanceWeeks % 3 == 0) {
            int direction = Integer.compare(MORALE_EQUILIBRIUM, getPersonalMorale());
            if (direction != 0) recordMoraleEvent(direction, "Estabilização emocional");
        }
        if (moraleMaintenanceWeeks % 4 == 0 && currentClub != null
            && getRemainingContractYears(currentYear) <= 1 && canNegotiateContract(currentYear)) {
            recordMoraleEvent(-1, "Falta de avanço na renovação");
        }
        if (moraleMaintenanceWeeks % 8 == 0 && staffQuality >= 90 && getPersonalMorale() < 60) {
            recordMoraleEvent(1, "Bom ambiente criado pela comissão");
        }
    }

    public void recordSuccessfulRenewal() {
        recordMoraleEvent(6, "Renovação satisfatória");
    }

    public void recordLowContractOffer() {
        recordMoraleEvent(-3, "Oferta de renovação abaixo da expectativa");
    }

    private void applyPlayingTimeSatisfaction() {
        if (recentEligibleMinutes.size() < 3) return;
        int received = 0;
        for (Integer minutes : recentEligibleMinutes) received += minutes != null ? minutes : 0;
        int expected = getSquadRole().getExpectedMinutesPerMatch() * recentEligibleMinutes.size();
        double ratio = expected <= 0 ? 1d : received / (double) expected;
        int delta = ratio >= 1.05 ? 1 : ratio < .22 ? -3 : ratio < .45 ? -2 : ratio < .68 ? -1 : 0;
        if (getSquadRole() == SquadRole.PROSPECT && ratio >= .55) delta = Math.max(0, delta);
        SquadRole role = getSquadRole();
        if (role == SquadRole.DEPTH || role == SquadRole.RESERVE || role == SquadRole.PROSPECT) delta = Math.max(-1, delta);
        if (delta < 0) {
            if (getRelationship().consumePatience()) return;
            delta = Math.min(0, Math.max(delta, PLAYING_TIME_FLOOR - getPersonalMorale()));
        }
        if (delta != 0) recordMoraleEvent(delta,
            delta > 0 ? "Minutos acima da expectativa" : "Poucos minutos no período recente");
    }

    private SquadRole inferSquadRole() {
        if (currentClub == null || currentClub.getSquad() == null) return age <= 21 ? SquadRole.PROSPECT : SquadRole.ROTATION;
        List<Player> ranked = new ArrayList<>(currentClub.getSquad());
        ranked.sort((left, right) -> Integer.compare(right.getOverall(), left.getOverall()));
        int index = ranked.indexOf(this);
        // Só há uma vaga no gol: um segundo goleiro forte não espera jogar como titular.
        if (primaryPosition != null && primaryPosition.isGoalkeeper()) {
            for (int above = 0; above < index; above++) {
                Position other = ranked.get(above).primaryPosition;
                if (other != null && other.isGoalkeeper()) return age <= 21 ? SquadRole.PROSPECT : index < 20 ? SquadRole.RESERVE : SquadRole.DEPTH;
            }
        }
        if (age <= 21 && potential >= overall + 6 && index >= 6) return SquadRole.PROSPECT;
        if (index >= 0 && index < 3) return SquadRole.STAR;
        if (index >= 0 && index < 8) return SquadRole.IMPORTANT;
        if (index >= 0 && index < 14) return SquadRole.ROTATION;
        if (index >= 0 && index < 20) return SquadRole.RESERVE;
        return SquadRole.DEPTH;
    }

    private void ensureMoraleCollections() {
        if (recentEligibleMinutes == null) recentEligibleMinutes = new ArrayDeque<>();
        if (moraleEvents == null) moraleEvents = new ArrayList<>();
    }

    private void clearUsageMemory() {
        ensureMoraleCollections();
        recentEligibleMinutes.clear();
    }

    private static int clampMorale(int value) { return Math.max(0, Math.min(100, value)); }

    public static final class MoraleEvent implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private final int delta;
        private final String reason;
        private MoraleEvent(int delta, String reason) { this.delta = delta; this.reason = reason; }
        public int getDelta() { return delta; }
        public String getReason() { return reason; }
    }

    /**
     * Calcula o salário mensal desejado (WFL$ 1969).
     *
     * A remuneração combina valor de mercado, overall, idade e potencial.
     * Mantém uma parcela suavizada da curva exponencial anterior para que os
     * atletas de elite continuem valorizados, sem criar saltos irreais acima
     * de 90 de OVR.
     */
    public long getMonthlySalary() {
        if (this.negotiatedMonthlySalary >= 0.0) {
            return Math.max(
                1L,
                Math.round(this.negotiatedMonthlySalary)
            );
        }

        return calculateMarketMonthlySalary(true);
    }

    /** Valor para novas propostas, em preços da época; o salário do contrato vigente não muda. */
    public long getMarketAnnualSalary() {
        return LeagueEconomy.scale(calculateMarketMonthlySalary(false)) * 12L;
    }

    private long calculateMarketMonthlySalary(boolean includeContractReference) {
        int marketValue =
            TradeValueCalculator.calculateTradeValue(
                this
            );

        int potentialGap =
            Math.max(
                0,
                this.potential -
                    this.overall
            );

        double overallComponent =
            calculateOverallSalaryBase();

        double ageComponent =
            calculateAgeSalaryAdjustment();

        /* Mercado e potencial refinam a proposta, sem superar OVR e idade. */
        double marketComponent =
            marketValue * 25.0;

        double potentialComponent =
            Math.min(
                3_000.0,
                potentialGap * 150.0
            );

        /* Curva anterior preservada apenas como pequena referência histórica. */
        double legacyComponent =
            6_000.0 *
                Math.exp(
                    0.04 *
                        (this.overall - 60)
                );

        double recalibratedSalary =
            overallComponent +
                ageComponent +
                marketComponent +
                potentialComponent +
                (legacyComponent * 0.02);

        /*
         * Contratos existentes continuam relevantes, mas não perpetuam a
         * discrepância antiga de salários entre atletas semelhantes.
         */
        if (
            includeContractReference && this.salary > 0
        ) {

            double contractWeight =
                this.overall >= 90
                    ? 0.005
                    : 0.03;

            recalibratedSalary =
                (recalibratedSalary *
                    (1.0 - contractWeight)) +
                    (this.salary *
                        contractWeight);
        }

        return Math.max(
            8_000L,
            Math.round(
                recalibratedSalary / 100.0
            ) * 100L
        );
    }

    private double calculateOverallSalaryBase() {

        if (
            this.overall <= 60
        ) {

            return 15_000.0 +
                (Math.max(
                    40,
                    this.overall
                ) - 40) *
                    700.0;
        }

        if (
            this.overall <= 75
        ) {

            return 29_000.0 +
                ((this.overall - 60) *
                    800.0);
        }

        if (this.overall <= 82) {
            return 41_000.0 +
                ((this.overall - 75) * 1_400.0);
        }

        if (this.overall <= 89) {
            /* Faixa de estrela: cada ponto de OVR passa a ter peso bem maior. */
            return 50_800.0 +
                ((this.overall - 82) * 2_400.0);
        }

        /* Elite continua cara, sem criar um salto desproporcional acima de 90. */
        return 67_600.0 +
            ((this.overall - 89) * 850.0);
    }

    private double calculateAgeSalaryAdjustment() {

        if (
            this.age <= 20
        ) {

            return 8_000.0;
        }

        if (
            this.age <= 23
        ) {

            return 4_500.0;
        }

        if (
            this.age <= 27
        ) {

            return 1_500.0;
        }

        if (
            this.age <= 30
        ) {

            return 0.0;
        }

        if (
            this.age <= 33
        ) {

            return -4_500.0;
        }

        if (
            this.age <= 34
        ) {

            return -8_500.0;
        }

        return -12_000.0;
    }

    /**
     * Retorna o Salário Anual do jogador.
     */
    public long getAnnualSalary() {
        return getMonthlySalary() * 12L;
    }

    public double getHeight() {
        return height;
    }

    public void setHeight(double height) {
        this.height = height;
    }

    public Player(String name, String nationality, Position primaryPosition, Position secondaryPosition, int age,
                  TechnicalAttributes technicalAttributes, int potential, double salary) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.nationality = nationality;
        this.primaryPosition = primaryPosition;
        this.secondaryPosition = secondaryPosition;
        this.age = age;
        this.technicalAttributes = technicalAttributes != null ? technicalAttributes : new TechnicalAttributes();
        this.potential = potential;
        this.development = new PlayerDevelopment(
            potential,
            selectDevelopmentCurve(name)
        );
        this.salary = salary;
        calculateOverall();
        development.initialize(this.technicalAttributes, this.overall);
        this.seasonStartingOverall = this.overall;
    }

    private DevelopmentCurve selectDevelopmentCurve(String playerName) {
        DevelopmentCurve[] curves = DevelopmentCurve.values();
        int index = Math.abs((playerName != null ? playerName : "").hashCode()) % curves.length;
        return curves[index];
    }

    // --- LÓGICA DE GERENCIAMENTO DE CONTRATO E TRANSFERÊNCIA ---

    /**
     * Transfere o jogador para um novo clube mantendo os termos do contrato ativos.
     */
    public void transferTo(Club newClub) {
        if (this.currentClub != null) {
            this.currentClub.getSquad().remove(this);
        }
        if (newClub != this.currentClub) {
            relationship = null;
            seasonsWithClub = 0;
        }
        this.currentClub = newClub;
        this.squadRole = null;
        clearUsageMemory();
        if (newClub != null && !newClub.getSquad().contains(this)) {
            newClub.getSquad().add(this);
            newClub.ensureSquadNumbers();
        }
    }

    public boolean isFreeAgent(int currentYear) {
        return currentClub == null || contractEndYear <= currentYear;
    }

    /**
     * O ano final representa a primeira temporada sem vínculo. Portanto, um
     * contrato 1969–1970 ainda é válido durante 1969, mas deve ser encerrado
     * assim que começa a Off Season que antecede a temporada de 1970.
     */
    public boolean isContractExpiringAtSeasonEnd(int currentSeason) {
        return currentClub != null && contractEndYear <= currentSeason + 1;
    }

    public int getRemainingContractYears(int currentYear) {
        return Math.max(0, contractEndYear - currentYear);
    }

    public void calculateOverall() {
        this.overall = calculateOverallForPosition(this.primaryPosition);
    }

    public int calculateOverallForPosition(Position targetPos) {
        if (targetPos == null || technicalAttributes == null) {
            return this.overall;
        }

        int atk = technicalAttributes.getAtaque();
        int pas = technicalAttributes.getPasse();
        int def = technicalAttributes.getDefesa();
        int fis = technicalAttributes.getFisico();
        int dri = technicalAttributes.getDrible();
        int gk  = technicalAttributes.getGoleiro();

        switch (targetPos) {
            case GK:
                return (int) Math.round(gk * 0.76 + fis * 0.12 + pas * 0.12);

            case CB:
            case SW:
                return (int) Math.round(def * 0.45 + fis * 0.30 + pas * 0.15 + atk * 0.05 + dri * 0.05);

            case LB:
            case RB:
                return (int) Math.round(def * 0.30 + pas * 0.25 + fis * 0.25 + atk * 0.10 + dri * 0.10);

            case LWB:
            case RWB:
                return (int) Math.round(pas * 0.25 + atk * 0.20 + def * 0.20 + fis * 0.20 + dri * 0.15);

            case CDM:
                return (int) Math.round(pas * 0.30 + def * 0.30 + fis * 0.25 + dri * 0.10 + atk * 0.05);

            case CM:
                return (int) Math.round(pas * 0.35 + atk * 0.20 + def * 0.15 + fis * 0.15 + dri * 0.15);

            case CAM:
                return (int) Math.round(pas * 0.30 + atk * 0.25 + dri * 0.25 + fis * 0.10 + def * 0.10);

            case LM:
            case RM:
                return (int) Math.round(pas * 0.25 + dri * 0.25 + atk * 0.20 + fis * 0.20 + def * 0.10);

            case LW:
            case RW:
                return (int) Math.round(atk * 0.30 + dri * 0.30 + fis * 0.20 + pas * 0.15 + def * 0.05);

            case CF:
                return (int) Math.round(atk * 0.35 + dri * 0.20 + pas * 0.20 + fis * 0.15 + def * 0.10);

            case ST:
                return (int) Math.round(atk * 0.45 + fis * 0.25 + pas * 0.15 + dri * 0.10 + def * 0.05);

            default:
                return (atk + pas + def + fis + dri) / 5;
        }
    }

    public int getEffectiveOverallForPosition(Position targetPos) {
        if (targetPos == null || this.primaryPosition == null) {
            return this.overall;
        }

        boolean targetIsGK = targetPos.isGoalkeeper();
        boolean playerIsGK = this.primaryPosition.isGoalkeeper();

        int base;

        if (playerIsGK != targetIsGK) {
            base = Math.max(15, (int) (this.overall * 0.25f));
        } else if (this.primaryPosition == targetPos) {
            base = this.overall;
        } else {
            int calculatedForPosition = calculateOverallForPosition(targetPos);
            int familiarity = getPositionFamiliarity(targetPos);

            if (familiarity == 3) {
                // Posição secundária: praticamente a mesma capacidade da principal.
                base = Math.max(
                    this.overall - 2,
                    (int) Math.round(calculatedForPosition * 0.98)
                );
            } else if (familiarity == 2) {
                // Funções naturalmente intercambiáveis (ex.: LB/LWB, CM/CDM, CF/ST).
                base = Math.max(
                    this.overall - 4,
                    (int) Math.round(calculatedForPosition * 0.96)
                );
            } else if (familiarity == 1) {
                // Mesma faixa/setor do campo, mas exige alguma adaptação.
                base = Math.max(
                    this.overall - 7,
                    (int) Math.round(calculatedForPosition * 0.92)
                );
            } else {
                // Mudanças realmente incompatíveis continuam tendo penalidade relevante.
                base = (int) Math.round(calculatedForPosition * 0.85);
            }
        }

        if (fatigue >= 60) {
            return base;
        }

        double penalty = ((60 - fatigue) / 60.0) * 0.20;
        return (int) Math.round(base * (1.0 - penalty));
    }

    /**
     * Mede a familiaridade com uma posição sem gravar estado novo no jogador,
     * mantendo compatibilidade com partidas salvas antigas.
     *
     * @return 3 para a secundária, 2 para posição vizinha, 1 para o mesmo setor
     *         e 0 para uma mudança incompatível.
     */
    private int getPositionFamiliarity(Position targetPos) {
        if (secondaryPosition == targetPos) {
            return 3;
        }

        if (isNaturalAlternative(primaryPosition, targetPos)
            || isNaturalAlternative(secondaryPosition, targetPos)) {
            return 2;
        }

        if (isRelatedPosition(primaryPosition, targetPos)
            || isRelatedPosition(secondaryPosition, targetPos)) {
            return 1;
        }

        return 0;
    }

    private static boolean isNaturalAlternative(Position first, Position second) {
        if (first == null || second == null) return false;

        return isPair(first, second, Position.CB, Position.SW)
            || isPair(first, second, Position.LB, Position.LWB)
            || isPair(first, second, Position.RB, Position.RWB)
            || isPair(first, second, Position.LB, Position.RB)
            || isPair(first, second, Position.LWB, Position.RWB)
            || isPair(first, second, Position.CDM, Position.CM)
            || isPair(first, second, Position.CM, Position.CAM)
            || isPair(first, second, Position.LM, Position.LW)
            || isPair(first, second, Position.RM, Position.RW)
            || isPair(first, second, Position.LM, Position.RM)
            || isPair(first, second, Position.LW, Position.RW)
            || isPair(first, second, Position.CF, Position.ST);
    }

    private static boolean isRelatedPosition(Position first, Position second) {
        if (first == null || second == null || first.isGoalkeeper() || second.isGoalkeeper()) {
            return false;
        }

        return bothIn(first, second, Position.CB, Position.SW, Position.LB, Position.RB,
                Position.LWB, Position.RWB, Position.CDM)
            || bothIn(first, second, Position.CDM, Position.CM, Position.CAM, Position.LM, Position.RM)
            || bothIn(first, second, Position.LB, Position.LWB, Position.LM, Position.LW)
            || bothIn(first, second, Position.RB, Position.RWB, Position.RM, Position.RW)
            || bothIn(first, second, Position.CAM, Position.LM, Position.RM, Position.LW,
                Position.RW, Position.CF, Position.ST);
    }

    private static boolean isPair(Position first, Position second, Position a, Position b) {
        return (first == a && second == b) || (first == b && second == a);
    }

    private static boolean bothIn(Position first, Position second, Position... group) {
        boolean containsFirst = false;
        boolean containsSecond = false;
        for (Position position : group) {
            if (position == first) containsFirst = true;
            if (position == second) containsSecond = true;
        }
        return containsFirst && containsSecond;
    }

    public int getPositionWeight() {
        if (primaryPosition.isGoalkeeper()) return 1;
        if (primaryPosition.name().matches("CB|RB|LB|RWB|LWB")) return 2;
        if (primaryPosition.name().matches("CDM|CM|CAM|RM|LM")) return 3;
        return 4;
    }

    public void applyMatchFatigue() {
        applyMatchFatigue(1d);
    }

    public void applyMatchFatigue(double multiplier) {
        int loss = 25 + (int) (Math.random() * 20);
        if (primaryPosition.isGoalkeeper()) loss = 10;
        loss = Math.max(1, (int) Math.round(loss * Math.max(0.15d, multiplier)));
        this.fatigue = Math.max(0, this.fatigue - loss);
        this.fatigueRecoveryRemainder = 0d;
    }

    /**
     * Aplica o desgaste minuto a minuto. A reserva decimal mantém a perda
     * gradual visível sem transformar cada fração de ponto em um ponto inteiro.
     */
    public void applyInMatchFatigue(double amount) {
        if (amount <= 0d || fatigue <= 0) return;
        inMatchFatigueRemainder += amount;
        int wholePoints = (int) Math.floor(inMatchFatigueRemainder);
        if (wholePoints <= 0) return;
        fatigue = Math.max(0, fatigue - wholePoints);
        inMatchFatigueRemainder -= wholePoints;
        fatigueRecoveryRemainder = 0d;
    }

    public void resetInMatchFatigueAccumulator() {
        inMatchFatigueRemainder = 0d;
    }

    public void recover(int days) {
        recover(days, 1d);
    }

    public void recover(int days, double multiplier) {
        if (days <= 0 || fatigue >= 100) return;

        double safeMultiplier = Math.max(0.75d, Math.min(1.25d, multiplier));
        for (int day = 0; day < days && fatigue < 100; day++) {
            double recovery = dailyFatigueRecoveryRate() * safeMultiplier + fatigueRecoveryRemainder;
            int recoveredPoints = (int) Math.floor(recovery);
            fatigueRecoveryRemainder = recovery - recoveredPoints;
            fatigue = Math.min(100, fatigue + recoveredPoints);
        }

        if (fatigue >= 100) {
            fatigueRecoveryRemainder = 0d;
        }
    }

    /**
     * A recuperação é rápida logo após um desgaste severo e desacelera perto
     * da condição ideal. Assim, dois ou três dias aliviam o cansaço sem apagar
     * por completo o efeito da partida anterior.
     */
    private double dailyFatigueRecoveryRate() {
        if (fatigue < 60) return 5.25d;
        if (fatigue < 75) return 4.75d;
        if (fatigue < 88) return 4.00d;
        if (fatigue < 96) return 2.75d;
        return 1.50d;
    }

    public void addGoal() { this.seasonGoals++; }
    public void addAssist() { this.seasonAssists++; }
    public void addSeasonAppearance() { this.seasonAppearances++; }
    public void addSeasonMinutes(int minutes) {
        this.seasonMinutes += Math.max(0, Math.min(120, minutes));
    }
    public void addCleanSheet() { this.seasonCleanSheets++; }
    public void addSeasonRating(double rating) {
        double safeRating = Math.max(1.0, Math.min(10.0, rating));
        this.seasonRatingTotal += safeRating;
        this.seasonRatingMatches++;
        if (recentMatchRatings == null) recentMatchRatings = new ArrayList<>();
        recentMatchRatings.add(0, safeRating);
        while (recentMatchRatings.size() > 5) recentMatchRatings.remove(recentMatchRatings.size() - 1);
    }

    // --- MÉTODOS DE CARTÕES E SUSPENSÃO ---
    public int getYellowCards() { return matchYellowCards; }
    public int getRedCards() { return matchRedCards; }

    public void addYellowCard() {
        this.matchYellowCards++;
        this.seasonYellowCards++;

        if (this.matchYellowCards == 2) {
            addRedCard();
        }
    }

    public void addRedCard() {
        if (this.matchRedCards == 0) {
            this.matchRedCards = 1;
            this.seasonRedCards++;
        }
        suspend(1);
    }

    public void resetMatchStats() {
        this.matchYellowCards = 0;
        this.matchRedCards = 0;
        this.injuredInCurrentMatch = false;
    }

    // Sistema de Suspensão
    public void suspend(int matches) { this.suspendedMatches = Math.max(this.suspendedMatches, matches); }
    public void decreaseSuspension() { this.suspendedMatches = Math.max(0, this.suspendedMatches - 1); }
    /**
     * Conta o amarelo da partida encerrada. Quem foi expulso já cumpre pelo
     * vermelho e não acumula.
     * @return true quando o jogador acabou de ser suspenso por acúmulo
     */
    public boolean registerYellowAccumulation() {
        if (matchRedCards > 0 || matchYellowCards == 0) return false;
        accumulatedYellowCards++;
        if (accumulatedYellowCards < YELLOWS_PER_SUSPENSION) return false;
        accumulatedYellowCards = 0;
        suspend(1);
        return true;
    }
    public int getAccumulatedYellowCards() { return accumulatedYellowCards; }
    public boolean isSuspended() { return suspendedMatches > 0; }
    public int getSuspendedMatches() { return suspendedMatches; }

    // --- SISTEMA DE LESÃO (prazo sempre calculado em dias) ---
    public void injureForDays(int days, String type) {
        this.injuredMatches = Math.max(0, days);
        this.injuryType = type;
        this.injuredInCurrentMatch = this.injuredMatches > 0;
        if (this.injuredMatches > 0) this.relapseRiskDays = 0;
    }

    public void setInjuryDays(int days) {
        injureForDays(days, "Muscular");
    }

    public int getInjuryDaysRemaining() {
        return injuredMatches;
    }

    public void recoverFromInjury(int days) {
        if (days <= 0 || injuredMatches <= 0) return;
        int previous = this.injuredMatches;
        this.injuredMatches = Math.max(0, this.injuredMatches - days);
        if (previous > 0 && this.injuredMatches == 0) {
            this.injuryType = null;
            this.relapseRiskDays = 14;
        }
    }

    public void advanceRelapseWindowDay() { if (!isInjured() && relapseRiskDays > 0) relapseRiskDays--; }
    public int getRelapseRiskDays() { return relapseRiskDays; }

    public void advanceInjuryRecoveryDay() {
        recoverFromInjury(1);
    }

    public boolean isInjured() { return injuredMatches > 0; }
    public boolean wasInjuredInCurrentMatch() { return injuredInCurrentMatch; }
    public int getInjuredDays() { return injuredMatches; }
    public String getInjuryType() { return injuryType; }
    public boolean canPlay() { return !isSuspended() && !isInjured(); }

    /** Abaixo disto a comissão recomenda descanso, e ele aceita ficar fora. */
    public static final int TIRED_CONDITION = 65;
    public boolean isTired() { return fatigue < TIRED_CONDITION; }

    /** @deprecated Use injureForDays(int, String). */
    @Deprecated public void injure(int days, String type) { injureForDays(days, type); }
    /** @deprecated Use setInjuryDays(int). */
    @Deprecated public void setInjuryDuration(int days) { setInjuryDays(days); }
    /** @deprecated Use getInjuryDaysRemaining(). */
    @Deprecated public int getInjuryDuration() { return getInjuryDaysRemaining(); }
    /** @deprecated Use advanceInjuryRecoveryDay(). */
    @Deprecated public void decreaseInjury() { advanceInjuryRecoveryDay(); }
    /** @deprecated Use getInjuredDays(). */
    @Deprecated public int getInjuredMatches() { return getInjuredDays(); }

    // Getters & Setters
    public Club getCurrentClub() { return currentClub; }
    public void setCurrentClub(Club currentClub) { this.currentClub = currentClub; }
    public int getContractYears() { return contractYears; }
    public void setContractYears(int contractYears) { this.contractYears = contractYears; }
    public int getContractEndYear() { return contractEndYear; }
    public void setContractEndYear(int contractEndYear) { this.contractEndYear = contractEndYear; }
    public int getNextContractNegotiationYear() { return nextContractNegotiationYear; }
    public void setNextContractNegotiationYear(int year) { this.nextContractNegotiationYear = year; }
    public boolean canNegotiateContract(int currentYear) { return currentYear >= nextContractNegotiationYear; }

    /** Nenhum vínculo passa de cinco temporadas, somando o que resta do contrato atual. */
    public static final int MAX_CONTRACT_YEARS = 5;

    public void renewContract(long annualSalary, int years, int currentYear) {
        renewContract(annualSalary, years, currentYear, currentYear);
    }

    /** @param contractSeason primeira temporada que ainda será disputada, ver {@link League#getContractSeason()} */
    public void renewContract(long annualSalary, int years, int currentYear, int contractSeason) {
        int safeYears = Math.max(1, Math.min(MAX_CONTRACT_YEARS, years));
        int previousEndYear = Math.max(currentYear, this.contractEndYear);
        applyContractTerms(annualSalary, Math.min(previousEndYear + safeYears, contractSeason + MAX_CONTRACT_YEARS), currentYear);
    }

    /** Quantos anos uma renovação ainda pode acrescentar. */
    public int getMaxExtensionYears(int contractSeason) {
        return Math.max(0, MAX_CONTRACT_YEARS - getRemainingContractYears(contractSeason));
    }

    /** Saves antigos podiam somar até sete anos. */
    void capContract(int contractSeason) {
        if (contractEndYear <= contractSeason + MAX_CONTRACT_YEARS) return;
        contractEndYear = contractSeason + MAX_CONTRACT_YEARS;
        contractYears = Math.min(contractYears, MAX_CONTRACT_YEARS);
        nextContractNegotiationYear = Math.min(nextContractNegotiationYear, contractEndYear - 2);
    }

    /** Novo vínculo: usado por Draft e Free Agency, sem carregar duração anterior. */
    public void signContract(long annualSalary, int years, int currentYear) {
        int safeYears = Math.max(1, Math.min(MAX_CONTRACT_YEARS, years));
        applyContractTerms(annualSalary, currentYear + safeYears, currentYear);
    }

    private void applyContractTerms(long annualSalary, int endYear, int currentYear) {
        this.salary = Math.max(0L, annualSalary) / 12.0;
        this.negotiatedMonthlySalary = this.salary;
        this.contractEndYear = Math.max(currentYear + 1, endYear);
        this.contractYears = Math.max(1, this.contractEndYear - currentYear);
        this.nextContractNegotiationYear = Math.max(currentYear + 1, this.contractEndYear - 2);
        this.tradeBlockedDays = 30;
    }
    /** Depois de um ano sem clube, o salário antigo deixa de puxar a pedida para cima. */
    void forgetOldSalary() {
        long market = getMarketAnnualSalary();
        if (getAnnualSalary() <= market) return;
        this.salary = market / 12.0;
        this.negotiatedMonthlySalary = this.salary;
    }
    public int getTradeBlockedDays() { return tradeBlockedDays; }
    public void setTradeBlockedDays(int days) { tradeBlockedDays = Math.max(0, days); }
    public void advanceTradeEligibilityDay() { if (tradeBlockedDays > 0) tradeBlockedDays--; }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getNationality() { return nationality; }
    public Position getPrimaryPosition() { return primaryPosition; }
    public Position getSecondaryPosition() { return secondaryPosition; }
    public int getSquadNumber() { return squadNumber; }
    public void setSquadNumber(int squadNumber) {
        this.squadNumber = squadNumber >= 1 && squadNumber <= 99
            ? squadNumber
            : 0;
    }
    public int getOverall() { return overall; }
    public int getEffectiveOverall() { return getEffectiveOverallForPosition(primaryPosition); }
    public int getPotential() {
        return development != null
            ? development.getPerceivedPotential()
            : potential;
    }
    public int getTruePotential() {
        return development != null
            ? development.getTruePotential()
            : potential;
    }

    /**
     * Recalibra o teto de um prospecto recém-criado para a curva global do Draft.
     * O progresso é reinicializado porque este método é usado antes de o jogador
     * entrar em um clube ou iniciar seu desenvolvimento profissional.
     */
    public void rebalanceDraftPotential(int newPotential) {
        int safePotential = Math.max(40, Math.min(99, newPotential));
        this.potential = safePotential;
        this.development = new PlayerDevelopment(
            safePotential,
            selectDevelopmentCurve(name)
        );
        this.development.initialize(this.technicalAttributes, this.overall);
    }
    public PlayerDevelopment getDevelopment() { return development; }
    public DevelopmentFocus getDevelopmentFocus() { return development.getFocus(); }
    public void setDevelopmentFocus(DevelopmentFocus focus) { development.setFocus(focus); }
    public DevelopmentCurve getDevelopmentCurve() { return development.getCurve(); }
    public int getDevelopmentPercent() { return development.getDevelopmentPercent(overall); }
    public java.util.List<Integer> getOverallDevelopmentHistory() { return development.getWeeklyOverallHistory(); }
    public java.util.Map<Integer, Integer> getYearlyDevelopmentHistory() { return development.getYearlyOverallHistory(); }
    public int getLastAttackDevelopment() { return development.getLastAttackChange(); }
    public int getLastPassingDevelopment() { return development.getLastPassingChange(); }
    public int getLastDefenseDevelopment() { return development.getLastDefenseChange(); }
    public int getLastPhysicalDevelopment() { return development.getLastPhysicalChange(); }
    public int getLastDribblingDevelopment() { return development.getLastDribblingChange(); }
    public void applyDevelopmentGrowth(double attack, double passing, double defense, double physical, double dribbling, double goalkeeper) {
        development.applyAttributeGrowth(technicalAttributes, attack, passing, defense, physical, dribbling, goalkeeper);
        calculateOverall();
        development.recordWeeklyOverall(overall);
    }
    public void recordDevelopmentYear(int year) { development.recordYearOverall(year, overall); }
    public double getSalary() { return salary; }
    public void setSalary(double salary) {
        this.salary = salary;
        this.negotiatedMonthlySalary = -1.0;
    }
    public int getFatigue() { return fatigue; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public int getSeasonGoals() { return seasonGoals; }
    public int getSeasonAssists() { return seasonAssists; }
    public int getSeasonAppearances() { return seasonAppearances; }
    public int getSeasonMinutes() { return seasonMinutes; }
    public int getSeasonStartingOverall() {
        return seasonStartingOverall > 0 ? seasonStartingOverall : overall;
    }
    public int getSeasonOverallGrowth() {
        return overall - getSeasonStartingOverall();
    }
    public int getDraftedYear() { return draftedYear; }
    public void setDraftedYear(int draftedYear) { this.draftedYear = draftedYear; }
    public boolean wasDraftedWithin(int currentSeason, int seasons) {
        return draftedYear > 0 && draftedYear >= currentSeason - Math.max(0, seasons - 1);
    }
    public void beginSeasonTracking(int season) {
        if (seasonTrackingYear == season) return;
        seasonTrackingYear = season;
        seasonStartingOverall = overall;
    }
    public int getSeasonCleanSheets() { return seasonCleanSheets; }
    public int getSeasonRatingMatches() { return seasonRatingMatches; }
    public List<Double> getRecentMatchRatings() {
        if (recentMatchRatings == null) recentMatchRatings = new ArrayList<>();
        return Collections.unmodifiableList(new ArrayList<>(recentMatchRatings));
    }
    /** Razão entre minutos recebidos e esperados nos últimos jogos elegíveis. */
    public double getPlayingTimeSatisfactionRatio() {
        ensureMoraleCollections();
        if (recentEligibleMinutes.size() < 3) return Double.NaN;
        int received = 0;
        for (Integer minutes : recentEligibleMinutes) received += minutes == null ? 0 : minutes;
        int expected = getSquadRole().getExpectedMinutesPerMatch() * recentEligibleMinutes.size();
        return expected <= 0 ? 1d : received / (double) expected;
    }
    /** Minutos por jogo nas últimas partidas em que esteve disponível, ou NaN com menos de três. */
    double getRecentAverageMinutes() {
        ensureMoraleCollections();
        if (recentEligibleMinutes.size() < 3) return Double.NaN;
        double received = 0d;
        for (Integer minutes : recentEligibleMinutes) received += minutes == null ? 0 : minutes;
        return received / recentEligibleMinutes.size();
    }
    public double getSeasonAverageRating() {
        return seasonRatingMatches == 0 ? 0.0 : seasonRatingTotal / seasonRatingMatches;
    }
    public int getSeasonYellowCards() { return seasonYellowCards; }
    public int getSeasonRedCards() { return seasonRedCards; }
    public TechnicalAttributes getTechnicalAttributes() { return technicalAttributes; }
    public void setTechnicalAttributes(TechnicalAttributes technicalAttributes) {
        this.technicalAttributes = technicalAttributes;
        calculateOverall();
    }
    public void resetSeasonStats() {
        this.seasonGoals = 0;
        this.seasonAssists = 0;
        this.seasonAppearances = 0;
        this.seasonMinutes = 0;
        this.seasonCleanSheets = 0;
        this.seasonRatingTotal = 0.0;
        this.seasonRatingMatches = 0;
        if (recentMatchRatings == null) recentMatchRatings = new ArrayList<>();
        recentMatchRatings.clear();
        this.seasonYellowCards = 0;
        this.seasonRedCards = 0;
        this.suspendedMatches = 0;
        this.accumulatedYellowCards = 0;
        this.injuredMatches = 0;
        this.injuryType = null;
        this.relapseRiskDays = 0;
        this.fatigue = 100;
        this.fatigueRecoveryRemainder = 0d;
        this.seasonMissedMatches = 0;
        this.seasonAvailableMatches = 0;
        this.morale = DEFAULT_MORALE;
        this.moraleTrend = 0;
        this.moraleMaintenanceWeeks = 0;
        this.squadRole = null;
        this.seasonsWithClub++;
        getRelationship().startSeason();
        ensureMoraleCollections();
        this.recentEligibleMinutes.clear();
        this.moraleEvents.clear();
    }
    public int getMatchRedCards() {
        return matchRedCards;
    }
    public int getAttackStat() {
        return technicalAttributes != null
            ? technicalAttributes.getAtaque()
            : 0;
    }

    public int getPassStat() {
        return technicalAttributes != null
            ? technicalAttributes.getPasse()
            : 0;
    }

    public int getDefenseStat() {
        return technicalAttributes != null
            ? technicalAttributes.getDefesa()
            : 0;
    }

    public int getPhysicalStat() {
        return technicalAttributes != null
            ? technicalAttributes.getFisico()
            : 0;
    }

    public int getDribbleStat() {
        return technicalAttributes != null
            ? technicalAttributes.getDrible()
            : 0;
    }

    public String getPosition() {
        return primaryPosition != null ? primaryPosition.name() : "";
    }
    public int getEffectiveOverallForPosition(String targetPos) {
        if (targetPos == null || targetPos.isEmpty()) {
            return this.overall;
        }

        try {
            return getEffectiveOverallForPosition(
                Position.valueOf(targetPos.toUpperCase())
            );
        } catch (IllegalArgumentException e) {
            return this.overall;
        }
    }
}
