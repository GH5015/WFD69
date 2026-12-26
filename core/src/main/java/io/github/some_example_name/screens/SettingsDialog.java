package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Configurações, abertas pela tela inicial e pelo menu da carreira. O volume é
 * ouvido enquanto se ajusta; o resto só muda ao aplicar.
 */
final class SettingsDialog extends GameDialog {
    private static final float WIDTH = 1500f;
    private static final float CONTROL_WIDTH = 330f;
    private static final float ROW_HEIGHT = 96f;
    /** Com 1 a linha some em janelas menores que 1920 × 1080. */
    private static final float DIVIDER = 2f;
    private static final int VOLUME_STEP = 5;
    private static final int OFF = 0;
    private static final int ON = 1;

    private final Main game;
    private final Choice displayMode;
    private final SelectBox<Resolution> resolution;
    private final Choice vsync;
    private final Choice fps;
    private final Choice animations;
    private final Choice scenes, athletes;
    private final Slider volume;
    private final Slider music;

    private final Label resolutionHint;
    private final Label status;
    private final TextButton cancel;
    private final TextButton apply;
    private final String savedState;

    static void show(Main game, Stage stage) {
        new SettingsDialog(game).show(stage);
    }

    private SettingsDialog(Main game) {
        super("", game.skin);
        this.game = game;
        setName("settings-dialog");
        setModal(true);

        displayMode = new Choice("settings-display-mode", new int[] {OFF, ON}, "JANELA", "TELA CHEIA");
        displayMode.select(GameSettings.isFullscreen() ? ON : OFF);
        resolution = ScreenUI.createSelectBox(game.skin);
        resolution.setName("settings-resolution");
        resolution.setItems(availableResolutions());
        selectResolution(GameSettings.getWindowWidth(), GameSettings.getWindowHeight());
        vsync = new Choice("settings-vsync", new int[] {ON, OFF}, "LIGADA", "DESLIGADA");
        vsync.select(GameSettings.isVsyncEnabled() ? ON : OFF);
        fps = new Choice("settings-fps-limit", GameSettings.FPS_LIMITS, labels(GameSettings.FPS_LIMITS));
        fps.select(GameSettings.getFpsLimit());
        animations = new Choice("settings-animations", new int[] {ON, OFF}, "COMPLETAS", "REDUZIDAS");
        animations.select(GameSettings.areAnimationsEnabled() ? ON : OFF);
        scenes = new Choice("settings-match-scenes", new int[] {ON, OFF}, "LIGADAS", "DESLIGADAS");
        scenes.select(GameSettings.areMatchScenesEnabled() ? ON : OFF);
        athletes = new Choice("settings-pitch-athletes", new int[] {ON, OFF}, "ATLETAS", "FICHAS");
        athletes.select(GameSettings.arePitchAthletesEnabled() ? ON : OFF);
        volume = volumeSlider("settings-volume", GameSettings.getVolumePercent());
        music = volumeSlider("settings-music", GameSettings.getMusicVolumePercent());

        resolutionHint = hint("");
        status = ScreenUI.createSubtitle(game.skin, "");
        status.setName("settings-status");
        cancel = button("settings-cancel", ScreenUI.createSecondaryButton(game.skin, "FECHAR"), this::hide);
        apply = button("settings-apply", ScreenUI.createPrimaryButton(game.skin, "APLICAR"), this::apply);
        savedState = state();

        buildHeader();
        buildSections();
        buildFooter();
        key(Input.Keys.ESCAPE, false);

        resolution.addListener(action(this::refresh));
        refresh();
    }

    private void buildHeader() {
        Table titles = new Table();
        Label title = ScreenUI.createSectionTitle(game.skin, "CONFIGURAÇÕES");
        title.setFontScale(ScreenUI.TEXT_TITLE);
        titles.add(title).left().row();
        titles.add(ScreenUI.createSubtitle(game.skin, "Vídeo, som e acessibilidade do jogo")).left().padTop(2f);

        Table header = new Table();
        header.add(new Image(IconTextButton.icon("Icons8/icons8-configurações-50.png").tint(StyleFactory.GOLD)))
            .size(44f).padRight(18f);
        header.add(titles).expandX().left();

        getContentTable().pad(18f, 26f, 6f, 26f);
        getContentTable().add(header).growX().row();
        getContentTable().add(ScreenUI.createDivider()).growX().height(DIVIDER).padTop(16f).padBottom(18f).row();
    }

