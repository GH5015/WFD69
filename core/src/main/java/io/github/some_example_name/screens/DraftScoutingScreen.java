package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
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
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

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
    private static final int PLAYERS_PER_PAGE = 12;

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
    private String sortField = "POTENCIAL";
    private boolean onlyUnobserved;
    private int currentPage;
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
        refreshUI();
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
        page.add(createSearchAndFilters()).growX().height(180f).padBottom(8f).row();

        Table workspace = new Table();
        workspace.top();
        workspace.add(createProspectList(visiblePlayers)).grow().minWidth(0f).padRight(9f);
        workspace.add(createProspectDetails()).width(570f).growY().minHeight(0f);
        page.add(workspace).grow().minHeight(0f).row();
        root.add(page);

        if ("OFFSEASON".equals(game.league.getCurrentStage())) attachOffseasonBack(root);
        else NavigationDrawer.attach(stage, game, club, "SCOUTING", true);
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createHeader() {
        int classKnowledge = scoutManager == null ? 0
            : scoutManager.getOverallClassKnowledge(draftClass.size());
        return ScreenUI.createHeader(game.skin,
            "DRAFT SCOUTING",
            "CLASSE DE " + game.draftClassYear + "  •  " + (SeasonCalendar.isDraftOpen(game.league) ? "DRAFT ABERTO" : "SCOUTING ABERTO  •  DRAFT EM DEZEMBRO")
                + "  •  CONHECIMENTO " + classKnowledge + "%");
    }

    private Table createSearchAndFilters() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.pad(8f, 10f, 8f, 10f);

        Table tabs = new Table();
        String[] tabNames = {"TODOS", "PROSPECTOS", "ALTA PRIORIDADE", "SEGUINDO", "MEUS RELATÓRIOS"};
        for (String tab : tabNames) tabs.add(createTab(tab)).height(32f).padRight(5f);
        tabs.add().expandX();
        TextButton draftBoard = ScreenUI.createSecondaryButton(game.skin, "PROJEÇÃO DO DRAFT");
        draftBoard.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        draftBoard.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new DraftBoardScreen(game, club, scoutManager));
            }
        });
        tabs.add(draftBoard).width(175f).height(32f);
        panel.add(tabs).growX().padBottom(7f).row();

        Table controls = new Table();
        Table searchControls = new Table();
        TextField search = new TextField(searchQuery, game.skin);
        search.setMessageText("Buscar jogador, país ou posição...");
        search.setTextFieldListener((field, character) -> {
            if (character == '\r' || character == '\n') {
                searchQuery = field.getText().trim();
                currentPage = 0;
                refreshUI();
            }
        });
        searchControls.add(search).growX().height(42f).padRight(4f);
        TextButton searchButton = ScreenUI.createPrimaryButton(game.skin, "BUSCAR");
        searchButton.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        searchButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                searchQuery = search.getText().trim();
                currentPage = 0;
                refreshUI();
            }
        });
        searchControls.add(searchButton).width(98f).height(42f).padRight(4f);
        TextButton clearButton = ScreenUI.createSecondaryButton(game.skin, "LIMPAR");
        clearButton.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        clearButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                searchQuery = "";
                currentPage = 0;
                refreshUI();
            }
        });
        searchControls.add(clearButton).width(98f).height(42f);
        panel.add(searchControls).growX().minWidth(0).height(42f).padBottom(6f).row();
        controls.add(filterSelect("POSIÇÃO", positionFilter,
            new String[]{"TODAS", "GK", "DEF", "MID", "ATA"}, value -> positionFilter = value))
            .width(128f).height(54f).padRight(6f);
        controls.add(filterSelect("PAÍS", countryFilter, countryOptions(), value -> countryFilter = value))
            .width(145f).height(54f).padRight(6f);
        controls.add(filterSelect("IDADE", ageFilter,
            new String[]{"TODAS", "ATÉ 17", "18 - 19", "20 - 21", "22+"}, value -> ageFilter = value))
            .width(130f).height(54f).padRight(6f);
        controls.add(filterSelect("POTENCIAL", potentialFilter,
            new String[]{"QUALQUER", "ELITE 90+", "ALTO 85-89", "MÉDIO 80-84", "PROJETO <80"}, value -> potentialFilter = value))
            .width(145f).height(54f).padRight(7f);

        CheckBox unobserved = new CheckBox(" APENAS NÃO OBSERVADOS", game.skin);
        unobserved.setChecked(onlyUnobserved);
        unobserved.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        unobserved.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                onlyUnobserved = unobserved.isChecked();
                currentPage = 0;
                refreshUI();
            }
        });
        controls.add(unobserved).width(280f).left().padRight(7f);
        controls.add(createScoutTeam()).growX().height(54f).padRight(6f);

        TextButton assign = ScreenUI.createPrimaryButton(game.skin, "ATRIBUIR SCOUT");
        assign.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        assign.setDisabled(scoutManager == null || scoutManager.isFull());
        assign.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (scoutManager == null || scoutManager.isFull()) return;
                new DraftSelectionDialog(game.skin, stage, scoutManager, draftClass,
                    DraftScoutingScreen.this::refreshUI).show(stage);
            }
        });
        controls.add(assign).width(155f).height(42f);
        panel.add(controls).growX();
        return panel;
    }

    private TextButton createTab(String tab) {
        TextButton button = ScreenUI.createInteractiveButton(tab, game.skin, "toggle");
        button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        boolean selected = tab.equals(activeTab);
        button.setChecked(selected);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                activeTab = tab;
                currentPage = 0;
                refreshUI();
            }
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
                currentPage = 0;
                refreshUI();
            }
        });
        box.add(select).growX().minWidth(0).height(34f).padTop(2f);
        return box;
    }

    private Table createScoutTeam() {
        int occupied = scoutManager == null ? 0 : scoutManager.getActiveTargets().size();
        int maximum = scoutManager == null ? 0 : scoutManager.getMaxScoutedPlayers();
        return ScreenUI.createStatusBox(game.skin, "EQUIPE DE SCOUTS", occupied + "/" + maximum,
            occupied >= maximum && maximum > 0 ? ScreenUI.WARNING : ScreenUI.SUCCESS);
    }

    private Table createProspectList(List<Player> players) {
        Table panel = ScreenUI.createTablePanel();
        panel.pad(7f);
        panel.top();
        Table table = new Table();
        table.top();
        table.add(createTableHeader()).growX().height(38f).row();

        int pageCount = pageCount(players.size());
        currentPage = Math.max(0, Math.min(currentPage, pageCount - 1));
        int first = currentPage * PLAYERS_PER_PAGE;
        int last = Math.min(players.size(), first + PLAYERS_PER_PAGE);
        for (int index = first; index < last; index++) {
            table.add(createPlayerRow(players.get(index), index)).growX().height(47f).row();
        }
        if (players.isEmpty()) {
            Table empty = ScreenUI.createSubtlePanel();
            empty.add(ScreenUI.createSubtitle(game.skin, "Nenhum prospecto corresponde aos filtros atuais."));
            table.add(empty).growX().height(70f).padTop(8f).row();
        }

        ScreenUI.alignColumns(table, 1);
        ScrollPane scroll = new ScrollPane(table, game.skin);
        scroll.setName("draft-scouting-results-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f).row();
        panel.add(createListFooter(players.size(), pageCount)).growX().height(39f).padTop(5f);
        stage.setScrollFocus(scroll);
        return panel;
    }

    private Table createTableHeader() {
        Table row = ScreenUI.createTableHeaderRow();
        row.defaults().padLeft(4f).padRight(4f);
        addHeader(row, "#", 36f, Align.center);
        addHeader(row, "NOME", 205f, Align.left);
        addHeader(row, "IDADE", 55f, Align.center);
        addHeader(row, "POS", 60f, Align.center);
        addHeader(row, "PAÍS", 68f, Align.center);
        addHeader(row, "OVR EST.", 78f, Align.center);
        addHeader(row, "POT. EST.", 78f, Align.center);
        addHeader(row, "RELATÓRIO", 95f, Align.center);
        addHeader(row, "STATUS", 150f, Align.center);
        return row;
    }

    private Table createPlayerRow(Player player, int ranking) {
        Table row = ScreenUI.createRow(ranking);
        row.defaults().padLeft(4f).padRight(4f);
        if (player == selectedPlayer) {
            row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.GOLD));
        }
        ScoutTarget target = targetFor(player);
        row.add(value(String.valueOf(ranking + 1), StyleFactory.CREME_AGED)).width(36f);
        Label name = ScreenUI.createBoldValue(game.skin, ScreenUI.shorten(player.getName(), 22), Color.WHITE, Align.left);
        name.setFontScale(ScreenUI.TEXT_BODY);
        row.add(name).left().width(205f).padLeft(6f);
        row.add(value(String.valueOf(player.getAge()), Color.WHITE)).width(55f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(60f).height(24f);
        row.add(ScreenUI.createBadge(game.skin, countryCode(player.getNationality()), StyleFactory.TRACK))
            .width(68f).height(24f);
        String overall = target == null ? "?" : target.getDisplayOverall();
        String potential = target == null ? "?" : target.getDisplayPotential();
        row.add(value(overall, gradeColor(overall))).width(78f);
        row.add(value(potential, gradeColor(potential))).width(78f);
        row.add(value(reportLevel(target), target == null ? ScreenUI.MUTED_TEXT : StyleFactory.CREME_AGED)).width(95f);
        row.add(value(targetStatus(target), statusColor(target))).width(150f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selectedPlayer = player;
                refreshUI();
            }
        });
        return row;
    }

    private Table createListFooter(int total, int pageCount) {
        Table footer = ScreenUI.createSubtlePanel();
        footer.pad(3f, 8f, 3f, 8f);
        Label count = ScreenUI.createSubtitle(game.skin, total + " JOGADORES ENCONTRADOS");
        count.setFontScale(ScreenUI.TEXT_BODY);
        footer.add(count).left().expandX();

        Label sortLabel = ScreenUI.createSubtitle(game.skin, "ORDENAR POR:");
        sortLabel.setFontScale(ScreenUI.TEXT_BODY);
        footer.add(sortLabel).padRight(5f);
        SelectBox<String> sort = ScreenUI.createSelectBox(game.skin);
        sort.setItems("POTENCIAL", "OVR", "IDADE", "NOME", "CONHECIMENTO");
        sort.setSelected(sortField);
        sort.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                sortField = sort.getSelected();
                currentPage = 0;
                refreshUI();
            }
        });
        footer.add(sort).width(132f).height(30f).padRight(8f);

        TextButton previous = ScreenUI.createSecondaryButton(game.skin, "<");
        TextButton page = ScreenUI.createPrimaryButton(game.skin, (currentPage + 1) + " / " + pageCount);
        TextButton next = ScreenUI.createSecondaryButton(game.skin, ">");
        previous.setDisabled(currentPage == 0);
        next.setDisabled(currentPage >= pageCount - 1);
        previous.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (currentPage > 0) { currentPage--; refreshUI(); }
            }
        });
        next.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (currentPage < pageCount - 1) { currentPage++; refreshUI(); }
            }
        });
        footer.add(previous).width(30f).height(29f).padRight(3f);
        footer.add(page).width(57f).height(29f).padRight(3f);
        footer.add(next).width(30f).height(29f);
        return footer;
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
        panel.add(createIdentity(target)).growX().minWidth(0).height(155f).padBottom(6f).row();
        Table analysis = new Table();
        analysis.add(createAttributes(target)).grow().uniformX().padRight(6f);
        analysis.add(createPositionAndStyle(target)).grow().uniformX();
        panel.add(analysis).growX().minWidth(0).height(280f).padBottom(6f).row();
        panel.add(createScoutReport(target)).grow().minHeight(200f).padBottom(6f).row();
        panel.add(createDetailActions(target)).growX().height(47f);
        return panel;
    }

    private Table createIdentity(ScoutTarget target) {
        Table identity = ScreenUI.createSubtlePanel();
        identity.pad(9f);
        Table main = new Table();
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
            .width(105f).height(51f).padRight(5f);
        details.add(ScreenUI.createStatusBox(game.skin, "POTENCIAL", potential, gradeColor(potential)))
            .width(105f).height(51f);
        identity.add(details).growX();
        return identity;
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
        addAttribute(card, "Goleiro", target, selectedPlayer.getTechnicalAttributes().getGoleiro());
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
        card.add(ScreenUI.createBadge(game.skin, selectedPlayer.getPosition(),
            StyleFactory.getPositionColor(selectedPlayer.getPosition()))).width(78f).height(29f).left().row();
        addStyleLine(card, "FUNÇÃO", positionName(selectedPlayer.getPosition()));
        addStyleLine(card, "PERFIL", target == null || target.getKnowledgePercentage() < 30 ? "A observar" : playStyle(selectedPlayer));
        addStyleLine(card, "PÉ", "Não informado");
        addStyleLine(card, "STATUS", targetStatus(target));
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
        String scoutName = scout == null ? "Equipe de scouting" : scout.getName();
        Table author = new Table();
        author.add(ScreenUI.createBoldValue(game.skin, scoutName, Color.WHITE, Align.left)).left().expandX();
        author.add(ScreenUI.createBoldValue(game.skin,
            target == null ? "SEM RELATÓRIO" : String.format(Locale.US, "%.0f%%", target.getKnowledgePercentage()),
            target == null ? ScreenUI.MUTED_TEXT : target.isFullyScouted() ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW,
            Align.right)).right();
        report.add(author).growX().padBottom(4f).row();

        int stars = scoutManager == null ? 0 : scoutManager.getScoutStars();
        Label quality = ScreenUI.createBoldValue(game.skin, ScreenUI.formatStars(stars), StyleFactory.GOLD, Align.left);
        quality.setFontScale(ScreenUI.TEXT_BODY);
        report.add(quality).growX().left().padBottom(6f).row();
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
            target == null ? "ATRIBUIR SCOUT" : target.isFullyScouted() ? "RELATÓRIO PRONTO" : "EM OBSERVAÇÃO");
        TextButton report = ScreenUI.createSecondaryButton(game.skin, "VER RELATÓRIO");
        favorite.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        assign.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        report.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        favorite.setDisabled(scoutManager == null);
        assign.setDisabled(scoutManager == null || (target == null && scoutManager.isFull()));
        report.setDisabled(target == null);
        favorite.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (scoutManager != null) { scoutManager.toggleFavorite(selectedPlayer); refreshUI(); }
            }
        });
        assign.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (scoutManager == null) return;
                if (target == null) new ConfirmAddScoutDialog(game.skin, selectedPlayer, scoutManager,
                    DraftScoutingScreen.this::refreshUI).show(stage);
                else openReport(target);
            }
        });
        report.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (target != null) openReport(target); }
        });
        actions.add(favorite).growX().uniformX().height(44f).padRight(5f);
        actions.add(assign).growX().uniformX().height(44f).padRight(5f);
        actions.add(report).growX().uniformX().height(44f);
        return actions;
    }

    private List<Player> filteredPlayers() {
        List<Player> result = new ArrayList<>();
        for (Player player : draftClass) if (matchesFilters(player)) result.add(player);
        Comparator<Player> comparator;
        if ("NOME".equals(sortField)) comparator = Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER);
        else if ("IDADE".equals(sortField)) comparator = Comparator.comparingInt(Player::getAge);
        else if ("OVR".equals(sortField)) comparator = Comparator.comparingInt(Player::getOverall).reversed();
        else if ("CONHECIMENTO".equals(sortField)) comparator = Comparator.comparingDouble(this::knowledgeOf).reversed();
        else comparator = Comparator.comparingInt(Player::getPotential).reversed();
        result.sort(comparator.thenComparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private boolean matchesFilters(Player player) {
        ScoutTarget target = targetFor(player);
        if (onlyUnobserved && target != null) return false;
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
        if ("PROSPECTOS".equals(activeTab)) {
            return target != null && target.getKnowledgePercentage() >= 30 && player.getPotential() >= 85;
        }
        if ("ALTA PRIORIDADE".equals(activeTab)) return scoutManager != null && scoutManager.isFavorite(player);
        if ("SEGUINDO".equals(activeTab)) return target != null && scoutManager.isActiveTarget(target);
        if ("MEUS RELATÓRIOS".equals(activeTab)) return target != null && target.isFullyScouted();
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
        int pages = pageCount(players.size());
        currentPage = Math.max(0, Math.min(currentPage, pages - 1));
        int first = currentPage * PLAYERS_PER_PAGE;
        int last = Math.min(players.size(), first + PLAYERS_PER_PAGE);
        List<Player> page = players.subList(first, last);
        if (selectedPlayer == null || !page.contains(selectedPlayer)) selectedPlayer = page.isEmpty() ? null : page.get(0);
    }

    private ScoutTarget targetFor(Player player) {
        if (scoutManager == null || player == null) return null;
        for (ScoutTarget target : scoutManager.getActiveTargets()) if (samePlayer(target.getPlayer(), player)) return target;
        for (ScoutTarget target : scoutManager.getCompletedTargets()) if (samePlayer(target.getPlayer(), player)) return target;
        return null;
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

    private int pageCount(int total) { return Math.max(1, (total + PLAYERS_PER_PAGE - 1) / PLAYERS_PER_PAGE); }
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

    private String reportLevel(ScoutTarget target) {
        if (target == null) return "NENHUM";
        if (target.isFullyScouted()) return "COMPLETO";
        if (target.getKnowledgePercentage() >= 60) return "AVANÇADO";
        if (target.getKnowledgePercentage() >= 20) return "INICIAL";
        return "COMEÇANDO";
    }
    private String targetStatus(ScoutTarget target) {
        if (target == null) return "NÃO OBSERVADO";
        return target.isFullyScouted() ? "RELATÓRIO PRONTO" : "OBSERVADO";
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
        if (target == null) return "Este atleta ainda não foi observado. Atribua um scout para revelar gradualmente overall, potencial e atributos.";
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
        table.add(ScreenUI.createTableHeaderLabel(game.skin, text, align)).width(width);
    }

    private void attachOffseasonBack(Stack root) {
        Table overlay = new Table();
        overlay.setFillParent(true);
        overlay.bottom().left().pad(18f);
        TextButton back = ScreenUI.createInteractiveButton("← VOLTAR À OFF SEASON", game.skin);
        back.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new OffSeasonScreen(game, club)); }
        });
        overlay.add(back).width(235f).height(42f);
        root.add(overlay);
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
