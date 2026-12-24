package io.github.some_example_name.screens;

import io.github.some_example_name.utils.ClubLogoAssets;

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
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayoffSeries;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Painel de fechamento da temporada antes da entrada na Off Season. */
public class SeasonSummaryScreen implements Screen {

    private final Main game;
    private final Club club;
    private final Stage stage;
    /** Snapshot calculado somente a partir dos jogos do ano que acabou. */
    private final SeasonClubStatistics seasonStatistics;
    private Texture clubLogo;

    public SeasonSummaryScreen(
        Main game,
        Club club
    ) {

        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        this.clubLogo = loadLogo();
        this.seasonStatistics = SeasonClubStatistics.forClub(
            game.league.getSchedule(), club, game.league.getCurrentSeason()
        );
    }

    @Override
    public void show() {

        Gdx.input.setInputProcessor(stage);
        refresh();
    }

    private void refresh() {

        stage.clear();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Image shade = new Image(
            StyleFactory.createSolid(new Color(0f, 0.02f, 0.015f, 0.46f))
        );
        shade.setFillParent(true);
        root.add(shade);

        Table page = new Table();
        page.setFillParent(true);
        page.top();
        page.pad(20f, 32f, 18f, 32f);

        page.add(createTopHeader()).growX().height(57f).padBottom(8f).row();
        page.add(createSeasonTitle()).growX().height(44f).padBottom(8f).row();
        page.add(createClubRecap()).growX().height(150f).padBottom(10f).row();
        page.add(createMetrics()).growX().height(122f).padBottom(10f).row();
        page.add(createInformationGrid()).grow().minHeight(0f).padBottom(10f).row();
        page.add(createProgression()).growX().height(84f).padBottom(12f).row();
        page.add(createActions()).growX().height(58f);

        root.add(page);
    }

    private Table createTopHeader() {

        Table header = ScreenUI.createPanel();

        Label season = new Label(
            "TEMPORADA " + game.league.getCurrentSeason(),
            game.skin,
            "font-title"
        );
        season.setFontScale(ScreenUI.TEXT_SUBTITLE);
        season.setColor(StyleFactory.GOLD);

        Label clubName = ScreenUI.createBoldValue(
            game.skin,
            club.getName().toUpperCase(),
            StyleFactory.SOFT_YELLOW,
            Align.right
        );
        clubName.setFontScale(ScreenUI.TEXT_HEADING);

        header.add(season).left().expandX();
        header.add(clubName).right().padRight(10f);

        if (clubLogo != null) {
            Image logo = new Image(new TextureRegionDrawable(clubLogo));
            logo.setScaling(Scaling.fit);
            header.add(logo).size(52f);
        }

        return header;
    }

    private Table createSeasonTitle() {

        Table title = new Table();

        Label summary = new Label(
            "—  RESUMO DA TEMPORADA  —",
            game.skin,
            "font-bold"
        );
        summary.setFontScale(ScreenUI.TEXT_HEADING);
        summary.setColor(Color.WHITE);

        Label completed = ScreenUI.createBoldValue(
            game.skin,
            "TEMPORADA CONCLUÍDA",
            ScreenUI.SUCCESS,
            Align.center
        );
        completed.setFontScale(ScreenUI.TEXT_CAPTION);

        title.add(summary).center().row();
        title.add(completed).center().padTop(3f);

        return title;
    }

