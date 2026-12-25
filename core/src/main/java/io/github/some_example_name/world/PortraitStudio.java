package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/**
 * Estúdio de retratos: fotografa de frente o mesmo atleta que entra em campo nas cenas 3D,
 * com luz própria e fundo transparente.
 */
public final class PortraitStudio implements Disposable {
    private static final int SHADOW = 1024;
    private static final float REACH = .62f;
    private static final Vector3 KEY = new Vector3(-.52f, .62f, .80f).nor();

    private final AthleteCrew crew;
    private final Texture blank;
    private final FrameBuffer near;
    private final PerspectiveCamera camera = new PerspectiveCamera(15.5f, 1f, 1f);
    private final OrthographicCamera light = new OrthographicCamera(REACH * 2f, REACH * 2f);
    private final Vector3 focus = new Vector3();
    private FrameBuffer raw;

    /** Começa a esculpir o busto em segundo plano. */
    public static void prepare() { AthleteModel.prepareBust(); }
    public static boolean isReady() { return AthleteModel.isBustReady(); }

    public PortraitStudio() {
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        blank = new Texture(pixel);
        pixel.dispose();
        crew = AthleteCrew.studio(blank);
        near = new FrameBuffer(Pixmap.Format.RGBA8888, SHADOW, SHADOW, true);
        near.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
    }

    /** Um atleta parado, de frente para a câmera; quem chama preenche a aparência e o uniforme. */
    public static PitchCast.Figure model() {
        PitchCast.Figure figure = new PitchCast.Figure();
        figure.visible = true;
        for (int side : new int[]{PitchCast.OUT_L, PitchCast.OUT_R}) figure.pose[side] = 11f;
        figure.pose[PitchCast.LEAN] = 1f;
        return figure;
    }

    /**
     * Fotografa com o dobro do tamanho pedido, para o contorno sair liso ao reduzir.
     * A textura é do estúdio e vale até a próxima foto.
     */
    public Texture shoot(PitchCast.Figure figure, int size, boolean close) {
        int side = size * 2;
        if (raw == null || raw.getWidth() != side) {
            if (raw != null) raw.dispose();
            raw = new FrameBuffer(Pixmap.Format.RGBA8888, side, side, true);
        }
        float height = figure.height;
        figure.height = 1f;
        figure.x = figure.z = 0f;
        crew.clear();
        crew.add(figure, 1f, true);
        crew.focus(0f, close ? 1.655f : 1.642f, 0f, focus);
        light.direction.set(KEY).scl(-1f);
        light.position.set(focus).mulAdd(KEY, 4f);
        light.up.set(0f, 1f, 0f);
        light.near = 3f;
        light.far = 5f;
        light.update();
        camera.position.set(focus).add(0f, .012f, 1.42f);
        camera.direction.set(focus).sub(camera.position).nor();
        camera.fieldOfView = close ? 11.8f : 15.5f;
        camera.up.set(0f, 1f, 0f);
        camera.near = .5f;
        camera.far = 4f;
        camera.update();

        GL20 gl = Gdx.gl20;
        SceneCanvas.solidState();
        near.begin();
        gl.glClearColor(1f, 1f, 1f, 1f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        crew.shadow(light.combined, 9f);
        near.end();
        raw.begin();
        gl.glClearColor(0f, 0f, 0f, 0f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        crew.portrait(camera.combined, camera.position, KEY, light.combined, REACH * 2f, near.getColorBufferTexture(), size > 200 ? 22 : 10);
        raw.end();
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
        figure.height = height;
        return raw.getColorBufferTexture();
    }

    @Override public void dispose() {
        crew.dispose();
        blank.dispose();
        near.dispose();
        if (raw != null) raw.dispose();
        raw = null;
    }
}
