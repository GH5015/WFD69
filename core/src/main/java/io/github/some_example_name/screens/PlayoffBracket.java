package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.PlayoffSeries;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Chave que ocupa todo o espaço: cada confronto fica no meio dos dois que o alimentam. */
final class PlayoffBracket extends WidgetGroup {
    private static final float HEADING = 62f;
    private static final float GAP = 46f;
    private static final Color OPEN = new Color(.025f, .095f, .07f, .96f);
    private static final Color CLOSED = new Color(.025f, .16f, .105f, .96f);

    private final Skin skin;
    private final League league;
    private final Club viewer;
    private final Function<Club, Texture> logos;
    private final Map<String, PlayoffSeries> series = new HashMap<>();
    private final Map<String, Club[]> preview = new HashMap<>();
    private final Map<Club, Integer> previewSeeds = new HashMap<>();
    private final Drawable line = StyleFactory.createSolid(StyleFactory.PLAYOFF_GOLD);
    private final Drawable idle = StyleFactory.createSolid(StyleFactory.TRACK);
    private final List<String[]> rounds = new ArrayList<>();
    private final List<Table> headings = new ArrayList<>();
    private final Map<String, Table> cards = new HashMap<>();
    private final Table champion;
    private final boolean started;

    PlayoffBracket(Skin skin, League league, Club viewer, String venue, Function<Club, Texture> logos) {
        this.skin = skin;
        this.league = league;
        this.viewer = viewer;
        this.logos = logos;
        for (PlayoffSeries item : league.getPlayoffSeries()) series.put(item.getId(), item);
        started = !series.isEmpty();
        buildPreview();

        int qualified = league.getPlayoffQualifierCount();
        if (qualified > 8) addRound("PLAY-IN", "JOGO ÚNICO", qualified == 10
            ? new String[] {"PIW1", null, "PIE1", null} : new String[] {"PIW1", "PIW2", "PIE1", "PIE2"});
        addRound("QUARTAS DE FINAL", "MELHOR DE 3", "QF1", "QF2", "QF3", "QF4");
        addRound("SEMIFINAIS", "MELHOR DE 3", "SF1", "SF2");
        addRound("FINAL", venue, "F");
        for (String[] ids : rounds) for (String id : ids) if (id != null) {
            Table card = createCard(id);
            cards.put(id, card);
            addActor(Motion.cascade(card));
        }
        headings.add(heading("CAMPEÃO", String.valueOf(league.getCurrentSeason())));
        champion = createChampion(series.get("F") == null ? null : series.get("F").getWinner());
        addActor(Motion.cascade(champion));
    }

    /** Quem se enfrentaria se a fase regular terminasse hoje, com as mesmas regras de League. */
    private void buildPreview() {
        List<Club> west = qualified("Ocidental"), east = qualified("Oriental");
        for (int index = 0; index < west.size(); index++) previewSeeds.put(west.get(index), index + 1);
        for (int index = 0; index < east.size(); index++) previewSeeds.put(east.get(index), index + 1 + west.size());
        if (league.getPlayoffQualifierCount() <= 8) {
            pair("QF1", west, 0, west, 5);
            pair("QF2", west, 3, west, 4);
            pair("QF3", east, 0, west, 2);
            pair("QF4", west, 1, east, 1);
            return;
        }
        for (int side = 0; side < 2; side++) {
            List<Club> clubs = side == 0 ? west : east;
            String prefix = side == 0 ? "PIW" : "PIE";
            pair(prefix + "1", clubs, 3, clubs, 4);
            if (clubs.size() > 5) pair(prefix + "2", clubs, 2, clubs, 5);
            pair("QF" + (side * 2 + 1), clubs, 0, clubs, -1);
            pair("QF" + (side * 2 + 2), clubs, 1, clubs, clubs.size() == 5 ? 2 : -1);
        }
    }

