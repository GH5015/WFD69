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
import com.badlogic.gdx.scenes.scene2d.actions.SequenceAction;
import com.badlogic.gdx.scenes.scene2d.ui.Container;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.AwardCategory;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.ClubUniformAssets;
import io.github.some_example_name.utils.ConfettiBurst;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.KeyboardShortcuts;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StageLights;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Noite de gala exibida entre o resumo da temporada e as aposentadorias. Cada prêmio tem
 * finalistas, suspense e vencedor; tudo já está decidido no histórico, a tela só revela.
 */
public class WflAwardsScreen implements Screen {
    private static final AwardCategory[] CATEGORIES = AwardCategory.values();
    private static final int OPENING = -1;
    private static final int TEAM = CATEGORIES.length;
    private static final int RECAP = TEAM + 1;
    /** As laterais ficam para a cortina. */
    private static final float SIDE = 190f;
    private static final float SUSPENSE_AT = 2.1f;

    private final Main game;
    private final Club club;
    private final Stage stage;
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Drawable> shirts = new HashMap<>();
    private final Table steps = new Table();
    private final Container<Table> scene = new Container<>();
    private final StageLights lights = new StageLights();
    private LeagueHistory.SeasonRecord record;
    private TextButton next;
    private TextButton skip;
    private int step = OPENING;
    /** Verdadeiro enquanto o vencedor da categoria atual ainda não foi anunciado. */
    private boolean secret;

