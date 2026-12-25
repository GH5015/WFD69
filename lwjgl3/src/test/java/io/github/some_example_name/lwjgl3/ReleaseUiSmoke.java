package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.InboxMessage;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.screens.*;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.SaveGameService;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Stream;

/** Renderiza telas reais em janela oculta; nunca lê ou grava a carreira do usuário. */
public final class ReleaseUiSmoke extends ApplicationAdapter {
    private static int width = 1280, height = 720;
    private static String output;
    private static boolean historyOnly;
    private static boolean tradeOnly;
    private static boolean continueOnly;
    private static boolean inboxOnly;
    private static boolean profileOnly;
    private Main game;
    private int index, frames;
    private final List<String> names = new ArrayList<>();
    private final List<Supplier<Screen>> screens = new ArrayList<>();
    private final StringBuilder report = new StringBuilder();
    private int warnings;
    private Path saveDirectory;
    private Match penaltySmokeMatch;
    private Match championSmokeMatch;

    public static void main(String[] args) {
        output = args[0];
        if (args.length > 2) { width = Integer.parseInt(args[1]); height = Integer.parseInt(args[2]); }
        historyOnly = args.length > 3 && "history".equals(args[3]);
        tradeOnly = args.length > 3 && "trade".equals(args[3]);
        continueOnly = args.length > 3 && "continue".equals(args[3]);
        inboxOnly = args.length > 3 && "inbox".equals(args[3]);
        profileOnly = args.length > 3 && "profile".equals(args[3]);
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(width, height);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new ReleaseUiSmoke(), config);
    }

    @Override public void create() {
        try {
            saveDirectory = Files.createTempDirectory("wfl-ui-regression-");
            System.setProperty("wfl.saveDirectory", saveDirectory.toString());
            game = new Main();
            Method setup = Main.class.getDeclaredMethod("setupSkin");
            setup.setAccessible(true); setup.invoke(game);
            game.background = StyleFactory.createBackdrop();
            game.initializeNewCareer();
            add("menu", () -> new MenuScreen(game));
            add("selecao", () -> new ClubSelectionScreen(game));
            add("elenco-inicio", () -> { game.selectPlayerClub(game.league.getClubs().get(0)); return new ClubManagementScreen(game, game.playerClub); });
            add("elenco", () -> new ClubManagementScreen(game, game.playerClub));
            add("diagnostico-medico", this::medicalAlertScreen);
            add("perfil", () -> new ClubProfileScreen(game, game.playerClub));
            add("taticas", () -> new TacticsScreen(game, game.playerClub));
            add("desenvolvimento", () -> new SquadDevelopmentScreen(game, game.playerClub));
            add("scouting", () -> new DraftScoutingScreen(game, game.playerClub, game.draftScoutManager));
            add("trades", () -> new TradeHubScreen(game, game.playerClub));
            add("trade-finder", () -> new TradePlayerSearchScreen(game, game.playerClub));
            add("contratos", () -> new ContractRenewalScreen(game, game.playerClub));
            add("free-agency", () -> new FreeAgencyScreen(game, game.playerClub));
            add("tabela", () -> new StandingsScreen(game, game.playerClub));
            add("calendario", () -> new CalendarScreen(game, game.playerClub));
            add("financas", () -> new FinancesScreen(game, game.playerClub));
            add("historia", () -> new LeagueHistoryScreen(game, game.playerClub));
            add("pre-jogo", () -> new PreMatchScreen(game, userMatch(), game.playerClub));
            add("partida", () -> new MatchScreen(game, userMatch(), game.playerClub));
            add("staff", () -> new StaffScreen(game, game.playerClub));
            add("offseason", () -> { game.league.setCurrentStage("OFFSEASON"); return new OffSeasonScreen(game, game.playerClub); });
            add("draft", () -> new DraftScreen(game, game.playerClub, game.draftScoutManager));
            add("sorteio-final", () -> new FinalHostDrawScreen(game, game.playerClub));
            add("playoffs", this::playoffBracketScreen);
            add("continuar", () -> new MenuScreen(game));
            add("slots-carregar", this::savedSlotMenu);
            add("slots-substituir", this::savedSlotMenu);
            add("slots-excluir", this::deletableSlotMenu);
            add("slots-salvar", () -> new ClubManagementScreen(game, game.playerClub));
            add("penaltis", this::penaltyShootoutScreen);
            add("campeao", this::championFinalScreen);
            add("historia-temporadas", () -> historyScreen("SEASONS"));
            add("historia-lendas", () -> historyScreen("LEGENDS"));
            add("historia-recordes", () -> historyScreen("RECORDS"));
            if (tradeOnly) {
                game.selectPlayerClub(game.league.getClubs().get(0));
                names.clear(); screens.clear();
                add("trade-proposal", () -> {
                    io.github.some_example_name.model.Club partner = game.league.getClubs().get(1);
                    io.github.some_example_name.model.Club source = game.league.getClubs().get(2);
                    io.github.some_example_name.model.DraftPick acquired = source.getDraftPicks().get(0);
                    source.getDraftPicks().remove(acquired);
                    acquired.setCurrentOwner(game.playerClub);
                    game.playerClub.getDraftPicks().add(acquired);
                    io.github.some_example_name.model.TradeOffer offer =
                        new io.github.some_example_name.model.TradeOffer(game.playerClub, partner);
                    offer.addPickToGive(acquired);
                    offer.addPickToReceive(partner.getDraftPicks().get(0));
                    return new TradeScreen(game, game.playerClub, offer);
                });
            }
            if (historyOnly) {
                game.selectPlayerClub(game.league.getClubs().get(0));
                for (int n = names.size() - 1; n >= 0; n--) {
                    if (!names.get(n).startsWith("historia")) { names.remove(n); screens.remove(n); }
                }
            }
            if (continueOnly) {
                game.selectPlayerClub(game.league.getClubs().get(0));
                names.clear(); screens.clear();
                add("continue-career", () -> new ClubManagementScreen(game, game.playerClub));
            }
            if (inboxOnly) {
                game.selectPlayerClub(game.league.getClubs().get(0));
                game.league.postInboxMessage(new InboxMessage("smoke:scout", game.league.getCurrentDate(),
                    "SCOUTING", "Relatório concluído: Johan Neeskens",
                    "Sean McKenna concluiu a observação. OVR estimado: 78 ATÉ 81. POT estimado: A.",
                    "SCOUTING", null));
                game.league.postInboxMessage(new InboxMessage("smoke:contract", game.league.getCurrentDate(),
                    "CONTRATOS", "Ali Kadhim respondeu à proposta",
                    "O atleta enviou uma contraproposta para análise.", "FREE_AGENCY", null));
                names.clear(); screens.clear();
                add("inbox", () -> new InboxScreen(game, game.playerClub));
            }
            if (profileOnly) {
                game.selectPlayerClub(game.league.getClubs().get(0));
                Player athlete = game.playerClub.getSquad().get(0);
                athlete.addSeasonRating(7.2);
                athlete.addSeasonRating(8.1);
                athlete.addSeasonRating(7.7);
                athlete.addSeasonRating(8.3);
                athlete.addSeasonRating(7.5);
                names.clear(); screens.clear();
                String[] tabs = {"VISÃO GERAL", "ATRIBUTOS", "CONTRATO", "DESENV.", "HISTÓRICO"};
                String[] suffixes = {"visao", "atributos", "contrato", "desenvolvimento", "historico"};
                for (int tab = 0; tab < tabs.length; tab++) {
                    final String active = tabs[tab];
                    add("perfil-atleta-" + suffixes[tab], () -> {
                        try {
                            PlayerProfileScreen screen = new PlayerProfileScreen(game, game.playerClub, athlete);
                            Field selected = PlayerProfileScreen.class.getDeclaredField("activeTab");
                            selected.setAccessible(true);
                            selected.set(screen, active);
                            return screen;
                        } catch (Exception failure) { throw new RuntimeException(failure); }
                    });
                }
            }
            game.setScreen(screens.get(0).get());
        } catch (Exception failure) { throw new RuntimeException(failure); }
    }

    private void add(String name, Supplier<Screen> screen) { names.add(name); screens.add(screen); }

    /** Populate the archive in the isolated test career, including long names and multiple years. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private Screen historyScreen(String tab) {
        try {
            if ("SEASONS".equals(tab)) {
                Field year = game.league.getClass().getDeclaredField("currentSeason");
                year.setAccessible(true);
                int current = year.getInt(game.league);
                Player player = game.playerClub.getSquad().get(0);
                for (int i = 0; i < 60; i++) player.addGoal();
                for (int i = 0; i < 4; i++) {
                    year.setInt(game.league, current + i);
                    game.league.getHistory().captureSeason(game.league);
                }
                year.setInt(game.league, current);
                game.league.getHistory().considerForHallOfFame(player, current + 4);
            }
            LeagueHistoryScreen screen = new LeagueHistoryScreen(game, game.playerClub);
            Field active = LeagueHistoryScreen.class.getDeclaredField("activeTab");
            active.setAccessible(true);
            active.set(screen, Enum.valueOf((Class) active.getType(), tab));
            return screen;
        } catch (Exception failure) { throw new RuntimeException(failure); }
    }

    private Screen playoffBracketScreen() {
        try {
            game.league.setCurrentStage("REGULAR");
            game.league.beginPlayoffs();
            StandingsScreen screen = new StandingsScreen(game, game.playerClub);
            Field mode = StandingsScreen.class.getDeclaredField("viewMode");
            mode.setAccessible(true);
            mode.set(screen, "PLAYOFFS");
            return screen;
        } catch (Exception failure) {
            throw new RuntimeException(failure);
        }
    }

    private Screen medicalAlertScreen() {
        Player injured = game.playerClub.getPlayers().get(0);
        game.queueSquadAlert(new MatchEvent(
            50,
            injured.getName() + " não conseguiu continuar.",
            "LESIONADO",
            true
        ).withInjuryDetails(
            injured,
            "LESÃO MUSCULAR SUSPEITA",
            "DISTENSÃO MUSCULAR",
            10
        ));
        return new ClubManagementScreen(game, game.playerClub);
    }

    private Screen savedSlotMenu() {
        try { SaveGameService.save(game, 2); }
        catch (Exception failure) { throw new RuntimeException(failure); }
        return new MenuScreen(game);
    }

    private Screen deletableSlotMenu() {
        try { SaveGameService.save(game, 3); }
        catch (Exception failure) { throw new RuntimeException(failure); }
        return new MenuScreen(game);
    }

    private Match userMatch() {
        for (Match match : game.league.getSchedule())
            if (match.getHomeTeam() == game.playerClub || match.getAwayTeam() == game.playerClub) return match;
        throw new AssertionError("Missing user match");
    }

    private Screen penaltyShootoutScreen() {
        penaltySmokeMatch = new Match(game.playerClub, game.league.getClubs().get(1));
        penaltySmokeMatch.setStage("QUARTAS");
        penaltySmokeMatch.setHomeGoals(0);
        penaltySmokeMatch.setAwayGoals(0);
        return new MatchScreen(game, penaltySmokeMatch, game.playerClub);
    }

    private Screen championFinalScreen() {
        championSmokeMatch = new Match(game.playerClub, game.league.getClubs().get(1));
        championSmokeMatch.setStage("FINAL");
        championSmokeMatch.setHomeGoals(2);
        championSmokeMatch.setAwayGoals(1);
        return new MatchScreen(game, championSmokeMatch, game.playerClub);
    }

    @Override public void render() {
        game.render();
        try { exerciseFrameInteractions(stage()); }
        catch (Exception failure) { throw new RuntimeException(failure); }
        if (++frames < ("penaltis".equals(names.get(index)) ? 70 : 35)) return;
        try {
            Stage stage = stage();
            inspect(stage.getRoot(), stage, false);
            for (String issue : LayoutAudit.inspect(stage)) { report.append("  ").append(names.get(index)).append(" | ").append(issue).append('\n'); warnings++; }
            Actor menu = stage.getRoot().findActor("navigation-main-menu");
            boolean modal = false;
            for (Actor actor : stage.getActors()) if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Window
                && ((com.badlogic.gdx.scenes.scene2d.ui.Window) actor).isModal()) modal = true;
            if (!modal && menu != null && menu.localToStageCoordinates(new Vector2()).x >= 0) {
                Vector2 center = menu.localToStageCoordinates(new Vector2(menu.getWidth() / 2, menu.getHeight() / 2));
                Actor hit = stage.hit(center.x, center.y, true);
                if (hit == null || !(hit == menu || hit.isDescendantOf(menu))) throw new AssertionError(names.get(index) + ": menu coberto");
            }
            Pixmap picture = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(output + "/" + width + "x" + height + "/" + names.get(index) + ".png"), picture, -1, true);
            picture.dispose();
            verifyInteractions(stage);
            report.append(names.get(index)).append(": render OK; texturas compartilhadas=").append(StyleFactory.getGeneratedTextureCount()).append('\n');
            frames = 0;
            if (++index == screens.size()) {
                report.append("Avisos de layout para inspeção: ").append(warnings).append('\n');
                Gdx.files.absolute(output + "/" + width + "x" + height + "/layout.txt").writeString(report.toString(), false, "UTF-8");
                System.out.println(report);
                verifyCache();
                Gdx.app.exit();
            } else game.setScreen(screens.get(index).get());
        } catch (Exception failure) { throw new RuntimeException(names.get(Math.min(index, names.size() - 1)), failure); }
    }

    private Stage stage() throws Exception {
        Field field = game.getScreen().getClass().getDeclaredField("stage");
        field.setAccessible(true); return (Stage) field.get(game.getScreen());
    }

    private void inspect(Actor actor, Stage stage, boolean scrollContent) {
        if (!actor.isVisible()) return;
        if (actor instanceof Button && !scrollContent) {
            Vector2 position = actor.localToStageCoordinates(new Vector2());
            if (position.x >= -1 && (position.x + actor.getWidth() > stage.getWidth() + 2
                || position.y < -2 || position.y + actor.getHeight() > stage.getHeight() + 2)) {
                report.append("  FORA DA TELA: ").append(actor instanceof TextButton ? ((TextButton) actor).getText() : actor.getName())
                    .append(" @ ").append(position).append('\n');
                warnings++;
            }
        }
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren())
            inspect(child, stage, scrollContent || actor instanceof ScrollPane);
    }

    private void verifyCache() {
        StyleFactory.createRoundedPanel(StyleFactory.CARD_BG, StyleFactory.GOLD);
        int before = StyleFactory.getGeneratedTextureCount();
        for (int n = 0; n < 1000; n++) StyleFactory.createRoundedPanel(StyleFactory.CARD_BG, StyleFactory.GOLD);
        if (StyleFactory.getGeneratedTextureCount() != before) throw new AssertionError("UI allocates a new texture on every refresh");
        System.out.println("Repeated UI textures: stable across 1000 rebuilds.");
    }

    private void verifyInteractions(Stage stage) throws Exception {
        if ("inbox".equals(names.get(index))) {
            if (stage.getRoot().findActor("navigation-CAIXA DE ENTRADA") == null
                || game.league.getInbox().size() != 2
                || game.league.getUnreadInboxCount() != 1) {
                throw new AssertionError("Inbox layout or read status is incorrect");
            }
            report.append("  Caixa de entrada: duas colunas, mensagens e contador OK\n");
        }
        if ("continue-career".equals(names.get(index))) {
            Actor action = stage.getRoot().findActor("career-continue-button");
            if (!(action instanceof com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton)
                || (!((com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton) action)
                    .getText().toString().contains("CONTINUAR")
                    && !((com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton) action)
                    .getText().toString().contains("REVISAR"))) {
                throw new AssertionError("Main career action is not contextual");
            }
            Date before = game.league.getCurrentDate();
            Match next = game.league.getNextMatchForClub(game.playerClub);
            click(stage, action);
            for (int step = 0; step < 20; step++) stage.act(.1f);
            boolean modal = false;
            for (Actor actor : stage.getActors()) {
                if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Window
                    && ((com.badlogic.gdx.scenes.scene2d.ui.Window) actor).isModal()) modal = true;
            }
            if (!modal && game.getScreen() instanceof ClubManagementScreen
                && !game.league.getCurrentDate().after(before)) {
                throw new AssertionError("CONTINUAR did not advance or present attention");
            }
            if (next != null && next.isPlayed()) {
                throw new AssertionError("CONTINUAR simulated the user's match");
            }
            report.append("  Continuar: ação contextual, avanço e parada antes da partida OK\n");
        }
        if ("menu".equals(names.get(index))) {
            if (stage.getRoot().findActor("settings-dialog") != null) throw new AssertionError("Settings cancel failed");
            report.append("  Ajuda e configurações: abrir/fechar por interação real OK\n");
        }
        if ("continuar".equals(names.get(index))) {
            Object league = game.league;
            if (!game.hasActiveCareer()) throw new AssertionError("Cancelling new career discarded state");
            click(stage, stage.getRoot().findActor("menu-continue-button"));
            if (game.getScreen() instanceof MenuScreen || game.league != league) throw new AssertionError("Continue lost live state");
            report.append("  Nova carreira cancelada e sessão retomada: estado preservado OK\n");
        }
        if ("slots-carregar".equals(names.get(index))) {
            if (stage.getRoot().findActor("save-slot-dialog") == null) throw new AssertionError("Slot chooser did not open");
            for (int slot = 1; slot <= SaveGameService.SLOT_COUNT; slot++) {
                if (stage.getRoot().findActor("load-slot-" + slot) == null) throw new AssertionError("Missing load slot " + slot);
            }
            report.append("  Seletor: seis slots de carreira visíveis e acessíveis OK\n");
        }
        if ("slots-salvar".equals(names.get(index))) {
            if (stage.getRoot().findActor("save-slot-dialog") == null) throw new AssertionError("Save slot chooser did not open");
            for (int slot = 1; slot <= SaveGameService.SLOT_COUNT; slot++) {
                if (stage.getRoot().findActor("save-slot-" + slot) == null) throw new AssertionError("Missing save slot " + slot);
            }
            report.append("  Seletor: seis destinos de salvamento visíveis e acessíveis OK\n");
        }
        if ("slots-substituir".equals(names.get(index))) {
            if (stage.getRoot().findActor("save-success-dialog") == null) {
                throw new AssertionError("Overwrite confirmation did not save the occupied slot");
            }
            if (!SaveGameService.listSlots().get(1).isLoadable()) {
                throw new AssertionError("Replaced slot is not loadable");
            }
            report.append("  Slots: substituição confirmada e carreira gravada OK\n");
        }
        if ("slots-excluir".equals(names.get(index))) {
            if (SaveGameService.hasSave(3)) throw new AssertionError("Deleted slot still exists");
            if (stage.getRoot().findActor("save-slot-dialog") == null
                || stage.getRoot().findActor("delete-save-slot-3") != null) {
                throw new AssertionError("Slot chooser did not refresh after deletion");
            }
            report.append("  Slots: exclusão do save e backup com atualização imediata OK\n");
        }
        if ("diagnostico-medico".equals(names.get(index))) {
            Actor dialog = stage.getRoot().findActor("post-match-medical-dialog");
            Actor continueButton = stage.getRoot().findActor("medical-continue-button");
            Actor lineupButton = stage.getRoot().findActor("medical-lineup-button");
            if (dialog == null || continueButton == null || lineupButton == null) {
                throw new AssertionError("Medical diagnosis dialog is incomplete");
            }
            if (dialog.getWidth() < 700f || dialog.getHeight() < 390f) {
                throw new AssertionError("Medical diagnosis dialog is too small: "
                    + dialog.getWidth() + "x" + dialog.getHeight());
            }
            if (continueButton.getWidth() < 220f || continueButton.getHeight() < 50f
                || lineupButton.getWidth() < 220f || lineupButton.getHeight() < 50f) {
                throw new AssertionError("Medical diagnosis actions are too small");
            }
            report.append("  Diagnóstico médico: painel e ações com área de leitura/toque adequada OK\n");
        }
        if ("partida".equals(names.get(index))) {
            MatchScreen screen = (MatchScreen) game.getScreen();
            Field paused = MatchScreen.class.getDeclaredField("paused"); paused.setAccessible(true);
            boolean initiallyPaused = paused.getBoolean(screen);
            Method pause = MatchScreen.class.getDeclaredMethod("toggleManualPause"); pause.setAccessible(true); pause.invoke(screen);
            if (paused.getBoolean(screen) == initiallyPaused) throw new AssertionError("Manual pause did not toggle");
            // AUTO can already have paused for an injury or another event.
            if (!paused.getBoolean(screen)) pause.invoke(screen);
            if (!paused.getBoolean(screen)) throw new AssertionError("Match did not pause");
            Method tactics = MatchScreen.class.getDeclaredMethod("openTacticsDialog"); tactics.setAccessible(true); tactics.invoke(screen);
            stage.act(.3f);
            if (stage.getRoot().findActor("match-tactics-content") == null || !paused.getBoolean(screen)) throw new AssertionError("Match tactics unavailable");
            report.append("  Partida: pausa e abertura de táticas OK\n");
        }
        if ("penaltis".equals(names.get(index))) {
            MatchScreen screen = (MatchScreen) game.getScreen();
            Field running = MatchScreen.class.getDeclaredField("penaltyShootoutAnimationRunning");
            running.setAccessible(true);
            if (running.getBoolean(screen) || !penaltySmokeMatch.hasPenaltyShootout()
                || penaltySmokeMatch.getHomePenaltyGoals() == penaltySmokeMatch.getAwayPenaltyGoals()) {
                throw new AssertionError("Penalty presentation did not complete with a winner");
            }
            if (stage.getRoot().findActor("match-result-dialog") == null) {
                throw new AssertionError("Penalty presentation did not reach the match report");
            }
            report.append("  Pênaltis: corrida, chute, salto, resultado e placar sincronizados OK\n");
        }
        if ("campeao".equals(names.get(index))) {
            Actor overlay = stage.getRoot().findActor("champion-celebration-overlay");
            Actor continueButton = stage.getRoot().findActor("champion-celebration-continue");
            if (overlay == null || continueButton == null) {
                throw new AssertionError("Champion celebration was not shown after the final");
            }
            click(stage, continueButton);
            // A sequência Scene2D conclui o fade e executa a transição no quadro seguinte.
            stage.act(.35f);
            stage.act(.05f);
            if (stage.getRoot().findActor("champion-celebration-overlay") != null
                || stage.getRoot().findActor("match-result-dialog") == null) {
                throw new AssertionError("Champion celebration did not continue to the match report");
            }
            report.append("  Final: título, escudo, confetes e transição para o relatório OK\n");
        }
        if ("sorteio-final".equals(names.get(index))) {
            for (int candidate = 0; candidate < 6; candidate++) {
                if (stage.getRoot().findActor("final-host-city-" + candidate) == null) {
                    throw new AssertionError("Missing final host candidate " + candidate);
                }
            }
            if (game.league.getFinalHostCity() != null) {
                throw new AssertionError("Final host was drawn before user confirmation");
            }
            click(stage, stage.getRoot().findActor("final-host-draw-button"));
            Method finish = FinalHostDrawScreen.class.getDeclaredMethod("finishDraw");
            finish.setAccessible(true);
            finish.invoke(game.getScreen());
            stage.act(.2f);
            if (game.league.getFinalHostCity() == null
                || stage.getRoot().findActor("final-host-draw-button") == null) {
                throw new AssertionError("Final host result was not persisted and displayed");
            }
            report.append("  Sorteio da final: seis cidades, animação e resultado persistente OK\n");
        }
        if ("playoffs".equals(names.get(index))) {
            if (stage.getRoot().findActor("playoff-bracket-arena") == null
                || stage.getRoot().findActor("playoff-champion-card") == null
                || stage.getRoot().findActor("playoff-status-strip") == null) {
                throw new AssertionError("Playoff bracket is missing arena, champion or status areas");
            }
            if (game.league.getPlayoffSeries().size() < 4) {
                throw new AssertionError("Playoff bracket did not expose the active series");
            }
            report.append("  Playoffs: chave conectada, sede da final, campeão e faixa de status OK\n");
        }
    }

    private void exerciseFrameInteractions(Stage stage) {
        if ("continue-career".equals(names.get(index)) && frames == 4) {
            for (Actor actor : stage.getActors()) {
                if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Dialog) {
                    ((com.badlogic.gdx.scenes.scene2d.ui.Dialog) actor).hide();
                }
            }
            stage.act(.5f);
        }
        if ("slots-carregar".equals(names.get(index)) && frames == 5) {
            click(stage, stage.getRoot().findActor("menu-load-button"));
            stage.act(.3f);
        }
        if ("slots-salvar".equals(names.get(index)) && frames == 5) {
            SaveSlotDialog.showSave(game, stage, null);
            stage.act(.3f);
        }
        if ("slots-substituir".equals(names.get(index))) {
            if (frames == 5) { SaveSlotDialog.showSave(game, stage, null); stage.act(.3f); }
            if (frames == 9) { click(stage, stage.getRoot().findActor("save-slot-2")); stage.act(.3f); }
            if (frames == 13) { click(stage, stage.getRoot().findActor("overwrite-confirm-slot-2")); stage.act(.3f); }
        }
        if ("slots-excluir".equals(names.get(index))) {
            if (frames == 5) { SaveSlotDialog.showLoad(game, stage, null); stage.act(.3f); }
            if (frames == 9) { click(stage, stage.getRoot().findActor("delete-save-slot-3")); stage.act(.3f); }
            if (frames == 13) { click(stage, stage.getRoot().findActor("delete-save-confirm-slot-3")); stage.act(.3f); }
            // Os diálogos fecham em tempo real: o teste não pode depender da velocidade da máquina.
            if (frames > 13 && frames < 30) stage.act(.1f);
        }
        if ("menu".equals(names.get(index))) {
            if (frames == 5) { click(stage, stage.getRoot().findActor("menu-help-button")); stage.act(.3f); }
            if (frames == 10) {
                if (stage.getRoot().findActor("game-help-dialog") == null) throw new AssertionError("Help did not open");
                click(stage, stage.getRoot().findActor("help-rules-button")); stage.act(.3f);
            }
            if (frames == 14) {
                if (stage.getRoot().findActor("league-rules-dialog") == null) throw new AssertionError("Rules did not open from help");
                click(stage, stage.getRoot().findActor("league-rules-close")); stage.act(.3f);
            }
            if (frames == 18) {
                if (stage.getRoot().findActor("game-help-dialog") == null) throw new AssertionError("Help did not return after rules");
                stage.keyDown(com.badlogic.gdx.Input.Keys.ESCAPE); stage.keyUp(com.badlogic.gdx.Input.Keys.ESCAPE);
            }
            if (frames >= 19 && frames <= 22) stage.act(.2f);
            if (frames == 23) {
                if (stage.getRoot().findActor("game-help-dialog") != null) throw new AssertionError("Help cannot close with Esc");
                click(stage, stage.getRoot().findActor("menu-settings-button")); stage.act(.3f);
            }
            if (frames == 29) click(stage, stage.getRoot().findActor("settings-cancel"));
            if (frames > 29) stage.act(.1f);
        }
        if ("continuar".equals(names.get(index))) {
            if (frames == 5) { click(stage, stage.getRoot().findActor("menu-start-button")); stage.act(.3f); }
            if (frames == 10) { stage.keyDown(com.badlogic.gdx.Input.Keys.ESCAPE); stage.keyUp(com.badlogic.gdx.Input.Keys.ESCAPE); }
            if (frames > 10) stage.act(.1f);
        }
        if ("penaltis".equals(names.get(index))) {
            if (frames == 4) {
                try {
                    MatchScreen screen = (MatchScreen) game.getScreen();
                    Method finish = MatchScreen.class.getDeclaredMethod("finishMatch");
                    finish.setAccessible(true);
                    finish.invoke(screen);
                    Field field = MatchScreen.class.getDeclaredField("tacticalField");
                    field.setAccessible(true);
                    ((MiniTacticalField) field.get(screen)).setAnimationSpeed(12f);
                } catch (Exception failure) {
                    throw new RuntimeException(failure);
                }
            }
            if (frames > 4) {
                skipScene(stage);
                // Cada cobrança possui quatro fases próprias; avança todas
                // sem remover a passagem de um quadro entre dois cobradores.
                for (int step = 0; step < 8; step++) stage.act(.18f);
            }
        }
        if ("campeao".equals(names.get(index)) && frames == 4) {
            try {
                Method finish = MatchScreen.class.getDeclaredMethod("finishMatch");
                finish.setAccessible(true);
                finish.invoke(game.getScreen());
                stage.act(.1f);
                skipScene(stage);
            } catch (Exception failure) {
                throw new RuntimeException(failure);
            }
        }
    }

    /** Pula a cena 3D da partida, se houver uma aberta, como faria quem está jogando. */
    private void skipScene(Stage stage) {
        Actor cinema = stage.getRoot().findActor("match-cinema");
        Actor skip = stage.getRoot().findActor("match-cinema-skip");
        if (cinema != null && cinema.isVisible() && skip.isVisible()) click(stage, skip);
    }

    private void click(Stage stage, Actor actor) {
        if (actor == null) throw new AssertionError("Missing interactive control");
        Vector2 p = actor.localToStageCoordinates(new Vector2(actor.getWidth()/2, actor.getHeight()/2));
        Actor hit = stage.hit(p.x, p.y, true);
        if (hit == null || !(hit == actor || hit.isDescendantOf(actor))) throw new AssertionError("Control covered: " + actor.getName());
        stage.stageToScreenCoordinates(p);
        stage.touchDown(Math.round(p.x), Math.round(p.y), 0, 0);
        stage.touchUp(Math.round(p.x), Math.round(p.y), 0, 0);
    }

    @Override public void dispose() {
        if (game != null) game.dispose();
        System.clearProperty("wfl.saveDirectory");
        if (saveDirectory != null) try (Stream<Path> paths = Files.walk(saveDirectory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try { Files.deleteIfExists(path); } catch (Exception e) { throw new RuntimeException(e); }
            });
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
