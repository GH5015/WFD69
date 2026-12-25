package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.ScoutTarget;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.utils.PlayerReportDialog;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Central de busca, acompanhamento e relatórios da classe do Draft. */
public class DraftScoutingScreen implements Screen {
    private static final float OBSERVATIONS_HEIGHT = 134f;
    private static final float DETAILS_WIDTH = 540f;

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final DraftScoutManager scoutManager;
    private final List<Player> draftClass;

    private String activeTab = "TODOS";
    private String searchQuery = "";
    private String positionFilter = "TODAS";
    private String countryFilter = "TODOS";
    private String ageFilter = "TODAS";
    private String potentialFilter = "QUALQUER";
    /** Classe na ordem do ranking inicial, que dá o número de cada prospecto. */
    private final java.util.Map<Player, Integer> board = new java.util.IdentityHashMap<>();
    private final TableSort<Player> sort = new TableSort<Player>()
        .column("#", Comparator.comparingInt((Player player) -> board.get(player)))
        .column("★", Comparator.comparing((Player player) -> scoutManagerFavorite(player)))
        .column("NOME", Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
        .column("IDADE", Comparator.comparingInt(Player::getAge))
        .column("POS", TableSort.POSITION)
        .column("PAÍS", Comparator.comparing(this::safeCountry))
        .column("OVR EST.", Comparator.comparingDouble(this::shownOverall))
        .column("POT. EST.", Comparator.comparingDouble(this::shownPotential))
        .column("RELATÓRIO", Comparator.comparingDouble(this::knowledgeOf))
        .column("STATUS", Comparator.comparingInt(this::statusOrder))
        .startWith("#", true);
    private boolean moreFilters;
    private Player selectedPlayer;

    public DraftScoutingScreen(Main game, Club club, DraftScoutManager scoutManager) {
        this.game = game;
        this.club = club;
        this.scoutManager = scoutManager;
        this.draftClass = game.draftClass != null ? game.draftClass : Collections.<Player>emptyList();
        this.stage = new Stage(new ResponsiveViewport());
    }

    public DraftScoutingScreen(Main game, Club club, DraftScoutManager scoutManager, Player selectedPlayer) {
        this(game, club, scoutManager);
        this.selectedPlayer = selectedPlayer;
        if (selectedPlayer != null) this.searchQuery = selectedPlayer.getName();
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        if (scoutManager != null) scoutManager.syncWith(club);
        refreshUI();
    }

    /** Ordem da projeção inicial da classe: é ela que numera os prospectos. */
    static List<Player> ranking(List<Player> draftClass) {
        List<Player> result = new ArrayList<>(draftClass == null ? Collections.<Player>emptyList() : draftClass);
        result.sort(Comparator.comparingInt(Player::getPotential).reversed()
            .thenComparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        List<Player> visiblePlayers = filteredPlayers();
        normalizeSelection(visiblePlayers);
        stage.clear();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        Image background = new Image(game.background);
        background.setFillParent(true);
        root.add(background);

        Table page = ScreenUI.createPage(true);
        page.add(createHeader()).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(8f).row();
        page.add(createObservations()).growX().height(OBSERVATIONS_HEIGHT).padBottom(8f).row();
        page.add(createSearchAndFilters()).growX().height(moreFilters ? 136f : 76f).padBottom(8f).row();

        Table workspace = new Table();
        workspace.top();
        workspace.add(createProspectList(visiblePlayers)).grow().minWidth(0f).padRight(9f);
        workspace.add(createProspectDetails()).width(DETAILS_WIDTH).growY().minHeight(0f);
        page.add(workspace).grow().minHeight(0f).row();
        root.add(page);

        NavigationDrawer.attach(stage, game, club, "SCOUTING");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createHeader() {
        int classKnowledge = scoutManager == null ? 0
            : scoutManager.getOverallClassKnowledge(draftClass.size());
        return ScreenUI.createHeader(game.skin,
            "PROSPECÇÃO DO DRAFT",
            "CLASSE DE " + game.draftClassYear + "  •  " + (SeasonCalendar.isDraftOpen(game.league) ? "DRAFT ABERTO" : "DRAFT EM DEZEMBRO")
                + "  •  " + classKnowledge + "% DA CLASSE CONHECIDA");
    }

    // =========================================================
    // OBSERVAÇÕES EM ANDAMENTO
    // =========================================================

    /** Quem está sendo observado agora, quanto falta e as vagas paradas. */
    private Table createObservations() {
        boolean idle = scoutManager != null && scoutManager.isIdle(game.league, draftClass);
        Table strip = ScreenUI.createPanel();
        strip.setName("scouting-observations");
        strip.pad(8f, 14f, 8f, 10f);
        if (idle) strip.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, ScreenUI.WARNING));
        int total = scoutManager == null ? 0 : scoutManager.getMaxScoutedPlayers();
        List<ScoutTarget> watched = scoutManager == null ? Collections.<ScoutTarget>emptyList() : scoutManager.getActiveTargets();

        Table summary = new Table();
        summary.left();
        Label title = new Label(idle ? "⚠ NINGUÉM EM OBSERVAÇÃO" : "EM OBSERVAÇÃO  " + watched.size() + " DE " + total, game.skin, "font-heading");
        title.setName("scouting-observations-title");
        title.setFontScale(ScreenUI.TEXT_VALUE);
        title.setColor(idle ? ScreenUI.WARNING : StyleFactory.SOFT_YELLOW);
        summary.add(title).growX().left().padBottom(3f).row();
        StaffMember scout = club.getStaffMember(StaffRole.SCOUT);
        summary.add(line((scout == null ? "Equipe de prospecção" : scout.getName()) + "  "
            + ScreenUI.formatStars(scoutManager == null ? 0 : scoutManager.getScoutStars()), StyleFactory.CREME_AGED)).growX().minWidth(0f).left().row();
        summary.add(line(scoutManager == null ? "" : "Relatório completo em " + scoutManager.daysUntil(0d, 100d) + " dias",
            ScreenUI.MUTED_TEXT)).growX().minWidth(0f).left().row();
        boolean canFill = scoutManager != null && scoutManager.getFreeSlots() > 0 && hasUnobserved();
        if (canFill) {
            TextButton fill = ScreenUI.createPrimaryButton(game.skin, "OBSERVAR OS MAIS COTADOS");
            fill.setName("scouting-fill");
            fill.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            fill.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    scoutManager.fillFreeSlots(ranking(draftClass));
                    changed();
                }
            });
            summary.add(fill).width(270f).height(34f).left().padTop(6f);
        }
        strip.add(summary).width(290f).growY().padRight(10f);

        for (int slot = 0; slot < total; slot++) {
            strip.add(slot < watched.size() ? createWatchedCard(watched.get(slot)) : createFreeCard())
                .grow().uniformX().minWidth(0f).padLeft(slot == 0 ? 0f : 6f);
        }
        return strip;
    }

    private Table createWatchedCard(final ScoutTarget target) {
        final Player player = target.getPlayer();
        boolean selected = samePlayer(player, selectedPlayer);
        Table card = new Table();
        card.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, selected ? StyleFactory.GOLD : StyleFactory.BORDER_SOFT));
        card.pad(8f, 10f, 8f, 10f);
        Label name = line(surname(player), Color.WHITE);
        name.setFontScale(ScreenUI.TEXT_BODY);
        card.add(name).colspan(2).growX().minWidth(0f).left().row();
        card.add(line(player.getPosition(), StyleFactory.CREME_AGED)).left();
        card.add(line(String.format(Locale.US, "%.0f%%", target.getKnowledgePercentage()), StyleFactory.SOFT_YELLOW)).right().expandX().row();
        card.add(MatchBar.progress(StyleFactory.GOLD, target.getKnowledgePercentage())).colspan(2).growX().minWidth(0f).height(7f).padTop(7f).padBottom(7f).row();
        card.add(line(days(scoutManager.daysUntil(target.getKnowledgePercentage(), 100d)), ScreenUI.MUTED_TEXT)).colspan(2).left();
        card.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { reveal(player); }
        });
        return card;
    }

    private Table createFreeCard() {
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.BORDER_SUBTLE));
        card.pad(8f, 6f, 8f, 6f);
        Label title = line("LIVRE", ScreenUI.MUTED_TEXT);
        title.setAlignment(Align.center);
        card.add(title).growX().minWidth(0f);
        return card;
    }

    /** Mostra o jogador na ficha, limpando filtros que o esconderiam da lista. */
    private void reveal(Player player) {
        selectedPlayer = player;
        if (!filteredPlayers().contains(player)) clearFilters();
        else refreshUI();
    }

    private void observe(Player player) {
        if (scoutManager != null && scoutManager.addTarget(player)) changed();
    }

    private void changed() {
        game.requestAutosave();
        refreshUI();
    }

    private boolean hasUnobserved() {
        for (Player player : draftClass) if (!scoutManager.containsPlayer(player)) return true;
        return false;
    }

    private Label line(String text, Color color) {
        Label label = ScreenUI.createBoldValue(game.skin, text, color, Align.left);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.setEllipsis(true);
        return label;
    }

    private static String surname(Player player) {
        String name = player.getName().trim();
        return name.length() <= 14 ? name : name.substring(name.lastIndexOf(' ') + 1);
    }

    private static String days(int days) { return days <= 1 ? "Falta 1 dia" : "Faltam " + days + " dias"; }

    /** Uma linha com o que se usa sempre; país, idade e potencial só aparecem quando pedidos. */
    private Table createSearchAndFilters() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(8f, 10f, 8f, 10f);

        Table line = new Table();
        TextField search = new TextField(searchQuery, game.skin);
        search.setMessageText("Buscar jogador, país ou posição...");
        search.setTextFieldListener((field, character) -> {
            if (character == '\r' || character == '\n') applySearch(field.getText());
        });
        Table searchBox = new Table();
        Label searchLabel = ScreenUI.createSubtitle(game.skin, "BUSCA");
        searchLabel.setFontScale(ScreenUI.TEXT_BODY);
        searchBox.add(searchLabel).colspan(2).left().row();
        searchBox.add(search).growX().minWidth(0f).height(34f).padTop(2f).padRight(4f);
        searchBox.add(filterButton("BUSCAR", () -> applySearch(search.getText()))).width(100f).height(34f).padTop(2f);
        line.add(searchBox).growX().minWidth(0f).height(56f).padRight(10f);
        line.add(filterSelect("MOSTRAR", activeTab,
            new String[]{"TODOS", "NÃO OBSERVADOS", "EM OBSERVAÇÃO", "RELATÓRIOS PRONTOS", "ALTA PRIORIDADE", "MAIOR POTENCIAL"},
            value -> activeTab = value)).width(240f).height(56f).padRight(8f);
        line.add(filterSelect("POSIÇÃO", positionFilter,
            new String[]{"TODAS", "GK", "DEF", "MID", "ATA"}, value -> positionFilter = value))
            .width(130f).height(56f).padRight(8f);
        if (moreFilters || hasActiveFilters()) {
            line.add(filterButton("LIMPAR", this::clearFilters)).width(100f).height(34f).bottom().padRight(8f);
        }
        if (!moreFilters) {
            line.add(filterButton("MAIS FILTROS", () -> { moreFilters = true; refreshUI(); }))
                .width(150f).height(34f).bottom().padRight(8f);
        }
        line.add(filterButton("ORDEM DO DRAFT", () -> game.setScreen(new DraftBoardScreen(game, club, scoutManager))))
            .width(185f).height(34f).bottom();
        panel.add(line).growX().height(56f).row();

        if (moreFilters) {
            Table extra = new Table();
            extra.add(filterSelect("PAÍS", countryFilter, countryOptions(), value -> countryFilter = value))
                .width(230f).height(56f).padRight(8f);
            extra.add(filterSelect("IDADE", ageFilter,
                new String[]{"TODAS", "ATÉ 17", "18 - 19", "20 - 21", "22+"}, value -> ageFilter = value))
                .width(150f).height(56f).padRight(8f);
            extra.add(filterSelect("POTENCIAL", potentialFilter,
                new String[]{"QUALQUER", "ELITE 90+", "ALTO 85-89", "MÉDIO 80-84", "PROJETO <80"}, value -> potentialFilter = value))
                .width(185f).height(56f);
            extra.add().expandX();
            panel.add(extra).growX().height(56f).padTop(4f);
        }
        return panel;
    }

    private void applySearch(String text) {
        searchQuery = text.trim();
        refreshUI();
    }

    private boolean hasActiveFilters() {
        return !searchQuery.isEmpty() || !"TODOS".equals(activeTab) || !"TODAS".equals(positionFilter)
            || !"TODOS".equals(countryFilter) || !"TODAS".equals(ageFilter) || !"QUALQUER".equals(potentialFilter);
    }

    private void clearFilters() {
        searchQuery = "";
        activeTab = "TODOS";
        positionFilter = "TODAS";
        countryFilter = "TODOS";
        ageFilter = "TODAS";
        potentialFilter = "QUALQUER";
        moreFilters = false;
        refreshUI();
    }

    private TextButton filterButton(String text, Runnable action) {
        TextButton button = ScreenUI.createSecondaryButton(game.skin, text);
        button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        return button;
    }

    private Table filterSelect(String title, String selected, String[] options, SelectionHandler handler) {
        Table box = new Table();
        Label label = ScreenUI.createSubtitle(game.skin, title);
        label.setFontScale(ScreenUI.TEXT_BODY);
        box.add(label).left().row();
        SelectBox<String> select = ScreenUI.createSelectBox(game.skin);
        select.setItems(options);
        select.setSelected(selected);
        select.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                handler.select(select.getSelected());
                refreshUI();
            }
        });
        box.add(select).growX().minWidth(0).height(34f).padTop(2f);
        return box;
    }


    private Table createProspectList(List<Player> players) {
        Table panel = ScreenUI.createTablePanel();
        panel.pad(7f);
        panel.top();
        Table table = new Table();
        table.top();
        table.add(createTableHeader()).growX().height(38f).row();
        for (int index = 0; index < players.size(); index++) {
            table.add(createPlayerRow(players.get(index), index)).growX().height(45f).row();
        }
        if (players.isEmpty()) {
            Table empty = ScreenUI.createSubtlePanel();
            empty.add(ScreenUI.createSubtitle(game.skin, "Nenhum prospecto corresponde aos filtros atuais."));
            table.add(empty).growX().height(70f).padTop(8f).row();
        }

        ScreenUI.alignColumns(table, 2);
        ScrollPane scroll = new ScrollPane(table, game.skin);
        scroll.setName("draft-scouting-results-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f).row();
        stage.setScrollFocus(scroll);
        return panel;
    }

    private Table createTableHeader() {
        Table row = ScreenUI.createTableHeaderRow();
        row.defaults().padLeft(4f).padRight(4f);
        addHeader(row, "★", 30f, Align.center);
        addHeader(row, "#", 40f, Align.center);
        addHeader(row, "NOME", 180f, Align.left);
        addHeader(row, "IDADE", 55f, Align.center);
        addHeader(row, "POS", 60f, Align.center);
        addHeader(row, "PAÍS", 62f, Align.center);
        addHeader(row, "OVR EST.", 104f, Align.center);
        addHeader(row, "POT. EST.", 76f, Align.center);
        addHeader(row, "RELATÓRIO", 130f, Align.center);
        addHeader(row, "STATUS", 142f, Align.center);
        return row;
    }

    private Table createPlayerRow(final Player player, int index) {
        Table row = ScreenUI.createRow(index);
        row.defaults().padLeft(4f).padRight(4f);
        if (player == selectedPlayer) {
            row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.GOLD));
        }
        final ScoutTarget target = targetFor(player);
        boolean favorite = scoutManager != null && scoutManager.isFavorite(player);
        Label star = value(favorite ? "★" : "☆", favorite ? StyleFactory.GOLD : ScreenUI.MUTED_TEXT);
        star.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        star.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                event.stop();
                if (scoutManager != null) { scoutManager.toggleFavorite(player); changed(); }
            }
        });
        row.add(star).width(30f).growY();
        row.add(value(String.valueOf(board.get(player)), StyleFactory.CREME_AGED)).width(40f);
        Label name = ScreenUI.createBoldValue(game.skin, player.getName(), Color.WHITE, Align.left);
        name.setFontScale(ScreenUI.TEXT_BODY);
        name.setEllipsis(true);
        row.add(PlayerPortrait.beside(player, 32f, name)).left().width(180f).padLeft(6f);
        row.add(value(String.valueOf(player.getAge()), Color.WHITE)).width(55f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(60f).height(24f);
        row.add(ScreenUI.createBadge(game.skin, countryCode(player.getNationality()), StyleFactory.TRACK))
            .width(62f).height(24f);
        String overall = target == null ? "?" : target.getDisplayOverall();
        String potential = target == null ? "?" : target.getDisplayPotential();
        row.add(value(overall, gradeColor(overall))).width(104f);
        row.add(value(potential, gradeColor(potential))).width(76f);

        Table report = new Table();
        double knowledge = target == null ? 0d : target.getKnowledgePercentage();
        if (target != null) {
            report.add(MatchBar.progress(target.isFullyScouted() ? ScreenUI.SUCCESS : StyleFactory.GOLD, knowledge)).growX().minWidth(0f).height(7f).padRight(8f);
            report.add(value(String.format(Locale.US, "%.0f%%", knowledge), StyleFactory.CREME_AGED)).width(44f);
        } else {
            report.add(value("—", ScreenUI.MUTED_TEXT));
        }
        row.add(report).width(130f);
        if (target == null && scoutManager != null && !scoutManager.isFull()) {
            TextButton watch = ScreenUI.createSecondaryButton(game.skin, "OBSERVAR");
            watch.setName("observe-" + board.get(player));
            watch.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            watch.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    event.stop();
                    selectedPlayer = player;
                    observe(player);
                }
            });
            row.add(watch).width(142f).height(31f);
        } else {
            row.add(value(targetStatus(target), statusColor(target))).width(142f);
        }
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selectedPlayer = player;
                refreshUI();
            }
        });
        return row;
    }

    private Table createProspectDetails() {
        Table panel = ScreenUI.createPanel();
        panel.setName("selected-scout-prospect-panel");
        panel.top();
        panel.pad(9f);
        if (selectedPlayer == null) {
            panel.add(ScreenUI.createSectionTitle(game.skin, "JOGADOR SELECIONADO")).growX().left().row();
            panel.add(ScreenUI.createSubtitle(game.skin, "Selecione um prospecto na lista para ver o relatório."))
                .grow().center();
            return panel;
        }

        ScoutTarget target = targetFor(selectedPlayer);
        panel.add(createIdentity(target)).growX().minWidth(0).height(140f).padBottom(6f).row();
        if (target == null) {
            panel.add(createUnobservedCard()).grow().minHeight(0f).padBottom(6f).row();
            panel.add(createFitCard()).growX().height(124f).padBottom(6f).row();
            panel.add(createDetailActions(null)).growX().height(47f);
            return panel;
        }
        Table analysis = new Table();
        analysis.add(createAttributes(target)).grow().uniformX().padRight(6f);
        analysis.add(createPositionAndStyle(target)).grow().uniformX();
        panel.add(analysis).growX().minWidth(0).height(198f).padBottom(6f).row();
        panel.add(createScoutReport(target)).grow().minHeight(0f).padBottom(6f).row();
        // Com os filtros abertos falta altura: o relatório tem preferência.
        if (!moreFilters) panel.add(createFitCard()).growX().height(112f).padBottom(6f).row();
        panel.add(createDetailActions(target)).growX().height(47f);
        return panel;
    }

    private Table createIdentity(ScoutTarget target) {
        Table identity = ScreenUI.createSubtlePanel();
        identity.pad(9f);
        Table main = new Table();
        main.add(new PlayerPortrait(selectedPlayer)).size(84f).padRight(10f);
        main.add(ScreenUI.createBadge(game.skin, countryCode(selectedPlayer.getNationality()), StyleFactory.TRACK))
            .width(52f).height(28f).padRight(7f);
        Table nameBlock = new Table();
        Label name = new Label(ScreenUI.shorten(selectedPlayer.getName(), 25), game.skin, "font-bold");
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setEllipsis(true);
        name.setColor(StyleFactory.GOLD);
        nameBlock.add(name).growX().minWidth(0).left().row();
        Label role = ScreenUI.createSubtitle(game.skin, positionName(selectedPlayer.getPosition()));
        role.setFontScale(ScreenUI.TEXT_BODY);
        nameBlock.add(role).left();
        main.add(nameBlock).left().growX().minWidth(0);
        main.add(ScreenUI.createBadge(game.skin, prospectTier(selectedPlayer, target),
            target != null && target.getKnowledgePercentage() >= 30 && selectedPlayer.getPotential() >= 90
                ? StyleFactory.GOLD : ScreenUI.SUCCESS)).height(31f);
        identity.add(main).growX().padBottom(7f).row();

        Table details = new Table();
        Label bio = ScreenUI.createSubtitle(game.skin,
            selectedPlayer.getAge() + " anos  •  " + safeCountry(selectedPlayer) + "  •  "
                + String.format(Locale.US, "%.2f m", selectedPlayer.getHeight()));
        bio.setFontScale(ScreenUI.TEXT_BODY);
        bio.setWrap(true);
        details.add(bio).left().growX().minWidth(0);
        String overall = target == null ? "?" : target.getDisplayOverall();
        String potential = target == null ? "?" : target.getDisplayPotential();
        details.add(ScreenUI.createStatusBox(game.skin, "OVR EST.", overall, gradeColor(overall)))
            .width(140f).height(51f).padRight(5f);
        details.add(ScreenUI.createStatusBox(game.skin, "POTENCIAL", potential, gradeColor(potential)))
            .width(105f).height(51f);
        identity.add(details).growX();
        return identity;
    }

    /** Sem observação não há números a mostrar: a ficha diz quando cada um chegaria. */
    private Table createUnobservedCard() {
        Table card = ScreenUI.createSubtlePanel();
        card.pad(14f, 20f, 14f, 20f);
        boolean full = scoutManager == null || scoutManager.isFull();
        card.add(sectionTitle("SE A OBSERVAÇÃO COMEÇAR HOJE")).growX().left().padBottom(10f).row();
        addForecast(card, "Overall e atributos aproximados", 20d);
        addForecast(card, "Potencial aproximado", 30d);
        addForecast(card, "Potencial confiável", 70d);
        addForecast(card, "Relatório completo", 100d);
        Label slots = ScreenUI.createBoldValue(game.skin,
            full ? "Todas as observações estão em uso. Libere uma para acompanhar este prospecto."
                : "Há observação livre para este prospecto.",
            full ? ScreenUI.WARNING : ScreenUI.SUCCESS, Align.left);
        slots.setFontScale(ScreenUI.TEXT_BODY);
        slots.setWrap(true);
        card.add(slots).growX().padTop(10f).row();
        card.add().expandY();
        return card;
    }

    private void addForecast(Table card, String title, double knowledge) {
        int days = scoutManager == null ? 0 : scoutManager.daysUntil(0d, knowledge);
        java.util.Calendar date = java.util.Calendar.getInstance();
        if (game.league.getCurrentDate() != null) date.setTime(game.league.getCurrentDate());
        date.add(java.util.Calendar.DAY_OF_MONTH, days);
        boolean beforeDraft = date.get(java.util.Calendar.YEAR) == game.draftClassYear - 1
            && (date.get(java.util.Calendar.MONTH) < java.util.Calendar.DECEMBER || date.get(java.util.Calendar.DAY_OF_MONTH) <= 20);
        Table row = new Table();
        Label name = ScreenUI.createSubtitle(game.skin, title);
        name.setFontScale(ScreenUI.TEXT_BODY);
        row.add(name).left().expandX();
        Label when = ScreenUI.createBoldValue(game.skin, new java.text.SimpleDateFormat("dd/MM").format(date.getTime())
            + (beforeDraft ? "" : "  •  após o Draft"), beforeDraft ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING, Align.right);
        when.setFontScale(ScreenUI.TEXT_BODY);
        row.add(when).right();
        card.add(row).growX().padBottom(8f).row();
    }

    /** O que já existe no elenco para a mesma função: ajuda a decidir quem observar. */
    private Table createFitCard() {
        Table card = ScreenUI.createSubtlePanel();
        card.pad(10f, 14f, 10f, 14f);
        card.top();
        String group = positionName(selectedPlayer.getPosition());
        int same = 0, count = 0, best = 0, ages = 0;
        for (Player player : club.getSquad()) {
            if (player.getPosition().equals(selectedPlayer.getPosition())) same++;
            if (!positionName(player.getPosition()).equals(group)) continue;
            count++;
            ages += player.getAge();
            best = Math.max(best, player.getOverall());
        }
        card.add(sectionTitle("NO SEU ELENCO")).growX().left().padBottom(8f).row();
        Table boxes = new Table();
        boxes.add(ScreenUI.createStatusBox(game.skin, "NA POSIÇÃO " + selectedPlayer.getPosition(), String.valueOf(same),
            same == 0 ? ScreenUI.DANGER : same == 1 ? ScreenUI.WARNING : ScreenUI.SUCCESS)).growX().uniformX().padRight(6f);
        boxes.add(ScreenUI.createStatusBox(game.skin, "MELHOR DO SETOR", count == 0 ? "—" : String.valueOf(best), StyleFactory.SOFT_YELLOW)).growX().uniformX().padRight(6f);
        boxes.add(ScreenUI.createStatusBox(game.skin, "IDADE MÉDIA", count == 0 ? "—" : String.format(Locale.US, "%.1f", ages / (float) count), StyleFactory.CREME_AGED)).growX().uniformX();
        card.add(boxes).growX().height(56f);
        return card;
    }

    private Table createAttributes(ScoutTarget target) {
        Table card = ScreenUI.createSubtlePanel();
        card.top();
        card.add(sectionTitle("ATRIBUTOS (ESTIMATIVA)")).colspan(2).growX().left().padBottom(7f).row();
        addAttribute(card, "Ataque", target, selectedPlayer.getAttackStat());
        addAttribute(card, "Passe", target, selectedPlayer.getPassStat());
        addAttribute(card, "Defesa", target, selectedPlayer.getDefenseStat());
        addAttribute(card, "Físico", target, selectedPlayer.getPhysicalStat());
        addAttribute(card, "Drible", target, selectedPlayer.getDribbleStat());
        if ("GK".equals(selectedPlayer.getPosition())) addAttribute(card, "Goleiro", target, selectedPlayer.getTechnicalAttributes().getGoleiro());
        return card;
    }

    private void addAttribute(Table table, String label, ScoutTarget target, int realValue) {
        Label name = ScreenUI.createSubtitle(game.skin, label);
        name.setFontScale(ScreenUI.TEXT_BODY);
        String estimate = target == null ? "?" : target.getAttributeDisplay(realValue);
        Label value = ScreenUI.createBoldValue(game.skin, estimate, gradeColor(estimate), Align.right);
        value.setFontScale(ScreenUI.TEXT_BODY);
        table.add(name).left().expandX().padBottom(6f);
        table.add(value).right().padBottom(6f).row();
    }

    private Table createPositionAndStyle(ScoutTarget target) {
        Table card = ScreenUI.createSubtlePanel();
        card.top();
        card.add(sectionTitle("POSIÇÃO E ESTILO")).growX().left().padBottom(8f).row();
        addStyleLine(card, "FUNÇÃO", positionName(selectedPlayer.getPosition()));
        addStyleLine(card, "PERFIL", target == null || target.getKnowledgePercentage() < 30 ? "A observar" : playStyle(selectedPlayer));
        if (scoutManager != null && target != null && !target.isFullyScouted()) {
            addStyleLine(card, "RELATÓRIO COMPLETO", days(scoutManager.daysUntil(target.getKnowledgePercentage(), 100d)));
        } else {
            addStyleLine(card, "RELATÓRIO", targetStatus(target));
        }
        return card;
    }

    private void addStyleLine(Table table, String title, String value) {
        Label heading = ScreenUI.createSubtitle(game.skin, title);
        heading.setFontScale(ScreenUI.TEXT_BODY);
        heading.setColor(ScreenUI.MUTED_TEXT);
        Label detail = ScreenUI.createBoldValue(game.skin, value, Color.WHITE, Align.left);
        detail.setFontScale(ScreenUI.TEXT_BODY);
        table.add(heading).left().padTop(7f).row();
        detail.setEllipsis(true);
        table.add(detail).growX().minWidth(0).left().padTop(1f).row();
    }

    private Table createScoutReport(ScoutTarget target) {
        Table report = ScreenUI.createSubtlePanel();
        report.top();
        report.add(sectionTitle("RELATÓRIO DO SCOUT")).growX().left().padBottom(6f).row();
        StaffMember scout = club.getStaffMember(StaffRole.SCOUT);
        String scoutName = scout == null ? "Equipe de prospecção" : scout.getName();
        Table author = new Table();
        author.add(ScreenUI.createBoldValue(game.skin, scoutName, Color.WHITE, Align.left)).left().padRight(12f);
        int stars = scoutManager == null ? 0 : scoutManager.getScoutStars();
        Label quality = ScreenUI.createBoldValue(game.skin, ScreenUI.formatStars(stars), StyleFactory.GOLD, Align.left);
        quality.setFontScale(ScreenUI.TEXT_BODY);
        author.add(quality).left().expandX();
        author.add(ScreenUI.createBoldValue(game.skin,
            target == null ? "SEM RELATÓRIO" : String.format(Locale.US, "%.0f%%", target.getKnowledgePercentage()),
            target == null ? ScreenUI.MUTED_TEXT : target.isFullyScouted() ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW,
            Align.right)).right();
        report.add(author).growX().padBottom(6f).row();
        if (target != null) {
            report.add(ScreenUI.createBlockProgress(game.skin, target.getKnowledgePercentage(), 18,
                target.isFullyScouted() ? ScreenUI.SUCCESS : StyleFactory.GOLD)).growX().height(11f).padBottom(8f).row();
        }
        Label text = new Label(reportText(target), game.skin);
        text.setWrap(true);
        text.setAlignment(Align.topLeft);
        text.setFontScale(ScreenUI.TEXT_BODY);
        text.setColor(StyleFactory.CREME_AGED);
        report.add(text).grow().top().left();
        return report;
    }

    private Table createDetailActions(ScoutTarget target) {
        Table actions = new Table();
        TextButton favorite = ScreenUI.createSecondaryButton(game.skin,
            scoutManager != null && scoutManager.isFavorite(selectedPlayer) ? "★ ALTA PRIORIDADE" : "☆ ALTA PRIORIDADE");
        TextButton assign = ScreenUI.createPrimaryButton(game.skin,
            target == null ? "OBSERVAR PROSPECTO" : target.isFullyScouted() ? "VER RELATÓRIO COMPLETO" : "VER RELATÓRIO PARCIAL");
        favorite.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        assign.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        favorite.setDisabled(scoutManager == null);
        assign.setDisabled(scoutManager == null || (target == null && scoutManager.isFull()));
        favorite.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (scoutManager != null) { scoutManager.toggleFavorite(selectedPlayer); changed(); }
            }
        });
        assign.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (scoutManager == null) return;
                if (target == null) observe(selectedPlayer);
                else openReport(target);
            }
        });
        actions.add(favorite).growX().uniformX().height(44f).padRight(5f);
        actions.add(assign).growX().uniformX().height(44f);
        return actions;
    }

    private List<Player> filteredPlayers() {
        if (board.isEmpty()) for (Player player : ranking(draftClass)) board.put(player, board.size() + 1);
        List<Player> result = new ArrayList<>();
        for (Player player : ranking(draftClass)) if (matchesFilters(player)) result.add(player);
        sort.sort(result);
        return result;
    }

    private Boolean scoutManagerFavorite(Player player) { return scoutManager != null && scoutManager.isFavorite(player); }

    private double shownOverall(Player player) {
        ScoutTarget target = targetFor(player);
        return target == null ? -1d : TableSort.shownRating(target.getDisplayOverall());
    }

    private double shownPotential(Player player) {
        ScoutTarget target = targetFor(player);
        return target == null ? -1d : TableSort.shownRating(target.getDisplayPotential());
    }

    private int statusOrder(Player player) {
        ScoutTarget target = targetFor(player);
        return target == null ? 0 : target.isFullyScouted() ? 2 : 1;
    }

    private boolean matchesFilters(Player player) {
        ScoutTarget target = targetFor(player);
        if (!matchesTab(player, target) || !matchesPosition(player) || !matchesAge(player) || !matchesPotential(player)) return false;
        if (!"TODOS".equals(countryFilter) && !countryFilter.equals(safeCountry(player))) return false;
        if (!searchQuery.trim().isEmpty()) {
            String query = normalize(searchQuery);
            String haystack = normalize(player.getName() + " " + safeCountry(player) + " " + player.getPosition());
            if (!haystack.contains(query)) return false;
        }
        return true;
    }

    private boolean matchesTab(Player player, ScoutTarget target) {
        if ("NÃO OBSERVADOS".equals(activeTab)) return target == null;
        if ("MAIOR POTENCIAL".equals(activeTab)) {
            return target != null && target.getKnowledgePercentage() >= 30 && player.getPotential() >= 85;
        }
        if ("ALTA PRIORIDADE".equals(activeTab)) return scoutManager != null && scoutManager.isFavorite(player);
        if ("EM OBSERVAÇÃO".equals(activeTab)) return target != null && scoutManager.isActiveTarget(target);
        if ("RELATÓRIOS PRONTOS".equals(activeTab)) return target != null && target.isFullyScouted();
        return true;
    }

    private boolean matchesPosition(Player player) {
        String position = player.getPosition();
        if ("GK".equals(positionFilter)) return "GK".equals(position);
        if ("DEF".equals(positionFilter)) return position.matches("CB|LB|RB|LWB|RWB");
        if ("MID".equals(positionFilter)) return position.matches("CDM|CM|CAM|LM|RM");
        if ("ATA".equals(positionFilter)) return position.matches("ST|CF|LW|RW");
        return true;
    }

    private boolean matchesAge(Player player) {
        if ("ATÉ 17".equals(ageFilter)) return player.getAge() <= 17;
        if ("18 - 19".equals(ageFilter)) return player.getAge() >= 18 && player.getAge() <= 19;
        if ("20 - 21".equals(ageFilter)) return player.getAge() >= 20 && player.getAge() <= 21;
        if ("22+".equals(ageFilter)) return player.getAge() >= 22;
        return true;
    }

    private boolean matchesPotential(Player player) {
        ScoutTarget target = targetFor(player);
        if (!"QUALQUER".equals(potentialFilter)
            && (target == null || target.getKnowledgePercentage() < 30)) return false;
        int potential = player.getPotential();
        if ("ELITE 90+".equals(potentialFilter)) return potential >= 90;
        if ("ALTO 85-89".equals(potentialFilter)) return potential >= 85 && potential <= 89;
        if ("MÉDIO 80-84".equals(potentialFilter)) return potential >= 80 && potential <= 84;
        if ("PROJETO <80".equals(potentialFilter)) return potential < 80;
        return true;
    }

    private void normalizeSelection(List<Player> players) {
        if (selectedPlayer == null || !players.contains(selectedPlayer)) selectedPlayer = players.isEmpty() ? null : players.get(0);
    }

    private ScoutTarget targetFor(Player player) {
        return scoutManager == null ? null : scoutManager.findTarget(player);
    }

    private boolean samePlayer(Player first, Player second) {
        if (first == null || second == null) return false;
        if (first.getId() != null && second.getId() != null) return first.getId().equals(second.getId());
        return first == second;
    }

    private void openReport(ScoutTarget target) {
        new PlayerReportDialog(game.skin, target, scoutManager, this::refreshUI).show(stage);
    }

    private String[] countryOptions() {
        Set<String> countries = new LinkedHashSet<>();
        List<String> sorted = new ArrayList<>();
        for (Player player : draftClass) sorted.add(safeCountry(player));
        Collections.sort(sorted, String.CASE_INSENSITIVE_ORDER);
        countries.add("TODOS");
        countries.addAll(sorted);
        return countries.toArray(new String[countries.size()]);
    }

    private double knowledgeOf(Player player) {
        ScoutTarget target = targetFor(player);
        return target == null ? 0d : target.getKnowledgePercentage();
    }

    private String safeCountry(Player player) {
        return player.getNationality() == null || player.getNationality().trim().isEmpty() ? "N/D" : player.getNationality();
    }
    private String countryCode(String country) {
        String clean = normalize(country).replaceAll("[^a-z]", "").toUpperCase(Locale.ROOT);
        return clean.isEmpty() ? "---" : clean.substring(0, Math.min(3, clean.length()));
    }
    private String normalize(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private String targetStatus(ScoutTarget target) {
        if (target == null) return "NÃO OBSERVADO";
        return target.isFullyScouted() ? "RELATÓRIO PRONTO" : "OBSERVANDO";
    }
    private Color statusColor(ScoutTarget target) {
        if (target == null) return ScreenUI.MUTED_TEXT;
        return target.isFullyScouted() ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW;
    }
    private String prospectTier(Player player, ScoutTarget target) {
        if (target == null || target.getKnowledgePercentage() < 30) return "PROSPECTO";
        if (player.getPotential() >= 90) return "PROSPECTO ELITE";
        if (player.getPotential() >= 85) return "POTENCIAL ALTO";
        return "PROSPECTO";
    }
    private String positionName(String position) {
        if ("GK".equals(position)) return "GOLEIRO";
        if (position.matches("CB|LB|RB|LWB|RWB")) return "DEFENSOR";
        if (position.matches("CDM|CM|CAM|LM|RM")) return "MEIO-CAMPISTA";
        return "ATACANTE";
    }
    private String playStyle(Player player) {
        int best = Math.max(player.getAttackStat(), Math.max(player.getPassStat(),
            Math.max(player.getDefenseStat(), Math.max(player.getPhysicalStat(), player.getDribbleStat()))));
        if (best == player.getDribbleStat()) return "Condução e criatividade";
        if (best == player.getPassStat()) return "Organização e passe";
        if (best == player.getDefenseStat()) return "Marcação e leitura";
        if (best == player.getPhysicalStat()) return "Intensidade física";
        return "Finalização e presença de área";
    }
    private String reportText(ScoutTarget target) {
        if (target == null) return "Este atleta ainda não foi observado. Comece a observação para revelar gradualmente overall, potencial e atributos.";
        double knowledge = target.getKnowledgePercentage();
        if (knowledge < 25) return "A observação está apenas começando. Ainda não existem dados suficientes para uma projeção segura.";
        if (knowledge < 60) return "O scout já identificou características iniciais, mas as estimativas ainda possuem margem considerável de erro.";
        if (knowledge < 100) return "O perfil do atleta está bem definido. Mais alguns dias de observação aumentarão a confiança do relatório.";
        if (selectedPlayer.getPotential() >= 90) return "Relatório completo: prospecto de elite, com teto para se tornar peça central de uma franquia.";
        if (selectedPlayer.getPotential() >= 84) return "Relatório completo: bom potencial para assumir papel importante em uma equipe competitiva.";
        return "Relatório completo: jogador projetado para rotação e funções específicas dentro do elenco.";
    }
    private Label sectionTitle(String text) {
        Label title = ScreenUI.createSectionTitle(game.skin, text);
        title.setFontScale(ScreenUI.TEXT_BODY);
        return title;
    }
    private Label value(String text, Color color) {
        Label label = ScreenUI.createBoldValue(game.skin, text, color, Align.center);
        label.setFontScale(ScreenUI.TEXT_BODY);
        return label;
    }
    private Color gradeColor(String grade) {
        if (grade == null || grade.isEmpty() || "?".equals(grade)) return ScreenUI.MUTED_TEXT;
        char first = grade.charAt(0);
        if (first == 'A') return ScreenUI.SUCCESS;
        if (first == 'B') return StyleFactory.SOFT_YELLOW;
        if (first == 'C') return Color.ORANGE;
        if (first == 'D' || first == 'F') return ScreenUI.DANGER;
        return StyleFactory.CREME_AGED;
    }
    private void addHeader(Table table, String text, float width, int align) {
        table.add(sort.header(game.skin, text, align, () -> {
            refreshUI();
        })).width(width);
    }

    private interface SelectionHandler { void select(String value); }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() { stage.dispose(); }
}
