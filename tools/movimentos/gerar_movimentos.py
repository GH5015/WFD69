"""Gera assets/jogadores/movimentos.bin a partir da captura de movimento da Carnegie Mellon.

Uso: python3 gerar_movimentos.py PASTA_DOS_BVH
A pasta tem os arquivos como 009/09_01.bvh (conversão BVH do acervo mocap.cs.cmu.edu, de uso livre).
Só depende do numpy. O leitor é world/MotionClips.java; a ordem dos ossos e o tamanho do corpo são os de
world/AthletePose.java. Cada trecho sai no lugar (sem andar pela cena), olhando para +z.
"""
import os
import struct
import sys

import numpy as np

SAIDA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "assets", "jogadores", "movimentos.bin")
METRO, FPS = 0.0254 / 0.45, 30.0
COXA, CANELA, TORNOZELO, QUADRIL, BRACO = .43, .42, .085, .092, 45.0

# nome, arquivo, início, fim, tipo. "ciclo" acha a passada mais limpa do intervalo; "volta" fecha em si mesmo; "gesto" toca uma vez.
TRECHOS = [
    ("andar", "104_02", 150, 600, "ciclo"),
    ("trotar", "104_08", 150, 314, "ciclo"),
    ("correr", "09_01", 2, 146, "ciclo"),
    ("arrastar", "142_15", 600, 2000, "ciclo"),
    ("euforico", "142_06", 300, 1500, "ciclo"),
    ("parado", "139_02", 60, 900, "volta"),
    ("cintura", "137_28", 2330, 2680, "volta"),
    ("chute", "10_03", 60, 174, "gesto"),
    ("batida", "11_01", 320, 500, "gesto"),
    ("passe", "10_02", 260, 440, "gesto"),
    ("salto", "16_01", 60, 240, "gesto"),
    ("festa", "143_05", 100, 270, "volta"),
    ("sentado", "140_08", 200, 330, "volta"),
    ("levantar", "140_08", 340, 690, "gesto"),
    ("recuar", "113_01", 120, 720, "ciclo"),
    ("mortal", "87_04", 78, 212, "gesto"),
    ("estrela", "90_02", 300, 560, "gesto"),
    ("danca", "143_34", 100, 590, "volta"),
    ("acenar", "143_25", 385, 540, "volta"),
    ("arremesso", "143_22", 740, 930, "gesto"),
    ("frear", "143_02", 56, 190, "gesto"),
    ("erguer", "140_01", 290, 640, "gesto"),
    ("alongar", "143_30", 30, 340, "gesto"),
    ("chapa", "10_05", 225, 390, "gesto"),
    ("bomba", "10_06", 320, 490, "gesto"),
    ("peito", "10_01", 512, 690, "gesto"),
]
CHUTE = {"chute", "batida", "passe", "chapa", "bomba", "peito"}
# quem anda de costas olha para o lado contrário do caminho
DE_COSTAS = {"recuar"}
# o corpo sai do chão ou deita: a altura do quadril fica como foi captada
SOLTO = {"sentado", "levantar", "erguer", "mortal", "estrela"}
OSSOS = [("Hips", None), ("Spine1", None), ("Head", None),
         ("LeftArm", "LeftForeArm"), ("LeftForeArm", "LeftHand"), ("RightArm", "RightForeArm"), ("RightForeArm", "RightHand"),
         ("LeftUpLeg", "LeftLeg"), ("LeftLeg", "LeftFoot"), ("LeftFoot", None),
         ("RightUpLeg", "RightLeg"), ("RightLeg", "RightFoot"), ("RightFoot", None)]


def giro(eixo, graus):
    a = np.radians(graus)
    c, s = np.cos(a), np.sin(a)
    z, o = np.zeros_like(a), np.ones_like(a)
    m = {"X": [[o, z, z], [z, c, -s], [z, s, c]], "Y": [[c, z, s], [z, o, z], [-s, z, c]], "Z": [[c, -s, z], [s, c, z], [z, z, o]]}[eixo]
    return np.moveaxis(np.array(m), -1, 0)


