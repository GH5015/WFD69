package io.github.some_example_name.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Evolução anual da identidade tática dos clubes da IA. O treinador puxa o time
 * para a própria especialidade; sem uma especialidade tática, vale o perfil do
 * elenco. Treinador novo ou temporada ruim aceleram a mudança. A liga como um
 * todo conserva a média e a variedade de estilos. O clube do usuário nunca é
 * alterado.
 */
public final class AiTacticalIdentityService {
    private static final float SAME_COACH = .15f;
    private static final float NEW_COACH = .50f;
    private static final float POOR_SEASON = .15f;
    private static final double POOR_POINTS_PER_MATCH = 1d;
    private static final int COACH_SIGNATURE_RANGE = 14;
    private static final int YEARS_PER_CYCLE = 3;
    /** Média e desvio dos estilos de 1969: ritmo, mentalidade, passe, amplitude e pressão. */
    private static final double[] LEAGUE_STYLE = {60d, 60d, 46d, 61d, 67d};
    private static final double[] LEAGUE_VARIETY = {10d, 24d, 15d, 14d, 9d};
    /** Limites anuais, para que saves já padronizados recuperem a variedade aos poucos. */
    private static final double MAX_YEARLY_STRETCH = 1.35d;
    private static final double MAX_YEARLY_SHIFT = 4d;
    /** Os alvos dos treinadores podem ser ampliados mais, porque o clube só se aproxima deles. */
    private static final double MAX_TARGET_STRETCH = 2.5d;
    private static final double MAX_TARGET_SHIFT = 20d;
    private static final float MIN_STYLE = 15f;
    private static final float MAX_STYLE = 85f;
    /** Com poucos clubes a média da liga não diz nada. */
    private static final int MIN_CLUBS = 8;

    private AiTacticalIdentityService() { }

    /** Chamado na virada do ano, depois da comissão técnica e antes de limpar a agenda. */
    public static void evolve(League league) {
        if (league == null) return;
        double[] leagueProfile = averageProfile(league.getClubs());
        List<Club> evolved = new ArrayList<>();
        List<float[]> styles = new ArrayList<>();
        List<float[]> targets = new ArrayList<>();
        List<Float> steps = new ArrayList<>();
        for (Club club : league.getClubs()) {
            StaffMember coach = club.getStaffMember(StaffRole.COACH);
            String coachName = coach == null ? null : coach.getName();
            String previous = club.getTacticalCoachName();
            club.setTacticalCoachName(coachName);
            if (club.isUserControlled()) continue;
            // Saves antigos não sabem quem era o treinador: conta como continuidade.
            boolean newCoach = previous != null && !previous.equals(coachName);
            evolved.add(club);
            targets.add(target(club, coach, leagueProfile, league.getCurrentSeason()));
            steps.add((newCoach ? NEW_COACH : SAME_COACH) + (hadPoorSeason(league, club) ? POOR_SEASON : 0f));
        }
        preserveVariety(targets, MAX_TARGET_STRETCH, MAX_TARGET_SHIFT);
        for (int index = 0; index < evolved.size(); index++) {
            Club club = evolved.get(index);
            float[] style = {club.getTempo(), club.getMentalityValue(), club.getPassing(), club.getWidth(), club.getPressure()};
            for (int axis = 0; axis < style.length; axis++) {
                style[axis] = approach(style[axis], targets.get(index)[axis], steps.get(index));
            }
            styles.add(style);
        }
        preserveVariety(styles, MAX_YEARLY_STRETCH, MAX_YEARLY_SHIFT);
        for (int index = 0; index < evolved.size(); index++) {
            Club club = evolved.get(index);
            float[] style = styles.get(index);
            club.setTempo(style[0]);
            club.setMentalityValue(style[1]);
            club.setPassing(style[2]);
            club.setWidth(style[3]);
            club.setPressure(style[4]);
        }
    }

    /**
     * Os alvos são moderados e mudam com frequência; somados ano após ano, eles
     * levariam todos ao mesmo meio-termo cauteloso e a liga perderia gols. Aqui
     * cada clube se afasta da média na proporção em que já era diferente.
     */
    private static void preserveVariety(List<float[]> styles, double maxStretch, double maxShift) {
        if (styles.size() < MIN_CLUBS) return;
        for (int axis = 0; axis < LEAGUE_STYLE.length; axis++) {
            double mean = 0d, variance = 0d;
            for (float[] style : styles) mean += style[axis] / styles.size();
            for (float[] style : styles) variance += Math.pow(style[axis] - mean, 2d) / styles.size();
            double stretch = LEAGUE_VARIETY[axis] / Math.max(1d, Math.sqrt(variance));
            stretch = Math.max(1d, Math.min(maxStretch, stretch));
            double shift = Math.max(-maxShift, Math.min(maxShift, LEAGUE_STYLE[axis] - mean));
            for (float[] style : styles) {
                double value = mean + shift + (style[axis] - mean) * stretch;
                style[axis] = (float) Math.max(MIN_STYLE, Math.min(MAX_STYLE, value));
            }
        }
    }

