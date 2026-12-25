package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.FinalHostCityCatalog;
import io.github.some_example_name.model.FinalHostCityCatalog.Candidate;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.ConfettiBurst;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StageLights;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.world.StadiumBackdrop;
import io.github.some_example_name.world.StadiumScene;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cerimônia da escolha da cidade-sede, logo após o Draft: as seis candidatas sobem ao palco, saem uma a
 * uma até sobrarem duas e a câmera voa para o estádio da vencedora.
 */
public class FinalHostDrawScreen implements Screen {
    private static final Locale BRAZIL = new Locale("pt", "BR");
    /** Tempo de cada saída e o suspense final, com as duas últimas em cena. */
    private static final float FIRST_EXIT = 1.5f, EXIT_EVERY = 1.25f, LAST_PAUSE = 2.6f;

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Map<String, Texture> cityTextures = new LinkedHashMap<>();
    private final List<Table> cityCards = new ArrayList<>();
    private final List<Candidate> candidates;
    private final Texture bowlTexture;
    private final StadiumBackdrop backdrop = new StadiumBackdrop();
    private final List<Integer> exits = new ArrayList<>();
    private StageLights lights;
    private Label drawTitle, drawStatus;
    private Actor blackout;
    private boolean drawing;
    private int spotlight = -1, gone;
    private float time, nextSpot, nextExit;

