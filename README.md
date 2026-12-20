# SearchHub

Catalog product search: a small Spring Boot API and a React page. Search matches the start of a product name, optionally limited to one category, and pages on the server.

## Architecture

```mermaid
flowchart LR
    subgraph Client["Frontend (React + Vite :5173)"]
        UI["SearchPage<br/>300ms debounce · page reset<br/>AbortController · sequence guard"]
    end

    subgraph API["Backend (Spring Boot :8080)"]
        Ctrl["ProductSearchController<br/>GET /api/products/search"]
        Svc["ProductSearchService<br/>validation · literal prefix bounds"]
        Port["ProductCatalog (port)"]
        MongoImpl["MongoProductCatalog"]
        MemImpl["InMemoryProductCatalog<br/>(test profile)"]
        Seeder["CatalogSeeder (on startup)<br/>7 fixtures + 200 / 50,000 sample"]
    end

    subgraph DB["MongoDB 7 (searchhub.products)"]
        Col[("products collection")]
        Idx1["Index: { active, nameKey, _id }"]
        Idx2["Index: { active, category, nameKey, _id }"]
    end

    UI -- "/api/products/search" --> Ctrl
    Ctrl --> Svc
    Svc --> Port
    Port --> MongoImpl
    Port -. "unit tests" .-> MemImpl
    MongoImpl -- "range query + exact count" --> Col
    Seeder -- "auto-seed + ensure indexes" --> Col
    Col --- Idx1
    Col --- Idx2
```

## Search Request Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant React as React SearchPage
    participant API as Spring Boot API
    participant Mongo as MongoDB (products)

    User->>React: Type query or pick category
    Note over React: Reset page to 0<br/>Debounce text input (300ms)<br/>Abort previous in-flight request<br/>Increment request sequence ID
    React->>API: GET /api/products/search?q=...&category=...&page=0&size=20
    Note over API: Validate q, category, page, size<br/>Trim & lowercase q (Locale.ROOT)<br/>Build half-open bounds [prefix, upperBound)
    API->>Mongo: find(active=true, prefix bounds, sort nameKey/_id, skip/limit)
    Mongo-->>API: Bounded page of matching products (IXSCAN + FETCH)
    API->>Mongo: countDocuments(same filter)
    Mongo-->>API: Exact total count (COUNT_SCAN)
    API-->>React: 200 OK { items, page, size, total, totalPages }
    Note over React: Verify sequence ID matches latest request<br/>(ignore any stale response)
    React-->>User: Render cards/table & Previous/Next pagination
```

## Run locally

Requirements: Java 21, Node.js 20+, and Docker (for MongoDB).

```bash
docker compose up -d
cd backend
./mvnw spring-boot:run
```

In another terminal:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The Vite dev server proxies `/api` to http://localhost:8080.

The API seeds 7 fixed fixtures plus a deterministic sample. The sample size defaults to 200 so startup stays quick. For the full set (50,000 generated products + 7 fixtures):

```bash
CATALOG_GENERATED_COUNT=50000 ./mvnw spring-boot:run
```

Drop the database volume to reseed after changing that count:

```bash
docker compose down -v
docker compose up -d
```

MongoDB listens on `mongodb://localhost:27017/searchhub`. Override it with `MONGODB_URI` if needed.

## Tests

Fast backend tests use the `test` profile and an in-memory catalog that applies the same prefix bounds, active filter, sort, and pagination as MongoDB. The real-MongoDB integration test starts MongoDB 7 with Testcontainers and needs a working Docker daemon; without Docker it is skipped, so `./mvnw test` still passes.

```bash
cd backend && ./mvnw test
cd frontend && npm test
cd frontend && npm run build
```

Playwright covers three browser journeys against the running stack (MongoDB, the API, and the Vite page):

```bash
docker compose up -d
cd frontend
npx playwright install chromium
npm run test:e2e
```

