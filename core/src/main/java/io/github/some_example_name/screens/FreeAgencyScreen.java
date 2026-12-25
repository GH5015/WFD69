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
import io.github.some_example_name.utils.ClubCrest;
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
        .column("PROPOSTAS", Comparator.comparingInt((Player player) -> bidsOn(player)))
        .column("PREFERIDO HOJE", Comparator.comparing((Player player) -> leaderOf(player)))
        .column("VOCÊ", Comparator.comparingInt((Player player) -> placeFor(player)))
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
        game.freeAgencyService.runOfferWindow(club);
        if (showSigningDay()) return;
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

    /** Depois da janela, o dia das assinaturas abre antes de qualquer outra coisa. */
    private boolean showSigningDay() {
        if (!game.freeAgencyService.hasUnseenSigningDay()) return false;
        SigningDayDialog.show(stage, game, club, () -> {
            refreshUI();
            game.collectFreeAgencyDecisions();
            Moments.showPendingSignings(stage, game, club);
        });
        return true;
    }

    private boolean bidding() { return SeasonCalendar.isOfferWindowOpen(game.league); }

    private int today() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTime(game.league.getCurrentDate());
        return calendar.get(java.util.Calendar.DAY_OF_MONTH);
    }

    /** Avança e mostra o que mudou; dentro da janela a tela continua aqui, é aqui que se responde aos rivais. */
    private void advance(final int days) {
        DayAdvanceTransition.play(stage, game, days, () -> {
            Screen screenBefore = game.getScreen();
            for (int i = 0; i < days; i++) {
                CareerOverlay.advanceOneDay(game, club);
                if (screenBefore != game.getScreen()) return;
                if (game.league.getPendingIncomingTradeOffer() != null) break;
            }
            if (!"PROPOSTAS".equals(tab) || !bidding()) tab = "JOGADORES";
            refreshUI();
            if (showSigningDay()) return;
            if (!TradeSearchDialog.receiveOffer(stage, game, club, bidding() ? this::refreshUI : this::reviewDay) && !bidding()) reviewDay();
        });
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        List<Player> listed = filteredPlayers();
        if (selected == null || !game.freeAgencyService.getFreeAgents().contains(selected) || "PROPOSTAS".equals(tab) && !listed.contains(selected))
            selected = !listed.isEmpty() ? listed.get(0) : game.freeAgencyService.getFreeAgents().isEmpty() ? null : game.freeAgencyService.getFreeAgents().get(0);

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
                advance(1);
            }
        });
        KeyboardShortcuts.bind(stage, Input.Keys.SPACE, advance);
        advance.setWidth(200f);
        boolean marketOpen = SeasonCalendar.isFreeAgentSigningOpen(game.league);
        boolean preview = SeasonCalendar.isExclusiveOwnFreeAgentRenewalPeriod(game.league);
        page.add(ScreenUI.createHeader(game.skin, bidding() ? "JANELA DE PROPOSTAS" : "FREE AGENCY", SeasonCalendar.getFreeAgencyStatus(game.league) + " • WFL " + game.league.getCurrentSeason(), null, advance))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(8f).row();
        page.add(createCompactFinanceStrip()).growX().height(78f).padBottom(8f).row();
        if (bidding() || preview) page.add(createWindowTimeline(preview)).growX().height(96f).padBottom(8f).row();
        if (marketOpen || preview || "HISTÓRICO".equals(tab)) {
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
        long room = Math.max(0L, hardCap - payroll - (bidding() ? game.freeAgencyService.getCommittedSalaries(club, null) : 0L));
        Color color = payroll > hardCap ? ScreenUI.DANGER : payroll > cap ? ScreenUI.WARNING : ScreenUI.SUCCESS;
        Table strip = ScreenUI.createSubtlePanel();
        strip.add(status("SALARY CAP", money(cap), StyleFactory.SOFT_YELLOW)).width(180f).padRight(8f);
        strip.add(status("FOLHA ATUAL", money(payroll), color)).width(180f).padRight(8f);
        strip.add(status("ESPAÇO NO HARD CAP", money(room), ScreenUI.SUCCESS)).width(195f).padRight(10f);
        long promised = bidding() ? game.freeAgencyService.getCommittedSalaries(club, null) : 0L;
        if (bidding()) {
            strip.add(status("EM PROPOSTAS", money(promised), promised > 0 ? ScreenUI.WARNING : ScreenUI.MUTED_TEXT)).width(180f).padRight(8f);
            int squad = club.getSquad().size(), offers = game.freeAgencyService.getClubBids(club).size();
            strip.add(status("ELENCO + PROPOSTAS", squad + " + " + offers + " de " + io.github.some_example_name.model.TradeRulesValidator.MAX_ROSTER_SIZE, Color.WHITE)).width(215f).padRight(10f);
        }
        strip.add(ScreenUI.createBlockProgress(game.skin, hardCap == 0 ? 0 : (payroll + promised) * 100d / hardCap, 14, color)).growX().height(12f);
        return strip;
    }

    private int pendingOfferCount() {
        int count = 0;
        for (FreeAgencyService.Offer offer : game.freeAgencyService.getUserOffers())
            if (offer.getStatus() == FreeAgencyService.OfferStatus.PENDING) count++;
        return count;
    }

    /** Os dias da janela em fila, até o das assinaturas. */
    private Table createWindowTimeline(boolean preview) {
        Table panel = ScreenUI.createSubtlePanel();
        panel.setName("offer-window");
        panel.pad(8f, 14f, 8f, 14f);
        int day = today(), left = SeasonCalendar.SIGNING_DAY - day, opening = SeasonCalendar.OFFERS_DAY - day;
        Table copy = new Table();
        copy.left();
        Label title = value(preview ? "PROPOSTAS ABREM EM " + getDaysText(opening).toUpperCase(Locale.ROOT)
            : left == 1 ? "ÚLTIMO DIA DE PROPOSTAS" : "ASSINATURAS EM " + getDaysText(left).toUpperCase(Locale.ROOT), StyleFactory.SOFT_YELLOW, Align.left);
        title.setFontScale(ScreenUI.TEXT_VALUE);
        copy.add(title).growX().minWidth(0f).row();
        Label rule = ScreenUI.createSubtitle(game.skin, preview
            ? "Estude o mercado e marque seus alvos. Seus jogadores em fim de contrato ainda podem renovar."
            : "Todos os clubes propõem, ninguém assina. Os rivais respondem a cada dia, e uma última vez antes da decisão.");
        rule.setWrap(true);
        copy.add(rule).growX().minWidth(0f).padTop(3f);
        panel.add(copy).growX().minWidth(0f).padRight(16f);
        for (int number = SeasonCalendar.OFFERS_DAY; number <= SeasonCalendar.SIGNING_DAY; number++) {
            boolean now = number == day, past = number < day, signing = number == SeasonCalendar.SIGNING_DAY;
            Table cell = new Table();
            cell.background(StyleFactory.createRoundedPanel(now ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP,
                now ? StyleFactory.GOLD : signing ? StyleFactory.DARK_GOLD : StyleFactory.BORDER_SUBTLE));
            Label date = value(number + " NOV", now ? StyleFactory.SOFT_YELLOW : past ? ScreenUI.MUTED_TEXT : Color.WHITE, Align.center);
            date.setFontScale(ScreenUI.TEXT_VALUE);
            cell.add(date).row();
            Label what = ScreenUI.createSubtitle(game.skin, now ? "HOJE" : past ? "✓" : signing ? "DECISÃO" : "OFERTAS");
            what.setFontScale(ScreenUI.TEXT_CAPTION);
            what.setColor(signing ? StyleFactory.SOFT_YELLOW : past ? ScreenUI.SUCCESS : ScreenUI.MUTED_TEXT);
            cell.add(what).padTop(2f);
            panel.add(cell).width(signing ? 112f : 92f).growY().padRight(6f);
        }
        if (!preview && left > 1) {
            TextButton skip = ScreenUI.createSecondaryButton(game.skin, "IR À DECISÃO");
            skip.setName("offer-window-skip");
            skip.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            skip.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { advance(left); }
            });
            panel.add(skip).width(170f).height(46f).padLeft(8f);
        }
        return panel;
    }

    private Table createMarketClosedPanel() {
        Table panel = ScreenUI.createPanel();
        panel.add(ScreenUI.createSectionTitle(game.skin, "MERCADO FECHADO")).center().padBottom(10f).row();
        Label message = ScreenUI.createValueLabel(
            game.skin,
            "De 6 a 10 de novembro todos os clubes fazem propostas, e no dia 11 os jogadores decidem.\nQuem sobrar pode ser contratado dia a dia, até os próximos playoffs.",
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
        if (bidding()) {
            TextButton mine = tabButton("PROPOSTAS", "MINHAS PROPOSTAS (" + game.freeAgencyService.getClubBids(club).size() + ")");
            mine.setName("offer-window-mine");
            tabs.add(mine).width(215f).height(34f).padRight(5f);
        }
        tabs.add(tabButton("HISTÓRICO", "HISTÓRICO")).width(130f).height(34f);
        final io.github.some_example_name.model.OfferWindow window = game.freeAgencyService.getOfferWindow();
        if (window.isDecided() && !window.getDecisions().isEmpty() && "OFFSEASON".equals(game.league.getCurrentStage())) {
            TextButton results = ScreenUI.createSecondaryButton(game.skin, "DIA DAS ASSINATURAS");
            results.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            results.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { SigningDayDialog.show(stage, game, club, null); }
            });
            tabs.add(results).width(215f).height(34f).padLeft(5f);
        }
        panel.add(tabs).expandX().left().padBottom(5f).row();

        if (!"HISTÓRICO".equals(tab)) {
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
        list.top();
        Table header = ScreenUI.createTableHeaderRow();
        header.add(sort.header(game.skin, "#", Align.center, this::refreshUI)).width(34f);
        header.add(sort.header(game.skin, "JOGADOR", Align.left, this::refreshUI)).width(180f);
        header.add(sort.header(game.skin, "POS", Align.center, this::refreshUI)).width(52f);
        header.add(sort.header(game.skin, "IDADE", Align.center, this::refreshUI)).width(48f);
        header.add(sort.header(game.skin, "OVR", Align.center, this::refreshUI)).width(48f);
        header.add(sort.header(game.skin, "POT", Align.center, this::refreshUI)).width(48f);
        if (!bidding()) header.add(sort.header(game.skin, "PAÍS", Align.left, this::refreshUI)).width(105f);
        header.add(sort.header(game.skin, "PEDIDO SALARIAL", Align.center, this::refreshUI)).width(160f);
        if (bidding()) {
            header.add(sort.header(game.skin, "PROPOSTAS", Align.center, this::refreshUI)).width(90f);
            header.add(sort.header(game.skin, "PREFERIDO HOJE", Align.left, this::refreshUI)).width(190f);
            header.add(sort.header(game.skin, "VOCÊ", Align.center, this::refreshUI)).width(86f);
        }
        header.add(InfoTooltips.attach(sort.header(game.skin, "INT", Align.center, this::refreshUI), game.skin,
            "INTERESSE DO JOGADOR", "1 a 5 estrelas",
            "reputação e qualidade do clube", "chance de ser titular",
            "preferência pessoal do atleta")).width(bidding() ? 86f : 98f);
        list.add(header).growX().height(38f).row();

        List<Player> players = filteredPlayers();
        int index = 0;
        for (Player player : players) {
            list.add(createPlayerRow(player, index++)).growX().height(49f).row();
        }
        if (players.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin, "PROPOSTAS".equals(tab)
                ? "Você ainda não fez propostas. Escolha um jogador na lista e entre na disputa." : "Nenhum agente livre corresponde aos filtros atuais.");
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
        if (!bidding()) row.add(value(ScreenUI.shorten(player.getNationality(), 13), ScreenUI.MUTED_TEXT, Align.left)).width(105f);
        row.add(value(money(game.freeAgencyService.getRequestedAnnualSalary(player)) + "/ano", Color.WHITE, Align.center)).width(160f);
        if (bidding()) {
            List<io.github.some_example_name.model.OfferWindow.Bid> bids = game.freeAgencyService.getBids(player);
            row.add(value(bids.isEmpty() ? "—" : String.valueOf(bids.size()), bids.size() >= 4 ? ScreenUI.WARNING : Color.WHITE, Align.center)).width(90f);
            Table leader = new Table();
            leader.left();
            if (bids.isEmpty()) leader.add(value("Ninguém ainda", ScreenUI.MUTED_TEXT, Align.left)).left();
            else {
                Club first = bids.get(0).getClub();
                leader.add(new ClubCrest(first)).size(30f).padRight(6f);
                Label name = value(first.getName(), first == club ? ScreenUI.SUCCESS : StyleFactory.CREME_AGED, Align.left);
                name.setEllipsis(true);
                leader.add(name).growX().minWidth(0f);
            }
            row.add(leader).width(190f);
            int place = placeOf(bids);
            row.add(value(place == 0 ? "—" : place + "º", place == 0 ? ScreenUI.MUTED_TEXT : place == 1 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.center)).width(86f);
        }
        row.add(createInterestMeter(player)).width(bidding() ? 86f : 98f);
        row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                selected = player;
                refreshUI();
            }
        });
        return row;
    }

    private int placeOf(List<io.github.some_example_name.model.OfferWindow.Bid> ranking) {
        for (int i = 0; i < ranking.size(); i++) if (ranking.get(i).getClub() == club) return i + 1;
        return 0;
    }

    /** Durante a janela o lado direito é o leilão do jogador: quem ofereceu quanto, na ordem dele. */
    private Table createBidPanel(final Player player) {
        final FreeAgencyService market = game.freeAgencyService;
        List<io.github.some_example_name.model.OfferWindow.Bid> bids = market.getBids(player);
        int place = placeOf(bids);
        Table panel = ScreenUI.createPanel();
        panel.setName("offer-window-bids");
        panel.top().left();
        Table top = new Table();
        top.add(new PlayerPortrait(player, null).large()).size(118f).padRight(14f);
        Table copy = new Table();
        Label name = ScreenUI.createBoldValue(game.skin, player.getName().toUpperCase(Locale.ROOT), StyleFactory.SOFT_YELLOW, Align.left);
        name.setFontScale(ScreenUI.TEXT_VALUE);
        name.setWrap(true);
        copy.add(name).growX().minWidth(0f).row();
        copy.add(ScreenUI.createSubtitle(game.skin, player.getPosition() + " • " + player.getAge() + " anos • " + player.getNationality())).left().padTop(3f).row();
        copy.add(label("OVR", player.getOverall() + "   POT: " + io.github.some_example_name.model.PlayerPotentialDisplay.forViewer(player, club), Color.WHITE)).left().padTop(3f).row();
        copy.add(createInterestMeter(player)).left().padTop(5f);
        top.add(copy).growX().minWidth(0f);
        panel.add(top).growX().row();
        TechnicalAttributes attrs = player.getTechnicalAttributes();
        Table attributes = new Table();
        attributes.add(attribute("ATA", attrs.getAtaque())).growX();
        attributes.add(attribute("PAS", attrs.getPasse())).growX();
        attributes.add(attribute("DEF", attrs.getDefesa())).growX();
        attributes.add(attribute("FIS", attrs.getFisico())).growX();
        attributes.add(attribute("DRI", attrs.getDrible())).growX();
        panel.add(attributes).growX().padTop(10f).row();
        panel.add(label("PEDE", money(market.getRequestedAnnualSalary(player)) + "/ano por " + getYearsText(market.getPreferredYears(player))
            + "  •  titular " + market.getStarterChance(player, club) + "%", ScreenUI.MUTED_TEXT)).left().padTop(8f).row();

        panel.add(ScreenUI.createSectionTitle(game.skin, bids.isEmpty() ? "NENHUMA PROPOSTA" : "PROPOSTAS NA MESA (" + bids.size() + ")")).left().padTop(12f).padBottom(6f).row();
        Table list = new Table();
        list.top();
        if (bids.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin, "Nenhum clube se mexeu até agora. Uma proposta sua sai na frente.");
            empty.setWrap(true);
            list.add(empty).growX().minWidth(0f);
        }
        for (int i = 0; i < bids.size(); i++) {
            io.github.some_example_name.model.OfferWindow.Bid bid = bids.get(i);
            boolean mine = bid.getClub() == club;
            Table row = new Table();
            row.background(StyleFactory.createRoundedPanel(mine ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP, mine ? StyleFactory.GOLD : StyleFactory.BORDER_SUBTLE));
            row.pad(4f, 8f, 4f, 8f);
            row.add(value((i + 1) + "º", i == 0 ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT, Align.left)).width(30f);
            row.add(new ClubCrest(bid.getClub())).size(34f).padRight(8f);
            Label who = value(mine ? "Você" : bid.getClub().getName(), mine ? ScreenUI.SUCCESS : Color.WHITE, Align.left);
            who.setEllipsis(true);
            row.add(who).growX().minWidth(0f);
            row.add(value((bid.isRaised() ? "↑ " : "") + money(bid.getAnnualSalary()), bid.isRaised() ? ScreenUI.WARNING : Color.WHITE, Align.right)).padLeft(6f);
            row.add(value(getYearsText(bid.getYears()), ScreenUI.MUTED_TEXT, Align.right)).width(58f);
            list.add(row).growX().height(46f).padBottom(4f).row();
        }
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f).row();

        if (place > 0) {
            io.github.some_example_name.model.OfferWindow.Bid bid = bids.get(place - 1);
            int chance = market.estimateAcceptanceChance(player, club, bid.getAnnualSalary(), bid.getYears());
            Label reading = ScreenUI.createSubtitle(game.skin, place == 1 ? "Você lidera. Chance de resistir à última resposta dos rivais: " + chance + "%."
                : "Outro clube agrada mais hoje. Melhore a proposta para voltar à disputa.");
            reading.setColor(place == 1 ? ScreenUI.SUCCESS : ScreenUI.WARNING);
            reading.setWrap(true);
            panel.add(reading).growX().minWidth(0f).padTop(8f).row();
        }
        Table actions = new Table();
        TextButton offer = ScreenUI.createPrimaryButton(game.skin, place > 0 ? "MUDAR PROPOSTA" : "FAZER PROPOSTA");
        offer.setName("offer-window-bid");
        offer.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        offer.addListener(new ClickListener() { @Override public void clicked(InputEvent event, float x, float y) { showOfferDialog(player); } });
        actions.add(offer).growX().height(48f);
        if (place > 0) {
            TextButton withdraw = ScreenUI.createSecondaryButton(game.skin, "RETIRAR");
            withdraw.setName("offer-window-withdraw");
            withdraw.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            withdraw.addListener(new ClickListener() { @Override public void clicked(InputEvent event, float x, float y) {
                market.withdrawOffer(club, player);
                game.requestAutosave();
                refreshUI();
            } });
            actions.add(withdraw).width(120f).height(48f).padLeft(8f);
        }
        panel.add(actions).growX().padTop(10f);
        return panel;
    }

    private Table createPlayerDetails() {
        Table panel = ScreenUI.createPanel();
        panel.top().left();
        if (selected == null) {
            panel.add(ScreenUI.createSubtitle(game.skin, "Selecione um jogador para ver a proposta.")).expand().center();
            return panel;
        }
        Player player = selected;
        if (bidding()) return createBidPanel(player);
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
        panel.add(new PlayerPortrait(player, null).large()).size(SeasonCalendar.isFreeAgentSigningOpen(game.league) ? 190f : 120f).padTop(8f).row();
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
            final TextButton makeOffer = ScreenUI.createInteractiveButton("FAZER PROPOSTA", game.skin);
            makeOffer.getLabel().setFontScale(ScreenUI.TEXT_BODY);
            if (!SeasonCalendar.isFreeAgentSigningOpen(game.league)) {
                makeOffer.setText("PROPOSTAS A PARTIR DE " + SeasonCalendar.OFFERS_DAY + " NOV");
                makeOffer.setDisabled(true);
            }
            makeOffer.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    if (!makeOffer.isDisabled()) showOfferDialog(player);
                }
            });
            panel.add(makeOffer).growX().height(44f).padTop(16f);
        }
        return panel;
    }

    private static String getDaysText(int days) { return days <= 1 ? "1 dia" : days + " dias"; }

    private void showOfferDialog(final Player player) {
        final FreeAgencyService market = game.freeAgencyService;
        final long requested = market.getRequestedAnnualSalary(player);
        final FreeAgencyService.Offer previous = market.findOffer(player);
        final boolean countered = previous != null && previous.getStatus() == FreeAgencyService.OfferStatus.COUNTER_OFFER;
        final boolean disputed = countered && previous.getRivalClub() != null;
        final boolean auction = bidding();
        final io.github.some_example_name.model.OfferWindow.Bid standing = standing(player);
        final String[] answer = {""};
        NegotiationDesk.Case deal = new NegotiationDesk.Case() {
            @Override long asking(int duration) { return market.getAskingSalary(player, club, duration); }
            @Override int chance(long offered, int duration) { return market.estimateAcceptanceChance(player, club, offered, duration); }
            @Override String gaugeTitle() { return disputed || auction ? "CHANCE DE VENCER A DISPUTA" : "CHANCE DE FECHAR NA PRÓXIMA RESPOSTA"; }
            @Override String reading(long offered, int duration) {
                if (offered < requested * io.github.some_example_name.model.PlayerNegotiation.INSULT_RATIO) return "Muito abaixo do mercado: ele nem vai considerar.";
                if (auction) return readBid(player, offered, duration, chance(offered, duration));
                if (disputed) return offered >= asking(duration) ? "Cobre a proposta de " + previous.getRivalClub().getName() + ": ele escolhe você."
                    : "Não cobre " + previous.getRivalClub().getName() + ": com este valor ele assina com eles.";
                if (offered >= asking(duration)) return "Atende à pedida. Se um rival oferecer mais, ele avisa e você pode cobrir.";
                return NegotiationDesk.reading(offered, asking(duration), chance(offered, duration), market.getRoundsLeft(player, club));
            }
            @Override String yearNote(long offered, int duration) { return "pede " + money(asking(duration)); }
            @Override String blocked(long offered, int duration) {
                return club.getFinance().isWithinHardCap(market.getProjectedPayroll(club, player, offered)) ? null
                    : auction ? "Somada às suas outras propostas, passaria do Hard Cap. Retire alguma ou reduza o salário."
                    : "Esta oferta passaria do Hard Cap. Reduza o salário ou abra espaço na folha.";
            }
            @Override List<Object[]> shortcuts(int duration) {
                List<Object[]> list = new java.util.ArrayList<>();
                long asked = asking(duration);
                if (auction) {
                    long pedida = market.getRequestedAnnualSalary(player), lead = market.getLeadingSalary(player, club, duration);
                    list.add(new Object[] {"PEDIDA", pedida});
                    if (lead > 0L) list.add(new Object[] {"LIDERAR", Math.max(lead, pedida * 3L / 4L / 1_000L * 1_000L + 1_000L)});
                    list.add(new Object[] {"BLINDAR", pedida * 130L / 100L / 1_000L * 1_000L});
                    return list;
                }
                if (!disputed) list.add(new Object[] {"BARGANHA", NegotiationDesk.bargain(asked)});
                list.add(new Object[] {disputed ? "COBRIR" : "PEDIDA", asked});
                list.add(new Object[] {"REFORÇADA", (asked * 110L / 100L) / 1_000L * 1_000L});
                return list;
            }
            @Override void impact(Table panel, long offered, int duration) {
                NegotiationDesk.payroll(game, panel, club, market.getProjectedPayroll(club, player, offered), offered, duration, String.valueOf(game.league.getContractSeason() + duration));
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
        deal.facts.add(new String[] {"Pedida inicial", money(requested)});
        deal.facts.add(new String[] {"Chance de ser titular", market.getStarterChance(player, club) + "%"});
        if (disputed) deal.facts.add(new String[] {"Oferta rival", money(previous.getRivalSalary())});
        deal.interest = createInterestMeter(player);
        deal.interestNote = interestText(market.getInterestStars(player, club));
        deal.preferredYears = market.getPreferredYears(player);
        deal.years = countered ? previous.getCounterYears() : deal.preferredYears;
        deal.floor = Math.max(1_000L, requested * 70L / 100L / 1_000L * 1_000L);
        deal.ceiling = requested * 150L / 100L / 1_000L * 1_000L;
        deal.step = Math.max(1_000L, Math.round(requested / 100_000d) * 1_000L);
        deal.salary = deal.asking(deal.years);
        deal.sendText = auction && standing != null ? "MUDAR PROPOSTA" : "ENVIAR OFERTA";
        if (auction) {
            int rivals = market.getBidCount(player) - (standing == null ? 0 : 1);
            deal.eyebrow = "JANELA DE PROPOSTAS";
            deal.badge = rivals == 0 ? "SEM RIVAIS" : rivals == 1 ? "1 RIVAL" : rivals + " RIVAIS";
            io.github.some_example_name.model.OfferWindow.Bid best = null;
            for (io.github.some_example_name.model.OfferWindow.Bid bid : market.getBids(player)) if (bid.getClub() != club) { best = bid; break; }
            if (best != null) deal.facts.add(new String[] {"Melhor rival", money(best.getAnnualSalary()) + ", " + getYearsText(best.getYears())});
            if (standing != null) {
                deal.years = standing.getYears();
                deal.salary = standing.getAnnualSalary();
            }
        }
        deal.opening = auction ? "Estou ouvindo todo mundo e decido no dia " + SeasonCalendar.SIGNING_DAY + " de novembro. Quero " + money(requested)
                + " por ano e " + getYearsText(deal.preferredYears) + ", mas o projeto também conta."
            : disputed ? previous.getRivalClub().getName() + " me ofereceu " + money(previous.getRivalSalary()) + " por ano. Cubra com "
                + money(deal.salary) + " e fico com vocês. Decido em " + getDaysText(previous.getReplyDays()) + "."
            : countered ? "Minha contraproposta continua de pé: " + money(deal.salary) + " por ano, " + getYearsText(previous.getCounterYears()) + "."
            : "Quero " + money(requested) + " por ano e " + getYearsText(deal.preferredYears) + " de contrato. Respondo no dia seguinte.";
        NegotiationDesk.open(game, stage, "contract-negotiation", deal);
    }

    private io.github.some_example_name.model.OfferWindow.Bid standing(Player player) {
        for (io.github.some_example_name.model.OfferWindow.Bid bid : game.freeAgencyService.getBids(player)) if (bid.getClub() == club) return bid;
        return null;
    }

    private String readBid(Player player, long offered, int duration, int chance) {
        long lead = game.freeAgencyService.getLeadingSalary(player, club, duration);
        if (lead < 0L) return "Outro clube o atrai mais: só dinheiro não basta. Tente outra duração.";
        if (offered < lead) return "Ainda atrás de um rival. Para liderar hoje: " + money(lead) + " por ano.";
        if (chance == 0) return "Lidera, mas abaixo do que ele aceita ganhar.";
        return chance >= 70 ? "Lidera com folga. Difícil alguém alcançar."
            : chance >= 35 ? "Lidera, mas os rivais ainda podem responder." : "Lidera por pouco. Conte com uma resposta dos rivais.";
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
        if ("PROPOSTAS".equals(tab)) result.removeIf(player -> standing(player) == null);
        result.removeIf(player -> !matchesFilter(player) || !player.getName().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)));
        result.sort(Comparator.comparing(Player::getName));
        sort.sort(result);
        return result;
    }

    private double shownPotential(Player player) {
        return TableSort.shownRating(io.github.some_example_name.model.PlayerPotentialDisplay.forViewer(player, club));
    }

    private long requestedSalary(Player player) { return game.freeAgencyService.getRequestedAnnualSalary(player); }

    private int bidsOn(Player player) { return game.freeAgencyService.getBidCount(player); }

    private String leaderOf(Player player) {
        List<io.github.some_example_name.model.OfferWindow.Bid> bids = game.freeAgencyService.getBids(player);
        return bids.isEmpty() ? "~" : bids.get(0).getClub().getName();
    }

    private int placeFor(Player player) {
        int place = game.freeAgencyService.getBidPlace(player, club);
        return place == 0 ? Integer.MIN_VALUE : -place;
    }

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
