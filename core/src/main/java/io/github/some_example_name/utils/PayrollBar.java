package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.some_example_name.model.ClubFinance;

/** Folha anual contra os três limites da liga; a parte que muda aparece em outra cor. */
public final class PayrollBar extends Widget {
    private final Drawable pixel = StyleFactory.createSolid(Color.WHITE);
    private final ClubFinance finance;
    private final long today;
    private long projected;
    private float shown;

    public PayrollBar(ClubFinance finance, long projected) {
        this.finance = finance;
        this.today = finance.getAnnualPayroll();
        this.projected = projected;
        shown = today;
        setTouchable(Touchable.disabled);
    }

    public void setProjected(long projected) { this.projected = projected; }

    /** A mesma cor em toda tela que mostra a folha. */
    public static Color color(ClubFinance finance, long payroll) {
        return payroll > finance.getHardCap() ? ScreenUI.DANGER : payroll > finance.getLuxuryTaxThreshold() ? ScreenUI.WARNING
            : payroll > finance.getSalaryCap() ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS;
    }

    @Override public void act(float delta) {
        super.act(delta);
        shown = Motion.isEnabled() ? shown + (projected - shown) * Math.min(1f, delta * 9f) : projected;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        double scale = Math.max(Math.max(finance.getHardCap(), projected), today) * 1.05d;
        float x = getX(), y = getY(), w = getWidth(), h = getHeight(), alpha = parentAlpha * getColor().a;
        fill(batch, StyleFactory.TRACK, alpha, x, y, w, h);
        float now = (float) (w * today / scale), then = (float) (w * shown / scale);
        Color tone = color(finance, projected);
        fill(batch, StyleFactory.BORDER_STRONG, alpha, x, y, Math.min(now, then), h);
        if (projected == today) fill(batch, tone, alpha, x, y, now, h);
        else if (then > now) fill(batch, tone, alpha, x + now, y, then - now, h);
        else fill(batch, tone, alpha * .35f, x + then, y, now - then, h);
        mark(batch, StyleFactory.SOFT_YELLOW, alpha, x + (float) (w * finance.getSalaryCap() / scale), y, h);
        mark(batch, ScreenUI.WARNING, alpha, x + (float) (w * finance.getLuxuryTaxThreshold() / scale), y, h);
        mark(batch, ScreenUI.DANGER, alpha, x + (float) (w * finance.getHardCap() / scale), y, h);
        batch.setColor(Color.WHITE);
    }

    private void mark(Batch batch, Color color, float alpha, float x, float y, float h) {
        fill(batch, StyleFactory.SURFACE_DEEP, alpha, x - 3f, y - 5f, 6f, h + 10f);
        fill(batch, color, alpha, x - 1.5f, y - 5f, 3f, h + 10f);
    }

    private void fill(Batch batch, Color color, float alpha, float x, float y, float w, float h) {
        if (w <= 0f) return;
        batch.setColor(color.r, color.g, color.b, color.a * alpha);
        pixel.draw(batch, x, y, w, h);
    }

    @Override public float getPrefWidth() { return 0f; }
    @Override public float getMinWidth() { return 0f; }
    @Override public float getPrefHeight() { return 22f; }
}
