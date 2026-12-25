package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;

/**
 * Entrega a roda do mouse à lista que está sob o cursor, sem exigir clique.
 *
 * O scene2d só envia a rolagem ao ator com foco, e o foco normalmente nasce de um clique. Roda a cada
 * quadro porque as telas recriam seus componentes mesmo com o mouse parado.
 */
public final class HoverScroll {
    private static final Vector2 POINT = new Vector2();

    private HoverScroll() { }

    /** Atualiza o foco do palco que está recebendo a entrada do jogo. */
    public static void update() {
        Stage stage = activeStage(Gdx.input.getInputProcessor());
        if (stage != null) update(stage, Gdx.input.getX(), Gdx.input.getY());
    }

    public static void update(Stage stage, int screenX, int screenY) {
        Actor focus = stage.getScrollFocus();
        // Uma lista suspensa aberta continua dona da roda até ser fechada.
        if (focus instanceof SelectBox.SelectBoxScrollPane && focus.getStage() == stage && focus.isTouchable()) return;
        stage.screenToStageCoordinates(POINT.set(screenX, screenY));
        Actor under = stage.hit(POINT.x, POINT.y, true);
        for (Actor current = under; current != null; current = current.getParent())
            if (current instanceof io.github.some_example_name.world.SceneView) { // a roda aproxima a maquete
                if (current != focus) stage.setScrollFocus(current);
                return;
            }
        ScrollPane pane = scrollableAt(under);
        if (pane != null && pane != focus) stage.setScrollFocus(pane);
    }

    /** O painel rolável mais próximo do ator; listas que cabem inteiras cedem a vez à de fora. */
    private static ScrollPane scrollableAt(Actor actor) {
        for (Actor current = actor; current != null; current = current.getParent()) {
            if (!(current instanceof ScrollPane)) continue;
            ScrollPane pane = (ScrollPane) current;
            if (pane.isScrollY() || pane.isScrollX()) return pane;
        }
        return null;
    }

    private static Stage activeStage(InputProcessor processor) {
        if (processor instanceof Stage) return (Stage) processor;
        if (processor instanceof InputMultiplexer) {
            for (InputProcessor child : ((InputMultiplexer) processor).getProcessors()) {
                Stage stage = activeStage(child);
                if (stage != null) return stage;
            }
        }
        return null;
    }
}
