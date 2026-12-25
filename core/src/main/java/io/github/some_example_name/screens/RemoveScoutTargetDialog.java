package io.github.some_example_name.screens;

import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.ScoutTarget;
import io.github.some_example_name.utils.GameDialog;

import java.util.Locale;

/** Confirma a retirada de um prospecto da lista de observação. */
public class RemoveScoutTargetDialog extends GameDialog {
    private final ScoutTarget target;
    private final DraftScoutManager scoutManager;
    private final Runnable onRemovedCallback;

    public RemoveScoutTargetDialog(Skin skin, ScoutTarget target, DraftScoutManager scoutManager, Runnable onRemovedCallback) {
        super("REMOVER OBSERVAÇÃO", skin);
        this.target = target;
        this.scoutManager = scoutManager;
        this.onRemovedCallback = onRemovedCallback;
        setModal(true);
        Player player = target.getPlayer();
        text(player.getName().toUpperCase(Locale.ROOT)
            + "\nPosição: " + player.getPrimaryPosition().name()
            + "\nConhecimento acumulado: " + String.format(Locale.forLanguageTag("pt-BR"), "%.1f%%", target.getKnowledgePercentage())
            + "\nA vaga de observação fica livre, mas o progresso será perdido. Um novo relatório pode começar do zero.");
        button("MANTER JOGADOR", false);
        button("REMOVER", true);
    }

    @Override
    protected void result(Object choice) {
        if (!Boolean.TRUE.equals(choice)) return;
        if (scoutManager != null) scoutManager.removeTarget(target);
        if (onRemovedCallback != null) onRemovedCallback.run();
    }
}
