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
        add("contratos-negociaveis", () -> press("contract-filter-NEGOCIÁVEIS"));
        add("contratos-mesa", () -> press("negotiate-" + negotiable(true).getName()));
        add("contratos-contraproposta", () -> {
            Player player = negotiable(true);
            long before = player.getAnnualSalary();
            press("desk-BARGANHA");
            press("desk-send");
            // O jogador pode ceder na primeira rodada; nos dois casos ninguém assina abaixo do que foi oferecido.
            boolean open = stage().getRoot().findActor("desk-send") != null;
            require(!open || player.getAnnualSalary() == before, "Contrato mudou sem acordo");
        });
        add("contratos-assinado", () -> {
            Player player = negotiable(true);
            if (stage().getRoot().findActor("desk-send") == null) return;
            press("desk-PEDIDA");
            press("desk-years-" + ContractRenewalService.calculateDemand(player, playerClub, league.getCurrentSeason()).preferredYears);
            int end = player.getContractEndYear();
            press("desk-send");
            require(player.getContractEndYear() > end, "A pedida atendida não renovou o contrato");
        });
        add("contratos-quer-sair", () -> {
            setScreen(new ContractRenewalScreen(this, playerClub));
            Player player = negotiable(false);
            if (player == null) return;
            press("negotiate-" + player.getName());
            require(((com.badlogic.gdx.scenes.scene2d.ui.TextButton) stage().getRoot().findActor("desk-send")).isDisabled(), "Proposta liberada para quem não quer renovar");
        });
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
                awaitSearch();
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
                    awaitSearch();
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
            awaitSearch();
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
        for (AwardCategory category : AwardCategory.values()) {
            add("premios-" + category.name() + "-finalistas", () -> {
                press("awards-next");
                settle(1.6f);
                require(stage().getRoot().findActor("awards-winner") == null, "O vencedor apareceu antes do anúncio.");
                List<LeagueHistory.AwardNominee> nominees = league.getHistory().getNominees(
                    league.getHistory().findSeason(league.getCurrentSeason()), category);
                require(nominees.size() == 3 && nominees.get(0).getPlayerName().equals(
                    league.getHistory().findSeason(league.getCurrentSeason()).winnerOf(category)), category + ": finalistas errados");
            });
            add("premios-" + category.name(), () -> {
                // O suspense termina sozinho; o botão só adianta.
                if (stage().getRoot().findActor("awards-winner") == null) press("awards-next");
                Label winner = stage().getRoot().findActor("awards-winner");
                require(winner != null && winner.getText().toString().equalsIgnoreCase(
                    league.getHistory().findSeason(league.getCurrentSeason()).winnerOf(category)), category + ": vencedor errado");
            });
        }
        add("premios-selecao", () -> press("awards-next"));
        add("premios-resumo", () -> press("awards-next"));
        add("premios-sem-animacao", () -> {
            io.github.some_example_name.utils.Motion.setEnabled(false);
            try {
                setScreen(new WflAwardsScreen(this, playerClub));
                press("awards-next");
                require(stage().getRoot().findActor("awards-winner") != null, "Com animações reduzidas o vencedor deveria sair direto");
            } finally { io.github.some_example_name.utils.Motion.setEnabled(true); }
        });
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
        add("off-agentes-mesa", () -> {
            java.lang.reflect.Method offer = FreeAgencyScreen.class.getDeclaredMethod("showOfferDialog", Player.class);
            offer.setAccessible(true);
            offer.invoke(getScreen(), freeAgencyService.getFreeAgents().get(0));
        });
        add("off-agentes-longo", () -> press("desk-years-1"));
        add("off-prospeccao", () -> setScreen(new DraftScoutingScreen(this, playerClub, draftScoutManager)));
        add("off-tabela", () -> setScreen(new StandingsScreen(this, playerClub)));
        add("off-calendario", () -> setScreen(new CalendarScreen(this, playerClub)));
        add("staff-off", () -> setScreen(new StaffScreen(this, playerClub)));
        add("staff-off-obra", () -> {
            press("staff-role-DOCTOR");
            press("facility-preview");
            require(((io.github.some_example_name.world.SceneView) stage().getRoot().findActor("campus-view")).getScene().hasProject(), "Prévia da estrutura não apareceu na maquete");
        });
        add("staff-off-mercado", () -> { press("staff-role-COACH"); press("staff-replace"); });
        add("staff-off-mesa", () -> {
            for (Actor actor : ((com.badlogic.gdx.scenes.scene2d.ui.Table) ((com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) stage().getRoot().findActor("staff-market-scroll")).getActor()).getChildren()) {
                press(((com.badlogic.gdx.scenes.scene2d.ui.Table) actor).getChildren().peek().getName());
                break;
            }
        });
        add("staff-off-contraproposta", () -> {
            com.badlogic.gdx.scenes.scene2d.ui.Slider salary = stage().getRoot().findActor("desk-salary");
            salary.setValue(salary.getMinValue());
            press("desk-send");
            require(stage().getRoot().findActor("desk-counter").isVisible(), "Sem contraproposta do profissional");
        });
        add("janela-painel", () -> { windowDay(6); setScreen(new OffSeasonScreen(this, playerClub)); });
        add("janela", () -> {
            windowDay(6);
            setScreen(new FreeAgencyScreen(this, playerClub));
            require(stage().getRoot().findActor("offer-window") != null, "A janela de propostas não apareceu");
        });
        add("janela-mesa", () -> press("offer-window-bid"));
        add("janela-minhas", () -> {
            int day = 6;
            List<Player> free = new ArrayList<>(freeAgencyService.getFreeAgents());
            free.sort((a, b) -> b.getOverall() - a.getOverall());
            for (Player player : free) {
                if (freeAgencyService.getClubBids(playerClub).size() >= 3) break;
                freeAgencyService.submitOffer(playerClub, player, freeAgencyService.getRequestedAnnualSalary(player) * 11 / 10, freeAgencyService.getPreferredYears(player));
            }
            while (day < 9) windowDay(++day);
            FreeAgencyScreen mine = new FreeAgencyScreen(this, playerClub);
            tab(mine, "tab", "PROPOSTAS");
            setScreen(mine);
        });
        add("janela-assinaturas", () -> {
            windowDay(6); windowDay(10); windowDay(11);
            require(freeAgencyService.hasUnseenSigningDay(), "Ninguém decidiu no dia das assinaturas");
            setScreen(new FreeAgencyScreen(this, playerClub));
            require(stage().getRoot().findActor("signing-day") != null, "O dia das assinaturas não abriu sozinho");
        });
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
        add("draft", () -> {
            setScreen(new DraftScreen(this, playerClub, draftScoutManager));
            // Quem tem a primeira escolha já abre na própria vez.
            if (stage().getRoot().findActor("draft-pause") != null) press("draft-pause");
        });
        add("draft-minha-vez", () -> {
            if (stage().getRoot().findActor("draft-skip") != null) press("draft-skip");
            require(!((com.badlogic.gdx.scenes.scene2d.ui.TextButton) stage().getRoot().findActor("draft-select")).isDisabled(), "O draft não parou na vez do usuário");
            int before = league.getDraftSelections().size();
            settle(4f);
            require(league.getDraftSelections().size() == before, "O draft andou na vez do usuário");
        });
        add("draft-confirmar", () -> press("draft-select"));
        add("draft-escolhido", () -> {
            int before = league.getDraftSelections().size();
            press("draft-confirm-yes");
            require(league.getDraftSelections().size() == before + 1, "A escolha do usuário não foi registrada");
        });
        add("draft-ao-vivo", () -> {
            setScreen(new DraftScreen(this, playerClub, draftScoutManager));
            if (stage().getRoot().findActor("draft-skip") == null) {
                press("draft-select");
                press("draft-confirm-yes");
                setScreen(new DraftScreen(this, playerClub, draftScoutManager));
            }
            if (stage().getRoot().findActor("draft-skip") == null) return;
            int before = league.getDraftSelections().size();
            settle(2.5f);
            int made = league.getDraftSelections().size() - before;
            require(made >= 1 && made <= 3, "As escolhas deveriam sair uma a uma: " + made);
        });
        add("draft-sem-animacao", () -> {
            io.github.some_example_name.utils.Motion.setEnabled(false);
            try {
                setScreen(new DraftScreen(this, playerClub, draftScoutManager));
                require(!(getScreen() instanceof DraftScreen) || stage().getRoot().findActor("draft-skip") == null, "Com animações reduzidas o draft deveria ir direto à vez do usuário");
            } finally { io.github.some_example_name.utils.Motion.setEnabled(true); }
        });
        add("draft-fim", () -> {
            // Pula e escolhe até o draft acabar sozinho.
            for (int turn = 0; turn < 60 && getScreen() instanceof DraftScreen || turn == 0; turn++) {
                setScreen(new DraftScreen(this, playerClub, draftScoutManager));
                if (!(getScreen() instanceof DraftScreen)) break;
                if (stage().getRoot().findActor("draft-skip") != null) press("draft-skip");
                if (!(getScreen() instanceof DraftScreen)) break;
                press("draft-select");
                press("draft-confirm-yes");
            }
            require(league.isDraftFinalized() && getScreen() instanceof DraftSummaryScreen, "O draft não terminou");
        });
        add("resumo-draft", () -> setScreen(new DraftSummaryScreen(this, playerClub)));
        add("historia-temporadas", () -> setScreen(new LeagueHistoryScreen(this, playerClub)));
        add("historia-carreira", () -> {
            LeagueHistoryScreen careers = new LeagueHistoryScreen(this, playerClub);
            Field tab = LeagueHistoryScreen.class.getDeclaredField("activeTab");
            tab.setAccessible(true);
            for (Object option : tab.getType().getEnumConstants()) if ("LEGENDS".equals(option.toString()) || "LEGENDS".equals(((Enum<?>) option).name())) tab.set(careers, option);
            setScreen(careers);
        });
        add("historia-atividade", () -> press("legend-filter-ACTIVE"));
        add("historia-hall-vazio", () -> press("legend-filter-HALL"));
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

    private void windowDay(int day) {
        if (LeagueExpansionService.isPending(league)) LeagueExpansionService.runDraft(league, null, java.util.Collections.emptyList());
        league.setCurrentDate(new java.util.GregorianCalendar(league.getCurrentSeason(), java.util.Calendar.NOVEMBER, day, 12, 0).getTime());
        freeAgencyService.processPendingOffers(playerClub, league.getCurrentSeason());
    }

    /** Primeiro jogador do elenco em janela de renovação, com ou sem vontade de ficar. */
    private Player negotiating;
    private Player negotiable(boolean willing) {
        if (willing && negotiating != null) return negotiating;
        int year = league.getCurrentSeason();
        for (Player player : playerClub.getSquad()) {
            if (player.getRemainingContractYears(year) <= 2 && player.canNegotiateContract(year)
                && ContractRenewalService.assessRenewalInterest(player, playerClub, year).willingToRenew == willing) {
                if (willing) negotiating = player;
                return player;
            }
        }
        require(!willing, "Nenhum jogador disponível para renovar");
        return null;
    }

    /** A busca de trocas corre em outra thread: espera ela terminar e abrir o resultado. */
    private void awaitSearch() {
        for (int wait = 0; stage().getRoot().findActor("trade-search") != null; wait++) {
            require(wait < 400, "A busca de trocas não terminou");
            try { Thread.sleep(20L); } catch (InterruptedException stopped) { throw new AssertionError(stopped); }
            stage().act(.05f);
        }
    }

    private void press(String name) {
        awaitSearch();
        com.badlogic.gdx.scenes.scene2d.Actor actor = stage().getRoot().findActor(name);
        require(actor != null, "Botão ausente: " + name);
        for (com.badlogic.gdx.scenes.scene2d.EventListener listener : actor.getListeners()) {
            if (listener.getClass().getName().contains(".screens.")) {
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
        if (name.equals("resumo-rodada")) {
            Group results = stage().getRoot().findActor("round-results");
            require(results != null && results.getChildren().size > 0, "O resumo veio sem resultados");
            for (Actor row : results.getChildren()) require(row.getColor().a > .99f, "Um resultado da rodada ficou invisível");
        }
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
