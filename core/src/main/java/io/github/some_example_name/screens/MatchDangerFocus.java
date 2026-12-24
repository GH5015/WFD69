package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/**
 * Escurece somente a área fora do campo durante um ataque perigoso. Quatro
 * faixas deixam uma janela transparente ao redor do gramado, preservando a
 * leitura da jogada.
 */
final class MatchDangerFocus {
    private final Stage stage;
    private final MiniTacticalField field;
    private final ScrollPane narrationArea;
    private final ClubColors[] colors;
    private final Group layer = new Group();
    private final Image[] shades = new Image[4];
    private final Table banner = new Table();
    private final Table narration = new Table();
    private final Label bannerLabel;
    private final Label clubLabel;
    private final Label phaseLabel;
    private final Label headlineLabel;
    private final Label commentaryLabel;
    private boolean visible;

    MatchDangerFocus(Skin skin, Stage stage, MiniTacticalField field, ScrollPane narrationArea, ClubColors[] colors) {
        this.colors = colors;
        this.stage = stage;
        this.field = field;
        this.narrationArea = narrationArea;
        layer.setName("match-danger-focus");
        layer.setTouchable(Touchable.disabled);
        layer.setVisible(false);
        layer.getColor().a = 0f;

        for (int index = 0; index < shades.length; index++) {
            shades[index] = new Image(StyleFactory.createSolid(new Color(0f, 0.015f, 0.01f, 0.74f)));
            layer.addActor(shades[index]);
        }

        banner.setBackground(StyleFactory.createRoundedPanel(
            new Color(0.035f, 0.10f, 0.065f, 0.98f), StyleFactory.PLAYOFF_GOLD));
        bannerLabel = bold(skin, "", StyleFactory.SOFT_YELLOW, Align.center, ScreenUI.TEXT_VALUE);
        banner.add(bannerLabel).pad(9f, 22f, 9f, 22f);
        layer.addActor(banner);

        narration.setTransform(true);
        narration.setOrigin(Align.center);
        narration.setBackground(StyleFactory.createRoundedPanel(
            new Color(0.018f, 0.055f, 0.04f, 0.98f), StyleFactory.PLAYOFF_GOLD));
        narration.pad(9f, 12f, 10f, 12f);

        clubLabel = bold(skin, "●  TRANSMISSÃO AO VIVO", ScreenUI.SUCCESS, Align.left, ScreenUI.TEXT_CAPTION);
        phaseLabel = bold(skin, "PERIGO 1/3", StyleFactory.SOFT_YELLOW, Align.right, ScreenUI.TEXT_CAPTION);
        Table header = new Table();
        clubLabel.setEllipsis(true);
        header.add(clubLabel).growX().minWidth(0f).left();
        header.add(phaseLabel).right().padLeft(10f);
        narration.add(header).growX().padBottom(5f).row();

        headlineLabel = bold(skin, "A JOGADA GANHA PERIGO", StyleFactory.SOFT_YELLOW, Align.left, ScreenUI.TEXT_CAPTION);
        narration.add(headlineLabel).growX().left().padBottom(3f).row();

        commentaryLabel = new Label("", skin, "font-bold");
        commentaryLabel.setFontScale(ScreenUI.TEXT_BODY);
        commentaryLabel.setColor(Color.WHITE);
        commentaryLabel.setAlignment(Align.left);
        commentaryLabel.setWrap(true);
        narration.add(commentaryLabel).growX().height(66f).left();
        layer.addActor(narration);

        stage.addActor(layer);
        layout();
    }

    boolean isVisible() { return visible; }

    void show() { show("ATAQUE PERIGOSO"); }

    void show(String title) {
        bannerLabel.setText("⚠  " + title);
        layout();
        field.setDangerFocus(true);
        if (visible) return;

        visible = true;
        layer.clearActions();
        layer.setVisible(true);
        layer.getColor().a = 0f;
        layer.addAction(Actions.fadeIn(0.20f, Interpolation.fade));

        banner.clearActions();
        banner.setTransform(true);
        banner.setOrigin(Align.center);
        banner.setScale(.96f);
        banner.addAction(Actions.sequence(
            Actions.scaleTo(1.035f, 1.035f, .13f, Interpolation.sineOut),
            Actions.scaleTo(1f, 1f, .16f, Interpolation.sine)));
    }

