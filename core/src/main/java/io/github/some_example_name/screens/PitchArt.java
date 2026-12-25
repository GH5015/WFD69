package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import io.github.some_example_name.world.PhotoLibrary;

/** Gramado, torcida e fichas do campo tático, gerados uma vez: corte de grama, desgaste e cal irregular. */
final class PitchArt {
    private static final int GRASS_DARK = 0x245A2C, GRASS_LIGHT = 0x34743A, SOIL = 0x7A6E42;
    private static final int STRIPES = 14, TILE = 256;
    private static float[] grain;
    /** Fotos da grama e da terra, vistas de cima; nulas se os arquivos faltarem. */
    private static final int SHOT = 256;
    private static float[] lawn, dirt;
    private static boolean shot;

    private PitchArt() { }

    /**
     * Desenha em unidades de mundo: a margem ao redor do campo guarda as redes, as placas e o recuo da linha.
     * @param scale pontos da textura por unidade
     */
    static Texture pitch(int width, int height, float scale, float marginX, float bottom, float top) {
        int across = Math.round(width * scale), tall = Math.round(height * scale);
        Pixmap pixels = new Pixmap(across, tall, Pixmap.Format.RGB888);
        java.nio.ByteBuffer out = pixels.getPixels();
        float fieldWidth = width - marginX * 2f, fieldHeight = height - bottom - top;
        if (!shot) {
            shot = true;
            lawn = PhotoLibrary.shade("gramado", SHOT);
            dirt = PhotoLibrary.shade("terra", SHOT);
        }
        noise(0f, 0f); // monta a grade de ruído antes de dividir as linhas entre os núcleos
        java.util.stream.IntStream.range(0, tall).parallel().forEach(py -> {
            byte[] row = new byte[across * 3];
            java.util.Random random = new java.util.Random(7L + py * 7919L);
            for (int px = 0; px < across; px++) {
                point(row, px, py, (px + .5f) / scale - marginX, (tall - py - .5f) / scale - bottom, fieldWidth, fieldHeight, random.nextFloat());
            }
            java.nio.ByteBuffer into = out.duplicate();
            into.position(py * row.length);
            into.put(row);
        });
        Texture texture = new Texture(pixels);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixels.dispose();
        return texture;
    }

    /** Um ponto do gramado. Fica fora do laço para a máquina virtual compilá-lo logo nas primeiras linhas. */
    private static void point(byte[] row, int px, int py, float x, float y, float fieldWidth, float fieldHeight, float chance) {
        float u = x / fieldWidth, v = y / fieldHeight;
        boolean inside = u >= 0f && u <= 1f && v >= 0f && v <= 1f;

        // Corte em faixas com borda macia e um cruzado bem leve; a grama não cresce igual em todo canto.
        float wide = noise(x * .012f, y * .015f), patch = noise(x * .055f + 40f, y * .07f + 9f), leaf = noise(x * .9f, y * .9f + 70f);
        float stripe = smoothWave(u * STRIPES + (patch - .5f) * .05f), cross = smoothWave(v * 8f);
        float light = (inside ? stripe * .66f + cross * .16f : .30f) + (wide - .5f) * .34f + (patch - .5f) * .22f;
        // Refletores nos quatro cantos do estádio e penumbra nas bordas.
        float cu = Math.abs(u - .5f) * 2f, cv = Math.abs(v - .5f) * 2f;
        float shade = (inside ? 1.10f : 1.02f) - .16f * cu * cu - .12f * cv * cv;
        float blades = photo(lawn, px * .976f - py * .858f, px * .858f + py * .976f) * .6f + photo(lawn, px * .55f + py * .24f + 91f, py * .55f - px * .24f) * .4f;
        if (lawn == null) shade += (leaf - .5f) * .16f + (chance - .5f) * .05f;
        else shade *= 1f + (blades - 1f) * .42f;
        float ground = photo(dirt, px * .76f - py * .24f, px * .24f + py * .76f);

        float worn = Math.max(0f, wear(x, y, fieldWidth, fieldHeight) - (1f - patch) * .55f - (1f - leaf) * .22f);
        float line = inside || near(x, y, fieldWidth, fieldHeight) ? lineCoverage(x, y, fieldWidth, fieldHeight) * (.70f + .22f * leaf + .10f * patch) : 0f;
        for (int channel = 0; channel < 3; channel++) {
            int shift = 16 - channel * 8;
            float dark = GRASS_DARK >> shift & 0xff, bright = GRASS_LIGHT >> shift & 0xff, soil = (SOIL >> shift & 0xff) * ground;
            float grass = dark + (bright - dark) * light;
            grass = (grass + (soil - grass) * Math.min(.42f, worn * .8f)) * shade;
            float painted = grass + ((channel == 1 ? 242f : 235f) - grass) * Math.min(1f, line);
            row[px * 3 + channel] = (byte) Math.max(0, Math.min(255, Math.round(painted)));
        }
    }

