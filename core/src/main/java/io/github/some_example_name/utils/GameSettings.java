package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;

/** Preferências visuais e de áudio persistidas entre execuções do jogo. */
public final class GameSettings {
    public static final int[][] RESOLUTIONS = {
        {1280, 720},
        {1366, 768},
        {1600, 900},
        {1920, 1080},
        {2560, 1440}
    };
    public static final int[] FPS_LIMITS = {60, 120, 144, 240};

    private static final String PREFERENCES = "worldfd69-settings";
    private static final String INITIALIZED = "initialized";
    private static final String FULLSCREEN = "fullscreen";
    private static final String VSYNC = "vsync";
    private static final String WINDOW_WIDTH = "window-width";
    private static final String WINDOW_HEIGHT = "window-height";
    private static final String FPS_LIMIT = "fps-limit";
    private static final String MASTER_VOLUME = "master-volume";
    private static final String MUSIC_VOLUME = "music-volume";
    private static final String ANIMATIONS = "animations";
    private static final String MATCH_SCENES = "match-scenes";
    private static final String PITCH_ATHLETES = "pitch-athletes";
    private static final String NAVIGATION_OPEN = "navigation-open";

    private static final int NO_PREVIEW = -1;
    private static int previewVolume = NO_PREVIEW;
    private static int previewMusic = NO_PREVIEW;

    private GameSettings() { }

    /** O menu lateral abre como foi deixado na última vez. */
    public static boolean isNavigationOpen() {
        return preferences().getBoolean(NAVIGATION_OPEN, true);
    }

    public static void setNavigationOpen(boolean open) {
        Preferences preferences = preferences();
        preferences.putBoolean(NAVIGATION_OPEN, open);
        preferences.flush();
    }

    /** Faz o jogo soar com volumes ainda não gravados, até {@link #clearVolumePreview()}. */
    public static void previewVolume(int volumePercent, int musicVolumePercent) {
        previewVolume = clamp(volumePercent, 0, 100);
        previewMusic = clamp(musicVolumePercent, 0, 100);
    }

    public static void clearVolumePreview() {
        previewVolume = NO_PREVIEW;
        previewMusic = NO_PREVIEW;
    }

    /** Aplica as opções gravadas sem alterar a configuração inicial na primeira execução. */
    public static void applySaved() {
        Preferences preferences = preferences();
        if (!preferences.getBoolean(INITIALIZED, false)) return;
        apply(
            preferences.getBoolean(FULLSCREEN, false),
            preferences.getBoolean(VSYNC, true),
            preferences.getInteger(WINDOW_WIDTH, 1280),
            preferences.getInteger(WINDOW_HEIGHT, 720),
            preferences.getInteger(FPS_LIMIT, 120)
        );
    }

    public static boolean saveAndApply(
        boolean fullscreen,
        boolean vsync,
        int windowWidth,
        int windowHeight,
        int fpsLimit,
        int volumePercent,
        int musicVolumePercent
    ) {
        if (!apply(fullscreen, vsync, windowWidth, windowHeight, fpsLimit)) return false;
        Preferences preferences = preferences();
        preferences.putBoolean(INITIALIZED, true);
        preferences.putBoolean(FULLSCREEN, fullscreen);
        preferences.putBoolean(VSYNC, vsync);
        preferences.putInteger(WINDOW_WIDTH, Math.max(960, windowWidth));
        preferences.putInteger(WINDOW_HEIGHT, Math.max(540, windowHeight));
        preferences.putInteger(FPS_LIMIT, closest(FPS_LIMITS, fpsLimit));
        preferences.putInteger(MASTER_VOLUME, clamp(volumePercent, 0, 100));
        preferences.putInteger(MUSIC_VOLUME, clamp(musicVolumePercent, 0, 100));
        preferences.flush();
        return true;
    }

