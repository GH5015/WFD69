package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FreeAgencyService;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeNegotiator;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.screens.Moments;
import io.github.some_example_name.screens.RoundSummaryDialog;
import io.github.some_example_name.screens.TradeFeedbackDialog;
import io.github.some_example_name.screens.WflNewsDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.StyleFactory;

import java.lang.reflect.Method;
import java.util.Date;

/** Nada pode ficar invisível, torto ou fora do lugar depois que uma animação termina. */
public final class MomentMotionRegression extends ApplicationAdapter {
    private static final float[] SHOTS = {0.10f, 0.45f, 0.70f, 1.00f, 1.45f, 1.90f, 4.00f};
    private static String output;
    private Main game;
    private Stage stage;
    private int closed;

    public static void main(String[] args) {
        output = args[0];
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(1280, 720);
        new Lwjgl3Application(new MomentMotionRegression(), config);
    }

    @Override public void create() {
        try {
            game = new Main();
            Method setup = Main.class.getDeclaredMethod("setupSkin");
            setup.setAccessible(true);
            setup.invoke(game);
            game.background = StyleFactory.createBackdrop();
            game.initializeNewCareer();
            game.playerClub = game.league.getClubs().get(0);
            run(true);
            run(false);
            signingArrives();
            Motion.setEnabled(true);
            play("configuracoes", true, false, () -> openSettings());
            achievementToast(true);
            achievementToast(false);
            System.out.println("Moments: every reveal ends visible and callbacks fire once.");
            Gdx.app.exit();
        } catch (Exception failure) { throw new RuntimeException(failure); }
    }

    private void run(boolean motion) {
        Motion.setEnabled(motion);
        Club club = game.playerClub;
        Club partner = longestName();
        Player star = club.getSquad().stream().max(java.util.Comparator.comparingInt(Player::getOverall)).get();
        TradeOffer offer = new TradeOffer(club, partner);
        offer.addPlayerToReceive(partner.getSquad().get(0));
        offer.addPickToReceive(partner.getDraftPicks().get(0));
        offer.addPlayerToGive(club.getSquad().get(1));

        play("renovacao", motion, true, () -> Moments.renewal(stage, game, club, star, 4_250_000L, 3));
        closed = 0;
        play("troca", motion, true, () -> Moments.trade(stage, game, offer, () -> closed++));
        require(closed == 1, "O retorno da troca deveria acontecer uma vez, foram " + closed);
        play("draft", motion, true, () -> Moments.draft(stage, game, partner, partner.getSquad().get(2), 3, 1, "VALOR JUSTO", null));
        play("resposta", motion, false, () -> new TradeFeedbackDialog(game.skin, partner.getName(),
            TradeNegotiator.analyzeProposal(offer, game.league.getCurrentSeason()), null).show(stage));

        Date day = firstRound();
        play("rodada", motion, false, () -> open(RoundSummaryDialog.class, day));
        play("jornal", motion, false, () -> open(WflNewsDialog.class, day));
        for (int year : new int[]{1977, 1986, 1995, 2008}) {
            Date later = new java.util.GregorianCalendar(year, java.util.Calendar.MARCH, 1).getTime();
            play("noticias-" + year, motion, false, () -> open(WflNewsDialog.class, later));
        }
    }

    /** Proposta real, resposta real: a contratação aceita precisa virar anúncio, uma vez só. */
    private void signingArrives() {
        Club club = game.playerClub;
        FreeAgencyService market = game.freeAgencyService;
        for (Club other : game.league.getClubs()) {
            if (other == club) continue;
            Player released = other.getSquad().get(other.getSquad().size() - 1);
            released.transferTo(null);
            market.addUndraftedFreeAgents(java.util.Collections.singletonList(released));
        }
        Player signed = null;
        for (Player player : new java.util.ArrayList<>(market.getFreeAgents())) {
            if (!market.submitOffer(club, player, market.getRequestedAnnualSalary(player) * 3L / 2L,
                market.getPreferredYears(player)).isAccepted()) continue;
            market.processPendingOffers(club, game.league.getCurrentSeason());
            if (player.getCurrentClub() == club) { signed = player; break; }
        }
        require(signed != null, "Nenhum jogador aceitou uma proposta generosa.");
        game.collectFreeAgencyDecisions();
        Motion.setEnabled(true);
        play("contratacao", true, true, () -> Moments.showPendingSignings(stage, game, club));
        require(game.pollPendingSigning() == null, "A contratação seria anunciada duas vezes.");
    }

    /** O aviso mostra uma conquista por vez, nunca prende a entrada e some sozinho. */
    private void achievementToast(boolean motion) {
        Motion.setEnabled(motion);
        Club club = game.playerClub;
        game.managerCareer = new io.github.some_example_name.model.ManagerCareer();
        game.selectPlayerClub(club);
        Match win = new Match(club, longestName());
        win.setStage("REGULAR");
        win.setDate(game.league.getCurrentDate());
        win.setResult(5, 0);
        game.league.getSchedule().add(win);
        game.syncCareerBook();
        game.league.getSchedule().remove(win);
        com.badlogic.gdx.InputProcessor input = Gdx.input.getInputProcessor();
        game.getCareerToast().render(0f);
        require(game.getCareerToast().isShowing(), "A conquista não foi anunciada.");
        stage = game.getCareerToast().getStage();
        for (int step = 0; step < 60; step++) stage.act(1f / 60f);
        Actor card = stage.getRoot().findActor("career-toast");
        require(card.getX() > 0f && card.getTop() <= stage.getHeight() && card.getColor().a == 1f, "O aviso ficou fora da tela.");
        capture("conquista" + (motion ? "" : "-reduzido"));
        require(Gdx.input.getInputProcessor() == input, "O aviso não pode capturar a entrada.");
        int shown = 1;
        boolean was = true;
        for (int step = 0; step < 400; step++) {
            game.getCareerToast().render(0.05f);
            boolean now = game.getCareerToast().isShowing();
            if (now && !was) shown++;
            was = now;
        }
        require(shown == game.managerCareer.getBook().getUnlockedCount() && !was && stage.getActors().size == 0, "Cada conquista aparece uma vez e sai: " + shown);
    }

