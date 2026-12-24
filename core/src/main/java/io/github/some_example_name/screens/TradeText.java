package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubNeedEvaluator;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.StyleFactory;

import java.util.Locale;

/** Textos e cores comuns às partes da central de trocas. */
final class TradeText {
    private TradeText() { }

    static String money(long amount) {
        long absolute = Math.abs(amount);
        String sign = amount < 0 ? "-" : "";
        return absolute >= 1_000_000L
            ? sign + String.format(Locale.US, "WFL$ %.2fM", absolute / 1_000_000.0)
            : sign + "WFL$ " + String.format(Locale.US, "%,d", absolute);
    }

    static String remainingContract(Player player, int season) {
        int remaining = player.getRemainingContractYears(season);
        return remaining == 0 ? "expirado" : remaining + " ano" + (remaining > 1 ? "s" : "");
    }

    static String pickOrigin(DraftPick pick) {
        Club origin = pick.getOriginalOwner();
        Club owner = pick.getCurrentOwner();
        String description = "Pick de " + (origin != null ? origin.getName() : "clube não definido");
        return owner != null && owner != origin ? description + "  •  atual: " + owner.getName() : description;
    }

    static String phase(ClubNeedEvaluator.TeamPhase phase) {
        switch (phase) {
            case CONTENDER: return "BRIGA PELO TÍTULO";
            case BUYER: return "QUER REFORÇOS";
            case SELLER: return "VENDEDOR";
            case REBUILDING:
            default: return "RECONSTRUÇÃO";
        }
    }

    /** O tipo de ativo que move o clube, pela fase em que ele está. */
    static String appetite(ClubNeedEvaluator.TeamPhase phase) {
        switch (phase) {
            case CONTENDER: return "quer titulares prontos";
            case BUYER: return "quer talento jovem";
            case SELLER: return "vende por jovens e escolhas";
            case REBUILDING:
            default: return "quer jovens e escolhas";
        }
    }

    static String seeking(Club club) {
        java.util.List<String> needs = ClubNeedEvaluator.topNeeds(club, 3);
        return needs.isEmpty() ? "Sem carências claras" : "Procura " + String.join(", ", needs);
    }

    static Color phaseColor(ClubNeedEvaluator.TeamPhase phase) {
        switch (phase) {
            case CONTENDER: return StyleFactory.DARK_GOLD;
            case BUYER: return StyleFactory.TRACK;
            case SELLER: return StyleFactory.DARK_GOLD;
            case REBUILDING:
            default: return StyleFactory.DANGER_SURFACE;
        }
    }
}
