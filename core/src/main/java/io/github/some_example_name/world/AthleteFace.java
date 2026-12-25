package io.github.some_example_name.world;

import java.util.Locale;

/**
 * Modelos de rosto. A cabeça esculpida é uma só; cada modelo empurra, puxa ou incha alguns pontos dela
 * na placa de vídeo, e a pele, os lábios, a barba e o cabelo acompanham. As medidas são em milímetros.
 */
public final class AthleteFace {
    /** Um ponto que se pode mexer: centro e alcance na cabeça em repouso, sempre espelhado nos dois lados. */
    private enum Spot {
        EYE(.0315f, 1.6530f, .0700f, .0310f, .0290f, .0500f),
        EYE_OUT(.0465f, 1.6530f, .0640f, .0135f, .0105f, .0300f),
        EYE_IN(.0172f, 1.6515f, .0760f, .0095f, .0095f, .0260f),
        LID(.0320f, 1.6625f, .0790f, .0200f, .0085f, .0250f),
        BAG(.0310f, 1.6405f, .0730f, .0190f, .0095f, .0220f),
        BROW(.0330f, 1.6750f, .0720f, .0290f, .0160f, .0340f),
        BROW_IN(.0100f, 1.6760f, .0830f, .0170f, .0150f, .0300f),
        NOSE_ROOT(0f, 1.6640f, .0860f, .0150f, .0190f, .0260f),
        NOSE_BRIDGE(0f, 1.6430f, .0940f, .0150f, .0190f, .0260f),
        NOSE_TIP(0f, 1.6195f, .1050f, .0170f, .0170f, .0250f),
        NOSE_WING(.0140f, 1.6155f, .0890f, .0120f, .0125f, .0220f),
        LIP_UP(.0060f, 1.5945f, .0880f, .0220f, .0088f, .0200f),
        LIP_LOW(.0040f, 1.5800f, .0880f, .0230f, .0092f, .0200f),
        MOUTH_CORNER(.0245f, 1.5870f, .0790f, .0170f, .0120f, .0240f),
        CHEEKBONE(.0500f, 1.6330f, .0480f, .0300f, .0230f, .0420f),
        CHEEK(.0410f, 1.6040f, .0480f, .0290f, .0310f, .0440f),
        JAW_CORNER(.0530f, 1.5980f, .0080f, .0420f, .0420f, .0600f),
        JAW_LINE(.0330f, 1.5680f, .0420f, .0280f, .0250f, .0380f),
        CHIN(.0070f, 1.5560f, .0800f, .0260f, .0230f, .0400f),
        CHIN_SIDE(.0190f, 1.5600f, .0730f, .0180f, .0190f, .0330f),
        THROAT(0f, 1.5380f, .0480f, .0400f, .0220f, .0420f),
        FOREHEAD(.0100f, 1.7030f, .0780f, .0560f, .0300f, .0480f),
        TEMPLE(.0660f, 1.6930f, .0250f, .0280f, .0400f, .0480f),
        EAR(.0840f, 1.6470f, -.0150f, .0200f, .0620f, .0480f),
        MAXILLA(.0140f, 1.6020f, .0820f, .0330f, .0260f, .0400f);

        final float[] at;
        Spot(float... at) { this.at = at; }
    }

    static final int SPOTS = Spot.values().length;
    /** Quatro números por ponto: para fora, para cima, para a frente e inchaço. */
    public static final int SIZE = SPOTS * 4;

