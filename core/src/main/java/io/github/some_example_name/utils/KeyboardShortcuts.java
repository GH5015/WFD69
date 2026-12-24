package io.github.some_example_name.utils;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;

/**
 * Teclas que acionam botões da tela. A tecla só vale quando o mouse também
 * conseguiria clicar no botão: diálogos, transições e campos de texto a bloqueiam.
 */
public final class KeyboardShortcuts {
    private KeyboardShortcuts() { }

    /**
     * O atalho acaba quando o botão sai da tela, inclusive em {@code stage.clear()}.
     * Com dois botões na mesma tecla, vale o primeiro que puder ser acionado.
     */
    public static void bind(Stage stage, int key, Button button) {
        stage.addListener(new InputListener() {
            @Override public boolean keyDown(InputEvent event, int keycode) {
                if (button.getStage() != stage) {
                    stage.removeListener(this);
                    return false;
                }
                return keycode == key && !event.isHandled() && press(stage, button);
            }
        });
    }

    /** @return true se o botão foi acionado */
    public static boolean press(Stage stage, Button button) {
        if (stage.getKeyboardFocus() instanceof TextField) return false;
        if (button.isDisabled() || !isReachable(stage, button)) return false;
        float x = button.getWidth() / 2f;
        float y = button.getHeight() / 2f;
        for (EventListener listener : button.getListeners().toArray(EventListener.class)) {
            if (!(listener instanceof ClickListener)) continue;
            InputEvent click = new InputEvent();
            click.setType(InputEvent.Type.touchUp);
            click.setStage(stage);
            click.setTarget(button);
            click.setListenerActor(button);
            ((ClickListener) listener).clicked(click, x, y);
        }
        return true;
    }

    private static boolean isReachable(Stage stage, Button button) {
        Vector2 center = button.localToStageCoordinates(
            new Vector2(button.getWidth() / 2f, button.getHeight() / 2f));
        Actor hit = stage.hit(center.x, center.y, true);
        return hit != null && hit.isDescendantOf(button);
    }
}
