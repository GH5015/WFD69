package io.github.some_example_name.model;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

/** Como as notícias chegam a cada época. O conteúdo é o mesmo; muda o meio. */
public enum NewsEra {
    PAPER(Integer.MIN_VALUE, "LER JORNAL", "FECHAR JORNAL", "O jornal da semana"),
    TELEVISION(1977, "VER TELEJORNAL", "DESLIGAR TV", "As notícias agora chegam pela televisão"),
    TELETEXT(1986, "ABRIR TELETEXTO", "DESLIGAR TV", "O teletexto põe a rodada na tela a qualquer hora"),
    PORTAL(1995, "ACESSAR PORTAL", "FECHAR NAVEGADOR", "A WFL entra na internet"),
    PHONE(2008, "ABRIR APLICATIVO", "GUARDAR CELULAR", "A liga inteira agora cabe no bolso");

    private final int firstYear;
    private final String openLabel;
    private final String closeLabel;
    private final String announcement;

    NewsEra(int firstYear, String openLabel, String closeLabel, String announcement) {
        this.firstYear = firstYear;
        this.openLabel = openLabel;
        this.closeLabel = closeLabel;
        this.announcement = announcement;
    }

    public int getFirstYear() { return firstYear; }
    public String getOpenLabel() { return openLabel; }
    public String getCloseLabel() { return closeLabel; }
    public String getAnnouncement() { return announcement; }

    public static NewsEra of(int year) {
        NewsEra current = PAPER;
        for (NewsEra era : values()) if (year >= era.firstYear) current = era;
        return current;
    }

    public static NewsEra of(Date date, int fallbackYear) {
        if (date == null) return of(fallbackYear);
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        return of(calendar.get(Calendar.YEAR));
    }

    /** A liga já teve edições em outro meio e nenhuma, antes desta, neste. */
    public boolean isDebut(List<NewsEvent> edition, List<NewsEvent> history) {
        boolean older = false;
        for (NewsEvent event : history) {
            if (edition.contains(event) || event.getDate() == null) continue;
            if (of(event.getDate(), firstYear) == this) return false;
            older = true;
        }
        return older;
    }
}
