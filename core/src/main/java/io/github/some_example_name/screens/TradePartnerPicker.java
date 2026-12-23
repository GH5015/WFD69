package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.function.Consumer;

/** Escolha do clube com quem negociar. */
final class TradePartnerPicker extends Dialog {
    TradePartnerPicker(Main game, Club userClub, Club current, Consumer<Club> onSelected) {
        super("", game.skin);
        Skin skin = game.skin;
        setModal(true);
        setMovable(false);

        Table content = getContentTable();
        content.background(StyleFactory.createMetallicBoard(660, 610, Color.valueOf("141A16")));
        content.pad(18f);
        Label title = ScreenUI.createSectionTitle(skin, "ESCOLHER CLUBE PARA NEGOCIAR");
        title.setAlignment(Align.center);
        content.add(title).width(590f).padBottom(6f).row();
        Label hint = ScreenUI.createSubtitle(skin, "Ao trocar de parceiro, a proposta atual será reiniciada.");
        hint.setAlignment(Align.center);
        content.add(hint).width(590f).padBottom(12f).row();

        Table list = new Table();
        list.top();
        int index = 0;
        for (Club candidate : game.league.getClubs()) {
            if (candidate == userClub) continue;
            ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(candidate);
            Table row = ScreenUI.createRow(index++);
            row.add(ScreenUI.createBoldValue(skin, candidate.getName(),
                candidate == current ? StyleFactory.GOLD : Color.WHITE, Align.left)).left().expandX().padLeft(12f);
            row.add(ScreenUI.createSubtitle(skin, "OVR " + Math.round(candidate.getOverall()))).width(75f).center();
            row.add(ScreenUI.createBadge(skin, phase.name(), TradeText.phaseColor(phase)))
                .width(118f).height(26f).padRight(7f);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    hide();
                    onSelected.accept(candidate);
                }
            });
            list.add(row).growX().height(48f).padBottom(4f).row();
        }
        ScrollPane scroll = new ScrollPane(list, skin);
        scroll.setFadeScrollBars(false);
        content.add(scroll).width(590f).height(410f).row();

        TextButton cancel = ScreenUI.createInteractiveButton("CANCELAR", skin);
        cancel.getLabel().setFontScale(0.56f);
        button(cancel, true);
    }
}
