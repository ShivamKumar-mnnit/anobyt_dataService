"use strict";
const { tokens, lines, arrIn, bool } = require("../lib");

const INT_MIN = -(2 ** 31), INT_MAX = 2 ** 31 - 1;

module.exports = [
  {
    lc: "reverse-integer", title: "Reverse Integer", diff: "M", topics: ["Math"],
    statement: `You are given a signed 32-bit integer x. Write its digits in the opposite order, keeping the sign. Leading zeros of the result disappear (120 becomes 21).

If the reversed number does not fit in a signed 32-bit integer (from -2147483648 to 2147483647), print 0 instead. Try to solve it without using a 64-bit integer type.`,
    reads: [["x", "int"]],
    output: "The reversed number, or 0 if it does not fit in 32 bits.",
    constraints: "-2147483648 ≤ x ≤ 2147483647",
    examples: [
      { in: "4096", why: "Read backwards, 4096 is 6904." },
      { in: "-150", why: "The digits 150 reversed are 051, which is 51; the sign stays." },
    ],
    tests: ["0", "1534236469", "-2147483648", "2147483647", "1463847412", "-1463847412", "1000000003"],
    gen: (r) => String(r.int(INT_MIN, INT_MAX)),
    solve(inp) {
      const x = tokens(inp).int();
      const rev = Number(String(Math.abs(x)).split("").reverse().join("")) * Math.sign(x || 1);
      return String(rev < INT_MIN || rev > INT_MAX ? 0 : rev);
    },
    editorial: `Take digits from the end with x % 10 and build the result as result * 10 + digit, then drop the digit with x / 10 (integer division).

Overflow check before each step: if result > 214748364, or result equals 214748364 and the next digit is greater than 7, the next step would pass 2147483647 (mirror the check for negative numbers). Then print 0. Time O(number of digits), space O(1).`,
  },
  {
    lc: "palindrome-number", title: "Palindrome Number", diff: "E", topics: ["Math"],
    statement: `An integer is a palindrome when it reads the same from left to right and from right to left. Given an integer x, decide whether it is a palindrome.

Negative numbers are never palindromes here, because the minus sign is only at the front. Can you do it without turning the number into a string?`,
    reads: [["x", "int"]],
    output: "true if x is a palindrome, otherwise false.",
    constraints: "-2147483648 ≤ x ≤ 2147483647",
    examples: [
      { in: "3443", why: "Read backwards it is still 3443." },
      { in: "-7", why: "Backwards it would read 7-, which is not the same." },
    ],
    tests: ["0", "10", "1000000001", "2147447412", "123454321", "123456721"],
    gen: (r, i) => {
      if (i % 2) return String(r.int(-1000, 2 ** 31 - 1));
      const half = String(r.int(1, 99999));
      return String(Math.min(Number(half + half.split("").reverse().join("")), 2 ** 31 - 1));
    },
    solve(inp) {
      const s = String(tokens(inp).int());
      return bool(s === s.split("").reverse().join(""));
    },
    editorial: `A negative number, or a number that ends in 0 but is not 0 itself, cannot be a palindrome.

Otherwise reverse only the second half: move digits from x to rev (rev = rev * 10 + x % 10, x = x / 10) while x > rev. At the end x equals rev (even number of digits) or x equals rev / 10 (odd number of digits, the middle digit does not matter). This never overflows. Time O(log x).`,
  },
  {
    lc: "perfect-number", title: "Perfect Number", diff: "E", topics: ["Math"],
    statement: `A positive integer is perfect when it equals the sum of its positive divisors other than itself. For example 6 = 1 + 2 + 3.

Given n, decide whether it is a perfect number.`,
    reads: [["n", "int"]],
    output: "true if n is perfect, otherwise false.",
    constraints: "1 ≤ n ≤ 100000000",
    examples: [
      { in: "28", why: "1 + 2 + 4 + 7 + 14 = 28." },
      { in: "12", why: "1 + 2 + 3 + 4 + 6 = 16, which is not 12." },
    ],
    tests: ["1", "6", "496", "8128", "33550336", "99999999", "2"],
    gen: (r) => String(r.int(1, 100000000)),
    solve(inp) {
      const n = tokens(inp).int();
      if (n === 1) return "false";
      let s = 1;
      for (let d = 2; d * d <= n; d++) if (n % d === 0) s += d + (d * d === n ? 0 : n / d);
      return bool(s === n);
    },
    editorial: `Divisors come in pairs d and n / d, with one of them at most √n. Loop d from 2 to √n; when d divides n add both d and n / d (only once when they are equal). Start the sum at 1, and handle n = 1 separately (its only divisor is itself, so the sum is 0). Time O(√n).`,
  },
  {
    lc: "count-primes", title: "Count Primes", diff: "M", topics: ["Math", "Sieve"],
    statement: `Given an integer n, count the prime numbers that are strictly smaller than n.

A prime is an integer greater than 1 whose only positive divisors are 1 and itself. n can be large, so testing each number on its own is too slow.`,
    reads: [["n", "int"]],
    output: "The number of primes less than n.",
    constraints: "0 ≤ n ≤ 5000000",
    examples: [
      { in: "20", why: "2, 3, 5, 7, 11, 13, 17 and 19 are the primes below 20." },
      { in: "2", why: "There is no prime below 2." },
    ],
    tests: ["0", "1", "3", "5000000", "4999999", "1000000"],
    gen: (r, i) => String(i < 2 ? r.int(2, 100) : r.int(100000, 5000000)),
    solve(inp) {
      const n = tokens(inp).int();
      if (n < 3) return "0";
      const comp = new Uint8Array(n);
      let c = 0;
      for (let i = 2; i < n; i++) {
        if (comp[i]) continue;
        c++;
        for (let j = i * i; j < n; j += i) comp[j] = 1;
      }
      return String(c);
    },
    brute(inp) {
      const n = tokens(inp).int();
      if (n > 200000) return this.solve(inp);
      let c = 0;
      for (let x = 2; x < n; x++) {
        let p = true;
        for (let d = 2; d * d <= x; d++) if (x % d === 0) { p = false; break; }
        if (p) c++;
      }
      return String(c);
    },
    editorial: `Use the Sieve of Eratosthenes. Keep a boolean array of size n, all "maybe prime". For every i from 2 while i * i < n that is still marked prime, cross out i * i, i * i + i, i * i + 2i, ... (smaller multiples were crossed out by smaller primes). Count what is left. Time O(n log log n), memory O(n).`,
  },
  {
    lc: "frequency-of-the-most-frequent-element", title: "Frequency of the Most Frequent Element", diff: "M", topics: ["Array", "Sorting", "Sliding Window"],
    statement: `You have an array nums and a budget of k operations. One operation adds 1 to any one element.

Using at most k operations, make some value appear as many times as possible. Print the largest frequency you can reach.`,
    reads: [["nums", "arr"], ["k", "int"]],
    output: "The highest possible frequency of one value.",
    constraints: "1 ≤ n ≤ 2000\n1 ≤ nums[i] ≤ 100000\n0 ≤ k ≤ 100000",
    examples: [
      { in: "4\n2 5 3 9\n4", why: "Raise 3 to 5 with 2 operations to get two 5s. Three equal values would cost at least 5 operations (2 and 3 both up to 5), which is more than 4." },
      { in: "5\n1 1 2 2 2\n2", why: "Raise both 1s to 2: five 2s." },
    ],
    tests: ["1\n7\n0", "3\n5 5 5\n0", "4\n1 100000 100000 1\n100000"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(500, 2000); return `${arrIn(r.arr(n, 1, i < 3 ? 20 : 100000))}\n${r.int(0, i < 3 ? 20 : 100000)}`; },
    solve(inp) {
      const t = tokens(inp); const a = t.arr().sort((x, y) => x - y); const k = t.int();
      let l = 0, sum = 0, best = 0;
      for (let r = 0; r < a.length; r++) {
        sum += a[r];
        while (a[r] * (r - l + 1) - sum > k) sum -= a[l++];
        best = Math.max(best, r - l + 1);
      }
      return String(best);
    },
    brute(inp) {
      const t = tokens(inp); const a = t.arr(); const k = t.int();
      let best = 0;
      for (const target of a) {
        const costs = a.filter((x) => x <= target).map((x) => target - x).sort((x, y) => x - y);
        let used = 0, c = 0;
        for (const x of costs) { if (used + x > k) break; used += x; c++; }
        best = Math.max(best, c);
      }
      return String(best);
    },
    editorial: `Only increments are allowed, so the target value should be one of the elements, and the elements raised to it should be the largest ones below it. Sort the array.

Slide a window [l, r] with nums[r] as the target. Raising the whole window costs nums[r] * (r - l + 1) - sum(window). While that is more than k, move l right. The answer is the widest window seen. Time O(n log n) for the sort, O(n) for the window.`,
  },
  {
    lc: "reverse-string", title: "Reverse String", diff: "E", topics: ["String", "Two Pointers"],
    statement: `Given a string s, print it with its characters in the opposite order.

In languages with mutable strings or character arrays, try to do it in place with two pointers and O(1) extra memory.`,
    reads: [["s", "word"]],
    output: "s reversed.",
    constraints: "1 ≤ |s| ≤ 10000\ns has printable ASCII characters without spaces.",
    examples: [
      { in: "anobyt", why: "Last character first: t, y, b, o, n, a." },
      { in: "Level", why: "Case matters, so the result is leveL." },
    ],
    tests: ["x", "ab", "a1!b2@"],
    gen: (r, i) => r.str(i < 3 ? r.int(2, 10) : r.int(1000, 10000), "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?#"),
    solve: (inp) => inp.trim().split("").reverse().join(""),
    editorial: `Put one pointer at each end. Swap the two characters, then move the pointers towards each other; stop when they meet. Each character is touched once: O(n) time, O(1) extra memory.`,
  },
  {
    lc: "valid-palindrome", title: "Valid Palindrome", diff: "E", topics: ["String", "Two Pointers"],
    statement: `A phrase counts as a palindrome if, after turning upper-case letters into lower case and removing everything that is not a letter or a digit, it reads the same forwards and backwards.

Given a line of text s, decide whether it is a palindrome in this sense. A line with no letters or digits is a palindrome.`,
    reads: [["s", "str"]],
    output: "true or false.",
    constraints: "1 ≤ |s| ≤ 20000\ns has printable ASCII characters and spaces.",
    examples: [
      { in: "Never odd or even!", why: "Cleaned up it is neveroddoreven, which reads the same backwards." },
      { in: "race a car", why: "Cleaned up: raceacar, which backwards is racaecar." },
    ],
    tests: [".,", "0P", "ab_a", "A man, a plan, a canal: Panama", "1a2", "Was it a car or a cat I saw?"],
    gen: (r, i) => {
      const half = r.str(i < 3 ? 5 : 3000, "abcAB c1,.!");
      const s = half + (r.bool(0.3) ? "x" : "") + half.split("").reverse().join("");
      return (r.bool(0.4) ? s.replace(/a/, "q") : s).replace(/^ +| +$/g, "") || "a";
    },
    solve(inp) {
      const s = lines(inp)[0].toLowerCase().replace(/[^a-z0-9]/g, "");
      return bool(s === s.split("").reverse().join(""));
    },
    editorial: `Use two pointers from both ends. Skip characters that are not letters or digits; compare the two current characters case-insensitively; if they differ the answer is false, otherwise move both pointers inward. O(n) time and O(1) extra memory, without building a cleaned copy.`,
  },
  {
    lc: "largest-odd-number-in-string", title: "Largest Odd Number in String", diff: "E", topics: ["String", "Greedy"],
    statement: `You are given num, a string of decimal digits that represents a large integer. Among all non-empty contiguous substrings of num that are odd numbers, find the one with the largest value.

If no substring is odd, print -1.`,
    reads: [["num", "word"]],
    output: "The largest odd substring, exactly as it appears in num, or -1.",
    constraints: "1 ≤ |num| ≤ 10000\nnum has only digits and no leading zeros.",
    examples: [
      { in: "4206", why: "Every digit is even, so no substring is odd." },
      { in: "35427", why: "The whole number ends in 7, so it is odd and it is the largest." },
    ],
    tests: ["8", "1", "10", "123456", "2000003"],
    gen: (r, i) => { const n = i < 3 ? r.int(1, 8) : r.int(500, 10000); return String(r.int(1, 9)) + r.str(n - 1, "0123456789" + (r.bool() ? "" : "02468")); },
    solve(inp) {
      const s = inp.trim();
      for (let i = s.length - 1; i >= 0; i--) if (Number(s[i]) % 2) return s.slice(0, i + 1);
      return "-1";
    },
    editorial: `A number is odd exactly when its last digit is odd. A longer substring that starts at the first digit (num has no leading zeros) is always larger than any shorter one. So find the rightmost odd digit and print the prefix that ends there; if there is none, print -1. O(n).`,
  },
  {
    lc: "longest-common-prefix", title: "Longest Common Prefix", diff: "E", topics: ["String"],
    statement: `Given a list of words, find the longest string that every word starts with.

If the words have no common prefix, print -1.`,
    reads: [["words", "words"]],
    output: "The longest common prefix, or -1 if it is empty.",
    constraints: "1 ≤ n ≤ 200\n1 ≤ length of each word ≤ 200\nWords have lower-case English letters.",
    examples: [
      { in: "3\nflower flow flight", why: "All three start with fl; the third letters differ." },
      { in: "3\ndog racecar car", why: "dog and racecar start with different letters." },
    ],
    tests: ["1\nalone", "2\nab abc", "2\nabc abc", "3\nprefix prefixes pre"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 4) : r.int(50, 200);
      const base = r.str(r.int(0, 20), "ab");
      return `${n}\n${Array.from({ length: n }, () => base + r.str(r.int(1, 30), "abc")).join(" ")}`;
    },
    solve(inp) {
      const t = tokens(inp); const w = t.strs(t.int());
      let p = w[0];
      for (const x of w) while (!x.startsWith(p)) p = p.slice(0, -1);
      return p || "-1";
    },
    editorial: `Compare column by column: for position i, check that every word is longer than i and has the same character there as the first word; stop at the first mismatch. Another way: sort the words and compare only the first and the last. Time O(total length).`,
  },
  {
    lc: "isomorphic-strings", title: "Isomorphic Strings", diff: "E", topics: ["String", "Hash Table"],
    statement: `Two strings s and t of equal length are isomorphic if you can replace characters of s to get t, where every occurrence of a character is replaced by the same character, and no two different characters are replaced by the same one. A character may map to itself.

Decide whether s and t are isomorphic.`,
    reads: [["s", "word"], ["t", "word"]],
    output: "true or false.",
    constraints: "1 ≤ |s| = |t| ≤ 10000\ns and t have printable ASCII characters without spaces.",
    examples: [
      { in: "paper\ntitle", why: "p→t, a→i, e→l, r→e works everywhere." },
      { in: "foo\nbar", why: "o would have to become both a and r." },
    ],
    tests: ["a\nb", "ab\naa", "badc\nbaba", "abcd\nbcda"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 8) : r.int(1000, 10000);
      const s = r.str(n, "abcdef");
      const perm = r.shuffle("abcdefghij".split(""));
      let t = s.split("").map((ch) => perm[ch.charCodeAt(0) - 97]).join("");
      if (r.bool(0.5)) { const j = r.int(0, n - 1); t = t.slice(0, j) + r.pick("ghij".split("")) + t.slice(j + 1); }
      return `${s}\n${t}`;
    },
    solve(inp) {
      const [s, t] = tokens(inp).strs(2);
      const a = new Map(), b = new Map();
      for (let i = 0; i < s.length; i++) {
        if ((a.has(s[i]) && a.get(s[i]) !== t[i]) || (b.has(t[i]) && b.get(t[i]) !== s[i])) return "false";
        a.set(s[i], t[i]); b.set(t[i], s[i]);
      }
      return "true";
    },
    editorial: `Keep two maps: s-character → t-character and t-character → s-character. Walk both strings together. If a character already has a partner that differs from the current one, in either map, the answer is false. Checking both directions stops two characters of s from mapping to the same character of t. O(n).`,
  },
  {
    lc: "rotate-string", title: "Rotate String", diff: "E", topics: ["String"],
    statement: `A shift moves the first character of a string to its end: "abcde" becomes "bcdea".

Given s and goal, decide whether s can become goal after some number of shifts (zero shifts allowed).`,
    reads: [["s", "word"], ["goal", "word"]],
    output: "true or false.",
    constraints: "1 ≤ |s|, |goal| ≤ 5000\nLower-case English letters.",
    examples: [
      { in: "abcde\ncdeab", why: "Two shifts: bcdea, then cdeab." },
      { in: "abcde\nabced", why: "No number of shifts gives abced." },
    ],
    tests: ["a\na", "ab\nabc", "aa\naa", "abab\nbaba"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 8) : r.int(1000, 5000);
      const s = r.str(n, "ab");
      const k = r.int(0, n - 1);
      let g = s.slice(k) + s.slice(0, k);
      if (r.bool(0.4)) g = g.slice(0, -1) + (g.endsWith("a") ? "b" : "a");
      return `${s}\n${g}`;
    },
    solve(inp) { const [s, g] = tokens(inp).strs(2); return bool(s.length === g.length && (s + s).includes(g)); },
    editorial: `Every rotation of s is a substring of s + s, and every substring of s + s of length |s| is a rotation. So the answer is true exactly when the lengths match and goal occurs in s + s. With a linear string search (KMP) this is O(n).`,
  },
  {
    lc: "valid-anagram", title: "Valid Anagram", diff: "E", topics: ["String", "Hash Table"],
    statement: `Two words are anagrams when one is a rearrangement of the letters of the other, using every letter exactly once.

Given s and t, decide whether t is an anagram of s.`,
    reads: [["s", "word"], ["t", "word"]],
    output: "true or false.",
    constraints: "1 ≤ |s|, |t| ≤ 10000\nLower-case English letters.",
    examples: [
      { in: "listen\nsilent", why: "Same letters, different order." },
      { in: "rat\ncar", why: "t and c differ." },
    ],
    tests: ["a\na", "ab\na", "aab\nabb"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 8) : r.int(1000, 10000);
      const s = r.str(n, "abcde");
      let t = r.shuffle(s.split("")).join("");
      if (r.bool(0.4)) t = t.slice(1) + "z";
      return `${s}\n${t}`;
    },
    solve(inp) { const [s, t] = tokens(inp).strs(2); return bool(s.split("").sort().join("") === t.split("").sort().join("")); },
    editorial: `Count letters: 26 counters, add one for each letter of s, subtract one for each letter of t. The words are anagrams when the lengths are equal and every counter ends at zero. O(n) time, O(1) memory (26 counters).`,
  },
  {
    lc: "sort-characters-by-frequency", title: "Sort Characters By Frequency", diff: "M", topics: ["String", "Hash Table", "Sorting"],
    statement: `Rearrange the characters of s so that characters that occur more often come first. All copies of one character stay together.

When two characters occur equally often, the one with the smaller ASCII code comes first (digits before upper case before lower case).`,
    reads: [["s", "word"]],
    output: "The rearranged string.",
    constraints: "1 ≤ |s| ≤ 20000\ns has English letters and digits.",
    examples: [
      { in: "tree", why: "e occurs twice; r and t once each, and r comes before t." },
      { in: "Aabb", why: "b twice; then A before a, because upper case comes first in ASCII." },
    ],
    tests: ["z", "abc", "112233", "zzzzZZZ9"],
    gen: (r, i) => r.str(i < 3 ? r.int(2, 10) : r.int(2000, 20000), "aabbbcXYZ0123zz"),
    solve(inp) {
      const s = inp.trim(); const c = new Map();
      for (const ch of s) c.set(ch, (c.get(ch) || 0) + 1);
      return [...c].sort((a, b) => b[1] - a[1] || a[0].charCodeAt(0) - b[0].charCodeAt(0)).map(([ch, k]) => ch.repeat(k)).join("");
    },
    editorial: `Count each character (an array of 128 counters is enough). Sort the distinct characters by count, larger first, and by character code on ties; then print each character as many times as it occurs. There are at most 62 distinct characters, so the sort is tiny: O(n) overall. A bucket sort by frequency works too.`,
  },
  {
    lc: "check-if-array-is-sorted-and-rotated", title: "Check if Array Is Sorted and Rotated", diff: "E", topics: ["Array"],
    statement: `An array was first sorted in non-decreasing order and then rotated: some number of elements (possibly zero) were moved from its front to its back, keeping their order.

Given nums, decide whether it could have been made this way. Duplicates are allowed.`,
    reads: [["nums", "arr"]],
    output: "true or false.",
    constraints: "1 ≤ n ≤ 5000\n1 ≤ nums[i] ≤ 100",
    examples: [
      { in: "5\n3 4 5 1 2", why: "Sorted 1 2 3 4 5, rotated by three positions." },
      { in: "4\n2 1 3 4", why: "There are drops at 2→1 and at 4→2 (wrapping around): a rotated sorted array has at most one." },
    ],
    tests: ["1\n5", "3\n1 1 1", "3\n1 2 3", "4\n2 2 1 2", "4\n1 3 2 1"],
    gen: (r, i) => {
      const n = i < 3 ? r.int(2, 8) : r.int(1000, 5000);
      const a = r.arr(n, 1, 100).sort((x, y) => x - y);
      const k = r.int(0, n - 1);
      const b = a.slice(k).concat(a.slice(0, k));
      if (r.bool(0.4)) { const p = r.int(0, n - 1), q = r.int(0, n - 1); [b[p], b[q]] = [b[q], b[p]]; }
      return arrIn(b);
    },
    solve(inp) {
      const a = tokens(inp).arr();
      let drops = 0;
      for (let i = 0; i < a.length; i++) if (a[i] > a[(i + 1) % a.length]) drops++;
      return bool(drops <= 1);
    },
    brute(inp) {
      const a = tokens(inp).arr();
      const s = [...a].sort((x, y) => x - y).join(",");
      for (let k = 0; k < a.length; k++) if (a.slice(k).concat(a.slice(0, k)).join(",") === s) return "true";
      return "false";
    },
    editorial: `Look at every adjacent pair, including the pair (last, first). In a sorted array rotated by k > 0 there is exactly one place where a value is followed by a smaller one (the seam); with k = 0 the only drop can be from the last element back to the first. So count the positions i where nums[i] > nums[(i + 1) % n]: the answer is true when there is at most one. O(n).`,
  },
  {
    lc: "fibonacci-number", title: "Fibonacci Number", diff: "E", topics: ["Math", "Recursion", "Dynamic Programming"],
    statement: `The Fibonacci numbers start with F(0) = 0 and F(1) = 1, and every later one is the sum of the two before it: F(n) = F(n - 1) + F(n - 2).

Given n, print F(n). For the larger n here a plain recursive solution is far too slow, and the value needs a 64-bit integer.`,
    reads: [["n", "int"]],
    output: "F(n).",
    constraints: "0 ≤ n ≤ 90",
    examples: [
      { in: "6", why: "0, 1, 1, 2, 3, 5, 8: F(6) = 8." },
      { in: "1", why: "F(1) = 1 by definition." },
    ],
    tests: ["0", "2", "50", "90", "89"],
    gen: (r) => String(r.int(3, 90)),
    solve(inp) {
      const n = tokens(inp).int();
      let a = 0n, b = 1n;
      for (let i = 0; i < n; i++) [a, b] = [b, a + b];
      return String(a);
    },
    editorial: `Recursion without memory recomputes the same values again and again (exponential time). Instead keep only the last two values and step forward: (a, b) → (b, a + b), n times. Time O(n), memory O(1). F(90) is about 2.9 × 10^18, so use a 64-bit type (long in Java, long long in C/C++).`,
  },
];
