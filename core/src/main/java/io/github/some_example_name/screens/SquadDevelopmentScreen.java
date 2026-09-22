package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DevelopmentFocus;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.PlayerDevelopmentDialog;
import io.github.some_example_name.utils.PlayerDetailsDialog;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Visão comparativa da evolução de todo o elenco. */
public class SquadDevelopmentScreen implements Screen {
    private static final int PLAYERS_PER_PAGE = 10;
    private final Main game;
    private final Club club;
    private final Stage stage;

    private String filter = "TODOS";
    private String positionFilter = "TODAS";
    private String sortField = "PROGRESSÃO";
    private boolean sortAscending;
    private boolean showingInjuredPlayers;
    private int rosterPage;
    private Player selectedPlayer;
    private Texture uniformTexture;
    private Drawable uniformDrawable;

    public SquadDevelopmentScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        club.ensureSquadNumbers();
        loadUniform();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        ensureSelectedPlayer();
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        page.add(createHeader()).growX().height(78f).padBottom(10f).row();
        page.add(createViewTabs()).growX().height(44f).padBottom(10f).row();
        if (showingInjuredPlayers) {
            page.add(createInjurySummary()).growX().height(70f).padBottom(10f).row();
            page.add(createInjuredPlayersPanel()).grow().row();
        } else {
            page.add(createDevelopmentWorkspace()).grow().minHeight(0f).row();
        }
        root.add(page);

        NavigationDrawer.attach(stage, game, club, "DESENV.", true);
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private void ensureSelectedPlayer() {
        if (showingInjuredPlayers) return;
        List<Player> visiblePlayers = new ArrayList<>(club.getSquad());
        filterAndSort(visiblePlayers);
        int pageCount = Math.max(1, (visiblePlayers.size() + PLAYERS_PER_PAGE - 1) / PLAYERS_PER_PAGE);
        rosterPage = Math.max(0, Math.min(rosterPage, pageCount - 1));
        int first = rosterPage * PLAYERS_PER_PAGE;
        int last = Math.min(visiblePlayers.size(), first + PLAYERS_PER_PAGE);
        List<Player> currentPage = visiblePlayers.subList(first, last);
        if (selectedPlayer != null && currentPage.contains(selectedPlayer)) return;
        selectedPlayer = currentPage.isEmpty() ? null : currentPage.get(0);
    }

    private Table createDevelopmentWorkspace() {
        Table workspace = new Table();
        workspace.top();

        Table roster = new Table();
        roster.top();
        roster.add(createSummary()).growX().height(70f).padBottom(9f).row();
        roster.add(createFilters()).growX().height(105f).padBottom(9f).row();
        roster.add(createRosterPanel()).grow().minHeight(0f).row();

        workspace.add(roster).grow().minWidth(0f).padRight(10f);
        workspace.add(createPlayerDevelopmentPanel()).width(505f).growY().minHeight(0f);
        return workspace;
    }

    private Table createHeader() {
        Table header = ScreenUI.createPanel();
        Table identity = new Table();
        Label title = new Label(showingInjuredPlayers ? "JOGADORES LESIONADOS" : "DESENVOLVIMENTO DO ELENCO", game.skin, "font-title");
        title.setFontScale(0.72f);
        title.setColor(StyleFactory.GOLD);
        identity.add(title).left().row();
        Label subtitle = ScreenUI.createSubtitle(game.skin, showingInjuredPlayers ? "CENTRO MÉDICO • " + club.getName().toUpperCase() : club.getName().toUpperCase());
        subtitle.setFontScale(0.55f);
        subtitle.setColor(ScreenUI.MUTED_TEXT);
        identity.add(subtitle).left();
        header.add(identity).left().expandX();
        header.add(ScreenUI.createStatusBox(game.skin, "TEMPORADA", String.valueOf(game.league.getCurrentSeason()), StyleFactory.SOFT_YELLOW))
            .width(175f).height(48f);
        return header;
    }

    private Table createViewTabs() {
        Table tabs = ScreenUI.createPanel();
        TextButton development = createViewTab("DESENVOLVIMENTO", false);
        TextButton injured = createViewTab("LESIONADOS (" + getInjuredPlayers().size() + ")", true);
        tabs.add(development).width(230f).height(34f).padRight(8f);
        tabs.add(injured).width(210f).height(34f);
        return tabs;
    }

