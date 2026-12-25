package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.engine.MatchOddsService;
import io.github.some_example_name.model.AttendanceService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Formation;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.RivalryBook;
import io.github.some_example_name.model.StandingsRow;
import io.github.some_example_name.model.TechnicalAttributes;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.InfoTooltips;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;
import io.github.some_example_name.world.StadiumBackdrop;
import io.github.some_example_name.world.StadiumScene;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** A chegada ao estádio: os dois escudos frente a frente, o duelo da partida e as escalações. */
public class PreMatchScreen implements Screen {
    private static final List<String> DEFAULT_SLOTS =
        Arrays.asList("GK", "LB", "CB", "CB", "RB", "CM", "CM", "CM", "LW", "ST", "RW");
    private static final float SIDE = 42f;

    private final Main game;
    private final Match match;
    private final Club playerClub;
    private final Stage stage;
    private final StadiumBackdrop backdrop = new StadiumBackdrop();
    private ClubColors[] colors;

    public PreMatchScreen(Main game, Match match, Club playerClub) {
        this.game = game;
        this.match = match;
        this.playerClub = playerClub;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        /* A prévia precisa refletir a escalação que realmente entrará em
         * campo. Antes, a recomposição da IA ocorria apenas na MatchScreen e
         * esta tela ainda mostrava os buracos deixados por indisponíveis. */
        game.matchEngine.prepareLineupsForPreview(match);
        match.getHomeTeam().ensureSquadNumbers();
        match.getAwayTeam().ensureSquadNumbers();
        AttendanceService.ensureAttendance(game.league, match);
        colors = ClubColors.forMatch(match.getHomeTeam(), match.getAwayTeam());
        buildUI();
    }

    private void buildUI() {
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);

        Club home = match.getHomeTeam();
        int season = game.league == null ? 1969 : game.league.getCurrentSeason();
        float crowd = match.getAttendance() / (float) Math.max(1, home.getOperationalStadiumCapacity());
        // O estádio do mandante atrás de tudo; a câmera desce do alto até a arquibancada.
        backdrop.stadium(StadiumScene.Spec.of(home, season), crowd, MatchCinema.isNight(match))
            .dim(.16f, .80f).pace(.9f, 1.2f);
        backdrop.shot(-20f, 40f, .95f, 0f, .05f).cut().shot(28f, 23f, .56f, 0f, .16f);
        root.add(backdrop);

        Table page = new Table();
        page.top().pad(14f, SIDE, 12f, SIDE);
        page.add(createHeader()).growX().height(60f).padBottom(8f).row();
        page.add(createMatchHero()).growX().height(328f).padBottom(10f).row();