    public WflAwardsScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        stage.clear();
        record = game.league.getHistory().findSeason(game.league.getCurrentSeason());

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(StyleFactory.createBackdrop()));
        root.add(lights.withCurtain(step == OPENING));

        Table page = new Table();
        page.pad(26f, SIDE, 24f, SIDE);
        page.add(createTopBar()).growX().height(64f).row();
        scene.fill();
        page.add(scene).grow().minHeight(0f).padTop(8f).padBottom(12f).row();
        page.add(createActions()).growX().height(60f);
        root.add(page);

        // Um clique no palco adianta o suspense, como o botão.
        root.setTouchable(Touchable.enabled);
        root.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!event.isStopped() && secret && !(event.getTarget().isDescendantOf(next) || event.getTarget().isDescendantOf(skip))) announce();
            }
        });
        KeyboardShortcuts.bind(stage, Input.Keys.SPACE, next);
        KeyboardShortcuts.bind(stage, Input.Keys.ENTER, next);
        open(record == null ? RECAP : step);
    }

    // ---------------------------------------------------------------- roteiro

    private void open(int target) {
        step = target;
        secret = false;
        lights.setTint(StyleFactory.SOFT_YELLOW);
        lights.roam();
        if (step == OPENING) scene.setActor(createOpening());
        else if (step < TEAM) openCategory();
        else if (step == TEAM) scene.setActor(createTeamOfYear());
        else scene.setActor(record == null ? createEmpty() : createRecap());
        refreshControls();
    }

    private void advance() {
        if (secret) { announce(); return; }
        if (step == RECAP) { game.setScreen(new RetirementSummaryScreen(game, club)); return; }
        open(step + 1);
    }

    private void refreshControls() {
        next.setText(step == OPENING ? "COMEÇAR A PREMIAÇÃO" : secret ? "REVELAR AGORA" : step < TEAM - 1 ? "PRÓXIMO PRÊMIO"
            : step == TEAM - 1 ? "SELEÇÃO DO ANO" : step == TEAM ? "RESUMO DA NOITE" : "VER APOSENTADORIAS");
        skip.setText(step == RECAP && record != null ? "REVER A CERIMÔNIA" : "IR DIRETO AOS PREMIADOS");
        skip.setVisible(record != null);
        steps.clearChildren();
        steps.right();
        for (int index = 0; index <= TEAM; index++) {
            boolean done = index < step || index == step && !secret, current = index == step;
            Table mark = new Table();
            mark.background(StyleFactory.createRoundedPanel(current ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP,
                current ? StyleFactory.GOLD : done ? StyleFactory.DARK_GOLD : StyleFactory.TRACK));
            Image icon = image(index < TEAM ? CATEGORIES[index].getTrophyPath() : "trofeus/liga.png");
            if (!done && !current) icon.setColor(.42f, .46f, .43f, 1f);
            mark.add(icon).size(30f, 40f);
            steps.add(mark).size(54f, 54f).padLeft(8f);
        }
    }

    // ---------------------------------------------------------------- moldura

    private Table createTopBar() {
        Table bar = new Table();
        Table title = new Table();
        title.add(text("NOITE DE GALA", "font-title", .62f, StyleFactory.GOLD, Align.left)).left().row();
        title.add(text("WFL  •  Temporada " + game.league.getCurrentSeason(), "default", ScreenUI.TEXT_BODY, StyleFactory.TEXT_MUTED, Align.left)).left();
        bar.add(title).left().expandX();
        bar.add(steps).right();
        return bar;
    }

    private Table createActions() {
        Table actions = new Table();
        TextButton back = button(ScreenUI.createSecondaryButton(game.skin, "VOLTAR AO RESUMO"), "awards-back",
            () -> game.setScreen(new SeasonSummaryScreen(game, club)));
        skip = button(ScreenUI.createSecondaryButton(game.skin, "IR DIRETO AOS PREMIADOS"), "awards-skip", () -> open(step == RECAP ? OPENING : RECAP));
        next = button(ScreenUI.createPrimaryButton(game.skin, "COMEÇAR A PREMIAÇÃO"), "awards-next", this::advance);
        actions.add(back).width(260f).height(50f).left();
        actions.add(skip).width(320f).height(50f).padLeft(12f).left().expandX();
        actions.add(next).width(400f).height(56f).right();
        return actions;
    }

    private static TextButton button(TextButton button, String name, Runnable action) {
        button.setName(name);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        return button;
    }

    // ---------------------------------------------------------------- abertura

    private Table createOpening() {
        Table table = new Table();
        table.add(rise(text("OS MELHORES DE " + record.getYear(), "font-title", 1.5f, StyleFactory.GOLD, Align.center), .9f)).padBottom(6f).row();
        table.add(rise(text("Seis prêmios individuais e a seleção do ano. O campeão " + record.getChampion() + " está na plateia.",
            "default", ScreenUI.TEXT_HEADING, StyleFactory.TEXT_SECONDARY, Align.center), 1.1f)).padBottom(46f).row();
        Table shelf = new Table();
        for (int index = 0; index < CATEGORIES.length; index++) {
            Table place = new Table();
            place.add(rise(image(CATEGORIES[index].getTrophyPath()), 1.3f + index * .14f)).size(190f, 238f).row();
            place.add(rise(text(CATEGORIES[index].getTitle(), "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.center),
                1.4f + index * .14f)).padTop(14f);
            shelf.add(place).growX().uniformX();
        }
        table.add(shelf).growX();
        return table;
    }

    private Table createEmpty() {
        Table empty = new Table();
        empty.add(text("PRÊMIOS AINDA NÃO DEFINIDOS", "font-title", 1f, StyleFactory.GOLD, Align.center)).row();
        empty.add(text("Os vencedores são registrados após a final da WFL.", "default", ScreenUI.TEXT_HEADING,
            StyleFactory.TEXT_SECONDARY, Align.center)).padTop(12f);
        return empty;
    }

    // ---------------------------------------------------------------- finalistas e suspense

    private void openCategory() {
        List<LeagueHistory.AwardNominee> nominees = game.league.getHistory().getNominees(record, CATEGORIES[step]);
        // Sem concorrentes guardados (saves antigos) não há suspense a fazer.
        if (nominees.size() < 2 || !Motion.isEnabled()) { announce(); return; }
        secret = true;
        AwardCategory category = CATEGORIES[step];
        Table table = heading(category);
        final Label caption = text("OS FINALISTAS", "font-bold", ScreenUI.TEXT_SUBTITLE, StyleFactory.TEXT_SECONDARY, Align.center);
        table.add(caption).height(44f).padBottom(14f).row();

        // A ordem alfabética não entrega o vencedor, que vem sempre na frente.
        nominees.sort(Comparator.comparing(LeagueHistory.AwardNominee::getPlayerName));
        final List<Table> cards = new ArrayList<>();
        Table row = new Table();
        for (int index = 0; index < nominees.size(); index++) {
            Table card = createNominee(nominees.get(index), category);
            cards.add(card);
            row.add(rise(card, .45f + index * .32f)).grow().uniformX().maxWidth(470f).space(26f);
        }
        table.add(row).grow().maxHeight(560f).padBottom(10f);

        SequenceAction script = Actions.sequence();
        script.addAction(Actions.delay(SUSPENSE_AT));
        script.addAction(Actions.run(() -> {
            caption.setText("E O PRÊMIO VAI PARA...");
            caption.setColor(StyleFactory.GOLD);
            Motion.play(game, GameAudio.Cue.CHANCE);
        }));
        // O refletor salta entre os finalistas, cada vez mais devagar.
        int hops = 11;
        for (int hop = 0; hop < hops; hop++) {
            final int spotlight = hop % cards.size();
            script.addAction(Actions.run(() -> spotlight(cards, spotlight)));
            script.addAction(Actions.delay(.10f + hop * hop * .0042f));
        }
        script.addAction(Actions.run(() -> spotlight(cards, -1)));
        script.addAction(Actions.delay(.55f));
        script.addAction(Actions.run(this::announce));
        table.addAction(script);
        scene.setActor(table);
        refreshControls();
    }

    private void spotlight(List<Table> cards, int chosen) {
        for (int index = 0; index < cards.size(); index++) {
            boolean lit = index == chosen;
            cards.get(index).setBackground(StyleFactory.createRoundedPanel(lit ? StyleFactory.SELECTED : StyleFactory.SURFACE,
                lit ? StyleFactory.GOLD : StyleFactory.BORDER_SOFT));
            cards.get(index).getColor().a = lit ? 1f : .55f;
        }
        lights.aim(chosen < 0 ? .5f : .5f + (chosen - (cards.size() - 1) / 2f) * .27f, .38f);
    }

    private Table heading(AwardCategory category) {
        Table table = new Table();
        table.top();
        table.add(rise(text(category.getTitle(), "font-title", 1.36f, StyleFactory.GOLD, Align.center), 0f)).row();
        table.add(rise(text(category.getMotto(), "default", ScreenUI.TEXT_HEADING, StyleFactory.TEXT_MUTED, Align.center), .15f)).padTop(2f).padBottom(12f).row();
        return table;
    }

    private Table createNominee(LeagueHistory.AwardNominee nominee, AwardCategory category) {
        Club owner = clubNamed(nominee.getClubName());
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE, StyleFactory.BORDER_SOFT));
        card.pad(20f, 20f, 20f, 20f);
        card.add(portrait(nominee.getPlayerName(), owner, nominee.getAge()).large().bare()).size(300f).expandY().row();
        Label name = text(nominee.getPlayerName().toUpperCase(Locale.ROOT), "font-title", .74f, StyleFactory.TEXT_PRIMARY, Align.center);
        name.setEllipsis(true);
        card.add(name).growX().minWidth(0f).padTop(8f).row();
        card.add(clubLine(owner, nominee, ScreenUI.TEXT_VALUE)).padTop(6f).padBottom(16f).row();
        card.add(statistics(nominee, category, false)).growX();
        return card;
    }

    // ---------------------------------------------------------------- vencedor

    private void announce() {
        secret = false;
        AwardCategory category = CATEGORIES[step];
        List<LeagueHistory.AwardNominee> nominees = game.league.getHistory().getNominees(record, category);
        if (nominees.isEmpty()) {
            Table table = heading(category);
            table.add(text("Ninguém se qualificou para este prêmio.", "default", ScreenUI.TEXT_HEADING, StyleFactory.TEXT_SECONDARY, Align.center)).expandY();
            scene.setActor(table);
            refreshControls();
            return;
        }
        LeagueHistory.AwardNominee winner = nominees.get(0);
        Club owner = clubNamed(winner.getClubName());
        ClubColors colors = ClubColors.of(owner);
        lights.setTint(colors.accent.cpy().lerp(StyleFactory.SOFT_YELLOW, .45f));
        lights.aim(.5f, .34f);

        Table table = heading(category);
        Table podium = new Table();
        Image trophy = image(category.getTrophyPath());
        if (Motion.isEnabled()) {
            trophy.setOrigin(200f, 0f);
            trophy.getColor().a = 0f;
            trophy.setScale(.4f);
            trophy.addAction(Actions.parallel(Actions.fadeIn(.18f), Actions.scaleTo(1f, 1f, .62f, Interpolation.swingOut)));
        }
        podium.add(trophy).size(400f, 500f).padRight(40f);

        Table winnerCard = new Table();
        winnerCard.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_DEEP, StyleFactory.GOLD));
        winnerCard.pad(26f, 32f, 26f, 32f);
        Table identity = new Table();
        identity.add(portrait(winner.getPlayerName(), owner, winner.getAge()).large().bare()).size(320f).padRight(22f);
        Table copy = new Table();
        copy.left();
        if (owner == club) {
            copy.add(ScreenUI.createBadge(game.skin, "DO SEU CLUBE", StyleFactory.GOLD)).height(30f).left().padBottom(8f).row();
        }
        Label name = text(winner.getPlayerName().toUpperCase(Locale.ROOT), "font-title", winner.getPlayerName().length() > 16 ? .96f : 1.2f,
            StyleFactory.TEXT_PRIMARY, Align.left);
        name.setName("awards-winner");
        name.setWrap(true);
        copy.add(rise(name, .28f)).growX().minWidth(0f).left().row();
        copy.add(rise(clubLine(owner, winner, ScreenUI.TEXT_HEADING), .42f)).left().padTop(12f);
        identity.add(copy).growX().minWidth(0f);
        winnerCard.add(identity).growX().expandY().row();
        winnerCard.add(statistics(winner, category, true)).growX().padTop(18f);
        podium.add(winnerCard).grow().minWidth(0f).maxHeight(500f);
        table.add(podium).grow().row();
        if (nominees.size() > 1) {
            StringBuilder others = new StringBuilder("Também concorreram: ");
            for (int index = 1; index < nominees.size(); index++) {
                LeagueHistory.AwardNominee other = nominees.get(index);
                others.append(index > 1 ? "  e  " : "").append(other.getPlayerName()).append(" (").append(figure(other, category)).append(")");
            }
            table.add(rise(text(others.toString(), "default", ScreenUI.TEXT_VALUE, StyleFactory.TEXT_MUTED, Align.center), .9f)).padTop(6f);
        }
        scene.setActor(table);
        refreshControls();
        boolean special = category == AwardCategory.MVP || owner == club;
        Motion.play(game, special ? GameAudio.Cue.GOAL : GameAudio.Cue.ACHIEVEMENT);
        if (!Motion.isEnabled()) return;
        ConfettiBurst burst = new ConfettiBurst(special ? 220 : 110, stage.getWidth() - SIDE * 2f,
            colors.shirt, colors.trim, StyleFactory.GOLD, StyleFactory.SOFT_YELLOW);
        burst.setPosition(SIDE, 90f);
        stage.addActor(burst);
    }

    // ---------------------------------------------------------------- seleção do ano

    private Table createTeamOfYear() {
        List<LeagueHistory.TeamOfYearMember> members = record.getTeamOfYear();
        Table table = new Table();
        table.top();
        table.add(rise(text("SELEÇÃO DO ANO", "font-title", 1.1f, StyleFactory.GOLD, Align.center), 0f)).padBottom(8f).row();
        Table body = new Table();
        Stack field = new Stack();
        Image grass = new Image(texture("campo.png"));
        grass.setColor(.62f, .70f, .64f, 1f);
        field.add(grass);
        field.add(new Formation(members));
        body.add(field).grow().minWidth(0f).padRight(16f);
        body.add(createTeamNotes(members)).width(360f).growY();
        table.add(body).grow();
        return table;
    }

    /** Os onze no gramado, do goleiro ao ataque. */
    private final class Formation extends WidgetGroup {
        private final List<Table> players = new ArrayList<>();
        private final List<float[]> places = new ArrayList<>();

        Formation(List<LeagueHistory.TeamOfYearMember> members) {
            Map<String, Integer> seen = new HashMap<>();
            int order = 0;
            for (LeagueHistory.TeamOfYearMember member : members) {
                int repeated = seen.merge(member.getSlot(), 1, Integer::sum);
                Table player = createPlayer(member);
                players.add(player);
                places.add(place(member.getSlot(), repeated));
                addActor(player);
                if (Motion.isEnabled()) {
                    float alpha = player.getColor().a;
                    player.getColor().a = 0f;
                    player.addAction(Actions.sequence(Actions.delay(.35f + order++ * .20f), Actions.alpha(alpha, .30f, Interpolation.fade)));
                }
            }
        }

        private float[] place(String slot, int repeated) {
            switch (slot) {
                case "GK": return new float[] {.5f, .115f};
                case "LB": return new float[] {.125f, .345f};
                case "CB": return new float[] {repeated == 1 ? .625f : .375f, .325f};
                case "RB": return new float[] {.875f, .345f};
                case "CM": return new float[] {repeated == 1 ? .75f : .25f, .585f};
                case "CAM": return new float[] {.5f, .62f};
                case "LW": return new float[] {.17f, .85f};
                case "RW": return new float[] {.83f, .85f};
                default: return new float[] {.5f, .88f};
            }
        }

        @Override public void layout() {
            for (int index = 0; index < players.size(); index++) {
                float width = 226f, height = 142f;
                players.get(index).setBounds(Math.round(getWidth() * places.get(index)[0] - width / 2f),
                    Math.round(getHeight() * places.get(index)[1] - height / 2f), width, height);
            }
        }
        @Override public float getPrefWidth() { return 0f; }
        @Override public float getPrefHeight() { return 0f; }
    }

    private Table createPlayer(LeagueHistory.TeamOfYearMember member) {
        Club owner = clubNamed(member.getClubName());
        Table player = new Table();
        player.add(portrait(member.getPlayerName(), owner, 27)).size(92f).row();
        Table plate = new Table();
        plate.background(StyleFactory.createRoundedPanel(owner == club ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP,
            owner == club ? StyleFactory.GOLD : StyleFactory.BORDER_SOFT));
        plate.pad(2f, 8f, 3f, 8f);
        Label name = text(member.getPlayerName(), "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_PRIMARY, Align.center);
        name.setEllipsis(true);
        plate.add(name).growX().minWidth(0f).row();
        plate.add(text(member.getSlot() + "  •  " + (member.getAverageRating() > 0
            ? "nota " + rating(member.getAverageRating()) : "OVR " + member.getOverall()), "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.SOFT_YELLOW, Align.center));
        player.add(plate).growX();
        return player;
    }

    private Table createTeamNotes(List<LeagueHistory.TeamOfYearMember> members) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(18f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "CLUBES NA SELEÇÃO")).left().padBottom(10f).row();
        Map<String, Integer> count = new HashMap<>();
        LeagueHistory.TeamOfYearMember best = null;
        for (LeagueHistory.TeamOfYearMember member : members) {
            count.merge(member.getClubName(), 1, Integer::sum);
            if (best == null || member.getAverageRating() > best.getAverageRating()) best = member;
        }
        List<String> names = new ArrayList<>(count.keySet());
        names.sort(Comparator.comparing((String name) -> -count.get(name)).thenComparing(name -> name));
        for (int index = 0; index < Math.min(8, names.size()); index++) {
            Club owner = clubNamed(names.get(index));
            Table row = ScreenUI.createRow(index);
            if (owner == club) row.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
            row.add(crest(owner)).size(34f).padRight(10f);
            Label name = text(names.get(index), "font-bold", ScreenUI.TEXT_BODY, StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            row.add(name).growX().minWidth(0f);
            row.add(text(String.valueOf(count.get(names.get(index))), "font-heading", .8f, StyleFactory.GOLD, Align.right)).padLeft(8f);
            panel.add(row).growX().height(50f).padBottom(4f).row();
        }
        panel.add().expandY().row();
        if (best != null && best.getAverageRating() > 0) {
            panel.add(ScreenUI.createStatusBox(game.skin, "MELHOR NOTA DA SELEÇÃO", best.getPlayerName() + "  " + rating(best.getAverageRating()),
                StyleFactory.SOFT_YELLOW)).growX().height(84f);
        }
        return panel;
    }

    // ---------------------------------------------------------------- resumo da noite

    private Table createRecap() {
        Table table = new Table();
        table.top();
        table.add(rise(text("OS PREMIADOS DE " + record.getYear(), "font-title", 1.1f, StyleFactory.GOLD, Align.center), 0f)).padBottom(4f).row();
        table.add(text(ownSummary(), "font-bold", ScreenUI.TEXT_HEADING, StyleFactory.TEXT_SECONDARY, Align.center)).padBottom(14f).row();
        Table grid = new Table();
        for (int index = 0; index < CATEGORIES.length; index++) {
            // O maior prêmio abre o resumo.
            AwardCategory category = CATEGORIES[CATEGORIES.length - 1 - index];
            grid.add(rise(createWinnerCard(category), .10f + index * .08f)).grow().uniform().space(12f);
            if (index % 3 == 2) grid.row();
        }
        table.add(grid).grow().row();
        table.add(createTeamStrip()).growX().padTop(12f);
        return table;
    }

    private String ownSummary() {
        int awards = 0, selected = 0;
        for (AwardCategory category : CATEGORIES) {
            List<LeagueHistory.AwardNominee> nominees = game.league.getHistory().getNominees(record, category);
            if (!nominees.isEmpty() && club.getName().equals(nominees.get(0).getClubName())) awards++;
        }
        for (LeagueHistory.TeamOfYearMember member : record.getTeamOfYear()) if (club.getName().equals(member.getClubName())) selected++;
        if (awards == 0 && selected == 0) return club.getName() + " não teve premiados nesta temporada.";
        return club.getName() + ": " + awards + (awards == 1 ? " prêmio individual" : " prêmios individuais") + " e "
            + selected + (selected == 1 ? " nome na seleção do ano." : " nomes na seleção do ano.");
    }

    private Table createWinnerCard(AwardCategory category) {
        List<LeagueHistory.AwardNominee> nominees = game.league.getHistory().getNominees(record, category);
        LeagueHistory.AwardNominee winner = nominees.isEmpty() ? null : nominees.get(0);
        Club owner = winner == null ? null : clubNamed(winner.getClubName());
        boolean mine = owner != null && owner == club;
        Table card = new Table();
        card.background(StyleFactory.createRoundedPanel(mine ? StyleFactory.SELECTED : StyleFactory.SURFACE, mine ? StyleFactory.GOLD : StyleFactory.BORDER_SOFT));
        card.pad(14f, 18f, 14f, 18f);
        card.add(image(category.getTrophyPath())).size(140f, 175f).padRight(16f);
        Table copy = new Table();
        copy.left();
        copy.add(text(category.getTitle(), "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.GOLD, Align.left)).left().row();
        Label name = text(winner == null ? "Sem vencedor" : winner.getPlayerName(), "font-title", .66f, StyleFactory.TEXT_PRIMARY, Align.left);
        name.setWrap(true);
        copy.add(name).growX().minWidth(0f).left().padTop(6f).padBottom(6f).row();
        if (winner != null) {
            copy.add(clubLine(owner, winner, ScreenUI.TEXT_BODY)).left().row();
            copy.add(text(figure(winner, category), "font-heading", .78f, StyleFactory.SOFT_YELLOW, Align.left)).left().padTop(8f);
        }
        card.add(copy).growX().minWidth(0f);
        return card;
    }

    private Table createTeamStrip() {
        Table strip = ScreenUI.createPanel();
        strip.pad(10f, 16f, 10f, 16f);
        strip.add(ScreenUI.createSectionTitle(game.skin, "SELEÇÃO DO ANO")).left().padRight(18f);
        Table names = new Table();
        List<LeagueHistory.TeamOfYearMember> members = record.getTeamOfYear();
        for (int index = 0; index < members.size(); index++) {
            LeagueHistory.TeamOfYearMember member = members.get(index);
            Table entry = new Table();
            entry.add(ScreenUI.createBadge(game.skin, member.getSlot(), StyleFactory.getPositionColor(member.getSlot()))).width(50f).height(24f).padRight(7f);
            Label name = text(member.getPlayerName(), "font-bold", ScreenUI.TEXT_CAPTION,
                club.getName().equals(member.getClubName()) ? StyleFactory.GOLD : StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            entry.add(name).growX().minWidth(0f);
            names.add(entry).growX().uniformX().padRight(8f).padTop(3f).padBottom(3f);
            if (index == 5) names.row();
        }
        strip.add(names).growX().minWidth(0f);
        return strip;
    }

    // ---------------------------------------------------------------- peças

    private Table statistics(LeagueHistory.AwardNominee nominee, AwardCategory category, boolean countUp) {
        Table row = new Table();
        switch (category) {
            case GOALKEEPER: case DEFENDER:
                statistic(row, "SEM SOFRER GOL", nominee.getCleanSheets(), countUp);
                statistic(row, "JOGOS", nominee.getAppearances(), countUp);
                break;
            case ASSISTS:
                statistic(row, "ASSISTÊNCIAS", nominee.getAssists(), countUp);
                statistic(row, "JOGOS", nominee.getAppearances(), countUp);
                break;
            case ROOKIE:
                statistic(row, "IDADE", nominee.getAge(), false);
                statistic(row, "JOGOS", nominee.getAppearances(), countUp);
                break;
            case SCORER:
                statistic(row, "GOLS", nominee.getGoals(), countUp);
                statistic(row, "JOGOS", nominee.getAppearances(), countUp);
                break;
            default:
                statistic(row, "GOLS", nominee.getGoals(), countUp);
                statistic(row, "ASSISTÊNCIAS", nominee.getAssists(), countUp);
        }
        box(row, "NOTA MÉDIA", rating(nominee.getAverageRating()));
        return row;
    }

    private void statistic(Table row, String caption, int value, boolean countUp) {
        Label number = box(row, caption, String.valueOf(value));
        if (countUp) Motion.countUp(number, "", value, "", .55f + row.getChildren().size * .12f);
    }

    private Label box(Table row, String caption, String value) {
        Table box = ScreenUI.createSubtlePanel();
        box.pad(8f, 6f, 8f, 6f);
        box.add(text(caption, "font-bold", ScreenUI.TEXT_CAPTION, StyleFactory.TEXT_MUTED, Align.center)).growX().row();
        Label number = text(value, "font-heading", 1f, StyleFactory.SOFT_YELLOW, Align.center);
        box.add(number).growX();
        row.add(box).growX().uniformX().space(8f);
        return number;
    }

    /** O número que explica o prêmio em uma linha. */
    private static String figure(LeagueHistory.AwardNominee nominee, AwardCategory category) {
        switch (category) {
            case SCORER: return count(nominee.getGoals(), "gol", "gols");
            case ASSISTS: return count(nominee.getAssists(), "assistência", "assistências");
            case GOALKEEPER: case DEFENDER: return count(nominee.getCleanSheets(), "jogo sem sofrer gol", "jogos sem sofrer gol");
            default: return nominee.getAverageRating() > 0 ? "nota " + rating(nominee.getAverageRating())
                : count(nominee.getAppearances(), "jogo", "jogos");
        }
    }

    private static String count(int amount, String one, String many) { return amount + " " + (amount == 1 ? one : many); }
    private static String rating(double value) { return value > 0 ? String.format(Locale.US, "%.1f", value) : "—"; }

    private Table clubLine(Club owner, LeagueHistory.AwardNominee nominee, float scale) {
        Table line = new Table();
        if (owner != null) line.add(crest(owner)).size(36f).padRight(8f);
        String name = nominee.getClubName() == null ? "" : nominee.getClubName();
        if (nominee.getPosition() != null) name += "  •  " + nominee.getPosition();
        line.add(text(name, "default", scale, StyleFactory.TEXT_SECONDARY, Align.left));
        return line;
    }

    private PlayerPortrait portrait(String name, Club owner, int age) { return PlayerPortrait.named(name, owner, age); }

    private Stack jersey(Club owner, int number, float width) {
        Stack jersey = new Stack();
        String path = owner == null ? "Icons8/icons8-camisa-de-jogador-50.png" : ClubUniformAssets.forClub(owner);
        Image shirt = new Image(shirts.computeIfAbsent(path, key -> ClubUniformAssets.drawable(
            textures.computeIfAbsent(key, ClubUniformAssets::load))));
        shirt.setScaling(Scaling.fit);
        jersey.add(shirt);
        if (number > 0) {
            Table chest = new Table();
            // Abaixo do patrocinador, para um não cobrir o outro.
            chest.bottom().add(text(String.valueOf(number), "font-title", width / 215f, Color.WHITE, Align.center)).padBottom(width * .15f);
            jersey.add(chest);
        }
        return jersey;
    }

    private Image crest(Club owner) {
        String path = owner == null ? null : owner.getLogoPath();
        if (path == null || !Gdx.files.internal(path).exists()) path = "logo.png";
        Image image = new Image(new TextureRegionDrawable(textures.computeIfAbsent(path, ClubLogoAssets::load)));
        image.setScaling(Scaling.fit);
        return image;
    }

    private Image image(String path) {
        Image image = new Image(new TextureRegionDrawable(texture(path)));
        image.setScaling(Scaling.fit);
        return image;
    }

    private Texture texture(String path) { return textures.computeIfAbsent(path, ClubUniformAssets::load); }

    private Club clubNamed(String name) {
        for (Club candidate : game.league.getClubs()) if (candidate.getName().equals(name)) return candidate;
        return null;
    }

    private static <T extends Actor> T rise(T actor, float delay) {
        Motion.reveal(actor, delay);
        return actor;
    }

    private Label text(String value, String style, float scale, Color color, int align) {
        Label label = new Label(value, game.skin, style);
        label.setFontScale(scale);
        label.setColor(color);
        label.setAlignment(align);
        return label;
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
