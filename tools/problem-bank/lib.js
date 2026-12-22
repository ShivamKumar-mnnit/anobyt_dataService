// Helpers shared by the problem definitions: a seeded random generator, input/output formatting, linked
// lists and binary trees in their text form, and starter code in the five judge languages.
"use strict";

// ---- random ---------------------------------------------------------------------------------------

/** Deterministic random numbers, so a rebuild gives the same test cases. */
function rng(seed) {
  let s = 0;
  for (const ch of String(seed)) s = (Math.imul(s, 31) + ch.charCodeAt(0)) | 0;
  s = s >>> 0 || 1;
  const next = () => {
    s ^= s << 13; s >>>= 0;
    s ^= s >>> 17;
    s ^= s << 5; s >>>= 0;
    return s / 4294967296;
  };
  const r = {
    next,
    int: (lo, hi) => lo + Math.floor(next() * (hi - lo + 1)),
    pick: (arr) => arr[Math.floor(next() * arr.length)],
    arr: (n, lo, hi) => Array.from({ length: n }, () => r.int(lo, hi)),
    distinct: (n, lo, hi) => {
      const set = new Set();
      while (set.size < n) set.add(r.int(lo, hi));
      return [...set];
    },
    shuffle: (arr) => {
      const a = [...arr];
      for (let i = a.length - 1; i > 0; i--) {
        const j = Math.floor(next() * (i + 1));
        [a[i], a[j]] = [a[j], a[i]];
      }
      return a;
    },
    str: (n, alphabet = "abcdefghijklmnopqrstuvwxyz") => Array.from({ length: n }, () => alphabet[Math.floor(next() * alphabet.length)]).join(""),
    bool: (p = 0.5) => next() < p,
  };
  return r;
}

// ---- input parsing (for reference solutions) -------------------------------------------------------

/** Reads whitespace separated tokens. */
function tokens(input) {
  const t = input.split(/\s+/).filter(Boolean);
  let i = 0;
  return {
    int: () => Number(t[i++]),
    big: () => BigInt(t[i++]),
    str: () => t[i++],
    ints: (n) => Array.from({ length: n }, () => Number(t[i++])),
    strs: (n) => Array.from({ length: n }, () => t[i++]),
    arr() { const n = this.int(); return this.ints(n); },
    left: () => t.length - i,
  };
}

/** Lines, keeping empty ones (strings may be empty or contain spaces). */
function lines(input) {
  return input.replace(/\r/g, "").split("\n");
}

// ---- output formatting ----------------------------------------------------------------------------

const join = (a) => a.join(" ");
const arrIn = (a) => `${a.length}\n${a.join(" ")}`;
const matIn = (m) => `${m.length} ${m[0] ? m[0].length : 0}\n${m.map((r) => r.join(" ")).join("\n")}`;
const gridIn = (g) => `${g.length} ${g[0].length}\n${g.join("\n")}`;
const bool = (b) => (b ? "true" : "false");
const rows = (m) => m.map((r) => r.join(" ")).join("\n");

// ---- binary trees: level order, "null" for a missing child, trailing nulls dropped -----------------

class TreeNode {
  constructor(val) { this.val = val; this.left = null; this.right = null; }
}

function parseTree(line) {
  const t = line.trim().split(/\s+/).filter(Boolean);
  if (!t.length || t[0] === "null") return null;
  const root = new TreeNode(Number(t[0]));
  const q = [root];
  let i = 1;
  for (let h = 0; h < q.length && i < t.length; h++) {
    const node = q[h];
    if (i < t.length && t[i] !== "null") { node.left = new TreeNode(Number(t[i])); q.push(node.left); }
    i++;
    if (i < t.length && t[i] !== "null") { node.right = new TreeNode(Number(t[i])); q.push(node.right); }
    i++;
  }
  return root;
}

function treeStr(root) {
  if (!root) return "null";
  const out = [];
  const q = [root];
  for (let h = 0; h < q.length; h++) {
    const n = q[h];
    if (n) { out.push(String(n.val)); q.push(n.left, n.right); } else out.push("null");
  }
  while (out[out.length - 1] === "null") out.pop();
  return out.join(" ");
}

