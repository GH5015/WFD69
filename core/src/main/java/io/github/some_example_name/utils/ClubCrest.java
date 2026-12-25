package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.some_example_name.model.Club;

import java.util.HashMap;
import java.util.Map;

/**
 * Escudo que ocupa o tamanho pedido. As imagens têm margem transparente em volta do desenho;
 * aqui ela é descontada, e as texturas são divididas por todas as telas.
 */
public final class ClubCrest extends Widget {
    private static final Map<String, Texture> TEXTURES = new HashMap<>();
    /** Folga para sombras e contornos que passam um pouco do desenho. */
    private static final float MARGIN = (ClubLogoAssets.CANVAS_SIZE - ClubLogoAssets.CREST_SIZE - 12f) / 2f / ClubLogoAssets.CANVAS_SIZE;

    private final Club club;
    private Drawable glow;
    private final Color glowColor = new Color();
    private boolean watermark;
    private float time;

    public ClubCrest(Club club) { this.club = club; }

    /** Halo atrás do escudo, na cor pedida; respira devagar quando há animações. */
    public ClubCrest glow(Color color) {
        glow = StyleFactory.createGlow();
        glowColor.set(color);
        return this;
    }

    /** Desenho enorme e recortado à direita, para o fundo de um painel. */
    public ClubCrest watermark(float alpha) {
        watermark = true;
        getColor().a = alpha;
        setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
        return this;
    }

    @Override public float getPrefWidth() { return watermark ? 0f : 64f; }
    @Override public float getPrefHeight() { return watermark ? 0f : 64f; }
    @Override public float getMinWidth() { return 0f; }
    @Override public float getMinHeight() { return 0f; }

    @Override public void act(float delta) {
        super.act(delta);
        if (Motion.isEnabled()) time += delta;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        Color tint = getColor();
        float alpha = tint.a * parentAlpha, side = Math.min(getWidth(), getHeight());
        float centerX = getX() + getWidth() / 2f, centerY = getY() + getHeight() / 2f;
        if (glow != null) {
            float halo = side * (1.75f + .06f * MathUtils.sin(time * 1.6f));
            batch.setColor(glowColor.r, glowColor.g, glowColor.b, glowColor.a * alpha);
            glow.draw(batch, centerX - halo / 2f, centerY - halo / 2f, halo, halo);
        }
        Texture texture = texture(club);
        batch.setColor(tint.r, tint.g, tint.b, alpha);
        if (texture != null && watermark) drawCropped(batch, texture);
        else if (texture != null) {
            // A escala do ator vale para o escudo todo, então entradas animadas não precisam de um grupo.
            float width = side * getScaleX(), height = side * getScaleY();
            batch.draw(texture, centerX - width / 2f, centerY - height / 2f, width, height, MARGIN, 1f - MARGIN, 1f - MARGIN, MARGIN);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawCropped(Batch batch, Texture texture) {
        float size = Math.max(getHeight() * 1.55f, 1f);
        float left = getX() + getWidth() - size * .80f, bottom = getY() + getHeight() / 2f - size / 2f;
        float x1 = Math.max(getX(), left), x2 = Math.min(getX() + getWidth(), left + size);
        float y1 = Math.max(getY(), bottom), y2 = Math.min(getY() + getHeight(), bottom + size);
        if (x2 <= x1 || y2 <= y1) return;
        float span = 1f - MARGIN * 2f;
        batch.draw(texture, x1, y1, x2 - x1, y2 - y1,
            MARGIN + span * (x1 - left) / size, 1f - MARGIN - span * (y1 - bottom) / size,
            MARGIN + span * (x2 - left) / size, 1f - MARGIN - span * (y2 - bottom) / size);
    }

    private static Texture texture(Club club) {
        String path = club == null ? null : club.getLogoPath();
        if (path == null) return null;
        if (!TEXTURES.containsKey(path)) {
            TEXTURES.put(path, Gdx.files.internal(path).exists() ? ClubLogoAssets.load(path) : null);
        }
        return TEXTURES.get(path);
    }

    public static void disposeAll() {
        for (Texture texture : TEXTURES.values()) if (texture != null) texture.dispose();
        TEXTURES.clear();
    }
}
