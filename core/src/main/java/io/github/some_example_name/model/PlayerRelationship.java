package io.github.some_example_name.model;

import java.io.Serializable;
import java.util.Date;

/** O que ficou combinado entre o atleta e o clube atual. Recomeça quando ele muda de clube. */
public final class PlayerRelationship implements Serializable {
    private static final long serialVersionUID = 1L;

    Date lastTalk;
    SquadTalk lastTopic;
    /** Partidas em que ele aceita jogar pouco depois de ouvir uma explicação. */
    int patienceMatches;
    PlayingTimePromise promise;
    int brokenPromiseSeason;
    int keptPromiseSeason;
    Date requestDate;
    Date lastRequestDate;

    public PlayingTimePromise getPromise() { return promise; }
    public int getPatienceMatches() { return patienceMatches; }
    /** Pediu uma conversa e ainda espera resposta. */
    public boolean isWaitingForTalk() { return requestDate != null; }

    /** A quebra pesa na temporada em que aconteceu e na seguinte. */
    public boolean remembersBrokenPromise(int season) {
        return brokenPromiseSeason > 0 && season - brokenPromiseSeason <= 1;
    }

    public boolean remembersKeptPromise(int season) {
        return keptPromiseSeason > 0 && season == keptPromiseSeason;
    }

    /** Queixas por minutos param enquanto há uma promessa ou explicação valendo. */
    boolean consumePatience() {
        if (promise != null) return true;
        if (patienceMatches <= 0) return false;
        patienceMatches--;
        return true;
    }

    /** A moral recomeça a cada ano; só a memória das promessas atravessa a virada. */
    void startSeason() {
        lastTalk = null;
        lastTopic = null;
        patienceMatches = 0;
        promise = null;
        requestDate = null;
        lastRequestDate = null;
    }
}
