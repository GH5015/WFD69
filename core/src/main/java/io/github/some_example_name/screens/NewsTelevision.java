package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.Motion;

/** Telejornal: cada matéria é um bloco, com tarja, escudo e resultados correndo no rodapé. */
final class NewsTelevision extends NewsDevice {
    private static final Color CREAM = Color.valueOf("FFF6E2"), GOLD = Color.valueOf("F0C75A");
    private static final Color GREEN = Color.valueOf("0B3A2B"), SHADE = Color.valueOf("061712E6");
    private static final Color ORANGE = Color.valueOf("C8662B"), ROW = Color.valueOf("0F4836");
    private static final float WIDTH = 1000f, HEIGHT = 735f, BLOCK_SECONDS = 9f, TICKER_SPEED = 95f;

    private final Label ticker;
    private float blockAge;
    private boolean remoteUsed;

    NewsTelevision(Main game, NewsEdition edition) {
        super(game, edition, "televisao", 1480f, 950f, 92f, 86f, WIDTH, HEIGHT);
        backdrop(Color.valueOf("061712"));
        screen.place(new Image(texture("noticias/estudio.png")), 0f, 0f, WIDTH, HEIGHT);
        opening();
        story("featured", edition.featured);
        story("secondary", edition.secondary);
        results();
        standings();

        screen.fill(ORANGE, 0f, 668f, WIDTH, 44f);
        ticker = new Label(tickerText(), game.skin, "font-bold");
        ticker.setFontScale(25f / 31f);
        ticker.setColor(CREAM);
        screen.place(ticker, 190f, 668f, ticker.getPrefWidth(), 44f);
        screen.fill(GREEN, 0f, 668f, 178f, 44f);
        screen.text("ticker-title", "RESULTADOS", NewsSheet.Type.CONDENSED, 27, 20, GOLD, Align.center, 38, 668, 134, 44);
        screen.text("edition-date", edition.date(), NewsSheet.Type.BOLD, 20, 15, CREAM, Align.left, 60, 38, 420, 34);
    }

    private void opening() {
        NewsSheet block = addBlock("lead");
        block.fill(ORANGE, 48f, 418f, 250f, 40f);
        block.text("lead-category", edition.lead.getCategory().getLabel(), NewsSheet.Type.CONDENSED, 29, 20, CREAM,
            Align.center, 56, 418, 234, 40);
        block.fill(SHADE, 48f, 458f, 904f, 190f);
        block.fill(GOLD, 48f, 458f, 8f, 190f);
        block.text("lead-headline", NewsEdition.upper(edition.lead.getHeadline()), NewsSheet.Type.TITLE, 50, 32, CREAM,
            Align.left, 78, 466, 856, 112);
        block.text("lead-body", edition.lead.getBody(), NewsSheet.Type.BODY, 25, 18, GOLD, Align.left, 78, 580, 856, 62);
    }

    private void story(String name, NewsEvent event) {
        if (event == null) return;
        NewsSheet block = addBlock(name);
        board(block, name, event.getCategory().getLabel());
        Image crest = crest(edition.clubIn(event));
        float left = 78f;
        if (crest != null) {
            block.place(crest, 70f, 220f, 270f, 270f).setName("crest");
            left = 372f;
        }
        block.text(name + "-headline", NewsEdition.upper(event.getHeadline()), NewsSheet.Type.TITLE, 56, 34, CREAM,
            Align.left, left, 170, 922 - left, 230);
        block.fill(GOLD, left, 412f, 130f, 5f);
        block.text(name + "-body", event.getBody(), NewsSheet.Type.BODY, 28, 19, CREAM, Align.topLeft,
            left, 432, 922 - left, 200);
    }

