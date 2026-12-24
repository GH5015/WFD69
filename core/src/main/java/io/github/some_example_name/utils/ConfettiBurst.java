package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

import java.util.Random;

/** Estouro único de papel picado a partir de dois pontos; some sozinho. */
public final class ConfettiBurst extends Actor {
    private static final float LIFE = 2.8f;
    private static final float GRAVITY = 720f;
    private static final Color[] COLORS = {
        StyleFactory.GOLD, StyleFactory.SOFT_YELLOW, StyleFactory.SUCCESS, StyleFactory.CREME_AGED
    };

    private final Drawable[] papers;
    private final float[] x, y, speedX, speedY, size;
    private float elapsed;

    /** width: distância entre os dois canhões; os dois ficam em y = 0. */
    ConfettiBurst(int pieces, float width) {
        this(pieces, width, COLORS);
    }

    /** Papéis nas cores de quem comemora. */
    public ConfettiBurst(int pieces, float width, Color... colors) {
        setTouchable(Touchable.disabled);
        papers = new Drawable[colors.length];
        for (int index = 0; index < colors.length; index++) papers[index] = StyleFactory.createSolid(colors[index]);
        x = new float[pieces];
        y = new float[pieces];
        speedX = new float[pieces];
        speedY = new float[pieces];
        size = new float[pieces];
        Random random = new Random();
        for (int index = 0; index < pieces; index++) {
            boolean left = index % 2 == 0;
            float angle = (left ? 50f : 98f) + random.nextFloat() * 32f;
            float speed = 520f + random.nextFloat() * 560f;
            x[index] = left ? 0f : width;
            speedX[index] = MathUtils.cosDeg(angle) * speed;
            speedY[index] = MathUtils.sinDeg(angle) * speed;
            size[index] = 6f + random.nextFloat() * 8f;
        }
    }

    @Override public void act(float delta) {
        super.act(delta);
        float step = Math.min(delta, 0.05f);
        elapsed += delta;
        for (int index = 0; index < x.length; index++) {
            speedX[index] *= 1f - 0.9f * step;
            speedY[index] = Math.max(-230f, speedY[index] - GRAVITY * step);
            x[index] += (speedX[index] + MathUtils.sin(elapsed * 5f + index) * 26f) * step;
            y[index] += speedY[index] * step;
        }
        if (elapsed >= LIFE) remove();
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        float alpha = parentAlpha * MathUtils.clamp((LIFE - elapsed) / 0.7f, 0f, 1f);
        batch.setColor(1f, 1f, 1f, alpha);
        for (int index = 0; index < x.length; index++) {
            // O papel gira no ar: a largura aparente oscila.
            float flip = 0.25f + 0.75f * Math.abs(MathUtils.sin(elapsed * 6f + index * 1.7f));
            papers[index % papers.length].draw(batch, getX() + x[index], getY() + y[index],
                size[index] * flip, size[index] * 0.62f);
        }
        batch.setColor(Color.WHITE);
    }
}
