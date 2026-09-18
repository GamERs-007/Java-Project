package com.bombcat.agent;

import com.bombcat.engine.Action;
import java.util.Objects;

/** An action and its explanation, computed together from the same observation. */
public record ActionDecision(Action action, String reason) {
    public ActionDecision {
        Objects.requireNonNull(action);
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Reason is required");
    }
}
