package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.engine.DevelopmentEngine;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.DraftOrderService;
import io.github.some_example_name.model.FreeAgencyService;
import io.github.some_example_name.model.League;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.ManagerCareer;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.screens.CareerOverlay;
import io.github.some_example_name.screens.ClubSelectionScreen;
import io.github.some_example_name.screens.MenuScreen;
import io.github.some_example_name.screens.MatchScreen;
import io.github.some_example_name.screens.NavigationDrawer;
import io.github.some_example_name.screens.SessionOverlay;
import io.github.some_example_name.simulation.PlayoffSimulator;
import io.github.some_example_name.simulation.SeasonSimulator;
import io.github.some_example_name.utils.IconTextButton;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.GameSettings;
import io.github.some_example_name.utils.SaveGameService;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.SymbolGlyphs;

import java.util.ArrayList;
import java.util.List;

public class Main extends Game {

    private static final float SCREEN_TRANSITION_DURATION = 0.26f;
    private ShapeRenderer transitionRenderer;
    private final Matrix4 transitionProjection = new Matrix4();
    private float screenTransitionAlpha;

    public Skin skin;

    public GameDatabase database;
    public League league;

    public MatchEngine matchEngine;
    public DevelopmentEngine developmentEngine;
    public SeasonSimulator seasonSimulator;
    public PlayoffSimulator playoffSimulator;
    public FreeAgencyService freeAgencyService;

    public Club playerClub;
    private boolean careerStarted;
    private final SessionOverlay sessionOverlay = new SessionOverlay(this);
    private final GameAudio audio = new GameAudio();
    private boolean autosaveRequested;
    private boolean autosaveFailureReported;
    /** Slot de disco associado à sessão; zero enquanto a carreira ainda não foi salva. */
    private int currentSaveSlot;
    public ManagerCareer managerCareer = new ManagerCareer();
    public Drawable background;

    /**
     * Define a franquia controlada pelo jogador e prepara todos os clubes para
     * o início da carreira. Manter essa troca centralizada evita que o clube
     * anteriormente selecionado continue marcado como controlado pelo usuário.
     */
    public void selectPlayerClub(Club selectedClub) {
        if (selectedClub == null) {
            return;
        }

        List<Club> clubs = league != null
            ? league.getClubs()
            : database.getClubs();

        for (Club club : clubs) {
            club.setUserControlled(false);
            club.autoSelectBestFormationAndXI();
        }

        selectedClub.setUserControlled(true);
        if (draftScoutManager != null) draftScoutManager.syncWith(selectedClub);
        playerClub = selectedClub;
        managerCareer.startJob(selectedClub);
        careerStarted = true;
    }

    public boolean hasActiveCareer() { return careerStarted; }

    public void markCareerLoaded() { careerStarted = true; careerToast.clear(); autosaveRequested = false; }

    private final io.github.some_example_name.screens.CareerToast careerToast = new io.github.some_example_name.screens.CareerToast(this);
    public io.github.some_example_name.screens.CareerToast getCareerToast() { return careerToast; }

    /** Atualiza conquistas e recordes com o que a carreira já registrou. */
    public void syncCareerBook() {
        if (careerStarted) managerCareer.getBook().sync(league, playerClub, managerCareer);
    }

    public SessionOverlay getSessionOverlay() { return sessionOverlay; }
    public GameAudio getAudio() { return audio; }

    public boolean isMatchInProgress() {
        return getScreen() instanceof MatchScreen && ((MatchScreen) getScreen()).isMatchInProgress();
    }

    /**
     * Pede um salvamento depois de uma decisão do usuário. A gravação ocorre no
     * fim do quadro, com a operação já concluída, e uma única vez por quadro.
     */
    public void requestAutosave() {
        syncCareerBook();
        autosaveRequested = true;
    }

    /** Grava o pedido pendente. Nunca salva uma partida pela metade. */
    public void flushAutosave() {
        if (!autosaveRequested || isMatchInProgress()) return;
        autosaveRequested = false;
        if (!careerStarted || playerClub == null) return;
        try {
            SaveGameService.autosave(this);
            autosaveFailureReported = false;
        } catch (Exception failure) {
            if (Gdx.app != null) Gdx.app.error("WFL-AUTOSAVE", "Não foi possível salvar automaticamente.", failure);
            if (autosaveFailureReported || skin == null) return;
            autosaveFailureReported = true;
            sessionOverlay.showNotice("SALVAMENTO AUTOMÁTICO",
                "Não foi possível salvar automaticamente.\n" + failure.getMessage());
        }
    }

