package mmo.social;

import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

public final class ConsoleApp {
    private static final String MENU = """

            1  List players              6  List direct friends
            2  Add player                 7  List mutual friends
            3  Remove player              8  Find shortest friendship chain
            4  Add friendship            9  List communities
            5  Remove friendship        10  Compare BFS and DFS paths
            0  Exit
            """;

    private final SocialNetwork network;
    private final SocialQueries queries;
    private final BufferedReader input = new BufferedReader(
            new InputStreamReader(System.in, StandardCharsets.UTF_8));

    private ConsoleApp(SocialNetwork network) {
        this.network = network;
        queries = new SocialQueries(network);
    }

    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && args[0].equals("--help"))) {
            System.out.println("Usage: ConsoleApp [dataset-directory]");
            if (args.length > 1) {
                System.exit(2);
            }
            return;
        }
        try {
            Path dataset = Path.of(args.length == 0 ? "data/demo" : args[0]);
            SocialNetwork network = NetworkCsv.load(dataset);
            System.out.printf("MMO Player Social Network Analyzer%nLoaded %d players from %s.%n",
                    network.players().size(), dataset);
            new ConsoleApp(network).run();
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("Unable to run the analyzer: " + exception.getMessage());
            System.exit(1);
        }
    }

    private void run() throws IOException {
        try {
            while (true) {
                System.out.print(MENU);
                String choice = prompt("Choose an option: ");
                if (choice.equals("0")) {
                    return;
                }
                try {
                    handleChoice(choice);
                } catch (IllegalArgumentException exception) {
                    System.out.println("Input error: " + exception.getMessage());
                }
            }
        } catch (EOFException ignored) {
            // An input stream can end between prompts, for example when running a scripted demo.
        }
    }

    private void handleChoice(String choice) throws IOException {
        switch (choice) {
            case "1" -> printList("Players", network.players());
            case "2" -> {
                network.addPlayer(prompt("New handle: "));
                System.out.println("Player added.");
            }
            case "3" -> {
                network.removePlayer(prompt("Handle to remove: "));
                System.out.println("Player and their friendships removed.");
            }
            case "4" -> {
                network.addFriendship(prompt("First player: "), prompt("Second player: "));
                System.out.println("Friendship added.");
            }
            case "5" -> {
                network.removeFriendship(prompt("First player: "), prompt("Second player: "));
                System.out.println("Friendship removed.");
            }
            case "6" -> printList("Direct friends", network.friendsOf(prompt("Player: ")));
            case "7" -> printList("Mutual friends",
                    network.mutualFriends(prompt("First player: "), prompt("Second player: ")));
            case "8" -> printPath("Shortest chain",
                    queries.shortestChain(prompt("Start player: "), prompt("End player: ")));
            case "9" -> printCommunities();
            case "10" -> {
                var comparison = queries.comparePaths(prompt("Start player: "), prompt("End player: "));
                printPath("BFS", comparison.bfsPath());
                printPath("DFS", comparison.dfsPath());
            }
            default -> System.out.println("Choose a menu option from 0 to 10.");
        }
    }

    private String prompt(String label) throws IOException {
        System.out.print(label);
        System.out.flush();
        String line = input.readLine();
        if (line == null) {
            throw new EOFException();
        }
        return line.strip();
    }

    private void printCommunities() {
        List<List<String>> communities = queries.communities();
        System.out.printf("Communities: %d%n", communities.size());
        for (int index = 0; index < communities.size(); index++) {
            printList("Group " + (index + 1), communities.get(index));
        }
    }

    private static void printList(String label, List<String> handles) {
        String members = handles.isEmpty() ? "none" : String.join(", ", handles);
        System.out.printf("%s (%d): %s%n", label, handles.size(), members);
    }

    private static void printPath(String label, List<String> path) {
        if (path.isEmpty()) {
            System.out.println(label + ": no friendship path.");
        } else {
            int hops = path.size() - 1;
            System.out.printf("%s: %s (%d %s)%n", label, String.join(" -> ", path),
                    hops, hops == 1 ? "hop" : "hops");
        }
    }
}