`npm run test:e2e` starts the API and Vite when they are not already running. The journeys filter by prefix and category, page with Previous/Next, reset the page when the query or category changes, show the empty `.*` state, surface API errors, and keep newer results when an earlier search response is delayed.

## API

Interactive docs: Swagger UI at http://localhost:8080/swagger-ui.html, OpenAPI JSON at http://localhost:8080/v3/api-docs (served by the backend while it runs).

Operations (Spring Boot Actuator): `GET /actuator/health` (includes MongoDB, liveness and readiness probes), `/actuator/info` and `/actuator/metrics`. Everything else (env, beans, etc.) is deliberately not exposed.

`GET /api/products/search`

| Param | Default | Rules |
| --- | --- | --- |
| `q` | empty | Trimmed, lowercased with `Locale.ROOT`, literal name prefix. Longer than 80 characters is HTTP 400. Blank matches every active product. |
| `category` | empty | Empty means all. Otherwise exactly `TOOLS`, `OFFICE`, or `ELECTRONICS`. |
| `page` | `0` | Integer from 0 through 1000. |
| `size` | `20` | Integer from 1 through 100. |

Invalid values return HTTP 400 and a JSON body (`status`, `error`, `message`, `errors`). A valid page past the end returns an empty `items` array and leaves `total` and `totalPages` unchanged. `totalPages` is 0 when `total` is 0.

Only active products are returned. Results are ordered by normalized name, then id. `nameKey` and `active` are not in the response.

## Design

### Where the data comes from

All search results come from MongoDB, not from files or memory: database `searchhub`, collection `products` (`mongodb://localhost:27017/searchhub`, or `MONGODB_URI`).

- On startup `CatalogSeeder` inserts the 7 fixed fixtures (`FIX-001` to `FIX-007`) plus a deterministic generated sample (200 by default, 50,000 with `CATALOG_GENERATED_COUNT=50000`) and ensures both indexes exist.
- Seeding only happens when the collection is empty. If the document count differs from what the setting expects, the seeder logs a warning and leaves the data alone. Drop the collection or database to reseed.
- Every search is a MongoDB query: the active filter, prefix range, category, sort, `skip` / `limit` and the exact count all run in the database. Nothing is filtered or paged in Java or in the browser.
- The fast unit and API tests use an in-memory copy of the same rules instead, so they never touch your database. Only the Testcontainers integration test uses a real (temporary) MongoDB.
- Any MongoDB 7 instance works. Docker Compose is the documented way, but a locally installed MongoDB service listening on port 27017 is fine too.

### Schema and queries

Products live in MongoDB collection `products`.

- `nameKey` is `name.toLowerCase(Locale.ROOT)`.
- A prefix is a half-open range, `nameKey >= prefix` and `nameKey < upperBound`, not a regular expression. Characters such as `+` and `.*` stay literal, and the bounds can use the index.
- Pagination is `skip` / `limit` in the query. `total` is an exact count of the same filter before paging.
- Indexes: `{ active: 1, nameKey: 1, _id: 1 }` and `{ active: 1, category: 1, nameKey: 1, _id: 1 }`.

`ProductCatalog` is the query port. `MongoProductCatalog` is the default implementation. Unit tests bind an in-memory implementation so that suite stays deterministic without a database.

The React page uses a combined search bar, card or table results, and optional dark mode. It debounces the name field by 300ms, resets to page 0 when the query or category changes, and cancels stale searches with `AbortController` plus a request sequence number.

## Performance & Scaling

On the full **50,007-document** seed (47,065 active), warmed broad-search latency stayed well under the 200 ms p95 goal: **p50 31.15 ms · p95 40.27 ms · max 48.42 ms** locally on Windows (and **p50 16.53 ms · p95 17.98 ms · max 20.67 ms** on a 4 vCPU Linux VM with MongoDB in Docker).

<details>
<summary>Benchmark details &amp; reproduction commands (50,007 documents)</summary>

Measured on a local Windows machine after seeding the full catalog:

| Item | Value |
| --- | --- |
| Hardware | AMD Ryzen 7 5800H (8 cores / 16 threads), 15.4 GiB RAM, Windows 11 |
| Runtime | Java 21.0.1, MongoDB 7.0 (local Windows service), API on the same host |
| Seed | 50,007 documents (50,000 generated + 7 fixtures); 47,065 active |
| Query | `GET /api/products/search?page=0&size=20` (blank `q`, all categories) |
| Warmup / runs | 10 warmup requests, then 60 sequential searches |
| p50 | 31.15 ms |
| p95 | 40.27 ms |
| max | 48.42 ms |

Reproduce with MongoDB and the API running on the 50,007-document seed:

```bash
node scripts/benchmark.mjs
bash scripts/explain-search.sh
```

</details>

<details>
<summary>MongoDB <code>explain("executionStats")</code> &amp; scaling trade-offs</summary>

`explain("executionStats")` on the 50,007-document collection:

| Query | indexName | totalKeysExamined | totalDocsExamined | nReturned |
| --- | --- | --- | --- | --- |
| Prefix `alpha`, sort `nameKey,_id`, limit 20 | `products_active_nameKey_id` | 4 | 4 | 4 |
| `TOOLS` + prefix `alpha`, same sort/limit | `products_active_category_nameKey_id` | 3 | 3 | 3 |
| Broad active page, limit 20 | `products_active_nameKey_id` | 20 | 20 | 20 |
| Exact count of active products | `products_active_nameKey_id` (`COUNT_SCAN`) | 47,066 | 0 | 0 |

The page query itself stays bounded: the winning plan is an index scan plus fetch of at most `size` documents. Exact `total` is the expensive part of a broad search. `countDocuments({ active: true })` walks 47,066 index keys and examines no documents, which is acceptable at 50k rows and grows linearly with the matching set.

Trade-offs:

- `skip` / `limit` keeps the API simple and matches the spec page cap of 1000, but deep pages still walk skipped index keys. Cursor or keyset pagination (`nameKey` + `_id` after the last hit) avoids that skip cost.
- Returning an exact `total` on every request is convenient for “Page X of Y”. A capped count (`limit` the count, or show “1000+”) would keep broad searches cheaper if the catalog grows well past this seed.
- Two compound indexes cover the unfiltered and category-filtered shapes. Writes maintain both indexes; that is the cost of keeping prefix + category lookups on an index.

Correctness still comes first: literal prefix bounds, `active=true`, deterministic sort, and server-side paging.

</details>

## AI tools and verification

Implemented with Cursor (Grok 4.7). Checked with:

- `cd backend && ./mvnw test` — 113 tests (unit tests for validation, in-memory catalog, paging, prefix bounds, models; MockMvc API tests; OpenAPI/Swagger docs tests; Actuator endpoint tests); 9 of them are `MongoProductSearchIntegrationTest` against Testcontainers MongoDB and are skipped when Docker is not available
- `cd frontend && npm test` — 38 Vitest tests (search page behavior, API client, USD formatting, layout and theme toggles)
- `cd frontend && npm run build`
- `cd frontend && npm run test:e2e` — 3 Playwright journeys
- `node scripts/benchmark.mjs` and `bash scripts/explain-search.sh` on the 50,007-document seed

Those runs cover the exercise cases: `q=" ALPHA "` with `TOOLS` returns `FIX-001`, `FIX-002`, `FIX-003` and not `FIX-004`; `q="A+B"` returns only `FIX-005`; `q=".*"` returns nothing; `OFFICE` + `alpha` returns `FIX-007`; unknown categories and out-of-range `page` / `size` / `q` return 400; page size 2 walks the three tool matches and then an empty page with `total=3` and `totalPages=2`. Both compound indexes are present on real MongoDB. The UI tests cover debounced typing, stale responses, page reset, USD formatting, pagination, and the empty and error states. Playwright repeats the search, paging, empty, error, and delayed-stale-response journeys in Chromium against the current search bar, cards, and theme toggle.
