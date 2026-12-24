package io.github.some_example_name.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;

/** Vestiário: piso da moral, conversas, pedidos, promessas e capitão. */
public final class LockerRoomRegressionTest {
    private static final int BENCH = 15;
    private League league;
    private Club club, rival;

    public static void main(String[] args) throws Exception {
        benchHasFloor();
        backupKeeperAcceptsBench();
        talksDependOnForm();
        requestsNeedAnswer();
        promiseKept();
        promiseBroken();
        absencePausesPromise();
        captainMatters();
        savedAndRestored();
        System.out.println("LockerRoomRegressionTest: OK");
    }

    private LockerRoomRegressionTest() {
        league = new League("WFL", 1970);
        league.setCurrentStage("REGULAR");
        league.setCurrentDate(day(0));
        club = team("Casa");
        rival = team("Fora");
        club.setUserControlled(true);
        league.addClub(club);
        league.addClub(rival);
        for (int round = 1; round <= 14; round++) {
            Match match = new Match(club, rival);
            match.setDate(day(round * 7));
            league.getSchedule().add(match);
        }
    }

    private static void benchHasFloor() {
        for (SquadRole role : new SquadRole[]{SquadRole.RESERVE, SquadRole.PROSPECT, SquadRole.STAR}) {
            Player player = team("Piso").getSquad().get(BENCH);
            player.setSquadRole(role);
            for (int match = 0; match < 3; match++) player.recordMatchMorale(0, true, 0, 0, 0, 0d, false);
            require(player.getPersonalMorale() == Player.DEFAULT_MORALE - (role == SquadRole.STAR ? 3 : 1), "Perda errada: " + role);
            for (int match = 0; match < 60; match++) player.recordMatchMorale(0, true, 0, 0, 0, 0d, false);
            require(player.getPersonalMorale() == Player.PLAYING_TIME_FLOOR, "O banco furou o piso: " + role);
            player.setMorale(20);
            player.recordMatchMorale(0, true, 0, 0, 0, 0d, false);
            require(player.getPersonalMorale() == 20, "O piso não pode devolver moral");
        }
    }

    private static void backupKeeperAcceptsBench() {
        Club club = team("Gol");
        for (int index = 0; index < 2; index++) {
            new Player("Goleiro" + index, "Brasil", Position.GK, null, 27,
                new TechnicalAttributes(20, 60, 40, 60, 80, 95 - index), 95, 10_000).transferTo(club);
        }
        Player first = club.getSquad().get(23), backup = club.getSquad().get(24);
        require(first.getSquadRole() == SquadRole.STAR && backup.getSquadRole() == SquadRole.RESERVE,
            "Papel dos goleiros errado: " + first.getSquadRole() + "/" + backup.getSquadRole());
    }

    private static void talksDependOnForm() {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        List<Player> squad = world.club.getSquad();
        rate(squad.get(0), 7.5d);
        rate(squad.get(1), 5.2d);
        rate(squad.get(2), 5.2d);
        require(world.talk(squad.get(0), SquadTalk.PRAISE) == 3, "Elogio merecido não rendeu");
        require(world.talk(squad.get(0), SquadTalk.PRAISE) == 0, "Conversa repetida sem intervalo");
        require(world.talk(squad.get(1), SquadTalk.PRAISE) < 0, "Elogio falso deveria cair mal");
        require(world.talk(squad.get(2), SquadTalk.DEMAND) == 3, "Cobrança justa não rendeu");
        require(LockerRoomService.talksLeft(world.league, world.club) == 0
            && world.talk(squad.get(3), SquadTalk.EXPLAIN_ROLE) == 0, "Limite semanal ignorado");
        world.league.setCurrentDate(day(14));
        require(world.talk(squad.get(0), SquadTalk.PRAISE) == 2, "O mesmo assunto deveria render menos");
        squad.get(2).setMorale(30);
        require(world.talk(squad.get(2), SquadTalk.DEMAND) < 0, "Cobrar quem está abatido deveria piorar");

        Player reserve = squad.get(BENCH);
        reserve.setSquadRole(SquadRole.RESERVE);
        for (int match = 0; match < 3; match++) reserve.recordMatchMorale(0, true, 0, 0, 0, 0d, false);
        require(world.talk(reserve, SquadTalk.EXPLAIN_ROLE) == 3, "Explicação não ajudou o reserva");
        int calm = reserve.getPersonalMorale();
        for (int match = 0; match < LockerRoomService.EXPLAINED_MATCHES; match++) reserve.recordMatchMorale(0, true, 0, 0, 0, 0d, false);
        require(reserve.getPersonalMorale() == calm, "Ele reclamou dentro do prazo combinado");
        reserve.recordMatchMorale(0, true, 0, 0, 0, 0d, false);
        require(reserve.getPersonalMorale() == calm - 1, "A paciência deveria acabar");
        world.league.setCurrentDate(day(60));
        world.league.setCurrentStage("OFFSEASON");
        require(LockerRoomService.talkBlock(world.league, world.club, reserve) != null, "Conversa na Off Season");
    }

