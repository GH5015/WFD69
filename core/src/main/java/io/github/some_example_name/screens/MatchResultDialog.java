package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.Main;
import io.github.some_example_name.engine.TacticalPerformanceReport;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchFlow;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.ConfettiBurst;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** O programa pós-jogo: placar com as cores dos clubes, o filme da partida, números, notas e o que mudou para o clube. */
public class MatchResultDialog extends GameDialog {
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final String[] TABS = {"RESUMO", "NOTAS DOS JOGADORES", "ANÁLISE TÁTICA"};
    private static final float WIDTH = 1500f, HEADER = 250f, FILM = 100f, CONTENT = 462f;
    private static final float SCORE_AT = .35f, MOOD_AT = .75f;

    private final Main game;
    private final Match match;
    private final MatchMood mood;
    /** Filme da partida; nulo quando ela não foi acompanhada. */
    private final MatchMomentumPanel film;
    private final Color homeColor, awayColor;
    private final Texture[] crests = new Texture[2];
    private final TextButton[] tabButtons = new TextButton[TABS.length];
    private final Table content = new Table();

    public MatchResultDialog(Main game, Match match) { this(game, match, null); }

    MatchResultDialog(Main game, Match match, MatchMomentumPanel film) {
        super("", game.skin);
        this.game = game;
        this.match = match;
        this.film = film;
        setName("match-result-dialog");
        mood = MatchMood.of(game.league, match, game.playerClub);
        // As mesmas cores da transmissão: dois clubes parecidos continuam distinguíveis.
        ClubColors[] colors = ClubColors.forMatch(match.getHomeTeam(), match.getAwayTeam());
        homeColor = colors[0].accent;
        awayColor = colors[1].accent;
        crests[0] = loadCrest(match.getHomeTeam());
        crests[1] = loadCrest(match.getAwayTeam());

        Table root = getContentTable();
        root.pad(8f, 12f, 4f, 12f);
        root.add(createHeader()).width(WIDTH).height(HEADER).padBottom(8f).row();
        if (film != null) root.add(film.view()).growX().height(FILM).padBottom(8f).row();
        root.add(createTabs()).growX().height(44f).padBottom(8f).row();
        root.add(content).growX().height(film == null ? CONTENT + 90f : CONTENT).row();
        showTab(0);

        getButtonTable().pad(6f, 14f, 8f, 14f);
        TextButton next = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR");
        next.setName("match-result-continue");
        next.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        getButtonTable().defaults().width(300f).height(52f);
        button(next, true);
        key(Input.Keys.ENTER, true);
    }

    @Override public Dialog show(Stage stage) {
        super.show(stage);
        if (mood.celebrate && Motion.isEnabled()) {
            ClubColors colors = ClubColors.of(game.playerClub);
            ConfettiBurst confetti = new ConfettiBurst(140, stage.getWidth() * .86f, colors.shirt, colors.trim, colors.accent, StyleFactory.GOLD);
            confetti.setPosition(stage.getWidth() * .07f, 0f);
            stage.addActor(confetti);
        }
        return this;
    }

    // ---------------------------------------------------------------- placar

    private Table createHeader() {
        Table header = new Table();
        header.add(createTeam(true)).grow().uniformX().minWidth(0f);
        header.add(createScore()).width(440f).growY().pad(0f, 8f, 0f, 8f);
        header.add(createTeam(false)).grow().uniformX().minWidth(0f);
        return header;
    }

