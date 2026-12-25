package io.github.some_example_name.screens;

import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.Money;
import com.badlogic.gdx.Input;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.KeyboardShortcuts;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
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
import io.github.some_example_name.model.FreeAgencyService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.model.TechnicalAttributes;
import io.github.some_example_name.utils.DayAdvanceTransition;
import io.github.some_example_name.utils.InfoTooltips;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Mercado de agentes livres, ofertas pendentes e impacto no teto salarial. */
public class FreeAgencyScreen implements Screen {
    private final Main game;
    private final Club club;
    private final Stage stage;
    private String tab = "JOGADORES";
    private String filter = "TODOS";
    private final TableSort<Player> sort = new TableSort<Player>()
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("POS", TableSort.POSITION)
        .column("IDADE", Comparator.comparingInt(Player::getAge))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("POT", Comparator.comparingDouble(this::shownPotential))
        .column("PAÍS", Comparator.comparing((Player player) -> String.valueOf(player.getNationality())))
        .column("PEDIDO SALARIAL", Comparator.comparingLong(this::requestedSalary))
        .column("INT", Comparator.comparingInt(this::interestOf))
        .startWith("OVR", false);
    private final TableSort<io.github.some_example_name.model.FreeAgencySigning> historySort =
        new TableSort<io.github.some_example_name.model.FreeAgencySigning>()
        .column("DATA", Comparator.comparingLong(signing -> signing.date))
        .column("JOGADOR", Comparator.comparing(signing -> String.valueOf(signing.playerName)))
        .column("CLUBE", Comparator.comparing(signing -> String.valueOf(signing.clubName)))
        .column("POS", Comparator.comparing(signing -> String.valueOf(signing.position)))
        .column("OVR", Comparator.comparingInt(signing -> signing.overall))
        .column("SALÁRIO ANUAL", Comparator.comparingLong(signing -> signing.annualSalary))
        .column("DURAÇÃO", Comparator.comparingInt(signing -> signing.years));
    private String search = "";
    private Player selected;

