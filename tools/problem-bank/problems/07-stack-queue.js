"use strict";
const { tokens, lines, arrIn, gridIn, bool, join } = require("../lib");

const MOD = 1000000007n;
const OPS_INPUT = (list) => `A line with q, the number of operations. Then q lines, one operation each: ${list}`;

/** Operations as [name, ...ints]. */
function readOps(inp) { const L = lines(inp).map((l) => l.trim()).filter(Boolean); const q = Number(L[0]); return L.slice(1, 1 + q).map((l) => { const [op, ...a] = l.split(/\s+/); return [op, ...a.map(Number)]; }); }
const opsIn = (ops) => `${ops.length}\n${ops.map((o) => o.join(" ")).join("\n")}`;

/** Random valid operation list for a stack- or queue-like structure. */
function stackOps(r, n, names) {
  const ops = []; let size = 0;
  for (let i = 0; i < n; i++) {
    const c = r.int(0, 9);
    if (size === 0 || c < 4) { ops.push([names.push, r.int(1, 1000)]); size++; } else if (c < 6) { ops.push([names.pop]); size--; } else if (c < 8) ops.push([names.top]); else ops.push([names.extra ?? "empty"]);
  }
  return ops;
}

function prevNextSmaller(a, strictLeft) {
  const n = a.length, left = Array(n), right = Array(n), st = [];
  for (let i = 0; i < n; i++) { while (st.length && (strictLeft ? a[st[st.length - 1]] > a[i] : a[st[st.length - 1]] >= a[i])) st.pop(); left[i] = st.length ? st[st.length - 1] : -1; st.push(i); }
  st.length = 0;
  for (let i = n - 1; i >= 0; i--) { while (st.length && (strictLeft ? a[st[st.length - 1]] >= a[i] : a[st[st.length - 1]] > a[i])) st.pop(); right[i] = st.length ? st[st.length - 1] : n; st.push(i); }
  return [left, right];
}
function sumOfMins(a) { const [l, r] = prevNextSmaller(a, true); let s = 0n; for (let i = 0; i < a.length; i++) s += BigInt(a[i]) * BigInt(i - l[i]) * BigInt(r[i] - i); return s; }
function histogram(h) { const st = []; let best = 0; for (let i = 0; i <= h.length; i++) { const x = i === h.length ? 0 : h[i]; while (st.length && h[st[st.length - 1]] >= x) { const top = h[st.pop()]; const w = st.length ? i - st[st.length - 1] - 1 : i; best = Math.max(best, top * w); } st.push(i); } return best; }

