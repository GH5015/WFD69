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
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.CareerBook;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ManagerCareer;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;

/** Sala de conquistas da carreira: nível de legado, metas mais próximas e todas as conquistas. */
public class AchievementsScreen implements Screen {
    private static final int COLUMNS = 3;

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Texture star;

    public AchievementsScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        this.star = ScreenUI.loadTintableIcon("Icons8/icons8-estrela-48.png");
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        stage.clear();
        ManagerCareer career = game.managerCareer;
        CareerBook book = career.getBook();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));
        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "SALA DE CONQUISTAS",
            book.getUnlockedCount() + " DE " + CareerBook.Goal.values().length + " DESBLOQUEADAS"))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(9f).row();

        Table top = new Table();
        top.add(createLevel(book)).width(430f).growY().padRight(10f);
        top.add(createClosest(career, book)).minWidth(0f).grow();
        page.add(top).growX().height(196f).padBottom(9f).row();

        Table panel = ScreenUI.createTablePanel();
        Table list = new Table();
        list.top();
        for (CareerBook.Group group : CareerBook.Group.values()) addGroup(list, career, book, group);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("achievements");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        panel.add(scroll).minWidth(0f).grow().pad(7f);
        page.add(panel).grow().padBottom(9f).row();

        TextButton records = ScreenUI.createSecondaryButton(game.skin, "LIVRO DE RECORDES DA WFL");
        records.setName("achievements-records");
        records.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(LeagueHistoryScreen.records(game, club));
            }
        });
        page.add(records).width(360f).height(46f).center();
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "CONQUISTAS", true);
        ScrollPositionMemory.restore(stage, getClass().getName());
        // As marcadas como novas já foram montadas; na próxima visita deixam de ser.
        book.markSeen();
    }

    private Table createLevel(CareerBook book) {
        Table panel = ScreenUI.createPanel();
        panel.pad(14f, 20f, 14f, 20f);
        panel.add(ScreenUI.createSubtitle(game.skin, "LEGADO DO TÉCNICO")).left().row();
        Label name = new Label(book.getLevelName(), game.skin, "font-heading");
        name.setColor(StyleFactory.PLAYOFF_GOLD);
        panel.add(name).left().padTop(2f).row();
        Label points = ScreenUI.createBoldValue(game.skin, "", Color.WHITE, Align.left);
        Motion.countUp(points, "", book.getPoints(), " pontos", 0.15f);
        panel.add(points).growX().left().padTop(6f).row();
        panel.add(ScreenUI.createBlockProgress(game.skin, book.getLevelProgress() * 100d, 24, StyleFactory.GOLD))
            .growX().padTop(12f).row();
        String next = book.getPointsToNextLevel() == 0 ? "Nível máximo alcançado"
            : "Faltam " + book.getPointsToNextLevel() + " pontos para " + book.getNextLevelName();
        panel.add(ScreenUI.createSubtitle(game.skin, next)).left().padTop(9f);
        return panel;
    }

    private Table createClosest(ManagerCareer career, CareerBook book) {
        Table panel = ScreenUI.createPanel();
        panel.pad(12f, 18f, 12f, 18f);
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "QUASE LÁ")).left().padBottom(8f).row();
        int order = 0;
        for (CareerBook.Goal goal : book.closest(career, 3)) {
            Table row = new Table();
            row.add(icon(goal.getTier(), true)).size(24f).padRight(12f);
            row.add(ScreenUI.createBoldValue(game.skin, goal.getTitle(), StyleFactory.SOFT_YELLOW, Align.left)).width(270f).left();
            row.add(ScreenUI.createBlockProgress(game.skin, book.ratio(career, goal) * 100d, 18, CareerToast.tierColor(goal.getTier())))
                .minWidth(0f).growX().padRight(18f);
            row.add(ScreenUI.createValueLabel(game.skin, book.remaining(career, goal), Color.WHITE, Align.right)).width(330f).right();
            Motion.reveal(row, 0.25f + order++ * 0.14f);
            panel.add(row).growX().height(40f).row();
        }
        if (order == 0) panel.add(ScreenUI.createBoldValue(game.skin, "Todas as conquistas foram desbloqueadas.", ScreenUI.SUCCESS, Align.center)).expand();
        return panel;
    }

    private void addGroup(Table list, ManagerCareer career, CareerBook book, CareerBook.Group group) {
        int unlocked = 0;
        int total = 0;
        Table grid = new Table();
        for (CareerBook.Goal goal : CareerBook.Goal.values()) {
            if (goal.getGroup() != group) continue;
            if (book.isUnlocked(goal)) unlocked++;
            grid.add(createCard(career, book, goal)).minWidth(0f).growX().uniformX().height(132f).pad(5f);
            if (++total % COLUMNS == 0) grid.row();
        }
        for (int i = total; i % COLUMNS != 0; i++) grid.add().growX().uniformX();
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, group.getLabel())).left().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, unlocked + " de " + total)).right();
        list.add(heading).growX().pad(8f, 8f, 4f, 14f).row();
        list.add(grid).growX().padRight(8f).padBottom(10f).row();
    }

    private Table createCard(ManagerCareer career, CareerBook book, CareerBook.Goal goal) {
        boolean unlocked = book.isUnlocked(goal);
        boolean fresh = book.isUnseen(goal);
        Color color = CareerToast.tierColor(goal.getTier());
        Table card = new Table();
        card.setName("achievement-" + goal.name());
        card.background(StyleFactory.createRoundedPanel(
            unlocked ? StyleFactory.SURFACE_ACTIVE : StyleFactory.SURFACE, unlocked ? color : StyleFactory.BORDER_SUBTLE));
        card.pad(10f, 16f, 10f, 16f);
        Image icon = icon(goal.getTier(), unlocked);
        if (fresh) Motion.pulse(icon);
        card.add(icon).size(44f).padRight(15f);

        Table text = new Table();
        Label title = ScreenUI.createBoldValue(game.skin, goal.getTitle(), unlocked ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_SECONDARY, Align.left);
        title.setEllipsis(true);
        Label tier = ScreenUI.createSubtitle(game.skin, fresh ? "NOVA" : goal.getTier().getLabel());
        tier.setColor(color);
        text.add(title).minWidth(0f).growX().left();
        text.add(tier).right().padLeft(8f).row();
        Label description = ScreenUI.createSubtitle(game.skin, goal.getDescription());
        description.setWrap(true);
        text.add(description).colspan(2).minWidth(0f).growX().left().padTop(3f).row();
        if (unlocked) {
            Label when = ScreenUI.createSubtitle(game.skin, "Temporada " + book.getUnlockedSeason(goal));
            when.setColor(ScreenUI.SUCCESS);
            text.add(when).colspan(2).left().padTop(6f);
        } else {
            int current = Math.min(goal.getTarget(), book.progress(career, goal.getMetric()));
            Table progress = new Table();
            progress.add(ScreenUI.createBlockProgress(game.skin, book.ratio(career, goal) * 100d, 16, color)).minWidth(0f).growX().padRight(12f);
            progress.add(ScreenUI.createSubtitle(game.skin, current + "/" + goal.getTarget())).right();
            text.add(progress).colspan(2).growX().padTop(6f);
        }
        card.add(text).minWidth(0f).growX();
        return Motion.cascade(card);
    }

    private Image icon(CareerBook.Tier tier, boolean lit) {
        return new Image(new TextureRegionDrawable(star).tint(lit ? CareerToast.tierColor(tier) : StyleFactory.BORDER_STRONG));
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
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() { stage.dispose(); star.dispose(); }
}
