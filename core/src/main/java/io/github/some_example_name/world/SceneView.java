package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.GLFrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Janela 3D dentro da tela: arrastar gira, a roda aproxima e o clique escolhe um ponto da maquete.
 * A cena é desenhada numa textura própria, com o dobro da resolução para suavizar as bordas.
 */
public final class SceneView extends WidgetGroup implements Disposable {
    public interface Picker { void picked(String id); }

    private static final int SHADOW_SIZE = 2048, MAX_WIDTH = 2400;
    private static final float FIELD_OF_VIEW = 30f, DRAG_LIMIT = 6f;
    private static final Vector3 SUN = new Vector3(-.46f, .74f, .49f).nor();

    private final Skin skin;
    private final Table toolbar = new Table();
    private final Map<Scene.Hotspot, Table> tags = new LinkedHashMap<>();
    private final Drawable glow = StyleFactory.createGlow(), frame = StyleFactory.createRoundedPanel(new Color(0f, 0f, 0f, 0f), StyleFactory.BORDER_SOFT);
    private final PerspectiveCamera camera = new PerspectiveCamera(FIELD_OF_VIEW, 1f, 1f);
    private final OrthographicCamera sun = new OrthographicCamera();
    private final Vector3 focus = new Vector3(), focusTarget = new Vector3(), projected = new Vector3();
    private final Vector2 corner = new Vector2(), opposite = new Vector2();
    private final Color shirt = new Color(Color.WHITE), trim = new Color(Color.GRAY);

    private ShaderProgram shader, shadowShader, skyShader;
    private Mesh solid, ghost, sky;
    private FrameBuffer target, shadow;
    private TextureRegion picture;
    private Texture crest, blank;
    private Scene scene;
    private Object signature;
    private Picker picker;
    private String selected, hovered;
    private boolean broken, night, spinning = true, inside, dirty = true, shadowDirty;
    private float yaw, pitch, distance, yawTarget, pitchTarget, distanceTarget;
    private float nightLevel, fill = .7f, time, idle, spinSpeed, dragged;
    private int frames, slowFrames;
    /** Pontos desenhados por ponto da tela; cai quando a placa de vídeo não acompanha. */
    private float quality = 2f;
    private TextButton lightButton, spinButton, insideButton;

    public SceneView(Skin skin) {
        this.skin = skin;
        setTouchable(Touchable.enabled);
        addListener(new Controls());
        toolbar.bottom().left();
        addActor(toolbar);
        try {
            shader = compile(SceneShaders.VERTEX, SceneShaders.FRAGMENT);
            shadowShader = compile(SceneShaders.SHADOW_VERTEX, SceneShaders.SHADOW_FRAGMENT);
            skyShader = compile(SceneShaders.SKY_VERTEX, SceneShaders.SKY_FRAGMENT);
            shadow = new FrameBuffer(Pixmap.Format.RGBA8888, SHADOW_SIZE, SHADOW_SIZE, true);
            shadow.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            sky = new Mesh(true, 4, 0, new VertexAttribute(com.badlogic.gdx.graphics.VertexAttributes.Usage.Position, 2, "a_position"));
            sky.setVertices(new float[]{-1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f});
            Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            blank = new Texture(pixel);
            pixel.dispose();
        } catch (RuntimeException problem) { fail(problem); }
    }

    private static ShaderProgram compile(String vertex, String fragment) {
        ShaderProgram program = new ShaderProgram(vertex, fragment);
        if (!program.isCompiled()) throw new GdxRuntimeException(program.getLog());
        return program;
    }

    /** Placa de vídeo sem suporte: o restante da tela continua funcionando. */
    private void fail(RuntimeException problem) {
        broken = true;
        Gdx.app.error("SceneView", "A maquete 3D não pôde ser desenhada", problem);
        toolbar.clear();
        toolbar.add(ScreenUI.createSubtitle(skin, "Esta placa de vídeo não conseguiu desenhar a maquete.")).pad(16f);
    }

    public boolean isBroken() { return broken; }
    public Scene getScene() { return scene; }
    public String getSelected() { return selected; }
    public float getYaw() { return yaw; }
    public float getDistance() { return distance; }
    public boolean isNight() { return night; }

    public void setPicker(Picker picker) { this.picker = picker; }

