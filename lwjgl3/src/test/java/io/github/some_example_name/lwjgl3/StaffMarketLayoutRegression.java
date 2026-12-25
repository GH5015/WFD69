package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.*;
import io.github.some_example_name.screens.StaffScreen;
import io.github.some_example_name.utils.StyleFactory;
import java.lang.reflect.*;

public final class StaffMarketLayoutRegression extends ApplicationAdapter {
    private Main game;
    private StaffScreen screen;
    private Stage stage;
    private Club club;
    private StaffMember previous;
    private int frames;
    private static String output;
    public static void main(String[] args) {
        output = args[0];
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false); config.disableAudio(true); config.setWindowedMode(1600, 900);
        new Lwjgl3Application(new StaffMarketLayoutRegression(), config);
    }
    @Override public void create() {
        try {
            game = new Main();
            Method setup = Main.class.getDeclaredMethod("setupSkin"); setup.setAccessible(true); setup.invoke(game);
            game.background = StyleFactory.createBackdrop();
            game.league = new League("WFL", 1990); game.league.setCurrentStage("OFFSEASON");
            club = new Club("Santos Atlântico", "Brasil", "Ocidental", 80, 40_000_000, "Arena", "santos.png");
            game.league.addClub(club);
            previous = club.getStaffMember(StaffRole.COACH);
            screen = new StaffScreen(game, club); screen.show(); screen.resize(1600, 900);
            Field field = StaffScreen.class.getDeclaredField("stage"); field.setAccessible(true); stage = (Stage) field.get(screen);
        } catch (Exception failure) { throw new RuntimeException(failure); }
    }
    @Override public void render() {
        screen.render(1f / 30f);
        if (++frames == 5) {
            snapshot("-campus");
            click(stage.getRoot().findActor("staff-mode-market"));
        }
        if (frames == 10) {
            ScrollPane scroll = stage.getRoot().findActor("staff-market-scroll");
            Table rows = (Table) scroll.getActor();
            if (rows.getChildren().size != 20 || scroll.getMaxY() <= 0) throw new AssertionError("Market list not scrollable/complete");
            snapshot("-market");
            Table row = (Table) rows.getChildren().first();
            Actor negotiate = row.getChildren().peek();
            for (EventListener listener : negotiate.getListeners()) if (listener instanceof ClickListener)
                ((ClickListener) listener).clicked(new InputEvent(), 1, 1);
        }
        if (frames == 20) {
            Dialog dialog = stage.getRoot().findActor("staff-contract-dialog");
            if (dialog == null || dialog.getX() < 0 || dialog.getY() < 0 || dialog.getTop() > stage.getHeight()) throw new AssertionError("Offer bounds");
            Slider salary = dialog.findActor("desk-salary");
            salary.setValue(salary.getMinValue());
            click(dialog.findActor("desk-send"));
            if (club.getStaffMember(StaffRole.COACH) != previous) throw new AssertionError("Low offer hired staff");
            if (!dialog.findActor("desk-counter").isVisible()) throw new AssertionError("No counteroffer button");
        }
        if (frames == 25) snapshot("-offer");
        if (frames == 30) {
            Dialog dialog = stage.getRoot().findActor("staff-contract-dialog");
            click(dialog.findActor("desk-counter"));
            click(dialog.findActor("desk-send"));
            if (club.getStaffMember(StaffRole.COACH) == previous) throw new AssertionError("Counteroffer not signed");
            club.setUserControlled(true);
            club.getFinance().setBalance(40_000_000L);
            selectRole(StaffRole.DOCTOR);
            click(stage.getRoot().findActor("staff-mode-campus"));
        }
        if (frames == 35) {
            snapshot("-facility");
            click(stage.getRoot().findActor("facility-upgrade"));
        }
        if (frames == 45) {
            snapshot("-upgrade");
            if (club.getFacilities().isUpgrading(ClubFacility.MEDICAL)) throw new AssertionError("Upgrade without confirmation");
            if (!club.startFacilityUpgrade(ClubFacility.MEDICAL)) throw new AssertionError("Upgrade refused");
            selectRole(StaffRole.DOCTOR);
            if (!((TextButton) stage.getRoot().findActor("facility-upgrade")).isDisabled()
                || !((TextButton) stage.getRoot().findActor("facility-reduce")).isDisabled()) throw new AssertionError("Buttons open during works");
            selectRole(StaffRole.SCOUT);
        }
        if (frames == 50) {
            snapshot("-scout");
            System.out.println("Staff UI: 20 scrollable candidates, editable offer, counteroffer, signing and facilities OK.");
            Gdx.app.exit();
        }
    }
    private void selectRole(StaffRole role) {
        try {
            Field field = StaffScreen.class.getDeclaredField("selectedRole"); field.setAccessible(true); field.set(screen, role);
        } catch (Exception failure) { throw new RuntimeException(failure); }
        screen.show();
    }
    private void click(Actor actor) {
        for (EventListener listener : actor.getListeners()) if (listener.getClass().getName().contains(".screens."))
            ((ClickListener) listener).clicked(new InputEvent(), 1, 1);
    }
    private void snapshot(String suffix) {
        Pixmap pixmap = Pixmap.createFromFrameBuffer(0, 0, 1600, 900);
        PixmapIO.writePNG(Gdx.files.absolute(output + suffix + ".png"), pixmap, -1, true); pixmap.dispose();
    }
    @Override public void dispose() { screen.dispose(); game.skin.dispose(); }
}
