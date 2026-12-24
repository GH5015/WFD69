package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.ImageTextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.InfoTooltips;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Menu lateral da carreira: navegação, data e o botão de continuar, iguais em
 * todas as telas. Recolhido, vira uma faixa de ícones que ainda leva a tudo; a
 * página ao lado ocupa a largura liberada (veja {@link ScreenUI#createPage}).
 */
public final class NavigationDrawer extends Group {
    private static final Map<String, Texture> CRESTS = new HashMap<>();
    private static final Locale PT_BR = new Locale("pt", "BR");

    private static final float TOGGLE_TIME = .22f;
    private static final float SIDE = 10f;
    private static final float ITEM_HEIGHT = 38f;
    private static final float SECTION_HEIGHT = 25f;
    private static final float ADVANCE_HEIGHT = 124f;
    static final String OFFSEASON_HOME = "OFF SEASON";

    private final Main game;
    private final Club club;
    private final String active;
    private final Table panel = new Table();
    private final List<Runnable> updates = new ArrayList<>();

    private boolean open;
    private float width;
    private float refreshIn;

    private NavigationDrawer(Main game, Club club, String active) {
        this.game = game;
        this.club = club;
        this.active = active;
        open = GameSettings.isNavigationOpen();
        width = targetWidth();
        ScreenUI.setNavigationWidth(width);

        setTouchable(Touchable.childrenOnly);
        panel.background(StyleFactory.createSidebar());
        panel.setTouchable(Touchable.enabled);
        panel.setClip(true);
        panel.top().left();
        addActor(panel);
        resize(ResponsiveViewport.DESIGN_HEIGHT);
        rebuild();
    }

    public static NavigationDrawer attach(Stage stage, Main game, Club club, String active) {
        NavigationDrawer drawer = new NavigationDrawer(game, club, active);
        stage.addActor(drawer);
        drawer.resize(stage.getHeight());
        OffseasonBar.attach(stage, game, club, active);
        // Na off season o avanço pula semanas: ali a tecla fica só na tela dela.
        if (club != null && !"OFFSEASON".equals(game.league.getCurrentStage())) drawer.bindShortcut(stage);
        return drawer;
    }

    private void bindShortcut(Stage stage) {
        Actor button = findActor("career-continue-button");
        if (button instanceof ImageTextButton) KeyboardShortcuts.bind(stage, Input.Keys.SPACE, (ImageTextButton) button);
    }

    // =========================================================
    // CONTEÚDO
    // =========================================================

    private void rebuild() {
        updates.clear();
        panel.clearChildren();
        Table content = new Table();
        content.top();
        content.pad(12f, SIDE, 10f, SIDE);

        content.add(createIdentity()).growX().height(56f).padBottom(8f).row();
        if (club != null) content.add(createAdvance()).growX().minWidth(0f).height(ADVANCE_HEIGHT).padBottom(4f).row();

        if (club != null && offseason()) {
            item(content, OFFSEASON_HOME, "Painel da off season", "página-inicial-50", () -> new OffSeasonScreen(game, club));
        }
        section(content, "CLUBE");
        item(content, "CAIXA DE ENTRADA", "Caixa de entrada", "e-mail-50", () -> new InboxScreen(game, club));
        item(content, "PERFIL", "Meu clube", "estádio-50", () -> new ClubProfileScreen(game, club));
        item(content, "DIRETORIA", "Diretoria e metas", "conta-verificada-50", () -> new BoardScreen(game, club));
        item(content, "STAFF", "Comissão e estruturas", "usuário-masculino-50", () -> new StaffScreen(game, club));
        item(content, "FINANÇAS", "Finanças", "caixa-50", () -> new FinancesScreen(game, club));

        section(content, "TIME");
        item(content, "ELENCO", "Elenco", "camisa-de-jogador-50", () -> new ClubManagementScreen(game, club));
        item(content, "TÁTICAS", "Escalação e táticas", "estrutura-em-árvore-50", () -> new TacticsScreen(game, club));
        item(content, "DESENV.", "Treino e evolução", "em-alta-50", () -> new SquadDevelopmentScreen(game, club));
        item(content, "VESTIÁRIO", "Vestiário e moral", "balão-de-fala-50", () -> new LockerRoomScreen(game, club));
        item(content, "CONTRATOS", "Renovar contratos", "caixa-de-selecção-seleccionada-2-50", () -> new ContractRenewalScreen(game, club));

        section(content, "MERCADO");
        item(content, "TROCAS", "Trocas entre clubes", "partilhar-2-50", () -> new TradeHubScreen(game, club));
        item(content, "AGENTES", "Jogadores livres", "contatos-50", () -> new FreeAgencyScreen(game, club));
        item(content, "SCOUTING", "Prospecção do Draft", "binóculos-50", () -> new DraftScoutingScreen(game, club, game.draftScoutManager));

        section(content, "LIGA");
        item(content, "TABELA", "Tabela e playoffs", "lista-50", () -> new StandingsScreen(game, club));
        item(content, "CALENDÁRIO", "Calendário de jogos", "lembrete-de-compromissos-50", () -> new CalendarScreen(game, club));
        item(content, "CONQUISTAS", "Conquistas e recordes", "estrela-48", () -> new AchievementsScreen(game, club));

        content.add().expandY().row();
        content.add(createUtilities()).growX().minWidth(0f);
        panel.add(content).width(targetWidth()).growY().left();
        update();
    }

    private boolean offseason() { return "OFFSEASON".equals(game.league.getCurrentStage()); }

    private Table createIdentity() {
        Table identity = new Table();
        ImageButton toggle = toggleButton();
        if (!open) {
            identity.add(toggle).size(50f);
            return identity;
        }
        Texture crest = crest();
        if (crest != null) {
            Image image = new Image(crest);
            image.setScaling(Scaling.fit);
            identity.add(image).size(46f).padRight(9f);
        }
        Table text = new Table();
        Label name = label(club == null ? "WFL" : club.getName().toUpperCase(PT_BR), ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW);
        name.setEllipsis(true);
        text.add(name).growX().minWidth(0f).left().row();
        text.add(label("WFL  •  " + game.league.getCurrentSeason(), ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT)).left().padTop(2f);
        identity.add(text).growX().minWidth(0f);
        identity.add(toggle).size(46f).padLeft(6f);
        return identity;
    }

    /** Data, o que vem a seguir e o botão que leva até lá. */
    private Table createAdvance() {
        Table box = new Table();
        box.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.BORDER_SOFT));
        box.pad(8f, open ? 10f : 4f, 8f, open ? 10f : 4f);

        final Label date = label("", open ? ScreenUI.TEXT_VALUE : ScreenUI.TEXT_CAPTION, StyleFactory.SOFT_YELLOW);
        date.setAlignment(Align.center);
        box.add(date).growX().minWidth(0f).row();
        final Label detail = label("", ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED);
        if (open) {
            detail.setAlignment(Align.center);
            detail.setEllipsis(true);
            box.add(detail).growX().minWidth(0f).padTop(1f).row();
        }

        final ImageTextButton button = IconTextButton.create("", game.skin,
            "Icons8/icons8-login-arredondado-à-direita-50.png");
        ImageTextButton.ImageTextButtonStyle style = new ImageTextButton.ImageTextButtonStyle(button.getStyle());
        TextButton.TextButtonStyle primary = game.skin.get("primary", TextButton.TextButtonStyle.class);
        style.up = primary.up;
        style.over = primary.over;
        style.down = primary.down;
        style.fontColor = primary.fontColor;
        button.setStyle(style);
        button.setName("career-continue-button");
        button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
        button.pad(0f, open ? 8f : 0f, 0f, open ? 8f : 0f);
        button.getImageCell().size(24f).padRight(open ? 8f : 0f);
        if (!open) button.getLabelCell().width(0f);
        button.getLabel().setVisible(open);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                CareerOverlay.continueCareer(game, club, getStage());
            }
        });
        box.add().expandY().row();
        box.add(button).growX().minWidth(0f).height(50f);
        if (!open) tooltip(button, "Continuar", "Avança até o próximo acontecimento");

        updates.add(() -> {
            Date today = game.league.getCurrentDate();
            date.setText(today == null ? "" : new SimpleDateFormat(open ? "EEE, dd MMM yyyy" : "dd MMM", PT_BR)
                .format(today).replace(".", "").toUpperCase(PT_BR));
            detail.setText(CareerOverlay.continueDetail(game, club));
            String text = CareerOverlay.continueLabel(game, club);
            if (!button.getText().toString().equals(text)) button.setText(text);
        });
        return box;
    }

    private void section(Table content, String title) {
        Table heading = new Table();
        if (open) {
            heading.add(label(title, ScreenUI.TEXT_CAPTION, ScreenUI.MUTED_TEXT)).left().expandX().bottom().padLeft(6f);
        } else {
            Image line = new Image(StyleFactory.createSolid(StyleFactory.BORDER_SUBTLE));
            line.setTouchable(Touchable.disabled);
            heading.add(line).growX().height(1f).pad(0f, 6f, 0f, 6f);
        }
        // Com o item da off season, a faixa de ícones precisa de seções mais baixas.
        content.add(heading).growX().height(!open && offseason() ? 13f : SECTION_HEIGHT).padBottom(1f).row();
    }

    private interface Destination { com.badlogic.gdx.Screen create(); }

    /** O id fica estável para o destaque da tela atual e os testes; o título é o que se lê. */
    private void item(Table content, final String id, String title, String icon, final Destination destination) {
        final boolean current = id.equals(active);
        final Color color = current ? StyleFactory.SOFT_YELLOW : StyleFactory.CREME_AGED;
        Table item = new Table();
        item.setName("navigation-" + id);
        item.setTouchable(Touchable.enabled);
        if (current) item.background(StyleFactory.createAccent(StyleFactory.SURFACE_ACTIVE)).pad(0f);
        final Image image = new Image(IconTextButton.icon("Icons8/icons8-" + icon + ".png"));
        image.setColor(current ? StyleFactory.GOLD : StyleFactory.CREME_AGED);
        image.setTouchable(Touchable.disabled);
        item.add(image).size(21f).padLeft(open ? 15f : 18f).padRight(open ? 11f : 0f).left();
        final Label name = label(title, ScreenUI.TEXT_BODY, color);
        if (open) {
            name.setEllipsis(true);
            item.add(name).left().growX().minWidth(0f);
        } else {
            tooltip(item, title, null);
        }
        addBadge(item, id);
        item.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(destination.create()); }
            @Override public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                super.enter(event, x, y, pointer, from);
                name.setColor(StyleFactory.SOFT_YELLOW);
                image.setColor(StyleFactory.GOLD);
            }
            @Override public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
                super.exit(event, x, y, pointer, to);
                name.setColor(color);
                image.setColor(current ? StyleFactory.GOLD : StyleFactory.CREME_AGED);
            }
        });
        content.add(item).growX().minWidth(0f).height(ITEM_HEIGHT).padBottom(1f).row();
    }

    /** Número ou sinal de atenção no fim do item. */
    private void addBadge(Table item, String id) {
        final Label badge = label("", open ? ScreenUI.TEXT_BODY : ScreenUI.TEXT_CAPTION, StyleFactory.SOFT_YELLOW);
        badge.setAlignment(open ? Align.right : Align.center);
        if ("CAIXA DE ENTRADA".equals(id)) {
            updates.add(() -> {
                int unread = game.league.getUnreadInboxCount();
                badge.setText(unread == 0 ? "" : unread > 99 ? open ? "99+" : "99" : String.valueOf(unread));
            });
            if (game.league.getUnreadInboxCount() > 0) Motion.pulse(badge);
        } else if ("CONQUISTAS".equals(id)) {
            int fresh = game.managerCareer.getBook().getUnseenCount();
            if (fresh > 0) {
                badge.setText(String.valueOf(fresh));
                Motion.pulse(badge);
            }
        } else if ("SCOUTING".equals(id) && game.draftScoutManager != null) {
            badge.setName("navigation-scouting-badge");
            updates.add(() -> {
                boolean idle = game.draftScoutManager.isIdle(game.league, game.draftClass);
                int watched = game.draftScoutManager.getActiveTargets().size();
                badge.setText(idle ? "!" : watched == 0 ? "" : String.valueOf(watched));
                badge.setColor(idle ? ScreenUI.WARNING : StyleFactory.SOFT_YELLOW);
            });
            if (game.draftScoutManager.isIdle(game.league, game.draftClass)) Motion.pulse(badge);
        } else {
            if (!open) item.add().width(17f);
            return;
        }
        item.add(badge).minWidth(open ? 0f : 17f).padLeft(open ? 6f : 0f).padRight(open ? 10f : 0f);
    }

    private Table createUtilities() {
        Table utilities = new Table();
        // Recolhido, os quatro ficam em coluna: lado a lado não caberiam na faixa.
        utilities.defaults().growX().uniformX().minWidth(0f).height(open ? 35f : 28f);
        utility(utilities, "SALVAR", "Salvar jogo", "salvar-50", "navigation-SALVAR", () -> SaveSlotDialog.showSave(game, getStage(), null)).padRight(open ? 5f : 0f).padBottom(open ? 5f : 3f);
        if (!open) utilities.row();
        utility(utilities, "AJUSTES", "Ajustes", "configurações-50", "navigation-settings", () -> SettingsDialog.show(game, getStage())).padBottom(open ? 5f : 3f).row();
        utility(utilities, "AJUDA", "Ajuda", "informações-50", "navigation-help", () -> GameHelpDialog.show(game, getStage())).padRight(open ? 5f : 0f).padBottom(open ? 0f : 3f);
        if (!open) utilities.row();
        utility(utilities, "MENU", "Menu principal", "sair-50", "navigation-main-menu", () -> game.setScreen(new MenuScreen(game)));
        return utilities;
    }

    private com.badlogic.gdx.scenes.scene2d.ui.Cell<?> utility(Table table, String text, String hint, String icon,
        String name, final Runnable action) {
        com.badlogic.gdx.scenes.scene2d.ui.Button button;
        if (open) {
            button = ScreenUI.createInteractiveButton(text, game.skin);
            ((TextButton) button).getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        } else {
            button = iconButton(IconTextButton.icon("Icons8/icons8-" + icon + ".png"));
            ((ImageButton) button).getImageCell().size(16f);
            tooltip(button, hint, null);
        }
        button.setName(name);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        return table.add(button);
    }

    // =========================================================
    // ABRIR E RECOLHER
    // =========================================================

    private ImageButton toggleButton() {
        ImageButton toggle = iconButton(IconTextButton.icon("Icons8/icons8-menu-2-50.png"));
        toggle.setName("navigation-toggle");
        tooltip(toggle, open ? "Recolher menu" : "Abrir menu", null);
        toggle.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { toggle(); }
        });
        return toggle;
    }

    private void toggle() {
        open = !open;
        GameSettings.setNavigationOpen(open);
        Stage stage = getStage();
        rebuild();
        if (stage != null && club != null && !"OFFSEASON".equals(game.league.getCurrentStage())) bindShortcut(stage);
    }

    private float targetWidth() { return open ? ScreenUI.NAV_WIDTH : ScreenUI.NAV_WIDTH_CLOSED; }

    @Override public void act(float delta) {
        if (getStage() != null && getStage().getHeight() != getHeight()) resize(getStage().getHeight());
        float target = targetWidth();
        if (width != target) {
            float step = (ScreenUI.NAV_WIDTH - ScreenUI.NAV_WIDTH_CLOSED) * delta / TOGGLE_TIME;
            width = Motion.isEnabled() ? MathUtils.clamp(target, width - step, width + step) : target;
            ScreenUI.setNavigationWidth(eased(width));
            resize(getHeight());
        }
        refreshIn -= delta;
        if (refreshIn <= 0f) update();
        super.act(delta);
    }

    private static float eased(float width) {
        float range = ScreenUI.NAV_WIDTH - ScreenUI.NAV_WIDTH_CLOSED;
        return ScreenUI.NAV_WIDTH_CLOSED + range * Interpolation.sine.apply((width - ScreenUI.NAV_WIDTH_CLOSED) / range);
    }

    private void resize(float height) {
        setSize(eased(width), height);
        panel.setSize(getWidth(), height);
        panel.invalidate();
    }

    private void update() {
        refreshIn = .2f;
        for (Runnable update : updates) update.run();
    }

    // =========================================================
    // PEÇAS
    // =========================================================

    private Label label(String text, float scale, Color color) {
        Label label = new Label(text, game.skin, "font-bold");
        label.setFontScale(scale);
        label.setColor(color);
        label.setTouchable(Touchable.disabled);
        return label;
    }

    private void tooltip(Actor actor, String title, String detail) {
        InfoTooltips.attach(actor, game.skin, title, detail);
    }

    private static ImageButton iconButton(TextureRegionDrawable icon) {
        ImageButton.ImageButtonStyle style = new ImageButton.ImageButtonStyle();
        style.imageUp = icon.tint(StyleFactory.SOFT_YELLOW);
        style.imageOver = icon.tint(Color.WHITE);
        style.imageDown = icon.tint(StyleFactory.YELLOW_TITLE);
        style.up = StyleFactory.createButton(StyleFactory.SURFACE_RAISED, StyleFactory.BORDER_STRONG);
        style.over = StyleFactory.createButton(StyleFactory.MUSGO_LIGHT, StyleFactory.YELLOW_TITLE);
        style.down = StyleFactory.createButton(StyleFactory.DARK_GOLD, Color.WHITE);
        ImageButton button = new ImageButton(style);
        button.getImageCell().size(24f);
        return button;
    }

    private Texture crest() {
        String path = club == null ? null : club.getLogoPath();
        if (path == null || !Gdx.files.internal(path).exists()) return null;
        Texture texture = CRESTS.get(path);
        if (texture == null) CRESTS.put(path, texture = ClubLogoAssets.load(path));
        return texture;
    }

    public static void disposeIcons() {
        for (Texture texture : CRESTS.values()) texture.dispose();
        CRESTS.clear();
    }
}
