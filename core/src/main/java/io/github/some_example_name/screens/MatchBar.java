package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.StyleFactory;

/** Barra dividida entre os lados da partida; desliza até o novo valor em vez de saltar. */
final class MatchBar extends Widget {
    private static final float GAP = 3f;
    private final Drawable solid = StyleFactory.createSolid(Color.WHITE);
    private final Color[] colors;
    private final float[] target, shown;

    MatchBar(Color... colors) {
        this.colors = colors;
        target = new float[colors.length];
        shown = new float[colors.length];
        for (int index = 0; index < colors.length; index++) target[index] = shown[index] = 1f / colors.length;
        setTouchable(Touchable.disabled);
    }

    /** Proporções de cada lado; tudo zero divide a barra por igual. */
    void set(float... shares) {
        float total = 0f;
        for (float share : shares) total += Math.max(0f, share);
        for (int index = 0; index < target.length; index++) {
            target[index] = total <= 0f ? 1f / target.length : Math.max(0f, shares[index]) / total;
            if (!Motion.isEnabled()) shown[index] = target[index];
        }
    }

    @Override public void act(float delta) {
        super.act(delta);
        float step = Math.min(1f, delta * 4f);
        for (int index = 0; index < shown.length; index++) shown[index] += (target[index] - shown[index]) * step;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float x = getX(), usable = getWidth() - GAP * (shown.length - 1);
        for (int index = 0; index < shown.length; index++) {
            float width = usable * shown[index];
            Color color = colors[index];
            batch.setColor(color.r, color.g, color.b, parentAlpha * getColor().a);
            if (width > 0.5f) solid.draw(batch, x, getY(), width, getHeight());
            x += width + GAP;
        }
        batch.setColor(Color.WHITE);
    }

    @Override public float getPrefHeight() { return 8f; }
}
