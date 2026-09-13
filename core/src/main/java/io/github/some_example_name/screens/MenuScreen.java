package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.SaveGameService;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.ScreenUI;

public class MenuScreen implements Screen {
    private final Main game;
    private Stage stage;
    private Texture backgroundTexture;

    public MenuScreen(Main game) {
        this.game = game;
        this.stage = new Stage(new ResponsiveViewport());
        this.backgroundTexture = new Texture(Gdx.files.internal("background.png"));
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        stage.clear();

        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Image bgImage = new Image(backgroundTexture);
        bgImage.setFillParent(true);
        stage.addActor(bgImage);
        bgImage.toBack();

        Image overlay = new Image(StyleFactory.createSolid(new Color(0, 0, 0, 0.12f)));
        overlay.setFillParent(true);
        stage.addActor(overlay);

        Table uiTable = new Table();
        uiTable.setFillParent(true);
        uiTable.bottom().padBottom(60);
        stage.addActor(uiTable);

        ImageTextButton startButton = IconTextButton.create(
                "INICIAR CARREIRA", game.skin, "Icons8/icons8-ligar-50.png");
        startButton.setName("menu-start-button");
        startButton.getLabel().setFontScale(0.68f);
        startButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!game.hasActiveCareer()) { startNewCareer(); return; }
                Dialog confirm = new Dialog("NOVA CARREIRA", game.skin) {
                    @Override protected void result(Object choice) {
                        if (Boolean.TRUE.equals(choice)) startNewCareer();
                    }
                };
                confirm.text("Iniciar uma nova carreira em 1969?\nO progresso atual não salvo será descartado.");
                confirm.button("CANCELAR", false);
                confirm.button("INICIAR NOVA", true);
                confirm.key(com.badlogic.gdx.Input.Keys.ESCAPE, false);
                confirm.show(stage);
            }
        });

        ImageTextButton loadButton = IconTextButton.create(
                "CARREGAR PARTIDA", game.skin, "Icons8/icons8-abrir-pasta-50.png");
        loadButton.setName("menu-load-button");
        loadButton.setDisabled(!SaveGameService.hasSave());
        if (loadButton.isDisabled()) loadButton.getLabel().setColor(Color.GRAY);
        loadButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (loadButton.isDisabled()) return;
                SaveSlotDialog.showLoad(game, stage, recovered -> {
                    if (recovered) {
                        Dialog recoveredDialog = new Dialog("CARREIRA RECUPERADA", game.skin) {
                            @Override protected void result(Object choice) { continueCareer(); }
                        };
                        recoveredDialog.text("Foi carregada a última cópia de segurança válida.\nO arquivo original foi preservado.");
                        recoveredDialog.button("CONTINUAR");
                        recoveredDialog.show(stage);
                    } else {
                        continueCareer();
                    }
                });
            }
        });

        ImageTextButton settingsButton = IconTextButton.create(
                "CONFIGURAÇÕES", game.skin, "Icons8/icons8-configurações-50.png");
        settingsButton.setName("menu-settings-button");
        settingsButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                SettingsDialog.show(game, stage);
            }
        });

        ImageTextButton exitButton = IconTextButton.create("SAIR", game.skin, "Icons8/icons8-sair-50.png");
        exitButton.setName("menu-exit-button");
        exitButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!game.hasActiveCareer()) { Gdx.app.exit(); return; }
                Dialog confirm = new Dialog("SAIR DO JOGO", game.skin) {
                    @Override protected void result(Object choice) {
                        if ("save".equals(choice)) {
                            try { SaveGameService.save(game); Gdx.app.exit(); }
                            catch (Exception failure) {
                                Dialog error = new Dialog("ERRO AO SALVAR", game.skin);
                                error.text("Não foi possível salvar. A carreira continua aberta.");
                                error.button("VOLTAR"); error.show(stage);
                                Gdx.app.error("WFL-SAVE", "Falha ao salvar antes de sair.", failure);
                            }
                        } else if ("exit".equals(choice)) Gdx.app.exit();
                    }
                };
                confirm.text("Deseja salvar o progresso antes de sair?");
                confirm.button("CANCELAR", "cancel");
                confirm.button("SAIR SEM SALVAR", "exit");
                confirm.button("SALVAR E SAIR", "save");
                confirm.key(com.badlogic.gdx.Input.Keys.ESCAPE, "cancel");
                confirm.show(stage);
            }
        });

        Table actions = new Table();
        if (game.hasActiveCareer()) {
            com.badlogic.gdx.scenes.scene2d.ui.TextButton resume = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR CARREIRA");
            resume.setName("menu-continue-button");
            resume.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { continueCareer(); }
            });
            uiTable.add(resume).width(350).height(62).padBottom(12).row();
        }
        actions.add(startButton).width(330).height(68).padRight(12);
        actions.add(loadButton).width(275).height(58).padRight(12);
        actions.add(settingsButton).width(245).height(58).padRight(12);
        actions.add(exitButton).width(135).height(54);
        uiTable.add(actions).row();
        Table information = new Table();
        com.badlogic.gdx.scenes.scene2d.ui.TextButton help = ScreenUI.createInteractiveButton("COMO JOGAR", game.skin);
        help.setName("menu-help-button");
        help.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { GameHelpDialog.show(game, stage); }
        });
        information.add(help).width(190).height(38).padRight(18);
        information.add(ScreenUI.createSubtitle(game.skin, "WFL  •  GERENCIE UM CLUBE. CONSTRUA UMA HISTÓRIA."));
        uiTable.add(information).padTop(16);
    }

    private void startNewCareer() {
        game.initializeNewCareer();
        game.setScreen(new CareerIntroScreen(game, () -> new ClubSelectionScreen(game)));
    }

    private void continueCareer() {
        if (game.managerCareer.isUnemployed()) game.setScreen(new UnemployedScreen(game));
        else if ("OFFSEASON".equals(game.league.getCurrentStage())) game.setScreen(new OffSeasonScreen(game, game.playerClub));
        else game.setScreen(new ClubManagementScreen(game, game.playerClub));
    }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act();
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}
    @Override public void dispose() {
        stage.dispose();
        if (backgroundTexture != null) backgroundTexture.dispose();
    }
}
