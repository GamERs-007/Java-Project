package com.bombcat.engine;

import java.util.*;

/** Total card counts, including the identical two-card starting hands. */
public final class PartyDeck {
    public static final List<PartyCard> STARTING_HAND=List.of(PartyCard.KIT,PartyCard.CATNAP);
    private PartyDeck() {}
    public static Map<PartyCard, Integer> configuration(int seats) {
        if (seats < 2 || seats > 5) throw new IllegalArgumentException("Choose 2–5 cats");
        var counts = new EnumMap<PartyCard, Integer>(PartyCard.class);
        counts.put(PartyCard.KIT, seats + 1);
        counts.put(PartyCard.NINE_LIVES, 1);
        counts.put(PartyCard.PASS_BOMB, seats + 1);
        counts.put(PartyCard.PREDICT, seats * 2);
        for (var card : List.of(PartyCard.CATNAP, PartyCard.SWAP, PartyCard.STEAL,
                PartyCard.REVERSE, PartyCard.DOUBLE_TROUBLE, PartyCard.SHUFFLE, PartyCard.PICK_PLAYER))
            counts.put(card, seats);
        counts.put(PartyCard.REPOSITION, seats - 1);
        // Reversing a two-seat table has no effect, so it is absent from Solo.
        if (seats == 2) counts.put(PartyCard.REVERSE, 0);
        // Keep the existing mix of effects while shrinking the draw pile to ten cards per cat.
        // Starting hands are added separately and never change the opening 20% bomb risk.
        var weights=new EnumMap<>(counts);
        for(var card:STARTING_HAND)weights.merge(card,-seats,Integer::sum);
        int safeInPile=seats*8;
        int totalWeight=weights.values().stream().mapToInt(Integer::intValue).sum();
        weights.forEach((card,weight)->counts.put(card,weight==0?0:Math.max(1,weight*safeInPile/totalWeight)));
        int allocated=counts.values().stream().mapToInt(Integer::intValue).sum();
        for(int i=allocated;i<safeInPile;i++) {
            var card=weights.entrySet().stream().filter(e->e.getValue()>0)
                    .max(Comparator.comparingInt(e->e.getValue()*safeInPile-counts.get(e.getKey())*totalWeight))
                    .orElseThrow().getKey();
            counts.merge(card,1,Integer::sum);
        }
        for(var card:STARTING_HAND)counts.merge(card,seats,Integer::sum);
        counts.put(PartyCard.BOMBCAT,seats*2);
        return Collections.unmodifiableMap(counts);
    }
}
