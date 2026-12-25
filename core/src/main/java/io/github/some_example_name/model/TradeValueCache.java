package io.github.some_example_name.model;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Guarda, só enquanto dura uma busca de trocas, quanto cada clube valoriza cada ativo.
 * Uma busca testa milhares de pacotes com as mesmas poucas dezenas de ativos; elencos e
 * classificação não mudam no meio dela, então a conta de cada um só precisa ser feita uma vez.
 */
final class TradeValueCache {
    private static final ThreadLocal<TradeValueCache> ACTIVE = new ThreadLocal<>();

    private final int season;
    private final Map<Club, Map<Object, Long>> values = new IdentityHashMap<>();

    private TradeValueCache(int season) { this.season = season; }

    /** Executa a busca com a memória ligada nesta thread; buscas aninhadas dividem a mesma. */
    static <T> T during(int season, Supplier<T> search) {
        TradeValueCache outer = ACTIVE.get();
        if (outer != null && outer.season == season) return search.get();
        ACTIVE.set(new TradeValueCache(season));
        try {
            return search.get();
        } finally {
            if (outer == null) ACTIVE.remove();
            else ACTIVE.set(outer);
        }
    }

    static long value(Club viewer, Object asset, int season, LongSupplier calculation) {
        TradeValueCache cache = ACTIVE.get();
        if (cache == null || cache.season != season || viewer == null || asset == null) return calculation.getAsLong();
        Map<Object, Long> known = cache.values.computeIfAbsent(viewer, club -> new IdentityHashMap<>());
        Long value = known.get(asset);
        if (value == null) {
            value = calculation.getAsLong();
            known.put(asset, value);
        }
        return value;
    }
}
