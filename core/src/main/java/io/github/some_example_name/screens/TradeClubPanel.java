package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.DraftPickEvaluator;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SmartTradeEvaluator;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.utils.PlayerDetailsDialog;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** Coluna de um clube na proposta: identidade, elenco projetado e ativos escolhidos. */
final class TradeClubPanel {
    private final Main game;
    private final Skin skin;
    private final Stage stage;
    private final TradeSide side;
    private final int season, contractSeason;
    private final Runnable onChange;
    private final Runnable onChoosePartner;

    TradeClubPanel(Main game, Stage stage, TradeSide side, Runnable onChange, Runnable onChoosePartner) {
        this.game = game;
        this.skin = game.skin;
        this.stage = stage;
        this.side = side;
        this.season = game.league.getCurrentSeason();
        this.contractSeason = game.league.getContractSeason();
        this.onChange = onChange;
        this.onChoosePartner = onChoosePartner;
    }

    Table build() {
        Club club = side.club();
        int projectedRoster = club.getSquad().size() - side.players().size() + side.opposite().players().size();
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(club);

        Table header = new Table();
        if (side.user) header.add(createIdentity(club)).left().expandX();
        else header.add(createPartnerSelector(club)).width(340f).height(50f).left().expandX();
        header.add(ScreenUI.createBadge(skin, TradeText.phase(phase), TradeText.phaseColor(phase))).height(28f).right();

        Table info = new Table();
        info.add(ScreenUI.createStatusBox(skin, "ELENCO", projectedRoster + "/26",
            projectedRoster >= 23 && projectedRoster <= 26 ? ScreenUI.SUCCESS : ScreenUI.DANGER))
            .growX().uniformX().padRight(6f);
        info.add(ScreenUI.createStatusBox(skin, "OVR", String.valueOf((int) Math.round(club.getOverall())),
            StyleFactory.SOFT_YELLOW)).growX().uniformX();

        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(header).growX().padBottom(6f).row();
        panel.add(info).growX().height(43f).padBottom(9f).row();
        panel.add(createSlots()).grow();
        return panel;
    }

    private Table createIdentity(Club club) {
        Label caption = new Label("SEU CLUBE", skin, "font-bold");
        caption.setFontScale(ScreenUI.TEXT_CAPTION);
        caption.setColor(ScreenUI.MUTED_TEXT);
        Label name = new Label(club.getName().toUpperCase(), skin, "font-bold");
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setColor(StyleFactory.GOLD);
        Table identity = new Table();
        identity.add(caption).left().row();
        identity.add(name).left();
        return identity;
    }

    private TextButton createPartnerSelector(Club club) {
        TextButton selector = ScreenUI.createInteractiveButton(
            "NEGOCIAR COM: " + ScreenUI.shorten(club.getName(), 22) + "  ▼", skin);
        selector.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        selector.addListener(onClick(onChoosePartner));
        return selector;
    }

    private Table createSlots() {
        int assets = side.assetCount();
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(skin, side.user ? "VOCÊ OFERECE" : "VOCÊ RECEBE")).left().expandX();
        heading.add(ScreenUI.createBadge(skin, assets + "/" + TradeOffer.MAX_ASSETS_PER_SIDE + " ATIVOS",
            Color.valueOf(assets > 0 ? "285B45" : "3A4140"))).height(26f).right();

