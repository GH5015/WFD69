package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Group;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.BoardObjectiveService;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.screens.BoardScreen;
import io.github.some_example_name.screens.ClubManagementScreen;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Faixa da diretoria no elenco, avaliações da temporada e tela de objetivos. */
public final class BoardScreenRegression extends Main {
    private final Path captures;
    private final List<String> issues = new ArrayList<>();
    private final Vector2 cursor = new Vector2();
    private Throwable failure;
    private boolean finished;
    private int frame;

    private BoardScreenRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-board-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        BoardScreenRegression game = new BoardScreenRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(temporary.toString().replace('\\', '/') + "/", Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1600, 900);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            require(game.issues.isEmpty(), "Layout: " + game.issues);
            System.out.println("Board: squad strip, confidence, checkpoints and objectives OK.");
        } finally {
            try (Stream<Path> files = java.nio.file.Files.walk(temporary)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Override public void render() {
        super.render();
        if (failure != null || finished) return;
        try { step(++frame); } catch (Throwable problem) { failure = problem; Gdx.app.exit(); }
    }

    private void step(int current) throws Exception {
        if (current == 2) {
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            setScreen(new ClubManagementScreen(this, playerClub));
        } else if (current == 6) {
            audit("elenco-faixa");
            require(playerClub.getBoardCheckpoint(1969, "INICIO") >= 0, "A avaliação inicial não foi registrada");
            click(actor("board-strip"));
            require(getScreen() instanceof BoardScreen, "A faixa do elenco não abre a Diretoria");
        } else if (current == 8) {
            settle(2f);
        } else if (current == 9) {
            audit("diretoria-inicio");
            int played = 0;
            for (Match match : league.getSchedule()) {
                if (played++ > 150) break;
                match.setHomeGoals(played % 4);
                match.setAwayGoals(played % 3);
                match.setPlayed(true);
            }
            playerClub.recordBoardCheckpoint(1969, "MEIO", 38);
            setScreen(new BoardScreen(this, playerClub));
        } else if (current == 11) {
            settle(2f);
        } else if (current == 12) {
            audit("diretoria-meio");
            Field field = BoardScreen.class.getDeclaredField("evaluation");
            field.setAccessible(true);
            require(((BoardObjectiveService.Evaluation) field.get(getScreen())).getConfidence()
                == BoardObjectiveService.evaluate(league, playerClub, managerCareer).getConfidence(), "Confianças diferentes");
            click(actor("navigation-DIRETORIA"));
            setScreen(new BoardScreen(this, league.getClubs().stream().filter(club -> club.getName().startsWith("Baghdad")).findFirst().get()));
        } else if (current == 14) {
            settle(2f);
        } else if (current == 15) {
            audit("diretoria-outro-clube");
            finished = true;
            Gdx.app.exit();
        }
    }

    private Stage stage() {
        try {
            Field field = getScreen().getClass().getDeclaredField("stage");
            field.setAccessible(true);
            return (Stage) field.get(getScreen());
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private Actor actor(String name) {
        Actor actor = stage().getRoot().findActor(name);
        require(actor != null, "Faltou na tela: " + name);
        return actor;
    }

    private void click(Actor actor) {
        cursor.set(actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2f, actor.getHeight() / 2f)));
        Actor hit = stage().hit(cursor.x, cursor.y, true);
        require(hit != null && (hit == actor || hit.isDescendantOf(actor)), "Controle coberto: " + actor.getName());
        stage().stageToScreenCoordinates(cursor);
        stage().touchDown(Math.round(cursor.x), Math.round(cursor.y), 0, Input.Buttons.LEFT);
        stage().touchUp(Math.round(cursor.x), Math.round(cursor.y), 0, Input.Buttons.LEFT);
    }

    private void settle(float seconds) { for (float time = 0f; time < seconds; time += .05f) stage().act(.05f); }

    private void audit(String name) {
        for (String issue : LayoutAudit.inspect(stage())) issues.add(name + ": " + issue);
        capture(name);
    }

    private static Object call(Object target, String name, Class<?>[] types, Object... values) throws Exception {
        java.lang.reflect.Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, values);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private void capture(String name) {
        if (captures == null) return;
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        java.nio.ByteBuffer data = pixels.getPixels();
        for (int i = 3; i < data.capacity(); i += 4) data.put(i, (byte) 255);
        FileHandle file = Gdx.files.absolute(captures.resolve(name + ".png").toString());
        file.parent().mkdirs();
        PixmapIO.writePNG(file, pixels, -1, true);
        pixels.dispose();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
