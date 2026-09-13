# WFL — WorldFD69

Jogo desktop de gerenciamento de futebol em uma liga mundial alternativa que começa em 1969. Assuma uma franquia, monte o elenco, dispute temporadas e playoffs e planeje o futuro com mercado, desenvolvimento e draft.

## Jogar

Em uma distribuição Windows, extraia a pasta inteira e abra WorldFD69.exe; mantenha os arquivos e o runtime junto dele. No código-fonte, use o Gradle Wrapper:

```powershell
.\gradlew.bat :lwjgl3:run
```

O menu oferece nova carreira, carregar partida, configurações e ajuda. Durante uma sessão iniciada, **Continuar carreira** retoma o estado em memória. Consulte [Guia rápido](GUIA_RAPIDO_USO.md).

A plataforma exercitada nesta revisão é Windows x64 com JDK 21. A compilação preserva o alvo de linguagem Java 8; isso não significa que todas as dependências desktop executem no Java 8. Os testes gráficos precisam de OpenGL e uma sessão gráfica, mesmo com janela oculta.

## Salvamentos

Há seis slots de carreira em `%USERPROFILE%\WorldFD69\saves`, fora da instalação. O Slot 1 continua usando `career.wfl`, mantendo compatibilidade com o save anterior; os demais usam `career-2.wfl` até `career-6.wfl`. Cada cópia anterior válida recebe o sufixo `.bak`.

- Salve pelo menu lateral e escolha um dos seis compartimentos. Partidas concluídas pelo usuário também disparam salvamento automático no slot associado à carreira carregada ou salva.
- Uma gravação usa arquivo temporário e substituição atômica quando suportada pelo sistema.
- Se o slot estiver corrompido, carregar tenta a cópia de segurança e avisa quando ela é utilizada.
- O backup é o salvamento anterior, não necessariamente o último resultado. Faça cópias externas antes de atualizar.
- Nova carreira só descarta a sessão atual depois de confirmação; não apaga o slot gravado.
- Não importe saves de fontes desconhecidas: o formato atual utiliza serialização Java.
- Não há salvamento/retomada do minuto intermediário de uma partida.

## Verificações

```powershell
.\gradlew.bat test
.\gradlew.bat :lwjgl3:desktopCheck
.\gradlew.bat :lwjgl3:releaseUiSmoke -PuiWidth=1024 -PuiHeight=768
```

`test` executa as regressões Java do domínio, mesmo sem JUnit. Falhas bloqueiam a tarefa. `desktopCheck` verifica renderização de telas reais, navegação, ajuda/configurações, táticas de partida e banco. Capturas e diagnóstico de layout ficam em `build/reports/`. As verificações de save usam diretórios temporários próprios.

## Compilar e distribuir

```powershell
.\gradlew.bat :core:classes :lwjgl3:classes
.\gradlew.bat :lwjgl3:jar
```

O JAR executável sai em `lwjgl3/build/libs/WorldFD69-1.1.0.jar`. Para abri-lo com um Java desktop compatível:

```powershell
java -jar lwjgl3/build/libs/WorldFD69-1.1.0.jar
```

As tarefas Construo existentes geram distribuições com runtime. Isso não equivale a assinatura digital, instalador validado ou aprovação para uma loja.

## Estrutura

- `core/model`, `engine`, `simulation`: carreira, regras e motor de partidas.
- `core/screens`, `utils`: telas, controles, persistência e componentes visuais.
- `lwjgl3`: inicialização desktop, empacotamento e testes gráficos.
- `assets`: identidade visual, uniformes, ícones, fontes e mídia.

O estado compartilhado pertence a Main e à liga; trocar de tela não deve reconstruir a carreira. Veja [instruções de manutenção](AGENT.md).

## Situação de publicação

Veja [auditoria de qualidade](docs/AUDITORIA_PUBLICACAO.md) e [inventário de recursos](docs/RECURSOS_E_DISTRIBUICAO.md). A revisão técnica não comprova licenças dos recursos nem substitui teste de instalação em outra máquina. Não foi feita publicação em loja ou servidor.
