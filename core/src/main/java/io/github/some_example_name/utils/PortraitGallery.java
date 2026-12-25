package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.utils.BufferUtils;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.world.PitchCast;
import io.github.some_example_name.world.PortraitStudio;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Retratos já fotografados. Cada tela pede os que mostra; o estúdio faz poucos por quadro e
 * os que ninguém vê há mais tempo saem da memória.
 */
public final class PortraitGallery {
    static final int SMALL = 128, LARGE = 512;
    private static final int MAX_SMALL = 260, MAX_LARGE = 10, PER_FRAME = 2, MAX_FAILURES = 3;

    /** Um pedido de retrato; a textura fica nula até a foto sair. */
    static final class Shot {
        final PlayerAppearance look;
        final Club club;
        final int age, size;
        final float yaw;
        private FrameBuffer buffer;
        private long seen;
        private boolean waiting;
        private Shot(PlayerAppearance look, int age, Club club, int size, float yaw) {
            this.look = look; this.age = age; this.club = club; this.size = size; this.yaw = yaw;
        }
        Texture texture() { return buffer == null ? null : buffer.getColorBufferTexture(); }
    }

    private static final Map<String, Shot> SHOTS = new HashMap<>();
    private static final List<Shot> QUEUE = new ArrayList<>();
    private static final IntBuffer VIEWPORT = BufferUtils.newIntBuffer(16);
    private static PortraitStudio studio;
    private static SpriteBatch printer;
    private static Texture blank;
    private static Object context;
    private static long frame;
    private static int failures;

    private PortraitGallery() { }

    /** O retrato pedido, pronto ou na fila. */
    static Shot find(PlayerAppearance look, int age, Club club, int size, float yaw) {
        renew();
        PortraitStudio.prepare();
        // a idade só muda o rosto aos poucos; faixas de três anos evitam refazer todos a cada temporada
        String key = look.hashCode() + "/" + look.code() + "/" + age / 3 + "/" + (club == null ? "" : club.getName()) + "/" + size + "/" + Math.round(yaw);
        Shot shot = SHOTS.get(key);
        if (shot == null) SHOTS.put(key, shot = new Shot(look, age, club, size, yaw));
        return shot;
    }

    /** Avisa que o retrato está na tela; quem não avisa não é fotografado. */
    static void want(Shot shot) {
        shot.seen = frame;
        if (shot.buffer != null || shot.waiting || failures >= MAX_FAILURES) return;
        shot.waiting = true;
        // foto grande é a que o jogador está olhando: passa na frente da lista
        if (shot.size > SMALL) QUEUE.add(0, shot);
        else QUEUE.add(shot);
    }

    /** Fotografa os próximos da fila. Chamado fora do desenho, uma vez por quadro. */
    static void work() {
        if (Gdx.graphics.getFrameId() == frame) return;
        frame = Gdx.graphics.getFrameId();
        if (QUEUE.isEmpty() || !PortraitStudio.isReady()) return;
        for (int done = 0; done < PER_FRAME && !QUEUE.isEmpty(); done++) {
            Shot shot = QUEUE.remove(0);
            shot.waiting = false;
            if (frame - shot.seen > 20) { done--; continue; }
            shoot(shot);
            if (shot.size > SMALL) break;
        }
        trim(SMALL, MAX_SMALL);
        trim(LARGE, MAX_LARGE);
    }

    private static void shoot(Shot shot) {
        VIEWPORT.clear();
        Gdx.gl20.glGetIntegerv(GL20.GL_VIEWPORT, VIEWPORT);
        int x = VIEWPORT.get(0), y = VIEWPORT.get(1), width = VIEWPORT.get(2), height = VIEWPORT.get(3);
        try {
            shot.buffer = develop(shot, shot.size);
            Texture picture = shot.buffer.getColorBufferTexture();
            picture.bind();
            Gdx.gl20.glGenerateMipmap(GL20.GL_TEXTURE_2D);
            picture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        } catch (RuntimeException failure) {
            failures++;
            Gdx.app.error("PortraitGallery", "Retrato indisponível", failure);
        } finally {
            Gdx.gl20.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
            Gdx.gl20.glViewport(x, y, width, height);
        }
    }

