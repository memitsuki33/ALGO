import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * Standalone examples of the maze-generation and path-search algorithms.
 * This class is independent of the Swing application in Main.java.
 */
public final class AlgorithmLogic {
    private static final int[][] DIRECTIONS = {
        {-1, 0}, {0, 1}, {1, 0}, {0, -1}
    };

    private AlgorithmLogic() {
    }

    // ALGORITHM: Randomized Iterative Backtracking (maze generation).
    // Start with walls, then use a stack to visit uncarved rooms. Randomly
    // choose a neighboring room, carve the corridor to it, and push it.
    // When no uncarved neighbor remains, pop and backtrack. Finally, open a
    // few walls to create loops and mark the start and exit.
    public static char[][] generateMaze(int size, Random random) {
        if (size < 5) {
            throw new IllegalArgumentException("Maze size must be at least 5.");
        }
        if (random == null) {
            throw new IllegalArgumentException("Random must not be null.");
        }

        char[][] maze = new char[size][size];
        for (char[] row : maze) {
            Arrays.fill(row, '#');
        }

        List<Integer> coordinates = roomCoordinates(size);
        boolean[][] carved = new boolean[size][size];
        ArrayDeque<Point> stack = new ArrayDeque<Point>();
        Point start = new Point(1, 1);
        maze[start.row][start.col] = '.';
        carved[start.row][start.col] = true;
        stack.push(start);

        while (!stack.isEmpty()) {
            Point current = stack.peek();
            List<Point> candidates = uncarvedRooms(current, coordinates, carved);
            Collections.shuffle(candidates, random);
            if (candidates.isEmpty()) {
                stack.pop();
                continue;
            }

            Point next = candidates.get(0);
            if (Math.abs(current.row - next.row) > 1
                    || Math.abs(current.col - next.col) > 1) {
                maze[(current.row + next.row) / 2][(current.col + next.col) / 2] = '.';
            }
            maze[next.row][next.col] = '.';
            carved[next.row][next.col] = true;
            stack.push(next);
        }

        openAlternateRoutes(maze, random);
        int finish = size - 2;
        maze[finish - 1][finish] = '.';
        maze[finish][finish - 1] = '.';
        maze[start.row][start.col] = 'S';
        maze[finish][finish] = 'E';
        return maze;
    }

    // ALGORITHM: Randomized terrain-cost assignment for weighted searches.
    public static int[][] generateTerrainCosts(char[][] maze, Random random) {
        validateMaze(maze);
        if (random == null) {
            throw new IllegalArgumentException("Random must not be null.");
        }

        int[][] costs = new int[maze.length][maze[0].length];
        List<Point> eligible = new ArrayList<Point>();
        for (int row = 0; row < maze.length; row++) {
            for (int col = 0; col < maze[0].length; col++) {
                costs[row][col] = 1;
                if (isOpen(maze[row][col]) && maze[row][col] != 'S'
                        && maze[row][col] != 'E') {
                    eligible.add(new Point(row, col));
                    double chance = random.nextDouble();
                    if (chance < 0.06) {
                        costs[row][col] = 7;
                    } else if (chance < 0.24) {
                        costs[row][col] = 3;
                    }
                }
            }
        }
        if (!eligible.isEmpty()) {
            Point terrain = eligible.get(random.nextInt(eligible.size()));
            if (costs[terrain.row][terrain.col] == 1) {
                costs[terrain.row][terrain.col] = 3;
            }
        }
        return costs;
    }

