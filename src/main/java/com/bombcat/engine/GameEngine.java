package com.bombcat.engine;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/** Rules only. Agents and terminal code never enter this class. */
public final class GameEngine {
    private final Random random;
    private final EnumMap<PlayerId, PlayerState> players = new EnumMap<>(PlayerId.class);
    private Deck deck;
    private PlayerId currentPlayer;
    private GameStatus status;
    private PlayerId winner;
    private CardType prediction;
    private int completedTurns;
    private int cardsDrawn;
    private int bombCatDeaths;

    public GameEngine() { this(new Random()); }
    public GameEngine(Random random) {
        this.random = Objects.requireNonNull(random);
        reset();
    }

    // Package-private fixture seam: never exposed through the agent API.
    GameEngine(List<CardType> topFirst, List<CardType> firstHand,
               List<CardType> secondHand, PlayerId firstToAct) {
        random = new Random(0);
        initialize(new Deck(topFirst), firstHand, secondHand, firstToAct);
    }

    public void reset() {
        initialize(Deck.shuffled(random), List.of(CardType.KIT),
                List.of(CardType.KIT), PlayerId.FIRST);
    }

    private void initialize(Deck newDeck, List<CardType> firstHand,
                            List<CardType> secondHand, PlayerId firstToAct) {
        if (newDeck.size() == 0) throw new IllegalArgumentException("Starting deck is empty");
        deck = newDeck;
        players.put(PlayerId.FIRST, new PlayerState(firstHand));
        players.put(PlayerId.SECOND, new PlayerState(secondHand));
        currentPlayer = Objects.requireNonNull(firstToAct);
        status = GameStatus.IN_PROGRESS;
        winner = null;
        prediction = null;
        completedTurns = cardsDrawn = bombCatDeaths = 0;
    }

    public GameState getState() {
        return new GameState(currentPlayer, status, getWinner(), deck.size(),
                completedTurns, cardsDrawn, bombCatDeaths);
    }

    public GameStateView getView(PlayerId player) {
        Objects.requireNonNull(player);
        return new GameStateView(player, currentPlayer, players.get(player).snapshot(),
                players.get(player.opponent()).size(), deck.size(),
                deck.count(CardType.BOMBCAT),
                player == currentPlayer ? Optional.ofNullable(prediction) : Optional.empty(),
                getLegalActions(player), status, getWinner(), completedTurns);
    }

    public Set<Action> getLegalActions(PlayerId player) {
        Objects.requireNonNull(player);
        if (isGameOver() || player != currentPlayer) return Set.of();
        EnumSet<Action> actions = EnumSet.of(Action.DRAW);
        if (players.get(player).has(CardType.SKIP)) actions.add(Action.USE_SKIP);
        if (players.get(player).has(CardType.PREDICT)) actions.add(Action.USE_PREDICT);
        return Set.copyOf(actions);
    }

    public void apply(PlayerId player, Action action) {
        Objects.requireNonNull(action);
        switch (action) {
            case DRAW -> drawCard(player);
            case USE_SKIP -> useSkip(player);
            case USE_PREDICT -> usePredict(player);
        }
    }

    public CardType drawCard(PlayerId player) {
        requireLegal(player, Action.DRAW);
        PlayerState hand = players.get(player);
        CardType card = deck.draw();
        hand.add(card);
        cardsDrawn++;
        if (card == CardType.BOMBCAT) {
            if (hand.remove(CardType.KIT)) {
                hand.remove(CardType.BOMBCAT);
            } else {
                status = GameStatus.WON;
                winner = player.opponent();
                bombCatDeaths++;
            }
        }
        // Approved repair: this also applies to computer draws following Predict.
        if (!isGameOver() && deck.size() == 0) status = GameStatus.DRAW;
        finishTurn();
        return card;
    }

    public void useSkip(PlayerId player) {
        requireLegal(player, Action.USE_SKIP);
        players.get(player).remove(CardType.SKIP);
        finishTurn();
    }

    /** The result is delivered only through the acting participant's next view. */
    public void usePredict(PlayerId player) {
        requireLegal(player, Action.USE_PREDICT);
        players.get(player).remove(CardType.PREDICT);
        prediction = deck.peek();
    }

    public boolean isGameOver() { return status != GameStatus.IN_PROGRESS; }
    public Optional<PlayerId> getWinner() { return Optional.ofNullable(winner); }

    private void requireLegal(PlayerId player, Action action) {
        if (!getLegalActions(player).contains(action)) {
            throw new IllegalStateException("Illegal action " + action + " for " + player);
        }
    }

    private void finishTurn() {
        prediction = null;
        completedTurns++;
        if (!isGameOver()) currentPlayer = currentPlayer.opponent();
    }
}
