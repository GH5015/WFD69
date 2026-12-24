package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.MoveToAction;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Campo com o time escalado, igual na tela de táticas e dentro da partida.
 * O mesmo campo sobrevive às atualizações para os atletas deslizarem até a
 * nova posição quando a formação muda.
 */
final class TacticalBoard extends WidgetGroup implements Disposable {
    interface SlotListener { void slotClicked(int slot, Player player); }

    private static final float CARD_WIDTH = 152f;
    private static final float CARD_HEIGHT = 112f;
    /** Do gol ao ataque; laterais e pontas dividem a linha com um pequeno desvio. */
    private static final String[][] LINES = {
        {"GK"}, {"CB", "LB", "RB", "SW", "LWB", "RWB"}, {"CDM"}, {"CM", "LM", "RM"}, {"CAM"}, {"ST", "CF", "LW", "RW"}
    };

    private final Skin skin;
    private final Club club;
    private final SlotListener listener;
    private final Texture jerseyTexture;
    private final Drawable jersey;
    private final Table[] cards = new Table[11];
    private final Map<Player, Vector2> shown = new HashMap<>();
    private Texture pitch;
    private boolean placed;
    private float placedWidth, placedHeight;

    TacticalBoard(Skin skin, Club club, SlotListener listener) {
        this.skin = skin;
        this.club = club;
        this.listener = listener;
        jerseyTexture = ClubUniformAssets.load(ClubUniformAssets.forClub(club));
        jersey = ClubUniformAssets.drawable(jerseyTexture);
        setTouchable(Touchable.childrenOnly);
    }

    /**
     * @param selectedSlot espaço escolhido, ou null
     * @param candidate atleta escolhido: cada espaço passa a mostrar quanto ele renderia ali
     * @param locked atletas que já não podem ser mexidos
     */
    void refresh(Integer selectedSlot, Player candidate, Collection<Player> locked) {
        for (Actor card : cards) if (card != null && card.getUserObject() instanceof Player) {
            shown.put((Player) card.getUserObject(), new Vector2(card.getX(), card.getY()));
        }
        clearChildren();
        java.util.Arrays.fill(cards, null);
        Formation formation = club.getFormation();
        if (formation == null) return;
        List<String> slots = formation.getPositionSlots();
        for (int i = 0; i < Math.min(11, slots.size()); i++) {
            cards[i] = card(i, slots.get(i), club.getTacticsMap().get(i), selectedSlot, candidate, locked);
            addActor(cards[i]);
        }
        placed = false;
        invalidate();
    }

    Actor card(int slot) { return cards[slot]; }

