"use strict";
const { tokens, arrIn, matIn, bool, rows } = require("../lib");

const readIntervals = (t) => { const n = t.int(); t.int(); return Array.from({ length: n }, () => t.ints(2)); };
const randIntervals = (r, n, maxV, maxLen) => Array.from({ length: n }, () => { const s = r.int(0, maxV); return [s, s + r.int(0, maxLen)]; });
const INTERVALS = (name) => `A line with n and 2, then n lines with two integers each: the start and end of each interval of ${name}.`;

/** Number of subarrays with at most k distinct values / at most k "weight". */
function atMostDistinct(a, k) { if (k < 0) return 0; const c = new Map(); let l = 0, res = 0; for (let r = 0; r < a.length; r++) { c.set(a[r], (c.get(a[r]) || 0) + 1); while (c.size > k) { const v = c.get(a[l]) - 1; if (v) c.set(a[l], v); else c.delete(a[l]); l++; } res += r - l + 1; } return res; }
function atMostSum(a, k) { if (k < 0) return 0; let l = 0, s = 0, res = 0; for (let r = 0; r < a.length; r++) { s += a[r]; while (s > k) s -= a[l++]; res += r - l + 1; } return res; }

module.exports = [
  {
    lc: "assign-cookies", title: "Assign Cookies", diff: "E", topics: ["Array", "Greedy", "Sorting"],
    statement: `Child i is happy with a cookie of size at least g[i] (their greed). You have cookies of sizes s[j]. Each child gets at most one cookie and each cookie goes to at most one child.

Find the largest number of children you can make happy.`,
    reads: [["g", "arr"], ["s", "arr"]],
    output: "The maximum number of happy children.",
    constraints: "1 ≤ len(g) ≤ 2000\n0 ≤ len(s) ≤ 2000\n1 ≤ g[i], s[j] ≤ 100000",
    examples: [
      { in: "3\n1 2 3\n2\n1 1", why: "Both cookies have size 1: only the child with greed 1 can be happy." },
      { in: "2\n1 2\n3\n1 2 3", why: "Cookie 1 for the first child, cookie 2 (or 3) for the second." },
    ],
    tests: ["1\n5\n0\n", "3\n10 9 8\n3\n7 7 7", "3\n1 1 1\n3\n1 1 1"],
    gen: (r, i) => `${arrIn(r.arr(i < 3 ? r.int(1, 6) : r.int(500, 2000), 1, 100000))}\n${arrIn(r.arr(i < 3 ? r.int(0, 6) : r.int(500, 2000), 1, 100000))}`,
    solve(inp) { const t = tokens(inp); const g = t.arr().sort((a, b) => a - b), s = t.arr().sort((a, b) => a - b); let i = 0; for (const c of s) if (i < g.length && c >= g[i]) i++; return String(i); },
    editorial: `Sort both arrays. Walk the cookies from smallest to largest, keeping a pointer to the least greedy child not yet served: if the cookie satisfies that child, give it and move to the next child; otherwise the cookie is too small for everyone left, so skip it. Serving the least greedy children with the smallest cookies that work is never worse. O(n log n).`,
  },
  {
    lc: "lemonade-change", title: "Lemonade Change", diff: "E", topics: ["Array", "Greedy"],
    statement: `A lemonade costs 5. Customers come in the given order and each pays with one bill of 5, 10 or 20. You start with no money and must give every customer the right change at once, using the bills you have received so far.

Decide whether you can give change to every customer.`,
    reads: [["bills", "arr"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 5000\nbills[i] is 5, 10 or 20.",
    examples: [
      { in: "5\n5 5 5 10 20", why: "Change for the 10 is a 5; change for the 20 is a 10 and a 5." },
      { in: "5\n5 5 10 10 20", why: "For the last customer you have only two 10s: no way to give 15." },
    ],
    tests: ["1\n10", "1\n5", "4\n5 5 5 20", "3\n5 10 20"],
    gen: (r, i) => arrIn(Array.from({ length: i < 3 ? r.int(1, 8) : r.int(1000, 5000) }, (_, k) => (k < 2 ? 5 : r.pick([5, 5, 5, 10, 10, 20])))),
    solve(inp) { let f = 0, t = 0; for (const b of tokens(inp).arr()) { if (b === 5) f++; else if (b === 10) { if (!f) return "false"; f--; t++; } else if (t && f) { t--; f--; } else if (f >= 3) f -= 3; else return "false"; } return "true"; },
    editorial: `Only count 5s and 10s (20s are never used as change). For a 10, give back a 5. For a 20, prefer giving a 10 and a 5 over three 5s, because 5s are more useful later. If neither works, answer false. O(n).`,
  },
  {
    lc: "jump-game", title: "Jump Game", diff: "M", topics: ["Array", "Greedy", "Dynamic Programming"],
    statement: `You start at index 0 of nums. From index i you may jump forward by any number of steps from 0 to nums[i].

Decide whether you can reach the last index.`,
    reads: [["nums", "arr"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 4000\n0 ≤ nums[i] ≤ 100000",
    examples: [
      { in: "5\n2 3 1 1 4", why: "Jump 1 step to index 1, then 3 steps to the end." },
      { in: "5\n3 2 1 0 4", why: "Every path gets stuck at index 3, where the jump length is 0." },
    ],
    tests: ["1\n0", "2\n0 1", "2\n1 0", "3\n2 0 0"],
    gen: (r, i) => arrIn(Array.from({ length: i < 3 ? r.int(1, 8) : r.int(1000, 4000) }, () => (r.bool(0.3) ? 0 : r.int(0, 3)))),
    solve(inp) { const a = tokens(inp).arr(); let reach = 0; for (let i = 0; i < a.length && i <= reach; i++) reach = Math.max(reach, i + a[i]); return bool(reach >= a.length - 1); },
    editorial: `Track the furthest index you can reach so far. Walk the indices from left to right; if the current index is beyond that reach you are stuck; otherwise update reach = max(reach, i + nums[i]). The answer is true when reach gets to the last index. O(n), O(1) memory.`,
  },
  {
    lc: "non-overlapping-intervals", title: "Non-overlapping Intervals", diff: "M", topics: ["Array", "Greedy", "Sorting"],
    statement: `Given a list of intervals [start, end), remove as few intervals as possible so that the rest do not overlap. Intervals that only touch, such as [1, 2] and [2, 3], do not overlap.

Print the minimum number of intervals to remove.`,
    input: INTERVALS("the list"),
    reads: [["intervals", "matrix"]],
    output: "The minimum number of removals.",
    constraints: "1 ≤ n ≤ 2000\n-50000 ≤ start < end ≤ 50000",
    examples: [
      { in: "4 2\n1 2\n2 3\n3 4\n1 3", why: "Remove [1, 3]; the rest only touch." },
      { in: "3 2\n1 2\n1 2\n1 2", why: "Keep one copy, remove two." },
    ],
    tests: ["1 2\n0 1", "2 2\n1 2\n2 3", "3 2\n1 100\n11 22\n1 11"],
    gen: (r, i) => matIn(randIntervals(r, i < 3 ? r.int(1, 6) : r.int(500, 2000), 50000, 3000).map(([s, e]) => [s - 50000, Math.max(e, s + 1) - 50000])),
    solve(inp) { const iv = readIntervals(tokens(inp)).sort((a, b) => a[1] - b[1]); let end = -Infinity, kept = 0; for (const [s, e] of iv) if (s >= end) { kept++; end = e; } return String(iv.length - kept); },
    editorial: `Keep as many intervals as possible: the classic activity selection. Sort by end. Walk through them and keep an interval when its start is at least the end of the last kept interval. Choosing the interval that ends first always leaves the most room. Answer = n - kept. O(n log n).`,
  },
  {
    lc: "insert-interval", title: "Insert Interval", diff: "M", topics: ["Array"],
    statement: `intervals is a list of non-overlapping intervals sorted by start. Insert newInterval, merging it with every interval it overlaps (here intervals that touch, like [1, 3] and [3, 5], also merge).

Print the resulting list, still sorted and non-overlapping.`,
    input: `${INTERVALS("the sorted list")} Then a line with 2, and a line with the start and end of newInterval.`,
    reads: [["intervals", "matrix"], ["newInterval", "arr"]],
    output: "One interval per line: start and end separated by a space.",
    constraints: "0 ≤ n ≤ 1400\n0 ≤ start ≤ end ≤ 100000\nintervals is sorted and has no overlaps.",
    examples: [
      { in: "2 2\n1 3\n6 9\n2\n2 5", why: "[2, 5] overlaps [1, 3]: together [1, 5]." },
      { in: "5 2\n1 2\n3 5\n6 7\n8 10\n12 16\n2\n4 8", why: "[4, 8] merges [3, 5], [6, 7] and [8, 10] into [3, 10]." },
    ],
    tests: ["0 2\n2\n5 7", "1 2\n1 5\n2\n2 3", "1 2\n1 5\n2\n6 8", "2 2\n3 4\n9 9\n2\n0 1"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(0, 5) : r.int(300, 1400); const pts = [...new Set(r.arr(2 * n, 0, 100000))].sort((a, b) => a - b); if (pts.length % 2) pts.pop();
      const iv = []; for (let k = 0; k < pts.length; k += 2) iv.push([pts[k], pts[k + 1]]); const s = r.int(0, 100000);
      return `${iv.length} 2\n${iv.map((x) => x.join(" ")).join("\n")}${iv.length ? "\n" : ""}2\n${s} ${Math.min(100000, s + r.int(0, i % 2 ? 50 : 20000))}`;
    },
    solve(inp) {
      const t = tokens(inp); const iv = readIntervals(t); t.int(); let [s, e] = t.ints(2); const out = []; let placed = false;
      for (const [a, b] of iv) { if (b < s) out.push([a, b]); else if (a > e) { if (!placed) { out.push([s, e]); placed = true; } out.push([a, b]); } else { s = Math.min(s, a); e = Math.max(e, b); } }
      if (!placed) out.push([s, e]); return rows(out);
    },
    editorial: `One pass in three phases: copy intervals that end before newInterval starts; then merge every interval that overlaps newInterval by widening it (start = min, end = max); add the merged interval; finally copy the intervals that start after it ends. O(n).`,
  },
  {
    lc: "merge-intervals", title: "Merge Intervals", diff: "M", topics: ["Array", "Sorting"],
    statement: `Merge all overlapping intervals and print the result sorted by start. Intervals that touch, such as [1, 4] and [4, 5], merge into [1, 5].`,
    input: INTERVALS("the list"),
    reads: [["intervals", "matrix"]],
    output: "The merged intervals, one per line, sorted by start.",
    constraints: "1 ≤ n ≤ 1500\n0 ≤ start ≤ end ≤ 100000",
    examples: [
      { in: "4 2\n1 3\n2 6\n8 10\n15 18", why: "[1, 3] and [2, 6] overlap: [1, 6]." },
      { in: "2 2\n1 4\n4 5", why: "Touching intervals merge." },
    ],
    tests: ["1 2\n5 5", "3 2\n1 10\n2 3\n4 5", "2 2\n4 7\n1 4"],
    gen: (r, i) => matIn(randIntervals(r, i < 3 ? r.int(1, 6) : r.int(500, 1500), 95000, i % 2 ? 50 : 5000)),
    solve(inp) { const iv = readIntervals(tokens(inp)).sort((a, b) => a[0] - b[0]); const out = []; for (const [s, e] of iv) { if (out.length && s <= out[out.length - 1][1]) out[out.length - 1][1] = Math.max(out[out.length - 1][1], e); else out.push([s, e]); } return rows(out); },
    editorial: `Sort by start. Walk the intervals keeping the last merged one: if the next interval starts at or before its end, extend the end to the larger of the two ends; otherwise start a new merged interval. O(n log n).`,
  },
  {
    lc: "divide-intervals-into-minimum-number-of-groups", title: "Divide Intervals Into Minimum Number of Groups", diff: "M", topics: ["Array", "Greedy", "Heap (Priority Queue)", "Sorting"],
    statement: `Each interval [left, right] is inclusive. Split all intervals into groups so that no two intervals in the same group intersect. Intervals that share even a single point, such as [1, 5] and [5, 8], intersect.

Print the minimum number of groups.`,
    input: INTERVALS("the list"),
    reads: [["intervals", "matrix"]],
    output: "The minimum number of groups.",
    constraints: "1 ≤ n ≤ 1200\n1 ≤ left ≤ right ≤ 1000000",
    examples: [
      { in: "5 2\n5 10\n6 8\n1 5\n2 3\n1 10", why: "Point 5 is covered by [5, 10], [1, 5] and [1, 10]: at least three groups, and three are enough." },
      { in: "3 2\n1 3\n5 6\n8 10", why: "No two intersect." },
    ],
    tests: ["1 2\n1 1", "2 2\n1 5\n5 8", "3 2\n1 1000000\n1 1000000\n1 1000000"],
    gen: (r, i) => matIn(randIntervals(r, i < 3 ? r.int(1, 6) : r.int(500, 1200), 990000, i % 2 ? 100 : 50000).map(([a, b]) => [a + 1, b + 1])),
    solve(inp) { const iv = readIntervals(tokens(inp)); const ev = []; for (const [a, b] of iv) { ev.push([a, 1], [b + 1, -1]); } ev.sort((x, y) => x[0] - y[0] || x[1] - y[1]); let cur = 0, best = 0; for (const [, d] of ev) { cur += d; best = Math.max(best, cur); } return String(best); },
    editorial: `The answer is the largest number of intervals covering one point: those intervals all need different groups, and a greedy assignment (sort by left, reuse the group whose last interval ended earliest, with a min-heap of group end times) never needs more. To count, make events +1 at left and -1 at right + 1, sort them (process -1 before +1 at the same coordinate) and track the running sum. O(n log n).`,
  },
  {
    lc: "valid-parenthesis-string", title: "Valid Parenthesis String", diff: "M", topics: ["String", "Greedy", "Dynamic Programming"],
    statement: `s contains the characters '(', ')' and '*'. Each '*' can stand for '(', for ')' or for nothing.

Decide whether you can choose the meaning of every '*' so that s becomes a balanced parentheses string.`,
    reads: [["s", "word"]],
    output: "true or false.",
    constraints: "1 ≤ |s| ≤ 10000",
    examples: [
      { in: "(*)", why: "Read * as nothing: ()." },
      { in: "(*))", why: "Read * as (: (()) ." },
    ],
    tests: ["*", ")", "(((**", "**))(", "((*)"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 10) : r.int(2000, 10000), "((**))"),
    solve(inp) { let lo = 0, hi = 0; for (const c of inp.trim()) { if (c === "(") { lo++; hi++; } else if (c === ")") { lo--; hi--; } else { lo--; hi++; } if (hi < 0) return "false"; if (lo < 0) lo = 0; } return bool(lo === 0); },
    brute(inp) {
      const s = inp.trim(); if (s.length > 14) return this.solve(inp);
      const go = (i, open) => { if (open < 0) return false; if (i === s.length) return open === 0; if (s[i] === "(") return go(i + 1, open + 1); if (s[i] === ")") return go(i + 1, open - 1); return go(i + 1, open + 1) || go(i + 1, open - 1) || go(i + 1, open); };
      return bool(go(0, 0));
    },
    editorial: `Track the range [lo, hi] of possible numbers of open parentheses. '(' adds 1 to both, ')' subtracts 1 from both, '*' does lo - 1 and hi + 1. If hi becomes negative there are too many ')' whatever the stars mean: false. Never let lo go below 0 (a negative count is not allowed, so those choices are dropped). At the end the string is valid if lo == 0. O(n), O(1) memory.`,
  },
  {
    lc: "candy", title: "Candy", diff: "H", topics: ["Array", "Greedy"],
    statement: `Children stand in a line; child i has rating ratings[i]. Give candies so that every child gets at least one, and a child with a higher rating than a neighbour gets more candies than that neighbour.

Print the smallest total number of candies.`,
    reads: [["ratings", "arr"]],
    output: "The minimum total.",
    constraints: "1 ≤ n ≤ 4000\n0 ≤ ratings[i] ≤ 20000",
    examples: [
      { in: "3\n1 0 2", why: "2, 1, 2 candies: total 5." },
      { in: "3\n1 2 2", why: "1, 2, 1: neighbours with equal ratings may get different or equal amounts, so the last child needs only 1." },
    ],
    tests: ["1\n5", "5\n1 2 3 4 5", "5\n5 4 3 2 1", "4\n2 2 2 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 4000), 0, i % 2 ? 5 : 20000)),
    solve(inp) { const a = tokens(inp).arr(); const c = Array(a.length).fill(1); for (let i = 1; i < a.length; i++) if (a[i] > a[i - 1]) c[i] = c[i - 1] + 1; for (let i = a.length - 2; i >= 0; i--) if (a[i] > a[i + 1]) c[i] = Math.max(c[i], c[i + 1] + 1); return String(c.reduce((s, x) => s + x, 0)); },
    editorial: `Two passes. Left to right: start everyone at 1 and give child i one more than child i - 1 when its rating is higher. Right to left: when child i is rated higher than child i + 1, make sure it has at least c[i + 1] + 1 (take the maximum with the first pass). Each pass enforces one side of the rule without breaking the other. O(n).`,
  },
  {
    lc: "jump-game-ii", title: "Jump Game II", diff: "M", topics: ["Array", "Greedy", "Dynamic Programming"],
    statement: `You start at index 0 of nums. From index i you can jump forward by 1 up to nums[i] steps. The last index is always reachable.

Find the minimum number of jumps to reach the last index.`,
    reads: [["nums", "arr"]],
    output: "The minimum number of jumps.",
    constraints: "1 ≤ n ≤ 4000\n0 ≤ nums[i] ≤ 1000\nThe last index can be reached.",
    examples: [
      { in: "5\n2 3 1 1 4", why: "Jump to index 1, then to the end: 2 jumps." },
      { in: "5\n2 3 0 1 4", why: "Also 2 jumps." },
    ],
    tests: ["1\n0", "2\n1 0", "3\n1 1 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 9) : r.int(1000, 4000); const a = Array.from({ length: n }, () => r.int(1, i % 2 ? 3 : 20)); a[n - 1] = r.int(0, 3); return arrIn(a); },
    solve(inp) { const a = tokens(inp).arr(); let jumps = 0, end = 0, far = 0; for (let i = 0; i < a.length - 1; i++) { far = Math.max(far, i + a[i]); if (i === end) { jumps++; end = far; } } return String(jumps); },
    editorial: `Think in BFS levels. The indices reachable with j jumps form a range; [0, 0] for j = 0. While walking the current range, compute the furthest index reachable from it; when you reach the end of the range, take a jump and the next range ends at that furthest index. Stop before the last index. O(n), O(1) memory.`,
  },
  {
    lc: "maximum-points-you-can-obtain-from-cards", title: "Maximum Points You Can Obtain from Cards", diff: "M", topics: ["Array", "Sliding Window", "Prefix Sum"],
    statement: `Cards lie in a row with points cardPoints[i]. You take exactly k cards, one at a time, each time from either the left end or the right end of the row.

Find the largest total of points you can collect.`,
    reads: [["cardPoints", "arr"], ["k", "int"]],
    output: "The maximum total.",
    constraints: "1 ≤ k ≤ n ≤ 3000\n1 ≤ cardPoints[i] ≤ 10000",
    examples: [
      { in: "7\n1 2 3 4 5 6 1\n3", why: "Take the three cards on the right: 1 + 6 + 5 = 12." },
      { in: "3\n2 2 2\n2", why: "Any two cards give 4." },
    ],
    tests: ["1\n5\n1", "7\n9 7 7 9 7 7 9\n7", "8\n1 1000 1 1 1 1 1000 1\n2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 9) : r.int(1000, 3000); return `${arrIn(r.arr(n, 1, 10000))}\n${r.int(1, n)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); let s = 0; for (let i = 0; i < k; i++) s += a[i]; let best = s; for (let i = 1; i <= k; i++) { s += a[a.length - i] - a[k - i]; best = Math.max(best, s); } return String(best); },
    editorial: `Whatever you do, you take some i cards from the left and k - i from the right. Start with all k from the left, then trade one at a time: remove the rightmost of the left block and add the next card from the right end. Track the best sum over the k + 1 options. Equivalently, minimise the sum of the n - k cards that stay (a window). O(k).`,
  },
  {
    lc: "longest-substring-without-repeating-characters", title: "Longest Substring Without Repeating Characters", diff: "M", topics: ["String", "Sliding Window", "Hash Table"],
    statement: `Find the length of the longest contiguous substring of s in which no character appears twice.`,
    reads: [["s", "word"]],
    output: "The length of the longest substring with all different characters.",
    constraints: "1 ≤ |s| ≤ 20000\ns has English letters, digits and symbols, without spaces.",
    examples: [
      { in: "abcabcbb", why: "abc has length 3." },
      { in: "pwwkew", why: "wke has length 3; pwke is not contiguous." },
    ],
    tests: ["b", "bbbbb", "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789", "abba", "dvdf"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 12) : r.int(3000, 20000), i % 2 ? "abcdef" : "abcdefghijklmnopqrstuvwxyz0123456789!@#"),
    solve(inp) { const s = inp.trim(); const last = new Map(); let l = 0, best = 0; for (let r = 0; r < s.length; r++) { if (last.has(s[r]) && last.get(s[r]) >= l) l = last.get(s[r]) + 1; last.set(s[r], r); best = Math.max(best, r - l + 1); } return String(best); },
    editorial: `Sliding window [l, r] with all characters different. Remember the last index of every character. When s[r] was last seen inside the window, jump l to just after that position. The answer is the widest window. Each character moves r once and l never moves back: O(n).`,
  },
  {
    lc: "max-consecutive-ones-iii", title: "Max Consecutive Ones III", diff: "M", topics: ["Array", "Sliding Window", "Binary Search"],
    statement: `nums is a binary array. You may flip at most k of its 0s into 1s.

Find the length of the longest run of consecutive 1s you can get.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The maximum length.",
    constraints: "1 ≤ n ≤ 8000\nnums[i] is 0 or 1\n0 ≤ k ≤ n",
    examples: [
      { in: "11\n1 1 1 0 0 0 1 1 1 1 0\n2", why: "Flip the zeros at positions 5 and 10: 1 1 1 1 1 1 from index 5 to 10." },
      { in: "5\n0 0 0 1 1\n0", why: "No flips: the best run is 1 1." },
    ],
    tests: ["1\n0\n0", "1\n0\n1", "4\n1 1 1 1\n0"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 8000); return `${arrIn(Array.from({ length: n }, () => (r.bool(0.6) ? 1 : 0)))}\n${r.int(0, i % 2 ? 3 : n)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); let l = 0, z = 0, best = 0; for (let r = 0; r < a.length; r++) { if (!a[r]) z++; while (z > k) if (!a[l++]) z--; best = Math.max(best, r - l + 1); } return String(best); },
    editorial: `Find the longest window that contains at most k zeros. Extend r; count zeros; while the count exceeds k, move l right (decrementing the count when a zero leaves). The widest valid window is the answer. O(n).`,
  },
  {
    lc: "fruit-into-baskets", title: "Fruit Into Baskets", diff: "M", topics: ["Array", "Sliding Window", "Hash Table"],
    statement: `Trees stand in a row; fruits[i] is the type of fruit on tree i. You have two baskets, each holding any amount of a single type. Start at any tree and move right, picking one fruit from every tree, and stop when a fruit fits in neither basket.

Find the largest number of fruits you can pick. In other words: the longest contiguous block with at most two different types.`,
    reads: [["fruits", "arr"]],
    output: "The maximum number of fruits.",
    constraints: "1 ≤ n ≤ 8000\n0 ≤ fruits[i] < n",
    examples: [
      { in: "4\n1 2 3 2 2", why: "Start at tree 1: 2 3 2 2." },
      { in: "11\n3 3 3 1 2 1 1 2 3 3 4", why: "1 2 1 1 2 has two types and five fruits." },
    ],
    tests: ["1\n0", "3\n0 1 2", "6\n1 1 1 1 1 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 8000); return arrIn(r.arr(n, 0, Math.min(n - 1, i % 2 ? 3 : 6))); },
    solve(inp) { const a = tokens(inp).arr(); const c = new Map(); let l = 0, best = 0; for (let r = 0; r < a.length; r++) { c.set(a[r], (c.get(a[r]) || 0) + 1); while (c.size > 2) { const v = c.get(a[l]) - 1; if (v) c.set(a[l], v); else c.delete(a[l]); l++; } best = Math.max(best, r - l + 1); } return String(best); },
    editorial: `Sliding window with a count per fruit type. Add fruits[r]; while the window holds more than two types, remove fruits[l] (deleting the type when its count hits 0) and move l. Track the largest window. O(n).`,
  },
  {
    lc: "longest-repeating-character-replacement", title: "Longest Repeating Character Replacement", diff: "M", topics: ["String", "Sliding Window", "Hash Table"],
    statement: `s has upper-case English letters. You may change at most k characters of s into any other upper-case letter.

Find the length of the longest substring that consists of one repeated letter after the changes.`,
    reads: [["s", "word"], ["k", "int"]],
    output: "The maximum length.",
    constraints: "1 ≤ |s| ≤ 20000\n0 ≤ k ≤ |s|",
    examples: [
      { in: "ABAB\n2", why: "Change both A to B: BBBB." },
      { in: "AABABBA\n1", why: "Change the middle A: AABBBBA has BBBB." },
    ],
    tests: ["A\n0", "ABCDE\n1", "AAAA\n2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(3000, 20000); return `${r.str(n, i % 2 ? "AB" : "ABCDE")}\n${r.int(0, i % 2 ? 5 : n)}`; },
    solve(inp) { const t = tokens(inp); const s = t.str(); const k = t.int(); const c = new Array(26).fill(0); let l = 0, mx = 0, best = 0; for (let r = 0; r < s.length; r++) { mx = Math.max(mx, ++c[s.charCodeAt(r) - 65]); while (r - l + 1 - mx > k) c[s.charCodeAt(l++) - 65]--; best = Math.max(best, r - l + 1); } return String(best); },
    editorial: `A window can be made uniform if its length minus the count of its most frequent letter is at most k. Slide the window, keeping letter counts and the highest count seen. When the window becomes invalid, move l one step. The highest count never needs to decrease: a smaller value could not produce a longer answer. O(26 + n).`,
  },
  {
    lc: "minimum-window-substring", title: "Minimum Window Substring", diff: "H", topics: ["String", "Sliding Window", "Hash Table"],
    statement: `Find the shortest contiguous substring of s that contains every character of t, counting repeats (if t has two 'a's, the window needs at least two 'a's).

If several shortest windows exist, print the leftmost one. If there is none, print -1.`,
    reads: [["s", "word"], ["t", "word"]],
    output: "The shortest window, or -1.",
    constraints: "1 ≤ |s|, |t| ≤ 20000\ns and t have English letters (case matters).",
    examples: [
      { in: "ADOBECODEBANC\nABC", why: "BANC contains A, B and C and is the shortest such window." },
      { in: "a\naa", why: "s has only one a." },
    ],
    tests: ["a\na", "ab\nb", "aa\naa", "abc\nd", "bba\nab"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 12) : r.int(3000, 20000); return `${r.str(n, "abcdeABC")}\n${r.str(r.int(1, i < 3 ? 3 : 12), "abcdeAB")}`; },
    solve(inp) {
      const t0 = tokens(inp); const s = t0.str(), t = t0.str(); const need = new Map(); for (const c of t) need.set(c, (need.get(c) || 0) + 1);
      let missing = t.length, l = 0, bs = -1, bl = Infinity;
      for (let r = 0; r < s.length; r++) {
        if ((need.get(s[r]) ?? -Infinity) > 0) missing--; need.set(s[r], (need.get(s[r]) || 0) - 1);
        while (missing === 0) { if (r - l + 1 < bl) { bl = r - l + 1; bs = l; } need.set(s[l], need.get(s[l]) + 1); if (need.get(s[l]) > 0) missing++; l++; }
      }
      return bs < 0 ? "-1" : s.slice(bs, bs + bl);
    },
    brute(inp) {
      const t0 = tokens(inp); const s = t0.str(), t = t0.str(); if (s.length > 80) return this.solve(inp);
      const ok = (w) => { const c = new Map(); for (const ch of w) c.set(ch, (c.get(ch) || 0) + 1); for (const ch of t) { if (!c.get(ch)) return false; c.set(ch, c.get(ch) - 1); } return true; };
      for (let len = 1; len <= s.length; len++) for (let i = 0; i + len <= s.length; i++) if (ok(s.slice(i, i + len))) return s.slice(i, i + len);
      return "-1";
    },
    editorial: `Count how many of each character t needs and how many are still missing in total. Extend the window to the right, lowering the need for s[r] (and the missing count when that need was positive). Whenever nothing is missing, record the window if it is shorter (strictly shorter, so the leftmost wins ties), then shrink from the left, putting s[l] back into the need, until something is missing again. O(|s| + |t|).`,
  },
  {
    lc: "number-of-substrings-containing-all-three-characters", title: "Number of Substrings Containing All Three Characters", diff: "M", topics: ["String", "Sliding Window", "Hash Table"],
    statement: `s consists only of the characters a, b and c. Count the substrings (contiguous, non-empty) that contain at least one a, at least one b and at least one c.`,
    reads: [["s", "word"]],
    output: "The number of such substrings.",
    constraints: "3 ≤ |s| ≤ 20000",
    examples: [
      { in: "abcabc", why: "abc, abca, abcab, abcabc, bca, bcab, bcabc, cab, cabc and abc (the last three letters): 10." },
      { in: "aaacb", why: "aaacb, aacb and acb." },
    ],
    tests: ["abc", "aaa", "cba", "aabbcc"],
    gen: (r, i) => r.str(i < 3 ? r.int(3, 12) : r.int(3000, 20000), i % 2 ? "aaabc" : "abc"),
    solve(inp) { const s = inp.trim(); const last = { a: -1, b: -1, c: -1 }; let res = 0; for (let i = 0; i < s.length; i++) { last[s[i]] = i; res += Math.min(last.a, last.b, last.c) + 1; } return String(res); },
    editorial: `For each end position i, keep the last index where a, b and c appeared. A substring ending at i contains all three exactly when it starts at or before m = min(last a, last b, last c), which gives m + 1 valid starts (0 when one letter has not appeared yet). Add that for every i. O(n).`,
  },
  {
    lc: "binary-subarrays-with-sum", title: "Binary Subarrays With Sum", diff: "M", topics: ["Array", "Sliding Window", "Prefix Sum", "Hash Table"],
    statement: `nums is a binary array (0s and 1s). Count the non-empty subarrays whose elements add up to exactly goal.`,
    reads: [["nums", "arr"], ["goal", "int"]],
    output: "The number of subarrays.",
    constraints: "1 ≤ n ≤ 8000\nnums[i] is 0 or 1\n0 ≤ goal ≤ n",
    examples: [
      { in: "5\n1 0 1 0 1\n2", why: "1 0 1 (twice, at two places), 1 0 1 0 and 0 1 0 1: four subarrays." },
      { in: "5\n0 0 0 0 0\n0", why: "Every one of the 15 subarrays adds up to 0." },
    ],
    tests: ["1\n1\n1", "1\n0\n1", "3\n1 1 1\n3"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 8000); return `${arrIn(Array.from({ length: n }, () => (r.bool(0.4) ? 1 : 0)))}\n${r.int(0, i % 2 ? 4 : Math.floor(n / 3))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const g = t.int(); return String(atMostSum(a, g) - atMostSum(a, g - 1)); },
    brute(inp) { const t = tokens(inp); const a = t.arr(); const g = t.int(); if (a.length > 300) return this.solve(inp); let c = 0; for (let i = 0; i < a.length; i++) { let s = 0; for (let j = i; j < a.length; j++) { s += a[j]; if (s === g) c++; } } return String(c); },
    editorial: `"Exactly goal" = "at most goal" minus "at most goal - 1". Counting subarrays with sum at most x is a plain sliding window: for every right end, shrink the left end while the sum is above x, then add the window length (that many subarrays end here). Both counts are O(n). A prefix-sum hash map works too.`,
  },
  {
    lc: "count-number-of-nice-subarrays", title: "Count Number of Nice Subarrays", diff: "M", topics: ["Array", "Sliding Window", "Hash Table", "Math"],
    statement: `A subarray is nice if it contains exactly k odd numbers. Count the nice subarrays of nums.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The number of nice subarrays.",
    constraints: "1 ≤ n ≤ 5000\n1 ≤ nums[i] ≤ 100\n1 ≤ k ≤ n",
    examples: [
      { in: "5\n1 1 2 1 1\n3", why: "1 1 2 1 and 1 2 1 1." },
      { in: "3\n2 4 6\n1", why: "There are no odd numbers." },
    ],
    tests: ["1\n1\n1", "10\n2 2 2 1 2 2 1 2 2 2\n2", "4\n1 3 5 7\n4"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 5000); return `${arrIn(r.arr(n, 1, 100))}\n${r.int(1, i % 2 ? 5 : Math.max(1, Math.floor(n / 4)))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr().map((x) => x % 2); const k = t.int(); return String(atMostSum(a, k) - atMostSum(a, k - 1)); },
    editorial: `Replace every number by 1 if it is odd and 0 if it is even. Now count subarrays with sum exactly k, which is at-most(k) minus at-most(k - 1), each counted with a sliding window. O(n).`,
  },
  {
    lc: "subarrays-with-k-different-integers", title: "Subarrays with K Different Integers", diff: "H", topics: ["Array", "Sliding Window", "Hash Table"],
    statement: `Count the subarrays of nums that contain exactly k different values.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The number of such subarrays.",
    constraints: "1 ≤ n ≤ 8000\n1 ≤ nums[i] ≤ n\n1 ≤ k ≤ n",
    examples: [
      { in: "5\n1 2 1 2 3\n2", why: "1 2, 2 1, 1 2, 2 3, 1 2 1, 2 1 2 and 1 2 1 2: seven." },
      { in: "5\n1 2 1 3 4\n3", why: "1 2 1 3, 2 1 3 and 1 3 4." },
    ],
    tests: ["1\n1\n1", "3\n1 1 1\n2", "4\n1 2 3 4\n4"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 8000); return `${arrIn(r.arr(n, 1, Math.min(n, i % 2 ? 4 : 30)))}\n${r.int(1, i % 2 ? 4 : 12)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); return String(atMostDistinct(a, k) - atMostDistinct(a, k - 1)); },
    brute(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); if (a.length > 300) return this.solve(inp); let c = 0; for (let i = 0; i < a.length; i++) { const s = new Set(); for (let j = i; j < a.length; j++) { s.add(a[j]); if (s.size === k) c++; } } return String(c); },
    editorial: `Exactly k = at most k minus at most k - 1. To count subarrays with at most x distinct values, slide a window with a count per value: add nums[r], and while the window has more than x distinct values remove nums[l]; then every start from l to r is valid, adding r - l + 1. O(n).`,
  },
];
