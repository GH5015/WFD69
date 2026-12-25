package io.github.some_example_name.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectMap;
import io.github.some_example_name.utils.ClubUniformAssets;

/** Os atletas na placa de vídeo: um corpo só em três níveis de detalhe, vestido e posado por jogador. */
final class AthleteCrew implements Disposable {
    /** Um atleta pronto para desenhar neste quadro. */
    private static final class Cast {
        final AthleteRig rig = new AthleteRig();
        PitchCast.Figure who;
        float distance;
        boolean seen;
    }

    private final ShaderProgram body, shadow, flat;
    private final Mesh[] meshes;
    private final AthleteModel.Level[] levels;
    private final Array<Cast> pool = new Array<>();
    private final ObjectMap<String, Texture> prints = new ObjectMap<>();
    private final Texture digits;
    private int count;
    private final Vector3 hand = new Vector3(), up = new Vector3(), front = new Vector3(), aside = new Vector3();

    AthleteCrew(Texture digits) {
        this.digits = digits;
        body = SceneCanvas.compile(SceneShaders.BODY_VERTEX, SceneShaders.BODY_FRAGMENT);
        shadow = SceneCanvas.compile(SceneShaders.BODY_SHADOW_VERTEX, SceneShaders.SHADOW_FRAGMENT);
        flat = SceneCanvas.compile(SceneShaders.BODY_CAST_VERTEX, SceneShaders.CAST_FRAGMENT);
        levels = AthleteModel.levels();
        meshes = new Mesh[levels.length];
        for (int i = 0; i < meshes.length; i++) {
            AthleteModel.Level level = levels[i];
            meshes[i] = new Mesh(true, level.vertices.length / AthleteModel.FLOATS, level.indices.length,
                new VertexAttribute(Usage.Position, 3, "a_position"), new VertexAttribute(Usage.Normal, 3, "a_normal"),
                new VertexAttribute(Usage.Generic, 3, "a_bones"), new VertexAttribute(Usage.Generic, 1, "a_region"));
            meshes[i].setVertices(level.vertices);
            meshes[i].setIndices(level.indices);
        }
    }

    void clear() { count = 0; }
    int size() { return count; }

    /** @param seen falso para quem está fora do quadro e só empresta a sombra */
    void add(PitchCast.Figure who, float distance, boolean seen) {
        if (count == pool.size) pool.add(new Cast());
        Cast one = pool.get(count++);
        one.who = who;
        one.distance = distance;
        one.seen = seen;
        one.rig.pose(who);
    }

    /** Cartão do árbitro: fica preso à mão, onde quer que ela esteja. */
    void cards(SceneMesh mesh) {
        for (int i = 0; i < count; i++) {
            Cast one = pool.get(i);
            if (one.who.card == null) continue;
            int bone = AthleteRig.ARM_RIGHT + 3;
            one.rig.place(bone, -(AthleteRig.SHOULDER_X + .455f), AthleteRig.SHOULDER_Y - .455f, .030f, hand);
            one.rig.aim(bone, -.7071f, -.7071f, 0f, up);
            one.rig.aim(AthleteRig.PELVIS, 0f, 0f, 1f, front);
            aside.set(up).crs(front).nor().scl(.040f);
            up.scl(.115f);
            mesh.home().paint(one.who.card, SceneMesh.CLOTH, 0f);
            mesh.quad(hand.x - aside.x, hand.y - aside.y, hand.z - aside.z, hand.x + aside.x, hand.y + aside.y, hand.z + aside.z,
                hand.x + aside.x + up.x, hand.y + aside.y + up.y, hand.z + aside.z + up.z, hand.x - aside.x + up.x, hand.y - aside.y + up.y, hand.z - aside.z + up.z, 0f, 0f, 1f, 1f);
        }
    }

    /** Sombra achatada no gramado, por refletor. */
    void cast(Vector3 lamp, float x, float z, float reach) {
        flat.bind();
        flat.setUniformf("u_castArea", x, z, 1f / reach, 0f);
        flat.setUniformf("u_lamp", lamp);
        for (int i = 0; i < count; i++) draw(flat, pool.get(i), pool.get(i).distance < 7f ? 1 : 2);
    }

