package io.github.some_example_name.model;

/** Prêmios individuais da temporada, na ordem em que são anunciados: o maior fica para o fim. */
public enum AwardCategory {
    ROOKIE("NOVATO DO ANO", "O melhor da temporada de estreia", "novato"),
    GOALKEEPER("MELHOR GOLEIRO", "Quem mais fechou o gol", "goleiro"),
    DEFENDER("MELHOR DEFENSOR", "O dono da defesa", "defensor"),
    ASSISTS("REI DAS ASSISTÊNCIAS", "O garçom da temporada", "assistencias"),
    SCORER("ARTILHEIRO", "A chuteira de ouro", "artilheiro"),
    MVP("MVP DA TEMPORADA", "O jogador mais valioso da WFL", "mvp");

    private final String title;
    private final String motto;
    private final String trophy;

    AwardCategory(String title, String motto, String trophy) {
        this.title = title;
        this.motto = motto;
        this.trophy = trophy;
    }

    public String getTitle() { return title; }
    public String getMotto() { return motto; }
    public String getTrophyPath() { return "trofeus/" + trophy + ".png"; }
}
