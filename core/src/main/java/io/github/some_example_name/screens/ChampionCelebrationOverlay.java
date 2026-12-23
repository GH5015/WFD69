package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Festa do título, exibida quando o clube do usuário vence a final. */
final class ChampionCelebrationOverlay extends Stack implements Disposable {
    private final Skin skin;
    private final Runnable onFinished;
    private ChampionCelebrationActor confetti;
    private boolean closing;

    ChampionCelebrationOverlay(Skin skin, Match match, Club champion, Texture logoTexture, int season, Runnable onFinished) {
        this.skin = skin;
        this.onFinished = onFinished;
        setName("champion-celebration-overlay");
        setFillParent(true);
        setTouchable(Touchable.enabled);

        Image curtain = new Image(StyleFactory.createSolid(new Color(.005f, .035f, .022f, .96f)));
        curtain.setFillParent(true);
        add(curtain);
        confetti = new ChampionCelebrationActor(47L * season + champion.getName().hashCode());
        add(confetti);

        Container<Table> holder = new Container<>(createCard(match, champion, logoTexture, season));
        holder.center();
        holder.maxWidth(900f);
        holder.maxHeight(830f);
        holder.pad(38f);
        add(holder);
    }

    private Table createCard(Match match, Club champion, Texture logoTexture, int season) {
        Table card = new Table();
        card.setTransform(true);
        card.background(StyleFactory.createRoundedPanel(Color.valueOf("071811F2"), StyleFactory.GOLD));
        card.pad(30f, 58f, 32f, 58f);

        Club opponent = champion == match.getHomeTeam() ? match.getAwayTeam() : match.getHomeTeam();
        String result = match.getHomeTeam().getName() + "  " + match.getHomeGoals() + "  —  "
            + match.getAwayGoals() + "  " + match.getAwayTeam().getName();
        if (match.hasPenaltyShootout()) {
            result += "\nPÊNALTIS  " + match.getHomePenaltyGoals() + "  —  " + match.getAwayPenaltyGoals();
        }
        Label title = label("CAMPEÃO DA WFL", "font-title", 1.34f, StyleFactory.GOLD);
        Group trophy = createTrophy();
        Label message = label("Uma campanha para a história. " + opponent.getName()
            + " ficou pelo caminho na grande final.", "default", .53f, StyleFactory.TEXT_MUTED);
        message.setWrap(true);
        TextButton next = ScreenUI.createPrimaryButton(skin, "CONTINUAR PARA O RELATÓRIO");
        next.setName("champion-celebration-continue");
        next.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { finish(); }
        });

        card.add(label("FINAL ENCERRADA  •  TEMPORADA " + season, "font-bold", .55f, StyleFactory.CREME_AGED))
            .growX().height(42f).row();
        card.add(title).growX().height(104f).padTop(4f).row();
        card.add(trophy).size(112f, 88f).padBottom(10f).row();
        if (logoTexture != null) {
            Image logo = new Image(new TextureRegionDrawable(logoTexture));
            logo.setScaling(Scaling.fit);
            card.add(logo).size(142f).padBottom(12f).row();
            logo.getColor().a = 0f;
            logo.setOrigin(Align.center);
            logo.setScale(.35f);
            logo.addAction(Actions.sequence(Actions.delay(.55f), Actions.parallel(
                Actions.fadeIn(.45f), Actions.scaleTo(1f, 1f, .70f, Interpolation.swingOut))));
        }
        card.add(label(champion.getName().toUpperCase(Locale.ROOT), "font-title", .86f, Color.WHITE))
            .growX().height(66f).row();
        card.add(label(result, "font-bold", .64f, StyleFactory.CREME_AGED))
            .growX().height(match.hasPenaltyShootout() ? 78f : 52f).padTop(8f).row();
        card.add(message).width(680f).height(56f).padTop(10f).row();
        card.add(next).width(410f).height(62f).padTop(22f);

        card.getColor().a = 0f;
        card.setScale(.84f);
        card.addAction(Actions.parallel(
            Actions.fadeIn(.55f, Interpolation.fade), Actions.scaleTo(1f, 1f, .72f, Interpolation.swingOut)));
        title.getColor().a = 0f;
        title.addAction(Actions.sequence(Actions.delay(.25f), Actions.fadeIn(.65f, Interpolation.fade)));
        trophy.setOrigin(Align.center);
        trophy.setScale(.25f);
        trophy.getColor().a = 0f;
        trophy.addAction(Actions.sequence(
            Actions.delay(.38f),
            Actions.parallel(Actions.fadeIn(.35f), Actions.scaleTo(1f, 1f, .62f, Interpolation.swingOut)),
            Actions.forever(Actions.sequence(
                Actions.scaleTo(1.06f, 1.06f, .75f, Interpolation.sine),
                Actions.scaleTo(1f, 1f, .75f, Interpolation.sine)))));
        next.getColor().a = 0f;
        next.addAction(Actions.sequence(Actions.delay(1.15f), Actions.fadeIn(.45f)));
        return card;
    }

    private void finish() {
        if (closing) return;
        closing = true;
        setTouchable(Touchable.disabled);
        addAction(Actions.sequence(Actions.fadeOut(.30f, Interpolation.fade), Actions.run(() -> {
            remove();
            dispose();
            onFinished.run();
        })));
    }

    @Override
    public void dispose() {
        if (confetti != null) confetti.dispose();
        confetti = null;
    }

    private Label label(String text, String style, float scale, Color color) {
        Label label = new Label(text, skin, style);
        label.setColor(color);
        label.setFontScale(scale);
        label.setAlignment(Align.center);
        return label;
    }

    private static Group createTrophy() {
        Group trophy = new Group();
        trophy.setTransform(true);
        trophy.setSize(112f, 88f);
        Drawable gold = StyleFactory.createSolid(StyleFactory.PLAYOFF_GOLD);
        Drawable shade = StyleFactory.createSolid(StyleFactory.DARK_GOLD);
        addPiece(trophy, gold, 15f, 70f, 82f, 8f, 0f);
        addPiece(trophy, gold, 22f, 55f, 68f, 16f, 0f);
        addPiece(trophy, gold, 30f, 41f, 52f, 15f, 0f);
        addPiece(trophy, shade, 49f, 22f, 14f, 20f, 0f);
        addPiece(trophy, gold, 35f, 13f, 42f, 9f, 0f);
        addPiece(trophy, gold, 27f, 6f, 58f, 8f, 0f);
        addPiece(trophy, gold, 6f, 54f, 28f, 7f, -35f);
        addPiece(trophy, gold, 78f, 54f, 28f, 7f, 35f);
        return trophy;
    }

    private static void addPiece(Group trophy, Drawable drawable, float x, float y, float width, float height, float rotation) {
        Image piece = new Image(drawable);
        piece.setBounds(x, y, width, height);
        piece.setOrigin(Align.center);
        piece.setRotation(rotation);
        trophy.addActor(piece);
    }
}
