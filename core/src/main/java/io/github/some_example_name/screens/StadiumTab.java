package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.AttendanceService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.LeagueEconomy;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.StadiumRenovationPlan;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.world.StadiumScene;
import io.github.some_example_name.world.SceneView;

import java.text.NumberFormat;
import java.util.Locale;

/** Estádio do clube em 3D. Clicar numa parte da maquete abre as decisões dela no painel ao lado. */
final class StadiumTab {
    private static final Locale PT_BR = new Locale("pt", "BR");
    private static final String[] TOPICS = {StadiumScene.STANDS, StadiumScene.PITCH, StadiumScene.TICKETS};

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final SceneView view;
    private final Texture crest;
    private final Table root = new Table(), side = ScreenUI.createPanel();
    private String topic = StadiumScene.STANDS;
    /** Obra cuja prévia está sendo mostrada na maquete. */
    private StadiumRenovationPlan plan;

    StadiumTab(Main game, Club club, Stage stage, Texture crest) {
        this.game = game;
        this.club = club;
        this.stage = stage;
        this.crest = crest;
        view = new SceneView(game.skin);
        view.setName("stadium-view");
        view.setPicker(this::open);
        view.select(topic, false);
    }

    Table build() {
        root.clear();
        root.add(view).grow().minWidth(0f).padRight(12f);
        root.add(side).width(500f).growY();
        refresh();
        return root;
    }

    void dispose() { view.dispose(); }

    private void open(String id) {
        topic = id;
        if (!StadiumScene.STANDS.equals(id)) plan = null;
        view.select(id, false);
        refresh();
    }

