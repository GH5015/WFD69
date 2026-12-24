package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.LineupArranger;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Táticas com a partida pausada. Mover titulares e mudar instruções vale na
 * hora; substituição gasta uma das cinco trocas e por isso pede confirmação.
 */
public class TacticsDialog extends GameDialog {
    private static final int MAX_SUBSTITUTIONS = 5;
    private static final String BENCH = "BANCO", INSTRUCTIONS = "INSTRUÇÕES", ANALYSIS = "CONFRONTO";

    private final Main game;
    private final Club club;
    private final Runnable onClose;
    private final BiConsumer<Player, Player> onSubstitution;
    private final Runnable onTacticsChanged;
    private final List<Player> substituted;
    private final List<Player> bench;
    private final TacticalBoard board;
    private final LineupDrag drag;
    private final LineupRoster roster;
    private boolean injuryReplacementPending;
    private int substitutionsUsed;

    private Match match;
    private int minute;
    private String tab = BENCH;
    private Player selectedPlayer;
    private Integer selectedSlot;
    /** Substituição montada, à espera da confirmação. */
    private Player incoming;
    private int incomingSlot;

    public TacticsDialog(
        Main game,
        Club club,
        int substitutionsUsed,
        List<Player> substitutedPlayers,
        List<Player> matchBenchPlayers,
        boolean injuryReplacementPending,
        Runnable onClose,
        BiConsumer<Player, Player> onSubstitution,
        Runnable onTacticsChanged
    ) {
        super("", game.skin);
        this.game = game;
        this.club = club;
        this.substitutionsUsed = substitutionsUsed;
        this.substituted = substitutedPlayers != null ? substitutedPlayers : new ArrayList<>();
        this.bench = new ArrayList<>(matchBenchPlayers != null ? matchBenchPlayers : club.getBenchPlayers());
        this.injuryReplacementPending = injuryReplacementPending;
        this.onClose = onClose;
        this.onSubstitution = onSubstitution;
        this.onTacticsChanged = onTacticsChanged;
        ensureLineup();
        board = new TacticalBoard(game.skin, club, this::clickSlot);
        drag = new LineupDrag(game.skin);
        roster = new LineupRoster(game.skin, drag, player -> choose(null, player), this::clickReserve);
        setModal(true);
        refresh();
    }

    /** Mostra o placar no topo e libera a leitura do confronto. */
    public TacticsDialog during(Match match, int minute) {
        this.match = match;
        this.minute = minute;
        refresh();
        return this;
    }

    @Override public Dialog show(Stage stage) {
        super.show(stage);
        setSize(stage.getWidth() * .97f, stage.getHeight() * .97f);
        setPosition((stage.getWidth() - getWidth()) / 2f, (stage.getHeight() - getHeight()) / 2f);
        invalidateHierarchy();
        return this;
    }

    private void ensureLineup() {
        if (club.getFormation() == null) club.setFormation(Formation.values()[0]);
        Map<Integer, Player> map = club.getTacticsMap();
        if (!map.isEmpty()) return;
        List<Player> lineup = club.getStartingXI();
        for (int i = 0; i < Math.min(11, lineup.size()); i++) map.put(i, lineup.get(i));
    }

    private void refresh() {
        drag.clear();
        Table root = getContentTable();
        root.clearChildren();
        root.pad(8f, 12f, 4f, 12f);
        root.add(createHeader()).growX().height(70f).padBottom(10f).row();
        Table content = new Table();
        content.setName("match-tactics-content");
        Table left = new Table();
        left.add(createPitch()).grow().minSize(0f).padBottom(10f).row();
        left.add(createActionPanel()).growX().height(84f);
        content.add(left).grow().minSize(0f).padRight(10f);
        content.add(createSidePanel()).width(580f).growY().minHeight(0f);
        root.add(content).grow().minSize(0f);
    }

    // =========================================================
    // TOPO
    // =========================================================