    private static void requestsNeedAnswer() {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        Player unhappy = world.club.getSquad().get(BENCH), other = world.club.getSquad().get(BENCH + 1);
        unhappy.setMorale(20);
        other.setMorale(25);
        LockerRoomService.processWeekly(world.league, world.club);
        require(world.waiting() == 1 && world.inbox("talk:request") == 1, "Só um pedido por semana");
        InboxMessage request = world.league.getInbox().get(0);
        require("PLAYER_TALK".equals(request.getAction()) && unhappy.getId().equals(request.getPlayerId()), "Pedido sem atleta");
        world.talk(unhappy, SquadTalk.PRAISE);
        require(!unhappy.getRelationship().isWaitingForTalk(), "Conversa não respondeu ao pedido");
        world.league.setCurrentDate(day(7));
        LockerRoomService.processWeekly(world.league, world.club);
        require(world.waiting() == 0, "Pedidos sem intervalo entre atletas");
        world.league.setCurrentDate(day(21));
        LockerRoomService.processWeekly(world.league, world.club);
        require(other.getRelationship().isWaitingForTalk(), "O segundo insatisfeito não falou");
        int before = other.getPersonalMorale();
        world.league.setCurrentDate(day(42));
        LockerRoomService.processWeekly(world.league, world.club);
        require(other.getPersonalMorale() == before - 4 && world.inbox("talk:ignored") == 1, "Ignorar deveria ter custo");
    }

    private static void promiseKept() {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        Player player = world.club.getSquad().get(BENCH);
        require(LockerRoomService.promiseBlock(world.league, world.club, world.club.getSquad().get(0), PlayingTimeGoal.SHORT) != null,
            "Titular não precisa de promessa");
        int before = player.getPersonalMorale();
        require(LockerRoomService.promise(world.league, world.club, player, PlayingTimeGoal.MEDIUM).getMoraleChange() == 4, "Promessa recusada");
        PlayingTimePromise promise = player.getRelationship().getPromise();
        String goal = LockerRoomService.describeGoal(world.league, world.club, promise);
        require(goal.startsWith("5 jogos como titular até ") && goal.contains(" de "), "Meta sem prazo visível: " + goal);
        require(player.getPersonalMorale() == before + 4, "Promessa não animou");
        for (int match = 0; match < 5; match++) world.play(match, player, false);
        require(player.getRelationship().getPromise() == null && world.inbox("promise:kept") == 1, "Promessa não foi cumprida");
        require(player.getRelationship().remembersKeptPromise(1970), "Renovação não lembra da promessa cumprida");
    }

