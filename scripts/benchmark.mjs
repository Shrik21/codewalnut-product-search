#!/usr/bin/env node
/**
 * Warm GET /api/products/search, then run sequential broad searches and
 * report p50, p95, and max latency in milliseconds.
 *
 * Usage:
 *   node scripts/benchmark.mjs
 *   SEARCH_URL=http://127.0.0.1:8080/api/products/search RUNS=60 node scripts/benchmark.mjs
 */

const searchUrl =
  process.env.SEARCH_URL ?? "http://127.0.0.1:8080/api/products/search?page=0&size=20";
const runs = Number(process.env.RUNS ?? 60);
const warmup = Number(process.env.WARMUP ?? 10);

if (!Number.isInteger(runs) || runs < 1) {
  throw new Error("RUNS must be a positive integer");
}
if (!Number.isInteger(warmup) || warmup < 0) {
  throw new Error("WARMUP must be an integer >= 0");
}

async function once() {
  const started = performance.now();
  const response = await fetch(searchUrl, { headers: { Accept: "application/json" } });
  const body = await response.json();
  const elapsedMs = performance.now() - started;
  if (!response.ok) {
    throw new Error(`Search failed (${response.status}): ${JSON.stringify(body)}`);
  }
  return { elapsedMs, total: body.total, pageSize: body.items?.length ?? 0 };
}

function percentile(sorted, p) {
  const rank = Math.ceil((p / 100) * sorted.length) - 1;
  return sorted[Math.min(sorted.length - 1, Math.max(0, rank))];
}

function round(value) {
  return Math.round(value * 100) / 100;
}

for (let i = 0; i < warmup; i += 1) {
  await once();
}

const samples = [];
let lastTotal = null;
let lastPageSize = null;
for (let i = 0; i < runs; i += 1) {
  const result = await once();
  samples.push(result.elapsedMs);
  lastTotal = result.total;
  lastPageSize = result.pageSize;
}

const sorted = [...samples].sort((a, b) => a - b);
const report = {
  url: searchUrl,
  warmup,
  runs,
  total: lastTotal,
  pageSize: lastPageSize,
  p50Ms: round(percentile(sorted, 50)),
  p95Ms: round(percentile(sorted, 95)),
  maxMs: round(sorted[sorted.length - 1]),
  minMs: round(sorted[0]),
};

console.log(`url=${report.url}`);
console.log(`warmup=${report.warmup} runs=${report.runs} total=${report.total} pageSize=${report.pageSize}`);
console.log(`p50=${report.p50Ms}ms p95=${report.p95Ms}ms max=${report.maxMs}ms min=${report.minMs}ms`);
console.log(JSON.stringify(report));