class Captura:
    def __init__(self, pasta, nome):
        texto = open(os.path.join(pasta, "%03d" % int(nome.split("_")[0]), nome + ".bvh")).read()
        cabeca, corpo = texto.split("MOTION")
        self.nomes, pais, self.desvio, canais, pilha, atual = [], [], [], [], [], 0
        for linha in cabeca.splitlines():
            t = linha.split()
            if not t:
                continue
            if t[0] in ("ROOT", "JOINT", "End"):
                self.nomes.append(t[1] if t[0] != "End" else self.nomes[pilha[-1]] + "Fim")
                pais.append(pilha[-1] if pilha else -1)
                self.desvio.append(None)
                canais.append([])
                atual = len(self.nomes) - 1
            elif t[0] == "{":
                pilha.append(atual)
            elif t[0] == "}":
                pilha.pop()
            elif t[0] == "OFFSET":
                self.desvio[atual] = np.array([float(v) for v in t[1:4]])
            elif t[0] == "CHANNELS":
                canais[atual] = t[2:]
        linhas = corpo.strip().splitlines()
        self.dt = float(linhas[1].split()[-1])
        dados = np.array([l.split() for l in linhas[2:]], float)
        n = len(dados)
        self.R, self.P, k = {}, {}, 0
        for j, nome_osso in enumerate(self.nomes):
            local, lugar = np.tile(np.eye(3), (n, 1, 1)), np.tile(self.desvio[j], (n, 1))
            for c in canais[j]:
                v = dados[:, k]
                k += 1
                if c.endswith("position"):
                    lugar[:, "XYZ".index(c[0])] = v if pais[j] < 0 else lugar[:, "XYZ".index(c[0])] + v
                else:
                    local = local @ giro(c[0], v)
            if pais[j] < 0:
                self.R[nome_osso], self.P[nome_osso] = local, lugar
            else:
                pai = self.nomes[pais[j]]
                self.R[nome_osso] = self.R[pai] @ local
                self.P[nome_osso] = self.P[pai] + np.einsum("fij,fj->fi", self.R[pai], lugar)
        for nome_osso in self.nomes:
            self.P[nome_osso] = self.P[nome_osso] * METRO

    def direcao(self, filho):
        d = self.desvio[self.nomes.index(filho)]
        return d / np.linalg.norm(d)


def leva(a, b):
    """Menor rotação que leva a direção a até b."""
    v, c = np.cross(a, b), float(a @ b)
    k = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + k + k @ k / (1 + c)


def quat(m):
    """Matrizes (..., 3, 3) em quatérnios x, y, z, w."""
    q = np.empty(m.shape[:-2] + (4,))
    t = m[..., 0, 0] + m[..., 1, 1] + m[..., 2, 2]
    cand = np.stack([m[..., 0, 0] - m[..., 1, 1] - m[..., 2, 2], m[..., 1, 1] - m[..., 0, 0] - m[..., 2, 2], m[..., 2, 2] - m[..., 0, 0] - m[..., 1, 1], t], -1)
    maior = cand.argmax(-1)
    for onde in np.ndindex(maior.shape):
        a, i = m[onde], maior[onde]
        s = np.sqrt(max(0, 1 + cand[onde][i])) * 2
        if i == 3:
            q[onde] = [(a[2, 1] - a[1, 2]) / s, (a[0, 2] - a[2, 0]) / s, (a[1, 0] - a[0, 1]) / s, s / 4]
        else:
            j, k = (i + 1) % 3, (i + 2) % 3
            q[onde][i], q[onde][j], q[onde][k], q[onde][3] = s / 4, (a[j, i] + a[i, j]) / s, (a[k, i] + a[i, k]) / s, (a[k, j] - a[j, k]) / s
    return q


def continua(q):
    """Mesmo sinal entre quadros vizinhos, para a mistura não dar a volta."""
    for f in range(1, len(q)):
        q[f][(q[f] * q[f - 1]).sum(-1) < 0] *= -1
    return q


