package com.bombcat.engine;

import java.util.*;

/** Deterministic multiplayer rules. Time advances only through advanceTime; painting cannot change it. */
public final class PartyGame {
    public static final long BOMB_DURATION_MILLIS = 15_000;
    public enum Controller { HUMAN, AI }
    public enum Status { CATNAP, DRAW_TWO, BOMB }
    public record Seat(int id, String name, int avatar, CatLook look, Controller controller, boolean alive,
                       int cardCount, Set<Status> statuses) {
        public Seat { statuses = Set.copyOf(statuses); }
    }
    public record Move(PartyCard card, int target) {
        public static Move draw() { return new Move(null, -1); }
        public static Move play(PartyCard card) { return new Move(card, -1); }
        public static Move endTurn() { return new Move(null, -2); }
        public boolean isEndTurn() { return card==null && target==-2; }
        public boolean isDraw() { return card==null && target==-1; }
    }
    public record View(int self, List<Seat> players, List<PartyCard> hand, int current, int next,
                       int direction, int deckSize, int bombsRemaining, int drawsLeft, int bombOwner, long bombMillis,
                       int passes, int winner, PartyCard prediction, int drawsTotal, int drawSource, int turnNumber, int actionsTaken, boolean turnEndsAfterBomb,
                       Set<Move> legalMoves, long revision) {
        public View { players = List.copyOf(players); hand = List.copyOf(hand); legalMoves = Set.copyOf(legalMoves); }
        public boolean over() { return winner >= 0; }
        public int actor() { return bombOwner >= 0 ? bombOwner : current; }
        public double bombRisk() { return deckSize == 0 ? 0 : 100.0 * bombsRemaining / deckSize; }
    }
    public record Event(String kind, int actor, int target, PartyCard card, String message, List<Integer> skipped, long revision) {
        public Event { skipped=List.copyOf(skipped); }
    }
    private static final class GamePlayer {
        final int id; final String name; final CatLook look; final Controller controller;
        final List<PartyCard> hand = new ArrayList<>();
        final EnumSet<Status> statuses = EnumSet.noneOf(Status.class);
        boolean alive = true;
        int drawTwoBy=-1;
        GamePlayer(int id, CatIdentity identity) { this.id = id; name = identity.name(); look = identity.look(); controller = id == 0 ? Controller.HUMAN : Controller.AI; }
    }
    private final List<GamePlayer> players = new ArrayList<>();
    private final List<PartyCard> deck = new ArrayList<>();
    private final Random random;
    private int current, direction = 1, drawsLeft = 1, bombOwner = -1, passes, winner = -1;
    private long bombMillis, revision;
    private PartyCard prediction, privateCard;
    private int privateActor=-1, privateTarget=-1, drawsTotal=1, drawSource=-1;
    private boolean turnEndsAfterBomb;
    private int actionsTaken;
    private final List<Integer> skipped=new ArrayList<>();
    private Event event;
    private int turns, explosions;

