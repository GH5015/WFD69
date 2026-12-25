package io.github.some_example_name.screens;

import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.Money;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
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

import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.DraftPickEvaluator;
import io.github.some_example_name.model.DraftOrderService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.model.PlayerPotentialDisplay;
import io.github.some_example_name.model.SmartTradeEvaluator;
import io.github.some_example_name.model.TradeValueBreakdown;
import io.github.some_example_name.model.TradeFinderService;
import io.github.some_example_name.model.TradeMarketSearchEvaluator;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRosterImpactEvaluator;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.PlayerDetailsDialog;
import io.github.some_example_name.utils.InfoTooltips;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Catálogo global de jogadores contratados disponível no Mercado de Trocas. */
public class TradePlayerSearchScreen implements Screen {
    private final Main game;
    private final Club userClub;
    private final Stage stage;

    private String query = "";
    private String positionFilter = "TODOS";
    private final TableSort<Player> playerSort = new TableSort<Player>()
        .column("POS", TableSort.POSITION)
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("CLUBE", Comparator.comparing((Player player) -> player.getCurrentClub().getName()))
        .column("ID", Comparator.comparingInt(Player::getAge))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("POT", Comparator.comparingDouble(this::shownPotential))
        .column("SALÁRIO", Comparator.comparingLong(Player::getAnnualSalary))
        .column("CONTR.", Comparator.comparingInt(Player::getContractEndYear))
        .column("ENC", Comparator.comparingInt(this::fitScore))
        .column("MERCADO", Comparator.comparingInt(this::availabilityScore))
        .column("VAL", Comparator.comparingLong(this::perceivedValue))
        .startWith("ENC", false);
    private final TableSort<DraftPick> pickSort = new TableSort<DraftPick>()
        .column("RODADA", Comparator.comparingInt(DraftPick::getRound))
        .column("ANO", Comparator.comparingInt(DraftPick::getYear))
        .column("DONO ATUAL", Comparator.comparing((DraftPick pick) -> clubName(pick.getCurrentOwner())))
        .column("ORIGEM", Comparator.comparing((DraftPick pick) -> clubName(pick.getOriginalOwner())))
        .column("PROJEÇÃO", Comparator.comparingInt(DraftPick::getProjectedOverallPosition))
        .column("CERTEZA", Comparator.comparingDouble(DraftPick::getProjectedPositionConfidence))
        .column("VALOR", Comparator.comparingLong(this::perceivedPickValue))
        .startWith("VALOR", false);
    private String ownerScope = "LIGA";
    private String assetType = "JOGADORES";
    private String marketProfile = "TODOS";
    private Player selected;
    private DraftPick selectedPick;
    private TextField searchField;
    /** Ativos juntados para uma busca só: os seus são oferecidos, os do outro clube são o alvo. */
    private final List<Player> packagePlayers = new ArrayList<>();
    private final List<DraftPick> packagePicks = new ArrayList<>();

    public TradePlayerSearchScreen(Main game, Club userClub) {
        this.game = game;
        this.userClub = userClub;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        DraftOrderService.refreshAllPickProjections(game.league);
        List<Player> players = filteredPlayers();
        List<DraftPick> picks = filteredPicks();
        packagePlayers.removeIf(player -> player.getCurrentClub() == null || !player.getCurrentClub().getSquad().contains(player));
        packagePicks.removeIf(pick -> pick.getCurrentOwner() == null || !pick.isAvailableForTrade(game.league));
        if ("JOGADORES".equals(assetType)) {
            if (selected == null || !players.contains(selected)) {
                selected = players.isEmpty() ? null : players.get(0);
            }
            selectedPick = null;
        } else {
            if (selectedPick == null || !picks.contains(selectedPick)) {
                selectedPick = picks.isEmpty() ? null : picks.get(0);
            }
            selected = null;
        }

        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);

        Image background = new Image(game.background);
        background.setFillParent(true);
        root.add(background);

        Table page = ScreenUI.createPage(true);

        page.add(ScreenUI.createHeader(
            game.skin,
            "BUSCA DE TROCAS",
            "JOGADORES".equals(assetType) ? "JOGADORES DA LIGA" : "PICKS DO DRAFT"
        )).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(8f).row();

        page.add(createControls()).growX().height(76f).padBottom(7f).row();

        Table body = new Table();
        body.add("JOGADORES".equals(assetType) ? createResultsPanel(players) : createPickResultsPanel(picks))
            .grow().minHeight(0f).padRight(8f);
        body.add(createSelectedPanel()).width(470f).growY().minHeight(0f);
        page.add(body).grow().minHeight(0f).padBottom(7f).row();

        if (packageSize() > 0) page.add(createPackageBar()).growX().height(94f).padBottom(7f).row();

