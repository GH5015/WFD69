package io.github.some_example_name.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.utils.ScreenUI;

/**
 * Informa lesões e expulsões. Para o clube do usuário, oferece uma entrada
 * direta para a tela de táticas.
 */
final class MatchIncidentDialog extends GameDialog {
    private final boolean needsTactics;
    private final Runnable onTactics;
    private final Runnable onContinue;

    MatchIncidentDialog(Skin skin, Match match, MatchEvent event, boolean needsTactics,
                        Runnable onTactics, Runnable onContinue) {
        super(isInjury(event) ? "JOGADOR CAI NO GRAMADO" : "CARTÃO VERMELHO!", skin);
        this.needsTactics = needsTactics;
        this.onTactics = onTactics;
        this.onContinue = onContinue;
        setName("match-incident-dialog");
        setModal(true);
        setMovable(false);
        setResizable(false);

        boolean injury = isInjury(event);
        if (injury) setTone(Tone.WARNING);
        Club club = event.isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        String injured = event.getInjuredPlayer() != null ? event.getInjuredPlayer().getName().toUpperCase() : "JOGADOR";
        text((injury ? injured : event.description != null ? event.description : "Ocorrência grave durante a partida.")
            + "\nMinuto: " + event.minute + "'"
            + (club == null ? "" : "\nClube: " + club.getName())
            + (injury ? "\nSuspeita: " + event.getSuspectedInjury() : "")
            + (!needsTactics ? injury ? "\nNão parece conseguir continuar." : ""
                : injury ? "\nA equipe médica recomenda avaliar uma substituição."
                : "\nSeu time pode precisar de uma alteração na escalação."));

        TextButton resume = ScreenUI.createSecondaryButton(skin, "CONTINUAR");
        resume.getLabel().setFontScale(ScreenUI.TEXT_BODY);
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
        button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        return button;
    }
}