    /** Bloco com a cor da camisa, o escudo do lado de fora e quem marcou. */
    private Table createTeam(boolean home) {
        Club club = home ? match.getHomeTeam() : match.getAwayTeam();
        Color accent = home ? homeColor : awayColor;
        Table block = new Table();
        block.background(StyleFactory.createRoundedPanel(new Color(accent).lerp(StyleFactory.SURFACE_DEEP, ClubColors.luminance(accent) > .7f ? .87f : .74f),
            new Color(accent).lerp(StyleFactory.SURFACE_DEEP, .35f)));
        block.pad(14f, 20f, 14f, 20f);
        int side = home ? Align.left : Align.right;
        Table texts = new Table();
        Label name = new Label(club.getName().toUpperCase(PT_BR), game.skin, "font-title");
        name.setFontScale(.62f);
        name.setAlignment(side);
        name.setWrap(true);
        texts.add(name).growX().minWidth(0f).row();
        Label caption = ScreenUI.createSubtitle(game.skin, (home ? "Mandante" : "Visitante") + (club == game.playerClub ? "  •  seu clube" : ""));
        caption.setFontScale(ScreenUI.TEXT_CAPTION);
        caption.setAlignment(side);
        texts.add(caption).growX().padTop(3f).row();
        texts.add(new Image(StyleFactory.createSolid(accent))).growX().height(3f).pad(9f, 0f, 9f, 0f).row();
        List<String> scorers = scorers(home);
        for (int index = 0; index < Math.min(4, scorers.size()); index++) {
            String line = index == 3 && scorers.size() > 4 ? "e mais " + (scorers.size() - 3) : scorers.get(index);
            Label scorer = ScreenUI.createBoldValue(game.skin, line, StyleFactory.TEXT_PRIMARY, side);
            scorer.setFontScale(ScreenUI.TEXT_BODY);
            scorer.setEllipsis(true);
            Motion.reveal(scorer, SCORE_AT + .15f * index);
            texts.add(scorer).growX().minWidth(0f).padBottom(3f).row();
        }
        if (scorers.isEmpty()) {
            Label none = ScreenUI.createSubtitle(game.skin, "Sem gols");
            none.setAlignment(side);
            texts.add(none).growX();
        }
        Texture crest = crests[home ? 0 : 1];
        Image logo = crest == null ? new Image() : new Image(new TextureRegionDrawable(crest));
        logo.setScaling(Scaling.fit);
        if (home) block.add(logo).size(160f).padRight(16f);
        block.add(texts).growX().minWidth(0f);
        if (!home) block.add(logo).size(160f).padLeft(16f);
        return block;
    }

