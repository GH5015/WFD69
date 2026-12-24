package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;

/**
 * Base de todos os diálogos do jogo. Dá a cada um a mesma moldura, título
 * centralizado dentro dela, corpo legível e botões iguais aos das telas.
 */
public class GameDialog extends Dialog {
    private static final float TEXT_WIDTH = 620f;
    private static final float TITLE_HEIGHT = 64f;
    private static final float SCREEN_MARGIN = 24f;
    private static final float OPENING = 0.26f;

    private float age;

    public GameDialog(String title, Skin skin) {
        super(title == null ? "" : title, skin);
        applyLayout();
    }

    public GameDialog(String title, Window.WindowStyle style) {
        super(title == null ? "" : title, style);
        applyLayout();
    }

    private void applyLayout() {
        setMovable(false);
        boolean titled = getTitleLabel().getText().length() > 0;
        pad(titled ? TITLE_HEIGHT : 10f, 10f, 10f, 10f);
        if (titled) {
            getTitleLabel().setFontScale(ScreenUI.TEXT_HEADING);
            getTitleLabel().setAlignment(Align.center);
            getTitleTable().padTop(8f);
        }
        getContentTable().pad(6f, 18f, 6f, 18f);
        getButtonTable().pad(8f, 14f, 10f, 14f);
        getButtonTable().defaults().minWidth(150f).minHeight(48f);
    }

    @Override
    public Dialog text(String text, Label.LabelStyle style) {
        Label label = new Label(text == null ? "" : text, style);
        label.setFontScale(ScreenUI.TEXT_VALUE);
        label.setColor(StyleFactory.TEXT_SECONDARY);
        label.setAlignment(Align.center);
        label.setWrap(true);
        getContentTable().add(label).width(TEXT_WIDTH).pad(16f, 12f, 16f, 12f);
        return this;
    }

    @Override
    public Dialog button(String text, Object object, TextButton.TextButtonStyle style) {
        return button(ScreenUI.createSecondaryButton(getSkin(), text), object);
    }

    @Override
    public Dialog show(Stage stage) {
        // A moldura é sempre a da janela: um segundo quadro no conteúdo
        // deixava os botões fora dele e a borda duplicada.
        if (StyleFactory.isDialogBoard(getContentTable().getBackground())) {
            getContentTable().setBackground((Drawable) null);
        }
        Action opening = openingAction();
        if (opening == null) super.show(stage);
        else super.show(stage, opening);
        keepInside(stage);
        return this;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (age < OPENING) age += delta;
    }

    /**
     * Abre com um leve salto. A escala existe só durante o desenho: posição,
     * tamanho e área de clique já são os definitivos.
     */
    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (age >= OPENING || !Motion.isEnabled()) {
            super.draw(batch, parentAlpha);
            return;
        }
        // O Window só desenha o título no lugar certo com a transformação ligada.
        boolean transformed = isTransform();
        setOrigin(Align.center);
        setScale(Interpolation.swingOut.apply(0.92f, 1f, age / OPENING));
        setTransform(true);
        super.draw(batch, parentAlpha);
        setTransform(transformed);
        setScale(1f);
    }

    /** Entrada própria do diálogo; null usa o fade padrão. */
    protected Action openingAction() { return null; }

    /** Garante que nenhum diálogo passe das bordas da tela. */
    private void keepInside(Stage stage) {
        float width = Math.min(getWidth(), stage.getWidth() - SCREEN_MARGIN * 2f);
        float height = Math.min(getHeight(), stage.getHeight() - SCREEN_MARGIN * 2f);
        if (width != getWidth() || height != getHeight()) setSize(width, height);
        setPosition(Math.round((stage.getWidth() - width) / 2f), Math.round((stage.getHeight() - height) / 2f));
    }
}
