package com.bombcat.simulation;

import com.bombcat.agent.ActionDecision;
import com.bombcat.engine.GameStateView;
import com.bombcat.engine.PlayerId;

/** Immutable pre-action observation and the decision that the engine accepted. */
public record PlayedDecision(PlayerId player, GameStateView view, ActionDecision decision, long latencyNanos) {}
