package io.github.some_example_name.model;

import java.util.Calendar;
import java.util.Date;

/** Etapas da off season, da virada de novembro ao início da temporada seguinte. */
public enum OffseasonPhase {
    EXPANSION("1 NOV", "WFL EXPANSION", "Proteja seu elenco antes da entrada das novas franquias.", null),
    STAFF("1 - 5 NOV", "STAFF", "Contrate, renove ou substitua membros da comissão técnica.", "STAFF"),
    OFFERS("6 - 10 NOV", "JANELA DE PROPOSTAS", "Todos propõem, ninguém assina até o dia 11.", "AGENTES"),
    SCOUTING("11 - 30 NOV", "PROSPECÇÃO", "Acompanhe a classe e construa seu Big Board.", "SCOUTING"),
    LOTTERY("1 DEZ", "LOTERIA DO DRAFT", "Acompanhe a revelação da ordem oficial das escolhas.", null),
    WORKOUTS("2 - 19 DEZ", "WORKOUTS", "Finalize relatórios e organize seu Big Board.", "SCOUTING"),
    DRAFT("20 DEZ", "WFL DRAFT", "Selecione os futuros jogadores da franquia.", null),
    FINAL_HOST("21 DEZ", "SORTEIO DA FINAL", "Defina a cidade que receberá a grande final da próxima temporada.", null),
    FREE_AGENCY("22 - 25 DEZ", "FREE AGENCY", "Última chamada: jogadores livres e quem não foi escolhido no Draft.", "AGENTES"),
    TRADES("26 - 31 DEZ", "TROCAS", "Negocie jogadores e escolhas após o Draft.", "TROCAS"),
    NEW_SEASON("1 JAN", "NOVA TEMPORADA", "A nova temporada está pronta para começar.", null);

    public final String date, title, description;
    /** Item do menu em que a tarefa é feita; null quando ela tem uma tela só dela. */
    public final String navigation;

    OffseasonPhase(String date, String title, String description, String navigation) {
        this.date = date;
        this.title = title;
        this.description = description;
        this.navigation = navigation;
    }

    public static boolean isOffseason(League league) {
        return league != null && "OFFSEASON".equals(league.getCurrentStage());
    }

    /** Uma decisão obrigatória que ficou para trás segura a etapa até ser tomada. */
    public static OffseasonPhase current(League league) {
        OffseasonPhase pending = pending(league);
        return pending != null ? pending : at(league.getCurrentDate());
    }

    /** Etapa obrigatória que já chegou e ainda não foi feita; null quando o tempo pode seguir. */
    public static OffseasonPhase pending(League league) {
        if (!isOffseason(league)) return null;
        if (LeagueExpansionService.isPending(league)) return EXPANSION;
        OffseasonPhase today = at(league.getCurrentDate());
        if (today.ordinal() >= LOTTERY.ordinal() && !league.isDraftLotteryCompleted()) return LOTTERY;
        if (today.ordinal() >= DRAFT.ordinal() && !league.isDraftFinalized()) return DRAFT;
        if (today.ordinal() >= FINAL_HOST.ordinal() && league.getFinalHostCity() == null) return FINAL_HOST;
        return null;
    }

    /** Etapa prevista para uma data, sem olhar o que já foi feito. */
    public static OffseasonPhase at(Date date) {
        if (date == null) return STAFF;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int month = calendar.get(Calendar.MONTH), day = calendar.get(Calendar.DAY_OF_MONTH);
        if (month == Calendar.NOVEMBER) return day < SeasonCalendar.OFFERS_DAY ? STAFF : day < SeasonCalendar.SIGNING_DAY ? OFFERS : SCOUTING;
        if (month != Calendar.DECEMBER) return NEW_SEASON;
        return day == 1 ? LOTTERY : day <= 19 ? WORKOUTS : day == 20 ? DRAFT
            : day == 21 ? FINAL_HOST : day <= 25 ? FREE_AGENCY : TRADES;
    }

    public OffseasonPhase next() { return values()[Math.min(values().length - 1, ordinal() + 1)]; }
}