/** A random tree with n nodes and values from vals(i). */
function randomTree(r, n, vals) {
  if (n === 0) return null;
  const nodes = Array.from({ length: n }, (_, i) => new TreeNode(vals(i)));
  for (let i = 1; i < n; i++) {
    // attach to a random earlier node that still has a free child slot
    for (;;) {
      const p = nodes[r.int(0, i - 1)];
      if (!p.left && r.bool()) { p.left = nodes[i]; break; }
      if (!p.right) { p.right = nodes[i]; break; }
      if (!p.left) { p.left = nodes[i]; break; }
    }
  }
  return nodes[0];
}

/** A binary search tree built by inserting the values in the given order. */
function bstFrom(values) {
  let root = null;
  const insert = (node, v) => {
    if (!node) return new TreeNode(v);
    if (v < node.val) node.left = insert(node.left, v); else node.right = insert(node.right, v);
    return node;
  };
  for (const v of values) root = insert(root, v);
  return root;
}

function inorder(root, out = []) {
  if (root) { inorder(root.left, out); out.push(root.val); inorder(root.right, out); }
  return out;
}

function treeNodes(root, out = []) {
  if (root) { out.push(root); treeNodes(root.left, out); treeNodes(root.right, out); }
  return out;
}

function height(root) {
  return root ? 1 + Math.max(height(root.left), height(root.right)) : 0;
}

// ---- starter code -----------------------------------------------------------------------------------
//
// A problem lists what its input holds, in order, as [name, kind]:
//   int     one integer on its own line                    long   the same, 64-bit
//   arr     a line with n, then a line with n integers     larr   the same, 64-bit values
//   str     one line of text (may be empty)                word   one word on its own line
//   words   a line with n, then a line with n words
//   matrix  a line "r c", then r lines of c integers
//   grid    a line "r c", then r lines of c characters
//   list    a linked list: a line with n, then a line with n integers
//   tree    a binary tree: one line, level order, "null" for a missing child
// Problems whose input does not fit (operations on a data structure, several test groups) give
// their own `starter` or get a plain one that reads all input.

const KIND_DOC = {
  int: "an integer", long: "an integer", arr: "an array of integers", larr: "an array of integers", str: "a line of text",
  word: "a word", words: "a list of words", matrix: "a matrix of integers", grid: "a grid of characters",
  list: "the head of a linked list", tree: "the root of a binary tree",
};

/** Names the generated readers use themselves; an input with one of these names would break a starter. */
const RESERVED = new Set(["pos", "lines", "line", "in", "buf", "st", "i", "j", "r", "c", "tok", "ss", "sys", "main", "solve", "args", "deque", "readLine", "buildTree", "buildList"]);

function starterCode(reads, { output = "Print the answer.", helpers = [] } = {}) {
  if (!reads) return plainStarter(output);
  for (const [n] of reads) if (RESERVED.has(n)) throw new Error(`input name "${n}" clashes with the starter code's own variables: rename it`);
  const kinds = new Set(reads.map(([, k]) => k));
  const needsList = kinds.has("list") || helpers.includes("list");
  const needsTree = kinds.has("tree") || helpers.includes("tree");
  return {
    python: python(reads, output, needsList, needsTree),
    javascript: javascript(reads, output, needsList, needsTree),
    java: java(reads, output, needsList, needsTree),
    cpp: cpp(reads, output, needsList, needsTree),
    c: c(reads, output, needsList, needsTree),
  };
}

function plainStarter(output) {
  return {
    python: `import sys\n\ndef main():\n    data = sys.stdin.read().split()\n    # TODO: read the input as described, solve the problem.\n    # ${output}\n\nmain()\n`,
    javascript: `const data = require("fs").readFileSync(0, "utf8").split(/\\s+/).filter(Boolean);\nlet pos = 0;\nconst next = () => data[pos++];\n\n// TODO: read the input as described, solve the problem.\n// ${output}\n`,
    java: `import java.util.*;\nimport java.io.*;\n\npublic class Main {\n    public static void main(String[] args) throws IOException {\n        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));\n        StreamTokenizer st = new StreamTokenizer(in);\n        // TODO: read the input as described, solve the problem.\n        // ${output}\n    }\n}\n`,
    cpp: `#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    // TODO: read the input as described, solve the problem.\n    // ${output}\n    return 0;\n}\n`,
    c: `#include <stdio.h>\n#include <stdlib.h>\n#include <string.h>\n\nint main(void) {\n    /* TODO: read the input as described, solve the problem. */\n    /* ${output} */\n    return 0;\n}\n`,
  };
}

