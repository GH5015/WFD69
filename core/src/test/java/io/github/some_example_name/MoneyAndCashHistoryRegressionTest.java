package io.github.some_example_name;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFinance;
import io.github.some_example_name.model.Money;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

/** O dinheiro tem um formato só, e o histórico do caixa fecha com o saldo do clube. */
public final class MoneyAndCashHistoryRegressionTest {
    public static void main(String[] args) {
        equal("WFL$ 950", Money.format(950));
        equal("WFL$ 706 mil", Money.format(706_000));
        equal("WFL$ 1,00 mi", Money.format(999_600));
        equal("WFL$ 1,42 mi", Money.format(1_420_000));
        equal("WFL$ 10,0 mi", Money.format(9_996_000));
        equal("WFL$ 5,57 bi", Money.format(5_570_000_000L));
        equal("-WFL$ 706 mil", Money.format(-706_000));
        equal("+WFL$ 706 mil", Money.signed(706_000));
        equal("WFL$ 0", Money.signed(0));
        equal("WFL$ 1.234.567", Money.exact(1_234_567));

        Club club = new Club("Santos Atlântico", "Brasil", "Ocidental", 80, 40_000_000, "Arena", "santos.png");
        ClubFinance finance = club.getFinance();
        check(finance.getCashHistory().isEmpty(), "Clube novo começa sem histórico");
        finance.applyMonthlyBalance(new GregorianCalendar(1970, Calendar.JANUARY, 1).getTime());
        ClubFinance.MonthRecord first = finance.getCashHistory().get(0);
        check(first.year == 1969 && first.month == Calendar.DECEMBER, "Fechamento de 1º de janeiro pertence a dezembro");
        check(first.balance == finance.getBalance(), "O histórico guarda o saldo depois do fechamento");
        for (int month = 1; month <= 30; month++) {
            finance.applyMonthlyBalance(new GregorianCalendar(1970, month, 1).getTime());
        }
        List<ClubFinance.MonthRecord> history = finance.getCashHistory();
        check(history.size() == 24, "O histórico guarda dois anos: " + history.size());
        ClubFinance.MonthRecord last = history.get(23);
        check(last.balance == finance.getBalance(), "O último mês fecha com o saldo atual");
        for (int i = 1; i < history.size(); i++) {
            int gap = (history.get(i).year - history.get(i - 1).year) * 12 + history.get(i).month - history.get(i - 1).month;
            check(gap == 1, "Os meses precisam ser seguidos");
            check(history.get(i).balance - history.get(i - 1).balance == history.get(i).revenue - history.get(i).expenses,
                "A variação do saldo é receita menos despesa");
        }
        System.out.println("Money format and cash history OK.");
    }

    private static void equal(String expected, String actual) {
        check(expected.equals(actual), "Esperado '" + expected + "', veio '" + actual + "'");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
