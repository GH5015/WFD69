package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/** Desenha um atleta articulado a partir dos ângulos calculados em {@link PitchCast}. */
final class AthleteMesh {
    private static final float THIGH = .43f, SHIN = .42f, ANKLE = .075f, UPPER_ARM = .29f, FOREARM = .27f, SPINE = .52f;
    /** Algarismos em grade de 3 x 5, de cima para baixo. */
    private static final int[] DIGITS = {0x7B6F, 0x2C97, 0x73E7, 0x73CF, 0x5BC9, 0x79CF, 0x79EF, 0x7249, 0x7BEF, 0x7BCF};
    private static final Color BOOT = Color.valueOf("17181B");

    private final SceneMesh mesh;
    // corpo: giro em torno dos quadris (deitar e tombar) e depois a direção em pé
    private float baseX, baseY, baseZ, pivot, sinYaw, cosYaw, sinRoll, cosRoll, sinPitch, cosPitch;
    private final float[] point = new float[3], normal = new float[3];
    private int sides = 8;
    /** Pedaços emendados do tronco não têm tampa: ela apareceria como um risco na camisa. */
    private boolean capped = true;

    AthleteMesh(SceneMesh mesh) { this.mesh = mesh; }

    void draw(PitchCast.Figure who, float eyeX, float eyeZ) {
        float[] pose = who.pose;
        float dx = who.x - eyeX, dz = who.z - eyeZ, far = dx * dx + dz * dz;
        sides = far < 12f * 12f ? 10 : far < 30f * 30f ? 7 : 5;
        boolean detailed = far < 60f * 60f;
        float size = who.height;

        // o pé mais baixo define a altura do quadril: ninguém flutua nem afunda
        float left = legReach(pose[PitchCast.HIP_L], pose[PitchCast.KNEE_L], pose[PitchCast.SPREAD]);
        float right = legReach(pose[PitchCast.HIP_R], pose[PitchCast.KNEE_R], pose[PitchCast.SPREAD]);
        float hips = Math.max(left, right) + ANKLE;
        float down = Math.abs(MathUtils.sinDeg(pose[PitchCast.PITCH])), over = Math.abs(MathUtils.sinDeg(pose[PitchCast.ROLL]));
        pivot = hips * size;
        baseX = who.x; baseZ = who.z;
        baseY = PitchCast.GROUND + who.lift + pose[PitchCast.RISE] + MathUtils.lerp(pivot, .17f, Math.max(down, over));
        sinYaw = MathUtils.sinDeg(who.yaw); cosYaw = MathUtils.cosDeg(who.yaw);
        sinRoll = MathUtils.sinDeg(pose[PitchCast.ROLL]); cosRoll = MathUtils.cosDeg(pose[PitchCast.ROLL]);
        sinPitch = MathUtils.sinDeg(pose[PitchCast.PITCH]); cosPitch = MathUtils.cosDeg(pose[PitchCast.PITCH]);

        PitchCast.Kit kit = who.kit;
        leg(1, pose[PitchCast.HIP_L], pose[PitchCast.KNEE_L], pose[PitchCast.SPREAD], size, kit, who.skin);
        leg(-1, pose[PitchCast.HIP_R], pose[PitchCast.KNEE_R], pose[PitchCast.SPREAD], size, kit, who.skin);

        float lean = pose[PitchCast.LEAN], sin = MathUtils.sinDeg(lean), cos = MathUtils.cosDeg(lean);
        // calção e tronco
        paint(kit.shorts);
        tube(0f, -.10f * size, 0f, .150f * size, .115f * size, 0f, .02f * size, 0f, .152f * size, .114f * size);
        paint(kit.shirt);
        capped = false;
        float waist = .20f * size, chest = .42f * size, top = SPINE * size;
        tube(0f, -.045f * size, 0f, .170f * size, .130f * size, 0f, waist * cos, waist * sin, .150f * size, .108f * size);
        tube(0f, waist * cos, waist * sin, .150f * size, .108f * size, 0f, chest * cos, chest * sin, .192f * size, .122f * size);
        tube(0f, chest * cos, chest * sin, .192f * size, .122f * size, 0f, top * cos, top * sin, .095f * size, .072f * size);
        capped = true;
        if (detailed) {
            paint(kit.trim);
            float collar = top + .012f * size;
            tube(0f, (top - .012f) * cos, (top - .012f) * sin, .088f * size, .074f * size, 0f, collar * cos, collar * sin, .066f * size, .064f * size);
            number(who.number, kit.number, size, sin, cos);
        }

        // cabeça
        float look = lean * .35f + pose[PitchCast.HEAD], hs = MathUtils.sinDeg(look), hc = MathUtils.cosDeg(look);
        float neckY = top * cos, neckZ = top * sin, headY = neckY + .185f * size * hc, headZ = neckZ + .185f * size * hs + .012f;
        paint(who.skin);
        tube(0f, neckY - .02f, neckZ, .052f * size, .052f * size, 0f, headY - .05f, headZ - .01f, .050f * size, .052f * size);
        head(headY, headZ, .102f * size, hs, hc, who, detailed);

        arm(1, pose[PitchCast.ARM_L], pose[PitchCast.OUT_L], pose[PitchCast.ELBOW_L], size, chest, sin, cos, kit, who.skin);
        arm(-1, pose[PitchCast.ARM_R], pose[PitchCast.OUT_R], pose[PitchCast.ELBOW_R], size, chest, sin, cos, kit, who.skin);
        if (who.card != null) card(who.card, size, chest, sin, cos, pose);
    }