    private void buildSections() {
        Table video = section("VÍDEO");
        addRow(video, "Modo de exibição", hint("Janela ou monitor inteiro"), displayMode);
        addRow(video, "Resolução da janela", resolutionHint, resolution);
        addRow(video, "Sincronização vertical", hint("Evita cortes na imagem em movimento"), vsync);
        addRow(video, "Limite de quadros", hint("Por segundo. Menos poupa energia"), fps);
        addRow(video, "Campo tático", hint("Atletas em movimento ou só os números"), athletes);

        Table sound = section("SOM");
        addRow(sound, "Volume geral", hint("Todos os sons do jogo"), withPercent(volume));
        addRow(sound, "Música do menu", hint("Relativa ao volume geral"), withPercent(music));

        Table access = section("MOVIMENTO");
        addRow(access, "Animações", hint("Reduzidas mostram tudo já no lugar"), animations);
        addRow(access, "Cenas 3D da partida", hint("Gols, cobranças, intervalo e fim de jogo"), scenes);

        Table right = new Table().top();
        right.add(sound).growX().row();
        right.add(access).grow().padTop(16f).row();

        Table columns = new Table();
        columns.add(video).uniformX().grow().top().padRight(16f);
        columns.add(right).uniformX().grow().top();
        getContentTable().add(columns).width(WIDTH - 72f).row();
    }

    private void buildFooter() {
        TextButton defaults = button("settings-restore-defaults",
            ScreenUI.createSecondaryButton(game.skin, "RESTAURAR PADRÃO"), this::restoreDefaults);
        Table buttons = getButtonTable();
        buttons.pad(12f, 26f, 16f, 26f);
        buttons.add(defaults).width(240f).height(50f);
        buttons.add(status).minWidth(0f).expandX().right().padRight(20f);
        buttons.add(cancel).width(180f).height(50f).padRight(12f);
        buttons.add(apply).width(200f).height(50f);
    }

    private Table section(String title) {
        Table section = ScreenUI.createSubtlePanel();
        section.top().pad(14f, 20f, 8f, 20f);
        section.add(ScreenUI.createSectionTitle(game.skin, title)).colspan(2).left().padBottom(4f).row();
        return section;
    }

    private void addRow(Table section, String title, Label hint, Actor control) {
        if (section.getChildren().size > 1) {
            section.add(ScreenUI.createDivider()).colspan(2).growX().height(DIVIDER).row();
        }
        Table text = new Table();
        text.add(ScreenUI.createBoldValue(game.skin, title, StyleFactory.TEXT_PRIMARY, Align.left)).left().row();
        text.add(hint).left().padTop(2f);
        section.add(text).expandX().left().height(ROW_HEIGHT).padRight(16f);
        section.add(control).width(CONTROL_WIDTH).height(46f).right().row();
    }

    private Label hint(String text) {
        return ScreenUI.createSubtitle(game.skin, text);
    }

    private Slider volumeSlider(String name, int percent) {
        Slider slider = ScreenUI.createPercentSlider(game.skin, VOLUME_STEP);
        slider.setName(name);
        slider.setValue(percent);
        return slider;
    }