    private Table createClubRecap() {

        Table panel = ScreenUI.createPanel();
        panel.pad(12f, 18f, 12f, 18f);

        if (clubLogo != null) {
            Image logo = new Image(new TextureRegionDrawable(clubLogo));
            logo.setScaling(Scaling.fit);
            panel.add(logo).size(120f).padRight(20f);
        }

        Table identity = new Table();
        identity.add(ScreenUI.createSectionTitle(game.skin, club.getName().toUpperCase()))
            .left().padBottom(5f).row();
        identity.add(ScreenUI.createSubtitle(game.skin, "WFL • " + club.getCountry()))
            .left().padBottom(8f).row();
        identity.add(ScreenUI.createBoldValue(
            game.skin,
            "CAMPANHA: " + record(),
            StyleFactory.SOFT_YELLOW,
            Align.left
        )).left().padBottom(5f).row();

        int reputationChange = club.getLastReputationChange();
        identity.add(ScreenUI.createBoldValue(
            game.skin,
            "REPUTAÇÃO: " + club.describeReputation(),
            reputationChange > 0 ? ScreenUI.SUCCESS : reputationChange < 0 ? ScreenUI.DANGER : StyleFactory.CREME_AGED,
            Align.left
        )).left();

        panel.add(identity).width(365f).left().padRight(16f);
        panel.add(createHeroStat("POSIÇÃO FINAL", getFinalPosition() + "º", "de " + game.league.getClubs().size()))
            .growX().padRight(8f);
        panel.add(createHeroStat("GOLS MARCADOS", String.valueOf(seasonStatistics.goalsFor), "na temporada"))
            .growX().padRight(8f);
        panel.add(createHeroStat("GOLS SOFRIDOS", String.valueOf(seasonStatistics.goalsAgainst), "na temporada"))
            .growX().padRight(8f);
        panel.add(createHeroStat("PLAYOFFS", playoffDisplay(), getChampion() == club ? "campeão da WFL" : "pós-temporada"))
            .growX();

        return panel;
    }

    private Table createHeroStat(
        String title,
        String value,
        String hint
    ) {

        Table block = new Table();
        block.add(ScreenUI.createSubtitle(game.skin, title)).center().padBottom(6f).row();

        Label main = ScreenUI.createBoldValue(game.skin, value, Color.WHITE, Align.center);
        main.setFontScale(value.length() > 8 ? 0.55f : 0.90f);
        block.add(main).center().row();

        Label note = ScreenUI.createSubtitle(game.skin, hint);
        note.setFontScale(ScreenUI.TEXT_CAPTION);
        block.add(note).center().padTop(3f);
        return block;
    }

    private Table createMetrics() {

        Table metrics = new Table();

        int points = seasonStatistics.points();
        int goalDifferenceValue = seasonStatistics.goalDifference();
        String goalDifference = goalDifferenceValue > 0 ? "+" + goalDifferenceValue : String.valueOf(goalDifferenceValue);

        metrics.add(metricCard("VITÓRIAS", String.valueOf(seasonStatistics.wins), ScreenUI.SUCCESS)).growX().padRight(8f);
        metrics.add(metricCard("EMPATES", String.valueOf(seasonStatistics.draws), StyleFactory.SOFT_YELLOW)).growX().padRight(8f);
        metrics.add(metricCard("DERROTAS", String.valueOf(seasonStatistics.losses), ScreenUI.DANGER)).growX().padRight(8f);
        metrics.add(metricCard("PONTOS", String.valueOf(points), Color.WHITE)).growX().padRight(8f);
        metrics.add(metricCard("SALDO DE GOLS", goalDifference, goalDifferenceValue >= 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER)).growX().padRight(8f);
        metrics.add(metricCard("APROVEITAMENTO", seasonStatistics.winPercentage() + "%", StyleFactory.SOFT_YELLOW)).growX();

        return metrics;
    }

    private Table metricCard(
        String title,
        String value,
        Color accent
    ) {

        Table card = ScreenUI.createSubtlePanel();
        card.add(ScreenUI.createSubtitle(game.skin, title)).center().padTop(8f).row();

        Label number = ScreenUI.createBoldValue(game.skin, value, Color.WHITE, Align.center);
        number.setFontScale(ScreenUI.TEXT_SUBTITLE);
        card.add(number).center().padTop(2f).row();

        Table underline = new Table();
        underline.background(StyleFactory.createSolid(accent));
        card.add(underline).width(34f).height(3f).center().padTop(6f).padBottom(8f);
        return card;
    }

    private Table createInformationGrid() {

        Table grid = new Table();
        grid.add(createHighlightsPanel()).width(500f).growY().padRight(10f);
        grid.add(createFinancialPanel()).width(610f).growY().padRight(10f);
        grid.add(createReviewPanel()).growX().growY();
        return grid;
    }