    private static float legReach(float hip, float knee, float spread) {
        return (THIGH * MathUtils.cosDeg(hip) + SHIN * MathUtils.cosDeg(hip - knee)) * MathUtils.cosDeg(spread);
    }

    private void leg(int side, float hip, float knee, float spread, float size, PitchCast.Kit kit, Color skin) {
        float out = MathUtils.sinDeg(spread) * side, up = MathUtils.cosDeg(spread);
        float x = side * .088f * size, y = -.03f * size, z = 0f;
        float a = MathUtils.cosDeg(hip), b = MathUtils.sinDeg(hip), c = MathUtils.cosDeg(hip - knee), d = MathUtils.sinDeg(hip - knee);
        float kx = x + out * THIGH * a * size, ky = y - THIGH * a * up * size, kz = z + THIGH * b * size;
        float ax = kx + out * SHIN * c * size, ay = ky - SHIN * c * up * size, az = kz + SHIN * d * size;
        paint(kit.shorts);
        float cut = .56f;
        tube(x, y + .02f, z, .094f * size, .104f * size, mix(x, kx, cut), mix(y, ky, cut), mix(z, kz, cut), .094f * size, .098f * size);
        paint(skin);
        tube(mix(x, kx, cut - .08f), mix(y, ky, cut - .08f), mix(z, kz, cut - .08f), .074f * size, .078f * size, kx, ky, kz, .054f * size, .057f * size);
        tube(kx, ky, kz, .055f * size, .058f * size, mix(kx, ax, .20f), mix(ky, ay, .20f), mix(kz, az, .20f), .055f * size, .060f * size);
        joint(kx, ky, kz, .060f * size);
        paint(kit.socks);
        tube(mix(kx, ax, .16f), mix(ky, ay, .16f), mix(kz, az, .16f), .059f * size, .064f * size,
            mix(kx, ax, .45f), mix(ky, ay, .45f), mix(kz, az, .45f), .057f * size, .063f * size);
        tube(mix(kx, ax, .45f), mix(ky, ay, .45f), mix(kz, az, .45f), .057f * size, .063f * size, ax, ay, az, .038f * size, .042f * size);
        // chuteira: acompanha a perna, com a ponta voltada para a frente
        paint(BOOT);
        float toe = hip - knee * .55f, ts = MathUtils.sinDeg(toe), tc = MathUtils.cosDeg(toe);
        float heel = -.060f * size, tip = .185f * size;
        tube(ax, ay - .035f * size * tc + heel * ts, az + heel * tc, .038f * size, .040f * size,
            ax + side * .012f, ay - .046f * size * tc + tip * ts, az + tip * tc, .036f * size, .022f * size);
    }

