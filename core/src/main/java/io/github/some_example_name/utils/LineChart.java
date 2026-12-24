package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

/** Linha com área preenchida, valores sobre os pontos e legenda embaixo. Desenha-se da esquerda para a direita. */
public final class LineChart extends WidgetGroup {
    private static final float LABEL_HEIGHT = 22f;
    private static final float SIDE = 44f;
    private static final float DRAW_TIME = .7f;

    private final double[] values;
    private final Color color;
    private final TextureRegionDrawable pixel = (TextureRegionDrawable) StyleFactory.createSolid(Color.WHITE);
    private final Drawable dot;
    private final List<Label> captions = new ArrayList<>();
    private final List<Label> numbers = new ArrayList<>();
    private double low, high;
    private int projectedFrom = Integer.MAX_VALUE;
    private float progress = Motion.isEnabled() ? 0f : 1f;

    /** Os valores e as legendas têm o mesmo tamanho; a escala nunca fica menor que minimumRange. */
    public LineChart(Skin skin, List<? extends Number> points, List<String> labels, double minimumRange,
                     Color color, DoubleFunction<String> format) {
        this.color = color;
        dot = StyleFactory.createBadge(color);
        values = new double[points.size()];
        low = Double.MAX_VALUE;
        high = -Double.MAX_VALUE;
        for (int index = 0; index < values.length; index++) {
            values[index] = points.get(index).doubleValue();
            low = Math.min(low, values[index]);
            high = Math.max(high, values[index]);
        }
        double missing = Math.max(0d, minimumRange - (high - low));
        low -= missing / 2d + (high - low) * .10d;
        high += missing / 2d + (high - low) * .06d;
        for (int index = 0; index < values.length; index++) {
            captions.add(label(skin, labels.get(index), ScreenUI.MUTED_TEXT));
            numbers.add(label(skin, format.apply(values[index]), StyleFactory.TEXT_PRIMARY));
        }
    }

    /** Do ponto index em diante é previsão: aparece mais apagado. */
    public LineChart projectedFrom(int index) {
        projectedFrom = index;
        for (int point = index; point < values.length; point++) numbers.get(point).setColor(ScreenUI.MUTED_TEXT);
        return this;
    }

    private Label label(Skin skin, String text, Color tint) {
        Label label = new Label(text, skin, "font-bold");
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.setColor(tint);
        label.setAlignment(Align.center);
        addActor(label);
        return label;
    }

    /** Só mostra os textos que cabem, sempre incluindo o último. */
    @Override public void layout() {
        if (values.length == 0) return;
        float spacing = values.length == 1 ? getWidth() : (getWidth() - SIDE * 2f) / (values.length - 1);
        float widest = 0f;
        for (int index = 0; index < values.length; index++) {
            widest = Math.max(widest, Math.max(captions.get(index).getPrefWidth(), numbers.get(index).getPrefWidth()));
        }
        int step = Math.max(1, MathUtils.ceil((widest + 12f) / Math.max(1f, spacing)));
        for (int index = 0; index < values.length; index++) {
            boolean shown = (values.length - 1 - index) % step == 0;
            Label caption = captions.get(index), number = numbers.get(index);
            caption.setVisible(shown);
            number.setVisible(shown);
            place(caption, pointX(index), 0f);
            place(number, pointX(index), Math.min(getHeight() - LABEL_HEIGHT, pointY(index) + 9f));
        }
    }

    private void place(Label label, float center, float y) {
        float width = label.getPrefWidth();
        label.setBounds(MathUtils.clamp(center - width / 2f, 0f, Math.max(0f, getWidth() - width)), y, width, LABEL_HEIGHT);
    }

    private float pointX(int index) {
        if (values.length == 1) return getWidth() / 2f;
        return SIDE + (getWidth() - SIDE * 2f) * index / (values.length - 1);
    }

    private float pointY(int index) { return toY(values[index]); }

    private float toY(double value) {
        float bottom = LABEL_HEIGHT + 4f, top = getHeight() - LABEL_HEIGHT - 6f;
        return high <= low ? (bottom + top) / 2f : bottom + (top - bottom) * (float) ((value - low) / (high - low));
    }

    @Override public void act(float delta) {
        super.act(delta);
        progress = Math.min(1f, progress + delta / DRAW_TIME);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float alpha = parentAlpha * getColor().a;
        float x = getX(), y = getY(), floor = LABEL_HEIGHT + 2f;
        for (int line = 0; line < 4; line++) {
            fill(batch, StyleFactory.BORDER_SUBTLE, alpha * .8f, x, y + floor + (getHeight() - floor - LABEL_HEIGHT) * line / 3f, getWidth(), 1f);
        }
        if (low < 0d && high > 0d) fill(batch, ScreenUI.DANGER, alpha * .7f, x, y + toY(0d), getWidth(), 2f);
        float limit = getWidth() * progress;
        for (int index = 0; index + 1 < values.length; index++) {
            float x1 = pointX(index), x2 = pointX(index + 1), y1 = pointY(index), y2 = pointY(index + 1);
            float strength = index + 1 >= projectedFrom ? .4f : 1f;
            for (float column = x1; column < Math.min(x2, limit); column += 3f) {
                float top = MathUtils.lerp(y1, y2, (column - x1) / (x2 - x1));
                fill(batch, color, alpha * .16f * strength, x + column, y + floor, Math.min(3f, x2 - column), top - floor);
            }
            if (x1 >= limit) continue;
            float part = Math.min(1f, (limit - x1) / (x2 - x1));
            segment(batch, pixel, color, alpha * strength, x + x1, y + y1, x + MathUtils.lerp(x1, x2, part), y + MathUtils.lerp(y1, y2, part), 3f);
        }
        batch.setColor(1f, 1f, 1f, alpha);
        for (int index = 0; index < values.length; index++) {
            if (pointX(index) > limit) continue;
            float size = index == values.length - 1 ? 12f : 8f;
            dot.draw(batch, x + pointX(index) - size / 2f, y + pointY(index) - size / 2f, size, size);
        }
        batch.setColor(Color.WHITE);
        super.draw(batch, parentAlpha);
    }

    private void fill(Batch batch, Color tint, float alpha, float x, float y, float width, float height) {
        batch.setColor(tint.r, tint.g, tint.b, alpha);
        pixel.draw(batch, x, y, width, height);
    }

    static void segment(Batch batch, TextureRegionDrawable pixel, Color tint, float alpha,
                        float x1, float y1, float x2, float y2, float thickness) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        batch.setColor(tint.r, tint.g, tint.b, alpha);
        pixel.draw(batch, x1, y1 - thickness / 2f, 0f, thickness / 2f, length, thickness, 1f, 1f,
            MathUtils.atan2(y2 - y1, x2 - x1) * MathUtils.radiansToDegrees);
    }

    @Override public float getPrefWidth() { return 0f; }
    @Override public float getPrefHeight() { return 0f; }
}
