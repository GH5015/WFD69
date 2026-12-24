package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.StyleFactory;

/** Aplicativo da liga: a notificação chega e o feed abre em cartões. */
final class NewsPhone extends NewsDevice {
    private static final Color BACK = Color.valueOf("0B1510"), CARD = Color.valueOf("18251E"), GREEN = Color.valueOf("075535");
    private static final Color GOLD = Color.valueOf("F0C75A"), CREAM = Color.valueOf("FFF6E2"), SOFT = Color.valueOf("BFC9C1");
    private static final float WIDTH = 484f, HEIGHT = 756f, TOP = 98f, GAP = 14f, INSET = 18f;
    private static final float CARD_WIDTH = WIDTH - GAP * 2f, INNER = CARD_WIDTH - INSET * 2f, UNLOCK = 1.35f;

    private final ScrollPane scroll;

    NewsPhone(Main game, NewsEdition edition) {
        super(game, edition, "celular", 540f, 950f, 28f, 84f, WIDTH, HEIGHT);
        backdrop(BACK);
        ScrollPane.ScrollPaneStyle style = new ScrollPane.ScrollPaneStyle(game.skin.get(ScrollPane.ScrollPaneStyle.class));
        style.background = null;
        scroll = new ScrollPane(feed(), style);
        scroll.setName("news-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(true);
        scroll.setScrollbarsOnTop(true);
        scroll.setOverscroll(false, true);
        screen.place(scroll, 0f, TOP, WIDTH, HEIGHT - TOP);
        statusBar(screen, Color.valueOf("043A24"));
        screen.fill(GREEN, 0f, 30f, WIDTH, TOP - 30f);
        screen.fill(GOLD, 0f, TOP - 3f, WIDTH, 3f);
        screen.text("app-name", "WFL", NewsSheet.Type.TITLE, 42, 30, Color.WHITE, Align.left, 20, 33, 110, 60);
        screen.text("edition-date", edition.date(), NewsSheet.Type.BODY, 18, 13, CREAM, Align.right, 134, 33, 330, 60);
    }

    private void statusBar(NewsSheet sheet, Color color) {
        sheet.fill(color, 0f, 0f, WIDTH, 30f);
        for (int i = 0; i < 4; i++) sheet.fill(Color.WHITE, 16f + i * 8f, 20f - i * 4f, 5f, 5f + i * 4f);
        sheet.text(null, "WFL", NewsSheet.Type.BOLD, 16, 13, Color.WHITE, Align.left, 56, 0, 80, 30);
        sheet.fill(Color.WHITE, WIDTH - 46f, 8f, 28f, 14f);
        sheet.fill(color, WIDTH - 44f, 10f, 24f, 10f);
        sheet.fill(Color.WHITE, WIDTH - 43f, 11f, 18f, 8f);
        sheet.fill(Color.WHITE, WIDTH - 18f, 12f, 3f, 6f);
    }

    private NewsSheet feed() {
        NewsSheet feed = new NewsSheet(game, WIDTH, 5000f);
        float top = GAP;
        top = story(feed, "lead", edition.lead, 34, top);
        top = story(feed, "featured", edition.featured, 27, top);
        top = results(feed, top);
        top = story(feed, "secondary", edition.secondary, 27, top);
        top = standings(feed, top);
        top = story(feed, "week", new NewsEvent(edition.lead.getDate(), NewsEvent.Category.LIGA, "Balanço da semana",
            edition.weekLine()), 27, top);
        feed.crop(Math.max(top, HEIGHT - TOP));
        return feed;
    }

    private void card(NewsSheet feed, float top, float height) {
        feed.place(new Image(StyleFactory.createBadge(CARD)), GAP, top, CARD_WIDTH, height);
    }

    private float story(NewsSheet feed, String name, NewsEvent event, float size, float top) {
        if (event == null) return top;
        Club club = edition.clubIn(event);
        Image crest = crest(club);
        boolean cover = "lead".equals(name) && crest != null;
        float headline = feed.measure(event.getHeadline(), NewsSheet.Type.BOLD, size, INNER);
        float body = feed.measure(event.getBody(), NewsSheet.Type.BODY, 22, INNER);
        float art = cover ? 196f : 0f;
        float height = art + 58f + headline + 6f + body + 18f;
        card(feed, top, height);
        float x = GAP + INSET, y = top + art;
        if (cover) {
            feed.fill(GREEN, GAP, top + 10f, CARD_WIDTH, 180f);
            feed.place(crest, GAP + (CARD_WIDTH - 166f) / 2f, top + 17f, 166f, 166f);
        } else if (crest != null) {
            feed.place(crest, x, y + 10f, 38f, 38f);
        }
        float label = cover || crest == null ? x : x + 50f;
        feed.text(name + "-category", event.getCategory().getLabel(), NewsSheet.Type.BOLD, 19, 15, GOLD, Align.left,
            label, y + 10, GAP + CARD_WIDTH - INSET - label, 38);
        y += 54f;
        feed.text(name + "-headline", event.getHeadline(), NewsSheet.Type.BOLD, size, size, Color.WHITE, Align.topLeft, x, y, INNER, headline);
        feed.text(name + "-body", event.getBody(), NewsSheet.Type.BODY, 22, 22, SOFT, Align.topLeft, x, y + headline + 6f, INNER, body);
        return top + height + GAP;
    }

    private float results(NewsSheet feed, float top) {
        int count = Math.min(6, edition.matches.size());
        if (count == 0) return top;
        float height = 58f + count * 52f + 12f, x = GAP + INSET;
        card(feed, top, height);
        feed.text("results-title", "RESULTADOS", NewsSheet.Type.BOLD, 19, 15, GOLD, Align.left, x, top + 10, INNER, 38);
        for (int i = 0; i < count; i++) {
            Match match = edition.matches.get(i);
            float y = top + 56f + i * 52f;
            place(feed, match.getHomeTeam(), x, y + 6f);
            feed.text("result-home-" + i, match.getHomeTeam().getName(), NewsSheet.Type.BODY, 20, 13, CREAM, Align.left, x + 42, y, 124, 50);
            feed.text("result-score-" + i, match.getHomeGoals() + " - " + match.getAwayGoals(), NewsSheet.Type.BOLD, 24, 18, Color.WHITE,
                Align.center, x + 168, y, INNER - 336, 50);
            feed.text("result-away-" + i, match.getAwayTeam().getName(), NewsSheet.Type.BODY, 20, 13, CREAM, Align.right, x + INNER - 166, y, 124, 50);
            place(feed, match.getAwayTeam(), x + INNER - 36f, y + 6f);
        }
        return top + height + GAP;
    }

    private float standings(NewsSheet feed, float top) {
        int count = Math.min(6, edition.standings.size());
        if (count == 0) return top;
        float height = 58f + count * 48f + 12f, x = GAP + INSET;
        card(feed, top, height);
        feed.text("standings-title", "CLASSIFICAÇÃO", NewsSheet.Type.BOLD, 19, 15, GOLD, Align.left, x, top + 10, INNER, 38);
        for (int i = 0; i < count; i++) {
            StandingsRow row = edition.standings.get(i);
            float y = top + 56f + i * 48f;
            feed.text("standing-rank-" + i, String.valueOf(i + 1), NewsSheet.Type.BOLD, 22, 17, i == 0 ? GOLD : SOFT, Align.left, x, y, 30, 46);
            place(feed, row.club, x + 34f, y + 5f);
            feed.text("standing-club-" + i, row.club.getName(), NewsSheet.Type.BODY, 22, 15, CREAM, Align.left, x + 80, y, INNER - 150, 46);
            feed.text("standing-points-" + i, String.valueOf(row.points), NewsSheet.Type.BOLD, 23, 17, Color.WHITE, Align.right, x + INNER - 66, y, 66, 46);
        }
        return top + height + GAP;
    }

    private void place(NewsSheet feed, Club club, float x, float top) {
        Image crest = crest(club);
        if (crest != null) feed.place(crest, x, top, 36f, 36f);
    }

    @Override ScrollPane getScroll() { return scroll; }
    @Override GameAudio.Cue cue() { return GameAudio.Cue.MESSAGE; }
    @Override String hint() { return "ROLE O FEED"; }

    /** Tela de bloqueio com a notificação da manchete, que abre o aplicativo. */
    @Override void turnOn() {
        final NewsSheet lock = new NewsSheet(game, WIDTH, HEIGHT);
        lock.fill(Color.valueOf("0A2A21"), 0f, 0f, WIDTH, HEIGHT);
        statusBar(lock, Color.valueOf("061712"));
        lock.text(null, edition.date(), NewsSheet.Type.BOLD, 24, 16, CREAM, Align.center, 20, 90, WIDTH - 40, 50);
        NewsSheet notice = new NewsSheet(game, WIDTH - 32f, 150f);
        notice.place(new Image(StyleFactory.createBadge(CREAM)), 0f, 0f, notice.getWidth(), 150f);
        notice.text(null, "WFL • AGORA", NewsSheet.Type.BOLD, 18, 15, GREEN, Align.left, 20, 10, notice.getWidth() - 40, 28);
        notice.text(null, edition.lead.getHeadline(), NewsSheet.Type.BOLD, 25, 17, BACK, Align.topLeft, 20, 42, notice.getWidth() - 40, 96);
        lock.place(notice, 16f, 250f, notice.getWidth(), 150f);
        float rest = notice.getY();
        notice.setY(HEIGHT);
        notice.addAction(Actions.sequence(Actions.delay(0.25f), Actions.moveTo(16f, rest, 0.40f, Interpolation.swingOut)));
        lock.addAction(Actions.sequence(Actions.delay(UNLOCK), Actions.parallel(
            Actions.moveBy(0f, HEIGHT, 0.32f, Interpolation.pow2In), Actions.fadeOut(0.32f)), Actions.removeActor()));
        screen.addActor(lock);
    }
}
