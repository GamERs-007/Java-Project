package com.bombcat.simulation;

import java.io.IOException;
import java.nio.file.Path;

public final class EvaluationMain {
    private EvaluationMain() {}

    public static void main(String[] args) throws IOException {
        if (args.length > 3) throw new IllegalArgumentException("Usage: [games-per-matchup] [seed] [output-directory]");
        int games = args.length > 0 ? Integer.parseInt(args[0]) : 10000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 20260915L;
        Path directory = Path.of(args.length > 2 ? args[2] : "results/strategic-baseline");
        EvaluationResult results = new Evaluator().run(games, seed);
        results.exportCsv(directory);
        System.out.print(results.summaryCsv());
        System.out.println("CSV files: " + directory.toAbsolutePath().normalize());
    }
}
