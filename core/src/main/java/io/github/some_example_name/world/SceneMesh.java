package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.FloatArray;

/**
 * Monta a geometria das maquetes com formas simples. As medidas são em metros, com o chão em y = 0.
 * Cada vértice leva um material, que o shader transforma em torcida, gramado, janelas etc.
 */
final class SceneMesh {
    static final int PLAIN = 0, CROWD = 1, GRASS = 2, FACADE = 3, LIGHT = 4, WINDOWS = 5, GROUND = 6, MOVING = 7,
        CREST = 8, ROOF = 9, WATER = 10, NET = 11, FOLIAGE = 12, TURF = 13, CLOTH = 14, CITY = 15, BALL = 16, DRIVE = 17, TERRAIN = 18, BUILDING = 19;
    private static final int FLOATS = 11;

    private final FloatArray data = new FloatArray(1 << 16);
    private float originX, originY, originZ, cos = 1f, sin;
    private int material = PLAIN;
    private float param;
    private float color;
    private boolean pinned;
    private float pinU, pinV;

    /** As próximas formas usam este ponto como origem, giradas em torno do eixo vertical. */
    SceneMesh at(float x, float y, float z, float yaw) {
        originX = x; originY = y; originZ = z;
        cos = MathUtils.cosDeg(yaw); sin = MathUtils.sinDeg(yaw);
        return this;
    }

    SceneMesh home() { return at(0f, 0f, 0f, 0f); }

    SceneMesh paint(Color color) { return paint(color, PLAIN, 0f); }

    SceneMesh paint(Color color, int material, float param) {
        this.color = color.toFloatBits();
        this.material = material;
        this.param = param;
        return this;
    }

    /** Quem se move guarda na textura a fase e o trajeto: até {@link #loose()} todos os vértices levam o mesmo par. */
    SceneMesh pin(float u, float v) { pinned = true; pinU = u; pinV = v; return this; }
    SceneMesh loose() { pinned = false; return this; }

