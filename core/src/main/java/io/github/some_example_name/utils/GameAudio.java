package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Sons do jogo. Existe uma única instância, em {@code Main}. Sem dispositivo de
 * áudio ou sem o arquivo, cada som apenas fica mudo: nunca interrompe o jogo.
 */
public final class GameAudio implements MatchSoundscape.Output {
    private static final String FOLDER = "audio/";
    /** Quanto o volume contínuo muda por segundo, para nunca saltar. */
    private static final float FADE_PER_SECOND = 1.1f;

    public enum Cue {
        KICKOFF("apito-inicio.ogg", .50f),
        HALFTIME("apito-intervalo.ogg", .50f),
        FULL_TIME("apito-final.ogg", .50f),
        FOUL("apito-falta.ogg", .36f),
        GOAL("gol.ogg", 1f),
        CHANCE("lance.ogg", .75f),
        GROAN("lamento.ogg", .70f),
        STAMP("carimbo.ogg", .75f),
        PAPER("jornal.ogg", .60f),
        TELEVISION("telejornal.ogg", .55f),
        TELETEXT("teletexto.ogg", .45f),
        MODEM("conexao.ogg", .40f),
        MESSAGE("mensagem.ogg", .55f),
        ACHIEVEMENT("conquista.ogg", .60f),
        NOTICE("aviso.ogg", .55f);

        private final String file;
        private final float gain;

        Cue(String file, float gain) {
            this.file = file;
            this.gain = gain;
        }

        public String path() { return FOLDER + file; }
    }

    public static final String CROWD_PATH = FOLDER + "torcida.ogg";
    public static final String MUSIC_PATH = FOLDER + "menu.ogg";

    private final Map<Cue, Sound> cues = new EnumMap<>(Cue.class);
    private final Set<Cue> missing = EnumSet.noneOf(Cue.class);
    private Sound crowd;
    private long crowdId = -1;
    private float crowdLevel;
    private float crowdTarget;
    private Music music;
    private float musicLevel;
    private float musicTarget;
    private boolean crowdFailed;
    private boolean musicFailed;
    private boolean suspended;

    @Override
    public void play(Cue cue, float volume) {
        float gain = GameSettings.getMasterVolume() * cue.gain * volume;
        if (suspended || gain <= 0f || missing.contains(cue)) return;
        try {
            Sound sound = cues.get(cue);
            if (sound == null) {
                sound = Gdx.audio.newSound(Gdx.files.internal(cue.path()));
                cues.put(cue, sound);
            }
            sound.play(Math.min(1f, gain));
        } catch (RuntimeException failure) {
            missing.add(cue);
            report(cue.path(), failure);
        }
    }

    /** Evita a leitura do disco no meio da partida. */
    public void preloadMatch() {
        for (Cue cue : Cue.values()) {
            if (cues.containsKey(cue) || missing.contains(cue)) continue;
            try {
                cues.put(cue, Gdx.audio.newSound(Gdx.files.internal(cue.path())));
            } catch (RuntimeException failure) {
                missing.add(cue);
                report(cue.path(), failure);
            }
        }
    }

    @Override
    public void crowd(float level) { crowdTarget = clamp(level); }

    public void setMenuMusic(boolean enabled) { musicTarget = enabled ? 1f : 0f; }

    public float getCrowdTarget() { return crowdTarget; }
    public boolean isMenuMusicRequested() { return musicTarget > 0f; }

    /** Aproxima os sons contínuos do volume pedido. Chamado uma vez por quadro. */
    public void update(float delta) {
        if (suspended) return;
        float step = FADE_PER_SECOND * Math.min(delta, .1f);
        crowdLevel = approach(crowdLevel, crowdTarget, step);
        musicLevel = approach(musicLevel, musicTarget, step);
        updateCrowd(crowdLevel * GameSettings.getMasterVolume());
        updateMusic(musicLevel * GameSettings.getMasterVolume() * GameSettings.getMusicVolume());
    }

    private void updateCrowd(float volume) {
        if (crowdFailed) return;
        try {
            if (volume <= 0f) {
                if (crowdId != -1) crowd.stop(crowdId);
                crowdId = -1;
                return;
            }
            if (crowd == null) crowd = Gdx.audio.newSound(Gdx.files.internal(CROWD_PATH));
            if (crowdId == -1) crowdId = crowd.loop(volume);
            else crowd.setVolume(crowdId, volume);
        } catch (RuntimeException failure) {
            crowdFailed = true;
            report(CROWD_PATH, failure);
        }
    }

    private void updateMusic(float volume) {
        if (musicFailed) return;
        try {
            if (volume <= 0f) {
                // Quem volta ao menu ouve a música do começo.
                if (music != null && music.isPlaying()) music.stop();
                return;
            }
            if (music == null) {
                music = Gdx.audio.newMusic(Gdx.files.internal(MUSIC_PATH));
                music.setLooping(true);
            }
            music.setVolume(volume);
            if (!music.isPlaying()) music.play();
        } catch (RuntimeException failure) {
            musicFailed = true;
            report(MUSIC_PATH, failure);
        }
    }

    /** Janela minimizada: nada toca até o jogo voltar. */
    public void suspend() {
        if (suspended) return;
        suspended = true;
        for (Sound sound : cues.values()) sound.pause();
        if (crowd != null) crowd.pause();
        if (music != null && music.isPlaying()) music.pause();
    }

    public void resume() {
        if (!suspended) return;
        suspended = false;
        for (Sound sound : cues.values()) sound.resume();
        if (crowd != null) crowd.resume();
    }

    public void dispose() {
        for (Sound sound : cues.values()) sound.dispose();
        cues.clear();
        if (crowd != null) crowd.dispose();
        if (music != null) music.dispose();
        crowd = null;
        music = null;
        crowdId = -1;
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
    }

    private static float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }

    private static void report(String path, RuntimeException failure) {
        if (Gdx.app != null) Gdx.app.error("WFL-AUDIO", "Som indisponível: " + path, failure);
    }
}
