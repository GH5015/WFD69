package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.utils.PlayerPortrait;
import io.github.some_example_name.model.TradeValueCalculator;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.LineChart;
import io.github.some_example_name.utils.RadarChart;
import java.util.ArrayList;
import io.github.some_example_name.model.Money;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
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
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.LeagueHistory;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.PlayerPotentialDisplay;
import io.github.some_example_name.model.PlayingTimePromise;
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
        "VISÃO GERAL", "CARREIRA", "DESENVOLVIMENTO", "CONTRATO"
    };
    private final Main game;
    private final Club club;
    private final Player player;
    private final Stage stage;
    private final boolean fromDevelopment;
    private final Color accent;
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
        Club owner = player.getCurrentClub() == null ? club : player.getCurrentClub();
        accent = ClubColors.of(owner).accent;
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
            player.getNationality() + "  •  " + player.getAge() + " ANOS  •  " + clubName))
            .growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10f).row();

        Table tabs = ScreenUI.createPanel();
        for (String tab : TABS) {
            TextButton button = ScreenUI.createInteractiveButton(tab, game.skin, "toggle");
            button.setChecked(tab.equals(activeTab));
            button.getLabel().setFontScale(ScreenUI.TEXT_BODY);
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
        workspace.add(createCard()).width(360f).growY().padRight(10f);
        workspace.add(createContent()).grow().minWidth(0f);
        page.add(workspace).grow().minHeight(0f).row();

        TextButton back = ScreenUI.createInteractiveButton(
            fromDevelopment ? "VOLTAR AO TREINO" : "VOLTAR AO ELENCO", game.skin);
        back.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(fromDevelopment ? new SquadDevelopmentScreen(game, club)
                    : new ClubManagementScreen(game, club));
            }
        });
        page.add(back).width(260f).height(46f).left().padTop(10f);
        root.add(page);
        NavigationDrawer.attach(stage, game, club, fromDevelopment ? "DESENV." : "ELENCO");
    }

    // ---------------------------------------------------------------- cartão

    /** Fica sempre à vista: quem é, como está e o que espera do clube. */
    private Table createCard() {
        Table card = ScreenUI.createPanel();
        card.top().pad(16f);
        Stack jersey = new Stack();
        PlayerPortrait portrait = new PlayerPortrait(player, player.getCurrentClub() == null ? club : player.getCurrentClub()).large();
        portrait.setName("player-portrait");
        jersey.add(portrait);
        Label number = new Label(String.valueOf(player.getSquadNumber()), game.skin, "font-title");
        number.setFontScale(1.15f);
        number.setColor(Color.WHITE);
        Table chest = new Table();
        chest.top().right().add(number).pad(10f, 0f, 0f, 14f);
        jersey.add(chest);
        jersey.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        jersey.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { editAppearance(); }
        });
        card.add(jersey).size(262f).row();
        TextButton appearance = ScreenUI.createSecondaryButton(game.skin, "EDITAR APARÊNCIA");
        appearance.setName("edit-appearance");
        appearance.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { editAppearance(); }
        });
        card.add(appearance).width(262f).height(38f).padTop(6f).row();

        Table identity = new Table();
        identity.add(ScreenUI.createBadge(game.skin, player.getPosition(), StyleFactory.getPositionColor(player.getPosition())))
            .width(64f).height(30f).padRight(10f);
        identity.add(ScreenUI.createBoldValue(game.skin, player.getSquadRole().getLabel(), StyleFactory.SOFT_YELLOW, Align.left));
        card.add(identity).padTop(4f).row();
        card.add(ScreenUI.createSubtitle(game.skin, expectation(player.getSquadRole()))).padTop(4f).padBottom(12f).row();

        int morale = player.getMorale();
        meter(card, "MORAL", player.getMoraleStatus() + "  " + player.getMoraleTrendSymbol(), morale, level(morale, 60, 40));
        int condition = player.getFatigue();
        meter(card, "CONDIÇÃO FÍSICA", condition + "%", condition, level(condition, 70, 45));

        boolean available = player.canPlay();
        statusLine(card, available ? "Disponível para jogar" : player.isInjured() ? "Lesionado" : "Suspenso", available);
        double minutes = player.getPlayingTimeSatisfactionRatio();
        if (!Double.isNaN(minutes)) statusLine(card, minutes >= .68 ? "Satisfeito com os minutos" : "Quer jogar mais", minutes >= .68);
        int teamMood = player.getCurrentClub() == null ? 0 : player.getCurrentClub().getSquadMoraleModifier();
        statusLine(card, teamMood >= 0 ? "Bom ambiente na equipe" : "Incomodado com os resultados", teamMood >= 0);
        if (player.getCurrentClub() != null && player.getCurrentClub().getCaptain() == player) statusLine(card, "Capitão da equipe", true);
        PlayingTimePromise promise = player.getRelationship().getPromise();
        if (promise != null) statusLine(card, "Promessa: " + promise.getStartsDone() + " de " + promise.getGoal().getStarts() + " jogos como titular",
            promise.getStartsLeft() < promise.getMatchesLeft());
        int years = remainingYears();
        statusLine(card, years > 1 ? "Contrato estável até " + player.getContractEndYear() : "Contrato perto do fim", years > 1);
        card.add().expandY().row();
        if (player.getCurrentClub() == club) {
            TextButton talk = ScreenUI.createPrimaryButton(game.skin, "CONVERSAR");
            talk.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    game.setScreen(new LockerRoomScreen(game, club, player));
                }
            });
            card.add(talk).growX().height(45f).padBottom(8f).row();
            TextButton change = ScreenUI.createSecondaryButton(game.skin, "TROCAR NÚMERO DA CAMISA");
            change.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) { showNumberEditor(); }
            });
            card.add(change).growX().height(45f);
        }
        return card;
    }

    private void meter(Table card, String name, String value, int percent, Color color) {
        Table line = new Table();
        line.add(ScreenUI.createSubtitle(game.skin, name)).left().expandX();
        line.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right();
        card.add(line).growX().row();
        card.add(ScreenUI.createBlockProgress(game.skin, percent, 20, color)).growX().height(10f).padTop(4f).padBottom(11f).row();
    }

    private void statusLine(Table card, String text, boolean positive) {
        Table line = new Table();
        Image mark = new Image(StyleFactory.createBadge(positive ? ScreenUI.SUCCESS : ScreenUI.WARNING));
        line.add(mark).size(9f).padRight(10f);
        Label label = ScreenUI.createSubtitle(game.skin, text);
        label.setColor(positive ? StyleFactory.TEXT_SECONDARY : ScreenUI.WARNING);
        line.add(label).left().growX();
        card.add(line).growX().padTop(7f).row();
    }

    // ---------------------------------------------------------------- abas

    private Table createContent() {
        Table content = new Table();
        content.top().left();
        switch (activeTab) {
            case "CARREIRA": buildCareer(content); break;
            case "DESENVOLVIMENTO": buildDevelopment(content); break;
            case "CONTRATO": buildContract(content); break;
            default: buildOverview(content);
        }
        return content;
    }

    private void buildOverview(Table content) {
        Table headline = new Table();
        box(headline, "OVERALL", String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW);
        box(headline, "POTENCIAL", PlayerPotentialDisplay.forViewer(player, club), ScreenUI.SUCCESS);
        box(headline, "VALOR DE TROCA", String.valueOf(TradeValueCalculator.calculateTradeValue(player, game.league.getCurrentSeason())), StyleFactory.TEXT_PRIMARY);
        box(headline, "SALÁRIO ANUAL", Money.format(player.getAnnualSalary()), StyleFactory.TEXT_PRIMARY);
        content.add(headline).growX().height(80f).padBottom(10f).row();

        Table charts = new Table();
        Table skills = panel("ESTILO DE JOGO");
        skills.add(radar()).grow();
        charts.add(skills).grow().uniformX().padRight(10f);
        Table growth = panel("EVOLUÇÃO DO OVERALL");
        growth.add(evolutionChart()).grow().padTop(6f);
        charts.add(growth).grow().uniformX();
        content.add(charts).grow().minHeight(0f).padBottom(10f).row();

        Table season = panel("TEMPORADA " + game.league.getCurrentSeason());
        Table numbers = new Table();
        boolean keeper = player.getPrimaryPosition() != null && player.getPrimaryPosition().isGoalkeeper();
        box(numbers, "JOGOS", String.valueOf(player.getSeasonAppearances()), StyleFactory.TEXT_PRIMARY);
        box(numbers, keeper ? "SEM SOFRER GOL" : "GOLS", String.valueOf(keeper ? player.getSeasonCleanSheets() : player.getSeasonGoals()), StyleFactory.SOFT_YELLOW);
        box(numbers, "ASSISTÊNCIAS", String.valueOf(player.getSeasonAssists()), StyleFactory.SOFT_YELLOW);
        box(numbers, "NOTA MÉDIA", rating(player.getSeasonAverageRating()), ratingColor(player.getSeasonAverageRating()));
        box(numbers, "CARTÕES", player.getSeasonYellowCards() + " A  " + player.getSeasonRedCards() + " V", StyleFactory.TEXT_PRIMARY);
        season.add(numbers).growX().height(74f).padBottom(8f).row();
        season.add(recentForm()).growX().height(66f);
        content.add(season).growX();
    }

    /** Últimas notas, da mais antiga para a mais nova, com a barra na altura da nota. */
    private Table recentForm() {
        Table form = new Table();
        List<Double> ratings = player.getRecentMatchRatings();
        form.add(ScreenUI.createSubtitle(game.skin, "ÚLTIMAS NOTAS")).left().width(150f);
        if (ratings.isEmpty()) {
            form.add(ScreenUI.createSubtitle(game.skin, "Ainda sem partidas nesta temporada.")).left().expandX();
            return form;
        }
        for (double value : ratings) {
            Table bar = new Table();
            bar.bottom();
            bar.add(ScreenUI.createBoldValue(game.skin, rating(value), ratingColor(value), Align.center)).row();
            float height = 6f + 26f * (float) Math.max(0d, Math.min(1d, (value - 4d) / 6d));
            bar.add(new Image(StyleFactory.createSolid(ratingColor(value)))).growX().height(height).padTop(4f);
            form.add(bar).growX().uniformX().growY().padLeft(8f);
        }
        return form;
    }

    private RadarChart radar() {
        TechnicalAttributes a = player.getTechnicalAttributes();
        boolean keeper = player.getPrimaryPosition() != null && player.getPrimaryPosition().isGoalkeeper();
        return keeper
            ? new RadarChart(game.skin, new String[] {"GOLEIRO", "FÍSICO", "PASSE", "DRIBLE", "DEFESA"},
                new int[] {a.getGoleiro(), a.getFisico(), a.getPasse(), a.getDrible(), a.getDefesa()}, accent)
            : new RadarChart(game.skin, new String[] {"ATAQUE", "DRIBLE", "FÍSICO", "DEFESA", "PASSE"},
                new int[] {a.getAtaque(), a.getDrible(), a.getFisico(), a.getDefesa(), a.getPasse()}, accent);
    }

    /** Um ponto por temporada; no primeiro ano compara o começo com hoje. */
    private LineChart evolutionChart() {
        List<Integer> points = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int current = game.league.getCurrentSeason();
        for (Map.Entry<Integer, Integer> year : player.getYearlyDevelopmentHistory().entrySet()) {
            if (year.getKey() >= current) continue;
            points.add(year.getValue());
            labels.add(String.valueOf(year.getKey()));
        }
        if (points.isEmpty()) {
            points.add(player.getSeasonStartingOverall());
            labels.add("INÍCIO DE " + current);
        }
        points.add(player.getOverall());
        labels.add("HOJE");
        return new LineChart(game.skin, points, labels, 8d, accent, value -> String.valueOf(Math.round(value)));
    }

    private void buildCareer(Table content) {
        LeagueHistory.PlayerCareer career = game.league.getHistory().getPlayerCareer(player.getId());
        List<LeagueHistory.PlayerSeason> seasons = career == null ? new ArrayList<>() : career.getSeasons();
        // Entre o fim da temporada e a virada do ano, a atual já está nos registros.
        boolean running = seasons.stream().noneMatch(season -> season.getYear() == game.league.getCurrentSeason());
        int extra = running ? 1 : 0;
        Table totals = new Table();
        box(totals, "JOGOS", String.valueOf(sum(career, "J") + extra * player.getSeasonAppearances()), StyleFactory.TEXT_PRIMARY);
        box(totals, "GOLS", String.valueOf(sum(career, "G") + extra * player.getSeasonGoals()), StyleFactory.SOFT_YELLOW);
        box(totals, "ASSISTÊNCIAS", String.valueOf(sum(career, "A") + extra * player.getSeasonAssists()), StyleFactory.SOFT_YELLOW);
        box(totals, "TÍTULOS", String.valueOf(career == null ? 0 : career.getTitles()), StyleFactory.GOLD);
        box(totals, "MVP", String.valueOf(career == null ? 0 : career.getMvpAwards()), StyleFactory.GOLD);
        box(totals, "ARTILHARIAS", String.valueOf(career == null ? 0 : career.getTopScorerAwards()), StyleFactory.GOLD);
        content.add(totals).growX().height(80f).padBottom(10f).row();

        Table columns = new Table();
        Table timeline = panel("LINHA DA CARREIRA");
        Table rows = new Table();
        rows.top();
        if (running) {
            careerRow(rows, String.valueOf(game.league.getCurrentSeason()), player.getCurrentClub() == null ? "Sem clube" : player.getCurrentClub().getName(),
                player.getSeasonAppearances(), player.getSeasonGoals(), player.getSeasonAssists(), player.getSeasonAverageRating(), player.getOverall(), true, "TEMPORADA ATUAL");
        }
        for (int index = seasons.size() - 1; index >= 0; index--) {
            LeagueHistory.PlayerSeason season = seasons.get(index);
            boolean moved = index > 0 && !seasons.get(index - 1).getClubName().equals(season.getClubName());
            careerRow(rows, String.valueOf(season.getYear()), season.getClubName(), season.getAppearances(), season.getGoals(),
                season.getAssists(), season.getAverageRating(), season.getOverall(), false,
                index == 0 ? "PRIMEIRO REGISTRO NA WFL" : moved ? "MUDOU DE CLUBE" : season.getAge() + " ANOS");
        }
        timeline.add(scroll(rows)).grow();
        columns.add(timeline).grow().minWidth(0f).padRight(10f);

        Table moments = panel("MOMENTOS RECENTES");
        Table events = new Table();
        events.top();
        if (player.getRecentMoraleEvents().isEmpty()) {
            Label empty = ScreenUI.createSubtitle(game.skin, "Nada marcante aconteceu nas últimas semanas.");
            empty.setWrap(true);
            events.add(empty).growX().row();
        }
        for (Player.MoraleEvent event : player.getRecentMoraleEvents()) {
            Table row = ScreenUI.createRow(events.getRows());
            Label reason = ScreenUI.createSubtitle(game.skin, event.getReason());
            reason.setEllipsis(true);
            row.add(reason).growX().minWidth(0f).left().padLeft(10f);
            row.add(ScreenUI.createBoldValue(game.skin, signed(event.getDelta()),
                event.getDelta() >= 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER, Align.right)).width(44f).padRight(10f);
            events.add(row).growX().height(44f).padBottom(4f).row();
        }
        moments.add(scroll(events)).grow();
        columns.add(moments).width(390f).growY();
        content.add(columns).grow().minHeight(0f);
    }

    private int sum(LeagueHistory.PlayerCareer career, String what) {
        if (career == null) return 0;
        return "J".equals(what) ? career.getAppearances() : "G".equals(what) ? career.getGoals() : career.getAssists();
    }

    /** Trilho com um ponto por temporada, do presente para o passado. */
    private void careerRow(Table rows, String year, String clubName, int games, int goals, int assists,
                           double average, int overall, boolean current, String note) {
        Table row = new Table();
        Stack rail = new Stack();
        Table line = new Table();
        line.add(new Image(StyleFactory.createSolid(StyleFactory.BORDER_STRONG))).width(3f).growY();
        rail.add(line);
        Table dot = new Table();
        dot.add(new Image(StyleFactory.createBadge(current ? StyleFactory.GOLD : accent))).size(current ? 18f : 14f);
        rail.add(dot);
        row.add(rail).width(30f).growY();
        row.add(ScreenUI.createBoldValue(game.skin, year, current ? StyleFactory.GOLD : StyleFactory.SOFT_YELLOW, Align.left)).width(64f).padLeft(8f);

        Table data = ScreenUI.createSubtlePanel();
        data.pad(6f, 14f, 6f, 14f);
        Table where = new Table();
        Label name = ScreenUI.createBoldValue(game.skin, clubName, StyleFactory.TEXT_PRIMARY, Align.left);
        name.setEllipsis(true);
        where.add(name).growX().minWidth(0f).row();
        where.add(ScreenUI.createSubtitle(game.skin, note)).left();
        data.add(where).growX().minWidth(0f);
        figure(data, "JOGOS", String.valueOf(games), StyleFactory.TEXT_PRIMARY);
        figure(data, "GOLS", String.valueOf(goals), StyleFactory.SOFT_YELLOW);
        figure(data, "ASSIST.", String.valueOf(assists), StyleFactory.SOFT_YELLOW);
        figure(data, "NOTA", rating(average), ratingColor(average));
        figure(data, "OVR", String.valueOf(overall), ScreenUI.SUCCESS);
        row.add(data).growX().minWidth(0f).height(62f).padTop(5f).padBottom(5f);
        rows.add(row).growX().row();
    }

    private void figure(Table data, String name, String value, Color color) {
        Table figure = new Table();
        figure.add(ScreenUI.createSubtitle(game.skin, name)).row();
        figure.add(ScreenUI.createBoldValue(game.skin, value, color, Align.center));
        data.add(figure).width(80f);
    }

    private void buildDevelopment(Table content) {
        Table headline = new Table();
        box(headline, "OVERALL", String.valueOf(player.getOverall()), StyleFactory.SOFT_YELLOW);
        box(headline, "POTENCIAL", PlayerPotentialDisplay.forViewer(player, club), ScreenUI.SUCCESS);
        int growth = player.getSeasonOverallGrowth();
        box(headline, "NESTA TEMPORADA", growth == 0 ? "ESTÁVEL" : signed(growth) + " OVR",
            growth > 0 ? ScreenUI.SUCCESS : growth < 0 ? ScreenUI.DANGER : StyleFactory.TEXT_PRIMARY);
        box(headline, "MINUTOS JOGADOS", String.format(Locale.forLanguageTag("pt-BR"), "%,d", player.getSeasonMinutes()), StyleFactory.TEXT_PRIMARY);
        content.add(headline).growX().height(80f).padBottom(10f).row();

        Table columns = new Table();
        Table skills = panel("ATRIBUTOS");
        TechnicalAttributes a = player.getTechnicalAttributes();
        addAttribute(skills, "ATAQUE", a.getAtaque());
        addAttribute(skills, "PASSE", a.getPasse());
        addAttribute(skills, "DRIBLE", a.getDrible());
        addAttribute(skills, "DEFESA", a.getDefesa());
        addAttribute(skills, "FÍSICO", a.getFisico());
        addAttribute(skills, "GOLEIRO", a.getGoleiro());
        skills.add().expandY();
        columns.add(skills).grow().uniformX().padRight(10f);

        Table plan = panel("PLANO DE TREINO");
        Table focus = new Table();
        focus.add(ScreenUI.createSubtitle(game.skin, "Foco atual")).left().expandX();
        focus.add(ScreenUI.createBoldValue(game.skin, player.getDevelopmentFocus().getLabel(), StyleFactory.SOFT_YELLOW, Align.right));
        plan.add(focus).growX().height(34f).row();
        meter(plan, "PROGRESSO ATÉ O POTENCIAL", player.getDevelopmentPercent() + "%", player.getDevelopmentPercent(), ScreenUI.SUCCESS);
        if (player.getCurrentClub() == club) {
            TextButton change = ScreenUI.createPrimaryButton(game.skin, "ALTERAR FOCO");
            change.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    new PlayerDevelopmentDialog(game.skin, player, club).show(stage);
                }
            });
            plan.add(change).growX().height(46f).padTop(4f).row();
        }
        plan.add(ScreenUI.createSectionTitle(game.skin, "EVOLUÇÃO DO OVERALL")).growX().left().padTop(18f).row();
        plan.add(evolutionChart()).grow();
        columns.add(plan).grow().uniformX();
        content.add(columns).grow().minHeight(0f);
    }

    private void buildContract(Table content) {
        int years = remainingYears();
        Table headline = new Table();
        box(headline, "SALÁRIO ANUAL", Money.format(player.getAnnualSalary()), StyleFactory.SOFT_YELLOW);
        box(headline, "FIM DO CONTRATO", String.valueOf(player.getContractEndYear()), StyleFactory.TEXT_PRIMARY);
        box(headline, "RESTANTE", years == 0 ? "ÚLTIMO ANO" : years + (years == 1 ? " ANO" : " ANOS"), years > 1 ? ScreenUI.SUCCESS : ScreenUI.WARNING);
        content.add(headline).growX().height(80f).padBottom(10f).row();

        Table details = panel("PESO NA FOLHA");
        Club owner = player.getCurrentClub();
        if (owner != null) {
            long payroll = Math.max(1L, owner.getFinance().getAnnualPayroll());
            int share = (int) Math.round(player.getAnnualSalary() * 100d / payroll);
            meter(details, "PARTE DA FOLHA SALARIAL", share + "%", share, share >= 15 ? ScreenUI.WARNING : ScreenUI.SUCCESS);
            long better = owner.getSquad().stream().filter(other -> other.getAnnualSalary() > player.getAnnualSalary()).count();
            data(details, "Posição entre os salários", (better + 1) + "º de " + owner.getSquad().size());
            long stronger = owner.getSquad().stream().filter(other -> other.getOverall() > player.getOverall()).count();
            data(details, "Posição em overall no elenco", (stronger + 1) + "º de " + owner.getSquad().size());
        }
        data(details, "Papel esperado", player.getSquadRole().getLabel() + "  •  " + expectation(player.getSquadRole()));
        boolean open = player.canNegotiateContract(game.league.getCurrentSeason());
        data(details, "Negociação", open ? "Aceita conversar" : "Recusou conversar até " + player.getNextContractNegotiationYear());
        if (owner == club) {
            TextButton contracts = ScreenUI.createPrimaryButton(game.skin, "ABRIR CONTRATOS");
            contracts.addListener(new ClickListener() {
                @Override public void clicked(InputEvent event, float x, float y) {
                    game.setScreen(new ContractRenewalScreen(game, club));
                }
            });
            details.add(contracts).width(280f).height(48f).left().padTop(16f).row();
        }
        details.add().expandY();
        content.add(details).grow();
    }

    private Table panel(String title) {
        Table panel = ScreenUI.createPanel();
        panel.top().pad(14f, 16f, 14f, 16f);
        panel.add(ScreenUI.createSectionTitle(game.skin, title)).growX().left().padBottom(10f).row();
        return panel;
    }

    private void box(Table row, String name, String value, Color color) {
        row.add(ScreenUI.createStatusBox(game.skin, name, value, color)).grow().uniformX().space(8f);
    }

    private ScrollPane scroll(Table content) {
        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        return scroll;
    }

    private int remainingYears() { return player.getRemainingContractYears(game.league.getContractSeason()); }

    private static Color level(int value, int good, int fair) {
        return value >= good ? ScreenUI.SUCCESS : value >= fair ? ScreenUI.WARNING : ScreenUI.DANGER;
    }

    private static Color ratingColor(double value) {
        return value <= 0 ? ScreenUI.MUTED_TEXT : value >= 7.2 ? ScreenUI.SUCCESS : value >= 6 ? StyleFactory.SOFT_YELLOW : ScreenUI.DANGER;
    }

    private void editAppearance() {
        new io.github.some_example_name.utils.AppearanceEditorDialog(game.skin, player, this::refresh).show(stage);
    }

    private void showNumberEditor() {
        Dialog dialog = new GameDialog("NÚMERO DA CAMISA", game.skin);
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

    private void data(Table content, String name, String value) {
        Table row = ScreenUI.createRow(content.getRows());
        row.add(ScreenUI.createSubtitle(game.skin, name)).width(290f).left().padLeft(12f);
        Label detail = ScreenUI.createBoldValue(game.skin, value, StyleFactory.CREME_AGED, Align.left);
        detail.setWrap(true);
        detail.setFontScale(ScreenUI.TEXT_BODY);
        row.add(detail).growX().left().padRight(10f);
        content.add(row).growX().height(55f).padBottom(5f).row();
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

    private String rating(double value) {
        return value <= 0 ? "—" : String.format(Locale.forLanguageTag("pt-BR"), "%.1f", value);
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
