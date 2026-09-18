package com.bombcat.engine;

import java.util.ArrayList;
import java.util.List;

/** Engine-owned hand. Its mutable collection never leaves this class. */
public final class PlayerState {
    private final List<CardType> hand;

    PlayerState(List<CardType> hand) { this.hand = new ArrayList<>(List.copyOf(hand)); }
    void add(CardType card) { hand.add(card); }
    boolean remove(CardType card) { return hand.remove(card); }
    boolean has(CardType card) { return hand.contains(card); }
    int size() { return hand.size(); }
    List<CardType> snapshot() { return List.copyOf(hand); }
}
