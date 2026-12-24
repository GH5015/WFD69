package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.some_example_name.Main;
import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.TacticalPreset;
import io.github.some_example_name.model.*;
import io.github.some_example_name.screens.TacticsDialog;
import io.github.some_example_name.utils.ResponsiveViewport;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Táticas dentro da partida: campo inteiro visível, trocas confirmadas e instruções ao alcance. */
public class MatchTacticsLayoutRegression extends ApplicationAdapter {
    private static String captures;
    private Stage stage;
    private Main game;
    private Club club;
    private int frames, substitutions;
    private final List<Player> out = new ArrayList<>();

    public static void main(String[] args) {
        if (args.length > 0) captures = args[0];
        Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
        cfg.setInitialVisible(false); cfg.disableAudio(true); cfg.setWindowedMode(1600, 900);
        new Lwjgl3Application(new MatchTacticsLayoutRegression(), cfg);
    }

    @Override public void create() {
        try {
            game = new Main();
            Method setup = Main.class.getDeclaredMethod("setupSkin"); setup.setAccessible(true); setup.invoke(game);
            List<Club> clubs = new GameDatabase().getClubs();
            club = clubs.get(0);
            club.autoSelectBestFormationAndXI();
            clubs.get(1).autoSelectBestFormationAndXI();
            stage = new Stage(new ResponsiveViewport());
            stage.getViewport().update(1600, 900, true);
            Match match = new Match(club, clubs.get(1));
            match.setHomeGoals(1);
            new TacticsDialog(game, club, 0, out, club.getBenchPlayers(), false, () -> { },
                (leaving, entering) -> substitutions++, () -> { }).during(match, 63).show(stage);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    @Override public void render() {
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(.1f);
        stage.draw();
        if (++frames == 9) { dragged(); return; }
        if (frames != 8) return;
        audit("partida-banco");
        formations();
        substitution();
        redCard();
        instructions();
        click("match-tab-CONFRONTO");
        audit("partida-confronto");
        click("match-tab-BANCO");
        draggedFrom = club.getTacticsMap().get(1);
        draggedTo = club.getTacticsMap().get(5);
        drag("board-slot-1", "board-slot-5");
    }

    private Player draggedFrom, draggedTo;

    /** Arrasto com os mesmos eventos do mouse; o resultado chega no quadro seguinte. */
    private void drag(String from, String to) {
        Vector2 start = center(from), end = center(to);
        stage.touchDown((int) start.x, (int) start.y, 0, 0);
        stage.touchDragged((int) (start.x + end.x) / 2, (int) (start.y + end.y) / 2, 0);
        stage.touchDragged((int) end.x, (int) end.y, 0);
        try { Thread.sleep(200); } catch (InterruptedException e) { throw new RuntimeException(e); }
        stage.touchDragged((int) end.x, (int) end.y, 0);
        audit("partida-arrastando");
        stage.touchUp((int) end.x, (int) end.y, 0, 0);
    }

    private Vector2 center(String name) {
        Actor actor = stage.getRoot().findActor(name);
        return stage.stageToScreenCoordinates(actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2, actor.getHeight() / 2)));
    }

    private void dragged() {
        require(club.getTacticsMap().get(1) == draggedTo && club.getTacticsMap().get(5) == draggedFrom, "Arrastar não inverteu os titulares");
        System.out.println("Match tactics layout: every formation fits, confirmed substitutions, dragging, instructions and matchup OK.");
        Gdx.app.exit();
    }

    /** Em nenhuma formação um cartão sai do campo ou encosta em outro. */
    private void formations() {
        List<Player> before = new ArrayList<>(club.getTacticsMap().values());
        for (Formation formation : Formation.values()) {
            choose(formation);
            require(club.getFormation() == formation, "Formação não mudou: " + formation);
            require(club.getTacticsMap().size() == 11 && club.getTacticsMap().values().containsAll(before), "Mudar para " + formation + " trocou jogadores");
            Rectangle area = bounds(stage.getRoot().findActor("match-tactics-content"));
            Rectangle[] cards = new Rectangle[11];
            for (int i = 0; i < 11; i++) {
                cards[i] = bounds(stage.getRoot().findActor("board-slot-" + i));
                require(area.contains(cards[i]), formation + ": vaga " + i + " fora do campo " + cards[i] + " em " + area);
                for (int j = 0; j < i; j++) require(!cards[i].overlaps(cards[j]), formation + ": vagas " + j + " e " + i + " sobrepostas");
            }
        }
        choose(Formation.F_433);
    }

    @SuppressWarnings("unchecked")
    private void choose(Formation formation) {
        ((SelectBox<Formation>) find(stage.getRoot(), SelectBox.class)).setSelected(formation);
        settle();
    }