        Table footer = new Table();
        footer.background(StyleFactory.createRoundedPanel(
            StyleFactory.SURFACE,
            StyleFactory.BORDER_SOFT
        ));
        footer.pad(4f, 12f, 4f, 12f);
        TextButton back = ScreenUI.createInteractiveButton("← VOLTAR AO MERCADO", game.skin);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new TradeHubScreen(game, userClub));
            }
        });
        TextButton central = ScreenUI.createInteractiveButton("MONTAR PROPOSTA", game.skin);
        central.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                TradeOffer started = packageOffer();
                game.setScreen(started == null ? new TradeScreen(game, userClub) : new TradeScreen(game, userClub, started));
            }
        });
        footer.add(back).width(275f).height(42f).left();
        footer.add().expandX();
        footer.add(ScreenUI.createSubtitle(game.skin, "Use + para juntar até " + TradeOffer.MAX_ASSETS_PER_SIDE + " ativos de cada lado em uma busca")).center();
        footer.add().expandX();
        footer.add(central).width(310f).height(42f).right();
        page.add(footer).growX().height(52f);

        root.add(page);
        NavigationDrawer.attach(stage, game, userClub, "TROCAS");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    // =========================================================
    // VÁRIOS ATIVOS EM UMA BUSCA
    // =========================================================

    private int packageSize() { return packagePlayers.size() + packagePicks.size(); }

    private static Club owner(Object asset) {
        return asset instanceof Player ? ((Player) asset).getCurrentClub() : ((DraftPick) asset).getCurrentOwner();
    }

    private List<Object> packageSide(boolean mine) {
        List<Object> side = new ArrayList<>(packagePlayers);
        side.addAll(packagePicks);
        side.removeIf(asset -> (owner(asset) == userClub) != mine);
        return side;
    }

    private Club packageTarget() {
        List<Object> wanted = packageSide(false);
        return wanted.isEmpty() ? null : owner(wanted.get(0));
    }

    private boolean isInPackage(Object asset) { return packagePlayers.contains(asset) || packagePicks.contains(asset); }

    /** Por que o ativo não pode entrar na busca conjunta; null quando pode. */
    private String packageBlock(Object asset) {
        boolean available = asset instanceof Player ? canSearchTrade((Player) asset) : canSearchTrade((DraftPick) asset);
        if (!available) return "Este ativo não pode ser negociado agora";
        boolean mine = owner(asset) == userClub;
        Club target = packageTarget();
        if (!mine && target != null && target != owner(asset)) return "Uma troca envolve só dois clubes; você já procura ativos do " + target.getName();
        if (packageSide(mine).size() >= TradeOffer.MAX_ASSETS_PER_SIDE) return "Cada lado aceita até " + TradeOffer.MAX_ASSETS_PER_SIDE + " ativos";
        return null;
    }

    private void togglePackage(Object asset) {
        if (isInPackage(asset)) {
            packagePlayers.remove(asset);
            packagePicks.remove(asset);
        } else if (packageBlock(asset) == null) {
            if (asset instanceof Player) packagePlayers.add((Player) asset);
            else packagePicks.add((DraftPick) asset);
        }
        refreshUI();
    }

    /** Botão no fim de cada linha: junta o ativo à busca ou o tira dela. */
    private TextButton packageToggle(final Object asset) {
        boolean inside = isInPackage(asset);
        String block = inside ? null : packageBlock(asset);
        TextButton toggle = inside ? ScreenUI.createPrimaryButton(game.skin, "−") : ScreenUI.createSecondaryButton(game.skin, "+");
        toggle.setName("package-toggle");
        toggle.getLabel().setFontScale(ScreenUI.TEXT_HEADING);
        toggle.setDisabled(block != null);
        toggle.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                event.stop();
                togglePackage(asset);
            }
        });
        InfoTooltips.attach(toggle, game.skin, inside ? "Tirar da busca conjunta" : "Juntar à busca", block);
        return toggle;
    }

    /** O mesmo na ficha do ativo selecionado, com o motivo quando não dá. */
    private void addPackageAction(Table panel, final Object asset) {
        boolean inside = isInPackage(asset);
        String block = inside ? null : packageBlock(asset);
        Club target = packageTarget();
        String text = inside ? "−  TIRAR DA BUSCA CONJUNTA" : block == null ? "+  JUNTAR A OUTROS ATIVOS"
            : target != null && owner(asset) != userClub && owner(asset) != target ? "VOCÊ JÁ PROCURA EM OUTRO CLUBE"
            : packageSide(owner(asset) == userClub).size() >= TradeOffer.MAX_ASSETS_PER_SIDE
            ? "LIMITE DE " + TradeOffer.MAX_ASSETS_PER_SIDE + " ATIVOS ATINGIDO" : "INDISPONÍVEL PARA TROCA";
        TextButton join = ScreenUI.createSecondaryButton(game.skin, text);
        join.setName("package-join");
        join.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        join.setDisabled(block != null);
        if (block != null) InfoTooltips.attach(join, game.skin, block, null);
        join.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { togglePackage(asset); }
        });
        panel.add(join).growX().height(39f).padBottom(5f).row();
    }

    private Table createPackageBar() {
        Table bar = ScreenUI.createPanel();
        bar.setName("package-bar");
        bar.pad(7f, 12f, 7f, 10f);
        Club target = packageTarget();
        bar.add(createPackageSide("VOCÊ OFERECE", packageSide(true), "Junte ativos do seu clube")).grow().uniformX().minWidth(0f).padRight(12f);
        bar.add(createPackageSide(target == null ? "VOCÊ PROCURA" : "VOCÊ PROCURA  •  " + target.getName(), packageSide(false),
            "Qualquer clube interessado")).grow().uniformX().minWidth(0f).padRight(12f);

        Table actions = new Table();
        TextButton find = ScreenUI.createPrimaryButton(game.skin,
            packageSize() == 1 ? "BUSCAR COM 1 ATIVO" : "BUSCAR COM " + packageSize() + " ATIVOS");
        find.setName("package-search");
        find.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        find.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { showPackageResults(); }
        });
        actions.add(find).growX().height(42f).colspan(2).padBottom(5f).row();
        TextButton sameClub = controlButton("SÓ ESTE CLUBE", () -> {
            ownerScope = "LIGA";
            query = packageTarget().getName();
            orderByRelevance();
            refreshUI();
        });
        sameClub.setDisabled(target == null);
        sameClub.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        InfoTooltips.attach(sameClub, game.skin, target == null ? "Escolha antes um ativo de outro clube" : "Ver só os ativos do " + target.getName(), null);
        TextButton clear = controlButton("LIMPAR", () -> {
            packagePlayers.clear();
            packagePicks.clear();
            refreshUI();
        });
        clear.setName("package-clear");
        clear.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        actions.add(sameClub).growX().uniformX().height(29f).padRight(5f);
        actions.add(clear).growX().uniformX().height(29f);
        bar.add(actions).width(290f).growY();
        return bar;
    }

    private Table createPackageSide(String title, List<Object> assets, String hint) {
        Table side = new Table();
        side.top().left();
        Label heading = ScreenUI.createSubtitle(game.skin, title);
        heading.setEllipsis(true);
        side.add(heading).growX().minWidth(0f).left().padBottom(5f).row();
        Table chips = new Table();
        chips.left();
        for (int index = 0; index < TradeOffer.MAX_ASSETS_PER_SIDE; index++) {
            if (index >= assets.size()) {
                if (!assets.isEmpty()) chips.add().growX().uniformX().minWidth(0f).padRight(5f);
                continue;
            }
            final Object asset = assets.get(index);
            TextButton chip = controlButton(chipText(asset) + "  ×", () -> togglePackage(asset));
            chip.setName("package-chip");
            chip.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            chip.getLabel().setEllipsis(true);
            InfoTooltips.attach(chip, game.skin, asset instanceof Player ? ((Player) asset).getName() : pickLabel((DraftPick) asset), "Clique para tirar");
            chips.add(chip).growX().uniformX().minWidth(0f).height(40f).padRight(5f);
        }
        if (assets.isEmpty()) chips.add(ScreenUI.createValueLabel(game.skin, hint, ScreenUI.MUTED_TEXT, Align.left)).height(40f).left();
        side.add(chips).growX().minWidth(0f);
        return side;
    }

    /** Sobrenome e força, ou rodada e ano: o bastante para reconhecer em pouco espaço. */
    private static String chipText(Object asset) {
        if (asset instanceof DraftPick) return ((DraftPick) asset).getRound() + "ª " + ((DraftPick) asset).getYear();
        String name = ((Player) asset).getName().trim();
        return name.substring(name.lastIndexOf(' ') + 1) + " " + ((Player) asset).getOverall();
    }

    /** Leva os ativos juntados à montagem manual; sem alvo não há com quem negociar ainda. */
    private TradeOffer packageOffer() {
        Club target = packageTarget();
        if (target == null) return null;
        TradeOffer offer = new TradeOffer(userClub, target);
        for (Player player : packagePlayers) {
            if (player.getCurrentClub() == userClub) offer.addPlayerToGive(player);
            else offer.addPlayerToReceive(player);
        }
        for (DraftPick pick : packagePicks) {
            if (pick.getCurrentOwner() == userClub) offer.addPickToGive(pick);
            else offer.addPickToReceive(pick);
        }
        return offer;
    }

    private void showPackageResults() {
        final List<Player> players = new ArrayList<>(packagePlayers);
        final List<DraftPick> picks = new ArrayList<>(packagePicks);
        search(() -> TradeFinderService.findForPackage(game.league, userClub, players, picks), this::createFinderPackage);
    }

    private void search(java.util.function.Supplier<List<TradeFinderService.Result>> finder, java.util.function.Supplier<Table> asked) {
        TradeSearchDialog.run(stage, game, userClub, "BUSCANDO TROCAS", false, finder,
            results -> showFinderResults(results == null ? new ArrayList<>() : results, asked.get()));
    }

    private Table createFinderPackage() {
        Table panel = ScreenUI.createSubtlePanel();
        panel.pad(10f, 14f, 10f, 14f);
        for (boolean mine : new boolean[]{true, false}) {
            List<Object> assets = packageSide(mine);
            if (assets.isEmpty()) continue;
            StringBuilder names = new StringBuilder();
            for (Object asset : assets) names.append(names.length() == 0 ? "" : "  +  ").append(chipText(asset));
            Table side = new Table();
            side.add(ScreenUI.createSubtitle(game.skin, mine ? "VOCÊ OFERECE" : "VOCÊ PROCURA")).left().row();
            Label label = value(names.toString(), StyleFactory.SOFT_YELLOW, Align.left);
            label.setFontScale(ScreenUI.TEXT_VALUE);
            side.add(label).growX().minWidth(0f).padTop(3f);
            panel.add(side).growX().uniformX().minWidth(0f).padRight(20f);
        }
        return panel;
    }

    /** Uma linha só: o que procurar, onde, e como ordenar. */
    private Table createControls() {
        boolean players = "JOGADORES".equals(assetType);
        Table line = ScreenUI.createPanel();
        line.pad(8f, 10f, 8f, 10f);

        line.add(select("PROCURAR", players ? "JOGADORES" : "PICKS DO DRAFT",
            new String[]{"JOGADORES", "PICKS DO DRAFT"}, value -> {
                assetType = "JOGADORES".equals(value) ? "JOGADORES" : "PICKS";
                orderByRelevance();
                query = "";
            })).width(205f).height(56f).padRight(8f);

        Table searchBox = new Table();
        searchBox.add(controlLabel("BUSCA")).colspan(2).left().row();
        searchField = new TextField(query, game.skin);
        searchField.setMessageText(players ? "Nome, clube, país ou posição..." : "Clube de origem ou ano...");
        searchField.setTextFieldListener((field, character) -> {
            if (character == '\r' || character == '\n') applySearch();
        });
        searchBox.add(searchField).growX().minWidth(0f).height(34f).padTop(2f).padRight(4f);
        searchBox.add(controlButton("BUSCAR", this::applySearch)).width(100f).height(34f).padTop(2f);
        line.add(searchBox).growX().minWidth(0f).height(56f).padRight(10f);

        line.add(select("ONDE", "LIGA".equals(ownerScope) ? "OUTROS CLUBES" : "MEU CLUBE",
            new String[]{"OUTROS CLUBES", "MEU CLUBE"},
            value -> ownerScope = "MEU CLUBE".equals(value) ? "MEUS" : "LIGA")).width(195f).height(56f).padRight(8f);
        if (players) {
            line.add(select("POSIÇÃO", positionFilter, new String[]{"TODOS", "GK", "DEF", "MEI", "ATA"},
                value -> positionFilter = value)).width(130f).height(56f).padRight(8f);
            line.add(select("PERFIL", marketProfile,
                new String[]{"TODOS", "ENCAIXE", "NEGOCIÁVEIS", "OPORTUNIDADES", "JOVENS", "EXPIRANDO"},
                value -> marketProfile = value)).width(195f).height(56f).padRight(8f);
        }
        if (!query.isEmpty() || !"TODOS".equals(positionFilter) || !"TODOS".equals(marketProfile)) {
            line.add(controlButton("LIMPAR", () -> {
                query = "";
                orderByRelevance();
                positionFilter = "TODOS";
                marketProfile = "TODOS";
                refreshUI();
            })).width(100f).height(34f).bottom().padLeft(8f);
        }
        return line;
    }

    private void applySearch() {
        query = searchField.getText().trim();
        orderByRelevance();
        refreshUI();
    }

    /** Uma busca por texto abre pelos nomes mais parecidos; sem ela, vale o encaixe. */
    private void orderByRelevance() {
        playerSort.select(query.isEmpty() ? "ENC" : null, false);
    }

    private double shownPotential(Player player) {
        return TableSort.shownRating(PlayerPotentialDisplay.forViewer(player, userClub));
    }

    private static String clubName(Club club) { return club == null ? "" : club.getName(); }

    private Label controlLabel(String text) {
        Label label = ScreenUI.createSubtitle(game.skin, text);
        label.setFontScale(ScreenUI.TEXT_BODY);
        return label;
    }

    private TextButton controlButton(String text, Runnable action) {
        TextButton button = ScreenUI.createSecondaryButton(game.skin, text);
        button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        return button;
    }

    private Table select(String title, String selectedValue, String[] options, java.util.function.Consumer<String> handler) {
        Table box = new Table();
        box.add(controlLabel(title)).left().row();
        SelectBox<String> select = ScreenUI.createSelectBox(game.skin);
        select.setItems(options);
        select.setSelected(selectedValue);
        select.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                handler.accept(select.getSelected());
                refreshUI();
            }
        });
        box.add(select).growX().minWidth(0f).height(34f).padTop(2f);
        return box;
    }

    private Table createResultsPanel(List<Player> players) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(8f, 12f, 8f, 12f);
        Table heading = new Table();
        Label icon = ScreenUI.createBoldValue(game.skin, "●", StyleFactory.YELLOW_TITLE, Align.center);
        icon.setFontScale(ScreenUI.TEXT_BODY);
        heading.add(icon).width(30f).padRight(5f);
        heading.add(ScreenUI.createSectionTitle(game.skin, "JOGADORES ENCONTRADOS")).left();
        heading.add().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, players.size() + (players.size() == 1 ? " RESULTADO" : " RESULTADOS"))).right();
        panel.add(heading).growX().padBottom(7f).row();

        Table list = new Table();
        list.top();
        Table header = ScreenUI.createTableHeaderRow();
        addHeader(playerSort, header, "POS", 60f, Align.center);
        addHeader(playerSort, header, "JOGADOR", 200f, Align.left);
        addHeader(playerSort, header, "CLUBE", 172f, Align.left);
        addHeader(playerSort, header, "ID", 40f, Align.center);
        addHeader(playerSort, header, "OVR", 52f, Align.center);
        addHeader(playerSort, header, "POT", 52f, Align.center);
        addHeader(playerSort, header, "SALÁRIO", 86f, Align.center);
        addHeader(playerSort, header, "CONTR.", 72f, Align.center);
        addHeader(playerSort, header, "ENC", 60f, Align.center, fitTooltip(null));
        addHeader(playerSort, header, "MERCADO", 116f, Align.center, availabilityTooltip(null));
        addHeader(playerSort, header, "VAL", 76f, Align.center, valueTooltip(null));
        addHeader(playerSort, header, "", 48f, Align.center);
        list.add(header).growX().height(38f).row();

        if (players.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(
                game.skin,
                "Nenhum jogador corresponde aos filtros atuais."
            );
            empty.setAlignment(Align.center);
            list.add(empty).growX().pad(42f).row();
        } else {
            int index = 0;
            for (final Player player : players) {
                list.add(createPlayerRow(player, index++)).growX().height(64f).padBottom(3f).row();
            }
        }

        ScreenUI.alignColumns(list, 1, 2);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("trade-finder-player-results");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Table createPlayerRow(final Player player, int index) {
        Table row = ScreenUI.createRow(index);
        if (player == selected) {
            row.background(StyleFactory.createRoundedPanel(
                new Color(.18f, .15f, .035f, .97f),
                StyleFactory.GOLD
            ));
        }

        row.add(ScreenUI.createBadge(
            game.skin,
            player.getPosition(),
            StyleFactory.getPositionColor(player.getPosition())
        )).width(56f).height(28f).padLeft(4f);
        row.add(createPlayerIdentity(player)).width(200f).padLeft(8f);
        row.add(createClubIdentity(player.getCurrentClub())).width(172f).padLeft(6f);
        row.add(value(String.valueOf(player.getAge()), ScreenUI.MUTED_TEXT, Align.center)).width(40f);
        Label overall = value(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW, Align.center);
        overall.setFontScale(ScreenUI.TEXT_HEADING);
        row.add(overall).width(52f);
        row.add(value(PlayerPotentialDisplay.forViewer(player, userClub), ScreenUI.SUCCESS, Align.center)).width(52f);
        row.add(value(formatMoney(player.getAnnualSalary()).replace("WFL$ ", ""), Color.WHITE, Align.center)).width(86f);
        row.add(value(contractText(player), contractColor(player), Align.center)).width(72f);
        int fit = fitScore(player);
        row.add(InfoTooltips.attach(meter(fit, 100, String.valueOf(fit), scoreColor(fit), 46f),
            game.skin, "ENCAIXE ESPORTIVO", fit + " / 100", fitFactors())).width(60f);
        Table market = ScreenUI.createBadge(game.skin, marketLabel(player), marketColor(player));
        Table marketCell = new Table();
        marketCell.add(market).width(108f).height(26f);
        row.add(InfoTooltips.attach(marketCell,
            game.skin, "ABERTURA DO VENDEDOR", availabilityScore(player) + " / 100", availabilityFactors())).width(116f);
        long worth = perceivedValue(player);
        // Escala da nota de troca: um craque enche a barra sem achatar todos os outros.
        int filled = (int) Math.round(100d * (1d - Math.exp(-worth / 380d)));
        row.add(InfoTooltips.attach(meter(filled, 100, String.valueOf(worth), StyleFactory.SOFT_YELLOW, 60f),
            game.skin, "VALOR PARA SEU CLUBE", String.valueOf(worth), valueFactors())).width(76f);

        row.add(packageToggle(player)).width(42f).height(30f).padRight(3f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selected = player;
                refreshUI();
            }
        });
        return row;
    }

    private Table createPlayerIdentity(Player player) {
        Table identity = new Table();
        identity.add(new PlayerPortrait(player)).size(54f).padRight(9f);
        Table copy = new Table();
        copy.add(value(player.getName(), Color.WHITE, Align.left)).growX().minWidth(0f).row();
        Label country = ScreenUI.createSubtitle(game.skin, player.getNationality());
        country.setEllipsis(true);
        copy.add(country).growX().minWidth(0f).padTop(1f);
        identity.add(copy).growX().minWidth(0f);
        return identity;
    }

    private Table createClubIdentity(Club club) {
        Table identity = new Table();
        identity.add(new ClubCrest(club)).size(42f).padRight(8f);
        // Em até duas linhas, para o nome aparecer inteiro.
        Label name = ScreenUI.createSubtitle(game.skin, club.getName());
        name.setColor(StyleFactory.CREME_AGED);
        name.setWrap(true);
        identity.add(name).growX().minWidth(0f);
        return identity;
    }

    /** Número com uma barra embaixo, para comparar as linhas de relance. */
    private Table meter(int amount, int total, String text, Color color, float width) {
        Table box = new Table();
        box.add(value(text, color, Align.center)).growX().minWidth(0f).row();
        Table track = new Table();
        track.background(StyleFactory.createSolid(StyleFactory.TRACK));
        float filled = width * Math.max(0, Math.min(total, amount)) / total;
        track.left();
        if (filled >= 1f) track.add(new Image(StyleFactory.createSolid(color))).width(filled).height(4f);
        box.add(track).width(width).height(4f).padTop(3f);
        return box;
    }

    private Table createPickResultsPanel(List<DraftPick> picks) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(8f, 12f, 8f, 12f);
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, "PICKS ENCONTRADAS")).left();
        heading.add().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, picks.size() + (picks.size() == 1 ? " RESULTADO" : " RESULTADOS"))).right();
        panel.add(heading).growX().padBottom(7f).row();

        Table list = new Table();
        list.top();
        Table header = ScreenUI.createTableHeaderRow();
        addHeader(pickSort, header, "RODADA", 90f, Align.center);
        addHeader(pickSort, header, "ANO", 80f, Align.center);
        addHeader(pickSort, header, "DONO ATUAL", 230f, Align.left);
        addHeader(pickSort, header, "ORIGEM", 220f, Align.left);
        addHeader(pickSort, header, "PROJEÇÃO", 105f, Align.center);
        addHeader(pickSort, header, "CERTEZA", 95f, Align.center);
        addHeader(pickSort, header, "VALOR", 95f, Align.center);
        addHeader(pickSort, header, "", 48f, Align.center);
        list.add(header).growX().height(38f).row();

        if (picks.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin, "Nenhuma pick corresponde aos filtros atuais.");
            empty.setAlignment(Align.center);
            list.add(empty).growX().pad(42f).row();
        } else {
            int index = 0;
            for (final DraftPick pick : picks) {
                list.add(createPickRow(pick, index++)).growX().height(60f).padBottom(3f).row();
            }
        }

        ScreenUI.alignColumns(list, 2, 3);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("trade-finder-pick-results");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Table createPickRow(final DraftPick pick, int index) {
        Table row = ScreenUI.createRow(index);
        if (pick == selectedPick) {
            row.background(StyleFactory.createRoundedPanel(
                new Color(.18f, .15f, .035f, .97f),
                StyleFactory.GOLD
            ));
        }
        Club owner = pick.getCurrentOwner();
        Club original = pick.getOriginalOwner();
        row.add(value(pick.getRound() + "ª", StyleFactory.SOFT_YELLOW, Align.center)).width(90f);
        row.add(value(String.valueOf(pick.getYear()), Color.WHITE, Align.center)).width(80f);
        row.add(owner != null ? createClubIdentity(owner) : value("—", Color.WHITE, Align.left)).width(230f).padLeft(7f);
        row.add(original != null ? createClubIdentity(original) : value("—", Color.WHITE, Align.left)).width(220f).padLeft(5f);
        row.add(value("#" + pick.getProjectedOverallPosition(), ScreenUI.SUCCESS, Align.center)).width(105f);
        row.add(value(Math.round(pick.getProjectedPositionConfidence() * 100d) + "%", ScreenUI.MUTED_TEXT, Align.center)).width(95f);
        row.add(value(String.valueOf(perceivedPickValue(pick)), StyleFactory.SOFT_YELLOW, Align.center)).width(95f);
        row.add(packageToggle(pick)).width(42f).height(30f).padRight(3f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selectedPick = pick;
                refreshUI();
            }
        });
        return row;
    }

    private Table createSelectedPanel() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(8f, 11f, 8f, 11f);
        Table heading = new Table();
        Label icon = ScreenUI.createBoldValue(game.skin, "●", StyleFactory.YELLOW_TITLE, Align.center);
        icon.setFontScale(ScreenUI.TEXT_BODY);
        heading.add(icon).width(28f).padRight(4f);
        heading.add(ScreenUI.createSectionTitle(
            game.skin,
            "JOGADORES".equals(assetType) ? "JOGADOR SELECIONADO" : "PICK SELECIONADA"
        )).left();
        heading.add().expandX();
        panel.add(heading).growX().padBottom(8f).row();

        if ("PICKS".equals(assetType)) {
            return populateSelectedPickPanel(panel);
        }

        if (selected == null) {
            Label empty = ScreenUI.createSubtitle(game.skin, "Selecione um jogador na lista.");
            empty.setAlignment(Align.center);
            panel.add(empty).grow().center();
            return panel;
        }

        panel.clearChildren();
        panel.pad(0f, 0f, 9f, 0f);
        panel.add(createSelectedHero()).growX().height(196f).row();

        Table scrolled = new Table();
        scrolled.top().pad(9f, 10f, 4f, 8f);
        scrolled.add(createValueBreakdown()).growX().padBottom(9f).row();
        Table information = ScreenUI.createSubtlePanel();
        information.pad(8f, 10f, 4f, 10f);
        addInfo(information, "SALÁRIO", formatMoney(selected.getAnnualSalary()) + "/ano", Color.WHITE);
        addInfo(information, "CONTRATO", contractText(selected), contractColor(selected));
        addInfo(information, "FASE DO CLUBE", phaseLabel(selected.getCurrentClub()), StyleFactory.SOFT_YELLOW);
        addInfo(information, "CARÊNCIA NA POSIÇÃO", needStars(selected), ScreenUI.SUCCESS);
        addInfo(information, "ENCAIXE ESPORTIVO", fitScore(selected) + "/100", scoreColor(fitScore(selected)), fitTooltip(selected));
        addInfo(information, "ABERTURA DO VENDEDOR", availabilityScore(selected) + "/100", marketColor(selected), availabilityTooltip(selected));
        scrolled.add(information).growX();
        ScrollPane scroll = new ScrollPane(scrolled, game.skin);
        scroll.setName("trade-selected-details");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f).row();

        Table actions = new Table();
        actions.pad(6f, 12f, 0f, 12f);
        TextButton finder = ScreenUI.createPrimaryButton(game.skin,
            canSearchTrade(selected) ? packageSize() > 0 ? "↔  BUSCAR SÓ COM ESTE" : "↔  BUSCAR TROCAS POSSÍVEIS" : "BUSCA DE TROCAS INDISPONÍVEL");
        finder.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        finder.setDisabled(!canSearchTrade(selected));
        finder.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (canSearchTrade(selected)) showTradeFinderResults();
            }
        });
        actions.add(finder).growX().height(46f).padBottom(5f).row();
        addPackageAction(actions, selected);

        Table more = new Table();
        if (selected.getCurrentClub() != userClub) {
            TextButton negotiate = ScreenUI.createSecondaryButton(game.skin, "PROPOSTA MANUAL");
            negotiate.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            negotiate.setDisabled(!canNegotiate(selected));
            negotiate.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    if (!canNegotiate(selected)) return;
                    game.setScreen(new TradeScreen(
                        game,
                        userClub,
                        selected.getCurrentClub(),
                        selected
                    ));
                }
            });
            more.add(negotiate).growX().uniformX().height(39f).padRight(5f);
        }
        TextButton profile = ScreenUI.createSecondaryButton(game.skin, "PERFIL COMPLETO");
        profile.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        profile.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showPlayerDetails(selected);
            }
        });
        more.add(profile).growX().uniformX().height(39f);
        actions.add(more).growX();
        panel.add(actions).growX();
        return panel;
    }

    /** Foto grande sobre as cores do clube, com o escudo ao fundo. */
    private Table createSelectedHero() {
        Club club = selected.getCurrentClub();
        Color shade = new Color(ClubColors.of(club).shirt).lerp(StyleFactory.SURFACE_DEEP, .62f);
        Stack hero = new Stack();
        hero.add(new Image(StyleFactory.createRoundedPanel(shade, StyleFactory.BORDER_SUBTLE)));
        hero.add(new ClubCrest(club).watermark(.26f));
        Table front = new Table();
        front.pad(10f, 10f, 0f, 12f);
        front.add(new PlayerPortrait(selected).large().bare()).size(184f).bottom().padRight(8f);
        Table copy = new Table();
        copy.top().left();
        Label name = ScreenUI.createSectionTitle(game.skin, selected.getName().toUpperCase(Locale.ROOT));
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setWrap(true);
        copy.add(name).growX().minWidth(0f).left().row();
        Label about = ScreenUI.createSubtitle(game.skin, selected.getAge() + " anos • " + selected.getNationality());
        about.setColor(StyleFactory.CREME_AGED);
        about.setEllipsis(true);
        copy.add(about).growX().minWidth(0f).padTop(2f).row();
        Label team = value(club.getName(), Color.WHITE, Align.left);
        copy.add(team).growX().minWidth(0f).padTop(1f).row();
        Table numbers = new Table();
        numbers.add(ScreenUI.createBadge(game.skin, selected.getPosition(),
            StyleFactory.getPositionColor(selected.getPosition()))).width(58f).height(30f).padRight(12f);
        addHeroNumber(numbers, "OVR", String.valueOf(selected.getOverall()), StyleFactory.SOFT_YELLOW);
        addHeroNumber(numbers, "POT", PlayerPotentialDisplay.forViewer(selected, userClub), ScreenUI.SUCCESS);
        copy.add(numbers).expandY().bottom().left().padBottom(4f).row();
        boolean untouchable = TradeRosterImpactEvaluator.isUntouchable(club, selected);
        Label status = value(availabilityText(selected, untouchable),
            club == userClub || canNegotiate(selected) ? untouchable ? StyleFactory.GOLD : ScreenUI.SUCCESS : ScreenUI.DANGER, Align.left);
        status.setFontScale(ScreenUI.TEXT_CAPTION);
        copy.add(status).growX().minWidth(0f).padBottom(10f);
        front.add(copy).grow().minWidth(0f);
        hero.add(front);
        Table holder = new Table();
        holder.add(hero).grow();
        return holder;
    }

    private void addHeroNumber(Table row, String title, String amount, Color color) {
        Table box = new Table();
        box.add(ScreenUI.createSubtitle(game.skin, title)).left().row();
        Label label = ScreenUI.createBoldValue(game.skin, amount, color, Align.left);
        label.setFontScale(ScreenUI.TEXT_SUBTITLE);
        box.add(label).left();
        row.add(box).padRight(18f);
    }

    /** De onde sai o valor: cada parcela soma ou tira pontos, e a conta fecha no total. */
    private Table createValueBreakdown() {
        TradeValueBreakdown breakdown = SmartTradeEvaluator.explain(userClub, selected, game.league.getCurrentSeason());
        Table panel = ScreenUI.createSubtlePanel();
        panel.setName("trade-value-breakdown");
        panel.pad(8f, 10f, 8f, 10f);
        Table heading = new Table();
        Table titles = new Table();
        titles.add(ScreenUI.createSectionTitle(game.skin, "POR QUE VALE ISSO")).left().row();
        titles.add(ScreenUI.createSubtitle(game.skin, "Pontos de troca para o seu clube")).left();
        heading.add(titles).left().expandX();
        Label total = ScreenUI.createSectionTitle(game.skin, String.valueOf(breakdown.getTotal()));
        total.setFontScale(1.15f);
        heading.add(total).right();
        InfoTooltips.attach(heading, game.skin, valueTooltip(selected), null);
        panel.add(heading).growX().padBottom(5f).row();
        long biggest = 1L;
        List<TradeValueBreakdown.Part> parts = breakdown.getParts();
        for (int index = 1; index < parts.size(); index++) biggest = Math.max(biggest, Math.abs(parts.get(index).getPoints()));
        for (int index = 0; index < parts.size(); index++) {
            TradeValueBreakdown.Part part = parts.get(index);
            boolean base = index == 0, plus = part.getPoints() >= 0L;
            Color color = base ? StyleFactory.SOFT_YELLOW : plus ? ScreenUI.SUCCESS : ScreenUI.DANGER;
            Table row = new Table();
            Label label = ScreenUI.createSubtitle(game.skin, part.getLabel());
            label.setColor(Color.WHITE);
            row.add(label).width(112f).left();
            Label detail = ScreenUI.createSubtitle(game.skin, part.getDetail());
            detail.setEllipsis(true);
            row.add(detail).growX().minWidth(0f).left();
            Table track = new Table();
            track.left();
            float width = base ? 62f : Math.max(3f, 62f * Math.abs(part.getPoints()) / biggest);
            track.add(new Image(StyleFactory.createSolid(color))).width(width).height(7f);
            row.add(track).width(62f).padLeft(6f);
            row.add(ScreenUI.createBoldValue(game.skin, (base ? "" : plus ? "+" : "") + part.getPoints(), color, Align.right)).width(62f);
            panel.add(row).growX().height(25f).row();
        }
        return panel;
    }

    private Table populateSelectedPickPanel(Table panel) {
        if (selectedPick == null) {
            Label empty = ScreenUI.createSubtitle(game.skin, "Selecione uma pick na lista.");
            empty.setAlignment(Align.center);
            panel.add(empty).grow().center();
            return panel;
        }

        Club owner = selectedPick.getCurrentOwner();
        Club original = selectedPick.getOriginalOwner();
        panel.add(ScreenUI.createBoldValue(
            game.skin,
            selectedPick.getRound() + "ª RODADA • " + selectedPick.getYear(),
            StyleFactory.SOFT_YELLOW,
            Align.left
        )).growX().left().row();
        panel.add(ScreenUI.createSubtitle(
            game.skin,
            owner != null ? owner.getName() : "Dono não definido"
        )).left().padTop(3f).padBottom(12f).row();

        Table overview = new Table();
        overview.add(ScreenUI.createStatusBox(
            game.skin,
            "PROJEÇÃO",
            "#" + selectedPick.getProjectedOverallPosition(),
            ScreenUI.SUCCESS
        )).growX().uniformX().height(60f).padRight(7f);
        overview.add(ScreenUI.createStatusBox(
            game.skin,
            "TRADE VALUE",
            String.valueOf(perceivedPickValue(selectedPick)),
            StyleFactory.SOFT_YELLOW
        )).growX().uniformX().height(60f);
        panel.add(overview).growX().padBottom(11f).row();

        Table information = ScreenUI.createSubtlePanel();
        addInfo(information, "DONO ATUAL", owner != null ? owner.getName() : "—", Color.WHITE);
        addInfo(information, "ORIGEM", original != null ? original.getName() : "—", ScreenUI.MUTED_TEXT);
        addInfo(information, "RODADA", selectedPick.getRound() + "ª", Color.WHITE);
        addInfo(information, "ANO", String.valueOf(selectedPick.getYear()), Color.WHITE);
        addInfo(
            information,
            "CERTEZA DA PROJEÇÃO",
            Math.round(selectedPick.getProjectedPositionConfidence() * 100d) + "%",
            selectedPick.getProjectedPositionConfidence() >= .75d ? ScreenUI.SUCCESS : ScreenUI.WARNING
        );
        addInfo(
            information,
            "SITUAÇÃO",
            owner == userClub ? "SUA ESCOLHA" : "DE OUTRO CLUBE",
            owner == userClub ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW
        );
        panel.add(information).growX().padBottom(10f).row();

        Label hint = ScreenUI.createSubtitle(
            game.skin,
            owner == userClub
                ? "A busca procura o melhor retorno disponível por esta escolha."
                : "A busca calcula pacotes para adquirir esta escolha."
        );
        hint.setWrap(true);
        hint.setAlignment(Align.center);
        panel.add(hint).growX().pad(6f, 4f, 12f, 4f).row();

        TextButton finder = ScreenUI.createPrimaryButton(
            game.skin,
            canSearchTrade(selectedPick) ? packageSize() > 0 ? "BUSCAR SÓ COM ESTA" : "BUSCAR TROCAS POSSÍVEIS" : "BUSCA DE TROCAS INDISPONÍVEL"
        );
        finder.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        finder.setDisabled(!canSearchTrade(selectedPick));
        finder.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (canSearchTrade(selectedPick)) showTradeFinderResults();
            }
        });
        panel.add(finder).growX().height(48f).padBottom(5f).row();
        addPackageAction(panel, selectedPick);
        return panel;
    }

    private void showTradeFinderResults() {
        final Player player = selected;
        final DraftPick pick = selectedPick;
        search(() -> player != null ? TradeFinderService.findForPlayer(game.league, userClub, player)
            : TradeFinderService.findForPick(game.league, userClub, pick), this::createFinderAsset);
    }

    private void showFinderResults(final List<TradeFinderService.Result> results, Table asked) {
        final Dialog dialog = new GameDialog("", game.skin);
        dialog.setModal(true);
        Table page = dialog.getContentTable();
        page.top().pad(18f, 24f, 6f, 24f);

        Table heading = new Table();
        Table headingCopy = new Table();
        Label title = ScreenUI.createSectionTitle(game.skin, "TROCAS POSSÍVEIS");
        title.setFontScale(ScreenUI.TEXT_TITLE);
        headingCopy.add(title).left().row();
        headingCopy.add(ScreenUI.createSubtitle(game.skin, results.isEmpty()
            ? "Nenhuma troca com o que você escolheu seria aceita agora"
            : "Propostas que o outro clube aceitaria hoje • clique em um jogador para ver a ficha")).left().padTop(3f);
        heading.add(headingCopy).expandX().left();
        if (!results.isEmpty()) {
            heading.add(ScreenUI.createBadge(game.skin, results.size() + (results.size() == 1 ? " PROPOSTA" : " PROPOSTAS"),
                StyleFactory.GOLD)).height(32f).right();
        }
        page.add(heading).width(FINDER_WIDTH).padBottom(12f).row();
        page.add(asked).width(FINDER_WIDTH).padBottom(12f).row();

        if (results.isEmpty()) {
            Label explanation = ScreenUI.createSubtitle(game.skin,
                "Os motivos mais comuns são diferença de valor, proteção de estrelas, tamanho mínimo do elenco, " +
                    "Salary Cap ou falta de interesse das outras franquias. Tente juntar ou tirar um ativo, ou monte uma proposta manual.");
            explanation.setFontScale(ScreenUI.TEXT_BODY);
            explanation.setWrap(true);
            explanation.setAlignment(Align.center);
            page.add(explanation).width(820f).pad(40f, 0f, 40f, 0f).row();
        } else {
            // A lista chega na ordem de compatibilidade; os títulos reordenam sem fechar a janela.
            TableSort<TradeFinderService.Result> sort = new TableSort<TradeFinderService.Result>()
                .column("CLUBE", Comparator.comparing((TradeFinderService.Result result) -> result.getPartner().getName()))
                .column("COMPAT.", Comparator.comparingDouble(TradeFinderService.Result::getScore))
                .column("VOCÊ ENVIA", Comparator.comparingLong(TradeFinderService.Result::getUserValueSent))
                .column("VOCÊ RECEBE", Comparator.comparingLong(TradeFinderService.Result::getUserValueReceived))
                .column("SALDO", Comparator.comparingLong(TradePlayerSearchScreen::valueBalance))
                .column("FOLHA/ANO", Comparator.comparingLong(TradePlayerSearchScreen::payrollChange))
                .startWith("COMPAT.", false);
            Table header = ScreenUI.createTableHeaderRow();
            Table list = new Table();
            list.top().left();
            fillFinderResults(dialog, results, sort, header, list);
            page.add(header).width(FINDER_WIDTH - FINDER_SCROLLBAR).height(38f).left().padBottom(6f).row();

            ScrollPane scroll = new ScrollPane(list, game.skin);
            scroll.setFadeScrollBars(false);
            scroll.setScrollingDisabled(true, false);
            page.add(scroll).width(FINDER_WIDTH).height(Math.min(690f, list.getPrefHeight())).row();
        }
        dialog.button("FECHAR");
        dialog.show(stage);
    }

    private static final float FINDER_WIDTH = 1700f;
    private static final float FINDER_SCROLLBAR = 24f;
    private static final float[] FINDER_COLUMNS = {320f, 110f, 390f, 390f, 130f, 130f, 0f};

    private static long valueBalance(TradeFinderService.Result result) {
        return result.getUserValueReceived() - result.getUserValueSent();
    }

    /** Quanto a folha anual do seu clube sobe (ou desce) com a troca. */
    private static long payrollChange(TradeFinderService.Result result) {
        long change = 0L;
        for (Player player : result.getOffer().getTargetPlayers()) change += player.getAnnualSalary();
        for (Player player : result.getOffer().getUserPlayers()) change -= player.getAnnualSalary();
        return change;
    }

    /** Lembra qual ativo está na mesa, para comparar com o que cada clube oferece. */
    private Table createFinderAsset() {
        boolean mine = (selected != null ? selected.getCurrentClub() : selectedPick.getCurrentOwner()) == userClub;
        Table panel = ScreenUI.createSubtlePanel();
        panel.pad(10f, 14f, 10f, 14f);
        panel.add(ScreenUI.createSubtitle(game.skin, mine ? "VOCÊ OFERECE" : "VOCÊ PROCURA")).padRight(18f);
        if (selected != null) {
            panel.add(ScreenUI.createBadge(game.skin, selected.getPosition(),
                StyleFactory.getPositionColor(selected.getPosition()))).width(58f).height(28f).padRight(12f);
            panel.add(new PlayerPortrait(selected)).size(76f).padRight(14f);
            Label name = value(selected.getName(), StyleFactory.SOFT_YELLOW, Align.left);
            name.setFontScale(ScreenUI.TEXT_HEADING);
            panel.add(name).growX().minWidth(0f);
            addFact(panel, "OVR", String.valueOf(selected.getOverall()));
            addFact(panel, "POT", PlayerPotentialDisplay.forViewer(selected, userClub));
            addFact(panel, "IDADE", String.valueOf(selected.getAge()));
            addFact(panel, "SALÁRIO", formatMoney(selected.getAnnualSalary()) + "/ano");
            addFact(panel, "CONTRATO", contractText(selected));
            addFact(panel, "VALOR", String.valueOf(perceivedValue(selected)));
        } else {
            Label name = value(pickLabel(selectedPick), StyleFactory.SOFT_YELLOW, Align.left);
            name.setFontScale(ScreenUI.TEXT_HEADING);
            panel.add(name).growX().minWidth(0f);
            addFact(panel, "VALOR", String.valueOf(perceivedPickValue(selectedPick)));
        }
        return panel;
    }

    private void addFact(Table row, String name, String fact) {
        Table box = new Table();
        box.add(ScreenUI.createSubtitle(game.skin, name)).row();
        box.add(ScreenUI.createBoldValue(game.skin, fact, Color.WHITE, Align.center)).padTop(2f);
        row.add(box).padLeft(26f);
    }

    private void fillFinderResults(Dialog dialog, List<TradeFinderService.Result> results,
                                   TableSort<TradeFinderService.Result> sort, Table header, Table list) {
        header.clearChildren();
        header.pad(4f, 14f, 4f, 14f);
        String[] titles = {"CLUBE", "COMPAT.", "VOCÊ ENVIA", "VOCÊ RECEBE", "SALDO", "FOLHA/ANO", ""};
        for (int i = 0; i < titles.length; i++) {
            finderCell(header, i, sort.header(game.skin, titles[i], i == 0 || i == 2 || i == 3 ? Align.left : Align.center,
                () -> fillFinderResults(dialog, results, sort, header, list)));
        }
        List<TradeFinderService.Result> ordered = new ArrayList<>(results);
        sort.sort(ordered);
        list.clearChildren();
        for (TradeFinderService.Result result : ordered) {
            list.add(createTradeResultCard(dialog, result)).width(FINDER_WIDTH - FINDER_SCROLLBAR).padBottom(8f).row();
        }
    }

    /** Cabeçalho e cartões usam as mesmas larguras; a última coluna fica com a sobra. */
    private static void finderCell(Table row, int column, Actor content) {
        if (FINDER_COLUMNS[column] == 0f) row.add(content).growX().minWidth(0f);
        else row.add(content).width(FINDER_COLUMNS[column]).fillY().padRight(10f);
    }

    private Table createTradeResultCard(final Dialog dialog, final TradeFinderService.Result result) {
        TradeOffer offer = result.getOffer();
        Table card = ScreenUI.createSubtlePanel();
        card.pad(10f, 14f, 10f, 14f);

        Table club = new Table();
        club.left();
        club.add(new ClubCrest(result.getPartner())).size(88f).padRight(14f);
        Table clubCopy = new Table();
        clubCopy.add(value(result.getPartner().getName(), StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        clubCopy.add(ScreenUI.createSubtitle(game.skin, phaseLabel(result.getPartner()))).left().padTop(3f);
        club.add(clubCopy).growX().minWidth(0f);
        finderCell(card, 0, club);

        int score = (int) Math.round(result.getScore());
        Table compatibility = meter(score, 100, score + "%", scoreColor(score), 84f);
        ((Label) compatibility.getChildren().first()).setFontScale(ScreenUI.TEXT_HEADING);
        finderCell(card, 1, compatibility);

        finderCell(card, 2, createOfferAssets(userClub, offer.getUserPlayers(), offer.getUserPicks(), result.getUserValueSent()));
        finderCell(card, 3, createOfferAssets(result.getPartner(), offer.getTargetPlayers(), offer.getTargetPicks(), result.getUserValueReceived()));

        String balance = result.getBalanceLabel();
        Color balanceColor = "VANTAJOSA".equals(balance) ? ScreenUI.SUCCESS
            : "EQUILIBRADA".equals(balance) ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING;
        long difference = valueBalance(result);
        Table verdict = new Table();
        Label amount = ScreenUI.createBoldValue(game.skin, (difference > 0 ? "+" : "") + difference, balanceColor, Align.center);
        amount.setFontScale(ScreenUI.TEXT_HEADING);
        verdict.add(amount).row();
        Label verdictText = ScreenUI.createSubtitle(game.skin, balance);
        verdictText.setColor(balanceColor);
        verdict.add(verdictText).padTop(2f);
        finderCell(card, 4, verdict);

        long payroll = payrollChange(result);
        finderCell(card, 5, ScreenUI.createBoldValue(game.skin, payroll == 0L ? "Igual" : Money.signed(payroll).replace("WFL$ ", ""),
            payroll > 0L ? ScreenUI.WARNING : ScreenUI.SUCCESS, Align.center));

        TextButton open = ScreenUI.createPrimaryButton(game.skin, "ABRIR");
        open.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                dialog.hide();
                game.setScreen(new TradeScreen(game, userClub, result.getOffer()));
            }
        });
        Table action = new Table();
        action.add(open).growX().minWidth(0f).height(44f);
        finderCell(card, 6, action);
        return card;
    }

    private Table createOfferAssets(Club from, List<Player> players, List<DraftPick> picks, long total) {
        Table box = new Table();
        // O contorno leva a cor de quem cede, para os dois lados não se confundirem.
        box.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP,
            new Color(ClubColors.of(from).accent).lerp(StyleFactory.BORDER_SUBTLE, .45f)));
        box.pad(8f, 10f, 8f, 10f);
        box.left();
        for (final Player player : players) {
            Table line = new Table();
            line.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
            line.add(new PlayerPortrait(player)).size(60f).padRight(10f);
            line.add(ScreenUI.createBadge(game.skin, player.getPosition(),
                StyleFactory.getPositionColor(player.getPosition()))).width(52f).height(26f).padRight(9f);
            Table copy = new Table();
            copy.add(value(player.getName(), Color.WHITE, Align.left)).growX().minWidth(0f).row();
            Label detail = ScreenUI.createSubtitle(game.skin, player.getAge() + " anos • "
                + formatMoney(player.getAnnualSalary()) + "/ano");
            copy.add(detail).left().padTop(1f);
            line.add(copy).growX().minWidth(0f);
            Label overall = ScreenUI.createBoldValue(game.skin, String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW, Align.right);
            overall.setFontScale(ScreenUI.TEXT_HEADING);
            line.add(overall).padLeft(8f);
            line.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { showPlayerDetails(player); }
            });
            box.add(line).growX().padBottom(5f).row();
        }
        for (DraftPick pick : picks) {
            Table line = new Table();
            line.add(ScreenUI.createBadge(game.skin, "PICK", StyleFactory.GOLD)).width(52f).height(26f).padRight(9f);
            Table copy = new Table();
            copy.add(value(pick.getRound() + "ª rodada de " + pick.getYear(), Color.WHITE, Align.left)).growX().minWidth(0f).row();
            Label origin = ScreenUI.createSubtitle(game.skin, "Projeção #" + pick.getProjectedOverallPosition()
                + (pick.getOriginalOwner() == null || pick.getOriginalOwner() == pick.getCurrentOwner() ? ""
                    : " • via " + pick.getOriginalOwner().getName()));
            origin.setEllipsis(true);
            copy.add(origin).growX().minWidth(0f).padTop(1f);
            line.add(copy).growX().minWidth(0f);
            box.add(line).growX().padBottom(5f).row();
        }
        box.add(ScreenUI.createSubtitle(game.skin, "Valor " + total)).expandY().bottom().right();
        return box;
    }

    private String pickLabel(DraftPick pick) {
        if (pick == null) return "Pick não definida";
        String via = pick.getOriginalOwner() != null
            ? " via " + ScreenUI.shorten(pick.getOriginalOwner().getName(), 13)
            : "";
        return pick.getRound() + "ª rodada " + pick.getYear() + " • geral #" +
            pick.getProjectedOverallPosition() + via;
    }

    private List<Player> filteredPlayers() {
        List<Player> players = new ArrayList<>();
        String normalizedQuery = normalize(query);
        int season = game.league.getCurrentSeason();

        for (Club club : game.league.getClubs()) {
            if (club == null) continue;
            if ("LIGA".equals(ownerScope) && club == userClub) continue;
            if ("MEUS".equals(ownerScope) && club != userClub) continue;
            for (Player player : club.getSquad()) {
                reconcileRosterOwner(player, club);
                if (
                    player == null ||
                        player.getCurrentClub() != club ||
                        player.isFreeAgent(season) ||
                        !matchesPosition(player)
                ) {
                    continue;
                }
                if (!normalizedQuery.isEmpty()) {
                    String secondary = player.getSecondaryPosition() != null
                        ? player.getSecondaryPosition().name()
                        : "";
                    String searchable = normalize(
                        player.getName() + " " + club.getName() + " " + player.getNationality() +
                            " " + player.getPosition() + " " + secondary + " " + player.getAge()
                    );
                    if (!searchable.contains(normalizedQuery)) continue;
                }
                if (!TradeMarketSearchEvaluator.matchesProfile(
                    marketProfile, userClub, club, player, season
                )) continue;
                players.add(player);
            }
        }

        Comparator<Player> comparator = Comparator.comparingInt(this::fitScore).reversed()
            .thenComparing(Comparator.comparingInt(this::availabilityScore).reversed())
            .thenComparing(Comparator.comparingInt(Player::getOverall).reversed());
        if (!normalizedQuery.isEmpty()) {
            comparator = Comparator.comparingInt((Player player) -> queryRelevance(player, normalizedQuery)).reversed()
                .thenComparing(comparator);
        }
        players.sort(comparator);
        playerSort.sort(players);
        return players;
    }

    private void reconcileRosterOwner(Player player, Club rosterClub) {
        if (player == null || rosterClub == null || player.getCurrentClub() == rosterClub) return;
        Club linked = player.getCurrentClub();
        if (linked == null || !linked.getSquad().contains(player)) player.setCurrentClub(rosterClub);
    }

    private List<DraftPick> filteredPicks() {
        List<DraftPick> picks = new ArrayList<>();
        String normalizedQuery = normalize(query);
        for (Club club : game.league.getClubs()) {
            if (club == null) continue;
            if ("LIGA".equals(ownerScope) && club == userClub) continue;
            if ("MEUS".equals(ownerScope) && club != userClub) continue;
            for (DraftPick pick : club.getDraftPicks()) {
                if (pick == null || pick.getCurrentOwner() != club || !pick.isAvailableForTrade(game.league)) continue;
                String originalName = pick.getOriginalOwner() != null
                    ? pick.getOriginalOwner().getName()
                    : "";
                String searchable = normalize(
                    club.getName() + " " + originalName + " " + pick.getYear()
                );
                if (!normalizedQuery.isEmpty() && !searchable.contains(normalizedQuery)) continue;
                picks.add(pick);
            }
        }

        picks.sort(Comparator.comparingInt(DraftPick::getYear)
            .thenComparingInt(DraftPick::getRound)
            .thenComparingInt(DraftPick::getProjectedPosition));
        pickSort.sort(picks);
        return picks;
    }

    private boolean matchesPosition(Player player) {
        String position = player.getPosition();
        if ("TODOS".equals(positionFilter)) return true;
        if ("GK".equals(positionFilter)) return "GK".equals(position);
        if ("DEF".equals(positionFilter)) return position.matches("CB|LB|RB|LWB|RWB");
        if ("MEI".equals(positionFilter)) return position.matches("CDM|CM|CAM|LM|RM");
        return position.matches("LW|RW|CF|ST");
    }

    private boolean canNegotiate(Player player) {
        return player != null &&
            player.getCurrentClub() != null &&
            player.getCurrentClub() != userClub &&
            player.getTradeBlockedDays() == 0 &&
            !player.isFreeAgent(game.league.getCurrentSeason()) &&
            SeasonCalendar.isTradeWindowOpen(game.league, userClub) &&
            SeasonCalendar.isTradeWindowOpen(game.league, player.getCurrentClub());
    }

    private boolean canSearchTrade(Player player) {
        if (player == null || player.getCurrentClub() == null) return false;
        if (player.getTradeBlockedDays() > 0 || player.isFreeAgent(game.league.getCurrentSeason())) return false;
        if (!SeasonCalendar.isTradeWindowOpen(game.league, userClub)) return false;
        return player.getCurrentClub() == userClub
            || SeasonCalendar.isTradeWindowOpen(game.league, player.getCurrentClub());
    }

    private boolean canSearchTrade(DraftPick pick) {
        if (pick == null || pick.getCurrentOwner() == null) return false;
        if (!SeasonCalendar.isTradeWindowOpen(game.league, userClub)) return false;
        return pick.getCurrentOwner() == userClub
            || SeasonCalendar.isTradeWindowOpen(game.league, pick.getCurrentOwner());
    }

    private String availabilityText(Player player, boolean untouchable) {
        if (!SeasonCalendar.isTradeWindowOpen(game.league, userClub)) return "JANELA FECHADA";
        if (player.getTradeBlockedDays() > 0) return "BLOQUEADO • " + player.getTradeBlockedDays() + " DIAS";
        if (player.getCurrentClub() == userClub) {
            return untouchable ? "PEÇA CENTRAL • SUA DECISÃO" : "SEU ATIVO • PRONTO PARA BUSCA";
        }
        if (!SeasonCalendar.isTradeWindowOpen(game.league, player.getCurrentClub())) return "CLUBE INDISPONÍVEL";
        return untouchable ? "INTOCÁVEL • PREÇO ELEVADO" : "DISPONÍVEL PARA PROPOSTAS";
    }

    private long perceivedValue(Player player) {
        return SmartTradeEvaluator.getPerceivedPlayerValue(
            userClub,
            player,
            game.league.getCurrentSeason()
        );
    }

    private int fitScore(Player player) {
        return TradeMarketSearchEvaluator.fitScore(userClub, player);
    }

    private int availabilityScore(Player player) {
        if (player == null || player.getCurrentClub() == null) return 0;
        if (player.getCurrentClub() == userClub) return 100;
        return TradeMarketSearchEvaluator.availabilityScore(
            player.getCurrentClub(), player, game.league.getCurrentSeason()
        );
    }

    private String marketLabel(Player player) {
        if (player.getCurrentClub() == userClub) return "SEU ATIVO";
        return TradeMarketSearchEvaluator.availabilityLabel(
            player.getCurrentClub(), player, game.league.getCurrentSeason()
        );
    }

    private Color marketColor(Player player) {
        int score = availabilityScore(player);
        if (score >= 76) return ScreenUI.SUCCESS;
        if (score >= 50) return StyleFactory.SOFT_YELLOW;
        return score > 0 ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    private Color scoreColor(int score) {
        if (score >= 72) return ScreenUI.SUCCESS;
        if (score >= 52) return StyleFactory.SOFT_YELLOW;
        return ScreenUI.MUTED_TEXT;
    }

    private int queryRelevance(Player player, String normalizedQuery) {
        String name = normalize(player.getName());
        String club = normalize(player.getCurrentClub().getName());
        if (name.equals(normalizedQuery)) return 5;
        if (name.startsWith(normalizedQuery)) return 4;
        for (String part : name.split("\\s+")) if (part.startsWith(normalizedQuery)) return 3;
        if (name.contains(normalizedQuery)) return 2;
        return club.startsWith(normalizedQuery) ? 1 : 0;
    }

    private long perceivedPickValue(DraftPick pick) {
        return DraftPickEvaluator.getPerceivedPickValue(
            userClub,
            pick,
            game.league.getCurrentSeason()
        );
    }

    private String needStars(Player player) {
        Map<String, Integer> needs = ClubNeedEvaluator.calculatePositionNeeds(userClub);
        int need = needs.containsKey(player.getPosition()) ? needs.get(player.getPosition()) : 3;
        return ScreenUI.formatStars(need);
    }

    private String phaseLabel(Club club) {
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(club);
        switch (phase) {
            case CONTENDER: return "CANDIDATO AO TÍTULO";
            case BUYER: return "COMPRADOR";
            case SELLER: return "VENDEDOR";
            case REBUILDING:
            default: return "RECONSTRUÇÃO";
        }
    }

    private String contractText(Player player) {
        int years = Math.max(0, player.getRemainingContractYears(game.league.getContractSeason()));
        return years == 0 ? "EXPIRANDO" : years + " ANO" + (years == 1 ? "" : "S");
    }

    private Color contractColor(Player player) {
        int years = player.getRemainingContractYears(game.league.getContractSeason());
        return years <= 0 ? ScreenUI.DANGER : years == 1 ? ScreenUI.WARNING : ScreenUI.SUCCESS;
    }

    private String formatMoney(long amount) { return Money.format(amount); }

    private void showPlayerDetails(Player player) {
        new PlayerDetailsDialog(
            game.skin,
            player,
            game.league.getCurrentSeason(),
            game.league.getContractSeason()
        ).show(stage);
    }

    private void addHeader(TableSort<?> sort, Table row, String text, float width, int align) {
        row.add(sort.header(game.skin, text, align, this::refreshUI)).width(width);
    }

    private void addHeader(TableSort<?> sort, Table row, String text, float width, int align, String tooltip) {
        row.add(InfoTooltips.attach(sort.header(game.skin, text, align, this::refreshUI),
            game.skin, tooltip, null)).width(width);
    }

    private Label value(String text, Color color, int align) {
        Label label = ScreenUI.createBoldValue(game.skin, text, color, align);
        label.setEllipsis(true);
        return label;
    }

    private void addInfo(Table table, String label, String value, Color color) {
        table.add(ScreenUI.createSubtitle(game.skin, label)).left().expandX().padBottom(6f);
        table.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right().padBottom(6f).row();
    }

    private void addInfo(Table table, String label, String value, Color color, String tooltip) {
        table.add(InfoTooltips.attach(ScreenUI.createSubtitle(game.skin, label), game.skin, tooltip, null))
            .left().expandX().padBottom(6f);
        table.add(InfoTooltips.attach(ScreenUI.createBoldValue(game.skin, value, color, Align.right),
            game.skin, tooltip, null)).right().padBottom(6f).row();
    }

    private String fitTooltip(Player player) {
        return "ENCAIXE ESPORTIVO" + (player == null ? "" : "\n" + fitScore(player) + " / 100")
            + "\n\nConsidera:\n• necessidade da posição no elenco"
            + "\n• ganho de OVR sobre os atuais jogadores"
            + "\n• idade e potencial de evolução"
            + "\n• fase competitiva do clube";
    }

    private String availabilityTooltip(Player player) {
        return "ABERTURA DO VENDEDOR" + (player == null ? "" : "\n" + availabilityScore(player) + " / 100")
            + "\n\nConsidera:\n• importância do atleta ao clube atual"
            + "\n• necessidade do elenco após sua saída"
            + "\n• contrato, idade e fase do clube"
            + "\n• bloqueios e status de intocável";
    }

    private String valueTooltip(Player player) {
        return "VALOR PARA SEU CLUBE" + (player == null ? "" : "\n" + perceivedValue(player) + " pontos")
            + "\n\nConsidera:\n• o futebol que ele ainda deve entregar, ano a ano"
            + "\n• contrato, salário contra o mercado, lesão e fase"
            + "\n• quanto melhora a posição e o projeto do clube"
            + "\n\nPontuação de troca, não preço em WFL$.";
    }

    private String[] fitFactors() {
        return new String[]{"necessidade da posição no elenco", "ganho de OVR sobre os atuais jogadores",
            "idade e potencial de evolução", "fase competitiva do clube"};
    }

    private String[] availabilityFactors() {
        return new String[]{"importância do atleta ao clube atual", "necessidade do elenco após sua saída",
            "contrato, idade e fase do clube", "bloqueios e status de intocável"};
    }

    private String[] valueFactors() {
        return new String[]{"o que ele ainda deve entregar, ano a ano", "contrato, salário contra o mercado e lesão",
            "quanto melhora a posição e o projeto", "pontuação de troca, não preço em WFL$"};
    }

    private String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT)
            .trim();
    }

    private String countryCode(String nationality) {
        String country = normalize(nationality);
        switch (country) {
            case "argentina": return "ARG";
            case "alemanha": return "GER";
            case "brasil": return "BRA";
            case "espanha": return "ESP";
            case "italia": return "ITA";
            case "franca": return "FRA";
            case "inglaterra": return "ENG";
            case "pais de gales": return "WAL";
            case "escocia": return "SCO";
            case "irlanda": return "IRL";
            case "irlanda do norte": return "NIR";
            case "holanda": return "NED";
            case "portugal": return "POR";
            case "uruguai": return "URU";
            case "paraguai": return "PAR";
            case "chile": return "CHI";
            case "colombia": return "COL";
            case "mexico": return "MEX";
            case "estados unidos":
            case "eua": return "USA";
            case "canada": return "CAN";
            case "japao": return "JPN";
            case "coreia do sul": return "KOR";
            case "nigeria": return "NGA";
            case "camaroes": return "CMR";
            case "costa do marfim": return "CIV";
            case "australia": return "AUS";
            case "suecia": return "SWE";
            case "noruega": return "NOR";
            case "dinamarca": return "DEN";
            case "suica": return "SUI";
            case "turquia": return "TUR";
            case "russia": return "RUS";
            default:
                if (nationality == null || nationality.trim().isEmpty()) return "---";
                String clean = normalize(nationality).replaceAll("[^a-z]", "").toUpperCase(Locale.ROOT);
                return clean.length() <= 3 ? clean : clean.substring(0, 3);
        }
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
