"use strict";
const { tokens, lines, arrIn, bool, join, TreeNode, parseTree, treeStr, bstFrom, inorder, treeNodes } = require("../lib");

const tree = (inp) => parseTree(lines(inp)[0]);
const rest = (inp) => tokens(lines(inp).slice(1).join("\n"));
const BST = (r, n, lo, hi) => bstFrom(r.distinct(n, lo, hi));
const TREE_LINE = "The tree in level order: values separated by spaces, null for a missing child, trailing nulls left out (null alone for an empty tree).";
const preorderOf = (n, o = []) => { if (n) { o.push(n.val); preorderOf(n.left, o); preorderOf(n.right, o); } return o; };
const sortedVals = (root) => inorder(root);
const fmtHalf = (twice) => (twice / 2).toFixed(1);

module.exports = [
  {
    lc: "search-in-a-binary-search-tree", title: "Search in a Binary Search Tree", diff: "E", topics: ["Tree", "Binary Search Tree"],
    statement: `In a binary search tree every value in a node's left subtree is smaller than the node and every value in its right subtree is larger. Find the node with value val and print the subtree rooted at it, or null if there is no such node.`,
    reads: [["root", "tree"], ["val", "int"]],
    output: TREE_LINE,
    constraints: "1 ≤ number of nodes ≤ 2000\n1 ≤ values ≤ 10000000, all different\n1 ≤ val ≤ 10000000",
    examples: [
      { in: "4 2 7 1 3\n2", why: "The subtree at 2 has children 1 and 3." },
      { in: "4 2 7 1 3\n5", why: "5 is not in the tree." },
    ],
    tests: ["1\n1", "1\n2", "2 1 3\n3"],
    gen: (r, i) => { const t = BST(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), 1, 10000000); return `${treeStr(t)}\n${r.bool(0.7) ? r.pick(sortedVals(t)) : r.int(1, 10000000)}`; },
    solve(inp) { let n = tree(inp); const v = rest(inp).int(); while (n && n.val !== v) n = v < n.val ? n.left : n.right; return treeStr(n); },
    editorial: `Start at the root and go left when val is smaller than the node, right when it is larger, until you find it or fall off the tree. O(h), where h is the height.`,
  },
  {
    lc: "insert-into-a-binary-search-tree", title: "Insert into a Binary Search Tree", diff: "M", topics: ["Tree", "Binary Search Tree"],
    statement: `Insert val into the binary search tree as a new leaf: walk down from the root (left if val is smaller, right if larger) until the next child is missing, and attach the new node there. val is not in the tree yet.

Print the tree after the insertion.`,
    reads: [["root", "tree"], ["val", "int"]],
    output: TREE_LINE,
    constraints: "0 ≤ number of nodes ≤ 2000\n-100000000 ≤ values, val ≤ 100000000, all different",
    examples: [
      { in: "4 2 7 1 3\n5", why: "5 > 4 goes right, 5 < 7 goes left: new left child of 7." },
      { in: "null\n5", why: "The new node becomes the root." },
    ],
    tests: ["40 20 60 10 30 50 70\n25", "1\n0"],
    gen: (r, i) => { const vals = r.distinct((i < 3 ? r.int(1, 8) : r.int(300, 1000)) + 1, -100000000, 100000000); const v = vals.pop(); return `${treeStr(bstFrom(vals))}\n${v}`; },
    solve(inp) { const v = rest(inp).int(); const root = tree(inp); const ins = (n) => { if (!n) return new TreeNode(v); if (v < n.val) n.left = ins(n.left); else n.right = ins(n.right); return n; }; return treeStr(ins(root)); },
    editorial: `Walk down as in a search, remembering the parent. When the next step would go to a missing child, create the node there. An empty tree just gets the new node as root. O(h).`,
  },
  {
    lc: "delete-node-in-a-bst", title: "Delete Node in a BST", diff: "M", topics: ["Tree", "Binary Search Tree"],
    statement: `Delete the node with value key from the binary search tree (if it exists) and print the resulting tree. Use exactly these rules, so the result is unique:
- A leaf is simply removed.
- A node with one child is replaced by that child.
- A node with two children takes the value of its inorder successor (the smallest value in its right subtree), and then that successor node is deleted from the right subtree by the same rules.`,
    reads: [["root", "tree"], ["key", "int"]],
    output: TREE_LINE,
    constraints: "0 ≤ number of nodes ≤ 2000\n-100000 ≤ values, key ≤ 100000, all values different",
    examples: [
      { in: "5 3 6 2 4 null 7\n3", why: "3 has two children; its successor 4 takes its place." },
      { in: "5 3 6 2 4 null 7\n0", why: "0 is not in the tree: nothing changes." },
    ],
    tests: ["null\n0", "1\n1", "2 1\n2", "50 30 70 null 40 60 80\n50"],
    gen: (r, i) => { const t = BST(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100000, 100000); return `${treeStr(t)}\n${r.bool(0.8) ? r.pick(sortedVals(t)) : r.int(-100000, 100000)}`; },
    solve(inp) {
      const key = rest(inp).int();
      const del = (n, k) => { if (!n) return null; if (k < n.val) n.left = del(n.left, k); else if (k > n.val) n.right = del(n.right, k); else { if (!n.left) return n.right; if (!n.right) return n.left; let s = n.right; while (s.left) s = s.left; n.val = s.val; n.right = del(n.right, s.val); } return n; };
      return treeStr(del(tree(inp), key));
    },
    editorial: `Recursive delete(node, key): go left or right as in a search. At the node to remove: with no left child return its right child; with no right child return its left child; otherwise find the smallest node of the right subtree (go right once, then left as far as possible), copy its value into the current node, and delete that value from the right subtree. O(h).`,
  },
  {
    lc: "kth-smallest-element-in-a-bst", title: "Kth Smallest Element in a BST", diff: "M", topics: ["Tree", "Binary Search Tree", "Depth-First Search"],
    statement: `Find the k-th smallest value (counting from 1) in a binary search tree.

An inorder traversal visits BST values in increasing order; you can stop as soon as you reach the k-th one.`,
    reads: [["root", "tree"], ["k", "int"]],
    output: "The k-th smallest value.",
    constraints: "1 ≤ k ≤ number of nodes ≤ 2000\n0 ≤ values ≤ 100000, all different",
    examples: [
      { in: "3 1 4 null 2\n1", why: "Inorder: 1 2 3 4." },
      { in: "5 3 6 2 4 null null 1\n3", why: "Inorder: 1 2 3 4 5 6; the third is 3." },
    ],
    tests: ["1\n1", "2 1\n2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(300, 1000); return `${treeStr(BST(r, n, 0, 100000))}\n${r.int(1, n)}`; },
    solve(inp) { return String(sortedVals(tree(inp))[rest(inp).int() - 1]); },
    editorial: `Iterative inorder traversal with a stack: go left pushing nodes, pop one (that is the next smallest value), count it, and continue with its right child. Stop when the count reaches k. O(h + k).`,
  },
  {
    lc: "validate-binary-search-tree", title: "Validate Binary Search Tree", diff: "M", topics: ["Tree", "Binary Search Tree", "Depth-First Search"],
    statement: `Decide whether a binary tree is a valid binary search tree: for every node, all values in its left subtree are strictly smaller and all values in its right subtree are strictly larger than the node's value.

Checking only each node against its direct children is not enough.`,
    reads: [["root", "tree"]],
    output: "true or false.",
    constraints: "1 ≤ number of nodes ≤ 2000\n-2147483648 ≤ values ≤ 2147483647",
    examples: [
      { in: "2 1 3", why: "1 < 2 < 3." },
      { in: "5 1 4 null null 3 6", why: "4 is in the right subtree of 5 but smaller than 5." },
    ],
    tests: ["1", "1 1", "5 4 6 null null 3 7", "-2147483648 null 2147483647", "2147483647 2147483647"],
    gen: (r, i) => { const t = BST(r, i < 3 ? r.int(2, 8) : r.int(300, 1000), -2147483648, 2147483647); if (r.bool(0.6)) { const ns = treeNodes(t); const a = r.pick(ns), b = r.pick(ns); [a.val, b.val] = [b.val, a.val]; } return treeStr(t); },
    solve(inp) { const v = sortedVals(tree(inp)); for (let i = 1; i < v.length; i++) if (v[i] <= v[i - 1]) return "false"; return "true"; },
    editorial: `Pass down the allowed range: the root may be anything; a left child must be below its parent and above the parent's own lower bound, and a right child the other way round. Check every node against (low, high) — use 64-bit bounds or null for "no bound", since values reach the 32-bit limits. Equivalently, an inorder traversal must be strictly increasing. O(n).`,
  },
  {
    lc: "lowest-common-ancestor-of-a-binary-search-tree", title: "Lowest Common Ancestor of a Binary Search Tree", diff: "M", topics: ["Tree", "Binary Search Tree"],
    statement: `The lowest common ancestor of nodes p and q is the deepest node that has both as descendants (a node is a descendant of itself). In a binary search tree you can find it without visiting every node.

Given the values of p and q, print the value of their LCA.`,
    reads: [["root", "tree"], ["p", "int"], ["q", "int"]],
    output: "The value of the lowest common ancestor.",
    constraints: "2 ≤ number of nodes ≤ 2000\n-1000000000 ≤ values ≤ 1000000000, all different\np ≠ q, both in the tree.",
    examples: [
      { in: "6 2 8 0 4 7 9 null null 3 5\n2\n8", why: "2 and 8 are on different sides of 6." },
      { in: "6 2 8 0 4 7 9 null null 3 5\n2\n4", why: "4 is below 2." },
    ],
    tests: ["2 1\n2\n1", "2 1 3\n1\n3"],
    gen: (r, i) => { const t = BST(r, i < 3 ? r.int(2, 8) : r.int(300, 1000), -1000000000, 1000000000); const v = sortedVals(t); const p = r.pick(v); let q; do q = r.pick(v); while (q === p); return `${treeStr(t)}\n${p}\n${q}`; },
    solve(inp) { const t = rest(inp); const p = t.int(), q = t.int(); let n = tree(inp); for (;;) { if (p < n.val && q < n.val) n = n.left; else if (p > n.val && q > n.val) n = n.right; else return String(n.val); } },
    editorial: `Start at the root. If both values are smaller than the node, the LCA is in the left subtree; if both are larger, in the right subtree; otherwise they split here (or one of them is this node), so this node is the LCA. O(h), O(1) memory.`,
  },
  {
    lc: "construct-binary-search-tree-from-preorder-traversal", title: "Construct Binary Search Tree from Preorder Traversal", diff: "M", topics: ["Tree", "Binary Search Tree", "Stack", "Monotonic Stack"],
    statement: `preorder is the preorder traversal of a binary search tree with distinct values. Rebuild the tree and print it in level order.

There is an O(n) solution that passes value bounds down the recursion.`,
    reads: [["preorder", "arr"]],
    output: TREE_LINE,
    constraints: "1 ≤ n ≤ 2000\n1 ≤ preorder[i] ≤ 100000, all different",
    examples: [
      { in: "6\n8 5 1 7 10 12", why: "8 is the root; 5 1 7 go left, 10 12 right." },
      { in: "2\n1 3", why: "3 is the right child of 1." },
    ],
    tests: ["1\n5", "3\n3 2 1", "3\n1 2 3"],
    gen: (r, i) => arrIn(preorderOf(BST(r, i < 3 ? r.int(1, 8) : r.int(300, 1500), 1, 100000))),
    solve(inp) { return treeStr(bstFrom(tokens(inp).arr())); },
    editorial: `Recursive build with an upper bound: build(bound) takes the next preorder value if it is below bound, makes it a node, builds its left subtree with bound = node value and its right subtree with the old bound. Every value is consumed once: O(n). Inserting the values one by one also gives the right tree, in O(n · h).`,
  },
  {
    lc: "binary-search-tree-iterator", title: "Binary Search Tree Iterator", diff: "M", topics: ["Tree", "Binary Search Tree", "Stack", "Design", "Iterator"],
    statement: `Build an iterator over a binary search tree that returns the values in increasing order:
- next: print the next smallest value,
- hasNext: print true if there is a next value, otherwise false.

next is only called when a value remains. Use O(h) memory, where h is the height of the tree, and amortised O(1) time per call.`,
    input: "A line with the tree in level order (null for a missing child). Then a line with q, and q lines, each next or hasNext.",
    reads: null,
    output: "One line per operation.",
    constraints: "1 ≤ number of nodes ≤ 600\n0 ≤ values ≤ 1000000, all different\n1 ≤ q ≤ 1500",
    examples: [
      { in: "7 3 15 null null 9 20\n9\nnext\nnext\nhasNext\nnext\nhasNext\nnext\nhasNext\nnext\nhasNext", why: "Values come out as 3 7 9 15 20." },
      { in: "1\n3\nhasNext\nnext\nhasNext", why: "One value." },
    ],
    tests: ["2 1\n2\nnext\nnext"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(200, 600); const t = BST(r, n, 0, 1000000); const ops = []; let left = n; while (ops.length < 2 * n + 2 && ops.length < 1500) { if (left && r.bool(0.6)) { ops.push("next"); left--; } else ops.push("hasNext"); if (!left && r.bool(0.3)) break; } return `${treeStr(t)}\n${ops.length}\n${ops.join("\n")}`; },
    solve(inp) { const L = lines(inp).map((l) => l.trim()); const v = sortedVals(parseTree(L[0])); let p = 0; const out = []; for (const op of L.slice(2, 2 + Number(L[1]))) out.push(op === "next" ? v[p++] : bool(p < v.length)); return out.join("\n"); },
    editorial: `Keep a stack holding the path of "left" nodes still to visit. At the start push the root and all its left descendants. next pops the top (the smallest remaining value), then pushes its right child and all of that child's left descendants. hasNext checks that the stack is not empty. Each node is pushed once, so calls are amortised O(1), and the stack never holds more than h nodes.`,
  },
  {
    lc: "two-sum-iv-input-is-a-bst", title: "Two Sum IV - Input is a BST", diff: "E", topics: ["Tree", "Binary Search Tree", "Two Pointers", "Hash Table"],
    statement: `Decide whether the binary search tree contains two different nodes whose values add up to k.`,
    reads: [["root", "tree"], ["k", "int"]],
    output: "true or false.",
    constraints: "1 ≤ number of nodes ≤ 2000\n-10000 ≤ values ≤ 10000, all different\n-100000 ≤ k ≤ 100000",
    examples: [
      { in: "5 3 6 2 4 null 7\n9", why: "2 + 7 = 9 (also 3 + 6, 4 + 5)." },
      { in: "5 3 6 2 4 null 7\n28", why: "The two largest values add up to only 13." },
    ],
    tests: ["1\n2", "2 1 3\n4", "2 1 3\n6"],
    gen: (r, i) => { const t = BST(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -10000, 10000); const v = sortedVals(t); const k = r.bool(0.5) && v.length > 1 ? r.pick(v) + r.pick(v) : r.int(-20000, 20000); return `${treeStr(t)}\n${k}`; },
    solve(inp) { const v = sortedVals(tree(inp)); const k = rest(inp).int(); let l = 0, r = v.length - 1; while (l < r) { const s = v[l] + v[r]; if (s === k) return "true"; if (s < k) l++; else r--; } return "false"; },
    editorial: `An inorder traversal gives the values sorted; then use two pointers from both ends (move the left one up when the sum is too small, the right one down when it is too large). O(n). A DFS with a hash set of seen values also works. With two BST iterators (one forward, one backward) you can do it in O(h) memory.`,
  },
  {
    lc: "recover-binary-search-tree", title: "Recover Binary Search Tree", diff: "M", topics: ["Tree", "Binary Search Tree", "Depth-First Search"],
    statement: `Exactly two nodes of a binary search tree had their values swapped by mistake. Swap them back without changing the shape of the tree, and print the repaired tree.

An O(n) memory solution is straightforward; try for O(1) extra memory (Morris traversal).`,
    reads: [["root", "tree"]],
    output: TREE_LINE,
    constraints: "2 ≤ number of nodes ≤ 2000\n-2147483648 ≤ values ≤ 2147483647, all different",
    examples: [
      { in: "1 3 null null 2", why: "3 and 1 were swapped: the correct tree is 3 1 null null 2." },
      { in: "3 1 4 null null 2", why: "2 and 3 were swapped." },
    ],
    tests: ["2 1", "1 2", "2 3 1"],
    gen: (r, i) => { const t = BST(r, i < 3 ? r.int(2, 8) : r.int(300, 1000), -2147483648, 2147483647); const ns = treeNodes(t); const a = r.int(0, ns.length - 1); let b; do b = r.int(0, ns.length - 1); while (b === a); [ns[a].val, ns[b].val] = [ns[b].val, ns[a].val]; return treeStr(t); },
    solve(inp) { const t = tree(inp); const nodes = []; const go = (n) => { if (n) { go(n.left); nodes.push(n); go(n.right); } }; go(t); const s = nodes.map((n) => n.val).sort((a, b) => a - b); nodes.forEach((n, i) => (n.val = s[i])); return treeStr(t); },
    editorial: `In the inorder sequence, a swap creates one or two "drops" (a value bigger than the next one). The first wrong node is the larger value of the first drop; the second wrong node is the smaller value of the last drop. Find them during an inorder traversal (recursive, or Morris traversal for O(1) memory) and swap their values. O(n).`,
  },
  {
    lc: "kth-largest-element-in-an-array", title: "Kth Largest Element in an Array", diff: "M", topics: ["Array", "Heap (Priority Queue)", "Quickselect", "Sorting"],
    statement: `Print the k-th largest element of nums in sorted order (not the k-th distinct one).

Can you do it without sorting the whole array?`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The k-th largest element.",
    constraints: "1 ≤ k ≤ n ≤ 3000\n-10000 ≤ nums[i] ≤ 10000",
    examples: [
      { in: "6\n3 2 1 5 6 4\n2", why: "Sorted descending: 6 5 4 3 2 1." },
      { in: "9\n3 2 3 1 2 4 5 5 6\n4", why: "6 5 5 4 …: the fourth is 4." },
    ],
    tests: ["1\n1\n1", "3\n2 2 2\n2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 9) : r.int(1000, 3000); return `${arrIn(r.arr(n, -10000, 10000))}\n${r.int(1, n)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr().sort((x, y) => y - x); return String(a[t.int() - 1]); },
    editorial: `Keep a min-heap of size k: push every element and pop when the heap grows beyond k. The heap then holds the k largest elements and its top is the answer. O(n log k). Quickselect (partition around a pivot, recurse into one side) is O(n) on average.`,
  },
  {
    lc: "kth-largest-element-in-a-stream", title: "Kth Largest Element in a Stream", diff: "E", topics: ["Tree", "Heap (Priority Queue)", "Design", "Data Stream"],
    statement: `Numbers arrive one at a time. You start with the numbers in nums; then each value of adds is added, one after the other. After each addition, print the k-th largest number seen so far (counting duplicates).

Every query must be fast, even after thousands of additions.`,
    reads: [["k", "int"], ["nums", "arr"], ["adds", "arr"]],
    output: "After each addition, the k-th largest number, separated by spaces.",
    constraints: "1 ≤ k ≤ 1000\n0 ≤ len(nums) ≤ 2000, 1 ≤ len(adds) ≤ 2000\nk ≤ len(nums) + 1\n-10000 ≤ values ≤ 10000",
    examples: [
      { in: "3\n4\n4 5 8 2\n5\n3 5 10 9 4", why: "After adding 3 the numbers are 2 3 4 5 8: the third largest is 4." },
      { in: "1\n0\n\n3\n-1 1 -2", why: "k = 1: the running maximum." },
    ],
    tests: ["2\n1\n0\n2\n0 0"],
    gen: (r, i) => { const n = i < 3 ? r.int(0, 6) : r.int(500, 2000); const k = r.int(1, n + 1); return `${k}\n${arrIn(r.arr(n, -10000, 10000))}\n${arrIn(r.arr(i < 3 ? r.int(1, 6) : r.int(500, 2000), -10000, 10000))}`; },
    solve(inp) {
      const t = tokens(inp); const k = t.int(); const nums = t.arr(), adds = t.arr();
      const heap = []; const push = (x) => { heap.push(x); let i = heap.length - 1; while (i) { const p = (i - 1) >> 1; if (heap[p] <= heap[i]) break; [heap[p], heap[i]] = [heap[i], heap[p]]; i = p; } }; const pop = () => { const top = heap[0]; const last = heap.pop(); if (heap.length) { heap[0] = last; let i = 0; for (;;) { const l = 2 * i + 1, r = l + 1; let m = i; if (l < heap.length && heap[l] < heap[m]) m = l; if (r < heap.length && heap[r] < heap[m]) m = r; if (m === i) break; [heap[m], heap[i]] = [heap[i], heap[m]]; i = m; } } return top; };
      const add = (x) => { push(x); if (heap.length > k) pop(); };
      nums.forEach(add); return join(adds.map((x) => { add(x); return heap[0]; }));
    },
    editorial: `Keep a min-heap with the k largest numbers seen so far. Adding a number pushes it and, if the heap now holds k + 1 numbers, pops the smallest. The top of the heap is the k-th largest. Each addition is O(log k).`,
  },
  {
    lc: "rank-transform-of-an-array", title: "Rank Transform of an Array", diff: "E", topics: ["Array", "Hash Table", "Sorting"],
    statement: `Replace every element of arr by its rank: the smallest value gets rank 1, the next larger different value rank 2, and so on. Equal values get the same rank.`,
    reads: [["arr", "arr"]],
    output: "The ranks, in the order of arr.",
    constraints: "0 ≤ n ≤ 3000\n-1000000000 ≤ arr[i] ≤ 1000000000",
    examples: [
      { in: "4\n40 10 20 30", why: "10 → 1, 20 → 2, 30 → 3, 40 → 4." },
      { in: "3\n100 100 100", why: "All equal: rank 1." },
    ],
    tests: ["1\n-5", "9\n37 12 28 9 100 56 80 5 12"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(500, 1500), i % 2 ? -10 : -1000000000, i % 2 ? 10 : 1000000000)),
    solve(inp) { const a = tokens(inp).arr(); const rank = new Map([...new Set(a)].sort((x, y) => x - y).map((v, i) => [v, i + 1])); return join(a.map((x) => rank.get(x))); },
    editorial: `Sort the distinct values; the rank of a value is its position in that sorted list plus one. Store value → rank in a hash map and translate the array. O(n log n).`,
  },
  {
    lc: "task-scheduler", title: "Task Scheduler", diff: "M", topics: ["Array", "Greedy", "Heap (Priority Queue)", "Counting"],
    statement: `A CPU runs tasks labelled with letters A to Z. Each time unit it either runs one task or stays idle. Two runs of the same task must be at least n time units apart (at least n other units between them). Tasks can run in any order.

Find the least number of time units needed to finish all tasks.`,
    reads: [["tasks", "word"], ["n", "int"]],
    output: "The minimum number of time units.",
    constraints: "1 ≤ number of tasks ≤ 10000\n0 ≤ n ≤ 100\nTasks are upper-case letters, given as one word.",
    examples: [
      { in: "AAABBB\n2", why: "A B idle A B idle A B: 8 units." },
      { in: "ACABDB\n1", why: "A B A B C D needs no idle time: 6 units." },
    ],
    tests: ["A\n100", "AAAAAABCDEFG\n2", "ABCDE\n4"],
    gen: (r, i) => `${r.str(i < 3 ? r.int(1, 10) : r.int(1000, 10000), i % 2 ? "AAAB" : "ABCDEFGHIJ")}\n${r.int(0, i % 2 ? 100 : 10)}`,
    solve(inp) { const t = tokens(inp); const s = t.str(); const n = t.int(); const c = new Array(26).fill(0); for (const ch of s) c[ch.charCodeAt(0) - 65]++; const mx = Math.max(...c); const cnt = c.filter((x) => x === mx).length; return String(Math.max(s.length, (mx - 1) * (n + 1) + cnt)); },
    editorial: `The most frequent task (count m) forces m - 1 gaps of n units between its runs: a frame of (m - 1) · (n + 1) units plus one unit for every task that also has count m. Other tasks fill the idle slots. If there are more tasks than slots, no idling is needed and the answer is just the number of tasks. Answer = max(tasks, (m - 1)(n + 1) + count of tasks with frequency m). O(number of tasks).`,
  },
  {
    lc: "hand-of-straights", title: "Hand of Straights", diff: "M", topics: ["Array", "Hash Table", "Greedy", "Sorting"],
    statement: `You hold cards with numbers. Decide whether you can split all of them into groups of exactly groupSize cards, where each group is a run of consecutive numbers (like 4 5 6).`,
    reads: [["hand", "arr"], ["groupSize", "int"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 3000\n0 ≤ hand[i] ≤ 1000000000\n1 ≤ groupSize ≤ n",
    examples: [
      { in: "9\n1 2 3 6 2 3 4 7 8\n3", why: "Groups 1 2 3, 2 3 4 and 6 7 8." },
      { in: "5\n1 2 3 4 5\n4", why: "Five cards cannot form groups of four." },
    ],
    tests: ["1\n5\n1", "4\n1 1 2 2\n2", "4\n1 2 2 3\n2", "6\n1 1 2 2 3 3\n3"],
    gen: (r, i) => { const g = r.int(1, i < 3 ? 3 : 6); const groups = i < 3 ? r.int(1, 3) : r.int(50, Math.floor(3000 / g)); const cards = []; for (let k = 0; k < groups; k++) { const s = r.int(0, i % 2 ? 30 : 1000000000 - g); for (let j = 0; j < g; j++) cards.push(s + j); } if (r.bool(0.4)) cards[r.int(0, cards.length - 1)] += 1; return `${arrIn(r.shuffle(cards))}\n${g}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr().sort((x, y) => x - y); const g = t.int(); if (a.length % g) return "false"; const c = new Map(); for (const x of a) c.set(x, (c.get(x) || 0) + 1); for (const x of a) { const k = c.get(x); if (!k) continue; for (let j = 0; j < g; j++) { const v = c.get(x + j) || 0; if (v < k) return "false"; c.set(x + j, v - k); } } return "true"; },
    editorial: `If n is not a multiple of groupSize, the answer is false. Otherwise count the cards (a sorted map, or a hash map plus the sorted distinct values). Take the smallest remaining value x with count c: it must start c groups, so x + 1, …, x + groupSize - 1 must each have at least c cards; subtract c from each. If any is short, the answer is false. O(n log n).`,
  },
  {
    lc: "design-twitter", title: "Design Twitter", diff: "M", topics: ["Hash Table", "Linked List", "Design", "Heap (Priority Queue)"],
    statement: `Design a simplified social network:
- postTweet u t: user u posts a tweet with id t (ids are unique).
- getNewsFeed u: print the ids of the 10 most recent tweets posted by u or by the users u follows, most recent first.
- follow a b: user a starts following user b.
- unfollow a b: user a stops following user b.

Following yourself or following twice has no extra effect; unfollowing someone you do not follow does nothing.`,
    input: "A line with q, then q lines, one operation each.",
    reads: null,
    allowEmpty: true,
    output: "One line for every getNewsFeed: the tweet ids separated by spaces (an empty line when the feed is empty).",
    constraints: "1 ≤ q ≤ 1300\n1 ≤ u, a, b ≤ 500\n0 ≤ t ≤ 10000",
    examples: [
      { in: "7\npostTweet 1 5\ngetNewsFeed 1\nfollow 1 2\npostTweet 2 6\ngetNewsFeed 1\nunfollow 1 2\ngetNewsFeed 1", why: "After following 2, user 1 sees 6 and 5; after unfollowing only 5." },
      { in: "3\nfollow 1 2\npostTweet 2 9\ngetNewsFeed 2", why: "User 2 sees their own tweet." },
    ],
    tests: ["2\ngetNewsFeed 7\npostTweet 7 1", "13\npostTweet 1 1\npostTweet 1 2\npostTweet 1 3\npostTweet 1 4\npostTweet 1 5\npostTweet 1 6\npostTweet 1 7\npostTweet 1 8\npostTweet 1 9\npostTweet 1 10\npostTweet 1 11\nfollow 1 1\ngetNewsFeed 1"],
    gen: (r, i) => { const n = i < 3 ? r.int(3, 12) : r.int(600, 1300); const users = i < 3 ? 3 : 8; let id = 0; const ops = []; for (let k = 0; k < n; k++) { const c = r.int(0, 9); const u = r.int(1, users); if (c < 5) ops.push(`postTweet ${u} ${id++}`); else if (c < 6) ops.push(`getNewsFeed ${u}`); else if (c < 8) ops.push(`follow ${u} ${r.int(1, users)}`); else ops.push(`unfollow ${u} ${r.int(1, users)}`); } return `${ops.length}\n${ops.join("\n")}`; },
    solve(inp) {
      const L = lines(inp).map((l) => l.trim()).filter(Boolean); const tweets = []; const fol = new Map(); const out = [];
      const f = (u) => { if (!fol.has(u)) fol.set(u, new Set()); return fol.get(u); };
      for (const l of L.slice(1)) { const [op, a, b] = l.split(" "); const x = Number(a), y = Number(b); if (op === "postTweet") tweets.push([x, y]); else if (op === "follow") f(x).add(y); else if (op === "unfollow") f(x).delete(y); else { const s = f(x); const feed = []; for (let k = tweets.length - 1; k >= 0 && feed.length < 10; k--) if (tweets[k][0] === x || s.has(tweets[k][0])) feed.push(tweets[k][1]); out.push(join(feed)); } }
      return out.join("\n");
    },
    editorial: `Store for each user a list of their tweets with a global timestamp, and a set of followees. For a news feed, merge the tweet lists of the user and their followees from the newest end: put the newest tweet of each list in a max-heap keyed by time, pop the newest, push the next tweet from that list, and stop after 10. O(F + 10 log F) per feed for F followees; posting and (un)following are O(1).`,
  },
  {
    lc: "find-median-from-data-stream", title: "Find Median from Data Stream", diff: "H", topics: ["Two Pointers", "Design", "Sorting", "Heap (Priority Queue)", "Data Stream"],
    statement: `Numbers arrive one at a time. Support:
- addNum x: add x to the collection,
- findMedian: print the median of all numbers so far (the middle value, or the average of the two middle values when the count is even).

findMedian is only called after at least one addNum. Both operations should be fast: O(log n) and O(1).`,
    input: "A line with q, then q lines, each addNum x or findMedian.",
    reads: null,
    output: "One line per findMedian, with exactly one digit after the decimal point.",
    constraints: "1 ≤ q ≤ 1300\n-100000 ≤ x ≤ 100000",
    examples: [
      { in: "5\naddNum 1\naddNum 2\nfindMedian\naddNum 3\nfindMedian", why: "1.5, then 2.0." },
      { in: "3\naddNum -5\nfindMedian\nfindMedian", why: "A single number is its own median." },
    ],
    tests: ["4\naddNum 0\naddNum 0\naddNum 1\nfindMedian"],
    gen: (r, i) => { const n = i < 3 ? r.int(2, 10) : r.int(600, 1300); const ops = ["addNum " + r.int(-100000, 100000)]; while (ops.length < n) ops.push(r.bool(0.6) ? "addNum " + r.int(-100000, 100000) : "findMedian"); return `${ops.length}\n${ops.join("\n")}`; },
    solve(inp) { const L = lines(inp).map((l) => l.trim()).filter(Boolean); const a = []; const out = []; for (const l of L.slice(1)) { if (l.startsWith("addNum")) { const x = Number(l.split(" ")[1]); let lo = 0, hi = a.length; while (lo < hi) { const m = (lo + hi) >> 1; if (a[m] < x) lo = m + 1; else hi = m; } a.splice(lo, 0, x); } else { const n = a.length; out.push(fmtHalf(n % 2 ? 2 * a[(n - 1) / 2] : a[n / 2 - 1] + a[n / 2])); } } return out.join("\n"); },
    editorial: `Keep two heaps: a max-heap with the smaller half and a min-heap with the larger half, balanced so that the max-heap has the same number of elements or one more. addNum pushes onto the max-heap, moves its top to the min-heap, and moves one back if the min-heap became larger. The median is the max-heap's top, or the average of both tops. addNum O(log n), findMedian O(1). The average is a whole number or ends in .5, so print it with one decimal.`,
  },
  {
    lc: "top-k-frequent-elements", title: "Top K Frequent Elements", diff: "M", topics: ["Array", "Hash Table", "Heap (Priority Queue)", "Bucket Sort", "Counting"],
    statement: `Print the k values that occur most often in nums, from the most frequent to the least. When two values occur equally often, the smaller value comes first.

Aim for better than O(n log n).`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The k values, separated by spaces.",
    constraints: "1 ≤ n ≤ 3000\n-10000 ≤ nums[i] ≤ 10000\n1 ≤ k ≤ number of distinct values",
    examples: [
      { in: "6\n1 1 1 2 2 3\n2", why: "1 occurs 3 times, 2 twice." },
      { in: "1\n1\n1", why: "Only one value." },
    ],
    tests: ["4\n4 3 2 1\n2", "6\n5 5 -1 -1 7 7\n3"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(1000, 3000); const a = r.arr(n, i % 2 ? -10 : -300, i % 2 ? 10 : 300); return `${arrIn(a)}\n${r.int(1, new Set(a).size)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); const c = new Map(); for (const x of a) c.set(x, (c.get(x) || 0) + 1); return join([...c].sort((x, y) => y[1] - x[1] || x[0] - y[0]).slice(0, k).map(([v]) => v)); },
    editorial: `Count with a hash map. Then bucket sort: bucket[f] holds the values that occur f times (f ≤ n). Walk the buckets from n down to 1, and inside a bucket take values in increasing order, until you have k values. Sorting each bucket keeps it O(n log n) in the worst case but usually much less; a heap of size k gives O(n log k).`,
  },
];
