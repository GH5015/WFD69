package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StageLights;
import io.github.some_example_name.utils.StyleFactory;

/** O que as duas telas da expansão têm em comum: o palco com refletores e as medidas pequenas. */
final class ExpansionStage {
    private ExpansionStage() { }

    /** Faixa do palco na cor do clube, com o escudo em marca-d'água, os refletores e o conteúdo por cima. */
    static Stack band(Club club, StageLights lights, Actor content) {
        Color base = new Color(StyleFactory.SURFACE_DEEP), border = StyleFactory.GOLD;
        if (club != null) {
            ClubColors colors = ClubColors.of(club);
            base.lerp(colors.shirt, .22f);
            border = colors.accent;
            lights.setTint(colors.accent);
        }
        Stack band = new Stack();
        band.add(new Image(StyleFactory.createRoundedPanel(base, border)));
        if (club != null) band.add(new ClubCrest(club).watermark(.06f));
        // Os fachos nascem acima da faixa; o recorte impede que vazem para a tela.
        Container<StageLights> clipped = new Container<>(lights).fill();
        clipped.setClip(true);
        band.add(clipped);
        band.add(content);
        return band;
    }

    /** Marcas pequenas: {@code filled} acesas de {@code total}. */
    static Table pips(int filled, int total, float width, Color color) {
        Table pips = new Table();
        for (int index = 0; index < total; index++) {
            pips.add(new Image(StyleFactory.createSolid(index < filled ? color : StyleFactory.TRACK)))
                .size(width, 7f).padRight(index < total - 1 ? 3f : 0f);
        }
        return pips;
    }

    /** Barra de uma medida de 0 a 1. */
    static Table bar(float share, float height, Color color) {
        Table track = new Table();
        track.background(StyleFactory.createSolid(StyleFactory.TRACK));
        track.left();
        track.add(new Image(StyleFactory.createSolid(color))).height(height)
            .width(Value.percentWidth(Math.max(0f, Math.min(1f, share)), track));
        return track;
    }

    static Label text(Skin skin, String value, float scale, Color color, int align) {
        Label label = ScreenUI.createBoldValue(skin, value, color, align);
        label.setFontScale(scale);
        label.setEllipsis(true);
        return label;
    }

    static Label title(Skin skin, String value, float scale, Color color) {
        Label label = new Label(value, skin, "font-title");
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.left);
        label.setEllipsis(true);
        return label;
    }

    /** GK, DEF, MEI ou ATA. */
    static String group(Player player) {
        String position = player.getPrimaryPosition().name();
        return "GK".equals(position) ? "GK" : position.endsWith("B") || "SW".equals(position) ? "DEF" : position.contains("M") ? "MEI" : "ATA";
    }
}
