package com.bombcat.simulation;

import com.bombcat.agent.Agent;
import com.bombcat.agent.LegacyAgent;
import com.bombcat.agent.StrategicAgent;
import java.util.Random;

public enum AgentType {
    LEGACY, STRATEGIC;

    public Agent create(long seed) {
        return this == LEGACY ? new LegacyAgent(new Random(seed)) : new StrategicAgent();
    }
}
