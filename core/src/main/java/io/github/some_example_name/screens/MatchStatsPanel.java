package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Estatísticas ao vivo das duas equipes. */
final class MatchStatsPanel {
    private final Table view = ScreenUI.createPanel();
    static final Color HOME = Color.valueOf("3A9BFF");
    static final Color AWAY = Color.valueOf("FF5959");

    private final Skin skin;
    private final Label[] possession;
    private final Label[] shots;
    private final Label[] onTarget;
    private final Label[] corners;
    private final Label[] fouls;
    private final Label[] xg;

    MatchStatsPanel(Skin skin) {
        this.skin = skin;
        view.top();
        view.add(ScreenUI.createSectionTitle(skin, "ESTATÍSTICAS")).left().colspan(3).padBottom(8f).row();
        possession = addPair("POSSE", "50%");
        shots = addPair("FINALIZAÇÕES", "0");
        onTarget = addPair("NO ALVO", "0");
        corners = addPair("ESCANTEIOS", "0");
        fouls = addPair("FALTAS", "0");
        xg = addPair("xG", "0.00");
    }

    Table view() { return view; }

    void refresh(Match match) {
        set(possession, match.getHomePossession() + "%", match.getAwayPossession() + "%");
        set(shots, match.getHomeShots(), match.getAwayShots());
        set(onTarget, match.getHomeShotsOnTarget(), match.getAwayShotsOnTarget());
        set(corners, match.getHomeCorners(), match.getAwayCorners());
        set(fouls, match.getHomeFouls(), match.getAwayFouls());
        set(xg, String.format(Locale.US, "%.2f", match.getHomeXG()), String.format(Locale.US, "%.2f", match.getAwayXG()));
    }

    private static void set(Label[] pair, Object home, Object away) {
        pair[0].setText(String.valueOf(home));
        pair[1].setText(String.valueOf(away));
    }

    private Label[] addPair(String title, String initial) {
        Label[] pair = {value(initial, HOME), value(initial, AWAY)};
        Label category = ScreenUI.createSubtitle(skin, title);
        category.setFontScale(ScreenUI.TEXT_CAPTION);
        category.setColor(StyleFactory.CREME_AGED);
        category.setAlignment(Align.center);

        Table row = ScreenUI.createSubtlePanel();
        row.add(pair[0]).width(72f).left();
        row.add(category).expandX().center();
        row.add(pair[1]).width(72f).right();
        view.add(row).growX().height(29f).padBottom(3f).row();
        return pair;
    }

    private Label value(String text, Color color) {
        Label label = new Label(text, skin, "font-bold");
        label.setFontScale(ScreenUI.TEXT_BODY);
        label.setColor(color);
        label.setAlignment(Align.center);
        return label;
    }
}