    private List<Club> qualified(String conference) {
        List<Club> clubs = new ArrayList<>();
        int places = league.getConferencePlayoffPlaces(conference);
        for (StandingsRow row : league.getFullStandings(conference)) if (clubs.size() < places) clubs.add(row.club);
        return clubs;
    }

    private void pair(String id, List<Club> firsts, int first, List<Club> seconds, int second) {
        preview.put(id, new Club[] {at(firsts, first), at(seconds, second)});
    }

    private static Club at(List<Club> clubs, int index) { return index >= 0 && index < clubs.size() ? clubs.get(index) : null; }

    private void addRound(String title, String format, String... ids) {
        rounds.add(ids);
        headings.add(heading(title, format));
    }

    private Table heading(String title, String detail) {
        Table heading = new Table();
        Label name = ScreenUI.createSectionTitle(skin, title);
        heading.add(name).row();
        heading.add(ScreenUI.createSubtitle(skin, detail)).padTop(2f);
        addActor(heading);
        return heading;
    }

    private Table createCard(String id) {
        PlayoffSeries item = series.get(id);
        Club[] expected = preview.get(id);
        Club first = item != null ? item.getFirstSeed() : expected == null ? null : expected[0];
        Club second = item != null ? item.getSecondSeed() : expected == null ? null : expected[1];
        boolean complete = item != null && item.isComplete(), decisive = "F".equals(id);
        boolean mine = viewer != null && (first == viewer || second == viewer);
        Table card = new Table();
        card.pad(6f, 14f, 6f, 14f);
        card.background(StyleFactory.createRoundedPanel(complete ? CLOSED : OPEN,
            mine ? StyleFactory.GOLD : complete ? StyleFactory.SUCCESS : decisive ? StyleFactory.PLAYOFF_GOLD : StyleFactory.BORDER_STRONG));
        team(card, first, item, item == null ? 0 : item.getFirstSeedWins(), decisive);
        team(card, second, item, item == null ? 0 : item.getSecondSeedWins(), decisive);
        String status = item == null ? started ? "A DEFINIR" : expected == null ? "" : "SE ACABASSE HOJE"
            : complete ? decisive ? "FINAL ENCERRADA" : "CLASSIFICADO: " + item.getWinner().getName().toUpperCase()
            : item.getBestOf() == 1 ? "JOGO ÚNICO" : "JOGO " + Math.min(item.getBestOf(), item.getGamesPlayed() + 1) + " DE " + item.getBestOf();
        Label label = ScreenUI.createSubtitle(skin, status);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.setColor(complete ? ScreenUI.SUCCESS : item == null ? ScreenUI.MUTED_TEXT : StyleFactory.SOFT_YELLOW);
        label.setEllipsis(true);
        label.setAlignment(Align.right);
        card.add(label).growX().minWidth(0f).height(20f);
        return card;
    }

    private void team(Table card, Club club, PlayoffSeries item, int wins, boolean decisive) {
        boolean won = item != null && club != null && club == item.getWinner();
        boolean lost = item != null && item.isComplete() && !won;
        Table row = new Table();
        int seed = club == null ? 0 : started ? league.getPlayoffSeed(club) : previewSeeds.getOrDefault(club, 0);
        row.add(ScreenUI.createBoldValue(skin, seed > 0 ? String.valueOf(seed) : "-", StyleFactory.SOFT_YELLOW, Align.center)).width(24f).padRight(6f);
        Texture logo = logos.apply(club);
        if (logo != null) {
            Image crest = new Image(new TextureRegionDrawable(logo));
            crest.setScaling(Scaling.fit);
            if (lost) crest.getColor().a = .45f;
            row.add(crest).size(decisive ? 58f : 46f).padRight(6f);
        } else {
            row.add().size(46f).padRight(6f);
        }
        Label name = ScreenUI.createBoldValue(skin, club == null ? "A definir" : club.getName(),
            club == null || lost ? ScreenUI.MUTED_TEXT : club == viewer ? StyleFactory.GOLD : StyleFactory.TEXT_PRIMARY, Align.left);
        name.setEllipsis(true);
        row.add(name).growX().minWidth(0f);
        if (item != null) {
            Label score = ScreenUI.createBoldValue(skin, String.valueOf(wins), won ? StyleFactory.GOLD : StyleFactory.TEXT_PRIMARY, Align.right);
            score.setFontScale(ScreenUI.TEXT_HEADING);
            row.add(score).width(30f);
        }
        card.add(row).grow().minHeight(0f).row();
    }

