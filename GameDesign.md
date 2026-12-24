# 🌍 WORLD FOOTBALL LEAGUE (WFL)

## Game Design Document (GDD)

Versão: 1.1 — alinhada ao jogo implementado
Início do projeto: 2026

> Este documento descreve a visão e as regras do jogo. O regulamento exibido ao jogador
> fica em `LeagueRulesDialog`; as convenções de código, em [AGENT.md](AGENT.md); o
> calendário de novas franquias, em [docs/WFL_EXPANSION.md](docs/WFL_EXPANSION.md).

---

## Visão geral

| Item | Definição |
| --- | --- |
| Nome | World Football League (WFL) |
| Gênero | Football Club Management Simulator |
| Plataforma | Desktop (Windows, macOS e Linux) |
| Linguagem | Java, com código compatível com Java 8 |
| Motor e interface | LibGDX 1.14 sobre LWJGL3, com telas em Scene2D |
| Persistência | Arquivos locais: seis slots de carreira gravados por serialização Java, com cópia de segurança |
| Som | Efeitos e música locais em `assets/audio`, tocados por `GameAudio` |
| Compilação | Gradle, módulos `core` e `lwjgl3` |

O jogo não usa banco de dados nem servidor: os clubes, elencos e classes de Draft iniciais
vêm do pacote `database`, e tudo o que muda na carreira fica no arquivo do slot.

### Inspirações

- Brasfoot
- Football Manager
- NBA 2K (Franchise Mode)
- Out of the Park Baseball
- Motorsport Manager

### Objetivo

Criar um simulador profundo de gerenciamento de clubes de futebol, ambientado em uma liga
mundial fictícia criada em 1969, misturando elementos do futebol europeu com sistemas
utilizados nas ligas americanas, principalmente a NBA.

O jogador assume uma franquia e é responsável por:

- montar o elenco;
- contratar jogadores;
- realizar trocas;
- administrar finanças;
- participar do Draft;
- desenvolver atletas;
- definir táticas;
- conquistar campeonatos.

---

## Filosofia do jogo

O objetivo NÃO é copiar o Football Manager. A WFL deve possuir identidade própria.

Os pilares do jogo são:

- Draft
- Salary Cap
- Trocas
- Desenvolvimento de jogadores
- Simulação rápida
- Fácil de aprender
- Difícil de dominar

---

## História da liga

Ano inicial: 1969.

Após décadas de discussões entre FIFA e grandes federações, nasce uma liga mundial
independente, que pretende reunir os melhores jogadores do mundo.

Características:

- modelo de franquias, sem acesso nem rebaixamento;
- 20 clubes fundadores e expansões até 30 clubes em 1990;
- Draft anual;
- Salary Cap;
- Free Agency;
- jogadores só mudam de clube por troca, Draft ou Free Agency.

---

## Estrutura da liga

### Conferência Ocidental — 15 clubes fundadores

- 🇧🇷 Santos Atlântico
- 🇧🇷 Rio Imperial
- 🇦🇷 Buenos Aires Plata
- 🇺🇾 Montevideo Oriental
- 🇮🇹 Milano Calcio
- 🇩🇪 Bavaria München
- 🇳🇱 Amsterdã Total
- 🏴 Manchester Albion
- 🏴 London Royals
- 🇪🇸 Madrid Castilla
- 🇪🇸 Barcelona Mediterráneo
- 🇵🇹 Lisboa Atlântica
- 🇫🇷 Paris Lumière
- 🇭🇺 Budapest Danube
- 🇬🇧 Belfast Northern Stars

### Conferência Oriental — 5 clubes fundadores

- 🇯🇵 Tokyo Rising Sun
- 🇰🇷 Seoul Tigers
- 🇮🇷 Tehran Lions
- 🇮🇶 Baghdad Mesopotamia
- 🇮🇱 Tel Aviv Stars

### Expansões

Novas franquias estreiam em 1974, 1978, 1982, 1986 e 1990, duas por vez.

---

## Elencos

Cada clube possui de 23 a 26 jogadores, entre goleiros, laterais, zagueiros, volantes,
meias, pontas e atacantes. Uma partida usa 11 titulares e até 7 reservas, com no máximo
5 substituições.

## Overall e atributos

O overall é calculado automaticamente a partir dos atributos técnicos (ataque, passe,
defesa, físico, drible e goleiro), com pesos por posição. Potencial, moral e fadiga completam o
quadro do atleta.

## Potencial e desenvolvimento

Potencial vai até 99. A cada temporada o jogo calcula evolução e declínio conforme:

- idade (o declínio começa aos 30 anos, e aos 33 para goleiros);
- minutos jogados;
- focos de treino;
- comissão técnica e centro de treinamento;
- potencial;
- moral.

O crescimento desacelera acima de 77 de overall, para que craques continuem raros.

