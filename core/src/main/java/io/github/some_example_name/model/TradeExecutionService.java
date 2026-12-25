package io.github.some_example_name.model;

import java.util.ArrayList;

/** Execução compartilhada por propostas enviadas e recebidas. */
public final class TradeExecutionService {
    private TradeExecutionService() { }

    /** Proposta recebida: os dois clubes escolhem de novo a melhor formação. */
    public static boolean execute(League league, TradeOffer offer) {
        if (!transfer(league, offer)) return false;
        offer.getUserClub().autoSelectBestFormationAndXI();
        offer.getTargetClub().autoSelectBestFormationAndXI();
        return true;
    }

    /** Troca montada pelo usuário: cada clube mantém sua formação e só repõe os titulares. */
    public static boolean executeKeepingFormation(League league, TradeOffer offer) {
        if (!transfer(league, offer)) return false;
        for (Club club : new Club[] {offer.getUserClub(), offer.getTargetClub()}) {
            if (club.getFormation() == null) club.setFormation(Formation.F_433);
            club.autoSelectXI();
            ClubNeedEvaluator.refreshTeamPhase(league, club, true);
        }
        return true;
    }

    /** Valida, registra no histórico e move os ativos dos dois lados; não mexe em escalações. */
    static boolean transfer(League league, TradeOffer offer) {
        TradeRulesValidator.ValidationResult validation =
            TradeRulesValidator.validateRules(offer, league);
        if (!validation.isValid) return false;

        Club userClub = offer.getUserClub();
        Club targetClub = offer.getTargetClub();
        league.recordTrade(TradeRecord.fromOffer(offer, league));

        for (Player player : new ArrayList<>(offer.getUserPlayers())) {
            player.transferTo(targetClub);
        }
        for (Player player : new ArrayList<>(offer.getTargetPlayers())) {
            player.transferTo(userClub);
        }
        for (DraftPick pick : new ArrayList<>(offer.getUserPicks())) {
            transferPick(pick, userClub, targetClub);
        }
        for (DraftPick pick : new ArrayList<>(offer.getTargetPicks())) {
            transferPick(pick, targetClub, userClub);
        }
        return true;
    }

    private static void transferPick(DraftPick pick, Club from, Club to) {
        from.getDraftPicks().remove(pick);
        if (!to.getDraftPicks().contains(pick)) to.getDraftPicks().add(pick);
        pick.setCurrentOwner(to);
    }
}