    /**
     * Ponto único de saída, usado pelo menu e pelo fechamento da janela.
     * @return true se pode sair já; false se a confirmação foi aberta
     */
    public boolean requestExit() {
        boolean nothingToLose = !careerStarted || (playerClub == null && !managerCareer.isUnemployed());
        if (nothingToLose || skin == null) return true;
        sessionOverlay.showExitConfirmation();
        return false;
    }

    public int getCurrentSaveSlot() { return currentSaveSlot; }

    public void setCurrentSaveSlot(int slot) { currentSaveSlot = slot; }

    // ==============================
    // DRAFT / SCOUTING
    // ==============================

    /**
     * Manager persistente do scouting.
     * Não deve ser recriado ao abrir a tela.
     */
    public DraftScoutManager draftScoutManager;

    /**
     * Classe do Draft persistente da temporada.
     *
     * Isso evita gerar novos Players e novos UUIDs
     * toda vez que DraftScoutingScreen é aberta.
     */
    public List<Player> draftClass;
    public int draftClassYear;

    /** Seleciona uma única classe persistente para cada ano de Draft. */
    public void loadDraftClassForYear(int year) {
        if (draftClass != null && draftClassYear == year) {
            return;
        }

        draftClass = DraftClassRepository.getClassForYear(year);
        draftClassYear = year;
        draftScoutManager = new DraftScoutManager(3);
    }

    /*
     * Alertas do clube ocorridos durante a partida. Eles sobrevivem à troca
     * da MatchScreen para a tela de elenco e são consumidos uma vez lá.
     */
    private final List<MatchEvent> pendingSquadAlerts =
        new ArrayList<>();

    public void queueSquadAlert(
        MatchEvent event
    ) {
        if (event != null) {
            pendingSquadAlerts.add(event);
        }
    }

    public MatchEvent consumeSquadAlert() {
        return pendingSquadAlerts.isEmpty()
            ? null
            : pendingSquadAlerts.remove(0);
    }

    public List<MatchEvent> snapshotPendingSquadAlerts() {
        return new ArrayList<>(pendingSquadAlerts);
    }

    public void restorePendingSquadAlerts(List<MatchEvent> alerts) {
        pendingSquadAlerts.clear();
        pendingSignings.clear();
        if (alerts != null) pendingSquadAlerts.addAll(alerts);
    }

    @Override
    public void create() {

        // ==============================
        // VISUAL
        // ==============================

        GameSettings.applySaved();
        background = StyleFactory.createBackdrop();
        setupSkin();
        transitionRenderer = new ShapeRenderer();

        // o busto é esculpido em segundo plano enquanto o menu está aberto
        io.github.some_example_name.world.PortraitStudio.prepare();
        initializeNewCareer();
        setScreen(new MenuScreen(this));
    }

    /** Contratações aceitas pelo jogador e ainda não anunciadas na tela. */
    private final List<FreeAgencyService.Offer> pendingSignings = new ArrayList<>();

    /** Consome as respostas da Free Agency e guarda as aceitas para o anúncio. */
    public void collectFreeAgencyDecisions() {
        if (freeAgencyService == null) return;
        for (FreeAgencyService.Offer offer : freeAgencyService.consumeUserDecisions()) {
            if (offer.getStatus() == FreeAgencyService.OfferStatus.ACCEPTED) pendingSignings.add(offer);
        }
    }

    public FreeAgencyService.Offer pollPendingSigning() {
        return pendingSignings.isEmpty() ? null : pendingSignings.remove(0);
    }