    private Table withPercent(Slider slider) {
        Label percent = ScreenUI.createBoldValue(game.skin, "", StyleFactory.SOFT_YELLOW, Align.right);
        Runnable write = () -> percent.setText(value(slider) == 0 ? "MUDO" : value(slider) + "%");
        write.run();
        slider.addListener(action(() -> {
            write.run();
            GameSettings.previewVolume(value(volume), value(music));
            refresh();
        }));
        if (slider == volume) {
            // Na carreira não há música tocando: o som ao soltar dá a referência.
            slider.addListener(new InputListener() {
                @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    return true;
                }

                @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                    game.getAudio().play(GameAudio.Cue.NOTICE, 1f);
                }
            });
        }
        Table row = new Table();
        row.add(slider).growX().height(40f).padRight(12f);
        row.add(percent).width(68f);
        return row;
    }

    private void refresh() {
        boolean fullscreen = displayMode.value() == ON;
        Graphics.DisplayMode monitor = Gdx.graphics.getDisplayMode();
        resolution.setDisabled(fullscreen);
        resolutionHint.setText(fullscreen
            ? "Usa a do monitor: " + new Resolution(monitor.width, monitor.height)
            : "Tamanho da janela do jogo");
        boolean changed = !state().equals(savedState);
        apply.setDisabled(!changed);
        cancel.setText(changed ? "DESCARTAR" : "FECHAR");
        status.setText(changed ? "Há alterações não aplicadas" : "Tudo salvo");
        status.setColor(changed ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED);
    }

    /** Resumo do que está escolhido, para saber se algo mudou. */
    private String state() {
        return displayMode.value() + "|" + resolution.getSelected() + "|" + vsync.value() + "|" + fps.value()
            + "|" + animations.value() + "|" + scenes.value() + "|" + athletes.value() + "|" + value(volume) + "|" + value(music);
    }

    private void restoreDefaults() {
        displayMode.select(OFF);
        selectResolution(1280, 720);
        vsync.select(ON);
        fps.select(120);
        animations.select(ON);
        scenes.select(ON);
        athletes.select(ON);
        volume.setValue(100f);
        music.setValue(50f);
        refresh();
    }

    private void apply() {
        Resolution window = resolution.getSelected();
        boolean applied = GameSettings.saveAndApply(displayMode.value() == ON, vsync.value() == ON,
            window.width, window.height, fps.value(), value(volume), value(music));
        if (applied) {
            GameSettings.setAnimationsEnabled(animations.value() == ON);
            GameSettings.setMatchScenesEnabled(scenes.value() == ON);
            GameSettings.setPitchAthletesEnabled(athletes.value() == ON);
            hide();
            return;
        }
        Dialog error = new GameDialog("CONFIGURAÇÃO NÃO APLICADA", game.skin);
        error.text("O modo de vídeo solicitado não está disponível.\nEscolha outra resolução ou use o modo janela.");
        error.button("VOLTAR");
        error.show(getStage());
    }

    /** Vale para qualquer saída: botões, Esc ou troca de tela. */
    @Override protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage == null) GameSettings.clearVolumePreview();
    }

    /** Só tamanhos que cabem no monitor; a menor fica sempre disponível. */
    private static Array<Resolution> availableResolutions() {
        Graphics.DisplayMode monitor = Gdx.graphics.getDisplayMode();
        Array<Resolution> options = new Array<>();
        for (int[] option : GameSettings.RESOLUTIONS) {
            if (options.size == 0 || (option[0] <= monitor.width && option[1] <= monitor.height)) {
                options.add(new Resolution(option[0], option[1]));
            }
        }
        return options;
    }

    private void selectResolution(int width, int height) {
        Resolution closest = null;
        long distance = Long.MAX_VALUE;
        for (Resolution option : resolution.getItems()) {
            long dx = option.width - width;
            long dy = option.height - height;
            if (dx * dx + dy * dy < distance) {
                closest = option;
                distance = dx * dx + dy * dy;
            }
        }
        resolution.setSelected(closest);
    }

    private static int value(Slider slider) { return Math.round(slider.getValue()); }

    private static String[] labels(int[] values) {
        String[] labels = new String[values.length];
        for (int index = 0; index < values.length; index++) labels[index] = String.valueOf(values[index]);
        return labels;
    }

    private static TextButton button(String name, TextButton button, Runnable runnable) {
        button.setName(name);
        button.addListener(action(runnable));
        return button;
    }

    private static ChangeListener action(Runnable runnable) {
        return new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) { runnable.run(); }
        };
    }

    /** Opções lado a lado, com a atual marcada. */
    private final class Choice extends Table {
        private final int[] values;
        private final TextButton[] buttons;
        private int selected;

        Choice(String name, int[] values, String... labels) {
            this.values = values;
            buttons = new TextButton[values.length];
            setName(name);
            defaults().minWidth(0f).prefWidth(0f).uniformX().grow().space(6f);
            for (int index = 0; index < values.length; index++) {
                int value = values[index];
                buttons[index] = button(name + "-" + value,
                    ScreenUI.createSecondaryButton(game.skin, labels[index]), () -> {
                        select(value);
                        refresh();
                    });
                add(buttons[index]);
            }
        }

        int value() { return selected; }

        void select(int requested) {
            selected = values[0];
            for (int value : values) {
                if (Math.abs(value - requested) < Math.abs(selected - requested)) selected = value;
            }
            for (int index = 0; index < values.length; index++) {
                ScreenUI.setSelected(buttons[index], values[index] == selected);
            }
        }
    }

    private static final class Resolution {
        final int width;
        final int height;

        Resolution(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override public String toString() { return width + " × " + height; }
    }
}
