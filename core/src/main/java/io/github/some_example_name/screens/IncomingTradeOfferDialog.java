package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeExecutionService;
import io.github.some_example_name.model.TradeImpact;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRulesValidator;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;
import java.util.Locale;

/** Apresenta ao usuário propostas espontâneas enviadas pelas franquias da IA. */
public final class IncomingTradeOfferDialog {
    private IncomingTradeOfferDialog() { }

    public static boolean showPending(Stage stage, Main game, Club userClub) {
        return showPending(stage, game, userClub, null);
    }

    public static boolean showPending(Stage stage, Main game, Club userClub, Runnable onResolved) {
        if (stage == null || game == null || game.league == null || userClub == null) return false;
        final TradeOffer offer = game.league.getPendingIncomingTradeOffer();
        if (offer == null) return false;

        TradeRulesValidator.ValidationResult validation =
            TradeRulesValidator.validateRules(offer, game.league);
        if (!validation.isValid) {
            game.league.clearPendingIncomingTradeOffer(offer);
            return false;
        }

        final Club partner = offer.getTargetClub();
        final Dialog dialog = new GameDialog("OFERTA DE TROCA RECEBIDA", game.skin);
        Table content = new Table();
        content.top().pad(14f);

        Label heading = ScreenUI.createBoldValue(
            game.skin,
            partner.getName().toUpperCase(),
            StyleFactory.SOFT_YELLOW,
            Align.center
        );
        heading.setFontScale(ScreenUI.TEXT_HEADING);
        content.add(heading).colspan(2).growX().center().row();

        Label subtitle = ScreenUI.createSubtitle(game.skin, motive(partner, offer));
        subtitle.setAlignment(Align.center);
        content.add(subtitle).colspan(2).growX().center().padTop(4f).padBottom(14f).row();

        content.add(revealed(0.25f, createAssetPanel(
            game,
            partner.getName() + " OFERECE",
            offer.getTargetPlayers(),
            offer.getTargetPicks(),
            ScreenUI.SUCCESS
        ))).width(390f).height(260f).growY().padRight(10f);

        content.add(revealed(0.55f, createAssetPanel(
            game,
            "SUA FRANQUIA ENVIA",
            offer.getUserPlayers(),
            offer.getUserPicks(),
            ScreenUI.WARNING
        ))).width(390f).height(260f).growY().row();

        content.add(revealed(0.8f, createImpact(game, userClub, offer))).colspan(2).growX().padTop(10f);
        dialog.getContentTable().add(content).width(830f).pad(8f);

        TextButton reject = ScreenUI.createInteractiveButton("RECUSAR", game.skin);
        TextButton negotiate = ScreenUI.createInteractiveButton("NEGOCIAR", game.skin);
        TextButton accept = ScreenUI.createPrimaryButton(game.skin, "ACEITAR TROCA");

        reject.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.league.clearPendingIncomingTradeOffer(offer);
                dialog.hide();
                if (onResolved != null) onResolved.run();
            }
        });
        negotiate.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.league.clearPendingIncomingTradeOffer(offer);
                dialog.hide();
                game.setScreen(new TradeScreen(game, userClub, offer));
            }
        });
        accept.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                TradeRulesValidator.ValidationResult currentValidation =
                    TradeRulesValidator.validateRules(offer, game.league);
                if (!currentValidation.isValid) {
                    game.league.clearPendingIncomingTradeOffer(offer);
                    dialog.hide();
                    Dialog invalid = new GameDialog("OFERTA INDISPONÍVEL", game.skin);
                    invalid.text(currentValidation.reason);
                    invalid.button("OK");
                    invalid.show(stage);
                    return;
                }

                boolean completed = TradeExecutionService.execute(game.league, offer);
                game.league.clearPendingIncomingTradeOffer(offer);
                if (completed) {
                    game.league.getTradeDesk().dealClosed(partner);
                    game.requestAutosave();
                }
                dialog.hide();
                if (completed) {
                    Moments.trade(stage, game, offer, onResolved);
                    return;
                }
                Dialog result = new GameDialog("TROCA NÃO CONCLUÍDA", game.skin);
                result.text("A proposta deixou de atender às regras da WFL.");
                TextButton continueButton = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR");
                continueButton.addListener(new ClickListener() {
                    @Override public void clicked(InputEvent event, float x, float y) {
                        result.hide();
                        if (onResolved != null) onResolved.run();
                    }
                });
                result.button(continueButton);
                result.show(stage);
            }
        });

        dialog.getButtonTable().add(reject).width(190f).height(46f).pad(8f);
        dialog.getButtonTable().add(negotiate).width(190f).height(46f).pad(8f);
        dialog.getButtonTable().add(accept).width(230f).height(46f).pad(8f);
        dialog.show(stage);
        Motion.play(game, GameAudio.Cue.NOTICE);
        return true;
    }

    private static Table revealed(float delay, Table panel) {
        Motion.reveal(panel, delay);
        return panel;
    }

    private static Table createAssetPanel(
        Main game,
        String titleText,
        List<Player> players,
        List<DraftPick> picks,
        Color accent
    ) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(10f);
        Label title = ScreenUI.createBoldValue(game.skin, titleText.toUpperCase(), accent, Align.left);
        title.setFontScale(ScreenUI.TEXT_CAPTION);
        panel.add(title).growX().left().padBottom(8f).row();

        int index = 0;
        for (Player player : players) {
            Table row = ScreenUI.createRow(index++);
            Table identity = new Table();
            identity.left();
            identity.add(ScreenUI.createBoldValue(
                game.skin, player.getName(), StyleFactory.CREME_AGED, Align.left
            )).growX().left().row();
            identity.add(ScreenUI.createSubtitle(
                game.skin,
                player.getPosition() + " • " + player.getAge() + " anos"
            )).growX().left();
            row.add(new PlayerPortrait(player)).size(44f).padLeft(8f);
            row.add(identity).growX().left().padLeft(8f);
            row.add(ScreenUI.createBoldValue(
                game.skin, "OVR " + player.getOverall(), accent, Align.right
            )).width(80f).right().padRight(8f);
            panel.add(row).growX().height(54f).padBottom(5f).row();
        }

        for (DraftPick pick : picks) {
            Table row = ScreenUI.createRow(index++);
            String original = pick.getOriginalOwner() != null ? pick.getOriginalOwner().getName() : "WFL";
            Table identity = new Table();
            identity.left();
            identity.add(ScreenUI.createBoldValue(
                game.skin,
                pick.getYear() + " • " + pick.getRound() + "ª RODADA",
                StyleFactory.CREME_AGED,
                Align.left
            )).growX().left().row();
            identity.add(ScreenUI.createSubtitle(
                game.skin,
                "Pick de " + original + " • geral #" + pick.getProjectedOverallPosition()
            )).growX().left();
            row.add(identity).growX().left().padLeft(8f);
            panel.add(row).growX().height(54f).padBottom(5f).row();
        }
        return panel;
    }

    /** Por que o telefone tocou: carência, fase do clube ou a sua lista de trocas. */
    private static String motive(Club partner, TradeOffer offer) {
        List<String> needs = ClubNeedEvaluator.topNeeds(partner, 5);
        String appetite = TradeText.appetite(ClubNeedEvaluator.getTeamPhase(partner));
        for (Player player : offer.getUserPlayers()) {
            if (needs.contains(player.getPosition())) {
                return "Procura " + player.getPosition() + " e quer " + player.getName() + "  •  " + appetite;
            }
        }
        return offer.getUserPlayers().isEmpty() ? "Quer a sua escolha de Draft  •  " + appetite
            : "Quer " + offer.getUserPlayers().get(0).getName() + "  •  " + appetite;
    }

    private static Table createImpact(Main game, Club userClub, TradeOffer offer) {
        TradeImpact impact = TradeImpact.forClub(userClub, offer.getUserPlayers(), offer.getTargetPlayers());
        double delta = impact.getElevenDelta();
        boolean untouched = Math.abs(delta) < .05d;
        Table panel = ScreenUI.createSubtlePanel();
        panel.add(ScreenUI.createSubtitle(game.skin, "SEU TIME TITULAR")).left().expandX();
        panel.add(ScreenUI.createSubtitle(game.skin, "SUA FOLHA ANUAL")).right().row();
        panel.add(ScreenUI.createBoldValue(game.skin, String.format(Locale.US, "%.1f → %.1f", impact.getElevenBefore(),
            impact.getElevenAfter()) + "  •  " + impact.getHighlight(),
            untouched ? Color.WHITE : delta > 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.left)).left().padTop(3f);
        panel.add(ScreenUI.createBoldValue(game.skin, (impact.getPayrollDelta() >= 0 ? "+" : "")
            + TradeText.money(impact.getPayrollDelta()), impact.getPayrollDelta() <= 0 ? ScreenUI.SUCCESS : ScreenUI.WARNING,
            Align.right)).right().padTop(3f);
        return panel;
    }
}