    /** Chamado somente ao iniciar o aplicativo ou confirmar uma nova carreira. */
    public void initializeNewCareer() {
        careerStarted = false;
        currentSaveSlot = 0;
        playerClub = null;
        managerCareer = new ManagerCareer();
        careerToast.clear();
        pendingSquadAlerts.clear();
        pendingSignings.clear();
        draftClass = null;
        draftClassYear = 0;
        io.github.some_example_name.utils.ScrollPositionMemory.clear();

        // ==============================
        // DATABASE
        // ==============================

        database = new GameDatabase();

        // ==============================
        // LIGA
        // ==============================

        league = new League("Liga Mundial", 1969);

        database.getClubs().forEach(league::addClub);
        database.applyInitialContractsAndBindClubs(
            league.getCurrentSeason()
        );
        freeAgencyService = new FreeAgencyService(league);
        // A temporada inaugural também respeita o limite obrigatório de elenco.
        freeAgencyService.enforceRosterLimitsForNewSeason();
        DraftOrderService.initializeDraftPicks(
            league,
            league.getCurrentSeason() + 1
        );

        // ==============================
        // MOTORES
        // ==============================

        matchEngine = new MatchEngine(league);

        developmentEngine = new DevelopmentEngine();

        seasonSimulator = new SeasonSimulator();

        playoffSimulator = new PlayoffSimulator(
            matchEngine,
            league
        );

        // ==============================
        // TEMPORADA 1969
        // ==============================

        seasonSimulator.createSchedule(league);

        if (!league.getSchedule().isEmpty()) {
            league.setLastProcessedDate(
                league.getSchedule().get(0).getDate()
            );
        }

        for (Club club : league.getClubs()) {
            club.beginBoardSeason(league.getCurrentSeason());
        }

        // ==============================
        // CLUBE DO USUÁRIO
        // ==============================

        if (!database.getClubs().isEmpty()) {
            // Seleção provisória usada apenas para pré-visualizar a tela de
            // escolha. A franquia definitiva é confirmada pelo usuário.
            Club previewClub = database.getClubs().get(0);
            previewClub.setUserControlled(true);
            playerClub = previewClub;
        }

        // ==============================
        // DRAFT / SCOUTING
        // ==============================

        // A classe é gerada uma única vez e permanece estável durante
        // todo o ciclo de scouting e Draft daquela temporada.
        loadDraftClassForYear(league.getCurrentSeason() + 1);

    }

