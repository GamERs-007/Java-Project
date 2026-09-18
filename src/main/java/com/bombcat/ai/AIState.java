package com.bombcat.ai;

import com.bombcat.engine.CardType;
import com.bombcat.engine.VisibleGameState;

/** A small, lossy encoding of public risk, own resources and a paid prediction. */
public record AIState(int deckBand, int riskBand, int kits, int skips, int predicts, int prediction) {
    public static final int COUNT = 10 * 6 * 4 * 4 * 4 * 5;
    public static final String ENCODING = "deck10-risk6-hand4x4x4-peek5-v1";

    public static AIState from(VisibleGameState view) {
        int remaining = view.remainingCards();
        int deck = remaining <= 5 ? Math.max(0, remaining - 1) : Math.min(9, 5 + (remaining - 6) / 5);
        double risk = remaining == 0 ? 0 : (double) view.remainingBombCats() / remaining;
        int band = risk == 0 ? 0 : risk < .15 ? 1 : risk < .25 ? 2 : risk < .4 ? 3 : risk < .65 ? 4 : 5;
        int kit = 0, skip = 0, predict = 0;
        for (CardType card : view.ownHand()) switch (card) {
            case KIT -> kit++; case SKIP -> skip++; case PREDICT -> predict++; default -> { }
        }
        int peek = view.predictedCard().map(card -> switch (card) {
            case BOMBCAT -> 1; case KIT -> 2; case SKIP -> 3; case PREDICT -> 4;
        }).orElse(0);
        return new AIState(deck, band, Math.min(3, kit), Math.min(3, skip), Math.min(3, predict), peek);
    }
    public int index() {
        return (((((deckBand * 6) + riskBand) * 4 + kits) * 4 + skips) * 4 + predicts) * 5 + prediction;
    }
}
