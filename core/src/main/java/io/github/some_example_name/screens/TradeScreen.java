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
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftOrderService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.model.SmartTradeEvaluator;
import io.github.some_example_name.model.TradeExecutionService;
import io.github.some_example_name.model.TradeNegotiator;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRulesValidator;
import io.github.some_example_name.utils.InterestBarWidget;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;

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
    private final Texture backgroundTexture;
    private TradeOffer currentOffer;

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
        this.backgroundTexture = new Texture(Gdx.files.internal("prancheta.png"));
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
        Image background = new Image(new TextureRegionDrawable(backgroundTexture));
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

        page.add(createInterestHeader()).growX().height(84f).padBottom(10f).row();
        page.add(columns).grow().padBottom(10f).row();
        page.add(new TradeOfferSummary(game, currentOffer, this::analyzeOffer).build()).growX().height(174f).row();
    }

    private Table createOffseasonReturn() {
        TextButton back = ScreenUI.createInteractiveButton("← MERCADO DE TROCAS", game.skin);
        back.getLabel().setFontScale(.45f);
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
        int interest = SmartTradeEvaluator.calculateInterestScore(currentOffer, game.league.getCurrentSeason());
        String status = interest >= 80 ? "MUITO INTERESSADO" : interest >= 60 ? "INTERESSADO"
            : interest >= 40 ? "AVALIANDO" : "POUCO INTERESSE";
        Color color = interest >= 80 ? ScreenUI.SUCCESS : interest >= 60 ? StyleFactory.SOFT_YELLOW
            : interest >= 40 ? ScreenUI.WARNING : ScreenUI.DANGER;
        Label statusLabel = new Label(targetClub.getName() + " • " + status, game.skin, "font-bold");
        statusLabel.setFontScale(0.60f);
        statusLabel.setColor(color);

        Table info = new Table();
        info.add(ScreenUI.createSectionTitle(game.skin, "INTERESSE NA NEGOCIAÇÃO")).left().row();
        info.add(statusLabel).left().padTop(4f);
        Table panel = ScreenUI.createPanel();
        panel.add(info).left().expandX();
        panel.add(InterestBarWidget.createWidget(targetClub, interest, game.skin)).width(430f).right();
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
        new TradeFeedbackDialog(game.skin, targetClub.getName(),
            TradeNegotiator.analyzeProposal(currentOffer, game.league.getCurrentSeason()),
            new TradeFeedbackDialog.TradeDialogListener() {
                @Override public void onAcceptCounterOffer(TradeOffer counterOffer) {
                    if (counterOffer != null) currentOffer = counterOffer;
                    executeTrade();
                }
                @Override public void onModifyOffer() { refreshUI(); }
                @Override public void onCancel() { restartOffer(); }
            }).show(stage);
    }

    private void executeTrade() {
        TradeRulesValidator.ValidationResult validation = TradeRulesValidator.validateRules(currentOffer, game.league);
        if (!TradeExecutionService.executeKeepingFormation(game.league, currentOffer)) {
            refreshUI();
            showMessage("TROCA BLOQUEADA", validation.reason);
            return;
        }
        game.requestAutosave();
        restartOffer();
        showMessage("TROCA CONCLUÍDA",
            "A transação foi concluída.\nElencos, contratos, picks e escalações foram atualizados.");
    }

    private void showMessage(String title, String text) {
        Dialog dialog = new Dialog(title, game.skin);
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
        backgroundTexture.dispose();
    }
}
