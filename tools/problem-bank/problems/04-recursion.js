"use strict";
const { tokens, lines, arrIn, gridIn, bool, join } = require("../lib");

const MOD = 1000000007n;
const br = (a) => `[${a.join(" ")}]`;
/** Count on the first line, then one item per line. */
const listing = (items) => [String(items.length), ...items].join("\n");
const cmpLists = (x, y) => { for (let i = 0; i < Math.min(x.length, y.length); i++) if (x[i] !== y[i]) return x[i] - y[i]; return x.length - y.length; };

function powmod(b, e) { let r = 1n; b %= MOD; while (e > 0n) { if (e & 1n) r = (r * b) % MOD; b = (b * b) % MOD; e >>= 1n; } return r; }

// ---- sudoku: solver that counts solutions (up to 2) and a puzzle maker with a unique solution ----
function sudokuSolve(g, limit = 2) {
  const cells = g.split(""); let count = 0, first = null;
  const ok = (p, ch) => { const r = Math.floor(p / 9), c = p % 9; for (let i = 0; i < 9; i++) { if (cells[r * 9 + i] === ch || cells[i * 9 + c] === ch) return false; const br0 = 3 * Math.floor(r / 3) + Math.floor(i / 3), bc0 = 3 * Math.floor(c / 3) + (i % 3); if (cells[br0 * 9 + bc0] === ch) return false; } return true; };
  const go = () => {
    let best = -1, bestOpts = null;
    for (let p = 0; p < 81; p++) if (cells[p] === ".") { const opts = []; for (let d = 1; d <= 9; d++) if (ok(p, String(d))) opts.push(String(d)); if (!opts.length) return; if (!bestOpts || opts.length < bestOpts.length) { best = p; bestOpts = opts; } }
    if (best < 0) { count++; if (!first) first = cells.join(""); return; }
    for (const d of bestOpts) { cells[best] = d; go(); cells[best] = "."; if (count >= limit) return; }
  };
  go();
  return { count, first };
}
function makeSudoku(r, holes) {
  const base = (row, col) => ((row * 3 + Math.floor(row / 3) + col) % 9) + 1;
  const bands = r.shuffle([0, 1, 2]).flatMap((b) => r.shuffle([0, 1, 2]).map((x) => b * 3 + x));
  const stacks = r.shuffle([0, 1, 2]).flatMap((b) => r.shuffle([0, 1, 2]).map((x) => b * 3 + x));
  const digits = r.shuffle([1, 2, 3, 4, 5, 6, 7, 8, 9]);
  const cells = []; for (const row of bands) for (const col of stacks) cells.push(String(digits[base(row, col) - 1]));
  let removed = 0;
  for (const p of r.shuffle([...Array(81).keys()])) {
    if (removed >= holes) break;
    const keep = cells[p]; cells[p] = ".";
    if (sudokuSolve(cells.join("")).count !== 1) cells[p] = keep; else removed++;
  }
  const s = cells.join(""); return Array.from({ length: 9 }, (_, i) => s.slice(i * 9, i * 9 + 9)).join("\n");
}

