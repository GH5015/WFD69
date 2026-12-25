package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.utils.SaveGameService;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Seletor comum dos compartimentos de carreira para menu, drawer e saída. */
public final class SaveSlotDialog {
    private static final SimpleDateFormat DATE_FORMAT =
        new SimpleDateFormat("dd/MM/yyyy  HH:mm", new Locale("pt", "BR"));

    private SaveSlotDialog() { }

    public interface LoadHandler { void loaded(boolean recoveredFromBackup); }
    public interface SaveHandler { void saved(int slot); }

    public static void showLoad(Main game, Stage stage, LoadHandler handler) {
        Dialog dialog = createDialog(game, "CARREGAR CARREIRA", "Escolha a carreira que deseja continuar.");
        addSlots(game, stage, dialog, false, handler, null);
        dialog.button("FECHAR");
        dialog.key(Input.Keys.ESCAPE, null);
        dialog.show(stage);
    }

    public static void showSave(Main game, Stage stage, SaveHandler handler) {
        Dialog dialog = createDialog(game, "SALVAR CARREIRA", "Escolha um compartimento. O autosave continuará usando este slot.");
        addSlots(game, stage, dialog, true, null, handler);
        dialog.button("CANCELAR");
        dialog.key(Input.Keys.ESCAPE, null);
        dialog.show(stage);
    }

    private static Dialog createDialog(Main game, String title, String description) {
        Dialog dialog = new GameDialog(title, game.skin);
        dialog.setName("save-slot-dialog");
        dialog.setModal(true);
        dialog.setMovable(false);
        Label help = new Label(description, game.skin);
        help.setFontScale(ScreenUI.TEXT_VALUE);
        help.setColor(StyleFactory.CREME_AGED);
        help.setWrap(true);
        dialog.getContentTable().add(help).width(610f).left().pad(10f, 12f, 12f, 12f).row();
        return dialog;
    }

