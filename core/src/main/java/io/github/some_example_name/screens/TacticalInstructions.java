package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.engine.TacticalEngine;
import io.github.some_example_name.engine.TacticalModifiers;
import io.github.some_example_name.engine.TacticalPreset;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.function.Function;

/**
 * Presets, cinco controles e o efeito deles, atualizados enquanto se arrasta.
 * Os números do efeito são os mesmos multiplicadores que a partida usa.
 */
final class TacticalInstructions extends Table {
    private enum Control {
        TEMPO("RITMO", "Cadenciado", "Acelerado", Club::getTempo, Club::setTempo),
        MENTALITY("MENTALIDADE", "Defensiva", "Ofensiva", Club::getMentalityValue, Club::setMentalityValue),
        PASSING("PASSE", "Curto", "Longo", Club::getPassing, Club::setPassing),
        WIDTH("AMPLITUDE", "Pelo meio", "Pelos lados", Club::getWidth, Club::setWidth),
        PRESSURE("PRESSÃO", "Recuada", "Sufocante", Club::getPressure, Club::setPressure);

        final String title, low, high;
        final Function<Club, Float> getter;
        final java.util.function.BiConsumer<Club, Float> setter;
        Control(String title, String low, String high, Function<Club, Float> getter, java.util.function.BiConsumer<Club, Float> setter) {
            this.title = title; this.low = low; this.high = high; this.getter = getter; this.setter = setter;
        }
    }

    private final Skin skin;
    private final Club club;
    private final Slider[] sliders = new Slider[Control.values().length];
    private final Label[] levels = new Label[sliders.length];
    private final Table presets = new Table();
    private final Table readout = new Table();
    private final Label style;
    private final int presetColumns;
    private final Runnable onPreset;

    /** @param onPreset avisado quando um preset muda todos os controles de uma vez */
    TacticalInstructions(Skin skin, Club club, int presetColumns, Runnable onPreset) {
        this.skin = skin;
        this.club = club;
        this.presetColumns = presetColumns;
        this.onPreset = onPreset;
        top();
        Table heading = ScreenUI.createSubtlePanel();
        heading.pad(8f, 12f, 8f, 12f);
        heading.add(ScreenUI.createSubtitle(skin, "ESTILO DE JOGO")).padRight(12f);
        style = ScreenUI.createBoldValue(skin, "", StyleFactory.SOFT_YELLOW, Align.right);
        style.setEllipsis(true);
        heading.add(style).growX().minWidth(0f);
        add(heading).growX().padBottom(8f).row();

        presets.setName("tactics-presets");
        add(presets).growX().padBottom(8f).row();

        for (Control control : Control.values()) add(slider(control)).growX().padBottom(6f).row();
        add(readout).growX().padTop(2f);
        update();
    }

    private Table slider(final Control control) {
        final int index = control.ordinal();
        Table card = ScreenUI.createSubtlePanel();
        card.pad(7f, 12f, 7f, 12f);
        Table heading = new Table();
        heading.add(ScreenUI.createBoldValue(skin, control.title, StyleFactory.CREME_AGED, Align.left)).expandX().left();
        levels[index] = ScreenUI.createBoldValue(skin, "", StyleFactory.SOFT_YELLOW, Align.right);
        levels[index].setFontScale(ScreenUI.TEXT_BODY);
        heading.add(levels[index]).right();
        card.add(heading).growX().colspan(3).row();
        final Slider slider = ScreenUI.createPercentSlider(skin, 1);
        slider.setName("tactic-" + control.name());
        slider.setProgrammaticChangeEvents(false);
        slider.setValue(control.getter.apply(club));
        slider.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                control.setter.accept(club, slider.getValue());
                update();
            }
        });
        sliders[index] = slider;
        card.add(ScreenUI.createSubtitle(skin, control.low)).width(92f).left();
        card.add(slider).growX().minWidth(0f).height(30f).padLeft(8f).padRight(8f);
        Label high = ScreenUI.createSubtitle(skin, control.high);
        high.setAlignment(Align.right);
        card.add(high).width(92f).right();
        return card;
    }

    private void update() {
        for (Control control : Control.values()) {
            float value = control.getter.apply(club);
            levels[control.ordinal()].setText(TacticalEngine.interpretLevel(value) + "  " + Math.round(value));
            levels[control.ordinal()].setColor(value >= 90f ? ScreenUI.DANGER : value >= 75f ? ScreenUI.WARNING : StyleFactory.SOFT_YELLOW);
        }
        fillPresets();
        TacticalModifiers effect = TacticalEngine.calculateModifiers(
            club.getTempo(), club.getMentalityValue(), club.getPassing(), club.getWidth(), club.getPressure());
        style.setText(effect.detectedStyle);
        readout.clearChildren();
        tile("ATAQUE", effect.attackMultiplier, true);
        tile("DEFESA", effect.defenseMultiplier, true);
        tile("POSSE", effect.possessionMultiplier, true);
        readout.row();
        tile("CONTRA-ATAQUE", effect.counterAttackMultiplier, true);
        tile("DESGASTE", effect.fatigueMultiplier, false);
        tile("RISCO DE CARTÃO", effect.cardRiskMultiplier, false);
        readout.row();
        Label advice = ScreenUI.createSubtitle(skin, advice(effect));
        advice.setWrap(true);
        advice.setAlignment(Align.center);
        readout.add(advice).colspan(3).growX().minWidth(0f).minHeight(40f).padTop(2f);
    }

    private void tile(String name, double multiplier, boolean higherIsBetter) {
        int percent = (int) Math.round((multiplier - 1d) * 100d);
        boolean good = higherIsBetter ? percent > 0 : percent < 0;
        Color color = Math.abs(percent) < 3 ? StyleFactory.TEXT_PRIMARY : good ? ScreenUI.SUCCESS : ScreenUI.WARNING;
        Table tile = ScreenUI.createSubtlePanel();
        tile.pad(6f, 8f, 6f, 8f);
        tile.add(ScreenUI.createSubtitle(skin, name)).row();
        Label value = ScreenUI.createBoldValue(skin, (percent > 0 ? "+" : "") + percent + "%", color, Align.center);
        value.setFontScale(ScreenUI.TEXT_HEADING);
        tile.add(value);
        readout.add(tile).growX().uniformX().pad(3f);
    }

    private String advice(TacticalModifiers effect) {
        float highest = 0f;
        for (Control control : Control.values()) highest = Math.max(highest, control.getter.apply(club));
        if (highest >= 90f) return "Configuração extrema: cansa rápido e abre espaço para o rival.";
        if (effect.pressBreakDefensePenalty > 0d) {
            return "Se o rival furar a pressão, a cobertura cai " + Math.round(effect.pressBreakDefensePenalty * 100d) + "%.";
        }
        if (highest >= 75f) return "Ajuste muito alto: o ganho passa a custar cada vez mais.";
        return effect.playersCommittedForward + " jogadores apoiam o ataque. Risco sob controle.";
    }

    private void fillPresets() {
        presets.clearChildren();
        int column = 0;
        for (final TacticalPreset preset : TacticalPreset.values()) {
            TextButton button = ScreenUI.createInteractiveButton(preset.getLabel(), skin);
            button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            ScreenUI.setSelected(button, preset.matches(club));
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    preset.applyTo(club);
                    for (Control control : Control.values()) sliders[control.ordinal()].setValue(control.getter.apply(club));
                    update();
                    if (onPreset != null) onPreset.run();
                }
            });
            presets.add(button).growX().uniformX().minWidth(0f).height(42f).pad(2f);
            if (++column % presetColumns == 0) presets.row();
        }
    }
}
