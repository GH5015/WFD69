package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** Interesse do clube em relação ao ponto de aceite, marcado por um traço no fim da barra. */
final class TradeInterestBar extends Widget {
    private static final float ACCEPT_AT = .94f;
    private final Drawable solid = StyleFactory.createSolid(Color.WHITE);
    private final float target;
    private final Color color;
    private float shown;

    TradeInterestBar(int interest, int previous) {
        target = interest / 100f;
        shown = Motion.isEnabled() ? previous / 100f : target;
        color = colorFor(interest);
        setTouchable(Touchable.disabled);
    }

    static Color colorFor(int interest) {
        return interest >= 100 ? ScreenUI.SUCCESS : interest >= 65 ? StyleFactory.SOFT_YELLOW
            : interest >= 40 ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    static String labelFor(int interest) {
        return interest >= 100 ? "ACEITA A PROPOSTA" : interest >= 88 ? "QUASE LÁ" : interest >= 65 ? "INTERESSADO"
            : interest >= 40 ? "AVALIANDO" : interest > 0 ? "POUCO INTERESSE" : "AGUARDANDO PROPOSTA";
    }

    @Override public void act(float delta) {
        super.act(delta);
        shown += (target - shown) * Math.min(1f, delta * 5f);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float alpha = parentAlpha * getColor().a, line = getWidth() * ACCEPT_AT;
        paint(batch, StyleFactory.SURFACE_RAISED, alpha, getX(), getY(), getWidth(), getHeight());
        float fill = target >= 1f && shown > .995f ? getWidth() : line * shown;
        paint(batch, color, alpha, getX(), getY(), fill, getHeight());
        paint(batch, StyleFactory.CREME_AGED, alpha, getX() + line, getY() - 4f, 3f, getHeight() + 8f);
        batch.setColor(Color.WHITE);
    }

    private void paint(Batch batch, Color tint, float alpha, float x, float y, float width, float height) {
        if (width < 1f) return;
        batch.setColor(tint.r, tint.g, tint.b, tint.a * alpha);
        solid.draw(batch, x, y, width, height);
    }

    @Override public float getPrefHeight() { return 14f; }
}
