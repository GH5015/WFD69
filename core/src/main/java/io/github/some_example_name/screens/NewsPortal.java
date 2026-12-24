package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.Motion;

/** Portal da liga em um navegador do fim dos anos 1990, carregando de cima para baixo. */
final class NewsPortal extends NewsDevice {
    private static final Color CHROME = Color.valueOf("D6D2C6"), EDGE = Color.valueOf("8C887C"), LIGHT = Color.valueOf("F7F5EE");
    private static final Color GREEN = Color.valueOf("075535"), DARK = Color.valueOf("0A2E40"), LINK = Color.valueOf("0B3FB5");
    private static final Color TEXT = Color.valueOf("25382F"), MUTED = Color.valueOf("5F6B64"), GOLD = Color.valueOf("F0C75A");
    private static final Color STRIPE = Color.valueOf("E9EFE6"), PAGE = Color.valueOf("FFFFFF");
    private static final float WIDTH = 1090f, HEIGHT = 712f, TOP = 112f, STATUS = 34f, SCROLLBAR = 22f;
    private static final float LOADING = 1.5f, MAIN_X = 30f, MAIN_WIDTH = 650f, SIDE_X = 712f, SIDE_WIDTH = 326f;

    private final ScrollPane scroll;
    private final Image progress;
    private final Actor loading, done;

