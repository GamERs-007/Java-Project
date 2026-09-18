package com.bombcat.ai;

import com.bombcat.agent.Agent;
import com.bombcat.engine.Action;
import com.bombcat.engine.VisibleGameState;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** AI Cat uses saved Q-values. No exploration or learning occurs during a game. */
public final class BombCatAI implements Agent {
    private final QPolicy policy;
    public BombCatAI(QPolicy policy) { this.policy = Objects.requireNonNull(policy); }
    @Override public Action chooseAction(VisibleGameState state) { return policy.choose(state); }
    /** Party decisions use public hand counts and the actor's own cards/peek only. */
    public static com.bombcat.engine.PartyGame.Move choosePartyAction(com.bombcat.engine.PartyGame.View view, java.util.Random random) {
        var legal = view.legalMoves().stream().sorted(java.util.Comparator
                .comparingInt((com.bombcat.engine.PartyGame.Move m) -> m.card() == null ? -1 : m.card().ordinal())
                .thenComparingInt(com.bombcat.engine.PartyGame.Move::target)).toList();
        if (legal.isEmpty()) return null;
        var end=com.bombcat.engine.PartyGame.Move.endTurn();
        var draw=com.bombcat.engine.PartyGame.Move.draw();
        if (view.bombOwner() >= 0) {
            var pass=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.PASS_BOMB);
            return legal.contains(pass)?pass:legal.get(0);
        }
        // Keep the requested quick turns: stop once required draws are complete.
        if(legal.contains(end))return end;
        boolean knownBomb=view.prediction()==com.bombcat.engine.PartyCard.BOMBCAT;
        if(knownBomb) {
            var bury=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.REPOSITION);
            if(legal.contains(bury))return bury;
            var pointed=strongestTarget(view,legal,com.bombcat.engine.PartyCard.PICK_PLAYER,random);
            if(pointed!=null)return pointed;
            var skip=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.CATNAP);
            if(legal.contains(skip))return skip;
            var shuffle=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.SHUFFLE);
            if(legal.contains(shuffle))return shuffle;
        }
        // Compare against the complete current hand, including the Swap being spent.
        // Equal or smaller hands are never allowed back into a random fallback.
        var swaps=legal.stream().filter(m->m.card()==com.bombcat.engine.PartyCard.SWAP
                && view.players().get(m.target()).cardCount()>view.hand().size()).toList();
        var swap=strongestTarget(view,swaps,com.bombcat.engine.PartyCard.SWAP,random);
        if(swap!=null)return swap;
        // A known safe top card is useful: do not shuffle, bury, or give it away.
        if(view.prediction()!=null && !knownBomb && legal.contains(draw))return draw;
        var steal=strongestTarget(view,legal,com.bombcat.engine.PartyCard.STEAL,random);
        if(steal!=null)return steal;
        boolean protectedHand=view.hand().contains(com.bombcat.engine.PartyCard.KIT)
                || view.hand().contains(com.bombcat.engine.PartyCard.PASS_BOMB)
                || view.hand().contains(com.bombcat.engine.PartyCard.NINE_LIVES);
        var peek=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.PREDICT);
        if(view.prediction()==null && view.bombRisk()>=15 && legal.contains(peek))return peek;
        var skip=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.CATNAP);
        if(!protectedHand && view.bombRisk()>=25 && legal.contains(skip))return skip;
        var attack=com.bombcat.engine.PartyGame.Move.play(com.bombcat.engine.PartyCard.DOUBLE_TROUBLE);
        if(legal.contains(attack))return attack;
        var pointed=strongestTarget(view,legal,com.bombcat.engine.PartyCard.PICK_PLAYER,random);
        if(view.bombRisk()>=25 && pointed!=null)return pointed;
        if(legal.contains(draw))return draw;
        // No legal draw: preserve the no-bad-swap rule even for empty-deck scenarios.
        return legal.stream().filter(m->m.card()!=com.bombcat.engine.PartyCard.SWAP).findFirst().orElse(null);
    }
    private static com.bombcat.engine.PartyGame.Move strongestTarget(
            com.bombcat.engine.PartyGame.View view,java.util.List<com.bombcat.engine.PartyGame.Move> moves,
            com.bombcat.engine.PartyCard card,java.util.Random random) {
        var targets=moves.stream().filter(m->m.card()==card && m.target()>=0).toList();
        int most=targets.stream().mapToInt(m->view.players().get(m.target()).cardCount()).max().orElse(-1);
        var best=targets.stream().filter(m->view.players().get(m.target()).cardCount()==most).toList();
        return best.isEmpty()?null:best.get(random.nextInt(best.size()));
    }
    public long trainingEpisodes() { return policy.episodes(); }
    public static BombCatAI loadDefault() throws IOException {
        Path local = Path.of("training", "bombcat-policy.csv");
        QPolicy policy = Files.isRegularFile(local) ? QPolicy.load(local)
                : QPolicy.load(BombCatAI.class.getResourceAsStream("/ai/bombcat-policy.csv"));
        return new BombCatAI(policy);
    }
}
