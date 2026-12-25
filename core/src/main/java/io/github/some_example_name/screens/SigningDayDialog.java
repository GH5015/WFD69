package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.OfferWindow;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;

/** Dia das assinaturas: quem cada jogador escolheu depois da janela de propostas. */
final class SigningDayDialog extends GameDialog {
    private static final float WIDTH = 1560f, HEIGHT = 820f;
    private final Main game;
    private final Runnable onClosed;

    private SigningDayDialog(Main game, Club club, Runnable onClosed) {
        super("", game.skin);
        this.game = game;
        this.onClosed = onClosed;
        setName("signing-day");
        List<OfferWindow.Decision> decisions = game.freeAgencyService.getOfferWindow().getDecisions();
        int signed = 0, disputed = 0, won = 0;
        OfferWindow.Decision richest = null;
        for (OfferWindow.Decision decision : decisions) {
            if (decision.getUserPlace() > 0) disputed++;
            if (decision.getClub() == null) continue;
            signed++;
            if (decision.getClub() == club) won++;
            if (richest == null || decision.getAnnualSalary() > richest.getAnnualSalary()) richest = decision;
        }
        Table content = getContentTable();
        content.add(band(game.skin, won > 0 ? Tone.SUCCESS : Tone.INFO, "ok-50", "DIA DAS ASSINATURAS",
            SeasonCalendar.SIGNING_DAY + " de novembro  •  a janela de propostas terminou e os jogadores escolheram", null)).growX().row();

        Table facts = new Table();
        facts.defaults().growX().uniformX().padRight(10f);
        facts.add(ScreenUI.createStatusBox(game.skin, "ASSINARAM", signed + " de " + decisions.size(), StyleFactory.SOFT_YELLOW));
        facts.add(ScreenUI.createStatusBox(game.skin, "MAIOR CONTRATO", richest == null ? "—" : Money.format(richest.getAnnualSalary()) + "/ano", ScreenUI.SUCCESS));
        facts.add(ScreenUI.createStatusBox(game.skin, "SUAS DISPUTAS", String.valueOf(disputed), Color.WHITE));
        facts.add(ScreenUI.createStatusBox(game.skin, "VENCIDAS", String.valueOf(won), won > 0 ? ScreenUI.SUCCESS : ScreenUI.MUTED_TEXT)).padRight(0f);
        content.add(facts).growX().height(78f).padTop(10f).padBottom(10f).row();

        Table body = new Table();
        if (disputed > 0) {
            Table own = new Table();
            own.top();
            for (OfferWindow.Decision decision : decisions)
                if (decision.getUserPlace() > 0) own.add(Motion.cascade(ownRow(decision, club))).growX().padBottom(8f).row();
            body.add(column("SUAS PROPOSTAS", own)).width(560f).growY().padRight(12f);
        }
        Table all = new Table();
        all.top();
        int index = 0;
        for (OfferWindow.Decision decision : decisions) all.add(Motion.cascade(leagueRow(decision, club, index++))).growX().height(58f).padBottom(3f).row();
        body.add(column("TODA A LIGA", all)).grow().minWidth(0f);
        content.add(body).width(WIDTH).height(HEIGHT - 250f);
        button(ScreenUI.createPrimaryButton(game.skin, "CONTINUAR"), true);
        key(Input.Keys.ENTER, true);
        key(Input.Keys.ESCAPE, true);
    }

    static void show(Stage stage, Main game, Club club, Runnable onClosed) {
        game.freeAgencyService.markSigningDaySeen();
        game.requestAutosave();
        SigningDayDialog dialog = new SigningDayDialog(game, club, onClosed);
        dialog.show(stage);
        for (com.badlogic.gdx.scenes.scene2d.ui.Cell<?> cell : dialog.getContentTable().getCells())
            if (cell.getActor() instanceof Table) scrollFocus(stage, (Table) cell.getActor());
    }

    private static void scrollFocus(Stage stage, Table table) {
        ScrollPane pane = table.findActor("signing-day-list");
        if (pane != null) stage.setScrollFocus(pane);
    }

