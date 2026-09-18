package com.bombcat.engine;

public enum PlayerId {
    FIRST, SECOND;

    public PlayerId opponent() { return this == FIRST ? SECOND : FIRST; }
}
