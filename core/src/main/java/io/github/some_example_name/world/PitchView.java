package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Disposable;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.StyleFactory;

/**
 * O estádio visto de dentro do campo, com os atletas de {@link PitchCast} em movimento.
 * Só desenha: onde cada um está e para onde a câmera olha vem de quem dirige a cena.
 */
public final class PitchView extends Actor implements Disposable {
    static final int MOVING_VERTICES = 135_000;
    private static final int CAST_SIZE = 1024, MAX_WIDTH = 1920;
    private static final float CAST_REACH = 21f;
    /** Refletores usados nas quatro sombras de cada atleta à noite. */
    private static final float[][] LAMPS = {{88f, 46f, 66f}, {-88f, 46f, 66f}, {-88f, 46f, -66f}, {88f, 46f, -66f}};

    private final PitchCast cast;
    private final Drawable glow = StyleFactory.createGlow();
    private final PerspectiveCamera camera = new PerspectiveCamera(48f, 16f, 9f);
    private final SceneMesh moving = new SceneMesh();
    private final AthleteMesh athletes = new AthleteMesh(moving);
    private final Vector3 focus = new Vector3(), projected = new Vector3();
    private final Color shirt = new Color(), trim = new Color();
    private final float fill;
    private final boolean night;

    private StadiumScene scene;
    private SceneCanvas canvas;
    private ShaderProgram castShader;
    private FrameBuffer castTarget, boards;
    private Mesh solid, actors;
    private boolean broken, shadowReady, drawn;
    private float time, party, quality = 1.5f;
    private int slowFrames;

    /** @param font usada nas placas de publicidade à beira do campo */
    public PitchView(StadiumScene.Spec spec, PitchCast cast, float fill, boolean night, BitmapFont font, String... ads) {
        this.cast = cast;
        this.fill = MathUtils.clamp(fill, .12f, 1f);
        this.night = night;
        shirt.set(spec.shirt);
        trim.set(spec.trim);
        try {
            canvas = new SceneCanvas();
            castShader = SceneCanvas.compile(SceneShaders.CAST_VERTEX, SceneShaders.CAST_FRAGMENT);
            castTarget = new FrameBuffer(Pixmap.Format.RGBA8888, CAST_SIZE, CAST_SIZE, false);
            castTarget.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            paintBoards(font, spec, ads);
            scene = new StadiumScene(spec);
            solid = scene.solid.build();
            scene.solid.clear();
            actors = moving.buildMoving(MOVING_VERTICES);
        } catch (RuntimeException problem) { fail(problem); }
    }

    /** Placa de vídeo sem suporte: a partida segue só com o campo tático. */
    private void fail(RuntimeException problem) {
        broken = true;
        Gdx.app.error("PitchView", "A cena dentro do campo não pôde ser desenhada", problem);
    }

    public boolean isBroken() { return broken; }
    public boolean hasPicture() { return drawn; }

    /** Festa na arquibancada, de 0 a 1. */
    public void setParty(float party) { this.party = MathUtils.clamp(party, 0f, 1f); }

    public void look(Vector3 from, Vector3 to, float fieldOfView) {
        camera.position.set(from);
        camera.position.y = Math.max(camera.position.y, PitchCast.GROUND + .16f);
        focus.set(to);
        camera.fieldOfView = fieldOfView;
    }

    /** Desenha um quadro; {@code delta} zero mantém a torcida parada. */
    public void render(float delta) {
        if (broken || getStage() == null) return;
        time += delta;
        slowFrames = Gdx.graphics.getDeltaTime() > .030f ? slowFrames + 1 : Math.max(0, slowFrames - 2);
        if (slowFrames > 24 && quality > .75f) { quality -= .25f; slowFrames = 0; }
        try { draw(); drawn = true; } catch (RuntimeException problem) { fail(problem); }
    }

