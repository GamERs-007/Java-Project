package com.bombcat.ai;

import com.bombcat.agent.Agent;
import com.bombcat.engine.Action;
import com.bombcat.engine.GameEngine;
import com.bombcat.engine.PlayerId;
import com.bombcat.engine.VisibleGameState;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;
import java.util.function.IntConsumer;

/** Offline tabular Q-learning. Each transition ends at the learner's next decision or terminal outcome. */
public final class AITrainer {
    public static final double GAMMA = 0.99;
    private AITrainer() {}
    public static QPolicy train(int episodes, long seed, IntConsumer progress) {
        if (episodes <= 0) throw new IllegalArgumentException("Episodes must be positive");
        double[] q = new double[QPolicy.SIZE]; int[] visits = new int[QPolicy.SIZE]; Random master = new Random(seed);
        QPolicy snapshot = QPolicy.untrained();
        for (int episode = 0; episode < episodes; episode++) {
            if (Thread.currentThread().isInterrupted()) throw new IllegalStateException("Training interrupted");
            if (episode % 25_000 == 0) snapshot = new QPolicy(q, visits, episode, seed);
            GameEngine engine = new GameEngine(new Random(master.nextLong()));
            Random exploration = new Random(master.nextLong()), opponentRandom = new Random(master.nextLong());
            PlayerId learner = episode % 2 == 0 ? PlayerId.FIRST : PlayerId.SECOND;
            // Warm up against random play, then mix random and periodically frozen self-play.
            Agent opponent = episode >= 10_000 && episode % 4 < 2 ? new BombCatAI(snapshot) : state -> randomAction(state, opponentRandom);
            double epsilon = .35 + (.03 - .35) * Math.min(1, episode / (episodes * .8));
            int steps = 0;
            while (!engine.isGameOver()) {
                if (++steps > 100) throw new IllegalStateException("Training action limit exceeded");
                if (engine.getState().currentPlayer() != learner) {
                    engine.apply(learner.opponent(), opponent.chooseAction(engine.getView(learner.opponent()))); continue;
                }
                VisibleGameState before = engine.getView(learner); int state = AIState.from(before).index();
                Action action = exploration.nextDouble() < epsilon ? randomAction(before, exploration) : QPolicy.best(q, state, before.legalActions());
                engine.apply(learner, action);
                // Predict can leave the learner on the same turn; an opponent's terminal win must credit the pending action.
                while (!engine.isGameOver() && engine.getState().currentPlayer() != learner) {
                    if (++steps > 100) throw new IllegalStateException("Training action limit exceeded");
                    engine.apply(learner.opponent(), opponent.chooseAction(engine.getView(learner.opponent())));
                }
                double target;
                if (engine.isGameOver()) target = terminalReward(engine.getState().winner().orElse(null), learner);
                else {
                    VisibleGameState next = engine.getView(learner); int nextState = AIState.from(next).index();
                    Action best = QPolicy.best(q, nextState, next.legalActions()); target = GAMMA * q[nextState * QPolicy.ACTIONS + best.ordinal()];
                }
                int cell = state * QPolicy.ACTIONS + action.ordinal();
                double alpha = Math.pow(++visits[cell], -0.6);
                q[cell] += alpha * (target - q[cell]);
            }
            if ((episode + 1) % 25_000 == 0 || episode + 1 == episodes) progress.accept(episode + 1);
        }
        return new QPolicy(q, visits, episodes, seed);
    }
    static double terminalReward(PlayerId winner, PlayerId learner) { return winner == null ? 0 : winner == learner ? 1 : -1; }
    static Action randomAction(VisibleGameState state, Random random) {
        int choice = random.nextInt(state.legalActions().size());
        for (Action action : Action.values()) if (state.legalActions().contains(action) && choice-- == 0) return action;
        throw new IllegalStateException("No legal action");
    }
    public record Evaluation(String policy, PlayerId seat, int games, int wins, int losses, int draws, long turns, long decisions, long knownDecisions) {
        public double winRate() { return 100.0 * wins / games; }
        public double averageTurns() { return (double) turns / games; }
        public String csv() { return String.format(Locale.ROOT, "%s,%s,%d,%d,%d,%d,%.4f,%.4f,%d,%d%n", policy, seat, games, wins, losses, draws, winRate(), averageTurns(), decisions, knownDecisions); }
    }
    public static Evaluation evaluate(QPolicy policy, String name, PlayerId seat, int games, long seed) {
        if (games <= 0) throw new IllegalArgumentException("Evaluation games must be positive");
        Random master = new Random(seed); int wins = 0, losses = 0, draws = 0; long turns = 0, decisions = 0, known = 0;
        BombCatAI agent = new BombCatAI(policy);
        for (int game = 0; game < games; game++) {
            GameEngine engine = new GameEngine(new Random(master.nextLong())); Random random = new Random(master.nextLong());
            int steps = 0;
            while (!engine.isGameOver()) {
                if (++steps > 100) throw new IllegalStateException("Evaluation action limit exceeded");
                PlayerId player = engine.getState().currentPlayer(); VisibleGameState view = engine.getView(player);
                Action action;
                if (player == seat) { action = agent.chooseAction(view); decisions++; if (policy.hasExperience(view)) known++; }
                else action = randomAction(view, random);
                engine.apply(player, action);
            }
            PlayerId winner = engine.getState().winner().orElse(null);
            if (winner == null) draws++; else if (winner == seat) wins++; else losses++;
            turns += engine.getState().completedTurns();
        }
        return new Evaluation(name, seat, games, wins, losses, draws, turns, decisions, known);
    }
    public static void main(String[] args) throws IOException {
        if (args.length > 5) throw new IllegalArgumentException("Usage: [episodes] [training-seed] [output-directory] [evaluation-games-per-seat] [evaluation-seed]");
        int episodes = args.length > 0 ? Integer.parseInt(args[0]) : 1_000_000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 20260921;
        Path output = Path.of(args.length > 2 ? args[2] : "training");
        int games = args.length > 3 ? Integer.parseInt(args[3]) : 10_000;
        long evaluationSeed = args.length > 4 ? Long.parseLong(args[4]) : 20260923;
        if (games <= 0) throw new IllegalArgumentException("Evaluation games must be positive");
        System.out.println("Training AI Cat: " + episodes + " episodes, seed " + seed);
        QPolicy policy = train(episodes, seed, n -> System.out.println("Episodes: " + n + " / " + episodes));
        Files.createDirectories(output); policy.save(output.resolve("bombcat-policy.csv"));
        StringBuilder results = new StringBuilder("policy,seat,games,wins,losses,draws,win_rate_pct,average_turns,decisions,seen_state_decisions\n");
        for (String label : new String[]{"Untrained", "BombCatAI"}) for (PlayerId seat : PlayerId.values()) {
            Evaluation result = evaluate(label.equals("Untrained") ? QPolicy.untrained() : policy, label, seat, games, evaluationSeed);
            results.append(result.csv()); System.out.print(result.csv());
        }
        Files.writeString(output.resolve("evaluation.csv"), results, StandardCharsets.UTF_8);
        Files.writeString(output.resolve("training.txt"), "episodes=" + episodes + "\ntraining_seed=" + seed
                + "\nevaluation_seed=" + evaluationSeed + "\nevaluation_games_per_seat=" + games
                + "\nlearned_states=" + policy.learnedStates() + "\nencoding=" + AIState.ENCODING
                + "\ngamma=" + GAMMA + "\nalpha=visits^-0.6\nepsilon=0.35 to 0.03 over first 80% of episodes\n"
                + "rewards=win +1, loss (fatal BombCat) -1, draw 0, nonterminal 0\n"
                + "opponents=random warmup 10000 episodes; then 50% random, 50% snapshot self-play (refresh 25000)\n"
                + "evaluation_opponent=uniform random legal actions; no training updates during evaluation\n", StandardCharsets.UTF_8);
        System.out.println("Saved policy and training notes: " + output.toAbsolutePath());
    }
}
