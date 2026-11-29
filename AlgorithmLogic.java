import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.Stack;

/**
 * Standalone educational reference for the maze algorithms.
 *
 * This file is not referenced by Main.java or run.bat. The game uses its own
 * implementation, which keeps this file separate from the playable application.
 *
 * Maze representation:
 * - '#' is a wall
 * - '.' is an open passage
 * - 'S' is the start
 * - 'E' is the exit
 */
public final class AlgorithmLogic {
    private AlgorithmLogic() {
    }

    public static final class Point {
        public final int row;
        public final int col;

        public Point(int row, int col) {
            this.row = row;
            this.col = col;
        }
    }

    public static final class SearchResult {
        public final List<Point> visitedOrder;
        public final List<Point> path;
        public final boolean found;

        public SearchResult(List<Point> visitedOrder, List<Point> path, boolean found) {
            this.visitedOrder = visitedOrder;
            this.path = path;
            this.found = found;
        }
    }

    /**
     * Breadth-First Search (BFS) uses a FIFO queue.
     *
     * 1. Mark the start as visited and add it to the queue.
     * 2. Remove the oldest cell from the queue.
     * 3. If it is the exit, stop.
     * 4. Add every unvisited, non-wall neighbor to the queue.
     * 5. Repeat until the queue is empty or the exit is found.
     *
     * For an unweighted grid, the first exit found is at the shortest number
     * of moves. Time and space complexity are O(rows * cols).
     */
    public static SearchResult breadthFirstSearch(char[][] maze, Point start, Point exit) {
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        Point[][] parent = new Point[rows][cols];
        Queue<Point> queue = new ArrayDeque<Point>();
        List<Point> visitedOrder = new ArrayList<Point>();

        queue.add(start);
        visited[start.row][start.col] = true;
        parent[start.row][start.col] = null;
        boolean found = false;

        while (!queue.isEmpty()) {
            Point current = queue.remove();
            visitedOrder.add(current);

            if (samePoint(current, exit)) {
                found = true;
                break;
            }

            for (Point next : neighbors(current, rows, cols)) {
                if (!visited[next.row][next.col] && maze[next.row][next.col] != '#') {
                    visited[next.row][next.col] = true;
                    parent[next.row][next.col] = current;
                    queue.add(next);
                }
            }
        }

        List<Point> path = found
                ? reconstructPath(start, exit, parent)
                : new ArrayList<Point>();
        return new SearchResult(visitedOrder, path, found);
    }

    /**
     * Depth-First Search (DFS) uses a LIFO stack.
     *
     * 1. Mark the start as visited and push its search frame.
     * 2. Examine the current cell's next unvisited neighbor.
     * 3. Move into an open neighbor and push another frame.
     * 4. If a frame has no unvisited neighbors, pop it to backtrack.
     * 5. Repeat until the exit is found or the stack is empty.
     *
     * DFS always finds a path when one exists, but it does not guarantee the
     * shortest path. Time and space complexity are O(rows * cols).
     */
    public static SearchResult depthFirstSearch(char[][] maze, Point start, Point exit) {
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        Point[][] parent = new Point[rows][cols];
        Stack<Frame> stack = new Stack<Frame>();
        List<Point> visitedOrder = new ArrayList<Point>();

        visited[start.row][start.col] = true;
        parent[start.row][start.col] = null;
        stack.push(new Frame(start, neighbors(start, rows, cols)));
        visitedOrder.add(start);
        boolean found = false;

        while (!stack.isEmpty()) {
            Frame frame = stack.peek();
            Point current = frame.point;

            if (samePoint(current, exit)) {
                found = true;
                break;
            }

            if (frame.nextNeighbor >= frame.neighbors.size()) {
                stack.pop();
                continue;
            }

            Point next = frame.neighbors.get(frame.nextNeighbor++);
            if (!visited[next.row][next.col] && maze[next.row][next.col] != '#') {
                visited[next.row][next.col] = true;
                parent[next.row][next.col] = current;
                visitedOrder.add(next);
                stack.push(new Frame(next, neighbors(next, rows, cols)));
            }
        }

        List<Point> path = found
                ? reconstructPath(start, exit, parent)
                : new ArrayList<Point>();
        return new SearchResult(visitedOrder, path, found);
    }

    /**
     * Iterative maze backtracking:
     *
     * 1. Fill the grid with walls.
     * 2. Start at (1, 1) and push it onto a stack.
     * 3. Choose a random unvisited room two cells away.
     * 4. Open the wall between the rooms and move to the new room.
     * 5. If no room is available, backtrack by popping the stack.
     * 6. Stop when every reachable room has been explored.
     *
     * This is iterative (loop-based), even though the common maze-generation
     * method is sometimes described using recursive backtracking.
     */

    private static final class Frame {
        final Point point;
        final List<Point> neighbors;
        int nextNeighbor;

        Frame(Point point, List<Point> neighbors) {
            this.point = point;
            this.neighbors = neighbors;
            this.nextNeighbor = 0;
        }
    }

    private static List<Point> neighbors(Point current, int rows, int cols) {
        List<Point> result = new ArrayList<Point>();
        if (current.row > 0) {
            result.add(new Point(current.row - 1, current.col));
        }
        if (current.col < cols - 1) {
            result.add(new Point(current.row, current.col + 1));
        }
        if (current.row < rows - 1) {
            result.add(new Point(current.row + 1, current.col));
        }
        if (current.col > 0) {
            result.add(new Point(current.row, current.col - 1));
        }
        return result;
    }

    private static boolean samePoint(Point first, Point second) {
        return first.row == second.row && first.col == second.col;
    }

    /**
     * Follow each cell's parent from the exit back to the start.
     * Reversing the result puts the route in start-to-exit order.
     */
    private static List<Point> reconstructPath(Point start, Point exit, Point[][] parent) {
        List<Point> reversed = new ArrayList<Point>();
        Point current = exit;

        while (current != null) {
            reversed.add(current);
            if (samePoint(current, start)) {
                Collections.reverse(reversed);
                return reversed;
            }
            current = parent[current.row][current.col];
        }

        return new ArrayList<Point>();
    }
}
