package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Arrastar é um atalho para os dois cliques: soltar em um lugar equivale a
 * selecionar a origem e clicar no destino, com as mesmas regras.
 */
final class LineupDrag {
    private final DragAndDrop drag = new DragAndDrop();
    private final Skin skin;

    LineupDrag(Skin skin) {
        this.skin = skin;
        drag.setDragTime(120);
        drag.setTapSquareSize(12f);
    }

    /** Chame antes de remontar a tela; os atores antigos deixam de valer. */
    void clear() { drag.clear(); }

    void source(Actor actor, final Player player, final Runnable select) {
        drag.addSource(new DragAndDrop.Source(actor) {
            @Override public DragAndDrop.Payload dragStart(InputEvent event, float x, float y, int pointer) {
                Table ghost = new Table();
                ghost.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.PLAYOFF_GOLD));
                ghost.pad(6f, 12f, 6f, 12f);
                ghost.add(ScreenUI.createBadge(skin, player.getPosition(),
                    StyleFactory.getPositionColor(player.getPosition()))).padRight(8f);
                ghost.add(ScreenUI.createBoldValue(skin, player.getName(), Color.WHITE, Align.left));
                ghost.pack();
                drag.setDragActorPosition(ghost.getWidth() / 2f, -ghost.getHeight() / 2f);
                DragAndDrop.Payload payload = new DragAndDrop.Payload();
                payload.setObject(select);
                payload.setDragActor(ghost);
                return payload;
            }
        });
    }

    private static void highlight(Actor actor, boolean over) {
        // As linhas acendem o fundo; os cartões do campo, sem fundo próprio, crescem.
        actor.setColor(over ? StyleFactory.PLAYOFF_GOLD : Color.WHITE);
        if (((Table) actor).isTransform()) actor.setScale(over ? 1.12f : 1f);
    }

    void target(final Actor actor, final Runnable drop) {
        drag.addTarget(new DragAndDrop.Target(actor) {
            @Override public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                if (source.getActor() == actor) return false;
                highlight(actor, true);
                return true;
            }
            @Override public void reset(DragAndDrop.Source source, DragAndDrop.Payload payload) { highlight(actor, false); }
            @Override public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                // A troca remonta a tela; espera o arrasto terminar.
                final Runnable select = (Runnable) payload.getObject();
                Gdx.app.postRunnable(() -> { select.run(); drop.run(); });
            }
        });
    }
}
