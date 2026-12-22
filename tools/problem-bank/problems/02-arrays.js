"use strict";
const { tokens, arrIn, matIn, bool, rows, join } = require("../lib");

/** "count" on the first line, the items on the second: a list that may be empty. */
const listOut = (a) => `${a.length}\n${a.join(" ")}`;
const tripletsOut = (ts) => [String(ts.length), ...ts.map((t) => t.join(" "))].join("\n");

module.exports = [
  {
    lc: "max-consecutive-ones", title: "Max Consecutive Ones", diff: "E", topics: ["Array"],
    statement: `Given a binary array nums (every element is 0 or 1), find the length of the longest block of 1s that stand next to each other.`,
    reads: [["nums", "arr"]],
    output: "The length of the longest run of consecutive 1s.",
    constraints: "1 ≤ n ≤ 10000\nnums[i] is 0 or 1.",
    examples: [
      { in: "7\n1 1 0 1 1 1 0", why: "The run at positions 3 to 5 has three 1s." },
      { in: "3\n0 0 0", why: "There is no 1 at all." },
    ],
    tests: ["1\n1", "1\n0", "5\n1 1 1 1 1", "6\n1 0 1 0 1 0"],
    gen: (r, i) => arrIn(Array.from({ length: i < 3 ? r.int(2, 10) : r.int(3000, 10000) }, () => (r.bool(0.75) ? 1 : 0))),
    solve(inp) { let best = 0, cur = 0; for (const x of tokens(inp).arr()) { cur = x ? cur + 1 : 0; best = Math.max(best, cur); } return String(best); },
    editorial: `Walk the array once with a counter: add one on a 1, reset to zero on a 0, and remember the largest value the counter reached. O(n) time, O(1) memory.`,
  },
  {
    lc: "rotate-array", title: "Rotate Array", diff: "M", topics: ["Array", "Two Pointers"],
    statement: `Rotate the array nums to the right by k steps: in one step the last element moves to the front.

k can be much larger than the length of the array. Try to do it in place with O(1) extra memory.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The rotated array, elements separated by spaces.",
    constraints: "1 ≤ n ≤ 2000\n-1000000000 ≤ nums[i] ≤ 1000000000\n0 ≤ k ≤ 1000000000",
    examples: [
      { in: "6\n1 2 3 4 5 6\n2", why: "One step: 6 1 2 3 4 5. Two steps: 5 6 1 2 3 4." },
      { in: "3\n-1 7 9\n4", why: "Four steps on three elements is the same as one step." },
    ],
    tests: ["1\n5\n1000000000", "4\n1 2 3 4\n0", "4\n1 2 3 4\n4", "5\n1 2 3 4 5\n999999999"],
    gen: (r, i) => `${arrIn(r.arr(i < 3 ? r.int(2, 8) : r.int(500, 2000), -1000000000, 1000000000))}\n${r.int(0, i % 2 ? 50 : 1000000000)}`,
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int() % a.length; return join(a.slice(a.length - k).concat(a.slice(0, a.length - k))); },
    editorial: `First reduce k = k mod n. Then reverse the whole array, reverse the first k elements, and reverse the remaining n - k. Example with k = 2: 1 2 3 4 5 6 → 6 5 4 3 2 1 → 5 6 | 4 3 2 1 → 5 6 1 2 3 4. Three reversals, O(n) time, O(1) memory.`,
  },
  {
    lc: "move-zeroes", title: "Move Zeroes", diff: "E", topics: ["Array", "Two Pointers"],
    statement: `Move every 0 in nums to the end of the array while keeping the other elements in their original order.

Do it in place, without copying the array.`,
    reads: [["nums", "arr"]],
    output: "The array after the move.",
    constraints: "1 ≤ n ≤ 3000\n-1000000 ≤ nums[i] ≤ 1000000",
    examples: [
      { in: "5\n0 1 0 3 12", why: "1, 3, 12 keep their order; both zeros go to the end." },
      { in: "1\n0", why: "A single zero stays where it is." },
    ],
    tests: ["3\n0 0 0", "3\n1 2 3", "4\n4 0 0 -4"],
    gen: (r, i) => arrIn(Array.from({ length: i < 3 ? r.int(2, 10) : r.int(1000, 3000) }, () => (r.bool(0.35) ? 0 : r.int(-1000000, 1000000)))),
    solve(inp) { const a = tokens(inp).arr(); const nz = a.filter((x) => x !== 0); return join(nz.concat(Array(a.length - nz.length).fill(0))); },
    editorial: `Keep a write position w = 0. Walk the array; for each non-zero element, copy it to position w (or swap it with position w) and increase w. Afterwards fill positions w to n - 1 with 0. Order is kept because non-zero elements are written in the order they are read. O(n), O(1) extra memory.`,
  },
  {
    lc: "remove-duplicates-from-sorted-array", title: "Remove Duplicates from Sorted Array", diff: "E", topics: ["Array", "Two Pointers"],
    statement: `nums is sorted in non-decreasing order. Remove the repeated values in place so that each value appears once, keeping the order. Let k be the number of distinct values.

Print k, and then the first k elements of the array after the removal.`,
    reads: [["nums", "arr"]],
    output: "First line: k. Second line: the k distinct values in order.",
    constraints: "1 ≤ n ≤ 3000\n-100 ≤ nums[i] ≤ 100\nnums is sorted in non-decreasing order.",
    examples: [
      { in: "3\n1 1 2", why: "Two distinct values: 1 and 2." },
      { in: "10\n0 0 1 1 1 2 2 3 3 4", why: "Five distinct values." },
    ],
    tests: ["1\n7", "4\n5 5 5 5", "4\n-3 -1 0 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(2, 10) : r.int(1000, 3000), -100, 100).sort((x, y) => x - y)),
    solve(inp) { const u = [...new Set(tokens(inp).arr())]; return listOut(u); },
    editorial: `Because equal values sit next to each other, keep a write index w = 1 and compare each element with the last one written: if nums[i] != nums[w - 1], copy it to nums[w] and increase w. At the end w is k. O(n) time, O(1) memory.`,
  },
  {
    lc: "missing-number", title: "Missing Number", diff: "E", topics: ["Array", "Math", "Bit Manipulation"],
    statement: `nums holds n distinct numbers taken from the range 0 to n (inclusive). Exactly one number of that range is missing. Find it.

Can you do it with O(1) extra memory?`,
    reads: [["nums", "arr"]],
    output: "The missing number.",
    constraints: "1 ≤ n ≤ 3000\n0 ≤ nums[i] ≤ n\nAll numbers are distinct.",
    examples: [
      { in: "3\n3 0 1", why: "The range is 0..3 and 2 is not there." },
      { in: "2\n0 1", why: "The range is 0..2, so 2 is missing." },
    ],
    tests: ["1\n0", "1\n1", "5\n5 4 3 2 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 9) : r.int(1000, 3000); const miss = r.int(0, n); return arrIn(r.shuffle(Array.from({ length: n + 1 }, (_, x) => x).filter((x) => x !== miss))); },
    solve(inp) { const a = tokens(inp).arr(); const n = a.length; return String((n * (n + 1)) / 2 - a.reduce((s, x) => s + x, 0)); },
    editorial: `The numbers 0..n add up to n(n + 1) / 2. Subtract the sum of the array and what is left is the missing number. Alternatively XOR all indices 0..n with all elements: every present number cancels out. O(n) time, O(1) memory.`,
  },
  {
    lc: "majority-element", title: "Majority Element", diff: "E", topics: ["Array", "Hash Table", "Counting"],
    statement: `The majority element of an array is the value that appears more than n / 2 times. You may assume that nums has one.

Find it, ideally in one pass with O(1) extra memory.`,
    reads: [["nums", "arr"]],
    output: "The majority element.",
    constraints: "1 ≤ n ≤ 1500\n-1000000000 ≤ nums[i] ≤ 1000000000\nA majority element always exists.",
    examples: [
      { in: "3\n3 2 3", why: "3 appears twice, more than 3 / 2." },
      { in: "7\n2 2 1 1 1 2 2", why: "2 appears four times out of seven." },
    ],
    tests: ["1\n-5", "2\n9 9", "5\n1 2 1 2 1"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 9) : r.int(800, 1500);
      const m = r.int(-1000000000, 1000000000); const cnt = Math.floor(n / 2) + 1 + r.int(0, Math.floor(n / 6));
      return arrIn(r.shuffle([...Array(Math.min(cnt, n)).fill(m), ...r.arr(n - Math.min(cnt, n), -1000000000, 1000000000)]));
    },
    solve(inp) { const c = new Map(); const a = tokens(inp).arr(); for (const x of a) c.set(x, (c.get(x) || 0) + 1); for (const [x, k] of c) if (k > a.length / 2) return String(x); return null; },
    editorial: `Boyer–Moore voting: keep a candidate and a counter. For each element, if the counter is 0 take the element as the new candidate; then add 1 if the element equals the candidate, else subtract 1. Pairs of different values cancel out, and the majority value has more copies than all others together, so it is the candidate at the end. O(n) time, O(1) memory.`,
  },
  {
    lc: "rearrange-array-elements-by-sign", title: "Rearrange Array Elements by Sign", diff: "M", topics: ["Array", "Two Pointers"],
    statement: `nums has even length, with as many positive numbers as negative ones (no zeros). Rearrange it so that:
- positive and negative numbers alternate, starting with a positive one, and
- the positive numbers keep their original order, and so do the negative numbers.

Print the rearranged array.`,
    reads: [["nums", "arr"]],
    output: "The rearranged array.",
    constraints: "2 ≤ n ≤ 3000, n is even\n1 ≤ |nums[i]| ≤ 100000\nHalf of the numbers are positive, half negative.",
    examples: [
      { in: "6\n3 1 -2 -5 2 -4", why: "Positives in order: 3 1 2. Negatives in order: -2 -5 -4. Interleaved: 3 -2 1 -5 2 -4." },
      { in: "2\n-1 1", why: "The positive number goes first." },
    ],
    tests: ["4\n-1 -2 3 4", "4\n5 6 -7 -8", "6\n1 -1 2 -2 3 -3"],
    gen: (r, i) => { const h = i < 3 ? r.int(1, 4) : r.int(300, 1500); return arrIn(r.shuffle([...r.arr(h, 1, 100000), ...r.arr(h, -100000, -1)])); },
    solve(inp) { const a = tokens(inp).arr(); const p = a.filter((x) => x > 0), n = a.filter((x) => x < 0); return join(p.flatMap((x, i) => [x, n[i]])); },
    editorial: `Fill a new array of size n with two write positions: the next positive number goes to index pos (starting at 0) and the next negative number to index neg (starting at 1); each moves forward by 2 after a write. One pass over nums keeps both relative orders. O(n) time and O(n) extra memory for the answer.`,
  },
  {
    lc: "spiral-matrix", title: "Spiral Matrix", diff: "M", topics: ["Array", "Matrix", "Simulation"],
    statement: `Print all elements of an r × c matrix in spiral order: start at the top-left corner, go right along the top row, then down the right column, then left along the bottom row, then up the left column, and continue inwards the same way.`,
    reads: [["matrix", "matrix"]],
    output: "The elements in spiral order, on one line.",
    constraints: "1 ≤ r, c ≤ 40\n-100 ≤ matrix[i][j] ≤ 100",
    examples: [
      { in: "3 3\n1 2 3\n4 5 6\n7 8 9", why: "Right 1 2 3, down 6 9, left 8 7, up 4, then the centre 5." },
      { in: "3 4\n1 2 3 4\n5 6 7 8\n9 10 11 12", why: "The inner part is a single row: 6 7." },
    ],
    tests: ["1 1\n5", "1 4\n1 2 3 4", "4 1\n1\n2\n3\n4", "2 2\n1 2\n3 4"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(10, 40), C = i < 3 ? r.int(1, 5) : r.int(10, 40); return matIn(Array.from({ length: R }, () => r.arr(C, -100, 100))); },
    solve(inp) {
      const t = tokens(inp); const R = t.int(), C = t.int(); const m = Array.from({ length: R }, () => t.ints(C));
      const out = []; let top = 0, bot = R - 1, l = 0, rt = C - 1;
      while (top <= bot && l <= rt) {
        for (let j = l; j <= rt; j++) out.push(m[top][j]);
        for (let i = top + 1; i <= bot; i++) out.push(m[i][rt]);
        if (top < bot) for (let j = rt - 1; j >= l; j--) out.push(m[bot][j]);
        if (l < rt) for (let i = bot - 1; i > top; i--) out.push(m[i][l]);
        top++; bot--; l++; rt--;
      }
      return join(out);
    },
    editorial: `Keep four borders: top, bottom, left, right. Walk the top row from left to right, the right column downwards, the bottom row from right to left (only if top < bottom, else you would print that row twice) and the left column upwards (only if left < right). Then move all four borders one step inwards and repeat while top ≤ bottom and left ≤ right. O(r · c).`,
  },
  {
    lc: "pascals-triangle", title: "Pascal's Triangle", diff: "E", topics: ["Array", "Dynamic Programming"],
    statement: `In Pascal's triangle each row starts and ends with 1, and every other number is the sum of the two numbers just above it in the previous row.

Given numRows, print the first numRows rows.`,
    reads: [["numRows", "int"]],
    output: "numRows lines; line i has the numbers of row i separated by spaces.",
    constraints: "1 ≤ numRows ≤ 30",
    examples: [
      { in: "5", why: "Rows: 1 / 1 1 / 1 2 1 / 1 3 3 1 / 1 4 6 4 1." },
      { in: "1", why: "Only the top row." },
    ],
    tests: ["2", "30", "17"],
    gen: (r) => String(r.int(3, 30)),
    solve(inp) { const n = tokens(inp).int(); const out = []; let row = [1]; for (let i = 0; i < n; i++) { out.push(row); row = [1, ...row.slice(1).map((x, j) => x + row[j]), 1]; } return rows(out); },
    editorial: `Build row by row. Row 0 is [1]. Row i has i + 1 numbers: the first and last are 1, and number j in between is prev[j - 1] + prev[j]. All values of the first 30 rows fit in a 32-bit integer. O(numRows²).`,
  },
  {
    lc: "pascals-triangle-ii", title: "Pascal's Triangle II", diff: "E", topics: ["Array", "Dynamic Programming", "Math"],
    statement: `Print row rowIndex of Pascal's triangle, counting rows from 0 (row 0 is "1", row 1 is "1 1").

Try to use only O(rowIndex) extra memory.`,
    reads: [["rowIndex", "int"]],
    output: "The numbers of that row, separated by spaces.",
    constraints: "0 ≤ rowIndex ≤ 33",
    examples: [
      { in: "3", why: "Row 3 is 1 3 3 1." },
      { in: "0", why: "Row 0 is just 1." },
    ],
    tests: ["1", "33", "20"],
    gen: (r) => String(r.int(2, 33)),
    solve(inp) { const k = tokens(inp).int(); const row = [1]; for (let j = 1; j <= k; j++) row.push(Math.round((row[j - 1] * (k - j + 1)) / j)); return join(row); },
    editorial: `Keep one array and update it from the right end to the left so that each new value uses old values: row[j] += row[j - 1]. Or compute the row directly with C(k, j) = C(k, j - 1) · (k - j + 1) / j, using a 64-bit intermediate. The largest value in row 33 is about 1.17 × 10^9, which still fits in 32 bits. O(k).`,
  },
  {
    lc: "rotate-image", title: "Rotate Image", diff: "M", topics: ["Array", "Matrix", "Math"],
    statement: `Rotate an n × n matrix by 90 degrees clockwise. Do it in place, without a second matrix.

Print the rotated matrix.`,
    reads: [["matrix", "matrix"]],
    output: "n lines with the rotated matrix.",
    constraints: "1 ≤ n ≤ 40\n-1000 ≤ matrix[i][j] ≤ 1000",
    examples: [
      { in: "3 3\n1 2 3\n4 5 6\n7 8 9", why: "The first column read from the bottom (7 4 1) becomes the first row." },
      { in: "2 2\n1 2\n3 4", why: "3 1 / 4 2." },
    ],
    tests: ["1 1\n7", "4 4\n5 1 9 11\n2 4 8 10\n13 3 6 7\n15 14 12 16"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 5) : r.int(15, 40); return matIn(Array.from({ length: n }, () => r.arr(n, -1000, 1000))); },
    solve(inp) { const t = tokens(inp); const n = t.int(); t.int(); const m = Array.from({ length: n }, () => t.ints(n)); return rows(m.map((_, i) => m.map((row) => row[i]).reverse())); },
    editorial: `A clockwise rotation is a transpose (swap matrix[i][j] with matrix[j][i] for j > i) followed by reversing every row. Both steps work in place. O(n²) time, O(1) extra memory.`,
  },
  {
    lc: "set-matrix-zeroes", title: "Set Matrix Zeroes", diff: "M", topics: ["Array", "Matrix", "Hash Table"],
    statement: `In an r × c matrix, whenever an element is 0, its whole row and its whole column become 0. Only the zeros of the original matrix count (zeros created by this rule do not spread further).

Print the resulting matrix. Can you do it with O(1) extra memory?`,
    reads: [["matrix", "matrix"]],
    output: "r lines with the resulting matrix.",
    constraints: "1 ≤ r, c ≤ 40\n-1000 ≤ matrix[i][j] ≤ 1000",
    examples: [
      { in: "3 3\n1 1 1\n1 0 1\n1 1 1", why: "The middle row and middle column become zero." },
      { in: "3 4\n0 1 2 0\n3 4 5 2\n1 3 1 5", why: "Row 0, column 0 and column 3 become zero." },
    ],
    tests: ["1 1\n0", "1 3\n1 0 3", "2 2\n1 2\n3 4"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(10, 40), C = i < 3 ? r.int(1, 5) : r.int(10, 40); return matIn(Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(0.04) ? 0 : r.int(-1000, 1000))))); },
    solve(inp) {
      const t = tokens(inp); const R = t.int(), C = t.int(); const m = Array.from({ length: R }, () => t.ints(C));
      const zr = new Set(), zc = new Set();
      m.forEach((row, i) => row.forEach((v, j) => { if (v === 0) { zr.add(i); zc.add(j); } }));
      return rows(m.map((row, i) => row.map((v, j) => (zr.has(i) || zc.has(j) ? 0 : v))));
    },
    editorial: `Simple version: remember which rows and columns contain a zero (two boolean arrays), then clear them. O(r + c) memory.

O(1) memory: use the first row and first column as those markers. First note whether the first row and first column themselves contain a zero. Then for every zero at (i, j) with i, j ≥ 1 set matrix[i][0] = matrix[0][j] = 0. Clear cells (i, j ≥ 1) whose row or column marker is 0, and finally clear the first row / column if needed.`,
  },
  {
    lc: "two-sum", title: "Two Sum", diff: "E", topics: ["Array", "Hash Table"],
    statement: `Given an array nums and a target, find the two different positions i and j (counting from 0) with nums[i] + nums[j] = target.

Every input has exactly one such pair. Print the two indices in increasing order.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "The two indices i < j, separated by a space.",
    constraints: "2 ≤ n ≤ 2000\n-1000000000 ≤ nums[i] ≤ 1000000000\n-1000000000 ≤ target ≤ 1000000000\nExactly one pair adds up to target.",
    examples: [
      { in: "4\n2 7 11 15\n9", why: "nums[0] + nums[1] = 2 + 7 = 9." },
      { in: "3\n3 2 4\n6", why: "2 + 4 = 6; using 3 twice is not allowed." },
    ],
    tests: ["2\n3 3\n6", "2\n-1000000000 1000000000\n0", "5\n1 2 3 4 10\n14"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 8) : r.int(500, 1500);
      const vals = r.distinct(n, -1000000, 1000000).map((x) => x * 2); // even values
      const [p, q] = [r.int(0, n - 1), r.int(0, n - 1)];
      if (p === q) return null;
      vals[p] = r.int(-10000000, 10000000) * 2 + 1; vals[q] = r.int(-10000000, 10000000) * 2; // odd + even: the only odd sum
      return `${arrIn(vals)}\n${vals[p] + vals[q]}`;
    },
    solve(inp) {
      const t = tokens(inp); const a = t.arr(); const target = t.int(); const seen = new Map();
      for (let j = 0; j < a.length; j++) { if (seen.has(target - a[j])) return `${seen.get(target - a[j])} ${j}`; if (!seen.has(a[j])) seen.set(a[j], j); }
      return null;
    },
    brute(inp) {
      const t = tokens(inp); const a = t.arr(); const target = t.int(); const found = [];
      for (let i = 0; i < a.length; i++) for (let j = i + 1; j < a.length; j++) if (a[i] + a[j] === target) found.push(`${i} ${j}`);
      return found.length === 1 ? found[0] : "NOT UNIQUE " + found.length;
    },
    editorial: `For each position j you need the value target - nums[j] at some earlier position. Keep a hash map from value to index of the elements seen so far; look up target - nums[j] before inserting nums[j]. The first hit gives the pair (earlier index, j). One pass: O(n) time and memory. (The brute force over all pairs is O(n²).)`,
  },
  {
    lc: "3sum", title: "3Sum", diff: "M", topics: ["Array", "Two Pointers", "Sorting"],
    statement: `Find all different triplets of values (a, b, c) taken from three different positions of nums with a + b + c = 0.

Two triplets are the same when they contain the same values. Write every triplet in increasing order (a ≤ b ≤ c) and list the triplets in lexicographic order.`,
    reads: [["nums", "arr"]],
    output: "First line: the number of triplets. Then one triplet per line.",
    constraints: "3 ≤ n ≤ 1500\n-100000 ≤ nums[i] ≤ 100000",
    examples: [
      { in: "6\n-1 0 1 2 -1 -4", why: "(-1, -1, 2) and (-1, 0, 1) are the only different triplets." },
      { in: "3\n0 1 1", why: "No triplet adds up to 0." },
    ],
    tests: ["3\n0 0 0", "5\n0 0 0 0 0", "4\n-2 0 1 1"],
    gen: (r, i) => (i % 2 ? arrIn(r.arr(r.int(3, 40), -15, 15)) : arrIn(r.arr(r.int(500, 1500), -100000, 100000))),
    solve(inp) {
      const a = tokens(inp).arr().sort((x, y) => x - y); const out = [];
      for (let i = 0; i < a.length - 2; i++) {
        if (i && a[i] === a[i - 1]) continue;
        let l = i + 1, r = a.length - 1;
        while (l < r) {
          const s = a[i] + a[l] + a[r];
          if (s < 0) l++; else if (s > 0) r--; else { out.push([a[i], a[l], a[r]]); while (l < r && a[l] === a[l + 1]) l++; l++; r--; }
        }
      }
      return tripletsOut(out);
    },
    brute(inp) {
      const a = tokens(inp).arr(); if (a.length > 60) return this.solve(inp);
      const set = new Set();
      for (let i = 0; i < a.length; i++) for (let j = i + 1; j < a.length; j++) for (let k = j + 1; k < a.length; k++) if (a[i] + a[j] + a[k] === 0) set.add([a[i], a[j], a[k]].sort((x, y) => x - y).join(" "));
      const ts = [...set].map((s) => s.split(" ").map(Number)).sort((x, y) => x[0] - y[0] || x[1] - y[1] || x[2] - y[2]);
      return tripletsOut(ts);
    },
    editorial: `Sort the array. Fix the first value at index i (skip it when it equals the previous one, to avoid repeats). Find pairs in the rest with two pointers l = i + 1 and r = n - 1: if the sum is too small move l right, if too large move r left, and on a hit record it and move both pointers past equal values. Because the array is sorted, triplets come out in increasing and lexicographic order. O(n²) time.`,
  },
  {
    lc: "4sum", title: "4Sum", diff: "M", topics: ["Array", "Two Pointers", "Sorting"],
    statement: `Find all different quadruplets of values (a, b, c, d) taken from four different positions of nums with a + b + c + d = target.

Two quadruplets are the same when they contain the same values. Write each one in increasing order and list them in lexicographic order. Sums can exceed the 32-bit range.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "First line: the number of quadruplets. Then one quadruplet per line.",
    constraints: "4 ≤ n ≤ 200\n-1000000000 ≤ nums[i] ≤ 1000000000\n-1000000000 ≤ target ≤ 1000000000",
    examples: [
      { in: "6\n1 0 -1 0 -2 2\n0", why: "Three different quadruplets add up to 0." },
      { in: "5\n2 2 2 2 2\n8", why: "Only (2, 2, 2, 2)." },
    ],
    tests: ["4\n1000000000 1000000000 1000000000 1000000000\n-294967296", "4\n0 0 0 0\n0", "4\n1 2 3 4\n100"],
    gen: (r, i) => (i % 2 ? `${arrIn(r.arr(r.int(4, 16), -6, 6))}\n${r.int(-6, 6)}` : `${arrIn(r.arr(r.int(100, 200), -100000, 100000))}\n${r.int(-1000, 1000)}`),
    solve(inp) {
      const t = tokens(inp); const a = t.arr().sort((x, y) => x - y); const target = t.int(); const out = []; const n = a.length;
      for (let i = 0; i < n - 3; i++) {
        if (i && a[i] === a[i - 1]) continue;
        for (let j = i + 1; j < n - 2; j++) {
          if (j > i + 1 && a[j] === a[j - 1]) continue;
          let l = j + 1, r = n - 1;
          while (l < r) {
            const s = a[i] + a[j] + a[l] + a[r];
            if (s < target) l++; else if (s > target) r--; else { out.push([a[i], a[j], a[l], a[r]]); while (l < r && a[l] === a[l + 1]) l++; l++; r--; }
          }
        }
      }
      return tripletsOut(out);
    },
    brute(inp) {
      const t = tokens(inp); const a = t.arr(); const target = t.int(); if (a.length > 30) return this.solve(inp);
      const set = new Set(); const n = a.length;
      for (let i = 0; i < n; i++) for (let j = i + 1; j < n; j++) for (let k = j + 1; k < n; k++) for (let l = k + 1; l < n; l++) if (a[i] + a[j] + a[k] + a[l] === target) set.add([a[i], a[j], a[k], a[l]].sort((x, y) => x - y).join(" "));
      return tripletsOut([...set].map((s) => s.split(" ").map(Number)).sort((x, y) => x[0] - y[0] || x[1] - y[1] || x[2] - y[2] || x[3] - y[3]));
    },
    editorial: `The same idea as 3Sum with one more loop: sort, fix the first two values with two nested loops (skipping repeated values at each level), and find the last two with two pointers. Use 64-bit sums: four values of 10^9 do not fit in 32 bits. O(n³) time.`,
  },
  {
    lc: "sort-colors", title: "Sort Colors", diff: "M", topics: ["Array", "Two Pointers", "Sorting"],
    statement: `nums contains only the values 0, 1 and 2 (think red, white and blue). Sort it so that all 0s come first, then all 1s, then all 2s.

Do it in one pass, in place, without a library sort and without counting first.`,
    reads: [["nums", "arr"]],
    output: "The sorted array.",
    constraints: "1 ≤ n ≤ 5000\nnums[i] is 0, 1 or 2.",
    examples: [
      { in: "6\n2 0 2 1 1 0", why: "Two of each value." },
      { in: "3\n2 0 1", why: "Simply 0 1 2." },
    ],
    tests: ["1\n1", "3\n2 2 2", "4\n1 0 0 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(2, 10) : r.int(1000, 5000), 0, 2)),
    solve(inp) { return join(tokens(inp).arr().sort((x, y) => x - y)); },
    editorial: `Dutch national flag: three pointers low = 0, mid = 0, high = n - 1. While mid ≤ high: a 0 at mid is swapped with low (both move on), a 1 just moves mid on, a 2 is swapped with high and high moves back (mid stays, the swapped-in value is not checked yet). Everything before low is 0, everything after high is 2. One pass, O(1) memory.`,
  },
  {
    lc: "maximum-subarray", title: "Maximum Subarray", diff: "M", topics: ["Array", "Dynamic Programming", "Divide and Conquer"],
    statement: `A subarray is a non-empty block of consecutive elements. Find the largest sum that a subarray of nums can have.`,
    reads: [["nums", "arr"]],
    output: "The largest subarray sum.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i] ≤ 10000",
    examples: [
      { in: "9\n-2 1 -3 4 -1 2 1 -5 4", why: "The block 4 -1 2 1 adds up to 6." },
      { in: "3\n-3 -1 -2", why: "All numbers are negative: the best is the single element -1." },
    ],
    tests: ["1\n-7", "1\n5", "5\n5 4 -1 7 8"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 10) : r.int(1000, 3000), -10000, 10000)),
    solve(inp) { let best = -Infinity, cur = 0; for (const x of tokens(inp).arr()) { cur = Math.max(x, cur + x); best = Math.max(best, cur); } return String(best); },
    brute(inp) { const a = tokens(inp).arr(); if (a.length > 300) return this.solve(inp); let best = -Infinity; for (let i = 0; i < a.length; i++) { let s = 0; for (let j = i; j < a.length; j++) { s += a[j]; best = Math.max(best, s); } } return String(best); },
    editorial: `Kadane's algorithm: let cur be the best sum of a subarray that ends at the current element. For the next element x, either extend (cur + x) or start fresh (x): cur = max(x, cur + x). The answer is the largest cur seen. O(n) time, O(1) memory. Do not reset to 0 when all numbers are negative; the max(x, …) form handles it.`,
  },
  {
    lc: "next-permutation", title: "Next Permutation", diff: "M", topics: ["Array", "Two Pointers"],
    statement: `Arrange all permutations of the values in nums in lexicographic (dictionary) order. Print the permutation that comes right after nums. If nums is already the last one, wrap around and print the first (the values sorted in increasing order).

Values may repeat. Try to do it in place with O(1) extra memory.`,
    reads: [["nums", "arr"]],
    output: "The next permutation.",
    constraints: "1 ≤ n ≤ 3000\n0 ≤ nums[i] ≤ 100",
    examples: [
      { in: "3\n1 2 3", why: "After 1 2 3 comes 1 3 2." },
      { in: "3\n3 2 1", why: "3 2 1 is the last permutation, so we wrap to 1 2 3." },
    ],
    tests: ["1\n1", "3\n1 1 5", "5\n1 3 5 4 2", "4\n2 2 1 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(2, 6) : r.int(500, 3000), 0, i < 3 ? 4 : 100)),
    solve(inp) {
      const a = tokens(inp).arr(); let i = a.length - 2;
      while (i >= 0 && a[i] >= a[i + 1]) i--;
      if (i >= 0) { let j = a.length - 1; while (a[j] <= a[i]) j--; [a[i], a[j]] = [a[j], a[i]]; }
      const tail = a.splice(i + 1).reverse();
      return join(a.concat(tail));
    },
    editorial: `From the right, find the first index i with nums[i] < nums[i + 1]; everything after i is non-increasing (the last permutation of that suffix). If there is no such i, reverse the whole array. Otherwise find, again from the right, the first j with nums[j] > nums[i], swap nums[i] and nums[j], and reverse the suffix after i to make it the smallest. O(n), O(1) memory.`,
  },
  {
    lc: "majority-element-ii", title: "Majority Element II", diff: "M", topics: ["Array", "Hash Table", "Counting"],
    statement: `Find every value that appears more than ⌊n / 3⌋ times in nums. There can be at most two such values.

Can you do it in linear time with O(1) extra memory?`,
    reads: [["nums", "arr"]],
    output: "First line: how many such values there are. Second line: the values in increasing order.",
    constraints: "1 ≤ n ≤ 3000\n-1000000000 ≤ nums[i] ≤ 1000000000",
    examples: [
      { in: "3\n3 2 3", why: "⌊3 / 3⌋ = 1 and 3 appears twice." },
      { in: "6\n1 2 3 4 5 6", why: "No value appears more than twice." },
    ],
    tests: ["1\n1", "2\n1 2", "4\n2 2 1 1", "7\n5 5 5 1 1 1 9"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 9) : r.int(1000, 3000); const m1 = r.int(-9, 9), m2 = r.int(-9, 9); const p1 = [0.2, 0.36, 0.4][i % 3], p2 = [0.6, 0.2, 0.62][i % 3]; return arrIn(Array.from({ length: n }, () => (r.bool(p1) ? m1 : r.bool(p2) ? m2 : r.int(-1000000000, 1000000000)))); },
    solve(inp) { const a = tokens(inp).arr(); const c = new Map(); for (const x of a) c.set(x, (c.get(x) || 0) + 1); return listOut([...c].filter(([, k]) => k > Math.floor(a.length / 3)).map(([x]) => x).sort((x, y) => x - y)); },
    editorial: `Extended Boyer–Moore voting with two candidates and two counters. For each x: if it equals a candidate, increase that counter; else if a counter is 0, make x that candidate with count 1; else decrease both counters. Afterwards count both candidates again in a second pass and keep those that really appear more than n / 3 times. O(n) time, O(1) memory.`,
  },
  {
    lc: "reverse-pairs", title: "Reverse Pairs", diff: "H", topics: ["Array", "Divide and Conquer", "Merge Sort"],
    statement: `A pair of positions (i, j) is an important reverse pair if i < j and nums[i] > 2 · nums[j].

Count the important reverse pairs in nums. Watch out: 2 · nums[j] can overflow a 32-bit integer.`,
    reads: [["nums", "arr"]],
    output: "The number of important reverse pairs.",
    constraints: "1 ≤ n ≤ 1500\n-2147483648 ≤ nums[i] ≤ 2147483647",
    examples: [
      { in: "5\n1 3 2 3 1", why: "(1, 4): 3 > 2 · 1, and (3, 4): 3 > 2 · 1." },
      { in: "5\n2 4 3 5 1", why: "4 > 2, 3 > 2 and 5 > 2 with the final 1: three pairs." },
    ],
    tests: ["1\n5", "2\n2147483647 1073741823", "2\n2147483647 1073741824", "3\n-5 -3 -1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(2, 10) : r.int(500, 1500), i % 2 ? -2147483648 : -1000, i % 2 ? 2147483647 : 1000)),
    solve(inp) {
      const a = tokens(inp).arr(); let count = 0;
      const sort = (lo, hi) => {
        if (hi - lo <= 1) return a.slice(lo, hi);
        const mid = (lo + hi) >> 1; const L = sort(lo, mid), R = sort(mid, hi);
        let j = 0; for (const x of L) { while (j < R.length && x > 2 * R[j]) j++; count += j; }
        const out = []; let p = 0, q = 0; while (p < L.length || q < R.length) out.push(q >= R.length || (p < L.length && L[p] <= R[q]) ? L[p++] : R[q++]);
        return out;
      };
      sort(0, a.length);
      return String(count);
    },
    brute(inp) { const a = tokens(inp).arr(); let c = 0; for (let i = 0; i < a.length; i++) for (let j = i + 1; j < a.length; j++) if (a[i] > 2 * a[j]) c++; return String(c); },
    editorial: `Modified merge sort. Sort the left and right halves recursively, counting pairs inside each half. Then count pairs that cross the middle: both halves are sorted, so for each x in the left half move a pointer j through the right half while x > 2 · right[j]; j only moves forward, so this is linear. Then merge as usual. Use 64-bit arithmetic for 2 · nums[j]. O(n log n).`,
  },
  {
    lc: "maximum-product-subarray", title: "Maximum Product Subarray", diff: "M", topics: ["Array", "Dynamic Programming"],
    statement: `Find the non-empty block of consecutive elements of nums whose product is the largest, and print that product.

Every product of a block in the tests fits in a signed 64-bit integer.`,
    reads: [["nums", "arr"]],
    output: "The largest product of a subarray.",
    constraints: "1 ≤ n ≤ 3000\n-10 ≤ nums[i] ≤ 10\nEvery subarray product fits in a signed 64-bit integer.",
    examples: [
      { in: "4\n2 3 -2 4", why: "2 · 3 = 6. Taking -2 would make it negative." },
      { in: "3\n-2 0 -1", why: "Any block across 0 has product 0; -2 · 0 · -1 does not help either. The answer is 0." },
    ],
    tests: ["1\n-3", "2\n-2 -3", "3\n-2 3 -4", "4\n0 0 0 0"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 10) : r.int(1000, 3000); const a = [];
      let run = 0;
      for (let k = 0; k < n; k++) { if (run >= 55 || r.bool(0.03)) { a.push(0); run = 0; } else { a.push(r.pick([-2, -1, 1, 2, -2, 2])); run++; } }
      return arrIn(a);
    },
    solve(inp) {
      const a = tokens(inp).arr().map(BigInt); let best = a[0], hi = a[0], lo = a[0];
      for (let i = 1; i < a.length; i++) { const x = a[i]; const c = [x, hi * x, lo * x]; hi = c.reduce((m, v) => (v > m ? v : m)); lo = c.reduce((m, v) => (v < m ? v : m)); if (hi > best) best = hi; }
      return String(best);
    },
    brute(inp) { const a = tokens(inp).arr().map(BigInt); if (a.length > 200) return this.solve(inp); let best = a[0]; for (let i = 0; i < a.length; i++) { let p = 1n; for (let j = i; j < a.length; j++) { p *= a[j]; if (p > best) best = p; } } return String(best); },
    editorial: `A negative number turns the smallest product into the largest one, so track both: hi and lo are the largest and smallest products of a block ending at the current element. For x: candidates are x, hi · x and lo · x; the new hi is their maximum and the new lo their minimum. The answer is the largest hi seen. A 0 resets both to 0 automatically. O(n), O(1) memory; use 64-bit integers.`,
  },
  {
    lc: "merge-sorted-array", title: "Merge Sorted Array", diff: "E", topics: ["Array", "Two Pointers", "Sorting"],
    statement: `You are given two arrays a and b, both sorted in non-decreasing order. Merge them into one sorted array.

In the classic version a has extra empty space at its end and the merge happens inside a; fill it from the back so nothing gets overwritten too early.`,
    reads: [["a", "arr"], ["b", "arr"]],
    output: "The merged array.",
    constraints: "0 ≤ len(a), len(b) ≤ 2000, 1 ≤ len(a) + len(b)\n-1000000000 ≤ values ≤ 1000000000\nBoth arrays are sorted.",
    examples: [
      { in: "3\n1 2 3\n3\n2 5 6", why: "1 2 2 3 5 6." },
      { in: "1\n1\n0\n", why: "b is empty." },
    ],
    tests: ["0\n\n2\n-1 4", "2\n5 5\n2\n5 5", "3\n7 8 9\n2\n1 2"],
    gen: (r, i) => { const s = (n) => r.arr(n, -1000000000, 1000000000).sort((x, y) => x - y); return `${arrIn(s(i < 3 ? r.int(0, 5) : r.int(100, 800)))}\n${arrIn(s(i < 3 ? r.int(1, 5) : r.int(100, 800)))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(), b = t.arr(); return join(a.concat(b).sort((x, y) => x - y)); },
    editorial: `Two pointers. In place: let i point at the last real element of a, j at the last element of b, and k at the last free slot. Repeatedly copy the larger of a[i] and b[j] to position k and move that pointer and k back; when b runs out the rest of a is already in place. O(m + n), no extra memory.`,
  },
  {
    lc: "longest-consecutive-sequence", title: "Longest Consecutive Sequence", diff: "M", topics: ["Array", "Hash Table", "Union Find"],
    statement: `Find the length of the longest run of consecutive integers (x, x + 1, x + 2, …) whose values all occur in nums. Order in the array does not matter, and duplicates count once.

Aim for O(n) time instead of sorting.`,
    reads: [["nums", "arr"]],
    output: "The length of the longest run, 0 for an empty array.",
    constraints: "0 ≤ n ≤ 3000\n-1000000000 ≤ nums[i] ≤ 1000000000",
    examples: [
      { in: "6\n100 4 200 1 3 2", why: "1, 2, 3, 4 are all there." },
      { in: "10\n0 3 7 2 5 8 4 6 0 1", why: "0 through 8: nine numbers." },
    ],
    tests: ["0\n", "1\n5", "3\n1 1 1", "4\n-1 -2 1 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(2, 10) : r.int(1000, 3000), i < 3 ? -10 : -2000, i < 3 ? 10 : 2000)),
    solve(inp) { const s = new Set(tokens(inp).arr()); let best = 0; for (const x of s) if (!s.has(x - 1)) { let y = x; while (s.has(y + 1)) y++; best = Math.max(best, y - x + 1); } return String(best); },
    editorial: `Put all values in a hash set. A value x starts a run only if x - 1 is not in the set. For each such start, count upwards while x + 1, x + 2, … are in the set. Every value is visited at most twice (once in the outer loop, once while counting a run), so the total is O(n).`,
  },
  {
    lc: "subarray-sum-equals-k", title: "Subarray Sum Equals K", diff: "M", topics: ["Array", "Hash Table", "Prefix Sum"],
    statement: `Count the subarrays (non-empty blocks of consecutive elements) of nums whose elements add up to exactly k. Elements can be negative.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The number of such subarrays.",
    constraints: "1 ≤ n ≤ 3000\n-1000 ≤ nums[i] ≤ 1000\n-10000000 ≤ k ≤ 10000000",
    examples: [
      { in: "3\n1 1 1\n2", why: "The first two ones, and the last two." },
      { in: "3\n1 2 3\n3", why: "1 + 2 and 3 on its own." },
    ],
    tests: ["1\n0\n0", "4\n0 0 0 0\n0", "5\n1 -1 1 -1 1\n0"],
    gen: (r, i) => `${arrIn(r.arr(i < 3 ? r.int(1, 10) : r.int(1000, 3000), i < 3 ? -3 : -10, i < 3 ? 3 : 10))}\n${r.int(-10, 10)}`,
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); const seen = new Map([[0, 1]]); let s = 0, c = 0; for (const x of a) { s += x; c += seen.get(s - k) || 0; seen.set(s, (seen.get(s) || 0) + 1); } return String(c); },
    brute(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); if (a.length > 400) return this.solve(inp); let c = 0; for (let i = 0; i < a.length; i++) { let s = 0; for (let j = i; j < a.length; j++) { s += a[j]; if (s === k) c++; } } return String(c); },
    editorial: `Let prefix[j] be the sum of the first j elements. The block from i to j - 1 adds up to k exactly when prefix[j] - prefix[i] = k. Walk the array keeping the running prefix sum and a hash map counting how often each prefix sum has appeared (start with {0: 1}); at each step add count[prefix - k] to the answer. Negative numbers break the sliding-window idea, but this works. O(n).`,
  },
];
