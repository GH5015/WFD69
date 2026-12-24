package io.github.some_example_name.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.*;
import io.github.some_example_name.screens.*;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Joga uma temporada de verdade e confere as telas que só enchem com dados reais:
 * textos sobrepostos ou cortados, títulos de janelas e o lugar dos avisos.
 */
public final class CareerScreensRegression extends Main {
    private final Path captures;
    private final List<String> issues = new ArrayList<>();
    private Throwable failure;
    private boolean finished;
    private int frame;

    /** Menu aberto ou recolhido: as páginas têm larguras diferentes e precisam caber nas duas. */
    private final boolean menuOpen;

    private CareerScreensRegression(Path captures, boolean menuOpen) {
        this.captures = captures;
        this.menuOpen = menuOpen;
    }

    public static void main(String[] args) throws Exception {
        Path temporary = java.nio.file.Files.createTempDirectory("wfl-career-");
        System.setProperty("wfl.saveDirectory", temporary.toString());
        CareerScreensRegression game = new CareerScreensRegression(args.length > 0 ? java.nio.file.Paths.get(args[0]).toAbsolutePath() : null,
            args.length < 2 || !"recolhido".equals(args[1]));
        try {
            Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
            config.setPreferencesConfig(temporary.toString().replace('\\', '/') + "/", Files.FileType.Absolute);
            config.setInitialVisible(false);
            config.disableAudio(true);
            config.setWindowedMode(1280, 720);
            new Lwjgl3Application(game, config);
            if (game.failure != null) throw new AssertionError(game.failure);
            require(game.finished, "O jogo fechou antes do fim do roteiro");
            require(game.issues.isEmpty(), "Layout:\n" + String.join("\n", game.issues));
            System.out.println("Career screens: a real season fits every screen OK.");
        } finally {
            try (Stream<Path> files = java.nio.file.Files.walk(temporary)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Override public void render() {
        super.render();
        if (failure != null || finished) return;
        try { step(++frame); } catch (Throwable problem) { failure = problem; Gdx.app.exit(); }
    }

    private interface Act { void run() throws Exception; }
    private final List<String> names = new ArrayList<>();
    private final List<Act> acts = new ArrayList<>();
    private void add(String n, Act a) { names.add(n); acts.add(a); }
    private Match last;
    private void tab(Object screen, String field, Object value) throws Exception {
        Field target = screen.getClass().getDeclaredField(field);
        target.setAccessible(true);
        target.set(screen, value);
    }

    private void days(java.util.Date target) {
        while (league.getCurrentDate().before(target)) {
            int month = league.getCurrentDate().getMonth();
            league.advanceDateOneDay();
            boolean newMonth = month != league.getCurrentDate().getMonth();
            for (Club club : league.getClubs()) {
                if (newMonth) club.getFinance().applyMonthlyBalance(league.getCurrentDate());
                for (Player player : club.getSquad()) {
                    player.recover(1, 1d);
                    player.recoverFromInjury(1);
                }
            }
            if (league.getCurrentDate().getDay() != 1) continue;
            developmentEngine.updateWeekly(league);
            AiTradeService.processWeeklyTrade(league, playerClub);
            league.generateWeeklyNewsIfNeeded();
            league.markWeeklyNewsDisplayed();
            IncomingTradeOfferService.processWeeklyOffer(league, playerClub);
        }
    }

    private void play(int count) {
        Match match;
        int played = 0;
        while (played++ < count && (match = league.getNextMatch()) != null) {
            days(match.getDate());
            matchEngine.simulate(match);
            league.advanceMatch();
            if (match.getHomeTeam() == playerClub || match.getAwayTeam() == playerClub) last = match;
        }
    }

    private void script() {
        add("intro", () -> setScreen(new CareerIntroScreen(this, () -> new MenuScreen(this))));
        add("ajuda", () -> {
            setScreen(new MenuScreen(this));
            GameHelpDialog.show(this, stage());
        });
        add("regras", () -> {
            setScreen(new MenuScreen(this));
            LeagueRulesDialog.show(stage(), this);
        });
        add("meio-elenco", () -> {
            play(192);
            setScreen(new ClubManagementScreen(this, playerClub));
        });
        add("vestiario", () -> {
            LockerRoomService.processWeekly(league, playerClub);
            setScreen(new LockerRoomScreen(this, playerClub));
        });
        add("vestiario-promessa", () -> {
            Player reserve = null;
            for (Player player : playerClub.getSquad()) {
                if (LockerRoomService.promiseBlock(league, playerClub, player, PlayingTimeGoal.MEDIUM) == null) { reserve = player; break; }
            }
            require(reserve != null, "Nenhum reserva aceita promessa de minutos.");
            setScreen(new LockerRoomScreen(this, playerClub, reserve));
            press("promise-MEDIUM");
            require(reserve.getRelationship().getPromise() != null && stage().getRoot().findActor("promise-goal") != null,
                "A promessa não apareceu na tela.");
        });
        add("vestiario-capitao", () -> {
            Player first = playerClub.getSquad().get(0), second = playerClub.getSquad().get(1);
            setScreen(new LockerRoomScreen(this, playerClub, first));
            press("captain-appoint");
            require(playerClub.getCaptain() == first && playerClub.isCaptainChosen(), "O capitão não foi escolhido.");
            setScreen(new LockerRoomScreen(this, playerClub, second));
            press("captain-appoint");
            require(playerClub.getCaptain() == first, "A faixa mudou sem respeitar o intervalo.");
        });
        add("vestiario-caixa", () -> setScreen(new InboxScreen(this, playerClub)));
        add("resumo-rodada", () -> {
            setScreen(new BoardScreen(this, playerClub));
            RoundSummaryDialog.showPending(stage(), this, playerClub);
        });
        add("caixa", () -> setScreen(new InboxScreen(this, playerClub)));
        add("tabela", () -> setScreen(new StandingsScreen(this, playerClub)));
        add("calendario", () -> setScreen(new CalendarScreen(this, playerClub)));
        add("calendario-ano", () -> {
            CalendarScreen year = new CalendarScreen(this, playerClub);
            tab(year, "yearView", true);
            setScreen(year);
        });
        add("financas", () -> setScreen(new FinancesScreen(this, playerClub)));
        add("jogador", () -> setScreen(new PlayerProfileScreen(this, playerClub, playerClub.getSquad().get(9))));
        for (String tab : new String[] {"CARREIRA", "DESENVOLVIMENTO", "CONTRATO"}) {
            add("jogador-" + tab, () -> {
                PlayerProfileScreen profile = new PlayerProfileScreen(this, playerClub, playerClub.getSquad().get(9));
                tab(profile, "activeTab", tab);
                setScreen(profile);
            });
        }
        add("desenvolvimento", () -> setScreen(new SquadDevelopmentScreen(this, playerClub)));
        add("contratos", () -> setScreen(new ContractRenewalScreen(this, playerClub)));
        for (String tab : new String[] {"ELENCO", "INSTRUÇÕES", "ANÁLISE"}) {
            add("taticas-" + tab, () -> {
                TacticsScreen tactics = new TacticsScreen(this, playerClub);
                tab(tactics, "tab", tab);
                setScreen(tactics);
            });
        }
        add("taticas-vaga", () -> {
            TacticsScreen tactics = new TacticsScreen(this, playerClub);
            tab(tactics, "selectedSlot", 3);
            tab(tactics, "selectedPlayer", playerClub.getTacticsMap().get(3));
            setScreen(tactics);
        });
        add("busca-trocas", () -> setScreen(new TradePlayerSearchScreen(this, playerClub)));
        for (boolean mine : new boolean[] {true, false}) {
            add(mine ? "trocas-possiveis" : "trocas-possiveis-alvo", () -> {
                Club owner = mine ? playerClub : league.getClubs().get(2);
                // Um titular comum: tem mercado, mas não é intocável.
                Player asset = owner.getSquad().stream()
                    .sorted(java.util.Comparator.comparingInt(Player::getOverall).reversed()).skip(12).findFirst().get();
                TradePlayerSearchScreen finder = new TradePlayerSearchScreen(this, playerClub);
                tab(finder, "ownerScope", mine ? "MEUS" : "LIGA");
                tab(finder, "selected", asset);
                setScreen(finder);
                call(finder, "showTradeFinderResults");
            });
        }
        for (boolean results : new boolean[] {false, true}) {
            add(results ? "trocas-conjuntas" : "busca-conjunta", () -> {
                TradePlayerSearchScreen finder = new TradePlayerSearchScreen(this, playerClub);
                List<Player> mine = new ArrayList<>(playerClub.getSquad());
                mine.removeIf(player -> !player.canPlay() || player.getTradeBlockedDays() > 0 || player.getPosition().equals("GK"));
                mine.sort(java.util.Comparator.comparingInt(Player::getOverall).reversed());
                tab(finder, "ownerScope", "MEUS");
                setScreen(finder);
                java.lang.reflect.Method toggle = finder.getClass().getDeclaredMethod("togglePackage", Object.class);
                toggle.setAccessible(true);
                for (Player player : mine.subList(8, results ? 11 : 13)) toggle.invoke(finder, player);
                toggle.invoke(finder, mine.get(13));
                Field chosen = finder.getClass().getDeclaredField("packagePlayers");
                chosen.setAccessible(true);
                require(((List<?>) chosen.get(finder)).size() == (results ? 4 : 5), "O pacote passou do limite ou perdeu ativos");
                if (results) {
                    call(finder, "showPackageResults");
                    return;
                }
                Player target = league.getClubs().get(2).getSquad().get(9);
                toggle.invoke(finder, target);
                toggle.invoke(finder, league.getClubs().get(3).getSquad().get(9));
                require(((List<?>) chosen.get(finder)).size() == 6, "Aceitou ativos de dois clubes");
                toggle.invoke(finder, target);
                toggle.invoke(finder, target);
            });
        }
        add("trocas-possiveis-pick", () -> {
            TradePlayerSearchScreen finder = new TradePlayerSearchScreen(this, playerClub);
            tab(finder, "assetType", "PICKS");
            tab(finder, "ownerScope", "MEUS");
            tab(finder, "selectedPick", playerClub.getDraftPicks().get(0));
            setScreen(finder);
            tab(finder, "selected", null);
            call(finder, "showTradeFinderResults");
        });
        add("scouting", () -> setScreen(new DraftScoutingScreen(this, playerClub, draftScoutManager)));
        add("scouting-filtros", () -> {
            Player observed = draftClass.get(0);
            draftScoutManager.addTarget(observed);
            for (int day = 0; day < 55; day++) draftScoutManager.advanceDay();
            DraftScoutingScreen filters = new DraftScoutingScreen(this, playerClub, draftScoutManager);
            tab(filters, "moreFilters", true);
            tab(filters, "selectedPlayer", observed);
            setScreen(filters);
        });
        add("busca-picks", () -> {
            TradePlayerSearchScreen picks = new TradePlayerSearchScreen(this, playerClub);
            tab(picks, "assetType", "PICKS");
            setScreen(picks);
        });
        add("agentes-livres", () -> setScreen(new FreeAgencyScreen(this, playerClub)));
        add("agentes-historico", () -> {
            for (int i = 0; i < 12; i++) {
                league.recordFreeAgencySigning(freeAgencyService.getFreeAgents().get(i), league.getClubs().get(i), 200_000L + i * 7L % 5L * 90_000L, 1 + i % 4);
            }
            FreeAgencyScreen signings = new FreeAgencyScreen(this, playerClub);
            tab(signings, "tab", "HISTÓRICO");
            setScreen(signings);
        });
        add("lesionados", () -> {
            int days = 5;
            for (Player player : playerClub.getSquad().subList(playerClub.getSquad().size() - 4, playerClub.getSquad().size())) player.injureForDays(days += 9, "Lesão muscular");
            SquadDevelopmentScreen injured = new SquadDevelopmentScreen(this, playerClub);
            tab(injured, "showingInjuredPlayers", true);
            setScreen(injured);
        });
        add("clube-rival", () -> setScreen(new ClubDetailsScreen(this, league.getClubs().get(3), playerClub)));
        add("resultado", () -> {
            setScreen(new ClubManagementScreen(this, playerClub));
            consumeSquadAlert();
            new MatchResultDialog(this, last).show(stage());
        });
        add("resultado-vitoria", () -> {
            Match best = last;
            for (Match match : league.getSchedule()) {
                if (match.isPlayed() && match.getWinningClub() == playerClub) best = match;
            }
            setScreen(new ClubManagementScreen(this, playerClub));
            consumeSquadAlert();
            new MatchResultDialog(this, best).show(stage());
        });
        add("playoffs-previa", () -> setScreen(StandingsScreen.openPlayoffs(this, playerClub)));
        add("escalacao-dialogo", () -> {
            setScreen(new BoardScreen(this, playerClub));
            new LineupDialog(this, playerClub).show(stage());
        });
        add("substituicao", () -> {
            setScreen(new BoardScreen(this, playerClub));
            new SubstitutionDialog(this, playerClub, 1, () -> {}).show(stage());
        });
        add("prejogo-meio", () -> {
            for (Match match : league.getSchedule()) {
                if (match.isPlayed() || (match.getHomeTeam() != playerClub && match.getAwayTeam() != playerClub)) continue;
                setScreen(new PreMatchScreen(this, match, playerClub));
                return;
            }
        });
        add("noticias", () -> setScreen(new ClubManagementScreen(this, playerClub)));
        add("playoffs-fim", () -> {
            play(9999);
            StandingsScreen p = new StandingsScreen(this, playerClub);
            tab(p, "viewMode", "PLAYOFFS");
            setScreen(p);
        });
        add("avaliacao-final", () -> setScreen(new BoardFinalEvaluationScreen(this, playerClub)));
        add("fim-temporada", () -> {
            league.checkAndAdvanceStage();
            require("OFFSEASON".equals(league.getCurrentStage()), "A temporada não foi encerrada.");
            setScreen(new SeasonSummaryScreen(this, playerClub));
        });
        add("premios", () -> setScreen(new WflAwardsScreen(this, playerClub)));
        add("aposentadorias", () -> {
            freeAgencyService.releaseExpiredContractsAtOffseasonStart();
            setScreen(new RetirementSummaryScreen(this, playerClub));
        });
        add("offseason", () -> setScreen(new OffSeasonScreen(this, playerClub)));
        // Depois da final, cada tela do menu precisa falar da off season.
        add("off-caixa", () -> setScreen(new InboxScreen(this, playerClub)));
        add("off-perfil", () -> setScreen(new ClubProfileScreen(this, playerClub)));
        add("off-diretoria", () -> setScreen(new BoardScreen(this, playerClub)));
        add("off-financas", () -> setScreen(new FinancesScreen(this, playerClub)));
        add("off-elenco", () -> setScreen(new ClubManagementScreen(this, playerClub)));
        add("off-taticas", () -> setScreen(new TacticsScreen(this, playerClub)));
        add("off-treino", () -> setScreen(new SquadDevelopmentScreen(this, playerClub)));
        add("off-vestiario", () -> setScreen(new LockerRoomScreen(this, playerClub)));
        add("off-contratos", () -> setScreen(new ContractRenewalScreen(this, playerClub)));
        add("off-trocas", () -> setScreen(new TradeHubScreen(this, playerClub)));
        add("off-agentes", () -> setScreen(new FreeAgencyScreen(this, playerClub)));
        add("off-prospeccao", () -> setScreen(new DraftScoutingScreen(this, playerClub, draftScoutManager)));
        add("off-tabela", () -> setScreen(new StandingsScreen(this, playerClub)));
        add("off-calendario", () -> setScreen(new CalendarScreen(this, playerClub)));
        add("staff-off", () -> setScreen(new StaffScreen(this, playerClub)));
        add("loteria", () -> {
            if (LeagueExpansionService.isPending(league)) LeagueExpansionService.runDraft(league, null, java.util.Collections.emptyList());
            days(new java.util.Date(league.getCurrentSeason()-1900, 11, 1));
            setScreen(new DraftLotteryScreen(this, playerClub));
        });
        add("bigboard", () -> {
            league.runDraftLottery();
            setScreen(new DraftBoardScreen(this, playerClub, draftScoutManager));
        });
        add("relatorios", () -> setScreen(new CompletedScoutingScreen(this, playerClub, draftScoutManager)));
        add("draft", () -> setScreen(new DraftScreen(this, playerClub, draftScoutManager)));
        add("resumo-draft", () -> setScreen(new DraftSummaryScreen(this, playerClub)));
        add("historia-temporadas", () -> setScreen(new LeagueHistoryScreen(this, playerClub)));
        add("historia-carreira", () -> {
            LeagueHistoryScreen careers = new LeagueHistoryScreen(this, playerClub);
            Field tab = LeagueHistoryScreen.class.getDeclaredField("activeTab");
            tab.setAccessible(true);
            for (Object option : tab.getType().getEnumConstants()) if ("CAREERS".equals(option.toString()) || "CAREERS".equals(((Enum<?>) option).name())) tab.set(careers, option);
            setScreen(careers);
        });
        for (String name : new String[] {"RESUMO", "HISTÓRIA"}) add("clube-" + name, () -> {
            ClubProfileScreen profile = new ClubProfileScreen(this, playerClub);
            tab(profile, "activeTab", name);
            setScreen(profile);
        });
        add("desempregado", () -> {
            managerCareer.recordSeason(league, playerClub, BoardObjectiveService.evaluate(league, playerClub), 20, true);
            managerCareer.startJob(null);
            setScreen(new UnemployedScreen(this));
        });
    }

    private static void call(Object target, String method) {
        try {
            java.lang.reflect.Method found = target.getClass().getDeclaredMethod(method);
            found.setAccessible(true);
            found.invoke(target);
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private void press(String name) {
        com.badlogic.gdx.scenes.scene2d.Actor actor = stage().getRoot().findActor(name);
        require(actor != null, "Botão ausente: " + name);
        for (com.badlogic.gdx.scenes.scene2d.EventListener listener : actor.getListeners()) {
            if (listener.getClass().getName().contains("LockerRoomScreen")) {
                ((com.badlogic.gdx.scenes.scene2d.utils.ClickListener) listener)
                    .clicked(new com.badlogic.gdx.scenes.scene2d.InputEvent(), 1f, 1f);
            }
        }
    }

    /** Clica em cada título de coluna e confere a seta, as linhas e a ordem dos números. */
    private void sortEveryColumn(String name) {
        List<String> titles = new ArrayList<>();
        headers(stage().getRoot(), titles);
        for (int column = 0; column < titles.size(); column++) {
            List<String> before = texts(column);
            // Uma coluna já ativa começa invertendo; por isso cada uma recebe dois cliques.
            char first = clickHeader(name, titles, column);
            order(name, titles.get(column), texts(column), first);
            char second = clickHeader(name, titles, column);
            List<String> after = texts(column);
            order(name, titles.get(column), after, second);
            require(first != second, name + ": o segundo clique em " + titles.get(column) + " não inverteu");
            java.util.Collections.sort(before);
            java.util.Collections.sort(after);
            // Listas paginadas ou cortadas trocam as linhas visíveis; as demais precisam manter todas.
            if (!name.startsWith("scouting") && !name.equals("desenvolvimento") && !name.equals("off-treino")) {
                require(before.equals(after), name + ": ordenar por " + titles.get(column) + " mudou as linhas");
            }
            sorted++;
        }
        if (titles.isEmpty()) return;
        settle(1f);
        Gdx.gl.glClear(com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT);
        stage().draw();
        for (String issue : LayoutAudit.inspect(stage())) issues.add(name + " ordenada: " + issue);
        capture(name + "-ordenada");
    }

    private int sorted;

    private char clickHeader(String name, List<String> titles, int column) {
        Actor header = header(column);
        Vector2 center = header.localToStageCoordinates(new Vector2(header.getWidth() / 2f, header.getHeight() / 2f));
        for (com.badlogic.gdx.scenes.scene2d.InputEvent.Type type : new com.badlogic.gdx.scenes.scene2d.InputEvent.Type[] {
            com.badlogic.gdx.scenes.scene2d.InputEvent.Type.touchDown, com.badlogic.gdx.scenes.scene2d.InputEvent.Type.touchUp}) {
            com.badlogic.gdx.scenes.scene2d.InputEvent event = new com.badlogic.gdx.scenes.scene2d.InputEvent();
            event.setType(type);
            event.setStage(stage());
            event.setStageX(center.x);
            event.setStageY(center.y);
            header.fire(event);
        }
        settle(.3f);
        stage().draw();
        List<String> now = new ArrayList<>();
        headers(stage().getRoot(), now);
        require(now.equals(titles), name + ": os títulos mudaram ao ordenar");
        String text = ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) header(column)).getText().toString();
        require(text.endsWith("↑") || text.endsWith("↓") , name + ": sem seta em " + text);
        return text.charAt(text.length() - 1);
    }

    private final List<Actor> found = new ArrayList<>();
    private Actor header(int column) { headers(stage().getRoot(), new ArrayList<>()); return found.get(column); }
    private void headers(Group root, List<String> titles) {
        if (root == stage().getRoot()) {
            found.clear();
            // Com uma janela aberta, só os títulos dela podem ser clicados.
            for (Actor child : stage().getActors()) if (child instanceof Window) root = (Group) child;
        }
        for (Actor child : root.getChildren()) {
            if (child.getName() != null && child.getName().startsWith("sort-")) { titles.add(child.getName()); found.add(child); }
            else if (child instanceof Group) headers((Group) child, titles);
        }
    }

    /** Textos da coluna; as linhas estão ao lado do cabeçalho ou na lista rolável logo abaixo. */
    private List<String> texts(int column) {
        com.badlogic.gdx.scenes.scene2d.ui.Table row = (com.badlogic.gdx.scenes.scene2d.ui.Table) header(column).getParent();
        int cell = row.getCell(header(column)).getColumn();
        List<String> result = new ArrayList<>();
        rows(row.getParent(), row, cell, result);
        return result;
    }

    private void rows(Group parent, com.badlogic.gdx.scenes.scene2d.ui.Table header, int cell, List<String> result) {
        for (Actor child : parent.getChildren()) {
            if (child == header) continue;
            // Cada seção da lista é ordenada por si.
            if ("table-section".equals(child.getName())) result.add("—");
            if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) {
                rows((Group) ((com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) child).getActor(), header, cell, result);
            } else if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.Table
                && ((com.badlogic.gdx.scenes.scene2d.ui.Table) child).getCells().size == header.getCells().size) {
                Actor value = ((com.badlogic.gdx.scenes.scene2d.ui.Table) child).getCells().get(cell).getActor();
                result.add(value instanceof Label ? ((Label) value).getText().toString()
                    : value instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton
                    ? ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) value).getText().toString() : "");
            }
        }
    }

    private void order(String name, String title, List<String> values, char arrow) {
        for (int i = 1; i < values.size(); i++) {
            if (!values.get(i).matches("[+-]?\\d+%?") || !values.get(i - 1).matches("[+-]?\\d+%?")) continue;
            int previous = Integer.parseInt(values.get(i - 1).replace("%", "")), current = Integer.parseInt(values.get(i).replace("%", ""));
            require(arrow == '↓' ? previous >= current : previous <= current, name + ": " + title + " fora de ordem: " + values);
        }
    }

    private int index = -1, wait;
    private void step(int current) throws Exception {
        if (current == 2) {
            io.github.some_example_name.utils.GameSettings.setNavigationOpen(menuOpen);
            initializeNewCareer();
            selectPlayerClub(league.getClubs().get(5));
            script();
            index = 0;
            acts.get(0).run();
            return;
        }
        if (index < 0) return;
        wait++;
        if (wait == 2) settle(3f);
        if (wait < 4) return;
        audit(names.get(index));
        // A ordenação não depende da largura: basta conferi-la com o menu aberto.
        if (menuOpen) sortEveryColumn(names.get(index));
        wait = 0;
        if (++index == acts.size()) {
            finished = true;
            require(!menuOpen || sorted >= 90, "Só " + sorted + " colunas clicáveis foram encontradas");
            Gdx.app.exit();
        } else {
            getCareerToast().clear();
            acts.get(index).run();
        }
    }

    private Stage stage() {
        try {
            Field field = getScreen().getClass().getDeclaredField("stage");
            field.setAccessible(true);
            return (Stage) field.get(getScreen());
        } catch (ReflectiveOperationException problem) { throw new AssertionError(problem); }
    }

    private void settle(float seconds) { for (float time = 0f; time < seconds; time += .05f) stage().act(.05f); }

    private void audit(String name) {
        for (String issue : LayoutAudit.inspect(stage())) issues.add(name + ": " + issue);
        overflow(name, stage().getRoot());
        boolean dialog = false;
        for (Actor child : stage().getActors()) {
            if (!(child instanceof Window)) continue;
            dialog = true;
            // Sem a transformação o título é desenhado fora da janela.
            if (!((Window) child).isTransform()) issues.add(name + ": título fora da janela");
        }
        if (!dialog) {
            Rectangle toast = CareerToast.bounds(stage().getWidth(), stage().getHeight());
            headerTexts(name, stage().getRoot(), toast);
        }
        capture(name);
    }

    /** Nada passa da borda direita, e lista sem rolagem lateral mostra todas as colunas. */
    private void overflow(String name, Group parent) {
        for (Actor child : parent.getChildren()) {
            if (!child.isVisible()) continue;
            if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) {
                com.badlogic.gdx.scenes.scene2d.ui.ScrollPane scroll = (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) child;
                Actor content = scroll.getActor();
                float needed = content instanceof com.badlogic.gdx.scenes.scene2d.ui.Table
                    ? ((com.badlogic.gdx.scenes.scene2d.ui.Table) content).getMinWidth() : 0f;
                if (scroll.isScrollingDisabledX() && needed > scroll.getScrollWidth() + 1f) {
                    issues.add(name + ": lista \"" + scroll.getName() + "\" pede " + needed + " e tem " + scroll.getScrollWidth());
                }
                continue;
            }
            float right = child.localToStageCoordinates(new Vector2(child.getWidth(), 0f)).x;
            if (child instanceof com.badlogic.gdx.scenes.scene2d.ui.Table && child.getParent() != stage().getRoot() && right > stage().getWidth() + 1f) {
                issues.add(name + ": passa " + (right - stage().getWidth()) + " da borda direita");
                return;
            }
            if (child instanceof Group) overflow(name, (Group) child);
        }
    }

    /** O aviso fica na margem do topo, sem cobrir nenhum texto da tela. */
    private void headerTexts(String name, Group parent, Rectangle toast) {
        for (Actor child : parent.getChildren()) {
            if (!child.isVisible()) continue;
            if ("offseason-bar".equals(child.getName())) {
                // O aviso passa sobre o texto da faixa por instantes, mas nunca sobre o botão do painel.
                Actor home = ((Group) child).findActor("offseason-home");
                Vector2 corner = home.localToStageCoordinates(new Vector2());
                if (toast.overlaps(new Rectangle(corner.x, corner.y, home.getWidth(), home.getHeight()))) issues.add(name + ": o aviso cobre o botão do painel");
                continue;
            }
            if (child instanceof Label) {
                Label label = (Label) child;
                GlyphLayout text = label.getGlyphLayout();
                float width = Math.min(text.width, label.getWidth());
                float shift = (label.getLabelAlign() & Align.right) != 0 ? label.getWidth() - width
                    : (label.getLabelAlign() & Align.left) != 0 ? 0f : (label.getWidth() - width) / 2f;
                Vector2 corner = label.localToStageCoordinates(new Vector2(shift, (label.getHeight() - text.height) / 2f));
                if (label.getText().length() > 0 && toast.overlaps(new Rectangle(corner.x, corner.y, width, text.height))) {
                    issues.add(name + ": o aviso cobre \"" + label.getText() + "\"");
                }
            } else if (child instanceof Group) headerTexts(name, (Group) child, toast);
        }
    }

    private void capture(String name) {
        if (captures == null) return;
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        java.nio.ByteBuffer data = pixels.getPixels();
        for (int i = 3; i < data.capacity(); i += 4) data.put(i, (byte) 255);
        FileHandle file = Gdx.files.absolute(captures.resolve(name + ".png").toString());
        file.parent().mkdirs();
        PixmapIO.writePNG(file, pixels, -1, true);
        pixels.dispose();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