    private void results() {
        NewsSheet block = addBlock("results");
        board(block, "results", "RESULTADOS DA SEMANA");
        if (edition.matches.isEmpty()) {
            block.text("no-results", edition.weekLine(), NewsSheet.Type.BOLD, 34, 24, CREAM, Align.center, 120, 260, 760, 200);
            return;
        }
        for (int i = 0; i < Math.min(5, edition.matches.size()); i++) {
            Match match = edition.matches.get(i);
            float top = 164f + i * 80f;
            block.fill(ROW, 60f, top, 880f, 70f);
            crestAt(block, match.getHomeTeam(), 72f, top + 5f, 60f);
            block.text("result-home-" + i, match.getHomeTeam().getName(), NewsSheet.Type.CONDENSED, 33, 20, CREAM,
                Align.left, 142, top, 260, 70);
            block.fill(CREAM, 418f, top + 8f, 164f, 54f);
            block.text("result-score-" + i, match.getHomeGoals() + " x " + match.getAwayGoals(), NewsSheet.Type.TITLE,
                40, 30, GREEN, Align.center, 418, top + 8, 164, 54);
            block.text("result-away-" + i, match.getAwayTeam().getName(), NewsSheet.Type.CONDENSED, 33, 20, CREAM,
                Align.right, 598, top, 260, 70);
            crestAt(block, match.getAwayTeam(), 868f, top + 5f, 60f);
        }
        block.text("week-line", edition.weekLine(), NewsSheet.Type.BODY, 23, 17, GOLD, Align.center, 70, 572, 860, 72);
    }

    private void standings() {
        if (edition.standings.isEmpty()) return;
        NewsSheet block = addBlock("standings");
        board(block, "standings", "CLASSIFICAÇÃO");
        for (int i = 0; i < Math.min(5, edition.standings.size()); i++) {
            StandingsRow row = edition.standings.get(i);
            float top = 164f + i * 80f;
            block.fill(ROW, 60f, top, 880f, 70f);
            block.fill(i == 0 ? GOLD : CREAM, 60f, top, 70f, 70f);
            block.text("standing-rank-" + i, String.valueOf(i + 1), NewsSheet.Type.TITLE, 44, 30, GREEN, Align.center,
                60, top, 70, 70);
            crestAt(block, row.club, 146f, top + 5f, 60f);
            block.text("standing-club-" + i, row.club.getName(), NewsSheet.Type.CONDENSED, 36, 22, CREAM, Align.left,
                222, top, 500, 70);
            block.text("standing-points-" + i, row.points + " PTS", NewsSheet.Type.TITLE, 38, 26, GOLD, Align.right,
                730, top, 190, 70);
        }
        block.text("leader-line", edition.leaderLine(), NewsSheet.Type.BODY, 23, 17, GOLD, Align.center, 70, 572, 860, 72);
    }

    private void board(NewsSheet block, String name, String title) {
        block.fill(SHADE, 0f, 0f, WIDTH, HEIGHT);
        block.fill(ORANGE, 60f, 84f, 880f, 56f);
        block.text(name + "-title", title, NewsSheet.Type.TITLE, 42, 28, CREAM, Align.center, 70, 84, 860, 56);
    }

    private void crestAt(NewsSheet block, io.github.some_example_name.model.Club club, float x, float top, float size) {
        Image crest = crest(club);
        if (crest != null) block.place(crest, x, top, size, size);
    }

    private String tickerText() {
        if (edition.matches.isEmpty()) return edition.weekLine() + "   •   " + edition.leaderLine();
        StringBuilder text = new StringBuilder();
        for (Match match : edition.matches) text.append(NewsEdition.score(match)).append("   •   ");
        return text.append(edition.leaderLine()).toString();
    }

    @Override GameAudio.Cue cue() { return GameAudio.Cue.TELEVISION; }
    @Override String hint() { return "SETAS TROCAM O BLOCO DO TELEJORNAL"; }

    @Override void turnOn() {
        warmUp();
        cutIn((Group) screen.findActor("lead"), 0.75f);
    }

    @Override void step(int direction) {
        remoteUsed = true;
        super.step(direction);
    }

    @Override protected void blockShown(NewsSheet block) {
        blockAge = 0f;
        cutIn(block, 0f);
    }

    /** Tarjas e linhas entram pela lateral, como nos caracteres da época. */
    private static void cutIn(Group block, float delay) {
        if (!Motion.isEnabled()) return;
        int order = 0;
        for (Actor actor : block.getChildren()) {
            Motion.finish(actor);
            if (actor.getWidth() >= WIDTH) continue;
            enter(actor, delay + Math.min(0.5f, order++ * 0.022f), -70f);
        }
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (!Motion.isEnabled()) return;
        ticker.moveBy(-TICKER_SPEED * delta, 0f);
        if (ticker.getX() + ticker.getWidth() < 178f) ticker.setX(WIDTH);
        blockAge += delta;
        // Quem pegou o controle remoto decide o ritmo.
        if (!remoteUsed && blockAge >= BLOCK_SECONDS) showBlock((getCurrentBlock() + 1) % getBlockCount());
    }
}
