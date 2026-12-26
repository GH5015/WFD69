# AGENT.md — WFD69 / WorldFD69

## Objetivo do projeto

WFD69 é um jogo de gerenciamento de futebol ambientado em uma liga mundial alternativa iniciada em 1969. O projeto é uma aplicação desktop em **Java + LibGDX**, com simulação de partidas, calendário, playoffs, elenco, táticas, finanças, contratos, trocas, draft e scouting.

A prioridade é preservar uma carreira consistente: mudanças na interface devem refletir o mesmo estado persistente da liga, dos clubes e dos jogadores.

## Estrutura

- `core/`: regras de negócio, modelos, simulação e telas compartilhadas.
  - `model/`: estado da carreira e entidades como `League`, `Club`, `Player`, `Match`, contratos e draft.
  - `engine/`: cálculos da partida e mecânicas, como `MatchEngine`, ataque, defesa, posse, tática e desenvolvimento.
  - `simulation/`: simulação de temporada e playoffs.
  - `database/`: dados iniciais da liga e classe de draft. `GameDatabase` monta clubes e elencos.
  - `screens/`: telas e diálogos LibGDX/Scene2D.
  - `utils/`: componentes reutilizáveis, estilos e responsividade.
- `lwjgl3/`: launcher desktop LWJGL3.
- `assets/`: fontes, ícones, logos, sons (`audio/`) e demais recursos carregados em runtime.
- `tools/`: scripts auxiliares de geração de recursos.

O ponto de entrada da aplicação é `io.github.some_example_name.lwjgl3.Lwjgl3Launcher`; `Main` cria e mantém os objetos compartilhados da carreira.

## Estado compartilhado: regra principal

`Main` é a composição da partida/carreira. Ele inicializa e mantém, entre outros:

- `database`, `league` e `playerClub`;
- alertas pós-partida do elenco, mantidos em `Main` até serem exibidos na `ClubManagementScreen`;
- `matchEngine`, `seasonSimulator`, `playoffSimulator`, `developmentEngine` e `freeAgencyService`;
- `draftScoutManager` e `draftClass`.

Não recrie `League`, `GameDatabase`, `DraftScoutManager` ou a classe do draft ao abrir uma tela. Telas e diálogos recebem `Main` e devem usar as instâncias já existentes. Isso evita reinicializar elenco, calendário, contratos, progresso de scouting ou UUIDs dos prospectos.

Ao adicionar estado de longa duração, inicialize-o uma vez em `Main.create()` e o reutilize nas telas. Para dados específicos de uma entidade, prefira o modelo adequado (`League`, `Club`, `Player` etc.).

## Convenções de implementação

`Main.initializeNewCareer()` é reservado à inicialização e à confirmação de nova carreira; nunca o chame para navegar. `hasActiveCareer()` distingue uma sessão iniciada da prévia de seleção. Há seis slots de carreira; `Main.currentSaveSlot` associa a sessão carregada ao autosave. Cada slot usa arquivo temporário e backup anterior; testes devem definir `wfl.saveDirectory` para não tocar nas carreiras reais.

- Use Java 8 como alvo: não introduza APIs ou sintaxe posteriores ao Java 8.
- Mantenha regras e cálculos fora das telas sempre que possível:
  - modelos guardam estado e invariantes;
  - engines/services calculam simulação e operações;
  - telas renderizam, coletam a ação do usuário e chamam essas APIs.
- Evite duplicar fórmulas de overall, salário, valor de troca, fadiga, tática ou classificação em uma tela. Reutilize/crie um serviço ou método no domínio.
- Preserve o encapsulamento: use getters/setters e métodos de domínio em vez de alterar campos diretamente.
- Valide entradas e estados nulos nas fronteiras (cliques, listas, seleção de jogador, próxima partida), sem mascarar erros de inicialização.
- Ao alterar uma mecânica, considere as consequências em temporada regular, playoffs, calendário, finanças, contratos, draft e offseason.
- Dados históricos e iniciais devem ser adicionados em `GameDatabase`/classes de draft, usando os construtores e posições existentes.
- Não altere nomes, caminhos ou extensões de assets sem atualizar todos os carregamentos correspondentes.