    private static void addSlots(Main game, Stage stage, Dialog dialog, boolean saving,
                                 LoadHandler loadHandler, SaveHandler saveHandler) {
        List<SaveGameService.SaveSlotInfo> slots = SaveGameService.listSlots();
        for (final SaveGameService.SaveSlotInfo info : slots) {
            Table slotRow = new Table();
            TextButton button = ScreenUI.createInteractiveButton(slotText(game, info), game.skin);
            button.setName((saving ? "save-slot-" : "load-slot-") + info.getSlot());
            button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
            button.getLabel().setAlignment(Align.left);
            button.getLabelCell().padLeft(14f);
            button.getLabel().setWrap(false);
            button.getLabel().setEllipsis(true);
            if (!saving && !info.isLoadable()) {
                button.setDisabled(true);
                button.getLabel().setColor(Color.GRAY);
            }
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    if (button.isDisabled()) return;
                    if (saving) {
                        if (info.isOccupied()) confirmOverwrite(game, stage, dialog, info, saveHandler);
                        else saveToSlot(game, stage, dialog, info.getSlot(), saveHandler);
                    } else {
                        loadFromSlot(game, stage, dialog, info.getSlot(), loadHandler);
                    }
                }
            });
            slotRow.add(button).width(info.isOccupied() ? 492f : 610f).height(58f);
            if (info.isOccupied()) {
                TextButton delete = ScreenUI.createSecondaryButton(game.skin, "EXCLUIR");
                delete.setName("delete-save-slot-" + info.getSlot());
                delete.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
                delete.addListener(new ClickListener() {
                    @Override public void clicked(InputEvent event, float x, float y) {
                        confirmDelete(game, stage, dialog, info, saving, loadHandler, saveHandler);
                    }
                });
                slotRow.add(delete).width(110f).height(58f).padLeft(8f);
            }
            dialog.getContentTable().add(slotRow).width(610f).height(58f).pad(0f, 12f, 7f, 12f).row();
        }
    }

    private static String slotText(Main game, SaveGameService.SaveSlotInfo info) {
        String active = game.getCurrentSaveSlot() == info.getSlot() ? "  •  SLOT ATUAL" : "";
        if (!info.isOccupied()) return "SLOT " + info.getSlot() + active + "\nVAZIO";
        if (!info.isLoadable()) return "SLOT " + info.getSlot() + active + "\nARQUIVO CORROMPIDO — pode ser substituído";
        String backup = info.isRecoveredFromBackup() ? "  •  BACKUP RECUPERADO" : "";
        if (info.isRecoveredFromTemporary()) backup = "  •  SAVE RECENTE RECUPERADO";
        return "SLOT " + info.getSlot() + active + "  •  " + info.getClubName().toUpperCase(Locale.ROOT)
            + "\nTEMPORADA " + info.getSeason() + "  •  " + DATE_FORMAT.format(new Date(info.getSavedAt())) + backup;
    }

    private static void confirmOverwrite(Main game, Stage stage, Dialog chooser,
                                         SaveGameService.SaveSlotInfo info, SaveHandler handler) {
        Dialog confirm = new GameDialog("SUBSTITUIR SLOT " + info.getSlot(), game.skin);
        confirm.setName("overwrite-save-dialog");
        confirm.setModal(true);
        confirm.setMovable(false);
        String career = info.isLoadable() ? info.getClubName() + " — temporada " + info.getSeason() : "arquivo corrompido";
        String protection = info.isLoadable() && !info.isRecoveredFromBackup()
            ? "A versão atual será mantida como backup antes da substituição."
            : "Se houver uma cópia de segurança válida, ela será preservada.";
        confirm.text("Conteúdo atual: " + career + "\n" + protection);
        TextButton cancel = ScreenUI.createSecondaryButton(game.skin, "CANCELAR");
        cancel.setName("overwrite-cancel");
        cancel.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { confirm.hide(); }
        });
        TextButton overwrite = ScreenUI.createPrimaryButton(game.skin, "SUBSTITUIR");
        overwrite.setName("overwrite-confirm-slot-" + info.getSlot());
        overwrite.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                confirm.hide();
                Gdx.app.postRunnable(() -> saveToSlot(game, stage, chooser, info.getSlot(), handler));
            }
        });
        confirm.getButtonTable().add(cancel).width(180f).height(50f).pad(8f);
        confirm.getButtonTable().add(overwrite).width(210f).height(50f).pad(8f);
        confirm.key(Input.Keys.ESCAPE, false);
        confirm.show(stage);
    }

    private static void confirmDelete(Main game, Stage stage, Dialog chooser,
                                      SaveGameService.SaveSlotInfo info, boolean saving,
                                      LoadHandler loadHandler, SaveHandler saveHandler) {
        Dialog confirm = new GameDialog("EXCLUIR SLOT " + info.getSlot(), game.skin);
        confirm.setName("delete-save-dialog");
        confirm.setModal(true);
        confirm.setMovable(false);
        String career = info.isLoadable()
            ? info.getClubName() + " — temporada " + info.getSeason()
            : "arquivo corrompido";
        String active = game.getCurrentSaveSlot() == info.getSlot()
            ? "\nEsta é a carreira atualmente aberta; a sessão continuará em memória, mas ficará sem slot."
            : "";
        confirm.text("Excluir definitivamente " + career + "?\nO save e sua cópia de segurança serão removidos." + active);

        TextButton cancel = ScreenUI.createSecondaryButton(game.skin, "CANCELAR");
        cancel.setName("delete-save-cancel");
        cancel.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { confirm.hide(); }
        });
        TextButton delete = ScreenUI.createDangerButton(game.skin, "EXCLUIR SAVE");
        delete.setName("delete-save-confirm-slot-" + info.getSlot());
        delete.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                confirm.hide();
                Gdx.app.postRunnable(() -> deleteSlot(
                    game, stage, chooser, info.getSlot(), saving, loadHandler, saveHandler
                ));
            }
        });
        confirm.getButtonTable().add(cancel).width(180f).height(50f).pad(8f);
        confirm.getButtonTable().add(delete).width(210f).height(50f).pad(8f);
        confirm.key(Input.Keys.ESCAPE, false);
        confirm.show(stage);
    }

    private static void deleteSlot(Main game, Stage stage, Dialog chooser, int slot,
                                   boolean saving, LoadHandler loadHandler, SaveHandler saveHandler) {
        try {
            SaveGameService.delete(game, slot);
            chooser.hide();
            if (saving) showSave(game, stage, saveHandler);
            else showLoad(game, stage, loadHandler);
        } catch (Exception failure) {
            Gdx.app.error("WFL-SAVE", "Não foi possível excluir a carreira do slot " + slot + ".", failure);
            showError(game, stage, "ERRO AO EXCLUIR", failure);
        }
    }

    private static void saveToSlot(Main game, Stage stage, Dialog chooser, int slot, SaveHandler handler) {
        try {
            SaveGameService.save(game, slot);
            chooser.hide();
            Dialog success = new GameDialog("CARREIRA SALVA", game.skin);
            success.setName("save-success-dialog");
            success.text("Progresso salvo no Slot " + slot + ".");
            success.button("CONTINUAR");
            success.show(stage);
            if (handler != null) handler.saved(slot);
        } catch (Exception failure) {
            Gdx.app.error("WFL-SAVE", "Não foi possível salvar a carreira no slot " + slot + ".", failure);
            showError(game, stage, "ERRO AO SALVAR", failure);
        }
    }

    private static void loadFromSlot(Main game, Stage stage, Dialog chooser, int slot, LoadHandler handler) {
        try {
            boolean recovered = SaveGameService.load(game, slot);
            chooser.hide();
            if (handler != null) handler.loaded(recovered);
        } catch (Exception failure) {
            Gdx.app.error("WFL-SAVE", "Não foi possível carregar a carreira do slot " + slot + ".", failure);
            showError(game, stage, "ERRO AO CARREGAR", failure);
        }
    }

    private static void showError(Main game, Stage stage, String title, Exception failure) {
        Dialog error = new GameDialog(title, game.skin);
        error.text(failure.getMessage() == null ? "Não foi possível acessar este compartimento." : failure.getMessage());
        error.button("FECHAR");
        error.show(stage);
    }
}