    private void arm(int side, float swing, float out, float elbow, float size, float chest, float sin, float cos, PitchCast.Kit kit, Color skin) {
        float x = side * .178f * size, y = (chest + .035f * size) * cos, z = (chest + .035f * size) * sin;
        float o = MathUtils.sinDeg(out) * side, u = MathUtils.cosDeg(out);
        float ex = x + o * UPPER_ARM * size, ey = y - u * MathUtils.cosDeg(swing) * UPPER_ARM * size, ez = z + u * MathUtils.sinDeg(swing) * UPPER_ARM * size;
        // o antebraço dobra para a frente e fecha um pouco para dentro
        float bend = swing + elbow, tuck = out * (1f - Math.min(1f, elbow / 120f)), o2 = MathUtils.sinDeg(tuck) * side, u2 = MathUtils.cosDeg(tuck);
        float hx = ex + o2 * FOREARM * size, hy = ey - u2 * MathUtils.cosDeg(bend) * FOREARM * size, hz = ez + u2 * MathUtils.sinDeg(bend) * FOREARM * size;
        paint(kit.shirt);
        tube(x - side * .03f * size, y + .012f, z, .066f * size, .070f * size, mix(x, ex, .62f), mix(y, ey, .62f), mix(z, ez, .62f), .060f * size, .060f * size);
        paint(kit.trim);
        tube(mix(x, ex, .60f), mix(y, ey, .60f), mix(z, ez, .60f), .062f * size, .062f * size,
            mix(x, ex, .70f), mix(y, ey, .70f), mix(z, ez, .70f), .061f * size, .061f * size);
        paint(kit.gloves != null ? kit.shirt : skin);
        tube(mix(x, ex, .62f), mix(y, ey, .62f), mix(z, ez, .62f), .046f * size, .046f * size, ex, ey, ez, .040f * size, .040f * size);
        tube(ex, ey, ez, .041f * size, .041f * size, hx, hy, hz, .029f * size, .031f * size);
        joint(ex, ey, ez, .043f * size);
        paint(kit.gloves != null ? kit.gloves : skin);
        float grip = kit.gloves != null ? .056f : .040f, reach = .30f;
        tube(hx, hy, hz, .030f * size, .032f * size, hx + (hx - ex) * reach, hy + (hy - ey) * reach, hz + (hz - ez) * reach, grip * size, .022f * size);
    }

    private void head(float y, float z, float r, float hs, float hc, PitchCast.Figure who, boolean detailed) {
        int rings = detailed ? 7 : 4, around = detailed ? Math.max(8, sides) : 6;
        for (int i = 0; i < rings; i++) {
            float a = -MathUtils.HALF_PI + MathUtils.PI * i / rings, b = -MathUtils.HALF_PI + MathUtils.PI * (i + 1) / rings;
            for (int s = 0; s < around; s++) {
                float p = MathUtils.PI2 * s / around, q = MathUtils.PI2 * (s + 1) / around, middle = (p + q) * .5f, level = (a + b) * .5f;
                // frente do rosto fica em +z; o cabelo cobre o alto e a nuca
                float forward = MathUtils.sin(middle) * MathUtils.cos(level), high = MathUtils.sin(level);
                boolean hair = who.hairStyle != 0 && (high > .42f || forward < .10f && high > (who.hairStyle == 2 ? -.62f : -.22f));
                float swell = hair ? who.hairStyle == 3 ? 1.24f : who.hairStyle == 2 ? 1.12f : 1.05f : 1f;
                paint(hair ? who.hair : who.skin);
                headVertex(y, z, r * swell, a, p, hs, hc);
                headVertex(y, z, r * swell, a, q, hs, hc);
                headVertex(y, z, r * swell, b, q, hs, hc);
                headVertex(y, z, r * swell, a, p, hs, hc);
                headVertex(y, z, r * swell, b, q, hs, hc);
                headVertex(y, z, r * swell, b, p, hs, hc);
            }
        }
        if (sides < 10) return;
        paint(who.skin);
        tube(0f, y - r * .10f, z + r * .92f, r * .15f, r * .10f, 0f, y - r * .30f, z + r * 1.16f, r * .17f, r * .10f);
        paint(BOOT);
        for (int side = -1; side <= 1; side += 2)
            tube(side * r * .34f, y + r * .16f, z + r * .84f, r * .10f, r * .07f, side * r * .34f, y + r * .05f, z + r * .93f, r * .10f, r * .05f);
    }

