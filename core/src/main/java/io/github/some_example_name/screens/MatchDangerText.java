package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.model.PossessionSequence.Phase;
import io.github.some_example_name.utils.StyleFactory;

/** Textos e cores que a transmissão usa em cada fase de uma jogada. */
final class MatchDangerText {
    private MatchDangerText() { }

    static boolean isDecisive(Phase phase) {
        return phase == Phase.ULTIMO_TERCO || phase == Phase.CRIACAO
            || phase == Phase.FINALIZACAO || phase == Phase.RESULTADO;
    }

    static String headline(Phase phase, String commentary) {
        int variant = Math.floorMod(commentary == null ? 0 : commentary.hashCode(), 4);
        return headlines(phase)[variant];
    }

    private static String[] headlines(Phase phase) {
        if (phase == Phase.FINALIZACAO)
            return new String[] {"É AGORA!", "VAI PARA O CHUTE!", "NA ZONA DE FINALIZAÇÃO!", "PRENDA A RESPIRAÇÃO!"};
        if (phase == Phase.RESULTADO)
            return new String[] {"DESFECHO DO LANCE", "TODOS OS OLHOS NA META", "A JOGADA CHEGA AO FIM", "O ESTÁDIO REAGE"};
        if (phase == Phase.CRIACAO)
            return new String[] {"A DEFESA ESTÁ SOB PRESSÃO", "O ÚLTIMO PASSE ENTRA", "HÁ ESPAÇO NA ÁREA", "A CHANCE ESTÁ MADURA"};
        return new String[] {"A JOGADA GANHA PERIGO", "ATENÇÃO AO ÚLTIMO TERÇO", "O CAMPO SE ABRE", "A TORCIDA SE LEVANTA"};
    }

    static String intensity(Phase phase) {
        if (phase == Phase.FINALIZACAO || phase == Phase.RESULTADO) return "PERIGO 3/3";
        return phase == Phase.CRIACAO ? "PERIGO 2/3" : "PERIGO 1/3";
    }

    static Color color(Phase phase) {
        if (phase == Phase.FINALIZACAO) return Color.valueOf("FF5A3D");
        if (phase == Phase.RESULTADO) return StyleFactory.CREME_AGED;
        if (phase == Phase.CRIACAO) return Color.valueOf("FF962E");
        return StyleFactory.SOFT_YELLOW;
    }

    static String phaseTitle(Phase phase) {
        if (phase == null) return "JOGADA";
        switch (phase) {
            case RECUPERACAO: return "RECUPERAÇÃO";
            case CONSTRUCAO: return "CONSTRUÇÃO";
            case PROGRESSAO: return "PROGRESSÃO";
            case ULTIMO_TERCO: return "ÚLTIMO TERÇO";
            case CRIACAO: return "CRIAÇÃO";
            case FINALIZACAO: return "FINALIZAÇÃO";
            case RESULTADO: return "DESFECHO";
            default: return "JOGADA";
        }
    }
}