## UI LibGDX / Scene2D

- As telas vivem em `screens/` e normalmente recebem `Main game` e o `Club` selecionado.
- Use `ResponsiveViewport`, `ScreenUI`, `StyleFactory` e componentes de `utils/` para manter proporções e identidade visual.
- Preserve o padrão visual verde escuro, dourado e creme e reutilize estilos/ícones existentes antes de criar novos.
- Cores vêm dos tokens de `StyleFactory` e tamanhos de letra da escala `ScreenUI.TEXT_*` (de `TEXT_CAPTION` a `TEXT_TITLE`); não escreva hexadecimais nem escalas soltas nas telas.
- Toda tela usa `game.background`, `ScreenUI.createPage` e `ScreenUI.createHeader` na altura `HEADER_HEIGHT`. Há uma ação principal dourada (`createPrimaryButton`); as demais usam `createSecondaryButton`.
- Abas e filtros marcam a seleção com `ScreenUI.setSelected`/`setChecked`, sem recolorir o rótulo. O clique não alterna mais `checked`, e o evento de mudança dos botões não pode ser cancelado, pois `Dialog` depende dele para responder.
- Diálogos estendem `GameDialog`. Tabelas em lista chamam `ScreenUI.alignColumns` depois de montadas para alinhar cabeçalho e linhas.
- Fontes: Barlow no corpo e nos valores, `font-heading` (Barlow Condensed) em títulos de painel e números de destaque, `font-title` em títulos de tela e placares. Os algarismos têm largura igual (`Main.alignDigits`).
- Molduras só separam blocos: linhas de tabela usam `createRow` (sem borda), colunas ordenáveis usam `ScreenUI.createColumnButton`, e contorno dourado indica seleção ou destaque.
- Símbolos fora da Barlow são desenhados por `SymbolGlyphs`; adicione o caractere lá e nos caracteres de fonte do `Main` antes de usá-lo.
- `LayoutAudit` (usado por `ReleaseUiSmoke`) lista textos fora do painel, sobrepostos ou pequenos demais; confira o relatório após mudar uma tela.
- Use `Stage`, `Table` e listeners Scene2D de forma consistente; descarte recursos de tela (`Stage`, texturas próprias etc.) quando aplicável.
- Ao criar uma nova tela de carreira, inclua integração coerente com `NavigationDrawer` e `CareerOverlay` quando fizer sentido.
- `MatchScreen` conduz relógio, pausas e momentos da partida; cada parte visível é uma classe `Match*` (placar, estatísticas, narração, barra de controles, auxiliar, banner de gol, diálogos). `TradeScreen` guarda a proposta e o fluxo; as partes são `Trade*` e a troca é executada por `TradeExecutionService`. Acrescente novas partes como classes, não dentro das telas.
- Movimento passa por `utils/Motion`: `reveal`, `stamp`, `countUp`, `pulse` e `cascade` (linhas e indicadores entram em sequência só quando a tela abre). Animação nunca muda layout, bloqueia clique ou decide resultado, e precisa respeitar `Motion.isEnabled()` (Configurações > Animações).
- Acontecimentos da carreira (contratação, troca, renovação, draft) são anunciados por `screens/Moments`, que monta um `MomentDialog` depois que a operação foi concluída. Contratações aceitas chegam por `game.collectFreeAgencyDecisions()`.
- A manchete da rodada e o que está em jogo na próxima vêm de `model/RoundStory`, que só lê resultados e não é salvo.
- Conquistas ficam em `model/CareerBook` (dentro de `ManagerCareer`, salvo com a carreira). Ele só lê fatos já registrados pela liga e pode ser sincronizado à vontade por `game.syncCareerBook()`, desde que também antes de `startNewSeason()`. Nomes de `Goal` e `Metric` vão para o save: acrescente, não renomeie. Avisos aparecem por `CareerToast`, sem capturar entrada e nunca durante a partida.
- Rivalidades ficam em `model/RivalryBook` (`league.getRivalries()`): `ClubProfile` guarda só o peso histórico fixo; nível, rótulo e retrospecto atuais vêm do livro. `League.advanceMatch()` é o único ponto que registra partidas, e `startNewSeason()` esfria. Público, jornal, resumo da rodada, pré-jogo e conquistas leem dali.
- Recordes são calculados em `model/RecordBook` a partir do arquivo de `LeagueHistory` mais a temporada em andamento; telas não refazem essa soma.
- As notícias semanais mudam de meio com o ano da edição: `model/NewsEra` define os anos (jornal, TV em 1977, teletexto em 1986, portal em 1995 e celular em 2008). `NewsEdition` reúne o conteúdo, igual em todas as eras; cada `NewsDevice` só o apresenta. Molduras vêm de `tools/noticias`, e a área da tela no código precisa coincidir com a da arte.
- Som passa por `game.getAudio()` (`GameAudio`), que fica mudo sem dispositivo ou arquivo. `MatchSoundscape` decide o que se ouve na partida; a música toca só no menu e na escolha de clube, controlada em `Main.setScreen`. Os arquivos vêm de `tools/gerar_audio.py`. Ao mexer nisso ou no roteiro de pênaltis, execute `matchBroadcastRegression`.
- Atalhos usam `KeyboardShortcuts.bind(stage, tecla, botão)`, que só aciona um botão alcançável pelo mouse; em diálogos, use `Dialog.key`. Registre a tecla em `GameHelpDialog` e execute `keyboardShortcutRegression`.
- O atleta 3D fica em `world/`: `AthletePose` é a pose (rotações e cinemática inversa), `AthleteMotion` escolhe e mistura os movimentos de cada figura e `AthleteRig` entrega os ossos à placa de vídeo. `MotionClips` lê `assets/jogadores/movimentos.bin`, gerado por `tools/movimentos/gerar_movimentos.py`; sem o arquivo valem as poses escritas à mão. Quem sabe que um chute vem avisa com `Figure.expectStrike`. Ao mexer, execute `sceneRegression` e `MatchCinemaRegression`.
- Estádio e CT nunca ficam no vazio: `world/SceneSurroundings` monta o entorno (`city` e `country` nas maquetes, `skyline` atrás da arquibancada no dia de jogo) com o estilo do lugar do clube (`Style`, `Place.of`). Tudo sai da semente do clube, então o mesmo clube tem sempre a mesma vizinhança. Construção nova na cena vai para `StadiumScene`, `CampusScene` ou `SceneSurroundings`, e a aparência dela para um material em `SceneMesh`/`SceneShaders`.
- As fotos de superfícies, árvores e céus (`assets/materiais`, CC0) vêm de `tools/materiais/importar_materiais.py` e `recortar_arvores.js`; não edite os JPEG à mão. `world/PhotoLibrary` lê tudo em segundo plano, uma unidade de textura por foto (7 a 15), e o shader multiplica a cor da cena pela foto: cinza 128 é "igual", então a cor do clube continua mandando. Sem o arquivo, a cena volta ao desenho por código, com as copas modeladas: teste também sem a pasta. Cada árvore é um quadro virado para a câmera (`SceneMesh.sprout`), com 16 vistas na folha; a lista `arvores.txt` diz a espécie e o tamanho. O céu sai do clube e do público (`SceneCanvas.skySeed`), e o encoberto suaviza o sol (`u_veil`). Novo recurso: só CC0 ou equivalente, com o nome em `assets/CREDITOS.txt`.
- A forma do estádio vem de `StadiumScene.Architecture` (13 tipos) e a do CT de `CampusScene.Look` (8 estilos), escolhidos pela cidade do clube e nunca pela temporada; a época só muda acabamento e cobertura. As ordens de crescimento reorganizam os mesmos blocos, para a conta de lugares não mudar. Tipo ou estilo novo entra também em `SceneRegressionTest.architecture`.
- Goleiro em cena precisa de `Figure.guards` (lado do gol que defende): é o que o mantém de frente para o campo. Atitudes só do campo tático (carrinho, lateral, comemorações) passam por `MiniTacticalField.pose` e `cheer`.
- `PitchCast` guarda quem está em campo e em volta dele (`extras`: bandeirinhas, técnicos, reservas) sem depender de placa de vídeo; `PitchView` só desenha. As atitudes de quem está longe da bola saem de `AthleteMotion.call`; mantenha-as raras, porque muitos gestos ao mesmo tempo parecem coreografia.
- O campo tático (`MiniTacticalField`) mostra os mesmos atletas da cena 3D vistos de cima: `PitchMen` traduz as posições para um `PitchCast`, `PitchMiniature` desenha esse elenco em uma textura transparente e `PitchArt` pinta gramado, torcida e placas. As fichas numeradas (`drawPlayers`) continuam existindo e assumem com Animações desligadas, quando a máquina não acompanha ou quando o usuário escolhe Configurações > Vídeo > Campo tático. Nada disso decide lance: quem conduz a jogada é `PitchPlay`, e durante uma sequência do motor `moveTeam` respeita os lugares combinados.
- Os modelos de olhos, nariz, boca, mandíbula etc. são linhas de `world/AthleteFace`, na mesma ordem dos nomes em `PlayerAppearance.Trait`. A ficha é salva por posição: acrescente traços e opções no fim, não reordene.
- Não carregue/crie `Texture` repetidamente a cada frame. Cacheie recursos estáticos e descarte-os no ciclo de vida adequado.

