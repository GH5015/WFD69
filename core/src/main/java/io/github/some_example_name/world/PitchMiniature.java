package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.Disposable;

/**
 * Os atletas da cena 3D vistos do alto e com fundo transparente, para andarem sobre o
 * campo tático. A câmera não tem perspectiva: um metro mede o mesmo em qualquer canto, e
 * por isso o lugar do pé no desenho é exatamente a posição que o campo informa.
 */
public final class PitchMiniature implements Disposable {
    /** Inclinação da câmera em relação ao gramado, em graus. */
    private static final float TILT = 50f;
    /** Quanto um metro de gramado e um de altura ocupam na vertical da tela. */
    public static final float DEPTH = MathUtils.sinDeg(TILT), HEIGHT = MathUtils.cosDeg(TILT);
    private static final int MAX_WIDTH = 2560, SHADE = 1536;
    private static final Vector3 SUN = new Vector3(SceneCanvas.SUN).scl(4000f), LAMP = new Vector3(70f, 128f, 84f), OTHER_LAMP = new Vector3(-84f, 128f, 66f);

    private final PitchView view;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final TextureRegion men = new TextureRegion(), shade = new TextureRegion();
    private FrameBuffer target, floor;
    private Texture white;
    /** Pontos desenhados para cada ponto da tela; cai quando a placa não dá conta. */
    private float quality = 2f, time;
    private int slowFrames;
    private boolean ready, off;

    public PitchMiniature(PitchView view) { this.view = view; }

    /** Já existe um quadro para mostrar; falso faz o campo tático usar as fichas. */
    public boolean isReady() { return ready && !off && !view.isBroken(); }
    public boolean isOff() { return off || view.isBroken(); }
    public TextureRegion men() { return men; }
    /** Sombra deles no gramado: só a transparência importa. */
    public TextureRegion shade() { return shade; }

    /**
     * @param width largura da área, na unidade da interface
     * @param metre quantas unidades da interface mede um metro
     */
    public void draw(PitchCast cast, Stage stage, float width, float height, float metre, boolean night, float delta) {
        if (isOff() || view.crew == null || view.quality <= 0f || width < 8f || height < 8f) return;
        time += delta;
        slowFrames = Gdx.graphics.getDeltaTime() > .034f ? slowFrames + 1 : Math.max(0, slowFrames - 2);
        if (slowFrames > 45 && !PitchView.pinned) {
            slowFrames = 0;
            if (quality > 1f) quality -= .5f; else { off = true; return; }
        }
        try { paint(cast, stage, width, height, metre, night); ready = true; }
        catch (RuntimeException problem) {
            off = true;
            Gdx.app.error("PitchMiniature", "Os atletas em miniatura não puderam ser desenhados", problem);
        }
    }

    private void paint(PitchCast cast, Stage stage, float width, float height, float metre, boolean night) {
        prepare(width * SceneCanvas.pixels(stage) * quality, height / width);
        AthleteCrew crew = view.crew;
        crew.clear();
        view.moving.clear();
        for (PitchCast.Figure figure : cast.figures) if (figure.visible) crew.add(figure, 20f, true);
        for (PitchCast.Figure figure : cast.extras) if (figure.visible) crew.add(figure, 20f, true);
        crew.props(view.moving, time);
        view.moving.upload(view.actors);

        camera.viewportWidth = width / metre;
        camera.viewportHeight = height / metre;
        camera.direction.set(0f, -DEPTH, -HEIGHT);
        camera.up.set(0f, 1f, 0f);
        camera.position.set(0f, PitchCast.GROUND, 0f).mulAdd(camera.direction, -60f);
        camera.near = 1f;
        camera.far = 140f;
        camera.update();

        GL20 gl = Gdx.gl20;
        SceneCanvas.solidState();
        float reach = camera.viewportWidth * .52f;
        floor.begin();
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glClearColor(0f, 0f, 0f, 0f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        crew.cast(night ? LAMP : SUN, 0f, 0f, reach);
        if (night) crew.cast(OTHER_LAMP, 0f, 0f, reach);
        floor.end();
        float half = .5f * camera.viewportWidth / reach, deep = .5f * camera.viewportHeight / DEPTH / reach;
        shade.setRegion(floor.getColorBufferTexture());
        shade.setRegion(.5f - .5f * half, .5f - .5f * deep, .5f + .5f * half, .5f + .5f * deep);

        SceneCanvas.solidState();
        target.begin();
        gl.glClearColor(0f, 0f, 0f, 0f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        view.canvas.plain(camera, night ? 1f : 0f, time, white);
        if (view.moving.vertices() > 0) view.actors.render(view.canvas.shader, GL20.GL_TRIANGLES);
        crew.draw(view.canvas);
        target.end();
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
        stage.getViewport().apply();
        men.setRegion(target.getColorBufferTexture());
        men.flip(false, true);
    }

    private void prepare(float pixels, float shape) {
        int width = MathUtils.clamp(Math.round(pixels), 64, MAX_WIDTH), height = Math.max(32, Math.round(width * shape));
        if (white == null) {
            Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pixel.setColor(Color.WHITE);
            pixel.fill();
            white = new Texture(pixel);
            pixel.dispose();
            floor = new FrameBuffer(Pixmap.Format.RGBA8888, SHADE, SHADE, false);
            floor.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        if (target != null && target.getWidth() == width && target.getHeight() == height) return;
        if (target != null) target.dispose();
        target = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, true);
        target.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    @Override public void dispose() {
        if (target != null) target.dispose();
        if (floor != null) floor.dispose();
        if (white != null) white.dispose();
        target = floor = null;
        white = null;
        off = true;
    }
}