function python(reads, output, needsList, needsTree) {
  const L = ["import sys", "from collections import deque", ""];
  if (needsList) L.push("class ListNode:", "    def __init__(self, val=0, next=None):", "        self.val = val", "        self.next = next", "",
    "def build_list(values):", "    head = tail = None", "    for v in values:", "        node = ListNode(v)", "        if head is None:", "            head = tail = node", "        else:", "            tail.next = node", "            tail = node", "    return head", "");
  if (needsTree) L.push("class TreeNode:", "    def __init__(self, val=0, left=None, right=None):", "        self.val = val", "        self.left = left", "        self.right = right", "",
    "def build_tree(tokens):", "    if not tokens or tokens[0] == 'null':", "        return None", "    root = TreeNode(int(tokens[0]))", "    q = deque([root])", "    i = 1",
    "    while q and i < len(tokens):", "        node = q.popleft()", "        if i < len(tokens) and tokens[i] != 'null':", "            node.left = TreeNode(int(tokens[i]))", "            q.append(node.left)", "        i += 1",
    "        if i < len(tokens) and tokens[i] != 'null':", "            node.right = TreeNode(int(tokens[i]))", "            q.append(node.right)", "        i += 1", "    return root", "");
  const params = reads.map(([n]) => n).join(", ");
  L.push(`def solve(${params}):`, `    # TODO: ${output}`, "    pass", "", "", "def main():", "    lines = sys.stdin.read().split('\\n')", "    lines.append('')", "    pos = 0");
  for (const [n, k] of reads) {
    switch (k) {
      case "int": case "long": L.push(`    ${n} = int(lines[pos]); pos += 1`); break;
      case "word": L.push(`    ${n} = lines[pos].strip(); pos += 1`); break;
      case "str": L.push(`    ${n} = lines[pos].rstrip('\\r') if pos < len(lines) else ''; pos += 1`); break;
      case "arr": case "larr": case "list":
        L.push(`    count = int(lines[pos]); pos += 1`, `    ${n} = list(map(int, lines[pos].split()))[:count]; pos += 1`);
        if (k === "list") L.push(`    ${n} = build_list(${n})`);
        break;
      case "words": L.push(`    count = int(lines[pos]); pos += 1`, `    ${n} = lines[pos].split()[:count]; pos += 1`); break;
      case "matrix": L.push(`    r, c = map(int, lines[pos].split()); pos += 1`, `    ${n} = []`, `    for _ in range(r):`, `        ${n}.append(list(map(int, lines[pos].split()))); pos += 1`); break;
      case "grid": L.push(`    r, c = map(int, lines[pos].split()); pos += 1`, `    ${n} = []`, `    for _ in range(r):`, `        ${n}.append(list(lines[pos].strip())); pos += 1`); break;
      case "tree": L.push(`    ${n} = build_tree(lines[pos].split()); pos += 1`); break;
      default: throw new Error("kind " + k);
    }
  }
  L.push(`    solve(${params})`, "", "", "main()", "");
  return L.join("\n");
}