    /** Ponto de uma foto que se repete, 1 sem ela; quem chama gira as coordenadas para a emenda não formar quadrados. */
    private static float photo(float[] shades, float u, float v) {
        if (shades == null) return 1f;
        int ix = (int) Math.floor(u), iy = (int) Math.floor(v), mask = SHOT - 1;
        float fx = u - ix, fy = v - iy;
        int row = (iy & mask) * SHOT, next = (iy + 1 & mask) * SHOT, left = ix & mask, right = ix + 1 & mask;
        float low = shades[row + left] * (1f - fx) + shades[row + right] * fx, high = shades[next + left] * (1f - fx) + shades[next + right] * fx;
        return low + (high - low) * fy;
    }

    /** Onde as chuteiras castigam: boca do gol, marca do pênalti, centro e a beirada de quem corre com a bandeira. */
    private static float wear(float x, float y, float w, float h) {
        float mx = x > w * .5f ? w - x : x;
        float mouth = spot(mx - w * .018f, y - h * .5f, w * .030f, h * .135f), spot = spot(mx - w * .11f, y - h * .5f, w * .012f, h * .030f) * .8f;
        float kick = spot(x - w * .5f, y - h * .5f, w * .020f, h * .050f) * .85f, edge = spot(0f, y - h * 1.022f, 1f, h * .018f) * .55f + spot(0f, y + h * .014f, 1f, h * .016f) * .55f;
        return Math.max(Math.max(mouth * 1.15f, spot), Math.max(kick, edge));
    }

    private static float spot(float x, float y, float rx, float ry) {
        float d = x * x / (rx * rx) + y * y / (ry * ry);
        return d > 4f ? 0f : (float) Math.exp(-d);
    }

    /** Ruído liso e barato, de 0 a 1, que se repete a cada 256 unidades. */
    private static float noise(float x, float y) {
        if (grain == null) {
            java.util.Random random = new java.util.Random(19L);
            float[] made = new float[TILE * TILE];
            for (int i = 0; i < made.length; i++) made[i] = random.nextFloat();
            grain = made;
        }
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3f - 2f * fx);
        fy = fy * fy * (3f - 2f * fy);
        int x0 = ix & TILE - 1, x1 = ix + 1 & TILE - 1, y0 = (iy & TILE - 1) * TILE, y1 = (iy + 1 & TILE - 1) * TILE;
        float low = grain[y0 + x0] + (grain[y0 + x1] - grain[y0 + x0]) * fx, high = grain[y1 + x0] + (grain[y1 + x1] - grain[y1 + x0]) * fx;
        return low + (high - low) * fy;
    }

    private static final int[] SKINS = {0xE8B48E, 0xC98F66, 0x9A6440, 0x6B432A, 0xF0C4A2}, CLOTHES = {0xE9E6DC, 0x2B3140, 0x8A2F2B, 0x2F5D8C, 0x6E6A60, 0xC9A23A, 0x3C6B45, 0x15181D};

    /** Primeiras fileiras da arquibancada, cabeça e ombros: a maioria com as cores da casa. */
    static Texture crowd(int width, int height, com.badlogic.gdx.graphics.Color shirt, com.badlogic.gdx.graphics.Color trim) {
        int s = 2, across = width * s, tall = height * s;
        Pixmap pixels = new Pixmap(across, tall, Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.SourceOver);
        java.util.Random random = new java.util.Random(23L);
        int home = com.badlogic.gdx.graphics.Color.rgba8888(shirt) >>> 8, other = com.badlogic.gdx.graphics.Color.rgba8888(trim) >>> 8;
        int rows = Math.max(1, Math.round(height / 5f));
        for (int row = 0; row < rows; row++) { // de trás para a frente
            float dim = .62f + .34f * row / rows;
            int base = Math.round((row + 1f) * tall / rows);
            pixels.setColor(.10f * dim, .12f * dim, .14f * dim, 1f);
            pixels.fillRectangle(0, base - tall / rows, across, tall / rows + 2);
            for (float x = random.nextFloat() * 6f; x < across; x += 8f + random.nextFloat() * 3.5f) {
                if (random.nextFloat() < .06f) continue;
                float pick = random.nextFloat();
                int cloth = pick < .46f ? home : pick < .62f ? other : CLOTHES[random.nextInt(CLOTHES.length)], skin = SKINS[random.nextInt(SKINS.length)];
                int jump = random.nextInt(3), cx = Math.round(x);
                paint(pixels, cloth, dim);
                pixels.fillCircle(cx, base - 1 - jump, 4);
                pixels.fillRectangle(cx - 4, base - 1 - jump, 9, 5);
                paint(pixels, skin, dim);
                pixels.fillCircle(cx, base - 7 - jump, 2);
                paint(pixels, random.nextFloat() < .75f ? 0x1D1712 : 0x6B4A2C, dim);
                pixels.fillRectangle(cx - 2, base - 10 - jump, 5, 2);
            }
        }
        Texture texture = new Texture(pixels, false);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixels.dispose();
        return texture;
    }

    private static void paint(Pixmap pixels, int color, float dim) {
        pixels.setColor((color >> 16 & 0xff) / 255f * dim, (color >> 8 & 0xff) / 255f * dim, (color & 0xff) / 255f * dim, 1f);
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
