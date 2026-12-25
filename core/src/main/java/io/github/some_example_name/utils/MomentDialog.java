package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;

import java.util.Locale;

/**
 * Anúncio dos acontecimentos da carreira: contratação, troca, renovação, draft
 * e feitos da rodada. Revela por etapas; um clique em qualquer lugar adianta.
 */
public final class MomentDialog extends GameDialog {
    private static final float WIDTH = 900f;
    private static final float NAME_AT = 0.45f;
    private static final float STATS_AT = 0.80f;
    private static final float STAMP_AT = 1.35f;

    private final Main game;
    private final Table identity = new Table();
    private final Table stats = new Table();
    private String stampText;
    private Color stampColor = StyleFactory.GOLD;
    private int confetti;
    private Texture crest;
    private Runnable onClosed;

    public MomentDialog(Main game, String eyebrow, String title) {
        super("", game.skin);
        this.game = game;
        setName("moment-dialog");
        setModal(true);

        Table content = getContentTable();
        content.pad(26f, 34f, 6f, 34f);
        content.add(text(eyebrow, "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY)).growX().row();
        Label heading = text(title, "font-title", 1f, StyleFactory.GOLD);
        heading.setWrap(true);
        content.add(heading).width(WIDTH - 68f).padTop(4f).row();
        Image rule = new Image(StyleFactory.createSolid(StyleFactory.DARK_GOLD));
        if (Motion.isEnabled()) {
            rule.setOrigin(Align.center);
            rule.setScaleX(0f);
            rule.addAction(Actions.delay(0.15f, Actions.scaleTo(1f, 1f, 0.35f, Interpolation.pow3Out)));
            rule.setOriginX((WIDTH - 68f) / 2f);
        }
        content.add(rule).width(WIDTH - 68f).height(2f).padTop(12f).padBottom(18f).row();
        content.add(identity).width(WIDTH - 68f).row();
        content.add(stats).width(WIDTH - 68f).padTop(16f).padBottom(8f);

        TextButton next = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR");
        next.setName("moment-continue");
        getButtonTable().defaults().width(260f).height(52f);
        button(next, true);
        key(Input.Keys.ENTER, true);
        key(Input.Keys.ESCAPE, true);

        addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { Motion.finish(MomentDialog.this); }
        });
    }

    /** Escudo à esquerda, nome em destaque e uma linha de contexto. */
    public MomentDialog subject(Club club, String name, String detail) {
        identity.clear();
        crest = loadCrest(club);
        if (crest != null) {
            Image image = new Image(new TextureRegionDrawable(crest));
            image.setScaling(Scaling.fit);
            if (Motion.isEnabled()) {
                image.setOrigin(Align.center);
                image.setScale(0.3f);
                image.getColor().a = 0f;
                image.addAction(Actions.delay(0.22f, Actions.parallel(
                    Actions.fadeIn(0.2f), Actions.scaleTo(1f, 1f, 0.45f, Interpolation.swingOut))));
            }
            identity.add(image).size(140f).padRight(26f);
        }
        Table copy = new Table();
        Label title = text(name.toUpperCase(Locale.ROOT), "font-title", 0.86f, StyleFactory.TEXT_PRIMARY);
        title.setAlignment(crest != null ? Align.left : Align.center);
        title.setWrap(true);
        Label line = text(detail, "default", ScreenUI.TEXT_VALUE, StyleFactory.TEXT_SECONDARY);
        line.setAlignment(crest != null ? Align.left : Align.center);
        line.setWrap(true);
        copy.add(title).growX().row();
        copy.add(line).growX().padTop(6f);
        Motion.reveal(title, NAME_AT);
        Motion.reveal(line, NAME_AT + 0.18f);
        identity.add(copy).growX().minWidth(0f);
        return this;
    }

