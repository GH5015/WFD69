package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Disposable;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Um estádio 3D como cenário: a câmera passeia sozinha e a tela só escolhe os planos.
 * Com as animações reduzidas é uma foto; sem suporte da placa de vídeo, fica o fundo liso.
 */
public final class StadiumBackdrop extends Widget implements Disposable {
    private static final float SWAY = 6.5f;
    private float sway;
    private static final int MAX_WIDTH = 1920;
    private static final float FIELD_OF_VIEW = 34f;
    private static Texture fade, sideFade;

    private final Color shirt = new Color(Color.WHITE), trim = new Color(Color.DARK_GRAY), shade = new Color(StyleFactory.BACKDROP_EDGE);
    private final PerspectiveCamera camera = new PerspectiveCamera(FIELD_OF_VIEW, 1f, 1f);
    private final Vector3 focus = new Vector3(), side = new Vector3(), projected = new Vector3();
    private final Vector2 corner = new Vector2(), opposite = new Vector2();
    private final Drawable glow = StyleFactory.createGlow(), solid = StyleFactory.createSolid(Color.WHITE);

    private SceneCanvas canvas;
    /** Fotos de árvores já recebidas quando a sombra foi feita. */
    private int planted, photos;
    private Mesh mesh;
    private Scene scene;
    private boolean broken, night, dirty = true, shadowDirty, placed;
    private float fill = .7f, time, quality = 1f, darkness = .35f, edges = .85f, left, drift = 1.6f;
    private float yaw, pitch, reach, shift, lift, yawTo, pitchTo, reachTo, shiftTo, liftTo, pace = 1.1f;
    private int frames, slowFrames, warmUp;

    public StadiumBackdrop() {
        setTouchable(Touchable.disabled);
        try { canvas = new SceneCanvas(); } catch (RuntimeException problem) { fail(problem); }
    }

    private void fail(RuntimeException problem) {
        broken = true;
        Gdx.app.error("StadiumBackdrop", "O cenário 3D não pôde ser desenhado", problem);
    }

    /** Troca o estádio em cena; cores e ocupação (0 a 1) são as da torcida. */
    public StadiumBackdrop stadium(StadiumScene.Spec spec, float fill, boolean night) {
        shirt.set(spec.shirt);
        trim.set(spec.trim);
        if (canvas != null && spec.club != null) canvas.skySeed = spec.club.hashCode();
        this.fill = MathUtils.clamp(fill, 0f, 1f);
        this.night = night;
        if (broken) return this;
        try {
            scene = new StadiumScene(spec);
            if (mesh != null) mesh.dispose();
            mesh = scene.solid.build();
            shadowDirty = dirty = true;
        } catch (RuntimeException problem) { fail(problem); }
        return this;
    }

    /** Quanto escurecer a imagem toda e as bordas, para o texto por cima continuar legível. */
    public StadiumBackdrop dim(float darkness, float edges) {
        this.darkness = darkness;
        this.edges = edges;
        return this;
    }

    /** Sombra que entra pela esquerda, para o texto que fica sobre o gramado. */
    public StadiumBackdrop shadeLeft(float strength) {
        left = strength;
        return this;
    }

    /**
     * Novo plano. {@code reach} é a distância em relação ao enquadramento inteiro (0,3 já entra no
     * estádio); {@code shift} e {@code lift} deslocam o estádio na tela, em fração da largura e da altura.
     */
    public StadiumBackdrop shot(float yaw, float pitch, float reach, float shift, float lift) {
        yawTo = yaw + 360f * Math.round((this.yaw - yaw) / 360f);
        sway = 0f;
        pitchTo = pitch; reachTo = reach; shiftTo = shift; liftTo = lift;
        if (!placed || !Motion.isEnabled()) cut();
        dirty = true;
        return this;
    }

    /** Vai direto ao plano pedido, sem o movimento. */
    public StadiumBackdrop cut() {
        yaw = yawTo; pitch = pitchTo; reach = reachTo; shift = shiftTo; lift = liftTo;
        placed = dirty = true;
        return this;
    }