## Simulação e calendário

- `League` é a fonte de verdade para temporada, rodada, agenda, estágio e chave de playoffs.
- `SeasonSimulator` cria/processa calendário; `PlayoffSimulator` e `League` coordenam a fase eliminatória.
- `MatchEngine` prepara escalações e simula a partida. Mudanças nele precisam respeitar jogadores lesionados/suspensos, fadiga, moral, táticas, estatísticas e finanças.
- Mando, treinador e exposição tática entram nos duelos por `MatchEngine.contextDuelEdge`; a posse é proporcional à força dos meios-campos em `PossessionEngine`. Todo ajuste tático precisa ter custo e benefício: após mexer nessas fórmulas, execute `matchBalanceRegression`.
- Todo escanteio passa por `MatchEngine.takeCorner`, que decide se vira cabeçada e guarda o desfecho em `SetPiece.getFinish()`; um escanteio nascido de defesa pode, assim, virar `GOL` com jogada e bola parada no mesmo evento. No mata-mata, `KNOCKOUT_CAUTION` segura os dois ataques: sem ela, os oito melhores times passam de 3,5 gols por jogo.
- Prêmios entram no caixa no dia do jogo (`ClubFinance.addPrizeMoney`) e nunca de novo no fechamento mensal. `SolidarityFundService` recolhe, no fim da temporada, 25% do caixa acima de WFL$ 60M. `DevelopmentEngine` freia o crescimento acima de 77 de overall conforme a resistência individual (derivada do id) e inicia o declínio aos 30 (goleiros aos 33). `AiStaffService` renova ou contrata a comissão técnica da IA no início da temporada, conforme o caixa. Ao mexer nisso, execute `leagueEconomyRegression` e simule várias temporadas.
- Durante a partida, cada banco é um `AiMatchManager`, consultado no início do minuto (`beforeMinute`) tanto em `MatchEngine.simulate` quanto em `MatchScreen`. Ele repõe lesionados e, só em clubes da IA, faz trocas e muda o plano; `Match` restaura o plano anterior no fim. Nunca aplique decisões táticas dele ao clube do usuário.
- `AiTacticalIdentityService` evolui a identidade da IA na virada do ano (treinador, elenco relativo à média da liga e resultados). Alvos absolutos fazem todos os clubes convergirem: ao mexer, confira a dispersão após dez temporadas.
- Cinco amarelos na temporada regular suspendem por um jogo, aplicados em `finalizeMatch`, nunca durante a partida. Ao mexer em cartões, faltas ou banco, execute `matchManagementRegression` e `matchBalanceRegression`.
- Toda decisão do usuário que altera elenco, contratos, picks, staff ou estádio fora da partida chama `game.requestAutosave()`; a gravação ocorre no fim do quadro e nunca com partida em andamento. Saídas do jogo passam por `Main.requestExit()`. Execute `autosaveRegression` e, com interface gráfica, `exitConfirmationRegression`.
- Não marque uma partida como concluída, avance o índice/calendário ou atualize estatísticas duas vezes.
- Quando a última partida de uma rodada regular terminar, a `League` registra o resumo como pendente. `CareerOverlay` o apresenta apenas no próximo clique em **Avançar dia**, por meio de `RoundSummaryDialog`; não mostre o painel novamente ao trocar de tela.
- Lesões são medidas em dias restantes: CareerOverlay reduz um dia por avanço de data e médicos podem conceder recuperação adicional. O fim de uma partida não reduz a lesão. MatchEngine sorteia diagnósticos ponderados, de contusões de 1–4 dias a fraturas de 60–120 dias; fadiga torna os casos graves um pouco mais prováveis.
- No início da Off Season, FreeAgencyService remove dos clubes os atletas cujo contrato terminou na temporada corrente, limpa escalação/tática e os adiciona uma única vez à lista de agentes livres.
- League processa aposentadorias após o envelhecimento na transição para a Off Season: atletas com 33+ anos usam chance crescente por idade e, se aposentados, ficam em RetirementRecord. SeasonSummaryScreen encaminha para RetirementSummaryScreen antes do dashboard da Off Season.
- Antes de League.startNewSeason(), FreeAgencyService aplica a barreira obrigatória de elenco de 23–26 atletas para todos os clubes. A Off Season mantém trocas disponíveis e a Free Agency cobre automaticamente qualquer déficit; excedentes são liberados ao mercado.
- Preserve a separação entre ações do usuário e automação da IA: clubes não controlados pelo usuário podem escolher escalação automaticamente; o clube do usuário deve preservar suas escolhas válidas.

