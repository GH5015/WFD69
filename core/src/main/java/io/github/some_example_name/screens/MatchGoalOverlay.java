package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Banner de gol. A animação congela enquanto a partida estiver pausada. */
final class MatchGoalOverlay {
    private final Skin skin;
    private final Match match;
    private final Runnable onTactics;
    private final Runnable onPause;
    private final Table overlay;
    private TextButton pauseButton;
    private boolean paused;

    MatchGoalOverlay(Skin skin, Match match, Stage stage, Runnable onTactics, Runnable onPause) {
        this.skin = skin;
        this.match = match;
        this.onTactics = onTactics;
        this.onPause = onPause;
        overlay = new Table() {
            @Override public void act(float delta) { super.act(paused ? 0f : delta); }
        };
        overlay.setFillParent(true);
        overlay.setVisible(false);
        overlay.setTransform(true);
        // O fundo escurece a transmissão, mas somente seus controles e o
        // banner capturam cliques. A barra normal permanece alcançável.
        overlay.setTouchable(Touchable.childrenOnly);
        overlay.setBackground(StyleFactory.createSolid(new Color(0.005f, 0.018f, 0.012f, 0.82f)));
        stage.addActor(overlay);
    }

    void setPaused(boolean paused) {
        this.paused = paused;
        if (pauseButton != null) pauseButton.setText(MatchControlBar.pauseLabel(paused));
    }

    void show(MatchEvent event, Runnable onFinished) {
        overlay.clearActions();
        overlay.clear();
        overlay.setVisible(true);
        overlay.getColor().a = 0f;
        overlay.setScale(0.82f);
        overlay.setOrigin(Align.center);
        overlay.add(createBanner(event)).center().row();
        overlay.add(createControls()).center().padTop(13f);
        overlay.addAction(Actions.sequence(
            Actions.parallel(Actions.fadeIn(0.25f), Actions.scaleTo(1f, 1f, 0.25f, Interpolation.swingOut)),
            Actions.delay(2.15f),
            Actions.parallel(Actions.fadeOut(0.30f), Actions.scaleTo(0.90f, 0.90f, 0.30f)),
            Actions.run(() -> {
                overlay.setVisible(false);
                pauseButton = null;
                if (onFinished != null) onFinished.run();
            })));
    }

    private Table createBanner(MatchEvent event) {
        Player scorer = event.getGoalScorer();
        if (scorer == null && !match.getGoalScorers().isEmpty()) {
            scorer = match.getGoalScorers().get(match.getGoalScorers().size() - 1);
        }
        Club club = event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        String scorerName = scorer != null ? scorer.getName() : club.getName();
        int seasonGoals = event.getScorerSeasonGoals() > 0
            ? event.getScorerSeasonGoals() : scorer != null ? scorer.getSeasonGoals() : 0;
        Player assister = event.getGoalAssister();

        Table banner = new Table();
        banner.setBackground(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.PLAYOFF_GOLD));
        banner.pad(18f, 58f, 20f, 58f);
        banner.add(rule(StyleFactory.PLAYOFF_GOLD)).width(650f).height(2f).padBottom(12f).row();
        banner.add(label("GOOOOOL", "font-title", 1.36f, StyleFactory.PLAYOFF_GOLD)).center().padBottom(5f).row();
        banner.add(label(scorerName.toUpperCase(Locale.ROOT), "font-title", 1.02f, Color.WHITE)).width(700f).center().row();
        banner.add(label(event.minute + "'", "font-bold", 0.70f, StyleFactory.SOFT_YELLOW))
            .center().padTop(2f).padBottom(10f).row();

        Label score = label(match.getHomeTeam().getName().toUpperCase(Locale.ROOT)
            + "  " + match.getHomeGoals() + "  -  " + match.getAwayGoals() + "  "
            + match.getAwayTeam().getName().toUpperCase(Locale.ROOT), "font-bold", 0.66f, StyleFactory.PLAYOFF_GOLD);
        score.setWrap(true);
        banner.add(score).width(740f).center().padBottom(8f).row();
        banner.add(label(assister != null ? "Assistência: " + assister.getName() : "Gol sem assistência",
            "default", 0.52f, StyleFactory.TEXT_SECONDARY)).center().padBottom(11f).row();
        banner.add(rule(StyleFactory.DARK_GOLD)).width(520f).height(1f).padBottom(10f).row();
        banner.add(createScorerStat(event, scorerName, seasonGoals)).center().padBottom(11f).row();
        banner.add(rule(StyleFactory.PLAYOFF_GOLD)).width(650f).height(2f).row();
        return banner;
    }

    private Table createScorerStat(MatchEvent event, String scorerName, int seasonGoals) {
        Table stat = new Table();
        stat.getColor().a = 0f;
        stat.add(label(scorerName, "font-bold", 0.56f, Color.WHITE)).center().row();
        stat.add(label(seasonGoals + (seasonGoals == 1 ? " gol na temporada" : " gols na temporada"),
            "default", 0.53f, ScreenUI.SUCCESS)).center().padTop(2f).row();
        if (event.hasCareerGoalMilestone()) {
            Label milestone = label("★  " + event.getScorerCareerGoals() + "º GOL NA WFL",
                "font-bold", 0.62f, StyleFactory.PLAYOFF_GOLD);
            stat.add(milestone).center().padTop(8f).row();
            milestone.addAction(Actions.forever(Actions.sequence(
                Actions.alpha(0.58f, 0.40f), Actions.alpha(1f, 0.40f))));
        }
        stat.addAction(Actions.sequence(Actions.delay(0.85f), Actions.fadeIn(0.24f, Interpolation.fade)));
        return stat;
    }

    private Table createControls() {
        ImageTextButton tactics = IconTextButton.create("TÁTICAS", skin, "Icons8/icons8-estrutura-em-árvore-50.png");
        tactics.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        tactics.addListener(onClick(onTactics));
        pauseButton = ScreenUI.createInteractiveButton(MatchControlBar.pauseLabel(paused), skin);
        pauseButton.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        pauseButton.addListener(onClick(onPause));

        Table controls = new Table();
        controls.add(tactics).width(155f).height(42f).padRight(8f);
        controls.add(pauseButton).width(135f).height(42f);
        return controls;
    }

    private static ClickListener onClick(Runnable action) {
        return new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        };
    }

    private static Image rule(Color color) { return new Image(StyleFactory.createSolid(color)); }

    private Label label(String text, String style, float scale, Color color) {
        Label label = new Label(text, skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }
}
