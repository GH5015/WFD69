"""Gera assets/materiais a partir de fotografias e escaneamentos de domínio público (CC0) do Poly Haven e do ambientCG.

Uso: python3 importar_materiais.py PASTA_DE_TRABALHO [superficies] [miudezas] [ceus] [modelos] [arvores]
Os originais ficam na pasta de trabalho e não vão para o repositório. Precisa de numpy, scipy e Pillow. As árvores são
baixadas aqui ("modelos"), fotografadas de vários lados por recortar_arvores.js e montadas numa folha só ("arvores").
O gramado são tufos escaneados que o mesmo recortar_arvores.js semeia e fotografa de cima. Do zero, a ordem é:
    python3 importar_materiais.py PASTA
    node recortar_arvores.js PASTA PASTA_DO_THREE_0.170
    python3 importar_materiais.py PASTA superficies arvores
O leitor é world/PhotoLibrary.java.

Uma superfície vira a razão entre cada ponto e a cor média da foto (cinza 128 = igual à média), já sem a luz desigual
do dia em que foi fotografada; o segundo arquivo, "_a", guarda o relevo.
"""
import concurrent.futures
import io
import json
import os
import sys
import urllib.request
import zipfile

import numpy as np
from PIL import Image
from scipy import ndimage

Image.MAX_IMAGE_PIXELS = None
SAIDA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "assets", "materiais")
AGENTE = {"User-Agent": "importador-de-materiais/1.0"}
LADO = 1024

# nome no jogo: (código no acervo, contraste da foto, quanto das manchas largas sai, quanto da variação de cor fica). Maiúscula inicial é ambientCG.
SUPERFICIES = {
    "gramado": ("gramado", .62, .9, .30),
    "campo": ("forrest_ground_01", 1.0, .5, .7),
    "concreto": ("concrete_wall_007", 1.25, .4, .8),
    "tijolo": ("red_brick_03", 1.0, .6, .8),
    "asfalto": ("asphalt_02", 1.1, .4, .8),
    "terra": ("brown_mud_03", 1.0, .6, .8),
    "rocha": ("rock_face_03", 1.1, .4, .8),
}
# tons de cinza nos canais vermelho, verde, azul e alfa: (código, mapa, contraste)
MIUDEZAS = [("painted_plaster_wall", "cor", 1.6), ("roof_tiles_14", "cor", 1.0), ("Fabric070", "relevo", 1.0), ("Leather037", "relevo", 1.0)]
# (código, ganho por canal, contraste); o sol da foto é girado para o lado do sol do jogo
CEUS = {
    "ceu_claro": ("kloofendal_43d_clear_puresky", (1.12, 1.14, 1.14)),
    "ceu_nuvens": ("kloofendal_48d_partly_cloudy_puresky", (1.05, 1.08, 1.08)),
    "ceu_encoberto": ("aristea_wreck_puresky", (1.24, 1.25, 1.25)),
    "ceu_noite": ("kloppenheim_07_puresky", (.17, .20, .26)),
}
SOL = (-.46, .74, .49)
MODELOS = ["jacaranda_tree", "tree_small_02", "island_tree_01", "fir_tree_01", "fir_sapling_medium", "grass_bermuda_01", "fern_02"]
# cor média das folhas de cada tipo: folhosa, conífera, palmeira, cipreste e choupo
VERDES = ((.29, .41, .17), (.24, .36, .20), (.30, .42, .18), (.22, .34, .18), (.30, .43, .18))
CASA, LADOS, ALTURAS = 256, 8, (9., 44.)


def baixar(url):
    for tentativa in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=AGENTE), timeout=120) as resposta:
                return resposta.read()
        except OSError as erro:
            ultimo = erro
    raise ultimo


def guardar(url, *caminho):
    destino = os.path.join(*caminho)
    if not os.path.exists(destino):
        os.makedirs(os.path.dirname(destino), exist_ok=True)
        dados = baixar(url)
        with open(destino, "wb") as arquivo:
            arquivo.write(dados)
    return destino


def haven(trabalho, codigo):
    return json.load(open(guardar("https://api.polyhaven.com/files/" + codigo, trabalho, "f", codigo + ".json"), encoding="utf-8"))


def mapas(trabalho, codigo):
    """Cor e relevo de uma superfície, em 1024 pontos. O gramado é montado por recortar_arvores.js com tufos escaneados."""
    if codigo == "gramado":
        return tuple(os.path.join(trabalho, "recortes", codigo + fim) for fim in (".png", "_h.png"))
    cor, relevo = (os.path.join(trabalho, "w", codigo + fim) for fim in (".jpg", "_h.jpg"))
    if not os.path.exists(cor) and codigo[0].isupper():
        os.makedirs(os.path.dirname(cor), exist_ok=True)
        pacote = zipfile.ZipFile(io.BytesIO(baixar("https://ambientcg.com/get?file=%s_1K-JPG.zip" % codigo)))
        for nome in pacote.namelist():
            for fim, destino in (("_Color.jpg", cor), ("_Displacement.jpg", relevo)):
                if nome.endswith(fim):
                    with open(destino, "wb") as arquivo:
                        arquivo.write(pacote.read(nome))
    elif not os.path.exists(cor):
        arquivos = haven(trabalho, codigo)
        for nomes, destino in ((("Diffuse", "col_1", "diff"), cor), (("Displacement",), relevo)):
            for nome in nomes:
                if nome in arquivos:
                    guardar(arquivos[nome]["1k"]["jpg"]["url"], destino)
                    break
    return cor, relevo


