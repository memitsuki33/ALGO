import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.Stack;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;

public class Main extends JFrame {
    private static final Color BACKGROUND_PINK = new Color(255, 238, 246);
    private static final Color BUBBLEGUM = new Color(235, 105, 160);
    private static final Color DEEP_BERRY = new Color(118, 55, 91);
    private static final Color CREAM = new Color(255, 251, 243);
    private static final Color SOFT_PINK = new Color(255, 220, 235);
    private static final Color LAVENDER = new Color(229, 221, 255);

    private final JComboBox<Integer> sizeCombo = new JComboBox<Integer>(
            new Integer[] {5, 10, 20, 30, 50});
    private final MazePanel mazePanel = new MazePanel();
    private final JLabel timeLabel = new JLabel("Execution Time: --");
    private final JLabel visitedLabel = new JLabel("Visited Cells: --");
    private final JLabel memoryLabel = new JLabel("Memory Used: --");
    private final JLabel pathLabel = new JLabel("Path Length: --");
    private final JLabel statusLabel = new JLabel("Generate a maze or select a size.");
    private final JButton generateButton = new JButton("Generate Maze");
    private final JButton bfsButton = new JButton("Solve with BFS");
    private final JButton dfsButton = new JButton("Solve with DFS");

    private char[][] maze;
    private Timer animationTimer;
    private SwingWorker<RunResult, Void> activeWorker;