    /** Cores, escudo e ocupação média (0 a 1) das arquibancadas. */
    public void setClub(Color shirt, Color trim, Texture crest, float fill) {
        this.shirt.set(shirt);
        this.trim.set(trim);
        this.crest = crest;
        this.fill = MathUtils.clamp(fill, 0f, 1f);
        dirty = true;
    }

    public interface Builder { Scene build(); }

    /** Só remonta a maquete quando a descrição mudou; a câmera fica onde estava. */
    public void show(Object description, Builder builder) {
        if (description.equals(signature)) return;
        signature = description;
        Scene next = builder.build();
        boolean first = scene == null;
        scene = next;
        if (!broken) {
            try {
                disposeMeshes();
                solid = next.solid.build();
                if (!next.ghost.isEmpty()) ghost = next.ghost.build();
            } catch (RuntimeException problem) { fail(problem); }
        }
        shadowDirty = dirty = true;
        rebuildTags();
        if (first) {
            buildToolbar();
            reset();
            snap();
            if (Motion.isEnabled()) { distance *= 1.22f; yaw -= 26f; }
        } else if (!inside) distanceTarget = Math.min(distanceTarget, farthest());
    }

    private float farthest() { return scene.homeDistance * 1.3f; }

    private void buildToolbar() {
        toolbar.clear();
        if (broken) { toolbar.add(ScreenUI.createSubtitle(skin, "Esta placa de vídeo não conseguiu desenhar a maquete.")).pad(16f); return; }
        toolbar.pad(12f);
        button("scene-reset", "VISÃO GERAL", new Runnable() { @Override public void run() { reset(); } });
        if (scene.insideDistance > 0f) insideButton = button("scene-inside", "DA ARQUIBANCADA", new Runnable() { @Override public void run() { lookInside(); } });
        lightButton = button("scene-light", "NOITE", new Runnable() { @Override public void run() { setNight(!night); } });
        spinButton = button("scene-spin", "GIRAR", new Runnable() { @Override public void run() { spinning = !spinning; idle = spinning ? 99f : 0f; refreshToolbar(); } });
        if (!Motion.isEnabled()) spinning = false;
        refreshToolbar();
    }

    private TextButton button(String name, String text, final Runnable action) {
        TextButton button = ScreenUI.createInteractiveButton(text, skin);
        button.setName(name);
        button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.addListener(new ClickListener() { @Override public void clicked(InputEvent event, float x, float y) { action.run(); } });
        toolbar.add(button).height(36f).minWidth(96f).padRight(6f);
        return button;
    }

    private void refreshToolbar() {
        if (lightButton == null) return;
        lightButton.setText(night ? "DIA" : "NOITE");
        ScreenUI.setSelected(spinButton, spinning);
        if (insideButton != null) ScreenUI.setSelected(insideButton, inside);
    }

    // ---------------------------------------------------------------- câmera

    public void reset() {
        if (scene == null) return;
        inside = false;
        yawTarget = nearestTurn(scene.homeYaw);
        pitchTarget = scene.homePitch;
        distanceTarget = scene.homeDistance;
        focusTarget.set(scene.homeTarget);
        refreshToolbar();
        moved();
    }

    /** Leva a câmera para dentro do estádio, na altura de quem está sentado. */
    public void lookInside() {
        if (scene == null || scene.insideDistance <= 0f) return;
        inside = true;
        yawTarget = nearestTurn(0f);
        pitchTarget = scene.insidePitch;
        distanceTarget = scene.insideDistance;
        focusTarget.set(0f, 5f, 0f);
        refreshToolbar();
        moved();
    }

    public void setNight(boolean night) {
        this.night = night;
        if (!Motion.isEnabled()) nightLevel = night ? 1f : 0f;
        refreshToolbar();
        dirty = true;
    }

    /** Destaca um ponto da maquete; com {@code travel} a câmera se aproxima dele. */
    public void select(String id, boolean travel) {
        selected = id;
        dirty = true;
        styleTags();
        Scene.Hotspot spot = scene == null || id == null ? null : scene.hotspot(id);
        if (spot == null || !travel) return;
        inside = false;
        BoundingBox area = spot.areas.first();
        area.getCenter(focusTarget);
        focusTarget.y = Math.min(focusTarget.y, 8f);
        focusTarget.lerp(scene.homeTarget, .30f);
        distanceTarget = scene.homeDistance * .74f;
        pitchTarget = scene.homePitch;
        refreshToolbar();
        moved();
    }

