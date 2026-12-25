package io.github.some_example_name.utils;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import io.github.some_example_name.Main;

/**
 * Movimento da interface. Nenhuma animação muda posição ou tamanho de layout,
 * bloqueia cliques ou decide algo: ela só revela o que já está calculado. Com
 * as animações reduzidas, tudo aparece direto no estado final.
 */
public final class Motion {
    /** Só o conteúdo que nasce com a tela entra em cascata; filtros e abas não piscam. */
    private static final float OPENING_WINDOW = 0.30f;
    private static final float ROW_STEP = 0.018f;
    private static final float ROW_DELAY_LIMIT = 0.36f;

    private static Boolean enabled;
    private static float screenAge = Float.MAX_VALUE;
    private static int openingSlot;

    private Motion() { }

    public static boolean isEnabled() {
        if (enabled == null) enabled = GameSettings.areAnimationsEnabled();
        return enabled;
    }

    /** Vale para a execução atual; quem grava a preferência é GameSettings. */
    public static void setEnabled(boolean value) { enabled = value; }

    /** Chamado por Main a cada troca de tela. */
    public static void screenOpened() {
        screenAge = 0f;
        openingSlot = 0;
    }

    /** Chamado por Main depois de desenhar o quadro. */
    public static void tick(float delta) {
        if (screenAge < OPENING_WINDOW) screenAge += delta;
    }

    public static void play(Main game, GameAudio.Cue cue) {
        if (game != null && game.getAudio() != null) game.getAudio().play(cue, 1f);
    }

    /** Surge depois do atraso, preservando a transparência que o ator já tinha. */
    public static void reveal(Actor actor, float delay) {
        if (actor == null || !isEnabled()) return;
        float alpha = actor.getColor().a;
        actor.getColor().a = 0f;
        actor.addAction(Actions.sequence(Actions.delay(delay), Actions.alpha(alpha, 0.24f, Interpolation.fade)));
    }

    /** Linhas e indicadores entram em sequência quando a tela abre. */
    public static <T extends Actor> T cascade(T actor) {
        if (isEnabled()) actor.addAction(new CascadeAction());
        return actor;
    }

    /** Conta até o valor final. O texto termina exatamente em prefix + target + suffix. */
    public static void countUp(final Label label, final String prefix, final int total, final String suffix,
                               float delay) {
        label.setText(prefix + total + suffix);
        if (!isEnabled() || total <= 0) return;
        label.setText(prefix + 0 + suffix);
        com.badlogic.gdx.scenes.scene2d.actions.TemporalAction count =
            new com.badlogic.gdx.scenes.scene2d.actions.TemporalAction(0.75f, Interpolation.pow3Out) {
                @Override protected void update(float percent) {
                    label.setText(prefix + Math.round(total * percent) + suffix);
                }
            };
        label.addAction(Actions.sequence(Actions.delay(delay), count));
    }

    /**
     * Bate como um carimbo: vem grande, encosta e fica. O grupo precisa de
     * setTransform(true) para a escala valer.
     */
    public static void stamp(final Actor actor, float delay, Runnable onImpact) {
        if (!isEnabled()) {
            if (onImpact != null) onImpact.run();
            return;
        }
        actor.getColor().a = 0f;
        actor.setScale(2.3f);
        actor.addAction(Actions.sequence(
            Actions.delay(delay),
            Actions.parallel(Actions.fadeIn(0.12f), Actions.scaleTo(1f, 1f, 0.17f, Interpolation.pow3In)),
            Actions.run(onImpact != null ? onImpact : () -> { }),
            Actions.scaleTo(1.07f, 1.07f, 0.05f),
            Actions.scaleTo(1f, 1f, 0.10f, Interpolation.sineOut)));
    }

    /** Chama atenção sem parar, com pouca amplitude. */
    public static void pulse(Actor actor) {
        if (!isEnabled()) return;
        actor.addAction(Actions.forever(Actions.sequence(
            Actions.alpha(0.45f, 0.65f, Interpolation.sine), Actions.alpha(1f, 0.65f, Interpolation.sine))));
    }

    /** Leva todas as animações finitas do grupo ao fim, para quem não quer esperar. */
    public static void finish(Actor actor) {
        for (int step = 0; step < 30; step++) actor.act(0.2f);
    }

    /**
     * A decisão fica para o primeiro act: telas são montadas no construtor,
     * antes de serem abertas, e só ali se sabe se a linha nasceu com a tela.
     */
    private static final class CascadeAction extends Action {
        private boolean started;
        private float elapsed;
        private float delay;
        private float alpha;

        @Override public boolean act(float delta) {
            if (!started) {
                started = true;
                if (screenAge >= OPENING_WINDOW) return true;
                // Outra entrada já cuida deste ator: guardar a transparência dela o deixaria invisível.
                if (actor.getActions().size > 1) return true;
                delay = Math.min(ROW_DELAY_LIMIT, openingSlot++ * ROW_STEP);
                alpha = actor.getColor().a;
                actor.getColor().a = 0f;
                return false;
            }
            elapsed += delta;
            float percent = Math.max(0f, Math.min(1f, (elapsed - delay) / 0.20f));
            actor.getColor().a = alpha * Interpolation.fade.apply(percent);
            return percent >= 1f;
        }
    }
}
