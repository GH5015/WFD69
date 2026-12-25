package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.OffseasonPhase;
import io.github.some_example_name.screens.*;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.ScreenUI;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Menu lateral: página acompanha a largura, e a carreira continua de qualquer tela. */
public final class NavigationRegression extends Main {
    private final Path captures;
    private Throwable failure;
    private boolean finished;
    private int frame;
    private Date date;

    private NavigationRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("wfl-nav-");
        System.setProperty("wfl.saveDirectory", directory.toString());
        NavigationRegression game = new NavigationRegression(args.length > 0 ? Paths.get(args[0]).toAbsolutePath() : null);
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(directory.toString().replace('\\', '/') + "/", com.badlogic.gdx.Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1280, 720);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            System.out.println("Navigation: page width, idle scout reminder and continue from any screen OK.");
        } finally {
            try (Stream<Path> files = Files.walk(directory)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Override public void render() {
        super.render();
        if (failure != null || finished) return;
        try { step(++frame); } catch (Throwable problem) { failure = problem; Gdx.app.exit(); }
    }

    private Map<String, Supplier<Screen>> screens() {
        Map<String, Supplier<Screen>> screens = new LinkedHashMap<>();
        screens.put("CAIXA DE ENTRADA", () -> new InboxScreen(this, playerClub));
        screens.put("PERFIL", () -> new ClubProfileScreen(this, playerClub));
        screens.put("DIRETORIA", () -> new BoardScreen(this, playerClub));
        screens.put("STAFF", () -> new StaffScreen(this, playerClub));
        screens.put("FINANÇAS", () -> new FinancesScreen(this, playerClub));
        screens.put("ELENCO", () -> new ClubManagementScreen(this, playerClub));
        screens.put("TÁTICAS", () -> new TacticsScreen(this, playerClub));
        screens.put("DESENV.", () -> new SquadDevelopmentScreen(this, playerClub));
        screens.put("VESTIÁRIO", () -> new LockerRoomScreen(this, playerClub));
        screens.put("CONTRATOS", () -> new ContractRenewalScreen(this, playerClub));
        screens.put("TROCAS", () -> new TradeHubScreen(this, playerClub));
        screens.put("AGENTES", () -> new FreeAgencyScreen(this, playerClub));
        screens.put("SCOUTING", () -> new DraftScoutingScreen(this, playerClub, draftScoutManager));
        screens.put("TABELA", () -> new StandingsScreen(this, playerClub));
        screens.put("CALENDÁRIO", () -> new CalendarScreen(this, playerClub));
        screens.put("CONQUISTAS", () -> new AchievementsScreen(this, playerClub));
        screens.put("busca", () -> new TradePlayerSearchScreen(this, playerClub));
        screens.put("jogador", () -> new PlayerProfileScreen(this, playerClub, playerClub.getSquad().get(4)));
        return screens;
    }

    private void step(int current) {
        if (current == 3) {
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            league.getInbox().forEach(io.github.some_example_name.model.InboxMessage::markRead);
            everyScreen();
        } else if (current == 4) {
            // Primeiro o aviso; quem preferir seguir continua na tela em que estava.
            setScreen(new StandingsScreen(this, playerClub));
            settle(.1f);
            stage().draw();
            league.getInbox().forEach(io.github.some_example_name.model.InboxMessage::markRead);
            date = league.getCurrentDate();
            Gdx.input.getInputProcessor().keyDown(Input.Keys.SPACE);
            settle(1f);
            require(find("scout-reminder-dialog") != null, "Continuar com a equipe parada não avisou: " + getScreen().getClass().getSimpleName() + " " + league.getUnreadInboxCount() + " " + league.getCurrentDate() + " parada=" + draftScoutManager.isReminderDue(league, draftClass) + " " + draftClass.size());
            capture("aviso-observacao");
            require(league.getCurrentDate().equals(date), "O dia avançou antes da resposta");
            click("scout-reminder-fill");
            require(draftScoutManager.getFreeSlots() == 0, "Observar os mais cotados não ocupou as vagas");
        } else if (current == 260) {
            require(league.getCurrentDate().after(date), "A carreira não continuou a partir da tabela");
            setScreen(draftScouting());
            settle(1f);
            capture("prospeccao-em-uso");
            // Uma mensagem nova leva à caixa; continuar nela passa para a próxima.
            league.postInboxMessage(new io.github.some_example_name.model.InboxMessage("teste:Primeira", league.getCurrentDate(), "CLUBE", "Primeira", "Texto", null, null));
            league.postInboxMessage(new io.github.some_example_name.model.InboxMessage("teste:Segunda", league.getCurrentDate(), "CLUBE", "Segunda", "Texto", null, null));
            click("career-continue-button");
            require(getScreen() instanceof InboxScreen, "Mensagem não lida não abriu a caixa");
            int unread = league.getUnreadInboxCount();
            require(unread >= 1, "A caixa leu tudo de uma vez");
            click("career-continue-button");
            require(league.getUnreadInboxCount() == unread - 1, "Continuar não passou para a próxima mensagem");
        } else if (current == 262) {
            league.setCurrentStage("OFFSEASON");
            for (Supplier<Screen> screen : new java.util.ArrayList<>(screens().values())) {
                setScreen(screen.get());
                settle(.1f);
                require(find("navigation-OFF SEASON") != null, "Sem o painel da off season no menu em " + getScreen().getClass().getSimpleName());
                require(find("offseason-bar") != null, "Sem a etapa da off season em " + getScreen().getClass().getSimpleName());
                click("offseason-home");
                require(getScreen() instanceof OffSeasonScreen && find("offseason-bar") == null, "A faixa não voltou ao painel");
                setScreen(screen.get());
                require(find("career-continue-button") != null, "Off season sem continuar em " + getScreen().getClass().getSimpleName());
            }
            // No dia da loteria a off season para e pede o sorteio, sem pular etapas.
            league.setCurrentDate(new java.util.GregorianCalendar(league.getCurrentSeason(), 11, 1, 12, 0).getTime());
            draftScoutManager.fillFreeSlots(draftClass);
            setScreen(new TradeHubScreen(this, playerClub));
            click("career-continue-button");
            require(getScreen() instanceof OffSeasonScreen, "A off season não continuou a partir das trocas");
            offseasonHome();
            finished = true;
            Gdx.app.exit();
        }
    }

    /** A caixa devolve ao painel, e o tempo não passa por cima da loteria nem do Draft. */
    private void offseasonHome() {
        league.getInbox().forEach(io.github.some_example_name.model.InboxMessage::markRead);
        league.clearPendingIncomingTradeOffer(null);
        league.getSchedule().clear();
        java.util.Date lottery = league.getCurrentDate();
        setScreen(new InboxScreen(this, playerClub));
        click("career-continue-button");
        require(getScreen() instanceof OffSeasonScreen && league.getCurrentDate().equals(lottery), "A caixa pulou a etapa em vez de voltar ao painel");
        setScreen(new FreeAgencyScreen(this, playerClub));
        CareerOverlay.advanceOneDay(this, playerClub);
        require(league.getCurrentDate().equals(lottery), "O dia passou sem a loteria");
        require(getScreen() instanceof OffSeasonScreen, "A loteria pendente não levou ao painel");
        league.runDraftLottery();
        league.setCurrentDate(new java.util.GregorianCalendar(league.getCurrentSeason(), 11, 22, 12, 0).getTime());
        require(OffseasonPhase.current(league) == OffseasonPhase.DRAFT, "Um Draft que ficou para trás não segurou a etapa");
        CareerOverlay.advanceOneDay(this, playerClub);
        require(OffseasonPhase.current(league) == OffseasonPhase.DRAFT, "O tempo passou sem o Draft");
        league.finalizeDraft();
        require(OffseasonPhase.current(league) == OffseasonPhase.FINAL_HOST, "Faltou pedir a sede da final");
        league.drawFinalHostCity();
        require(OffseasonPhase.current(league) == OffseasonPhase.FREE_AGENCY, "A etapa não seguiu o calendário");
        league.setCurrentDate(new java.util.GregorianCalendar(league.getCurrentSeason(), 11, 27, 12, 0).getTime());
        setScreen(new OffSeasonScreen(this, playerClub));
        settle(1f);
        stage().draw();
        Actor row = find("offseason-active-task");
        com.badlogic.gdx.math.Vector2 place = row.localToAscendantCoordinates(find("offseason-tasks"), new com.badlogic.gdx.math.Vector2(0f, row.getHeight() / 2f));
        require(place.y > 0f && place.y < find("offseason-tasks").getHeight(), "A tarefa atual ficou fora da lista: " + place.y);
        float side = row.localToAscendantCoordinates(find("offseason-tasks"), new com.badlogic.gdx.math.Vector2(row.getWidth() / 2f, 0f)).x;
        require(side > 0f && side < find("offseason-tasks").getWidth(), "A etapa atual ficou fora da fila: " + side);
        capture("off-season-trocas");
        require(find("offseason-tasks").localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0f, 0f)).x > 0f && right() <= stage().getWidth() - ScreenUI.PAGE_RIGHT + 2f, "O painel passa da margem: " + right());
        // Na temporada seguinte tudo volta ao normal.
        league.setCurrentStage("REGULAR");
        setScreen(new BoardScreen(this, playerClub));
        require(find("offseason-bar") == null && find("navigation-OFF SEASON") == null, "A off season continuou depois de terminar");
    }

    private Screen draftScouting() { return new DraftScoutingScreen(this, playerClub, draftScoutManager); }

    /** Em cada tela: item marcado, botão de continuar, e a página ocupando o que o menu deixa. */
    private void everyScreen() {
        for (Map.Entry<String, Supplier<Screen>> entry : screens().entrySet()) {
            String name = entry.getKey();
            GameSettings.setNavigationOpen(true);
            setScreen(entry.getValue().get());
            settle(1f);
            require(find("career-continue-button") != null, name + ": sem botão de continuar");
            require(!Character.isUpperCase(name.charAt(0)) || find("navigation-" + name) != null, name + ": fora do menu");
            float open = left(), right = right();
            require(Math.abs(open - ScreenUI.NAV_WIDTH - 18f) < 2f, name + ": página começa em " + open + " com o menu aberto");
            click("navigation-toggle");
            settle(1f);
            float closed = left();
            require(Math.abs(closed - ScreenUI.NAV_WIDTH_CLOSED - 18f) < 2f, name + ": página começa em " + closed + " com o menu recolhido");
            require(Math.abs(right() - right) < 2f, name + ": a borda direita mudou");
            require(!GameSettings.isNavigationOpen(), name + ": a escolha não foi guardada");
            require(find("career-continue-button") != null, name + ": recolhido sem continuar");
            capture(name.replace(' ', '-'));
        }
        GameSettings.setNavigationOpen(true);
        // Refazer a tela com o menu recolhido não pode reabri-lo.
        setScreen(new BoardScreen(this, playerClub));
        click("navigation-toggle");
        settle(1f);
        setScreen(new StandingsScreen(this, playerClub));
        settle(.1f);
        require(Math.abs(left() - ScreenUI.NAV_WIDTH_CLOSED - 18f) < 2f, "O menu reabriu ao trocar de tela");
        click("navigation-toggle");
        settle(1f);
    }

    /** Menor x das células da página, ao lado do menu. */
    private float left() { return edge(false); }
    private float right() { return edge(true); }
    private float edge(boolean right) {
        com.badlogic.gdx.scenes.scene2d.ui.Table page = page(stage().getRoot());
        require(page != null, "Página não encontrada");
        page.validate();
        float result = right ? 0f : 9999f;
        for (Actor child : page.getChildren()) {
            float x = child.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(right ? child.getWidth() : 0f, 0f)).x;
            result = right ? Math.max(result, x) : Math.min(result, x);
        }
        return result;
    }

    private com.badlogic.gdx.scenes.scene2d.ui.Table page(com.badlogic.gdx.scenes.scene2d.Group parent) {
        for (Actor child : parent.getChildren()) {
            // A página é a única tabela com a margem do menu.
            if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.Table
                && Math.abs(((com.badlogic.gdx.scenes.scene2d.ui.Table) child).getPadLeft() - ScreenUI.getPageLeft()) < 2f
                && child.getWidth() > 1500f) return (com.badlogic.gdx.scenes.scene2d.ui.Table) child;
            if (child instanceof com.badlogic.gdx.scenes.scene2d.Group) {
                com.badlogic.gdx.scenes.scene2d.ui.Table inside = page((com.badlogic.gdx.scenes.scene2d.Group) child);
                if (inside != null) return inside;
            }
        }
        return null;
    }

    private Stage stage() { return (Stage) Gdx.input.getInputProcessor(); }
    private Actor find(String name) { return stage().getRoot().findActor(name); }
    private void settle(float seconds) { for (float time = 0f; time < seconds; time += .05f) stage().act(.05f); }

    private void click(String name) {
        Actor actor = find(name);
        require(actor != null, "Botão ausente: " + name);
        InputEvent down = event(InputEvent.Type.touchDown, actor), up = event(InputEvent.Type.touchUp, actor);
        actor.fire(down);
        actor.fire(up);
    }

    private InputEvent event(InputEvent.Type type, Actor actor) {
        com.badlogic.gdx.math.Vector2 center = actor.localToStageCoordinates(
            new com.badlogic.gdx.math.Vector2(actor.getWidth() / 2f, actor.getHeight() / 2f));
        InputEvent event = new InputEvent();
        event.setType(type);
        event.setStage(stage());
        event.setStageX(center.x);
        event.setStageY(center.y);
        return event;
    }

    private void capture(String name) {
        if (captures == null) return;
        Gdx.gl.glClear(com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT);
        stage().draw();
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        java.nio.ByteBuffer data = pixels.getPixels();
        for (int i = 3; i < data.capacity(); i += 4) data.put(i, (byte) 255);
        PixmapIO.writePNG(Gdx.files.absolute(captures.resolve(name + ".png").toString()), pixels, 6, true);
        pixels.dispose();
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
