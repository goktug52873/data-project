package mmo.social;

import edu.princeton.cs.algs4.CC;
import edu.princeton.cs.algs4.DepthFirstPaths;
import mmo.social.SocialNetwork.GraphSnapshot;

import java.util.ArrayList;
import java.util.List;

final class SocialQueries {
    private final SocialNetwork network;

    SocialQueries(SocialNetwork network) {
        this.network = network;
    }

    List<String> shortestChain(String from, String to) {
        GraphSnapshot snapshot = network.snapshot();
        int source = snapshot.vertexOf(from);
        int target = snapshot.vertexOf(to);
        var bfs = new BreadthFirstChains(snapshot.graph(), source);
        return toHandles(snapshot, bfs.pathTo(target));
    }

    Comparison comparePaths(String from, String to) {
        GraphSnapshot snapshot = network.snapshot();
        int source = snapshot.vertexOf(from);
        int target = snapshot.vertexOf(to);
        var bfs = new BreadthFirstChains(snapshot.graph(), source);
        var dfs = new DepthFirstPaths(snapshot.graph(), source);
        return new Comparison(toHandles(snapshot, bfs.pathTo(target)),
                toHandles(snapshot, dfs.pathTo(target)));
    }

    List<List<String>> communities() {
        GraphSnapshot snapshot = network.snapshot();
        CC components = new CC(snapshot.graph());
        List<List<String>> communities = new ArrayList<>();
        for (int index = 0; index < components.count(); index++) {
            communities.add(new ArrayList<>());
        }
        for (int vertex = 0; vertex < snapshot.graph().V(); vertex++) {
            communities.get(components.id(vertex)).add(snapshot.handles().get(vertex));
        }
        return communities;
    }

    private static List<String> toHandles(GraphSnapshot snapshot, Iterable<Integer> path) {
        List<String> handles = new ArrayList<>();
        if (path != null) {
            for (int vertex : path) {
                handles.add(snapshot.handles().get(vertex));
            }
        }
        return handles;
    }

    record Comparison(List<String> bfsPath, List<String> dfsPath) {}
}
