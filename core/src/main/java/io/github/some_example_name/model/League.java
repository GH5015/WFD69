package io.github.some_example_name.model;

import java.util.*;
import java.util.stream.Collectors;

public class League implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private LeagueExpansionService.DraftSession expansionSession;
    public LeagueExpansionService.DraftSession getExpansionSession() { return expansionSession; }
    public void setExpansionSession(LeagueExpansionService.DraftSession session) { expansionSession = session; }
    private String name;
    private List<Club> clubs;
    private List<Match> schedule;
    private int currentSeason;
    private int currentMatchIndex = 0;
    private String currentStage = "REGULAR";
    private Date lastProcessedDate;
    private Date currentDate;
    private final Map<String, PlayoffSeries> playoffSeries = new LinkedHashMap<>();
    private final Map<Club, Integer> playoffSeeds = new HashMap<>();
    private final List<TradeRecord> tradeHistory = new ArrayList<>();
    private TradeOffer pendingIncomingTradeOffer;
    private Set<String> generatedDraftTradeOfferKeys = new HashSet<>();
    private TradeDesk tradeDesk;
    private final List<Club> draftLotteryOrder = new ArrayList<>();
    /** Seed persistida: recarregar o mesmo save nunca altera o sorteio preparado. */
    private long draftLotterySeed;
    private final List<DraftSelection> draftSelections = new ArrayList<>();
    private final List<RetirementRecord> seasonRetirements = new ArrayList<>();
    private final LeagueHistory history = new LeagueHistory();
    private List<NewsEvent> newsHistory = new ArrayList<>();
    private List<InboxMessage> inbox = new ArrayList<>();

    public List<InboxMessage> getInbox() {
        if (inbox == null) inbox = new ArrayList<>();
        if (weeklyNewsPending) {
            List<NewsEvent> edition = getLatestNewsEdition();
            if (!edition.isEmpty() && !"OFFSEASON".equalsIgnoreCase(currentStage)) {
                NewsEvent lead = edition.get(0);
                postInboxMessage(new InboxMessage(
                    "news:" + NewsGenerator.weekKey(lead.getDate()), lead.getDate(),
                    "WFL NEWS", lead.getHeadline(), lead.getBody(), "NEWS", null));
            }
            weeklyNewsPending = false;
        }
        return Collections.unmodifiableList(inbox);
    }

    public int getUnreadInboxCount() {
        int unread = 0;
        for (InboxMessage message : getInbox()) if (!message.isRead()) unread++;
        return unread;
    }

    public boolean postInboxMessage(InboxMessage message) {
        if (message == null || message.getId() == null) return false;
        if (inbox == null) inbox = new ArrayList<>();
        for (InboxMessage existing : inbox) {
            if (message.getId().equals(existing.getId())) return false;
        }
        inbox.add(0, message);
        while (inbox.size() > 200) inbox.remove(inbox.size() - 1);
        return true;
    }
    private List<FreeAgencySigning> freeAgencyHistory = new ArrayList<>();

    public void recordFreeAgencySigning(Player player, Club club, long salary, int years) {
        if (freeAgencyHistory == null) freeAgencyHistory = new ArrayList<>();
        freeAgencyHistory.add(new FreeAgencySigning(this, player, club, salary, years));
    }

    public List<FreeAgencySigning> getFreeAgencyHistory(int season) {
        List<FreeAgencySigning> result = new ArrayList<>();
        if (freeAgencyHistory != null) for (FreeAgencySigning signing : freeAgencyHistory) {
            if (signing.season == season) result.add(signing);
        }
        Collections.reverse(result);
        return Collections.unmodifiableList(result);
    }
    private long lastGeneratedNewsWeekKey = Long.MIN_VALUE;
    private boolean weeklyNewsPending;
    private boolean draftFinalized;
    private String finalHostCity;
    /** Clube cuja cidade e estádio originaram a candidatura vencedora. */
    private String finalHostClubName;
    private boolean offseasonTransitionProcessed;
    private Set<Integer> completedExpansionDraftYears = new HashSet<>();
    private List<String> expansionDraftLog = new ArrayList<>();
    private Set<Integer> announcedExpansionYears = new HashSet<>();

    public boolean markExpansionAnnounced(int year) {
        if (announcedExpansionYears == null) announcedExpansionYears = new HashSet<>();
        return announcedExpansionYears.add(year);
    }

    public boolean isExpansionDraftCompleted(int year) {
        return completedExpansionDraftYears != null && completedExpansionDraftYears.contains(year);
    }
    public List<String> getExpansionDraftLog() {
        return expansionDraftLog == null ? new ArrayList<>() : new ArrayList<>(expansionDraftLog);
    }
    public void completeExpansionDraft(int year, List<String> log) {
        if (completedExpansionDraftYears == null) completedExpansionDraftYears = new HashSet<>();
        completedExpansionDraftYears.add(year);
        expansionDraftLog = new ArrayList<>(log);
    }
    public int getPlayoffQualifierCount() {
        long activeClubs = clubs.stream().filter(c -> c.getStartYear() <= currentSeason).count();
        return activeClubs <= 22 ? 8 : activeClubs <= 26 ? 10 : 12;
    }
    public int getConferencePlayoffPlaces(String conference) {
        return getPlayoffQualifierCount() == 8 ? ("Ocidental".equals(conference) ? 6 : 2)
            : getPlayoffQualifierCount() / 2;
    }
    public boolean isInPlayoffQualificationZone(Club club) {
        return club != null && getQualifiedClubs(club.getConference(), getConferencePlayoffPlaces(club.getConference())).contains(club);
    }

    /*
     * Uma rodada só é exibida quando o usuário voltar a avançar o tempo.
     * A chave diária impede que o mesmo resumo reapareça ao trocar de tela.
     */
    private Date pendingRoundSummaryDate;
    private final Set<Long> displayedRoundSummaryDateKeys = new HashSet<>();

    public void nextSeason() {
        getRivalries().coolDown();
        this.currentSeason++;
        advanceEconomy();
        this.currentStage = "REGULAR";
        this.tradeHistory.clear();
        this.pendingIncomingTradeOffer = null;
        if (generatedDraftTradeOfferKeys != null) generatedDraftTradeOfferKeys.clear();
        this.playoffSeries.clear();
        this.playoffSeeds.clear();
        this.pendingRoundSummaryDate = null;
        this.displayedRoundSummaryDateKeys.clear();
        this.seasonRetirements.clear();
        this.draftLotteryOrder.clear();
        this.draftSelections.clear();
        this.draftFinalized = false;
        this.draftLotterySeed = createDraftLotterySeed(currentSeason + 1);
        ClubNeedEvaluator.refreshLeagueStrategies(this, true);
    }
    public League(String name, int initialSeason) {
        this.name = name;
        this.clubs = new ArrayList<>();
        this.schedule = new ArrayList<>();
        this.currentSeason = initialSeason;
        this.draftLotterySeed = createDraftLotterySeed(initialSeason);
        LeagueEconomy.activate(this);
    }

    /** Zero em carreiras anteriores ao índice, que começam a crescer do ano em que estão. */
    private double economicIndex;
    private double eraIndex;
    private int lastEraJumpSeason;

    public double getEconomicIndex() { return economicIndex <= 0d ? 1d : economicIndex; }
    /** Parte do índice que veio dos contratos de TV assinados nas viradas de era. */
    double getEraIndex() { return eraIndex <= 0d ? 1d : eraIndex; }
    public boolean isEraJumpSeason() { return lastEraJumpSeason == currentSeason; }

    /** Virada do ano: sobe todos os preços juntos e reajusta o ingresso definido pelo usuário. */
    private void advanceEconomy() {
        int[] suggested = new int[clubs.size()];
        for (int index = 0; index < suggested.length; index++) suggested[index] = clubs.get(index).getSuggestedTicketPrice();
        long previousCap = ClubFinance.leagueSalaryCap();
        boolean newEra = LeagueEconomy.isEraChange(currentSeason - 1, currentSeason);
        economicIndex = getEconomicIndex() * LeagueEconomy.ANNUAL_GROWTH * (newEra ? LeagueEconomy.ERA_JUMP : 1d);
        if (newEra) {
            eraIndex = getEraIndex() * LeagueEconomy.ERA_JUMP;
            lastEraJumpSeason = currentSeason;
        }
        for (int index = 0; index < suggested.length; index++) clubs.get(index).adjustTicketPrice(suggested[index]);
        postInboxMessage(new InboxMessage("economy:" + currentSeason, currentDate, "FINANÇAS",
            "Salary Cap de " + currentSeason + ": " + Money.format(ClubFinance.leagueSalaryCap()),
            (newEra ? "O novo contrato de TV aumentou a receita de todos os clubes, com o reajuste dividido em partes iguais. " : "")
                + "O teto era de " + Money.format(previousCap) + ". Receitas, custos, obras e novas propostas acompanham o reajuste. "
                + "Contratos já assinados continuam no valor combinado.",
            "FINANCES", null));
    }

    public void addClub(Club club) { this.clubs.add(club); }
    public List<Club> getClubs() { return clubs; }
    public List<Match> getSchedule() { return schedule; }
    public List<TradeRecord> getTradeHistory() { return new ArrayList<>(tradeHistory); }
    public void recordTrade(TradeRecord record) { if (record != null) tradeHistory.add(0, record); }
    /** Lista de transferíveis do usuário e paciência dos clubes; saves antigos começam zerados. */
    public TradeDesk getTradeDesk() {
        if (tradeDesk == null) tradeDesk = new TradeDesk();
        return tradeDesk;
    }
    public TradeOffer getPendingIncomingTradeOffer() { return pendingIncomingTradeOffer; }
    public boolean queueIncomingTradeOffer(TradeOffer offer) {
        if (offer == null || pendingIncomingTradeOffer != null) return false;
        pendingIncomingTradeOffer = offer;
        return true;
    }
    /** Virou a semana: na próxima parada, alguém pode ligar com uma proposta. */
    private transient boolean incomingOfferSearch;
    public void requestIncomingOfferSearch() { incomingOfferSearch = true; }
    public boolean takeIncomingOfferSearch() {
        boolean due = incomingOfferSearch;
        incomingOfferSearch = false;
        return due;
    }
    public void clearPendingIncomingTradeOffer(TradeOffer offer) {
        if (offer == null || pendingIncomingTradeOffer == offer) pendingIncomingTradeOffer = null;
    }
    /** Impede que recusar uma oferta faça a mesma pick gerar propostas em loop. */
    public boolean markDraftTradeOfferGenerated(DraftPick pick) {
        if (pick == null) return false;
        if (generatedDraftTradeOfferKeys == null) generatedDraftTradeOfferKeys = new HashSet<>();
        return generatedDraftTradeOfferKeys.add(draftTradeOfferKey(pick));
    }
    public boolean hasGeneratedDraftTradeOffer(DraftPick pick) {
        return pick != null && generatedDraftTradeOfferKeys != null
            && generatedDraftTradeOfferKeys.contains(draftTradeOfferKey(pick));
    }
    private String draftTradeOfferKey(DraftPick pick) {
        String origin = pick.getOriginalOwner() == null ? "WFL" : pick.getOriginalOwner().getName();
        return pick.getYear() + ":" + pick.getRound() + ":" + origin;
    }
    public List<NewsEvent> getNewsHistory() {
        if (newsHistory == null) newsHistory = new ArrayList<>();
        return new ArrayList<>(newsHistory);
    }
    public List<NewsEvent> getLatestNewsEdition() {
        List<NewsEvent> history = getNewsHistory();
        if (history.isEmpty()) return history;
        long key = NewsGenerator.weekKey(history.get(0).getDate());
        List<NewsEvent> edition = new ArrayList<>();
        for (NewsEvent event : history) {
            if (NewsGenerator.weekKey(event.getDate()) != key) break;
            edition.add(event);
        }
        return edition;
    }
    public boolean generateWeeklyNewsIfNeeded() {
        long weekKey = NewsGenerator.weekKey(currentDate);
        // A Off Season tem seus próprios eventos e telas de mercado; não
        // produzimos nem mantemos uma edição semanal pendente nesse período.
        if ("OFFSEASON".equalsIgnoreCase(currentStage)) {
            weeklyNewsPending = false;
            lastGeneratedNewsWeekKey = weekKey;
            return false;
        }
        if (weekKey == Long.MIN_VALUE || weekKey == lastGeneratedNewsWeekKey) return false;
        List<NewsEvent> edition = NewsGenerator.generateWeekly(this);
        if (newsHistory == null) newsHistory = new ArrayList<>();
        newsHistory.addAll(0, edition);
        while (newsHistory.size() > 156) newsHistory.remove(newsHistory.size() - 1);
        lastGeneratedNewsWeekKey = weekKey;
        boolean generated = !edition.isEmpty();
        if (generated) {
            NewsEvent lead = edition.get(0);
            postInboxMessage(new InboxMessage("news:" + weekKey, currentDate,
                "WFL NEWS", lead.getHeadline(), lead.getBody(), "NEWS", null));
        }
        weeklyNewsPending = false;
        return generated;
    }
    public boolean isWeeklyNewsPending() { return weeklyNewsPending; }
    public void markWeeklyNewsDisplayed() { weeklyNewsPending = false; }
    public boolean isDraftLotteryCompleted() { return !draftLotteryOrder.isEmpty(); }
    public List<Club> getDraftLotteryOrder() { return new ArrayList<>(draftLotteryOrder); }
    public List<DraftSelection> getDraftSelections() { return new ArrayList<>(draftSelections); }
    public boolean isDraftFinalized() { return draftFinalized; }
    public void finalizeDraft() {
        draftFinalized = true;
        for (Club club : clubs) for (DraftPick pick : club.getDraftPicks()) {
            if (pick.getYear() <= currentSeason + 1) pick.markUsed();
        }
    }
    public boolean isDraftPickUsed(DraftPick pick) { for (DraftSelection selection : draftSelections) if (selection.getPick() == pick) return true; return false; }
    public void recordDraftSelection(DraftPick pick, Player player) {
        if (LeagueExpansionService.isPending(this)) throw new IllegalStateException("Conclua o WFL Expansion antes do Draft.");
        if (pick == null || player == null || isDraftPickUsed(pick)) return;
        draftSelections.add(new DraftSelection(pick, player));
        pick.markUsed();
        history.recordDraftSelection(pick, player);
        // Salário rookie parte de OVR, idade e potencial; a posição da pick
        // só aplica um prêmio moderado. Assim um prospecto não supera uma
        // estrela consolidada apenas por ter sido escolhido cedo.
        long annualSalary = calculateRookieAnnualSalary(pick, player);
        player.signContract(annualSalary, rookieContractYears(pick), currentSeason);
        player.setDraftedYear(pick.getYear());
        player.transferTo(pick.getCurrentOwner());
    }
    public static int rookieContractYears(DraftPick pick) { return pick.getRound() == 1 ? 4 : 2; }
    /** Salário que o prospecto receberá se for escolhido com esta pick. */
    public static long calculateRookieAnnualSalary(DraftPick pick, Player player) {
        int roundPosition = Math.max(1, pick.getProjectedPosition());
        double progress = (roundPosition - 1d) / Math.max(1, pick.getPicksPerRound() - 1);
        int potentialGap = Math.max(0, player.getPotential() - player.getOverall());
        double marketMonthly = 7_000d
            + Math.pow(Math.max(0, player.getOverall() - 55), 2) * 30d
            + potentialGap * 200d
            + (player.getAge() <= 20 ? 1_500d : 0d);
        double pickPremium = pick.getRound() == 1
            ? 1.22d - Math.min(1d, progress) * 0.342d
            : 0.70d - Math.min(1d, progress) * 0.228d;
        long annual = Math.round(marketMonthly * Math.max(0.45d, pickPremium) * 12d * LeagueEconomy.index() / 10_000d) * 10_000L;
        return pick.getRound() == 1
            ? Math.max(LeagueEconomy.scale(260_000L), Math.min(LeagueEconomy.scale(780_000L), annual))
            : Math.max(LeagueEconomy.scale(120_000L), Math.min(LeagueEconomy.scale(360_000L), annual));
    }
    public List<Club> getDraftLotteryParticipants() {
        List<Club> participants = new ArrayList<>();
        for (Club club : clubs) if (!playoffSeeds.containsKey(club)) participants.add(club);
        if (participants.size() == clubs.size() && clubs.size() >= 8) {
            Set<Club> qualified = new HashSet<>();
            for (String conference : new String[]{"Ocidental", "Oriental"}) {
                qualified.addAll(getQualifiedClubs(conference, getConferencePlayoffPlaces(conference)));
            }
            participants.removeIf(qualified::contains);
        }
        participants.sort(Comparator.comparingInt((Club c) -> getClubRecordValues(c)[3]).thenComparingInt(c -> getClubRecordValues(c)[4]).thenComparing(Club::getName));
        return participants;
    }
    /**
     * Curva equilibrada e precisa. Times com a mesma campanha dividem a média
     * das probabilidades de suas posições, eliminando o antigo desempate por nome.
     */
    public Map<Club, Double> getDraftLotteryOdds() {
        List<Club> participants = getDraftLotteryParticipants();
        Map<Club, Double> odds = new LinkedHashMap<>();
        if (participants.isEmpty()) return odds;

        double[] assigned = baseLotteryOdds(participants.size());
        for (int index = 0; index < participants.size(); index++) {
            odds.put(participants.get(index), assigned[index]);
        }

        Map<String, List<Club>> tiedRecords = new LinkedHashMap<>();
        for (Club participant : participants) {
            int[] record = getClubRecordValues(participant);
            String key = record[0] + ":" + record[1] + ":" + record[2];
            tiedRecords.computeIfAbsent(key, ignored -> new ArrayList<>()).add(participant);
        }
        for (List<Club> tied : tiedRecords.values()) {
            if (tied.size() < 2) continue;
            double shared = tied.stream().mapToDouble(odds::get).average().orElse(0d);
            for (Club participant : tied) odds.put(participant, shared);
        }
        return odds;
    }

    private double[] baseLotteryOdds(int size) {
        double[] weights = new double[size];
        // A liga-base usa uma curva mais plana: perder deliberadamente rende
        // pouca vantagem e ainda mantém clara prioridade para as piores campanhas.
        double[] standard = {16d, 15d, 14d, 13d, 11d, 9d, 7d, 5d, 4d, 3d, 2d, 1d};
        if (size == standard.length) return standard.clone();

        double total = 0d;
        for (int index = 0; index < size; index++) {
            weights[index] = Math.pow(size - index, .82d);
            total += weights[index];
        }
        for (int index = 0; index < size; index++) weights[index] = weights[index] * 100d / total;
        return weights;
    }
    public String getClubRecord(Club club) { int[] r=getClubRecordValues(club); return r[0]+"-"+r[1]+"-"+r[2]; }
    // vitórias, empates, derrotas, pontos e saldo da temporada regular
    private int[] getClubRecordValues(Club club) {
        int wins=0,draws=0,losses=0,difference=0;
        for (Match match:schedule) { if(!match.isPlayed()||!"REGULAR".equals(match.getStage())) continue; boolean home=match.getHomeTeam()==club,away=match.getAwayTeam()==club; if(!home&&!away)continue; int scored=home?match.getHomeGoals():match.getAwayGoals(), conceded=home?match.getAwayGoals():match.getHomeGoals(); difference+=scored-conceded; if(scored>conceded)wins++;else if(scored==conceded)draws++;else losses++; }
        return new int[]{wins,draws,losses,wins*3+draws,difference};
    }
    public List<Club> runDraftLottery() {
        if (LeagueExpansionService.isPending(this)) throw new IllegalStateException("Conclua o WFL Expansion antes da loteria.");
        if (!draftLotteryOrder.isEmpty()) return getDraftLotteryOrder();
        Map<Club,Double> odds=getDraftLotteryOdds(); List<Club> remaining=new ArrayList<>(odds.keySet());
        if (draftLotterySeed == 0L) draftLotterySeed = createDraftLotterySeed(currentSeason);
        Random random=new Random(draftLotterySeed);
        // Todas as franquias fora dos playoffs participam do sorteio. A cada
        // escolha os pesos restantes são normalizados novamente, mantendo a
        // pior campanha favorecida sem tornar nenhuma posição automática.
        while (!remaining.isEmpty()) {
            double total=0d;for(Club c:remaining)total+=odds.get(c);double draw=random.nextDouble()*Math.max(.000001d,total);Club winner=remaining.get(0);
            for(Club c:remaining){draw-=odds.get(c);if(draw<0){winner=c;break;}}
            draftLotteryOrder.add(winner);remaining.remove(winner);
        }
        List<Club> playoffClubs=new ArrayList<>(clubs);playoffClubs.removeAll(draftLotteryOrder);
        playoffClubs.sort(Comparator.comparingInt((Club c)->getClubRecordValues(c)[3]).thenComparingInt(c->getClubRecordValues(c)[4]).thenComparing(Club::getName));
        draftLotteryOrder.addAll(playoffClubs);
        DraftOrderService.refreshAllPickProjections(this);
        return getDraftLotteryOrder();
    }

    private long createDraftLotterySeed(int season) {
        long time = System.nanoTime();
        long identity = name != null ? name.hashCode() : 0L;
        long seed = time ^ ((long) season * 1_000_003L) ^ (identity << 21);
        return seed == 0L ? 1971L : seed;
    }
    public String getFinalHostCity() { return finalHostCity; }
    public String getFinalHostClubName() { return finalHostClubName; }
    public FinalHostCityCatalog.Candidate getFinalHostCandidate() {
        return FinalHostCityCatalog.find(this, finalHostCity, finalHostClubName);
    }
    public void drawFinalHostCity() {
        if (finalHostCity != null) return;
        List<FinalHostCityCatalog.Candidate> cities = FinalHostCityCatalog.candidates(this);
        if (cities.isEmpty()) return;
        FinalHostCityCatalog.Candidate selected = cities.get(
            new Random((long) currentSeason * 53L + 71L).nextInt(cities.size()));
        finalHostCity = selected.name;
        finalHostClubName = selected.clubName;
    }

    public void setSchedule(List<Match> schedule) {
        this.schedule = schedule;
        this.currentMatchIndex = 0;
        this.pendingRoundSummaryDate = null;
        this.displayedRoundSummaryDateKeys.clear();
        if (!schedule.isEmpty()) {
            this.lastProcessedDate = schedule.get(0).getDate();
            Calendar firstDay = Calendar.getInstance();
            firstDay.setTime(schedule.get(0).getDate());
            firstDay.add(Calendar.DATE, -1);
            this.currentDate = firstDay.getTime();
        }
    }

    public int getCurrentSeason() { return currentSeason; }
    public LeagueHistory getHistory() { return history; }

    /** Aposentadorias processadas na transição mais recente para a Off Season. */
    public List<RetirementRecord> getSeasonRetirements() {
        return new ArrayList<>(seasonRetirements);
    }

    public Match getNextMatch() {
        return (currentMatchIndex < schedule.size()) ? schedule.get(currentMatchIndex) : null;
    }

    // Retorna o número da rodada atual baseado nas partidas jogadas
    public int getCurrentRound() {
        if (schedule == null || schedule.isEmpty()) return 1;

        int playedCount = 0;
        for (Match m : schedule) {
            if (m.isPlayed()) playedCount++;
        }
        int matchesPerRound = Math.max(1, clubs.size() / 2);
        return (playedCount / matchesPerRound) + 1;
    }

    /** Retorna as partidas da fase regular marcadas para o mesmo dia. */
    public List<Match> getRegularMatchesOnDate(Date date) {
        List<Match> matches = new ArrayList<>();
        if (date == null) return matches;

        for (Match match : schedule) {
            if ("REGULAR".equals(match.getStage()) && sameCalendarDay(match.getDate(), date)) {
                matches.add(match);
            }
        }
        return matches;
    }

    /** Número estável da rodada, mesmo depois que a agenda já avançou. */
    public int getRoundNumberForDate(Date date) {
        if (date == null) return 0;

        List<Date> dates = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Match match : schedule) {
            if (!"REGULAR".equals(match.getStage()) || match.getDate() == null) continue;
            long key = calendarDayKey(match.getDate());
            if (seen.add(key)) dates.add(match.getDate());
        }
        Collections.sort(dates);

        for (int index = 0; index < dates.size(); index++) {
            if (sameCalendarDay(dates.get(index), date)) return index + 1;
        }
        return 0;
    }

    public boolean hasPendingRoundSummary() {
        return pendingRoundSummaryDate != null;
    }

    /**
     * Consome a pendência apenas quando o diálogo efetivamente vai aparecer.
     * Dessa forma, mudar de tela não descarta um resumo ainda não mostrado.
     */
    public Date consumePendingRoundSummaryDate() {
        if (pendingRoundSummaryDate == null) return null;

        Date date = new Date(pendingRoundSummaryDate.getTime());
        displayedRoundSummaryDateKeys.add(calendarDayKey(date));
        pendingRoundSummaryDate = null;
        return date;
    }

    private void queueRoundSummaryIfComplete(Date roundDate) {
        if (roundDate == null || pendingRoundSummaryDate != null) return;

        long key = calendarDayKey(roundDate);
        if (displayedRoundSummaryDateKeys.contains(key)) return;

        List<Match> roundMatches = getRegularMatchesOnDate(roundDate);
        if (roundMatches.isEmpty()) return;

        for (Match match : roundMatches) {
            if (!match.isPlayed()) return;
        }

        pendingRoundSummaryDate = new Date(roundDate.getTime());
    }

    private boolean sameCalendarDay(Date first, Date second) {
        return first != null && second != null &&
            calendarDayKey(first) == calendarDayKey(second);
    }

    private long calendarDayKey(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        return calendar.get(Calendar.YEAR) * 10000L +
            (calendar.get(Calendar.MONTH) + 1) * 100L +
            calendar.get(Calendar.DAY_OF_MONTH);
    }

    // Retorna as partidas pertencentes à rodada/data do próximo confronto
    public List<Match> getCurrentRoundMatches() {
        List<Match> roundMatches = new ArrayList<>();
        Match nextMatch = getNextMatch();

        if (nextMatch == null || nextMatch.getDate() == null) {
            return roundMatches;
        }

        // Filtra todas as partidas da agenda que ocorrem na mesma data do próximo jogo
        for (Match m : schedule) {
            if (m.getDate() != null && m.getDate().equals(nextMatch.getDate())) {
                roundMatches.add(m);
            }
        }
        return roundMatches;
    }

    public Match getNextMatchForClub(Club club) {
        for (int i = currentMatchIndex; i < schedule.size(); i++) {
            Match m = schedule.get(i);
            if (m.getHomeTeam() == club || m.getAwayTeam() == club) return m;
        }
        return null;
    }

    private RivalryBook rivalries;

    /** Saves anteriores às rivalidades recuperam as finais arquivadas e a temporada em andamento. */
    public RivalryBook getRivalries() {
        if (rivalries != null) return rivalries;
        rivalries = new RivalryBook();
        List<LeagueHistory.SeasonRecord> archived = history.getSeasons();
        archived.sort(java.util.Comparator.comparingInt(LeagueHistory.SeasonRecord::getYear));
        for (LeagueHistory.SeasonRecord season : archived) {
            if (season.getYear() >= currentSeason) continue;
            rivalries.storeArchivedFinal(season.getYear(), season.getChampion(), season.getRunnerUp());
            rivalries.coolDown();
        }
        Map<String, Integer> lastGames = new HashMap<>();
        int played = Math.min(currentMatchIndex, schedule.size());
        for (int i = 0; i < played; i++) if (schedule.get(i).isPlayed()) lastGames.put(schedule.get(i).getPlayoffSeriesId(), i);
        for (int i = 0; i < played; i++) {
            Match match = schedule.get(i);
            if (!match.isPlayed()) continue;
            PlayoffSeries series = match.getPlayoffSeriesId() == null ? null : playoffSeries.get(match.getPlayoffSeriesId());
            rivalries.store(currentSeason, match,
                series != null && series.isComplete() && lastGames.get(series.getId()) == i ? series : null);
        }
        return rivalries;
    }

    public void advanceMatch() {
        if (currentMatchIndex < schedule.size()) {
            Match completedMatch = schedule.get(currentMatchIndex);
            RivalryBook book = getRivalries(); // antes do índice avançar: a reconstrução só vê o passado
            lastProcessedDate = completedMatch.getDate();
            if (currentDate == null || currentDate.before(lastProcessedDate)) currentDate = lastProcessedDate;
            currentMatchIndex++;

            if (completedMatch.isPlayed() && "REGULAR".equals(completedMatch.getStage())) {
                queueRoundSummaryIfComplete(completedMatch.getDate());
                ClubNeedEvaluator.refreshTeamPhase(this, completedMatch.getHomeTeam(), false);
                ClubNeedEvaluator.refreshTeamPhase(this, completedMatch.getAwayTeam(), false);
            }

            PlayoffSeries finishedSeries = null;
            if ("PLAYOFFS".equals(currentStage) && completedMatch.isPlayed()) {
                PlayoffSeries series = playoffSeries.get(completedMatch.getPlayoffSeriesId());
                boolean open = series != null && !series.isComplete();
                advancePlayoffBracket(completedMatch);
                if (open && series.isComplete()) finishedSeries = series;
            }
            if (completedMatch.isPlayed()) book.record(currentSeason, completedMatch, finishedSeries);
        }

        // Ao fim da fase regular, a chave é criada imediatamente. Ao fim dos
        // playoffs, a nova temporada só começa quando o usuário avançar o dia.
        if (getNextMatch() == null) {
            if ("REGULAR".equals(this.currentStage)) {
                setupPlayoffs();
            }
        }
    }

    public void checkAndAdvanceStage() {
        if ("REGULAR".equals(this.currentStage)) {
            setupPlayoffs();
        } else if ("PLAYOFFS".equals(this.currentStage)) {
            beginOffseason();
        }
    }

    private void setupPlayoffs() {
        if (!"REGULAR".equals(currentStage)) return;

        int westPlaces = getConferencePlayoffPlaces("Ocidental");
        int eastPlaces = getConferencePlayoffPlaces("Oriental");
        List<Club> west = getQualifiedClubs("Ocidental", westPlaces);
        List<Club> east = getQualifiedClubs("Oriental", eastPlaces);
        if (west.size() < westPlaces || east.size() < eastPlaces) return;
        this.currentStage = "PLAYOFFS";
        crownConferenceChampions();
        ClubNeedEvaluator.refreshLeagueStrategies(this, true);

        playoffSeries.clear();
        playoffSeeds.clear();
        for (int i = 0; i < west.size(); i++) playoffSeeds.put(west.get(i), i + 1);
        for (int i = 0; i < east.size(); i++) playoffSeeds.put(east.get(i), i + 1 + westPlaces);

        if (getPlayoffQualifierCount() > 8) {
            for (String conference : new String[]{"Ocidental", "Oriental"}) {
                List<Club> qualified = "Ocidental".equals(conference) ? west : east;
                String prefix = "Ocidental".equals(conference) ? "W" : "E";
                if (qualified.size() == 5) {
                    createSeries("PI" + prefix + "1", "PLAY_IN", qualified.get(3), qualified.get(4), 1);
                } else {
                    createSeries("PI" + prefix + "1", "PLAY_IN", qualified.get(3), qualified.get(4), 1);
                    createSeries("PI" + prefix + "2", "PLAY_IN", qualified.get(2), qualified.get(5), 1);
                }
            }
            return;
        }

        // Lado ocidental: 1x6 e 4x5. Lado oriental: cada classificado
        // enfrenta um ocidental, impedindo um confronto Oriental x Oriental nas quartas.
        createSeries("QF1", "QUARTAS", west.get(0), west.get(5), 3);
        createSeries("QF2", "QUARTAS", west.get(3), west.get(4), 3);
        createSeries("QF3", "QUARTAS", east.get(0), west.get(2), 3);
        createSeries("QF4", "QUARTAS", west.get(1), east.get(1), 3);
    }

    /**
     * Campeão da conferência: quem termina a fase regular na frente dela. O critério
     * é o mesmo em todos os formatos de playoffs, inclusive nos que cruzam as conferências.
     */
    public Club getConferenceChampion(String conference) {
        if ("REGULAR".equals(currentStage)) return null;
        List<StandingsRow> rows = getFullStandings(conference);
        return rows.isEmpty() ? null : rows.get(0).club;
    }

    private void crownConferenceChampions() {
        for (String conference : new String[]{"Ocidental", "Oriental"}) {
            Club winner = getConferenceChampion(conference);
            if (winner == null) continue;
            winner.applySeasonMoraleEvent(4, "Título da Conferência " + conference);
            postInboxMessage(new InboxMessage("conference:" + currentSeason + ":" + conference, currentDate, "CONQUISTA",
                winner.isUserControlled() ? "Somos campeões da Conferência " + conference + "!"
                    : winner.getName() + " vence a Conferência " + conference,
                winner.isUserControlled()
                    ? "A melhor campanha da conferência na fase regular rendeu a taça, que já está na sala de troféus. Agora começa a disputa pela WFL."
                    : "O clube terminou a fase regular na liderança da conferência e leva a taça de " + currentSeason + ".",
                null, null));
        }
    }

    /** Entrada pública usada pelo botão de início dos playoffs. */
    public void beginPlayoffs() {
        setupPlayoffs();
    }

    private List<Club> getQualifiedClubs(String conference, int limit) {
        return getFullStandings(conference).stream()
            .map(row -> row.club)
            .limit(limit)
            .collect(Collectors.toList());
    }

    private void createSeries(String id, String round, Club firstSeed, Club secondSeed, int bestOf) {
        PlayoffSeries series = new PlayoffSeries(id, round, firstSeed, secondSeed, bestOf);
        playoffSeries.put(id, series);
        addNextSeriesGame(series);
    }

    private void addNextSeriesGame(PlayoffSeries series) {
        int gameNumber = series.getGamesPlayed() + 1;
        Club home = series.getBestOf() == 1 || gameNumber > 1
            ? series.getFirstSeed()
            : series.getSecondSeed();
        Club away = home == series.getFirstSeed() ? series.getSecondSeed() : series.getFirstSeed();

        Match match = new Match(home, away);
        match.setStage(series.getRound());
        if ("FINAL".equalsIgnoreCase(series.getRound())) {
            FinalHostCityCatalog.Candidate host = getFinalHostCandidate();
            if (host != null) match.setVenueName(host.venue + " • " + host.displayName);
            else if (finalHostCity != null) match.setVenueName("WFL Arena • " + finalHostCity);
        }
        match.setPlayoffSeriesId(series.getId());
        match.setPlayoffGameNumber(gameNumber);
        match.setDate(getPlayoffGameDate(series.getRound(), gameNumber));
        schedule.add(match);
    }

    private Date getPlayoffGameDate(String round, int gameNumber) {
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(currentSeason, Calendar.OCTOBER, 1, 12, 0, 0);
        boolean playIn = getPlayoffQualifierCount() > 8;
        int startOffset = "PLAY_IN".equals(round) ? 0 : "QUARTAS".equals(round) ? (playIn ? 5 : 0)
            : "SEMIFINAIS".equals(round) ? (playIn ? 18 : 13) : (playIn ? 30 : 28);
        date.add(Calendar.DATE, startOffset + Math.max(0, gameNumber - 1) * 4);
        return date.getTime();
    }

    private void advancePlayoffBracket(Match match) {
        PlayoffSeries series = playoffSeries.get(match.getPlayoffSeriesId());
        if (series == null || series.isComplete()) return;

        Club gameWinner = match.getWinningClub();
        // Compatibilidade com saves antigos que já continham empate de playoff.
        if (gameWinner == null) {
            gameWinner = betterSeed(match.getHomeTeam(), match.getAwayTeam());
        }
        series.recordGame(gameWinner);

        if (!series.isComplete()) {
            addNextSeriesGame(series);
            return;
        }

        if ("PLAY_IN".equals(series.getRound()) && allSeriesComplete("PLAY_IN")) {
            createExpandedQuarterfinals();
        } else if ("QUARTAS".equals(series.getRound()) && allSeriesComplete("QUARTAS")) {
            createSeries("SF1", "SEMIFINAIS", winnerOf("QF1"), winnerOf("QF2"), 3);
            createSeries("SF2", "SEMIFINAIS", winnerOf("QF3"), winnerOf("QF4"), 3);
        } else if ("SEMIFINAIS".equals(series.getRound()) && allSeriesComplete("SEMIFINAIS")) {
            createSeries("F", "FINAL", winnerOf("SF1"), winnerOf("SF2"), 1);
        }
    }

    private Club betterSeed(Club first, Club second) {
        return playoffSeeds.getOrDefault(first, Integer.MAX_VALUE) <= playoffSeeds.getOrDefault(second, Integer.MAX_VALUE)
            ? first
            : second;
    }

    private void createExpandedQuarterfinals() {
        for (String conference : new String[]{"Ocidental", "Oriental"}) {
            List<Club> qualified = getQualifiedClubs(conference, getConferencePlayoffPlaces(conference));
            String prefix = "Ocidental".equals(conference) ? "W" : "E";
            int offset = "Ocidental".equals(conference) ? 0 : 2;
            createSeries("QF" + (offset + 1), "QUARTAS", qualified.get(0), winnerOf("PI" + prefix + "1"), 3);
            createSeries("QF" + (offset + 2), "QUARTAS", qualified.get(1),
                qualified.size() == 5 ? qualified.get(2) : winnerOf("PI" + prefix + "2"), 3);
        }
    }

    private boolean allSeriesComplete(String round) {
        boolean found = false;
        for (PlayoffSeries series : playoffSeries.values()) {
            if (round.equals(series.getRound())) {
                found = true;
                if (!series.isComplete()) return false;
            }
        }
        return found;
    }

    private Club winnerOf(String id) {
        PlayoffSeries series = playoffSeries.get(id);
        return series != null ? series.getWinner() : null;
    }

    public void beginOffseason() {
        history.captureSeason(this);
        LockerRoomService.closeSeason(this);
        this.currentStage = "OFFSEASON";
        this.finalHostCity = null;
        this.finalHostClubName = null;
        processOffseasonTransition();

        // A transição da final para a Off Season sempre começa em novembro,
        // deixando as janelas de renovação e Free Agency disponíveis no
        // painel de operações logo após os playoffs.
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(currentSeason, Calendar.NOVEMBER, 1, 12, 0, 0);
        this.currentDate = calendar.getTime();
    }

    public boolean isClubStillInPlayoffs(Club club) {
        if (club == null || !"PLAYOFFS".equals(currentStage)) return false;
        if (getPlayoffQualifierCount() > 8 && playoffSeeds.containsKey(club)
            && !playoffSeries.containsKey("QF1")) {
            for (PlayoffSeries series : playoffSeries.values()) {
                if (series.isComplete() && series.getWinner() != club
                    && (series.getFirstSeed() == club || series.getSecondSeed() == club)) return false;
            }
            return true; // Inclui os classificados com bye durante o Play-In.
        }
        for (PlayoffSeries series : playoffSeries.values()) {
            if (!series.isComplete() && (series.getFirstSeed() == club || series.getSecondSeed() == club)) {
                return true;
            }
        }
        return false;
    }

    public void startNewSeason() {
        if (LeagueExpansionService.isPending(this)) {
            throw new IllegalStateException("Conclua o WFL Expansion antes da nova temporada.");
        }
        this.currentSeason++;
        advanceEconomy();
        this.currentStage = "REGULAR";
        this.tradeHistory.clear();
        this.pendingIncomingTradeOffer = null;

        AiStaffService.renewExpiredStaff(this);
        // Sem decisão do usuário até o início da temporada: a diretoria
        // contrata automaticamente uma opção básica para não quebrar sistemas.
        for (Club club : clubs) club.replaceExpiredStaff(this.currentSeason);
        AiTacticalIdentityService.evolve(this);
        // Limpa cartões e estatísticas da temporada passada
        for (Club club : clubs) {
            club.getFinance().resetSeasonTicketRevenue();
            club.getFinance().resetSeasonPrizes();
            club.resetSquadMorale();
            for (Player p : club.getSquad()) {
                p.resetSeasonStats();
            }
            club.beginBoardSeason(this.currentSeason);
        }


        // Reinicia a agenda mantendo o calendário zerado
        this.currentMatchIndex = 0;
        this.schedule.clear();
        this.pendingRoundSummaryDate = null;
        this.displayedRoundSummaryDateKeys.clear();
        this.playoffSeries.clear();
        this.playoffSeeds.clear();
        this.draftLotteryOrder.clear();
        this.draftLotterySeed = createDraftLotterySeed(currentSeason + 1);
        this.draftSelections.clear();
        this.seasonRetirements.clear();
        this.draftFinalized = false;
        this.offseasonTransitionProcessed = false;
        DraftOrderService.initializeDraftPicks(this, currentSeason + 1);
        ClubNeedEvaluator.refreshLeagueStrategies(this, true);
    }

    /** Fechamento automático: caixa, envelhecimento, aposentadorias e picks. */
    private void processOffseasonTransition() {
        if (offseasonTransitionProcessed) return;
        offseasonTransitionProcessed = true;
        seasonRetirements.clear();

        for (Club club : clubs) {
            club.getFinance().applyMonthlyBalance(currentDate);
            financialSanctionFreeAgents.addAll(FinancialSanctionService.closeSeason(club, currentSeason));
            List<Player> retiring = new ArrayList<>();

            for (Player player : club.getSquad()) {
                player.recover(30, club.getFitnessRecoveryMultiplier());
                player.recoverFromInjury(30 + club.getMedicalRecoveryBonus() * 3);
                player.setAge(player.getAge() + 1);

                if (shouldRetire(player)) {
                    retiring.add(player);
                }
            }

            for (Player player : retiring) {
                retirePlayer(club, player);
            }
        }
        SolidarityFundService.closeSeason(this);
        ClubReputationService.closeSeason(this);
        // Caixa, envelhecimento, saídas e o resultado recém-encerrado podem
        // mudar completamente a janela de uma franquia.
        ClubNeedEvaluator.refreshLeagueStrategies(this, true);
        AiFacilityService.closeSeason(this);
        AiStadiumRenovationService.processMonthly(this);
        LeagueExpansionService.prepare(this, currentSeason + 1);
    }

    // Mantém as referências para que o mercado possa ser reconstruído ao carregar a liga.
    private List<Player> financialSanctionFreeAgents = new ArrayList<>();
    public List<Player> getFinancialSanctionFreeAgents() {
        if (financialSanctionFreeAgents == null) financialSanctionFreeAgents = new ArrayList<>();
        financialSanctionFreeAgents.removeIf(player -> player.getCurrentClub() != null);
        return new ArrayList<>(financialSanctionFreeAgents);
    }

    /**
     * A partir dos 33 anos, a probabilidade aumenta de forma acelerada:
     * 33 anos ≈ 2%, 35 ≈ 18%, 37 ≈ 50%, 38 ≈ 72%, 39+ ≈ 95%.
     * Aos 41 anos ou mais a aposentadoria é certa.
     */
    private boolean shouldRetire(Player player) {
        if (player == null || player.getAge() <= 32) return false;
        if (player.getAge() >= 41) return true;

        int yearsPastThirtyTwo = player.getAge() - 32;
        double chance = Math.min(
            0.95d,
            0.0200d * yearsPastThirtyTwo * yearsPastThirtyTwo
        );
        String id = player.getId() != null ? player.getId() : player.getName();
        long seed = ((long) currentSeason * 1_000_003L) ^ (id != null ? id.hashCode() : 0);
        return new Random(seed).nextDouble() < chance;
    }

    private void retirePlayer(Club club, Player player) {
        if (club == null || player == null) return;

        String lastClubName = club.getName();
        history.considerForHallOfFame(player, currentSeason);
        club.getStartingXI().remove(player);
        club.getTacticsMap().entrySet().removeIf(entry -> entry.getValue() == player);
        player.transferTo(null);
        seasonRetirements.add(new RetirementRecord(player, lastClubName, currentSeason));
    }

    /** Aposenta quem envelheceu sem clube. Só quem tem carreira na WFL aparece na despedida. */
    boolean retireFreeAgent(Player player) {
        if (!shouldRetire(player)) return false;
        if (history.getPlayerCareer(LeagueHistory.playerKey(player)) != null) {
            history.considerForHallOfFame(player, currentSeason);
            seasonRetirements.add(new RetirementRecord(player, "Sem clube", currentSeason));
        }
        return true;
    }

    /** Primeira temporada ainda por disputar: na Off Season os contratos já contam a partir da próxima. */
    public int getContractSeason() { return "OFFSEASON".equals(currentStage) ? currentSeason + 1 : currentSeason; }

    /** Encurta para cinco anos os contratos longos de carreiras antigas. */
    public void capContractLengths() {
        for (Club club : clubs) for (Player player : club.getSquad()) player.capContract(getContractSeason());
    }

    public Date getLastProcessedDate() { return lastProcessedDate; }
    public void setLastProcessedDate(Date date) { this.lastProcessedDate = date; }
    public Date getCurrentDate() { return currentDate; }
    public void setCurrentDate(Date date) { this.currentDate = date; }

    public void advanceDateOneDay() {
        if (currentDate == null) return;
        if (LeagueExpansionService.isPending(this)) return;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(currentDate);
        calendar.add(Calendar.DATE, 1);
        currentDate = calendar.getTime();
    }
    public String getCurrentStage() { return currentStage; }
    public void setCurrentStage(String stage) { this.currentStage = stage; }

    public List<StandingsRow> getFullStandings(String conferenceName) {
        return getStandingsBefore(conferenceName, null);
    }

    /** Classificação só com os jogos anteriores ao dia informado; null usa todos. */
    public List<StandingsRow> getStandingsBefore(String conferenceName, Date day) {
        Map<Club, StandingsRow> map = new HashMap<>();
        for (Club club : clubs) {
            if (club.getStartYear() <= currentSeason
                && (conferenceName == null || club.getConference().equals(conferenceName))) {
                map.put(club, new StandingsRow(club));
            }
        }
        for (Match match : schedule) {
            if (day != null && (match.getDate() == null || calendarDayKey(match.getDate()) >= calendarDayKey(day))) continue;
            if (match.isPlayed() && "REGULAR".equals(match.getStage())) {
                if (map.containsKey(match.getHomeTeam())) map.get(match.getHomeTeam()).addResult(match.getHomeGoals(), match.getAwayGoals());
                if (map.containsKey(match.getAwayTeam())) map.get(match.getAwayTeam()).addResult(match.getAwayGoals(), match.getHomeGoals());
            }
        }
        return map.values().stream().sorted((r1, r2) -> {
            if (r1.points != r2.points) return r2.points - r1.points;
            if (r1.goalDifference != r2.goalDifference) return r2.goalDifference - r1.goalDifference;
            if (r1.goalsFor != r2.goalsFor) return r2.goalsFor - r1.goalsFor;
            return r1.club.getName().compareTo(r2.club.getName());
        }).collect(Collectors.toList());
    }

    public List<String> getPlayoffSeriesSummaries() {
        List<String> summaries = new ArrayList<>();
        Map<String, int[]> seriesScores = new HashMap<>();
        for (Match m : schedule) {
            if (m.getStage() != null && !m.getStage().equals("REGULAR")) {
                String pairId = getPairId(m.getHomeTeam(), m.getAwayTeam());
                seriesScores.putIfAbsent(pairId, new int[2]);
                if (m.isPlayed()) {
                    int[] score = seriesScores.get(pairId);
                    if (m.getHomeGoals() > m.getAwayGoals()) score[0]++;
                    else if (m.getAwayGoals() > m.getHomeGoals()) score[1]++;
                }
            }
        }
        for (Map.Entry<String, int[]> entry : seriesScores.entrySet()) {
            summaries.add(entry.getKey() + " (" + entry.getValue()[0] + " - " + entry.getValue()[1] + ")");
        }
        return summaries;
    }

    public List<PlayoffSeries> getPlayoffSeries() {
        return new ArrayList<>(playoffSeries.values());
    }

    /** Seed original do clube na chave atual; zero quando não participa. */
    public int getPlayoffSeed(Club club) {
        return club == null ? 0 : playoffSeeds.getOrDefault(club, 0);
    }

    private String getPairId(Club c1, Club c2) {
        List<String> names = Arrays.asList(c1.getName(), c2.getName());
        Collections.sort(names);
        return names.get(0) + " vs " + names.get(1);
    }

    public List<PlayerStats> getPlayerStats(String type) {
        Map<Player, PlayerStats> map = new HashMap<>();
        for (Club club : clubs) {
            for (Player p : club.getSquad()) map.put(p, new PlayerStats(p));
        }
        for (Match match : schedule) {
            if (match.isPlayed()) {
                // Aposentados e atletas liberados continuam no registro das partidas.
                for (Player p : match.getGoalScorers()) map.computeIfAbsent(p, PlayerStats::new).goals++;
                for (Player p : match.getAssisters()) map.computeIfAbsent(p, PlayerStats::new).assists++;
                for (Map.Entry<Player, String> entry : match.getCards().entrySet()) {
                    PlayerStats stats = map.computeIfAbsent(entry.getKey(), PlayerStats::new);
                    if (entry.getValue().equals("Amarelo")) stats.yellowCards++;
                    else stats.redCards++;
                }
            }
        }
        return map.values().stream()
            .filter(ps -> (ps.goals > 0 || ps.assists > 0 || ps.yellowCards > 0 || ps.redCards > 0))
            .sorted((ps1, ps2) -> {
                if (type.equals("Gols")) return ps2.goals - ps1.goals;
                if (type.equals("Assists")) return ps2.assists - ps1.assists;
                if (type.equals("Amarelos")) return ps2.yellowCards - ps1.yellowCards;
                return ps2.redCards - ps1.redCards;
            })
            .limit(20)
            .collect(Collectors.toList());
    }
}
