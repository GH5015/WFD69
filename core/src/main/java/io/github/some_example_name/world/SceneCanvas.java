package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.GLFrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;

/** O que toda cena 3D precisa na placa de vídeo: programas, sombras, céu, oclusão ambiente e a textura onde ela é desenhada. */
final class SceneCanvas implements Disposable {
    static final Vector3 SUN = new Vector3(-.46f, .74f, .49f).nor();
    private static final int SHADOW_SIZE = 2048;
    /** Unidades de textura de cada programa de materiais. */
    static final int CREST = 0, SHADOW = 1, CAST = 2, NEAR = 3, KIT = 4, DIGITS = 5, WIDE = 6;
    /** Alcance da visão no ar do entorno, em metros, e o raio em que a cidade faz sombra. */
    static final float HAZE = 1050f, CITY_SHADOW = 720f;

    final ShaderProgram shader;
    private final ShaderProgram shadowShader, skyShader, closedShader, finishShader;
    private final FrameBuffer shadow;
    /** Sombra larga e menos nítida, só para a cidade em volta da maquete. */
    private FrameBuffer town;
    private final OrthographicCamera high = new OrthographicCamera();
    private final OrthographicCamera sun = new OrthographicCamera();
    private final Mesh sky;
    private final Texture blank;
    private FrameBuffer target, closed, finished;
    private int depth;
    private TextureRegion picture;

    // O quadro atual, igual para todos os programas que desenham nele
    private final Matrix4 view = new Matrix4();
    private final Vector3 eye = new Vector3(), right = new Vector3();
    private final Color shirt = new Color(), trim = new Color();
    private PerspectiveCamera camera;
    private float night, time, fill, flood;
    private Texture crest;

    /** Alcance da oclusão, em metros; zero dispensa a passada. */
    float reach = 2.4f;
    /** Cena vista de dentro do campo: céu preso ao mundo, sombras dos atletas e gramado molhado. */
    boolean inside;
    /** Distância em que o ar começa a apagar o entorno; zero quando a cena não tem horizonte. */
    float hazeStart;
    /** Escolhe um dos céus fotografados. */
    int skySeed;
    float party, nearSize, castX, castZ, castReach, castWeight, castWeights, ballSpin;
    final Matrix4 nearLight = new Matrix4();
    final Vector3 ball = new Vector3();
    Texture cast, near;

    SceneCanvas() {
        shader = compile(SceneShaders.VERTEX, SceneShaders.FRAGMENT);
        shadowShader = compile(SceneShaders.SHADOW_VERTEX, "#define PLANTS\n" + SceneShaders.SHADOW_FRAGMENT);
        skyShader = compile(SceneShaders.SKY_VERTEX, SceneShaders.SKY_FRAGMENT);
        closedShader = compile(SceneShaders.SCREEN_VERTEX, SceneShaders.OCCLUSION_FRAGMENT);
        finishShader = compile(SceneShaders.SCREEN_VERTEX, SceneShaders.FINISH_FRAGMENT);
        shadow = new FrameBuffer(Pixmap.Format.RGBA8888, SHADOW_SIZE, SHADOW_SIZE, true);
        shadow.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        sky = new Mesh(true, 4, 0, new VertexAttribute(Usage.Position, 2, "a_position"));
        sky.setVertices(new float[]{-1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f});
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        blank = new Texture(pixel);
        pixel.dispose();
    }

    static ShaderProgram compile(String vertex, String fragment) {
        ShaderProgram program = new ShaderProgram(vertex, fragment);
        if (!program.isCompiled()) throw new GdxRuntimeException(program.getLog());
        return program;
    }

    /** Pontos da tela ocupados por uma largura em unidades da interface. */
    static float pixels(Stage stage) {
        return stage.getViewport().getScreenWidth() / Math.max(1f, stage.getWidth())
            * Gdx.graphics.getBackBufferWidth() / Math.max(1f, Gdx.graphics.getWidth());
    }

    TextureRegion picture() { return picture; }

