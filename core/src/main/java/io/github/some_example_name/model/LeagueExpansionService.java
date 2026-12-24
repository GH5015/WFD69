package io.github.some_example_name.model;

import java.util.*;
import java.util.stream.Collectors;

/** Calendário de expansão e seleção de veteranos; nunca consome a classe rookie. */
public final class LeagueExpansionService {
    public static final int PROTECTED_PLAYERS = 15;
    public static final int MAX_LOSSES_PER_CLUB = 3;
    public static final int TARGET_ROSTER = 20;

    public static final class Franchise {
        public final int year, reputation, capacity, condition;
        public final long balance;
        public final String name, country, conference, city, identity, colors, stadium, logo;

        private Franchise(int year, String name, String country, String conference, String city,
                          String identity, String colors, String stadium, String logo,
                          int reputation, long balance, int capacity, int condition) {
            this.year = year; this.name = name; this.country = country; this.conference = conference;
            this.city = city; this.identity = identity; this.colors = colors; this.stadium = stadium;
            this.logo = logo; this.reputation = reputation; this.balance = balance;
            this.capacity = capacity; this.condition = condition;
        }
    }

    private static final List<Franchise> FRANCHISES = Collections.unmodifiableList(Arrays.asList(
        new Franchise(1974, "Mexico City Aztecs", "México", "Ocidental", "Cidade do México", "Tradição asteca e ambição monumental", "Verde, dourado e vermelho", "Azteca Imperial", "mexico.png", 84, 42_000_000L, 87_000, 84),
        new Franchise(1974, "Cairo Pharaohs", "Egito", "Oriental", "Cairo", "Orgulho faraônico e a estreia africana", "Preto, dourado e branco", "Nile Stadium", "cairo.png", 80, 25_000_000L, 74_000, 80),
        new Franchise(1978, "Shanghai Dragons", "China", "Oriental", "Xangai", "Dragões e um novo mercado mundial", "Vermelho e dourado", "Dragon Stadium", "shanghai.png", 75, 45_000_000L, 55_000, 78),
        new Franchise(1978, "Sydney Southern Cross", "Austrália", "Oriental", "Sydney", "Cruzeiro do Sul e a chegada à Oceania", "Azul-marinho, branco e dourado", "Southern Cross Stadium", "sidney.png", 77, 38_000_000L, 50_000, 82),
        new Franchise(1982, "New York Empire", "EUA", "Ocidental", "Nova York", "Dinheiro, mídia e ambição sem títulos herdados", "Azul-marinho, branco e dourado", "Empire Stadium", "newyork.png", 86, 90_000_000L, 78_000, 92),
        new Franchise(1982, "Riyadh Falcons", "Arábia Saudita", "Oriental", "Riyadh", "Falcões, infraestrutura e investimento", "Verde, branco e dourado", "Falcons Stadium", "riyadh.png", 78, 75_000_000L, 60_000, 90),
        new Franchise(1986, "Bangkok Elephants", "Tailândia", "Oriental", "Bangkok", "Formação de talentos e crescimento paciente", "Vinho, dourado e branco", "Royal Elephant Stadium", "bangkok.png", 72, 22_000_000L, 45_000, 75),
        new Franchise(1986, "Bombay Tigers", "Índia", "Oriental", "Bombay", "Tigres e grande potencial comercial", "Laranja, azul e branco", "Tigers Stadium", "bombay.png", 73, 50_000_000L, 62_000, 78),
        new Franchise(1990, "Marseille Méditerranée", "França", "Ocidental", "Marseille", "Paixão mediterrânea e o clássico francês", "Azul-celeste e branco", "Stade Méditerranée", "marseille.png", 83, 48_000_000L, 60_000, 87),
        new Franchise(1990, "Jakarta Garudas", "Indonésia", "Oriental", "Jakarta", "Garuda e a força do Sudeste Asiático", "Vermelho, branco e preto", "Garuda Stadium", "jakarta.png", 74, 35_000_000L, 58_000, 80)
    ));

    private LeagueExpansionService() { }
    public static List<Franchise> allFranchises() { return FRANCHISES; }

