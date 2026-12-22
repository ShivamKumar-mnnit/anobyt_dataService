#!/usr/bin/env node
"use strict";
/**
 * Adds the problems of out/problems.json to the data service, in order, through the admin API.
 * Problems whose LeetCode link (or title) already exists are skipped, so the script can be run again safely.
 *
 *   ANOBYT_TOKEN=<super admin token> node import.js            # import
 *   ANOBYT_TOKEN=<super admin token> node import.js --dry-run  # only show what would be added
 *
 * Optional: DATA_URL (default https://data.anobyt.in), --limit N (add at most N problems).
 * Run `node build.js` first. The backend must already have the problem-number and visible-test-case changes deployed.
 */
const fs = require("fs");
const path = require("path");

const BASE = (process.env.DATA_URL || "https://data.anobyt.in").replace(/\/+$/, "");
const TOKEN = process.env.ANOBYT_TOKEN;
const DRY = process.argv.includes("--dry-run");
const limitAt = process.argv.indexOf("--limit");
const LIMIT = limitAt > 0 ? Number(process.argv[limitAt + 1]) : Infinity;

if (!TOKEN) {
  console.error("Set ANOBYT_TOKEN to a super administrator's token.");
  process.exit(1);
}

const file = path.join(__dirname, "out", "problems.json");
if (!fs.existsSync(file)) {
  console.error("out/problems.json is missing: run `node build.js` first.");
  process.exit(1);
}
const problems = JSON.parse(fs.readFileSync(file, "utf8"));

async function call(method, url, body) {
  const res = await fetch(BASE + url, {
    method,
    headers: { Authorization: `Bearer ${TOKEN}`, "Content-Type": "application/json", Accept: "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* not JSON */ }
  if (!res.ok) throw new Error(`${method} ${url} -> HTTP ${res.status}: ${text.slice(0, 500)}`);
  return json;
}

const key = (url) => (url || "").toLowerCase().replace(/^https?:\/\/(www\.)?/, "").replace(/\/+$/, "");

async function existing() {
  const urls = new Set(), titles = new Set();
  let numbered = 0, total = 0;
  for (let page = 0; ; page++) {
    const res = await call("GET", `/api/v1/admin/problems?page=${page}&size=100`);
    for (const p of res.items) {
      total++;
      if (p.leetcodeUrl) urls.add(key(p.leetcodeUrl));
      titles.add(p.title.trim().toLowerCase());
      if (Number.isInteger(p.number)) numbered++;
    }
    if (page + 1 >= res.totalPages) break;
  }
  return { urls, titles, numbered, total };
}

(async () => {
  console.log(`Data service: ${BASE}`);
  const have = await existing();
  console.log(`${have.total} problems already there (${have.numbered} with a number).`);
  if (have.total > 0 && have.numbered === 0) {
    console.error("None of the existing problems has a number: the new backend is not deployed yet. Deploy it first.");
    process.exit(1);
  }

  const todo = problems.filter((p) => !have.urls.has(key(p.leetcodeUrl)) && !have.titles.has(p.title.trim().toLowerCase()));
  console.log(`${problems.length - todo.length} skipped (already there), ${todo.length} to add.`);
  if (DRY) {
    todo.slice(0, LIMIT).forEach((p, i) => console.log(`  ${String(i + 1).padStart(3)}. ${p.title} (${p.difficulty})`));
    return;
  }

  let added = 0;
  for (const p of todo.slice(0, LIMIT)) {
    const saved = await call("POST", "/api/v1/admin/problems", p);
    added++;
    console.log(`#${saved.number ?? "?"} ${saved.title}`);
    if (added === 1) {
      const visibleKept = (saved.testCases || []).some((t) => t.visible === true);
      if (!Number.isInteger(saved.number) || !visibleKept) {
        console.error(`The server did not keep the problem number or the visible test cases (problem id ${saved.id}).`
          + " The new backend is not deployed: deploy it, delete that problem in the admin panel, then run again.");
        process.exit(1);
      }
      if (saved.authorName !== "Anobyt") console.warn(`Warning: authorName is "${saved.authorName}", expected "Anobyt".`);
    }
    await new Promise((r) => setTimeout(r, 150));
  }
  console.log(`Done: ${added} problems added.`);
})().catch((e) => {
  console.error(e.message);
  console.error("Stopped. Problems added before this point stay; running the script again skips them.");
  process.exit(1);
});
