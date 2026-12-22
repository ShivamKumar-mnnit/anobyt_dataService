"use strict";
const { tokens, lines, arrIn, matIn, join } = require("../lib");

const readMat = (t) => { const R = t.int(), C = t.int(); return Array.from({ length: R }, () => t.ints(C)); };
const prefixFn = (s) => { const p = new Int32Array(s.length); for (let i = 1; i < s.length; i++) { let k = p[i - 1]; while (k && s[i] !== s[k]) k = p[k - 1]; if (s[i] === s[k]) k++; p[i] = k; } return p; };
const find = (h, n) => { if (!n.length) return 0; const p = prefixFn(n); let k = 0; for (let i = 0; i < h.length; i++) { while (k && h[i] !== n[k]) k = p[k - 1]; if (h[i] === n[k]) k++; if (k === n.length) return i - n.length + 1; } return -1; };

/** Binary trie over 31-bit numbers. */
function xorTrie() { const ch = [[0, 0]]; return { add(x) { let v = 0; for (let b = 30; b >= 0; b--) { const bit = (x >> b) & 1; if (!ch[v][bit]) { ch.push([0, 0]); ch[v][bit] = ch.length - 1; } v = ch[v][bit]; } }, best(x) { let v = 0, r = 0; for (let b = 30; b >= 0; b--) { const want = 1 - ((x >> b) & 1); if (ch[v][want]) { r |= 1 << b; v = ch[v][want]; } else v = ch[v][1 - want]; } return r; } }; }

