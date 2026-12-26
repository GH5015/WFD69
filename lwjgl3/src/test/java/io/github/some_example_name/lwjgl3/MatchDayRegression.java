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
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.screens.MatchScreen;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Transmissão da partida: ordens do banco, embalo, gol, conversa do intervalo e reta final. */
public final class MatchDayRegression extends Main {
    private final Path captures;
    private final List<String> issues = new ArrayList<>();
    private final Vector2 cursor = new Vector2();
    private Throwable failure;
    private boolean finished;
    private int frame;
    private Match match;

    private MatchDayRegression(Path captures) { this.captures = captures; }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-match-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        MatchDayRegression game = new MatchDayRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null);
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
            System.out.println("Match day: shouts, momentum, goal banner and team talk OK.");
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

    private static io.github.some_example_name.utils.PlayerPortrait portrait(com.badlogic.gdx.scenes.scene2d.Actor actor) {
        if (actor instanceof io.github.some_example_name.utils.PlayerPortrait) return (io.github.some_example_name.utils.PlayerPortrait) actor;
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.Group)
            for (com.badlogic.gdx.scenes.scene2d.Actor child : ((com.badlogic.gdx.scenes.scene2d.Group) actor).getChildren()) {
                io.github.some_example_name.utils.PlayerPortrait found = portrait(child);
                if (found != null) return found;
            }
        return null;
    }

    private MatchEvent goal;

    private void step(int current) throws Exception {
        if (current == 2) {
            // As cenas 3D têm teste próprio; aqui, até o intervalo, interessa a tela que fica embaixo delas.
            io.github.some_example_name.utils.GameSettings.setMatchScenesEnabled(false);
            // Os atletas em miniatura também são da cena 3D; aqui o campo mostra as fichas, que precisam continuar funcionando.
            io.github.some_example_name.utils.GameSettings.setPitchAthletesEnabled(false);
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(0));
            for (Match candidate : league.getSchedule()) {
                if (match == null && (candidate.getHomeTeam() == playerClub || candidate.getAwayTeam() == playerClub)) match = candidate;
            }
            setScreen(new MatchScreen(this, match, playerClub));
        } else if (current == 6) {
            settle(2f);
            // uma lesão ou expulsão sorteada no primeiro minuto abre uma janela sobre os controles
            for (com.badlogic.gdx.scenes.scene2d.Actor child : stage().getRoot().getChildren().toArray())
                if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.Dialog) ((com.badlogic.gdx.scenes.scene2d.ui.Dialog) child).hide(null);
            audit("partida-inicio");
            TextButton shout = (TextButton) actor("match-shout-PRESS");
            int left = match.getFlow().remainingShouts(home());
            click(shout);
            require(match.getFlow().remainingShouts(home()) == left - 1 && shout.isDisabled(), "A ordem não chegou ao time");
            click(shout);
            require(match.getFlow().remainingShouts(home()) == left - 1, "Ordem repetida antes do tempo");
            settle(.4f);
            capture("partida-ordem");
            call(getScreen(), "cancelTimer", new Class<?>[0]);
        } else if (current == 10) {
            simulate(38);
            settle(1f);
        } else if (current == 11) {
            audit("partida-primeiro-tempo");
            // Uma expulsão sorteada antes daqui deixa o time com menos de onze.
            Player scorer = playerClub.getStartingXI().get(playerClub.getStartingXI().size() - 1);
            if (home()) match.setHomeGoals(match.getHomeGoals() + 1); else match.setAwayGoals(match.getAwayGoals() + 1);
            goal = new MatchEvent(39, "Gol de teste", "GOL", home())
                .withGoalDetails(scorer, playerClub.getStartingXI().get(8), 3, 50);
            call(getScreen(), "triggerGoalFreeze", new Class<?>[] {MatchEvent.class}, goal);
            settle(1.4f);
        } else if (current == 12) {
            // o rosto de quem marcou é fotografado nos primeiros quadros da faixa
            io.github.some_example_name.utils.PlayerPortrait face = portrait(stage().getRoot());
            require(face != null, "A faixa do gol saiu antes do retrato");
            // a primeira faixa pode acabar antes da foto; o relógio não pode sortear outro lance por cima dela
            call(getScreen(), "cancelTimer", new Class<?>[0]);
            if (!face.isDeveloped()) { frame--; return; }
            // sem placa de vídeo a foto demora mais que a faixa: mostra de novo, agora com ela pronta
            call(getScreen(), "triggerGoalFreeze", new Class<?>[] {MatchEvent.class}, goal);
            settle(.6f);
        } else if (current == 13) {
            settle(.6f);
            io.github.some_example_name.utils.PlayerPortrait face = portrait(stage().getRoot());
            require(face != null && face.isDeveloped(), "O gol saiu sem o rosto de quem marcou");
            stage().draw();
            capture("partida-gol");
            settle(3f);
            call(getScreen(), "cancelTimer", new Class<?>[0]);
        } else if (current == 14) {
            io.github.some_example_name.utils.GameSettings.setMatchScenesEnabled(true);
            call(getScreen(), "showHalftime", new Class<?>[0]);
            settle(7f); // a cena no campo vem antes do relatório
        } else if (current == 15) {
            float before = match.getFlow().getMomentum(home());
            Table talk = (Table) actor("match-team-talk");
            click(find(talk, "CORRIGIR"));
            require(match.getFlow().getMomentum(home()) > before, "A conversa do intervalo não mexeu no time");
            settle(.3f);
        } else if (current == 16) {
            audit("partida-intervalo");
            ((Dialog) actor("match-halftime-dialog")).hide(null);
            Object pitch = field("tacticalField");
            require(!changedEnds(pitch), "Os lados mudaram antes do segundo tempo");
            call(getScreen(), "closeTactics", new Class<?>[0]);
            call(getScreen(), "cancelTimer", new Class<?>[0]);
            require(changedEnds(pitch), "O segundo tempo começou sem inverter os lados");
            settle(.5f);
        } else if (current == 17) {
            audit("partida-segundo-tempo");
            simulate(84);
            call(getScreen(), "setPaused", new Class<?>[] {boolean.class}, false);
            settle(1.2f);
        } else if (current == 19) {
            audit("partida-reta-final");
            call(getScreen(), "finishMatch", new Class<?>[0]);
            settle(9f);
        } else if (current == 21) {
            audit("pos-jogo-resumo");
            require(actor("match-result-star") != null, "Sem melhor em campo");
            click((TextButton) actor("match-result-tab-1"));
            settle(1f);
        } else if (current == 22) {
            audit("pos-jogo-notas");
            click((TextButton) actor("match-result-tab-2"));
            settle(1f);
        } else if (current == 23) {
            audit("pos-jogo-tatica");
            click((TextButton) actor("match-result-continue"));
            settle(.6f);
        } else if (current == 25) {
            require(getScreen() instanceof io.github.some_example_name.screens.ClubManagementScreen, "O relatório não voltou ao elenco");
            // Pular logo no começo, com a faixa de um gol no ar: nada de intervalo, só o apito final e o relatório.
            nextMatch(false);
        } else if (current == 27) {
            openMatch();
            Player scorer = playerClub.getStartingXI().get(playerClub.getStartingXI().size() - 1);
            if (home()) match.setHomeGoals(1); else match.setAwayGoals(1);
            call(getScreen(), "triggerGoalFreeze", new Class<?>[] {MatchEvent.class},
                new MatchEvent(1, "Gol antes de pular", "GOL", home()).withGoalDetails(scorer, null, 1, 1));
            settle(.5f);
            skipToTheEnd("simular-gol");
        } else if (current == 29) {
            nextMatch(true);
        } else if (current == 31) {
            openMatch();
            drawAtNinety();
            skipToTheEnd("simular-penaltis");
            require(match.hasPenaltyShootout(), "O empate do mata-mata acabou sem pênaltis");
        } else if (current == 33) {
            nextMatch(true);
        } else if (current == 35) {
            openMatch();
            drawAtNinety();
            call(getScreen(), "finishMatch", new Class<?>[0]);
            settle(1f);
            require(!(Boolean) field("matchFinished"), "A disputa de pênaltis não foi mostrada");
            skipToTheEnd("simular-durante-penaltis");
            require(((List<?>) field("penaltyKicks")).size() == (Integer) field("shownPenaltyKicks"), "Faltou narrar cobrança");
        } else if (current == 37) {
            finished = true;
            Gdx.app.exit();
        }
    }

    private void nextMatch(boolean knockout) {
        match = null;
        for (Match candidate : league.getSchedule())
            if (match == null && !candidate.isPlayed() && (candidate.getHomeTeam() == playerClub || candidate.getAwayTeam() == playerClub)) match = candidate;
        if (knockout) match.setStage("PLAYOFFS");
        setScreen(new MatchScreen(this, match, playerClub));
    }

    private void openMatch() throws Exception {
        call(getScreen(), "cancelTimer", new Class<?>[0]);
        // Um lance que já tinha começado terminaria por cima do que o roteiro vai forçar.
        call(field("tacticalField"), "stopAction", new Class<?>[0]);
        for (Actor child : stage().getRoot().getChildren().toArray()) if (child instanceof Dialog) ((Dialog) child).hide(null);
    }

    private void drawAtNinety() throws Exception {
        set(getScreen(), "currentMinute", 90);
        match.setHomeGoals(1);
        match.setAwayGoals(1);
    }

    private static Object view(Object cinema) throws Exception {
        Field view = cinema.getClass().getDeclaredField("view");
        view.setAccessible(true);
        return view.get(cinema);
    }

    /** Clica em simular e confere que só vêm a cena do apito final e o relatório. */
    private void skipToTheEnd(String name) throws Exception {
        click(actor("match-simulate"));
        require((Integer) field("currentMinute") == 90 && (Boolean) field("matchFinished"), name + ": a partida não terminou no clique");
        require(stage().getRoot().findActor("match-halftime-dialog") == null, name + ": o intervalo apareceu");
        require(field("pendingEvent") == null && !actor("match-goal-overlay").isVisible(), name + ": sobrou um lance no ar");
        Object cinema = field("cinema");
        Field shot = cinema.getClass().getDeclaredField("shot");
        shot.setAccessible(true);
        require("FULL_TIME".equals(shot.get(cinema).toString()), name + ": faltou a cena do apito final");
        Object view = view(cinema);
        set(view, "quality", 0f); // sem placa de vídeo, só o quadro da foto sai em qualidade normal
        settle(1.5f);
        set(view, "quality", 1f);
        settle(.05f);
        require(stage().getRoot().findActor("match-result-continue") == null, name + ": o relatório cobriu a cena");
        stage().draw();
        capture(name + "-cena");
        set(view, "quality", 0f);
        settle(8f);
        actor("match-result-continue");
        stage().draw();
        audit(name + "-relatorio");
    }

    private Object field(String name) throws Exception {
        Field field = getScreen().getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(getScreen());
    }

    private static boolean changedEnds(Object pitch) throws Exception {
        Field field = pitch.getClass().getDeclaredField("endsChanged");
        field.setAccessible(true);
        return field.getBoolean(pitch);
    }

    private boolean home() { return match.getHomeTeam() == playerClub; }

    private void simulate(int minute) throws Exception {
        call(getScreen(), "simulateUntil", new Class<?>[] {int.class}, minute);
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
