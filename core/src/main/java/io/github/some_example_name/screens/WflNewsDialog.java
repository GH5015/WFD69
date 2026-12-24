package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.NewsEra;
import io.github.some_example_name.model.NewsEvent;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import java.util.List;

/** Abre a edição semanal no meio da época: jornal, televisão, teletexto, portal ou celular. */
public final class WflNewsDialog {
    private static final float FOOTER_HEIGHT = 64f;

    private WflNewsDialog() { }

    /** Texto do botão que abre a última edição. */
    public static String openLabel(Main game) {
        List<NewsEvent> edition = game.league.getLatestNewsEdition();
        return NewsEra.of(edition.isEmpty() ? null : edition.get(0).getDate(), game.league.getCurrentSeason()).getOpenLabel();
    }

    public static void showLatest(Stage stage, Main game) {
        if (stage == null || game == null || game.league == null) return;
        List<NewsEvent> edition = game.league.getLatestNewsEdition();
        if (!edition.isEmpty()) show(stage, game, edition);
    }

    public static boolean showPending(Stage stage, Main game) {
        if (stage == null || game == null || game.league == null || !game.league.isWeeklyNewsPending()) return false;
        if ("OFFSEASON".equalsIgnoreCase(game.league.getCurrentStage())) {
            // Evita que uma edição pendente da temporada anterior cubra as
            // rotinas da Off Season ao trocar de tela ou avançar a data.
            game.league.markWeeklyNewsDisplayed();
            return false;
        }
        List<NewsEvent> edition = game.league.getLatestNewsEdition();
        if (edition.isEmpty()) return false;
        show(stage, game, edition);
        game.league.markWeeklyNewsDisplayed();
        return true;
    }

    private static void show(Stage stage, Main game, List<NewsEvent> events) {
        NewsEdition edition = new NewsEdition(game, events);
        if (edition.era == NewsEra.PAPER) showPaper(stage, game, edition);
        else showDevice(stage, game, edition);
    }

    private static NewsDevice createDevice(Main game, NewsEdition edition) {
        switch (edition.era) {
            case TELEVISION: return new NewsTelevision(game, edition);
            case TELETEXT: return new NewsTeletext(game, edition);
            case PORTAL: return new NewsPortal(game, edition);
            default: return new NewsPhone(game, edition);
        }
    }

    /** O aparelho fica solto sobre a tela escurecida, com os controles embaixo. */
    private static void showDevice(Stage stage, Main game, NewsEdition edition) {
        final NewsDevice device = createDevice(game, edition);
        final Dialog dialog = new GameDialog("", game.skin) {
            @Override public boolean remove() {
                boolean removed = super.remove();
                if (removed) device.dispose();
                return removed;
            }
        };
        prepare(dialog);
        dialog.setBackground((com.badlogic.gdx.scenes.scene2d.utils.Drawable) null);
        dialog.pad(0f);
        dialog.getContentTable().pad(0f);
        float reserved = FOOTER_HEIGHT + 64f;
        if (edition.debut) {
            Label debut = new Label(edition.year() + "  •  " + NewsEdition.upper(edition.era.getAnnouncement()), game.skin, "font-bold");
            debut.setName("era-debut");
            debut.setFontScale(ScreenUI.TEXT_VALUE);
            debut.setColor(StyleFactory.GOLD);
            debut.setAlignment(Align.center);
            dialog.getContentTable().add(debut).height(44f).padBottom(8f).row();
            Motion.reveal(debut, 0.9f);
            reserved += 52f;
        }
        float scale = device.fit(stage.getWidth() - 80f, stage.getHeight() - reserved);
        dialog.getContentTable().add(device).size(device.getDesignWidth() * scale, device.getDesignHeight() * scale);

        Table bar = new Table();
        bar.setBackground(StyleFactory.createRoundedPanel(Color.valueOf("071A12"), StyleFactory.GOLD));
        bar.pad(6f, 18f, 6f, 18f);
        if (device.getBlockCount() > 1) {
            bar.add(arrow(game, device, "‹", -1)).size(64f, 48f).padRight(8f);
            bar.add(arrow(game, device, "›", 1)).size(64f, 48f).padRight(18f);
        }
        bar.add(createHint(game, device.hint())).padRight(24f);
        bar.add(createClose(game, dialog, edition.era)).size(300f, 48f);
        dialog.getButtonTable().pad(0f);
        dialog.getButtonTable().add(bar).height(FOOTER_HEIGHT).padTop(10f);

        final ScrollPane scroll = device.getScroll();
        dialog.addListener(new InputListener() {
            @Override public boolean keyDown(InputEvent event, int key) {
                if (key == Input.Keys.LEFT || key == Input.Keys.RIGHT) {
                    device.step(key == Input.Keys.LEFT ? -1 : 1);
                } else if (scroll != null && (key == Input.Keys.UP || key == Input.Keys.DOWN)) {
                    scroll.setScrollY(scroll.getScrollY() + (key == Input.Keys.UP ? -160f : 160f));
                } else return false;
                return true;
            }
        });
        dialog.show(stage);
        if (scroll != null) stage.setScrollFocus(scroll);
        Motion.play(game, device.cue());
        if (Motion.isEnabled()) device.turnOn();
    }

