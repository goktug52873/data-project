package mmo.social;

import edu.princeton.cs.algs4.DepthFirstPaths;
import edu.princeton.cs.algs4.Graph;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public final class TraversalBenchmark {
    private static final int QUERIES_PER_ROUND = 16;
    private static final int WARMUP_ROUNDS = 12;
    private static final int MEASURED_ROUNDS = 21;
    private static final long SEED = 42;

    private TraversalBenchmark() {}

    public static void main(String[] args) {
        System.out.printf("Median traversal time in microseconds per query (%d warmup and %d measured rounds, "
                + "%d queries per round)%n", WARMUP_ROUNDS, MEASURED_ROUNDS, QUERIES_PER_ROUND);
        System.out.printf("%8s %12s %14s %14s%n", "Players", "Friendships", "BFS (us)", "DFS (us)");
        for (int players : new int[]{30, 300, 1500}) {
            measure(DatasetGenerator.generate(players, players * 2, SEED).snapshot().graph());
        }
    }

    private static void measure(Graph graph) {
        Query[] queries = makeQueries(graph.V());
        long[] bfs = new long[MEASURED_ROUNDS];
        long[] dfs = new long[MEASURED_ROUNDS];

        for (int round = -WARMUP_ROUNDS; round < MEASURED_ROUNDS; round++) {
            long bfsNanos;
            long dfsNanos;
            if (round % 2 == 0) {
                bfsNanos = measureBfs(graph, queries);
                dfsNanos = measureDfs(graph, queries);
            } else {
                dfsNanos = measureDfs(graph, queries);
                bfsNanos = measureBfs(graph, queries);
            }
            if (round >= 0) {
                bfs[round] = bfsNanos;
                dfs[round] = dfsNanos;
            }
        }

        System.out.printf(Locale.ROOT, "%8d %12d %14.3f %14.3f%n", graph.V(), graph.E(),
                medianMicros(bfs), medianMicros(dfs));
    }

    private static Query[] makeQueries(int players) {
        Random random = new Random(SEED);
        Query[] queries = new Query[QUERIES_PER_ROUND];
        for (int index = 0; index < queries.length; index++) {
            int source = random.nextInt(players - 1);
            int target = random.nextInt(players - 1);
            queries[index] = new Query(source, target);
        }
        queries[queries.length - 1] = new Query(0, players - 1);
        return queries;
    }

    private static long measureBfs(Graph graph, Query[] queries) {
        int reached = 0;
        long start = System.nanoTime();
        for (Query query : queries) {
            if (new BreadthFirstChains(graph, query.source()).hasPathTo(query.target())) {
                reached++;
            }
        }
        long elapsed = System.nanoTime() - start;
        checkReachability(reached, queries.length - 1);
        return elapsed;
    }

    private static long measureDfs(Graph graph, Query[] queries) {
        int reached = 0;
        long start = System.nanoTime();
        for (Query query : queries) {
            if (new DepthFirstPaths(graph, query.source()).hasPathTo(query.target())) {
                reached++;
            }
        }
        long elapsed = System.nanoTime() - start;
        checkReachability(reached, queries.length - 1);
        return elapsed;
    }

    private static void checkReachability(int reached, int expected) {
        if (reached != expected) {
            throw new IllegalStateException("Unexpected number of reachable pairs: " + reached);
        }
    }

    private static double medianMicros(long[] nanos) {
        Arrays.sort(nanos);
        return nanos[nanos.length / 2] / (QUERIES_PER_ROUND * 1000.0);
    }

    private record Query(int source, int target) {}
}