    void resize(int width, int height) {
        if (target != null && target.getWidth() == width && target.getHeight() == height) return;
        release();
        GLFrameBuffer.FrameBufferBuilder builder = new GLFrameBuffer.FrameBufferBuilder(width, height);
        builder.addBasicColorTextureAttachment(Pixmap.Format.RGBA8888);
        builder.addDepthRenderBuffer(0x81A6 /* GL_DEPTH_COMPONENT24 */);
        target = builder.build();
        target.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        readableDepth(width, height);
        if (depth != 0) {
            closed = new FrameBuffer(Pixmap.Format.RGBA8888, Math.max(1, width / 2), Math.max(1, height / 2), false);
            closed.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            finished = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
            finished.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        picture = new TextureRegion(target.getColorBufferTexture());
        picture.flip(false, true);
    }

    /** Troca a profundidade por uma textura que a oclusão possa ler; se a placa recusar, a cena segue sem ela. */
    private void readableDepth(int width, int height) {
        GL20 gl = Gdx.gl20;
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        depth = gl.glGenTexture();
        gl.glBindTexture(GL20.GL_TEXTURE_2D, depth);
        gl.glTexImage2D(GL20.GL_TEXTURE_2D, 0, 0x81A6, width, height, 0, GL20.GL_DEPTH_COMPONENT, GL20.GL_UNSIGNED_INT, null);
        gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_MIN_FILTER, GL20.GL_NEAREST);
        gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_MAG_FILTER, GL20.GL_NEAREST);
        gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_WRAP_S, GL20.GL_CLAMP_TO_EDGE);
        gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_WRAP_T, GL20.GL_CLAMP_TO_EDGE);
        gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
        target.bind();
        gl.glFramebufferTexture2D(GL20.GL_FRAMEBUFFER, GL20.GL_DEPTH_ATTACHMENT, GL20.GL_TEXTURE_2D, depth, 0);
        boolean complete = gl.glCheckFramebufferStatus(GL20.GL_FRAMEBUFFER) == GL20.GL_FRAMEBUFFER_COMPLETE;
        if (!complete) gl.glFramebufferRenderbuffer(GL20.GL_FRAMEBUFFER, GL20.GL_DEPTH_ATTACHMENT, GL20.GL_RENDERBUFFER, target.getDepthBufferHandle());
        FrameBuffer.unbind();
        if (!complete) { gl.glDeleteTexture(depth); depth = 0; }
        while (gl.glGetError() != GL20.GL_NO_ERROR) { /* a recusa já foi tratada */ }
    }

    static void solidState() {
        GL20 gl = Gdx.gl20;
        gl.glDisable(GL20.GL_SCISSOR_TEST);
        gl.glDisable(GL20.GL_CULL_FACE);
        gl.glEnable(GL20.GL_DEPTH_TEST);
        gl.glDepthFunc(GL20.GL_LEQUAL);
        gl.glDepthMask(true);
        gl.glDisable(GL20.GL_BLEND);
    }

    /** Sombra do que não se move; só precisa ser refeita quando a cena muda. */
    void drawShadow(Mesh solid, float radius) {
        float reach = radius * 1.12f;
        sun.viewportWidth = sun.viewportHeight = reach * 2f;
        sun.position.set(SUN).scl(400f);
        sun.direction.set(SUN).scl(-1f);
        sun.up.set(0f, 1f, 0f);
        sun.near = 400f - reach * 1.4f;
        sun.far = 400f + reach * 1.2f;
        sun.update();
        shadow.begin();
        Gdx.gl20.glClearColor(1f, 1f, 1f, 1f);
        Gdx.gl20.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        solid(solid, sun.combined);
        shadow.end();
    }

    /** Só a profundidade de uma malha, para um mapa de sombra já aberto. */
    void solid(Mesh mesh, Matrix4 light) {
        shadowShader.bind();
        shadowShader.setUniformMatrix("u_view", light);
        // as árvores fotografadas viram para o sol, que está no infinito
        set(shadowShader, "u_eye", SUN.x * 90000f, SUN.y * 90000f, SUN.z * 90000f);
        PhotoLibrary.bind(true);
        unit(shadowShader, "u_trees", PhotoLibrary.TREES);
        mesh.render(shadowShader, GL20.GL_TRIANGLES);
    }

    /** Luz, cores e câmera do quadro. */
    void frame(PerspectiveCamera camera, float night, float time, float fill, Color shirt, Color trim, float flood, Texture crest) {
        this.camera = camera; this.night = night; this.time = time; this.fill = fill; this.flood = flood; this.crest = crest;
        this.shirt.set(shirt);
        this.trim.set(trim);
    }

    /** Quadro sem céu, sombra nem estádio em volta, num alvo que já está aberto. */
    void plain(OrthographicCamera from, float night, float time, Texture white) {
        this.night = night; this.time = time; this.fill = 1f; this.flood = 200f;
        view.set(from.combined);
        // a luz é calculada como se a câmera estivesse perto: sem ar no meio do caminho
        eye.set(from.position).mulAdd(from.direction, 34f);
        castWeight = castWeights = hazeStart = 0f;
        castReach = 1f;
        nearSize = 1f;
        texture(white, NEAR);
        texture(null, CAST);
        texture(white, SHADOW);
        texture(null, CREST);
        texture(white, WIDE);
        PhotoLibrary.bind(true);
        use(shader);
    }

    /** Abre o quadro: céu pronto e o programa dos materiais ligado. */
    void begin() {
        view.set(camera.combined);
        eye.set(camera.position);
        open(target);
    }

    /** Sombra do entorno; quem não a pede fica só com a da maquete. */
    void drawSurroundings(Mesh solid, float radius) {
        if (town == null) {
            town = new FrameBuffer(Pixmap.Format.RGBA8888, SHADOW_SIZE, SHADOW_SIZE, true);
            town.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        high.viewportWidth = high.viewportHeight = radius * 2f;
        high.position.set(SUN).scl(1400f);
        high.direction.set(SUN).scl(-1f);
        high.up.set(0f, 1f, 0f);
        high.near = 1400f - radius * 1.3f;
        high.far = 1400f + radius * 1.1f;
        high.update();
        town.begin();
        Gdx.gl20.glClearColor(1f, 1f, 1f, 1f);
        Gdx.gl20.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        solid(solid, high.combined);
        town.end();
    }

    private void open(FrameBuffer into) {
        GL20 gl = Gdx.gl20;
        into.begin();
        gl.glClearColor(0f, 0f, 0f, 1f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        gl.glDepthMask(false);
        skyShader.bind();
        float tall = (float) Math.tan(camera.fieldOfView * MathUtils.degreesToRadians / 2f), wide = tall * camera.viewportWidth / camera.viewportHeight;
        right.set(camera.direction).crs(camera.up).nor();
        skyShader.setUniformf("u_right", right.x * wide, right.y * wide, right.z * wide);
        right.crs(camera.direction);
        skyShader.setUniformf("u_up", right.x * tall, right.y * tall, right.z * tall);
        skyShader.setUniformf("u_ahead", camera.direction.x, camera.direction.y, camera.direction.z);
        skyShader.setUniformf("u_sun", SUN);
        skyShader.setUniformf("u_night", night);
        skyShader.setUniformf("u_time", time);
        skyShader.setUniformf("u_dome", inside || hazeStart > 0f ? 1f : 0f);
        Texture photo = PhotoLibrary.sky(night > .5f, skySeed);
        texture(photo, 0);
        skyShader.setUniformi("u_photo", 0);
        skyShader.setUniformf("u_real", photo == null ? 0f : 1f);
        sky.render(skyShader, GL20.GL_TRIANGLE_FAN);
        gl.glDepthMask(true);

        texture(near, NEAR);
        texture(cast, CAST);
        texture(shadow.getColorBufferTexture(), SHADOW);
        texture(crest, CREST);
        texture(town == null ? null : town.getColorBufferTexture(), WIDE);
        PhotoLibrary.bind(true);
        use(shader);
    }

    /** Liga uma textura e devolve a unidade zero ativa. */
    void texture(Texture texture, int unit) {
        (texture == null ? blank : texture).bind(unit);
        Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0);
    }

    /** Liga um programa de materiais já com tudo o que é comum ao quadro. */
    void use(ShaderProgram program) {
        program.bind();
        program.setUniformMatrix("u_view", view);
        program.setUniformMatrix(program.fetchUniformLocation("u_light", false), sun.combined);
        program.setUniformMatrix(program.fetchUniformLocation("u_nearLight", false), nearLight);
        unit(program, "u_crest", CREST); unit(program, "u_shadow", SHADOW); unit(program, "u_cast", CAST);
        unit(program, "u_near", NEAR); unit(program, "u_wide", WIDE);
        PhotoLibrary.units(program);
        program.setUniformMatrix(program.fetchUniformLocation("u_wideLight", false), high.combined);
        set(program, "u_haze", hazeStart, hazeStart > 0f ? 1f / HAZE : 0f, town == null ? 0f : 1f);
        set(program, "u_castArea", castX, castZ, inside ? 1f / castReach : 0f, 0f);
        set(program, "u_castWeight", castWeight, castWeights, castWeights, castWeights);
        set(program, "u_party", party);
        set(program, "u_texel", 1f / SHADOW_SIZE);
        set(program, "u_nearSize", nearSize);
        set(program, "u_ball", ball.x, ball.y, ball.z);
        set(program, "u_spin", ballSpin);
        set(program, "u_eye", eye.x, eye.y, eye.z);
        set(program, "u_sun", SUN.x, SUN.y, SUN.z);
        set(program, "u_night", night);
        set(program, "u_veil", inside || hazeStart > 0f ? PhotoLibrary.veil(night > .5f, skySeed) : 0f);
        set(program, "u_time", time);
        set(program, "u_fill", fill);
        set(program, "u_shirt", shirt.r, shirt.g, shirt.b);
        set(program, "u_trim", trim.r, trim.g, trim.b);
        set(program, "u_flood", flood);
        set(program, "u_ghost", 0f);
        set(program, "u_mark", 0f);
    }

    /** O compilador da placa retira o que um programa não usa; ajustar um valor desses não é erro. */
    static void set(ShaderProgram program, String name, float... v) {
        int at = program.fetchUniformLocation(name, false);
        if (at < 0) return;
        if (v.length == 1) program.setUniformf(at, v[0]);
        else if (v.length == 2) program.setUniformf(at, v[0], v[1]);
        else if (v.length == 3) program.setUniformf(at, v[0], v[1], v[2]);
        else program.setUniformf(at, v[0], v[1], v[2], v[3]);
    }

    static void unit(ShaderProgram program, String name, int unit) {
        int at = program.fetchUniformLocation(name, false);
        if (at >= 0) program.setUniformi(at, unit);
    }

    /** Fecha o quadro, escurece os cantos fechados e devolve o desenho à interface. */
    void end(Stage stage) {
        target.end();
        GL20 gl = Gdx.gl20;
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glDisable(GL20.GL_BLEND);
        boolean shaded = depth != 0 && reach > 0f;
        if (shaded) occlude(gl);
        picture.setTexture((shaded ? finished : target).getColorBufferTexture());
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
        stage.getViewport().apply();
    }

    private void occlude(GL20 gl) {
        float tall = (float) Math.tan(camera.fieldOfView * MathUtils.degreesToRadians / 2f), wide = tall * camera.viewportWidth / camera.viewportHeight;
        gl.glActiveTexture(GL20.GL_TEXTURE1);
        gl.glBindTexture(GL20.GL_TEXTURE_2D, depth);
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        closed.begin();
        closedShader.bind();
        closedShader.setUniformi("u_depth", 1);
        closedShader.setUniformf("u_lens", camera.near, camera.far, wide, tall);
        closedShader.setUniformf("u_pixel", 1f / target.getWidth(), 1f / target.getHeight());
        closedShader.setUniformf("u_reach", reach);
        sky.render(closedShader, GL20.GL_TRIANGLE_FAN);
        closed.end();
        finished.begin();
        closed.getColorBufferTexture().bind(2);
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        target.getColorBufferTexture().bind(0);
        finishShader.bind();
        finishShader.setUniformi("u_picture", 0);
        finishShader.setUniformi("u_depth", 1);
        finishShader.setUniformi("u_closed", 2);
        finishShader.setUniformf("u_lens", camera.near, camera.far, wide, tall);
        finishShader.setUniformf("u_pixel", 1f / closed.getWidth(), 1f / closed.getHeight());
        sky.render(finishShader, GL20.GL_TRIANGLE_FAN);
        finished.end();
        gl.glActiveTexture(GL20.GL_TEXTURE1);
        gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
    }

    private void release() {
        if (target != null) target.dispose();
        if (closed != null) closed.dispose();
        if (finished != null) finished.dispose();
        if (depth != 0) Gdx.gl20.glDeleteTexture(depth);
        target = closed = finished = null;
        depth = 0;
        picture = null;
    }

    @Override public void dispose() {
        shader.dispose();
        shadowShader.dispose();
        skyShader.dispose();
        closedShader.dispose();
        finishShader.dispose();
        shadow.dispose();
        if (town != null) town.dispose();
        sky.dispose();
        blank.dispose();
        release();
    }
}
