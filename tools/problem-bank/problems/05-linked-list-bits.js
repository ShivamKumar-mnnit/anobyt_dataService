"use strict";
const { tokens, arrIn, bool, join } = require("../lib");

/** A linked list prints its values from head to tail, or null when it is empty. */
const listOut = (a) => (a.length ? join(a) : "null");
const sorted = (a) => [...a].sort((x, y) => x - y);
const LIST_FMT = "The resulting list: its values from head to tail separated by spaces, or null if it is empty.";

module.exports = [
  {
    lc: "delete-node-in-a-linked-list", title: "Delete Node in a Linked List", diff: "M", topics: ["Linked List"],
    statement: `The values of the linked list are all different. Delete the node with value x; it is never the last node.

The classic twist: imagine you only had a pointer to that node, not to the head or to the node before it. You can still remove its value from the list by copying the next node's value into it and unlinking the next node.`,
    reads: [["head", "list"], ["x", "int"]],
    output: LIST_FMT,
    constraints: "2 ≤ n ≤ 1000\n-1000 ≤ values ≤ 1000, all different\nx is in the list and is not the last value.",
    examples: [
      { in: "4\n4 5 1 9\n5", why: "Removing 5 leaves 4 1 9." },
      { in: "4\n4 5 1 9\n1", why: "Removing 1 leaves 4 5 9." },
    ],
    tests: ["2\n1 2\n1", "3\n7 -7 0\n-7"],
    gen: (r, i) => { const a = r.distinct(i < 3 ? r.int(2, 8) : r.int(300, 1000), -1000, 1000); return `${arrIn(a)}\n${a[r.int(0, a.length - 2)]}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const x = t.int(); return listOut(a.filter((v) => v !== x)); },
    editorial: `Without access to the previous node you cannot unlink the node itself. Instead make it become its successor: node.val = node.next.val, then node.next = node.next.next. The value x disappears and the list keeps its order. O(1). (With the head available you could also walk to the node before x and unlink normally.)`,
  },
  {
    lc: "reverse-linked-list", title: "Reverse Linked List", diff: "E", topics: ["Linked List", "Recursion"],
    statement: `Reverse a singly linked list by changing the links between the nodes, and print the reversed list.

Try both an iterative and a recursive solution.`,
    reads: [["head", "list"]],
    output: LIST_FMT,
    constraints: "0 ≤ n ≤ 3000\n-5000 ≤ values ≤ 5000",
    examples: [
      { in: "5\n1 2 3 4 5", why: "The links now point backwards." },
      { in: "0\n", why: "An empty list stays empty." },
    ],
    tests: ["1\n7", "2\n1 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -5000, 5000)),
    solve(inp) { return listOut(tokens(inp).arr().reverse()); },
    editorial: `Iterative: keep prev = null and cur = head. Repeatedly save next = cur.next, point cur.next to prev, then move prev = cur and cur = next. When cur is null, prev is the new head. O(n) time, O(1) memory. Recursive: reverse the rest, then make head.next.next = head and head.next = null (uses O(n) stack).`,
  },
  {
    lc: "add-two-numbers", title: "Add Two Numbers", diff: "M", topics: ["Linked List", "Math"],
    statement: `Two non-negative integers are stored as linked lists of digits in reverse order: the head holds the ones digit. Neither number has leading zeros, except the number 0 itself.

Add the numbers and return the sum in the same form.`,
    reads: [["l1", "list"], ["l2", "list"]],
    output: "The digits of the sum from head to tail (ones digit first), separated by spaces.",
    constraints: "1 ≤ length of each list ≤ 1000\nEach value is a digit 0–9.",
    examples: [
      { in: "3\n2 4 3\n3\n5 6 4", why: "342 + 465 = 807, stored as 7 0 8." },
      { in: "7\n9 9 9 9 9 9 9\n4\n9 9 9 9", why: "9999999 + 9999 = 10009998." },
    ],
    tests: ["1\n0\n1\n0", "1\n5\n1\n5", "3\n1 0 1\n1\n9"],
    gen: (r, i) => { const d = (n) => [...r.arr(n - 1, 0, 9), r.int(1, 9)]; return `${arrIn(d(i < 3 ? r.int(1, 6) : r.int(300, 1000)))}\n${arrIn(d(i < 3 ? r.int(1, 6) : r.int(300, 1000)))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(), b = t.arr(); const out = []; let c = 0; for (let i = 0; i < Math.max(a.length, b.length) || c; i++) { const s = (a[i] || 0) + (b[i] || 0) + c; out.push(s % 10); c = Math.floor(s / 10); } return join(out); },
    editorial: `Walk both lists together like adding on paper, ones digit first. At each step add the two digits (0 if a list has ended) and the carry; the new node gets sum % 10 and the carry becomes sum / 10. Continue while either list has nodes or the carry is not 0. A dummy head node keeps the code simple. O(max(m, n)).`,
  },
  {
    lc: "odd-even-linked-list", title: "Odd Even Linked List", diff: "M", topics: ["Linked List"],
    statement: `Reorder a linked list so that all nodes at odd positions (1st, 3rd, 5th, … counting from 1) come first, followed by the nodes at even positions. Within each group keep the original order.

Use O(1) extra memory and O(n) time.`,
    reads: [["head", "list"]],
    output: LIST_FMT,
    constraints: "0 ≤ n ≤ 3000\n-1000000 ≤ values ≤ 1000000",
    examples: [
      { in: "5\n1 2 3 4 5", why: "Odd positions 1 3 5, then even positions 2 4." },
      { in: "7\n2 1 3 5 6 4 7", why: "Positions 1, 3, 5, 7 hold 2 3 6 7; positions 2, 4, 6 hold 1 5 4." },
    ],
    tests: ["0\n", "1\n9", "2\n1 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 2500), -1000000, 1000000)),
    solve(inp) { const a = tokens(inp).arr(); return listOut([...a.filter((_, i) => i % 2 === 0), ...a.filter((_, i) => i % 2 === 1)]); },
    editorial: `Keep two chains: odd starts at head, even at head.next, and remember evenHead. While even and even.next exist: link odd.next = even.next and move odd forward, then even.next = odd.next and move even forward. Finally attach odd.next = evenHead. Only pointers change: O(n) time, O(1) memory.`,
  },
  {
    lc: "remove-nth-node-from-end-of-list", title: "Remove Nth Node From End of List", diff: "M", topics: ["Linked List", "Two Pointers"],
    statement: `Remove the k-th node counted from the end of the list (k = 1 is the last node) and print the list.

Can you do it in one pass?`,
    reads: [["head", "list"], ["k", "int"]],
    output: LIST_FMT,
    constraints: "1 ≤ n ≤ 3000\n0 ≤ values ≤ 100\n1 ≤ k ≤ n",
    examples: [
      { in: "5\n1 2 3 4 5\n2", why: "The second node from the end is 4." },
      { in: "1\n1\n1", why: "The only node is removed: the list is empty." },
    ],
    tests: ["2\n1 2\n1", "2\n1 2\n2", "3\n5 6 7\n3"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(1000, 3000); return `${arrIn(r.arr(n, 0, 100))}\n${r.int(1, n)}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); a.splice(a.length - k, 1); return listOut(a); },
    editorial: `Two pointers with a gap: put a dummy node before the head, move fast k + 1 steps from the dummy, then move fast and slow (starting at the dummy) together until fast is null. Now slow is just before the node to remove: slow.next = slow.next.next. The dummy handles removing the head. One pass, O(1) memory.`,
  },
  {
    lc: "middle-of-the-linked-list", title: "Middle of the Linked List", diff: "E", topics: ["Linked List", "Two Pointers"],
    statement: `Find the middle node of a linked list; when the list has two middle nodes, take the second one. Print the list starting at that node.`,
    reads: [["head", "list"]],
    output: "The values from the middle node to the tail, separated by spaces.",
    constraints: "1 ≤ n ≤ 3000\n1 ≤ values ≤ 100",
    examples: [
      { in: "5\n1 2 3 4 5", why: "The middle node is 3." },
      { in: "6\n1 2 3 4 5 6", why: "3 and 4 are both middle nodes; take the second." },
    ],
    tests: ["1\n1", "2\n1 2"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 3000), 1, 100)),
    solve(inp) { const a = tokens(inp).arr(); return join(a.slice(Math.floor(a.length / 2))); },
    editorial: `Slow and fast pointers: both start at the head; move slow one step and fast two steps while fast and fast.next are not null. When fast reaches the end, slow is at the middle (the second one for even lengths). One pass, O(1) memory.`,
  },
  {
    lc: "delete-the-middle-node-of-a-linked-list", title: "Delete the Middle Node of a Linked List", diff: "M", topics: ["Linked List", "Two Pointers"],
    statement: `The middle node of a list of n nodes is the node at index ⌊n / 2⌋, counting from 0 (for n = 1, 2, 3, 4, 5 that is index 0, 1, 1, 2, 2). Delete it and print the list.`,
    reads: [["head", "list"]],
    output: LIST_FMT,
    constraints: "1 ≤ n ≤ 3000\n1 ≤ values ≤ 100000",
    examples: [
      { in: "7\n1 3 4 7 1 2 6", why: "n = 7, so index 3 (value 7) is removed." },
      { in: "1\n9", why: "Removing the only node leaves an empty list." },
    ],
    tests: ["2\n2 1", "4\n1 2 3 4"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 3000), 1, 100000)),
    solve(inp) { const a = tokens(inp).arr(); a.splice(Math.floor(a.length / 2), 1); return listOut(a); },
    editorial: `Find the node before the middle with slow/fast pointers: start slow at the head and fast at head.next.next, then move slow one step and fast two steps while fast and fast.next exist. Now slow.next is the middle: unlink it. Handle n = 1 separately (the result is empty). O(n), O(1) memory.`,
  },
  {
    lc: "palindrome-linked-list", title: "Palindrome Linked List", diff: "E", topics: ["Linked List", "Two Pointers"],
    statement: `Decide whether the values of a linked list read the same from head to tail and from tail to head.

Try to use O(1) extra memory.`,
    reads: [["head", "list"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 3000\n0 ≤ values ≤ 9",
    examples: [
      { in: "4\n1 2 2 1", why: "1 2 2 1 backwards is the same." },
      { in: "2\n1 2", why: "Backwards it is 2 1." },
    ],
    tests: ["1\n5", "3\n1 2 1", "3\n1 2 2"],
    gen: (r, i) => { const h = r.arr(i < 3 ? r.int(1, 4) : r.int(500, 1500), 0, 9); let a = [...h, ...(r.bool() ? [r.int(0, 9)] : []), ...[...h].reverse()]; if (r.bool(0.4)) a[r.int(0, a.length - 1)] = (a[0] + 1) % 10; return arrIn(a); },
    solve(inp) { const a = tokens(inp).arr(); return bool(a.join(",") === [...a].reverse().join(",")); },
    editorial: `Find the middle with slow/fast pointers, reverse the second half in place, and compare it node by node with the first half. (Reverse it back afterwards if the list must stay unchanged.) O(n) time, O(1) memory.`,
  },
  {
    lc: "intersection-of-two-linked-lists", title: "Intersection of Two Linked Lists", diff: "E", topics: ["Linked List", "Two Pointers", "Hash Table"],
    statement: `Two singly linked lists A and B may join at some node and share all nodes from there to the end (a Y shape). The input describes them in three parts: the nodes only in A, the nodes only in B, and the shared tail (possibly empty). Build the lists so that the tail nodes really are the same node objects.

Find the node where the lists meet and print its position in A, counting from 0, or -1 if they do not meet. Equal values do not mean equal nodes. Aim for O(m + n) time and O(1) memory.`,
    input: "The nodes only in A, the nodes only in B, then the shared tail. Each part is a line with its length followed by a line with its values (an empty line for length 0).",
    reads: [["onlyA", "arr"], ["onlyB", "arr"], ["common", "arr"]],
    helpers: ["list"],
    output: "The 0-based index in A of the first shared node, or -1.",
    constraints: "0 ≤ lengths ≤ 1000, A and B are not empty\n1 ≤ values ≤ 100000",
    examples: [
      { in: "2\n4 1\n3\n5 6 1\n3\n8 4 5", why: "A = 4 1 8 4 5 and B = 5 6 1 8 4 5 share the nodes 8 4 5; 8 is at index 2 of A. The 1s are different nodes." },
      { in: "3\n2 6 4\n2\n1 5\n0\n", why: "No shared nodes." },
    ],
    tests: ["0\n\n0\n\n1\n7", "1\n3\n0\n\n2\n1 2", "1\n1\n1\n1\n0\n"],
    gen: (r, i) => { const big = i >= 3; const p = () => arrIn(r.arr(r.int(big ? 100 : 0, big ? 1000 : 4), 1, 100000)); const c = r.bool(0.75) ? arrIn(r.arr(r.int(1, big ? 1000 : 4), 1, 100000)) : "0\n"; return `${p()}\n${p()}\n${c}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); t.arr(); const c = t.arr(); return String(c.length ? a.length : -1); },
    editorial: `Two pointers pa and pb start at the heads of A and B. Move both one step at a time; when one reaches the end, restart it at the head of the other list. After at most m + n steps they meet: both have walked onlyA + onlyB + common nodes, so they reach the first shared node at the same moment (or both reach null when there is none). Count pa's steps inside A to report the index. O(m + n), O(1) memory. A hash set of A's nodes also works with O(m) memory.`,
  },
  {
    lc: "linked-list-cycle", title: "Linked List Cycle", diff: "E", topics: ["Linked List", "Two Pointers", "Hash Table"],
    statement: `A linked list may contain a cycle: the last node points back to an earlier node instead of to null. The input gives the values and tailTo, the index of the node the tail points to (-1 for no cycle). Build the list including the cycle.

Decide whether the list has a cycle by walking it, using O(1) extra memory.`,
    reads: [["head", "list"], ["tailTo", "int"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 3000\n-100000 ≤ values ≤ 100000\n-1 ≤ tailTo < n",
    examples: [
      { in: "4\n3 2 0 -4\n1", why: "The tail -4 points back to 2." },
      { in: "1\n1\n-1", why: "No cycle." },
    ],
    tests: ["1\n1\n0", "2\n1 2\n0", "2\n1 2\n-1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(1000, 3000); return `${arrIn(r.arr(n, -100000, 100000))}\n${r.bool(0.5) ? -1 : r.int(0, n - 1)}`; },
    solve(inp) { const t = tokens(inp); t.arr(); return bool(t.int() >= 0); },
    editorial: `Floyd's tortoise and hare: slow moves one step, fast two steps. If fast reaches null there is no cycle. If there is a cycle, fast gains one step per move inside it and must land on slow. O(n) time, O(1) memory.`,
  },
  {
    lc: "linked-list-cycle-ii", title: "Linked List Cycle II", diff: "M", topics: ["Linked List", "Two Pointers", "Hash Table"],
    statement: `A linked list may end in a cycle: the tail points back to the node at index tailTo (-1 for no cycle). Build the list from the input, including the cycle.

Find the node where the cycle begins by walking the list, and print its index, or -1 if there is no cycle. Use O(1) extra memory.`,
    reads: [["head", "list"], ["tailTo", "int"]],
    output: "The index of the first node of the cycle, or -1.",
    constraints: "1 ≤ n ≤ 3000\n-100000 ≤ values ≤ 100000\n-1 ≤ tailTo < n",
    examples: [
      { in: "4\n3 2 0 -4\n1", why: "The cycle starts at the node with value 2." },
      { in: "2\n1 2\n0", why: "The tail points to the head." },
    ],
    tests: ["1\n1\n-1", "1\n1\n0", "3\n5 5 5\n2"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(1000, 3000); return `${arrIn(r.arr(n, -100000, 100000))}\n${r.bool(0.3) ? -1 : r.int(0, n - 1)}`; },
    solve(inp) { const t = tokens(inp); t.arr(); return String(t.int()); },
    editorial: `Run slow/fast pointers until they meet (or fast hits null: no cycle). Then move one pointer back to the head and advance both one step at a time; they meet exactly at the start of the cycle. Why: if the start is a steps from the head and the meeting point b steps into the cycle of length c, then 2(a + b) = a + b + kc, so a = kc - b: walking a steps from the meeting point lands on the start. To print the index, count the steps from the head. O(n), O(1) memory.`,
  },
  {
    lc: "reverse-nodes-in-k-group", title: "Reverse Nodes in k-Group", diff: "H", topics: ["Linked List", "Recursion"],
    statement: `Reverse the nodes of the list k at a time: the first k nodes are reversed, then the next k, and so on. If fewer than k nodes remain at the end, they stay as they are.

Change the links, not the values, using O(1) extra memory.`,
    reads: [["head", "list"], ["k", "int"]],
    output: LIST_FMT,
    constraints: "1 ≤ k ≤ n ≤ 3000\n0 ≤ values ≤ 1000",
    examples: [
      { in: "5\n1 2 3 4 5\n2", why: "Groups 1 2 | 3 4 | 5 become 2 1 | 4 3 | 5." },
      { in: "5\n1 2 3 4 5\n3", why: "1 2 3 becomes 3 2 1; 4 5 is too short and stays." },
    ],
    tests: ["1\n1\n1", "4\n1 2 3 4\n4", "6\n1 2 3 4 5 6\n1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 9) : r.int(1000, 3000); return `${arrIn(r.arr(n, 0, 1000))}\n${r.int(1, i % 2 ? n : Math.min(n, 10))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); const out = []; for (let i = 0; i < a.length; i += k) { const g = a.slice(i, i + k); out.push(...(g.length === k ? g.reverse() : g)); } return listOut(out); },
    editorial: `Use a dummy node and a pointer groupPrev to the node before the current group. Check that k nodes follow; if not, stop. Otherwise reverse those k nodes in place (standard reversal, stopping after k), then connect groupPrev.next to the new group head and the old group head (now the group tail) to the rest, and move groupPrev to that tail. O(n), O(1) memory.`,
  },
  {
    lc: "rotate-list", title: "Rotate List", diff: "M", topics: ["Linked List", "Two Pointers"],
    statement: `Rotate the list to the right by k places: in one rotation the last node moves to the front. k can be much larger than the length of the list.`,
    reads: [["head", "list"], ["k", "int"]],
    output: LIST_FMT,
    constraints: "0 ≤ n ≤ 3000\n-100 ≤ values ≤ 100\n0 ≤ k ≤ 2000000000",
    examples: [
      { in: "5\n1 2 3 4 5\n2", why: "5 1 2 3 4, then 4 5 1 2 3." },
      { in: "3\n0 1 2\n4", why: "Four rotations of three nodes equal one: 2 0 1." },
    ],
    tests: ["0\n\n5", "1\n1\n2000000000", "3\n1 2 3\n3"],
    gen: (r, i) => `${arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(1000, 3000), -100, 100))}\n${r.int(0, i % 2 ? 20 : 2000000000)}`,
    solve(inp) { const t = tokens(inp); const a = t.arr(); const k = t.int(); if (!a.length) return "null"; const s = k % a.length; return listOut(a.slice(a.length - s).concat(a.slice(0, a.length - s))); },
    editorial: `Walk the list once to get its length n and its tail. Reduce k = k mod n; if it is 0 nothing changes. Otherwise connect the tail to the head (a ring), walk n - k - 1 steps from the head to find the new tail, make its next the new head, and cut the ring there. O(n), O(1) memory.`,
  },
  {
    lc: "merge-two-sorted-lists", title: "Merge Two Sorted Lists", diff: "E", topics: ["Linked List", "Recursion"],
    statement: `Two linked lists are sorted in non-decreasing order. Merge them into one sorted list by splicing their nodes together (no new nodes needed), and print it.`,
    reads: [["list1", "list"], ["list2", "list"]],
    output: LIST_FMT,
    constraints: "0 ≤ lengths ≤ 1500\n-100 ≤ values ≤ 100\nBoth lists are sorted.",
    examples: [
      { in: "3\n1 2 4\n3\n1 3 4", why: "1 1 2 3 4 4." },
      { in: "0\n\n0\n", why: "Both lists are empty." },
    ],
    tests: ["0\n\n1\n0", "2\n5 5\n0\n", "3\n1 2 3\n3\n4 5 6"],
    gen: (r, i) => `${arrIn(sorted(r.arr(i < 3 ? r.int(0, 5) : r.int(300, 1500), -100, 100)))}\n${arrIn(sorted(r.arr(i < 3 ? r.int(0, 5) : r.int(300, 1500), -100, 100)))}`,
    solve(inp) { const t = tokens(inp); return listOut(sorted(t.arr().concat(t.arr()))); },
    editorial: `Use a dummy head and a tail pointer. While both lists have nodes, attach the smaller head to tail and advance that list. Then attach whatever remains of the other list. O(m + n) time, O(1) extra memory. A recursive version is shorter but uses O(m + n) stack.`,
  },
  {
    lc: "merge-k-sorted-lists", title: "Merge k Sorted Lists", diff: "H", topics: ["Linked List", "Heap (Priority Queue)", "Divide and Conquer"],
    statement: `You are given k linked lists, each sorted in non-decreasing order. Merge them all into one sorted list and print it.

Merging the lists one after the other into a growing result is slow when k is large; aim for O(N log k) where N is the total number of nodes.`,
    input: "A line with k. Then for each list: a line with its length, and a line with its values (an empty line for length 0).",
    reads: null,
    output: LIST_FMT,
    constraints: "0 ≤ k ≤ 1000\n0 ≤ each length ≤ 500, total length ≤ 3000\n-10000 ≤ values ≤ 10000\nEvery list is sorted.",
    examples: [
      { in: "3\n3\n1 4 5\n3\n1 3 4\n2\n2 6", why: "All eight values in order." },
      { in: "0", why: "No lists: the result is empty." },
    ],
    tests: ["1\n0\n", "2\n0\n\n1\n-3", "3\n1\n5\n1\n5\n1\n5"],
    gen: (r, i) => { const k = i < 3 ? r.int(1, 5) : r.int(10, 300); let total = 0; const parts = []; for (let j = 0; j < k; j++) { const n = Math.min(r.int(0, i < 3 ? 4 : 20), 3000 - total); total += n; parts.push(arrIn(sorted(r.arr(n, -10000, 10000)))); } return `${k}\n${parts.join("\n")}`; },
    solve(inp) { const t = tokens(inp); const k = t.int(); let all = []; for (let j = 0; j < k; j++) all = all.concat(t.arr()); return listOut(sorted(all)); },
    editorial: `Put the head of every non-empty list into a min-heap keyed by value. Repeatedly pop the smallest node, append it to the result, and push its next node if there is one. Each of the N nodes goes through the heap once: O(N log k). Alternatively merge the lists in pairs, halving their number each round (divide and conquer), also O(N log k).`,
  },
  {
    lc: "sort-list", title: "Sort List", diff: "M", topics: ["Linked List", "Sorting", "Merge Sort"],
    statement: `Sort a linked list in ascending order and print it.

Aim for O(n log n) time. Merge sort fits linked lists well, because merging needs no extra array.`,
    reads: [["head", "list"]],
    output: LIST_FMT,
    constraints: "0 ≤ n ≤ 2500\n-100000 ≤ values ≤ 100000",
    examples: [
      { in: "4\n4 2 1 3", why: "1 2 3 4." },
      { in: "5\n-1 5 3 4 0", why: "-1 0 3 4 5." },
    ],
    tests: ["0\n", "1\n3", "3\n2 2 1"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 9) : r.int(1000, 2500), -100000, 100000)),
    solve(inp) { return listOut(sorted(tokens(inp).arr())); },
    editorial: `Merge sort: split the list in the middle (slow/fast pointers, then cut after slow), sort both halves recursively, and merge the two sorted halves as in "Merge Two Sorted Lists". O(n log n) time and O(log n) recursion stack. A bottom-up version that merges runs of size 1, 2, 4, … needs O(1) extra memory.`,
  },
  {
    lc: "copy-list-with-random-pointer", title: "Copy List with Random Pointer", diff: "M", topics: ["Linked List", "Hash Table"],
    statement: `Each node of this linked list has a value, a next pointer and a random pointer, which points to any node of the list or is null. Build the list from the input, then make a deep copy: brand-new nodes whose next and random pointers point to new nodes in the same pattern. No pointer of the copy may lead to an original node.

Print the copy by walking it.`,
    input: "A line with n, then a line with the n values from head to tail. Then a line with n again, and a line with n numbers: for each node, the index of the node its random pointer points to, or -1 for null.",
    reads: [["values", "arr"], ["random", "arr"]],
    helpers: ["list"],
    output: "n lines, one per node of the copy from head to tail: its value and the index of its random target (or -1), separated by a space.",
    constraints: "1 ≤ n ≤ 1000\n-10000 ≤ values ≤ 10000\n-1 ≤ random[i] < n",
    examples: [
      { in: "5\n7 13 11 10 1\n5\n-1 0 4 2 0", why: "The copy has the same values and the same random pattern." },
      { in: "2\n1 2\n2\n1 1", why: "Both random pointers point to the second node." },
    ],
    tests: ["1\n5\n1\n-1", "1\n5\n1\n0", "3\n3 3 3\n3\n-1 0 -1"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 6) : r.int(300, 1000); return `${arrIn(r.arr(n, -10000, 10000))}\n${arrIn(Array.from({ length: n }, () => (r.bool(0.2) ? -1 : r.int(0, n - 1))))}`; },
    solve(inp) { const t = tokens(inp); const v = t.arr(), rnd = t.arr(); return v.map((x, i) => `${x} ${rnd[i]}`).join("\n"); },
    editorial: `With a hash map: first pass, create a copy of every node and map original → copy. Second pass, set copy.next = map[orig.next] and copy.random = map[orig.random]. O(n) time and memory.

With O(1) extra memory: weave each copy right after its original (A → A' → B → B' …), set A'.random = A.random.next, then unweave the two lists. To print random indices, remember each copied node's position (for example in a map from node to index).`,
  },
  {
    lc: "power-of-two", title: "Power of Two", diff: "E", topics: ["Math", "Bit Manipulation"],
    statement: `Decide whether the integer n is a power of two, that is n = 2^x for some integer x ≥ 0.

Can you do it without loops or recursion?`,
    reads: [["n", "int"]],
    output: "true or false.",
    constraints: "-2147483648 ≤ n ≤ 2147483647",
    examples: [
      { in: "16", why: "16 = 2^4." },
      { in: "3", why: "3 is not a power of two." },
    ],
    tests: ["1", "0", "-16", "-2147483648", "1073741824", "2147483647"],
    gen: (r) => String(r.bool() ? 2 ** r.int(0, 30) : r.int(-100, 2147483647)),
    solve(inp) { const n = tokens(inp).int(); return bool(n > 0 && (n & (n - 1)) === 0); },
    editorial: `A power of two has exactly one bit set. For such n, n - 1 has all lower bits set and n & (n - 1) == 0. So the answer is n > 0 && (n & (n - 1)) == 0. O(1).`,
  },
  {
    lc: "number-of-1-bits", title: "Number of 1 Bits", diff: "E", topics: ["Bit Manipulation"],
    statement: `Given a non-negative integer n that fits in 32 bits, count the 1s in its binary representation (its set bits).`,
    reads: [["n", "long"]],
    output: "The number of set bits.",
    constraints: "0 ≤ n ≤ 4294967295",
    examples: [
      { in: "11", why: "11 is 1011 in binary: three 1s." },
      { in: "128", why: "128 is 10000000: one 1." },
    ],
    tests: ["0", "4294967295", "2147483648", "2147483645"],
    gen: (r) => String(r.int(1, 4294967295)),
    solve(inp) { let n = BigInt(tokens(inp).str()); let c = 0; while (n) { c += Number(n & 1n); n >>= 1n; } return String(c); },
    editorial: `Brian Kernighan's trick: n & (n - 1) clears the lowest set bit, so repeat it until n is 0 and count the steps. The number of steps equals the number of set bits. Values above 2^31 - 1 need a 64-bit or unsigned type when reading.`,
  },
  {
    lc: "minimum-bit-flips-to-convert-number", title: "Minimum Bit Flips to Convert Number", diff: "E", topics: ["Bit Manipulation"],
    statement: `A bit flip changes one bit of a number from 0 to 1 or from 1 to 0. Find the minimum number of bit flips that turn start into goal.`,
    input: "A line with start.\nA line with goal.",
    reads: [["start", "int"], ["goal", "int"]],
    output: "The minimum number of flips.",
    constraints: "0 ≤ start, goal ≤ 1000000000",
    examples: [
      { in: "10\n7", why: "1010 and 0111 differ in three bits." },
      { in: "3\n4", why: "011 and 100 differ in all three bits." },
    ],
    tests: ["0\n0", "0\n1000000000", "123456789\n123456789"],
    gen: (r) => `${r.int(0, 1000000000)}\n${r.int(0, 1000000000)}`,
    solve(inp) { const t = tokens(inp); let x = t.int() ^ t.int(); let c = 0; while (x) { c += x & 1; x >>>= 1; } return String(c); },
    editorial: `The bits that must flip are exactly those where start and goal differ, i.e. the set bits of start XOR goal. Count them (with n & (n - 1) or a built-in popcount). O(number of bits).`,
  },
  {
    lc: "single-number", title: "Single Number", diff: "E", topics: ["Array", "Bit Manipulation"],
    statement: `Every value in nums appears exactly twice, except one value that appears once. Find it in linear time with O(1) extra memory.`,
    reads: [["nums", "arr"]],
    output: "The value that appears once.",
    constraints: "1 ≤ n ≤ 2999, n is odd\n-30000 ≤ nums[i] ≤ 30000",
    examples: [
      { in: "3\n2 2 1", why: "1 has no partner." },
      { in: "5\n4 1 2 1 2", why: "4 appears once." },
    ],
    tests: ["1\n-7", "3\n0 5 0"],
    gen: (r, i) => { const v = r.distinct(i < 3 ? r.int(1, 5) : r.int(500, 1400), -30000, 30000); const s = v.pop(); return arrIn(r.shuffle([s, ...v, ...v])); },
    solve(inp) { return String(tokens(inp).arr().reduce((x, y) => x ^ y, 0)); },
    editorial: `XOR all numbers together. x ^ x = 0 and x ^ 0 = x, and XOR is commutative, so every pair cancels and the single value remains. O(n) time, O(1) memory.`,
  },
  {
    lc: "single-number-ii", title: "Single Number II", diff: "M", topics: ["Array", "Bit Manipulation"],
    statement: `Every value in nums appears exactly three times, except one value that appears once. Find it in linear time with O(1) extra memory.`,
    reads: [["nums", "arr"]],
    output: "The value that appears once.",
    constraints: "1 ≤ n ≤ 1700\n-2147483648 ≤ nums[i] ≤ 2147483647",
    examples: [
      { in: "4\n2 2 3 2", why: "3 appears once." },
      { in: "7\n0 1 0 1 0 1 99", why: "99 appears once." },
    ],
    tests: ["1\n-2147483648", "4\n-1 -1 -1 5", "4\n7 -2147483648 -2147483648 -2147483648"],
    gen: (r, i) => { const v = r.distinct(i < 3 ? r.int(1, 4) : r.int(300, 550), -2147483648, 2147483647); const s = v.pop(); return arrIn(r.shuffle([s, ...v, ...v, ...v])); },
    solve(inp) { const c = new Map(); for (const x of tokens(inp).arr()) c.set(x, (c.get(x) || 0) + 1); for (const [x, k] of c) if (k === 1) return String(x); return null; },
    editorial: `Count bits: for each of the 32 bit positions, add up that bit over all numbers; the total mod 3 is the bit of the single value (copies that appear three times contribute a multiple of 3). Rebuild the number from those bits, taking care of the sign bit. O(32 n). A clever two-variable state machine (ones, twos) does the same in one pass.`,
  },
  {
    lc: "single-number-iii", title: "Single Number III", diff: "M", topics: ["Array", "Bit Manipulation"],
    statement: `In nums exactly two values appear once and every other value appears exactly twice. Find the two single values in linear time with O(1) extra memory.`,
    reads: [["nums", "arr"]],
    output: "The two values that appear once, in increasing order.",
    constraints: "2 ≤ n ≤ 1700\n-2147483648 ≤ nums[i] ≤ 2147483647",
    examples: [
      { in: "6\n1 2 1 3 2 5", why: "3 and 5 appear once." },
      { in: "2\n-1 0", why: "Both appear once." },
    ],
    tests: ["2\n-2147483648 2147483647", "4\n7 7 0 1"],
    gen: (r, i) => { const v = r.distinct(i < 3 ? r.int(2, 5) : r.int(300, 800), -2147483648, 2147483647); const a = v.pop(), b = v.pop(); return arrIn(r.shuffle([a, b, ...v, ...v])); },
    solve(inp) { const c = new Map(); for (const x of tokens(inp).arr()) c.set(x, (c.get(x) || 0) + 1); return join(sorted([...c].filter(([, k]) => k === 1).map(([x]) => x))); },
    editorial: `XOR everything to get x = a ^ b (non-zero, because a ≠ b). Take any set bit of x, for example the lowest: x & -x. a and b differ in that bit, so split all numbers into two groups by it; pairs stay together, and each group XORs down to one of the answers. O(n), O(1) memory. Watch out for overflow of -x when x is the smallest 32-bit value (use 64-bit or unsigned).`,
  },
  {
    lc: "divide-two-integers", title: "Divide Two Integers", diff: "M", topics: ["Math", "Bit Manipulation"],
    statement: `Divide dividend by divisor without using multiplication, division or the modulo operator. The quotient is truncated toward zero (8.7 becomes 8, -2.3 becomes -2).

Work in the 32-bit signed range: if the true quotient is greater than 2147483647, print 2147483647.`,
    input: "A line with dividend.\nA line with divisor.",
    reads: [["dividend", "int"], ["divisor", "int"]],
    output: "The truncated quotient, clamped to 2147483647.",
    constraints: "-2147483648 ≤ dividend, divisor ≤ 2147483647\ndivisor ≠ 0",
    examples: [
      { in: "10\n3", why: "10 / 3 = 3.33…, truncated to 3." },
      { in: "7\n-3", why: "-2.33… is truncated toward zero: -2." },
    ],
    tests: ["-2147483648\n-1", "-2147483648\n1", "2147483647\n1", "0\n5", "-2147483648\n2", "1\n-2147483648"],
    gen: (r, i) => `${r.int(-2147483648, 2147483647)}\n${(r.bool() ? 1 : -1) * r.int(1, i % 2 ? 100 : 2147483647)}`,
    solve(inp) { const t = tokens(inp); const a = BigInt(t.str()), b = BigInt(t.str()); let q = a / b; if (q > 2147483647n) q = 2147483647n; return String(q); },
    editorial: `Work with negative numbers (the negative range is one larger, so -2147483648 fits) or with 64-bit values. Handle -2147483648 / -1 first (clamp). Then repeatedly subtract the largest divisor · 2^k that still fits, found by doubling the divisor with shifts, and add 2^k to the quotient. Each round takes O(log) doublings, so the total is O(log² n). Fix the sign at the end.`,
  },
];