def alisa(v, meia):
    if meia < 1:
        return v
    peso = np.hanning(2 * meia + 3)[1:-1]
    cheio = np.concatenate([np.repeat(v[:1], meia, 0), v, np.repeat(v[-1:], meia, 0)])
    return np.stack([np.convolve(cheio[:, i], peso / peso.sum(), "valid") for i in range(v.shape[1])], 1)


def solas(R, alto):
    """Altura do ponto mais baixo de cada pé no corpo do jogo."""
    saida = []
    for lado, coxa in ((1, 7), (-1, 10)):
        anca = np.einsum("fij,j->fi", R[:, 0], np.array([lado * QUADRIL, 0, 0]))
        pe = anca + R[:, coxa] @ np.array([0, -COXA, 0]) + R[:, coxa + 1] @ np.array([0, -CANELA, 0])
        pontos = [pe + R[:, coxa + 2] @ np.array(p) for p in ([0, -TORNOZELO, -.06], [0, -TORNOZELO, .185])]
        saida.append(np.minimum(pontos[0][:, 1], pontos[1][:, 1]) + alto)
    return np.stack(saida, 1)


def gera(pasta, nome, arquivo, inicio, fim, tipo):
    c = Captura(pasta, arquivo)
    n = len(c.P["Hips"])
    fim = min(fim, n - 1)
    R = np.empty((n, len(OSSOS), 3, 3))
    for i, (osso, filho) in enumerate(OSSOS):
        R[:, i] = c.R[osso]
        if filho:
            repouso = np.array([0., -1., 0.])
            if "Arm" in osso:
                lado = 1 if "Left" in osso else -1
                repouso = np.array([lado * np.sin(np.radians(BRACO)), -np.cos(np.radians(BRACO)), 0])
            R[:, i] = R[:, i] @ leva(repouso, c.direcao(filho))
    ancas = (c.P["LeftUpLeg"] + c.P["RightUpLeg"]) / 2
    perna = np.linalg.norm(c.P["LeftLeg"][0] - c.P["LeftUpLeg"][0]) + np.linalg.norm(c.P["LeftFoot"][0] - c.P["LeftLeg"][0])
    escala = (COXA + CANELA) / perna
    ancas = ancas * escala

    lado = c.P["LeftUpLeg"] - c.P["RightUpLeg"] + c.P["LeftArm"] - c.P["RightArm"]
    frente = np.stack([-lado[:, 2], lado[:, 0]], 1)
    frente /= np.linalg.norm(frente, axis=1, keepdims=True)
    # lado x cima: quem tem a esquerda em +x olha para +z
    velocidade = np.gradient(ancas, c.dt, axis=0)
    if tipo == "ciclo":
        rumo = alisa(velocidade[:, [0, 2]], 40) * (-1 if nome in DE_COSTAS else 1)
    elif nome in CHUTE:
        pe = c.P["RightFoot"]
        rapido = np.linalg.norm(np.gradient(pe, c.dt, axis=0), axis=1)
        batida = inicio + int(rapido[inicio:fim].argmax())
        rumo = np.tile((pe[batida + 6] - pe[batida - 6])[[0, 2]], (n, 1))
        print("   batida a %.3f s do começo" % ((batida - inicio) * c.dt))
    else:
        rumo = np.tile(frente[inicio:fim].mean(0), (n, 1))
    angulo = np.degrees(np.arctan2(rumo[:, 0], rumo[:, 1]))
    desfaz = giro("Y", -angulo)
    R = desfaz[:, None] @ R

    if tipo == "ciclo":
        # posição do pé esquerdo à frente do quadril marca a fase; o ciclo mais fechado ganha
        q = R[:, :, :, 1:].reshape(n, -1)
        melhor = (1e9, 0, 0)
        for a in range(inicio, fim - 60, 2):
            for b in range(a + (60 if nome in ("correr", "trotar") else 90), min(fim, a + 190), 2):
                custo = np.abs(q[a] - q[b]).sum() + 4 * np.abs((q[a + 3] - q[a]) - (q[b + 3] - q[b])).sum() if b + 3 < n else 1e9
                if custo < melhor[0]:
                    melhor = (custo, a, b)
        _, inicio, fim = melhor
        print("   ciclo", inicio, fim, "custo %.2f" % melhor[0])
    quantos = max(2, int(round((fim - inicio) * c.dt * FPS)))
    tempos = inicio + (fim - inicio) * np.arange(quantos + (0 if tipo in ("ciclo", "volta") else 1)) / quantos
    ritmo = float(np.linalg.norm((ancas[fim] - ancas[inicio])[[0, 2]]) / ((fim - inicio) * c.dt))

    Q = continua(quat(R[max(0, inicio - 60):min(n, fim + 60)]))
    base = max(0, inicio - 60)

    def le(v, t):
        i = np.clip(np.floor(t).astype(int), 0, len(v) - 2)
        f = np.clip(t - i, 0, 1).reshape((-1,) + (1,) * (v.ndim - 1))
        return v[i] * (1 - f) + v[i + 1] * f

    saida, alto = le(Q, tempos - base), le(ancas[:, 1], tempos)
    if tipo in ("ciclo", "volta"):
        # o fim da volta escorre para o começo: desconta aos poucos a diferença entre as pontas
        parte = np.arange(quantos) / quantos
        junta = np.array([float(fim)])
        dq, da = le(Q, junta - base)[0] - saida[0], float(le(ancas[:, 1], junta)[0] - alto[0])
        s = np.clip((parte - .5) * 2, 0, 1)
        s = s * s * (3 - 2 * s) if tipo == "volta" else parte
        for f in range(quantos):
            saida[f] -= dq * s[f]
            alto[f] -= da * s[f]
    saida /= np.linalg.norm(saida, axis=-1, keepdims=True)
    if tipo == "ciclo":
        # começa com o pé esquerdo mais à frente, para as passadas se misturarem no mesmo compasso
        m = matriz(saida)
        frente_pe = (m[:, 7] @ np.array([0, -COXA, 0]) + m[:, 8] @ np.array([0, -CANELA, 0]))[:, 2]
        volta = int(frente_pe.argmax())
        saida, alto = np.roll(saida, -volta, 0), np.roll(alto, -volta, 0)
    m = matriz(saida)
    baixo = solas(m, alto).min(1)
    alto = alto - (np.percentile(baixo, 25) if nome not in ("salto", "festa") else np.percentile(baixo, 40))
    baixo = solas(m, alto).min(1)
    alto = np.maximum(alto, alto - baixo) if nome not in SOLTO else alto
    baixo = solas(m, alto)
    print("%-9s %-7s %4d quadros  %.2f m/s  quadril %.2f a %.2f  pé esq %.2f a %.2f" % (nome, arquivo, len(saida), ritmo, alto.min(), alto.max(), baixo[:, 0].min(), baixo[:, 0].max()))
    return nome, tipo != "gesto", ritmo, continua(saida), alto


def matriz(q):
    x, y, z, w = np.moveaxis(q, -1, 0)
    return np.moveaxis(np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                                 [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                                 [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]]), (0, 1), (-2, -1))


def principal():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    trechos = [gera(sys.argv[1], *t) for t in TRECHOS]
    with open(SAIDA, "wb") as arquivo:
        arquivo.write(struct.pack(">4sBB", b"WMOV", 1, len(trechos)))
        for nome, volta, ritmo, q, alto in trechos:
            texto = nome.encode("utf-8")
            arquivo.write(struct.pack(">H", len(texto)) + texto)
            arquivo.write(struct.pack(">BHff", volta, len(q), FPS, ritmo))
            for f in range(len(q)):
                arquivo.write(np.round(q[f] * 32767).astype(">i2").tobytes() + struct.pack(">h", int(round(alto[f] * 10000))))
    print(os.path.normpath(SAIDA), os.path.getsize(SAIDA), "bytes")


if __name__ == "__main__":
    principal()
