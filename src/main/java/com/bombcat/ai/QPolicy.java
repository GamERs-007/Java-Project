package com.bombcat.ai;

import com.bombcat.engine.Action;
import com.bombcat.engine.VisibleGameState;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Set;

/** Immutable inference table. The trainer owns its separate mutable arrays. */
public final class QPolicy {
    static final int ACTIONS = Action.values().length;
    static final int SIZE = AIState.COUNT * ACTIONS;
    private static final String HEADER = "BOMBCAT_POLICY_V1," + AIState.ENCODING;
    private final double[] values;
    private final int[] visits;
    private final long episodes, seed;

    QPolicy(double[] values, int[] visits, long episodes, long seed) {
        if (values.length != SIZE || visits.length != SIZE) throw new IllegalArgumentException("Wrong table size");
        this.values = values.clone(); this.visits = visits.clone(); this.episodes = episodes; this.seed = seed;
    }
    public static QPolicy untrained() { return new QPolicy(new double[SIZE], new int[SIZE], 0, 0); }
    public long episodes() { return episodes; }
    public long seed() { return seed; }
    public Action choose(VisibleGameState view) { return best(values, AIState.from(view).index(), view.legalActions()); }
    static Action best(double[] values, int state, Set<Action> legal) {
        Action best = null; double score = Double.NEGATIVE_INFINITY;
        // Fixed enum order breaks exact ties, including unseen states, without a heuristic policy.
        for (Action action : Action.values()) if (legal.contains(action)) {
            double value = values[state * ACTIONS + action.ordinal()];
            if (best == null || value > score) { best = action; score = value; }
        }
        if (best == null) throw new IllegalStateException("No legal action on this turn");
        return best;
    }
    public boolean hasExperience(VisibleGameState view) {
        int offset = AIState.from(view).index() * ACTIONS;
        return view.legalActions().stream().anyMatch(a -> visits[offset + a.ordinal()] > 0);
    }
    public long learnedStates() {
        long count = 0;
        for (int s = 0; s < AIState.COUNT; s++) if (visits[s * ACTIONS] + visits[s * ACTIONS + 1] + visits[s * ACTIONS + 2] > 0) count++;
        return count;
    }
    public void save(Path file) throws IOException {
        Path absolute = file.toAbsolutePath(); Files.createDirectories(absolute.getParent());
        Path temp = Files.createTempFile(absolute.getParent(), "policy-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(HEADER + "\n" + episodes + "," + seed + "\nstate,draw,skip,predict,draw_visits,skip_visits,predict_visits\n");
                for (int s = 0; s < AIState.COUNT; s++) {
                    int i = s * ACTIONS;
                    if (visits[i] + visits[i + 1] + visits[i + 2] == 0) continue;
                    writer.write(s + "," + values[i] + "," + values[i + 1] + "," + values[i + 2]
                            + "," + visits[i] + "," + visits[i + 1] + "," + visits[i + 2] + "\n");
                }
            }
            Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }
    public static QPolicy load(Path file) throws IOException {
        try (InputStream stream = Files.newInputStream(file)) { return load(stream); }
    }
    public static QPolicy load(InputStream stream) throws IOException {
        if (stream == null) throw new IOException("The saved AI Cat policy is missing. Rebuild the game with its policy resource.");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            if (!HEADER.equals(reader.readLine())) throw new IOException("Unsupported AI Cat policy format");
            String[] metadata = reader.readLine().split(",");
            if (metadata.length != 2) throw new IOException("Invalid policy metadata");
            long episodes = Long.parseLong(metadata[0]), seed = Long.parseLong(metadata[1]);
            if (episodes <= 0) throw new IOException("AI Cat needs a trained policy");
            if (!"state,draw,skip,predict,draw_visits,skip_visits,predict_visits".equals(reader.readLine())) throw new IOException("Invalid policy columns");
            double[] values = new double[SIZE]; int[] visits = new int[SIZE]; boolean[] seen = new boolean[AIState.COUNT];
            String line; int rows = 0;
            while ((line = reader.readLine()) != null) {
                String[] cells = line.split(",", -1); if (cells.length != 7) throw new IOException("Invalid policy row");
                int state = Integer.parseInt(cells[0]);
                if (state < 0 || state >= AIState.COUNT || seen[state]) throw new IOException("Invalid or duplicate policy state");
                seen[state] = true; rows++;
                for (int a = 0; a < ACTIONS; a++) {
                    double value = Double.parseDouble(cells[a + 1]); int n = Integer.parseInt(cells[a + 4]);
                    if (!Double.isFinite(value) || Math.abs(value) > 1.000001 || n < 0) throw new IOException("Invalid learned value");
                    values[state * ACTIONS + a] = value; visits[state * ACTIONS + a] = n;
                }
            }
            if (rows == 0) throw new IOException("AI Cat policy is empty");
            return new QPolicy(values, visits, episodes, seed);
        } catch (NumberFormatException | NullPointerException e) { throw new IOException("Damaged AI Cat policy", e); }
    }
}
