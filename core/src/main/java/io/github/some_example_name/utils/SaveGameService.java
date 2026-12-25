package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.some_example_name.Main;
import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.DevelopmentEngine;
import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFacilities;
import io.github.some_example_name.model.InboxMessage;
import io.github.some_example_name.model.LeagueEconomy;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.FreeAgencyService;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.LockerRoomService;
import io.github.some_example_name.model.ManagerCareer;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.simulation.PlayoffSimulator;
import io.github.some_example_name.simulation.SeasonSimulator;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Slots de carreira gravados fora da pasta do executável. */
public final class SaveGameService {
    public static final int SLOT_COUNT = 6;
    private static final int FORMAT_VERSION = 1;
    private static final String SAVE_PATH = "WorldFD69/saves/career.wfl";

    private SaveGameService() { }

    public static boolean hasSave() {
        for (int slot = 1; slot <= SLOT_COUNT; slot++) if (hasSave(slot)) return true;
        return false;
    }

    public static String getSaveLocation() {
        return getSaveLocation(1);
    }

    public static String getSaveLocation(int slot) {
        return saveFile(slot).file().getAbsolutePath();
    }

    public static boolean hasSave(int slot) {
        validateSlotUnchecked(slot);
        return anySlotFileExists(slot);
    }

    /** Exclui definitivamente o arquivo principal, o backup e resíduos temporários do slot. */
    public static boolean delete(Main game, int slot) throws IOException {
        validateSlot(slot);
        FileHandle primary = saveFile(slot);
        FileHandle backup = backupFile(slot);
        boolean existed = primary.exists() || backup.exists();
        deleteIfPresent(primary);
        deleteIfPresent(backup);
        deleteIfPresent(temporaryFile(slot));
        deleteIfPresent(backupTemporaryFile(slot));
        if (game != null && game.getCurrentSaveSlot() == slot) game.setCurrentSaveSlot(0);
        return existed;
    }

    private static void deleteIfPresent(FileHandle file) throws IOException {
        if (file.exists() && !file.delete()) {
            throw new IOException("Não foi possível excluir " + file.file().getName() + ".");
        }
    }

    public static List<SaveSlotInfo> listSlots() {
        List<SaveSlotInfo> result = new ArrayList<>();
        for (int slot = 1; slot <= SLOT_COUNT; slot++) {
            recoverNewestTemporary(slot);
            result.add(inspectSlot(slot));
        }
        return Collections.unmodifiableList(result);
    }

    /** Salvamento manual: mantém o slot atual ou usa o primeiro compartimento vazio. */
    public static void save(Main game) throws IOException {
        autosave(game);
    }

    /**
     * Salva no compartimento que pertence à carreira em memória. Uma carreira
     * inédita ainda sem slot recebe o primeiro vazio; nunca substitui um slot
     * ocupado por conta própria.
     * @return o slot efetivamente gravado
     */
    public static int autosave(Main game) throws IOException {
        int slot = game == null ? 0 : game.getCurrentSaveSlot();
        if (slot == 0) slot = firstEmptySlot();
        if (slot == 0) throw new IOException("Todos os slots estão ocupados. Escolha Salvar jogo e substitua um deles.");
        save(game, slot);
        return slot;
    }

    /** Grava primeiro em um arquivo temporário para não corromper o save anterior. */
    public static void save(Main game, int slot) throws IOException {
        validateSlot(slot);
        validateGame(game);
        FileHandle target = saveFile(slot);
        target.parent().mkdirs();
        FileHandle temporary = new FileHandle(target.file().getAbsolutePath() + ".tmp");
        SaveData data = SaveData.capture(game);

        try (FileOutputStream file = new FileOutputStream(temporary.file());
             ObjectOutputStream output = new ObjectOutputStream(
                 new BufferedOutputStream(file))) {
            output.writeObject(data);
            output.flush();
            file.getFD().sync();
        } catch (IOException failure) {
            temporary.delete();
            throw failure;
        }

        // Só substitui o backup quando o slot anterior ainda é legível.
        if (target.exists()) {
            boolean validPrevious;
            try { read(target); validPrevious = true; }
            catch (IOException invalidPrevious) { validPrevious = false; }
            if (validPrevious) {
                FileHandle backupTemporary = backupTemporaryFile(slot);
                Files.copy(target.file().toPath(), backupTemporary.file().toPath(), StandardCopyOption.REPLACE_EXISTING);
                replace(backupTemporary, backupFile(slot));
            }
        }
        replace(temporary, target);
        game.setCurrentSaveSlot(slot);
    }

