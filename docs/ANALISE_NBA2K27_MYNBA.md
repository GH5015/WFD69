# NBA 2K27 (MyNBA e Eras) comparado à WFL

Análise de 25 de dezembro de 2026, sobre a versão 1.9.0 da WFL. Os defeitos 1 e 4 da lista abaixo foram corrigidos depois da análise.

## Como a análise foi feita

- **O 2K27 não foi aberto nem descompilado.** Não havia cópia do jogo no ambiente. As mecânicas vêm de material da 2K e da imprensa, lido por resultados de busca, porque a rede do ambiente bloqueia as páginas originais. Nomes e números merecem conferência no jogo.
- **A WFL foi lida no código**, com arquivo indicado em cada ponto. Os defeitos marcados como *reproduzido* foram executados.
- **Sem fonte pública:** fórmulas internas, tamanho dos bônus e valor de cada ganho ou perda de confiança. Os números propostos para a WFL são sugestões de partida, não valores do 2K27.

## Resumo

A WFL já tem o esqueleto da off season do 2K27, e a janela de propostas é o equivalente direto do período de moratória. Faltam três coisas:

1. **A palavra do treinador não vale nada fora do jogador que a ouviu.** No 2K27 ela é uma nota do GM que afeta todas as negociações.
2. **Negociar é só salário e anos.** No 2K27, propostas parecidas são decididas por exigências.
3. **Os jogadores não têm relação entre si.** No 2K27, amizades e rivalidades formam duplas e pesam em quem assina.

## Antes de tudo: defeitos encontrados na WFL

| # | Defeito | Onde | Situação |
| --- | --- | --- | --- |
| 1 | **Troca entre clubes da IA só entrega um lado.** Em jogador por jogador, quem compra recebe o atleta e fica com o que prometeu. O histórico registra a troca completa. | `AiTradeService.executeTrade` não percorre `offer.getUserPlayers()` | *Reproduzido*: 8 de 8 trocas numa temporada simulada só do mercado. Exemplo: Venables por Fadel, London foi a 24 jogadores e Baghdad a 22, abaixo do mínimo de 23. **Corrigido** |
| 2 | **Promessa quebrada é esquecida quando o contrato vence.** O jogador traído vira agente livre e negocia com o mesmo clube como se nada houvesse. | `Player.transferTo(null)` apaga a relação, e `FreeAgencyService.scoreOffer` não consulta promessas | *Reproduzido* o esquecimento; a falta de consulta foi lida no código |
| 3 | O regulamento promete 3 anos ao novato da 2ª rodada, e o jogo assina 2. | `LeagueRulesDialog` e `GameDesign.md`, contra `League.rookieContractYears` | Lido no código |
| 4 | O documento de expansão fala em 2 perdas por clube e 15 escolhas; o jogo usa 3 e 20. | `docs/WFL_EXPANSION.md`, contra `LeagueExpansionService` | **Corrigido** |

O primeiro desequilibrava o mercado em toda carreira. A IA agora executa as trocas por `TradeExecutionService.transfer`, a mesma rotina das trocas do usuário, e `aiTradeRegression` cobre o caso.

## Comparação mecânica a mecânica

| Mecânica do 2K27 | WFL hoje | Veredito |
| --- | --- | --- |
| Moratória: propor a craques antes da abertura | Janela de 6 a 10 de novembro, com leilão visível e assinaturas no dia 11 (`OfferWindow`) | **Já temos** |
| Confiança do GM: começa em 50, sobe com diretrizes, extensões e renovações, cai com promessa quebrada e troca de quem tem vários anos de contrato | A reputação do treinador existe, mas só gera ofertas de emprego. Promessas ficam em cada jogador | **Aplicar primeiro** |
| Exigências quando as ofertas são parecidas: influência no elenco, manter ou contratar um amigo, evitar um rival, lealdade | A nota da proposta soma salário, duração, reputação, interesse, chance de titularidade e força do time | **Aplicar primeiro** |
| Amizades (cidade, universidade, seleção), rivalidades (eliminações repetidas), Dupla Dinâmica com amizade de 50 ou mais e Big 3 | Nada entre jogadores. Rivalidades só entre clubes (`RivalryBook`) | **Aplicar, adaptado** |
| Personalidades que se chocam e atrasam o entrosamento | Personalidade escondida: um sorteio fixo que só muda a barganha | **Aplicar, adaptado** |
| Rescisão de veteranos em fim de contrato e mercado próprio | O usuário não consegue dispensar ninguém. A liga só corta o excesso acima de 26, na virada do ano | **Aplicar** |
| Bônus por desempenho: garantido, provável ou improvável | Salário fixo | **Aplicar em versão simples** |
| Cláusula de veto a trocas | Só um bloqueio de 60 dias após a assinatura | **Aplicar** |
| Second Apron: restrições de troca e imposto para quem gasta muito | Luxury Tax de 250% e Hard Cap, sem restrição entre os dois | **Melhorar** |
| Diretrizes do dono, combinadas antes da temporada | Objetivos fixos no código pelo nome do clube, iguais em 1969 e em 2020 | **Melhorar** |
| Resumo diário do mercado, melhores por posição, vencedores e perdedores da off season | Resumo do dia das assinaturas, sem balanço final | **Melhorar** |
| Duração de contrato conforme a época | Teto de 5 anos em qualquer época | **Aplicar** |
| Ligar ou desligar as mudanças históricas | Expansões sempre nos anos fixos | **Aplicar** |
| Listas de classes do Draft, em ordem histórica ou sorteada | Ordem histórica fixa de 1970 a 2026 e, depois, classes geradas | **Aplicar** |
| 100 anos de franquia | Sem fim definido, mas sem teste dessa duração | **Validar** |
| Trocas com até 4 clubes e 9 ativos por clube | 2 clubes, 5 ativos por lado | **Adiar**: `TradeOffer` e a tela supõem dois lados |
| Prospecto mantido fora do elenco (Eurostash) | Todo escolhido entra no elenco | **Adiar** |
| Contrato de 10 dias | Contrato mínimo de 1 ano | **Adiar**: a rescisão cobre boa parte da necessidade |
| Filhos que herdam traços do craque (MyNBA Legacy) | Não existe | **Adiar**: cabe nas classes geradas após 2026, para jogadores fictícios |
| Loteria 3-2-1 | Loteria própria, com curva suave e chances visíveis | **Manter a nossa** |

