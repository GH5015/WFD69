package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.screens.ClubProfileScreen;
import io.github.some_example_name.screens.ClubSelectionScreen;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Roda do mouse sem clique, abas da seleção de clubes e sala de troféus do perfil. */
public final class ClubScreensRegression extends Main {
    private static final String[] SELECTION = {"O CLUBE", "ELENCO", "FINANÇAS E EQUIPE", "DIRETORIA", "RIVAIS E TAÇAS"};
    private static final String[] PROFILE = {"RESUMO", "SALA DE TROFÉUS", "HISTÓRIA", "INFRAESTRUTURA"};
    private final Path captures;
    private final List<String> issues = new ArrayList<>();
    private final Vector2 cursor = new Vector2();
    private Throwable failure;
    private boolean finished;
    private int frame;
    private float rolled;

    private ClubScreensRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-clubs-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        ClubScreensRegression game = new ClubScreensRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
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
            System.out.println("Club screens: hover scroll, selection tabs and trophy room OK.");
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
            // Só a posição do mouse é simulada; o restante passa pelo caminho real do jogo.
            final Input real = Gdx.input;
            Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> {
                if (args == null && "getX".equals(method.getName())) return Math.round(cursor.x);
                if (args == null && "getY".equals(method.getName())) return Math.round(cursor.y);
                try { return method.invoke(real, args); } catch (InvocationTargetException problem) { throw problem.getCause(); }
            });
            initializeNewCareer();
            setScreen(new ClubSelectionScreen(this));
        } else if (current == 6) {
            require(stage().getScrollFocus() == null, "Foco antes de o mouse chegar à lista");
            stage().scrolled(0f, 3f);
            point(list());
        } else if (current == 8) {
            require(stage().getScrollFocus() == list(), "Passar o mouse não ativou a lista");
            stage().scrolled(0f, 3f);
            rolled = list().getScrollY();
            require(rolled > 0f, "A roda não moveu a lista");
            Actor select = find(stage().getRoot(), SelectBox.class);
            click(select);
        } else if (current == 10) {
            Actor focus = stage().getScrollFocus();
            require(focus instanceof SelectBox.SelectBoxScrollPane, "A lista suspensa perdeu a roda para a tabela");
            point(list());
        } else if (current == 12) {
            require(stage().getScrollFocus() instanceof SelectBox.SelectBoxScrollPane, "Tabela roubou a roda da lista suspensa");
            stage().keyDown(Input.Keys.ESCAPE);
            setScreen(new ClubSelectionScreen(this));
            cursor.set(2f, 2f);
        } else if (current >= 20 && current < 20 + SELECTION.length * 6) {
            tab("detailTab", SELECTION, "selecao", (current - 20) / 6, (current - 20) % 6);
        } else if (current == 52) {
            Club club = league.getClubs().get(0);
            selectPlayerClub(club);
            club.getSquad().get(0).addGoal();
            Field year = league.getClass().getDeclaredField("currentSeason");
            year.setAccessible(true);
            for (int season = 1969; season < 1975; season++) {
                year.setInt(league, season);
                league.getHistory().captureSeason(league);
            }
            year.setInt(league, 1975);
            Club champion = league.getClubs().stream().filter(c -> c.getName().equals(league.getHistory().findSeason(1974).getChampion())).findFirst().get();
            require(champion.getSeasonHistories().size() == 6 && "Campeão".equals(champion.getSeasonHistories().get(0).getCopaResult()), "Campanhas não arquivadas");
            setScreen(new ClubProfileScreen(this, champion));
        } else if (current >= 60 && current < 60 + PROFILE.length * 6) {
            tab("activeTab", PROFILE, "perfil", (current - 60) / 6, (current - 60) % 6);
        } else if (current == 90) {
            Club expansion = io.github.some_example_name.model.LeagueExpansionService.createClub(
                io.github.some_example_name.model.LeagueExpansionService.allFranchises().get(0));
            setScreen(new ClubProfileScreen(this, expansion));
        } else if (current >= 96 && current < 96 + 12) {
            tab("activeTab", PROFILE, "perfil-expansao", (current - 96) / 6, (current - 96) % 6);
        } else if (current == 110) {
            finished = true;
            Gdx.app.exit();
        }
    }

    private void tab(String field, String[] names, String prefix, int index, int phase) throws Exception {
        Screen screen = getScreen();
        if (phase == 0) {
            Field active = screen.getClass().getDeclaredField(field);
            active.setAccessible(true);
            active.set(screen, names[index]);
            screen.show();
        } else if (phase == 5) {
            for (String issue : LayoutAudit.inspect(stage())) issues.add(prefix + "/" + names[index] + ": " + issue);
            capture(prefix + "-" + (index + 1));
        }
    }

    private Stage stage() {
        try {
            Field field = getScreen().getClass().getDeclaredField("stage");
            field.setAccessible(true);
            return (Stage) field.get(getScreen());
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private ScrollPane list() { return (ScrollPane) stage().getRoot().findActor("club-list"); }

    private void point(Actor actor) {
        cursor.set(actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2f, actor.getHeight() / 2f)));
        stage().stageToScreenCoordinates(cursor);
    }

    private void click(Actor actor) {
        point(actor);
        stage().touchDown(Math.round(cursor.x), Math.round(cursor.y), 0, Input.Buttons.LEFT);
        stage().touchUp(Math.round(cursor.x), Math.round(cursor.y), 0, Input.Buttons.LEFT);
    }

    private static Actor find(Group group, Class<?> type) {
        for (Actor actor : group.getChildren()) {
            if (type.isInstance(actor)) return actor;
            Actor nested = actor instanceof Group ? find((Group) actor, type) : null;
            if (nested != null) return nested;
        }
        return null;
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
