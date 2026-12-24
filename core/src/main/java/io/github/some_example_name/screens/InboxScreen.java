package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.InboxMessage;
import io.github.some_example_name.model.OffseasonPhase;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Central persistente de avisos da carreira, sem interromper cada avanço com um modal. */
public final class InboxScreen implements Screen {
    private static final Locale PT_BR = new Locale("pt", "BR");
    private final Main game;
    private final Club club;
    private final Stage stage;
    private String selectedId;

    public InboxScreen(Main game, Club club) {
        this.game = game;
        this.club = club;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refresh();
        Moments.showPendingSignings(stage, game, club);
    }

    /** Abre a próxima mensagem não lida, da lista de cima para baixo. */
    void showNextUnread() {
        selectedId = null;
        refresh();
    }

    private void refresh() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();
        List<InboxMessage> messages = game.league.getInbox();
        InboxMessage selected = null;
        for (InboxMessage message : messages) {
            if (message.getId().equals(selectedId)) { selected = message; break; }
        }
        if (selected == null && !messages.isEmpty()) {
            for (InboxMessage message : messages) {
                if (!message.isRead()) { selected = message; break; }
            }
            if (selected == null) selected = messages.get(0);
            selectedId = selected.getId();
        }
        if (selected != null) selected.markRead();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(game.skin, "CAIXA DE ENTRADA",
            "MENSAGENS DA CARREIRA  •  " + game.league.getUnreadInboxCount() + " NÃO LIDAS"))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();

        Table columns = new Table();
        columns.add(createList(messages)).width(560f).growY().padRight(10f);
        columns.add(createDetail(selected)).grow().minWidth(0f);
        page.add(columns).grow().minHeight(0f).row();

        TextButton back = ScreenUI.createInteractiveButton(OffseasonPhase.isOffseason(game.league) ? "VOLTAR À OFF SEASON" : "VOLTAR À CARREIRA", game.skin);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(OffseasonPhase.isOffseason(game.league) ? new OffSeasonScreen(game, club) : new ClubManagementScreen(game, club));
            }
        });
        page.add(back).width(260f).height(44f).left().padTop(10f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, "CAIXA DE ENTRADA");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    private Table createList(List<InboxMessage> messages) {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, "MENSAGENS")).left().expandX();
        TextButton markAll = ScreenUI.createInteractiveButton("MARCAR LIDAS", game.skin);
        markAll.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
        markAll.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                for (InboxMessage message : game.league.getInbox()) message.markRead();
                refresh();
            }
        });
        heading.add(markAll).width(130f).height(34f);
        panel.add(heading).growX().padBottom(8f).row();

        Table rows = new Table();
        rows.top();
        if (messages.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin,
                "Nenhuma mensagem ainda. Continue a carreira para receber novidades.");
            empty.setWrap(true);
            rows.add(empty)
                .width(340f).pad(18f);
        }
        String lastDate = null;
        for (int i = 0; i < messages.size(); i++) {
            InboxMessage message = messages.get(i);
            String date = formatDate(message.getDate());
            if (!date.equals(lastDate)) {
                Label day = ScreenUI.createSubtitle(game.skin, date);
                day.setColor(StyleFactory.SOFT_YELLOW);
                rows.add(day).growX().left().padTop(9f).padBottom(4f).row();
                lastDate = date;
            }
            Table row = ScreenUI.createRow(i);
            if (message.getId().equals(selectedId)) {
                row.background(StyleFactory.createRoundedPanel(
                    StyleFactory.SURFACE_ACTIVE, StyleFactory.GOLD));
            }
            Label marker = ScreenUI.createBoldValue(game.skin,
                message.isRead() ? "○" : "●", message.isRead()
                    ? ScreenUI.MUTED_TEXT : StyleFactory.SOFT_YELLOW, Align.center);
            row.add(marker).width(24f);
            Table text = new Table();
            Label category = ScreenUI.createSubtitle(game.skin, message.getCategory());
            category.setColor(StyleFactory.SOFT_YELLOW);
            text.add(category).growX().left().row();
            Label title = ScreenUI.createBoldValue(game.skin, message.getTitle(),
                StyleFactory.CREME_AGED, Align.left);
            title.setEllipsis(true);
            title.setFontScale(ScreenUI.TEXT_BODY);
            text.add(title).growX().minWidth(0f).left().padTop(3f);
            row.add(text).growX().minWidth(0f).pad(7f);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    selectedId = message.getId();
                    refresh();
                }
            });
            rows.add(row).growX().height(60f).padBottom(3f).row();
        }
        ScrollPane scroll = new ScrollPane(rows, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow();
        return panel;
    }

    private Table createDetail(InboxMessage message) {
        Table panel = ScreenUI.createPanel();
        panel.top().left().pad(22f);
        if (message == null) {
            panel.add(ScreenUI.createSubtitle(game.skin, "Selecione uma mensagem.")).expand().center();
            return panel;
        }
        Label category = ScreenUI.createSectionTitle(game.skin, message.getCategory());
        panel.add(category).growX().left().row();
        panel.add(ScreenUI.createSubtitle(game.skin, formatDate(message.getDate())))
            .left().padTop(4f).padBottom(18f).row();
        Label title = ScreenUI.createBoldValue(game.skin, message.getTitle(),
            StyleFactory.SOFT_YELLOW, Align.left);
        title.setWrap(true);
        title.setFontScale(ScreenUI.TEXT_TITLE);
        panel.add(title).growX().left().padBottom(18f).row();
        Label body = ScreenUI.createSubtitle(game.skin, message.getBody());
        body.setWrap(true);
        body.setColor(Color.WHITE);
        panel.add(body).growX().left().top().row();
        panel.add().expandY().row();
        if (message.getAction() != null) {
            TextButton action = ScreenUI.createPrimaryButton(game.skin, actionLabel(message.getAction()));
            action.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    openAction(message);
                }
            });
            panel.add(action).width(250f).height(48f).left();
        }
        return panel;
    }

    private String actionLabel(String action) {
        if ("SCOUTING".equals(action)) return "VER RELATÓRIO";
        if ("FREE_AGENCY".equals(action)) return "VER JOGADORES LIVRES";
        if ("BOARD".equals(action) || "CLUB_PROFILE".equals(action)) return "VER OBJETIVOS";
        if ("TACTICS".equals(action)) return "REVISAR TÁTICAS";
        if ("FINANCES".equals(action)) return "ABRIR FINANÇAS";
        if ("STAFF".equals(action)) return "VER ESTRUTURAS";
        if ("PLAYER_TALK".equals(action)) return "IR AO VESTIÁRIO";
        if ("NEWS".equals(action)) return WflNewsDialog.openLabel(game);
        return "ABRIR";
    }

    private void openAction(InboxMessage message) {
        String action = message.getAction();
        if ("SCOUTING".equals(action)) {
            Player player = null;
            if (game.draftClass != null) for (Player candidate : game.draftClass) {
                if (candidate.getId().equals(message.getPlayerId())) { player = candidate; break; }
            }
            game.setScreen(new DraftScoutingScreen(game, club, game.draftScoutManager, player));
        } else if ("FREE_AGENCY".equals(action)) {
            game.setScreen(new FreeAgencyScreen(game, club));
        } else if ("BOARD".equals(action) || "CLUB_PROFILE".equals(action)) {
            game.setScreen(new BoardScreen(game, club));
        } else if ("TACTICS".equals(action)) {
            game.setScreen(new TacticsScreen(game, club));
        } else if ("FINANCES".equals(action)) {
            game.setScreen(new FinancesScreen(game, club));
        } else if ("STAFF".equals(action)) {
            game.setScreen(new StaffScreen(game, club));
        } else if ("PLAYER_TALK".equals(action)) {
            Player player = null;
            for (Player candidate : club.getSquad()) {
                if (candidate.getId().equals(message.getPlayerId())) { player = candidate; break; }
            }
            game.setScreen(new LockerRoomScreen(game, club, player));
        } else if ("NEWS".equals(action)) {
            WflNewsDialog.showLatest(stage, game);
        }
    }

    private String formatDate(Date date) {
        return date == null ? "SEM DATA" : new SimpleDateFormat("dd MMM yyyy", PT_BR)
            .format(date).toUpperCase(PT_BR);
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
    @Override public void hide() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
    }
    @Override public void dispose() { stage.dispose(); }
}
