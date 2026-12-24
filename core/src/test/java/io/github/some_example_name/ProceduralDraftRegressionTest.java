package io.github.some_example_name;

import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.NameGenerator;
import java.util.*;

public final class ProceduralDraftRegressionTest {
    public static void main(String[] args) {
        for (int year : new int[]{2027, 2030, 2045, 2090}) {
            List<Player> first = DraftClassRepository.getClassForYear(year);
            List<Player> second = DraftClassRepository.getClassForYear(year);
            require(first.size() == 60 && second.size() == 60, "Missing future draft picks");
            Set<String> names = new HashSet<>();
            for (int i = 0; i < first.size(); i++) {
                Player a = first.get(i), b = second.get(i);
                require(a.getAge() >= 18 && a.getAge() <= 21, "Ineligible age: " + a.getName());
                require(names.add(a.getName().toLowerCase(Locale.ROOT)), "Duplicate prospect");
                String baseName = a.getName().replaceFirst(" \\d+$", "");
                require(NameGenerator.isNameCompatible(a.getNationality(), baseName), "Name/country mismatch: " + a.getName());
                require(a.getName().equals(b.getName()) && a.getNationality().equals(b.getNationality())
                    && a.getAge() == b.getAge() && a.getPrimaryPosition() == b.getPrimaryPosition()
                    && a.getOverall() == b.getOverall() && a.getPotential() == b.getPotential(), "Draft is not deterministic");
                require(a.getPotential() >= a.getOverall(), "Potential below current overall");
            }
        }
        System.out.println("Future drafts: 60 unique prospects, country-compatible names, ages 18-21 and deterministic classes OK.");
    }
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
