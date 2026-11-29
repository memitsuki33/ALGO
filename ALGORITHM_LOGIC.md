# Algorithm Logic Reference

This file explains the algorithms used by the Maze Escape project. It is a standalone
reference and is not loaded or compiled by the game.

## Grid and movement rules

The maze is represented by a 2D character array:

- `#` is a wall.
- `.` is an open corridor.
- `S` is the start cell.
- `E` is the exit cell.

At each cell, the algorithms check the four adjacent neighbors: up, right, down,
and left. A neighbor is usable only if it is inside the maze and is not a wall.
Parent coordinates are stored when a cell is first reached so the final route can
be reconstructed from the exit to the start.

Weighted terrain also has a cost grid:

- Normal open cells cost 1.
- Some open cells cost 3.
- Difficult open cells cost 7.

BFS and DFS treat terrain as unweighted, while Greedy Best-First, Dijkstra, and
A* use the terrain cost grid.

## Maze generation

The generator uses randomized iterative backtracking:

1. Fill the whole grid with walls.
2. Choose the room coordinates `(1, 1)`.
3. Push `(1, 1)` onto a stack and mark it carved.
4. While the stack is not empty:
   - Examine the unvisited rooms immediately above, right, below, and left.
   - Shuffle the available candidates randomly.
   - If no candidate exists, pop the current room from the stack.
   - Otherwise, carve the wall between the current room and the selected room.
   - Mark the selected room as carved and push it onto the stack.
5. Randomly open some internal walls to create loops and alternate routes.
6. Replace the starting room with `S` and the opposite corner room with `E`.
7. Open two approaches to the exit and preserve the outer wall.

The stack makes backtracking iterative instead of recursive. The result is always
connected, but each generated maze has a different corridor layout.

## Breadth-First Search (BFS)

BFS uses a FIFO queue and explores all cells at the current distance before moving
to farther cells.

```text
mark start as visited
queue <- start

while queue is not empty:
    current <- remove first cell from queue
    record current as visited

    if current is the exit:
        stop and reconstruct the path

    for each adjacent neighbor:
        if neighbor is open and not visited:
            mark neighbor as visited
            save current as neighbor's parent
            add neighbor to the back of the queue
```

Because every move has equal depth cost, BFS finds a shortest-hop route in an
unweighted maze.

## Depth-First Search (DFS)

DFS uses a LIFO stack of search frames. Each frame remembers the current cell and
the next neighbor that must be checked.

```text
mark start as visited
push a frame for start onto the stack

while stack is not empty:
    frame <- stack top
    current <- frame.point
    record current as visited

    if current is the exit:
        stop and reconstruct the path

    if frame has no remaining neighbors:
        pop the frame
    else:
        next <- frame.next neighbor
        if next is open and not visited:
            mark next as visited
            save current as next's parent
            push a frame for next
```

DFS follows a branch deeply before backtracking. It finds a valid route if one
exists, but it does not guarantee the shortest route.

## Bidirectional BFS

Bidirectional BFS starts one search from `S` and another search from `E`. The
searches alternate between their queues until a cell belongs to both search
trees.

```text
startQueue <- start
exitQueue <- exit
mark both starting cells as visited

while neither queue is empty and no meeting cell exists:
    expand one layer from the start queue
    if a visited exit-side cell is reached:
        set it as the meeting cell
        stop

    expand one layer from the exit queue
    if a visited start-side cell is reached:
        set it as the meeting cell
        stop
```

The final route is the start-to-meeting parent route followed by the
meeting-to-exit parent route. As both searches use breadth-first expansion,
the meeting route is a shortest route in an unweighted maze.

## Greedy Best-First Search

Greedy Best-First Search uses a priority queue ordered by the Manhattan distance
from the current cell to the exit.

```text
priority(cell) = |cell.row - exit.row| + |cell.col - exit.col|
```

```text
add start to the priority queue

while the queue is not empty:
    remove the cell with the smallest heuristic

    if the cell was already closed:
        skip it

    mark the cell as closed and record it as visited

    if it is the exit:
        stop and reconstruct the path

    for each open neighbor:
        if it is not closed:
            add it with its Manhattan distance as priority
```

The heuristic aggressively follows the general direction of the exit, so this
algorithm is fast on some mazes but does not guarantee the shortest or lowest-cost
route.

## Dijkstra's Algorithm

Dijkstra's Algorithm prioritizes the lowest distance or cost accumulated from the
start.

```text
distance(start) = 0
priority(cell) = distance(cell)
```

```text
add start to the priority queue

while the queue is not empty:
    remove the cell with the smallest distance

    if the cell is closed or has an outdated distance:
        skip it

    mark the cell as closed and record it as visited

    if it is the exit:
        stop and reconstruct the path

    for each open neighbor:
        proposedCost = distance(current) + terrainCost(neighbor)

        if proposedCost is lower than distance(neighbor):
            distance(neighbor) = proposedCost
            save current as neighbor's parent
            add neighbor with priority proposedCost
```

Dijkstra's algorithm considers every route cost. It guarantees a lowest-cost route
when all terrain costs are nonnegative.

## A* Search

A* combines the known cost from the start with an estimated cost to the exit:

```text
heuristic(cell) = Manhattan distance from cell to exit
priority(cell) = distanceFromStart(cell) + heuristic(cell)
```

```text
add start to the priority queue

while the queue is not empty:
    remove the cell with the smallest f-score

    if the cell is closed or has an outdated distance:
        skip it

    mark the cell as closed and record it as visited

    if it is the exit:
        stop and reconstruct the path

    for each open neighbor:
        proposedCost = distance(current) + terrainCost(neighbor)

        if proposedCost is lower than distance(neighbor):
            distance(neighbor) = proposedCost
            save current as neighbor's parent
            heuristic = Manhattan distance(neighbor, exit)
            priority = proposedCost + heuristic
            add neighbor to the queue
```

The Manhattan heuristic is admissible because horizontal and vertical moves cost at
least 1 and it never overestimates the remaining move distance. A* therefore finds
a lowest-cost route while usually visiting fewer cells than Dijkstra.

## Route reconstruction

Every successful search stores a parent for each reached cell:

```text
route <- empty list
current <- exit

while current is not start:
    add current to route
    current <- parent(current)

add start to route
reverse route
```

The reversed list is the route from `S` to `E`.
