package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.MathUtils;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Trechos de captura de movimento usados em campo. O arquivo sai de
 * {@code tools/movimentos/gerar_movimentos.py}; sem ele a cena continua com as poses escritas à mão.
 */
final class MotionClips {
    static final String FILE = "jogadores/movimentos.bin";

    static final class Clip {
        final int frames;
        final boolean loops;
        /** Metros por segundo do quadril e segundos do trecho. */
        final float speed, length;
        private final float[] data;
        private final float rate;

        private Clip(DataInputStream in) throws IOException {
            loops = in.readByte() != 0;
            frames = in.readUnsignedShort();
            rate = in.readFloat();
            speed = in.readFloat();
            length = (loops ? frames : frames - 1) / rate;
            data = new float[frames * STRIDE];
            for (int i = 0; i < data.length; i++) data[i] = in.readShort() / (i % STRIDE == STRIDE - 1 ? 10000f : 32767f);
        }

        float cycle() { return speed * length; }

        /** @param time em segundos; os trechos que não dão a volta param nas pontas */
        void read(float time, AthletePose out) {
            float at = time * rate;
            int one, two;
            if (loops) {
                at -= MathUtils.floor(at / frames) * (float) frames;
                one = Math.min(frames - 1, (int) at);
                two = (one + 1) % frames;
            } else {
                at = MathUtils.clamp(at, 0f, frames - 1.001f);
                one = (int) at;
                two = one + 1;
            }
            float share = at - (int) at;
            for (int part = 0; part < AthletePose.PARTS; part++) {
                int a = one * STRIDE + part * 4, b = two * STRIDE + part * 4;
                float dot = data[a] * data[b] + data[a + 1] * data[b + 1] + data[a + 2] * data[b + 2] + data[a + 3] * data[b + 3];
                float next = dot < 0f ? -share : share, keep = 1f - share;
                out.turn[part].set(data[a] * keep + data[b] * next, data[a + 1] * keep + data[b + 1] * next,
                    data[a + 2] * keep + data[b + 2] * next, data[a + 3] * keep + data[b + 3] * next).nor();
            }
            int end = STRIDE - 1;
            out.hipX = out.hipZ = 0f;
            out.hipY = MathUtils.lerp(data[one * STRIDE + end], data[two * STRIDE + end], share);
        }
    }

    private static final int STRIDE = AthletePose.PARTS * 4 + 1;
    private static MotionClips loaded;
    private static boolean broken;
    private final Map<String, Clip> clips = new HashMap<>();
    final Clip walk, jog, run, trudge, strut, idle, hips, shot, strike, pass, jump, party, seated, rise, back, flip, cartwheel, dance, wave, hurl, brake, push, stretch, tap, blast, drive;

    /** @return nulo quando o arquivo não existe ou não pode ser lido */
    static MotionClips get() {
        if (loaded != null || broken || Gdx.files == null) return loaded;
        try {
            FileHandle file = Gdx.files.internal(FILE);
            if (file.exists()) loaded = new MotionClips(file.readBytes());
        } catch (IOException | RuntimeException failure) {
            if (Gdx.app != null) Gdx.app.error("MotionClips", "Movimentos indisponíveis", failure);
        }
        broken = loaded == null;
        return loaded;
    }

    private MotionClips(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != 0x574D4F56 || in.readByte() != 1) throw new IOException("Formato desconhecido");
        int count = in.readUnsignedByte();
        for (int i = 0; i < count; i++) { String name = in.readUTF(); clips.put(name, new Clip(in)); }
        walk = clip("andar"); jog = clip("trotar"); run = clip("correr"); trudge = clip("arrastar"); strut = clip("euforico");
        idle = clip("parado"); hips = clip("cintura"); shot = clip("chute"); strike = clip("batida"); pass = clip("passe");
        jump = clip("salto"); party = clip("festa"); seated = clip("sentado"); rise = clip("levantar");
        back = clip("recuar"); flip = clip("mortal"); cartwheel = clip("estrela"); dance = clip("danca"); wave = clip("acenar"); hurl = clip("arremesso");
        brake = clip("frear"); push = clip("erguer"); stretch = clip("alongar"); tap = clip("chapa"); blast = clip("bomba"); drive = clip("peito");
    }

    private Clip clip(String name) throws IOException {
        Clip clip = clips.get(name);
        if (clip == null) throw new IOException("Falta o movimento " + name);
        return clip;
    }
}
