package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.CaptainService;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LockerRoomService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayingTimeGoal;
import io.github.some_example_name.model.PlayingTimePromise;
import io.github.some_example_name.model.SquadTalk;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.ScrollPositionMemory;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Vestiário: moral do grupo, conversas, promessas de minutos e capitão. */
public final class LockerRoomScreen implements Screen {
    private final Main game;
    private final Club club;
    private final Stage stage;
    private Player selected;
    private LockerRoomService.Reaction reaction;

    public LockerRoomScreen(Main game, Club club) { this(game, club, null); }

    public LockerRoomScreen(Main game, Club club, Player selected) {
        this.game = game;
        this.club = club;
        this.selected = selected;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refresh();
    }

    private final TableSort<Player> sort = new TableSort<Player>()
        .column("POS", TableSort.POSITION)
        .column("JOGADOR", Comparator.comparing(Player::getName))
        .column("MORAL", Comparator.comparingInt(Player::getMorale))
        .column("LIDERANÇA", Comparator.comparingInt(CaptainService::leadership));

    private void refresh() {
        ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        List<Player> squad = sortedSquad();
        if (selected == null || selected.getCurrentClub() != club) selected = squad.isEmpty() ? null : squad.get(0);

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));
        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "VESTIÁRIO E MORAL", club.getName().toUpperCase(Locale.ROOT)))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();
        page.add(createSummary(squad)).growX().height(78f).padBottom(10f).row();

        Table columns = new Table();
        columns.add(createSquadList(squad)).grow().minWidth(0f).padRight(10f);
        columns.add(createDetail()).width(720f).growY();
        page.add(columns).grow().minHeight(0f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "VESTIÁRIO");
        ScrollPositionMemory.restore(stage, getClass().getName());
    }

    /** Quem pediu conversa vem primeiro; depois, do mais abatido ao mais animado. */
    private List<Player> sortedSquad() {
        List<Player> squad = new ArrayList<>(club.getSquad());
        squad.sort(Comparator.comparing((Player player) -> !player.getRelationship().isWaitingForTalk())
            .thenComparingInt(Player::getMorale)
            .thenComparing(Player::getName));
        sort.sort(squad);
        return squad;
    }

    private Table createSummary(List<Player> squad) {
        int total = 0;
        for (Player player : squad) total += player.getMorale();
        int average = squad.isEmpty() ? 0 : Math.round(total / (float) squad.size());
        int mood = club.getSquadMoraleModifier();
        Player captain = club.getCaptain();
        Table summary = new Table();
        box(summary, "MORAL MÉDIA", String.valueOf(average), moraleColor(average));
        box(summary, "AMBIENTE DO GRUPO", mood > 0 ? "+" + mood : String.valueOf(mood),
            mood > 0 ? ScreenUI.SUCCESS : mood < 0 ? ScreenUI.DANGER : StyleFactory.TEXT_PRIMARY);
        box(summary, club.isCaptainChosen() ? "CAPITÃO" : "CAPITÃO PROVISÓRIO",
            captain == null ? "—" : ScreenUI.shorten(captain.getName(), 22), StyleFactory.SOFT_YELLOW);
        box(summary, "CONVERSAS NA SEMANA", "OFFSEASON".equals(game.league.getCurrentStage()) ? "Voltam em janeiro"
            : LockerRoomService.talksLeft(game.league, club) + " de " + LockerRoomService.TALKS_PER_WEEK + " livres", StyleFactory.TEXT_PRIMARY);
        box(summary, "PROMESSAS", LockerRoomService.activePromises(club) + " de "
            + LockerRoomService.MAXIMUM_PROMISES, StyleFactory.TEXT_PRIMARY);
        return summary;
    }

    private void box(Table row, String name, String value, Color color) {
        row.add(ScreenUI.createStatusBox(game.skin, name, value, color)).grow().uniformX().space(8f);
    }

    // ---------------------------------------------------------------- elenco

    private Table createSquadList(List<Player> squad) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table header = ScreenUI.createTableHeaderRow();
        header.add(sort.header(game.skin, "POS", Align.center, this::refresh)).width(64f).padLeft(8f);
        header.add(sort.header(game.skin, "JOGADOR", Align.left, this::refresh)).growX().minWidth(0f).padLeft(10f);
        header.add(sort.header(game.skin, "MORAL", Align.center, this::refresh)).width(100f);
        header.add(sort.header(game.skin, "LIDERANÇA", Align.center, this::refresh)).width(120f).padRight(18f);
        panel.add(header).growX().height(40f).padBottom(4f).row();

        Table rows = new Table();
        rows.top();
        for (int index = 0; index < squad.size(); index++) {
            Player player = squad.get(index);
            Table row = ScreenUI.createRow(index);
            if (player == selected) row.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD));
            row.setTouchable(Touchable.enabled);
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
                .width(58f).height(28f).padLeft(8f).padRight(6f);
            row.add(new PlayerPortrait(player)).size(46f).padLeft(4f);
            Table identity = new Table();
            Label name = ScreenUI.createBoldValue(game.skin, player.getName() + (player == club.getCaptain() ? "  (C)" : ""),
                StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            identity.add(name).growX().minWidth(0f).left().row();
            Label status = ScreenUI.createSubtitle(game.skin, player.getSquadRole().getLabel() + "  •  " + situation(player));
            status.setColor(player.getRelationship().isWaitingForTalk() ? ScreenUI.WARNING : ScreenUI.MUTED_TEXT);
            status.setEllipsis(true);
            identity.add(status).growX().minWidth(0f).left().padTop(2f);
            row.add(identity).growX().minWidth(0f).padLeft(10f);
            row.add(ScreenUI.createBoldValue(game.skin, player.getMorale() + "  " + player.getMoraleTrendSymbol(),
                moraleColor(player.getMorale()), Align.center)).width(100f);
            row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(CaptainService.leadership(player)),
                StyleFactory.CREME_AGED, Align.center)).width(120f).padRight(18f);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    selected = player;
                    reaction = null;
                    refresh();
                }
            });
            rows.add(row).growX().height(56f).padBottom(3f).row();
        }
        ScrollPane scroll = new ScrollPane(rows, game.skin);
        scroll.setName("locker-room-squad");
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow().minHeight(0f);
        stage.setScrollFocus(scroll);
        return panel;
    }

    private String situation(Player player) {
        PlayingTimePromise promise = player.getRelationship().getPromise();
        if (player.getRelationship().isWaitingForTalk()) return "Pediu uma conversa";
        if (promise != null) return "Promessa: " + promise.getStartsDone() + " de " + promise.getGoal().getStarts();
        if (!player.canPlay()) return player.isInjured() ? "Lesionado" : "Suspenso";
        return minutes(player);
    }

    private static String minutes(Player player) {
        double ratio = player.getPlayingTimeSatisfactionRatio();
        return Double.isNaN(ratio) ? "Início de temporada" : ratio >= .68d ? "Satisfeito com os minutos" : "Quer jogar mais";
    }

    // ---------------------------------------------------------------- atleta

    private Table createDetail() {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(14f, 18f, 14f, 18f);
        if (selected == null) return panel;
        Player player = selected;

        Table title = new Table();
        Label name = ScreenUI.createSectionTitle(game.skin, player.getName().toUpperCase(Locale.ROOT));
        name.setEllipsis(true);
        title.add(new PlayerPortrait(player)).size(64f).padRight(14f);
        title.add(name).growX().minWidth(0f).left();
        TextButton profile = ScreenUI.createSecondaryButton(game.skin, "VER PERFIL");
        profile.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new PlayerProfileScreen(game, club, player));
            }
        });
        title.add(profile).width(140f).height(36f);
        panel.add(title).growX().padBottom(8f).row();

        Table state = new Table();
        box(state, "MORAL", player.getMorale() + "  " + player.getMoraleTrendSymbol(), moraleColor(player.getMorale()));
        box(state, "FASE", LockerRoomService.describeForm(player), StyleFactory.TEXT_PRIMARY);
        // A frase completa já aparece na lista; aqui ela empurraria o painel para fora da tela.
        box(state, "MINUTOS", minutes(player).replace(" com os minutos", ""), StyleFactory.TEXT_PRIMARY);
        panel.add(state).growX().height(70f).padBottom(8f).row();

        String block = LockerRoomService.talkBlock(game.league, club, player);
        Table answer = ScreenUI.createSubtlePanel();
        answer.pad(8f, 14f, 8f, 14f);
        String text = reaction != null ? reaction.getText()
            : block != null ? block
            : player.getRelationship().isWaitingForTalk() ? "Ele pediu para falar com você. O que vai dizer?"
            : "Escolha o assunto da conversa.";
        Label message = ScreenUI.createSubtitle(game.skin, text);
        message.setName("locker-room-message");
        message.setWrap(true);
        message.setColor(StyleFactory.TEXT_PRIMARY);
        answer.add(message).growX().minWidth(0f).left();
        if (reaction != null && reaction.getMoraleChange() != 0) {
            int change = reaction.getMoraleChange();
            answer.add(ScreenUI.createBoldValue(game.skin, "MORAL " + (change > 0 ? "+" : "") + change,
                change > 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.right)).padLeft(14f);
        }
        panel.add(answer).growX().height(62f).padBottom(10f).row();

        for (SquadTalk topic : SquadTalk.values()) {
            option(panel, "talk-" + topic.name(), topic.getLabel(), topic.getHint(), block,
                () -> reaction = LockerRoomService.talk(game.league, club, player, topic));
        }

        panel.add(ScreenUI.createSectionTitle(game.skin, "PROMESSA DE MINUTOS")).growX().left().padTop(10f).padBottom(6f).row();
        PlayingTimePromise promise = player.getRelationship().getPromise();
        if (promise != null) promiseProgress(panel, promise);
        else promiseOptions(panel, player);

        panel.add().expandY().row();
        captainSection(panel, player);
        return panel;
    }

    private void option(Table panel, String id, String label, String hint, String block, Runnable action) {
        Table row = new Table();
        TextButton button = ScreenUI.createInteractiveButton(label, game.skin);
        button.setName(id);
        button.setDisabled(block != null);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (button.isDisabled()) return;
                action.run();
                refresh();
            }
        });
        row.add(button).width(210f).height(42f).padRight(14f);
        Label text = ScreenUI.createSubtitle(game.skin, hint);
        text.setWrap(true);
        row.add(text).growX().minWidth(0f).left();
        panel.add(row).growX().height(48f).padBottom(4f).row();
    }

    private void promiseOptions(Table panel, Player player) {
        String shared = null;
        boolean available = false;
        for (PlayingTimeGoal goal : PlayingTimeGoal.values()) {
            String block = LockerRoomService.promiseBlock(game.league, club, player, goal);
            if (block == null) available = true;
            else shared = block;
        }
        if (!available) {
            Label reason = ScreenUI.createSubtitle(game.skin, shared);
            reason.setWrap(true);
            panel.add(reason).growX().left().height(40f).row();
            return;
        }
        for (PlayingTimeGoal goal : PlayingTimeGoal.values()) {
            String block = LockerRoomService.promiseBlock(game.league, club, player, goal);
            String hint = block != null ? block : LockerRoomService.describeGoal(game.league, club, goal, goal.getMatches())
                + ". Agora +" + goal.getTrust() + ", cumprida +" + goal.getReward() + ", quebrada -" + goal.getPenalty() + ".";
            option(panel, "promise-" + goal.name(), "PROMETER " + goal.getStarts() + " JOGOS", hint, block,
                () -> reaction = LockerRoomService.promise(game.league, club, player, goal));
        }
    }

    private void promiseProgress(Table panel, PlayingTimePromise promise) {
        int starts = promise.getGoal().getStarts();
        boolean tight = promise.getStartsLeft() >= promise.getMatchesLeft();
        Label goal = ScreenUI.createBoldValue(game.skin, LockerRoomService.describeGoal(game.league, club, promise),
            StyleFactory.SOFT_YELLOW, Align.left);
        goal.setName("promise-goal");
        panel.add(goal).growX().left().row();
        panel.add(ScreenUI.createBlockProgress(game.skin, Math.round(promise.getStartsDone() * 100f / starts), starts,
            tight ? ScreenUI.WARNING : ScreenUI.SUCCESS)).growX().height(14f).padTop(8f).padBottom(8f).row();
        String text = promise.getStartsDone() + " de " + starts + " cumpridos  •  "
            + (promise.getMatchesLeft() == 1 ? "resta 1 partida" : "restam " + promise.getMatchesLeft() + " partidas");
        if (promise.getPausedMatches() > 0) text += "  •  prazo parado em " + promise.getPausedMatches()
            + (promise.getPausedMatches() == 1 ? " partida" : " partidas");
        Label detail = ScreenUI.createSubtitle(game.skin, text);
        if (tight) detail.setColor(ScreenUI.WARNING);
        panel.add(detail).growX().left().row();
    }

    // ---------------------------------------------------------------- capitão

    private void captainSection(Table panel, Player player) {
        int leadership = CaptainService.leadership(player);
        panel.add(ScreenUI.createSectionTitle(game.skin, "LIDERANÇA  " + leadership)).growX().left().padTop(8f).padBottom(4f).row();
        Label factors = ScreenUI.createSubtitle(game.skin, player.getAge() + " anos  •  " + tenure(player)
            + "  •  moral " + player.getPersonalMorale());
        panel.add(factors).growX().left().padBottom(6f).row();
        String block = CaptainService.changeBlock(game.league, club, player);
        Table row = new Table();
        Label effect = ScreenUI.createSubtitle(game.skin, CaptainService.describeRelief(leadership) + "."
            + (block != null && club.getCaptain() != player ? " " + block : ""));
        effect.setWrap(true);
        row.add(effect).growX().minWidth(0f).left().padRight(14f);
        TextButton appoint = ScreenUI.createPrimaryButton(game.skin,
            club.getCaptain() == player && club.isCaptainChosen() ? "É O CAPITÃO" : "DAR A BRAÇADEIRA");
        appoint.setName("captain-appoint");
        appoint.setDisabled(block != null);
        appoint.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (!appoint.isDisabled()) confirmCaptain(player);
            }
        });
        row.add(appoint).width(220f).height(44f);
        panel.add(row).growX().height(52f).row();
    }

    private static String tenure(Player player) {
        int seasons = player.getSeasonsWithClub();
        return seasons == 0 ? "primeira temporada no clube"
            : seasons + (seasons == 1 ? " temporada completa no clube" : " temporadas completas no clube");
    }

    private void confirmCaptain(Player player) {
        if (!CaptainService.changeHurts(club, player)) {
            appoint(player);
            return;
        }
        Dialog dialog = new GameDialog("TROCAR O CAPITÃO", game.skin) {
            @Override protected void result(Object accepted) { if (Boolean.TRUE.equals(accepted)) appoint(player); }
        };
        dialog.setName("captain-dialog");
        String text = club.getCaptain().getName() + " perde a faixa e 8 pontos de moral.";
        if (CaptainService.changeShakesSquad(club, player)) text += "\nO grupo respeita quem está saindo: o ambiente cai 1 ponto.";
        text += "\nA próxima troca só poderá ser feita em " + CaptainService.CHANGE_INTERVAL_DAYS + " dias.";
        dialog.text(text);
        dialog.button("CANCELAR", false);
        dialog.button("TROCAR CAPITÃO", true);
        dialog.show(stage);
    }

    private void appoint(Player player) {
        if (CaptainService.appoint(game.league, club, player)) reaction = null;
        refresh();
    }

    private static Color moraleColor(int value) {
        return value >= 60 ? ScreenUI.SUCCESS : value >= 40 ? ScreenUI.WARNING : ScreenUI.DANGER;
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
    @Override public void hide() { ScrollPositionMemory.capture(stage, getClass().getName()); }
    @Override public void dispose() { stage.dispose(); }
}