module.exports = [
  {
    lc: "powx-n", title: "Pow(x, n)", diff: "M", topics: ["Math", "Recursion"],
    statement: `Compute x raised to the power n, where x is a real number and n is an integer (possibly negative or very large in absolute value).

Use fast exponentiation: multiplying x by itself n times is far too slow when n is around two billion.`,
    input: "A line with the real number x.\nA line with the integer n.",
    output: "x^n rounded to exactly 5 digits after the decimal point.",
    constraints: "-100 < x < 100, x has at most 2 digits after the decimal point\n-2147483648 ≤ n ≤ 2147483647\nx is not 0 when n < 0\n0.001 ≤ |x^n| ≤ 10000",
    starter: null,
    reads: null,
    examples: [
      { in: "2.00000\n10", why: "2^10 = 1024." },
      { in: "2.00000\n-2", why: "2^-2 = 1 / 4 = 0.25." },
    ],
    tests: ["1.00000\n2147483647", "-1.00000\n-2147483648", "0.50000\n-10", "1.10000\n50", "-2.00000\n13", "9.99000\n0"],
    gen: (r) => {
      for (;;) { const x = (r.int(-999, 999) / 100) || 1.5; const n = r.int(-20, 20); const v = Math.pow(x, n); if (Math.abs(v) >= 0.001 && Math.abs(v) <= 10000) return `${x.toFixed(5)}\n${n}`; }
    },
    solve(inp) {
      const t = tokens(inp); let x = t.int(); let n = BigInt(t.str());
      if (n < 0n) { x = 1 / x; n = -n; }
      let res = 1; while (n > 0n) { if (n & 1n) res *= x; x *= x; n >>= 1n; }
      return res.toFixed(5);
    },
    editorial: `Exponentiation by squaring: x^n = (x²)^(n/2) for even n, and x · x^(n-1) for odd n. Iteratively: while n > 0, multiply the result by x when the lowest bit of n is 1, square x, and shift n right. For negative n use 1/x and -n; store -n in a 64-bit integer because -(-2147483648) does not fit in 32 bits. O(log |n|) multiplications.`,
  },
  {
    lc: "generate-parentheses", title: "Generate Parentheses", diff: "M", topics: ["String", "Backtracking"],
    statement: `Print every string of n pairs of parentheses that is well-formed (every "(" is closed by a later ")" and no ")" comes before its "(").

List them in lexicographic order, where "(" comes before ")".`,
    reads: [["n", "int"]],
    output: "One string per line, in lexicographic order.",
    constraints: "1 ≤ n ≤ 7",
    examples: [
      { in: "3", why: "The five well-formed strings of three pairs." },
      { in: "1", why: "Only ()." },
    ],
    tests: ["2", "7", "6"],
    gen: (r) => String(r.int(4, 7)),
    solve(inp) { const n = tokens(inp).int(); const out = []; const go = (s, o, c) => { if (s.length === 2 * n) { out.push(s); return; } if (o < n) go(s + "(", o + 1, c); if (c < o) go(s + ")", o, c + 1); }; go("", 0, 0); return out.join("\n"); },
    editorial: `Backtracking with two counters: open (number of "(" used) and close. You may add "(" while open < n, and ")" while close < open. Trying "(" before ")" produces the strings in lexicographic order. The number of results is the n-th Catalan number.`,
  },
  {
    lc: "subsets", title: "Subsets", diff: "M", topics: ["Array", "Backtracking", "Bit Manipulation"],
    statement: `nums has distinct integers. Print all of its subsets (the power set), including the empty one.

Write each subset with its elements in increasing order, inside square brackets and separated by spaces, like [1 3]; the empty subset is []. List the subsets in lexicographic order of their elements, where a subset comes before any longer subset that starts with it.`,
    reads: [["nums", "arr"]],
    output: "First line: the number of subsets. Then one subset per line.",
    constraints: "1 ≤ n ≤ 10\n-10 ≤ nums[i] ≤ 10\nAll values are distinct.",
    examples: [
      { in: "3\n1 2 3", why: "[] [1] [1 2] [1 2 3] [1 3] [2] [2 3] [3]." },
      { in: "1\n0", why: "[] and [0]." },
    ],
    tests: ["2\n5 -5", "10\n1 2 3 4 5 6 7 8 9 10"],
    gen: (r) => arrIn(r.distinct(r.int(3, 9), -10, 10)),
    solve(inp) { const a = tokens(inp).arr().sort((x, y) => x - y); const out = []; const go = (i, cur) => { out.push(br(cur)); for (let j = i; j < a.length; j++) { cur.push(a[j]); go(j + 1, cur); cur.pop(); } }; go(0, []); return listing(out); },
    editorial: `Sort nums first. Backtrack: print the current subset, then for every index j from the current start onwards add nums[j], recurse with start j + 1, and remove it again. Visiting smaller elements first gives exactly the required order. There are 2^n subsets, so the work is O(n · 2^n).`,
  },
  {
    lc: "count-good-numbers", title: "Count Good Numbers", diff: "M", topics: ["Math", "Recursion"],
    statement: `A digit string (leading zeros allowed) is good if the digits at even positions (0, 2, 4, …) are even (0, 2, 4, 6, 8) and the digits at odd positions are prime (2, 3, 5, 7).

Count the good digit strings of length n. The count is huge, so print it modulo 1000000007.`,
    reads: [["n", "long"]],
    output: "The number of good strings of length n, modulo 1000000007.",
    constraints: "1 ≤ n ≤ 1000000000000000",
    examples: [
      { in: "1", why: "The five strings 0, 2, 4, 6 and 8." },
      { in: "4", why: "5 · 4 · 5 · 4 = 400." },
    ],
    tests: ["50", "1000000000000000", "999999999999999", "2"],
    gen: (r) => String(r.int(3, 1000000000) * r.int(1, 1000000)),
    solve(inp) { const n = BigInt(tokens(inp).str()); return String((powmod(5n, (n + 1n) / 2n) * powmod(4n, n / 2n)) % MOD); },
    editorial: `There are ⌈n / 2⌉ even positions with 5 choices each and ⌊n / 2⌋ odd positions with 4 choices each, so the answer is 5^⌈n/2⌉ · 4^⌊n/2⌋ mod 1000000007. Compute each power with fast modular exponentiation (square and multiply, reducing mod after every multiplication with 64-bit integers). O(log n).`,
  },
  {
    lc: "combination-sum", title: "Combination Sum", diff: "M", topics: ["Array", "Backtracking"],
    statement: `Given distinct positive integers candidates and a target, find all combinations of candidates that add up to target. A candidate may be used any number of times. Two combinations are the same if they use each number the same number of times.

Write each combination in non-decreasing order, separated by spaces, and list the combinations in lexicographic order.`,
    reads: [["candidates", "arr"], ["target", "int"]],
    output: "First line: the number of combinations. Then one combination per line.",
    constraints: "1 ≤ n ≤ 30\n2 ≤ candidates[i] ≤ 40, all distinct\n1 ≤ target ≤ 40",
    examples: [
      { in: "4\n2 3 6 7\n7", why: "2 + 2 + 3 and 7." },
      { in: "3\n2 3 5\n8", why: "2+2+2+2, 2+3+3 and 3+5." },
    ],
    tests: ["1\n2\n1", "1\n3\n9", "2\n7 3\n2"],
    gen: (r, i) => `${arrIn(r.distinct(r.int(1, 8), 2, 40))}\n${r.int(1, i % 2 ? 20 : 40)}`,
    solve(inp) { const t = tokens(inp); const a = t.arr().sort((x, y) => x - y); const target = t.int(); const out = []; const go = (i, left, cur) => { if (left === 0) { out.push(join(cur)); return; } for (let j = i; j < a.length && a[j] <= left; j++) { cur.push(a[j]); go(j, left - a[j], cur); cur.pop(); } }; go(0, target, []); return listing(out); },
    editorial: `Sort the candidates. Backtrack with (start index, remaining target): for each j ≥ start with candidates[j] ≤ remaining, take it and recurse with the same start j (it may be reused). Starting at j instead of 0 makes every combination non-decreasing, so each one is found once and in lexicographic order. Stop when the remaining target is 0.`,
  },
  {
    lc: "combination-sum-ii", title: "Combination Sum II", diff: "M", topics: ["Array", "Backtracking"],
    statement: `Given positive integers candidates (values may repeat) and a target, find all different combinations that add up to target. Each element of candidates can be used at most once, but equal values at different positions can both be used.

Write each combination in non-decreasing order and list the combinations in lexicographic order, without repeats.`,
    reads: [["candidates", "arr"], ["target", "int"]],
    output: "First line: the number of combinations. Then one combination per line.",
    constraints: "1 ≤ n ≤ 60\n1 ≤ candidates[i] ≤ 50\n1 ≤ target ≤ 30",
    examples: [
      { in: "7\n10 1 2 7 6 1 5\n8", why: "1 1 6, 1 2 5, 1 7 and 2 6." },
      { in: "5\n2 5 2 1 2\n5", why: "1 2 2 and 5." },
    ],
    tests: ["1\n1\n2", "4\n1 1 1 1\n3", "3\n4 4 4\n8"],
    gen: (r, i) => `${arrIn(r.arr(r.int(3, i % 2 ? 20 : 60), 1, 15))}\n${r.int(5, 30)}`,
    solve(inp) { const t = tokens(inp); const a = t.arr().sort((x, y) => x - y); const target = t.int(); const out = []; const go = (i, left, cur) => { if (left === 0) { out.push(join(cur)); return; } for (let j = i; j < a.length && a[j] <= left; j++) { if (j > i && a[j] === a[j - 1]) continue; cur.push(a[j]); go(j + 1, left - a[j], cur); cur.pop(); } }; go(0, target, []); return listing(out); },
    editorial: `Sort the candidates. Backtrack with a start index; each element is used once, so recurse with j + 1. To avoid repeated combinations, at one level of the recursion skip a value equal to the previous one (j > start and candidates[j] == candidates[j - 1]): choosing the first copy already covers it. Break early when candidates[j] exceeds the remaining target.`,
  },
  {
    lc: "subsets-ii", title: "Subsets II", diff: "M", topics: ["Array", "Backtracking"],
    statement: `nums may contain repeated values. Print all different subsets of nums (two subsets are the same when they contain the same values the same number of times), including the empty one.

Format each subset like [1 2 2] with its elements in non-decreasing order ([] for the empty one), and list them in lexicographic order, a subset coming before any longer subset that starts with it.`,
    reads: [["nums", "arr"]],
    output: "First line: the number of different subsets. Then one subset per line.",
    constraints: "1 ≤ n ≤ 10\n-10 ≤ nums[i] ≤ 10",
    examples: [
      { in: "3\n1 2 2", why: "[] [1] [1 2] [1 2 2] [2] [2 2]." },
      { in: "1\n0", why: "[] and [0]." },
    ],
    tests: ["3\n4 4 4", "4\n4 4 1 4", "10\n1 1 1 1 1 1 1 1 1 1"],
    gen: (r) => arrIn(r.arr(r.int(3, 10), -3, 3)),
    solve(inp) { const a = tokens(inp).arr().sort((x, y) => x - y); const out = []; const go = (i, cur) => { out.push(br(cur)); for (let j = i; j < a.length; j++) { if (j > i && a[j] === a[j - 1]) continue; cur.push(a[j]); go(j + 1, cur); cur.pop(); } }; go(0, []); return listing(out); },
    editorial: `Sort, then backtrack as for distinct subsets, but at each level skip an element equal to the one before it (j > start and nums[j] == nums[j - 1]). That way a value with several copies is extended only from its first copy at that level, which prevents duplicate subsets. O(n · 2^n) in the worst case.`,
  },
  {
    lc: "combination-sum-iii", title: "Combination Sum III", diff: "M", topics: ["Array", "Backtracking"],
    statement: `Find all combinations of k different numbers from 1 to 9 that add up to n. Each number is used at most once.

Write each combination in increasing order and list them in lexicographic order.`,
    input: "A line with k.\nA line with n.",
    reads: [["k", "int"], ["n", "int"]],
    output: "First line: the number of combinations. Then one combination per line.",
    constraints: "2 ≤ k ≤ 9\n1 ≤ n ≤ 60",
    examples: [
      { in: "3\n7", why: "Only 1 + 2 + 4." },
      { in: "3\n9", why: "1 2 6, 1 3 5 and 2 3 4." },
    ],
    tests: ["4\n1", "9\n45", "2\n18", "3\n15"],
    gen: (r) => `${r.int(2, 6)}\n${r.int(3, 35)}`,
    solve(inp) { const t = tokens(inp); const k = t.int(), n = t.int(); const out = []; const go = (s, left, cur) => { if (cur.length === k) { if (left === 0) out.push(join(cur)); return; } for (let d = s; d <= 9 && d <= left; d++) { cur.push(d); go(d + 1, left - d, cur); cur.pop(); } }; go(1, n, []); return listing(out); },
    editorial: `Backtrack over the digits 1…9 in increasing order: choose the next digit greater than the previous one, subtract it from the remaining sum, and stop when k digits are chosen (record it if the remaining sum is 0). Pruning when the digit exceeds the remaining sum keeps it tiny; at most C(9, k) combinations exist.`,
  },
  {
    lc: "letter-combinations-of-a-phone-number", title: "Letter Combinations of a Phone Number", diff: "M", topics: ["String", "Backtracking", "Hash Table"],
    statement: `On a phone keypad the digits stand for letters: 2 abc, 3 def, 4 ghi, 5 jkl, 6 mno, 7 pqrs, 8 tuv, 9 wxyz.

Given a string of digits from 2 to 9, print every letter string it could stand for, in lexicographic order.`,
    reads: [["digits", "word"]],
    output: "All combinations on one line, separated by spaces, in lexicographic order.",
    constraints: "1 ≤ |digits| ≤ 5\nEach digit is between 2 and 9.",
    examples: [
      { in: "23", why: "a, b or c followed by d, e or f." },
      { in: "2", why: "a b c." },
    ],
    tests: ["79", "99999", "234"],
    gen: (r) => r.str(r.int(2, 5), "23456789"),
    solve(inp) { const m = { 2: "abc", 3: "def", 4: "ghi", 5: "jkl", 6: "mno", 7: "pqrs", 8: "tuv", 9: "wxyz" }; let out = [""]; for (const d of inp.trim()) out = out.flatMap((p) => m[d].split("").map((c) => p + c)); return join(out); },
    editorial: `Backtrack position by position: for the current digit try each of its letters in alphabetical order, append it, and recurse to the next digit; when every digit has a letter, record the string. Because letters are tried in order, results come out sorted. There are up to 4^n strings.`,
  },
  {
    lc: "palindrome-partitioning", title: "Palindrome Partitioning", diff: "M", topics: ["String", "Backtracking", "Dynamic Programming"],
    statement: `Split s into pieces so that every piece is a palindrome. Print every possible split.

Order: compare splits by the length of their first piece (shorter first), then by the length of the second piece, and so on.`,
    reads: [["s", "word"]],
    output: "First line: the number of splits. Then one split per line, the pieces separated by spaces.",
    constraints: "1 ≤ |s| ≤ 12\ns has lower-case English letters.",
    examples: [
      { in: "aab", why: "a a b, and aa b." },
      { in: "a", why: "Just a." },
    ],
    tests: ["aaaa", "abc", "racecar"],
    gen: (r, i) => r.str(r.int(4, 12), i % 2 ? "ab" : "abc"),
    solve(inp) { const s = inp.trim(); const out = []; const pal = (x) => x === x.split("").reverse().join(""); const go = (i, cur) => { if (i === s.length) { out.push(join(cur)); return; } for (let j = i + 1; j <= s.length; j++) if (pal(s.slice(i, j))) { cur.push(s.slice(i, j)); go(j, cur); cur.pop(); } }; go(0, []); return listing(out); },
    editorial: `Backtrack over the start of the next piece: for each end j from start + 1 upwards, if s[start..j) is a palindrome, take it and recurse from j. Trying shorter pieces first gives the required order. Precomputing a table isPal[i][j] with DP avoids rechecking substrings. Exponential in the worst case (aaaa…), which is fine for n ≤ 12.`,
  },
  {
    lc: "word-search", title: "Word Search", diff: "M", topics: ["Array", "Backtracking", "Matrix"],
    statement: `A grid holds letters. Decide whether word can be spelled by a path of cells where each step goes to a horizontally or vertically adjacent cell. A cell can be used at most once in the word.`,
    reads: [["board", "grid"], ["word", "word"]],
    output: "true or false.",
    constraints: "1 ≤ r, c ≤ 6\n1 ≤ |word| ≤ 15\nLetters are English letters (upper or lower case).",
    examples: [
      { in: "3 4\nABCE\nSFCS\nADEE\nABCCED", why: "A-B-C-C-E-D follows neighbouring cells." },
      { in: "3 4\nABCE\nSFCS\nADEE\nABCB", why: "The second B would need the first B again." },
    ],
    tests: ["1 1\na\na", "1 1\na\nab", "2 2\naa\naa\naaaaa", "3 3\nCAA\nAAA\nBCD\nAAB"],
    gen: (r, i) => {
      const R = r.int(2, 6), C = r.int(2, 6); const g = Array.from({ length: R }, () => r.str(C, i % 2 ? "ab" : "abcd"));
      let word = ""; let a = r.int(0, R - 1), b = r.int(0, C - 1); const used = new Set(); const len = r.int(2, Math.min(12, R * C));
      for (let k = 0; k < len; k++) { word += g[a][b]; used.add(a * 10 + b); const nb = [[a + 1, b], [a - 1, b], [a, b + 1], [a, b - 1]].filter(([x, y]) => x >= 0 && y >= 0 && x < R && y < C && !used.has(x * 10 + y)); if (!nb.length) break; [a, b] = r.pick(nb); }
      if (r.bool(0.4)) word = word.slice(0, -1) + "z";
      return `${gridIn(g)}\n${word}`;
    },
    solve(inp) {
      const L = lines(inp); const [R, C] = L[0].split(" ").map(Number); const g = L.slice(1, 1 + R).map((x) => x.trim().split("")); const w = L[1 + R].trim();
      const dfs = (a, b, k) => { if (k === w.length) return true; if (a < 0 || b < 0 || a >= R || b >= C || g[a][b] !== w[k]) return false; const ch = g[a][b]; g[a][b] = "#"; const ok = dfs(a + 1, b, k + 1) || dfs(a - 1, b, k + 1) || dfs(a, b + 1, k + 1) || dfs(a, b - 1, k + 1); g[a][b] = ch; return ok; };
      for (let a = 0; a < R; a++) for (let b = 0; b < C; b++) if (dfs(a, b, 0)) return "true";
      return "false";
    },
    editorial: `Try every cell as the start and run a DFS that matches word[k] at the current cell. Mark the cell as used (for example overwrite it with '#') before exploring the four neighbours for word[k + 1], and restore it when backtracking. Return true as soon as all letters are matched. O(r · c · 3^|word|) in the worst case; small inputs make it fast.`,
  },
  {
    lc: "n-queens", title: "N-Queens", diff: "H", topics: ["Array", "Backtracking"],
    statement: `Place n queens on an n × n chessboard so that no two attack each other (no two share a row, a column or a diagonal). Print every solution.

Write a solution as n strings, one per row from top to bottom, where 'Q' marks the queen and '.' an empty square. List solutions in lexicographic order of the queens' columns, row by row (the solution whose first-row queen is furthest left first).`,
    reads: [["n", "int"]],
    output: "First line: the number of solutions. Then one solution per line: its n row strings separated by spaces.",
    constraints: "1 ≤ n ≤ 8",
    examples: [
      { in: "4", why: "There are exactly two solutions." },
      { in: "1", why: "One queen on a 1 × 1 board." },
    ],
    tests: ["2", "3", "8", "6"],
    gen: (r) => String(r.int(5, 8)),
    solve(inp) {
      const n = tokens(inp).int(); const out = []; const cols = [];
      const go = (row) => { if (row === n) { out.push(cols.map((c) => ".".repeat(c) + "Q" + ".".repeat(n - c - 1)).join(" ")); return; } for (let c = 0; c < n; c++) if (cols.every((cc, rr) => cc !== c && Math.abs(cc - c) !== row - rr)) { cols.push(c); go(row + 1); cols.pop(); } };
      go(0); return listing(out);
    },
    editorial: `Place one queen per row, top to bottom. For the current row try every column from left to right that is not attacked: keep three sets (or boolean arrays) for used columns, used "row - col" diagonals and used "row + col" diagonals, so each check is O(1). Recurse to the next row and undo the placement afterwards. Trying columns left to right gives the required order.`,
  },
  {
    lc: "sudoku-solver", title: "Sudoku Solver", diff: "H", topics: ["Array", "Backtracking", "Matrix"],
    statement: `Fill the empty cells of a 9 × 9 Sudoku so that every row, every column and every 3 × 3 box contains each digit 1 to 9 exactly once. Empty cells are shown as '.'.

Every puzzle here has exactly one solution.`,
    input: "9 lines of 9 characters each: digits and '.' for empty cells.",
    reads: null,
    output: "The solved grid: 9 lines of 9 digits.",
    constraints: "Each puzzle has exactly one solution.",
    examples: [
      { in: "53..7....\n6..195...\n.98....6.\n8...6...3\n4..8.3..1\n7...2...6\n.6....28.\n...419..5\n....8..79", why: "Fill each empty cell with the only digit that fits." },
      { in: "..9748...\n7........\n.2.1.9...\n..7...24.\n.64.1.59.\n.98...3..\n...8.3.2.\n........6\n...2759..", why: "A harder puzzle that needs backtracking." },
    ],
    gen: (r, i) => makeSudoku(r, 40 + i * 3),
    solve(inp) { const g = lines(inp).slice(0, 9).map((x) => x.trim()).join(""); const s = sudokuSolve(g, 2); if (s.count !== 1) throw new Error("sudoku not unique"); return Array.from({ length: 9 }, (_, i) => s.first.slice(i * 9, i * 9 + 9)).join("\n"); },
    editorial: `Backtracking: find an empty cell, try each digit that does not already appear in its row, column or box, and recurse; undo on failure. Keep three 9 × 9 boolean tables (row has digit, column has digit, box has digit) so each check is O(1). Choosing the empty cell with the fewest possible digits first prunes the search a lot.`,
  },
  {
    lc: "expression-add-operators", title: "Expression Add Operators", diff: "H", topics: ["Math", "String", "Backtracking"],
    statement: `num is a string of digits. Insert the operators +, - and * between some of its digits (or none) so that the resulting expression evaluates to target, with the usual precedence (* before + and -). Operands may not have leading zeros (05 is not allowed, but 0 is).

Print every such expression, in lexicographic (ASCII) order.`,
    reads: [["num", "word"], ["target", "long"]],
    output: "First line: the number of expressions. Then one expression per line, with no spaces.",
    constraints: "1 ≤ |num| ≤ 10\n-2147483648 ≤ target ≤ 2147483647",
    examples: [
      { in: "123\n6", why: "1*2*3 and 1+2+3." },
      { in: "232\n8", why: "2*3+2 and 2+3*2." },
    ],
    tests: ["3456237490\n9191", "105\n5", "00\n0", "2147483648\n-2147483648"],
    gen: (r, i) => `${r.str(r.int(3, 9), i % 2 ? "0123456789" : "123")}\n${r.int(-20, 40)}`,
    solve(inp) {
      const t = tokens(inp); const num = t.str(); const target = BigInt(t.str()); const out = [];
      const go = (i, expr, val, last) => {
        if (i === num.length) { if (val === target) out.push(expr); return; }
        for (let j = i + 1; j <= num.length; j++) {
          if (j > i + 1 && num[i] === "0") break;
          const s = num.slice(i, j), v = BigInt(s);
          if (i === 0) go(j, s, v, v);
          else { go(j, expr + "+" + s, val + v, v); go(j, expr + "-" + s, val - v, -v); go(j, expr + "*" + s, val - last + last * v, last * v); }
        }
      };
      go(0, "", 0n, 0n);
      out.sort((a, b) => (a < b ? -1 : a > b ? 1 : 0));
      return listing(out);
    },
    editorial: `Backtrack over where the next operand ends. Carry the value so far and the last operand added (with its sign). For + and - update value ± operand and set last = ±operand. For *, undo the last term and apply the multiplication: value - last + last · operand, and last becomes last · operand. Skip operands with a leading zero. Use 64-bit integers; values can pass 32 bits. Sort the results at the end.`,
  },
];