## O que fazer, em ordem

### 1. Palavra do treinador

Uma nota de 0 a 100 em `ManagerCareer`, começando em 50 e acompanhando o treinador quando ele troca de clube.

| Acontecimento | Mudança sugerida |
| --- | --- |
| Promessa cumprida | +4 |
| Objetivo crítico da diretoria cumprido | +4 |
| Renovação ou extensão assinada | +2, no máximo +6 por ano |
| Trocar quem tem 3 anos ou mais de contrato | −3 |
| Trocar quem assinou há menos de um ano | −6 |
| Promessa quebrada | −12 |

Onde pesa:

- **Free Agency e renovação:** define quanto uma promessa vale na proposta.
- **Vestiário:** quem vê um colega ser traído acredita menos na próxima promessa.
- **Tela:** mostrar sempre o motivo da última mudança. Em versões antigas do 2K, jogadores reclamavam de moral que mudava sem explicação.

Quebrar custa três vezes o que cumprir rende, para que prometer a todos não compense.

### 2. Exigências na janela de propostas

Quando a oferta do usuário e a melhor rival ficam próximas, o jogador faz **um** pedido.

| Pedido | Como o jogo verifica |
| --- | --- |
| Ser titular | `PlayingTimePromise`, que já conta jogos e pausa em lesões |
| Não ser trocado por 1 ou 2 anos | Cláusula no contrato, verificada em `TradeRulesValidator` |
| Manter ou trazer um amigo | Situação do elenco no fim do mercado |
| Não contratar um rival dele | Situação do elenco |
| Disputar o título | Chegar às semifinais em até 2 temporadas |

**Conta já calibrada:** o salário pesa 34 pontos na nota, então 1 ponto equivale a cerca de 3% do salário pedido. Um pedido aceito valeria 4 pontos (perto de 12% do salário) com palavra 50, até 6 com palavra 100 e quase nada abaixo de 20. Promessa vira moeda para o clube com pouco espaço na folha, sem superar uma oferta muito maior.

A IA precisa fazer e cumprir as mesmas promessas; senão o usuário ganha uma vantagem que ninguém mais tem.

### 3. Amizades, desafetos e duplas

Quase tudo sai de dados que a WFL já guarda:

- **Amizade:** temporadas no mesmo clube (`LeagueHistory.PlayerSeason`) e mesmo país. O país sozinho não pode bastar: Santos começaria com o elenco inteiro amigo.
- **Desafeto:** derrotas repetidas em mata-mata (`RivalryBook.Decision`).
- **Dupla:** dois titulares com amizade alta e setores ligados, como meia e atacante.

**Uma diferença proposital:** o 2K27 dá bônus de atributos e de overall. A WFL evita isso de propósito, pois moral alta não aumenta overall (`MatchEngine.conditionedSequenceScore`). A dupla deve render em preferência de passe e assistência, com efeito pequeno e validado por `matchBalanceRegression`.

A personalidade escondida viraria um traço visível entre quatro: **líder, leal, ambicioso e temperamental**. Dois temperamentais no time titular atrasam o entrosamento; o líder compensa.

