package io.github.some_example_name.utils;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Generates player identities whose names are coherent with their nationality. */
public final class NameGenerator {

    private static final String[] NATIONALITIES = {
        "Argentina", "Brasil", "Alemanha", "Espanha", "França", "Holanda",
        "Inglaterra", "Itália", "Japão", "México", "Polônia", "Portugal",
        "Suécia", "Uruguai", "Estados Unidos", "Iugoslávia", "Dinamarca", "Peru"
    };

    private static final Random RANDOM = new Random();
    private static final Map<String, NamePool> POOLS = new HashMap<>();

    private static final NamePool BRAZILIAN = pool(
        "Carlos|José|João|Paulo|Luiz|Roberto|Antônio|Sérgio|Ademir|Edson|Márcio|Renato",
        "Silva|Santos|Oliveira|Souza|Pereira|Costa|Rodrigues|Almeida|Nascimento|Ribeiro|Carvalho|Gomes"
    );
    private static final NamePool HISPANIC = pool(
        "Carlos|José|Miguel|Javier|Ricardo|Héctor|Alberto|Fernando|Raúl|Óscar|Sergio|Luis",
        "García|Rodríguez|González|Fernández|López|Martínez|Sánchez|Romero|Navarro|Herrera|Suárez|Mendoza"
    );
    private static final NamePool PORTUGUESE = pool(
        "João|António|Manuel|Rui|Paulo|Nuno|Fernando|Luís|José|Jorge|Vítor|Carlos",
        "Silva|Santos|Ferreira|Pereira|Oliveira|Costa|Rodrigues|Martins|Sousa|Fernandes|Gomes|Lopes"
    );
    private static final NamePool ITALIAN = pool(
        "Giuseppe|Giovanni|Marco|Paolo|Roberto|Antonio|Franco|Alessandro|Stefano|Carlo|Luigi|Giorgio",
        "Rossi|Bianchi|Romano|Conti|Ricci|Gallo|Costa|Fontana|Moretti|Lombardi|Ferrari|Esposito"
    );
    private static final NamePool GERMAN = pool(
        "Hans|Klaus|Wolfgang|Franz|Gerd|Jürgen|Dieter|Karl|Uwe|Bernd|Rainer|Helmut",
        "Müller|Schmidt|Schneider|Fischer|Weber|Meyer|Wagner|Becker|Hoffmann|Schäfer|Koch|Bauer"
    );
    private static final NamePool BRITISH = pool(
        "John|Peter|David|Michael|Robert|George|Alan|Brian|Kevin|Steven|Paul|James",
        "Smith|Jones|Taylor|Brown|Wilson|Davies|Evans|Thomas|Roberts|Johnson|Walker|Wright"
    );
    private static final NamePool DUTCH = pool(
        "Johan|Jan|Willem|Piet|Ruud|Henk|Rob|Kees|Arie|Theo|Marco|Frank",
        "de Jong|Jansen|de Vries|van Dijk|Bakker|Visser|Smit|Meijer|de Boer|Mulder|Bos|Vos"
    );
    private static final NamePool FRENCH = pool(
        "Jean|Michel|Alain|Bernard|Philippe|Pierre|Robert|Christian|Didier|François|Laurent|Thierry",
        "Martin|Bernard|Dubois|Thomas|Robert|Richard|Petit|Durand|Leroy|Moreau|Simon|Laurent"
    );
    private static final NamePool HUNGARIAN = pool(
        "László|István|József|Sándor|Ferenc|Gábor|Zoltán|Imre|Tibor|Miklós|András|György",
        "Nagy|Kovács|Tóth|Szabó|Horváth|Varga|Kiss|Molnár|Németh|Farkas|Balogh|Papp"
    );
    private static final NamePool JAPANESE = pool(
        "Hiroshi|Takeshi|Kenji|Masao|Akira|Kazuo|Shinji|Taro|Yasuo|Koji|Naoki|Takashi",
        "Sato|Suzuki|Takahashi|Tanaka|Watanabe|Ito|Yamamoto|Nakamura|Kobayashi|Kato|Yoshida|Yamada"
    );
    private static final NamePool KOREAN = pool(
        "Min-jun|Ji-hoon|Sung-ho|Dong-hyun|Jae-sung|Young-ho|Hyun-woo|Tae-jin|Jin-soo|Seung-min|Jun-ho|Sang-chul",
        "Kim|Lee|Park|Choi|Jung|Kang|Cho|Yoon|Jang|Lim|Han|Shin"
    );
    private static final NamePool PERSIAN = pool(
        "Ali|Reza|Hossein|Mehdi|Farhad|Nasser|Javad|Karim|Parviz|Hamid|Masoud|Bahram",
        "Hosseini|Mohammadi|Ahmadi|Karimi|Rahimi|Ebrahimi|Moradi|Kazemi|Jafari|Azizi|Daei|Bagheri"
    );
    private static final NamePool ARABIC = pool(
        "Ahmed|Ali|Hassan|Omar|Khalid|Mahmoud|Ibrahim|Youssef|Mustafa|Sami|Nabil|Adnan",
        "Hassan|Hussein|Abbas|Mahmoud|Khalil|Saleh|Hamid|Rahman|Karim|Nasser|Fadel|Kadhim"
    );
    private static final NamePool ISRAELI = pool(
        "David|Yossi|Avi|Moshe|Eli|Ron|Amir|Eyal|Itzhak|Shlomo|Uri|Gideon",
        "Cohen|Levi|Mizrahi|Peretz|Biton|Dahan|Friedman|Azoulay|Ben-David|Ohana|Malka|Shapira"
    );
    private static final NamePool POLISH = pool(
        "Jan|Piotr|Andrzej|Marek|Tomasz|Krzysztof|Jerzy|Zbigniew|Wojciech|Adam|Jacek|Robert",
        "Nowak|Kowalski|Wiśniewski|Wójcik|Kowalczyk|Kamiński|Lewandowski|Zieliński|Szymański|Woźniak|Dąbrowski|Kozłowski"
    );
    private static final NamePool SCANDINAVIAN = pool(
        "Lars|Erik|Anders|Johan|Sven|Nils|Mikael|Per|Björn|Henrik|Thomas|Magnus",
        "Andersson|Johansson|Karlsson|Nilsson|Eriksson|Larsson|Olsson|Persson|Svensson|Gustafsson|Lindberg|Berg"
    );
    private static final NamePool SOUTH_SLAVIC = pool(
        "Dragan|Zoran|Milan|Slobodan|Dejan|Goran|Branko|Nikola|Darko|Vladimir|Miroslav|Predrag",
        "Jovanović|Petrović|Nikolić|Marković|Đorđević|Stojanović|Ilić|Pavlović|Milošević|Kovačević|Savić|Popović"
    );
    private static final NamePool TURKISH = pool(
        "Mehmet|Mustafa|Ahmet|Ali|Hasan|Hüseyin|İbrahim|Murat|Kemal|Yusuf|Ömer|Orhan",
        "Yılmaz|Kaya|Demir|Şahin|Çelik|Yıldız|Yıldırım|Öztürk|Aydın|Özdemir|Arslan|Doğan"
    );
    private static final NamePool GREEK = pool(
        "Giorgos|Nikos|Dimitris|Kostas|Vasilis|Giannis|Christos|Antonis|Stavros|Panagiotis|Thanasis|Manolis",
        "Papadopoulos|Georgiou|Nikolaidis|Dimitriou|Konstantinou|Vasileiou|Pappas|Christodoulou|Ioannidis|Alexandris|Karagiannis|Theodoridis"
    );
    private static final NamePool AFRICAN = pool(
        "Kwame|Kofi|Samuel|Emmanuel|Joseph|Ibrahim|Moussa|Oumar|Yaya|Seydou|Patrick|Daniel",
        "Mensah|Traoré|Koné|Diop|Touré|Camara|Diallo|Keita|Coulibaly|Asamoah|Boateng|Okafor"
    );