    private float nearestTurn(float angle) { return angle + 360f * Math.round((yaw - angle) / 360f); }

    private void moved() {
        idle = 0f;
        dirty = true;
        if (!Motion.isEnabled()) snap();
    }

    private void snap() {
        yaw = yawTarget; pitch = pitchTarget; distance = distanceTarget;
        focus.set(focusTarget);
    }

    private void orbit(float turn, float lift) {
        yawTarget += turn;
        pitchTarget = MathUtils.clamp(pitchTarget + lift, 9f, 84f);
        moved();
    }

    private void zoom(float factor) {
        distanceTarget = MathUtils.clamp(distanceTarget * factor, scene.nearest, farthest());
        if (inside && distanceTarget > scene.insideDistance * 1.25f) { inside = false; pitchTarget = Math.max(pitchTarget, 24f); refreshToolbar(); }
        moved();
    }

    @Override public void act(float delta) {
        super.act(delta);
        if (scene == null || broken || getStage() == null) return;
        boolean motion = Motion.isEnabled();
        float step = motion ? 1f - (float) Math.exp(-delta * 6f) : 1f;
        idle += delta;
        boolean spin = motion && spinning && idle > 3f && hovered == null;
        spinSpeed = MathUtils.lerp(spinSpeed, spin ? 5f : 0f, Math.min(1f, delta * 1.5f));
        if (motion) { yawTarget += spinSpeed * delta; time += delta; }
        float before = yaw + pitch * 7f + distance + focus.x + focus.z;
        yaw = MathUtils.lerp(yaw, yawTarget, step);
        pitch = MathUtils.lerp(pitch, pitchTarget, step);
        distance = MathUtils.lerp(distance, distanceTarget, step);
        focus.lerp(focusTarget, step);
        float light = nightLevel;
        nightLevel = motion ? MathUtils.clamp(nightLevel + (night ? delta : -delta) * 1.6f, 0f, 1f) : night ? 1f : 0f;
        boolean changed = Math.abs(before - (yaw + pitch * 7f + distance + focus.x + focus.z)) > .0005f || light != nightLevel;
        slowFrames = delta > .030f ? slowFrames + 1 : Math.max(0, slowFrames - 2);
        if (slowFrames > 45 && quality > 1f) { quality -= .5f; slowFrames = 0; }
        placeCamera();
        // parada, a cena só precisa de metade dos quadros para a torcida se mexer
        if (dirty || changed || motion && ++frames % 2 == 0) {
            try { render(); dirty = false; } catch (RuntimeException problem) { fail(problem); }
        }
        placeTags();
    }

    private void placeCamera() {
        float lift = pitch;
        for (int i = 0; i < 40; i++) {
            float flat = MathUtils.cosDeg(lift) * distance;
            camera.position.set(focus.x + MathUtils.sinDeg(yaw) * flat, focus.y + MathUtils.sinDeg(lift) * distance, focus.z + MathUtils.cosDeg(yaw) * flat);
            if (camera.position.y >= scene.heightAt(camera.position.x, camera.position.z) || lift >= 86f) break;
            lift += 1.5f;
        }
        camera.up.set(0f, 1f, 0f);
        camera.direction.set(focus).sub(camera.position).nor();
        camera.viewportWidth = Math.max(1f, getWidth());
        camera.viewportHeight = Math.max(1f, getHeight());
        // em janelas estreitas o campo de visão abre para a base caber na largura
        float aspect = camera.viewportWidth / camera.viewportHeight;
        camera.fieldOfView = aspect >= 1.6f ? FIELD_OF_VIEW
            : 2f * MathUtils.atan2(MathUtils.sinDeg(FIELD_OF_VIEW / 2f) / MathUtils.cosDeg(FIELD_OF_VIEW / 2f) * 1.6f / aspect, 1f) * MathUtils.radiansToDegrees;
        camera.near = MathUtils.clamp(distance - scene.radius * 1.6f, 2f, 200f);
        camera.far = distance + scene.radius * 2.4f + 60f;
        camera.update();
    }