**Risco:** ficar complexo demais. Em *Shadow of Mordor*, a equipe somou moral e disciplina por facção, viu que se afastava da ideia central e recuou ([GameGene](https://gamegene.app/library/records/claims/9186a21f-0c51-4390-9121-ec5c1331f4ce)). Uma lista de até 3 amigos e 1 desafeto por jogador já basta.

### 4. Rescisão e contratos com mais opções

- **Rescisão:** o clube paga parte do restante e o jogador vai ao mercado. Sugestão: 50% a 80% do que falta, conforme idade e moral, com metade do valor pesando na folha até o fim do ano.
- **Bônus:** um por contrato, por gols, jogos ou título. Se o jogador atingiu a marca na última temporada, o bônus é "provável" e conta no teto; se não, só é pago quando acontecer.
- **Veto a trocas:** a mesma cláusula do item 2.

### 5. Faixa entre a Luxury Tax e o Hard Cap

Hoje, passar de WFL$ 16,0M custa dinheiro, e clube rico absorve. Duas restrições bastam: acima da linha, **uma troca não pode aumentar a folha**, e três anos seguidos acima dela **levam a escolha de 1ª rodada ao fim da rodada**.

### 6. Diretoria que muda com a carreira

`BoardObjectiveService.objectivesFor` escolhe objetivos pelo nome. O Bavaria sempre exige título, mesmo após dez anos de reconstrução, e as franquias de expansão recebem todas a mesma lista genérica.

- Gerar objetivos por fase do clube (`ClubNeedEvaluator.TeamPhase`), reputação e última campanha, mantendo um traço da identidade atual.
- Em janeiro, oferecer três níveis de ambição. O mais alto dá verba para obras; falhar custa mais confiança.

### 7. Regras de época e opções da carreira

Na criação da carreira, salvas em `League`:

- expansões históricas ligadas ou desligadas;
- classes do Draft em ordem histórica ou embaralhadas, com teto e economia inalterados;
- duração máxima de contrato por época. O teto fixo está em `Player.MAX_CONTRACT_YEARS` e em trechos com o número 5 escrito direto, em `FreeAgencyService` e `ContractRenewalService`.

### 8. Balanço da off season

Uma tela antes de 1º de janeiro: quem mais ganhou e perdeu força, melhor custo-benefício e a nota do usuário. Os dados já existem em `getFreeAgencyHistory`, `getTradeHistory` e `getDraftSelections`. Os melhores livres por posição cabem como filtro na tela de agentes livres.

## O que não copiar

- **Quatro clubes e nove ativos** por troca: muito trabalho para pouco uso.
- **Níveis e habilidades do MyNBA Legacy:** servem a quem controla um atleta, não um clube.
- **Excesso de telas na moratória:** uma análise achou o menu mais trabalhoso do que devia. A janela da WFL é mais direta e deve continuar assim.

## Etapas sugeridas

| Etapa | Conteúdo | Tamanho | Testes a rodar |
| --- | --- | --- | --- |
| 0 | Defeitos 2 e 3 | Pequeno | `LockerRoomRegressionTest` |
| 1 | Palavra do treinador e exigências | Médio | Janela de propostas, vestiário e saves antigos |
| 2 | Rescisão, veto a trocas e balanço da off season | Médio | `leagueEconomyRegression` |
| 3 | Amizades, traços e duplas | Grande | `matchBalanceRegression` |
| 4 | Diretoria dinâmica, faixa da Luxury Tax e bônus | Médio | `leagueEconomyRegression` e várias temporadas |
| 5 | Opções da carreira e simulação de 100 anos | Médio | Expansão e Draft |

Em todas, campos novos precisam abrir carreiras antigas: a serialização entrega zero ou nulo onde o save não tinha o dado.

## Fontes

- 2K: [Courtside Report do MyNBA](https://steamcommunity.com/games/4356430/announcements/detail/398157811169626524), [página do MyNBA](https://nba.2k.com/2k27/features/mynba/) e [comunicado oficial](https://newsroom.2k.com/news/nbar-2k27-mynba-answers-the-community-with-a-back-to-basics-franchise-overhaul-and-modern-cba-rules)
- Confiança do GM e exigências: [Operation Sports](https://www.operationsports.com/nba-2k27-mynba-details-revealed/), [GameDaily](https://gamedaily.com/games/nba-2k27-mynba-gm-trust-legacy-mode) e [Nba2kw](https://nba2kw.com/nba-2k27-mynba-new-legacy-mode-gm-trust-team-dynamics-more)
- Trocas, rescisões e loteria: [2K Dispatch](https://x.com/2KDispatch/status/2089774517325296051) e [Athlon](https://athlonsports.com/sports-video-games/nba-2k27-delivered-a-treasure-chest-of-new-features-and-updates)
- Análises: [Game Informer](https://gameinformer.com/review/nba-2k27/double-edge) e [GameDaily](https://gamedaily.com/games/nba-2k27-review)
- Reclamações sobre moral em versões antigas: [fórum do 2K na Steam](https://steamcommunity.com/app/385760/discussions/0/1457328927828945079)
