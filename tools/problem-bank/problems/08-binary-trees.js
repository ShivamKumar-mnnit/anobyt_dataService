"use strict";
const { tokens, lines, arrIn, bool, join, TreeNode, parseTree, treeStr, randomTree, height } = require("../lib");

const T = (r, n, lo, hi, distinct = false) => { const vals = distinct ? r.distinct(n, lo, hi) : null; return treeStr(randomTree(r, n, (i) => (distinct ? vals[i] : r.int(lo, hi)))); };
const tree = (inp, k = 0) => parseTree(lines(inp)[k]);
const preorder = (n, o = []) => { if (n) { o.push(n.val); preorder(n.left, o); preorder(n.right, o); } return o; };
const inorderV = (n, o = []) => { if (n) { inorderV(n.left, o); o.push(n.val); inorderV(n.right, o); } return o; };
const postorder = (n, o = []) => { if (n) { postorder(n.left, o); postorder(n.right, o); o.push(n.val); } return o; };
const levels = (root) => { const out = []; let q = root ? [root] : []; while (q.length) { out.push(q.map((n) => n.val)); q = q.flatMap((n) => [n.left, n.right].filter(Boolean)); } return out; };
const find = (n, v) => (!n ? null : n.val === v ? n : find(n.left, v) || find(n.right, v));
const TREE_LINE = "The tree in level order: values separated by spaces, null for a missing child, trailing nulls left out.";
/** A tree that is "perfect then a random prefix of the last level": a complete tree. */
const completeTree = (r, n) => { const vals = r.arr(n, 1, 50000); return n ? vals.join(" ") : "null"; };

