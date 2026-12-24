package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.GameSettings;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Abre, muda, descarta e aplica as configurações do menu inicial com cliques reais. */
public final class SettingsDialogRegression extends Main {
    private final Path captures;
    private int frame;
    private Throwable failure;
    private boolean finished;

    private SettingsDialogRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        // As preferências de quem roda o teste não podem ser tocadas.
        Path preferences = java.nio.file.Files.createTempDirectory("wfl-settings-");
        SettingsDialogRegression game = new SettingsDialogRegression(
            args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(preferences.toString().replace('\\', '/') + "/", Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1280, 720);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            System.out.println("Settings dialog: preview, discard, defaults and apply OK.");
        } finally {
            try (Stream<Path> files = java.nio.file.Files.walk(preferences)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Override public void render() {
        super.render();
        if (failure != null || finished) return;
        try { step(++frame); } catch (Throwable problem) { failure = problem; Gdx.app.exit(); }
    }

    private void step(int current) {
        if (current == 3) {
            open();
            require(apply().isDisabled(), "Aplicar sem nada mudado");
            require(checked("settings-display-mode-0") && checked("settings-vsync-1")
                && checked("settings-fps-limit-120") && checked("settings-animations-1"), "Valores iniciais");
            capture("aberta");

            click("settings-fps-limit-60");
            require(checked("settings-fps-limit-60") && !checked("settings-fps-limit-120"), "Seleção única");
            require(!apply().isDisabled(), "Mudança não liberou Aplicar");
            click("settings-fps-limit-120");
            require(apply().isDisabled(), "Voltar ao valor salvo ainda conta como mudança");

            click("settings-display-mode-1");
            require(((SelectBox<?>) find("settings-resolution")).isDisabled(), "Resolução ativa em tela cheia");
            clickAt("settings-volume", .2f);
            int chosen = Math.round(((Slider) find("settings-volume")).getValue());
            require(chosen > 5 && chosen < 40 && chosen % 5 == 0, "Volume no clique: " + chosen);
            require(near(GameSettings.getMasterVolume(), chosen / 100f), "Volume não é ouvido ao ajustar");
            require(GameSettings.getVolumePercent() == 100, "Volume gravado antes de aplicar");
            capture("alterada");

            stage().keyDown(Input.Keys.ESCAPE);
        } else if (current == 6) {
            settle();
            require(find("settings-dialog") == null, "Esc não fechou");
            require(near(GameSettings.getMasterVolume(), 1f) && !GameSettings.isFullscreen(), "Descartar manteve algo");
        } else if (current == 9) {
            open();
            click("settings-fps-limit-144");
            click("settings-vsync-0");
            click("settings-animations-0");
            clickAt("settings-music", .02f);
            click("settings-apply");
            settle();
            require(find("settings-dialog") == null, "Aplicar não fechou");
            require(GameSettings.getFpsLimit() == 144 && !GameSettings.isVsyncEnabled()
                && !GameSettings.areAnimationsEnabled() && GameSettings.getMusicVolumePercent() == 0
                && GameSettings.getVolumePercent() == 100, "Escolhas não gravadas");
        } else if (current == 15) {
            open();
            require(checked("settings-fps-limit-144") && checked("settings-vsync-0")
                && checked("settings-animations-0"), "Escolhas não reabertas");
            click("settings-restore-defaults");
            require(checked("settings-fps-limit-120") && checked("settings-vsync-1")
                && checked("settings-animations-1"), "Padrão não restaurado");
            require(GameSettings.getFpsLimit() == 144, "Restaurar gravou antes de aplicar");
            click("settings-cancel");
            settle();
            require(find("settings-dialog") == null && GameSettings.getMusicVolume() == 0f, "Descartar após restaurar");
            finished = true;
            Gdx.app.exit();
        }
    }

    private void open() {
        click("menu-settings-button");
        settle();
        require(find("settings-dialog") != null, "Configurações não abriram");
        Actor dialog = find("settings-dialog");
        require(dialog.getX() >= 0f && dialog.getTop() <= stage().getHeight(), "Janela fora da tela");
    }

    private Stage stage() { return (Stage) Gdx.input.getInputProcessor(); }
    private Actor find(String name) { return stage().getRoot().findActor(name); }
    private boolean checked(String name) { return ((Button) find(name)).isChecked(); }
    private TextButton apply() { return (TextButton) find("settings-apply"); }
    private void click(String name) { clickAt(name, .5f); }

    private void clickAt(String name, float across) {
        Actor actor = find(name);
        require(actor != null, name + " não existe");
        Vector2 point = actor.localToStageCoordinates(new Vector2(actor.getWidth() * across, actor.getHeight() / 2f));
        Actor hit = stage().hit(point.x, point.y, true);
        require(hit != null && hit.isDescendantOf(actor), name + " está coberto");
        stage().stageToScreenCoordinates(point);
        stage().touchDown(Math.round(point.x), Math.round(point.y), 0, Input.Buttons.LEFT);
        stage().touchUp(Math.round(point.x), Math.round(point.y), 0, Input.Buttons.LEFT);
        stage().act(0f);
    }

    private void settle() { for (int index = 0; index < 40; index++) stage().act(1f / 30f); }

    private void capture(String name) {
        if (captures == null) return;
        // O botão fica com aparência de pressionado por um décimo de segundo.
        try { Thread.sleep(150L); } catch (InterruptedException stop) { Thread.currentThread().interrupt(); }
        stage().act(0f);
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage().draw();
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        // Sem transparência: o fundo escurecido apareceria claro na imagem.
        for (int index = 3; index < pixels.getPixels().limit(); index += 4) pixels.getPixels().put(index, (byte) 255);
        FileHandle file = Gdx.files.absolute(captures.resolve("configuracoes-" + name + ".png").toString());
        file.parent().mkdirs();
        PixmapIO.writePNG(file, pixels, -1, true);
        pixels.dispose();
    }

    private static boolean near(float left, float right) { return Math.abs(left - right) < .001f; }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