    private Table card(final int slot, String position, final Player player, Integer selectedSlot, Player candidate,
                       Collection<Player> locked) {
        final boolean selected = selectedSlot != null && selectedSlot == slot;
        boolean blocked = player != null && (locked.contains(player) || !player.canPlay());
        final Table card = new Table();
        card.setName("board-slot-" + slot);
        card.setUserObject(player);
        card.setTouchable(Touchable.enabled);
        card.setTransform(true);
        card.setSize(CARD_WIDTH, CARD_HEIGHT);
        card.setOrigin(Align.center);

        Player rated = candidate != null && !selected ? candidate : player;
        int rating = rated == null ? 0 : rated.getEffectiveOverallForPosition(position);
        Color fit = rated == null ? StyleFactory.TEXT_MUTED : fitColor(rated, rating);

        Table top = new Table();
        top.add(ScreenUI.createBadge(skin, position, StyleFactory.getPositionColor(position))).width(48f).height(24f).bottom().padBottom(4f);
        Image shirt = new Image(jersey);
        shirt.setScaling(Scaling.fit);
        shirt.getColor().a = player == null ? .30f : 1f;
        top.add(shirt).size(68f).padLeft(-4f).padRight(-4f);
        if (rated != null) {
            Table chip = new Table();
            chip.background(StyleFactory.createBadge(StyleFactory.SURFACE_DEEP));
            Label value = ScreenUI.createBoldValue(skin, String.valueOf(rating), fit, Align.center);
            chip.add(value);
            top.add(chip).width(48f).height(28f).bottom().padBottom(2f);
        } else {
            top.add().width(48f);
        }
        card.add(top).height(66f).row();

        Color border = selected ? StyleFactory.PLAYOFF_GOLD : candidate != null ? fit : StyleFactory.BORDER_STRONG;
        Table plate = new Table();
        plate.background(StyleFactory.createRoundedPanel(
            blocked ? StyleFactory.DANGER_SURFACE : selected ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP, border));
        plate.pad(4f, 8f, 5f, 8f);
        Label name = ScreenUI.createBoldValue(skin, player == null ? "VAGA" : player.getName(),
            player == null ? StyleFactory.TEXT_MUTED : blocked ? ScreenUI.DANGER : Color.WHITE, Align.center);
        name.setFontScale(ScreenUI.TEXT_BODY);
        name.setEllipsis(true);
        plate.add(name).growX().minWidth(0f).row();
        if (player != null) plate.add(conditionBar(player.getFatigue())).growX().height(5f).padTop(3f);
        card.add(plate).width(CARD_WIDTH).height(44f);

        if (selected && Motion.isEnabled()) {
            card.addAction(Actions.forever(Actions.sequence(
                Actions.scaleTo(1.05f, 1.05f, .45f, Interpolation.sine), Actions.scaleTo(1f, 1f, .45f, Interpolation.sine))));
        }
        card.addListener(new InputListener() {
            @Override public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                if (!selected) card.addAction(Actions.scaleTo(1.06f, 1.06f, .10f));
            }
            @Override public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
                if (!selected) card.addAction(Actions.scaleTo(1f, 1f, .10f));
            }
        });
        card.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { listener.slotClicked(slot, player); }
        });
        return card;
    }

    /** Verde na posição natural, amarelo adaptado, laranja improvisado. */
    static Color fitColor(Player player, int effective) {
        int loss = player.getOverall() - effective;
        return loss <= 1 ? ScreenUI.SUCCESS : loss <= 5 ? StyleFactory.SOFT_YELLOW : ScreenUI.WARNING;
    }

    static Color conditionColor(float condition) {
        return condition >= 70f ? ScreenUI.SUCCESS : condition >= 40f ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    private static Actor conditionBar(final float condition) {
        final Drawable track = StyleFactory.createSolid(StyleFactory.TRACK);
        final Drawable fill = StyleFactory.createSolid(conditionColor(condition));
        return new Actor() {
            @Override public void draw(Batch batch, float parentAlpha) {
                batch.setColor(1f, 1f, 1f, parentAlpha);
                track.draw(batch, getX(), getY(), getWidth(), getHeight());
                fill.draw(batch, getX(), getY(), getWidth() * Math.max(0f, Math.min(100f, condition)) / 100f, getHeight());
            }
        };
    }

    // =========================================================
    // POSIÇÕES
    // =========================================================

    /** Centro de cada espaço, em fração da largura e da altura do campo. */
    static Vector2[] positions(List<String> slots) {
        int count = Math.min(11, slots.size());
        List<List<Integer>> lines = new ArrayList<>();
        for (String[] names : LINES) {
            List<Integer> line = new ArrayList<>();
            for (int i = 0; i < count; i++) if (java.util.Arrays.asList(names).contains(slots.get(i))) line.add(i);
            if (!line.isEmpty()) lines.add(line);
        }
        Vector2[] result = new Vector2[count];
        for (int row = 0; row < lines.size(); row++) {
            float y = lines.size() == 1 ? .5f : row / (float) (lines.size() - 1);
            List<Integer> central = new ArrayList<>();
            boolean wide = false;
            for (int slot : lines.get(row)) {
                String position = slots.get(slot);
                boolean left = position.startsWith("L"), right = position.startsWith("R");
                if (!left && !right) { central.add(slot); continue; }
                wide = true;
                float shift = position.endsWith("WB") ? .06f : position.endsWith("W") ? -.05f : 0f;
                result[slot] = new Vector2(left ? .10f : .90f, y + shift);
            }
            float gap = wide ? Math.min(.26f, .60f / Math.max(1, central.size())) : .27f;
            for (int i = 0; i < central.size(); i++) {
                result[central.get(i)] = new Vector2(.5f + (i - (central.size() - 1) / 2f) * gap, y);
            }
        }
        for (int i = 0; i < count; i++) if (result[i] == null) result[i] = new Vector2(.5f, .5f);
        return result;
    }

    @Override public void layout() {
        if (club.getFormation() == null) return;
        Vector2[] centers = positions(club.getFormation().getPositionSlots());
        float marginX = 26f, marginY = 12f;
        // Só desliza dentro do mesmo campo; ao abrir ou redimensionar vai direto ao lugar.
        boolean resized = placedWidth != getWidth() || placedHeight != getHeight();
        for (int i = 0; i < centers.length && cards[i] != null; i++) {
            float x = Math.round(marginX + centers[i].x * (getWidth() - marginX * 2f) - CARD_WIDTH / 2f);
            float y = Math.round(marginY + centers[i].y * (getHeight() - marginY * 2f - CARD_HEIGHT));
            x = Math.max(4f, Math.min(getWidth() - CARD_WIDTH - 4f, x));
            Vector2 before = placed || resized ? null : shown.get(cards[i].getUserObject());
            if (before != null && Motion.isEnabled() && !before.epsilonEquals(x, y, 1f)) {
                cards[i].setPosition(before.x, before.y);
                cards[i].addAction(Actions.moveTo(x, y, .35f, Interpolation.smooth));
            } else if (!placed || resized) {
                for (Action action : cards[i].getActions().toArray(Action.class)) if (action instanceof MoveToAction) cards[i].removeAction(action);
                cards[i].setPosition(x, y);
            }
        }
        placed = true;
        placedWidth = getWidth();
        placedHeight = getHeight();
        shown.clear();
    }

    @Override public float getPrefWidth() { return 900f; }
    @Override public float getPrefHeight() { return 780f; }
    @Override public float getMinWidth() { return 0f; }
    @Override public float getMinHeight() { return 0f; }

    // =========================================================
    // GRAMADO
    // =========================================================

    @Override public void draw(Batch batch, float parentAlpha) {
        int width = Math.round(getWidth()), height = Math.round(getHeight());
        if (width > 0 && height > 0 && (pitch == null || Math.abs(pitch.getWidth() - width) > 1 || Math.abs(pitch.getHeight() - height) > 1)) {
            if (pitch != null) pitch.dispose();
            pitch = createPitch(width, height);
        }
        validate();
        if (pitch != null) {
            batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
            batch.draw(pitch, getX(), getY(), getWidth(), getHeight());
        }
        super.draw(batch, parentAlpha);
    }

    /** Desenhado no tamanho exato do painel, para o círculo não virar elipse. */
    private static Texture createPitch(int width, int height) {
        Pixmap grass = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        grass.setBlending(Pixmap.Blending.None);
        Color light = Color.valueOf("2B5A3C"), dark = Color.valueOf("264F35"), line = Color.valueOf("8FB39B");
        int bands = 12;
        for (int y = 0; y < height; y++) {
            Color base = y * bands / height % 2 == 0 ? light : dark;
            // Bordas um pouco mais escuras concentram o olhar no centro.
            float edgeY = Math.abs(y / (float) height - .5f) * 2f;
            for (int x = 0; x < width; x++) {
                float edgeX = Math.abs(x / (float) width - .5f) * 2f;
                float shade = 1f - .20f * Math.max(edgeX * edgeX * edgeX, edgeY * edgeY * edgeY);
                grass.drawPixel(x, y, Color.rgba8888(base.r * shade, base.g * shade, base.b * shade, 1f));
            }
        }
        grass.setColor(line);
        int margin = 14, middle = height / 2, center = width / 2;
        box(grass, margin, margin, width - margin * 2, height - margin * 2);
        grass.fillRectangle(margin, middle - 1, width - margin * 2, 2);
        int radius = Math.round(Math.min(width, height) * .115f);
        ring(grass, center, middle, radius, 0, height);
        grass.fillCircle(center, middle, 4);
        int areaWidth = Math.round(width * .46f), areaHeight = Math.round(height * .15f);
        int goalWidth = Math.round(width * .20f), goalHeight = Math.round(height * .055f);
        for (int side = 0; side < 2; side++) {
            int areaY = side == 0 ? margin : height - margin - areaHeight;
            box(grass, center - areaWidth / 2, areaY, areaWidth, areaHeight);
            box(grass, center - goalWidth / 2, side == 0 ? margin : height - margin - goalHeight, goalWidth, goalHeight);
            int spot = side == 0 ? margin + areaHeight * 7 / 10 : height - margin - areaHeight * 7 / 10;
            grass.fillCircle(center, spot, 4);
            ring(grass, center, spot, radius * 4 / 5, side == 0 ? margin + areaHeight : 0, side == 0 ? height : areaY);
        }
        Texture texture = new Texture(grass);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        grass.dispose();
        return texture;
    }

    private static void box(Pixmap target, int x, int y, int width, int height) {
        target.fillRectangle(x, y, width, 2);
        target.fillRectangle(x, y + height - 2, width, 2);
        target.fillRectangle(x, y, 2, height);
        target.fillRectangle(x + width - 2, y, 2, height);
    }

    /** Circunferência de traço suave, só entre as linhas informadas. */
    private static void ring(Pixmap target, int centerX, int centerY, int radius, int fromY, int toY) {
        Color line = Color.valueOf("8FB39B"), below = new Color();
        for (int y = Math.max(fromY, centerY - radius - 2); y < Math.min(toY, centerY + radius + 3); y++) {
            for (int x = centerX - radius - 2; x <= centerX + radius + 2; x++) {
                float distance = Math.abs((float) Math.sqrt((x - centerX) * (x - centerX) + (y - centerY) * (y - centerY)) - radius);
                float cover = Math.min(1f, 1.5f - distance);
                if (cover <= 0f) continue;
                Color.rgba8888ToColor(below, target.getPixel(x, y));
                target.drawPixel(x, y, Color.rgba8888(below.lerp(line, cover)));
            }
        }
    }

    @Override public void dispose() {
        jerseyTexture.dispose();
        if (pitch != null) pitch.dispose();
        pitch = null;
    }

    // =========================================================
    // FORÇA DOS SETORES
    // =========================================================

    /** Média do setor já com improvisos e cansaço; 0 se ninguém o ocupa. */
    static int sector(Club club, String pattern) {
        int total = 0, players = 0;
        Formation formation = club.getFormation();
        Map<Integer, Player> map = club.getTacticsMap();
        if (formation != null && !map.isEmpty()) {
            List<String> slots = formation.getPositionSlots();
            for (Map.Entry<Integer, Player> entry : map.entrySet()) {
                if (entry.getValue() == null || entry.getKey() >= slots.size() || !slots.get(entry.getKey()).matches(pattern)) continue;
                total += entry.getValue().getEffectiveOverallForPosition(slots.get(entry.getKey()));
                players++;
            }
        } else {
            for (Player player : club.getStartingXI() == null ? Collections.<Player>emptyList() : club.getStartingXI()) {
                if (player == null || !player.getPosition().matches(pattern)) continue;
                total += player.getEffectiveOverall();
                players++;
            }
        }
        return players == 0 ? 0 : Math.round(total / (float) players);
    }

    static final String GOALKEEPER = "GK", DEFENSE = "CB|LB|RB|SW|LWB|RWB", MIDFIELD = "CDM|CM|CAM|LM|RM", ATTACK = "ST|CF|LW|RW";
}