    /** Ritmo da câmera até o plano e o balanço lento, em graus por segundo, em torno dele. */
    public StadiumBackdrop pace(float pace, float drift) {
        this.pace = pace;
        this.drift = drift;
        return this;
    }

    public boolean isBroken() { return broken; }

    @Override public void act(float delta) {
        super.act(delta);
        if (broken || scene == null || getStage() == null || getWidth() < 2f) return;
        boolean motion = Motion.isEnabled();
        // O primeiro quadro carrega a malha e costuma demorar; ele não pode comer o movimento.
        delta = Math.min(delta, .05f);
        if (motion) {
            time += delta;
            // Vai e volta em torno do plano: um giro sem fim acabaria atrás de uma cobertura.
            sway += delta;
            yawTo += drift * MathUtils.cos(sway / SWAY) * delta;
            float step = 1f - (float) Math.exp(-delta * pace);
            yaw = MathUtils.lerp(yaw, yawTo, step);
            pitch = MathUtils.lerp(pitch, pitchTo, step);
            reach = MathUtils.lerp(reach, reachTo, step);
            shift = MathUtils.lerp(shift, shiftTo, step);
            lift = MathUtils.lerp(lift, liftTo, step);
        }
        // A placa que não acompanha perde nitidez primeiro e, por fim, quadros.
        if (++warmUp > 20) slowFrames = Gdx.graphics.getDeltaTime() > .030f ? slowFrames + 1 : Math.max(0, slowFrames - 2);
        if (slowFrames > 40 && quality > .5f) { quality -= .25f; slowFrames = 0; dirty = true; }
        int every = quality <= .5f ? 3 : 2, received = PhotoLibrary.receive();
        if (received != photos) { photos = received; dirty = true; }
        if (dirty || motion && ++frames % every == 0) {
            try { render(); dirty = false; } catch (RuntimeException problem) { fail(problem); }
        }
    }

    private void place() {
        float distance = scene.homeDistance * reach;
        camera.fieldOfView = FIELD_OF_VIEW;
        camera.viewportWidth = getWidth();
        camera.viewportHeight = getHeight();
        focus.set(scene.homeTarget);
        if (reach < .45f) focus.set(0f, 6f, 0f);
        float slope = pitch;
        for (int i = 0; i < 40; i++) {
            float flat = MathUtils.cosDeg(slope) * distance;
            camera.position.set(focus.x + MathUtils.sinDeg(yaw) * flat, focus.y + MathUtils.sinDeg(slope) * distance, focus.z + MathUtils.cosDeg(yaw) * flat);
            if (camera.position.y >= scene.heightAt(camera.position.x, camera.position.z) || slope >= 86f) break;
            slope += 1.5f;
        }
        camera.up.set(0f, 1f, 0f);
        camera.direction.set(focus).sub(camera.position).nor();
        // Andar com a câmera para o lado leva o estádio para o outro, sem distorcer.
        float tall = 2f * distance * (float) Math.tan(FIELD_OF_VIEW * MathUtils.degreesToRadians / 2f);
        side.set(camera.direction).crs(camera.up).nor();
        camera.position.mulAdd(side, -shift * tall * camera.viewportWidth / camera.viewportHeight);
        camera.position.y -= lift * tall;
        camera.near = MathUtils.clamp(Math.min(distance - scene.radius * 1.9f, (camera.position.y - SceneSurroundings.CLEARANCE) * .9f), 1.5f, 200f);
        camera.far = SceneSurroundings.FAR;
        camera.update();
    }

