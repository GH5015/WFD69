package io.github.some_example_name.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Catálogo único das sedes credenciadas para a final da WFL. */
public final class FinalHostCityCatalog {
    public static final class Candidate {
        public final String name;
        public final String displayName;
        public final String country;
        public final String countryCode;
        public final String venue;
        public final int capacity;
        public final String imagePath;

        private Candidate(String name, String displayName, String country, String countryCode,
                          String venue, int capacity, String imagePath) {
            this.name = name;
            this.displayName = displayName;
            this.country = country;
            this.countryCode = countryCode;
            this.venue = venue;
            this.capacity = capacity;
            this.imagePath = imagePath;
        }
    }

    private static final List<Candidate> CANDIDATES = Collections.unmodifiableList(Arrays.asList(
        new Candidate("London", "LONDRES", "Inglaterra", "ING", "Wembley Stadium", 90000, "final-host/london.png"),
        new Candidate("Rome", "ROMA", "Itália", "ITA", "Stadio Olimpico", 70634, "final-host/rome.png"),
        new Candidate("New York", "NOVA YORK", "Estados Unidos", "EUA", "Metropolitan WFL Stadium", 82000, "final-host/new-york.png"),
        new Candidate("Tokyo", "TÓQUIO", "Japão", "JPN", "Estádio Nacional de Tóquio", 72000, "final-host/tokyo.png"),
        new Candidate("Buenos Aires", "BUENOS AIRES", "Argentina", "ARG", "Estadio Monumental", 84000, "final-host/buenos-aires.png"),
        new Candidate("Mexico City", "CIDADE DO MÉXICO", "México", "MEX", "Estadio Azteca", 87523, "final-host/mexico-city.png")
    ));

    private FinalHostCityCatalog() { }
    public static List<Candidate> candidates() { return CANDIDATES; }

    public static Candidate find(String name) {
        if (name == null) return null;
        for (Candidate candidate : CANDIDATES) {
            if (candidate.name.equalsIgnoreCase(name)) return candidate;
        }
        return null;
    }

    /** Mantém saves antigos legíveis caso tenham uma sede do catálogo anterior. */
    public static String displayName(String name) {
        Candidate candidate = find(name);
        return candidate == null ? (name == null ? "A DEFINIR" : name.toUpperCase()) : candidate.displayName;
    }
}
