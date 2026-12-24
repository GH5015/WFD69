package io.github.some_example_name.model;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.List;

/** O meio das notícias acompanha o ano da edição e só estreia uma vez. */
public final class NewsEraRegressionTest {
    public static void main(String[] args) {
        int[] years = {1969, 1976, 1977, 1985, 1986, 1994, 1995, 2007, 2008, 2060};
        NewsEra[] expected = {NewsEra.PAPER, NewsEra.PAPER, NewsEra.TELEVISION, NewsEra.TELEVISION, NewsEra.TELETEXT,
            NewsEra.TELETEXT, NewsEra.PORTAL, NewsEra.PORTAL, NewsEra.PHONE, NewsEra.PHONE};
        for (int i = 0; i < years.length; i++) {
            require(NewsEra.of(years[i]) == expected[i], "era of " + years[i]);
            // Vale o ano da edição, não o da temporada em curso.
            require(NewsEra.of(event(years[i]).getDate(), 1969) == expected[i], "edition of " + years[i]);
        }
        require(NewsEra.of(null, 1996) == NewsEra.PORTAL, "edition without date uses the season");

        NewsEvent old = event(1976), first = event(1977), second = event(1978);
        List<NewsEvent> edition = Collections.singletonList(first);
        require(NewsEra.TELEVISION.isDebut(edition, Arrays.asList(first, old)), "first edition on television");
        require(!NewsEra.TELEVISION.isDebut(Collections.singletonList(second), Arrays.asList(second, first, old)), "debut happens once");
        require(!NewsEra.PAPER.isDebut(Collections.singletonList(old), Collections.singletonList(old)), "a new career has no debut");
        System.out.println("NewsEraRegressionTest: OK");
    }

    private static NewsEvent event(int year) {
        Date date = new GregorianCalendar(year, Calendar.JUNE, 1).getTime();
        return new NewsEvent(date, NewsEvent.Category.LIGA, "Manchete", "Texto");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