    /** Profundidade vista pelo foco principal, para os corpos fazerem sombra em si mesmos. */
    void shadow(Matrix4 light, float reach) {
        shadow.bind();
        shadow.setUniformMatrix("u_view", light);
        for (int i = 0; i < count; i++) if (pool.get(i).distance < reach) draw(shadow, pool.get(i), pool.get(i).distance < 9f ? 1 : 2);
    }

    void draw(SceneCanvas canvas, boolean mirrored) {
        canvas.texture(digits, SceneCanvas.DIGITS);
        canvas.use(body);
        SceneCanvas.unit(body, "u_digits", SceneCanvas.DIGITS);
        SceneCanvas.unit(body, "u_kitArt", SceneCanvas.KIT);
        for (int i = 0; i < count; i++) {
            Cast one = pool.get(i);
            if (!one.seen) continue;
            Texture print = print(one.who.kit.print);
            canvas.texture(print, SceneCanvas.KIT);
            dress(one.who, print != null);
            draw(body, one, mirrored ? 2 : one.distance < 6.5f ? 0 : one.distance < 18f ? 1 : 2);
        }
    }

    private void dress(PitchCast.Figure who, boolean printed) {
        PitchCast.Kit kit = who.kit;
        color("u_skin", who.skin); color("u_hair", who.hair);
        color("u_kitShirt", kit.shirt); color("u_kitTrim", kit.trim); color("u_shorts", kit.shorts); color("u_socks", kit.socks);
        color("u_number", kit.number); color("u_glove", kit.gloves == null ? kit.shirt : kit.gloves);
        SceneCanvas.set(body, "u_printed", printed ? 1f : 0f);
        SceneCanvas.set(body, "u_shirtNumber", who.number > 0 && who.number < 100 ? who.number : 0f);
        float beard = trait(who, 5), scalp = who.hairStyle == 0 ? .30f : who.hairStyle == 3 ? 2f : 1f;
        SceneCanvas.set(body, "u_face", beard < .35f ? .18f : beard < .8f ? .50f : .95f, scalp, trait(who, 6) * 20f, trait(who, 7) * .8f);
    }

    /** Traço físico fixo de cada um, de 0 a 1. */
    private static float trait(PitchCast.Figure who, int which) { return SceneParts.random(who.look * 13 + which * 101 + 7); }

    private void color(String name, Color color) { SceneCanvas.set(body, name, color.r, color.g, color.b); }

    private Texture print(String path) {
        if (path == null) return null;
        if (!prints.containsKey(path)) {
            Texture texture = null;
            try { texture = ClubUniformAssets.load(path); } catch (RuntimeException missing) { /* fica a camisa lisa */ }
            prints.put(path, texture);
        }
        return prints.get(path);
    }

    private void draw(ShaderProgram program, Cast one, int level) {
        PitchCast.Figure who = one.who;
        program.setUniform4fv("u_bones[0]", one.rig.palette, 0, one.rig.palette.length);
        program.setUniformf("u_build", (trait(who, 1) - .5f) * .10f, (trait(who, 2) - .5f) * .16f, (trait(who, 3) - .4f) * .009f, (trait(who, 4) - .4f) * .009f);
        program.setUniformf("u_gloved", who.kit.gloves == null ? 0f : 1f);
        Mesh mesh = meshes[level];
        mesh.render(program, GL20.GL_TRIANGLES, 0, levels[level].counts[0]);
        int hair = who.hairStyle;
        if (hair > 0) mesh.render(program, GL20.GL_TRIANGLES, levels[level].starts[hair], levels[level].counts[hair]);
    }

    @Override public void dispose() {
        body.dispose();
        shadow.dispose();
        flat.dispose();
        for (Mesh mesh : meshes) mesh.dispose();
        for (Texture print : prints.values()) if (print != null) print.dispose();
        prints.clear();
    }
}