    private void openSettings() {
        try {
            Method show = Class.forName("io.github.some_example_name.screens.SettingsDialog")
                .getDeclaredMethod("show", Main.class, Stage.class);
            show.setAccessible(true);
            show.invoke(null, game, stage);
        } catch (ReflectiveOperationException failure) { throw new RuntimeException(failure); }
    }

    /** Os dois só abrem com pendência na liga; aqui a rodada é montada à mão. */
    private void open(Class<?> dialog, Date day) {
        try {
            if (dialog == RoundSummaryDialog.class) {
                java.lang.reflect.Constructor<?> create = dialog.getDeclaredConstructor(Main.class, Club.class, Date.class);
                create.setAccessible(true);
                ((RoundSummaryDialog) create.newInstance(game, game.playerClub, day)).show(stage);
                return;
            }
            Method show = dialog.getDeclaredMethod("show", Stage.class, Main.class, java.util.List.class);
            show.setAccessible(true);
            show.invoke(null, stage, game, java.util.Arrays.asList(
                new NewsEvent(day, NewsEvent.Category.RESULTADO, "BARCELONA MEDITERRÂNEO VENCE SEM SOFRER GOLS",
                    "Barcelona Mediterrâneo 4 x 0 Baghdad Mesopotamia."),
                new NewsEvent(day, NewsEvent.Category.DESTAQUE, "JOHAN CRUYFF É O NOME DA SEMANA",
                    "Johan Cruyff marcou 4 gols nos últimos jogos."),
                new NewsEvent(day, NewsEvent.Category.HISTORIA, "O MELHOR ATAQUE DA LIGA",
                    "4 gols marcados fazem do clube a principal força ofensiva.")));
        } catch (ReflectiveOperationException failure) { throw new RuntimeException(failure); }
    }

    private void play(String name, boolean motion, boolean close, Runnable open) {
        stage = new Stage(new ResponsiveViewport());
        stage.getViewport().update(1280, 720, true);
        open.run();
        float time = 0f;
        for (int shot = 0; shot < SHOTS.length; shot++) {
            while (time < SHOTS[shot]) { stage.act(1f / 60f); time += 1f / 60f; }
            if (motion || shot == 0) capture(name + (motion ? "-" + shot : "-reduzido"));
            if (!motion) break;
        }
        // Sem animação resta só o fade padrão do diálogo.
        for (int step = 0; step < 20; step++) stage.act(motion ? 0.2f : 0.05f);
        require(stage.getActors().size > 0, name + ": nada foi exibido.");
        stage.draw(); // a janela repassa sua transparência ao título só ao desenhar
        settled(stage.getRoot(), name);
        if (close) {
            Button next = stage.getRoot().findActor("moment-continue");
            for (com.badlogic.gdx.scenes.scene2d.InputEvent.Type type : new InputEvent.Type[]{InputEvent.Type.touchDown, InputEvent.Type.touchUp}) {
                InputEvent event = new InputEvent();
                event.setType(type);
                event.setStageX(next.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(20f, 20f)).x);
                event.setStageY(next.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(20f, 20f)).y);
                next.fire(event);
            }
            for (int step = 0; step < 20; step++) stage.act(0.1f);
            require(stage.getRoot().findActor("moment-dialog") == null, name + ": o anúncio não fechou.");
        }
        stage.dispose();
    }

    private void settled(Actor actor, String where) {
        String label = actor instanceof Label ? ((Label) actor).getText().toString() : actor.getClass().getName() + " " + actor.getName();
        require(actor.getColor().a > 0.3f, where + ": ficou invisível: " + label);
        require(Math.abs(actor.getScaleX() - 1f) < 0.01f || "newspaper-page".equals(actor.getName()) || where.equals("jornal"),
            where + ": escala presa em " + actor.getScaleX() + ": " + label);
        if (actor instanceof Label) {
            Label text = (Label) actor;
            text.validate();
            require(text.getGlyphLayout().height <= text.getHeight() + 2f, where + ": texto cortado: " + label);
        }
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) settled(child, where);
    }

    private Club longestName() {
        Club longest = null;
        for (Club club : game.league.getClubs())
            if (club != game.playerClub && (longest == null || club.getName().length() > longest.getName().length())) longest = club;
        return longest;
    }

    private Date firstRound() {
        Date day = game.league.getSchedule().get(0).getDate();
        for (Match match : game.league.getRegularMatchesOnDate(day)) if (!match.isPlayed())
            match.setResult(match.getAwayTeam() == game.playerClub ? 0 : 5, match.getHomeTeam() == game.playerClub ? 0 : 1);
        return day;
    }

    private void capture(String name) {
        ScreenUtils.clear(.025f, .06f, .04f, 1);
        stage.draw();
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(output + "/" + name + ".png"), pixels, -1, true);
        pixels.dispose();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @Override public void dispose() { if (game != null && game.skin != null) game.skin.dispose(); }
}
