package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

import java.util.Random;

/** Efeitos leves, desenhados por código, usados somente na conquista do usuário. */
final class ChampionCelebrationActor extends Actor {
    private static final int CONFETTI_COUNT = 150;
    private static final Color[] COLORS = {
        Color.valueOf("E5B73B"), Color.valueOf("FFF1B8"), Color.valueOf("4FC879"),
        Color.valueOf("E66A4E"), Color.valueOf("61A9E6")
    };

    private final ShapeRenderer renderer = new ShapeRenderer();
    private final float[] x = new float[CONFETTI_COUNT];
    private final float[] start = new float[CONFETTI_COUNT];
    private final float[] speed = new float[CONFETTI_COUNT];
    private final float[] drift = new float[CONFETTI_COUNT];
    private final float[] size = new float[CONFETTI_COUNT];
    private final int[] colorIndex = new int[CONFETTI_COUNT];
    private float elapsed;

    ChampionCelebrationActor(long seed) {
        setTouchable(Touchable.disabled);
        Random random = new Random(seed);
        for (int index = 0; index < CONFETTI_COUNT; index++) {
            x[index] = random.nextFloat();
            start[index] = random.nextFloat();
            speed[index] = 125f + random.nextFloat() * 210f;
            drift[index] = -38f + random.nextFloat() * 76f;
            size[index] = 5f + random.nextFloat() * 9f;
            colorIndex[index] = random.nextInt(COLORS.length);
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        elapsed += Math.min(delta, .1f);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float width = getWidth();
        float height = getHeight();
        if (width <= 0f || height <= 0f) return;

        batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        renderer.setProjectionMatrix(batch.getProjectionMatrix());
        renderer.begin(ShapeRenderer.ShapeType.Filled);

        drawCelebrationGlow(width, height, parentAlpha);
        drawFirework(width * .20f, height * .73f, 0f, parentAlpha);
        drawFirework(width * .80f, height * .69f, 1.15f, parentAlpha);
        drawFirework(width * .68f, height * .84f, 2.30f, parentAlpha);

        float travel = height + 160f;
        for (int index = 0; index < CONFETTI_COUNT; index++) {
            float fall = (start[index] * travel + elapsed * speed[index]) % travel;
            float py = height + 40f - fall;
            float px = x[index] * width + MathUtils.sin(elapsed * 1.7f + index) * drift[index];
            float pieceWidth = size[index] * (index % 3 == 0 ? .42f : 1f);
            Color color = COLORS[colorIndex[index]];
            renderer.setColor(color.r, color.g, color.b, .88f * parentAlpha);
            renderer.rect(px, py, pieceWidth, size[index] * .55f);
        }

        renderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
    }

    private void drawCelebrationGlow(float width, float height, float alpha) {
        float pulse = .5f + .5f * MathUtils.sin(elapsed * 2.2f);
        renderer.setColor(0.90f, 0.67f, 0.16f, (.025f + pulse * .018f) * alpha);
        float centerX = width * .5f;
        float centerY = height * .52f;
        for (int ray = 0; ray < 18; ray++) {
            float angle = ray * MathUtils.PI2 / 18f + elapsed * .025f;
            float next = angle + .055f;
            renderer.triangle(
                centerX, centerY,
                centerX + MathUtils.cos(angle) * width, centerY + MathUtils.sin(angle) * height,
                centerX + MathUtils.cos(next) * width, centerY + MathUtils.sin(next) * height
            );
        }
        renderer.setColor(0.90f, 0.67f, 0.16f, .055f * alpha);
        renderer.circle(centerX, centerY, 185f + pulse * 18f, 64);
    }

    private void drawFirework(float centerX, float centerY, float delay, float alpha) {
        float cycle = (elapsed + delay) % 2.9f;
        if (cycle > 1.15f) return;
        float progress = cycle / 1.15f;
        float fade = 1f - progress;
        for (int ray = 0; ray < 18; ray++) {
            float angle = ray * MathUtils.PI2 / 18f + delay;
            float radius = 24f + progress * 115f;
            float px = centerX + MathUtils.cos(angle) * radius;
            float py = centerY + MathUtils.sin(angle) * radius;
            renderer.setColor(.98f, .77f, .25f, fade * .72f * alpha);
            renderer.circle(px, py, 3.5f + fade * 2.5f, 10);
        }
    }

    void dispose() {
        renderer.dispose();
    }
}
