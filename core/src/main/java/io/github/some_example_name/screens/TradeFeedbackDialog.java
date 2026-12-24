package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.TradeDecision;
import io.github.some_example_name.model.TradeDesk;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeTable;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** Resposta do outro clube: veredito, motivos e os caminhos que ele aceitaria. */
public class TradeFeedbackDialog extends GameDialog {

    public interface TradeDialogListener {
        /** Fecha a troca com a oferta indicada; nula mantém a proposta atual. */
        void onClose(TradeOffer offer);
        /** Leva a sugestão para a mesa, sem fechar. */
        void onLoad(TradeOffer offer);
        void onPress();
        void onModify();
    }

    private static final float WIDTH = 900f;
    /** A direção rival compara os valores antes de responder. */
    private static final float VERDICT_AT = 0.75f;

    private final Skin skin;
    private final Club club;
    private final TradeTable.Response response;
    private final TradeDialogListener listener;

    public TradeFeedbackDialog(Skin skin, Club club, TradeTable.Response response, TradeDialogListener listener) {
        super("", skin);
        this.skin = skin;
        this.club = club;
        this.response = response;
        this.listener = listener;
        setName("trade-feedback-dialog");
        setModal(true);
        setMovable(false);

        Table root = getContentTable();
        root.background(StyleFactory.createDialogBoard());
        root.pad(18f);
        root.add(createHeader()).width(WIDTH).padBottom(10f).row();
        if (response.getDaysClosed() == 0 || !response.getReasons().isEmpty()) {
            root.add(createInterest()).growX().padBottom(10f).row();
        }
        if (!response.getReasons().isEmpty()) root.add(createReasons()).growX().padBottom(10f).row();
        if (!response.getIdeas().isEmpty()) root.add(createIdeas()).growX().row();
        createActions();
    }

    private boolean accepted() { return response.getDecision().getStatus() == TradeDecision.Status.ACCEPTED; }

    private Table createHeader() {
        TradeDecision.Status status = response.getDecision().getStatus();
        Color color = status == TradeDecision.Status.ACCEPTED ? ScreenUI.SUCCESS
            : status == TradeDecision.Status.CONSIDERED ? ScreenUI.WARNING : ScreenUI.DANGER;
        Label name = new Label(club.getName().toUpperCase(), skin, "font-title");
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setColor(StyleFactory.GOLD);
        Container<Table> verdict = new Container<>(ScreenUI.createBadge(skin, status.getLabel(), color));
        verdict.setTransform(true);
        verdict.setOrigin(Align.center);
        verdict.fill();
        Motion.stamp(verdict, VERDICT_AT, null);

        Label quote = new Label("“" + response.getDecision().getFeedbackMessage() + "”", skin);
        quote.setWrap(true);
        quote.setColor(StyleFactory.CREME_AGED);
        quote.setFontScale(ScreenUI.TEXT_BODY);
        Motion.reveal(quote, VERDICT_AT);

        Table header = new Table();
        header.add(name).left().expandX();
        header.add(verdict).height(32f).right().row();
        header.add(quote).colspan(2).growX().padTop(8f);
        return header;
    }

    private Table createInterest() {
        int interest = response.getInterest();
        Table panel = ScreenUI.createSubtlePanel();
        panel.add(ScreenUI.createBoldValue(skin, TradeInterestBar.labelFor(interest),
            TradeInterestBar.colorFor(interest), Align.left)).left().expandX();
        panel.add(createPatience(skin, response.getPatience(), response.getDaysClosed())).right().row();
        panel.add(new TradeInterestBar(interest, 0)).colspan(2).growX().height(14f).padTop(8f).padBottom(6f);
        return panel;
    }

    /** Pontos de paciência: cheios são chances de insistir antes de o clube deixar a mesa. */
    static Table createPatience(Skin skin, int patience, int daysClosed) {
        Table row = new Table();
        if (daysClosed > 0) {
            row.add(ScreenUI.createBoldValue(skin, "FORA DA MESA POR " + daysClosed + (daysClosed == 1 ? " DIA" : " DIAS"),
                ScreenUI.DANGER, Align.right));
            return row;
        }
        row.add(ScreenUI.createSubtitle(skin, "PACIÊNCIA")).padRight(8f);
        for (int index = 0; index < TradeDesk.MAX_PATIENCE; index++) {
            boolean left = index < patience;
            Table pip = new Table();
            pip.background(StyleFactory.createSolid(!left ? StyleFactory.BORDER_STRONG
                : patience == 1 ? ScreenUI.DANGER : StyleFactory.GOLD));
            row.add(pip).size(22f, 8f).padLeft(4f);
        }
        return row;
    }

