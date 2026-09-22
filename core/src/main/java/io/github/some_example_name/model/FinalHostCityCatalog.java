package io.github.some_example_name.model;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Monta as sedes da final a partir das cidades e estádios dos clubes da carreira. */
public final class FinalHostCityCatalog {
    public static final int CANDIDATE_COUNT = 6;
    public static final int PREFERRED_CAPACITY = 70_000;

    public static final class Candidate {
        public final String name;
        public final String displayName;
        public final String country;
        public final String countryCode;
        public final String venue;
        public final int capacity;
        public final String imagePath;
        public final String clubName;

        private Candidate(String name, String displayName, String country, String countryCode,
                          String venue, int capacity, String imagePath, String clubName) {
            this.name = name;
            this.displayName = displayName;
            this.country = country;
            this.countryCode = countryCode;
            this.venue = venue;
            this.capacity = capacity;
            this.imagePath = imagePath;
            this.clubName = clubName;
        }
    }

    /** Somente cidades que possuem uma franquia ativa podem participar. */
    public static List<Candidate> candidates(League league) {
        if (league == null) return Collections.emptyList();
        int targetSeason = league.getCurrentSeason() + 1;
        List<Club> active = new ArrayList<>();
        for (Club club : league.getClubs()) {
            if (club != null && club.getStartYear() <= targetSeason) active.add(club);
        }
        active.sort(Comparator
            .comparingInt(FinalHostCityCatalog::hostScore).reversed()
            .thenComparing(Club::getName));

        Map<String, Candidate> qualified = new LinkedHashMap<>();
        Map<String, Candidate> reserves = new LinkedHashMap<>();
        for (Club club : active) {
            Candidate candidate = fromClub(club);
            String cityKey = normalize(candidate.name);
            reserves.putIfAbsent(cityKey, candidate);
            if (candidate.capacity >= PREFERRED_CAPACITY) qualified.putIfAbsent(cityKey, candidate);
        }

        List<Candidate> result = new ArrayList<>(qualified.values());
        if (result.size() < CANDIDATE_COUNT) {
            for (Map.Entry<String, Candidate> entry : reserves.entrySet()) {
                if (result.size() >= CANDIDATE_COUNT) break;
                if (!qualified.containsKey(entry.getKey())) result.add(entry.getValue());
            }
        }
        if (result.size() > CANDIDATE_COUNT) result = new ArrayList<>(result.subList(0, CANDIDATE_COUNT));
        return Collections.unmodifiableList(result);
    }

    public static Candidate find(League league, String cityName) {
        return find(league, cityName, null);
    }

    public static Candidate find(League league, String cityName, String clubName) {
        if (league != null) {
            int targetSeason = league.getCurrentSeason() + 1;
            for (Club club : league.getClubs()) {
                if (club == null || club.getStartYear() > targetSeason) continue;
                Candidate candidate = fromClub(club);
                if (clubName != null && clubName.equalsIgnoreCase(candidate.clubName)) return candidate;
                if (clubName == null && sameCity(candidate.name, cityName)) return candidate;
            }
        }
        return legacy(cityName);
    }

    private static Candidate fromClub(Club club) {
        ClubProfile profile = ClubProfile.forClub(club);
        String city = profile.city == null || profile.city.trim().isEmpty() ? club.getName() : profile.city.trim();
        int separator = city.indexOf('/');
        if (separator > 0) city = city.substring(0, separator).trim();
        return new Candidate(city, city.toUpperCase(Locale.ROOT), club.getCountry(),
            countryCode(club.getCountry()), club.getStadiumName(), club.getStadiumCapacity(),
            imageForCity(city), club.getName());
    }

    private static int hostScore(Club club) {
        return club.getStadiumCapacity()
            + club.getStadiumCondition() * 220
            + club.getReputation() * 160;
    }

