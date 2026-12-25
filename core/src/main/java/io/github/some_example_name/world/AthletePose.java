package io.github.some_example_name.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;

/**
 * Pose de um atleta, tanto a da captura de movimento quanto a escrita à mão: para onde cada parte
 * girou a partir do corpo em repouso e a altura do quadril. Os giros são os do corpo inteiro (não os
 * da junta anterior), num espaço em que ele olha para +z com os pés em y = 0 e tamanho 1.
 */
final class AthletePose {
    static final int PELVIS = 0, CHEST = 1, HEAD = 2, ARM_L = 3, FOREARM_L = 4, ARM_R = 5, FOREARM_R = 6,
        THIGH_L = 7, SHIN_L = 8, FOOT_L = 9, THIGH_R = 10, SHIN_R = 11, FOOT_R = 12, PARTS = 13;
    /** Pontos da sola em relação ao tornozelo: calcanhar e ponta. */
    private static final float HEEL = -.06f, TOE = .185f;
    /** Onde o pé apoia quando empurra o chão. */
    static final float BALL_OF_FOOT = .10f;

    final Quaternion[] turn = new Quaternion[PARTS];
    /** Quadril: altura acima da sola e desvio para o lado e para a frente. */
    float hipX, hipY = AthleteRig.HIP_Y, hipZ;

    private static final Quaternion REST_LEG = new Quaternion(), REST_L = new Quaternion(), REST_R = new Quaternion();
    private static final Vector3 DOWN = new Vector3(0f, -1f, 0f);
    private static final float SIDE = MathUtils.sinDeg(AthleteRig.REST_ARM), DROP = -MathUtils.cosDeg(AthleteRig.REST_ARM);
    static {
        frame(REST_LEG, DOWN, new Vector3(1f, 0f, 0f), new Vector3());
        frame(REST_L, new Vector3(SIDE, DROP, 0f), new Vector3(SIDE, DROP, 0f).crs(0f, 0f, 1f).nor(), new Vector3());
        frame(REST_R, new Vector3(-SIDE, DROP, 0f), new Vector3(-SIDE, DROP, 0f).crs(0f, 0f, 1f).nor(), new Vector3());
        REST_LEG.conjugate(); REST_L.conjugate(); REST_R.conjugate();
    }

    private final Quaternion q = new Quaternion(), r = new Quaternion();
    private final Vector3 a = new Vector3(), b = new Vector3(), c = new Vector3(), d = new Vector3(), e = new Vector3();

    AthletePose() { for (int i = 0; i < PARTS; i++) turn[i] = new Quaternion(); }

    AthletePose set(AthletePose other) {
        for (int i = 0; i < PARTS; i++) turn[i].set(other.turn[i]);
        hipX = other.hipX; hipY = other.hipY; hipZ = other.hipZ;
        return this;
    }

    AthletePose blend(AthletePose other, float share) {
        if (share <= 0f) return this;
        for (int i = 0; i < PARTS; i++) mix(turn[i], other.turn[i], share);
        hipX += (other.hipX - hipX) * share; hipY += (other.hipY - hipY) * share; hipZ += (other.hipZ - hipZ) * share;
        return this;
    }

    /** Mistura só um pedaço do corpo, de {@code first} até {@code last}. */
    AthletePose blend(AthletePose other, float share, int first, int last) {
        for (int i = first; share > 0f && i <= last; i++) mix(turn[i], other.turn[i], share);
        return this;
    }

    static void mix(Quaternion into, Quaternion other, float share) {
        float sign = into.dot(other) < 0f ? -share : share, keep = 1f - share;
        into.set(into.x * keep + other.x * sign, into.y * keep + other.y * sign, into.z * keep + other.z * sign, into.w * keep + other.w * sign).nor();
    }

    /** O mesmo gesto do outro lado do corpo. */
    AthletePose mirror() {
        for (int i = 0; i < PARTS; i++) { turn[i].y = -turn[i].y; turn[i].z = -turn[i].z; }
        for (int i = 0; i < 2; i++) swap(ARM_L + i, ARM_R + i);
        for (int i = 0; i < 3; i++) swap(THIGH_L + i, THIGH_R + i);
        hipX = -hipX;
        return this;
    }

    private void swap(int one, int two) { q.set(turn[one]); turn[one].set(turn[two]); turn[two].set(q); }

    /** Gira partes seguidas do corpo em torno de um eixo dele. */
    AthletePose rotate(float x, float y, float z, float degrees, int first, int last) {
        if (degrees == 0f) return this;
        q.set(d.set(x, y, z), degrees);
        for (int i = first; i <= last; i++) turn[i].mulLeft(q);
        return this;
    }

