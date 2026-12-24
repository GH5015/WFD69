package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.engine.MatchEngine;
import io.github.some_example_name.engine.PenaltyShootoutScript;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.model.MatchEvent;
import io.github.some_example_name.model.SetPiece;
import io.github.some_example_name.utils.GameAudio;
import io.github.some_example_name.utils.MatchSoundscape;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Transmissão da partida: sons pedidos e roteiro da disputa de pênaltis. */
public final class MatchBroadcastRegressionTest {
    private static final class Recorder implements MatchSoundscape.Output {
        final List<GameAudio.Cue> cues = new ArrayList<>();
        float lastVolume;
        float crowd;
        @Override public void play(GameAudio.Cue cue, float volume) { cues.add(cue); lastVolume = volume; }
        @Override public void crowd(float level) { crowd = level; }

        void expect(String message, GameAudio.Cue... expected) {
            require(cues.equals(java.util.Arrays.asList(expected)), message + ": " + cues);
            cues.clear();
        }
    }

    private static Club home;
    private static Club away;

    public static void main(String[] args) {
        List<Club> clubs = new GameDatabase().getClubs();
        home = clubs.get(0);
        away = clubs.get(1);
        soundsFollowTheMatch();
        crowdFollowsTheMatch();
        everySoundExists();
        shootoutAlwaysEndsInTheRealScore();
        setPiecesDescribeTheEvent();
        System.out.println("Match broadcast: sounds, crowd and penalty script OK.");
    }

    private static void soundsFollowTheMatch() {
        Recorder out = new Recorder();
        MatchSoundscape sound = new MatchSoundscape(out, match("REGULAR"));
        sound.kickoff();
        out.expect("Início sem apito", GameAudio.Cue.KICKOFF);
        sound.event(event("FALTA", true));
        sound.event(event("CARTAO", true));
        out.expect("Falta com cartão deve apitar uma vez", GameAudio.Cue.FOUL);
        sound.update(2f);
        sound.event(event("CARTAO", false));
        out.expect("Cartão isolado sem apito", GameAudio.Cue.FOUL);
        sound.event(event("CHUTE", true));
        out.expect("Chute sem reação", GameAudio.Cue.CHANCE);
        sound.event(event("SUBSTITUICAO", true));
        sound.event(event("GOL", true));
        out.expect("O gol só pode soar quando aparece na tela");

        sound.goal(true);
        require(out.lastVolume == 1f, "Gol da casa deve soar cheio");
        out.expect("Gol da casa", GameAudio.Cue.GOAL);
        sound.goal(false);
        out.expect("Gol visitante divide o estádio", GameAudio.Cue.GOAL, GameAudio.Cue.GROAN);
        sound.halftime();
        sound.fullTime();
        out.expect("Apitos de intervalo e fim", GameAudio.Cue.HALFTIME, GameAudio.Cue.FULL_TIME);

        MatchSoundscape finalSound = new MatchSoundscape(out, match("FINALS"));
        finalSound.goal(false);
        out.expect("Na final, em campo neutro, os dois lados comemoram", GameAudio.Cue.GOAL);
    }

    /** O campo só consegue mostrar a cobrança certa se o motor disser de quem ela é. */
    private static void setPiecesDescribeTheEvent() {
        int found = 0;
        for (int game = 0; game < 12; game++) {
            List<Club> clubs = new GameDatabase().getClubs();
            Match match = new Match(clubs.get(0), clubs.get(1));
            MatchEngine engine = new MatchEngine();
            for (int minute = 1; minute <= 90; minute++) {
                MatchEvent event = engine.simulateMinute(match, minute);
                if (event == null) continue;
                SetPiece piece = event.getSetPiece();
                boolean deadBall = java.util.Arrays.asList("ESCANTEIO", "TIRO_LIVRE", "FALTA", "CARTAO").contains(event.type);
                require(!deadBall || piece != null, event.type + " sem a bola parada: " + event.description);
                if (piece == null) continue;
                found++;
                // Falta e cartão pertencem a quem cometeu; a cobrança é do adversário.
                boolean foul = "FALTA".equals(event.type) || "CARTAO".equals(event.type);
                require(piece.isHomeTaking() == (foul != event.isHomeTeam), "Cobrança do lado errado: " + event.description);
                require(piece.getTakerSlot() >= -1 && piece.getTakerSlot() <= 10 && piece.getRivalSlot() <= 10, "Espaço inválido");
                if (piece.getKind() == SetPiece.Kind.RED_CARD) {
                    require(piece.getRivalSlot() >= 0 && piece.getRivalNumber() > 0, "Expulsão sem dizer quem saiu");
                }
                MatchEvent copy = reload(event);
                require(copy.getSetPiece().getKind() == piece.getKind(), "A bola parada se perdeu no save");
            }
        }
        require(found > 40, "Poucas bolas paradas: " + found);
        require(event("FALTA", true).getSetPiece() == null, "Evento antigo não tem bola parada");
    }

