package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/** A bola do campo tático: uma esfera de gomos que rola na direção em que anda. */
final class PitchBall implements Disposable {
    private static final int SIZE = 40;
    private static final Vector3[] SPOTS = new Vector3[12];
    static {
        float g = 1.618034f;
        for (int i = 0; i < 12; i++) {
            float a = i % 2 == 0 ? 1f : -1f, b = i / 2 % 2 == 0 ? g : -g;
            SPOTS[i] = (i < 4 ? new Vector3(0f, a, b) : i < 8 ? new Vector3(a, b, 0f) : new Vector3(b, 0f, a)).nor();
        }
    }

    private final Pixmap pixels = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
    private final Texture texture;
    private final Matrix3 turn = new Matrix3().setToRotation(new Vector3(.4f, .8f, .2f).nor(), 35f), step = new Matrix3();
    private final Vector3 axis = new Vector3();
    private final Vector3[] seen = new Vector3[12];

    PitchBall() {
        pixels.setBlending(Pixmap.Blending.None);
        for (int i = 0; i < seen.length; i++) seen[i] = new Vector3();
        paint();
        texture = new Texture(pixels, false);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    Texture texture() { return texture; }

    /** @param dx deslocamento na tela, em raios da bola */
    void roll(float dx, float dy) {
        float far = (float) Math.sqrt(dx * dx + dy * dy);
        if (far < .02f) return;
        // rápido demais, os gomos pareceriam parados ou andando para trás
        turn.mulLeft(step.setToRotation(axis.set(-dy / far, dx / far, 0f), Math.min(far, .85f) * MathUtils.radiansToDegrees));
        paint();
        texture.draw(pixels, 0, 0);
    }

    private void paint() {
        for (int i = 0; i < 12; i++) seen[i].set(SPOTS[i]).mul(turn);
        float half = SIZE * .5f, radius = half - 1.5f;
        for (int py = 0; py < SIZE; py++) for (int px = 0; px < SIZE; px++) {
            float x = (px + .5f - half) / radius, y = (half - py - .5f) / radius, d = x * x + y * y;
            float cover = MathUtils.clamp((1f - (float) Math.sqrt(d)) * radius + .8f, 0f, 1f);
            if (cover <= 0f) { pixels.drawPixel(px, py, 0); continue; }
            float z = (float) Math.sqrt(Math.max(0f, 1f - d)), first = -1f, second = -1f, third = -1f;
            for (Vector3 spot : seen) {
                float near = spot.x * x + spot.y * y + spot.z * z;
                if (near > first) { third = second; second = first; first = near; } else if (near > second) { third = second; second = near; } else if (near > third) third = near;
            }
            float dark = MathUtils.clamp((first - .905f) * 26f, 0f, 1f); // pentágono
            float seam = MathUtils.clamp(1f - (second - third) * 24f, 0f, 1f) * MathUtils.clamp((.93f - first) * 30f, 0f, 1f) * .45f;
            float light = .60f + .46f * MathUtils.clamp(-x * .30f + y * .62f + z * .55f, 0f, 1f), tone = MathUtils.lerp(1f, .13f, Math.max(dark, seam)) * light;
            int grey = MathUtils.clamp(Math.round(tone * 255f), 0, 255);
            pixels.drawPixel(px, py, grey << 24 | grey << 16 | Math.round(grey * .985f) << 8 | Math.round(cover * 255f));
        }
    }

    @Override public void dispose() {
        texture.dispose();
        pixels.dispose();
    }
}