function javascript(reads, output, needsList, needsTree) {
  const L = ['const lines = require("fs").readFileSync(0, "utf8").replace(/\\r/g, "").split("\\n").concat([""]);', "let pos = 0;", ""];
  if (needsList) L.push("class ListNode {", "  constructor(val, next = null) { this.val = val; this.next = next; }", "}", "function buildList(values) {", "  let head = null, tail = null;",
    "  for (const v of values) { const node = new ListNode(v); if (!head) head = tail = node; else { tail.next = node; tail = node; } }", "  return head;", "}", "");
  if (needsTree) L.push("class TreeNode {", "  constructor(val) { this.val = val; this.left = null; this.right = null; }", "}", "function buildTree(t) {", '  if (!t.length || t[0] === "null") return null;',
    "  const root = new TreeNode(Number(t[0]));", "  const q = [root];", "  let i = 1;", "  for (let h = 0; h < q.length && i < t.length; h++) {",
    '    if (i < t.length && t[i] !== "null") { q[h].left = new TreeNode(Number(t[i])); q.push(q[h].left); }', "    i++;",
    '    if (i < t.length && t[i] !== "null") { q[h].right = new TreeNode(Number(t[i])); q.push(q[h].right); }', "    i++;", "  }", "  return root;", "}", "");
  const params = reads.map(([n]) => n).join(", ");
  L.push(`function solve(${params}) {`, `  // TODO: ${output}`, "}", "");
  for (const [n, k] of reads) {
    switch (k) {
      case "int": case "long": L.push(`const ${n} = Number(lines[pos++]);`); break;
      case "word": L.push(`const ${n} = lines[pos++].trim();`); break;
      case "str": L.push(`const ${n} = lines[pos++] ?? "";`); break;
      case "arr": case "larr": case "list":
        L.push(`const ${n}Count = Number(lines[pos++]);`, `const ${n}Values = lines[pos++].split(" ").filter(Boolean).map(Number).slice(0, ${n}Count);`);
        L.push(k === "list" ? `const ${n} = buildList(${n}Values);` : `const ${n} = ${n}Values;`);
        break;
      case "words": L.push(`const ${n}Count = Number(lines[pos++]);`, `const ${n} = lines[pos++].split(" ").filter(Boolean).slice(0, ${n}Count);`); break;
      case "matrix": L.push(`const [${n}Rows] = lines[pos++].split(" ").map(Number);`, `const ${n} = [];`, `for (let i = 0; i < ${n}Rows; i++) ${n}.push(lines[pos++].split(" ").filter(Boolean).map(Number));`); break;
      case "grid": L.push(`const [${n}Rows] = lines[pos++].split(" ").map(Number);`, `const ${n} = [];`, `for (let i = 0; i < ${n}Rows; i++) ${n}.push(lines[pos++].trim().split(""));`); break;
      case "tree": L.push(`const ${n} = buildTree(lines[pos++].split(" ").filter(Boolean));`); break;
      default: throw new Error("kind " + k);
    }
  }
  L.push(`solve(${params});`, "");
  return L.join("\n");
}

const JAVA_TYPE = { int: "int", long: "long", word: "String", str: "String", arr: "int[]", larr: "long[]", words: "String[]", matrix: "int[][]", grid: "char[][]", list: "ListNode", tree: "TreeNode" };

