"use strict";
const { tokens, lines, arrIn, matIn, gridIn, bool, join, rows } = require("../lib");

const MOD = 1000000007n;
const readMat = (t) => { const R = t.int(), C = t.int(); return Array.from({ length: R }, () => t.ints(C)); };
const readGrid = (inp, at = 0) => { const L = lines(inp); const [R] = L[at].split(" ").map(Number); return L.slice(at + 1, at + 1 + R).map((x) => x.trim().split("")); };
const EDGES = (what) => `a line with m and ${what === 3 ? 3 : 2}, then m lines, one edge each`;
const edgesIn = (es, c = 2) => `${es.length} ${c}${es.length ? "\n" + es.map((e) => e.join(" ")).join("\n") : ""}`;
const randEdges = (r, n, m, directed = false) => { const set = new Set(); const es = []; let tries = 0; while (es.length < m && tries++ < m * 20) { const a = r.int(0, n - 1), b = r.int(0, n - 1); if (a === b) continue; const key = directed ? `${a},${b}` : `${Math.min(a, b)},${Math.max(a, b)}`; if (set.has(key)) continue; set.add(key); es.push([a, b]); } return es; };
const DIRS = [[1, 0], [-1, 0], [0, 1], [0, -1]];
const inb = (R, C, a, b) => a >= 0 && b >= 0 && a < R && b < C;

/** Min-heap of [key, ...]. */
class Heap { constructor() { this.a = []; } get size() { return this.a.length; } push(x) { const a = this.a; a.push(x); let i = a.length - 1; while (i) { const p = (i - 1) >> 1; if (a[p][0] <= a[i][0]) break; [a[p], a[i]] = [a[i], a[p]]; i = p; } } pop() { const a = this.a; const top = a[0]; const last = a.pop(); if (a.length) { a[0] = last; let i = 0; for (;;) { const l = 2 * i + 1, r = l + 1; let m = i; if (l < a.length && a[l][0] < a[m][0]) m = l; if (r < a.length && a[r][0] < a[m][0]) m = r; if (m === i) break; [a[m], a[i]] = [a[i], a[m]]; i = m; } } return top; } }
class DSU { constructor(n) { this.p = Array.from({ length: n }, (_, i) => i); this.s = Array(n).fill(1); } find(x) { while (this.p[x] !== x) x = this.p[x] = this.p[this.p[x]]; return x; } union(a, b) { a = this.find(a); b = this.find(b); if (a === b) return false; if (this.s[a] < this.s[b]) [a, b] = [b, a]; this.p[b] = a; this.s[a] += this.s[b]; return true; } }

function dijkstra(n, adj, src) { const d = Array(n).fill(Infinity); d[src] = 0; const h = new Heap(); h.push([0, src]); while (h.size) { const [du, u] = h.pop(); if (du > d[u]) continue; for (const [v, w] of adj[u]) if (du + w < d[v]) { d[v] = du + w; h.push([d[v], v]); } } return d; }

