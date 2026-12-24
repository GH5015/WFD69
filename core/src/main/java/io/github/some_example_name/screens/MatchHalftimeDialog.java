package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Resumo do primeiro tempo, com passagem obrigatória pela escalação. */
final class MatchHalftimeDialog extends GameDialog {
    private final Runnable onLineup;

    MatchHalftimeDialog(Skin skin, Match match, Runnable onLineup) {
        super("", skin);
        this.onLineup = onLineup;
        setName("match-halftime-dialog");
        setModal(true);

        Table content = getContentTable();
        content.pad(18f, 24f, 12f, 24f);
        content.add(label("INTERVALO", "font-title", 0.88f, StyleFactory.PLAYOFF_GOLD)).width(640f).padBottom(10f).row();
        String score = ScreenUI.shorten(match.getHomeTeam().getName(), 20)
            + "   " + match.getHomeGoals() + "  -  " + match.getAwayGoals() + "   "
            + ScreenUI.shorten(match.getAwayTeam().getName(), 20);
        content.add(label(score, "font-bold", 0.72f, StyleFactory.TEXT_PRIMARY)).width(640f).padBottom(14f).row();

        Table summary = ScreenUI.createSubtlePanel();
        stat(summary, "POSSE", match.getHomePossession() + "%   -   " + match.getAwayPossession() + "%");
        stat(summary, "FINALIZAÇÕES", match.getHomeShots() + "   -   " + match.getAwayShots());
        stat(summary, "NO ALVO", match.getHomeShotsOnTarget() + "   -   " + match.getAwayShotsOnTarget());
        stat(summary, "xG", String.format(Locale.US, "%.2f   -   %.2f", match.getHomeXG(), match.getAwayXG()));
        content.add(summary).width(500f).padBottom(13f).row();

        Label instruction = ScreenUI.createSubtitle(skin, "Confira a escalação e ajuste sua equipe antes do segundo tempo.");
        instruction.setAlignment(Align.center);
        content.add(instruction).width(640f).padBottom(4f).row();

        TextButton lineup = ScreenUI.createPrimaryButton(skin, "VER ESCALAÇÃO");
        lineup.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        button(lineup, true);
        key(Input.Keys.ENTER, true);
    }

    @Override
    protected void result(Object object) {
        if (Boolean.TRUE.equals(object)) onLineup.run();
    }

    private Label label(String text, String style, float scale, Color color) {
        Label label = new Label(text, getSkin(), style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }

    private void stat(Table table, String title, String value) {
        table.add(ScreenUI.createSubtitle(getSkin(), title)).left().expandX().padBottom(6f);
        table.add(ScreenUI.createBoldValue(getSkin(), value, StyleFactory.SOFT_YELLOW, Align.right))
            .right().padBottom(6f).row();
    }
}
