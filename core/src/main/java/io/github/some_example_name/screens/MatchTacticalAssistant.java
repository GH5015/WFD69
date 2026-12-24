package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.engine.TacticalSuitabilityEvaluator;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Match;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

/** Auxiliar que comenta o andamento do jogo e avalia os ajustes do usuário. */
final class MatchTacticalAssistant {
    private static final int MINUTES_BETWEEN_COMMENTS = 12;
    private static final int MINUTES_TO_EVALUATE_CHANGE = 6;

    private final Skin skin;
    private final Match match;
    private final Club club;
    private final Table host = new Table();
    private final Table view = new Table();

    private int minute;
    private int lastCommentMinute = -20;
    private String lastMessage = "";
    private int highRegains;
    private int opponentHighRegains;
    private int transitions;
    private int opponentTransitions;
    private Snapshot pendingChange;

    MatchTacticalAssistant(Skin skin, Match match, Club club) {
        this.skin = skin;
        this.match = match;
        this.club = club;
        view.top().left();
        view.pad(220f, 30f, 0f, 0f);
        view.setTouchable(Touchable.disabled);
        host.top().left();
        view.add(host).width(405f).top().left();
    }

    Table view() { return view; }

    /** Lê o jogo no minuto atual e comenta quando há algo relevante. */
    void observe(int currentMinute) {
        minute = currentMinute;
        if (club == null) return;
        boolean home = isHome();
        highRegains = home ? match.getHomeHighRegains() : match.getAwayHighRegains();
        opponentHighRegains = home ? match.getAwayHighRegains() : match.getHomeHighRegains();
        transitions = home ? match.getHomeTransitions() : match.getAwayTransitions();
        opponentTransitions = home ? match.getAwayTransitions() : match.getHomeTransitions();
    }

    /** Guarda o cenário no momento do ajuste, para comparar minutos depois. */
    void registerChange(int currentMinute) {
        minute = currentMinute;
        pendingChange = new Snapshot();
        show("AJUSTE REGISTRADO", "Vou observar como a equipe responde nos próximos minutos.", StyleFactory.SOFT_YELLOW);
    }

    void comment() {
        if (club == null || minute < 8) return;
        if (pendingChange != null && minute >= pendingChange.minute + MINUTES_TO_EVALUATE_CHANGE) {
            Snapshot before = pendingChange;
            pendingChange = null;
            evaluateChange(before);
            return;
        }
        if (minute - lastCommentMinute < MINUTES_BETWEEN_COMMENTS) return;

        TacticalSuitabilityEvaluator.Profile profile =
            TacticalSuitabilityEvaluator.evaluate(club, club.getStartingXI());
        double sustainability = TacticalSuitabilityEvaluator.calculateSustainability(
            profile.getEffectivePhysical(), club.getTempo(), club.getPressure(), minute);
        int shotDifference = shots() - opponentShots();
        int scoreDifference = goals() - opponentGoals();

        if (minute >= 62 && sustainability < .84d) {
            show("INTENSIDADE CAINDO", "Nossa capacidade física já não sustenta o ritmo e a pressão. Considere reduzir a carga ou renovar o fôlego.", ScreenUI.WARNING);
        } else if (opponentHighRegains >= 2 && club.getPassing() <= 40f) {
            show("SAÍDA SOB PRESSÃO", "Eles estão recuperando alto contra nosso passe curto. Um jogo mais direto pode escapar da primeira linha.", ScreenUI.WARNING);
        } else if (highRegains >= 2 && club.getPressure() >= 70f) {
            show("PRESSÃO FUNCIONANDO", "Estamos recuperando a bola no campo ofensivo. A pressão está produzindo vantagem real.", ScreenUI.SUCCESS);
        } else if (transitions >= 2 && club.getTempo() >= 60f) {
            show("ESPAÇO NAS TRANSIÇÕES", "Nossa aceleração após recuperar a bola está encontrando a defesa adversária aberta.", ScreenUI.SUCCESS);
        } else if (opponentTransitions >= transitions + 3) {
            show("TRANSIÇÃO DEFENSIVA EXPOSTA", "O adversário está escapando com frequência depois das nossas perdas. Precisamos proteger melhor a retaguarda.", ScreenUI.WARNING);
        } else if (possession() >= 59 && shotDifference >= 0) {
            show("CONTROLE DO JOGO", "Estamos circulando a bola com segurança e mantendo o adversário longe do controle da partida.", ScreenUI.SUCCESS);
        } else if (shotDifference >= 4) {
            show("VANTAGEM TERRITORIAL", "A estrutura está criando finalizações com frequência. Temos " + shotDifference + " chutes de vantagem.", ScreenUI.SUCCESS);
        } else if (shotDifference <= -4) {
            show("ESTAMOS CEDENDO ESPAÇO", "O adversário finaliza demais. Precisamos de mais cobertura ou menos jogadores comprometidos à frente.", ScreenUI.WARNING);
        } else if (scoreDifference > 0 && club.getMentalityValue() >= 78f) {
            show("ATENÇÃO À VANTAGEM", "Estamos vencendo, mas continuamos expondo muitos jogadores. Há risco desnecessário nas transições.", StyleFactory.SOFT_YELLOW);
        } else if (scoreDifference < 0 && minute >= 68 && club.getMentalityValue() <= 40f) {
            show("POUCA PRESENÇA OFENSIVA", "Estamos atrás no placar e ainda comprometemos poucos jogadores com o ataque.", ScreenUI.WARNING);
        } else if (minute <= 14) {
            int fit = profile.getOverallFitScore(club);
            boolean comfortable = fit >= 76;
            show(comfortable ? "BOA EXECUÇÃO INICIAL" : "EXECUÇÃO EXIGENTE",
                comfortable
                    ? "O elenco iniciou confortável com as instruções. Adequação tática em " + fit + "%."
                    : "Algumas instruções não combinam bem com o XI atual. Adequação tática em " + fit + "%.",
                comfortable ? ScreenUI.SUCCESS : StyleFactory.SOFT_YELLOW);
        }
    }