    private static boolean apply(
        boolean fullscreen,
        boolean vsync,
        int windowWidth,
        int windowHeight,
        int fpsLimit
    ) {
        try {
            Gdx.graphics.setVSync(vsync);
            Gdx.graphics.setForegroundFPS(closest(FPS_LIMITS, fpsLimit));
            if (fullscreen) {
                if (!Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode())) return false;
            } else {
                Graphics.DisplayMode display = Gdx.graphics.getDisplayMode();
                int width = Math.min(Math.max(960, windowWidth), display.width);
                int height = Math.min(Math.max(540, windowHeight), display.height);
                if (!Gdx.graphics.setWindowedMode(width, height)) return false;
            }
            return true;
        } catch (RuntimeException error) {
            Gdx.app.error("WFL-SETTINGS", "Não foi possível aplicar as configurações de vídeo.", error);
            return false;
        }
    }

    /** Desligado, o jogo mostra tudo já no estado final, sem movimento. */
    public static boolean areAnimationsEnabled() {
        return preferences().getBoolean(ANIMATIONS, true);
    }

    public static void setAnimationsEnabled(boolean enabled) {
        Preferences preferences = preferences();
        preferences.putBoolean(ANIMATIONS, enabled);
        preferences.flush();
        Motion.setEnabled(enabled);
    }

    /** Cenas 3D dentro do campo em gols, bolas paradas, intervalo e apito final. */
    public static boolean areMatchScenesEnabled() {
        return preferences().getBoolean(MATCH_SCENES, true);
    }

    public static void setMatchScenesEnabled(boolean enabled) {
        Preferences preferences = preferences();
        preferences.putBoolean(MATCH_SCENES, enabled);
        preferences.flush();
    }

    /** Campo tático com os atletas de corpo inteiro; desligado, só as fichas numeradas. */
    public static boolean arePitchAthletesEnabled() {
        return preferences().getBoolean(PITCH_ATHLETES, true);
    }

    public static void setPitchAthletesEnabled(boolean enabled) {
        Preferences preferences = preferences();
        preferences.putBoolean(PITCH_ATHLETES, enabled);
        preferences.flush();
    }

    public static boolean isFullscreen() {
        return preferences().getBoolean(FULLSCREEN, Gdx.graphics.isFullscreen());
    }

    public static boolean isVsyncEnabled() {
        return preferences().getBoolean(VSYNC, true);
    }

    public static int getWindowWidth() {
        return preferences().getInteger(WINDOW_WIDTH, closestResolution()[0]);
    }

    public static int getWindowHeight() {
        return preferences().getInteger(WINDOW_HEIGHT, closestResolution()[1]);
    }

    public static int getFpsLimit() {
        return preferences().getInteger(FPS_LIMIT, 120);
    }

    public static int getVolumePercent() {
        return preferences().getInteger(MASTER_VOLUME, 100);
    }

    public static float getMasterVolume() {
        return (previewVolume == NO_PREVIEW ? getVolumePercent() : previewVolume) / 100f;
    }

    /** Relativo ao volume geral. */
    public static int getMusicVolumePercent() {
        return preferences().getInteger(MUSIC_VOLUME, 50);
    }

    public static float getMusicVolume() {
        return (previewMusic == NO_PREVIEW ? getMusicVolumePercent() : previewMusic) / 100f;
    }

    private static int[] closestResolution() {
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        int[] best = RESOLUTIONS[0];
        long bestDistance = Long.MAX_VALUE;
        for (int[] resolution : RESOLUTIONS) {
            long dx = resolution[0] - width;
            long dy = resolution[1] - height;
            long distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                best = resolution;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static int closest(int[] values, int requested) {
        int best = values[0];
        int distance = Math.abs(best - requested);
        for (int value : values) {
            int candidateDistance = Math.abs(value - requested);
            if (candidateDistance < distance) {
                best = value;
                distance = candidateDistance;
            }
        }
        return best;
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static Preferences preferences() {
        return Gdx.app.getPreferences(PREFERENCES);
    }
}
