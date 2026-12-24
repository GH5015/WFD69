package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TransformDrawable;

/**
 * Palco das cerimônias: refletores que passeiam ou miram um ponto, poeira no ar e,
 * se pedido, a cortina. Com as animações reduzidas tudo fica parado no lugar final.
 */
public final class StageLights extends Actor {
    private static final int DUST = 34;
    /** Quanto da largura cada lado da cortina ocupa depois de aberta. */
    private static final float CURTAIN_OPEN = .085f;
    private static final float OPENING = 1.5f;

    private final TransformDrawable beam = (TransformDrawable) StyleFactory.createBeam();
    private final Drawable glow = StyleFactory.createGlow();
    private final Drawable velvet = StyleFactory.createCurtain();
    private final Drawable shadow = StyleFactory.createSolid(Color.BLACK);
    private final Drawable trim = StyleFactory.createSolid(StyleFactory.GOLD);
    private final Color tint = new Color(StyleFactory.SOFT_YELLOW);
    private final Color target = new Color(tint);
    private final Vector2 aim = new Vector2(.5f, .32f);
    private final Vector2 aimTarget = new Vector2(aim);
    private boolean aimed;
    private boolean curtain;
    private float curtainTime = OPENING;
    private float focus;
    private float time;

    public StageLights() { setTouchable(Touchable.disabled); }

    /** Cortina nas laterais; {@code animated} a faz abrir a partir do centro. */
    public StageLights withCurtain(boolean animated) {
        curtain = true;
        curtainTime = animated && Motion.isEnabled() ? 0f : OPENING;
        return this;
    }

    /** Os refletores param de passear e miram o ponto, em fração da área do palco. */
    public void aim(float x, float y) {
        aimed = true;
        aimTarget.set(x, y);
        if (!Motion.isEnabled()) aim.set(aimTarget);
    }

    public void roam() { aimed = false; }

    public void setTint(Color color) {
        target.set(color);
        if (!Motion.isEnabled()) tint.set(color);
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (!Motion.isEnabled()) { focus = aimed ? 1f : 0f; return; }
        time += delta;
        curtainTime = Math.min(OPENING, curtainTime + delta);
        float step = Math.min(1f, delta * 7f);
        aim.lerp(aimTarget, step);
        focus = MathUtils.lerp(focus, aimed ? 1f : 0f, Math.min(1f, delta * 4f));
        tint.lerp(target, Math.min(1f, delta * 5f));
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        float alpha = parentAlpha * getColor().a, w = getWidth(), h = getHeight();
        float floorX = getX() + w * MathUtils.lerp(.5f, aim.x, focus);
        batch.setColor(tint.r, tint.g, tint.b, (.10f + .10f * focus) * alpha);
        glow.draw(batch, floorX - w * .34f, getY() - h * .16f, w * .68f, h * .42f);
        for (int lamp = 0; lamp < 4; lamp++) {
            float x = getX() + w * (.14f + lamp * .24f), top = getY() + h + 30f;
            float sway = MathUtils.sin(time * (.5f + lamp * .13f) + lamp * 1.9f) * 17f;
            float aimX = getX() + w * aim.x, aimY = getY() + h * aim.y;
            float direct = MathUtils.atan2(aimX - x, top - aimY) * MathUtils.radiansToDegrees;
            float angle = MathUtils.lerp(sway, direct, focus);
            float width = h * MathUtils.lerp(.52f, .40f, focus), length = h * 1.18f;
            batch.setColor(tint.r, tint.g, tint.b, MathUtils.lerp(.12f, .19f, focus) * alpha);
            beam.draw(batch, x - width / 2f, top - length, width / 2f, length, width, length, 1f, 1f, angle);
        }
        for (int speck = 0; speck < DUST; speck++) {
            float drift = (speck * .6180339f + time * (.010f + speck % 5 * .004f)) % 1f;
            float x = getX() + w * ((speck * .7548777f) % 1f) + MathUtils.sin(time * .6f + speck) * 14f;
            float size = 5f + speck % 4 * 3f;
            batch.setColor(tint.r, tint.g, tint.b, (.16f + .14f * MathUtils.sin(time * 1.4f + speck * 2.1f)) * alpha);
            glow.draw(batch, x, getY() + h * drift, size, size);
        }
        if (curtain) drawCurtain(batch, alpha, w, h);
        batch.setColor(Color.WHITE);
    }

    private void drawCurtain(Batch batch, float alpha, float w, float h) {
        float open = Interpolation.pow2.apply(MathUtils.clamp(curtainTime / OPENING, 0f, 1f));
        float width = w * MathUtils.lerp(.5f, CURTAIN_OPEN, open);
        batch.setColor(1f, 1f, 1f, .40f * alpha);
        shadow.draw(batch, getX() + width, getY(), 14f, h);
        shadow.draw(batch, getX() + w - width - 14f, getY(), 14f, h);
        batch.setColor(1f, 1f, 1f, alpha);
        velvet.draw(batch, getX(), getY(), width, h);
        velvet.draw(batch, getX() + w - width, getY(), width, h);
        batch.setColor(1f, 1f, 1f, .8f * alpha);
        trim.draw(batch, getX() + width - 3f, getY(), 3f, h);
        trim.draw(batch, getX() + w - width, getY(), 3f, h);
    }
}
