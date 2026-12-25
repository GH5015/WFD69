package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.FreeAgencyService;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;

/** Resultado das propostas resolvidas no último avanço de calendário. */
public final class FreeAgencyDecisionDialog {
    private FreeAgencyDecisionDialog() {
    }

    public static boolean showPending(Stage stage, Main game) {
        if (stage == null || game == null || game.freeAgencyService == null) {
            return false;
        }

        List<FreeAgencyService.Offer> decisions =
            game.freeAgencyService.consumeUserDecisions();
        if (decisions.isEmpty()) return false;
        // A resposta já mudou elenco ou negociação; não depende da próxima partida.
        game.requestAutosave();

        Dialog dialog = new GameDialog("RESULTADO DAS NEGOCIAÇÕES", game.skin);
        Table content = new Table();
        content.top().pad(12f);

        Label subtitle = ScreenUI.createSubtitle(
            game.skin,
            decisions.size() == 1
                ? "Uma proposta recebeu resposta após o avanço do dia."
                : decisions.size() + " propostas receberam resposta após o avanço do dia."
        );
        subtitle.setAlignment(Align.center);
        content.add(subtitle).width(650f).padBottom(12f).row();

        int index = 0;
        for (FreeAgencyService.Offer offer : decisions) {
            boolean accepted =
                offer.getStatus() == FreeAgencyService.OfferStatus.ACCEPTED;
            boolean counter = offer.getStatus() == FreeAgencyService.OfferStatus.COUNTER_OFFER;
            Color statusColor = accepted ? ScreenUI.SUCCESS : counter ? ScreenUI.WARNING : ScreenUI.DANGER;

            Table row = ScreenUI.createRow(index++);
            Table identity = new Table();
            identity.left();
            identity.add(ScreenUI.createBoldValue(
                game.skin,
                offer.getPlayer().getName(),
                StyleFactory.CREME_AGED,
                Align.left
            )).left().row();
            identity.add(ScreenUI.createSubtitle(
                game.skin,
                offer.getPlayer().getPosition() + " • OVR " +
                    offer.getPlayer().getOverall()
            )).left().padTop(2f);
            row.add(identity).width(205f).left().padLeft(9f);

            row.add(ScreenUI.createBoldValue(
                game.skin,
                offer.getStatus().getLabel(),
                statusColor,
                Align.center
            )).width(105f);

            Label message = ScreenUI.createSubtitle(
                game.skin,
                offer.getDecisionMessage()
            );
            message.setWrap(true);
            message.setColor(Color.WHITE);
            row.add(message).width(340f).left().pad(7f);
            content.add(row).width(670f).minHeight(72f).padBottom(5f).row();
            if (counter) {
                boolean disputed = offer.getRivalClub() != null;
                Table answers = new Table();
                TextButton accept = ScreenUI.createPrimaryButton(game.skin, (disputed ? "COBRIR: " : "ACEITAR: ") + Money.format(offer.getCounterAnnualSalary()));
                TextButton middle = ScreenUI.createInteractiveButton("MEIO-TERMO: " + Money.format(middle(offer)), game.skin);
                answer(stage, game, offer, accept, offer.getCounterAnnualSalary(), accept, middle);
                answer(stage, game, offer, middle, middle(offer), accept, middle);
                answers.add(accept).width(310f).height(40f);
                if (!disputed) answers.add(middle).width(330f).height(40f).padLeft(10f);
                content.add(answers).padBottom(6f).row();
                Label hint = ScreenUI.createSubtitle(game.skin, disputed
                    ? "Sem resposta no prazo, ele assina com " + offer.getRivalClub().getName() + "."
                    : "Para mudar a duração ou propor outro valor, abra o jogador na Free Agency.");
                hint.setWrap(true);
                hint.setAlignment(Align.center);
                content.add(hint).width(650f).padBottom(10f).row();
            }
        }

        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setFadeScrollBars(false);
        dialog.getContentTable().add(scroll).width(710f).height(
            Math.min(480f, 90f + decisions.size() * 190f)
        ).pad(10f);
        dialog.button("CONTINUAR", true);
        dialog.show(stage);
        return true;
    }

    private static long middle(FreeAgencyService.Offer offer) {
        return (offer.getAnnualSalary() + offer.getCounterAnnualSalary()) / 2_000L * 1_000L;
    }

    /** Uma resposta por contraproposta: usar um botão trava os dois. */
    private static void answer(final Stage stage, final Main game, final FreeAgencyService.Offer offer, TextButton button,
                               final long salary, final TextButton... all) {
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (((TextButton) event.getListenerActor()).isDisabled()) return;
                FreeAgencyService.Submission submission = game.freeAgencyService.submitOffer(
                    game.playerClub, offer.getPlayer(), salary, offer.getCounterYears());
                new GameDialog("NEGOCIAÇÃO", game.skin).text(submission.getMessage()).button("OK").show(stage);
                if (!submission.isAccepted()) return;
                for (TextButton used : all) used.setDisabled(true);
                game.requestAutosave();
            }
        });
    }
}