    private void evaluateChange(Snapshot before) {
        int goalSwing = (goals() - before.goals) - (opponentGoals() - before.opponentGoals);
        int shotSwing = (shots() - before.shots) - (opponentShots() - before.opponentShots);
        int possessionGain = possession() - before.possession;
        int newHighRegains = highRegains - before.highRegains;
        int newTransitions = transitions - before.transitions;

        if (goalSwing > 0) {
            show("O AJUSTE FUNCIONOU", "A equipe respondeu à mudança e transformou a nova dinâmica em vantagem no placar.", ScreenUI.SUCCESS);
        } else if (shotSwing >= 2) {
            show("RESPOSTA POSITIVA", "Depois da mudança, criamos " + shotSwing + " finalizações líquidas a mais que o adversário.", ScreenUI.SUCCESS);
        } else if (newHighRegains >= 2) {
            show("PRESSÃO RESPONDEU", "O novo ajuste já gerou " + newHighRegains + " recuperações no campo ofensivo.", ScreenUI.SUCCESS);
        } else if (newTransitions >= 2) {
            show("TRANSIÇÕES MELHORES", "A mudança abriu caminhos para acelerar após a recuperação da bola.", ScreenUI.SUCCESS);
        } else if (possessionGain >= 6) {
            show("MAIS CONTROLE", "Ganhamos " + possessionGain + " pontos percentuais de posse desde o ajuste.", ScreenUI.SUCCESS);
        } else if (shotSwing <= -2) {
            show("AJUSTE SEM RESPOSTA", "A mudança ainda não funcionou: o adversário criou mais e continua encontrando espaços.", ScreenUI.WARNING);
        } else {
            show("EFEITO AINDA NEUTRO", "A partida se estabilizou, mas ainda não há evidência clara de vantagem com o novo ajuste.", ScreenUI.MUTED_TEXT);
        }
    }

    private void show(String title, String message, Color accent) {
        if (message.equals(lastMessage)) return;
        lastMessage = message;
        lastCommentMinute = minute;
        host.clear();

        Label role = ScreenUI.createBoldValue(skin, "AUXILIAR TÁTICO • " + minute + "'", accent, Align.left);
        role.setFontScale(ScreenUI.TEXT_CAPTION);
        Label status = ScreenUI.createBoldValue(skin, title, accent, Align.right);
        status.setFontScale(ScreenUI.TEXT_CAPTION);
        status.setWrap(true);
        Table header = new Table();
        header.add(role).growX().left();
        header.add(status).width(145f).right();

        Label copy = ScreenUI.createSubtitle(skin, message);
        copy.setWrap(true);
        copy.setFontScale(ScreenUI.TEXT_CAPTION);
        copy.setColor(StyleFactory.CREME_AGED);

        Table card = ScreenUI.createSubtlePanel();
        card.setName("match-tactical-assistant");
        card.pad(9f, 12f, 9f, 12f);
        card.setTouchable(Touchable.disabled);
        card.add(header).growX().padBottom(5f).row();
        card.add(copy).growX().width(370f).left();

        host.add(card).growX().top().left();
        card.getColor().a = 0f;
        card.moveBy(-18f, 0f);
        card.addAction(Actions.sequence(
            Actions.parallel(Actions.fadeIn(.22f), Actions.moveBy(18f, 0f, .22f, Interpolation.fade)),
            Actions.delay(4.6f),
            Actions.fadeOut(.30f),
            Actions.removeActor()));
    }

    private boolean isHome() { return match.getHomeTeam() == club; }
    private int goals() { return isHome() ? match.getHomeGoals() : match.getAwayGoals(); }
    private int opponentGoals() { return isHome() ? match.getAwayGoals() : match.getHomeGoals(); }
    private int shots() { return isHome() ? match.getHomeShots() : match.getAwayShots(); }
    private int opponentShots() { return isHome() ? match.getAwayShots() : match.getHomeShots(); }
    private int possession() { return isHome() ? match.getHomePossession() : match.getAwayPossession(); }

    /** Números do jogo no momento em que o usuário mudou a tática. */
    private final class Snapshot {
        final int minute = MatchTacticalAssistant.this.minute;
        final int goals = goals();
        final int opponentGoals = opponentGoals();
        final int shots = shots();
        final int opponentShots = opponentShots();
        final int possession = possession();
        final int highRegains = MatchTacticalAssistant.this.highRegains;
        final int transitions = MatchTacticalAssistant.this.transitions;
    }
}
