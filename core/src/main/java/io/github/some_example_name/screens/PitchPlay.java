package io.github.some_example_name.screens;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import io.github.some_example_name.model.PossessionSequence;
import io.github.some_example_name.model.SetPiece;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.world.PitchCast.Mood;

import java.util.ArrayList;
import java.util.List;

/**
 * Roteiros do campo tático: bolas paradas, reinícios e comemoração. Cada um é
 * uma sequência de tempos em que os atletas correm para marcas e a bola voa.
 * O desfecho vem sempre do motor; aqui só se decide como ele é mostrado.
 *
 * As marcas são escritas como se o time com a bola atacasse para a direita.
 */
final class PitchPlay {
    private interface Update { void at(float progress); }

    /** Momento em que a cobrança ou o cartão merece ser visto de dentro do campo. */
    enum Cue { CORNER, FREE_KICK, CARD, PENALTY, OVER }

    private static final class Beat {
        private final float duration;
        private final Runnable start;
        private final Update update;
        /** Quem bate na bola quando este tempo começa, para a cena 3D armar o chute; -1 se ninguém. */
        private int striker = -1;
        private boolean strikerHome, hard;
        private float aimX, aimY;
        private Beat(float duration, Runnable start, Update update) {
            this.duration = duration; this.start = start; this.update = update;
        }
    }

    /** Como um chute termina, conforme o texto que o motor registrou na jogada. */
    enum Ending {
        GOAL, WIDE, SAVE, CORNER, BLOCK;

        static Ending of(String outcome) {
            String text = outcome == null ? "" : outcome.toLowerCase(java.util.Locale.ROOT);
            if (text.contains("rebote")) return BLOCK;
            if (text.contains("escanteio")) return CORNER;
            if (text.contains("goleiro")) return SAVE;
            if (text.contains("fora")) return WIDE;
            return GOAL;
        }
    }

    private static final int PLAYERS = 11;

    private final MiniTacticalField field;
    /** Time com a bola. */
    private final boolean home;
    private final Runnable onComplete;
    private final List<Beat> beats = new ArrayList<>();
    private int index = -1;
    private float beatTime, clock;

    private final Vector2[][] from = new Vector2[2][PLAYERS], to = new Vector2[2][PLAYERS];
    private final float[][] departure = new float[2][PLAYERS], travel = new float[2][PLAYERS];