    private static MatchEvent reload(MatchEvent event) {
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            new java.io.ObjectOutputStream(bytes).writeObject(event);
            return (MatchEvent) new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())).readObject();
        } catch (Exception problem) { throw new AssertionError(problem); }
    }

    private static void crowdFollowsTheMatch() {
        Recorder out = new Recorder();
        Match full = match("REGULAR");
        full.setAttendance(home.getOperationalStadiumCapacity(), home.getOperationalStadiumCapacity());
        Match empty = match("REGULAR");
        empty.setAttendance(1, 1);
        new MatchSoundscape(out, empty).update(.1f);
        float quiet = out.crowd;
        MatchSoundscape sound = new MatchSoundscape(out, full);
        sound.update(.1f);
        float base = out.crowd;
        require(base > quiet && quiet > 0f, "Estádio cheio deve soar mais alto que vazio");
        sound.setTension(true);
        sound.update(.1f);
        float tense = out.crowd;
        require(tense > base, "Ataque perigoso deve animar a torcida");
        sound.setTension(false);
        sound.goal(true);
        sound.update(.1f);
        require(out.crowd > tense, "Gol deve ser o ponto mais alto");
        float celebrating = out.crowd;
        sound.setPaused(true);
        sound.update(5f);
        require(out.crowd < celebrating && out.crowd > 0f, "Pausa deve abaixar a torcida, sem calar");
        sound.setPaused(false);
        sound.update(0f);
        require(Math.abs(out.crowd - celebrating) < .001f, "A festa não pode passar durante a pausa");
        for (int second = 0; second < 10; second++) sound.update(1f);
        require(Math.abs(out.crowd - base) < .001f, "Depois do gol a torcida volta ao normal");
        sound.stop();
        require(out.crowd == 0f, "Sair da partida deve calar a torcida");
    }

    private static void everySoundExists() {
        for (GameAudio.Cue cue : GameAudio.Cue.values()) requireAsset(cue.path());
        requireAsset(GameAudio.CROWD_PATH);
        requireAsset(GameAudio.MUSIC_PATH);
    }

    private static void requireAsset(String path) {
        try (InputStream stream = MatchBroadcastRegressionTest.class.getResourceAsStream("/" + path)) {
            boolean found = stream != null || new java.io.File("assets/" + path).isFile()
                || new java.io.File("../assets/" + path).isFile();
            require(found, "Som ausente em assets: " + path);
        } catch (java.io.IOException failure) { throw new AssertionError(failure); }
    }

    private static void shootoutAlwaysEndsInTheRealScore() {
        for (int[] score : new int[][] {{4, 3, 5}, {0, 1, 5}, {5, 4, 5}, {7, 6, 8}, {5, 6, 9}, {3, 4, 17}}) {
            Match match = match("FINALS");
            match.setPenaltyShootout(score[0], score[1], score[2]);
            List<PenaltyShootoutScript.Kick> kicks = PenaltyShootoutScript.build(match);
            require(kicks.size() == score[2] * 2, "Número de cobranças diferente das rodadas");
            int homeGoals = 0;
            int awayGoals = 0;
            for (int index = 0; index < kicks.size(); index++) {
                PenaltyShootoutScript.Kick kick = kicks.get(index);
                require(kick.home == (index % 2 == 0), "As equipes devem se alternar");
                require(kick.kicker != null && kick.keeper != null, "Cobrança sem cobrador ou goleiro");
                Club attacker = kick.home ? home : away;
                require(attacker.getSquad().contains(kick.kicker) && !attacker.getSquad().contains(kick.keeper),
                    "Cobrador e goleiro devem ser de times opostos");
                if (index >= 10 && index % 2 == 0) require(homeGoals == awayGoals, "Morte súbita continuou após decidida");
                if (kick.scored) { if (kick.home) homeGoals++; else awayGoals++; }
            }
            require(homeGoals == score[0] && awayGoals == score[1], "Roteiro termina em outro placar");
        }
    }

    private static Match match(String stage) {
        Match match = new Match(home, away);
        match.setStage(stage);
        return match;
    }

    private static MatchEvent event(String type, boolean homeTeam) {
        return new MatchEvent(10, type, type, homeTeam);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
