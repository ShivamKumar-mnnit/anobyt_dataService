"use strict";
const { tokens, lines, arrIn, matIn, bool, join } = require("../lib");

const MOD = 1000000007;
const readMat = (t) => { const R = t.int(), C = t.int(); return Array.from({ length: R }, () => t.ints(C)); };
const prices = (r, i, max = 10000) => { const n = i < 3 ? r.int(1, 8) : r.int(800, 2000); let p = r.int(1, max); return Array.from({ length: n }, () => (p = Math.max(0, Math.min(max, p + r.int(-max / 20, max / 20))))); };
const lcs = (a, b) => { const m = b.length; let prev = new Array(m + 1).fill(0); for (let i = 1; i <= a.length; i++) { const cur = new Array(m + 1).fill(0); for (let j = 1; j <= m; j++) cur[j] = a[i - 1] === b[j - 1] ? prev[j - 1] + 1 : Math.max(prev[j], cur[j - 1]); prev = cur; } return prev[m]; };
const lps = (s) => lcs(s, [...s].reverse().join(""));
const strLine = (inp, k) => (lines(inp)[k] || "").trim();

function maxProfitK(k, p) { if (!p.length) return 0; const buy = Array(k + 1).fill(-Infinity), sell = Array(k + 1).fill(0); for (const x of p) for (let j = 1; j <= k; j++) { buy[j] = Math.max(buy[j], sell[j - 1] - x); sell[j] = Math.max(sell[j], buy[j] + x); } return sell[k]; }

