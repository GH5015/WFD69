package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.DraftPickEvaluator;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeRosterImpactEvaluator;
import io.github.some_example_name.utils.PlayerDetailsDialog;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lista de jogadores e picks que um clube ainda pode colocar na proposta. */
final class TradeAssetPicker extends GameDialog {
    private final Skin skin;
    private final TradeSide side;
    private final int season, contractSeason;
    private final Runnable onChange;

    TradeAssetPicker(Main game, TradeSide side, Runnable onChange) {
        super("", game.skin);
        this.skin = game.skin;
        this.side = side;
        this.season = game.league.getCurrentSeason();
        this.contractSeason = game.league.getContractSeason();
        this.onChange = onChange;
        setModal(true);
        setMovable(false);

        Club club = side.club();
        Table content = getContentTable();
        content.background(StyleFactory.createDialogBoard());
        content.pad(18f);
        Label title = ScreenUI.createSectionTitle(skin, "SELECIONAR ATIVO • " + club.getName().toUpperCase());
        title.setAlignment(Align.center);
        content.add(title).width(700f).padBottom(5f).row();
        Label subtitle = ScreenUI.createSubtitle(skin, "Escolha um jogador ou uma escolha de draft para esta proposta.");
        subtitle.setAlignment(Align.center);
        content.add(subtitle).width(700f).padBottom(12f).row();

        Table list = new Table();
        list.top();
        addPlayers(list, club);
        addPicks(list, club, game);
        ScrollPane scroll = new ScrollPane(list, skin);
        scroll.setFadeScrollBars(false);
        content.add(scroll).width(700f).height(500f).row();

        TextButton cancel = ScreenUI.createInteractiveButton("CANCELAR", skin);
        cancel.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        button(cancel, true);
    }

    private void addPlayers(Table list, Club club) {
        List<Player> players = new ArrayList<>(club.getSquad());
        players.sort(Comparator.comparingInt(Player::getOverall).reversed());
        int index = 0;
        for (Player player : players) {
            if (side.players().contains(player) || player.isFreeAgent(season)) continue;
            list.add(createPlayerRow(player, index++)).growX().height(52f).padBottom(4f).row();
        }
    }

    private void addPicks(Table list, Club club, Main game) {
        Table header = ScreenUI.createTableHeaderRow();
        header.add(ScreenUI.createTableHeaderLabel(skin, "ESCOLHAS DE DRAFT", Align.left)).left().padLeft(10f);
        list.add(header).growX().height(34f).padTop(9f).padBottom(4f).row();
        int index = 0;
        for (DraftPick pick : club.getDraftPicks()) {
            if (pick == null || !pick.isAvailableForTrade(game.league)
                || pick.getCurrentOwner() != club || side.picks().contains(pick)) continue;
            list.add(createPickRow(pick, index++)).growX().height(64f).padBottom(4f).row();
        }
    }

    private Table createPlayerRow(Player player, int index) {
        Label name = ScreenUI.createBoldValue(skin, player.getName(), Color.WHITE, Align.left);
        name.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                event.stop();
                new PlayerDetailsDialog(skin, player, season, contractSeason).show(getStage());
            }
        });
        boolean untouchable = TradeRosterImpactEvaluator.isUntouchable(player.getCurrentClub(), player);
        Label status = ScreenUI.createSubtitle(skin,
            untouchable ? "INTOCÁVEL" : "Contr. " + TradeText.remainingContract(player, contractSeason));
        status.setColor(untouchable ? StyleFactory.GOLD : ScreenUI.MUTED_TEXT);

        Table row = ScreenUI.createRow(index);
        row.add(ScreenUI.createBadge(skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(58f).height(25f).padLeft(7f);
        row.add(PlayerPortrait.beside(player, 38f, name)).growX().minWidth(0f).padLeft(8f);
        row.add(ScreenUI.createBoldValue(skin, "OVR " + player.getOverall(), StyleFactory.SOFT_YELLOW, Align.center)).width(90f);
        row.add(status).width(112f).center();
        addOnClick(row, () -> side.add(player));
        return row;
    }

    private Table createPickRow(DraftPick pick, int index) {
        Label origin = ScreenUI.createSubtitle(skin, TradeText.pickOrigin(pick));
        origin.setEllipsis(true);
        Table info = new Table();
        info.add(ScreenUI.createBoldValue(skin, pick.getYear() + " • " + pick.getRound() + "ª RODADA", Color.WHITE, Align.left))
            .growX().left().row();
        info.add(origin).minWidth(0f).growX().left();

        Table row = ScreenUI.createRow(index);
        row.add(info).minWidth(0f).growX().left().padLeft(12f);
        row.add(ScreenUI.createSubtitle(skin, "Geral #" + pick.getProjectedOverallPosition() + "  •  TV "
            + DraftPickEvaluator.getPerceivedPickValue(side.receiver(), pick, season))).width(145f).center();
        addOnClick(row, () -> side.add(pick));
        return row;
    }

    private void addOnClick(Table row, Runnable add) {
        row.add(ScreenUI.createBoldValue(skin, "+", ScreenUI.SUCCESS, Align.center)).width(42f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                add.run();
                hide();
                onChange.run();
            }
        });
    }
}