    private static String imageForCity(String city) {
        String key = normalize(city);
        if (key.contains("rio de janeiro")) return "final-host/rio-de-janeiro.png";
        if (key.contains("madrid")) return "final-host/madrid.png";
        if (key.contains("barcelona")) return "final-host/barcelona.png";
        if (key.contains("milano") || key.contains("milan")) return "final-host/milano.png";
        if (key.contains("budapest")) return "final-host/budapest.png";
        if (key.contains("lisboa") || key.contains("lisbon")) return "final-host/lisboa.png";
        if (key.contains("buenos aires")) return "final-host/buenos-aires.png";
        if (key.contains("london") || key.contains("londres")) return "final-host/london.png";
        if (key.contains("tokyo") || key.contains("toquio")) return "final-host/tokyo.png";
        if (key.contains("nova york") || key.contains("new york")) return "final-host/new-york.png";
        if (key.contains("mexico")) return "final-host/mexico-city.png";
        return "playoffs/bracket-stadium.png";
    }

    private static String countryCode(String country) {
        if (country == null) return "WFL";
        String key = normalize(country);
        if (key.equals("brasil")) return "BRA";
        if (key.equals("italia")) return "ITA";
        if (key.equals("alemanha")) return "ALE";
        if (key.equals("inglaterra")) return "ING";
        if (key.equals("holanda")) return "HOL";
        if (key.equals("espanha")) return "ESP";
        if (key.equals("hungria")) return "HUN";
        if (key.equals("portugal")) return "POR";
        if (key.equals("argentina")) return "ARG";
        if (key.equals("uruguai")) return "URU";
        if (key.equals("franca")) return "FRA";
        if (key.equals("japao")) return "JPN";
        if (key.equals("coreia do sul")) return "COR";
        if (key.equals("ira")) return "IRA";
        if (key.equals("iraque")) return "IRQ";
        if (key.equals("israel")) return "ISR";
        if (key.equals("mexico")) return "MEX";
        if (key.equals("egito")) return "EGI";
        if (key.equals("eua")) return "EUA";
        return country.length() <= 3 ? country.toUpperCase(Locale.ROOT)
            : country.substring(0, 3).toUpperCase(Locale.ROOT);
    }

    /** Compatibilidade visual e de carregamento para carreiras gravadas antes do catálogo dinâmico. */
    private static Candidate legacy(String name) {
        if (name == null) return null;
        String key = normalize(name);
        if (key.equals("london")) return old(name, "LONDRES", "Inglaterra", "ING", "Wembley Stadium", 90_000, "final-host/london.png");
        if (key.equals("rome")) return old(name, "ROMA", "Itália", "ITA", "Stadio Olimpico", 70_634, "final-host/rome.png");
        if (key.equals("new york")) return old(name, "NOVA YORK", "Estados Unidos", "EUA", "Metropolitan WFL Stadium", 82_000, "final-host/new-york.png");
        if (key.equals("tokyo")) return old(name, "TÓQUIO", "Japão", "JPN", "Estádio Nacional de Tóquio", 72_000, "final-host/tokyo.png");
        if (key.equals("buenos aires")) return old(name, "BUENOS AIRES", "Argentina", "ARG", "Estadio Monumental", 84_000, "final-host/buenos-aires.png");
        if (key.equals("mexico city")) return old(name, "CIDADE DO MÉXICO", "México", "MEX", "Estadio Azteca", 87_523, "final-host/mexico-city.png");
        return null;
    }

    private static Candidate old(String name, String display, String country, String code,
                                 String venue, int capacity, String image) {
        return new Candidate(name, display, country, code, venue, capacity, image, "CARREIRA ANTERIOR");
    }

    public static String displayName(String name) {
        Candidate candidate = legacy(name);
        return candidate == null ? (name == null ? "A DEFINIR" : name.toUpperCase(Locale.ROOT)) : candidate.displayName;
    }

    private static boolean sameCity(String first, String second) {
        return second != null && normalize(first).equals(normalize(second));
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private FinalHostCityCatalog() { }
}
