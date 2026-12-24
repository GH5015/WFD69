package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.CareerBook;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Avisos de conquista e recorde por cima de qualquer tela, um de cada vez. Não
 * recebe cliques nem segura a entrada, e espera a partida terminar.
 */
public final class CareerToast {
    private static final float WIDTH = 720f, HEIGHT = 112f, TOP_MARGIN = 22f;
    private static final float ENTER = 0.34f, STAY = 3.2f, LEAVE = 0.24f;

    private final Main game;
    private Stage stage;
    private Texture star;
    private boolean showing;

    public CareerToast(Main game) { this.game = game; }

    /** Exposto para os testes de interface. */
    public Stage getStage() { return stage; }
    public boolean isShowing() { return showing; }

    static Color tierColor(CareerBook.Tier tier) {
        switch (tier) {
            case BRONZE: return Color.valueOf("C98A55");
            case SILVER: return Color.valueOf("C9D3CD");
            case GOLD: return StyleFactory.PLAYOFF_GOLD;
            default: return Color.valueOf("7FE0B0");
        }
    }

    public void render(float delta) {
        if (!showing) {
            if (game.skin == null || !game.hasActiveCareer() || game.isMatchInProgress()) return;
            CareerBook.Notice notice = game.managerCareer.getBook().pollNotice();
            if (notice == null) return;
            show(notice);
        }
        stage.getViewport().apply();
        stage.act(delta);
        stage.draw();
    }

    private void show(CareerBook.Notice notice) {
        if (stage == null) {
            stage = new Stage(new ResponsiveViewport());
            resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            star = ScreenUI.loadTintableIcon("Icons8/icons8-estrela-48.png");
        }
        showing = true;
        Color color = tierColor(notice.getTier());
        Table card = new Table();
        card.setName("career-toast");
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, color));
        card.pad(12f, 24f, 12f, 24f);
        card.add(new Image(new TextureRegionDrawable(star).tint(color))).size(54f).padRight(20f);

        Table text = new Table();
        Label heading = ScreenUI.createSubtitle(game.skin, notice.getHeading());
        heading.setColor(color);
        text.add(heading).left().row();
        Label title = new Label(notice.getTitle(), game.skin, "font-heading");
        title.setColor(StyleFactory.SOFT_YELLOW);
        title.setEllipsis(true);
        text.add(title).minWidth(0f).growX().left().row();
        Label detail = ScreenUI.createValueLabel(game.skin, notice.getDetail(), Color.WHITE, Align.left);
        detail.setEllipsis(true);
        text.add(detail).minWidth(0f).growX().left();
        card.add(text).minWidth(0f).grow();

        card.setSize(WIDTH, HEIGHT);
        float x = (stage.getWidth() - WIDTH) / 2f;
        float y = stage.getHeight() - HEIGHT - TOP_MARGIN;
        boolean animated = Motion.isEnabled();
        card.setPosition(x, animated ? stage.getHeight() + 10f : y);
        card.addAction(Actions.sequence(
            Actions.moveTo(x, y, animated ? ENTER : 0f, Interpolation.swingOut),
            Actions.delay(STAY),
            animated ? Actions.parallel(Actions.fadeOut(LEAVE), Actions.moveTo(x, y + 40f, LEAVE, Interpolation.pow2In))
                : Actions.delay(0f),
            Actions.run(() -> { showing = false; card.remove(); })));
        stage.addActor(card);
        Motion.play(game, GameAudio.Cue.ACHIEVEMENT);
    }

    /** O aviso aberto pertence à carreira que está saindo. */
    public void clear() {
        if (stage != null) stage.clear();
        showing = false;
    }

    public void resize(int width, int height) {
        if (stage != null) stage.getViewport().update(width, height, true);
    }

    public void dispose() {
        if (stage != null) stage.dispose();
        if (star != null) star.dispose();
        stage = null;
        star = null;
        showing = false;
    }
}
