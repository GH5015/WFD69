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
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.SmartTradeEvaluator;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRulesValidator;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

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

        TextButton send = ScreenUI.createPrimaryButton(skin, "ANALISAR PROPOSTA");
        send.setDisabled(!validation.isValid);
        send.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (validation.isValid) onAnalyze.run();
            }
        });
        panel.add(send).width(225f).height(46f);
        panel.row();
        panel.add(createImpact(user, target)).colspan(6).growX().height(120f).padTop(9f);
        return panel;
    }

    private Table createAssetCount(TradeSide side) {
        return ScreenUI.createStatusBox(skin, side.club().getName().toUpperCase(),
            side.assetCount() + " ativos", StyleFactory.SOFT_YELLOW);
    }

    private Table createImpact(TradeSide user, TradeSide target) {
        Table panel = ScreenUI.createSubtlePanel();
        panel.add(ScreenUI.createSectionTitle(skin, "IMPACTO NO SALARY CAP E VALOR PERCEBIDO"))
            .colspan(2).center().padBottom(5f).row();
        panel.add(createImpactCard(user)).growX().uniformX().padRight(8f);
        panel.add(createImpactCard(target)).growX().uniformX();
        return panel;
    }

    private Table createImpactCard(TradeSide outgoing) {
        Club club = outgoing.club();
        TradeSide incoming = outgoing.opposite();
        ClubFinance finance = club.getFinance();
        long payroll = finance.getAnnualPayroll();
        long delta = salaries(incoming) - salaries(outgoing);
        long projected = payroll + delta;
        long valueDelta = perceivedValue(club, incoming) - perceivedValue(club, outgoing);
        Color capColor = projected > finance.getHardCap() ? ScreenUI.DANGER
            : projected > finance.getLuxuryTaxThreshold() ? ScreenUI.WARNING
            : projected > finance.getSalaryCap() ? StyleFactory.SOFT_YELLOW : ScreenUI.SUCCESS;

        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, capColor));
        card.pad(7f, 12f, 7f, 12f);
        card.add(ScreenUI.createBoldValue(skin, ScreenUI.shorten(club.getName(), 24), StyleFactory.CREME_AGED, Align.left))
            .left().expandX();
        card.add(ScreenUI.createBoldValue(skin, (delta >= 0 ? "+" : "") + TradeText.money(delta),
            delta <= 0 ? ScreenUI.SUCCESS : ScreenUI.WARNING, Align.right)).right().padRight(10f);
        card.add(ScreenUI.createBoldValue(skin, "TV " + (valueDelta >= 0 ? "+" : "") + valueDelta,
            valueDelta >= 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.right)).right().row();
        card.add(ScreenUI.createSubtitle(skin, "Folha: " + TradeText.money(payroll) + " → " + TradeText.money(projected)))
            .left().colspan(3).row();
        card.add(ScreenUI.createSubtitle(skin, "Soft " + TradeText.money(finance.getSalaryCap())
            + " • Tax " + TradeText.money(finance.getLuxuryTaxThreshold())
            + " • Hard " + TradeText.money(finance.getHardCap()))).left().expandX().colspan(2);
        card.add(ScreenUI.createBoldValue(skin, finance.getPayrollStatus(projected), capColor, Align.right)).right();
        return card;
    }

    private static long salaries(TradeSide side) {
        return side.players().stream().mapToLong(Player::getAnnualSalary).sum();
    }

    private long perceivedValue(Club club, TradeSide side) {
        return SmartTradeEvaluator.calculateTotalPerceivedValue(
            club, side.players(), side.picks(), game.league.getCurrentSeason());
    }
}