    /** Quatro cantos em volta; (u0,v0) no primeiro e (u1,v1) no terceiro. */
    SceneMesh quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                   float dx, float dy, float dz, float u0, float v0, float u1, float v1) {
        float nx = (by - ay) * (dz - az) - (bz - az) * (dy - ay);
        float ny = (bz - az) * (dx - ax) - (bx - ax) * (dz - az);
        float nz = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax);
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-6f) { // dois primeiros cantos coincidem: usa a outra diagonal
            nx = (cy - by) * (dz - bz) - (cz - bz) * (dy - by);
            ny = (cz - bz) * (dx - bx) - (cx - bx) * (dz - bz);
            nz = (cx - bx) * (dy - by) - (cy - by) * (dx - bx);
            length = Math.max(1e-6f, (float) Math.sqrt(nx * nx + ny * ny + nz * nz));
        }
        nx /= length; ny /= length; nz /= length;
        vertex(ax, ay, az, nx, ny, nz, u0, v0);
        vertex(bx, by, bz, nx, ny, nz, u1, v0);
        vertex(cx, cy, cz, nx, ny, nz, u1, v1);
        vertex(ax, ay, az, nx, ny, nz, u0, v0);
        vertex(cx, cy, cz, nx, ny, nz, u1, v1);
        vertex(dx, dy, dz, nx, ny, nz, u0, v1);
        return this;
    }

    void vertex(float x, float y, float z, float nx, float ny, float nz, float u, float v) {
        data.add(originX + x * cos + z * sin, originY + y, originZ - x * sin + z * cos);
        data.add(nx * cos + nz * sin, ny, -nx * sin + nz * cos, color);
        data.add(pinned ? pinU : u, pinned ? pinV : v, material);
        data.add(param);
    }

    /** Árvore fotografada com o pé em (x, y, z); o shader a vira para quem olha. */
    void sprout(float x, float y, float z, float side, float center, float turn, int row, Color tint) {
        home().paint(tint, FOLIAGE, 10f + row);
        vertex(x, y, z, side, center, turn, -1f, -1f);
        vertex(x, y, z, side, center, turn, 1f, -1f);
        vertex(x, y, z, side, center, turn, 1f, 1f);
        vertex(x, y, z, side, center, turn, -1f, -1f);
        vertex(x, y, z, side, center, turn, 1f, 1f);
        vertex(x, y, z, side, center, turn, -1f, 1f);
    }

    /** Chão plano com o centro em (x, z). */
    SceneMesh plate(float x, float y, float z, float w, float d) {
        float a = w / 2f, b = d / 2f;
        return quad(x - a, y, z + b, x + a, y, z + b, x + a, y, z - b, x - a, y, z - b, -1f, -1f, 1f, 1f);
    }

    /** Caixa apoiada em y, com o centro da base em (x, z). A textura é medida em metros. */
    SceneMesh box(float x, float y, float z, float w, float h, float d) {
        float x0 = x - w / 2f, x1 = x + w / 2f, z0 = z - d / 2f, z1 = z + d / 2f, top = y + h;
        quad(x0, y, z1, x1, y, z1, x1, top, z1, x0, top, z1, 0f, 0f, w, h);
        quad(x1, y, z0, x0, y, z0, x0, top, z0, x1, top, z0, 0f, 0f, w, h);
        quad(x1, y, z1, x1, y, z0, x1, top, z0, x1, top, z1, 0f, 0f, d, h);
        quad(x0, y, z0, x0, y, z1, x0, top, z1, x0, top, z0, 0f, 0f, d, h);
        quad(x0, top, z1, x1, top, z1, x1, top, z0, x0, top, z0, 0f, 0f, 0f, 0f);
        return quad(x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1, 0f, 0f, 0f, 0f);
    }

    /** Barra reta entre dois pontos quaisquer. */
    SceneMesh beam(float ax, float ay, float az, float bx, float by, float bz, float thickness) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, flat = (float) Math.sqrt(dx * dx + dz * dz);
        float half = thickness / 2f, sx = flat < 1e-4f ? half : -dz / flat * half, sz = flat < 1e-4f ? 0f : dx / flat * half;
        float length = Math.max(1e-4f, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        // perpendicular à barra e ao lado
        float ux = (dy * sz - dz * 0f) / length, uy = (dz * sx - dx * sz) / length, uz = (dx * 0f - dy * sx) / length;
        side(ax, ay, az, bx, by, bz, sx + ux, uy, sz + uz, -sx + ux, uy, -sz + uz);
        side(ax, ay, az, bx, by, bz, -sx + ux, uy, -sz + uz, -sx - ux, -uy, -sz - uz);
        side(ax, ay, az, bx, by, bz, -sx - ux, -uy, -sz - uz, sx - ux, -uy, sz - uz);
        return side(ax, ay, az, bx, by, bz, sx - ux, -uy, sz - uz, sx + ux, uy, sz + uz);
    }

    private SceneMesh side(float ax, float ay, float az, float bx, float by, float bz,
                           float px, float py, float pz, float qx, float qy, float qz) {
        return quad(ax + px, ay + py, az + pz, bx + px, by + py, bz + pz, bx + qx, by + qy, bz + qz,
            ax + qx, ay + qy, az + qz, 0f, 0f, 1f, 1f);
    }

    /** Tronco de cone: cilindro com raios iguais, cone com o de cima zerado. */
    SceneMesh cone(float x, float y, float z, float bottom, float top, float height, int sides) {
        for (int i = 0; i < sides; i++) {
            float a = MathUtils.PI2 * i / sides, b = MathUtils.PI2 * (i + 1) / sides;
            float ca = MathUtils.cos(a), sa = MathUtils.sin(a), cb = MathUtils.cos(b), sb = MathUtils.sin(b);
            float arc = MathUtils.PI2 * Math.max(bottom, top) / sides;
            quad(x + cb * bottom, y, z + sb * bottom, x + ca * bottom, y, z + sa * bottom,
                x + ca * top, y + height, z + sa * top, x + cb * top, y + height, z + sb * top,
                (i + 1) * arc, 0f, i * arc, height);
            if (top > 0f) quad(x, y + height, z, x + cb * top, y + height, z + sb * top, x + ca * top, y + height, z + sa * top,
                x, y + height, z, 0f, 0f, 0f, 0f);
        }
        return this;
    }

    SceneMesh disc(float x, float y, float z, float radius, int sides) { return cone(x, y - .02f, z, radius, radius, .02f, sides); }

    SceneMesh sphere(float x, float y, float z, float radius, int sides) {
        int rings = Math.max(3, sides / 2);
        for (int i = 0; i < rings; i++) {
            float a = -MathUtils.HALF_PI + MathUtils.PI * i / rings, b = -MathUtils.HALF_PI + MathUtils.PI * (i + 1) / rings;
            float y0 = MathUtils.sin(a) * radius, y1 = MathUtils.sin(b) * radius;
            float r0 = i == 0 ? 0f : MathUtils.cos(a) * radius, r1 = i == rings - 1 ? 0f : MathUtils.cos(b) * radius;
            for (int s = 0; s < sides; s++) {
                float p = MathUtils.PI2 * s / sides, q = MathUtils.PI2 * (s + 1) / sides;
                quad(x + MathUtils.cos(q) * r0, y + y0, z + MathUtils.sin(q) * r0, x + MathUtils.cos(p) * r0, y + y0, z + MathUtils.sin(p) * r0,
                    x + MathUtils.cos(p) * r1, y + y1, z + MathUtils.sin(p) * r1, x + MathUtils.cos(q) * r1, y + y1, z + MathUtils.sin(q) * r1,
                    0f, 0f, 1f, 1f);
            }
        }
        return this;
    }

    boolean isEmpty() { return data.size == 0; }

    int vertices() { return data.size / FLOATS; }

    void clear() { data.clear(); }

    Mesh build() { return build(true, vertices()); }

    /** Malha refeita a cada quadro, com espaço para até {@code capacity} vértices. */
    Mesh buildMoving(int capacity) { return build(false, capacity); }

    void upload(Mesh mesh) { mesh.setVertices(data.items, 0, Math.min(data.size, mesh.getMaxVertices() * FLOATS)); }

    private Mesh build(boolean fixed, int capacity) {
        Mesh mesh = new Mesh(fixed, capacity, 0,
            new VertexAttribute(Usage.Position, 3, "a_position"),
            new VertexAttribute(Usage.Normal, 3, "a_normal"),
            new VertexAttribute(Usage.ColorPacked, 4, "a_color"),
            new VertexAttribute(Usage.TextureCoordinates, 2, "a_uv"),
            new VertexAttribute(Usage.Generic, 2, "a_data"));
        upload(mesh);
        return mesh;
    }
}