    private void headVertex(float y, float z, float r, float level, float around, float hs, float hc) {
        float flat = MathUtils.cos(level), nx = MathUtils.cos(around) * flat * .86f, ny = MathUtils.sin(level) * 1.20f, nz = MathUtils.sin(around) * flat;
        float py = ny * hc - nz * hs, pz = ny * hs + nz * hc;
        emit(nx * r, y + py * r, z + pz * r, nx, py, pz);
    }

    private void number(int value, Color color, float size, float sin, float cos) {
        if (value <= 0 || value > 99) return;
        paint(color);
        boolean two = value >= 10;
        float cell = (two ? .032f : .036f) * size, height = .046f * size, gap = .022f * size;
        float width = two ? cell * 6f + gap : cell * 3f;
        // quem vê as costas tem a direita do atleta à sua direita: o texto anda para -x
        float start = width / 2f;
        if (two) { digit(value / 10, start, cell, height, size, sin, cos); start -= cell * 3f + gap; }
        digit(value % 10, start, cell, height, size, sin, cos);
    }

    private void digit(int digit, float start, float cell, float height, float size, float sin, float cos) {
        int bits = DIGITS[digit];
        for (int row = 0; row < 5; row++) for (int column = 0; column < 3; column++) {
            if ((bits >> (14 - row * 3 - column) & 1) == 0) continue;
            float x0 = start - column * cell, x1 = x0 - cell, y0 = .405f * size - row * height, y1 = y0 - height;
            back(x0, y0, size, sin, cos); back(x1, y0, size, sin, cos); back(x1, y1, size, sin, cos);
            back(x0, y0, size, sin, cos); back(x1, y1, size, sin, cos); back(x0, y1, size, sin, cos);
        }
    }

    /** Ponto sobre as costas da camisa, acompanhando a curva do tronco. */
    private void back(float x, float along, float size, float sin, float cos) {
        float share = MathUtils.clamp((along / size - .20f) / .22f, 0f, 1f);
        float wide = MathUtils.lerp(.150f, .192f, share) * size, deep = MathUtils.lerp(.108f, .122f, share) * size;
        float z = -deep * (float) Math.sqrt(Math.max(.05f, 1f - x * x / (wide * wide))) - .007f;
        emit(x, along * cos - z * sin, along * sin + z * cos, x * .8f, sin, -cos);
    }

    private void card(Color color, float size, float chest, float sin, float cos, float[] pose) {
        paint(color);
        float swing = pose[PitchCast.ARM_R] + pose[PitchCast.ELBOW_R], out = pose[PitchCast.OUT_R];
        float reach = (UPPER_ARM + FOREARM + .16f) * size;
        float x = -.178f * size - MathUtils.sinDeg(out) * reach, y = chest * cos - MathUtils.cosDeg(out) * MathUtils.cosDeg(swing) * reach;
        float z = chest * sin + MathUtils.cosDeg(out) * MathUtils.sinDeg(swing) * reach;
        float w = .062f, h = .175f;
        for (int face = -1; face <= 1; face += 2) {
            float at = z + face * .006f;
            emit(x - w, y, at, 0f, .2f, face); emit(x + w, y, at, 0f, .2f, face); emit(x + w, y + h, at, 0f, .2f, face);
            emit(x - w, y, at, 0f, .2f, face); emit(x + w, y + h, at, 0f, .2f, face); emit(x - w, y + h, at, 0f, .2f, face);
        }
    }

    // ---------------------------------------------------------------- formas

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
    private void paint(Color color) { mesh.home().paint(color, SceneMesh.CLOTH, 0f); }

