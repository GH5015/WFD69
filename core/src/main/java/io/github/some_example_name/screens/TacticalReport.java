package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.engine.FormationShapeEvaluator;
import io.github.some_example_name.engine.TacticalEngine;
import io.github.some_example_name.engine.TacticalMatchupEvaluator;
import io.github.some_example_name.engine.TacticalSuitabilityEvaluator;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;

/** Leitura do confronto e do encaixe entre elenco e instruções. */
final class TacticalReport extends Table {
    private final Skin skin;
    private final Club club;

    TacticalReport(Skin skin, Club club, Club opponent) {
        this.skin = skin;
        this.club = club;
        top();
        if (opponent != null) add(matchup(opponent)).growX().padBottom(10f).row();
        add(suitability()).growX();
    }

    private Table matchup(Club opponent) {
        Table panel = panel("CONTRA " + opponent.getName().toUpperCase(),
            opponent.getFormation() == null ? "" : opponent.getFormation().getName(), StyleFactory.SOFT_YELLOW);
        Table sides = new Table();
        versus(sides, "GOL", TacticalBoard.GOALKEEPER, opponent);
        versus(sides, "DEFESA", TacticalBoard.DEFENSE, opponent);
        versus(sides, "MEIO", TacticalBoard.MIDFIELD, opponent);
        versus(sides, "ATAQUE", TacticalBoard.ATTACK, opponent);
        panel.add(sides).growX().padBottom(8f).row();

        String style = TacticalEngine.calculateModifiers(opponent.getTempo(), opponent.getMentalityValue(),
            opponent.getPassing(), opponent.getWidth(), opponent.getPressure()).detectedStyle;
        panel.add(text("Estilo do rival: " + style, StyleFactory.CREME_AGED)).growX().minWidth(0f).padBottom(4f).row();
        List<String> insights = TacticalMatchupEvaluator.analyze(club, opponent).getHomeInsights();
        if (insights.isEmpty()) {
            panel.add(text("Confronto equilibrado, sem vantagem clara de estilo.", StyleFactory.TEXT_SECONDARY)).growX().minWidth(0f).row();
        }
        for (String insight : insights) {
            panel.add(text(insight, insight.startsWith("✓") ? ScreenUI.SUCCESS : ScreenUI.WARNING)).growX().minWidth(0f).padTop(3f).row();
        }
        return panel;
    }

    private void versus(Table rows, String name, String sector, Club opponent) {
        int own = TacticalBoard.sector(club, sector), rival = TacticalBoard.sector(opponent, sector);
        rows.add(ScreenUI.createSubtitle(skin, name)).width(90f).left();
        rows.add(ScreenUI.createBoldValue(skin, own == 0 ? "—" : String.valueOf(own),
            own >= rival ? ScreenUI.SUCCESS : ScreenUI.WARNING, Align.center)).width(46f);
        rows.add(ScreenUI.createBlockProgress(skin, own, 20, own >= rival ? ScreenUI.SUCCESS : ScreenUI.WARNING)).growX().height(10f);
        rows.add(ScreenUI.createSubtitle(skin, "rival")).padLeft(10f);
        rows.add(ScreenUI.createBoldValue(skin, rival == 0 ? "—" : String.valueOf(rival), StyleFactory.TEXT_PRIMARY, Align.right)).width(46f).row();
    }

    private Table suitability() {
        TacticalSuitabilityEvaluator.Profile profile = TacticalSuitabilityEvaluator.evaluate(club, club.getStartingXI());
        int fit = profile.getOverallFitScore(club);
        Table panel = panel("ENCAIXE DO ELENCO", fit + "%", color(fit));
        panel.add(ScreenUI.createBlockProgress(skin, fit, 24, color(fit))).growX().height(10f).padBottom(8f).row();

        int passing = profile.getPassingFitScore();
        String passingDetail = club.getPassing() <= 40f
            ? passing >= 72 ? "Bom para segurar a bola e criar pelo meio." : "Risco maior de perder a bola na saída."
            : club.getPassing() >= 60f
                ? passing >= 72 ? "Lançamentos e segunda bola favorecidos." : "Lançamentos pouco eficientes."
                : "Construção neutra, sem vantagem nem risco.";
        row(panel, profile.getPassingStyleLabel(), passing + "", color(passing),
            "Passe médio " + profile.getAveragePass() + " • drible " + profile.getAverageDribble() + ". " + passingDetail);

        int wide = profile.getWideQuality(), natural = profile.getNaturalWidePlayers();
        Color widthColor = club.getWidth() < 60f ? StyleFactory.TEXT_PRIMARY : wide >= 78 && natural >= 3 ? ScreenUI.SUCCESS
            : wide >= 70 && natural >= 2 ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING;
        row(panel, "JOGO PELOS LADOS", String.valueOf(wide), widthColor, natural
            + (natural == 1 ? " jogador natural do lado." : " jogadores naturais dos lados.")
            + (club.getWidth() >= 75f && natural < 2 ? " Time aberto demais para este elenco." : ""));

        int late = (int) Math.round(100d * TacticalSuitabilityEvaluator.calculateSustainability(
            profile.getEffectivePhysical(), club.getTempo(), club.getPressure(), 85));
        row(panel, "FÔLEGO NO FIM", late + "%", late >= 94 ? ScreenUI.SUCCESS : late >= 84 ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING,
            "Rendimento previsto aos 85'. Físico médio " + profile.getAveragePhysical() + ", condição " + profile.getAverageFatigue() + "%.");

        FormationShapeEvaluator.Shape shape = FormationShapeEvaluator.evaluate(club);
        row(panel, "DESENHO", club.getFormation() == null ? "—" : club.getFormation().getName(), StyleFactory.SOFT_YELLOW, shape.describe());
        return panel;
    }

    private Table panel(String title, String value, Color color) {
        Table panel = ScreenUI.createSubtlePanel();
        panel.top().pad(12f, 14f, 12f, 14f);
        Table heading = new Table();
        Label name = ScreenUI.createSectionTitle(skin, title);
        name.setEllipsis(true);
        heading.add(name).growX().minWidth(0f).left();
        Label amount = ScreenUI.createBoldValue(skin, value, color, Align.right);
        amount.setFontScale(ScreenUI.TEXT_HEADING);
        heading.add(amount).right().padLeft(10f);
        panel.add(heading).growX().padBottom(8f).row();
        return panel;
    }

    private void row(Table panel, String title, String value, Color color, String detail) {
        Table row = new Table();
        row.background(StyleFactory.createBadge(StyleFactory.SURFACE_DEEP));
        row.pad(8f, 10f, 8f, 10f);
        row.add(ScreenUI.createBoldValue(skin, title, StyleFactory.CREME_AGED, Align.left)).growX().left();
        row.add(ScreenUI.createBoldValue(skin, value, color, Align.right)).right().row();
        row.add(text(detail, StyleFactory.TEXT_SECONDARY)).colspan(2).growX().minWidth(0f).padTop(2f);
        panel.add(row).growX().padBottom(6f).row();
    }

    private Label text(String value, Color color) {
        Label label = ScreenUI.createSubtitle(skin, value);
        label.setFontScale(ScreenUI.TEXT_BODY);
        label.setColor(color);
        label.setWrap(true);
        return label;
    }

    static Color color(int score) {
        return score >= 72 ? ScreenUI.SUCCESS : score >= 68 ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING;
    }
}
