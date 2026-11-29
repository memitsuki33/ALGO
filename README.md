# Maze Escape

A Java Swing application for generating and exploring mazes with Breadth-First Search (BFS) and Depth-First Search (DFS).
It uses only Java's standard libraries and can be compiled and launched with the included Windows batch file.

## Requirements

- JDK 8 or newer
- Windows Command Prompt (or PowerShell)

## Run the application

1. Keep `Main.java` and `run.bat` in the same folder.
2. Make sure `javac` and `java` are available on your `PATH`.
3. Double-click `run.bat`, or open a terminal in the project folder and run:

   ```bat
   run.bat
   ```

The batch file compiles `Main.java` and starts the application. You can also compile and run manually:

```bat
javac Main.java
java Main
```

## Using the application

1. Choose a maze size: 5x5, 10x10, 20x20, 30x30, or 50x50.
2. Select **Generate Maze** to create a new maze.
3. Select **Solve with BFS** or **Solve with DFS** to watch the search.
4. Read the metrics displayed below the maze after the animation finishes.

The start and exit are inside the maze, near opposite corners. The outer wall is exactly one cell thick, and the finish cell has two open approaches. Every generated maze randomizes its corridor layout; even-sized mazes do not force open corridors along the bottom or right interior edges. Each grid cell is drawn exactly once, with cell boundaries calculated to fill the board evenly.

The colors indicate:

- Berry gray: wall
- Mint green: start
- Rose pink: exit
- Black: open floor
- Sky blue: visited cell
- Star gold: final path

The interface uses a playful pastel palette, rounded panels, and rounded maze cells for a pink, starry adventure feel. The colors and shapes are drawn directly in Java; no external artwork or libraries are required.

## Algorithms and design paradigm

The lesson's four design paradigms are **iterative, recursive, brute force, and divide and conquer**. This project primarily demonstrates the **iterative** paradigm:

- **Maze generation:** iterative backtracking uses a stack to carve passages.
- **BFS:** iteratively processes cells from a FIFO queue. It finds a shortest path when each move has equal cost.
- **DFS:** iteratively explores one corridor at a time using a LIFO stack of traversal frames. It finds a path, but that path is not necessarily the shortest.

BFS and DFS are search algorithms; in this project, they are implemented iteratively. The project does not use recursion or divide and conquer. It also does not implement a separate brute-force algorithm that tries every possible path.

## Implementation notes

- `SwingWorker` runs the search away from Swing's event-dispatch thread so the interface remains responsive.
- A Swing `Timer` animates the ordered list of visited cells after the search completes.
- BFS marks cells when they enter its queue. DFS records a cell's next neighbor in its stack frame so it explores a branch completely before backtracking.
- Both searches record parent cells so the final route can be reconstructed from the exit back to the start without jumps or wall crossings.
- The maze generator uses randomized iterative backtracking, then opens a small randomized subset of internal walls to add loops and alternative routes. Each generation produces a fresh connected layout while keeping the perimeter as ordinary wall cells.
- Cell size is calculated from the visualization panel's available width and height.
- Execution time is measured with `System.nanoTime()`.
- Memory reports the JVM's used heap (`totalMemory() - freeMemory()`) after the search. It is an approximate process-wide snapshot, not the exact memory allocated by BFS or DFS alone.
- The visited count is the number of cells removed from the queue or stack and processed before the search stops.

## Project files

```text
Main.java             Swing UI, maze generation, searches, drawing, and metrics
run.bat               Compiles Main.java and launches the program
README.md             Project and lesson documentation
ALGORITHM_LOGIC.md    Standalone algorithm explanations; not used by the game
AlgorithmLogic.java   Standalone Java examples for maze generation and searches
```
