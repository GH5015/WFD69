package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.DraftOrderService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.model.TradeDesk;
import io.github.some_example_name.model.TradeExecutionService;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRulesValidator;
import io.github.some_example_name.model.TradeTable;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;
import java.util.Random;

/**
 * Central de trocas. Mantém a proposta em montagem e o fluxo de negociação; as
 * partes visíveis ficam nas classes {@code Trade*} deste pacote e a execução em
 * {@link TradeExecutionService}.
 */
public class TradeScreen implements Screen {
    private final Main game;
    private final Club userClub;
    private Club targetClub;
    private final Stage stage;
    private TradeOffer currentOffer;
    /** De onde a barra de interesse parte ao redesenhar a tela. */
    private int shownInterest;

    public TradeScreen(Main game, Club userClub) {
        this(game, userClub, findDefaultPartner(game, userClub));
    }

    public TradeScreen(Main game, Club userClub, Club targetClub) {
        this(game, userClub, targetClub, null);
    }

    /**
     * Abre a central já direcionada a um atleta encontrado na busca global.
     * O jogador entra no lado "você recebe", sem preencher automaticamente a
     * contrapartida do usuário.
     */
    public TradeScreen(Main game, Club userClub, Club targetClub, Player requestedPlayer) {
        this.game = game;
        this.userClub = userClub;
        this.targetClub = targetClub != null ? targetClub : findDefaultPartner(game, userClub);
        this.stage = new Stage(new ResponsiveViewport());
        if (this.targetClub == null) return;
        this.currentOffer = new TradeOffer(userClub, this.targetClub);
        if (requestedPlayer != null && requestedPlayer.getCurrentClub() == this.targetClub
            && this.targetClub.getSquad().contains(requestedPlayer)) {
            this.currentOffer.addPlayerToReceive(requestedPlayer);
        }
    }

    /** Abre uma sugestão completa produzida pelo Trade Finder. */
    public TradeScreen(Main game, Club userClub, TradeOffer presetOffer) {
        this(game, userClub, presetOffer != null ? presetOffer.getTargetClub() : null, null);
        if (presetOffer != null && presetOffer.getUserClub() == userClub
            && presetOffer.getTargetClub() == this.targetClub) {
            this.currentOffer = presetOffer;
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
    }

    // =========================================================
    // INTERFACE
    // =========================================================

    private void refreshUI() {
        ScrollPositionMemory.capture(stage, getClass().getName());
        DraftOrderService.getCurrentDraftOrder(game.league, game.league.getCurrentSeason() + 1);
        stage.clear();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        Image background = new Image(game.background);
        background.setFillParent(true);
        root.add(background);

        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "CENTRAL DE TROCAS",
            "TEMPORADA " + game.league.getCurrentSeason() + " • " + SeasonCalendar.getTradeStatus(game.league, userClub)))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        boolean offseason = "OFFSEASON".equals(game.league.getCurrentStage());
        boolean hasPartner = targetClub != null && currentOffer != null;
        if (hasPartner) addNegotiation(page);
        else page.add(createNoPartnerPanel()).grow().row();
        root.add(page);

        if (!offseason) NavigationDrawer.attach(stage, game, userClub, "TROCAS", true);
        else root.add(createOffseasonReturn());
        ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private void addNegotiation(Table page) {
        TradeSide user = new TradeSide(currentOffer, true);
        Table columns = new Table();
        columns.add(new TradeClubPanel(game, stage, user, this::refreshUI, null).build())
            .grow().uniformX().padRight(10f);
        columns.add(new TradeClubPanel(game, stage, user.opposite(), this::refreshUI, this::choosePartner).build())
            .grow().uniformX();

        page.add(createInterestHeader()).growX().height(112f).padBottom(10f).row();
        page.add(columns).grow().padBottom(10f).row();
        page.add(new TradeOfferSummary(game, currentOffer, this::analyzeOffer).build()).growX().height(212f).row();
    }

