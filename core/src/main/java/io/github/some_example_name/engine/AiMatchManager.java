package io.github.some_example_name.engine;

import io.github.some_example_name.model.AutomaticInjurySubstitutionService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.model.TeamTalk;
import io.github.some_example_name.model.TouchlineShout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Banco de reservas de um clube durante uma partida. Repõe lesionados e, nos
 * clubes da IA, também faz trocas e muda o plano conforme placar, minuto e
 * expulsões. As mudanças valem só para o jogo: Match restaura o plano anterior.
 *
 * Deve ser criado depois de prepareMatchLineups e consultado no início de cada
 * minuto, para reagir ao que já aconteceu e nunca antecipar o placar.
 */
public final class AiMatchManager {
    public static final int MAX_SUBSTITUTIONS = 5;
    /** Até este minuto uma troca fica guardada para uma possível lesão. */
    private static final int INJURY_RESERVE_UNTIL = 75;
    private static final int MINUTES_BETWEEN_PLANS = 6;
    private static final int MAX_PER_WINDOW = 2;

    /** Deslocamentos sobre a identidade do clube, na ordem dos controles táticos. */
    enum Plan {
        BASE(0f, 0f, 0f, 0f, null),
        CONTROL(-14f, -6f, 0f, -16f, "administra a vantagem e reduz o ritmo."),
        PROTECT(-10f, -20f, -6f, -10f, "recua as linhas para proteger o resultado."),
        COMPACT(-8f, -14f, -12f, -14f, "fecha os espaços com um jogador a menos."),
        CHASE(10f, 14f, 8f, 8f, "adianta as linhas em busca do gol."),
        ALL_OUT(16f, 26f, 12f, 14f, "vai com tudo ao ataque nos minutos finais.");

        final float tempo, mentality, width, pressure;
        final String narration;

        Plan(float tempo, float mentality, float width, float pressure, String narration) {
            this.tempo = tempo; this.mentality = mentality; this.width = width;
            this.pressure = pressure; this.narration = narration;
        }
    }

    private final Match match;
    private final Club club;
    private final boolean home;
    private final boolean tactical;
    private final List<Player> bench;
    private final Set<Player> withdrawn = new HashSet<>();
    /** Quem entrou só sai por lesão. */
    private final Set<Player> introduced = new HashSet<>();
    private final int[] windows;
    private final int coachDelay;
    private final float baseTempo, baseMentality, baseWidth, basePressure;
    private Map<Integer, Player> lastLineup;
    private int substitutions;
    private Plan plan = Plan.BASE;
    private int lastPlanMinute;
    private int lastDifference;

    public AiMatchManager(Match match, boolean home) {
        this(match, home, new Random());
    }

    AiMatchManager(Match match, boolean home, Random random) {
        this.match = match;
        this.home = home;
        this.club = home ? match.getHomeTeam() : match.getAwayTeam();
        this.tactical = !club.isUserControlled();
        // O banco é fechado no apito inicial; ninguém fora dele entra depois.
        this.bench = club.getBenchPlayers();
        this.windows = new int[] {46, 57 + random.nextInt(7), 67 + random.nextInt(6), 77 + random.nextInt(6)};
        // Treinadores melhores leem o jogo antes: do nível 5 (sem atraso) ao 1 (8 min).
        this.coachDelay = Math.max(0, (5 - club.getStaffLevel(StaffRole.COACH)) * 2);
        this.baseTempo = club.getTempo();
        this.baseMentality = club.getMentalityValue();
        this.baseWidth = club.getWidth();
        this.basePressure = club.getPressure();
        this.lastLineup = new HashMap<>(club.getTacticsMap());
    }

    public int getSubstitutions() { return substitutions; }
    Plan getPlan() { return plan; }

    /** @return narração do que o banco decidiu antes deste minuto; pode ser vazia. */
    public List<MatchEvent> beforeMinute(int minute) {
        List<MatchEvent> events = new ArrayList<>();
        replaceInjured(minute, events);
        if (tactical) {
            int difference = goalDifference();
            updatePlan(minute, difference, events);
            // Só os melhores treinadores acham sempre a frase certa no vestiário.
            if (minute == 46) match.getFlow().teamTalk(home, coachDelay <= 2 ? TeamTalk.best(difference) : TeamTalk.FOCUS, difference);
            shout(minute, difference, events);
            for (int window : windows) if (window == minute) makeTacticalSubstitutions(minute, difference, events);
        }
        lastLineup = new HashMap<>(club.getTacticsMap());
        return events;
    }

    /** As mesmas ordens, com os mesmos limites, que o usuário tem na beira do campo. */
    private void shout(int minute, int difference, List<MatchEvent> events) {
        TouchlineShout order = match.getFlow().suggestShout(home, difference, minute - coachDelay / 2);
        if (order == null || !match.getFlow().shout(home, order, minute)) return;
        events.add(event(minute, "O banco de " + club.getName() + " " + order.getNarration(), "TATICA"));
    }

    private void replaceInjured(int minute, List<MatchEvent> events) {
        if (substitutions >= MAX_SUBSTITUTIONS) return;
        AutomaticInjurySubstitutionService.Result result = AutomaticInjurySubstitutionService.replace(
            match, club, lastLineup, bench, new ArrayList<>(withdrawn), minute);
        if (result == null) return;
        substitutions++;
        withdrawn.add(result.injured);
        introduced.add(result.replacement);
        events.add(event(minute, "Substituição por lesão: sai " + result.injured.getName()
            + ", entra " + result.replacement.getName() + " (" + club.getName() + ").", "SUBSTITUICAO"));
    }

