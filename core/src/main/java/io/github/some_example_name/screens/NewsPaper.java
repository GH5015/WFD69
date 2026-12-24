package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.Motion;

import java.util.List;

/** Jornal impresso: os textos ficam alinhados às regiões da folha, com a mesma transformação da arte. */
final class NewsPaper extends WidgetGroup {
    private static final Color INK = Color.valueOf("0A2E40");
    private static final Color GREEN = Color.valueOf("075535");
    private static final Color BODY = Color.valueOf("25382F");
    /** O jornal pousa ao fim do giro, junto com a batida do som, e depois se aproxima. */
    private static final float FLIGHT = 0.72f;
    static final float LANDING = 1.10f;
    private static final float PAPER_MARGIN = 19f;
    private static final float PAPER_WIDTH = 1122f, PAPER_HEIGHT = 1402f;

    private final NewsSheet sheet;
    private float readingWidth = 1100f;

    private NewsPaper(Main game, Texture paper) {
        setName("newspaper-page");
        sheet = new NewsSheet(game, PAPER_WIDTH, PAPER_HEIGHT);
        sheet.place(new Image(paperRegion(paper)), PAPER_MARGIN, PAPER_MARGIN,
            PAPER_WIDTH - PAPER_MARGIN * 2f, PAPER_HEIGHT - PAPER_MARGIN * 2f);
        addActor(sheet);
    }

    static NewsPaper create(Main game, NewsEdition edition, Texture paper) {
        NewsPaper page = new NewsPaper(game, paper);
        NewsEvent lead = edition.lead;
        List<Match> matches = edition.matches;
        List<StandingsRow> standings = edition.standings;

        // Coordenadas da arte original, medidas a partir do topo.
        page.sheet.text("edition-date", edition.date() + "   •   EDIÇÃO SEMANAL", NewsSheet.Type.BOLD, 22, 18, INK, Align.center, 240, 280, 620, 43);
        page.sheet.text("lead-headline", lead.getHeadline(), NewsSheet.Type.BOLD, 46, 29, INK, Align.center, 92, 350, 678, 147);
        String subtitle = lead.getCategory() == NewsEvent.Category.RESULTADO ? lead.getBody()
            : lead.getCategory().getLabel() + " • BALANÇO DA SEMANA";
        page.sheet.text("lead-subtitle", subtitle, NewsSheet.Type.BOLD, 23, 17, GREEN, Align.center, 99, 507, 666, 45);
        page.sheet.text("lead-body", lead.getBody() + "\n\n" + weeklySummary(edition), NewsSheet.Type.BODY, 25, 18, BODY, Align.topLeft, 99, 623, 313, 359);
        page.sheet.text("weekly-context", weeklyContext(edition), NewsSheet.Type.BODY, 25, 18, BODY, Align.topLeft, 458, 623, 309, 359);
        addSideArticle(page, edition.featured, true);
        addSideArticle(page, edition.secondary, false);
        page.ribbon("results-title", "RESULTADOS DA SEMANA", GREEN, 224, 1019, 280, 29);
        if (matches.isEmpty()) {
            page.sheet.text("no-results", "Nenhuma partida disputada nesta semana.", NewsSheet.Type.BOLD, 22, 18, BODY, Align.center, 100, 1070, 527, 174);
        } else {
            for (int i = 0; i < Math.min(4, matches.size()); i++) {
                Match match = matches.get(i);
                float top = 1059 + i * 51;
                page.sheet.text("result-home-" + i, match.getHomeTeam().getName().toUpperCase(NewsEdition.PT_BR), NewsSheet.Type.BOLD, 20, 16, INK, Align.left, 102, top, 208, 45);
                page.sheet.text("result-score-" + i, match.getHomeGoals() + " x " + match.getAwayGoals(), NewsSheet.Type.BOLD, 25, 20, GREEN, Align.center, 317, top, 83, 45);
                page.sheet.text("result-away-" + i, match.getAwayTeam().getName().toUpperCase(NewsEdition.PT_BR), NewsSheet.Type.BOLD, 20, 16, INK, Align.right, 407, top, 221, 45);
            }
        }
        page.ribbon("standings-title", "TOP 4 DA WFL", INK, 776, 1085, 182, 28);
        for (int i = 0; i < Math.min(4, standings.size()); i++) {
            StandingsRow row = standings.get(i);
            float top = 1122 + i * 37;
            page.sheet.text("standing-rank-" + i, String.valueOf(i + 1), NewsSheet.Type.BOLD, 22, 20, GREEN, Align.center, 680, top, 27, 35);
            page.sheet.text("standing-club-" + i, row.club.getName().toUpperCase(NewsEdition.PT_BR), NewsSheet.Type.BOLD, 20, 15, INK, Align.left, 716, top, 225, 35);
            page.sheet.text("standing-points-" + i, row.points + " PTS", NewsSheet.Type.BOLD, 19, 15, INK, Align.right, 951, top, 77, 35);
        }
        return page;
    }

