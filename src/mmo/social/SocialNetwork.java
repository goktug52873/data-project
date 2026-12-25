package mmo.social;

import edu.princeton.cs.algs4.Graph;
import edu.princeton.cs.algs4.SeparateChainingHashST;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SocialNetwork {
    private final Map<String, Set<String>> friendsByPlayer = new LinkedHashMap<>();
    private GraphSnapshot snapshot;

    void addPlayer(String handle) {
        if (handle == null || !handle.matches("[A-Za-z0-9_][A-Za-z0-9_.-]{0,31}")) {
            throw new IllegalArgumentException("Use 1 to 32 letters, digits, underscores, dots, or hyphens. "
                    + "Start with a letter, digit, or underscore.");
        }
        if (friendsByPlayer.containsKey(handle)) {
            throw new IllegalArgumentException("Player already exists: " + handle);
        }
        friendsByPlayer.put(handle, new LinkedHashSet<>());
        snapshot = null;
    }

    void removePlayer(String handle) {
        Set<String> friends = requirePlayer(handle);
        for (String friend : friends) {
            friendsByPlayer.get(friend).remove(handle);
        }
        friendsByPlayer.remove(handle);
        snapshot = null;
    }

    void addFriendship(String first, String second) {
        Set<String> firstFriends = requirePlayer(first);
        Set<String> secondFriends = requirePlayer(second);
        if (first.equals(second)) {
            throw new IllegalArgumentException("A player cannot befriend themselves.");
        }
        if (!firstFriends.add(second)) {
            throw new IllegalArgumentException("Friendship already exists.");
        }
        secondFriends.add(first);
        snapshot = null;
    }

    void removeFriendship(String first, String second) {
        Set<String> firstFriends = requirePlayer(first);
        Set<String> secondFriends = requirePlayer(second);
        if (!firstFriends.remove(second)) {
            throw new IllegalArgumentException("Friendship does not exist.");
        }
        secondFriends.remove(first);
        snapshot = null;
    }

    List<String> players() {
        return List.copyOf(friendsByPlayer.keySet());
    }

    List<String> friendsOf(String handle) {
        return List.copyOf(requirePlayer(handle));
    }

    List<String> mutualFriends(String first, String second) {
        Set<String> firstFriends = requirePlayer(first);
        Set<String> secondFriends = requirePlayer(second);
        Set<String> smaller = firstFriends;
        Set<String> larger = secondFriends;
        if (smaller.size() > larger.size()) {
            smaller = secondFriends;
            larger = firstFriends;
        }

        List<String> mutual = new ArrayList<>();
        for (String friend : smaller) {
            if (larger.contains(friend)) {
                mutual.add(friend);
            }
        }
        return mutual;
    }

    GraphSnapshot snapshot() {
        if (snapshot == null) {
            List<String> handles = players();
            var vertices = new SeparateChainingHashST<String, Integer>();
            Graph graph = new Graph(handles.size());
            for (int vertex = 0; vertex < handles.size(); vertex++) {
                vertices.put(handles.get(vertex), vertex);
            }
            for (int vertex = 0; vertex < handles.size(); vertex++) {
                for (String friend : friendsByPlayer.get(handles.get(vertex))) {
                    int neighbor = vertices.get(friend);
                    if (vertex < neighbor) {
                        graph.addEdge(vertex, neighbor);
                    }
                }
            }
            snapshot = new GraphSnapshot(graph, handles, vertices);
        }
        return snapshot;
    }

    private Set<String> requirePlayer(String handle) {
        Set<String> friends = friendsByPlayer.get(handle);
        if (friends == null) {
            throw new IllegalArgumentException("Unknown player: " + handle);
        }
        return friends;
    }

    record GraphSnapshot(Graph graph, List<String> handles,
                         SeparateChainingHashST<String, Integer> vertices) {
        int vertexOf(String handle) {
            Integer vertex = handle == null ? null : vertices.get(handle);
            if (vertex == null) {
                throw new IllegalArgumentException("Unknown player: " + handle);
            }
            return vertex;
        }
    }
}
