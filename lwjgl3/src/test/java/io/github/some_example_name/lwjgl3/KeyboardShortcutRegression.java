package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import io.github.some_example_name.Main;
import io.github.some_example_name.screens.CareerIntroScreen;
import io.github.some_example_name.screens.ClubManagementScreen;
import io.github.some_example_name.screens.FreeAgencyScreen;
import io.github.some_example_name.screens.MatchScreen;
import io.github.some_example_name.screens.MenuScreen;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Stream;

/** Atalhos nas telas reais e o som contínuo pedido por cada uma. */
public final class KeyboardShortcutRegression extends Main {
    private int frame;
    private Date date;
    private Throwable failure;
    private boolean finished;

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("wfl-keys-");
        System.setProperty("wfl.saveDirectory", directory.toString());
        KeyboardShortcutRegression game = new KeyboardShortcutRegression();
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1280, 720);
            config.setForegroundFPS(60);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            System.out.println("Keyboard shortcuts: day advance, search field, dialogs and match controls OK.");
        } finally {
            try (Stream<Path> files = Files.walk(directory)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Override public void render() {
        super.render();
        if (failure != null) return;
        try { step(++frame); } catch (Throwable problem) { failure = problem; Gdx.app.exit(); }
    }

    private void step(int current) {
        if (current == 5) {
            require(getScreen() instanceof MenuScreen && getAudio().isMenuMusicRequested(), "Menu sem música");
            setScreen(new CareerIntroScreen(this, () -> new MenuScreen(this)));
            // Sem o reprodutor de vídeo, a abertura volta sozinha para o menu.
            require(getAudio().isMenuMusicRequested() == getScreen() instanceof MenuScreen,
                "A música tocaria por cima do vídeo de abertura");
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            setScreen(new FreeAgencyScreen(this, playerClub));
            date = league.getCurrentDate();
        } else if (current == 10) {
            TextField search = new TextField("", skin);
            stage().addActor(search);
            stage().setKeyboardFocus(search);
            press(Input.Keys.SPACE);
            stage().setKeyboardFocus(null);
            search.remove();
        } else if (current == 200) {
            require(league.getCurrentDate().equals(date), "Espaço na busca avançou o dia");
            press(Input.Keys.SPACE);
            press(Input.Keys.SPACE);
        } else if (current == 440) {
            long days = Math.round((league.getCurrentDate().getTime() - date.getTime()) / 86_400_000d);
            require(days == 1, "Espaço deveria avançar exatamente um dia, avançou " + days);
            date = league.getCurrentDate();
            setScreen(new ClubManagementScreen(this, playerClub));
        } else if (current == 450) {
            // A janela de saída cobre a tela: a tecla não pode atravessá-la.
            requestExit();
            press(Input.Keys.SPACE);
            getSessionOverlay().getStage().keyDown(Input.Keys.ESCAPE);
        } else if (current == 520) {
            require(!getSessionOverlay().isOpen(), "Esc não fechou a confirmação");
            require(league.getCurrentDate().equals(date), "Espaço avançou o dia por trás da confirmação");
            setScreen(new MatchScreen(this, league.getNextMatchForClub(playerClub), playerClub));
        } else if (current == 540) {
            require(getAudio().getCrowdTarget() > 0f, "Partida sem torcida");
            press(Input.Keys.SPACE);
            require(paused(), "Espaço não pausou a partida");
            getScreen().pause();
            getScreen().resume();
            require(paused(), "Minimizar a janela desfez a pausa");
            press(Input.Keys.SPACE);
            require(!paused(), "Espaço não retomou a partida");
            press(Input.Keys.NUM_1);
            require(speed() == 1f, "Tecla 1 não escolheu 1x");
            press(Input.Keys.NUM_2);
            require(speed() == 2.5f, "Tecla 2 não escolheu 2.5x");
            press(Input.Keys.T);
            require(stage().getRoot().findActor("match-tactics-content") != null, "T não abriu as táticas");
        } else if (current == 580) {
            press(Input.Keys.SPACE);
            press(Input.Keys.T);
            require(paused(), "Espaço retomou a partida atrás das táticas");
            setScreen(new ClubManagementScreen(this, playerClub));
            require(getAudio().getCrowdTarget() == 0f, "A torcida continuou fora da partida");
            finished = true;
            Gdx.app.exit();
        }
    }

    private void press(int key) { Gdx.input.getInputProcessor().keyDown(key); }
    private Stage stage() { return (Stage) Gdx.input.getInputProcessor(); }
    private boolean paused() { return (Boolean) read("paused"); }
    private float speed() { return (Float) read("timeScale"); }

    private Object read(String name) {
        try {
            Field field = MatchScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(getScreen());
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