    /** Põe o retrato do protagonista no lugar do escudo, já com a camisa do clube. */
    public MomentDialog face(io.github.some_example_name.model.Player player, Club club) {
        if (player == null || identity.getCells().isEmpty()) return this;
        PlayerPortrait portrait = new PlayerPortrait(player, club).large();
        portrait.getColor().a = 0f;
        portrait.addAction(Actions.delay(Motion.isEnabled() ? .16f : 0f, Actions.fadeIn(.25f)));
        com.badlogic.gdx.scenes.scene2d.Actor crestImage = crest == null ? null : identity.getCells().first().getActor();
        com.badlogic.gdx.scenes.scene2d.Actor copy = identity.getCells().peek().getActor();
        identity.clearChildren();
        identity.add(portrait).size(190f).padRight(20f);
        if (crestImage != null) identity.add(crestImage).size(96f).padRight(20f);
        identity.add(copy).growX().minWidth(0f);
        return this;
    }

    public MomentDialog stat(String caption, int value, Color color) {
        Label number = addStat(caption, String.valueOf(value), color);
        Motion.countUp(number, "", value, "", STATS_AT + stats.getChildren().size * 0.10f);
        return this;
    }

    public MomentDialog stat(String caption, String value, Color color) {
        addStat(caption, value, color);
        return this;
    }

    private Label addStat(String caption, String value, Color color) {
        Table box = ScreenUI.createSubtlePanel();
        box.pad(8f, 12f, 8f, 12f);
        Label title = text(caption, "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY);
        Label number = text(value, "font-heading", 1f, color);
        number.setEllipsis(true);
        box.add(title).growX().row();
        box.add(number).growX().minWidth(0f).padTop(2f);
        stats.add(box).growX().uniformX().minWidth(0f).pad(0f, 5f, 0f, 5f);
        Motion.reveal(box, STATS_AT + stats.getChildren().size * 0.10f);
        return number;
    }

    /** Palavra final, batida como carimbo sobre a ficha. */
    public MomentDialog stamp(String text, Color color) {
        stampText = text;
        stampColor = color;
        return this;
    }

    /** Papel picado e som de conquista; reservado ao que é bom para o clube. */
    public MomentDialog celebrate(boolean special) {
        confetti = special ? 150 : 60;
        return this;
    }

    public MomentDialog onClosed(Runnable action) {
        onClosed = action;
        return this;
    }

    @Override public Dialog show(Stage stage) {
        if (stampText != null) addStamp();
        super.show(stage);
        if (confetti > 0) {
            if (Motion.isEnabled()) addAction(Actions.delay(stampText != null ? STAMP_AT + 0.2f : NAME_AT, Actions.run(this::burst)));
            Motion.play(game, GameAudio.Cue.ACHIEVEMENT);
        }
        return this;
    }

    private void addStamp() {
        Label label = text(stampText, "font-title", 0.62f, stampColor);
        Table frame = new Table();
        frame.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, stampColor));
        frame.pad(6f, 20f, 6f, 20f);
        frame.add(label);
        Container<Table> stamp = new Container<>(frame);
        stamp.setTransform(true);
        stamp.setTouchable(Touchable.disabled);
        stamp.pack();
        stamp.setOrigin(Align.center);
        stamp.setRotation(-5f);
        identity.add(stamp).size(stamp.getWidth(), stamp.getHeight()).padLeft(18f).padRight(12f);
        Motion.stamp(stamp, STAMP_AT, () -> Motion.play(game, GameAudio.Cue.STAMP));
    }

    private void burst() {
        ConfettiBurst burst = new ConfettiBurst(confetti, getWidth() + 80f);
        burst.setPosition(-40f, 40f);
        addActor(burst);
    }

    @Override protected void result(Object object) {
        Runnable action = onClosed;
        onClosed = null;
        if (action != null) action.run();
    }

    @Override public boolean remove() {
        boolean removed = super.remove();
        if (removed && crest != null) {
            crest.dispose();
            crest = null;
        }
        return removed;
    }

    private static Texture loadCrest(Club club) {
        String path = club == null ? null : club.getLogoPath();
        if (path == null || path.isEmpty()) return null;
        try {
            return Gdx.files.internal(path).exists() ? ClubLogoAssets.load(path) : null;
        } catch (RuntimeException failure) {
            Gdx.app.error("WFL-MOMENTO", "Escudo indisponível: " + path, failure);
            return null;
        }
    }

    private Label text(String value, String style, float scale, Color color) {
        Label label = new Label(value == null ? "" : value, getSkin(), style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }
}
