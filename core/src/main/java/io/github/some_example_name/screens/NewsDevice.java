package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.utils.Disposable;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aparelho em que a edição aparece. A moldura tem a tela vazada e fica por
 * cima do conteúdo; as medidas vêm de tools/noticias/aparelhos.html.
 */
abstract class NewsDevice extends WidgetGroup implements Disposable {
    protected final Main game;
    protected final NewsEdition edition;
    /** Área útil da tela, já recortada. */
    protected final NewsSheet screen;
    private final Group body = new Group();
    private final float designWidth, designHeight;
    private final Clip clip;
    private final List<NewsSheet> blocks = new ArrayList<>();
    private final List<Disposable> resources = new ArrayList<>();
    private final Map<Club, Texture> crests = new HashMap<>();
    private int current;

    NewsDevice(Main game, NewsEdition edition, String frame, float width, float height,
               float x, float top, float screenWidth, float screenHeight) {
        this.game = game;
        this.edition = edition;
        designWidth = width;
        designHeight = height;
        setName("news-device");
        body.setSize(width, height);
        clip = new Clip();
        // Uma folga entra por baixo da moldura, porque o vidro de tubo é abaulado.
        clip.setBounds(x - 16f, height - top - screenHeight - 16f, screenWidth + 32f, screenHeight + 32f);
        screen = new NewsSheet(game, screenWidth, screenHeight);
        screen.setPosition(16f, 16f);
        clip.addActor(screen);
        body.addActor(clip);
        Image cover = new Image(texture("noticias/" + frame + ".png"));
        cover.setSize(width, height);
        cover.setTouchable(Touchable.disabled);
        body.addActor(cover);
        addActor(body);
    }

    abstract GameAudio.Cue cue();
    abstract String hint();

    /** Primeiro quadro já ligado; só é chamado com animações ativas. */
    abstract void turnOn();

    ScrollPane getScroll() { return null; }

    protected void backdrop(Color color) {
        Image image = new Image(StyleFactory.createSolid(color));
        image.setBounds(0f, 0f, clip.getWidth(), clip.getHeight());
        clip.addActorAt(0, image);
    }

    // ---- blocos: um de cada vez na tela ----

    protected NewsSheet addBlock(String name) {
        NewsSheet block = new NewsSheet(game, screen.getWidth(), screen.getHeight());
        block.setName(name);
        block.setVisible(blocks.isEmpty());
        block.setTouchable(Touchable.childrenOnly);
        blocks.add(block);
        screen.addActor(block);
        return block;
    }

    int getBlockCount() { return blocks.size(); }
    int getCurrentBlock() { return current; }

    void step(int direction) {
        if (blocks.size() > 1) showBlock((current + direction + blocks.size()) % blocks.size());
    }

    void showBlock(int index) {
        if (index == current) return;
        blocks.get(current).setVisible(false);
        current = index;
        NewsSheet block = blocks.get(index);
        block.setVisible(true);
        blockShown(block);
    }

    protected void blockShown(NewsSheet block) { }

    // ---- recursos, liberados com o diálogo ----

    protected <T extends Disposable> T own(T resource) { resources.add(resource); return resource; }

    protected Texture texture(String path) {
        Texture texture = own(new Texture(Gdx.files.internal(path)));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    /** Escudo do clube, ou null se a arte não existir. */
    protected Image crest(Club club) {
        if (club == null || club.getLogoPath() == null || club.getLogoPath().isEmpty()) return null;
        if (!crests.containsKey(club)) {
            Texture texture = null;
            try {
                texture = ClubLogoAssets.load(club.getLogoPath());
                if (texture != null) own(texture);
            } catch (RuntimeException missing) {
                Gdx.app.error("WFL-NOTICIAS", "Escudo indisponível: " + club.getLogoPath(), missing);
            }
            crests.put(club, texture);
        }
        Texture texture = crests.get(club);
        if (texture == null) return null;
        Image image = new Image(texture);
        image.setScaling(com.badlogic.gdx.utils.Scaling.fit);
        return image;
    }

    @Override public void dispose() {
        for (Disposable resource : resources) resource.dispose();
        resources.clear();
    }

    // ---- entradas comuns ----

    /** Tubo ligando: um risco de luz que se abre até encher a tela. */
    protected void warmUp() {
        screen.setOrigin(screen.getWidth() / 2f, screen.getHeight() / 2f);
        screen.setScale(1f, 0.006f);
        screen.addAction(Actions.sequence(Actions.delay(0.30f), Actions.scaleTo(1f, 1f, 0.32f, Interpolation.pow3Out)));
        Image flash = new Image(StyleFactory.createSolid(Color.WHITE));
        flash.setTouchable(Touchable.disabled);
        flash.setSize(screen.getWidth(), screen.getHeight());
        flash.addAction(Actions.sequence(Actions.delay(0.36f), Actions.fadeOut(0.45f), Actions.removeActor()));
        screen.addActor(flash);
    }

    protected static void enter(Actor actor, float delay, float fromX) {
        if (!Motion.isEnabled()) return;
        float x = actor.getX();
        actor.setX(x + fromX);
        actor.addAction(Actions.sequence(Actions.delay(delay), Actions.moveTo(x, actor.getY(), 0.34f, Interpolation.pow3Out)));
        Motion.reveal(actor, delay);
    }

    /** Escala que faz o aparelho caber no espaço dado. */
    float fit(float width, float height) { return Math.min(width / designWidth, height / designHeight); }
    float getDesignWidth() { return designWidth; }
    float getDesignHeight() { return designHeight; }

    @Override public float getPrefWidth() { return designWidth; }
    @Override public float getPrefHeight() { return designHeight; }
    @Override public void layout() { body.setScale(getWidth() / designWidth, getHeight() / designHeight); }

    private static final class Clip extends Group {
        @Override public void draw(Batch batch, float parentAlpha) {
            applyTransform(batch, computeTransform());
            batch.flush();
            if (clipBegin(0f, 0f, getWidth(), getHeight())) {
                drawChildren(batch, parentAlpha);
                batch.flush();
                clipEnd();
            }
            resetTransform(batch);
        }
    }
}
