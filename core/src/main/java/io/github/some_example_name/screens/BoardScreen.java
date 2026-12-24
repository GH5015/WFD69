package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.BoardObjective;
import io.github.some_example_name.model.BoardObjectiveService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Confiança da diretoria, objetivos da temporada e o que rende mais prestígio agora. */
public class BoardScreen implements Screen {
    private static final String[][] CHECKPOINTS = {
        {"INICIO", "INÍCIO"}, {"MEIO", "MEIO"}, {"DEADLINE", "DEADLINE"}, {"FINAL", "FINAL"}
    };

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Texture pixel;
    private final BoardObjectiveService.Evaluation evaluation;
    private final int season;

    public BoardScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        this.season = game.league.getCurrentSeason();
        this.evaluation = BoardObjectiveService.evaluate(game.league, club, game.managerCareer);
        Pixmap white = new Pixmap(4, 4, Pixmap.Format.RGBA8888);
        white.setColor(Color.WHITE);
        white.fill();
        pixel = new Texture(white);
        pixel.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        white.dispose();
    }

    static Color confidenceColor(int confidence) {
        if (confidence >= 65) return ScreenUI.SUCCESS;
        if (confidence >= 45) return StyleFactory.SOFT_YELLOW;
        if (confidence >= 25) return ScreenUI.WARNING;
        return ScreenUI.DANGER;
    }

    private static Color stateColor(BoardObjectiveService.ObjectiveProgress progress) {
        if (progress.isWaiting()) return StyleFactory.TEXT_MUTED;
        double percentage = progress.getPercentage();
        return percentage >= 80d ? ScreenUI.SUCCESS : percentage >= 45d ? StyleFactory.SOFT_YELLOW
            : percentage >= 25d ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        Image background = new Image(game.background);
        background.setFillParent(true);
        root.add(background);

        Table left = new Table();
        left.add(createConfidencePanel()).growX().padBottom(10f).row();
        left.add(createTimeline()).grow();
        Table body = new Table();
        body.add(left).width(470f).growY().padRight(10f);
        body.add(createObjectives()).grow();

        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "DIRETORIA E METAS", "TEMPORADA " + season + (seasonOver() ? " ENCERRADA  •  " : "  •  ")
            + evaluation.getCompleted() + " DE " + evaluation.getObjectives().size() + " OBJETIVOS CUMPRIDOS"))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        page.add(body).grow();
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "DIRETORIA");
    }

    // =========================================================
    // CONFIANÇA
    // =========================================================

    private Table createConfidencePanel() {
        int confidence = evaluation.getConfidence();
        Color color = confidenceColor(confidence);

        Label number = new Label("", game.skin, "font-title");
        number.setFontScale(ScreenUI.TEXT_TITLE * 1.5f);
        number.setColor(color);
        number.setAlignment(Align.center);
        Motion.countUp(number, "", confidence, "%", 0.1f);
        Label status = ScreenUI.createBoldValue(game.skin, evaluation.getStatus(), color, Align.center);
        status.setFontScale(ScreenUI.TEXT_VALUE);
        Table center = new Table();
        center.add(number).padTop(46f).row();
        center.add(status).padTop(4f);
        Stack gauge = new Stack();
        gauge.add(new Gauge(confidence, color));
        gauge.add(center);

        Label description = new Label(evaluation.getDescription(), game.skin);
        description.setFontScale(ScreenUI.TEXT_BODY);
        description.setWrap(true);
        description.setAlignment(Align.center);

        Table panel = ScreenUI.createPanel();
        panel.add(ScreenUI.createSectionTitle(game.skin, "CONFIANÇA")).colspan(2).left().row();
        panel.add(gauge).colspan(2).size(330f, 232f).padTop(4f).row();
        panel.add(createTrend(confidence)).colspan(2).padBottom(8f).row();
        panel.add(description).colspan(2).growX().padBottom(12f).row();
        addSource(panel, "Objetivos desta temporada", evaluation.getObjectivesScore() + "%");
        addSource(panel, "Crédito das temporadas anteriores", "+" + evaluation.getHistoryBonus());
        addSource(panel, "Seu prestígio", String.format(Locale.US, "%.1f / 5", game.managerCareer.getReputationDisplayRating()));
        return panel;
    }

    private void addSource(Table panel, String label, String value) {
        panel.add(ScreenUI.createSubtitle(game.skin, label)).left().expandX().padTop(5f);
        panel.add(ScreenUI.createBoldValue(game.skin, value, StyleFactory.CREME_AGED, Align.right)).right().padTop(5f).row();
    }

    /** Compara com a última avaliação oficial desta temporada. */
    private Label createTrend(int confidence) {
        String name = null;
        int last = -1;
        for (String[] checkpoint : CHECKPOINTS) {
            int value = club.getBoardCheckpoint(season, checkpoint[0]);
            if (value < 0) continue;
            last = value;
            name = checkpoint[1].toLowerCase(Locale.ROOT);
        }
        int change = confidence - last;
        String text = last < 0 ? "Sem avaliação nesta temporada"
            : change == 0 ? "Igual à avaliação: " + name
            : (change > 0 ? "▲ +" : "▼ ") + change + " desde a avaliação: " + name;
        return ScreenUI.createBoldValue(game.skin, text, last < 0 || change == 0 ? StyleFactory.TEXT_MUTED
            : change > 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.center);
    }

    private Table createTimeline() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "AVALIAÇÕES DA TEMPORADA")).colspan(4).left().padBottom(12f).row();
        for (String[] checkpoint : CHECKPOINTS) {
            int value = club.getBoardCheckpoint(season, checkpoint[0]);
            boolean done = value >= 0;
            Color color = done ? confidenceColor(value) : StyleFactory.BORDER_STRONG;
            Table step = new Table();
            Label number = ScreenUI.createBoldValue(game.skin, done ? value + "%" : "—",
                done ? color : StyleFactory.TEXT_MUTED, Align.center);
            number.setFontScale(ScreenUI.TEXT_VALUE);
            step.add(number).row();
            step.add(new Image(StyleFactory.createSolid(color))).growX().height(6f).padTop(6f).padBottom(6f).row();
            step.add(ScreenUI.createSubtitle(game.skin, checkpoint[1]));
            panel.add(step).growX().uniformX().padRight(6f);
        }
        Label warning = ScreenUI.createSubtitle(game.skin,
            seasonOver()
            ? "A avaliação final já foi feita. A diretoria define as novas metas em janeiro."
            : "A avaliação final decide a sua permanência. Abaixo de 35%, o cargo corre risco.");
        warning.setWrap(true);
        panel.row();
        panel.add(warning).colspan(4).growX().padTop(16f);
        return panel;
    }

    /** Arco em marcas que se acendem até a confiança atual. */
    private final class Gauge extends Widget {
        private static final int TICKS = 44;
        private static final float START = 205f, SWEEP = 230f;
        private final float target;
        private final Color color;
        private float shown;

        private Gauge(int confidence, Color color) {
            target = confidence / 100f;
            this.color = color;
            shown = Motion.isEnabled() ? 0f : target;
        }

        @Override public void act(float delta) {
            super.act(delta);
            shown += (target - shown) * Math.min(1f, delta * 3.5f);
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            validate();
            float centerX = getX() + getWidth() / 2f, centerY = getY() + getHeight() * .40f;
            float radius = Math.min(getWidth() / 2f, getHeight() * .58f) - 4f;
            float length = 24f, thickness = 7f;
            for (int tick = 0; tick < TICKS; tick++) {
                float part = tick / (TICKS - 1f), angle = START - SWEEP * part;
                Color tint = part <= shown + .004f ? color : StyleFactory.BORDER_STRONG;
                batch.setColor(tint.r, tint.g, tint.b, parentAlpha * getColor().a);
                float x = centerX + MathUtils.cosDeg(angle) * (radius - length);
                float y = centerY + MathUtils.sinDeg(angle) * (radius - length);
                batch.draw(pixel, x, y - thickness / 2f, 0f, thickness / 2f, length, thickness, 1f, 1f, angle,
                    0, 0, pixel.getWidth(), pixel.getHeight(), false, false);
            }
            batch.setColor(Color.WHITE);
        }
    }

    // =========================================================
    // OBJETIVOS
    // =========================================================

    private Table createObjectives() {
        BoardObjectiveService.ObjectiveProgress next = evaluation.getNextStep();
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "OBJETIVOS DA TEMPORADA")).left().expandX();
        panel.add(ScreenUI.createSubtitle(game.skin, seasonOver() ? "Resultado final"
            : "Cada objetivo cumprido vale pontos de confiança")).right().row();
        int index = 0;
        for (BoardObjectiveService.ObjectiveProgress progress : evaluation.getObjectives()) {
            Table row = createObjective(progress, progress == next && !seasonOver());
            Motion.reveal(row, 0.08f * index++);
            panel.add(row).colspan(2).grow().uniformY().padTop(10f).row();
        }
        return panel;
    }

    private Table createObjective(BoardObjectiveService.ObjectiveProgress progress, boolean next) {
        BoardObjective objective = progress.getObjective();
        Color color = stateColor(progress);

        Label title = new Label(objective.getTitle(), game.skin, "font-bold");
        title.setFontScale(ScreenUI.TEXT_HEADING);
        title.setWrap(true);
        Table heading = new Table();
        heading.add(ScreenUI.createBoldValue(game.skin, objective.getPriority().getLabel(), priorityColor(objective), Align.left));
        heading.add(ScreenUI.createSubtitle(game.skin, "  •  " + objective.getCategory().getLabel())).left();
        if (next) heading.add(ScreenUI.createBadge(game.skin, "MAIS PONTOS A GANHAR", StyleFactory.DARK_GOLD)).height(26f).padLeft(14f);
        heading.add().expandX();

        MatchBar bar = new MatchBar(color, StyleFactory.BORDER_STRONG);
        float percentage = progress.isWaiting() ? 0f : (float) progress.getPercentage();
        bar.set(percentage, 100f - percentage);
        Table situation = new Table();
        situation.add(ScreenUI.createBoldValue(game.skin, situationOf(progress), StyleFactory.CREME_AGED, Align.left)).left().expandX();
        situation.add(ScreenUI.createBoldValue(game.skin, stateLabel(progress), color, Align.right)).right();

        Table copy = new Table();
        copy.add(heading).growX().row();
        copy.add(title).growX().padTop(4f).row();
        copy.add(situation).growX().padTop(8f).row();
        copy.add(bar).growX().height(10f).padTop(6f).row();
        if (!progress.isMet() && !seasonOver()) {
            copy.add(ScreenUI.createSubtitle(game.skin, BoardObjectiveService.adviceFor(objective))).left().padTop(9f);
        }

        Table reward = new Table();
        Label points = new Label((progress.isWaiting() ? "—" : String.valueOf(evaluation.getEarned(progress))), game.skin, "font-title");
        points.setFontScale(ScreenUI.TEXT_TITLE);
        points.setColor(color);
        reward.add(points).row();
        reward.add(ScreenUI.createSubtitle(game.skin, "de " + evaluation.getWorth(progress) + " pontos")).padTop(2f).row();
        if (!progress.isMet() && !seasonOver()) {
            TextButton go = ScreenUI.createSecondaryButton(game.skin, destinationLabel(objective));
            go.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { open(objective); }
            });
            reward.add(go).width(190f).height(42f).padTop(12f);
        }

        Table row = new Table();
        row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, next ? StyleFactory.GOLD : StyleFactory.BORDER_STRONG));
        row.pad(12f, 0f, 12f, 16f);
        row.add(new Image(StyleFactory.createSolid(priorityColor(objective)))).width(5f).growY().padLeft(6f).padRight(18f);
        row.add(copy).grow();
        row.add(reward).width(200f).padLeft(24f);
        return row;
    }

    private static String situationOf(BoardObjectiveService.ObjectiveProgress progress) {
        return progress.getDetail().replace(" • CUMPRIDO", "").replace(" • EM RISCO", "");
    }

    /** Depois da final não há mais como mudar o resultado das metas. */
    private boolean seasonOver() { return "OFFSEASON".equals(game.league.getCurrentStage()); }

    private String stateLabel(BoardObjectiveService.ObjectiveProgress progress) {
        if (seasonOver() && !progress.isMet()) return "NÃO CUMPRIDO";
        return "DENTRO DA EXPECTATIVA".equals(progress.getState()) ? "NO CAMINHO"
            : "ABAIXO DA EXPECTATIVA".equals(progress.getState()) ? "ABAIXO DO ESPERADO" : progress.getState();
    }

    private static Color priorityColor(BoardObjective objective) {
        return objective.getPriority() == BoardObjective.Priority.CRITICAL ? StyleFactory.GOLD
            : objective.getPriority() == BoardObjective.Priority.IMPORTANT ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED;
    }

    private static String destinationLabel(BoardObjective objective) {
        switch (objective.getType()) {
            case DEVELOP_YOUNG_OVR: return "VER EVOLUÇÃO";
            case DEVELOP_YOUNG:
            case DRAFTED_MINUTES: return "VER ELENCO";
            case SALARY_CAP: return "VER FINANÇAS";
            case AVERAGE_AGE:
            case TEAM_OVERALL:
            case FIRST_ROUND_PICKS: return "VER TROCAS";
            case HIGH_POTENTIAL_PROSPECT: return "VER PROSPECTOS";
            case ROSTER_SIZE: return "VER FREE AGENCY";
            case STADIUM_PROJECT: return "VER ESTÁDIO";
            default: return "AJUSTAR TÁTICA";
        }
    }

    private void open(BoardObjective objective) {
        switch (objective.getType()) {
            case DEVELOP_YOUNG_OVR: game.setScreen(new SquadDevelopmentScreen(game, club)); break;
            case DEVELOP_YOUNG:
            case DRAFTED_MINUTES: game.setScreen(new ClubManagementScreen(game, club)); break;
            case SALARY_CAP: game.setScreen(new FinancesScreen(game, club)); break;
            case AVERAGE_AGE:
            case TEAM_OVERALL:
            case FIRST_ROUND_PICKS: game.setScreen(new TradeHubScreen(game, club)); break;
            case HIGH_POTENTIAL_PROSPECT: game.setScreen(new DraftScoutingScreen(game, club, game.draftScoutManager)); break;
            case ROSTER_SIZE: game.setScreen(new FreeAgencyScreen(game, club)); break;
            case STADIUM_PROJECT: game.setScreen(new ClubProfileScreen(game, club)); break;
            default: game.setScreen(new TacticsScreen(game, club));
        }
    }

    // =========================================================
    // CICLO DE VIDA
    // =========================================================

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        stage.dispose();
        pixel.dispose();
    }
}
