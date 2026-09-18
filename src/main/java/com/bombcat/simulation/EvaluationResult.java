package com.bombcat.simulation;

import com.bombcat.engine.PlayerId;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** CSV percentages include draws in their denominator; averages are per game. */
public record EvaluationResult(long seed, List<EvaluatedGame> games) {
    public EvaluationResult { games = List.copyOf(games); }

    public String summaryCsv() {
        StringBuilder csv = new StringBuilder("seed,first_agent,second_agent,games,first_wins,second_wins,draws,"
                + "first_win_rate_pct,second_win_rate_pct,draw_rate_pct,average_turns,average_cards_drawn,"
                + "bombcat_deaths,first_bombcat_deaths,second_bombcat_deaths,skip_uses,predict_uses,"
                + "first_skip_uses,second_skip_uses,first_predict_uses,second_predict_uses,"
                + "average_skip_uses,average_predict_uses\n");
        for (AgentType first : AgentType.values()) {
            for (AgentType second : AgentType.values()) {
                List<EvaluatedGame> matchup = games.stream()
                        .filter(g -> g.firstAgent() == first && g.secondAgent() == second).toList();
                int n = matchup.size();
                if (n == 0) continue;
                long firstWins = 0, secondWins = 0, turns = 0, drawn = 0, deaths = 0;
                long firstSkips = 0, secondSkips = 0, firstPredicts = 0, secondPredicts = 0;
                for (EvaluatedGame game : matchup) {
                    MatchResult result = game.result();
                    if (result.state().winner().orElse(null) == PlayerId.FIRST) firstWins++;
                    if (result.state().winner().orElse(null) == PlayerId.SECOND) secondWins++;
                    turns += result.state().completedTurns();
                    drawn += result.state().cardsDrawn();
                    deaths += result.state().bombCatDeaths();
                    firstSkips += result.firstSkipUses(); secondSkips += result.secondSkipUses();
                    firstPredicts += result.firstPredictUses(); secondPredicts += result.secondPredictUses();
                }
                long draws = n - firstWins - secondWins;
                csv.append(String.format(Locale.ROOT,
                        "%d,%s,%s,%d,%d,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%d,%d,%d,%d,%d,%d,%d,%d,%d,%.4f,%.4f\n",
                        seed, first, second, n, firstWins, secondWins, draws,
                        100.0 * firstWins / n, 100.0 * secondWins / n, 100.0 * draws / n,
                        (double) turns / n, (double) drawn / n, deaths, secondWins, firstWins,
                        firstSkips + secondSkips, firstPredicts + secondPredicts,
                        firstSkips, secondSkips, firstPredicts, secondPredicts,
                        (double) (firstSkips + secondSkips) / n, (double) (firstPredicts + secondPredicts) / n));
            }
        }
        return csv.toString();
    }

    public String gamesCsv() {
        StringBuilder csv = new StringBuilder("seed,first_agent,second_agent,game,deck_seed,first_agent_seed,"
                + "second_agent_seed,winner,turns,cards_drawn,bombcat_deaths,first_skip_uses,second_skip_uses,"
                + "first_predict_uses,second_predict_uses\n");
        for (EvaluatedGame game : games) {
            MatchResult r = game.result();
            csv.append(String.format(Locale.ROOT, "%d,%s,%s,%d,%d,%d,%d,%s,%d,%d,%d,%d,%d,%d,%d\n",
                    seed, game.firstAgent(), game.secondAgent(), game.game(), game.deckSeed(),
                    game.firstAgentSeed(), game.secondAgentSeed(),
                    r.state().winner().map(Enum::name).orElse("DRAW"),
                    r.state().completedTurns(), r.state().cardsDrawn(), r.state().bombCatDeaths(),
                    r.firstSkipUses(), r.secondSkipUses(), r.firstPredictUses(), r.secondPredictUses()));
        }
        return csv.toString();
    }

    public void exportCsv(Path directory) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("summary.csv"), summaryCsv(), StandardCharsets.UTF_8);
        Files.writeString(directory.resolve("games.csv"), gamesCsv(), StandardCharsets.UTF_8);
    }
}