    private Table createReasons() {
        Table panel = ScreenUI.createSubtlePanel();
        panel.add(ScreenUI.createSectionTitle(skin, "O QUE PESOU")).colspan(2).left().padBottom(6f).row();
        int index = 0;
        for (TradeTable.Reason reason : response.getReasons()) {
            Color color = reason.isPositive() ? ScreenUI.SUCCESS : ScreenUI.WARNING;
            Label sign = ScreenUI.createBoldValue(skin, reason.isPositive() ? "+" : "−", color, Align.center);
            Label text = new Label(reason.getText(), skin);
            text.setFontScale(ScreenUI.TEXT_BODY);
            text.setWrap(true);
            panel.add(sign).width(26f).top();
            panel.add(text).growX().padBottom(4f).row();
            Motion.reveal(text, VERDICT_AT + 0.12f * ++index);
        }
        return panel;
    }

    private Table createIdeas() {
        Table panel = new Table();
        panel.add(ScreenUI.createSectionTitle(skin, "ASSIM O CLUBE FECHA")).left().padBottom(6f).row();
        int index = 0;
        for (TradeTable.Idea idea : response.getIdeas()) {
            Table row = createIdeaRow(skin, idea, () -> close(() -> listener.onLoad(idea.getOffer())),
                () -> close(() -> listener.onClose(idea.getOffer())));
            panel.add(row).growX().padBottom(6f).row();
            Motion.reveal(row, VERDICT_AT + 0.3f + 0.12f * index++);
        }
        return panel;
    }

    static Table createIdeaRow(Skin skin, TradeTable.Idea idea, Runnable onLoad, Runnable onClose) {
        Label title = ScreenUI.createSubtitle(skin, idea.getTitle());
        title.setColor(StyleFactory.SOFT_YELLOW);
        Label change = new Label(idea.getChange(), skin, "font-bold");
        change.setFontScale(ScreenUI.TEXT_BODY);
        change.setWrap(true);
        Table text = new Table();
        text.add(title).left().row();
        text.add(change).growX().left().padTop(2f);

        Table row = new Table();
        row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.BORDER_STRONG));
        row.pad(8f, 14f, 8f, 10f);
        row.add(text).growX().left();
        TextButton load = ScreenUI.createSecondaryButton(skin, "LEVAR À MESA");
        load.addListener(onClick(onLoad));
        row.add(load).width(160f).height(42f).padLeft(10f);
        if (onClose != null) {
            TextButton deal = ScreenUI.createPrimaryButton(skin, "FECHAR");
            deal.addListener(onClick(onClose));
            row.add(deal).width(120f).height(42f).padLeft(8f);
        }
        return row;
    }

    private void createActions() {
        Table buttons = getButtonTable();
        buttons.pad(10f);
        Motion.reveal(buttons, VERDICT_AT + 0.2f);
        if (accepted()) {
            TextButton confirm = ScreenUI.createPrimaryButton(skin, "EFETIVAR TROCA");
            confirm.addListener(onClick(() -> close(() -> listener.onClose(null))));
            buttons.add(confirm).width(230f).height(48f).padRight(8f);
        } else if (response.getPressChance() > 0) {
            TextButton press = ScreenUI.createPrimaryButton(skin, "BATER O PÉ • " + response.getPressChance() + "%");
            press.setName("trade-press");
            press.addListener(onClick(() -> close(listener::onPress)));
            buttons.add(press).width(230f).height(48f).padRight(8f);
        }
        TextButton modify = ScreenUI.createSecondaryButton(skin, response.getDaysClosed() > 0 ? "VOLTAR" : "AJUSTAR PROPOSTA");
        modify.addListener(onClick(() -> close(listener::onModify)));
        buttons.add(modify).width(210f).height(48f);
        if (!accepted() && response.getPressChance() > 0) {
            buttons.row();
            buttons.add(ScreenUI.createSubtitle(skin, "Se o clube não ceder, a paciência cai dois pontos."))
                .colspan(2).padTop(6f);
        }
    }

    private void close(Runnable action) {
        hide();
        if (listener != null) action.run();
    }

    private static ClickListener onClick(Runnable action) {
        return new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        };
    }
}
