package com.bombcat.simulation;

import java.util.Locale;

public record SimulationReport(int gamesPlayed, long seed, int firstWins,
                               int secondWins, int draws, long totalTurns,
                               long totalCardsDrawn, int bombCatDeaths) {
    public double firstWinRate() { return 100.0 * firstWins / gamesPlayed; }
    public double secondWinRate() { return 100.0 * secondWins / gamesPlayed; }
    public double averageTurns() { return (double) totalTurns / gamesPlayed; }
    public double averageCardsDrawn() { return (double) totalCardsDrawn / gamesPlayed; }

    public String format() {
        return String.format(Locale.ROOT,
                "LegacyAgent vs LegacyAgent%nSeed: %d%nGames played: %d%n"
                + "FIRST wins: %d (%.2f%%)%nSECOND wins: %d (%.2f%%)%nDraws: %d%n"
                + "Average turns: %.4f%nAverage cards drawn: %.4f%nBombCat deaths: %d%n",
                seed, gamesPlayed, firstWins, firstWinRate(), secondWins, secondWinRate(),
                draws, averageTurns(), averageCardsDrawn(), bombCatDeaths);
    }
}
