package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Desenha os símbolos que a Roboto não possui (estrelas, setas, marcadores).
 * Sem isso eles simplesmente desaparecem do texto, sem erro nenhum.
 */
public final class SymbolGlyphs {
    public static final String SYMBOLS = "★☆✓→←↑↓↔⇄↗↘●○▲▼▶■◆⚠█░";
    private static final int CELL = 64;
    private static final int COLUMNS = 4;
    /** Folga entre células para os mipmaps não misturarem símbolos vizinhos. */
    private static final int MARGIN = 8;

    private SymbolGlyphs() {}

    public static void addTo(BitmapFont font) {
        BitmapFont.BitmapFontData data = font.getData();
        BitmapFont.Glyph reference = data.getGlyph('H');
        if (reference == null) return;

        int rows = (SYMBOLS.length() + COLUMNS - 1) / COLUMNS;
        Pixmap sheet = new Pixmap(COLUMNS * CELL, rows * CELL, Pixmap.Format.RGBA8888);
        sheet.setBlending(Pixmap.Blending.None);
        sheet.setColor(1f, 1f, 1f, 0f);
        sheet.fill();
        for (int index = 0; index < SYMBOLS.length(); index++) {
            draw(sheet, SYMBOLS.charAt(index), index % COLUMNS * CELL, index / COLUMNS * CELL);
        }
        Texture texture = new Texture(sheet, true);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        sheet.dispose();

        int page = font.getRegions().size;
        font.getRegions().add(new TextureRegion(texture));
        int size = Math.round(reference.height * 1.02f);
        for (int index = 0; index < SYMBOLS.length(); index++) {
            char symbol = SYMBOLS.charAt(index);
            if (data.getGlyph(symbol) != null && data.getGlyph(symbol) != data.missingGlyph) continue;
            BitmapFont.Glyph glyph = new BitmapFont.Glyph();
            glyph.id = symbol;
            glyph.width = size;
            glyph.height = size;
            glyph.xoffset = 1;
            glyph.yoffset = reference.yoffset;
            glyph.xadvance = size + 3;
            glyph.page = page;
            float left = index % COLUMNS * CELL + MARGIN;
            float top = index / COLUMNS * CELL + MARGIN;
            float extent = CELL - MARGIN * 2f;
            glyph.u = left / (COLUMNS * CELL);
            glyph.u2 = (left + extent) / (COLUMNS * CELL);
            // O glifo é desenhado de baixo para cima; a imagem, de cima para baixo.
            glyph.v = (top + extent) / (rows * CELL);
            glyph.v2 = top / (rows * CELL);
            data.setGlyph(symbol, glyph);
        }
    }

    /** Amostra a forma 4x4 por pixel para obter bordas suaves. */
    private static void draw(Pixmap sheet, char symbol, int left, int top) {
        float extent = CELL - MARGIN * 2f;
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                int hits = 0;
                for (int sample = 0; sample < 16; sample++) {
                    float px = (x + (sample % 4 + .5f) / 4f - MARGIN) / extent * 2f - 1f;
                    float py = 1f - (y + (sample / 4 + .5f) / 4f - MARGIN) / extent * 2f;
                    if (contains(symbol, px, py)) hits++;
                }
                if (hits > 0) sheet.drawPixel(left + x, top + y, Color.rgba8888(1f, 1f, 1f, hits / 16f));
            }
        }
    }

    /** Formas em um quadrado de -1 a 1, com y para cima. */
    private static boolean contains(char symbol, float x, float y) {
        switch (symbol) {
            case '★': return star(x, y, 1f);
            case '☆': return star(x, y, 1f) && !star(x, y, .62f);
            case '✓': return segment(x, y, -.75f, -.05f, -.22f, -.62f) || segment(x, y, -.22f, -.62f, .8f, .62f);
            case '→': return arrow(x, y);
            case '←': return arrow(-x, y);
            case '↑': return arrow(y, x);
            case '↓': return arrow(-y, x);
            case '↔': return Math.abs(x) < .5f && Math.abs(y) < .14f || head(x, y) || head(-x, y);
            case '●': return x * x + y * y < .36f;
            case '⇄': return arrow(x * 1.05f, (y - .42f) * 1.5f) || arrow(-x * 1.05f, (y + .42f) * 1.5f);
            case '↗': return arrow((x + y) * .75f, (y - x) * .75f);
            case '↘': return arrow((x - y) * .75f, (y + x) * .75f);
            case '○': return x * x + y * y < .36f && x * x + y * y > .19f;
            case '▶': return triangle(-y, x);
            case '■': return Math.abs(x) < .62f && Math.abs(y) < .62f;
            case '◆': return Math.abs(x) + Math.abs(y) < .8f;
            case '█': return Math.abs(x) < .8f && Math.abs(y) < .9f;
            case '░': return Math.abs(x) < .8f && Math.abs(y) < .9f && !(Math.abs(x) < .6f && Math.abs(y) < .7f);
            case '▲': return triangle(x, y);
            case '▼': return triangle(x, -y);
            case '⚠': return triangle(x, y) && !(Math.abs(x) < .1f && (y > -.28f && y < .3f || y > -.62f && y < -.42f));
            default: return false;
        }
    }

    private static boolean arrow(float x, float y) {
        return x > -.9f && x < .3f && Math.abs(y) < .14f || head(x, y);
    }

    private static boolean head(float x, float y) {
        return x > .2f && x < .95f && Math.abs(y) < (.95f - x) * .72f;
    }

    private static boolean triangle(float x, float y) {
        return y > -.8f && Math.abs(x) < (.85f - y) * .58f;
    }

    private static boolean segment(float x, float y, float x1, float y1, float x2, float y2) {
        float dx = x2 - x1, dy = y2 - y1;
        float position = Math.max(0f, Math.min(1f, ((x - x1) * dx + (y - y1) * dy) / (dx * dx + dy * dy)));
        float ox = x - x1 - position * dx, oy = y - y1 - position * dy;
        return ox * ox + oy * oy < .16f * .16f;
    }

    private static boolean star(float x, float y, float scale) {
        double angle = Math.atan2(x, y) / (Math.PI * 2 / 5);
        double local = Math.abs(angle - Math.rint(angle)) * (Math.PI * 2 / 5);
        double distance = Math.sqrt(x * x + y * y) / scale;
        // Distância da aresta entre a ponta (raio 1) e o vértice interno (raio .42).
        double inner = .42, half = Math.PI / 5;
        double edge = inner * Math.sin(half) / (Math.sin(local) * (1 - inner * Math.cos(half))
            + Math.cos(local) * inner * Math.sin(half));
        return distance < edge;
    }
}