    // ---------------------------------------------------------------- desenho

    private void render() {
        localToStageCoordinates(corner.set(0f, 0f));
        localToStageCoordinates(opposite.set(getWidth(), getHeight()));
        float scale = getStage().getViewport().getScreenWidth() / Math.max(1f, getStage().getWidth())
            * Gdx.graphics.getBackBufferWidth() / Math.max(1f, Gdx.graphics.getWidth());
        int width = Math.round(Math.abs(opposite.x - corner.x) * scale * quality), height = Math.round(Math.abs(opposite.y - corner.y) * scale * quality);
        if (width < 8 || height < 8) return;
        if (width > MAX_WIDTH) { height = Math.round(height * (float) MAX_WIDTH / width); width = MAX_WIDTH; }
        if (target == null || target.getWidth() != width || target.getHeight() != height) {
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
        GL20 gl = Gdx.gl20;
        gl.glDisable(GL20.GL_SCISSOR_TEST);
        gl.glDisable(GL20.GL_CULL_FACE);
        gl.glEnable(GL20.GL_DEPTH_TEST);
        gl.glDepthFunc(GL20.GL_LEQUAL);
        gl.glDepthMask(true);
        gl.glDisable(GL20.GL_BLEND);
        if (shadowDirty) { drawShadow(gl); shadowDirty = false; }

        target.begin();
        gl.glClearColor(0f, 0f, 0f, 1f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        gl.glDepthMask(false);
        skyShader.bind();
        skyShader.setUniformf("u_night", nightLevel);
        sky.render(skyShader, GL20.GL_TRIANGLE_FAN);
        gl.glDepthMask(true);

        shader.bind();
        shadow.getColorBufferTexture().bind(1);
        (crest == null ? blank : crest).bind(0);
        shader.setUniformi("u_crest", 0);
        shader.setUniformi("u_shadow", 1);
        shader.setUniformf("u_texel", 1f / SHADOW_SIZE);
        shader.setUniformMatrix("u_view", camera.combined);
        shader.setUniformMatrix("u_light", sun.combined);
        shader.setUniformf("u_eye", camera.position);
        shader.setUniformf("u_sun", SUN);
        shader.setUniformf("u_night", nightLevel);
        shader.setUniformf("u_time", time);
        shader.setUniformf("u_fill", fill);
        shader.setUniformf("u_shirt", shirt.r, shirt.g, shirt.b);
        shader.setUniformf("u_trim", trim.r, trim.g, trim.b);
        shader.setUniformf("u_flood", scene.flood);
        shader.setUniformf("u_ghost", 0f);
        mark();
        solid.render(shader, GL20.GL_TRIANGLES);
        if (ghost != null) {
            gl.glEnable(GL20.GL_BLEND);
            gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            gl.glDepthMask(false);
            shader.setUniformf("u_ghost", 1f);
            ghost.render(shader, GL20.GL_TRIANGLES);
            gl.glDepthMask(true);
        }
        target.end();
        restore(gl);
    }

    /** O destaque acende só a área sob o cursor; o ponto escolhido já se distingue pelo rótulo. */
    private void mark() {
        Scene.Hotspot spot = hovered == null ? null : scene.hotspot(hovered);
        if (spot == null) { shader.setUniformf("u_mark", 0f); return; }
        BoundingBox all = new BoundingBox(spot.areas.first());
        for (BoundingBox area : spot.areas) all.ext(area);
        if (spot.areas.size > 1 && all.min.y < 1f) all.set(spot.areas.first());
        shader.setUniformf("u_markMin", all.min);
        shader.setUniformf("u_markMax", all.max);
        shader.setUniformf("u_mark", .20f + (Motion.isEnabled() ? .06f * MathUtils.sin(time * 4f) : 0f));
    }

    private void drawShadow(GL20 gl) {
        float reach = scene.radius * 1.12f;
        sun.viewportWidth = sun.viewportHeight = reach * 2f;
        sun.position.set(SUN).scl(400f);
        sun.direction.set(SUN).scl(-1f);
        sun.up.set(0f, 1f, 0f);
        sun.near = 400f - reach * 1.4f;
        sun.far = 400f + reach * 1.2f;
        sun.update();
        shadow.begin();
        gl.glClearColor(1f, 1f, 1f, 1f);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        shadowShader.bind();
        shadowShader.setUniformMatrix("u_view", sun.combined);
        solid.render(shadowShader, GL20.GL_TRIANGLES);
        shadow.end();
    }

    private void restore(GL20 gl) {
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glDisable(GL20.GL_BLEND);
        gl.glActiveTexture(GL20.GL_TEXTURE0);
        getStage().getViewport().apply();
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        float alpha = parentAlpha * getColor().a;
        if (picture != null && !broken) {
            batch.setColor(1f, 1f, 1f, alpha);
            batch.disableBlending();
            batch.draw(picture, getX(), getY(), getWidth(), getHeight());
            batch.enableBlending();
            if (nightLevel > 0f) drawLamps(batch, alpha);
        }
        batch.setColor(1f, 1f, 1f, alpha);
        frame.draw(batch, getX(), getY(), getWidth(), getHeight());
        super.draw(batch, parentAlpha);
    }

    /** Halo dos refletores, por cima da imagem pronta. */
    private void drawLamps(Batch batch, float alpha) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (Vector3 lamp : scene.lamps) {
            if (!project(lamp)) continue;
            float size = MathUtils.clamp((scene.lamps.size > 8 ? 19000f : 42000f) / camera.position.dst(lamp), 14f, 260f), half = size / 2f;
            if (projected.x < half || projected.y < half || projected.x > getWidth() - half || projected.y > getHeight() - half) continue;
            batch.setColor(1f, .95f, .78f, .50f * nightLevel * alpha);
            glow.draw(batch, getX() + projected.x - half, getY() + projected.y - half, size, size);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** Converte um ponto da maquete em coordenadas desta janela; falso quando está atrás da câmera. */
    private boolean project(Vector3 point) {
        projected.set(point).sub(camera.position);
        if (projected.dot(camera.direction) < camera.near) return false;
        projected.set(point).prj(camera.combined);
        projected.set((projected.x * .5f + .5f) * getWidth(), (projected.y * .5f + .5f) * getHeight(), projected.z);
        return true;
    }

    // ---------------------------------------------------------------- rótulos

    private void rebuildTags() {
        for (Table tag : tags.values()) tag.remove();
        tags.clear();
        for (final Scene.Hotspot spot : scene.hotspots) {
            Table tag = new Table();
            tag.setName("scene-tag-" + spot.id);
            tag.pad(5f, 12f, 5f, 12f);
            Label label = ScreenUI.createBoldValue(skin, spot.title, StyleFactory.TEXT_PRIMARY, Align.center);
            label.setFontScale(ScreenUI.TEXT_CAPTION);
            tag.add(label);
            tag.setTouchable(Touchable.enabled);
            tag.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { pick(spot.id); }
                @Override public void enter(InputEvent event, float x, float y, int pointer, Actor from) { super.enter(event, x, y, pointer, from); hover(spot.id); }
                @Override public void exit(InputEvent event, float x, float y, int pointer, Actor to) { super.exit(event, x, y, pointer, to); hover(null); }
            });
            tag.pack();
            tag.setVisible(false);
            tags.put(spot, tag);
            addActor(tag);
        }
        toolbar.toFront();
        styleTags();
    }

    private void styleTags() {
        for (Map.Entry<Scene.Hotspot, Table> entry : tags.entrySet()) {
            boolean active = entry.getKey().id.equals(selected), warm = entry.getKey().id.equals(hovered);
            entry.getValue().background(StyleFactory.createRoundedPanel(active ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP,
                active ? StyleFactory.GOLD : warm ? StyleFactory.SOFT_YELLOW : StyleFactory.BORDER_STRONG));
            ((Label) entry.getValue().getChildren().first()).setColor(active || warm ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY);
            entry.getValue().pad(5f, 12f, 5f, 12f);
        }
    }

    private void placeTags() {
        Table[] placed = new Table[tags.size()];
        int count = 0;
        for (Map.Entry<Scene.Hotspot, Table> entry : tags.entrySet()) {
            Table tag = entry.getValue();
            boolean visible = project(entry.getKey().anchor) && projected.x > 0f && projected.x < getWidth() && projected.y > 40f && projected.y < getHeight();
            tag.setVisible(visible);
            if (!visible) continue;
            float x = MathUtils.clamp(projected.x - tag.getWidth() / 2f, 10f, getWidth() - tag.getWidth() - 10f);
            float y = MathUtils.clamp(projected.y, 58f, getHeight() - tag.getHeight() - 10f);
            for (int i = 0; i < count; i++) {
                Table other = placed[i];
                if (x < other.getRight() + 6f && x + tag.getWidth() + 6f > other.getX() && y < other.getTop() + 4f && y + tag.getHeight() + 4f > other.getY()) {
                    y = other.getTop() + 6f;
                    i = -1;
                }
            }
            if (y + tag.getHeight() > getHeight() - 4f) { tag.setVisible(false); continue; }
            tag.setPosition(Math.round(x), Math.round(y));
            placed[count++] = tag;
        }
    }

    private void hover(String id) {
        if (id == null ? hovered == null : id.equals(hovered)) return;
        hovered = id;
        dirty = true;
        styleTags();
    }

    private void pick(String id) {
        if (id == null) return;
        selected = id;
        styleTags();
        moved();
        if (picker != null) picker.picked(id);
    }

    /** Ponto clicável mais próximo da câmera sob a coordenada local. */
    private String hitSpot(float x, float y) {
        if (scene == null || broken) return null;
        Ray ray = camera.getPickRay(x, getHeight() - y, 0f, 0f, getWidth(), getHeight());
        String best = null;
        float nearest = Float.MAX_VALUE;
        for (Scene.Hotspot spot : scene.hotspots) for (BoundingBox area : spot.areas) {
            if (!Intersector.intersectRayBounds(ray, area, projected)) continue;
            float d = projected.dst2(ray.origin);
            if (d < nearest) { nearest = d; best = spot.id; }
        }
        return best;
    }

    private final class Controls extends InputListener {
        private float lastX, lastY;

        @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            if (scene == null || broken || event.getTarget() != SceneView.this) return false;
            lastX = x; lastY = y; dragged = 0f;
            return true;
        }
        @Override public void touchDragged(InputEvent event, float x, float y, int pointer) {
            dragged += Math.abs(x - lastX) + Math.abs(y - lastY);
            if (dragged > DRAG_LIMIT) orbit((lastX - x) * .28f, (lastY - y) * .18f);
            lastX = x; lastY = y;
        }
        @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
            if (dragged <= DRAG_LIMIT) pick(hitSpot(x, y));
        }
        @Override public boolean mouseMoved(InputEvent event, float x, float y) {
            if (event.getTarget() == SceneView.this) hover(hitSpot(x, y));
            return false;
        }
        @Override public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
            if (pointer == -1 && (to == null || !to.isDescendantOf(SceneView.this))) hover(null);
        }
        @Override public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
            if (scene == null || broken || x < 0f || y < 0f || x > getWidth() || y > getHeight()) return false;
            zoom(amountY > 0f ? 1.10f : 1f / 1.10f);
            return true;
        }
    }

    @Override public Actor hit(float x, float y, boolean touchable) {
        Actor hit = super.hit(x, y, touchable);
        // o espaço vazio entre os botões continua servindo para girar
        return hit == toolbar ? this : hit;
    }

    @Override public void layout() {
        toolbar.setBounds(0f, 0f, getWidth(), 60f);
        toolbar.bottom().left();
        dirty = true;
    }

    @Override public float getMinWidth() { return 0f; }
    @Override public float getPrefWidth() { return 0f; }
    @Override public float getMinHeight() { return 0f; }
    @Override public float getPrefHeight() { return 0f; }

    private void disposeMeshes() {
        if (solid != null) solid.dispose();
        if (ghost != null) ghost.dispose();
        solid = ghost = null;
    }

    @Override public void dispose() {
        disposeMeshes();
        if (sky != null) sky.dispose();
        if (shader != null) shader.dispose();
        if (shadowShader != null) shadowShader.dispose();
        if (skyShader != null) skyShader.dispose();
        if (target != null) target.dispose();
        if (shadow != null) shadow.dispose();
        if (blank != null) blank.dispose();
        solid = ghost = sky = null;
        target = shadow = null;
        picture = null;
        broken = true;
    }
}