    void hide() {
        field.setDangerFocus(false);
        if (!visible) return;
        visible = false;
        layer.clearActions();
        layer.addAction(Actions.sequence(Actions.fadeOut(0.16f, Interpolation.fade), Actions.visible(false)));
    }

    void narrate(Club attacker, boolean awayAttacks, String timestamp, String commentary, PossessionSequence.Phase phase) {
        String clubName = attacker == null ? "ATAQUE EM CURSO" : attacker.getName().toUpperCase(Locale.ROOT);
        Color phaseColor = MatchDangerText.color(phase);
        clubLabel.setText("●  AO VIVO  •  " + clubName + " ATACA");
        clubLabel.setColor(colors[awayAttacks ? 1 : 0].accent);
        phaseLabel.setText(MatchDangerText.intensity(phase));
        phaseLabel.setColor(phaseColor);
        headlineLabel.setText(MatchDangerText.headline(phase, commentary));
        headlineLabel.setColor(phaseColor);
        commentaryLabel.setText((timestamp == null ? "" : timestamp + "  •  ")
            + (commentary == null ? "A jogada segue viva..." : commentary));

        narration.clearActions();
        narration.setScale(.985f);
        narration.addAction(Actions.sequence(
            Actions.scaleTo(1.018f, 1.018f, .11f, Interpolation.sineOut),
            Actions.scaleTo(1f, 1f, .17f, Interpolation.sine)));
        commentaryLabel.clearActions();
        commentaryLabel.getColor().a = .55f;
        commentaryLabel.addAction(Actions.fadeIn(.14f, Interpolation.fade));
    }

    void layout() {
        float worldWidth = stage.getViewport().getWorldWidth();
        float worldHeight = stage.getViewport().getWorldHeight();
        layer.setBounds(0f, 0f, worldWidth, worldHeight);

        Vector2 origin = field.localToStageCoordinates(new Vector2(0f, 0f));
        float margin = 34f;
        float left = MathUtils.clamp(origin.x - margin, 0f, worldWidth);
        float bottom = MathUtils.clamp(origin.y - margin, 0f, worldHeight);
        float right = MathUtils.clamp(origin.x + field.getWidth() + margin, 0f, worldWidth);
        float top = MathUtils.clamp(origin.y + field.getHeight() + margin, 0f, worldHeight);
        float width = Math.max(0f, right - left);
        float height = Math.max(0f, top - bottom);

        shades[0].setBounds(0f, 0f, worldWidth, bottom);
        shades[1].setBounds(0f, top, worldWidth, Math.max(0f, worldHeight - top));
        shades[2].setBounds(0f, bottom, left, height);
        shades[3].setBounds(right, bottom, Math.max(0f, worldWidth - right), height);

        banner.pack();
        banner.setPosition(
            left + (width - banner.getWidth()) * 0.5f,
            Math.max(bottom + 10f, top - banner.getHeight() - 12f));

        layoutNarration(worldWidth, left, bottom, right, width, height);
    }

    private void layoutNarration(float worldWidth, float left, float bottom, float right, float width, float height) {
        float boxHeight = 148f;
        float boxWidth = Math.min(418f, Math.max(300f, worldWidth - right - 28f));
        float x = right + 12f;
        float y = bottom + Math.max(12f, height - boxHeight - 54f);

        if (narrationArea.getWidth() >= 290f) {
            Vector2 origin = narrationArea.localToStageCoordinates(new Vector2(0f, 0f));
            boxWidth = Math.min(418f, narrationArea.getWidth() - 12f);
            x = origin.x + 6f;
            y = origin.y + Math.max(8f, narrationArea.getHeight() - boxHeight - 8f);
        } else if (x + boxWidth > worldWidth - 8f) {
            boxWidth = Math.min(700f, Math.max(300f, width - 36f));
            x = left + (width - boxWidth) * .5f;
            y = bottom + 16f;
        }
        narration.setBounds(x, y, boxWidth, boxHeight);
        narration.invalidateHierarchy();
    }

    private static Label bold(Skin skin, String text, Color color, int align, float scale) {
        Label label = ScreenUI.createBoldValue(skin, text, color, align);
        label.setFontScale(scale);
        return label;
    }
}