    private static void promiseBroken() {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        Player player = world.club.getSquad().get(BENCH);
        int interest = ContractRenewalService.assessRenewalInterest(player, world.club, 1970).willingnessScore;
        LockerRoomService.promise(world.league, world.club, player, PlayingTimeGoal.SHORT);
        world.play(0, null, false);
        world.play(1, null, false);
        require(world.inbox("promise:risk") == 1 && player.getRelationship().getPromise() != null, "Faltou o aviso de risco");
        int before = player.getPersonalMorale();
        world.play(2, null, false);
        require(player.getRelationship().getPromise() == null && world.inbox("promise:broken") == 1, "Promessa impossível seguiu aberta");
        require(player.getPersonalMorale() <= before - 10, "Quebrar deveria custar mais que cumprir");
        player.setMorale(Player.DEFAULT_MORALE);
        ContractRenewalService.RenewalInterest hurt = ContractRenewalService.assessRenewalInterest(player, world.club, 1970);
        require(hurt.willingnessScore <= interest - 20, "A quebra não pesou na renovação");
        world.league.setCurrentDate(day(40));
        require(LockerRoomService.promiseBlock(world.league, world.club, player, PlayingTimeGoal.SHORT).contains("não acredita"),
            "Ele aceitou outra promessa");
        player.resetSeasonStats();
        require(player.getRelationship().remembersBrokenPromise(1971) && !player.getRelationship().remembersBrokenPromise(1972),
            "A mágoa deveria durar até a temporada seguinte");
        player.transferTo(world.rival);
        require(!player.getRelationship().remembersBrokenPromise(1971), "A mágoa seguiu para o novo clube");
    }

    private static void absencePausesPromise() {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        Player injured = world.club.getSquad().get(BENCH), suspended = world.club.getSquad().get(BENCH + 1);
        LockerRoomService.promise(world.league, world.club, injured, PlayingTimeGoal.SHORT);
        LockerRoomService.promise(world.league, world.club, suspended, PlayingTimeGoal.SHORT);
        String deadline = LockerRoomService.describeGoal(world.league, world.club, injured.getRelationship().getPromise());
        injured.injureForDays(60, "Teste");
        suspended.suspend(1);
        int calm = suspended.getPersonalMorale();
        world.play(0, null, true);
        require(suspended.canPlay(), "O teste precisa cumprir a suspensão antes da moral");
        require(suspended.getRelationship().getPromise().getMatchesLeft() == 5 && suspended.getPersonalMorale() == calm,
            "Suspensão gastou o prazo");
        for (int match = 1; match < 6; match++) world.play(match, null, false);
        PlayingTimePromise paused = injured.getRelationship().getPromise();
        require(paused != null && paused.getMatchesLeft() == 5 && paused.getPausedMatches() == 6, "Lesão gastou o prazo");
        require(!deadline.equals(LockerRoomService.describeGoal(world.league, world.club, paused)), "A data não foi adiada");
        int before = injured.getPersonalMorale();
        LockerRoomService.closeSeason(world.league);
        require(injured.getRelationship().getPromise() == null && injured.getPersonalMorale() == before
            && !injured.getRelationship().remembersBrokenPromise(1970), "Fim de temporada puniu quem estava lesionado");
    }

    private static void captainMatters() {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        Player veteran = world.club.getSquad().get(3), young = world.club.getSquad().get(4);
        veteran.setAge(33);
        veteran.restoreSeasonsWithClub(6);
        veteran.setMorale(80);
        young.setAge(19);
        require(world.club.getCaptain() == veteran && !world.club.isCaptainChosen(), "O líder natural não assumiu");
        require(CaptainService.leadership(veteran) >= 75 && CaptainService.leadership(young) < 35, "Escala de liderança errada");
        require(lossesFelt(world, veteran) < lossesFelt(world, young), "O capitão não suavizou as derrotas");

        world.club.resetSquadMorale();
        world.league.setCurrentDate(day(30));
        int before = veteran.getPersonalMorale();
        require(CaptainService.appoint(world.league, world.club, veteran), "Escolha recusada");
        require(!CaptainService.appoint(world.league, world.club, young), "Troca sem intervalo");
        world.league.setCurrentDate(day(61));
        require(CaptainService.appoint(world.league, world.club, young) && world.club.getCaptain() == young, "Troca recusada");
        require(veteran.getPersonalMorale() == before + 3 - 8 && world.club.getSquadMoraleModifier() == -1, "Tirar a faixa não teve custo");
        young.transferTo(world.rival);
        LockerRoomService.processWeekly(world.league, world.club);
        require(world.club.getCaptain() == veteran && world.inbox("captain:vacancy") == 1, "A vaga não foi avisada");
    }

