package io.github.some_example_name.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;

/**
 * Esqueleto dos atletas: transforma os ângulos de {@link PitchCast} na posição de cada osso.
 * Ombro, cotovelo, quadril e joelho têm um osso a mais, com metade do giro, para a junta não murchar.
 */
final class AthleteRig {
    static final float THIGH = .43f, SHIN = .42f, ANKLE = .085f, HIP_X = .092f, HIP_Y = THIGH + SHIN + ANKLE;
    static final float SHOULDER_X = .174f, SHOULDER_Y = 1.386f, UPPER_ARM = .285f, WRIST = .545f, CUFF = .205f;
    /** Em repouso os braços ficam abertos, a meio caminho entre o corpo e o alto. */
    static final float REST_ARM = 45f;
    static final int PELVIS = 0, CHEST = 1, HEAD_BONE = 2, ARM_LEFT = 3, ARM_RIGHT = 7, LEG_LEFT = 11, LEG_RIGHT = 16, BONES = 21;
    private static final float WAIST_Y = 1.02f, NECK_Y = 1.485f;

    /** Três linhas de quatro números por osso, prontas para o programa de vídeo. */
    final float[] palette = new float[BONES * 12];

    private final Quaternion root = new Quaternion(), chest = new Quaternion(), turn = new Quaternion(), other = new Quaternion(), half = new Quaternion(), world = new Quaternion();
    private final Vector3 base = new Vector3(), pivot = new Vector3(), joint = new Vector3(), from = new Vector3(), to = new Vector3(), rest = new Vector3();
    private float size;

    void pose(PitchCast.Figure who) {
        float[] pose = who.pose;
        size = who.height;
        boolean kneeling = who.mood == PitchCast.Mood.KNEEL && who.speed < 1f;
        float hips = Math.max(reach(pose[PitchCast.HIP_L], pose[PitchCast.KNEE_L], pose[PitchCast.SPREAD], kneeling), reach(pose[PitchCast.HIP_R], pose[PitchCast.KNEE_R], pose[PitchCast.SPREAD], kneeling));
        float down = Math.abs(MathUtils.sinDeg(pose[PitchCast.PITCH])), over = Math.abs(MathUtils.sinDeg(pose[PitchCast.ROLL]));
        base.set(who.x, PitchCast.GROUND + who.lift + pose[PitchCast.RISE] + MathUtils.lerp(hips * size, .15f, Math.max(down, over)), who.z);
        root.set(Vector3.Y, who.yaw).mul(turn.set(Vector3.X, pose[PitchCast.PITCH])).mul(turn.set(Vector3.Z, -pose[PitchCast.ROLL]));

        // o quadril fica na origem; o tronco se inclina na cintura e gira contra as pernas
        float lean = pose[PitchCast.LEAN], twist = (pose[PitchCast.HIP_L] - pose[PitchCast.HIP_R]) * .13f;
        write(PELVIS, turn.idt(), joint.set(0f, 0f, 0f), rest.set(0f, HIP_Y, 0f));
        chest.set(Vector3.X, lean).mul(turn.set(Vector3.Y, twist));
        write(CHEST, chest, joint.set(0f, WAIST_Y - HIP_Y, 0f), rest.set(0f, WAIST_Y, 0f));
        onChest(0f, NECK_Y, -.012f, pivot);
        write(HEAD_BONE, turn.set(Vector3.X, lean * .35f + pose[PitchCast.HEAD]), pivot, rest.set(0f, NECK_Y, -.012f));

        arm(1, ARM_LEFT, pose[PitchCast.ARM_L], pose[PitchCast.OUT_L], pose[PitchCast.ELBOW_L]);
        arm(-1, ARM_RIGHT, pose[PitchCast.ARM_R], pose[PitchCast.OUT_R], pose[PitchCast.ELBOW_R]);
        leg(1, LEG_LEFT, pose[PitchCast.HIP_L], pose[PitchCast.KNEE_L], pose[PitchCast.SPREAD], kneeling);
        leg(-1, LEG_RIGHT, pose[PitchCast.HIP_R], pose[PitchCast.KNEE_R], pose[PitchCast.SPREAD], kneeling);
    }

    private static float toe(float hip, float knee, boolean kneeling) { return kneeling ? hip - knee - 62f : hip - knee * .55f; }

