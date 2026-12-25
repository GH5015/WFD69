package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.SetPiece;
import io.github.some_example_name.screens.MatchScreen;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.Motion;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Cenas 3D da partida: abrem no lance certo, respeitam pausa e pulo, e devolvem o jogo uma única vez. */
public final class MatchCinemaRegression extends Main {
    private static final float STEP = .05f;

    private final Path captures;
    private Throwable failure;
    private boolean finished;
    private int frame;
    private Match match;
    private Object field, cinema;

    private MatchCinemaRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-cinema-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        MatchCinemaRegression game = new MatchCinemaRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(temporary.toString().replace('\\', '/') + "/", Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1600, 900);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            System.out.println("Match cinema: set pieces, goals, half time, full time, skip, pause and fallback OK.");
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
            for (Match candidate : league.getSchedule()) {
                if (match == null && candidate.getHomeTeam() == playerClub) match = candidate;
            }
            // Sem placa de vídeo o jogo desligaria os efeitos por lentidão; aqui eles precisam aparecer.
            Field pinned = io.github.some_example_name.world.PitchView.class.getDeclaredField("pinned");
            pinned.setAccessible(true);
            pinned.set(null, true);
            long before = System.nanoTime();
            setScreen(new MatchScreen(this, match, playerClub));
            System.out.println("Abertura da partida: " + (System.nanoTime() - before) / 1_000_000 + " ms");
            quality(0f);
            field = get(getScreen(), "tacticalField");
            cinema = get(getScreen(), "cinema");
            require((Boolean) invoke(cinema, "isAvailable"), "A cena 3D não funciona nesta placa");
            // O roteiro chama os lances um a um; o relógio de verdade não pode jogar por cima deles.
            call(getScreen(), "cancelTimer");
        } else if (current == 5) {
            settle(4f);
            tacticalAthletes();
            corner();
        } else if (current == 6) {
            freeKick(true, "falta-gol");
        } else if (current == 7) {
            freeKick(false, "falta-fora");
            card();
        } else if (current == 8) {
            openPlayGoal();
        } else if (current == 9) {
            penalties();
        } else if (current == 10) {
            withoutScenes();
        } else if (current == 11) {
            halftime();
        } else if (current == 12) {
            fullTime();
            finished = true;
            Gdx.app.exit();
        }
    }

    /** O campo tático usa os mesmos atletas; quem prefere os números continua com as fichas. */
    private void tacticalAthletes() throws Exception {
        Object men = invoke(cinema, "men");
        // Os corpos são esculpidos em segundo plano, no relógio de verdade; até lá valem as fichas.
        Object view = get(cinema, "view");
        for (int wait = 0; wait < 600 && get(view, "crew") == null; wait++) { Thread.sleep(100); stage().act(0f); }
        require(get(view, "crew") != null, "Os corpos dos atletas não ficaram prontos em um minuto");
        shoot("campo-1", .3f);
        require((Boolean) invoke(men, "isReady"), "Os atletas em miniatura não apareceram no campo tático");
        shoot("campo-2", .9f);
        shoot("campo-3", .4f);
        GameSettings.setPitchAthletesEnabled(false);
        require(!(Boolean) invoke(men, "isReady"), "O campo ignorou a escolha pelas fichas");
        shoot("campo-fichas", .1f);
        GameSettings.setPitchAthletesEnabled(true);
        require((Boolean) invoke(men, "isReady"), "Os atletas não voltaram ao campo");
    }

    private void corner() throws Exception {
        call(getScreen(), "playSetPiece", new MatchEvent(12, "Escanteio", "ESCANTEIO", true).withSetPiece(piece(SetPiece.Kind.CORNER, true, 10, 3)));
        reach("CORNER", 6f);
        require(stage().getRoot().findActor("match-cinema").getY() > 80f, "A cena cobriu a barra de controles");
        shoot("escanteio-1", .7f);
        setPaused(true);
        Vector2 ball = new Vector2((Vector2) get(field, "ballPos"));
        settle(1f);
        require(ball.equals(get(field, "ballPos")), "A cobrança andou com o jogo pausado");
        setPaused(false);
        shoot("escanteio-2", .85f);
        shoot("escanteio-3", 1f);
        shoot("escanteio-4", .6f);
        closed("O escanteio não terminou");
        // Cabeçada que termina na rede: a mesma cena vai até a comemoração.
        int score = match.getHomeGoals();
        match.setHomeGoals(score + 1);
        call(getScreen(), "playSetPiece", new MatchEvent(12, "Gol de cabeça", "GOL", true)
            .withGoalDetails(match.getHomeTeam().getTacticsMap().get(9), null, 1, 1)
            .withSetPiece(piece(SetPiece.Kind.CORNER, true, 10, 3).withFinish(SetPiece.Finish.GOAL, 9, "Gol de cabeça")));
        reach("CORNER", 6f);
        shoot("cabecada-1", 2.35f);
        shoot("cabecada-2", .25f);
        shoot("cabecada-3", .25f);
        shoot("cabecada-4", .3f);
        reach("CELEBRATION", 8f);
        settle(9f);
        call(getScreen(), "cancelTimer");
        closed("A cena do gol de cabeça não terminou");
        match.setHomeGoals(score);
        // Pular fecha só a imagem: a cobrança continua no campo tático até o fim.
        call(getScreen(), "playSetPiece", new MatchEvent(13, "Escanteio", "ESCANTEIO", false).withSetPiece(piece(SetPiece.Kind.CORNER, false, 10, 3)));
        reach("CORNER", 6f);
        settle(.3f);
        click("match-cinema-skip");
        require(!open() && get(field, "play") != null, "Pular a cena cortou o lance");
        settle(6f);
        call(getScreen(), "cancelTimer");
        require(!(Boolean) get(getScreen(), "goalFrozen"), "O relógio não voltou depois da cena pulada");
    }

    private void freeKick(boolean goal, String name) throws Exception {
        MatchEvent event = new MatchEvent(20, "Falta", goal ? "GOL" : "TIRO_LIVRE", true).withSetPiece(piece(SetPiece.Kind.FREE_KICK, true, 9, 5));
        if (goal) {
            match.setHomeGoals(1);
            event = event.withGoalDetails(match.getHomeTeam().getTacticsMap().get(9), null, 1, 1);
        }
        call(getScreen(), "playSetPiece", event);
        reach("FREE_KICK", 6f);
        shoot(name + "-1", .8f);
        shoot(name + "-2", 1.9f);
        shoot(name + "-3", .7f);
        if (goal) {
            reach("CELEBRATION", 4f);
            shoot(name + "-4", 1.1f);
            shoot(name + "-5", .8f);
            settle(1f);
            require((Boolean) get(field, "isGoalFrozen"), "O banner do gol não entrou");
            shoot(name + "-6", .8f);
        }
        closed("A falta não terminou");
    }

    private void card() throws Exception {
        for (SetPiece.Kind kind : new SetPiece.Kind[] {SetPiece.Kind.YELLOW_CARD, SetPiece.Kind.FOUL}) {
            call(getScreen(), "playSetPiece", new MatchEvent(25, "Falta", kind == SetPiece.Kind.FOUL ? "FALTA" : "CARTAO", false)
                .withSetPiece(piece(kind, true, 8, 4)));
            if (kind == SetPiece.Kind.FOUL) {
                for (float time = 0f; time < 5f; time += STEP) { stage().act(STEP); require(!open(), "Falta comum abriu a cena"); }
                continue;
            }
            reach("CARD", 4f);
            shoot("cartao-1", .9f);
            shoot("cartao-2", .8f);
            closed("O cartão não terminou");
        }
    }

    private void openPlayGoal() throws Exception {
        match.setHomeGoals(2);
        MatchEvent goal = new MatchEvent(30, "Gol", "GOL", true).withGoalDetails(match.getHomeTeam().getTacticsMap().get(9), null, 1, 1);
        set(getScreen(), "pendingEvent", goal);
        call(getScreen(), "processVisualEvent", goal);
        reach("REPLAY", 12f);
        Vector2 ball = new Vector2((Vector2) get(field, "ballPos"));
        shoot("gol-1", .4f);
        shoot("gol-2", 1.2f);
        shoot("gol-3", 1.0f);
        shoot("gol-4", .6f);
        shoot("gol-4b", 1.5f);
        require(ball.equals(get(field, "ballPos")), "O campo tático andou durante a repetição");
        require("1 - 0".equals(((com.badlogic.gdx.scenes.scene2d.ui.Label) get(cinema, "scoreText")).getText().toString())
            || !((com.badlogic.gdx.scenes.scene2d.ui.Label) get(cinema, "scoreText")).getText().toString().startsWith("2"), "O placar adiantou o gol");
        reach("CELEBRATION", 4f);
        shoot("gol-5", 1f);
        shoot("gol-6", 1f);
        closed("O gol não devolveu o jogo");
        // Pular a repetição vai direto para a festa.
        call(getScreen(), "celebrateGoal", goal);
        require("REPLAY".equals(shot()), "Sem repetição");
        settle(.3f);
        click("match-cinema-skip");
        require("CELEBRATION".equals(shot()), "Pular a repetição não levou à comemoração");
        closed("O segundo gol não devolveu o jogo");
        // Simular o restante no meio da repetição não pode deixar nada pendurado.
        call(getScreen(), "celebrateGoal", goal);
        settle(.5f);
        set(getScreen(), "goalFrozen", true);
        call(getScreen(), "skipPendingEvent");
        require(!open() && !(Boolean) get(field, "held"), "A simulação deixou a repetição aberta");
        settle(4f);
        require(!(Boolean) get(field, "isGoalFrozen"), "A repetição abandonada ainda comemorou");
    }

    private void penalties() throws Exception {
        for (int kick = 0; kick < 2; kick++) {
            int[] done = {0};
            Method method = field.getClass().getDeclaredMethod("animatePenaltyKick", boolean.class, boolean.class, int.class, Runnable.class);
            method.setAccessible(true);
            method.invoke(field, true, kick == 1, 9, (Runnable) () -> done[0]++);
            reach("PENALTY", 5f);
            settle(kick == 0 ? .1f : 0f);
            shoot("penalti-" + kick + "-1", .7f);
            shoot("penalti-" + kick + "-2", 1.3f);
            shoot("penalti-" + kick + "-3", .6f);
            for (float time = 0f; time < 8f && done[0] == 0; time += STEP) stage().act(STEP);
            require(done[0] == 1 && open(), "A cobrança não terminou, ou a cena fechou entre os pênaltis");
        }
        // Pular uma cobrança vale para o resto da disputa, que segue no campo tático.
        click("match-cinema-skip");
        settle(.5f);
        int[] done = {0};
        Method method = field.getClass().getDeclaredMethod("animatePenaltyKick", boolean.class, boolean.class, int.class, Runnable.class);
        method.setAccessible(true);
        method.invoke(field, false, true, 9, (Runnable) () -> done[0]++);
        for (float time = 0f; time < 8f && done[0] == 0; time += STEP) { stage().act(STEP); require(!open(), "A disputa pulada voltou à cena"); }
        require(done[0] == 1, "A cobrança sem cena não terminou");
    }

    /** Animações reduzidas ou cenas desligadas: a partida segue como antes, sem esperar por nada. */
    private void withoutScenes() throws Exception {
        for (int round = 0; round < 2; round++) {
            if (round == 0) GameSettings.setMatchScenesEnabled(false); else Motion.setEnabled(false);
            call(getScreen(), "playSetPiece", new MatchEvent(33, "Escanteio", "ESCANTEIO", true).withSetPiece(piece(SetPiece.Kind.CORNER, true, 10, 3)));
            for (float time = 0f; time < 9f; time += STEP) { stage().act(STEP); require(!open(), "A cena abriu desligada"); }
            call(getScreen(), "cancelTimer");
            require(!(Boolean) get(getScreen(), "goalFrozen"), "O lance não terminou sem a cena");
            GameSettings.setMatchScenesEnabled(true);
            Motion.setEnabled(true);
        }
    }

    private void halftime() throws Exception {
        call(getScreen(), "showHalftime");
        require("HALFTIME".equals(shot()), "O intervalo não abriu a cena");
        shoot("intervalo-1", 1f);
        require(stage().getRoot().findActor("match-halftime-dialog") == null, "O relatório cobriu a cena do intervalo");
        shoot("intervalo-2", 1.2f);
        shoot("intervalo-3", 1.6f);
        settle(3f);
        require(!open() && stage().getRoot().findActor("match-halftime-dialog") != null, "O relatório do intervalo não veio");
        capture("intervalo-4");
        ((Dialog) stage().getRoot().findActor("match-halftime-dialog")).hide(null);
        call(getScreen(), "closeTactics");
        call(getScreen(), "cancelTimer");
        settle(3f);
        // No segundo tempo o mesmo time ataca o outro gol, também dentro do campo.
        call(getScreen(), "playSetPiece", new MatchEvent(50, "Falta", "TIRO_LIVRE", true).withSetPiece(piece(SetPiece.Kind.FREE_KICK, true, 9, 5)));
        reach("FREE_KICK", 6f);
        float attack = (Float) invoke(cinema, "attack");
        require(attack < 0f, "A cena não inverteu os lados");
        set(get(cinema, "view"), "night", false);
        shoot("falta-segundo-tempo-dia", .8f);
        closed("A falta do segundo tempo não terminou");
    }

    private void fullTime() throws Exception {
        for (int result = 0; result < 2; result++) {
            match.setAwayGoals(result == 0 ? match.getHomeGoals() : 0);
            int[] done = {0};
            Method method = cinema.getClass().getDeclaredMethod("fullTime", Runnable.class);
            method.setAccessible(true);
            require((Boolean) method.invoke(cinema, (Runnable) () -> done[0]++), "O apito final não abriu a cena");
            shoot("fim-" + result + "-1", 1f);
            shoot("fim-" + result + "-2", 1.6f);
            shoot("fim-" + result + "-3", 1.4f);
            shoot("fim-" + result + "-4", 1.2f);
            settle(3f);
            require(done[0] == 1 && !open(), "O apito final avisou " + done[0] + " vezes");
        }
        call(getScreen(), "finishMatch");
        settle(.5f);
        require("FULL_TIME".equals(shot()), "O fim da partida não abriu a cena");
        click("match-cinema-skip");
        settle(1f);
        require(stage().getRoot().findActor("match-result-continue") != null, "Pular o apito final não abriu o relatório");
        capture("fim-relatorio");
        require(!((Actor) cinema).isVisible(), "A cena continuou desenhada por baixo do relatório");
    }

    // ---- apoio ----

    private String shot() throws Exception { return get(cinema, "shot").toString(); }
    private boolean open() throws Exception { return !"NONE".equals(shot()); }

    private void reach(String wanted, float limit) throws Exception {
        for (float time = 0f; time < limit && !wanted.equals(shot()); time += STEP) stage().act(STEP);
        require(wanted.equals(shot()), "Esperava a cena " + wanted + ", está em " + shot());
    }

    private void closed(String message) throws Exception {
        for (float time = 0f; time < 12f && (open() || (Boolean) get(getScreen(), "goalFrozen")); time += STEP) stage().act(STEP);
        require(!open() && !(Boolean) get(getScreen(), "goalFrozen"), message);
        call(getScreen(), "cancelTimer");
        settle(.4f);
    }

    private void click(String name) {
        TextButton button = stage().getRoot().findActor(name);
        Vector2 at = button.localToStageCoordinates(new Vector2(button.getWidth() / 2f, button.getHeight() / 2f));
        Actor hit = stage().hit(at.x, at.y, true);
        require(hit != null && hit.isDescendantOf(button), "Botão coberto: " + name);
        stage().stageToScreenCoordinates(at);
        stage().touchDown(Math.round(at.x), Math.round(at.y), 0, 0);
        stage().touchUp(Math.round(at.x), Math.round(at.y), 0, 0);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(target);
    }

    private SetPiece piece(SetPiece.Kind kind, boolean home, int taker, int rival) {
        Club attacker = home ? match.getHomeTeam() : match.getAwayTeam(), defender = home ? match.getAwayTeam() : match.getHomeTeam();
        return new SetPiece(kind, home, taker, attacker.getTacticsMap().get(taker), rival, defender.getTacticsMap().get(rival));
    }

    private void settle(float seconds) { for (float time = 0f; time < seconds; time += STEP) stage().act(STEP); }

    private void shoot(String name, float after) throws Exception {
        settle(after);
        // tudo ligado só no quadro da foto: sem placa de vídeo, cada passo assim levaria segundos
        quality(1.5f);
        stage().act(STEP);
        quality(0f);
        Object view = get(cinema, "view"), mesh = get(view, "moving");
        com.badlogic.gdx.graphics.Mesh limit = (com.badlogic.gdx.graphics.Mesh) get(view, "actors");
        require((Integer) invoke(mesh, "vertices") <= limit.getMaxVertices(), "Faltou espaço para desenhar todo mundo em " + name);
        capture(name);
    }

    private void quality(float value) throws Exception {
        Object view = get(get(getScreen(), "cinema"), "view");
        Field field = view.getClass().getDeclaredField("quality");
        field.setAccessible(true);
        field.set(view, value);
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
