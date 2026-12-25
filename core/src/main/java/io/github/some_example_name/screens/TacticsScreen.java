package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.engine.TacticalSuitabilityEvaluator;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.LineupArranger;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TechnicalAttributes;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Escalação, instruções e leitura do próximo confronto. */
public class TacticsScreen implements Screen {
    private static final String SQUAD = "ELENCO", INSTRUCTIONS = "INSTRUÇÕES", ANALYSIS = "ANÁLISE";

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final LineupDrag drag;
    private final LineupRoster roster;
    private TacticalBoard board;
    private String tab = SQUAD;
    /** Atleta escolhido; se veio do campo, selectedSlot diz de onde. */
    /** Resumo do último "melhor time"; some na próxima mudança. */
    private String notice;
    private Player selectedPlayer;
    private Integer selectedSlot;

    public TacticsScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        drag = new LineupDrag(game.skin);
        roster = new LineupRoster(game.skin, drag, player -> choose(null, player), this::clickReserve);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        if (board == null) board = new TacticalBoard(game.skin, club, this::clickSlot);
        refreshUI();
    }

    private void refreshUI() {
        club.ensureSquadNumbers();
        ScrollPositionMemory.capture(stage, getClass().getName());
        drag.clear();
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        page.add(createHeader()).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        Table body = new Table();
        Table left = new Table();
        left.add(club.getFormation() == null ? createNoFormationPanel() : createPitchPanel()).grow().minSize(0f).padBottom(10f).row();
        if (notice != null) left.add(createNotice()).growX().height(40f).padBottom(8f).row();
        left.add(createStatusPanel()).growX().height(92f);
        body.add(left).grow().minSize(0f).padRight(10f);
        body.add(createSidePanel()).width(580f).growY().minHeight(0f);
        page.add(body).grow().minHeight(0f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "TÁTICAS");
        ScrollPositionMemory.restore(stage, getClass().getName());
    }

    // =========================================================
    // TOPO
    // =========================================================

    private Table createHeader() {
        final SelectBox<Formation> formations = ScreenUI.createSelectBox(game.skin);
        formations.setItems(Formation.values());
        if (club.getFormation() != null) formations.setSelected(club.getFormation());
        formations.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                Formation chosen = formations.getSelected();
                if (chosen == null || chosen == club.getFormation()) return;
                LineupArranger.changeFormation(club, chosen);
                choose(null, null);
                refreshUI();
            }
        });
        ImageTextButton automatic = headerButton("MELHOR TIME", "Icons8/icons8-ativa-modo-rápido-50.png", () -> {
            if (club.getFormation() == null) club.setFormation(formations.getSelected());
            club.autoSelectXI();
            describeBestLineup();
        });
        automatic.setName("tactics-best");
        ImageTextButton clear = headerButton("LIMPAR", "Icons8/icons8-remover-50.png", () -> {
            club.getTacticsMap().clear();
            club.getStartingXI().clear();
        });
        formations.setWidth(230f);
        automatic.setWidth(215f);
        clear.setWidth(150f);
        return ScreenUI.createHeader(game.skin, "ESCALAÇÃO E TÁTICAS", "FORMAÇÃO", null, formations, automatic, clear);
    }

    private ImageTextButton headerButton(String text, String icon, final Runnable action) {
        ImageTextButton button = IconTextButton.create(text, game.skin, icon);
        button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                choose(null, null);
                action.run();
                refreshUI();
            }
        });
        return button;
    }

    private Table createNoFormationPanel() {
        Table panel = ScreenUI.createPanel();
        panel.add(ScreenUI.createSectionTitle(game.skin, "NENHUMA FORMAÇÃO SELECIONADA")).row();
        panel.add(ScreenUI.createSubtitle(game.skin, "Escolha uma formação no topo para montar o time.")).padTop(8f).padBottom(16f).row();
        TextButton button = ScreenUI.createPrimaryButton(game.skin, "USAR FORMAÇÃO PADRÃO");
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                club.setFormation(Formation.values()[0]);
                club.autoSelectXI();
                refreshUI();
            }
        });
        panel.add(button).width(300f).height(48f);
        return panel;
    }

    // =========================================================
    // CAMPO
    // =========================================================

    private Table createPitchPanel() {
        Table panel = ScreenUI.createPanel();
        panel.pad(8f);
        board.refresh(selectedSlot, selectedPlayer, Collections.<Player>emptyList());
        for (int i = 0; i < 11; i++) {
            final int slot = i;
            final Player player = club.getTacticsMap().get(slot);
            if (board.card(slot) == null) continue;
            if (player != null) drag.source(board.card(slot), player, () -> choose(slot, player));
            drag.target(board.card(slot), () -> clickSlot(slot, club.getTacticsMap().get(slot)));
        }
        panel.add(board).grow().minSize(0f);
        return panel;
    }

    private void choose(Integer slot, Player player) {
        notice = null;
        selectedSlot = slot;
        selectedPlayer = player;
    }

    private void clickSlot(int slot, Player occupant) {
        if (selectedSlot == null && selectedPlayer == null) {
            choose(slot, occupant);
        } else {
            if (selectedSlot == null || selectedSlot != slot) {
                // Com uma vaga vazia escolhida, quem foi clicado se muda para ela.
                if (selectedPlayer != null) club.assignPlayerToSlot(slot, selectedPlayer);
                else if (occupant != null) club.assignPlayerToSlot(selectedSlot, occupant);
            }
            choose(null, null);
        }
        refreshUI();
    }

    private void clickReserve(Player player) {
        if (!player.canPlay()) return;
        if (selectedSlot != null) {
            club.assignPlayerToSlot(selectedSlot, player);
            choose(null, null);
        } else if (selectedPlayer != null && club.swapBenchPlayers(selectedPlayer, player)) {
            choose(null, null);
        } else {
            choose(null, selectedPlayer == player ? null : player);
        }
        refreshUI();
    }

    // =========================================================
    // RODAPÉ
    // =========================================================

    /** Explica o que o melhor time levou em conta. */
    private void describeBestLineup() {
        if (club.getStartingXI().size() < 11) { notice = "Só há " + club.getStartingXI().size() + " jogadores em condição de jogo."; return; }
        int condition = 0;
        for (Player player : club.getStartingXI()) condition += player.getFatigue();
        StringBuilder text = new StringBuilder("Nível na posição e condição física, média de " + condition / 11 + "%. ");
        java.util.List<Player> rested = io.github.some_example_name.model.BestLineup.rested(club.getSquad(), club.getFormation());
        if (rested.isEmpty()) text.append("Ninguém precisou ser poupado.");
        else {
            text.append(rested.size() == 1 ? "Poupado: " : "Poupados: ");
            for (int i = 0; i < Math.min(3, rested.size()); i++)
                text.append(i == 0 ? "" : ", ").append(rested.get(i).getName()).append(" (").append(rested.get(i).getFatigue()).append("%)");
            if (rested.size() > 3) text.append(" e mais ").append(rested.size() - 3);
            text.append(".");
        }
        notice = text.toString();
    }

    private Table createNotice() {
        Table row = new Table();
        row.setName("tactics-notice");
        row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.DARK_GOLD));
        row.pad(4f, 14f, 4f, 14f);
        Label title = ScreenUI.createBoldValue(game.skin, "MELHOR TIME", StyleFactory.SOFT_YELLOW, Align.left);
        title.setFontScale(ScreenUI.TEXT_CAPTION);
        row.add(title).padRight(14f);
        Label text = ScreenUI.createSubtitle(game.skin, notice);
        text.setColor(StyleFactory.TEXT_PRIMARY);
        text.setEllipsis(true);
        row.add(text).growX().minWidth(0f);
        return row;
    }

    private Table createStatusPanel() {
        Table panel = ScreenUI.createPanel();
        panel.pad(8f, 14f, 8f, 14f);
        if (selectedPlayer == null && selectedSlot == null) {
            int condition = 0, players = 0;
            for (Player player : club.getTacticsMap().values()) if (player != null) { condition += player.getFatigue(); players++; }
            int fit = TacticalSuitabilityEvaluator.evaluate(club, club.getStartingXI()).getOverallFitScore(club);
            int strength = TacticalBoard.sector(club, ".*");
            stat(panel, "TITULARES", players + "/11", players == 11 ? ScreenUI.SUCCESS : ScreenUI.WARNING);
            stat(panel, "FORÇA", dash(strength), StyleFactory.SOFT_YELLOW);
            stat(panel, "DEFESA", dash(TacticalBoard.sector(club, TacticalBoard.DEFENSE)), StyleFactory.TEXT_PRIMARY);
            stat(panel, "MEIO", dash(TacticalBoard.sector(club, TacticalBoard.MIDFIELD)), StyleFactory.TEXT_PRIMARY);
            stat(panel, "ATAQUE", dash(TacticalBoard.sector(club, TacticalBoard.ATTACK)), StyleFactory.TEXT_PRIMARY);
            stat(panel, "CONDIÇÃO", players == 0 ? "—" : condition / players + "%",
                players == 0 ? StyleFactory.TEXT_MUTED : TacticalBoard.conditionColor(condition / (float) players));
            stat(panel, "ENCAIXE", players == 0 ? "—" : fit + "%", players == 0 ? StyleFactory.TEXT_MUTED : TacticalReport.color(fit));
            return panel;
        }
        Table info = new Table();
        info.left();
        String title = selectedPlayer != null ? selectedPlayer.getName()
            : "Vaga de " + club.getFormation().getPositionSlots().get(selectedSlot);
        if (selectedPlayer != null) {
            panel.add(ScreenUI.createBadge(game.skin, selectedPlayer.getPosition(),
                StyleFactory.getPositionColor(selectedPlayer.getPosition()))).width(58f).height(30f).padRight(12f);
        }
        Label name = ScreenUI.createBoldValue(game.skin, title, StyleFactory.SOFT_YELLOW, Align.left);
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setEllipsis(true);
        info.add(name).growX().minWidth(0f).row();
        Label hint = ScreenUI.createSubtitle(game.skin, selectedSlot == null ? "O campo mostra quanto renderia em cada vaga"
            : "Escolha quem troca de lugar ou entra");
        hint.setEllipsis(true);
        info.add(hint).growX().minWidth(0f).padTop(3f);
        panel.add(info).growX().minWidth(0f);
        if (selectedPlayer != null) {
            TechnicalAttributes skills = selectedPlayer.getTechnicalAttributes();
            fact(panel, "OVR", selectedPlayer.getOverall());
            if (skills != null) {
                if ("GK".equals(selectedPlayer.getPosition())) fact(panel, "GOL", skills.getGoleiro());
                else fact(panel, "ATA", skills.getAtaque());
                fact(panel, "PAS", skills.getPasse());
                fact(panel, "DRI", skills.getDrible());
                fact(panel, "DEF", skills.getDefesa());
                fact(panel, "FIS", skills.getFisico());
            }
        }
        TextButton cancel = ScreenUI.createSecondaryButton(game.skin, "CANCELAR");
        cancel.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { choose(null, null); refreshUI(); }
        });
        panel.add(cancel).width(130f).height(42f).padLeft(14f);
        return panel;
    }

    private static String dash(int value) { return value == 0 ? "—" : String.valueOf(value); }

    private void stat(Table row, String name, String amount, Color color) {
        Table box = new Table();
        box.add(ScreenUI.createSubtitle(game.skin, name)).row();
        Label value = ScreenUI.createBoldValue(game.skin, amount, color, Align.center);
        value.setFontScale(ScreenUI.TEXT_TITLE);
        box.add(value).padTop(2f);
        row.add(box).growX().uniformX();
    }

    private void fact(Table row, String name, int amount) {
        Table box = new Table();
        box.add(ScreenUI.createSubtitle(game.skin, name)).row();
        box.add(ScreenUI.createBoldValue(game.skin, String.valueOf(amount), Color.WHITE, Align.center)).padTop(3f);
        row.add(box).width(48f).padLeft(4f);
    }

    // =========================================================
    // PAINEL LATERAL
    // =========================================================

    private Table createSidePanel() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(10f, 12f, 10f, 12f);
        Table tabs = new Table();
        for (final String name : new String[] {SQUAD, INSTRUCTIONS, ANALYSIS}) {
            TextButton button = ScreenUI.createInteractiveButton(name, game.skin);
            ScreenUI.setSelected(button, name.equals(tab));
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { tab = name; refreshUI(); }
            });
            tabs.add(button).growX().uniformX().height(42f).pad(0f, 2f, 0f, 2f);
        }
        panel.add(tabs).growX().padBottom(10f).row();
        if (SQUAD.equals(tab)) {
            String slot = selectedSlot == null ? null : club.getFormation().getPositionSlots().get(selectedSlot);
            panel.add(roster.build(sections(), slot, selectedPlayer, this::refreshUI)).grow().minSize(0f);
        } else {
            Table content = INSTRUCTIONS.equals(tab) ? new TacticalInstructions(game.skin, club, 3, this::refreshUI)
                : new TacticalReport(game.skin, club, nextOpponent());
            ScrollPane scroll = new ScrollPane(content, game.skin);
            scroll.setName("tactics-" + tab);
            scroll.setFadeScrollBars(false);
            scroll.setScrollingDisabled(true, false);
            // Sem arrasto da lista, que roubaria o movimento dos controles.
            scroll.setFlickScroll(false);
            panel.add(scroll).grow().minSize(0f);
        }
        return panel;
    }

    private List<LineupRoster.Section> sections() {
        List<Player> bench = club.getBenchPlayers();
        List<Player> outside = new ArrayList<>(), unavailable = new ArrayList<>();
        for (Player player : club.getSquad()) {
            if (!player.canPlay()) unavailable.add(player);
            else if (!bench.contains(player) && !club.getTacticsMap().containsValue(player)) outside.add(player);
        }
        outside.sort((a, b) -> Integer.compare(b.getOverall(), a.getOverall()));
        return Arrays.asList(
            new LineupRoster.Section("BANCO DE RESERVAS", bench.size() + " de " + Club.BENCH_SIZE, bench, true),
            new LineupRoster.Section("NÃO RELACIONADOS", "Troque com alguém do banco", outside, true),
            new LineupRoster.Section("INDISPONÍVEIS", "Lesão ou suspensão", unavailable, false));
    }

    private Club nextOpponent() {
        Match next = game.league != null ? game.league.getNextMatchForClub(club) : null;
        return next == null ? null : next.getHomeTeam() == club ? next.getAwayTeam() : next.getHomeTeam();
    }

    // =========================================================
    // CICLO DE VIDA
    // =========================================================

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override public void dispose() {
        stage.dispose();
        if (board != null) board.dispose();
    }
}