    public FreeAgencyScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
        if (!IncomingTradeOfferDialog.showPending(stage, game, club)) {
            game.collectFreeAgencyDecisions();
            Moments.showPendingSignings(stage, game, club);
        }
    }

    private void reviewDay() {
        game.collectFreeAgencyDecisions();
        if (game.league.getUnreadInboxCount() > 0)
            game.setScreen(new InboxScreen(game, club));
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        if (selected == null || !game.freeAgencyService.getFreeAgents().contains(selected)) {
            selected = game.freeAgencyService.getFreeAgents().isEmpty() ? null : game.freeAgencyService.getFreeAgents().get(0);
        }

        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        TextButton advance = ScreenUI.createPrimaryButton(game.skin, "AVANÇAR DIA");
        advance.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        advance.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                DayAdvanceTransition.play(stage, game, 1, new Runnable() {
                    @Override public void run() {
                        Screen screenBefore = game.getScreen();
                        CareerOverlay.advanceOneDay(game, club);
                        if (screenBefore != game.getScreen()) return;

                        tab = "JOGADORES";
                        refreshUI();
                        if (!TradeSearchDialog.receiveOffer(stage, game, club, FreeAgencyScreen.this::reviewDay)) reviewDay();
                    }
                });
            }
        });
        KeyboardShortcuts.bind(stage, Input.Keys.SPACE, advance);
        advance.setWidth(200f);
        boolean marketOpen = SeasonCalendar.isFreeAgentSigningOpen(game.league);
        page.add(ScreenUI.createHeader(game.skin, "JOGADORES LIVRES", SeasonCalendar.getFreeAgencyStatus(game.league) + " • WFL " + game.league.getCurrentSeason(), null, advance))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(8f).row();
        page.add(createCompactFinanceStrip()).growX().height(78f).padBottom(8f).row();
        if (marketOpen || "HISTÓRICO".equals(tab)) {
            page.add(createToolbar()).growX().height(98f).padBottom(8f).row();
            page.add("HISTÓRICO".equals(tab) ? createSigningHistory() : createMarketBody()).grow().row();
        } else {
            page.add(createToolbar()).growX().height(98f).padBottom(8f).row();
            page.add(createMarketClosedPanel()).grow();
        }
        root.add(page);


        NavigationDrawer.attach(stage, game, club, "AGENTES");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createSalaryCapPanel() {
        long cap = club.getFinance().getSalaryCap();
        long taxLine = club.getFinance().getLuxuryTaxThreshold();
        long hardCap = club.getFinance().getHardCap();
        long payroll = club.getFinance().getAnnualPayroll();
        String payrollStatus = club.getFinance().getPayrollStatus(payroll);
        Color payrollColor = payroll > hardCap ? ScreenUI.DANGER
            : payroll > taxLine ? ScreenUI.WARNING
            : payroll > cap ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS;
        Table panel = ScreenUI.createPanel();
        Table title = new Table();
        title.add(ScreenUI.createSectionTitle(game.skin, "SALARY CAP")).left().row();
        title.add(ScreenUI.createSubtitle(game.skin, "Soft Cap flexível • Tax pesada • Hard Cap absoluto")).left();
        panel.add(title).left().width(225f).padRight(8f);
        panel.add(ScreenUI.createBlockProgress(game.skin, hardCap <= 0 ? 0 : payroll * 100.0 / hardCap, 16, payrollColor)).left().width(145f).padRight(8f);
        panel.add(status("SALARY CAP", money(cap), StyleFactory.SOFT_YELLOW)).width(165f).padRight(5f);
        panel.add(status("LUXURY TAX", money(taxLine), ScreenUI.WARNING)).width(165f).padRight(5f);
        panel.add(status("HARD CAP", money(hardCap), ScreenUI.DANGER)).width(165f).padRight(5f);
        panel.add(status("FOLHA ATUAL", money(payroll), payrollColor)).width(165f).padRight(5f);
        panel.add(status("SITUAÇÃO", payrollStatus, payrollColor)).width(205f);
        return panel;
    }

    /** Faixa curta para a central de mercado; detalhes completos continuam em Finanças. */
    private Table createCompactFinanceStrip() {
        long payroll = club.getFinance().getAnnualPayroll();
        long cap = club.getFinance().getSalaryCap();
        long hardCap = club.getFinance().getHardCap();
        long room = Math.max(0L, hardCap - payroll);
        Color color = payroll > hardCap ? ScreenUI.DANGER : payroll > cap ? ScreenUI.WARNING : ScreenUI.SUCCESS;
        Table strip = ScreenUI.createSubtlePanel();
        strip.add(status("SALARY CAP", money(cap), StyleFactory.SOFT_YELLOW)).width(180f).padRight(8f);
        strip.add(status("FOLHA ATUAL", money(payroll), color)).width(180f).padRight(8f);
        strip.add(status("ESPAÇO NO HARD CAP", money(room), ScreenUI.SUCCESS)).width(195f).padRight(10f);
        strip.add(ScreenUI.createBlockProgress(game.skin, hardCap == 0 ? 0 : payroll * 100d / hardCap, 14, color)).growX().height(12f);
        return strip;
    }

    private int pendingOfferCount() {
        int count = 0;
        for (FreeAgencyService.Offer offer : game.freeAgencyService.getUserOffers())
            if (offer.getStatus() == FreeAgencyService.OfferStatus.PENDING) count++;
        return count;
    }

    private Table createMarketClosedPanel() {
        Table panel = ScreenUI.createPanel();
        panel.add(ScreenUI.createSectionTitle(game.skin, "MERCADO FECHADO")).center().padBottom(10f).row();
        Label message = ScreenUI.createValueLabel(
            game.skin,
            "O mercado principal abre em 6 de novembro e fecha em 31 de dezembro.\nApós isso, agentes livres remanescentes podem ser contratados durante a temporada, até os playoffs.",
            Color.WHITE,
            Align.center
        );
        message.setWrap(true);
        panel.add(message).width(620f).center().row();
        panel.add(ScreenUI.createSubtitle(game.skin, "Status atual: " + SeasonCalendar.getFreeAgencyStatus(game.league))).center().padTop(14f);
        return panel;
    }

    private Table status(String title, String value, Color color) {
        return ScreenUI.createStatusBox(game.skin, title, value, color);
    }

    private Table createToolbar() {
        Table panel = ScreenUI.createPanel();
        Table tabs = new Table();
        tabs.add(tabButton("JOGADORES", "AGENTES LIVRES")).width(145f).height(34f).padRight(5f);
        tabs.add(targetsButton()).width(130f).height(34f).padRight(5f);
        tabs.add(tabButton("HISTÓRICO", "HISTÓRICO")).width(130f).height(34f);
        panel.add(tabs).expandX().left().padBottom(5f).row();

        if ("JOGADORES".equals(tab)) {
            Table controls = new Table();
            String[] filters = { "TODOS", "GK", "DEF", "MEI", "ATA", "★" };
            for (String option : filters) {
                controls.add(filterButton(option)).width("TODOS".equals(option) ? 94f : 72f).height(30f).padRight(4f);
            }
            controls.add(ScreenUI.createSubtitle(game.skin, "BUSCAR")).padLeft(8f).padRight(4f);
            final TextField field = new TextField(search, game.skin);
            field.setMessageText("Nome do jogador");
            field.setTextFieldFilter(new TextField.TextFieldFilter() {
                @Override public boolean acceptChar(TextField textField, char c) { return !Character.isISOControl(c); }
            });
            controls.add(field).width(165f).height(32f).padRight(4f);
            TextButton searchButton = ScreenUI.createInteractiveButton("BUSCAR", game.skin, "toggle");
            searchButton.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            searchButton.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    search = field.getText();
                    refreshUI();
                }
            });
            controls.add(searchButton).width(84f).height(32f).padRight(10f);
            panel.add(controls).expandX().left().padTop(8f);
        } else {
            panel.add(ScreenUI.createSubtitle(game.skin, "Contratações concluídas por todos os clubes • Temporada "
                + game.league.getCurrentSeason())).left().padTop(10f);
        }
        return panel;
    }

    private Table createSigningHistory() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        List<io.github.some_example_name.model.FreeAgencySigning> history =
            new ArrayList<>(game.league.getFreeAgencyHistory(game.league.getCurrentSeason()));
        historySort.sort(history);
        panel.add(ScreenUI.createSectionTitle(game.skin, "CONTRATAÇÕES DA TEMPORADA (" + history.size() + ")"))
            .growX().left().padBottom(12f).row();
        Table list = new Table();
        list.top();
        Table header = ScreenUI.createTableHeaderRow();
        String[] headings = {"DATA", "JOGADOR", "CLUBE", "POS", "OVR", "SALÁRIO ANUAL", "DURAÇÃO"};
        float[] widths = {105f, 290f, 320f, 65f, 65f, 170f, 110f};
        for (int i = 0; i < headings.length; i++)
            header.add(historySort.header(game.skin, headings[i], Align.left, this::refreshUI)).width(widths[i]);
        list.add(header).growX().height(38f).row();
        java.text.SimpleDateFormat date = new java.text.SimpleDateFormat("dd/MM/yyyy");
        for (int i = 0; i < history.size(); i++) {
            io.github.some_example_name.model.FreeAgencySigning signing = history.get(i);
            Table row = ScreenUI.createRow(i);
            String[] values = {signing.date == 0 ? "—" : date.format(new java.util.Date(signing.date)),
                signing.playerName, signing.clubName, signing.position, String.valueOf(signing.overall),
                money(signing.annualSalary), getYearsText(signing.years)};
            for (int j = 0; j < values.length; j++) {
                Label cell = value(values[j], j == 5 ? ScreenUI.SUCCESS : Color.WHITE, Align.left);
                cell.setEllipsis(true);
                row.add(cell).width(widths[j]);
            }
            list.add(row).growX().height(46f).row();
        }
        if (history.isEmpty()) list.add(ScreenUI.createSubtitle(game.skin,
            "Nenhuma contratação registrada nesta temporada.")).pad(24f).row();
        ScreenUI.alignColumns(list, 1, 2);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow();
        return panel;
    }

    private TextButton tabButton(final String value, String label) {
        TextButton button = ScreenUI.createInteractiveButton(label, game.skin, "toggle");
        boolean active = value.equals(tab);
        button.setChecked(active);
        button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.setColor(Color.WHITE);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                tab = value;
                refreshUI();
            }
        });
        return button;
    }

    private TextButton targetsButton() {
        TextButton button = ScreenUI.createInteractiveButton("MEUS ALVOS", game.skin, "toggle");
        boolean active = "JOGADORES".equals(tab) && "★".equals(filter);
        button.setChecked(active); button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.addListener(new ClickListener() { @Override public void clicked(InputEvent event, float x, float y) {
            tab = "JOGADORES"; filter = "★"; refreshUI();
        }});
        return button;
    }

    private TextButton filterButton(final String value) {
        TextButton button = ScreenUI.createInteractiveButton(value, game.skin, "toggle");
        boolean active = value.equals(filter);
        button.setChecked(active);
        button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.setColor(Color.WHITE);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                filter = value;
                refreshUI();
            }
        });
        return button;
    }

    private Table createMarketBody() {
        Table body = new Table();
        body.add(createMarketTable()).grow().minWidth(0f).padRight(10f);
        body.add(createPlayerDetails()).width(410f).growY();
        return body;
    }

    private Table createMarketTable() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table list = new Table();
        Table header = ScreenUI.createTableHeaderRow();
        header.add(sort.header(game.skin, "#", Align.center, this::refreshUI)).width(34f);
        header.add(sort.header(game.skin, "JOGADOR", Align.left, this::refreshUI)).width(180f);
        header.add(sort.header(game.skin, "POS", Align.center, this::refreshUI)).width(52f);
        header.add(sort.header(game.skin, "IDADE", Align.center, this::refreshUI)).width(48f);
        header.add(sort.header(game.skin, "OVR", Align.center, this::refreshUI)).width(48f);
        header.add(sort.header(game.skin, "POT", Align.center, this::refreshUI)).width(48f);
        header.add(sort.header(game.skin, "PAÍS", Align.left, this::refreshUI)).width(105f);
        header.add(sort.header(game.skin, "PEDIDO SALARIAL", Align.center, this::refreshUI)).width(160f);
        header.add(InfoTooltips.attach(sort.header(game.skin, "INT", Align.center, this::refreshUI), game.skin,
            "INTERESSE DO JOGADOR", "1 a 5 estrelas",
            "reputação e qualidade do clube", "chance de ser titular",
            "preferência pessoal do atleta")).width(98f);
        list.add(header).growX().height(38f).row();

        List<Player> players = filteredPlayers();
        int index = 0;
        for (Player player : players) {
            list.add(createPlayerRow(player, index++)).growX().height(49f).row();
        }
        if (players.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin, "Nenhum agente livre corresponde aos filtros atuais.");
            empty.setAlignment(Align.center);
            list.add(empty).growX().height(70f);
        }
        ScreenUI.alignColumns(list, 1);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow();
        return panel;
    }

    private Table createPlayerRow(final Player player, int index) {
        Table row = ScreenUI.createRow(index);
        TextButton favourite = ScreenUI.createInteractiveButton(game.freeAgencyService.isFavourite(player) ? "★" : String.valueOf(index + 1), game.skin, "toggle");
        favourite.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        favourite.getLabel().setColor(game.freeAgencyService.isFavourite(player) ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT);
        favourite.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.freeAgencyService.toggleFavourite(player);
                refreshUI();
            }
        });
        row.add(favourite).width(34f).height(29f);
        row.add(PlayerPortrait.beside(player, 34f, value(player.getName(), Color.WHITE, Align.left))).width(180f).padLeft(5f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(52f).height(25f);
        row.add(value(String.valueOf(player.getAge()), Color.WHITE, Align.center)).width(48f);
        row.add(value(String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW, Align.center)).width(48f);
        row.add(value(io.github.some_example_name.model.PlayerPotentialDisplay.forViewer(player, club), ScreenUI.SUCCESS, Align.center)).width(48f);
        row.add(value(ScreenUI.shorten(player.getNationality(), 13), ScreenUI.MUTED_TEXT, Align.left)).width(105f);
        row.add(value(money(game.freeAgencyService.getRequestedAnnualSalary(player)) + "/ano", Color.WHITE, Align.center)).width(160f);
        row.add(createInterestMeter(player)).width(98f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selected = player;
                refreshUI();
            }
        });
        return row;
    }

    private Table createPlayerDetails() {
        Table panel = ScreenUI.createPanel();
        panel.top().left();
        if (selected == null) {
            panel.add(ScreenUI.createSubtitle(game.skin, "Selecione um jogador para ver a proposta.")).expand().center();
            return panel;
        }
        Player player = selected;
        Table title = new Table();
        title.add(ScreenUI.createSectionTitle(game.skin, "ALVO PRINCIPAL")).left().expandX();
        TextButton favourite = ScreenUI.createInteractiveButton(game.freeAgencyService.isFavourite(player) ? "★ FAVORITO" : "☆ FAVORITAR", game.skin, "toggle");
        favourite.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        favourite.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.freeAgencyService.toggleFavourite(player);
                refreshUI();
            }
        });
        title.add(favourite).width(120f).height(32f);
        panel.add(title).growX().row();

        Label name = ScreenUI.createBoldValue(game.skin, player.getName().toUpperCase(), StyleFactory.SOFT_YELLOW, Align.left);
        name.setFontScale(ScreenUI.TEXT_HEADING);
        panel.add(new PlayerPortrait(player, null).large()).size(190f).padTop(8f).row();
        panel.add(name).left().padTop(10f).row();
        panel.add(ScreenUI.createSubtitle(game.skin, player.getPosition() + " • " + player.getAge() + " anos • " + player.getNationality())).left().padTop(2f).row();
        panel.add(ScreenUI.createSubtitle(game.skin, "Agente livre • negociações podem alterar a pedida")).left().padTop(3f).row();

        Table ratings = new Table();
        ratings.add(status("OVR", String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW)).growX().padRight(6f);
        ratings.add(status("POTENCIAL", io.github.some_example_name.model.PlayerPotentialDisplay.forViewer(player, club), ScreenUI.SUCCESS)).growX();
        panel.add(ratings).growX().padTop(12f).row();

        TechnicalAttributes attrs = player.getTechnicalAttributes();
        Table attributes = new Table();
        attributes.add(attribute("ATA", attrs.getAtaque())).growX();
        attributes.add(attribute("PAS", attrs.getPasse())).growX();
        attributes.add(attribute("DEF", attrs.getDefesa())).growX();
        attributes.add(attribute("FIS", attrs.getFisico())).growX();
        attributes.add(attribute("DRI", attrs.getDrible())).growX();
        panel.add(attributes).growX().padTop(12f).row();

        long demand = game.freeAgencyService.getRequestedAnnualSalary(player);
        int interest = game.freeAgencyService.getInterestStars(player, club);
        Table contract = ScreenUI.createSubtlePanel();
        contract.add(label("PEDIDO SALARIAL", money(demand) + " / ano", Color.WHITE)).left().expandX().row();
        contract.add(label("PREFERÊNCIA", getYearsText(game.freeAgencyService.getPreferredYears(player)), ScreenUI.MUTED_TEXT)).left().padTop(5f).row();
        contract.add(InfoTooltips.attach(label("INTERESSE", interestText(interest), interestColor(player)),
            game.skin, "INTERESSE DO JOGADOR", interest + " / 5 estrelas", interestFactors())).left().padTop(5f).row();
        contract.add(createInterestMeter(player)).left().padTop(5f).row();
        contract.add(label("CHANCE DE TITULARIDADE", game.freeAgencyService.getStarterChance(player, club) + "%", ScreenUI.SUCCESS)).left().padTop(5f);
        panel.add(contract).growX().padTop(12f).row();

        FreeAgencyService.Offer pending = pendingOffer(player);
        if (pending != null) {
            Label status = label("PROPOSTA " + pending.getStatus().getLabel(), pending.getDecisionMessage(), statusColor(pending.getStatus()));
            status.setWrap(true);
            panel.add(status).growX().padTop(14f).row();
        } else {
            TextButton makeOffer = ScreenUI.createInteractiveButton("FAZER PROPOSTA", game.skin);
            makeOffer.getLabel().setFontScale(ScreenUI.TEXT_BODY);
            makeOffer.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    showOfferDialog(player);
                }
            });
            panel.add(makeOffer).growX().height(44f).padTop(16f);
        }
        return panel;
    }

    private void showOfferDialog(final Player player) {
        final FreeAgencyService market = game.freeAgencyService;
        final int season = game.league.getCurrentSeason();
        final long requested = market.getRequestedAnnualSalary(player);
        final FreeAgencyService.Offer previous = market.findOffer(player);
        final boolean countered = previous != null && previous.getStatus() == FreeAgencyService.OfferStatus.COUNTER_OFFER;
        final long asked = countered ? previous.getCounterAnnualSalary() : requested;
        final String[] answer = {""};
        NegotiationDesk.Case deal = new NegotiationDesk.Case() {
            @Override long asking(int duration) { return asked; }
            @Override int chance(long offered, int duration) {
                int odds = market.estimateAcceptanceChance(player, club, offered, duration);
                // Primeiro ele precisa concordar com os termos; depois a oferta disputa com as de outros clubes.
                return Math.min(odds, io.github.some_example_name.model.PlayerNegotiation.acceptanceChance(
                    player.negotiationSession(club, season, "FREE_AGENCY"), requested, offered, duration, preferredYears, market.getInterestStars(player, club)));
            }
            @Override String gaugeTitle() { return "CHANCE ESTIMADA DE ACEITAR"; }
            @Override String reading(long offered, int duration) {
                if (offered < requested * 75L / 100L) return "Muito abaixo do mercado: ele nem vai considerar.";
                if (Math.abs(duration - preferredYears) > 1) return "Com essa duração ele não assina: deve pedir " + getYearsText(preferredYears) + ".";
                return offered >= asked ? "Atende à pedida. Outros clubes ainda podem oferecer mais."
                    : "Abaixo da pedida: ele pode ceder, recusar ou fazer uma contraproposta.";
            }
            @Override String yearNote(long offered, int duration) { return "chance " + chance(offered, duration) + "%"; }
            @Override String blocked(long offered, int duration) {
                return club.getFinance().isWithinHardCap(market.getProjectedPayroll(club, offered)) ? null
                    : "Esta oferta passaria do Hard Cap. Reduza o salário ou abra espaço na folha.";
            }
            @Override List<Object[]> shortcuts(int duration) {
                List<Object[]> list = new java.util.ArrayList<>();
                list.add(new Object[] {"MÍNIMO", (requested * 75L / 100L + 999L) / 1_000L * 1_000L});
                list.add(new Object[] {"PEDIDA", asked});
                list.add(new Object[] {"REFORÇADA", (asked * 115L / 100L) / 1_000L * 1_000L});
                return list;
            }
            @Override void impact(Table panel, long offered, int duration) {
                NegotiationDesk.payroll(game, panel, club, market.getProjectedPayroll(club, offered), offered, duration, String.valueOf(season + duration));
            }
            @Override NegotiationDesk.Reply send(long offered, int duration) {
                FreeAgencyService.Submission submission = market.submitOffer(club, player, offered, duration);
                answer[0] = submission.getMessage();
                return new NegotiationDesk.Reply(submission.isAccepted(), submission.getMessage(), 0L, 0);
            }
            @Override void signed(long offered, int duration) {
                game.requestAutosave();
                refreshUI();
                showMessage("OFERTA ENVIADA", answer[0]);
            }
        };
        NegotiationDesk.describe(deal, player, club);
        deal.eyebrow = "CONTRATAÇÃO DE JOGADOR LIVRE";
        deal.badge = "SEM CONTRATO";
        deal.portrait = new PlayerPortrait(player, club).large();
        deal.facts.add(new String[] {"Pedida", money(asked)});
        deal.facts.add(new String[] {"Chance de ser titular", market.getStarterChance(player, club) + "%"});
        deal.interest = createInterestMeter(player);
        deal.interestNote = interestText(market.getInterestStars(player, club));
        deal.preferredYears = market.getPreferredYears(player);
        deal.years = countered ? previous.getCounterYears() : deal.preferredYears;
        deal.floor = Math.max(1_000L, requested * 70L / 100L / 1_000L * 1_000L);
        deal.ceiling = requested * 150L / 100L / 1_000L * 1_000L;
        deal.step = Math.max(1_000L, Math.round(requested / 100_000d) * 1_000L);
        deal.salary = asked;
        deal.sendText = "ENVIAR OFERTA";
        deal.opening = countered ? "Minha contraproposta continua de pé: " + money(asked) + " por ano, " + getYearsText(previous.getCounterYears()) + "."
            : "Quero " + money(requested) + " por ano e " + getYearsText(deal.preferredYears) + " de contrato. Respondo no dia seguinte.";
        NegotiationDesk.open(game, stage, "contract-negotiation", deal);
    }

    private void showMessage(String title, String message) {
        Dialog dialog = new GameDialog(title, game.skin);
        Label text = new Label(message, game.skin);
        text.setWrap(true);
        text.setAlignment(Align.center);
        dialog.getContentTable().add(text).width(430f).pad(18f);
        dialog.button("OK", true);
        dialog.show(stage);
    }

    private List<Player> filteredPlayers() {
        List<Player> result = new ArrayList<>(game.freeAgencyService.getFreeAgents());
        result.removeIf(player -> !matchesFilter(player) || !player.getName().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)));
        result.sort(Comparator.comparing(Player::getName));
        sort.sort(result);
        return result;
    }

    private double shownPotential(Player player) {
        return TableSort.shownRating(io.github.some_example_name.model.PlayerPotentialDisplay.forViewer(player, club));
    }

    private long requestedSalary(Player player) { return game.freeAgencyService.getRequestedAnnualSalary(player); }

    private int interestOf(Player player) { return game.freeAgencyService.getInterestStars(player, club); }

    private boolean matchesFilter(Player player) {
        if ("★".equals(filter)) return game.freeAgencyService.isFavourite(player);
        String position = player.getPosition();
        if ("GK".equals(filter)) return "GK".equals(position);
        if ("DEF".equals(filter)) return position.matches("CB|LB|RB|LWB|RWB");
        if ("MEI".equals(filter)) return position.matches("CDM|CM|CAM|LM|RM");
        if ("ATA".equals(filter)) return position.matches("ST|CF|LW|RW");
        return true;
    }

    private FreeAgencyService.Offer pendingOffer(Player player) {
        FreeAgencyService.Offer offer = game.freeAgencyService.findOffer(player);
        return offer != null && offer.getStatus() == FreeAgencyService.OfferStatus.PENDING ? offer : null;
    }

    private Label value(String value, Color color, int align) {
        Label label = ScreenUI.createBoldValue(game.skin, value, color, align);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        return label;
    }

    private Label attribute(String shortName, int value) {
        return label(shortName, String.valueOf(value), value >= 85 ? ScreenUI.SUCCESS : Color.WHITE);
    }

    private Label label(String key, String value, Color color) {
        Label label = ScreenUI.createSubtitle(game.skin, key + ": " + value);
        label.setColor(color);
        return label;
    }

    private String money(long amount) { return Money.format(amount); }

    private Table createInterestMeter(Player player) {
        int interest = Math.max(0, Math.min(5, game.freeAgencyService.getInterestStars(player, club)));
        Table meter = ScreenUI.createBlockProgress(game.skin, interest * 20.0, 5, interestColor(player));
        meter.setName("interest-meter");
        meter.add(value(interest + "/5", interestColor(player), Align.center)).padLeft(5f);
        return InfoTooltips.attach(meter, game.skin, "INTERESSE DO JOGADOR", interest + " / 5 estrelas", interestFactors());
    }

    private String[] interestFactors() {
        return new String[]{"reputação e qualidade do clube", "chance de ser titular",
            "preferência pessoal do atleta"};
    }

    private String getYearsText(int years) {
        return years + (years == 1 ? " ano" : " anos");
    }

    private String interestText(int stars) {
        return stars >= 5 ? "QUER MUITO VIR" : stars == 4 ? "ALTO" : stars == 3 ? "NEUTRO" : stars == 2 ? "BAIXO" : "MUITO BAIXO";
    }

    private Color interestColor(Player player) {
        int stars = game.freeAgencyService.getInterestStars(player, club);
        return stars >= 4 ? ScreenUI.SUCCESS : stars <= 2 ? ScreenUI.DANGER : StyleFactory.SOFT_YELLOW;
    }

    private Color statusColor(FreeAgencyService.OfferStatus status) {
        return status == FreeAgencyService.OfferStatus.ACCEPTED ? ScreenUI.SUCCESS
            : status == FreeAgencyService.OfferStatus.REJECTED ? ScreenUI.DANGER : StyleFactory.SOFT_YELLOW;
    }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0.02f, 0.05f, 0.04f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() { stage.dispose(); }
}
