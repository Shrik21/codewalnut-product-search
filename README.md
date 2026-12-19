# SearchHub

Catalog product search: a small Spring Boot API and a React page. Search matches the start of a product name, optionally limited to one category, and pages on the server.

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

Automated tests do not need Docker. The `test` profile uses an in-memory catalog that applies the same prefix bounds, active filter, sort, and pagination as MongoDB.

```bash
cd backend && ./mvnw test
cd frontend && npm test
cd frontend && npm run build
```

## API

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

Products live in MongoDB collection `products`.

- `nameKey` is `name.toLowerCase(Locale.ROOT)`.
- A prefix is a half-open range, `nameKey >= prefix` and `nameKey < upperBound`, not a regular expression. Characters such as `+` and `.*` stay literal, and the bounds can use the index.
- Pagination is `skip` / `limit` in the query. `total` is an exact count of the same filter before paging.
- Indexes: `{ active: 1, nameKey: 1, _id: 1 }` and `{ active: 1, category: 1, nameKey: 1, _id: 1 }`.

`ProductCatalog` is the query port. `MongoProductCatalog` is the default implementation. Tests bind an in-memory implementation so the suite stays deterministic without a database.

The React page debounces the name field by 300ms, resets to page 0 when the query or category changes, and cancels stale searches with `AbortController` plus a request sequence number.

## AI tools and verification

Implemented with Cursor (Grok 4.7). Checked with:

- `cd backend && ./mvnw test`
- `cd frontend && npm test`
- `cd frontend && npm run build`

Those runs cover the exercise cases: `q=" ALPHA "` with `TOOLS` returns `FIX-001`, `FIX-002`, `FIX-003` and not `FIX-004`; `q="A+B"` returns only `FIX-005`; `q=".*"` returns nothing; `OFFICE` + `alpha` returns `FIX-007`; unknown categories and out-of-range `page` / `size` / `q` return 400; page size 2 walks the three tool matches and then an empty page with `total=3` and `totalPages=2`. The UI tests cover debounced typing, stale responses, page reset, USD formatting, pagination, and the empty and error states.

The same queries were also run against a local MongoDB server seeded with the 7 fixtures plus 200 generated products (207 documents, 195 active). Both compound indexes were present, and a tools prefix query used an index scan on `{active: 1, category: 1, nameKey: 1, _id: 1}`. The React page was checked in a browser: paging, the alpha and category filters, the empty `.*` search, USD prices, and a narrow viewport.
