package io.github.some_example_name.screens;

import io.github.some_example_name.model.Money;
import com.badlogic.gdx.scenes.scene2d.Stage;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.FreeAgencyService;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeOffer;
import io.github.some_example_name.utils.MomentDialog;
import io.github.some_example_name.utils.StyleFactory;

import java.util.List;
import java.util.Locale;

/** Textos e números dos anúncios da carreira. Tudo já aconteceu quando são exibidos. */
public final class Moments {
    /** A partir daqui a chegada é tratada como contratação de peso. */
    private static final int STAR_OVERALL = 86;

    private Moments() { }

    /** Anuncia, uma após a outra, as contratações aceitas desde a última visita. */
    public static void showPendingSignings(Stage stage, Main game, Club club) {
        FreeAgencyService.Offer offer = game.pollPendingSigning();
        while (offer != null && offer.getPlayer().getCurrentClub() != club) offer = game.pollPendingSigning();
        if (offer == null) return;
        signing(stage, game, club, offer, () -> showPendingSignings(stage, game, club));
    }

    private static void signing(Stage stage, Main game, Club club, FreeAgencyService.Offer offer, Runnable onClosed) {
        Player player = offer.getPlayer();
        boolean star = player.getOverall() >= STAR_OVERALL;
        contract(game, "FREE AGENCY  •  NEGOCIAÇÃO CONCLUÍDA", star ? "CONTRATAÇÃO DE PESO" : "REFORÇO CONFIRMADO",
            club, player, offer.getAnnualSalary(), offer.getYears())
            .stamp("ASSINADO", StyleFactory.SUCCESS).celebrate(star).onClosed(onClosed).show(stage);
    }

    public static void renewal(Stage stage, Main game, Club club, Player player, long annualSalary, int years) {
        contract(game, "CONTRATOS  •  " + club.getName().toUpperCase(Locale.ROOT), "ELE FICA",
            club, player, annualSalary, years)
            .stamp("RENOVADO", StyleFactory.SUCCESS).celebrate(player.getOverall() >= STAR_OVERALL).show(stage);
    }

    public static void trade(Stage stage, Main game, TradeOffer offer, Runnable onClosed) {
        Club partner = offer.getTargetClub();
        List<Player> arriving = offer.getTargetPlayers();
        Player best = best(arriving);
        String name = best != null ? best.getName()
            : offer.getTargetPicks().isEmpty() ? partner.getName() : pickName(offer.getTargetPicks().get(0));
        String detail = (best != null ? best.getPosition() + "  •  " + best.getAge() + " anos  •  " : "")
            + "vindo de " + partner.getName();
        MomentDialog moment = new MomentDialog(game, "MERCADO DA WFL  •  TROCA OFICIALIZADA", "TROCA CONCLUÍDA")
            .subject(offer.getUserClub(), name, detail).face(best, offer.getUserClub());
        if (best != null) moment.stat("OVERALL", best.getOverall(), StyleFactory.SOFT_YELLOW);
        moment.stat("CHEGAM", offer.getTargetAssetCount(), StyleFactory.SUCCESS)
            .stat("SAEM", offer.getUserAssetCount(), StyleFactory.WARNING)
            .stamp("FECHADO", StyleFactory.GOLD)
            .celebrate(best != null && best.getOverall() >= STAR_OVERALL)
            .onClosed(onClosed).show(stage);
    }

    public static void draft(Stage stage, Main game, Club club, Player player, int overallPick, int bigBoardRank,
                      String value, Runnable onClosed) {
        new MomentDialog(game, "WFL DRAFT " + (game.league.getCurrentSeason() + 1) + "  •  " + club.getName().toUpperCase(Locale.ROOT),
            "COM A ESCOLHA Nº " + overallPick + "…")
            .subject(club, player.getName(), player.getPrimaryPosition() + "  •  " + player.getNationality()
                + "  •  " + player.getAge() + " anos")
            .face(player, club)
            .stat("ESCOLHA", overallPick, StyleFactory.SOFT_YELLOW)
            .stat("BIG BOARD", bigBoardRank, StyleFactory.TEXT_PRIMARY)
            .stat("AVALIAÇÃO", value, StyleFactory.SUCCESS)
            .stamp("DRAFTADO", StyleFactory.GOLD)
            .celebrate(overallPick <= 5).onClosed(onClosed).show(stage);
    }

    private static MomentDialog contract(Main game, String eyebrow, String title, Club club, Player player,
                                         long annualSalary, int years) {
        return new MomentDialog(game, eyebrow, title)
            .subject(club, player.getName(), player.getPosition() + "  •  " + player.getAge() + " anos  •  "
                + club.getName())
            .face(player, club)
            .stat("OVERALL", player.getOverall(), StyleFactory.SOFT_YELLOW)
            .stat("SALÁRIO ANUAL", money(annualSalary), StyleFactory.TEXT_PRIMARY)
            .stat("VÍNCULO", years + (years == 1 ? " ano" : " anos"), StyleFactory.TEXT_PRIMARY);
    }

    private static Player best(List<Player> players) {
        Player best = null;
        for (Player player : players) if (best == null || player.getOverall() > best.getOverall()) best = player;
        return best;
    }

    private static String pickName(DraftPick pick) {
        return "Pick " + pick.getYear() + "  •  " + pick.getRound() + "ª rodada";
    }

    private static String money(long amount) { return Money.format(amount); }
}