    static {
        register(BRAZILIAN, "Brasil");
        register(HISPANIC, "Argentina", "Uruguai", "Espanha", "México", "Chile", "Colômbia", "Peru", "Paraguai", "Equador", "Costa Rica", "Honduras");
        register(PORTUGUESE, "Portugal");
        register(ITALIAN, "Itália");
        register(GERMAN, "Alemanha", "Áustria", "Suíça");
        register(BRITISH, "Inglaterra", "Escócia", "Irlanda", "Irlanda do Norte", "País de Gales", "Estados Unidos", "EUA", "Canadá", "Austrália", "Nova Zelândia");
        register(DUTCH, "Holanda", "Países Baixos");
        register(FRENCH, "França", "Bélgica");
        register(HUNGARIAN, "Hungria");
        register(JAPANESE, "Japão");
        register(KOREAN, "Coreia do Sul");
        register(PERSIAN, "Irã");
        register(ARABIC, "Iraque", "Arábia Saudita", "Egito", "Marrocos", "Tunísia", "Argélia");
        register(ISRAELI, "Israel");
        register(POLISH, "Polônia", "Tchéquia", "Eslováquia");
        register(SCANDINAVIAN, "Suécia", "Dinamarca", "Noruega", "Finlândia", "Islândia");
        register(SOUTH_SLAVIC, "Iugoslávia", "Sérvia", "Croácia", "Bósnia", "Bósnia e Herzegovina", "Montenegro", "Macedônia");
        register(TURKISH, "Turquia");
        register(GREEK, "Grécia");
        register(AFRICAN, "Gana", "Nigéria", "Camarões", "Senegal", "Costa do Marfim", "Mali", "Togo", "Guiné", "África do Sul");
    }