    // Um modelo por linha: "PONTO fora cima frente inchaço(%)", na mesma ordem dos nomes no editor.
    private static final float[][] EYES = models(
        "",                                                                                            // Amendoados
        "LID 0 1.6 .3 0; BAG 0 -1.3 0 0; EYE_OUT -1.2 0 0 0; EYE_IN .8 0 0 0",                          // Redondos
        "LID 0 -1.3 .6 0; EYE_OUT 1.0 1.9 0 0; EYE_IN -.8 -1.2 .8 0; BAG 0 .5 .6 0; BROW 0 1.5 -1.6 0", // Puxados
        "LID 0 -1.0 .9 0; EYE_IN -1.6 -1.5 1.2 0; EYE_OUT .6 .7 0 0; BROW 0 2.0 -1.8 0; NOSE_ROOT 0 0 -1.5 0", // Com prega
        "EYE_OUT .6 -2.6 0 0; EYE_IN 0 .7 0 0; LID .5 -.6 .5 0",                                        // Caídos
        "EYE_OUT 1.0 2.7 0 0; EYE_IN 0 -.9 0 0",                                                        // Felinos
        "EYE 0 0 -3.6 -4; BROW 0 -1.2 2.4 0; BROW_IN 0 -1.0 1.6 0",                                      // Fundos
        "EYE 0 0 2.4 3; LID 0 .6 .8 0; BAG 0 -.5 1.0 0; BROW 0 .6 -1.2 0",                              // Saltados
        "LID 0 -2.5 1.3 0; BROW 0 -1.8 1.2 0",                                                          // Pálpebra pesada
        "EYE -3.0 0 0 0; EYE_IN -.6 0 0 0; NOSE_ROOT 0 0 .8 -8",                                        // Juntos
        "EYE 3.2 0 0 0; NOSE_ROOT 0 0 -1.0 14",                                                         // Afastados
        "EYE 0 0 .3 7; LID 0 .7 .3 0; EYE_OUT .8 0 0 0",                                                              // Grandes
        "EYE 0 0 -.6 -7; LID 0 -.7 0 0; BAG 0 .4 0 0; EYE_OUT -.6 0 0 0",                                                           // Pequenos
        "LID 0 -1.6 .3 0; BAG 0 1.5 .5 0; EYE_OUT .9 .2 0 0; BROW 0 -1.2 .8 0",                          // Semicerrados
        "BAG 0 -.8 2.8 10; LID 0 -1.2 .4 0; EYE_OUT 0 -1.0 0 0",                                        // Com olheiras
        "EYE .5 0 0 3; EYE_OUT 2.2 .6 -.6 0; EYE_IN -1.0 -.4 0 0");                                     // Alongados
    private static final float[][] BROWS = models(
        "", "BROW 0 0 -.6 0", "BROW 0 0 1.6 0; BROW_IN 0 0 1.2 0", "BROW 0 2.0 .3 0", "BROW 0 .2 .8 0", "BROW 0 1.4 .6 0; BROW_IN 0 -1.8 1.4 0",
        "BROW 0 -.8 0 0; BROW_IN 0 1.8 0 0", "BROW 0 -2.2 1.6 0; BROW_IN 0 -2.0 1.4 0", "BROW 0 2.8 0 0; BROW_IN 0 2.4 0 0", "BROW 0 0 1.0 0; BROW_IN 0 0 1.4 0",
        "BROW 0 0 0 0", "BROW 0 .8 1.0 0");
    /** Como a sobrancelha é pintada: grossura, inclinação, arco e comprimento. */
    private static final float[][] BROW_INK = {{1f, 0f, 1f, 0f}, {.58f, 0f, 1f, 0f}, {1.60f, 0f, .9f, .1f}, {.95f, .10f, 2.0f, 0f}, {1.15f, 0f, .15f, .05f}, {1.25f, .34f, 1.2f, 0f},
        {.95f, -.26f, .9f, 0f}, {1.25f, .06f, .5f, 0f}, {.90f, 0f, 1.4f, 0f}, {1.55f, 0f, .7f, 1f}, {.85f, 0f, .9f, -.8f}, {1.35f, .16f, 1.5f, .25f}};
    private static final float[][] NOSES = models(
        "",                                                                                                    // Reto
        "NOSE_BRIDGE 0 0 4.4 0; NOSE_ROOT 0 0 1.4 0; NOSE_TIP 0 -2.4 -.4 0",                                    // Aquilino
        "NOSE_ROOT 0 0 4.4 6; NOSE_BRIDGE 0 0 3.0 0; NOSE_TIP 0 -.5 1.0 0",                                     // Romano
        "NOSE_BRIDGE 0 0 -2.8 0; NOSE_TIP 0 3.6 1.4 0; NOSE_WING 0 1.0 0 0",                                    // Arrebitado
        "NOSE_TIP 0 .4 1.4 34; NOSE_WING 1.4 0 .6 10",                                                          // De batata
        "NOSE_ROOT 0 0 -3.0 24; NOSE_BRIDGE 0 0 -3.6 26; NOSE_WING 3.6 0 .6 12; NOSE_TIP 0 0 -1.4 22",          // Achatado
        "NOSE_WING 4.6 .4 .8 18; NOSE_TIP 0 0 0 14; NOSE_BRIDGE 0 0 -1.0 10",                                   // Asas largas
        "NOSE_WING -2.6 .3 0 -16; NOSE_TIP 0 0 .6 -14; NOSE_BRIDGE 0 0 .8 -20",                                 // Afilado
        "NOSE_TIP 0 -4.6 1.2 0; NOSE_WING 0 -2.8 0 0; LIP_UP 0 -.6 0 0",                                        // Comprido
        "NOSE_TIP 0 3.2 -1.6 0; NOSE_WING 0 2.6 0 0",                                                           // Curto
        "NOSE_TIP 0 -4.0 2.6 0; NOSE_BRIDGE 0 0 2.2 0; NOSE_WING 0 1.2 0 0",                                    // Ponta caída
        "NOSE_TIP 0 .6 5.0 0; NOSE_BRIDGE 0 0 3.2 -6; NOSE_WING 0 0 1.8 0",                                     // Proeminente
        "NOSE_BRIDGE 0 0 -3.6 0; NOSE_ROOT 0 0 1.4 0; NOSE_TIP 0 .6 .6 0",                                      // Côncavo
        "NOSE_BRIDGE 0 1.4 3.0 34; NOSE_ROOT 0 0 -1.4 12; NOSE_TIP 0 -1.0 0 8",                                 // De boxeador
        "NOSE_ROOT 0 0 1.0 26; NOSE_BRIDGE 0 0 1.8 30; NOSE_TIP 0 0 1.4 20; NOSE_WING 2.2 0 .8 8",              // Largo e forte
        "NOSE_TIP 0 1.0 -1.6 -10; NOSE_WING -1.6 .8 -.8 -12; NOSE_BRIDGE 0 0 -1.4 -6",                          // Pequeno
        "NOSE_BRIDGE 0 0 -2.4 14; NOSE_ROOT 0 0 -2.6 14; NOSE_TIP 0 .8 .4 20; NOSE_WING 2.4 .4 .4 8",           // Largo e curto
        "NOSE_BRIDGE 0 0 2.0 -10; NOSE_TIP 0 1.8 2.8 -8");                                                      // Pontudo
    private static final float[][] MOUTHS = models(
        "",                                                                                             // Natural
        "MOUTH_CORNER 4.2 0 -.6 0",                                                                     // Larga
        "MOUTH_CORNER -4.0 0 .4 0; LIP_UP -.6 0 .4 0",                                                  // Pequena
        "LIP_UP 0 1.4 2.2 28; LIP_LOW 0 -1.8 2.4 28",                                                   // Carnuda
        "LIP_UP 0 -1.3 -1.6 -26; LIP_LOW 0 1.3 -1.6 -26",                                               // Fina
        "LIP_LOW 0 -2.0 2.8 30",                                                                        // Lábio de baixo cheio
        "LIP_UP 0 1.6 2.8 30",                                                                          // Lábio de cima cheio
        "LIP_UP 0 2.2 .8 10; MOUTH_CORNER 0 -.5 0 0",                                                   // Coração
        "MOUTH_CORNER .8 2.4 -.5 0",                                                                    // Cantos para cima
        "MOUTH_CORNER .4 -2.5 0 0; LIP_LOW 0 .4 0 0",                                                   // Cantos para baixo
        "MOUTH_CORNER 3.6 .3 -.4 0; LIP_UP 0 1.4 2.0 24; LIP_LOW 0 -1.7 2.2 24",                        // Larga e carnuda
        "MOUTH_CORNER 3.4 0 -.4 0; LIP_UP 0 -1.0 -1.2 -22; LIP_LOW 0 .9 -1.0 -22",                      // Larga e fina
        "LIP_UP 0 .3 4.2 6; LIP_LOW 0 -.2 3.8 6; MOUTH_CORNER 0 0 1.6 0",                               // Projetada
        "LIP_UP 0 -.6 -2.2 0; LIP_LOW 0 .3 -2.0 0; MOUTH_CORNER 0 0 -1.4 0",                            // Recolhida
        "LIP_UP 0 -1.2 -1.4 -10; LIP_LOW 0 -.8 2.8 16",                                                 // Lábio de baixo à frente
        "LIP_UP 0 .8 2.8 16; LIP_LOW 0 .8 -1.6 -14");                                                   // Lábio de cima à frente
    private static final float[][] JAWS = models(
        "",                                                                                             // Oval
        "JAW_CORNER 5.4 -2.6 0 0; JAW_LINE 3.4 -.6 0 0; CHIN_SIDE 2.0 0 0 0",                           // Quadrada
        "JAW_CORNER -3.6 1.6 0 0; JAW_LINE -4.4 .8 0 0; CHIN_SIDE -2.2 0 0 0",                          // Em V
        "JAW_CORNER 2.0 2.0 0 0; JAW_LINE 3.6 1.6 0 0; CHIN 0 1.4 -.6 0",                               // Redonda
        "JAW_CORNER 6.0 .6 0 0; JAW_LINE 1.0 0 0 0; CHEEK -1.2 0 -.8 0",                                // Angulosa
        "JAW_CORNER 1.0 -5.6 -1.0 0; JAW_LINE .4 -3.2 0 0",                                             // Alta e comprida
        "JAW_CORNER -.8 5.4 0 0; JAW_LINE -.6 2.6 0 0; CHIN 0 1.6 0 0",                                 // Curta
        "JAW_LINE 4.6 -2.4 .6 0; JAW_CORNER 4.0 -1.4 0 0; THROAT 0 -2.6 2.6 0",                         // Pesada
        "CHIN 0 0 5.4 0; LIP_LOW 0 0 2.4 0; JAW_LINE 0 -.4 2.6 0; CHIN_SIDE 0 0 3.6 0",                  // Projetada
        "CHIN 0 0 -4.8 0; CHIN_SIDE 0 0 -3.6 0; LIP_LOW 0 0 -1.6 0; JAW_LINE 0 .6 -2.0 0",               // Recuada
        "JAW_CORNER 7.2 -3.0 0 0; JAW_LINE 5.0 -1.4 0 0; CHIN_SIDE 3.0 -1.0 0 0; CHIN 0 -1.0 1.0 0",    // De boxeador
        "JAW_CORNER -4.4 0 0 0; JAW_LINE -2.4 -1.0 0 0");                                               // Estreita
    private static final float[][] MAXILLAS = models(
        "",                                                                                             // Média
        "MAXILLA 0 0 4.4 0; CHEEKBONE 0 0 1.6 0",                                                       // Avançada
        "MAXILLA 0 0 -4.0 0; CHEEKBONE 0 0 -1.4 0",                                                     // Recuada
        "MAXILLA 3.4 0 .4 0; MOUTH_CORNER 1.2 0 0 0",                                                   // Larga
        "MAXILLA -3.2 0 1.0 0; CHEEK -1.6 0 0 0",                                                       // Estreita
        "LIP_UP 0 -2.6 0 0; LIP_LOW 0 -2.6 0 0; MOUTH_CORNER 0 -2.6 0 0; CHIN 0 -2.4 0 0; CHIN_SIDE 0 -2.4 0 0", // Longa
        "LIP_UP 0 2.2 0 0; LIP_LOW 0 2.2 0 0; MOUTH_CORNER 0 2.2 0 0; CHIN 0 1.6 0 0; CHIN_SIDE 0 1.6 0 0",      // Curta
        "MAXILLA 1.4 0 6.2 0; CHIN 0 0 1.4 0; LIP_LOW 0 0 1.4 0");                                      // Saliente
    private static final float[][] CHEEKS = models(
        "",                                                                                             // Naturais
        "CHEEK -4.6 0 -4.0 0; CHEEKBONE 1.4 0 1.0 0",                                                   // Fundas
        "CHEEK 4.4 0 3.2 0; JAW_LINE 2.0 0 .8 0",                                                       // Cheias
        "CHEEKBONE 1.6 3.2 2.0 0; CHEEK -1.2 0 -.6 0",                                                  // Maçãs altas
        "CHEEKBONE 4.8 .6 1.4 0",                                                                       // Maçãs largas
        "CHEEKBONE -2.6 0 -3.2 0; CHEEK 0 0 -.8 0",                                                     // Planas
        "CHEEKBONE 4.0 1.4 2.4 0; CHEEK -5.4 0 -4.6 0; TEMPLE -1.6 0 0 0",                              // Ossudas
        "CHEEK 5.0 -1.2 3.4 0; CHEEKBONE 2.6 -.8 1.8 0; JAW_LINE 3.6 -.8 1.2 0; THROAT 0 -3.0 2.4 0",   // Bochechudas
        "CHEEK 3.4 -4.2 1.8 0; JAW_LINE 3.4 -2.2 .6 0",                                                 // Caídas
        "CHEEKBONE 0 -2.8 1.8 0; CHEEK 1.4 0 1.4 0",                                                    // Maçãs baixas
        "CHEEKBONE 1.0 .8 3.8 0; CHEEK .6 1.4 2.2 0",                                                   // Coradas e salientes
        "CHEEK -2.4 0 -1.8 0; CHEEKBONE -1.6 0 0 0");                                                   // Magras
    private static final float[][] CHINS = models(
        "",                                                                                             // Arredondado
        "CHIN_SIDE 4.2 -1.6 0 0; CHIN 0 -.6 .6 0",                                                      // Quadrado
        "CHIN_SIDE -4.0 0 -1.0 0; CHIN 0 -2.4 1.6 0",                                                   // Pontudo
        "CHIN 0 0 4.4 0; CHIN_SIDE 0 0 2.6 0",                                                          // Proeminente
        "CHIN 0 .6 -4.2 0; CHIN_SIDE 0 0 -2.6 0",                                                       // Discreto
        "CHIN_SIDE 1.6 0 1.6 10",                                                                       // Furado
        "CHIN_SIDE 5.0 0 .6 0; CHIN 0 .8 0 0",                                                          // Largo
        "CHIN 0 -4.8 .4 0; CHIN_SIDE -.6 -4.0 0 0",                                                     // Comprido
        "THROAT 0 -5.0 5.0 0; JAW_LINE 1.8 -2.0 0 0",                                                   // Duplo
        "CHIN 0 1.8 3.6 14; CHIN_SIDE -1.0 1.0 1.0 0");                                                 // Em bola
    private static final float[][] FOREHEADS = models(
        "",                                                                                             // Média
        "FOREHEAD 0 1.0 4.0 0",                                                                         // Saliente
        "FOREHEAD 0 0 -4.6 0; BROW_IN 0 0 .8 0",                                                        // Inclinada
        "TEMPLE 4.4 0 0 0; FOREHEAD 1.4 0 0 0",                                                         // Larga
        "TEMPLE -4.4 0 0 0; FOREHEAD -1.4 0 0 0",                                                       // Estreita
        "BROW 0 -.6 3.6 0; BROW_IN 0 -.6 3.6 0; FOREHEAD 0 0 -1.6 0",                                   // Arcada forte
        "BROW 0 1.0 -2.4 0; BROW_IN 0 .6 -2.2 0; FOREHEAD 0 0 1.4 0",                                   // Lisa
        "TEMPLE 3.0 2.0 0 0; FOREHEAD 1.0 3.0 2.6 0");                                                  // Alta
    private static final float[][] EARS = models(
        "", "EAR 0 0 0 -24", "EAR 1.0 0 0 26", "EAR 6.4 0 3.0 6", "EAR -3.4 0 -1.6 -4", "EAR 0 4.4 0 0", "EAR 0 -4.4 0 0", "EAR 4.6 1.0 2.0 26");