Nas classes históricas do Draft, o potencial é o auge real do jogador, em escala parecida com a do
FIFA: 90+ só para quem foi elite mundial, 80 a 84 para titulares de grandes ligas e abaixo de 75
para carreiras modestas. Não há cota por posição na lista, então algumas gerações são mais fortes do
que outras. O overall de entrada representa o nível com a idade do Draft; quem estourou tarde chega
mais cru. De 1970 a 2026 todas as vagas são de jogadores reais; prospectos fictícios só aparecem nas
classes futuras ou se a liga crescer além do previsto.

## Identidade dos clubes

Cada franquia possui cores, uniformes, estádio, torcida, história, filosofia e academia.
Nos clubes da IA, a identidade tática muda na virada do ano conforme o treinador, o elenco
e os resultados.

---

## Salary Cap

Todos os salários do elenco contam para o teto anual.

| Linha | Valor | Efeito |
| --- | --- | --- |
| Salary Cap | WFL$ 14,5M | Pode ser ultrapassado |
| Luxury Tax | WFL$ 16,0M | 250% sobre o excedente, cobrados mensalmente |
| Hard Cap | WFL$ 17,5M | Nenhuma operação pode ultrapassar |

## Receitas

- Bilheteria
- Patrocínio
- Premiações
- Venda de camisas
- Direitos da liga (revenue sharing)

## Despesas

- Salários
- Equipe técnica
- Estádio
- Academia
- Infraestrutura
- Luxury Tax

No fim da temporada, o Fundo de Solidariedade recolhe 25% do caixa acima de WFL$ 60M e
ajuda os clubes mais pobres.

---

## Mercado

Existem apenas trocas, Draft e Free Agency. Não existe compra direta entre clubes, e
dinheiro não entra em trocas.

### Draft

- Realizado todos os anos, em duas rodadas, com uma escolha por clube em cada uma.
- As quatro primeiras escolhas saem da Draft Lottery entre os times fora dos playoffs.
- Escolhas futuras podem ser trocadas.
- Contratos de rookie são automáticos: 4 anos na 1ª rodada e 3 anos na 2ª.

### Free Agency

Jogadores sem contrato podem negociar com qualquer clube. As propostas são avaliadas
diariamente.

---

## Calendário

| Período | Etapa |
| --- | --- |
| Janeiro a setembro | Temporada regular, em turno e returno |
| 15 de setembro | Fim do prazo de trocas |
| Outubro | Playoffs e final |
| 1 a 5 de novembro | Staff e renovações exclusivas |
| 6 a 30 de novembro | Scouting |
| 1 de dezembro | Draft Lottery |
| 2 a 19 de dezembro | Workouts |
| 20 de dezembro | Draft |
| 21 de dezembro | Sorteio da cidade da final |
| 22 a 25 de dezembro | Free Agency |
| 26 a 31 de dezembro | Trocas |

## Playoffs

| Clubes na liga | Vagas | Formato |
| --- | --- | --- |
| 20 a 22 | 8 | 6 do Ocidente e 2 do Oriente |
| 24 a 26 | 10 | 5 por conferência; 4º x 5º no Play-In |
| 28 a 30 | 12 | 6 por conferência; 3º x 6º e 4º x 5º no Play-In |

Play-In e final são jogos únicos. Quartas e semifinais são em melhor de 3. Empates são
decididos nos pênaltis.

---

## Táticas

O jogador escolhe a formação e ajusta:

- mentalidade, da defensiva à ofensiva;
- ritmo;
- pressão;
- largura;
- estilo de passe, do curto ao longo.

Toda instrução tem custo e benefício. Durante a partida, os bancos da IA também fazem
substituições e mudam o plano.

## Simulação

O motor considera overall, tática, treinador, moral, fadiga, mando de campo, lesões e
cartões. Cinco amarelos na temporada regular ou uma expulsão suspendem por um jogo.

---

## Interface e som

Telas principais: elenco, táticas, calendário, tabela, finanças, contratos, trocas,
agentes livres, scouting, Draft, desenvolvimento, staff, caixa de entrada e história da
liga.

A partida tem torcida que acompanha o jogo, apito e comemoração de gol. O menu tem música.
Os volumes ficam em Ajustes, e os atalhos de teclado, na Ajuda.

---

## IA

Cada clube possui personalidade, que orienta contratações, trocas e estilo de jogo.
A estratégia (disputar o título, comprar, vender ou reconstruir) muda com o desempenho.

---

## Objetivo do jogador

- Criar uma dinastia.
- Conquistar títulos.
- Desenvolver craques.
- Dominar financeiramente a liga.
- Construir uma academia histórica.
- Ser lembrado como a maior franquia da história da WFL.

---

## Futuro

- Rede mundial de base
- Museu do clube
- Seleções nacionais
- Competições internacionais
- Árbitros
- Clima dinâmico
- Personalidades de jogadores
- Relacionamento treinador/jogador
- Modo online
- Editor de ligas
- Steam Workshop
- Mods

---

## Frase que resume o projeto

> "A história do futebol não será reescrita. Ela será reinventada."
