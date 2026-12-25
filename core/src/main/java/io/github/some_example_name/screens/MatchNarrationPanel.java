package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.NarrativeCategory;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.MatchNarrator;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** Lista rolável com a narração minuto a minuto. */
final class MatchNarrationPanel {
    private final Table view = ScreenUI.createPanel();
    private final Skin skin;
    private final Match match;
    private final ClubColors[] colors;
    private final Table events = new Table();
    private final ScrollPane scroll;

    MatchNarrationPanel(Skin skin, Match match, ClubColors[] colors) {
        this.colors = colors;
        this.skin = skin;
        this.match = match;
        view.top();
        view.add(ScreenUI.createSectionTitle(skin, "NARRAÇÃO")).left().padBottom(8f).row();

        events.top().left();
        Label kickoff = ScreenUI.createValueLabel(skin, "0'   A bola está rolando.", ScreenUI.MUTED_TEXT, Align.left);
        kickoff.setFontScale(ScreenUI.TEXT_CAPTION);
        events.add(kickoff).growX().left().padBottom(5f).row();

        scroll = new ScrollPane(events, skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        view.add(scroll).grow();
    }

    Table view() { return view; }

    /** Área visível da lista, usada para posicionar o destaque de perigo. */
    ScrollPane scroll() { return scroll; }

    void addEvent(MatchEvent event) {
        if (event == null) return;
        boolean goal = "GOL".equals(event.type);
        boolean dangerous = !goal && ("CHUTE".equals(event.type) || event.getNarrativeCategory() == NarrativeCategory.CHANCE);
        Color color = eventColor(event.getNarrativeCategory());

        Label text = new Label(MatchNarrator.generateCommentary(event, match), skin);
        text.setFontScale(ScreenUI.TEXT_BODY);
        text.setWrap(true);
        text.setColor(goal || dangerous ? StyleFactory.CREME_AGED : Color.WHITE);

        Table block = goal ? highlightedBlock(StyleFactory.SELECTED, StyleFactory.PLAYOFF_GOLD) : dangerous
            ? highlightedBlock(new Color(.11f, .052f, .018f, .98f), StyleFactory.WARNING)
            : ScreenUI.createSubtlePanel();
        block.pad(6f, 0f, 6f, 8f);
        addSide(block, event.isHomeTeam);
        block.add(badge(event.minute + "'", .53f, color, color, 5f)).width(40f).height(29f).top().left().padRight(7f);

        if (goal || dangerous) {
            Label live = ScreenUI.createBoldValue(skin, goal ? "GOOOL!" : "⚠  LANCE EM ALTA TENSÃO",
                goal ? StyleFactory.PLAYOFF_GOLD : StyleFactory.WARNING, Align.left);
            live.setFontScale(ScreenUI.TEXT_CAPTION);
            Table narration = new Table();
            narration.add(live).growX().left().padBottom(2f).row();
            narration.add(text).growX().left();
            block.add(narration).growX().left();
            pulse(block, 1.015f, .11f, .15f);
        } else {
            block.add(text).growX().left();
        }
        append(block);
    }

    void addSequenceStep(String timestamp, PossessionSequence.Step step, boolean homeTeam) {
        PossessionSequence.Phase phase = step.getPhase();
        NarrativeCategory category = step.getNarrativeCategory();
        boolean decisive = MatchDangerText.isDecisive(phase);
        Color phaseColor = MatchDangerText.color(phase);
        String phaseTitle = MatchDangerText.phaseTitle(phase);

        Table block = decisive
            ? highlightedBlock(new Color(.105f, .05f, .016f, .98f), phaseColor)
            : ScreenUI.createSubtlePanel();
        block.pad(5f, 0f, 5f, 7f);
        addSide(block, homeTeam);
        block.add(badge(timestamp, .47f, StyleFactory.SOFT_YELLOW, StyleFactory.DARK_GOLD, 4f))
            .width(52f).height(29f).top().left().padRight(7f);

        Label context = ScreenUI.createBoldValue(skin,
            decisive
                ? "⚠  " + MatchDangerText.headline(phase, step.getDescription()) + "  •  " + phaseTitle
                : category.getIcon() + "  " + category.getLabel() + " / " + phaseTitle,
            decisive ? phaseColor : StyleFactory.SOFT_YELLOW, Align.left);
        context.setFontScale(ScreenUI.TEXT_CAPTION);
        Label text = new Label(step.getDescription(), skin);
        text.setFontScale(ScreenUI.TEXT_BODY);
        text.setWrap(true);
        text.setColor(decisive ? StyleFactory.CREME_AGED : Color.WHITE);

        Table narration = new Table();
        context.setEllipsis(true);
        narration.add(context).growX().minWidth(0f).left().padBottom(decisive ? 3f : 1f).row();
        narration.add(text).growX().left();
        block.add(narration).growX().left();
        if (decisive) pulse(block, 1.012f, .10f, .14f);
        append(block);
    }

    /** Faixa com a cor do clube: dá para seguir o jogo sem ler o nome do time. */
    private void addSide(Table block, boolean homeTeam) {
        block.add(new Image(StyleFactory.createSolid(colors[homeTeam ? 0 : 1].accent))).width(4f).growY().padRight(8f);
    }

    private void append(Table block) {
        events.add(block).growX().padBottom(4f).row();
        scroll.layout();
        scroll.setScrollPercentY(1f);
    }

    private Table badge(String text, float scale, Color textColor, Color border, float sidePad) {
        Label label = new Label(text, skin, "font-bold");
        label.setFontScale(scale);
        label.setColor(textColor);
        Table badge = new Table();
        badge.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, border));
        badge.add(label).pad(4f, sidePad, 4f, sidePad);
        return badge;
    }

    private static Table highlightedBlock(Color fill, Color border) {
        Table block = new Table();
        block.setBackground(StyleFactory.createRoundedPanel(fill, border));
        block.setTransform(true);
        block.setOrigin(Align.center);
        return block;
    }

    private static void pulse(Table block, float peak, float rise, float fall) {
        block.setScale(.985f);
        block.addAction(Actions.sequence(
            Actions.scaleTo(peak, peak, rise, Interpolation.sineOut),
            Actions.scaleTo(1f, 1f, fall, Interpolation.sine)));
    }

    private static Color eventColor(NarrativeCategory category) {
        switch (category) {
            case GOL: return StyleFactory.SOFT_YELLOW;
            case TATICA:
            case PENALTI: return StyleFactory.GOLD;
            case FALTA: return Color.YELLOW;
            case LESAO: return ScreenUI.DANGER;
            case CHANCE: return StyleFactory.CREME_AGED;
            case PRESSAO: return ScreenUI.SUCCESS;
            case TRANSICAO:
            case SUBSTITUICAO: return Color.CYAN;
            case DUELO: return StyleFactory.WARNING;
            case DEFESA: return StyleFactory.INFO;
            case ERRO: return ScreenUI.WARNING;
            default: return Color.WHITE;
        }
    }
}