    /** Instância independente para prévia; não insere a franquia na liga. */
    public static Club createClub(Franchise f) {
        return createClub(f, LeagueEconomy.projectedIndex(1969, f.year));
    }

    private static Club createClub(Franchise f, double economicIndex) {
        long balance = Math.round(f.balance * economicIndex);
        Club club = new Club(f.name, f.country, f.conference, f.reputation, balance, f.stadium, f.logo);
        club.setStartYear(f.year);
        club.setCurrentYear(f.year);
        club.setStadiumCapacity(f.capacity);
        club.setStadiumCondition(f.condition);
        club.setInitialAverageAttendance(initialAttendance(f));
        club.setPhilosophy(f.identity);
        club.getFinance().setBalance(balance);
        club.setFacilities(ClubFacilities.fromHistory(club, f.balance, ClubFacilities.FOUNDING_AVERAGE_CASH));
        club.replaceExpiredStaff(f.year);
        return club;
    }

    private static int initialAttendance(Franchise franchise) {
        switch (franchise.name) {
            case "Mexico City Aztecs": return 58_000;
            case "Cairo Pharaohs": return 43_000;
            case "Shanghai Dragons": return 30_000;
            case "Sydney Southern Cross": return 27_000;
            case "New York Empire": return 45_000;
            case "Riyadh Falcons": return 34_000;
            case "Bangkok Elephants": return 20_000;
            case "Bombay Tigers": return 35_000;
            case "Marseille Méditerranée": return 42_000;
            case "Jakarta Garudas": return 29_000;
            default: return Math.round(franchise.capacity * .55f);
        }
    }
    public static List<Franchise> forYear(int year) {
        return FRANCHISES.stream().filter(f -> f.year == year).collect(Collectors.toList());
    }
    public static Franchise forClub(String name) {
        return FRANCHISES.stream().filter(f -> f.name.equals(name)).findFirst().orElse(null);
    }
    public static boolean isExpansionYear(int year) { return !forYear(year).isEmpty(); }
    public static int projectedClubCount(int year) {
        return 20 + (int) FRANCHISES.stream().filter(f -> f.year <= year).count();
    }
    public static boolean isPending(League league) {
        return league != null && "OFFSEASON".equals(league.getCurrentStage())
            && isExpansionYear(league.getCurrentSeason() + 1)
            && !league.isExpansionDraftCompleted(league.getCurrentSeason() + 1);
    }

    /** Idempotente: não recria clubes, picks negociadas ou elencos ao reabrir a tela. */
    public static List<Club> prepare(League league, int year) {
        List<Club> newcomers = new ArrayList<>();
        for (Franchise f : forYear(year)) {
            Club club = league.getClubs().stream().filter(c -> f.name.equals(c.getName())).findFirst().orElse(null);
            if (club == null) {
                // Criada na Off Season, mas já nos preços do ano em que estreia.
                club = createClub(f, league.getEconomicIndex() * LeagueEconomy.projectedIndex(year - 1, year));
                league.addClub(club);
            }
            newcomers.add(club);
        }
        DraftOrderService.initializeDraftPicks(league, year);
        return newcomers;
    }

    /** Após contratos expirarem, elencos curtos também oferecem três desprotegidos. */
    public static int protectionLimit(Club club) {
        return Math.min(PROTECTED_PLAYERS, Math.max(0, club.getSquad().size() - MAX_LOSSES_PER_CLUB));
    }

    public static List<Player> suggestedProtection(Club club) {
        return club.getSquad().stream().sorted(Comparator
            .comparingInt((Player p) -> p.getOverall() * 4 + p.getPotential()).reversed()
            .thenComparing(Player::getName)).limit(protectionLimit(club)).collect(Collectors.toList());
    }

    /** Candidatos para uma franquia nova: somente atletas desprotegidos com contrato vigente. */
    public static List<Player> availablePlayers(League league) {
        List<Club> newcomers = prepare(league, league.getCurrentSeason() + 1);
        List<Player> players = new ArrayList<>(availablePool(league, newcomers, null, Collections.emptyList()).keySet());
        players.sort(Comparator.comparingInt(Player::getOverall).reversed().thenComparing(Player::getName));
        return players;
    }

