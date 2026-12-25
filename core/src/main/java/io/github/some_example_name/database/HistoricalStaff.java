package io.github.some_example_name.database;

import io.github.some_example_name.model.StaffRole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Treinadores e profissionais que marcaram o futebol real. Cada um só existe no mercado
 * durante os anos em que trabalhou: chega como aposta, cresce em cinco temporadas e se aposenta.
 */
public final class HistoricalStaff {
    /** Temporadas até o auge e quanto falta de qualidade na estreia. */
    private static final int YEARS_TO_PEAK = 5, DEBUT_PENALTY = 10;
    private static final Map<String, Figure> BY_NAME = new LinkedHashMap<>();
    private static final Map<StaffRole, List<Figure>> BY_ROLE = new EnumMap<>(StaffRole.class);

    static {
        // COACH
        add(StaffRole.COACH, "Rinus Michels", "Holanda", "Futebol total", 99, 1969, 1992, "Criador do Futebol Total, campeão europeu de 1971 e da Euro de 1988.");
        add(StaffRole.COACH, "Helenio Herrera", "Argentina", "Organização defensiva", 95, 1969, 1981, "O mago do catenaccio, bicampeão europeu com a Inter nos anos 60.");
        add(StaffRole.COACH, "Nereo Rocco", "Itália", "Bloco defensivo", 92, 1969, 1977, "Campeão europeu com o Milan em 1963 e 1969.");
        add(StaffRole.COACH, "Ferruccio Valcareggi", "Itália", "Bloco defensivo", 86, 1969, 1985, "Campeão da Euro de 1968 e finalista da Copa de 1970 com a Itália.");
        add(StaffRole.COACH, "Matt Busby", "Escócia", "Futebol ofensivo", 94, 1969, 1972, "Reergueu o Manchester United e o fez campeão europeu em 1968.");
        add(StaffRole.COACH, "Bill Shankly", "Escócia", "Pressão e intensidade", 95, 1969, 1976, "Tirou o Liverpool da segunda divisão e construiu um gigante.");
        add(StaffRole.COACH, "Bob Paisley", "Inglaterra", "Posse e circulação", 97, 1974, 1985, "Três Copas dos Campeões com o Liverpool.");
        add(StaffRole.COACH, "Jock Stein", "Escócia", "Ataque vertical", 96, 1969, 1985, "Campeão europeu de 1967 com o Celtic.");
        add(StaffRole.COACH, "Alf Ramsey", "Inglaterra", "Equilíbrio tático", 90, 1969, 1978, "Campeão mundial com a Inglaterra em 1966.");
        add(StaffRole.COACH, "Bertie Mee", "Inglaterra", "Organização defensiva", 88, 1969, 1977, "Levou o Arsenal à dobradinha inglesa de 1971.");
        add(StaffRole.COACH, "Bill Nicholson", "Inglaterra", "Futebol ofensivo", 90, 1969, 1976, "Dobradinha histórica com o Tottenham em 1961.");
        add(StaffRole.COACH, "Don Revie", "Inglaterra", "Jogo direto", 90, 1969, 1984, "Transformou o Leeds em bicampeão inglês.");
        add(StaffRole.COACH, "Joe Mercer", "Inglaterra", "Futebol ofensivo", 85, 1969, 1977, "Campeão inglês de 1968 com o Manchester City.");
        add(StaffRole.COACH, "Ron Greenwood", "Inglaterra", "Posse e circulação", 84, 1969, 1982, "Comandou o West Ham e a Inglaterra na Copa de 1982.");
        add(StaffRole.COACH, "Vic Buckingham", "Inglaterra", "Futebol total", 90, 1969, 1979, "Passou por Ajax e Barcelona e lançou Cruyff no profissional.");
        add(StaffRole.COACH, "Brian Clough", "Inglaterra", "Gestão de elenco", 97, 1969, 1993, "Bicampeão europeu com o Nottingham Forest.");
        add(StaffRole.COACH, "Bobby Robson", "Inglaterra", "Gestão de elenco", 92, 1969, 2004, "Do Ipswich campeão da Uefa à semifinal da Copa de 1990.");
        add(StaffRole.COACH, "Graham Taylor", "Inglaterra", "Jogo direto", 79, 1972, 2003, "Levou o Watford da quarta divisão ao vice inglês.");
        add(StaffRole.COACH, "Alex Ferguson", "Escócia", "Ataque vertical", 99, 1974, 2013, "Treze títulos ingleses e duas Champions com o Manchester United.");
        add(StaffRole.COACH, "Howard Kendall", "Inglaterra", "Equilíbrio tático", 84, 1979, 1999, "Bicampeão inglês com o Everton nos anos 80.");
        add(StaffRole.COACH, "Howard Wilkinson", "Inglaterra", "Jogo direto", 79, 1982, 2004, "Campeão inglês de 1992 com o Leeds.");
        add(StaffRole.COACH, "George Graham", "Escócia", "Bloco defensivo", 85, 1982, 2001, "Dois títulos ingleses com a defesa do Arsenal.");
        add(StaffRole.COACH, "Kenny Dalglish", "Escócia", "Posse e circulação", 88, 1985, 2012, "Campeão inglês com Liverpool e Blackburn.");
        add(StaffRole.COACH, "Roy Hodgson", "Inglaterra", "Organização defensiva", 76, 1976, 2024, "Quase cinco décadas à beira do campo em oito países.");
        add(StaffRole.COACH, "Harry Redknapp", "Inglaterra", "Gestão de elenco", 74, 1983, 2017, "Campeão da Copa da Inglaterra de 2008 com o Portsmouth.");
        add(StaffRole.COACH, "Sam Allardyce", "Inglaterra", "Jogo direto", 71, 1991, 2023, "Especialista em salvar times do rebaixamento.");
        add(StaffRole.COACH, "Sean Dyche", "Inglaterra", "Jogo direto", 70, 2011, 2040, "Levou o Burnley de volta às copas europeias.");
        add(StaffRole.COACH, "Eddie Howe", "Inglaterra", "Pressão e intensidade", 82, 2008, 2040, "Subiu o Bournemouth e recolocou o Newcastle na Champions.");
        add(StaffRole.COACH, "Graham Potter", "Inglaterra", "Posse e circulação", 73, 2011, 2040, "Levou o Östersund da quarta divisão sueca à Liga Europa.");
        add(StaffRole.COACH, "Billy Bingham", "Irlanda do Norte", "Organização defensiva", 79, 1969, 1993, "Classificou a Irlanda do Norte para as Copas de 1982 e 1986.");
        add(StaffRole.COACH, "Martin O'Neill", "Irlanda do Norte", "Jogo direto", 81, 1987, 2030, "Tríplice coroa escocesa com o Celtic em 2001.");
        add(StaffRole.COACH, "Mário Zagallo", "Brasil", "Gestão de estrelas", 94, 1969, 2002, "Comandou o Brasil tricampeão mundial em 1970.");
        add(StaffRole.COACH, "Osvaldo Brandão", "Brasil", "Gestão de elenco", 91, 1969, 1986, "Encerrou o jejum do Corinthians em 1977 e brilhou no Palmeiras.");
        add(StaffRole.COACH, "João Saldanha", "Brasil", "Futebol ofensivo", 83, 1969, 1975, "Classificou o Brasil para a Copa de 1970 com as Feras do Saldanha.");
        add(StaffRole.COACH, "Telê Santana", "Brasil", "Futebol ofensivo", 97, 1969, 1996, "Encantou em 1982 e foi bicampeão mundial com o São Paulo.");
        add(StaffRole.COACH, "Didi", "Brasil", "Posse e circulação", 82, 1969, 1990, "Bicampeão mundial em campo, levou o Peru às quartas em 1970.");
        add(StaffRole.COACH, "Rubens Minelli", "Brasil", "Equilíbrio tático", 88, 1969, 1997, "Tricampeão brasileiro seguido, por Inter e São Paulo.");
        add(StaffRole.COACH, "Ênio Andrade", "Brasil", "Organização defensiva", 86, 1972, 1994, "Campeão brasileiro com Inter, Grêmio e Coritiba.");
        add(StaffRole.COACH, "Evaristo de Macedo", "Brasil", "Futebol ofensivo", 81, 1972, 2007, "Campeão brasileiro de 1988 com o Bahia.");
        add(StaffRole.COACH, "Carlos Alberto Parreira", "Brasil", "Equilíbrio tático", 89, 1975, 2010, "Campeão mundial com o Brasil em 1994.");
        add(StaffRole.COACH, "Cláudio Coutinho", "Brasil", "Posse e circulação", 86, 1976, 1981, "Montou o Flamengo que dominaria os anos 80.");
        add(StaffRole.COACH, "Joel Santana", "Brasil", "Gestão de elenco", 73, 1981, 2017, "Campeão carioca pelos quatro grandes do Rio.");
        add(StaffRole.COACH, "Antônio Lopes", "Brasil", "Organização defensiva", 80, 1981, 2010, "Campeão da Libertadores de 1998 com o Vasco.");
        add(StaffRole.COACH, "Luiz Felipe Scolari", "Brasil", "Jogo direto", 93, 1983, 2025, "Pentacampeão mundial com a Família Scolari em 2002.");
        add(StaffRole.COACH, "Vanderlei Luxemburgo", "Brasil", "Futebol ofensivo", 90, 1985, 2024, "Cinco vezes campeão brasileiro.");
        add(StaffRole.COACH, "Abel Braga", "Brasil", "Gestão de elenco", 81, 1985, 2023, "Campeão da Libertadores e do mundo com o Inter em 2006.");
        add(StaffRole.COACH, "Levir Culpi", "Brasil", "Futebol ofensivo", 75, 1986, 2020, "Campeão da Copa do Brasil por Cruzeiro e Atlético Mineiro.");
        add(StaffRole.COACH, "Tite", "Brasil", "Equilíbrio tático", 90, 1992, 2036, "Campeão da Libertadores e do mundo com o Corinthians em 2012.");
        add(StaffRole.COACH, "Muricy Ramalho", "Brasil", "Bloco defensivo", 87, 1994, 2016, "Tricampeão brasileiro seguido com o São Paulo.");
        add(StaffRole.COACH, "Mano Menezes", "Brasil", "Contra-ataque", 78, 1997, 2036, "Bicampeão da Copa do Brasil com o Cruzeiro.");
        add(StaffRole.COACH, "Cuca", "Brasil", "Ataque vertical", 82, 1998, 2036, "Campeão da Libertadores de 2013 com o Atlético Mineiro.");
        add(StaffRole.COACH, "Zico", "Brasil", "Futebol ofensivo", 78, 1999, 2017, "Campeão da Ásia com o Japão em 2004.");
        add(StaffRole.COACH, "Renato Gaúcho", "Brasil", "Gestão de elenco", 81, 2000, 2036, "Campeão da Libertadores como jogador e técnico do Grêmio.");
        add(StaffRole.COACH, "Dorival Júnior", "Brasil", "Equilíbrio tático", 79, 2003, 2038, "Campeão da Libertadores de 2022 com o Flamengo.");
        add(StaffRole.COACH, "Fernando Diniz", "Brasil", "Posse e circulação", 80, 2009, 2040, "Campeão da Libertadores de 2023 com o Fluminense.");
        add(StaffRole.COACH, "Rogério Ceni", "Brasil", "Posse e circulação", 78, 2017, 2040, "Campeão brasileiro de 2020 com o Flamengo.");
        add(StaffRole.COACH, "Osvaldo Zubeldía", "Argentina", "Organização defensiva", 92, 1969, 1982, "Tricampeão da Libertadores com o Estudiantes.");
        add(StaffRole.COACH, "Juan Carlos Lorenzo", "Argentina", "Jogo direto", 87, 1969, 1987, "Bicampeão da Libertadores com o Boca nos anos 70.");
        add(StaffRole.COACH, "Ángel Labruna", "Argentina", "Futebol ofensivo", 87, 1969, 1983, "Tirou o River de 18 anos sem título em 1975.");
        add(StaffRole.COACH, "César Luis Menotti", "Argentina", "Futebol ofensivo", 94, 1970, 2007, "Campeão mundial com a Argentina em 1978.");
        add(StaffRole.COACH, "Carlos Bilardo", "Argentina", "Organização defensiva", 93, 1971, 2004, "Campeão mundial com a Argentina de Maradona em 1986.");
        add(StaffRole.COACH, "Carlos Bianchi", "Argentina", "Contra-ataque", 95, 1985, 2014, "Quatro Libertadores, por Vélez e Boca Juniors.");
        add(StaffRole.COACH, "Marcelo Bielsa", "Argentina", "Pressão e intensidade", 91, 1990, 2034, "O professor que inspirou uma geração de treinadores.");
        add(StaffRole.COACH, "Ricardo La Volpe", "Argentina", "Posse e circulação", 76, 1983, 2020, "Sua saída de bola com o México em 2006 virou referência.");
        add(StaffRole.COACH, "Gerardo Martino", "Argentina", "Posse e circulação", 81, 1998, 2036, "Levou o Paraguai às quartas da Copa de 2010.");
        add(StaffRole.COACH, "Diego Simeone", "Argentina", "Bloco defensivo", 94, 2006, 2040, "Bicampeão espanhol com o Atlético de Madrid.");
        add(StaffRole.COACH, "Marcelo Gallardo", "Argentina", "Pressão e intensidade", 89, 2011, 2040, "Bicampeão da Libertadores com o River Plate.");
        add(StaffRole.COACH, "Jorge Sampaoli", "Argentina", "Pressão e intensidade", 84, 2002, 2038, "Campeão da Copa América de 2015 com o Chile.");
        add(StaffRole.COACH, "Lionel Scaloni", "Argentina", "Equilíbrio tático", 93, 2018, 2040, "Campeão mundial com a Argentina em 2022.");
        add(StaffRole.COACH, "Juan Hohberg", "Uruguai", "Equilíbrio tático", 90, 1969, 1985, "Levou o Uruguai ao quarto lugar na Copa de 1970.");
        add(StaffRole.COACH, "Luis Cubilla", "Uruguai", "Contra-ataque", 86, 1979, 2009, "Bicampeão da Libertadores com o Olimpia.");
        add(StaffRole.COACH, "Óscar Tabárez", "Uruguai", "Organização defensiva", 90, 1980, 2021, "O Maestro da semifinal de 2010 e da Copa América de 2011.");
        add(StaffRole.COACH, "Fernando Riera", "Chile", "Posse e circulação", 86, 1969, 1994, "Terceiro lugar com o Chile na Copa de 1962.");
        add(StaffRole.COACH, "Manuel Pellegrini", "Chile", "Futebol ofensivo", 87, 1988, 2036, "Campeão inglês de 2014 com o Manchester City.");
        add(StaffRole.COACH, "Francisco Maturana", "Colômbia", "Posse e circulação", 84, 1986, 2015, "Campeão da Libertadores de 1989 com o Atlético Nacional.");
        add(StaffRole.COACH, "Javier Aguirre", "México", "Jogo direto", 78, 1996, 2034, "Comandou o México em três Copas.");
        add(StaffRole.COACH, "Udo Lattek", "Alemanha", "Futebol ofensivo", 96, 1970, 1993, "Venceu os três torneios europeus por três clubes.");
        add(StaffRole.COACH, "Helmut Schön", "Alemanha", "Equilíbrio tático", 93, 1969, 1978, "Campeão da Euro de 1972 e do mundo em 1974.");
        add(StaffRole.COACH, "Hennes Weisweiler", "Alemanha", "Contra-ataque", 93, 1969, 1983, "Fez do Borussia Mönchengladbach uma potência.");
        add(StaffRole.COACH, "Dettmar Cramer", "Alemanha", "Inteligência tática", 89, 1969, 1985, "Bicampeão europeu com o Bayern e pioneiro no Japão.");
        add(StaffRole.COACH, "Otto Rehhagel", "Alemanha", "Organização defensiva", 89, 1974, 2012, "Campeão da Euro de 2004 com a Grécia.");
        add(StaffRole.COACH, "Jupp Heynckes", "Alemanha", "Pressão e intensidade", 94, 1979, 2018, "Tríplice coroa com o Bayern em 2013.");
        add(StaffRole.COACH, "Ottmar Hitzfeld", "Alemanha", "Equilíbrio tático", 95, 1983, 2014, "Campeão europeu com Dortmund e Bayern.");
        add(StaffRole.COACH, "Franz Beckenbauer", "Alemanha", "Gestão de estrelas", 91, 1984, 1996, "Campeão mundial como capitão e como técnico.");
        add(StaffRole.COACH, "Christoph Daum", "Alemanha", "Pressão e intensidade", 82, 1985, 2017, "Campeão alemão de 1992 com o Stuttgart.");
        add(StaffRole.COACH, "Joachim Löw", "Alemanha", "Posse e circulação", 91, 1995, 2034, "Campeão mundial com a Alemanha em 2014.");
        add(StaffRole.COACH, "Jürgen Klopp", "Alemanha", "Pressão e intensidade", 97, 2001, 2040, "Campeão europeu de 2019 com o Liverpool do gegenpressing.");
        add(StaffRole.COACH, "Thomas Tuchel", "Alemanha", "Equilíbrio tático", 92, 2009, 2040, "Campeão europeu de 2021 com o Chelsea.");
        add(StaffRole.COACH, "Julian Nagelsmann", "Alemanha", "Pressão e intensidade", 88, 2016, 2040, "Estreou na Bundesliga aos 28 anos.");
        add(StaffRole.COACH, "Hansi Flick", "Alemanha", "Pressão e intensidade", 91, 2019, 2040, "Seis títulos em um ano com o Bayern.");
        add(StaffRole.COACH, "Branko Zebec", "Iugoslávia", "Organização defensiva", 92, 1969, 1982, "Deu ao Bayern a dobradinha alemã de 1969.");
        add(StaffRole.COACH, "Miljan Miljanić", "Iugoslávia", "Pressão e intensidade", 85, 1969, 1990, "Bicampeão espanhol com o Real Madrid.");
        add(StaffRole.COACH, "Vujadin Boškov", "Iugoslávia", "Gestão de elenco", 87, 1969, 2001, "Campeão italiano de 1991 com a Sampdoria.");
        add(StaffRole.COACH, "Tomislav Ivić", "Croácia", "Pressão e intensidade", 85, 1969, 2004, "Campeão nacional em cinco países.");
        add(StaffRole.COACH, "Ivica Osim", "Bósnia", "Posse e circulação", 84, 1978, 2008, "Levou a Iugoslávia às quartas da Copa de 1990.");
        add(StaffRole.COACH, "Bora Milutinović", "Sérvia", "Contra-ataque", 77, 1977, 2009, "Dirigiu cinco seleções diferentes em cinco Copas.");
        add(StaffRole.COACH, "Zlatko Dalić", "Croácia", "Equilíbrio tático", 84, 2005, 2040, "Vice mundial de 2018 e terceiro de 2022 com a Croácia.");
        add(StaffRole.COACH, "Ernst Happel", "Áustria", "Pressão e intensidade", 96, 1969, 1992, "Campeão europeu com Feyenoord e Hamburgo.");
        add(StaffRole.COACH, "Lajos Baróti", "Hungria", "Equilíbrio tático", 89, 1969, 1982, "Dirigiu a Hungria em quatro Copas do Mundo.");
        add(StaffRole.COACH, "Béla Guttmann", "Hungria", "Futebol ofensivo", 91, 1969, 1974, "Bicampeão europeu com o Benfica.");
        add(StaffRole.COACH, "Ștefan Kovács", "Romênia", "Futebol total", 93, 1969, 1986, "Bicampeão europeu com o Ajax de Cruyff.");
        add(StaffRole.COACH, "Mircea Lucescu", "Romênia", "Futebol ofensivo", 87, 1979, 2026, "Campeão da Copa da Uefa de 2009 com o Shakhtar.");
        add(StaffRole.COACH, "Kazimierz Górski", "Polônia", "Contra-ataque", 90, 1970, 1986, "Ouro olímpico em 1972 e terceiro na Copa de 1974.");
        add(StaffRole.COACH, "Viktor Maslov", "Rússia", "Pressão e intensidade", 91, 1969, 1975, "Pioneiro do 4-4-2 e da marcação por pressão.");
        add(StaffRole.COACH, "Konstantin Beskov", "Rússia", "Posse e circulação", 85, 1969, 1994, "Mentor do jogo de passes do Spartak Moscou.");
        add(StaffRole.COACH, "Valeriy Lobanovskyi", "Ucrânia", "Pressão e intensidade", 96, 1969, 2002, "Uniu ciência e pressão no Dynamo de Kiev.");
        add(StaffRole.COACH, "Jozef Vengloš", "Eslováquia", "Equilíbrio tático", 81, 1969, 2002, "Levou a Tchecoslováquia às quartas da Copa de 1990.");
        add(StaffRole.COACH, "Zdeněk Zeman", "Tchéquia", "Futebol ofensivo", 78, 1983, 2024, "O 4-3-3 mais ofensivo que a Itália já viu.");
        add(StaffRole.COACH, "Raymond Goethals", "Bélgica", "Contra-ataque", 88, 1969, 1995, "Campeão europeu de 1993 com o Olympique de Marselha.");
        add(StaffRole.COACH, "Guy Thys", "Bélgica", "Contra-ataque", 84, 1969, 1991, "Levou a Bélgica à semifinal da Copa de 1986.");
        add(StaffRole.COACH, "Sven-Göran Eriksson", "Suécia", "Equilíbrio tático", 86, 1977, 2019, "Campeão italiano de 2000 com a Lazio.");
        add(StaffRole.COACH, "Richard Møller Nielsen", "Dinamarca", "Contra-ataque", 80, 1975, 2003, "Campeão da Euro de 1992 com a Dinamarca.");
        add(StaffRole.COACH, "Giovanni Trapattoni", "Itália", "Organização defensiva", 96, 1974, 2013, "Dez títulos nacionais em quatro países.");
        add(StaffRole.COACH, "Enzo Bearzot", "Itália", "Contra-ataque", 91, 1975, 1990, "Campeão mundial com a Itália em 1982.");
        add(StaffRole.COACH, "Arrigo Sacchi", "Itália", "Pressão e intensidade", 98, 1982, 2001, "Reinventou o Milan, bicampeão europeu.");
        add(StaffRole.COACH, "Marcello Lippi", "Itália", "Equilíbrio tático", 95, 1985, 2020, "Campeão europeu com a Juventus e do mundo em 2006.");
        add(StaffRole.COACH, "Claudio Ranieri", "Itália", "Contra-ataque", 83, 1986, 2026, "O milagre do Leicester campeão inglês em 2016.");
        add(StaffRole.COACH, "Fabio Capello", "Itália", "Organização defensiva", 95, 1991, 2018, "Quatro títulos italianos em cinco anos com o Milan.");
        add(StaffRole.COACH, "Carlo Ancelotti", "Itália", "Gestão de estrelas", 98, 1995, 2040, "Cinco Champions League como treinador.");
        add(StaffRole.COACH, "Luciano Spalletti", "Itália", "Posse e circulação", 87, 1995, 2038, "Campeão italiano de 2023 com o Napoli.");
        add(StaffRole.COACH, "Antonio Conte", "Itália", "Transições ofensivas", 91, 2006, 2040, "Campeão nacional com Juventus, Chelsea, Inter e Napoli.");
        add(StaffRole.COACH, "Gian Piero Gasperini", "Itália", "Pressão e intensidade", 87, 2003, 2038, "Campeão da Liga Europa de 2024 com a Atalanta.");
        add(StaffRole.COACH, "Walter Mazzarri", "Itália", "Contra-ataque", 75, 2001, 2030, "Recolocou o Napoli na Champions depois de duas décadas.");
        add(StaffRole.COACH, "Miguel Muñoz", "Espanha", "Gestão de estrelas", 95, 1969, 1988, "Nove Ligas e duas Copas dos Campeões com o Real Madrid.");
        add(StaffRole.COACH, "Luis Aragonés", "Espanha", "Posse e circulação", 91, 1974, 2009, "Campeão da Euro de 2008 com a Espanha.");
        add(StaffRole.COACH, "Javier Clemente", "Espanha", "Jogo direto", 79, 1981, 2019, "Bicampeão espanhol com o Athletic Bilbao.");
        add(StaffRole.COACH, "Rafael Benítez", "Espanha", "Organização defensiva", 88, 1993, 2036, "Campeão europeu de 2005 em Istambul com o Liverpool.");
        add(StaffRole.COACH, "Vicente del Bosque", "Espanha", "Posse e circulação", 94, 1994, 2016, "Campeão do mundo em 2010 e da Euro em 2012.");
        add(StaffRole.COACH, "Unai Emery", "Espanha", "Equilíbrio tático", 90, 2005, 2040, "Quatro títulos da Liga Europa.");
        add(StaffRole.COACH, "Pep Guardiola", "Espanha", "Posse e circulação", 99, 2007, 2040, "Tríplice coroa com Barcelona e Manchester City.");
        add(StaffRole.COACH, "Luis Enrique", "Espanha", "Posse e circulação", 95, 2008, 2040, "Campeão europeu com Barcelona e Paris Saint-Germain.");
        add(StaffRole.COACH, "Luis de la Fuente", "Espanha", "Posse e circulação", 87, 2013, 2038, "Campeão da Euro de 2024 com a Espanha.");
        add(StaffRole.COACH, "Xabi Alonso", "Espanha", "Posse e circulação", 87, 2019, 2040, "Campeão alemão invicto com o Leverkusen.");
        add(StaffRole.COACH, "Mikel Arteta", "Espanha", "Posse e circulação", 87, 2019, 2040, "Recolocou o Arsenal na briga pelo título.");
        add(StaffRole.COACH, "Roberto Martínez", "Espanha", "Posse e circulação", 77, 2007, 2040, "Terceiro lugar na Copa de 2018 com a Bélgica.");
        add(StaffRole.COACH, "Otto Glória", "Brasil", "Futebol ofensivo", 88, 1969, 1983, "Terceiro lugar com Portugal na Copa de 1966.");
        add(StaffRole.COACH, "José Maria Pedroto", "Portugal", "Posse e circulação", 87, 1969, 1984, "Preparou o Porto para as conquistas europeias.");
        add(StaffRole.COACH, "Artur Jorge", "Portugal", "Contra-ataque", 86, 1980, 2007, "Campeão europeu de 1987 com o Porto.");
        add(StaffRole.COACH, "Fernando Santos", "Portugal", "Bloco defensivo", 85, 1987, 2030, "Campeão da Euro de 2016 com Portugal.");
        add(StaffRole.COACH, "Jorge Jesus", "Portugal", "Futebol ofensivo", 87, 1990, 2036, "Libertadores e Brasileirão com o Flamengo em 2019.");
        add(StaffRole.COACH, "José Mourinho", "Portugal", "Bloco defensivo", 97, 2000, 2040, "Campeão europeu com Porto e Inter.");
        add(StaffRole.COACH, "Leonardo Jardim", "Portugal", "Transições ofensivas", 83, 2001, 2040, "Campeão francês de 2017 com o Monaco de Mbappé.");
        add(StaffRole.COACH, "Abel Ferreira", "Portugal", "Contra-ataque", 88, 2013, 2040, "Bicampeão da Libertadores com o Palmeiras.");
        add(StaffRole.COACH, "Rúben Amorim", "Portugal", "Transições ofensivas", 83, 2019, 2040, "Encerrou 19 anos de espera do Sporting em 2021.");
        add(StaffRole.COACH, "Kees Rijvers", "Holanda", "Futebol ofensivo", 84, 1969, 1984, "Tricampeão holandês com o PSV nos anos 70.");
        add(StaffRole.COACH, "Leo Beenhakker", "Holanda", "Futebol ofensivo", 86, 1972, 2009, "Tricampeão espanhol com o Real Madrid.");
        add(StaffRole.COACH, "Dick Advocaat", "Holanda", "Equilíbrio tático", 81, 1984, 2030, "Campeão da Copa da Uefa de 2008 com o Zenit.");
        add(StaffRole.COACH, "Johan Cruyff", "Holanda", "Futebol total", 97, 1985, 1996, "O Dream Team do Barcelona, campeão europeu de 1992.");
        add(StaffRole.COACH, "Louis van Gaal", "Holanda", "Posse e circulação", 93, 1986, 2023, "Campeão europeu de 1995 com o jovem Ajax.");
        add(StaffRole.COACH, "Guus Hiddink", "Holanda", "Gestão de elenco", 91, 1987, 2021, "Campeão europeu com o PSV e semifinalista com a Coreia.");
        add(StaffRole.COACH, "Erik ten Hag", "Holanda", "Posse e circulação", 80, 2012, 2040, "Semifinalista da Champions de 2019 com o Ajax.");
        add(StaffRole.COACH, "Albert Batteux", "França", "Futebol ofensivo", 89, 1969, 1981, "Oito títulos franceses com Reims e Saint-Étienne.");
        add(StaffRole.COACH, "Guy Roux", "França", "Formação de jovens", 85, 1969, 2007, "Mais de quatro décadas no Auxerre, campeão em 1996.");
        add(StaffRole.COACH, "Robert Herbin", "França", "Pressão e intensidade", 84, 1972, 1995, "Finalista europeu de 1976 com o Saint-Étienne.");
        add(StaffRole.COACH, "Michel Hidalgo", "França", "Futebol ofensivo", 90, 1975, 1991, "Campeão da Euro de 1984 com a França de Platini.");
        add(StaffRole.COACH, "Aimé Jacquet", "França", "Organização defensiva", 91, 1976, 1998, "Campeão mundial com a França em 1998.");
        add(StaffRole.COACH, "Claude Le Roy", "França", "Gestão de elenco", 73, 1980, 2021, "Campeão africano de 1988 com Camarões.");
        add(StaffRole.COACH, "Henri Michel", "França", "Futebol ofensivo", 79, 1982, 2012, "Ouro olímpico em 1984 e terceiro na Copa de 1986.");
        add(StaffRole.COACH, "Gérard Houllier", "França", "Contra-ataque", 86, 1976, 2011, "Cinco taças com o Liverpool em 2001.");
        add(StaffRole.COACH, "Arsène Wenger", "França", "Posse e circulação", 96, 1984, 2018, "Campeão inglês invicto com o Arsenal em 2004.");
        add(StaffRole.COACH, "Bruno Metsu", "França", "Contra-ataque", 76, 1987, 2012, "Levou o Senegal às quartas da Copa de 2002.");
        add(StaffRole.COACH, "Philippe Troussier", "França", "Pressão e intensidade", 74, 1984, 2024, "Campeão da Ásia de 2000 com o Japão.");
        add(StaffRole.COACH, "Didier Deschamps", "França", "Contra-ataque", 94, 2001, 2040, "Campeão mundial com a França em 2018.");
        add(StaffRole.COACH, "Hervé Renard", "França", "Contra-ataque", 81, 2004, 2040, "Campeão africano com Zâmbia e Costa do Marfim.");
        add(StaffRole.COACH, "Zinedine Zidane", "França", "Gestão de estrelas", 94, 2014, 2040, "Três Champions seguidas com o Real Madrid.");
        add(StaffRole.COACH, "Ken Naganuma", "Japão", "Contra-ataque", 78, 1969, 1976, "Bronze olímpico com o Japão em 1968.");
        add(StaffRole.COACH, "Akira Nishino", "Japão", "Futebol ofensivo", 77, 1994, 2021, "Venceu o Brasil nos Jogos de 1996, o Milagre de Miami.");
        add(StaffRole.COACH, "Takeshi Okada", "Japão", "Organização defensiva", 78, 1995, 2016, "Levou o Japão às oitavas da Copa de 2010.");
        add(StaffRole.COACH, "Hajime Moriyasu", "Japão", "Transições ofensivas", 82, 2012, 2040, "Venceu Alemanha e Espanha na Copa de 2022.");
        add(StaffRole.COACH, "Han Hong-ki", "Coreia do Sul", "Intensidade física", 82, 1969, 1977, "Dirigiu a Coreia do Sul no início dos anos 70.");
        add(StaffRole.COACH, "Kim Jung-nam", "Coreia do Sul", "Bloco defensivo", 75, 1982, 2008, "Levou a Coreia do Sul de volta à Copa em 1986.");
        add(StaffRole.COACH, "Cha Bum-kun", "Coreia do Sul", "Contra-ataque", 78, 1991, 2010, "Ídolo da Bundesliga e campeão coreano com o Suwon.");
        add(StaffRole.COACH, "Huh Jung-moo", "Coreia do Sul", "Pressão e intensidade", 75, 1993, 2012, "Levou a Coreia do Sul às oitavas em 2010.");
        add(StaffRole.COACH, "Mahmoud Bayati", "Irã", "Futebol ofensivo", 82, 1969, 1978, "Campeão da Ásia com o Irã em 1968.");
        add(StaffRole.COACH, "Heshmat Mohajerani", "Irã", "Equilíbrio tático", 82, 1971, 1990, "Levou o Irã à sua primeira Copa, em 1978.");
        add(StaffRole.COACH, "Adil Basher", "Iraque", "Jogo direto", 74, 1969, 1980, "Referência do futebol iraquiano nos anos 60 e 70.");
        add(StaffRole.COACH, "Ammo Baba", "Iraque", "Contra-ataque", 82, 1977, 1997, "Três Copas do Golfo com o Iraque.");
        add(StaffRole.COACH, "Emmanuel Scheffer", "Israel", "Intensidade física", 86, 1969, 1980, "Levou Israel à Copa de 1970.");
        add(StaffRole.COACH, "Avram Grant", "Israel", "Gestão de elenco", 73, 1986, 2025, "Finalista da Champions de 2008 com o Chelsea.");
        add(StaffRole.COACH, "Mahmoud El-Gohary", "Egito", "Bloco defensivo", 80, 1982, 2009, "Campeão africano como jogador e como técnico.");
        add(StaffRole.COACH, "Hassan Shehata", "Egito", "Futebol ofensivo", 84, 1986, 2013, "Três Copas Africanas seguidas com o Egito.");
        add(StaffRole.COACH, "Stephen Keshi", "Nigéria", "Contra-ataque", 75, 2004, 2016, "Campeão africano de 2013 com a Nigéria.");
        add(StaffRole.COACH, "Aliou Cissé", "Senegal", "Bloco defensivo", 77, 2015, 2040, "Primeiro título africano do Senegal, em 2022.");
        add(StaffRole.COACH, "Walid Regragui", "Marrocos", "Contra-ataque", 83, 2014, 2040, "Levou o Marrocos à semifinal da Copa de 2022.");
        // SCOUT
        add(StaffRole.SCOUT, "Waldemar de Brito", "Brasil", "Jovens promessas", 88, 1969, 1979, "Descobriu Pelé em Bauru e o levou ao Santos.");
        add(StaffRole.SCOUT, "Neném Prancha", "Brasil", "Talentos da praia", 86, 1969, 1976, "Olheiro folclórico das areias de Copacabana.");
        add(StaffRole.SCOUT, "Joe Armstrong", "Inglaterra", "Jovens promessas", 84, 1969, 1976, "Chefe dos olheiros de Matt Busby.");
        add(StaffRole.SCOUT, "Bob Bishop", "Irlanda do Norte", "Jovens promessas", 83, 1969, 1987, "Escreveu a Busby: \"acho que encontrei um gênio\". Era George Best.");
        add(StaffRole.SCOUT, "Geoff Twentyman", "Inglaterra", "Análise de potencial", 94, 1969, 1986, "Garimpou Ian Rush e Alan Hansen para o Liverpool.");
        add(StaffRole.SCOUT, "Peter Taylor", "Inglaterra", "Mercado doméstico", 91, 1969, 1984, "O olho de Brian Clough em Derby e Nottingham.");
        add(StaffRole.SCOUT, "Tony Collins", "Inglaterra", "Análise de adversários", 85, 1969, 2000, "Pioneiro dos dossiês de adversários no Leeds de Revie.");
        add(StaffRole.SCOUT, "Josep Maria Minguella", "Espanha", "Talento sul-americano", 87, 1975, 2005, "Aproximou Maradona e Messi do Barcelona.");
        add(StaffRole.SCOUT, "Aurélio Pereira", "Portugal", "Jovens promessas", 97, 1978, 2019, "Descobriu Futre, Figo e Cristiano Ronaldo.");
        add(StaffRole.SCOUT, "Ariedo Braida", "Itália", "Mercado internacional", 92, 1986, 2019, "Montou o Milan de Van Basten, Weah e Shevchenko.");
        add(StaffRole.SCOUT, "Carles Rexach", "Espanha", "Jovens promessas", 88, 1987, 2012, "Fechou com Messi em um guardanapo.");
        add(StaffRole.SCOUT, "Ton Pronk", "Holanda", "Jovens promessas", 82, 1988, 2010, "Defendeu o Ajax em campo e depois chefiou seus olheiros.");
        add(StaffRole.SCOUT, "Giovanni Sartori", "Itália", "Mercado alternativo", 88, 1992, 2038, "A mente por trás do Chievo e da Atalanta.");
        add(StaffRole.SCOUT, "Walter Sabatini", "Itália", "Talento sul-americano", 87, 1992, 2030, "Trouxe Marquinhos e Salah para a Roma.");
        add(StaffRole.SCOUT, "Piet de Visser", "Holanda", "Talento sul-americano", 95, 1993, 2022, "Indicou Ronaldo ao PSV e aconselhou o Chelsea.");
        add(StaffRole.SCOUT, "Frank Arnesen", "Dinamarca", "Mercado internacional", 84, 1994, 2024, "Diretor do PSV que apostou em Ronaldo e Robben.");
        add(StaffRole.SCOUT, "Steve Rowley", "Inglaterra", "Mercado internacional", 89, 1996, 2017, "Chefe dos olheiros do Arsenal de Wenger.");
        add(StaffRole.SCOUT, "Francis Cagigao", "Espanha", "Jovens europeus", 88, 1997, 2036, "Levou Fàbregas ao Arsenal.");
        add(StaffRole.SCOUT, "Monchi", "Espanha", "Mercado internacional", 95, 2000, 2040, "Transformou o Sevilla em especialista em Liga Europa.");
        add(StaffRole.SCOUT, "Graham Carr", "Inglaterra", "Mercado francês", 81, 2001, 2017, "Encheu o Newcastle de talentos da França.");
        add(StaffRole.SCOUT, "Steve Walsh", "Inglaterra", "Mercado alternativo", 87, 2006, 2032, "Achou Vardy, Mahrez e Kanté para o Leicester.");
        add(StaffRole.SCOUT, "Gilles Grimandi", "França", "Mercado francês", 83, 2006, 2036, "Olheiro do Arsenal na França por mais de uma década.");
        add(StaffRole.SCOUT, "Sven Mislintat", "Alemanha", "Análise de dados", 89, 2007, 2040, "Indicou Lewandowski e Kagawa ao Dortmund.");
        add(StaffRole.SCOUT, "Pablo Longoria", "Espanha", "Análise de potencial", 82, 2008, 2040, "De olheiro a presidente do Marselha antes dos 35 anos.");
        add(StaffRole.SCOUT, "David Pleat", "Inglaterra", "Mercado doméstico", 76, 2010, 2030, "Recomendou Dele Alli ao Tottenham.");
        add(StaffRole.SCOUT, "Juni Calafat", "Espanha", "Talento sul-americano", 95, 2013, 2040, "Levou Vinícius Júnior e Rodrygo ao Real Madrid.");
        add(StaffRole.SCOUT, "Luis Campos", "Portugal", "Análise de potencial", 93, 2012, 2040, "Montou o Monaco e o Lille campeões franceses.");
        add(StaffRole.SCOUT, "Andrea Berta", "Itália", "Mercado internacional", 85, 2013, 2040, "Trouxe Oblak e Griezmann ao Atlético de Madrid.");
        // DEVELOPMENT_DIRECTOR
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Jany van der Veen", "Holanda", "Academia de base", 95, 1969, 1985, "Levou Cruyff para a base do Ajax.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Oriol Tort", "Espanha", "Academia de base", 96, 1969, 1999, "A alma de La Masia por quatro décadas.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Jimmy Murphy", "País de Gales", "Formação de jovens", 89, 1969, 1980, "Lapidou os Busby Babes no Manchester United.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Ernesto Duchini", "Argentina", "Formação de jovens", 90, 1969, 1995, "Mestre dos juvenis da Argentina campeã mundial de 1979.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Georges Boulogne", "França", "Planos individuais", 86, 1969, 1982, "Pai dos centros de formação franceses.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Laureano Ruiz", "Espanha", "Evolução técnica", 91, 1972, 2005, "Plantou o jogo de posse na base do Barcelona.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Jorge Griffa", "Argentina", "Formação de jovens", 93, 1972, 2015, "Formou Batistuta no Newell's e Tevez no Boca.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Eric Harrison", "Inglaterra", "Formação de jovens", 95, 1972, 2008, "Treinou a Classe de 92 de Beckham, Giggs e Scholes.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Francisco Filho", "Brasil", "Evolução técnica", 86, 1972, 2010, "Um dos professores da academia de Clairefontaine.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Wiel Coerver", "Holanda", "Técnica individual", 90, 1975, 2008, "Criador do método Coerver de habilidade com a bola.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Cilinho", "Brasil", "Atacantes jovens", 85, 1975, 1995, "Lançou os Menudos do São Paulo nos anos 80.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Dietrich Weise", "Alemanha", "Planos individuais", 87, 1978, 2005, "Desenhou a rede de captação de talentos da Alemanha.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Mirko Jozić", "Croácia", "Meio-campistas", 85, 1981, 2005, "Campeão mundial sub-20 de 1987 com a Iugoslávia.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "José Pékerman", "Argentina", "Formação de jovens", 96, 1982, 2024, "Três vezes campeão mundial sub-20 com a Argentina.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Carlos Queiroz", "Portugal", "Formação de jovens", 88, 1984, 2036, "Bicampeão mundial sub-20 com Portugal.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Ralf Rangnick", "Alemanha", "Pressão coletiva", 94, 1985, 2040, "Arquiteto dos projetos de Hoffenheim e Leipzig.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Horst Wein", "Alemanha", "Inteligência tática", 85, 1985, 2016, "Autor de um método de ensino usado no mundo todo.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Claude Dusseau", "França", "Planos individuais", 85, 1988, 2005, "Dirigiu Clairefontaine na geração de Thierry Henry.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "André Merelle", "França", "Evolução técnica", 84, 1990, 2010, "Formador de Clairefontaine por quase duas décadas.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Mino Favini", "Itália", "Academia de base", 93, 1991, 2015, "Fez da Atalanta a melhor base da Itália.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Hugo Tocalli", "Argentina", "Formação de jovens", 87, 1991, 2015, "Campeão mundial sub-20 de 2007 com a Argentina.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Albert Benaiges", "Espanha", "Evolução técnica", 90, 1991, 2016, "Coordenou La Masia nos anos de Iniesta.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Jean-Marc Guillou", "França", "Talentos africanos", 89, 1993, 2020, "Sua academia na Costa do Marfim formou os irmãos Touré.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Tom Byer", "Estados Unidos", "Técnica individual", 79, 1993, 2036, "Popularizou o treino técnico infantil no Japão.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Jim Cassell", "Inglaterra", "Academia de base", 82, 1997, 2013, "Dirigiu a academia do Manchester City nos anos 2000.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Tom Vernon", "Inglaterra", "Talentos africanos", 80, 1999, 2040, "Fundador da academia Right to Dream, em Gana.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Rogério Micale", "Brasil", "Atacantes jovens", 76, 2004, 2036, "Primeiro ouro olímpico do Brasil, em 2016.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Matthias Sammer", "Alemanha", "Formação mental", 84, 2006, 2030, "Comandou a formação da federação alemã.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Dan Ashworth", "Inglaterra", "Planos individuais", 85, 2007, 2040, "Criou o plano de formação da seleção inglesa.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "Wim Jonk", "Holanda", "Técnica individual", 82, 2008, 2036, "Chefiou a academia do Ajax no plano de Cruyff.");
        add(StaffRole.DEVELOPMENT_DIRECTOR, "João Paulo Sampaio", "Brasil", "Academia de base", 90, 2015, 2040, "Coordenou a base que revelou Endrick e Estêvão.");
        // FITNESS_COACH
        add(StaffRole.FITNESS_COACH, "Admildo Chirol", "Brasil", "Condicionamento", 89, 1969, 1990, "Preparou o Brasil que voou na altitude do México em 1970.");
        add(StaffRole.FITNESS_COACH, "Julio Mazzei", "Brasil", "Resistência", 88, 1969, 1990, "O Professor Mazzei, do Santos de Pelé ao Cosmos.");
        add(StaffRole.FITNESS_COACH, "Les Cocker", "Inglaterra", "Alta intensidade", 86, 1969, 1979, "Auxiliar da Inglaterra de 1966 e do Leeds de Revie.");
        add(StaffRole.FITNESS_COACH, "Harold Shepherdson", "Inglaterra", "Preparação geral", 78, 1969, 1983, "O braço direito de Alf Ramsey na Copa de 1966.");
        add(StaffRole.FITNESS_COACH, "Jorge Kistenmacher", "Argentina", "Resistência", 90, 1969, 1976, "Atleta olímpico que preparou o Estudiantes tricampeão.");
        add(StaffRole.FITNESS_COACH, "Gilberto Tim", "Brasil", "Condicionamento", 87, 1971, 1998, "Preparou o Inter dos anos 70 e o Brasil de 1982.");
        add(StaffRole.FITNESS_COACH, "Ricardo Pizzarotti", "Argentina", "Alta intensidade", 85, 1971, 1992, "Preparador da Argentina campeã de 1978.");
        add(StaffRole.FITNESS_COACH, "Anatoliy Zelentsov", "Ucrânia", "Controle de carga", 93, 1974, 2002, "O cientista que calculava o Dynamo de Lobanovskyi.");
        add(StaffRole.FITNESS_COACH, "Francisco Seirulo", "Espanha", "Periodização", 94, 1978, 2022, "Criou o treino estruturado do Barcelona.");
        add(StaffRole.FITNESS_COACH, "Moraci Sant'Anna", "Brasil", "Condicionamento", 89, 1979, 2010, "Preparador do São Paulo de Telê e do Brasil de 1994.");
        add(StaffRole.FITNESS_COACH, "Roger Spry", "Inglaterra", "Mobilidade", 79, 1981, 2018, "Levou música e artes marciais para o aquecimento.");
        add(StaffRole.FITNESS_COACH, "Fernando Signorini", "Argentina", "Recuperação ativa", 87, 1983, 2012, "O preparador pessoal de Diego Maradona.");
        add(StaffRole.FITNESS_COACH, "Paulo Paixão", "Brasil", "Condicionamento", 91, 1985, 2018, "Preparador do Brasil pentacampeão em 2002.");
        add(StaffRole.FITNESS_COACH, "Vincenzo Pincolini", "Itália", "Resistência", 90, 1985, 2015, "Preparou o Milan de Sacchi e Capello.");
        add(StaffRole.FITNESS_COACH, "Carlinhos Neves", "Brasil", "Recuperação ativa", 82, 1988, 2022, "Preparou o São Paulo e o Atlético Mineiro campeões.");
        add(StaffRole.FITNESS_COACH, "Jens Bangsbo", "Dinamarca", "Alta intensidade", 90, 1990, 2024, "Criador do teste Yo-Yo de resistência.");
        add(StaffRole.FITNESS_COACH, "Giampiero Ventrone", "Itália", "Resistência", 91, 1990, 2022, "O Marine que preparou a Juventus campeã de 1996.");
        add(StaffRole.FITNESS_COACH, "Antonio Pintus", "Itália", "Alta intensidade", 95, 1991, 2040, "Seu pico físico rendeu Champions ao Real Madrid.");
        add(StaffRole.FITNESS_COACH, "Ivan Carminati", "Itália", "Explosão muscular", 84, 1994, 2022, "Preparador das equipes de Roberto Mancini.");
        add(StaffRole.FITNESS_COACH, "Paul Balsom", "Inglaterra", "Controle de carga", 82, 1995, 2032, "Ciência do esporte na Suécia e no Leicester campeão.");
        add(StaffRole.FITNESS_COACH, "Valter Di Salvo", "Itália", "Periodização", 88, 1998, 2032, "Preparou Lazio, Manchester United e Real Madrid.");
        add(StaffRole.FITNESS_COACH, "Raymond Verheijen", "Holanda", "Periodização", 87, 1998, 2036, "Defensor da periodização no futebol.");
        add(StaffRole.FITNESS_COACH, "Mark Verstegen", "Estados Unidos", "Mobilidade", 87, 1999, 2036, "Modernizou a preparação da seleção alemã.");
        add(StaffRole.FITNESS_COACH, "Fábio Mahseredjian", "Brasil", "Controle de carga", 85, 1999, 2040, "Preparador do Corinthians de 2012 e da Seleção.");
        add(StaffRole.FITNESS_COACH, "José Herrera", "Uruguai", "Resistência", 80, 2000, 2022, "Preparador do Uruguai de Óscar Tabárez.");
        add(StaffRole.FITNESS_COACH, "Rui Faria", "Portugal", "Periodização", 91, 2001, 2036, "Levou a periodização tática aos times de Mourinho.");
        add(StaffRole.FITNESS_COACH, "Andreas Kornmayer", "Alemanha", "Alta intensidade", 90, 2001, 2040, "Deu fôlego ao Liverpool de Klopp.");
        add(StaffRole.FITNESS_COACH, "Lorenzo Buenaventura", "Espanha", "Periodização", 92, 2002, 2040, "Preparador de Guardiola em três clubes.");
        add(StaffRole.FITNESS_COACH, "Óscar Ortega", "Uruguai", "Alta intensidade", 92, 2004, 2040, "O Profe que move o Atlético de Simeone.");
        add(StaffRole.FITNESS_COACH, "Tony Strudwick", "Inglaterra", "Condicionamento", 86, 2004, 2036, "Cuidou do físico do Manchester United campeão europeu.");
        add(StaffRole.FITNESS_COACH, "Darcy Norman", "Canadá", "Mobilidade", 78, 2008, 2036, "Integrou a preparação da Alemanha campeã de 2014.");
        // DOCTOR
        add(StaffRole.DOCTOR, "Dr. Hilton Gosling", "Brasil", "Prevenção de recaídas", 89, 1969, 1975, "Médico do Brasil campeão de 1958 e 1962.");
        add(StaffRole.DOCTOR, "Dr. Lídio Toledo", "Brasil", "Medicina esportiva", 86, 1969, 1998, "Médico da Seleção em seis Copas do Mundo.");
        add(StaffRole.DOCTOR, "Mário Américo", "Brasil", "Recuperação ativa", 79, 1969, 1980, "O massagista de sete Copas pela Seleção.");
        add(StaffRole.DOCTOR, "Erich Deuser", "Alemanha", "Fisioterapia", 93, 1969, 1982, "Fisioterapeuta lendário da seleção alemã.");
        add(StaffRole.DOCTOR, "Dr. Neil Phillips", "Inglaterra", "Medicina esportiva", 84, 1969, 1985, "Médico da Inglaterra na Copa de 1970.");
        add(StaffRole.DOCTOR, "Dr. Fino Fini", "Itália", "Medicina esportiva", 90, 1969, 1990, "Médico da seleção italiana por décadas.");
        add(StaffRole.DOCTOR, "Fred Street", "Inglaterra", "Fisioterapia", 83, 1971, 1996, "Fisioterapeuta do Arsenal e da Inglaterra.");
        add(StaffRole.DOCTOR, "Dr. Neylor Lasmar", "Brasil", "Joelho e ligamentos", 86, 1972, 2012, "Médico do Brasil nas Copas de 1982 e 1986.");
        add(StaffRole.DOCTOR, "Dr. Osmar de Oliveira", "Brasil", "Medicina esportiva", 80, 1972, 2014, "Médico e comentarista ligado ao Corinthians.");
        add(StaffRole.DOCTOR, "Dr. Frits Kessel", "Holanda", "Medicina esportiva", 84, 1972, 1994, "Médico da Holanda finalista nos anos 70.");
        add(StaffRole.DOCTOR, "Ángel Mur", "Espanha", "Recuperação ativa", 87, 1973, 2006, "Mais de três décadas cuidando do Barcelona.");
        add(StaffRole.DOCTOR, "Dr. Heinrich Hess", "Alemanha", "Joelho e ligamentos", 88, 1974, 1995, "Médico da Alemanha campeã mundial.");
        add(StaffRole.DOCTOR, "Dr. Pedro Guillén", "Espanha", "Traumatologia", 90, 1975, 2022, "Pioneiro da artroscopia sem cabo.");
        add(StaffRole.DOCTOR, "Dr. Gérard Saillant", "França", "Joelho e ligamentos", 94, 1975, 2015, "Operou o joelho de Ronaldo antes de 2002.");
        add(StaffRole.DOCTOR, "Dr. Richard Steadman", "Estados Unidos", "Joelho e ligamentos", 96, 1975, 2014, "O cirurgião de joelhos mais procurado do mundo.");
        add(StaffRole.DOCTOR, "Dr. Raúl Madero", "Argentina", "Medicina esportiva", 87, 1975, 1995, "Zagueiro do Estudiantes e médico campeão em 1986.");
        add(StaffRole.DOCTOR, "Dr. Müller-Wohlfahrt", "Alemanha", "Lesões musculares", 98, 1977, 2020, "O médico que o mundo inteiro procurava em Munique.");
        add(StaffRole.DOCTOR, "Dr. Leonardo Vecchiet", "Itália", "Prevenção", 90, 1978, 2006, "Médico da Itália campeã de 1982.");
        add(StaffRole.DOCTOR, "Dr. Marco Aurélio Cunha", "Brasil", "Medicina esportiva", 78, 1978, 2010, "Médico e dirigente do São Paulo multicampeão.");
        add(StaffRole.DOCTOR, "Dr. Joaquim Grava", "Brasil", "Joelho e ligamentos", 89, 1979, 2026, "Dá nome ao centro de treinamento do Corinthians.");
        add(StaffRole.DOCTOR, "Dr. Jean-Marcel Ferret", "França", "Medicina esportiva", 87, 1980, 2008, "Médico da França campeã de 1998.");
        add(StaffRole.DOCTOR, "Dr. José Luiz Runco", "Brasil", "Lesões musculares", 88, 1981, 2018, "Médico do Flamengo e do Brasil pentacampeão.");
        add(StaffRole.DOCTOR, "Dr. Ramon Cugat", "Espanha", "Joelho e ligamentos", 95, 1985, 2036, "Operou Xavi, Puyol e boa parte do Barcelona.");
        add(StaffRole.DOCTOR, "Dr. Pier Paolo Mariani", "Itália", "Joelho e ligamentos", 94, 1985, 2036, "Recuperou Totti a tempo da Copa de 2006.");
        add(StaffRole.DOCTOR, "Gary Lewin", "Inglaterra", "Fisioterapia", 84, 1986, 2022, "Fisioterapeuta do Arsenal invicto e da Inglaterra.");
        add(StaffRole.DOCTOR, "Dr. Rodolfo Tavana", "Itália", "Reabilitação", 84, 1986, 2024, "Médico do Milan dos anos dourados.");
        add(StaffRole.DOCTOR, "Nilton Petrone", "Brasil", "Reabilitação", 91, 1988, 2022, "O Filé, fisioterapeuta da volta de Ronaldo.");
        add(StaffRole.DOCTOR, "Klaus Eder", "Alemanha", "Fisioterapia", 91, 1988, 2018, "Três décadas na maca da seleção alemã.");
        add(StaffRole.DOCTOR, "Dr. José Carlos Noronha", "Portugal", "Joelho e ligamentos", 84, 1988, 2036, "Cirurgião ligado ao Porto e à seleção portuguesa.");
        add(StaffRole.DOCTOR, "Luiz Rosan", "Brasil", "Fisioterapia", 87, 1993, 2024, "Criador do centro de reabilitação do São Paulo.");
        add(StaffRole.DOCTOR, "Dr. Enrico Castellacci", "Itália", "Medicina esportiva", 86, 1996, 2018, "Médico da Itália campeã de 2006.");
        add(StaffRole.DOCTOR, "Dr. Donato Villani", "Argentina", "Medicina esportiva", 81, 1998, 2022, "Médico da seleção argentina por mais de uma década.");
        add(StaffRole.DOCTOR, "Dr. Ricard Pruna", "Espanha", "Lesões musculares", 89, 1998, 2036, "Médico do Barcelona de Guardiola.");
        add(StaffRole.DOCTOR, "Dr. Rodrigo Lasmar", "Brasil", "Traumatologia", 89, 1999, 2040, "Operou Neymar e cuida da Seleção.");
        add(StaffRole.DOCTOR, "Dr. Mike Stone", "Inglaterra", "Medicina geral", 74, 1999, 2012, "Médico do Manchester United nos anos 2000.");
        add(StaffRole.DOCTOR, "Dr. Zoran Bahtijarević", "Croácia", "Traumatologia", 78, 2000, 2036, "Médico da Croácia vice mundial em 2018.");
        add(StaffRole.DOCTOR, "Dr. Tim Meyer", "Alemanha", "Prevenção", 87, 2001, 2036, "Médico da Alemanha campeã de 2014.");
        add(StaffRole.DOCTOR, "Jean-Pierre Meersseman", "Bélgica", "Prevenção de lesões", 88, 2002, 2014, "Idealizador do Milan Lab.");
        add(StaffRole.DOCTOR, "Dr. Edwin Goedhart", "Holanda", "Medicina esportiva", 81, 2004, 2036, "Médico da seleção holandesa.");
        add(StaffRole.DOCTOR, "Dra. Eva Carneiro", "Gibraltar", "Medicina esportiva", 83, 2009, 2036, "Quebrou barreiras no banco do Chelsea.");
    }

