package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.StyleFactory;

/** Área com medidas fixas de projeto, contadas a partir do topo, onde cada texto cabe no seu espaço. */
class NewsSheet extends Group {
    /** Fontes do jogo e a altura com que foram geradas. */
    enum Type {
        BODY("default", 28f), BOLD("font-bold", 31f), CONDENSED("font-heading", 37f), TITLE("font-title", 64f);
        final String style;
        final float size;
        Type(String style, float size) { this.style = style; this.size = size; }
    }

    protected final Main game;

    NewsSheet(Main game, float width, float height) {
        this.game = game;
        setSize(width, height);
    }

    Label text(String name, String text, Type type, float size, float minSize, Color color, int align,
               float x, float top, float width, float height) {
        return text(name, text, game.skin.get(type.style, Label.LabelStyle.class), size / type.size, minSize / type.size,
            color, align, x, top, width, height);
    }

    Label text(String name, String text, Label.LabelStyle style, float scale, float minScale, Color color, int align,
               float x, float top, float width, float height) {
        FittedLabel label = new FittedLabel(text, style, scale, minScale);
        label.setName(name);
        label.setColor(color);
        label.setAlignment(align);
        place(label, x, top, width, height);
        return label;
    }

    Image fill(Color color, float x, float top, float width, float height) {
        Image image = new Image(StyleFactory.createSolid(color));
        place(image, x, top, width, height);
        return image;
    }

    <T extends Actor> T place(T actor, float x, float top, float width, float height) {
        actor.setBounds(x, getHeight() - top - height, width, height);
        addActor(actor);
        return actor;
    }

    /** Altura que o texto ocupa na largura dada, para montar páginas que rolam. */
    float measure(String text, Type type, float size, float width) {
        Label label = new Label(text == null ? "" : text, game.skin.get(type.style, Label.LabelStyle.class));
        label.setFontScale(size / type.size);
        label.setWrap(true);
        label.setWidth(width);
        label.invalidate();
        return (float) Math.ceil(label.getPrefHeight()) + 2f;
    }

    /** Corta a sobra de baixo depois que a página foi preenchida. */
    void crop(float height) {
        float shift = height - getHeight();
        for (Actor child : getChildren()) child.moveBy(0f, shift);
        setHeight(height);
    }

    private static final class FittedLabel extends Label {
        private final float desiredScale, minimumScale;
        private final String fullText;
        private boolean fitting;
        FittedLabel(String text, LabelStyle style, float scale, float minScale) {
            super(text == null ? "" : text, style);
            desiredScale = scale;
            minimumScale = minScale;
            fullText = text == null ? "" : text;
            // A quebra de linha desalinha textos de um ou dois caracteres.
            setWrap(fullText.length() > 3);
        }
        @Override public void layout() {
            if (!fitting) {
                fitting = true;
                setEllipsis(null);
                setText(fullText);
                float scale = desiredScale;
                setFontScale(scale);
                while (getPrefHeight() > getHeight() && scale > minimumScale) {
                    scale = Math.max(minimumScale, scale - .025f);
                    setFontScale(scale);
                }
                if (getPrefHeight() > getHeight()) {
                    int low = 0, high = fullText.length();
                    while (low < high) {
                        int middle = (low + high + 1) / 2;
                        setText(fullText.substring(0, middle).trim() + "…");
                        if (getPrefHeight() <= getHeight()) low = middle;
                        else high = middle - 1;
                    }
                    int end = fullText.lastIndexOf(' ', low);
                    setText(fullText.substring(0, end > 0 ? end : low).trim() + "…");
                }
                fitting = false;
            }
            super.layout();
        }
    }
}
