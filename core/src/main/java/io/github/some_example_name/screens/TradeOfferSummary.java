package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.TradeImpact;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRulesValidator;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Rodapé da proposta: validade, envio e efeito na folha e no valor de cada clube. */
final class TradeOfferSummary {
    private final Main game;
    private final Skin skin;
    private final TradeOffer offer;
    private final Runnable onAnalyze;

    TradeOfferSummary(Main game, TradeOffer offer, Runnable onAnalyze) {
        this.game = game;
        this.skin = game.skin;
        this.offer = offer;
        this.onAnalyze = onAnalyze;
    }

    Table build() {
        TradeRulesValidator.ValidationResult validation = TradeRulesValidator.validateRules(offer, game.league);
        TradeSide user = new TradeSide(offer, true);
        TradeSide target = user.opposite();

        Label arrow = new Label("⇄", skin, "font-title");
        arrow.setFontScale(ScreenUI.TEXT_HEADING);
        arrow.setColor(StyleFactory.GOLD);

        Table panel = ScreenUI.createPanel();
        panel.add(createAssetCount(user)).width(260f).height(56f).padRight(8f);
        panel.add(arrow).width(52f).center();
        panel.add(createAssetCount(target)).width(260f).height(56f).padRight(20f);
        panel.add().expandX();
        if (!validation.isValid) {
            Label error = new Label(validation.reason, skin, "font-bold");
            error.setFontScale(ScreenUI.TEXT_CAPTION);
            error.setColor(ScreenUI.DANGER);
            error.setWrap(true);
            error.setAlignment(Align.right);
            panel.add(error).width(350f).right().padRight(12f);
        }

        TextButton send = ScreenUI.createPrimaryButton(skin, "APRESENTAR PROPOSTA");
        send.setDisabled(!validation.isValid);
        send.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (validation.isValid) onAnalyze.run();
            }
        });
        panel.add(send).width(250f).height(46f);
        panel.row();
        panel.add(createImpact(user, target)).colspan(6).growX().height(120f).padTop(9f);
        return panel;
    }

    private Table createAssetCount(TradeSide side) {
        return ScreenUI.createStatusBox(skin, side.club().getName().toUpperCase(),
            side.assetCount() + (side.assetCount() == 1 ? " ativo" : " ativos"), StyleFactory.SOFT_YELLOW);
    }

    private Table createImpact(TradeSide user, TradeSide target) {
        Table panel = new Table();
        panel.add(createImpactCard(user)).grow().uniformX().padRight(10f);
        panel.add(createImpactCard(target)).grow().uniformX();
        return panel;
    }

    /** O que muda para cada clube: time titular, folha e margem no teto salarial. */
    private Table createImpactCard(TradeSide outgoing) {
        Club club = outgoing.club();
        TradeSide incoming = outgoing.opposite();
        TradeImpact impact = TradeImpact.forClub(club, outgoing.players(), incoming.players());
        ClubFinance finance = club.getFinance();
        long payroll = finance.getAnnualPayroll();
        long projected = payroll + impact.getPayrollDelta();
        double delta = impact.getElevenDelta();
        boolean untouched = Math.abs(delta) < .05d;
        Color fieldColor = untouched ? ScreenUI.MUTED_TEXT : delta > 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER;
        Color capColor = projected > finance.getHardCap() ? ScreenUI.DANGER
            : projected > finance.getLuxuryTaxThreshold() ? ScreenUI.WARNING
            : projected > finance.getSalaryCap() ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS;

        Table field = new Table();
        field.add(ScreenUI.createSubtitle(skin, "TIME TITULAR")).left().row();
        field.add(ScreenUI.createBoldValue(skin, String.format(Locale.US, "%.1f → %.1f  (%+.1f)", impact.getElevenBefore(),
            impact.getElevenAfter(), untouched ? 0d : delta), fieldColor, Align.left)).left().padTop(2f).row();
        field.add(ScreenUI.createSubtitle(skin, impact.getHighlight())).left().padTop(2f);

        Table money = new Table();
        money.add(ScreenUI.createSubtitle(skin, "FOLHA ANUAL")).right().row();
        money.add(ScreenUI.createBoldValue(skin, TradeText.money(projected) + "  ("
            + (impact.getPayrollDelta() >= 0 ? "+" : "") + TradeText.money(impact.getPayrollDelta()) + ")",
            capColor, Align.right)).right().padTop(2f).row();
        money.add(ScreenUI.createSubtitle(skin, finance.getPayrollStatus(projected) + "  •  Hard Cap "
            + TradeText.money(finance.getHardCap()))).right().padTop(2f);

        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, StyleFactory.BORDER_STRONG));
        card.pad(8f, 14f, 8f, 14f);
        card.add(field).left().expandX();
        card.add(money).right();
        return card;
    }
}
