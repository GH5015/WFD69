package io.github.some_example_name;

import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.NameGenerator;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class CountryNameGeneratorRegressionTest {
    public static void main(String[] args) {
        GameDatabase database = new GameDatabase();
        Set<String> countries = new HashSet<>();
        for (Club club : database.getClubs()) {
            countries.add(club.getCountry());
            Set<String> squadNames = new HashSet<>();
            int generatedForCountry = 0;
            for (Player player : club.getSquad()) {
                require(squadNames.add(player.getName().toLowerCase()),
                    "Duplicate initial player name at " + club.getName() + ": " + player.getName());
                if (NameGenerator.isNameCompatible(club.getCountry(), player.getName())) {
                    generatedForCountry++;
                }
            }
            require(generatedForCountry > 0,
                "Initial filler players do not follow the country of " + club.getName());
        }

        require(countries.size() == 17, "Unexpected initial country catalog size: " + countries.size());
        for (String country : countries) {
            require(NameGenerator.supportsCountry(country), "Missing initial name pool for " + country);
            verifyPool(country);
        }

        String[] marketCountries = {
            "Brasil", "Argentina", "Uruguai", "Chile", "Colômbia", "México",
            "Inglaterra", "Escócia", "Irlanda", "França", "Itália", "Espanha",
            "Portugal", "Holanda", "Alemanha", "Suécia", "Polônia", "Hungria",
            "Iugoslávia", "Grécia", "Turquia", "Japão", "Coreia do Sul", "Irã",
            "Nigéria", "Senegal", "Marrocos", "Gana", "Austrália", "Canadá"
        };
        for (String country : marketCountries) {
            require(NameGenerator.supportsCountry(country), "Missing market name pool for " + country);
            verifyPool(country);
        }

        require(!NameGenerator.generateName("Japão", new Random(7L))
                .equals(NameGenerator.generateName("Brasil", new Random(7L))),
            "Different countries should not silently share the generic Brazilian pool");

        System.out.println("Country names: all initial clubs and free-agent nationalities use compatible pools.");
    }

    private static void verifyPool(String country) {
        Random random = new Random(1969L);
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 80; i++) {
            String name = NameGenerator.generateName(country, random);
            require(NameGenerator.isNameCompatible(country, name),
                "Generated name does not belong to " + country + ": " + name);
            generated.add(name);
        }
        require(generated.size() >= 45,
            "Name pool has too little variety for " + country + ": " + generated.size());
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