    public FinalHostDrawScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
        this.bowlTexture = loadTexture("final-host/draw-bowl.png");
        this.candidates = FinalHostCityCatalog.candidates(game.league);
        for (Candidate candidate : candidates) texture(candidate.imagePath);
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refresh();
    }

    private boolean complete() { return !drawing && game.league.getFinalHostCity() != null; }

    private void refresh() {
        stage.clear();
        cityCards.clear();
        boolean complete = complete();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        if (complete) root.add(hostStadium());
        else root.add(ceremonyHall());
        lights = new StageLights();
        if (!complete) root.add(lights);
        Table page = ScreenUI.createPage(true);
        page.setFillParent(true);
        page.add(ScreenUI.createHeader(game.skin, "SORTEIO DA CIDADE DA FINAL", "WFL  •  TEMPORADA " + (game.league.getCurrentSeason() + 1)))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(12f).row();
        if (complete) page.add(createResult()).grow().minHeight(0f);
        else page.add(createCeremony()).grow().minHeight(0f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "OFF SEASON");
    }

    // ---------------------------------------------------------------- cerimônia

    /** O salão do sorteio, escurecido por cima para as cidades ganharem a luz. */
    private Stack ceremonyHall() {
        Image artwork = new Image(new TextureRegionDrawable(bowlTexture));
        artwork.setScaling(Scaling.fill);
        Stack hall = new Stack();
        hall.add(artwork);
        Color shade = new Color(StyleFactory.BACKDROP_EDGE);
        shade.a = .62f;
        hall.add(new Image(StyleFactory.createSolid(shade)));
        blackout = new Image(StyleFactory.createSolid(new Color(0f, 0f, 0f, .55f)));
        blackout.getColor().a = 0f;
        hall.add(blackout);
        return hall;
    }

    private Table createCeremony() {
        Table content = new Table();
        content.setName("final-host-hero");
        drawTitle = new Label("UM SÓ JOGO. UM MUNDO ASSISTINDO.", game.skin, "font-title");
        drawTitle.setFontScale(1.15f);
        drawTitle.setColor(Color.WHITE);
        drawTitle.setAlignment(Align.center);
        content.add(drawTitle).growX().minWidth(0f).padTop(8f).row();
        drawStatus = text(candidates.size() + " cidades querem receber a grande final de " + (game.league.getCurrentSeason() + 1) + ".",
            ScreenUI.TEXT_HEADING, StyleFactory.SOFT_YELLOW, Align.center);
        content.add(drawStatus).growX().minWidth(0f).padBottom(14f).row();

        Table grid = new Table();
        for (int index = 0; index < candidates.size(); index++) {
            Table card = createCityCard(candidates.get(index), index);
            if (!drawing) Motion.reveal(card, .15f + index * .12f);
            grid.add(card).grow().uniform().minWidth(0f).minHeight(0f).pad(8f);
            if (index % 3 == 2) grid.row();
        }
        content.add(grid).grow().minHeight(0f).row();

        TextButton draw = ScreenUI.createPrimaryButton(game.skin, "REALIZAR SORTEIO");
        draw.setName("final-host-draw-button");
        draw.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        draw.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (drawing) finishDraw();
                else {
                    startDraw();
                    if (drawing) draw.setText("PULAR PARA O RESULTADO");
                }
            }
        });
        KeyboardShortcuts.bind(stage, Input.Keys.SPACE, draw);
        content.add(draw).width(520f).height(60f).padTop(12f).row();
        Label rules = ScreenUI.createSubtitle(game.skin,
            "As candidatas são as cidades de clubes com os estádios mais preparados: capacidade, conservação e reputação.");
        rules.setColor(StyleFactory.CREME_AGED);
        content.add(rules).padTop(8f);
        return content;
    }

    /** Cartão-postal da cidade: a foto inteira, com o nome e o estádio em uma tarja. */
    private Table createCityCard(Candidate candidate, int index) {
        Table card = new Table();
        card.setName("final-host-city-" + index);
        card.setTransform(true);
        card.background(cardBackground(false));
        card.pad(5f);
        Stack postcard = new Stack();
        Image city = new Image(new TextureRegionDrawable(texture(candidate.imagePath)));
        city.setScaling(Scaling.fill);
        Container<Image> framed = new Container<>(city).fill();
        framed.setClip(true);
        framed.minSize(0f);
        postcard.add(framed);

        Table over = new Table();
        over.bottom();
        Table strip = new Table();
        strip.background(StyleFactory.createSolid(new Color(.02f, .045f, .035f, .88f)));
        strip.pad(8f, 14f, 8f, 14f);
        Club owner = owner(candidate);
        if (owner != null) strip.add(new ClubCrest(owner)).size(70f).padRight(14f);
        Table copy = new Table();
        copy.left();
        copy.add(ExpansionStage.title(game.skin, candidate.displayName, ScreenUI.TEXT_HEADING, Color.WHITE)).growX().minWidth(0f).row();
        copy.add(text(candidate.country, ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        copy.add(text(candidate.venue + "  •  " + number(candidate.capacity), ScreenUI.TEXT_CAPTION, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f).padTop(3f);
        strip.add(copy).growX().minWidth(0f);
        over.add(strip).growX();
        postcard.add(over);
        card.add(postcard).grow().minHeight(0f).minWidth(0f);
        cityCards.add(card);
        return card;
    }

    private static com.badlogic.gdx.scenes.scene2d.utils.Drawable cardBackground(boolean lit) {
        return StyleFactory.createRoundedPanel(lit ? StyleFactory.GOLD : StyleFactory.SURFACE_DEEP, lit ? StyleFactory.SOFT_YELLOW : StyleFactory.BORDER_STRONG);
    }

    private void startDraw() {
        if (drawing || game.league.getFinalHostCity() != null) return;
        // O resultado é definido e salvo antes do suspense: fechar o jogo no meio não muda a cidade.
        drawing = true;
        game.league.drawFinalHostCity();
        game.requestAutosave();
        int winner = winnerIndex();
        if (!Motion.isEnabled() || winner < 0) { finishDraw(); return; }
        exits.clear();
        for (int index = 0; index < cityCards.size(); index++) if (index != winner) exits.add(index);
        // A ordem de saída vem da temporada, então nunca denuncia a vencedora pela posição.
        java.util.Collections.shuffle(exits, new java.util.Random(game.league.getCurrentSeason() * 31L + 7L));
        gone = 0;
        time = nextSpot = 0f;
        nextExit = FIRST_EXIT;
        blackout.addAction(Actions.fadeIn(.8f));
        for (Table card : cityCards) Motion.finish(card);
        Motion.play(game, GameAudio.Cue.CHANCE);
        say("A BOLA ESTÁ GIRANDO", "Seis cidades. Uma escolha.");
    }

    private int winnerIndex() {
        for (int index = 0; index < candidates.size(); index++)
            if (candidates.get(index).name.equalsIgnoreCase(game.league.getFinalHostCity())) return index;
        return -1;
    }

    private void say(String title, String status) {
        drawTitle.setText(title);
        drawStatus.setText(status);
        for (Label label : new Label[]{drawTitle, drawStatus}) {
            label.clearActions();
            label.getColor().a = 0f;
            label.addAction(Actions.fadeIn(.25f));
        }
    }

    /** O refletor passeia entre as que restam, cada vez mais devagar, e uma cidade sai de cena por vez. */
    private void advanceDraw(float delta) {
        time += Math.min(delta, .1f);
        int left = cityCards.size() - gone;
        if (time >= nextSpot) {
            light(nextStanding(spotlight));
            nextSpot = time + (left == 2 ? .16f + .22f * Math.max(0f, 1f - (nextExit - time) / LAST_PAUSE) : .11f);
        }
        if (time < nextExit) return;
        if (left <= 2) { finishDraw(); return; }
        dismiss(exits.get(gone++));
        left--;
        nextExit = time + (left == 2 ? LAST_PAUSE : EXIT_EVERY);
        if (left > 2) say("RESTAM " + left + " CIDADES", candidates.get(exits.get(gone - 1)).displayName + " está fora.");
        else {
            StringBuilder last = new StringBuilder();
            for (int index = 0; index < candidates.size(); index++)
                if (!isOut(index)) last.append(last.length() == 0 ? "" : " OU ").append(candidates.get(index).displayName);
            say(last + "?", "Falta um nome para a grande final.");
            Motion.play(game, GameAudio.Cue.CHANCE);
        }
    }

    private boolean isOut(int index) { return exits.subList(0, gone).contains(index); }

    private int nextStanding(int from) {
        int index = from;
        do index = (index + 1) % cityCards.size(); while (isOut(index));
        return index;
    }

    private void light(int index) {
        spotlight = index;
        for (int card = 0; card < cityCards.size(); card++) if (!isOut(card)) cityCards.get(card).setBackground(cardBackground(card == index));
        Table card = cityCards.get(index);
        com.badlogic.gdx.math.Vector2 center = card.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(card.getWidth() / 2f, card.getHeight() / 2f));
        lights.aim(center.x / Math.max(1f, stage.getWidth()), center.y / Math.max(1f, stage.getHeight()));
    }

    private void dismiss(int index) {
        Table card = cityCards.get(index);
        card.setOrigin(Align.center);
        card.setBackground(cardBackground(false));
        card.clearActions();
        card.addAction(Actions.parallel(Actions.alpha(.13f, .45f), Actions.scaleTo(.90f, .90f, .45f, Interpolation.pow2In)));
        Motion.play(game, GameAudio.Cue.STAMP);
        if (spotlight == index) light(nextStanding(index));
    }

    private void finishDraw() {
        if (complete()) return;
        game.league.drawFinalHostCity();
        game.requestAutosave();
        boolean ceremony = drawing;
        drawing = false;
        refresh();
        if (ceremony) celebrate();
    }

    // ---------------------------------------------------------------- resultado

    /** O estádio do clube da cidade, à noite; sem ele, a foto da cidade ocupa o fundo. */
    private Actor hostStadium() {
        Candidate winner = game.league.getFinalHostCandidate();
        Club owner = owner(winner);
        if (owner == null || backdrop.isBroken()) {
            Image picture = new Image(new TextureRegionDrawable(winner == null ? bowlTexture : texture(winner.imagePath)));
            picture.setScaling(Scaling.fill);
            Color shade = new Color(StyleFactory.BACKDROP_EDGE);
            shade.a = .45f;
            Stack framed = new Stack();
            framed.add(picture);
            framed.add(new Image(StyleFactory.createSolid(shade)));
            return framed;
        }
        backdrop.stadium(StadiumScene.Spec.of(owner, game.league.getCurrentSeason() + 1), 1f, true)
            .dim(.06f, .92f).shadeLeft(.60f).pace(.7f, 2.4f)
            .shot(-70f, 58f, 1.25f, .12f, .02f).cut().shot(24f, 40f, .92f, .10f, .07f);
        return backdrop;
    }

    private Table createResult() {
        Candidate winner = game.league.getFinalHostCandidate();
        Club owner = owner(winner);
        int season = game.league.getCurrentSeason() + 1;
        Color accent = owner == null ? StyleFactory.GOLD : ClubColors.of(owner).accent;
        Table content = new Table();
        content.setName("final-host-hero");
        content.pad(10f, 20f, 0f, 10f);

        Table copy = new Table();
        copy.left();
        Table chip = new Table();
        chip.background(StyleFactory.createRoundedPanel(new Color(.02f, .05f, .04f, .86f), StyleFactory.GOLD));
        chip.add(text("★  A GRANDE FINAL DE " + season + " SERÁ EM", ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left)).pad(6f, 16f, 6f, 16f);
        copy.add(chip).left().row();
        Label city = new Label(winner == null ? FinalHostCityCatalog.displayName(game.league.getFinalHostCity()) : winner.displayName, game.skin, "font-title");
        city.setName("final-host-winner");
        city.setFontScale(2.1f);
        city.setColor(Color.WHITE);
        city.setWrap(true);
        copy.add(city).growX().minWidth(0f).padTop(4f).row();
        copy.add(text(winner == null ? "Sede preservada de uma carreira anterior" : winner.country.toUpperCase(BRAZIL), ScreenUI.TEXT_SUBTITLE, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f);
        content.add(copy).growX().minWidth(0f).top().expandY().padTop(40f);
        if (owner != null) content.add(new ClubCrest(owner).glow(new Color(accent.r, accent.g, accent.b, .45f))).size(330f).top().padTop(30f).padRight(30f);
        content.row();

        Table facts = new Table();
        if (winner != null) {
            Image picture = new Image(new TextureRegionDrawable(texture(winner.imagePath)));
            picture.setScaling(Scaling.fill);
            Container<Image> framed = new Container<>(picture).fill();
            framed.setClip(true);
            framed.minSize(0f);
            Table postcard = new Table();
            postcard.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.GOLD));
            postcard.pad(5f);
            postcard.add(framed).grow();
            facts.add(postcard).width(330f).height(190f).padRight(14f);
            facts.add(fact("PALCO", winner.venue, owner == null ? "" : "Casa do " + owner.getName())).grow().uniformX().minWidth(0f).height(190f).padRight(14f);
            facts.add(fact("CAPACIDADE", number(winner.capacity), "lugares para ver o campeão")).grow().uniformX().minWidth(0f).height(190f).padRight(14f);
        }
        facts.add(fact("DATA", "20 DE DEZEMBRO", "Jogo único, em " + season)).grow().uniformX().minWidth(0f).height(190f);
        content.add(facts).colspan(2).growX().padBottom(16f).row();

        TextButton leave = ScreenUI.createPrimaryButton(game.skin, "CONTINUAR NA OFF SEASON");
        leave.setName("final-host-draw-button");
        leave.getLabel().setFontScale(ScreenUI.TEXT_VALUE);
        leave.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { game.setScreen(new OffSeasonScreen(game, club)); }
        });
        content.add(leave).colspan(2).width(520f).height(60f).padBottom(6f);
        return content;
    }

    private Table fact(String title, String value, String detail) {
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(new Color(.04f, .08f, .06f, .88f), StyleFactory.BORDER_STRONG));
        card.pad(12f, 20f, 12f, 20f);
        card.add(text(title, ScreenUI.TEXT_BODY, StyleFactory.SOFT_YELLOW, Align.left)).growX().minWidth(0f).row();
        Label main = new Label(value, game.skin, "font-title");
        main.setFontScale(value.length() > 16 ? ScreenUI.TEXT_VALUE : ScreenUI.TEXT_SUBTITLE);
        main.setColor(Color.WHITE);
        main.setWrap(true);
        card.add(main).growX().minWidth(0f).padTop(4f).padBottom(4f).row();
        card.add(text(detail, ScreenUI.TEXT_BODY, StyleFactory.CREME_AGED, Align.left)).growX().minWidth(0f);
        return card;
    }

    /** Um clarão, a cidade carimbada na tela e papel picado nas cores do estádio. */
    private void celebrate() {
        if (!Motion.isEnabled()) return;
        Actor city = stage.getRoot().findActor("final-host-winner");
        Motion.reveal(city, .35f);
        Motion.play(game, GameAudio.Cue.GOAL);
        Image flash = new Image(StyleFactory.createSolid(Color.WHITE));
        flash.setFillParent(true);
        flash.setTouchable(Touchable.disabled);
        flash.getColor().a = .75f;
        flash.addAction(Actions.sequence(Actions.fadeOut(.7f, Interpolation.pow2Out), Actions.removeActor()));
        stage.addActor(flash);
        Club owner = owner(game.league.getFinalHostCandidate());
        Color first = owner == null ? StyleFactory.GOLD : ClubColors.of(owner).accent;
        ConfettiBurst confetti = new ConfettiBurst(130, stage.getWidth() * .78f, StyleFactory.GOLD, first, Color.WHITE);
        confetti.setPosition(stage.getWidth() * .19f, stage.getHeight() * .18f);
        confetti.setTouchable(Touchable.disabled);
        stage.addActor(confetti);
    }

    // ---------------------------------------------------------------- apoio

    private Club owner(Candidate candidate) {
        if (candidate == null) return null;
        for (Club other : game.league.getClubs()) if (other.getName().equalsIgnoreCase(candidate.clubName)) return other;
        return null;
    }

    private Label text(String value, float scale, Color color, int align) { return ExpansionStage.text(game.skin, value, scale, color, align); }

    private static String number(int value) { return NumberFormat.getIntegerInstance(BRAZIL).format(value); }

    private Texture texture(String path) {
        Texture texture = cityTextures.get(path);
        if (texture == null) cityTextures.put(path, texture = loadTexture(path));
        return texture;
    }

    private static Texture loadTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    @Override public void render(float delta) {
        if (drawing) advanceDraw(delta);
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override public void dispose() {
        stage.dispose();
        backdrop.dispose();
        bowlTexture.dispose();
        for (Texture texture : cityTextures.values()) texture.dispose();
    }
}
