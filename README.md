# WFL — WorldFD69

**E se, em 1969, os maiores clubes do planeta jogassem uma única liga mundial?**

Um jogo de gerenciamento de futebol para Windows. Assuma uma das franquias, monte o elenco com salary cap, trocas e Draft, comande as partidas ao vivo e construa uma história que atravessa décadas.

**[⬇ Baixar para Windows](https://github.com/GH5015/WFD69/releases/latest)** · [Guia rápido](GUIA_RAPIDO_USO.md) · [Design do jogo](GameDesign.md)

![Menu inicial da WFL](docs/imagens/menu.jpg)

## Como jogar

1. Baixe o arquivo `.zip` da [versão mais recente](https://github.com/GH5015/WFD69/releases/latest).
2. Extraia tudo em uma pasta. Não abra o jogo de dentro do `.zip`.
3. Abra `WorldFD69.exe`, mantendo os outros arquivos ao lado dele.

É preciso Windows de 64 bits. Não precisa instalar Java: ele já vem no pacote.

> O executável não tem assinatura digital, então o Windows pode exibir um aviso do SmartScreen na primeira vez. Baixe apenas pelos Releases deste repositório.

## O que há no jogo

- **Liga mundial fechada:** 20 clubes fundadores em 1969 e expansões até 30 em 1990, com duas conferências, playoffs e final.
- **Partidas ao vivo:** narração, embalo do jogo, chance de vitória ao vivo, ordens do banco, conversa no intervalo, pênaltis e técnicos adversários que mudam de plano em campo.
- **Câmera dentro do campo:** gols com repetição em câmera lenta, faltas, escanteios, cartões e pênaltis em 3D, além da saída para o intervalo e do apito final no seu estádio. Os jogadores se movem com captura de movimento: corrida, chute, cabeceio, defesa e comemoração. Dá para pular cada cena ou desligar todas nas Configurações.
- **29 formações** e instruções de ritmo, pressão, passe, amplitude e mentalidade.
- **Mercado no estilo das ligas americanas:** trocas com clubes que explicam o que querem e perdem a paciência, Free Agency, renovações e salary cap.
- **Draft e scouting:** classes com jogadores reais de 1970 a 2026, cada um na sua geração. O potencial só aparece com observação.
- **Carreira longa:** desenvolvimento, moral, fadiga, lesões, comissão técnica, finanças e cobranças da diretoria.
- **Comissão técnica histórica:** mais de 300 treinadores, olheiros, formadores, preparadores e médicos reais, cada um na sua época, ao lado de nomes fictícios de todos os níveis.
- **Rosto próprio para cada jogador:** retrato de frente nas telas e o mesmo atleta nas cenas 3D. A tabela cobre mais de 3.400 jogadores reais, e um editor no perfil muda pele, cabelo e barba, combina mais de cem modelos de olhos, sobrancelhas, nariz, boca, mandíbula, maxilar, bochechas, queixo, testa e orelhas e salva a imagem em PNG.
- **Clube em 3D:** estádio interativo que segue a capacidade, a condição do gramado e as obras, e centro de treinamento que cresce com o nível de cada estrutura.
- **Vestiário:** converse com os jogadores, escolha o capitão e prometa minutos com prazo. Quem está insatisfeito procura você, e promessa quebrada pesa na renovação.
- **Economia que acompanha o tempo:** teto, receitas, custos e novos contratos sobem juntos ano a ano, com um novo contrato de TV a cada era. Centro de treinamento, departamento médico e scouting têm nível, obra e manutenção próprios.
- **Notícias de cada época:** a semana chega pelo jornal em 1969, depois pela TV (1977), pelo teletexto (1986), pelo portal (1995) e pelo celular (2008).
- **Rivalidades vivas:** clássicos nascem de finais e eliminações e pesam na torcida e no jornal.
- **Memória da liga:** campeões, recordes, Hall da Fama e uma sala com 58 conquistas.

| Partida ao vivo | Elenco |
| --- | --- |
| ![Partida com campo, estatísticas e narração](docs/imagens/partida.jpg) | ![Elenco com lista de jogadores e onze inicial](docs/imagens/elenco.jpg) |
| **Trocas** | **Draft** |
| ![Busca de jogadores para troca](docs/imagens/trocas.jpg) | ![Escolha de prospectos no Draft](docs/imagens/draft.jpg) |

![Notícias em jornal, TV, teletexto, portal e celular](docs/imagens/noticias.jpg)

![Rivalidade com retrospecto, decisões e últimos encontros](docs/imagens/rivalidades.jpg)

## Atalhos

| Tecla | Ação |
| --- | --- |
| `Espaço` | Continua a carreira em qualquer tela; na partida, pausa ou continua |
| `1` `2` `3` | Ritmo da partida: 1x, 2.5x e AUTO |
| `Q` `W` `E` `R` | Ordens do banco: Pra cima!, Segura!, Acredita!, Calma! |
| `T` | Abre as táticas durante a partida |
| `Enter` | Confirma o botão principal do pré-jogo, do intervalo e dos resumos |
| `Esc` | Fecha as janelas de menu |

## Salvamentos

São seis carreiras independentes, guardadas em `%USERPROFILE%\WorldFD69\saves`, fora da pasta do jogo. Para atualizar, extraia a versão nova em outra pasta: suas carreiras continuam lá.

- O jogo salva sozinho depois das suas partidas, no slot da carreira atual, e você pode salvar pelo menu lateral.
- Cada slot guarda o salvamento anterior em um arquivo `.bak`, usado automaticamente se o principal estiver corrompido.
- Não é possível salvar no meio de uma partida.
- Faça uma cópia da pasta antes de atualizar e não abra saves de fontes desconhecidas: o formato usa serialização Java.

## Para desenvolver

Feito em Java com [libGDX](https://libgdx.com/). Use um JDK 21 ou mais recente; o código mantém compatibilidade de linguagem com Java 8.

```powershell
.\gradlew.bat :lwjgl3:run
```

| Comando | O que faz |
| --- | --- |
| `.\gradlew.bat check` | Compila e roda os testes de regras |
| `.\gradlew.bat :lwjgl3:desktopCheck` | Testa as telas (precisa de OpenGL e sessão gráfica) |
| `.\gradlew.bat :lwjgl3:packagedUiSmoke` | Testa as telas a partir do JAR empacotado |
| `.\gradlew.bat :lwjgl3:packageWinX64` | Gera o pacote do Windows em `lwjgl3/build/construo/dist` |

A versão fica em `projectVersion`, no `gradle.properties`.

- `core`: regras em `model`, `engine` e `simulation`; interface em `screens` e `utils`.
- `lwjgl3`: inicialização no desktop, empacotamento e testes gráficos.
- `assets`: imagens, uniformes, fontes e sons.

Antes de alterar o código, leia as [instruções de manutenção](AGENT.md).

## Créditos e situação

Fontes [Barlow](assets/Barlow/OFL.txt) e [VT323](assets/VT323/OFL.txt), sob licença SIL OFL 1.1. Parte dos ícones vem da [Icons8](https://icons8.com). Os símbolos de parte dos escudos e uniformes usam ícones do [Game-icons.net](https://game-icons.net), sob licença [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/), recoloridos e recortados; a lista está em [CREDITOS.txt](assets/CREDITOS.txt). Os patrocinadores das camisas são fictícios. Os sons de partida e de menu são gerados pelo próprio projeto.

Projeto independente, sem vínculo com clubes, atletas ou federações. O repositório ainda não define uma licença de uso, e a procedência de alguns recursos está em revisão: veja o [inventário](docs/RECURSOS_E_DISTRIBUICAO.md) e a [auditoria de qualidade](docs/AUDITORIA_PUBLICACAO.md).

Encontrou um problema? [Abra uma issue](https://github.com/GH5015/WFD69/issues) com a versão, a tela, a temporada e os passos para reproduzir.