    private void refresh() {
        updateView();
        side.clear();
        side.top().pad(16f, 18f, 16f, 18f);
        Label name = ScreenUI.createSectionTitle(game.skin, club.getStadium().toUpperCase(PT_BR));
        name.setEllipsis(true);
        side.add(name).growX().minWidth(0f).left().row();
        Table size = new Table();
        Label capacity = new Label(number(club.getStadiumCapacity()), game.skin, "font-title");
        capacity.setColor(StyleFactory.SOFT_YELLOW);
        size.add(capacity).left();
        size.add(ScreenUI.createSubtitle(game.skin, "lugares")).left().bottom().padLeft(8f).padBottom(8f).expandX();
        if (club.isStadiumRenovationInProgress())
            size.add(caption("EM OBRA • " + number(club.getOperationalStadiumCapacity()) + " LIBERADOS", ScreenUI.WARNING, Align.right)).right();
        side.add(size).growX().padTop(2f).row();

        Table metrics = new Table();
        int average = averageAttendance();
        metrics.add(metric("MÉDIA DE PÚBLICO", number(average), Color.WHITE)).growX().uniformX().padRight(6f);
        long revenue = averageRevenue();
        metrics.add(metric("RECEITA / JOGO", revenue > 0L ? Money.format(revenue) : "SEM JOGOS", ScreenUI.SUCCESS)).growX().uniformX().padRight(6f);
        metrics.add(metric("GRAMADO", club.getStadiumCondition() + "%", conditionColor())).growX().uniformX();
        side.add(metrics).growX().padTop(8f).row();

        Table chips = new Table();
        for (final String id : TOPICS) {
            TextButton chip = ScreenUI.createInteractiveButton(id, game.skin);
            chip.setName("stadium-topic-" + id);
            chip.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            ScreenUI.setSelected(chip, id.equals(topic));
            chip.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { open(id); }
            });
            chips.add(chip).growX().height(38f).space(6f);
        }
        side.add(chips).growX().padTop(14f).padBottom(12f).row();

        Table content = new Table();
        content.top();
        if (StadiumScene.PITCH.equals(topic)) pitch(content);
        else if (StadiumScene.TICKETS.equals(topic)) tickets(content);
        else if (club.isStadiumRenovationInProgress()) works(content);
        else projects(content);
        side.add(content).grow().row();

        TextButton campus = ScreenUI.createSecondaryButton(game.skin, "CENTRO DE TREINAMENTO →");
        campus.setName("stadium-campus");
        campus.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new StaffScreen(game, club)); }
        });
        side.add(campus).growX().height(44f).padTop(8f);
    }

    private void updateView() {
        ClubColors colors = ClubColors.of(club);
        final StadiumScene.Spec spec = new StadiumScene.Spec();
        spec.club = club.getName();
        spec.capacity = club.getStadiumCapacity();
        spec.condition = club.getStadiumCondition();
        spec.season = game.league.getCurrentSeason();
        spec.seed = Math.abs(club.getName().hashCode() % 97);
        spec.shirt = colors.shirt;
        spec.trim = colors.trim;
        if (club.isStadiumRenovationInProgress()) {
            plan = null;
            spec.projectCapacity = club.getStadiumRenovationTargetCapacity();
            spec.progress = (float) (club.getStadiumRenovationProgress() / 100d);
        } else if (plan != null) spec.projectCapacity = club.getStadiumCapacity() + plan.getAdditionalCapacity();
        view.setClub(colors.shirt, colors.trim, crest, averageAttendance() / (float) Math.max(1, club.getOperationalStadiumCapacity()));
        view.show(spec, () -> new StadiumScene(spec));
    }

    // ---------------------------------------------------------------- arquibancadas

    private void works(Table content) {
        title(content, "OBRA EM ANDAMENTO");
        fact(content, "Projeto", club.getStadiumRenovationName(), StyleFactory.SOFT_YELLOW);
        fact(content, "Nova capacidade", number(club.getStadiumRenovationTargetCapacity()) + " lugares", ScreenUI.SUCCESS);
        fact(content, "Durante a obra", number(club.getOperationalStadiumCapacity()) + " lugares", ScreenUI.WARNING);
        int days = club.getStadiumRenovationDaysRemaining();
        fact(content, "Prazo restante", days + (days == 1 ? " dia" : " dias"), Color.WHITE);
        fact(content, "Investimento", Money.format(club.getStadiumRenovationCost()), StyleFactory.CREME_AGED);
        content.add(ScreenUI.createBlockProgress(game.skin, club.getStadiumRenovationProgress(), 20, StyleFactory.GOLD))
            .growX().height(18f).padTop(14f).row();
        note(content, "As fileiras em concreto já estão de pé. A parte dourada é o que falta construir.");
    }

    private void projects(Table content) {
        title(content, club.getStadiumCapacity() >= StadiumRenovationPlan.MAX_CAPACITY ? "CAPACIDADE MÁXIMA DA WFL" : "PROJETOS DE EXPANSÃO");
        for (final StadiumRenovationPlan option : StadiumRenovationPlan.values()) {
            boolean fits = club.getStadiumCapacity() + option.getAdditionalCapacity() <= StadiumRenovationPlan.MAX_CAPACITY;
            boolean active = option == plan;
            Table card = new Table();
            card.setName("stadium-plan-" + option.name());
            card.background(StyleFactory.createRoundedPanel(active ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP, active ? StyleFactory.GOLD : StyleFactory.BORDER_SOFT));
            card.pad(8f, 12f, 8f, 12f);
            card.add(caption(option.getDisplayName(), fits ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED, Align.left)).left().expandX();
            card.add(bold("+" + number(option.getAdditionalCapacity()), fits ? ScreenUI.SUCCESS : StyleFactory.TEXT_MUTED, Align.right)).right().row();
            boolean affordable = club.getFinance().getBalance() >= option.getCost();
            card.add(caption(fits ? option.getDurationDays() + " dias" : "Passa do limite de " + number(StadiumRenovationPlan.MAX_CAPACITY), StyleFactory.TEXT_SECONDARY, Align.left)).left().padTop(3f);
            card.add(caption(Money.format(option.getCost()), affordable ? StyleFactory.CREME_AGED : ScreenUI.DANGER, Align.right)).right().padTop(3f);
            if (fits) {
                card.setTouchable(Touchable.enabled);
                card.addListener(new ClickListener() {
                    @Override public void clicked(InputEvent event, float x, float y) {
                        plan = option == plan ? null : option;
                        view.select(StadiumScene.STANDS, false);
                        view.reset();
                        refresh();
                    }
                });
            }
            content.add(card).growX().height(70f).padBottom(6f).row();
        }
        if (plan == null) {
            if (club.getStadiumCapacity() < StadiumRenovationPlan.MAX_CAPACITY)
                note(content, "Escolha um projeto para ver como o estádio vai ficar.");
            return;
        }
        Table facts = new Table();
        fact(facts, "Nova capacidade", number(club.getStadiumCapacity() + plan.getAdditionalCapacity()), ScreenUI.SUCCESS);
        fact(facts, "Durante a obra", number(club.previewTemporaryStadiumCapacity(plan)), ScreenUI.WARNING);
        fact(facts, "Receita potencial / jogo", "+" + Money.format(additionalRevenue(plan)), ScreenUI.SUCCESS);
        content.add(facts).growX().padTop(2f).row();
        boolean affordable = club.getFinance().getBalance() >= plan.getCost();
        final TextButton analyse = ScreenUI.createPrimaryButton(game.skin, affordable ? "ANALISAR PROJETO" : "CAIXA INSUFICIENTE");
        analyse.setName("stadium-analyse");
        analyse.setDisabled(!club.isUserControlled() || !affordable);
        analyse.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!analyse.isDisabled()) confirmRenovation(plan); }
        });
        content.add(analyse).growX().height(46f).padTop(10f).row();
    }

    private void confirmRenovation(final StadiumRenovationPlan plan) {
        final Dialog dialog = new GameDialog("CONFIRMAR REFORMA", game.skin);
        dialog.setName("stadium-confirm");
        Table content = dialog.getContentTable();
        content.pad(18f, 40f, 12f, 40f);
        int target = club.getStadiumCapacity() + plan.getAdditionalCapacity();
        Label name = ScreenUI.createBoldValue(game.skin, plan.getDisplayName(), StyleFactory.SOFT_YELLOW, Align.center);
        name.setFontScale(ScreenUI.TEXT_HEADING);
        content.add(name).padBottom(4f).row();
        content.add(ScreenUI.createSubtitle(game.skin, plan.getDescription())).padBottom(12f).row();
        Table facts = ScreenUI.createSubtlePanel();
        facts.pad(10f, 18f, 12f, 18f);
        fact(facts, "Capacidade", number(club.getStadiumCapacity()) + " → " + number(target), Color.WHITE);
        fact(facts, "Durante a obra", number(club.previewTemporaryStadiumCapacity(plan)) + " lugares", ScreenUI.WARNING);
        fact(facts, "Prazo", plan.getDurationDays() + " dias", Color.WHITE);
        fact(facts, "Custo", Money.format(plan.getCost()), StyleFactory.SOFT_YELLOW);
        fact(facts, "Caixa depois de aprovar", Money.format(club.getFinance().getBalance() - plan.getCost()), StyleFactory.CREME_AGED);
        fact(facts, "Receita potencial / jogo", "+" + Money.format(additionalRevenue(plan)), ScreenUI.SUCCESS);
        fact(facts, "Manutenção após a entrega", maintenance(target, club.getStadiumCondition()) + " / mês", ScreenUI.MUTED_TEXT);
        content.add(facts).width(640f).row();
        Label warning = ScreenUI.createSubtitle(game.skin, "O valor sai do caixa agora. Os novos lugares abrem quando a obra terminar.");
        warning.setAlignment(Align.center);
        content.add(warning).padTop(12f);
        TextButton confirm = ScreenUI.createPrimaryButton(game.skin, "INICIAR REFORMA");
        confirm.setName("stadium-start");
        confirm.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!club.startStadiumRenovation(plan)) return;
                game.requestAutosave();
                for (Match match : game.league.getSchedule())
                    if (match != null && !match.isPlayed() && match.getHomeTeam() == club) match.resetAttendanceProjection();
                dialog.hide();
                refresh();
            }
        });
        dialog.button("CANCELAR");
        dialog.button(confirm);
        dialog.show(stage);
    }

    // ---------------------------------------------------------------- gramado

    private void pitch(Table content) {
        title(content, "CONDIÇÃO DO GRAMADO");
        content.add(bold(club.getStadiumCondition() + "% • " + conditionLabel(), conditionColor(), Align.left)).left().row();
        content.add(ScreenUI.createBlockProgress(game.skin, club.getStadiumCondition(), 20, conditionColor())).growX().height(16f).padTop(6f).row();
        fact(content, "Desgaste", "2% por jogo em casa", StyleFactory.CREME_AGED);
        fact(content, "Manutenção do estádio", Money.format(club.getFinance().getStadiumMaintenanceExpense()) + " / mês", StyleFactory.CREME_AGED);
        pitchAction(content, "TRATAMENTO", "Recupera 15% da condição", club.getPitchTreatmentCost(), false);
        pitchAction(content, "TROCA COMPLETA", "Gramado novo, 100% da condição", club.getPitchReplacementCost(), true);
    }

    private void pitchAction(Table content, String title, String description, long cost, final boolean replacement) {
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.BORDER_SOFT));
        card.pad(10f, 14f, 10f, 14f);
        card.add(caption(title, StyleFactory.SOFT_YELLOW, Align.left)).left().expandX();
        card.add(bold(Money.format(cost), StyleFactory.CREME_AGED, Align.right)).right().row();
        card.add(ScreenUI.createSubtitle(game.skin, description)).colspan(2).left().padTop(2f).row();
        boolean perfect = club.getStadiumCondition() >= 100, affordable = club.getFinance().getBalance() >= cost;
        final TextButton action = ScreenUI.createInteractiveButton(perfect ? "CONDIÇÃO MÁXIMA" : !affordable ? "SEM CAIXA"
            : replacement ? "TROCAR GRAMADO" : "TRATAR GRAMADO", game.skin);
        action.setName(replacement ? "pitch-replace" : "pitch-treat");
        action.setDisabled(!club.isUserControlled() || perfect || !affordable);
        action.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!action.isDisabled()) confirmPitch(replacement); }
        });
        card.add(action).colspan(2).growX().height(38f).padTop(8f);
        content.add(card).growX().padTop(12f).row();
    }

    private void confirmPitch(final boolean replacement) {
        long cost = replacement ? club.getPitchReplacementCost() : club.getPitchTreatmentCost();
        int target = replacement ? 100 : Math.min(100, club.getStadiumCondition() + 15);
        final Dialog dialog = new GameDialog(replacement ? "TROCAR GRAMADO" : "TRATAR GRAMADO", game.skin);
        dialog.text((replacement ? "A troca completa instala um novo gramado." : "O tratamento recupera parte das áreas desgastadas.")
            + "\n\nCondição: " + club.getStadiumCondition() + "% → " + target + "%\nCusto: " + Money.format(cost)
            + "\nNova manutenção mensal: " + maintenance(club.getStadiumCapacity(), target));
        TextButton confirm = ScreenUI.createPrimaryButton(game.skin, replacement ? "CONFIRMAR TROCA" : "CONFIRMAR TRATAMENTO");
        confirm.setName("pitch-confirm");
        confirm.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!(replacement ? club.replaceStadiumPitch() : club.treatStadiumPitch())) return;
                game.requestAutosave();
                dialog.hide();
                refresh();
            }
        });
        dialog.button("CANCELAR");
        dialog.button(confirm);
        dialog.show(stage);
    }

    // ---------------------------------------------------------------- bilheteria

    private void tickets(Table content) {
        title(content, "PREÇO MÉDIO DO INGRESSO");
        Table price = new Table();
        price.add(priceButton("-", -1, club.getAverageTicketPrice() <= club.getMinimumTicketPrice())).size(56f, 46f);
        Label value = new Label("WFL$ " + club.getAverageTicketPrice(), game.skin, "font-title");
        value.setAlignment(Align.center);
        value.setColor(StyleFactory.SOFT_YELLOW);
        price.add(value).growX();
        price.add(priceButton("+", 1, club.getAverageTicketPrice() >= club.getMaximumTicketPrice())).size(56f, 46f);
        content.add(price).growX().padTop(4f).padBottom(6f).row();

        int impact = Math.round((AttendanceService.ticketDemandMultiplier(club) - 1f) * 100f);
        fact(content, "Preço recomendado", "WFL$ " + club.getSuggestedTicketPrice(), StyleFactory.CREME_AGED);
        fact(content, "Efeito na procura", impact == 0 ? "sem alteração" : (impact > 0 ? "+" : "") + impact + "%",
            impact < 0 ? ScreenUI.WARNING : impact > 0 ? ScreenUI.SUCCESS : ScreenUI.MUTED_TEXT);
        Match next = AttendanceService.findNextHomeMatch(game.league, club);
        if (next == null) { note(content, "Não há jogo em casa marcado."); return; }
        int demand = AttendanceService.estimateDemand(game.league, next), open = club.getOperationalStadiumCapacity();
        int crowd = Math.min(demand, open), unmet = Math.max(0, demand - open);
        fact(content, "Próximo jogo em casa", "vs " + next.getAwayTeam().getName(), StyleFactory.CREME_AGED);
        fact(content, "Procura", number(demand) + " pessoas", StyleFactory.CREME_AGED);
        fact(content, "Público esperado", number(crowd) + " de " + number(open), unmet > 0 ? ScreenUI.SUCCESS : Color.WHITE);
        fact(content, "Receita do clube", Money.format(Math.round(crowd * (double) club.getAverageTicketPrice() * ClubFinance.CLUB_GATE_REVENUE_SHARE)), ScreenUI.SUCCESS);
        content.add(ScreenUI.createBlockProgress(game.skin, crowd * 100d / Math.max(1, open), 20, unmet > 0 ? StyleFactory.GOLD : ScreenUI.SUCCESS))
            .growX().height(16f).padTop(14f).row();
        if (unmet > 0) note(content, number(unmet) + " pessoas ficarão de fora. O estádio comporta menos do que a procura.");
    }

    private TextButton priceButton(String text, final int direction, boolean limit) {
        final TextButton button = ScreenUI.createInteractiveButton(text, game.skin);
        button.setName(direction > 0 ? "ticket-more" : "ticket-less");
        button.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        button.setDisabled(!club.isUserControlled() || limit);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (button.isDisabled()) return;
                club.setAverageTicketPrice(club.getAverageTicketPrice() + direction * LeagueEconomy.ticketPriceStep());
                Match next = AttendanceService.findNextHomeMatch(game.league, club);
                if (next != null) next.resetAttendanceProjection();
                refresh();
            }
        });
        return button;
    }

    // ---------------------------------------------------------------- contas

    private int averageAttendance() {
        long total = 0L;
        int matches = 0;
        for (Match match : game.league.getSchedule()) if (match != null && match.isPlayed() && match.getHomeTeam() == club && match.getAttendance() > 0) {
            total += match.getAttendance();
            matches++;
        }
        return matches == 0 ? club.getInitialAverageAttendance() : (int) Math.round(total / (double) matches);
    }

    private long averageRevenue() {
        long total = 0L;
        int matches = 0;
        for (Match match : game.league.getSchedule()) if (match != null && match.isPlayed() && match.getHomeTeam() == club && match.getGateRevenue() > 0L) {
            total += match.getGateRevenue();
            matches++;
        }
        return matches == 0 ? 0L : Math.round(total / (double) matches);
    }

    private long additionalRevenue(StadiumRenovationPlan plan) {
        int current = club.getStadiumCapacity(), target = Math.min(StadiumRenovationPlan.MAX_CAPACITY, current + plan.getAdditionalCapacity());
        Match next = AttendanceService.findNextHomeMatch(game.league, club);
        int demand = next != null ? AttendanceService.estimateDemand(game.league, next) : Math.round(target * .78f);
        int extra = Math.max(0, Math.min(target, demand) - Math.min(current, demand));
        return Math.round(extra * club.getAverageTicketPrice() * ClubFinance.CLUB_GATE_REVENUE_SHARE);
    }

    private static String maintenance(int capacity, int condition) {
        return Money.format(Math.round(capacity * 6L * (1d + (100 - Math.max(0, Math.min(100, condition))) / 50d)));
    }

    private String conditionLabel() {
        int condition = club.getStadiumCondition();
        return condition >= 90 ? "EXCELENTE" : condition >= 75 ? "BOA" : condition >= 55 ? "DESGASTADA" : "CRÍTICA";
    }

    private Color conditionColor() {
        int condition = club.getStadiumCondition();
        return condition >= 75 ? ScreenUI.SUCCESS : condition >= 55 ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING;
    }

    // ---------------------------------------------------------------- peças do painel

    private static String number(int value) { return NumberFormat.getIntegerInstance(PT_BR).format(value); }

    private void title(Table table, String text) { table.add(ScreenUI.createSectionTitle(game.skin, text)).left().padBottom(8f).row(); }

    private void note(Table table, String text) {
        Label label = ScreenUI.createSubtitle(game.skin, text);
        label.setWrap(true);
        table.add(label).growX().minWidth(0f).padTop(12f).row();
    }

    private void fact(Table table, String name, String value, Color color) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, name)).left();
        Label amount = bold(value, color, Align.right);
        amount.setEllipsis(true);
        row.add(amount).growX().minWidth(0f).padLeft(12f);
        table.add(row).growX().padTop(8f).row();
    }

    private Table metric(String title, String value, Color color) {
        Table metric = new Table();
        metric.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.TRACK));
        metric.pad(7f, 9f, 7f, 9f);
        metric.add(caption(title, StyleFactory.TEXT_MUTED, Align.left)).left().expandX().row();
        metric.add(bold(value, color, Align.left)).left().padTop(3f);
        return metric;
    }

    private Label bold(String text, Color color, int align) { return ScreenUI.createBoldValue(game.skin, text, color, align); }

    private Label caption(String text, Color color, int align) {
        Label label = bold(text, color, align);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        return label;
    }
}
