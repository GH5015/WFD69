package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Resolve classes históricas e gera automaticamente qualquer ano futuro. */
public final class DraftClassRepository {
    private static final Map<Integer, Supplier<List<Player>>> HISTORICAL_CLASSES =
        new HashMap<>();

    static {
        HISTORICAL_CLASSES.put(1970, DraftClass1970::getPlayers);
        HISTORICAL_CLASSES.put(1971, DraftClass1971::getPlayers);
        HISTORICAL_CLASSES.put(1972, DraftClass1972::getPlayers);
        HISTORICAL_CLASSES.put(1973, DraftClass1973::getPlayers);
        HISTORICAL_CLASSES.put(1974, DraftClass1974::getPlayers);
        HISTORICAL_CLASSES.put(1975, DraftClass1975::getPlayers);
        HISTORICAL_CLASSES.put(1976, DraftClass1976::getPlayers);
        HISTORICAL_CLASSES.put(1977, DraftClass1977::getPlayers);
        HISTORICAL_CLASSES.put(1978, DraftClass1978::getPlayers);
        HISTORICAL_CLASSES.put(1979, DraftClass1979::getPlayers);
        HISTORICAL_CLASSES.put(1980, DraftClass1980::getPlayers);
        HISTORICAL_CLASSES.put(1981, DraftClass1981::getPlayers);
        HISTORICAL_CLASSES.put(1982, DraftClass1982::getPlayers);
        HISTORICAL_CLASSES.put(1983, DraftClass1983::getPlayers);
        HISTORICAL_CLASSES.put(1984, DraftClass1984::getPlayers);
        HISTORICAL_CLASSES.put(1985, DraftClass1985::getPlayers);
        HISTORICAL_CLASSES.put(1986, DraftClass1986::getPlayers);
        HISTORICAL_CLASSES.put(1987, DraftClass1987::getPlayers);
        HISTORICAL_CLASSES.put(1988, DraftClass1988::getPlayers);
        HISTORICAL_CLASSES.put(1989, DraftClass1989::getPlayers);
        HISTORICAL_CLASSES.put(1990, DraftClass1990::getPlayers);
        HISTORICAL_CLASSES.put(1991, DraftClass1991::getPlayers);
        HISTORICAL_CLASSES.put(1992, DraftClass1992::getPlayers);
        HISTORICAL_CLASSES.put(1993, DraftClass1993::getPlayers);
        HISTORICAL_CLASSES.put(1994, DraftClass1994::getPlayers);
        HISTORICAL_CLASSES.put(1995, DraftClass1995::getPlayers);
        HISTORICAL_CLASSES.put(1996, DraftClass1996::getPlayers);
        HISTORICAL_CLASSES.put(1997, DraftClass1997::getPlayers);
        HISTORICAL_CLASSES.put(1998, DraftClass1998::getPlayers);
        HISTORICAL_CLASSES.put(1999, DraftClass1999::getPlayers);
        HISTORICAL_CLASSES.put(2000, DraftClass2000::getPlayers);
        HISTORICAL_CLASSES.put(2001, DraftClass2001::getPlayers);
        HISTORICAL_CLASSES.put(2002, DraftClass2002::getPlayers);
        HISTORICAL_CLASSES.put(2003, DraftClass2003::getPlayers);
        HISTORICAL_CLASSES.put(2004, DraftClass2004::getPlayers);
        HISTORICAL_CLASSES.put(2005, DraftClass2005::getPlayers);
        HISTORICAL_CLASSES.put(2006, DraftClass2006::getPlayers);
        HISTORICAL_CLASSES.put(2007, DraftClass2007::getPlayers);
        HISTORICAL_CLASSES.put(2008, DraftClass2008::getPlayers);
        HISTORICAL_CLASSES.put(2009, DraftClass2009::getPlayers);
        HISTORICAL_CLASSES.put(2010, DraftClass2010::getPlayers);
        HISTORICAL_CLASSES.put(2011, DraftClass2011::getPlayers);
        HISTORICAL_CLASSES.put(2012, DraftClass2012::getPlayers);
        HISTORICAL_CLASSES.put(2013, DraftClass2013::getPlayers);
        HISTORICAL_CLASSES.put(2014, DraftClass2014::getPlayers);
        HISTORICAL_CLASSES.put(2015, DraftClass2015::getPlayers);
        HISTORICAL_CLASSES.put(2016, DraftClass2016::getPlayers);
        HISTORICAL_CLASSES.put(2017, DraftClass2017::getPlayers);
        HISTORICAL_CLASSES.put(2018, DraftClass2018::getPlayers);
        HISTORICAL_CLASSES.put(2019, DraftClass2019::getPlayers);
        HISTORICAL_CLASSES.put(2020, DraftClass2020::getPlayers);
        HISTORICAL_CLASSES.put(2021, DraftClass2021::getPlayers);
        HISTORICAL_CLASSES.put(2022, DraftClass2022::getPlayers);
        HISTORICAL_CLASSES.put(2023, DraftClass2023::getPlayers);
        HISTORICAL_CLASSES.put(2024, DraftClass2024::getPlayers);
        HISTORICAL_CLASSES.put(2025, DraftClass2025::getPlayers);
        HISTORICAL_CLASSES.put(2026, DraftClass2026::getPlayers);
    }

    private DraftClassRepository() {
    }

    public static List<Player> getClassForYear(int year) {
        Supplier<List<Player>> historical = HISTORICAL_CLASSES.get(year);
        List<Player> players = historical != null
            ? historical.get()
            : DraftClassGenerator.generateProceduralClass(year);
        // O potencial histórico é o auge real de cada jogador: só os complementos passam pela curva.
        int realProspects = historical != null ? players.size() : 0;
        List<Player> completeClass = DraftPotentialBalancer.apply(
            DraftClassGenerator.ensureMinimumProspects(players, year,
                io.github.some_example_name.model.LeagueExpansionService.projectedClubCount(year) * 2),
            realProspects);
        completeClass.sort(Comparator.comparingInt(Player::getTruePotential).reversed());
        return completeClass;
    }

    public static boolean hasHistoricalClass(int year) {
        return HISTORICAL_CLASSES.containsKey(year);
    }
}
