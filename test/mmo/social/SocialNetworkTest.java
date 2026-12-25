package mmo.social;

import edu.princeton.cs.algs4.BreadthFirstPaths;
import edu.princeton.cs.algs4.DepthFirstSearch;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class SocialNetworkTest {
    private SocialNetworkTest() {}

    public static void main(String[] args) throws IOException {
        directAndMutualFriends();
        shortestChainVersusDfs();
        disconnectedPlayersAndEmptyGraph();
        queriesAfterFriendshipEdits();
        queriesAfterPlayerEdits();
        invalidInput();
        validatesAgainstAlgs4();
        generatedCsvRoundTrip();
        System.out.println("All 8 test cases passed.");
    }

    private static void directAndMutualFriends() {
        SocialNetwork network = withPlayers("A", "B", "C", "D", "E");
        network.addFriendship("A", "C");
        network.addFriendship("B", "C");
        network.addFriendship("A", "D");
        network.addFriendship("B", "D");
        network.addFriendship("B", "E");

        equal(Set.of("C", "D"), new HashSet<>(network.friendsOf("A")), "Direct friends");
        equal(Set.of("A", "B"), new HashSet<>(network.friendsOf("C")), "Symmetric friendship");
        equal(Set.of("C", "D"), new HashSet<>(network.mutualFriends("A", "B")), "Mutual friends");
        equal(List.of(), network.mutualFriends("A", "E"), "No mutual friends");
        pass("Direct and mutual friends");
    }

    private static void shortestChainVersusDfs() {
        SocialNetwork network = withPlayers("Start", "A", "B", "Target");
        network.addFriendship("Start", "Target");
        network.addFriendship("Start", "A");
        network.addFriendship("A", "B");
        network.addFriendship("B", "Target");

        var comparison = new SocialQueries(network).comparePaths("Start", "Target");
        equal(List.of("Start", "Target"), comparison.bfsPath(), "BFS finds a one-hop path");
        equal(List.of("Start", "A", "B", "Target"), comparison.dfsPath(), "DFS takes three hops");
        pass("BFS finds a shorter chain than DFS in a cycle");
    }

    private static void disconnectedPlayersAndEmptyGraph() {
        SocialNetwork network = new SocialNetwork();
        SocialQueries queries = new SocialQueries(network);
        equal(List.of(), queries.communities(), "Empty network");
        network.addPlayer("A");
        network.addPlayer("B");
        equal(List.of(), queries.shortestChain("A", "B"), "Disconnected pair");
        equal(List.of(), queries.comparePaths("A", "B").dfsPath(), "Unreachable DFS path");
        equal(List.of("A"), queries.shortestChain("A", "A"), "Zero-hop path");
        equal(List.of(List.of("A"), List.of("B")), queries.communities(), "Isolated players");
        pass("Empty graph, disconnected players, and zero-hop path");
    }

    private static void queriesAfterFriendshipEdits() {
        SocialNetwork network = withPlayers("A", "B", "C", "D");
        network.addFriendship("A", "B");
        network.addFriendship("B", "C");
        network.addFriendship("C", "D");
        SocialQueries queries = new SocialQueries(network);

        equal(List.of("A", "B", "C", "D"), queries.shortestChain("A", "D"), "Initial path");
        equal(1, queries.communities().size(), "Initial communities");
        network.removeFriendship("C", "B");
        equal(List.of(), queries.shortestChain("A", "D"), "Path after removal");
        equal(List.of(List.of("A", "B"), List.of("C", "D")), queries.communities(), "Split groups");
        network.addFriendship("A", "D");
        equal(List.of("A", "D"), queries.shortestChain("A", "D"), "Path after rejoining");
        equal(1, queries.communities().size(), "Groups rejoined");
        pass("Friendship edits invalidate path and community queries");
    }

    private static void queriesAfterPlayerEdits() {
        SocialNetwork network = withPlayers("A", "B", "C");
        network.addFriendship("A", "B");
        network.addFriendship("B", "C");
        SocialQueries queries = new SocialQueries(network);
        equal(List.of("A", "B", "C"), queries.shortestChain("A", "C"), "Initial path");

        network.removePlayer("B");
        equal(List.of(), network.friendsOf("A"), "Incident edge removed from A");
        equal(List.of(), network.friendsOf("C"), "Incident edge removed from C");
        equal(List.of(), queries.shortestChain("A", "C"), "Deleted player disconnected A and C");
        expectInvalid(() -> queries.shortestChain("B", "C"), "Unknown player: B");
        network.addPlayer("B");
        equal(List.of(), network.friendsOf("B"), "Re-added player starts without friendships");
        equal(3, queries.communities().size(), "Three isolated players");
        pass("Removing a player clears incident edges and refreshes vertex mapping");
    }

    private static void invalidInput() {
        SocialNetwork network = withPlayers("A", "B");
        network.addFriendship("A", "B");
        expectInvalid(() -> network.addPlayer(""), "Use 1 to 32");
        expectInvalid(() -> network.addPlayer("A"), "Player already exists");
        expectInvalid(() -> network.addFriendship("A", "Missing"), "Unknown player");
        expectInvalid(() -> network.addFriendship("A", "A"), "cannot befriend themselves");
        expectInvalid(() -> network.addFriendship("B", "A"), "Friendship already exists");
        expectInvalid(() -> network.removeFriendship("A", "A"), "Friendship does not exist");
        equal(1, network.snapshot().graph().E(), "Invalid edits preserve the existing edge");
        pass("Invalid and duplicate edits are rejected");
    }

    private static void validatesAgainstAlgs4() {
        var graph = DatasetGenerator.generate(30, 60, 42).snapshot().graph();
        equal(30, graph.V(), "Player count");
        equal(60, graph.E(), "Friendship count");
        for (int source = 0; source < graph.V(); source++) {
            var actual = new BreadthFirstChains(graph, source);
            var reference = new BreadthFirstPaths(graph, source);
            var reachable = new DepthFirstSearch(graph, source);
            for (int target = 0; target < graph.V(); target++) {
                equal(reference.hasPathTo(target), actual.hasPathTo(target), "BFS reference reachability");
                equal(reachable.marked(target), actual.hasPathTo(target), "DFS reference reachability");
                List<Integer> path = actual.pathTo(target);
                if (reference.hasPathTo(target)) {
                    equal(reference.distTo(target), path.size() - 1, "BFS reference hop count");
                    equal(source, path.get(0), "Path source");
                    equal(target, path.get(path.size() - 1), "Path destination");
                    for (int index = 1; index < path.size(); index++) {
                        boolean adjacent = false;
                        for (int neighbor : graph.adj(path.get(index - 1))) {
                            if (neighbor == path.get(index)) {
                                adjacent = true;
                                break;
                            }
                        }
                        equal(true, adjacent, "Every hop is a real friendship");
                    }
                } else {
                    equal(List.of(), path, "No chain for an unreachable pair");
                }
            }
        }
        pass("BFS matches algs4 reachability and hop counts for all 900 ordered pairs");
    }

    private static void generatedCsvRoundTrip() throws IOException {
        Path temporaryDirectory = Files.createTempDirectory("mmo-friendship-test-");
        Path dataset = temporaryDirectory.resolve("dataset");
        Path players = dataset.resolve("players.csv");
        Path friendships = dataset.resolve("friendships.csv");
        try {
            SocialNetwork original = DatasetGenerator.generate(30, 60, 42);
            NetworkCsv.writeNewDataset(dataset, original);
            try {
                NetworkCsv.writeNewDataset(dataset, withPlayers("Replacement"));
                throw new AssertionError("Generation must preserve an existing dataset");
            } catch (FileAlreadyExistsException expected) {
                // The round-trip checks below verify that the original files are still intact.
            }
            SocialNetwork loaded = NetworkCsv.load(dataset);
            equal(original.players(), loaded.players(), "CSV player round trip");
            for (String player : original.players()) {
                equal(new HashSet<>(original.friendsOf(player)), new HashSet<>(loaded.friendsOf(player)),
                        "CSV friendship round trip for " + player);
            }

            Files.writeString(friendships, "player_a,player_b\nPlayer001,Missing\n");
            try {
                NetworkCsv.load(dataset);
                throw new AssertionError("Invalid CSV should fail to load");
            } catch (IOException exception) {
                equal(true, exception.getMessage().contains("friendships.csv:2: Unknown player: Missing"),
                        "CSV errors identify the file and row");
            }
        } finally {
            Files.deleteIfExists(friendships);
            Files.deleteIfExists(players);
            Files.deleteIfExists(dataset);
            Files.deleteIfExists(temporaryDirectory);
        }
        pass("Generated CSV round trip and malformed input diagnostics");
    }

    private static SocialNetwork withPlayers(String... handles) {
        SocialNetwork network = new SocialNetwork();
        for (String handle : handles) {
            network.addPlayer(handle);
        }
        return network;
    }

    private static void expectInvalid(Runnable operation, String message) {
        try {
            operation.run();
        } catch (IllegalArgumentException exception) {
            equal(true, exception.getMessage().contains(message), "Validation message");
            return;
        }
        throw new AssertionError("Expected validation error containing: " + message);
    }

    private static void equal(Object expected, Object actual, String description) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(description + ": expected " + expected + ", got " + actual);
        }
    }

    private static void pass(String description) {
        System.out.println("PASS " + description);
    }
}