    private Table createHeader() {
        Table header = new Table();
        header.background(StyleFactory.createAccent(StyleFactory.SURFACE_RAISED));
        header.pad(6f, 22f, 6f, 14f);
        Table heading = new Table();
        Label title = ScreenUI.createSectionTitle(game.skin, "TÁTICAS DA PARTIDA");
        title.setFontScale(ScreenUI.TEXT_TITLE);
        heading.add(title).left().row();
        Label context = ScreenUI.createSubtitle(game.skin, match == null ? club.getName()
            : minute + "'  •  " + match.getHomeTeam().getName() + " " + match.getHomeGoals() + " x "
                + match.getAwayGoals() + " " + match.getAwayTeam().getName());
        context.setFontScale(ScreenUI.TEXT_BODY);
        context.setEllipsis(true);
        heading.add(context).growX().minWidth(0f).padTop(2f);
        header.add(heading).growX().minWidth(0f).left().padRight(16f);

        header.add(ScreenUI.createSubtitle(game.skin, "FORMAÇÃO")).padRight(8f);
        final SelectBox<Formation> formations = ScreenUI.createSelectBox(game.skin);
        formations.setItems(Formation.values());
        formations.setSelected(club.getFormation());
        formations.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                Formation chosen = formations.getSelected();
                if (chosen == null || chosen == club.getFormation()) return;
                LineupArranger.changeFormation(club, chosen);
                notifyChange();
                choose(null, null);
                refresh();
            }
        });
        header.add(formations).width(210f).height(48f).padRight(18f);

        int left = Math.max(0, MAX_SUBSTITUTIONS - substitutionsUsed);
        Table counter = new Table();
        counter.add(ScreenUI.createSubtitle(game.skin, left == 1 ? "TROCA RESTANTE" : "TROCAS RESTANTES")).row();
        Table marks = new Table();
        for (int i = 0; i < MAX_SUBSTITUTIONS; i++) {
            Table mark = new Table();
            mark.background(StyleFactory.createSolid(i < left ? ScreenUI.SUCCESS : StyleFactory.TRACK));
            marks.add(mark).size(22f, 10f).pad(0f, 2f, 0f, 2f);
        }
        counter.add(marks).padTop(6f);
        header.add(counter).padRight(18f);

        ImageTextButton close = IconTextButton.create("VOLTAR AO JOGO", game.skin, "Icons8/icons8-fechar-janela-50.png");
        close.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        close.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                hide();
                if (onClose != null) onClose.run();
            }
        });
        header.add(close).width(225f).height(48f);
        return header;
    }

    // =========================================================
    // CAMPO E SELEÇÃO
    // =========================================================

    private Table createPitch() {
        Table panel = ScreenUI.createPanel();
        panel.pad(8f);
        board.refresh(incoming != null ? Integer.valueOf(incomingSlot) : selectedSlot,
            incoming != null ? null : selectedPlayer, substituted);
        for (int i = 0; i < 11; i++) {
            final int slot = i;
            if (board.card(slot) == null) continue;
            final Player player = club.getTacticsMap().get(slot);
            if (player != null && !substituted.contains(player)) {
                drag.source(board.card(slot), player, () -> choose(slot, player));
            }
            drag.target(board.card(slot), () -> clickSlot(slot, club.getTacticsMap().get(slot)));
        }
        panel.add(board).grow().minSize(0f);
        return panel;
    }

    private void choose(Integer slot, Player player) {
        selectedSlot = slot;
        selectedPlayer = player;
        incoming = null;
    }

    private void clickSlot(int slot, Player occupant) {
        if (occupant != null && substituted.contains(occupant)) return;
        if (selectedPlayer != null && selectedSlot == null) {
            propose(slot, selectedPlayer);
        } else if (selectedSlot == null) {
            choose(slot, occupant);
        } else {
            if (selectedSlot != slot) {
                Player moving = selectedPlayer != null ? selectedPlayer : occupant;
                if (moving != null) {
                    club.assignPlayerToSlot(selectedPlayer != null ? slot : selectedSlot, moving);
                    notifyChange();
                }
            }
            choose(null, null);
        }
        refresh();
    }

    private void clickReserve(Player player) {
        if (!canSubstitute() || !player.canPlay()) return;
        if (selectedSlot != null) propose(selectedSlot, player);
        else choose(null, selectedPlayer == player ? null : player);
        refresh();
    }

    private boolean canSubstitute() { return substitutionsUsed < MAX_SUBSTITUTIONS; }

    /** A vaga de um expulso não pode ser preenchida; a de um lesionado, sim. */
    private boolean canEnter(int slot) {
        return canSubstitute() && (club.getTacticsMap().get(slot) != null || injuryReplacementPending);
    }

    private void propose(int slot, Player player) {
        choose(null, null);
        if (!canEnter(slot) || !player.canPlay()) return;
        incoming = player;
        incomingSlot = slot;
    }

    private void confirmSubstitution() {
        Player entering = incoming;
        if (entering == null || !canEnter(incomingSlot)) return;
        Player leaving = club.getTacticsMap().get(incomingSlot);
        if (leaving != null && !substituted.contains(leaving)) substituted.add(leaving);
        if (leaving == null) injuryReplacementPending = false;
        substitutionsUsed++;
        if (onSubstitution != null) onSubstitution.accept(leaving, entering);
        club.assignPlayerToSlot(incomingSlot, entering);
        notifyChange();
        choose(null, null);
        refresh();
    }

    private void notifyChange() { if (onTacticsChanged != null) onTacticsChanged.run(); }

    // =========================================================
    // AÇÃO EM CURSO
    // =========================================================

    private Table createActionPanel() {
        Table panel = ScreenUI.createPanel();
        panel.pad(8f, 14f, 8f, 14f);
        if (incoming != null) {
            Player leaving = club.getTacticsMap().get(incomingSlot);
            if (leaving != null) change(panel, "SAI", leaving, ScreenUI.DANGER);
            change(panel, "ENTRA", incoming, ScreenUI.SUCCESS);
            action(panel, "CONFIRMAR TROCA", true, 220f, this::confirmSubstitution);
            action(panel, "CANCELAR", false, 130f, () -> { choose(null, null); refresh(); });
            return panel;
        }
        String title, hint;
        if (selectedPlayer != null) {
            title = selectedPlayer.getName();
            hint = selectedSlot == null ? "Clique em quem deve sair" : canSubstitute()
                ? "Clique em um titular para inverter ou em um reserva para trocar" : "Clique em outro titular para inverter as posições";
        } else if (selectedSlot != null) {
            title = "Vaga de " + club.getFormation().getPositionSlots().get(selectedSlot);
            hint = injuryReplacementPending ? "Escolha um reserva para o lugar do lesionado"
                : "Clique em um titular para cobrir este espaço";
        } else {
            title = injuryReplacementPending ? "Um lesionado precisa ser substituído" : "Mexa no time";
            hint = canSubstitute() ? "Clique ou arraste para mudar posições e fazer trocas"
                : "As trocas acabaram, mas ainda dá para mudar posições e instruções";
        }
        if (selectedPlayer != null) {
            panel.add(ScreenUI.createBadge(game.skin, selectedPlayer.getPosition(),
                StyleFactory.getPositionColor(selectedPlayer.getPosition()))).width(58f).height(30f).padRight(12f);
        }
        Table info = new Table();
        Label name = ScreenUI.createBoldValue(game.skin, title, StyleFactory.SOFT_YELLOW, Align.left);
        name.setFontScale(ScreenUI.TEXT_HEADING);
        name.setEllipsis(true);
        info.add(name).growX().minWidth(0f).row();
        Label detail = ScreenUI.createSubtitle(game.skin, hint);
        detail.setFontScale(ScreenUI.TEXT_BODY);
        detail.setEllipsis(true);
        info.add(detail).growX().minWidth(0f).padTop(3f);
        panel.add(info).growX().minWidth(0f);
        if (selectedPlayer != null || selectedSlot != null) {
            action(panel, "CANCELAR", false, 130f, () -> { choose(null, null); refresh(); });
        }
        return panel;
    }

    private void change(Table panel, String verb, Player player, Color color) {
        int rating = player.getEffectiveOverallForPosition(club.getFormation().getPositionSlots().get(incomingSlot));
        Table side = new Table();
        side.add(ScreenUI.createBoldValue(game.skin, verb, color, Align.left)).padRight(12f);
        Table copy = new Table();
        Label name = ScreenUI.createBoldValue(game.skin, player.getName(), Color.WHITE, Align.left);
        name.setEllipsis(true);
        copy.add(name).growX().minWidth(0f).row();
        copy.add(ScreenUI.createSubtitle(game.skin, rating + " na posição • condição " + player.getFatigue() + "%")).left().padTop(2f);
        side.add(copy).growX().minWidth(0f);
        panel.add(side).growX().uniformX().minWidth(0f).padRight(10f);
    }

    private void action(Table panel, String text, boolean primary, float width, final Runnable run) {
        TextButton button = primary ? ScreenUI.createPrimaryButton(game.skin, text) : ScreenUI.createSecondaryButton(game.skin, text);
        button.setName("match-tactics-" + text);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { run.run(); }
        });
        panel.add(button).width(width).height(46f).padLeft(10f);
    }

    // =========================================================
    // PAINEL LATERAL
    // =========================================================

    private Table createSidePanel() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(10f, 12f, 10f, 12f);
        Table tabs = new Table();
        for (final String name : match == null ? new String[] {BENCH, INSTRUCTIONS} : new String[] {BENCH, INSTRUCTIONS, ANALYSIS}) {
            TextButton button = ScreenUI.createInteractiveButton(name, game.skin);
            button.setName("match-tab-" + name);
            ScreenUI.setSelected(button, name.equals(tab));
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { tab = name; refresh(); }
            });
            tabs.add(button).growX().uniformX().height(42f).pad(0f, 2f, 0f, 2f);
        }
        panel.add(tabs).growX().padBottom(10f).row();
        if (BENCH.equals(tab)) {
            String slot = selectedSlot == null ? null : club.getFormation().getPositionSlots().get(selectedSlot);
            panel.add(roster.build(sections(), slot, incoming != null ? incoming : selectedPlayer, this::refresh)).grow().minSize(0f);
        } else {
            Table content = INSTRUCTIONS.equals(tab) ? new TacticalInstructions(game.skin, club, 3, this::notifyChange)
                : new TacticalReport(game.skin, club, match.getHomeTeam() == club ? match.getAwayTeam() : match.getHomeTeam());
            ScrollPane scroll = new ScrollPane(content, game.skin);
            scroll.setFadeScrollBars(false);
            scroll.setScrollingDisabled(true, false);
            scroll.setFlickScroll(false);
            panel.add(scroll).grow().minSize(0f);
        }
        return panel;
    }

    private List<LineupRoster.Section> sections() {
        List<Player> available = new ArrayList<>(), out = new ArrayList<>(substituted);
        for (Player player : bench) {
            if (club.getTacticsMap().containsValue(player) || substituted.contains(player)) continue;
            if (player.canPlay()) available.add(player);
            else out.add(player);
        }
        return Arrays.asList(
            new LineupRoster.Section("RESERVAS", canSubstitute() ? "Prontos para entrar" : "Sem trocas restantes", available, canSubstitute()),
            new LineupRoster.Section("FORA DO JOGO", "Não voltam a campo", out, false));
    }

    @Override public boolean remove() {
        board.dispose();
        return super.remove();
    }
}
