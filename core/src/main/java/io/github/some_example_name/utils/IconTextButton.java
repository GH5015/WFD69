package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;

import java.util.HashMap;
import java.util.Map;

/** Botão de ação com ícone, mantendo o estilo visual do Skin. */
public final class IconTextButton {
    private static final Map<String, Texture> ICONS = new HashMap<>();

    private IconTextButton() {}

    public static ImageTextButton create(String text, Skin skin, String iconPath) {
        TextButton.TextButtonStyle base = skin.get("default", TextButton.TextButtonStyle.class);
        ImageTextButton.ImageTextButtonStyle style = new ImageTextButton.ImageTextButtonStyle(base);
        TextureRegionDrawable icon = icon(iconPath);
        style.imageUp = icon.tint(StyleFactory.SOFT_YELLOW);
        style.imageOver = icon.tint(StyleFactory.TEXT_PRIMARY);
        style.imageDown = style.imageUp;
        style.imageDisabled = icon.tint(StyleFactory.TEXT_DISABLED);
        ImageTextButton button = new AdaptiveImageTextButton(text, style);
        button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.padLeft(14f);
        button.padRight(18f);
        return button;
    }

    /** Ícone compartilhado; quem chama escolhe a cor com {@code tint}. */
    public static TextureRegionDrawable icon(String iconPath) {
        Texture texture = ICONS.get(iconPath);
        if (texture == null) {
            try {
                texture = ScreenUI.loadTintableIcon(iconPath);
            } catch (Exception e) {
                texture = new Texture(Gdx.files.internal("libgdx.png"));
            }
            ICONS.put(iconPath, texture);
        }
        return new TextureRegionDrawable(texture);
    }

    public static void dispose() {
        for (Texture texture : ICONS.values()) texture.dispose();
        ICONS.clear();
    }
}