    private Table createOffseasonReturn() {
        TextButton back = ScreenUI.createInteractiveButton("← MERCADO DE TROCAS", game.skin);
        back.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new TradeHubScreen(game, userClub));
            }
        });
        Table overlay = new Table();
        overlay.setFillParent(true);
        overlay.bottom().left().pad(18f);
        overlay.add(back).width(220f).height(42f);
        return overlay;
    }

    private Table createNoPartnerPanel() {
        Label title = new Label("NENHUM CLUBE DISPONÍVEL", game.skin, "font-bold");
        title.setColor(ScreenUI.WARNING);
        Table panel = ScreenUI.createPanel();
        panel.add(title).center().row();
        panel.add(ScreenUI.createSubtitle(game.skin, "Não foi possível encontrar um parceiro para negociação."))
            .center().padTop(8f);
        return panel;
    }

    private Table createInterestHeader() {
        TradeDesk desk = game.league.getTradeDesk();
        int interest = TradeTable.interest(currentOffer, game.league.getCurrentSeason());
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(targetClub);
        Color color = TradeInterestBar.colorFor(interest);

        Label status = new Label(TradeInterestBar.labelFor(interest), game.skin, "font-bold");
        status.setFontScale(ScreenUI.TEXT_HEADING);
        status.setColor(interest == 0 ? ScreenUI.MUTED_TEXT : color);
        Table info = new Table();
        info.add(status).left().row();
        info.add(ScreenUI.createSubtitle(game.skin, targetClub.getName() + " " + TradeText.appetite(phase)
            + "  •  " + TradeText.seeking(targetClub))).left().padTop(4f);

        Table meter = new Table();
        meter.add(ScreenUI.createSubtitle(game.skin, "INTERESSE")).left().expandX();
        meter.add(TradeFeedbackDialog.createPatience(game.skin, desk.patience(targetClub, game.league.getCurrentDate()),
            desk.daysClosed(targetClub, game.league.getCurrentDate()))).right().row();
        meter.add(new TradeInterestBar(interest, shownInterest)).colspan(2).growX().height(16f).padTop(12f).padBottom(4f);
        shownInterest = interest;

        TextButton ideas = ScreenUI.createSecondaryButton(game.skin, "O QUE FARIA DAR CERTO?");
        ideas.setName("trade-ideas");
        ideas.setDisabled(currentOffer.getTargetAssetCount() == 0);
        ideas.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!ideas.isDisabled()) showIdeas();
            }
        });

        Table panel = ScreenUI.createPanel();
        panel.add(info).left().expandX();
        panel.add(ideas).width(260f).height(48f).padRight(24f);
        panel.add(meter).width(560f).right();
        return panel;
    }

    // =========================================================
    // NEGOCIAÇÃO
    // =========================================================

    private void choosePartner() {
        new TradePartnerPicker(game, userClub, targetClub, partner -> {
            targetClub = partner;
            restartOffer();
        }).show(stage);
    }

    private void restartOffer() {
        currentOffer = new TradeOffer(userClub, targetClub);
        refreshUI();
    }

    private void analyzeOffer() {
        TradeTable.Response response = TradeTable.present(game.league, currentOffer);
        game.requestAutosave();
        refreshUI();
        new TradeFeedbackDialog(game.skin, targetClub, response, new TradeFeedbackDialog.TradeDialogListener() {
            @Override public void onClose(TradeOffer offer) {
                if (offer != null) currentOffer = offer;
                executeTrade();
            }
            @Override public void onLoad(TradeOffer offer) { load(offer); }
            @Override public void onPress() { press(); }
            @Override public void onModify() { refreshUI(); }
        }).show(stage);
    }

    private void load(TradeOffer offer) {
        currentOffer = offer;
        refreshUI();
    }

    private void press() {
        if (TradeTable.press(game.league, currentOffer, new Random())) {
            executeTrade();
            return;
        }
        game.requestAutosave();
        refreshUI();
        int days = game.league.getTradeDesk().daysClosed(targetClub, game.league.getCurrentDate());
        showMessage("O CLUBE NÃO CEDEU", days > 0
            ? targetClub.getName() + " deixou a mesa por " + days + " dias."
            : targetClub.getName() + " manteve o preço e perdeu parte da paciência.");
    }

    /** Consulta sem compromisso: mostra caminhos aceitos e não gasta a paciência do clube. */
    private void showIdeas() {
        List<TradeTable.Idea> ideas = TradeTable.ideas(game.league, currentOffer);
        GameDialog dialog = new GameDialog("O QUE FARIA DAR CERTO?", game.skin);
        dialog.setName("trade-ideas-dialog");
        Table content = dialog.getContentTable();
        content.pad(18f);
        if (ideas.isEmpty()) {
            Label none = ScreenUI.createSubtitle(game.skin, TradeTable.interest(currentOffer, game.league.getCurrentSeason()) >= 100
                ? "A proposta atual já basta. Apresente-a ao clube."
                : "Nada do seu elenco ou das suas escolhas completa este negócio. Peça outro nome.");
            none.setWrap(true);
            none.setAlignment(Align.center);
            content.add(none).width(620f).pad(20f);
        }
        for (TradeTable.Idea idea : ideas) {
            content.add(TradeFeedbackDialog.createIdeaRow(game.skin, idea, () -> {
                dialog.hide();
                load(idea.getOffer());
            }, null)).width(820f).padBottom(8f).row();
        }
        TextButton back = ScreenUI.createSecondaryButton(game.skin, "VOLTAR");
        dialog.button(back, true);
        dialog.show(stage);
    }

    private void executeTrade() {
        TradeRulesValidator.ValidationResult validation = TradeRulesValidator.validateRules(currentOffer, game.league);
        if (!TradeExecutionService.executeKeepingFormation(game.league, currentOffer)) {
            refreshUI();
            showMessage("TROCA BLOQUEADA", validation.reason);
            return;
        }
        game.league.getTradeDesk().dealClosed(targetClub);
        game.requestAutosave();
        TradeOffer completed = currentOffer;
        restartOffer();
        Moments.trade(stage, game, completed, null);
    }

    private void showMessage(String title, String text) {
        Dialog dialog = new GameDialog(title, game.skin);
        dialog.text(text);
        dialog.button("OK");
        dialog.show(stage);
    }

    private static Club findDefaultPartner(Main game, Club userClub) {
        if (game == null || game.league == null || game.league.getClubs() == null) return null;
        for (Club club : game.league.getClubs()) if (club != userClub) return club;
        return null;
    }

    // =========================================================
    // CICLO DE VIDA
    // =========================================================

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
