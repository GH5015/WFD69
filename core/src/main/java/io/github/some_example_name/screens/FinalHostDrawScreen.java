package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.Timer;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FinalHostCityCatalog;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Cerimônia da escolha da cidade-sede, realizada imediatamente após o Draft. */
public class FinalHostDrawScreen implements Screen {
    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Map<String, Texture> cityTextures = new LinkedHashMap<>();
    private final List<Table> cityCards = new ArrayList<>();
    private final List<FinalHostCityCatalog.Candidate> candidates;
    private final Texture bowlTexture;
    private Timer.Task drawTask;
    private TextButton drawButton;
    private Label drawStatus;
    private int activeCandidate = -1;
    private int drawTicks;
    private boolean drawing;

    public FinalHostDrawScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        this.bowlTexture = loadTexture("final-host/draw-bowl.png");
        this.candidates = FinalHostCityCatalog.candidates(game.league);
        for (FinalHostCityCatalog.Candidate candidate : candidates) {
            if (!cityTextures.containsKey(candidate.imagePath))
                cityTextures.put(candidate.imagePath, loadTexture(candidate.imagePath));
        }
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refresh();
    }

    private void refresh() {
        stage.clear();
        cityCards.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));
        Image shade = new Image(StyleFactory.createSolid(new Color(.005f, .025f, .018f, .78f)));
        shade.setFillParent(true);
        root.add(shade);

        Table page = ScreenUI.createPage(true);
        page.setFillParent(true);
        page.padTop(18f);
        page.padBottom(18f);
        page.add(createHeader()).growX().height(92f).padBottom(10f).row();
        page.add(createPhaseRail()).growX().height(62f).padBottom(10f).row();
        Table main = new Table();
        main.add(createHero()).width(840f).growY().padRight(12f);
        main.add(createCandidatePanel()).grow().minWidth(0f);
        page.add(main).grow().minHeight(0f).padBottom(10f).row();
        page.add(createInformationRow()).growX().height(134f).padBottom(10f).row();
        page.add(createFooter()).growX().height(76f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "OFF SEASON", true);
    }

    private Table createHeader() {
        Table header = new Table();
        header.background(StyleFactory.createRoundedPanel(Color.valueOf("061711F5"), StyleFactory.GOLD));
        header.pad(8f, 28f, 8f, 28f);
        Table copy = new Table();
        copy.left();
        Label title = new Label("SORTEIO DA CIDADE DA FINAL", game.skin, "font-title");
        title.setFontScale(1.15f);
        title.setColor(StyleFactory.SOFT_YELLOW);
        copy.add(title).left().row();
        Label subtitle = ScreenUI.createSubtitle(game.skin,
            "WORLD FOOTBALL LEAGUE  •  TEMPORADA " + (game.league.getCurrentSeason() + 1));
        subtitle.setColor(StyleFactory.CREME_AGED);
        subtitle.setFontScale(.57f);
        copy.add(subtitle).left().padTop(2f);
        header.add(copy).growX().left();
        Label brand = new Label("◎\nWFL", game.skin, "font-bold");
        brand.setFontScale(.72f);
        brand.setColor(StyleFactory.SOFT_YELLOW);
        brand.setAlignment(Align.center);
        header.add(brand).width(130f).right();
        return header;
    }

    private Table createPhaseRail() {
        Table rail = new Table();
        rail.background(StyleFactory.createRoundedPanel(Color.valueOf("0B1B15F2"), Color.valueOf("30483B")));
        boolean complete = game.league.getFinalHostCity() != null;
        addPhase(rail, "1", "CIDADES CANDIDATAS", !drawing && !complete, true);
        addRailLine(rail, drawing || complete);
        addPhase(rail, "2", "SORTEIO", drawing, drawing || complete);
        addRailLine(rail, complete);
        addPhase(rail, "3", "RESULTADO", complete, complete);
        return rail;
    }

    private void addPhase(Table rail, String number, String text, boolean active, boolean reached) {
        Label badge = new Label(number, game.skin, "font-bold");
        badge.setAlignment(Align.center);
        badge.setFontScale(.55f);
        badge.setColor(active ? Color.valueOf("07120D") : StyleFactory.CREME_AGED);
        Table circle = new Table();
        circle.background(StyleFactory.createBadge(active ? StyleFactory.SOFT_YELLOW : Color.valueOf("4A5750")));
        circle.add(badge).size(33f);
        Label label = ScreenUI.createBoldValue(game.skin, text,
            active ? StyleFactory.SOFT_YELLOW : reached ? StyleFactory.CREME_AGED : StyleFactory.TEXT_MUTED, Align.left);
        label.setFontScale(.49f);
        rail.add(circle).size(38f).padRight(9f);
        rail.add(label).width(215f).left();
    }

    private void addRailLine(Table rail, boolean reached) {
        Image line = new Image(StyleFactory.createSolid(reached ? StyleFactory.DARK_GOLD : Color.valueOf("34443C")));
        rail.add(line).growX().height(2f).padLeft(8f).padRight(8f);
    }

    private Stack createHero() {
        Stack hero = new Stack();
        hero.setName("final-host-hero");
        Image artwork = new Image(new TextureRegionDrawable(bowlTexture));
        artwork.setScaling(Scaling.fit);
        hero.add(artwork);
        Table overlay = new Table();
        overlay.top().left();
        overlay.pad(28f);
        boolean complete = game.league.getFinalHostCity() != null;
        Label slogan = new Label(complete ? "A GRANDE FINAL\nJÁ TEM O SEU PALCO."
            : "UM SÓ JOGO.\nUM MUNDO ASSISTINDO.", game.skin, "font-bold");
        slogan.setColor(StyleFactory.SOFT_YELLOW);
        slogan.setFontScale(.62f);
        slogan.setAlignment(Align.left);
        overlay.add(slogan).left().row();
        drawStatus = new Label(heroStatusText(), game.skin, "font-title");
        drawStatus.setColor(complete ? Color.WHITE : StyleFactory.CREME_AGED);
        drawStatus.setFontScale(complete ? .78f : .58f);
        drawStatus.setAlignment(Align.center);
        drawStatus.setWrap(true);
        overlay.add().expandY().row();
        overlay.add(drawStatus).width(660f).height(112f).center().padBottom(32f);
        hero.add(overlay);
        return hero;
    }

    private String heroStatusText() {
        FinalHostCityCatalog.Candidate winner = game.league.getFinalHostCandidate();
        if (winner != null) return "FINAL EM " + winner.displayName;
        if (game.league.getFinalHostCity() != null) {
            return "FINAL EM " + FinalHostCityCatalog.displayName(game.league.getFinalHostCity());
        }
        return drawing && activeCandidate >= 0
            ? candidates.get(activeCandidate).displayName : candidates.size() + " CIDADES. UMA ESCOLHA.";
    }

    private Table createCandidatePanel() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.pad(15f);
        Label title = ScreenUI.createSectionTitle(game.skin, "CIDADES CANDIDATAS");
        title.setFontScale(.67f);
        panel.add(title).colspan(3).growX().left().height(42f).padBottom(7f).row();
        for (int index = 0; index < candidates.size(); index++) {
            panel.add(createCityCard(candidates.get(index), index)).grow().minWidth(0f).uniformX().uniformY()
                .padRight(index % 3 == 2 ? 0f : 9f).padBottom(index < 3 ? 9f : 0f);
            if (index % 3 == 2) panel.row();
        }
        return panel;
    }

    private Table createCityCard(FinalHostCityCatalog.Candidate candidate, int index) {
        boolean winner = candidate.name.equalsIgnoreCase(game.league.getFinalHostCity());
        boolean active = drawing && index == activeCandidate;
        Table card = new Table();
        card.setName("final-host-city-" + index);
        card.top();
        card.background(cityCardBackground(winner, active));
        card.pad(5f);
        Image city = new Image(new TextureRegionDrawable(cityTextures.get(candidate.imagePath)));
        city.setScaling(Scaling.fit);
        card.add(city).growX().height(132f).row();
        Label name = new Label(candidate.displayName, game.skin, "font-bold");
        name.setColor(winner || active ? StyleFactory.SOFT_YELLOW : Color.WHITE);
        name.setFontScale(candidate.displayName.length() > 12 ? .43f : .51f);
        name.setAlignment(Align.center);
        card.add(name).growX().height(27f).padTop(3f).row();
        Label country = ScreenUI.createSubtitle(game.skin,
            candidate.country.toUpperCase(Locale.ROOT) + "  •  " + ScreenUI.shorten(candidate.clubName, 18).toUpperCase(Locale.ROOT));
        country.setFontScale(.34f);
        country.setAlignment(Align.center);
        card.add(country).growX().height(20f).row();
        Label code = new Label(candidate.countryCode, game.skin, "font-bold");
        code.setFontScale(.36f);
        code.setColor(StyleFactory.CREME_AGED);
        code.setAlignment(Align.center);
        Table badge = new Table();
        badge.background(StyleFactory.createBadge(Color.valueOf("263C31")));
        badge.add(code).pad(2f, 8f, 2f, 8f);
        card.add(badge).height(22f).padTop(2f).padBottom(2f);
        cityCards.add(card);
        return card;
    }

    private com.badlogic.gdx.scenes.scene2d.utils.Drawable cityCardBackground(boolean winner, boolean active) {
        return StyleFactory.createRoundedPanel(
            winner ? Color.valueOf("26351B") : active ? Color.valueOf("302A15") : Color.valueOf("0D1B16"),
            winner || active ? StyleFactory.GOLD : Color.valueOf("3A5144"));
    }

    private Table createInformationRow() {
        Table row = new Table();
        row.add(informationPanel("●", "SOBRE O SORTEIO",
            "As candidatas vêm das cidades dos clubes ativos. Capacidade, condição do estádio e reputação definem as seis sedes mais preparadas."))
            .grow().uniformX().padRight(10f);
        row.add(informationPanel("✓", "CRITÉRIOS DAS SEDES",
            "Estádio para 70.000+ pessoas\nInfraestrutura internacional\nHistórico de grandes eventos\nSegurança e logística"))
            .grow().uniformX().padRight(10f);
        FinalHostCityCatalog.Candidate winner = game.league.getFinalHostCandidate();
        String finalInfo = winner == null && game.league.getFinalHostCity() == null
            ? "Jogo único\n20 de dezembro de " + (game.league.getCurrentSeason() + 1) + "\nSede definida por sorteio"
            : winner == null
                ? FinalHostCityCatalog.displayName(game.league.getFinalHostCity()) + "\nSede preservada de uma carreira anterior\n20 de dezembro de " + (game.league.getCurrentSeason() + 1)
                : winner.venue + "\n" + formatCapacity(winner.capacity) + " lugares\n20 de dezembro de " + (game.league.getCurrentSeason() + 1);
        row.add(informationPanel("★", "A GRANDE FINAL", finalInfo)).grow().uniformX();
        return row;
    }

    private Table informationPanel(String icon, String title, String body) {
        Table panel = ScreenUI.createPanel();
        panel.pad(12f, 18f, 12f, 18f);
        Label iconLabel = new Label(icon, game.skin, "font-bold");
        iconLabel.setColor(StyleFactory.SOFT_YELLOW);
        iconLabel.setFontScale(.64f);
        panel.add(iconLabel).width(42f).top().padRight(8f);
        Table copy = new Table();
        copy.left().top();
        Label heading = ScreenUI.createSectionTitle(game.skin, title);
        heading.setFontScale(.57f);
        copy.add(heading).growX().left().padBottom(5f).row();
        Label description = ScreenUI.createSubtitle(game.skin, body);
        description.setColor(StyleFactory.CREME_AGED);
        description.setFontScale(.43f);
        description.setWrap(true);
        description.setAlignment(Align.topLeft);
        copy.add(description).grow();
        panel.add(copy).grow();
        return panel;
    }

    private Table createFooter() {
        Table footer = new Table();
        drawButton = ScreenUI.createPrimaryButton(game.skin,
            game.league.getFinalHostCity() == null ? "REALIZAR SORTEIO" : "CONTINUAR NA OFF SEASON");
        drawButton.setName("final-host-draw-button");
        drawButton.getLabel().setFontScale(.62f);
        drawButton.setDisabled(drawing);
        drawButton.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (drawing) return;
                if (game.league.getFinalHostCity() == null) startDraw();
                else game.setScreen(new OffSeasonScreen(game, club));
            }
        });
        footer.add(drawButton).width(620f).height(60f).center().row();
        Label motto = ScreenUI.createSubtitle(game.skin, "QUE O FUTEBOL ESCOLHA O SEU PALCO");
        motto.setFontScale(.40f);
        motto.setColor(StyleFactory.SOFT_YELLOW);
        footer.add(motto).center().padTop(2f);
        return footer;
    }

    private void startDraw() {
        if (drawing || game.league.getFinalHostCity() != null) return;
        drawing = true;
        drawTicks = 0;
        drawButton.setDisabled(true);
        drawButton.setText("SORTEANDO...");
        drawTask = new Timer.Task() {
            @Override public void run() {
                activeCandidate = (activeCandidate + 1 + drawTicks % 3) % cityCards.size();
                drawTicks++;
                updateDrawVisuals();
                if (drawTicks >= 24) finishDraw();
            }
        };
        Timer.schedule(drawTask, .08f, .085f);
    }

    private void updateDrawVisuals() {
        for (int index = 0; index < cityCards.size(); index++) {
            Table card = cityCards.get(index);
            card.setBackground(cityCardBackground(false, index == activeCandidate));
            card.clearActions();
            if (index == activeCandidate) {
                card.setTransform(true);
                card.setOrigin(Align.center);
                card.setScale(.985f);
                card.addAction(Actions.sequence(
                    Actions.scaleTo(1.025f, 1.025f, .05f, Interpolation.sineOut),
                    Actions.scaleTo(1f, 1f, .07f, Interpolation.sine)));
            }
        }
        if (drawStatus != null && activeCandidate >= 0) {
            drawStatus.setText(candidates.get(activeCandidate).displayName);
            drawStatus.clearActions();
            drawStatus.getColor().a = .35f;
            drawStatus.addAction(Actions.fadeIn(.06f));
        }
    }

    private void finishDraw() {
        if (!drawing && game.league.getFinalHostCity() != null) return;
        if (drawTask != null) {
            drawTask.cancel();
            drawTask = null;
        }
        game.league.drawFinalHostCity();
        game.requestAutosave();
        drawing = false;
        activeCandidate = -1;
        refresh();
    }

    private String formatCapacity(int capacity) {
        return NumberFormat.getIntegerInstance(new Locale("pt", "BR")).format(capacity);
    }

    private Texture loadTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { if (drawTask != null) drawTask.cancel(); }
    @Override public void dispose() {
        if (drawTask != null) drawTask.cancel();
        stage.dispose();
        bowlTexture.dispose();
        for (Texture texture : cityTextures.values()) texture.dispose();
    }
}
