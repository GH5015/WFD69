package io.github.some_example_name.screens;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.OffseasonPhase;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Faixa no topo das telas da carreira durante a off season: em que etapa ela
 * está, o que vem depois e o caminho de volta ao painel que organiza a fase.
 */
final class OffseasonBar extends Table {
    private static final float HEIGHT = 48f;
    private static final float TOP = 10f;

    private OffseasonBar(final Main game, final Club club, String active) {
        final OffseasonPhase phase = OffseasonPhase.current(game.league);
        boolean here = phase.navigation != null && phase.navigation.equals(active);
        setName("offseason-bar");
        setTouchable(Touchable.childrenOnly);
        background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.DARK_GOLD));
        pad(4f, 16f, 4f, 6f);

        add(ScreenUI.createSubtitle(game.skin, "OFF SEASON")).padRight(12f);
        add(ScreenUI.createBoldValue(game.skin, phase.title + "  •  " + phase.date, StyleFactory.SOFT_YELLOW, Align.left)).padRight(18f);
        Label task = ScreenUI.createSubtitle(game.skin, phase.description);
        task.setEllipsis(true);
        add(task).growX().minWidth(0f).padRight(16f);
        if (here) {
            add(ScreenUI.createBadge(game.skin, "TAREFA DESTA ETAPA", StyleFactory.DARK_GOLD)).height(28f).padRight(12f);
        } else {
            OffseasonPhase next = phase.next();
            add(ScreenUI.createSubtitle(game.skin, "A seguir: " + next.title + "  •  " + next.date)).padRight(14f);
        }
        TextButton home = ScreenUI.createPrimaryButton(game.skin, "PAINEL DA OFF SEASON");
        home.setName("offseason-home");
        home.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        home.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new OffSeasonScreen(game, club)); }
        });
        add(home).width(240f).height(38f);
    }

    /** Abre espaço no alto da página e põe a faixa ali; fora da off season não faz nada. */
    static void attach(Stage stage, Main game, Club club, String active) {
        if (club == null || !OffseasonPhase.isOffseason(game.league) || NavigationDrawer.OFFSEASON_HOME.equals(active)) return;
        Table page = stage.getRoot().findActor(ScreenUI.CAREER_PAGE);
        if (page == null) return;
        page.padTop(TOP + HEIGHT + 10f);
        page.invalidateHierarchy();
        OffseasonBar bar = new OffseasonBar(game, club, active);
        stage.addActor(bar);
        bar.follow(stage);
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (getStage() != null) follow(getStage());
    }

    /** Acompanha o menu lateral enquanto ele abre ou recolhe. */
    private void follow(Stage stage) {
        float left = ScreenUI.getPageLeft();
        setBounds(left, stage.getHeight() - TOP - HEIGHT, stage.getWidth() - left - ScreenUI.PAGE_RIGHT, HEIGHT);
    }
}
