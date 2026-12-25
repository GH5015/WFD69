package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.screens.ClubManagementScreen;
import io.github.some_example_name.screens.PlayerProfileScreen;
import io.github.some_example_name.utils.AppearanceEditorDialog;
import io.github.some_example_name.utils.PlayerAppearance;
import io.github.some_example_name.utils.PlayerPortrait;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Retratos nas telas: a foto sai, o editor muda a ficha, o ajuste fica gravado e a imagem vira arquivo. */
public final class PortraitRegression extends Main {
    private final Path captures;
    private Throwable failure;
    private boolean finished;
    private int step, waited;
    private Player star;
    private PlayerAppearance before;

    private PortraitRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-portraits-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        System.setProperty("user.home", temporary.toString());
        PortraitRegression game = new PortraitRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(temporary.toString().replace('\\', '/') + "/", Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1600, 900);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            System.out.println("Portraits: gallery, profile, editor, saved look and exported picture OK.");
        } finally {
            try (Stream<Path> files = java.nio.file.Files.walk(temporary)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Override public void render() {
        super.render();
        if (failure != null || finished) return;
        try { advance(); } catch (Throwable problem) { failure = problem; Gdx.app.exit(); }
    }

    private void advance() throws Exception {
        switch (step) {
            case 0:
                initializeNewCareer();
                Club club = league.getClubs().get(0);
                selectPlayerClub(club);
                star = club.getSquad().get(0);
                for (Player player : club.getSquad()) if (player.getOverall() > star.getOverall()) star = player;
                setScreen(new ClubManagementScreen(this, club));
                step++;
                break;
            case 1:
                if (!developed("a lista do elenco")) return;
                capture("elenco");
                setScreen(new PlayerProfileScreen(this, playerClub, star));
                step++;
                break;
            case 2:
                if (!developed("o perfil")) return;
                capture("perfil");
                before = PlayerAppearance.of(star);
                click(named("edit-appearance"));
                step++;
                break;
            case 3:
                if (++waited < 30 || !developed("o editor")) return;
                capture("editor");
                AppearanceEditorDialog editor = find(stage().getRoot(), AppearanceEditorDialog.class);
                click(named("CUT+"));
                click(named("BEARD-"));
                click(named("SKIN+"));
                for (String[] pick : new String[][]{{"aba-olhos", "EYE_MODEL+", "olhos"}, {"aba-nariz", "NOSE_MODEL+", "nariz"}, {"aba-rosto", "JAW_MODEL+", "rosto"}}) {
                    PlayerAppearance until = editor.getLook();
                    click(named(pick[0]));
                    click(named(pick[1]));
                    require(!editor.getLook().equals(until), "A aba " + pick[2] + " não mudou o rosto");
                }
                require(!editor.getLook().equals(before), "As setas não mudaram a ficha");
                require(PlayerAppearance.of(star).equals(before), "O editor gravou antes de confirmar");
                step++;
                break;
            case 4:
                if (!developed("a prévia")) return;
                capture("editor-mudado");
                click(button("SALVAR IMAGEM"));
                FileHandle[] pictures = Gdx.files.external("WorldFD69/retratos").list(".png");
                require(pictures.length == 1, "A imagem não foi salva");
                Pixmap picture = new Pixmap(pictures[0]);
                require(picture.getWidth() == 1024 && (picture.getPixel(4, 4) & 255) == 0 && (picture.getPixel(512, 480) & 255) == 255, "Imagem sem fundo transparente ou vazia");
                picture.dispose();
                if (captures != null) pictures[0].copyTo(Gdx.files.absolute(captures.resolve("exportada.png").toString()));
                PlayerAppearance wanted = find(stage().getRoot(), AppearanceEditorDialog.class).getLook();
                click(button("SALVAR"));
                require(PlayerAppearance.of(star).equals(wanted), "O ajuste não foi aplicado");
                PlayerAppearance.save(star, PlayerAppearance.original(star.getName(), star.getNationality()));
                require(PlayerAppearance.of(star).equals(before), "Voltar ao original não desfez o ajuste");
                step++;
                break;
            default:
                if (!developed("o retrato refeito")) return;
                finished = true;
                Gdx.app.exit();
        }
    }

    /** Espera a foto de todos os retratos à vista; o escultor trabalha em outra linha. */
    private boolean developed(String where) {
        List<PlayerPortrait> shown = new ArrayList<>();
        portraits(stage().getRoot(), shown);
        int missing = 0;
        for (PlayerPortrait portrait : shown) if (portrait.isDeveloped()) missing++;
        boolean ready = !shown.isEmpty() && missing >= Math.min(shown.size(), 12);
        if (ready) { waited = 0; return true; }
        require(++waited < 2500, "Os retratos não apareceram em " + where + ": " + missing + " de " + shown.size());
        return false;
    }

    private static void portraits(Actor actor, List<PlayerPortrait> found) {
        if (actor instanceof PlayerPortrait) found.add((PlayerPortrait) actor);
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) portraits(child, found);
    }

    private Actor named(String name) {
        Actor actor = stage().getRoot().findActor(name);
        require(actor != null, "Não achei " + name);
        return actor;
    }

    private Actor button(String text) {
        Actor found = button(find(stage().getRoot(), AppearanceEditorDialog.class), text);
        require(found != null, "Não achei o botão " + text);
        return found;
    }

    private static Actor button(Actor actor, String text) {
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton
            && ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) actor).getText().toString().equals(text)) return actor;
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) {
            Actor found = button(child, text);
            if (found != null) return found;
        }
        return null;
    }

    private static <A extends Actor> A find(Actor actor, Class<A> type) {
        if (type.isInstance(actor)) return type.cast(actor);
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) {
            A found = find(child, type);
            if (found != null) return found;
        }
        return null;
    }

    private static void click(Actor actor) {
        for (InputEvent.Type type : new InputEvent.Type[]{InputEvent.Type.touchDown, InputEvent.Type.touchUp}) {
            InputEvent event = new InputEvent();
            event.setType(type);
            event.setStageX(actor.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(5f, 5f)).x);
            event.setStageY(actor.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(5f, 5f)).y);
            actor.fire(event);
        }
    }

    private Stage stage() {
        try {
            Field field = getScreen().getClass().getDeclaredField("stage");
            field.setAccessible(true);
            return (Stage) field.get(getScreen());
        } catch (ReflectiveOperationException missing) { throw new AssertionError(missing); }
    }

    private void capture(String name) {
        if (captures == null) return;
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(captures.resolve(name + ".png").toString()), image, 6, true);
        image.dispose();
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