    private Table createScore() {
        Table center = new Table();
        center.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(mood.color, .16f), mood.color));
        center.pad(8f, 14f, 8f, 14f);
        Label headline = new Label(mood.headline, game.skin, "font-title");
        headline.setFontScale(mood.headline.length() > 16 ? ScreenUI.TEXT_VALUE : .82f);
        headline.setColor(mood.color);
        Container<Label> stamp = new Container<>(headline);
        stamp.setTransform(true);
        stamp.setOrigin(Align.center);
        Motion.stamp(stamp, MOOD_AT, null);
        center.add(stamp).row();

        Table score = new Table();
        Label home = digits(match.getHomeGoals()), away = digits(match.getAwayGoals()), dash = digits(0);
        dash.setText("-");
        dash.setColor(StyleFactory.TEXT_MUTED);
        score.add(home).width(120f);
        score.add(dash).width(50f);
        score.add(away).width(120f);
        Motion.reveal(score, SCORE_AT);
        center.add(score).padTop(2f).row();
        if (match.hasPenaltyShootout()) {
            center.add(ScreenUI.createBoldValue(game.skin, "PÊNALTIS  " + match.getHomePenaltyGoals() + " - " + match.getAwayPenaltyGoals(),
                StyleFactory.GOLD, Align.center)).row();
        }
        Label detail = ScreenUI.createSubtitle(game.skin, mood.detail);
        detail.setColor(StyleFactory.TEXT_PRIMARY);
        detail.setAlignment(Align.center);
        detail.setWrap(true);
        center.add(detail).growX().padTop(3f).row();
        Motion.reveal(detail, MOOD_AT + .25f);
        Label venue = ScreenUI.createSubtitle(game.skin, match.getVenueName()
            + (match.getAttendance() > 0 ? "  •  " + number(match.getAttendance()) + " pessoas" : ""));
        venue.setFontScale(ScreenUI.TEXT_CAPTION);
        venue.setAlignment(Align.center);
        venue.setEllipsis(true);
        center.add(venue).growX().minWidth(0f).padTop(7f);
        return center;
    }

    private Label digits(int value) {
        Label label = new Label(String.valueOf(value), game.skin, "font-title");
        label.setFontScale(1.75f);
        label.setAlignment(Align.center);
        label.setColor(Color.WHITE);
        return label;
    }

    /** Uma linha por goleador, com os minutos quando a partida foi acompanhada. */
    private List<String> scorers(boolean home) {
        Map<String, List<String>> goals = new LinkedHashMap<>();
        for (MatchFlow.Moment moment : match.getFlow().getMoments()) {
            if (moment.type != MatchFlow.MomentType.GOAL || moment.home != home || moment.text == null) continue;
            goals.computeIfAbsent(moment.text, key -> new ArrayList<>()).add(moment.minute + "'");
        }
        List<String> result = new ArrayList<>();
        int timed = 0;
        for (List<String> minutes : goals.values()) timed += minutes.size();
        if (timed == (home ? match.getHomeGoals() : match.getAwayGoals())) {
            for (Map.Entry<String, List<String>> entry : goals.entrySet()) result.add(entry.getKey() + "  " + String.join(", ", entry.getValue()));
            return result;
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Player scorer : match.getGoalScorers()) if (plays(scorer, home)) counts.merge(scorer.getName(), 1, Integer::sum);
        for (Map.Entry<String, Integer> entry : counts.entrySet()) result.add(entry.getKey() + (entry.getValue() > 1 ? "  (" + entry.getValue() + ")" : ""));
        return result;
    }

    // ---------------------------------------------------------------- abas

    private Table createTabs() {
        Table bar = new Table();
        for (int index = 0; index < TABS.length; index++) {
            final int tab = index;
            TextButton button = ScreenUI.createInteractiveButton(TABS[index], game.skin);
            button.setName("match-result-tab-" + index);
            button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { showTab(tab); }
            });
            tabButtons[index] = button;
            bar.add(button).grow().uniformX().space(8f);
        }
        return bar;
    }

    private void showTab(int tab) {
        for (int index = 0; index < tabButtons.length; index++) ScreenUI.setSelected(tabButtons[index], index == tab);
        content.clear();
        if (tab == 1) buildGrades();
        else if (tab == 2) buildTactics();
        else buildSummary();
        ScreenUI.animateTabContent(content);
    }

    // ---------------------------------------------------------------- resumo

    private void buildSummary() {
        content.add(createStatistics()).grow().minWidth(0f).padRight(10f);
        Table middle = new Table();
        middle.add(createStar()).growX().padBottom(10f).row();
        middle.add(createOtherResults()).grow().minHeight(0f);
        content.add(middle).width(430f).growY().padRight(10f);
        content.add(createImpact()).width(420f).growY();
    }

    private Table createStatistics() {
        Table stats = panel("NÚMEROS DA PARTIDA");
        comparison(stats, match.getHomePossession(), "Posse de bola", match.getAwayPossession(), "%.0f%%");
        comparison(stats, match.getHomeShots(), "Finalizações", match.getAwayShots(), "%.0f");
        comparison(stats, match.getHomeShotsOnTarget(), "No alvo", match.getAwayShotsOnTarget(), "%.0f");
        comparison(stats, match.getHomeXG(), "Gols esperados", match.getAwayXG(), "%.2f");
        comparison(stats, match.getHomeCorners(), "Escanteios", match.getAwayCorners(), "%.0f");
        comparison(stats, match.getHomeFouls(), "Faltas", match.getAwayFouls(), "%.0f");
        Table cards = new Table();
        cards.add(cards(true)).width(110f).left();
        Label title = ScreenUI.createSubtitle(game.skin, "Cartões");
        title.setAlignment(Align.center);
        cards.add(title).growX();
        cards.add(cards(false)).width(110f).right();
        stats.add(cards).growX().expandY().row();
        return stats;
    }

    /** Os dois lados crescem a partir do centro, na proporção de cada time. */
    private void comparison(Table table, double home, String name, double away, String format) {
        double total = Math.max(.0001d, home + away);
        Table row = new Table(), texts = new Table(), bars = new Table();
        texts.add(ScreenUI.createBoldValue(game.skin, String.format(PT_BR, format, home),
            home >= away ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT, Align.left)).width(90f);
        Label caption = ScreenUI.createSubtitle(game.skin, name);
        caption.setAlignment(Align.center);
        texts.add(caption).growX();
        texts.add(ScreenUI.createBoldValue(game.skin, String.format(PT_BR, format, away),
            away >= home ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT, Align.right)).width(90f);
        row.add(texts).growX().row();
        bars.add(bar((float) (home / total), homeColor, true)).growX().uniformX().height(10f).padRight(3f);
        bars.add(bar((float) (away / total), awayColor, false)).growX().uniformX().height(10f).padLeft(3f);
        row.add(bars).growX().padTop(4f);
        table.add(row).growX().expandY().row();
    }

    private Table bar(float share, Color color, boolean right) {
        Table track = new Table();
        track.background(StyleFactory.createSolid(StyleFactory.SURFACE_DEEP));
        if (right) track.right(); else track.left();
        track.add(new Image(StyleFactory.createSolid(color))).height(10f).width(Value.percentWidth(share, track));
        return track;
    }

    private Table cards(boolean home) {
        int yellow = 0, red = 0;
        for (Player player : match.getCards().keySet()) {
            if (!plays(player, home)) continue;
            if (isRed(player)) red++; else yellow++;
        }
        Table row = new Table();
        row.add(new Image(StyleFactory.createSolid(StyleFactory.WARNING))).size(12f, 17f).padRight(6f);
        row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(yellow), StyleFactory.TEXT_PRIMARY, Align.left)).padRight(14f);
        row.add(new Image(StyleFactory.createSolid(StyleFactory.DANGER))).size(12f, 17f).padRight(6f);
        row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(red), StyleFactory.TEXT_PRIMARY, Align.left));
        return row;
    }

    private Table createStar() {
        Player best = bestPlayer();
        Table card = new Table();
        card.setName("match-result-star");
        card.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(StyleFactory.GOLD, .12f), StyleFactory.DARK_GOLD));
        card.pad(12f, 18f, 14f, 18f);
        Label title = ScreenUI.createSectionTitle(game.skin, "★ MELHOR EM CAMPO");
        card.add(title).left().colspan(3).padBottom(8f).row();
        if (best == null) {
            card.add(ScreenUI.createSubtitle(game.skin, "Notas indisponíveis para esta partida.")).left();
            return card;
        }
        boolean home = plays(best, true);
        card.add(new PlayerPortrait(best, home ? match.getHomeTeam() : match.getAwayTeam())).size(84f).padRight(14f);
        Table texts = new Table();
        Label name = new Label(best.getName(), game.skin, "font-title");
        name.setFontScale(Math.max(.42f, Math.min(ScreenUI.TEXT_HEADING, ScreenUI.TEXT_HEADING * 250f / Math.max(1f, name.getPrefWidth() * ScreenUI.TEXT_HEADING))));
        name.setColor(Color.WHITE);
        name.setEllipsis(true);
        texts.add(name).growX().minWidth(0f).left().row();
        Label club = ScreenUI.createSubtitle(game.skin, best.getPosition() + "  •  " + (home ? match.getHomeTeam() : match.getAwayTeam()).getName());
        club.setEllipsis(true);
        texts.add(club).growX().minWidth(0f).left().padTop(3f).row();
        Label work = ScreenUI.createBoldValue(game.skin, contribution(best, "Decisivo sem a bola na rede"), StyleFactory.SOFT_YELLOW, Align.left);
        work.setFontScale(ScreenUI.TEXT_BODY);
        work.setEllipsis(true);
        texts.add(work).growX().minWidth(0f).left().padTop(6f);
        card.add(texts).growX().minWidth(0f).padRight(12f);
        Label grade = new Label(grade(best), game.skin, "font-title");
        grade.setFontScale(1.45f);
        grade.setColor(StyleFactory.PLAYOFF_GOLD);
        card.add(grade).right();
        return card;
    }

    private Table createOtherResults() {
        Table panel = panel("NA RODADA");
        Table list = new Table();
        list.top();
        for (Match other : game.league.getSchedule()) {
            if (other == match || !other.isPlayed() || other.getDate() == null || !other.getDate().equals(match.getDate())) continue;
            Table row = ScreenUI.createRow(list.getCells().size);
            row.pad(4f, 8f, 4f, 8f);
            row.add(swatch(other.getHomeTeam())).size(6f, 20f).padRight(8f);
            row.add(clubName(other.getHomeTeam(), Align.left)).growX().uniformX().minWidth(0f);
            row.add(ScreenUI.createBoldValue(game.skin, other.getHomeGoals() + " - " + other.getAwayGoals(), Color.WHITE, Align.center)).width(62f);
            row.add(clubName(other.getAwayTeam(), Align.right)).growX().uniformX().minWidth(0f);
            row.add(swatch(other.getAwayTeam())).size(6f, 20f).padLeft(8f);
            list.add(row).growX().height(34f).padBottom(3f).row();
        }
        if (list.getCells().size == 0) list.add(ScreenUI.createSubtitle(game.skin, "Nenhum outro jogo nesta data.")).left().expandX();
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Image swatch(Club club) { return new Image(StyleFactory.createSolid(ClubColors.of(club).accent)); }

    private Label clubName(Club club, int align) {
        Label label = ScreenUI.createSubtitle(game.skin, club.getName());
        label.setColor(StyleFactory.CREME_AGED);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.setAlignment(align);
        label.setEllipsis(true);
        return label;
    }

    /** O que a partida mudou para o clube: tabela, sequência, bilheteria e o próximo compromisso. */
    private Table createImpact() {
        Table panel = panel("SEU CLUBE DEPOIS DO JOGO");
        Club club = game.playerClub;
        if (club == null) return panel;
        List<StandingsRow> standings = game.league.getFullStandings(null);
        for (int index = 0; index < standings.size(); index++) {
            if (standings.get(index).club != club) continue;
            Table boxes = new Table();
            boxes.add(ScreenUI.createStatusBox(game.skin, "POSIÇÃO", (index + 1) + "º", StyleFactory.GOLD)).growX().uniformX().padRight(8f);
            boxes.add(ScreenUI.createStatusBox(game.skin, "PONTOS", String.valueOf(standings.get(index).points), StyleFactory.TEXT_PRIMARY)).growX().uniformX();
            panel.add(boxes).growX().height(74f).padBottom(12f).row();
        }
        LinkedList<Match> recent = new LinkedList<>();
        Match next = null;
        for (Match other : game.league.getSchedule()) {
            if (other.getHomeTeam() != club && other.getAwayTeam() != club) continue;
            if (other.isPlayed()) {
                recent.add(other);
                if (recent.size() > 5) recent.removeFirst();
            } else if (next == null) next = other;
        }
        Table form = new Table();
        form.add(ScreenUI.createSubtitle(game.skin, "Últimos jogos")).left().expandX();
        for (Match other : recent) {
            int margin = (other.getHomeGoals() - other.getAwayGoals()) * (other.getHomeTeam() == club ? 1 : -1);
            form.add(ScreenUI.createBadge(game.skin, margin > 0 ? "V" : margin < 0 ? "D" : "E",
                margin > 0 ? ScreenUI.SUCCESS : margin < 0 ? ScreenUI.DANGER : StyleFactory.BORDER_STRONG)).size(34f, 28f).padLeft(4f);
        }
        panel.add(form).growX().padBottom(10f).row();
        panel.add(new Image(StyleFactory.createSolid(StyleFactory.BORDER_SUBTLE))).growX().height(1f).padBottom(6f).row();
        Table facts = new Table();
        facts.setSkin(game.skin);
        if (match.getHomeTeam() == club && match.getAttendance() > 0) {
            addFact(facts, "Público", number(match.getAttendance()), StyleFactory.TEXT_PRIMARY);
            addFact(facts, "Ocupação", Math.min(100, Math.round(match.getAttendance() * 100f / Math.max(1, club.getStadiumCapacity()))) + "%", StyleFactory.TEXT_PRIMARY);
            addFact(facts, "Bilheteria", Money.format(match.getGateRevenue()), ScreenUI.SUCCESS);
        }
        int tired = 0;
        for (Player player : match.getParticipantsForClub(club)) if (player.getFatigue() < 70) tired++;
        addFact(facts, "Abaixo de 70% de condição", tired == 0 ? "ninguém" : tired + (tired == 1 ? " jogador" : " jogadores"),
            tired > 5 ? ScreenUI.DANGER : tired > 0 ? ScreenUI.WARNING : ScreenUI.SUCCESS);
        panel.add(facts).growX().row();
        panel.add().expandY().row();
        if (next != null) {
            boolean home = next.getHomeTeam() == club;
            Table card = ScreenUI.createSubtlePanel();
            card.pad(10f, 14f, 10f, 14f);
            Label caption = ScreenUI.createSubtitle(game.skin, "PRÓXIMO JOGO  •  " + (home ? "EM CASA" : "FORA"));
            caption.setFontScale(ScreenUI.TEXT_CAPTION);
            card.add(caption).left().growX().row();
            Label rival = ScreenUI.createBoldValue(game.skin, (home ? next.getAwayTeam() : next.getHomeTeam()).getName(), StyleFactory.SOFT_YELLOW, Align.left);
            rival.setEllipsis(true);
            card.add(rival).growX().minWidth(0f).padTop(4f);
            panel.add(card).growX();
        }
        return panel;
    }

    // ---------------------------------------------------------------- notas

    private void buildGrades() {
        content.add(createGrades(true)).grow().uniformX().minWidth(0f).padRight(10f);
        content.add(createGrades(false)).grow().uniformX().minWidth(0f);
    }

    private Table createGrades(boolean home) {
        Club club = home ? match.getHomeTeam() : match.getAwayTeam();
        List<Player> players = players(home);
        float sum = 0f;
        for (Player player : players) sum += calculatePlayerGrade(player);
        Table panel = ScreenUI.createSubtlePanel();
        panel.top().pad(12f, 14f, 10f, 14f);
        Table heading = new Table();
        heading.add(swatch(club)).size(7f, 24f).padRight(10f);
        heading.add(ScreenUI.createSectionTitle(game.skin, club.getName().toUpperCase(PT_BR))).left().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, players.isEmpty() ? "" : "média " + String.format(PT_BR, "%.1f", sum / players.size()))).right();
        panel.add(heading).growX().padBottom(8f).row();
        Table list = new Table();
        list.top();
        Map<Player, Integer> minutes = match.getPlayerMinutesForClub(club);
        Player best = bestPlayer();
        int index = 0;
        for (Player player : players) {
            Table row = ScreenUI.createRow(index++);
            row.pad(2f, 8f, 2f, 10f);
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).size(56f, 26f).padRight(10f);
            Label name = ScreenUI.createBoldValue(game.skin, (player == best ? "★ " : "") + player.getName(),
                player == best ? StyleFactory.SOFT_YELLOW : Color.WHITE, Align.left);
            name.setEllipsis(true);
            row.add(name).growX().minWidth(0f);
            Label work = ScreenUI.createSubtitle(game.skin, contribution(player, ""));
            work.setColor(StyleFactory.SOFT_YELLOW);
            work.setFontScale(ScreenUI.TEXT_CAPTION);
            row.add(work).right().padLeft(8f);
            Image card = new Image(StyleFactory.createSolid(isRed(player) ? StyleFactory.DANGER : StyleFactory.WARNING));
            card.setVisible(match.getCards().containsKey(player));
            row.add(card).size(12f, 17f).padLeft(12f);
            Label time = ScreenUI.createSubtitle(game.skin, minutes.containsKey(player) ? minutes.get(player) + "'" : "");
            time.setAlignment(Align.right);
            row.add(time).width(48f).padLeft(8f);
            Label grade = ScreenUI.createBoldValue(game.skin, grade(player), gradeColor(calculatePlayerGrade(player)), Align.right);
            grade.setFontScale(ScreenUI.TEXT_VALUE);
            row.add(grade).width(56f);
            list.add(row).growX().height(37f).padBottom(2f).row();
        }
        if (players.isEmpty()) list.add(ScreenUI.createSubtitle(game.skin, "Notas indisponíveis para esta partida.")).left().expandX();
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    /** "2 gols • 1 assistência", ou o texto reserva quando não participou de gols. */
    private String contribution(Player player, String fallback) {
        int goals = Collections.frequency(match.getGoalScorers(), player), assists = Collections.frequency(match.getAssisters(), player);
        String text = goals == 0 ? "" : goals + (goals == 1 ? " gol" : " gols");
        if (assists > 0) text += (text.isEmpty() ? "" : "  •  ") + assists + (assists == 1 ? " assistência" : " assistências");
        return text.isEmpty() ? fallback : text;
    }

    // ---------------------------------------------------------------- tática

    private void buildTactics() {
        Club club = game.playerClub != null && (match.getHomeTeam() == game.playerClub || match.getAwayTeam() == game.playerClub)
            ? game.playerClub : match.getHomeTeam();
        TacticalPerformanceReport report = TacticalPerformanceReport.analyze(match, club);
        Table grade = panel("DESEMPENHO TÁTICO");
        Label rating = new Label(String.format(PT_BR, "%.1f", report.getRating()), game.skin, "font-title");
        rating.setFontScale(1.9f);
        rating.setColor(gradeColor((float) report.getRating()));
        grade.add(rating).padTop(14f).row();
        Label stars = new Label(report.getStarsText(), game.skin, "font-title");
        stars.setFontScale(ScreenUI.TEXT_SUBTITLE);
        stars.setColor(StyleFactory.GOLD);
        grade.add(stars).padBottom(22f).row();
        Label caption = ScreenUI.createSubtitle(game.skin, "Estilo de jogo");
        grade.add(caption).row();
        Label style = ScreenUI.createBoldValue(game.skin, report.getStyle(), StyleFactory.SOFT_YELLOW, Align.center);
        style.setWrap(true);
        grade.add(style).growX().padTop(4f).padBottom(22f).row();
        Color fitColor = report.getFitScore() >= 76 ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW;
        Table fit = new Table();
        fit.add(ScreenUI.createSubtitle(game.skin, "Adequação ao plano")).left().expandX();
        fit.add(ScreenUI.createBoldValue(game.skin, report.getFitScore() + "%", fitColor, Align.right)).right();
        grade.add(fit).growX().row();
        grade.add(ScreenUI.createBlockProgress(game.skin, report.getFitScore(), 20, fitColor)).growX().height(14f).padTop(6f).row();
        grade.add().expandY();
        content.add(grade).width(380f).growY().padRight(10f);
        content.add(createLessons("O QUE FUNCIONOU", report.getStrengths(), "✓", ScreenUI.SUCCESS)).grow().uniformX().minWidth(0f).padRight(10f);
        content.add(createLessons("O QUE CORRIGIR", report.getWeaknesses(), "⚠", ScreenUI.WARNING)).grow().uniformX().minWidth(0f);
    }

    private Table createLessons(String title, List<String> lessons, String symbol, Color accent) {
        Table panel = panel(title);
        for (String lesson : lessons) {
            Table row = new Table();
            row.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(accent, .07f), StyleFactory.BORDER_SOFT));
            row.pad(10f, 14f, 10f, 14f);
            row.add(ScreenUI.createBoldValue(game.skin, symbol, accent, Align.center)).width(26f).top().padRight(10f);
            Label copy = ScreenUI.createSubtitle(game.skin, lesson);
            copy.setWrap(true);
            copy.setColor(StyleFactory.TEXT_PRIMARY);
            row.add(copy).growX().minWidth(0f);
            panel.add(row).growX().minHeight(58f).padBottom(8f).row();
        }
        panel.add().expandY();
        return panel;
    }

    // ---------------------------------------------------------------- dados

    private Table panel(String title) {
        Table panel = ScreenUI.createSubtlePanel();
        panel.top().pad(12f, 18f, 12f, 18f);
        panel.add(ScreenUI.createSectionTitle(game.skin, title)).left().expandX().padBottom(9f).row();
        return panel;
    }

    private static String number(int value) { return String.format(PT_BR, "%,d", value); }

    private String grade(Player player) { return String.format(PT_BR, "%.1f", calculatePlayerGrade(player)); }

    private boolean plays(Player player, boolean home) {
        Club club = home ? match.getHomeTeam() : match.getAwayTeam(), rival = home ? match.getAwayTeam() : match.getHomeTeam();
        if (match.getParticipantsForClub(club).contains(player)) return true;
        return !match.getParticipantsForClub(rival).contains(player) && club.getSquad().contains(player);
    }

    private boolean isRed(Player player) {
        String card = match.getCards().get(player);
        return "Vermelho".equalsIgnoreCase(card) || "RED".equalsIgnoreCase(card);
    }

    private List<Player> players(boolean home) {
        List<Player> players = new ArrayList<>(match.getParticipantsForClub(home ? match.getHomeTeam() : match.getAwayTeam()));
        players.sort(Comparator.comparingDouble((Player player) -> -calculatePlayerGrade(player)).thenComparing(Player::getName));
        return players;
    }

    private Player bestPlayer() {
        List<Player> home = players(true), away = players(false);
        if (home.isEmpty() || away.isEmpty()) return home.isEmpty() ? away.isEmpty() ? null : away.get(0) : home.get(0);
        float first = calculatePlayerGrade(home.get(0)), second = calculatePlayerGrade(away.get(0));
        // Na igualdade, o destaque fica com quem venceu.
        return second > first || second == first && match.getWinningClub() == match.getAwayTeam() ? away.get(0) : home.get(0);
    }

    private float calculatePlayerGrade(Player player) {
        boolean home = plays(player, true);
        int scored = home ? match.getHomeGoals() : match.getAwayGoals(), conceded = home ? match.getAwayGoals() : match.getHomeGoals();
        float grade = 6f + (scored > conceded ? .5f : scored < conceded ? -.3f : 0f);
        grade += Collections.frequency(match.getGoalScorers(), player) * 1.4f + Collections.frequency(match.getAssisters(), player) * .8f;
        String position = player.getPosition();
        if ("GK".equalsIgnoreCase(position)) grade += conceded == 0 ? 1.2f : -conceded * .4f;
        else if ("CB".equalsIgnoreCase(position) || "LB".equalsIgnoreCase(position) || "RB".equalsIgnoreCase(position))
            grade += conceded == 0 ? .6f : -conceded * .2f;
        if (match.getCards().containsKey(player)) grade -= isRed(player) ? 2.2f : .6f;
        return Math.max(1f, Math.min(10f, grade));
    }

    private static Color gradeColor(float grade) {
        return grade >= 8f ? StyleFactory.PLAYOFF_GOLD : grade >= 7f ? ScreenUI.SUCCESS : grade >= 6f ? Color.WHITE : ScreenUI.DANGER;
    }

    private static Texture loadCrest(Club club) {
        try {
            return club != null && club.getLogoPath() != null && Gdx.files.internal(club.getLogoPath()).exists() ? ClubLogoAssets.load(club.getLogoPath()) : null;
        } catch (Exception unavailable) { return null; }
    }

    /** As texturas valem até o fim do esmaecer: só saem quando o diálogo deixa a cena. */
    @Override protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage != null) return;
        for (int index = 0; index < crests.length; index++) {
            if (crests[index] != null) crests[index].dispose();
            crests[index] = null;
        }
        if (film != null) film.dispose();
    }
}