    private void setupSkin() {

        skin = new Skin();

        // ==============================
        // FONTES
        // ==============================

        BitmapFont fontRegular =
            generateFont(
                "Barlow/Barlow-Medium.ttf",
                30
            );

        BitmapFont fontBold =
            generateFont(
                "Barlow/Barlow-SemiBold.ttf",
                33
            );

        BitmapFont fontBlack =
            generateFont(
                "Barlow/BarlowCondensed-ExtraBold.ttf",
                64
            );

        BitmapFont fontControl =
            generateFont(
                "Barlow/Barlow-SemiBold.ttf",
                19
            );

        // Títulos de painel e números de destaque: condensada, como em placares.
        BitmapFont fontHeading =
            generateFont(
                "Barlow/BarlowCondensed-Bold.ttf",
                37
            );

        skin.add("font-heading", fontHeading);
        skin.add("font-heading", new Label.LabelStyle(fontHeading, Color.WHITE));

        skin.add(
            "default",
            fontRegular
        );

        skin.add(
            "font-bold",
            fontBold
        );

        skin.add(
            "font-title",
            fontBlack
        );

        skin.add(
            "font-label",
            fontRegular
        );

        skin.add(
            "font-control",
            fontControl
        );

        // ==============================
        // CORES
        // ==============================

        skin.add(
            "white",
            Color.WHITE,
            Color.class
        );

        skin.add(
            "black",
            Color.BLACK,
            Color.class
        );

        skin.add(
            "red",
            Color.RED,
            Color.class
        );

        skin.add(
            "cyan",
            Color.CYAN,
            Color.class
        );

        // ==============================
        // LABELS
        // ==============================

        skin.add(
            "default",
            new Label.LabelStyle(
                fontRegular,
                Color.WHITE
            )
        );

        skin.add(
            "font-bold",
            new Label.LabelStyle(
                fontBold,
                Color.WHITE
            )
        );

        skin.add(
            "font-title",
            new Label.LabelStyle(
                fontBlack,
                StyleFactory.GOLD
            )
        );

        // Compatibilidade com telas antigas.
        skin.add(
            "title",
            new Label.LabelStyle(
                fontBlack,
                StyleFactory.GOLD
            )
        );

        skin.add(
            "font-label",
            new Label.LabelStyle(
                fontRegular,
                Color.WHITE
            )
        );

        // ==============================
        // BOTÕES
        // ==============================

        TextButton.TextButtonStyle textButtonStyle = createButtonStyle(fontBold,
            StyleFactory.SURFACE_RAISED, StyleFactory.BORDER_STRONG);
        skin.add("default", textButtonStyle);
        skin.add("toggle", textButtonStyle);
        skin.add("primary", createButtonStyle(fontBold, StyleFactory.ACTION, StyleFactory.GOLD));
        skin.add("danger", createButtonStyle(fontBold, StyleFactory.DANGER_SURFACE, StyleFactory.DANGER));
        skin.add("button", textButtonStyle.up, Drawable.class);
        // Cabeçalho de coluna ordenável: sem moldura até receber o mouse.
        TextButton.TextButtonStyle columnStyle = new TextButton.TextButtonStyle(textButtonStyle);
        columnStyle.up = null;
        columnStyle.over = StyleFactory.createBadge(StyleFactory.SURFACE_ACTIVE);
        columnStyle.down = columnStyle.over;
        columnStyle.checked = StyleFactory.createBadge(StyleFactory.SELECTED);
        skin.add("column", columnStyle);

        // ==============================
        // WINDOW / DIALOG
        // ==============================

        Window.WindowStyle windowStyle =
            new Window.WindowStyle();

        windowStyle.background =
            StyleFactory.createDialogBoard();
        // Diálogos simples não devem encolher até o tamanho mínimo do texto.
        windowStyle.background.setMinWidth(520f);
        windowStyle.background.setMinHeight(260f);

        windowStyle.titleFont = fontHeading;
        windowStyle.titleFontColor = StyleFactory.YELLOW_TITLE;
        // Escurece a tela por trás: o diálogo fica legível sobre qualquer fundo.
        windowStyle.stageBackground = StyleFactory.createSolid(new Color(0f, 0.02f, 0.012f, 0.62f));

        skin.add(
            "default",
            windowStyle
        );

        skin.add(
            "dialog",
            windowStyle
        );

        // ==============================
        // SCROLLPANE
        // ==============================

        ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
        scrollStyle.vScroll = StyleFactory.createSolid(StyleFactory.SURFACE_RAISED);
        scrollStyle.vScroll.setMinWidth(9f);
        scrollStyle.vScrollKnob = StyleFactory.createSolid(StyleFactory.BORDER_STRONG);
        scrollStyle.vScrollKnob.setMinWidth(9f);
        scrollStyle.vScrollKnob.setMinHeight(34f);
        scrollStyle.hScroll = StyleFactory.createSolid(StyleFactory.SURFACE_RAISED);
        scrollStyle.hScroll.setMinHeight(9f);
        scrollStyle.hScrollKnob = StyleFactory.createSolid(StyleFactory.BORDER_STRONG);
        scrollStyle.hScrollKnob.setMinHeight(9f);
        scrollStyle.hScrollKnob.setMinWidth(34f);
        skin.add("default", scrollStyle);

        // ==============================
        // PROGRESS BAR
        // ==============================

        ProgressBar.ProgressBarStyle progressStyle =
            new ProgressBar.ProgressBarStyle();

        progressStyle.background =
            StyleFactory.createRoundedPanel(
                StyleFactory.METAL_DARK,
                StyleFactory.GOLD
            );

        progressStyle.knob =
            StyleFactory.createRoundedPanel(
                StyleFactory.GOLD,
                StyleFactory.SOFT_YELLOW
            );

        progressStyle.knobBefore =
            progressStyle.knob;

        progressStyle.knobAfter =
            StyleFactory.createRoundedPanel(
                StyleFactory.TRACK,
                StyleFactory.METAL_DARK
            );

        skin.add(
            "default-horizontal",
            progressStyle
        );

        // ==============================
        // SELECT BOX
        // ==============================

        SelectBox.SelectBoxStyle selectBoxStyle =
            new SelectBox.SelectBoxStyle();

        selectBoxStyle.font =
            fontControl;

        selectBoxStyle.fontColor =
            Color.WHITE;

        selectBoxStyle.background =
            StyleFactory.createButton(StyleFactory.SURFACE_RAISED, StyleFactory.DARK_GOLD);

        selectBoxStyle.backgroundOver =
            StyleFactory.createButton(StyleFactory.BORDER_SUBTLE, StyleFactory.PLAYOFF_GOLD);

        selectBoxStyle.backgroundOpen =
            StyleFactory.createButton(StyleFactory.SELECTED, StyleFactory.SOFT_YELLOW);

        selectBoxStyle.scrollStyle =
            new ScrollPane.ScrollPaneStyle();

        com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle listStyle =
            new com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle();

        listStyle.font =
            fontControl;

        listStyle.fontColorSelected =
            Color.WHITE;

        listStyle.fontColorUnselected =
            Color.WHITE;

        listStyle.selection =
            StyleFactory.createRoundedPanel(
                StyleFactory.SELECTED,
                StyleFactory.PLAYOFF_GOLD
            );

        listStyle.background =
            StyleFactory.createRoundedPanel(
                StyleFactory.SURFACE,
                StyleFactory.BORDER_SOFT
            );

        selectBoxStyle.listStyle =
            listStyle;

        skin.add(
            "default",
            selectBoxStyle
        );

        // ==============================
        // CAMPO DE TEXTO
        // ==============================

        TextField.TextFieldStyle textFieldStyle =
            new TextField.TextFieldStyle();

        textFieldStyle.font =
            fontControl;

        textFieldStyle.fontColor =
            Color.WHITE;

        textFieldStyle.messageFontColor =
            StyleFactory.TEXT_MUTED;

        textFieldStyle.background =
            StyleFactory.createButton(StyleFactory.SURFACE_RAISED, StyleFactory.DARK_GOLD);

        textFieldStyle.cursor =
            StyleFactory.createSolid(
                StyleFactory.SOFT_YELLOW
            );

        textFieldStyle.selection =
            StyleFactory.createSolid(
                StyleFactory.ACTION
            );

        skin.add(
            "default",
            textFieldStyle
        );

        // ==============================
        // CHECKBOX
        // ==============================

        CheckBox.CheckBoxStyle checkStyle =
            new CheckBox.CheckBoxStyle();

        checkStyle.font =
            fontRegular;

        checkStyle.checkboxOff =
            StyleFactory.createSolid(
                Color.GRAY
            );

        checkStyle.checkboxOn =
            StyleFactory.createSolid(
                StyleFactory.GOLD
            );
        checkStyle.checkboxOff.setMinWidth(20f);
        checkStyle.checkboxOff.setMinHeight(20f);
        checkStyle.checkboxOn.setMinWidth(20f);
        checkStyle.checkboxOn.setMinHeight(20f);

        skin.add(
            "default",
            checkStyle
        );
    }

