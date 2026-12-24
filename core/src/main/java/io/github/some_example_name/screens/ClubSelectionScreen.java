package io.github.some_example_name.screens;

import io.github.some_example_name.model.Money;
import io.github.some_example_name.utils.ClubLogoAssets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.BoardObjective;
import io.github.some_example_name.model.BoardObjectiveService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubHonours;
import io.github.some_example_name.model.ClubProfile;
import io.github.some_example_name.model.LeagueExpansionService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.ManagerCareer;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Painel de escolha e apresentação das vinte franquias da WFL. */
public class ClubSelectionScreen implements Screen {
    private static final Color DIVIDER = StyleFactory.BORDER_SOFT;
    private static final float HERO_HEIGHT = 484f;
    private static final String ALL_REGIONS = "TODAS AS REGIÕES";
    private static final String BY_REPUTATION = "POR REPUTAÇÃO", BY_OVERALL = "POR OVERALL", BY_NAME = "POR NOME";
    private static final String[] DETAIL_TABS = {"O CLUBE", "ELENCO", "FINANÇAS E EQUIPE", "DIRETORIA", "RIVAIS E TAÇAS"};

    private final Main game;
    private final Stage stage;
    private final Texture starTexture;
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Drawable> uniformDrawables = new HashMap<>();
    private Club selectedClub;
    private String regionFilter = ALL_REGIONS;
    private String sortMode = BY_REPUTATION;
    private String detailTab = DETAIL_TABS[0];
    private boolean expansionCatalog;
    private final List<Club> expansionPreviews = new ArrayList<>();

    public ClubSelectionScreen(Main game) {
        this.game = game;
        stage = new Stage(new ResponsiveViewport());
        starTexture = ScreenUI.loadTintableIcon("Icons8/icons8-estrela-48.png");
        starTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        for (LeagueExpansionService.Franchise f : LeagueExpansionService.allFranchises())
            expansionPreviews.add(LeagueExpansionService.createClub(f));
        List<Club> clubs = game.league.getClubs();
        if (isJobSearch()) {
            List<ManagerCareer.JobOffer> offers = game.managerCareer.getJobOffers(game.league);
            selectedClub = offers.isEmpty() ? null : offers.get(0).getClub();
        } else {
            selectedClub = game.playerClub != null ? game.playerClub : (clubs.isEmpty() ? null : clubs.get(0));
        }
    }

    @Override public void show() { Gdx.input.setInputProcessor(stage); refreshUI(); }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        Image background = new Image(game.background);
        root.add(background);

        Table border = new Table();
        Table page = new Table();
        page.top().left().pad(15f, 18f, 15f, 18f);
        page.add(topHeader()).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(12f).row();
        Table body = new Table();
        body.add(clubBrowser()).width(560f).growY().padRight(12f);
        body.add(clubDetails()).grow();
        page.add(body).grow().padBottom(12f).row();
        page.add(footer()).growX().height(70f);
        border.add(page).grow();
        root.add(border);
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table topHeader() {
        int clubCount = expansionCatalog && selectedClub != null
            ? LeagueExpansionService.projectedClubCount(selectedClub.getStartYear())
            : game.league.getClubs().size();
        String season = expansionCatalog && selectedClub != null
            ? "ESTREIA " + selectedClub.getStartYear() : "TEMPORADA " + game.league.getCurrentSeason();
        return ScreenUI.createHeader(game.skin, isJobSearch() ? "MERCADO DE TREINADORES" : "SELEÇÃO DE CLUBE",
            season + " • " + clubCount + " FRANQUIAS");
    }

