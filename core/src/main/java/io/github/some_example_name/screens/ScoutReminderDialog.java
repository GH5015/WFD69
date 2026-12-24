package io.github.some_example_name.screens;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.ScreenUI;

import java.util.List;

/** Lembra de deixar alguém em observação antes de o calendário andar. */
public final class ScoutReminderDialog {
    private ScoutReminderDialog() { }

    /** Segue direto se há prospecto em observação; senão pergunta antes. */
    public static void guard(final Main game, final Club club, Stage stage, final Runnable proceed) {
        final DraftScoutManager scouts = game.draftScoutManager;
        if (stage == null || scouts == null || !scouts.isReminderDue(game.league, game.draftClass)) {
            proceed.run();
            return;
        }
        final List<io.github.some_example_name.model.Player> ranking = DraftScoutingScreen.ranking(game.draftClass);
        final int free = scouts.getFreeSlots();
        GameDialog dialog = new GameDialog("NINGUÉM EM OBSERVAÇÃO", game.skin) {
            @Override protected void result(Object choice) {
                if ("choose".equals(choice)) {
                    game.setScreen(new DraftScoutingScreen(game, club, scouts));
                    return;
                }
                if ("fill".equals(choice)) {
                    scouts.fillFreeSlots(ranking);
                    game.requestAutosave();
                } else {
                    scouts.silenceReminder(game.league.getCurrentDate());
                }
                proceed.run();
            }
        };
        dialog.setName("scout-reminder-dialog");
        dialog.text("Sua equipe de prospecção está parada. Cada dia sem observar é um dia a menos para conhecer a classe de "
            + game.draftClassYear + " antes do Draft.\n\n"
            + (free == 1 ? "Há 1 observação livre." : "Há " + free + " observações livres."));
        dialog.getButtonTable().defaults().height(52f).pad(4f);
        TextButton choose = ScreenUI.createPrimaryButton(game.skin, "ESCOLHER PROSPECTOS");
        choose.setName("scout-reminder-choose");
        TextButton fill = ScreenUI.createSecondaryButton(game.skin, "OBSERVAR OS MAIS COTADOS");
        fill.setName("scout-reminder-fill");
        TextButton skip = ScreenUI.createSecondaryButton(game.skin, "CONTINUAR ASSIM");
        skip.setName("scout-reminder-skip");
        dialog.button(choose, "choose");
        dialog.button(fill, "fill");
        dialog.button(skip, "skip");
        dialog.show(stage);
    }
}