function java(reads, output, needsList, needsTree) {
  const L = ["import java.util.*;", "import java.io.*;", "", "public class Main {", ""];
  if (needsList) L.push("    static class ListNode {", "        int val;", "        ListNode next;", "        ListNode(int val) { this.val = val; }", "    }", "",
    "    static ListNode buildList(int[] values) {", "        ListNode dummy = new ListNode(0), tail = dummy;", "        for (int v : values) { tail.next = new ListNode(v); tail = tail.next; }", "        return dummy.next;", "    }", "");
  if (needsTree) L.push("    static class TreeNode {", "        int val;", "        TreeNode left, right;", "        TreeNode(int val) { this.val = val; }", "    }", "",
    "    static TreeNode buildTree(String[] t) {", "        if (t.length == 0 || t[0].isEmpty() || t[0].equals(\"null\")) return null;", "        TreeNode root = new TreeNode(Integer.parseInt(t[0]));",
    "        ArrayDeque<TreeNode> q = new ArrayDeque<>();", "        q.add(root);", "        int i = 1;", "        while (!q.isEmpty() && i < t.length) {", "            TreeNode node = q.poll();",
    "            if (i < t.length && !t[i].equals(\"null\")) { node.left = new TreeNode(Integer.parseInt(t[i])); q.add(node.left); }", "            i++;",
    "            if (i < t.length && !t[i].equals(\"null\")) { node.right = new TreeNode(Integer.parseInt(t[i])); q.add(node.right); }", "            i++;", "        }", "        return root;", "    }", "");
  const params = reads.map(([n, k]) => `${JAVA_TYPE[k]} ${n}`).join(", ");
  L.push(`    static void solve(${params}) {`, `        // TODO: ${output}`, "    }", "",
    "    public static void main(String[] args) throws IOException {", "        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));", "        String line;");
  for (const [n, k] of reads) {
    switch (k) {
      case "int": L.push(`        int ${n} = Integer.parseInt(in.readLine().trim());`); break;
      case "long": L.push(`        long ${n} = Long.parseLong(in.readLine().trim());`); break;
      case "word": L.push(`        String ${n} = in.readLine().trim();`); break;
      case "str": L.push(`        line = in.readLine();`, `        String ${n} = line == null ? "" : line;`); break;
      case "arr": case "list":
        L.push(`        int ${n}Count = Integer.parseInt(in.readLine().trim());`, `        int[] ${n}Values = new int[${n}Count];`, `        line = in.readLine();`,
          `        StringTokenizer ${n}St = new StringTokenizer(line == null ? "" : line);`, `        for (int i = 0; i < ${n}Count; i++) ${n}Values[i] = Integer.parseInt(${n}St.nextToken());`);
        L.push(k === "list" ? `        ListNode ${n} = buildList(${n}Values);` : `        int[] ${n} = ${n}Values;`);
        break;
      case "larr":
        L.push(`        int ${n}Count = Integer.parseInt(in.readLine().trim());`, `        long[] ${n} = new long[${n}Count];`, `        line = in.readLine();`,
          `        StringTokenizer ${n}St = new StringTokenizer(line == null ? "" : line);`, `        for (int i = 0; i < ${n}Count; i++) ${n}[i] = Long.parseLong(${n}St.nextToken());`);
        break;
      case "words":
        L.push(`        int ${n}Count = Integer.parseInt(in.readLine().trim());`, `        String[] ${n} = new String[${n}Count];`, `        line = in.readLine();`,
          `        StringTokenizer ${n}St = new StringTokenizer(line == null ? "" : line);`, `        for (int i = 0; i < ${n}Count; i++) ${n}[i] = ${n}St.nextToken();`);
        break;
      case "matrix":
        L.push(`        StringTokenizer ${n}Size = new StringTokenizer(in.readLine());`, `        int ${n}Rows = Integer.parseInt(${n}Size.nextToken()), ${n}Cols = Integer.parseInt(${n}Size.nextToken());`,
          `        int[][] ${n} = new int[${n}Rows][${n}Cols];`, `        for (int i = 0; i < ${n}Rows; i++) {`, `            StringTokenizer st = new StringTokenizer(in.readLine());`,
          `            for (int j = 0; j < ${n}Cols; j++) ${n}[i][j] = Integer.parseInt(st.nextToken());`, "        }");
        break;
      case "grid":
        L.push(`        StringTokenizer ${n}Size = new StringTokenizer(in.readLine());`, `        int ${n}Rows = Integer.parseInt(${n}Size.nextToken());`,
          `        char[][] ${n} = new char[${n}Rows][];`, `        for (int i = 0; i < ${n}Rows; i++) ${n}[i] = in.readLine().trim().toCharArray();`);
        break;
      case "tree": L.push(`        line = in.readLine();`, `        TreeNode ${n} = buildTree(line == null ? new String[0] : line.trim().split("\\\\s+"));`); break;
      default: throw new Error("kind " + k);
    }
  }
  L.push(`        solve(${reads.map(([n]) => n).join(", ")});`, "    }", "}", "");
  return L.join("\n");
}

const CPP_TYPE = { int: "int", long: "long long", word: "string", str: "string", arr: "vector<int>", larr: "vector<long long>", words: "vector<string>", matrix: "vector<vector<int>>", grid: "vector<string>", list: "ListNode*", tree: "TreeNode*" };

