# Problem bank

This tool holds 253 coding problems, the free LeetCode problems of the Striver A2Z DSA sheet. Each problem has
its own statement, examples, test cases, starter code in 5 languages and an editorial, plus a link to the
LeetCode problem. The titles match LeetCode; everything else is written here.

## Files

- `problems/*.js`: one definition per problem. Each definition has the statement, the input reads, example
  inputs, extra hidden tests, a test generator and a reference solution (`solve`). Some also have a brute-force
  check (`brute`).
- `lib.js`: the seeded random generator, input/output helpers and the starter-code generator.
- `build.js`: runs every solution on its tests, checks the size limits and writes `out/problems.json`.
- `import.js`: posts `out/problems.json` to the data service through the admin API.

## Build

```
node build.js            # all problems -> out/problems.json
node build.js two-sum    # print the tests of one problem (by LeetCode slug)
```

The examples become the visible test cases; the hidden ones fill up to 10. The build fails if a test is over
20,000 characters, if `solve` and `brute` disagree, or if a problem has fewer than 3 hidden tests.

## Import

Deploy the backend that has problem numbers and visible test cases first. Then:

```
ANOBYT_TOKEN=<super admin token> node import.js --dry-run
ANOBYT_TOKEN=<super admin token> node import.js
```

`DATA_URL` changes the server (default `https://data.anobyt.in`). Problems whose LeetCode link or title already
exists are skipped, so the import can be run again after a failure. Problems added by a super admin get the
next number and the author "Anobyt".

## Adding a problem

Add a definition to a file in `problems/` (copy a similar one), then run `node build.js <slug>` to check its
tests. If several answers would be correct, the statement must fix one (for example "the smallest", or "in
increasing order"), because the judge compares the output exactly. It ignores only trailing spaces and blank
lines.
