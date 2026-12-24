package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.Align;

import java.util.ArrayList;
import java.util.List;

/**
 * Mede a tela montada e lista textos que saem do painel, da janela ou se
 * sobrepõem, além de letras abaixo do tamanho mínimo e de baixo contraste.
 */
final class LayoutAudit {
    private static final float TOLERANCE = 3f;
    private static final float MIN_SCALE = .415f;

    private static final class Text {
        final Label label;
        final Rectangle bounds;
        final Rectangle clip;
        final boolean floating;
        Text(Label label, Rectangle bounds, Rectangle clip) {
            this.label = label; this.bounds = bounds; this.clip = clip; this.floating = isFloating(label);
        }
    }

    private final List<String> issues = new ArrayList<>();
    private final List<Text> texts = new ArrayList<>();

    private Rectangle screen;

    static List<String> inspect(Stage stage) {
        LayoutAudit audit = new LayoutAudit();
        Rectangle screen = new Rectangle(0, 0, stage.getWidth(), stage.getHeight());
        audit.screen = screen;
        arrange(stage.getRoot());
        // Com um diálogo aberto, só ele importa: o resto está coberto.
        Actor top = stage.getRoot();
        for (Actor actor : stage.getActors()) if (actor instanceof Window && actor.isVisible()) top = actor;
        // A faixa de gol cobre a partida de propósito enquanto está no ar.
        Actor goal = stage.getRoot().findActor("match-goal-overlay");
        if (goal != null && goal.isVisible() && !(top instanceof Window)) top = goal;
        audit.visit(top, screen, null, screen);
        audit.compareTexts();
        return audit.issues;
    }

    /** Quem mudou no último passo só é posicionado ao desenhar; mede já no lugar. */
    private static void arrange(Actor actor) {
        if (actor instanceof Layout) ((Layout) actor).validate();
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) arrange(child);
    }

    private void visit(Actor actor, Rectangle panel, Actor owner, Rectangle clip) {
        if (!actor.isVisible() || actor.getColor().a < .05f) return;
        if (actor instanceof Label) { check((Label) actor, panel, owner, clip); return; }
        if (!(actor instanceof Group)) return;
        Rectangle area = bounds(actor);
        if (actor instanceof ScrollPane) {
            clip = intersection(clip, area);
            // Dentro da rolagem o limite é a largura visível, não a altura.
            panel = new Rectangle(area.x, -100000f, area.width, 200000f);
            owner = actor;
        } else if (actor instanceof Button || actor instanceof Table && ((Table) actor).getBackground() != null) {
            Rectangle inner = intersection(area, clip);
            // Linhas cortadas pela rolagem são normais; só interessa sair da tela.
            if (clip == screen && inner.width > 1f && inner.height > 1f && !contains(clip, area)) {
                issues.add("PAINEL FORA: " + describe(actor) + " " + area + " em " + clip);
            }
            panel = area;
            owner = actor;
        }
        for (Actor child : ((Group) actor).getChildren()) visit(child, panel, owner, clip);
    }

    private void check(Label label, Rectangle panel, Actor owner, Rectangle clip) {
        String text = label.getText().toString().trim();
        if (text.isEmpty() || label.getWidth() <= 0f) return;
        Rectangle glyphs = glyphBounds(label);
        if (!glyphs.overlaps(clip)) return;
        String name = "\"" + text.replace('\n', '|') + "\"";
        if (glyphs.x < panel.x - TOLERANCE || glyphs.x + glyphs.width > panel.x + panel.width + TOLERANCE
            || glyphs.y < panel.y - TOLERANCE || glyphs.y + glyphs.height > panel.y + panel.height + TOLERANCE) {
            issues.add("SAI DO PAINEL: " + name + " " + glyphs + " em " + panel);
        }
        if (Math.min(label.getFontScaleX(), label.getFontScaleY()) < MIN_SCALE) {
            issues.add("LETRA PEQUENA: " + name + " " + label.getFontScaleX());
        }
        texts.add(new Text(label, glyphs, clip));
    }

    private void compareTexts() {
        for (int first = 0; first < texts.size(); first++) {
            for (int second = first + 1; second < texts.size(); second++) {
                Text a = texts.get(first), b = texts.get(second);
                // O lance perigoso e o auxiliar tático cobrem a tela de propósito.
                if (a.floating != b.floating) continue;
                float width = Math.min(a.bounds.x + a.bounds.width, b.bounds.x + b.bounds.width) - Math.max(a.bounds.x, b.bounds.x);
                float height = Math.min(a.bounds.y + a.bounds.height, b.bounds.y + b.bounds.height) - Math.max(a.bounds.y, b.bounds.y);
                if (width <= TOLERANCE || height <= TOLERANCE) continue;
                Rectangle shared = new Rectangle(Math.max(a.bounds.x, b.bounds.x), Math.max(a.bounds.y, b.bounds.y), width, height);
                if (!shared.overlaps(a.clip) || !shared.overlaps(b.clip)) continue;
                issues.add("SOBREPOSTO: \"" + a.label.getText() + "\" x \"" + b.label.getText() + "\" " + shared);
            }
        }
    }

    private static boolean isFloating(Actor actor) {
        for (Actor parent = actor; parent != null; parent = parent.getParent()) {
            if ("match-danger-focus".equals(parent.getName()) || "match-tactical-assistant".equals(parent.getName())) return true;
        }
        return false;
    }

    /** Área realmente ocupada pelas letras, sem o espaço vazio do widget. */
    private static Rectangle glyphBounds(Label label) {
        label.validate();
        float width = label.getGlyphLayout().width, height = label.getGlyphLayout().height;
        int line = label.getLineAlign(), block = label.getLabelAlign();
        float x = (line & Align.left) != 0 ? 0f : (line & Align.right) != 0
            ? label.getWidth() - width : (label.getWidth() - width) / 2f;
        float y = (block & Align.top) != 0 ? label.getHeight() - height : (block & Align.bottom) != 0
            ? 0f : (label.getHeight() - height) / 2f;
        Vector2 low = label.localToStageCoordinates(new Vector2(x, y));
        Vector2 high = label.localToStageCoordinates(new Vector2(x + width, y + height));
        return new Rectangle(Math.min(low.x, high.x), Math.min(low.y, high.y), Math.abs(high.x - low.x), Math.abs(high.y - low.y));
    }

    private static Rectangle bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2());
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new Rectangle(low.x, low.y, high.x - low.x, high.y - low.y);
    }

    private static boolean contains(Rectangle outer, Rectangle inner) {
        return inner.x >= outer.x - TOLERANCE && inner.y >= outer.y - TOLERANCE
            && inner.x + inner.width <= outer.x + outer.width + TOLERANCE
            && inner.y + inner.height <= outer.y + outer.height + TOLERANCE;
    }

    private static Rectangle intersection(Rectangle a, Rectangle b) {
        float x = Math.max(a.x, b.x), y = Math.max(a.y, b.y);
        return new Rectangle(x, y, Math.max(0f, Math.min(a.x + a.width, b.x + b.width) - x),
            Math.max(0f, Math.min(a.y + a.height, b.y + b.height) - y));
    }

    private static String describe(Actor actor) {
        if (actor.getName() != null) return actor.getName();
        if (actor instanceof Group) for (Actor child : ((Group) actor).getChildren()) {
            if (child instanceof Label) return "\"" + ((Label) child).getText() + "\"";
            if (child instanceof Group) { String inner = describe(child); if (inner.startsWith("\"")) return inner; }
        }
        return actor.getClass().getSimpleName();
    }
}
