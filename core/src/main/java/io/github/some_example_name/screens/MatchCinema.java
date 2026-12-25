package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.PlayerAppearance;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.world.PitchCast;
import io.github.some_example_name.world.PitchCast.Figure;
import io.github.some_example_name.world.PitchCast.Mood;
import io.github.some_example_name.world.PitchView;
import io.github.some_example_name.world.StadiumScene;

import java.util.Calendar;
import java.util.Locale;

/**
 * A câmera dentro do campo. Nas bolas paradas ela mostra, em 3D, o mesmo roteiro do
 * campo tático; no gol, repete a jogada gravada e acompanha a festa; no intervalo e no
 * apito final, conduz uma cena própria. Nunca decide nada: só mostra o que já aconteceu.
 */
final class MatchCinema extends Group implements Disposable, MiniTacticalField.Audience {
    private enum Shot { NONE, CORNER, FREE_KICK, CARD, PENALTY, REPLAY, CELEBRATION, HALFTIME, FULL_TIME }

    private static final float LIVE_TEMPO = .48f, REPLAY_RATE = .40f, REPLAY_LENGTH = 1.25f, REPLAY_TAIL = 1.15f;
    private static final float WHISTLE_TIME = 1.5f, HALFTIME_LENGTH = 5.4f, FULL_TIME_LENGTH = 6.2f, BAR = 46f;
    private static final float LENGTH = PitchCast.HALF_LENGTH * 2f, WIDTH = PitchCast.HALF_WIDTH * 2f, FOOT = PitchCast.GROUND + PitchCast.BALL;

    private final Skin skin;
    private final Match match;
    private final ClubColors[] colors;
    private final MiniTacticalField field;
    private final MatchScoreboard board;
    private final PitchCast cast = new PitchCast();
    private final PitchView view;
    private final PitchCast.Kit[] outfield = new PitchCast.Kit[2], goalkeeper = new PitchCast.Kit[2];
    private final PitchCast.Kit official;

    // Interface por cima da cena
    private final Image topBar = new Image(StyleFactory.createSolid(Color.BLACK)), bottomBar = new Image(StyleFactory.createSolid(Color.BLACK));
    private final Table score = new Table(), caption = new Table(), shout = new Table(), tag = new Table();
    private final Label scoreText, clockText, captionTitle, captionDetail, shoutText;
    private final Image captionEdge = new Image(StyleFactory.createSolid(Color.WHITE));
    private final TextButton skip;

    private Shot shot = Shot.NONE;
    private Runnable onFinished;
    private boolean paused, cut, struck, takingHome, closing;
    private int taker, kicks;
    private float time, tempo = 1f, sinceStrike, tapeTime, tapeEnd, floor, party;
    private final float[] frame = new float[PlayTape.SIZE];
    private final Vector3 eye = new Vector3(), look = new Vector3(), wantedEye = new Vector3(), wantedLook = new Vector3();
    private final Vector3 spot = new Vector3(), heading = new Vector3(), point = new Vector3();
    private final Vector3[] marks = new Vector3[22];
    private float zoom = 46f, wantedZoom = 46f;

