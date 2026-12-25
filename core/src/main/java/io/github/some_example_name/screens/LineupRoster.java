package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Atletas fora do campo, em seções que obedecem à mesma ordenação. */
final class LineupRoster {
    private static final String IN_SLOT = "NA VAGA";

    private final Skin skin;
    private final LineupDrag drag;
    private final Consumer<Player> select;
    private final Consumer<Player> click;
    private String slot;
    private final TableSort<Player> sort = new TableSort<Player>()
        .column("Nº", Comparator.comparingInt(Player::getSquadNumber))
        .column("POS", TableSort.POSITION)
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("COND.", Comparator.comparingDouble((Player player) -> player.getFatigue()))
        .column("MORAL", Comparator.comparingInt(Player::getMorale))
        .column(IN_SLOT, Comparator.comparingInt((Player player) -> player.getEffectiveOverallForPosition(slot)));

    /**
     * @param select marca o atleta como origem de um arrasto
     * @param click clique na linha ou algo solto sobre ela
     */
    LineupRoster(Skin skin, LineupDrag drag, Consumer<Player> select, Consumer<Player> click) {
        this.skin = skin;
        this.drag = drag;
        this.select = select;
        this.click = click;
    }

    /** @param slot posição da vaga escolhida em campo; null esconde a coluna de comparação */
    Table build(List<Section> sections, String slot, Player selected, Runnable refresh) {
        // Ao escolher uma vaga, quem rende mais nela vem primeiro.
        if (slot != null && this.slot == null) sort.select(IN_SLOT, false);
        else if (slot == null && IN_SLOT.equals(sort.getActive())) sort.select(null, false);
        this.slot = slot;

        Table root = new Table();
        Table header = ScreenUI.createTableHeaderRow();
        String[] titles = {"Nº", "POS", "JOGADOR", "OVR", slot == null ? "MORAL" : IN_SLOT, "COND."};
        for (int i = 0; i < titles.length; i++) {
            cell(header, i, sort.header(skin, titles[i], i == 2 ? Align.left : Align.center, refresh));
        }
        root.add(header).growX().height(36f).padRight(14f).padBottom(5f).row();

        Table list = new Table();
        list.top();
        int index = 0;
        for (Section section : sections) {
            if (section.players.isEmpty()) continue;
            Table heading = new Table();
            heading.setName("table-section");
            heading.add(ScreenUI.createSectionTitle(skin, section.title)).expandX().left();
            heading.add(ScreenUI.createSubtitle(skin, section.note)).right();
            list.add(heading).growX().padTop(index == 0 ? 2f : 12f).padBottom(5f).row();
            List<Player> players = new ArrayList<>(section.players);
            sort.sort(players);
            for (Player player : players) {
                list.add(row(player, section.playable, player == selected, index++)).growX().height(46f).padBottom(3f).row();
            }
        }
        ScrollPane scroll = new ScrollPane(list, skin);
        scroll.setName("tactics-squad-scroll");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        // Arrastar uma linha leva o atleta; a lista rola pela roda ou pela barra.
        scroll.setFlickScroll(false);
        root.add(scroll).grow().minSize(0f);
        return root;
    }

    private Table row(final Player player, boolean playable, boolean selected, int index) {
        Table row = ScreenUI.createRow(index);
        row.setName("tactics-squad-" + player.getId());
        if (selected) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
        cell(row, 0, value(String.valueOf(player.getSquadNumber()), StyleFactory.TEXT_SECONDARY));
        cell(row, 1, ScreenUI.createBadge(skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())));
        Label name = ScreenUI.createBoldValue(skin, player.getName(), playable ? Color.WHITE : StyleFactory.TEXT_MUTED, Align.left);
        name.setEllipsis(true);
        cell(row, 2, PlayerPortrait.beside(player, 38f, name));
        cell(row, 3, value(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW));
        if (slot == null) {
            int morale = player.getMorale();
            cell(row, 4, value(String.valueOf(morale), morale >= 60 ? ScreenUI.SUCCESS : morale >= 40 ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER));
        } else {
            int rating = player.getEffectiveOverallForPosition(slot);
            cell(row, 4, value(String.valueOf(rating), TacticalBoard.fitColor(player, rating)));
        }
        String condition = player.isInjured() ? player.getInjuryDaysRemaining() + " d" : player.isSuspended() ? "SUSP."
            : player.getFatigue() + "%";
        cell(row, 5, value(condition, player.canPlay() ? TacticalBoard.conditionColor(player.getFatigue()) : ScreenUI.DANGER));
        if (playable) {
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { click.accept(player); }
            });
            drag.source(row, player, () -> select.accept(player));
            drag.target(row, () -> click.accept(player));
        }
        return row;
    }

    private Label value(String text, Color color) { return ScreenUI.createBoldValue(skin, text, color, Align.center); }

    private static void cell(Table row, int column, com.badlogic.gdx.scenes.scene2d.Actor content) {
        float[] widths = {48f, 58f, 0f, 62f, 86f, 74f};
        if (column == 2) row.add(content).growX().minWidth(0f).padLeft(8f);
        else if (column == 1) row.add(content).width(widths[column]).height(26f);
        else row.add(content).width(widths[column]);
    }

    static final class Section {
        private final String title;
        private final String note;
        private final List<Player> players;
        private final boolean playable;

        Section(String title, String note, List<Player> players, boolean playable) {
            this.title = title;
            this.note = note;
            this.players = players;
            this.playable = playable;
        }
    }
}