    // ALGORITHM: Breadth-First Search (BFS).
    // A FIFO queue explores nearest cells first, so the route has the fewest steps.
    public static SearchResult breadthFirstSearch(char[][] maze, Point start, Point exit) {
        validateSearch(maze, start, exit);
        boolean[][] visited = new boolean[maze.length][maze[0].length];
        int[][] parent = parentGrid(maze.length, maze[0].length);
        List<Point> order = new ArrayList<Point>();
        ArrayDeque<Point> queue = new ArrayDeque<Point>();
        visited[start.row][start.col] = true;
        queue.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.remove();
            order.add(current);
            if (current.equals(exit)) {
                break;
            }
            for (Point next : neighbors(current, maze.length, maze[0].length)) {
                if (!visited[next.row][next.col] && isOpen(maze[next.row][next.col])) {
                    visited[next.row][next.col] = true;
                    parent[next.row][next.col] = encode(current, maze[0].length);
                    queue.add(next);
                }
            }
        }
        return result(maze, start, exit, parent, order, null);
    }

    // ALGORITHM: Iterative Depth-First Search (DFS).
    // A LIFO stack follows one branch deeply and backtracks when it reaches a dead end.
    public static SearchResult depthFirstSearch(char[][] maze, Point start, Point exit) {
        validateSearch(maze, start, exit);
        boolean[][] visited = new boolean[maze.length][maze[0].length];
        int[][] parent = parentGrid(maze.length, maze[0].length);
        List<Point> order = new ArrayList<Point>();
        ArrayDeque<Frame> stack = new ArrayDeque<Frame>();
        visited[start.row][start.col] = true;
        order.add(start);
        stack.push(new Frame(start, neighbors(start, maze.length, maze[0].length)));

        while (!stack.isEmpty()) {
            Frame frame = stack.peek();
            if (frame.point.equals(exit)) {
                break;
            }
            if (frame.nextNeighbor >= frame.neighbors.size()) {
                stack.pop();
                continue;
            }

            Point next = frame.neighbors.get(frame.nextNeighbor++);
            if (!visited[next.row][next.col] && isOpen(maze[next.row][next.col])) {
                visited[next.row][next.col] = true;
                parent[next.row][next.col] = encode(frame.point, maze[0].length);
                order.add(next);
                stack.push(new Frame(next, neighbors(next, maze.length, maze[0].length)));
            }
        }
        return result(maze, start, exit, parent, order, null);
    }

    // ALGORITHM: Bidirectional Breadth-First Search.
    // BFS expands from the start and exit until the two search trees meet.
    public static SearchResult bidirectionalBreadthFirstSearch(
            char[][] maze, Point start, Point exit) {
        validateSearch(maze, start, exit);
        if (start.equals(exit)) {
            return singleCellResult(start, null);
        }

        boolean[][] fromStart = new boolean[maze.length][maze[0].length];
        boolean[][] fromExit = new boolean[maze.length][maze[0].length];
        boolean[][] recorded = new boolean[maze.length][maze[0].length];
        int[][] startParent = parentGrid(maze.length, maze[0].length);
        int[][] exitParent = parentGrid(maze.length, maze[0].length);
        List<Point> order = new ArrayList<Point>();
        ArrayDeque<Point> startQueue = new ArrayDeque<Point>();
        ArrayDeque<Point> exitQueue = new ArrayDeque<Point>();
        fromStart[start.row][start.col] = true;
        fromExit[exit.row][exit.col] = true;
        startQueue.add(start);
        exitQueue.add(exit);

        Point meeting = null;
        boolean expandStart = true;
        while (!startQueue.isEmpty() && !exitQueue.isEmpty() && meeting == null) {
            ArrayDeque<Point> queue = expandStart ? startQueue : exitQueue;
            boolean[][] ownVisited = expandStart ? fromStart : fromExit;
            boolean[][] otherVisited = expandStart ? fromExit : fromStart;
            int[][] ownParent = expandStart ? startParent : exitParent;
            int layerSize = queue.size();

            for (int index = 0; index < layerSize && meeting == null; index++) {
                Point current = queue.remove();
                record(current, recorded, order);
                for (Point next : neighbors(current, maze.length, maze[0].length)) {
                    if (!isOpen(maze[next.row][next.col])
                            || ownVisited[next.row][next.col]) {
                        continue;
                    }
                    ownVisited[next.row][next.col] = true;
                    ownParent[next.row][next.col] = encode(current, maze[0].length);
                    queue.add(next);
                    if (otherVisited[next.row][next.col]) {
                        meeting = next;
                        record(next, recorded, order);
                        break;
                    }
                }
            }
            expandStart = !expandStart;
        }

        List<Point> path = new ArrayList<Point>();
        if (meeting != null) {
            path.addAll(reconstructPath(start, meeting, startParent, maze[0].length));
            int code = exitParent[meeting.row][meeting.col];
            while (code >= 0) {
                Point point = decode(code, maze[0].length);
                path.add(point);
                if (point.equals(exit)) {
                    break;
                }
                code = exitParent[point.row][point.col];
            }
        }
        return new SearchResult(path, order, totalCost(path, null));
    }

    // ALGORITHM: Greedy Best-First Search.
    // Prioritizes Manhattan distance to the exit; it is not guaranteed optimal.
    public static SearchResult greedyBestFirstSearch(
            char[][] maze, int[][] terrainCosts, Point start, Point exit) {
        return prioritySearch(maze, terrainCosts, start, exit, SearchMode.GREEDY);
    }

    // ALGORITHM: Dijkstra's Algorithm.
    // Always expands the route with the lowest accumulated terrain cost.
    public static SearchResult dijkstraSearch(
            char[][] maze, int[][] terrainCosts, Point start, Point exit) {
        return prioritySearch(maze, terrainCosts, start, exit, SearchMode.DIJKSTRA);
    }

    // ALGORITHM: A* Search.
    // Prioritizes accumulated cost plus Manhattan distance to the exit.
    public static SearchResult aStarSearch(
            char[][] maze, int[][] terrainCosts, Point start, Point exit) {
        return prioritySearch(maze, terrainCosts, start, exit, SearchMode.A_STAR);
    }

    /** Shared priority-queue engine used by Greedy, Dijkstra, and A*. */
    private static SearchResult prioritySearch(char[][] maze, int[][] costs,
                                               Point start, Point exit, SearchMode mode) {
        validateSearch(maze, start, exit);
        validateCosts(maze, costs);
        if (start.equals(exit)) {
            return singleCellResult(start, costs);
        }

        int rows = maze.length;
        int cols = maze[0].length;
        int[][] bestCost = new int[rows][cols];
        int[][] parent = parentGrid(rows, cols);
        boolean[][] closed = new boolean[rows][cols];
        for (int[] row : bestCost) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }

        PriorityQueue<SearchNode> frontier = new PriorityQueue<SearchNode>(
                Comparator.comparingInt((SearchNode node) -> node.priority)
                        .thenComparingInt(node -> node.heuristic));
        List<Point> order = new ArrayList<Point>();
        bestCost[start.row][start.col] = 0;
        int startHeuristic = manhattanDistance(start, exit);
        frontier.add(new SearchNode(start, 0,
                priority(mode, 0, startHeuristic), startHeuristic));

        while (!frontier.isEmpty()) {
            SearchNode node = frontier.remove();
            Point current = node.point;
            if (closed[current.row][current.col]
                    || node.cost != bestCost[current.row][current.col]) {
                continue;
            }
            closed[current.row][current.col] = true;
            order.add(current);
            if (current.equals(exit)) {
                break;
            }

            for (Point next : neighbors(current, rows, cols)) {
                if (!isOpen(maze[next.row][next.col]) || closed[next.row][next.col]) {
                    continue;
                }
                int nextCost = node.cost + costs[next.row][next.col];
                if (nextCost >= bestCost[next.row][next.col]) {
                    continue;
                }
                bestCost[next.row][next.col] = nextCost;
                parent[next.row][next.col] = encode(current, cols);
                int heuristic = manhattanDistance(next, exit);
                frontier.add(new SearchNode(next, nextCost,
                        priority(mode, nextCost, heuristic), heuristic));
            }
        }
        return result(maze, start, exit, parent, order, costs);
    }

    private static int priority(SearchMode mode, int cost, int heuristic) {
        if (mode == SearchMode.GREEDY) {
            return heuristic;
        }
        if (mode == SearchMode.A_STAR) {
            return cost + heuristic;
        }
        return cost;
    }

    private static List<Integer> roomCoordinates(int size) {
        List<Integer> coordinates = new ArrayList<Integer>();
        for (int coordinate = 1; coordinate < size - 1; coordinate += 2) {
            coordinates.add(coordinate);
        }
        int lastInterior = size - 2;
        if (coordinates.get(coordinates.size() - 1) != lastInterior) {
            coordinates.add(lastInterior);
        }
        return coordinates;
    }

    private static List<Point> uncarvedRooms(Point current, List<Integer> coordinates,
                                             boolean[][] carved) {
        List<Point> candidates = new ArrayList<Point>();
        int rowIndex = coordinates.indexOf(current.row);
        int colIndex = coordinates.indexOf(current.col);
        if (rowIndex < 0 || colIndex < 0) {
            return candidates;
        }
        for (int[] direction : DIRECTIONS) {
            int nextRow = rowIndex + direction[0];
            int nextCol = colIndex + direction[1];
            if (nextRow >= 0 && nextRow < coordinates.size()
                    && nextCol >= 0 && nextCol < coordinates.size()) {
                Point next = new Point(coordinates.get(nextRow), coordinates.get(nextCol));
                if (!carved[next.row][next.col]) {
                    candidates.add(next);
                }
            }
        }
        return candidates;
    }

    /** Loop-braiding step: opens selected walls between existing corridors. */
    private static void openAlternateRoutes(char[][] maze, Random random) {
        for (int row = 1; row < maze.length - 1; row++) {
            for (int col = 1; col < maze[0].length - 1; col++) {
                if (maze[row][col] != '#' || random.nextDouble() >= 0.12) {
                    continue;
                }
                boolean horizontal = maze[row][col - 1] != '#'
                        && maze[row][col + 1] != '#';
                boolean vertical = maze[row - 1][col] != '#'
                        && maze[row + 1][col] != '#';
                if (horizontal || vertical) {
                    maze[row][col] = '.';
                }
            }
        }
    }

    private static SearchResult result(char[][] maze, Point start, Point exit, int[][] parent,
                                       List<Point> order, int[][] costs) {
        List<Point> path = reconstructPath(start, exit, parent, maze[0].length);
        return new SearchResult(path, order, totalCost(path, costs));
    }

    private static SearchResult singleCellResult(Point point, int[][] costs) {
        List<Point> path = new ArrayList<Point>();
        path.add(point);
        return new SearchResult(path, path, totalCost(path, costs));
    }

    private static List<Point> reconstructPath(Point start, Point exit,
                                               int[][] parent, int cols) {
        List<Point> reversed = new ArrayList<Point>();
        int row = exit.row;
        int col = exit.col;
        while (row >= 0 && col >= 0) {
            reversed.add(new Point(row, col));
            if (row == start.row && col == start.col) {
                Collections.reverse(reversed);
                return reversed;
            }
            int code = parent[row][col];
            if (code < 0) {
                return new ArrayList<Point>();
            }
            row = code / cols;
            col = code % cols;
        }
        return new ArrayList<Point>();
    }

    private static int totalCost(List<Point> path, int[][] costs) {
        int total = 0;
        for (int index = 1; index < path.size(); index++) {
            Point point = path.get(index);
            total += costs == null ? 1 : costs[point.row][point.col];
        }
        return total;
    }

    private static int[][] parentGrid(int rows, int cols) {
        int[][] parent = new int[rows][cols];
        for (int[] row : parent) {
            Arrays.fill(row, -1);
        }
        return parent;
    }

    private static List<Point> neighbors(Point current, int rows, int cols) {
        List<Point> result = new ArrayList<Point>(4);
        for (int[] direction : DIRECTIONS) {
            int row = current.row + direction[0];
            int col = current.col + direction[1];
            if (row >= 0 && row < rows && col >= 0 && col < cols) {
                result.add(new Point(row, col));
            }
        }
        return result;
    }

    private static void record(Point point, boolean[][] recorded, List<Point> order) {
        if (!recorded[point.row][point.col]) {
            recorded[point.row][point.col] = true;
            order.add(point);
        }
    }

    private static int manhattanDistance(Point first, Point second) {
        return Math.abs(first.row - second.row) + Math.abs(first.col - second.col);
    }

    private static int encode(Point point, int cols) {
        return point.row * cols + point.col;
    }

    private static Point decode(int code, int cols) {
        return new Point(code / cols, code % cols);
    }

    private static boolean isOpen(char cell) {
        return cell != '#';
    }

    private static void validateSearch(char[][] maze, Point start, Point exit) {
        validateMaze(maze);
        validatePoint(start, maze.length, maze[0].length, "start");
        validatePoint(exit, maze.length, maze[0].length, "exit");
        if (!isOpen(maze[start.row][start.col]) || !isOpen(maze[exit.row][exit.col])) {
            throw new IllegalArgumentException("Start and exit must be open cells.");
        }
    }

    private static void validateMaze(char[][] maze) {
        if (maze == null || maze.length == 0 || maze[0] == null || maze[0].length == 0) {
            throw new IllegalArgumentException("Maze must not be empty.");
        }
        int cols = maze[0].length;
        for (char[] row : maze) {
            if (row == null || row.length != cols) {
                throw new IllegalArgumentException("Maze must be rectangular.");
            }
        }
    }

    private static void validatePoint(Point point, int rows, int cols, String name) {
        if (point == null || point.row < 0 || point.row >= rows
                || point.col < 0 || point.col >= cols) {
            throw new IllegalArgumentException(name + " must be inside the maze.");
        }
    }

    private static void validateCosts(char[][] maze, int[][] costs) {
        if (costs == null || costs.length != maze.length) {
            throw new IllegalArgumentException("Terrain costs must match the maze.");
        }
        for (int row = 0; row < maze.length; row++) {
            if (costs[row] == null || costs[row].length != maze[0].length) {
                throw new IllegalArgumentException("Terrain costs must match the maze.");
            }
            for (int cost : costs[row]) {
                if (cost < 1) {
                    throw new IllegalArgumentException(
                            "Terrain costs must be at least 1 for A* to remain optimal.");
                }
            }
        }
    }

    private enum SearchMode {
        GREEDY, DIJKSTRA, A_STAR
    }

    private static final class Frame {
        final Point point;
        final List<Point> neighbors;
        int nextNeighbor;

        Frame(Point point, List<Point> neighbors) {
            this.point = point;
            this.neighbors = neighbors;
        }
    }

    private static final class SearchNode {
        final Point point;
        final int cost;
        final int priority;
        final int heuristic;

        SearchNode(Point point, int cost, int priority, int heuristic) {
            this.point = point;
            this.cost = cost;
            this.priority = priority;
            this.heuristic = heuristic;
        }
    }

    /** A zero-based maze coordinate. */
    public static final class Point {
        public final int row;
        public final int col;

        public Point(int row, int col) {
            this.row = row;
            this.col = col;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Point)) {
                return false;
            }
            Point point = (Point) other;
            return row == point.row && col == point.col;
        }

        @Override
        public int hashCode() {
            return 31 * row + col;
        }

        @Override
        public String toString() {
            return "(" + row + ", " + col + ")";
        }
    }

    /** Contains the route, visit order, and terrain cost of a search result. */
    public static final class SearchResult {
        public final List<Point> path;
        public final List<Point> visitedOrder;
        public final int totalCost;

        private SearchResult(List<Point> path, List<Point> visitedOrder, int totalCost) {
            this.path = Collections.unmodifiableList(new ArrayList<Point>(path));
            this.visitedOrder =
                    Collections.unmodifiableList(new ArrayList<Point>(visitedOrder));
            this.totalCost = totalCost;
        }

        public boolean found() {
            return !path.isEmpty();
        }
    }
}
