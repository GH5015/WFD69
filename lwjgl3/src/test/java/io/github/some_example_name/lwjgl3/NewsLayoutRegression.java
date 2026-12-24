package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.*;
import io.github.some_example_name.screens.WflNewsDialog;
import java.lang.reflect.Method;
import java.util.*;

/** Every news era with long club names: labels fit, all blocks and both scroll positions are captured. */
public final class NewsLayoutRegression extends ApplicationAdapter {
    private Stage stage;
    private Main game;
    private static final int[] YEARS = {1969, 1977, 1986, 1995, 2008};
    private static final String[] LOGOS = {"barcelona.png", "baghdad.png", "santos.png", "amsterdam_total.png",
        "manchester.png", "telaviv.png", "bavaria.png", "buenosaires.png"};
    private int frames, era;
    /** Segunda volta: uma única matéria, semana sem jogos e estreia do meio. */
    private boolean bare;
    private static String output;

    public static void main(String[] args) {
        output = args[0];
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(1600, 1000);
        new Lwjgl3Application(new NewsLayoutRegression(), config);
    }

    @Override public void create() {
        try {
            game = new Main();
            Method setup = Main.class.getDeclaredMethod("setupSkin");
            setup.setAccessible(true);
            setup.invoke(game);
            stage = new Stage(new FitViewport(1600, 1000));
            open(YEARS[0]);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private void open(int year) {
        try {
            stage.clear();
            game.league = new League("WFL", year);
            String[] names = {"Barcelona Mediterrâneo", "Baghdad Mesopotamia", "Santos Atlântico", "Amsterdã Total",
                "Manchester Albion", "Tel Aviv Stars", "Bavaria München", "Buenos Aires Plata"};
            Date date = new GregorianCalendar(year, Calendar.JANUARY, 5).getTime();
            for (int i = 0; !bare && i < names.length; i += 2) {
                Club home = new Club(names[i]), away = new Club(names[i + 1]);
                home.setLogoPath(LOGOS[i % LOGOS.length]);
                away.setLogoPath(LOGOS[(i + 1) % LOGOS.length]);
                game.league.addClub(home);
                game.league.addClub(away);
                Match match = new Match(home, away);
                match.setDate(date);
                match.setResult(4 - i / 2, 0);
                game.league.getSchedule().add(match);
            }
            List<NewsEvent> edition = Arrays.asList(
                new NewsEvent(date, NewsEvent.Category.RESULTADO, "BARCELONA MEDITERRÂNEO VENCE SEM SOFRER GOLS",
                    "Barcelona Mediterrâneo 4 x 0 Baghdad Mesopotamia."),
                new NewsEvent(date, NewsEvent.Category.DESTAQUE, "JOHAN CRUYFF É O NOME DA SEMANA",
                    "Johan Cruyff marcou 4 gols nos últimos jogos pelo Amsterdã Total."),
                new NewsEvent(date, NewsEvent.Category.HISTORIA, "BARCELONA MEDITERRÂNEO TEM O MELHOR ATAQUE",
                    "4 gols marcados fazem do clube a principal força ofensiva da WFL."));
            if (bare) {
                edition = edition.subList(0, 1);
                java.lang.reflect.Field history = League.class.getDeclaredField("newsHistory");
                history.setAccessible(true);
                history.set(game.league, new ArrayList<>(Arrays.asList(edition.get(0), new NewsEvent(
                    new GregorianCalendar(year - 1, Calendar.DECEMBER, 1).getTime(), NewsEvent.Category.LIGA, "Antes", "Antes"))));
            }
            Method show = WflNewsDialog.class.getDeclaredMethod("show", Stage.class, Main.class, List.class);
            show.setAccessible(true);
            show.invoke(null, stage, game, edition);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    @Override public void render() {
        ScreenUtils.clear(.025f, .04f, .03f, 1);
        stage.act(1f / 30f);
        stage.draw();
        if (++frames == 10) for (int step = 0; step < 30; step++) stage.act(.1f); // a abertura termina antes da leitura
        if (frames == 14) finishEra(); // o fechamento por tecla só começa no quadro seguinte
        if (frames != 11) return;
        verify(stage.getRoot());
        String name = YEARS[era] + (bare ? "-bare" : "");
        if ((stage.getRoot().findActor("era-debut") != null) != (bare && era > 0))
            throw new AssertionError("Wrong debut notice in " + name);
        Label page = stage.getRoot().findActor("page-number");
        if (page != null && !page.getText().toString().equals("P100")) throw new AssertionError("First page: " + page.getText());
        ScrollPane scroll = stage.getRoot().findActor("news-scroll");
        capture(name + "-top");
        if (scroll != null) {
            if (!bare && scroll.getMaxY() <= 0) throw new AssertionError("Expected vertical scrolling");
            scroll.setScrollY(scroll.getMaxY());
            scroll.updateVisualScroll();
            stage.draw();
            capture(name + "-bottom");
        } else {
            for (int block = 1; block < 5; block++) {
                stage.keyDown(com.badlogic.gdx.Input.Keys.RIGHT);
                for (int step = 0; step < 15; step++) stage.act(.1f);
                verify(stage.getRoot());
                if (page != null && !bare && !page.getText().toString().equals("P10" + block))
                    throw new AssertionError("Page number stuck at " + page.getText());
                ScreenUtils.clear(.025f, .04f, .03f, 1);
                stage.draw();
                capture(name + "-block" + block);
            }
        }
        stage.keyDown(com.badlogic.gdx.Input.Keys.ESCAPE);
    }

    private void finishEra() {
        for (int step = 0; step < 10; step++) stage.act(.1f);
        if (stage.getRoot().findActor("news-device") != null || stage.getRoot().findActor("newspaper-page") != null)
            throw new AssertionError("ESC did not close the news of " + YEARS[era]);
        if (++era == YEARS.length && !bare) {
            bare = true;
            era = 0;
        }
        if (era < YEARS.length) {
            frames = 0;
            open(YEARS[era]);
            return;
        }
        System.out.println("News layout: every era fits its bounds, turns pages, scrolls and closes.");
        Gdx.app.exit();
    }

    private void verify(Actor actor) {
        if (actor instanceof Label && actor.getName() != null) {
            Label label = (Label) actor;
            label.validate();
            if (label.getGlyphLayout().height > label.getHeight() + 1
                || label.getGlyphLayout().width > label.getWidth() + 1)
                throw new AssertionError("Text overflow: " + actor.getName());
        }
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) verify(child);
    }

    private void capture(String name) {
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        PixmapIO.writePNG(Gdx.files.absolute(output + "/news-" + name + ".png"), pixels, -1, true);
        pixels.dispose();
    }

    @Override public void dispose() { stage.dispose(); game.skin.dispose(); }
}
