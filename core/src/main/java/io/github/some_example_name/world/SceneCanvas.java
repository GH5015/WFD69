package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.GLFrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;

/** O que toda cena 3D precisa na placa de vídeo: programas, sombra do sol, céu e a textura onde ela é desenhada. */
final class SceneCanvas implements Disposable {
    static final Vector3 SUN = new Vector3(-.46f, .74f, .49f).nor();
    private static final int SHADOW_SIZE = 2048;

    final ShaderProgram shader;
    private final ShaderProgram shadowShader, skyShader;
    private final FrameBuffer shadow;
    private final OrthographicCamera sun = new OrthographicCamera();
    private final Mesh sky;
    private final Texture blank;
    private FrameBuffer target;
    private TextureRegion picture;

    SceneCanvas() {
        shader = compile(SceneShaders.VERTEX, SceneShaders.FRAGMENT);
        shadowShader = compile(SceneShaders.SHADOW_VERTEX, SceneShaders.SHADOW_FRAGMENT);
        skyShader = compile(SceneShaders.SKY_VERTEX, SceneShaders.SKY_FRAGMENT);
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
        if (target != null) target.dispose();
        target = null;
        GLFrameBuffer.FrameBufferBuilder builder = new GLFrameBuffer.FrameBufferBuilder(width, height);
        builder.addBasicColorTextureAttachment(Pixmap.Format.RGBA8888);
        builder.addDepthRenderBuffer(0x81A6 /* GL_DEPTH_COMPONENT24 */);
        target = builder.build();
        target.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        picture = new TextureRegion(target.getColorBufferTexture());
        picture.flip(false, true);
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
        shadowShader.bind();
        shadowShader.setUniformMatrix("u_view", sun.combined);
        solid.render(shadowShader, GL20.GL_TRIANGLES);
        shadow.end();
    }

    /** Abre o quadro: céu pronto e o programa dos materiais ligado com luz, cores e câmera. */
    void begin(Camera camera, float night, float time, float fill, Color shirt, Color trim, float flood, Texture crest) {
        GL20 gl = Gdx.gl20;
        target.begin();
        gl.glClearColor(0f, 0f, 0f, 1f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        gl.glDepthMask(false);
        skyShader.bind();
        skyShader.setUniformf("u_night", night);
        sky.render(skyShader, GL20.GL_TRIANGLE_FAN);
        gl.glDepthMask(true);

        shader.bind();
        blank.bind(2);
        shadow.getColorBufferTexture().bind(1);
        (crest == null ? blank : crest).bind(0);
        shader.setUniformi("u_crest", 0);
        shader.setUniformi("u_shadow", 1);
        shader.setUniformi("u_cast", 2);
        shader.setUniformf("u_castArea", 0f, 0f, 0f, 0f);
        shader.setUniformf("u_castWeight", 0f, 0f, 0f, 0f);
        shader.setUniformf("u_party", 0f);
        shader.setUniformf("u_texel", 1f / SHADOW_SIZE);
        shader.setUniformMatrix("u_view", camera.combined);
        shader.setUniformMatrix("u_light", sun.combined);
        shader.setUniformf("u_eye", camera.position);
        shader.setUniformf("u_sun", SUN);
        shader.setUniformf("u_night", night);
        shader.setUniformf("u_time", time);
        shader.setUniformf("u_fill", fill);
        shader.setUniformf("u_shirt", shirt.r, shirt.g, shirt.b);
        shader.setUniformf("u_trim", trim.r, trim.g, trim.b);
        shader.setUniformf("u_flood", flood);
        shader.setUniformf("u_ghost", 0f);
        shader.setUniformf("u_mark", 0f);
    }

    /** Fecha o quadro e devolve o desenho à interface. */
    void end(Stage stage) {
        target.end();
        GL20 gl = Gdx.gl20;
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glDisable(GL20.GL_BLEND);
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        stage.getViewport().apply();
    }

    @Override public void dispose() {
        shader.dispose();
        shadowShader.dispose();
        skyShader.dispose();
        shadow.dispose();
        sky.dispose();
        blank.dispose();
        if (target != null) target.dispose();
        target = null;
        picture = null;
    }
}