        Table panel = ScreenUI.createSubtlePanel();
        panel.top();
        panel.add(heading).growX().padBottom(9f).row();
        for (Player player : side.players()) {
            panel.add(createPlayerSlot(player)).growX().height(66f).padBottom(5f).row();
        }
        for (DraftPick pick : side.picks()) {
            panel.add(createPickSlot(pick)).growX().height(82f).padBottom(5f).row();
        }
        for (int slot = assets; slot < TradeOffer.MAX_ASSETS_PER_SIDE; slot++) {
            panel.add(createEmptySlot(slot + 1)).growX().height(66f).padBottom(5f).row();
        }
        Label hint = ScreenUI.createSubtitle(skin, "Clique em um ativo para removê-lo.");
        hint.setAlignment(Align.center);
        panel.add(hint).growX().padTop(3f);
        return panel;
    }

    private Table createPlayerSlot(Player player) {
        Club receiver = side.receiver();
        int need = ClubNeedEvaluator.calculatePositionNeeds(receiver).getOrDefault(player.getPosition(), 3);
        long value = SmartTradeEvaluator.getPerceivedPlayerValue(receiver, player, season);

        Table info = new Table();
        info.add(ScreenUI.createBoldValue(skin, ScreenUI.shorten(player.getName(), 24), Color.WHITE, Align.left))
            .left().expandX();
        info.add(ScreenUI.createBoldValue(skin, "OVR " + player.getOverall(), StyleFactory.SOFT_YELLOW, Align.right))
            .right().row();
        info.add(ScreenUI.createSubtitle(skin, "Sal. " + TradeText.money(player.getAnnualSalary())
            + "/ano • Contr. " + TradeText.remainingContract(player, contractSeason))).left();
        info.add(ScreenUI.createSubtitle(skin, "TV " + value + " • Nec. " + ScreenUI.formatStars(need))).right();

        TextButton details = ScreenUI.createInteractiveButton("i", skin);
        details.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        details.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                event.stop();
                new PlayerDetailsDialog(skin, player, season, contractSeason).show(stage);
            }
        });

        Table slot = new Table();
        slot.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
        slot.add(ScreenUI.createBadge(skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(55f).height(25f).padLeft(8f);
        slot.add(new PlayerPortrait(player)).size(50f).padLeft(8f);
        slot.add(info).growX().padLeft(8f).padRight(8f);
        slot.add(details).width(32f).height(30f).padRight(3f);
        slot.add(createSymbol("×", 0.75f, ScreenUI.DANGER)).width(38f).center();
        slot.addListener(onClick(() -> {
            side.remove(player);
            onChange.run();
        }));
        return slot;
    }

    private Table createPickSlot(DraftPick pick) {
        Label origin = ScreenUI.createSubtitle(skin, TradeText.pickOrigin(pick));
        origin.setEllipsis(true);
        Table info = new Table();
        info.add(ScreenUI.createBoldValue(skin, pick.getYear() + " • DRAFT PICK", Color.WHITE, Align.left))
            .left().expandX().row();
        info.add(origin).minWidth(0f).growX().left().row();
        info.add(ScreenUI.createSubtitle(skin, "Geral #" + pick.getProjectedOverallPosition() + "  •  TV "
            + DraftPickEvaluator.getPerceivedPickValue(side.receiver(), pick, season))).left();

        Table slot = new Table();
        slot.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.INFO));
        slot.add(ScreenUI.createBoldValue(skin, pick.getRound() + "ª", StyleFactory.INFO, Align.center))
            .width(55f).padLeft(8f);
        slot.add(info).minWidth(0f).growX().padLeft(8f).padRight(8f);
        slot.add(createSymbol("×", 0.75f, ScreenUI.DANGER)).width(38f).center();
        slot.addListener(onClick(() -> {
            side.remove(pick);
            onChange.run();
        }));
        return slot;
    }

    private Table createEmptySlot(int number) {
        Table info = new Table();
        info.add(ScreenUI.createBoldValue(skin, "ADICIONAR ATIVO", StyleFactory.CREME_AGED, Align.left)).left().row();
        info.add(ScreenUI.createSubtitle(skin, "Espaço " + number + " • jogador ou escolha de draft")).left();

        Table slot = new Table();
        slot.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.BORDER_STRONG));
        slot.add(createSymbol("+", 0.84f, StyleFactory.GOLD)).width(55f).center();
        slot.add(info).growX().padLeft(8f);
        slot.addListener(onClick(() -> new TradeAssetPicker(game, side, onChange).show(stage)));
        return slot;
    }

    private Label createSymbol(String text, float scale, Color color) {
        Label symbol = new Label(text, skin, "font-title");
        symbol.setFontScale(scale);
        symbol.setColor(color);
        return symbol;
    }

    private static ClickListener onClick(Runnable action) {
        return new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        };
    }
}