def ler(caminho, modo):
    return np.asarray(Image.open(caminho).convert(modo).resize((LADO, LADO), Image.LANCZOS), dtype=np.float32) / 255.


def razao(foto, contraste, tirar, matiz=1.):
    """Quanto cada ponto é mais claro ou escuro que a média, centrado em 0,5."""
    canais = foto if foto.ndim == 3 else foto[..., None]
    media = canais.mean((0, 1), keepdims=True)
    largo = np.stack([ndimage.gaussian_filter(canais[..., c], LADO / 9., mode="wrap") for c in range(canais.shape[2])], -1)
    r = canais / np.maximum(largo * tirar + media * (1. - tirar), .02)
    r /= r.mean((0, 1), keepdims=True)
    cinza = r.mean(-1, keepdims=True)
    r = cinza + (r - cinza) * matiz
    return np.clip(.5 + (r - 1.) * .5 * contraste, 0., 1.).reshape(foto.shape)


def altura(relevo):
    baixo, alto = np.percentile(relevo, (1., 99.))
    r = (relevo - baixo) / max(alto - baixo, 1e-3)
    return np.clip(r - r.mean() + .5, 0., 1.)


def salvar(nome, dados, qualidade=86):
    os.makedirs(SAIDA, exist_ok=True)
    caminho = os.path.join(SAIDA, nome + ".jpg")
    Image.fromarray((np.clip(dados, 0., 1.) * 255. + .5).astype(np.uint8)).save(caminho, quality=qualidade, optimize=True, subsampling=0)
    print(nome, os.path.getsize(caminho) // 1024, "KB")


def superficies(trabalho):
    for nome, (codigo, contraste, tirar, matiz) in SUPERFICIES.items():
        cor, relevo = mapas(trabalho, codigo)
        salvar(nome, razao(ler(cor, "RGB"), contraste, tirar, matiz))
        salvar(nome + "_a", altura(ler(relevo, "L")), 80)


def miudezas(trabalho):
    canais = []
    for codigo, mapa, contraste in MIUDEZAS:
        cor, relevo = mapas(trabalho, codigo)
        canais.append(razao(ler(cor if mapa == "cor" else relevo, "L"), contraste, .7))
    salvar("miudezas", np.stack(canais[:3], -1), 88)
    salvar("miudezas_a", canais[3], 84)


def ceus(trabalho):
    destino = np.degrees(np.arctan2(SOL[2], SOL[0])) / 360. % 1.
    for nome, (codigo, ganho) in CEUS.items():
        foto = Image.open(guardar(haven(trabalho, codigo)["tonemapped"]["url"], trabalho, "s", codigo + ".jpg")).convert("RGB")
        largo, alto = foto.size
        dados = np.asarray(foto.crop((0, 0, largo, alto // 2)).resize((4096, 1024), Image.LANCZOS), dtype=np.float32) / 255.
        brilho = ndimage.uniform_filter(dados.min(-1), 40, mode=("nearest", "wrap"))
        sol = np.unravel_index(brilho[200:].argmax(), brilho[200:].shape)[1] / 4096.
        salvar(nome, np.roll(dados, int(round((destino - sol) * 4096)), 1) * np.array(ganho, dtype=np.float32), 84)


def modelos(trabalho):
    pedidos = []
    for modelo in MODELOS:
        arquivos = haven(trabalho, modelo)
        gltf = arquivos["gltf"]["1k"]["gltf"]
        pasta = os.path.join(trabalho, "m", modelo)
        pedidos.append((gltf["url"], pasta, modelo + ".gltf"))
        for caminho, dado in gltf["include"].items():
            if ".." not in caminho and not any(x in caminho for x in ("_nor_", "_arm_", "_rough_")):
                pedidos.append((dado["url"], pasta, caminho))
        for mapa in arquivos:
            if mapa.lower().endswith("alpha"):
                pedidos.append((arquivos[mapa]["1k"]["png"]["url"], pasta, "textures", mapa + ".png"))
    with concurrent.futures.ThreadPoolExecutor(5) as fila:
        list(fila.map(lambda p: guardar(*p), pedidos))
    guardar(haven(trabalho, "palm_tree_bark")["Diffuse"]["1k"]["jpg"]["url"], trabalho, "m", "palm_tree_bark.jpg")
    print("agora: node recortar_arvores.js", trabalho, "PASTA_DO_THREE")


def ajustar(quadros):
    """Menor quadrado comum a todas as vistas de uma árvore: lado e subida do centro, em frações do quadro original."""
    faixas = []
    for i, quadro in enumerate(quadros):
        cheio = quadro[..., 3] > .1
        linhas, colunas = np.where(cheio.any(1))[0], np.where(cheio.any(0))[0]
        n = cheio.shape[0]
        faixas.append((np.cos(np.radians(ALTURAS[i // LADOS])), .5 - (linhas[-1] + 1) / n, .5 - linhas[0] / n, max(.5 - colunas[0] / n, (colunas[-1] + 1) / n - .5)))
    melhor = min((max(max(2. * w, 2. * (alto - s * c), 2. * (s * c - baixo)) for c, baixo, alto, w in faixas), s) for s in np.linspace(-.3, .3, 121))
    return min(melhor[0] * 1.03, 1.2), melhor[1]


def recortar(quadro, lado, sobe):
    """Recorta e reduz sem que o fundo preto escureça as folhas da borda."""
    n = quadro.shape[0]
    cheio = np.zeros((2 * n, 2 * n, 4), np.float32)
    cheio[n // 2:n // 2 + n, n // 2:n // 2 + n] = quadro
    cheio[..., :3] *= cheio[..., 3:]
    meio_x, meio_y, metade = n, n - sobe * n, lado * n / 2.
    canais = [np.asarray(Image.fromarray(cheio[..., c]).resize((CASA, CASA), Image.BOX, box=(meio_x - metade, meio_y - metade, meio_x + metade, meio_y + metade))) for c in range(4)]
    alfa = canais[3]
    cor = np.stack(canais[:3], -1)
    peso = alfa.copy()
    for raio in (1., 2., 4., 9., 20.):  # a cor das folhas vaza para o vazio em volta delas
        falta = peso < .02
        borrado = ndimage.gaussian_filter(alfa, raio)
        for c in range(3):
            cor[..., c] = np.where(falta, ndimage.gaussian_filter(canais[c], raio), cor[..., c])
        peso = np.where(falta, borrado, peso)
    return cor / np.maximum(peso, 1e-4)[..., None], np.clip(alfa, 0., 1.) ** .62


def arvores(trabalho):
    folha, recorte = np.zeros((8 * CASA, 16 * CASA, 3), np.float32), np.zeros((8 * CASA, 16 * CASA), np.float32)
    lista = ["# linha tipo lado centro modelo: medidas em relação à altura da árvore; gerado por tools/materiais/importar_materiais.py"]
    pasta = os.path.join(trabalho, "recortes")
    for linha in range(8):
        texto = os.path.join(pasta, "%d.txt" % linha)
        if not os.path.exists(texto):
            continue
        numero, tipo, tamanho, centro, modelo = open(texto, encoding="utf-8").read().split()
        quadros = [np.asarray(Image.open(os.path.join(pasta, "%d_%d.png" % (linha, i))).convert("RGBA"), dtype=np.float32) / 255. for i in range(16)]
        lado, sobe = ajustar(quadros)
        feitos = [recortar(q, lado, sobe * np.cos(np.radians(ALTURAS[i // LADOS]))) for i, q in enumerate(quadros)]
        cheios = np.concatenate([c[a > .5] for c, a in feitos])
        folhagem = cheios[cheios[:, 1] > cheios[:, 0] * .97]
        ganho = np.array(VERDES[int(tipo)], dtype=np.float32) / folhagem.mean(0)
        for i, (cor, alfa) in enumerate(feitos):
            y, x = linha * CASA, i * CASA
            verde = np.clip((cor[..., 1:2] / np.maximum(cor[..., :1], 1e-3) - .90) / .12, 0., 1.)
            folha[y:y + CASA, x:x + CASA] = cor * (ganho * verde + ganho.mean() * .8 * (1. - verde))
            recorte[y:y + CASA, x:x + CASA] = alfa
        lista.append("%s %s %.4f %.4f %s" % (numero, tipo, float(tamanho) * lado, float(centro) + sobe * float(tamanho), modelo))
    salvar("arvores", folha, 84)
    salvar("arvores_a", recorte, 80)
    with open(os.path.join(SAIDA, "arvores.txt"), "w", encoding="utf-8", newline="\n") as arquivo:
        arquivo.write("\n".join(lista) + "\n")
    print("\n".join(lista))


if __name__ == "__main__":
    pasta_, etapas = os.path.abspath(sys.argv[1]), sys.argv[2:] or ["miudezas", "ceus", "modelos"]
    for etapa in etapas:
        {"superficies": superficies, "miudezas": miudezas, "ceus": ceus, "modelos": modelos, "arvores": arvores}[etapa](pasta_)
