#!/usr/bin/env node
// Builds out/problems.json from the definitions in problems/*.js, in file order (that is the order in which
// the problems are imported, so it is also the order of their numbers).
//
// Every expected output comes from the reference solution `solve`. When a problem has `brute` (a slow but
// obviously right solution), both must agree on every test case. Limits checked here match the data
// service: at most 10 test cases, inputs and outputs up to 20,000 characters, examples up to 4,000.
//
//   node build.js            build and check everything
//   node build.js two-sum    print the test cases of one problem (by LeetCode slug)
"use strict";
const fs = require("fs");
const path = require("path");
const { rng, starterCode, describeReads } = require("./lib");

const MAX_TESTS = 10;
const DIFF = { E: "EASY", M: "MEDIUM", H: "HARD" };

function load() {
  const dir = path.join(__dirname, "problems");
  return fs.readdirSync(dir).filter((f) => f.endsWith(".js")).sort()
    .flatMap((f) => require(path.join(dir, f)).map((p) => ({ ...p, file: f })));
}

const norm = (s) => String(s).replace(/\r/g, "").split("\n").map((l) => l.replace(/[ \t]+$/, "")).join("\n").replace(/\s+$/, "");

function build(p) {
  const where = `${p.file} ${p.lc}`;
  for (const k of ["lc", "title", "diff", "topics", "statement", "output", "constraints", "editorial", "solve", "examples"]) {
    if (p[k] == null) throw new Error(`${where}: missing ${k}`);
  }
  if (!DIFF[p.diff]) throw new Error(`${where}: diff must be E, M or H`);
  if (!p.reads && !p.input) throw new Error(`${where}: give reads or input`);
  const run = (input, fn = p.solve) => {
    const out = fn.call(p, input);
    if (out == null) throw new Error(`${where}: solution printed nothing for\n${input}`);
    return norm(out);
  };

  const visible = p.examples.map((e) => ({ input: e.in.replace(/\n+$/, ""), why: e.why }));
  const hidden = (p.tests || []).map((t) => t.replace(/\n+$/, ""));
  const r = rng(p.lc);
  for (let i = 0; visible.length + hidden.length < MAX_TESTS && i < 200; i++) {
    const t = p.gen ? p.gen(r, hidden.length, MAX_TESTS - visible.length) : null;
    if (t == null) continue;
    const s = t.replace(/\n+$/, "");
    if (!hidden.includes(s) && !visible.some((v) => v.input === s)) hidden.push(s);
  }
  if (visible.length + hidden.length > MAX_TESTS) throw new Error(`${where}: ${visible.length + hidden.length} test cases, at most ${MAX_TESTS}`);
  if (hidden.length < 3) throw new Error(`${where}: only ${hidden.length} hidden test cases`);

  const testCases = [
    ...visible.map((v) => ({ input: v.input, expectedOutput: run(v.input), visible: true })),
    ...hidden.map((h) => ({ input: h, expectedOutput: run(h) })),
  ];
  for (const t of testCases) {
    if (t.input.length > 20000 || t.expectedOutput.length > 20000) throw new Error(`${where}: test case over 20,000 characters (${t.input.length}/${t.expectedOutput.length})`);
    if (!t.expectedOutput.length && !p.allowEmpty) throw new Error(`${where}: empty expected output for\n${t.input}`);
    if (p.brute) {
      const b = run(t.input, p.brute);
      if (b !== t.expectedOutput) throw new Error(`${where}: solve and brute disagree on\n${t.input}\nsolve: ${t.expectedOutput}\nbrute: ${b}`);
    }
  }
  const examples = visible.map((v, i) => ({ input: v.input, output: testCases[i].expectedOutput, explanation: v.why || undefined }));
  for (const e of examples) if (e.input.length > 4000 || e.output.length > 4000) throw new Error(`${where}: example over 4,000 characters`);

  const problem = {
    title: p.title,
    statement: p.statement.trim(),
    difficulty: DIFF[p.diff],
    topics: p.topics,
    inputFormat: (p.input || describeReads(p.reads)).trim(),
    outputFormat: p.output.trim(),
    constraints: p.constraints.trim(),
    examples,
    testCases,
    starterCode: p.starter || starterCode(p.reads, { output: p.todo || "print the answer", helpers: p.helpers }),
    leetcodeUrl: `https://leetcode.com/problems/${p.lc}/`,
    editorial: p.editorial.trim(),
  };
  if (problem.title.length > 150 || problem.statement.length > 20000 || problem.editorial.length > 20000) throw new Error(`${where}: text too long`);
  for (const k of ["inputFormat", "outputFormat", "constraints"]) if (problem[k].length > 4000) throw new Error(`${where}: ${k} too long`);
  if (problem.topics.length > 10 || problem.topics.some((t) => !t || t.length > 50)) throw new Error(`${where}: bad topics`);
  for (const [lang, code] of Object.entries(problem.starterCode)) if (code.length > 10000) throw new Error(`${where}: ${lang} starter too long`);
  return problem;
}

function main() {
  const all = load();
  const only = process.argv[2];
  const seen = new Set();
  const out = [];
  let failed = 0;
  for (const p of all) {
    if (seen.has(p.lc)) throw new Error(`duplicate ${p.lc}`);
    seen.add(p.lc);
    if (only && p.lc !== only) continue;
    try {
      const built = build(p);
      out.push(built);
      if (only) {
        for (const t of built.testCases) console.log(`--- ${t.visible ? "visible" : "hidden"} (${t.input.length} chars)\n${t.input.slice(0, 600)}\n=> ${t.expectedOutput.slice(0, 300)}`);
      }
    } catch (e) {
      failed++;
      console.error("FAIL", e.message.slice(0, 1500));
    }
  }
  if (only) return;
  fs.mkdirSync(path.join(__dirname, "out"), { recursive: true });
  fs.writeFileSync(path.join(__dirname, "out", "problems.json"), JSON.stringify(out, null, 1));
  const by = out.reduce((m, p) => ((m[p.difficulty] = (m[p.difficulty] || 0) + 1), m), {});
  console.log(`${out.length} problems built, ${failed} failed`, by);
  if (failed) process.exitCode = 1;
}

main();
