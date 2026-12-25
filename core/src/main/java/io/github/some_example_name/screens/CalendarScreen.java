package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueExpansionService;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.OffseasonPhase;
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Um mês por vez, com os jogos do clube em destaque e o dia escolhido ao lado. */
public class CalendarScreen implements Screen {
    private static final String[] MONTHS = {"JANEIRO", "FEVEREIRO", "MARÇO", "ABRIL", "MAIO", "JUNHO", "JULHO",
        "AGOSTO", "SETEMBRO", "OUTUBRO", "NOVEMBRO", "DEZEMBRO"};
    private static final String[] WEEKDAYS = {"DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB"};
    /** Competição, trocas, renovações, free agency e draft em cada mês. */
    private static final String[][] WINDOWS = {
        {"Temporada regular", "Abertas", "Abertas", "Fechada", "Prospecção"},
        {"Playoffs", "Encerradas", "Encerradas", "Fechada", "Prospecção"},
        {"Offseason", "Abertas", "Só jogadores próprios", "Propostas dia 6", "Prospecção"},
        {"Draft e offseason", "Abertas", "Abertas", "Aberta", "Draft"}
    };

    private final Main game;
    private final Club playerClub;
    private final Stage stage = new Stage(new ResponsiveViewport());
    private final Map<String, Texture> logos = new HashMap<>();
    private final int today, currentYear;
    /** Jogos por dia do ano, para não percorrer a agenda inteira a cada célula. */
    private final Map<Integer, List<Match>> matches = new HashMap<>();
    private int month, selectedDay;
    private boolean yearView;

    public CalendarScreen(Main game, Club playerClub) {
        this.game = game;
        this.playerClub = playerClub;
        currentYear = game.league.getCurrentSeason();
        Calendar calendar = Calendar.getInstance();
        for (Match match : game.league.getSchedule()) {
            if (match.getDate() == null) continue;
            calendar.setTime(match.getDate());
            matches.computeIfAbsent(calendar.get(Calendar.DAY_OF_YEAR), day -> new ArrayList<>()).add(match);
        }
        Date date = game.league.getCurrentDate();
        if (date != null) calendar.setTime(date);
        else calendar.set(currentYear, Calendar.JANUARY, 1);
        today = calendar.get(Calendar.DAY_OF_YEAR);
        month = calendar.get(Calendar.MONTH);
        selectedDay = today;
        Match next = nextOwnMatch();
        if (next != null) {
            // Abre no próximo compromisso, que é o que se procura aqui.
            calendar.setTime(next.getDate());
            month = calendar.get(Calendar.MONTH);
            selectedDay = calendar.get(Calendar.DAY_OF_YEAR);
        }
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
    }