    private static String weeklySummary(NewsEdition edition) {
        return (edition.matches.isEmpty() ? "" : "BALANÇO DOS GRAMADOS\n\n") + edition.weekLine();
    }

    private static String weeklyContext(NewsEdition edition) {
        String text = (edition.hasLeader() ? "NA CLASSIFICAÇÃO\n\n" : "") + edition.leaderLine();
        Match open = edition.highestScoring();
        if (open != null) text += "\n\nJOGO COM MAIS GOLS\n\n" + NewsEdition.score(open) + ".";
        if (edition.matches.size() > 4) text += "\n\nO quadro abaixo mostra os quatro resultados mais recentes.";
        return text;
    }

    private static void addSideArticle(NewsPaper page, NewsEvent event, boolean featured) {
        String prefix = featured ? "featured" : "secondary";
        Color color = featured ? GREEN : INK;
        page.ribbon(prefix + "-category", event == null ? "WFL" : event.getCategory().getLabel(), color,
            856, featured ? 368 : 790, 144, 28);
        if (event == null) {
            page.sheet.text(prefix + "-empty", "SEM OUTROS DESTAQUES", NewsSheet.Type.BOLD, 26, 20, color, Align.center,
                824, featured ? 414 : 835, 211, 112);
            return;
        }
        page.sheet.text(prefix + "-headline", event.getHeadline(), NewsSheet.Type.BOLD, 28, 19, color, Align.center,
            824, featured ? 411 : 833, 211, featured ? 116 : 121);
        page.sheet.text(prefix + "-body", event.getBody(), NewsSheet.Type.BODY, 19, 14, BODY, Align.topLeft,
            824, featured ? 672 : 961, 211, featured ? 81 : 87);
    }

    private void ribbon(String name, String text, Color background, float x, float top, float width, float height) {
        sheet.fill(background, x, top, width, height);
        sheet.text(name, text, NewsSheet.Type.BOLD, 19, 15, Color.WHITE, Align.center, x, top, width, height);
    }

    /** Manchete primeiro, depois as matérias e os resultados. */
    private void revealStories() {
        for (Actor story : sheet.getChildren()) {
            String name = story.getName();
            if (name == null || name.endsWith("-title") || name.endsWith("-category")) continue;
            float order = name.startsWith("lead-headline") ? 0f : name.startsWith("lead") || name.startsWith("edition") ? 0.18f
                : name.startsWith("weekly") || name.startsWith("featured") ? 0.34f : 0.50f;
            Motion.reveal(story, LANDING + 0.10f + order);
        }
    }

    void setReadingWidth(float width) { readingWidth = width; invalidateHierarchy(); }
    @Override public float getPrefWidth() { return readingWidth; }
    @Override public float getPrefHeight() { return readingWidth * PAPER_HEIGHT / PAPER_WIDTH; }
    @Override public void layout() { sheet.setScale(getWidth() / PAPER_WIDTH, getHeight() / PAPER_HEIGHT); }

    /**
     * A folha chega girando, pousa e se aproxima até coincidir com a edição
     * aberta. Ela fica atrás do diálogo, que surge por cima já alinhado.
     */
    static void land(Stage stage, Dialog dialog, NewsPaper page, final Image paper) {
        page.revealStories();
        dialog.validate();
        Vector2 corner = page.localToStageCoordinates(new Vector2(0f, 0f));
        float landed = stage.getHeight() * 0.86f / page.getHeight();
        float centerX = corner.x + page.getWidth() / 2f, centerY = corner.y + page.getHeight() / 2f;
        float margin = PAPER_MARGIN * page.getWidth() / PAPER_WIDTH;
        paper.setSize(page.getWidth() - margin * 2f, page.getHeight() - margin * 2f);
        paper.setOrigin(Align.center);
        paper.setPosition(stage.getWidth() / 2f, stage.getHeight() / 2f, Align.center);
        paper.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        paper.setScale(0.03f);
        paper.setRotation(-1080f);
        paper.addAction(Actions.sequence(
            Actions.parallel(Actions.scaleTo(landed, landed, FLIGHT, Interpolation.pow2In),
                Actions.rotateTo(0f, FLIGHT, Interpolation.pow2Out)),
            Actions.delay(0.14f),
            Actions.parallel(Actions.scaleTo(1f, 1f, LANDING - FLIGHT - 0.14f, Interpolation.smooth),
                Actions.moveToAligned(centerX, centerY, Align.center, LANDING - FLIGHT - 0.14f, Interpolation.smooth)),
            Actions.delay(0.20f),
            Actions.removeActor()));
        stage.addActor(paper);
        dialog.toFront();
    }

    /** A arte tem uma sobra branca em volta da folha. */
    static TextureRegionDrawable paperRegion(Texture paper) {
        int margin = Math.round(PAPER_MARGIN * paper.getWidth() / PAPER_WIDTH);
        return new TextureRegionDrawable(new TextureRegion(paper, margin, margin,
            paper.getWidth() - margin * 2, paper.getHeight() - margin * 2));
    }
}