    private PitchPlay(MiniTacticalField field, boolean home, Runnable onComplete) {
        this.field = field;
        this.home = home;
        this.onComplete = onComplete;
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < PLAYERS; slot++) {
            from[side][slot] = new Vector2(field.team(side == 0)[slot]);
            to[side][slot] = new Vector2(from[side][slot]);
        }
    }

    /** @return false quando o roteiro terminou neste passo */
    boolean act(float delta) {
        if (index < 0) next();
        float left = delta;
        while (index < beats.size()) {
            Beat beat = beats.get(index);
            float step = Math.min(left, beat.duration - beatTime);
            beatTime += step;
            clock += step;
            left -= step;
            movePlayers();
            if (beat.update != null) beat.update.at(beat.duration <= 0f ? 1f : Math.min(1f, beatTime / beat.duration));
            if (beatTime < beat.duration - .0001f) return true;
            next();
        }
        return false;
    }

    void finish() { if (onComplete != null) onComplete.run(); }

    private void next() {
        index++;
        beatTime = 0f;
        if (index < beats.size() && beats.get(index).start != null) beats.get(index).start.run();
    }

    private PitchPlay then(float duration, Runnable start, Update update) {
        beats.add(new Beat(duration, start, update));
        return this;
    }

    /** O tempo recém-escrito começa com um chute ou passe deste atleta. */
    private PitchPlay struckBy(boolean side, int slot, boolean hard, float aimX, float aimY) {
        Beat beat = beats.get(beats.size() - 1);
        beat.striker = slot;
        beat.strikerHome = side;
        beat.hard = hard;
        beat.aimX = x(aimX);
        beat.aimY = aimY;
        return this;
    }

    /** Batida que está para acontecer nos próximos {@code horizon} segundos de jogo; nulo quando não há. */
    Strike nextStrike(float horizon) {
        float wait = index < 0 || index >= beats.size() ? 0f : beats.get(index).duration - beatTime;
        for (int i = index + 1; i < beats.size() && wait <= horizon; i++) {
            Beat beat = beats.get(i);
            if (beat.striker >= 0) return new Strike(wait, beat.strikerHome, beat.striker, beat.hard, beat.aimX, beat.aimY);
            wait += beat.duration;
        }
        return null;
    }

    static final class Strike {
        final float in, aimX, aimY;
        final boolean home, hard;
        final int slot;
        Strike(float in, boolean home, int slot, boolean hard, float aimX, float aimY) {
            this.in = in; this.home = home; this.slot = slot; this.hard = hard; this.aimX = aimX; this.aimY = aimY;
        }
    }

    // =========================================================
    // MARCAS
    // =========================================================

    private float x(float attacking) { return home ? attacking : 1f - attacking; }

    /** Manda o atleta correr até a marca; todos saem com aceleração e freada suaves. */
    private void run(boolean side, int slot, float attackingX, float y, float duration) {
        int team = side ? 0 : 1;
        from[team][slot].set(field.team(side)[slot]);
        to[team][slot].set(x(attackingX), y);
        departure[team][slot] = clock;
        travel[team][slot] = Math.max(.01f, duration);
    }

    private void movePlayers() {
        for (int side = 0; side < 2; side++) for (int slot = 0; slot < PLAYERS; slot++) {
            float progress = travel[side][slot] == 0f ? 1f : MathUtils.clamp((clock - departure[side][slot]) / travel[side][slot], 0f, 1f);
            Vector2 player = field.team(side == 0)[slot];
            player.set(from[side][slot]).lerp(to[side][slot], Interpolation.smooth.apply(progress));
            if (progress >= 1f && slot != 0) {
                // Parados, os atletas continuam vivos: trocam o peso do corpo.
                float settled = Math.min(1f, (clock - departure[side][slot] - travel[side][slot]) * 3f);
                player.x += MathUtils.sin(clock * 2.3f + slot * 1.7f + side) * .0016f * settled;
                player.y += MathUtils.cos(clock * 2.9f + slot * 1.3f + side) * .0040f * settled;
            }
        }
    }

    private int taker(int preferred, int fallback) {
        if (preferred > 0 && preferred < PLAYERS && field.isAvailable(home, preferred)) return preferred;
        for (int slot = fallback; slot > 0; slot--) if (field.isAvailable(home, slot)) return slot;
        return fallback;
    }

    /** Distribui as marcas entre os atletas livres, cada marca para quem está mais perto. */
    private void fill(boolean side, float[][] marks, boolean[] used, float duration) {
        for (float[] mark : marks) {
            int slot = nearest(side, x(mark[0]), mark[1], used);
            if (slot < 0) return;
            used[slot] = true;
            run(side, slot, mark[0], mark[1], duration * MathUtils.random(.80f, 1f));
        }
    }

    private int nearest(boolean side, float worldX, float y, boolean[] used) {
        int best = -1;
        float distance = Float.MAX_VALUE;
        for (int slot = 1; slot < PLAYERS; slot++) {
            if (used != null && used[slot] || !field.isAvailable(side, slot)) continue;
            float candidate = field.distance(field.team(side)[slot].x, field.team(side)[slot].y, worldX, y);
            if (candidate < distance) { distance = candidate; best = slot; }
        }
        return best;
    }

    private static boolean[] used(int... slots) {
        boolean[] used = new boolean[PLAYERS];
        for (int slot : slots) if (slot >= 0) used[slot] = true;
        return used;
    }

    /** Devolve os dois times ao desenho tático, com quem a bola ficou. */
    private void spread(float duration, boolean attackHome, int... busy) {
        field.shapeFor(attackHome);
        boolean[] skip = used(busy);
        for (int slot = 0; slot < PLAYERS; slot++) {
            for (int side = 0; side < 2; side++) {
                if (skip[slot] && (side == 0) == home) continue;
                Vector2 target = field.shape(side == 0)[slot];
                run(side == 0, slot, home ? target.x : 1f - target.x, target.y, duration * MathUtils.random(.85f, 1f));
            }
        }
    }

    private void keeper(float attackingX, float y, float duration) { run(!home, 0, attackingX, y, duration); }

    private void carry(int slot, float progress) {
        Vector2 player = field.team(home)[slot];
        field.ball().lerp(new Vector2(player.x + (home ? .010f : -.010f), player.y), Math.min(1f, progress * 4f));
    }

    // =========================================================
    // FINALIZAÇÃO
    // =========================================================

    /** Marca dentro da pequena área, a pouco menos de cinco metros da linha. */
    private static final float CLOSE_X = .954f, CLOSE_PACE = 4.1f;

    static PitchPlay shot(MiniTacticalField field, boolean home, int shooter, PossessionSequence.VisualCue cue,
                          Ending ending, boolean closeRange, Runnable onComplete) {
        final PitchPlay play = new PitchPlay(field, home, onComplete);
        final boolean placed = cue == PossessionSequence.VisualCue.PLACED_SHOT;
        Vector2 now = field.team(home)[shooter];
        final float carriedX = home ? now.x : 1f - now.x, carriedY = now.y;
        final boolean closing = closeRange && carriedX < CLOSE_X;
        final float startX = closing ? CLOSE_X : carriedX;
        final float startY = closing ? .5f + MathUtils.clamp((carriedY - .5f) * .35f, -.10f, .10f) : carriedY;
        final float side = MathUtils.randomSign();
        final float reach = placed ? MathUtils.random(.060f, .080f) : MathUtils.random(.025f, .060f);
        final boolean over = ending == Ending.WIDE && MathUtils.randomBoolean(.4f);
        final float goalY = ending != Ending.WIDE ? .5f + side * reach
            : over ? .5f + side * MathUtils.random(0f, .06f) : pastPost(startX, startY, .5f + side * MathUtils.random(.135f, .19f));
        final boolean stopped = ending == Ending.SAVE || ending == Ending.CORNER || ending == Ending.BLOCK;
        final float goalX = stopped ? .968f : ending == Ending.WIDE && over ? 1.036f : 1.016f;
        final int marker = play.nearestOf(!home, now.x, now.y);
        // Para fora, a curva abre para longe do gol; a sorteada podia trazer a bola de volta para dentro da trave.
        final float curl = ending == Ending.WIDE && !over ? home ? side : -side : MathUtils.randomSign();
        final float distance = field.distance(startX, startY, 1f, .5f);
        // o mesmo desfecho de muitos jeitos: cavada, drible antes de bater, voleio, trivela, rasteiro ou no ângulo
        final boolean chip = ending == Ending.GOAL && !closing && cue != PossessionSequence.VisualCue.FIRST_TIME_SHOT && distance < .62f && MathUtils.randomBoolean(.14f);
        final boolean volley = !closing && !chip && !placed && MathUtils.randomBoolean(cue == PossessionSequence.VisualCue.FIRST_TIME_SHOT ? .55f : .08f);
        final boolean feint = !closing && !volley && MathUtils.randomBoolean(.30f);
        final float bend = chip ? 0f : placed ? .085f : MathUtils.randomBoolean(.25f) ? .060f : .022f;
        final float height = over ? 3.4f : chip ? .5f : MathUtils.randomBoolean(.35f) ? MathUtils.random(.05f, .20f) : MathUtils.random(.45f, stopped ? 1.55f : 1.85f);
        final float leap = chip ? .3f : MathUtils.lerp(.25f, 1f, MathUtils.clamp(height / 1.6f, 0f, 1f));

        if (closing) {
            // Livre da marcação, ele entra na pequena área antes de bater; o goleiro sai para fechar.
            float travel = field.distance(carriedX, carriedY, startX, startY) * CLOSE_PACE;
            float duration = MathUtils.clamp(travel, .30f, 1.10f);
            play.then(duration, () -> {
                field.setCarrier(home, shooter);
                field.landBall();
                play.run(home, shooter, startX, startY, duration);
                play.run(!home, marker, startX - .022f, startY + (startY > .5f ? .035f : -.035f), duration);
                play.keeper(.972f, .5f + (startY - .5f) * .5f, duration);
            }, progress -> play.carry(shooter, progress));
        }

        if (feint) {
            // finge a batida, o marcador se joga e ele corta para o outro lado
            final float away = startY > .5f ? 1f : -1f;
            final boolean slides = MathUtils.randomBoolean(.6f);
            play.then(.42f, () -> {
                field.setCarrier(home, shooter);
                field.landBall();
                play.run(!home, marker, startX + .018f, startY + away * .050f, .34f);
                if (slides) field.pose(!home, marker, Mood.TACKLE, .85f);
            }, progress -> {
                Vector2 man = field.team(home)[shooter];
                field.ball().lerp(new Vector2(man.x + (home ? .010f : -.010f), man.y - away * .034f * MathUtils.sin(progress * MathUtils.PI)), Math.min(1f, progress * 4f));
            });
        }

        play.then(volley ? .34f : .16f, () -> {
            field.setCarrier(home, shooter);
            field.landBall();
            play.run(home, shooter, startX + (closing ? .002f : .012f), startY, .16f);
            if (!closing && !feint) play.run(!home, marker, startX + .040f, startY + (.5f - startY) * .12f, .55f);
            play.keeper(chip ? .930f : .968f, .5f + (startY - .5f) * .16f, chip ? .30f : .16f);
        }, progress -> {
            play.carry(shooter, progress);
            // a bola levantada para bater sem deixar cair
            if (volley) field.ballHeight(1.15f * MathUtils.sin(progress * MathUtils.PI * .72f));
        });

        float pace = chip ? 1.02f : placed ? .80f : cue == PossessionSequence.VisualCue.FIRST_TIME_SHOT ? .60f : .56f;
        play.then(pace * MathUtils.clamp(distance / .55f, .75f, 1.25f), () -> {
            field.fly(play.x(goalX), goalY, bend * curl, over ? 1.2f : chip ? 2.7f : placed ? 1.1f : .4f, height, true);
            float dive = stopped ? goalY : ending == Ending.GOAL ? goalY - side * .046f : .5f + (goalY - .5f) * .62f;
            play.keeper(chip ? .945f : .970f, dive, chip ? .80f : .50f);
            // Quem acompanha a jogada entra na área atrás de um rebote.
            for (int slot = 7; slot < PLAYERS; slot++) {
                if (slot == shooter) continue;
                Vector2 mate = field.team(home)[slot];
                float depth = home ? mate.x : 1f - mate.x;
                play.run(home, slot, Math.min(.91f, depth + .045f), mate.y + (.5f - mate.y) * .15f, .9f);
            }
        }, progress -> {
            field.flight(Interpolation.sineOut.apply(progress));
            field.lift(!home, 0, MathUtils.sin(progress * MathUtils.PI * .5f) * leap);
        }).struckBy(home, shooter, !chip, goalX, goalY);

        final float awayY = .5f + (goalY > .5f ? 1f : -1f) * MathUtils.random(.20f, .25f);
        switch (ending) {
            case GOAL:
                return play;
            case WIDE:
                return play.then(.80f, () -> {
                    field.announce("PRA FORA!", StyleFactory.CREME_AGED);
                    if (over) field.fly(play.x(1.036f), goalY > .5f ? .72f : .28f, 0f, 1.4f, 0f, false);
                    play.run(home, shooter, startX + .030f, startY, .7f);
                    play.keeper(.965f, .5f, .8f);
                }, progress -> {
                    if (over) field.flight(Math.min(1f, progress * 1.4f));
                    field.lift(!home, 0, leap * (1f - Math.min(1f, progress * 3f)));
                });
            case SAVE:
                return play.then(.85f, () -> {
                    field.impact(play.x(goalX), goalY, StyleFactory.INFO);
                    field.announce("DEFENDEU!", StyleFactory.INFO);
                    field.setCarrier(!home, 0);
                    play.keeper(.955f, .5f + (goalY - .5f) * .4f, .8f);
                }, progress -> {
                    float fall = 1f - Math.min(1f, progress * 3f);
                    field.lift(!home, 0, leap * fall);
                    field.ballHeight(height * fall);
                    field.ball().set(field.team(!home)[0]).add(home ? -.008f : .008f, 0f);
                });
            case CORNER:
                return play.then(.60f, () -> {
                    field.impact(play.x(goalX), goalY, StyleFactory.INFO);
                    field.announce("ESPALMOU!", StyleFactory.INFO);
                    field.fly(play.x(1.024f), awayY, 0f, .9f, 0f, false);
                }, progress -> {
                    field.flight(progress);
                    field.lift(!home, 0, leap * (1f - Math.min(1f, progress * 2.5f)));
                });
            default:
                break;
        }

        // Rebote: o goleiro solta, o atacante bate de novo e a zaga trava.
        final float looseY = MathUtils.clamp(goalY + side * .10f, .30f, .70f);
        final int[] blocker = {marker};
        play.then(.44f, () -> {
            field.impact(play.x(goalX), goalY, StyleFactory.INFO);
            field.announce("NO REBOTE...", StyleFactory.WARNING);
            field.fly(play.x(.880f), looseY, .012f, .7f, 0f, false);
            play.run(home, shooter, .868f, looseY, .42f);
            blocker[0] = play.nearestOf(!home, play.x(.925f), looseY);
            play.run(!home, blocker[0], .922f, looseY + (.5f - looseY) * .35f, .55f);
        }, progress -> {
            field.flight(progress);
            field.lift(!home, 0, leap * (1f - progress));
        });
        final boolean lunge = MathUtils.randomBoolean(.5f);
        play.then(.24f, () -> {
            field.landBall();
            if (lunge) field.pose(!home, blocker[0], Mood.TACKLE, .80f);
            field.fly(play.x(.918f), looseY + (.5f - looseY) * .35f, 0f, .3f, .5f, true);
            play.keeper(.972f, .5f + (looseY - .5f) * .3f, .24f);
        }, progress -> {
            field.flight(progress);
            if (!lunge) field.lift(!home, blocker[0], progress * .7f);
        }).struckBy(home, shooter, true, 1f, .5f);
        final int[] receiver = new int[1];
        return play.then(.80f, () -> {
            field.impact(play.x(.918f), looseY, StyleFactory.WARNING);
            field.announce("BLOQUEADO!", StyleFactory.WARNING);
            float clearY = looseY > .5f ? .80f : .20f;
            field.fly(play.x(.700f), clearY, .04f, 1.8f, 0f, false);
            receiver[0] = Math.max(1, play.nearest(!home, play.x(.700f), clearY, used(blocker[0])));
            play.run(!home, receiver[0], .700f, clearY, .78f);
        }, progress -> {
            field.flight(progress);
            if (!lunge) field.lift(!home, blocker[0], .7f * (1f - Math.min(1f, progress * 3f)));
        }).then(.02f, () -> { field.landBall(); field.setCarrier(!home, receiver[0]); }, null);
    }

    /** Mira além da linha para que, mesmo de ângulo fechado, a bola cruze o fundo por fora da trave. */
    private static float pastPost(float startX, float startY, float crossingY) {
        return crossingY + (crossingY - startY) * .016f / Math.max(.05f, 1f - startX);
    }

    // =========================================================
    // ESCANTEIO
    // =========================================================

    /** Com finalização, alguém cabeceia e o lance termina como o motor decidiu; sem ela, a defesa afasta ou o goleiro fica com a bola. */
    static PitchPlay corner(MiniTacticalField field, SetPiece piece, boolean showWinning, Runnable onComplete) {
        final PitchPlay play = new PitchPlay(field, piece.isHomeTaking(), onComplete);
        final int taker = play.taker(piece.getTakerSlot(), 10);
        final boolean top = field.team(play.home)[taker].y > .5f;
        final float flagY = top ? .985f : .015f, inward = top ? -1f : 1f;

        if (showWinning) {
            final int marker = play.rival(piece, taker);
            play.then(.80f, () -> {
                field.setCarrier(play.home, taker);
                play.run(play.home, taker, .905f, .5f - inward * .36f, .75f);
                play.run(!play.home, marker, .930f, .5f - inward * .33f, .78f);
                play.keeper(.965f, .5f - inward * .05f, .7f);
            }, progress -> play.carry(taker, progress));
            play.then(.34f, () -> {
                field.impact(x(play, .92f), .5f - inward * .345f, StyleFactory.WARNING);
                field.fly(x(play, 1.022f), .5f - inward * .27f, 0f, .25f, 0f, false);
            }, field::flight);
        }

        final float[][] boxMarks = {
            {.945f, y(.40f, inward)}, {.905f, y(.47f, inward)}, {.925f, y(.56f, inward)},
            {.945f, y(.66f, inward)}, {.870f, y(.58f, inward)}, {.815f, y(.44f, inward)}};
        play.then(1.20f, () -> {
            field.setCarrier(play.home, taker);
            field.landBall();
            field.announce("ESCANTEIO", StyleFactory.PLAYOFF_GOLD);
            play.run(play.home, taker, .982f, flagY - inward * .010f, 1.15f);
            boolean[] attackers = used(taker), defenders = used();
            play.fill(play.home, boxMarks, attackers, 1.15f);
            play.fill(play.home, new float[][] {{.600f, .34f}, {.580f, .66f}, {.480f, .50f}}, attackers, 1.15f);
            float[][] guard = new float[10][];
            for (int mark = 0; mark < boxMarks.length; mark++) {
                guard[mark] = new float[] {boxMarks[mark][0] + .022f, boxMarks[mark][1] - inward * .035f};
            }
            guard[6] = new float[] {.982f, y(.41f, inward)};
            guard[7] = new float[] {.960f, y(.49f, inward)};
            guard[8] = new float[] {.840f, y(.33f, inward)};
            guard[9] = new float[] {.560f, .50f};
            play.fill(!play.home, guard, defenders, 1.15f);
            play.keeper(.978f, y(.50f, inward), .9f);
        }, progress -> field.ball().lerp(new Vector2(x(play, .992f), flagY), progress));

        final SetPiece.Finish finish = piece.getFinish();
        // curto, um companheiro encosta e é ele quem levanta; senão a bola vai da bandeirinha
        final int helper = MathUtils.randomBoolean(.24f) ? play.nearest(play.home, x(play, .93f), y(.10f, inward), used(taker, piece.getFinisherSlot())) : -1;
        final boolean quick = helper > 0;
        final int crosser = quick ? helper : taker;
        final float crossX = .938f, crossY = flagY + inward * .100f;
        if (quick) {
            play.then(.46f, () -> play.run(play.home, helper, crossX + .012f, crossY - inward * .012f, .44f), null);
            play.then(.50f, () -> field.fly(x(play, crossX), crossY, 0f, .1f, 0f, false), field::flight).struckBy(play.home, taker, false, crossX, crossY);
            play.then(.36f, () -> {
                field.landBall();
                field.cue(Cue.CORNER, helper, play.home);
                play.run(play.home, helper, crossX - .006f, crossY + inward * .010f, .34f);
                play.run(play.home, taker, .950f, flagY + inward * .015f, .6f);
            }, null);
        } else {
            // Empurra-empurra na área enquanto o batedor toma distância.
            play.then(.40f, () -> {
                field.cue(Cue.CORNER, taker, play.home);
                play.run(play.home, taker, 1.008f, flagY - inward * .030f, .35f);
            }, null);
            play.then(.24f, () -> play.run(play.home, taker, .992f, flagY, .24f), null);
        }

        final boolean claimed = finish == null && MathUtils.randomBoolean(.35f);
        final float dropX = finish != null ? MathUtils.random(.915f, .955f) : claimed ? .957f : .930f;
        // primeiro pau, meio da área ou segundo pau; a curva vem fechada ou aberta
        final int spot = MathUtils.random(2);
        final float dropY = y(finish != null ? spot == 0 ? MathUtils.random(.41f, .45f) : spot == 1 ? MathUtils.random(.47f, .53f) : MathUtils.random(.55f, .60f) : MathUtils.random(.44f, .55f), inward);
        final float swing = (MathUtils.randomBoolean(.62f) ? 1f : -.8f) * MathUtils.random(.08f, .12f), loft = spot == 0 ? 2.7f : spot == 1 ? 3.4f : 4.0f;
        final boolean volley = finish != null && MathUtils.randomBoolean(.22f);
        final int[] header = new int[2];
        play.then(.95f, () -> {
            field.fly(x(play, dropX), dropY, inward * (play.home ? 1f : -1f) * swing, finish == null ? 3.4f : loft, claimed ? 2.5f : volley ? .85f : 2.2f, false);
            for (int slot = 1; slot < PLAYERS; slot++) {
                if (slot != taker && slot != crosser && Math.abs(field.team(play.home)[slot].x - x(play, .91f)) < .07f) {
                    play.run(play.home, slot, dropX - .024f, dropY + (slot % 3 - 1) * .075f, .90f);
                }
            }
            header[0] = play.nearestOf(!play.home, x(play, dropX), dropY);
            header[1] = Math.max(1, play.nearest(play.home, x(play, dropX), dropY, used(crosser)));
            if (finish != null) {
                int chosen = piece.getFinisherSlot();
                if (chosen > 0 && chosen != taker && field.isAvailable(play.home, chosen)) header[1] = chosen;
                play.run(play.home, header[1], dropX - .006f, dropY, .90f);
            }
            play.run(!play.home, header[0], dropX + .012f, dropY + .012f, .88f);
            if (claimed) play.keeper(dropX, dropY, .85f);
        }, progress -> {
            field.flight(progress);
            float jump = MathUtils.sin(MathUtils.clamp((progress - .68f) / .32f, 0f, 1f) * MathUtils.PI * .5f);
            field.lift(!play.home, claimed ? 0 : header[0], jump * (finish == null ? 1.3f : .8f));
            field.lift(play.home, header[1], jump * (finish == null ? 1f : volley ? 0f : 1.3f));
        }).struckBy(play.home, crosser, true, dropX, dropY);

        if (finish != null) return play.headed(finish, dropX, dropY, header, volley);
        if (claimed) {
            play.then(.80f, () -> {
                field.setCarrier(!play.home, 0);
                field.announce("O GOLEIRO FICA COM ELA!", StyleFactory.INFO);
                play.keeper(.945f, .50f, .75f);
            }, progress -> {
                field.lift(!play.home, 0, 1.3f * (1f - Math.min(1f, progress * 3f)));
                field.lift(play.home, header[1], 1f - Math.min(1f, progress * 3f));
                field.ballHeight(MathUtils.lerp(2.5f, 1.1f, Math.min(1f, progress * 2f)));
                field.ball().set(field.team(!play.home)[0]).add(play.home ? -.008f : .008f, 0f);
            });
            // com a bola nas mãos ele já arma a saída: arremessa para quem estiver livre
            final int[] outlet = new int[1];
            play.then(.42f, () -> field.pose(!play.home, 0, Mood.THROW, 1.1f), progress -> field.ballHeight(MathUtils.lerp(1.1f, 1.9f, progress)));
            play.then(.80f, () -> {
                float outX = .760f, outY = MathUtils.randomBoolean() ? .20f : .80f;
                outlet[0] = play.nearestOf(!play.home, x(play, outX), outY);
                play.run(!play.home, outlet[0], outX, outY, .78f);
                field.fly(x(play, outX), outY, .02f, .5f, 0f, false);
            }, field::flight);
            return play.then(.02f, () -> { field.landBall(); field.setCarrier(!play.home, outlet[0]); }, null);
        }
        final float outY = MathUtils.random(.22f, .78f);
        final int[] receiver = new int[1];
        play.then(.85f, () -> {
            field.impact(x(play, dropX), dropY, StyleFactory.INFO);
            field.announce("AFASTA A DEFESA!", StyleFactory.INFO);
            field.fly(x(play, .640f), outY, .05f, 2.0f, 0f, false);
            receiver[0] = Math.max(1, play.nearest(!play.home, x(play, .640f), outY, used(header[0])));
            play.run(!play.home, receiver[0], .640f, outY, .82f);
        }, progress -> {
            field.flight(progress);
            field.lift(!play.home, header[0], 1.3f * (1f - Math.min(1f, progress * 3f)));
            field.lift(play.home, header[1], 1f - Math.min(1f, progress * 3f));
        });
        return play.then(.10f, () -> { field.landBall(); field.setCarrier(!play.home, receiver[0]); }, null);
    }

    /** A cabeçada, ou o voleio, depois da cobrança: rede, defesa ou para fora. */
    private PitchPlay headed(SetPiece.Finish finish, float fromX, float fromY, int[] header, boolean volley) {
        final float height = MathUtils.randomBoolean(.45f) ? MathUtils.random(.08f, .25f) : MathUtils.random(.7f, 1.7f), up = volley ? 0f : 1.3f;
        final float side = MathUtils.randomSign();
        final boolean goal = finish == SetPiece.Finish.GOAL, saved = finish == SetPiece.Finish.SAVE;
        final float goalX = goal ? 1.016f : saved ? .970f : 1.036f;
        final float goalY = goal ? .5f + side * MathUtils.random(.050f, .075f)
            : saved ? .5f + side * MathUtils.random(.020f, .050f) : pastPost(fromX, fromY, .5f + side * MathUtils.random(.135f, .19f));
        then(.44f, () -> {
            field.fly(x(goalX), goalY, 0f, .15f, height, true);
            keeper(.974f, goal ? goalY - side * .050f : saved ? goalY : .5f + side * .055f, .42f);
        }, progress -> {
            field.flight(progress);
            field.lift(!home, 0, MathUtils.sin(progress * MathUtils.PI * .5f) * .8f);
            field.lift(home, header[1], up * (1f - Math.min(1f, progress * 1.6f)));
            field.lift(!home, header[0], .8f * (1f - Math.min(1f, progress * 1.6f)));
        });
        if (volley) struckBy(home, header[1], true, goalX, goalY);
        if (goal) return then(.12f, field::hitNet, null);
        return then(.85f, () -> {
            if (saved) {
                field.impact(x(goalX), goalY, StyleFactory.INFO);
                field.announce("DEFENDEU!", StyleFactory.INFO);
                field.setCarrier(!home, 0);
            } else field.announce("PRA FORA!", StyleFactory.CREME_AGED);
        }, progress -> {
            float fall = 1f - Math.min(1f, progress * 3f);
            field.lift(!home, 0, .8f * fall);
            if (!saved) return;
            field.ballHeight(height * fall);
            field.ball().set(field.team(!home)[0]).add(home ? -.008f : .008f, 0f);
        });
    }

    /** Espelha a marca para o lado de onde vem a cobrança. */
    private static float y(float near, float inward) { return inward > 0f ? near : 1f - near; }

    private static float x(PitchPlay play, float attacking) { return play.x(attacking); }

    private int nearestOf(boolean side, float worldX, float y) { return Math.max(1, nearest(side, worldX, y, null)); }

    private int rival(SetPiece piece, int against) {
        int slot = piece.getRivalSlot();
        if (slot > 0 && slot < PLAYERS && field.isAvailable(!home, slot)) return slot;
        Vector2 target = field.team(home)[against];
        return nearestOf(!home, target.x, target.y);
    }

    // =========================================================
    // FALTA DIRETA
    // =========================================================

    static PitchPlay freeKick(MiniTacticalField field, SetPiece piece, boolean goal, Runnable onComplete) {
        final PitchPlay play = new PitchPlay(field, piece.isHomeTaking(), onComplete);
        final int taker = play.taker(piece.getTakerSlot(), 9);
        // Sem cobrador definido o motor diz que a cobrança não leva perigo: fica na barreira.
        final boolean blocked = !goal && piece.getTakerName() == null;
        final float spotX = MathUtils.random(.735f, .780f);
        final float spotY = .5f + MathUtils.random(.05f, .17f) * MathUtils.randomSign();
        final int decoy = play.nearest(play.home, play.x(spotX), spotY, used(taker));

        // A barreira fecha a linha entre a bola e o centro do gol.
        float aspect = field.aspect();
        final Vector2 aim = new Vector2((1f - spotX) * aspect, .5f - spotY).nor();
        final float wallX = spotX + aim.x * .165f / aspect, wallY = spotY + aim.y * .165f;
        final float[][] wall = new float[4][];
        for (int man = 0; man < wall.length; man++) {
            float offset = (man - 1.5f) * .062f;
            wall[man] = new float[] {wallX - aim.y * offset / aspect, wallY + aim.x * offset};
        }
        final boolean[] inWall = new boolean[PLAYERS];

        play.then(1.30f, () -> {
            field.setCarrier(play.home, taker);
            field.landBall();
            field.announce("FALTA PERIGOSA", StyleFactory.PLAYOFF_GOLD);
            play.run(play.home, taker, spotX - .050f, spotY - Math.signum(.5f - spotY) * .050f, 1.2f);
            if (decoy > 0) play.run(play.home, decoy, spotX - .040f, spotY + Math.signum(.5f - spotY) * .065f, 1.2f);
            boolean[] attackers = used(taker, decoy), defenders = used();
            play.fill(!play.home, wall, defenders, 1.2f);
            System.arraycopy(defenders, 0, inWall, 0, PLAYERS);
            play.fill(!play.home, new float[][] {{.905f, .24f}, {.905f, .77f}, {.915f, .36f}, {.915f, .65f}, {.720f, .28f}, {.600f, .52f}}, defenders, 1.2f);
            play.fill(play.home, new float[][] {{.885f, .28f}, {.885f, .73f}, {.895f, .40f}, {.895f, .61f}, {.640f, .22f}, {.640f, .78f}, {.520f, .40f}, {.520f, .62f}}, attackers, 1.2f);
            play.keeper(.976f, .5f - Math.signum(.5f - spotY) * .030f, 1f);
        }, progress -> field.ball().lerp(new Vector2(play.x(spotX), spotY), Math.min(1f, progress * 1.6f)));

        play.then(.60f, () -> {
            field.setWall(!play.home, inWall);
            field.cue(Cue.FREE_KICK, taker, play.home);
        }, progress -> field.team(!play.home)[0].y += MathUtils.sin(progress * MathUtils.PI * 5f) * .012f);
        // O outro passa por cima da bola antes de o cobrador bater.
        play.then(.30f, () -> { if (decoy > 0) play.run(play.home, decoy, spotX + .030f, spotY - Math.signum(.5f - spotY) * .030f, .42f); }, null);
        play.then(.26f, () -> play.run(play.home, taker, spotX - .006f, spotY, .26f), null);

        if (blocked) {
            play.then(.34f, () -> field.fly(play.x(wallX - .012f), wallY, 0f, .5f, .6f, true), progress -> {
                field.flight(progress);
                play.jump(inWall, progress);
            }).struckBy(play.home, taker, true, wallX, wallY);
            final int[] receiver = new int[1];
            final float looseY = MathUtils.clamp(spotY + .22f * MathUtils.randomSign(), .15f, .85f);
            return play.then(.75f, () -> {
                field.impact(play.x(wallX), wallY, StyleFactory.WARNING);
                field.announce("NA BARREIRA!", StyleFactory.WARNING);
                field.fly(play.x(.600f), looseY, .03f, 1.4f, 0f, false);
                receiver[0] = play.nearest(!play.home, play.x(.600f), looseY, inWall);
                if (receiver[0] < 0) receiver[0] = 1;
                play.run(!play.home, receiver[0], .600f, looseY, .72f);
            }, field::flight).then(.10f, () -> { field.landBall(); field.setCarrier(!play.home, receiver[0]); }, null);
        }

        final float corner = goal ? .5f + .072f * MathUtils.randomSign() : .5f + MathUtils.random(-.05f, .05f);
        // por cima com efeito, por baixo da barreira que pula, ou de folha seca
        final int way = goal ? MathUtils.random(3) : 0;
        final float high = !goal ? 2.6f : way == 2 ? .12f : way == 3 ? .35f : MathUtils.random(.8f, 1.9f);
        play.then(way == 2 ? .62f : .78f, () -> {
            float bend = MathUtils.randomSign() * (way == 2 ? .012f : way == 3 ? .020f : .075f);
            field.fly(play.x(goal ? 1.016f : 1.002f), corner, bend, way == 2 ? .05f : way == 3 ? 3.1f : 2.6f, high, true);
            // Gol: o goleiro voa e não alcança. Para fora: ele acompanha até o travessão.
            play.keeper(.978f, goal ? corner - Math.signum(corner - .5f) * .042f : corner, .74f);
        }, progress -> {
            field.flight(Interpolation.sineOut.apply(progress));
            play.jump(inWall, MathUtils.clamp(progress * 2.2f, 0f, 1f));
            field.lift(!play.home, 0, MathUtils.sin(progress * MathUtils.PI) * .9f);
        }).struckBy(play.home, taker, true, 1f, corner);
        if (goal) return play.then(.12f, field::hitNet, null);
        return play.then(.95f, () -> {
            field.impact(play.x(1f), corner, StyleFactory.CREME_AGED);
            field.announce("RASPOU O TRAVESSÃO!", StyleFactory.CREME_AGED);
            field.fly(play.x(1.036f), corner > .5f ? .72f : .28f, 0f, 1.6f, 0f, false);
        }, progress -> field.flight(Math.min(1f, progress * 1.5f)));
    }

    private void jump(boolean[] wall, float progress) {
        for (int slot = 1; slot < PLAYERS; slot++) if (wall[slot]) field.lift(!home, slot, MathUtils.sin(progress * MathUtils.PI) * 1.1f);
    }

    // =========================================================
    // FALTA E CARTÃO
    // =========================================================

    static PitchPlay foul(MiniTacticalField field, SetPiece piece, Runnable onWhistle, Runnable onComplete) {
        final PitchPlay play = new PitchPlay(field, piece.isHomeTaking(), onComplete);
        final boolean red = piece.getKind() == SetPiece.Kind.RED_CARD, card = red || piece.getKind() == SetPiece.Kind.YELLOW_CARD;
        final int victim = play.taker(piece.getTakerSlot(), 8);
        final int offender = red && piece.getRivalSlot() >= 0 ? piece.getRivalSlot() : play.rival(piece, victim);
        Vector2 now = field.team(play.home)[victim];
        final float spotX = MathUtils.clamp((play.home ? now.x : 1f - now.x) + .045f, .30f, .68f);
        final float spotY = MathUtils.clamp(now.y, .16f, .84f);

        final boolean sliding = MathUtils.randomBoolean(card ? .75f : .45f);
        play.then(.62f, () -> {
            if (red) field.showSentOff(!play.home, offender, piece.getRivalNumber());
            field.setCarrier(play.home, victim);
            play.run(play.home, victim, spotX, spotY, .62f);
            play.run(!play.home, offender, spotX + .014f, spotY + .030f, .60f);
        }, progress -> {
            play.carry(victim, progress);
            // o carrinho chega antes da bola
            if (sliding && progress > .55f && field.posed(!play.home, offender) == null) field.pose(!play.home, offender, Mood.TACKLE, .60f);
        });

        play.then(.55f, () -> {
            field.impact(play.x(spotX), spotY, card ? StyleFactory.DANGER : StyleFactory.WARNING);
            field.fallen(play.home, victim);
            field.landBall();
            field.referee(play.x(spotX - .040f), spotY - (spotY > .3f ? .085f : -.085f));
            play.run(!play.home, offender, spotX + .040f, spotY + .070f, .45f);
            if (onWhistle != null) onWhistle.run();
        }, progress -> field.ball().lerp(new Vector2(play.x(spotX + .012f), spotY - .035f), progress * .3f));

        if (card) {
            play.then(.95f, () -> {
                field.showCard(!play.home, offender, red);
                field.cue(Cue.CARD, offender, !play.home);
                field.announce(red ? "EXPULSO!" : "CARTÃO AMARELO", red ? StyleFactory.DANGER : StyleFactory.SOFT_YELLOW);
            }, null);
        }
        if (red) {
            // O expulso deixa o campo pela lateral mais próxima.
            play.then(1.05f, () -> play.run(!play.home, offender, spotX + .040f, spotY > .5f ? 1.03f : -.03f, 1.05f),
                progress -> field.fadeSentOff(1f - progress));
        }

        final int mate = Math.max(1, play.nearest(play.home, play.x(spotX - .10f), spotY > .5f ? spotY - .25f : spotY + .25f, used(victim)));
        play.then(.30f, () -> {
            if (card) field.cue(Cue.OVER, victim, play.home);
            field.hideIncident();
            field.setCarrier(play.home, victim);
        }, progress -> play.carry(victim, progress));
        play.then(.45f, () -> {
            Vector2 target = field.team(play.home)[mate];
            field.fly(target.x, target.y, .03f, .2f, 0f, false);
        }, field::flight);
        return play.then(.02f, () -> { field.landBall(); field.setCarrier(play.home, mate); }, null);
    }

    // =========================================================
    // PÊNALTI
    // =========================================================

    /** Disputa decisiva: caminhada, paradinha, batida, salto e reação. */
    static PitchPlay penalty(MiniTacticalField field, boolean home, boolean scored, int kickerSlot, Runnable onComplete) {
        final PitchPlay play = new PitchPlay(field, home, onComplete);
        final int kicker = play.taker(kickerSlot, 9);
        final float side = MathUtils.randomSign();
        final float targetY = .5f + side * MathUtils.random(.052f, .076f);
        final boolean fooled = scored && MathUtils.randomBoolean(.6f);
        // paradinha, corrida direta ou passinhos; e, com o goleiro no chão, a cavadinha no meio
        final int approach = MathUtils.random(2);
        final boolean panenka = scored && fooled && MathUtils.randomBoolean(.25f);
        final float height = MathUtils.randomBoolean(.5f) ? MathUtils.random(.08f, .30f) : MathUtils.random(.5f, scored ? 1.8f : 1.2f);

        play.then(.80f, () -> {
            for (int slot = 1; slot < PLAYERS; slot++) {
                float row = .5f + (slot - 5.5f) * .066f;
                play.run(home, slot, .465f, row, .75f);
                play.run(!home, slot, .535f, row, .75f);
            }
            play.run(home, 0, .040f, .50f, .5f);
            play.keeper(.982f, .50f, .5f);
            field.setCarrier(home, kicker);
            field.landBall();
            play.run(home, kicker, .842f, .5f + side * .035f, .78f);
        }, progress -> field.ball().lerp(new Vector2(play.x(.890f), .5f), Math.min(1f, progress * 2f)));

        play.then(.62f, () -> {
            field.cue(Cue.PENALTY, kicker, home);
            if (approach == 1) play.run(home, kicker, .884f, .5f, .62f);
            else play.run(home, kicker, .866f, .5f + side * .018f, .30f);
        }, progress -> {
            if (approach == 2) field.lift(home, kicker, Math.abs(MathUtils.sin(progress * MathUtils.PI * 4f)) * .22f * (1f - progress));
            // Paradinha no meio da corrida; o goleiro balança sobre a linha.
            if (approach != 1 && progress > .62f && play.to[home ? 0 : 1][kicker].x != play.x(.884f)) play.run(home, kicker, .884f, .5f, .22f);
            field.team(!home)[0].y = .5f + MathUtils.sin(progress * MathUtils.PI * 3f) * .022f;
        });

        play.then(panenka ? .86f : .50f, () -> {
            field.fly(play.x(scored ? 1.016f : .974f), panenka ? .5f : targetY, panenka ? 0f : side * .012f, panenka ? 1.9f : .4f, panenka ? 1f : height, true);
            play.keeper(.976f, !scored ? targetY : fooled ? 1f - targetY : targetY - side * .044f, .46f);
        }, progress -> {
            field.flight(Interpolation.sineOut.apply(progress));
            field.lift(!home, 0, MathUtils.sin(progress * MathUtils.PI * .5f) * .8f);
        }).struckBy(home, kicker, !panenka, 1f, panenka ? .5f : targetY);

        final float looseY = targetY + side * .16f;
        return play.then(.95f, () -> {
            if (scored) {
                field.hitNet();
                field.announce("GOL!", StyleFactory.PLAYOFF_GOLD);
                play.run(home, kicker, .800f, .5f - side * .30f, .9f);
            } else {
                field.impact(play.x(.974f), targetY, StyleFactory.INFO);
                field.announce("DEFENDEU!", StyleFactory.INFO);
                field.fly(play.x(.925f), looseY, 0f, .8f, 0f, false);
            }
        }, progress -> {
            if (!scored) field.flight(Math.min(1f, progress * 1.8f));
            field.lift(!home, 0, .8f * (1f - Math.min(1f, progress * 2.5f)));
            if (scored) field.lift(home, kicker, Math.abs(MathUtils.sin(progress * MathUtils.PI * 3f)) * .7f);
        });
    }

    // =========================================================
    // REINÍCIOS
    // =========================================================

    static PitchPlay kickOff(MiniTacticalField field, boolean home, boolean opening) {
        final PitchPlay play = new PitchPlay(field, home, null);
        final int first = play.taker(9, 9), second = play.taker(first == 10 ? 9 : 10, 8);
        final int[] back = {6};
        play.then(opening ? .60f : 1.25f, () -> {
            field.setCarrier(home, first);
            field.shapeFor(home);
            for (int slot = 0; slot < PLAYERS; slot++) {
                play.lineUp(home, slot, opening);
                play.lineUp(!home, slot, opening);
            }
            play.place(home, first, .492f, .50f, opening);
            play.place(home, second, .482f, .59f, opening);
            back[0] = play.nearest(home, play.x(.36f), .45f, used(first, second));
            if (back[0] < 0) back[0] = second;
            if (opening) { field.landBall(); field.ball().set(.5f, .5f); }
        }, progress -> { if (!opening) field.ball().lerp(new Vector2(.5f, .5f), Math.min(1f, progress * 1.4f)); });
        play.then(.35f, null, null);
        final int way = MathUtils.random(3);
        if (way == 1) { // o primeiro rola de lado e o segundo é quem recua
            play.then(.26f, () -> field.fly(play.x(.480f), .575f, 0f, 0f, 0f, false), field::flight).struckBy(home, first, false, .480f, .575f);
            play.then(.18f, field::landBall, null);
        }
        play.then(.50f, () -> {
            Vector2 target = field.team(home)[back[0]];
            field.fly(target.x, target.y, .02f, .1f, 0f, false);
        }, field::flight).struckBy(home, way == 1 ? second : first, false, .36f, .45f);
        if (way == 2) { // recuo e lançamento direto para a ponta
            final int[] wing = {10};
            play.then(.34f, () -> { field.landBall(); field.setCarrier(home, back[0]); }, null);
            play.then(1.10f, () -> {
                float y = MathUtils.randomBoolean() ? .16f : .84f;
                wing[0] = Math.max(1, play.nearest(home, play.x(.62f), y, used(first, second, back[0])));
                play.run(home, wing[0], .650f, y, 1.05f);
                field.fly(play.x(.650f), y, .05f * MathUtils.randomSign(), 3.2f, 0f, false);
            }, field::flight);
            return play.then(.02f, () -> { field.landBall(); field.setCarrier(home, wing[0]); }, null);
        }
        return play.then(.02f, () -> { field.landBall(); field.setCarrier(home, back[0]); }, null);
    }

    /** Cada time no próprio campo, e o adversário fora do círculo central. */
    private void lineUp(boolean side, int slot, boolean instant) {
        Vector2 shape = field.shape(side)[slot];
        float depth = side ? shape.x : 1f - shape.x;
        float own = slot == 0 ? .045f : MathUtils.clamp(.10f + (depth - .10f) * .60f, .12f, .465f);
        if (side != home && slot > 0 && Math.abs(shape.y - .5f) < .17f) own = Math.min(own, .415f);
        place(side, slot, side == home ? own : 1f - own, shape.y, instant);
    }

    private void place(boolean side, int slot, float attackingX, float y, boolean instant) {
        run(side, slot, attackingX, y, instant ? .01f : 1.20f);
        if (instant) {
            field.team(side)[slot].set(x(attackingX), y);
            from[side ? 0 : 1][slot].set(x(attackingX), y);
        }
    }

    static PitchPlay goalKick(MiniTacticalField field, boolean home) {
        final PitchPlay play = new PitchPlay(field, home, null);
        final float spotY = field.ball().y > .5f ? .585f : .415f;
        final int[] target = {8};
        play.then(.85f, () -> {
            field.setCarrier(home, 0);
            field.landBall();
            play.spread(.85f, home, 0);
            play.run(home, 0, .030f, spotY, .75f);
        }, progress -> field.ball().lerp(new Vector2(play.x(.052f), spotY), Math.min(1f, progress * 1.8f)));
        if (MathUtils.randomBoolean(.38f)) { // saída curta, com um zagueiro aberto na área
            final float openY = spotY > .5f ? .26f : .74f;
            play.then(.26f, () -> {
                play.run(home, 0, .048f, spotY, .26f);
                target[0] = Math.max(1, play.nearest(home, play.x(.105f), openY, null));
                play.run(home, target[0], .110f, openY, .90f);
            }, null);
            play.then(.68f, () -> field.fly(play.x(.110f), openY, .010f, .1f, 0f, false), field::flight).struckBy(home, 0, false, .110f, openY);
            return play.then(.02f, () -> { field.landBall(); field.setCarrier(home, target[0]); }, null);
        }
        play.then(.22f, () -> play.run(home, 0, .048f, spotY, .22f), null);
        play.then(1.05f, () -> {
            target[0] = play.taker(MathUtils.random(6, 10), 8);
            Vector2 mate = field.team(home)[target[0]];
            float landingX = MathUtils.clamp(home ? mate.x : 1f - mate.x, .42f, .66f);
            field.fly(play.x(landingX), mate.y, .06f * MathUtils.randomSign(), 3.6f, .6f, false);
            play.run(home, target[0], landingX, mate.y, 1f);
            int challenger = play.nearestOf(!home, play.x(landingX), mate.y);
            play.run(!home, challenger, landingX + .018f, mate.y + .040f, 1f);
        }, progress -> {
            field.flight(progress);
            field.lift(home, target[0], MathUtils.sin(MathUtils.clamp((progress - .75f) * 4f, 0f, 1f) * MathUtils.PI));
        }).struckBy(home, 0, true, .55f, .5f);
        return play.then(.02f, () -> { field.landBall(); field.setCarrier(home, target[0]); }, null);
    }

    static PitchPlay throwIn(MiniTacticalField field, boolean home) {
        final PitchPlay play = new PitchPlay(field, home, null);
        final float edge = field.ball().y > .5f ? 1.010f : -.010f;
        final float spotX = MathUtils.clamp(play.home ? field.ball().x : 1f - field.ball().x, .12f, .88f);
        final int taker = play.nearestOf(home, play.x(spotX), edge);
        final int mate = Math.max(1, play.nearest(home, play.x(spotX + .06f), edge > .5f ? .72f : .28f, used(taker)));
        play.then(.38f, () -> field.fly(play.x(spotX), edge, 0f, .1f, 0f, false), field::flight);
        // perto da área a cobrança pode ir direto para o meio dela
        final boolean far = spotX > .72f && MathUtils.randomBoolean(.55f);
        final float meetX = far ? MathUtils.clamp(spotX + .07f, .86f, .93f) : MathUtils.clamp(spotX + MathUtils.random(-.050f, .060f), .08f, .92f);
        final float meetY = far ? .5f + (edge > .5f ? .10f : -.10f) : edge > .5f ? .78f : .22f;
        play.then(.62f, () -> {
            field.landBall();
            field.setCarrier(home, taker);
            if (far) field.announce("LATERAL NA ÁREA", StyleFactory.CREME_AGED);
            play.run(home, taker, spotX, edge, .58f);
            play.run(home, mate, meetX, meetY, .60f);
            if (far) play.run(!home, Math.max(1, play.nearest(!home, play.x(meetX), meetY, null)), meetX + .016f, meetY, .62f);
        }, null);
        // a bola sobe às mãos e vai para trás da cabeça
        play.then(.38f, () -> field.pose(home, taker, Mood.THROW, far ? 1.3f : 1.1f), progress -> {
            Vector2 man = field.team(home)[taker];
            field.ball().set(man.x, man.y);
            field.ballHeight(1.95f * Math.min(1f, progress * 1.7f));
        });
        play.then(far ? .95f : .55f, () -> {
            Vector2 target = field.team(home)[mate];
            field.fly(target.x, target.y, .01f, far ? 2.0f : .5f, 0f, false);
        }, field::flight);
        return play.then(.02f, () -> { field.landBall(); field.setCarrier(home, mate); }, null);
    }

    // =========================================================
    // COMEMORAÇÃO
    // =========================================================

    /** @param onBanner avisado depois que a rede balança e o time corre para comemorar */
    static PitchPlay celebration(MiniTacticalField field, boolean home, int scorer, Runnable onBanner) {
        final PitchPlay play = new PitchPlay(field, home, null);
        final float flagY = field.team(home)[scorer].y > .5f ? .90f : .10f, inward = flagY > .5f ? -1f : 1f;
        final int kind = MathUtils.random(6);
        // os gestos são os do corpo 3D: 5 dança, 7 embala o bebê, 9 continência, 10 braços cruzados, 11 dedos para o céu
        final int routine = new int[] {5, 7, 9, 8}[MathUtils.random(3)];
        switch (kind) {
            case 1: field.cheer(1, 1, 1, -1, Mood.CELEBRATE); break;
            case 2: field.cheer(-1, routine, -1, routine, Mood.CELEBRATE); break;
            case 3: field.cheer(0, 20, -1, -1, Mood.HUG); break;
            case 4: field.cheer(3, 10, -1, -1, Mood.CELEBRATE); break;
            case 5: field.cheer(4, 11, -1, -1, Mood.CLAP); break;
            case 6: field.cheer(-1, 21, -1, -1, Mood.CELEBRATE); break; // mortal ou estrela, com espaço em volta
            default: field.cheer(-1, -1, -1, -1, Mood.CELEBRATE); break;
        }
        // o destino dele e onde os companheiros param em volta
        final float spotX = kind == 3 ? .900f : kind == 4 ? .935f : kind == 5 ? .960f : .945f, spotY = kind == 3 ? flagY - inward * .025f : kind == 5 ? .5f - inward * .27f : flagY;
        final float[][] mates;
        if (kind == 2) { // enfileirados ao longo da linha de fundo, todos no mesmo passo
            mates = new float[4][];
            for (int man = 0; man < mates.length; man++) mates[man] = new float[] {spotX, spotY + inward * .062f * (man + 1)};
        } else if (kind == 1) { // o avião e a esquadrilha atrás dele
            mates = new float[4][];
            for (int man = 0; man < mates.length; man++) mates[man] = new float[] {spotX - .026f * (man + 1), spotY + inward * .045f * (man + 1)};
        } else if (kind == 4 || kind == 6) mates = new float[][] {{spotX - .040f, spotY + inward * .05f}, {spotX - .030f, spotY + inward * .12f}, {spotX - .055f, spotY + inward * .10f}, {spotX - .070f, spotY + inward * .02f}};
        else mates = new float[][] {{spotX - .030f, spotY}, {spotX - .015f, spotY + inward * .080f}, {spotX + .010f, spotY + inward * .095f},
            {spotX - .045f, spotY + inward * .055f}, {spotX - .060f, spotY + inward * .130f}, {spotX - .025f, spotY + inward * .165f}};
        final boolean[] near = new boolean[PLAYERS];
        play.then(1.15f, () -> {
            field.hitNet();
            play.run(home, scorer, spotX, spotY, kind == 3 ? 1.12f : 1.05f);
            boolean[] busy = used(scorer);
            play.fill(home, mates, busy, kind == 3 ? 1.9f : 1.15f);
            System.arraycopy(busy, 0, near, 0, PLAYERS);
            for (int slot = 1; slot < PLAYERS; slot++) {
                Vector2 rival = field.team(!home)[slot];
                play.run(!home, slot, (home ? rival.x : 1f - rival.x) - .05f, rival.y, 1.8f);
            }
        }, null);
        if (kind == 1) { // segue em curva pela lateral, com a fila acompanhando
            play.then(1.9f, () -> {
                if (onBanner != null) onBanner.run();
                play.run(home, scorer, .800f, spotY, 1.85f);
                for (int slot = 1; slot < PLAYERS; slot++) if (near[slot] && slot != scorer) {
                    Vector2 mate = field.team(home)[slot];
                    play.run(home, slot, .800f + (spotX - (home ? mate.x : 1f - mate.x)), spotY + inward * .02f * (slot % 3), 1.85f);
                }
            }, null);
        }
        // A comemoração continua atrás do banner até a partida ser retomada.
        return play.then(30f, kind == 1 ? null : onBanner, progress -> {
            if (kind != 0 && kind != 4) return;
            for (int slot = 1; slot < PLAYERS; slot++) {
                if (near[slot] && (kind == 0 || slot != scorer)) field.lift(home, slot, Math.abs(MathUtils.sin(play.clock * 6f + slot)) * .7f);
            }
        });
    }
}