    public PartyGame(int count, long seed) {
        this(count, seed, CatIdentity.cast(count,seed,CatLook.DEFAULT));
    }
    public PartyGame(int count, long seed, List<CatIdentity> cast) {
        random = new Random(seed);
        var counts = PartyDeck.configuration(count);
        if(cast.size()!=count) throw new IllegalArgumentException("One identity per seat required");
        for (int i = 0; i < count; i++) { var p = new GamePlayer(i,cast.get(i)); p.hand.addAll(PartyDeck.STARTING_HAND); players.add(p); }
        counts.forEach((card, n) -> {
            int dealt=count*Collections.frequency(PartyDeck.STARTING_HAND,card);
            for(int i=0;i<n-dealt;i++)deck.add(card);
        });
        Collections.shuffle(deck, random);
        emit("START", 0, -1, null, "Draw at least one card before END TURN. Skip ends your turn without drawing. BombCat ends your round after the reaction.");
    }
    // Package-local deterministic scenarios, unavailable to AI or presentation.
    PartyGame(List<List<PartyCard>> hands, List<PartyCard> topFirst) {
        this(hands.size(), 0); deck.clear(); deck.addAll(topFirst);
        for (int i = 0; i < hands.size(); i++) { players.get(i).hand.clear(); players.get(i).hand.addAll(hands.get(i)); }
    }
    public View view(int self) {
        checkSeat(self);
        var seats = players.stream().map(p -> new Seat(p.id, p.name, p.id, p.look, p.controller, p.alive, p.hand.size(), p.statuses)).toList();
        return new View(self, seats, players.get(self).hand, current, next(current), direction, deck.size(), Collections.frequency(deck,PartyCard.BOMBCAT), drawsLeft,
                bombOwner, bombMillis, passes, winner, self == current ? prediction : null, drawsTotal, drawSource, turns, actionsTaken, turnEndsAfterBomb, legal(self), revision);
    }
    public Event event() { return event; }
    /** Only participants receive the drawn or stolen identity; never included in AI observations. */
    public PartyCard revealedCard(int viewer) {
        checkSeat(viewer);return viewer==privateActor || viewer==privateTarget ? privateCard : null;
    }
    public int turns() { return turns; }
    public int explosions() { return explosions; }
    private void checkSeat(int id) { if (id < 0 || id >= players.size()) throw new IllegalArgumentException("Unknown cat"); }
    private int next(int from) {
        int n = from;
        do { n = Math.floorMod(n + direction, players.size()); } while (!players.get(n).alive);
        return n;
    }
    private Set<Move> legal(int self) {
        if (winner >= 0 || !players.get(self).alive || self != (bombOwner >= 0 ? bombOwner : current)) return Set.of();
        Set<Move> moves = new LinkedHashSet<>();
        boolean requiredDraws=drawSource>=0 && drawsLeft>0;
        if (bombOwner < 0) {
            if(drawsLeft==0 && !requiredDraws)moves.add(Move.endTurn());
            if(!deck.isEmpty())moves.add(Move.draw());
        } else {
            var hand=players.get(self).hand;
            if(!hand.contains(PartyCard.KIT) && !hand.contains(PartyCard.PASS_BOMB) && !hand.contains(PartyCard.NINE_LIVES))
                moves.add(Move.endTurn());
        }
        for (var card : players.get(self).hand) {
            if (bombOwner >= 0) {
                if ((card == PartyCard.KIT || card == PartyCard.PASS_BOMB) && bombMillis > 0) moves.add(Move.play(card));
                continue;
            }
            if (requiredDraws || card == PartyCard.KIT || card == PartyCard.PASS_BOMB || card == PartyCard.NINE_LIVES || card == PartyCard.BOMBCAT) continue;
            if(card==PartyCard.REPOSITION && deck.size()<3)continue;
            if((card==PartyCard.PREDICT || card==PartyCard.PICK_PLAYER) && deck.isEmpty())continue;
            PartyCard effect = card;

            if (effect == PartyCard.DOUBLE_TROUBLE && players.get(next(current)).statuses.contains(Status.DRAW_TWO)) continue;
            if (card.targeted()) {
                for (var p : players) if (p.alive && p.id != self && (card != PartyCard.STEAL || !p.hand.isEmpty())) moves.add(new Move(card, p.id));
            } else moves.add(Move.play(card));
        }
        return Set.copyOf(moves);
    }
    public void apply(int self, Move move) { apply(self,move,-1); }
    /** Select by hidden position, or use -1 for a random AI choice. Validate before spending. */
    public void apply(int self, Move move, int hiddenIndex) {
        checkSeat(self);
        if (!legal(self).contains(move)) throw new IllegalStateException("That move is not legal now");
        if(move.card==PartyCard.STEAL && (hiddenIndex < -1 || hiddenIndex >= players.get(move.target).hand.size()))
            throw new IllegalArgumentException("Invalid hidden card slot");
        skipped.clear();privateCard=null;privateActor=privateTarget=-1;
        if(move.isEndTurn()) {
            if(bombOwner>=0) { advanceTime(bombMillis);return; }
            finishTurn();emit("END_TURN",self,current,null,players.get(self).name+" ended their turn.");return;
        }
        if (move.isDraw()) { draw(self, false); return; }
        if(bombOwner<0) {
            actionsTaken++;
        }
        var hand = players.get(self).hand;
        hand.remove(move.card);
        PartyCard effect = move.card;
        int target = move.target;
        if (effect == PartyCard.PASS_BOMB) {
            target = next(self); players.get(self).statuses.remove(Status.BOMB); bombOwner = target;
            players.get(target).statuses.add(Status.BOMB); passes++;
            // Passing ends the sender's turn immediately. The receiver owns the
            // next turn; resolving this bomb must never resume the sender.
            current=self;
            finishTurn();
        } else if (effect == PartyCard.KIT) {
            resolveBomb(true);
        } else {
            switch (effect) {
                case PREDICT -> prediction = deck.get(0);
                case CATNAP -> { target = self; skipped.add(self); finishTurn(); }
                case DOUBLE_TROUBLE -> { target = next(current); players.get(target).statuses.add(Status.DRAW_TWO); players.get(target).drawTwoBy=self; }
                case REPOSITION -> {
                    var top=deck.remove(0);
                    deck.add(1+random.nextInt(deck.size()-1),top);
                    prediction=null;
                }
                case REVERSE -> direction *= -1;
                case SHUFFLE -> { Collections.shuffle(deck, random); prediction = null; }
                case SWAP -> {
                    var other = players.get(target).hand; var copy = new ArrayList<>(hand);
                    hand.clear(); hand.addAll(other); other.clear(); other.addAll(copy);
                }
                case STEAL -> { var other = players.get(target).hand;
                    privateCard=other.remove(hiddenIndex<0?random.nextInt(other.size()):hiddenIndex);
                    privateActor=self;privateTarget=target;hand.add(privateCard); }
                case PICK_PLAYER -> { draw(target, true); return; }
                default -> throw new IllegalStateException("Unhandled card " + effect);
            }
        }
        emit(effect.name(), self, target, move.card,
                players.get(self).name + " used " + move.card.title
                        + (target >= 0 ? " → " + players.get(target).name : ""));
    }
    private void draw(int who, boolean forced) {
        PartyCard card = deck.remove(0); prediction = null;
        if (!forced) {
            actionsTaken++;
            drawsLeft=Math.max(0,drawsLeft-1);
        }
        if (card == PartyCard.BOMBCAT) {
            // A bomb consumes this draw, but cannot erase the remaining +2 obligation.
            turnEndsAfterBomb=!forced && !(drawSource>=0 && drawsLeft>0);
            bombOwner = who; bombMillis = BOMB_DURATION_MILLIS; passes = 0;
            players.get(who).statuses.add(Status.BOMB);
        } else {
            players.get(who).hand.add(card);
            privateCard=card;privateActor=who;privateTarget=who;
            // Safe draws leave DRAW and END TURN available to the same player.
        }
        // Safe draws are never placed in public events, including forced draws.
        emit(card == PartyCard.BOMBCAT ? "BOMB" : forced ? "PICK_PLAYER" : "DRAW", forced ? current : who,
                who, card == PartyCard.BOMBCAT ? card : null,
                players.get(who).name + (card == PartyCard.BOMBCAT ? " HAS BOMBCAT!" : forced ? " was pointed at. One card, please!" : " drew safely."));
    }
    /** Caller supplies elapsed milliseconds; deterministic at any render rate. */
    public void advanceTime(long millis) {
        if (millis < 0) throw new IllegalArgumentException("Negative time");
        if (bombOwner < 0 || winner >= 0) return;
        var emergencyHand=players.get(bombOwner).hand;
        boolean automaticSave=emergencyHand.contains(PartyCard.NINE_LIVES)
                && !emergencyHand.contains(PartyCard.KIT) && !emergencyHand.contains(PartyCard.PASS_BOMB);
        bombMillis = Math.max(0, bombMillis - millis);
        if (bombMillis > 0 && !automaticSave) return;
        skipped.clear();privateCard=null;privateActor=privateTarget=-1;
        int victim = bombOwner;
        boolean saved = players.get(victim).hand.remove(PartyCard.NINE_LIVES);
        resolveBomb(saved);
        emit(saved ? "NINE_LIVES" : "EXPLODE", victim, victim, saved ? PartyCard.NINE_LIVES : PartyCard.BOMBCAT,
                players.get(victim).name + (saved ? " spent their extra life!" : " went BOOM!"));
    }
    private void resolveBomb(boolean saved) {
        int victim = bombOwner; bombOwner = -1; bombMillis = 0;
        var p = players.get(victim); p.statuses.remove(Status.BOMB);
        if (saved) {
            // Defused bombs return below every remaining card.
            deck.add(PartyCard.BOMBCAT);
        } else {
            p.alive = false; p.hand.clear(); p.statuses.clear(); explosions++;
            if (players.stream().filter(cat -> cat.alive).count() == 1) winner = players.stream().filter(cat -> cat.alive).findFirst().orElseThrow().id;
        }
        prediction = null;
        if (winner < 0 && (turnEndsAfterBomb || !players.get(current).alive)) finishTurn();
        turnEndsAfterBomb=false;
    }
    private void finishTurn() {
        prediction = null; turns++;
        turnEndsAfterBomb=false;actionsTaken=0;
        current=next(current);

        var incoming=players.get(current);
        drawsTotal=incoming.statuses.remove(Status.DRAW_TWO)?2:1;
        drawsLeft=drawsTotal;drawSource=drawsTotal==2?incoming.drawTwoBy:-1;incoming.drawTwoBy=-1;
    }
    private void emit(String kind, int actor, int target, PartyCard card, String message) {
        event = new Event(kind, actor, target, card, message, skipped, ++revision);
    }
}