    @Override protected void result(Object value) { if (onClosed != null) onClosed.run(); }

    private Table column(String title, Table list) {
        Table panel = ScreenUI.createSubtlePanel();
        panel.top().pad(12f, 14f, 12f, 14f);
        panel.add(ScreenUI.createSectionTitle(game.skin, title)).left().padBottom(8f).row();
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("signing-day-list");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Table ownRow(OfferWindow.Decision decision, Club club) {
        boolean won = decision.getClub() == club, open = decision.getClub() == null;
        Color color = won ? ScreenUI.SUCCESS : open ? ScreenUI.WARNING : ScreenUI.DANGER;
        Table row = new Table();
        row.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE_DEEP).lerp(color, .10f), new Color(StyleFactory.BORDER_SOFT).lerp(color, .5f)));
        row.pad(10f, 12f, 10f, 12f);
        row.add(new PlayerPortrait(decision.getPlayer(), decision.getClub())).size(84f).padRight(12f);
        Table copy = new Table();
        copy.add(text(decision.getPlayer().getName(), ScreenUI.TEXT_VALUE, Color.WHITE)).growX().minWidth(0f).row();
        copy.add(text(won ? "ESCOLHEU VOCÊ" : open ? "NÃO ASSINOU COM NINGUÉM" : "FOI PARA " + decision.getClub().getName().toUpperCase(java.util.Locale.ROOT),
            ScreenUI.TEXT_BODY, color)).growX().minWidth(0f).padTop(2f).row();
        copy.add(text("Sua proposta ficou em " + decision.getUserPlace() + "º de " + decision.getBids(), ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT)).growX().minWidth(0f).padTop(2f);
        if (!open) copy.row();
        if (!open) copy.add(text("Assinou por " + terms(decision), ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED)).growX().minWidth(0f).padTop(2f);
        row.add(copy).growX().minWidth(0f);
        if (!open) row.add(new ClubCrest(decision.getClub())).size(52f).padLeft(8f);
        return row;
    }

    private Table leagueRow(OfferWindow.Decision decision, Club club, int index) {
        Table row = ScreenUI.createRow(index);
        row.add(PlayerPortrait.beside(decision.getPlayer(), 40f, text(decision.getPlayer().getName(), ScreenUI.TEXT_BODY, Color.WHITE))).growX().minWidth(0f).padLeft(6f);
        row.add(ScreenUI.createBadge(game.skin, decision.getPlayer().getPosition(), StyleFactory.getPositionColor(decision.getPlayer().getPosition()))).width(54f).height(26f).padLeft(6f);
        row.add(text(String.valueOf(decision.getPlayer().getOverall()), ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW)).width(44f).padLeft(10f);
        if (decision.getClub() == null) row.add(text("continua no mercado", ScreenUI.TEXT_BODY, ScreenUI.MUTED_TEXT)).width(468f).padLeft(10f);
        else {
            row.add(new ClubCrest(decision.getClub())).size(40f).padLeft(10f).padRight(8f);
            row.add(text(decision.getClub().getName(), ScreenUI.TEXT_BODY, decision.getClub() == club ? ScreenUI.SUCCESS : StyleFactory.CREME_AGED)).width(182f).padRight(8f);
            row.add(text(terms(decision), ScreenUI.TEXT_BODY, Color.WHITE)).width(220f);
        }
        row.add(text(decision.getBids() + (decision.getBids() == 1 ? " proposta" : " propostas"), ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT)).width(100f).padRight(6f);
        return row;
    }

    private static String terms(OfferWindow.Decision decision) {
        return Money.format(decision.getAnnualSalary()) + "/ano, " + decision.getYears() + (decision.getYears() == 1 ? " ano" : " anos");
    }

    private Label text(String value, float scale, Color color) {
        Label label = ScreenUI.createBoldValue(game.skin, value, color, Align.left);
        label.setFontScale(scale);
        label.setEllipsis(true);
        return label;
    }
}
