package io.github.some_example_name.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import java.util.List;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ObjectMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public class StyleFactory {

    private static final java.util.Map<String, Drawable> DRAWABLE_CACHE = new java.util.HashMap<>();

    /** Compartilha a textura, mas devolve metadados independentes para cada componente. */
    private static Drawable cachedDrawable(String key, java.util.function.Supplier<Drawable> factory) {
        Drawable drawable = DRAWABLE_CACHE.get(key);
        if (drawable == null) {
            drawable = factory.get();
            // O PNG é uma amostra esticável, não o tamanho mínimo do widget.
            // Usar seus 800/220 pixels como mínimo deslocava colunas inteiras.
            if (drawable instanceof NinePatchDrawable) {
                NinePatchDrawable patch = (NinePatchDrawable) drawable;
                patch.setMinWidth(patch.getLeftWidth() + patch.getRightWidth());
                patch.setMinHeight(patch.getTopHeight() + patch.getBottomHeight());
            }
            DRAWABLE_CACHE.put(key, drawable);
        }
        if (drawable instanceof NinePatchDrawable) return new NinePatchDrawable((NinePatchDrawable) drawable);
        return new TextureRegionDrawable((TextureRegionDrawable) drawable);
    }

    public static int getGeneratedTextureCount() { return GENERATED_TEXTURES.size(); }

    public static Drawable createSolid(Color color) {
        return cachedDrawable("solid:" + Color.rgba8888(color), () -> generateSolid(color));
    }

    public static Drawable createButton(Color base, Color border) {
        return cachedDrawable("button:" + Color.rgba8888(base) + ":" + Color.rgba8888(border),
            () -> generateButton(base, border));
    }

    public static Drawable createRoundedPanel(Color base, Color border) {
        return cachedDrawable("panel:" + Color.rgba8888(base) + ":" + Color.rgba8888(border),
            () -> generateRoundedPanel(base, border));
    }

    public static Drawable createBadge(Color color) {
        return cachedDrawable("badge:" + Color.rgba8888(color), () -> generateBadge(color));
    }

    /** Fundo único das telas: verde escuro com luz suave no alto. */
    public static Drawable createBackdrop() {
        return cachedDrawable("backdrop", StyleFactory::generateBackdrop);
    }

    /** Superfície com filete dourado à esquerda: cabeçalhos e item ativo do menu. */
    public static Drawable createAccent(Color fill) {
        return cachedDrawable("accent:" + Color.rgba8888(fill), () -> generateAccent(fill));
    }

    /** Fundo do menu lateral, separado da página só por uma linha. */
    public static Drawable createSidebar() {
        return cachedDrawable("sidebar", StyleFactory::generateSidebar);
    }

    /** Moldura única dos diálogos. */
    public static Drawable createDialogBoard() {
        return cachedDrawable("dialog", () -> generateRounded(SURFACE_DEEP, GOLD, 12, 2f, .03f));
    }

    /** Mancha de luz redonda, branca, para receber a cor de quem desenha. */
    public static Drawable createGlow() {
        return cachedDrawable("glow", () -> generateLight(128, 128, (x, y) -> {
            float dx = x * 2f - 1f, dy = y * 2f - 1f;
            float light = Math.max(0f, 1f - (float) Math.sqrt(dx * dx + dy * dy));
            return light * light;
        }));
    }

    /** Facho de refletor: nasce estreito no alto e se abre até sumir embaixo. */
    public static Drawable createBeam() {
        return cachedDrawable("beam", () -> generateLight(128, 256, (x, y) -> {
            float half = .05f + .43f * y, side = Math.abs(x - .5f) / half;
            if (side >= 1f) return 0f;
            float soft = 1f - side * side;
            return soft * soft * (1f - y) * (1f - y * .35f);
        }));
    }

    /** Cortina de veludo com pregas verticais. */
    public static Drawable createCurtain() {
        return cachedDrawable("curtain", StyleFactory::generateCurtain);
    }

    private interface Light { float at(float x, float y); }

    private static Drawable generateLight(int width, int height, Light light) {
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            pixmap.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, light.at((x + .5f) / width, (y + .5f) / height)));
        }
        return keep(pixmap);
    }

    private static Drawable generateCurtain() {
        int width = 256, height = 128;
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            double wave = x / (double) width * Math.PI * 2d;
            float fold = (float) (.5d + .34d * Math.sin(wave * 5d) + .16d * Math.sin(wave * 11d + 1.3d));
            float shade = (.22f + .78f * fold) * (.55f + .45f * (1f - y / (float) height));
            pixmap.drawPixel(x, y, Color.rgba8888(WINE_RED.r * shade, WINE_RED.g * shade, WINE_RED.b * shade, 1f));
        }
        return keep(pixmap);
    }

    private static Drawable keep(Pixmap pixmap) {
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        GENERATED_TEXTURES.add(texture);
        return new TextureRegionDrawable(texture);
    }

    public static boolean isDialogBoard(Drawable drawable) {
        Drawable board = DRAWABLE_CACHE.get("dialog");
        return board != null && drawable instanceof NinePatchDrawable
            && ((NinePatchDrawable) drawable).getPatch().getTexture() == ((NinePatchDrawable) board).getPatch().getTexture();
    }

    private static final List<Texture> GENERATED_TEXTURES =
        new ArrayList<>();

    /*
     * Guarda cada Skin que já recebeu a correção global.
     * Isso evita reprocessar os estilos toda vez que uma tela
     * chama algum helper do ScreenUI.
     */
    private static final Set<Skin> THEMED_SKINS =
        Collections.newSetFromMap(
            new IdentityHashMap<Skin, Boolean>()
        );

    // =========================================================
    // PALETA PRINCIPAL
    // =========================================================

    // Superfícies, da mais funda para a mais alta. Telas não devem criar
    // outros tons: escolha o nível que corresponde ao papel do elemento.
    public static final Color BACKDROP_EDGE = Color.valueOf("060D09");
    public static final Color BACKDROP_LIGHT = Color.valueOf("14291E");
    public static final Color SURFACE_DEEP = Color.valueOf("0B1510");
    public static final Color SURFACE = Color.valueOf("111C16");
    public static final Color SURFACE_RAISED = Color.valueOf("18251E");
    public static final Color SURFACE_ACTIVE = Color.valueOf("24382D");

    /** Preenchimento de linhas e cartões selecionados. */
    public static final Color SELECTED = Color.valueOf("352B10");
    /** Preenchimento das ações principais e das abas ativas. */
    public static final Color ACTION = Color.valueOf("6E5816");
    /** Fundo de alertas graves. */
    public static final Color DANGER_SURFACE = Color.valueOf("3A1A17");

    public static final Color BORDER_SUBTLE = Color.valueOf("2C3A32");
    public static final Color TRACK = Color.valueOf("37453D");
    public static final Color BORDER_STRONG = Color.valueOf("56655B");
    /** Informação neutra: picks, dados do adversário e avisos sem risco. */
    public static final Color INFO = Color.valueOf("9DC8F0");

    public static final Color PRUSSIAN_GREEN =
        Color.valueOf("0F281B");

    public static final Color MUSGO_DEEP =
        Color.valueOf("091A11");

    public static final Color MUSGO_LIGHT =
        Color.valueOf("1E3F20");

    public static final Color GOLD =
        Color.valueOf("D4AF37");

    public static final Color DARK_GOLD =
        Color.valueOf("997A15");

    public static final Color PLAYOFF_GOLD =
        Color.valueOf("FFD700");

    public static final Color SOFT_YELLOW =
        Color.valueOf("F7E5A9");

    public static final Color YELLOW_TITLE =
        Color.valueOf("FFE8A3");

    public static final Color WINE_RED =
        Color.valueOf("7A121C");

    public static final Color METAL_DARK =
        Color.valueOf("1C2127");

    public static final Color CARD_BG =
        Color.valueOf("12161B");

    public static final Color CREME_AGED =
        Color.valueOf("F4F0EA");

    public static final Color STADIUM_GREEN =
        Color.valueOf("163E2B");

    // =========================================================
    // CORES DE TEXTO GLOBAIS
    // =========================================================

    /*
     * A regra é simples:
     * nenhuma interface escura deve depender de Color.BLACK
     * herdado do Skin.
     */
    public static final Color TEXT_PRIMARY =
        Color.valueOf("FFFDF7");

    public static final Color TEXT_SECONDARY =
        Color.valueOf("E7EBE6");

    public static final Color TEXT_MUTED =
        Color.valueOf("BBC5BD");

    public static final Color TEXT_DISABLED =
        Color.valueOf("8B958D");

    public static final Color TEXT_ON_GOLD =
        Color.valueOf("102018");

    public static final Color BORDER_SOFT =
        Color.valueOf("36453C");

    public static final Color PANEL_HOVER =
        Color.valueOf("24362B");

    // =========================================================
    // STATUS
    // =========================================================

    public static final Color SUCCESS =
        Color.valueOf("65D38A");

    public static final Color WARNING =
        Color.valueOf("F0B44D");

    public static final Color DANGER =
        Color.valueOf("FF6B6B");

    // =========================================================
    // POSIÇÕES
    // =========================================================

    public static final Color POS_GK =
        Color.valueOf("2980B9");

    public static final Color POS_DEF =
        Color.valueOf("27AE60");

    public static final Color POS_MID =
        Color.valueOf("F39C12");

    public static final Color POS_ATT =
        Color.valueOf("E74C3C");

    // =========================================================
    // CORREÇÃO GLOBAL DE CONTRASTE
    // =========================================================

    /**
     * Corrige as cores de fonte compartilhadas pelo Skin.
     *
     * Como o Skin é compartilhado por todas as telas, basta um
     * ScreenUI usar o Skin uma vez para a correção atingir
     * Labels, TextButtons, ImageTextButtons, SelectBoxes,
     * Lists, CheckBoxes, TextFields e títulos de Window/Dialog.
     *
     * Isso elimina o caso clássico de fonte preta herdada em
     * painel preto/musgo.
     */
    public static void applyGlobalTextContrast(
        Skin skin
    ) {

        if (
            skin == null ||
            THEMED_SKINS.contains(
                skin
            )
        ) {
            return;
        }

        THEMED_SKINS.add(
            skin
        );

        applyLabelStyles(
            skin
        );

        applyTextButtonStyles(
            skin
        );

        applyImageTextButtonStyles(
            skin
        );

        applyCheckBoxStyles(
            skin
        );

        applySelectBoxStyles(
            skin
        );

        applyListStyles(
            skin
        );

        applyTextFieldStyles(
            skin
        );

        applyWindowStyles(
            skin
        );
    }

    private static void applyLabelStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, Label.LabelStyle> styles =
                skin.getAll(
                    Label.LabelStyle.class
                );

            for (
                ObjectMap.Entry<String, Label.LabelStyle> entry :
                styles.entries()
            ) {

                if (
                    entry.value == null
                ) {
                    continue;
                }

                String name =
                    entry.key != null
                        ? entry.key.toLowerCase()
                        : "";

                if (
                    name.contains(
                        "title"
                    )
                ) {

                    entry.value.fontColor =
                        new Color(
                            YELLOW_TITLE
                        );

                } else if (
                    name.contains(
                        "disabled"
                    )
                ) {

                    entry.value.fontColor =
                        new Color(
                            TEXT_DISABLED
                        );

                } else {

                    entry.value.fontColor =
                        new Color(
                            TEXT_PRIMARY
                        );
                }
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void applyTextButtonStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, TextButton.TextButtonStyle> styles =
                skin.getAll(
                    TextButton.TextButtonStyle.class
                );

            for (
                ObjectMap.Entry<String, TextButton.TextButtonStyle> entry :
                styles.entries()
            ) {

                fixTextButtonStyle(
                    entry.value
                );
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void applyImageTextButtonStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, ImageTextButton.ImageTextButtonStyle> styles =
                skin.getAll(
                    ImageTextButton.ImageTextButtonStyle.class
                );

            for (
                ObjectMap.Entry<String, ImageTextButton.ImageTextButtonStyle> entry :
                styles.entries()
            ) {

                fixTextButtonStyle(
                    entry.value
                );
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void applyCheckBoxStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, CheckBox.CheckBoxStyle> styles =
                skin.getAll(
                    CheckBox.CheckBoxStyle.class
                );

            for (
                ObjectMap.Entry<String, CheckBox.CheckBoxStyle> entry :
                styles.entries()
            ) {

                fixTextButtonStyle(
                    entry.value
                );
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void fixTextButtonStyle(
        TextButton.TextButtonStyle style
    ) {

        if (
            style == null
        ) {
            return;
        }

        style.fontColor =
            new Color(
                TEXT_PRIMARY
            );

        style.overFontColor =
            new Color(
                YELLOW_TITLE
            );

        style.downFontColor =
            new Color(
                SOFT_YELLOW
            );

        style.checkedFontColor =
            new Color(TEXT_PRIMARY);

        style.checkedOverFontColor =
            new Color(
                YELLOW_TITLE
            );

        style.disabledFontColor =
            new Color(
                TEXT_DISABLED
            );

        style.focusedFontColor =
            new Color(
                TEXT_PRIMARY
            );
    }

    private static void applySelectBoxStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, SelectBox.SelectBoxStyle> styles =
                skin.getAll(
                    SelectBox.SelectBoxStyle.class
                );

            for (
                ObjectMap.Entry<String, SelectBox.SelectBoxStyle> entry :
                styles.entries()
            ) {

                SelectBox.SelectBoxStyle style =
                    entry.value;

                if (
                    style == null
                ) {
                    continue;
                }

                style.fontColor =
                    new Color(
                        TEXT_PRIMARY
                    );

                style.disabledFontColor =
                    new Color(
                        TEXT_DISABLED
                    );

                if (
                    style.listStyle != null
                ) {

                    style.listStyle.fontColorUnselected =
                        new Color(
                            TEXT_PRIMARY
                        );

                    style.listStyle.fontColorSelected =
                        new Color(
                            SOFT_YELLOW
                        );

                    /*
                     * A seleção recebe fundo escuro dourado,
                     * nunca preto puro.
                     */
                    style.listStyle.selection =
                        createRoundedPanel(
                            Color.valueOf(
                                "352B10"
                            ),
                            DARK_GOLD
                        );
                }
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void applyListStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle> styles =
                skin.getAll(
                    com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle.class
                );

            for (
                ObjectMap.Entry<String, com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle> entry :
                styles.entries()
            ) {

                com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle style =
                    entry.value;

                if (
                    style == null
                ) {
                    continue;
                }

                style.fontColorUnselected =
                    new Color(
                        TEXT_PRIMARY
                    );

                style.fontColorSelected =
                    new Color(
                        SOFT_YELLOW
                    );

                style.selection =
                    createRoundedPanel(
                        Color.valueOf(
                            "352B10"
                        ),
                        DARK_GOLD
                    );
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void applyTextFieldStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, TextField.TextFieldStyle> styles =
                skin.getAll(
                    TextField.TextFieldStyle.class
                );

            for (
                ObjectMap.Entry<String, TextField.TextFieldStyle> entry :
                styles.entries()
            ) {

                TextField.TextFieldStyle style =
                    entry.value;

                if (
                    style == null
                ) {
                    continue;
                }

                style.fontColor =
                    new Color(
                        TEXT_PRIMARY
                    );

                style.disabledFontColor =
                    new Color(
                        TEXT_DISABLED
                    );

                style.messageFontColor =
                    new Color(
                        TEXT_MUTED
                    );
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    private static void applyWindowStyles(
        Skin skin
    ) {

        try {

            ObjectMap<String, Window.WindowStyle> styles =
                skin.getAll(
                    Window.WindowStyle.class
                );

            for (
                ObjectMap.Entry<String, Window.WindowStyle> entry :
                styles.entries()
            ) {

                Window.WindowStyle style =
                    entry.value;

                if (
                    style == null
                ) {
                    continue;
                }

                style.titleFontColor =
                    new Color(
                        YELLOW_TITLE
                    );
            }

        } catch (
            Exception ignored
        ) {
        }
    }

    // =========================================================
    // CONTRASTE DINÂMICO
    // =========================================================

    /**
     * Retorna uma cor de texto legível sobre a cor recebida.
     * Útil para badges, chips e indicadores coloridos.
     */
    public static Color getReadableTextColor(
        Color background
    ) {

        if (
            background == null
        ) {

            return new Color(
                TEXT_PRIMARY
            );
        }

        float luminance =
            background.r * 0.299f +
            background.g * 0.587f +
            background.b * 0.114f;

        /*
         * Fundos claros recebem tinta escura.
         * Fundos escuros recebem creme.
         */
        if (
            luminance >= 0.58f
        ) {

            return new Color(
                TEXT_ON_GOLD
            );
        }

        return new Color(
            TEXT_PRIMARY
        );
    }

    // =========================================================
    // DRAWABLES
    // =========================================================

    private static Drawable generateSolid(
        Color color
    ) {

        Pixmap pixmap =
            new Pixmap(
                1,
                1,
                Pixmap.Format.RGBA8888
            );

        pixmap.setColor(
            color
        );

        pixmap.fill();

        Texture texture =
            new Texture(
                pixmap
            );

        pixmap.dispose();

        GENERATED_TEXTURES.add(
            texture
        );

        return new TextureRegionDrawable(
            texture
        );
    }

    private static Drawable generateButton(Color baseColor, Color borderColor) {
        NinePatchDrawable drawable = (NinePatchDrawable) generateRounded(baseColor, borderColor, 8, 1.35f, .075f);
        drawable.setLeftWidth(10f);
        drawable.setRightWidth(10f);
        drawable.setTopHeight(4f);
        drawable.setBottomHeight(4f);
        return drawable;
    }

    /** Retângulo arredondado esticável, com cantos suavizados. */
    private static Drawable generateRounded(Color background, Color border, int radius, float thickness, float depth) {
        int size = radius * 2 + 8;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        Color pixel = new Color(), fill = new Color();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = Math.max(0f, Math.max(radius - x - .5f, x + .5f - (size - radius)));
                float dy = Math.max(0f, Math.max(radius - y - .5f, y + .5f - (size - radius)));
                float edge = dx > 0f && dy > 0f
                    ? radius - (float) Math.sqrt(dx * dx + dy * dy)
                    : Math.min(Math.min(x, size - 1 - x), Math.min(y, size - 1 - y)) + .5f;
                // Luz de cima para baixo; o miolo esticado do nine-patch faz o degradê.
                float light = .5f - y / (float) (size - 1);
                fill.set(background).add(light * depth, light * depth, light * depth, 0f);
                float inside = Math.max(0f, Math.min(1f, edge - thickness + .5f));
                pixel.set(border).lerp(fill, inside);
                pixel.a *= Math.max(0f, Math.min(1f, edge + .5f));
                pixmap.drawPixel(x, y, Color.rgba8888(pixel));
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        GENERATED_TEXTURES.add(texture);
        return new NinePatchDrawable(new NinePatch(texture, radius, radius, radius, radius));
    }

    private static Drawable generateRoundedPanel(Color background, Color border) {
        return generateRounded(background, border, 10, 1.35f, .032f);
    }

    private static Drawable generateAccent(Color fill) {
        int width = 24, height = 24, radius = 6;
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        Color pixel = new Color();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float dx = Math.max(0f, Math.max(radius - x - .5f, x + .5f - (width - radius)));
                float dy = Math.max(0f, Math.max(radius - y - .5f, y + .5f - (height - radius)));
                float light = (.5f - y / (float) (height - 1)) * .035f;
                if (x < 5) pixel.set(GOLD);
                else pixel.set(fill).add(light, light, light, 0f);
                pixel.a *= Math.max(0f, Math.min(1f, radius - (float) Math.sqrt(dx * dx + dy * dy) + .5f));
                pixmap.drawPixel(x, y, Color.rgba8888(pixel));
            }
        }
        return ninePatch(pixmap, 8, 8, 8, 8);
    }

    private static Drawable generateSidebar() {
        Pixmap pixmap = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(SURFACE_DEEP);
        pixmap.fill();
        pixmap.setColor(BORDER_SOFT);
        pixmap.drawLine(7, 0, 7, 7);
        return ninePatch(pixmap, 2, 2, 2, 2);
    }

    private static Drawable ninePatch(Pixmap pixmap, int left, int right, int top, int bottom) {
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        GENERATED_TEXTURES.add(texture);
        return new NinePatchDrawable(new NinePatch(texture, left, right, top, bottom));
    }

    private static Drawable generateBadge(Color color) {
        return generateRounded(color, color, 6, 0f, 0f);
    }

    // =========================================================
    // POSITION COLORS
    // =========================================================

    public static Color getPositionColor(
        String position
    ) {

        if (
            position == null
        ) {

            return Color.valueOf(
                "59615C"
            );
        }

        String pos =
            position
                .toUpperCase();

        if (
            pos.equals(
                "GK"
            )
        ) {

            return POS_GK;
        }

        if (
            pos.matches(
                "CB|RB|LB|RWB|LWB|SW"
            )
        ) {

            return POS_DEF;
        }

        if (
            pos.matches(
                "CDM|CM|CAM|RM|LM|RAM|LAM|AM"
            )
        ) {

            return POS_MID;
        }

        if (
            pos.matches(
                "RW|LW|CF|ST|SS|RF|LF"
            )
        ) {

            return POS_ATT;
        }

        return Color.valueOf(
            "59615C"
        );
    }

    // =========================================================
    // LEGACY DRAWABLES
    // =========================================================

    private static Drawable generateBackdrop() {
        int size = 256;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        Color pixel = new Color();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x - size / 2f) / (size * .75f), dy = y / (float) size;
                float light = Math.max(0f, 1f - (float) Math.sqrt(dx * dx + dy * dy));
                pixel.set(BACKDROP_EDGE).lerp(BACKDROP_LIGHT, light);
                // Um ruído mínimo evita faixas visíveis no degradê escuro.
                float noise = ((x * 31 + y * 17 + (x ^ y) * 7) % 5 - 2) / 900f;
                pixmap.drawPixel(x, y, Color.rgba8888(pixel.r + noise, pixel.g + noise, pixel.b + noise, 1f));
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        GENERATED_TEXTURES.add(texture);
        return new TextureRegionDrawable(texture);
    }

    // =========================================================
    // CLEANUP
    // =========================================================

    public static void disposeGenerated() {

        for (
            Texture texture :
            GENERATED_TEXTURES
        ) {

            if (
                texture != null
            ) {

                texture.dispose();
            }
        }

        GENERATED_TEXTURES.clear();
        DRAWABLE_CACHE.clear();

        THEMED_SKINS.clear();
    }
}