        Table middle = new Table();
        middle.add(createTeamColumn(home)).width(590f).growY().padRight(10f);
        middle.add(createCenterColumn()).grow().minWidth(0f).padRight(10f);
        middle.add(createTeamColumn(match.getAwayTeam())).width(590f).growY();
        page.add(middle).grow().minHeight(0f).padBottom(10f).row();
        page.add(createActions()).growX().height(60f);
        root.add(page);
    }

    // ---------------------------------------------------------------- cabeçalho e confronto

    private Table createHeader() {
        String date = match.getDate() == null ? "DATA NÃO DEFINIDA"
            : new SimpleDateFormat("dd 'DE' MMMM 'DE' yyyy", new Locale("pt", "BR")).format(match.getDate()).toUpperCase(new Locale("pt", "BR"));
        int rivalry = getRivalryLevel();
        return ScreenUI.createHeader(game.skin,
            "WFL • RODADA " + (game.league != null ? game.league.getCurrentRound() : 1)
                + (rivalry >= RivalryBook.CLASSIC_LEVEL ? " • CLÁSSICO" : rivalry > 0 ? " • RIVALIDADE" : ""), date);
    }

    private Stack createMatchHero() {
        Club home = match.getHomeTeam(), away = match.getAwayTeam();
        Stack hero = new Stack();
        hero.setName("prematch-hero");
        Table fields = new Table();
        fields.add(createTeamField(colors[0])).grow().uniformX();
        fields.add(createTeamField(colors[1])).grow().uniformX();
        hero.add(fields);

        Table content = new Table();
        content.add(createTeamHero(home, colors[0], true)).grow().uniformX().minWidth(0f);
        content.add(createMatchCenter()).width(430f).growY();
        content.add(createTeamHero(away, colors[1], false)).grow().uniformX().minWidth(0f);
        hero.add(content);
        return hero;
    }

    private Image createTeamField(ClubColors club) {
        Color shade = new Color(club.shirt).lerp(StyleFactory.SURFACE_DEEP, .66f);
        shade.a = .64f;
        return new Image(StyleFactory.createRoundedPanel(shade, new Color(club.accent.r, club.accent.g, club.accent.b, .55f)));
    }

    /** Escudo do lado de fora e nome voltado para o centro, como em um letreiro de transmissão. */
    private Table createTeamHero(Club team, ClubColors club, boolean home) {
        ClubCrest crest = new ClubCrest(team).glow(new Color(club.accent.r, club.accent.g, club.accent.b, .34f));
        crest.setName(home ? "prematch-home-crest" : "prematch-away-crest");
        if (Motion.isEnabled()) {
            crest.setScale(.55f);
            crest.getColor().a = 0f;
            crest.addAction(Actions.sequence(Actions.delay(home ? .15f : .30f), Actions.parallel(
                Actions.fadeIn(.35f), Actions.scaleTo(1f, 1f, .55f, Interpolation.swingOut))));
        }
        int align = home ? Align.left : Align.right;
        Table copy = new Table();
        copy.align(align);
        Label side = ScreenUI.createBoldValue(game.skin, home ? "MANDANTE" : "VISITANTE", StyleFactory.SOFT_YELLOW, align);
        side.setFontScale(ScreenUI.TEXT_BODY);
        copy.add(side).align(align).row();
        Label name = new Label(team.getName().toUpperCase(Locale.ROOT), game.skin, "font-title");
        name.setFontScale(ScreenUI.TEXT_SUBTITLE);
        name.setWrap(true);
        name.setAlignment(align);
        name.setColor(Color.WHITE);
        copy.add(name).growX().minWidth(0f).padTop(2f).padBottom(6f).row();
        Label info = ScreenUI.createBoldValue(game.skin, standing(team), StyleFactory.CREME_AGED, align);
        info.setFontScale(ScreenUI.TEXT_VALUE);
        copy.add(info).align(align).padBottom(9f).row();
        copy.add(createRecentForm(team)).align(align);

        Table box = new Table();
        box.pad(14f, 26f, 14f, 26f);
        if (home) box.add(crest).size(276f).padRight(24f);
        box.add(copy).growX().minWidth(0f);
        if (!home) box.add(crest).size(276f).padLeft(24f);
        return box;
    }

    private String standing(Club team) {
        if (game.league == null) return "";
        List<StandingsRow> standings = game.league.getFullStandings(null);
        for (int index = 0; index < standings.size(); index++) {
            if (standings.get(index).club != team) continue;
            StandingsRow row = standings.get(index);
            return (index + 1) + "º LUGAR  •  " + row.points + (row.points == 1 ? " PONTO" : " PONTOS");
        }
        return "";
    }

    private Table createMatchCenter() {
        Table center = new Table();
        center.background(StyleFactory.createRoundedPanel(new Color(.03f, .065f, .05f, .93f), StyleFactory.GOLD));
        center.pad(12f, 20f, 12f, 20f);
        int rivalryLevel = getRivalryLevel();
        if (rivalryLevel > 0) center.add(createRivalryPresentation(rivalryLevel)).growX().height(62f).padBottom(6f).row();
        // Em rivalidades a faixa toma o lugar do VS; os dois juntos não cabem no quadro.
        else {
            Label versus = new Label("VS", game.skin, "font-title");
            versus.setFontScale(1.25f);
            versus.setColor(StyleFactory.SOFT_YELLOW);
            center.add(versus).padBottom(2f).row();
        }
        Label venue = ScreenUI.createBoldValue(game.skin, match.getHomeTeam().getStadiumName(), Color.WHITE, Align.center);
        venue.setEllipsis(true);
        venue.setFontScale(ScreenUI.TEXT_VALUE);
        center.add(venue).growX().minWidth(0f).row();
        center.add(createAttendance()).growX().padTop(3f).padBottom(10f).row();

        int[] odds = odds(match.getHomeTeam(), match.getAwayTeam());
        center.add(ScreenUI.createSubtitle(game.skin, "CHANCE DE VITÓRIA")).padBottom(3f).row();
        Table values = new Table();
        values.add(createOddsValue(shortName(match.getHomeTeam()), odds[0], colors[0].accent, Align.left)).growX().uniformX();
        values.add(createOddsValue("EMPATE", odds[1], StyleFactory.CREME_AGED, Align.center)).growX().uniformX();
        values.add(createOddsValue(shortName(match.getAwayTeam()), odds[2], colors[1].accent, Align.right)).growX().uniformX();
        center.add(values).growX().row();
        Table bar = new Table();
        float width = 386f;
        Color[] tints = {colors[0].accent, StyleFactory.BORDER_STRONG, colors[1].accent};
        for (int index = 0; index < 3; index++) {
            Image part = new Image(StyleFactory.createSolid(tints[index]));
            bar.add(part).width(Math.max(4f, width * odds[index] / 100f - 3f)).height(12f).padRight(index < 2 ? 3f : 0f);
        }
        center.add(bar).padTop(6f);
        return center;
    }

    private Table createAttendance() {
        int capacity = match.getHomeTeam().getOperationalStadiumCapacity(), attendance = match.getAttendance();
        boolean soldOut = capacity > 0 && attendance >= capacity;
        Table box = new Table();
        Label value = ScreenUI.createSubtitle(game.skin, "Público previsto: " + number(attendance)
            + (soldOut ? "  •  LOTADO" : " de " + number(capacity)));
        value.setColor(soldOut ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW);
        box.add(value);
        return box;
    }

    private static String number(int value) {
        return String.format(Locale.ROOT, "%,d", Math.max(0, value)).replace(',', '.');
    }

    private Table createOddsValue(String label, int percentage, Color color, int align) {
        Table box = new Table();
        Label value = new Label(percentage + "%", game.skin, "font-title");
        value.setFontScale(ScreenUI.TEXT_SUBTITLE);
        value.setColor(color);
        box.add(value).expandX().align(align).row();
        Label name = ScreenUI.createSubtitle(game.skin, label);
        name.setColor(StyleFactory.CREME_AGED);
        box.add(name).expandX().align(align);
        return box;
    }

    private Table createRivalryPresentation(int level) {
        RivalryBook.Rivalry rivalry = game.league.getRivalries().between(playerClub, getPlayerOpponent());
        Table banner = new Table();
        banner.background(StyleFactory.createRoundedPanel(StyleFactory.DANGER_SURFACE, level >= 5 ? StyleFactory.DANGER : StyleFactory.GOLD));
        banner.pad(5f, 12f, 5f, 12f);
        Label title = new Label(rivalry.getLabel(), game.skin, "font-bold");
        title.setFontScale(ScreenUI.TEXT_VALUE);
        title.setColor(level >= 5 ? StyleFactory.DANGER : StyleFactory.SOFT_YELLOW);
        title.setAlignment(Align.center);
        banner.add(title).colspan(2).growX().center().row();

        String own = playerClub.getName(), other = rivalry.opponentOf(own);
        RivalryBook.Decision wound = rivalry.getOpenWound(own, game.league.getCurrentSeason());
        String record = wound != null ? "REVANCHE DE " + wound.getSeason()
            : rivalry.getMatches() == 0 ? "PRIMEIRO DUELO"
            : rivalry.getWins(own) + "V  " + rivalry.getDraws() + "E  " + rivalry.getWins(other) + "D";
        Label pairing = ScreenUI.createSubtitle(game.skin, record);
        pairing.setColor(StyleFactory.CREME_AGED);
        banner.add(pairing).growX().left().padTop(3f);
        Table meter = new Table();
        for (int index = 0; index < 5; index++) {
            Color color = index < level ? level >= 5 ? StyleFactory.DANGER : StyleFactory.GOLD : StyleFactory.TRACK;
            meter.add(new Image(StyleFactory.createSolid(color))).width(13f).height(7f).padLeft(2f);
        }
        banner.add(meter).right().padTop(3f);
        return banner;
    }

    private int getRivalryLevel() { return game.league.getRivalries().level(playerClub, getPlayerOpponent()); }

    private Club getPlayerOpponent() {
        if (playerClub == null) return null;
        return match.getHomeTeam() == playerClub ? match.getAwayTeam() : match.getHomeTeam();
    }

    private Table createRecentForm(Club team) {
        Table form = new Table();
        for (char result : recentForm(team)) {
            Color color = result == 'V' ? ScreenUI.SUCCESS : result == 'D' ? ScreenUI.DANGER : result == 'E' ? ScreenUI.WARNING : Color.GRAY;
            form.add(ScreenUI.createBadge(game.skin, String.valueOf(result), color)).width(34f).height(28f).padRight(4f);
        }
        return form;
    }

    private List<Character> recentForm(Club team) {
        List<Character> form = new ArrayList<>();
        if (game.league != null && game.league.getSchedule() != null) {
            for (Match previous : game.league.getSchedule()) {
                boolean home = previous.getHomeTeam() == team;
                if (!previous.isPlayed() || !home && previous.getAwayTeam() != team) continue;
                int balance = (previous.getHomeGoals() - previous.getAwayGoals()) * (home ? 1 : -1);
                form.add(balance > 0 ? 'V' : balance == 0 ? 'E' : 'D');
            }
        }
        if (form.size() > 5) form = new ArrayList<>(form.subList(form.size() - 5, form.size()));
        while (form.size() < 5) form.add(0, '-');
        return form;
    }

    // ---------------------------------------------------------------- coluna central

    private Table createCenterColumn() {
        Table column = new Table();
        column.add(createDuel()).growX().padBottom(10f).row();
        column.add(createRoundMatchesPanel()).grow().minHeight(0f);
        return column;
    }

    /** O melhor de cada lado e a força média de cada setor. */
    private Table createDuel() {
        Table panel = glass();
        panel.pad(10f, 14f, 12f, 14f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "DUELO DA PARTIDA")).colspan(3).padBottom(6f).row();
        panel.add(createStar(match.getHomeTeam(), colors[0])).width(168f).top();
        Table bars = new Table();
        String[] sectors = {"GOL", "DEFESA", "MEIO", "ATAQUE"};
        for (int sector = 0; sector < sectors.length; sector++) {
            int home = sectorStrength(match.getHomeTeam(), sector), away = sectorStrength(match.getAwayTeam(), sector);
            bars.add(createComparison(sectors[sector], home, away)).growX().padBottom(sector < 3 ? 9f : 0f).row();
        }
        panel.add(bars).growX().minWidth(0f).padLeft(8f).padRight(8f);
        panel.add(createStar(match.getAwayTeam(), colors[1])).width(168f).top();
        return panel;
    }

    private Table createStar(Club team, ClubColors club) {
        Table card = new Table();
        final Player star = star(team);
        if (star == null) return card;
        card.add(new PlayerPortrait(star).large().bare()).size(140f).row();
        card.add(new Image(StyleFactory.createSolid(club.accent))).growX().height(4f).row();
        Label name = ScreenUI.createBoldValue(game.skin, star.getName(), Color.WHITE, Align.center);
        name.setEllipsis(true);
        card.add(name).growX().minWidth(0f).padTop(5f).row();
        Label detail = ScreenUI.createSubtitle(game.skin, star.getPosition() + " • " + star.getOverall() + " de OVR");
        detail.setColor(StyleFactory.SOFT_YELLOW);
        card.add(detail);
        card.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { showPlayerModal(star); }
        });
        return card;
    }

    private static Player star(Club team) {
        return lineup(team).stream().filter(slot -> slot.player != null).map(slot -> slot.player)
            .max(Comparator.comparingInt(Player::getOverall)).orElse(null);
    }

    private static int sector(String position) {
        if ("GK".equals(position)) return 0;
        if (position.endsWith("B") || "SW".equals(position)) return 1;
        return position.contains("M") ? 2 : 3;
    }

    /** Média do setor já contando improvisação e cansaço. */
    private static int sectorStrength(Club team, int sector) {
        int total = 0, count = 0;
        for (LineupSlot slot : lineup(team)) {
            if (slot.player == null || sector(slot.position) != sector) continue;
            total += slot.player.getEffectiveOverallForPosition(slot.position);
            count++;
        }
        return count == 0 ? 0 : Math.round(total / (float) count);
    }

    /** As barras saem do centro, uma para cada lado; quem leva vantagem fica com o número aceso. */
    private Table createComparison(String title, int home, int away) {
        Table row = new Table();
        Label left = ScreenUI.createBoldValue(game.skin, home == 0 ? "—" : String.valueOf(home),
            home >= away ? Color.WHITE : StyleFactory.TEXT_MUTED, Align.left);
        Label right = ScreenUI.createBoldValue(game.skin, away == 0 ? "—" : String.valueOf(away),
            away >= home ? Color.WHITE : StyleFactory.TEXT_MUTED, Align.right);
        left.setFontScale(ScreenUI.TEXT_VALUE);
        right.setFontScale(ScreenUI.TEXT_VALUE);
        row.add(left).width(40f);
        Label name = ScreenUI.createSubtitle(game.skin, title);
        name.setAlignment(Align.center);
        row.add(name).growX().minWidth(0f);
        row.add(right).width(40f).row();
        Table bars = new Table();
        bars.add(createBar(home, colors[0].accent, true)).growX().uniformX().padRight(3f);
        bars.add(createBar(away, colors[1].accent, false)).growX().uniformX();
        row.add(bars).colspan(3).growX().height(10f).padTop(3f);
        return row;
    }

    private Table createBar(int strength, Color color, boolean towardsLeft) {
        Table track = new Table();
        track.background(StyleFactory.createSolid(StyleFactory.TRACK));
        track.align(towardsLeft ? Align.right : Align.left);
        // De 50 a 95 cobre toda a liga; medir a partir do zero deixaria todas as barras iguais.
        float share = Math.max(.03f, Math.min(1f, (strength - 50f) / 45f));
        Image bar = new Image(StyleFactory.createSolid(color));
        track.add(bar).height(10f).width(com.badlogic.gdx.scenes.scene2d.ui.Value.percentWidth(share, track));
        return track;
    }

    private Table createRoundMatchesPanel() {
        Table panel = glass();
        panel.top().pad(9f, 12f, 9f, 12f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "JOGOS DA RODADA")).left().padBottom(5f).row();
        List<Match> matches = game.league != null ? game.league.getCurrentRoundMatches() : null;
        if (matches == null || matches.isEmpty()) matches = Collections.singletonList(match);
        Table list = new Table();
        list.top();
        int index = 0;
        for (Match roundMatch : matches) {
            boolean current = roundMatch == match;
            Table row = ScreenUI.createRow(index++);
            if (current) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
            int[] odds = odds(roundMatch.getHomeTeam(), roundMatch.getAwayTeam());
            row.add(createRoundClub(roundMatch.getHomeTeam(), true)).growX().uniformX().minWidth(0f);
            row.add(ScreenUI.createBoldValue(game.skin, odds[0] + "%", odds[0] >= odds[2] ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED, Align.center)).width(52f);
            row.add(ScreenUI.createSubtitle(game.skin, "x")).width(16f);
            row.add(ScreenUI.createBoldValue(game.skin, odds[2] + "%", odds[2] >= odds[0] ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED, Align.center)).width(52f);
            row.add(createRoundClub(roundMatch.getAwayTeam(), false)).growX().uniformX().minWidth(0f);
            list.add(row).growX().height(42f).padBottom(2f).row();
        }
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setName("prematch-round");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Table createRoundClub(Club club, boolean home) {
        Table side = new Table();
        Label name = ScreenUI.createValueLabel(game.skin, club.getName(), Color.WHITE, home ? Align.right : Align.left);
        name.setEllipsis(true);
        if (home) side.add(name).growX().minWidth(0f).padRight(8f);
        side.add(new ClubCrest(club)).size(32f);
        if (!home) side.add(name).growX().minWidth(0f).padLeft(8f);
        return side;
    }

    // ---------------------------------------------------------------- escalações

    private static final class LineupSlot {
        final int index;
        final String position;
        final Player player;

        LineupSlot(int index, String position, Player player) {
            this.index = index;
            this.position = position;
            this.player = player;
        }
    }

    private static List<LineupSlot> lineup(Club team) {
        Formation formation = team.getFormation();
        List<String> slots = formation != null && formation.getPositionSlots() != null ? formation.getPositionSlots() : DEFAULT_SLOTS;
        List<LineupSlot> lineup = new ArrayList<>();
        for (int index = 0; index < 11; index++) {
            lineup.add(new LineupSlot(index, index < slots.size() ? slots.get(index) : "CM", team.getTacticsMap().get(index)));
        }
        return lineup;
    }

    private Table createTeamColumn(Club team) {
        Table panel = glass();
        panel.pad(9f, 12f, 8f, 12f);
        // A posição abre na ordem da formação, do goleiro ao ataque.
        TableSort<LineupSlot> sort = new TableSort<LineupSlot>()
            .column("#", Comparator.comparingInt((LineupSlot slot) -> slot.player == null ? 0 : slot.player.getSquadNumber()))
            .column("POS", Comparator.comparingInt((LineupSlot slot) -> slot.index))
            .column("TITULAR", Comparator.comparing((LineupSlot slot) -> slot.player == null ? "" : slot.player.getName()))
            .column("OVR", Comparator.comparingInt((LineupSlot slot) -> slot.player == null ? 0
                : slot.player.getEffectiveOverallForPosition(slot.position)))
            .column("COND.", Comparator.comparingInt((LineupSlot slot) -> slot.player == null ? 0 : slot.player.getFatigue()))
            .startWith("POS", true);
        fillTeamColumn(panel, team, sort);
        return panel;
    }

    private void fillTeamColumn(Table panel, Club team, TableSort<LineupSlot> sort) {
        Runnable refresh = () -> fillTeamColumn(panel, team, sort);
        panel.clearChildren();
        panel.top();
        Table heading = new Table();
        heading.add(new ClubCrest(team)).size(34f).padRight(9f);
        Label title = ScreenUI.createSectionTitle(game.skin, team.getName().toUpperCase(Locale.ROOT));
        title.setEllipsis(true);
        heading.add(title).growX().minWidth(0f);
        heading.add(ScreenUI.createBadge(game.skin, team.getFormation() != null ? team.getFormation().getName() : "N/D", StyleFactory.DARK_GOLD)).height(27f);
        panel.add(heading).growX().padBottom(4f).row();

        Table header = ScreenUI.createTableHeaderRow();
        header.add(sort.header(game.skin, "#", Align.center, refresh)).width(42f);
        header.add(sort.header(game.skin, "POS", Align.center, refresh)).width(60f);
        header.add(sort.header(game.skin, "TITULAR", Align.left, refresh)).expandX().left().padLeft(7f);
        header.add(sort.header(game.skin, "OVR", Align.center, refresh)).width(60f);
        header.add(sort.header(game.skin, "COND.", Align.center, refresh)).width(76f);
        panel.add(header).growX().height(32f).row();

        List<LineupSlot> lineup = lineup(team);
        sort.sort(lineup);
        for (int index = 0; index < lineup.size(); index++) {
            // A altura se divide entre as linhas, então os desfalques embaixo nunca são cortados.
            panel.add(createLineupRow(lineup.get(index), index)).growX().expandY().fillY().minHeight(0f).row();
        }
        panel.add(createAbsences(team)).growX().height(30f).padTop(6f);
    }

    private Table createLineupRow(LineupSlot slot, int index) {
        final Player player = slot.player;
        Table row = ScreenUI.createRow(index);
        row.add(ScreenUI.createBoldValue(game.skin, player != null ? String.valueOf(player.getSquadNumber()) : "-",
            player != null ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER, Align.center)).width(42f);
        row.add(ScreenUI.createBadge(game.skin, slot.position, StyleFactory.getPositionColor(slot.position))).width(56f).height(23f).padLeft(2f).padRight(2f);
        Label name = ScreenUI.createBoldValue(game.skin, player != null ? player.getName() : "VAGA NÃO PREENCHIDA",
            player != null ? Color.WHITE : ScreenUI.DANGER, Align.left);
        name.setEllipsis(true);
        row.add(name).growX().minWidth(0f).padLeft(7f);
        row.add(ScreenUI.createBoldValue(game.skin, player != null ? String.valueOf(player.getEffectiveOverallForPosition(slot.position)) : "-",
            player != null ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER, Align.center)).width(60f);
        Color condition = player == null ? ScreenUI.DANGER : player.getFatigue() >= 75 ? ScreenUI.SUCCESS
            : player.getFatigue() >= 50 ? ScreenUI.WARNING : ScreenUI.DANGER;
        row.add(ScreenUI.createBoldValue(game.skin, player != null ? player.getFatigue() + "%" : "-", condition, Align.center)).width(76f);
        if (player != null) row.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { showPlayerModal(player); }
        });
        return row;
    }

    /** Uma linha por time; a lista inteira aparece ao passar o cursor. */
    private Table createAbsences(Club team) {
        List<Player> missing = new ArrayList<>();
        for (Player player : team.getSquad()) if (!player.canPlay()) missing.add(player);
        missing.sort(Comparator.comparingInt(Player::getOverall).reversed());
        List<String> all = new ArrayList<>();
        StringBuilder shown = new StringBuilder();
        for (Player player : missing) {
            String reason = player.isInjured() ? "lesão, " + player.getInjuryDaysRemaining() + " dias" : "suspensão, " + player.getSuspendedMatches() + " jogo(s)";
            all.add(player.getName() + " (" + reason + ")");
            String name = player.getName().trim();
            shown.append(shown.length() == 0 ? "" : ", ").append(name.substring(name.lastIndexOf(' ') + 1));
        }
        Table row = new Table();
        Label title = ScreenUI.createBoldValue(game.skin, missing.isEmpty() ? "SEM DESFALQUES" : "DESFALQUES (" + missing.size() + ")",
            missing.isEmpty() ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.left);
        title.setFontScale(ScreenUI.TEXT_CAPTION);
        row.add(title).left().padRight(10f);
        Label names = ScreenUI.createSubtitle(game.skin, shown.toString());
        names.setColor(Color.WHITE);
        names.setEllipsis(true);
        row.add(names).growX().minWidth(0f);
        if (!missing.isEmpty()) InfoTooltips.attach(row, game.skin, "DESFALQUES", team.getName(), all.toArray(new String[0]));
        return row;
    }

    /** Painel translúcido: o estádio continua aparecendo atrás. */
    private static Table glass() {
        Table panel = new Table();
        Color shade = new Color(StyleFactory.SURFACE_DEEP);
        shade.a = .88f;
        panel.background(StyleFactory.createRoundedPanel(shade, StyleFactory.BORDER_SOFT));
        return panel;
    }

    // ---------------------------------------------------------------- ações

    private Table createActions() {
        Table bar = glass();
        bar.pad(7f, 14f, 7f, 14f);
        addAction(bar, "VOLTAR", "Icons8/icons8-logout-arredondado-à-esquerda-50.png", 170f,
            () -> game.setScreen(new ClubManagementScreen(game, playerClub)));
        bar.add().expandX();
        addAction(bar, "AJUSTAR TÁTICA", "Icons8/icons8-estrutura-em-árvore-50.png", 230f,
            () -> game.setScreen(new TacticsScreen(game, playerClub)));
        ImageTextButton play = addAction(bar, "JOGAR PARTIDA", "Icons8/icons8-ligar-50.png", 300f, this::playMatch);
        play.setName("prematch-play");
        ScreenUI.setSelected(play, true);
        KeyboardShortcuts.bind(stage, Input.Keys.ENTER, play);
        return bar;
    }

    private ImageTextButton addAction(Table bar, String text, String icon, float width, Runnable action) {
        ImageTextButton button = IconTextButton.create(text, game.skin, icon);
        button.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        bar.add(button).width(width).height(46f).padLeft(10f);
        return button;
    }

    private void playMatch() {
        String error = validatePlayerClubStatus();
        if (error != null) {
            new GameDialog("ATENÇÃO", game.skin).text(error).button("OK").show(stage);
            return;
        }
        // Fechar o jogo durante a partida volta exatamente a este ponto.
        game.requestAutosave();
        game.flushAutosave();
        if (game.getSessionOverlay().isOpen()) return;
        game.setScreen(new MatchScreen(game, match, playerClub));
    }

    private String validatePlayerClubStatus() {
        if (playerClub == null) return null;
        if (playerClub.getFormation() == null) return "Escolha uma formação antes de iniciar a partida.";
        if (playerClub.getTacticsMap().size() < 11) return "A escalação titular precisa possuir 11 jogadores.";
        for (Player starter : playerClub.getTacticsMap().values()) {
            if (starter == null) return "Existem posições vazias na escalação titular.";
            if (starter.isInjured()) return starter.getName() + " está lesionado. Substitua-o antes da partida.";
            if (starter.isSuspended()) return starter.getName() + " está suspenso. Substitua-o antes da partida.";
        }
        return null;
    }

    private void showPlayerModal(Player player) {
        TechnicalAttributes skills = player.getTechnicalAttributes();
        Dialog dialog = new GameDialog(player.getName().toUpperCase(), game.skin);
        Table content = dialog.getContentTable();
        content.add(new PlayerPortrait(player).large()).size(190f).top().pad(12f, 6f, 12f, 8f);
        content.add(GameDialog.facts(game.skin, "Número", "#" + player.getSquadNumber(), "Posição", player.getPosition(),
            "Overall", String.valueOf(player.getOverall()), "Idade", player.getAge() + " anos",
            "Moral", String.valueOf(player.getMorale()), "Condição física", player.getFatigue() + "%"))
            .width(320f).top().pad(12f, 6f, 12f, 8f);
        content.add(GameDialog.facts(game.skin, "Ataque", String.valueOf(skills.getAtaque()), "Passe", String.valueOf(skills.getPasse()),
            "Drible", String.valueOf(skills.getDrible()), "Defesa", String.valueOf(skills.getDefesa()),
            "Físico", String.valueOf(skills.getFisico()), "Goleiro", String.valueOf(skills.getGoleiro())))
            .width(320f).top().pad(12f, 0f, 12f, 6f);
        dialog.button("FECHAR");
        dialog.show(stage);
    }

    private int[] odds(Club home, Club away) {
        return MatchOddsService.calculate(home, away, match.isFinalMatch()).asPercentages();
    }

    private static String shortName(Club club) {
        return club.getName() == null ? "TIME" : club.getName().trim().split(" ")[0].toUpperCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------- ciclo da tela

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        stage.dispose();
        backdrop.dispose();
    }
}