    /** Creates the main window, builds its controls, and displays an initial maze. */
    public Main() {
        super("Pink Star Maze - Maze Escape");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 900);
        setMinimumSize(new Dimension(700, 720));
        setLocationRelativeTo(null);
        buildLayout();
        generateMaze((Integer) sizeCombo.getSelectedItem());
    }

    /** Places the maze controls, visualization, metrics, and event handlers in the window. */
    private void buildLayout() {
        JPanel appPanel = new JPanel(new BorderLayout(0, 14));
        appPanel.setBackground(BACKGROUND_PINK);
        appPanel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel header = new JPanel(new BorderLayout(0, 3));
        header.setOpaque(false);
        JLabel titleLabel = new JLabel("PINK STAR MAZE");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 25));
        titleLabel.setForeground(DEEP_BERRY);
        JLabel subtitleLabel = new JLabel("A little adventure through the maze");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitleLabel.setForeground(new Color(148, 94, 126));
        header.add(titleLabel, BorderLayout.NORTH);
        header.add(subtitleLabel, BorderLayout.CENTER);

        JPanel controlsAndBoard = new JPanel(new BorderLayout(0, 12));
        controlsAndBoard.setOpaque(false);

        RoundedPanel controlPanel = new RoundedPanel(CREAM, 22);
        controlPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 12));
        JLabel sizeLabel = new JLabel("MAZE SIZE");
        sizeLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        sizeLabel.setForeground(DEEP_BERRY);
        sizeCombo.setFont(new Font("SansSerif", Font.BOLD, 13));
        sizeCombo.setForeground(DEEP_BERRY);
        sizeCombo.setBackground(Color.WHITE);
        sizeCombo.setPreferredSize(new Dimension(95, 36));
        styleButton(generateButton, BUBBLEGUM, Color.WHITE);
        styleButton(bfsButton, new Color(104, 170, 223), Color.WHITE);
        styleButton(dfsButton, new Color(158, 132, 213), Color.WHITE);

        controlPanel.add(sizeLabel);
        controlPanel.add(sizeCombo);
        controlPanel.add(generateButton);
        controlPanel.add(bfsButton);
        controlPanel.add(dfsButton);

        RoundedPanel board = new RoundedPanel(CREAM, 24);
        board.setLayout(new BorderLayout());
        board.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        board.add(mazePanel, BorderLayout.CENTER);

        controlsAndBoard.add(controlPanel, BorderLayout.NORTH);
        controlsAndBoard.add(board, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        JPanel metricsGrid = new JPanel(new GridLayout(2, 2, 9, 9));
        metricsGrid.setOpaque(false);
        metricsGrid.add(createMetricCard(timeLabel, SOFT_PINK));
        metricsGrid.add(createMetricCard(visitedLabel, new Color(222, 241, 255)));
        metricsGrid.add(createMetricCard(memoryLabel, LAVENDER));
        metricsGrid.add(createMetricCard(pathLabel, new Color(255, 239, 191)));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLabel.setForeground(DEEP_BERRY);
        footer.add(metricsGrid, BorderLayout.CENTER);
        footer.add(statusLabel, BorderLayout.SOUTH);

        generateButton.addActionListener(event -> generateMaze(
                (Integer) sizeCombo.getSelectedItem()));
        bfsButton.addActionListener(event -> solve("BFS"));
        dfsButton.addActionListener(event -> solve("DFS"));

        appPanel.add(header, BorderLayout.NORTH);
        appPanel.add(controlsAndBoard, BorderLayout.CENTER);
        appPanel.add(footer, BorderLayout.SOUTH);
        setContentPane(appPanel);
    }

    /** Applies the themed color, typography, spacing, and cursor to a control button. */
    private void styleButton(JButton button, Color background, Color foreground) {
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Creates a rounded pastel card containing one performance metric label. */
    private JPanel createMetricCard(JLabel label, Color color) {
        RoundedPanel card = new RoundedPanel(color, 18);
        card.setLayout(new BorderLayout());
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(DEEP_BERRY);
        card.setBorder(BorderFactory.createEmptyBorder(11, 13, 11, 13));
        card.add(label, BorderLayout.CENTER);
        return card;
    }

    /** Generates a maze of the selected size and resets the display and metrics. */
    private void generateMaze(int size) {
        stopAnimation();
        maze = MazeGenerator.generate(size);
        Point start = findMarker('S');
        Point exit = findMarker('E');
        mazePanel.setMaze(maze, start, exit, null, null);
        clearMetrics();
        statusLabel.setText("Maze generated: " + size + "x" + size);
    }

    /** Resets the metric labels before a new search begins. */
    private void clearMetrics() {
        timeLabel.setText("Execution Time: --");
        visitedLabel.setText("Visited Cells: --");
        memoryLabel.setText("Memory Used: --");
        pathLabel.setText("Path Length: --");
    }

    /** Runs the selected search in a background worker and starts its animation. */
    private void solve(String algorithm) {
        if (maze == null || (activeWorker != null && !activeWorker.isDone())) {
            return;
        }

        // Search off the Swing event thread so the window remains responsive.
        stopAnimation();
        clearMetrics();
        generateButton.setEnabled(false);
        bfsButton.setEnabled(false);
        dfsButton.setEnabled(false);
        statusLabel.setText(algorithm + " is calculating...");
        repaint();

        activeWorker = new SwingWorker<RunResult, Void>() {
            @Override
            /** Performs the selected maze search away from the Swing event thread. */
            protected RunResult doInBackground() {
                if ("BFS".equals(algorithm)) {
                    return solveBFS(maze, findMarker('S'), findMarker('E'));
                }
                return solveDFS(maze, findMarker('S'), findMarker('E'));
            }

            @Override
            /** Handles the completed search and reports worker errors in the window. */
            protected void done() {
                try {
                    RunResult result = get();
                    animateResult(algorithm, result);
                } catch (Exception exception) {
                    statusLabel.setText("An error occurred: " + exception.getMessage());
                    enableControls();
                }
            }
        };
        activeWorker.execute();
    }

    /** Animates visited cells, displays the final path, and updates the search metrics. */
    private void animateResult(String algorithm, RunResult result) {
        List<Point> visitedOrder = result.visitedOrder;
        List<Point> path = result.path;

        Set<Integer> visited = new HashSet<Integer>();
        Set<Integer> finalPath = new HashSet<Integer>();
        if (!path.isEmpty()) {
            for (Point point : path) {
                finalPath.add(point.row * maze[0].length + point.col);
            }
        }

        Set<Integer> animationPath = new HashSet<Integer>();
        if (visitedOrder.size() > 0) {
            statusLabel.setText(algorithm + " exploring... 0/" + visitedOrder.size());
        }
        final int[] indexHolder = new int[] {0};

        mazePanel.setAnimationState(
                visited, animationPath, findMarker('S'), findMarker('E'));

        // Larger mazes use a shorter delay to keep the animation practical.
        int delay = maze.length >= 50 ? 2 : (maze.length >= 30 ? 4 : (maze.length >= 20 ? 6 : 10));
        animationTimer = new Timer(delay, null);
        animationTimer.addActionListener(event -> {
            int currentIndex = indexHolder[0];
            if (currentIndex < visitedOrder.size()) {
                Point point = visitedOrder.get(currentIndex);
                visited.add(point.row * maze[0].length + point.col);
                indexHolder[0]++;
                statusLabel.setText(algorithm + " exploring... "
                        + indexHolder[0] + "/" + visitedOrder.size());
                mazePanel.repaint();
                return;
            }

            ((Timer) event.getSource()).stop();
            visited.clear();
            for (Point point : visitedOrder) {
                visited.add(point.row * maze[0].length + point.col);
            }
            mazePanel.setAnimationState(
                    visited, finalPath, findMarker('S'), findMarker('E'));

            timeLabel.setText(String.format("Execution Time: %.3f ms",
                    result.executionTimeNanos / 1_000_000.0));
            visitedLabel.setText("Visited Cells: " + result.visitedCount);
            memoryLabel.setText(String.format("Memory Used: %.3f KB",
                    result.memoryUsedBytes / 1024.0));
            pathLabel.setText("Path Length: " + (result.found ? result.path.size() : 0));
            statusLabel.setText(result.found
                    ? algorithm + " complete - path found!"
                    : algorithm + " complete - no path found.");
            enableControls();
            mazePanel.repaint();
        });
        animationTimer.start();
    }

    /** Stops any active search animation and restores the control buttons. */
    private void stopAnimation() {
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        enableControls();
    }

    /** Enables the buttons used to generate and solve mazes. */
    private void enableControls() {
        generateButton.setEnabled(true);
        bfsButton.setEnabled(true);
        dfsButton.setEnabled(true);
    }

    /** Finds and returns the grid coordinates of the requested marker. */
    private Point findMarker(char marker) {
        for (int row = 0; row < maze.length; row++) {
            for (int col = 0; col < maze[0].length; col++) {
                if (maze[row][col] == marker) {
                    return new Point(row, col);
                }
            }
        }
        return null;
    }

    /** Searches the maze breadth-first and returns its visited order, path, and metrics. */
    private static RunResult solveBFS(char[][] maze, Point start, Point exit) {
        long startTime = System.nanoTime();
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int[][] parent = new int[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                parent[row][col] = -1;
            }
        }

        // A FIFO queue explores cells by distance, so the first found path is shortest.
        Queue<Point> queue = new ArrayDeque<Point>();
        List<Point> visitedOrder = new ArrayList<Point>();
        queue.add(start);
        visited[start.row][start.col] = true;
        boolean found = false;

        while (!queue.isEmpty()) {
            Point current = queue.remove();
            visitedOrder.add(current);
            if (current.row == exit.row && current.col == exit.col) {
                found = true;
                break;
            }
            for (Point next : neighbors(current, rows, cols)) {
                if (!visited[next.row][next.col] && maze[next.row][next.col] != '#') {
                    visited[next.row][next.col] = true;
                    parent[next.row][next.col] = encode(current.row, current.col, cols);
                    queue.add(next);
                }
            }
        }

        long elapsed = System.nanoTime() - startTime;
        List<Point> path = found ? reconstructPath(start, exit, parent, cols) : new ArrayList<Point>();
        return new RunResult(visitedOrder.size(), elapsed, usedMemoryBytes(),
                visitedOrder, path, found);
    }

    /** Searches the maze depth-first and returns its visited order, path, and metrics. */
    private static RunResult solveDFS(char[][] maze, Point start, Point exit) {
        long startTime = System.nanoTime();
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int[][] parent = new int[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                parent[row][col] = -1;
            }
        }

        // A LIFO stack follows one branch deeply before returning to alternatives.
        Stack<SearchFrame> stack = new Stack<SearchFrame>();
        List<Point> visitedOrder = new ArrayList<Point>();
        visited[start.row][start.col] = true;
        stack.push(new SearchFrame(start, neighbors(start, rows, cols)));
        visitedOrder.add(start);
        boolean found = false;

        while (!stack.isEmpty()) {
            SearchFrame frame = stack.peek();
            Point current = frame.point;
            if (current.row == exit.row && current.col == exit.col) {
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
                parent[next.row][next.col] = encode(current.row, current.col, cols);
                visitedOrder.add(next);
                stack.push(new SearchFrame(next, neighbors(next, rows, cols)));
            }
        }

        long elapsed = System.nanoTime() - startTime;
        List<Point> path = found ? reconstructPath(start, exit, parent, cols) : new ArrayList<Point>();
        return new RunResult(visitedOrder.size(), elapsed, usedMemoryBytes(),
                visitedOrder, path, found);
    }

    /** Returns the in-bounds neighboring cells in up, right, down, left order. */
    private static List<Point> neighbors(Point current, int rows, int cols) {
        List<Point> result = new ArrayList<Point>();
        if (current.row > 0) result.add(new Point(current.row - 1, current.col));
        if (current.col < cols - 1) result.add(new Point(current.row, current.col + 1));
        if (current.row < rows - 1) result.add(new Point(current.row + 1, current.col));
        if (current.col > 0) result.add(new Point(current.row, current.col - 1));
        return result;
    }

    /** Converts a grid row and column into one integer index. */
    private static int encode(int row, int col, int cols) {
        return row * cols + col;
    }

    /** Rebuilds the route from the exit to the start using the recorded parent cells. */
    private static List<Point> reconstructPath(Point start, Point exit, int[][] parent, int cols) {
        // Follow parent links from the exit back to the start, then reverse the result.
        List<Point> reversed = new ArrayList<Point>();
        int row = exit.row;
        int col = exit.col;
        while (row >= 0 && col >= 0) {
            reversed.add(new Point(row, col));
            if (row == start.row && col == start.col) {
                break;
            }
            int code = parent[row][col];
            if (code < 0) {
                reversed.clear();
                break;
            }
            row = code / cols;
            col = code % cols;
        }
        Collections.reverse(reversed);
        return reversed;
    }

    /** Returns the JVM's current used heap size in bytes. */
    private static long usedMemoryBytes() {
        // This is the JVM's total used heap at the time of measurement, not an algorithm-only allocation count.
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    static class Point {
        final int row;
        final int col;

        /** Creates a grid coordinate from its row and column. */
        Point(int row, int col) {
            this.row = row;
            this.col = col;
        }
    }

    static class RunResult {
        final int visitedCount;
        final long executionTimeNanos;
        final long memoryUsedBytes;
        final List<Point> visitedOrder;
        final List<Point> path;
        final boolean found;

        /** Stores the search result, including path details and performance measurements. */
        RunResult(int visitedCount, long executionTimeNanos, long memoryUsedBytes,
                  List<Point> visitedOrder, List<Point> path, boolean found) {
            this.visitedCount = visitedCount;
            this.executionTimeNanos = executionTimeNanos;
            this.memoryUsedBytes = memoryUsedBytes;
            this.visitedOrder = visitedOrder;
            this.path = path;
            this.found = found;
        }
    }

    /** Stores a DFS cell and which neighboring cell should be checked next. */
    static class SearchFrame {
        final Point point;
        final List<Point> neighbors;
        int nextNeighbor;

        /** Creates a DFS frame for a cell and its neighboring cells. */
        SearchFrame(Point point, List<Point> neighbors) {
            this.point = point;
            this.neighbors = neighbors;
        }
    }

    static class MazePanel extends JPanel {
        private char[][] maze;
        private Point start;
        private Point exit;
        private Set<Integer> visited = new HashSet<Integer>();
        private Set<Integer> path = new HashSet<Integer>();

        /** Initializes the panel used to draw the maze grid. */
        MazePanel() {
            setBackground(CREAM);
            setPreferredSize(new Dimension(600, 600));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        }

        /** Replaces the displayed maze and clears or initializes its overlays. */
        void setMaze(char[][] maze, Point start, Point exit,
                     Set<Integer> visited, Set<Integer> path) {
            this.maze = maze;
            this.start = start;
            this.exit = exit;
            this.visited = visited == null ? new HashSet<Integer>() : visited;
            this.path = path == null ? new HashSet<Integer>() : path;
            repaint();
        }

        /** Updates the visited and path overlays and requests a redraw. */
        void setAnimationState(Set<Integer> visited, Set<Integer> path,
                               Point start, Point exit) {
            this.visited = visited;
            this.path = path;
            this.start = start;
            this.exit = exit;
            repaint();
        }

        @Override
        /** Paints each maze cell using colors for walls, markers, visited cells, and path. */
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (maze == null) {
                return;
            }

            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int rows = maze.length;
            int cols = maze[0].length;
            // Fit the whole grid in the panel and center it in the available space.
            int gridSize = Math.min(getWidth(), getHeight());
            int offsetX = (getWidth() - gridSize) / 2;
            int offsetY = (getHeight() - gridSize) / 2;

            for (int row = 0; row < rows; row++) {
                int y = offsetY + row * gridSize / rows;
                int cellBottom = offsetY + (row + 1) * gridSize / rows;
                for (int col = 0; col < cols; col++) {
                    int x = offsetX + col * gridSize / cols;
                    int cellRight = offsetX + (col + 1) * gridSize / cols;
                    int code = row * cols + col;
                    Color color;

                    if (maze[row][col] == '#') {
                        color = new Color(91, 67, 87);
                    } else if (start != null && row == start.row && col == start.col) {
                        color = new Color(100, 194, 137);
                    } else if (exit != null && row == exit.row && col == exit.col) {
                        color = new Color(239, 117, 145);
                    } else if (path.contains(code)) {
                        color = new Color(255, 205, 91);
                    } else if (visited.contains(code)) {
                        color = new Color(176, 218, 241);
                    } else {
                        color = new Color(255, 255, 255);
                    }

                    // Paint each cell once; the perimeter is made of normal wall cells,
                    // not an extra frame layered over the grid.
                    drawing.setColor(color);
                    drawing.fillRect(x, y, cellRight - x, cellBottom - y);
                }
            }
            drawing.dispose();
        }
    }

    /** Paints a reusable rounded panel background for the pastel interface cards. */
    static class RoundedPanel extends JPanel {
        private final Color fillColor;
        private final int cornerRadius;

        /** Creates a rounded panel with the specified fill color and corner radius. */
        RoundedPanel(Color fillColor, int cornerRadius) {
            this.fillColor = fillColor;
            this.cornerRadius = cornerRadius;
            setOpaque(false);
        }

        /** Draws the panel's smooth, rounded background behind its child components. */
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setColor(fillColor);
            drawing.fillRoundRect(0, 0, getWidth(), getHeight(),
                    cornerRadius, cornerRadius);
            drawing.dispose();
            super.paintComponent(graphics);
        }
    }

    static class MazeGenerator {
        private static final Random RANDOM = new Random();

        /** Randomly carves connected corridors with iterative backtracking. */
        static char[][] generate(int size) {
            char[][] maze = new char[size][size];
            for (int row = 0; row < size; row++) {
                for (int col = 0; col < size; col++) {
                    maze[row][col] = '#';
                }
            }

            // Include the last interior row and column so even grids do not get a second wall band.
            List<Integer> roomRows = mazeCoordinates(size);
            List<Integer> roomCols = mazeCoordinates(size);
            boolean[][] carved = new boolean[size][size];
            Stack<Point> stack = new Stack<Point>();
            Point start = new Point(1, 1);
            carved[start.row][start.col] = true;
            maze[start.row][start.col] = '.';
            stack.push(start);

            while (!stack.isEmpty()) {
                Point current = stack.peek();
                int rowIndex = roomRows.indexOf(current.row);
                int colIndex = roomCols.indexOf(current.col);
                List<Point> candidates = new ArrayList<Point>();
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex - 1, colIndex, carved);
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex, colIndex + 1, carved);
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex + 1, colIndex, carved);
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex, colIndex - 1, carved);
                Collections.shuffle(candidates, RANDOM);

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

            // Add a few randomized loops so the maze has multiple route choices.
            addBraidedPassages(maze);

            int finish = size - 2;
            // Give the finish two approaches while preserving the maze's outer wall.
            maze[finish - 1][finish] = '.';
            maze[finish][finish - 1] = '.';
            maze[start.row][start.col] = 'S';
            maze[finish][finish] = 'E';
            return maze;
        }

        /** Opens a randomized subset of internal walls between existing corridors. */
        private static void addBraidedPassages(char[][] maze) {
            for (int row = 1; row < maze.length - 1; row++) {
                for (int col = 1; col < maze[0].length - 1; col++) {
                    if (maze[row][col] != '#' || RANDOM.nextDouble() >= 0.12) {
                        continue;
                    }

                    boolean horizontalPassage = maze[row][col - 1] != '#'
                            && maze[row][col + 1] != '#';
                    boolean verticalPassage = maze[row - 1][col] != '#'
                            && maze[row + 1][col] != '#';
                    if (horizontalPassage || verticalPassage) {
                        maze[row][col] = '.';
                    }
                }
            }
        }

        /** Creates odd maze-room coordinates and appends the last interior coordinate when needed. */
        private static List<Integer> mazeCoordinates(int size) {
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

        /** Adds an unvisited neighboring maze room to the randomized DFS candidates. */
        private static void addRoomCandidate(List<Point> candidates, List<Integer> rows,
                                             List<Integer> cols, int rowIndex, int colIndex,
                                             boolean[][] carved) {
            if (rowIndex >= 0 && rowIndex < rows.size()
                    && colIndex >= 0 && colIndex < cols.size()) {
                int row = rows.get(rowIndex);
                int col = cols.get(colIndex);
                if (!carved[row][col]) {
                    candidates.add(new Point(row, col));
                }
            }
        }
    }

    /** Starts the Swing application on the event-dispatch thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            /** Creates and displays the application window. */
            public void run() {
                new Main().setVisible(true);
            }
        });
    }
}
