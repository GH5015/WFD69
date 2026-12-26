package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.Disposable;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerAppearance;
import io.github.some_example_name.world.PitchCast;
import io.github.some_example_name.world.PitchCast.Figure;
import io.github.some_example_name.world.PitchCast.Mood;
import io.github.some_example_name.world.PitchMiniature;

/**
 * Os jogadores do campo tático: os mesmos atletas das cenas 3D, com uniforme, cabelo e
 * corrida de verdade, pequenos e vistos do alto. Aqui só se traduz a posição de cada um
 * no campo para o gramado em miniatura; quem anda, chuta e cai é o {@link PitchCast}.
 */
final class PitchMen implements Disposable {
    /** Veste a figura que ocupa uma posição; é o mesmo figurino das cenas. */
    interface Wardrobe { void dress(Figure figure, boolean home, int slot); }

    /** Metro da miniatura em raios da ficha antiga: um atleta em pé fica com quase três raios de altura. */
    private static final float METRE = 2.60f;
    /** Segundos de jogo que o corpo precisa para armar um chute. */
    private static final float WIND_UP = .55f;

    private final MiniTacticalField field;
    private final PitchMiniature miniature;
    private final Wardrobe wardrobe;
    private final PitchCast cast = new PitchCast();
    private final boolean night;
    private final Vector3 point = new Vector3();
    private final Vector2 refereeAt = new Vector2(.5f, .62f), wish = new Vector2();
    private final float[] lineAt = {.75f, .25f};
    private final float[][] before = new float[2][22];
    private boolean dressed, turned;
    private int turn, goals, lastParty;
    /** Metros por segundo do mais rápido e o quanto o relógio dos corpos corre além do jogo. */
    private float fastest, hurry = 1f;

    PitchMen(MiniTacticalField field, PitchMiniature miniature, PitchCast.Kit official, boolean night, Wardrobe wardrobe) {
        this.field = field;
        this.miniature = miniature;
        this.night = night;
        this.wardrobe = wardrobe;
        for (int i = 0; i <= PitchCast.LINESMEN; i++) {
            Figure figure = i == PitchCast.LINESMEN ? cast.referee() : cast.linesman(i);
            PlayerAppearance.apply(figure, null, 9000 + i * 7);
            figure.kit = official;
            figure.number = 0;
            figure.visible = true;
            if (i < PitchCast.LINESMEN) figure.flag = Color.valueOf("F2D230");
        }
    }

    boolean isReady() { return GameSettings.arePitchAthletesEnabled() && Motion.isEnabled() && miniature.isReady(); }

    /** Metro em unidades da interface, sem a aproximação dos lances de perigo. */
    private float metre() { return field.markRadius() * METRE; }
    /** Altura na tela de quem está a tantos metros do chão. */
    static float rise(float radius, float metres) { return radius * METRE * PitchMiniature.HEIGHT * metres; }

    private Vector3 place(float x, float y) {
        float metre = metre(), w = field.getWidth(), h = field.getHeight();
        float px = MiniTacticalField.MARGIN_X + field.side(x) * (w - MiniTacticalField.MARGIN_X * 2f);
        float py = MiniTacticalField.MARGIN_BOTTOM + field.side(y) * (h - MiniTacticalField.MARGIN_BOTTOM - MiniTacticalField.MARGIN_TOP);
        return point.set((px - w * .5f) / metre, 0f, -(py - h * .5f) / (metre * PitchMiniature.DEPTH));
    }

