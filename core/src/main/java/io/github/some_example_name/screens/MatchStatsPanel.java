package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Estatísticas ao vivo: cada linha mostra os dois números e quem leva vantagem. */
final class MatchStatsPanel {
    private final Table view;
    private final Skin skin;
    private final Color home, away;
    private final Row possession, shots, onTarget, corners, fouls, xg;

    private static final class Row {
        Label home, away;
        MatchBar bar;

        void set(String homeText, String awayText, double homeValue, double awayValue) {
            home.setText(homeText);
            away.setText(awayText);
            bar.set((float) homeValue, (float) awayValue);
        }
        void set(int homeValue, int awayValue) { set("" + homeValue, "" + awayValue, homeValue, awayValue); }
    }

    MatchStatsPanel(Skin skin, ClubColors[] colors) { this(skin, colors, ScreenUI.createPanel(), true); }

    /** Sem título, para ser usado dentro de um diálogo. */
    MatchStatsPanel(Skin skin, ClubColors[] colors, Table view, boolean titled) {
        this.skin = skin;
        this.view = view;
        home = colors[0].accent;
        away = colors[1].accent;
        view.top();
        if (titled) view.add(ScreenUI.createSectionTitle(skin, "ESTATÍSTICAS")).left().padBottom(6f).row();
        possession = addRow("POSSE");
        shots = addRow("FINALIZAÇÕES");
        onTarget = addRow("NO ALVO");
        xg = addRow("GOLS ESPERADOS (xG)");
        corners = addRow("ESCANTEIOS");
        fouls = addRow("FALTAS");
    }

    Table view() { return view; }

    void refresh(Match match) {
        possession.set(match.getHomePossession() + "%", match.getAwayPossession() + "%",
            match.getHomePossession(), match.getAwayPossession());
        shots.set(match.getHomeShots(), match.getAwayShots());
        onTarget.set(match.getHomeShotsOnTarget(), match.getAwayShotsOnTarget());
        corners.set(match.getHomeCorners(), match.getAwayCorners());
        fouls.set(match.getHomeFouls(), match.getAwayFouls());
        xg.set(String.format(Locale.US, "%.2f", match.getHomeXG()), String.format(Locale.US, "%.2f", match.getAwayXG()),
            match.getHomeXG(), match.getAwayXG());
    }

    private Row addRow(String title) {
        Row row = new Row();
        row.home = value(Align.left);
        row.away = value(Align.right);
        row.bar = new MatchBar(home, away);
        Label category = ScreenUI.createSubtitle(skin, title);
        category.setFontScale(ScreenUI.TEXT_CAPTION);
        category.setColor(StyleFactory.TEXT_SECONDARY);
        category.setAlignment(Align.center);

        Table numbers = new Table();
        numbers.add(row.home).width(72f).left();
        numbers.add(category).expandX().center();
        numbers.add(row.away).width(72f).right();
        view.add(numbers).growX().height(25f).row();
        view.add(row.bar).growX().height(7f).padBottom(5f).row();
        return row;
    }

    private Label value(int align) {
        Label label = ScreenUI.createBoldValue(skin, "0", Color.WHITE, align);
        label.setFontScale(ScreenUI.TEXT_VALUE);
        return label;
    }
}
