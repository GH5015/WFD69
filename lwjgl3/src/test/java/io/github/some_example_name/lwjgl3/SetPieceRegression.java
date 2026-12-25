package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SetPiece;
import io.github.some_example_name.screens.MatchScreen;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Campo tático: bolas paradas, finalizações e pênaltis terminam como o motor decidiu, e uma única vez. */
public final class SetPieceRegression extends Main {
    private static final float STEP = .05f;

    private final Path captures;
    private Throwable failure;
    private boolean finished;
    private int frame;
    private Match match;
    private Object field;

    private SetPieceRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-setpiece-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        SetPieceRegression game = new SetPieceRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(temporary.toString().replace('\\', '/') + "/", Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1600, 900);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            System.out.println("Set pieces: corners, free kicks, cards, shots and penalties OK.");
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
            // Centenas de lances seguidos no campo tático; as cenas 3D têm teste próprio.
            io.github.some_example_name.utils.GameSettings.setMatchScenesEnabled(false);
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            for (Match candidate : league.getSchedule()) {
                if (match == null && (candidate.getHomeTeam() == playerClub || candidate.getAwayTeam() == playerClub)) match = candidate;
            }
            setScreen(new MatchScreen(this, match, playerClub));
            field = get(getScreen(), "tacticalField");
            // O roteiro chama os lances um a um; o relógio de verdade não pode jogar por cima deles.
            call(getScreen(), "cancelTimer");
            set(getScreen(), "matchFinished", true);
        } else if (current == 5) {
            shoot("saida-de-bola", .3f);
            calm("A saída de bola não terminou");
        } else if (current == 6) {
            for (int round = 0; round < 4; round++) for (boolean home : new boolean[] {true, false}) {
                corner(home, round);
                freeKick(home, true, round);
                freeKick(home, false, round);
                blockedFreeKick(home, round);
                foul(home, SetPiece.Kind.FOUL, round);
                foul(home, SetPiece.Kind.YELLOW_CARD, round);
                penalty(home, true, round);
                penalty(home, false, round);
            }
        } else if (current == 7) {
            restarts();
            engineShots();
            wideShots();
            pauseHoldsThePlay();
        } else if (current == 8) {
            redCard();
        } else if (current == 9) {
            skippingKeepsTheEvent();
            finished = true;
            Gdx.app.exit();
        }
    }

    // ---- lances ----

    private void corner(boolean home, int round) throws Exception {
        MatchEvent event = new MatchEvent(20, "Escanteio", "ESCANTEIO", home)
            .withSetPiece(piece(SetPiece.Kind.CORNER, home, 10, 3));
        Track track = play(event, round == 0 && home ? "escanteio" : null, 1.6f, 2.7f, 3.3f, 3.9f);
        require(!track.goal, "Escanteio sem gol terminou na rede");
        require(track.nearFlag, "A cobrança não saiu da bandeirinha");
        for (SetPiece.Finish finish : SetPiece.Finish.values()) {
            boolean goal = finish == SetPiece.Finish.GOAL;
            event = new MatchEvent(20, "Cabeçada", goal ? "GOL" : "ESCANTEIO", home)
                .withSetPiece(piece(SetPiece.Kind.CORNER, home, 10, 3).withFinish(finish, 9, "Cabeçada"));
            track = play(event, round == 0 && home ? "cabecada-" + finish.name().toLowerCase() : null, 3.3f, 3.6f, 3.9f);
            require(track.goal == goal, "Cabeçada: a imagem não mostra " + finish);
        }
    }

    private void freeKick(boolean home, boolean goal, int round) throws Exception {
        MatchEvent event = new MatchEvent(20, "Falta", goal ? "GOL" : "TIRO_LIVRE", home)
            .withSetPiece(piece(SetPiece.Kind.FREE_KICK, home, 9, 5));
        Track track = play(event, round == 0 && home ? goal ? "falta-gol" : "falta-travessao" : null, 1.8f, 2.8f, 3.2f, 3.5f);
        require(track.goal == goal, "Falta: a bola " + (goal ? "não entrou" : "entrou") + " contra o que o motor decidiu");
    }

    private void blockedFreeKick(boolean home, int round) throws Exception {
        MatchEvent event = new MatchEvent(20, "Falta", "TIRO_LIVRE", home)
            .withSetPiece(new SetPiece(SetPiece.Kind.FREE_KICK, home, -1, null, 5, null));
        require(!play(event, round == 0 && home ? "falta-barreira" : null, 2.6f, 2.95f, 3.2f).goal, "Bola na barreira virou gol");
    }

    private void foul(boolean home, SetPiece.Kind kind, int round) throws Exception {
        MatchEvent event = new MatchEvent(20, "Falta", kind == SetPiece.Kind.FOUL ? "FALTA" : "CARTAO", !home)
            .withSetPiece(piece(kind, home, 8, 4));
        Track track = play(event, round == 0 && home ? kind.name().toLowerCase() : null, .5f, .8f, 1.5f);
        require(track.whistles == 1, "Falta apitada " + track.whistles + " vezes");
        require((Integer) get(field, "cardSlot") == -1 && !(Boolean) get(field, "refereeVisible"), "O árbitro ficou no campo");
    }

    private void penalty(boolean home, boolean scored, int round) throws Exception {
        Track track = new Track();
        Method method = field.getClass().getDeclaredMethod("animatePenaltyKick", boolean.class, boolean.class, int.class, Runnable.class);
        method.setAccessible(true);
        method.invoke(field, home, scored, 9, (Runnable) () -> track.done++);
        run(track, round == 0 && home ? scored ? "penalti-gol" : "penalti-defesa" : null, 1.2f, 1.8f, 2.2f);
        require(track.goal == scored, "Pênalti: imagem diferente do resultado");
    }

    private void restarts() throws Exception {
        for (boolean home : new boolean[] {true, false}) {
            Method goalKick = field.getClass().getDeclaredMethod("goalKick", boolean.class);
            goalKick.setAccessible(true);
            goalKick.invoke(field, home);
            require(get(field, "play") != null, "Tiro de meta não começou");
            if (home) shoot("tiro-de-meta", 1.5f);
            calm("Tiro de meta não terminou");
        }
    }

    /** Jogadas reais do motor: cada desfecho precisa aparecer do jeito que foi narrado. */
    private void engineShots() throws Exception {
        Set<String> seen = new HashSet<>();
        // As simulações expulsam e machucam gente; a escalação volta inteira a cada jogo.
        Map<Club, Map<Integer, Player>> lineups = new HashMap<>();
        for (Club club : new Club[] {match.getHomeTeam(), match.getAwayTeam()}) lineups.put(club, new HashMap<>(club.getTacticsMap()));
        for (int attempt = 0; attempt < 40 && seen.size() < 5; attempt++) {
            Match friendly = new Match(match.getHomeTeam(), match.getAwayTeam());
            for (int minute = 1; minute <= 90; minute++) {
                MatchEvent event = matchEngine.simulateMinute(friendly, minute);
                if (event == null || event.getPossessionSequence() == null || "PERDA_BOLA".equals(event.type)) continue;
                boolean first = seen.add(event.getPossessionSequence().getOutcome());
                if (!first && minute % 6 != 0) continue;
                Track track = new Track();
                Class<?> listener = Class.forName("io.github.some_example_name.screens.MiniTacticalField$SequenceStepListener");
                Method method = field.getClass().getDeclaredMethod("onPossessionSequence", MatchEvent.class, listener, Runnable.class);
                method.setAccessible(true);
                method.invoke(field, event, null, (Runnable) () -> track.done++);
                run(track, null);
                // Um gol no escanteio que veio da defesa aparece só na cobrança seguinte.
                boolean scored = "GOL".equals(event.type) && event.getSetPiece() == null;
                require(track.goal == scored, "Finalização: " + event.getPossessionSequence().getOutcome() + " gol=" + track.goal);
            }
            for (Map.Entry<Club, Map<Integer, Player>> lineup : lineups.entrySet()) {
                for (Player player : lineup.getKey().getSquad()) {
                    player.resetMatchStats();
                    player.recoverFromInjury(999);
                }
                lineup.getKey().getTacticsMap().putAll(lineup.getValue());
            }
        }
        require(seen.size() >= 4, "Desfechos vistos: " + seen);
        MatchEvent goal = new MatchEvent(30, "Gol", "GOL", true).withGoalDetails(match.getHomeTeam().getTacticsMap().get(9), null, 1, 1);
        call(getScreen(), "celebrateGoal", goal);
        shoot("comemoracao", .35f);
        shoot("comemoracao-abraco", .6f);
        settle(1f);
        require((Boolean) get(field, "isGoalFrozen"), "O banner do gol não entrou depois da comemoração");
        settle(5f);
        call(getScreen(), "cancelTimer");
        require(!(Boolean) get(field, "isGoalFrozen"), "O jogo não voltou depois do gol");
        calm("A saída depois do gol não terminou");
    }

    /** Chute para fora passa por fora da trave de qualquer ângulo, por mais que a bola faça curva. */
    private void wideShots() throws Exception {
        Class<?> cue = Class.forName("io.github.some_example_name.model.PossessionSequence$VisualCue");
        Method shoot = field.getClass().getDeclaredMethod("startShot", int.class, cue, String.class, boolean.class, Runnable.class);
        shoot.setAccessible(true);
        Method carrier = field.getClass().getDeclaredMethod("setCarrier", boolean.class, int.class);
        carrier.setAccessible(true);
        for (int round = 0; round < 60; round++) {
            boolean home = round % 2 == 0;
            float x = .76f + round % 5 * .035f, y = .20f + round % 7 * .10f;
            ((Vector2[]) get(field, home ? "homePlayers" : "awayPlayers"))[9].set(home ? x : 1f - x, y);
            carrier.invoke(field, home, 9);
            ((Vector2) get(field, "ballPos")).set(home ? x : 1f - x, y);
            Track track = new Track();
            shoot.invoke(field, 9, io.github.some_example_name.model.PossessionSequence.VisualCue.PLACED_SHOT,
                "finalização para fora", false, (Runnable) () -> track.done++);
            run(track, null);
            require(!track.goal, "Chute para fora entrou no gol, batido de " + x + " x " + y);
        }
    }

    private void pauseHoldsThePlay() throws Exception {
        call(getScreen(), "playSetPiece", new MatchEvent(31, "Escanteio de teste", "ESCANTEIO", true)
            .withSetPiece(piece(SetPiece.Kind.CORNER, true, 10, 3)));
        settle(1f);
        setPaused(true);
        Vector2 ball = new Vector2((Vector2) get(field, "ballPos"));
        settle(2f);
        require(ball.equals(get(field, "ballPos")) && get(field, "play") != null, "A cobrança andou com o jogo pausado");
        setPaused(false);
        settle(.6f);
        for (String issue : LayoutAudit.inspect(stage())) throw new AssertionError("Layout: " + issue);
        capture("escanteio-transmissao");
        settle(6f);
        call(getScreen(), "cancelTimer");
        require(!(Boolean) get(getScreen(), "goalFrozen") && get(getScreen(), "pendingEvent") == null, "O relógio não voltou depois do escanteio");
    }

    private void redCard() throws Exception {
        Club club = match.getHomeTeam() == playerClub ? match.getAwayTeam() : match.getHomeTeam();
        boolean clubHome = club == match.getHomeTeam();
        // Uma suspensão sorteada nas simulações pode ter deixado um espaço vazio.
        int slot = 10;
        while (slot > 1 && club.getTacticsMap().get(slot) == null) slot--;
        Player offender = club.getTacticsMap().get(slot);
        MatchEvent event = new MatchEvent(32, "CARTÃO VERMELHO DIRETO! " + offender.getName() + " é EXPULSO!", "CARTAO", clubHome)
            .withSetPiece(new SetPiece(SetPiece.Kind.RED_CARD, !clubHome, 8, null, slot, offender));
        offender.addRedCard();
        club.getTacticsMap().remove(slot);
        call(getScreen(), "playSetPiece", event);
        shoot("expulsao", .7f);
        shoot("expulsao-saida", .35f);
        settle(4f);
        require(get(field, "play") == null, "A expulsão não terminou");
        Dialog dialog = null;
        for (com.badlogic.gdx.scenes.scene2d.Actor actor : stage().getActors()) if (actor instanceof Dialog) dialog = (Dialog) actor;
        require(dialog != null, "A expulsão não abriu a ocorrência");
        dialog.hide(null);
        setPaused(false);
        club.getTacticsMap().put(slot, offender);
    }

    private void skippingKeepsTheEvent() throws Exception {
        MatchEvent event = new MatchEvent(33, "Falta que ninguém viu", "TIRO_LIVRE", true)
            .withSetPiece(piece(SetPiece.Kind.FREE_KICK, true, 9, 5));
        call(getScreen(), "playSetPiece", event);
        settle(1f);
        call(getScreen(), "skipPendingEvent");
        require(get(getScreen(), "pendingEvent") == null && get(field, "play") == null && !(Boolean) get(getScreen(), "goalFrozen"),
            "Pular a partida deixou a cobrança pendurada");
    }

    // ---- apoio ----

    private static final class Track {
        int done, whistles;
        boolean goal, nearFlag;
    }

    private SetPiece piece(SetPiece.Kind kind, boolean home, int taker, int rival) {
        Club attacker = home ? match.getHomeTeam() : match.getAwayTeam(), defender = home ? match.getAwayTeam() : match.getHomeTeam();
        return new SetPiece(kind, home, taker, attacker.getTacticsMap().get(taker), rival, defender.getTacticsMap().get(rival));
    }

    private Track play(MatchEvent event, String name, float... moments) throws Exception {
        Track track = new Track();
        Method method = field.getClass().getDeclaredMethod("playSetPiece", MatchEvent.class, Runnable.class, Runnable.class);
        method.setAccessible(true);
        method.invoke(field, event, (Runnable) () -> track.whistles++, (Runnable) () -> track.done++);
        run(track, name, moments);
        return track;
    }

    /** Avança até o fim, conferindo a cada quadro que ninguém sai do campo ou salta de lugar. */
    private void run(Track track, String name, float... moments) throws Exception {
        set(field, "animationSpeed", 1f);
        Vector2 ball = (Vector2) get(field, "ballPos");
        List<Vector2> actors = new ArrayList<>();
        for (String team : new String[] {"homePlayers", "awayPlayers"}) for (Vector2 player : (Vector2[]) get(field, team)) actors.add(player);
        Vector2[] before = new Vector2[actors.size()];
        for (int index = 0; index < before.length; index++) before[index] = new Vector2(actors.get(index));
        int captured = 0;
        for (float time = 0f; time < 60f && track.done == 0; time += STEP) {
            stage().act(STEP);
            for (int index = 0; index < before.length; index++) {
                Vector2 now = actors.get(index);
                require(now.x > -.08f && now.x < 1.08f && now.y > -.08f && now.y < 1.08f, "Atleta fora do campo: " + now);
                require(now.dst(before[index]) < .16f, "Atleta saltou de " + before[index] + " para " + now);
                before[index].set(now);
            }
            require(ball.x > -.08f && ball.x < 1.08f && ball.y > -.08f && ball.y < 1.08f, "Bola perdida: " + ball);
            track.goal |= (ball.x > 1.005f || ball.x < -.005f) && Math.abs(ball.y - .5f) < .1f && (Float) get(field, "ballHeight") < 1.5f;
            track.nearFlag |= Math.abs(ball.x - .5f) > .485f && Math.abs(ball.y - .5f) > .475f;
            if (name != null && captured < moments.length && time >= moments[captured]) capture(name + "-" + ++captured);
        }
        settle(.5f);
        require(track.done == 1, "O lance avisou o fim " + track.done + " vezes");
        require(!(Boolean) get(field, "eventSequenceRunning"), "O campo ficou preso no lance");
    }

    /** Um lateral pode emendar no reinício; o campo só não pode ficar preso num roteiro. */
    private void calm(String message) throws Exception {
        for (float time = 0f; time < 12f && get(field, "play") != null; time += STEP) stage().act(STEP);
        require(get(field, "play") == null, message);
    }

    private void settle(float seconds) { for (float time = 0f; time < seconds; time += STEP) stage().act(STEP); }

    private void shoot(String name, float after) {
        settle(after);
        capture(name);
    }

    private Stage stage() {
        try { return (Stage) get(getScreen(), "stage"); } catch (Exception problem) { throw new AssertionError(problem); }
    }

    private void setPaused(boolean value) throws Exception {
        Method method = MatchScreen.class.getDeclaredMethod("setPaused", boolean.class);
        method.setAccessible(true);
        method.invoke(getScreen(), value);
    }

    private static void call(Object target, String name, MatchEvent... event) throws Exception {
        Method method = event.length == 0 ? target.getClass().getDeclaredMethod(name) : target.getClass().getDeclaredMethod(name, MatchEvent.class);
        method.setAccessible(true);
        method.invoke(target, (Object[]) event);
    }

    private static Object get(Object target, String name) throws Exception {
        Field value = target.getClass().getDeclaredField(name);
        value.setAccessible(true);
        return value.get(target);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field found = target.getClass().getDeclaredField(name);
        found.setAccessible(true);
        found.set(target, value);
    }

    private void capture(String name) {
        if (captures == null) return;
        Gdx.gl.glClear(com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT);
        stage().draw();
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
