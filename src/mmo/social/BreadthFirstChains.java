package mmo.social;

import edu.princeton.cs.algs4.Graph;
import edu.princeton.cs.algs4.Queue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class BreadthFirstChains {
    private static final int UNREACHED = -1;

    private final int source;
    private final int[] predecessor;

    BreadthFirstChains(Graph graph, int source) {
        this.source = source;
        predecessor = new int[graph.V()];
        Arrays.fill(predecessor, UNREACHED);

        Queue<Integer> frontier = new Queue<>();
        predecessor[source] = source;
        frontier.enqueue(source);

        while (!frontier.isEmpty()) {
            int vertex = frontier.dequeue();
            for (int neighbor : graph.adj(vertex)) {
                if (predecessor[neighbor] == UNREACHED) {
                    // Mark on discovery so each player enters the queue only once.
                    predecessor[neighbor] = vertex;
                    frontier.enqueue(neighbor);
                }
            }
        }
    }

    boolean hasPathTo(int target) {
        return predecessor[target] != UNREACHED;
    }

    List<Integer> pathTo(int target) {
        if (!hasPathTo(target)) {
            return List.of();
        }
        List<Integer> path = new ArrayList<>();
        for (int vertex = target; vertex != source; vertex = predecessor[vertex]) {
            path.add(vertex);
        }
        path.add(source);
        Collections.reverse(path);
        return path;
    }
}
