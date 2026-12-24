package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.AttendanceService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.ClubFacility;
import io.github.some_example_name.model.LeagueEconomy;
import io.github.some_example_name.model.EconomicPower;
import io.github.some_example_name.model.FinancialHealthState;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.utils.LineChart;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Para onde o caixa vai, de onde vem o dinheiro e o que dá para decidir agora. */
public class FinancesScreen implements Screen {
    static final String[] MONTHS = {"JAN", "FEV", "MAR", "ABR", "MAI", "JUN", "JUL", "AGO", "SET", "OUT", "NOV", "DEZ"};
    private static final int SHOWN_MONTHS = 12;
    private static final int PROJECTED_MONTHS = 3;

    private final Main game;
    private final Club club;
    private final ClubFinance finance;
    private final Stage stage = new Stage(new ResponsiveViewport());
    private final Texture starTexture = ScreenUI.loadTintableIcon("Icons8/icons8-estrela-48.png");

    public FinancesScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.finance = club.getFinance();
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
    }

    private void refreshUI() {
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "FINANÇAS", club.getName().toUpperCase()))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        page.add(createHeadline()).growX().height(84f).padBottom(10f).row();

        Table left = new Table();
        left.add(createCashPanel()).grow().minHeight(0f).padBottom(10f).row();
        Table flows = new Table();
        flows.add(createRevenuePanel()).grow().uniformX().padRight(10f);
        flows.add(createExpensePanel()).grow().uniformX();
        left.add(flows).growX().height(352f);

        Table body = new Table();
        body.add(left).grow().minWidth(0f).padRight(10f);
        body.add(createDecisions()).width(480f).growY();
        page.add(body).grow().minHeight(0f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "FINANÇAS", true);
    }

    private Table createHeadline() {
        Table row = new Table();
        FinancialHealthState health = finance.getHealthState();
        long balance = finance.getBalance(), net = finance.getMonthlyNetResult();
        box(row, "CAIXA", Money.format(balance), balance >= 0 ? StyleFactory.GOLD : ScreenUI.DANGER);
        box(row, "RESULTADO DO MÊS", Money.signed(net), net >= 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER);
        box(row, "SAÚDE FINANCEIRA", health.getLabel().toUpperCase(), health.getColor());
        box(row, "VALOR DO CLUBE", Money.format(finance.getClubValuation()), StyleFactory.TEXT_PRIMARY);
        Table power = ScreenUI.createSubtlePanel();
        power.pad(4f, 11f, 4f, 11f);
        power.add(ScreenUI.createSubtitle(game.skin, "PODER ECONÔMICO")).padBottom(5f).row();
        power.add(ScreenUI.createStarRating(starTexture, EconomicPower.getDisplayStarRating(club), 24f));
        row.add(power).grow().uniformX();
        return row;
    }

    private void box(Table row, String name, String value, Color color) {
        row.add(ScreenUI.createStatusBox(game.skin, name, value, color)).grow().uniformX().padRight(8f);
    }

    // ---------------------------------------------------------------- caixa

    private Table createCashPanel() {
        Table panel = panel("EVOLUÇÃO DO CAIXA", "Parte apagada: previsão para os próximos " + PROJECTED_MONTHS + " meses");
        List<ClubFinance.MonthRecord> history = finance.getCashHistory();
        List<Double> points = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int index = Math.max(0, history.size() - SHOWN_MONTHS); index < history.size(); index++) {
            ClubFinance.MonthRecord month = history.get(index);
            points.add(month.balance / 1_000_000d);
            labels.add(MONTHS[month.month] + "/" + String.format("%02d", month.year % 100));
        }
        points.add(finance.getBalance() / 1_000_000d);
        labels.add("HOJE");
        int projected = points.size();
        Calendar calendar = Calendar.getInstance();
        if (game.league.getCurrentDate() != null) calendar.setTime(game.league.getCurrentDate());
        for (int ahead = 1; ahead <= PROJECTED_MONTHS; ahead++) {
            points.add((finance.getBalance() + finance.getProjectedMonthlyResult() * ahead) / 1_000_000d);
            labels.add(MONTHS[calendar.get(Calendar.MONTH)] + "/" + String.format("%02d", calendar.get(Calendar.YEAR) % 100));
            calendar.add(Calendar.MONTH, 1);
        }
        panel.add(new LineChart(game.skin, points, labels, 4d, StyleFactory.GOLD,
            value -> Money.format(Math.round(value * 1_000_000d)).replace("WFL$ ", "")).projectedFrom(projected)).grow();
        return panel;
    }

    // ---------------------------------------------------------------- receitas e despesas

    private Table createRevenuePanel() {
        long total = finance.getTotalMonthlyRevenue();
        Table panel = panel("RECEITAS DO MÊS", Money.format(total));
        long largest = Math.max(finance.getTvRevenue(), Math.max(finance.getTicketRevenue(), Math.max(finance.getShirtSalesRevenue(), finance.getPrizeMoneyRevenue())));
        flow(panel, "Direitos de TV", finance.getTvRevenue(), largest, ScreenUI.SUCCESS);
        flow(panel, "Bilheteria", finance.getTicketRevenue(), largest, ScreenUI.SUCCESS);
        flow(panel, "Venda de camisas", finance.getShirtSalesRevenue(), largest, ScreenUI.SUCCESS);
        flow(panel, "Premiações", finance.getPrizeMoneyRevenue(), largest, ScreenUI.SUCCESS);
        panel.add().expandY().row();
        Table season = new Table();
        season.add(ScreenUI.createSubtitle(game.skin, "Bilheteria na temporada")).left().expandX();
        season.add(ScreenUI.createBoldValue(game.skin, Money.format(finance.getSeasonTicketRevenue()), StyleFactory.SOFT_YELLOW, Align.right)).row();
        season.add(ScreenUI.createSubtitle(game.skin, "Prêmios na temporada")).left().padTop(6f);
        season.add(ScreenUI.createBoldValue(game.skin, Money.format(finance.getSeasonPrizeEarnings()), StyleFactory.SOFT_YELLOW, Align.right)).right().padTop(6f);
        panel.add(season).growX();
        return panel;
    }

    private Table createExpensePanel() {
        Table panel = panel("DESPESAS DO MÊS", Money.format(finance.getTotalMonthlyExpenses()));
        long largest = Math.max(finance.getPlayerSalariesExpense(), Math.max(finance.getInfrastructureExpense(),
            Math.max(finance.getStaffExpense(), Math.max(finance.getStadiumMaintenanceExpense(), finance.getMonthlyLuxuryTaxExpense()))));
        flow(panel, "Salários do elenco", finance.getPlayerSalariesExpense(), largest, ScreenUI.DANGER);
        flow(panel, "Administração e sede", finance.getInfrastructureExpense(), largest, ScreenUI.DANGER);
        flow(panel, "Estádio (condição " + club.getStadiumCondition() + "%)", finance.getStadiumMaintenanceExpense(), largest,
            club.getStadiumCondition() < 55 ? ScreenUI.WARNING : ScreenUI.DANGER);
        flow(panel, "Comissão técnica (" + finance.getStaffMemberCount() + ")", finance.getStaffExpense(), largest, ScreenUI.DANGER);
        flow(panel, facilityName(ClubFacility.TRAINING), finance.getTrainingExpense(), largest, ScreenUI.DANGER);
        flow(panel, facilityName(ClubFacility.MEDICAL), finance.getMedicalExpense(), largest, ScreenUI.DANGER);
        flow(panel, facilityName(ClubFacility.SCOUTING), finance.getScoutingExpense(), largest, ScreenUI.DANGER);
        if (finance.getMonthlyLuxuryTaxExpense() > 0L) {
            flow(panel, "Taxa de luxo", finance.getMonthlyLuxuryTaxExpense(), largest, ScreenUI.WARNING);
        }
        panel.add().expandY();
        return panel;
    }

    private String facilityName(ClubFacility facility) {
        String name = facility == ClubFacility.TRAINING ? "Treinamento" : facility == ClubFacility.MEDICAL ? "Médico" : "Scouting";
        return name + " (nível " + club.getFacilityLevel(facility) + ")";
    }

    /** Nome, barra proporcional ao maior item e valor. */
    private void flow(Table panel, String name, long value, long largest, Color color) {
        Table row = new Table();
        Label label = ScreenUI.createSubtitle(game.skin, name);
        label.setColor(StyleFactory.TEXT_SECONDARY);
        label.setEllipsis(true);
        row.add(label).width(205f).left();
        float share = largest <= 0L ? 0f : value / (float) largest;
        Table bar = new Table();
        bar.left();
        bar.add(new Image(StyleFactory.createSolid(color))).height(9f)
            .width(Value.percentWidth(Math.max(.01f, share), bar));
        row.add(bar).growX().minWidth(0f).padRight(12f);
        row.add(ScreenUI.createBoldValue(game.skin, Money.format(value), value == 0L ? ScreenUI.MUTED_TEXT : StyleFactory.TEXT_PRIMARY, Align.right)).width(130f);
        panel.add(row).growX().height(33f).row();
    }

    // ---------------------------------------------------------------- decisões

    private Table createDecisions() {
        Table panel = panel("DECISÕES DO MÊS", "");
        panel.add(createTicketCard()).grow().uniformY().padBottom(8f).row();

        long payroll = finance.getAnnualPayroll(), hardCap = finance.getHardCap();
        int used = (int) Math.round(payroll * 100d / hardCap);
        Color level = payroll > hardCap ? ScreenUI.DANGER : payroll > finance.getLuxuryTaxThreshold() ? ScreenUI.WARNING
            : payroll > finance.getSalaryCap() ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS;
        String room = payroll > finance.getLuxuryTaxThreshold()
            ? "A taxa de luxo custa " + Money.format(finance.getAnnualLuxuryTax()) + " por ano."
            : "Cabem mais " + Money.format(finance.getLuxuryTaxThreshold() - payroll) + " por ano antes da taxa de luxo.";
        panel.add(card("FOLHA SALARIAL", Money.format(payroll) + " de " + Money.format(hardCap), used, level, room,
            "CONTRATOS", () -> game.setScreen(new ContractRenewalScreen(game, club)))).grow().uniformY().padBottom(8f).row();

        int condition = club.getStadiumCondition();
        String stadium = club.isStadiumRenovationInProgress() ? "Obra em andamento no estádio."
            : condition < 55 ? "Gramado ruim encarece a manutenção. Vale tratar agora."
            : "Manutenção de " + Money.format(finance.getStadiumMaintenanceExpense()) + " por mês.";
        panel.add(card("ESTÁDIO", "Condição " + condition + "%", condition,
            condition < 55 ? ScreenUI.DANGER : condition < 75 ? ScreenUI.WARNING : ScreenUI.SUCCESS, stadium,
            "ESTÁDIO", () -> game.setScreen(ClubProfileScreen.stadium(game, club)))).grow().uniformY().padBottom(8f).row();

        long reserve = finance.getTotalMonthlyExpenses();
        double months = reserve <= 0L ? 12d : Math.max(0d, finance.getBalance() / (double) reserve);
        panel.add(card("RESERVA DE CAIXA", months >= 24d ? "Mais de 2 anos" : (int) months + (months >= 1d && months < 2d ? " mês" : " meses"),
            (int) Math.min(100d, months * 100d / 12d), months < 3d ? ScreenUI.DANGER : months < 6d ? ScreenUI.WARNING : ScreenUI.SUCCESS,
            months >= 6d ? "Há folga para investir em comissão e estruturas." : "Tempo que o caixa paga as despesas sem receita.",
            "COMISSÃO", () -> game.setScreen(new StaffScreen(game, club)))).grow().uniformY();
        return panel;
    }

    private Table card(String name, String value, int percent, Color color, String advice, String action, Runnable open) {
        Table card = ScreenUI.createSubtlePanel();
        card.pad(8f, 14f, 8f, 14f);
        Table line = new Table();
        line.add(ScreenUI.createSubtitle(game.skin, name)).left().expandX();
        line.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right();
        card.add(line).growX().row();
        card.add(ScreenUI.createBlockProgress(game.skin, percent, 24, color)).growX().height(10f).padTop(6f).padBottom(8f).row();
        Table foot = new Table();
        Label text = ScreenUI.createSubtitle(game.skin, advice);
        text.setColor(StyleFactory.TEXT_SECONDARY);
        text.setWrap(true);
        foot.add(text).growX().minWidth(0f).left().padRight(12f);
        TextButton button = ScreenUI.createSecondaryButton(game.skin, action);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { open.run(); }
        });
        foot.add(button).width(140f).height(42f);
        card.add(foot).growX();
        return card;
    }

    /** O preço muda aqui mesmo e a estimativa do próximo jogo em casa acompanha. */
    private Table createTicketCard() {
        Table card = ScreenUI.createSubtlePanel();
        card.pad(8f, 14f, 8f, 14f);
        final int price = club.getAverageTicketPrice(), step = LeagueEconomy.ticketPriceStep();
        Table line = new Table();
        line.add(ScreenUI.createSubtitle(game.skin, "INGRESSO MÉDIO")).left().expandX();
        line.add(priceButton("-", price - step, price <= club.getMinimumTicketPrice())).size(44f, 38f);
        line.add(ScreenUI.createBoldValue(game.skin, Money.format(price), StyleFactory.SOFT_YELLOW, Align.center)).width(112f);
        line.add(priceButton("+", price + step, price >= club.getMaximumTicketPrice())).size(44f, 38f);
        card.add(line).growX().padBottom(6f).row();

        Match next = AttendanceService.findNextHomeMatch(game.league, club);
        String estimate = "Sem jogo em casa marcado. Preço sugerido: " + Money.format(club.getSuggestedTicketPrice()) + ".";
        if (next != null) {
            int demand = AttendanceService.estimateDemand(game.league, next), seats = club.getOperationalStadiumCapacity();
            long gate = Math.round(Math.min(demand, seats) * (long) price * ClubFinance.CLUB_GATE_REVENUE_SHARE);
            estimate = "Contra " + next.getAwayTeam().getName() + ": " + Math.min(100, Math.round(demand * 100f / Math.max(1, seats)))
                + "% do estádio e " + Money.format(gate) + " para o clube. Sugerido: " + Money.format(club.getSuggestedTicketPrice()) + ".";
        }
        Label text = ScreenUI.createSubtitle(game.skin, estimate);
        text.setColor(StyleFactory.TEXT_SECONDARY);
        text.setWrap(true);
        card.add(text).growX().minWidth(0f);
        return card;
    }

    private TextButton priceButton(String text, int price, boolean blocked) {
        TextButton button = ScreenUI.createSecondaryButton(game.skin, text);
        button.setDisabled(blocked || !club.isUserControlled());
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (button.isDisabled()) return;
                club.setAverageTicketPrice(price);
                Match next = AttendanceService.findNextHomeMatch(game.league, club);
                if (next != null) next.resetAttendanceProjection();
                refreshUI();
            }
        });
        return button;
    }

    private Table panel(String title, String detail) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(12f, 16f, 12f, 16f);
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, title)).left().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, detail)).right();
        panel.add(heading).growX().padBottom(8f).row();
        return panel;
    }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }
    @Override public void dispose() {
        stage.dispose();
        starTexture.dispose();
    }
}
