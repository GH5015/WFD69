package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.List;

/** Gráfico de barras com o domínio recente da partida. */
final class MatchMomentumPanel {
    private final Table view = ScreenUI.createSubtlePanel();
    private static final int INITIAL_BARS = 26;
    private static final int MAX_BARS = 52;

    private final List<Float> history = new ArrayList<>();
    private final Table bars = new Table();

    MatchMomentumPanel(Skin skin, Texture homeLogo, Texture awayLogo) {

        Label title = ScreenUI.createSubtitle(skin, "IMPACTO DA PARTIDA");
        title.setFontScale(ScreenUI.TEXT_CAPTION);
        title.setColor(StyleFactory.CREME_AGED);
        Table heading = new Table();
        heading.add(title).left().expandX();
        heading.add(ScreenUI.createSubtitle(skin, "DOMÍNIO AO VIVO")).right();
        view.add(heading).growX().padBottom(3f).row();

        Table graph = new Table();
        if (homeLogo != null) graph.add(logo(homeLogo)).size(42f).padRight(9f);
        bars.bottom();
        graph.add(bars).growX().height(35f);
        if (awayLogo != null) graph.add(logo(awayLogo)).size(42f).padLeft(9f);
        view.add(graph).growX().height(40f);

        for (int index = 0; index < INITIAL_BARS; index++) history.add(0f);
        renderBars();
    }

    Table view() { return view; }

    void addSample(Match match) {
        float home = control(match.getHomePossession(), match.getHomeXG(), match.getHomeShots(), match.getHomeShotsOnTarget());
        float away = control(match.getAwayPossession(), match.getAwayXG(), match.getAwayShots(), match.getAwayShotsOnTarget());
        history.add(Math.max(-1f, Math.min(1f, (home - away) / 35f)));
        if (history.size() > MAX_BARS) history.remove(0);
        renderBars();
    }

    private static float control(int possession, double xg, int shots, int onTarget) {
        return possession + (float) (xg * 15d) + shots * 2f + onTarget * 3f;
    }

    private static Image logo(Texture texture) {
        Image logo = new Image(new TextureRegionDrawable(texture));
        logo.setScaling(Scaling.fit);
        return logo;
    }

    private void renderBars() {
        bars.clearChildren();
        for (float value : history) {
            Color color = value > 0.08f ? MatchStatsPanel.HOME
                : value < -0.08f ? MatchStatsPanel.AWAY : StyleFactory.TEXT_DISABLED;
            Table bar = new Table();
            bar.background(StyleFactory.createSolid(color));
            Table column = new Table();
            column.bottom();
            column.add().expandY().row();
            column.add(bar).width(7f).height(4f + Math.abs(value) * 28f);
            bars.add(column).width(9f).height(35f);
        }
    }
}
