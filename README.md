# MMO Player Social Network Analyzer

A Java console application for Data Structures Project 2. Player handles are vertices and friendships are undirected edges. The menu supports adding and removing players and friendships, listing direct and mutual friends, finding shortest friendship chains, and reporting connected communities. The comparison menu displays BFS and DFS paths for the same player pair.

[Individual GitHub repository](https://github.com/goktug52873/data-project)

## Setup and commands

Prerequisites are JDK 17 or newer and Princeton's `algs4.jar`. If the JAR is missing, run these commands from the project directory in PowerShell.

```powershell
New-Item -ItemType Directory -Path lib -Force | Out-Null
Invoke-WebRequest https://algs4.cs.princeton.edu/code/algs4.jar -OutFile lib/algs4.jar
```

```powershell
.\project.ps1 run        # Open the console menu with the included demo dataset
.\project.ps1 test       # Run the automated tests
.\project.ps1 benchmark  # Measure BFS and DFS across three graph sizes
```

Use `build` to compile without running a task. To generate a dataset, pass a new directory followed by the number of players, number of friendships, and random seed.

```powershell
.\project.ps1 generate data/example 30 60 42
.\project.ps1 run data/example
```

## Dataset and demo

Each dataset contains UTF-8 `players.csv` with header `player` and `friendships.csv` with header `player_a,player_b`. Use one player or friendship per row. Handles are case-sensitive and may contain letters, digits, underscores, dots, and hyphens. They must start with a letter, digit, or underscore and be at most 32 characters. Menu edits apply to the current session. Restarting reloads the original CSV files.

The included `data/demo` was generated with seed `42`. It has 30 players and 60 friendships. One friendship connects two groups, and `Player030` is isolated.

1. Choose option `10` and enter `Player001` and `Player002`. BFS finds a 3-hop chain and DFS finds a 13-hop chain.
2. Choose `9` to see two connected components, one containing only `Player030`.
3. Use `5` to remove the friendship between `Player001` and `Player015`.
4. Use `8` to query that pair again. The console reports no friendship path. Use `9` to see three components.

## Design and complexity

- `SocialNetwork` owns the editable friendship sets. It builds an `algs4.Graph` and a `SeparateChainingHashST` handle index on the first graph query after an edit. Each undirected friendship is added to the graph once. Rebuilding also assigns new vertex indices after player removal. Building the snapshot takes expected O(V + E) time and O(V + E) space.
- `BreadthFirstChains` implements BFS and path reconstruction directly, using the library's `Queue` for the frontier. Each reachable vertex is marked on enqueue. Because the queue visits players in increasing hop distance, the first discovery gives a shortest chain. A traversal is O(V + E) worst-case time and O(V) extra space, with O(L) path reconstruction for a chain of L players.
- `SocialQueries` uses `algs4.DepthFirstPaths` for DFS paths and `algs4.CC` for connected components. DFS also takes O(V + E) worst-case time and O(V) extra space, including the recursive stack. Its path depends on adjacency order and can have more hops than the BFS path. A component report takes O(V + E) time and O(V) extra space beyond the graph.
- Direct-friend listing takes O(d) time for a player with d friends. Mutual-friend lookup scans the smaller friend set and takes expected O(min(d1, d2)) time. Adding or removing a friendship takes expected O(1) before graph rebuilding. Removing a player with d friends takes expected O(d) before graph rebuilding.

The tests cover eight scenarios, including invalid edits, disconnected graphs, snapshot refresh after deletions, and CSV round trips. The BFS checks all 900 ordered player pairs in the generated demo against `algs4.BreadthFirstPaths` and `algs4.DepthFirstSearch` for reachability and shortest hop counts. The tests also verify that each step in a returned path is a real friendship.

## Benchmark results

Each algorithm receives the same graph and 16 source/target pairs per round. The benchmark alternates which algorithm runs first, warms up for 12 rounds, and reports the median of 21 measured rounds. The timed work includes traversal setup and reachability checks. Graph construction, path formatting, and console I/O are outside the measurement.

One run on Windows x64 with Temurin OpenJDK 17.0.20 produced these timings in microseconds per query.

| Players | Friendships | BFS (µs) | DFS (µs) |
| ---: | ---: | ---: | ---: |
| 30 | 60 | 1.669 | 1.069 |
| 300 | 600 | 22.056 | 3.581 |
| 1,500 | 3,000 | 29.706 | 21.125 |

Both measurements increased with graph size on this run. DFS finished faster on these graphs. Implementations and JVM conditions affect timings even though both traversals have the same asymptotic time bound. BFS provides the minimum-hop guarantee used by the shortest-chain query.