    private NameGenerator() {
    }

    public static String generateName() {
        return generateName(RANDOM);
    }

    public static String generateNationality() {
        return generateNationality(RANDOM);
    }

    public static String generateName(Random random) {
        Random source = random != null ? random : RANDOM;
        return generateName(NATIONALITIES[source.nextInt(NATIONALITIES.length)], source);
    }

    public static String generateName(String country) {
        return generateName(country, RANDOM);
    }

    public static String generateName(String country, Random random) {
        Random source = random != null ? random : RANDOM;
        NamePool pool = findPool(country);
        return pool.firstNames[source.nextInt(pool.firstNames.length)] + " "
            + pool.lastNames[source.nextInt(pool.lastNames.length)];
    }

    public static String generateNationality(Random random) {
        Random source = random != null ? random : RANDOM;
        return NATIONALITIES[source.nextInt(NATIONALITIES.length)];
    }

    public static boolean supportsCountry(String country) {
        return country != null && POOLS.containsKey(countryKey(country));
    }

    /** Exposed for deterministic regression checks without leaking the name lists. */
    public static boolean isNameCompatible(String country, String name) {
        if (name == null) {
            return false;
        }
        NamePool pool = findPool(country);
        for (String firstName : pool.firstNames) {
            for (String lastName : pool.lastNames) {
                if ((firstName + " " + lastName).equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static NamePool findPool(String country) {
        NamePool pool = country == null ? null : POOLS.get(countryKey(country));
        return pool != null ? pool : BRITISH;
    }

    private static void register(NamePool pool, String... countries) {
        for (String country : countries) {
            POOLS.put(countryKey(country), pool);
        }
    }

    private static NamePool pool(String firstNames, String lastNames) {
        return new NamePool(firstNames.split("\\|"), lastNames.split("\\|"));
    }

    private static String countryKey(String country) {
        return Normalizer.normalize(country, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "")
            .trim()
            .toLowerCase(Locale.ROOT);
    }

    private static final class NamePool {
        private final String[] firstNames;
        private final String[] lastNames;

        private NamePool(String[] firstNames, String[] lastNames) {
            this.firstNames = firstNames;
            this.lastNames = lastNames;
        }
    }
}
