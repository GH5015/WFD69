package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Rectangle;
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
    /** Faixa de uma linha na margem acima dos cabeçalhos: não encobre título nem botão. */
    private static final float WIDTH = 920f, HEIGHT = 44f, TOP_MARGIN = 3f;
    private static final float ENTER = 0.34f, STAY = 3.2f, LEAVE = 0.24f;

    private final Main game;
    private Stage stage;
    private Texture star;
    private boolean showing;

    public CareerToast(Main game) { this.game = game; }

    /** Exposto para os testes de interface. */
    public Stage getStage() { return stage; }
    public boolean isShowing() { return showing; }

    /** Onde o aviso descansa numa tela desse tamanho. */
    public static Rectangle bounds(float stageWidth, float stageHeight) {
        return new Rectangle((stageWidth - WIDTH) / 2f, stageHeight - HEIGHT - TOP_MARGIN, WIDTH, HEIGHT);
    }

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
        card.pad(2f, 16f, 2f, 18f);
        card.add(new Image(new TextureRegionDrawable(star).tint(color))).size(26f).padRight(12f);
        Label title = new Label(notice.getTitle(), game.skin, "font-heading");
        title.setFontScale(ScreenUI.TEXT_VALUE);
        title.setColor(StyleFactory.SOFT_YELLOW);
        card.add(title).padRight(14f);
        Label detail = ScreenUI.createValueLabel(game.skin, notice.getDetail(), Color.WHITE, Align.left);
        detail.setEllipsis(true);
        card.add(detail).minWidth(0f).growX();
        Label heading = ScreenUI.createSubtitle(game.skin, notice.getHeading());
        heading.setColor(color);
        card.add(heading).right().padLeft(14f);

        Rectangle place = bounds(stage.getWidth(), stage.getHeight());
        float x = place.x, y = place.y;
        card.setSize(place.width, place.height);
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