    /** Tronco de cone de seção oval entre dois pontos, com as normais suavizadas. */
    private void tube(float ax, float ay, float az, float aw, float ad, float bx, float by, float bz, float bw, float bd) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, length = Math.max(1e-4f, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        dx /= length; dy /= length; dz /= length;
        // largura no eixo lateral do corpo, profundidade no que sobra
        float ux = 1f - dx * dx, uy = -dx * dy, uz = -dx * dz, un = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (un < .05f) { ux = 0f; uy = 1f - dy * dy; uz = -dy * dz; ux = -dy * dx; un = Math.max(1e-4f, (float) Math.sqrt(ux * ux + uy * uy + uz * uz)); }
        ux /= un; uy /= un; uz /= un;
        float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        for (int i = 0; i < sides; i++) {
            float p = MathUtils.PI2 * i / sides, q = MathUtils.PI2 * (i + 1) / sides;
            float cp = MathUtils.cos(p), sp = MathUtils.sin(p), cq = MathUtils.cos(q), sq = MathUtils.sin(q);
            ring(ax, ay, az, aw, ad, cp, sp, ux, uy, uz, vx, vy, vz);
            ring(ax, ay, az, aw, ad, cq, sq, ux, uy, uz, vx, vy, vz);
            ring(bx, by, bz, bw, bd, cq, sq, ux, uy, uz, vx, vy, vz);
            ring(ax, ay, az, aw, ad, cp, sp, ux, uy, uz, vx, vy, vz);
            ring(bx, by, bz, bw, bd, cq, sq, ux, uy, uz, vx, vy, vz);
            ring(bx, by, bz, bw, bd, cp, sp, ux, uy, uz, vx, vy, vz);
        }
        cap(ax, ay, az, aw, ad, ux, uy, uz, vx, vy, vz, -dx, -dy, -dz);
        cap(bx, by, bz, bw, bd, ux, uy, uz, vx, vy, vz, dx, dy, dz);
    }

    /** Bolinha que fecha o joelho e o cotovelo dobrados, só para quem está perto. */
    private void joint(float x, float y, float z, float r) {
        if (sides < 10) return;
        for (int i = 0; i < 5; i++) for (int s = 0; s < 8; s++) {
            dot(x, y, z, r, i, s); dot(x, y, z, r, i, s + 1); dot(x, y, z, r, i + 1, s + 1);
            dot(x, y, z, r, i, s); dot(x, y, z, r, i + 1, s + 1); dot(x, y, z, r, i + 1, s);
        }
    }

    private void dot(float x, float y, float z, float r, int ring, int step) {
        float a = -MathUtils.HALF_PI + MathUtils.PI * ring / 5f, p = MathUtils.PI2 * step / 8f;
        float nx = MathUtils.cos(p) * MathUtils.cos(a), ny = MathUtils.sin(a), nz = MathUtils.sin(p) * MathUtils.cos(a);
        emit(x + nx * r, y + ny * r, z + nz * r, nx, ny, nz);
    }

    private void ring(float x, float y, float z, float w, float d, float c, float s, float ux, float uy, float uz, float vx, float vy, float vz) {
        float nx = ux * c + vx * s, ny = uy * c + vy * s, nz = uz * c + vz * s;
        emit(x + ux * c * w + vx * s * d, y + uy * c * w + vy * s * d, z + uz * c * w + vz * s * d, nx, ny, nz);
    }

    private void cap(float x, float y, float z, float w, float d, float ux, float uy, float uz, float vx, float vy, float vz, float nx, float ny, float nz) {
        if (sides < 10 || !capped) return;
        for (int i = 0; i < sides; i++) {
            float p = MathUtils.PI2 * i / sides, q = MathUtils.PI2 * (i + 1) / sides;
            float cp = MathUtils.cos(p), sp = MathUtils.sin(p), cq = MathUtils.cos(q), sq = MathUtils.sin(q);
            emit(x, y, z, nx, ny, nz);
            emit(x + ux * cp * w + vx * sp * d, y + uy * cp * w + vy * sp * d, z + uz * cp * w + vz * sp * d, nx, ny, nz);
            emit(x + ux * cq * w + vx * sq * d, y + uy * cq * w + vy * sq * d, z + uz * cq * w + vz * sq * d, nx, ny, nz);
        }
    }

    /** Do corpo para o campo: tomba, deita, vira e coloca no lugar. */
    private void emit(float x, float y, float z, float nx, float ny, float nz) {
        turn(x, y, z, point);
        turn(nx, ny, nz, normal);
        mesh.vertex(baseX + point[0], baseY + point[1], baseZ + point[2], normal[0], normal[1], normal[2], 0f, 0f);
    }

    private void turn(float x, float y, float z, float[] out) {
        float rx = x * cosRoll + y * sinRoll, ry = -x * sinRoll + y * cosRoll;
        float py = ry * cosPitch - z * sinPitch, pz = ry * sinPitch + z * cosPitch;
        out[0] = rx * cosYaw + pz * sinYaw;
        out[1] = py;
        out[2] = -rx * sinYaw + pz * cosYaw;
    }
}
