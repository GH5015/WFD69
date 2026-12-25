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
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.model.AwardCategory;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.RecordBook;
import io.github.some_example_name.model.RivalryBook;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.List;
import java.util.Locale;

/** Arquivo histórico da liga: temporadas, lendas (carreiras e Hall da Fama), recordes e rivalidades. */
public class LeagueHistoryScreen implements Screen {
    private enum Tab { SEASONS, LEGENDS, RECORDS, RIVALRIES }
    private enum LegendFilter { HALL, ACTIVE, CLUB, ALL }
    private static final int LIST_LIMIT = 60;

    private final Main game;
    private final Club playerClub;
    private final Stage stage;
    private Tab activeTab = Tab.SEASONS;
    private String selectedPlayerId;
    private String selectedRivalry;
    private int selectedYear;
    private LegendFilter legendFilter;
    private String search = "";
    /** Quem ainda joga, por id; refeito a cada montagem da tela. */
    private final java.util.Map<String, Player> active = new java.util.HashMap<>();

    public LeagueHistoryScreen(Main game, Club playerClub) {
        this.game = game;
        this.playerClub = playerClub;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() { Gdx.input.setInputProcessor(stage); refreshUI(); }

    private final TableSort<LeagueHistory.PlayerSeason> careerSort = new TableSort<LeagueHistory.PlayerSeason>()
        .column("ANO", java.util.Comparator.comparingInt(LeagueHistory.PlayerSeason::getYear))
        .column("CLUBE", java.util.Comparator.comparing(LeagueHistory.PlayerSeason::getClubName))
        .column("J", java.util.Comparator.comparingInt(LeagueHistory.PlayerSeason::getAppearances))
        .column("G", java.util.Comparator.comparingInt(LeagueHistory.PlayerSeason::getGoals))
        .column("A", java.util.Comparator.comparingInt(LeagueHistory.PlayerSeason::getAssists))
        .column("OVR", java.util.Comparator.comparingInt(LeagueHistory.PlayerSeason::getOverall))
        .column("NOTA", java.util.Comparator.comparingDouble(LeagueHistory.PlayerSeason::getAverageRating));

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        LeagueHistory history = game.league.getHistory();
        active.clear();
        for (Club club : game.league.getClubs()) for (Player player : club.getSquad()) active.put(player.getId(), player);
        if (game.freeAgencyService != null) for (Player player : game.freeAgencyService.getFreeAgents()) active.put(player.getId(), player);
        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "MEMÓRIA HISTÓRICA DA WFL",
            history.getSeasons().size() + (history.getSeasons().size() == 1 ? " TEMPORADA" : " TEMPORADAS") + "  •  " + history.getHallOfFame().size() + " NO HALL DA FAMA")).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(9f).row();
        page.add(createTabs()).growX().height(52f).padBottom(9f).row();

        Table content;
        if (activeTab == Tab.SEASONS) content = createSeasons(history);
        else if (activeTab == Tab.LEGENDS) content = createLegends(history);
        else if (activeTab == Tab.RIVALRIES) content = createRivalries();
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
        NavigationDrawer.attach(stage, game, playerClub, "TABELA");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createTabs() {
        Table panel = ScreenUI.createPanel();
        addTab(panel, "TEMPORADAS", Tab.SEASONS);
        addTab(panel, "LENDAS E CARREIRAS", Tab.LEGENDS);
        addTab(panel, "LIVRO DE RECORDES", Tab.RECORDS);
        addTab(panel, "RIVALIDADES", Tab.RIVALRIES);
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

    // ---------------------------------------------------------------- temporadas

    /** Os anos à esquerda; à direita, a temporada escolhida como uma capa. */
    private Table createSeasons(LeagueHistory history) {
        List<LeagueHistory.SeasonRecord> records = history.getSeasons();
        Table page = new Table();
        if (records.isEmpty()) {
            page.add(emptyState("A história começa ao fim da temporada atual.",
                "Campeões da WFL e das conferências, vice, prêmios, seleção do ano e Pick #1 serão arquivados automaticamente.")).growX().center();
            return page;
        }
        LeagueHistory.SeasonRecord selected = history.findSeason(selectedYear);
        if (selected == null) selected = records.get(0);
        selectedYear = selected.getYear();
        page.add(createSummary(history, records)).growX().height(92f).padBottom(10f).row();
        Table columns = new Table();
        Table panel = ScreenUI.createTablePanel();
        Table list = new Table();
        list.top();
        int index = 0;
        for (LeagueHistory.SeasonRecord record : records) {
            final int year = record.getYear();
            boolean now = year == selectedYear;
            Table row = ScreenUI.createRow(index++);
            if (now) row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD));
            row.pad(4f, 10f, 4f, 10f);
            row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(year), now ? StyleFactory.SOFT_YELLOW : Color.WHITE, Align.left)).width(58f);
            row.add(new ClubCrest(clubNamed(record.getChampion()))).size(40f).padRight(8f);
            row.add(line(record.getChampion(), ScreenUI.TEXT_BODY, now ? StyleFactory.SOFT_YELLOW : StyleFactory.CREME_AGED)).growX().minWidth(0f);
            onClick(row, () -> { selectedYear = year; refreshUI(); });
            list.add(row).growX().height(54f).padRight(8f).padBottom(4f).row();
        }
        panel.add(ScreenUI.createSectionTitle(game.skin, "TEMPORADAS")).left().pad(8f, 10f, 6f, 8f).row();
        panel.add(verticalScroll(list, "seasons")).grow().minHeight(0f).pad(0f, 6f, 6f, 6f);
        columns.add(panel).width(330f).growY().padRight(12f);
        columns.add(createSeasonProfile(history, selected)).minWidth(0f).grow();
        page.add(columns).grow().minHeight(0f);
        return page;
    }

    private Table createSummary(LeagueHistory history, List<LeagueHistory.SeasonRecord> records) {
        java.util.Map<String, Integer> titles = new java.util.HashMap<>();
        for (LeagueHistory.SeasonRecord record : records) titles.merge(record.getChampion(), 1, Integer::sum);
        String most = records.get(0).getChampion();
        for (java.util.Map.Entry<String, Integer> entry : titles.entrySet()) if (entry.getValue() > titles.get(most)) most = entry.getKey();
        int own = playerClub == null ? 0 : titles.getOrDefault(playerClub.getName(), 0);
        List<LeagueHistory.PlayerCareer> careers = history.getPlayerCareers();
        final LeagueHistory.PlayerCareer greatest = careers.isEmpty() ? null : careers.get(0);
        Table strip = new Table();
        strip.defaults().grow().uniformX().minWidth(0f).padRight(10f);
        strip.add(summaryCard("MAIOR CAMPEÃO", most, titles.get(most) + (titles.get(most) == 1 ? " título" : " títulos"), new ClubCrest(clubNamed(most))));
        strip.add(summaryCard("ATUAL CAMPEÃO", records.get(0).getChampion(), "Temporada " + records.get(0).getYear(), new ClubCrest(clubNamed(records.get(0).getChampion()))));
        Table legend = summaryCard("MAIOR LEGADO", greatest == null ? "—" : greatest.getPlayerName(),
            greatest == null ? "" : greatest.getLegacyPoints() + " pontos", greatest == null ? null : portrait(greatest));
        if (greatest != null) onClick(legend, () -> openCareer(greatest.getPlayerId()));
        strip.add(legend);
        strip.add(summaryCard("SEU CLUBE", playerClub == null ? "—" : playerClub.getName(), own == 0 ? "Ainda sem títulos" : own + (own == 1 ? " título" : " títulos"),
            playerClub == null ? null : new ClubCrest(playerClub))).padRight(0f);
        return strip;
    }

    private Table summaryCard(String title, String value, String detail, com.badlogic.gdx.scenes.scene2d.Actor picture) {
        Table card = ScreenUI.createSubtlePanel();
        card.pad(8f, 12f, 8f, 12f);
        if (picture != null) card.add(picture).size(66f).padRight(12f);
        Table copy = new Table();
        copy.add(line(title, ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY)).growX().minWidth(0f).row();
        copy.add(line(value, ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW)).growX().minWidth(0f).padTop(2f).row();
        copy.add(line(detail, ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED)).growX().minWidth(0f).padTop(2f);
        card.add(copy).growX().minWidth(0f);
        return card;
    }

    private Table createSeasonProfile(LeagueHistory history, LeagueHistory.SeasonRecord record) {
        Table panel = ScreenUI.createTablePanel();
        Table content = new Table();
        content.top();
        Table hero = ScreenUI.createPanel();
        hero.pad(14f, 20f, 14f, 20f);
        hero.add(Motion.cascade(new Table() {{
            add(new ClubCrest(clubNamed(record.getChampion())).glow(new Color(1f, .82f, .35f, .4f))).size(128f);
        }})).padRight(22f);
        Table champion = new Table();
        champion.add(line("CAMPEÃO DE " + record.getYear(), ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW)).growX().minWidth(0f).row();
        Label name = new Label(record.getChampion().toUpperCase(Locale.ROOT), game.skin, "font-title");
        name.setFontScale(1f);
        name.setWrap(true);
        champion.add(name).growX().minWidth(0f).padTop(2f);
        hero.add(champion).growX().minWidth(0f).padRight(16f);
        Table others = new Table();
        others.defaults().growX().height(42f).padBottom(3f);
        others.add(clubLine("VICE", record.getRunnerUp())).row();
        others.add(clubLine("OCIDENTE", conferenceChampion(record, "Ocidental"))).row();
        others.add(clubLine("ORIENTE", conferenceChampion(record, "Oriental")));
        hero.add(others).width(400f);
        content.add(hero).growX().padBottom(10f).row();

        content.add(ScreenUI.createSectionTitle(game.skin, "PRÊMIOS")).left().padBottom(6f).row();
        Table awards = new Table();
        int index = 0;
        for (int i = AwardCategory.values().length - 1; i >= 0; i--) {
            awards.add(awardCard(history, record, AwardCategory.values()[i])).growX().uniformX().minWidth(0f).height(98f).pad(4f);
            if (++index % 3 == 0) awards.row();
        }
        content.add(awards).growX().padBottom(8f).row();

        Table lower = new Table();
        Table team = ScreenUI.createPanel();
        team.top().pad(12f, 16f, 12f, 16f);
        team.add(ScreenUI.createSectionTitle(game.skin, "SELEÇÃO DO ANO")).left().colspan(2).padBottom(6f).row();
        int slot = 0;
        for (LeagueHistory.TeamOfYearMember member : record.getTeamOfYear()) {
            final LeagueHistory.PlayerCareer career = history.findCareer(member.getPlayerName(), record.getYear());
            Table row = ScreenUI.createRow(slot);
            row.pad(3f, 8f, 3f, 8f);
            row.add(ScreenUI.createBadge(game.skin, member.getSlot(), StyleFactory.getPositionColor(member.getSlot()))).width(52f).height(24f).padRight(8f);
            row.add(new ClubCrest(clubNamed(member.getClubName()))).size(28f).padRight(8f);
            row.add(line(member.getPlayerName(), ScreenUI.TEXT_BODY, Color.WHITE)).growX().minWidth(0f);
            row.add(ScreenUI.createBoldValue(game.skin, member.getAverageRating() > 0 ? String.format(Locale.US, "%.1f", member.getAverageRating()) : "—",
                StyleFactory.SOFT_YELLOW, Align.right)).width(44f);
            if (career != null) onClick(row, () -> openCareer(career.getPlayerId()));
            team.add(row).growX().uniformX().minWidth(0f).height(40f).pad(2f);
            if (++slot % 2 == 0) team.row();
        }
        lower.add(team).grow().minWidth(0f).padRight(10f);
        Table side = ScreenUI.createPanel();
        side.top().pad(12f, 16f, 12f, 16f);
        side.add(ScreenUI.createSectionTitle(game.skin, "TAMBÉM EM " + record.getYear())).left().padBottom(8f).row();
        side.add(fact("Melhor jovem", record.getBestYoung())).growX().padBottom(10f).row();
        LeagueHistory.DraftRecord pick = record.getFirstOverallPick();
        side.add(fact("Pick #1 do Draft seguinte", pick == null ? "Ainda não registrada" : pick.getPlayerName())).growX().row();
        if (pick != null) side.add(clubLine(pick.isViaTrade() ? "VIA TROCA" : "ESCOLHEU", pick.getOwnerClub())).growX().height(42f).padTop(6f);
        lower.add(side).width(400f).growY();
        content.add(lower).growX();
        panel.add(verticalScroll(content, "season-profile")).minWidth(0f).grow().pad(9f);
        return panel;
    }

    /** Vencedor de um prêmio com o retrato e o número que o elegeu; leva à carreira dele. */
    private Table awardCard(LeagueHistory history, LeagueHistory.SeasonRecord record, AwardCategory category) {
        Table card = ScreenUI.createPanel();
        card.pad(8f, 12f, 8f, 12f);
        List<LeagueHistory.AwardNominee> nominees = history.getNominees(record, category);
        LeagueHistory.AwardNominee winner = nominees.isEmpty() ? null : nominees.get(0);
        if (winner == null) {
            card.add(fact(category.getTitle(), "Sem registro")).growX();
            return card;
        }
        final LeagueHistory.PlayerCareer career = history.findCareer(winner.getPlayerName(), record.getYear());
        Club club = clubNamed(winner.getClubName());
        card.add(career != null ? portrait(career) : PlayerPortrait.named(winner.getPlayerName(), club, winner.getAge())).size(72f).padRight(12f);
        Table copy = new Table();
        copy.add(line(category.getTitle(), ScreenUI.TEXT_CAPTION, category == AwardCategory.MVP ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_SECONDARY)).growX().minWidth(0f).row();
        copy.add(line(winner.getPlayerName(), ScreenUI.TEXT_VALUE, Color.WHITE)).growX().minWidth(0f).padTop(2f).row();
        copy.add(line(awardNumber(winner, category), ScreenUI.TEXT_CAPTION, ScreenUI.SUCCESS)).growX().minWidth(0f).padTop(2f);
        card.add(copy).growX().minWidth(0f);
        if (club != null) card.add(new ClubCrest(club)).size(38f).padLeft(6f);
        if (career != null) onClick(card, () -> openCareer(career.getPlayerId()));
        return card;
    }

    private static String awardNumber(LeagueHistory.AwardNominee winner, AwardCategory category) {
        switch (category) {
            case SCORER: return winner.getGoals() + " gols";
            case ASSISTS: return winner.getAssists() + " assistências";
            case GOALKEEPER:
            case DEFENDER: return winner.getCleanSheets() + " jogos sem sofrer gol";
            default: return winner.getAverageRating() > 0 ? String.format(Locale.US, "nota %.1f", winner.getAverageRating()) + "  •  " + winner.getGoals() + " gols"
                : "OVR " + winner.getOverall();
        }
    }

    private Table clubLine(String label, String name) {
        Table row = ScreenUI.createSubtlePanel();
        row.pad(4f, 10f, 4f, 10f);
        row.add(line(label, ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY)).width(92f);
        Club club = clubNamed(name);
        if (club != null) row.add(new ClubCrest(club)).size(30f).padRight(8f);
        row.add(line(name, ScreenUI.TEXT_BODY, Color.WHITE)).growX().minWidth(0f);
        return row;
    }

    private Table fact(String title, String value) {
        Table fact = new Table();
        fact.add(line(title, ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY)).growX().minWidth(0f).row();
        fact.add(line(value, ScreenUI.TEXT_VALUE, Color.WHITE)).growX().minWidth(0f).padTop(2f);
        return fact;
    }

    private Club clubNamed(String name) {
        if (name != null) for (Club club : game.league.getClubs()) if (name.equals(club.getName())) return club;
        return null;
    }

    private Label line(String text, float scale, Color color) {
        Label label = ScreenUI.createBoldValue(game.skin, text == null ? "—" : text, color, Align.left);
        label.setFontScale(scale);
        label.setEllipsis(true);
        return label;
    }

    private static void onClick(com.badlogic.gdx.scenes.scene2d.Actor actor, final Runnable action) {
        actor.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        actor.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
    }

    private String conferenceChampion(LeagueHistory.SeasonRecord record, String conference) {
        String name = LeagueHistory.conferenceChampion(game.league, record, conference);
        return name == null ? "Sem registro" : name;
    }

    // ---------------------------------------------------------------- lendas: carreiras e Hall da Fama

    private void openCareer(String playerId) {
        selectedPlayerId = playerId;
        activeTab = Tab.LEGENDS;
        if (legendFilter != null && !matches(game.league.getHistory().getPlayerCareer(playerId), legendFilter)) legendFilter = LegendFilter.ALL;
        search = "";
        refreshUI();
    }

    private boolean matches(LeagueHistory.PlayerCareer career, LegendFilter filter) {
        if (career == null) return false;
        Player player = active.get(career.getPlayerId());
        switch (filter) {
            case HALL: return game.league.getHistory().getHallEntry(career.getPlayerId()) != null;
            case ACTIVE: return player != null;
            case CLUB: return playerClub != null && (player != null && player.getCurrentClub() == playerClub
                || career.getSeasons().stream().anyMatch(season -> playerClub.getName().equals(season.getClubName())));
            default: return true;
        }
    }

    /** Uma lista só: quem já está no Hall, quem está a caminho e todas as outras carreiras. */
    private Table createLegends(LeagueHistory history) {
        List<LeagueHistory.PlayerCareer> careers = history.getPlayerCareers();
        if (legendFilter == null) {
            LeagueHistory.PlayerCareer chosen = selectedPlayerId == null ? null : history.getPlayerCareer(selectedPlayerId);
            legendFilter = !history.getHallOfFame().isEmpty() && (chosen == null || matches(chosen, LegendFilter.HALL)) ? LegendFilter.HALL : LegendFilter.ALL;
        }
        List<LeagueHistory.PlayerCareer> listed = new java.util.ArrayList<>();
        String wanted = search.trim().toLowerCase(Locale.ROOT);
        for (LeagueHistory.PlayerCareer career : careers)
            if (matches(career, legendFilter) && career.getPlayerName().toLowerCase(Locale.ROOT).contains(wanted)) listed.add(career);
        boolean visible = false;
        for (LeagueHistory.PlayerCareer career : listed) if (career.getPlayerId().equals(selectedPlayerId)) visible = true;
        if (!visible) selectedPlayerId = listed.isEmpty() ? null : listed.get(0).getPlayerId();
        Table columns = new Table();
        columns.add(createLegendList(history, listed)).width(470f).growY().padRight(12f);
        columns.add(createCareerProfile(history, selectedPlayerId == null ? null : history.getPlayerCareer(selectedPlayerId))).minWidth(0f).grow();
        return columns;
    }

    private Table createLegendList(LeagueHistory history, List<LeagueHistory.PlayerCareer> careers) {
        Table panel = ScreenUI.createTablePanel();
        panel.top();
        Table chips = new Table();
        addFilter(chips, "HALL DA FAMA", LegendFilter.HALL, 132f);
        addFilter(chips, "EM ATIVIDADE", LegendFilter.ACTIVE, 124f);
        addFilter(chips, "MEU CLUBE", LegendFilter.CLUB, 104f);
        addFilter(chips, "TODOS", LegendFilter.ALL, 72f);
        panel.add(chips).growX().pad(8f, 8f, 6f, 8f).row();
        final TextField field = new TextField(search, game.skin);
        field.setName("legend-search");
        field.setMessageText("Buscar jogador e apertar Enter");
        field.setTextFieldListener((source, key) -> {
            if (key == '\n' || key == '\r') { search = source.getText(); refreshUI(); }
        });
        panel.add(field).growX().height(36f).pad(0f, 8f, 6f, 8f).row();
        int shown = Math.min(LIST_LIMIT, careers.size());
        panel.add(ScreenUI.createSubtitle(game.skin, (shown < careers.size() ? "Mostrando " + shown + " de " + careers.size() : careers.size()
            + (careers.size() == 1 ? " jogador" : " jogadores")) + "  •  por pontos de legado")).left().pad(0f, 10f, 6f, 8f).row();
        Table list = new Table();
        list.top();
        for (int i = 0; i < shown; i++) list.add(legendRow(history, careers.get(i), i)).growX().height(66f).padRight(8f).padBottom(4f).row();
        if (careers.isEmpty()) {
            boolean hall = legendFilter == LegendFilter.HALL && search.isEmpty();
            list.add(emptyState(hall ? "O Hall da Fama aguarda sua primeira lenda." : "Nenhuma carreira encontrada.",
                hall ? "Os jogadores entram quando se aposentam. Veja em \"Em atividade\" quem está a caminho."
                    : history.getSeasons().isEmpty() ? "Conclua uma temporada para iniciar os registros." : "Tente outro filtro ou outro nome.")).growX();
        }
        panel.add(verticalScroll(list, "career-list")).minWidth(0f).grow().minHeight(0f).pad(0f, 6f, 6f, 6f);
        return panel;
    }

    private void addFilter(Table chips, String text, final LegendFilter filter, float width) {
        TextButton button = ScreenUI.createInteractiveButton(text, game.skin, "toggle");
        button.setName("legend-filter-" + filter.name());
        button.setChecked(legendFilter == filter);
        button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        onClick(button, () -> { legendFilter = filter; refreshUI(); });
        chips.add(button).width(width).height(34f).padRight(5f);
    }

    private Table legendRow(LeagueHistory history, LeagueHistory.PlayerCareer career, int index) {
        boolean selected = career.getPlayerId().equals(selectedPlayerId);
        LeagueHistory.HallOfFameEntry entry = history.getHallEntry(career.getPlayerId());
        Table row = ScreenUI.createRow(index);
        if (selected) row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD));
        row.pad(4f, 8f, 4f, 10f);
        row.add(line(String.valueOf(index + 1), ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED)).width(26f);
        row.add(portrait(career)).size(50f).padRight(10f);
        Table copy = new Table();
        copy.add(line((entry != null ? "★ " : "") + career.getPlayerName(), ScreenUI.TEXT_VALUE, selected || entry != null ? StyleFactory.SOFT_YELLOW : Color.WHITE)).growX().minWidth(0f).row();
        if (entry != null) copy.add(line("Hall da Fama, classe de " + entry.getInductionYear(), ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED)).growX().minWidth(0f).padTop(2f);
        else {
            // O caminho até o Hall aparece já na lista.
            float progress = LeagueHistory.hallProgress(career);
            boolean retired = active.get(career.getPlayerId()) == null;
            Table path = new Table();
            path.add(line(retired ? "Aposentado" : progress >= 1f ? "Vaga garantida" : "Hall: " + Math.round(progress * 100) + "%",
                ScreenUI.TEXT_CAPTION, progress >= 1f && !retired ? ScreenUI.SUCCESS : StyleFactory.TEXT_SECONDARY)).width(150f);
            if (!retired) path.add(ScreenUI.createBlockProgress(game.skin, progress * 100d, 10, progress >= 1f ? ScreenUI.SUCCESS : StyleFactory.GOLD)).left().expandX();
            copy.add(path).growX().minWidth(0f).padTop(3f);
        }
        row.add(copy).growX().minWidth(0f);
        row.add(line(String.valueOf(career.getLegacyPoints()), ScreenUI.TEXT_VALUE, ScreenUI.SUCCESS)).padLeft(8f);
        onClick(row, () -> { selectedPlayerId = career.getPlayerId(); refreshUI(); });
        return row;
    }

    private PlayerPortrait portrait(LeagueHistory.PlayerCareer career) {
        Player player = active.get(career.getPlayerId());
        if (player != null) return new PlayerPortrait(player);
        LeagueHistory.PlayerSeason last = career.getLastSeason();
        return new PlayerPortrait(career.getPlayerName(), career.getNationality(), last == null ? null : clubNamed(last.getClubName()), last == null ? 30 : last.getAge());
    }

    private Table createCareerProfile(LeagueHistory history, final LeagueHistory.PlayerCareer career) {
        Table panel = ScreenUI.createTablePanel();
        if (career == null) {
            panel.add(emptyState("Selecione um jogador.", "A carreira completa e o caminho até o Hall da Fama aparecem aqui.")).growX().pad(20f);
            return panel;
        }
        final Player player = active.get(career.getPlayerId());
        LeagueHistory.HallOfFameEntry entry = history.getHallEntry(career.getPlayerId());
        Table content = new Table();
        content.top();

        Table hero = ScreenUI.createPanel();
        hero.pad(14f, 18f, 14f, 18f);
        if (entry != null) hero.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE_DEEP).lerp(StyleFactory.GOLD, .14f), StyleFactory.GOLD));
        hero.add(portrait(career).large()).size(150f).padRight(20f);
        Table identity = new Table();
        identity.add(line(entry != null ? "★ HALL DA FAMA  •  CLASSE DE " + entry.getInductionYear() : player != null ? "EM ATIVIDADE" : "CARREIRA ENCERRADA",
            ScreenUI.TEXT_BODY, entry != null ? StyleFactory.SOFT_YELLOW : player != null ? ScreenUI.SUCCESS : StyleFactory.TEXT_SECONDARY)).growX().minWidth(0f).row();
        Label name = new Label(career.getPlayerName().toUpperCase(Locale.ROOT), game.skin, "font-title");
        name.setFontScale(.9f);
        name.setWrap(true);
        identity.add(name).growX().minWidth(0f).padTop(2f).row();
        LeagueHistory.PlayerSeason first = career.getSeasons().get(0), last = career.getLastSeason();
        identity.add(line(career.getNationality() + (player != null ? "  •  " + player.getPosition() + "  •  " + player.getAge() + " anos  •  "
            + (player.getCurrentClub() == null ? "sem clube" : player.getCurrentClub().getName()) : "  •  " + first.getYear() + " a " + last.getYear()),
            ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED)).growX().minWidth(0f).padTop(4f).row();
        java.util.Set<String> clubs = new java.util.LinkedHashSet<>();
        for (LeagueHistory.PlayerSeason season : career.getSeasons()) clubs.add(season.getClubName());
        Table crests = new Table();
        for (String club : clubs) if (clubNamed(club) != null) crests.add(new ClubCrest(clubNamed(club))).size(38f).padRight(6f);
        identity.add(crests).left().padTop(6f);
        hero.add(identity).growX().minWidth(0f);
        content.add(hero).growX().padBottom(9f).row();

        double rating = 0d;
        int rated = 0;
        for (LeagueHistory.PlayerSeason season : career.getSeasons()) if (season.getAverageRating() > 0) { rating += season.getAverageRating(); rated++; }
        Table numbers = new Table();
        numbers.defaults().grow().uniformX().minWidth(0f).padRight(6f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "TEMPORADAS", String.valueOf(career.getSeasons().size()), Color.WHITE));
        numbers.add(ScreenUI.createStatusBox(game.skin, "JOGOS", String.valueOf(career.getAppearances()), Color.WHITE));
        numbers.add(ScreenUI.createStatusBox(game.skin, "GOLS", String.valueOf(career.getGoals()), ScreenUI.SUCCESS));
        numbers.add(ScreenUI.createStatusBox(game.skin, "ASSISTÊNCIAS", String.valueOf(career.getAssists()), ScreenUI.SUCCESS));
        numbers.add(ScreenUI.createStatusBox(game.skin, "NOTA MÉDIA", rated == 0 ? "—" : String.format(Locale.US, "%.1f", rating / rated), Color.WHITE));
        numbers.add(ScreenUI.createStatusBox(game.skin, "LEGADO", String.valueOf(career.getLegacyPoints()), StyleFactory.SOFT_YELLOW)).padRight(0f);
        content.add(numbers).growX().height(76f).padBottom(9f).row();

        Table middle = new Table();
        middle.add(createHallPath(career, entry, player)).grow().uniformX().minWidth(0f).padRight(10f);
        middle.add(createHonours(history, career)).grow().uniformX().minWidth(0f);
        content.add(middle).growX().padBottom(9f).row();

        Table table = new Table();
        Table heading = new Table();
        heading.pad(4f, 7f, 4f, 7f);
        careerCells(heading, new String[]{"ANO", "CLUBE", "J", "G", "A", "OVR", "NOTA"}, true);
        table.add(heading).growX().height(36f).row();
        int index = 0;
        List<LeagueHistory.PlayerSeason> seasons = new java.util.ArrayList<>(career.getSeasons());
        careerSort.sort(seasons);
        for (LeagueHistory.PlayerSeason season : seasons) {
            Table row = ScreenUI.createRow(index++);
            careerCells(row, new String[]{String.valueOf(season.getYear()), season.getClubName(),
                String.valueOf(season.getAppearances()), String.valueOf(season.getGoals()),
                String.valueOf(season.getAssists()), String.valueOf(season.getOverall()),
                season.getAverageRating() > 0 ? String.format(Locale.US, "%.1f", season.getAverageRating()) : "—"}, false);
            table.add(row).minWidth(0f).growX().minHeight(42f).padBottom(3f).row();
        }
        content.add(table).growX().top().row();
        content.add(ScreenUI.createSubtitle(game.skin, "J: jogos  •  G: gols  •  A: assistências  •  Nota: média da temporada"))
            .left().padTop(8f).row();
        panel.add(verticalScroll(content, "career-profile-" + career.getPlayerId())).minWidth(0f).grow().pad(7f);
        return panel;
    }

    /** As portas do Hall da Fama e quanto falta em cada uma. */
    private Table createHallPath(LeagueHistory.PlayerCareer career, LeagueHistory.HallOfFameEntry entry, Player player) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(12f, 16f, 12f, 16f);
        panel.add(ScreenUI.createSectionTitle(game.skin, entry != null ? "POR QUE É UMA LENDA" : "CAMINHO ATÉ O HALL DA FAMA")).left().row();
        LeagueHistory.HallCriterion closest = LeagueHistory.closestToHall(career);
        boolean qualified = closest.progress(career) >= 1f;
        Label verdict = ScreenUI.createSubtitle(game.skin, entry != null ? "Entrou em " + entry.getInductionYear() + " com " + entry.getLegacyPoints() + " pontos de legado."
            : player == null ? "Parou antes de cumprir um dos critérios."
            : qualified ? "Já garantiu a vaga: entra assim que se aposentar."
            : "Basta cumprir um critério até se aposentar. Mais perto: " + closest.getLabel().toLowerCase(Locale.ROOT) + ".");
        verdict.setColor(entry != null || qualified ? ScreenUI.SUCCESS : StyleFactory.CREME_AGED);
        verdict.setWrap(true);
        panel.add(verdict).growX().minWidth(0f).padTop(3f).padBottom(8f).row();
        for (LeagueHistory.HallCriterion criterion : LeagueHistory.HallCriterion.values()) {
            float progress = criterion.progress(career);
            Color color = progress >= 1f ? ScreenUI.SUCCESS : criterion == closest ? StyleFactory.SOFT_YELLOW : Color.WHITE;
            Table row = new Table();
            row.add(line((progress >= 1f ? "✓ " : "") + criterion.getLabel(), ScreenUI.TEXT_BODY, color)).growX().minWidth(0f);
            row.add(line(criterion.valueOf(career) + " de " + criterion.getGoal(), ScreenUI.TEXT_BODY, color)).padLeft(8f);
            panel.add(row).growX().padBottom(3f).row();
            Table track = new Table();
            track.background(StyleFactory.createSolid(StyleFactory.TRACK));
            if (progress > 0f) track.add(new Image(StyleFactory.createSolid(progress >= 1f ? StyleFactory.SUCCESS : StyleFactory.GOLD)))
                .width(com.badlogic.gdx.scenes.scene2d.ui.Value.percentWidth(progress, track)).growY();
            track.left();
            panel.add(track).growX().height(6f).padBottom(9f).row();
        }
        return panel;
    }

    private Table createHonours(LeagueHistory history, LeagueHistory.PlayerCareer career) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(12f, 16f, 12f, 16f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "CONQUISTAS")).left().padBottom(6f).row();
        List<String> honours = history.getHonours(career);
        int shown = 0;
        for (String honour : honours) {
            if (shown++ == 7) { panel.add(ScreenUI.createSubtitle(game.skin, "e mais " + (honours.size() - 7))).left().padTop(3f).row(); break; }
            int cut = honour.indexOf('|');
            Table row = new Table();
            row.add(line(honour.substring(0, cut), ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW)).width(56f);
            row.add(line(honour.substring(cut + 1), ScreenUI.TEXT_BODY, Color.WHITE)).growX().minWidth(0f);
            panel.add(row).growX().height(28f).row();
        }
        if (honours.isEmpty()) panel.add(ScreenUI.createSubtitle(game.skin, "Ainda sem títulos ou prêmios.")).left().row();
        panel.add().expandY().row();
        Label legacy = ScreenUI.createSubtitle(game.skin, "Legado: " + career.getAppearances() + " de jogos, " + career.getGoals() * 4 + " de gols, "
            + career.getAssists() * 3 + " de assistências e " + (career.getLegacyPoints() - career.getAppearances() - career.getGoals() * 4 - career.getAssists() * 3)
            + " de títulos, prêmios e temporadas.");
        legacy.setWrap(true);
        panel.add(legacy).growX().minWidth(0f).padTop(8f);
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
            Table owner = new Table();
            if (clubNamed(mark.getClubName()) != null) owner.add(new ClubCrest(clubNamed(mark.getClubName()))).size(38f).padRight(8f);
            Label club = ScreenUI.createValueLabel(game.skin, mark.getClubName(), Color.WHITE, Align.left);
            club.setWrap(true);
            owner.add(club).minWidth(0f).growX();
            card.add(owner).minWidth(0f).growX().left().padTop(4f);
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
                    openCareer(mark.getPlayerId());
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

    /** À esquerda os rivais do clube e os maiores duelos da liga; à direita, o capítulo a capítulo. */
    private Table createRivalries() {
        RivalryBook book = game.league.getRivalries();
        List<RivalryBook.Rivalry> own = playerClub == null ? new java.util.ArrayList<>() : book.of(game.league, playerClub);
        List<RivalryBook.Rivalry> top = book.top(game.league, 8);
        RivalryBook.Rivalry selected = null;
        for (RivalryBook.Rivalry rivalry : own) if (rivalryId(rivalry).equals(selectedRivalry)) selected = rivalry;
        for (RivalryBook.Rivalry rivalry : top) if (selected == null && rivalryId(rivalry).equals(selectedRivalry)) selected = rivalry;
        if (selected == null) selected = !own.isEmpty() ? own.get(0) : top.isEmpty() ? null : top.get(0);

        Table panel = ScreenUI.createTablePanel();
        Table list = new Table();
        list.top();
        addRivalryList(list, "SEUS RIVAIS", own, selected, true);
        addRivalryList(list, "MAIORES DA WFL", top, selected, false);
        panel.add(verticalScroll(list, "rivalry-list")).minWidth(0f).grow().pad(6f);
        Table columns = new Table();
        columns.add(panel).width(490f).growY().padRight(12f);
        columns.add(createRivalryProfile(selected)).minWidth(0f).grow();
        return columns;
    }

    private static String rivalryId(RivalryBook.Rivalry rivalry) {
        return rivalry.getFirst().compareTo(rivalry.getSecond()) < 0
            ? rivalry.getFirst() + "|" + rivalry.getSecond() : rivalry.getSecond() + "|" + rivalry.getFirst();
    }

    private void addRivalryList(Table list, String title, List<RivalryBook.Rivalry> rivalries, RivalryBook.Rivalry selected, boolean own) {
        list.add(ScreenUI.createSectionTitle(game.skin, title)).left().pad(8f).row();
        if (rivalries.isEmpty()) {
            Label none = ScreenUI.createSubtitle(game.skin, "Rivais nascem em decisões de playoffs.");
            none.setWrap(true);
            list.add(none).minWidth(0f).growX().pad(8f).row();
        }
        int index = 0;
        for (RivalryBook.Rivalry rivalry : rivalries) {
            Table row = ScreenUI.createRow(index++);
            row.pad(6f, 12f, 6f, 12f);
            boolean active = selected != null && rivalryId(rivalry).equals(rivalryId(selected));
            if (active) row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD)).pad(6f, 12f, 6f, 12f);
            String text = own ? rivalry.opponentOf(playerClub.getName()) : rivalry.getFirst() + " × " + rivalry.getSecond();
            Label name = ScreenUI.createBoldValue(game.skin, text, active ? StyleFactory.SOFT_YELLOW : Color.WHITE, Align.left);
            name.setWrap(true);
            if (own) row.add(new ClubCrest(clubNamed(rivalry.opponentOf(playerClub.getName())))).size(44f).padRight(10f);
            else {
                row.add(new ClubCrest(clubNamed(rivalry.getFirst()))).size(34f).padRight(4f);
                row.add(new ClubCrest(clubNamed(rivalry.getSecond()))).size(34f).padRight(10f);
            }
            Table texts = new Table();
            texts.add(name).minWidth(0f).growX().left().row();
            Label label = ScreenUI.createSubtitle(game.skin, rivalry.getLabel());
            label.setEllipsis(true);
            texts.add(label).minWidth(0f).growX().left();
            row.add(texts).minWidth(0f).growX();
            row.add(rivalryMeter(rivalry.getLevel(), 12f, 8f)).right().padLeft(8f);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { selectedRivalry = rivalryId(rivalry); refreshUI(); }
            });
            list.add(row).minWidth(0f).growX().minHeight(60f).padRight(8f).padBottom(4f).row();
        }
    }

    private Table rivalryMeter(int level, float width, float height) {
        Table meter = new Table();
        for (int i = 0; i < 5; i++) meter.add(new Image(StyleFactory.createSolid(i >= level ? StyleFactory.TRACK
            : level >= 5 ? StyleFactory.DANGER : StyleFactory.GOLD))).size(width, height).padLeft(3f);
        return meter;
    }

    private Table createRivalryProfile(RivalryBook.Rivalry rivalry) {
        Table panel = ScreenUI.createTablePanel();
        if (rivalry == null) {
            panel.add(emptyState("Nenhuma rivalidade ainda.", "Finais e eliminações escrevem os primeiros capítulos.")).grow();
            return panel;
        }
        // O clube do usuário fica sempre do lado esquerdo.
        String left = playerClub != null && playerClub.getName().equals(rivalry.getSecond()) ? rivalry.getSecond() : rivalry.getFirst();
        String right = rivalry.opponentOf(left);
        Table content = new Table();
        content.top();

        Table hero = ScreenUI.createPanel();
        hero.pad(14f, 20f, 14f, 20f);
        Label title = new Label(rivalry.getLabel(), game.skin, "font-heading");
        title.setColor(rivalry.getLevel() >= 5 ? StyleFactory.DANGER : StyleFactory.SOFT_YELLOW);
        title.setWrap(true);
        title.setAlignment(Align.center);
        hero.add(title).minWidth(0f).growX().colspan(3).row();
        hero.add(rivalryMeter(rivalry.getLevel(), 30f, 10f)).colspan(3).padTop(8f).padBottom(12f).row();
        hero.add(rivalSide(left, rivalry)).minWidth(0f).growX().uniformX();
        Table middle = new Table();
        middle.add(ScreenUI.createBoldValue(game.skin, String.valueOf(rivalry.getDraws()), Color.WHITE, Align.center)).row();
        middle.add(ScreenUI.createSubtitle(game.skin, rivalry.getDraws() == 1 ? "EMPATE" : "EMPATES"));
        hero.add(middle).width(130f);
        hero.add(rivalSide(right, rivalry)).minWidth(0f).growX().uniformX();
        content.add(hero).growX().padBottom(9f).row();

        Table facts = new Table();
        facts.defaults().minWidth(0f).growX().uniformX().growY().pad(3f);
        facts.add(ScreenUI.createStatusBox(game.skin, "JOGOS", String.valueOf(rivalry.getMatches()), Color.WHITE));
        facts.add(ScreenUI.createStatusBox(game.skin, "GOLS", rivalry.getGoals(left) + " x " + rivalry.getGoals(right), StyleFactory.SOFT_YELLOW));
        facts.add(ScreenUI.createStatusBox(game.skin, "DECISÕES", rivalry.getDecisionsWon(left) + " x " + rivalry.getDecisionsWon(right), StyleFactory.SOFT_YELLOW));
        facts.add(ScreenUI.createStatusBox(game.skin, "TEMPERATURA", rivalry.getHeat() + "°", rivalry.getHeat() >= 60 ? ScreenUI.DANGER : ScreenUI.WARNING));
        content.add(facts).growX().height(84f).padBottom(9f).row();

        Table decisions = ScreenUI.createPanel();
        decisions.pad(12f, 18f, 12f, 18f);
        decisions.add(ScreenUI.createSectionTitle(game.skin, "CAPÍTULOS DECISIVOS")).left().padBottom(6f).row();
        for (RivalryBook.Decision decision : rivalry.getDecisions()) {
            boolean mine = playerClub != null && playerClub.getName().equals(decision.getWinner());
            boolean lost = playerClub != null && playerClub.getName().equals(decision.getLoser());
            Label text = ScreenUI.createValueLabel(game.skin, decision.describe(), mine ? ScreenUI.SUCCESS : lost ? ScreenUI.DANGER : Color.WHITE, Align.left);
            text.setWrap(true);
            decisions.add(text).minWidth(0f).growX().left().padTop(4f).row();
        }
        if (rivalry.getDecisions().isEmpty()) decisions.add(ScreenUI.createSubtitle(game.skin, "Os dois ainda não se enfrentaram em playoffs.")).left().row();
        content.add(decisions).growX().padBottom(9f).row();

        Table meetings = ScreenUI.createPanel();
        meetings.pad(12f, 18f, 12f, 18f);
        meetings.add(ScreenUI.createSectionTitle(game.skin, "ÚLTIMOS ENCONTROS")).left().padBottom(6f).row();
        int index = 0;
        for (RivalryBook.Meeting meeting : rivalry.getMeetings()) {
            Table row = ScreenUI.createRow(index++);
            Color result = meeting.getWinner() == null ? Color.WHITE : meeting.getWinner().equals(left) ? ScreenUI.SUCCESS : ScreenUI.DANGER;
            row.add(ScreenUI.createSubtitle(game.skin, meeting.getSeason() + (meeting.isPlayoffs() ? " • PLAYOFFS" : ""))).width(170f).left();
            row.add(ScreenUI.createValueLabel(game.skin, meeting.getHome(), Color.WHITE, Align.right)).minWidth(0f).growX().uniformX();
            row.add(ScreenUI.createBoldValue(game.skin, meeting.getHomeGoals() + " x " + meeting.getAwayGoals(), result, Align.center)).width(90f);
            row.add(ScreenUI.createValueLabel(game.skin, meeting.getAway(), Color.WHITE, Align.left)).minWidth(0f).growX().uniformX();
            meetings.add(row).minWidth(0f).growX().height(38f).padBottom(3f).row();
        }
        if (index == 0) meetings.add(ScreenUI.createSubtitle(game.skin, "O primeiro duelo ainda vai acontecer.")).left();
        content.add(meetings).growX().row();
        panel.add(verticalScroll(content, "rivalry-profile")).minWidth(0f).grow().pad(9f);
        return panel;
    }

    private Table rivalSide(String club, RivalryBook.Rivalry rivalry) {
        Table side = new Table();
        if (clubNamed(club) != null) side.add(new ClubCrest(clubNamed(club))).size(96f).padBottom(6f).row();
        Label name = ScreenUI.createBoldValue(game.skin, club, Color.WHITE, Align.center);
        name.setWrap(true);
        side.add(name).minWidth(0f).growX().row();
        Label wins = new Label(String.valueOf(rivalry.getWins(club)), game.skin, "font-title");
        wins.setFontScale(ScreenUI.TEXT_TITLE);
        side.add(wins).row();
        RivalryBook.Meeting best = rivalry.getBiggestWin(club);
        Label biggest = ScreenUI.createSubtitle(game.skin, best == null ? "SEM VITÓRIAS" : "MAIOR VITÓRIA: "
            + Math.max(best.getHomeGoals(), best.getAwayGoals()) + " x " + Math.min(best.getHomeGoals(), best.getAwayGoals()) + " (" + best.getSeason() + ")");
        side.add(biggest);
        return side;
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
            com.badlogic.gdx.scenes.scene2d.Actor label = headings
                ? careerSort.header(game.skin, texts[i], alignment, this::refreshUI) : value(texts[i],
                i == 3 ? ScreenUI.SUCCESS : i == 0 || i == 4 ? StyleFactory.SOFT_YELLOW : Color.WHITE, alignment);
            if (i == 1) {
                if (label instanceof Label) ((Label) label).setWrap(true);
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
