package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TransformDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.*;
import io.github.some_example_name.utils.*;
import io.github.some_example_name.utils.TableSort;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Television-style ceremony; animations only reveal the league's single authoritative draw. */
public class DraftLotteryScreen implements Screen {
    private enum Phase { READY, ANTICIPATION, CELEBRATION, COMPLETE }
    private static final Color GOLD = StyleFactory.GOLD;
    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Map<Club, Double> odds = new LinkedHashMap<>();
    private final Map<Club, Double> topFour = new LinkedHashMap<>();
    private final Map<String, Texture> logos = new LinkedHashMap<>();
    private final List<Club> projected = new ArrayList<>();
    /** Os refletores sobrevivem às trocas de quadro, para a luz não recomeçar a cada escolha. */
    private final StageLights lights = new StageLights();
    private List<Club> result = new ArrayList<>();
    private Phase phase = Phase.READY;
    private int revealed;
    private float elapsed;
    private boolean automatic, disposed;
    private Table hero;
    private Table envelope;
    private double ownTopFour;

    public DraftLotteryScreen(Main game, Club club) {
        this.game = game; this.club = club;
        stage = new Stage(new ResponsiveViewport());
        odds.putAll(game.league.getDraftLotteryOdds()); projected.addAll(odds.keySet());
        List<Club> owned = new ArrayList<>();
        for (Club origin : projected) {
            topFour.put(origin, DraftLotteryOdds.topFour(odds, Collections.singleton(origin)));
            if (ownsPick(origin)) owned.add(origin);
        }
        ownTopFour = DraftLotteryOdds.topFour(odds, owned);
        if (game.league.isDraftLotteryCompleted()) {
            result = lotteryOrder(); revealed = result.size(); phase = Phase.COMPLETE;
        }
    }
    @Override public void show() { Gdx.input.setInputProcessor(stage); refresh(); }

    private final TableSort<Club> oddsSort = new TableSort<Club>()
        .column("PROJ.", java.util.Comparator.comparingInt((Club origin) -> projected.indexOf(origin)))
        .column("FRANQUIA / ORIGEM", java.util.Comparator.comparing(Club::getName))
        .column("PICK #1", java.util.Comparator.comparingDouble((Club origin) -> odds.get(origin)))
        .column("TOP 4", java.util.Comparator.comparingDouble((Club origin) -> topFour.get(origin)))
        .column("SAIU", java.util.Comparator.comparingInt((Club origin) -> wasRevealed(origin) ? result.indexOf(origin) : projected.size()))
        .startWith("PROJ.", true);

    // ---------------------------------------------------------------- montagem

    private void refresh() {
        stage.clear(); hero = null; envelope = null;
        Stack root = new Stack(); root.setFillParent(true); stage.addActor(root);
        root.add(new Image(StyleFactory.createBackdrop()));
        Table page = new Table(); page.pad(ScreenUI.PAGE_TOP, 28f, 18f, 28f);
        page.add(ScreenUI.createHeader(game.skin, "LOTERIA DO DRAFT", "OFF SEASON " + game.league.getCurrentSeason()
            + "  •  ORDEM DO DRAFT " + (game.league.getCurrentSeason() + 1))).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(12f).row();
        Table columns = new Table();
        columns.add(probabilities()).width(500f).growY().padRight(14f);
        columns.add(ceremony()).grow().minWidth(0f).padRight(14f);
        columns.add(franchise()).width(380f).growY();
        page.add(columns).grow().minHeight(0f).padBottom(12f).row();
        page.add(board()).growX().padBottom(12f).row();
        page.add(footer()).growX().height(50f);
        root.add(page);
    }