    private void refreshUI() {
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "CALENDÁRIO DE JOGOS", "TEMPORADA " + currentYear + (OffseasonPhase.isOffseason(game.league) ? "  •  OFF SEASON" : "  •  RODADA " + game.league.getCurrentRound())))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        page.add(createControls()).growX().height(66f).padBottom(10f).row();
        if (yearView) {
            page.add(createYear()).grow().minHeight(0f);
        } else {
            Table body = new Table();
            body.add(createMonth()).grow().minWidth(0f).padRight(10f);
            body.add(createSide()).width(440f).growY();
            page.add(body).grow().minHeight(0f);
        }
        root.add(page);
        NavigationDrawer.attach(stage, game, playerClub, "CALENDÁRIO");
    }

    private Table createControls() {
        Table bar = ScreenUI.createPanel();
        bar.pad(8f, 14f, 8f, 14f);
        if (!yearView) {
            bar.add(button("<", month == 0, () -> openMonth(month - 1))).size(56f, 46f);
            Label name = new Label(MONTHS[month], game.skin, "font-title");
            name.setFontScale(ScreenUI.TEXT_HEADING);
            name.setColor(StyleFactory.GOLD);
            name.setAlignment(Align.center);
            bar.add(name).width(230f);
            bar.add(button(">", month == 11, () -> openMonth(month + 1))).size(56f, 46f).padRight(14f);
            bar.add(button("HOJE", false, () -> {
                Calendar calendar = dayOfYear(today);
                month = calendar.get(Calendar.MONTH);
                selectedDay = today;
                refreshUI();
            })).size(110f, 46f);
        } else {
            bar.add(ScreenUI.createSectionTitle(game.skin, "O ANO DA WFL")).left();
        }
        bar.add().expandX();
        if (!yearView) {
            legend(bar, ScreenUI.SUCCESS, "Vitória");
            legend(bar, StyleFactory.SOFT_YELLOW, "Empate");
            legend(bar, ScreenUI.DANGER, "Derrota");
            legend(bar, StyleFactory.GOLD, "Próximo jogo");
        }
        bar.add(button(yearView ? "VER O MÊS" : "VER O ANO", false, () -> { yearView = !yearView; refreshUI(); })).size(170f, 46f).padLeft(10f);
        return bar;
    }

    private void legend(Table bar, Color color, String text) {
        bar.add(new Image(StyleFactory.createSolid(color))).size(12f).padRight(7f);
        bar.add(ScreenUI.createSubtitle(game.skin, text)).padRight(18f);
    }

    private TextButton button(String text, boolean blocked, Runnable action) {
        TextButton button = ScreenUI.createSecondaryButton(game.skin, text);
        button.setDisabled(blocked);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!button.isDisabled()) action.run(); }
        });
        return button;
    }

    private void openMonth(int target) {
        month = target;
        Calendar first = Calendar.getInstance();
        first.clear();
        first.set(currentYear, month, 1);
        int start = first.get(Calendar.DAY_OF_YEAR), length = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        selectedDay = start;
        for (int day = start + length - 1; day >= start; day--) if (ownMatch(day) != null) selectedDay = day;
        refreshUI();
    }

    // ---------------------------------------------------------------- mês

    private Table createMonth() {
        Table grid = ScreenUI.createPanel();
        grid.top().pad(10f);
        for (String name : WEEKDAYS) {
            grid.add(ScreenUI.createBoldValue(game.skin, name, ScreenUI.MUTED_TEXT, Align.center)).growX().uniformX().height(28f);
        }
        grid.row();
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(currentYear, month, 1);
        int blanks = calendar.get(Calendar.DAY_OF_WEEK) - 1, length = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int first = calendar.get(Calendar.DAY_OF_YEAR), cells = (blanks + length + 6) / 7 * 7;
        for (int cell = 0; cell < cells; cell++) {
            int day = cell - blanks + 1;
            Actor content = day < 1 || day > length ? new Actor() : createDay(day, first + day - 1);
            grid.add(content).grow().uniform().minSize(0f).pad(3f);
            if (cell % 7 == 6) grid.row();
        }
        return grid;
    }

    private Table createDay(int day, int key) {
        Match own = ownMatch(key);
        boolean next = own != null && own == nextOwnMatch();
        Color edge = key == selectedDay ? StyleFactory.CREME_AGED : next ? StyleFactory.GOLD
            : own != null ? StyleFactory.BORDER_STRONG : StyleFactory.BORDER_SUBTLE;
        Table cell = new Table();
        cell.background(StyleFactory.createRoundedPanel(next ? StyleFactory.SELECTED : own != null ? StyleFactory.SURFACE_ACTIVE : StyleFactory.SURFACE_DEEP, edge));
        cell.pad(6f, 10f, 6f, 10f);
        cell.top();

        Table top = new Table();
        top.add(ScreenUI.createBoldValue(game.skin, String.valueOf(day),
            key == today ? StyleFactory.GOLD : key < today ? ScreenUI.MUTED_TEXT : StyleFactory.TEXT_PRIMARY, Align.left)).left().expandX();
        String event = eventOf(key);
        if (event != null) top.add(small(event, ScreenUI.WARNING)).right();
        else if (key == today) top.add(small("HOJE", StyleFactory.GOLD)).right();
        else if (own != null) top.add(small(own.getHomeTeam() == playerClub ? "CASA" : "FORA", ScreenUI.MUTED_TEXT)).right();
        cell.add(top).growX().row();

        if (own != null) {
            Club rival = own.getHomeTeam() == playerClub ? own.getAwayTeam() : own.getHomeTeam();
            Table match = new Table();
            Image crest = new Image(new TextureRegionDrawable(logo(rival)));
            crest.setScaling(Scaling.fit);
            match.add(crest).size(84f).pad(-10f).padRight(6f);
            if (own.isPlayed()) match.add(ScreenUI.createBadge(game.skin, score(own), resultColor(own))).height(32f);
            else match.add(ScreenUI.createBoldValue(game.skin, "x", StyleFactory.SOFT_YELLOW, Align.center));
            cell.add(match).expand().row();
            Label name = small(rival.getName(), StyleFactory.TEXT_SECONDARY);
            name.setEllipsis(true);
            name.setAlignment(Align.center);
            cell.add(name).growX().minWidth(0f);
        } else {
            cell.add().expand().row();
            int count = matches.getOrDefault(key, new ArrayList<>()).size();
            if (count > 0) cell.add(small(count + (count == 1 ? " jogo da liga" : " jogos da liga"), ScreenUI.MUTED_TEXT)).left().bottom();
        }
        cell.setTouchable(Touchable.enabled);
        cell.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { selectedDay = key; refreshUI(); }
        });
        return cell;
    }

    private Label small(String text, Color color) {
        Label label = ScreenUI.createSubtitle(game.skin, text);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        label.setColor(color);
        return label;
    }

    /** Datas que mudam o que o clube pode fazer. */
    private String eventOf(int key) {
        Calendar calendar = dayOfYear(key);
        int month = calendar.get(Calendar.MONTH), day = calendar.get(Calendar.DAY_OF_MONTH);
        if (month == SeasonCalendar.TRADE_DEADLINE_MONTH && day == SeasonCalendar.TRADE_DEADLINE_DAY) return "FIM DAS TROCAS";
        if (month == Calendar.NOVEMBER && day == SeasonCalendar.OFFERS_DAY) return "PROPOSTAS";
        if (month == Calendar.NOVEMBER && day == SeasonCalendar.SIGNING_DAY) return "ASSINATURAS";
        if (month == Calendar.NOVEMBER && day == 1 && LeagueExpansionService.isExpansionYear(currentYear + 1)) return "EXPANSÃO";
        if (month == Calendar.NOVEMBER && day == 1) return "OFF SEASON";
        if (month == Calendar.DECEMBER && day == 1) return "LOTERIA";
        if (month == Calendar.DECEMBER && day == 20) return "DRAFT";
        if (month == Calendar.DECEMBER && day == 21) return "SEDE DA FINAL";
        return null;
    }

    // ---------------------------------------------------------------- dia e resumo do mês

    private Table createSide() {
        Table side = new Table();
        Calendar calendar = dayOfYear(selectedDay);
        List<Match> games = matches.getOrDefault(selectedDay, new ArrayList<>());
        Table day = ScreenUI.createPanel();
        day.top().pad(12f, 14f, 12f, 14f);
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, calendar.get(Calendar.DAY_OF_MONTH) + " DE " + MONTHS[calendar.get(Calendar.MONTH)])).left().expandX();
        heading.add(ScreenUI.createSubtitle(game.skin, WEEKDAYS[calendar.get(Calendar.DAY_OF_WEEK) - 1])).right();
        day.add(heading).growX().padBottom(8f).row();
        String event = eventOf(selectedDay);
        if (event != null) day.add(ScreenUI.createBoldValue(game.skin, event, ScreenUI.WARNING, Align.left)).left().padBottom(8f).row();

        boolean offseason = calendar.get(Calendar.MONTH) >= Calendar.NOVEMBER;
        if (offseason) {
            OffseasonPhase phase = OffseasonPhase.at(calendar.getTime());
            day.add(ScreenUI.createBoldValue(game.skin, phase.title + "  •  " + phase.date, StyleFactory.SOFT_YELLOW, Align.left)).left().padBottom(4f).row();
            Label task = ScreenUI.createSubtitle(game.skin, phase.description);
            task.setWrap(true);
            day.add(task).growX().padBottom(8f).row();
        }

        Table list = new Table();
        list.top();
        Match own = ownMatch(selectedDay);
        if (own != null) list.add(matchRow(own, 0)).growX().height(50f).padBottom(6f).row();
        for (Match match : games) if (match != own) list.add(matchRow(match, list.getRows())).growX().height(42f).padBottom(3f).row();
        if (games.isEmpty() && !offseason) list.add(ScreenUI.createSubtitle(game.skin, "Nenhuma partida neste dia.")).left().padTop(6f);
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        day.add(scroll).grow();
        side.add(day).grow().minHeight(0f).padBottom(10f).row();

        Table summary = ScreenUI.createPanel();
        summary.top().pad(12f, 14f, 12f, 14f);
        summary.add(ScreenUI.createSectionTitle(game.skin, "O MÊS DO CLUBE")).left().padBottom(8f).row();
        int wins = 0, draws = 0, losses = 0, left = 0;
        for (Map.Entry<Integer, List<Match>> entry : matches.entrySet()) {
            Match match = ownMatch(entry.getKey());
            if (match == null || dayOfYear(entry.getKey()).get(Calendar.MONTH) != month) continue;
            if (!match.isPlayed()) left++;
            else if (outcome(match) > 0) wins++;
            else if (outcome(match) == 0) draws++;
            else losses++;
        }
        Table numbers = new Table();
        numbers.add(ScreenUI.createStatusBox(game.skin, "VITÓRIAS", String.valueOf(wins), ScreenUI.SUCCESS)).grow().uniformX().padRight(6f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "EMPATES", String.valueOf(draws), StyleFactory.SOFT_YELLOW)).grow().uniformX().padRight(6f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "DERROTAS", String.valueOf(losses), ScreenUI.DANGER)).grow().uniformX().padRight(6f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "A JOGAR", String.valueOf(left), StyleFactory.TEXT_PRIMARY)).grow().uniformX();
        summary.add(numbers).growX().height(66f).padBottom(8f).row();
        String[] window = windowsOf(month);
        info(summary, "Trocas", month == Calendar.SEPTEMBER ? "Até dia 15" : window[1]);
        info(summary, "Renovações", window[2]);
        info(summary, "Free agency", window[3]);
        side.add(summary).growX();
        return side;
    }

    private void info(Table table, String name, String value) {
        Table row = new Table();
        row.add(ScreenUI.createSubtitle(game.skin, name)).left().expandX();
        row.add(ScreenUI.createBoldValue(game.skin, value, windowColor(value), Align.right)).right();
        table.add(row).growX().height(29f).row();
    }

    private Table matchRow(Match match, int index) {
        boolean mine = isMine(match);
        Table row = ScreenUI.createRow(index);
        if (mine) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.DARK_GOLD));
        team(row, match.getHomeTeam(), Align.right);
        row.add(ScreenUI.createBoldValue(game.skin, match.isPlayed() ? match.getHomeGoals() + " - " + match.getAwayGoals() : "x",
            match.isPlayed() ? StyleFactory.TEXT_PRIMARY : ScreenUI.MUTED_TEXT, Align.center)).width(66f);
        team(row, match.getAwayTeam(), Align.left);
        return row;
    }

    private void team(Table row, Club club, int align) {
        Label name = ScreenUI.createBoldValue(game.skin, club.getName(), club == playerClub ? StyleFactory.GOLD : StyleFactory.CREME_AGED, align);
        name.setFontScale(ScreenUI.TEXT_CAPTION);
        name.setEllipsis(true);
        row.add(name).growX().uniformX().minWidth(0f).pad(0f, 6f, 0f, 6f);
    }

    // ---------------------------------------------------------------- ano

    private Table createYear() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(14f);
        for (int index = 0; index < 12; index++) {
            final int target = index;
            String[] window = windowsOf(index);
            boolean now = index == dayOfYear(today).get(Calendar.MONTH);
            Table card = new Table();
            card.background(StyleFactory.createRoundedPanel(now ? StyleFactory.SELECTED : StyleFactory.SURFACE_RAISED, now ? StyleFactory.GOLD : StyleFactory.BORDER_SUBTLE));
            card.top().pad(12f, 16f, 12f, 16f);
            card.add(ScreenUI.createSectionTitle(game.skin, MONTHS[index])).left().row();
            card.add(ScreenUI.createSubtitle(game.skin, window[0])).left().padBottom(8f).row();
            info(card, "Trocas", index == Calendar.SEPTEMBER ? "Até dia 15" : window[1]);
            info(card, "Renovações", window[2]);
            info(card, "Free agency", window[3]);
            info(card, "Draft", index == Calendar.NOVEMBER && LeagueExpansionService.isExpansionYear(currentYear + 1) ? "Expansão da liga" : window[4]);
            card.setTouchable(Touchable.enabled);
            card.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { yearView = false; openMonth(target); }
            });
            panel.add(Motion.cascade(card)).grow().uniform().pad(5f);
            if (index % 4 == 3) panel.row();
        }
        return panel;
    }

    private static String[] windowsOf(int month) {
        return WINDOWS[month < Calendar.OCTOBER ? 0 : month - Calendar.OCTOBER + 1];
    }

    private static Color windowColor(String status) {
        if (status.startsWith("Encerr") || status.startsWith("Fechad")) return ScreenUI.DANGER;
        if (status.startsWith("Abert")) return ScreenUI.SUCCESS;
        return "Prospecção".equals(status) ? ScreenUI.MUTED_TEXT : StyleFactory.SOFT_YELLOW;
    }

    // ---------------------------------------------------------------- apoio

    private Calendar dayOfYear(int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(Calendar.YEAR, currentYear);
        calendar.set(Calendar.DAY_OF_YEAR, day);
        return calendar;
    }

    private boolean isMine(Match match) { return match.getHomeTeam() == playerClub || match.getAwayTeam() == playerClub; }

    private Match ownMatch(int day) {
        for (Match match : matches.getOrDefault(day, new ArrayList<>())) if (isMine(match)) return match;
        return null;
    }

    private Match nextOwnMatch() {
        for (Match match : game.league.getSchedule()) if (!match.isPlayed() && match.getDate() != null && isMine(match)) return match;
        return null;
    }

    private int outcome(Match match) {
        boolean home = match.getHomeTeam() == playerClub;
        int difference = match.getHomeGoals() - match.getAwayGoals();
        if (difference == 0 && match.hasPenaltyShootout()) difference = match.getHomePenaltyGoals() - match.getAwayPenaltyGoals();
        return home ? difference : -difference;
    }

    private Color resultColor(Match match) {
        int outcome = outcome(match);
        return outcome > 0 ? ScreenUI.SUCCESS : outcome < 0 ? ScreenUI.DANGER : StyleFactory.SOFT_YELLOW;
    }

    /** Sempre com os gols do seu clube primeiro. */
    private String score(Match match) {
        return match.getHomeTeam() == playerClub ? match.getHomeGoals() + " - " + match.getAwayGoals()
            : match.getAwayGoals() + " - " + match.getHomeGoals();
    }

    private Texture logo(Club club) { return logos.computeIfAbsent(club.getLogoPath(), ClubLogoAssets::load); }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }
    @Override public void dispose() {
        stage.dispose();
        for (Texture logo : logos.values()) logo.dispose();
    }
}
