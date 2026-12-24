package io.github.some_example_name;

import io.github.some_example_name.utils.TableSort;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Regras de clique e de empate dos títulos ordenáveis das tabelas. */
public final class TableSortRegressionTest {
    public static void main(String[] args) {
        TableSort<String> free = new TableSort<String>().column("TAM", Comparator.comparingInt(String::length));
        List<String> rows = Arrays.asList("bb", "a", "cc", "ddd");
        check(sorted(free, rows).equals(rows), "Sem clique a ordem original deve ficar");
        free.click("TAM");
        check(sorted(free, rows).equals(Arrays.asList("ddd", "bb", "cc", "a")), "Primeiro clique: do maior para o menor, com empate estável");
        free.click("TAM");
        check(sorted(free, rows).equals(Arrays.asList("a", "bb", "cc", "ddd")), "Segundo clique inverte");
        free.click("TAM");
        check(sorted(free, rows).equals(rows), "Terceiro clique volta à ordem original");

        TableSort<String> fixed = new TableSort<String>().column("TAM", Comparator.comparingInt(String::length))
            .column("NOME", Comparator.naturalOrder()).startWith("TAM", true);
        fixed.click("TAM");
        fixed.click("TAM");
        check("TAM".equals(fixed.getActive()) && fixed.isAscending(), "Com coluna inicial os cliques só alternam o sentido");
        fixed.click("NOME");
        check("NOME".equals(fixed.getActive()) && !fixed.isAscending(), "Trocar de coluna recomeça do maior");

        String[] shown = {null, "?", "F", "D-", "D", "D+", "C-", "C", "C+", "B-", "B", "B+", "A-", "A", "A+"};
        for (int i = 2; i < shown.length; i++) {
            check(TableSort.shownRating(shown[i]) > TableSort.shownRating(shown[i - 1]), "Nota fora de ordem: " + shown[i]);
        }
        check(TableSort.shownRating("70 ATÉ 78") == 74f && TableSort.shownRating("81") == 81f, "Faixa e número exato");
        System.out.println("Table sort: clicks, ties and shown grades OK.");
    }

    private static List<String> sorted(TableSort<String> sort, List<String> rows) {
        List<String> copy = new ArrayList<>(rows);
        sort.sort(copy);
        return copy;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
