package com.bombcat.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** Owns hidden deck order; never passed to an agent. */
public final class Deck {
    private final ArrayDeque<CardType> cards;

    Deck(List<CardType> topFirst) { cards = new ArrayDeque<>(topFirst); }

    public static Deck shuffled(Random random) {
        Objects.requireNonNull(random);
        List<CardType> cards = new ArrayList<>();
        cards.addAll(Collections.nCopies(7, CardType.BOMBCAT));
        cards.addAll(Collections.nCopies(6, CardType.KIT));
        cards.addAll(Collections.nCopies(6, CardType.SKIP));
        cards.addAll(Collections.nCopies(9, CardType.PREDICT));
        Collections.shuffle(cards, random);
        // Original shuffleCards always prepends a Skip after shuffling 28 cards.
        cards.add(0, CardType.SKIP);
        return new Deck(cards);
    }

    CardType draw() { return cards.removeFirst(); }
    CardType peek() { return cards.getFirst(); }
    public int size() { return cards.size(); }
    public long count(CardType type) { return cards.stream().filter(c -> c == type).count(); }
}
