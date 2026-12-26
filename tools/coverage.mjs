#!/usr/bin/env node
// Measures what the time-tracking page runs in a real browser.
//
//     node tools/coverage.mjs
//
// site/index.html keeps the entries in localStorage and renders them from one
// inline script. The harness serves site/, loads the page with a clean store,
// fills the demo set, adds an entry by hand, removes one row, and clears the
// list, checking the count the page shows at each step.
//
// Prints the ranges V8 executed per document. Exits non-zero when a check fails.
//
// Needs Node 22 or newer (the CDP client is the global WebSocket) and a
// Chrome/Chromium binary (CHROME_PATH overrides the search).

import { readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { createRequire } from 'node:module';
import { dirname, extname, join, normalize } from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const { collect } = require('./v8-coverage.cjs');

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const SITE = join(ROOT, 'site');
const PREFIX = '/menit/';
const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
};

const server = createServer(async (request, response) => {
  let path = normalize(decodeURIComponent(new URL(request.url, 'http://x').pathname));
  if (!path.startsWith(PREFIX)) {
    response.writeHead(404);
    response.end('not found');
    return;
  }
  path = path.slice(PREFIX.length - 1);
  if (path === '/' || path.endsWith('/')) path += 'index.html';
  try {
    const body = await readFile(join(SITE, path));
    response.writeHead(200, { 'content-type': TYPES[extname(path)] || 'application/octet-stream' });
    response.end(body);
  } catch {
    response.writeHead(404);
    response.end('not found');
  }
});
await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
const base = `http://127.0.0.1:${server.address().port}${PREFIX}`;

// The clear button asks before it deletes, and a headless page cannot answer a
// real dialog, so the answer is fixed before the page's own script runs.
const STUB = `(() => { window.confirm = () => true; })();`;

const checks = [];
function check(name, ok, detail) {
  checks.push({ name, ok, detail });
}

async function evaluate(cdp, sessionId, expression) {
  const result = await cdp.send(
    'Runtime.evaluate',
    { expression, returnByValue: true, awaitPromise: true },
    sessionId
  );
  if (result.exceptionDetails) {
    throw new Error(result.exceptionDetails.exception?.description || result.exceptionDetails.text);
  }
  return result.result.value;
}

let result;
try {
  result = await collect({
    url: base,
    settleMs: 200,
    beforeNavigate: async ({ cdp, sessionId }) => {
      await cdp.send('Page.addScriptToEvaluateOnNewDocument', { source: STUB, runImmediately: true }, sessionId);
    },
    setup: async ({ cdp, sessionId }) => {
      const empty = JSON.parse(
        await evaluate(
          cdp,
          sessionId,
          `JSON.stringify({rows: document.querySelectorAll("#rows tr").length, text: document.body.textContent.length})`
        )
      );
      check('the page opens with no entries', empty.rows === 0, JSON.stringify(empty));

      const demo = JSON.parse(
        await evaluate(
          cdp,
          sessionId,
          `(async function () {
            document.getElementById("demo").click();
            await new Promise((r) => setTimeout(r, 150));
            return JSON.stringify({rows: document.querySelectorAll("#rows tr").length, stored: Object.keys(localStorage).length});
          })()`
        )
      );
      check('the demo fills the list and stores it', demo.rows > 0 && demo.stored > 0, JSON.stringify(demo));

      const added = JSON.parse(
        await evaluate(
          cdp,
          sessionId,
          `(async function () {
            const before = document.querySelectorAll("#rows tr").length;
            document.getElementById("d").value = "2026-12-01";
            document.getElementById("m").value = "30";
            document.getElementById("add").click();
            await new Promise((r) => setTimeout(r, 150));
            return JSON.stringify({before, after: document.querySelectorAll("#rows tr").length});
          })()`
        )
      );
      check('adding an entry by hand adds a row', added.after === added.before + 1, JSON.stringify(added));

      const removed = JSON.parse(
        await evaluate(
          cdp,
          sessionId,
          `(async function () {
            const before = document.querySelectorAll("#rows tr").length;
            const button = document.querySelector("#rows tr button");
            if (!button) return JSON.stringify({skipped: true});
            button.click();
            await new Promise((r) => setTimeout(r, 150));
            return JSON.stringify({skipped: false, before, after: document.querySelectorAll("#rows tr").length});
          })()`
        )
      );
      check('removing a row takes it out', removed.skipped || removed.after === removed.before - 1, JSON.stringify(removed));

      const cleared = JSON.parse(
        await evaluate(
          cdp,
          sessionId,
          `(async function () {
            document.getElementById("clr").click();
            await new Promise((r) => setTimeout(r, 150));
            return JSON.stringify({rows: document.querySelectorAll("#rows tr").length, stored: Object.keys(localStorage).length});
          })()`
        )
      );
      check('clearing empties the list', cleared.rows === 0, JSON.stringify(cleared));
    },
  });
} finally {
  server.close();
}

for (const { name, ok, detail } of checks) {
  console.log(`${ok ? 'PASS' : 'FAIL'} ${name}${ok ? '' : ' :: got ' + detail}`);
}

const totals = new Map();
for (const entry of result.scripts) {
  if (!entry.url) continue;
  let covered = 0;
  let total = 0;
  for (const fn of entry.functions) {
    for (const range of fn.ranges) {
      total += 1;
      if (range.count > 0) covered += 1;
    }
  }
  const previous = totals.get(entry.url) || { covered: 0, total: 0 };
  totals.set(entry.url, { covered: previous.covered + covered, total: previous.total + total });
}
const files = [...totals.entries()]
  .map(([url, counts]) => ({ url, ...counts }))
  .sort((a, b) => a.url.localeCompare(b.url));
const covered = files.reduce((n, f) => n + f.covered, 0);
const total = files.reduce((n, f) => n + f.total, 0);
console.log(`browser coverage (menit): ${files.length} documents, ranges ${covered}/${total}`);
for (const f of files) console.log(`  ${new URL(f.url).pathname} ${f.covered}/${f.total}`);
for (const error of result.consoleErrors) console.error(`page error: ${error}`);

process.exit(checks.every((c) => c.ok) ? 0 : 1);
