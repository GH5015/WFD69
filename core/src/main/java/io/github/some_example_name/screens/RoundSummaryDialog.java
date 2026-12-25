package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.CareerBook;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.RivalryBook;
import io.github.some_example_name.model.RoundStory;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fechamento da rodada, mostrado uma única vez depois do último jogo: o que aconteceu com o seu
 * clube, os outros resultados, quem subiu e desceu na conferência, os destaques e o próximo jogo.
 */
public final class RoundSummaryDialog extends GameDialog {
    private static final Locale PT_BR = new Locale("pt", "BR");
    private static final float WIDTH = 1600f, HERO = 214f, BODY = 500f, NEXT = 92f;
    private static final float TABLE_WIDTH = 500f, HIGHLIGHTS_WIDTH = 430f, ROW = 40f;
    /** Diferença de força a partir da qual a vitória do mais fraco é uma zebra. */
    private static final double UPSET_GAP = 2d;
    private static final int ROUT = 4;

    private final Main game;
    private final Club playerClub;
    private final Date roundDate;
    private final List<Match> matches;
    private final Match own;
    private final RoundStory story;
    private final Map<Club, Texture> crests = new HashMap<>();
    private ScrollPane table;
    private Actor ownRow;

    private RoundSummaryDialog(Main game, Club playerClub, Date roundDate) {
        super("", game.skin);
        this.game = game;
        this.playerClub = playerClub;
        this.roundDate = roundDate;
        matches = new ArrayList<>(game.league.getRegularMatchesOnDate(roundDate));
        own = matchOf(playerClub);
        story = RoundStory.of(game.league, playerClub, roundDate);
        setName("round-summary");
        setModal(true);

        Table root = getContentTable();
        root.pad(8f, 12f, 4f, 12f);
        root.add(band(game.skin, Tone.INFO, "relógio-50", "RODADA " + game.league.getRoundNumberForDate(roundDate) + " ENCERRADA",
            "WFL " + game.league.getCurrentSeason() + "  •  " + new SimpleDateFormat("d 'de' MMMM", PT_BR).format(roundDate), createNumbers()))
            .width(WIDTH).height(74f).padBottom(10f).row();
        root.add(own == null ? createDayOff() : createHero()).growX().height(own == null ? 80f : HERO).padBottom(10f).row();
        Table body = new Table();
        body.add(createResults()).grow().minWidth(0f).padRight(10f);
        body.add(createStandings()).width(TABLE_WIDTH).growY().padRight(10f);
        body.add(createHighlights()).width(HIGHLIGHTS_WIDTH).growY();
        root.add(body).growX().height(BODY).padBottom(10f).row();
        root.add(createNext()).growX().height(NEXT).row();

        getButtonTable().pad(8f, 14f, 8f, 14f);
        getButtonTable().defaults().width(300f).height(52f).space(12f);
        TextButton standings = ScreenUI.createSecondaryButton(game.skin, "VER TABELA COMPLETA");
        standings.setName("round-standings");
        standings.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                hide();
                game.setScreen(new StandingsScreen(game, playerClub));
            }
        });
        button(standings, false);
        TextButton next = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR");
        next.setName("round-continue");
        next.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        button(next, true);
        key(Input.Keys.ENTER, true);
        key(Input.Keys.ESCAPE, true);
    }

    /** Exibe e consome a rodada pendente; false quando não há nada para mostrar. */
    public static boolean showPending(Stage stage, Main game, Club playerClub) {
        if (stage == null || game == null || game.league == null || !game.league.hasPendingRoundSummary()) return false;
        Date roundDate = game.league.consumePendingRoundSummaryDate();
        if (roundDate == null) return false;
        RoundSummaryDialog dialog = new RoundSummaryDialog(game, playerClub, roundDate);
        dialog.show(stage);
        dialog.showOwnRow();
        if (dialog.story != null && dialog.story.getTone() == RoundStory.Tone.GREAT) Motion.play(game, GameAudio.Cue.ACHIEVEMENT);
        return true;
    }

    /** Em conferências grandes, a tabela já abre com o seu clube à vista. */
    private void showOwnRow() {
        if (ownRow == null) return;
        validate();
        table.validate();
        table.scrollTo(0f, ownRow.getY(), ownRow.getWidth(), ownRow.getHeight(), false, true);
        table.updateVisualScroll();
    }

    // ---------------------------------------------------------------- abertura

    private Table createNumbers() {
        int goals = 0, home = 0, draws = 0;
        for (Match match : matches) {
            goals += match.getHomeGoals() + match.getAwayGoals();
            if (match.getHomeGoals() > match.getAwayGoals()) home++;
            else if (match.getHomeGoals() == match.getAwayGoals()) draws++;
        }
        Table numbers = new Table();
        number(numbers, String.valueOf(goals), goals == 1 ? "gol" : "gols");
        number(numbers, String.format(PT_BR, "%.1f", goals / (float) Math.max(1, matches.size())), "por jogo");
        number(numbers, String.valueOf(home), home == 1 ? "vitória em casa" : "vitórias em casa");
        number(numbers, String.valueOf(draws), draws == 1 ? "empate" : "empates");
        return numbers;
    }

    private void number(Table numbers, String value, String name) {
        numbers.add(label(value, "font-title", ScreenUI.TEXT_HEADING, StyleFactory.PLAYOFF_GOLD, Align.right)).padLeft(26f).padRight(7f);
        numbers.add(ScreenUI.createSubtitle(game.skin, name));
    }

    // ---------------------------------------------------------------- seu clube

    private Table createDayOff() {
        Table panel = ScreenUI.createSubtlePanel();
        panel.add(ScreenUI.createSubtitle(game.skin, playerClub.getName() + " não jogou nesta rodada."));
        return panel;
    }

    private Table createHero() {
        ClubColors[] colors = ClubColors.forMatch(own.getHomeTeam(), own.getAwayTeam());
        Table hero = new Table();
        hero.add(createSide(true, colors[0].accent)).grow().uniformX().minWidth(0f);
        hero.add(createVerdict()).width(560f).growY().pad(0f, 8f, 0f, 8f);
        hero.add(createSide(false, colors[1].accent)).grow().uniformX().minWidth(0f);
        return hero;
    }

    private Table createSide(boolean home, Color accent) {
        Club club = home ? own.getHomeTeam() : own.getAwayTeam();
        int align = home ? Align.left : Align.right;
        Table block = new Table();
        block.background(StyleFactory.createRoundedPanel(
            new Color(accent).lerp(StyleFactory.SURFACE_DEEP, ClubColors.luminance(accent) > .7f ? .87f : .74f), new Color(accent).lerp(StyleFactory.SURFACE_DEEP, .35f)));
        block.pad(12f, 18f, 12f, 18f);
        Table texts = new Table();
        Label name = label(club.getName().toUpperCase(PT_BR), "font-title", ScreenUI.TEXT_HEADING, Color.WHITE, align);
        name.setWrap(true);
        texts.add(name).growX().minWidth(0f).row();
        texts.add(new Image(StyleFactory.createSolid(accent))).growX().height(3f).pad(8f, 0f, 8f, 0f).row();
        List<String> scorers = scorers(club);
        for (int index = 0; index < Math.min(3, scorers.size()); index++) {
            Label scorer = label(index == 2 && scorers.size() > 3 ? "e mais " + (scorers.size() - 2) : scorers.get(index),
                "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_PRIMARY, align);
            scorer.setEllipsis(true);
            texts.add(scorer).growX().minWidth(0f).padBottom(2f).row();
        }
        if (scorers.isEmpty()) texts.add(label("Sem gols", "default", ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT, align)).growX();
        if (home) block.add(crest(club)).size(124f).padRight(16f);
        block.add(texts).growX().minWidth(0f);
        if (!home) block.add(crest(club)).size(124f).padLeft(16f);
        return block;
    }

    /** Placar, a manchete do que ele significou e a posição antes e depois. */
    private Table createVerdict() {
        Color tone = story == null ? StyleFactory.SOFT_YELLOW : story.getTone() == RoundStory.Tone.GREAT ? StyleFactory.PLAYOFF_GOLD
            : story.getTone() == RoundStory.Tone.GOOD ? ScreenUI.SUCCESS : story.getTone() == RoundStory.Tone.BAD ? ScreenUI.DANGER : ScreenUI.WARNING;
        Table center = new Table();
        center.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(tone, .15f), tone));
        center.pad(4f, 18f, 6f, 18f);
        center.add(label(own.getHomeGoals() + " - " + own.getAwayGoals(), "font-title", 1f, Color.WHITE, Align.center)).row();
        Label headline = label(story == null ? "Rodada concluída." : story.getHeadline(), "font-bold", ScreenUI.TEXT_VALUE, tone, Align.center);
        headline.setWrap(true);
        Motion.reveal(headline, .35f);
        center.add(headline).growX().padTop(2f).row();
        if (story != null && story.getRank() > 0) {
            int before = story.getPreviousRank(), now = story.getRank();
            boolean moved = before > 0 && before != now;
            Table move = new Table();
            move.setName("round-rank");
            move.add(ScreenUI.createSubtitle(game.skin, "Na conferência")).padRight(12f);
            if (moved) {
                move.add(label(before + "º", "font-title", ScreenUI.TEXT_HEADING, ScreenUI.MUTED_TEXT, Align.center)).padRight(10f);
                move.add(label("→", "font-bold", ScreenUI.TEXT_HEADING, ScreenUI.MUTED_TEXT, Align.center)).padRight(10f);
            }
            move.add(label(now + "º", "font-title", ScreenUI.TEXT_TITLE, !moved ? Color.WHITE : now < before ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.center));
            Motion.reveal(move, .7f);
            center.add(move).expandY().bottom();
        }
        return center;
    }

    private List<String> scorers(Club club) {
        Set<Player> squad = new LinkedHashSet<>(own.getParticipantsForClub(club));
        Map<String, Integer> goals = new LinkedHashMap<>();
        for (Player player : own.getGoalScorers())
            if (player != null && (squad.isEmpty() ? player.getCurrentClub() == club : squad.contains(player))) goals.merge(player.getName(), 1, Integer::sum);
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : goals.entrySet()) lines.add(entry.getKey() + (entry.getValue() > 1 ? "  (" + entry.getValue() + ")" : ""));
        return lines;
    }

    // ---------------------------------------------------------------- resultados

    private Table createResults() {
        Table panel = panel("RESULTADOS", matches.size() + (matches.size() == 1 ? " jogo" : " jogos"));
        Table list = new Table();
        list.top();
        list.setName("round-results");
        int index = 0;
        for (Match match : matches) {
            Table row = match == own ? highlighted() : ScreenUI.createRow(index);
            row.pad(2f, 10f, 2f, 8f);
            int margin = match.getHomeGoals() - match.getAwayGoals();
            team(row, match.getHomeTeam(), margin > 0, true);
            Table score = new Table();
            score.background(StyleFactory.createSolid(StyleFactory.SURFACE_DEEP));
            score.add(label(match.getHomeGoals() + " - " + match.getAwayGoals(), "font-bold", ScreenUI.TEXT_VALUE, Color.WHITE, Align.center));
            row.add(score).width(74f).height(30f).pad(0f, 10f, 0f, 10f);
            team(row, match.getAwayTeam(), margin < 0, false);
            row.add(tag(match)).width(96f).height(24f).padLeft(8f);
            Motion.reveal(row, .20f + index++ * .05f);
            list.add(row).growX().height(ROW).padBottom(3f).row();
        }
        panel.add(scroll(list)).grow().minHeight(0f);
        return panel;
    }

    private void team(Table row, Club club, boolean winner, boolean home) {
        Label name = label(club.getName(), winner ? "font-bold" : "default", ScreenUI.TEXT_CAPTION,
            club == playerClub ? StyleFactory.SOFT_YELLOW : winner ? Color.WHITE : ScreenUI.MUTED_TEXT, home ? Align.right : Align.left);
        name.setEllipsis(true);
        if (!home) row.add(crest(club)).size(28f).padRight(9f);
        row.add(name).growX().uniformX().minWidth(0f);
        if (home) row.add(crest(club)).size(28f).padLeft(9f);
    }

    /** Uma marca por jogo, a mais rara primeiro. */
    private Actor tag(Match match) {
        if (upset(match) >= UPSET_GAP) return ScreenUI.createBadge(game.skin, "ZEBRA", StyleFactory.WARNING);
        RivalryBook.Rivalry rivalry = game.league.getRivalries().between(match.getHomeTeam(), match.getAwayTeam());
        if (rivalry != null && rivalry.getLevel() >= RivalryBook.CLASSIC_LEVEL) return ScreenUI.createBadge(game.skin, "CLÁSSICO", StyleFactory.DANGER);
        if (Math.abs(match.getHomeGoals() - match.getAwayGoals()) >= ROUT) return ScreenUI.createBadge(game.skin, "GOLEADA", StyleFactory.SUCCESS);
        return new Actor();
    }

    // ---------------------------------------------------------------- classificação

    private Table createStandings() {
        String conference = playerClub.getConference();
        List<StandingsRow> now = game.league.getStandingsBefore(conference, dayAfter(roundDate));
        Map<Club, Integer> before = new HashMap<>();
        List<StandingsRow> previous = game.league.getStandingsBefore(conference, roundDate);
        // Antes do primeiro jogo a ordem é só alfabética: não há de onde ter subido.
        boolean started = false;
        for (int index = 0; index < previous.size(); index++) {
            before.put(previous.get(index).club, index);
            started |= previous.get(index).matches > 0;
        }
        int places = game.league.getConferencePlayoffPlaces(conference);

        Table panel = panel("CONFERÊNCIA " + conference.toUpperCase(PT_BR), null);
        Table header = new Table();
        header.pad(0f, 10f, 0f, 24f);
        header.add().growX();
        for (String title : new String[] {"J", "SG", "PTS"}) header.add(caption(title, Align.center)).width(46f);
        panel.add(header).growX().padBottom(3f).row();
        Table list = new Table();
        list.top();
        for (int index = 0; index < now.size(); index++) {
            StandingsRow standing = now.get(index);
            boolean mine = standing.club == playerClub;
            Table row = mine ? highlighted() : ScreenUI.createRow(index);
            row.pad(2f, 10f, 2f, 0f);
            // A faixa à esquerda marca quem estaria nos playoffs hoje.
            row.add(new Image(StyleFactory.createSolid(index < places ? ScreenUI.SUCCESS : StyleFactory.BORDER_SOFT))).width(4f).growY().padRight(8f);
            row.add(label(String.valueOf(index + 1), "font-bold", ScreenUI.TEXT_BODY, mine ? StyleFactory.PLAYOFF_GOLD : Color.WHITE, Align.right)).width(26f).padRight(8f);
            row.add(movement(started ? before.get(standing.club) - index : 0)).width(42f);
            row.add(crest(standing.club)).size(26f).padRight(9f);
            Label name = label(standing.club.getName(), mine ? "font-bold" : "default", ScreenUI.TEXT_CAPTION, mine ? StyleFactory.SOFT_YELLOW : StyleFactory.CREME_AGED, Align.left);
            name.setEllipsis(true);
            row.add(name).growX().minWidth(0f);
            row.add(label(String.valueOf(standing.matches), "default", ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT, Align.center)).width(46f);
            row.add(label((standing.goalDifference > 0 ? "+" : "") + standing.goalDifference, "default", ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT, Align.center)).width(46f);
            row.add(label(String.valueOf(standing.points), "font-bold", ScreenUI.TEXT_BODY, mine ? StyleFactory.PLAYOFF_GOLD : Color.WHITE, Align.center)).width(46f);
            list.add(row).growX().height(ROW).padBottom(3f).row();
            if (mine) ownRow = row;
        }
        table = scroll(list);
        table.setName("round-table");
        panel.add(table).grow().minHeight(0f).row();
        Table legend = new Table();
        legend.add(new Image(StyleFactory.createSolid(ScreenUI.SUCCESS))).size(4f, 14f).padRight(8f);
        legend.add(caption("Zona de playoffs: " + places + (places == 1 ? " vaga" : " vagas"), Align.left)).left().expandX();
        panel.add(legend).growX().padTop(6f);
        return panel;
    }

    private Label movement(int places) {
        return label(places == 0 ? "-" : (places > 0 ? "▲" : "▼") + Math.abs(places), "font-bold", ScreenUI.TEXT_CAPTION,
            places == 0 ? StyleFactory.TEXT_MUTED : places > 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.left);
    }

    // ---------------------------------------------------------------- destaques

    private Table createHighlights() {
        Table column = new Table();
        Match best = null, surprise = null;
        for (Match match : matches) {
            if (best == null || goals(match) > goals(best)) best = match;
            if (upset(match) > (surprise == null ? 0d : upset(surprise))) surprise = match;
        }
        column.add(createStar()).grow().uniformY().padBottom(10f).row();
        column.add(best == null || goals(best) == 0 ? card("MELHOR JOGO", StyleFactory.GOLD, null, "Nenhum gol na rodada", "As defesas levaram a melhor.")
            : card("MELHOR JOGO", StyleFactory.GOLD, winner(best) == null ? best.getHomeTeam() : winner(best), result(best), goals(best) + (goals(best) == 1 ? " gol na partida" : " gols na partida")))
            .grow().uniformY().padBottom(10f).row();
        Club shock = surprise == null ? null : winner(surprise);
        column.add(shock == null ? card("MAIOR SURPRESA", StyleFactory.WARNING, null, "Sem zebra", "Nenhum time mais fraco venceu.")
            : card("MAIOR SURPRESA", StyleFactory.WARNING, shock, result(surprise),
                shock.getName() + " venceu um rival " + Math.max(1, Math.round(upset(surprise))) + " OVR acima.")).grow().uniformY();
        return column;
    }

    /** Quem mais participou de gols; no empate, vale mais ter marcado e ter vencido. */
    private Table createStar() {
        Map<Player, int[]> work = new LinkedHashMap<>();
        Map<Player, Match> where = new HashMap<>();
        for (Match match : matches) {
            for (Player player : match.getGoalScorers()) if (player != null) { work.computeIfAbsent(player, key -> new int[2])[0]++; where.put(player, match); }
            for (Player player : match.getAssisters()) if (player != null) { work.computeIfAbsent(player, key -> new int[2])[1]++; where.put(player, match); }
        }
        Player star = null;
        int top = 0;
        for (Map.Entry<Player, int[]> entry : work.entrySet()) {
            Club winner = winner(where.get(entry.getKey()));
            int score = entry.getValue()[0] * 6 + entry.getValue()[1] * 4 + (winner != null && winner == clubOf(entry.getKey(), where.get(entry.getKey())) ? 1 : 0);
            if (score > top) { top = score; star = entry.getKey(); }
        }
        if (star == null) return card("★ CRAQUE DA RODADA", StyleFactory.PLAYOFF_GOLD, null, "Ninguém marcou", "Nenhuma bola na rede.");
        int goals = work.get(star)[0], assists = work.get(star)[1];
        String detail = goals == 0 ? "" : goals + (goals == 1 ? " gol" : " gols");
        if (assists > 0) detail += (detail.isEmpty() ? "" : "  •  ") + assists + (assists == 1 ? " assistência" : " assistências");
        Club club = clubOf(star, where.get(star));
        return card("★ CRAQUE DA RODADA", StyleFactory.PLAYOFF_GOLD, club, star.getName(), detail + (club == null ? "" : "\n" + club.getName()));
    }

    private Table card(String title, Color color, Club club, String main, String detail) {
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(new Color(StyleFactory.SURFACE).lerp(color, .10f), new Color(StyleFactory.BORDER_SOFT).lerp(color, .5f)));
        card.pad(6f, 16f, 6f, 16f);
        Table texts = new Table();
        texts.add(label(title, "font-bold", ScreenUI.TEXT_CAPTION, color, Align.left)).growX().row();
        Label name = label(main, "font-bold", ScreenUI.TEXT_VALUE, Color.WHITE, Align.left);
        name.setWrap(true);
        texts.add(name).growX().minWidth(0f).padTop(5f).row();
        Label info = label(detail, "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.left);
        info.setWrap(true);
        texts.add(info).growX().minWidth(0f).padTop(4f);
        card.add(texts).growX().minWidth(0f);
        if (club != null) card.add(crest(club)).size(84f).padLeft(14f);
        Motion.reveal(card, .55f + highlights++ * .2f);
        return card;
    }
    private int highlights;

    // ---------------------------------------------------------------- a seguir

    private Table createNext() {
        Table bar = ScreenUI.createSubtlePanel();
        bar.pad(8f, 18f, 8f, 18f);
        Match next = game.league.getNextMatchForClub(playerClub);
        boolean regular = next != null && "REGULAR".equals(next.getStage());
        if (regular) {
            boolean home = next.getHomeTeam() == playerClub;
            Club rival = home ? next.getAwayTeam() : next.getHomeTeam();
            bar.add(crest(rival)).size(64f).padRight(16f);
            String stake = RoundStory.nextStake(game.league, playerClub);
            bar.add(lines("PRÓXIMO JOGO  •  RODADA " + game.league.getRoundNumberForDate(next.getDate()) + "  •  "
                    + new SimpleDateFormat("dd/MM", PT_BR).format(next.getDate()) + (home ? "  •  EM CASA" : "  •  FORA"), rival.getName(), stake.isEmpty() ? null : stake))
                .grow().uniformX().minWidth(0f);
        } else {
            bar.add(lines("A SEGUIR", "PLAYOFFS".equals(game.league.getCurrentStage()) || next != null ? "Playoffs" : "Fim da temporada regular",
                "Acompanhe o calendário da liga.")).grow().uniformX().minWidth(0f);
        }
        List<CareerBook.Goal> closest = game.managerCareer.getBook().closest(game.managerCareer, 1);
        if (!closest.isEmpty()) {
            bar.add(new Image(StyleFactory.createSolid(StyleFactory.BORDER_SOFT))).width(1f).growY().pad(4f, 18f, 4f, 18f);
            bar.add(lines("CONQUISTA PRÓXIMA", closest.get(0).getTitle(), game.managerCareer.getBook().remaining(game.managerCareer, closest.get(0))))
                .grow().uniformX().minWidth(0f);
        }
        return bar;
    }

    private Table lines(String caption, String main, String detail) {
        Table texts = new Table();
        texts.add(caption(caption, Align.left)).growX().minWidth(0f).row();
        Label name = label(main, "font-bold", ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left);
        name.setEllipsis(true);
        texts.add(name).growX().minWidth(0f).padTop(2f).row();
        if (detail == null) return texts;
        Label info = label(detail, "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_PRIMARY, Align.left);
        info.setEllipsis(true);
        texts.add(info).growX().minWidth(0f).padTop(2f);
        return texts;
    }

    // ---------------------------------------------------------------- apoio

    private Table panel(String title, String detail) {
        Table panel = ScreenUI.createSubtlePanel();
        panel.top().pad(12f, 14f, 10f, 14f);
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, title)).left().expandX();
        if (detail != null) heading.add(caption(detail, Align.right)).right();
        panel.add(heading).growX().padBottom(8f).row();
        return panel;
    }

    private static Table highlighted() {
        Table row = new Table();
        row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.DARK_GOLD));
        return row;
    }

    private ScrollPane scroll(Table list) {
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        return scroll;
    }

    private Label caption(String text, int align) {
        Label label = label(text, "default", ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT, align);
        label.setEllipsis(true);
        return label;
    }

    private Label label(String text, String style, float scale, Color color, int align) {
        Label label = new Label(text, game.skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(align);
        return label;
    }

    private Image crest(Club club) {
        if (!crests.containsKey(club)) {
            Texture texture = null;
            try {
                if (club.getLogoPath() != null && Gdx.files.internal(club.getLogoPath()).exists()) texture = ClubLogoAssets.load(club.getLogoPath());
            } catch (RuntimeException unavailable) { Gdx.app.error("RoundSummary", "Escudo indisponível: " + club.getName(), unavailable); }
            crests.put(club, texture);
        }
        Texture texture = crests.get(club);
        Image image = texture == null ? new Image() : new Image(new TextureRegionDrawable(texture));
        image.setScaling(Scaling.fit);
        return image;
    }

    private Match matchOf(Club club) {
        for (Match match : matches) if (match.getHomeTeam() == club || match.getAwayTeam() == club) return match;
        return null;
    }

    private static int goals(Match match) { return match.getHomeGoals() + match.getAwayGoals(); }

    private static Club winner(Match match) {
        return match.getHomeGoals() > match.getAwayGoals() ? match.getHomeTeam() : match.getAwayGoals() > match.getHomeGoals() ? match.getAwayTeam() : null;
    }

    private static Club clubOf(Player player, Match match) {
        if (match.getParticipantsForClub(match.getHomeTeam()).contains(player)) return match.getHomeTeam();
        if (match.getParticipantsForClub(match.getAwayTeam()).contains(player)) return match.getAwayTeam();
        return player.getCurrentClub();
    }

    /** Quanto o vencedor era mais fraco que o vencido; zero ou menos quando deu a lógica. */
    private static double upset(Match match) {
        Club winner = winner(match);
        if (winner == null) return 0d;
        return (winner == match.getHomeTeam() ? match.getAwayTeam() : match.getHomeTeam()).getOverall() - winner.getOverall();
    }

    private static String result(Match match) {
        return match.getHomeTeam().getName() + "  " + match.getHomeGoals() + "\n" + match.getAwayTeam().getName() + "  " + match.getAwayGoals();
    }

    private static Date dayAfter(Date date) {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(java.util.Calendar.DATE, 1);
        return calendar.getTime();
    }

    /** As texturas valem até o fim do esmaecer: só saem quando o diálogo deixa a cena. */
    @Override protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage != null) return;
        for (Texture texture : crests.values()) if (texture != null) texture.dispose();
        crests.clear();
    }
}
