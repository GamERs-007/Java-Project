package com.bombcat.ui;

/** Presentation cues only. A future local audio player can replace SILENT without touching rules. */
@FunctionalInterface
interface SoundHooks {
    enum Cue { HOVER, CLICK, DRAW, SKIP, PREDICT, BOMB_REVEAL, KIT, EXPLOSION, WIN, LOSS }
    SoundHooks SILENT = cue -> {};
    void play(Cue cue);
    default void emit(Cue cue) {
        try { play(cue); } catch (RuntimeException ignored) { /* A missing sound must never interrupt a round. */ }
    }
}
