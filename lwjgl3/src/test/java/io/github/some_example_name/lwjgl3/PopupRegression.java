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
import io.github.some_example_name.model.*;
import io.github.some_example_name.screens.*;
import io.github.some_example_name.utils.GameDialog;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Pop-ups do dia a dia: faixa de título, fatos, papel de cada botão, Esc e Enter. E o melhor time explicado. */
public final class PopupRegression extends Main {
    private final Path captures;
    private final List<String> issues = new ArrayList<>();
    private final Vector2 cursor = new Vector2();
    private Throwable failure;
    private boolean finished;
    private int frame;
    private Object answer;

    private PopupRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-match-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        PopupRegression game = new PopupRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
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
            System.out.println("Popups: titles, facts, button roles, Esc and Enter, best lineup notice OK.");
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

    private final List<String> names = new ArrayList<>();
    private final List<Runnable> steps = new ArrayList<>();
    private void add(String name, Runnable action) { names.add(name); steps.add(action); }

    private void script() {
        add("sair", () -> {
            GameDialog dialog = new GameDialog("SAIR DO JOGO", skin) { @Override protected void result(Object choice) { answer = choice; } };
            dialog.text("Deseja salvar o progresso antes de sair?").button("CANCELAR", "cancel").button("SAIR SEM SALVAR", "exit").button("SALVAR E SAIR", "save");
            open(new StaffScreen(this, playerClub), dialog);
        });
        add(null, () -> {
            answer = null;
            stage().keyDown(Input.Keys.ENTER);
        });
        add(null, () -> {
            require(answer == null, "Enter não pode decidir entre várias opções");
            stage().keyDown(Input.Keys.ESCAPE);
        });
        add(null, () -> require("cancel".equals(answer), "Esc deveria cancelar: " + answer));
        add("aviso", () -> {
            GameDialog dialog = new GameDialog("CARREIRA SALVA", skin) { @Override protected void result(Object choice) { answer = "ok"; } };
            dialog.text("Progresso salvo no Slot 1.").button("CONTINUAR");
            answer = null;
            open(new StaffScreen(this, playerClub), dialog);
        });
        add(null, () -> stage().keyDown(Input.Keys.ENTER));
        add(null, () -> require("ok".equals(answer), "Enter deveria fechar o aviso"));
        add("estrutura-ampliar", () -> {
            setScreen(new StaffScreen(this, playerClub));
            invoke("confirmFacility", new Class<?>[] {ClubFacility.class, boolean.class}, ClubFacility.values()[0], true);
        });
        add("estrutura-reduzir", () -> {
            setScreen(new StaffScreen(this, playerClub));
            invoke("confirmFacility", new Class<?>[] {ClubFacility.class, boolean.class}, ClubFacility.values()[0], false);
        });
        add("capitao", () -> {
            try { set(playerClub, "captain", playerClub.getCaptain()); set(playerClub, "captainChosen", true); } catch (Exception problem) { throw new AssertionError(problem); }
            setScreen(new LockerRoomScreen(this, playerClub));
            invoke("confirmCaptain", new Class<?>[] {Player.class}, playerClub.getCaptain() == playerClub.getSquad().get(5) ? playerClub.getSquad().get(6) : playerClub.getSquad().get(5));
            actor("captain-dialog");
        });
        add("lesao-na-partida", () -> incident(injury()));
        add("vermelho-na-partida", () -> incident(new MatchEvent(71, "Entrada dura no meio-campo e o árbitro não hesitou.", "CARTAO VERMELHO", true)));
        add("laudo", () -> { queueSquadAlert(injury()); setScreen(new ClubManagementScreen(this, playerClub)); });
        add("suspensao", () -> {
            queueSquadAlert(new MatchEvent(71, "Capitão expulso por acúmulo de cartões.", "CARTAO", true));
            setScreen(new ClubManagementScreen(this, playerClub));
        });
        add("observacao", () -> open(new DraftScoutingScreen(this, playerClub, draftScoutManager),
            new RemoveScoutTargetDialog(skin, new ScoutTarget(draftClass.get(0)), draftScoutManager, () -> { })));
        add("ajuda", () -> { setScreen(new MenuScreen(this)); GameHelpDialog.show(this, stage()); });
        add("slots", () -> { setScreen(new StaffScreen(this, playerClub)); SaveSlotDialog.showSave(this, stage(), null); });
        add("jogador", () -> {
            setScreen(new PreMatchScreen(this, league.getNextMatchForClub(playerClub), playerClub));
            invoke("showPlayerModal", new Class<?>[] {Player.class}, playerClub.getSquad().get(3));
        });
        add("escalacao", () -> open(new StaffScreen(this, playerClub), new LineupDialog(this, playerClub)));
        add("substituicao", () -> open(new StaffScreen(this, playerClub), new SubstitutionDialog(this, playerClub, 1, () -> { })));
        add(null, () -> {
            playerClub.autoSelectXI();
            for (Player player : new ArrayList<>(playerClub.getStartingXI()).subList(3, 6)) tire(player);
            setScreen(new TacticsScreen(this, playerClub));
        });
        add("melhor-time", () -> {
            click(actor("tactics-best"));
            require(playerClub.getStartingXI().size() == 11 && stage().getRoot().findActor("tactics-notice") != null, "O melhor time não explicou a escolha");
        });
        add("rodada", () -> {
            Match match;
            for (int count = 0; count < 45 && (match = league.getNextMatch()) != null; count++) {
                while (league.getCurrentDate().before(match.getDate())) league.advanceDateOneDay();
                matchEngine.simulate(match);
                league.advanceMatch();
            }
            setScreen(new StaffScreen(this, playerClub));
            require(RoundSummaryDialog.showPending(stage(), this, playerClub), "A rodada terminou sem resumo");
            require(stage().getRoot().findActor("round-table") != null, "O resumo veio sem a tabela");
        });
        add("proposta-espera", () -> {
            setScreen(new StaffScreen(this, playerClub));
            search();
            waitingShown = actor("trade-search") != null && league.getPendingIncomingTradeOffer() == null;
            int before = resumed;
            require(!search() && resumed == before, "Abriu duas buscas ao mesmo tempo");
        });
        add("proposta-recebida", () -> {
            require(waitingShown, "A espera não apareceu antes da proposta");
            await();
            // Semana sem proposta: o avanço precisa continuar, uma única vez por busca.
            for (int week = 0; week < 40 && league.getPendingIncomingTradeOffer() == null; week++) {
                int before = resumed;
                for (int day = 0; day < 7; day++) league.advanceDateOneDay();
                if (!search()) continue;
                await();
                require(resumed - before == (league.getPendingIncomingTradeOffer() == null ? 1 : 0), "O avanço não retomou certo depois da busca");
            }
            require(league.getPendingIncomingTradeOffer() != null, "Nenhuma proposta em quarenta semanas");
        });
        add("comissao", () -> setScreen(new StaffScreen(this, playerClub)));
    }