    /** Queda do ambiente em seis derrotas com este capitão em campo. */
    private static int lossesFelt(LockerRoomRegressionTest world, Player captain) {
        world.club.chooseCaptain(captain, day(0));
        world.club.resetSquadMorale();
        java.util.Set<Player> lineup = new java.util.HashSet<>(world.club.getStartingXI());
        for (int match = 0; match < 6; match++) world.club.updateSquadMorale(-1, 80d, lineup);
        return -world.club.getSquadMoraleModifier();
    }

    private static void savedAndRestored() throws Exception {
        LockerRoomRegressionTest world = new LockerRoomRegressionTest();
        Player player = world.club.getSquad().get(BENCH);
        LockerRoomService.promise(world.league, world.club, player, PlayingTimeGoal.LONG);
        CaptainService.appoint(world.league, world.club, world.club.getSquad().get(2));
        world.play(0, player, false);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) { output.writeObject(world.league); }
        League restored;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (League) input.readObject();
        }
        Club loaded = restored.getClubs().get(0);
        require(loaded.getSquad().get(BENCH).getRelationship().getPromise().getStartsDone() == 1, "Promessa não foi salva");
        require(loaded.getCaptain() == loaded.getSquad().get(2) && loaded.isCaptainChosen(), "Capitão não foi salvo");
        require(LockerRoomService.talksLeft(restored, loaded) == 2, "Limite semanal não foi salvo");
    }

    // -------------------------------------------------------------- apoio

    private int talk(Player player, SquadTalk topic) {
        return LockerRoomService.talk(league, club, player, topic).getMoraleChange();
    }

    private int waiting() {
        int count = 0;
        for (Player player : club.getSquad()) if (player.getRelationship().isWaitingForTalk()) count++;
        return count;
    }

    private int inbox(String prefix) {
        int count = 0;
        for (InboxMessage message : league.getInbox()) if (message.getId().startsWith(prefix)) count++;
        return count;
    }

    private void play(int index, Player extraStarter, boolean serveSuspensions) {
        Match match = league.getSchedule().get(index);
        List<Player> lineup = new ArrayList<>(club.getStartingXI());
        if (extraStarter != null) lineup.set(10, extraStarter);
        match.recordStartingLineups(lineup, rival.getStartingXI());
        match.finishPlayerMinuteTracking();
        match.setResult(1, 1);
        if (serveSuspensions) for (Player player : club.getSquad()) player.decreaseSuspension();
        match.applyPostMatchMorale();
        LockerRoomService.afterMatch(league, match);
    }

    private static void rate(Player player, double rating) { for (int match = 0; match < 3; match++) player.addSeasonRating(rating); }

    private static Date day(int offset) {
        Calendar calendar = new GregorianCalendar(1970, Calendar.MARCH, 1, 12, 0);
        calendar.add(Calendar.DAY_OF_MONTH, offset);
        return calendar.getTime();
    }

    private static Club team(String name) {
        Club club = new Club(name, "Brasil", "Ocidental", 80, 40_000_000, "Arena", "santos.png");
        for (int index = 0; index < 23; index++) {
            Player player = new Player(name + index, "Brasil", Position.CM, null, 24,
                new TechnicalAttributes(70, 70, 70, 70, 70, 60), 72, 10_000);
            player.transferTo(club);
            if (index < 11) { club.getStartingXI().add(player); club.getTacticsMap().put(index, player); }
        }
        return club;
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
