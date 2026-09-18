package com.bombcat.simulation;

public record EvaluatedGame(AgentType firstAgent, AgentType secondAgent, int game,
                            long deckSeed, long firstAgentSeed, long secondAgentSeed,
                            MatchResult result) {}
