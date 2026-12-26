package io.github.some_example_name.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;

/**
 * Esqueleto dos atletas: transforma a {@link AthletePose} de cada um na posição de cada osso.
 * Ombro, cotovelo, quadril e joelho têm um osso a mais, com metade do giro, para a junta não murchar.
 */
final class AthleteRig {
    static final float THIGH = .43f, SHIN = .42f, ANKLE = .085f, HIP_X = .092f, HIP_Y = THIGH + SHIN + ANKLE;
    static final float SHOULDER_X = .174f, SHOULDER_Y = 1.386f, UPPER_ARM = .285f, WRIST = .545f, CUFF = .205f;
    /** Em repouso os braços ficam abertos, a meio caminho entre o corpo e o alto. */
    static final float REST_ARM = 45f;
    static final int PELVIS = 0, CHEST = 1, HEAD_BONE = 2, ARM_LEFT = 3, ARM_RIGHT = 7, LEG_LEFT = 11, LEG_RIGHT = 16, BONES = 21;
    static final float WAIST_Y = 1.02f, NECK_Y = 1.485f;

    /** Três linhas de quatro números por osso, prontas para o programa de vídeo. */
    final float[] palette = new float[BONES * 12];

    private final Quaternion root = new Quaternion(), half = new Quaternion();
    private final Vector3 base = new Vector3(), joint = new Vector3(), rest = new Vector3();
    private float size;

    void pose(PitchCast.Figure who) {
        AthletePose body = who.motion.body;
        size = who.height;
        base.set(who.motion.x(who), PitchCast.GROUND + who.motion.air, who.motion.z(who));
        root.set(Vector3.Y, who.yaw);

        // o tronco dobra na cintura, que acompanha o quadril
        write(PELVIS, body.turn[AthletePose.PELVIS], joint.set(body.hipX, body.hipY, body.hipZ), rest.set(0f, HIP_Y, 0f));
        write(CHEST, body.turn[AthletePose.CHEST], body.chest(0f, WAIST_Y, 0f, joint), rest.set(0f, WAIST_Y, 0f));
        write(HEAD_BONE, body.turn[AthletePose.HEAD], body.chest(0f, NECK_Y, -.012f, joint), rest.set(0f, NECK_Y, -.012f));
        for (int side = 1; side >= -1; side -= 2) {
            boolean left = side > 0;
            // ombro e cotovelo com metade do giro de cada lado, para a junta não murchar
            Quaternion upper = body.turn[left ? AthletePose.ARM_L : AthletePose.ARM_R], fore = body.turn[left ? AthletePose.FOREARM_L : AthletePose.FOREARM_R];
            int first = left ? ARM_LEFT : ARM_RIGHT;
            body.shoulder(side, joint);
            rest.set(side * SHOULDER_X, SHOULDER_Y, 0f);
            write(first, between(body.turn[AthletePose.CHEST], upper), joint, rest);
            write(first + 1, upper, joint, rest);
            body.elbow(side, joint);
            rest.add(side * MathUtils.sinDeg(REST_ARM) * UPPER_ARM, -MathUtils.cosDeg(REST_ARM) * UPPER_ARM, 0f);
            write(first + 2, between(upper, fore), joint, rest);
            write(first + 3, fore, joint, rest);

            Quaternion thigh = body.turn[left ? AthletePose.THIGH_L : AthletePose.THIGH_R], shin = body.turn[left ? AthletePose.SHIN_L : AthletePose.SHIN_R];
            first = left ? LEG_LEFT : LEG_RIGHT;
            body.hip(side, joint);
            rest.set(side * HIP_X, HIP_Y, 0f);
            write(first, between(body.turn[AthletePose.PELVIS], thigh), joint, rest);
            write(first + 1, thigh, joint, rest);
            body.knee(side, joint);
            rest.y -= THIGH;
            write(first + 2, between(thigh, shin), joint, rest);
            write(first + 3, shin, joint, rest);
            body.ankle(side, joint);
            rest.y -= SHIN;
            write(first + 4, body.turn[left ? AthletePose.FOOT_L : AthletePose.FOOT_R], joint, rest);
        }
    }

    private Quaternion between(Quaternion one, Quaternion two) { AthletePose.mix(half.set(one), two, .5f); return half; }

    /** Osso que gira em torno de {@code at} (corpo) o que em repouso girava em torno de {@code origin}. */
    private void write(int bone, Quaternion rotation, Vector3 at, Vector3 origin) {
        spin.set(root).mul(rotation).nor();
        shift.set(at);
        root.transform(shift).scl(size).add(base);
        float x = spin.x, y = spin.y, z = spin.z, w = spin.w;
        row(bone * 12, 1f - 2f * (y * y + z * z), 2f * (x * y - z * w), 2f * (x * z + y * w), shift.x, origin);
        row(bone * 12 + 4, 2f * (x * y + z * w), 1f - 2f * (x * x + z * z), 2f * (y * z - x * w), shift.y, origin);
        row(bone * 12 + 8, 2f * (x * z - y * w), 2f * (y * z + x * w), 1f - 2f * (x * x + y * y), shift.z, origin);
    }

    private final Quaternion spin = new Quaternion();
    private final Vector3 shift = new Vector3();

    private void row(int at, float a, float b, float c, float move, Vector3 origin) {
        palette[at] = a * size;
        palette[at + 1] = b * size;
        palette[at + 2] = c * size;
        palette[at + 3] = move - (a * origin.x + b * origin.y + c * origin.z) * size;
    }

    /** Onde um ponto do corpo em repouso foi parar, seguindo um único osso. */
    Vector3 place(int bone, float x, float y, float z, Vector3 out) {
        int i = bone * 12;
        return out.set(palette[i] * x + palette[i + 1] * y + palette[i + 2] * z + palette[i + 3],
            palette[i + 4] * x + palette[i + 5] * y + palette[i + 6] * z + palette[i + 7],
            palette[i + 8] * x + palette[i + 9] * y + palette[i + 10] * z + palette[i + 11]);
    }

    /** Direção do mundo trazida para o corpo em repouso. */
    Vector3 back(int bone, Vector3 way) {
        int i = bone * 12;
        float x = way.x, y = way.y, z = way.z, scale = 1f / size;
        return way.set((palette[i] * x + palette[i + 4] * y + palette[i + 8] * z) * scale, (palette[i + 1] * x + palette[i + 5] * y + palette[i + 9] * z) * scale,
            (palette[i + 2] * x + palette[i + 6] * y + palette[i + 10] * z) * scale);
    }

    /** Direção do corpo em repouso levada pelo osso, sem o tamanho. */
    Vector3 aim(int bone, float x, float y, float z, Vector3 out) {
        int i = bone * 12;
        return out.set(palette[i] * x + palette[i + 1] * y + palette[i + 2] * z, palette[i + 4] * x + palette[i + 5] * y + palette[i + 6] * z,
            palette[i + 8] * x + palette[i + 9] * y + palette[i + 10] * z).nor();
    }
}