    private void draw() {
        float scale = SceneCanvas.pixels(getStage()) * quality;
        int width = Math.round(getWidth() * scale), height = Math.round(getHeight() * scale);
        if (width < 8 || height < 8) return;
        if (width > MAX_WIDTH) { height = Math.round(height * (float) MAX_WIDTH / width); width = MAX_WIDTH; }
        canvas.resize(width, height);
        camera.viewportWidth = getWidth();
        camera.viewportHeight = getHeight();
        camera.near = .18f;
        camera.far = 420f;
        camera.up.set(0f, 1f, 0f);
        camera.direction.set(focus).sub(camera.position).nor();
        camera.update();

        moving.clear();
        for (PitchCast.Figure figure : cast.figures) {
            if (figure.visible && inSight(figure)) athletes.draw(figure, camera.position.x, camera.position.z);
        }
        if (cast.ballVisible) ball();
        int bodies = moving.vertices();
        for (int side = -1; side <= 1; side += 2) goal(side);
        moving.upload(actors);
        bodies = Math.min(bodies, actors.getNumVertices());

        SceneCanvas.solidState();
        if (!shadowReady) { canvas.drawShadow(solid, scene.radius); shadowReady = true; }
        // a sombra é calculada só no trecho do gramado que a câmera mostra
        float centerX = focus.x, centerZ = focus.z, dx = centerX - camera.position.x, dz = centerZ - camera.position.z;
        float away = (float) Math.sqrt(dx * dx + dz * dz), keep = away > 26f ? 26f / away : 1f;
        centerX = camera.position.x + dx * keep;
        centerZ = camera.position.z + dz * keep;
        drawCast(centerX, centerZ, bodies);

        SceneCanvas.solidState();
        canvas.begin(camera, night ? 1f : 0f, time, fill, shirt, trim, scene.flood, boards.getColorBufferTexture());
        ShaderProgram shader = canvas.shader;
        castTarget.getColorBufferTexture().bind(2);
        Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0);
        shader.setUniformf("u_castArea", centerX, centerZ, 1f / CAST_REACH, 1.1f / CAST_SIZE);
        if (night) shader.setUniformf("u_castWeight", .24f, .24f, .24f, .24f);
        else shader.setUniformf("u_castWeight", 1f, 0f, 0f, 0f);
        shader.setUniformf("u_party", party);
        solid.render(shader, GL20.GL_TRIANGLES);
        actors.render(shader, GL20.GL_TRIANGLES);
        canvas.end(getStage());
    }

    private boolean inSight(PitchCast.Figure figure) {
        float dx = figure.x - camera.position.x, dz = figure.z - camera.position.z;
        if (dx * dx + dz * dz < 9f) return true;
        projected.set(figure.x, 1f, figure.z);
        if (camera.frustum.sphereInFrustum(projected, 1.6f)) return true;
        // fora do quadro, mas a sombra ainda pode entrar nele
        return dx * dx + dz * dz < 64f;
    }

    /** Uma passada por refletor, cada uma num canal de cor da mesma textura. */
    private void drawCast(float centerX, float centerZ, int bodies) {
        GL20 gl = Gdx.gl20;
        castTarget.begin();
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glClearColor(0f, 0f, 0f, 0f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        castShader.bind();
        castShader.setUniformf("u_castArea", centerX, centerZ, 1f / CAST_REACH, 0f);
        for (int lamp = 0; lamp < (night ? 4 : 1); lamp++) {
            gl.glColorMask(lamp == 0, lamp == 1, lamp == 2, lamp == 3);
            if (night) castShader.setUniformf("u_lamp", LAMPS[lamp][0], LAMPS[lamp][1], LAMPS[lamp][2]);
            else castShader.setUniformf("u_lamp", SceneCanvas.SUN.x * 4000f, SceneCanvas.SUN.y * 4000f, SceneCanvas.SUN.z * 4000f);
            actors.render(castShader, GL20.GL_TRIANGLES, 0, bodies);
        }
        gl.glColorMask(true, true, true, true);
        castTarget.end();
    }

    // ---------------------------------------------------------------- bola e traves

    private static final Color LEATHER = Color.valueOf("F4F2EA"), PATCH = Color.valueOf("1C1D20"), NET = Color.valueOf("EDEFEA");

    private void ball() {
        moving.home();
        float r = PitchCast.BALL * 1.12f, spin = cast.ballSpin, cos = MathUtils.cosDeg(spin), sin = MathUtils.sinDeg(spin);
        int rings = 8, around = 12;
        for (int i = 0; i < rings; i++) for (int s = 0; s < around; s++) {
            moving.paint((i + s) % 3 == 0 && i % 2 == 1 ? PATCH : LEATHER, SceneMesh.CLOTH, 0f);
            corner(r, i, s, rings, around, cos, sin); corner(r, i, s + 1, rings, around, cos, sin); corner(r, i + 1, s + 1, rings, around, cos, sin);
            corner(r, i, s, rings, around, cos, sin); corner(r, i + 1, s + 1, rings, around, cos, sin); corner(r, i + 1, s, rings, around, cos, sin);
        }
    }

    private void corner(float r, int ring, int step, int rings, int around, float cos, float sin) {
        float a = -MathUtils.HALF_PI + MathUtils.PI * ring / rings, p = MathUtils.PI2 * step / around;
        float x = MathUtils.cos(p) * MathUtils.cos(a), y = MathUtils.sin(a), z = MathUtils.sin(p) * MathUtils.cos(a);
        float ty = y * cos - x * sin, tx = y * sin + x * cos;
        moving.vertex(cast.ball.x + tx * r, cast.ball.y + ty * r, cast.ball.z + z * r, tx, ty, z, 0f, 0f);
    }

    /** Trave redonda e rede que estica onde a bola bate. */
    private void goal(int side) {
        float line = side * PitchCast.HALF_LENGTH, half = PitchCast.GOAL_HALF, top = PitchCast.GROUND + PitchCast.GOAL_HEIGHT, floor = PitchCast.GROUND;
        moving.home().paint(SceneParts.WHITE, SceneMesh.CLOTH, 0f);
        for (int post = -1; post <= 1; post += 2) moving.cone(line, floor, post * (half + .06f), .06f, .06f, PitchCast.GOAL_HEIGHT + .12f, 10);
        moving.beam(line, top + .06f, -half - .12f, line, top + .06f, half + .12f, .12f);
        moving.paint(SceneParts.STEEL, SceneMesh.PLAIN, 0f);
        float shelf = line + side * .95f, back = line + side * 2.05f;
        for (int post = -1; post <= 1; post += 2) {
            float z = post * (half + .06f);
            moving.beam(line, top + .02f, z, shelf, top - .02f, z, .05f).beam(shelf, top - .02f, z, back, floor, z, .05f).beam(line, floor + .03f, z, back, floor + .03f, z, .05f);
        }
        moving.beam(back, floor + .03f, -half, back, floor + .03f, half, .05f);
        moving.paint(NET, SceneMesh.NET, 0f);
        int across = 14, up = 8;
        for (int i = 0; i < across; i++) for (int j = 0; j < up; j++) netCell(side, line, (float) i / across, (float) j / up, 1f / across, 1f / up);
        for (int post = -1; post <= 1; post += 2) {
            float z = post * half;
            moving.quad(line, floor, z, back, floor, z, shelf, top, z, line, top, z, 0f, 0f, 5f, 6f);
        }
        moving.quad(line, top, -half, line, top, half, shelf, top, half, shelf, top, -half, 0f, 0f, 18f, 2.4f);
    }

    private final Vector3 na = new Vector3(), nb = new Vector3(), nc = new Vector3(), nd = new Vector3();

    private void netCell(int side, float line, float u, float v, float du, float dv) {
        net(side, line, u, v, na); net(side, line, u + du, v, nb); net(side, line, u + du, v + dv, nc); net(side, line, u, v + dv, nd);
        moving.quad(na.x, na.y, na.z, nb.x, nb.y, nb.z, nc.x, nc.y, nc.z, nd.x, nd.y, nd.z, u * 18f, v * 6.4f, (u + du) * 18f, (v + dv) * 6.4f);
    }

    private void net(int side, float line, float u, float v, Vector3 out) {
        float z = MathUtils.lerp(-PitchCast.GOAL_HALF, PitchCast.GOAL_HALF, u), y = v * PitchCast.GOAL_HEIGHT;
        float x = MathUtils.lerp(2.05f, .95f, v), slack = .10f * MathUtils.sin(v * MathUtils.PI);
        if (cast.netSide == side && cast.netAge < 2.5f) {
            float dz = z - cast.netZ, dy = y - cast.netY, near = (float) Math.exp(-(dz * dz + dy * dy) / 1.1f);
            float swing = cast.netAge < .12f ? cast.netAge / .12f : (float) Math.exp(-(cast.netAge - .12f) * 2.2f) * MathUtils.cos((cast.netAge - .12f) * 9f);
            slack += near * swing * .75f + .05f * MathUtils.sin(cast.netAge * 14f + z * 2f) * (float) Math.exp(-cast.netAge * 1.6f);
        }
        out.set(line + side * (x + slack), PitchCast.GROUND + y, z);
    }

    // ---------------------------------------------------------------- publicidade

    private void paintBoards(BitmapFont font, StadiumScene.Spec spec, String[] ads) {
        int width = 1024, height = 1024, row = height / StadiumScene.BOARDS;
        boards = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        SpriteBatch batch = new SpriteBatch(200);
        GlyphLayout layout = new GlyphLayout();
        Drawable solidColor = StyleFactory.createSolid(Color.WHITE);
        Color[] papers = {spec.shirt, Color.valueOf("F3EFE2"), Color.valueOf("B3261E"), Color.valueOf("174A86"), Color.valueOf("E5B32B"),
            spec.trim, Color.valueOf("17643F"), Color.valueOf("1B1C20")};
        float scaleX = font.getData().scaleX, scaleY = font.getData().scaleY;
        boards.begin();
        Gdx.gl20.glDisable(GL20.GL_SCISSOR_TEST);
        Gdx.gl20.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl20.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.getProjectionMatrix().setToOrtho2D(0f, 0f, width, height);
        batch.begin();
        for (int i = 0; i < StadiumScene.BOARDS; i++) {
            batch.setColor(papers[i]);
            solidColor.draw(batch, 0f, i * row, width, row);
            Color ink = ClubColors.textOn(papers[i]);
            batch.setColor(ink.r, ink.g, ink.b, .85f);
            solidColor.draw(batch, 0f, i * row + 6f, width, 5f);
            solidColor.draw(batch, 0f, (i + 1) * row - 11f, width, 5f);
            String text = ads.length == 0 ? "WFL" : ads[i % ads.length];
            font.getData().setScale(1f);
            layout.setText(font, text);
            float scale = Math.min(row * .56f / Math.max(1f, font.getCapHeight()), width * .88f / Math.max(1f, layout.width));
            font.getData().setScale(scale);
            layout.setText(font, text, ink, 0f, com.badlogic.gdx.utils.Align.left, false);
            font.draw(batch, layout, (width - layout.width) / 2f, i * row + (row + layout.height) / 2f);
        }
        batch.setColor(Color.WHITE);
        batch.end();
        boards.end();
        font.getData().setScale(scaleX, scaleY);
        batch.dispose();
        boards.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    // ---------------------------------------------------------------- na tela

    @Override public void draw(Batch batch, float parentAlpha) {
        TextureRegion picture = canvas == null ? null : canvas.picture();
        if (picture == null || broken || !drawn) return;
        float alpha = parentAlpha * getColor().a;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(picture, getX(), getY(), getWidth(), getHeight());
        if (night) lamps(batch, alpha);
        batch.setColor(Color.WHITE);
    }

    /** Clarão dos refletores, por cima da imagem pronta. */
    private void lamps(Batch batch, float alpha) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (Vector3 lamp : scene.lamps) {
            projected.set(lamp).sub(camera.position);
            if (projected.dot(camera.direction) < 1f) continue;
            projected.set(lamp).prj(camera.combined);
            float x = (projected.x * .5f + .5f) * getWidth(), y = (projected.y * .5f + .5f) * getHeight();
            float size = scene.lamps.size > 8 ? 150f : 420f, half = size / 2f;
            if (x < -half * .4f || y < -half * .4f || x > getWidth() + half * .4f || y > getHeight() + half * .4f) continue;
            batch.setColor(1f, .96f, .84f, .42f * alpha);
            glow.draw(batch, getX() + x - half, getY() + y - half, size, size);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override public void dispose() {
        if (canvas != null) canvas.dispose();
        if (castShader != null) castShader.dispose();
        if (castTarget != null) castTarget.dispose();
        if (boards != null) boards.dispose();
        if (solid != null) solid.dispose();
        if (actors != null) actors.dispose();
        canvas = null;
        castShader = null;
        castTarget = boards = null;
        solid = actors = null;
        broken = true;
    }
}
