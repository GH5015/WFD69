package io.github.some_example_name.screens;

import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.DraftPick;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.TradeOffer;

import java.util.List;

/** Um dos lados da proposta: o que o usuário oferece ou o que ele recebe. */
final class TradeSide {
    final TradeOffer offer;
    final boolean user;

    TradeSide(TradeOffer offer, boolean user) {
        this.offer = offer;
        this.user = user;
    }

    TradeSide opposite() { return new TradeSide(offer, !user); }

    /** Clube que cede estes ativos. */
    Club club() { return user ? offer.getUserClub() : offer.getTargetClub(); }
    Club receiver() { return opposite().club(); }
    List<Player> players() { return user ? offer.getUserPlayers() : offer.getTargetPlayers(); }
    List<DraftPick> picks() { return user ? offer.getUserPicks() : offer.getTargetPicks(); }
    int assetCount() { return players().size() + picks().size(); }

    void add(Player player) {
        if (user) offer.addPlayerToGive(player);
        else offer.addPlayerToReceive(player);
    }

    void add(DraftPick pick) {
        if (user) offer.addPickToGive(pick);
        else offer.addPickToReceive(pick);
    }

    void remove(Player player) {
        if (user) offer.removePlayerToGive(player);
        else offer.removePlayerToReceive(player);
    }

    void remove(DraftPick pick) {
        if (user) offer.removePickToGive(pick);
        else offer.removePickToReceive(pick);
    }
}
