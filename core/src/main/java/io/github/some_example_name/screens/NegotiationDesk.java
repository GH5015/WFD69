package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PayrollBar;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mesa de negociação de jogadores e comissão técnica. As ofertas e respostas ficam na mesma
 * janela; as regras são de cada {@link Case}, a mesa só mostra e envia.
 */
final class NegotiationDesk extends GameDialog {
    private static final float WIDTH = 1700f, HEIGHT = 900f;

    /** O que muda de uma negociação para outra. */
    abstract static class Case {
        String eyebrow = "", name = "", subtitle = "", badge = "", opening = "", sendText = "ENVIAR PROPOSTA";
        Color badgeColor = StyleFactory.GOLD;
        Actor portrait;
        /** Pares rótulo e valor da ficha. */
        final List<String[]> facts = new ArrayList<>();
        Actor interest;
        String interestTitle = "INTERESSE", interestNote = "";
        /** Limites do controle de salário e o passo dos botões. */
        long floor, ceiling, step = 1_000L;
        long salary;
        int years, preferredYears;

        /** Quanto a pessoa pede hoje pela duração. */
        abstract long asking(int years);
        abstract int chance(long salary, int years);
        abstract String reading(long salary, int years);
        /** O que vai embaixo do número de anos. */
        abstract String yearNote(long salary, int years);
        String gaugeTitle() { return "CHANCE DE FECHAR AGORA"; }
        String gaugeValue(int chance) { return chance + "%"; }
        /** Motivo que impede o envio; null quando pode enviar. */
        String blocked(long salary, int years) { return null; }
        /** Atalhos de valor, na ordem: rótulo e salário. */
        abstract List<Object[]> shortcuts(int years);
        abstract void impact(Table panel, long salary, int years);
        abstract Reply send(long salary, int years);
        /** Chamado depois de fechar a janela com acordo. */
        abstract void signed(long salary, int years);
    }

    static final class Reply {
        final boolean accepted;
        final String message;
        final long counterSalary;
        final int counterYears;
        Reply(boolean accepted, String message, long counterSalary, int counterYears) {
            this.accepted = accepted;
            this.message = message;
            this.counterSalary = counterSalary;
            this.counterYears = counterYears;
        }
    }

    private final Main game;
    private final Case deal;
    private final Slider slider;
    private final Label amount;
    private final Label monthly;
    private final Label gaugeTitle;
    private final Label gaugeValue;
    private final Label reading;
    private final Meter meter = new Meter();
    private final Table shortcuts = new Table();
    private final Table years = new Table();
    private final Table impact = ScreenUI.createPanel();
    private final Table talk = new Table();
    private final TextButton send;
    private final TextButton counter;
    private final List<Table> lines = new ArrayList<>();
    private Reply lastReply;
    private boolean moving;

    static NegotiationDesk open(Main game, Stage stage, String name, Case deal) {
        NegotiationDesk desk = new NegotiationDesk(game, deal);
        desk.setName(name);
        desk.show(stage);
        desk.setSize(Math.min(WIDTH, stage.getWidth() - 40f), Math.min(HEIGHT, stage.getHeight() - 40f));
        desk.setPosition(Math.round((stage.getWidth() - desk.getWidth()) / 2f), Math.round((stage.getHeight() - desk.getHeight()) / 2f));
        return desk;
    }

    private NegotiationDesk(Main game, Case deal) {
        super("", game.skin);
        this.game = game;
        this.deal = deal;
        setModal(true);
        setBackground(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.GOLD));
        amount = text("", "font-title", 1.15f, StyleFactory.SOFT_YELLOW, Align.center);
        amount.setName("desk-amount");
        monthly = text("", "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.center);
        gaugeTitle = text(deal.gaugeTitle(), "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left);
        gaugeValue = text("", "font-title", .74f, ScreenUI.SUCCESS, Align.right);
        reading = text("", "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left);
        reading.setName("desk-reading");
        reading.setWrap(true);

        slider = ScreenUI.createPercentSlider(game.skin, 1);
        slider.setName("desk-salary");
        slider.setRange(deal.floor / 1_000f, Math.max(deal.ceiling, deal.floor + deal.step) / 1_000f);
        slider.setStepSize(Math.max(1f, deal.step / 1_000f));
        slider.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                if (moving) return;
                deal.salary = Math.round(slider.getValue()) * 1_000L;
                refresh();
            }
        });

