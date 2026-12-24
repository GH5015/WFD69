package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

import java.util.Arrays;

/** Desenho de 0 a 100 em cada eixo: mostra de relance que tipo de jogador é. */
public final class RadarChart extends WidgetGroup {
    private static final float OPEN_TIME = .55f;

    private final int[] values;
    private final Label[] labels;
    private final Color color;
    private final TextureRegionDrawable pixel = (TextureRegionDrawable) StyleFactory.createSolid(Color.WHITE);
    private float progress = Motion.isEnabled() ? 0f : 1f;

    public RadarChart(Skin skin, String[] names, int[] values, Color color) {
        this.values = values;
        this.color = color;
        labels = new Label[names.length];
        for (int axis = 0; axis < names.length; axis++) {
            Label label = new Label(names[axis] + "  " + values[axis], skin, "font-bold");
            label.setFontScale(ScreenUI.TEXT_BODY);
            label.setColor(values[axis] >= 80 ? ScreenUI.SUCCESS : values[axis] >= 60 ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT);
            label.setAlignment(Align.center);
            labels[axis] = label;
            addActor(label);
        }
    }

    private float radius() { return Math.min(getHeight() / 2f - 30f, getWidth() / 2f - 95f); }
    private float axisX(int axis, float distance) { return getWidth() / 2f + MathUtils.cosDeg(90f - axis * 360f / values.length) * distance; }
    private float axisY(int axis, float distance) { return getHeight() / 2f - radius() * .06f + MathUtils.sinDeg(90f - axis * 360f / values.length) * distance; }

    @Override public void layout() {
        for (int axis = 0; axis < values.length; axis++) {
            float width = labels[axis].getPrefWidth(), height = labels[axis].getPrefHeight();
            float side = MathUtils.cosDeg(90f - axis * 360f / values.length);
            float x = axisX(axis, radius() + 12f) + (side - 1f) * width / 2f;
            float y = axisY(axis, radius() + 14f) - height / 2f;
            labels[axis].setBounds(x, y, width, height);
        }
    }

    @Override public void act(float delta) {
        super.act(delta);
        progress = Math.min(1f, progress + delta / OPEN_TIME);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float alpha = parentAlpha * getColor().a, radius = radius();
        for (int ring = 1; ring <= 4; ring++) {
            float[] frame = polygon(axis -> radius * 1f, ring / 4f);
            outline(batch, frame, StyleFactory.BORDER_STRONG, alpha * (ring == 4 ? .9f : .45f), 1.5f);
        }
        for (int axis = 0; axis < values.length; axis++) {
            LineChart.segment(batch, pixel, StyleFactory.BORDER_STRONG, alpha * .45f, getX() + axisX(axis, 0f), getY() + axisY(axis, 0f),
                getX() + axisX(axis, radius), getY() + axisY(axis, radius), 1.5f);
        }
        float[] shape = polygon(axis -> radius * values[axis] / 100f, 1f - (1f - progress) * (1f - progress));
        batch.setColor(color.r, color.g, color.b, alpha * .30f);
        fill(batch, shape);
        outline(batch, shape, color, alpha, 3f);
        batch.setColor(Color.WHITE);
        super.draw(batch, parentAlpha);
    }

    private interface Distance { float of(int axis); }

    private float[] polygon(Distance distance, float scale) {
        float[] points = new float[values.length * 2];
        for (int axis = 0; axis < values.length; axis++) {
            points[axis * 2] = getX() + axisX(axis, distance.of(axis) * scale);
            points[axis * 2 + 1] = getY() + axisY(axis, distance.of(axis) * scale);
        }
        return points;
    }

    private void outline(Batch batch, float[] points, Color tint, float alpha, float thickness) {
        for (int index = 0; index < points.length; index += 2) {
            int next = (index + 2) % points.length;
            LineChart.segment(batch, pixel, tint, alpha, points[index], points[index + 1], points[next], points[next + 1], thickness);
        }
    }

    /** Preenche por colunas de 2 px, porque o Batch só desenha retângulos. */
    private void fill(Batch batch, float[] points) {
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
        for (int index = 0; index < points.length; index += 2) {
            left = Math.min(left, points[index]);
            right = Math.max(right, points[index]);
        }
        float[] cuts = new float[values.length];
        for (float x = left + 1f; x < right; x += 2f) {
            int count = 0;
            for (int index = 0; index < points.length; index += 2) {
                int next = (index + 2) % points.length;
                float x1 = points[index], x2 = points[next];
                if ((x1 <= x) == (x2 <= x)) continue;
                cuts[count++] = MathUtils.lerp(points[index + 1], points[next + 1], (x - x1) / (x2 - x1));
            }
            Arrays.sort(cuts, 0, count);
            for (int index = 0; index + 1 < count; index += 2) pixel.draw(batch, x - 1f, cuts[index], 2f, cuts[index + 1] - cuts[index]);
        }
    }

    @Override public float getPrefWidth() { return 0f; }
    @Override public float getPrefHeight() { return 0f; }
}