    private static void replace(FileHandle temporary, FileHandle target) throws IOException {
        try {
            Files.move(
                temporary.file().toPath(),
                target.file().toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            );
        } catch (IOException atomicFailure) {
            try {
                Files.move(
                    temporary.file().toPath(),
                    target.file().toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                );
            } catch (IOException moveFailure) {
                try {
                    Files.copy(
                        temporary.file().toPath(),
                        target.file().toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    );
                    Files.delete(temporary.file().toPath());
                } catch (IOException copyFailure) {
                    copyFailure.addSuppressed(atomicFailure);
                    copyFailure.addSuppressed(moveFailure);
                    throw copyFailure;
                }
            }
        }
    }

    /** Retorna true quando foi necessário recuperar a cópia de segurança. */
    public static boolean load(Main game) throws IOException {
        int slot = game == null ? 0 : game.getCurrentSaveSlot();
        if (slot == 0 || !hasSave(slot)) slot = firstLoadableSlot();
        if (slot == 0) throw new IOException("Nenhuma partida salva válida foi encontrada.");
        return load(game, slot);
    }

    public static boolean load(Main game, int slot) throws IOException {
        validateSlot(slot);
        if (!hasSave(slot)) throw new IOException("O slot " + slot + " está vazio.");
        SaveCandidate candidate = latestValidCandidate(slot);
        if (candidate == null) {
            throw new IOException("Não foi possível ler a carreira nem suas cópias de recuperação. Os arquivos foram preservados.");
        }
        candidate.data.restore(game);
        game.setCurrentSaveSlot(slot);
        game.markCareerLoaded();
        ScrollPositionMemory.clear();
        if (candidate.source == SaveSource.PRIMARY_TEMPORARY) promoteRecoveredTemporary(slot);
        return candidate.source == SaveSource.BACKUP || candidate.source == SaveSource.BACKUP_TEMPORARY;
    }

    private static SaveData read(FileHandle source) throws IOException {
        if (!source.exists() || source.length() == 0 || source.length() > 128L * 1024 * 1024) {
            throw new IOException("O arquivo de carreira está ausente ou tem tamanho inválido.");
        }
        SaveData data;
        // O construtor de ObjectInputStream também pode falhar ao ler o
        // cabeçalho. Registre o arquivo antes dele para não bloquear o slot.
        try (FileInputStream file = new FileInputStream(source.file());
             BufferedInputStream buffer = new BufferedInputStream(file);
             ObjectInputStream input = new ObjectInputStream(buffer)) {
            Object stored = input.readObject();
            if (!(stored instanceof SaveData)) throw new IOException("O arquivo não é um save válido da WFL.");
            data = (SaveData) stored;
        } catch (ClassNotFoundException failure) {
            throw new IOException("O save usa dados incompatíveis com esta versão do jogo.", failure);
        }

        if (data.version != FORMAT_VERSION) {
            throw new IOException("O save pertence a uma versão incompatível do jogo.");
        }
        data.validate();
        return data;
    }

    private static void validateGame(Main game) throws IOException {
        if (game == null || game.league == null || game.playerClub == null) {
            throw new IOException("Inicie ou carregue uma carreira antes de salvar.");
        }
    }

    private static int firstEmptySlot() {
        for (int slot = 1; slot <= SLOT_COUNT; slot++) if (!hasSave(slot)) return slot;
        return 0;
    }

    private static int firstLoadableSlot() {
        for (SaveSlotInfo info : listSlots()) if (info.isLoadable()) return info.getSlot();
        return 0;
    }

    private static SaveSlotInfo inspectSlot(int slot) {
        if (!anySlotFileExists(slot)) return SaveSlotInfo.empty(slot);
        SaveCandidate candidate = latestValidCandidate(slot);
        if (candidate == null) return SaveSlotInfo.corrupt(slot);
        boolean backup = candidate.source == SaveSource.BACKUP || candidate.source == SaveSource.BACKUP_TEMPORARY;
        boolean temporary = candidate.source == SaveSource.PRIMARY_TEMPORARY;
        return SaveSlotInfo.valid(slot, candidate.data, backup, temporary);
    }

