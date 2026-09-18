package com.bombcat.engine;

/** Party rules deliberately keep the original duel's policy vocabulary intact. */
public enum PartyCard {
    BOMBCAT("BombCat", "Fifteen seconds to react. Use Kit or Pass the Bomb!"),
    KIT("Kit", "During a bomb countdown: defuse it and put it at the bottom of the deck."),
    PREDICT("Predict", "Privately peek at the next card. Then keep playing or drawing."),
    CATNAP("Catnap", "Skip your own turn. Playing this card immediately ends your turn without drawing."),
    PASS_BOMB("Pass the Bomb", "Pass to the next living cat and immediately end your turn. No pass limit; remaining time carries over."),
    SWAP("Swap", "Choose another player and exchange your entire hands."),
    STEAL("Steal", "Choose a living opponent, then pick one face-down card to steal."),
    REVERSE("Reverse", "Reverse the direction of play. The table arrows reverse too."),
    DOUBLE_TROUBLE("Double Trouble", "The next cat must draw two cards before playing or ending their turn."),
    SHUFFLE("Shuffle Chaos", "Shuffle the draw pile and erase all predictions."),
    PICK_PLAYER("You, Draw Now!", "Choose another living player. They immediately draw one card."),
    NINE_LIVES("Nine Lives", "Automatically plays when you have no Kit or Pass to save you. Also saves you at zero. The bomb returns."),
    REPOSITION("Bury the Top", "Move the top card face-down into a random position inside the draw pile.");

    public final String title, description;
    PartyCard(String title, String description) { this.title = title; this.description = description; }
    public boolean targeted() { return this == SWAP || this == STEAL || this == PICK_PLAYER; }
    public String detail() {
        return switch(this) {
            case BOMBCAT -> "Drawing BombCat ends your round after the reaction, even if saved or passed. At zero, Nine Lives saves you; otherwise you are eliminated.";
            case KIT, NINE_LIVES -> "Consume this card. Return the bomb at the bottom of the draw pile. A round ended by drawing BombCat cannot resume.";
            case PASS_BOMB -> "Each pass uses one Pass card and keeps the remaining countdown. Follow the current direction and skip eliminated cats. No passing after zero.";
            case SWAP -> "Spend Swap first. Only the remaining hands change owners; outfits, identities and turn positions stay put.";
            case STEAL -> "The target must have a card. Choose by position only. Reveal the chosen card; all remaining cards stay hidden.";
            case CATNAP -> "Ends your current turn immediately. Cannot be played during a bomb countdown or before required Draw Two draws.";
            case DOUBLE_TROUBLE -> "Complete both draws. Defusing the first BombCat still requires the second draw. Pass the Bomb ends your turn immediately.";
            case REVERSE -> "Changes who is next in Party. Left out of Solo because two cats have only one opponent.";
            case PICK_PLAYER -> "The opponent draws once. After their bomb reaction, your turn resumes unless they use Pass the Bomb, which moves play to the bomb receiver.";
            case PREDICT -> "Only you see the peek. Drawing, shuffling or returning a bomb clears it. Continue playing or drawing, or End Turn.";
            case SHUFFLE -> "No one learns the new order. BombCats can be anywhere in the shuffled pile.";
            case REPOSITION -> "Needs at least three cards in the pile. The top card moves below the top and above the bottom. Other cards keep their order. No reveal; all predictions clear.";
        };
    }
}