    /** Estados iguais para todo botão; só o preenchimento de repouso muda. */
    private TextButton.TextButtonStyle createButtonStyle(BitmapFont font, Color fill, Color border) {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.up = StyleFactory.createButton(fill, border);
        style.over = StyleFactory.createButton(
            fill == StyleFactory.ACTION ? StyleFactory.DARK_GOLD : StyleFactory.SURFACE_ACTIVE,
            StyleFactory.SOFT_YELLOW);
        style.down = StyleFactory.createButton(StyleFactory.SELECTED, StyleFactory.GOLD);
        style.checked = StyleFactory.createButton(StyleFactory.ACTION, StyleFactory.GOLD);
        style.disabled = StyleFactory.createButton(StyleFactory.SURFACE, StyleFactory.BORDER_SUBTLE);
        for (Drawable drawable : new Drawable[] {style.up, style.over, style.down, style.checked, style.disabled}) {
            drawable.setMinWidth(150f);
            drawable.setMinHeight(48f);
        }
        style.font = font;
        return style;
    }

    /** Dá a mesma largura a todos os algarismos, para os números não dançarem nas colunas. */
    private static void alignDigits(BitmapFont font) {
        int width = 0;
        for (char digit = '0'; digit <= '9'; digit++) width = Math.max(width, font.getData().getGlyph(digit).xadvance);
        for (char digit = '0'; digit <= '9'; digit++) {
            BitmapFont.Glyph glyph = font.getData().getGlyph(digit);
            glyph.xoffset += (width - glyph.xadvance) / 2;
            glyph.xadvance = width;
            glyph.kerning = null;
        }
    }