    /**
     * Uma interrupção do processo pode ocorrer depois de o arquivo temporário
     * ser sincronizado e antes da troca de nomes. Nesse caso ele é uma cópia
     * completa, frequentemente mais recente que o principal ou o backup.
     */
    private static SaveCandidate latestValidCandidate(int slot) {
        SaveCandidate latest = null;
        latest = newer(latest, readCandidate(saveFile(slot), SaveSource.PRIMARY));
        latest = newer(latest, readCandidate(temporaryFile(slot), SaveSource.PRIMARY_TEMPORARY));
        latest = newer(latest, readCandidate(backupFile(slot), SaveSource.BACKUP));
        latest = newer(latest, readCandidate(backupTemporaryFile(slot), SaveSource.BACKUP_TEMPORARY));
        return latest;
    }

    private static SaveCandidate readCandidate(FileHandle file, SaveSource source) {
        try { return new SaveCandidate(read(file), source); }
        catch (IOException ignored) { return null; }
    }

    private static SaveCandidate newer(SaveCandidate current, SaveCandidate candidate) {
        if (candidate == null) return current;
        return current == null || candidate.data.savedAt > current.data.savedAt ? candidate : current;
    }

    private static boolean anySlotFileExists(int slot) {
        return saveFile(slot).exists() || temporaryFile(slot).exists()
            || backupFile(slot).exists() || backupTemporaryFile(slot).exists();
    }

    private static void promoteRecoveredTemporary(int slot) {
        FileHandle temporary = temporaryFile(slot);
        if (!temporary.exists()) return;
        try {
            FileHandle primary = saveFile(slot);
            if (primary.exists() && readCandidate(primary, SaveSource.PRIMARY) != null) {
                FileHandle backupTemporary = backupTemporaryFile(slot);
                Files.copy(primary.file().toPath(), backupTemporary.file().toPath(), StandardCopyOption.REPLACE_EXISTING);
                replace(backupTemporary, backupFile(slot));
            }
            replace(temporary, primary);
        } catch (IOException ignored) {
            // A carreira já foi lida com segurança. Mantém o temporário para a
            // próxima abertura se o sistema operacional bloquear a promoção.
        }
    }

    /** Repara o slot assim que o seletor é aberto, não apenas após carregar. */
    private static void recoverNewestTemporary(int slot) {
        SaveCandidate candidate = latestValidCandidate(slot);
        if (candidate != null && candidate.source == SaveSource.PRIMARY_TEMPORARY) {
            promoteRecoveredTemporary(slot);
        }
    }

    private static void validateSlot(int slot) throws IOException {
        if (slot < 1 || slot > SLOT_COUNT) throw new IOException("Slot de carreira inválido.");
    }

    private static void validateSlotUnchecked(int slot) {
        if (slot < 1 || slot > SLOT_COUNT) throw new IllegalArgumentException("Slot de carreira inválido: " + slot);
    }

    private static FileHandle saveFile(int slot) {
        // Diretório isolado para testes de recuperação, sem tocar nas carreiras reais.
        String override = System.getProperty("wfl.saveDirectory");
        String filename = slot == 1 ? "career.wfl" : "career-" + slot + ".wfl";
        if (override != null && !override.trim().isEmpty()) return new FileHandle(new java.io.File(override, filename));
        if (slot == 1) return Gdx.files.external(SAVE_PATH);
        return Gdx.files.external("WorldFD69/saves/" + filename);
    }

    /**
     * saveFile pode ser um FileHandle externo do LibGDX, cujo path() é
     * relativo. Os arquivos auxiliares precisam usar o caminho nativo
     * absoluto; caso contrário Windows tenta criá-los na pasta do executável.
     */
    private static FileHandle backupFile(int slot) { return sibling(saveFile(slot), ".bak"); }
    private static FileHandle temporaryFile(int slot) { return sibling(saveFile(slot), ".tmp"); }
    private static FileHandle backupTemporaryFile(int slot) { return sibling(backupFile(slot), ".tmp"); }

    private static FileHandle sibling(FileHandle file, String suffix) {
        return new FileHandle(file.file().getAbsolutePath() + suffix);
    }

    private enum SaveSource { PRIMARY, PRIMARY_TEMPORARY, BACKUP, BACKUP_TEMPORARY }

    private static final class SaveCandidate {
        final SaveData data;
        final SaveSource source;
        SaveCandidate(SaveData data, SaveSource source) { this.data = data; this.source = source; }
    }

