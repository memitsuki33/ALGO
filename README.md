# Maze Escape

A Java Swing application for generating and exploring mazes with Breadth-First Search (BFS) and Depth-First Search (DFS).
It uses only Java's standard libraries and can be compiled and launched with the included Windows batch file.

## Requirements

- JDK 8 or newer
- Windows Command Prompt (or PowerShell)
- Windows 10 or newer (for Windows Media Foundation MP3 playback)

## Run the application

1. Keep `Main.java` and `run.bat` in the same folder.
2. Make sure `javac` and `java` are available on your `PATH`.
3. Double-click `run.bat`, or open a terminal in the project folder and run:

   ```bat
   run.bat
   ```

The batch file compiles `Main.java` and starts the application. It also starts the supplied MP3 on a loop; use the **Music: On/Off** button to control it. Playback is stopped when the application closes. Keep the background music and both PowerShell audio scripts in the project folder. The maze-completion sound is read from `%USERPROFILE%\Downloads\pokemon-red_blue_yellow-level-up-sound-effect.mp3`; place the supplied file there. You can also compile and run manually:

```bat
javac Main.java
java Main
```

## Using the application

On startup, a **MAZE ESCAPE** title screen appears for five seconds, followed by a centered arcade-style main menu with a maze-size selector and full-width controls. Choose a size and select **Generate Maze** to enter the game; the side panels and BFS/DFS controls appear with the maze. Background music can be toggled from the menu or game controls.

1. Choose a maze size: 5x5, 10x10, 20x20, 30x30, or 50x50.
2. Select **Generate Maze** to create a new maze.
3. Move the green pixel player from the start to the exit with **W/A/S/D** or the **arrow keys**. Successful moves play a short retro sound; walls block movement.
4. Select **Solve with BFS** or **Solve with DFS** to watch either search. Each plays a distinct original arcade loop throughout solving; after the path is highlighted, the player automatically follows it to the exit.
5. Read the individual search metrics displayed below the maze after the animation finishes.

Reaching the exit manually or completing a successful BFS/DFS solve pauses the background music while the supplied level-up MP3 plays, resumes the music after playback, and opens an arcade-style **MAZE COMPLETED!!!** modal. The modal compares BFS and DFS execution time, visited cells, allocated memory, and path length; any algorithm not run on the current maze is shown as **N/A**. Choose **Restart** to replay the same maze with the comparison cleared, or choose a size and generate a new maze. After a search finishes, the controls are enabled again; player movement stays locked until the maze is restarted or regenerated.

The start and exit are inside the maze, near opposite corners. The outer wall is exactly one cell thick, and the finish cell has two open approaches. Every generated maze randomizes its corridor layout; even-sized mazes do not force open corridors along the bottom or right interior edges. Each grid cell is drawn exactly once, with cell boundaries calculated to fill the board evenly.

The colors indicate:

- Brown brick: wall
- Green: start
- Red: exit
- Green pixel sprite: player
- Black: open cell
- Blue: visited cell
- Gold: final path

The game screen uses a wide landscape layout, with controls and keyboard instructions in a left sidebar, the maze centered, and vertically stacked run metrics in a right sidebar. The sidebars use translucent dark backgrounds with pixel-like orange frames, and the maze board has a matching frame. The game-screen title banner and bottom status bar have been removed; the BFS/DFS comparison appears in the completion dialog. A black playfield extends behind the sidebars. Its dark arcade palette, shaded brick tiles, and enlarged crisp console typography are drawn directly in Java; no external artwork or libraries are required.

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
- Execution time uses one warm-up run followed by five measured runs on the same maze; the displayed **Execution Time** is their median. Each run includes search setup, traversal, and path reconstruction, but excludes UI animation. This reduces one-off timing noise, though small mazes and normal JVM/OS activity can still cause variation.
- **Memory Allocated** is measured for the search worker thread using the JVM's per-thread allocation counter. It reports the median bytes allocated during the measured search runs (including temporary objects and path reconstruction), converted to KB. It is not peak live/retained memory and does not include UI allocations.
- Both searches also keep visited-cell and parent grids plus an ordered visit list, so their overall auxiliary space is O(V). Allocation totals can differ due to implementation details and the amount of work performed; they are not a direct measurement of peak memory retained at one time.
- The visited count is the number of cells removed from the queue or stack and processed before the search stops.

## Project files

```text
Main.java                           Swing UI, maze generation, BFS, DFS, drawing, and metrics
run.bat                             Compiles Main.java and launches the program
play-music.ps1                      Loops the background MP3 using Windows Media Foundation
play-sound-effect.ps1               Plays the maze-completion MP3 once
Trap adventure 2 world 1 OST.mp3    Background music
README.md                           Project and lesson documentation
```
