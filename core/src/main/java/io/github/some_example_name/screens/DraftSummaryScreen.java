package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftSelection;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Fechamento do evento anual: apresenta os novatos do clube e as primeiras escolhas da noite. */
public class DraftSummaryScreen implements Screen {
    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Map<String, Texture> textures = new HashMap<>();

    public DraftSummaryScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() { Gdx.input.setInputProcessor(stage); refresh(); }

    private void refresh() {
        stage.clear();
        List<DraftSelection> all = new ArrayList<>(game.league.getDraftSelections()), rookies = new ArrayList<>();
        all.sort(Comparator.comparingInt((DraftSelection selection) -> selection.getPick().getProjectedOverallPosition()));
        for (DraftSelection selection : all) if (selection.getPick().getCurrentOwner() == club) rookies.add(selection);

        Table page = new Table();
        page.setFillParent(true);
        page.background(game.background);
        page.pad(ScreenUI.PAGE_TOP, 28f, 18f, 28f);
        stage.addActor(page);
        page.add(ScreenUI.createHeader(game.skin, "DRAFT COMPLETO", "CLASSE DE " + (game.league.getCurrentSeason() + 1))).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(12f).row();
        Table body = new Table();
        body.add(rookiePanel(rookies)).grow().minWidth(0f).padRight(14f);
        body.add(firstPicks(all)).width(520f).growY();
        page.add(body).grow().minHeight(0f).padBottom(12f).row();

        Table actions = new Table();
        action(actions, ScreenUI.createSecondaryButton(game.skin, "VOLTAR À OFF SEASON"), () -> game.setScreen(new OffSeasonScreen(game, club)), 300f);
        action(actions, ScreenUI.createSecondaryButton(game.skin, "VER DRAFT COMPLETO"), () -> game.setScreen(new DraftBoardScreen(game, club, game.draftScoutManager)), 300f);
        actions.add().expandX();
        action(actions, ScreenUI.createPrimaryButton(game.skin, game.league.getFinalHostCity() == null ? "CONTINUAR PARA O SORTEIO" : "VER SORTEIO DA FINAL"),
            () -> game.setScreen(new FinalHostDrawScreen(game, club)), 420f);
        page.add(actions).growX().height(54f);
    }

