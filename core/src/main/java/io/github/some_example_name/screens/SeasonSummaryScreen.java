package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayoffSeries;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.ConfettiBurst;
import io.github.some_example_name.utils.LineChart;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A história do ano antes da offseason: onde terminou, como chegou lá e quem fez a diferença. */
public class SeasonSummaryScreen implements Screen {
    private final Main game;
    private final Club club;
    private final Stage stage = new Stage(new ResponsiveViewport());
    /** Calculado somente a partir dos jogos do ano que acabou. */
    private final SeasonClubStatistics statistics;
    private final Texture clubLogo;
    private final Texture uniform;
    private final Drawable shirt;
    private final Color accent;
    private final int finalPosition;
    private final String playoffs;

    public SeasonSummaryScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        clubLogo = loadLogo();
        uniform = ClubUniformAssets.load(ClubUniformAssets.forClub(club));
        shirt = ClubUniformAssets.drawable(uniform);
        accent = ClubColors.of(club).accent;
        statistics = SeasonClubStatistics.forClub(game.league.getSchedule(), club, game.league.getCurrentSeason());
        finalPosition = getFinalPosition();
        playoffs = playoffResult();
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refresh();
        if (isMemorable() && Motion.isEnabled()) {
            ClubColors colors = ClubColors.of(club);
            ConfettiBurst confetti = new ConfettiBurst(170, stage.getWidth() * .9f, colors.shirt, colors.trim, colors.accent, StyleFactory.GOLD);
            confetti.setPosition(stage.getWidth() * .05f, 0f);
            stage.addActor(confetti);
        }
    }

    private boolean isMemorable() { return getChampion() == club || finalPosition <= 3; }

    private void refresh() {
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = new Table();
        page.setFillParent(true);
        page.top().pad(60f, 40f, 20f, 40f);
        page.add(createHero()).growX().height(264f).padBottom(12f).row();
        Table middle = new Table();
        middle.add(createJourney()).grow().minWidth(0f).padRight(12f);
        middle.add(createMoments()).width(600f).growY();
        page.add(middle).grow().minHeight(0f).padBottom(12f).row();
        Table bottom = new Table();
        bottom.add(createStars()).grow().minWidth(0f).padRight(12f);
        bottom.add(createVerdict()).width(600f).growY();
        page.add(bottom).growX().height(252f).padBottom(14f).row();
        page.add(createActions()).growX().height(56f);
        root.add(page);
    }

    // ---------------------------------------------------------------- manchete

    private Table createHero() {
        Table hero = new Table();
        hero.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(accent, .20f), accent));
        hero.pad(14f, 26f, 14f, 30f);
        if (clubLogo != null) {
            Image logo = new Image(new TextureRegionDrawable(clubLogo));
            logo.setScaling(Scaling.fit);
            hero.add(logo).size(236f).padRight(18f);
        }
        Table story = new Table();
        story.left();
        Label season = ScreenUI.createBoldValue(game.skin, club.getName().toUpperCase() + "  •  TEMPORADA " + game.league.getCurrentSeason(),
            StyleFactory.TEXT_SECONDARY, Align.left);
        story.add(season).left().row();
        Label headline = new Label(headline(), game.skin, "font-title");
        headline.setFontScale(1.3f);
        headline.setColor(StyleFactory.GOLD);
        headline.setEllipsis(true);
        story.add(headline).growX().minWidth(0f).left().padTop(4f).row();
        Label detail = ScreenUI.createSubtitle(game.skin, detail());
        detail.setFontScale(ScreenUI.TEXT_HEADING);
        detail.setColor(StyleFactory.TEXT_PRIMARY);
        detail.setWrap(true);
        story.add(detail).growX().minWidth(0f).left().padTop(6f).padBottom(14f).row();
        Table record = new Table();
        record.left();
        number(record, "VITÓRIAS", statistics.wins, ScreenUI.SUCCESS);
        number(record, "EMPATES", statistics.draws, StyleFactory.SOFT_YELLOW);
        number(record, "DERROTAS", statistics.losses, ScreenUI.DANGER);
        number(record, "GOLS FEITOS", statistics.goalsFor, StyleFactory.TEXT_PRIMARY);
        number(record, "GOLS SOFRIDOS", statistics.goalsAgainst, StyleFactory.TEXT_PRIMARY);
        story.add(record).left();
        hero.add(story).grow().minWidth(0f);
        Motion.reveal(headline, .25f);
        Motion.reveal(detail, .55f);

        Table place = new Table();
        Label position = new Label("", game.skin, "font-title");
        position.setFontScale(2.6f);
        position.setColor(StyleFactory.TEXT_PRIMARY);
        Motion.countUp(position, "", finalPosition, "º", .15f);
        place.add(ScreenUI.createSubtitle(game.skin, "POSIÇÃO FINAL")).row();
        place.add(position).height(130f).row();
        place.add(ScreenUI.createSubtitle(game.skin, "de " + game.league.getClubs().size() + " clubes")).row();
        place.add(ScreenUI.createBadge(game.skin, playoffs, playoffs.equals("CAMPEÃO") ? StyleFactory.DARK_GOLD : StyleFactory.TRACK))
            .height(32f).padTop(10f);
        hero.add(place).width(320f);
        return hero;
    }

    private void number(Table row, String name, int value, Color color) {
        Table box = new Table();
        Label number = new Label("", game.skin, "font-title");
        number.setFontScale(ScreenUI.TEXT_TITLE);
        number.setColor(color);
        Motion.countUp(number, "", value, "", .3f);
        box.add(number).left().row();
        box.add(ScreenUI.createSubtitle(game.skin, name)).left();
        row.add(box).left().padRight(38f);
    }

    private String headline() {
        int clubs = game.league.getClubs().size();
        if (getChampion() == club) return "CAMPEÕES DA WFL!";
        if (playoffs.equals("VICE-CAMPEÃO")) return "A UM PASSO DA GLÓRIA";
        if (game.league.getConferenceChampion(club.getConference()) == club) return "CAMPEÕES DA CONFERÊNCIA " + club.getConference().toUpperCase(new java.util.Locale("pt", "BR"));
        if (!playoffs.equals("FORA DOS PLAYOFFS")) return "TEMPORADA DE PLAYOFFS";
        if (finalPosition <= clubs / 2) return "FALTOU POUCO";
        return finalPosition <= clubs * 3 / 4 ? "UM ANO DE LIÇÕES" : "UM ANO PARA VIRAR A PÁGINA";
    }

    private String detail() {
        if (getChampion() == club) return "O nome do clube está gravado na história da liga.";
        if (playoffs.equals("VICE-CAMPEÃO")) return "A final escapou, mas ninguém esquece a campanha.";
        if (!playoffs.equals("FORA DOS PLAYOFFS")) return "O time esteve entre os melhores e quer ir mais longe.";
        if (statistics.maxUnbeatenStreak >= 7) return "A sequência de " + statistics.maxUnbeatenStreak + " jogos sem perder mostrou o caminho.";
        return "A offseason é a chance de montar um time melhor.";
    }

    // ---------------------------------------------------------------- caminhada

    /** Posição na tabela depois de cada jogo do clube na fase regular. */
    private Table createJourney() {
        List<Integer> path = positionPath();
        Table panel = panel("A CAMINHADA NA TABELA", path.isEmpty() ? "" : "Melhor posição: "
            + path.stream().mapToInt(Integer::intValue).min().getAsInt() + "º");
        if (path.size() < 2) {
            panel.add(ScreenUI.createSubtitle(game.skin, "Sem jogos suficientes para o gráfico.")).expand();
            return panel;
        }
        List<Integer> points = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int index = 0; index < path.size(); index++) {
            // Primeiro lugar fica no alto do gráfico.
            points.add(100 - path.get(index));
            labels.add("Jogo " + (index + 1));
        }
        panel.add(new LineChart(game.skin, points, labels, 6d, accent, value -> 100 - Math.round(value) + "º")).grow();
        return panel;
    }

    private List<Integer> positionPath() {
        Map<Club, int[]> table = new HashMap<>();
        for (Club item : game.league.getClubs()) table.put(item, new int[3]);
        List<Integer> path = new ArrayList<>();
        for (Match match : game.league.getSchedule()) {
            if (!match.isPlayed() || match.isPlayoffs()) continue;
            int[] home = table.get(match.getHomeTeam()), away = table.get(match.getAwayTeam());
            if (home == null || away == null) continue;
            int margin = match.getHomeGoals() - match.getAwayGoals();
            home[0] += margin > 0 ? 3 : margin == 0 ? 1 : 0;
            away[0] += margin < 0 ? 3 : margin == 0 ? 1 : 0;
            home[1] += margin;
            away[1] -= margin;
            home[2] += match.getHomeGoals();
            away[2] += match.getAwayGoals();
            if (match.getHomeTeam() != club && match.getAwayTeam() != club) continue;
            int[] own = table.get(club);
            int position = 1;
            for (int[] other : table.values()) {
                if (other[0] > own[0] || other[0] == own[0] && (other[1] > own[1] || other[1] == own[1] && other[2] > own[2])) position++;
            }
            path.add(position);
        }
        return path;
    }

    // ---------------------------------------------------------------- momentos

    private Table createMoments() {
        Table panel = panel("MOMENTOS DO ANO", "");
        Match best = null, worst = null;
        for (Match match : game.league.getSchedule()) {
            if (!match.isPlayed() || match.getHomeTeam() != club && match.getAwayTeam() != club) continue;
            if (margin(match) > 0 && (best == null || margin(match) > margin(best))) best = match;
            if (margin(match) < 0 && (worst == null || margin(match) < margin(worst))) worst = match;
        }
        moment(panel, "A MAIOR VITÓRIA", best == null ? "Nenhuma vitória" : describe(best), best == null ? "-" : score(best), ScreenUI.SUCCESS);
        moment(panel, "O DIA MAIS DIFÍCIL", worst == null ? "Nenhuma derrota" : describe(worst), worst == null ? "-" : score(worst), ScreenUI.DANGER);
        moment(panel, "MAIOR INVENCIBILIDADE", "Jogos seguidos sem perder", String.valueOf(statistics.maxUnbeatenStreak), StyleFactory.SOFT_YELLOW);
        return panel;
    }

    private int margin(Match match) {
        int margin = match.getHomeGoals() - match.getAwayGoals();
        return match.getHomeTeam() == club ? margin : -margin;
    }

    private String score(Match match) {
        return match.getHomeTeam() == club ? match.getHomeGoals() + " - " + match.getAwayGoals() : match.getAwayGoals() + " - " + match.getHomeGoals();
    }

    private String describe(Match match) {
        boolean home = match.getHomeTeam() == club;
        return (home ? match.getAwayTeam() : match.getHomeTeam()).getName() + (home ? ", em casa" : ", fora de casa");
    }

    private void moment(Table panel, String title, String text, String value, Color color) {
        Table row = ScreenUI.createSubtlePanel();
        row.pad(6f, 16f, 6f, 18f);
        Table copy = new Table();
        copy.add(ScreenUI.createSubtitle(game.skin, title)).left().row();
        Label name = ScreenUI.createBoldValue(game.skin, text, StyleFactory.TEXT_PRIMARY, Align.left);
        name.setEllipsis(true);
        copy.add(name).growX().minWidth(0f).padTop(3f);
        row.add(copy).growX().minWidth(0f).padRight(12f);
        Label amount = new Label(value, game.skin, "font-title");
        amount.setFontScale(ScreenUI.TEXT_TITLE);
        amount.setColor(color);
        row.add(amount);
        panel.add(Motion.cascade(row)).grow().uniformY().minHeight(0f).padBottom(8f).row();
    }

    // ---------------------------------------------------------------- destaques

    private Table createStars() {
        Table panel = panel("QUEM FEZ A DIFERENÇA", "");
        Table row = new Table();
        star(row, "ARTILHEIRO", statistics.goals, "gol", "gols");
        star(row, "GARÇOM", statistics.assists, "assistência", "assistências");
        star(row, "PRESENÇA CONSTANTE", statistics.appearances, "jogo", "jogos");
        panel.add(row).grow();
        return panel;
    }

    private void star(Table row, String title, Map<Player, Integer> values, String one, String many) {
        Player player = SeasonClubStatistics.leader(values);
        int amount = player == null ? 0 : values.get(player);
        Table card = ScreenUI.createSubtlePanel();
        card.pad(8f, 10f, 8f, 12f);
        Stack jersey = new Stack();
        Image image = new Image(shirt);
        image.setScaling(Scaling.fit);
        jersey.add(image);
        if (player != null) {
            Label number = new Label(String.valueOf(player.getSquadNumber()), game.skin, "font-title");
            number.setFontScale(ScreenUI.TEXT_VALUE);
            number.setColor(Color.WHITE);
            Table chest = new Table();
            // Abaixo do patrocinador, para um não cobrir o outro.
            chest.bottom().add(number).padBottom(18f);
            jersey.add(chest);
        }
        card.add(jersey).size(120f, 132f).padRight(8f);
        Table copy = new Table();
        copy.add(ScreenUI.createSubtitle(game.skin, title)).left().row();
        Label name = ScreenUI.createBoldValue(game.skin, player == null ? "Sem registros" : player.getName(), StyleFactory.TEXT_PRIMARY, Align.left);
        name.setWrap(true);
        copy.add(name).growX().minWidth(0f).left().padTop(4f).padBottom(6f).row();
        Label value = new Label(String.valueOf(amount), game.skin, "font-title");
        value.setFontScale(ScreenUI.TEXT_TITLE);
        value.setColor(StyleFactory.GOLD);
        copy.add(value).left().row();
        copy.add(ScreenUI.createSubtitle(game.skin, amount == 1 ? one : many)).left();
        card.add(copy).growX().minWidth(0f);
        row.add(Motion.cascade(card)).grow().uniformX().space(10f);
    }

    // ---------------------------------------------------------------- diretoria e caixa

    private Table createVerdict() {
        int score = club.getFinalBoardScore();
        Color color = score >= 65 ? ScreenUI.SUCCESS : score >= 50 ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER;
        Table panel = panel("A DIRETORIA AVALIOU", score + " / 100");
        panel.add(ScreenUI.createBlockProgress(game.skin, score, 30, color)).growX().height(13f).padBottom(8f).row();
        Label verdict = ScreenUI.createBoldValue(game.skin, score >= 65 ? "Trabalho aprovado para o próximo ciclo."
            : score >= 50 ? "Você continua, com cobrança por mais." : "O próximo ano começa sob pressão.", color, Align.left);
        panel.add(verdict).left().padBottom(8f).row();
        ClubFinance finance = club.getFinance();
        long result = finance.getTotalAnnualRevenue() - finance.getTotalMonthlyExpenses() * 12L + finance.getLastSolidarityAdjustment();
        int change = club.getLastReputationChange();
        line(panel, "Resultado financeiro estimado", Money.signed(result), result >= 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER);
        line(panel, "Reputação", club.describeReputation(), change > 0 ? ScreenUI.SUCCESS : change < 0 ? ScreenUI.DANGER : StyleFactory.TEXT_PRIMARY);
        int expiring = countExpiringContracts();
        line(panel, "Contratos para resolver", String.valueOf(expiring), expiring > 0 ? ScreenUI.WARNING : ScreenUI.SUCCESS);
        return panel;
    }

    private void line(Table panel, String name, String value, Color color) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, name)).left().expandX();
        row.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right();
        panel.add(row).growX().expandY().row();
    }

    private Table panel(String title, String detail) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(12f, 18f, 12f, 18f);
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, title)).left().expandX();
        heading.add(ScreenUI.createBoldValue(game.skin, detail, StyleFactory.SOFT_YELLOW, Align.right)).right();
        panel.add(heading).growX().padBottom(8f).row();
        return panel;
    }

    private Table createActions() {
        Table actions = new Table();
        TextButton standings = ScreenUI.createSecondaryButton(game.skin, "VER TABELA FINAL");
        standings.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new StandingsScreen(game, club)); }
        });
        TextButton enter = ScreenUI.createPrimaryButton(game.skin, "VER PRÊMIOS DA WFL");
        enter.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new WflAwardsScreen(game, club)); }
        });
        actions.add(standings).width(280f).height(50f).left().expandX();
        actions.add(enter).width(440f).height(54f).right();
        return actions;
    }

    private int getFinalPosition() {
        List<StandingsRow> rows = game.league.getFullStandings(null);
        for (int index = 0; index < rows.size(); index++) if (rows.get(index).club == club) return index + 1;
        return game.league.getClubs().size();
    }

    private Club getChampion() {
        for (PlayoffSeries series : game.league.getPlayoffSeries()) if ("F".equals(series.getId())) return series.getWinner();
        return null;
    }

    /** A fase mais longe que o clube alcançou. */
    private String playoffResult() {
        String result = "FORA DOS PLAYOFFS";
        int furthest = 0;
        for (PlayoffSeries series : game.league.getPlayoffSeries()) {
            if (series.getFirstSeed() != club && series.getSecondSeed() != club) continue;
            String id = series.getId();
            int stage = "F".equals(id) ? 4 : id.startsWith("SF") ? 3 : id.startsWith("QF") ? 2 : 1;
            if (stage <= furthest) continue;
            furthest = stage;
            result = stage == 4 ? series.getWinner() == club ? "CAMPEÃO" : "VICE-CAMPEÃO"
                : stage == 3 ? "SEMIFINALISTA" : stage == 2 ? "QUARTAS DE FINAL" : "PLAY-IN";
        }
        return result;
    }

    private int countExpiringContracts() {
        int count = 0, year = game.league.getCurrentSeason();
        for (Player player : club.getSquad()) if (player.getRemainingContractYears(year) <= 1) count++;
        return count;
    }

    /**
     * Os totais de Club são históricos por definição (servem à aba História).
     * A tela de fechamento, porém, precisa enxergar apenas a campanha recém
     * concluída. Este recorte preserva os registros do clube e inclui tanto a
     * fase regular quanto os playoffs efetivamente disputados naquele ano.
     */
    private static final class SeasonClubStatistics {

        private int wins;
        private int draws;
        private int losses;
        private int goalsFor;
        private int goalsAgainst;
        private int maxUnbeatenStreak;
        private final Map<Player, Integer> goals = new HashMap<>();
        private final Map<Player, Integer> assists = new HashMap<>();
        private final Map<Player, Integer> appearances = new HashMap<>();

        static SeasonClubStatistics forClub(List<Match> schedule, Club club, int season) {
            SeasonClubStatistics stats = new SeasonClubStatistics();
            if (schedule == null || club == null) return stats;

            int unbeaten = 0;
            for (Match match : schedule) {
                if (!belongsToSeason(match, season) || !match.isPlayed()) continue;
                boolean home = match.getHomeTeam() == club;
                boolean away = match.getAwayTeam() == club;
                if (!home && !away) continue;

                int scored = home ? match.getHomeGoals() : match.getAwayGoals();
                int conceded = home ? match.getAwayGoals() : match.getHomeGoals();
                stats.goalsFor += scored;
                stats.goalsAgainst += conceded;
                if (scored > conceded) {
                    stats.wins++;
                    unbeaten++;
                } else if (scored == conceded) {
                    stats.draws++;
                    unbeaten++;
                } else {
                    stats.losses++;
                    unbeaten = 0;
                }
                stats.maxUnbeatenStreak = Math.max(stats.maxUnbeatenStreak, unbeaten);

                for (Player player : match.getParticipantsForClub(club)) {
                    increment(stats.appearances, player);
                }
                for (Player player : match.getGoalScorers()) {
                    if (playedForClub(match, player, club)) increment(stats.goals, player);
                }
                for (Player player : match.getAssisters()) {
                    if (playedForClub(match, player, club)) increment(stats.assists, player);
                }
            }
            return stats;
        }

        private static boolean belongsToSeason(Match match, int season) {
            if (match == null) return false;
            Date date = match.getDate();
            // Agendas antigas sem data pertencem ao ciclo atualmente carregado.
            if (date == null) return true;
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            return calendar.get(Calendar.YEAR) == season;
        }

        private static boolean playedForClub(Match match, Player player, Club club) {
            if (player == null) return false;
            if (match.getParticipantsForClub(club).contains(player)) return true;
            // Compatibilidade com saves anteriores ao rastreamento de minutos.
            return player.getCurrentClub() == club;
        }

        private static void increment(Map<Player, Integer> values, Player player) {
            if (player != null) values.put(player, values.getOrDefault(player, 0) + 1);
        }

        private static Player leader(Map<Player, Integer> values) {
            Player leader = null;
            for (Map.Entry<Player, Integer> entry : values.entrySet()) {
                if (leader == null || entry.getValue() > values.get(leader)
                    || (entry.getValue().equals(values.get(leader))
                        && entry.getKey().getName().compareToIgnoreCase(leader.getName()) < 0)) {
                    leader = entry.getKey();
                }
            }
            return leader;
        }
    }

    private Texture loadLogo() {
        String path = club.getLogoPath();
        return path != null && Gdx.files.internal(path).exists() ? ClubLogoAssets.load(path) : null;
    }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }
    @Override public void dispose() {
        stage.dispose();
        uniform.dispose();
        if (clubLogo != null) clubLogo.dispose();
    }
}