    private Table probabilities() {
        Table panel = ScreenUI.createPanel();
        fillProbabilities(panel);
        return panel;
    }
    /** Só este quadro é refeito ao ordenar, para não interromper a cerimônia. */
    private void fillProbabilities(Table panel) {
        Runnable refresh = () -> fillProbabilities(panel);
        panel.clearChildren(); panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "CHANCES DE CADA FRANQUIA")).left().padBottom(8f).row();
        Table list = new Table(); list.top();
        float[] widths = {62f, 0f, 78f, 72f, 62f};
        String[] titles = {"PROJ.", "FRANQUIA / ORIGEM", "PICK #1", "TOP 4", "SAIU"};
        Table headings = new Table();
        for (int column = 0; column < titles.length; column++) {
            Cell<?> cell = headings.add(oddsSort.header(game.skin, titles[column], column == 1 ? Align.left : Align.center, refresh));
            if (column == 1) cell.growX().left(); else cell.width(widths[column]);
        }
        panel.add(headings).growX().height(30f).padBottom(2f).row();
        List<Club> listed = new ArrayList<>(projected);
        oddsSort.sort(listed);
        for (Club origin : listed) {
            boolean mine = ownsPick(origin), known = wasRevealed(origin);
            Table row = new Table(); row.pad(3f, 0f, 3f, 0f);
            row.background(mine ? StyleFactory.createRoundedPanel(StyleFactory.SELECTED, GOLD) : StyleFactory.createBadge(StyleFactory.SURFACE_RAISED));
            row.add(cell(String.valueOf(projected.indexOf(origin) + 1), mine ? GOLD : StyleFactory.TEXT_MUTED)).width(widths[0]);
            Table identity = new Table();
            identity.add(crest(origin)).size(30f).padRight(7f);
            Label name = text(origin.getName(), "font-bold", ScreenUI.TEXT_CAPTION, mine ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            identity.add(name).growX().minWidth(0f);
            row.add(identity).growX().minWidth(0f);
            row.add(cell(percent(odds.get(origin) / 100d), StyleFactory.TEXT_PRIMARY)).width(widths[2]);
            row.add(cell(percent(topFour.get(origin)), StyleFactory.SOFT_YELLOW)).width(widths[3]);
            row.add(cell(known ? "#" + (result.indexOf(origin) + 1) : "—", known ? GOLD : StyleFactory.TEXT_MUTED)).width(widths[4]);
            // Quem já saiu perde o brilho: a disputa é de quem ficou.
            if (known && phase != Phase.COMPLETE) row.getColor().a = .5f;
            list.add(row).growX().height(40f).padBottom(3f).row();
        }
        if (projected.isEmpty()) list.add(wrapped("Nenhuma franquia elegível nesta temporada.", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED)).growX();
        ScrollPane scroll = scroll(list); scroll.setName("lottery-odds-scroll");
        panel.add(scroll).grow().minHeight(0f).padBottom(8f).row();
        panel.add(wrapped("Quem ficou fora dos playoffs participa. Pior campanha, chance maior. Em dourado, escolhas da sua franquia.",
            ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED)).growX();
    }

    // ---------------------------------------------------------------- palco

    private Table ceremony() {
        Table panel = new Table(); panel.setName("lottery-ceremony");
        panel.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.DARK_GOLD)); panel.pad(3f, 3f, 12f, 3f);
        Stack spotlight = new Stack();
        Table lit = new Table(); lit.setClip(true); lit.add(lights).grow();
        spotlight.add(lit);
        hero = new Table(); hero.setTransform(true); hero.pad(16f, 24f, 10f, 24f);
        if (phase == Phase.COMPLETE) podium();
        else if (phase == Phase.CELEBRATION) winner();
        else suspense();
        spotlight.add(hero);
        panel.add(spotlight).grow().minHeight(0f).row();

        Table controls = new Table(); boolean busy = phase == Phase.ANTICIPATION || phase == Phase.CELEBRATION;
        TextButton next = button(result.isEmpty() ? "INICIAR LOTERIA" : phase == Phase.COMPLETE ? "LOTERIA CONCLUÍDA" : "REVELAR PRÓXIMA", this::revealNext, true);
        next.setName("lottery-next"); next.setDisabled(busy || phase == Phase.COMPLETE);
        controls.add(next).growX().uniformX().height(50f).padRight(10f);
        TextButton auto = button(automatic ? "PAUSAR" : "REVELAR TODAS EM SEQUÊNCIA", () -> {
            automatic = !automatic;
            if (automatic && phase == Phase.READY) revealNext(); else refresh();
        }, false);
        auto.setName("lottery-auto"); auto.setDisabled(phase == Phase.COMPLETE);
        controls.add(auto).growX().uniformX().height(50f);
        panel.add(controls).growX().pad(8f, 14f, 0f, 14f);
        io.github.some_example_name.utils.KeyboardShortcuts.bind(stage, com.badlogic.gdx.Input.Keys.SPACE, next);
        return panel;
    }

    /** Antes de cada escolha: o envelope fechado ou o rolo de escudos de quem ainda disputa. */
    private void suspense() {
        boolean waiting = phase == Phase.ANTICIPATION; int pick = currentPick();
        lights.setTint(StyleFactory.SOFT_YELLOW);
        if (waiting) lights.aim(.5f, .45f); else lights.roam();
        int upcoming = result.isEmpty() ? projected.size() : result.size() - revealed;
        hero.add(text(waiting ? "PICK #" + pick : revealed == 0 ? "O FUTURO COMEÇA AQUI" : "A SEGUIR: PICK #" + upcoming,
            "font-title", waiting ? 1.6f : 1.05f, StyleFactory.SOFT_YELLOW, Align.center)).row();
        hero.add(text(waiting ? pick <= 4 ? "TOP 4 EM JOGO" : "QUEM FICA COM ESTA ESCOLHA?"
            : revealed == 0 ? "A ordem sai de trás para a frente, até a primeira escolha do Draft." : remaining().size() + " franquias ainda disputam as primeiras posições.",
            waiting ? "font-bold" : "default", ScreenUI.TEXT_VALUE, StyleFactory.TEXT_SECONDARY, Align.center)).padTop(4f).row();
        if (waiting && remaining().size() > 1) {
            hero.add(new CrestReel(remaining(), result.get(pick - 1))).growX().height(230f).expandY().row();
        } else {
            envelope = new Table(); envelope.setTransform(true); envelope.add(new Envelope()).size(290f, 178f);
            hero.add(envelope).expandY().row();
        }
        Table contenders = new Table();
        int shown = 0;
        List<Club> left = remaining();
        for (Club origin : left) {
            Table medal = new Table();
            medal.background(ownsPick(origin) ? StyleFactory.createRoundedPanel(StyleFactory.SELECTED, GOLD) : StyleFactory.createBadge(StyleFactory.SURFACE_RAISED));
            medal.add(crest(pickOwner(origin))).size(40f);
            contenders.add(medal).size(52f).pad(3f);
            if (++shown % 12 == 0) contenders.row();
        }
        hero.add(text("AINDA NA DISPUTA", "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.center)).padBottom(4f).row();
        hero.add(contenders);
    }

    private void winner() {
        int pick = currentPick(); Club origin = result.get(pick - 1), owner = pickOwner(origin);
        ClubColors colors = ClubColors.of(owner);
        lights.setTint(colors.accent.cpy().lerp(StyleFactory.SOFT_YELLOW, .4f)); lights.aim(.5f, .5f);
        Label rank = text("PICK #" + pick, "font-title", pick == 1 ? 1.9f : 1.6f, StyleFactory.SOFT_YELLOW, Align.center);
        rank.setName("lottery-pick-title"); hero.add(rank).row();
        hero.add(text(pick == 1 ? "A PRIMEIRA ESCOLHA DO DRAFT!" : pick <= 4 ? "GARANTIU LUGAR NO TOP 4" : "ESCOLHA REVELADA", "font-bold",
            ScreenUI.TEXT_VALUE, GOLD, Align.center)).padTop(2f).row();
        hero.add(crest(owner)).size(pick <= 4 ? 250f : 220f).expandY().row();
        Label name = text(owner.getName().toUpperCase(java.util.Locale.ROOT), "font-title", 1.1f, owner == club ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.center);
        name.setEllipsis(true); hero.add(name).growX().minWidth(0f).row();
        int projection = projected.indexOf(origin) + 1;
        Table detail = new Table();
        detail.add(ScreenUI.createBadge(game.skin, movement(pick, projection), movementColor(pick, projection))).height(30f).padRight(12f);
        detail.add(text("Projetada em #" + projection + (owner == origin ? "" : "  •  via " + origin.getName()), "default", ScreenUI.TEXT_VALUE, StyleFactory.TEXT_SECONDARY, Align.left));
        hero.add(detail).padTop(8f).padBottom(12f);
    }

    /** As três primeiras escolhas no pódio, com a campeã da noite no degrau do meio. */
    private void podium() {
        lights.setTint(StyleFactory.SOFT_YELLOW); lights.aim(.5f, .42f);
        hero.add(text("ORDEM DEFINIDA", "font-title", 1.2f, StyleFactory.SOFT_YELLOW, Align.center)).row();
        Table steps = new Table(); steps.bottom();
        int[] places = {2, 1, 3}; float[] heights = {96f, 140f, 66f};
        for (int index = 0; index < places.length; index++) {
            int place = places[index];
            if (place > result.size()) continue;
            Club owner = pickOwner(result.get(place - 1));
            Table column = new Table(); column.bottom();
            column.add(crest(owner)).size(place == 1 ? 170f : 130f).padBottom(6f).row();
            Label name = text(owner.getName(), "font-bold", ScreenUI.TEXT_VALUE, owner == club ? GOLD : StyleFactory.TEXT_PRIMARY, Align.center);
            name.setEllipsis(true); column.add(name).growX().minWidth(0f).padBottom(8f).row();
            Table step = new Table();
            step.background(StyleFactory.createRoundedPanel(place == 1 ? StyleFactory.ACTION : StyleFactory.SURFACE_ACTIVE, place == 1 ? GOLD : StyleFactory.BORDER_STRONG));
            step.add(text("#" + place, "font-title", place == 1 ? 1.1f : .8f, StyleFactory.TEXT_PRIMARY, Align.center));
            column.add(step).growX().height(heights[index]);
            steps.add(column).growX().uniformX().bottom().pad(0f, 5f, 0f, 5f);
        }
        hero.add(steps).grow().padTop(8f);
    }

    // ---------------------------------------------------------------- sua franquia

    private Table franchise() {
        Table panel = ScreenUI.createPanel(); panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "SUA FRANQUIA")).left().row();
        panel.add(crest(club)).size(150f).padTop(4f).row();
        Label name = text(club.getName().toUpperCase(java.util.Locale.ROOT), "font-title", .66f, StyleFactory.TEXT_PRIMARY, Align.center);
        name.setEllipsis(true); panel.add(name).growX().minWidth(0f).padBottom(12f).row();
        List<Club> origins = new ArrayList<>(); double firstChance = 0d;
        for (Club origin : projected) if (ownsPick(origin)) { origins.add(origin); firstChance += odds.get(origin); }
        Table numbers = new Table();
        numbers.add(ScreenUI.createStatusBox(game.skin, "PICK #1", percent(firstChance / 100d), StyleFactory.SOFT_YELLOW)).growX().uniformX().height(76f).padRight(8f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "TOP 4", percent(ownTopFour), StyleFactory.SOFT_YELLOW)).growX().uniformX().height(76f);
        panel.add(numbers).growX().row();
        fact(panel, "Melhor projeção", origins.isEmpty() ? "Fora da loteria" : "#" + (projected.indexOf(origins.get(0)) + 1));
        fact(panel, "1ª rodada", ownedPicks(1));
        fact(panel, "2ª rodada", ownedPicks(2));
        String[] status = ownStatus(origins);
        Table box = ScreenUI.createSubtlePanel();
        box.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, GOLD));
        Label title = text(status[0], "font-bold", ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.center); title.setWrap(true);
        Label line = text(status[1], "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.center); line.setWrap(true);
        box.add(title).growX().row(); box.add(line).growX().padTop(5f);
        panel.add(box).growX().padTop(14f).row();
        panel.add().expandY();
        return panel;
    }

    // ---------------------------------------------------------------- painel das escolhas

    /** O mural da noite: cada escolha é uma carta fechada até ser revelada. */
    private Table board() {
        Table panel = ScreenUI.createPanel(); panel.setName("lottery-board"); panel.pad(8f, 10f, 8f, 10f);
        int size = projected.size(), rows = size > 12 ? 2 : 1, perRow = Math.max(1, (size + rows - 1) / rows);
        for (int index = 0; index < size; index++) {
            panel.add(card(index, rows > 1)).growX().uniformX().minWidth(0f).height(rows > 1 ? 92f : 132f).pad(3f);
            if ((index + 1) % perRow == 0) panel.row();
        }
        return panel;
    }

    private Table card(int index, boolean compact) {
        boolean known = isKnown(index), drawing = phase == Phase.ANTICIPATION && index == currentPick() - 1;
        Club origin = known ? result.get(index) : null;
        boolean mine = known && ownsPick(origin), fresh = phase == Phase.CELEBRATION && index == currentPick() - 1;
        Table card = new Table(); card.pad(5f, 6f, 5f, 6f);
        card.background(StyleFactory.createRoundedPanel(mine || drawing ? StyleFactory.SELECTED : known ? StyleFactory.SURFACE_ACTIVE : StyleFactory.SURFACE_DEEP,
            mine || drawing || fresh ? GOLD : known ? StyleFactory.BORDER_STRONG : StyleFactory.TRACK));
        Table head = new Table();
        head.add(text("#" + (index + 1), "font-heading", compact ? .7f : .85f, known || drawing ? GOLD : StyleFactory.TEXT_MUTED, Align.left)).left().expandX();
        if (known) {
            int projection = projected.indexOf(origin) + 1;
            int change = projection - (index + 1);
            head.add(text(change > 0 ? "▲ " + change : change < 0 ? "▼ " + -change : "=", "font-bold", ScreenUI.TEXT_CAPTION, movementColor(index + 1, projection), Align.right)).right();
        }
        card.add(head).growX().row();
        if (known) {
            card.add(crest(pickOwner(origin))).size(compact ? 34f : 58f).expandY().row();
            Label name = text(pickOwner(origin).getName(), "font-bold", ScreenUI.TEXT_CAPTION, mine ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_PRIMARY, Align.center);
            name.setEllipsis(true); card.add(name).growX().minWidth(0f);
        } else {
            card.add(new Envelope()).size(compact ? 44f : 66f, compact ? 28f : 42f).expandY().padBottom(compact ? 6f : 14f);
        }
        return card;
    }

    private Table footer() {
        Table table = new Table();
        table.add(button("VOLTAR À OFF SEASON", () -> game.setScreen(new OffSeasonScreen(game, club)), false)).width(290f).height(48f).padRight(16f);
        table.add(text(phase == Phase.COMPLETE ? "Próxima etapa: workouts, de 2 a 19 de dezembro." : "Os classificados aos playoffs escolhem depois das posições sorteadas.",
            "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.left)).left().expandX();
        TextButton skip = button("PULAR ANIMAÇÕES", this::skip, false); skip.setName("lottery-skip"); skip.setDisabled(phase == Phase.COMPLETE);
        table.add(skip).width(240f).height(48f).padRight(10f);
        table.add(button("REGRAS", () -> LeagueRulesDialog.show(stage, game), false)).width(140f).height(48f); return table;
    }

    // ---------------------------------------------------------------- roteiro

    private void revealNext() {
        if (phase != Phase.READY || !ensureResult()) return;
        if (revealed >= result.size()) { phase = Phase.COMPLETE; refresh(); return; }
        phase = Phase.ANTICIPATION; elapsed = 0; refresh();
    }
    private boolean ensureResult() {
        if (!result.isEmpty()) return true;
        try { game.league.runDraftLottery(); game.requestAutosave(); result = lotteryOrder(); return true; }
        catch (IllegalStateException error) {
            automatic = false; Dialog dialog = new GameDialog("LOTERIA INDISPONÍVEL", game.skin);
            dialog.text(error.getMessage()); dialog.button("VOLTAR"); dialog.show(stage); return false;
        }
    }
    private List<Club> lotteryOrder() {
        List<Club> order = new ArrayList<>();
        for (Club origin : game.league.getDraftLotteryOrder()) if (projected.contains(origin)) order.add(origin); return order;
    }
    private void skip() {
        if (!ensureResult()) return;
        revealed = result.size(); automatic = false; phase = Phase.COMPLETE; elapsed = 0; refresh();
    }
    private int currentPick() { return phase == Phase.ANTICIPATION ? result.size() - revealed : Math.max(1, result.size() - revealed + 1); }
    private boolean isKnown(int index) { return index >= 0 && !result.isEmpty() && index >= result.size() - revealed; }
    private boolean wasRevealed(Club origin) { return !result.isEmpty() && isKnown(result.indexOf(origin)); }
    private List<Club> remaining() {
        List<Club> clubs = new ArrayList<>();
        for (Club origin : projected) if (!wasRevealed(origin)) clubs.add(origin);
        return clubs;
    }
    /** Título e explicação da situação da franquia do usuário. */
    private String[] ownStatus(List<Club> origins) {
        if (origins.isEmpty()) return new String[] {"SEM ESCOLHA NA LOTERIA", "Suas escolhas seguem a ordem da campanha."};
        List<String> known = new ArrayList<>(); int remaining = 0;
        for (Club origin : origins) { if (wasRevealed(origin)) known.add("#" + (result.indexOf(origin) + 1)); else remaining++; }
        int closed = result.size() - revealed;
        if (remaining > 0 && !result.isEmpty() && closed <= 4) return new String[] {"TOP " + Math.max(1, closed) + " GARANTIDO!", "Sua franquia continua na disputa."};
        if (remaining > 0) return new String[] {known.isEmpty() ? "AINDA NA DISPUTA" : "JÁ SAIU: " + String.join(", ", known),
            result.isEmpty() ? "Quanto mais tarde seu envelope abrir, melhor a escolha." : "O top 4 ainda é possível."};
        int best = projected.size();
        for (Club origin : origins) best = Math.min(best, projected.indexOf(origin) - result.indexOf(origin));
        return new String[] {(known.size() == 1 ? "SUA ESCOLHA: " : "SUAS ESCOLHAS: ") + String.join(", ", known),
            origins.size() > 1 ? "Destino definido para o próximo Draft." : best > 0 ? "A sorte ajudou: subiu " + best + (best == 1 ? " posição." : " posições.")
                : best < 0 ? "Caiu " + -best + (best == -1 ? " posição" : " posições") + " em relação à projeção." : "Ficou exatamente onde a campanha indicava."};
    }
    private String ownedPicks(int round) {
        List<Integer> known = new ArrayList<>(); int unknown = 0;
        for (Club holder : game.league.getClubs()) for (DraftPick pick : holder.getDraftPicks()) {
            if (pick.getRound() != round || pick.getCurrentOwner() != club || pick.getYear() != game.league.getCurrentSeason() + 1) continue;
            int position = phase == Phase.COMPLETE ? game.league.getDraftLotteryOrder().indexOf(pick.getOriginalOwner()) : result.indexOf(pick.getOriginalOwner());
            if (position >= 0 && (phase == Phase.COMPLETE || isKnown(position))) known.add(position + 1 + (round - 1) * DraftOrderService.picksPerRound(game.league, pick.getYear()));
            else unknown++;
        }
        Collections.sort(known); List<String> labels = new ArrayList<>();
        for (int i = 0; i < Math.min(3, known.size()); i++) labels.add("#" + known.get(i));
        if (known.size() > 3) labels.add("+" + (known.size() - 3));
        if (unknown > 0) labels.add(unknown + " a definir");
        return labels.isEmpty() ? "nenhuma" : String.join(", ", labels);
    }
    private Club pickOwner(Club origin) {
        for (Club holder : game.league.getClubs()) for (DraftPick pick : holder.getDraftPicks())
            if (pick.getYear() == game.league.getCurrentSeason() + 1 && pick.getRound() == 1 && pick.getOriginalOwner() == origin) return pick.getCurrentOwner();
        return origin;
    }
    private boolean ownsPick(Club origin) { return pickOwner(origin) == club; }
    private Label cell(String text, Color color) { return text(text, "font-bold", ScreenUI.TEXT_CAPTION, color, Align.center); }
    private Label text(String value, String style, float scale, Color color, int align) {
        Label label = new Label(value, game.skin, style); label.setFontScale(scale); label.setColor(color); label.setAlignment(align); return label;
    }
    private Label wrapped(String text, float scale, Color color) { Label label = text(text, "default", scale, color, Align.left); label.setWrap(true); return label; }
    private ScrollPane scroll(Table content) { ScrollPane scroll = new ScrollPane(content, game.skin); scroll.setScrollingDisabled(true, false); scroll.setFadeScrollBars(false); return scroll; }
    private void fact(Table facts, String name, String value) {
        Table row = new Table(); row.add(text(name, "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.left)).expandX().left();
        row.add(text(value, "font-bold", ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.right)).right(); facts.add(row).growX().padTop(12f).row();
    }
    private TextButton button(String title, Runnable action, boolean primary) {
        TextButton button = primary ? ScreenUI.createPrimaryButton(game.skin, title) : ScreenUI.createInteractiveButton(title, game.skin); button.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        button.addListener(new ChangeListener() { @Override public void changed(ChangeEvent event, Actor actor) { if (!button.isDisabled()) action.run(); } }); return button;
    }
    private Texture crestTexture(Club team) {
        String path = team.getLogoPath();
        if (path == null || !Gdx.files.internal(path).exists()) path = "logo.png";
        return logos.computeIfAbsent(path, ClubLogoAssets::load);
    }
    private Actor crest(Club team) { Image image = new Image(crestTexture(team)); image.setScaling(Scaling.fit); return image; }
    private static String percent(double chance) { return String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f%%", chance * 100); }
    private static String movement(int actual, int projection) { int delta = projection - actual; return delta > 0 ? "SUBIU " + delta : delta < 0 ? "CAIU " + -delta : "MANTEVE"; }
    private static Color movementColor(int actual, int projection) { return actual < projection ? ScreenUI.SUCCESS : actual > projection ? ScreenUI.DANGER : StyleFactory.BORDER_STRONG; }

    private float suspenseTime() {
        int pick = currentPick();
        return !Motion.isEnabled() ? .3f : pick == 1 ? 4.2f : pick <= 4 ? 3.8f : 1.9f;
    }

    @Override public void render(float delta) {
        float dt = Math.min(.1f, delta); elapsed += dt;
        if (phase == Phase.ANTICIPATION) {
            if (envelope != null && Motion.isEnabled()) {
                envelope.setOrigin(Align.center); envelope.setRotation(MathUtils.sin(elapsed * 10f) * 2.5f);
                envelope.setScale(1f + .05f * MathUtils.sin(elapsed * 5f));
            }
            if (elapsed >= suspenseTime()) { revealed++; phase = Phase.CELEBRATION; elapsed = 0f; refresh(); celebrate(); }
        } else if (phase == Phase.CELEBRATION) {
            float duration = currentPick() == 1 ? 3.8f : currentPick() <= 4 ? 2.7f : 1.2f;
            if (elapsed >= duration) {
                phase = revealed == result.size() ? Phase.COMPLETE : Phase.READY; elapsed = 0f;
                if (phase == Phase.COMPLETE) automatic = false;
                refresh();
                if (automatic && phase == Phase.READY) revealNext();
            }
        }
        if (hero != null && Motion.isEnabled()) {
            boolean celebration = phase == Phase.CELEBRATION;
            hero.setOrigin(Align.center);
            hero.setScale(celebration ? 1f + .10f * (float) Math.exp(-elapsed * 5f) * MathUtils.cos(elapsed * 11f) : 1f);
            hero.getColor().a = celebration ? Math.min(1f, .2f + elapsed * 5f) : 1f;
        }
        Gdx.gl.glClearColor(.015f, .04f, .025f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(dt); stage.draw();
    }

    /** Papel picado nas cores do clube, só quando a noite pede. */
    private void celebrate() {
        int pick = currentPick(); Club owner = pickOwner(result.get(pick - 1));
        boolean special = pick <= 3 || owner == club;
        Motion.play(game, pick == 1 || owner == club ? GameAudio.Cue.GOAL : special ? GameAudio.Cue.ACHIEVEMENT : GameAudio.Cue.STAMP);
        if (!special || !Motion.isEnabled()) return;
        ClubColors colors = ClubColors.of(owner);
        ConfettiBurst burst = new ConfettiBurst(pick == 1 ? 220 : 110, 900f, colors.shirt, colors.trim, StyleFactory.GOLD, StyleFactory.SOFT_YELLOW);
        burst.setPosition(stage.getWidth() / 2f - 450f + 60f, 300f);
        stage.addActor(burst);
    }

    /** Envelope lacrado, desenhado para servir grande no palco e pequeno no mural. */
    private static class Envelope extends Actor {
        private final Drawable paper = StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD);
        private final TransformDrawable fold = (TransformDrawable) StyleFactory.createSolid(StyleFactory.DARK_GOLD);
        private final Drawable seal = StyleFactory.createBadge(StyleFactory.GOLD);
        Envelope() { setTouchable(Touchable.disabled); }
        @Override public void draw(Batch batch, float parentAlpha) {
            float x = getX(), y = getY(), w = getWidth(), h = getHeight(), line = Math.max(1.5f, w * .009f);
            batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
            paper.draw(batch, x, y, w, h);
            float reach = (float) Math.sqrt(w * w * .25f + h * h * .25f) - w * .05f, angle = MathUtils.atan2(h * .5f, w * .5f) * MathUtils.radiansToDegrees;
            fold.draw(batch, x + w * .02f, y + h * .97f, 0f, line / 2f, reach, line, 1f, 1f, -angle);
            fold.draw(batch, x + w * .98f, y + h * .97f, 0f, line / 2f, reach, line, 1f, 1f, 180f + angle);
            float size = h * .30f;
            seal.draw(batch, x + (w - size) / 2f, y + h * .5f - size * .55f, size, size);
            batch.setColor(Color.WHITE);
        }
    }

    /** Escudos em disputa correndo em roleta; ela para exatamente em quem ficou com a escolha. */
    private final class CrestReel extends Actor {
        private final List<Club> clubs;
        private final float stop;
        private final Drawable frame = StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD);
        CrestReel(List<Club> clubs, Club chosen) {
            this.clubs = clubs;
            int turns = Math.max(1, Math.round(currentPick() <= 4 ? 30f / clubs.size() : 16f / clubs.size()));
            stop = turns * clubs.size() + clubs.indexOf(chosen);
            setTouchable(Touchable.disabled);
        }
        @Override public void draw(Batch batch, float parentAlpha) {
            float time = Math.min(1f, elapsed / (suspenseTime() * .94f));
            float place = Motion.isEnabled() ? stop * com.badlogic.gdx.math.Interpolation.pow3Out.apply(time) : 0f;
            float cx = getX() + getWidth() / 2f, cy = getY() + getHeight() / 2f, gap = 168f, alpha = parentAlpha * getColor().a;
            batch.setColor(1f, 1f, 1f, alpha * .85f);
            frame.draw(batch, cx - 98f, cy - 98f, 196f, 196f);
            int first = MathUtils.floor(place) - 2;
            for (int index = first; index <= first + 5; index++) {
                float distance = index - place, near = Math.max(0f, 1f - Math.abs(distance) / 2.4f);
                if (near <= 0f) continue;
                float size = 92f + 78f * Math.max(0f, 1f - Math.abs(distance));
                batch.setColor(1f, 1f, 1f, alpha * near);
                batch.draw(crestTexture(pickOwner(clubs.get(Math.floorMod(index, clubs.size())))), cx + distance * gap - size / 2f, cy - size / 2f, size, size);
            }
            batch.setColor(Color.WHITE);
        }
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { automatic = false; }
    @Override public void dispose() { if (disposed) return; disposed = true; stage.dispose(); for (Texture logo : logos.values()) logo.dispose(); }
}
