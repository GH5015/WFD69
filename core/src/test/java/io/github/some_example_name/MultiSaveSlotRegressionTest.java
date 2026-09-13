package io.github.some_example_name;

import io.github.some_example_name.utils.SaveGameService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Garante isolamento, associação e compatibilidade dos compartimentos de carreira. */
public final class MultiSaveSlotRegressionTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("wfl-multi-save-");
        String previousDirectory = System.getProperty("wfl.saveDirectory");
        System.setProperty("wfl.saveDirectory", directory.toString());
        try {
            Main game = new Main();
            game.initializeNewCareer();
            String firstClub = game.league.getClubs().get(0).getName();
            String secondClub = game.league.getClubs().get(1).getName();
            String thirdClub = game.league.getClubs().get(2).getName();

            game.selectPlayerClub(game.league.getClubs().get(0));
            SaveGameService.save(game, 1);
            game.selectPlayerClub(game.league.getClubs().get(1));
            SaveGameService.save(game, 2);
            require(Files.exists(directory.resolve("career.wfl")), "Legacy Slot 1 filename changed");
            require(Files.exists(directory.resolve("career-2.wfl")), "Slot 2 was not isolated");

            List<SaveGameService.SaveSlotInfo> slots = SaveGameService.listSlots();
            require(slots.size() == SaveGameService.SLOT_COUNT, "Wrong number of slots");
            require(firstClub.equals(slots.get(0).getClubName()), "Slot 1 metadata mismatch");
            require(secondClub.equals(slots.get(1).getClubName()), "Slot 2 metadata mismatch");
            require(!slots.get(2).isOccupied(), "Empty slot reported as occupied");

            game.initializeNewCareer();
            require(!SaveGameService.load(game, 2), "Healthy Slot 2 used backup");
            require(secondClub.equals(game.playerClub.getName()) && game.getCurrentSaveSlot() == 2,
                "Loaded career was not associated with Slot 2");
            game.selectPlayerClub(game.league.getClubs().get(2));
            require(SaveGameService.autosave(game) == 2, "Autosave did not target the active career slot");
            game.initializeNewCareer();
            SaveGameService.load(game, 1);
            require(firstClub.equals(game.playerClub.getName()), "Autosave leaked into another slot");
            SaveGameService.load(game, 2);
            require(thirdClub.equals(game.playerClub.getName()), "Autosave did not reuse loaded slot");

            for (int slot = 3; slot <= SaveGameService.SLOT_COUNT; slot++) SaveGameService.save(game, slot);
            game.initializeNewCareer();
            game.selectPlayerClub(game.league.getClubs().get(0));
            try {
                SaveGameService.save(game);
                throw new AssertionError("Full slot set was overwritten without a choice");
            } catch (IOException expected) {
                require(game.getCurrentSaveSlot() == 0, "Failed automatic save associated an invalid slot");
            }

            SaveGameService.load(game, 1);
            game.selectPlayerClub(game.league.getClubs().get(1));
            SaveGameService.save(game, 1);
            require(secondClub.equals(SaveGameService.listSlots().get(0).getClubName()),
                "Occupied Slot 1 was not replaced by the selected career");
            require(Files.exists(directory.resolve("career.wfl.bak")),
                "Replacement did not preserve the previous valid save as backup");
            require(SaveGameService.delete(game, 1), "Occupied slot was not reported as deleted");
            require(!SaveGameService.hasSave(1) && !Files.exists(directory.resolve("career.wfl"))
                    && !Files.exists(directory.resolve("career.wfl.bak")),
                "Delete left the primary save or its backup behind");
            require(game.getCurrentSaveSlot() == 0, "Deleting the active save kept a stale slot association");
            require(!SaveGameService.delete(game, 1), "Deleting an empty slot should be idempotent");

            // Uma gravação concluída que ficou no temporário deve prevalecer
            // sobre o principal antigo, em vez de expor o backup defasado.
            game.initializeNewCareer();
            game.selectPlayerClub(game.league.getClubs().get(0));
            SaveGameService.save(game, 1);
            game.selectPlayerClub(game.league.getClubs().get(1));
            SaveGameService.save(game, 2);
            Files.copy(directory.resolve("career-2.wfl"), directory.resolve("career.wfl.tmp"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            SaveGameService.SaveSlotInfo recoveredRecent = SaveGameService.listSlots().get(0);
            require(secondClub.equals(recoveredRecent.getClubName()),
                "Newest complete temporary save was hidden by an older primary");
            require(!Files.exists(directory.resolve("career.wfl.tmp")),
                "Opening the slot selector did not repair the newest complete temporary save");
            require(!SaveGameService.load(game, 1), "Temporary recovery was incorrectly reported as backup recovery");
            require(secondClub.equals(game.playerClub.getName()), "Newest complete save was not loaded");

            System.out.println("Multiple saves: isolation, autosave, replacement, newest recovery and deletion OK.");
        } finally {
            if (previousDirectory == null) System.clearProperty("wfl.saveDirectory");
            else System.setProperty("wfl.saveDirectory", previousDirectory);
            try (Stream<Path> paths = Files.walk(directory)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException failure) { throw new RuntimeException(failure); }
                });
            }
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
