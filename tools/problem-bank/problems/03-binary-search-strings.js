"use strict";
const { tokens, lines, arrIn, matIn, bool, join } = require("../lib");

const sorted = (a) => [...a].sort((x, y) => x - y);
const lowerBound = (a, x) => { let lo = 0, hi = a.length; while (lo < hi) { const m = (lo + hi) >> 1; if (a[m] < x) lo = m + 1; else hi = m; } return lo; };
const rotate = (a, k) => a.slice(k).concat(a.slice(0, k));

/** Smallest x in [lo, hi] with ok(x) true; ok must be monotone. */
const firstTrue = (lo, hi, ok) => { while (lo < hi) { const m = Math.floor((lo + hi) / 2); if (ok(m)) hi = m; else lo = m + 1; } return lo; };

module.exports = [
  {
    lc: "binary-search", title: "Binary Search", diff: "E", topics: ["Array", "Binary Search"],
    statement: `nums is sorted in increasing order and has no duplicates. Find the index (from 0) of target in nums, or print -1 if it is not there.

Your solution should take O(log n) time.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "The index of target, or -1.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i], target ≤ 10000\nnums is strictly increasing.",
    examples: [
      { in: "6\n-1 0 3 5 9 12\n9", why: "9 is at index 4." },
      { in: "6\n-1 0 3 5 9 12\n2", why: "2 does not occur." },
    ],
    tests: ["1\n5\n5", "1\n5\n-5", "2\n1 3\n3", "3\n1 2 3\n0"],
    gen: (r, i) => { const a = sorted(r.distinct(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -10000, 10000)); return `${arrIn(a)}\n${r.bool(0.6) ? r.pick(a) : r.int(-10000, 10000)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const x = t.int(); const i = lowerBound(a, x); return String(a[i] === x ? i : -1); },
    editorial: `Keep the range [lo, hi] where target can still be. Look at the middle element: if it equals target you are done; if it is smaller, target can only be to the right (lo = mid + 1); otherwise to the left (hi = mid - 1). The range halves each step, so it takes O(log n) steps. Compute mid as lo + (hi - lo) / 2 to avoid overflow in other settings.`,
  },
  {
    lc: "search-insert-position", title: "Search Insert Position", diff: "E", topics: ["Array", "Binary Search"],
    statement: `nums is sorted in increasing order without duplicates. If target is in nums, print its index. Otherwise print the index where it would have to be inserted to keep nums sorted.

Use O(log n) time.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "The index of target or its insertion position.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i], target ≤ 10000\nnums is strictly increasing.",
    examples: [
      { in: "4\n1 3 5 6\n5", why: "5 is at index 2." },
      { in: "4\n1 3 5 6\n2", why: "2 belongs between 1 and 3, at index 1." },
    ],
    tests: ["4\n1 3 5 6\n7", "4\n1 3 5 6\n0", "1\n1\n1"],
    gen: (r, i) => { const a = sorted(r.distinct(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -10000, 10000)); return `${arrIn(a)}\n${r.bool(0.5) ? r.pick(a) : r.int(-10000, 10000)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); return String(lowerBound(a, t.int())); },
    editorial: `This is the lower bound: the first index whose value is ≥ target. Binary search with lo = 0, hi = n: if nums[mid] < target set lo = mid + 1, else hi = mid. When lo == hi, that is the answer (it can be n, after the last element). O(log n).`,
  },
  {
    lc: "find-first-and-last-position-of-element-in-sorted-array", title: "Find First and Last Position of Element in Sorted Array", diff: "M", topics: ["Array", "Binary Search"],
    statement: `nums is sorted in non-decreasing order and may contain repeated values. Find the first and the last index at which target occurs. If target does not occur, print -1 -1.

Use O(log n) time.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "Two numbers: the first and the last index, or -1 -1.",
    constraints: "0 ≤ n ≤ 3000\n-1000 ≤ nums[i], target ≤ 1000\nnums is sorted.",
    examples: [
      { in: "6\n5 7 7 8 8 10\n8", why: "8 occupies indices 3 and 4." },
      { in: "6\n5 7 7 8 8 10\n6", why: "6 does not occur." },
    ],
    tests: ["0\n\n0", "1\n1\n1", "5\n2 2 2 2 2\n2", "3\n1 2 3\n4"],
    gen: (r, i) => { const a = sorted(r.arr(i < 3 ? r.int(1, 10) : r.int(1000, 3000), -100, 100)); return `${arrIn(a)}\n${r.bool(0.7) ? r.pick(a) : r.int(-110, 110)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const x = t.int(); const lo = lowerBound(a, x); if (a[lo] !== x) return "-1 -1"; return `${lo} ${lowerBound(a, x + 1) - 1}`; },
    editorial: `Run two binary searches. The first finds the lower bound (first index with nums[i] ≥ target); if that element is not target, print -1 -1. The second finds the first index with nums[i] > target; one before it is the last occurrence. Each search is O(log n), even when target fills most of the array.`,
  },
  {
    lc: "search-in-rotated-sorted-array", title: "Search in Rotated Sorted Array", diff: "M", topics: ["Array", "Binary Search"],
    statement: `A strictly increasing array was rotated at an unknown position: some elements from its front were moved to its back (for example 0 1 2 4 5 6 7 can become 4 5 6 7 0 1 2).

Given the rotated array nums and a target, print the index of target, or -1 if it is not there. Use O(log n) time.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "The index of target, or -1.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i], target ≤ 10000\nAll values are distinct.",
    examples: [
      { in: "7\n4 5 6 7 0 1 2\n0", why: "0 is at index 4." },
      { in: "7\n4 5 6 7 0 1 2\n3", why: "3 is not in the array." },
    ],
    tests: ["1\n1\n0", "1\n1\n1", "2\n3 1\n1", "3\n5 1 3\n5"],
    gen: (r, i) => { const a = sorted(r.distinct(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -10000, 10000)); const b = rotate(a, r.int(0, a.length - 1)); return `${arrIn(b)}\n${r.bool(0.7) ? r.pick(b) : r.int(-10000, 10000)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); return String(a.indexOf(t.int())); },
    editorial: `At least one half around mid is always sorted. If nums[lo] ≤ nums[mid], the left half is sorted: when nums[lo] ≤ target < nums[mid] search left, else search right. Otherwise the right half is sorted: when nums[mid] < target ≤ nums[hi] search right, else left. Each step halves the range: O(log n).`,
  },
  {
    lc: "search-in-rotated-sorted-array-ii", title: "Search in Rotated Sorted Array II", diff: "M", topics: ["Array", "Binary Search"],
    statement: `An array sorted in non-decreasing order, possibly with repeated values, was rotated at an unknown position (elements from its front were moved to its back).

Decide whether target occurs in it. Think about how duplicates affect the binary search.`,
    reads: [["nums", "arr"], ["target", "int"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i], target ≤ 10000",
    examples: [
      { in: "7\n2 5 6 0 0 1 2\n0", why: "0 is there." },
      { in: "7\n2 5 6 0 0 1 2\n3", why: "3 is not." },
    ],
    tests: ["5\n1 0 1 1 1\n0", "1\n1\n2", "6\n1 1 1 1 1 1\n1"],
    gen: (r, i) => { const a = sorted(r.arr(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -50, 50)); const b = rotate(a, r.int(0, a.length - 1)); return `${arrIn(b)}\n${r.bool(0.5) ? r.pick(b) : r.int(-60, 60)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); return bool(a.includes(t.int())); },
    editorial: `Use the same idea as without duplicates, with one extra case: when nums[lo] == nums[mid] == nums[hi] you cannot tell which half is sorted, so just shrink both ends (lo++, hi--). Otherwise decide which half is sorted and whether target lies in it. Usually O(log n), but O(n) in the worst case (many equal values).`,
  },
  {
    lc: "find-minimum-in-rotated-sorted-array", title: "Find Minimum in Rotated Sorted Array", diff: "M", topics: ["Array", "Binary Search"],
    statement: `A strictly increasing array was rotated between 1 and n times (one rotation moves the last element to the front). Given the result, find its smallest element in O(log n) time.`,
    reads: [["nums", "arr"]],
    output: "The minimum element.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i] ≤ 10000\nAll values are distinct.",
    examples: [
      { in: "5\n3 4 5 1 2", why: "The original array 1 2 3 4 5 was rotated three times." },
      { in: "4\n11 13 15 17", why: "Rotated n times: back to sorted, so the first element is the minimum." },
    ],
    tests: ["1\n7", "2\n2 1", "7\n4 5 6 7 0 1 2"],
    gen: (r, i) => { const a = sorted(r.distinct(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -10000, 10000)); return arrIn(rotate(a, r.int(0, a.length - 1))); },
    solve(inp) { return String(Math.min(...tokens(inp).arr())); },
    editorial: `Compare nums[mid] with nums[hi]. If nums[mid] > nums[hi], the drop (and the minimum) is right of mid: lo = mid + 1. Otherwise the minimum is at mid or to its left: hi = mid. When lo == hi it points at the minimum. O(log n).`,
  },
  {
    lc: "single-element-in-a-sorted-array", title: "Single Element in a Sorted Array", diff: "M", topics: ["Array", "Binary Search"],
    statement: `In the sorted array nums every value appears exactly twice, except one value that appears once. Find it.

Use O(log n) time and O(1) memory.`,
    reads: [["nums", "arr"]],
    output: "The value that appears once.",
    constraints: "1 ≤ n ≤ 3001, n is odd\n0 ≤ nums[i] ≤ 100000",
    examples: [
      { in: "9\n1 1 2 3 3 4 4 8 8", why: "Only 2 has no partner." },
      { in: "7\n3 3 7 7 10 11 11", why: "10 appears once." },
    ],
    tests: ["1\n5", "3\n1 2 2", "3\n1 1 2"],
    gen: (r, i) => { const v = sorted(r.distinct(i < 3 ? r.int(1, 5) : r.int(500, 1500), 0, 100000)); const s = r.int(0, v.length - 1); return arrIn(v.flatMap((x, k) => (k === s ? [x] : [x, x]))); },
    solve(inp) { const a = tokens(inp).arr(); for (let i = 0; i < a.length; i += 2) if (a[i] !== a[i + 1]) return String(a[i]); return null; },
    editorial: `Before the single element, pairs start at even indices (nums[2k] == nums[2k + 1]); after it they start at odd indices. Binary search on even indices: take mid, make it even (mid -= mid % 2), and if nums[mid] == nums[mid + 1] the single element is to the right (lo = mid + 2), else it is at mid or to the left (hi = mid). O(log n).`,
  },
  {
    lc: "sqrtx", title: "Sqrt(x)", diff: "E", topics: ["Math", "Binary Search"],
    statement: `Given a non-negative integer x, print the square root of x rounded down to an integer. Do not use a built-in square root or power function.`,
    reads: [["x", "int"]],
    output: "⌊√x⌋.",
    constraints: "0 ≤ x ≤ 2147483647",
    examples: [
      { in: "4", why: "√4 = 2." },
      { in: "8", why: "√8 ≈ 2.83, rounded down to 2." },
    ],
    tests: ["0", "1", "2147483647", "2147395600", "2147395599"],
    gen: (r) => String(r.int(2, 2147483647)),
    solve(inp) { const x = BigInt(tokens(inp).int()); let lo = 0n, hi = x + 1n; while (lo + 1n < hi) { const m = (lo + hi) / 2n; if (m * m <= x) lo = m; else hi = m; } return String(lo); },
    editorial: `Binary search the answer: the largest m with m · m ≤ x. Search m in [0, x] and use 64-bit arithmetic for m · m (or compare m ≤ x / m). O(log x). Newton's method also works.`,
  },
  {
    lc: "find-the-smallest-divisor-given-a-threshold", title: "Find the Smallest Divisor Given a Threshold", diff: "M", topics: ["Array", "Binary Search"],
    statement: `Choose a positive integer divisor d. Divide every element of nums by d, rounding each result up (7 / 3 becomes 3), and add the results.

Find the smallest d for which this sum is at most threshold. The input guarantees that such a d exists.`,
    reads: [["nums", "arr"], ["threshold", "int"]],
    output: "The smallest valid divisor.",
    constraints: "1 ≤ n ≤ 2000\n1 ≤ nums[i] ≤ 1000000\nn ≤ threshold ≤ 1000000",
    examples: [
      { in: "4\n1 2 5 9\n6", why: "With d = 5 the sum is 1 + 1 + 1 + 2 = 5 ≤ 6; with d = 4 it is 1 + 1 + 2 + 3 = 7." },
      { in: "5\n44 22 33 11 1\n5", why: "Only d = 44 makes every result 1." },
    ],
    tests: ["1\n1\n1", "1\n1000000\n1", "3\n7 7 7\n1000000"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(500, 2000); return `${arrIn(r.arr(n, 1, 1000000))}\n${r.int(n, i % 2 ? n * 3 : 1000000)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const th = t.int(); return String(firstTrue(1, 1000000, (d) => a.reduce((s, x) => s + Math.ceil(x / d), 0) <= th)); },
    editorial: `The sum only gets smaller as d grows, so binary search d between 1 and max(nums): for a candidate d compute the sum of ceil(x / d) = (x + d - 1) / d; if it is within threshold try smaller d, else larger. O(n log(max)).`,
  },
  {
    lc: "koko-eating-bananas", title: "Koko Eating Bananas", diff: "M", topics: ["Array", "Binary Search"],
    statement: `There are n piles of bananas; pile i has piles[i] bananas. Koko picks an eating speed of k bananas per hour. Every hour she chooses one pile and eats k bananas from it, or the whole pile if it has fewer than k; she does not move to another pile within the same hour.

Find the smallest speed k that lets her finish all piles within h hours. h is at least n.`,
    reads: [["piles", "arr"], ["h", "int"]],
    output: "The minimum integer speed k.",
    constraints: "1 ≤ n ≤ 2000\n1 ≤ piles[i] ≤ 1000000000\nn ≤ h ≤ 1000000000",
    examples: [
      { in: "4\n3 6 7 11\n8", why: "At speed 4 she needs 1 + 2 + 2 + 3 = 8 hours; at speed 3 she needs 10." },
      { in: "5\n30 11 23 4 20\n5", why: "One hour per pile: she must eat the largest pile, 30, in one hour." },
    ],
    tests: ["1\n1\n1", "1\n1000000000\n2", "2\n1000000000 1000000000\n1000000000"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(500, 2000); return `${arrIn(r.arr(n, 1, i % 2 ? 1000 : 1000000000))}\n${r.int(n, n * r.int(1, 50))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const h = t.int(); return String(firstTrue(1, 1000000000, (k) => a.reduce((s, x) => s + Math.ceil(x / k), 0) <= h)); },
    editorial: `The hours needed at speed k are the sum of ceil(piles[i] / k), which never increases as k grows. Binary search k in [1, max(piles)] for the smallest k whose hours are ≤ h. The hour total can exceed 32 bits, so add in 64 bits. O(n log(max)).`,
  },
  {
    lc: "minimum-number-of-days-to-make-m-bouquets", title: "Minimum Number of Days to Make m Bouquets", diff: "M", topics: ["Array", "Binary Search"],
    statement: `A garden has n flowers in a row; flower i blooms on day bloomDay[i]. A bouquet takes k flowers that are next to each other in the row, all already bloomed. Each flower can be used in one bouquet only.

Find the smallest number of days you must wait to make m bouquets, or print -1 if that is impossible.`,
    reads: [["bloomDay", "arr"], ["m", "int"], ["k", "int"]],
    output: "The minimum number of days, or -1.",
    constraints: "1 ≤ n ≤ 2000\n1 ≤ bloomDay[i] ≤ 1000000000\n1 ≤ m ≤ 1000000, 1 ≤ k ≤ n",
    examples: [
      { in: "5\n1 10 3 10 2\n3\n1", why: "On day 3 flowers 1, 3 and 5 have bloomed: three bouquets of one flower." },
      { in: "5\n1 10 3 10 2\n3\n2", why: "Six flowers are needed but there are only five." },
    ],
    tests: ["7\n7 7 7 7 12 7 7\n2\n3", "1\n5\n1\n1", "3\n1 2 3\n1\n3"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(500, 2000); const k = r.int(1, Math.max(1, Math.floor(n / 4))); return `${arrIn(r.arr(n, 1, i % 2 ? 50 : 1000000000))}\n${r.int(1, Math.floor(n / k) + (r.bool(0.2) ? 2 : 0))}\n${k}`; },
    solve(inp) {
      const t = tokens(inp); const a = t.arr(); const m = t.int(), k = t.int();
      if (m * k > a.length) return "-1";
      const can = (d) => { let b = 0, run = 0; for (const x of a) { if (x <= d) { run++; if (run === k) { b++; run = 0; } } else run = 0; } return b >= m; };
      return String(firstTrue(1, 1000000000, can));
    },
    editorial: `If m · k > n it is impossible. Otherwise, the more days pass the more bouquets you can make, so binary search the day d. For a given d count bouquets greedily: walk the row, extend a run of bloomed flowers (bloomDay ≤ d), and every time the run reaches k count a bouquet and restart the run. O(n log(max day)).`,
  },
  {
    lc: "capacity-to-ship-packages-within-d-days", title: "Capacity To Ship Packages Within D Days", diff: "M", topics: ["Array", "Binary Search"],
    statement: `Packages must be shipped in the given order. Each day the ship is loaded with the next packages in line as long as their total weight stays within its capacity.

Find the smallest capacity that ships all packages within days days.`,
    reads: [["weights", "arr"], ["days", "int"]],
    output: "The least ship capacity.",
    constraints: "1 ≤ days ≤ n ≤ 2000\n1 ≤ weights[i] ≤ 500",
    examples: [
      { in: "10\n1 2 3 4 5 6 7 8 9 10\n5", why: "With 15: [1..5], [6, 7], [8], [9], [10]." },
      { in: "6\n3 2 2 4 1 4\n3", why: "With 6: [3, 2], [2, 4], [1, 4]." },
    ],
    tests: ["1\n500\n1", "4\n1 2 3 1\n4", "3\n5 5 5\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(500, 2000); return `${arrIn(r.arr(n, 1, 500))}\n${r.int(1, n)}`; },
    solve(inp) {
      const t = tokens(inp); const w = t.arr(); const d = t.int();
      const days = (c) => { let used = 1, load = 0; for (const x of w) { if (load + x > c) { used++; load = 0; } load += x; } return used; };
      return String(firstTrue(Math.max(...w), w.reduce((s, x) => s + x, 0), (c) => days(c) <= d));
    },
    editorial: `The capacity is at least the heaviest package and at most the total weight. For a capacity c, simulate greedily (load until the next package would not fit, then start a new day) to get the days needed; that number only falls as c grows. Binary search the smallest c that needs ≤ days days. O(n log(sum)).`,
  },
  {
    lc: "kth-missing-positive-number", title: "Kth Missing Positive Number", diff: "E", topics: ["Array", "Binary Search"],
    statement: `arr is a strictly increasing array of positive integers. Count the positive integers that are not in arr: 1, 2, 3, … skipping those in arr. Print the k-th of them.

There is a solution in O(log n).`,
    reads: [["arr", "arr"], ["k", "int"]],
    output: "The k-th missing positive integer.",
    constraints: "1 ≤ n ≤ 3000\n1 ≤ arr[i] ≤ 100000\n1 ≤ k ≤ 100000",
    examples: [
      { in: "5\n2 3 4 7 11\n5", why: "The missing numbers are 1, 5, 6, 8, 9, 10, …; the fifth is 9." },
      { in: "4\n1 2 3 4\n2", why: "Missing: 5, 6, …; the second is 6." },
    ],
    tests: ["1\n1\n1", "1\n100000\n100000", "3\n5 6 7\n4"],
    gen: (r, i) => `${arrIn(sorted(r.distinct(i < 3 ? r.int(1, 8) : r.int(1000, 3000), 1, i < 3 ? 15 : 10000)))}\n${r.int(1, i % 2 ? 50 : 100000)}`,
    solve(inp) { const t = tokens(inp); const a = t.arr(); let k = t.int(); for (const x of a) { if (x <= k) k++; else break; } return String(k); },
    editorial: `Before position i, arr[i] - (i + 1) numbers are missing. That count never decreases, so binary search the first i where it reaches k. The answer is k + i (the k-th missing number is shifted right by the i array elements below it). O(log n).`,
  },
  {
    lc: "split-array-largest-sum", title: "Split Array Largest Sum", diff: "H", topics: ["Array", "Binary Search", "Dynamic Programming"],
    statement: `Split nums into k non-empty contiguous parts. The cost of a split is the largest sum among its parts.

Find the smallest possible cost.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The minimum possible largest part sum.",
    constraints: "1 ≤ k ≤ n ≤ 1000\n0 ≤ nums[i] ≤ 1000000",
    examples: [
      { in: "5\n7 2 5 10 8\n2", why: "[7, 2, 5] and [10, 8]: sums 14 and 18." },
      { in: "5\n1 2 3 4 5\n2", why: "[1, 2, 3] and [4, 5]: sums 6 and 9." },
    ],
    tests: ["1\n0\n1", "3\n1 4 4\n3", "4\n1000000 1000000 1000000 1000000\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(300, 1000); return `${arrIn(r.arr(n, 0, 1000000))}\n${r.int(1, Math.min(n, 50))}`; },
    solve(inp) {
      const t = tokens(inp); const a = t.arr(); const k = t.int();
      const parts = (c) => { let used = 1, s = 0; for (const x of a) { if (s + x > c) { used++; s = 0; } s += x; } return used; };
      return String(firstTrue(Math.max(...a), a.reduce((s, x) => s + x, 0), (c) => parts(c) <= k));
    },
    brute(inp) {
      const t = tokens(inp); const a = t.arr(); const k = t.int(); if (a.length > 60) return this.solve(inp);
      const n = a.length; const pre = [0]; for (const x of a) pre.push(pre[pre.length - 1] + x);
      let dp = pre.map((s) => s); // one part
      for (let p = 2; p <= k; p++) { const nd = Array(n + 1).fill(Infinity); for (let j = 1; j <= n; j++) for (let i = p - 1; i < j; i++) nd[j] = Math.min(nd[j], Math.max(dp[i], pre[j] - pre[i])); dp = nd; }
      return String(dp[n]);
    },
    editorial: `Binary search the answer. For a candidate cost c (at least max(nums), at most the total), split greedily: keep adding elements to the current part until the next one would push the sum over c, then start a new part. If this needs ≤ k parts, c is achievable (extra parts can always be made by splitting further), so try smaller; otherwise larger. O(n log(sum)). A DP over (parts, prefix) also works but is slower.`,
  },
  {
    lc: "find-peak-element", title: "Find Peak Element", diff: "M", topics: ["Array", "Binary Search"],
    statement: `nums first strictly increases and then strictly decreases (one of the two parts may be empty). Imagine nums[-1] = nums[n] = -∞. A peak is an element greater than both its neighbours; this array has exactly one.

Print the index of the peak in O(log n) time.`,
    reads: [["nums", "arr"]],
    output: "The index of the peak.",
    constraints: "1 ≤ n ≤ 1500\n-1000000000 ≤ nums[i] ≤ 1000000000\nNo two adjacent elements are equal.",
    examples: [
      { in: "4\n1 2 3 1", why: "3 is larger than 2 and 1." },
      { in: "3\n5 4 1", why: "The increasing part is empty; 5 is the peak at index 0." },
    ],
    tests: ["1\n7", "2\n1 2", "2\n2 1", "5\n1 2 3 4 5"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(1, 8) : r.int(500, 1500); const p = r.int(0, n - 1);
      const up = sorted(r.distinct(p, -1000000000, 0)); const down = sorted(r.distinct(n - p - 1, -1000000000, 0)).reverse();
      return arrIn([...up, r.int(1, 1000000000), ...down]);
    },
    solve(inp) { const a = tokens(inp).arr(); for (let i = 0; i < a.length; i++) if ((i === 0 || a[i] > a[i - 1]) && (i === a.length - 1 || a[i] > a[i + 1])) return String(i); return null; },
    editorial: `Compare nums[mid] with nums[mid + 1]. If nums[mid] < nums[mid + 1] you are on the rising part, so the peak is to the right: lo = mid + 1. Otherwise the peak is at mid or to its left: hi = mid. When lo == hi you are at the peak. The same rule finds some peak in any array with distinct neighbours. O(log n).`,
  },
  {
    lc: "median-of-two-sorted-arrays", title: "Median of Two Sorted Arrays", diff: "H", topics: ["Array", "Binary Search", "Divide and Conquer"],
    statement: `Given two sorted arrays a and b, find the median of all their elements together. With an even total count, the median is the average of the two middle values.

The intended solution runs in O(log(m + n)).`,
    reads: [["a", "arr"], ["b", "arr"]],
    output: "The median with exactly one digit after the decimal point (for example 2.0 or 2.5).",
    constraints: "0 ≤ len(a), len(b) ≤ 1500, 1 ≤ len(a) + len(b)\n-1000000 ≤ values ≤ 1000000\nBoth arrays are sorted.",
    examples: [
      { in: "2\n1 3\n1\n2", why: "Together: 1 2 3, median 2." },
      { in: "2\n1 2\n2\n3 4", why: "Together: 1 2 3 4, median (2 + 3) / 2 = 2.5." },
    ],
    tests: ["0\n\n1\n-7", "1\n5\n0\n", "2\n-1 -1\n2\n-1 -1", "1\n1\n1\n2"],
    gen: (r, i) => { const s = (n) => sorted(r.arr(n, -1000000, 1000000)); return `${arrIn(s(i < 3 ? r.int(0, 6) : r.int(0, 1500)))}\n${arrIn(s(i < 3 ? r.int(1, 6) : r.int(1, 1500)))}`; },
    solve(inp) {
      const t = tokens(inp); const all = sorted(t.arr().concat(t.arr())); const n = all.length;
      const twice = n % 2 ? 2 * all[(n - 1) / 2] : all[n / 2 - 1] + all[n / 2];
      return (twice / 2).toFixed(1);
    },
    editorial: `Binary search a cut in the shorter array a: take i elements from a and j = (m + n + 1) / 2 - i from b for the left half. The cut is right when a[i - 1] ≤ b[j] and b[j - 1] ≤ a[i] (use -∞ / +∞ beyond the ends). If a[i - 1] > b[j], move the cut in a left; otherwise right. Then the median is max(left side) for an odd total, or the average of max(left) and min(right). O(log min(m, n)).

Printing: the median is a whole number or ends in .5, so print it with one decimal.`,
  },
  {
    lc: "search-a-2d-matrix", title: "Search a 2D Matrix", diff: "M", topics: ["Array", "Binary Search", "Matrix"],
    statement: `In this r × c matrix every row is sorted in increasing order, and the first number of each row is greater than the last number of the row above. Decide whether target is in the matrix, in O(log(r · c)) time.`,
    reads: [["matrix", "matrix"], ["target", "int"]],
    output: "true or false.",
    constraints: "1 ≤ r, c ≤ 40\n-10000 ≤ matrix[i][j], target ≤ 10000",
    examples: [
      { in: "3 4\n1 3 5 7\n10 11 16 20\n23 30 34 60\n3", why: "3 is in the first row." },
      { in: "3 4\n1 3 5 7\n10 11 16 20\n23 30 34 60\n13", why: "13 would be in the second row, but it is not there." },
    ],
    tests: ["1 1\n1\n1", "1 1\n1\n2", "2 1\n1\n3\n3"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 4) : r.int(10, 40), C = i < 3 ? r.int(1, 4) : r.int(10, 40); const v = sorted(r.distinct(R * C, -10000, 10000)); const m = Array.from({ length: R }, (_, k) => v.slice(k * C, k * C + C)); return `${matIn(m)}\n${r.bool(0.5) ? r.pick(v) : r.int(-10000, 10000)}`; },
    solve(inp) { const t = tokens(inp); const R = t.int(), C = t.int(); const v = t.ints(R * C); return bool(v.includes(t.int())); },
    editorial: `Read the matrix row by row and it is one sorted list of r · c numbers. Binary search over indices 0 … r·c - 1, mapping index k to matrix[k / c][k % c]. O(log(r · c)).`,
  },
  {
    lc: "search-a-2d-matrix-ii", title: "Search a 2D Matrix II", diff: "M", topics: ["Array", "Binary Search", "Matrix", "Divide and Conquer"],
    statement: `In this r × c matrix every row is sorted from left to right and every column is sorted from top to bottom (rows may overlap in value). Decide whether target is in the matrix.

Aim for O(r + c).`,
    reads: [["matrix", "matrix"], ["target", "int"]],
    output: "true or false.",
    constraints: "1 ≤ r, c ≤ 40\n-100000 ≤ matrix[i][j], target ≤ 100000",
    examples: [
      { in: "5 5\n1 4 7 11 15\n2 5 8 12 19\n3 6 9 16 22\n10 13 14 17 24\n18 21 23 26 30\n5", why: "5 is in row 1." },
      { in: "5 5\n1 4 7 11 15\n2 5 8 12 19\n3 6 9 16 22\n10 13 14 17 24\n18 21 23 26 30\n20", why: "20 is not in the matrix." },
    ],
    tests: ["1 1\n-5\n-5", "1 2\n1 1\n2", "2 2\n1 3\n2 4\n3"],
    gen: (r, i) => {
      const R = i < 3 ? r.int(1, 4) : r.int(10, 40), C = i < 3 ? r.int(1, 4) : r.int(10, 40);
      const m = Array.from({ length: R }, () => Array(C).fill(0));
      for (let a = 0; a < R; a++) for (let b = 0; b < C; b++) m[a][b] = Math.max(a ? m[a - 1][b] : -100000, b ? m[a][b - 1] : -100000) + r.int(0, 60);
      return `${matIn(m)}\n${r.bool(0.5) ? m[r.int(0, R - 1)][r.int(0, C - 1)] : r.int(-100000, -100000 + 60 * (R + C))}`;
    },
    solve(inp) { const t = tokens(inp); const R = t.int(), C = t.int(); const v = t.ints(R * C); return bool(v.includes(t.int())); },
    editorial: `Start at the top-right corner. If the value equals target, done. If it is larger than target, the whole column below is larger too, so move left. If it is smaller, the whole row to the left is smaller, so move down. Each step removes a row or a column: at most r + c steps.`,
  },
  {
    lc: "find-a-peak-element-ii", title: "Find a Peak Element II", diff: "M", topics: ["Array", "Binary Search", "Matrix"],
    statement: `In a grid, a peak is a cell strictly greater than each of its up to four neighbours (left, right, up, down); cells outside the grid count as -1. No two neighbouring cells are equal.

The grids in this problem have exactly one peak. Print its row and column. Aim for O(r log c) or O(c log r) instead of checking every cell.`,
    reads: [["mat", "matrix"]],
    output: "The row and the column of the peak, separated by a space.",
    constraints: "1 ≤ r, c ≤ 40\n1 ≤ mat[i][j] ≤ 100000\nNeighbouring cells differ, and there is exactly one peak.",
    examples: [
      { in: "2 2\n1 4\n3 2", why: "4 is bigger than 1 and 2." },
      { in: "3 3\n10 20 15\n21 30 14\n7 16 12", why: "30 is bigger than 20, 21, 14 and 16." },
    ],
    tests: ["1 1\n5", "1 3\n1 2 1", "3 1\n3\n2\n1"],
    gen: (r, i) => {
      const R = i < 3 ? r.int(1, 5) : r.int(10, 40), C = i < 3 ? r.int(1, 5) : r.int(10, 40);
      const pr = r.int(0, R - 1), pc = r.int(0, C - 1);
      return matIn(Array.from({ length: R }, (_, a) => Array.from({ length: C }, (_, b) => 100000 - (Math.abs(a - pr) + Math.abs(b - pc)) * 1000 - r.int(0, 999))));
    },
    solve(inp) {
      const t = tokens(inp); const R = t.int(), C = t.int(); const m = Array.from({ length: R }, () => t.ints(C)); const g = (a, b) => (a < 0 || b < 0 || a >= R || b >= C ? -1 : m[a][b]);
      for (let a = 0; a < R; a++) for (let b = 0; b < C; b++) if (m[a][b] > g(a - 1, b) && m[a][b] > g(a + 1, b) && m[a][b] > g(a, b - 1) && m[a][b] > g(a, b + 1)) return `${a} ${b}`;
      return null;
    },
    editorial: `Binary search over columns. For the middle column find the row of its largest value. That cell beats its up and down neighbours. If its left neighbour is bigger, a peak exists in the left half (climbing uphill from there can never cross back into this column), so search left; if the right neighbour is bigger, search right; otherwise it is the peak. O(r log c).`,
  },
  {
    lc: "remove-outermost-parentheses", title: "Remove Outermost Parentheses", diff: "E", topics: ["String", "Stack"],
    statement: `s is a valid parentheses string. It splits uniquely into primitive parts: non-empty valid strings that cannot be split further, such as "(()())" or "()".

Remove the outermost pair of parentheses of every primitive part and print what remains (possibly nothing).`,
    reads: [["s", "word"]],
    output: "s with the outer parentheses of each primitive part removed. Print an empty line if nothing remains.",
    constraints: "2 ≤ |s| ≤ 10000\ns is a valid parentheses string.",
    allowEmpty: true,
    examples: [
      { in: "(()())(())", why: "Parts (()()) and (()) become ()() and ()." },
      { in: "()()", why: "Both parts are just (), so nothing remains." },
    ],
    tests: ["(())", "((()))(())()", "(()(()))"],
    gen: (r, i) => { let s = "", open = 0; const n = i < 3 ? r.int(2, 12) : r.int(2000, 10000); for (let k = 0; k < n; k++) { if (open && (r.bool(0.5) || open > n - k)) { s += ")"; open--; } else { s += "("; open++; } } return s + ")".repeat(open); },
    solve(inp) { let d = 0, out = ""; for (const ch of inp.trim()) { if (ch === "(") { if (d) out += ch; d++; } else { d--; if (d) out += ch; } } return out; },
    editorial: `Track the depth. For "(": append it only if the depth before it is above 0, then increase the depth. For ")": decrease the depth first and append it only if the depth is still above 0. The characters that move the depth between 0 and 1 are exactly the outer ones. O(n).`,
  },
  {
    lc: "maximum-nesting-depth-of-the-parentheses", title: "Maximum Nesting Depth of the Parentheses", diff: "E", topics: ["String", "Stack"],
    statement: `s is a valid expression with digits, the operators + - * / and parentheses. Its nesting depth is the largest number of parentheses that are open at the same time.

Print the nesting depth.`,
    reads: [["s", "word"]],
    output: "The maximum nesting depth.",
    constraints: "1 ≤ |s| ≤ 10000\nThe parentheses in s are balanced.",
    examples: [
      { in: "(1+(2*3)+((8)/4))+1", why: "8 is inside three pairs." },
      { in: "1+(2*3)/(2-1)", why: "No pair is inside another." },
    ],
    tests: ["1", "(((5)))", "()()"],
    gen: (r, i) => { let s = "", open = 0; const n = i < 3 ? r.int(1, 15) : r.int(2000, 9000); for (let k = 0; k < n; k++) { const c = r.int(0, 3); if (c === 0) { s += "("; open++; } else if (c === 1 && open) { s += ")"; open--; } else s += r.pick("123456789+-*/".split("")); } return s + ")".repeat(open); },
    solve(inp) { let d = 0, best = 0; for (const ch of inp.trim()) { if (ch === "(") best = Math.max(best, ++d); else if (ch === ")") d--; } return String(best); },
    editorial: `Walk the string with a counter: +1 on "(", -1 on ")", ignore everything else. The answer is the largest value the counter reaches. O(n), no stack needed.`,
  },
  {
    lc: "roman-to-integer", title: "Roman to Integer", diff: "E", topics: ["String", "Math", "Hash Table"],
    statement: `Roman numerals use I = 1, V = 5, X = 10, L = 50, C = 100, D = 500, M = 1000. Symbols are written from largest to smallest and added, except for six subtractive pairs: IV = 4, IX = 9, XL = 40, XC = 90, CD = 400, CM = 900.

Convert a valid Roman numeral to an integer.`,
    reads: [["s", "word"]],
    output: "The value of s.",
    constraints: "1 ≤ |s| ≤ 15\ns is a valid Roman numeral between 1 and 3999.",
    examples: [
      { in: "LVIII", why: "L + V + III = 50 + 5 + 3." },
      { in: "MCMXCIV", why: "M + CM + XC + IV = 1000 + 900 + 90 + 4." },
    ],
    tests: ["I", "MMMCMXCIX", "XLIX", "CDXLIV"],
    gen: (r) => { let n = r.int(1, 3999); const v = [[1000, "M"], [900, "CM"], [500, "D"], [400, "CD"], [100, "C"], [90, "XC"], [50, "L"], [40, "XL"], [10, "X"], [9, "IX"], [5, "V"], [4, "IV"], [1, "I"]]; let s = ""; for (const [x, sym] of v) while (n >= x) { s += sym; n -= x; } return s; },
    solve(inp) { const v = { I: 1, V: 5, X: 10, L: 50, C: 100, D: 500, M: 1000 }; const s = inp.trim(); let t = 0; for (let i = 0; i < s.length; i++) t += v[s[i]] < (v[s[i + 1]] || 0) ? -v[s[i]] : v[s[i]]; return String(t); },
    editorial: `Go from left to right. If a symbol is smaller than the symbol after it, it is part of a subtractive pair, so subtract its value; otherwise add it. O(n).`,
  },
  {
    lc: "string-to-integer-atoi", title: "String to Integer (atoi)", diff: "M", topics: ["String"],
    statement: `Convert a line of text to a 32-bit signed integer the way a classic atoi function does:
1. Skip leading spaces.
2. Read an optional sign, '+' or '-'.
3. Read digits until a non-digit character or the end of the line. Leading zeros are fine. If there are no digits the result is 0.
4. If the number is outside the range -2147483648 to 2147483647, clamp it to the nearest end of the range.

Everything after the digits is ignored.`,
    reads: [["s", "str"]],
    output: "The resulting integer.",
    constraints: "0 ≤ |s| ≤ 200\ns has English letters, digits, spaces and the characters + - .",
    examples: [
      { in: "   -042", why: "Skip the spaces, read -, then 042: -42." },
      { in: "1337c0d3", why: "Reading stops at c." },
    ],
    tests: ["0-1", "words and 987", "-91283472332", "+-12", "  +0 123", "2147483648", "-2147483649", "00000000000000000000123"],
    gen: (r) => " ".repeat(r.int(0, 3)) + r.pick(["", "+", "-", ""]) + r.str(r.int(0, 15), "0123456789") + r.str(r.int(0, 4), "ab .-+0"),
    solve(inp) {
      const s = lines(inp)[0]; let i = 0; while (s[i] === " ") i++;
      let sign = 1n; if (s[i] === "+" || s[i] === "-") { if (s[i] === "-") sign = -1n; i++; }
      let v = 0n; while (i < s.length && s[i] >= "0" && s[i] <= "9") { v = v * 10n + BigInt(s[i]); if (v > 2147483648n) v = 2147483648n; i++; }
      v *= sign; if (v > 2147483647n) v = 2147483647n; if (v < -2147483648n) v = -2147483648n; return String(v);
    },
    editorial: `Follow the steps with an index. While reading digits, check for overflow before multiplying: if result > 214748364, or result == 214748364 and the next digit is greater than 7 (8 for a negative number), return the clamped value right away. This avoids needing more than 32 bits. O(n).`,
  },
  {
    lc: "longest-palindromic-substring", title: "Longest Palindromic Substring", diff: "M", topics: ["String", "Dynamic Programming", "Two Pointers"],
    statement: `Find the longest contiguous substring of s that reads the same forwards and backwards.

If several substrings have that length, print the one that starts first.`,
    reads: [["s", "word"]],
    output: "The longest palindromic substring.",
    constraints: "1 ≤ |s| ≤ 2000\ns has lower-case English letters and digits.",
    examples: [
      { in: "babad", why: "bab and aba both have length 3; bab starts first." },
      { in: "cbbd", why: "bb is the only palindrome longer than one character." },
    ],
    tests: ["a", "ac", "aaaa", "abacdfgdcaba", "forgeeksskeegfor"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 12) : r.int(1000, 2000), i % 2 ? "ab" : "abc"),
    solve(inp) {
      const s = inp.trim(); let bs = 0, bl = 1;
      for (let c = 0; c < s.length; c++) for (const [l0, r0] of [[c, c], [c, c + 1]]) { let l = l0, r = r0; while (l >= 0 && r < s.length && s[l] === s[r]) { l--; r++; } const len = r - l - 1; if (len > bl || (len === bl && l + 1 < bs)) { bl = len; bs = l + 1; } }
      return s.slice(bs, bs + bl);
    },
    brute(inp) { const s = inp.trim(); if (s.length > 150) return this.solve(inp); for (let len = s.length; len > 0; len--) for (let i = 0; i + len <= s.length; i++) { const t = s.slice(i, i + len); if (t === t.split("").reverse().join("")) return t; } return null; },
    editorial: `Expand around centres. Every palindrome has a centre: a character (odd length) or the gap between two characters (even length). For each of the 2n - 1 centres, expand outwards while the characters match and remember the longest result; on ties keep the earlier start. O(n²) time, O(1) memory. (Manacher's algorithm does it in O(n).)`,
  },
  {
    lc: "sum-of-beauty-of-all-substrings", title: "Sum of Beauty of All Substrings", diff: "M", topics: ["String", "Hash Table", "Counting"],
    statement: `The beauty of a string is the difference between the count of its most frequent character and the count of its least frequent character (only characters that occur count). "abaacc" has beauty 3 - 1 = 2.

Print the sum of the beauties of all substrings of s.`,
    reads: [["s", "word"]],
    output: "The sum of beauties of all substrings.",
    constraints: "1 ≤ |s| ≤ 500\ns has lower-case English letters.",
    examples: [
      { in: "aabcb", why: "aab, aabc, aabcb, abcb and bcb each have beauty 1." },
      { in: "aabcbaa", why: "The total over all substrings is 17." },
    ],
    tests: ["a", "zz", "abc"],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 10) : r.int(200, 500), i % 2 ? "ab" : "abcde"),
    solve(inp) {
      const s = inp.trim(); let total = 0;
      for (let i = 0; i < s.length; i++) { const c = new Array(26).fill(0); for (let j = i; j < s.length; j++) { c[s.charCodeAt(j) - 97]++; let mx = 0, mn = Infinity; for (const x of c) if (x) { mx = Math.max(mx, x); mn = Math.min(mn, x); } total += mx - mn; } }
      return String(total);
    },
    editorial: `Fix the start i and extend the end j one character at a time, updating 26 counters. After each extension scan the counters for the largest and the smallest non-zero count and add their difference. O(26 · n²), fine for n ≤ 500.`,
  },
];