    private Table rookiePanel(List<DraftSelection> rookies) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table heading = new Table();
        heading.add(crest(club)).size(64f).padRight(14f);
        Table title = new Table();
        title.add(text("NOVATOS DO " + club.getName().toUpperCase(Locale.ROOT), "font-title", .78f, StyleFactory.TEXT_PRIMARY, Align.left)).left().row();
        title.add(text(rookies.isEmpty() ? "Sua franquia não fez escolhas neste Draft." : rookies.size() == 1 ? "1 escolha nesta classe" : rookies.size() + " escolhas nesta classe",
            "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.left)).left();
        heading.add(title).left().expandX();
        if (!rookies.isEmpty()) {
            Table grade = ScreenUI.createSubtlePanel();
            grade.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
            grade.add(text("NOTA DA CLASSE", "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_SECONDARY, Align.center)).padRight(14f);
            grade.add(text(grade(rookies), "font-title", 1f, StyleFactory.GOLD, Align.center));
            heading.add(grade).width(230f).height(68f);
        }
        panel.add(heading).growX().padBottom(14f).row();

        if (rookies.isEmpty()) {
            Label hint = text("Procure reforços entre os jogadores livres ou negocie escolhas do próximo ano.", "default", ScreenUI.TEXT_VALUE, StyleFactory.TEXT_SECONDARY, Align.center);
            panel.add(hint).expand().center();
            return panel;
        }
        Table cards = new Table();
        cards.top().left();
        int columns = rookies.size() <= 2 ? rookies.size() : 3;
        for (int index = 0; index < rookies.size(); index++) {
            Table card = rookieCard(rookies.get(index));
            Motion.reveal(card, .1f + index * .12f);
            cards.add(card).growX().uniformX().maxWidth(420f).height(rookies.size() <= 3 ? 620f : 400f).space(12f);
            if ((index + 1) % columns == 0) cards.row();
        }
        ScrollPane scroll = new ScrollPane(cards, game.skin);
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(true);
        panel.add(scroll).grow().minHeight(0f);
        return panel;
    }

    private Table rookieCard(DraftSelection selection) {
        Player player = selection.getPlayer();
        int pick = selection.getPick().getProjectedOverallPosition(), rank = bigBoardRank(player);
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.DARK_GOLD));
        card.pad(14f, 18f, 16f, 18f);
        Table top = new Table();
        top.add(text("#" + pick, "font-title", 1f, StyleFactory.GOLD, Align.left)).left().expandX();
        top.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(58f).height(28f);
        card.add(top).growX().row();
        Image shirt = new Image(ClubUniformAssets.drawable(textures.computeIfAbsent(ClubUniformAssets.forClub(club), ClubUniformAssets::load)));
        shirt.setScaling(Scaling.fit);
        card.add(shirt).grow().minHeight(0f).row();
        Label name = text(player.getName().toUpperCase(Locale.ROOT), "font-title", .68f, StyleFactory.TEXT_PRIMARY, Align.center);
        name.setEllipsis(true);
        card.add(name).growX().minWidth(0f).padTop(6f).row();
        card.add(text(player.getAge() + " anos  •  " + player.getNationality(), "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_SECONDARY, Align.center)).padBottom(10f).row();
        Table numbers = new Table();
        numbers.add(ScreenUI.createStatusBox(game.skin, "OVR", String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW)).growX().uniformX().height(66f).padRight(6f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "POT", String.valueOf(player.getPotential()), ScreenUI.SUCCESS)).growX().uniformX().height(66f).padRight(6f);
        numbers.add(ScreenUI.createStatusBox(game.skin, "BIG BOARD", rank == 0 ? "-" : "#" + rank, StyleFactory.TEXT_PRIMARY)).growX().uniformX().height(66f);
        card.add(numbers).growX().row();
        card.add(text(io.github.some_example_name.model.League.rookieContractYears(selection.getPick()) + " anos de contrato  •  " + Money.format(player.getAnnualSalary()) + " por ano", "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.center)).padTop(8f);
        return card;
    }

    private Table firstPicks(List<DraftSelection> all) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "PRIMEIRAS ESCOLHAS DA NOITE")).left().padBottom(8f).row();
        for (int index = 0; index < Math.min(12, all.size()); index++) {
            DraftSelection selection = all.get(index);
            Club owner = selection.getPick().getCurrentOwner();
            Table row = ScreenUI.createRow(index);
            if (owner == club) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
            row.add(text(String.valueOf(selection.getPick().getProjectedOverallPosition()), "font-heading", .72f, StyleFactory.GOLD, Align.center)).width(42f);
            row.add(crest(owner)).size(38f).padRight(10f);
            Table copy = new Table();
            copy.left();
            Label name = text(selection.getPlayer().getName(), "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            copy.add(name).growX().minWidth(0f).left().row();
            copy.add(text(owner.getName(), "default", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.left)).left();
            row.add(copy).growX().minWidth(0f);
            String position = selection.getPlayer().getPosition();
            row.add(ScreenUI.createBadge(game.skin, position, StyleFactory.getPositionColor(position))).width(52f).height(25f).padLeft(8f);
            panel.add(row).growX().height(56f).padBottom(3f).row();
        }
        return panel;
    }

    /** Posição na classe; zero quando a classe já foi trocada pela do ano seguinte. */
    private int bigBoardRank(Player player) {
        List<Player> ranked = new ArrayList<>(game.draftClass);
        ranked.sort(Comparator.comparingInt((Player prospect) -> prospect.getOverall() + prospect.getPotential() / 3).reversed());
        return ranked.indexOf(player) + 1;
    }

    private static String grade(List<DraftSelection> rookies) {
        double score = 0;
        for (DraftSelection selection : rookies) score += selection.getPlayer().getOverall() + selection.getPlayer().getPotential();
        score /= rookies.size() * 2d;
        return score >= 85 ? "A" : score >= 78 ? "B" : score >= 70 ? "C" : "D";
    }

    private Image crest(Club owner) {
        String path = owner.getLogoPath();
        if (path == null || !Gdx.files.internal(path).exists()) path = "logo.png";
        Image image = new Image(new TextureRegionDrawable(textures.computeIfAbsent(path, ClubLogoAssets::load)));
        image.setScaling(Scaling.fit);
        return image;
    }

    private Label text(String value, String style, float scale, Color color, int align) {
        Label label = new Label(value, game.skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(align);
        return label;
    }

    private void action(Table table, TextButton button, Runnable run, float width) {
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { run.run(); }
        });
        table.add(button).width(width).height(50f).padRight(10f);
    }

    @Override public void render(float delta) { Gdx.gl.glClearColor(0f, 0f, 0f, 1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); stage.act(delta); stage.draw(); }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }
    @Override public void dispose() {
        stage.dispose();
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
    }
}