    private TextButton createViewTab(String text, boolean injuredTab) {
        TextButton button = ScreenUI.createInteractiveButton(text, game.skin, "toggle");
        button.getLabel().setFontScale(0.55f);
        boolean selected = showingInjuredPlayers == injuredTab;
        button.setChecked(selected);
        button.setColor(Color.WHITE);
        button.getLabel().setColor(selected ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showingInjuredPlayers = injuredTab;
                refreshUI();
            }
        });
        return button;
    }

    private Table createInjurySummary() {
        List<Player> injured = getInjuredPlayers();
        int imminent = 0;
        int shortTerm = 0;
        int mediumTerm = 0;
        int longTerm = 0;

        for (Player player : injured) {
            int days = player.getInjuryDaysRemaining();
            if (days <= 3) imminent++;
            else if (days <= 14) shortTerm++;
            else if (days <= 30) mediumTerm++;
            else longTerm++;
        }

        Table summary = new Table();
        summary.add(status("NO DEPARTAMENTO MÉDICO", String.valueOf(injured.size()), injured.isEmpty() ? ScreenUI.SUCCESS : ScreenUI.DANGER)).growX().uniformX().padRight(8f);
        summary.add(status("ATÉ 3 DIAS", String.valueOf(imminent), imminent > 0 ? ScreenUI.SUCCESS : ScreenUI.MUTED_TEXT)).growX().uniformX().padRight(8f);
        summary.add(status("4 - 14 DIAS", String.valueOf(shortTerm), shortTerm > 0 ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT)).growX().uniformX().padRight(8f);
        summary.add(status("15 - 30 DIAS", String.valueOf(mediumTerm), mediumTerm > 0 ? ScreenUI.WARNING : ScreenUI.MUTED_TEXT)).growX().uniformX().padRight(8f);
        summary.add(status("31+ DIAS", String.valueOf(longTerm), longTerm > 0 ? ScreenUI.DANGER : ScreenUI.MUTED_TEXT)).growX().uniformX();
        return summary;
    }

    private Table createInjuredPlayersPanel() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        List<Player> injured = getInjuredPlayers();

        if (injured.isEmpty()) {
            Table empty = new Table();
            Label title = ScreenUI.createBoldValue(game.skin, "NENHUM JOGADOR LESIONADO", ScreenUI.SUCCESS, Align.center);
            title.setFontScale(0.68f);
            Label text = ScreenUI.createSubtitle(game.skin, "Elenco completo e disponível para a próxima partida.");
            text.setColor(ScreenUI.MUTED_TEXT);
            empty.add(title).padBottom(9f).row();
            empty.add(text);
            panel.add(empty).grow().center();
            return panel;
        }

        Table table = new Table();
        table.top();
        Table header = ScreenUI.createTableHeaderRow();
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "JOGADOR", Align.left)).width(310f).padLeft(10f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "IDADE", Align.center)).width(76f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "POS", Align.center)).width(78f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "OVR", Align.center)).width(75f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "LESÃO", Align.center)).width(205f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "RETORNO", Align.center)).width(160f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "SITUAÇÃO", Align.center)).width(160f);
        table.add(header).growX().height(42f).row();

        int index = 0;
        for (Player player : injured) {
            table.add(createInjuredPlayerRow(player, index++)).growX().height(54f).row();
        }

        ScrollPane scroll = new ScrollPane(table, game.skin);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow();
        return panel;
    }

    private Table createInjuredPlayerRow(final Player player, int index) {
        Table row = ScreenUI.createRow(index);
        String injuryType = player.getInjuryType();
        if (injuryType == null || injuryType.trim().isEmpty()) injuryType = "LESÃO";
        row.add(ScreenUI.createBoldValue(game.skin, ScreenUI.shorten(player.getName(), 28), Color.WHITE, Align.left)).left().width(310f).padLeft(10f);
        row.add(value(String.valueOf(player.getAge()), Color.WHITE)).width(76f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(78f).height(27f);
        row.add(value(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW)).width(75f);
        row.add(value(injuryType.toUpperCase(), ScreenUI.DANGER)).width(205f);
        row.add(value(returnEstimate(player.getInjuryDaysRemaining()), StyleFactory.SOFT_YELLOW)).width(160f);
        row.add(value(injuryStatus(player.getInjuryDaysRemaining()), injuryStatusColor(player.getInjuryDaysRemaining()))).width(160f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                new PlayerDevelopmentDialog(game.skin, player, club).show(stage);
            }
        });
        return row;
    }

    private List<Player> getInjuredPlayers() {
        List<Player> injured = new ArrayList<>();
        for (Player player : club.getSquad()) {
            if (player.isInjured()) injured.add(player);
        }
        injured.sort(Comparator.comparingInt(Player::getInjuryDaysRemaining).reversed().thenComparing(Player::getName));
        return injured;
    }

    private String returnEstimate(int days) {
        return days == 1 ? "1 DIA" : days + " DIAS";
    }

    private String injuryStatus(int days) {
        if (days <= 3) return "RETORNO IMINENTE";
        if (days <= 14) return "EM RECUPERAÇÃO";
        if (days <= 30) return "EM TRATAMENTO";
        return "REABILITAÇÃO";
    }

    private Color injuryStatusColor(int days) {
        if (days <= 3) return ScreenUI.SUCCESS;
        if (days <= 14) return StyleFactory.SOFT_YELLOW;
        if (days <= 30) return ScreenUI.WARNING;
        return ScreenUI.DANGER;
    }

    private Table createSummary() {
        List<Player> players = club.getSquad();
        int total = players.size();
        int young = 0;
        int improving = 0;
        int declining = 0;
        int totalOverall = 0;
        int totalPotential = 0;

        for (Player player : players) {
            totalOverall += player.getOverall();
            totalPotential += player.getPotential();
            if (player.getAge() <= 21) young++;
            if (recentChange(player) > 0) improving++;
            if (recentChange(player) < 0) declining++;
        }

        Table summary = new Table();
        summary.add(status("ELENCO", total + " JOGADORES", StyleFactory.CREME_AGED)).growX().uniformX().padRight(8f);
        summary.add(status("MÉDIA OVR", total == 0 ? "—" : String.valueOf(Math.round((float) totalOverall / total)), StyleFactory.SOFT_YELLOW)).growX().uniformX().padRight(8f);
        summary.add(status("MÉDIA POT", total == 0 ? "—" : String.valueOf(Math.round((float) totalPotential / total)), ScreenUI.SUCCESS)).growX().uniformX().padRight(8f);
        summary.add(status("JOVENS ATÉ 21", String.valueOf(young), ScreenUI.SUCCESS)).growX().uniformX().padRight(8f);
        summary.add(status("EM EVOLUÇÃO", String.valueOf(improving), improving > 0 ? ScreenUI.SUCCESS : ScreenUI.MUTED_TEXT)).growX().uniformX().padRight(8f);
        summary.add(status("EM DECLÍNIO", String.valueOf(declining), declining > 0 ? ScreenUI.DANGER : ScreenUI.MUTED_TEXT)).growX().uniformX();
        return summary;
    }

    private Table status(String label, String value, Color color) {
        return ScreenUI.createStatusBox(game.skin, label, value, color);
    }

    private Table createFilters() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table quick = new Table();
        String[] filters = { "TODOS", "JOVENS", "TITULARES", "RESERVAS", "EM EVOLUÇÃO", "ESTÁVEIS", "DECLÍNIO" };
        for (String option : filters) {
            quick.add(createFilterButton(option)).growX().minWidth(0).uniformX().height(34f).padRight(5f);
        }
        panel.add(quick).growX().minWidth(0).row();

        Table selects = new Table();
        selects.add(ScreenUI.createSubtitle(game.skin, "POSIÇÃO:")).padRight(6f);
        SelectBox<String> positions = ScreenUI.createSelectBox(game.skin);
        positions.setItems("TODAS", "GK", "DEF", "MID", "ATA");
        positions.setSelected(positionFilter);
        positions.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                positionFilter = positions.getSelected();
                rosterPage = 0;
                refreshUI();
            }
        });
        selects.add(positions).width(155f).height(42f).padRight(22f);
        selects.add(ScreenUI.createSubtitle(game.skin, "ORDENAR POR:")).padRight(6f);
        SelectBox<String> sort = ScreenUI.createSelectBox(game.skin);
        sort.setItems("PROGRESSÃO", "NOME", "IDADE", "OVR", "POTENCIAL", "POSIÇÃO");
        sort.setSelected(sortField);
        sort.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                sortField = sort.getSelected();
                sortAscending = false;
                rosterPage = 0;
                refreshUI();
            }
        });
        selects.add(sort).width(190f).height(42f);
        panel.add(selects).left().padTop(7f);
        return panel;
    }

    private TextButton createFilterButton(String option) {
        TextButton button = ScreenUI.createInteractiveButton(option, game.skin, "toggle");
        button.getLabel().setFontScale(0.55f);
        boolean selected = option.equals(filter);
        button.setChecked(selected);
        button.setColor(Color.WHITE);
        button.getLabel().setColor(selected ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                filter = option;
                rosterPage = 0;
                refreshUI();
            }
        });
        return button;
    }

    private Table createRosterPanel() {
        Table panel = ScreenUI.createPanel();
        panel.pad(8f);
        panel.top();
        Table table = new Table();
        table.top();

        Table header = ScreenUI.createTableHeaderRow();
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "#", Align.center)).width(38f);
        addSortHeader(header, "JOGADOR", "NOME", 190f);
        addSortHeader(header, "IDADE", "IDADE", 58f);
        addSortHeader(header, "POS", "POSIÇÃO", 62f);
        addSortHeader(header, "OVR", "OVR", 55f);
        addSortHeader(header, "POT", "POTENCIAL", 55f);
        addSortHeader(header, "PROGRESSÃO", "PROGRESSÃO", 88f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "FOCO", Align.center)).width(108f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "TENDÊNCIA", Align.center)).width(76f);
        header.add(ScreenUI.createTableHeaderLabel(game.skin, "STATUS", Align.center)).width(104f);
        table.add(header).growX().height(42f).row();

        List<Player> players = new ArrayList<>(club.getSquad());
        filterAndSort(players);
        int pageCount = Math.max(1, (players.size() + PLAYERS_PER_PAGE - 1) / PLAYERS_PER_PAGE);
        rosterPage = Math.max(0, Math.min(rosterPage, pageCount - 1));
        int first = rosterPage * PLAYERS_PER_PAGE;
        int last = Math.min(players.size(), first + PLAYERS_PER_PAGE);
        int index = 0;
        for (Player player : players.subList(first, last)) {
            table.add(createPlayerRow(player, index++)).growX().height(52f).row();
        }

        ScrollPane scroll = new ScrollPane(table, game.skin);
        scroll.setName("development-roster-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f).row();
        panel.add(createRosterFooter(players.size(), pageCount)).growX().height(39f).padTop(5f);
        stage.setScrollFocus(scroll);
        return panel;
    }

    private Table createRosterFooter(int totalPlayers, int pageCount) {
        Table footer = ScreenUI.createSubtlePanel();
        footer.pad(3f, 8f, 3f, 8f);
        Label count = ScreenUI.createSubtitle(game.skin, "MOSTRANDO " + totalPlayers + " JOGADORES");
        count.setFontScale(0.55f);
        footer.add(count).left().expandX();

        TextButton previous = ScreenUI.createSecondaryButton(game.skin, "<");
        TextButton page = ScreenUI.createPrimaryButton(game.skin, (rosterPage + 1) + " / " + pageCount);
        TextButton next = ScreenUI.createSecondaryButton(game.skin, ">");
        previous.setDisabled(rosterPage <= 0);
        next.setDisabled(rosterPage >= pageCount - 1);
        previous.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (rosterPage > 0) {
                    rosterPage--;
                    refreshUI();
                }
            }
        });
        next.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (rosterPage < pageCount - 1) {
                    rosterPage++;
                    refreshUI();
                }
            }
        });
        footer.add(previous).width(34f).height(30f).padRight(4f);
        footer.add(page).width(62f).height(30f).padRight(4f);
        footer.add(next).width(34f).height(30f);
        return footer;
    }

    private void addSortHeader(Table header, String label, String field, float width) {
        String suffix = field.equals(sortField) ? (sortAscending ? " ↑" : " ↓") : "";
        TextButton button = ScreenUI.createInteractiveButton(label + suffix, game.skin, "toggle");
        button.getLabel().setFontScale(0.55f);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (field.equals(sortField)) sortAscending = !sortAscending;
                else {
                    sortField = field;
                    sortAscending = false;
                }
                rosterPage = 0;
                refreshUI();
            }
        });
        header.add(button).width(width).height(38f);
    }

    private Table createPlayerRow(final Player player, int index) {
        Table row = ScreenUI.createRow(index);
        if (player == selectedPlayer) {
            row.background(StyleFactory.createRoundedPanel(Color.valueOf("173126"), StyleFactory.GOLD));
        }
        int change = recentChange(player);
        row.add(value(String.valueOf(player.getSquadNumber()), StyleFactory.CREME_AGED)).width(38f);
        row.add(ScreenUI.createBoldValue(game.skin, ScreenUI.shorten(player.getName(), 20), Color.WHITE, Align.left)).left().width(190f).padLeft(7f);
        row.add(value(String.valueOf(player.getAge()), Color.WHITE)).width(58f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(62f).height(25f);
        row.add(value(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW)).width(55f);
        row.add(value(String.valueOf(player.getPotential()), ScreenUI.SUCCESS)).width(55f);
        row.add(value(formatChange(change), change > 0 ? ScreenUI.SUCCESS : change < 0 ? ScreenUI.DANGER : ScreenUI.MUTED_TEXT)).width(88f);
        row.add(value(player.getDevelopmentFocus().getLabel().toUpperCase(), ScreenUI.MUTED_TEXT)).width(108f);
        row.add(value(trend(change), trendColor(change))).width(76f);
        row.add(value(status(player, change), statusColor(player, change))).width(104f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selectedPlayer = player;
                refreshUI();
            }
        });
        return row;
    }

    private Table createPlayerDevelopmentPanel() {
        Table panel = ScreenUI.createPanel();
        panel.setName("selected-player-development-panel");
        panel.top();
        panel.pad(10f);
        panel.defaults().minWidth(0);

        Label title = ScreenUI.createSectionTitle(game.skin, "★  PERFIL DO JOGADOR");
        title.setColor(StyleFactory.SOFT_YELLOW);
        panel.add(title).growX().left().height(27f).padBottom(6f).row();

        if (selectedPlayer == null) {
            panel.add(ScreenUI.createSubtitle(game.skin, "Nenhum jogador disponível no elenco."))
                .grow().center();
            return panel;
        }

        panel.add(createSelectedIdentity()).growX().height(176f).padBottom(7f).row();
        panel.add(createConditionStrip()).growX().height(58f).padBottom(7f).row();
        panel.add(createDevelopmentPlan()).growX().height(250f).padBottom(7f).row();

        Table projection = new Table();
        projection.add(createForecastCard()).grow().minWidth(0).uniformX().padRight(6f);
        projection.add(createDevelopmentFactors()).grow().minWidth(0).uniformX();
        panel.add(projection).growX().height(155f).padBottom(7f).row();

        panel.add(createEvolutionChart()).growX().height(124f).padBottom(7f).row();
        ScrollPane scroll = new ScrollPane(panel, game.skin);
        scroll.setName("development-details-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        Table viewport = new Table();
        viewport.add(scroll).grow().minWidth(0).minHeight(0).row();
        viewport.add(createDevelopmentActions()).growX().minWidth(0).height(42f).padTop(5f);
        return viewport;
    }

    private Table createSelectedIdentity() {
        Table identity = ScreenUI.createSubtlePanel();
        identity.pad(8f);
        identity.add(createJerseyCard()).width(145f).growY().padRight(10f);

        Table data = new Table();
        data.top().left();
        Label name = new Label(ScreenUI.shorten(selectedPlayer.getName(), 24), game.skin, "font-bold");
        name.setFontScale(0.72f);
        name.setEllipsis(true);
        name.setColor(StyleFactory.GOLD);
        data.add(name).growX().left().row();

        Label position = ScreenUI.createSubtitle(game.skin,
            positionName(selectedPlayer.getPosition()) + " (" + selectedPlayer.getPosition() + ")");
        position.setFontScale(0.55f);
        position.setEllipsis(true);
        position.setColor(Color.WHITE);
        data.add(position).growX().left().padTop(2f).row();

        String playerCountry = selectedPlayer.getNationality() == null || selectedPlayer.getNationality().trim().isEmpty()
            ? "NACIONALIDADE NÃO INFORMADA" : selectedPlayer.getNationality().toUpperCase();
        Label nationality = ScreenUI.createSubtitle(game.skin, playerCountry);
        nationality.setFontScale(0.55f);
        nationality.setEllipsis(true);
        data.add(nationality).growX().left().padTop(3f).padBottom(8f).row();

        Table values = new Table();
        values.add(compactStatus("IDADE", String.valueOf(selectedPlayer.getAge()), Color.WHITE)).growX().uniformX().padRight(4f);
        values.add(compactStatus("OVR", String.valueOf(selectedPlayer.getOverall()), StyleFactory.SOFT_YELLOW)).growX().uniformX().padRight(4f);
        values.add(compactStatus("POT", String.valueOf(selectedPlayer.getPotential()), ScreenUI.SUCCESS)).growX().uniformX();
        data.add(values).growX().height(67f);

        identity.add(data).grow().minWidth(0f);
        return identity;
    }

    private Table createJerseyCard() {
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(Color.valueOf("08281D"), Color.valueOf("1D704D")));
        Stack jersey = new Stack();
        if (uniformDrawable != null) {
            Image image = new Image(uniformDrawable);
            image.setScaling(Scaling.fit);
            jersey.add(image);
        }
        Label number = new Label(String.valueOf(selectedPlayer.getSquadNumber()), game.skin, "font-title");
        number.setFontScale(0.72f);
        number.setColor(Color.WHITE);
        number.setAlignment(Align.center);
        jersey.add(number);
        card.add(jersey).grow().pad(5f);
        return card;
    }

    private Table compactStatus(String label, String value, Color color) {
        Table box = ScreenUI.createStatusBox(game.skin, label, value, color);
        box.pad(3f);
        return box;
    }

    private Table createConditionStrip() {
        Table strip = new Table();
        strip.add(conditionBox("☺", "MORAL", moraleText(selectedPlayer.getMorale()), moraleColor(selectedPlayer.getMorale())))
            .grow().uniformX().padRight(4f);
        strip.add(conditionBox("⚡", "FADIGA", fatigueText(selectedPlayer.getFatigue()), fatigueColor(selectedPlayer.getFatigue())))
            .grow().uniformX().padRight(4f);
        strip.add(conditionBox("◆", "JOGOS", String.valueOf(selectedPlayer.getSeasonAppearances()), Color.WHITE))
            .grow().uniformX().padRight(4f);
        strip.add(conditionBox("◷", "MINUTOS", formatMinutes(selectedPlayer.getSeasonMinutes()), Color.WHITE))
            .grow().uniformX();
        return strip;
    }

    private Table conditionBox(String icon, String label, String value, Color color) {
        Table box = ScreenUI.createSubtlePanel();
        box.pad(4f);
        Table copy = new Table();
        Label heading = ScreenUI.createSubtitle(game.skin, label);
        heading.setFontScale(0.55f);
        Label current = ScreenUI.createBoldValue(game.skin, value, color, Align.left);
        current.setFontScale(0.55f);
        copy.add(heading).left().row();
        copy.add(current).left();
        box.add(copy).grow();
        return box;
    }

    private Table createDevelopmentPlan() {
        Table plan = ScreenUI.createSubtlePanel();
        plan.top();
        plan.pad(8f);
        plan.add(ScreenUI.createSectionTitle(game.skin, "PLANO DE DESENVOLVIMENTO")).colspan(2).left().growX().row();
        Label focus = ScreenUI.createSubtitle(game.skin,
            "Foco atual:  " + selectedPlayer.getDevelopmentFocus().getLabel().toUpperCase());
        focus.setFontScale(0.55f);
        focus.setColor(StyleFactory.CREME_AGED);
        plan.add(focus).colspan(2).left().growX().row();

        addAttributeProgress(plan, "ATA", selectedPlayer.getAttackStat(), DevelopmentFocus.ATTACK);
        addAttributeProgress(plan, "PAS", selectedPlayer.getPassStat(), DevelopmentFocus.PASSING);
        addAttributeProgress(plan, "DEF", selectedPlayer.getDefenseStat(), DevelopmentFocus.DEFENSE);
        addAttributeProgress(plan, "FIS", selectedPlayer.getPhysicalStat(), DevelopmentFocus.PHYSICAL);
        addAttributeProgress(plan, "DRI", selectedPlayer.getDribbleStat(), DevelopmentFocus.DRIBBLING);
        return plan;
    }

    private void addAttributeProgress(Table plan, String name, int score, DevelopmentFocus focus) {
        boolean active = selectedPlayer.getDevelopmentFocus() == focus;
        Table row = new Table();
        if (active) row.background(StyleFactory.createRoundedPanel(Color.valueOf("153224"), StyleFactory.GOLD));
        Label label = ScreenUI.createBoldValue(game.skin, name, active ? StyleFactory.SOFT_YELLOW : Color.WHITE, Align.left);
        label.setFontScale(0.55f);
        row.add(label).width(42f).left().padLeft(5f);
        row.add(ScreenUI.createBlockProgress(game.skin, score, 16,
            active ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS)).growX().height(12f).padRight(6f);
        Label value = ScreenUI.createBoldValue(game.skin, String.valueOf(score),
            active ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS, Align.right);
        value.setFontScale(0.55f);
        row.add(value).width(30f).padRight(5f);
        plan.add(row).colspan(2).growX().height(30f).padTop(3f).row();
    }

    private Table createForecastCard() {
        Table card = ScreenUI.createSubtlePanel();
        card.top().left();
        Label title = ScreenUI.createSectionTitle(game.skin, "↗  PREVISÃO");
        title.setFontScale(0.55f);
        card.add(title).growX().left().row();
        int forecast = forecastGrowth(selectedPlayer);
        Label text = ScreenUI.createBoldValue(game.skin,
            forecast > 0 ? "Pode evoluir +" + forecast + " OVR\nnesta temporada."
                : forecast < 0 ? "Pode perder " + (-forecast) + " OVR\nnesta temporada."
                : "Tendência de OVR\nestável na temporada.",
            forecast > 0 ? ScreenUI.SUCCESS : forecast < 0 ? ScreenUI.DANGER : Color.WHITE, Align.center);
        text.setFontScale(0.55f);
        text.setWrap(true);
        card.add(text).grow().center().padTop(7f);
        return card;
    }

    private Table createDevelopmentFactors() {
        Table card = ScreenUI.createSubtlePanel();
        card.top();
        Label title = ScreenUI.createSectionTitle(game.skin, "♟  FATORES DE DESENVOLVIMENTO");
        title.setFontScale(0.55f);
        title.setWrap(true);
        card.add(title).colspan(2).growX().left().padBottom(4f).row();
        addFactor(card, "Influência do treinador", staffFactor(StaffRole.COACH));
        addFactor(card, "Diretor de desenvolvimento", staffFactor(StaffRole.DEVELOPMENT_DIRECTOR));
        addFactor(card, "Idade (" + selectedPlayer.getAge() + " anos)", ageFactor(selectedPlayer));
        addFactor(card, "Minutos em campo", minutesFactor(selectedPlayer));
        return card;
    }

    private void addFactor(Table card, String label, int value) {
        Label name = ScreenUI.createSubtitle(game.skin, label);
        name.setFontScale(0.55f);
        name.setEllipsis(true);
        card.add(name).left().growX().minWidth(0);
        Label amount = ScreenUI.createBoldValue(game.skin, (value > 0 ? "+" : "") + value,
            value > 0 ? ScreenUI.SUCCESS : value < 0 ? ScreenUI.DANGER : ScreenUI.MUTED_TEXT, Align.right);
        amount.setFontScale(0.55f);
        card.add(amount).right().row();
    }

    private Table createEvolutionChart() {
        Table chart = ScreenUI.createSubtlePanel();
        chart.top();
        Label title = ScreenUI.createSectionTitle(game.skin, "▥  EVOLUÇÃO DO OVR");
        title.setFontScale(0.55f);
        chart.add(title).growX().left().padBottom(6f).row();

        Table points = new Table();
        List<Map.Entry<Integer, Integer>> history = new ArrayList<>(selectedPlayer.getYearlyDevelopmentHistory().entrySet());
        history.sort(Map.Entry.comparingByKey());
        int start = Math.max(0, history.size() - 4);
        for (int i = start; i < history.size(); i++) {
            Map.Entry<Integer, Integer> entry = history.get(i);
            points.add(evolutionPoint(String.valueOf(entry.getKey()), entry.getValue(), false)).growX().uniformX().padRight(3f);
        }
        int season = game.league.getCurrentSeason();
        boolean currentRecorded = !history.isEmpty() && history.get(history.size() - 1).getKey() == season;
        if (!currentRecorded || history.isEmpty()) {
            points.add(evolutionPoint(String.valueOf(season), selectedPlayer.getOverall(), true)).growX().uniformX();
        }
        chart.add(points).grow();
        return chart;
    }

    private Table evolutionPoint(String season, int overall, boolean current) {
        Table point = new Table();
        Label value = ScreenUI.createBoldValue(game.skin, String.valueOf(overall),
            current ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS, Align.center);
        value.setFontScale(0.55f);
        point.add(value).center().row();
        point.add(ScreenUI.createBlockProgress(game.skin, overall, 6,
            current ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS)).growX().height(8f).pad(4f, 2f, 4f, 2f).row();
        Label year = ScreenUI.createSubtitle(game.skin, season);
        year.setFontScale(0.55f);
        point.add(year).center();
        return point;
    }

    private Table createDevelopmentActions() {
        Table actions = new Table();
        TextButton profile = ScreenUI.createSecondaryButton(game.skin, "VER PERFIL");
        TextButton focus = ScreenUI.createPrimaryButton(game.skin, "ALTERAR FOCO");
        TextButton plan = ScreenUI.createSecondaryButton(game.skin, "PLANO INDIVIDUAL");
        profile.getLabel().setFontScale(0.55f);
        focus.getLabel().setFontScale(0.55f);
        plan.getLabel().setFontScale(0.55f);
        profile.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (selectedPlayer != null)
                    game.setScreen(new PlayerProfileScreen(game, club, selectedPlayer, true));
            }
        });
        focus.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showFocusChooser();
            }
        });
        plan.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                new PlayerDevelopmentDialog(game.skin, selectedPlayer, club).show(stage);
            }
        });
        actions.add(profile).growX().minWidth(0).uniformX().height(40f).padRight(5f);
        actions.add(focus).growX().minWidth(0).uniformX().height(40f).padRight(5f);
        actions.add(plan).growX().minWidth(0).uniformX().height(40f);
        return actions;
    }

    private void showFocusChooser() {
        final Dialog dialog = new Dialog("ALTERAR FOCO", game.skin);
        Table choices = new Table();
        for (DevelopmentFocus focus : DevelopmentFocus.values()) {
            TextButton option = ScreenUI.createInteractiveButton(
                (selectedPlayer.getDevelopmentFocus() == focus ? "● " : "○ ") + focus.getLabel().toUpperCase(), game.skin, "toggle");
            option.getLabel().setFontScale(0.55f);
            option.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    selectedPlayer.setDevelopmentFocus(focus);
                    dialog.hide();
                    refreshUI();
                }
            });
            choices.add(option).width(180f).height(39f).pad(4f);
            if (choices.getCells().size % 2 == 0) choices.row();
        }
        dialog.getContentTable().add(choices).pad(16f);
        dialog.button("VOLTAR");
        dialog.show(stage);
    }

    private int forecastGrowth(Player player) {
        int gap = player.getTruePotential() - player.getOverall();
        if (player.getAge() >= 34) return gap <= 0 ? -2 : -1;
        if (player.getAge() >= 31) return gap <= 0 ? -1 : 0;
        if (gap >= 12 && player.getSeasonMinutes() >= 900) return 2;
        if (gap >= 4) return 1;
        return 0;
    }

    private int staffFactor(StaffRole role) {
        int rating = club.getStaffLevel(role);
        if (rating >= 88) return 2;
        if (rating >= 68) return 1;
        if (rating < 50) return -1;
        return 0;
    }

    private int ageFactor(Player player) {
        if (player.getAge() <= 21) return 2;
        if (player.getAge() <= 25) return 1;
        if (player.getAge() >= 34) return -2;
        if (player.getAge() >= 31) return -1;
        return 0;
    }

    private int minutesFactor(Player player) {
        if (player.getSeasonMinutes() >= 1800) return 2;
        if (player.getSeasonMinutes() >= 600) return 1;
        if (player.getSeasonAppearances() == 0) return -1;
        return 0;
    }

    private String moraleText(int morale) {
        if (morale >= 80) return "MUITO BOA";
        if (morale >= 60) return "BOA";
        if (morale >= 40) return "NEUTRA";
        if (morale >= 20) return "BAIXA";
        return "MUITO BAIXA";
    }

    private Color moraleColor(int morale) {
        return morale >= 60 ? ScreenUI.SUCCESS : morale >= 40 ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    private String fatigueText(int condition) {
        if (condition >= 85) return "BAIXA";
        if (condition >= 65) return "MODERADA";
        return "ALTA";
    }

    private Color fatigueColor(int condition) {
        return condition >= 85 ? ScreenUI.SUCCESS : condition >= 65 ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    private String formatMinutes(int minutes) {
        return String.format(java.util.Locale.US, "%,d", Math.max(0, minutes)).replace(',', '.');
    }

    private String positionName(String position) {
        if ("GK".equals(position)) return "GOLEIRO";
        if (position != null && position.matches("CB|LB|RB|LWB|RWB")) return "DEFENSOR";
        if (position != null && position.matches("CDM|CM|CAM|LM|RM")) return "MEIO-CAMPISTA";
        return "ATACANTE";
    }

    private Label value(String text, Color color) {
        Label label = ScreenUI.createBoldValue(game.skin, text, color, Align.center);
        label.setFontScale(0.55f);
        return label;
    }

    private void filterAndSort(List<Player> players) {
        players.removeIf(player -> !matchesFilter(player) || !matchesPosition(player));
        Comparator<Player> comparator;
        switch (sortField) {
            case "NOME": comparator = Comparator.comparing(Player::getName); break;
            case "IDADE": comparator = Comparator.comparingInt(Player::getAge); break;
            case "OVR": comparator = Comparator.comparingInt(Player::getOverall); break;
            case "POTENCIAL": comparator = Comparator.comparingInt(Player::getPotential); break;
            case "POSIÇÃO": comparator = Comparator.comparing(Player::getPosition); break;
            default: comparator = Comparator.comparingInt(this::recentChange); break;
        }
        if (!sortAscending) comparator = comparator.reversed();
        players.sort(comparator.thenComparing(Player::getName));
    }

    private boolean matchesFilter(Player player) {
        int change = recentChange(player);
        if ("JOVENS".equals(filter)) return player.getAge() <= 21;
        if ("TITULARES".equals(filter)) return club.getTacticsMap().containsValue(player);
        if ("RESERVAS".equals(filter)) return !club.getTacticsMap().containsValue(player);
        if ("EM EVOLUÇÃO".equals(filter)) return change > 0;
        if ("ESTÁVEIS".equals(filter)) return change == 0;
        if ("DECLÍNIO".equals(filter)) return change < 0;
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

    private int recentChange(Player player) {
        List<Integer> history = player.getOverallDevelopmentHistory();
        if (history.size() < 2) return 0;
        return history.get(history.size() - 1) - history.get(0);
    }

    private String formatChange(int change) { return change > 0 ? "+" + change : String.valueOf(change); }
    private String trend(int change) { return change >= 3 ? "↗↗↗" : change == 2 ? "↗↗" : change == 1 ? "↗" : change == 0 ? "→" : change == -1 ? "↘" : change == -2 ? "↘↘" : "↘↘↘"; }
    private Color trendColor(int change) { return change > 0 ? ScreenUI.SUCCESS : change < 0 ? ScreenUI.DANGER : ScreenUI.MUTED_TEXT; }
    private String status(Player player, int change) {
        if (player.getTruePotential() >= 90 && player.getAge() <= 23) return "PROSPECTO";
        if (player.getOverall() >= 88) return "ESTRELA";
        if (change > 0) return "EM ALTA";
        if (change < 0) return "DECLÍNIO";
        return "ESTÁVEL";
    }
    private Color statusColor(Player player, int change) { return change < 0 ? ScreenUI.DANGER : player.getOverall() >= 88 ? StyleFactory.SOFT_YELLOW : change > 0 ? ScreenUI.SUCCESS : ScreenUI.MUTED_TEXT; }

    private void loadUniform() {
        try {
            String asset = ClubUniformAssets.forClub(club);
            uniformTexture = new Texture(Gdx.files.internal(asset));
            uniformTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            uniformDrawable = ClubUniformAssets.drawable(uniformTexture);
        } catch (RuntimeException ignored) {
            uniformTexture = null;
            uniformDrawable = null;
        }
    }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0.02f, 0.05f, 0.04f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() {
        stage.dispose();
        if (uniformTexture != null) uniformTexture.dispose();
    }
}