function cpp(reads, output, needsList, needsTree) {
  const L = ["#include <bits/stdc++.h>", "using namespace std;", ""];
  if (needsList) L.push("struct ListNode {", "    int val;", "    ListNode* next;", "    ListNode(int v) : val(v), next(nullptr) {}", "};", "",
    "ListNode* buildList(const vector<int>& values) {", "    ListNode dummy(0);", "    ListNode* tail = &dummy;", "    for (int v : values) { tail->next = new ListNode(v); tail = tail->next; }", "    return dummy.next;", "}", "");
  if (needsTree) L.push("struct TreeNode {", "    int val;", "    TreeNode *left, *right;", "    TreeNode(int v) : val(v), left(nullptr), right(nullptr) {}", "};", "",
    "TreeNode* buildTree(const vector<string>& t) {", "    if (t.empty() || t[0] == \"null\") return nullptr;", "    TreeNode* root = new TreeNode(stoi(t[0]));", "    queue<TreeNode*> q;", "    q.push(root);", "    size_t i = 1;",
    "    while (!q.empty() && i < t.size()) {", "        TreeNode* node = q.front(); q.pop();", "        if (i < t.size() && t[i] != \"null\") { node->left = new TreeNode(stoi(t[i])); q.push(node->left); }", "        i++;",
    "        if (i < t.size() && t[i] != \"null\") { node->right = new TreeNode(stoi(t[i])); q.push(node->right); }", "        i++;", "    }", "    return root;", "}", "");
  const params = reads.map(([n, k]) => `${CPP_TYPE[k]}${k === "list" || k === "tree" || k === "int" || k === "long" ? " " : "& "}${n}`).join(", ");
  L.push(`void solve(${params}) {`, `    // TODO: ${output}`, "}", "", "int main() {", "    ios::sync_with_stdio(false);", "    cin.tie(nullptr);", "    string line;");
  for (const [n, k] of reads) {
    switch (k) {
      case "int": case "long": L.push(`    ${CPP_TYPE[k]} ${n};`, `    cin >> ${n};`, "    getline(cin, line);"); break;
      case "word": L.push(`    string ${n};`, `    cin >> ${n};`, "    getline(cin, line);"); break;
      case "str": L.push(`    string ${n};`, `    getline(cin, ${n});`, `    if (!${n}.empty() && ${n}.back() == '\\r') ${n}.pop_back();`); break;
      case "arr": case "larr": case "list": {
        const t = k === "larr" ? "long long" : "int";
        L.push(`    int ${n}Count;`, `    cin >> ${n}Count;`, `    vector<${t}> ${n}Values(${n}Count);`, `    for (auto& v : ${n}Values) cin >> v;`, "    getline(cin, line);");
        L.push(k === "list" ? `    ListNode* ${n} = buildList(${n}Values);` : `    vector<${t}>& ${n} = ${n}Values;`);
        break;
      }
      case "words": L.push(`    int ${n}Count;`, `    cin >> ${n}Count;`, `    vector<string> ${n}(${n}Count);`, `    for (auto& w : ${n}) cin >> w;`, "    getline(cin, line);"); break;
      case "matrix": L.push(`    int ${n}Rows, ${n}Cols;`, `    cin >> ${n}Rows >> ${n}Cols;`, `    vector<vector<int>> ${n}(${n}Rows, vector<int>(${n}Cols));`, `    for (auto& row : ${n}) for (auto& v : row) cin >> v;`, "    getline(cin, line);"); break;
      case "grid": L.push(`    int ${n}Rows, ${n}Cols;`, `    cin >> ${n}Rows >> ${n}Cols;`, `    vector<string> ${n}(${n}Rows);`, `    for (auto& row : ${n}) cin >> row;`, "    getline(cin, line);"); break;
      case "tree": L.push("    getline(cin, line);", `    vector<string> ${n}Tokens;`, "    {", "        stringstream ss(line);", "        string tok;", `        while (ss >> tok) ${n}Tokens.push_back(tok);`, "    }", `    TreeNode* ${n} = buildTree(${n}Tokens);`); break;
      default: throw new Error("kind " + k);
    }
  }
  L.push(`    solve(${reads.map(([n]) => n).join(", ")});`, "    return 0;", "}", "");
  return L.join("\n");
}