module.exports = [
  {
    lc: "binary-tree-inorder-traversal", title: "Binary Tree Inorder Traversal", diff: "E", topics: ["Tree", "Depth-First Search", "Stack"],
    statement: `Print the values of a binary tree in inorder: first the left subtree, then the node, then the right subtree.

The recursive version is short; also try an iterative one with an explicit stack.`,
    reads: [["root", "tree"]],
    output: "The inorder sequence, separated by spaces.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 null 2 3", why: "Node 1 has right child 2, whose left child is 3: inorder 1 3 2." },
      { in: "1 2 3 4 5", why: "4 2 5 1 3." },
    ],
    tests: ["5", "1 2 null 3 null 4"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => join(inorderV(tree(inp))),
    editorial: `Iteratively: keep a stack and a pointer cur = root. While cur is not null or the stack is not empty: walk left from cur pushing every node; then pop a node, print it, and continue with its right child. Each node is pushed and popped once: O(n) time, O(h) memory for a tree of height h.`,
  },
  {
    lc: "binary-tree-preorder-traversal", title: "Binary Tree Preorder Traversal", diff: "E", topics: ["Tree", "Depth-First Search", "Stack"],
    statement: `Print the values of a binary tree in preorder: the node first, then its left subtree, then its right subtree.`,
    reads: [["root", "tree"]],
    output: "The preorder sequence, separated by spaces.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 null 2 3", why: "1, then its right subtree 2 3." },
      { in: "1 2 3 4 5", why: "1 2 4 5 3." },
    ],
    tests: ["5", "1 null 2 null 3"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => join(preorder(tree(inp))),
    editorial: `Iteratively with a stack: push the root; repeatedly pop a node, print it, then push its right child and then its left child (so the left one is processed first). O(n) time, O(h) memory.`,
  },
  {
    lc: "binary-tree-postorder-traversal", title: "Binary Tree Postorder Traversal", diff: "E", topics: ["Tree", "Depth-First Search", "Stack"],
    statement: `Print the values of a binary tree in postorder: the left subtree, then the right subtree, then the node itself.`,
    reads: [["root", "tree"]],
    output: "The postorder sequence, separated by spaces.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 null 2 3", why: "3 2 1." },
      { in: "1 2 3 4 5", why: "4 5 2 3 1." },
    ],
    tests: ["5", "1 2 null 3"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => join(postorder(tree(inp))),
    editorial: `One iterative trick: a modified preorder (node, right, left) visits nodes in exactly the reverse of postorder. Collect it with a stack and reverse the result. A one-stack version that remembers the last visited node also works. O(n).`,
  },
  {
    lc: "binary-tree-level-order-traversal", title: "Binary Tree Level Order Traversal", diff: "M", topics: ["Tree", "Breadth-First Search"],
    statement: `Print the values of a binary tree level by level: the root on the first line, its children on the second line, and so on. Within a level go from left to right.`,
    reads: [["root", "tree"]],
    output: "One line per level, values separated by spaces.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-1000 ≤ values ≤ 1000",
    examples: [
      { in: "3 9 20 null null 15 7", why: "Levels: 3 / 9 20 / 15 7." },
      { in: "1", why: "A single level." },
    ],
    tests: ["1 2 null 3 null 4", "1 2 3 4 5 6 7"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -1000, 1000),
    solve: (inp) => levels(tree(inp)).map(join).join("\n"),
    editorial: `Breadth-first search with a queue. Start with the root. While the queue is not empty, note its current size s; remove s nodes (one whole level), printing them and adding their children. O(n).`,
  },
  {
    lc: "maximum-depth-of-binary-tree", title: "Maximum Depth of Binary Tree", diff: "E", topics: ["Tree", "Depth-First Search", "Breadth-First Search"],
    statement: `The depth of a binary tree is the number of nodes on the longest path from the root down to a leaf. Print the depth (0 for an empty tree).`,
    reads: [["root", "tree"]],
    output: "The maximum depth.",
    constraints: "0 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "3 9 20 null null 15 7", why: "3 → 20 → 15 has three nodes." },
      { in: "1 null 2", why: "Two nodes on the path." },
    ],
    tests: ["null", "0", "1 2 null 3 null 4 null 5"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => String(height(tree(inp))),
    editorial: `Recursively, depth(node) = 0 for null, else 1 + max(depth(left), depth(right)). Or count levels with a BFS. O(n).`,
  },
  {
    lc: "same-tree", title: "Same Tree", diff: "E", topics: ["Tree", "Depth-First Search"],
    statement: `Two binary trees are the same if they have the same shape and the same values in the same places. Decide whether p and q are the same.`,
    reads: [["p", "tree"], ["q", "tree"]],
    output: "true or false.",
    constraints: "0 ≤ number of nodes ≤ 1000 in each tree\n-10000 ≤ values ≤ 10000",
    examples: [
      { in: "1 2 3\n1 2 3", why: "Identical." },
      { in: "1 2\n1 null 2", why: "In p, 2 is a left child; in q, a right child." },
    ],
    tests: ["null\nnull", "1\nnull", "1 2 1\n1 1 2"],
    gen: (r, i) => { const a = T(r, i < 3 ? r.int(1, 6) : r.int(300, 1000), -3, 3); if (r.bool(0.5)) return `${a}\n${a}`; const t = parseTree(a); const nodes = []; const walk = (n) => { if (n) { nodes.push(n); walk(n.left); walk(n.right); } }; walk(t); r.pick(nodes).val += 1; return `${a}\n${treeStr(t)}`; },
    solve(inp) { const same = (a, b) => (!a || !b ? a === b : a.val === b.val && same(a.left, b.left) && same(a.right, b.right)); return bool(same(tree(inp, 0), tree(inp, 1))); },
    editorial: `Recursively: two empty trees are the same; if exactly one is empty, they differ; otherwise the root values must be equal and both pairs of subtrees must be the same. O(n).`,
  },
  {
    lc: "balanced-binary-tree", title: "Balanced Binary Tree", diff: "E", topics: ["Tree", "Depth-First Search"],
    statement: `A binary tree is height-balanced if, for every node, the heights of its left and right subtrees differ by at most 1. Decide whether the tree is height-balanced.

Avoid computing heights again and again: aim for O(n).`,
    reads: [["root", "tree"]],
    output: "true or false.",
    constraints: "0 ≤ number of nodes ≤ 1000\n-10000 ≤ values ≤ 10000",
    examples: [
      { in: "3 9 20 null null 15 7", why: "Subtree heights differ by at most 1 everywhere." },
      { in: "1 2 2 3 3 null null 4 4", why: "At the root, the left height is 3 and the right height is 1." },
    ],
    tests: ["null", "1", "1 2 null 3", "1 2 3 4 null null 5"],
    gen: (r, i) => { if (i % 2) { const n = r.int(1, 255); return Array.from({ length: n }, (_, k) => k + 1).join(" "); } return T(r, i < 3 ? r.int(1, 8) : r.int(10, 1000), -100, 100); },
    solve(inp) { let ok = true; const h = (n) => { if (!n) return 0; const a = h(n.left), b = h(n.right); if (Math.abs(a - b) > 1) ok = false; return 1 + Math.max(a, b); }; h(tree(inp)); return bool(ok); },
    editorial: `Compute heights bottom-up in one DFS: the helper returns the height of a subtree, or -1 if it is already unbalanced. A node is unbalanced if either child returned -1 or their heights differ by more than 1. Each node is visited once: O(n).`,
  },
  {
    lc: "diameter-of-binary-tree", title: "Diameter of Binary Tree", diff: "E", topics: ["Tree", "Depth-First Search"],
    statement: `The diameter of a binary tree is the number of edges on the longest path between any two nodes. The path does not have to pass through the root.

Print the diameter.`,
    reads: [["root", "tree"]],
    output: "The diameter.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 2 3 4 5", why: "4 → 2 → 1 → 3 has three edges." },
      { in: "1 2", why: "One edge." },
    ],
    tests: ["1", "1 2 null 3 4 5 null null 6"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve(inp) { let best = 0; const h = (n) => { if (!n) return 0; const a = h(n.left), b = h(n.right); best = Math.max(best, a + b); return 1 + Math.max(a, b); }; h(tree(inp)); return String(best); },
    editorial: `The longest path through a node goes down into its left subtree and its right subtree: height(left) + height(right) edges. Compute heights in one post-order DFS and keep the largest such sum over all nodes. O(n).`,
  },
  {
    lc: "binary-tree-maximum-path-sum", title: "Binary Tree Maximum Path Sum", diff: "H", topics: ["Tree", "Depth-First Search", "Dynamic Programming"],
    statement: `A path is a sequence of nodes where each pair of neighbouring nodes is connected by an edge, and no node appears twice. It has at least one node and need not pass through the root. Its sum is the sum of its node values.

Find the largest path sum. Values can be negative.`,
    reads: [["root", "tree"]],
    output: "The maximum path sum.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-1000 ≤ values ≤ 1000",
    examples: [
      { in: "1 2 3", why: "2 → 1 → 3 adds up to 6." },
      { in: "-10 9 20 null null 15 7", why: "15 → 20 → 7 adds up to 42." },
    ],
    tests: ["-3", "-1 -2 -3", "2 -1", "5 4 8 11 null 13 4 7 2 null null null 1"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -1000, 1000),
    solve(inp) { let best = -Infinity; const g = (n) => { if (!n) return 0; const a = Math.max(0, g(n.left)), b = Math.max(0, g(n.right)); best = Math.max(best, n.val + a + b); return n.val + Math.max(a, b); }; g(tree(inp)); return String(best); },
    editorial: `For each node compute gain(node): the best sum of a path that starts at the node and goes down, = val + max(0, gain(left), gain(right)) (a negative branch is better left out). The best path that bends at this node is val + max(0, gain(left)) + max(0, gain(right)); keep the maximum of that over all nodes. One DFS: O(n).`,
  },
  {
    lc: "symmetric-tree", title: "Symmetric Tree", diff: "E", topics: ["Tree", "Depth-First Search", "Breadth-First Search"],
    statement: `Decide whether a binary tree is a mirror image of itself around its centre.`,
    reads: [["root", "tree"]],
    output: "true or false.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 2 2 3 4 4 3", why: "The left subtree mirrors the right subtree." },
      { in: "1 2 2 null 3 null 3", why: "Both 3s are right children: not mirrored." },
    ],
    tests: ["1", "1 2", "1 2 2"],
    gen: (r, i) => { const half = randomTree(r, i < 3 ? r.int(1, 5) : r.int(100, 450), () => r.int(-3, 3)); const mirror = (n) => { if (!n) return null; const m = new TreeNode(n.val); m.left = mirror(n.right); m.right = mirror(n.left); return m; }; const root = new TreeNode(0); root.left = half; root.right = mirror(half); if (r.bool(0.4)) { let n = root.right; while (n.left || n.right) n = n.left || n.right; n.val += 1; } return treeStr(root); },
    solve(inp) { const m = (a, b) => (!a || !b ? a === b : a.val === b.val && m(a.left, b.right) && m(a.right, b.left)); const t = tree(inp); return bool(m(t.left, t.right)); },
    editorial: `The tree is symmetric when its left and right subtrees mirror each other. Two trees a and b mirror each other if both are empty, or both exist, have the same value, a.left mirrors b.right and a.right mirrors b.left. Recursion or a queue of node pairs. O(n).`,
  },
  {
    lc: "binary-tree-zigzag-level-order-traversal", title: "Binary Tree Zigzag Level Order Traversal", diff: "M", topics: ["Tree", "Breadth-First Search"],
    statement: `Print the tree level by level, alternating direction: the first level from left to right, the second from right to left, the third from left to right again, and so on.`,
    reads: [["root", "tree"]],
    output: "One line per level.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "3 9 20 null null 15 7", why: "3 / 20 9 / 15 7." },
      { in: "1 2 3 4 5 6 7", why: "1 / 3 2 / 4 5 6 7." },
    ],
    tests: ["1", "1 2 null 3 null 4"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => levels(tree(inp)).map((l, i) => join(i % 2 ? [...l].reverse() : l)).join("\n"),
    editorial: `Normal BFS level by level; reverse every second level before printing (or fill each level's list from the back on odd levels). O(n).`,
  },
  {
    lc: "vertical-order-traversal-of-a-binary-tree", title: "Vertical Order Traversal of a Binary Tree", diff: "H", topics: ["Tree", "Depth-First Search", "Breadth-First Search", "Sorting"],
    statement: `Place the root at row 0, column 0. A left child is one row down and one column left; a right child one row down and one column right.

Print the columns from the leftmost to the rightmost. Within a column list nodes from top to bottom; nodes in the same row and column are listed by increasing value.`,
    reads: [["root", "tree"]],
    output: "One line per column.",
    constraints: "1 ≤ number of nodes ≤ 1000\n0 ≤ values ≤ 1000",
    examples: [
      { in: "3 9 20 null null 15 7", why: "Columns: 9 / 3 15 / 20 / 7." },
      { in: "1 2 3 4 6 5 7", why: "6 and 5 share row 2, column 0, so they appear as 5 6." },
    ],
    tests: ["1", "1 2 3 4 5 6 7"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), 0, i % 2 ? 5 : 1000),
    solve(inp) { const pts = []; const go = (n, row, col) => { if (n) { pts.push([col, row, n.val]); go(n.left, row + 1, col - 1); go(n.right, row + 1, col + 1); } }; go(tree(inp), 0, 0); pts.sort((a, b) => a[0] - b[0] || a[1] - b[1] || a[2] - b[2]); const out = []; let last = null; for (const [c, , v] of pts) { if (c !== last) { out.push([]); last = c; } out[out.length - 1].push(v); } return out.map(join).join("\n"); },
    editorial: `Collect (column, row, value) for every node with a DFS or BFS, sort the triples (column, then row, then value), and group them by column. O(n log n).`,
  },
  {
    lc: "binary-tree-right-side-view", title: "Binary Tree Right Side View", diff: "M", topics: ["Tree", "Breadth-First Search", "Depth-First Search"],
    statement: `Standing on the right side of a binary tree, you see the rightmost node of every level. Print those nodes from top to bottom.`,
    reads: [["root", "tree"]],
    output: "The visible values, top to bottom, separated by spaces.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 2 3 null 5 null 4", why: "Levels end in 1, 3 and 4." },
      { in: "1 2 3 4", why: "4 is alone on the third level, so it is visible." },
    ],
    tests: ["1", "1 null 3"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => join(levels(tree(inp)).map((l) => l[l.length - 1])),
    editorial: `BFS level by level and take the last node of each level. Or DFS visiting the right child before the left, and record a node the first time its depth is reached. O(n).`,
  },
  {
    lc: "lowest-common-ancestor-of-a-binary-tree", title: "Lowest Common Ancestor of a Binary Tree", diff: "M", topics: ["Tree", "Depth-First Search"],
    statement: `The lowest common ancestor (LCA) of two nodes p and q is the deepest node that has both p and q as descendants; a node counts as a descendant of itself.

All values in the tree are different. Given the values of p and q, print the value of their LCA.`,
    reads: [["root", "tree"], ["p", "int"], ["q", "int"]],
    output: "The value of the lowest common ancestor.",
    constraints: "2 ≤ number of nodes ≤ 1000\n-100000 ≤ values ≤ 100000, all different\np ≠ q and both are in the tree.",
    examples: [
      { in: "3 5 1 6 2 0 8 null null 7 4\n5\n1", why: "5 and 1 are on different sides of 3." },
      { in: "3 5 1 6 2 0 8 null null 7 4\n5\n4", why: "4 is below 5, and 5 is its own descendant." },
    ],
    tests: ["1 2\n1\n2", "1 2 3\n2\n3"],
    gen: (r, i) => { const s = T(r, i < 3 ? r.int(2, 8) : r.int(300, 1000), -100000, 100000, true); const v = s.split(" ").filter((x) => x !== "null").map(Number); const p = r.pick(v); let q; do q = r.pick(v); while (q === p); return `${s}\n${p}\n${q}`; },
    solve(inp) { const t = tokens(lines(inp).slice(1).join(" ")); const p = t.int(), q = t.int(); const lca = (n) => { if (!n || n.val === p || n.val === q) return n; const a = lca(n.left), b = lca(n.right); return a && b ? n : a || b; }; return String(lca(tree(inp)).val); },
    editorial: `Recursive DFS returning: the node itself if it is p or q; otherwise the results of both subtrees. If both subtrees return something, p and q are on different sides and the current node is the LCA; if only one does, pass that result up. O(n).`,
  },
  {
    lc: "maximum-width-of-binary-tree", title: "Maximum Width of Binary Tree", diff: "M", topics: ["Tree", "Breadth-First Search"],
    statement: `The width of a level is the number of positions between its leftmost and rightmost non-null nodes, counting the missing positions in between as if the tree were complete there.

Print the largest width among all levels. Positions can be huge in deep trees; renumber them per level to stay small.`,
    reads: [["root", "tree"]],
    output: "The maximum width.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100\nThe answer fits in a 32-bit integer.",
    examples: [
      { in: "1 3 2 5 3 null 9", why: "The last level spans 5, 3, (missing), 9: width 4." },
      { in: "1 3 2 5 null null 9 6 null 7", why: "The last level spans from 6 to 7 with six missing positions between: width 7." },
    ],
    tests: ["1", "1 2", "1 1 1 1 null null 1 1 null null 1"],
    gen: (r, i) => { for (;;) { const s = T(r, i < 3 ? r.int(1, 8) : r.int(50, 300), -100, 100); const w = this_width(parseTree(s)); if (w < 2147483648n) return s; } },
    solve: (inp) => String(this_width(tree(inp))),
    editorial: `BFS with positions: the root has position 0, a node at position p has children at 2p and 2p + 1. The width of a level is last - first + 1. To keep numbers small, subtract the first position of the level from every position in it before computing the children (or use 64-bit unsigned arithmetic). O(n).`,
  },
  {
    lc: "all-nodes-distance-k-in-binary-tree", title: "All Nodes Distance K in Binary Tree", diff: "M", topics: ["Tree", "Breadth-First Search", "Depth-First Search", "Hash Table"],
    statement: `All values in the tree are different. Find every node whose distance from the node with value target is exactly k (distance = number of edges on the path between them, going up or down).

Print their values in increasing order, or -1 if there are none.`,
    reads: [["root", "tree"], ["target", "int"], ["k", "int"]],
    output: "The values in increasing order, or -1.",
    constraints: "1 ≤ number of nodes ≤ 1000\n0 ≤ values ≤ 10000, all different\ntarget is in the tree, 0 ≤ k ≤ 1000",
    examples: [
      { in: "3 5 1 6 2 0 8 null null 7 4\n5\n2", why: "7 and 4 are below 5; 1 is reached through the root." },
      { in: "1\n1\n3", why: "No node is 3 edges away." },
    ],
    tests: ["1 2\n2\n0", "1 2 3\n1\n1", "0 1 null 3 2\n2\n1"],
    gen: (r, i) => { const s = T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), 0, 10000, true); const v = s.split(" ").filter((x) => x !== "null").map(Number); return `${s}\n${r.pick(v)}\n${r.int(0, i < 3 ? 3 : 8)}`; },
    solve(inp) {
      const root = tree(inp); const t = tokens(lines(inp).slice(1).join(" ")); const target = t.int(), k = t.int(); const adj = new Map();
      const link = (a, b) => { if (!adj.has(a)) adj.set(a, []); adj.get(a).push(b); };
      const go = (n) => { if (!n) return; adj.set(n.val, adj.get(n.val) || []); for (const c of [n.left, n.right]) if (c) { link(n.val, c.val); link(c.val, n.val); go(c); } }; go(root);
      let frontier = [target]; const seen = new Set([target]);
      for (let d = 0; d < k && frontier.length; d++) frontier = frontier.flatMap((x) => adj.get(x).filter((y) => !seen.has(y) && seen.add(y)));
      return frontier.length ? join(frontier.sort((a, b) => a - b)) : "-1";
    },
    editorial: `Turn the tree into an undirected graph: record each node's parent with one DFS (or build an adjacency list). Then run a BFS from the target node, k levels deep, never revisiting a node. The nodes in the k-th level are the answer. O(n).`,
  },
  {
    lc: "count-complete-tree-nodes", title: "Count Complete Tree Nodes", diff: "M", topics: ["Tree", "Binary Search", "Depth-First Search"],
    statement: `In a complete binary tree every level is full except possibly the last, whose nodes are as far left as possible. Count the nodes.

Counting every node is O(n); there is an O(log² n) solution that uses the complete shape.`,
    reads: [["root", "tree"]],
    output: "The number of nodes.",
    constraints: "0 ≤ number of nodes ≤ 3000\n1 ≤ values ≤ 50000\nThe tree is complete.",
    examples: [
      { in: "1 2 3 4 5 6", why: "Six nodes; the last level has 4, 5 and 6." },
      { in: "null", why: "An empty tree." },
    ],
    tests: ["1", "1 2", "1 2 3 4 5 6 7"],
    gen: (r, i) => completeTree(r, i < 3 ? r.int(1, 10) : r.int(500, 3000)),
    solve(inp) { const t = lines(inp)[0].trim(); return String(t === "null" ? 0 : t.split(/\s+/).length); },
    editorial: `Compare the height going always left with the height going always right. If they are equal, the tree is perfect and has 2^h - 1 nodes. Otherwise count recursively: 1 + count(left) + count(right). In a complete tree one of the two subtrees is always perfect, so the recursion only goes down one path: O(log n) levels, each with an O(log n) height check.`,
  },
  {
    lc: "flatten-binary-tree-to-linked-list", title: "Flatten Binary Tree to Linked List", diff: "M", topics: ["Tree", "Depth-First Search", "Linked List", "Stack"],
    statement: `Flatten the binary tree in place into a "linked list" that uses the right pointers: every node's left child becomes null and its right child is the next node in preorder.

Print the values of the flattened list by following the right pointers from the root. Try to use O(1) extra memory.`,
    reads: [["root", "tree"]],
    output: "The values of the flattened list, separated by spaces.",
    constraints: "1 ≤ number of nodes ≤ 1000\n-100 ≤ values ≤ 100",
    examples: [
      { in: "1 2 5 3 4 null 6", why: "Preorder 1 2 3 4 5 6." },
      { in: "0", why: "A single node." },
    ],
    tests: ["1 2", "1 null 2 3"],
    gen: (r, i) => T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -100, 100),
    solve: (inp) => join(preorder(tree(inp))),
    editorial: `Morris-style: for each node cur with a left child, find the rightmost node of the left subtree, attach cur.right there, move the left subtree to cur.right, and set cur.left = null. Then continue with cur.right. Every edge is walked a constant number of times: O(n) time, O(1) memory. (A reverse-preorder recursion that keeps a "previous" pointer also works.)`,
  },
  {
    lc: "construct-binary-tree-from-preorder-and-inorder-traversal", title: "Construct Binary Tree from Preorder and Inorder Traversal", diff: "M", topics: ["Tree", "Array", "Hash Table", "Divide and Conquer"],
    statement: `You are given the preorder and the inorder traversal of a binary tree whose values are all different. Rebuild the tree and print it in level order.`,
    reads: [["preorder", "arr"], ["inorder", "arr"]],
    output: TREE_LINE,
    constraints: "1 ≤ number of nodes ≤ 1500\n-3000 ≤ values ≤ 3000, all different",
    examples: [
      { in: "5\n3 9 20 15 7\n5\n9 3 15 20 7", why: "3 is the root; 9 is left of it in inorder, 15 20 7 right." },
      { in: "1\n-1\n1\n-1", why: "A single node." },
    ],
    tests: ["2\n1 2\n2\n2 1", "2\n1 2\n2\n1 2"],
    gen: (r, i) => { const t = parseTree(T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -3000, 3000, true)); return `${arrIn(preorder(t))}\n${arrIn(inorderV(t))}`; },
    solve(inp) { const t = tokens(inp); const pre = t.arr(), ino = t.arr(); const pos = new Map(ino.map((v, i) => [v, i])); let p = 0; const build = (lo, hi) => { if (lo > hi) return null; const n = new TreeNode(pre[p++]); const m = pos.get(n.val); n.left = build(lo, m - 1); n.right = build(m + 1, hi); return n; }; return treeStr(build(0, ino.length - 1)); },
    editorial: `The first preorder value is the root. Its position m in the inorder sequence splits inorder into the left subtree (before m) and the right subtree (after m). Recurse, consuming preorder values from left to right: build the left subtree first, then the right. A hash map from value to inorder index makes each split O(1): O(n) overall.`,
  },
  {
    lc: "construct-binary-tree-from-inorder-and-postorder-traversal", title: "Construct Binary Tree from Inorder and Postorder Traversal", diff: "M", topics: ["Tree", "Array", "Hash Table", "Divide and Conquer"],
    statement: `You are given the inorder and the postorder traversal of a binary tree whose values are all different. Rebuild the tree and print it in level order.`,
    reads: [["inorder", "arr"], ["postorder", "arr"]],
    output: TREE_LINE,
    constraints: "1 ≤ number of nodes ≤ 1500\n-3000 ≤ values ≤ 3000, all different",
    examples: [
      { in: "5\n9 3 15 20 7\n5\n9 15 7 20 3", why: "The last postorder value, 3, is the root." },
      { in: "1\n-1\n1\n-1", why: "A single node." },
    ],
    tests: ["2\n2 1\n2\n2 1", "2\n1 2\n2\n2 1"],
    gen: (r, i) => { const t = parseTree(T(r, i < 3 ? r.int(1, 8) : r.int(300, 1000), -3000, 3000, true)); return `${arrIn(inorderV(t))}\n${arrIn(postorder(t))}`; },
    solve(inp) { const t = tokens(inp); const ino = t.arr(), post = t.arr(); const pos = new Map(ino.map((v, i) => [v, i])); let p = post.length - 1; const build = (lo, hi) => { if (lo > hi) return null; const n = new TreeNode(post[p--]); const m = pos.get(n.val); n.right = build(m + 1, hi); n.left = build(lo, m - 1); return n; }; return treeStr(build(0, ino.length - 1)); },
    editorial: `The last postorder value is the root; its inorder position splits the left and right subtrees. Consume postorder from the end, so build the right subtree before the left one. With a value → inorder index map: O(n).`,
  },
  {
    lc: "serialize-and-deserialize-binary-tree", title: "Serialize and Deserialize Binary Tree", diff: "H", topics: ["Tree", "Design", "String", "Breadth-First Search", "Depth-First Search"],
    statement: `Serializing turns a tree into text; deserializing turns that text back into the same tree. Here the input tree is serialized in preorder, where # stands for an empty subtree. For example the tree with root 1, left child 2 and right child 3 is "1 2 # # 3 # #".

Deserialize this text into a real tree, then serialize the tree again in level order and print that.`,
    input: "One line: the preorder serialization, tokens separated by spaces, # for an empty subtree.",
    reads: [["data", "str"]],
    helpers: ["tree"],
    output: TREE_LINE,
    constraints: "0 ≤ number of nodes ≤ 1000\n-1000 ≤ values ≤ 1000",
    examples: [
      { in: "1 2 # # 3 4 # # 5 # #", why: "Root 1 with children 2 and 3; 3 has children 4 and 5." },
      { in: "#", why: "The empty tree." },
    ],
    tests: ["7 # #", "1 # 2 # 3 # #", "1 2 3 # # # #"],
    gen: (r, i) => { const t = randomTree(r, i < 3 ? r.int(1, 8) : r.int(200, 1000), () => r.int(-1000, 1000)); const o = []; const go = (n) => { if (!n) { o.push("#"); return; } o.push(n.val); go(n.left); go(n.right); }; go(t); return o.join(" "); },
    solve(inp) { const tok = lines(inp)[0].trim().split(/\s+/); let p = 0; const build = () => { const x = tok[p++]; if (x === "#") return null; const n = new TreeNode(Number(x)); n.left = build(); n.right = build(); return n; }; return treeStr(build()); },
    editorial: `Deserialize preorder recursively with a shared index: read a token; if it is #, return null; otherwise create the node, then build its left subtree and its right subtree from the following tokens. To serialize in level order, run a BFS that also emits null for missing children, then drop the trailing nulls. Both directions are O(n). The same two ideas, used in either order, make a working codec.`,
  },
];

// Width needs a named helper because gen refers to it.
function this_width(root) { let best = 0n; let q = root ? [[root, 0n]] : []; while (q.length) { const first = q[0][1]; best = best > q[q.length - 1][1] - first + 1n ? best : q[q.length - 1][1] - first + 1n; const nq = []; for (const [n, p] of q) { const rel = p - first; if (n.left) nq.push([n.left, 2n * rel]); if (n.right) nq.push([n.right, 2n * rel + 1n]); } q = nq; } return best; }
