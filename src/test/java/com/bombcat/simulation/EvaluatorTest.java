package com.bombcat.simulation;

import com.bombcat.engine.GameEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class EvaluatorTest {
    @TempDir Path output;

    @Test void completeMatrixIsRepeatableWithPairedSeedsAndReplayableGames() {
        var evaluation = new Evaluator().run(100, 12345L);
        assertEquals(400, evaluation.games().size());
        assertEquals(evaluation, new Evaluator().run(100, 12345L));
        assertNotEquals(evaluation, new Evaluator().run(100, 54321L));
        for (int i = 0; i < 100; i++) {
            for (int matchup = 1; matchup < 4; matchup++) {
                assertEquals(evaluation.games().get(i).deckSeed(), evaluation.games().get(i + matchup * 100).deckSeed());
                assertEquals(evaluation.games().get(i).firstAgentSeed(), evaluation.games().get(i + matchup * 100).firstAgentSeed());
                assertEquals(evaluation.games().get(i).secondAgentSeed(), evaluation.games().get(i + matchup * 100).secondAgentSeed());
            }
        }
        var game = evaluation.games().get(150);
        assertEquals(game.result(), new MatchRunner().playDetailed(new GameEngine(new Random(game.deckSeed())),
                game.firstAgent().create(game.firstAgentSeed()), game.secondAgent().create(game.secondAgentSeed())));
    }

    @Test void legacyBaselineAndActionAccountingArePreserved() {
        var evaluation = new Evaluator().run(1000, 20260914L);
        var baseline = new Simulator().run(1000, 20260914L);
        var legacy = evaluation.games().subList(0, 1000);
        assertEquals(baseline.totalTurns(), legacy.stream().mapToLong(g -> g.result().state().completedTurns()).sum());
        assertEquals(baseline.totalCardsDrawn(), legacy.stream().mapToLong(g -> g.result().state().cardsDrawn()).sum());
        assertEquals(baseline.bombCatDeaths(), legacy.stream().mapToLong(g -> g.result().state().bombCatDeaths()).sum());
        for (var game : evaluation.games()) {
            var r = game.result();
            assertTrue(r.state().isGameOver());
            assertEquals(r.state().completedTurns(), r.state().cardsDrawn() + r.skipUses());
            assertTrue(r.skipUses() >= 0 && r.skipUses() <= 7);
            assertTrue(r.predictUses() >= 0 && r.predictUses() <= 9);
            assertEquals(r.state().winner().isPresent() ? 1 : 0, r.state().bombCatDeaths());
        }
    }

    @Test void csvExportsReconcileWithRawResultsAndAreLocaleIndependent() throws Exception {
        var evaluation = new Evaluator().run(100, 92L);
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            evaluation.exportCsv(output);
        } finally { Locale.setDefault(previous); }
        assertEquals(evaluation.summaryCsv(), Files.readString(output.resolve("summary.csv")));
        assertEquals(evaluation.gamesCsv(), Files.readString(output.resolve("games.csv")));
        assertEquals(401, Files.readAllLines(output.resolve("games.csv")).size());
        var rows = Files.readAllLines(output.resolve("summary.csv"));
        assertEquals(5, rows.size());
        for (int row = 1; row <= 4; row++) {
            String[] fields = rows.get(row).split(",");
            assertEquals(23, fields.length);
            long wins1 = Long.parseLong(fields[4]), wins2 = Long.parseLong(fields[5]);
            assertEquals(100, wins1 + wins2 + Long.parseLong(fields[6]));
            assertEquals(wins1 + wins2, Long.parseLong(fields[12]));
            assertEquals(wins2, Long.parseLong(fields[13]));
            assertEquals(wins1, Long.parseLong(fields[14]));
            assertEquals(wins1, Double.parseDouble(fields[7]), 0.0001); // 100 games: count = percent.
            var raw = evaluation.games().subList((row - 1) * 100, row * 100);
            assertEquals(raw.stream().mapToLong(g -> g.result().skipUses()).sum(), Long.parseLong(fields[15]));
            assertEquals(raw.stream().mapToLong(g -> g.result().predictUses()).sum(), Long.parseLong(fields[16]));
            assertEquals(raw.stream().mapToInt(g -> g.result().state().completedTurns()).average().orElseThrow(),
                    Double.parseDouble(fields[10]), 0.00005);
            assertEquals(raw.stream().mapToInt(g -> g.result().state().cardsDrawn()).average().orElseThrow(),
                    Double.parseDouble(fields[11]), 0.00005);
        }
    }

    @Test void cliWritesBothCsvFiles() throws Exception {
        EvaluationMain.main(new String[]{"2", "42", output.toString()});
        assertEquals(5, Files.readAllLines(output.resolve("summary.csv")).size());
        assertEquals(9, Files.readAllLines(output.resolve("games.csv")).size());
    }

    @Test void invalidCountsFailInsteadOfCreatingMisleadingResults() {
        assertThrows(IllegalArgumentException.class, () -> new Evaluator().run(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Evaluator().run(-1, 1));
    }
}