    private int resumed;
    private boolean waitingShown;

    /** Vira a semana até alguém ligar; devolve se a janela de espera abriu. */
    private boolean search() {
        try {
            java.lang.reflect.Method receive = Class.forName("io.github.some_example_name.screens.TradeSearchDialog").getDeclaredMethod("receiveOffer",
                Stage.class, io.github.some_example_name.Main.class, io.github.some_example_name.model.Club.class, Runnable.class);
            receive.setAccessible(true);
            Runnable resume = () -> resumed++;
            boolean open = stage().getRoot().findActor("trade-search") != null;
            for (int week = 0; week < 12; week++) {
                league.requestIncomingOfferSearch();
                boolean opened = (boolean) receive.invoke(null, stage(), this, playerClub, resume);
                if (open) return false;
                if (opened) return true;
                for (int day = 0; day < 7; day++) league.advanceDateOneDay();
            }
            throw new AssertionError("Doze semanas sem nenhum telefonema");
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private void await() {
        for (int wait = 0; stage().getRoot().findActor("trade-search") != null; wait++) {
            require(wait < 400, "A busca de trocas não terminou");
            try { Thread.sleep(20L); } catch (InterruptedException stopped) { throw new AssertionError(stopped); }
            stage().act(.05f);
        }
    }

    private MatchEvent injury() {
        MatchEvent event = new MatchEvent(34, "Lesão", "LESIONADO", true);
        try {
            set(event, "injuredPlayer", playerClub.getSquad().get(4));
            set(event, "suspectedInjury", "Possível lesão muscular");
            set(event, "diagnosedInjury", "Estiramento na coxa");
            set(event, "diagnosedDaysOut", 24);
        } catch (Exception problem) { throw new AssertionError(problem); }
        return event;
    }

    private void incident(MatchEvent event) {
        try {
            Class<?> type = Class.forName("io.github.some_example_name.screens.MatchIncidentDialog");
            java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructors()[0];
            constructor.setAccessible(true);
            Runnable nothing = () -> { };
            open(new StaffScreen(this, playerClub), (Dialog) constructor.newInstance(skin, league.getNextMatchForClub(playerClub), event, true, nothing, nothing));
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private static void tire(Player player) {
        try { set(player, "fatigue", 44); } catch (Exception problem) { throw new AssertionError(problem); }
    }

    private void open(com.badlogic.gdx.Screen screen, Dialog dialog) { setScreen(screen); dialog.show(stage()); }

    private void invoke(String name, Class<?>[] types, Object... values) {
        try { call(getScreen(), name, types, values); } catch (Exception problem) { throw new AssertionError(problem); }
    }

    private void step(int current) {
        if (current == 2) {
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            script();
            return;
        }
        int position = current - 4;
        if (position < 0) return;
        int index = position / 3;
        if (index >= steps.size()) { finished = true; Gdx.app.exit(); return; }
        if (position % 3 == 0) { steps.get(index).run(); settle(1f); }
        else if (position % 3 == 2 && names.get(index) != null) audit(names.get(index));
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