module.exports = [
  {
    lc: "climbing-stairs", title: "Climbing Stairs", diff: "E", topics: ["Math", "Dynamic Programming", "Memoization"],
    statement: `A staircase has n steps. Each move climbs either 1 or 2 steps. In how many different ways can you reach the top?`,
    reads: [["n", "int"]],
    output: "The number of ways.",
    constraints: "1 ≤ n ≤ 45",
    examples: [
      { in: "2", why: "1 + 1 or 2." },
      { in: "4", why: "1+1+1+1, 1+1+2, 1+2+1, 2+1+1 and 2+2." },
    ],
    tests: ["1", "3", "45", "10", "30"],
    gen: (r) => String(r.int(5, 44)),
    solve(inp) { const n = tokens(inp).int(); let a = 1, b = 1; for (let i = 2; i <= n; i++) [a, b] = [b, a + b]; return String(b); },
    editorial: `The last move is either 1 step (from step n - 1) or 2 steps (from step n - 2), so ways(n) = ways(n - 1) + ways(n - 2) with ways(0) = ways(1) = 1: the Fibonacci numbers. Keep only the last two values. O(n) time, O(1) space.`,
  },
  {
    lc: "house-robber", title: "House Robber", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `Houses stand in a row and nums[i] is the money in house i. You may take money from any set of houses, except that you never take from two adjacent houses.

Print the largest total you can take.`,
    reads: [["nums", "arr"]],
    output: "The maximum total.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ nums[i] ≤ 1000",
    examples: [
      { in: "4\n2 7 9 3", why: "Take 2 and 9: total 11." },
      { in: "5\n6 1 1 6 1", why: "Take houses 0 and 3: total 12." },
    ],
    tests: ["1\n5", "2\n1 9", "3\n0 0 0"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(500, 2000), 0, 1000)),
    solve(inp) { let a = 0, b = 0; for (const x of tokens(inp).arr()) [a, b] = [b, Math.max(b, a + x)]; return String(b); },
    brute(inp) { const a = tokens(inp).arr(); if (a.length > 16) return this.solve(inp); let best = 0; for (let m = 0; m < 1 << a.length; m++) { if (m & (m >> 1)) continue; let s = 0; for (let k = 0; k < a.length; k++) if (m >> k & 1) s += a[k]; best = Math.max(best, s); } return String(best); },
    editorial: `best(i) = max(best(i - 1), best(i - 2) + nums[i]): either skip house i, or take it and add the best up to i - 2. Only the last two values are needed. O(n) time, O(1) space.`,
  },
  {
    lc: "house-robber-ii", title: "House Robber II", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `As in House Robber, but the houses stand in a circle: the first and the last house are also adjacent. You never take from two adjacent houses.

Print the largest total you can take.`,
    reads: [["nums", "arr"]],
    output: "The maximum total.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ nums[i] ≤ 1000",
    examples: [
      { in: "3\n4 5 4", why: "The two 4s are adjacent around the circle, so take only the 5." },
      { in: "4\n3 2 4 6", why: "Take 2 and 6: total 8 (3 and 4 give 7)." },
    ],
    tests: ["1\n7", "2\n3 8", "4\n1 1 1 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(500, 2000), 0, 1000)),
    solve(inp) { const a = tokens(inp).arr(); if (a.length === 1) return String(a[0]); const line = (xs) => { let p = 0, q = 0; for (const x of xs) [p, q] = [q, Math.max(q, p + x)]; return q; }; return String(Math.max(line(a.slice(1)), line(a.slice(0, -1)))); },
    brute(inp) { const a = tokens(inp).arr(); const n = a.length; if (n > 16) return this.solve(inp); let best = 0; for (let m = 0; m < 1 << n; m++) { if (m & (m >> 1)) continue; if (n > 1 && m & 1 && m >> (n - 1) & 1) continue; let s = 0; for (let k = 0; k < n; k++) if (m >> k & 1) s += a[k]; best = Math.max(best, s); } return String(best); },
    editorial: `The first and last house cannot both be taken, so the answer is the better of two straight-line problems: houses 0 … n - 2, and houses 1 … n - 1. Solve each with the House Robber recurrence. With a single house, take it. O(n).`,
  },
  {
    lc: "unique-paths", title: "Unique Paths", diff: "M", topics: ["Math", "Dynamic Programming", "Combinatorics"],
    statement: `A robot starts in the top-left cell of an m × n grid and wants to reach the bottom-right cell. It can only move right or down.

Count the different paths. The count can be huge, so print it modulo 1000000007.`,
    reads: [["m", "int"], ["n", "int"]],
    output: "The number of paths modulo 1000000007.",
    constraints: "1 ≤ m, n ≤ 1000",
    examples: [
      { in: "3\n3", why: "Choose when to make the 2 down moves among 4 moves: 6 paths." },
      { in: "2\n4", why: "4 paths." },
    ],
    tests: ["1\n1", "1\n1000", "1000\n1000", "17\n13"],
    gen: (r, i) => `${r.int(1, i < 3 ? 10 : 1000)}\n${r.int(1, i < 3 ? 10 : 1000)}`,
    solve(inp) { const t = tokens(inp); const m = t.int(), n = t.int(); const d = Array(n).fill(1); for (let i = 1; i < m; i++) for (let j = 1; j < n; j++) d[j] = (d[j] + d[j - 1]) % MOD; return String(d[n - 1]); },
    editorial: `paths(i, j) = paths(i - 1, j) + paths(i, j - 1), with 1 along the top row and left column. One row of the table is enough: d[j] += d[j - 1]. Reduce modulo 10^9 + 7 at every addition. O(m · n) time, O(n) space. (Combinatorially it is C(m + n - 2, m - 1).)`,
  },
  {
    lc: "unique-paths-ii", title: "Unique Paths II", diff: "M", topics: ["Array", "Dynamic Programming", "Matrix"],
    statement: `A robot starts in the top-left cell of a grid and wants to reach the bottom-right cell, moving only right or down. Cells marked 1 are obstacles that it cannot enter; cells marked 0 are free.

Count the paths, modulo 1000000007.`,
    reads: [["obstacleGrid", "matrix"]],
    output: "The number of paths modulo 1000000007.",
    constraints: "1 ≤ r, c ≤ 100\nEach cell is 0 or 1.",
    examples: [
      { in: "3 3\n0 0 0\n0 1 0\n0 0 0", why: "The obstacle in the centre leaves the 2 paths along the edges." },
      { in: "2 2\n0 1\n0 0", why: "Only down, then right." },
    ],
    tests: ["1 1\n0", "1 1\n1", "2 2\n0 0\n0 1", "3 3\n0 1 0\n1 0 0\n0 0 0"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(50, 100), C = i < 3 ? r.int(1, 5) : r.int(50, 100); const g = Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(0.08) ? 1 : 0))); g[0][0] = 0; g[R - 1][C - 1] = 0; return matIn(g); },
    solve(inp) { const g = readMat(tokens(inp)); const C = g[0].length; const d = Array(C).fill(0); d[0] = 1; for (const row of g) for (let j = 0; j < C; j++) d[j] = row[j] ? 0 : j ? (d[j] + d[j - 1]) % MOD : d[j]; return String(d[C - 1]); },
    editorial: `Same recurrence as Unique Paths, but an obstacle cell has 0 paths. Start with 1 path into the top-left cell (0 if it is blocked), and fill row by row with d[j] = 0 for obstacles, otherwise d[j] + d[j - 1]. O(r · c).`,
  },
  {
    lc: "minimum-falling-path-sum", title: "Minimum Falling Path Sum", diff: "M", topics: ["Array", "Dynamic Programming", "Matrix"],
    statement: `In an n × n matrix, a falling path starts at any cell of the first row and moves down one row at a time, to the cell directly below or diagonally below-left or below-right.

Print the smallest possible sum of the values on a falling path.`,
    reads: [["matrix", "matrix"]],
    output: "The minimum falling path sum.",
    constraints: "1 ≤ n ≤ 70\n-100 ≤ matrix[i][j] ≤ 100",
    examples: [
      { in: "3 3\n2 1 3\n6 5 4\n7 8 9", why: "1 → 4 → 8 or 1 → 5 → 7: sum 13." },
      { in: "2 2\n-19 57\n-40 -5", why: "-19 → -40 = -59." },
    ],
    tests: ["1 1\n-7", "2 2\n1 1\n1 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 5) : r.int(30, 60); return matIn(Array.from({ length: n }, () => r.arr(n, -100, 100))); },
    solve(inp) { const m = readMat(tokens(inp)); let d = [...m[0]]; for (let i = 1; i < m.length; i++) d = m[i].map((v, j) => v + Math.min(d[j], j ? d[j - 1] : Infinity, j + 1 < d.length ? d[j + 1] : Infinity)); return String(Math.min(...d)); },
    editorial: `Let best[i][j] be the cheapest falling path ending at cell (i, j): matrix[i][j] plus the minimum of best[i - 1][j - 1], best[i - 1][j] and best[i - 1][j + 1] (those that exist). The answer is the minimum of the last row. Keep only one row. O(n²).`,
  },
  {
    lc: "triangle", title: "Triangle", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `A triangle of numbers has n rows; row i (from 0) holds i + 1 numbers. A path starts at the top and in each step moves to one of the two numbers directly below: from position j in row i to position j or j + 1 in row i + 1.

Print the smallest possible sum of a top-to-bottom path.`,
    input: "A line with n, then n lines: line i holds the i + 1 numbers of row i.",
    reads: null,
    output: "The minimum path sum.",
    constraints: "1 ≤ n ≤ 100\n-10000 ≤ value ≤ 10000",
    examples: [
      { in: "4\n3\n6 5\n4 1 8\n9 2 7 3", why: "3 → 5 → 1 → 2 = 11." },
      { in: "1\n-4", why: "A single number." },
    ],
    tests: ["2\n1\n2 3", "3\n-1\n2 3\n1 -1 -3"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 6) : i % 2 ? r.int(55, 70) : r.int(80, 100); return `${n}\n${Array.from({ length: n }, (_, k) => r.arr(k + 1, i % 2 ? -10000 : -50, i % 2 ? 10000 : 50).join(" ")).join("\n")}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const rowsT = Array.from({ length: n }, (_, k) => t.ints(k + 1)); let d = rowsT[n - 1]; for (let i = n - 2; i >= 0; i--) d = rowsT[i].map((v, j) => v + Math.min(d[j], d[j + 1])); return String(d[0]); },
    editorial: `Work from the bottom up: the best path from position j in row i is its value plus the smaller of the best paths from positions j and j + 1 in the row below. Starting from the last row and moving up, the top value ends up holding the answer. O(n²) time, O(n) extra space.`,
  },
  {
    lc: "cherry-pickup-ii", title: "Cherry Pickup II", diff: "H", topics: ["Array", "Dynamic Programming", "Matrix"],
    statement: `grid[i][j] is the number of cherries in a cell. Robot A starts at the top-left cell and robot B at the top-right cell. Both move down one row at a time together; from column j a robot moves to column j - 1, j or j + 1 of the next row, staying inside the grid. They stop on the last row.

Each robot collects the cherries of every cell it visits; a cell visited by both robots gives its cherries only once. Print the most cherries the two robots can collect.`,
    reads: [["grid", "matrix"]],
    output: "The maximum number of cherries.",
    constraints: "2 ≤ r, c ≤ 60\n0 ≤ grid[i][j] ≤ 100",
    examples: [
      { in: "4 3\n3 1 1\n2 5 1\n1 5 5\n2 1 1", why: "A takes 3, 2, 5, 2; B takes 1, 5, 5, 1: total 24." },
      { in: "2 2\n1 2\n3 4", why: "A takes 1 then 3, B takes 2 then 4 (or both swap columns): 10." },
    ],
    tests: ["2 2\n0 0\n0 0", "3 2\n5 5\n5 5\n9 0"],
    gen: (r, i) => { const R = i < 3 ? r.int(2, 5) : r.int(30, 60), C = i < 3 ? r.int(2, 5) : r.int(20, 60); return matIn(Array.from({ length: R }, () => r.arr(C, 0, 100))); },
    solve(inp) { const g = readMat(tokens(inp)); const R = g.length, C = g[0].length; let d = Array.from({ length: C }, () => Array(C).fill(-Infinity)); d[0][C - 1] = g[0][0] + g[0][C - 1]; for (let i = 1; i < R; i++) { const nd = Array.from({ length: C }, () => Array(C).fill(-Infinity)); for (let a = 0; a < C; a++) for (let b = 0; b < C; b++) { let best = -Infinity; for (let x = a - 1; x <= a + 1; x++) for (let y = b - 1; y <= b + 1; y++) if (x >= 0 && y >= 0 && x < C && y < C && d[x][y] > best) best = d[x][y]; if (best > -Infinity) nd[a][b] = best + g[i][a] + (a === b ? 0 : g[i][b]); } d = nd; } return String(Math.max(...d.flat())); },
    editorial: `Both robots are always on the same row, so the state is (row, column of A, column of B). best[i][a][b] = cherries of the two cells (once if a = b) plus the best of the 9 combinations of previous columns. Process row by row keeping one C × C table. O(r · c² · 9).`,
  },
  {
    lc: "count-square-submatrices-with-all-ones", title: "Count Square Submatrices with All Ones", diff: "M", topics: ["Array", "Dynamic Programming", "Matrix"],
    statement: `Given a matrix of 0s and 1s, count the square submatrices (of any size) whose cells are all 1.`,
    reads: [["matrix", "matrix"]],
    output: "The number of all-ones squares.",
    constraints: "1 ≤ r, c ≤ 100",
    examples: [
      { in: "3 4\n0 1 1 1\n1 1 1 1\n0 1 1 1", why: "10 squares of side 1, 4 of side 2 and 1 of side 3: 15." },
      { in: "3 3\n1 0 1\n1 1 0\n1 1 0", why: "6 of side 1 and 1 of side 2." },
    ],
    tests: ["1 1\n0", "1 1\n1", "2 2\n1 1\n1 1"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(50, 100), C = i < 3 ? r.int(1, 5) : r.int(50, 100); return matIn(Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(i % 2 ? 0.92 : 0.7) ? 1 : 0)))); },
    solve(inp) { const m = readMat(tokens(inp)); let s = 0; for (let i = 0; i < m.length; i++) for (let j = 0; j < m[0].length; j++) { if (m[i][j] && i && j) m[i][j] = 1 + Math.min(m[i - 1][j], m[i][j - 1], m[i - 1][j - 1]); s += m[i][j]; } return String(s); },
    editorial: `Let side[i][j] be the largest all-ones square whose bottom-right corner is (i, j). For a 1 cell (not in the first row or column) it is 1 + min(side above, side left, side above-left). A corner with largest side k is the corner of exactly k squares (sides 1 … k), so the answer is the sum of all side values. O(r · c).`,
  },
  {
    lc: "best-time-to-buy-and-sell-stock", title: "Best Time to Buy and Sell Stock", diff: "E", topics: ["Array", "Dynamic Programming"],
    statement: `prices[i] is the price of a stock on day i. You may buy once and sell once later (on a later day). Print the largest profit you can make, or 0 if no trade makes money.`,
    reads: [["prices", "arr"]],
    output: "The maximum profit.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ prices[i] ≤ 10000",
    examples: [
      { in: "6\n8 2 6 4 9 3", why: "Buy at 2, sell at 9." },
      { in: "4\n9 7 4 1", why: "Prices only fall." },
    ],
    tests: ["1\n5", "2\n1 2", "3\n3 3 3"],
    gen: (r, i) => arrIn(prices(r, i)),
    solve(inp) { let lo = Infinity, best = 0; for (const p of tokens(inp).arr()) { lo = Math.min(lo, p); best = Math.max(best, p - lo); } return String(best); },
    editorial: `Scan the days, keeping the lowest price seen so far. Selling today gives today's price minus that minimum; keep the best of these. O(n), O(1) space.`,
  },
  {
    lc: "best-time-to-buy-and-sell-stock-ii", title: "Best Time to Buy and Sell Stock II", diff: "M", topics: ["Array", "Dynamic Programming", "Greedy"],
    statement: `prices[i] is the price of a stock on day i. You may make as many trades as you like, but you can hold at most one share at a time (sell before buying again). Buying and selling on the same day is allowed.

Print the largest total profit.`,
    reads: [["prices", "arr"]],
    output: "The maximum total profit.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ prices[i] ≤ 10000",
    examples: [
      { in: "6\n8 2 6 4 9 3", why: "Buy at 2 sell at 6, buy at 4 sell at 9: 4 + 5." },
      { in: "4\n1 2 3 4", why: "Buy on day 0, sell on day 3." },
    ],
    tests: ["1\n5", "3\n5 4 3"],
    gen: (r, i) => arrIn(prices(r, i)),
    solve(inp) { const a = tokens(inp).arr(); let s = 0; for (let i = 1; i < a.length; i++) s += Math.max(0, a[i] - a[i - 1]); return String(s); },
    editorial: `Every rise from one day to the next can be captured (buy the day before, sell that day), and any longer trade's profit is the sum of the daily changes inside it. So the answer is the sum of all positive day-to-day differences. O(n). A two-state DP (holding / not holding) gives the same result.`,
  },
  {
    lc: "best-time-to-buy-and-sell-stock-iii", title: "Best Time to Buy and Sell Stock III", diff: "H", topics: ["Array", "Dynamic Programming"],
    statement: `prices[i] is the price of a stock on day i. You may complete at most two trades (a trade is a buy followed by a later sell), holding at most one share at a time.

Print the largest total profit.`,
    reads: [["prices", "arr"]],
    output: "The maximum total profit.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ prices[i] ≤ 10000",
    examples: [
      { in: "8\n4 4 6 1 1 5 2 8", why: "Buy at 1 sell at 5, buy at 2 sell at 8: 4 + 6 = 10." },
      { in: "5\n1 2 3 4 5", why: "One trade is enough: 4." },
    ],
    tests: ["1\n5", "4\n7 6 4 3", "6\n1 5 1 5 1 5"],
    gen: (r, i) => arrIn(prices(r, i)),
    solve(inp) { return String(maxProfitK(2, tokens(inp).arr())); },
    brute(inp) { const p = tokens(inp).arr(); const n = p.length; if (n > 60) return this.solve(inp); const pre = Array(n).fill(0), suf = Array(n + 1).fill(0); let lo = Infinity; for (let i = 0; i < n; i++) { lo = Math.min(lo, p[i]); pre[i] = Math.max(i ? pre[i - 1] : 0, p[i] - lo); } let hi = -Infinity; for (let i = n - 1; i >= 0; i--) { hi = Math.max(hi, p[i]); suf[i] = Math.max(suf[i + 1], hi - p[i]); } let best = 0; for (let i = 0; i < n; i++) best = Math.max(best, pre[i] + suf[i + 1], pre[i]); return String(best); },
    editorial: `Track four values while scanning the prices: the best balance after the first buy, after the first sell, after the second buy and after the second sell. For each price: buy1 = max(buy1, -p), sell1 = max(sell1, buy1 + p), buy2 = max(buy2, sell1 - p), sell2 = max(sell2, buy2 + p). The answer is sell2. O(n). Equivalently, split the days in two and add the best single trade on each side.`,
  },
  {
    lc: "best-time-to-buy-and-sell-stock-iv", title: "Best Time to Buy and Sell Stock IV", diff: "H", topics: ["Array", "Dynamic Programming"],
    statement: `prices[i] is the price of a stock on day i. You may complete at most k trades (each a buy followed by a later sell), holding at most one share at a time.

Print the largest total profit.`,
    reads: [["k", "int"], ["prices", "arr"]],
    output: "The maximum total profit.",
    constraints: "1 ≤ k ≤ 100\n1 ≤ n ≤ 1000\n0 ≤ prices[i] ≤ 1000",
    examples: [
      { in: "2\n3\n2 4 1", why: "One trade, buy at 2 and sell at 4, is the best." },
      { in: "2\n6\n3 2 6 5 0 3", why: "Buy at 2 sell at 6, buy at 0 sell at 3: 7." },
    ],
    tests: ["1\n1\n5", "100\n5\n1 5 2 6 3", "3\n4\n9 8 7 6"],
    gen: (r, i) => `${r.int(1, i < 3 ? 3 : 100)}\n${arrIn(prices(r, i, 1000).slice(0, 1000))}`,
    solve(inp) { const t = tokens(inp); const k = t.int(); return String(maxProfitK(k, t.arr())); },
    editorial: `Generalise the two-trade solution: buy[j] and sell[j] are the best balances after the j-th buy and j-th sell. For each price, for j = 1 … k: buy[j] = max(buy[j], sell[j - 1] - p), sell[j] = max(sell[j], buy[j] + p). The answer is sell[k]. O(n · k). If k ≥ n / 2 the limit never binds and the unlimited-trades answer can be used instead.`,
  },
  {
    lc: "best-time-to-buy-and-sell-stock-with-transaction-fee", title: "Best Time to Buy and Sell Stock with Transaction Fee", diff: "M", topics: ["Array", "Dynamic Programming", "Greedy"],
    statement: `prices[i] is the price of a stock on day i. You may make any number of trades, holding at most one share at a time, but every completed trade costs a fee.

Print the largest total profit.`,
    reads: [["prices", "arr"], ["fee", "int"]],
    output: "The maximum total profit.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ prices[i] ≤ 10000\n0 ≤ fee ≤ 10000",
    examples: [
      { in: "6\n1 3 2 8 4 9\n2", why: "Buy at 1 sell at 8, buy at 4 sell at 9: (7 - 2) + (5 - 2) = 8." },
      { in: "4\n1 4 2 5\n3", why: "One trade 1 → 5 earns 4 - 3 = 1; two trades would pay the fee twice." },
    ],
    tests: ["1\n5\n0", "3\n1 2 3\n5"],
    gen: (r, i) => `${arrIn(prices(r, i))}\n${r.int(0, i % 2 ? 50 : 1000)}`,
    solve(inp) { const t = tokens(inp); const p = t.arr(), fee = t.int(); let hold = -Infinity, free = 0; for (const x of p) { const h = Math.max(hold, free - x); free = Math.max(free, hold + x - fee); hold = h; } return String(free); },
    editorial: `Two states per day: the best balance while holding a share and while holding none. hold = max(hold, free - price); free = max(free, hold + price - fee). The answer is free at the end. O(n).`,
  },
  {
    lc: "best-time-to-buy-and-sell-stock-with-cooldown", title: "Best Time to Buy and Sell Stock with Cooldown", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `prices[i] is the price of a stock on day i. You may make any number of trades, holding at most one share at a time, but after selling you must skip the next day (no buying on the day right after a sale).

Print the largest total profit.`,
    reads: [["prices", "arr"]],
    output: "The maximum total profit.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ prices[i] ≤ 10000",
    examples: [
      { in: "5\n1 2 3 0 2", why: "Buy 1, sell 2, cool down, buy 0, sell 2: 3." },
      { in: "1\n4", why: "No trade possible." },
    ],
    tests: ["2\n1 9", "4\n1 4 2 7"],
    gen: (r, i) => arrIn(prices(r, i)),
    solve(inp) { const p = tokens(inp).arr(); let hold = -Infinity, sold = 0, rest = 0; for (const x of p) { const h = Math.max(hold, rest - x); const s = hold + x; rest = Math.max(rest, sold); sold = s; hold = h; } return String(Math.max(sold, rest)); },
    editorial: `Three states: holding a share, just sold today (so tomorrow is a cooldown), and resting with no share and free to buy. hold = max(hold, rest - price); sold = hold + price; rest = max(rest, previous sold). The answer is max(sold, rest) at the end. O(n).`,
  },
  {
    lc: "partition-equal-subset-sum", title: "Partition Equal Subset Sum", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `Decide whether the array nums can be split into two groups with equal sums (every element goes to exactly one group).`,
    reads: [["nums", "arr"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 200\n1 ≤ nums[i] ≤ 100",
    examples: [
      { in: "4\n2 9 4 3", why: "9 = 2 + 4 + 3." },
      { in: "3\n1 2 4", why: "The total is odd." },
    ],
    tests: ["1\n2", "2\n5 5", "4\n1 1 1 5"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(20, 200); const a = r.arr(n, 1, i % 2 ? 100 : 30); if (i % 3 === 0) { const s = a.reduce((x, y) => x + y, 0); if (s % 2) a[0] += a[0] < 100 ? 1 : -1; } return arrIn(a); },
    solve(inp) { const a = tokens(inp).arr(); const s = a.reduce((x, y) => x + y, 0); if (s % 2) return "false"; const h = s / 2; const ok = new Uint8Array(h + 1); ok[0] = 1; for (const x of a) for (let v = h; v >= x; v--) if (ok[v - x]) ok[v] = 1; return bool(ok[h]); },
    editorial: `The two groups must each sum to half the total, so an odd total is impossible. Otherwise it is a subset-sum question: can some elements reach total / 2? Keep a boolean table reachable[v] and for each element go through v from high to low setting reachable[v] |= reachable[v - x]. O(n · total).`,
  },
  {
    lc: "last-stone-weight-ii", title: "Last Stone Weight II", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `Stones have weights stones[i]. Repeatedly pick any two stones x ≤ y and smash them: if x = y both disappear, otherwise only a stone of weight y - x remains. You stop when at most one stone is left.

Print the smallest possible weight of the stone left (0 if none is left).`,
    reads: [["stones", "arr"]],
    output: "The smallest possible final weight.",
    constraints: "1 ≤ n ≤ 30\n1 ≤ stones[i] ≤ 100",
    examples: [
      { in: "6\n2 7 4 1 8 1", why: "The stones can be split into groups of sum 11 and 12; the result is 1." },
      { in: "2\n5 5", why: "Both disappear." },
    ],
    tests: ["1\n7", "3\n1 1 4"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(15, 30), 1, 100)),
    solve(inp) { const a = tokens(inp).arr(); const s = a.reduce((x, y) => x + y, 0); const ok = new Uint8Array(s + 1); ok[0] = 1; for (const x of a) for (let v = s; v >= x; v--) if (ok[v - x]) ok[v] = 1; for (let v = Math.floor(s / 2); v >= 0; v--) if (ok[v]) return String(s - 2 * v); return null; },
    editorial: `Every smashing sequence ends with the difference between two groups of stones (one group with plus signs, the other with minus), and every split into two groups can be achieved. So find the subset sum closest to total / 2 from below: with subset-sum DP over sums, the answer is total - 2 · best. O(n · total).`,
  },
  {
    lc: "coin-change", title: "Coin Change", diff: "M", topics: ["Array", "Dynamic Programming", "Breadth-First Search"],
    statement: `You have unlimited coins of each value in coins. Print the fewest coins that add up to amount exactly, or -1 if it cannot be done.`,
    reads: [["coins", "arr"], ["amount", "int"]],
    output: "The minimum number of coins, or -1.",
    constraints: "1 ≤ len(coins) ≤ 12\n1 ≤ coins[i] ≤ 100000\n0 ≤ amount ≤ 10000",
    examples: [
      { in: "3\n1 4 5\n12", why: "4 + 4 + 4 (greedy 5 + 5 + 1 + 1 needs four)." },
      { in: "1\n3\n7", why: "Multiples of 3 never reach 7." },
    ],
    tests: ["1\n1\n0", "2\n2 5\n3", "3\n7 3 100000\n10000"],
    gen: (r, i) => `${arrIn(r.distinct(r.int(1, i < 3 ? 3 : 12), 1, i % 2 ? 50 : 2000))}\n${r.int(0, i < 3 ? 30 : 10000)}`,
    solve(inp) { const t = tokens(inp); const c = t.arr(), A = t.int(); const d = Array(A + 1).fill(Infinity); d[0] = 0; for (let v = 1; v <= A; v++) for (const x of c) if (x <= v && d[v - x] + 1 < d[v]) d[v] = d[v - x] + 1; return String(d[A] === Infinity ? -1 : d[A]); },
    editorial: `best[v] = 1 + min over coins x ≤ v of best[v - x], with best[0] = 0; unreachable amounts stay infinite. Fill v from 1 to amount. O(amount · len(coins)). Greedy by the largest coin does not work in general.`,
  },
  {
    lc: "target-sum", title: "Target Sum", diff: "M", topics: ["Array", "Dynamic Programming", "Backtracking"],
    statement: `Put a + or a - sign in front of every number in nums, then add everything up. Count the sign choices whose result equals target.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "The number of sign choices.",
    constraints: "1 ≤ n ≤ 20\n0 ≤ nums[i] ≤ 1000\n-1000 ≤ target ≤ 1000",
    examples: [
      { in: "4\n1 1 2 3\n1", why: "+1 -1 -2 +3, -1 +1 -2 +3 and +1 +1 +2 -3." },
      { in: "1\n4\n4", why: "Only +4." },
    ],
    tests: ["1\n0\n0", "3\n0 0 1\n1", "2\n5 5\n3"],
    gen: (r, i) => { const a = r.arr(i < 3 ? r.int(1, 6) : r.int(12, 20), 0, i % 2 ? 5 : 60); const T = r.bool(0.8) ? a.reduce((s, x) => s + (r.bool(0.5) ? x : -x), 0) : r.int(-10, 10); return `${arrIn(a)}\n${Math.max(-1000, Math.min(1000, T))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(), T = t.int(); let m = new Map([[0, 1]]); for (const x of a) { const nm = new Map(); for (const [s, c] of m) { nm.set(s + x, (nm.get(s + x) || 0) + c); nm.set(s - x, (nm.get(s - x) || 0) + c); } m = nm; } return String(m.get(T) || 0); },
    brute(inp) { const t = tokens(inp); const a = t.arr(), T = t.int(); let c = 0; for (let m = 0; m < 1 << a.length; m++) { let s = 0; for (let k = 0; k < a.length; k++) s += m >> k & 1 ? a[k] : -a[k]; if (s === T) c++; } return String(c); },
    editorial: `If P is the sum of the numbers with a plus sign, the result is 2P - total, so we need P = (total + target) / 2: count the subsets with that sum (0 if it is not a non-negative integer). Counting subsets with a given sum is the classic DP ways[v] += ways[v - x], with v going downwards; zeros correctly double the count. O(n · total).`,
  },
  {
    lc: "coin-change-ii", title: "Coin Change II", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `You have unlimited coins of each value in coins. Count the combinations of coins that add up to amount (the order of coins does not matter). Print the count modulo 1000000007.`,
    reads: [["amount", "int"], ["coins", "arr"]],
    output: "The number of combinations modulo 1000000007.",
    constraints: "0 ≤ amount ≤ 5000\n1 ≤ len(coins) ≤ 300\n1 ≤ coins[i] ≤ 5000, all different",
    examples: [
      { in: "5\n3\n1 2 5", why: "5, 2+2+1, 2+1+1+1 and 1+1+1+1+1." },
      { in: "3\n1\n2", why: "No way to make 3 from 2s." },
    ],
    tests: ["0\n1\n7", "10\n1\n10", "5000\n3\n1 2 3"],
    gen: (r, i) => `${r.int(0, i < 3 ? 20 : 5000)}\n${arrIn(r.distinct(r.int(1, i < 3 ? 4 : 60), 1, i % 2 ? 100 : 5000))}`,
    solve(inp) { const t = tokens(inp); const A = t.int(); const c = t.arr(); const d = Array(A + 1).fill(0); d[0] = 1; for (const x of c) for (let v = x; v <= A; v++) d[v] = (d[v] + d[v - x]) % MOD; return String(d[A]); },
    editorial: `ways[v] counts combinations for amount v using the coins processed so far. Process coins one at a time, and for each coin go upwards: ways[v] += ways[v - coin]. Putting the coin loop outside counts each multiset once (orderings are not counted separately). Start with ways[0] = 1. O(amount · len(coins)).`,
  },
  {
    lc: "longest-increasing-subsequence", title: "Longest Increasing Subsequence", diff: "M", topics: ["Array", "Binary Search", "Dynamic Programming"],
    statement: `Print the length of the longest strictly increasing subsequence of nums (elements in their original order, not necessarily adjacent).`,
    reads: [["nums", "arr"]],
    output: "The length of the longest strictly increasing subsequence.",
    constraints: "1 ≤ n ≤ 2500\n-10000 ≤ nums[i] ≤ 10000",
    examples: [
      { in: "8\n5 1 6 2 7 3 8 4", why: "1 2 3 4 (or 5 6 7 8)." },
      { in: "4\n7 7 7 7", why: "Strictly increasing: only one element." },
    ],
    tests: ["1\n0", "5\n1 2 3 4 5", "5\n5 4 3 2 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 10) : r.int(800, 2500), i % 2 ? -10000 : -50, i % 2 ? 10000 : 50)),
    solve(inp) { const tails = []; for (const x of tokens(inp).arr()) { let lo = 0, hi = tails.length; while (lo < hi) { const m = (lo + hi) >> 1; if (tails[m] < x) lo = m + 1; else hi = m; } tails[lo] = x; } return String(tails.length); },
    brute(inp) { const a = tokens(inp).arr(); const d = a.map(() => 1); for (let i = 0; i < a.length; i++) for (let j = 0; j < i; j++) if (a[j] < a[i]) d[i] = Math.max(d[i], d[j] + 1); return String(Math.max(...d)); },
    editorial: `O(n²) DP: len[i] = 1 + max len[j] over j < i with nums[j] < nums[i]. Faster: keep tails[k] = the smallest possible last element of an increasing subsequence of length k + 1. For each number, binary search the first tail ≥ it and replace it (or append if none). The number of tails is the answer. O(n log n).`,
  },
  {
    lc: "largest-divisible-subset", title: "Largest Divisible Subset", diff: "M", topics: ["Array", "Math", "Dynamic Programming", "Sorting"],
    statement: `nums holds distinct positive integers. Find the largest subset in which, for every pair of elements, the larger is divisible by the smaller.

Print the subset in increasing order. If several largest subsets exist, print the one that is lexicographically smallest when written in increasing order (compare first elements, then second elements, and so on).`,
    reads: [["nums", "arr"]],
    output: "The subset in increasing order, separated by spaces.",
    constraints: "1 ≤ n ≤ 1000\n1 ≤ nums[i] ≤ 2000000000, all different",
    examples: [
      { in: "4\n3 1 6 2", why: "Both 1 2 6 and 1 3 6 have three elements; 1 2 6 is smaller." },
      { in: "4\n1 2 4 8", why: "The whole array." },
    ],
    tests: ["1\n7", "3\n5 7 11", "5\n2 3 4 9 27"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(300, 1000); const set = new Set(); while (set.size < n) set.add(r.bool(0.5) ? r.int(1, 3000) : r.pick([1, 2, 3, 5]) * 2 ** r.int(0, 20) * 3 ** r.int(0, 6)); return arrIn(r.shuffle([...set].filter((x) => x <= 2000000000)).slice(0, 1000)); },
    solve(inp) { const a = tokens(inp).arr().sort((x, y) => x - y); const n = a.length; const len = Array(n).fill(1); for (let i = n - 1; i >= 0; i--) for (let j = i + 1; j < n; j++) if (a[j] % a[i] === 0 && len[j] + 1 > len[i]) len[i] = len[j] + 1; const best = Math.max(...len); let i = len.findIndex((l) => l === best); const out = [a[i]]; while (len[i] > 1) { let j = i + 1; while (!(a[j] % a[i] === 0 && len[j] === len[i] - 1)) j++; out.push(a[j]); i = j; } return join(out); },
    editorial: `Sort the numbers. In sorted order a subset is valid exactly when each element divides the next, so this is a longest-chain problem. Compute len[i] = the longest chain starting at a[i] (going right): 1 + max len[j] over j > i with a[i] dividing a[j]. To get the lexicographically smallest largest chain, start at the smallest element with the maximum len, and repeatedly step to the smallest a[j] that a[i] divides with len[j] = len[i] - 1. O(n²).`,
  },
  {
    lc: "longest-string-chain", title: "Longest String Chain", diff: "M", topics: ["Array", "Hash Table", "String", "Dynamic Programming", "Sorting"],
    statement: `Word a is a predecessor of word b if you can insert exactly one letter anywhere in a (without changing the order of the other letters) to get b. A word chain is a sequence of words where each word is a predecessor of the next.

Using words from the list, print the length of the longest possible word chain.`,
    reads: [["words", "words"]],
    output: "The length of the longest chain.",
    constraints: "1 ≤ len(words) ≤ 1000\n1 ≤ word length ≤ 16\nLower-case letters.",
    examples: [
      { in: "6\nb ab abc ac bac bdac", why: "b → ab → bac → bdac (or b → ab → abc …): 4." },
      { in: "2\nxy zw", why: "No word is a predecessor of the other." },
    ],
    tests: ["1\na", "3\na a a", "3\nabc ab a"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(300, 1000); const ws = []; while (ws.length < n) { let w = r.str(r.int(1, 2), "abc"); ws.push(w); const steps = r.int(0, 10); for (let k = 0; k < steps && ws.length < n && w.length < 16; k++) { const p = r.int(0, w.length); w = w.slice(0, p) + r.str(1, "abcd") + w.slice(p); if (r.bool(0.8)) ws.push(w); } } return `${n}\n${r.shuffle(ws).join(" ")}`; },
    solve(inp) { const t = tokens(inp); const ws = [...new Set(t.strs(t.int()))].sort((a, b) => a.length - b.length); const best = new Map(); let ans = 0; for (const w of ws) { let b = 1; for (let k = 0; k < w.length; k++) { const p = w.slice(0, k) + w.slice(k + 1); if (best.has(p)) b = Math.max(b, best.get(p) + 1); } best.set(w, b); ans = Math.max(ans, b); } return String(ans); },
    editorial: `Sort words by length. For each word, its longest chain ending there is 1 + the best over the words obtained by deleting one of its letters (look them up in a hash map of results so far). The answer is the largest value. O(n · L²) for word length L.`,
  },
  {
    lc: "number-of-longest-increasing-subsequence", title: "Number of Longest Increasing Subsequence", diff: "M", topics: ["Array", "Dynamic Programming", "Binary Indexed Tree"],
    statement: `Count the longest strictly increasing subsequences of nums. Two subsequences are different if they use different sets of positions, even when their values are equal.`,
    reads: [["nums", "arr"]],
    output: "The number of longest strictly increasing subsequences.",
    constraints: "1 ≤ n ≤ 2000\n-1000000 ≤ nums[i] ≤ 1000000\nThe answer fits in a signed 32-bit integer.",
    examples: [
      { in: "5\n1 3 5 4 7", why: "1 3 5 7 and 1 3 4 7." },
      { in: "4\n2 2 2 2", why: "Every single element is a longest increasing subsequence." },
    ],
    tests: ["1\n5", "4\n1 2 1 2", "6\n3 1 2 3 1 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 10) : r.int(500, 2000), -(i % 2 ? 1000000 : 30), i % 2 ? 1000000 : 30)),
    solve(inp) { const a = tokens(inp).arr(); const n = a.length; const L = Array(n).fill(1), C = Array(n).fill(1n); for (let i = 0; i < n; i++) for (let j = 0; j < i; j++) if (a[j] < a[i]) { if (L[j] + 1 > L[i]) { L[i] = L[j] + 1; C[i] = C[j]; } else if (L[j] + 1 === L[i]) C[i] += C[j]; } const m = Math.max(...L); let s = 0n; for (let i = 0; i < n; i++) if (L[i] === m) s += C[i]; if (s >= 2n ** 31n) return null; return String(s); },
    editorial: `For each index keep len[i], the longest increasing subsequence ending at i, and cnt[i], how many such subsequences there are. For every j < i with nums[j] < nums[i]: if len[j] + 1 beats len[i], take it and copy cnt[j]; if it ties, add cnt[j]. Finally add up cnt over the indices with the maximum len. O(n²); a Fenwick tree over values gives O(n log n).`,
  },
  {
    lc: "longest-common-subsequence", title: "Longest Common Subsequence", diff: "M", topics: ["String", "Dynamic Programming"],
    statement: `Print the length of the longest common subsequence of text1 and text2: the longest string that can be obtained from both by deleting characters without reordering the rest.`,
    reads: [["text1", "word"], ["text2", "word"]],
    output: "The length of the longest common subsequence.",
    constraints: "1 ≤ length ≤ 1000\nLower-case letters.",
    examples: [
      { in: "abcde\nace", why: "ace." },
      { in: "abc\ndef", why: "Nothing in common." },
    ],
    tests: ["a\na", "a\nb", "aaaa\naa"],
    gen: (r, i) => { const al = i % 2 ? "abc" : "abcdefghijklmnopqrstuvwxyz"; return `${r.str(i < 3 ? r.int(1, 8) : r.int(300, 1000), al)}\n${r.str(i < 3 ? r.int(1, 8) : r.int(300, 1000), al)}`; },
    solve(inp) { const t = tokens(inp); return String(lcs(t.str(), t.str())); },
    editorial: `L[i][j] = the answer for the first i characters of text1 and the first j of text2. If the last characters match, L[i][j] = L[i - 1][j - 1] + 1; otherwise max(L[i - 1][j], L[i][j - 1]). Two rows are enough. O(n · m).`,
  },
  {
    lc: "longest-palindromic-subsequence", title: "Longest Palindromic Subsequence", diff: "M", topics: ["String", "Dynamic Programming"],
    statement: `Print the length of the longest subsequence of s that reads the same forwards and backwards.`,
    reads: [["s", "word"]],
    output: "The length of the longest palindromic subsequence.",
    constraints: "1 ≤ |s| ≤ 1000\nLower-case letters.",
    examples: [
      { in: "bbbab", why: "bbbb." },
      { in: "character", why: "carac." },
    ],
    tests: ["a", "ab", "aaaa"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 10) : r.int(300, 1000), i % 2 ? "ab" : "abcdefghij"),
    solve(inp) { return String(lps(inp.trim())); },
    editorial: `P[i][j] = the answer for s[i..j]. If s[i] = s[j], P[i][j] = P[i + 1][j - 1] + 2; otherwise max(P[i + 1][j], P[i][j - 1]). Fill by increasing length. O(n²). Equivalently, it is the longest common subsequence of s and its reverse.`,
  },
  {
    lc: "minimum-insertion-steps-to-make-a-string-palindrome", title: "Minimum Insertion Steps to Make a String Palindrome", diff: "H", topics: ["String", "Dynamic Programming"],
    statement: `In one step you may insert any character anywhere in s. Print the fewest steps needed to turn s into a palindrome.`,
    reads: [["s", "word"]],
    output: "The minimum number of insertions.",
    constraints: "1 ≤ |s| ≤ 1000\nLower-case letters.",
    examples: [
      { in: "abca", why: "Insert b to get abcba (or c to get acbca)." },
      { in: "level", why: "Already a palindrome." },
    ],
    tests: ["a", "ab", "abcd"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 10) : r.int(300, 1000), i % 2 ? "ab" : "abcdefghij"),
    solve(inp) { const s = inp.trim(); return String(s.length - lps(s)); },
    editorial: `The characters of a longest palindromic subsequence can stay; every other character needs a mirrored partner inserted. So the answer is |s| minus the longest palindromic subsequence (the LCS of s and its reverse). O(n²).`,
  },
  {
    lc: "delete-operation-for-two-strings", title: "Delete Operation for Two Strings", diff: "M", topics: ["String", "Dynamic Programming"],
    statement: `In one step you delete one character from either word1 or word2. Print the fewest steps needed to make the two words equal.`,
    reads: [["word1", "word"], ["word2", "word"]],
    output: "The minimum number of deletions.",
    constraints: "1 ≤ length ≤ 1000\nLower-case letters.",
    examples: [
      { in: "sea\neat", why: "Delete s from sea and t from eat: both become ea." },
      { in: "abc\nabc", why: "Already equal." },
    ],
    tests: ["a\nb", "ab\nba"],
    gen: (r, i) => { const al = i % 2 ? "abc" : "abcdefghij"; return `${r.str(i < 3 ? r.int(1, 8) : r.int(300, 1000), al)}\n${r.str(i < 3 ? r.int(1, 8) : r.int(300, 1000), al)}`; },
    solve(inp) { const t = tokens(inp); const a = t.str(), b = t.str(); return String(a.length + b.length - 2 * lcs(a, b)); },
    editorial: `What remains is a common subsequence, so keep a longest one: the answer is len(word1) + len(word2) - 2 · LCS(word1, word2). O(n · m).`,
  },
  {
    lc: "shortest-common-supersequence", title: "Shortest Common Supersequence", diff: "H", topics: ["String", "Dynamic Programming"],
    statement: `A supersequence of a string t is a string from which t can be obtained by deleting characters. Print the shortest string that is a supersequence of both str1 and str2.

If there are several, print the lexicographically smallest one.`,
    reads: [["str1", "word"], ["str2", "word"]],
    output: "The lexicographically smallest shortest common supersequence.",
    constraints: "1 ≤ length ≤ 1000\nLower-case letters.",
    examples: [
      { in: "abac\ncab", why: "cabac has length 5, the shortest possible." },
      { in: "ab\nba", why: "aba and bab are both shortest; aba is smaller." },
    ],
    tests: ["a\na", "abc\ndef", "aaaa\naaaa"],
    gen: (r, i) => { const al = i % 2 ? "abc" : "abcdefghij"; return `${r.str(i < 3 ? r.int(1, 6) : r.int(300, 1000), al)}\n${r.str(i < 3 ? r.int(1, 6) : r.int(300, 1000), al)}`; },
    solve(inp) {
      const t = tokens(inp); const a = t.str(), b = t.str(); const n = a.length, m = b.length;
      const d = Array.from({ length: n + 1 }, () => new Int32Array(m + 1)); for (let i = n; i >= 0; i--) for (let j = m; j >= 0; j--) d[i][j] = i === n ? m - j : j === m ? n - i : a[i] === b[j] ? 1 + d[i + 1][j + 1] : 1 + Math.min(d[i + 1][j], d[i][j + 1]);
      let i = 0, j = 0, out = ""; while (i < n || j < m) { if (i === n) { out += b.slice(j); break; } if (j === m) { out += a.slice(i); break; } if (a[i] === b[j]) { out += a[i]; i++; j++; continue; } const ca = d[i + 1][j] + 1 === d[i][j], cb = d[i][j + 1] + 1 === d[i][j]; if (ca && (!cb || a[i] < b[j])) out += a[i++]; else out += b[j++]; }
      return out;
    },
    brute(inp) { const t = tokens(inp); const a = t.str(), b = t.str(); if (a.length + b.length > 10) return this.solve(inp); const memo = new Map(); const go = (i, j) => { const k = i * 100 + j; if (memo.has(k)) return memo.get(k); let res; if (i === a.length) res = b.slice(j); else if (j === b.length) res = a.slice(i); else { const opts = [a[i] + go(i + 1, j), b[j] + go(i, j + 1)]; if (a[i] === b[j]) opts.push(a[i] + go(i + 1, j + 1)); opts.sort((x, y) => x.length - y.length || (x < y ? -1 : x > y ? 1 : 0)); res = opts[0]; } memo.set(k, res); return res; }; return go(0, 0); },
    editorial: `Let S[i][j] be the shortest supersequence length of the suffixes str1[i..] and str2[j..]: if the first characters match, 1 + S[i + 1][j + 1]; otherwise 1 + min(S[i + 1][j], S[i][j + 1]). Then build the answer from the front. When the next characters match, output that character and advance both (this is always optimal and never worse lexicographically). Otherwise output whichever next character keeps the length optimal, choosing the smaller character when both do. When one string is used up, copy the rest of the other. O(n · m).`,
  },
  {
    lc: "distinct-subsequences", title: "Distinct Subsequences", diff: "H", topics: ["String", "Dynamic Programming"],
    statement: `Count the ways to choose positions in s whose characters, read in order, spell t. Print the count modulo 1000000007.`,
    reads: [["s", "word"], ["t", "word"]],
    output: "The number of ways modulo 1000000007.",
    constraints: "1 ≤ |s|, |t| ≤ 1000\nLower-case letters.",
    examples: [
      { in: "babgbag\nbag", why: "Five ways to pick b, a, g in order." },
      { in: "abc\nabcd", why: "t is longer than s." },
    ],
    tests: ["a\na", "aaaa\naa", "abc\nd"],
    gen: (r, i) => { const al = i % 2 ? "ab" : "abc"; return `${r.str(i < 3 ? r.int(1, 8) : r.int(500, 1000), al)}\n${r.str(i < 3 ? r.int(1, 4) : r.int(2, 200), al)}`; },
    solve(inp) { const tk = tokens(inp); const s = tk.str(), t = tk.str(); const d = Array(t.length + 1).fill(0); d[0] = 1; for (const c of s) for (let j = t.length; j >= 1; j--) if (t[j - 1] === c) d[j] = (d[j] + d[j - 1]) % MOD; return String(d[t.length]); },
    editorial: `ways[j] = the number of ways to spell the first j characters of t using the part of s seen so far. For each character c of s, go through j downwards and, where t[j - 1] = c, add ways[j - 1] to ways[j] (use this c as the j-th letter). Start with ways[0] = 1. O(|s| · |t|).`,
  },
  {
    lc: "edit-distance", title: "Edit Distance", diff: "M", topics: ["String", "Dynamic Programming"],
    statement: `In one operation you may insert a character, delete a character, or replace a character in word1. Print the fewest operations that turn word1 into word2.`,
    reads: [["word1", "str"], ["word2", "str"]],
    output: "The minimum number of operations.",
    constraints: "0 ≤ length ≤ 500\nLower-case letters. A word may be empty (an empty line).",
    examples: [
      { in: "kitten\nsitting", why: "Replace k by s, e by i, and insert g." },
      { in: "flaw\nlawn", why: "Delete f, insert n." },
    ],
    tests: ["\nabc", "abc\n", "a\na", "\n"],
    gen: (r, i) => { const al = i % 2 ? "ab" : "abcdefgh"; return `${r.str(i < 3 ? r.int(0, 6) : r.int(100, 500), al)}\n${r.str(i < 3 ? r.int(0, 6) : r.int(100, 500), al)}`; },
    solve(inp) { const L = lines(inp); const a = (L[0] || "").trim(), b = (L[1] || "").trim(); let prev = Array.from({ length: b.length + 1 }, (_, j) => j); for (let i = 1; i <= a.length; i++) { const cur = [i]; for (let j = 1; j <= b.length; j++) cur[j] = a[i - 1] === b[j - 1] ? prev[j - 1] : 1 + Math.min(prev[j - 1], prev[j], cur[j - 1]); prev = cur; } return String(prev[b.length]); },
    editorial: `E[i][j] = the distance between the first i characters of word1 and the first j of word2. E[i][0] = i, E[0][j] = j. If the last characters match, E[i][j] = E[i - 1][j - 1]; otherwise 1 + min(replace E[i - 1][j - 1], delete E[i - 1][j], insert E[i][j - 1]). Two rows suffice. O(n · m).`,
  },
  {
    lc: "wildcard-matching", title: "Wildcard Matching", diff: "H", topics: ["String", "Dynamic Programming", "Greedy"],
    statement: `Decide whether the pattern p matches the whole string s. In the pattern, '?' matches any single character and '*' matches any sequence of characters, including the empty one; other characters match themselves.`,
    reads: [["s", "str"], ["p", "str"]],
    output: "true or false.",
    constraints: "0 ≤ |s|, |p| ≤ 1000\ns has lower-case letters; p has lower-case letters, '?' and '*'. Either may be empty (an empty line).",
    examples: [
      { in: "adceb\n*a*b", why: "The first * matches nothing, the second matches dce." },
      { in: "acdcb\na*c?b", why: "No way to place the c and the ? so that the pattern ends at b." },
    ],
    tests: ["\n*", "\n", "a\n", "aa\na", "abc\n???", "ab\n*?*?*"],
    gen: (r, i) => { const al = i % 2 ? "ab" : "abc"; const s = r.str(i < 3 ? r.int(0, 8) : r.int(200, 1000), al); let p = ""; if (r.bool(0.6)) { for (let k = 0; k < s.length;) { const x = r.next(); if (x < 0.1) { p += "*"; k += r.int(0, 30); } else if (x < 0.2) { p += "?"; k++; } else p += s[k++]; } if (r.bool(0.5)) p = p.split("").map((c) => (r.bool(0.01) ? r.pick(al.split("")) : c)).join(""); } else p = Array.from({ length: r.int(0, i < 3 ? 6 : 300) }, () => r.pick([...al, "?", "*"])).join(""); return `${s}\n${p.slice(0, 1000)}`; },
    solve(inp) { const L = lines(inp); const s = (L[0] || "").trim(), p = (L[1] || "").trim(); let prev = new Uint8Array(s.length + 1); prev[0] = 1; for (const c of p) { const cur = new Uint8Array(s.length + 1); if (c === "*") { cur[0] = prev[0]; for (let j = 1; j <= s.length; j++) cur[j] = prev[j] || cur[j - 1]; } else for (let j = 1; j <= s.length; j++) cur[j] = prev[j - 1] && (c === "?" || c === s[j - 1]) ? 1 : 0; prev = cur; } return bool(prev[s.length]); },
    editorial: `M[i][j] = whether the first i pattern characters match the first j string characters. For '*': M[i][j] = M[i - 1][j] (match nothing) or M[i][j - 1] (absorb one more character). For '?' or a letter: M[i - 1][j - 1] and the characters agree. M[0][0] is true. Fill one pattern character at a time. O(|s| · |p|). A greedy two-pointer method with backtracking to the last '*' also works.`,
  },
  {
    lc: "word-break", title: "Word Break", diff: "M", topics: ["Array", "Hash Table", "String", "Dynamic Programming", "Trie"],
    statement: `Decide whether s can be split into a sequence of one or more words from the dictionary. Dictionary words may be used more than once.`,
    reads: [["s", "word"], ["wordDict", "words"]],
    output: "true or false.",
    constraints: "1 ≤ |s| ≤ 2000\n1 ≤ len(wordDict) ≤ 1000\n1 ≤ word length ≤ 20\nLower-case letters; dictionary words are different.",
    examples: [
      { in: "applepenapple\n2\napple pen", why: "apple + pen + apple." },
      { in: "catsandog\n5\ncats dog sand and cat", why: "Whatever you take first, og is left over." },
    ],
    tests: ["a\n1\na", "ab\n1\na", "aaaaaaab\n3\na aa aaa"],
    gen: (r, i) => { const dict = [...new Set(Array.from({ length: i < 3 ? r.int(1, 5) : r.int(20, 300) }, () => r.str(r.int(1, i < 3 ? 3 : 6), "abc")))]; let s = ""; const L = i < 3 ? r.int(1, 12) : r.int(500, 2000); while (s.length < L) s += r.pick(dict); s = s.slice(0, L); if (r.bool(0.4)) { const p = r.int(0, s.length - 1); s = s.slice(0, p) + r.pick(["a", "b", "c", "d"]) + s.slice(p + 1); } return `${s}\n${dict.length}\n${dict.join(" ")}`; },
    solve(inp) { const t = tokens(inp); const s = t.str(); const d = new Set(t.strs(t.int())); const ok = new Uint8Array(s.length + 1); ok[0] = 1; for (let i = 1; i <= s.length; i++) for (let k = Math.max(0, i - 20); k < i; k++) if (ok[k] && d.has(s.slice(k, i))) { ok[i] = 1; break; } return bool(ok[s.length]); },
    editorial: `ok[i] = whether the first i characters can be split. ok[0] is true; ok[i] is true if for some k < i, ok[k] holds and s[k..i) is a dictionary word. Only k with i - k ≤ the longest word length need checking. Use a hash set (or a trie) for the dictionary. O(|s| · L) lookups.`,
  },
  {
    lc: "count-palindromic-subsequences", title: "Count Palindromic Subsequences", diff: "H", topics: ["String", "Dynamic Programming"],
    statement: `s is a string of digits. Count the subsequences of length 5 that are palindromes (choices of 5 positions i < j < k < l < m with s[i] = s[m] and s[j] = s[l]). Print the count modulo 1000000007.`,
    reads: [["s", "word"]],
    output: "The number of palindromic subsequences of length 5, modulo 1000000007.",
    constraints: "1 ≤ |s| ≤ 10000\ns has the digits 0 to 9.",
    examples: [
      { in: "1213121", why: "Five choices of positions, for example 12121 and 12321." },
      { in: "9999999", why: "Every choice of 5 positions: C(7, 5) = 21." },
    ],
    tests: ["1", "12345", "11111", "0000000000"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 12) : r.int(2000, 10000), i % 2 ? "01" : "0123456789"),
    solve(inp) { const s = inp.trim(); const n = s.length; const d = [...s].map(Number); const pre = Array(100).fill(0), cnt = Array(10).fill(0); const left = []; for (let k = 0; k < n; k++) { left.push([...pre]); for (let a = 0; a < 10; a++) pre[a * 10 + d[k]] += cnt[a]; cnt[d[k]]++; } const suf = Array(100).fill(0); cnt.fill(0); let ans = 0n; for (let k = n - 1; k >= 0; k--) { let sum = 0n; for (let x = 0; x < 100; x++) if (left[k][x] && suf[x]) sum += BigInt(left[k][x]) * BigInt(suf[x]); ans += sum; for (let a = 0; a < 10; a++) suf[a * 10 + d[k]] += cnt[a]; cnt[d[k]]++; } return String(ans % 1000000007n); },
    brute(inp) { const s = inp.trim(); if (s.length > 14) return this.solve(inp); let c = 0; const n = s.length; for (let a = 0; a < n; a++) for (let b = a + 1; b < n; b++) for (let k = b + 1; k < n; k++) for (let l = k + 1; l < n; l++) for (let m = l + 1; m < n; m++) if (s[a] === s[m] && s[b] === s[l]) c++; return String(c); },
    editorial: `Fix the middle position k. A palindrome xy?yx needs a pair "x then y" before k and a pair "y then x" after k. Precompute, for every position, how many ordered digit pairs (x, y) appear as subsequences in the prefix (100 counters, updated using counts of single digits) and likewise in the suffix. The answer is the sum over k and over the 100 pairs (x, y) of before[k][xy] · after[k][yx]. O(100 · n).`,
  },
  {
    lc: "burst-balloons", title: "Burst Balloons", diff: "H", topics: ["Array", "Dynamic Programming"],
    statement: `Balloons stand in a row; balloon i shows the number nums[i]. Bursting balloon i earns left · nums[i] · right coins, where left and right are the numbers on its current neighbours (balloons already burst are gone; a missing neighbour counts as 1).

Burst all balloons in the best order and print the most coins you can earn.`,
    reads: [["nums", "arr"]],
    output: "The maximum number of coins.",
    constraints: "1 ≤ n ≤ 300\n0 ≤ nums[i] ≤ 100",
    examples: [
      { in: "4\n3 1 5 8", why: "Burst 1, 5, 3, 8: 15 + 120 + 24 + 8 = 167." },
      { in: "2\n1 5", why: "Burst 1 then 5: 5 + 5 = 10." },
    ],
    tests: ["1\n7", "3\n0 0 0", "3\n2 3 4"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 7) : r.int(100, 300), 0, 100)),
    solve(inp) { const a = [1, ...tokens(inp).arr(), 1]; const n = a.length; const d = Array.from({ length: n }, () => new Float64Array(n)); for (let len = 2; len < n; len++) for (let l = 0; l + len < n; l++) { const r = l + len; let best = 0; for (let k = l + 1; k < r; k++) { const v = d[l][k] + d[k][r] + a[l] * a[k] * a[r]; if (v > best) best = v; } d[l][r] = best; } return String(d[0][n - 1]); },
    brute(inp) { const a = tokens(inp).arr(); if (a.length > 7) return this.solve(inp); const go = (xs) => { if (!xs.length) return 0; let b = 0; for (let k = 0; k < xs.length; k++) { const v = (k ? xs[k - 1] : 1) * xs[k] * (k + 1 < xs.length ? xs[k + 1] : 1) + go([...xs.slice(0, k), ...xs.slice(k + 1)]); if (v > b) b = v; } return b; }; return String(go(a)); },
    editorial: `Think about the last balloon burst in an interval. Pad the array with 1 at both ends. best[l][r] = the most coins from bursting all balloons strictly between l and r; if k is the last of them, its neighbours at that moment are l and r, so best[l][r] = max over k of best[l][k] + best[k][r] + a[l] · a[k] · a[r]. Fill by increasing interval length. O(n³).`,
  },
  {
    lc: "palindrome-partitioning-ii", title: "Palindrome Partitioning II", diff: "H", topics: ["String", "Dynamic Programming"],
    statement: `Cut s into pieces so that every piece is a palindrome. Print the fewest cuts needed.`,
    reads: [["s", "word"]],
    output: "The minimum number of cuts.",
    constraints: "1 ≤ |s| ≤ 2000\nLower-case letters.",
    examples: [
      { in: "aab", why: "aa | b." },
      { in: "abacdc", why: "aba | cdc." },
    ],
    tests: ["a", "ab", "aaaa", "abcde"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 10) : r.int(500, 2000), i % 2 ? "ab" : "abc"),
    solve(inp) { const s = inp.trim(); const n = s.length; const cut = Array.from({ length: n + 1 }, (_, i) => i - 1); for (let c = 0; c < n; c++) { for (let l = c, r = c; l >= 0 && r < n && s[l] === s[r]; l--, r++) cut[r + 1] = Math.min(cut[r + 1], cut[l] + 1); for (let l = c, r = c + 1; l >= 0 && r < n && s[l] === s[r]; l--, r++) cut[r + 1] = Math.min(cut[r + 1], cut[l] + 1); } return String(cut[n]); },
    editorial: `cuts[i] = the fewest cuts for the first i characters, with cuts[0] = -1. Every palindrome s[l..r] gives cuts[r + 1] ≤ cuts[l] + 1. Enumerate all palindromes by expanding around each centre (odd and even), updating cuts as you go. O(n²) time, O(n) space.`,
  },
  {
    lc: "partition-array-for-maximum-sum", title: "Partition Array for Maximum Sum", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `Split arr into contiguous pieces of length at most k. Then every element of a piece is replaced by the largest value in that piece.

Print the largest possible sum of the array after the replacement.`,
    reads: [["arr", "arr"], ["k", "int"]],
    output: "The maximum sum.",
    constraints: "1 ≤ n ≤ 500\n0 ≤ arr[i] ≤ 1000000000\n1 ≤ k ≤ n",
    examples: [
      { in: "7\n1 15 7 9 2 5 10\n3", why: "Pieces [1 15 7] [9] [2 5 10] become 15 15 15 9 10 10 10 = 84." },
      { in: "3\n4 1 2\n1", why: "k = 1: nothing changes." },
    ],
    tests: ["1\n5\n1", "4\n1 2 3 4\n4"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(200, 500); return `${arrIn(r.arr(n, 0, i % 2 ? 1000000000 : 100))}\n${r.int(1, i < 3 ? n : Math.min(n, 50))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(), k = t.int(); const d = Array(a.length + 1).fill(0); for (let i = 1; i <= a.length; i++) { let mx = 0; for (let len = 1; len <= k && len <= i; len++) { mx = Math.max(mx, a[i - len]); d[i] = Math.max(d[i], d[i - len] + mx * len); } } return String(d[a.length]); },
    editorial: `best[i] = the answer for the first i elements. The last piece has some length len ≤ k, so best[i] = max over len of best[i - len] + len · max(arr[i - len .. i - 1]); keep the running maximum while len grows. O(n · k). Sums can exceed 32 bits: use 64-bit integers.`,
  },
  {
    lc: "minimum-cost-to-cut-a-stick", title: "Minimum Cost to Cut a Stick", diff: "H", topics: ["Array", "Dynamic Programming", "Sorting"],
    statement: `A stick has length n, with positions 0 to n marked along it. You must cut it at every position listed in cuts, in any order you like. Each cut costs the length of the piece being cut at that moment.

Print the smallest total cost.`,
    reads: [["n", "int"], ["cuts", "arr"]],
    output: "The minimum total cost.",
    constraints: "2 ≤ n ≤ 1000000\n1 ≤ len(cuts) ≤ 100\n0 < cuts[i] < n, all different",
    examples: [
      { in: "7\n4\n1 3 4 5", why: "Cutting at 3, 5, 1, 4 costs 7 + 4 + 3 + 2 = 16." },
      { in: "10\n1\n4", why: "One cut of the whole stick." },
    ],
    tests: ["2\n1\n1", "100\n3\n50 25 75"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 20) : r.int(1000, 1000000); const c = r.distinct(Math.min(n - 1, i < 3 ? r.int(1, 5) : r.int(50, 100)), 1, n - 1); return `${n}\n${arrIn(c)}`; },
    solve(inp) { const t = tokens(inp); const n = t.int(); const c = [0, ...t.arr().sort((a, b) => a - b), n]; const m = c.length; const d = Array.from({ length: m }, () => Array(m).fill(0)); for (let len = 2; len < m; len++) for (let l = 0; l + len < m; l++) { const r = l + len; let best = Infinity; for (let k = l + 1; k < r; k++) best = Math.min(best, d[l][k] + d[k][r]); d[l][r] = best + c[r] - c[l]; } return String(d[0][m - 1]); },
    editorial: `Sort the cuts and add 0 and n as end points. cost[l][r] = the cheapest way to make every cut strictly between positions c[l] and c[r]: the first cut k costs c[r] - c[l], and splits the work into cost[l][k] + cost[k][r]. Take the minimum over k, filling by increasing interval length. O(m³) for m cuts.`,
  },
  {
    lc: "parsing-a-boolean-expression", title: "Parsing A Boolean Expression", diff: "H", topics: ["String", "Stack", "Recursion"],
    statement: `Evaluate a boolean expression written with these forms:
- t is true and f is false;
- !(e) is the negation of e;
- &(e1,e2,...) is true when all of the expressions are true;
- |(e1,e2,...) is true when at least one of them is true.`,
    reads: [["expression", "word"]],
    output: "true or false.",
    constraints: "1 ≤ length ≤ 20000\nThe expression is valid and has no spaces.",
    examples: [
      { in: "&(|(f),!(f))", why: "|(f) is false, so the & is false." },
      { in: "|(f,&(t,t),!(t))", why: "&(t,t) is true." },
    ],
    tests: ["t", "f", "!(t)", "&(t,t,t,f)", "|(f,f,f)"],
    gen: (r, i) => { const big = i >= 3; const make = (depth) => { if (depth <= 0 || r.bool(0.25)) return r.pick(["t", "f"]); const op = r.pick(["!", "&", "|"]); if (op === "!") return `!(${make(depth - 1)})`; return `${op}(${Array.from({ length: r.int(1, big ? 4 : 3) }, () => make(depth - 1)).join(",")})`; }; let e; do e = make(big ? r.int(5, 9) : r.int(1, 3)); while (e.length > 18000); return e; },
    solve(inp) { const s = inp.trim(); const st = []; for (const c of s) { if (c === "," || c === "(") continue; if (c !== ")") { st.push(c); continue; } let hasT = false, hasF = false; while (st[st.length - 1] === "t" || st[st.length - 1] === "f") { if (st.pop() === "t") hasT = true; else hasF = true; } const op = st.pop(); st.push(op === "!" ? (hasF ? "t" : "f") : op === "&" ? (hasF ? "f" : "t") : hasT ? "t" : "f"); } return st[0] === "t" ? "true" : "false"; },
    editorial: `Use a stack of characters. Push operators and the values t and f; skip commas and opening parentheses. On a closing parenthesis, pop values until reaching an operator, noting whether any t and any f were seen, then push the result: ! gives the opposite of its single value, & is false if any f was seen, | is true if any t was seen. The final stack holds the answer. O(length).`,
  },
];
