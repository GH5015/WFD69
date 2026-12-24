# Auditoria de qualidade — 11/09/2026

## Situação

Rodada de estabilização técnica concluída no ambiente Windows x64 com JDK 21. O resultado é uma base melhor para testes de lançamento, não uma certificação de que todo o jogo está livre de falhas ou pronto para comercialização.

As mudanças existentes no projeto foram preservadas. Não houve publicação externa, criação de instalador, assinatura digital ou alteração dos saves reais do usuário.

## Correções desta rodada

- Persistência: seis slots independentes, gravação temporária com sincronização, substituição atômica quando disponível e backup do último arquivo válido; recuperação explícita quando o save principal estiver corrompido. O Slot 1 preserva o caminho da versão anterior. Corrigido também o fechamento de arquivos com cabeçalho inválido no Windows.
- Carreira: separação entre a prévia inicial e uma sessão ativa; continuar preserva o estado; nova carreira exige confirmação quando há sessão ativa; saída pelo menu oferece salvamento. Falhas no autosave são informadas na interface.
- Interface: removidas dimensões mínimas indevidas dos fundos que deslocavam painéis; melhorados botões, caixas de seleção, barras de rolagem e caracteres de intervalos. Ajustados desenvolvimento, scouting, perfil, draft, pré-jogo, trade finder e cartões do time do ano.
- Desenvolvimento: ações do jogador ficam fixas abaixo do conteúdo rolável; filtros e informações foram reorganizados para evitar sobreposição.
- Scouting: busca e filtros em linhas separadas, intervalos de idade coerentes com as opções e detalhes reorganizados sem depender de retratos.
- Recursos: cache compartilhado de texturas dos componentes; cópias independentes dos metadados de espaçamento; descarte corrigido para evitar liberação duplicada.
- Draft procedural: nomes compatíveis com nacionalidades, idades de 18 a 21 anos, unicidade e potencial não inferior ao overall inicial. Dados históricos autorais não foram indiscriminadamente reescritos.
- Uso: ajuda dentro do jogo, acesso lateral às configurações e documentação atualizada.
- Verificação: o comando padrão de testes agora executa realmente as regressões Java existentes; o teste de potencial garante que jogadores reais mantêm o valor da classe e só os prospectos gerados passam pela curva.

## Evidências reproduzíveis

```powershell
.\gradlew.bat test :lwjgl3:desktopCheck :lwjgl3:jar
.\gradlew.bat :lwjgl3:releaseUiSmoke -PuiWidth=1024 -PuiHeight=768
.\gradlew.bat :lwjgl3:releaseUiSmoke -PuiWidth=1920 -PuiHeight=800
.\gradlew.bat :lwjgl3:packagedUiSmoke
```

| Verificação | Cobertura e resultado observado |
| --- | --- |
| Domínio | 61 programas de regressão aprovados: contratos, IA, draft, calendário, fadiga, desenvolvimento, playoffs, expansão, slots de carreira, persistência e outras regras. |
| Interface | 24 estados em 1024×768 e 1280×720, incluindo os seletores de salvar e carregar; as 22 telas-base também foram verificadas em 1920×800. Nenhum alerta gerado pelo detector de layout nesses cenários. |
| Pacote | As telas abriram com o JAR agregado, em diretório sem assets soltos do projeto. |
| Navegação | Abertura/fechamento de ajuda e configurações, cancelamento de nova carreira e retomada da mesma liga. |
| Partida | Verificações de pausa, abertura do painel de táticas e layout do banco. |
| Texturas | Contagem estável após 1.000 reconstruções repetidas de componentes. |
| Saves | Testes isolados de gravação, recuperação do backup, corrupção de ambos os arquivos e preservação do estado em caso de erro. |

O resumo do domínio é gerado em `core/build/reports/regressions/summary.txt`. Capturas e diagnósticos ficam em `build/reports/release-ui/<resolução>/` e `build/reports/package-ui/`. São artefatos locais de teste, não arquivos de carreira.

Na repetição final, o teste de pausa revelou uma premissa incorreta: no modo AUTO a partida pode já estar pausada por um evento. O teste passou a conferir a inversão do estado antes de exigir a pausa para abrir táticas. Não foi removida a verificação de funcionamento do controle.

## Limitações e próximos critérios de lançamento

1. Testar a distribuição Windows completa em outra máquina, sem JDK de desenvolvimento, incluindo extração, atualização e preservação do save externo.
2. Validar áudio, vídeo de introdução, mudanças reais de tela cheia, múltiplos monitores e escalas de DPI. Os testes ocultos não exercitam áudio.
3. Realizar partidas completas com interação humana durante animações: pausa, táticas, gol, lesão, expulsão e pênaltis. O teste de abertura das táticas não comprova toda a sequência de eventos visuais.
4. Fazer campanhas longas e testes de balanceamento estatístico; regressões de regras não comprovam equilíbrio econômico ou esportivo por várias décadas.
5. Validar migração com cópias de saves antigos reais. O formato atual usa serialização Java e deve aceitar apenas arquivos confiáveis; não há retomada de uma partida no minuto intermediário.
6. Revisar legibilidade em telas pequenas. As verificações geométricas não substituem avaliação de tamanho de texto, acessibilidade, contraste e uso prolongado.
7. Conferir autoria, permissões e avisos de terceiros conforme [inventário de recursos](RECURSOS_E_DISTRIBUICAO.md), antes de qualquer distribuição pública.

O fechamento pela janela do sistema não foi transformado em um fluxo de confirmação de salvamento nesta rodada; a proteção descrita acima se refere à saída pelo menu. O detector de layout tem cobertura limitada, especialmente em conteúdo rolável e combinações não exercitadas de dados.
