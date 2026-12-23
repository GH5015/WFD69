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

    static Color phaseColor(ClubNeedEvaluator.TeamPhase phase) {
        switch (phase) {
            case CONTENDER: return StyleFactory.DARK_GOLD;
            case BUYER: return Color.valueOf("285B45");
            case SELLER: return Color.valueOf("6A5324");
            case REBUILDING:
            default: return Color.valueOf("623636");
        }
    }
}
