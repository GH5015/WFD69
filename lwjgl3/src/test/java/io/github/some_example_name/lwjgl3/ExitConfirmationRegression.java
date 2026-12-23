package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.screens.ClubManagementScreen;
import io.github.some_example_name.screens.MatchScreen;
import io.github.some_example_name.utils.SaveGameService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Fecha a janela do jogo real: menu, carreira aberta e partida em andamento. */
public final class ExitConfirmationRegression extends Main {
    private static String output;
    private int frame;
    private int minuteWhenAsked;
    private InputProcessor screenInput;
    private Throwable failure;
    private boolean finished;

    public static void main(String[] args) throws Exception {
        output = args.length > 0 ? args[0] : null;
        Path directory = Files.createTempDirectory("wfl-exit-");
        System.setProperty("wfl.saveDirectory", directory.toString());
        ExitConfirmationRegression game = new ExitConfirmationRegression();
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1280, 720);
            config.setForegroundFPS(60);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            require(SaveGameService.hasSave(1), "Salvar e sair não gravou a carreira");
            System.out.println("Exit confirmation: menu, cancel, running match and save-and-exit OK.");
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
            require(requestExit(), "Menu sem carreira deveria fechar direto");
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            setScreen(new ClubManagementScreen(this, playerClub));
        } else if (current == 15) {
            screenInput = Gdx.input.getInputProcessor();
            ask();
            require(button("SALVAR E SAIR") != null, "Falta a opção de salvar e sair");
        } else if (current == 45) {
            capture("exit-career.png");
            overlay().keyDown(Input.Keys.ESCAPE);
        } else if (current == 80) {
            require(!getSessionOverlay().isOpen(), "Cancelar não fechou a confirmação");
            require(Gdx.input.getInputProcessor() == screenInput, "A tela perdeu a entrada após cancelar");
            Match match = league.getNextMatchForClub(playerClub);
            setScreen(new MatchScreen(this, match, playerClub));
        } else if (current == 90) {
            require(isMatchInProgress(), "Partida não foi reconhecida como em andamento");
            requestAutosave();
        } else if (current == 95) {
            require(!SaveGameService.hasSave(), "Autosave gravou uma partida pela metade");
            ask();
            require(button("SALVAR E SAIR") == null, "Saída durante a partida não pode salvar pela metade");
            minuteWhenAsked = minute();
        } else if (current == 215) {
            capture("exit-match.png");
            require(minute() == minuteWhenAsked, "A partida continuou atrás da confirmação");
            click(button("CANCELAR"));
        } else if (current == 560) {
            require(minute() > minuteWhenAsked, "A partida não voltou a andar após cancelar");
            setScreen(new ClubManagementScreen(this, playerClub));
        } else if (current == 575) {
            ask();
        } else if (current == 600) {
            finished = true;
            click(button("SALVAR E SAIR"));
        } else if (current == 700) {
            throw new AssertionError("Salvar e sair não encerrou o jogo");
        }
    }

    private void ask() {
        require(!requestExit(), "Carreira ativa fechou sem perguntar");
        require(getSessionOverlay().isOpen(), "Confirmação não abriu");
    }

    private int minute() {
        try {
            java.lang.reflect.Field field = MatchScreen.class.getDeclaredField("currentMinute");
            field.setAccessible(true);
            return field.getInt(getScreen());
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private Stage overlay() { return getSessionOverlay().getStage(); }

    private TextButton button(String text) { return find(overlay().getRoot(), text); }

    private static TextButton find(Group group, String text) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof TextButton && text.contentEquals(((TextButton) actor).getText())) return (TextButton) actor;
            TextButton nested = actor instanceof Group ? find((Group) actor, text) : null;
            if (nested != null) return nested;
        }
        return null;
    }

    private void click(Actor actor) {
        require(actor != null, "Botão não encontrado");
        Stage stage = overlay();
        Vector2 point = stage.stageToScreenCoordinates(
            actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2f, actor.getHeight() / 2f)));
        stage.touchDown((int) point.x, (int) point.y, 0, 0);
        stage.touchUp((int) point.x, (int) point.y, 0, 0);
    }

    private static void capture(String name) {
        if (output == null) return;
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(output + "/" + name), image, 6, true);
        image.dispose();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
