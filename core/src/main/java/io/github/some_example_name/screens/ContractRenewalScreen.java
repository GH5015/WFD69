package io.github.some_example_name.screens;

import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.Money;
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
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.ResponsiveViewport;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ContractRenewalService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import io.github.some_example_name.model.PlayerNegotiation;
import io.github.some_example_name.utils.PayrollBar;
import java.util.Comparator;
import java.util.List;

/** Central de renovação de contratos do clube controlado pelo usuário. */
public class ContractRenewalScreen implements Screen {

    private final Main game;
    private final Club club;
    private final Stage stage;
    private String filter = "TODOS";

    public ContractRenewalScreen(
        Main game,
        Club club
    ) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
    }

    private final TableSort<Player> sort = new TableSort<Player>()
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("ID.", Comparator.comparingInt(Player::getAge))
        .column("OVR", Comparator.comparingInt(Player::getOverall))
        .column("SALÁRIO/ANO", Comparator.comparingLong(Player::getAnnualSalary))
        .column("CONTRATO", Comparator.comparingInt(Player::getContractEndYear))
        .column("INTERESSE", Comparator.comparingInt(this::interestOf))
        .column("SITUAÇÃO", Comparator.comparing(this::situationOf))
        .startWith("CONTRATO", true);

    private int interestOf(Player player) {
        return ContractRenewalService.calculateDemand(player, club, game.league.getCurrentSeason()).interestStars;
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);

        Image background = new Image(
            game.background
        );
        background.setFillParent(true);
        root.add(background);

        Table page = ScreenUI.createPage(true);
        int currentYear = game.league.getCurrentSeason();

        page.add(
            ScreenUI.createHeader(
                game.skin,
                "RENOVAR CONTRATOS",
                club.getName().toUpperCase() + " • " + currentYear + " • " +
                    (SeasonCalendar.isRenewalWindowOpen(game.league)
                        ? "RENOVAÇÕES ABERTAS"
                        : "PAUSA DOS PLAYOFFS")
            )
        ).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();

        page.add(createFinanceHeader()).growX().height(134f).padBottom(10f).row();
        page.add(createContractListPanel(currentYear)).grow().row();

        root.add(page);

        NavigationDrawer.attach(
            stage,
            game,
            club,
            "CONTRATOS"
        );
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    /** Folha contra os limites da liga e o que pede decisão agora. */
    private Table createFinanceHeader() {
        Table header = new Table();
        final io.github.some_example_name.model.ClubFinance finance = club.getFinance();
        long payroll = finance.getAnnualPayroll();
        Table money = ScreenUI.createPanel();
        money.pad(12f, 18f, 12f, 18f);
        Table title = new Table();
        title.add(ScreenUI.createSubtitle(game.skin, "FOLHA SALARIAL")).left().padRight(12f);
        Label total = ScreenUI.createBoldValue(game.skin, formatMoney(payroll), PayrollBar.color(finance, payroll), Align.left);
        total.setFontScale(ScreenUI.TEXT_SUBTITLE);
        title.add(total).left().expandX();
        title.add(ScreenUI.createBadge(game.skin, finance.getPayrollStatus(payroll).toUpperCase(), PayrollBar.color(finance, payroll))).height(26f);
        money.add(title).growX().row();
        money.add(new PayrollBar(finance, payroll)).growX().height(20f).padTop(10f).padBottom(12f).row();
        Table limits = new Table();
        limit(limits, "SALARY CAP", finance.getSalaryCap(), StyleFactory.SOFT_YELLOW);
        limit(limits, "LUXURY TAX", finance.getLuxuryTaxThreshold(), ScreenUI.WARNING);
        limit(limits, "HARD CAP", finance.getHardCap(), ScreenUI.DANGER);
        money.add(limits).growX();
        header.add(money).grow().padRight(10f);

        int year = game.league.getCurrentSeason(), last = 0, leaving = 0, open = 0;
        for (Player player : club.getSquad()) {
            if (player.getRemainingContractYears(year) <= 1) last++;
            if (wantsOut(player, year)) leaving++;
            if (canNegotiate(player, year)) open++;
        }
        header.add(ScreenUI.createStatusBox(game.skin, "NEGOCIÁVEIS", String.valueOf(open), ScreenUI.SUCCESS)).width(170f).growY().padRight(8f);
        header.add(ScreenUI.createStatusBox(game.skin, "ÚLTIMO ANO", String.valueOf(last), last > 0 ? ScreenUI.WARNING : StyleFactory.TEXT_MUTED)).width(170f).growY().padRight(8f);
        header.add(ScreenUI.createStatusBox(game.skin, "QUEREM SAIR", String.valueOf(leaving), leaving > 0 ? ScreenUI.DANGER : StyleFactory.TEXT_MUTED)).width(170f).growY();
        return header;
    }

    private void limit(Table limits, String name, long value, Color color) {
        Table entry = new Table();
        entry.add(new Image(StyleFactory.createSolid(color))).size(4f, 18f).padRight(8f);
        entry.add(ScreenUI.createSubtitle(game.skin, name)).padRight(8f);
        entry.add(ScreenUI.createBoldValue(game.skin, formatMoney(value), StyleFactory.TEXT_PRIMARY, Align.left));
        limits.add(entry).left().expandX();
    }

    private boolean wantsOut(Player player, int year) {
        return canNegotiate(player, year) && !ContractRenewalService.assessRenewalInterest(player, club, year).willingToRenew;
    }

    private boolean shown(Player player, int year) {
        switch (filter) {
            case "NEGOCIÁVEIS": return canNegotiate(player, year);
            case "ÚLTIMO ANO": return player.getRemainingContractYears(year) <= 1;
            case "QUEREM SAIR": return wantsOut(player, year);
            default: return true;
        }
    }

    private Table createContractListPanel(int currentYear) {
        Table panel = ScreenUI.createPanel();
        panel.top();

        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(
            game.skin,
            "CONTRATOS DO ELENCO"
        )).left().expandX();
        for (final String option : new String[] {"TODOS", "NEGOCIÁVEIS", "ÚLTIMO ANO", "QUEREM SAIR"}) {
            TextButton chip = ScreenUI.createInteractiveButton(option, game.skin);
            chip.setName("contract-filter-" + option);
            chip.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            ScreenUI.setSelected(chip, option.equals(filter));
            chip.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { filter = option; refreshUI(); }
            });
            heading.add(chip).width(150f).height(36f).padLeft(6f);
        }
        panel.add(heading).growX().padBottom(9f).row();

        Table list = new Table();
        list.top();
        list.add(createListHeader()).growX().height(34f).padBottom(4f).row();

        List<Player> players = new ArrayList<>(club.getSquad());
        players.sort(Comparator
            .comparingInt((Player player) -> player.getRemainingContractYears(currentYear))
            .thenComparing(Comparator.comparingInt(Player::getOverall).reversed()));
        sort.sort(players);

        int index = 0;
        for (Player player : players) {
            if (!shown(player, currentYear)) continue;
            list.add(createPlayerContractRow(player, currentYear, index++))
                .growX().height(54f).padBottom(3f).row();
        }

        if (index == 0) list.add(ScreenUI.createSubtitle(game.skin, "Nenhum contrato nesta situação.")).padTop(40f).row();
        else ScreenUI.alignColumns(list, 0);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow();

        return panel;
    }

    private Table createListHeader() {
        Table header = ScreenUI.createTableHeaderRow();
        header.add(sort.header(game.skin, "JOGADOR", Align.left, this::refreshUI))
            .width(310f).padLeft(10f);
        header.add(sort.header(game.skin, "ID.", Align.center, this::refreshUI)).width(48f);
        header.add(sort.header(game.skin, "OVR", Align.center, this::refreshUI)).width(55f);
        header.add(sort.header(game.skin, "SALÁRIO/ANO", Align.center, this::refreshUI)).width(140f);
        header.add(sort.header(game.skin, "CONTRATO", Align.center, this::refreshUI)).width(105f);
        header.add(sort.header(game.skin, "INTERESSE", Align.center, this::refreshUI)).width(115f);
        header.add(sort.header(game.skin, "SITUAÇÃO", Align.center, this::refreshUI)).width(150f);
        header.add();
        return header;
    }

    private Table createPlayerContractRow(
        Player player,
        int currentYear,
        int index
    ) {
        Table row = ScreenUI.createRow(index);
        int shownYears = player.getRemainingContractYears(game.league.getContractSeason());
        ContractRenewalService.Demand demand = ContractRenewalService.calculateDemand(player, club, currentYear);
        boolean canNegotiate = canNegotiate(player, currentYear);

        Table playerInfo = new Table();
        playerInfo.add(ScreenUI.createBadge(
            game.skin,
            player.getPosition(),
            StyleFactory.getPositionColor(player.getPosition())
        )).width(52f).height(24f).padRight(6f);
        Table identity = new Table();
        identity.add(ScreenUI.createBoldValue(game.skin, ScreenUI.shorten(player.getName(), 23), Color.WHITE, Align.left))
            .growX().left().row();
        identity.add(ScreenUI.createSubtitle(game.skin, ContractRenewalService.getPerformanceSummary(player)))
            .growX().left();
        playerInfo.add(new PlayerPortrait(player)).size(44f).padRight(4f);
        playerInfo.add(identity).growX().minWidth(0f).left().padLeft(4f);

        row.add(playerInfo).width(310f).left().padLeft(7f);
        row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(player.getAge()), StyleFactory.CREME_AGED, Align.center)).width(48f);
        row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW, Align.center)).width(55f);
        row.add(ScreenUI.createBoldValue(game.skin, formatMoney(player.getAnnualSalary()), Color.WHITE, Align.center)).width(140f);
        row.add(ScreenUI.createBoldValue(game.skin, formatRemainingYears(shownYears), getRemainingColor(shownYears), Align.center)).width(105f);
        row.add(ScreenUI.createBoldValue(game.skin, formatStars(demand.interestStars), getInterestColor(demand.interestStars), Align.center)).width(115f);
        row.add(createSituationBadge(player, currentYear, canNegotiate)).width(185f).padRight(8f).height(26f);

        TextButton negotiate = ScreenUI.createInteractiveButton(
            canNegotiate ? "NEGOCIAR" : "INDISPONÍVEL",
            game.skin
        );
        negotiate.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        negotiate.setName("negotiate-" + player.getName());
        negotiate.setDisabled(!canNegotiate);
        negotiate.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (canNegotiate) {
                    showNegotiationDialog(player);
                }
            }
        });
        row.add(negotiate).width(128f).height(34f).padRight(7f);
        return row;
    }

    private String situationOf(Player player) {
        int year = game.league.getCurrentSeason();
        return situation(player, year, canNegotiate(player, year));
    }

    private Table createSituationBadge(Player player, int currentYear, boolean canNegotiate) {
        String text = situation(player, currentYear, canNegotiate);
        Color color;
        switch (text) {
            case "PAUSA DOS PLAYOFFS": case "QUER SAIR": case "FREE AGENT": color = ScreenUI.DANGER; break;
            case "PRIORIDADE": color = ScreenUI.WARNING; break;
            case "DISPONÍVEL": color = ScreenUI.SUCCESS; break;
            default: color = StyleFactory.TRACK;
        }
        return ScreenUI.createBadge(game.skin, text, color);
    }

    private String situation(Player player, int currentYear, boolean canNegotiate) {
        int remaining = player.getRemainingContractYears(currentYear);
        if (!SeasonCalendar.isRenewalWindowOpen(game.league)) {
            return "PAUSA DOS PLAYOFFS";
        }
        ContractRenewalService.RenewalInterest interest =
            ContractRenewalService.assessRenewalInterest(player, club, currentYear);
        if (remaining <= 2 && canNegotiate && !interest.willingToRenew) {
            return "QUER SAIR";
        }
        if (remaining == 0) {
            return "FREE AGENT";
        }
        if (!player.canNegotiateContract(currentYear)) {
            return "RECÉM-RENOVADO";
        }
        if (remaining == 1) {
            return "PRIORIDADE";
        }
        if (canNegotiate) {
            return "DISPONÍVEL";
        }
        return "CONTRATO SEGURO";
    }

    private boolean canNegotiate(Player player, int currentYear) {
        return SeasonCalendar.isRenewalWindowOpen(game.league)
            && player.getRemainingContractYears(currentYear) <= 2
            && player.canNegotiateContract(currentYear);
    }

    private void showNegotiationDialog(final Player player) {
        final int season = game.league.getCurrentSeason(), contractSeason = game.league.getContractSeason();
        final ContractRenewalService.Demand demand = ContractRenewalService.calculateDemand(player, club, season, contractSeason);
        final PlayerNegotiation.Session session = player.negotiationSession(club, season, "RENEWAL");
        final ContractRenewalService.RenewalInterest intent = ContractRenewalService.assessRenewalInterest(player, club, season);
        NegotiationDesk.Case deal = new NegotiationDesk.Case() {
            @Override long asking(int duration) { return PlayerNegotiation.askingSalary(session, demand.desiredAnnualSalary, duration, demand.preferredYears); }
            @Override int chance(long offered, int duration) {
                if (!intent.willingToRenew) return 0;
                return PlayerNegotiation.acceptanceChance(session, demand.desiredAnnualSalary, offered, duration, demand.preferredYears, demand.interestStars);
            }
            @Override String reading(long offered, int duration) {
                if (offered < demand.desiredAnnualSalary * PlayerNegotiation.INSULT_RATIO) return "Oferta ofensiva: ele recusa sem conversar e a moral dele cai.";
                return NegotiationDesk.reading(offered, asking(duration), chance(offered, duration), PlayerNegotiation.MAX_ROUNDS - session.rounds)
                    + (duration == demand.preferredYears ? "" : " Com " + NegotiationDesk.span(demand.preferredYears) + " ele pede menos.");
            }
            @Override String yearNote(long offered, int duration) { return "pede " + Money.format(asking(duration)); }
            @Override String blocked(long offered, int duration) {
                if (!intent.willingToRenew) return "Ele não quer renovar. " + intent.reason;
                return club.getFinance().isWithinHardCap(projected(offered)) ? null
                    : "Esta oferta passaria do Hard Cap. Reduza o salário ou abra espaço na folha.";
            }
            private long projected(long offered) { return club.getFinance().getAnnualPayroll() - player.getAnnualSalary() + offered; }
            @Override List<Object[]> shortcuts(int duration) {
                List<Object[]> list = new ArrayList<>();
                list.add(new Object[] {"ATUAL", player.getAnnualSalary()});
                list.add(new Object[] {"BARGANHA", NegotiationDesk.bargain(asking(duration))});
                list.add(new Object[] {"PEDIDA", asking(duration)});
                return list;
            }
            @Override void impact(Table panel, long offered, int duration) {
                NegotiationDesk.payroll(game, panel, club, projected(offered), offered, duration,
                    String.valueOf(Math.min(Math.max(season, player.getContractEndYear()) + duration, contractSeason + Player.MAX_CONTRACT_YEARS)));
            }
            @Override NegotiationDesk.Reply send(long offered, int duration) {
                ContractRenewalService.Decision decision = ContractRenewalService.evaluateProposal(player, club, season, contractSeason, offered, duration);
                boolean accepted = decision.outcome == ContractRenewalService.Outcome.ACCEPTED;
                if (decision.outcome == ContractRenewalService.Outcome.REJECTED) player.recordLowContractOffer();
                // Quem fala já aparece ao lado da mensagem.
                String message = decision.message.startsWith(player.getName() + ": ") ? decision.message.substring(player.getName().length() + 2) : decision.message;
                boolean counter = decision.outcome == ContractRenewalService.Outcome.COUNTER_OFFER;
                return new NegotiationDesk.Reply(accepted, message, counter ? decision.counterAnnualSalary : 0L, counter ? decision.counterYears : 0);
            }
            @Override void signed(long offered, int duration) { renewPlayer(player, offered, duration); }
        };
        NegotiationDesk.describe(deal, player, club);
        int remaining = player.getRemainingContractYears(contractSeason);
        deal.maxYears = Math.max(1, player.getMaxExtensionYears(contractSeason));
        if (deal.maxYears < Player.MAX_CONTRACT_YEARS) deal.durationNote = "soma ao contrato atual, até " + Player.MAX_CONTRACT_YEARS + " anos no total";
        deal.eyebrow = "RENOVAÇÃO DE CONTRATO";
        deal.badge = remaining == 0 ? "CONTRATO ENCERRADO" : remaining == 1 ? "ÚLTIMO ANO" : "MAIS " + remaining + " ANOS DE CONTRATO";
        deal.badgeColor = remaining == 0 ? ScreenUI.DANGER : remaining == 1 ? ScreenUI.WARNING : StyleFactory.BORDER_STRONG;
        deal.portrait = new PlayerPortrait(player, club).large();
        deal.facts.add(new String[] {"Salário atual", formatMoney(player.getAnnualSalary())});
        deal.facts.add(new String[] {"Moral", String.valueOf(player.getMorale())});
        deal.facts.add(new String[] {"Temporada", demand.performanceSummary});
        deal.interest = ScreenUI.createBoldValue(game.skin, formatStars(demand.interestStars), getInterestColor(demand.interestStars), Align.center);
        deal.interestNote = !intent.willingToRenew ? "Quer sair ao fim do vínculo" : demand.interestStars >= 4 ? "Quer ficar" : demand.interestStars == 3 ? "Aberto a conversar" : "Pouco animado";
        deal.preferredYears = deal.years = demand.preferredYears;
        deal.salary = deal.asking(deal.years);
        deal.step = Math.max(1_000L, Math.round(demand.desiredAnnualSalary / 100_000d) * 1_000L);
        deal.floor = Math.max(12_000L, Math.min(player.getAnnualSalary(), demand.minimumAnnualSalary * 80L / 100L) / 1_000L * 1_000L);
        deal.ceiling = demand.maximumComfortableAnnualSalary * 125L / 100L / 1_000L * 1_000L;
        deal.opening = !intent.willingToRenew ? intent.reason
            : "Quero " + Money.exact(deal.salary) + " por ano, com mais " + NegotiationDesk.span(deal.years) + " de contrato.";
        NegotiationDesk.open(game, stage, "renewal-negotiation", deal);
    }

    private void renewPlayer(Player player, long annualSalary, int years) {
        if (!SeasonCalendar.isRenewalWindowOpen(game.league)) {
            refreshUI();
            return;
        }
        long projected = club.getFinance().getAnnualPayroll() - player.getAnnualSalary() + annualSalary;
        if (player.getCurrentClub() != club || annualSalary <= 0 || years < 1 || years > 5
            || !club.getFinance().isWithinHardCap(projected)) {
            Dialog blocked = new GameDialog("RENOVAÇÃO BLOQUEADA", game.skin);
            blocked.text("O vínculo ou o espaço no Hard Cap mudou. Revise a proposta.").button("OK").show(stage);
            return;
        }
        player.renewContract(annualSalary, years, game.league.getCurrentSeason(), game.league.getContractSeason());
        player.recordSuccessfulRenewal();
        game.requestAutosave();
        refreshUI();
        Moments.renewal(stage, game, club, player, annualSalary, years);
    }

    private String formatRemainingYears(int years) {
        if (years == 0) return "0 • EXPIRADO";
        return years + " ano" + (years > 1 ? "s" : "");
    }

    private Color getRemainingColor(int years) {
        if (years == 0) return ScreenUI.DANGER;
        if (years == 1) return ScreenUI.WARNING;
        return ScreenUI.SUCCESS;
    }

    private String formatStars(int stars) {
        return ScreenUI.formatStars(stars);
    }

    private Color getInterestColor(int stars) {
        return stars >= 4 ? ScreenUI.SUCCESS : stars >= 3 ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER;
    }

    private String formatMoney(long amount) { return Money.format(amount); }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0f, 0f, 0f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