## Build, execução e validação

Use o Gradle Wrapper do projeto.

No Windows:

```bat
gradlew.bat :core:classes :core:testClasses :lwjgl3:classes :lwjgl3:testClasses
gradlew.bat lwjgl3:run
```

No macOS/Linux:

```bash
./gradlew :core:classes :core:testClasses :lwjgl3:classes :lwjgl3:testClasses
./gradlew lwjgl3:run
```

Antes de concluir uma alteração:

1. Compile os módulos afetados; para mudanças gerais, compile ambos os módulos.
2. Execute `./gradlew test`: a tarefa padrão chama todas as regressões JavaExec de `core` e propaga falhas. O resumo da última execução aprovada fica em `core/build/reports/regressions/summary.txt`.
   Para interface desktop, execute `./gradlew :lwjgl3:desktopCheck` (requer sessão gráfica/OpenGL). `releaseUiSmoke` aceita `-PuiWidth=1024 -PuiHeight=768`; as capturas ficam em `build/reports/release-ui`.
3. Abra o jogo e percorra o fluxo alterado, confirmando a tela, a navegação e a evolução do estado.
4. Para alterações de simulação, teste ao menos uma partida e o avanço de data/rodada; para offseason, teste a transição de fase.

Os avisos de compatibilidade de source/target Java 8 podem aparecer com JDKs recentes; trate erros de compilação reais como bloqueadores.

## Escopo de mudanças

- Faça mudanças pequenas e focadas; não refatore áreas não relacionadas em uma correção funcional.
- Não substitua a base de dados de elencos, nem reequilibre toda a economia, sem uma solicitação explícita.
- Ao modificar fórmulas, documente a intenção e preserve compatibilidade com carreiras já inicializadas quando possível.
- Atualize este arquivo se mudarem a arquitetura, os comandos de execução ou as regras centrais de estado.