    private Table createHighlightsPanel() {

        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "DESTAQUES DO CLUBE")).left().padBottom(8f).row();
        addHighlight(panel, "ARTILHEIRO", seasonStatistics.topScorerName(), seasonStatistics.topScorerGoals() + " gols");
        addHighlight(panel, "LÍDER EM ASSISTÊNCIAS", seasonStatistics.topAssisterName(), seasonStatistics.topAssisterCount() + " ass.");
        addHighlight(panel, "MAIS PARTIDAS", seasonStatistics.mostGamesPlayerName(), seasonStatistics.mostGamesCount() + " jogos");
        addHighlight(panel, "MAIOR INVENCIBILIDADE", "Sequência da temporada", seasonStatistics.maxUnbeatenStreak + " jogos");
        return panel;
    }

    private void addHighlight(
        Table panel,
        String category,
        String name,
        String value
    ) {

        Table row = ScreenUI.createSubtlePanel();
        row.pad(8f, 14f, 8f, 14f);
        Table copy = new Table();
        copy.add(ScreenUI.createSubtitle(game.skin, category)).left().row();
        Label title = ScreenUI.createBoldValue(game.skin, name, Color.WHITE, Align.left);
        title.setEllipsis(true);
        copy.add(title).growX().minWidth(0f).left().padTop(4f);
        row.add(copy).growX().minWidth(0f).padRight(10f);
        Label amount = ScreenUI.createBoldValue(game.skin, value, StyleFactory.SOFT_YELLOW, Align.right);
        amount.setFontScale(ScreenUI.TEXT_HEADING);
        row.add(amount).right();
        panel.add(row).grow().uniformY().maxHeight(96f).padBottom(8f).row();
    }

    private Table createFinancialPanel() {

        ClubFinance finance = club.getFinance();
        long ticket = finance.getSeasonTicketRevenue();
        long tv = finance.getTvRevenue() * 12L;
        long shirts = finance.getShirtSalesRevenue() * 12L;
        long prizes = finance.getSeasonPrizeEarnings();
        long revenue = finance.getTotalAnnualRevenue();
        long expenses = finance.getTotalMonthlyExpenses() * 12L;

        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "RESUMO FINANCEIRO")).left().padBottom(8f).row();

        Table content = new Table();
        Table lines = new Table();
        addFinanceLine(lines, "Receita estimada", money(revenue), Color.WHITE);
        addFinanceLine(lines, "Premiações", money(prizes), StyleFactory.SOFT_YELLOW);
        addFinanceLine(lines, "Bilheteria", money(ticket), Color.WHITE);
        addFinanceLine(lines, "TV", money(tv), Color.WHITE);
        addFinanceLine(lines, "Camisas", money(shirts), Color.WHITE);
        addFinanceLine(lines, "Folha e despesas", "-" + money(expenses), ScreenUI.DANGER);
        long solidarity = finance.getLastSolidarityAdjustment();
        if (solidarity != 0L) {
            addFinanceLine(lines, "Fundo de Solidariedade", signedMoney(solidarity),
                solidarity > 0L ? ScreenUI.SUCCESS : ScreenUI.DANGER);
        }
        addFinanceLine(lines, "RESULTADO", signedMoney(revenue - expenses + solidarity), revenue + solidarity >= expenses ? ScreenUI.SUCCESS : ScreenUI.DANGER);

        content.add(lines).grow().padRight(18f);
        content.add(createRevenueBars(ticket, tv, shirts, prizes)).width(185f).growY();
        panel.add(content).grow();
        return panel;
    }

    private void addFinanceLine(
        Table table,
        String title,
        String value,
        Color color
    ) {

        table.add(ScreenUI.createSubtitle(game.skin, title)).left().expand();
        table.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right().expandY().row();
    }

    private Table createRevenueBars(
        long ticket,
        long tv,
        long shirts,
        long prizes
    ) {

        long max = Math.max(1L, Math.max(Math.max(ticket, tv), Math.max(shirts, prizes)));
        Table chart = ScreenUI.createSubtlePanel();
        chart.add(ScreenUI.createSubtitle(game.skin, "RECEITAS (ANUAL)")).center().padBottom(8f).row();
        addRevenueBar(chart, "BIL", ticket, max);
        addRevenueBar(chart, "TV", tv, max);
        addRevenueBar(chart, "CAM", shirts, max);
        addRevenueBar(chart, "PRÊ", prizes, max);
        return chart;
    }

    private void addRevenueBar(
        Table chart,
        String name,
        long value,
        long max
    ) {

        Table row = new Table();
        Table fill = new Table();
        fill.background(StyleFactory.createSolid(ScreenUI.SUCCESS));
        row.add(ScreenUI.createSubtitle(game.skin, name)).width(42f).left();
        row.add(fill).width(Math.max(4f, 105f * value / max)).height(14f).left().expandX();
        chart.add(row).growX().expandY().row();
    }

    private Table createReviewPanel() {

        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "BALANÇO DA TEMPORADA")).left().padBottom(8f).row();
        addBullet(panel, getFinalPosition() <= 8 ? "Classificação competitiva na temporada" : "Necessidade de reforços no elenco");
        addBullet(panel, countExpiringContracts() + " contrato(s) precisam de atenção");
        addBullet(panel, Math.max(0, 26 - club.getSquad().size()) + " vaga(s) disponível(is) no elenco");
        addBullet(panel, "Foco: Off Season, Free Agency e Draft");

        Table divider = new Table();
        divider.background(StyleFactory.createSolid(StyleFactory.DARK_GOLD));
        panel.add(divider).growX().height(1f).pad(7f, 0f, 7f, 0f).row();

        panel.add(ScreenUI.createSectionTitle(game.skin, "AVALIAÇÃO DA DIRETORIA")).left().padBottom(6f).row();
        int boardScore = club.getFinalBoardScore();
        addObjective(panel, "Resultado geral: " + boardScore + " / 100");
        addObjective(panel, boardScore >= 50
            ? "Permanência confirmada para o próximo ciclo"
            : "Próxima temporada começará sob pressão");
        addObjective(panel, "Novos objetivos serão apresentados em janeiro");
        return panel;
    }

    private void addBullet(
        Table panel,
        String text
    ) {

        Label bullet = ScreenUI.createSubtitle(game.skin, "•  " + text);
        bullet.setColor(StyleFactory.CREME_AGED);
        panel.add(bullet).left().expandY().row();
    }

    private void addObjective(
        Table panel,
        String text
    ) {

        Table row = ScreenUI.createSubtlePanel();
        row.add(ScreenUI.createBoldValue(game.skin, "○", StyleFactory.SOFT_YELLOW, Align.center)).width(20f);
        row.add(ScreenUI.createSubtitle(game.skin, text)).left().expandX().padLeft(4f);
        panel.add(row).growX().height(44f).padBottom(6f).row();
    }

    private Table createProgression() {

        Table flow = ScreenUI.createPanel();
        flow.add(progressStep("✓", "TEMPORADA REGULAR", "Concluída", ScreenUI.SUCCESS)).growX().padRight(12f);
        flow.add(ScreenUI.createBoldValue(game.skin, "›", ScreenUI.MUTED_TEXT, Align.center)).width(30f);
        flow.add(progressStep(playoffResult().equals("CAMPEÃO") ? "✓" : "○", "PLAYOFFS", playoffResult(), StyleFactory.SOFT_YELLOW)).growX().padRight(12f);
        flow.add(ScreenUI.createBoldValue(game.skin, "›", ScreenUI.MUTED_TEXT, Align.center)).width(30f);
        flow.add(progressStep("○", "OFF SEASON", "Próxima etapa", StyleFactory.GOLD)).growX();
        return flow;
    }

    private Table progressStep(
        String marker,
        String title,
        String state,
        Color color
    ) {

        Table step = new Table();
        Label icon = ScreenUI.createBoldValue(game.skin, marker, color, Align.center);
        icon.setFontScale(ScreenUI.TEXT_TITLE);
        step.add(icon).width(38f).padRight(6f);
        Table copy = new Table();
        copy.add(ScreenUI.createSubtitle(game.skin, title)).left().row();
        copy.add(ScreenUI.createBoldValue(game.skin, state, Color.WHITE, Align.left)).left().padTop(2f);
        step.add(copy).left();
        return step;
    }

    private Table createActions() {

        Table actions = new Table();

        TextButton standings = ScreenUI.createSecondaryButton(game.skin, "VER TABELA FINAL");
        standings.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        standings.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new StandingsScreen(game, club));
            }
        });

        TextButton enter = ScreenUI.createPrimaryButton(game.skin, "VER PRÊMIOS WFL  ›");
        enter.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        enter.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new WflAwardsScreen(game, club));
            }
        });

        actions.add(standings).width(230f).height(44f).left().expandX();
        actions.add(enter).width(430f).height(54f).center();
        actions.add().width(230f).expandX();
        return actions;
    }

    private int getFinalPosition() {

        List<StandingsRow> rows = game.league.getFullStandings(null);
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).club == club) return index + 1;
        }
        return game.league.getClubs().size();
    }

    private String playoffResult() {

        if (getChampion() == club) return "CAMPEÃO";
        for (PlayoffSeries series : game.league.getPlayoffSeries()) {
            if (series.getFirstSeed() == club || series.getSecondSeed() == club) return "DISPUTOU";
        }
        return "NÃO SE CLASSIFICOU";
    }

    private String playoffDisplay() {

        return playoffResult().equals("NÃO SE CLASSIFICOU")
            ? "NÃO SE\nCLASSIFICOU"
            : playoffResult();
    }

    private int countExpiringContracts() {

        int count = 0;
        int year = game.league.getCurrentSeason();
        for (Player player : club.getSquad()) {
            if (player.getRemainingContractYears(year) <= 1) count++;
        }
        return count;
    }

    private String record() {

        return seasonStatistics.wins + "V  " + seasonStatistics.draws + "E  " + seasonStatistics.losses + "D";
    }

    /**
     * Os totais de Club são históricos por definição (servem à aba História).
     * A tela de fechamento, porém, precisa enxergar apenas a campanha recém
     * concluída. Este recorte preserva os registros do clube e inclui tanto a
     * fase regular quanto os playoffs efetivamente disputados naquele ano.
     */
    private static final class SeasonClubStatistics {
        private static final String NO_RECORDS = "Sem registros";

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

        int points() { return wins * 3 + draws; }
        int goalDifference() { return goalsFor - goalsAgainst; }
        int games() { return wins + draws + losses; }
        int winPercentage() { return games() == 0 ? 0 : (int) Math.round(wins * 100d / games()); }

        String topScorerName() { return leaderName(goals); }
        int topScorerGoals() { return leaderValue(goals); }
        String topAssisterName() { return leaderName(assists); }
        int topAssisterCount() { return leaderValue(assists); }
        String mostGamesPlayerName() { return leaderName(appearances); }
        int mostGamesCount() { return leaderValue(appearances); }

        private static String leaderName(Map<Player, Integer> values) {
            Player leader = leader(values);
            return leader == null ? NO_RECORDS : leader.getName();
        }

        private static int leaderValue(Map<Player, Integer> values) {
            Player leader = leader(values);
            return leader == null ? 0 : values.get(leader);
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

    private Club getChampion() {

        for (PlayoffSeries series : game.league.getPlayoffSeries()) {
            if ("F".equals(series.getId())) return series.getWinner();
        }
        return null;
    }

    private String money(long value) {

        return String.format(Locale.US, "WFL$ %.1fM", value / 1_000_000d);
    }

    private String signedMoney(long value) {

        return (value >= 0 ? "+" : "-") + money(Math.abs(value));
    }

    private Texture loadLogo() {

        if (club == null || club.getLogoPath() == null) return null;
        try {
            if (Gdx.files.internal(club.getLogoPath()).exists()) {
                return ClubLogoAssets.load(club.getLogoPath());
            }
        } catch (Exception ignored) {
        }
        return null;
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
        if (clubLogo != null) clubLogo.dispose();
    }
}