    private BitmapFont generateFont(
        String path,
        int size
    ) {

        FreeTypeFontGenerator generator =
            new FreeTypeFontGenerator(
                Gdx.files.internal(path)
            );

        FreeTypeFontGenerator.FreeTypeFontParameter parameter =
            new FreeTypeFontGenerator.FreeTypeFontParameter();

        parameter.size = size;
        // Nomes internacionais e intervalos numéricos precisam dos mesmos
        // glifos em todas as telas, inclusive depois de carregar uma carreira.
        StringBuilder characters = new StringBuilder(FreeTypeFontGenerator.DEFAULT_CHARS);
        for (char ch = '\u0100'; ch <= '\u024F'; ch++) characters.append(ch);
        characters.append("–—‘’“”…•×−‹›");
        parameter.characters = characters.toString();

        // Textos são exibidos bem menores que o tamanho gerado: sem mipmaps os
        // traços finos quebravam e as letras pequenas ficavam ilegíveis.
        parameter.genMipMaps = true;
        parameter.minFilter = Texture.TextureFilter.MipMapLinearLinear;

        parameter.magFilter =
            Texture.TextureFilter.Linear;

        // Mantém nomes e valores legíveis sobre painéis translúcidos e fundos
        // com textura sem transformar a tipografia em um contorno pesado.
        parameter.borderWidth = 0.55f;
        parameter.borderColor = new Color(0.015f, 0.04f, 0.025f, 0.82f);
        parameter.shadowOffsetX = 1;
        parameter.shadowOffsetY = 1;
        parameter.shadowColor = new Color(0f, 0f, 0f, 0.58f);
        parameter.spaceY = 2;

        BitmapFont font =
            generator.generateFont(parameter);

        font.setUseIntegerPositions(false);
        alignDigits(font);
        SymbolGlyphs.addTo(font);

        generator.dispose();

        return font;
    }

    public void startPlayoffs() {
        playoffSimulator.startPlayoffs();
    }

    @Override
    public void setScreen(Screen screen) {

        Screen previous =
            getScreen();

        // Trocar o tema antes: a tela nova pode pedir seus próprios sons no show().
        audio.setMenuMusic(screen instanceof MenuScreen || screen instanceof ClubSelectionScreen);
        io.github.some_example_name.utils.Motion.screenOpened();
        syncCareerBook();
        super.setScreen(screen);
        screenTransitionAlpha = screen != null ? 0.72f : 0f;

        if (
            previous != null &&
                previous != screen
        ) {
            previous.dispose();
        }
    }

    @Override
    public void render() {
        super.render();
        io.github.some_example_name.utils.HoverScroll.update();
        io.github.some_example_name.utils.Motion.tick(Gdx.graphics.getDeltaTime());
        renderTransition();
        flushAutosave();
        careerToast.render(Gdx.graphics.getDeltaTime());
        sessionOverlay.render();
        audio.update(Gdx.graphics.getDeltaTime());
    }

    @Override
    public void pause() {
        super.pause();
        audio.suspend();
    }

    @Override
    public void resume() {
        super.resume();
        audio.resume();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        careerToast.resize(width, height);
        sessionOverlay.resize(width, height);
    }

    private void renderTransition() {
        if (transitionRenderer == null || screenTransitionAlpha <= 0f) {
            return;
        }

        screenTransitionAlpha = Math.max(
            0f,
            screenTransitionAlpha - Gdx.graphics.getDeltaTime() / SCREEN_TRANSITION_DURATION
        );

        Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(
            com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA,
            com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA
        );
        transitionProjection.setToOrtho2D(
            0f,
            0f,
            Gdx.graphics.getWidth(),
            Gdx.graphics.getHeight()
        );
        transitionRenderer.setProjectionMatrix(transitionProjection);
        transitionRenderer.begin(ShapeRenderer.ShapeType.Filled);
        transitionRenderer.setColor(0.015f, 0.07f, 0.045f, screenTransitionAlpha);
        transitionRenderer.rect(0f, 0f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        transitionRenderer.end();
        Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
    }

    @Override
    public void dispose() {

        super.dispose();

        if (getScreen() != null) {
            getScreen().dispose();
            screen = null;
        }

        audio.dispose();
        careerToast.dispose();
        sessionOverlay.dispose();
        NavigationDrawer.disposeIcons();
        CareerOverlay.disposeAssets();
        IconTextButton.dispose();
        io.github.some_example_name.utils.PortraitGallery.dispose();
        io.github.some_example_name.world.PhotoLibrary.dispose();

        if (transitionRenderer != null) {
            transitionRenderer.dispose();
        }

        if (skin != null) {
            // A mesma fonte regular também está registrada sob este alias.
            skin.remove("font-label", BitmapFont.class);
            skin.dispose();
        }

        io.github.some_example_name.utils.ClubCrest.disposeAll();
        io.github.some_example_name.world.StadiumBackdrop.disposeShared();
        StyleFactory.disposeGenerated();
    }
}
