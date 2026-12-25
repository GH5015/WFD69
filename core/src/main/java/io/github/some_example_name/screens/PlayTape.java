package io.github.some_example_name.screens;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/** Fita dos últimos segundos do campo tático, para repetir um gol exatamente como ele aconteceu. */
final class PlayTape {
    static final int PLAYERS = 11, STRIDE = 3, BALL = PLAYERS * 2 * STRIDE, SIZE = BALL + 3;
    private static final int FRAMES = 420;

    private final float[][] frames = new float[FRAMES][SIZE];
    private final float[] times = new float[FRAMES];
    private int count;
    private float clock;

    /** @param delta tempo de jogo, já com a velocidade da transmissão */
    void record(MiniTacticalField field, float delta) {
        if (delta <= 0f) return;
        clock += delta;
        int index = count % FRAMES;
        count++;
        times[index] = clock;
        float[] frame = frames[index];
        for (int side = 0; side < 2; side++) {
            Vector2[] team = field.team(side == 0);
            for (int slot = 0; slot < PLAYERS; slot++) {
                int at = (side * PLAYERS + slot) * STRIDE;
                frame[at] = team[slot].x;
                frame[at + 1] = team[slot].y;
                frame[at + 2] = field.lift(side == 0, slot);
            }
        }
        frame[BALL] = field.ball().x;
        frame[BALL + 1] = field.ball().y;
        frame[BALL + 2] = field.ballHeight();
    }

    /** Um corte brusco não pode aparecer na repetição como um salto. */
    void clear() { count = 0; }

    float end() { return clock; }
    /** Instante mais antigo ainda guardado. */
    float start() { return count == 0 ? clock : times[count <= FRAMES ? 0 : count % FRAMES]; }

    /** Quadro no instante pedido, interpolado entre os dois vizinhos. */
    boolean read(float time, float[] out) {
        if (count < 2) return false;
        int newest = count - 1, oldest = Math.max(0, count - FRAMES), after = newest;
        while (after > oldest + 1 && times[(after - 1) % FRAMES] >= time) after--;
        float[] a = frames[(after - 1) % FRAMES], b = frames[after % FRAMES];
        float from = times[(after - 1) % FRAMES], to = times[after % FRAMES];
        float share = to <= from ? 1f : MathUtils.clamp((time - from) / (to - from), 0f, 1f);
        for (int i = 0; i < SIZE; i++) out[i] = a[i] + (b[i] - a[i]) * share;
        return true;
    }
}
