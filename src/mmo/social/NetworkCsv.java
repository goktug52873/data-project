package mmo.social;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

final class NetworkCsv {
    private static final String PLAYERS_FILE = "players.csv";
    private static final String FRIENDSHIPS_FILE = "friendships.csv";
    private static final String PLAYERS_HEADER = "player";
    private static final String FRIENDSHIPS_HEADER = "player_a,player_b";

    private NetworkCsv() {}

    static SocialNetwork load(Path directory) throws IOException {
        SocialNetwork network = new SocialNetwork();
        read(directory.resolve(PLAYERS_FILE), PLAYERS_HEADER, 1,
                fields -> network.addPlayer(fields[0]));
        read(directory.resolve(FRIENDSHIPS_FILE), FRIENDSHIPS_HEADER, 2,
                fields -> network.addFriendship(fields[0], fields[1]));
        return network;
    }

    private static void read(Path file, String header, int columnCount, Consumer<String[]> add)
            throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String firstLine = reader.readLine();
            if (firstLine != null && firstLine.startsWith("\uFEFF")) {
                firstLine = firstLine.substring(1);
            }
            if (!header.equals(firstLine)) {
                throw new IOException(file + ":1: Expected header " + header);
            }

            int lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split(",", -1);
                if (fields.length != columnCount) {
                    throw new IOException(file + ":" + lineNumber + ": Expected " + columnCount + " columns.");
                }
                for (int index = 0; index < fields.length; index++) {
                    fields[index] = fields[index].strip();
                }
                try {
                    add.accept(fields);
                } catch (IllegalArgumentException exception) {
                    throw new IOException(file + ":" + lineNumber + ": " + exception.getMessage(), exception);
                }
            }
        }
    }

    static void writeNewDataset(Path directory, SocialNetwork network) throws IOException {
        Path outputDirectory = directory.toAbsolutePath().normalize();
        if (outputDirectory.getParent() == null || Files.exists(outputDirectory)) {
            throw new FileAlreadyExistsException(outputDirectory.toString());
        }
        Path parent = Files.createDirectories(outputDirectory.getParent());
        Path staging = Files.createTempDirectory(parent, ".mmo-dataset-");
        try {
            writeFiles(staging, network);
            Files.move(staging, outputDirectory);
        } finally {
            Files.deleteIfExists(staging.resolve(FRIENDSHIPS_FILE));
            Files.deleteIfExists(staging.resolve(PLAYERS_FILE));
            Files.deleteIfExists(staging);
        }
    }

    private static void writeFiles(Path directory, SocialNetwork network) throws IOException {
        try (BufferedWriter players = Files.newBufferedWriter(directory.resolve(PLAYERS_FILE));
             BufferedWriter friendships = Files.newBufferedWriter(directory.resolve(FRIENDSHIPS_FILE))) {
            players.write(PLAYERS_HEADER + "\n");
            friendships.write(FRIENDSHIPS_HEADER + "\n");
            for (String player : network.players()) {
                players.write(player + "\n");
                for (String friend : network.friendsOf(player)) {
                    if (player.compareTo(friend) < 0) {
                        friendships.write(player + "," + friend + "\n");
                    }
                }
            }
        }
    }
}