    public static int requiredSelections(Club club) {
        return Math.max(0, TARGET_ROSTER - club.getSquad().size());
    }

    public static DraftSession beginSession(League league, Club user, Collection<Player> protectedPlayers) {
        DraftSession existing = league.getExpansionSession();
        if (existing != null && existing.year == league.getCurrentSeason() + 1) return existing;
        if (!isPending(league)) throw new IllegalArgumentException("Expansão já concluída.");
        List<Club> clubs = prepare(league, league.getCurrentSeason() + 1);
        if (!clubs.contains(user) && user != null && (protectedPlayers == null
            || protectedPlayers.size() != protectionLimit(user) || !user.getSquad().containsAll(protectedPlayers)))
            throw new IllegalArgumentException("Confirme as proteções do clube.");
        DraftSession session = new DraftSession(league.getCurrentSeason() + 1, clubs,
            availablePool(league, clubs, clubs.contains(user) ? null : user, protectedPlayers));
        league.setExpansionSession(session);
        return session;
    }

    /** Escolhas em ordem fixa A/B/A/B, reservadas até a conclusão do evento. */
    public static final class DraftSession implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final int year;
        private final List<Club> clubs;
        private final DraftPlan plan;
        private final List<String> log = new ArrayList<>();
        private int turn;
        private boolean committed;
        DraftSession(int year, List<Club> clubs, Map<Player, Club> pool) {
            this.year = year; this.clubs = new ArrayList<>(clubs); plan = new DraftPlan(clubs, pool);
        }
        public List<Club> getClubs() { return Collections.unmodifiableList(clubs); }
        public Club currentClub() {
            for (int i = 0; i < clubs.size(); i++) {
                Club c = clubs.get(turn % clubs.size());
                if (plan.selections.get(c).size() < requiredSelections(c)) return c;
                turn++;
            }
            return null;
        }
        public List<Player> available() { return new ArrayList<>(plan.available.keySet()); }
        public Club source(Player p) { return plan.sources.get(p); }
        public int losses(Club c) { return plan.losses.getOrDefault(c, 0); }
        public long payroll(Club c) { return plan.payroll.getOrDefault(c, c.getFinance().getAnnualPayroll()); }
        public List<Player> chosen(Club c) { return Collections.unmodifiableList(plan.selections.getOrDefault(c, Collections.emptyList())); }
        public List<String> getLog() { return Collections.unmodifiableList(log); }
        public void choose(Club club, Player player) {
            if (committed || club == null || club != currentClub()) throw new IllegalArgumentException("Aguarde a vez do seu clube.");
            if (!plan.available.containsKey(player)) throw new IllegalArgumentException("Jogador indisponível.");
            int remaining = requiredSelections(club) - chosen(club).size();
            if (!plan.canFinishAfter(club, player, remaining))
                throw new IllegalArgumentException("Escolha inviável: limite de saídas ou orçamento para completar o elenco.");
            plan.reserve(club, player);
            log.add("#" + (log.size() + 1) + "  " + club.getName() + " ← " + player.getName() + " (" + source(player).getName() + ")");
            turn++;
        }
        public void chooseAi() {
            Club c = currentClub(); if (c == null) return;
            int remaining = requiredSelections(c) - chosen(c).size();
            Player p = plan.available.keySet().stream().filter(v -> plan.canFinishAfter(c, v, remaining))
                .max(Comparator.comparingDouble((Player v) -> selectionScore(c, v, plan.selections.get(c)))
                .thenComparing(Player::getName)).orElse(null);
            if (p == null) throw new IllegalArgumentException("Não há escolha viável para " + c.getName() + ".");
            choose(c, p);
        }
        public void finish(League league) {
            if (committed) return;
            if (currentClub() != null) throw new IllegalArgumentException("Ainda há escolhas pendentes.");
            for (Club c : clubs) for (Player p : plan.selections.get(c)) {
                Club source = source(p);
                source.getStartingXI().remove(p);
                source.getTacticsMap().entrySet().removeIf(e -> e.getValue() == p);
                p.transferTo(c);
            }
            committed = true;
            league.completeExpansionDraft(year, new ArrayList<>(log));
        }
    }

    /** Sugestão editável; não transfere ninguém nem encerra o evento. */
    public static List<Player> suggestedSelections(League league, Club newcomer) {
        if (!isPending(league)) return Collections.emptyList();
        DraftPlan plan = planDraft(league, null, Collections.emptyList(), null);
        List<Player> picks = plan.selections.get(newcomer);
        if (picks == null) throw new IllegalArgumentException("O clube não participa desta expansão.");
        return new ArrayList<>(picks);
    }

    public static List<String> runDraft(League league, Club userClub, Collection<Player> protectedPlayers) {
        return runDraft(league, userClub, protectedPlayers, null);
    }

    /** Valida e planeja os dois elencos completos antes de aplicar qualquer transferência. */
    public static List<String> runDraft(League league, Club userClub, Collection<Player> protectedPlayers,
                                        Collection<Player> selectedPlayers) {
        if (!isPending(league)) return league.getExpansionDraftLog();
        DraftPlan plan = planDraft(league, userClub, protectedPlayers, selectedPlayers);
        List<String> log = new ArrayList<>();
        for (Map.Entry<Club, List<Player>> entry : plan.selections.entrySet()) {
            for (Player player : entry.getValue()) {
                Club source = plan.sources.get(player);
                source.getStartingXI().remove(player);
                source.getTacticsMap().entrySet().removeIf(e -> e.getValue() == player);
                player.transferTo(entry.getKey());
                log.add(entry.getKey().getName() + " ← " + player.getName() + " (" + source.getName() + ")");
            }
        }
        for (Club c : plan.selections.keySet()) log.add(c.getName() + ": " + c.getSquad().size()
            + " jogadores. Continue a montagem na Free Agency e no Draft regular.");
        league.completeExpansionDraft(league.getCurrentSeason() + 1, log);
        return log;
    }

    private static DraftPlan planDraft(League league, Club userClub, Collection<Player> protectedPlayers,
                                        Collection<Player> selectedPlayers) {
        int year = league.getCurrentSeason() + 1;
        List<Club> newcomers = prepare(league, year);
        if (userClub != null && !league.getClubs().contains(userClub))
            throw new IllegalArgumentException("Clube fora desta liga.");
        boolean manual = newcomers.contains(userClub);
        if (manual) {
            int required = requiredSelections(userClub);
            if (selectedPlayers == null || selectedPlayers.size() != required
                || new HashSet<>(selectedPlayers).size() != required)
                throw new IllegalArgumentException("Escolha " + required + " jogadores diferentes para sua franquia.");
        } else if (userClub != null && (protectedPlayers == null
            || protectedPlayers.size() != protectionLimit(userClub)
            || new HashSet<>(protectedPlayers).size() != protectedPlayers.size()
            || !userClub.getSquad().containsAll(protectedPlayers))) {
            throw new IllegalArgumentException("Selecione " + protectionLimit(userClub)
                + " jogadores do seu elenco para proteger.");
        }
        Map<Player, Club> pool = availablePool(league, newcomers, manual ? null : userClub, protectedPlayers);
        DraftPlan plan = new DraftPlan(newcomers, pool);
        // As 20 escolhas confirmadas pelo usuário têm prioridade; a IA monta a outra franquia em seguida.
        if (manual) for (Player player : selectedPlayers) plan.reserve(userClub, player);
        for (int round = 0; round < TARGET_ROSTER; round++) {
            for (int turn = 0; turn < newcomers.size(); turn++) {
                Club recipient = newcomers.get(turn);
                int remaining = requiredSelections(recipient) - plan.selections.get(recipient).size();
                if (remaining <= 0) continue;
                Player selected = plan.available.keySet().stream()
                    .filter(p -> plan.canFinishAfter(recipient, p, remaining))
                    .max(Comparator.comparingDouble((Player p) -> selectionScore(recipient, p, plan.selections.get(recipient)))
                        .thenComparing(Player::getName)).orElse(null);
                if (selected == null) throw new IllegalArgumentException("Não há atletas elegíveis ou espaço no Hard Cap para completar os "
                    + TARGET_ROSTER + " jogadores do " + recipient.getName() + ". Revise as escolhas; nenhuma transferência foi realizada.");
                plan.reserve(recipient, selected);
            }
        }
        return plan;
    }

    private static Map<Player, Club> availablePool(League league, List<Club> newcomers, Club userClub,
                                                  Collection<Player> protectedPlayers) {
        int year = league.getCurrentSeason() + 1;
        Map<Player, Club> available = new LinkedHashMap<>();
        for (Club source : league.getClubs()) {
            if (newcomers.contains(source)) continue;
            Collection<Player> protectedSet = source == userClub ? protectedPlayers : suggestedProtection(source);
            for (Player player : source.getSquad()) {
                // Um contrato que termina no ano da estreia ainda cobre essa temporada.
                if (!protectedSet.contains(player) && player.getContractEndYear() >= year) available.put(player, source);
            }
        }
        return available;
    }

    private static final class DraftPlan implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        final Map<Club, List<Player>> selections = new LinkedHashMap<>();
        final Map<Player, Club> sources;
        final Map<Player, Club> available;
        final Map<Club, Integer> losses = new HashMap<>();
        final Map<Club, Long> payroll = new HashMap<>();
        DraftPlan(List<Club> clubs, Map<Player, Club> pool) {
            sources = new LinkedHashMap<>(pool);
            available = new LinkedHashMap<>(pool);
            for (Club club : clubs) {
                selections.put(club, new ArrayList<>());
                payroll.put(club, club.getFinance().getAnnualPayroll());
            }
        }
        void reserve(Club recipient, Player player) {
            Club source = available.get(player);
            if (source == null) throw new IllegalArgumentException("Jogador protegido, sem contrato vigente ou já selecionado.");
            if (losses.getOrDefault(source, 0) >= MAX_LOSSES_PER_CLUB)
                throw new IllegalArgumentException("Limite de " + MAX_LOSSES_PER_CLUB + " saídas atingido: " + source.getName() + ".");
            long total = payroll.get(recipient) + player.getAnnualSalary();
            if (total > recipient.getFinance().getHardCap())
                throw new IllegalArgumentException("As escolhas ultrapassam o Hard Cap do " + recipient.getName() + ".");
            available.remove(player);
            losses.put(source, losses.getOrDefault(source, 0) + 1);
            payroll.put(recipient, total);
            selections.get(recipient).add(player);
        }
        boolean canFinishAfter(Club recipient, Player player, int remaining) {
            Club source = available.get(player);
            if (losses.getOrDefault(source, 0) >= MAX_LOSSES_PER_CLUB) return false;
            long cost = payroll.get(recipient) + player.getAnnualSalary();
            long cap = recipient.getFinance().getHardCap();
            if (cost > cap) return false;
            Map<Club, Integer> reservedLosses = new HashMap<>(losses);
            reservedLosses.put(source, reservedLosses.getOrDefault(source, 0) + 1);
            List<Player> cheapest = new ArrayList<>(available.keySet());
            cheapest.remove(player);
            cheapest.sort(Comparator.comparingLong(Player::getAnnualSalary));
            int needed = remaining - 1;
            for (Player candidate : cheapest) {
                if (needed == 0) break;
                Club origin = available.get(candidate);
                if (reservedLosses.getOrDefault(origin, 0) >= MAX_LOSSES_PER_CLUB) continue;
                reservedLosses.put(origin, reservedLosses.getOrDefault(origin, 0) + 1);
                cost += candidate.getAnnualSalary();
                if (cost > cap) return false;
                needed--;
            }
            return needed == 0;
        }
    }

    private static double selectionScore(Club club, Player player, List<Player> planned) {
        long samePosition = club.getSquad().stream().filter(p -> p.getPrimaryPosition() == player.getPrimaryPosition()).count()
            + planned.stream().filter(p -> p.getPrimaryPosition() == player.getPrimaryPosition()).count();
        double need = player.getPrimaryPosition() == Position.GK ? (samePosition == 0 ? 45 : -50) : -samePosition * 12;
        return player.getOverall() + player.getPotential() * .12 + need;
    }
}
