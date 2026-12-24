package io.github.some_example_name.screens;

import io.github.some_example_name.utils.ClubLogoAssets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.ResponsiveViewport;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayerStats;
import io.github.some_example_name.model.PlayoffSeries;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.FinalHostCityCatalog;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class StandingsScreen implements Screen {

    private final Main game;
    private final Club playerClub;

    private final Stage stage;

    private Texture playoffBackgroundTexture;

    private String viewMode =
        "CLASSIFICACAO";

    private String tableScope =
        "CONFERENCIAS";

    private String statsType =
        "Gols";

    private final Map<String, Texture> clubLogos =
        new HashMap<>();

    // =========================================================
    // CONSTRUTOR
    // =========================================================

    public StandingsScreen(
        Main game,
        Club playerClub
    ) {

        this.game =
            game;

        this.playerClub =
            playerClub;

        this.stage =
            new Stage(
                new ResponsiveViewport()
            );

        try {
            if (Gdx.files.internal("playoffs/bracket-stadium.png").exists()) {
                playoffBackgroundTexture = new Texture(Gdx.files.internal("playoffs/bracket-stadium.png"));
            }
        } catch (Exception ignored) {
            playoffBackgroundTexture = null;
        }
    }

    /** Abre a tabela já focalizada na chave eliminatória. */
    public static StandingsScreen openPlayoffs(
        Main game,
        Club playerClub
    ) {
        StandingsScreen screen = new StandingsScreen(game, playerClub);
        screen.viewMode = "PLAYOFFS";
        return screen;
    }

    // =========================================================
    // SHOW
    // =========================================================

    @Override
    public void show() {

        Gdx.input.setInputProcessor(
            stage
        );

        refreshUI();
    }

    // =========================================================
    // UI
    // =========================================================

    /** Colocação oficial de cada linha, que não muda com a ordenação escolhida. */
    private final java.util.Map<StandingsRow, Integer> places = new java.util.IdentityHashMap<>();
    private final java.util.Map<PlayerStats, Integer> ranks = new java.util.IdentityHashMap<>();
    private final TableSort<StandingsRow> standingsSort = new TableSort<StandingsRow>()
        .column("#", java.util.Comparator.comparingInt((StandingsRow row) -> places.get(row)))
        .column("CLUBE", java.util.Comparator.comparing((StandingsRow row) -> row.club.getName()))
        .column("PTS", java.util.Comparator.comparingInt((StandingsRow row) -> row.points))
        .column("J", java.util.Comparator.comparingInt((StandingsRow row) -> row.matches))
        .column("V", java.util.Comparator.comparingInt((StandingsRow row) -> row.wins))
        .column("E", java.util.Comparator.comparingInt((StandingsRow row) -> row.draws))
        .column("D", java.util.Comparator.comparingInt((StandingsRow row) -> row.losses))
        .column("SG", java.util.Comparator.comparingInt((StandingsRow row) -> row.goalDifference))
        .column("CS", java.util.Comparator.comparingInt((StandingsRow row) -> row.cleanSheets))
        .startWith("#", true);
    private final TableSort<PlayerStats> statsSort = new TableSort<PlayerStats>()
        .column("#", java.util.Comparator.comparingInt((PlayerStats stat) -> ranks.get(stat)))
        .column("JOGADOR", java.util.Comparator.comparing((PlayerStats stat) -> stat.player.getName()))
        .column("CLUBE", java.util.Comparator.comparing(this::clubNameOf))
        .column("VAL", java.util.Comparator.comparingInt(this::statValue))
        .startWith("#", true);

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());

        stage.clear();

        Stack root =
            new Stack();

        root.setFillParent(
            true
        );

        stage.addActor(
            root
        );

        // =====================================================
        // BACKGROUND
        // =====================================================

        root.add(new Image(game.background));

        Table page =
            ScreenUI.createPage(
                true
            );

        // =====================================================
        // HEADER
        // =====================================================

        page
            .add(
                ScreenUI.createHeader(
                    game.skin,
                    viewMode.equals(
                        "CLASSIFICACAO"
                    )
                        ? "TABELA DA WFL"
                        : "PLAYOFFS DA WFL",
                    "TEMPORADA " +
                        game.league
                            .getCurrentSeason() +
                        ("OFFSEASON".equals(game.league.getCurrentStage()) ? " ENCERRADA" : "")
                )
            )
            .growX()
            .height(
                ScreenUI.HEADER_HEIGHT
            )
            .padBottom(10f)
            .row();

        // =====================================================
        // CONTROLES
        // =====================================================

        page
            .add(
                createControls()
            )
            .growX()
            .height(62f)
            .padBottom(10f)
            .row();

        // =====================================================
        // CONTEÚDO
        // =====================================================

        if (
            viewMode.equals(
                "CLASSIFICACAO"
            )
        ) {

            page
                .add(
                    createClassificationView()
                )
                .grow()
                .row();

        } else {

            page
                .add(
                    createPlayoffsView()
                )
                .grow()
                .row();
        }

        root.add(
            page
        );

        NavigationDrawer.attach(
            stage,
            game,
            playerClub,
            "TABELA"
        );

        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    // =========================================================
    // CONTROLES
    // =========================================================

    private Table createControls() {

        Table panel =
            ScreenUI.createPanel();

        // =====================================================
        // TABELA
        // =====================================================

        ImageTextButton tableButton =
            IconTextButton.create(
                "CLASSIFICAÇÃO",
                game.skin,
                "Icons8/icons8-lista-50.png"
            );

        tableButton
            .getLabel()
            .setFontScale(ScreenUI.TEXT_BODY);

        tableButton.setChecked(
            viewMode.equals(
                "CLASSIFICACAO"
            )
        );

        tableButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    viewMode =
                        "CLASSIFICACAO";

                    refreshUI();
                }
            }
        );

        panel
            .add(tableButton)
            .width(185f)
            .height(42f)
            .padRight(7f);

        // =====================================================
        // PLAYOFF
        // =====================================================

        ImageTextButton playoffsButton =
            IconTextButton.create(
                "PLAYOFFS",
                game.skin,
                "Icons8/icons8-estádio-50.png"
            );

        playoffsButton
            .getLabel()
            .setFontScale(ScreenUI.TEXT_BODY);

        playoffsButton.setChecked(
            viewMode.equals(
                "PLAYOFFS"
            )
        );

        playoffsButton.addListener(
            new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    viewMode =
                        "PLAYOFFS";

                    refreshUI();
                }
            }
        );

        panel
            .add(playoffsButton)
            .width(155f)
            .height(42f)
            .padRight(7f);

        TextButton historyButton =
            ScreenUI.createSecondaryButton(
                game.skin,
                "MEMÓRIA DA WFL"
            );

        historyButton
            .getLabel()
            .setFontScale(ScreenUI.TEXT_CAPTION);

        historyButton.addListener(
            new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    game.setScreen(new LeagueHistoryScreen(game, playerClub));
                }
            }
        );

        panel
            .add(historyButton)
            .width(180f)
            .height(42f);

        panel
            .add()
            .expandX();

        // =====================================================
        // ESCOPO DA CLASSIFICAÇÃO
        // =====================================================

        if (
            viewMode.equals(
                "CLASSIFICACAO"
            )
        ) {

            ImageTextButton conferenceButton =
                IconTextButton.create(
                    "CONFERÊNCIAS",
                    game.skin,
                    "Icons8/icons8-quatro-quadrados-50.png"
                );

            conferenceButton
                .getLabel()
                .setFontScale(ScreenUI.TEXT_BODY);

            conferenceButton.setChecked(
                tableScope.equals(
                    "CONFERENCIAS"
                )
            );

            conferenceButton.addListener(
                new ClickListener() {

                    @Override
                    public void clicked(
                        InputEvent event,
                        float x,
                        float y
                    ) {

                        tableScope =
                            "CONFERENCIAS";

                        refreshUI();
                    }
                }
            );

            panel
                .add(conferenceButton)
                .width(190f)
                .height(42f)
                .padRight(7f);

            ImageTextButton generalButton =
                IconTextButton.create(
                    "GERAL",
                    game.skin,
                    "Icons8/icons8-estrutura-em-árvore-50.png"
                );

            generalButton
                .getLabel()
                .setFontScale(ScreenUI.TEXT_BODY);

            generalButton.setChecked(
                tableScope.equals(
                    "GERAL"
                )
            );

            generalButton.addListener(
                new ClickListener() {

                    @Override
                    public void clicked(
                        InputEvent event,
                        float x,
                        float y
                    ) {

                        tableScope =
                            "GERAL";

                        refreshUI();
                    }
                }
            );

            panel
                .add(generalButton)
                .width(145f)
                .height(42f);
        }

        return panel;
    }

    // =========================================================
    // CLASSIFICAÇÃO
    // =========================================================

    private Table createClassificationView() {

        Table root =
            new Table();

        root.top();

        // =====================================================
        // CLASSIFICAÇÃO
        // =====================================================

        Table standingsPanel =
            ScreenUI.createPanel();

        standingsPanel.top();

        if (
            tableScope.equals(
                "CONFERENCIAS"
            )
        ) {

            ScrollPane standingsScroll =
                new ScrollPane(
                    createConferenceTables(),
                    game.skin
                );

            standingsScroll.setFadeScrollBars(
                false
            );

            standingsScroll.setScrollingDisabled(
                false,
                false
            );

            standingsPanel
                .add(standingsScroll)
                .grow();

        } else {

            ScrollPane standingsScroll =
                new ScrollPane(
                    createSingleTable(
                        null
                    ),
                    game.skin
                );

            standingsScroll.setFadeScrollBars(
                false
            );

            standingsScroll.setScrollingDisabled(
                false,
                false
            );

            standingsPanel
                .add(standingsScroll)
                .grow();
        }

        // =====================================================
        // LÍDERES
        // =====================================================

        Table statsPanel =
            createPlayerStatsPanel();

        root
            .add(standingsPanel)
            .grow()
            .minWidth(0f)
            .padRight(10f);

        root
            .add(statsPanel)
            .width(540f)
            .growY();

        return root;
    }

    private Table createConferenceTables() {

        Table container =
            new Table();

        container.top();

        container
            .add(
                createSingleTable(
                    "Ocidental"
                )
            )
            .growX()
            .padBottom(14f)
            .row();

        container
            .add(
                createSingleTable(
                    "Oriental"
                )
            )
            .growX()
            .row();

        return container;
    }

    // =========================================================
    // TABELA
    // =========================================================

    private Table createSingleTable(
        String conference
    ) {

        Table panel =
            new Table();

        panel.top();

        String titleText =
            conference == null
                ? "CLASSIFICAÇÃO GERAL"
                : "CONFERÊNCIA " +
                conference.toUpperCase();

        Label title =
            ScreenUI.createSectionTitle(
                game.skin,
                titleText
            );

        panel
            .add(title)
            .left()
            .padBottom(8f)
            .row();

        Table table =
            new Table();

        table.top();

        // =====================================================
        // HEADER
        // =====================================================

        Table header =
            ScreenUI.createTableHeaderRow();

        addHeader(
            standingsSort,
            header,
            "#",
            42f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "",
            55f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "CLUBE",
            250f,
            Align.left
        );

        addHeader(
            standingsSort,
            header,
            "PTS",
            56f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "J",
            46f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "V",
            46f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "E",
            46f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "D",
            46f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "SG",
            55f,
            Align.center
        );

        addHeader(
            standingsSort,
            header,
            "CS",
            50f,
            Align.center
        );

        table
            .add(header)
            .growX()
            .height(42f)
            .row();

        // =====================================================
        // ROWS
        // =====================================================

        List<StandingsRow> rows =
            new ArrayList<>(
                game.league
                    .getFullStandings(
                        conference
                    )
            );

        places.clear();
        for (StandingsRow row : rows) places.put(row, places.size() + 1);
        standingsSort.sort(rows);

        // A linha de corte só faz sentido na ordem da classificação.
        boolean officialOrder =
            "#".equals(standingsSort.getActive()) && standingsSort.isAscending();

        int playoffCutoff =
            conference == null
                ? game.league.getPlayoffQualifierCount()
                : game.league.getConferencePlayoffPlaces(conference);

        int line =
            0;

        for (
            StandingsRow standings :
            rows
        ) {

            int position =
                places.get(standings);

            boolean userClub =
                standings.club ==
                    playerClub;

            boolean playoffZone =
                game.league.isInPlayoffQualificationZone(standings.club);

            Table row =
                ScreenUI.createRow(
                    line++
                );

            if (
                userClub
            ) {

                row.background(
                    StyleFactory.createRoundedPanel(
                        new Color(
                            0.16f,
                            0.13f,
                            0.03f,
                            0.96f
                        ),
                        StyleFactory.GOLD
                    )
                );
            }

            // =================================================
            // POS
            // =================================================

            Color positionColor =
                playoffZone
                    ? StyleFactory.PLAYOFF_GOLD
                    : Color.LIGHT_GRAY;

            row
                .add(
                    ScreenUI.createBoldValue(
                        game.skin,
                        position + "º",
                        positionColor,
                        Align.center
                    )
                )
                .width(42f);

            // =================================================
            // LOGO
            // =================================================

            Texture logoTexture =
                loadClubLogo(
                    standings.club
                );

            if (
                logoTexture != null
            ) {

                Image logo =
                    new Image(
                        new TextureRegionDrawable(
                            logoTexture
                        )
                    );

                logo.setScaling(
                    Scaling.fit
                );

                row
                    .add(logo)
                    .width(64f)
                    .height(38f);

            } else {

                row
                    .add()
                    .width(64f);
            }

            // =================================================
            // CLUB
            // =================================================

            TextButton clubButton =
                ScreenUI.createInteractiveButton(
                    ScreenUI.shorten(
                        standings.club
                            .getName(),
                        28
                    ),
                    game.skin,
                    "column"
                );

            clubButton
                .getLabel()
                .setFontScale(ScreenUI.TEXT_BODY);

            clubButton
                .getLabel()
                .setAlignment(
                    Align.left
                );

            if (userClub) clubButton.getLabel().setColor(StyleFactory.SOFT_YELLOW);

            final Club selectedClub =
                standings.club;

            clubButton.addListener(
                new ClickListener() {

                    @Override
                    public void clicked(
                        InputEvent event,
                        float x,
                        float y
                    ) {

                        game.setScreen(
                            new ClubDetailsScreen(
                                game,
                                selectedClub,
                                playerClub
                            )
                        );
                    }
                }
            );

            row
                .add(clubButton)
                .width(250f)
                .height(36f)
                .left();

            // =================================================
            // STATS
            // =================================================

            addValue(
                row,
                String.valueOf(
                    standings.points
                ),
                56f,
                userClub
                    ? StyleFactory.SOFT_YELLOW
                    : Color.WHITE
            );

            addValue(
                row,
                String.valueOf(
                    standings.matches
                ),
                46f,
                ScreenUI.MUTED_TEXT
            );

            addValue(
                row,
                String.valueOf(
                    standings.wins
                ),
                46f,
                ScreenUI.SUCCESS
            );

            addValue(
                row,
                String.valueOf(
                    standings.draws
                ),
                46f,
                ScreenUI.WARNING
            );

            addValue(
                row,
                String.valueOf(
                    standings.losses
                ),
                46f,
                Color.WHITE
            );

            Color gdColor =
                standings.goalDifference > 0
                    ? ScreenUI.SUCCESS
                    : standings.goalDifference < 0
                    ? ScreenUI.DANGER
                    : Color.WHITE;

            String gdText =
                standings.goalDifference > 0
                    ? "+" +
                    standings.goalDifference
                    : String.valueOf(
                    standings.goalDifference
                );

            addValue(
                row,
                gdText,
                55f,
                gdColor
            );

            addValue(
                row,
                String.valueOf(
                    standings.cleanSheets
                ),
                50f,
                Color.WHITE
            );

            table
                .add(row)
                .growX()
                .height(47f)
                .row();

            // =================================================
            // PLAYOFF CUTOFF
            // =================================================

            if (
                officialOrder && conference != null && position ==
                    playoffCutoff &&
                    position <
                        rows.size()
            ) {

                Table cutoff =
                    new Table();

                cutoff.background(
                    StyleFactory.createSolid(
                        new Color(
                            0.83f,
                            0.69f,
                            0.22f,
                            0.25f
                        )
                    )
                );

                Label cutoffLabel =
                    new Label(
                        "ZONA DE CLASSIFICAÇÃO AOS PLAYOFFS",
                        game.skin,
                        "font-bold"
                    );

                cutoffLabel.setFontScale(ScreenUI.TEXT_CAPTION);

                cutoffLabel.setColor(
                    StyleFactory.SOFT_YELLOW
                );

                cutoff
                    .add(cutoffLabel)
                    .center();

                table
                    .add(cutoff)
                    .growX()
                    .height(19f)
                    .row();
            }
        }

        ScreenUI.alignColumns(table, 2);
        panel
            .add(table)
            .growX()
            .row();

        return panel;
    }

    // =========================================================
    // PLAYER STATS
    // =========================================================

    private Table createPlayerStatsPanel() {

        Table panel =
            ScreenUI.createPanel();

        panel.top();

        panel
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "LÍDERES DA LIGA"
                )
            )
            .left()
            .padBottom(4f)
            .row();

        Label sub =
            ScreenUI.createSubtitle(
                game.skin,
                "ESTATÍSTICAS INDIVIDUAIS"
            );

        panel
            .add(sub)
            .left()
            .padBottom(10f)
            .row();

        // =====================================================
        // SELECTOR
        // =====================================================

        Table selector =
            new Table();

        String[] types = {
            "Gols",
            "Assists",
            "Amarelos",
            "Vermelhos"
        };

        int typeIndex =
            0;

        for (
            String type :
            types
        ) {

            TextButton button =
                ScreenUI.createSecondaryButton(
                    game.skin,
                    type.equals("Assists") ? "Assistências" : type
                );

            button
                .getLabel()
                .setFontScale(ScreenUI.TEXT_CAPTION);

            boolean selected =
                type.equals(
                    statsType
                );

            ScreenUI.setSelected(button, selected);


            button.addListener(
                new ClickListener() {

                    @Override
                    public void clicked(
                        InputEvent event,
                        float x,
                        float y
                    ) {

                        statsType =
                            type;

                        refreshUI();
                    }
                }
            );

            selector
                .add(button)
                .growX()
                .height(38f)
                .padRight(
                    typeIndex % 2 == 0
                        ? 4f
                        : 0f
                )
                .padBottom(4f);

            if (
                typeIndex % 2 == 1
            ) {

                selector.row();
            }

            typeIndex++;
        }

        panel
            .add(selector)
            .growX()
            .padBottom(9f)
            .row();

        // =====================================================
        // TABLE HEADER
        // =====================================================

        Table statsTable =
            new Table();

        statsTable.top();

        Table statsHeader =
            ScreenUI.createTableHeaderRow();

        addHeader(
            statsSort,
            statsHeader,
            "#",
            38f,
            Align.center
        );

        addHeader(
            statsSort,
            statsHeader,
            "JOGADOR",
            221f,
            Align.left
        );

        addHeader(
            statsSort,
            statsHeader,
            "CLUBE",
            165f,
            Align.left
        );

        addHeader(
            statsSort,
            statsHeader,
            "VAL",
            52f,
            Align.center
        );

        statsTable
            .add(statsHeader)
            .growX()
            .height(40f)
            .row();

        List<PlayerStats> stats =
            new ArrayList<>(
                game.league
                    .getPlayerStats(
                        statsType
                    )
            );

        // A lista é sempre a dos quinze primeiros; o clique só muda a ordem deles.
        if (stats.size() > 15) stats = new ArrayList<>(stats.subList(0, 15));
        ranks.clear();
        for (PlayerStats stat : stats) ranks.put(stat, ranks.size() + 1);
        statsSort.sort(stats);

        int statsLine =
            0;

        for (
            PlayerStats stat :
            stats
        ) {

            int rank =
                ranks.get(stat);

            Table row =
                ScreenUI.createRow(
                    statsLine++
                );

            Color rankColor =
                rank == 1
                    ? StyleFactory.PLAYOFF_GOLD
                    : rank == 2
                    ? Color.LIGHT_GRAY
                    : rank == 3
                    ? Color.valueOf("CD7F32")
                    : Color.WHITE;

            row
                .add(
                    ScreenUI.createBoldValue(
                        game.skin,
                        String.valueOf(
                            rank
                        ),
                        rankColor,
                        Align.center
                    )
                )
                .width(38f);

            String playerName =
                stat.player.getName() +
                    " (" +
                    stat.player.getPosition() +
                    ")";

            Label playerLabel = ScreenUI.createBoldValue(game.skin, playerName, Color.WHITE, Align.left);
            playerLabel.setEllipsis(true);
            row
                .add(playerLabel)
                .width(209f)
                .padLeft(6f)
                .padRight(6f);

            Club club =
                findClubByPlayer(
                    stat.player
                );

            row
                .add(
                    ScreenUI.createValueLabel(
                        game.skin,
                        club != null
                            ? ScreenUI.shorten(
                            club.getName(),
                            16
                        )
                            : "SEM CLUBE",
                        ScreenUI.MUTED_TEXT,
                        Align.left
                    )
                )
                .width(165f);

            int value =
                statValue(stat);

            row
                .add(
                    ScreenUI.createBoldValue(
                        game.skin,
                        String.valueOf(
                            value
                        ),
                        StyleFactory.SOFT_YELLOW,
                        Align.center
                    )
                )
                .width(52f);

            statsTable
                .add(row)
                .growX()
                .height(42f)
                .row();
        }

        ScreenUI.alignColumns(statsTable, 1, 2);
        ScrollPane scroll =
            new ScrollPane(
                statsTable,
                game.skin
            );

        scroll.setFadeScrollBars(
            false
        );

        panel
            .add(scroll)
            .grow();

        return panel;
    }

    // =========================================================
    // PLAYOFFS
    // =========================================================

    private Table createPlayoffsView() {
        List<PlayoffSeries> series = game.league.getPlayoffSeries();
        Table page = new Table();
        page.top();

        Stack arena = new Stack();
        arena.setName("playoff-bracket-arena");
        if (playoffBackgroundTexture != null) {
            Image stadium = new Image(playoffBackgroundTexture);
            stadium.setScaling(Scaling.fill);
            Container<Image> framed = new Container<>(stadium).fill();
            framed.setClip(true);
            arena.add(framed);
        }
        arena.add(new Image(StyleFactory.createSolid(new Color(.005f, .045f, .032f, .76f))));
        Table frame = new Table();
        frame.pad(10f, 22f, 16f, 22f);
        frame.add(new PlayoffBracket(game.skin, game.league, playerClub, finalVenueLabel(), this::loadClubLogo)).grow();
        arena.add(frame);

        page.add(arena).grow().minHeight(455f).row();
        page.add(createPlayoffStatusStrip(series)).growX().height(104f).padTop(10f);
        return page;
    }

    private Table createPlayoffStatusStrip(List<PlayoffSeries> series) {
        Table strip = new Table();
        strip.setName("playoff-status-strip");
        strip.pad(10f, 18f, 10f, 18f);
        strip.background(StyleFactory.createRoundedPanel(new Color(.015f, .09f, .065f, .98f),
            StyleFactory.BORDER_STRONG));

        addPlayoffInfoBlock(strip, "STATUS DA FASE", playoffPhaseStatus(series), playoffPhaseDetail(series));
        Image dividerOne = new Image(StyleFactory.createSolid(StyleFactory.TRACK));
        strip.add(dividerOne).width(1f).growY().pad(2f, 20f, 2f, 20f);

        Match next = nextPlayoffMatch();
        PlayoffSeries last = findSeries("F", series);
        boolean finished = last != null && last.isComplete();
        String nextTitle = finished ? "CAMPEÃO" : "PRÓXIMO JOGO";
        String nextMain = finished ? last.getWinner().getName() : next == null ? "Aguardando definição"
            : ScreenUI.shorten(next.getHomeTeam().getName(), 16) + "  ×  " + ScreenUI.shorten(next.getAwayTeam().getName(), 16);
        String nextDetail = finished ? "A próxima temporada começa em janeiro." : next == null ? "A chave será atualizada automaticamente."
            : playoffRoundName(next.getPlayoffSeriesId()) + " • " + formatMatchDate(next);
        addPlayoffInfoBlock(strip, nextTitle, nextMain, nextDetail);

        Image dividerTwo = new Image(StyleFactory.createSolid(StyleFactory.TRACK));
        strip.add(dividerTwo).width(1f).growY().pad(2f, 20f, 2f, 20f);
        addPlayoffInfoBlock(strip, "FORMATO", "Quartas e semifinais: melhor de 3", game.league.getConferencePlayoffPlaces("Ocidental") + " vagas no Ocidente e "
            + game.league.getConferencePlayoffPlaces("Oriental") + " no Oriente. Final em jogo único.");
        return strip;
    }

    private void addPlayoffInfoBlock(Table parent, String title, String main, String detail) {
        Table block = new Table();
        block.left();
        Label titleLabel = ScreenUI.createBoldValue(game.skin, title, StyleFactory.SOFT_YELLOW, Align.left);
        titleLabel.setFontScale(ScreenUI.TEXT_CAPTION);
        block.add(titleLabel).left().row();
        Label mainLabel = ScreenUI.createBoldValue(game.skin, main, StyleFactory.CREME_AGED, Align.left);
        mainLabel.setFontScale(ScreenUI.TEXT_CAPTION);
        block.add(mainLabel).left().padTop(4f).row();
        Label detailLabel = ScreenUI.createSubtitle(game.skin, detail);
        detailLabel.setFontScale(ScreenUI.TEXT_CAPTION);
        detailLabel.setColor(StyleFactory.TEXT_MUTED);
        block.add(detailLabel).left().padTop(2f);
        parent.add(block).growX().left();
    }

    private String playoffPhaseStatus(List<PlayoffSeries> series) {
        if (series.isEmpty()) return "Fase regular em andamento";
        PlayoffSeries finalSeries = findSeries("F", series);
        if (finalSeries != null && finalSeries.isComplete()) return "Playoffs encerrados";
        for (PlayoffSeries item : series) {
            if (!item.isComplete()) return playoffRoundName(item.getId()) + " em andamento";
        }
        return "Próxima fase em definição";
    }

    private String playoffPhaseDetail(List<PlayoffSeries> series) {
        if (series.isEmpty()) return "A chave mostra quem passaria se ela terminasse hoje.";
        PlayoffSeries finalSeries = findSeries("F", series);
        if (finalSeries != null && finalSeries.isComplete())
            return finalSeries.getWinner().getName() + " conquistou a WFL.";
        int active = 0;
        for (PlayoffSeries item : series) if (!item.isComplete()) active++;
        return active == 1 ? "Uma série ainda está em disputa." : active + " séries ainda estão em disputa.";
    }

    private Match nextPlayoffMatch() {
        for (Match match : game.league.getSchedule()) {
            if (!match.isPlayed() && match.isPlayoffs()) return match;
        }
        return null;
    }

    private String formatMatchDate(Match match) {
        if (match == null || match.getDate() == null) return "DATA A DEFINIR";
        return new SimpleDateFormat("dd MMM", new Locale("pt", "BR")).format(match.getDate()).toUpperCase(Locale.ROOT);
    }

    private String playoffRoundName(String id) {
        if (id == null) return "PLAYOFFS";
        if (id.startsWith("PI")) return "PLAY-IN";
        if (id.startsWith("QF")) return "QUARTAS DE FINAL";
        if (id.startsWith("SF")) return "SEMIFINAL";
        if (id.equals("F")) return "FINAL";
        return "PLAYOFFS";
    }

    private String finalVenueLabel() {
        String city = game.league.getFinalHostCity();
        return city == null ? "FINAL EM SEDE NEUTRA"
            : "FINAL EM " + FinalHostCityCatalog.displayName(city).toUpperCase(Locale.ROOT);
    }

    private PlayoffSeries findSeries(
        String id,
        List<PlayoffSeries> series
    ) {

        for (PlayoffSeries item : series) {
            if (id.equals(item.getId())) return item;
        }

        return null;
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private int statValue(PlayerStats stat) {
        return "Gols".equals(statsType) ? stat.goals
            : "Assists".equals(statsType) ? stat.assists
            : "Amarelos".equals(statsType) ? stat.yellowCards
            : stat.redCards;
    }

    private String clubNameOf(PlayerStats stat) {
        Club club = findClubByPlayer(stat.player);
        return club == null ? "" : club.getName();
    }

    private void addHeader(
        TableSort<?> sort,
        Table table,
        String text,
        float width,
        int alignment
    ) {

        table
            .add(
                sort.header(
                    game.skin,
                    text,
                    alignment,
                    this::refreshUI
                )
            )
            .width(width);
    }

    private void addValue(
        Table row,
        String text,
        float width,
        Color color
    ) {

        row
            .add(
                ScreenUI.createBoldValue(
                    game.skin,
                    text,
                    color,
                    Align.center
                )
            )
            .width(width);
    }

    private Club findClubByPlayer(
        Player player
    ) {

        if (
            player == null ||
                game.league == null ||
                game.league.getClubs() ==
                    null
        ) {

            return null;
        }

        if (
            player.getCurrentClub() !=
                null
        ) {

            return player
                .getCurrentClub();
        }

        for (
            Club club :
            game.league
                .getClubs()
        ) {

            if (
                club.getSquad()
                    .contains(
                        player
                    )
            ) {

                return club;
            }
        }

        return null;
    }

    private Texture loadClubLogo(
        Club club
    ) {

        if (
            club == null ||
                club.getLogoPath() ==
                    null
        ) {

            return null;
        }

        String path =
            club.getLogoPath();

        if (
            clubLogos.containsKey(
                path
            )
        ) {

            return clubLogos.get(
                path
            );
        }

        try {

            if (
                Gdx.files
                    .internal(path)
                    .exists()
            ) {

                Texture texture =
                    ClubLogoAssets.load(path);

                clubLogos.put(
                    path,
                    texture
                );

                return texture;
            }

        } catch (
            Exception ignored
        ) {
        }

        return null;
    }

    // =========================================================
    // SCREEN
    // =========================================================

    @Override
    public void render(
        float delta
    ) {

        Gdx.gl.glClearColor(
            0f,
            0f,
            0f,
            1f
        );

        Gdx.gl.glClear(
            GL20.GL_COLOR_BUFFER_BIT
        );

        stage.act(
            delta
        );

        stage.draw();
    }

    @Override
    public void resize(
        int width,
        int height
    ) {

        stage
            .getViewport()
            .update(
                width,
                height,
                true
            );
    }

    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override
    public void dispose() {

        stage.dispose();

        if (playoffBackgroundTexture != null) playoffBackgroundTexture.dispose();

        for (
            Texture texture :
            clubLogos.values()
        ) {

            texture.dispose();
        }

        clubLogos.clear();
    }
}
