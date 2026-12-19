#!/usr/bin/env bash
# Print executionStats for representative prefix and category+prefix searches.
set -euo pipefail

URI="${MONGODB_URI:-mongodb://127.0.0.1:27017/searchhub}"

mongosh --quiet "$URI" <<'EOF'
const prefix = {
  active: true,
  nameKey: { $gte: "alpha", $lt: "alphb" },
};
const categoryPrefix = {
  active: true,
  category: "TOOLS",
  nameKey: { $gte: "alpha", $lt: "alphb" },
};
const sort = { nameKey: 1, _id: 1 };

function summarize(label, stats) {
  const exec = stats.executionStats;
  const plan = stats.queryPlanner.winningPlan;
  const stage = JSON.stringify(plan);
  const indexName =
    (plan.inputStage && (plan.inputStage.indexName || (plan.inputStage.inputStage && plan.inputStage.inputStage.indexName))) ||
    (plan.queryPlan && plan.queryPlan.inputStage && plan.queryPlan.inputStage.indexName) ||
    null;
  print(`=== ${label} ===`);
  print(`nReturned=${exec.nReturned}`);
  print(`totalKeysExamined=${exec.totalKeysExamined}`);
  print(`totalDocsExamined=${exec.totalDocsExamined}`);
  print(`executionTimeMillis=${exec.executionTimeMillis}`);
  print(`indexName=${indexName}`);
  print(stage);
}

print(`products=${db.products.countDocuments()}`);
print("indexes=");
printjson(db.products.getIndexes().map((index) => ({ name: index.name, key: index.key })));

summarize(
  "prefix alpha",
  db.products.find(prefix).sort(sort).limit(20).explain("executionStats"),
);
summarize(
  "category TOOLS + prefix alpha",
  db.products.find(categoryPrefix).sort(sort).limit(20).explain("executionStats"),
);
summarize(
  "broad active page",
  db.products.find({ active: true }).sort(sort).limit(20).explain("executionStats"),
);
summarize(
  "exact count active",
  db.runCommand({
    explain: { count: "products", query: { active: true } },
    verbosity: "executionStats",
  }),
);
EOF