function c(reads, output, needsList, needsTree) {
  const L = ["#include <stdio.h>", "#include <stdlib.h>", "#include <string.h>", ""];
  if (needsList) L.push("struct ListNode {", "    int val;", "    struct ListNode* next;", "};", "",
    "struct ListNode* newNode(int val) {", "    struct ListNode* n = malloc(sizeof *n);", "    n->val = val;", "    n->next = NULL;", "    return n;", "}", "");
  if (needsTree) L.push("struct TreeNode {", "    int val;", "    struct TreeNode *left, *right;", "};", "",
    "struct TreeNode* newTreeNode(int val) {", "    struct TreeNode* n = malloc(sizeof *n);", "    n->val = val;", "    n->left = n->right = NULL;", "    return n;", "}", "",
    "/* Builds a tree from level order tokens; \"null\" is a missing child. */", "struct TreeNode* buildTree(char** t, int count) {", "    if (count == 0 || strcmp(t[0], \"null\") == 0) return NULL;",
    "    struct TreeNode** q = malloc(sizeof(struct TreeNode*) * (count + 1));", "    int head = 0, tail = 0, i = 1;", "    struct TreeNode* root = newTreeNode(atoi(t[0]));", "    q[tail++] = root;",
    "    while (head < tail && i < count) {", "        struct TreeNode* node = q[head++];", "        if (i < count && strcmp(t[i], \"null\") != 0) { node->left = newTreeNode(atoi(t[i])); q[tail++] = node->left; }", "        i++;",
    "        if (i < count && strcmp(t[i], \"null\") != 0) { node->right = newTreeNode(atoi(t[i])); q[tail++] = node->right; }", "        i++;", "    }", "    free(q);", "    return root;", "}", "");
  L.push("static char buf[1 << 20];", "", "/* Reads one line without its line break; returns 0 at the end of the input. */", "int readLine(void) {",
    "    if (!fgets(buf, sizeof buf, stdin)) { buf[0] = 0; return 0; }", "    buf[strcspn(buf, \"\\r\\n\")] = 0;", "    return 1;", "}", "");
  const sig = [];
  for (const [n, k] of reads) {
    switch (k) {
      case "int": sig.push(`int ${n}`); break;
      case "long": sig.push(`long long ${n}`); break;
      case "word": case "str": sig.push(`char* ${n}`); break;
      case "arr": sig.push(`int* ${n}`, `int ${n}Size`); break;
      case "larr": sig.push(`long long* ${n}`, `int ${n}Size`); break;
      case "words": sig.push(`char** ${n}`, `int ${n}Size`); break;
      case "matrix": sig.push(`int** ${n}`, `int ${n}Rows`, `int ${n}Cols`); break;
      case "grid": sig.push(`char** ${n}`, `int ${n}Rows`, `int ${n}Cols`); break;
      case "list": sig.push(`struct ListNode* ${n}`); break;
      case "tree": sig.push(`struct TreeNode* ${n}`); break;
      default: throw new Error("kind " + k);
    }
  }
  L.push(`void solve(${sig.join(", ")}) {`, `    /* TODO: ${output} */`, "}", "", "int main(void) {");
  const args = [];
  for (const [n, k] of reads) {
    switch (k) {
      case "int": L.push("    readLine();", `    int ${n} = atoi(buf);`); args.push(n); break;
      case "long": L.push("    readLine();", `    long long ${n} = atoll(buf);`); args.push(n); break;
      case "word": L.push("    readLine();", `    char* ${n} = malloc(strlen(buf) + 1);`, `    sscanf(buf, "%s", ${n});`, `    if (!buf[0]) ${n}[0] = 0;`); args.push(n); break;
      case "str": L.push("    readLine();", `    char* ${n} = strdup(buf);`); args.push(n); break;
      case "arr": case "larr": case "list": {
        const t = k === "larr" ? "long long" : "int";
        L.push("    readLine();", `    int ${n}Size = atoi(buf);`, `    ${t}* ${n}Values = malloc(sizeof(${t}) * (${n}Size + 1));`, "    readLine();", "    {", "        char* p = buf;",
          `        for (int i = 0; i < ${n}Size; i++) ${n}Values[i] = ${k === "larr" ? "strtoll(p, &p, 10)" : "(int) strtol(p, &p, 10)"};`, "    }");
        if (k === "list") {
          L.push(`    struct ListNode dummy${n} = {0, NULL}, *tail${n} = &dummy${n};`, `    for (int i = 0; i < ${n}Size; i++) { tail${n}->next = newNode(${n}Values[i]); tail${n} = tail${n}->next; }`, `    struct ListNode* ${n} = dummy${n}.next;`);
          args.push(n);
        } else {
          L.push(`    ${t}* ${n} = ${n}Values;`);
          args.push(n, `${n}Size`);
        }
        break;
      }
      case "words":
        L.push("    readLine();", `    int ${n}Size = atoi(buf);`, `    char** ${n} = malloc(sizeof(char*) * (${n}Size + 1));`, "    readLine();", "    {", "        char* tok = strtok(buf, \" \");",
          `        for (int i = 0; i < ${n}Size; i++) { ${n}[i] = strdup(tok ? tok : ""); tok = strtok(NULL, " "); }`, "    }");
        args.push(n, `${n}Size`);
        break;
      case "matrix":
        L.push("    readLine();", `    int ${n}Rows, ${n}Cols;`, `    sscanf(buf, "%d %d", &${n}Rows, &${n}Cols);`, `    int** ${n} = malloc(sizeof(int*) * (${n}Rows + 1));`, `    for (int i = 0; i < ${n}Rows; i++) {`,
          `        ${n}[i] = malloc(sizeof(int) * (${n}Cols + 1));`, "        readLine();", "        char* p = buf;", `        for (int j = 0; j < ${n}Cols; j++) ${n}[i][j] = (int) strtol(p, &p, 10);`, "    }");
        args.push(n, `${n}Rows`, `${n}Cols`);
        break;
      case "grid":
        L.push("    readLine();", `    int ${n}Rows, ${n}Cols;`, `    sscanf(buf, "%d %d", &${n}Rows, &${n}Cols);`, `    char** ${n} = malloc(sizeof(char*) * (${n}Rows + 1));`,
          `    for (int i = 0; i < ${n}Rows; i++) { readLine(); ${n}[i] = strdup(buf); }`);
        args.push(n, `${n}Rows`, `${n}Cols`);
        break;
      case "tree":
        L.push("    readLine();", `    char** ${n}Tokens = malloc(sizeof(char*) * (strlen(buf) / 2 + 2));`, `    int ${n}Count = 0;`, "    for (char* tok = strtok(buf, \" \"); tok; tok = strtok(NULL, \" \"))",
          `        ${n}Tokens[${n}Count++] = strdup(tok);`, `    struct TreeNode* ${n} = buildTree(${n}Tokens, ${n}Count);`);
        args.push(n);
        break;
      default: throw new Error("kind " + k);
    }
  }
  L.push(`    solve(${args.join(", ")});`, "    return 0;", "}", "");
  return L.join("\n");
}

/** Input description in words, from the reads list; problems may give their own. */
function describeReads(reads) {
  return reads.map(([n, k]) => {
    switch (k) {
      case "int": case "long": return `A line with the integer ${n}.`;
      case "word": return `A line with the word ${n}.`;
      case "str": return `A line with the string ${n}.`;
      case "arr": case "larr": return `A line with n, the length of ${n}, then a line with the n integers of ${n}, separated by spaces.`;
      case "words": return `A line with n, the number of words in ${n}, then a line with the n words, separated by spaces.`;
      case "matrix": return `A line with r and c, then r lines of c integers each: the matrix ${n}.`;
      case "grid": return `A line with r and c, then r lines of c characters each: the grid ${n}.`;
      case "list": return `A line with n, the length of the linked list ${n}, then a line with its n values from head to tail (an empty line when n is 0).`;
      case "tree": return `A line with the binary tree ${n} in level order, with null for a missing child ("null" alone for an empty tree).`;
      default: return KIND_DOC[k];
    }
  }).join("\n");
}

module.exports = {
  rng, tokens, lines, join, arrIn, matIn, gridIn, bool, rows,
  TreeNode, parseTree, treeStr, randomTree, bstFrom, inorder, treeNodes, height,
  starterCode, describeReads,
};
