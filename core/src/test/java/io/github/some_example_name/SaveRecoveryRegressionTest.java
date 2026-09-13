package io.github.some_example_name;

import io.github.some_example_name.model.League;
import io.github.some_example_name.utils.SaveGameService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Falhas de disco/corrupção são exercitadas apenas em diretório temporário próprio. */
public final class SaveRecoveryRegressionTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("wfl-save-regression-");
        String previousDirectory = System.getProperty("wfl.saveDirectory");
        System.setProperty("wfl.saveDirectory", directory.toString());
        try {
            Main game = new Main();
            game.initializeNewCareer();
            require(!game.hasActiveCareer(), "Preview became an active career");
            game.selectPlayerClub(game.league.getClubs().get(0));
            require(game.hasActiveCareer(), "Career not marked active");
            SaveGameService.save(game);
            String firstName = game.playerClub.getName();
            game.selectPlayerClub(game.league.getClubs().get(1));
            SaveGameService.save(game);
            String secondName = game.playerClub.getName();
            game.initializeNewCareer();
            require(game.league.getCurrentSeason() == 1969 && !game.hasActiveCareer(), "New career retained previous state");
            require(!SaveGameService.load(game), "Healthy save used backup");
            require(secondName.equals(game.playerClub.getName()), "Latest save was lost");
            require(game.league.getClubs().contains(game.playerClub), "Shared club reference lost");
            require(game.hasActiveCareer(), "Loaded career cannot be continued");

            Path primary = directory.resolve("career.wfl");
            Files.write(primary, new byte[]{0, 1, 2});
            require(SaveGameService.load(game), "Corrupt primary did not recover backup");
            require(firstName.equals(game.playerClub.getName()), "Wrong backup restored");
            require(Files.size(primary) == 3, "Corrupt file was silently overwritten while loading");
            SaveGameService.save(game);
            Files.write(primary, new byte[]{0});
            require(SaveGameService.load(game), "Saving after recovery destroyed the healthy backup");
            Files.write(directory.resolve("career.wfl.bak"), new byte[]{0});
            League before = game.league;
            try { SaveGameService.load(game); throw new AssertionError("Two corrupt files accepted"); }
            catch (IOException expected) { require(game.league == before, "Failed load mutated live career"); }
            System.out.println("Save recovery: atomic slot, backup, corrupt files, reference identity and fresh careers OK.");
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
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