    /** Foto reduzida à metade, com a cor já multiplicada pela transparência. */
    private static FrameBuffer develop(Shot shot, int size) {
        if (studio == null) studio = new PortraitStudio();
        if (printer == null) printer = new SpriteBatch(1);
        PitchCast.Figure model = PortraitStudio.model();
        shot.look.apply(model, shot.age);
        model.kit = kit(shot.club);
        model.yaw = shot.yaw;
        Texture raw = studio.shoot(model, size, size <= SMALL);
        raw.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        FrameBuffer print = new FrameBuffer(Pixmap.Format.RGBA8888, size, size, false);
        print.begin();
        Gdx.gl20.glClearColor(0f, 0f, 0f, 0f);
        Gdx.gl20.glClear(GL20.GL_COLOR_BUFFER_BIT);
        printer.getProjectionMatrix().setToOrtho2D(0f, 0f, size, size);
        printer.disableBlending();
        printer.begin();
        printer.draw(raw, 0f, 0f, size, size, 0f, 0f, 1f, 1f);
        printer.end();
        print.end();
        return print;
    }

    /** Grava o retrato em PNG com fundo transparente. */
    public static FileHandle export(PlayerAppearance look, int age, Club club, float yaw, String name) {
        Shot shot = new Shot(look, age, club, 1024, yaw);
        VIEWPORT.clear();
        Gdx.gl20.glGetIntegerv(GL20.GL_VIEWPORT, VIEWPORT);
        FrameBuffer print = develop(shot, shot.size);
        Pixmap image = null;
        try {
            print.begin();
            image = Pixmap.createFromFrameBuffer(0, 0, shot.size, shot.size);
            print.end(VIEWPORT.get(0), VIEWPORT.get(1), VIEWPORT.get(2), VIEWPORT.get(3));
            // PNG guarda a cor sem a transparência multiplicada
            java.nio.ByteBuffer bytes = image.getPixels();
            for (int at = 0; at < bytes.capacity(); at += 4) {
                int alpha = bytes.get(at + 3) & 255;
                if (alpha == 0 || alpha == 255) continue;
                for (int c = 0; c < 3; c++) bytes.put(at + c, (byte) Math.min(255, (bytes.get(at + c) & 255) * 255 / alpha));
            }
            String file = name.replaceAll("[^\\p{L}\\p{N} _.-]", "").trim();
            FileHandle target = Gdx.files.external("WorldFD69/retratos/" + (file.isEmpty() ? "jogador" : file) + ".png");
            PixmapIO.writePNG(target, image, -1, true);
            return target;
        } finally {
            if (image != null) image.dispose();
            print.dispose();
        }
    }

    static boolean isAvailable() { return PortraitStudio.isReady() && failures < MAX_FAILURES; }

    private static PitchCast.Kit kit(Club club) {
        if (club == null) {
            // sem clube: agasalho neutro
            Color coat = Color.valueOf("2B3438"), trim = Color.valueOf("D9A441");
            return new PitchCast.Kit(coat, trim, coat, coat, trim, null);
        }
        ClubColors colors = ClubColors.of(club);
        PitchCast.Kit kit = new PitchCast.Kit(colors.shirt, colors.trim, colors.trim, colors.shirt, colors.trim, null);
        String print = ClubUniformAssets.forClub(club);
        if (print.startsWith("uniforme_")) kit.print = print;
        return kit;
    }

    private static void trim(int size, int limit) {
        int count = 0;
        for (Shot shot : SHOTS.values()) if (shot.size == size && shot.buffer != null) count++;
        while (count-- > limit) {
            Shot oldest = null;
            for (Shot shot : SHOTS.values()) if (shot.size == size && shot.buffer != null && (oldest == null || shot.seen < oldest.seen)) oldest = shot;
            if (oldest == null || frame - oldest.seen < 5) return;
            oldest.buffer.dispose();
            oldest.buffer = null;
            SHOTS.values().remove(oldest);
        }
    }

    /** Silhueta de quem ainda não foi fotografado. */
    static Texture blank() {
        if (blank != null) return blank;
        Pixmap image = new Pixmap(SMALL, SMALL, Pixmap.Format.RGBA8888);
        image.setColor(1f, 1f, 1f, 1f);
        image.fillCircle(64, 52, 26);
        image.fillRectangle(54, 70, 20, 24);
        image.fillCircle(64, 132, 46);
        blank = new Texture(image, true);
        image.dispose();
        blank.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return blank;
    }

    /** Outra janela de jogo no mesmo processo não enxerga as texturas da anterior. */
    private static void renew() {
        if (context == Gdx.graphics) return;
        context = Gdx.graphics;
        SHOTS.clear();
        QUEUE.clear();
        studio = null;
        printer = null;
        blank = null;
        failures = 0;
        frame = -1;
    }

    public static void dispose() {
        for (Shot shot : SHOTS.values()) if (shot.buffer != null) shot.buffer.dispose();
        SHOTS.clear();
        QUEUE.clear();
        if (studio != null) studio.dispose();
        if (printer != null) printer.dispose();
        if (blank != null) blank.dispose();
        studio = null;
        printer = null;
        blank = null;
        context = null;
    }
}
