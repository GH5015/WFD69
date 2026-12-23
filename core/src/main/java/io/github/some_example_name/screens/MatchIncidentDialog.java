package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/**
 * Informa lesões e expulsões. Para o clube do usuário, oferece uma entrada
 * direta para a tela de táticas.
 */
final class MatchIncidentDialog extends Dialog {
    private final boolean needsTactics;
    private final Runnable onTactics;
    private final Runnable onContinue;

    MatchIncidentDialog(Skin skin, Match match, MatchEvent event, boolean needsTactics,
                        Runnable onTactics, Runnable onContinue) {
        super("", skin);
        this.needsTactics = needsTactics;
        this.onTactics = onTactics;
        this.onContinue = onContinue;
        setName("match-incident-dialog");
        setModal(true);
        setMovable(false);
        setResizable(false);

        boolean injury = isInjury(event);
        Color accent = injury ? ScreenUI.WARNING : ScreenUI.DANGER;
        Club club = event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        String injured = injury && event.getInjuredPlayer() != null
            ? event.getInjuredPlayer().getName().toUpperCase() : "JOGADOR";

        Table content = getContentTable();
        content.clear();
        content.background(StyleFactory.createMetallicBoard(720, 360, Color.valueOf("151A17")));
        content.pad(20f, 30f, 16f, 30f);
        line(content, injury ? injured + " CAI NO GRAMADO" : "CARTÃO VERMELHO!",
            "font-title", injury ? 0.72f : 0.96f, accent, 640f, 5f);
        line(content, (injury ? "" : "MINUTO ") + event.minute + "'",
            "font-bold", 0.47f, StyleFactory.SOFT_YELLOW, 640f, 9f);
        line(content, club != null ? club.getName().toUpperCase() : "PARTIDA",
            "font-bold", 0.52f, StyleFactory.CREME_AGED, 640f, 12f);
        line(content, injury ? "Não parece conseguir continuar."
                : event.description != null ? event.description : "Ocorrência grave durante a partida.",
            "default", 0.55f, Color.WHITE, 610f, injury ? 8f : needsTactics ? 13f : 6f).setWrap(true);
        if (injury) {
            line(content, "CONDIÇÃO", "font-bold", 0.48f, ScreenUI.MUTED_TEXT, 610f, 3f);
            line(content, event.getSuspectedInjury(), "font-bold", 0.58f, accent, 610f, needsTactics ? 10f : 4f);
        }
        if (needsTactics) {
            line(content, injury ? "A equipe médica recomenda avaliar uma substituição."
                    : "Seu time pode precisar de uma alteração na escalação.",
                "default", 0.48f, ScreenUI.MUTED_TEXT, 610f, 4f);
        }

        TextButton resume = ScreenUI.createInteractiveButton("CONTINUAR", skin);
        resume.getLabel().setFontScale(0.56f);
        if (needsTactics && injury) button(tacticsButton("SUBSTITUIR"), true);
        button(resume, false);
        if (needsTactics && !injury) button(tacticsButton("AJUSTAR TÁTICAS"), true);
        key(Input.Keys.ENTER, needsTactics);
    }

    static boolean isInjury(MatchEvent event) {
        return event != null && "LESIONADO".equals(event.type);
    }

    static boolean isRedCard(MatchEvent event) {
        if (event == null || !"CARTAO".equals(event.type) || event.description == null) return false;
        String description = event.description.toUpperCase();
        return description.contains("VERMELHO") || description.contains("EXPULSO");
    }

    @Override
    protected void result(Object object) {
        if (Boolean.TRUE.equals(object) && needsTactics) onTactics.run();
        else onContinue.run();
    }

    private TextButton tacticsButton(String text) {
        TextButton button = ScreenUI.createPrimaryButton(getSkin(), text);
        button.getLabel().setFontScale(0.55f);
        return button;
    }

    private Label line(Table content, String text, String style, float scale, Color color, float width, float padBottom) {
        Label label = new Label(text, getSkin(), style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(Align.center);
        content.add(label).width(width).center().padBottom(padBottom).row();
        return label;
    }
}
