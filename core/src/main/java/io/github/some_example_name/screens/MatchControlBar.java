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
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.ui.TooltipManager;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.MatchFlow;
import io.github.some_example_name.model.TouchlineShout;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.EnumMap;
import java.util.Map;

/** Barra inferior: táticas, pausa, ritmo e simulação do restante. */
final class MatchControlBar {
    interface Actions {
        void openTactics();
        void togglePause();
        void setFixedSpeed(float speed);
        void setAutomaticSpeed();
        void simulateRemaining();
        void shout(TouchlineShout shout);
    }

    private final Table view = ScreenUI.createPanel();
    private final Skin skin;
    private final ImageTextButton tactics;
    private final TextButton pause;
    private final TextButton slow;
    private final TextButton fast;
    private final TextButton automatic;
    private final Label substitutions;
    private final Map<TouchlineShout, TextButton> shoutButtons = new EnumMap<>(TouchlineShout.class);
    private Label shoutStatus;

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

        view.add(createShouts(actions)).expandX().center();

        substitutions = ScreenUI.createSubtitle(skin, "");
        setSubstitutions(0);
        view.add(substitutions).padRight(15f);

        ImageTextButton simulate = IconTextButton.create("SIMULAR RESTANTE", skin, "Icons8/icons8-ativa-modo-rápido-50.png");
        simulate.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        simulate.setName("match-simulate");
        onClick(simulate, actions::simulateRemaining);
        view.add(simulate).width(220f).height(42f);
    }

    Table view() { return view; }

    private Table createShouts(Actions actions) {
        Table shouts = new Table();
        shouts.setName("match-shouts");
        shoutStatus = ScreenUI.createBoldValue(skin, "ORDENS", StyleFactory.SOFT_YELLOW, Align.center);
        shoutStatus.setFontScale(ScreenUI.TEXT_CAPTION);
        shouts.add(shoutStatus).width(128f).padRight(8f);
        for (TouchlineShout shout : TouchlineShout.values()) {
            TextButton button = button(shout.getLabel(), ScreenUI.TEXT_CAPTION, null);
            button.setName("match-shout-" + shout.name());
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    if (!button.isDisabled()) actions.shout(shout);
                }
            });
            TextTooltip hint = new TextTooltip(shout.getEffect(), hints(), new TextTooltip.TextTooltipStyle(
                skin.get(Label.LabelStyle.class), StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.DARK_GOLD)));
            hint.getActor().setFontScale(ScreenUI.TEXT_BODY);
            hint.getContainer().pad(10f, 14f, 10f, 14f);
            button.addListener(hint);
            shoutButtons.put(shout, button);
            shouts.add(button).width(118f).height(42f).padRight(4f);
        }
        return shouts;
    }

    private static TooltipManager hints() {
        TooltipManager manager = new TooltipManager();
        manager.initialTime = .25f;
        manager.animations = false;
        manager.maxWidth = 460f;
        return manager;
    }

    /** Mostra quantas ordens restam, qual está valendo e quando a próxima será ouvida. */
    void refreshShouts(MatchFlow flow, boolean home, int minute, boolean playing) {
        TouchlineShout active = flow.activeShout(home);
        int wait = flow.minutesUntilShout(home, minute), left = flow.remainingShouts(home);
        boolean available = playing && left > 0 && wait == 0;
        shoutStatus.setText(left == 0 && active == null ? "SEM ORDENS" : wait > 0 && left > 0
            ? "PRÓXIMA EM " + wait + "'" : "ORDENS " + left + "/" + MatchFlow.SHOUTS_PER_MATCH);
        for (Map.Entry<TouchlineShout, TextButton> entry : shoutButtons.entrySet()) {
            boolean shouting = entry.getKey() == active;
            entry.getValue().setDisabled(!available);
            entry.getValue().setColor(shouting ? StyleFactory.GOLD : Color.WHITE);
            entry.getValue().getColor().a = available || shouting ? 1f : .45f;
        }
    }

    void hideShouts() {
        shoutStatus.getParent().setVisible(false);
    }

    void bindKeys(Stage stage) {
        KeyboardShortcuts.bind(stage, Input.Keys.SPACE, pause);
        KeyboardShortcuts.bind(stage, Input.Keys.T, tactics);
        bindNumber(stage, slow, Input.Keys.NUM_1, Input.Keys.NUMPAD_1);
        bindNumber(stage, fast, Input.Keys.NUM_2, Input.Keys.NUMPAD_2);
        bindNumber(stage, automatic, Input.Keys.NUM_3, Input.Keys.NUMPAD_3);
        int[] orders = {Input.Keys.Q, Input.Keys.W, Input.Keys.E, Input.Keys.R};
        for (TouchlineShout shout : TouchlineShout.values()) {
            KeyboardShortcuts.bind(stage, orders[shout.ordinal()], shoutButtons.get(shout));
        }
    }

    private static void bindNumber(Stage stage, TextButton button, int key, int numpadKey) {
        KeyboardShortcuts.bind(stage, key, button);
        KeyboardShortcuts.bind(stage, numpadKey, button);
    }

    static String pauseLabel(boolean paused) { return paused ? "CONTINUAR" : "PAUSAR"; }

    void setPauseText(String text) { pause.setText(text); }
    void setAutomaticText(String text) { automatic.setText(text); }
    void setSubstitutions(int used) { substitutions.setText("TROCAS " + used + "/5"); }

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