    private void render() {
        place();
        localToStageCoordinates(corner.set(0f, 0f));
        localToStageCoordinates(opposite.set(getWidth(), getHeight()));
        float scale = SceneCanvas.pixels(getStage()) * quality;
        int width = Math.round(Math.abs(opposite.x - corner.x) * scale), height = Math.round(Math.abs(opposite.y - corner.y) * scale);
        if (width < 8 || height < 8) return;
        if (width > MAX_WIDTH) { height = Math.round(height * (float) MAX_WIDTH / width); width = MAX_WIDTH; }
        canvas.resize(width, height);
        SceneCanvas.solidState();
        if (planted != PhotoLibrary.arrivals()) { planted = PhotoLibrary.arrivals(); shadowDirty = true; }
        if (shadowDirty) { canvas.drawShadow(mesh, scene.radius); canvas.drawSurroundings(mesh, SceneCanvas.CITY_SHADOW); shadowDirty = false; }
        canvas.hazeStart = scene.homeDistance * reach + scene.radius * .9f;
        canvas.reach = quality >= 1f ? 3.2f : 0f;
        canvas.frame(camera, night ? 1f : 0f, time, fill, shirt, trim, scene.flood, null);
        canvas.begin();
        mesh.render(canvas.shader, GL20.GL_TRIANGLES);
        canvas.end(getStage());
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float alpha = getColor().a * parentAlpha, x = getX(), y = getY(), w = getWidth(), h = getHeight();
        TextureRegion picture = canvas == null || broken ? null : canvas.picture();
        batch.setColor(shade.r, shade.g, shade.b, alpha);
        solid.draw(batch, x, y, w, h);
        if (picture != null) {
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(picture, x, y, w, h);
            if (night) lamps(batch, alpha);
        }
        batch.setColor(shade.r, shade.g, shade.b, darkness * alpha);
        solid.draw(batch, x, y, w, h);
        if (fade == null) { fade = gradient(false); sideFade = gradient(true); }
        batch.setColor(shade.r, shade.g, shade.b, edges * alpha);
        batch.draw(fade, x, y, w, h * .62f, 0f, 0f, 1f, 1f);
        batch.draw(fade, x, y + h * .74f, w, h * .26f, 0f, 1f, 1f, 0f);
        batch.setColor(shade.r, shade.g, shade.b, left * alpha);
        batch.draw(sideFade, x, y, w * .72f, h, 0f, 1f, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    private void lamps(Batch batch, float alpha) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (Vector3 lamp : scene.lamps) {
            projected.set(lamp).sub(camera.position);
            if (projected.dot(camera.direction) < camera.near) continue;
            projected.set(lamp).prj(camera.combined);
            float size = MathUtils.clamp((scene.lamps.size > 8 ? 26000f : 60000f) / camera.position.dst(lamp), 18f, 420f), half = size / 2f;
            float px = (projected.x * .5f + .5f) * getWidth(), py = (projected.y * .5f + .5f) * getHeight();
            if (px < half || py < half || px > getWidth() - half || py > getHeight() - half) continue;
            batch.setColor(1f, .95f, .78f, .50f * alpha);
            glow.draw(batch, getX() + px - half, getY() + py - half, size, size);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** Opaco no começo e transparente no fim, com a curva suave para não marcar uma linha. */
    private static Texture gradient(boolean sideways) {
        Pixmap pixels = new Pixmap(sideways ? 128 : 1, sideways ? 1 : 128, Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.None);
        for (int row = 0; row < 128; row++) {
            float t = 1f - row / 127f;
            pixels.drawPixel(sideways ? row : 0, sideways ? 0 : row, Color.rgba8888(1f, 1f, 1f, t * t * (3f - 2f * t)));
        }
        Texture texture = new Texture(pixels);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixels.dispose();
        return texture;
    }

    @Override public float getPrefWidth() { return 0f; }
    @Override public float getPrefHeight() { return 0f; }

    @Override public void dispose() {
        if (mesh != null) mesh.dispose();
        if (canvas != null) canvas.dispose();
        mesh = null;
        canvas = null;
        broken = true;
    }

    /** A textura do degradê é uma só para todos os cenários. */
    public static void disposeShared() {
        if (fade != null) { fade.dispose(); sideFade.dispose(); }
        fade = sideFade = null;
    }
}