    private void updatePlan(int minute, int difference, List<MatchEvent> events) {
        boolean scoreChanged = difference != lastDifference;
        lastDifference = difference;
        if (!scoreChanged && minute - lastPlanMinute < MINUTES_BETWEEN_PLANS) return;
        Plan next = choosePlan(minute - coachDelay, difference, manAdvantage(), strengthEdge());
        if (next == plan) return;
        plan = next;
        lastPlanMinute = minute;
        club.setTempo(limit(baseTempo + next.tempo));
        club.setMentalityValue(limit(baseMentality + next.mentality));
        club.setWidth(limit(baseWidth + next.width));
        club.setPressure(limit(basePressure + next.pressure));
        events.add(event(minute, club.getName() + " "
            + (next.narration == null ? "retoma o plano de jogo inicial." : next.narration), "TATICA"));
    }

    static Plan choosePlan(int minute, int difference, int manAdvantage, double strengthEdge) {
        if (difference < 0) {
            if (minute >= 80 && difference >= -2) return Plan.ALL_OUT;
            if (manAdvantage < 0) return minute >= 68 ? Plan.CHASE : Plan.BASE;
            return minute >= 58 || (difference <= -2 && minute >= 44) ? Plan.CHASE : Plan.BASE;
        }
        if (manAdvantage < 0) return Plan.COMPACT;
        if (difference >= 3) return minute >= 55 ? Plan.CONTROL : Plan.BASE;
        if (difference > 0) return minute >= 74 ? Plan.PROTECT : Plan.BASE;
        // Empate: quem é favorito ou tem um a mais arrisca; o azarão segura o ponto.
        if (minute >= 55 && manAdvantage > 0) return Plan.CHASE;
        if (minute >= 74 && strengthEdge >= 3d) return Plan.CHASE;
        if (minute >= 78 && strengthEdge <= -4d) return Plan.PROTECT;
        return Plan.BASE;
    }

    private void makeTacticalSubstitutions(int minute, int difference, List<MatchEvent> events) {
        int limit = minute < INJURY_RESERVE_UNTIL ? MAX_SUBSTITUTIONS - 1 : MAX_SUBSTITUTIONS;
        // No intervalo só mexe quem está perdendo.
        if (minute == 46 && difference >= 0) return;
        for (int made = 0; made < (minute == 46 ? 1 : MAX_PER_WINDOW) && substitutions < limit; made++) {
            int bestSlot = -1;
            Player bestIncoming = null;
            double bestGain = Math.abs(difference) >= 3 ? -4d : 0d;
            for (Map.Entry<Integer, Player> entry : club.getTacticsMap().entrySet()) {
                Player current = entry.getValue();
                // Vaga vazia é expulsão ou lesão sem troca: não pode ser preenchida aqui.
                if (current == null || !current.canPlay() || entry.getKey() == null
                    || introduced.contains(current)) continue;
                String position = AutomaticInjurySubstitutionService.targetPosition(club, entry.getKey(), current);
                if ("GK".equals(position)) continue;
                double staying = matchRating(current, position) - bookingRisk(current, position);
                for (Player candidate : bench) {
                    if (!isAvailable(candidate)) continue;
                    double gain = matchRating(candidate, position) - staying + planFit(position);
                    if (gain > bestGain) {
                        bestGain = gain; bestSlot = entry.getKey(); bestIncoming = candidate;
                    }
                }
            }
            if (bestIncoming == null) return;
            Player outgoing = club.getTacticsMap().get(bestSlot);
            club.assignPlayerToSlot(bestSlot, bestIncoming);
            match.registerSubstitution(outgoing, bestIncoming, minute, club);
            withdrawn.add(outgoing);
            introduced.add(bestIncoming);
            substitutions++;
            events.add(event(minute, "Sai " + outgoing.getName() + ", entra " + bestIncoming.getName()
                + " (" + club.getName() + ").", "SUBSTITUICAO"));
        }
    }

    private boolean isAvailable(Player player) {
        return player != null && player.canPlay() && !withdrawn.contains(player)
            && player.getPrimaryPosition() != null && !player.getPrimaryPosition().isGoalkeeper()
            && !club.getTacticsMap().containsValue(player);
    }

    /** Overall na função, descontando o cansaço que ainda vai pesar até o fim. */
    private static double matchRating(Player player, String position) {
        return player.getEffectiveOverallForPosition(position) - Math.max(0, 85 - player.getFatigue()) * .22d;
    }

    private static double bookingRisk(Player player, String position) {
        return player.getYellowCards() > 0 && !isAttackingPosition(position) ? 3d : 0d;
    }

    private double planFit(String position) {
        boolean attacking = isAttackingPosition(position);
        if (plan == Plan.CHASE || plan == Plan.ALL_OUT) return attacking ? 2d : 0d;
        if (plan == Plan.PROTECT || plan == Plan.COMPACT) return attacking ? 0d : 2d;
        return 0d;
    }

    private static boolean isAttackingPosition(String position) {
        return "ST".equals(position) || "CF".equals(position) || "LW".equals(position)
            || "RW".equals(position) || "CAM".equals(position);
    }

    private int goalDifference() {
        int difference = match.getHomeGoals() - match.getAwayGoals();
        return home ? difference : -difference;
    }

    private int manAdvantage() {
        return club.getStartingXI().size() - opponent().getStartingXI().size();
    }

    private double strengthEdge() {
        return averageOverall(club) - averageOverall(opponent());
    }

    private Club opponent() { return home ? match.getAwayTeam() : match.getHomeTeam(); }

    private static double averageOverall(Club team) {
        return team.getStartingXI().stream().mapToInt(Player::getOverall).average().orElse(0d);
    }

    private MatchEvent event(int minute, String description, String type) {
        return new MatchEvent(minute, description, type, home);
    }

    private static float limit(float value) { return Math.max(0f, Math.min(100f, value)); }
}
