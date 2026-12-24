package io.github.some_example_name.utils;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.some_example_name.model.Player;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordenação pelos títulos das colunas, igual à da tela de elenco: o primeiro
 * clique mostra do maior para o menor e o seguinte inverte. Empates mantêm a
 * ordem que a lista já tinha. Quando a ordem inicial não pertence a nenhuma
 * coluna, o terceiro clique volta para ela.
 */
public final class TableSort<T> {
    public static final Comparator<Player> POSITION =
        Comparator.comparingInt(Player::getPositionWeight).thenComparing(Player::getPosition);

    private final Map<String, Comparator<? super T>> columns = new HashMap<>();
    private String initial;
    private String active;
    private boolean ascending;

    public TableSort<T> column(String title, Comparator<? super T> comparator) {
        columns.put(title, comparator);
        return this;
    }

    /** Coluna e sentido em que a tabela abre. */
    public TableSort<T> startWith(String title, boolean ascending) {
        initial = title;
        return select(title, ascending);
    }

    public TableSort<T> select(String title, boolean ascending) {
        active = title;
        this.ascending = ascending;
        return this;
    }

    public String getActive() { return active; }

    public boolean isAscending() { return ascending; }

    public void click(String title) {
        if (!title.equals(active)) select(title, false);
        else if (!ascending) ascending = true;
        else if (initial == null) active = null;
        else ascending = false;
    }

    public void sort(List<T> rows) {
        Comparator<? super T> comparator = active == null ? null : columns.get(active);
        if (comparator != null) rows.sort(ascending ? comparator : comparator.reversed());
    }

    /** Título clicável; colunas sem ordenação registrada continuam sendo só texto. */
    public Actor header(Skin skin, final String title, int align, final Runnable refresh) {
        if (!columns.containsKey(title)) return ScreenUI.createTableHeaderLabel(skin, title, align);
        boolean selected = title.equals(active);
        TextButton button = ScreenUI.createColumnButton(skin, title + (selected ? ascending ? " ↑" : " ↓" : ""), selected);
        button.setName("sort-" + title);
        button.getLabel().setAlignment(align);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                event.stop();
                click(title);
                refresh.run();
            }
        });
        return button;
    }

    /**
     * Valor de uma nota como ela aparece na tela ("?", "B+", "70 ATÉ 78" ou "74"),
     * para a ordem não entregar o que o observador ainda não descobriu.
     */
    public static float shownRating(String shown) {
        if (shown == null || shown.isEmpty()) return -1f;
        char first = shown.charAt(0);
        if (Character.isDigit(first)) {
            float total = 0f;
            int count = 0;
            for (String part : shown.split("\\D+")) if (!part.isEmpty()) { total += Integer.parseInt(part); count++; }
            return total / count;
        }
        int grade = "FDCBA".indexOf(first);
        if (grade < 0) return -1f;
        float base = grade == 0 ? 40f : 45f + grade * 10f + (first == 'A' ? 2f : 0f);
        return base + (shown.indexOf('+') > 0 ? 4f : shown.indexOf('-') > 0 ? -4f : 0f);
    }
}
