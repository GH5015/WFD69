package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/** Gramado e fichas do campo tático, gerados uma vez: linhas suaves, corte de grama e luz de refletor. */
final class PitchArt {
    private static final int GRASS_DARK = 0x1C5A30, GRASS_LIGHT = 0x277240;
    private static final int STRIPES = 14;

    private PitchArt() { }

    /** Desenha em unidades de mundo: a margem ao redor do campo guarda as redes. */
    static Texture pitch(int width, int height, float marginX, float marginY) {
        Pixmap pixels = new Pixmap(width, height, Pixmap.Format.RGB888);
        float fieldWidth = width - marginX * 2f, fieldHeight = height - marginY * 2f;
        java.util.Random random = new java.util.Random(7L);
        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                float x = px + .5f - marginX, y = py + .5f - marginY;
                float u = x / fieldWidth, v = y / fieldHeight;
                boolean inside = u >= 0f && u <= 1f && v >= 0f && v <= 1f;

                // Corte em faixas com borda macia e um cruzado bem leve.
                float stripe = smoothWave(u * STRIPES);
                float cross = smoothWave(v * 8f);
                float light = stripe * .78f + cross * .22f;
                float shade = inside ? 1f : .74f;
                // Refletores nos quatro cantos do estádio e penumbra nas bordas.
                float cu = Math.abs(u - .5f) * 2f, cv = Math.abs(v - .5f) * 2f;
                shade *= 1.10f - .20f * cu * cu - .16f * cv * cv;
                shade += (random.nextFloat() - .5f) * .05f;

                float line = inside || near(x, y, fieldWidth, fieldHeight) ? lineCoverage(x, y, fieldWidth, fieldHeight) : 0f;
                int color = 0;
                for (int channel = 16; channel >= 0; channel -= 8) {
                    float dark = GRASS_DARK >> channel & 0xff, bright = GRASS_LIGHT >> channel & 0xff;
                    float grass = (dark + (bright - dark) * light) * shade;
                    float painted = grass + ((channel == 8 ? 244f : 236f) - grass) * line * .82f;
                    color |= Math.max(0, Math.min(255, Math.round(painted))) << channel;
                }
                pixels.drawPixel(px, height - 1 - py, color << 8 | 0xff);
            }
        }
        Texture texture = new Texture(pixels);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixels.dispose();
        return texture;
    }

    private static boolean near(float x, float y, float width, float height) {
        return x > -3f && y > -3f && x < width + 3f && y < height + 3f;
    }

    private static float smoothWave(float value) {
        float wave = (float) Math.sin(value * Math.PI) * 5f;
        return .5f + .5f * Math.max(-1f, Math.min(1f, wave));
    }

    /** As mesmas marcas do campo tático anterior, com espessura e contorno suave. */
    private static float lineCoverage(float x, float y, float w, float h) {
        float distance = box(x, y, 0f, 0f, w, h);
        distance = Math.min(distance, segment(x, y, w * .5f, 0f, w * .5f, h));
        distance = Math.min(distance, Math.abs(length(x - w * .5f, y - h * .5f) - h * .14f));
        // Tudo que existe nos dois lados é medido uma vez, espelhando o ponto.
        float mx = x > w * .5f ? w - x : x;
        distance = Math.min(distance, box(mx, y, 0f, h * .20f, w * .16f, h * .60f));
        distance = Math.min(distance, box(mx, y, 0f, h * .36f, w * .055f, h * .28f));
        if (mx > w * .16f) distance = Math.min(distance, Math.abs(length(mx - w * .11f, y - h * .5f) - h * .14f));
        float my = y > h * .5f ? h - y : y;
        distance = Math.min(distance, Math.abs(length(mx, my) - 13f));
        distance = Math.min(distance, Math.max(0f, length(x - w * .5f, y - h * .5f) - 3f));
        distance = Math.min(distance, Math.max(0f, length(mx - w * .11f, y - h * .5f) - 3f));
        return Math.max(0f, Math.min(1f, 1.75f - distance));
    }

    private static float box(float x, float y, float left, float bottom, float width, float height) {
        float right = left + width, top = bottom + height;
        return Math.min(
            Math.min(segment(x, y, left, bottom, right, bottom), segment(x, y, left, top, right, top)),
            Math.min(segment(x, y, left, bottom, left, top), segment(x, y, right, bottom, right, top)));
    }

    private static float segment(float x, float y, float x1, float y1, float x2, float y2) {
        float nearX = Math.max(Math.min(x1, x2), Math.min(Math.max(x1, x2), x));
        float nearY = Math.max(Math.min(y1, y2), Math.min(Math.max(y1, y2), y));
        return length(x - nearX, y - nearY);
    }

    private static float length(float x, float y) { return (float) Math.sqrt(x * x + y * y); }

    /** Ficha branca com volume, para ser tingida com a cor da camisa. */
    static Texture disc(boolean shaded) {
        return radial(128, (distance, x, y) -> {
            float alpha = clamp((1f - distance) * 30f);
            float tone = shaded ? 1f - .24f * clamp((y + x * .5f + .35f) * .8f) : 1f;
            return new float[] {tone, alpha};
        });
    }

    /** Mancha macia: sombras, rastro da bola, clarões. */
    static Texture glow() {
        return radial(64, (distance, x, y) -> new float[] {1f, (float) Math.pow(clamp(1f - distance), 1.6d)});
    }

    static Texture ring() {
        return radial(128, (distance, x, y) -> new float[] {1f, clamp(1.6f - Math.abs(distance - .90f) * 26f)});
    }

    private interface Shape { float[] toneAndAlpha(float distance, float x, float y); }

    private static Texture radial(int size, Shape shape) {
        Pixmap pixels = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.None);
        float half = size * .5f;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                float x = (px + .5f - half) / half, y = (py + .5f - half) / half;
                float[] value = shape.toneAndAlpha(length(x, y), x, y);
                int tone = Math.round(clamp(value[0]) * 255f), alpha = Math.round(clamp(value[1]) * 255f);
                pixels.drawPixel(px, py, tone << 24 | tone << 16 | tone << 8 | alpha);
            }
        }
        Texture texture = new Texture(pixels, true);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        pixels.dispose();
        return texture;
    }

    private static float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }
}
