package io.github.some_example_name.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayerPotentialDisplay;
import io.github.some_example_name.model.SquadRole;
import io.github.some_example_name.model.TechnicalAttributes;
import io.github.some_example_name.utils.PlayerDevelopmentDialog;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Perfil completo do atleta, conectado ao estado real da carreira. */
public final class PlayerProfileScreen implements Screen {
    private static final String[] TABS = {
        "VISÃO GERAL", "ATRIBUTOS", "CONTRATO", "DESENV.", "HISTÓRICO"
    };
    private final Main game;
    private final Club club;
    private final Player player;
    private final Stage stage;
    private final boolean fromDevelopment;
    private String activeTab = TABS[0];

    public PlayerProfileScreen(Main game, Club club, Player player) {
        this(game, club, player, false);
    }

    public PlayerProfileScreen(Main game, Club club, Player player, boolean fromDevelopment) {
        this.game = game;
        this.club = club;
        this.player = player;
        this.fromDevelopment = fromDevelopment;
        this.stage = new Stage(new ResponsiveViewport());
    }

    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        refresh();
    }

    private void refresh() {
        stage.clear();
        Stack root = new Stack();
        root.setFillParent(true);
        stage.addActor(root);
        root.add(new Image(game.background));

        Table page = ScreenUI.createPage(true);
        String clubName = player.getCurrentClub() == null ? "SEM CLUBE" : player.getCurrentClub().getName();
        page.add(ScreenUI.createHeader(game.skin, player.getName().toUpperCase(Locale.ROOT),
            "#" + player.getSquadNumber() + "  •  " + player.getPosition() + "  •  "
                + player.getNationality() + "  •  " + player.getAge() + " ANOS  •  " + clubName))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();

        Table tabs = ScreenUI.createPanel();
        for (String tab : TABS) {
            TextButton button = ScreenUI.createInteractiveButton(tab, game.skin, "toggle");
            button.setChecked(tab.equals(activeTab));
            button.getLabel().setFontScale(.56f);
            button.getLabel().setColor(tab.equals(activeTab)
                ? StyleFactory.SOFT_YELLOW : StyleFactory.CREME_AGED);
            button.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    activeTab = tab;
                    refresh();
                }
            });
            tabs.add(button).growX().uniformX().height(48f).padRight(7f);
        }
        page.add(tabs).growX().height(70f).padBottom(10f).row();

        Table workspace = new Table();
        workspace.add(createMainPanel()).grow().minWidth(0f).padRight(10f);
        workspace.add(createStatusPanel()).width(375f).growY();
        page.add(workspace).grow().minHeight(0f).row();

        TextButton back = ScreenUI.createInteractiveButton(
            fromDevelopment ? "VOLTAR AO DESENV." : "VOLTAR AO ELENCO", game.skin);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(fromDevelopment ? new SquadDevelopmentScreen(game, club)
                    : new ClubManagementScreen(game, club));
            }
        });
        page.add(back).width(260f).height(46f).left().padTop(10f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, fromDevelopment ? "DESENV." : "ELENCO", true);
    }

    private Table createMainPanel() {
        Table panel = ScreenUI.createPanel();
        panel.top().left().pad(16f);
        Table content = new Table();
        content.top().left();
        switch (activeTab) {
            case "ATRIBUTOS": buildAttributes(content); break;
            case "CONTRATO": buildContract(content); break;
            case "DESENV.": buildDevelopment(content); break;
            case "HISTÓRICO": buildHistory(content); break;
            default: buildOverview(content);
        }
        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        panel.add(scroll).grow();
        return panel;
    }

    private void buildOverview(Table content) {
        section(content, "VISÃO GERAL");
        Table headline = new Table();
        headline.add(ScreenUI.createStatusBox(game.skin, "OVERALL",
            String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW)).growX().padRight(8f);
        headline.add(ScreenUI.createStatusBox(game.skin, "POTENCIAL",
            PlayerPotentialDisplay.forViewer(player, club), ScreenUI.SUCCESS)).growX().padRight(8f);
        headline.add(ScreenUI.createStatusBox(game.skin, "POSIÇÃO",
            player.getPosition(), StyleFactory.getPositionColor(player.getPosition()))).growX();
        content.add(headline).growX().height(95f).padBottom(12f).row();

        content.add(attributeSummary()).growX().height(160f).padBottom(12f).row();
        section(content, "FORMA RECENTE");
        Table form = ScreenUI.createSubtlePanel();
        List<Double> ratings = player.getRecentMatchRatings();
        if (ratings.isEmpty()) {
            form.add(ScreenUI.createSubtitle(game.skin, "Ainda não há notas de partida nesta temporada."))
                .growX().left().pad(12f);
        } else {
            for (int i = ratings.size() - 1; i >= 0; i--) {
                double rating = ratings.get(i);
                form.add(ScreenUI.createStatusBox(game.skin, "JOGO " + (ratings.size() - i),
                    String.format(Locale.US, "%.1f", rating), rating >= 7.5
                        ? ScreenUI.SUCCESS : rating >= 6.0 ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER))
                    .growX().uniformX().padRight(7f);
            }
        }
        content.add(form).growX().height(78f).padBottom(12f).row();

        section(content, "TEMPORADA " + game.league.getCurrentSeason());
        Table season = new Table();
        season.add(stat("JOGOS", String.valueOf(player.getSeasonAppearances()))).growX().uniformX().padRight(7f);
        season.add(stat("GOLS", String.valueOf(player.getSeasonGoals()))).growX().uniformX().padRight(7f);
        season.add(stat("ASSISTÊNCIAS", String.valueOf(player.getSeasonAssists()))).growX().uniformX().padRight(7f);
        season.add(stat("NOTA MÉDIA", rating(player.getSeasonAverageRating()))).growX().uniformX();
        content.add(season).growX().height(86f).padBottom(12f).row();

        Table footer = new Table();
        footer.add(stat("MORAL", player.getMoraleStatus() + "  " + player.getMoraleTrendSymbol()))
            .growX().padRight(8f);
        footer.add(stat("CONTRATO", player.getRemainingContractYears(game.league.getCurrentSeason())
            + " ano(s)  •  " + salary(player.getAnnualSalary()) + "/ano")).growX();
        content.add(footer).growX().height(82f);
    }

    private void buildAttributes(Table content) {
        section(content, "ATRIBUTOS TÉCNICOS");
        TechnicalAttributes attributes = player.getTechnicalAttributes();
        addAttribute(content, "ATAQUE", attributes.getAtaque());
        addAttribute(content, "PASSE", attributes.getPasse());
        addAttribute(content, "DEFESA", attributes.getDefesa());
        addAttribute(content, "FÍSICO", attributes.getFisico());
        addAttribute(content, "DRIBLE", attributes.getDrible());
        addAttribute(content, "GOLEIRO", attributes.getGoleiro());
        content.add(ScreenUI.createSubtitle(game.skin,
            "OVR reflete a posição principal e o desenvolvimento desses atributos."))
            .left().padTop(18f);
    }

    private void buildContract(Table content) {
        section(content, "CONTRATO E PAPEL NO ELENCO");
        data(content, "Clube", player.getCurrentClub() == null ? "Sem clube" : player.getCurrentClub().getName());
        data(content, "Papel esperado", player.getSquadRole().getLabel());
        data(content, "Salário anual", salary(player.getAnnualSalary()));
        data(content, "Término", String.valueOf(player.getContractEndYear()));
        data(content, "Restante", player.getRemainingContractYears(game.league.getCurrentSeason()) + " ano(s)");
        data(content, "Negociação", player.canNegotiateContract(game.league.getCurrentSeason())
            ? "Disponível" : "Indisponível no momento");
        if (player.getCurrentClub() == club) {
            TextButton contracts = ScreenUI.createPrimaryButton(game.skin, "ABRIR CONTRATOS");
            contracts.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    game.setScreen(new ContractRenewalScreen(game, club));
                }
            });
            content.add(contracts).width(260f).height(48f).left().padTop(18f).row();
        }
    }

    private void buildDevelopment(Table content) {
        section(content, "DESENVOLVIMENTO");
        data(content, "Overall atual", String.valueOf(player.getOverall()));
        data(content, "Potencial", PlayerPotentialDisplay.forViewer(player, club));
        data(content, "Evolução na temporada", signed(player.getSeasonOverallGrowth()) + " OVR");
        data(content, "Foco de treino", player.getDevelopmentFocus().getLabel());
        data(content, "Progresso", player.getDevelopmentPercent() + "%");
        data(content, "Jogos / minutos", player.getSeasonAppearances() + " / " + player.getSeasonMinutes());
        if (player.getCurrentClub() == club) {
            TextButton focus = ScreenUI.createPrimaryButton(game.skin, "ALTERAR FOCO");
            focus.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    new PlayerDevelopmentDialog(game.skin, player, club).show(stage);
                }
            });
            content.add(focus).width(260f).height(48f).left().padTop(18f).row();
        }
        section(content, "EVOLUÇÃO ANUAL DE OVR");
        Map<Integer, Integer> years = player.getYearlyDevelopmentHistory();
        if (years.isEmpty()) content.add(ScreenUI.createSubtitle(game.skin,
            "O histórico anual aparecerá após a primeira temporada concluída.")).left().row();
        for (Map.Entry<Integer, Integer> year : years.entrySet()) {
            data(content, String.valueOf(year.getKey()), "OVR " + year.getValue());
        }
    }

    private void buildHistory(Table content) {
        section(content, "HISTÓRICO NA WFL");
        LeagueHistory.PlayerCareer career = game.league.getHistory().getPlayerCareer(player.getId());
        if (career == null || career.getSeasons().isEmpty()) {
            content.add(ScreenUI.createSubtitle(game.skin,
                "Ainda não há temporadas encerradas registradas para este atleta."))
                .left().padBottom(14f).row();
        } else {
            Table totals = new Table();
            totals.add(stat("JOGOS", String.valueOf(career.getAppearances()))).growX().uniformX().padRight(7f);
            totals.add(stat("GOLS", String.valueOf(career.getGoals()))).growX().uniformX().padRight(7f);
            totals.add(stat("ASSIST.", String.valueOf(career.getAssists()))).growX().uniformX().padRight(7f);
            totals.add(stat("TÍTULOS", String.valueOf(career.getTitles()))).growX().uniformX();
            content.add(totals).growX().height(80f).padBottom(14f).row();
            for (LeagueHistory.PlayerSeason season : career.getSeasons()) {
                data(content, String.valueOf(season.getYear()) + "  •  " + season.getClubName(),
                    season.getAppearances() + " J  •  " + season.getGoals() + " G  •  "
                        + season.getAssists() + " A  •  OVR " + season.getOverall()
                        + "  •  NOTA " + rating(season.getAverageRating()));
            }
        }
        section(content, "MOMENTOS RECENTES");
        List<Player.MoraleEvent> events = player.getRecentMoraleEvents();
        if (events.isEmpty()) content.add(ScreenUI.createSubtitle(game.skin,
            "Nenhum evento pessoal registrado recentemente.")).left().row();
        for (Player.MoraleEvent event : events) {
            data(content, event.getReason(), signed(event.getDelta()) + " moral");
        }
    }

    private Table createStatusPanel() {
        Table panel = ScreenUI.createPanel();
        panel.top().left().pad(18f);
        panel.add(ScreenUI.createSectionTitle(game.skin, "STATUS")).growX().left().row();
        panel.add(ScreenUI.createBoldValue(game.skin, player.getSquadRole().getLabel(),
            StyleFactory.SOFT_YELLOW, Align.left)).growX().left().padTop(12f).row();
        panel.add(ScreenUI.createSubtitle(game.skin, player.canPlay() ? "Disponível para jogar"
            : player.isInjured() ? "Lesionado" : "Suspenso")).growX().left().padTop(5f).row();
        panel.add(ScreenUI.createSubtitle(game.skin, "Condição física: " + player.getFatigue() + "%"))
            .growX().left().padTop(5f).row();
        panel.add(ScreenUI.createSectionTitle(game.skin, "EXPECTATIVA"))
            .growX().left().padTop(26f).row();
        panel.add(ScreenUI.createSubtitle(game.skin, expectation(player.getSquadRole())))
            .growX().left().padTop(8f).row();
        panel.add(ScreenUI.createSectionTitle(game.skin, "SATISFAÇÃO"))
            .growX().left().padTop(26f).row();
        double minutesRatio = player.getPlayingTimeSatisfactionRatio();
        statusLine(panel, Double.isNaN(minutesRatio) ? "SEM DADOS  •  Tempo de jogo"
            : minutesRatio >= .68 ? "OK  •  Tempo de jogo" : "ATENÇÃO  •  Poucos minutos",
            Double.isNaN(minutesRatio) || minutesRatio >= .68);
        int teamMood = player.getCurrentClub() == null ? 0 : player.getCurrentClub().getSquadMoraleModifier();
        statusLine(panel, teamMood >= 0 ? "OK  •  Ambiente da equipe" : "ATENÇÃO  •  Resultados da equipe", teamMood >= 0);
        int years = player.getRemainingContractYears(game.league.getCurrentSeason());
        statusLine(panel, years > 1 ? "OK  •  Contrato estável" : "ATENÇÃO  •  Renovação próxima", years > 1);
        panel.add(ScreenUI.createSectionTitle(game.skin, "MORAL"))
            .growX().left().padTop(26f).row();
        panel.add(ScreenUI.createBoldValue(game.skin,
            player.getMoraleStatus() + "  " + player.getMorale() + "  " + player.getMoraleTrendSymbol(),
            player.getMorale() >= 60 ? ScreenUI.SUCCESS : player.getMorale() >= 40
                ? ScreenUI.WARNING : ScreenUI.DANGER, Align.left)).growX().left().padTop(8f).row();
        panel.add().expandY().row();
        if (player.getCurrentClub() == club) {
            TextButton number = ScreenUI.createSecondaryButton(game.skin,
                "ALTERAR CAMISA  #" + player.getSquadNumber());
            number.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { showNumberEditor(); }
            });
            panel.add(number).growX().height(45f);
        }
        return panel;
    }

    private void showNumberEditor() {
        Dialog dialog = new Dialog("NÚMERO DA CAMISA", game.skin);
        dialog.setModal(true);
        TextField number = new TextField(String.valueOf(player.getSquadNumber()), game.skin);
        number.setTextFieldFilter(new TextField.TextFieldFilter.DigitsOnlyFilter());
        number.setMaxLength(2);
        Label feedback = ScreenUI.createSubtitle(game.skin, "Escolha um número livre entre 1 e 99.");
        dialog.getContentTable().add(number).width(150f).height(45f).pad(15f).row();
        dialog.getContentTable().add(feedback).width(420f).padBottom(12f).row();
        TextButton save = ScreenUI.createPrimaryButton(game.skin, "CONFIRMAR");
        save.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                int chosen;
                try { chosen = Integer.parseInt(number.getText()); }
                catch (NumberFormatException invalid) { chosen = 0; }
                if (chosen < 1 || chosen > 99 || !club.changeSquadNumber(player, chosen)) {
                    feedback.setText("Número inválido ou já usado pelo elenco.");
                    feedback.setColor(ScreenUI.DANGER);
                    return;
                }
                dialog.hide();
                refresh();
            }
        });
        dialog.getButtonTable().add(save).width(180f).height(44f).pad(8f);
        dialog.button("CANCELAR", false);
        dialog.show(stage);
        stage.setKeyboardFocus(number);
    }

    private Table attributeSummary() {
        Table summary = ScreenUI.createSubtlePanel();
        summary.top();
        summary.add(ScreenUI.createSectionTitle(game.skin, "ATRIBUTOS-CHAVE"))
            .colspan(3).growX().left().padBottom(8f).row();
        TechnicalAttributes a = player.getTechnicalAttributes();
        summary.add(stat("ATA", String.valueOf(a.getAtaque()))).growX().uniformX().padRight(7f);
        summary.add(stat("PAS", String.valueOf(a.getPasse()))).growX().uniformX().padRight(7f);
        summary.add(stat("DEF", String.valueOf(a.getDefesa()))).growX().uniformX().row();
        summary.add(stat("FIS", String.valueOf(a.getFisico()))).growX().uniformX().padTop(7f).padRight(7f);
        summary.add(stat("DRI", String.valueOf(a.getDrible()))).growX().uniformX().padTop(7f).padRight(7f);
        summary.add(stat("GK", String.valueOf(a.getGoleiro()))).growX().uniformX().padTop(7f);
        return summary;
    }

    private void addAttribute(Table content, String name, int value) {
        Table row = ScreenUI.createRow(value);
        row.add(ScreenUI.createBoldValue(game.skin, name, StyleFactory.CREME_AGED, Align.left))
            .width(160f).padLeft(12f);
        row.add(ScreenUI.createBlockProgress(game.skin, value, 20,
            value >= 80 ? ScreenUI.SUCCESS : value >= 60 ? StyleFactory.SOFT_YELLOW : ScreenUI.MUTED_TEXT))
            .growX().height(16f).padRight(18f);
        row.add(ScreenUI.createBoldValue(game.skin, String.valueOf(value),
            StyleFactory.SOFT_YELLOW, Align.center)).width(70f);
        content.add(row).growX().height(62f).padBottom(7f).row();
    }

    private void section(Table content, String text) {
        content.add(ScreenUI.createSectionTitle(game.skin, text))
            .growX().left().padBottom(12f).row();
    }

    private void data(Table content, String name, String value) {
        Table row = ScreenUI.createRow(content.getRows());
        row.add(ScreenUI.createSubtitle(game.skin, name)).width(245f).left().padLeft(12f);
        Label detail = ScreenUI.createBoldValue(game.skin, value, StyleFactory.CREME_AGED, Align.left);
        detail.setWrap(true);
        detail.setFontScale(.55f);
        row.add(detail).growX().left().padRight(10f);
        content.add(row).growX().height(55f).padBottom(5f).row();
    }

    private Table stat(String name, String value) {
        return ScreenUI.createStatusBox(game.skin, name, value, StyleFactory.SOFT_YELLOW);
    }

    private void statusLine(Table panel, String text, boolean positive) {
        Label label = ScreenUI.createSubtitle(game.skin, text);
        label.setColor(positive ? ScreenUI.SUCCESS : ScreenUI.WARNING);
        panel.add(label).growX().left().padTop(12f).row();
    }

    private String expectation(SquadRole role) {
        switch (role) {
            case STAR: return "Titular absoluto";
            case IMPORTANT: return "Titular frequente";
            case ROTATION: return "Minutos regulares";
            case RESERVE: return "Participação ocasional";
            case PROSPECT: return "Desenvolvimento gradual";
            default: return "Cobertura do elenco";
        }
    }

    private String salary(long annual) {
        return String.format(Locale.US, "WFL$ %.2fM", annual / 1_000_000d);
    }

    private String rating(double value) {
        return value <= 0 ? "—" : String.format(Locale.US, "%.1f", value);
    }

    private String signed(int value) { return value > 0 ? "+" + value : String.valueOf(value); }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }
    @Override public void dispose() { stage.dispose(); }
}
