package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchFlow;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** O filme do jogo em uma faixa: embalo minuto a minuto, com gols, expulsões e grandes chances. */
final class MatchMomentumPanel {
    private static final int MINUTES = 90;

    private final Table view = ScreenUI.createSubtlePanel();
    private final Match match;
    private final ClubColors[] colors;
    private final Label status;
    private final Timeline timeline = new Timeline();
    private final float[] samples = new float[MINUTES + 1];
    private int lastMinute;

    MatchMomentumPanel(Skin skin, Match match, ClubColors[] colors) {
        this.match = match;
        this.colors = colors;
        Label title = ScreenUI.createBoldValue(skin, "EMBALO DA PARTIDA", StyleFactory.CREME_AGED, Align.left);
        title.setFontScale(ScreenUI.TEXT_CAPTION);
        status = ScreenUI.createBoldValue(skin, "JOGO EQUILIBRADO", StyleFactory.TEXT_SECONDARY, Align.right);
        status.setFontScale(ScreenUI.TEXT_CAPTION);
        Table heading = new Table();
        heading.add(title).left().expandX();
        heading.add(status).right();
        view.add(heading).growX().padBottom(4f).row();
        view.add(timeline).grow();
    }

    /** Cópia do filme completo para o relatório; nula se a partida não foi acompanhada. */
    MatchMomentumPanel recap(Skin skin) {
        if (lastMinute < 45) return null;
        MatchMomentumPanel copy = new MatchMomentumPanel(skin, match, colors);
        System.arraycopy(samples, 0, copy.samples, 0, samples.length);
        copy.lastMinute = lastMinute;
        float balance = 0f;
        for (float sample : samples) balance += sample;
        copy.describe(balance / lastMinute * 2f, true);
        return copy;
    }

    Table view() { return view; }

    void addSample(int minute) {
        if (minute < 1 || minute > MINUTES) return;
        float momentum = match.getFlow().getMomentum();
        samples[minute] = momentum;
        lastMinute = Math.max(lastMinute, minute);
        describe(momentum, false);
    }

    private void describe(float momentum, boolean finished) {
        float strength = Math.abs(momentum);
        if (strength < .16f) {
            status.setText(finished ? "PARTIDA EQUILIBRADA" : "JOGO EQUILIBRADO");
            status.setColor(StyleFactory.TEXT_SECONDARY);
            return;
        }
        boolean home = momentum > 0f;
        String club = ScreenUI.shorten((home ? match.getHomeTeam() : match.getAwayTeam()).getName(), 24).toUpperCase(Locale.ROOT);
        status.setText(club + (finished ? strength > .4f ? " DOMINOU" : " FOI MELHOR"
            : strength > .55f ? " ATROPELA" : strength > .32f ? " EMBALADO" : " MELHOR NO JOGO"));
        status.setColor(colors[home ? 0 : 1].accent);
    }

    void dispose() { timeline.dot.dispose(); }

    private final class Timeline extends Widget {
        private final Drawable solid = StyleFactory.createSolid(Color.WHITE);
        private final Texture dot = PitchArt.disc(false);

        @Override public void draw(Batch batch, float parentAlpha) {
            validate();
            float x = getX(), y = getY(), width = getWidth(), height = getHeight(), middle = y + height * .5f;
            float slot = width / MINUTES;
            fill(batch, StyleFactory.TRACK, .30f * parentAlpha, x, y, width, height);
            for (int quarter = 15; quarter < MINUTES; quarter += 15) {
                fill(batch, quarter == 45 ? StyleFactory.SOFT_YELLOW : StyleFactory.BORDER_STRONG,
                    (quarter == 45 ? .75f : .5f) * parentAlpha, x + quarter * slot - .5f, y, 1.5f, height);
            }
            for (int minute = 1; minute <= lastMinute; minute++) {
                float bar = Math.max(1.5f, Math.min(1f, Math.abs(samples[minute]) * 1.4f) * (height * .5f - 3f));
                boolean home = samples[minute] >= 0f;
                fill(batch, colors[home ? 0 : 1].accent, (.62f + .38f * Math.abs(samples[minute])) * parentAlpha,
                    x + (minute - 1) * slot + .7f, home ? middle : middle - bar, slot - 1.4f, bar);
            }
            fill(batch, StyleFactory.CREME_AGED, .55f * parentAlpha, x, middle - .5f, width, 1.2f);
            if (lastMinute > 0 && lastMinute < MINUTES)
                fill(batch, Color.WHITE, .9f * parentAlpha, x + lastMinute * slot, y, 2f, height);

            for (MatchFlow.Moment moment : match.getFlow().getMoments()) {
                // O gol só entra na faixa depois de aparecer no campo.
                if (moment.minute > lastMinute) continue;
                float centerX = x + (moment.minute - .5f) * slot;
                float centerY = moment.home ? y + height - 9f : y + 9f;
                Color color = colors[moment.home ? 0 : 1].accent;
                if (moment.type == MatchFlow.MomentType.GOAL) {
                    fill(batch, color, .85f * parentAlpha, centerX - 1f, moment.home ? middle : y, 2f, height * .5f);
                    disc(batch, StyleFactory.SURFACE_DEEP, parentAlpha, centerX, centerY, 10f);
                    disc(batch, Color.WHITE, parentAlpha, centerX, centerY, 8.5f);
                    disc(batch, color, parentAlpha, centerX, centerY, 5f);
                } else if (moment.type == MatchFlow.MomentType.RED_CARD) {
                    fill(batch, StyleFactory.SURFACE_DEEP, parentAlpha, centerX - 6f, centerY - 8f, 12f, 16f);
                    fill(batch, StyleFactory.DANGER, parentAlpha, centerX - 4.5f, centerY - 6.5f, 9f, 13f);
                } else if (moment.type == MatchFlow.MomentType.BIG_CHANCE) {
                    disc(batch, StyleFactory.SURFACE_DEEP, parentAlpha, centerX, centerY, 5.5f);
                    disc(batch, color, parentAlpha, centerX, centerY, 4f);
                } else if (moment.type == MatchFlow.MomentType.SHOUT) {
                    fill(batch, StyleFactory.GOLD, parentAlpha, centerX - 2.5f, middle - 6f, 5f, 12f);
                }
            }
            batch.setColor(Color.WHITE);
        }

        private void fill(Batch batch, Color color, float alpha, float x, float y, float width, float height) {
            batch.setColor(color.r, color.g, color.b, alpha);
            solid.draw(batch, x, y, width, height);
        }

        private void disc(Batch batch, Color color, float alpha, float x, float y, float radius) {
            batch.setColor(color.r, color.g, color.b, alpha);
            batch.draw(dot, x - radius, y - radius, radius * 2f, radius * 2f);
        }
    }
}
