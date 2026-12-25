package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeDesk;
import io.github.some_example_name.model.TradeMarketSearchEvaluator;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.model.TradeRosterImpactEvaluator;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.utils.GameDialog;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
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
import io.github.some_example_name.model.SeasonCalendar;
import io.github.some_example_name.model.TradeRecord;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Entrada do mercado: necessidades dos clubes, lista de trocas do usuário e histórico. */
public class TradeHubScreen implements Screen {
    private static final int HISTORY_LIMIT = 8;

    private final Main game;
    private final Club userClub;
    private final Stage stage;
    private final Map<Club, Texture> crests = new HashMap<>();
    private boolean clubHistory;

    public TradeHubScreen(Main game, Club userClub) {
        this.game = game;
        this.userClub = userClub;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
        refreshUI();
        IncomingTradeOfferDialog.showPending(stage, game, userClub);
    }

    private void refreshUI() {
        io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName());
        stage.clear();

        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);

        Image background = new Image(game.background);
        background.setFillParent(true);
        root.add(background);

        Table page = ScreenUI.createPage(true);
        page.add(ScreenUI.createHeader(
                game.skin,
                "TROCAS ENTRE CLUBES",
                "TEMPORADA " + game.league.getCurrentSeason() + " • "
                    + SeasonCalendar.getTradeStatus(game.league, userClub)
            ))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();

        Table side = new Table();
        side.add(createTransferList()).growX().height(372f).padBottom(10f).row();
        side.add(createHistoryPanel()).grow();
        Table body = new Table();
        body.add(createMarketPanel()).grow().padRight(10f);
        body.add(side).width(730f).growY();
        page.add(body).grow().padBottom(10f).row();

        TextButton openTradeCenter = ScreenUI.createPrimaryButton(game.skin, "MONTAR PROPOSTA");
        openTradeCenter.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new TradeScreen(game, userClub));
            }
        });

        TextButton searchPlayers = ScreenUI.createInteractiveButton("BUSCAR JOGADORES", game.skin);
        searchPlayers.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new TradePlayerSearchScreen(game, userClub));
            }
        });

        Table actions = new Table();
        if ("OFFSEASON".equals(game.league.getCurrentStage())) {
            TextButton back = ScreenUI.createInteractiveButton("← VOLTAR À OFF SEASON", game.skin);
            back.addListener(new ClickListener(){ @Override public void clicked(InputEvent e,float x,float y){ game.setScreen(new OffSeasonScreen(game, userClub)); }});
            actions.add(back).width(240f).height(48f).padRight(8f);
        }
        actions.add(searchPlayers).width(260f).height(50f).padRight(8f);
        actions.add(openTradeCenter).width(310f).height(52f);
        page.add(actions).center();

        root.add(page);
        NavigationDrawer.attach(stage, game, userClub, "TROCAS");
        io.github.some_example_name.utils.ScrollPositionMemory.restore(stage, getClass().getName());
    }

    // =========================================================
    // O QUE OS CLUBES PROCURAM
    // =========================================================

    private Table createMarketPanel() {
        List<Club> clubs = new ArrayList<>(game.league.getClubs());
        clubs.remove(userClub);
        Map<Club, Player> matches = new HashMap<>();
        for (Club club : clubs) matches.put(club, bestMatch(club));
        clubs.sort(Comparator.comparingInt((Club club) -> interestIn(club, matches.get(club))).reversed());

        Table list = new Table();
        list.top();
        for (Club club : clubs) list.add(createClubRow(club, matches.get(club))).growX().padBottom(6f).row();
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);

        Table panel = ScreenUI.createPanel();
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "O QUE OS CLUBES PROCURAM")).left().expandX();
        panel.add(ScreenUI.createSubtitle(game.skin, "Primeiro, quem mais precisa do que você tem")).right().row();
        panel.add(scroll).colspan(2).grow().padTop(9f);
        return panel;
    }

    private Table createClubRow(Club club, Player match) {
        ClubNeedEvaluator.TeamPhase phase = ClubNeedEvaluator.getTeamPhase(club);
        TradeDesk desk = game.league.getTradeDesk();
        int closed = desk.daysClosed(club, game.league.getCurrentDate());

        Table identity = new Table();
        identity.left();
        identity.add(ScreenUI.createBoldValue(game.skin, club.getName(), StyleFactory.CREME_AGED, Align.left)).left();
        identity.add(ScreenUI.createBadge(game.skin, TradeText.phase(phase), TradeText.phaseColor(phase)))
            .height(24f).padLeft(10f).left().expandX().row();
        Label wants = ScreenUI.createSubtitle(game.skin, TradeText.seeking(club) + "  •  " + TradeText.appetite(phase));
        wants.setEllipsis(true);
        identity.add(wants).colspan(2).minWidth(0f).growX().left().padTop(3f).padRight(12f);

        Table fit = new Table();
        fit.add(ScreenUI.createSubtitle(game.skin, "SEU TRUNFO")).right().row();
        fit.add(ScreenUI.createBoldValue(game.skin, match == null ? "—" : ScreenUI.shorten(match.getName(), 20) + "  "
            + match.getPosition() + " " + match.getOverall(), StyleFactory.SOFT_YELLOW, Align.right)).right().padTop(2f);

        TextButton negotiate = ScreenUI.createSecondaryButton(game.skin, closed > 0 ? "VOLTA EM " + closed + "D" : "NEGOCIAR");
        negotiate.setDisabled(closed > 0);
        negotiate.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (closed > 0) return;
                TradeOffer offer = new TradeOffer(userClub, club);
                if (match != null) offer.addPlayerToGive(match);
                game.setScreen(new TradeScreen(game, userClub, offer));
            }
        });

        Table row = ScreenUI.createSubtlePanel();
        row.pad(9f, 12f, 9f, 10f);
        row.add(crest(club)).size(48f).padRight(12f);
        row.add(identity).minWidth(0f).growX().left();
        row.add(fit).width(230f).right().padLeft(8f);
        row.add(negotiate).width(140f).height(44f).padLeft(14f);
        return row;
    }

    /** Quem do seu elenco mais ajuda o clube sem desmontar o seu time. */
    private Player bestMatch(Club club) {
        Player best = null;
        int bestScore = Integer.MIN_VALUE;
        List<String> needs = ClubNeedEvaluator.topNeeds(club, 4);
        for (Player player : userClub.getSquad()) {
            if (player.isFreeAgent(game.league.getCurrentSeason()) || player.getTradeBlockedDays() > 0) continue;
            int score = interestIn(club, player) + (needs.contains(player.getPosition()) ? 25 : 0);
            if (score > bestScore) {
                bestScore = score;
                best = player;
            }
        }
        return best;
    }

    private int interestIn(Club club, Player player) {
        if (player == null) return 0;
        double cost = TradeRosterImpactEvaluator.getRetentionPremium(userClub, player) - 1d;
        int listed = game.league.getTradeDesk().isListed(player) ? 10 : 0;
        return TradeMarketSearchEvaluator.fitScore(club, player) + listed - (int) Math.round(cost * 60d);
    }

    private Actor crest(Club club) {
        Texture texture = crests.get(club);
        if (texture == null && club.getLogoPath() != null && Gdx.files.internal(club.getLogoPath()).exists()) {
            texture = ClubLogoAssets.load(club.getLogoPath());
            crests.put(club, texture);
        }
        return texture == null ? new Actor() : new Image(texture);
    }

    // =========================================================
    // LISTA DE TROCAS
    // =========================================================

    private Table createTransferList() {
        List<Player> listed = game.league.getTradeDesk().listedPlayers(userClub);
        Table panel = ScreenUI.createPanel();
        panel.setName("trade-list");
        panel.top();
        panel.add(ScreenUI.createSectionTitle(game.skin, "SUA LISTA DE TROCAS")).left().expandX();
        panel.add(ScreenUI.createSubtitle(game.skin, listed.size() + "/" + TradeDesk.MAX_LISTED + " à disposição")).right().row();

        for (Player player : listed) panel.add(createListedRow(player)).colspan(2).growX().height(44f).padTop(5f).row();
        if (listed.size() < TradeDesk.MAX_LISTED) {
            TextButton add = ScreenUI.createSecondaryButton(game.skin, "+ COLOCAR JOGADOR À DISPOSIÇÃO");
            add.setName("trade-list-add");
            add.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { chooseListed(); }
            });
            panel.add(add).colspan(2).growX().height(44f).padTop(5f).row();
        }
        Label hint = ScreenUI.createSubtitle(game.skin, "Cada nome na lista aumenta a chance de receber propostas, e elas miram nele primeiro.");
        hint.setWrap(true);
        panel.add(hint).colspan(2).growX().padTop(8f);
        return panel;
    }

    private Table createListedRow(Player player) {
        Table row = ScreenUI.createSubtlePanel();
        row.pad(4f, 10f, 4f, 6f);
        row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(56f).height(25f);
        row.add(ScreenUI.createBoldValue(game.skin, ScreenUI.shorten(player.getName(), 26), Color.WHITE, Align.left))
            .left().expandX().padLeft(10f);
        row.add(ScreenUI.createBoldValue(game.skin, "OVR " + player.getOverall(), StyleFactory.SOFT_YELLOW, Align.right)).padRight(12f);
        TextButton remove = ScreenUI.createSecondaryButton(game.skin, "RETIRAR");
        remove.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { toggle(player); }
        });
        row.add(remove).width(110f).height(34f);
        return row;
    }

    private void chooseListed() {
        GameDialog dialog = new GameDialog("COLOCAR À DISPOSIÇÃO", game.skin);
        dialog.setName("trade-list-picker");
        Table list = new Table();
        list.top();
        List<Player> players = new ArrayList<>(userClub.getSquad());
        players.sort(Comparator.comparingInt(Player::getOverall).reversed());
        int index = 0;
        for (Player player : players) {
            if (game.league.getTradeDesk().isListed(player) || player.isFreeAgent(game.league.getCurrentSeason())) continue;
            Table row = ScreenUI.createRow(index++);
            row.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
                .width(58f).height(25f).padLeft(8f);
            row.add(PlayerPortrait.beside(player, 40f, ScreenUI.createBoldValue(game.skin, player.getName(), Color.WHITE, Align.left))).left().expandX().padLeft(10f);
            row.add(ScreenUI.createSubtitle(game.skin, player.getAge() + " anos  •  impacto "
                + TradeRosterImpactEvaluator.getLineupImpactLabel(userClub, player).toLowerCase(Locale.ROOT))).padRight(14f);
            row.add(ScreenUI.createBoldValue(game.skin, "OVR " + player.getOverall(), StyleFactory.SOFT_YELLOW, Align.right)).width(80f).padRight(12f);
            row.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    dialog.hide();
                    toggle(player);
                }
            });
            list.add(row).growX().height(48f).padBottom(4f).row();
        }
        ScrollPane scroll = new ScrollPane(list, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        dialog.getContentTable().add(scroll).width(720f).height(540f);
        dialog.button(ScreenUI.createSecondaryButton(game.skin, "VOLTAR"), true);
        dialog.show(stage);
    }

    private void toggle(Player player) {
        game.league.getTradeDesk().toggleListed(userClub, player);
        game.requestAutosave();
        refreshUI();
    }

    // =========================================================
    // HISTÓRICO
    // =========================================================

    private Table createHistoryPanel() {
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table heading = new Table();
        heading.add(ScreenUI.createSectionTitle(game.skin, "TROCAS DA TEMPORADA")).left().expandX();
        for (boolean club : new boolean[] {false, true}) {
            TextButton tab = ScreenUI.createSecondaryButton(game.skin, club ? "SEU CLUBE" : "LIGA");
            ScreenUI.setSelected(tab, clubHistory == club);
            tab.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    clubHistory = club;
                    refreshUI();
                }
            });
            heading.add(tab).width(130f).height(36f).padLeft(6f);
        }
        panel.add(heading).growX().padBottom(8f).row();

        List<TradeRecord> records = recentTrades(clubHistory);
        Table entries = new Table();
        entries.top();
        if (records.isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin, clubHistory
                ? "Seu clube ainda não realizou trocas nesta temporada."
                : "Nenhuma troca foi registrada nesta temporada.");
            empty.setAlignment(Align.center);
            entries.add(empty).growX().pad(32f);
        }
        for (TradeRecord record : records) entries.add(createTradeCard(record)).growX().padBottom(7f).row();

        ScrollPane scroll = new ScrollPane(entries, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow();
        return panel;
    }

    private Table createTradeCard(TradeRecord record) {
        Table card = ScreenUI.createSubtlePanel();
        card.pad(10f, 12f, 9f, 12f);

        String firstName = record.getFirstClub() != null ? record.getFirstClub().getName() : "Clube";
        String secondName = record.getSecondClub() != null ? record.getSecondClub().getName() : "Clube";
        card.add(ScreenUI.createBoldValue(
                game.skin, firstName + "  ⇄  " + secondName, StyleFactory.CREME_AGED, Align.left
            )).left().expandX();
        card.add(ScreenUI.createSubtitle(game.skin, formatDate(record.getDate()) + " • " + record.getSeason()))
            .right().row();

        card.add(createAssetText(firstName + " enviou: ", record.getFirstClubAssets()))
            .colspan(2).growX().left().padTop(5f).row();
        card.add(createAssetText(secondName + " enviou: ", record.getSecondClubAssets()))
            .colspan(2).growX().left().padTop(2f);
        return card;
    }

    private Label createAssetText(String prefix, List<String> assets) {
        Label label = ScreenUI.createSubtitle(game.skin, prefix + joinAssets(assets));
        label.setWrap(true);
        label.setColor(StyleFactory.TEXT_MUTED);
        return label;
    }

    private List<TradeRecord> recentTrades(boolean onlyUserClub) {
        List<TradeRecord> records = new ArrayList<>();
        for (TradeRecord record : game.league.getTradeHistory()) {
            if (!onlyUserClub || record.involves(userClub)) records.add(record);
            if (records.size() == HISTORY_LIMIT) break;
        }
        return records;
    }

    private String joinAssets(List<String> assets) {
        if (assets == null || assets.isEmpty()) return "nenhum ativo";
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < assets.size(); index++) {
            if (index > 0) text.append(" • ");
            text.append(assets.get(index));
        }
        return text.toString();
    }

    private String formatDate(Date date) {
        return date == null ? "Data não registrada" : new SimpleDateFormat("dd/MM", Locale.US).format(date);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { io.github.some_example_name.utils.ScrollPositionMemory.capture(stage, getClass().getName()); }

    @Override
    public void dispose() {
        stage.dispose();
        for (Texture crest : crests.values()) crest.dispose();
    }
}
