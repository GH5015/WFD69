package io.github.some_example_name.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Array;

/** Uma maquete pronta: o que existe, o que está em projeto e os pontos em que se pode clicar. */
public abstract class Scene {
    /** Ponto clicável, com o rótulo que flutua sobre ele. */
    public static final class Hotspot {
        public final String id;
        final String title;
        final Vector3 anchor;
        final Array<BoundingBox> areas = new Array<>();

        Hotspot(String id, String title, float x, float y, float z) {
            this.id = id;
            this.title = title;
            anchor = new Vector3(x, y, z);
        }

        Hotspot area(float x0, float y0, float z0, float x1, float y1, float z1) {
            areas.add(new BoundingBox(new Vector3(Math.min(x0, x1), y0, Math.min(z0, z1)), new Vector3(Math.max(x0, x1), y1, Math.max(z0, z1))));
            return this;
        }
    }

    final SceneMesh solid = new SceneMesh();
    final SceneMesh ghost = new SceneMesh();
    final Array<Vector3> lamps = new Array<>();
    /** Onde a torcida organizada segura as bandeiras. */
    final Array<Vector3> poles = new Array<>();
    final Array<Hotspot> hotspots = new Array<>();
    /** Raio da base, alcance dos refletores e enquadramento inicial. */
    float radius = 150f, flood = 90f, homeDistance = 380f, homeYaw = 28f, homePitch = 33f, nearest = 45f;
    final Vector3 homeTarget = new Vector3();
    /** Altura do que existe no ponto: a câmera não atravessa. */
    float heightAt(float x, float z) { return 0f; }
    /** Visão de dentro, em distância e inclinação; zero quando não há. */
    float insideDistance, insidePitch;

    Hotspot hotspot(String id) {
        for (Hotspot hotspot : hotspots) if (hotspot.id.equals(id)) return hotspot;
        return null;
    }

    public int getVertexCount() { return solid.vertices() + ghost.vertices(); }
    public boolean hasProject() { return !ghost.isEmpty(); }
}