module.exports = [
  {
    lc: "number-of-provinces", title: "Number of Provinces", diff: "M", topics: ["Graph", "Depth-First Search", "Union Find"],
    statement: `There are n cities. isConnected[i][j] is 1 if cities i and j are directly connected, otherwise 0. A province is a group of cities that are connected directly or through other cities, and not connected to any city outside the group.

Print the number of provinces.`,
    reads: [["isConnected", "matrix"]],
    output: "The number of provinces.",
    constraints: "1 ≤ n ≤ 100\nisConnected is symmetric, with 1s on the diagonal.",
    examples: [
      { in: "3 3\n1 1 0\n1 1 0\n0 0 1", why: "Cities 0 and 1 form one province, city 2 another." },
      { in: "3 3\n1 0 0\n0 1 0\n0 0 1", why: "No connections: three provinces." },
    ],
    tests: ["1 1\n1", "4 4\n1 0 0 1\n0 1 1 0\n0 1 1 1\n1 0 1 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(40, 100); const m = Array.from({ length: n }, (_, a) => Array.from({ length: n }, (_, b) => (a === b ? 1 : 0))); for (const [a, b] of randEdges(r, n, r.int(0, i % 2 ? n : Math.floor(n / 2)))) m[a][b] = m[b][a] = 1; return matIn(m); },
    solve(inp) { const m = readMat(tokens(inp)); const d = new DSU(m.length); let c = m.length; m.forEach((row, a) => row.forEach((v, b) => { if (v && d.union(a, b)) c--; })); return String(c); },
    editorial: `Count connected components. Either run a DFS/BFS from every unvisited city (each start is a new province), or union every connected pair in a disjoint-set structure and count the roots. O(n²) for the matrix.`,
  },
  {
    lc: "number-of-islands", title: "Number of Islands", diff: "M", topics: ["Graph", "Depth-First Search", "Breadth-First Search", "Matrix"],
    statement: `A grid map has '1' for land and '0' for water. An island is a group of land cells connected horizontally or vertically; the area outside the grid is water.

Count the islands.`,
    reads: [["grid", "grid"]],
    output: "The number of islands.",
    constraints: "1 ≤ r, c ≤ 100",
    examples: [
      { in: "4 5\n11110\n11010\n11000\n00000", why: "All land cells are connected." },
      { in: "4 5\n11000\n11000\n00100\n00011", why: "Three separate islands." },
    ],
    tests: ["1 1\n0", "1 1\n1", "3 3\n101\n010\n101"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 6) : r.int(30, 100), C = i < 3 ? r.int(1, 6) : r.int(30, 100); return gridIn(Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(0.45) ? "1" : "0")).join(""))); },
    solve(inp) { const g = readGrid(inp); const R = g.length, C = g[0].length; let c = 0; for (let a = 0; a < R; a++) for (let b = 0; b < C; b++) if (g[a][b] === "1") { c++; const st = [[a, b]]; g[a][b] = "0"; while (st.length) { const [x, y] = st.pop(); for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(R, C, nx, ny) && g[nx][ny] === "1") { g[nx][ny] = "0"; st.push([nx, ny]); } } } } return String(c); },
    editorial: `Scan the grid. Each time you find a '1' that has not been visited, count a new island and flood it: DFS or BFS through neighbouring land, marking cells as visited (for example by setting them to '0'). Use an explicit stack or queue for large grids to avoid deep recursion. O(r · c).`,
  },
  {
    lc: "flood-fill", title: "Flood Fill", diff: "E", topics: ["Array", "Depth-First Search", "Breadth-First Search", "Matrix"],
    statement: `image is a grid of pixel colours. Starting at pixel (sr, sc), recolour that pixel and every pixel connected to it horizontally or vertically through pixels of the same original colour, to color.

Print the image after the fill.`,
    reads: [["image", "matrix"], ["sr", "int"], ["sc", "int"], ["color", "int"]],
    output: "The image after the fill.",
    constraints: "1 ≤ r, c ≤ 50\n0 ≤ image[i][j], color < 65536\n0 ≤ sr < r, 0 ≤ sc < c",
    examples: [
      { in: "3 3\n1 1 1\n1 1 0\n1 0 1\n1\n1\n2", why: "The connected 1s around the centre become 2; the bottom-right 1 is not connected." },
      { in: "2 3\n0 0 0\n0 0 0\n0\n0\n0", why: "The colour does not change." },
    ],
    tests: ["1 1\n5\n0\n0\n7", "2 2\n1 2\n2 1\n0\n0\n3"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(20, 50), C = i < 3 ? r.int(1, 5) : r.int(20, 50); return `${matIn(Array.from({ length: R }, () => r.arr(C, 0, 2)))}\n${r.int(0, R - 1)}\n${r.int(0, C - 1)}\n${r.int(0, 3)}`; },
    solve(inp) { const t = tokens(inp); const m = readMat(t); const sr = t.int(), sc = t.int(), col = t.int(); const old = m[sr][sc]; if (old !== col) { const st = [[sr, sc]]; m[sr][sc] = col; while (st.length) { const [x, y] = st.pop(); for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(m.length, m[0].length, nx, ny) && m[nx][ny] === old) { m[nx][ny] = col; st.push([nx, ny]); } } } } return rows(m); },
    editorial: `Remember the original colour of the start pixel. If it already equals color, nothing changes (and without this check the fill would loop forever). Otherwise DFS or BFS from the start, recolouring every neighbour that still has the original colour. O(r · c).`,
  },
  {
    lc: "number-of-enclaves", title: "Number of Enclaves", diff: "M", topics: ["Array", "Depth-First Search", "Breadth-First Search", "Matrix"],
    statement: `In a grid, 1 is land and 0 is sea. From a land cell you can walk to a neighbouring land cell (up, down, left, right) or off the grid if you stand on its border.

Count the land cells from which you can never walk off the grid.`,
    reads: [["grid", "matrix"]],
    output: "The number of enclosed land cells.",
    constraints: "1 ≤ r, c ≤ 100",
    examples: [
      { in: "4 4\n0 0 0 0\n1 0 1 0\n0 1 1 0\n0 0 0 0", why: "The three land cells in the middle are enclosed; the 1 on the left border is not." },
      { in: "4 4\n0 1 1 0\n0 0 1 0\n0 0 1 0\n0 0 0 0", why: "All land connects to the top border." },
    ],
    tests: ["1 1\n1", "3 3\n1 1 1\n1 1 1\n1 1 1", "3 3\n0 0 0\n0 1 0\n0 0 0"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 6) : r.int(30, 100), C = i < 3 ? r.int(1, 6) : r.int(30, 100); return matIn(Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(0.55) ? 1 : 0)))); },
    solve(inp) { const g = readMat(tokens(inp)); const R = g.length, C = g[0].length; const st = []; for (let a = 0; a < R; a++) for (let b = 0; b < C; b++) if ((a === 0 || b === 0 || a === R - 1 || b === C - 1) && g[a][b]) { g[a][b] = 0; st.push([a, b]); } while (st.length) { const [x, y] = st.pop(); for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(R, C, nx, ny) && g[nx][ny]) { g[nx][ny] = 0; st.push([nx, ny]); } } } return String(g.flat().filter(Boolean).length); },
    editorial: `Work from the border inwards: start a BFS/DFS from every land cell on the border and sink all land reachable from it. Whatever land is left cannot reach the border; count it. O(r · c).`,
  },
  {
    lc: "rotting-oranges", title: "Rotting Oranges", diff: "M", topics: ["Array", "Breadth-First Search", "Matrix"],
    statement: `In a grid, 0 is an empty cell, 1 a fresh orange and 2 a rotten orange. Every minute, each fresh orange next to a rotten one (up, down, left, right) becomes rotten.

Print the number of minutes until no fresh orange is left, or -1 if some orange never rots.`,
    reads: [["grid", "matrix"]],
    output: "The minimum number of minutes, or -1.",
    constraints: "1 ≤ r, c ≤ 60\ngrid[i][j] is 0, 1 or 2.",
    examples: [
      { in: "3 3\n2 1 1\n1 1 0\n0 1 1", why: "The rot reaches the bottom-right orange after 4 minutes." },
      { in: "3 3\n2 1 1\n0 1 1\n1 0 1", why: "The bottom-left orange is cut off." },
    ],
    tests: ["1 2\n0 2", "1 1\n0", "1 1\n1", "2 2\n2 2\n2 2"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(20, 60), C = i < 3 ? r.int(1, 5) : r.int(20, 60); return matIn(Array.from({ length: R }, () => Array.from({ length: C }, () => { const x = r.next(); return x < 0.1 ? 0 : x < (i % 2 ? 0.98 : 0.95) ? 1 : 2; }))); },
    solve(inp) { const g = readMat(tokens(inp)); const R = g.length, C = g[0].length; let q = []; let fresh = 0; g.forEach((row, a) => row.forEach((v, b) => { if (v === 2) q.push([a, b]); if (v === 1) fresh++; })); let t = 0; while (q.length && fresh) { const nq = []; for (const [x, y] of q) for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(R, C, nx, ny) && g[nx][ny] === 1) { g[nx][ny] = 2; fresh--; nq.push([nx, ny]); } } q = nq; t++; } return String(fresh ? -1 : t); },
    editorial: `Multi-source BFS: put all rotten oranges in the queue at time 0 and count the fresh ones. Process the queue level by level; each level is one minute and rots the fresh neighbours. When the queue is empty, answer the number of levels if no fresh orange remains, else -1. O(r · c).`,
  },
  {
    lc: "01-matrix", title: "01 Matrix", diff: "M", topics: ["Array", "Breadth-First Search", "Dynamic Programming", "Matrix"],
    statement: `For every cell of a binary matrix, find the distance to the nearest 0, where one step goes to a horizontally or vertically adjacent cell. The matrix has at least one 0.`,
    reads: [["mat", "matrix"]],
    output: "The matrix of distances.",
    constraints: "1 ≤ r, c ≤ 60\nmat[i][j] is 0 or 1, with at least one 0.",
    examples: [
      { in: "3 3\n0 0 0\n0 1 0\n0 0 0", why: "The centre is one step from a 0." },
      { in: "3 3\n0 0 0\n0 1 0\n1 1 1", why: "The bottom-middle cell is two steps away." },
    ],
    tests: ["1 1\n0", "1 5\n1 1 0 1 1"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(20, 60), C = i < 3 ? r.int(1, 5) : r.int(20, 60); const m = Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(i % 2 ? 0.02 : 0.3) ? 0 : 1))); m[r.int(0, R - 1)][r.int(0, C - 1)] = 0; return matIn(m); },
    solve(inp) { const m = readMat(tokens(inp)); const R = m.length, C = m[0].length; const d = m.map((row) => row.map((v) => (v ? Infinity : 0))); let q = []; d.forEach((row, a) => row.forEach((v, b) => { if (!v) q.push([a, b]); })); while (q.length) { const nq = []; for (const [x, y] of q) for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(R, C, nx, ny) && d[nx][ny] > d[x][y] + 1) { d[nx][ny] = d[x][y] + 1; nq.push([nx, ny]); } } q = nq; } return rows(d); },
    editorial: `Multi-source BFS from all 0 cells at once: they have distance 0; a cell first reached at BFS level k has distance k. O(r · c). Alternatively two DP passes: top-left to bottom-right using the up and left neighbours, then the reverse using down and right.`,
  },
  {
    lc: "surrounded-regions", title: "Surrounded Regions", diff: "M", topics: ["Array", "Depth-First Search", "Breadth-First Search", "Union Find", "Matrix"],
    statement: `A board holds 'X' and 'O'. A region of 'O' cells (connected horizontally or vertically) is captured when none of its cells is on the border of the board: all its cells turn into 'X'.

Print the board after capturing every surrounded region.`,
    reads: [["board", "grid"]],
    output: "The board after the capture, r lines of c characters.",
    constraints: "1 ≤ r, c ≤ 100",
    examples: [
      { in: "4 4\nXXXX\nXOOX\nXXOX\nXOXX", why: "The middle region is captured; the O on the bottom border survives." },
      { in: "1 1\nX", why: "Nothing to capture." },
    ],
    tests: ["1 1\nO", "3 3\nOOO\nOXO\nOOO", "3 3\nXXX\nXOX\nXXX"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 6) : r.int(30, 100), C = i < 3 ? r.int(1, 6) : r.int(30, 100); return gridIn(Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(0.4) ? "O" : "X")).join(""))); },
    solve(inp) { const g = readGrid(inp); const R = g.length, C = g[0].length; const st = []; for (let a = 0; a < R; a++) for (let b = 0; b < C; b++) if ((a === 0 || b === 0 || a === R - 1 || b === C - 1) && g[a][b] === "O") { g[a][b] = "#"; st.push([a, b]); } while (st.length) { const [x, y] = st.pop(); for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(R, C, nx, ny) && g[nx][ny] === "O") { g[nx][ny] = "#"; st.push([nx, ny]); } } } return g.map((row) => row.map((c) => (c === "#" ? "O" : "X")).join("")).join("\n"); },
    editorial: `The 'O's that survive are exactly those connected to a border 'O'. Flood from every border 'O', marking reachable cells with a temporary symbol. Then turn every remaining 'O' into 'X' and every marked cell back into 'O'. O(r · c).`,
  },
  {
    lc: "course-schedule", title: "Course Schedule", diff: "M", topics: ["Graph", "Topological Sort", "Depth-First Search", "Breadth-First Search"],
    statement: `There are n courses numbered 0 to n - 1. A prerequisite pair "a b" means course b must be taken before course a.

Decide whether all courses can be finished, i.e. whether the prerequisites contain no cycle.`,
    input: `A line with n. Then ${EDGES(2)}: "a b" means b before a.`,
    reads: [["numCourses", "int"], ["prerequisites", "matrix"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ m ≤ 2000\nNo pair appears twice.",
    examples: [
      { in: "2\n1 2\n1 0", why: "Take 0, then 1." },
      { in: "2\n2 2\n1 0\n0 1", why: "Each course needs the other first." },
    ],
    tests: ["1\n0 2", "3\n3 2\n1 0\n2 1\n0 2", "4\n3 2\n1 0\n2 0\n3 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(200, 2000); const order = r.shuffle([...Array(n).keys()]); const pos = new Map(order.map((v, k) => [v, k])); let es = randEdges(r, n, r.int(0, i < 3 ? 6 : Math.min(2000, n)), true).filter(([a, b]) => pos.get(a) > pos.get(b)); if (r.bool(0.5) && es.length) { const [a, b] = es[r.int(0, es.length - 1)]; es.push([b, a]); } return `${n}\n${edgesIn(es)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const es = readMat(t); const adj = Array.from({ length: n }, () => []); const indeg = Array(n).fill(0); for (const [a, b] of es) { adj[b].push(a); indeg[a]++; } const q = []; indeg.forEach((d, v) => { if (!d) q.push(v); }); let done = 0; while (q.length) { const v = q.pop(); done++; for (const w of adj[v]) if (!--indeg[w]) q.push(w); } return bool(done === n); },
    editorial: `Build a graph with an edge b → a for each pair. All courses can be taken exactly when this graph has no cycle. Kahn's algorithm: repeatedly take a course with no remaining prerequisites (in-degree 0) and remove its outgoing edges; if every course gets taken, there is no cycle. A DFS with three colours (unvisited, in progress, done) also detects cycles. O(n + m).`,
  },
  {
    lc: "is-graph-bipartite", title: "Is Graph Bipartite?", diff: "M", topics: ["Graph", "Depth-First Search", "Breadth-First Search", "Union Find"],
    statement: `An undirected graph is bipartite if its nodes can be split into two sets so that every edge connects a node of one set with a node of the other. The graph may be disconnected.

Decide whether the graph is bipartite.`,
    input: `A line with n, the number of nodes (numbered from 0). Then ${EDGES(2)}.`,
    reads: [["n", "int"], ["edges", "matrix"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 1000\n0 ≤ m ≤ 2000\nNo self-loops or repeated edges.",
    examples: [
      { in: "4\n5 2\n0 1\n0 2\n0 3\n1 2\n2 3", why: "0, 1 and 2 form a triangle, which cannot be two-coloured." },
      { in: "4\n4 2\n0 1\n0 3\n1 2\n2 3", why: "Sets {0, 2} and {1, 3}." },
    ],
    tests: ["1\n0 2", "2\n1 2\n0 1", "3\n3 2\n0 1\n1 2\n2 0"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(100, 1000); const side = Array.from({ length: n }, () => r.int(0, 1)); let es = randEdges(r, n, i < 3 ? r.int(0, 6) : r.int(n / 2, 2000)).filter(([a, b]) => side[a] !== side[b]); if (r.bool(0.5)) es = es.concat(randEdges(r, n, 1).filter(([a, b]) => !es.some(([x, y]) => (x === a && y === b) || (x === b && y === a)))); return `${n}\n${edgesIn(es)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const adj = Array.from({ length: n }, () => []); for (const [a, b] of readMat(t)) { adj[a].push(b); adj[b].push(a); } const col = Array(n).fill(-1); for (let s = 0; s < n; s++) { if (col[s] >= 0) continue; col[s] = 0; const q = [s]; while (q.length) { const v = q.pop(); for (const w of adj[v]) { if (col[w] < 0) { col[w] = 1 - col[v]; q.push(w); } else if (col[w] === col[v]) return "false"; } } } return "true"; },
    editorial: `Two-colour every component with BFS or DFS: give the start colour 0, every neighbour the opposite colour of its node. If an edge ever joins two nodes of the same colour (an odd cycle), the graph is not bipartite. Remember to start from every uncoloured node. O(n + m).`,
  },
  {
    lc: "find-eventual-safe-states", title: "Find Eventual Safe States", diff: "M", topics: ["Graph", "Topological Sort", "Depth-First Search", "Breadth-First Search"],
    statement: `In a directed graph, a terminal node has no outgoing edges. A node is safe if every path that starts at it ends at a terminal node (no path from it can loop forever).

Print all safe nodes in increasing order.`,
    input: `A line with n (nodes 0 … n - 1). Then ${EDGES(2)}: "a b" is an edge from a to b.`,
    reads: [["n", "int"], ["edges", "matrix"]],
    allowEmpty: true,
    output: "The safe nodes in increasing order, separated by spaces (an empty line if there are none).",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ m ≤ 3000\nSelf-loops are possible; repeated edges are not.",
    examples: [
      { in: "6\n6 2\n0 1\n1 2\n2 0\n1 5\n3 4\n4 5", why: "0, 1 and 2 form a cycle; from 3 and 4 every path ends at the terminal node 5." },
      { in: "5\n7 2\n0 1\n0 2\n0 3\n0 4\n1 1\n1 2\n2 3", why: "Node 1 loops on itself, so 0 and 1 are unsafe; 2, 3 and 4 always stop." },
    ],
    tests: ["1\n0 2", "1\n1 2\n0 0", "3\n2 2\n0 1\n1 2"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 7) : r.int(300, 2000); const es = randEdges(r, n, r.int(0, i < 3 ? 8 : Math.min(3000, n + n / 2)), true); if (r.bool(0.5)) { const x = r.int(0, n - 1); es.push([x, x]); } return `${n}\n${edgesIn(es)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const radj = Array.from({ length: n }, () => []); const out = Array(n).fill(0); for (const [a, b] of readMat(t)) { radj[b].push(a); out[a]++; } const q = []; out.forEach((d, v) => { if (!d) q.push(v); }); const safe = Array(n).fill(false); while (q.length) { const v = q.pop(); safe[v] = true; for (const w of radj[v]) if (!--out[w]) q.push(w); } return join(safe.map((s, v) => (s ? v : -1)).filter((v) => v >= 0)); },
    editorial: `Reverse the edges and run Kahn's algorithm on out-degrees: terminal nodes (out-degree 0) are safe; when all outgoing edges of a node lead to safe nodes, its remaining out-degree drops to 0 and it becomes safe too. Nodes never processed can reach a cycle. O(n + m). A DFS with colours (a node is unsafe if it reaches a node on the current path) works as well.`,
  },
  {
    lc: "course-schedule-ii", title: "Course Schedule II", diff: "M", topics: ["Graph", "Topological Sort", "Depth-First Search", "Breadth-First Search"],
    statement: `There are n courses numbered 0 to n - 1; a pair "a b" means course b must be taken before course a. Print an order in which all courses can be taken.

Many orders may work; print this one: at every step take the smallest-numbered course whose prerequisites are all done. If it is impossible to take all courses, print -1.`,
    input: `A line with n. Then ${EDGES(2)}: "a b" means b before a.`,
    reads: [["numCourses", "int"], ["prerequisites", "matrix"]],
    output: "The course order separated by spaces, or -1.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ m ≤ 2000\nNo pair appears twice.",
    examples: [
      { in: "4\n4 2\n1 0\n2 0\n3 1\n3 2", why: "0 first; then 1 and 2 are free (take 1 first); then 2; then 3." },
      { in: "2\n2 2\n0 1\n1 0", why: "A cycle: impossible." },
    ],
    tests: ["1\n0 2", "3\n0 2", "3\n2 2\n0 2\n1 2"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(200, 2000); const order = r.shuffle([...Array(n).keys()]); const pos = new Map(order.map((v, k) => [v, k])); let es = randEdges(r, n, r.int(0, i < 3 ? 6 : Math.min(2000, n)), true).filter(([a, b]) => pos.get(a) > pos.get(b)); if (r.bool(0.3) && es.length) { const [a, b] = es[0]; es.push([b, a]); } return `${n}\n${edgesIn(es)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const adj = Array.from({ length: n }, () => []); const indeg = Array(n).fill(0); for (const [a, b] of readMat(t)) { adj[b].push(a); indeg[a]++; } const h = new Heap(); indeg.forEach((d, v) => { if (!d) h.push([v]); }); const out = []; while (h.size) { const [v] = h.pop(); out.push(v); for (const w of adj[v]) if (!--indeg[w]) h.push([w]); } return out.length === n ? join(out) : "-1"; },
    editorial: `Kahn's algorithm with a min-heap instead of a plain queue: start with all courses of in-degree 0 in the heap; repeatedly take the smallest, append it to the order, and decrease the in-degree of the courses that depend on it, pushing those that reach 0. If fewer than n courses come out, there is a cycle. O((n + m) log n).`,
  },
  {
    lc: "word-ladder", title: "Word Ladder", diff: "H", topics: ["String", "Breadth-First Search", "Hash Table"],
    statement: `A transformation sequence goes from beginWord to endWord, changing exactly one letter per step, and every word after beginWord must be in wordList. All words have the same length.

Print the number of words in the shortest such sequence (beginWord and endWord included), or 0 if there is none.`,
    reads: [["beginWord", "word"], ["endWord", "word"], ["wordList", "words"]],
    output: "The length of the shortest sequence, or 0.",
    constraints: "1 ≤ word length ≤ 6\n1 ≤ len(wordList) ≤ 1500\nLower-case letters; beginWord ≠ endWord; wordList has no repeats.",
    examples: [
      { in: "hit\ncog\n6\nhot dot dog lot log cog", why: "hit → hot → dot → dog → cog: 5 words." },
      { in: "hit\ncog\n5\nhot dot dog lot log", why: "cog is not in the list." },
    ],
    tests: ["a\nc\n3\na b c", "ab\ncd\n1\ncd", "hot\ndog\n2\nhot dog"],
    gen: (r, i) => { const L = i < 3 ? 3 : r.int(3, 5); const alpha = i < 3 ? "abc" : "abcde"; const words = [...new Set(Array.from({ length: i < 3 ? 12 : r.int(300, 1400) }, () => r.str(L, alpha)))]; const b = r.str(L, alpha); const e = r.bool(0.8) ? r.pick(words) : r.str(L, alpha); return b === e ? null : `${b}\n${e}\n${words.length}\n${words.join(" ")}`; },
    solve(inp) { const t = tokens(inp); const b = t.str(), e = t.str(); const words = new Set(t.strs(t.int())); if (!words.has(e)) return "0"; let q = [b]; const seen = new Set([b]); let d = 1; while (q.length) { d++; const nq = []; for (const w of q) for (let k = 0; k < w.length; k++) for (let c = 97; c < 123; c++) { const x = w.slice(0, k) + String.fromCharCode(c) + w.slice(k + 1); if (words.has(x) && !seen.has(x)) { if (x === e) return String(d); seen.add(x); nq.push(x); } } q = nq; } return "0"; },
    editorial: `BFS over words: the neighbours of a word are the words in the list that differ in one letter. Generate them by trying all 26 letters at each position and checking a hash set (or group words by patterns like h*t). The BFS level at which endWord is reached is the answer. O(N · L · 26) for N words of length L.`,
  },
  {
    lc: "word-ladder-ii", title: "Word Ladder II", diff: "H", topics: ["String", "Breadth-First Search", "Backtracking", "Hash Table"],
    statement: `As in Word Ladder, change one letter per step from beginWord to endWord, every word after beginWord coming from wordList. Print every shortest transformation sequence.

Write each sequence as its words separated by spaces, and list the sequences in lexicographic order (compare them as strings).`,
    reads: [["beginWord", "word"], ["endWord", "word"], ["wordList", "words"]],
    output: "First line: the number of shortest sequences (0 if there is none). Then one sequence per line.",
    constraints: "1 ≤ word length ≤ 5\n1 ≤ len(wordList) ≤ 500\nThe tests have at most a few hundred shortest sequences.",
    examples: [
      { in: "hit\ncog\n6\nhot dot dog lot log cog", why: "Two sequences of five words." },
      { in: "hit\ncog\n5\nhot dot dog lot log", why: "cog is not reachable." },
    ],
    tests: ["a\nc\n3\na b c", "red\ntax\n6\nted tex red tax tad den"],
    gen: (r, i) => { const L = i < 3 ? 3 : r.int(3, 4); const alpha = i < 3 ? "abc" : "abcdef"; const words = [...new Set(Array.from({ length: i < 3 ? 12 : r.int(60, 200) }, () => r.str(L, alpha)))]; const b = r.str(L, alpha); const e = r.pick(words); return b === e ? null : `${b}\n${e}\n${words.length}\n${words.join(" ")}`; },
    solve(inp) {
      const t = tokens(inp); const b = t.str(), e = t.str(); const words = new Set(t.strs(t.int())); if (!words.has(e)) return "0";
      const parents = new Map(); let level = new Set([b]); const seen = new Set([b]); let found = false;
      while (level.size && !found) { const next = new Set(); for (const w of level) for (let k = 0; k < w.length; k++) for (let c = 97; c < 123; c++) { const x = w.slice(0, k) + String.fromCharCode(c) + w.slice(k + 1); if (!words.has(x) || seen.has(x)) continue; if (x === e) found = true; next.add(x); if (!parents.has(x)) parents.set(x, []); parents.get(x).push(w); } for (const x of next) seen.add(x); level = next; }
      if (!found) return "0"; const out = []; const go = (w, path) => { if (w === b) { out.push([...path].reverse().join(" ")); return; } for (const p of parents.get(w)) { path.push(p); go(p, path); path.pop(); } }; go(e, [e]);
      out.sort(); if (out.length > 600) throw new Error("too many ladders"); return [String(out.length), ...out].join("\n");
    },
    editorial: `BFS level by level from beginWord, recording for every word all its parents in the previous level (a word may be reached from several words in the same level; add the whole level to "seen" only after finishing it). Stop after the level that contains endWord. Then backtrack from endWord through the parent lists to beginWord, building every shortest path. Sort the results.`,
  },
  {
    lc: "shortest-path-in-binary-matrix", title: "Shortest Path in Binary Matrix", diff: "M", topics: ["Array", "Breadth-First Search", "Matrix"],
    statement: `In an n × n grid, 0 is open and 1 is blocked. A clear path goes from the top-left cell to the bottom-right cell through open cells, where each step moves to one of the 8 neighbouring cells (diagonals included).

Print the number of cells on the shortest clear path, or -1 if there is none.`,
    reads: [["grid", "matrix"]],
    output: "The length of the shortest clear path in cells, or -1.",
    constraints: "1 ≤ n ≤ 80\ngrid[i][j] is 0 or 1.",
    examples: [
      { in: "2 2\n0 1\n1 0", why: "One diagonal step: two cells." },
      { in: "3 3\n1 0 0\n1 1 0\n1 1 0", why: "The start cell is blocked." },
    ],
    tests: ["1 1\n0", "1 1\n1", "3 3\n0 0 0\n1 1 0\n1 1 0"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 5) : r.int(30, 80); const m = Array.from({ length: n }, () => Array.from({ length: n }, () => (r.bool(0.3) ? 1 : 0))); if (r.bool(0.8)) { m[0][0] = 0; m[n - 1][n - 1] = 0; } return matIn(m); },
    solve(inp) { const g = readMat(tokens(inp)); const n = g.length; if (g[0][0] || g[n - 1][n - 1]) return "-1"; const d = g.map((row) => row.map(() => 0)); d[0][0] = 1; let q = [[0, 0]]; while (q.length) { const nq = []; for (const [x, y] of q) { if (x === n - 1 && y === n - 1) return String(d[x][y]); for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) { const nx = x + dx, ny = y + dy; if (inb(n, n, nx, ny) && !g[nx][ny] && !d[nx][ny]) { d[nx][ny] = d[x][y] + 1; nq.push([nx, ny]); } } } q = nq; } return "-1"; },
    editorial: `Plain BFS from the top-left cell over open cells with 8 directions; the BFS distance (counting cells) when you first reach the bottom-right cell is the answer. Check first that both corners are open. O(n²).`,
  },
  {
    lc: "path-with-minimum-effort", title: "Path With Minimum Effort", diff: "M", topics: ["Array", "Binary Search", "Graph", "Heap (Priority Queue)", "Matrix"],
    statement: `heights is a grid. You walk from the top-left cell to the bottom-right cell, moving up, down, left or right. The effort of a route is the largest absolute height difference between two consecutive cells on it.

Print the minimum effort over all routes.`,
    reads: [["heights", "matrix"]],
    output: "The minimum effort.",
    constraints: "1 ≤ r, c ≤ 50\n1 ≤ heights[i][j] ≤ 1000000",
    examples: [
      { in: "3 3\n1 2 2\n3 8 2\n5 3 5", why: "1 → 3 → 5 → 3 → 5 never climbs more than 2." },
      { in: "3 3\n1 2 3\n3 8 4\n5 3 5", why: "1 → 2 → 3 → 4 → 5 has effort 1." },
    ],
    tests: ["1 1\n7", "1 3\n1 10 6"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(20, 50), C = i < 3 ? r.int(1, 5) : r.int(20, 50); return matIn(Array.from({ length: R }, () => r.arr(C, 1, i % 2 ? 20 : 1000000))); },
    solve(inp) { const g = readMat(tokens(inp)); const R = g.length, C = g[0].length; const d = g.map((row) => row.map(() => Infinity)); d[0][0] = 0; const h = new Heap(); h.push([0, 0, 0]); while (h.size) { const [e, x, y] = h.pop(); if (e > d[x][y]) continue; if (x === R - 1 && y === C - 1) return String(e); for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (!inb(R, C, nx, ny)) continue; const ne = Math.max(e, Math.abs(g[nx][ny] - g[x][y])); if (ne < d[nx][ny]) { d[nx][ny] = ne; h.push([ne, nx, ny]); } } } return null; },
    editorial: `Dijkstra where the "distance" of a route is its maximum step instead of its sum: relax a neighbour with max(effort so far, |height difference|). The first time the target is popped from the heap, its effort is minimal. O(r · c · log(r · c)). Binary search on the effort with a BFS check, or union-find over edges sorted by difference, also work.`,
  },
  {
    lc: "cheapest-flights-within-k-stops", title: "Cheapest Flights Within K Stops", diff: "M", topics: ["Graph", "Dynamic Programming", "Breadth-First Search", "Shortest Path"],
    statement: `There are n cities and directed flights "from to price". Find the cheapest price from src to dst using at most k stops in between (at most k + 1 flights), or print -1 if no such route exists.`,
    input: `A line with n. Then ${EDGES(3)}: from, to, price. Then lines with src, dst and k.`,
    reads: [["n", "int"], ["flights", "matrix"], ["src", "int"], ["dst", "int"], ["k", "int"]],
    output: "The cheapest price, or -1.",
    constraints: "1 ≤ n ≤ 100\n0 ≤ m ≤ 2000, no repeated flights\n1 ≤ price ≤ 10000\n0 ≤ src, dst, k < n, src ≠ dst",
    examples: [
      { in: "4\n5 3\n0 1 100\n1 2 100\n2 0 100\n1 3 600\n2 3 200\n0\n3\n1", why: "0 → 1 → 3 costs 700; 0 → 1 → 2 → 3 is cheaper but needs two stops." },
      { in: "3\n3 3\n0 1 100\n1 2 100\n0 2 500\n0\n2\n1", why: "0 → 1 → 2 costs 200 with one stop." },
    ],
    tests: ["3\n3 3\n0 1 100\n1 2 100\n0 2 500\n0\n2\n0", "2\n0 3\n0\n1\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(30, 100); const es = randEdges(r, n, i < 3 ? r.int(1, 8) : r.int(n, Math.min(2000, n * 8)), true).map(([a, b]) => [a, b, r.int(1, 10000)]); const s = r.int(0, n - 1); let d; do d = r.int(0, n - 1); while (d === s); return `${n}\n${edgesIn(es, 3)}\n${s}\n${d}\n${r.int(0, Math.min(n - 1, i < 3 ? 2 : 10))}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const es = readMat(t); const s = t.int(), d = t.int(), k = t.int(); let dist = Array(n).fill(Infinity); dist[s] = 0; for (let it = 0; it <= k; it++) { const nd = [...dist]; for (const [a, b, w] of es) if (dist[a] + w < nd[b]) nd[b] = dist[a] + w; dist = nd; } return String(dist[d] === Infinity ? -1 : dist[d]); },
    editorial: `Bellman–Ford limited to k + 1 rounds: round i finds the cheapest prices using at most i flights. In each round relax every flight using the prices from the previous round only (copy the array first), so a route never gains two flights in one round. O(k · m). A BFS over (city, stops) with pruning also works.`,
  },
  {
    lc: "number-of-ways-to-arrive-at-destination", title: "Number of Ways to Arrive at Destination", diff: "M", topics: ["Graph", "Dynamic Programming", "Shortest Path", "Topological Sort"],
    statement: `A city has n intersections numbered 0 to n - 1 and two-way roads "u v time". You travel from intersection 0 to intersection n - 1.

Count the different routes that take the shortest possible time. Print the count modulo 1000000007.`,
    input: `A line with n. Then ${EDGES(3)}: u, v and the travel time.`,
    reads: [["n", "int"], ["roads", "matrix"]],
    output: "The number of shortest routes, modulo 1000000007.",
    constraints: "1 ≤ n ≤ 200\nn - 1 ≤ m ≤ 3000, no repeated roads\n1 ≤ time ≤ 1000000000\nEvery intersection can be reached from 0.",
    examples: [
      { in: "7\n10 3\n0 6 7\n0 1 2\n1 2 3\n1 3 3\n6 3 3\n3 5 1\n6 5 1\n2 5 1\n0 4 5\n4 6 2", why: "Four different routes take 7 minutes." },
      { in: "2\n1 3\n1 0 10", why: "One road, one route." },
    ],
    tests: ["1\n0 3", "4\n4 3\n0 1 1\n0 2 1\n1 3 1\n2 3 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(50, 200); const set = new Set(); const es = []; for (let v = 1; v < n; v++) { const u = r.int(0, v - 1); set.add(`${u},${v}`); es.push([u, v, r.int(1, 3)]); } for (const [a, b] of randEdges(r, n, i < 3 ? 4 : Math.min(3000 - n, n * 5))) { const key = `${Math.min(a, b)},${Math.max(a, b)}`; if (!set.has(key)) { set.add(key); es.push([a, b, r.int(1, i % 2 ? 3 : 1000000000)]); } } return `${n}\n${edgesIn(r.shuffle(es), 3)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const adj = Array.from({ length: n }, () => []); for (const [a, b, w] of readMat(t)) { adj[a].push([b, w]); adj[b].push([a, w]); } const d = Array(n).fill(Infinity); const ways = Array(n).fill(0n); d[0] = 0; ways[0] = 1n; const h = new Heap(); h.push([0, 0]); while (h.size) { const [du, u] = h.pop(); if (du > d[u]) continue; for (const [v, w] of adj[u]) { if (du + w < d[v]) { d[v] = du + w; ways[v] = ways[u]; h.push([d[v], v]); } else if (du + w === d[v]) ways[v] = (ways[v] + ways[u]) % MOD; } } return String(ways[n - 1] % MOD); },
    editorial: `Dijkstra from 0 that also counts routes: ways[0] = 1. When an edge gives a strictly shorter time to v, set dist[v] and ways[v] = ways[u]; when it gives an equal time, add ways[u] to ways[v] (mod 10^9 + 7). Times can reach about 2 · 10^11, so use 64-bit distances. O(m log n).`,
  },
  {
    lc: "find-the-city-with-the-smallest-number-of-neighbors-at-a-threshold-distance", title: "Find the City With the Smallest Number of Neighbors at a Threshold Distance", diff: "M", topics: ["Graph", "Dynamic Programming", "Shortest Path"],
    statement: `There are n cities and two-way roads "a b weight". For each city count the other cities whose shortest distance from it is at most distanceThreshold.

Print the city with the smallest count; if several cities tie, print the one with the largest number.`,
    input: `A line with n. Then ${EDGES(3)}: a, b and the weight. Then a line with distanceThreshold.`,
    reads: [["n", "int"], ["edges", "matrix"], ["distanceThreshold", "int"]],
    output: "The chosen city.",
    constraints: "2 ≤ n ≤ 100\n0 ≤ m ≤ n(n - 1)/2, no repeated roads\n1 ≤ weight, distanceThreshold ≤ 10000",
    examples: [
      { in: "4\n4 3\n0 1 3\n1 2 1\n1 3 4\n2 3 1\n4", why: "Cities 0 and 3 both reach two others within 4; 3 is larger." },
      { in: "5\n6 3\n0 1 2\n0 4 8\n1 2 3\n1 4 2\n2 3 1\n3 4 1\n2", why: "City 0 reaches only city 1 within distance 2." },
    ],
    tests: ["2\n0 3\n5", "3\n2 3\n0 1 1\n1 2 1\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 6) : r.int(30, 100); const es = randEdges(r, n, i < 3 ? r.int(0, 6) : r.int(n, Math.min(1200, (n * (n - 1)) / 2))).map(([a, b]) => [a, b, r.int(1, 10000)]); return `${n}\n${edgesIn(es, 3)}\n${r.int(1, 10000)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const d = Array.from({ length: n }, (_, a) => Array.from({ length: n }, (_, b) => (a === b ? 0 : Infinity))); for (const [a, b, w] of readMat(t)) { d[a][b] = Math.min(d[a][b], w); d[b][a] = Math.min(d[b][a], w); } const th = t.int(); for (let k = 0; k < n; k++) for (let a = 0; a < n; a++) for (let b = 0; b < n; b++) if (d[a][k] + d[k][b] < d[a][b]) d[a][b] = d[a][k] + d[k][b]; let best = -1, bc = Infinity; for (let a = 0; a < n; a++) { const c = d[a].filter((x, b) => b !== a && x <= th).length; if (c <= bc) { bc = c; best = a; } } return String(best); },
    editorial: `Compute all-pairs shortest distances with Floyd–Warshall (n ≤ 100, so O(n³) is fine): for every middle city k, improve d[i][j] with d[i][k] + d[k][j]. Then count reachable cities for each city and pick the smallest count, scanning cities in increasing order with "≤" so the largest one wins ties.`,
  },
  {
    lc: "network-delay-time", title: "Network Delay Time", diff: "M", topics: ["Graph", "Shortest Path", "Heap (Priority Queue)"],
    statement: `A network has n nodes labelled 1 to n and directed edges "u v w": a signal from u reaches v after w time units. A signal is sent from node k.

Print the time it takes until every node has received it, or -1 if some node never does.`,
    input: `${EDGES(3).replace(/^a/, "A")}: u, v, w. Then a line with n and a line with k.`,
    reads: [["times", "matrix"], ["n", "int"], ["k", "int"]],
    output: "The time for the signal to reach all nodes, or -1.",
    constraints: "1 ≤ k ≤ n ≤ 100\n1 ≤ m ≤ 3000, no repeated edges\n0 ≤ w ≤ 100",
    examples: [
      { in: "3 3\n2 1 1\n2 3 1\n3 4 1\n4\n2", why: "From node 2, nodes 1 and 3 get it at time 1, node 4 at time 2." },
      { in: "1 3\n1 2 1\n2\n2", why: "Nothing leaves node 2, so node 1 never receives the signal." },
    ],
    tests: ["1 3\n1 2 1\n2\n1", "1 3\n1 2 0\n2\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 6) : r.int(30, 100); let es = randEdges(r, n + 1, i < 3 ? r.int(1, 8) : r.int(n, Math.min(3000, n * 10)), true).filter(([a, b]) => a && b).map(([a, b]) => [a, b, r.int(0, 100)]); if (!es.length) es = [[1, Math.min(n, 2), 5]].filter(([a, b]) => a !== b); if (!es.length) return null; return `${edgesIn(es, 3)}\n${n}\n${r.int(1, n)}`; },
    solve(inp) { const t = tokens(inp); const es = readMat(t); const n = t.int(), k = t.int(); const adj = Array.from({ length: n + 1 }, () => []); for (const [a, b, w] of es) adj[a].push([b, w]); const d = dijkstra(n + 1, adj, k).slice(1); const m = Math.max(...d); return String(m === Infinity ? -1 : m); },
    editorial: `Dijkstra from k gives the earliest arrival time at every node. The answer is the largest of these times, or -1 if some node is unreachable. O(m log n).`,
  },
  {
    lc: "swim-in-rising-water", title: "Swim in Rising Water", diff: "H", topics: ["Array", "Binary Search", "Heap (Priority Queue)", "Union Find", "Matrix"],
    statement: `An n × n grid holds every value from 0 to n² - 1 exactly once: grid[i][j] is the elevation of a cell. At time t the water everywhere is at depth t. You can swim between two adjacent cells (up, down, left, right) when both elevations are at most t; swimming takes no time.

Starting at the top-left cell, print the least time at which you can reach the bottom-right cell.`,
    reads: [["grid", "matrix"]],
    output: "The minimum time.",
    constraints: "1 ≤ n ≤ 50\nThe values are a permutation of 0 … n² - 1.",
    examples: [
      { in: "2 2\n0 2\n1 3", why: "You must wait until t = 3 to enter the last cell." },
      { in: "5 5\n0 1 2 3 4\n24 23 22 21 5\n12 13 14 15 16\n11 17 18 19 20\n10 9 8 7 6", why: "The route around the outside first needs t = 16." },
    ],
    tests: ["1 1\n0", "2 2\n3 2\n0 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 4) : r.int(15, 50); const v = r.shuffle([...Array(n * n).keys()]); return matIn(Array.from({ length: n }, (_, a) => v.slice(a * n, a * n + n))); },
    solve(inp) { const g = readMat(tokens(inp)); const n = g.length; const seen = g.map((row) => row.map(() => false)); const h = new Heap(); h.push([g[0][0], 0, 0]); seen[0][0] = true; let t = 0; while (h.size) { const [e, x, y] = h.pop(); t = Math.max(t, e); if (x === n - 1 && y === n - 1) return String(t); for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(n, n, nx, ny) && !seen[nx][ny]) { seen[nx][ny] = true; h.push([g[nx][ny], nx, ny]); } } } return null; },
    editorial: `The answer is the smallest possible maximum elevation along a route. Expand from the start with a min-heap keyed by elevation (always enter the lowest reachable cell next), tracking the highest elevation entered so far; when the target is popped, that maximum is the answer. O(n² log n). Binary search on t with a BFS, or union-find adding cells in elevation order, also work.`,
  },
  {
    lc: "number-of-operations-to-make-network-connected", title: "Number of Operations to Make Network Connected", diff: "M", topics: ["Graph", "Union Find", "Depth-First Search", "Breadth-First Search"],
    statement: `n computers (numbered 0 to n - 1) are joined by cables "a b". In one operation you can unplug a cable from between two computers and plug it in between any two computers that are not directly connected yet.

Print the minimum number of operations needed so that every computer can reach every other one, or -1 if it is impossible.`,
    input: `A line with n. Then ${EDGES(2)}.`,
    reads: [["n", "int"], ["connections", "matrix"]],
    output: "The minimum number of operations, or -1.",
    constraints: "1 ≤ n ≤ 1500\n0 ≤ m ≤ 1500, no repeated cables",
    examples: [
      { in: "4\n3 2\n0 1\n0 2\n1 2", why: "Move the cable 1–2 to connect computer 3." },
      { in: "6\n4 2\n0 1\n0 2\n0 3\n1 2", why: "Two computers are missing but only one cable is spare." },
    ],
    tests: ["1\n0 2", "2\n0 2", "3\n2 2\n0 1\n1 2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 7) : r.int(300, 1500); return `${n}\n${edgesIn(randEdges(r, n, i < 3 ? r.int(0, 8) : i % 2 ? r.int(n - 40, n - 1) : r.int(Math.min(1500, n - 1), Math.min(1500, n + 50))))}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const es = readMat(t); if (es.length < n - 1) return "-1"; const d = new DSU(n); let comp = n; for (const [a, b] of es) if (d.union(a, b)) comp--; return String(comp - 1); },
    editorial: `Connecting n computers needs at least n - 1 cables, so with fewer the answer is -1. Otherwise there are always enough spare cables (those inside a component that close a cycle), and joining c components takes c - 1 moves. Count components with union-find or DFS. O(n + m).`,
  },
  {
    lc: "accounts-merge", title: "Accounts Merge", diff: "M", topics: ["Array", "Hash Table", "String", "Union Find", "Depth-First Search"],
    statement: `Each account is a name followed by one or more emails. Two accounts belong to the same person if they share at least one email (directly or through a chain of shared emails). People with the same name may still be different people.

Merge the accounts of each person. Print each merged account as the name followed by all its emails in sorted (ASCII) order. Order the merged accounts by name, then by their first email.`,
    input: "A line with n, then n lines: an account's name followed by its emails, separated by spaces.",
    reads: null,
    output: "One merged account per line.",
    constraints: "1 ≤ n ≤ 500\n2 ≤ words per account ≤ 10\nNames are letters; emails are lower-case letters and digits with an @ and a dot.",
    examples: [
      { in: "4\nJohn johnsmith@mail.com john_newyork@mail.com\nJohn johnsmith@mail.com john00@mail.com\nMary mary@mail.com\nJohn johnnybravo@mail.com", why: "The first two John accounts share johnsmith@mail.com." },
      { in: "2\nAna a@x.io\nAna b@x.io", why: "No shared email: two different people." },
    ],
    tests: ["1\nBob b@q.co b@q.co", "3\nA x@a.b\nA y@a.b\nA x@a.b y@a.b"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 5) : r.int(100, 450); const people = Array.from({ length: Math.max(1, Math.floor(n / 2)) }, (_, k) => ({ name: r.pick(["Ana", "Bob", "Cy", "Dee", "Eli"]), mails: Array.from({ length: r.int(1, 6) }, (_, j) => `u${k}m${j}@x.io`) })); const accts = []; for (let k = 0; k < n; k++) { const p = r.pick(people); const m = r.shuffle(p.mails).slice(0, r.int(1, Math.min(4, p.mails.length))); accts.push(`${p.name} ${m.join(" ")}`); } return `${n}\n${accts.join("\n")}`; },
    solve(inp) { const L = lines(inp).map((l) => l.trim()).filter(Boolean); const n = Number(L[0]); const id = new Map(); const name = new Map(); const d = new DSU(20000); for (const l of L.slice(1, 1 + n)) { const [nm, ...ms] = l.split(/\s+/); for (const m of ms) { if (!id.has(m)) { id.set(m, id.size); name.set(m, nm); } d.union(id.get(ms[0]), id.get(m)); } } const groups = new Map(); for (const [m, k] of id) { const root = d.find(k); if (!groups.has(root)) groups.set(root, []); groups.get(root).push(m); } const out = [...groups.values()].map((ms) => { ms.sort(); return [name.get(ms[0]), ...ms]; }); const cmp = (a, b) => (a < b ? -1 : a > b ? 1 : 0); out.sort((a, b) => cmp(a[0], b[0]) || cmp(a[1], b[1])); return out.map((a) => a.join(" ")).join("\n"); },
    editorial: `Union-find over emails: give each email an id, remember its owner's name, and union all emails of an account with its first email. Then group emails by their root, sort each group, and prefix it with the name. Sort the merged accounts for the output order. O(E log E) for E emails.`,
  },
  {
    lc: "making-a-large-island", title: "Making A Large Island", diff: "H", topics: ["Array", "Depth-First Search", "Union Find", "Matrix"],
    statement: `An n × n grid has 1 for land and 0 for water. You may change at most one 0 into a 1. Print the size of the largest island (group of land cells connected up, down, left or right) you can get.`,
    reads: [["grid", "matrix"]],
    output: "The largest possible island size.",
    constraints: "1 ≤ n ≤ 80",
    examples: [
      { in: "2 2\n1 0\n0 1", why: "Flipping either 0 joins both 1s: size 3." },
      { in: "2 2\n1 1\n1 1", why: "No 0 to flip: size 4." },
    ],
    tests: ["1 1\n0", "1 1\n1", "3 3\n1 0 1\n0 0 0\n1 0 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 5) : r.int(30, 80); return matIn(Array.from({ length: n }, () => Array.from({ length: n }, () => (r.bool(i % 2 ? 0.6 : 0.4) ? 1 : 0)))); },
    solve(inp) { const g = readMat(tokens(inp)); const n = g.length; const lab = g.map((row) => row.map(() => 0)); const size = [0, 0]; let id = 1; for (let a = 0; a < n; a++) for (let b = 0; b < n; b++) if (g[a][b] && !lab[a][b]) { id++; let s = 0; const st = [[a, b]]; lab[a][b] = id; while (st.length) { const [x, y] = st.pop(); s++; for (const [dx, dy] of DIRS) { const nx = x + dx, ny = y + dy; if (inb(n, n, nx, ny) && g[nx][ny] && !lab[nx][ny]) { lab[nx][ny] = id; st.push([nx, ny]); } } } size[id] = s; } let best = Math.max(0, ...size); for (let a = 0; a < n; a++) for (let b = 0; b < n; b++) if (!g[a][b]) { const seen = new Set(); let s = 1; for (const [dx, dy] of DIRS) { const nx = a + dx, ny = b + dy; if (inb(n, n, nx, ny) && lab[nx][ny] && !seen.has(lab[nx][ny])) { seen.add(lab[nx][ny]); s += size[lab[nx][ny]]; } } best = Math.max(best, s); } return String(best); },
    editorial: `Label every island with an id and record its size (one flood fill per island). Then for each 0 cell, add 1 to the sizes of the distinct islands among its four neighbours (use a small set so an island touching it twice counts once). The answer is the largest such total, or the largest island if the grid has no 0. O(n²).`,
  },
  {
    lc: "most-stones-removed-with-same-row-or-column", title: "Most Stones Removed with Same Row or Column", diff: "M", topics: ["Hash Table", "Union Find", "Depth-First Search", "Graph"],
    statement: `Stones lie on integer points of a plane, at most one per point. A stone can be removed if another stone that is still there shares its row or its column.

Print the largest number of stones you can remove.`,
    input: `${EDGES(2).replace(/^a/, "A").replace("edge", "stone").replace("m and", "n and").replace("m lines", "n lines")}: its x and y coordinates.`,
    reads: [["stones", "matrix"]],
    output: "The maximum number of stones that can be removed.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ x, y ≤ 10000\nNo two stones share a point.",
    examples: [
      { in: "6 2\n0 0\n0 1\n1 0\n1 2\n2 1\n2 2", why: "All six stones are linked by rows and columns: five can go." },
      { in: "5 2\n0 0\n0 2\n1 1\n2 0\n2 2", why: "Two groups: {0 0, 0 2, 2 0, 2 2} and {1 1}. 3 + 0 removals." },
    ],
    tests: ["1 2\n0 0", "2 2\n0 0\n1 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 7) : r.int(300, 2000); const set = new Set(); const pts = []; const lim = i % 2 ? 50 : 10000; while (pts.length < n) { const x = r.int(0, lim), y = r.int(0, lim); if (!set.has(`${x},${y}`)) { set.add(`${x},${y}`); pts.push([x, y]); } } return matIn(pts); },
    solve(inp) { const pts = readMat(tokens(inp)); const d = new DSU(20002); const used = new Set(); for (const [x, y] of pts) { d.union(x, 10001 + y); used.add(x); used.add(10001 + y); } const roots = new Set([...used].map((v) => d.find(v))); return String(pts.length - roots.size); },
    editorial: `Stones that share a row or column (directly or through others) form a connected group, and every group can be removed down to a single stone (remove in reverse order of a DFS). So the answer is n minus the number of groups. Count groups with union-find, uniting each stone's row and column as two nodes (offset column ids). O(n α(n)).`,
  },
  {
    lc: "maximum-number-of-non-overlapping-substrings", title: "Maximum Number of Non-Overlapping Substrings", diff: "H", topics: ["String", "Greedy"],
    statement: `Choose as many non-overlapping substrings of s as possible such that each chosen substring contains every occurrence of each character it contains (if it contains a 'c', it contains all the 'c's of s).

Among all choices with the most substrings, pick the one with the smallest total length; it is unique. Print the chosen substrings from left to right.`,
    reads: [["s", "word"]],
    output: "The chosen substrings, left to right, separated by spaces.",
    constraints: "1 ≤ |s| ≤ 10000\ns has lower-case English letters.",
    examples: [
      { in: "adefaddaccc", why: "e, f and ccc: three substrings, the most possible, with total length 5." },
      { in: "abbaccd", why: "bb, cc and d." },
    ],
    tests: ["a", "abab", "abcd", "cabcccbaa"],
    gen: (r, i) => { if (i < 3) return r.str(r.int(1, 12), "abcdef"); const letters = r.shuffle("abcdefghijklmnopqrstuvwxyz".split("")); let out = ""; let prev = ""; while (letters.length) { const g = letters.splice(0, r.int(1, 3)).join(""); let block = r.str(r.int(50, 700), g); if (prev && r.bool(0.35)) block = block.slice(0, block.length >> 1) + r.pick(prev.split("")) + block.slice(block.length >> 1); out += block; prev = g; } return out; },
    solve(inp) {
      const s = inp.trim(); const first = {}, last = {}; for (let i = 0; i < s.length; i++) { const c = s[i]; if (first[c] === undefined) first[c] = i; last[c] = i; }
      const ivs = []; for (const c of Object.keys(first)) { let l = first[c], r = last[c], ok = true; for (let i = l; i <= r; i++) { if (first[s[i]] < l) { ok = false; break; } r = Math.max(r, last[s[i]]); } if (ok) ivs.push([l, r]); }
      ivs.sort((a, b) => a[1] - b[1]); const out = []; let end = -1; for (const [l, r] of ivs) if (l > end) { out.push(s.slice(l, r + 1)); end = r; } return join(out);
    },
    editorial: `For each letter c, extend the range [first(c), last(c)] until it contains all occurrences of every letter inside it; if that requires extending to the left of first(c), skip c (a smaller valid substring starting earlier exists inside another). This gives at most 26 candidate intervals, each minimal. Then choose greedily by earliest end, as in interval scheduling: that maximises the count and keeps the total length smallest. O(26 · n).`,
  },
  {
    lc: "critical-connections-in-a-network", title: "Critical Connections in a Network", diff: "H", topics: ["Graph", "Depth-First Search", "Biconnected Component"],
    statement: `n servers (0 to n - 1) are joined by undirected connections; every server can reach every other one. A connection is critical if removing it would leave some server unable to reach another one (it is a bridge).

Print all critical connections.`,
    input: `A line with n. Then ${EDGES(2)}.`,
    reads: [["n", "int"], ["connections", "matrix"]],
    output: "First line: the number of critical connections. Then one per line as \"a b\" with a < b, sorted by a and then b.",
    constraints: "2 ≤ n ≤ 2000\nn - 1 ≤ m ≤ 3000, no repeated connections\nThe network is connected.",
    examples: [
      { in: "4\n4 2\n0 1\n1 2\n2 0\n1 3", why: "Only 1–3 is not on a cycle." },
      { in: "2\n1 2\n0 1", why: "The only connection is critical." },
    ],
    tests: ["3\n3 2\n0 1\n1 2\n2 0", "5\n4 2\n0 1\n1 2\n2 3\n3 4"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 7) : r.int(300, 2000); const set = new Set(); const es = []; for (let v = 1; v < n; v++) { const u = r.int(Math.max(0, v - 5), v - 1); set.add(`${u},${v}`); es.push([u, v]); } for (const [a, b] of randEdges(r, n, r.int(0, i < 3 ? 3 : Math.min(3000 - n, Math.floor(n / 3))))) { const k = `${Math.min(a, b)},${Math.max(a, b)}`; if (!set.has(k)) { set.add(k); es.push([a, b]); } } return `${n}\n${edgesIn(r.shuffle(es))}`; },
    solve(inp) {
      const t = tokens(inp); const n = t.int(); const es = readMat(t); const adj = Array.from({ length: n }, () => []); es.forEach(([a, b], k) => { adj[a].push([b, k]); adj[b].push([a, k]); });
      const tin = Array(n).fill(-1), low = Array(n).fill(0); let timer = 0; const out = [];
      const st = [[0, -1, 0]]; tin[0] = low[0] = timer++;
      while (st.length) { const top = st[st.length - 1]; const [v, pe] = top; if (top[2] < adj[v].length) { const [w, k] = adj[v][top[2]++]; if (k === pe) continue; if (tin[w] < 0) { tin[w] = low[w] = timer++; st.push([w, k, 0]); } else low[v] = Math.min(low[v], tin[w]); } else { st.pop(); if (st.length) { const p = st[st.length - 1][0]; low[p] = Math.min(low[p], low[v]); if (low[v] > tin[p]) out.push([Math.min(p, v), Math.max(p, v)]); } } }
      out.sort((a, b) => a[0] - b[0] || a[1] - b[1]); return [String(out.length), ...out.map((e) => e.join(" "))].join("\n");
    },
    editorial: `Tarjan's bridge algorithm. During a DFS record tin[v], the discovery time, and low[v], the earliest discovery time reachable from v's subtree using at most one back edge (do not go back over the edge you came from). A tree edge parent → v is a bridge exactly when low[v] > tin[parent]: nothing below v climbs above v. O(n + m). Use an explicit stack for deep graphs.`,
  },
];
