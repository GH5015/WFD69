package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;

import java.util.Map;
import java.util.WeakHashMap;

/** Explicações sob demanda para indicadores compactos das telas de gestão. */
public final class InfoTooltips {
    private static final Map<Skin, TextTooltip.TextTooltipStyle> STYLES = new WeakHashMap<>();

    private InfoTooltips() {
    }

    public static <T extends Actor> T attach(T actor, Skin skin, String title, String value, String... factors) {
        if (actor == null || skin == null) return actor;
        StringBuilder description = new StringBuilder(title);
        if (value != null && !value.isEmpty()) description.append("\n").append(value);
        if (factors != null && factors.length > 0) {
            description.append("\n\nConsidera:");
            for (String factor : factors) description.append("\n• ").append(factor);
        }
        actor.addListener(new TextTooltip(description.toString(), style(skin)));
        return actor;
    }

    private static synchronized TextTooltip.TextTooltipStyle style(Skin skin) {
        TextTooltip.TextTooltipStyle cached = STYLES.get(skin);
        if (cached != null) return cached;
        Label.LabelStyle label = new Label.LabelStyle(skin.get(Label.LabelStyle.class));
        label.fontColor = Color.WHITE;
        TextTooltip.TextTooltipStyle created = new TextTooltip.TextTooltipStyle(
            label,
            StyleFactory.createRoundedPanel(Color.valueOf("102019"), StyleFactory.DARK_GOLD)
        );
        created.wrapWidth = 390f;
        STYLES.put(skin, created);
        return created;
    }
}