    /** Tomba o corpo inteiro a partir dos pés. */
    AthletePose tilt(float x, float z, float degrees) {
        if (degrees == 0f) return this;
        rotate(x, 0f, z, degrees, 0, PARTS - 1);
        q.set(d.set(x, 0f, z), degrees);
        q.transform(a.set(hipX, hipY, hipZ));
        hipX = a.x; hipY = a.y; hipZ = a.z;
        return this;
    }

    // =========================================================
    // POSES ESCRITAS EM ÂNGULOS
    // =========================================================

    /** Tronco e pernas em graus: quadril para a frente, joelho dobrado e pernas abertas. O pé fica chato no chão quanto pode. */
    AthletePose stand(float lean, float hipL, float kneeL, float hipR, float kneeR, float spread, float head) {
        turn[PELVIS].set(Vector3.X, lean * .35f);
        turn[CHEST].set(Vector3.X, lean);
        turn[HEAD].set(Vector3.X, head);
        leg(1, hipL, kneeL, spread);
        leg(-1, hipR, kneeR, spread);
        hipX = hipZ = 0f;
        return ground();
    }

    AthletePose leg(int side, float hip, float knee, float spread) {
        int at = side > 0 ? THIGH_L : THIGH_R;
        q.set(Vector3.Z, side * spread);
        turn[at].set(q).mul(r.set(Vector3.X, -hip));
        turn[at + 1].set(q).mul(r.set(Vector3.X, knee - hip));
        turn[at + 2].set(Vector3.Y, side * (6f + spread * .8f)).mul(r.set(Vector3.X, Math.max(0f, knee - hip) * .35f));
        return this;
    }

    /** Braço em graus: para a frente, para fora e cotovelo dobrado. */
    AthletePose arm(int side, float swing, float out, float elbow) {
        float sa = MathUtils.sinDeg(out), ca = MathUtils.cosDeg(out);
        a.set(sa * side, -ca * MathUtils.cosDeg(swing), ca * MathUtils.sinDeg(swing));
        float bend = swing + elbow, tuck = out * (1f - Math.min(1f, elbow / 120f)), sb = MathUtils.sinDeg(tuck), cb = MathUtils.cosDeg(tuck);
        b.set(sb * side, -cb * MathUtils.cosDeg(bend), cb * MathUtils.sinDeg(bend));
        c.set(a).crs(b);
        // esticado, o cotovelo aponta para trás
        if (c.len2() < .003f) c.set(a).crs(0f, a.y > .5f ? .2f : 0f, a.y > .5f ? -1f : 1f);
        int at = side > 0 ? ARM_L : ARM_R;
        limb(at, side > 0 ? REST_L : REST_R, a, b, c.nor());
        return this;
    }

    /** Apoia no chão o ponto mais baixo das pernas: sola, joelho ou quadril. */
    AthletePose ground() {
        float low = -.13f;
        hipY = 0f;
        for (int side = 1; side >= -1; side -= 2) {
            low = Math.min(low, sole(side));
            low = Math.min(low, knee(side, a).y - .055f);
        }
        hipY = -low;
        return this;
    }

    // =========================================================
    // ONDE CADA JUNTA ESTÁ
    // =========================================================

    Vector3 chest(float x, float y, float z, Vector3 out) {
        turn[CHEST].transform(out.set(x, y - AthleteRig.WAIST_Y, z));
        turn[PELVIS].transform(e.set(0f, AthleteRig.WAIST_Y - AthleteRig.HIP_Y, 0f));
        return out.add(e).add(hipX, hipY, hipZ);
    }

    Vector3 head(float x, float y, float z, Vector3 out) {
        chest(0f, AthleteRig.NECK_Y, -.012f, out);
        return out.add(turn[HEAD].transform(e.set(x, y - AthleteRig.NECK_Y, z + .012f)));
    }

    Vector3 shoulder(int side, Vector3 out) {
        turn[side > 0 ? ARM_L : ARM_R].transform(e.set(side * SIDE, DROP, 0f));
        float raised = MathUtils.clamp(e.y * .5f + .5f, 0f, 1f);
        return chest(side * (AthleteRig.SHOULDER_X - .018f * raised), AthleteRig.SHOULDER_Y + .040f * raised * raised, 0f, out);
    }

    Vector3 elbow(int side, Vector3 out) {
        shoulder(side, out);
        return out.add(turn[side > 0 ? ARM_L : ARM_R].transform(e.set(side * SIDE, DROP, 0f)).scl(AthleteRig.UPPER_ARM));
    }

    /** Meio da mão. */
    Vector3 hand(int side, Vector3 out) {
        elbow(side, out);
        return out.add(turn[side > 0 ? FOREARM_L : FOREARM_R].transform(e.set(side * SIDE, DROP, 0f)).scl(HAND));
    }
    private static final float HAND = .335f;

    Vector3 hip(int side, Vector3 out) { return turn[PELVIS].transform(out.set(side * AthleteRig.HIP_X, 0f, 0f)).add(hipX, hipY, hipZ); }