        send = button(ScreenUI.createPrimaryButton(game.skin, deal.sendText), "desk-send", this::submit);
        counter = button(ScreenUI.createSecondaryButton(game.skin, "USAR CONTRAPROPOSTA"), "desk-counter", () -> {
            if (lastReply == null) return;
            deal.years = lastReply.counterYears;
            offer(lastReply.counterSalary);
        });
        counter.setVisible(false);

        Table content = getContentTable();
        content.pad(14f, 20f, 4f, 20f);
        content.add(header()).growX().height(74f).padBottom(12f).row();
        Table body = new Table();
        body.add(profile()).width(370f).growY().padRight(12f);
        body.add(terms()).grow().minWidth(0f).padRight(12f);
        impact.top();
        body.add(impact).width(420f).growY();
        content.add(body).grow().minHeight(0f).padBottom(12f).row();
        content.add(conversation()).growX().height(154f);

        Table buttons = getButtonTable();
        buttons.pad(8f, 20f, 14f, 20f);
        buttons.add(button(ScreenUI.createSecondaryButton(game.skin, "SAIR DA MESA"), "desk-cancel", this::hide)).width(230f).height(52f).left().expandX();
        buttons.add(counter).width(330f).height(52f).padRight(12f);
        buttons.add(send).width(380f).height(56f);
        say(false, deal.opening, StyleFactory.TEXT_PRIMARY);
        offer(deal.salary);
    }

    // ---------------------------------------------------------------- negociação

    private void offer(long salary) {
        deal.salary = Math.max(1_000L, salary);
        // Uma pedida pode passar do fim do controle: ele cresce em vez de cortar o valor.
        if (deal.salary > slider.getMaxValue() * 1_000f) slider.setRange(slider.getMinValue(), (float) Math.ceil(deal.salary / 1_000d));
        moving = true;
        slider.setValue(deal.salary / 1_000f);
        moving = false;
        refresh();
    }

    private void submit() {
        if (send.isDisabled()) return;
        long salary = deal.salary;
        int duration = deal.years;
        say(true, Money.exact(salary) + " por ano, " + span(duration) + ".", StyleFactory.TEXT_PRIMARY);
        Reply reply = deal.send(salary, duration);
        if (reply.accepted) {
            hide();
            deal.signed(salary, duration);
            return;
        }
        lastReply = reply.counterSalary > 0 ? reply : null;
        say(false, reply.message + (lastReply == null ? "" : " Pede " + Money.exact(reply.counterSalary) + " por ano, " + span(reply.counterYears) + "."),
            lastReply == null ? ScreenUI.DANGER : ScreenUI.WARNING);
        Motion.play(game, lastReply == null ? GameAudio.Cue.GROAN : GameAudio.Cue.PAPER);
        refresh();
    }

    private void refresh() {
        long salary = deal.salary;
        int chosen = deal.years;
        amount.setText(Money.exact(salary));
        monthly.setText("por ano  •  " + Money.format(salary / 12L) + " por mês");
        String blocked = deal.blocked(salary, chosen);
        int chance = blocked != null ? 0 : Math.max(0, Math.min(100, deal.chance(salary, chosen)));
        Color tone = chance >= 70 ? ScreenUI.SUCCESS : chance >= 45 ? StyleFactory.SOFT_YELLOW : chance >= 20 ? ScreenUI.WARNING : ScreenUI.DANGER;
        gaugeValue.setText(deal.gaugeValue(chance));
        gaugeValue.setColor(tone);
        meter.set(chance / 100f, tone);
        reading.setText(blocked != null ? blocked : deal.reading(salary, chosen));
        reading.setColor(blocked != null ? ScreenUI.DANGER : StyleFactory.TEXT_SECONDARY);
        send.setDisabled(blocked != null);
        counter.setVisible(lastReply != null && (salary != lastReply.counterSalary || chosen != lastReply.counterYears));

        shortcuts.clearChildren();
        for (Object[] shortcut : deal.shortcuts(chosen)) {
            final long value = (Long) shortcut[1];
            TextButton button = button(ScreenUI.createInteractiveButton(shortcut[0] + "  " + Money.format(value), game.skin), "desk-" + shortcut[0], () -> offer(value));
            button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            ScreenUI.setSelected(button, value == salary);
            shortcuts.add(button).growX().uniformX().height(40f).pad(0f, 4f, 0f, 4f);
        }
        years.clearChildren();
        for (int option = 1; option <= 5; option++) years.add(yearCard(option)).growX().uniformX().height(98f).pad(0f, 4f, 0f, 4f);
        impact.clearChildren();
        deal.impact(impact, salary, chosen);
    }

    private Table yearCard(final int option) {
        boolean selected = option == deal.years, ideal = option == deal.preferredYears;
        Table card = new Table();
        card.setName("desk-years-" + option);
        card.background(StyleFactory.createRoundedPanel(selected ? StyleFactory.SELECTED : StyleFactory.SURFACE_RAISED,
            selected ? StyleFactory.GOLD : ideal ? StyleFactory.DARK_GOLD : StyleFactory.BORDER_SOFT));
        card.add(text(ideal ? "PREFERIDA" : " ", "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.GOLD, Align.center)).row();
        card.add(text(span(option), "font-title", .66f, selected ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.center)).row();
        card.add(text(deal.yearNote(deal.salary, option), "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.center)).padTop(2f);
        card.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        card.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { deal.years = option; refresh(); }
        });
        return card;
    }

    // ---------------------------------------------------------------- montagem

    private Table header() {
        Table header = new Table();
        Table title = new Table();
        title.left();
        title.add(text(deal.eyebrow, "font-bold", ScreenUI.TEXT_BODY, StyleFactory.GOLD, Align.left)).left().row();
        Label name = text(deal.name.toUpperCase(Locale.ROOT), "font-title", .98f, StyleFactory.TEXT_PRIMARY, Align.left);
        name.setEllipsis(true);
        title.add(name).growX().minWidth(0f).left();
        header.add(title).growX().minWidth(0f).padRight(16f);
        if (!deal.badge.isEmpty()) header.add(ScreenUI.createBadge(game.skin, deal.badge, deal.badgeColor)).height(32f).top().padTop(6f);
        return header;
    }

    private Table profile() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(deal.portrait).size(196f, 196f).padBottom(6f).row();
        Label subtitle = text(deal.subtitle, "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.center);
        subtitle.setWrap(true);
        panel.add(subtitle).growX().minWidth(0f).padBottom(8f).row();
        for (String[] fact : deal.facts) fact(game, panel, fact[0], fact[1], StyleFactory.TEXT_PRIMARY);
        panel.add().expandY().row();
        if (deal.interest != null) {
            Table box = ScreenUI.createSubtlePanel();
            box.add(text(deal.interestTitle, "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.center)).padBottom(4f).row();
            box.add(deal.interest).row();
            if (!deal.interestNote.isEmpty()) {
                Label note = text(deal.interestNote, "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.center);
                note.setWrap(true);
                box.add(note).growX().minWidth(0f).padTop(5f);
            }
            panel.add(box).growX();
        }
        return panel;
    }

    private Table terms() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(16f, 20f, 16f, 20f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "SUA PROPOSTA")).left().row();
        Table value = new Table();
        value.add(button(ScreenUI.createSecondaryButton(game.skin, "-"), "desk-less", () -> offer(Math.max(deal.floor, deal.salary - deal.step)))).size(64f, 56f);
        value.add(amount).growX();
        value.add(button(ScreenUI.createSecondaryButton(game.skin, "+"), "desk-more", () -> offer(deal.salary + deal.step))).size(64f, 56f);
        panel.add(value).growX().padTop(6f).row();
        panel.add(monthly).padBottom(6f).row();
        panel.add(slider).growX().height(32f).padBottom(10f).row();
        panel.add(shortcuts).growX().row();
        panel.add(text("DURAÇÃO DO CONTRATO", "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.left)).left().padTop(16f).padBottom(6f).row();
        panel.add(years).growX().row();
        panel.add().expandY().row();
        Table gauge = new Table();
        gauge.add(gaugeTitle).left().expandX();
        gauge.add(gaugeValue).right();
        panel.add(gauge).growX().padTop(10f).row();
        panel.add(meter).growX().height(18f).padTop(4f).padBottom(8f).row();
        panel.add(reading).growX().minWidth(0f).height(46f);
        return panel;
    }

    private Table conversation() {
        Table panel = ScreenUI.createSubtlePanel();
        panel.setName("desk-talk");
        panel.pad(10f, 16f, 10f, 16f);
        talk.top().left();
        panel.add(talk).grow();
        return panel;
    }

    /** Guarda só as três últimas falas: a conversa cabe sem rolagem. */
    private void say(boolean yours, String message, Color color) {
        if (message.isEmpty()) return;
        Table line = new Table();
        Table speaker = ScreenUI.createBadge(game.skin, yours ? "VOCÊ" : shortName(), yours ? StyleFactory.ACTION : StyleFactory.BORDER_STRONG);
        line.add(speaker).width(170f).height(28f).padRight(14f);
        Label words = text(message, "default", ScreenUI.TEXT_VALUE, color, Align.left);
        words.setEllipsis(true);
        line.add(words).growX().minWidth(0f);
        lines.add(line);
        while (lines.size() > 3) lines.remove(0);
        talk.clearChildren();
        for (Table shown : lines) talk.add(shown).growX().height(42f).row();
        Motion.reveal(words, yours ? 0f : .18f);
    }

    private String shortName() {
        String[] parts = deal.name.trim().split("\\s+");
        return ScreenUI.shorten(parts[parts.length - 1], 14).toUpperCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------- peças compartilhadas

    static String span(int years) { return years + (years == 1 ? " ano" : " anos"); }

    static void fact(Main game, Table panel, String name, String value, Color color) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, name)).left().padRight(10f);
        Label shown = ScreenUI.createBoldValue(game.skin, value, color, Align.right);
        shown.setEllipsis(true);
        row.add(shown).growX().minWidth(0f);
        panel.add(row).growX().padTop(8f).row();
    }

    /** Camisa do clube com o número do atleta; sem número para quem ainda não chegou. */
    static Actor shirt(Main game, Club club, int number) {
        final com.badlogic.gdx.graphics.Texture texture = ClubUniformAssets.load(ClubUniformAssets.forClub(club));
        Image image = new Image(ClubUniformAssets.drawable(texture));
        image.setScaling(Scaling.fit);
        // A textura vive com a janela: sai da memória quando ela é retirada do palco.
        Stack jersey = new Stack() {
            private boolean attached;
            @Override protected void setStage(Stage stage) {
                super.setStage(stage);
                if (stage != null) attached = true;
                else if (attached) { attached = false; texture.dispose(); }
            }
        };
        jersey.add(image);
        if (number > 0) {
            Label label = new Label(String.valueOf(number), game.skin, "font-title");
            label.setFontScale(.92f);
            Table chest = new Table();
            chest.bottom().add(label).padBottom(28f);
            jersey.add(chest);
        }
        return jersey;
    }

    /** Folha de antes e depois contra os limites da liga, igual para renovação e contratação. */
    static void payroll(Main game, Table panel, Club club, long projected, long salary, int years, String until) {
        ClubFinance finance = club.getFinance();
        panel.add(ScreenUI.createSectionTitle(game.skin, "IMPACTO NA FOLHA")).left().padBottom(14f).row();
        PayrollBar bar = new PayrollBar(finance, projected);
        panel.add(bar).growX().height(24f).padBottom(12f).row();
        Color tone = PayrollBar.color(finance, projected);
        fact(game, panel, "Folha hoje", Money.format(finance.getAnnualPayroll()), StyleFactory.TEXT_PRIMARY);
        fact(game, panel, "Folha com o acordo", Money.format(projected), tone);
        fact(game, panel, "Situação", finance.getPayrollStatus(projected), tone);
        panel.add(ScreenUI.createDivider()).growX().height(1f).padTop(12f).padBottom(4f).row();
        fact(game, panel, "Salary Cap", Money.format(finance.getSalaryCap()), StyleFactory.SOFT_YELLOW);
        fact(game, panel, "Luxury Tax", Money.format(finance.getLuxuryTaxThreshold()), ScreenUI.WARNING);
        fact(game, panel, "Hard Cap", Money.format(finance.getHardCap()), ScreenUI.DANGER);
        fact(game, panel, "Espaço até o Hard Cap", Money.format(finance.getHardCap() - projected), projected > finance.getHardCap() ? ScreenUI.DANGER : StyleFactory.TEXT_PRIMARY);
        long tax = finance.getLuxuryTaxAmount(projected);
        if (tax > 0) fact(game, panel, "Taxa anual estimada", Money.format(tax), ScreenUI.WARNING);
        panel.add(ScreenUI.createDivider()).growX().height(1f).padTop(12f).padBottom(4f).row();
        fact(game, panel, "Custo total do contrato", Money.format(salary * years), StyleFactory.SOFT_YELLOW);
        fact(game, panel, "Vínculo até", until, StyleFactory.TEXT_PRIMARY);
        panel.add().expandY();
    }

    /** Ficha comum aos jogadores. */
    static void describe(Case deal, Player player, Club club) {
        deal.name = player.getName();
        deal.subtitle = player.getPosition() + "  •  " + player.getAge() + " anos  •  " + player.getNationality();
        deal.facts.add(new String[] {"Overall", String.valueOf(player.getOverall())});
        deal.facts.add(new String[] {"Potencial", io.github.some_example_name.model.PlayerPotentialDisplay.forViewer(player, club)});
    }

    private Label text(String value, String style, float scale, Color color, int align) {
        Label label = new Label(value, game.skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(align);
        return label;
    }

    private static TextButton button(final TextButton button, String name, final Runnable action) {
        button.setName(name);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!button.isDisabled()) action.run(); }
        });
        return button;
    }

    /** Barra que desliza até o novo valor. */
    private static final class Meter extends Widget {
        private final Drawable pixel = StyleFactory.createSolid(Color.WHITE);
        private final Color tone = new Color(ScreenUI.SUCCESS);
        private Color target = ScreenUI.SUCCESS;
        private float value, shown;

        void set(float value, Color color) { this.value = value; target = color; }

        @Override public void act(float delta) {
            super.act(delta);
            float step = Motion.isEnabled() ? Math.min(1f, delta * 9f) : 1f;
            shown += (value - shown) * step;
            tone.lerp(target, step);
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float alpha = parentAlpha * getColor().a;
            batch.setColor(StyleFactory.TRACK.r, StyleFactory.TRACK.g, StyleFactory.TRACK.b, alpha);
            pixel.draw(batch, getX(), getY(), getWidth(), getHeight());
            batch.setColor(tone.r, tone.g, tone.b, alpha);
            if (shown > .002f) pixel.draw(batch, getX(), getY(), getWidth() * shown, getHeight());
            batch.setColor(Color.WHITE);
        }
        @Override public float getPrefWidth() { return 0f; }
        @Override public float getPrefHeight() { return 18f; }
    }
}
