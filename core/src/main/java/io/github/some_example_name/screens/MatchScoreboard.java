package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.engine.MatchOddsService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchFlow;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Topo da partida: clubes, placar, autores dos gols, relógio e chance de vitória ao vivo. */
final class MatchScoreboard {
    private final Table view = ScreenUI.createPanel();
    private final Main game;
    private final Match match;
    private final ClubColors[] colors;
    private final Label score, minute, state;
    private final Container<Label> scoreHolder;
    private final Label homeScorers, awayScorers;
    private final Label homeChance, drawChance, awayChance;
    private final MatchBar chanceBar;
    private boolean finalStretch;

    MatchScoreboard(Main game, Match match, Texture homeLogo, Texture awayLogo, ClubColors[] colors) {
        this.game = game;
        this.match = match;
        this.colors = colors;
        view.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.DARK_GOLD));
        view.pad(3f);

        state = bold("● EM JOGO", ScreenUI.TEXT_CAPTION, StyleFactory.SOFT_YELLOW, Align.right);
        Table ribbon = new Table();
        ribbon.setBackground(StyleFactory.createBadge(StyleFactory.SURFACE_RAISED));
        ribbon.pad(0f, 18f, 0f, 18f);
        ribbon.add(bold(match.getVenueName().toUpperCase(Locale.ROOT), ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED, Align.left))
            .width(620f).left();
        ribbon.add(bold("WFL " + game.league.getCurrentSeason() + " • " + roundText(), ScreenUI.TEXT_CAPTION,
            StyleFactory.SOFT_YELLOW, Align.center)).expandX().center();
        ribbon.add(state).width(620f).right();
        view.add(ribbon).growX().height(28f).row();

        homeScorers = scorersLabel(Align.right);
        awayScorers = scorersLabel(Align.left);

        score = bold(scoreText(), 1.62f, StyleFactory.CREME_AGED, Align.center);
        score.setStyle(game.skin.get("font-title", Label.LabelStyle.class));
        score.setColor(StyleFactory.CREME_AGED);
        scoreHolder = new Container<>(score);
        scoreHolder.setTransform(true);
        minute = bold("00'", ScreenUI.TEXT_SUBTITLE, StyleFactory.GOLD, Align.center);
        Table clock = ScreenUI.createSubtlePanel();
        clock.pad(1f, 20f, 1f, 20f);
        clock.add(minute).minWidth(92f);
        Table center = new Table();
        center.add(scoreHolder).height(82f).row();
        center.add(clock).height(34f);

        Table teams = new Table();
        teams.add(edge(colors[0])).width(12f).growY();
        teams.add(createTeam(match.getHomeTeam(), homeLogo, homeScorers, true)).grow().uniformX();
        teams.add(center).width(330f).growY();
        teams.add(createTeam(match.getAwayTeam(), awayLogo, awayScorers, false)).grow().uniformX();
        teams.add(edge(colors[1])).width(12f).growY();
        view.add(teams).growX().height(126f).row();

        homeChance = bold("", ScreenUI.TEXT_CAPTION, colors[0].accent, Align.left);
        drawChance = bold("", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.center);
        awayChance = bold("", ScreenUI.TEXT_CAPTION, colors[1].accent, Align.right);
        chanceBar = new MatchBar(colors[0].accent, StyleFactory.BORDER_STRONG, colors[1].accent);
        Table chances = new Table();
        chances.setBackground(StyleFactory.createBadge(StyleFactory.SURFACE_RAISED));
        chances.pad(2f, 18f, 5f, 18f);
        chances.add(homeChance).width(620f).left();
        chances.add(drawChance).expandX().center();
        chances.add(awayChance).width(620f).right().row();
        chances.add(chanceBar).colspan(3).growX().height(8f);
        view.add(chances).growX().height(39f);
        refreshChances(0);
    }

    Table view() { return view; }

    void setMinute(String text) { minute.setText(text); }

    /** O que está escrito agora: durante um gol, ainda o placar de antes dele. */
    String displayedScore() { return score.getText().toString(); }
    String displayedMinute() { return minute.getText().toString(); }
    String displayedState() { return state.getText().toString(); }

    void setState(String text, Color color) {
        state.setText(text);
        state.setColor(color);
    }

    void refreshScore() {
        score.setText(scoreText());
        homeScorers.setText(scorers(true));
        awayScorers.setText(scorers(false));
    }

    /** Chances recalculadas com placar, tempo restante, xG, embalo e quem está em campo. */
    void refreshChances(int currentMinute) {
        MatchOddsService.Probabilities odds = MatchOddsService.live(match, currentMinute);
        homeChance.setText("VITÓRIA " + odds.homeWinPercent + "%");
        drawChance.setText((match.isPlayoffs() ? "PÊNALTIS " : "EMPATE ") + odds.drawPercent + "%");
        awayChance.setText("VITÓRIA " + odds.awayWinPercent + "%");
        chanceBar.set(odds.homeWinPercent, odds.drawPercent, odds.awayWinPercent);

        boolean tense = currentMinute >= 80 && currentMinute < 90
            && Math.abs(match.getHomeGoals() - match.getAwayGoals()) <= 1;
        if (tense == finalStretch) return;
        finalStretch = tense;
        minute.clearActions();
        minute.setColor(tense ? StyleFactory.DANGER : StyleFactory.GOLD);
        if (tense) Motion.pulse(minute);
    }

    boolean isFinalStretch() { return finalStretch; }

    void highlightGoal() {
        scoreHolder.clearActions();
        scoreHolder.setOrigin(Align.center);
        scoreHolder.setScale(1f);
        score.setColor(StyleFactory.PLAYOFF_GOLD);
        if (Motion.isEnabled()) scoreHolder.addAction(Actions.sequence(
            Actions.scaleTo(1.35f, 1.35f, 0.16f, Interpolation.pow2Out),
            Actions.scaleTo(1f, 1f, 0.45f, Interpolation.bounceOut)));
        score.addAction(Actions.sequence(Actions.delay(1.2f), Actions.color(StyleFactory.CREME_AGED, 0.6f)));
    }

    static String formationName(Club club) {
        return club.getFormation() != null ? club.getFormation().getName() : "N/D";
    }

    private String scoreText() { return match.getHomeGoals() + " - " + match.getAwayGoals(); }

    /** "Pelé 12', 45' • Coutinho 70'" */
    private String scorers(boolean home) {
        Map<String, String> minutes = new LinkedHashMap<>();
        for (MatchFlow.Moment moment : match.getFlow().getMoments()) {
            if (moment.type != MatchFlow.MomentType.GOAL || moment.home != home || moment.text.isEmpty()) continue;
            minutes.merge(MiniTacticalField.shortName(moment.text), moment.minute + "'", (before, next) -> before + ", " + next);
        }
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, String> scorer : minutes.entrySet()) {
            if (text.length() > 0) text.append(" • ");
            text.append(scorer.getKey()).append(' ').append(scorer.getValue());
        }
        return text.toString();
    }

    private Label scorersLabel(int align) {
        Label label = bold("", ScreenUI.TEXT_CAPTION, StyleFactory.SOFT_YELLOW, align);
        label.setWrap(true);
        return label;
    }

    private Label bold(String text, float scale, Color color, int align) {
        Label label = ScreenUI.createBoldValue(game.skin, text, color, align);
        label.setFontScale(scale);
        return label;
    }

    private static Table edge(ClubColors kit) {
        Table edge = new Table();
        Image shirt = new Image(StyleFactory.createSolid(kit.shirt)), trim = new Image(StyleFactory.createSolid(kit.trim));
        edge.add(shirt).width(8f).growY();
        edge.add(trim).width(4f).growY();
        return edge;
    }

    private String roundText() {
        if ("REGULAR".equals(match.getStage())) {
            int round = game.league.getRoundNumberForDate(match.getDate());
            return round > 0 ? "RODADA " + round : "TEMPORADA REGULAR";
        }
        String stage = match.getStage() == null ? "PLAYOFFS" : match.getStage().replace('_', ' ');
        return stage.toUpperCase(Locale.ROOT);
    }

    private Table createTeam(Club club, Texture logoTexture, Label scorers, boolean home) {
        int align = home ? Align.right : Align.left;
        Label name = new Label(ScreenUI.shorten(club.getName().toUpperCase(Locale.ROOT), 25), game.skin, "font-heading");
        name.setFontScale(1.02f);
        name.setColor(StyleFactory.CREME_AGED);
        Label formation = bold(formationName(club), ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, align);

        Table identity = new Table();
        identity.add(name).expandX().align(align).row();
        identity.add(formation).expandX().align(align).row();
        identity.add(scorers).growX().height(42f).padTop(2f);

        Table team = new Table();
        if (home) team.add(identity).growX().padLeft(18f).padRight(16f);
        if (logoTexture != null) {
            Image logo = new Image(new TextureRegionDrawable(logoTexture));
            logo.setScaling(Scaling.fit);
            team.add(logo).size(116f);
        }
        if (!home) team.add(identity).growX().padLeft(16f).padRight(18f);
        return team;
    }
}
