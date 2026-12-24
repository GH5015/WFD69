package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.Motion;

/** Teletexto: páginas numeradas, letras de caractere e as quatro teclas coloridas do controle. */
final class NewsTeletext extends NewsDevice {
    private static final Color WHITE = Color.WHITE, YELLOW = Color.valueOf("FFFF33"), CYAN = Color.valueOf("33FFFF");
    private static final Color GREEN = Color.valueOf("33FF55"), RED = Color.valueOf("FF3B3B"), BLUE = Color.valueOf("1414B8");
    private static final float WIDTH = 1070f, HEIGHT = 735f, LEFT = 46f, INNER = 978f, SEARCH = 0.42f;
    private static final int FONT_SIZE = 48;
    private static final String[] KEYS = {"MANCHETES", "RESULTADOS", "TABELA", "SEMANA"};
    private static final Color[] KEY_COLORS = {RED, GREEN, YELLOW, CYAN};

    private final Label.LabelStyle font;
    private final Label counter;
    private float searching;

    NewsTeletext(Main game, NewsEdition edition) {
        super(game, edition, "teletexto", 1240f, 950f, 85f, 58f, WIDTH, HEIGHT);
        backdrop(Color.BLACK);
        font = new Label.LabelStyle(own(loadFont()), Color.WHITE);

        story("P100", edition.lead);
        results();
        standings();
        week();
        if (edition.featured != null) story("P104", edition.featured);
        if (edition.secondary != null) story("P105", edition.secondary);

        counter = new Label("P100", font);
        counter.setName("page-number");
        screen.place(counter, LEFT, 26f, 120f, 44f);
        write(screen, "service", "WFL TEXTO", 1f, YELLOW, Align.left, LEFT + 150, 26, 260, 44);
        write(screen, "edition-date", edition.date(), 1f, GREEN, Align.right, LEFT + 420, 26, INNER - 420, 44);
        for (int i = 0; i < KEYS.length; i++) {
            final int page = i;
            Label key = write(screen, "key-" + i, KEYS[i], 1f, KEY_COLORS[i], Align.center, LEFT + i * INNER / 4f, 666, INNER / 4f, 46);
            key.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { showBlock(page); }
            });
        }
    }

    private static BitmapFont loadFont() {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("VT323/VT323-Regular.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = FONT_SIZE;
        StringBuilder characters = new StringBuilder(FreeTypeFontGenerator.DEFAULT_CHARS);
        for (char ch = '\u0100'; ch <= '\u017F'; ch++) characters.append(ch);
        parameter.characters = characters.append("–—‘’“”…•").toString();
        parameter.genMipMaps = true;
        parameter.minFilter = Texture.TextureFilter.MipMapLinearLinear;
        parameter.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        font.setUseIntegerPositions(false);
        return font;
    }

    private Label write(NewsSheet page, String name, String text, float scale, Color color, int align,
                        float x, float top, float width, float height) {
        return page.text(name, text, font, scale, scale * 0.6f, color, align, x, top, width, height);
    }

    private NewsSheet page(String number, String title) {
        NewsSheet page = addBlock(number);
        page.fill(BLUE, LEFT, 82f, INNER, 62f);
        write(page, number + "-title", title, 1.25f, YELLOW, Align.center, LEFT + 10, 82, INNER - 20, 62);
        return page;
    }

    private void story(String number, NewsEvent event) {
        NewsSheet page = page(number, event.getCategory().getLabel());
        write(page, number + "-headline", NewsEdition.upper(event.getHeadline()), 1.75f, WHITE, Align.left,
            LEFT, 164, INNER, 210);
        page.fill(RED, LEFT, 390f, INNER, 6f);
        write(page, number + "-body", event.getBody(), 1.12f, CYAN, Align.topLeft, LEFT, 414, INNER, 160);
        write(page, number + "-link", edition.hasLeader() ? edition.leaderLine() : edition.weekLine(), 1f, GREEN,
            Align.left, LEFT, 582, INNER, 76);
    }

    private void results() {
        NewsSheet page = page("P101", "RESULTADOS DA SEMANA");
        if (edition.matches.isEmpty()) {
            write(page, "no-results", edition.weekLine(), 1.2f, WHITE, Align.left, LEFT, 180, INNER, 140);
            return;
        }
        for (int i = 0; i < Math.min(9, edition.matches.size()); i++) {
            Match match = edition.matches.get(i);
            float top = 162 + i * 54;
            Color color = i % 2 == 0 ? WHITE : CYAN;
            write(page, "result-home-" + i, NewsEdition.upper(match.getHomeTeam().getName()), 1f, color, Align.left, LEFT, top, 424, 50);
            write(page, "result-score-" + i, match.getHomeGoals() + "-" + match.getAwayGoals(), 1f, YELLOW, Align.center, LEFT + 434, top, 110, 50);
            write(page, "result-away-" + i, NewsEdition.upper(match.getAwayTeam().getName()), 1f, color, Align.right, LEFT + 554, top, 424, 50);
        }
    }

    private void standings() {
        NewsSheet page = page("P102", "CLASSIFICAÇÃO");
        write(page, "columns-club", "CLUBE", 1f, GREEN, Align.left, LEFT + 80, 156, 400, 44);
        write(page, "columns-games", "J", 1f, GREEN, Align.right, LEFT + 680, 156, 90, 44);
        write(page, "columns-points", "PTS", 1f, GREEN, Align.right, LEFT + 830, 156, 148, 44);
        for (int i = 0; i < Math.min(8, edition.standings.size()); i++) {
            StandingsRow row = edition.standings.get(i);
            float top = 206 + i * 54;
            Color color = i == 0 ? YELLOW : i % 2 == 0 ? CYAN : WHITE;
            write(page, "standing-rank-" + i, String.valueOf(i + 1), 1f, color, Align.right, LEFT, top, 50, 50);
            write(page, "standing-club-" + i, NewsEdition.upper(row.club.getName()), 1f, color, Align.left, LEFT + 80, top, 590, 50);
            write(page, "standing-games-" + i, String.valueOf(row.matches), 1f, color, Align.right, LEFT + 680, top, 90, 50);
            write(page, "standing-points-" + i, String.valueOf(row.points), 1f, color, Align.right, LEFT + 830, top, 148, 50);
        }
    }

    private void week() {
        NewsSheet page = page("P103", "A SEMANA NA WFL");
        write(page, "week-line", edition.weekLine(), 1.2f, WHITE, Align.topLeft, LEFT, 172, INNER, 130);
        write(page, "leader-line", edition.leaderLine(), 1.2f, CYAN, Align.topLeft, LEFT, 314, INNER, 130);
        Match open = edition.highestScoring();
        if (open == null) return;
        write(page, "goals-title", "JOGO COM MAIS GOLS", 1.2f, YELLOW, Align.left, LEFT, 462, INNER, 56);
        write(page, "goals-line", NewsEdition.score(open), 1.2f, WHITE, Align.topLeft, LEFT, 522, INNER, 130);
    }

    @Override GameAudio.Cue cue() { return GameAudio.Cue.TELETEXT; }
    @Override String hint() { return "SETAS MUDAM DE PÁGINA • TECLAS COLORIDAS SÃO ATALHOS"; }

    @Override void turnOn() {
        warmUp();
        search();
    }

    @Override protected void blockShown(NewsSheet block) {
        counter.setText(block.getName());
        if (!Motion.isEnabled()) return;
        Motion.play(game, GameAudio.Cue.TELETEXT);
        search();
    }

    /** O contador corre até achar a página, que depois aparece linha a linha. */
    private void search() {
        searching = SEARCH;
        for (Actor block : screen.getChildren()) {
            if (!(block instanceof NewsSheet) || !block.isVisible()) continue;
            for (Actor line : ((NewsSheet) block).getChildren()) {
                Motion.finish(line);
                Motion.reveal(line, SEARCH + (HEIGHT - line.getTop()) / HEIGHT * 0.45f);
            }
        }
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (searching <= 0f) return;
        searching -= delta;
        for (Actor block : screen.getChildren()) {
            if (block instanceof NewsSheet && block.isVisible())
                counter.setText(searching > 0f ? "P" + MathUtils.random(100, 899) : block.getName());
        }
    }
}
