package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Topo da partida: clubes, placar, relógio e estado da transmissão. */
final class MatchScoreboard {
    private final Table view = ScreenUI.createPanel();
    private final Main game;
    private final Match match;
    private final Label score;
    private final Label minute;
    private final Label state;

    MatchScoreboard(Main game, Match match, Texture homeLogo, Texture awayLogo) {
        this.game = game;
        this.match = match;
        view.pad(0f);

        Table leagueRibbon = new Table();
        leagueRibbon.setBackground(StyleFactory.createRoundedPanel(
            new Color(0.025f, 0.085f, 0.065f, 0.98f), StyleFactory.DARK_GOLD));
        Label league = ScreenUI.createBoldValue(game.skin,
            "WFL  •  TEMPORADA " + game.league.getCurrentSeason(), StyleFactory.SOFT_YELLOW, Align.center);
        league.setFontScale(ScreenUI.TEXT_BODY);
        leagueRibbon.add(league).expandX().center();
        view.add(leagueRibbon).growX().height(30f).row();

        Table teams = new Table();
        teams.setBackground(StyleFactory.createRoundedPanel(
            new Color(0.018f, 0.075f, 0.055f, 0.99f), StyleFactory.GOLD));
        teams.pad(5f, 20f, 5f, 20f);
        teams.add(createTeam(match.getHomeTeam(), homeLogo, true)).width(650f).right();
        teams.add().width(300f);
        teams.add(createTeam(match.getAwayTeam(), awayLogo, false)).width(650f).left().padRight(0f);

        score = new Label(scoreText(), game.skin, "font-title");
        score.setFontScale(1.72f);
        score.setColor(StyleFactory.CREME_AGED);
        score.setAlignment(Align.center);
        Table scoreLayer = new Table();
        scoreLayer.center();
        scoreLayer.add(score).width(390f).center();

        state = new Label("●  EM JOGO", game.skin, "font-bold");
        state.setFontScale(ScreenUI.TEXT_BODY);
        state.setColor(StyleFactory.SOFT_YELLOW);
        Table stateBadge = ScreenUI.createSubtlePanel();
        stateBadge.add(state).pad(7f, 14f, 7f, 14f);
        Table stateLayer = new Table();
        stateLayer.top().right();
        stateLayer.add(stateBadge).width(145f).height(42f).padTop(10f).padRight(14f);

        Stack scoreArea = new Stack();
        scoreArea.add(teams);
        scoreArea.add(scoreLayer);
        scoreArea.add(stateLayer);
        view.add(scoreArea).growX().height(130f).row();

        minute = new Label("00'", game.skin, "font-bold");
        minute.setFontScale(ScreenUI.TEXT_SUBTITLE);
        minute.setColor(StyleFactory.GOLD);
        Table minuteCard = ScreenUI.createSubtlePanel();
        minuteCard.add(minute).pad(4f, 28f, 4f, 28f);

        Table strip = new Table();
        strip.setBackground(StyleFactory.createRoundedPanel(
            new Color(0.025f, 0.075f, 0.060f, 0.98f), StyleFactory.DARK_GOLD));
        strip.pad(2f, 18f, 2f, 18f);
        strip.add(stripLabel(match.getVenueName().toUpperCase(Locale.ROOT), Align.left)).width(760f).left();
        strip.add(minuteCard).width(122f).center().padTop(-12f);
        strip.add(stripLabel(roundText(), Align.right)).width(760f).right();
        view.add(strip).growX().height(34f);
    }

    Table view() { return view; }

    void setMinute(String text) { minute.setText(text); }

    void setState(String text, Color color) {
        state.setText(text);
        state.setColor(color);
    }

    void refreshScore() { score.setText(scoreText()); }

    void highlightGoal() {
        score.clearActions();
        score.setColor(StyleFactory.PLAYOFF_GOLD);
        score.addAction(Actions.sequence(
            Actions.scaleTo(1.28f, 1.28f, 0.18f, Interpolation.bounceOut),
            Actions.scaleTo(1f, 1f, 0.18f),
            Actions.color(Color.WHITE, 0.45f)));
    }

    static String formationName(Club club) {
        return club.getFormation() != null ? club.getFormation().getName() : "N/D";
    }

    private String scoreText() { return match.getHomeGoals() + "   -   " + match.getAwayGoals(); }

    private Label stripLabel(String text, int align) {
        Label label = ScreenUI.createBoldValue(game.skin, text, StyleFactory.CREME_AGED, align);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.getColor().a = 0.78f;
        return label;
    }

    private String roundText() {
        if ("REGULAR".equals(match.getStage())) {
            int round = game.league.getRoundNumberForDate(match.getDate());
            return round > 0 ? "RODADA " + round : "TEMPORADA REGULAR";
        }
        String stage = match.getStage() == null ? "PLAYOFFS" : match.getStage().replace('_', ' ');
        return stage.toUpperCase(Locale.ROOT);
    }

    private Table createTeam(Club club, Texture logoTexture, boolean home) {
        int align = home ? Align.right : Align.left;
        Label name = new Label(ScreenUI.shorten(club.getName().toUpperCase(), 25), game.skin, "font-bold");
        name.setFontScale(0.92f);
        name.setColor(StyleFactory.CREME_AGED);
        Label formation = ScreenUI.createBoldValue(game.skin, formationName(club), StyleFactory.SOFT_YELLOW, align);
        formation.setFontScale(ScreenUI.TEXT_BODY);

        Table identity = new Table();
        identity.add(name).expandX().align(align).row();
        identity.add(formation).expandX().align(align).padTop(2f);

        Table team = new Table();
        if (home) team.add(identity).right().padRight(14f);
        if (logoTexture != null) {
            Image logo = new Image(new TextureRegionDrawable(logoTexture));
            logo.setScaling(Scaling.fit);
            team.add(logo).width(148f).height(116f);
        }
        if (!home) team.add(identity).left().padLeft(14f);
        return team;
    }
}