    NewsPortal(Main game, NewsEdition edition) {
        super(game, edition, "portal", 1280f, 950f, 95f, 68f, WIDTH, HEIGHT);
        backdrop(CHROME);
        // Janela do navegador
        screen.fill(DARK, 0f, 0f, WIDTH, 40f);
        screen.text("window-title", "WFL Online - Navegador", NewsSheet.Type.BOLD, 20, 16, Color.WHITE, Align.left, 24, 0, 600, 40);
        String[] controls = {"_", "□", "×"};
        for (int i = 0; i < 3; i++) button(controls[i].equals("□") ? "+" : controls[i], WIDTH - 118f + i * 32f, 8f, 26f, 24f, 18f);
        button("‹", 20f, 52f, 46f, 44f, 34f);
        button("›", 72f, 52f, 46f, 44f, 34f);
        screen.text("address-label", "Endereço", NewsSheet.Type.BODY, 20, 16, TEXT, Align.left, 138, 52, 90, 44);
        screen.fill(EDGE, 232f, 54f, 834f, 40f);
        screen.fill(Color.WHITE, 234f, 56f, 830f, 36f);
        screen.text("address", "http://www.wfl.liga/noticias/semana.html", NewsSheet.Type.BODY, 21, 16, Color.BLACK, Align.left, 246, 56, 806, 36);
        screen.fill(EDGE, 0f, TOP - 3f, WIDTH, 3f);

        ScrollPane.ScrollPaneStyle style = new ScrollPane.ScrollPaneStyle(game.skin.get(ScrollPane.ScrollPaneStyle.class));
        style.background = null;
        style.vScroll = io.github.some_example_name.utils.StyleFactory.createSolid(CHROME);
        style.vScroll.setMinWidth(SCROLLBAR);
        style.vScrollKnob = io.github.some_example_name.utils.StyleFactory.createSolid(EDGE);
        style.vScrollKnob.setMinWidth(SCROLLBAR);
        style.vScrollKnob.setMinHeight(60f);
        scroll = new ScrollPane(page(), style);
        scroll.setName("news-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        screen.fill(PAGE, 0f, TOP, WIDTH, HEIGHT - TOP - STATUS);
        screen.place(scroll, 0f, TOP, WIDTH, HEIGHT - TOP - STATUS);

        screen.fill(EDGE, 0f, HEIGHT - STATUS, WIDTH, 2f);
        done = screen.text("status-done", "Concluído", NewsSheet.Type.BODY, 18, 14, TEXT, Align.left, 24, HEIGHT - STATUS + 2, 400, 30);
        loading = screen.text("status-loading", "Abrindo www.wfl.liga…", NewsSheet.Type.BODY, 18, 14, TEXT, Align.left, 24, HEIGHT - STATUS + 2, 400, 30);
        loading.setVisible(false);
        screen.fill(EDGE, 780f, HEIGHT - STATUS + 8f, 284f, 18f);
        progress = screen.fill(GREEN, 782f, HEIGHT - STATUS + 10f, 280f, 14f);
        progress.setVisible(false);
    }

    private void button(String symbol, float x, float top, float width, float height, float size) {
        screen.fill(EDGE, x, top, width, height);
        screen.fill(LIGHT, x, top, width - 2f, height - 2f);
        screen.fill(CHROME, x + 2f, top + 2f, width - 4f, height - 4f);
        screen.text(null, symbol, NewsSheet.Type.BOLD, size, size * 0.7f, DARK, Align.center, x, top - 2f, width, height + 2f);
    }

    private NewsSheet page() {
        NewsSheet page = new NewsSheet(game, WIDTH - SCROLLBAR, 4000f);
        float width = page.getWidth();
        page.fill(GREEN, 0f, 0f, width, 96f);
        page.fill(GOLD, 0f, 96f, width, 5f);
        page.text("site-name", "WFL ONLINE", NewsSheet.Type.TITLE, 56, 40, Color.WHITE, Align.left, 30, 8, 420, 80);
        page.text("site-tagline", "O portal oficial da liga", NewsSheet.Type.BODY, 23, 18, GOLD, Align.right, 470, 12, 566, 72);
        page.fill(DARK, 0f, 101f, width, 40f);
        page.text("site-menu", "NOTÍCIAS   |   RESULTADOS   |   CLASSIFICAÇÃO", NewsSheet.Type.BOLD, 19, 15, Color.WHITE,
            Align.left, 30, 101, 640, 40);
        page.text("edition-date", edition.date(), NewsSheet.Type.BODY, 18, 14, Color.WHITE, Align.right, 700, 101, 336, 40);

        float main = mainColumn(page, 165f);
        float side = sideColumn(page, 165f);
        float bottom = Math.max(main, side) + 16f;
        page.fill(EDGE, 30f, bottom, width - 60f, 1f);
        page.text("site-footer", "© " + edition.year() + " WFL. Melhor visualizado em 800 x 600.", NewsSheet.Type.BODY, 17, 14, MUTED,
            Align.center, 30, bottom + 8, width - 60f, 34);
        page.crop(Math.max(bottom + 54f, HEIGHT - TOP - STATUS));
        return page;
    }

    private float mainColumn(NewsSheet page, float top) {
        NewsEvent lead = edition.lead;
        page.text("lead-category", lead.getCategory().getLabel(), NewsSheet.Type.BOLD, 18, 15, GREEN, Align.left, MAIN_X, top, MAIN_WIDTH, 26);
        top += 28f;
        Image crest = crest(edition.clubIn(lead));
        float x = MAIN_X, width = MAIN_WIDTH;
        if (crest != null) {
            page.fill(EDGE, MAIN_X, top + 4f, 164f, 164f);
            page.fill(STRIPE, MAIN_X + 1f, top + 5f, 162f, 162f);
            page.place(crest, MAIN_X + 8f, top + 12f, 148f, 148f);
            x += 184f;
            width -= 184f;
        }
        float start = top;
        float height = page.measure(lead.getHeadline(), NewsSheet.Type.BOLD, 34, width);
        page.text("lead-headline", lead.getHeadline(), NewsSheet.Type.BOLD, 34, 34, LINK, Align.topLeft, x, top, width, height);
        top += height + 6f;
        height = page.measure(lead.getBody(), NewsSheet.Type.BODY, 23, width);
        page.text("lead-body", lead.getBody(), NewsSheet.Type.BODY, 23, 23, TEXT, Align.topLeft, x, top, width, height);
        top = Math.max(top + height, crest == null ? 0f : start + 172f) + 20f;
        top = story(page, "featured", edition.featured, top);
        top = story(page, "secondary", edition.secondary, top);
        return story(page, "week", new NewsEvent(edition.lead.getDate(), NewsEvent.Category.LIGA, "O balanço da semana",
            edition.weekLine() + " " + edition.leaderLine()), top);
    }

    private float story(NewsSheet page, String name, NewsEvent event, float top) {
        if (event == null) return top;
        page.fill(EDGE, MAIN_X, top, MAIN_WIDTH, 1f);
        top += 10f;
        page.text(name + "-category", event.getCategory().getLabel(), NewsSheet.Type.BOLD, 17, 14, GREEN, Align.left, MAIN_X, top, MAIN_WIDTH, 24);
        top += 26f;
        float height = page.measure(event.getHeadline(), NewsSheet.Type.BOLD, 26, MAIN_WIDTH);
        page.text(name + "-headline", event.getHeadline(), NewsSheet.Type.BOLD, 26, 26, LINK, Align.topLeft, MAIN_X, top, MAIN_WIDTH, height);
        top += height + 4f;
        height = page.measure(event.getBody(), NewsSheet.Type.BODY, 21, MAIN_WIDTH);
        page.text(name + "-body", event.getBody(), NewsSheet.Type.BODY, 21, 21, TEXT, Align.topLeft, MAIN_X, top, MAIN_WIDTH, height);
        return top + height + 16f;
    }

    private float sideColumn(NewsSheet page, float top) {
        if (!edition.standings.isEmpty()) top = sideTitle(page, "standings-title", "CLASSIFICAÇÃO", top);
        for (int i = 0; i < Math.min(8, edition.standings.size()); i++, top += 34f) {
            StandingsRow row = edition.standings.get(i);
            page.fill(i % 2 == 0 ? STRIPE : PAGE, SIDE_X, top, SIDE_WIDTH, 34f);
            page.text("standing-rank-" + i, String.valueOf(i + 1), NewsSheet.Type.BOLD, 19, 15, GREEN, Align.center, SIDE_X, top, 36, 34);
            page.text("standing-club-" + i, row.club.getName(), NewsSheet.Type.BODY, 19, 13, TEXT, Align.left, SIDE_X + 40, top, 222, 34);
            page.text("standing-points-" + i, String.valueOf(row.points), NewsSheet.Type.BOLD, 19, 15, DARK, Align.right, SIDE_X + 264, top, 52, 34);
        }
        top = sideTitle(page, "results-title", "RESULTADOS DA SEMANA", edition.standings.isEmpty() ? top : top + 18f);
        if (edition.matches.isEmpty()) {
            page.text("no-results", edition.weekLine(), NewsSheet.Type.BODY, 19, 15, TEXT, Align.topLeft, SIDE_X + 6, top + 4, SIDE_WIDTH - 12, 60);
            return top + 70f;
        }
        for (int i = 0; i < Math.min(6, edition.matches.size()); i++, top += 58f) {
            Match match = edition.matches.get(i);
            page.fill(i % 2 == 0 ? STRIPE : PAGE, SIDE_X, top, SIDE_WIDTH, 58f);
            page.text("result-home-" + i, match.getHomeTeam().getName(), NewsSheet.Type.BODY, 19, 13, TEXT, Align.left, SIDE_X + 8, top + 2, 254, 27);
            page.text("result-home-goals-" + i, String.valueOf(match.getHomeGoals()), NewsSheet.Type.BOLD, 20, 15, DARK, Align.right, SIDE_X + 264, top + 2, 52, 27);
            page.text("result-away-" + i, match.getAwayTeam().getName(), NewsSheet.Type.BODY, 19, 13, TEXT, Align.left, SIDE_X + 8, top + 29, 254, 27);
            page.text("result-away-goals-" + i, String.valueOf(match.getAwayGoals()), NewsSheet.Type.BOLD, 20, 15, DARK, Align.right, SIDE_X + 264, top + 29, 52, 27);
        }
        return top;
    }

    private float sideTitle(NewsSheet page, String name, String title, float top) {
        page.fill(GREEN, SIDE_X, top, SIDE_WIDTH, 34f);
        page.text(name, title, NewsSheet.Type.BOLD, 18, 14, Color.WHITE, Align.left, SIDE_X + 10, top, SIDE_WIDTH - 20, 34);
        return top + 34f;
    }

    @Override ScrollPane getScroll() { return scroll; }
    @Override GameAudio.Cue cue() { return GameAudio.Cue.MODEM; }
    @Override String hint() { return "ROLE A PÁGINA PARA LER TUDO"; }

    @Override void turnOn() {
        done.setVisible(false);
        loading.setVisible(true);
        progress.setVisible(true);
        float full = progress.getWidth();
        progress.setWidth(0f);
        progress.addAction(Actions.sequence(Actions.sizeTo(full, progress.getHeight(), LOADING, Interpolation.pow2Out),
            Actions.run(() -> {
                progress.setVisible(false);
                loading.setVisible(false);
                done.setVisible(true);
            })));
        NewsSheet page = (NewsSheet) scroll.getActor();
        // Conexão discada: os textos chegam antes e as imagens por último.
        for (Actor item : page.getChildren()) {
            float depth = Math.min(1f, (page.getHeight() - item.getTop()) / 600f);
            Motion.reveal(item, 0.25f + depth * 0.75f + (item instanceof Image && item.getWidth() == 148f ? 0.45f : 0f));
        }
    }
}
