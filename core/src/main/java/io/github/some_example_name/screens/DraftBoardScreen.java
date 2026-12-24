package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.ResponsiveViewport;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftOrderService;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.DraftSelection;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Painel de projeção de todas as escolhas, atualizado pela classificação vigente. */
public class DraftBoardScreen implements Screen {
    private final Main game;
    private final Club club;
    private final DraftScoutManager scoutManager;
    private final Stage stage;
    private final Map<String, Texture> logos = new HashMap<>();

    public DraftBoardScreen(Main game, Club club, DraftScoutManager scoutManager) {
        this.game = game;
        this.club = club;
        this.scoutManager = scoutManager;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() { Gdx.input.setInputProcessor(stage); refreshUI(); }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        Image background = new Image(game.background);
        background.setFillParent(true);
        root.add(background);

        int draftYear = game.league.getCurrentSeason() + 1;
        List<DraftPick> picks = DraftOrderService.getCurrentDraftOrder(game.league, draftYear);
        Table page = ScreenUI.createPage(true);
        int totalPicks = DraftOrderService.picksPerRound(game.league, draftYear) * 2;
        page.add(ScreenUI.createHeader(game.skin, "ORDEM DO DRAFT", "DRAFT " + draftYear + "  •  " + totalPicks + " ESCOLHAS"))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();

        Table summary = ScreenUI.createPanel();
        StringBuilder own = new StringBuilder();
        int first = 0;
        for (DraftPick pick : picks) {
            if (pick.getCurrentOwner() != club) continue;
            if (first == 0) first = pick.getProjectedOverallPosition();
            own.append(own.length() == 0 ? "" : "  •  ").append('#').append(pick.getProjectedOverallPosition());
        }
        summary.add(ScreenUI.createStatusBox(game.skin, "SUAS ESCOLHAS", own.length() == 0 ? "NENHUMA" : own.toString(), StyleFactory.SOFT_YELLOW)).growX().uniformX().padRight(8f);
        summary.add(ScreenUI.createStatusBox(game.skin, "SUA PRIMEIRA VEZ", first == 0 ? "—" : first == 1 ? "ABRE O DRAFT" : "APÓS " + (first - 1) + (first == 2 ? " ESCOLHA" : " ESCOLHAS"), ScreenUI.SUCCESS)).growX().uniformX().padRight(8f);
        summary.add(ScreenUI.createStatusBox(game.skin, "BASE DA ORDEM", game.league.isDraftLotteryCompleted() ? "LOTERIA OFICIAL"
            : "OFFSEASON".equals(game.league.getCurrentStage()) ? "CLASSIFICAÇÃO FINAL" : "CLASSIFICAÇÃO ATUAL", StyleFactory.CREME_AGED)).growX().uniformX();
        page.add(summary).growX().height(64f).padBottom(10f).row();
        page.add(createDraftTable(picks)).grow().padBottom(10f).row();

        TextButton back = ScreenUI.createPrimaryButton(game.skin, "VOLTAR À PROSPECÇÃO");
        back.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new DraftScoutingScreen(game, club, scoutManager)); }
        });
        page.add(back).width(300f).height(50f).center().row();
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "SCOUTING");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createDraftTable(List<DraftPick> picks) {
        Table panel = ScreenUI.createTablePanel();
        Table content = new Table();
        content.top();
        int previousRound = 0;
        int cardInRound = 0;
        for (DraftPick pick : picks) {
            if (pick.getRound() != previousRound) {
                if (cardInRound % 2 != 0) content.add().growX().uniformX().height(66f).row();
                previousRound = pick.getRound();
                cardInRound = 0;
                content.add(createRoundDivider(previousRound)).colspan(2).growX().height(36f).padTop(5f).padBottom(5f).row();
            }
            content.add(createPickCard(pick, pick.getProjectedOverallPosition())).growX().uniformX().height(66f).padRight(cardInRound % 2 == 0 ? 8f : 0f).padBottom(6f);
            cardInRound++;
            if (cardInRound % 2 == 0) content.row();
        }
        if (cardInRound % 2 != 0) content.add().growX().uniformX().height(66f).row();
        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow();
        return panel;
    }

    private Table createRoundDivider(int round) {
        Table divider = ScreenUI.createSubtlePanel();
        int count = DraftOrderService.picksPerRound(game.league, game.league.getCurrentSeason() + 1);
        divider.add(ScreenUI.createSectionTitle(game.skin, round + "ª RODADA  •  ESCOLHAS " + ((round - 1) * count + 1) + " - " + (round * count))).left().padLeft(12f);
        divider.add(ScreenUI.createSubtitle(game.skin, game.league.isDraftLotteryCompleted() ? "Ordem definida; só trocas mudam o dono da escolha"
            : "OFFSEASON".equals(game.league.getCurrentStage()) ? "A loteria de 1º de dezembro define a ordem oficial" : "A ordem muda conforme a classificação da liga")).right().expandX().padRight(12f);
        return divider;
    }

    private Table createPickCard(DraftPick pick, int overallPick) {
        boolean yours = pick.getCurrentOwner() == club;
        int leaguePosition = DraftOrderService.getLeagueStandingPosition(game.league, pick.getOriginalOwner());
        Table card = ScreenUI.createRow(overallPick - 1);
        if (yours) card.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
        Label number = ScreenUI.createBoldValue(game.skin, "#" + overallPick, StyleFactory.SOFT_YELLOW, Align.center);
        number.setFontScale(ScreenUI.TEXT_TITLE);
        card.add(number).width(84f).padLeft(6f);
        card.add(logo(pick.getCurrentOwner())).size(44f).padRight(14f);

        Table team = new Table();
        Label owner = ScreenUI.createBoldValue(game.skin, pick.getCurrentOwner().getName(), yours ? StyleFactory.SOFT_YELLOW : Color.WHITE, Align.left);
        owner.setEllipsis(true);
        team.add(owner).growX().minWidth(0f).left().row();
        boolean traded = pick.getOriginalOwner() != pick.getCurrentOwner();
        DraftSelection selected = findSelection(pick);
        String origin = traded ? "via " + pick.getOriginalOwner().getName() : "Escolha própria";
        Label detail = ScreenUI.createSubtitle(game.skin, selected == null ? origin : origin + "  •  " + selected.getPlayer().getName());
        detail.setEllipsis(true);
        team.add(detail).growX().minWidth(0f).left();
        card.add(team).growX().minWidth(0f).left().padRight(10f);

        if (traded) card.add(ScreenUI.createBadge(game.skin, "TROCADA", StyleFactory.TRACK)).width(100f).height(26f).padRight(12f);
        Label standing = ScreenUI.createSubtitle(game.skin, leaguePosition > 0 ? leaguePosition + "º na liga" : "—");
        standing.setAlignment(Align.right);
        card.add(standing).width(110f).right().padRight(14f);
        return card;
    }

    private Image logo(Club owner) {
        Texture texture = null;
        String path = owner.getLogoPath();
        if (path != null && !path.isEmpty()) {
            texture = logos.get(path);
            if (texture == null) {
                texture = ClubLogoAssets.load(path);
                if (texture != null) logos.put(path, texture);
            }
        }
        Image image = texture == null ? new Image() : new Image(new TextureRegionDrawable(texture));
        image.setScaling(Scaling.fit);
        return image;
    }

    private DraftSelection findSelection(DraftPick pick) {
        for (DraftSelection selection : game.league.getDraftSelections()) {
            if (selection.getPick() == pick) return selection;
        }
        return null;
    }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0f, 0f, 0f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() {
        stage.dispose();
        for (Texture texture : logos.values()) texture.dispose();
        logos.clear();
    }
}