module.exports = [
  {
    lc: "implement-stack-using-queues", title: "Implement Stack using Queues", diff: "E", topics: ["Stack", "Queue", "Design"],
    statement: `Build a last-in-first-out stack using only queue operations (add to the back, remove from the front, look at the front, size, is empty). Your stack supports:
- push x: put x on top,
- pop: remove the top element and print it,
- top: print the top element,
- empty: print true if the stack is empty, otherwise false.

pop and top are only called when the stack is not empty.`,
    input: OPS_INPUT("push x, pop, top or empty."),
    reads: null,
    output: "One line for every pop, top and empty operation, in order.",
    constraints: "1 ≤ q ≤ 2000\n1 ≤ x ≤ 1000",
    examples: [
      { in: "5\npush 1\npush 2\ntop\npop\nempty", why: "top shows 2, pop removes 2, and 1 is still there." },
      { in: "3\npush 7\npop\nempty", why: "After popping 7 the stack is empty." },
    ],
    tests: ["1\nempty", "4\npush 5\npush 5\npop\ntop"],
    gen: (r, i) => opsIn(stackOps(r, i < 3 ? r.int(3, 10) : r.int(500, 2000), { push: "push", pop: "pop", top: "top" })),
    solve(inp) { const st = []; const out = []; for (const [op, x] of readOps(inp)) { if (op === "push") st.push(x); else if (op === "pop") out.push(st.pop()); else if (op === "top") out.push(st[st.length - 1]); else out.push(bool(!st.length)); } return out.join("\n"); },
    editorial: `With one queue: on push, add x to the back, then rotate the queue by removing and re-adding the other size - 1 elements, so x ends up at the front. Now the front of the queue is always the top of the stack: pop and top are plain queue operations. push is O(n), the rest O(1). (With two queues you can instead make pop O(n).)`,
  },
  {
    lc: "implement-queue-using-stacks", title: "Implement Queue using Stacks", diff: "E", topics: ["Stack", "Queue", "Design"],
    statement: `Build a first-in-first-out queue using only stack operations (push to top, pop from top, look at top, size, is empty). Your queue supports:
- push x: add x at the back,
- pop: remove the front element and print it,
- peek: print the front element,
- empty: print true or false.

pop and peek are only called when the queue is not empty. Aim for amortised O(1) per operation.`,
    input: OPS_INPUT("push x, pop, peek or empty."),
    reads: null,
    output: "One line for every pop, peek and empty operation.",
    constraints: "1 ≤ q ≤ 2000\n1 ≤ x ≤ 1000",
    examples: [
      { in: "5\npush 1\npush 2\npeek\npop\nempty", why: "1 came first, so peek and pop give 1." },
      { in: "4\npush 3\npush 4\npop\npop", why: "3 then 4." },
    ],
    tests: ["1\nempty", "6\npush 1\npop\npush 2\npush 3\npop\npeek"],
    gen: (r, i) => opsIn(stackOps(r, i < 3 ? r.int(3, 10) : r.int(500, 2000), { push: "push", pop: "pop", top: "peek" })),
    solve(inp) { const q = []; let h = 0; const out = []; for (const [op, x] of readOps(inp)) { if (op === "push") q.push(x); else if (op === "pop") out.push(q[h++]); else if (op === "peek") out.push(q[h]); else out.push(bool(h === q.length)); } return out.join("\n"); },
    editorial: `Use an in-stack and an out-stack. push goes onto the in-stack. For pop and peek, if the out-stack is empty, move everything from the in-stack to it (which reverses the order, putting the oldest element on top), then use its top. Every element moves at most once, so each operation is amortised O(1).`,
  },
  {
    lc: "valid-parentheses", title: "Valid Parentheses", diff: "E", topics: ["String", "Stack"],
    statement: `s contains only the characters ( ) [ ] { }. It is valid if every opening bracket is closed by a bracket of the same type, and brackets close in the reverse order in which they were opened.

Decide whether s is valid.`,
    reads: [["s", "word"]],
    output: "true or false.",
    constraints: "1 ≤ |s| ≤ 10000",
    examples: [
      { in: "()[]{}", why: "Three closed pairs." },
      { in: "([)]", why: "] closes while ( is still the most recent open bracket." },
    ],
    tests: ["(", "]", "{[]}", "(([]){})", "(]"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 6) : r.int(1000, 5000); let s = "", st = []; const pairs = { "(": ")", "[": "]", "{": "}" }; for (let k = 0; k < n; k++) { if (st.length && r.bool()) s += pairs[st.pop()]; else { const o = r.pick(["(", "[", "{"]); st.push(o); s += o; } } while (st.length) s += pairs[st.pop()]; if (r.bool(0.5)) { const j = r.int(0, s.length - 1); s = s.slice(0, j) + r.pick(["(", ")", "]", "}"]) + s.slice(j + 1); } return s; },
    solve(inp) { const st = []; const m = { ")": "(", "]": "[", "}": "{" }; for (const c of inp.trim()) { if (m[c]) { if (st.pop() !== m[c]) return "false"; } else st.push(c); } return bool(!st.length); },
    editorial: `Push every opening bracket on a stack. For a closing bracket, the stack must not be empty and its top must be the matching opening bracket; pop it. At the end the stack must be empty. O(n).`,
  },
  {
    lc: "next-greater-element-i", title: "Next Greater Element I", diff: "E", topics: ["Array", "Stack", "Monotonic Stack", "Hash Table"],
    statement: `nums2 has distinct values and nums1 is a subset of nums2. For every value x in nums1, find x in nums2 and print the first value to its right in nums2 that is greater than x, or -1 if there is none.`,
    reads: [["nums1", "arr"], ["nums2", "arr"]],
    output: "For each value of nums1, in order, its next greater value in nums2 (or -1).",
    constraints: "1 ≤ len(nums1) ≤ len(nums2) ≤ 2000\n0 ≤ values ≤ 100000\nnums2 has distinct values; nums1 is a subset of nums2.",
    examples: [
      { in: "3\n4 1 2\n4\n1 3 4 2", why: "4: nothing greater to its right. 1: 3. 2: nothing." },
      { in: "2\n2 4\n4\n1 2 3 4", why: "2 → 3, 4 → -1." },
    ],
    tests: ["1\n5\n1\n5", "3\n3 2 1\n3\n1 2 3"],
    gen: (r, i) => { const b = r.distinct(i < 3 ? r.int(1, 8) : r.int(500, 2000), 0, 100000); const a = r.shuffle(b).slice(0, r.int(1, b.length)); return `${arrIn(a)}\n${arrIn(b)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(), b = t.arr(); const nx = new Map(); const st = []; for (const x of b) { while (st.length && st[st.length - 1] < x) nx.set(st.pop(), x); st.push(x); } return join(a.map((x) => nx.get(x) ?? -1)); },
    editorial: `Compute the next greater value for every element of nums2 with a monotonic stack: walk nums2; while the stack top is smaller than the current value, that value is the top's next greater element (pop and record it in a hash map); then push the current value. Look up each value of nums1 in the map. O(len1 + len2).`,
  },
  {
    lc: "next-greater-element-ii", title: "Next Greater Element II", diff: "M", topics: ["Array", "Stack", "Monotonic Stack"],
    statement: `nums is circular: after the last element comes the first one again. For every element, print the first greater value you meet when walking forward (wrapping around), or -1 if no element is greater.`,
    reads: [["nums", "arr"]],
    output: "The next greater value of every element, in order.",
    constraints: "1 ≤ n ≤ 3000\n-1000000 ≤ nums[i] ≤ 1000000",
    examples: [
      { in: "3\n1 2 1", why: "1 → 2, 2 → nothing greater, the last 1 wraps around to 2." },
      { in: "5\n1 2 3 4 3", why: "The final 3 wraps around to 4." },
    ],
    tests: ["1\n5", "4\n5 5 5 5", "3\n3 2 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -1000000, i % 2 ? -999990 : 1000000)),
    solve(inp) { const a = tokens(inp).arr(); const n = a.length; const res = Array(n).fill(-1); const st = []; for (let i = 0; i < 2 * n; i++) { const x = a[i % n]; while (st.length && a[st[st.length - 1]] < x) res[st.pop()] = x; if (i < n) st.push(i); } return join(res); },
    editorial: `Walk the array twice (indices 0 … 2n - 1, using i mod n) with a monotonic stack of indices whose answer is still unknown. When the current value is greater than the value at the top index, it is that index's answer; pop. Push indices only during the first round. O(n).`,
  },
  {
    lc: "asteroid-collision", title: "Asteroid Collision", diff: "M", topics: ["Array", "Stack", "Simulation"],
    statement: `Asteroids move along a line. The absolute value of each number is its size and the sign its direction (positive: right, negative: left); all move at the same speed.

When two asteroids meet, the smaller one explodes; if they are the same size both explode. Asteroids moving in the same direction never meet. Print the asteroids that are left after all collisions, in order.`,
    reads: [["asteroids", "arr"]],
    output: "The remaining asteroids separated by spaces (an empty line if none remain).",
    constraints: "2 ≤ n ≤ 3000\n1 ≤ |asteroids[i]| ≤ 1000",
    allowEmpty: true,
    examples: [
      { in: "3\n5 10 -5", why: "10 and -5 collide; 10 survives. 5 and 10 never meet." },
      { in: "2\n8 -8", why: "Same size: both explode." },
    ],
    tests: ["3\n10 2 -5", "4\n-2 -1 1 2", "4\n1 -2 -2 -2"],
    gen: (r, i) => arrIn(Array.from({ length: i < 3 ? r.int(2, 8) : r.int(1000, 3000) }, () => r.int(1, i % 2 ? 5 : 1000) * (r.bool() ? 1 : -1))),
    solve(inp) { const st = []; for (const a of tokens(inp).arr()) { let alive = true; while (alive && a < 0 && st.length && st[st.length - 1] > 0) { const top = st[st.length - 1]; if (top < -a) st.pop(); else { if (top === -a) st.pop(); alive = false; } } if (alive) st.push(a); } return join(st); },
    editorial: `Use a stack of surviving asteroids. A left-moving asteroid can only hit right-moving ones on top of the stack: while the top is positive and smaller than |a|, pop it (it explodes); if the top has the same size, pop it and a explodes too; if it is bigger, a explodes. If a survives, push it. Each asteroid is pushed and popped at most once: O(n).`,
  },
  {
    lc: "sum-of-subarray-minimums", title: "Sum of Subarray Minimums", diff: "M", topics: ["Array", "Stack", "Monotonic Stack", "Dynamic Programming"],
    statement: `For every subarray of arr (contiguous and non-empty) take its minimum. Print the sum of all these minimums modulo 1000000007.`,
    reads: [["arr", "arr"]],
    output: "The sum modulo 1000000007.",
    constraints: "1 ≤ n ≤ 3000\n1 ≤ arr[i] ≤ 30000",
    examples: [
      { in: "4\n3 1 2 4", why: "Minimums of the ten subarrays: 3,1,2,4,1,1,2,1,1,1 → 17." },
      { in: "5\n11 81 94 43 3", why: "The total is 444." },
    ],
    tests: ["1\n7", "3\n2 2 2", "5\n1 2 3 4 5"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 3000), 1, i % 2 ? 5 : 30000)),
    solve(inp) { return String(sumOfMins(tokens(inp).arr()) % MOD); },
    brute(inp) { const a = tokens(inp).arr(); if (a.length > 300) return this.solve(inp); let s = 0n; for (let i = 0; i < a.length; i++) { let m = Infinity; for (let j = i; j < a.length; j++) { m = Math.min(m, a[j]); s += BigInt(m); } } return String(s % MOD); },
    editorial: `Count, for each element, how many subarrays have it as their minimum. With monotonic stacks find left[i], the number of positions you can extend to the left before meeting a strictly smaller value, and right[i], the same to the right before a smaller or equal value (strict on one side and non-strict on the other, so equal values are not counted twice). Element i is the minimum of left[i] · right[i] subarrays; add arr[i] · left[i] · right[i] modulo 10^9 + 7 using 64-bit products. O(n).`,
  },
  {
    lc: "sum-of-subarray-ranges", title: "Sum of Subarray Ranges", diff: "M", topics: ["Array", "Stack", "Monotonic Stack"],
    statement: `The range of a subarray is its largest element minus its smallest element. Print the sum of the ranges of all subarrays of nums. The answer fits in a signed 64-bit integer.`,
    reads: [["nums", "arr"]],
    output: "The sum of all subarray ranges.",
    constraints: "1 ≤ n ≤ 2000\n-1000000000 ≤ nums[i] ≤ 1000000000",
    examples: [
      { in: "3\n1 2 3", why: "Ranges: [1 2] → 1, [2 3] → 1, [1 2 3] → 2; single elements give 0. Total 4." },
      { in: "3\n1 3 3", why: "[1 3] → 2, [3 3] → 0, [1 3 3] → 2: total 4." },
    ],
    tests: ["1\n-5", "4\n4 -2 -3 4", "2\n-1000000000 1000000000"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(500, 1500), -1000000000, 1000000000)),
    solve(inp) { const a = tokens(inp).arr(); return String(-sumOfMins(a.map((x) => -x)) - sumOfMins(a)); },
    brute(inp) { const a = tokens(inp).arr(); if (a.length > 200) return this.solve(inp); let s = 0n; for (let i = 0; i < a.length; i++) { let lo = a[i], hi = a[i]; for (let j = i; j < a.length; j++) { lo = Math.min(lo, a[j]); hi = Math.max(hi, a[j]); s += BigInt(hi - lo); } } return String(s); },
    editorial: `The sum of ranges is the sum of subarray maximums minus the sum of subarray minimums. Compute each with the contribution technique of "Sum of Subarray Minimums" (monotonic stacks give, for every element, how many subarrays it is the minimum / maximum of). Use 64-bit integers. O(n). The O(n²) loop that extends each start also passes for n ≤ 2000.`,
  },
  {
    lc: "remove-k-digits", title: "Remove K Digits", diff: "M", topics: ["String", "Stack", "Greedy", "Monotonic Stack"],
    statement: `num is a non-negative integer written as a string of digits. Remove exactly k digits so that the number that remains is as small as possible.

Print the result without leading zeros; print 0 if nothing (or only zeros) remains.`,
    reads: [["num", "word"], ["k", "int"]],
    output: "The smallest possible number.",
    constraints: "1 ≤ k ≤ |num| ≤ 10000\nnum has no leading zeros, except the number 0 itself.",
    examples: [
      { in: "1432219\n3", why: "Remove 4, 3 and one 2: 1219." },
      { in: "10200\n1", why: "Remove the 1: 0200, which is 200." },
    ],
    tests: ["10\n2", "9\n1", "112\n1", "1234567890\n9", "100200\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 10000); const s = String(r.int(1, 9)) + r.str(n - 1, i % 2 ? "0123456789" : "00019"); return `${s}\n${r.int(1, n)}`; },
    solve(inp) { const t = tokens(inp); const s = t.str(); let k = t.int(); const st = []; for (const c of s) { while (k && st.length && st[st.length - 1] > c) { st.pop(); k--; } st.push(c); } st.length -= k; const res = st.join("").replace(/^0+/, ""); return res || "0"; },
    editorial: `Greedy with a stack: a digit followed by a smaller digit should be removed, because making an earlier position smaller matters most. Walk the digits; while k > 0 and the stack top is greater than the current digit, pop it (k--). Push the digit. If k is still positive at the end, remove digits from the end (the stack is now non-decreasing). Strip leading zeros. O(n).`,
  },
  {
    lc: "min-stack", title: "Min Stack", diff: "M", topics: ["Stack", "Design"],
    statement: `Design a stack that also returns its smallest element in constant time. It supports:
- push x: put x on top,
- pop: remove the top element (prints nothing),
- top: print the top element,
- getMin: print the smallest element in the stack.

pop, top and getMin are only called on a non-empty stack. Every operation must take O(1) time.`,
    input: OPS_INPUT("push x, pop, top or getMin."),
    reads: null,
    output: "One line for every top and getMin operation.",
    constraints: "1 ≤ q ≤ 1500\n-2147483648 ≤ x ≤ 2147483647",
    examples: [
      { in: "8\npush -2\npush 0\npush -3\ngetMin\npop\ntop\ngetMin\npush 5", why: "getMin gives -3, then after the pop top is 0 and the minimum is -2." },
      { in: "3\npush 4\ntop\ngetMin", why: "Only 4 is in the stack." },
    ],
    tests: ["4\npush 1\npush 1\npop\ngetMin", "5\npush -2147483648\npush 2147483647\ngetMin\npop\ntop"],
    gen: (r, i) => { const ops = []; let size = 0; for (let k = 0, n = i < 3 ? r.int(3, 10) : r.int(500, 1500); k < n; k++) { const c = r.int(0, 9); if (!size || c < 4) { ops.push(["push", r.int(-2147483648, 2147483647)]); size++; } else if (c < 6) { ops.push(["pop"]); size--; } else ops.push([c < 8 ? "top" : "getMin"]); } return opsIn(ops); },
    solve(inp) { const st = []; const out = []; for (const [op, x] of readOps(inp)) { if (op === "push") st.push([x, st.length ? Math.min(x, st[st.length - 1][1]) : x]); else if (op === "pop") st.pop(); else if (op === "top") out.push(st[st.length - 1][0]); else out.push(st[st.length - 1][1]); } return out.join("\n"); },
    editorial: `Store pairs (value, minimum of the stack up to and including this value). On push x, the pair's minimum is min(x, minimum of the current top). pop just removes the top pair; top and getMin read the top pair. Every operation is O(1). A second stack that holds the running minimums works the same way.`,
  },
  {
    lc: "sliding-window-maximum", title: "Sliding Window Maximum", diff: "H", topics: ["Array", "Queue", "Sliding Window", "Monotonic Queue", "Heap (Priority Queue)"],
    statement: `A window of size k slides over nums from the left end to the right end, one position at a time. Print the maximum of every window.

Aim for O(n) overall.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The n - k + 1 window maximums, separated by spaces.",
    constraints: "1 ≤ k ≤ n ≤ 3000\n-10000 ≤ nums[i] ≤ 10000",
    examples: [
      { in: "8\n1 3 -1 -3 5 3 6 7\n3", why: "Windows: [1 3 -1] → 3, [3 -1 -3] → 3, [-1 -3 5] → 5, … ." },
      { in: "1\n1\n1", why: "One window." },
    ],
    tests: ["2\n1 -1\n1", "5\n5 4 3 2 1\n5", "6\n1 2 3 4 5 6\n2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 9) : r.int(1000, 3000); return `${arrIn(r.arr(n, -10000, 10000))}\n${r.int(1, i % 2 ? n : Math.min(n, 50))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); const dq = []; let h = 0; const out = []; for (let i = 0; i < a.length; i++) { while (dq.length > h && a[dq[dq.length - 1]] <= a[i]) dq.pop(); dq.push(i); if (dq[h] <= i - k) h++; if (i >= k - 1) out.push(a[dq[h]]); } return join(out); },
    editorial: `Keep a deque of indices whose values are decreasing from front to back. For each new index i: pop from the back every index with a value ≤ nums[i] (they can never be a maximum again), push i, and drop the front index if it has left the window (≤ i - k). The front is the maximum of the current window. Each index enters and leaves once: O(n).`,
  },
  {
    lc: "trapping-rain-water", title: "Trapping Rain Water", diff: "H", topics: ["Array", "Two Pointers", "Stack", "Dynamic Programming"],
    statement: `height[i] is the height of a bar of width 1 at position i of an elevation map. After it rains, water collects between the bars.

Print the total amount of trapped water.`,
    reads: [["height", "arr"]],
    output: "The total trapped water.",
    constraints: "1 ≤ n ≤ 5000\n0 ≤ height[i] ≤ 100000",
    examples: [
      { in: "12\n0 1 0 2 1 0 1 3 2 1 2 1", why: "6 units of water collect in the dips." },
      { in: "6\n4 2 0 3 2 5", why: "Water levels 4,4,4,4 above the inner bars: 2 + 4 + 1 + 2 = 9." },
    ],
    tests: ["1\n5", "3\n5 0 5", "4\n1 2 3 4"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 10) : r.int(1000, 3000), 0, i % 2 ? 10 : 100000)),
    solve(inp) { const h = tokens(inp).arr(); let l = 0, r = h.length - 1, lm = 0, rm = 0, w = 0; while (l < r) { if (h[l] < h[r]) { lm = Math.max(lm, h[l]); w += lm - h[l]; l++; } else { rm = Math.max(rm, h[r]); w += rm - h[r]; r--; } } return String(w); },
    brute(inp) { const h = tokens(inp).arr(); if (h.length > 400) return this.solve(inp); let w = 0; for (let i = 0; i < h.length; i++) w += Math.min(Math.max(...h.slice(0, i + 1)), Math.max(...h.slice(i))) - h[i]; return String(w); },
    editorial: `Water above bar i is min(highest bar on its left, highest bar on its right) - height[i]. Two pointers avoid storing both maximums: move the side with the lower bar inward; on that side the lower wall decides the water level, because the other side has a bar at least as tall. Keep the running maximum of each side. O(n), O(1) memory.`,
  },
  {
    lc: "largest-rectangle-in-histogram", title: "Largest Rectangle in Histogram", diff: "H", topics: ["Array", "Stack", "Monotonic Stack"],
    statement: `heights describes a histogram of bars of width 1. Find the area of the largest rectangle that fits entirely inside the histogram.`,
    reads: [["heights", "arr"]],
    output: "The largest area.",
    constraints: "1 ≤ n ≤ 5000\n0 ≤ heights[i] ≤ 10000",
    examples: [
      { in: "6\n2 1 5 6 2 3", why: "Bars 5 and 6 give a rectangle of height 5 and width 2: area 10." },
      { in: "2\n2 4", why: "The single bar of height 4." },
    ],
    tests: ["1\n0", "1\n10000", "5\n1 1 1 1 1", "4\n4 3 2 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 10) : r.int(1000, 4000), 0, i % 2 ? 10 : 10000)),
    solve(inp) { return String(histogram(tokens(inp).arr())); },
    brute(inp) { const h = tokens(inp).arr(); if (h.length > 400) return this.solve(inp); let b = 0; for (let i = 0; i < h.length; i++) { let m = Infinity; for (let j = i; j < h.length; j++) { m = Math.min(m, h[j]); b = Math.max(b, m * (j - i + 1)); } } return String(b); },
    editorial: `Keep a stack of bar indices with increasing heights. When a lower bar arrives, pop taller bars: a popped bar's rectangle extends from just after the new stack top to just before the current index, so its area is height · width. A sentinel bar of height 0 at the end flushes the stack. O(n).`,
  },
  {
    lc: "maximal-rectangle", title: "Maximal Rectangle", diff: "H", topics: ["Array", "Stack", "Dynamic Programming", "Matrix"],
    statement: `A grid holds the characters '0' and '1'. Find the area of the largest rectangle (with sides along the grid) that contains only '1's.`,
    reads: [["matrix", "grid"]],
    output: "The largest area.",
    constraints: "1 ≤ r, c ≤ 60",
    examples: [
      { in: "4 5\n10100\n10111\n11111\n10010", why: "Rows 1–2, columns 2–4 form a 2 × 3 rectangle of ones." },
      { in: "1 1\n0", why: "No ones at all." },
    ],
    tests: ["1 1\n1", "2 2\n11\n11", "3 3\n010\n111\n010"],
    gen: (r, i) => { const R = i < 3 ? r.int(1, 5) : r.int(20, 60), C = i < 3 ? r.int(1, 5) : r.int(20, 60); return gridIn(Array.from({ length: R }, () => Array.from({ length: C }, () => (r.bool(0.7) ? "1" : "0")).join(""))); },
    solve(inp) { const L = lines(inp); const [R, C] = L[0].split(" ").map(Number); const h = Array(C).fill(0); let best = 0; for (let a = 1; a <= R; a++) { for (let b = 0; b < C; b++) h[b] = L[a][b] === "1" ? h[b] + 1 : 0; best = Math.max(best, histogram(h)); } return String(best); },
    editorial: `Treat every row as the floor of a histogram: heights[j] is the number of consecutive '1's ending at this row in column j (reset to 0 on a '0'). For each row, run the "Largest Rectangle in Histogram" stack algorithm. O(r · c).`,
  },
  {
    lc: "online-stock-span", title: "Online Stock Span", diff: "M", topics: ["Stack", "Design", "Monotonic Stack"],
    statement: `Stock prices arrive one day at a time. The span of today's price is the number of consecutive days, ending today and going backwards, on which the price was at most today's price (today included).

Process the prices in order and print the span of each day, as if each price arrived separately (online).`,
    reads: [["prices", "arr"]],
    output: "The span of every day, separated by spaces.",
    constraints: "1 ≤ n ≤ 5000\n1 ≤ prices[i] ≤ 100000",
    examples: [
      { in: "7\n100 80 60 70 60 75 85", why: "75 covers 75, 60, 70, 60: span 4. 85 covers everything back to 80: span 6." },
      { in: "3\n5 5 5", why: "Equal prices count: 1 2 3." },
    ],
    tests: ["1\n9", "4\n4 3 2 1", "4\n1 2 3 4"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 3000), 1, i % 2 ? 10 : 100000)),
    solve(inp) { const st = []; const out = []; for (const p of tokens(inp).arr()) { let s = 1; while (st.length && st[st.length - 1][0] <= p) s += st.pop()[1]; st.push([p, s]); out.push(s); } return join(out); },
    editorial: `Keep a stack of (price, span) pairs with strictly decreasing prices. For a new price, pop every pair with price ≤ the new one and add their spans to the new span (starting at 1); then push the new pair. Popped days are covered by the new day for all future queries. Amortised O(1) per day.`,
  },
  {
    lc: "lru-cache", title: "LRU Cache", diff: "M", topics: ["Hash Table", "Linked List", "Design"],
    statement: `Design a cache with a fixed capacity that evicts the least recently used key when it is full. It supports:
- get k: print the value stored for key k, or -1 if k is not in the cache. A successful get makes k the most recently used key.
- put k v: store value v for key k (replacing an old value) and make k the most recently used key. If this adds a new key and the cache already holds capacity keys, first remove the least recently used key.

Both operations must run in O(1) time on average.`,
    input: "A line with the capacity. Then a line with q and q lines, one operation each: get k or put k v.",
    reads: null,
    output: "One line for every get.",
    constraints: "1 ≤ capacity ≤ 1000\n1 ≤ q ≤ 1800\n0 ≤ k ≤ 10000, 0 ≤ v ≤ 100000",
    examples: [
      { in: "2\n9\nput 1 1\nput 2 2\nget 1\nput 3 3\nget 2\nput 4 4\nget 1\nget 3\nget 4", why: "put 3 evicts key 2 (key 1 was just used); put 4 evicts key 1." },
      { in: "1\n4\nput 2 1\nget 2\nput 3 2\nget 2", why: "Capacity 1: storing key 3 evicts key 2." },
    ],
    tests: ["1\n3\nget 5\nput 5 7\nget 5", "2\n5\nput 1 1\nput 1 2\nput 2 3\nget 1\nget 2"],
    gen: (r, i) => { const cap = r.int(1, i < 3 ? 3 : 50); const n = i < 3 ? r.int(3, 10) : r.int(800, 1800); const keys = i < 3 ? 5 : 120; return `${cap}\n${n}\n${Array.from({ length: n }, () => (r.bool() ? `get ${r.int(0, keys)}` : `put ${r.int(0, keys)} ${r.int(0, 100000)}`)).join("\n")}`; },
    solve(inp) { const L = lines(inp).map((l) => l.trim()).filter(Boolean); const cap = Number(L[0]); const m = new Map(); const out = []; for (const l of L.slice(2)) { const [op, a, b] = l.split(" "); const k = Number(a); if (op === "get") { if (m.has(k)) { const v = m.get(k); m.delete(k); m.set(k, v); out.push(v); } else out.push(-1); } else { if (m.has(k)) m.delete(k); else if (m.size >= cap) m.delete(m.keys().next().value); m.set(k, Number(b)); } } return out.join("\n"); },
    editorial: `Combine a hash map with a doubly linked list ordered by recency (most recent at the front). The map goes from key to list node. get: look up the node, move it to the front, return its value. put: update and move an existing node; otherwise, if full, remove the node at the back (and its map entry), then insert a new node at the front. Dummy head and tail nodes make the pointer updates simple. Every operation is O(1).`,
  },
  {
    lc: "lfu-cache", title: "LFU Cache", diff: "H", topics: ["Hash Table", "Linked List", "Design"],
    statement: `Design a cache with a fixed capacity that evicts the least frequently used key when it is full. Every key has a use counter: it starts at 1 when the key is inserted and increases by 1 on each get or put of that key.
- get k: print the value of k, or -1 if absent. A successful get counts as a use.
- put k v: if k exists, update its value (a use). Otherwise, if the cache is full, remove the key with the smallest counter; on a tie remove the least recently used of those keys. Then insert k with counter 1.

Both operations must run in O(1) time on average.`,
    input: "A line with the capacity. Then a line with q and q lines, one operation each: get k or put k v.",
    reads: null,
    output: "One line for every get.",
    constraints: "1 ≤ capacity ≤ 1000\n1 ≤ q ≤ 1800\n0 ≤ k ≤ 10000, 0 ≤ v ≤ 100000",
    examples: [
      { in: "2\n10\nput 1 1\nput 2 2\nget 1\nput 3 3\nget 2\nget 3\nput 4 4\nget 1\nget 3\nget 4", why: "put 3 evicts key 2 (used once, key 1 twice). put 4 must choose between keys 1 and 3, both used twice; key 1 was used less recently." },
      { in: "1\n4\nput 1 5\nput 2 6\nget 1\nget 2", why: "Capacity 1: key 1 is evicted." },
    ],
    tests: ["1\n3\nget 0\nput 0 0\nget 0", "2\n7\nput 1 1\nput 2 2\nget 2\nget 2\nput 3 3\nget 1\nget 3"],
    gen: (r, i) => { const cap = r.int(1, i < 3 ? 3 : 40); const n = i < 3 ? r.int(3, 10) : r.int(800, 1800); const keys = i < 3 ? 5 : 100; return `${cap}\n${n}\n${Array.from({ length: n }, () => (r.bool() ? `get ${r.int(0, keys)}` : `put ${r.int(0, keys)} ${r.int(0, 100000)}`)).join("\n")}`; },
    solve(inp) {
      const L = lines(inp).map((l) => l.trim()).filter(Boolean); const cap = Number(L[0]); const val = new Map(), cnt = new Map(), last = new Map(); let clock = 0; const out = [];
      const touch = (k) => { cnt.set(k, (cnt.get(k) || 0) + 1); last.set(k, clock++); };
      for (const l of L.slice(2)) {
        const [op, a, b] = l.split(" "); const k = Number(a);
        if (op === "get") { if (val.has(k)) { touch(k); out.push(val.get(k)); } else out.push(-1); }
        else if (val.has(k)) { val.set(k, Number(b)); touch(k); }
        else { if (val.size >= cap) { let worst = null; for (const key of val.keys()) if (worst === null || cnt.get(key) < cnt.get(worst) || (cnt.get(key) === cnt.get(worst) && last.get(key) < last.get(worst))) worst = key; val.delete(worst); cnt.delete(worst); last.delete(worst); } val.set(k, Number(b)); touch(k); }
      }
      return out.join("\n");
    },
    editorial: `Keep three structures: key → (value, count); count → doubly linked list (or ordered set) of keys with that count, most recent at the front; and the current minimum count. On a use, move the key from the list of count c to the front of the list of count c + 1; if the list of c became empty and c was the minimum, the minimum becomes c + 1. To evict, remove the back of the minimum-count list. A new key gets count 1 and the minimum becomes 1. Every operation is O(1).`,
  },
];
