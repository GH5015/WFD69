package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** Barra inferior: táticas, pausa, ritmo e simulação do restante. */
final class MatchControlBar {
    interface Actions {
        void openTactics();
        void togglePause();
        void setFixedSpeed(float speed);
        void setAutomaticSpeed();
        void simulateRemaining();
    }

    private final Table view = ScreenUI.createPanel();
    private final Skin skin;
    private final ImageTextButton tactics;
    private final TextButton pause;
    private final TextButton slow;
    private final TextButton fast;
    private final TextButton automatic;
    private final Label substitutions;

    MatchControlBar(Skin skin, Actions actions) {
        this.skin = skin;
        tactics = IconTextButton.create("TÁTICAS", skin, "Icons8/icons8-estrutura-em-árvore-50.png");
        tactics.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        onClick(tactics, actions::openTactics);
        view.add(tactics).width(155f).height(42f).padRight(8f);

        pause = button("PAUSAR", 0.58f, actions::togglePause);
        pause.setName("match-pause-button");
        view.add(pause).width(135f).height(42f).padRight(8f);

        slow = button("1x", 0.54f, null);
        fast = button("2.5x", 0.54f, null);
        automatic = button("AUTO 2.5x", 0.50f, null);
        onClick(slow, () -> { actions.setFixedSpeed(1f); select(slow); });
        onClick(fast, () -> { actions.setFixedSpeed(2.5f); select(fast); });
        onClick(automatic, () -> { actions.setAutomaticSpeed(); select(automatic); });
        automatic.setColor(StyleFactory.GOLD);
        view.add(slow).width(58f).height(42f).padRight(4f);
        view.add(fast).width(68f).height(42f).padRight(4f);
        view.add(automatic).width(92f).height(42f);

        Label keys = ScreenUI.createSubtitle(skin, "ESPAÇO pausa  •  1, 2 e 3 ritmo  •  T táticas");
        keys.setFontScale(ScreenUI.TEXT_CAPTION);
        keys.setColor(ScreenUI.MUTED_TEXT);
        view.add(keys).expandX().left().padLeft(16f);

        substitutions = ScreenUI.createSubtitle(skin, "");
        setSubstitutions(0);
        view.add(substitutions).padRight(15f);

        ImageTextButton simulate = IconTextButton.create("SIMULAR RESTANTE", skin, "Icons8/icons8-ativa-modo-rápido-50.png");
        simulate.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        onClick(simulate, actions::simulateRemaining);
        view.add(simulate).width(220f).height(42f);
    }

    Table view() { return view; }

    void bindKeys(Stage stage) {
        KeyboardShortcuts.bind(stage, Input.Keys.SPACE, pause);
        KeyboardShortcuts.bind(stage, Input.Keys.T, tactics);
        bindNumber(stage, slow, Input.Keys.NUM_1, Input.Keys.NUMPAD_1);
        bindNumber(stage, fast, Input.Keys.NUM_2, Input.Keys.NUMPAD_2);
        bindNumber(stage, automatic, Input.Keys.NUM_3, Input.Keys.NUMPAD_3);
    }

    private static void bindNumber(Stage stage, TextButton button, int key, int numpadKey) {
        KeyboardShortcuts.bind(stage, key, button);
        KeyboardShortcuts.bind(stage, numpadKey, button);
    }

    static String pauseLabel(boolean paused) { return paused ? "CONTINUAR" : "PAUSAR"; }

    void setPauseText(String text) { pause.setText(text); }
    void setAutomaticText(String text) { automatic.setText(text); }
    void setSubstitutions(int used) { substitutions.setText("SUBSTITUIÇÕES: " + used + "/5"); }

    private void select(TextButton active) {
        slow.setColor(Color.WHITE);
        fast.setColor(Color.WHITE);
        automatic.setColor(Color.WHITE);
        active.setColor(StyleFactory.GOLD);
    }

    private TextButton button(String text, float scale, Runnable action) {
        TextButton button = ScreenUI.createInteractiveButton(text, skin);
        button.getLabel().setFontScale(scale);
        if (action != null) onClick(button, action);
        return button;
    }

    private static void onClick(Button button, Runnable action) {
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
    }
}
