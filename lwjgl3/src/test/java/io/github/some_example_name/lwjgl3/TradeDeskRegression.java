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
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.IncomingTradeOfferService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeDesk;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.screens.TradeHubScreen;
import io.github.some_example_name.screens.TradeScreen;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Mercado de trocas: necessidades, lista de transferíveis, sugestões, resposta e proposta recebida. */
public final class TradeDeskRegression extends Main {
    private final Path captures;
    private final List<String> issues = new ArrayList<>();
    private final Vector2 cursor = new Vector2();
    private Throwable failure;
    private boolean finished;
    private int frame;
    private Club partner;

    private TradeDeskRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-trade-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        TradeDeskRegression game = new TradeDeskRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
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
            System.out.println("Trade desk: market, transfer list, ideas, answer and incoming offer OK.");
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
            partner = league.getClubs().get(9);
            setScreen(new TradeHubScreen(this, playerClub));
        } else if (current == 6) {
            audit("mercado");
            click(actor("trade-list-add"));
            settle(.6f);
        } else if (current == 7) {
            audit("mercado-lista");
            league.getTradeDesk().toggleListed(playerClub, playerClub.getSquad().get(14));
            league.getTradeDesk().toggleListed(playerClub, playerClub.getSquad().get(15));
            setScreen(new TradeHubScreen(this, playerClub));
        } else if (current == 9) {
            audit("mercado-com-lista");
            TradeOffer offer = new TradeOffer(playerClub, partner);
            offer.addPlayerToReceive(strongest(partner));
            offer.addPlayerToGive(playerClub.getStartingXI().get(3));
            setScreen(new TradeScreen(this, playerClub, offer));
        } else if (current == 12) {
            settle(1.5f);
        } else if (current == 13) {
            audit("troca-mesa");
            click(actor("trade-ideas"));
            settle(1f);
            require(stage().getRoot().findActor("trade-ideas-dialog") != null, "Sugestões não abriram");
            require(league.getTradeDesk().patience(partner, league.getCurrentDate()) == TradeDesk.MAX_PATIENCE, "Consulta gastou paciência");
        } else if (current == 14) {
            audit("troca-sugestoes");
            TextButton load = find((Group) actor("trade-ideas-dialog"), "LEVAR À MESA");
            if (load != null) click(load); else setScreen(new TradeScreen(this, playerClub, partner));
        } else if (current == 17) {
            settle(1.5f);
        } else if (current == 18) {
            audit("troca-pronta");
            TradeOffer low = new TradeOffer(playerClub, partner);
            low.addPlayerToReceive(strongest(partner));
            low.addPlayerToGive(playerClub.getStartingXI().get(3));
            setScreen(new TradeScreen(this, playerClub, low));
        } else if (current == 20) {
            call(getScreen(), "analyzeOffer", new Class<?>[0]);
            settle(3f);
        } else if (current == 21) {
            actor("trade-feedback-dialog");
            audit("troca-resposta");
            require(league.getTradeDesk().patience(partner, league.getCurrentDate()) == 1, "Provocação deveria custar dois pontos");
            for (int day = 0; day < 40 && league.getPendingIncomingTradeOffer() == null; day++) {
                league.advanceDateOneDay();
                IncomingTradeOfferService.processWeeklyOffer(league, playerClub);
            }
            require(league.getPendingIncomingTradeOffer() != null, "A lista de trocas não atraiu proposta");
            setScreen(new TradeHubScreen(this, playerClub));
        } else if (current == 24) {
            settle(2f);
        } else if (current == 25) {
            audit("troca-recebida");
            finished = true;
            Gdx.app.exit();
        }
    }

    private static Player strongest(Club club) {
        return club.getSquad().stream().max(java.util.Comparator.comparingInt(Player::getOverall)).get();
    }

    private static TextButton find(Group group, String text) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof TextButton && text.contentEquals(((TextButton) actor).getText())) return (TextButton) actor;
            TextButton nested = actor instanceof Group ? find((Group) actor, text) : null;
            if (nested != null) return nested;
        }
        return null;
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
