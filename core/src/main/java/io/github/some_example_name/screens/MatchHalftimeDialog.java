package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.TeamTalk;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.List;

/** Resumo do primeiro tempo, com passagem obrigatória pela escalação. */
final class MatchHalftimeDialog extends GameDialog {
    private final Runnable onLineup;

    MatchHalftimeDialog(Skin skin, Match match, Club playerClub, ClubColors[] colors, Runnable onLineup) {
        super("INTERVALO", skin);
        this.onLineup = onLineup;
        setName("match-halftime-dialog");
        setModal(true);

        Table content = getContentTable();
        content.pad(14f, 24f, 12f, 24f);
        Table score = new Table();
        score.add(team(match.getHomeTeam(), colors[0], Align.right)).growX().uniformX().minWidth(0f);
        score.add(label(match.getHomeGoals() + " - " + match.getAwayGoals(), "font-title", 1.2f, StyleFactory.TEXT_PRIMARY)).width(150f);
        score.add(team(match.getAwayTeam(), colors[1], Align.left)).growX().uniformX().minWidth(0f);
        content.add(score).width(640f).padBottom(12f).row();

        MatchStatsPanel summary = new MatchStatsPanel(skin, colors, ScreenUI.createSubtlePanel(), false);
        summary.refresh(match);
        content.add(summary.view()).width(640f).padBottom(13f).row();
        if (playerClub != null) content.add(createTalk(match, playerClub == match.getHomeTeam())).width(640f).padBottom(13f).row();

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

    private Label team(Club club, ClubColors color, int align) {
        Label name = label(club.getName(), "font-bold", ScreenUI.TEXT_HEADING, color.accent);
        name.setAlignment(align);
        name.setEllipsis(true);
        return name;
    }

    private Label label(String text, String style, float scale, Color color) {
        Label label = new Label(text, getSkin(), style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }

    /** Uma frase para o vestiário; o efeito aparece no embalo dos primeiros minutos. */
    private Table createTalk(Match match, boolean home) {
        int difference = home ? match.getHomeGoals() - match.getAwayGoals() : match.getAwayGoals() - match.getHomeGoals();
        Table talk = ScreenUI.createSubtlePanel();
        talk.setName("match-team-talk");
        talk.pad(12f, 14f, 12f, 14f);
        Label title = label("CONVERSA NO VESTIÁRIO", "font-bold", ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW);
        talk.add(title).colspan(3).padBottom(8f).row();
        Label reaction = label("Uma frase só. O que o time precisa ouvir?", "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY);
        reaction.setWrap(true);
        List<TextButton> options = new ArrayList<>();
        for (TeamTalk option : TeamTalk.values()) {
            Table choice = new Table();
            TextButton button = ScreenUI.createSecondaryButton(getSkin(), option.getLabel());
            button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
            Label hint = label(option.getHint(), "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED);
            hint.setWrap(true);
            choice.add(button).growX().height(42f).row();
            choice.add(hint).growX().height(62f).padTop(4f);
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    if (!match.getFlow().teamTalk(home, option, difference)) return;
                    reaction.setText(option.reactionFor(difference));
                    reaction.setColor(option.momentumFor(difference) > 0f ? ScreenUI.SUCCESS : ScreenUI.WARNING);
                    for (TextButton other : options) {
                        other.setDisabled(true);
                        other.getColor().a = other == button ? 1f : .4f;
                    }
                    ScreenUI.setSelected(button, true);
                }
            });
            options.add(button);
            talk.add(choice).width(190f).pad(0f, 5f, 4f, 5f);
        }
        talk.row();
        talk.add(reaction).colspan(3).growX().height(26f);
        return talk;
    }
}