    /** Quanto a perna alcança abaixo do quadril: joelho, calcanhar ou ponta do pé, o que estiver mais baixo. */
    private static float reach(float hip, float knee, float spread, boolean kneeling) {
        float bent = THIGH * MathUtils.cosDeg(hip), toe = toe(hip, knee, kneeling);
        float ankle = bent + SHIN * MathUtils.cosDeg(hip - knee), sole = ANKLE * MathUtils.cosDeg(toe);
        float foot = Math.max(sole + .060f * MathUtils.sinDeg(toe), sole - .185f * MathUtils.sinDeg(toe));
        return Math.max(bent + .052f, ankle + Math.max(foot, .040f)) * MathUtils.cosDeg(spread);
    }

    private void onChest(float x, float y, float z, Vector3 out) {
        chest.transform(out.set(x, y - WAIST_Y, z));
        out.y += WAIST_Y - HIP_Y;
    }

    private void arm(int side, int first, float swing, float out, float elbow) {
        float sa = MathUtils.sinDeg(out), ca = MathUtils.cosDeg(out);
        to.set(sa * side, -ca * MathUtils.cosDeg(swing), ca * MathUtils.sinDeg(swing));
        // com o braço no alto, o ombro sobe junto
        float raised = MathUtils.clamp(to.y * .5f + .5f, 0f, 1f);
        onChest(side * (SHOULDER_X - .018f * raised), SHOULDER_Y + .040f * raised * raised, 0f, pivot);
        from.set(side * MathUtils.sinDeg(REST_ARM), -MathUtils.cosDeg(REST_ARM), 0f);
        rest.set(side * SHOULDER_X, SHOULDER_Y, 0f);
        // parte da posição do peito, para a inclinação do tronco não torcer a manga
        joint.set(from);
        chest.transform(joint);
        turn.setFromCross(joint, to).mul(chest);
        half.set(chest).slerp(turn, .5f);
        write(first, half, pivot, rest);
        write(first + 1, turn, pivot, rest);
        pivot.mulAdd(to, UPPER_ARM);
        rest.mulAdd(from, UPPER_ARM);
        float bend = swing + elbow, tuck = out * (1f - Math.min(1f, elbow / 120f)), sb = MathUtils.sinDeg(tuck), cb = MathUtils.cosDeg(tuck);
        joint.set(sb * side, -cb * MathUtils.cosDeg(bend), cb * MathUtils.sinDeg(bend));
        other.setFromCross(to, joint).mul(turn);
        half.set(turn).slerp(other, .5f);
        write(first + 2, half, pivot, rest);
        write(first + 3, other, pivot, rest);
    }

    private void leg(int side, int first, float hip, float knee, float spread, boolean kneeling) {
        pivot.set(side * HIP_X, 0f, 0f);
        rest.set(side * HIP_X, HIP_Y, 0f);
        half.set(Vector3.Z, side * spread);
        turn.set(half).mul(other.set(Vector3.X, -hip));
        world.idt().slerp(turn, .5f);
        write(first, world, pivot, rest);
        write(first + 1, turn, pivot, rest);
        to.set(0f, -THIGH, 0f);
        pivot.add(turn.transform(to));
        rest.y -= THIGH;
        other.set(half).mul(world.set(Vector3.X, -(hip - knee)));
        world.set(turn).slerp(other, .5f);
        write(first + 2, world, pivot, rest);
        write(first + 3, other, pivot, rest);
        to.set(0f, -SHIN, 0f);
        pivot.add(other.transform(to));
        rest.y -= SHIN;
        turn.set(Vector3.Y, side * 9f).mul(other.set(Vector3.X, -toe(hip, knee, kneeling)));
        write(first + 4, turn, pivot, rest);
    }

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

    /** Direção do corpo em repouso levada pelo osso, sem o tamanho. */
    Vector3 aim(int bone, float x, float y, float z, Vector3 out) {
        int i = bone * 12;
        return out.set(palette[i] * x + palette[i + 1] * y + palette[i + 2] * z, palette[i + 4] * x + palette[i + 5] * y + palette[i + 6] * z,
            palette[i + 8] * x + palette[i + 9] * y + palette[i + 10] * z).nor();
    }
}
