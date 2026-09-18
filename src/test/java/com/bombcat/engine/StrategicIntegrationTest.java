package com.bombcat.engine;

import com.bombcat.agent.StrategicAgent;
import com.bombcat.simulation.MatchRunner;
import org.junit.jupiter.api.Test;
import java.util.List;
import static com.bombcat.engine.CardType.*;
import static com.bombcat.engine.PlayerId.*;
import static org.junit.jupiter.api.Assertions.*;

class StrategicIntegrationTest {
    @Test void hiddenDeckAndOpponentHandCannotInfluenceDecisionUntilPredict() {
        GameEngine a = new GameEngine(List.of(BOMBCAT, KIT, SKIP), List.of(PREDICT, SKIP), List.of(KIT), FIRST);
        GameEngine b = new GameEngine(List.of(SKIP, BOMBCAT, KIT), List.of(PREDICT, SKIP), List.of(PREDICT), FIRST);
        StrategicAgent agent = new StrategicAgent();
        assertEquals(a.getView(FIRST), b.getView(FIRST));
        assertEquals(agent.chooseDecision(a.getView(FIRST)), agent.chooseDecision(b.getView(FIRST)));
        a.apply(FIRST, agent.chooseAction(a.getView(FIRST)));
        b.apply(FIRST, agent.chooseAction(b.getView(FIRST)));
        assertEquals(Action.USE_SKIP, agent.chooseAction(a.getView(FIRST)));
        assertEquals(Action.DRAW, agent.chooseAction(b.getView(FIRST)));
    }

    @Test void actualActionCountsMatchKnownTranscriptIncludingPredictionAndDeath() {
        GameEngine engine = new GameEngine(List.of(BOMBCAT, KIT), List.of(PREDICT, SKIP), List.of(), FIRST);
        var result = new MatchRunner().playDetailed(engine, new StrategicAgent(), state -> Action.DRAW);
        assertEquals(FIRST, result.state().winner().orElseThrow());
        assertEquals(2, result.state().completedTurns());
        assertEquals(1, result.state().cardsDrawn());
        assertEquals(1, result.state().bombCatDeaths());
        assertEquals(1, result.firstSkipUses());
        assertEquals(1, result.firstPredictUses());
        assertEquals(0, result.secondSkipUses());
        assertEquals(0, result.secondPredictUses());
    }
}