    /** Na mesma ordem em que o editor mostra. */
    private static final float[][][] ALL = {EYES, BROWS, NOSES, MOUTHS, JAWS, MAXILLAS, CHEEKS, CHINS, FOREHEADS, EARS};

    /** Quanto cada grupo é exagerado para se distinguir num retrato pequeno. */
    private static final float[] STRENGTH = {1.8f, 1.3f, 1.75f, 1.45f, 1.35f, 1.6f, 1.45f, 1.7f, 1.9f, 1.8f};

    private AthleteFace() { }

    public static int groups() { return ALL.length; }
    public static int models(int group) { return ALL[group].length; }

    /**
     * Junta os modelos escolhidos.
     * @param picks um modelo por grupo
     * @param force quanto cada grupo pesa, perto de 1: o mesmo modelo não sai idêntico em duas pessoas
     */
    public static void build(int[] picks, float[] force, float[] morph, float[] brow) {
        java.util.Arrays.fill(morph, 0f);
        for (int g = 0; g < ALL.length; g++) for (int i = 0; i < SIZE; i++) morph[i] += ALL[g][picks[g]][i] * force[g] * STRENGTH[g];
        // modelos que se somam no mesmo ponto não passam do que a pele aguenta sem dobrar
        for (int i = 0; i < SIZE; i++) {
            float most = i % 4 == 3 ? .60f : Spot.values()[i / 4].at[3 + i % 4] * .46f;
            morph[i] = most * (float) Math.tanh(morph[i] / most);
        }
        System.arraycopy(BROW_INK[picks[1]], 0, brow, 0, 4);
    }