    public static final class SaveSlotInfo {
        private final int slot;
        private final boolean occupied;
        private final boolean loadable;
        private final boolean recoveredFromBackup;
        private final boolean recoveredFromTemporary;
        private final String clubName;
        private final int season;
        private final long savedAt;

        private SaveSlotInfo(int slot, boolean occupied, boolean loadable, boolean recoveredFromBackup,
                             boolean recoveredFromTemporary,
                             String clubName, int season, long savedAt) {
            this.slot = slot; this.occupied = occupied; this.loadable = loadable;
            this.recoveredFromBackup = recoveredFromBackup;
            this.recoveredFromTemporary = recoveredFromTemporary; this.clubName = clubName;
            this.season = season; this.savedAt = savedAt;
        }
        static SaveSlotInfo empty(int slot) { return new SaveSlotInfo(slot, false, false, false, false, null, 0, 0); }
        static SaveSlotInfo corrupt(int slot) { return new SaveSlotInfo(slot, true, false, false, false, null, 0, 0); }
        static SaveSlotInfo valid(int slot, SaveData data, boolean backup, boolean temporary) {
            return new SaveSlotInfo(slot, true, true, backup, temporary, data.playerClub.getName(),
                data.league.getCurrentSeason(), data.savedAt);
        }
        public int getSlot() { return slot; }
        public boolean isOccupied() { return occupied; }
        public boolean isLoadable() { return loadable; }
        public boolean isRecoveredFromBackup() { return recoveredFromBackup; }
        public boolean isRecoveredFromTemporary() { return recoveredFromTemporary; }
        public String getClubName() { return clubName; }
        public int getSeason() { return season; }
        public long getSavedAt() { return savedAt; }
    }

    /** Contêiner preserva referências compartilhadas entre clubes, atletas e partidas. */
    private static final class SaveData implements Serializable {
        private static final long serialVersionUID = 1L;

        int version = FORMAT_VERSION;
        long savedAt = System.currentTimeMillis();
        GameDatabase database;
        League league;
        FreeAgencyService freeAgencyService;
        Club playerClub;
        ManagerCareer managerCareer;
        List<Player> draftClass;
        int draftClassYear;
        DraftScoutManager draftScoutManager;
        List<MatchEvent> pendingSquadAlerts;

        static SaveData capture(Main game) {
            SaveData data = new SaveData();
            data.database = game.database;
            data.league = game.league;
            data.freeAgencyService = game.freeAgencyService;
            data.playerClub = game.playerClub;
            data.managerCareer = game.managerCareer;
            data.draftClass = game.draftClass == null ? null : new ArrayList<>(game.draftClass);
            data.draftClassYear = game.draftClassYear;
            data.draftScoutManager = game.draftScoutManager;
            data.pendingSquadAlerts = game.snapshotPendingSquadAlerts();
            return data;
        }

        void validate() throws IOException {
            if (database == null || league == null || playerClub == null || managerCareer == null) {
                throw new IOException("O save está incompleto ou corrompido.");
            }
            if (!league.getClubs().contains(playerClub) || league.getSchedule() == null) {
                throw new IOException("Os vínculos da carreira salva estão inconsistentes.");
            }
        }

        void restore(Main game) throws IOException {
            validate();
            game.database = database;
            game.league = league;
            LeagueEconomy.activate(league);
            if (ClubFacilities.initializeMissing(league)) {
                league.postInboxMessage(new InboxMessage("facilities:intro", league.getCurrentDate(), "CLUBE",
                    "O clube agora administra as próprias estruturas",
                    "Centro de treinamento, departamento médico e central de prospecção têm nível, custo e obras próprios. "
                        + "O nível inicial seguiu a história e o caixa do clube.", "STAFF", null));
            }
            LockerRoomService.restoreTenure(league);
            league.capContractLengths();
            game.playerClub = playerClub;
            game.managerCareer = managerCareer;
            game.freeAgencyService = freeAgencyService != null
                ? freeAgencyService
                : new FreeAgencyService(league);
            game.draftClass = draftClass;
            game.draftClassYear = draftClassYear;
            game.draftScoutManager = draftScoutManager != null
                ? draftScoutManager
                : new DraftScoutManager(3);
            game.restorePendingSquadAlerts(pendingSquadAlerts);

            game.matchEngine = new MatchEngine(league);
            game.developmentEngine = new DevelopmentEngine();
            game.seasonSimulator = new SeasonSimulator();
            game.playoffSimulator = new PlayoffSimulator(game.matchEngine, league);
        }
    }
}
