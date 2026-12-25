package mmo.social;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class DatasetGenerator {
    private DatasetGenerator() {}

    public static void main(String[] args) {
        if (args.length != 4) {
            System.err.println("Usage: DatasetGenerator <new-directory> <players> <friendships> <seed>");
            System.exit(2);
        }
        try {
            int players = Integer.parseInt(args[1]);
            int friendships = Integer.parseInt(args[2]);
            long seed = Long.parseLong(args[3]);
            SocialNetwork network = generate(players, friendships, seed);
            NetworkCsv.writeNewDataset(Path.of(args[0]), network);
            System.out.printf("Generated %d players and %d friendships in %s.%n", players, friendships, args[0]);
        } catch (IllegalArgumentException | IOException exception) {
            System.err.println("Could not generate dataset: " + exception.getMessage());
            System.exit(1);
        }
    }

    static SocialNetwork generate(int playerCount, int friendshipCount, long seed) {
        if (playerCount < 5) {
            throw new IllegalArgumentException("Generate at least five players.");
        }
        int firstGroupSize = (playerCount - 1) / 2;
        int secondGroupSize = playerCount - 1 - firstGroupSize;
        long maximum = possiblePairs(firstGroupSize) + possiblePairs(secondGroupSize) + 1;
        int minimum = playerCount - 2;
        if (friendshipCount < minimum || friendshipCount > maximum) {
            throw new IllegalArgumentException("This generator needs between " + minimum + " and "
                    + maximum + " friendships for " + playerCount + " players.");
        }

        SocialNetwork network = new SocialNetwork();
        for (int player = 0; player < playerCount; player++) {
            network.addPlayer(String.format(Locale.ROOT, "Player%03d", player + 1));
        }
        List<String> handles = network.players();
        List<String> firstGroup = new ArrayList<>(handles.subList(0, firstGroupSize));
        List<String> secondGroup = new ArrayList<>(handles.subList(firstGroupSize, playerCount - 1));
        Random random = new Random(seed);
        Collections.shuffle(firstGroup, random);
        Collections.shuffle(secondGroup, random);

        // Connect the two groups with a single bridge. The final player stays isolated.
        network.addFriendship(handles.get(0), handles.get(firstGroupSize));
        int remaining = friendshipCount - 1;
        for (int gap = 1; remaining > 0; gap++) {
            remaining = addFriendships(network, firstGroup, gap, remaining);
            remaining = addFriendships(network, secondGroup, gap, remaining);
        }
        return network;
    }

    private static int addFriendships(SocialNetwork network, List<String> group, int gap, int remaining) {
        for (int index = 0; index < group.size() - gap && remaining > 0; index++) {
            network.addFriendship(group.get(index), group.get(index + gap));
            remaining--;
        }
        return remaining;
    }

    private static long possiblePairs(int count) {
        return (long) count * (count - 1) / 2;
    }
}