    private HistoricalStaff() { }

    /** Quem trabalha na função naquele ano. */
    static List<Figure> active(StaffRole role, int year) {
        List<Figure> result = new ArrayList<>();
        for (Figure figure : BY_ROLE.getOrDefault(role, Collections.<Figure>emptyList())) if (figure.isActive(year)) result.add(figure);
        return result;
    }

    /** Nulo quando o profissional não é uma figura histórica. */
    public static Figure find(String name) { return name == null ? null : BY_NAME.get(name); }

    public static int size() { return BY_NAME.size(); }

    private static void add(StaffRole role, String name, String nationality, String specialty, int peak, int from, int to, String story) {
        Figure figure = new Figure(role, name, nationality, specialty, peak, from, to, story);
        if (BY_NAME.put(name, figure) != null) throw new IllegalStateException("Figura repetida: " + name);
        BY_ROLE.computeIfAbsent(role, key -> new ArrayList<>()).add(figure);
    }

    public static final class Figure {
        public final StaffRole role;
        public final String name, nationality, specialty, story;
        public final int peak, from, to;

        private Figure(StaffRole role, String name, String nationality, String specialty, int peak, int from, int to, String story) {
            this.role = role;
            this.name = name;
            this.nationality = nationality;
            this.specialty = specialty;
            this.peak = peak;
            this.from = from;
            this.to = to;
            this.story = story;
        }

        public boolean isActive(int year) { return year >= from && year <= to; }

        public boolean isRetired(int year) { return year > to; }

        /** Quem já estava na carreira em 1969 começa pronto; os demais amadurecem depois da estreia. */
        public int qualityIn(int year) {
            if (from <= 1969) return peak;
            int missing = Math.max(0, YEARS_TO_PEAK - Math.max(0, year - from));
            return Math.max(50, peak - missing * DEBUT_PENALTY / YEARS_TO_PEAK);
        }
    }
}
