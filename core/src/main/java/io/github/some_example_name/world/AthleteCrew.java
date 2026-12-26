package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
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
    private final Mesh[][] hairs;
    private final AthleteModel.Level[] levels;
    private final Array<Cast> pool = new Array<>();
    private final ObjectMap<String, Texture> prints = new ObjectMap<>();
    private final Texture digits;
    private int count;
    private final Vector3 drift = new Vector3(), hand = new Vector3(), up = new Vector3(), front = new Vector3(), aside = new Vector3();

    AthleteCrew(Texture digits) { this(digits, SceneShaders.BODY_FRAGMENT, AthleteModel.levels()); }

    /** Só o busto detalhado, com a luz de estúdio dos retratos. */
    static AthleteCrew studio(Texture digits) { return new AthleteCrew(digits, SceneShaders.STUDIO_FRAGMENT, AthleteModel.bust()); }

    private AthleteCrew(Texture digits, String fragment, AthleteModel.Level... levels) {
        this.digits = digits;
        this.levels = levels;
        body = SceneCanvas.compile(SceneShaders.BODY_VERTEX, fragment);
        shadow = SceneCanvas.compile(SceneShaders.BODY_SHADOW_VERTEX, SceneShaders.SHADOW_FRAGMENT);
        flat = SceneCanvas.compile(SceneShaders.BODY_CAST_VERTEX, SceneShaders.CAST_FRAGMENT);
        meshes = new Mesh[levels.length];
        hairs = new Mesh[levels.length][AthleteModel.STYLES];
        for (int i = 0; i < meshes.length; i++) {
            meshes[i] = mesh(levels[i].vertices, levels[i].indices);
        }
    }

    private static Mesh mesh(float[] vertices, short[] indices) {
        Mesh mesh = new Mesh(true, vertices.length / AthleteModel.FLOATS, indices.length,
            new VertexAttribute(Usage.Position, 3, "a_position"), new VertexAttribute(Usage.Normal, 3, "a_normal"),
            new VertexAttribute(Usage.Generic, 3, "a_bones"), new VertexAttribute(Usage.Generic, 1, "a_region"));
        mesh.setVertices(vertices);
        mesh.setIndices(indices);
        return mesh;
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

    /** Cartão do árbitro, bandeira do assistente e câmera do fotógrafo: ficam presos à mão, onde quer que ela esteja. */
    void props(SceneMesh mesh, float time) {
        for (int i = 0; i < count; i++) {
            Cast one = pool.get(i);
            if (one.who.flag != null) flag(mesh, one, time);
            if (one.who.mood == PitchCast.Mood.SHOOT_PHOTO) camera(mesh, one);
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

    /** Bandeira quadriculada na mão direita, na linha do antebraço; o pano ondula e fica para trás de quem corre. */
    private void flag(SceneMesh mesh, Cast one, float time) {
        int bone = AthleteRig.ARM_RIGHT + 3;
        one.rig.place(bone, -(AthleteRig.SHOULDER_X + .440f), AthleteRig.SHOULDER_Y - .440f, .012f, hand);
        one.rig.aim(bone, -.7071f, -.7071f, 0f, up);
        aside.set(-one.who.moveX, 0f, -one.who.moveZ).scl(.22f).add(up.y > .3f ? .35f : .12f, up.y > .3f ? -.45f : -1f, .1f);
        aside.mulAdd(up, -aside.dot(up)).nor();
        front.set(up).crs(aside).nor();
        mesh.home().paint(com.badlogic.gdx.graphics.Color.valueOf("D8CDB4"), SceneMesh.PLAIN, 0f);
        mesh.beam(hand.x - up.x * .06f, hand.y - up.y * .06f, hand.z - up.z * .06f, hand.x + up.x * .56f, hand.y + up.y * .56f, hand.z + up.z * .56f, .018f);
        int across = 5;
        for (int row = 0; row < 2; row++) for (int s = 0; s < across; s++) {
            mesh.paint((row + s * 2 / across) % 2 == 0 ? one.who.flag : FLAG_RED, SceneMesh.CLOTH, 0f);
            float a = s / (float) across, b = (s + 1f) / across, low = .20f + row * .17f, high = low + .17f;
            corner(low, a, time, one.who.seed, c0); corner(low, b, time, one.who.seed, c1); corner(high, b, time, one.who.seed, c2); corner(high, a, time, one.who.seed, c3);
            mesh.quad(c0.x, c0.y, c0.z, c1.x, c1.y, c1.z, c2.x, c2.y, c2.z, c3.x, c3.y, c3.z, a, row * .5f, b, row * .5f + .5f);
        }
    }

    private static final Color FLAG_RED = Color.valueOf("D8342B"), BODY = Color.valueOf("1C1D20");
    private final Vector3 c0 = new Vector3(), c1 = new Vector3(), c2 = new Vector3(), c3 = new Vector3();

    private void corner(float along, float out, float time, float seed, Vector3 into) {
        float wave = out * .055f * (float) Math.sin(time * 9f + seed - out * 5.5f + along * 3f), sag = out * out * .05f;
        into.set(hand).mulAdd(up, along - sag).mulAdd(aside, out * .40f).mulAdd(front, wave);
    }

    private void camera(SceneMesh mesh, Cast one) {
        one.rig.place(AthleteRig.HEAD_BONE, 0f, 1.640f, .175f, hand);
        one.rig.aim(AthleteRig.HEAD_BONE, 0f, 0f, 1f, front);
        mesh.home().paint(BODY, SceneMesh.PLAIN, 0f);
        mesh.beam(hand.x - front.x * .05f, hand.y - front.y * .05f, hand.z - front.z * .05f, hand.x + front.x * .05f, hand.y + front.y * .05f, hand.z + front.z * .05f, .13f);
        mesh.beam(hand.x, hand.y, hand.z, hand.x + front.x * .30f, hand.y + front.y * .30f, hand.z + front.z * .30f, .085f);
        mesh.paint(SceneParts.WHITE).beam(hand.x + front.x * .30f, hand.y + front.y * .30f, hand.z + front.z * .30f, hand.x + front.x * .36f, hand.y + front.y * .36f, hand.z + front.z * .36f, .10f);
    }

    /** Onde um ponto da cabeça do primeiro atleta ficou. */
    void focus(float x, float y, float z, Vector3 out) { pool.first().rig.place(AthleteRig.HEAD_BONE, x, y, z, out); }

    /** Sombra achatada no gramado, por refletor. */
    void cast(Vector3 lamp, float x, float z, float reach) {
        flat.bind();
        flat.setUniformf("u_castArea", x, z, 1f / reach, 0f);
        flat.setUniformf("u_lamp", lamp);
        for (int i = 0; i < count; i++) {
            PitchCast.Figure who = pool.get(i).who;
            if (Math.abs(who.x - x) < reach + 6f && Math.abs(who.z - z) < reach + 6f) draw(flat, pool.get(i), pool.get(i).distance < 7f ? 1 : 2, 0);
        }
    }

    /** Profundidade vista pelo foco principal, para os corpos fazerem sombra em si mesmos. */
    void shadow(Matrix4 light, float reach) {
        shadow.bind();
        shadow.setUniformMatrix("u_view", light);
        for (int i = 0; i < count; i++) if (pool.get(i).distance < reach) draw(shadow, pool.get(i), pool.get(i).distance < 9f ? 1 : 2, 0);
    }

    /** Desenha o retrato do único atleta da lista; o quadro já está aberto. */
    void portrait(Matrix4 view, Vector3 eye, Vector3 key, Matrix4 light, float reach, Texture near, int layers) {
        Cast one = pool.first();
        Texture print = print(one.who.kit.print);
        body.bind();
        body.setUniformMatrix("u_view", view);
        body.setUniformMatrix(body.fetchUniformLocation("u_nearLight", false), light);
        near.bind(SceneCanvas.NEAR);
        digits.bind(SceneCanvas.DIGITS);
        (print == null ? digits : print).bind(SceneCanvas.KIT);
        Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0);
        SceneCanvas.unit(body, "u_near", SceneCanvas.NEAR);
        SceneCanvas.unit(body, "u_digits", SceneCanvas.DIGITS);
        SceneCanvas.unit(body, "u_kitArt", SceneCanvas.KIT);
        PhotoLibrary.bind(false);
        SceneCanvas.unit(body, "u_grain", PhotoLibrary.GRAIN);
        for (String other : new String[]{"u_shadow", "u_crest", "u_cast"}) SceneCanvas.unit(body, other, SceneCanvas.DIGITS);
        SceneCanvas.set(body, "u_nearSize", reach);
        SceneCanvas.set(body, "u_eye", eye.x, eye.y, eye.z);
        SceneCanvas.set(body, "u_key", key.x, key.y, key.z);
        SceneCanvas.set(body, "u_sun", key.x, key.y, key.z);
        SceneCanvas.set(body, "u_flood", 100f);
        dress(one.who, print != null);
        draw(body, one, 0, layers);
    }

    void draw(SceneCanvas canvas) {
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
            draw(body, one, one.distance < 6.5f ? 0 : one.distance < 18f ? 1 : 2, one.distance > 6.5f ? 0 : one.distance > 3f ? 5 : 10);
        }
    }

    private void dress(PitchCast.Figure who, boolean printed) {
        PitchCast.Kit kit = who.kit;
        color("u_skin", who.skin); color("u_hair", who.hair);
        color("u_kitShirt", kit.shirt); color("u_kitTrim", kit.trim); color("u_shorts", kit.shorts); color("u_socks", kit.socks);
        color("u_number", kit.number); color("u_glove", kit.gloves == null ? kit.shirt : kit.gloves);
        SceneCanvas.set(body, "u_printed", printed ? 1f : 0f);
        SceneCanvas.set(body, "u_shirtNumber", who.number > 0 && who.number < 100 ? who.number : 0f);
        color("u_iris", who.eyes);
        color("u_boot", who.boots);
        Color band = who.armband == null ? kit.shirt : who.armband;
        SceneCanvas.set(body, "u_band", band.r, band.g, band.b, who.armband == null ? 0f : 1f);
        SceneCanvas.set(body, "u_face", who.beard, who.hairStyle == AthleteModel.BALD ? .10f : who.hairStyle == AthleteModel.BUZZ ? .80f : 1f, trait(who, 6) * 20f, studio() ? 0f : trait(who, 7) * .8f);
        SceneCanvas.set(body, "u_brow", who.brow);
        SceneCanvas.set(body, "u_look", fibre(who), who.age, who.freckles, who.hairStyle);
    }

    private boolean studio() { return levels.length == 1; }

    /** Sentido dos fios: 0 caem do alto da cabeça, 1 penteados para trás, 2 crespos. */
    private static float fibre(PitchCast.Figure who) {
        switch (who.hairStyle) {
            case AthleteModel.CURLY: case AthleteModel.AFRO: case AthleteModel.DREADS: case AthleteModel.CORNROWS: return 2f;
            case AthleteModel.SHORT: case AthleteModel.RECEDING: case AthleteModel.QUIFF: case AthleteModel.SLICK: case AthleteModel.BUN: return who.curly ? 2f : 1f;
            default: return who.curly ? 2f : 0f;
        }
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

    /** Cada corte só vai para a placa quando alguém aparece com ele. */
    private Mesh hair(int level, int style) {
        if (hairs[level][style] == null) hairs[level][style] = mesh(levels[level].hairVertices[style], levels[level].hairIndices[style]);
        return hairs[level][style];
    }

    /** @param layers camadas de fios sobre o cabelo e a barba; zero deixa só o volume */
    private void draw(ShaderProgram program, Cast one, int level, int layers) {
        PitchCast.Figure who = one.who;
        float[] face = who.face;
        program.setUniform4fv("u_bones[0]", one.rig.palette, 0, one.rig.palette.length);
        program.setUniformf("u_build", face[0] * .070f, face[1] * .120f, face[4] * .0060f, (trait(who, 4) - .4f) * .009f);
        program.setUniformf("u_shape", face[3] * .24f, face[5] * .34f, face[2], 1f + face[6] * .22f);
        program.setUniform4fv("u_morph[0]", who.morph, 0, who.morph.length);
        program.setUniformf("u_gloved", who.kit.gloves == null ? 0f : 1f);
        PitchCast.Dress dress = who.kit.dress;
        boolean covered = dress != PitchCast.Dress.MATCH;
        program.setUniformf("u_wear", covered ? 1f : 0f, dress == PitchCast.Dress.SUIT ? 2f : covered ? 1f : 0f, covered || who.longSleeves || who.kit.gloves != null ? 1f : 0f, covered ? 1f : .455f - .25f * who.socksDown);
        // o tecido sente o vento no mundo; o corpo em repouso precisa dele no próprio espaço
        drift.set(who.sway).add(0f, -.024f, 0f);
        one.rig.back(AthleteRig.CHEST, drift);
        drift.y += .024f;
        program.setUniformf("u_drift", drift.x, drift.y, drift.z, who.seed + who.motion.beat());
        program.setUniformf("u_fur", 0f, 0f, 0f, 0f);
        level = Math.min(level, levels.length - 1);
        AthleteModel.Level shape = levels[level];
        meshes[level].render(program, GL20.GL_TRIANGLES);
        int hair = who.hairStyle;
        if (hair > 0) hair(level, hair).render(program, GL20.GL_TRIANGLES);
        if (layers == 0) return;
        float fibre = fibre(who);
        for (int i = 1; hair > 0 && i <= layers; i++) {
            program.setUniformf("u_fur", (float) i / layers, AthleteModel.STRANDS[hair], fibre == 0f ? .9f : 0f, fibre == 1f ? 1.1f : 0f);
            hair(level, hair).render(program, GL20.GL_TRIANGLES);
        }
        for (int i = 1; who.beard > 1 && i <= layers; i++) {
            program.setUniformf("u_fur", (float) i / layers, who.beard == 5 ? .0150f : who.beard == 4 ? .0044f : .0036f, .55f, 0f);
            meshes[level].render(program, GL20.GL_TRIANGLES, shape.headStart, shape.headCount);
        }
    }

    @Override public void dispose() {
        body.dispose();
        shadow.dispose();
        flat.dispose();
        for (Mesh mesh : meshes) mesh.dispose();
        for (Mesh[] cuts : hairs) for (Mesh mesh : cuts) if (mesh != null) mesh.dispose();
        for (Texture print : prints.values()) if (print != null) print.dispose();
        prints.clear();
    }
}