module.exports = [
  {
    lc: "implement-trie-prefix-tree", title: "Implement Trie (Prefix Tree)", diff: "M", topics: ["Hash Table", "String", "Design", "Trie"],
    statement: `Build a trie (prefix tree) of words that supports:
- insert w: add the word w;
- search w: print true if w was inserted before, else false;
- startsWith p: print true if some inserted word starts with p, else false.`,
    input: "A line with q, then q lines, one operation each.",
    reads: null,
    output: "One line (true or false) for every search and startsWith.",
    constraints: "1 ≤ q ≤ 1500\n1 ≤ word length ≤ 12\nLower-case letters.",
    examples: [
      { in: "6\ninsert apple\nsearch apple\nsearch app\nstartsWith app\ninsert app\nsearch app", why: "app is only a prefix until it is inserted." },
      { in: "3\nstartsWith a\ninsert b\nstartsWith b", why: "Nothing starts with a; b starts with b." },
    ],
    tests: ["1\nsearch a", "3\ninsert ab\nsearch a\nstartsWith ab"],
    gen: (r, i) => { const q = i < 3 ? r.int(1, 10) : r.int(600, 1500); const words = []; const ops = []; for (let k = 0; k < q; k++) { const c = r.int(0, 2); if (c === 0 || !words.length) { const w = words.length && r.bool(0.5) ? r.pick(words).slice(0, r.int(1, 6)) + r.str(r.int(0, 5), "abc") : r.str(r.int(1, 8), "abc"); words.push(w); ops.push(`insert ${w}`); } else { const base = r.bool(0.7) ? r.pick(words) : r.str(r.int(1, 8), "abc"); const w = r.bool(0.5) ? base.slice(0, r.int(1, base.length)) : base; ops.push(`${c === 1 ? "search" : "startsWith"} ${w}`); } } return `${q}\n${ops.join("\n")}`; },
    solve(inp) { const L = lines(inp); const q = Number(L[0]); const root = {}; const out = []; for (let k = 1; k <= q; k++) { const [op, w] = L[k].trim().split(" "); let v = root; if (op === "insert") { for (const c of w) v = v[c] || (v[c] = {}); v.$ = true; continue; } let ok = true; for (const c of w) { v = v[c]; if (!v) { ok = false; break; } } out.push(String(ok && (op === "startsWith" || !!v.$))); } return out.join("\n"); },
    editorial: `Each node has up to 26 children and an end-of-word flag. insert walks down from the root, creating missing children, and marks the last node. search walks down and needs every child to exist and the last node to be marked; startsWith only needs the path to exist. Each operation is O(length of the word).`,
  },
  {
    lc: "maximum-xor-of-two-numbers-in-an-array", title: "Maximum XOR of Two Numbers in an Array", diff: "M", topics: ["Array", "Hash Table", "Bit Manipulation", "Trie"],
    statement: `Print the largest value of nums[i] XOR nums[j] over all pairs of indices with 0 ≤ i ≤ j < n.`,
    reads: [["nums", "arr"]],
    output: "The maximum XOR.",
    constraints: "1 ≤ n ≤ 2000\n0 ≤ nums[i] < 2^31",
    examples: [
      { in: "6\n3 10 5 25 2 8", why: "5 XOR 25 = 28." },
      { in: "1\n7", why: "Only 7 XOR 7 = 0." },
    ],
    tests: ["2\n0 0", "2\n0 2147483647", "3\n1 2 4"],
    gen: (r, i) => arrIn(r.arr(i < 3 ? r.int(1, 8) : r.int(500, 2000), 0, i % 2 ? 2147483647 : 1000)),
    solve(inp) { const a = tokens(inp).arr(); const t = xorTrie(); let best = 0; for (const x of a) { t.add(x); best = Math.max(best, t.best(x)); } return String(best); },
    brute(inp) { const a = tokens(inp).arr(); let b = 0; for (let i = 0; i < a.length; i++) for (let j = i; j < a.length; j++) b = Math.max(b, (a[i] ^ a[j]) >>> 0); return String(b); },
    editorial: `Insert the numbers into a binary trie from the highest bit (bit 30) down. For each number, walk the trie preferring at every bit the child with the opposite bit: each such choice sets that bit of the XOR, and higher bits matter more than all lower bits together, so the greedy walk finds the best partner. O(31 · n).`,
  },
  {
    lc: "maximum-xor-with-an-element-from-array", title: "Maximum XOR With an Element From Array", diff: "H", topics: ["Array", "Bit Manipulation", "Trie"],
    statement: `You are given nums and queries "x m". For each query print the largest value of x XOR nums[j] over the elements with nums[j] ≤ m, or -1 if every element is larger than m.`,
    input: "A line with n, then a line with the n numbers of nums. Then a line with q and 2, then q lines \"x m\".",
    reads: [["nums", "arr"], ["queries", "matrix"]],
    output: "The q answers on one line, separated by spaces.",
    constraints: "1 ≤ n, q ≤ 700\n0 ≤ nums[j], x, m ≤ 1000000000",
    examples: [
      { in: "5\n0 1 2 3 4\n3 2\n3 1\n1 3\n5 6", why: "3 XOR 0 = 3; 1 XOR 2 = 3; 5 XOR 2 = 7." },
      { in: "3\n5 9 12\n2 2\n4 4\n8 9", why: "No element is ≤ 4; 8 XOR 5 = 13." },
    ],
    tests: ["1\n0\n1 2\n0 0", "2\n7 8\n2 2\n1 6\n15 100"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 6) : r.int(300, 700), q = i < 3 ? r.int(1, 6) : r.int(300, 700); const V = i % 2 ? 1000000000 : 1000; return `${arrIn(r.arr(n, 0, V))}\n${matIn(Array.from({ length: q }, () => [r.int(0, V), r.int(0, V)]))}`; },
    solve(inp) { const t = tokens(inp); const a = t.arr().sort((x, y) => x - y); const qs = readMat(t).map(([x, m], k) => [x, m, k]).sort((p, q) => p[1] - q[1]); const tr = xorTrie(); const ans = Array(qs.length); let j = 0; for (const [x, m, k] of qs) { while (j < a.length && a[j] <= m) tr.add(a[j++]); ans[k] = j ? tr.best(x) : -1; } return join(ans); },
    brute(inp) { const t = tokens(inp); const a = t.arr(); return join(readMat(t).map(([x, m]) => { let b = -1; for (const v of a) if (v <= m) b = Math.max(b, (x ^ v) >>> 0); return b; })); },
    editorial: `Answer the queries offline. Sort nums, and sort the queries by m. Sweep the queries in that order, inserting into a binary trie every number ≤ the current m; then the usual greedy walk (prefer the opposite bit at each level) gives the best XOR with x, or -1 if nothing has been inserted. Put the answers back in the original order. O((n + q) · 31 + sorting).`,
  },
  {
    lc: "reverse-words-in-a-string", title: "Reverse Words in a String", diff: "M", topics: ["Two Pointers", "String"],
    statement: `The line s holds words separated by spaces; it may have leading or trailing spaces and several spaces between words. Print the words in reverse order, separated by single spaces, with no spaces at the ends.`,
    reads: [["s", "str"]],
    output: "The words in reverse order.",
    constraints: "1 ≤ |s| ≤ 10000\ns has letters, digits and spaces, with at least one word.",
    examples: [
      { in: "the sky is blue", why: "Four words reversed." },
      { in: "  hello   world  ", why: "Extra spaces disappear." },
    ],
    tests: ["a", "   x   ", "a b  c   d"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 5) : r.int(300, 1500); return " ".repeat(r.int(0, 3)) + Array.from({ length: n }, () => r.str(r.int(1, 6), "abcdefgh0123")).map((w) => w + " ".repeat(r.int(0, 2))).join(" "); },
    solve(inp) { return lines(inp)[0].split(" ").filter(Boolean).reverse().join(" "); },
    editorial: `Split on spaces, drop the empty pieces, reverse the list and join with single spaces. O(n). In a language with mutable strings you can also do it in place: reverse the whole string, then reverse each word, then squeeze the spaces.`,
  },
  {
    lc: "minimum-add-to-make-parentheses-valid", title: "Minimum Add to Make Parentheses Valid", diff: "M", topics: ["String", "Stack", "Greedy"],
    statement: `s is made of '(' and ')'. In one move you may insert a single parenthesis anywhere. Print the fewest moves needed to make s a valid (balanced) parentheses string.`,
    reads: [["s", "word"]],
    output: "The minimum number of insertions.",
    constraints: "1 ≤ |s| ≤ 10000",
    examples: [
      { in: "())", why: "Add one '(' at the front." },
      { in: "(((", why: "Three ')' are missing." },
    ],
    tests: ["(", ")", "()", ")(", "()))(("],
    gen: (r, i) => r.str(i < 3 ? r.int(1, 10) : r.int(2000, 10000), "()"),
    solve(inp) { let open = 0, add = 0; for (const c of inp.trim()) { if (c === "(") open++; else if (open) open--; else add++; } return String(open + add); },
    editorial: `Scan left to right counting unmatched '('. A ')' with nothing to match needs an inserted '(' (count it). At the end, every '(' still open needs a ')'. The answer is the sum of both counts. O(n), O(1) space.`,
  },
  {
    lc: "count-and-say", title: "Count and Say", diff: "M", topics: ["String"],
    statement: `The sequence starts with term 1 = "1". Each next term describes the previous one by reading it out in groups of equal digits: for each group, write how many digits it has and then the digit. For example, "3322251" reads as two 3s, three 2s, one 5, one 1, giving "23321511".

Print term n.`,
    reads: [["n", "int"]],
    output: "Term n of the sequence.",
    constraints: "1 ≤ n ≤ 30",
    examples: [
      { in: "1", why: "The first term." },
      { in: "5", why: "1 → 11 → 21 → 1211 → 111221." },
    ],
    tests: ["2", "30", "10", "20"],
    gen: (r) => String(r.int(3, 29)),
    solve(inp) { const n = tokens(inp).int(); let s = "1"; for (let k = 1; k < n; k++) { let t = ""; for (let i = 0; i < s.length;) { let j = i; while (j < s.length && s[j] === s[i]) j++; t += (j - i) + s[i]; i = j; } s = t; } return s; },
    editorial: `Just simulate: from term k build term k + 1 by scanning runs of equal digits and appending the run length and the digit. The terms grow by about 30% each step, so even term 30 has only a few thousand digits. Use a string builder.`,
  },
  {
    lc: "repeated-string-match", title: "Repeated String Match", diff: "M", topics: ["String", "String Matching"],
    statement: `Print the smallest number of times a must be repeated (concatenated with itself) so that b becomes a substring of the result, or -1 if that never happens.`,
    reads: [["a", "word"], ["b", "word"]],
    output: "The minimum number of repetitions, or -1.",
    constraints: "1 ≤ |a|, |b| ≤ 5000\nLower-case letters.",
    examples: [
      { in: "abcd\ncdabcdab", why: "abcdabcdabcd (3 copies) contains cdabcdab." },
      { in: "ab\nba", why: "abab contains ba." },
    ],
    tests: ["a\na", "a\naa", "abc\nd", "abc\ncabcab", "aaab\nba"],
    gen: (r, i) => { const a = r.str(i < 3 ? r.int(1, 5) : r.int(1, 400), i % 2 ? "ab" : "abc"); const big = a.repeat(Math.ceil(5200 / a.length) + 2); const st = r.int(0, a.length - 1); let b = big.slice(st, st + (i < 3 ? r.int(1, 12) : r.int(1, 5000))); if (r.bool(0.3)) { const p = r.int(0, b.length - 1); b = b.slice(0, p) + "c" + b.slice(p + 1); } return `${a}\n${b}`; },
    solve(inp) { const t = tokens(inp); const a = t.str(), b = t.str(); const k = Math.ceil(b.length / a.length); for (const c of [k, k + 1]) if (find(a.repeat(c), b) >= 0) return String(c); return "-1"; },
    brute(inp) { const t = tokens(inp); const a = t.str(), b = t.str(); for (let c = 1; c <= Math.ceil(b.length / a.length) + 2; c++) if (a.repeat(c).includes(b)) return String(c); return "-1"; },
    editorial: `b has to fit inside the repeated string, so at least k = ceil(|b| / |a|) copies are needed. If b occurs at all, it starts within the first copy of a, so k + 1 copies always suffice. Test k and k + 1 with a linear-time search (KMP or Z-function); otherwise answer -1. O(|a| + |b|).`,
  },
  {
    lc: "find-the-index-of-the-first-occurrence-in-a-string", title: "Find the Index of the First Occurrence in a String", diff: "E", topics: ["Two Pointers", "String", "String Matching"],
    statement: `Print the index of the first occurrence of needle in haystack, or -1 if needle does not occur.`,
    reads: [["haystack", "word"], ["needle", "word"]],
    output: "The 0-based index of the first occurrence, or -1.",
    constraints: "1 ≤ |haystack|, |needle| ≤ 10000\nLower-case letters.",
    examples: [
      { in: "mississippi\nissip", why: "It starts at index 4." },
      { in: "hello\nworld", why: "No occurrence." },
    ],
    tests: ["a\na", "a\nab", "aaaaab\naab", "abc\nc"],
    gen: (r, i) => { const al = i % 2 ? "ab" : "abc"; const h = r.str(i < 3 ? r.int(1, 10) : r.int(3000, 10000), al); if (r.bool(0.6)) { const s = r.int(0, h.length - 1); return `${h}\n${h.slice(s, s + r.int(1, i < 3 ? 4 : 30))}`; } return `${h}\n${r.str(r.int(1, i < 3 ? 4 : 20), al)}`; },
    solve(inp) { const t = tokens(inp); return String(find(t.str(), t.str())); },
    brute(inp) { const t = tokens(inp); return String(t.str().indexOf(t.str())); },
    editorial: `Trying every start position and comparing is O(n · m), which is fine here. The linear-time way is KMP: build the prefix function of the needle (for each prefix, the longest proper prefix that is also its suffix) and scan the haystack, falling back through the prefix function on a mismatch. O(n + m).`,
  },
  {
    lc: "shortest-palindrome", title: "Shortest Palindrome", diff: "H", topics: ["String", "Rolling Hash", "String Matching"],
    statement: `You may add characters only in front of s. Print the shortest palindrome you can make this way.`,
    reads: [["s", "str"]],
    output: "The shortest palindrome (an empty line if s is empty).",
    allowEmpty: true,
    constraints: "0 ≤ |s| ≤ 9000\nLower-case letters.",
    examples: [
      { in: "aacecaaa", why: "Add one a in front: aaacecaaa." },
      { in: "abcd", why: "Add dcb in front: dcbabcd." },
    ],
    tests: ["", "a", "aa", "ab", "aabba"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 10) : r.int(2000, 9000); if (r.bool(0.5)) { const half = r.str(Math.floor(n / 3), "ab"); return half + [...half].reverse().join("") + r.str(r.int(0, n / 3), "ab"); } return r.str(n, i % 2 ? "ab" : "abc"); },
    solve(inp) { const s = lines(inp)[0].trim(); if (!s.length) return ""; const rev = [...s].reverse().join(""); const p = prefixFn(s + "#" + rev); const k = p[p.length - 1]; return rev.slice(0, s.length - k) + s; },
    brute(inp) { const s = lines(inp)[0].trim(); if (s.length > 200) return this.solve(inp); for (let k = s.length; k >= 0; k--) { const pre = s.slice(0, k); if (pre === [...pre].reverse().join("")) return [...s.slice(k)].reverse().join("") + s; } return ""; },
    editorial: `We need the longest prefix of s that is already a palindrome; the rest, reversed, goes in front. That prefix is the longest prefix of s that equals a suffix of reverse(s), which the KMP prefix function of s + "#" + reverse(s) gives in its last entry. O(n).`,
  },
  {
    lc: "longest-happy-prefix", title: "Longest Happy Prefix", diff: "H", topics: ["String", "Rolling Hash", "String Matching"],
    statement: `A happy prefix of s is a non-empty prefix that is also a suffix of s, but is not s itself. Print the longest happy prefix, or an empty line if there is none.`,
    reads: [["s", "word"]],
    output: "The longest happy prefix (possibly an empty line).",
    allowEmpty: true,
    constraints: "1 ≤ |s| ≤ 15000\nLower-case letters.",
    examples: [
      { in: "abcab", why: "ab is both a prefix and a suffix." },
      { in: "ababab", why: "abab: prefix and suffix may overlap." },
    ],
    tests: ["a", "aa", "abc", "aaaaa"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 12) : r.int(3000, 15000); if (r.bool(0.6)) { const base = r.str(r.int(1, i < 3 ? 4 : 400), "ab"); return base.repeat(Math.ceil(n / base.length)).slice(0, n); } return r.str(n, "ab"); },
    solve(inp) { const s = inp.trim(); const p = prefixFn(s); return s.slice(0, p[s.length - 1]); },
    brute(inp) { const s = inp.trim(); if (s.length > 300) return this.solve(inp); for (let k = s.length - 1; k > 0; k--) if (s.slice(0, k) === s.slice(s.length - k)) return s.slice(0, k); return ""; },
    editorial: `This is exactly the last value of the KMP prefix function: pi[i] is the length of the longest proper prefix of s[0..i] that is also its suffix. Compute pi in O(n) and print the first pi[n - 1] characters. Rolling hashes comparing every prefix with the suffix of the same length also work.`,
  },
];
