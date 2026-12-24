package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.model.RecordBook;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;
import java.util.Locale;

/** Arquivo histórico da liga: temporadas, carreiras, Hall da Fama e recordes. */
public class LeagueHistoryScreen implements Screen {
    private enum Tab { SEASONS, CAREERS, HALL, RECORDS }

    private final Main game;
    private final Club playerClub;
    private final Stage stage;
    private Tab activeTab = Tab.SEASONS;
    private String selectedPlayerId;

    public LeagueHistoryScreen(Main game, Club playerClub) {
        this.game = game;
        this.playerClub = playerClub;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() { Gdx.input.setInputProcessor(stage); refreshUI(); }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        LeagueHistory history = game.league.getHistory();
        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "MEMÓRIA HISTÓRICA DA WFL",
            "ARQUIVO DA LIGA  •  DESDE 1969")).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(9f).row();
        page.add(createTabs()).growX().height(52f).padBottom(9f).row();

        Table content;
        if (activeTab == Tab.SEASONS) content = createSeasons(history);
        else if (activeTab == Tab.CAREERS) content = createCareers(history);
        else if (activeTab == Tab.HALL) content = createHall(history);
        else content = createRecords(history);
        page.add(content).grow().padBottom(9f).row();

        TextButton back = ScreenUI.createSecondaryButton(game.skin, "VOLTAR À TABELA");
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new StandingsScreen(game, playerClub));
            }
        });
        page.add(back).width(260f).height(46f).center();
        root.add(page);
        ScreenUI.animateTabContent(content);
        NavigationDrawer.attach(stage, game, playerClub, "TABELA", true);
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createTabs() {
        Table panel = ScreenUI.createPanel();
        addTab(panel, "TEMPORADAS", Tab.SEASONS);
        addTab(panel, "CARREIRAS", Tab.CAREERS);
        addTab(panel, "HALL DA FAMA", Tab.HALL);
        addTab(panel, "LIVRO DE RECORDES", Tab.RECORDS);
        return panel;
    }

    private void addTab(Table panel, String text, Tab tab) {
        TextButton button = activeTab == tab
            ? ScreenUI.createPrimaryButton(game.skin, text)
            : ScreenUI.createSecondaryButton(game.skin, text);
        button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                activeTab = tab;
                refreshUI();
            }
        });
        panel.add(button).growX().uniformX().height(38f).pad(4f);
    }

    private Table createSeasons(LeagueHistory history) {
        Table panel = ScreenUI.createTablePanel();
        Table list = new Table();
        list.top();
        List<LeagueHistory.SeasonRecord> records = history.getSeasons();
        if (records.isEmpty()) {
            list.add(emptyState("A história começa ao fim da temporada atual.",
                "Campeão, vice, MVP, artilheiro, melhor jovem e Pick #1 serão arquivados automaticamente.")).grow().center();
        } else {
            int index = 0;
            for (LeagueHistory.SeasonRecord record : records) {
                list.add(createSeasonCard(record, index++)).growX().padBottom(12f).row();
            }
        }
        ScrollPane scroll = verticalScroll(list, "seasons");
        panel.add(scroll).grow().pad(7f);
        return panel;
    }

    private Table createSeasonCard(LeagueHistory.SeasonRecord record, int index) {
        Table row = ScreenUI.createRow(index);
        row.pad(16f);
        Table season = new Table();
        season.add(ScreenUI.createBoldValue(game.skin, String.valueOf(record.getYear()), StyleFactory.SOFT_YELLOW, Align.center)).row();
        season.add(ScreenUI.createSubtitle(game.skin, "TEMPORADA"));
        row.add(season).width(120f).growY().padRight(18f);
        Table awards = new Table();
        awards.defaults().growX().uniformX().space(14f);
        awards.add(metric("CAMPEÃO", record.getChampion(), ScreenUI.SUCCESS));
        awards.add(metric("VICE-CAMPEÃO", record.getRunnerUp(), Color.WHITE));
        awards.add(metric("MVP", record.getMvp(), StyleFactory.SOFT_YELLOW)).row();
        awards.add(metric("ARTILHEIRO", record.getTopScorer() + "  •  " + record.getTopScorerGoals() + " gols", Color.WHITE));
        awards.add(metric("MELHOR JOVEM", record.getBestYoung(), ScreenUI.SUCCESS));
        LeagueHistory.DraftRecord pick = record.getFirstOverallPick();
        String pickText = pick == null ? "Ainda não registrado" : pick.getPlayerName() + " → " + pick.getOwnerClub()
            + (pick.isViaTrade() ? " (via " + pick.getOriginalClub() + ")" : "");
        awards.add(metric("PICK #1", pickText, StyleFactory.SOFT_YELLOW)).row();
        row.add(awards).minWidth(0f).growX();
        return row;
    }

    private Table createCareers(LeagueHistory history) {
        List<LeagueHistory.PlayerCareer> careers = history.getPlayerCareers();
        if (selectedPlayerId == null && !careers.isEmpty()) selectedPlayerId = careers.get(0).getPlayerId();
        Table columns = new Table();
        columns.add(createCareerList(careers)).width(300f).growY().padRight(12f);
        columns.add(createCareerProfile(history.getPlayerCareer(selectedPlayerId))).minWidth(0f).grow();
        return columns;
    }

    private Table createCareerList(List<LeagueHistory.PlayerCareer> careers) {
        Table panel = ScreenUI.createTablePanel();
        Table list = new Table();
        list.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "JOGADORES")).growX().pad(8f).row();
        panel.add(ScreenUI.createSubtitle(game.skin, careers.size() + " carreiras  •  ordem por legado")).growX().padBottom(12f).row();
        int index = 0;
        for (LeagueHistory.PlayerCareer career : careers) {
            final String playerId = career.getPlayerId();
            Table row = ScreenUI.createRow(index++);
            Color color = playerId.equals(selectedPlayerId) ? StyleFactory.SOFT_YELLOW : Color.WHITE;
            if (playerId.equals(selectedPlayerId)) row.background(StyleFactory.createRoundedPanel(
                StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD));
            Label name = ScreenUI.createBoldValue(game.skin, career.getPlayerName(), color, Align.left);
            name.setEllipsis(true);
            row.add(name).minWidth(0f).growX().left();
            row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(career.getLegacyPoints()), ScreenUI.SUCCESS, Align.right)).width(60f).right();
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { selectedPlayerId = playerId; refreshUI(); }
            });
            list.add(row).minWidth(0f).growX().height(48f).padRight(8f).padBottom(4f).row();
        }
        if (careers.isEmpty()) list.add(emptyState("Nenhuma carreira arquivada.", "Conclua uma temporada para iniciar os registros.")).grow();
        ScrollPane scroll = verticalScroll(list, "career-list");
        panel.add(scroll).minWidth(0f).grow();
        return panel;
    }

    private Table createCareerProfile(LeagueHistory.PlayerCareer career) {
        Table panel = ScreenUI.createTablePanel();
        if (career == null) {
            panel.add(emptyState("Selecione um jogador.", "O histórico anual aparecerá aqui.")).grow();
            return panel;
        }
        Table content = new Table();
        content.top();
        Table hero = ScreenUI.createPanel();
        Table identity = new Table();
        Label playerName = ScreenUI.createSectionTitle(game.skin, career.getPlayerName().toUpperCase(Locale.ROOT));
        playerName.setWrap(true);
        identity.add(playerName).growX().left().row();
        identity.add(ScreenUI.createSubtitle(game.skin, career.getNationality() + "  •  CARREIRA WFL")).growX().left();
        hero.add(identity).minWidth(0f).growX().left().padRight(16f);
        hero.add(metric("JOGOS", String.valueOf(career.getAppearances()), Color.WHITE)).width(82f);
        hero.add(metric("GOLS", String.valueOf(career.getGoals()), ScreenUI.SUCCESS)).width(82f);
        hero.add(metric("ASSIST.", String.valueOf(career.getAssists()), StyleFactory.SOFT_YELLOW)).width(82f);
        hero.add(metric("LEGADO", String.valueOf(career.getLegacyPoints()), StyleFactory.SOFT_YELLOW)).width(82f);
        content.add(hero).growX().minHeight(92f).padBottom(10f).row();

        Table honors = ScreenUI.createPanel();
        honors.add(ScreenUI.createBoldValue(game.skin, career.getTitles() + "x CAMPEÃO WFL", StyleFactory.SOFT_YELLOW, Align.center)).growX();
        honors.add(ScreenUI.createBoldValue(game.skin, career.getMvpAwards() + "x MVP", StyleFactory.SOFT_YELLOW, Align.center)).growX();
        honors.add(ScreenUI.createBoldValue(game.skin, career.getTopScorerAwards() + "x ARTILHEIRO", StyleFactory.SOFT_YELLOW, Align.center)).growX();
        content.add(honors).growX().height(48f).padBottom(7f).row();

        Table table = new Table();
        Table heading = new Table();
        heading.pad(4f, 7f, 4f, 7f);
        careerCells(heading, new String[]{"ANO", "CLUBE", "J", "G", "A", "OVR", "NOTA"}, true);
        table.add(heading).growX().height(36f).row();
        int index = 0;
        for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
            Table row = ScreenUI.createRow(index++);
            careerCells(row, new String[]{String.valueOf(season.getYear()), season.getClubName(),
                String.valueOf(season.getAppearances()), String.valueOf(season.getGoals()),
                String.valueOf(season.getAssists()), String.valueOf(season.getOverall()),
                season.getAverageRating() > 0 ? String.format(Locale.US, "%.1f", season.getAverageRating()) : "—"}, false);
            table.add(row).minWidth(0f).growX().minHeight(46f).padBottom(4f).row();
        }
        content.add(table).growX().top().row();
        content.add(ScreenUI.createSubtitle(game.skin, "J: jogos  •  G: gols  •  A: assistências  •  Nota: média da temporada"))
            .left().padTop(12f).row();
        ScrollPane scroll = verticalScroll(content, "career-profile-" + career.getPlayerId());
        panel.add(scroll).minWidth(0f).grow().pad(7f);
        return panel;
    }

    private Table createHall(LeagueHistory history) {
        Table panel = ScreenUI.createTablePanel();
        Table list = new Table();
        list.top();
        List<LeagueHistory.HallOfFameEntry> entries = history.getHallOfFame();
        if (entries.isEmpty()) {
            list.add(emptyState("O Hall da Fama aguarda sua primeira lenda.",
                "Aposentados são avaliados por títulos, MVPs, gols, assistências, jogos, longevidade e recordes.")).grow().center();
        } else {
            int index = 0;
            for (LeagueHistory.HallOfFameEntry entry : entries) {
                LeagueHistory.PlayerCareer career = history.getPlayerCareer(entry.getPlayerId());
                Table card = ScreenUI.createRow(index++);
                Label legend = ScreenUI.createBoldValue(game.skin, entry.getPlayerName().toUpperCase(Locale.ROOT), StyleFactory.SOFT_YELLOW, Align.left);
                legend.setWrap(true);
                card.add(legend).minWidth(0f).growX().padLeft(18f);
                card.add(metric("ENTRADA", String.valueOf(entry.getInductionYear()), Color.WHITE)).width(150f);
                card.add(metric("TÍTULOS", career != null ? String.valueOf(career.getTitles()) : "—", Color.WHITE)).width(150f);
                card.add(metric("GOLS", career != null ? String.valueOf(career.getGoals()) : "—", ScreenUI.SUCCESS)).width(150f);
                card.add(metric("PONTOS DE LEGADO", String.valueOf(entry.getLegacyPoints()), StyleFactory.SOFT_YELLOW)).width(210f).padRight(12f);
                card.addListener(new ClickListener() {
                    @Override public void clicked(InputEvent event, float x, float y) {
                        selectedPlayerId = entry.getPlayerId(); activeTab = Tab.CAREERS; refreshUI();
                    }
                });
                list.add(card).growX().minHeight(90f).padBottom(7f).row();
            }
        }
        ScrollPane scroll = verticalScroll(list, "hall");
        panel.add(scroll).grow().pad(7f);
        return panel;
    }

    /** Abre direto no livro de recordes. */
    static LeagueHistoryScreen records(Main game, Club playerClub) {
        LeagueHistoryScreen screen = new LeagueHistoryScreen(game, playerClub);
        screen.activeTab = Tab.RECORDS;
        return screen;
    }

    private Table createRecords(LeagueHistory history) {
        Table panel = ScreenUI.createTablePanel();
        Table content = new Table();
        content.top();
        Table clubs = new Table();
        for (RecordBook.ClubMark mark : RecordBook.clubRecords(game.league)) {
            Table card = ScreenUI.createPanel();
            card.pad(10f, 14f, 10f, 14f);
            boolean mine = playerClub != null && playerClub.getName().equals(mark.getClubName());
            if (mine) card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD));
            Label title = ScreenUI.createSubtitle(game.skin, mark.getTitle());
            title.setWrap(true);
            card.add(title).minWidth(0f).growX().left().row();
            Label value = new Label(mark.getValue(), game.skin, "font-heading");
            value.setFontScale(ScreenUI.TEXT_TITLE);
            value.setColor(StyleFactory.SOFT_YELLOW);
            card.add(value).left().padTop(4f).row();
            Label club = ScreenUI.createValueLabel(game.skin, mark.getClubName(), Color.WHITE, Align.left);
            club.setWrap(true);
            card.add(club).minWidth(0f).growX().left().padTop(4f);
            clubs.add(io.github.some_example_name.utils.Motion.cascade(card)).minWidth(0f).growX().uniformX().height(144f).pad(5f);
        }
        content.add(clubs).growX().padBottom(8f).row();
        Table grid = new Table();
        int index = 0;
        for (RecordBook.Category category : RecordBook.Category.values()) {
            grid.add(createRecordCard(category)).minWidth(0f).growX().uniformX().growY().pad(5f);
            if (++index % 2 == 0) grid.row();
        }
        content.add(grid).growX();
        panel.add(verticalScroll(content, "records")).minWidth(0f).grow().pad(9f);
        return panel;
    }

    private Table createRecordCard(RecordBook.Category category) {
        List<RecordBook.Mark> ranking = RecordBook.ranking(game.league, category);
        Table card = ScreenUI.createPanel();
        card.pad(12f, 16f, 12f, 16f);
        card.top();
        Table heading = new Table();
        Label title = ScreenUI.createSectionTitle(game.skin, category.getTitle());
        title.setFontScale(ScreenUI.TEXT_VALUE);
        heading.add(title).left().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, category.getUnit().toUpperCase(Locale.ROOT))).right();
        card.add(heading).growX().padBottom(6f).row();
        for (int i = 0; i < 5; i++) {
            RecordBook.Mark mark = i < ranking.size() ? ranking.get(i) : null;
            Table row = ScreenUI.createRow(i);
            boolean mine = mark != null && isMine(mark.getPlayerId());
            Color color = mine ? StyleFactory.SOFT_YELLOW : mark == null ? StyleFactory.TEXT_MUTED : Color.WHITE;
            row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(i + 1), StyleFactory.PLAYOFF_GOLD, Align.center)).width(34f);
            Label name = ScreenUI.createBoldValue(game.skin, mark == null ? "—" : mark.getName(), color, Align.left);
            name.setEllipsis(true);
            row.add(name).minWidth(0f).prefWidth(260f).growX().left();
            Label detail = ScreenUI.createSubtitle(game.skin, mark == null ? "" : mark.getDetail());
            detail.setEllipsis(true);
            row.add(detail).minWidth(0f).prefWidth(260f).growX().left().padLeft(8f);
            row.add(ScreenUI.createBoldValue(game.skin, mark == null ? "" : String.valueOf(mark.getValue()), color, Align.right)).width(56f).right();
            if (mark != null && game.league.getHistory().getPlayerCareer(mark.getPlayerId()) != null) row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    selectedPlayerId = mark.getPlayerId(); activeTab = Tab.CAREERS; refreshUI();
                }
            });
            card.add(row).minWidth(0f).growX().height(38f).padBottom(3f).row();
        }
        Label chase = ScreenUI.createValueLabel(game.skin, chaseText(ranking), StyleFactory.CREME_AGED, Align.left);
        chase.setEllipsis(true);
        card.add(chase).minWidth(0f).growX().left().padTop(6f);
        return card;
    }

    /** Quanto falta para o melhor jogador do seu clube alcançar o topo. */
    private String chaseText(List<RecordBook.Mark> ranking) {
        RecordBook.Mark best = RecordBook.bestOf(ranking, game.league, playerClub);
        if (best == null) return "Seu elenco ainda não pontuou nesta marca.";
        int gap = ranking.get(0).getValue() - best.getValue();
        return gap == 0 ? "O recorde é do seu elenco: " + best.getName() + "."
            : "Seu melhor: " + best.getName() + ", " + best.getValue() + " (" + (gap == 1 ? "falta 1" : "faltam " + gap) + " para igualar)";
    }

    private boolean isMine(String playerId) {
        if (playerClub != null) for (io.github.some_example_name.model.Player player : playerClub.getSquad()) {
            if (playerId.equals(player.getId())) return true;
        }
        return false;
    }

    private Table metric(String label, String value, Color color) {
        Table box = new Table();
        box.add(ScreenUI.createSubtitle(game.skin, label)).left().row();
        com.badlogic.gdx.scenes.scene2d.ui.Label valueLabel = ScreenUI.createBoldValue(game.skin, value, color, Align.left);
        valueLabel.setWrap(true);
        box.add(valueLabel).minWidth(0f).growX().left().padTop(4f);
        return box;
    }

    private Table emptyState(String title, String subtitle) {
        Table box = ScreenUI.createPanel();
        Label titleLabel = ScreenUI.createSectionTitle(game.skin, title);
        titleLabel.setWrap(true); titleLabel.setAlignment(Align.center);
        Label subtitleLabel = ScreenUI.createSubtitle(game.skin, subtitle);
        subtitleLabel.setWrap(true); subtitleLabel.setAlignment(Align.center);
        box.add(titleLabel).growX().padTop(35f).row();
        box.add(subtitleLabel).growX().padTop(12f).padBottom(35f);
        return box;
    }

    /** Identical column widths and padding for headings and every season row. */
    private void careerCells(Table row, String[] texts, boolean headings) {
        float[] widths = {70f, 0f, 62f, 62f, 62f, 70f, 80f};
        for (int i = 0; i < texts.length; i++) {
            int alignment = i == 1 ? Align.left : Align.center;
            Label label = headings ? header(texts[i], alignment) : value(texts[i],
                i == 3 ? ScreenUI.SUCCESS : i == 0 || i == 4 ? StyleFactory.SOFT_YELLOW : Color.WHITE, alignment);
            if (i == 1) {
                label.setWrap(true);
                row.add(label).minWidth(0f).growX().padRight(8f);
            } else row.add(label).width(widths[i]);
        }
    }

    private ScrollPane verticalScroll(Table content, String name) {
        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setName("history-" + name);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        return scroll;
    }

    private com.badlogic.gdx.scenes.scene2d.ui.Label header(String text, int alignment) {
        return ScreenUI.createTableHeaderLabel(game.skin, text, alignment);
    }

    private com.badlogic.gdx.scenes.scene2d.ui.Label value(String text, Color color, int alignment) {
        return ScreenUI.createValueLabel(game.skin, text, color, alignment);
    }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0f, 0f, 0f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() { stage.dispose(); }
}