    private void substitution() {
        Player leaving = club.getTacticsMap().get(9);
        Player entering = club.getBenchPlayers().stream().filter(player -> !"GK".equals(player.getPosition())).findFirst().get();
        click("board-slot-9");
        audit("partida-titular");
        click("tactics-squad-" + entering.getId());
        require(substitutions == 0 && club.getTacticsMap().get(9) == leaving, "A troca aconteceu antes de confirmar");
        audit("partida-confirmar");
        click("match-tactics-CANCELAR");
        require(club.getTacticsMap().get(9) == leaving, "Cancelar trocou o jogador");
        click("tactics-squad-" + entering.getId());
        click("board-slot-9");
        click("match-tactics-CONFIRMAR TROCA");
        require(substitutions == 1 && club.getTacticsMap().get(9) == entering && out.contains(leaving), "A troca não foi feita");
        // Dois titulares se invertem sem gastar troca.
        Player first = club.getTacticsMap().get(5), second = club.getTacticsMap().get(6);
        click("board-slot-5");
        click("board-slot-6");
        require(club.getTacticsMap().get(5) == second && club.getTacticsMap().get(6) == first && substitutions == 1, "Inversão falhou");
    }

    private void redCard() {
        Player sent = club.getTacticsMap().get(7);
        club.assignPlayerToSlot(7, null);
        // Um clique em qualquer lugar atualiza a janela depois da expulsão.
        click("board-slot-5");
        click("board-slot-5");
        Player reserve = null;
        for (Player player : club.getSquad()) {
            if (player != sent && stage.getRoot().findActor("tactics-squad-" + player.getId()) != null && !out.contains(player)) reserve = player;
        }
        click("tactics-squad-" + reserve.getId());
        click("board-slot-7");
        require(stage.getRoot().findActor("match-tactics-CONFIRMAR TROCA") == null && club.getTacticsMap().size() == 10,
            "A vaga do expulso aceitou um reserva");
        audit("partida-expulso");
    }

    private void instructions() {
        click("match-tab-INSTRUÇÕES");
        audit("partida-instrucoes");
        for (int i = 0; i < TacticalPreset.values().length; i++) {
            Group presets = stage.getRoot().findActor("tactics-presets");
            require(presets.getChildren().size == TacticalPreset.values().length, "Presets ausentes");
            Actor button = presets.getChildren().get(i);
            Vector2 point = button.localToStageCoordinates(new Vector2(button.getWidth() / 2, button.getHeight() / 2));
            Actor hit = stage.hit(point.x, point.y, true);
            require(hit != null && hit.isDescendantOf(button), "Preset encoberto");
            click(button);
            settle();
            require(TacticalPreset.values()[i].matches(club), "Preset não aplicado");
        }
        Slider tempo = stage.getRoot().findActor("tactic-TEMPO");
        require(tempo.getValue() == club.getTempo(), "O controle não acompanhou o preset");
        tempo.setProgrammaticChangeEvents(true);
        tempo.setValue(33f);
        require(club.getTempo() == 33f, "O controle não mudou a tática");
        audit("partida-instrucoes-ajustadas");
    }

    private void click(String name) {
        Actor actor = stage.getRoot().findActor(name);
        require(actor != null, "Ausente: " + name);
        click(actor);
        settle();
    }

    private static void click(Actor actor) {
        for (EventListener listener : actor.getListeners().toArray(EventListener.class)) {
            if (listener instanceof ClickListener) ((ClickListener) listener).clicked(new InputEvent(), 1, 1);
        }
    }

    private void settle() { for (int i = 0; i < 6; i++) { stage.act(.1f); stage.draw(); } }

    private void audit(String name) {
        settle();
        if (captures != null) {
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
            stage.draw();
            Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, 1600, 900);
            FileHandle file = Gdx.files.absolute(captures + "/" + name + ".png");
            file.parent().mkdirs();
            PixmapIO.writePNG(file, pixels, -1, true);
            pixels.dispose();
        }
        List<String> issues = LayoutAudit.inspect(stage);
        require(issues.isEmpty(), name + ": " + issues);
    }

    private static Rectangle bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2());
        return new Rectangle(low.x, low.y, actor.getWidth(), actor.getHeight());
    }

    private static <T extends Actor> T find(Group group, Class<T> type) {
        for (Actor actor : group.getChildren()) {
            if (type.isInstance(actor)) return type.cast(actor);
            if (actor instanceof Group) { T found = find((Group) actor, type); if (found != null) return found; }
        }
        return null;
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }

    @Override public void dispose() { stage.dispose(); game.dispose(); }
}
