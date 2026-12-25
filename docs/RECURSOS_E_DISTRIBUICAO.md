# Recursos e distribuição

Inventário técnico inicial, 11/09/2026. Este documento registra evidências presentes no repositório; não é uma autorização de publicação nem uma verificação jurídica de licenças.

| Grupo | Local | Evidência / pendência |
| --- | --- | --- |
| Fontes Barlow e Barlow Condensed | assets/Barlow | Licença SIL OFL 1.1 (OFL.txt presente), obtidas do repositório google/fonts. Preservar o texto na distribuição. |
| Ícones | assets/Icons8 | A pasta identifica a origem nominal, mas não foi localizado comprovante do plano/licença adquirido nem registro de atribuição aplicável. Confirmar antes de distribuição pública. |
| Escudos, uniformes e taças | assets/*.png, assets/trofeus, tools/clubes | Desenhos vetoriais do próprio projeto, gerados por tools/clubes/gerar.js. Parte dos símbolos vem do Game-icons.net (CC BY 3.0): manter assets/CREDITOS.txt na distribuição. Letreiros com fontes SIL OFL do Fontsource, só rasterizadas. Patrocinadores criados para o jogo; sem busca formal de marcas registradas. |
| Fundos e arte das telas | assets/*.png | Mesma pendência de procedência. A existência de um arquivo não comprova permissão comercial. |
| Fonte VT323 (teletexto) | assets/VT323 | Licença SIL OFL 1.1 (OFL.txt presente), obtida do repositório google/fonts. Preservar o texto na distribuição. |
| Aparelhos das notícias | assets/noticias | Arte original, desenhada por código em tools/noticias, com as fontes Barlow. |
| Fundo da tela inicial | assets/menu.jpg | Arte original, desenhada por código em tools/fundo_menu, com as fontes Barlow. |
| Introdução | assets/0829_intro.webm | Confirmar procedência da imagem, vídeo e trilha. Áudio e decodificação não foram validados nesta rodada de testes ocultos. |
| Efeitos e música | assets/audio | Sintetizados pelo próprio projeto em tools/gerar_audio.py, sem gravações, samples ou melodias de terceiros. |
| Movimentos dos atletas | assets/jogadores/movimentos.bin | Convertidos por tools/movimentos da CMU Graphics Lab Motion Capture Database (mocap.cs.cmu.edu), de uso livre, inclusive em produtos comerciais; a base em si não pode ser revendida. Manter o agradecimento de assets/CREDITOS.txt. |
| Bibliotecas Java/nativas | build.gradle, core/build.gradle, lwjgl3/build.gradle | Inventariar dependências transitivas e reunir avisos/licenças na distribuição. O JAR agregado usa exclusão de entradas duplicadas; isso não substitui um pacote de avisos completo. |
| Nomes e conteúdo histórico | core/database | Confirmar a política de uso do conteúdo e dos elementos de identidade antes de uma publicação comercial. Não houve revisão de permissões. |

## Registro a completar por recurso

Nome do arquivo; autor; fonte original; licença/contrato; comprovante; atribuição requerida; alterações realizadas; responsável pela aprovação.

## Preparação da distribuição

- Definir a plataforma e loja alvo e a licença do próprio projeto.
- Reunir os avisos de terceiros e os comprovantes de uso dos recursos.
- Testar o pacote extraído em outra máquina Windows sem ferramentas de desenvolvimento.
- Verificar instalação, abertura, salvamento, atualização e remoção sem apagar a carreira externa.
- Definir assinatura digital, versão pública, changelog, canal de suporte e procedimento de rollback.

Nenhum recurso foi removido nesta auditoria.

Em dezembro de 2026 as versões 1.2.0 e 1.3.0 foram publicadas nos Releases do GitHub, como projeto gratuito e sem assinatura digital. As pendências de procedência da tabela acima continuam abertas.