    MatchCinema(Skin skin, Stage stage, Match match, ClubColors[] colors, Color[] keepers, MiniTacticalField field, MatchScoreboard board, int season) {
        this.skin = skin;
        this.match = match;
        this.colors = colors;
        this.field = field;
        this.board = board;
        setName("match-cinema");
        setVisible(false);
        setTouchable(Touchable.enabled);
        for (int i = 0; i < marks.length; i++) marks[i] = new Vector3();
        for (int side = 0; side < 2; side++) dress(side, keepers[side]);
        Color black = Color.valueOf("17181A"), yellow = Color.valueOf("E9D44A");
        boolean dark = ClubColors.similar(black, colors[0].shirt) || ClubColors.similar(black, colors[1].shirt);
        official = new PitchCast.Kit(dark ? yellow : black, Color.WHITE, black, black, Color.WHITE, null);

        Club home = match.getHomeTeam();
        StadiumScene.Spec spec = new StadiumScene.Spec();
        ClubColors kit = ClubColors.of(home);
        spec.capacity = home.getStadiumCapacity();
        spec.condition = home.getStadiumCondition();
        spec.season = season;
        spec.seed = Math.abs(home.getName().hashCode() % 97);
        spec.shirt = kit.shirt;
        spec.trim = kit.trim;
        spec.matchday = true;
        float crowd = match.isAttendanceCalculated() ? match.getAttendance() / (float) Math.max(1, home.getOperationalStadiumCapacity()) : .75f;
        BitmapFont font = skin.get("font-heading", Label.LabelStyle.class).font;
        view = new PitchView(spec, cast, crowd, isNight(match), font,
            home.getName().toUpperCase(Locale.ROOT), "CAFÉ MARUJO", "VELARDI MOTORI", "WORLD FOOTBALL LEAGUE",
            "ALCAZABA SEGUROS", "ARPOADOR MATE GELADO", "DUNAVOLT", "WFL " + season);

        addActor(view);
        topBar.setTouchable(Touchable.disabled);
        bottomBar.setTouchable(Touchable.disabled);
        addActor(topBar);
        addActor(bottomBar);

        scoreText = label("", ScreenUI.TEXT_SUBTITLE, StyleFactory.CREME_AGED);
        clockText = label("", ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW);
        score.setBackground(StyleFactory.createRoundedPanel(new Color(.02f, .05f, .04f, .92f), StyleFactory.BORDER_STRONG));
        score.pad(5f, 8f, 5f, 14f);
        club(home, colors[0]);
        score.add(scoreText).padLeft(14f).padRight(14f);
        club(match.getAwayTeam(), colors[1]);
        score.add(clockText).padLeft(16f);
        addActor(score);

        tag.setBackground(StyleFactory.createRoundedPanel(StyleFactory.DANGER, StyleFactory.CREME_AGED));
        tag.pad(4f, 16f, 4f, 16f);
        tag.add(label("REPETIÇÃO", ScreenUI.TEXT_BODY, Color.WHITE));
        addActor(tag);

        captionTitle = new Label("", skin, "font-title");
        captionTitle.setFontScale(ScreenUI.TEXT_TITLE);
        captionDetail = label("", ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW);
        caption.setBackground(StyleFactory.createSolid(new Color(.015f, .045f, .035f, .86f)));
        caption.add(captionEdge).width(9f).growY();
        Table lines = new Table();
        lines.add(captionTitle).left().row();
        lines.add(captionDetail).left();
        caption.add(lines).pad(8f, 20f, 10f, 34f);
        addActor(caption);

        shoutText = new Label("", skin, "font-title");
        shoutText.setFontScale(1.25f);
        shoutText.setAlignment(Align.center);
        shout.setTransform(true);
        shout.setTouchable(Touchable.disabled);
        shout.add(shoutText);
        addActor(shout);

        skip = ScreenUI.createInteractiveButton("PULAR CENA", skin);
        skip.setName("match-cinema-skip");
        skip.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        skip.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { skip(); }
        });
        addActor(skip);
        stage.addActor(this);
        KeyboardShortcuts.bind(stage, com.badlogic.gdx.Input.Keys.ENTER, skip);
    }

    /** Fim de semana à tarde; no meio da semana, sob os refletores. */
    static boolean isNight(Match match) {
        if (match.isFinalMatch()) return true;
        if (match.getDate() == null) return false;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(match.getDate());
        int day = calendar.get(Calendar.DAY_OF_WEEK);
        return day != Calendar.SATURDAY && day != Calendar.SUNDAY;
    }

    private void dress(int side, Color keeper) {
        Color shirt = colors[side].shirt, trim = colors[side].trim, white = Color.valueOf("F1F0EA"), dark = Color.valueOf("1D2026");
        Color shorts = !ClubColors.similar(shirt, trim) ? trim : ClubColors.luminance(shirt) > .5f ? dark : white;
        Color number = Math.abs(ClubColors.luminance(shirt) - ClubColors.luminance(trim)) > .30f ? trim : ClubColors.textOn(shirt);
        outfield[side] = new PitchCast.Kit(shirt, trim, shorts, shirt, number, null);
        // a camisa desenhada do clube só vale quando o time joga com as cores dele
        Club club = side == 0 ? match.getHomeTeam() : match.getAwayTeam();
        if (ClubColors.similar(shirt, ClubColors.of(club).shirt)) {
            String print = ClubUniformAssets.forClub(club);
            if (print.startsWith("uniforme_")) outfield[side].print = print;
        }
        goalkeeper[side] = new PitchCast.Kit(keeper, dark, dark, keeper, ClubColors.textOn(keeper), white);
    }

    private Label label(String text, float scale, Color color) {
        Label label = new Label(text, skin, "font-bold");
        label.setFontScale(scale);
        label.setColor(color);
        return label;
    }

    private void club(Club club, ClubColors kit) {
        Table badge = new Table();
        badge.add(new Image(StyleFactory.createSolid(kit.shirt))).width(8f).height(34f);
        badge.add(new Image(StyleFactory.createSolid(kit.trim))).width(4f).height(34f).padRight(10f);
        badge.add(label(ScreenUI.shorten(club.getName(), 18).toUpperCase(Locale.ROOT), ScreenUI.TEXT_VALUE, Color.WHITE));
        score.add(badge);
    }

    // =========================================================
    // ENTRADA E SAÍDA
    // =========================================================

    /** Animações reduzidas, cenas desligadas ou placa sem suporte: a partida segue como sempre. */
    boolean isAvailable() { return Motion.isEnabled() && GameSettings.areMatchScenesEnabled() && !view.isBroken(); }
    boolean isOpen() { return shot != Shot.NONE; }
    /** Intervalo e apito final ocupam a tela inteira e seguram o que vem depois. */
    boolean isInterlude() { return shot == Shot.HALFTIME || shot == Shot.FULL_TIME; }

    void setPaused(boolean paused) { this.paused = paused; }
    private void refreshScore() {
        String text = board.displayedScore(), clock = shot == Shot.PENALTY ? board.displayedState() : board.displayedMinute();
        if (scoreText.textEquals(text) && clockText.textEquals(clock)) return;
        scoreText.setText(text);
        clockText.setText(clock);
        score.pack();
    }

    /** Ritmo das cobranças ao vivo; quem escolheu acelerar a partida também acelera a cena. */
    void setSpeed(float timeScale) {
        tempo = MathUtils.clamp(timeScale, 1f, 1.6f);
        if (shot != Shot.NONE && !isInterlude()) field.watch(LIVE_TEMPO * tempo);
    }

    private void open(Shot next, float bottom) {
        boolean opening = shot == Shot.NONE || closing;
        closing = false;
        shot = next;
        time = 0f;
        cut = true;
        struck = false;
        sinceStrike = 0f;
        insideBox = false;
        party = 0f;
        cast.cut();
        for (Figure figure : cast.figures) { figure.gaze = null; figure.card = null; figure.mood = Mood.PLAY; }
        Stage stage = getStage();
        setBounds(0f, bottom, stage.getWidth(), stage.getHeight() - bottom);
        arrange();
        tag.setVisible(false);
        caption.setVisible(false);
        shout.setVisible(false);
        skip.setVisible(true);
        setVisible(true);
        clearActions();
        if (opening) getColor().a = 0f;
        addAction(Actions.fadeIn(.16f));
        topBar.clearActions();
        bottomBar.clearActions();
        if (opening) {
            topBar.setSize(getWidth(), 0f);
            topBar.setY(getHeight());
            bottomBar.setSize(getWidth(), 0f);
        }
        topBar.addAction(Actions.parallel(Actions.sizeTo(getWidth(), BAR, .35f, Interpolation.pow2Out), Actions.moveTo(0f, getHeight() - BAR, .35f, Interpolation.pow2Out)));
        bottomBar.addAction(Actions.sizeTo(getWidth(), BAR, .35f, Interpolation.pow2Out));
    }

    private void arrange() {
        view.setBounds(0f, 0f, getWidth(), getHeight());
        score.pack();
        score.setPosition(34f, getHeight() - BAR - score.getHeight() - 16f);
        tag.pack();
        tag.setPosition(getWidth() - tag.getWidth() - 34f, getHeight() - BAR - tag.getHeight() - 16f);
        skip.setSize(170f, 44f);
        skip.setPosition(getWidth() - skip.getWidth() - 34f, BAR + 16f);
    }

    private void caption(String title, String detail, Color edge) {
        captionTitle.setText(title);
        captionTitle.setColor(StyleFactory.CREME_AGED);
        captionDetail.setText(detail);
        captionEdge.setColor(edge);
        caption.pack();
        caption.clearActions();
        caption.setVisible(true);
        caption.getColor().a = 0f;
        caption.setPosition(-60f, BAR + 26f);
        caption.addAction(Actions.parallel(Actions.fadeIn(.22f), Actions.moveTo(34f, BAR + 26f, .34f, Interpolation.pow3Out)));
    }

    /** O campo tático anuncia o desfecho; aqui ele aparece grande sobre a cena. */
    @Override public void announced(String text, Color color) {
        if (shot == Shot.NONE || shot == Shot.CELEBRATION || isInterlude() || closing) return;
        if (shot == Shot.CARD && time < .05f) return;
        shoutText.setText(text);
        shoutText.setColor(color);
        shout.pack();
        shout.setOrigin(Align.center);
        shout.setPosition((getWidth() - shout.getWidth()) / 2f, getHeight() * .24f);
        shout.setVisible(true);
        shout.clearActions();
        shout.setScale(1.7f);
        shout.getColor().a = 0f;
        shout.addAction(Actions.sequence(
            Actions.parallel(Actions.fadeIn(.10f), Actions.scaleTo(1f, 1f, .22f, Interpolation.pow3Out)),
            Actions.delay(1.5f), Actions.fadeOut(.3f), Actions.visible(false)));
    }

    /** Fecha a cena e devolve o ritmo ao campo tático; não avisa ninguém. */
    void leave() {
        if (shot == Shot.NONE) return;
        shot = Shot.NONE;
        closing = true;
        skip.setVisible(false);
        kicks = 0;
        onFinished = null;
        field.hold(false);
        field.watch(0f);
        clearActions();
        addAction(Actions.sequence(Actions.fadeOut(.20f), Actions.visible(false), Actions.run(() -> closing = false)));
    }

    private void skip() {
        if (closing || shot == Shot.NONE) return;
        if (shot == Shot.REPLAY || isInterlude()) finish();
        else if (shot != Shot.CELEBRATION) {
            // numa disputa inteira, pular uma vez vale para as cobranças que faltam
            if (shot == Shot.PENALTY) penaltiesSkipped = true;
            leave();
        }
    }

    private void finish() {
        Runnable next = onFinished;
        onFinished = null;
        if (shot != Shot.REPLAY) leave();
        if (next != null) next.run();
    }

    // =========================================================
    // CENAS
    // =========================================================

    @Override public void scene(PitchPlay.Cue cue, boolean home, int slot) {
        if (cue == PitchPlay.Cue.OVER) { if (shot == Shot.CARD) leave(); return; }
        if (!isAvailable() || cue == PitchPlay.Cue.PENALTY && penaltiesSkipped) return;
        Shot next = cue == PitchPlay.Cue.CORNER ? Shot.CORNER : cue == PitchPlay.Cue.FREE_KICK ? Shot.FREE_KICK
            : cue == PitchPlay.Cue.CARD ? Shot.CARD : Shot.PENALTY;
        open(next, liveBottom);
        takingHome = home;
        taker = slot;
        field.watch(LIVE_TEMPO * tempo);
        copyField();
        spot.set(cast.ball);
        Club club = home ? match.getHomeTeam() : match.getAwayTeam();
        String name = name(club, slot), clubName = club.getName().toUpperCase(Locale.ROOT);
        Color edge = colors[home ? 0 : 1].accent;
        switch (next) {
            case CORNER: caption(name == null ? "ESCANTEIO" : name, "ESCANTEIO  •  " + clubName, edge); break;
            case FREE_KICK: caption(name == null ? "FALTA PERIGOSA" : name, "FALTA PERIGOSA  •  " + clubName, edge); break;
            case PENALTY: kicks++; caption(name == null ? "PÊNALTI" : name, "COBRANÇA DE PÊNALTI  •  " + clubName, edge); break;
            default: caption(name == null ? clubName : name, (field.isCardRed() ? "CARTÃO VERMELHO  •  " : "CARTÃO AMARELO  •  ") + clubName, edge); break;
        }
    }

    private float liveBottom;
    /** Altura da barra de controles, que continua à vista e clicável durante os lances. */
    void setLiveBottom(float bottom) { liveBottom = bottom; }

    /**
     * Gol: repete a finalização e depois acompanha a comemoração.
     * @param celebrate começa a comemoração no campo tático
     * @return false quando não há cena, e quem chamou segue direto para a comemoração
     */
    boolean goal(boolean home, int scorerSlot, String scorer, Runnable celebrate) {
        if (!isAvailable()) { leave(); return false; }
        boolean seen = shot == Shot.FREE_KICK && !closing;
        takingHome = home;
        taker = scorerSlot;
        Runnable party = () -> {
            field.hold(false);
            celebrate.run();
            open(Shot.CELEBRATION, liveBottom);
            field.watch(LIVE_TEMPO * tempo);
            copyField();
            taker = scorerSlot > 0 ? scorerSlot : nearestToBall(home);
            skip.setVisible(false);
            Club club = home ? match.getHomeTeam() : match.getAwayTeam();
            caption(scorer == null ? club.getName().toUpperCase(Locale.ROOT) : scorer.toUpperCase(Locale.ROOT),
                club.getName().toUpperCase(Locale.ROOT), colors[home ? 0 : 1].accent);
        };
        PlayTape tape = field.tape();
        tape.record(field, .001f);
        if (seen || tape.end() - tape.start() < .5f) { party.run(); return true; }
        open(Shot.REPLAY, liveBottom);
        tag.setVisible(true);
        field.hold(true);
        tapeEnd = tape.end();
        tapeTime = Math.max(tape.start(), tapeEnd - REPLAY_LENGTH);
        onFinished = party;
        copyTape();
        return true;
    }

    /** O banner do gol entrou por cima: só a festa continua ao fundo. */
    void yieldToBanner() {
        caption.setVisible(false);
        skip.setVisible(false);
    }

    boolean halftime(Runnable next) {
        if (!isAvailable()) { leave(); return false; }
        open(Shot.HALFTIME, 0f);
        onFinished = next;
        caption("INTERVALO", result(), StyleFactory.PLAYOFF_GOLD);
        for (int i = 0; i < 22; i++) {
            // os dois times já a caminho do túnel, cada um no seu passo
            float side = i < 11 ? -1f : 1f, row = SceneNoise.at(i * 3 + 1), column = SceneNoise.at(i * 3 + 2);
            marks[i].set(side * (1.1f + column * 5.5f), 1.75f + SceneNoise.at(i + 40) * .7f, -29.5f + row * 26f);
        }
        return true;
    }

    boolean fullTime(Runnable next) {
        if (!isAvailable()) { leave(); return false; }
        open(Shot.FULL_TIME, 0f);
        onFinished = next;
        caption("FIM DE JOGO", result(), StyleFactory.PLAYOFF_GOLD);
        return true;
    }

    private String result() {
        return match.getHomeTeam().getName().toUpperCase(Locale.ROOT) + "  " + match.getHomeGoals() + " - " + match.getAwayGoals()
            + "  " + match.getAwayTeam().getName().toUpperCase(Locale.ROOT)
            + (match.hasPenaltyShootout() ? "  •  PÊNALTIS " + match.getHomePenaltyGoals() + " - " + match.getAwayPenaltyGoals() : "");
    }

    private static String name(Club club, int slot) {
        Player player = club.getTacticsMap() == null ? null : club.getTacticsMap().get(slot);
        return player == null ? null : player.getName().toUpperCase(Locale.ROOT);
    }

    // =========================================================
    // ELENCO DA CENA
    // =========================================================

    private float attack() { return (takingHome ? 1f : -1f) * (field.hasChangedEnds() ? -1f : 1f); }

    /** Do campo tático para metros. Perto da linha de fundo a largura se ajusta ao tamanho real do gol. */
    private Vector3 place(float x, float y, Vector3 out) {
        float across = y - .5f, distance = Math.abs(across);
        float near = MathUtils.clamp((Math.abs(x - .5f) - .38f) / .10f, 0f, 1f);
        near = near * near * (3f - 2f * near);
        float half = MiniTacticalField.GOAL_HALF, wide = .32f, real = distance * WIDTH;
        float fitted = distance < half ? distance / half * PitchCast.GOAL_HALF
            : distance < wide ? MathUtils.lerp(PitchCast.GOAL_HALF, wide * WIDTH, (distance - half) / (wide - half)) : real;
        float turn = field.hasChangedEnds() ? -1f : 1f;
        return out.set((x - .5f) * LENGTH * turn, 0f, -Math.signum(across) * MathUtils.lerp(real, fitted, near) * turn);
    }

    private void copyField() {
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < 11; slot++) {
            boolean home = side == 0;
            put(home, slot, field.team(home)[slot].x, field.team(home)[slot].y, field.lift(home, slot));
        }
        ball(field.ball().x, field.ball().y, field.ballHeight());
    }

    private void copyTape() {
        if (!field.tape().read(tapeTime, frame)) return;
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < 11; slot++) {
            int at = (side * PlayTape.PLAYERS + slot) * PlayTape.STRIDE;
            put(side == 0, slot, frame[at], frame[at + 1], frame[at + 2]);
        }
        ball(frame[PlayTape.BALL], frame[PlayTape.BALL + 1], frame[PlayTape.BALL + 2]);
    }

    private void put(boolean home, int slot, float x, float y, float lift) {
        Figure figure = person(home, slot);
        place(x, y, point);
        figure.at(point.x, point.z);
        figure.lift = lift * (slot == 0 ? .42f : .50f);
        boolean keeper = slot == 0;
        figure.mood = field.isFallen(home, slot) ? Mood.FALLEN : field.isInWall(home, slot) ? Mood.WALL : keeper ? Mood.KEEPER : Mood.PLAY;
    }

    /** Segundos de cena que o corpo precisa para armar um chute. */
    private static final float WIND_UP = .55f;

    /** Ao vivo o roteiro já sabe quem bate e quando; o atleta começa a armar a perna antes. */
    private void expectLiveStrike() {
        float rate = LIVE_TEMPO * tempo;
        PitchPlay.Strike strike = field.nextStrike(WIND_UP * rate);
        if (strike == null) return;
        place(strike.aimX, strike.aimY, point);
        cast.team(strike.home, strike.slot).expectStrike(strike.in / rate, cast.ball, point.x, point.z, strike.hard);
    }

    /** Na repetição a fita conta o que vem: a próxima arrancada da bola é uma batida de quem está mais perto. */
    private void expectTapeStrike(float rate) {
        PlayTape tape = field.tape();
        float before = -1f, step = .025f;
        for (float ahead = 0f; ahead <= WIND_UP * rate; ahead += step) {
            if (tapeTime + ahead + step > tapeEnd || !tape.read(tapeTime + ahead, frame)) return;
            place(frame[PlayTape.BALL], frame[PlayTape.BALL + 1], from);
            float height = FOOT + Math.max(0f, frame[PlayTape.BALL + 2]) * .94f;
            tape.read(tapeTime + ahead + step, frame);
            place(frame[PlayTape.BALL], frame[PlayTape.BALL + 1], point);
            float speed = point.dst(from) / step * rate;
            if (before >= 0f && speed > 7f && before < speed * .5f && height < 1f) {
                Figure striker = null;
                float nearest = 2.6f * 2.6f;
                for (int slot = 0; slot < 22; slot++) {
                    int at = slot * PlayTape.STRIDE;
                    Figure figure = cast.figures[slot];
                    place(frame[at], frame[at + 1], heading);
                    float distance = heading.dst2(from);
                    if (figure.visible && figure.mood == Mood.PLAY && distance < nearest) { nearest = distance; striker = figure; }
                }
                from.y = height;
                if (striker != null) striker.expectStrike(ahead / rate, from, point.x, point.z, speed > 13f);
                return;
            }
            before = speed;
        }
    }
    private final Vector3 from = new Vector3();

    /** Veste o atleta que ocupa a posição; vaga vazia é gente a menos em campo. */
    private Figure person(boolean home, int slot) {
        Figure figure = cast.team(home, slot);
        Club club = home ? match.getHomeTeam() : match.getAwayTeam();
        boolean sentOff = field.isSentOff(home, slot);
        figure.visible = sentOff || field.isAvailable(home, slot);
        figure.kit = (slot == 0 ? goalkeeper : outfield)[home ? 0 : 1];
        figure.number = sentOff && field.sentOffNumber() > 0 ? field.sentOffNumber() : field.squadNumberForSlot(club, slot);
        PlayerAppearance.apply(figure, club.getTacticsMap() == null ? null : club.getTacticsMap().get(slot), club.getName().hashCode() + slot);
        return figure;
    }

    private Figure referee() {
        Figure referee = cast.referee();
        referee.visible = true;
        referee.kit = official;
        referee.number = 0;
        referee.skin = PlayerAppearance.SKINS[2];
        referee.hair = PlayerAppearance.HAIRS[1];
        referee.hairStyle = 2;
        referee.lift = 0f;
        return referee;
    }

    private void ball(float x, float y, float height) {
        place(x, y, point);
        float wanted = FOOT + Math.max(0f, height) * .94f;
        boolean netted = Math.abs(point.x) > PitchCast.HALF_LENGTH && Math.abs(point.z) < PitchCast.GOAL_HALF;
        // na rede a bola escorre até o chão, em vez de aparecer lá
        cast.ball.set(point.x, netted && !cut ? Math.max(wanted, floor) : wanted, point.z);
        floor = cast.ball.y;
        cast.ballVisible = true;
    }

    private int nearestToBall(boolean home) {
        int best = 9;
        float distance = Float.MAX_VALUE;
        for (int slot = 1; slot < 11; slot++) {
            Figure figure = cast.team(home, slot);
            float d = (figure.x - cast.ball.x) * (figure.x - cast.ball.x) + (figure.z - cast.ball.z) * (figure.z - cast.ball.z);
            if (figure.visible && d < distance) { distance = d; best = slot; }
        }
        return best;
    }

    // =========================================================
    // DIREÇÃO
    // =========================================================

    @Override public void act(float delta) {
        boolean frozen = paused && isOpen() && !isInterlude();
        super.act(frozen ? 0f : delta);
        if (shot == Shot.NONE || getStage() == null) return;
        if (view.isBroken()) { abandon(); return; }
        refreshScore();
        float step = frozen ? 0f : Math.min(delta, .06f);
        time += step;
        floor -= step * 3.2f;
        Shot directed = shot;
        if (step > 0f || cut) direct(step);
        if (shot != directed) return; // a cena terminou neste passo
        if (step > 0f || cut) {
            if (cut) { eye.set(wantedEye); look.set(wantedLook); zoom = wantedZoom; }
            else {
                eye.lerp(wantedEye, Math.min(1f, step * 4.5f));
                look.lerp(wantedLook, Math.min(1f, step * 8f));
                zoom = MathUtils.lerp(zoom, wantedZoom, Math.min(1f, step * 3f));
            }
            cut = false;
        }
        eye.x = MathUtils.clamp(eye.x, -57.4f, 57.4f);
        eye.z = MathUtils.clamp(eye.z, -38.8f, 38.8f);
        view.setParty(party);
        view.look(eye, look, zoom);
        view.render(step);
    }

    /** A placa de vídeo desistiu no meio da cena: a partida continua de onde estava. */
    private void abandon() {
        Runnable next = onFinished;
        leave();
        if (next != null) next.run();
    }

    private void direct(float step) {
        switch (shot) {
            case HALFTIME: directHalftime(step); return;
            case FULL_TIME: directFullTime(step); return;
            case REPLAY: directReplay(step); return;
            default: break;
        }
        copyField();
        if (shot == Shot.CORNER || shot == Shot.FREE_KICK || shot == Shot.PENALTY) expectLiveStrike();
        cast.referee().visible = false;
        if (!struck && cast.getBallSpeed() > 6f && time > .12f) struck = true;
        if (struck) sinceStrike += step;
        switch (shot) {
            case CORNER: directCorner(); break;
            case FREE_KICK: directFreeKick(); break;
            case CARD: directCard(); break;
            case PENALTY: directPenalty(); break;
            default: directCelebration(); break;
        }
        cast.update(step);
    }

    /** Atrás de quem cobra até a batida; depois, dentro da área, com a bola chegando. */
    private void directCorner() {
        float goal = attack(), side = Math.signum(spot.z);
        party = .35f;
        if (sinceStrike < .32f) {
            wantedEye.set(goal * (PitchCast.HALF_LENGTH + 4.2f - time * .25f), 1.45f, side * (PitchCast.HALF_WIDTH + 3.7f - time * .2f));
            wantedLook.set(goal * 45.5f, 1.05f, side * 14f);
            wantedZoom = 44f;
            return;
        }
        if (sinceStrike - .32f < .05f && !insideBox) { cut = true; insideBox = true; }
        wantedEye.set(goal * 34.5f, .95f, -side * 5.5f);
        wantedLook.set(cast.ball.x * .55f + goal * 47f * .45f, Math.max(1.1f, cast.ball.y * .75f + .3f), cast.ball.z * .75f);
        wantedZoom = 46f;
    }

    private boolean insideBox;

    /** Rente ao gramado, por trás da bola: barreira, goleiro e gol no mesmo quadro. */
    private void directFreeKick() {
        float goal = attack();
        heading.set(spot.x - goal * PitchCast.HALF_LENGTH, 0f, spot.z).nor();
        Figure kicker = cast.team(takingHome, taker);
        float behind = (kicker.x - spot.x) * heading.x + (kicker.z - spot.z) * heading.z;
        runUp = cut ? behind : Math.max(runUp, behind);
        // do lado contrário ao de quem corre para a bola, para a barreira aparecer
        if (cut) aside = (kicker.z - spot.z) * heading.x - (kicker.x - spot.x) * heading.z > 0f ? -1.9f : 1.9f;
        float back = Math.max(6.2f, runUp + 3.6f) - Math.min(1f, time * .5f) * .5f;
        closeWall();
        wantedEye.set(spot.x + heading.x * back - heading.z * aside, 1.05f, spot.z + heading.z * back + heading.x * aside);
        wantedLook.set(goal * PitchCast.HALF_LENGTH, 1.35f, spot.z * .22f);
        wantedZoom = 40f;
        party = .3f;
        if (!struck) return;
        wantedLook.lerp(cast.ball, .45f);
        wantedZoom = 27f;
    }

    private float runUp, aside;
    private boolean penaltiesSkipped;

    /** No campo tático a barreira é aberta para os números caberem; aqui ela fica ombro a ombro. */
    private void closeWall() {
        float x = 0f, z = 0f;
        int men = 0;
        for (Figure figure : cast.figures) if (figure.visible && figure.mood == Mood.WALL) { x += figure.x; z += figure.z; men++; }
        if (men < 2) return;
        x /= men; z /= men;
        for (Figure figure : cast.figures) {
            if (!figure.visible || figure.mood != Mood.WALL) continue;
            int order = 0;
            for (Figure other : cast.figures) if (other.visible && other.mood == Mood.WALL && other.z < figure.z) order++;
            float along = (order - (men - 1) / 2f) * .60f;
            wallAt[figure.number % wallAt.length] = along;
        }
        for (Figure figure : cast.figures) {
            if (!figure.visible || figure.mood != Mood.WALL) continue;
            float along = wallAt[figure.number % wallAt.length];
            figure.at(x - heading.z * along * Math.signum(heading.x), z + Math.abs(heading.x) * along);
        }
    }

    private final float[] wallAt = new float[100];

    /** O árbitro de frente, quem fez a falta de costas para nós. */
    private void directCard() {
        Figure offender = cast.team(takingHome, taker), referee = referee();
        Figure victim = null;
        for (Figure figure : cast.figures) if (figure.visible && figure.mood == Mood.FALLEN) victim = figure;
        if (cut) {
            if (victim == null) heading.set(1f, 0f, 0f);
            else heading.set(victim.x - offender.x, 0f, victim.z - offender.z).nor();
            spot.set(offender.x, 0f, offender.z);
        }
        referee.at(spot.x + heading.x * 1.9f - heading.z * .5f, spot.z + heading.z * 1.9f + heading.x * .5f);
        boolean leaving = time > 1.7f && field.isSentOff(takingHome, taker);
        referee.mood = time > .30f ? Mood.CARD : Mood.PLAY;
        referee.card = time < .42f ? null : field.isCardRed() ? StyleFactory.DANGER : Color.valueOf("FFD21F");
        referee.gaze = point.set(spot.x, 0f, spot.z).cpy();
        offender.gaze = leaving ? null : new Vector3(referee.x, 0f, referee.z);
        offender.mood = Mood.DEJECTED;
        wantedEye.set(spot.x - heading.x * (2.5f - time * .22f) - heading.z * 1.55f, 1.28f, spot.z - heading.z * (2.5f - time * .22f) + heading.x * 1.55f);
        wantedLook.set(referee.x, 1.62f, referee.z);
        wantedZoom = 46f;
        party = .4f;
        if (leaving) wantedLook.lerp(point.set(offender.x, 1.35f, offender.z), .45f);
    }

    /** Alterna: atrás do cobrador e atrás da rede. */
    private void directPenalty() {
        float goal = attack();
        if (kicks % 2 == 1) {
            wantedEye.set(goal * (32.4f + Math.min(1.6f, time * .5f)), 1.15f, 2.7f * goal);
            wantedLook.set(goal * 51f, 1.15f, struck ? cast.ball.z * .5f : 0f);
            wantedZoom = struck ? 26f : 33f;
        } else {
            wantedEye.set(goal * 57.2f, 1.75f, -3.4f * goal);
            wantedLook.set(goal * (struck ? 49f : 44f), 1.05f, struck ? cast.ball.z * .6f : 0f);
            wantedZoom = 42f;
        }
        cast.team(takingHome, 0).mood = Mood.PLAY;
        party = struck ? .7f : .1f;
        if (struck && !cast.isNetMoving() && netted()) cast.shakeNet(Math.signum(cast.ball.x), cast.ball.y - PitchCast.GROUND, cast.ball.z);
    }

    private boolean netted() {
        return Math.abs(cast.ball.x) > PitchCast.HALF_LENGTH + 1.2f && Math.abs(cast.ball.z) < PitchCast.GOAL_HALF && cast.ball.y < PitchCast.GOAL_HEIGHT + .2f;
    }

    /** A jogada gravada, em câmera lenta, ao lado da trave; no fim a bola estufa a rede. */
    private void directReplay(float step) {
        float rate = REPLAY_RATE * MathUtils.lerp(1f, tempo, .6f);
        tapeTime += step * rate;
        float goal = attack(), over = (tapeTime - tapeEnd) / rate;
        cast.referee().visible = false;
        if (over <= 0f) { copyTape(); expectTapeStrike(rate); }
        else {
            if (over - step <= 0f) {
                spot.set(cast.ball);
                cast.shakeNet(goal, MathUtils.clamp(cast.ball.y, .2f, 2.2f), cast.ball.z);
            }
            float in = Math.min(1f, over / .14f), y = spot.y - 4.2f * Math.max(0f, over - .12f) * Math.max(0f, over - .12f);
            cast.ball.set(MathUtils.lerp(spot.x, goal * (PitchCast.HALF_LENGTH + 1.95f - Math.max(0f, over - .14f) * .35f), in), Math.max(FOOT, y), spot.z);
        }
        party = MathUtils.clamp(.25f + Math.max(0f, over) * 3f, 0f, 1f);
        float side = cast.ball.z >= 0f ? 1f : -1f;
        if (cut) replaySide = side;
        wantedEye.set(goal * (PitchCast.HALF_LENGTH + .9f), 1.0f + Math.max(0f, over) * .25f, replaySide * 6.9f);
        wantedLook.set(cast.ball.x * .8f + goal * 50f * .2f, Math.max(.95f, cast.ball.y * .8f + .15f), cast.ball.z * .85f);
        point.set(cast.ball).sub(wantedEye);
        wantedZoom = MathUtils.clamp(56f - point.len() * .95f, 24f, 46f);
        cast.update(step);
        if (over > REPLAY_TAIL) finish();
    }

    private float replaySide = 1f;

    /** Corre de costas à frente do autor do gol, com os companheiros chegando atrás dele. */
    private void directCelebration() {
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < 11; slot++) {
            Figure figure = cast.team(side == 0, slot);
            boolean scoring = side == 0 == takingHome;
            figure.mood = !scoring ? Mood.DEJECTED : slot == 0 ? Mood.PLAY : slot == taker && figure.getSpeed() > 2f ? Mood.FLY : Mood.CELEBRATE;
        }
        party = 1f;
        Figure scorer = cast.team(takingHome, taker);
        float goal = attack(), flag = Math.signum(scorer.z) == 0f ? 1f : Math.signum(scorer.z);
        // o destino é a bandeirinha: a câmera espera por ele entre o campo e as placas
        float turn = Math.max(0f, time - 1.6f);
        wantedEye.set(goal * 52.8f + goal * 1.6f * MathUtils.sin(turn * .35f), 1.05f + Math.min(.5f, turn * .1f), flag * (33.6f - turn * .25f));
        point.set(wantedEye.x - scorer.x, 0f, wantedEye.z - scorer.z);
        float away = point.len();
        if (away > 6.4f) wantedEye.set(scorer.x + point.x / away * 6.4f, 1.0f, scorer.z + point.z / away * 6.4f);
        wantedLook.set(scorer.x, 1.22f, scorer.z);
        wantedZoom = 47f;
    }

    // ---- intervalo ----

    private void whistle(float x, float z) {
        Figure referee = referee();
        referee.at(x, z);
        referee.mood = Mood.WHISTLE;
        referee.card = null;
        referee.gaze = new Vector3(x + 2.6f, 0f, z + 3.0f);
        wantedEye.set(x + 2.3f - time * .25f, 1.30f, z + 2.7f - time * .28f);
        wantedLook.set(x, 1.48f, z);
        wantedZoom = 42f;
    }

    private void directHalftime(float step) {
        boolean walking = time > WHISTLE_TIME;
        cast.ballVisible = !walking;
        cast.ball.set(.4f, FOOT, .5f);
        if (walking && time - step <= WHISTLE_TIME) { cast.cut(); cut = true; }
        float gone = Math.max(0f, time - WHISTLE_TIME);
        for (int i = 0; i < 22; i++) {
            Figure figure = person(i < 11, i % 11);
            Vector3 mark = marks[i];
            figure.lift = 0f;
            float depth = mark.z - gone * mark.y * 1.15f, narrow = MathUtils.clamp((depth + 40f) / 16f, .14f, 1f);
            if (!walking) figure.at(mark.x * 3.2f + (i % 3 - 1) * 5f, mark.z * .8f + 4f - time * 1.6f);
            else figure.at(mark.x * narrow, depth);
            if (depth < -41.4f) figure.visible = false;
            figure.gaze = new Vector3(0f, 0f, -60f);
            figure.mood = i % 7 == 3 ? Mood.CLAP : Mood.PLAY;
        }
        party = .15f;
        if (!walking) whistle(0f, 0f);
        else {
            Figure referee = referee();
            referee.at(4.6f, -13f - gone * 1.3f);
            referee.mood = Mood.PLAY;
            referee.gaze = null;
            wantedEye.set(3.7f - gone * .35f, 1.12f, -37.6f);
            wantedLook.set(-.7f, 1.30f, -26f);
            wantedZoom = 50f;
        }
        cast.update(step);
        if (time > HALFTIME_LENGTH) finish();
    }

    // ---- apito final ----

    private void directFullTime(float step) {
        int winner = match.getWinningClub() == null ? -1 : match.getWinningClub() == match.getHomeTeam() ? 0 : 1;
        float party0 = WHISTLE_TIME, sorrow = WHISTLE_TIME + 2.9f;
        boolean celebrating = time > party0, second = time > sorrow;
        cast.ballVisible = !celebrating;
        cast.ball.set(-.5f, FOOT, .7f);
        if (celebrating && time - step <= party0 || second && time - step <= sorrow) { cast.cut(); cut = true; }
        float gone = Math.max(0f, time - party0);
        for (int i = 0; i < 22; i++) {
            Figure figure = person(i < 11, i % 11);
            int side = i / 11, slot = i % 11;
            figure.lift = 0f;
            figure.gaze = null;
            if (winner < 0) greet(figure, side, slot, gone);
            else if (side == winner) triumph(figure, slot, gone);
            else grieve(figure, slot);
        }
        if (!celebrating) {
            for (Figure figure : cast.figures) {
                float d = (float) Math.sqrt(figure.x * figure.x + figure.z * figure.z);
                if (d < 5f) figure.at(figure.x / Math.max(.1f, d) * 7f, figure.z / Math.max(.1f, d) * 7f - 3f);
            }
            whistle(0f, 0f);
            party = .3f;
        } else {
            referee().visible = false;
            party = winner < 0 ? .2f : winner == 0 ? 1f : .15f;
            if (winner < 0) {
                float angle = (second ? 200f : 60f) + gone * 9f;
                wantedEye.set(MathUtils.cosDeg(angle) * 8.6f, second ? 1.0f : 1.45f, MathUtils.sinDeg(angle) * 8.6f);
                wantedLook.set(0f, 1.15f, 0f);
                wantedZoom = 46f;
            } else if (!second) {
                float angle = 118f - gone * 13f;
                wantedEye.set(MathUtils.cosDeg(angle) * 7.4f, .75f + gone * .16f, MathUtils.sinDeg(angle) * 7.4f);
                wantedLook.set(0f, 1.45f, 0f);
                wantedZoom = 48f;
            } else { // derrotados em primeiro plano, a festa ao fundo
                float late = time - sorrow;
                wantedEye.set(-15.6f + late * .35f, 1.0f, 8.6f);
                wantedLook.set(-9.5f, .95f, 3.4f);
                wantedZoom = 40f;
            }
        }
        cast.update(step);
        if (time > FULL_TIME_LENGTH) finish();
    }

    /** Roda de campeões: abraço no centro e gente ainda chegando correndo. */
    private void triumph(Figure figure, int slot, float gone) {
        float angle = slot * 47f + 20f, late = slot > 6 ? Math.max(0f, 1.6f - gone * .75f) : 0f, radius = (slot < 7 ? 1.55f + slot % 2 * .45f : 3.1f) + late * 8f;
        figure.at(MathUtils.cosDeg(angle) * radius, MathUtils.sinDeg(angle) * radius);
        figure.mood = late > 0f ? Mood.FLY : slot % 4 == 3 ? Mood.HUG : Mood.CELEBRATE;
        figure.gaze = slot % 3 == 0 ? new Vector3(figure.x * 4f, 0f, figure.z * 4f) : new Vector3(0f, 0f, 0f);
    }

    private static final float[][] SORROW = {{-26f, 4f}, {-11.4f, 5.6f}, {-9.1f, 3.6f}, {-13f, -3f}, {-7.6f, -8f}, {-18f, 6f}, {9f, -9f}, {12f, 4f}, {-6.6f, 7.4f}, {15f, -4f}, {-12f, 1.2f}};

    private void grieve(Figure figure, int slot) {
        figure.at(SORROW[slot][0], SORROW[slot][1]);
        figure.mood = slot == 2 || slot == 7 ? Mood.KNEEL : slot == 8 ? Mood.FALLEN : Mood.DEJECTED;
        figure.gaze = new Vector3(figure.x - 6f - slot, 0f, figure.z + (slot % 2 == 0 ? 6f : -4f));
    }

    /** Empate: adversários se cumprimentam no meio do campo. */
    private void greet(Figure figure, int side, int slot, float gone) {
        float angle = slot * 33f, ring = slot < 5 ? 1.9f : 4.4f, near = .42f + Math.max(0f, 1.1f - gone * .9f);
        float cx = MathUtils.cosDeg(angle * (slot < 5 ? 2.2f : 1f)) * ring, cz = MathUtils.sinDeg(angle * (slot < 5 ? 2.2f : 1f)) * ring;
        float ox = MathUtils.cosDeg(angle + 70f) * near * (side == 0 ? 1f : -1f), oz = MathUtils.sinDeg(angle + 70f) * near * (side == 0 ? 1f : -1f);
        figure.at(cx + ox, cz + oz);
        figure.gaze = new Vector3(cx - ox * 3f, 0f, cz - oz * 3f);
        figure.mood = near > .5f ? Mood.PLAY : slot % 3 == 0 ? Mood.CLAP : Mood.HUG;
    }

    @Override public void dispose() { view.dispose(); }

    /** Sorteio fixo por índice, para a mesma cena sair igual. */
    private static final class SceneNoise {
        static float at(int seed) {
            float value = (float) Math.sin(seed * 12.9898f + 4.1414f) * 43758.547f;
            return value - (float) Math.floor(value);
        }
    }
}
