package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Timer;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.SaveGameService;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Diálogos da sessão desenhados por cima de qualquer tela: confirmação de saída
 * e avisos do salvamento automático. Enquanto aberto, segura a entrada e os
 * timers, para a partida não correr atrás da pergunta.
 */
public final class SessionOverlay {
    private final Main game;
    private Stage stage;
    private InputProcessor previousInput;

    public SessionOverlay(Main game) { this.game = game; }

    public boolean isOpen() { return stage != null; }
    /** Exposto para os testes de interface. */
    public Stage getStage() { return stage; }

    public void showExitConfirmation() {
        if (isOpen()) return;
        open();
        boolean matchRunning = game.isMatchInProgress();
        boolean canSave = game.playerClub != null && !matchRunning;
        Dialog confirm = new GameDialog("SAIR DO JOGO", game.skin) {
            @Override protected void result(Object choice) {
                if ("save".equals(choice)) saveAndExit();
                else if ("exit".equals(choice)) Gdx.app.exit();
                else close();
            }
        };
        confirm.setName("exit-confirmation");
        confirm.text(canSave ? "Deseja salvar o progresso antes de sair?"
            : matchRunning ? "A partida em andamento será perdida.\nA carreira volta ao último salvamento."
            : "Sem um clube, a carreira não pode ser salva agora.\nEla volta ao último salvamento.");
        confirm.button("CANCELAR", "cancel");
        confirm.button(canSave ? "SAIR SEM SALVAR" : "SAIR MESMO ASSIM", "exit");
        if (canSave) confirm.button("SALVAR E SAIR", "save");
        confirm.key(Input.Keys.ESCAPE, "cancel");
        confirm.show(stage);
    }

    public void showNotice(String title, String message) {
        if (isOpen()) return;
        open();
        notice(title, message);
    }

    private void notice(String title, String message) {
        Dialog dialog = new GameDialog(title, game.skin) {
            @Override protected void result(Object choice) { close(); }
        };
        dialog.setName("session-notice");
        dialog.text(message);
        dialog.button("OK", "ok");
        dialog.key(Input.Keys.ESCAPE, "ok");
        dialog.show(stage);
    }

    private void saveAndExit() {
        try {
            SaveGameService.save(game);
            Gdx.app.exit();
        } catch (Exception failure) {
            Gdx.app.error("WFL-SAVE", "Falha ao salvar antes de sair.", failure);
            notice("ERRO AO SALVAR", "Não foi possível salvar. A carreira continua aberta.\n" + failure.getMessage());
        }
    }

    private void open() {
        stage = new Stage(new ResponsiveViewport());
        stage.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        Image curtain = new Image(StyleFactory.createSolid(new Color(0f, .03f, .02f, .72f)));
        curtain.setFillParent(true);
        stage.addActor(curtain);
        previousInput = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(stage);
        Timer.instance().stop();
    }

    private void close() {
        Stage closing = stage;
        stage = null;
        Gdx.input.setInputProcessor(previousInput);
        previousInput = null;
        Timer.instance().start();
        // O próprio stage ainda está processando o clique que o fechou.
        Gdx.app.postRunnable(closing::dispose);
    }

    public void render() {
        if (!isOpen()) return;
        stage.act();
        if (isOpen()) stage.draw();
    }

    public void resize(int width, int height) {
        if (isOpen()) stage.getViewport().update(width, height, true);
    }

    public void dispose() {
        if (stage != null) stage.dispose();
        stage = null;
    }
}
