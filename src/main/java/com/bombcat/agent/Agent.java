package com.bombcat.agent;

import com.bombcat.engine.Action;
import com.bombcat.engine.VisibleGameState;

@FunctionalInterface
public interface Agent {
    Action chooseAction(VisibleGameState state);

    default ActionDecision chooseDecision(VisibleGameState state) {
        return new ActionDecision(chooseAction(state), "Action selected by the existing agent policy.");
    }
}
