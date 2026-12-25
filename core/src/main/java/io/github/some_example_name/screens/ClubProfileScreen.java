package io.github.some_example_name.screens;

import io.github.some_example_name.model.Money;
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
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.ResponsiveViewport;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubHonours;
import io.github.some_example_name.model.ClubProfile;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SeasonHistory;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.TableSort;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClubProfileScreen implements Screen {

    private final Main game;
    private final Club club;

    private final Stage stage;

    private Texture logoTexture;
    private Texture starTexture;
    private StadiumTab stadiumTab;
    private Texture uniformTexture;
    private Drawable uniformDrawable;

    private static final Color CABINET = Color.valueOf("1E120A"), CABINET_GLASS = Color.valueOf("0F0A06");
    private static final Color CABINET_EDGE = Color.valueOf("5B3A1E");
    private static final String TROPHIES = "SALA DE TROFÉUS";
    private String activeTab = "RESUMO";
    private final ClubHonours honours;
    private final Map<String, Texture> trophyTextures = new HashMap<>();

    /** Abre direto na aba do estádio, para quem vem das finanças. */
    static ClubProfileScreen stadium(Main game, Club club) {
        ClubProfileScreen screen = new ClubProfileScreen(game, club);
        screen.activeTab = "INFRAESTRUTURA";
        return screen;
    }

    public ClubProfileScreen(
        Main game,
        Club club
    ) {

        this.game = game;
        this.club = club;

        this.stage =
            new Stage(
                new ResponsiveViewport()
            );

        logoTexture =
            loadTextureOrNull(
                club.getLogoPath()
            );

        starTexture = ScreenUI.loadTintableIcon("Icons8/icons8-estrela-48.png");
        loadClubUniform();
        honours = ClubHonours.of(game.league, club);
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

    private final TableSort<SeasonHistory> seasonSort = new TableSort<SeasonHistory>()
        .column("ANO", Comparator.comparingInt(SeasonHistory::getYear))
        .column("CLASSIFICAÇÃO", Comparator.comparingInt((SeasonHistory season) -> leaguePlace(season.getLigaResult())).reversed())
        .column("PLAYOFFS", Comparator.comparingInt((SeasonHistory season) -> playoffStage(season.getCopaResult())))
        .startWith("ANO", false);
    private final TableSort<Player> highlightSort = new TableSort<Player>()
        .column("POS", TableSort.POSITION)
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("IDADE", Comparator.comparingInt(Player::getAge))
        .startWith("OVR", false);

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

        root.add(
            new Image(
                game.background
            )
        );

        Table page =
            ScreenUI.createPage(
                true
            );

        // =====================================================
        // HEADER
        // =====================================================

        Table header =
            ScreenUI.createHeader(
                game.skin,
                "MEU CLUBE",
                club.getConference() != null
                    ? club.getConference().toUpperCase()
                    : ""
            );

        page
            .add(header)
            .growX()
            .height(
                ScreenUI.HEADER_HEIGHT
            )
            .padBottom(10f)
            .row();

        // =====================================================
        // IDENTIDADE DO CLUBE
        // =====================================================

        // o estádio usa a altura toda
        if (!"INFRAESTRUTURA".equals(activeTab)) page
            .add(
                createIdentityPanel()
            )
            .growX()
            .height(156f)
            .padBottom(10f)
            .row();

        // =====================================================
        // ABAS
        // =====================================================

        page
            .add(
                createTabs()
            )
            .growX()
            .height(48f)
            .padBottom(10f)
            .row();

        // =====================================================
        // CONTEÚDO
        // =====================================================

        Table tabContent =
            new Table();

        if (
            "RESUMO".equals(
                activeTab
            )
        ) {

            tabContent.add(
                createSummaryTab()
            ).grow();

        } else if (TROPHIES.equals(activeTab)) {

            tabContent.add(createTrophyRoom()).grow();

        } else if (
            "HISTÓRIA".equals(
                activeTab
            )
        ) {

            tabContent.add(
                createHistoryTab()
            ).grow();

        } else {

            if (stadiumTab == null) stadiumTab = new StadiumTab(game, club, stage, logoTexture);
            tabContent.add(stadiumTab.build()).grow();
        }

        page
            .add(tabContent)
            .grow()
            .row();

        root.add(
            page
        );

        NavigationDrawer.attach(
            stage,
            game,
            club,
            "PERFIL"
        );

        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    // =========================================================
    // IDENTIDADE
    // =========================================================

    private Table createIdentityPanel() {
        ClubProfile profile = ClubProfile.forClub(club);
        Table panel = ScreenUI.createPanel();
        panel.pad(8f, 14f, 8f, 26f);
        if (logoTexture != null) {
            Image logo = new Image(new TextureRegionDrawable(logoTexture));
            logo.setScaling(Scaling.fit);
            panel.add(logo).size(200f).pad(-24f, -16f, -24f, -4f);
        }
        Table identity = new Table();
        identity.left();
        Label name = new Label(club.getName().toUpperCase(new Locale("pt", "BR")), game.skin, "font-title");
        name.setFontScale(1.05f);
        name.setColor(StyleFactory.GOLD);
        name.setEllipsis(true);
        identity.add(name).growX().minWidth(0f).left().row();
        identity.add(text(profile.tagline, StyleFactory.CREME_AGED, ScreenUI.TEXT_VALUE)).growX().minWidth(0f).left().padTop(4f).row();
        identity.add(text(profile.city + "  •  " + club.getCountry() + "  •  Na WFL desde " + profile.founded,
            StyleFactory.TEXT_MUTED, ScreenUI.TEXT_BODY)).growX().minWidth(0f).left().padTop(6f);
        panel.add(identity).growX().minWidth(0f).padRight(20f);

        panel.add(bannerFact("REPUTAÇÃO", createStarsWidget(normalizeReputation()))).padRight(38f);
        panel.add(bannerFact("OVERALL", bannerNumber(String.valueOf(Math.round(club.getOverall())), StyleFactory.SOFT_YELLOW))).padRight(38f);
        panel.add(bannerFact("ELENCO", bannerNumber(club.getSquad().size() + "/26",
            club.getSquad().size() >= 23 ? ScreenUI.SUCCESS : ScreenUI.WARNING))).padRight(38f);
        panel.add(bannerFact("TÍTULOS WFL", bannerNumber(String.valueOf(honours.leagues), StyleFactory.SOFT_YELLOW))).padRight(38f);
        panel.add(bannerFact("CONFERÊNCIA", bannerNumber(String.valueOf(honours.conferences), StyleFactory.SOFT_YELLOW)));
        return panel;
    }

    private Label text(String value, Color color, float scale) {
        Label label = ScreenUI.createBoldValue(game.skin, value, color, Align.left);
        label.setFontScale(scale);
        label.setEllipsis(true);
        return label;
    }

    private Label bannerNumber(String value, Color color) {
        Label label = new Label(value, game.skin, "font-title");
        label.setFontScale(1f);
        label.setColor(color);
        return label;
    }

    private Table bannerFact(String title, com.badlogic.gdx.scenes.scene2d.Actor value) {
        Table fact = new Table();
        fact.add(text(title, StyleFactory.TEXT_MUTED, ScreenUI.TEXT_CAPTION)).row();
        fact.add(value).height(44f).padTop(4f);
        return fact;
    }

    // =========================================================
    // TABS
    // =========================================================

    private Table createTabs() {

        Table tabs =
            new Table();

        String[] names = {
            "RESUMO",
            TROPHIES,
            "HISTÓRIA",
            "INFRAESTRUTURA"
        };

        for (
            String tab :
            names
        ) {

            TextButton button =
                ScreenUI.createInteractiveButton(
                    tab,
                    game.skin
                );

            boolean selected =
                tab.equals(
                    activeTab
                );

            button.getLabel()
                .setFontScale(ScreenUI.TEXT_VALUE);

            ScreenUI.setSelected(button, selected);


            button.addListener(
                new ClickListener() {

                    @Override
                    public void clicked(
                        InputEvent event,
                        float x,
                        float y
                    ) {

                        activeTab =
                            tab;

                        refreshUI();
                    }
                }
            );

            tabs
                .add(button)
                .width(250f)
                .height(42f)
                .padRight(8f);
        }

        tabs
            .add()
            .expandX();

        return tabs;
    }

    // =========================================================
    // RESUMO
    // =========================================================

    private Table createSummaryTab() {
        ClubProfile profile = ClubProfile.forClub(club);
        Table root = new Table();
        root.top();

        Table shirt = ScreenUI.createPanel();
        shirt.top().pad(16f);
        shirt.add(ScreenUI.createSectionTitle(game.skin, "UNIFORME PRINCIPAL")).left().expandX().row();
        if (uniformDrawable != null) {
            Image uniform = new Image(uniformDrawable);
            uniform.setScaling(Scaling.fit);
            shirt.add(uniform).grow().minHeight(0f).pad(-10f, -16f, 20f, -16f);
        }
        root.add(shirt).width(500f).growY().padRight(12f);

        Table about = ScreenUI.createPanel();
        about.top().pad(16f, 20f, 14f, 20f);
        about.add(ScreenUI.createSectionTitle(game.skin, "O CLUBE")).left().padBottom(8f).row();
        Label identity = text(profile.identity, StyleFactory.TEXT_SECONDARY, ScreenUI.TEXT_VALUE);
        identity.setEllipsis(false);
        identity.setWrap(true);
        about.add(identity).growX().left().padBottom(16f).row();
        String[][] facts = {
            {"Estádio", club.getStadium()},
            {"Capacidade", formatNumber(club.getStadiumCapacity()) + " lugares"},
            {"Conferência", club.getConference()},
            {"Filosofia", club.getPhilosophy()},
            {"Mentalidade", club.getMentality()},
            {"Formação", club.getFormation() != null ? club.getFormation().getName() : "Não definida"}
        };
        for (String[] fact : facts) {
            Table row = new Table();
            row.add(text(fact[0], StyleFactory.TEXT_MUTED, ScreenUI.TEXT_BODY)).left();
            Label value = text(fact[1] != null ? fact[1] : "N/D", StyleFactory.CREME_AGED, ScreenUI.TEXT_VALUE);
            value.setAlignment(Align.right);
            row.add(value).growX().minWidth(0f).padLeft(16f);
            about.add(row).growX().height(38f).row();
        }
        if (profile.rivals.length > 0) {
            about.add(ScreenUI.createSectionTitle(game.skin, "GRANDES RIVAIS")).left().padTop(16f).padBottom(4f).row();
            for (String rival : profile.rivals) {
                Club other = findClub(rival);
                Table row = new Table();
                if (other != null) row.add(texture(other.getLogoPath(), true)).size(80f).pad(-10f, -14f, -10f, 2f);
                row.add(text(rival, StyleFactory.TEXT_PRIMARY, ScreenUI.TEXT_VALUE)).growX().minWidth(0f);
                if (other != null) row.add(text(game.league.getRivalries().between(club, other).getLabel(), StyleFactory.TEXT_MUTED, ScreenUI.TEXT_CAPTION));
                about.add(row).growX().height(62f).row();
            }
        }
        root.add(about).grow().uniformX().padRight(12f);
        root.add(createSquadHighlights()).grow().uniformX();
        return root;
    }

    private Club findClub(String name) {
        if (game.league == null) return null;
        for (Club candidate : game.league.getClubs()) if (candidate.getName().equals(name)) return candidate;
        return null;
    }

    private Image texture(String path, boolean crest) {
        Texture texture = trophyTextures.get(path);
        if (texture == null) {
            texture = crest ? ClubLogoAssets.load(path) : new Texture(Gdx.files.internal(path), true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            trophyTextures.put(path, texture);
        }
        Image image = new Image(new TextureRegionDrawable(texture));
        image.setScaling(Scaling.fit);
        return image;
    }

    // =========================================================
    // SALA DE TROFÉUS
    // =========================================================

    private Table createTrophyRoom() {
        Table root = new Table();
        root.top();
        Table cabinet = new Table();
        cabinet.background(StyleFactory.createRoundedPanel(CABINET, CABINET_EDGE)).pad(14f);
        cabinet.add(showcase("trofeus/liga.png", honours.leagues, "WFL",
            honours.runnerUps == 0 ? "Campeão da liga mundial" : honours.runnerUps + (honours.runnerUps == 1 ? " vice-campeonato" : " vice-campeonatos")))
            .grow().uniformX().padRight(12f);
        cabinet.add(showcase("trofeus/conferencia.png", honours.conferences, "CONFERÊNCIA " + club.getConference().toUpperCase(new Locale("pt", "BR")),
            "Melhor campanha da fase regular")).grow().uniformX().padRight(12f);
        cabinet.add(earlierTitles()).grow().uniformX();
        root.add(cabinet).growX().height(404f).padBottom(12f).row();

        Table lower = new Table();
        lower.add(honoursPanel("TÍTULOS E FINAIS", honours.campaign,
            "Nenhum título ainda. A primeira placa deste mural espera por você.")).grow().uniformX().padRight(12f);
        lower.add(honoursPanel("PRÊMIOS INDIVIDUAIS", honours.awards,
            "Os prêmios dos seus jogadores aparecem aqui ao fim de cada temporada.")).grow().uniformX();
        root.add(lower).grow();
        return root;
    }

    /** Conquistas de antes de a liga existir: contam a origem do clube, mas não somam aos títulos dele na WFL. */
    private Table earlierTitles() {
        Table glass = new Table();
        glass.background(StyleFactory.createRoundedPanel(CABINET_GLASS, CABINET_EDGE)).pad(18f, 26f, 16f, 26f);
        glass.add(text("ANTES DA WFL", StyleFactory.TEXT_PRIMARY, ScreenUI.TEXT_HEADING)).left().expandX().row();
        ClubProfile before = honours.before;
        if (!before.hasEarlierTitles()) {
            Label message = text("O clube nasceu com a WFL e começa sua história do zero.", StyleFactory.TEXT_MUTED, ScreenUI.TEXT_VALUE);
            message.setEllipsis(false);
            message.setWrap(true);
            glass.add(message).growX().expandY();
            return glass;
        }
        glass.add(text("Conquistas até 1968", StyleFactory.TEXT_SECONDARY, ScreenUI.TEXT_BODY)).left().padTop(2f).padBottom(8f).row();
        String[] names = {"Mundiais", "Continentais", "Campeonatos nacionais", "Copas e regionais"};
        int[] amounts = {before.worldTitles, before.continentalTitles, before.nationalTitles, before.cupTitles};
        for (int index = 0; index < names.length; index++) {
            glass.add(new Image(StyleFactory.createSolid(CABINET_EDGE))).growX().height(2f).row();
            Table row = new Table();
            row.add(text(names[index], amounts[index] == 0 ? StyleFactory.TEXT_MUTED : StyleFactory.CREME_AGED, ScreenUI.TEXT_VALUE)).growX().minWidth(0f).left();
            Label number = new Label(amounts[index] == 0 ? "—" : String.valueOf(amounts[index]), game.skin, "font-title");
            number.setFontScale(1f);
            number.setColor(amounts[index] == 0 ? StyleFactory.TEXT_MUTED : StyleFactory.SOFT_YELLOW);
            row.add(number).right();
            glass.add(row).grow().row();
        }
        return glass;
    }

    private Table showcase(String path, int amount, String title, String detail) {
        Table glass = new Table();
        glass.background(StyleFactory.createRoundedPanel(CABINET_GLASS, CABINET_EDGE)).pad(14f, 20f, 16f, 20f);
        Table top = new Table();
        Image cup = texture(path, false);
        if (amount == 0) cup.setColor(1f, 1f, 1f, 0.2f);
        top.add(cup).size(212f, 265f);
        Label number = new Label(amount == 0 ? "—" : String.valueOf(amount), game.skin, "font-title");
        number.setFontScale(2.1f);
        number.setColor(amount == 0 ? StyleFactory.TEXT_MUTED : StyleFactory.SOFT_YELLOW);
        top.add(number).padLeft(12f);
        glass.add(top).expand().bottom().row();
        glass.add(new Image(StyleFactory.createSolid(CABINET_EDGE))).growX().height(6f).padBottom(10f).row();
        Label name = text(title, StyleFactory.TEXT_PRIMARY, ScreenUI.TEXT_HEADING);
        name.setAlignment(Align.center);
        glass.add(name).growX().minWidth(0f).row();
        Label note = text(amount == 0 ? "Vitrine à espera da primeira conquista" : detail, StyleFactory.TEXT_SECONDARY, ScreenUI.TEXT_BODY);
        note.setAlignment(Align.center);
        glass.add(note).growX().minWidth(0f).padTop(2f);
        return glass;
    }

    private Table honoursPanel(String title, List<ClubHonours.Entry> entries, String empty) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(14f, 18f, 10f, 18f);
        panel.add(ScreenUI.createSectionTitle(game.skin, title)).left().expandX().padBottom(8f).row();
        if (entries.isEmpty()) {
            Label message = text(empty, StyleFactory.TEXT_MUTED, ScreenUI.TEXT_VALUE);
            message.setEllipsis(false);
            message.setWrap(true);
            message.setAlignment(Align.center);
            panel.add(message).growX().expandY().pad(0f, 40f, 20f, 40f);
            return panel;
        }
        Table list = new Table();
        list.top();
        int index = 0;
        for (ClubHonours.Entry entry : entries) {
            Table row = ScreenUI.createRow(index++);
            row.pad(0f, 12f, 0f, 14f);
            row.add(text(String.valueOf(entry.year), StyleFactory.GOLD, ScreenUI.TEXT_VALUE)).width(74f).left();
            row.add(text(entry.title, entry.champion ? StyleFactory.SOFT_YELLOW : StyleFactory.CREME_AGED, ScreenUI.TEXT_BODY)).width(270f).left();
            Label detail = text(entry.detail, StyleFactory.TEXT_SECONDARY, ScreenUI.TEXT_BODY);
            detail.setAlignment(Align.right);
            row.add(detail).growX().minWidth(0f);
            list.add(row).growX().height(44f).row();
        }
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Table createSquadHighlights() {

        Table panel =
            ScreenUI.createPanel();

        panel.top();
        panel.pad(10f, 12f, 10f, 12f);

        panel
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "DESTAQUES DO ELENCO"
                )
            )
            .left()
            .colspan(4)
            .padBottom(10f)
            .row();

        Table header =
            ScreenUI.createTableHeaderRow();

        addTableHeader(
            highlightSort,
            header,
            "POS",
            70f,
            Align.center
        );

        addTableHeader(
            highlightSort,
            header,
            "JOGADOR",
            250f,
            Align.left
        );

        addTableHeader(
            highlightSort,
            header,
            "OVR",
            70f,
            Align.center
        );

        addTableHeader(
            highlightSort,
            header,
            "IDADE",
            70f,
            Align.center
        );

            panel
                .add(header)
                .growX()
                .colspan(4)
                .height(38f)
                .row();

        List<Player> players =
            new ArrayList<>(
                club.getSquad()
            );

        players.sort(
            Comparator
                .comparingInt(
                    Player::getOverall
                )
                .reversed()
        );

        int limit =
            Math.min(
                12,
                players.size()
            );

        // Os destaques são sempre os mesmos; o clique só muda a ordem deles.
        players = new ArrayList<>(players.subList(0, limit));
        highlightSort.sort(players);

        for (
            int i = 0;
            i < limit;
            i++
        ) {

            Player p =
                players.get(i);

            Table row =
                ScreenUI.createRow(
                    i
                );

            Table badge =
                ScreenUI.createBadge(
                    game.skin,
                    p.getPosition(),
                    StyleFactory.getPositionColor(
                        p.getPosition()
                    )
                );

            row
                .add(badge)
                .width(70f)
                .height(30f);

            row
                .add(
                    ScreenUI.createBoldValue(
                        game.skin,
                        p.getName(),
                        Color.WHITE,
                        Align.left
                    )
                )
                .width(250f)
                .padLeft(8f);

            row
                .add(
                    ScreenUI.createBoldValue(
                        game.skin,
                        String.valueOf(
                            p.getOverall()
                        ),
                        StyleFactory.SOFT_YELLOW,
                        Align.center
                    )
                )
                .width(70f);

            row
                .add(
                    ScreenUI.createValueLabel(
                        game.skin,
                        String.valueOf(
                            p.getAge()
                        ),
                        ScreenUI.MUTED_TEXT,
                        Align.center
                    )
                )
                .width(70f);

            panel
                .add(row)
                .growX()
                .colspan(4)
                .height(42f)
                .row();
        }

        ScreenUI.alignColumns(panel, 1);
        return panel;
    }

    // =========================================================
    // HISTÓRIA
    // =========================================================

    private Table createHistoryTab() {

        ClubRecordLeaders leaders = resolveClubRecordLeaders();

        Table root =
            new Table();

        root.top();

        Table quickStats =
            new Table();

        quickStats.add(
            createBigStat(
                "JOGOS",
                String.valueOf(
                    club.getTotalGames()
                ),
                Color.WHITE
            )
        ).growX().uniformX().padRight(8f);

        quickStats.add(
            createBigStat(
                "VITÓRIAS",
                String.valueOf(
                    club.getTotalWins()
                ),
                ScreenUI.SUCCESS
            )
        ).growX().uniformX().padRight(8f);

        quickStats.add(
            createBigStat(
                "EMPATES",
                String.valueOf(
                    club.getTotalDraws()
                ),
                ScreenUI.WARNING
            )
        ).growX().uniformX().padRight(8f);

        quickStats.add(
            createBigStat(
                "DERROTAS",
                String.valueOf(
                    club.getTotalLosses()
                ),
                ScreenUI.DANGER
            )
        ).growX().uniformX();

        root
            .add(quickStats)
            .growX()
            .padBottom(12f)
            .row();

        Table lower =
            new Table();

        // =====================================================
        // RECORDES
        // =====================================================

        Table records =
            ScreenUI.createPanel();

        records.top();

        records
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "RECORDES"
                )
            )
            .left()
            .colspan(2)
            .padBottom(12f)
            .row();

        addRecord(
            records,
            "Maior invencibilidade",
            club.getMaxUnbeatenStreak() +
                " jogos"
        );

        addRecord(
            records,
            "Maior vitória",
            club.getBiggestWin()
        );

        addRecord(
            records,
            "Maior artilheiro",
            leaders.topScorerName +
                " • " +
                leaders.topScorerGoals +
                " gols"
        );

        addRecord(
            records,
            "Mais jogos",
            leaders.mostGamesName +
                " • " +
                leaders.mostGamesCount
        );

        addRecord(
            records,
            "Mais assistências",
            leaders.topAssisterName +
                " • " +
                leaders.topAssisterCount
        );

        int saldo =
            club.getGoalDifference();

        addRecord(
            records,
            "Saldo histórico",
            (saldo > 0 ? "+" : "") +
                saldo
        );

        lower
            .add(records)
            .width(430f)
            .growY()
            .padRight(12f);

        // =====================================================
        // TEMPORADAS
        // =====================================================

        Table seasons =
            ScreenUI.createPanel();

        seasons.top();

        seasons
            .add(
                ScreenUI.createSectionTitle(
                    game.skin,
                    "HISTÓRICO DE TEMPORADAS"
                )
            )
            .left()
            .padBottom(12f)
            .row();

        Table table =
            new Table();

        table.top();
        Table tableHeader =
            ScreenUI.createTableHeaderRow();

        addTableHeader(
            seasonSort,
            tableHeader,
            "ANO",
            90f,
            Align.center
        );

        addTableHeader(
            seasonSort,
            tableHeader,
            "CLASSIFICAÇÃO",
            200f,
            Align.center
        );

        addTableHeader(
            seasonSort,
            tableHeader,
            "PLAYOFFS",
            200f,
            Align.center
        );

        table
            .add(tableHeader)
            .growX()
            .height(44f)
            .row();

        int season = game.league != null ? game.league.getCurrentSeason() : club.getCurrentYear();
        List<SeasonHistory> campaigns = campaigns();
        int index = 0;
        if (campaigns.isEmpty() || campaigns.get(0).getYear() != season) {
            campaigns.add(0, new SeasonHistory(season, "Em andamento", "—"));
        }
        seasonSort.sort(campaigns);
        for (SeasonHistory history : campaigns) {
            addSeasonRow(table, history.getYear(), history.getLigaResult(), history.getCopaResult(), index++);
        }

        ScreenUI.alignColumns(table, 1, 2);
        ScrollPane scroll =
            new ScrollPane(
                table,
                game.skin
            );

        scroll.setFadeScrollBars(
            false
        );

        seasons
            .add(scroll)
            .grow();

        lower
            .add(seasons)
            .grow();

        root
            .add(lower)
            .grow()
            .row();

        return root;
    }

    /** "3º • 40 pts" vira 3; temporadas sem colocação ficam atrás de todas. */
    private static int leaguePlace(String result) {
        int end = result == null ? -1 : result.indexOf('º');
        try {
            return end <= 0 ? Integer.MAX_VALUE : Integer.parseInt(result.substring(0, end).trim());
        } catch (NumberFormatException ignored) {
            return Integer.MAX_VALUE;
        }
    }

    private static int playoffStage(String result) {
        return java.util.Arrays.asList("Fora dos playoffs", "Play-in", "Quartas de final", "Semifinal",
            "Vice-campeão", "Campeão").indexOf(result);
    }

    /** Campanhas arquivadas; carreiras antigas só têm registro de quem decidiu o título. */
    private List<SeasonHistory> campaigns() {
        List<SeasonHistory> result = new ArrayList<>(club.getSeasonHistories());
        for (ClubHonours.Entry entry : honours.finals) {
            boolean known = false;
            for (SeasonHistory history : result) known |= history.getYear() == entry.year;
            if (!known) result.add(new SeasonHistory(entry.year, "—", entry.champion ? "Campeão" : "Vice-campeão"));
        }
        result.sort(Comparator.comparingInt(SeasonHistory::getYear).reversed());
        return result;
    }

    /**
     * A aba História também precisa funcionar em saves anteriores à criação
     * dos totais individuais no Club. Neste caso, recompomos os líderes a
     * partir das temporadas já arquivadas e somamos a temporada em andamento.
     */
    private ClubRecordLeaders resolveClubRecordLeaders() {
        Map<String, PlayerRecordTotals> totalsByPlayer = new HashMap<>();
        LeagueHistory history = game.league != null ? game.league.getHistory() : null;
        boolean currentSeasonCaptured = history != null
            && history.findSeason(game.league.getCurrentSeason()) != null;

        if (history != null) {
            for (LeagueHistory.PlayerCareer career : history.getPlayerCareers()) {
                PlayerRecordTotals totals = null;
                for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
                    if (!club.getName().equals(season.getClubName())) continue;
                    if (totals == null) {
                        totals = totalsByPlayer.computeIfAbsent(career.getPlayerId(), ignored ->
                            new PlayerRecordTotals(career.getPlayerName()));
                    }
                    totals.goals += season.getGoals();
                    totals.assists += season.getAssists();
                    totals.appearances += season.getAppearances();
                }
            }
        }

        // A temporada aberta ainda não foi gravada em LeagueHistory.
        if (!currentSeasonCaptured) {
            for (Player player : club.getSquad()) {
                if (player == null) continue;
                PlayerRecordTotals totals = totalsByPlayer.computeIfAbsent(player.getId(), ignored ->
                    new PlayerRecordTotals(player.getName()));
                totals.goals += player.getSeasonGoals();
                totals.assists += player.getSeasonAssists();
                totals.appearances += player.getSeasonAppearances();
            }
        }

        ClubRecordLeaders leaders = new ClubRecordLeaders();
        for (PlayerRecordTotals totals : totalsByPlayer.values()) leaders.consider(totals);

        // Os valores persistidos pelo Club cobrem partidas recém-jogadas e
        // carreiras que tenham sido salvas sem o arquivo LeagueHistory.
        leaders.useStoredFallbacks(club);
        return leaders;
    }

    private static final class PlayerRecordTotals {
        private final String name;
        private int goals;
        private int assists;
        private int appearances;

        private PlayerRecordTotals(String name) {
            this.name = name == null || name.trim().isEmpty() ? "Sem registros" : name;
        }
    }

    private static final class ClubRecordLeaders {
        private String topScorerName = "Sem registros";
        private int topScorerGoals;
        private String topAssisterName = "Sem registros";
        private int topAssisterCount;
        private String mostGamesName = "Sem registros";
        private int mostGamesCount;

        private void consider(PlayerRecordTotals totals) {
            if (totals.goals > topScorerGoals) {
                topScorerName = totals.name;
                topScorerGoals = totals.goals;
            }
            if (totals.assists > topAssisterCount) {
                topAssisterName = totals.name;
                topAssisterCount = totals.assists;
            }
            if (totals.appearances > mostGamesCount) {
                mostGamesName = totals.name;
                mostGamesCount = totals.appearances;
            }
        }

        private void useStoredFallbacks(Club club) {
            if (club.getTopScorerGoals() > topScorerGoals) {
                topScorerName = club.getTopScorerName();
                topScorerGoals = club.getTopScorerGoals();
            }
            if (club.getTopAssisterCount() > topAssisterCount) {
                topAssisterName = club.getTopAssisterName();
                topAssisterCount = club.getTopAssisterCount();
            }
            if (club.getMostGamesCount() > mostGamesCount) {
                mostGamesName = club.getMostGamesPlayerName();
                mostGamesCount = club.getMostGamesCount();
            }
        }
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private Table createBigStat(
        String title,
        String value,
        Color valueColor
    ) {

        Table card =
            ScreenUI.createPanel();

        Label titleLabel =
            new Label(
                title,
                game.skin,
                "font-bold"
            );

        titleLabel.setFontScale(ScreenUI.TEXT_CAPTION);

        titleLabel.setColor(
            ScreenUI.MUTED_TEXT
        );

        Label valueLabel =
            new Label(
                value,
                game.skin,
                "font-title"
            );

        valueLabel.setFontScale(ScreenUI.TEXT_SUBTITLE);

        valueLabel.setColor(
            valueColor
        );

        card
            .add(titleLabel)
            .center()
            .row();

        card
            .add(valueLabel)
            .center()
            .padTop(4f);

        return card;
    }

    private Table createStarsWidget(
        float rating
    ) {
        return ScreenUI.createStarRating(starTexture, rating, 22f);
    }

    private void addInfoLine(
        Table table,
        String key,
        String value
    ) {

        table
            .add(
                ScreenUI.createSubtitle(
                    game.skin,
                    key.toUpperCase()
                )
            )
            .width(180f)
            .left()
            .padBottom(9f);

        table
            .add(
                ScreenUI.createBoldValue(
                    game.skin,
                    value != null
                        ? value
                        : "N/D",
                    Color.WHITE,
                    Align.left
                )
            )
            .left()
            .expandX()
            .padBottom(9f)
            .row();
    }

    private void addRecord(
        Table table,
        String key,
        String value
    ) {

        table
            .add(
                ScreenUI.createSubtitle(
                    game.skin,
                    key.toUpperCase()
                )
            )
            .left()
            .expandX()
            .padBottom(12f);

        table
            .add(
                ScreenUI.createBoldValue(
                    game.skin,
                    value != null
                        ? value
                        : "N/D",
                    StyleFactory.CREME_AGED,
                    Align.right
                )
            )
            .right()
            .padBottom(12f)
            .row();
    }

    private void addSeasonRow(
        Table table,
        int year,
        String league,
        String cup,
        int index
    ) {

        Table row =
            ScreenUI.createRow(
                index
            );

        row
            .add(
                ScreenUI.createBoldValue(
                    game.skin,
                    String.valueOf(
                        year
                    ),
                    StyleFactory.GOLD,
                    Align.center
                )
            )
            .width(90f);

        row
            .add(
                ScreenUI.createValueLabel(
                    game.skin,
                    league,
                    Color.WHITE,
                    Align.center
                )
            )
            .width(200f);

        row
            .add(
                ScreenUI.createValueLabel(
                    game.skin,
                    cup,
                    Color.WHITE,
                    Align.center
                )
            )
            .width(200f);

        table
            .add(row)
            .growX()
            .height(46f)
            .row();
    }

    private void addTableHeader(
        TableSort<?> sort,
        Table table,
        String text,
        float width,
        int align
    ) {

        table
            .add(
                sort.header(
                    game.skin,
                    text,
                    align,
                    this::refreshUI
                )
            )
            .width(width);
    }

    private float normalizeReputation() {

        int reputation =
            club.getReputation();

        if (
            reputation > 5
        ) {

            if (reputation >= 97) return 5f;
            if (reputation >= 94) return 4.5f;
            if (reputation >= 90) return 4f;
            if (reputation >= 88) return 3.5f;
            if (reputation >= 85) return 3f;
            if (reputation >= 82) return 2.5f;
            if (reputation >= 80) return 2f;
            return 1.5f;
        }

        return Math.max(1f, Math.min(5f, reputation));
    }

    private String formatNumber(
        long value
    ) {

        return NumberFormat
            .getInstance(
                new Locale(
                    "pt",
                    "BR"
                )
            )
            .format(
                value
            );
    }

    private String money(long value) { return Money.format(value); }

    private Texture loadTextureOrNull(
        String path
    ) {

        if (
            path == null ||
                path.trim().isEmpty()
        ) {

            return null;
        }

        try {

            if (
                Gdx.files
                    .internal(path)
                    .exists()
            ) {

                return ClubLogoAssets.load(path);
            }

        } catch (
            Exception ignored
        ) {
        }

        return null;
    }

    private void loadClubUniform() {
        try {
            String path = ClubUniformAssets.forClub(club);
            if (path == null || !Gdx.files.internal(path).exists()) return;
            uniformTexture = ClubUniformAssets.load(path);
            uniformDrawable = ClubUniformAssets.drawable(uniformTexture);
        } catch (Exception ignored) {
            uniformTexture = null;
            uniformDrawable = null;
        }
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

        if (
            logoTexture != null
        ) {
            logoTexture.dispose();
        }

        if (
            starTexture != null
        ) {
            starTexture.dispose();
        }

        if (stadiumTab != null) stadiumTab.dispose();

        if (uniformTexture != null) {
            uniformTexture.dispose();
        }
        for (Texture texture : trophyTextures.values()) texture.dispose();
        trophyTextures.clear();
    }
}
