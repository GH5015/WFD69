package io.github.some_example_name.model;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ClubNeedEvaluator {

    private static final int MATCHES_BETWEEN_STRATEGY_REVIEWS = 3;

    public enum TeamPhase {
        CONTENDER,    // Time forte (OVR Alto + Elenco Maduro) -> Busca o título AGORA
        BUYER,        // Time emergente (OVR Médio/Alto + Elenco Jovem) -> Precisa de peças finais
        SELLER,       // Time mediano/estagnado (OVR Médio) -> Aceita vender se a oferta for boa
        REBUILDING    // Time fraco (OVR Baixo) -> Vende veteranos por Picks/Jovens
    }

    /**
     * Calcula o nível de necessidade (1 a 5 estrelas) do clube para cada posição
     */
    public static Map<String, Integer> calculatePositionNeeds(Club club) {
        Map<String, Integer> needs = new HashMap<>();
        String[] positions = {
            "GK", "CB", "LB", "RB", "LWB", "RWB",
            "CDM", "CM", "CAM", "LW", "RW", "CF", "ST"
        };

        for (String pos : positions) {
            List<Player> posPlayers = club.getSquad().stream()
                .filter(p -> p.getPosition().equals(pos))
                .sorted((a, b) -> Integer.compare(b.getOverall(), a.getOverall()))
                .collect(Collectors.toList());

            if (posPlayers.isEmpty()) {
                needs.put(pos, 5); // Urgência máxima: posição vazia
                continue;
            }

            int topOvr = posPlayers.get(0).getOverall();
            int count = posPlayers.size();

            // Avalia carência com base na qualidade do titular e profundidade do banco
            if (topOvr >= 86 && count >= 2) {
                needs.put(pos, 1); // Carência nula / Excesso de qualidade
            } else if (topOvr >= 82) {
                needs.put(pos, 2);
            } else if (topOvr >= 76) {
                needs.put(pos, 3);
            } else if (topOvr >= 70) {
                needs.put(pos, 4);
            } else {
                needs.put(pos, 5); // Urgência extrema
            }
        }
        return needs;
    }

    /** Posições que o clube realmente procura; alas e segundo atacante só contam sem o titular equivalente. */
    public static List<String> topNeeds(Club club, int limit) {
        Map<String, Integer> needs = calculatePositionNeeds(club);
        List<String> wanted = new ArrayList<>();
        for (String position : new String[] {"GK", "CB", "LB", "RB", "CDM", "CM", "CAM", "LW", "RW", "ST"}) {
            boolean empty = club.getSquad().stream().noneMatch(player -> player.getPosition().equals(position));
            boolean covered = empty && ("CAM".equals(position) && needs.get("CM") <= 3
                || "CDM".equals(position) && needs.get("CM") <= 3
                || "LB".equals(position) && needs.get("LWB") <= 3 || "RB".equals(position) && needs.get("RWB") <= 3
                || "ST".equals(position) && needs.get("CF") <= 3);
            if (needs.get(position) >= 4 && !covered) wanted.add(position);
        }
        wanted.sort((first, second) -> Integer.compare(needs.get(second), needs.get(first)));
        return new ArrayList<>(wanted.subList(0, Math.min(limit, wanted.size())));
    }

    /**
     * Recalcula a carência da posição sem contar o atleta que está sendo
     * negociado. Isso impede que um titular de elite barateie a própria saída
     * apenas porque, com ele no elenco, a posição parecia bem servida.
     */
    public static int calculateNeedAfterRemoving(Club club, Player outgoingPlayer) {
        if (club == null || outgoingPlayer == null || club.getSquad() == null) return 5;

        List<Player> remaining = club.getSquad().stream()
            .filter(player -> player != outgoingPlayer)
            .filter(player -> player.getPosition().equals(outgoingPlayer.getPosition()))
            .sorted((first, second) -> Integer.compare(second.getOverall(), first.getOverall()))
            .collect(Collectors.toList());

        if (remaining.isEmpty()) return 5;

        int replacementOverall = remaining.get(0).getOverall();
        int depth = remaining.size();
        if (replacementOverall >= 86 && depth >= 2) return 1;
        if (replacementOverall >= 82) return 2;
        if (replacementOverall >= 76) return 3;
        if (replacementOverall >= 70) return 4;
        return 5;
    }

    /**
     * Retorna a última estratégia consolidada da franquia. Clubes ainda não
     * vinculados a uma liga recebem uma leitura instantânea do elenco.
     */
    public static TeamPhase getTeamPhase(Club club) {
        TeamPhase stored = parseStoredPhase(club);
        return stored != null ? stored : assessTeamPhase(null, club);
    }

    /**
     * Reavalia automaticamente o momento do clube ao longo da carreira. Uma
     * revisão ocorre no começo de cada temporada e a cada três jogos do clube;
     * isso deixa a IA reagir à campanha sem trocar de direção após um tropeço.
     */
    public static TeamPhase getTeamPhase(League league, Club club) {
        return refreshTeamPhase(league, club, false);
    }

    public static TeamPhase refreshTeamPhase(League league, Club club, boolean force) {
        if (club == null || club.getSquad() == null || club.getSquad().isEmpty()) {
            return TeamPhase.REBUILDING;
        }

        if (league == null) return assessTeamPhase(null, club);

        int season = league.getCurrentSeason();
        int matches = matchesPlayed(league, club);
        TeamPhase stored = parseStoredPhase(club);
        boolean due = force || stored == null
            || club.getMarketStrategySeason() != season
            || matches >= club.getMarketStrategyMatches() + MATCHES_BETWEEN_STRATEGY_REVIEWS;
        if (!due) return stored;

        TeamPhase assessed = assessTeamPhase(league, club);
        club.updateMarketStrategy(assessed.name(), season, matches);
        return assessed;
    }

    public static void refreshLeagueStrategies(League league, boolean force) {
        if (league == null || league.getClubs() == null) return;
        for (Club club : league.getClubs()) refreshTeamPhase(league, club, force);
    }

    /**
     * Combina elenco, momento esportivo, idade/potencial, caixa, teto salarial,
     * contratos e capital de Draft. O maior placar define a direção estratégica.
     */
    private static TeamPhase assessTeamPhase(League league, Club club) {
        if (club == null || club.getSquad() == null || club.getSquad().isEmpty()) {
            return TeamPhase.REBUILDING;
        }

        List<Player> core = new ArrayList<>(club.getSquad());
        core.sort((first, second) -> Integer.compare(second.getOverall(), first.getOverall()));
        if (core.size() > 11) core = new ArrayList<>(core.subList(0, 11));

        double top11Overall = core.stream().mapToInt(Player::getOverall).average().orElse(70d);
        double top11Age = core.stream().mapToInt(Player::getAge).average().orElse(25d);
        double youngUpside = club.getSquad().stream()
            .filter(player -> player.getAge() <= 24)
            .mapToInt(player -> Math.max(0, player.getPotential() - player.getOverall()))
            .average().orElse(0d);

        int season = league != null ? league.getCurrentSeason() : club.getCurrentYear();
        int matches = league != null ? matchesPlayed(league, club) : 0;
        double performance = calculatePerformanceScore(league, club, matches);
        double strength = clamp((top11Overall - 69d) * 100d / 17d);
        double youth = clamp((29d - top11Age) * 100d / 7d + youngUpside * 1.8d);
        double experience = clamp((top11Age - 23d) * 100d / 7d);
        double reputation = clamp((club.getReputation() - 60d) * 100d / 35d);
        double finance = calculateFinancialFlexibility(club);
        double financialPressure = 100d - finance;
        double picks = calculateDraftCapital(club, season);
        double expiringVeterans = calculateExpiringVeteranScore(club, season);
        double middleStrength = clamp(100d - Math.abs(strength - 52d) * 2d);

        double contender = strength * .48d + performance * .28d
            + reputation * .12d + experience * .12d;
        double buyer = strength * .34d + performance * .20d + finance * .22d
            + youth * .14d + reputation * .10d;
        double seller = (100d - performance) * .28d + experience * .20d
            + financialPressure * .20d + expiringVeterans * .16d + middleStrength * .16d;
        double rebuilding = (100d - strength) * .34d + (100d - performance) * .20d
            + youth * .18d + picks * .16d + finance * .12d;

        // Restrições estruturais evitam classificações incoerentes apenas por
        // um fator extremo (por exemplo, time fraco virar contender pela campanha curta).
        if (strength < 62d) contender -= 24d;
        if (strength < 42d) buyer -= 18d;
        if (finance < 18d) buyer -= 18d;
        if (strength > 78d && (matches < 4 || performance >= 54d)) contender += 10d;
        if (matches >= 6 && performance < 34d) {
            seller += experience >= 55d ? 12d : 3d;
            rebuilding += youth >= 55d ? 12d : 4d;
        }
        if (club.getLossStreak() >= 4) {
            seller += 8d;
            rebuilding += 5d;
        } else if (club.getWinStreak() >= 4) {
            contender += 7d;
            buyer += 5d;
        }

        // Uma equipe competitiva em queda não é reconstrução: ela liquida
        // contratos/veteranos para abrir a próxima janela. A combinação exige
        // campanha ruim e pressão patrimonial, nunca apenas três derrotas.
        if (matches >= 3 && performance < 28d && strength >= 55d
            && (financialPressure >= 65d || expiringVeterans >= 60d)) {
            return TeamPhase.SELLER;
        }

        TeamPhase result = TeamPhase.CONTENDER;
        double best = contender;
        if (buyer > best) { result = TeamPhase.BUYER; best = buyer; }
        if (seller > best) { result = TeamPhase.SELLER; best = seller; }
        if (rebuilding > best) result = TeamPhase.REBUILDING;
        return result;
    }

    private static double calculatePerformanceScore(League league, Club club, int matches) {
        if (league == null || matches < 3) return 50d;
        List<StandingsRow> standings = league.getFullStandings(club.getConference());
        StandingsRow clubRow = null;
        int rank = 0;
        for (int index = 0; index < standings.size(); index++) {
            if (standings.get(index).club == club) {
                clubRow = standings.get(index);
                rank = index;
                break;
            }
        }
        if (clubRow == null || clubRow.matches == 0) return 50d;
        double pointsPerGame = clubRow.points / (double) clubRow.matches;
        double resultScore = clamp(pointsPerGame * 100d / 2.35d);
        double rankScore = standings.size() <= 1 ? 50d
            : 100d * (standings.size() - 1 - rank) / (standings.size() - 1d);
        return resultScore * .68d + rankScore * .32d;
    }

    private static double calculateFinancialFlexibility(Club club) {
        ClubFinance finance = club.getFinance();
        double cash = clamp((finance.getBalance() / LeagueEconomy.index() + 2_000_000d) * 100d / 42_000_000d);
        double hardCapRoom = clamp(finance.getAvailableHardCapSpace() * 100d
            / Math.max(1d, finance.getHardCap() * .35d));
        return cash * .55d + hardCapRoom * .45d;
    }

    private static double calculateDraftCapital(Club club, int season) {
        if (club.getDraftPicks() == null) return 0d;
        double score = 0d;
        for (DraftPick pick : club.getDraftPicks()) {
            if (pick == null || !pick.isAvailableForTrade(season) || pick.getCurrentOwner() != club) continue;
            int yearsAway = Math.max(1, pick.getYear() - season);
            double timeWeight = yearsAway == 1 ? 1d : yearsAway == 2 ? .65d : .35d;
            if (pick.getRound() == 1) {
                score += 32d * timeWeight;
                if (pick.getProjectedPosition() <= 10) score += 9d * timeWeight;
            } else if (pick.getRound() == 2) {
                score += 12d * timeWeight;
            }
        }
        return clamp(score);
    }

    private static double calculateExpiringVeteranScore(Club club, int season) {
        int veterans = 0;
        int expiring = 0;
        for (Player player : club.getSquad()) {
            if (player.getAge() < 28) continue;
            veterans++;
            if (player.getRemainingContractYears(season) <= 1) expiring++;
        }
        return veterans == 0 ? 0d : clamp(expiring * 100d / veterans);
    }

    private static int matchesPlayed(League league, Club club) {
        if (league == null || club == null) return 0;
        for (StandingsRow row : league.getFullStandings(null)) {
            if (row.club == club) return row.matches;
        }
        return 0;
    }

    private static TeamPhase parseStoredPhase(Club club) {
        if (club == null || club.getMarketStrategy().isEmpty()) return null;
        try {
            return TeamPhase.valueOf(club.getMarketStrategy());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static double clamp(double value) {
        return Math.max(0d, Math.min(100d, value));
    }
}