    private Table clubBrowser() {
        Table panel = new Table();
        panel.top().background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, DIVIDER)).pad(14f);

        if (!isJobSearch() && game.league.getCurrentSeason() == 1969) {
            Table tabs = new Table();
            for (final boolean expansion : new boolean[]{false, true}) {
                TextButton tab = ScreenUI.createSecondaryButton(game.skin, expansion ? "EXPANSÕES" : "FUNDADORES");
                tab.getLabel().setFontScale(ScreenUI.TEXT_BODY);
                ScreenUI.setSelected(tab, expansion == expansionCatalog);
                tab.addListener(new ClickListener() {
                    @Override public void clicked(InputEvent e, float x, float y) {
                        if (expansionCatalog == expansion) return;
                        expansionCatalog = expansion;
                        List<Club> visible = filteredClubs();
                        selectedClub = visible.isEmpty() ? null : visible.get(0);
                        refreshUI();
                    }
                });
                tabs.add(tab).growX().uniformX().height(48f).padRight(expansion ? 0f : 8f);
            }
            panel.add(tabs).growX().padBottom(10f).row();
        }

        Table filters = new Table();
        final SelectBox<String> region = ScreenUI.createSelectBox(game.skin);
        region.setItems(ALL_REGIONS, "OCIDENTAL", "ORIENTAL");
        region.setSelected(regionFilter);
        region.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                regionFilter = region.getSelected(); refreshUI();
            }
        });
        final SelectBox<String> sort = ScreenUI.createSelectBox(game.skin);
        sort.setItems(BY_REPUTATION, BY_OVERALL, BY_NAME);
        sort.setSelected(sortMode);
        sort.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                sortMode = sort.getSelected(); refreshUI();
            }
        });
        filters.add(region).growX().uniformX().height(44f).padRight(8f);
        filters.add(sort).growX().uniformX().height(44f);
        panel.add(filters).growX().padBottom(12f).row();

        List<Club> visible = filteredClubs();
        Table list = new Table();
        list.top().left();
        int previousYear = -1;
        for (Club club : visible) {
            if (expansionCatalog && club.getStartYear() != previousYear) {
                previousYear = club.getStartYear();
                list.add(bold("ESTREIA EM " + previousYear, StyleFactory.GOLD, Align.left, ScreenUI.TEXT_CAPTION))
                    .growX().height(34f).padLeft(6f).row();
            }
            list.add(clubRow(club)).growX().height(70f).padBottom(4f).row();
        }
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("club-list");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        panel.add(scroll).grow();
        return panel;
    }

    private List<Club> filteredClubs() {
        List<Club> result = new ArrayList<>();
        for (Club club : expansionCatalog ? expansionPreviews : game.league.getClubs())
            if ((ALL_REGIONS.equals(regionFilter) || regionFilter.equalsIgnoreCase(club.getConference()))
                && (!isJobSearch() || game.managerCareer.hasOfferFrom(game.league, club))) result.add(club);
        Comparator<Club> comparator;
        if (BY_NAME.equals(sortMode)) comparator = Comparator.comparing(Club::getName, String.CASE_INSENSITIVE_ORDER);
        else if (BY_OVERALL.equals(sortMode)) comparator = Comparator.comparingDouble(Club::getOverall).reversed();
        else comparator = Comparator.comparingInt(Club::getReputation).reversed();
        if (expansionCatalog) comparator = Comparator.comparingInt(Club::getStartYear).thenComparing(comparator);
        Collections.sort(result, comparator);
        return result;
    }

    private Label smallHeader(String text, int align) {
        return bold(text, StyleFactory.TEXT_MUTED, align, ScreenUI.TEXT_CAPTION);
    }

    /** Só o que ajuda a reconhecer o clube; o resto aparece ao selecioná-lo. */
    private Table clubRow(final Club club) {
        final Table row = new Table();
        final boolean selected = club == selectedClub;
        setRowBackground(row, selected, false);
        row.pad(5f, 12f, 5f, 14f).setTouchable(Touchable.enabled);
        row.add(logo(club)).size(72f).padLeft(-8f).padRight(6f);
        Table text = new Table();
        text.left();
        text.add(bold(club.getName(), selected ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY,
            Align.left, ScreenUI.TEXT_VALUE)).growX().minWidth(0f).left().row();
        ManagerCareer.JobOffer offer = isJobSearch() ? game.managerCareer.getOfferFrom(game.league, club) : null;
        text.add(bold(offer == null ? club.getCountry() : club.getCountry() + " • contrato de " + offer.getContractYears() + " anos",
            StyleFactory.TEXT_MUTED, Align.left, ScreenUI.TEXT_CAPTION)).growX().minWidth(0f).left().padTop(2f);
        row.add(text).growX().minWidth(0f).padRight(10f);
        row.add(stars(reputationStars(club.getReputation()), 17f)).right();
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) {
                if (selectedClub != club) { selectedClub = club; refreshUI(); }
            }
            @Override public void enter(InputEvent e, float x, float y, int p, Actor from) {
                setRowBackground(row, club == selectedClub, true);
            }
            @Override public void exit(InputEvent e, float x, float y, int p, Actor to) {
                setRowBackground(row, club == selectedClub, false);
            }
        });
        return row;
    }

    private void setRowBackground(Table row, boolean selected, boolean hover) {
        Color fill = selected ? StyleFactory.SELECTED : hover ? StyleFactory.PANEL_HOVER : StyleFactory.SURFACE;
        row.background(StyleFactory.createRoundedPanel(fill, selected ? StyleFactory.GOLD : fill));
    }

    private Table clubDetails() {
        Table details = new Table();
        details.top().left();
        if (selectedClub == null) { details.add(contentPanel()).grow(); return details; }
        ClubProfile profile = ClubProfile.forClub(selectedClub);
        details.add(hero(profile)).growX().height(HERO_HEIGHT).padBottom(12f).row();
        details.add(detailTabs()).growX().height(48f).padBottom(10f).row();
        Table content = contentPanel();
        content.pad(20f, 26f, 18f, 26f);
        content.add(detailContent(profile)).grow();
        details.add(content).grow();
        return details;
    }

    private Table hero(ClubProfile profile) {
        Table hero = contentPanel();
        hero.pad(18f, 20f, 18f, 24f);
        hero.add(logo(selectedClub)).size(450f).pad(-34f, -44f, -34f, -30f);

        Table main = new Table();
        main.left();
        Label name = ScreenUI.createSectionTitle(game.skin, selectedClub.getName().toUpperCase(Locale.ROOT));
        name.setFontScale(1.45f);
        name.setWrap(true);
        main.add(name).growX().left().row();
        Label tagline = bold(profile.tagline, StyleFactory.TEXT_SECONDARY, Align.left, ScreenUI.TEXT_HEADING);
        tagline.setEllipsis(false);
        tagline.setWrap(true);
        main.add(tagline).growX().left().padTop(6f).row();
        main.add(bold(profile.city + "  •  " + selectedClub.getCountry() + "  •  Conferência " + selectedClub.getConference(),
            StyleFactory.TEXT_MUTED, Align.left, ScreenUI.TEXT_BODY)).growX().minWidth(0f).left().padTop(14f).row();

        Table facts = new Table();
        facts.left();
        facts.add(heroFact("REPUTAÇÃO", stars(reputationStars(selectedClub.getReputation()), 24f))).growX().uniformX().fillY();
        facts.add(heroFact(isExpansionPreview(selectedClub) ? "ESTREIA" : "OVERALL", bold(isExpansionPreview(selectedClub)
            ? String.valueOf(selectedClub.getStartYear()) : String.valueOf(Math.round(selectedClub.getOverall())),
            StyleFactory.SOFT_YELLOW, Align.left, ScreenUI.TEXT_TITLE))).growX().uniformX().fillY();
        facts.add(heroFact("CAIXA", bold(money(selectedClub.getFinance().getBalance()),
            selectedClub.getFinance().getBalance() < 0L ? ScreenUI.DANGER : ScreenUI.SUCCESS, Align.left, ScreenUI.TEXT_HEADING)))
            .growX().uniformX().fillY();
        main.add(facts).growX().padTop(26f).row();
        Table goal = new Table();
        goal.left();
        goal.add(smallHeader("A DIRETORIA ESPERA", Align.left)).left().row();
        Label objective = bold(primaryBoardObjective(selectedClub), StyleFactory.TEXT_PRIMARY, Align.left, ScreenUI.TEXT_HEADING);
        goal.add(objective).growX().minWidth(0f).left().padTop(4f);
        main.add(goal).growX().padTop(20f);
        hero.add(main).grow().minWidth(0f).padRight(16f);
        hero.add(uniformImage()).size(440f, 470f).pad(-14f, -20f, -18f, -18f);
        return hero;
    }

    private Table heroFact(String title, Actor value) {
        Table fact = new Table();
        fact.left().add(smallHeader(title, Align.left)).left().expandX().row();
        fact.add(value).left().expandY().padTop(4f);
        return fact;
    }

    private Image uniformImage() {
        String path = ClubUniformAssets.forClub(selectedClub);
        Drawable uniform = uniformDrawables.get(path);
        if (uniform == null) {
            textureImage(path); // O cache da tela continua responsável por descartar a textura.
            uniform = ClubUniformAssets.drawable(textures.get(path));
            uniformDrawables.put(path, uniform);
        }
        Image shirt = new Image(uniform);
        shirt.setScaling(Scaling.fit);
        return shirt;
    }

    private Table detailTabs() {
        Table tabs = new Table();
        tabs.left();
        for (final String title : DETAIL_TABS) {
            TextButton tab = ScreenUI.createSecondaryButton(game.skin, title);
            tab.setName("club-tab-" + title);
            tab.getLabel().setFontScale(ScreenUI.TEXT_BODY);
            ScreenUI.setSelected(tab, title.equals(detailTab));
            tab.addListener(new ClickListener() {
                @Override public void clicked(InputEvent e, float x, float y) {
                    if (!title.equals(detailTab)) { detailTab = title; refreshUI(); }
                }
            });
            tabs.add(tab).growX().uniformX().height(46f).padRight(8f);
        }
        tabs.getCells().peek().padRight(0f);
        return tabs;
    }

    private Table detailContent(ClubProfile profile) {
        if ("ELENCO".equals(detailTab)) return squadContent();
        if ("FINANÇAS E EQUIPE".equals(detailTab)) return twoColumns(financeContent(), staffContent());
        if ("DIRETORIA".equals(detailTab)) return boardContent();
        if ("RIVAIS E TAÇAS".equals(detailTab)) return twoColumns(rivalsContent(profile), trophiesContent());
        return twoColumns(identityContent(profile), styleContent());
    }

    private Table twoColumns(Table left, Table right) {
        Table columns = new Table();
        columns.top();
        columns.add(left).grow().uniformX().top();
        columns.add(new Image(StyleFactory.createSolid(DIVIDER))).width(2f).growY().padLeft(28f).padRight(28f);
        columns.add(right).grow().uniformX().top();
        return columns;
    }

    private Table column(String title) {
        Table column = new Table();
        column.top().left();
        Label heading = ScreenUI.createSectionTitle(game.skin, title);
        heading.setFontScale(ScreenUI.TEXT_VALUE);
        column.add(heading).colspan(2).growX().left().padBottom(12f).row();
        return column;
    }

    private Label paragraph(String text) {
        Label label = bold(text, StyleFactory.TEXT_SECONDARY, Align.topLeft, ScreenUI.TEXT_VALUE);
        label.setEllipsis(false);
        label.setWrap(true);
        return label;
    }

    private Table identityContent(ClubProfile profile) {
        Table column = column("QUEM SOMOS");
        column.add(paragraph(profile.identity)).colspan(2).growX().left().padBottom(14f).row();
        valueRow(column, "Estádio", selectedClub.getStadium(), StyleFactory.CREME_AGED);
        valueRow(column, "Capacidade", String.format(new Locale("pt", "BR"), "%,d lugares", selectedClub.getStadiumCapacity()), StyleFactory.CREME_AGED);
        valueRow(column, "Na WFL desde", String.valueOf(profile.founded), StyleFactory.CREME_AGED);
        return column;
    }

    private Table styleContent() {
        Table column = column("COMO JOGAMOS");
        float attack = (selectedClub.getMentalityValue() + selectedClub.getTempo()) / 2f;
        float defense = (100f - selectedClub.getMentalityValue() + selectedClub.getPressure()) / 2f;
        float passing = Math.max(45f, (float) selectedClub.getOverall() - 10f);
        float intensity = (selectedClub.getTempo() + selectedClub.getPressure()) / 2f;
        styleRow(column, "Ataque", attack);
        styleRow(column, "Passe", passing);
        styleRow(column, "Defesa", defense);
        styleRow(column, "Intensidade", intensity);
        return column;
    }

    private void styleRow(Table column, String title, float amount) {
        Table row = new Table();
        row.add(value(title, StyleFactory.TEXT_SECONDARY, Align.left)).width(130f).left();
        Table bar = new Table();
        float filled = Math.max(4f, Math.min(100f, amount));
        bar.add(new Image(StyleFactory.createSolid(levelColor(amount)))).height(10f).width(com.badlogic.gdx.scenes.scene2d.ui.Value.percentWidth(filled / 100f, bar));
        bar.add(new Image(StyleFactory.createSolid(StyleFactory.TRACK))).height(10f).growX();
        row.add(bar).growX().padRight(16f);
        row.add(value(level(amount), levelColor(amount), Align.right)).width(120f).right();
        column.add(row).colspan(2).growX().height(44f).row();
    }

    private Table financeContent() {
        Table column = column("FINANÇAS");
        long balance = selectedClub.getFinance().getBalance();
        // Franquias futuras aparecem nos preços do ano em que estreiam.
        double prices = io.github.some_example_name.model.LeagueEconomy.projectedIndex(1969, Math.max(1969, selectedClub.getStartYear()));
        long base = Math.round(balance / prices);
        valueRow(column, "Poder econômico", base >= 60_000_000L ? "Muito forte" : base >= 40_000_000L ? "Forte"
            : base >= 10_000_000L ? "Estável" : "Apertado", base >= 10_000_000L ? ScreenUI.SUCCESS : ScreenUI.WARNING);
        valueRow(column, "Caixa", money(balance), balance < 0L ? ScreenUI.DANGER : ScreenUI.SUCCESS);
        valueRow(column, "Folha salarial", money(selectedClub.getFinance().getAnnualPayroll()), StyleFactory.CREME_AGED);
        valueRow(column, "Salary Cap", money(Math.round(io.github.some_example_name.model.ClubFinance.BASE_SALARY_CAP * prices)), StyleFactory.CREME_AGED);
        return column;
    }

    private Table staffContent() {
        Table column = column("EQUIPE TÉCNICA");
        StaffRole[] order = {StaffRole.COACH, StaffRole.SCOUT, StaffRole.DEVELOPMENT_DIRECTOR, StaffRole.FITNESS_COACH, StaffRole.DOCTOR};
        for (StaffRole role : order) {
            StaffMember member = selectedClub.getStaffMember(role);
            Table row = new Table();
            row.add(value(shortRole(role), StyleFactory.TEXT_MUTED, Align.left)).width(120f).left();
            row.add(value(member == null ? "Cargo vago" : member.getName(), StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f).left().padRight(8f);
            row.add(stars(member == null ? 0f : member.getDisplayRating(), 17f)).right();
            column.add(row).colspan(2).growX().height(42f).row();
        }
        return column;
    }

    private String shortRole(StaffRole role) {
        switch (role) {
            case COACH: return "Técnico";
            case SCOUT: return "Scout";
            case DEVELOPMENT_DIRECTOR: return "Formação";
            case FITNESS_COACH: return "Físico";
            case DOCTOR: return "Médico";
            default: return role.getLabel();
        }
    }

    private Table squadContent() {
        if (isExpansionPreview(selectedClub)) {
            Table column = column("UM CLUBE DO ZERO");
            column.add(paragraph("Você assume na off-season de " + (selectedClub.getStartYear() - 1)
                + ". O elenco nasce do Expansion Draft, da Free Agency e do Draft regular, com uma escolha na 1ª rodada e outra na 2ª."))
                .colspan(2).growX();
            return column;
        }
        Table summary = column("RAIO-X DO ELENCO");
        valueRow(summary, "Jogadores", String.valueOf(selectedClub.getSquad().size()), StyleFactory.CREME_AGED);
        valueRow(summary, "Idade média", String.format(new Locale("pt", "BR"), "%.1f anos", averageAge()), StyleFactory.CREME_AGED);
        valueRow(summary, "Overall médio", String.valueOf(Math.round(selectedClub.getOverall())), StyleFactory.SOFT_YELLOW);
        Table stars = column("PRINCIPAIS NOMES");
        for (Player player : keyPlayers()) {
            Table row = new Table();
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(66f).height(28f).padRight(14f);
            row.add(value(player.getName(), StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f).left();
            row.add(value(player.getAge() + " anos", StyleFactory.TEXT_MUTED, Align.right)).padRight(18f);
            row.add(bold(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW, Align.right, ScreenUI.TEXT_VALUE)).width(44f);
            stars.add(row).colspan(2).growX().height(42f).row();
        }
        return twoColumns(summary, stars);
    }

    private Table boardContent() {
        Table goals = column("OBJETIVOS DA TEMPORADA");
        for (BoardObjective objective : BoardObjectiveService.objectivesFor(selectedClub)) {
            Table row = new Table();
            Label title = value(objective.getTitle(), StyleFactory.CREME_AGED, Align.left);
            row.add(title).growX().minWidth(0f).left();
            row.add(value(priorityName(objective.getPriority()), priorityColor(objective.getPriority()), Align.right)).padLeft(12f);
            goals.add(row).colspan(2).growX().height(44f).row();
        }
        Table trust = column("CONFIANÇA INICIAL");
        BoardObjectiveService.Evaluation evaluation = BoardObjectiveService.evaluate(game.league, selectedClub);
        trust.add(bold(evaluation.getStatus(), confidenceColor(evaluation.getConfidence()), Align.left, ScreenUI.TEXT_HEADING))
            .colspan(2).growX().left().padBottom(12f).row();
        ManagerCareer.JobOffer offer = isJobSearch() ? game.managerCareer.getOfferFrom(game.league, selectedClub) : null;
        if (offer != null) valueRow(trust, "Contrato oferecido", offer.getContractYears() + " temporadas", StyleFactory.SOFT_YELLOW);
        trust.add(paragraph("Cumprir os objetivos críticos segura o cargo. Ignorá-los custa confiança e, no limite, o emprego.")).colspan(2).growX();
        return twoColumns(goals, trust);
    }

    private String primaryBoardObjective(Club club) {
        List<BoardObjective> objectives = BoardObjectiveService.objectivesFor(club);
        if (objectives.isEmpty()) return "Construir uma temporada competitiva";
        for (BoardObjective objective : objectives) {
            if (objective.getPriority() == BoardObjective.Priority.CRITICAL) {
                return objective.getTitle();
            }
        }
        return objectives.get(0).getTitle();
    }

    private String priorityName(BoardObjective.Priority priority) {
        if (priority == BoardObjective.Priority.CRITICAL) return "Crítico";
        return priority == BoardObjective.Priority.IMPORTANT ? "Importante" : "Desejável";
    }

    private Color priorityColor(BoardObjective.Priority priority) {
        if (priority == BoardObjective.Priority.CRITICAL) return StyleFactory.SOFT_YELLOW;
        if (priority == BoardObjective.Priority.IMPORTANT) return StyleFactory.CREME_AGED;
        return StyleFactory.TEXT_MUTED;
    }

    private Color confidenceColor(int confidence) {
        if (confidence >= 65) return ScreenUI.SUCCESS;
        if (confidence >= 45) return StyleFactory.SOFT_YELLOW;
        if (confidence >= 25) return ScreenUI.WARNING;
        return ScreenUI.DANGER;
    }

    private Table rivalsContent(ClubProfile profile) {
        Table column = column("GRANDES RIVAIS");
        if (profile.rivals.length == 0) {
            column.add(paragraph("Nenhuma rivalidade ainda. Ela vai nascer das decisões e dos jogos marcantes que o clube disputar."))
                .colspan(2).growX();
        }
        for (int i = 0; i < profile.rivals.length; i++) {
            Club rival = findClub(profile.rivals[i]);
            Table row = new Table();
            if (rival != null) row.add(logo(rival)).size(84f).pad(-6f, -12f, -6f, 4f);
            Table text = new Table();
            text.left().add(bold(profile.rivals[i], StyleFactory.CREME_AGED, Align.left, ScreenUI.TEXT_VALUE)).growX().minWidth(0f).left().row();
            text.add(value(rival == null ? "Rivalidade da WFL" : game.league.getRivalries().between(selectedClub, rival).getLabel(),
                StyleFactory.TEXT_MUTED, Align.left)).growX().minWidth(0f).left().padTop(2f);
            row.add(text).growX().minWidth(0f);
            row.add(intensityBlocks(rival == null ? Math.max(1, 5 - i) : game.league.getRivalries().level(selectedClub, rival))).right();
            column.add(row).colspan(2).growX().height(74f).row();
        }
        return column;
    }

    private Table trophiesContent() {
        ClubHonours honours = ClubHonours.of(game.league, selectedClub);
        Table column = column("NA SALA DE TROFÉUS");
        Table shelf = new Table();
        shelf.add(trophyBox("trofeus/liga.png", honours.leagues, "WFL")).growX().uniformX();
        shelf.add(trophyBox("trofeus/conferencia.png", honours.conferences, "Conferência")).growX().uniformX();
        ClubProfile before = honours.before;
        String[] names = {"mundiais", "continentais", "nacionais", "copas e regionais"}, single = {"mundial", "continental", "nacional", "copa ou regional"};
        int[] amounts = {before.worldTitles, before.continentalTitles, before.nationalTitles, before.cupTitles};
        StringBuilder earlier = new StringBuilder();
        for (int index = 0; index < names.length; index++) {
            if (amounts[index] > 0) earlier.append(earlier.length() == 0 ? "" : "  •  ").append(amounts[index]).append(' ').append((amounts[index] == 1 ? single : names)[index]);
        }
        column.add(shelf).colspan(2).growX().row();
        column.add(value("Antes da WFL", StyleFactory.SOFT_YELLOW, Align.left)).colspan(2).left().padTop(14f).row();
        Label history = value(before.hasEarlierTitles() ? earlier.toString() : "Clube novo, sem conquistas anteriores", StyleFactory.TEXT_SECONDARY, Align.left);
        history.setWrap(true);
        column.add(history).colspan(2).growX().minWidth(0f).padTop(4f);
        return column;
    }

    private Table intensityBlocks(int active) {
        Table table = new Table();
        for (int i = 0; i < 6; i++)
            table.add(new Image(StyleFactory.createSolid(i < active ? StyleFactory.DANGER : StyleFactory.TRACK)))
                .width(16f).height(10f).padRight(3f);
        return table;
    }

    private Table trophyBox(String path, int amount, String text) {
        Table box = new Table();
        Image cup = textureImage(path);
        if (amount == 0) cup.setColor(1f, 1f, 1f, 0.25f);
        box.add(cup).size(100f, 125f).padRight(10f);
        Table label = new Table();
        label.add(bold(String.valueOf(amount), amount == 0 ? StyleFactory.TEXT_MUTED : StyleFactory.SOFT_YELLOW, Align.left, 1f)).left().row();
        label.add(value(text, StyleFactory.TEXT_SECONDARY, Align.left)).left();
        box.add(label);
        return box;
    }

    private Table contentPanel() {
        Table panel = new Table();
        panel.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, DIVIDER));
        return panel;
    }

    private Image line() { return new Image(StyleFactory.createSolid(DIVIDER)); }

    private void valueRow(Table panel, String title, String data, Color color) {
        panel.add(value(title, StyleFactory.TEXT_SECONDARY, Align.left)).left().height(44f).padRight(12f);
        panel.add(value(data, color, Align.right)).growX().minWidth(0f).right().height(44f).row();
    }

    private Label value(String text, Color color, int align) { return bold(text, color, align, ScreenUI.TEXT_VALUE); }

    private Label bold(String text, Color color, int align, float scale) {
        Label label = ScreenUI.createBoldValue(game.skin, text, color, align);
        label.setFontScale(scale);
        label.setEllipsis(true);
        return label;
    }

    private Table footer() {
        Table footer = new Table();
        footer.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, DIVIDER)).pad(7f, 12f, 7f, 12f);
        TextButton back = ScreenUI.createInteractiveButton("<  VOLTAR", game.skin);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) {
                game.setScreen(isJobSearch() ? new UnemployedScreen(game) : new MenuScreen(game));
            }
        });
        footer.add(back).width(205f).height(49f).left().expandX();
        TextButton rules = ScreenUI.createInteractiveButton("REGRAS DA WFL", game.skin);
        rules.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { showLeagueRules(); }
        });
        footer.add(rules).width(230f).height(49f).padRight(12f);
        TextButton start = ScreenUI.createPrimaryButton(game.skin, isJobSearch() ? "ASSUMIR FRANQUIA  >" : "INICIAR CARREIRA  >");
        start.setDisabled(selectedClub == null);
        start.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { if (selectedClub != null) showConfirmation(); }
        });
        footer.add(start).width(350f).height(52f);
        return footer;
    }

    private void showLeagueRules() {
        LeagueRulesDialog.show(stage, game);
    }

    private void showConfirmation() {
        final Club choice = selectedClub;
        if (choice == null) return;

        ClubProfile profile = ClubProfile.forClub(choice);
        final Table overlay = new Table();
        overlay.setFillParent(true);
        overlay.setTouchable(Touchable.enabled);
        overlay.background(StyleFactory.createSolid(new Color(0f, 0.015f, 0.009f, 0.72f)));
        // Impede que um clique no fundo acione elementos da seleção de clubes.
        overlay.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { event.stop(); }
        });

        Table modal = new Table();
        modal.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE, StyleFactory.GOLD));
        modal.pad(24f, 30f, 24f, 30f);

        Table heading = new Table();
        heading.add(line()).growX().height(1f).padRight(14f);
        Label headingLabel = ScreenUI.createSectionTitle(
            game.skin,
            isJobSearch() ? "CONFIRMAR NOVO CARGO" : "CONFIRMAR FRANQUIA"
        );
        headingLabel.setFontScale(ScreenUI.TEXT_HEADING);
        headingLabel.setAlignment(Align.center);
        heading.add(headingLabel).center();
        heading.add(line()).growX().height(1f).padLeft(14f);
        modal.add(heading).growX().height(38f).padBottom(18f).row();

        Table identity = new Table();
        Table crest = new Table();
        crest.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, DIVIDER));
        crest.add(logo(choice)).size(128f);
        identity.add(crest).size(146f).padRight(24f);

        Table copy = new Table();
        copy.left();
        Label clubName = ScreenUI.createBoldValue(
            game.skin,
            choice.getName().toUpperCase(),
            StyleFactory.TEXT_PRIMARY,
            Align.left
        );
        clubName.setFontScale(ScreenUI.TEXT_TITLE);
        clubName.setEllipsis(true);
        copy.add(clubName).growX().left().row();
        Label tagline = ScreenUI.createSubtitle(game.skin, profile.tagline);
        tagline.setColor(StyleFactory.TEXT_SECONDARY);
        tagline.setFontScale(ScreenUI.TEXT_BODY);
        tagline.setWrap(true);
        copy.add(tagline).width(405f).left().padTop(8f);
        identity.add(copy).growX().left();
        modal.add(identity).growX().height(150f).padBottom(17f).row();

        Table facts = new Table();
        facts.add(confirmationFact("REGIÃO", countryCode(choice.getCountry()) + " • " + choice.getConference()))
            .width(180f).height(72f).padRight(10f);
        facts.add(confirmationFact("REPUTAÇÃO", reputationLabel(choice.getReputation())))
            .width(180f).height(72f).padRight(10f);
        facts.add(confirmationFact("OBJETIVO INICIAL", confirmationObjective(choice)))
            .width(190f).height(72f);
        modal.add(facts).growX().padBottom(18f).row();

        modal.add(line()).growX().height(1f).padBottom(16f).row();
        Label question = ScreenUI.createValueLabel(
            game.skin,
            isJobSearch()
                ? "Deseja assumir o comando desta franquia?"
                : isExpansionPreview(choice) ? "Simular 1969 - " + (choice.getStartYear() - 1)
                    + " e assumir na off-season?" : "Deseja iniciar sua carreira com esta franquia?",
            StyleFactory.TEXT_PRIMARY,
            Align.center
        );
        question.setFontScale(ScreenUI.TEXT_VALUE);
        modal.add(question).center().padBottom(18f).row();

        Table actions = new Table();
        TextButton back = ScreenUI.createSecondaryButton(game.skin, "VOLTAR");
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { overlay.remove(); }
        });
        actions.add(back).width(185f).height(54f).padRight(16f);

        TextButton confirm = ScreenUI.createPrimaryButton(
            game.skin,
            isJobSearch() ? "CONFIRMAR NOVO CARGO" : "CONFIRMAR E INICIAR"
        );
        confirm.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) {
                overlay.remove();
                if (isExpansionPreview(choice)) {
                    game.setScreen(new ExpansionCareerLoadingScreen(game, choice.getName()));
                    return;
                }
                game.selectPlayerClub(choice);
                game.setScreen(
                    "OFFSEASON".equals(game.league.getCurrentStage())
                        ? new OffSeasonScreen(game, choice)
                        : new ClubManagementScreen(game, choice)
                );
            }
        });
        actions.add(confirm).width(315f).height(54f);
        modal.add(actions).center();

        overlay.add(modal).width(650f).height(480f);
        stage.addActor(overlay);
    }

    private Table confirmationFact(String title, String data) {
        Table fact = new Table();
        fact.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, DIVIDER));
        fact.pad(9f, 12f, 9f, 12f);
        Label titleLabel = smallHeader(title, Align.left);
        titleLabel.setColor(StyleFactory.GOLD);
        fact.add(titleLabel).growX().left().row();
        Label valueLabel = bold(data, StyleFactory.TEXT_PRIMARY, Align.left, ScreenUI.TEXT_CAPTION);
        valueLabel.setEllipsis(false);
        valueLabel.setWrap(true);
        fact.add(valueLabel).growX().left().padTop(5f);
        return fact;
    }

    private String reputationLabel(int reputation) {
        if (reputation >= 94) return "Mundial";
        if (reputation >= 88) return "Alta";
        if (reputation >= 80) return "Tradicional";
        return "Em crescimento";
    }

    private String confirmationObjective(Club club) {
        String objective = primaryBoardObjective(club);
        String normalized = objective.toLowerCase(Locale.ROOT);
        if (normalized.contains("campe")) return "Ser campeão";
        if (normalized.contains("final")) return "Disputar a final";
        if (normalized.contains("playoff")) return "Playoffs";
        return ScreenUI.shorten(objective, 28);
    }

    private boolean isExpansionPreview(Club club) {
        return club != null && expansionPreviews.contains(club);
    }

    private boolean isJobSearch() {
        return game.playerClub == null
            && game.managerCareer.isUnemployed()
            && !game.managerCareer.getHistory().isEmpty();
    }

    private Table stars(float rating, float size) {
        return ScreenUI.createStarRating(starTexture, rating, size);
    }

    private float reputationStars(int rep) {
        if (rep >= 97) return 5f;
        if (rep >= 94) return 4.5f;
        if (rep >= 90) return 4f;
        if (rep >= 88) return 3.5f;
        if (rep >= 85) return 3f;
        if (rep >= 82) return 2.5f;
        if (rep >= 80) return 2f;
        return 1.5f;
    }

    private List<Player> keyPlayers() {
        List<Player> result = new ArrayList<>(selectedClub.getSquad());
        Collections.sort(result, Comparator.comparingInt(Player::getOverall).reversed());
        return result.subList(0, Math.min(5, result.size()));
    }

    private double averageAge() {
        return selectedClub.getSquad().stream().mapToInt(Player::getAge).average().orElse(0d);
    }

    private Club findClub(String name) {
        for (Club club : game.league.getClubs()) if (club.getName().equals(name)) return club;
        return null;
    }

    private Image logo(Club club) {
        return club == null || club.getLogoPath() == null || !Gdx.files.internal(club.getLogoPath()).exists()
            ? new Image(StyleFactory.createSolid(StyleFactory.SURFACE_ACTIVE)) : textureImage(club.getLogoPath(), true);
    }

    private Image textureImage(String path) {
        return textureImage(path, false);
    }

    private Image textureImage(String path, boolean clubLogo) {
        String cacheKey = clubLogo ? "logo:" + path : path;
        Texture texture = textures.get(cacheKey);
        if (texture == null) {
            texture = clubLogo ? ClubLogoAssets.load(path) : new Texture(Gdx.files.internal(path), true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            textures.put(cacheKey, texture);
        }
        Image image = new Image(new TextureRegionDrawable(new TextureRegion(texture)));
        image.setScaling(Scaling.fit);
        return image;
    }

    private String countryCode(String country) {
        if (country == null) return "WFL";
        switch (country) {
            case "Brasil": return "BRA"; case "Itália": return "ITA"; case "Alemanha": return "ALE";
            case "Inglaterra": return "ING"; case "Holanda": return "HOL"; case "Espanha": return "ESP";
            case "Hungria": return "HUN"; case "Portugal": return "POR"; case "Argentina": return "ARG";
            case "Uruguai": return "URU"; case "França": return "FRA"; case "Irlanda do Norte": return "NIR";
            case "Japão": return "JPN"; case "Coreia do Sul": return "KOR"; case "Irã": return "IRN";
            case "Iraque": return "IRQ"; case "Israel": return "ISR";
            default: return country.substring(0, Math.min(3, country.length())).toUpperCase();
        }
    }

    private String money(long value) { return Money.format(value); }

    private String level(float v) { return v >= 70f ? "ALTO" : v >= 58f ? "MÉDIO-ALTO" : v >= 42f ? "MÉDIO" : "BAIXO"; }
    private Color levelColor(float v) { return v >= 70f ? ScreenUI.SUCCESS : v >= 58f ? StyleFactory.SOFT_YELLOW : v >= 42f ? ScreenUI.WARNING : ScreenUI.DANGER; }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0, 0, 0, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw();
    }
    @Override public void resize(int w, int h) { stage.getViewport().update(w, h, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() {
        stage.dispose(); starTexture.dispose();
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
    }
}