    private Table createChampion(Club winner) {
        Table card = new Table();
        card.setName("playoff-champion-card");
        card.pad(14f);
        card.background(StyleFactory.createRoundedPanel(OPEN, StyleFactory.PLAYOFF_GOLD));
        Texture logo = logos.apply(winner);
        if (logo != null) {
            Image crest = new Image(new TextureRegionDrawable(logo));
            crest.setScaling(Scaling.fit);
            card.add(crest).size(170f).row();
        } else {
            Label unknown = ScreenUI.createBoldValue(skin, "?", ScreenUI.MUTED_TEXT, Align.center);
            unknown.setFontScale(1.6f);
            card.add(unknown).height(130f).row();
        }
        card.add(ScreenUI.createSubtitle(skin, winner == null ? "QUEM LEVANTA A TAÇA?" : "CAMPEÃO DA WFL")).padBottom(5f).row();
        Label name = ScreenUI.createBoldValue(skin, winner == null ? "A definir" : winner.getName(),
            winner == null ? ScreenUI.MUTED_TEXT : StyleFactory.GOLD, Align.center);
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setWrap(true);
        card.add(name).growX();
        return card;
    }

    @Override public void layout() {
        int columns = rounds.size() + 1;
        float width = (getWidth() - GAP * (columns - 1)) / columns, body = getHeight() - HEADING, slot = body / 4f;
        for (int column = 0; column < columns; column++) {
            headings.get(column).setBounds(column * (width + GAP), body, width, HEADING);
            if (column == rounds.size()) break;
            String[] ids = rounds.get(column);
            float share = body / ids.length;
            float height = ids.length == 1 ? Math.min(210f, slot * 1.4f) : Math.min(156f, slot - 14f);
            for (int index = 0; index < ids.length; index++) {
                if (ids[index] == null) continue;
                cards.get(ids[index]).setBounds(column * (width + GAP), body - share * (index + .5f) - height / 2f, width, height);
            }
        }
        float height = Math.min(340f, body);
        champion.setBounds((columns - 1) * (width + GAP), (body - height) / 2f, width, height);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        validate();
        batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
        for (int column = 0; column < rounds.size(); column++) {
            String[] ids = rounds.get(column);
            for (int index = 0; index < ids.length; index++) {
                if (ids[index] == null) continue;
                Table from = cards.get(ids[index]);
                Actor to = champion;
                if (column + 1 < rounds.size()) {
                    String[] next = rounds.get(column + 1);
                    to = cards.get(next[next.length == ids.length ? index : index / 2]);
                }
                PlayoffSeries item = series.get(ids[index]);
                Drawable stroke = item != null && item.isComplete() ? line : idle;
                float x1 = getX() + from.getRight(), x2 = getX() + to.getX(), middle = (x1 + x2) / 2f;
                float y1 = getY() + from.getY(Align.center), y2 = getY() + to.getY(Align.center);
                stroke.draw(batch, x1, y1 - 1.5f, middle - x1 + 1.5f, 3f);
                stroke.draw(batch, middle - 1.5f, Math.min(y1, y2) - 1.5f, 3f, Math.abs(y2 - y1) + 3f);
                stroke.draw(batch, middle, y2 - 1.5f, x2 - middle, 3f);
            }
        }
        batch.setColor(Color.WHITE);
        super.draw(batch, parentAlpha);
    }
}