    /** @param delta tempo de jogo, já com a velocidade da transmissão; zero só redesenha */
    void act(float delta, Stage stage) {
        if (!GameSettings.arePitchAthletesEnabled() || miniature.isOff() || field.getWidth() < 60f) return;
        // um por quadro basta para as trocas; no começo, o elenco inteiro
        if (!dressed) for (int i = 0; i < 22; i++) wardrobe.dress(cast.figures[i], i < 11, i % 11);
        dressed = true;
        turn = (turn + 1) % 22;
        wardrobe.dress(cast.figures[turn], turn < 11, turn % 11);
        if (jumped(delta)) cast.cut();
        float height = PitchCast.GROUND + PitchCast.BALL + Math.max(0f, field.ballHeight()) * .94f;
        place(field.ball().x, field.ball().y);
        cast.ball.set(point.x, height, point.z);
        int scorer = field.scorer(), party = field.party();
        if (party != 0 && lastParty == 0) goals++;
        lastParty = party;
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < 11; slot++) {
            boolean home = side == 0, happy = party == (home ? 1 : -1);
            Figure figure = cast.team(home, slot);
            Vector2 at = field.team(home)[slot];
            place(at.x, at.y);
            figure.at(point.x, point.z);
            figure.lift = field.lift(home, slot) * (slot == 0 ? .42f : .50f);
            figure.visible = field.isAvailable(home, slot) || field.isSentOff(home, slot) && field.sentOffAlpha() > .4f;
            figure.mood = field.isFallen(home, slot) ? Mood.FALLEN : field.isInWall(home, slot) ? Mood.WALL
                : party != 0 && !happy ? (slot % 3 == 0 ? Mood.PLAY : Mood.DEJECTED)
                : happy ? (slot == scorer && figure.getSpeed() > 1.6f ? Mood.FLY : field.cheerMood(slot))
                : field.isSentOff(home, slot) ? Mood.DEJECTED : slot == 0 ? Mood.KEEPER : Mood.PLAY;
            figure.gaze = null;
            figure.guards = slot == 0 ? field.guardedEnd(home) : 0f;
            figure.flair = goals;
            figure.run = happy ? field.cheerRun(slot) : -1;
            figure.party = happy ? field.cheerParty(slot) : -1;
            Mood posed = field.posed(home, slot);
            if (posed != null) figure.mood = posed;
        }
        officials(delta);
        // o campo é curto para tanta correria: quando alguém dispara, as pernas aceleram em vez de o corpo deitar
        hurry = MathUtils.lerp(hurry, MathUtils.clamp(fastest / 7.5f, 1f, 2.6f), Math.min(1f, delta * 5f));
        PitchPlay.Strike strike = field.nextStrike(WIND_UP / hurry);
        if (strike != null) {
            place(strike.aimX, strike.aimY);
            cast.team(strike.home, strike.slot).expectStrike(strike.in * hurry, cast.ball, point.x, point.z, strike.hard);
        }
        cast.update(Math.min(delta, .10f) * hurry);
        miniature.draw(cast, stage, field.getWidth(), field.getHeight(), metre(), night, delta);
    }

    /** Troca de lado, reinício ou volta das táticas: todos mudam de lugar de uma vez e ninguém corre de um para o outro. */
    private boolean jumped(float delta) {
        int far = 0;
        float top = 0f, wide = field.aspect();
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < 11; slot++) {
            Vector2 at = field.team(side == 0)[slot];
            float dx = at.x - before[side][slot * 2], dy = at.y - before[side][slot * 2 + 1];
            if (dx * dx + dy * dy > .05f * .05f) far++;
            else top = Math.max(top, (float) Math.sqrt(dx * dx * wide * wide + dy * dy));
            before[side][slot * 2] = at.x;
            before[side][slot * 2 + 1] = at.y;
        }
        boolean swapped = turned != field.hasChangedEnds();
        turned = field.hasChangedEnds();
        if (delta > 0f) fastest = top * (field.getHeight() - MiniTacticalField.MARGIN_BOTTOM - MiniTacticalField.MARGIN_TOP) / metre() / delta;
        return far > 7 || swapped;
    }

    /** Árbitro na diagonal do lance e assistentes na linha do penúltimo defensor. */
    private void officials(float delta) {
        Figure referee = cast.referee();
        Vector2 ball = field.ball();
        if (field.isRefereeCalled()) wish.set(field.refereeSpot());
        else wish.set(ball.x + (ball.x > .5f ? -.085f : .085f), MathUtils.lerp(ball.y, ball.y > .5f ? .30f : .70f, .55f));
        wish.set(MathUtils.clamp(wish.x, .08f, .92f), MathUtils.clamp(wish.y, .08f, .92f)).sub(refereeAt);
        float share = Math.min(1f, delta * 1.7f), most = .26f * delta, far = wish.len() * share;
        if (far > .0001f) refereeAt.mulAdd(wish, share * Math.min(1f, most / far));
        place(refereeAt.x, refereeAt.y);
        referee.at(point.x, point.z);
        Color card = field.shownCard();
        referee.card = card;
        referee.mood = card != null ? Mood.CARD : field.isRefereeCalled() ? Mood.WHISTLE : Mood.PLAY;
        for (int i = 0; i < PitchCast.LINESMEN; i++) {
            // o assistente de cima cuida de um ataque e o de baixo, do outro
            boolean right = i == 0;
            float last = .5f, second = .5f;
            for (Vector2 man : field.team(!right)) {
                float deep = right ? man.x : 1f - man.x;
                if (deep > last) { second = last; last = deep; } else if (deep > second) second = deep;
            }
            float line = Math.max(second, right ? ball.x : 1f - ball.x), wanted = MathUtils.clamp(right ? line : 1f - line, right ? .5f : 0f, right ? 1f : .5f);
            lineAt[i] += MathUtils.clamp((wanted - lineAt[i]) * Math.min(1f, delta * 2.4f), -.24f * delta, .24f * delta);
            place(lineAt[i], right ? 1.016f : -.012f);
            cast.linesman(i).at(point.x, point.z);
        }
    }

    /** Quanto o corpo se afastou da posição do campo, em unidades da tela sem aproximação: a placa do número vai junto. */
    Vector2 drift(boolean home, int slot, Vector2 out) {
        Figure figure = cast.team(home, slot);
        Vector2 at = field.team(home)[slot];
        place(at.x, at.y);
        return out.set(figure.bodyX() - point.x, (point.z - figure.bodyZ()) * PitchMiniature.DEPTH).scl(metre()).limit(field.markRadius() * 6f);
    }

    /** Sombra primeiro; os atletas vêm depois do que está pintado no gramado. */
    void drawShade(Batch batch, float x, float y, float width, float height, float alpha) {
        batch.setColor(0f, 0f, 0f, (night ? .30f : .48f) * alpha);
        batch.draw(miniature.shade(), x, y, width, height);
    }

    void draw(Batch batch, float x, float y, float width, float height, float alpha) {
        TextureRegion men = miniature.men();
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        // contorno escuro bem leve: separa a camisa clara da linha e a verde do gramado
        batch.setColor(0f, 0f, 0f, .30f * alpha);
        for (int i = 0; i < 4; i++) batch.draw(men, x + (i == 0 ? 1f : i == 1 ? -1f : 0f), y + (i == 2 ? 1f : i == 3 ? -1f : 0f), width, height);
        batch.setColor(alpha, alpha, alpha, alpha);
        batch.draw(men, x, y, width, height);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override public void dispose() { miniature.dispose(); }
}