    private static float[][] models(String... lines) {
        float[][] all = new float[lines.length][SIZE];
        for (int i = 0; i < lines.length; i++) for (String part : lines[i].split(";")) {
            if (part.trim().isEmpty()) continue;
            String[] word = part.trim().split("\\s+");
            int at = Spot.valueOf(word[0]).ordinal() * 4;
            for (int k = 0; k < 4; k++) all[i][at + k] = Float.parseFloat(word[k + 1]) * (k == 3 ? .01f : .001f);
        }
        return all;
    }

    /** O mesmo quadro de pontos escrito para a placa de vídeo. */
    static String shader() {
        StringBuilder code = new StringBuilder("uniform vec4 u_morph[" + SPOTS + "];\n"
            + "vec3 pull(vec3 q, vec3 c, vec3 r, vec4 d) { vec3 a = (q - c) / r; float w = max(0.0, 1.0 - dot(a, a)); return (d.xyz + (q - c) * d.w) * w * w; }\n"
            + "vec3 features(vec3 p) {\n  vec3 q = vec3(abs(p.x), p.yz), s = vec3(0.0);\n");
        for (Spot spot : Spot.values()) {
            float[] v = spot.at;
            // os olhos andam inteiros: o miolo do alcance se move por igual, junto com o globo
            code.append(String.format(Locale.ROOT, spot == Spot.EYE
                ? "  { vec3 a = (q - vec3(%.4f, %.4f, %.4f)) / vec3(%.4f, %.4f, %.4f); s += (u_morph[%d].xyz + (q - vec3(0.0315, 1.6530, 0.0668)) * u_morph[%d].w) * (1.0 - smoothstep(0.35, 1.0, dot(a, a))); }\n"
                : "  s += pull(q, vec3(%.4f, %.4f, %.4f), vec3(%.4f, %.4f, %.4f), u_morph[%d]);\n", v[0], v[1], v[2], v[3], v[4], v[5], spot.ordinal(), spot.ordinal()));
        }
        return code.append("  return p + vec3(s.x * clamp(p.x / max(0.005, abs(s.x) * 1.8), -1.0, 1.0), s.yz);\n}\n").toString();
    }
}
