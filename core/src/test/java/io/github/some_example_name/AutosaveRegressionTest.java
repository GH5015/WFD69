package io.github.some_example_name;

import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.SaveGameService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Salvamento automático fora das partidas e regra de saída, sem abrir janela. */
public final class AutosaveRegressionTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("wfl-autosave-");
        String previousDirectory = System.getProperty("wfl.saveDirectory");
        System.setProperty("wfl.saveDirectory", directory.toString());
        try {
            Main game = new Main();
            require(game.requestExit(), "Sem carreira, a janela deveria fechar direto");
            game.initializeNewCareer();
            game.requestAutosave();
            game.flushAutosave();
            require(!SaveGameService.hasSave(), "Autosave gravou uma carreira sem clube");

            game.selectPlayerClub(game.league.getClubs().get(0));
            game.flushAutosave();
            require(!SaveGameService.hasSave(), "Autosave gravou sem nenhum pedido");

            // Escolha do Draft: antes só ia para o disco depois da próxima partida.
            Player rookie = game.draftClass.get(0);
            DraftPick pick = game.playerClub.getDraftPicks().get(0);
            game.league.recordDraftSelection(pick, rookie);
            game.requestAutosave();
            require(!SaveGameService.hasSave(), "Autosave não esperou o fim do quadro");
            game.flushAutosave();
            int slot = game.getCurrentSaveSlot();
            require(slot > 0 && SaveGameService.hasSave(slot), "Pedido de autosave não foi gravado");

            game.initializeNewCareer();
            SaveGameService.load(game, slot);
            require(game.league.getDraftSelections().size() == 1
                    && game.league.getDraftSelections().get(0).getPlayer().getId().equals(rookie.getId()),
                "Escolha do Draft se perdeu");

            // Todos os slots cheios: a falha não pode derrubar o jogo nem sobrescrever nada.
            for (int index = 1; index <= SaveGameService.SLOT_COUNT; index++) SaveGameService.save(game, index);
            game.initializeNewCareer();
            game.setCurrentSaveSlot(0);
            game.selectPlayerClub(game.league.getClubs().get(1));
            game.requestAutosave();
            game.flushAutosave();
            require(game.getCurrentSaveSlot() == 0, "Autosave tomou um slot ocupado");
            System.out.println("Autosave: requests, draft persistence, full slots and exit rule OK.");
        } finally {
            if (previousDirectory == null) System.clearProperty("wfl.saveDirectory");
            else System.setProperty("wfl.saveDirectory", previousDirectory);
            try (Stream<Path> files = Files.walk(directory)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
