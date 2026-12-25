package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueExpansionService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubCrest;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.Motion;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StageLights;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Proteção manual do clube do usuário; as outras franquias escolhem automaticamente. */
public final class ExpansionDraftDialog {
    private static final int COLUMNS = 4;

    private final Main game;
    private final Club club;
    private final Runnable completed;
    private final List<Club> newcomers;
    private final Set<Player> protectedPlayers = new HashSet<>();
    private final List<Player> players;
    private final int required;
    private final Dialog dialog;
    private final Table grid = new Table(), counter = new Table();
    private final Label message;
    private TextButton confirm;

    public static void show(Stage stage, Main game, Club club, Runnable completed) {
        int year = game.league.getCurrentSeason() + 1;
        List<Club> newcomers = LeagueExpansionService.prepare(game.league, year);
        if (newcomers.contains(club) || (game.league.getExpansionSession() != null && game.league.getExpansionSession().year == year)) {
            ExpansionRosterDialog.show(stage, game, club, completed);
            return;
        }
        new ExpansionDraftDialog(stage, game, club, newcomers, year, completed);
    }

    private ExpansionDraftDialog(Stage stage, Main game, Club club, List<Club> newcomers, int year, Runnable completed) {
        this.game = game;
        this.club = club;
        this.newcomers = newcomers;
        this.completed = completed;
        required = LeagueExpansionService.protectionLimit(club);
        protectedPlayers.addAll(LeagueExpansionService.suggestedProtection(club));
        players = new ArrayList<>(club.getSquad());
        players.sort(Comparator.comparingInt(Player::getOverall).reversed().thenComparing(Player::getName));

        dialog = new GameDialog("", game.skin);
        dialog.setName("expansion-protection-dialog");
        dialog.setModal(true);
        Table content = dialog.getContentTable();
        content.pad(10f, 14f, 4f, 14f);
        content.add(ExpansionStage.band(null, new StageLights(), hero(year))).growX().height(204f).padBottom(12f).row();
        content.add(counter).growX().height(52f).padBottom(8f).row();
        ScrollPane scroll = new ScrollPane(grid, game.skin);
        scroll.setName("expansion-protection-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        content.add(scroll).grow().minHeight(0f).row();
        message = ExpansionStage.text(game.skin, "", ScreenUI.TEXT_VALUE, ScreenUI.WARNING, Align.center);
        content.add(message).growX().height(34f);

        Table actions = dialog.getButtonTable();
        action(actions, ScreenUI.createSecondaryButton(game.skin, "VOLTAR"), 200f, dialog::hide);
        action(actions, ScreenUI.createSecondaryButton(game.skin, "USAR SUGESTÃO DA COMISSÃO"), 380f, () -> protect(LeagueExpansionService.suggestedProtection(club)));
        action(actions, ScreenUI.createSecondaryButton(game.skin, "LIMPAR"), 180f, () -> protect(new ArrayList<>()));
        confirm = action(actions, ScreenUI.createPrimaryButton(game.skin, "CONFIRMAR E IR AO DRAFT"), 420f, this::confirm);
        confirm.setName("expansion-protection-confirm");

        refresh();
        dialog.show(stage);
        dialog.setSize(stage.getWidth() - 120f, stage.getHeight() - 40f);
        dialog.setPosition(60f, 20f);
    }

    /** As franquias que chegam, com o escudo grande: é delas que o elenco está sendo protegido. */
    private Table hero(int year) {
        Table hero = new Table();
        hero.pad(10f, 30f, 10f, 30f);
        Table copy = new Table();
        copy.left();
        copy.add(ExpansionStage.text(game.skin, "WFL EXPANSION • " + year, ScreenUI.TEXT_VALUE, StyleFactory.SOFT_YELLOW, Align.left)).growX().row();
        copy.add(ExpansionStage.title(game.skin, newcomers.size() > 1 ? "NOVAS FRANQUIAS ESTÃO CHEGANDO" : "UMA NOVA FRANQUIA ESTÁ CHEGANDO",
            ScreenUI.TEXT_TITLE, Color.WHITE)).growX().minWidth(0f).padTop(2f).padBottom(6f).row();
        Label rules = ScreenUI.createSubtitle(game.skin, "Elas montam o elenco com quem ficar exposto. Proteja " + required
            + " jogadores: seu clube perde no máximo " + LeagueExpansionService.MAX_LOSSES_PER_CLUB
            + ". Quem for escolhido leva o contrato junto.");
        rules.setColor(StyleFactory.CREME_AGED);
        rules.setWrap(true);
        copy.add(rules).growX().minWidth(0f);
        hero.add(copy).growX().minWidth(0f).padRight(30f);
        int order = 0;
        for (Club newcomer : newcomers) {
            ClubColors colors = ClubColors.of(newcomer);
            Table card = new Table();
            card.add(new ClubCrest(newcomer).glow(new Color(colors.accent.r, colors.accent.g, colors.accent.b, .45f))).size(152f).row();
            card.add(ExpansionStage.text(game.skin, newcomer.getName().toUpperCase(Locale.ROOT), ScreenUI.TEXT_VALUE, Color.WHITE, Align.center)).width(250f);
            Motion.reveal(card, .25f + order++ * .25f);
            hero.add(card).width(260f);
        }
        return hero;
    }

    private void protect(Collection<Player> chosen) {
        protectedPlayers.clear();
        protectedPlayers.addAll(chosen);
        message.setText("");
        refresh();
    }

    private void refresh() {
        int count = protectedPlayers.size();
        boolean ready = count == required;
        counter.clearChildren();
        counter.add(ExpansionStage.title(game.skin, count + " / " + required, ScreenUI.TEXT_SUBTITLE, ready ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW)).padRight(14f);
        counter.add(ExpansionStage.text(game.skin, "PROTEGIDOS", ScreenUI.TEXT_VALUE, StyleFactory.CREME_AGED, Align.left)).padRight(20f);
        counter.add(ExpansionStage.pips(count, required, 26f, ready ? ScreenUI.SUCCESS : StyleFactory.GOLD)).left().expandX();
        counter.add(ExpansionStage.text(game.skin, (players.size() - count) + " EXPOSTOS", ScreenUI.TEXT_VALUE, ScreenUI.WARNING, Align.right)).right();
        confirm.setDisabled(!ready);

        grid.clearChildren();
        grid.top();
        for (int index = 0; index < players.size(); index++) {
            grid.add(card(players.get(index))).growX().uniformX().minWidth(0f).height(84f).pad(0f, 0f, 8f, 8f);
            if (index % COLUMNS == COLUMNS - 1) grid.row();
        }
    }

    private Table card(final Player player) {
        boolean safe = protectedPlayers.contains(player);
        Table card = new Table();
        card.setName("expansion-protect-" + player.getId());
        card.setTouchable(Touchable.enabled);
        card.background(StyleFactory.createRoundedPanel(safe ? StyleFactory.SELECTED : StyleFactory.SURFACE_DEEP, safe ? StyleFactory.GOLD : StyleFactory.BORDER_SUBTLE));
        card.pad(6f, 10f, 6f, 12f);
        PlayerPortrait portrait = new PlayerPortrait(player);
        if (!safe) portrait.getColor().a = .55f;
        card.add(portrait).size(68f).padRight(10f);
        Table copy = new Table();
        copy.left();
        copy.add(ExpansionStage.text(game.skin, player.getName(), ScreenUI.TEXT_BODY, safe ? Color.WHITE : StyleFactory.TEXT_SECONDARY, Align.left)).growX().minWidth(0f).row();
        Table facts = new Table();
        facts.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).width(48f).height(22f).padRight(8f);
        facts.add(ScreenUI.createSubtitle(game.skin, player.getAge() + " anos"));
        copy.add(facts).left().padTop(3f).row();
        copy.add(ExpansionStage.text(game.skin, safe ? "✓ PROTEGIDO" : "EXPOSTO", ScreenUI.TEXT_CAPTION, safe ? ScreenUI.SUCCESS : ScreenUI.WARNING, Align.left)).left().padTop(3f);
        card.add(copy).growX().minWidth(0f);
        Label overall = ExpansionStage.title(game.skin, String.valueOf(player.getOverall()), ScreenUI.TEXT_HEADING, safe ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED);
        card.add(overall).right();
        card.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { toggle(player); }
        });
        return card;
    }

    private void toggle(Player player) {
        message.setText("");
        if (!protectedPlayers.remove(player)) {
            if (protectedPlayers.size() >= required) {
                message.setText("As " + required + " proteções já foram usadas. Exponha alguém antes de proteger " + player.getName() + ".");
                return;
            }
            protectedPlayers.add(player);
        }
        refresh();
    }

    private void confirm() {
        if (protectedPlayers.size() != required) return;
        try {
            LeagueExpansionService.beginSession(game.league, club, protectedPlayers);
        } catch (IllegalArgumentException failure) {
            message.setText(failure.getMessage());
            return;
        }
        Stage stage = dialog.getStage();
        dialog.hide();
        ExpansionRosterDialog.show(stage, game, club, protectedPlayers, completed);
    }

    private static TextButton action(Table actions, final TextButton button, float width, final Runnable callback) {
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { if (!button.isDisabled()) callback.run(); }
        });
        actions.add(button).width(width).height(50f).padLeft(8f);
        return button;
    }
}
