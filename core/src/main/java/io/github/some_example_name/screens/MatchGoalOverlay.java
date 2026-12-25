package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.MatchFlow;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.ConfettiBurst;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.Motion;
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
    private final ClubColors[] colors;
    private final Texture[] shirtTextures = new Texture[2];
    private final Drawable[] shirts = new Drawable[2];
    private TextButton pauseButton;
    private boolean paused;

    MatchGoalOverlay(Skin skin, Match match, ClubColors[] colors, Stage stage, Runnable onTactics, Runnable onPause) {
        this.skin = skin;
        this.match = match;
        this.colors = colors;
        shirtTextures[0] = ClubUniformAssets.load(ClubUniformAssets.forClub(match.getHomeTeam()));
        shirtTextures[1] = ClubUniformAssets.load(ClubUniformAssets.forClub(match.getAwayTeam()));
        for (int side = 0; side < 2; side++) shirts[side] = ClubUniformAssets.drawable(shirtTextures[side]);
        this.onTactics = onTactics;
        this.onPause = onPause;
        overlay = new Table() {
            @Override public void act(float delta) { super.act(paused ? 0f : delta); }
        };
        overlay.setName("match-goal-overlay");
        overlay.setFillParent(true);
        overlay.setVisible(false);
        // O fundo escurece a transmissão, mas somente seus controles e o
        // banner capturam cliques. A barra normal permanece alcançável.
        overlay.setTouchable(Touchable.childrenOnly);
        overlay.setBackground(StyleFactory.createSolid(new Color(0.005f, 0.018f, 0.012f, 0.55f)));
        stage.addActor(overlay);
    }

    void dispose() {
        for (Texture texture : shirtTextures) texture.dispose();
    }

    void setPaused(boolean paused) {
        this.paused = paused;
        if (pauseButton != null) pauseButton.setText(MatchControlBar.pauseLabel(paused));
    }

    /** A partida foi pulada com a faixa no ar: ela sai sem devolver o jogo ao relógio. */
    void dismiss() {
        overlay.clearActions();
        overlay.clear();
        overlay.setVisible(false);
        pauseButton = null;
    }

    /** @param celebrate gol do clube do usuário (ou de quem ele assiste): papel picado e festa */
    void show(MatchEvent event, boolean celebrate, Runnable onFinished) {
        overlay.clearActions();
        overlay.clear();
        overlay.setVisible(true);
        overlay.getColor().a = 0f;
        overlay.add(createBanner(event)).growX().row();
        overlay.add(createControls()).center().padTop(16f);
        overlay.addAction(Actions.sequence(
            Actions.fadeIn(0.14f),
            Actions.delay(celebrate ? 2.9f : 2.3f),
            Actions.fadeOut(0.28f),
            Actions.run(() -> {
                overlay.setVisible(false);
                pauseButton = null;
                if (onFinished != null) onFinished.run();
            })));
        if (!Motion.isEnabled()) return;
        Image flash = new Image(StyleFactory.createSolid(Color.WHITE));
        flash.setTouchable(Touchable.disabled);
        flash.setBounds(0f, 0f, overlay.getStage().getWidth(), overlay.getStage().getHeight());
        flash.getColor().a = celebrate ? .55f : .25f;
        flash.addAction(Actions.sequence(Actions.fadeOut(.30f), Actions.removeActor()));
        overlay.addActor(flash);
        if (celebrate) {
            ClubColors kit = colors[event.isHomeTeam ? 0 : 1];
            float width = overlay.getStage().getWidth();
            ConfettiBurst confetti = new ConfettiBurst(130, width * .86f, kit.shirt, kit.trim, kit.accent, StyleFactory.PLAYOFF_GOLD);
            confetti.setPosition(width * .07f, overlay.getStage().getHeight() * .22f);
            overlay.addActor(confetti);
        }
    }

    private Table createBanner(MatchEvent event) {
        Player scorer = event.getGoalScorer();
        if (scorer == null && !match.getGoalScorers().isEmpty()) {
            scorer = match.getGoalScorers().get(match.getGoalScorers().size() - 1);
        }
        int side = event.isHomeTeam ? 0 : 1;
        Club club = event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        ClubColors kit = colors[side];
        String scorerName = scorer != null ? scorer.getName() : club.getName();
        int seasonGoals = event.getScorerSeasonGoals() > 0
            ? event.getScorerSeasonGoals() : scorer != null ? scorer.getSeasonGoals() : 0;
        Player assister = event.getGoalAssister();

        Table text = new Table();
        Label shout = label("GOL!", "font-title", 1.75f, kit.accent);
        shout.setAlignment(Align.left);
        stretchShout(shout);
        text.add(shout).left().height(96f).row();
        text.add(left(scorerName.toUpperCase(Locale.ROOT), "font-title", 0.98f, Color.WHITE)).left().row();
        text.add(left(event.minute + "'  •  " + storyline(event), "font-bold", ScreenUI.TEXT_SUBTITLE, StyleFactory.PLAYOFF_GOLD))
            .left().padTop(4f).row();
        text.add(left(assister != null ? "Assistência de " + assister.getName() : "Jogada individual",
            "default", ScreenUI.TEXT_VALUE, StyleFactory.TEXT_SECONDARY)).left().padTop(6f).row();
        text.add(createScorerStat(event, seasonGoals)).left().padTop(4f);

        Table result = new Table();
        result.add(label(match.getHomeGoals() + " - " + match.getAwayGoals(), "font-title", 1.9f, StyleFactory.CREME_AGED)).row();
        result.add(label(ScreenUI.shorten(match.getHomeTeam().getName(), 20).toUpperCase(Locale.ROOT) + "  x  "
            + ScreenUI.shorten(match.getAwayTeam().getName(), 20).toUpperCase(Locale.ROOT),
            "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY)).padTop(4f);

        Image shirt = new Image(shirts[side]);
        shirt.setScaling(Scaling.fit);
        Actor portrait = scorer == null ? null : new PlayerPortrait(scorer, club).large().bare();
        Table content = new Table();
        content.setBackground(StyleFactory.createSolid(new Color(.035f, .062f, .048f, .97f)));
        content.pad(18f, 90f, 18f, 90f);
        content.add(portrait != null ? portrait : shirt).size(330f).padRight(46f);
        content.add(text).expandX().left();
        content.add(result).width(480f).right();

        Table banner = new Table();
        banner.add(rule(kit.shirt)).growX().height(16f).row();
        banner.add(rule(kit.trim)).growX().height(6f).row();
        banner.add(content).growX().height(372f).row();
        banner.add(rule(kit.trim)).growX().height(6f).row();
        banner.add(rule(kit.shirt)).growX().height(16f).row();
        if (Motion.isEnabled()) {
            shirt.setOrigin(165f, 165f);
            shirt.setScale(.55f);
            shirt.addAction(Actions.scaleTo(1f, 1f, .34f, Interpolation.swingOut));
            result.getColor().a = 0f;
            result.addAction(Actions.sequence(Actions.delay(.35f), Actions.fadeIn(.2f)));
        }
        return banner;
    }

    /** O locutor estica o grito enquanto a faixa entra. */
    private static void stretchShout(Label shout) {
        if (!Motion.isEnabled()) return;
        shout.addAction(new TemporalAction(1.05f) {
            @Override protected void update(float percent) {
                StringBuilder text = new StringBuilder("G");
                for (int index = 0; index < 1 + Math.round(percent * 8f); index++) text.append('O');
                shout.setText(text.append("L!"));
            }
        });
    }

    /** O que este gol muda na história do jogo. */
    private String storyline(MatchEvent event) {
        int scored = event.isHomeTeam ? match.getHomeGoals() : match.getAwayGoals();
        int conceded = event.isHomeTeam ? match.getAwayGoals() : match.getHomeGoals();
        String late = event.minute >= 85 ? " NO APAGAR DAS LUZES" : "";
        if (scored + conceded == 1) return "ABRE O PLACAR" + late;
        if (scored == conceded) return "TUDO IGUAL" + late;
        if (scored == conceded + 1) return (trailedBefore(event.isHomeTeam) ? "É A VIRADA" : "NA FRENTE DE NOVO") + late;
        if (scored < conceded) return "AINDA DÁ" + late;
        return scored - conceded >= 4 ? "É GOLEADA" : "AMPLIA A VANTAGEM";
    }

    private boolean trailedBefore(boolean home) {
        int difference = 0;
        for (MatchFlow.Moment moment : match.getFlow().getMoments()) {
            if (moment.type != MatchFlow.MomentType.GOAL) continue;
            difference += moment.home == home ? 1 : -1;
            if (difference < 0) return true;
        }
        return false;
    }

    private Table createScorerStat(MatchEvent event, int seasonGoals) {
        Table stat = new Table();
        stat.getColor().a = 0f;
        stat.add(label(seasonGoals + (seasonGoals == 1 ? " gol na temporada" : " gols na temporada"),
            "font-bold", ScreenUI.TEXT_VALUE, ScreenUI.SUCCESS)).left().row();
        if (event.hasCareerGoalMilestone()) {
            Label milestone = label("★  " + event.getScorerCareerGoals() + "º GOL NA WFL",
                "font-bold", 0.62f, StyleFactory.PLAYOFF_GOLD);
            stat.add(milestone).left().padTop(8f).row();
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

    private Label left(String text, String style, float scale, Color color) {
        Label label = label(text, style, scale, color);
        label.setAlignment(Align.left);
        return label;
    }

    private Label label(String text, String style, float scale, Color color) {
        Label label = new Label(text, skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }
}
