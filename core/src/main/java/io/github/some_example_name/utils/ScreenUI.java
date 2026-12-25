package io.github.some_example_name.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

import java.util.ArrayList;
import java.util.List;

public final class ScreenUI {

    // Escala tipográfica. Todo texto usa um destes degraus; abaixo de
    // TEXT_CAPTION a leitura falha em 1280x720.
    public static final float TEXT_CAPTION = 0.50f;
    public static final float TEXT_BODY = 0.56f;
    public static final float TEXT_VALUE = 0.62f;
    public static final float TEXT_HEADING = 0.70f;
    public static final float TEXT_SUBTITLE = 0.80f;
    public static final float TEXT_TITLE = 0.86f;

    private static final Color HOVER_TINT = Color.valueOf("FFF4C9");

    private ScreenUI() {
    }

    /**
     * Converte ícones monocromáticos pretos em uma máscara branca. Assim a
     * tonalização do Scene2D distingue estados dourados, parciais e vazios.
     */
    public static Texture loadTintableIcon(String internalPath) {
        Pixmap source = new Pixmap(Gdx.files.internal(internalPath));
        Pixmap mask = new Pixmap(source.getWidth(), source.getHeight(), Pixmap.Format.RGBA8888);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int alpha = source.getPixel(x, y) & 0xFF;
                mask.drawPixel(x, y, 0xFFFFFF00 | alpha);
            }
        }
        Texture texture = new Texture(mask);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        source.dispose();
        mask.dispose();
        return texture;
    }

    /** Componente único de avaliação, com suporte a passos de meia estrela. */
    public static Table createStarRating(Texture texture, float rating, float size) {
        Table stars = new Table();
        float safeRating = Math.max(0f, Math.min(5f, Math.round(rating * 2f) / 2f));
        if (texture == null) return stars;
        for (int index = 0; index < 5; index++) {
            Image star = new Image(new TextureRegionDrawable(texture));
            star.setScaling(Scaling.fit);
            if (index + 1 <= safeRating) {
                star.setColor(StyleFactory.GOLD);
            } else if (index < safeRating) {
                // A estrela intermediária recebe bronze para ser inequivocamente parcial.
                star.setColor(StyleFactory.DARK_GOLD);
            } else {
                star.setColor(StyleFactory.BORDER_SOFT);
            }
            stars.add(star).size(size).padRight(Math.max(1f, size * .12f));
        }
        return stars;
    }

    /** Fallback textual compartilhado para tabelas compactas e relatórios. */
    public static String formatStars(float rating) {
        float safeRating = Math.max(0f, Math.min(5f, Math.round(rating * 2f) / 2f));
        StringBuilder output = new StringBuilder();
        int full = (int) safeRating;
        for (int index = 0; index < full; index++) output.append('★');
        if (safeRating - full >= .5f) output.append('½');
        for (int index = (int) Math.ceil(safeRating); index < 5; index++) output.append('☆');
        return output.toString();
    }

    /** Prioridades usam somente as estrelas ativas, sem completar uma escala de cinco. */
    public static String formatActiveStars(int count) {
        StringBuilder output = new StringBuilder();
        for (int index = 0; index < Math.max(0, count); index++) output.append('★');
        return output.toString();
    }

    // =========================================================
    // LAYOUT
    // =========================================================

    /** Largura do menu lateral aberto e recolhido em uma faixa de ícones. */
    public static final float NAV_WIDTH =
        290f;

    public static final float NAV_WIDTH_CLOSED =
        76f;

    private static final float PAGE_GAP =
        18f;

    /** Largura ocupada pelo menu agora, inclusive no meio da animação. */
    /** Nome da página que acompanha o menu lateral. */
    public static final String CAREER_PAGE = "career-page";

    private static float navigationWidth =
        -1f;

    public static void setNavigationWidth(float width) {
        navigationWidth = width;
    }

    /** Onde começa o conteúdo ao lado do menu lateral. */
    public static float getPageLeft() {
        if (navigationWidth < 0f) {
            navigationWidth = GameSettings.isNavigationOpen()
                ? NAV_WIDTH
                : NAV_WIDTH_CLOSED;
        }
        return navigationWidth + PAGE_GAP;
    }

    public static final float PAGE_RIGHT =
        28f;

    public static final float PAGE_TOP =
        36f;

    public static final float PAGE_BOTTOM =
        32f;

    public static final float HEADER_HEIGHT =
        72f;

    // =========================================================
    // PALETA
    // =========================================================

    public static final Color PANEL = StyleFactory.SURFACE;

    public static final Color PANEL_ALT = StyleFactory.SURFACE_RAISED;

    public static final Color PANEL_SOFT = StyleFactory.SURFACE_RAISED;

    public static final Color TABLE_HEADER = StyleFactory.SURFACE_DEEP;

    public static final Color ROW_EVEN = StyleFactory.SURFACE;

    public static final Color ROW_ODD = StyleFactory.SURFACE_RAISED;

    public static final Color MUTED_TEXT =
        StyleFactory.TEXT_MUTED;

    public static final Color SUCCESS =
        StyleFactory.SUCCESS;

    public static final Color WARNING =
        StyleFactory.WARNING;

    public static final Color DANGER =
        StyleFactory.DANGER;

    // =========================================================
    // GLOBAL THEME
    // =========================================================

    /**
     * Pode ser chamado manualmente no Main depois de carregar
     * o Skin. Os helpers abaixo também chamam automaticamente.
     */
    public static void applyGlobalTheme(
        Skin skin
    ) {

        StyleFactory.applyGlobalTextContrast(
            skin
        );
    }

    private static void prepare(
        Skin skin
    ) {

        applyGlobalTheme(
            skin
        );
    }

    // =========================================================
    // PAGE
    // =========================================================

    /**
     * Área de conteúdo de uma tela.
     *
     * @param besideNavigation true acompanha o menu lateral, ganhando a largura
     *     que ele libera ao ser recolhido; false usa a tela inteira
     */
    public static Table createPage(
        final boolean besideNavigation
    ) {

        Table page =
            new Table() {
                @Override
                public void act(float delta) {
                    super.act(delta);
                    if (besideNavigation && getPadLeft() != getPageLeft()) {
                        padLeft(getPageLeft());
                        invalidate();
                    }
                }
            };

        if (besideNavigation) page.setName(CAREER_PAGE);
        page.top();
        page.left();

        page.pad(
            PAGE_TOP,
            besideNavigation
                ? getPageLeft()
                : PAGE_RIGHT,
            PAGE_BOTTOM,
            PAGE_RIGHT
        );

        animateTabContent(page);

        return page;
    }

    /** Fade curto usado por páginas e conteúdos reconstruídos ao trocar abas. */
    public static void animateTabContent(Actor actor) {
        if (actor == null) {
            return;
        }

        actor.clearActions();
        actor.getColor().a = 0f;
        actor.addAction(
            Actions.fadeIn(
                0.20f,
                Interpolation.fade
            )
        );
    }

    // =========================================================
    // PANELS
    // =========================================================

    public static Table createPanel() {

        Table panel =
            new Table();

        panel.background(
            StyleFactory.createRoundedPanel(
                PANEL,
                StyleFactory.BORDER_SOFT
            )
        );

        panel.pad(
            14f
        );

        return panel;
    }

    public static Table createSubtlePanel() {

        Table panel =
            new Table();

        panel.background(
            StyleFactory.createRoundedPanel(
                PANEL_ALT,
                StyleFactory.TRACK
            )
        );

        panel.pad(
            12f
        );

        return panel;
    }

    public static Table createTablePanel() {

        Table panel =
            new Table();

        panel.background(
            StyleFactory.createRoundedPanel(
                StyleFactory.SURFACE_DEEP,
                StyleFactory.BORDER_SOFT
            )
        );

        panel.pad(
            10f
        );

        return panel;
    }

    // =========================================================
    // HEADER
    // =========================================================

    public static Table createHeader(Skin skin, String title, String rightText) {
        return createHeader(skin, title, rightText, null);
    }

    /**
     * Cabeçalho único das telas: escudo opcional, título, informação à direita
     * e controles no fim. Use sempre com a altura HEADER_HEIGHT.
     */
    public static Table createHeader(Skin skin, String title, String rightText, Texture emblem, Actor... controls) {
        prepare(skin);
        Table header = new Table();
        header.background(StyleFactory.createAccent(StyleFactory.SURFACE_DEEP));
        header.pad(8f, 24f, 8f, 20f);
        if (emblem != null) {
            Image image = new Image(new TextureRegionDrawable(emblem));
            image.setScaling(Scaling.fit);
            header.add(image).size(50f).padRight(14f);
        }

        Label titleLabel = createLabel(skin, title, "font-title");
        titleLabel.setFontScale(TEXT_TITLE);
        titleLabel.setColor(StyleFactory.YELLOW_TITLE);
        titleLabel.setAlignment(Align.left);
        titleLabel.setEllipsis(true);
        header.add(titleLabel).left().growX().minWidth(0f).padRight(16f);

        if (rightText != null && !rightText.trim().isEmpty()) {
            Label right = createLabel(skin, rightText, "font-bold");
            right.setFontScale(TEXT_VALUE);
            right.setColor(StyleFactory.SOFT_YELLOW);
            right.setAlignment(Align.right);
            header.add(right).right();
        }
        for (Actor control : controls) {
            header.add(control).height(46f).minWidth(Math.max(120f, control.getWidth())).padLeft(12f);
        }
        return header;
    }

    // =========================================================
    // LABELS
    // =========================================================

    public static Label createSectionTitle(
        Skin skin,
        String text
    ) {

        prepare(
            skin
        );

        Label label =
            createLabel(
                skin,
                text,
                "font-heading"
            );

        label.setFontScale(TEXT_HEADING);

        label.setColor(
            StyleFactory.YELLOW_TITLE
        );

        label.setAlignment(
            Align.left
        );

        return label;
    }

    public static Label createSubtitle(
        Skin skin,
        String text
    ) {

        prepare(
            skin
        );

        Label label =
            createLabel(
                skin,
                text,
                "default"
            );

        label.setFontScale(TEXT_BODY);

        label.setColor(
            MUTED_TEXT
        );

        return label;
    }

    public static Label createBoldValue(
        Skin skin,
        String text,
        Color color,
        int alignment
    ) {

        prepare(
            skin
        );

        Label label =
            createLabel(
                skin,
                text,
                "font-bold"
            );

        label.setFontScale(TEXT_VALUE);

        label.setColor(
            color != null
                ? color
                : StyleFactory.TEXT_PRIMARY
        );

        label.setAlignment(
            alignment
        );

        return label;
    }

    public static Label createValueLabel(
        Skin skin,
        String text,
        Color color,
        int alignment
    ) {

        prepare(
            skin
        );

        Label label =
            createLabel(
                skin,
                text,
                "default"
            );

        label.setFontScale(TEXT_VALUE);

        label.setColor(
            color != null
                ? color
                : StyleFactory.TEXT_PRIMARY
        );

        label.setAlignment(
            alignment
        );

        return label;
    }

    public static Label createTableHeaderLabel(
        Skin skin,
        String text,
        int alignment
    ) {

        prepare(
            skin
        );

        Label label =
            createLabel(
                skin,
                text,
                "font-bold"
            );

        label.setFontScale(TEXT_BODY);

        label.setColor(
            StyleFactory.SOFT_YELLOW
        );

        label.setAlignment(
            alignment
        );

        return label;
    }

    private static Label createLabel(
        Skin skin,
        String text,
        String preferredStyle
    ) {

        if (
            skin != null &&
            preferredStyle != null &&
            skin.has(
                preferredStyle,
                Label.LabelStyle.class
            )
        ) {

            return new Label(
                text != null
                    ? text
                    : "",
                skin,
                preferredStyle
            );
        }

        return new Label(
            text != null
                ? text
                : "",
            skin
        );
    }

    // =========================================================
    // TABLE ROWS
    // =========================================================

    public static Table createTableHeaderRow() {

        Table row =
            new Table();

        row.background(
            StyleFactory.createBadge(TABLE_HEADER)
        );

        row.pad(
            5f,
            8f,
            5f,
            8f
        );

        return row;
    }

    public static Table createRow(
        int index
    ) {

        Table row =
            new Table();

        Color background =
            index % 2 == 0
                ? ROW_EVEN
                : ROW_ODD;

        row.background(
            StyleFactory.createBadge(background)
        );

        row.pad(
            4f,
            7f,
            4f,
            7f
        );

        /*
         * A linha inteira é uma área de toque. Isso mantém a seleção de
         * jogadores acessível também ao clicar no escudo, atributos ou
         * espaços vazios — e não apenas no rótulo do nome.
         */
        row.setTouchable(Touchable.enabled);

        addHoverAnimation(row, 1.015f);

        return Motion.cascade(row);
    }

    /** Cria uma caixa de seleção com feedback visual de foco e clique. */
    public static <T> SelectBox<T> createSelectBox(
        Skin skin
    ) {

        prepare(skin);

        SelectBox.SelectBoxStyle style = createVisibleSelectBoxStyle(skin);
        SelectBox<T> selectBox = new VisibleSelectBox<>(style);

        selectBox.setSize(240f, 52f);
        selectBox.setMaxListCount(7);
        selectBox.setAlignment(Align.left);
        selectBox.setTouchable(Touchable.enabled);
        /* O LibGDX usa Touchable.disabled na lista como estado interno de
         * "popup fechado". Forçar enabled aqui fazia show() retornar antes
         * de adicionar a lista ao Stage. */
        selectBox.getList().setTouchable(Touchable.disabled);
        selectBox.getList().setAlignment(Align.left);
        // Listas extensas, como o catálogo de formações, precisam manter a
        // rolagem vertical ativa. O primeiro parâmetro interno permanece
        // horizontalmente bloqueado; este controla somente a lista suspensa.
        selectBox.setScrollingDisabled(false);

        selectBox.addListener(
            new ChangeListener() {

                @Override
                public void changed(
                    ChangeEvent event,
                    Actor actor
                ) {

                    actor.clearActions();
                    actor.setScale(1f);
                }
            }
        );

        return selectBox;
    }

    /** Barra deslizante de 0 a 100 com trilho preenchido até o marcador. */
    public static Slider createPercentSlider(Skin skin, int step) {
        prepare(skin);
        Slider.SliderStyle style = new Slider.SliderStyle();
        style.background = bar(StyleFactory.TRACK);
        style.knobBefore = bar(StyleFactory.GOLD);
        style.knob = knob(StyleFactory.CREME_AGED);
        style.knobOver = knob(StyleFactory.SOFT_YELLOW);
        style.knobDown = style.knobOver;
        return new Slider(0f, 100f, step, false, style);
    }

    private static Drawable bar(Color color) {
        Drawable bar = StyleFactory.createSolid(color);
        bar.setMinWidth(0f);
        bar.setMinHeight(6f);
        return bar;
    }

    private static Drawable knob(Color color) {
        Drawable knob = StyleFactory.createSolid(color);
        knob.setMinWidth(12f);
        knob.setMinHeight(28f);
        return knob;
    }

    /** Cria um estilo próprio para cada filtro, sempre legível sobre o painel. */
    private static SelectBox.SelectBoxStyle createVisibleSelectBoxStyle(
        Skin skin
    ) {
        SelectBox.SelectBoxStyle base = skin.get(
            "default",
            SelectBox.SelectBoxStyle.class
        );

        SelectBox.SelectBoxStyle style = new SelectBox.SelectBoxStyle(base);
        BitmapFont font = base.font != null
            ? base.font
            : skin.get("default", BitmapFont.class);

        style.font = font;
        style.fontColor = new Color(StyleFactory.CREME_AGED);
        style.disabledFontColor = new Color(StyleFactory.TEXT_DISABLED);
        style.background = StyleFactory.createButton(StyleFactory.SURFACE_RAISED, StyleFactory.GOLD);
        style.backgroundOver = StyleFactory.createButton(StyleFactory.BORDER_SUBTLE, StyleFactory.PLAYOFF_GOLD);
        style.backgroundOpen = StyleFactory.createButton(StyleFactory.SELECTED, StyleFactory.SOFT_YELLOW);
        style.backgroundDisabled = StyleFactory.createButton(StyleFactory.SURFACE_RAISED, StyleFactory.TRACK);
        style.scrollStyle = new ScrollPane.ScrollPaneStyle();
        style.scrollStyle.background = StyleFactory.createRoundedPanel(
            StyleFactory.SURFACE_DEEP,
            StyleFactory.GOLD
        );

        com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle listStyle =
            new com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle();
        listStyle.font = font;
        listStyle.fontColorUnselected = new Color(StyleFactory.CREME_AGED);
        listStyle.fontColorSelected = new Color(StyleFactory.SOFT_YELLOW);
        listStyle.selection = StyleFactory.createRoundedPanel(
            StyleFactory.SELECTED,
            StyleFactory.GOLD
        );
        listStyle.background = StyleFactory.createRoundedPanel(
            StyleFactory.SURFACE_DEEP,
            StyleFactory.GOLD
        );
        style.listStyle = listStyle;

        return style;
    }

    // =========================================================
    // BADGES
    // =========================================================

    public static Table createBadge(
        Skin skin,
        String text,
        Color background
    ) {

        prepare(
            skin
        );

        // Selos usam sempre letra clara; cores muito vivas são escurecidas até
        // dar contraste, porque letra escura fica borrada em tamanho pequeno.
        Color safeBackground =
            new Color(
                background != null
                    ? background
                    : StyleFactory.BORDER_SOFT
            );
        while (safeBackground.r * .299f + safeBackground.g * .587f + safeBackground.b * .114f > .44f) {
            safeBackground.mul(.95f, .95f, .95f, 1f);
        }

        Table badge =
            new Table();

        badge.background(
            StyleFactory.createBadge(
                safeBackground
            )
        );

        badge.pad(
            3f,
            8f,
            3f,
            8f
        );

        Label label =
            createLabel(
                skin,
                text,
                "font-bold"
            );

        label.setFontScale(TEXT_BODY);

        label.setColor(StyleFactory.TEXT_PRIMARY);

        label.setAlignment(
            Align.center
        );

        badge
            .add(label)
            .center();

        return badge;
    }

    /**
     * Alinha uma lista montada com uma Table por linha: todas passam a usar as
     * larguras e margens da primeira linha de dados, e as colunas indicadas
     * absorvem o espaço que sobra. Chame depois de adicionar todas as linhas.
     */
    public static void alignColumns(Table list, int... flexible) {
        List<Table> rows = new ArrayList<>();
        for (Actor child : list.getChildren()) {
            if (child instanceof Table && ((Table) child).getCells().size > 1) rows.add((Table) child);
        }
        if (rows.isEmpty()) return;
        int columns = rows.get(rows.size() - 1).getCells().size;
        for (int index = rows.size() - 1; index >= 0; index--) {
            if (rows.get(index).getCells().size != columns) rows.remove(index);
        }
        Table header = rows.get(0);
        Table model = rows.get(Math.min(1, rows.size() - 1));
        float left = model.getPadLeft(), right = model.getPadRight();
        for (int column = 0; column < columns; column++) {
            Cell<?> reference = model.getCells().get(column);
            float width = Math.max(reference.getPrefWidth(), header.getCells().get(column).getPrefWidth());
            float padLeft = reference.getPadLeft(), padRight = reference.getPadRight();
            boolean grows = false;
            for (int candidate : flexible) grows |= candidate == column;
            for (Table row : rows) {
                Cell<?> cell = row.getCells().get(column);
                cell.width(width).padLeft(padLeft).padRight(padRight);
                if (grows) cell.maxWidth(0f).expandX().fillX();
            }
        }
        for (Table row : rows) row.padLeft(left).padRight(right);
    }

    // =========================================================
    // STATUS BOX
    // =========================================================

    public static Table createStatusBox(
        Skin skin,
        String title,
        String value,
        Color valueColor
    ) {

        prepare(
            skin
        );

        Table box =
            createSubtlePanel();

        box.pad(
            4f, 11f, 4f, 11f
        );

        Label titleLabel =
            createLabel(
                skin,
                title,
                "font-bold"
            );

        titleLabel.setFontScale(TEXT_CAPTION);

        titleLabel.setColor(
            MUTED_TEXT
        );

        titleLabel.setAlignment(
            Align.center
        );

        box
            .add(titleLabel)
            .center()
            .row();

        Label valueLabel =
            createLabel(
                skin,
                value,
                "font-heading"
            );

        valueLabel.setFontScale(TEXT_HEADING);

        valueLabel.setColor(
            valueColor != null
                ? valueColor
                : StyleFactory.TEXT_PRIMARY
        );

        valueLabel.setAlignment(
            Align.center
        );

        box
            .add(valueLabel)
            .center()
            .padTop(2f);

        return Motion.cascade(box);
    }

    // =========================================================
    // BUTTONS
    // =========================================================

    public static TextButton createPrimaryButton(Skin skin, String text) {
        return createStyledButton(skin, text, "primary");
    }

    public static TextButton createSecondaryButton(Skin skin, String text) {
        return createStyledButton(skin, text, "default");
    }

    /** Para o que não tem volta: excluir, reduzir, abandonar. */
    public static TextButton createDangerButton(Skin skin, String text) {
        return createStyledButton(skin, text, "danger");
    }

    private static TextButton createStyledButton(Skin skin, String text, String style) {
        prepare(skin);
        TextButton button = new AdaptiveTextButton(text, skin, style);
        button.getLabel().setFontScale(TEXT_BODY);
        addHoverAnimation(button, 1.03f);
        return button;
    }

    /**
     * Marca uma aba, filtro ou predefinição como ativa. É a única forma de
     * indicar seleção em botões: tingir o fundo com setColor escurecia o texto.
     */
    public static void setSelected(Button button, boolean selected) {
        button.setChecked(selected);
    }

    /** Aplica o mesmo hover animado aos botões usados por telas legadas. */
    public static TextButton createInteractiveButton(
        String text,
        Skin skin
    ) {

        prepare(skin);
        TextButton button = new AdaptiveTextButton(text, skin);
        button.getLabel().setFontScale(TEXT_BODY);
        addHoverAnimation(button, 1.03f);
        return button;
    }

    /** Variante para botões que utilizam um estilo específico do Skin. */
    public static TextButton createInteractiveButton(
        String text,
        Skin skin,
        String styleName
    ) {

        prepare(skin);
        TextButton button = new AdaptiveTextButton(text, skin, styleName);
        button.getLabel().setFontScale(TEXT_BODY);
        addHoverAnimation(button, 1.03f);
        return button;
    }

    /** Título de coluna clicável, com a mesma cor dos títulos comuns. */
    public static TextButton createColumnButton(Skin skin, String text, boolean active) {
        TextButton button = createInteractiveButton(text, skin, "column");
        button.getLabel().setColor(StyleFactory.SOFT_YELLOW);
        setSelected(button, active);
        return button;
    }

    private static void addHoverAnimation(
        final Actor actor,
        final float hoverScale
    ) {

        if (actor instanceof Group) {
            ((Group) actor).setTransform(true);
        }

        actor.setOrigin(Align.center);

        actor.addListener(
            new InputListener() {

                @Override
                public void enter(
                    InputEvent event,
                    float x,
                    float y,
                    int pointer,
                    Actor fromActor
                ) {

                    if (!actor.isTouchable()) {
                        return;
                    }

                    actor.clearActions();
                    actor.addAction(
                        Actions.parallel(
                            Actions.scaleTo(
                                hoverScale,
                                hoverScale,
                                0.14f,
                                Interpolation.sineOut
                            ),
                            Actions.color(
                                HOVER_TINT,
                                0.14f,
                                Interpolation.sineOut
                            )
                        )
                    );
                }

                @Override
                public void exit(
                    InputEvent event,
                    float x,
                    float y,
                    int pointer,
                    Actor toActor
                ) {

                    actor.clearActions();
                    actor.addAction(
                        Actions.parallel(
                            Actions.scaleTo(
                                1f,
                                1f,
                                0.18f,
                                Interpolation.sine
                            ),
                            Actions.color(
                                Color.WHITE,
                                0.18f,
                                Interpolation.sine
                            )
                        )
                    );
                }

                @Override
                public boolean touchDown(
                    InputEvent event,
                    float x,
                    float y,
                    int pointer,
                    int button
                ) {

                    actor.clearActions();
                    actor.addAction(
                        Actions.sequence(
                            Actions.scaleTo(
                                0.98f,
                                0.98f,
                                0.05f,
                                Interpolation.sineOut
                            ),
                            Actions.scaleTo(
                                hoverScale,
                                hoverScale,
                                0.12f,
                                Interpolation.sineOut
                            )
                        )
                    );

                    return false;
                }
            }
        );
    }

    // =========================================================
    // DIVIDER
    // =========================================================

    public static Image createDivider() {

        Image divider =
            new Image(
                StyleFactory.createSolid(
                    StyleFactory.BORDER_SOFT
                )
            );

        return divider;
    }

    // =========================================================
    // PROGRESS
    // =========================================================

    public static Table createBlockProgress(
        Skin skin,
        double percentage,
        int totalBlocks,
        Color fillColor
    ) {

        prepare(
            skin
        );

        Table progress =
            new Table();

        int safeBlocks =
            Math.max(
                1,
                totalBlocks
            );

        double safePercentage =
            Math.max(
                0.0,
                Math.min(
                    100.0,
                    percentage
                )
            );

        int filled =
            (int) Math.round(
                safePercentage /
                    100.0 *
                    safeBlocks
            );

        Color active =
            fillColor != null
                ? fillColor
                : StyleFactory.GOLD;

        for (
            int i = 0;
            i < safeBlocks;
            i++
        ) {

            Color color =
                i < filled
                    ? active
                    : StyleFactory.TRACK;

            Image block =
                new Image(
                    StyleFactory.createSolid(
                        color
                    )
                );

            progress
                .add(block)
                .prefWidth(8f).minWidth(1f).growX()
                .height(10f)
                .padRight(
                    2f
                );
        }

        return progress;
    }

    // =========================================================
    // TEXT UTILS
    // =========================================================

    public static String shorten(
        String text,
        int maxLength
    ) {

        if (
            text == null
        ) {

            return "";
        }

        if (
            maxLength <= 3 ||
            text.length() <=
                maxLength
        ) {

            return text;
        }

        return text.substring(
            0,
            maxLength - 3
        ) + "...";
    }
}