    Vector3 knee(int side, Vector3 out) {
        hip(side, out);
        return out.add(turn[side > 0 ? THIGH_L : THIGH_R].transform(e.set(0f, -AthleteRig.THIGH, 0f)));
    }

    Vector3 ankle(int side, Vector3 out) {
        knee(side, out);
        return out.add(turn[side > 0 ? SHIN_L : SHIN_R].transform(e.set(0f, -AthleteRig.SHIN, 0f)));
    }

    /** Altura do ponto mais baixo da sola. */
    float sole(int side) {
        ankle(side, b);
        Quaternion foot = turn[side > 0 ? FOOT_L : FOOT_R];
        float heel = foot.transform(e.set(0f, -AthleteRig.ANKLE, HEEL)).y, toe = foot.transform(e.set(0f, -AthleteRig.ANKLE, TOE)).y;
        return b.y + Math.min(heel, toe);
    }

    Vector3 pad(int side, Vector3 out) {
        ankle(side, out);
        return out.add(turn[side > 0 ? FOOT_L : FOOT_R].transform(e.set(0f, -AthleteRig.ANKLE, BALL_OF_FOOT)));
    }

    // =========================================================
    // BUSCAR UM PONTO
    // =========================================================

    /** Leva a mão até o ponto, dobrando o cotovelo para onde ele já ia. */
    AthletePose reach(int side, float x, float y, float z, float share) {
        if (share <= 0f) return this;
        elbow(side, d);
        return reach(side, x, y, z, d.x, d.y, d.z, share);
    }

    /** Leva a mão até o ponto com o cotovelo virado para o outro. */
    AthletePose reach(int side, float x, float y, float z, float poleX, float poleY, float poleZ, float share) {
        if (share <= 0f) return this;
        int at = side > 0 ? ARM_L : ARM_R;
        c.set(poleX, poleY, poleZ);
        shoulder(side, a);
        solve(a, b.set(x, y, z), c, AthleteRig.UPPER_ARM, HAND);
        bones(at, side > 0 ? REST_L : REST_R, share);
        return this;
    }

    /** Leva o tornozelo até o ponto; o joelho dobra no plano em que já dobrava. */
    AthletePose step(int side, float x, float y, float z, float share) {
        if (share <= 0f) return this;
        int at = side > 0 ? THIGH_L : THIGH_R;
        knee(side, c);
        // com a perna esticada o joelho não diz para onde dobra: um pouco à frente resolve
        turn[at].transform(d.set(0f, 0f, .10f));
        c.add(d);
        hip(side, a);
        solve(a, b.set(x, y, z), c, AthleteRig.THIGH, AthleteRig.SHIN);
        bones(at, REST_LEG, share);
        return this;
    }

    private final Vector3 upper = new Vector3(), lower = new Vector3(), hinge = new Vector3(), work = new Vector3();

    /** Triângulo de dois ossos: preenche a direção de cada um. */
    private void solve(Vector3 from, Vector3 to, Vector3 pole, float one, float two) {
        work.set(to).sub(from);
        float length = MathUtils.clamp(work.len(), Math.abs(one - two) + .02f, (one + two) * .9985f);
        if (work.len2() < .0001f) work.set(0f, -1f, 0f);
        work.nor();
        float along = (one * one + length * length - two * two) / (2f * length), off = (float) Math.sqrt(Math.max(0f, one * one - along * along));
        upper.set(pole).sub(from);
        upper.mulAdd(work, -upper.dot(work));
        if (upper.len2() < .00001f) upper.set(0f, 0f, 1f).mulAdd(work, -work.z);
        upper.nor().scl(off).mulAdd(work, along).scl(1f / one);
        lower.set(work).scl(length).mulAdd(upper, -one).scl(1f / two);
        hinge.set(upper).crs(lower);
    }

    private void bones(int at, Quaternion rest, float share) {
        if (hinge.len2() < .000001f) return;
        hinge.nor();
        frame(q, upper, hinge, work);
        mix(turn[at], q.mul(rest), share);
        frame(q, lower, hinge, work);
        mix(turn[at + 1], q.mul(rest), share);
    }

    private void limb(int at, Quaternion rest, Vector3 one, Vector3 two, Vector3 axis) {
        frame(turn[at], one, axis, work);
        turn[at].mul(rest);
        d.set(two).nor();
        c.set(axis);
        frame(turn[at + 1], d, c, work);
        turn[at + 1].mul(rest);
    }

    private static void frame(Quaternion out, Vector3 along, Vector3 axis, Vector3 work) {
        work.set(along).crs(axis);
        out.setFromAxes(along.x, axis.x, work.x, along.y, axis.y, work.y, along.z, axis.z, work.z).nor();
    }
}