    /** Ritmo, mentalidade, passe, amplitude e pressão. */
    private static float[] target(Club club, StaffMember coach, double[] leagueProfile, int year) {
        float[] target = specialtyPlan(coach == null ? null : coach.getSpecialty());
        if (target == null) target = squadPlan(profile(club.getSquad()), leagueProfile);
        // Assinatura do treinador, revista a cada ciclo: especialistas iguais não
        // jogam idêntico, e quem fica muitos anos também se reinventa.
        int seed = (coach == null ? 0 : coach.getName().hashCode()) + year / YEARS_PER_CYCLE * 7919;
        for (int index = 0; index < target.length; index++) {
            seed = seed * 31 + 17;
            target[index] += Math.floorMod(seed, COACH_SIGNATURE_RANGE * 2 + 1) - COACH_SIGNATURE_RANGE;
        }
        return target;
    }

    private static float[] specialtyPlan(String specialty) {
        if (specialty == null) return null;
        String text = specialty.toLowerCase(Locale.ROOT);
        if (text.contains("posse")) return new float[] {46f, 60f, 20f, 60f, 62f};
        if (text.contains("futebol total")) return new float[] {72f, 74f, 26f, 78f, 78f};
        if (text.contains("contra-ataque")) return new float[] {68f, 36f, 74f, 62f, 42f};
        if (text.contains("ofensivo")) return new float[] {66f, 78f, 36f, 70f, 62f};
        if (text.contains("direto")) return new float[] {64f, 54f, 80f, 54f, 66f};
        if (text.contains("defensiv")) return new float[] {42f, 28f, 50f, 42f, 50f};
        if (text.contains("pressão") || text.contains("intensidade")) return new float[] {74f, 64f, 45f, 58f, 84f};
        if (text.contains("transiç") || text.contains("vertical")) return new float[] {72f, 66f, 68f, 66f, 56f};
        if (text.contains("equilíbrio")) return new float[] {50f, 50f, 48f, 50f, 50f};
        return null;
    }

    /**
     * Compara o elenco com a média da liga: o que o clube tem de diferente vira
     * estilo. Um alvo absoluto levaria todos ao mesmo meio-termo com o tempo.
     */
    private static float[] squadPlan(double[] squad, double[] league) {
        double attackLean = squad[0] - league[0];
        double passing = squad[1] - league[1];
        double physical = squad[2] - league[2];
        return new float[] {
            bounded(56d + physical * 4d + attackLean * 1.5d),
            bounded(54d + attackLean * 8d),
            bounded(48d - passing * 5d),
            bounded(56d + attackLean * 4d),
            bounded(58d + physical * 5d)
        };
    }

    /** Vantagem do ataque sobre a defesa, passe e físico médios. */
    private static double[] profile(List<Player> squad) {
        return new double[] {
            average(squad, true) - average(squad, false),
            squad.stream().mapToInt(player -> player.getTechnicalAttributes().getPasse()).average().orElse(65d),
            squad.stream().mapToInt(player -> player.getTechnicalAttributes().getFisico()).average().orElse(65d)
        };
    }

    private static double[] averageProfile(List<Club> clubs) {
        double[] total = new double[3];
        for (Club club : clubs) {
            double[] profile = profile(club.getSquad());
            for (int index = 0; index < total.length; index++) total[index] += profile[index] / clubs.size();
        }
        return total;
    }

    private static double average(List<Player> squad, boolean attackers) {
        return squad.stream()
            .filter(player -> player.getPrimaryPosition() != null && !player.getPrimaryPosition().isGoalkeeper())
            .filter(player -> attackers ? isAttacker(player) : player.getPrimaryPosition().name().endsWith("B"))
            .mapToInt(Player::getOverall).average().orElse(70d);
    }

    private static boolean isAttacker(Player player) {
        String position = player.getPrimaryPosition().name();
        return "ST".equals(position) || "CF".equals(position) || "LW".equals(position)
            || "RW".equals(position) || "CAM".equals(position);
    }

    static boolean hadPoorSeason(League league, Club club) {
        return pointsPerMatch(league.getSchedule(), club) < POOR_POINTS_PER_MATCH;
    }

    private static double pointsPerMatch(List<Match> schedule, Club club) {
        int matches = 0, points = 0;
        for (Match match : schedule) {
            boolean home = match.getHomeTeam() == club;
            if (!match.isPlayed() || (!home && match.getAwayTeam() != club)) continue;
            int difference = home ? match.getHomeGoals() - match.getAwayGoals()
                : match.getAwayGoals() - match.getHomeGoals();
            matches++;
            points += difference > 0 ? 3 : difference == 0 ? 1 : 0;
        }
        return matches == 0 ? 3d : points / (double) matches;
    }

    private static float approach(float current, float target, float step) {
        return Math.max(5f, Math.min(95f, current + (target - current) * step));
    }

    private static float bounded(double value) { return (float) Math.max(15d, Math.min(85d, value)); }
}
