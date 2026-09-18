package com.bombcat.ui;

import com.bombcat.engine.*;

/** Player-facing explanations shared by the centre stage and recent-action feed. */
final class PartyActionText {
    private PartyActionText() {}
    static String name(PartyGame.View view,int id) { return id==0?"YOU":view.players().get(id).name().toUpperCase(); }
    static String possessive(PartyGame.View view,int id) {return id==0?"YOUR":name(view,id)+"'S";}
    static int target(PartyGame.View view,int actor,PartyGame.Move move) {
        if(move.target()>=0)return move.target();
        if(move.card()==PartyCard.DOUBLE_TROUBLE)return view.next();
        if(move.card()==PartyCard.PASS_BOMB) {
            int n=actor;do {n=Math.floorMod(n+view.direction(),view.players().size());}while(!view.players().get(n).alive());return n;
        }
        return actor;
    }
    static String reason(PartyGame.View view,int actor,PartyGame.Move move) {
        int target=target(view,actor,move);String who=name(view,target);
        if(move.card()==null)return view.drawSource()>=0 && view.drawsLeft()>0
                ? name(view,view.drawSource())+" USED DOUBLE TROUBLE - "+name(view,actor)+" MUST DRAW 2"
                : "DRAW AGAIN IF YOU DARE. BOMBCAT ENDS YOUR ROUND.";
        return switch(move.card()) {
            case CATNAP -> possessive(view,actor)+" TURN ENDS NOW - NO DRAW";
            case DOUBLE_TROUBLE -> who+" MUST DRAW 2 ON THEIR NEXT TURN";
            case PICK_PLAYER -> who+" - DRAW NOW!";
            case SWAP -> "EXCHANGE ENTIRE HANDS WITH "+who;
            case STEAL -> "TAKE ONE HIDDEN CARD FROM "+who;
            case REPOSITION -> "MOVE THE TOP CARD INTO THE MIDDLE OF THE PILE";
            case REVERSE -> "REVERSE THE DIRECTION OF PLAY";
            case PREDICT -> "A PRIVATE PEEK AT THE NEXT CARD";
            case SHUFFLE -> "SHUFFLE THE DECK. CLEAR THE PEEK.";
            case PASS_BOMB -> "PASS THE BOMB TO "+who;
            case KIT -> "DEFUSE THE BOMB AND RETURN IT TO THE DECK";
            default -> move.card().description.toUpperCase();
        };
    }
    static String result(PartyGame.View before,PartyGame.View after,PartyGame.Move move,PartyGame.Event event,PartyCard reveal) {
        int actor=event.actor(),target=event.target();String who=name(before,actor);
        if(event.kind().equals("EXPLODE"))return who+" WENT BOOM - ELIMINATED";
        if(event.kind().equals("NINE_LIVES"))return who+" USED NINE LIVES - SAVED!"+(before.turnEndsAfterBomb()?" ROUND ENDED":"");
        if(move==null || move.isEndTurn())return event.message();
        if(move.card()==null || move.card()==PartyCard.PICK_PLAYER) {
            int drawn=move.card()==null?actor:move.target();
            return name(before,drawn)+(after.bombOwner()>=0?" DREW BOMBCAT!"+(after.turnEndsAfterBomb()?" ROUND WILL END":""):reveal!=null?" DREW "+reveal.title.toUpperCase():" DREW A CARD");
        }
        return switch(move.card()) {
            case STEAL -> actor==0?"YOU STOLE "+(reveal==null?"A CARD":reveal.title.toUpperCase())+" FROM "+name(before,target)
                    :target==0?who+" STOLE YOUR "+reveal.title.toUpperCase():who+" STOLE A CARD FROM "+name(before,target);
            case SWAP -> "HANDS SWAPPED! "+who+" / "+name(before,target);
            case CATNAP -> possessive(before,actor)+" TURN SKIPPED - TURN ENDED";
            case DOUBLE_TROUBLE -> name(before,target)+" MUST DRAW 2 - DOUBLE TROUBLE";
            case REPOSITION -> "TOP CARD BURIED - PREDICTIONS CLEARED";
            case KIT -> "DEFUSED! "+(before.turnEndsAfterBomb()?"ROUND ENDED":"BOMB RETURNED TO THE DECK");
            case PASS_BOMB -> possessive(before,actor)+" TURN ENDED - "+name(before,target)+" HAS THE BOMB";
            case REVERSE -> "DIRECTION REVERSED - NEXT: "+name(after,after.next());
            case SHUFFLE -> "DECK SHUFFLED - PREDICTIONS CLEARED";
            case PREDICT -> actor==0?"YOUR PEEK: "+after.prediction().title.toUpperCase():who+" PEEKED PRIVATELY";
            default -> event.message();
        };
    }
}