    private static TextButton arrow(Main game, final NewsDevice device, String symbol, final int direction) {
        TextButton button = ScreenUI.createSecondaryButton(game.skin, symbol);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { device.step(direction); }
        });
        return button;
    }

    private static void prepare(Dialog dialog) {
        dialog.setModal(true);
        dialog.setMovable(false);
        dialog.getTitleTable().clear();
        dialog.getContentTable().clear();
        dialog.key(Input.Keys.ENTER, true);
        dialog.key(Input.Keys.ESCAPE, true);
    }

    private static Label createHint(Main game, String text) {
        Label hint = new Label(text, game.skin);
        hint.setFontScale(.55f);
        hint.setColor(StyleFactory.CREME_AGED);
        return hint;
    }

    private static TextButton createClose(Main game, final Dialog dialog, NewsEra era) {
        TextButton close = ScreenUI.createPrimaryButton(game.skin, era.getCloseLabel());
        close.getLabel().setFontScale(.62f);
        close.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { dialog.hide(); }
        });
        return close;
    }

    private static void showPaper(Stage stage, Main game, NewsEdition edition) {
        final Texture paperTexture = new Texture("jornal.png");
        paperTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        final Image flyingPaper = new Image(NewsPaper.paperRegion(paperTexture));
        Dialog dialog = new GameDialog("", game.skin) {
            private boolean disposed;
            @Override protected Action openingAction() {
                return Motion.isEnabled() ? Actions.sequence(Actions.alpha(0f), Actions.delay(NewsPaper.LANDING),
                    Actions.fadeIn(0.18f, Interpolation.fade)) : super.openingAction();
            }
            @Override public boolean remove() {
                boolean removed = super.remove();
                // A textura ainda é usada pelo fade de fechamento.
                if (removed && !disposed) {
                    disposed = true;
                    flyingPaper.remove();
                    paperTexture.dispose();
                }
                return removed;
            }
        };
        prepare(dialog);
        dialog.setBackground(StyleFactory.createRoundedPanel(Color.valueOf("071A12"), StyleFactory.GOLD));
        dialog.getContentTable().pad(12f);

        NewsPaper newspaper = NewsPaper.create(game, edition, paperTexture);
        float paperWidth = Math.min(1100f, stage.getWidth() - 110f);
        float viewportHeight = Math.min(1150f, stage.getHeight() - 150f);
        newspaper.setReadingWidth(paperWidth);
        Table paperContainer = new Table();
        paperContainer.add(newspaper).size(paperWidth, newspaper.getPrefHeight());
        ScrollPane scroll = new ScrollPane(paperContainer, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        scroll.setName("news-scroll");
        dialog.getContentTable().add(scroll).width(paperWidth + 20f).height(viewportHeight);

        Table footer = dialog.getButtonTable();
        footer.pad(6f, 18f, 14f, 18f);
        footer.add(createHint(game, "ROLE PARA LER • RESULTADOS E TOP 4 NO RODAPÉ")).expandX().left().padRight(18f);
        footer.add(createClose(game, dialog, edition.era)).width(280f).height(52f);
        dialog.show(stage);
        dialog.setPosition((stage.getWidth() - dialog.getWidth()) / 2f, (stage.getHeight() - dialog.getHeight()) / 2f);
        stage.setScrollFocus(scroll);
        scroll.setScrollY(0f);
        Motion.play(game, GameAudio.Cue.PAPER);
        if (Motion.isEnabled()) NewsPaper.land(stage, dialog, newspaper, flyingPaper);
    }
}
