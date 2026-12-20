# Catalog search

Spring Boot search API + React search page for the SearchHub catalog, built from the
search part of the Greenfield spec. Login, admin (hide/unhide) and deployment are out
of scope for this exercise, as agreed in the assignment email.

```
backend/    Spring Boot 3.5, Java 21, MongoDB
frontend/   React 18 + Vite + Bootstrap 5
scripts/    benchmark.py
```

## Running it

Needs Java 21, Maven, Node 20+ and a MongoDB 7 on `localhost:27017`.

```bash
docker compose up -d          # or any local mongod
cd backend && mvn spring-boot:run
```

On first start the backend creates the indexes and seeds 50,007 products (the 7 spec
fixtures + 50,000 generated `Item NNNNN` rows, every 25th one inactive). If the
collection already has data the seed is skipped. Use `MONGODB_URI` to point somewhere else.

```bash
cd frontend && npm install && npm run dev
```

Open http://localhost:5173. Vite proxies `/api` to the backend on 8080.

## API

`GET /api/products/search?q=alpha&category=TOOLS&page=0&size=20`

| param    | default | rules |
|----------|---------|-------|
| q        | empty   | trimmed, lowercased (`Locale.ROOT`), max 80 chars, literal prefix on `nameKey` |
| category | empty   | `TOOLS`, `OFFICE`, `ELECTRONICS`, exact case |
| page     | 0       | 0–1000 |
| size     | 20      | 1–100 |

Bad input → `400 {"status":400,"message":"..."}`. The response only has `id, name, category, priceCents`.

## Decisions

**Prefix match without regex.** `q` is turned into a range: `nameKey >= "alp" AND nameKey < "alp￿"`.
User text is only ever compared as a string, so `.*` and `A+B` are literal (A4), and there is no
escaping to get wrong. A range on an indexed field is also something Mongo can do with a tight
index bound. A `^`-anchored regex with `Pattern.quote` would also work, but the spec says not to
build regexes from user input, and the range is simpler to reason about.

**Validation in one place.** The controller takes the raw strings and `SearchRequest.of(...)`
parses them, so `size=abc` is a clean 400 instead of a Spring type-conversion error, and the
rules are unit tested without starting Spring.

**Indexes.** Every query has `active = true`, sometimes `category`, then a range/sort on `nameKey`
and a tie-break on `_id`. So:

- `{active:1, nameKey:1, _id:1}`: no category filter
- `{active:1, category:1, nameKey:1, _id:1}`: with category

Equality fields come first and the sort fields follow, so Mongo walks the index in order and stops
after `skip + limit`. There's no in-memory SORT stage. `ProductSearchApiTest.searchUsesIndexWithoutInMemorySort`
checks this.

**Frontend stale responses.** The search hook aborts the previous request with `AbortController`
and also tags each request with an id, and only the latest id may update state. The abort alone
isn't enough: a response that has already arrived can still resolve after a newer one was started.

## Performance

Measured on: i5-1135G7 (8 threads), 14 GB RAM, Ubuntu, MongoDB 7.0.14 local, 50,007 documents.

```
python3 scripts/benchmark.py http://localhost:8080 60
runs=60 p50=16.5ms p95=34.4ms max=36.4ms
```

The 60 runs are sequential HTTP calls across blank, short-prefix, category and `page=500` queries, after warm-up.

Explain plan (`executionStats`, first page, size 20):

| filter | index | keys examined | docs examined | SORT stage |
|---|---|---|---|---|
| `{active:true}` | active_nameKey_id | 20 | 20 | no |
| `{active:true, category:TOOLS, nameKey: item…}` | active_category_nameKey_id | 20 | 20 | no |

Trade-offs:
- **Exact `total`** needs a second `countDocuments` over the same filter. It is covered by the index
  but still scales with the number of matches (about 48k for a blank query). For a much bigger catalog
  I'd look at an estimated count for blank queries or a "1000+" cap.
- **Deep pages** use skip, which costs O(page × size) keys. The spec caps page at 1000, which bounds it.
  Past that, keyset pagination (`after=(nameKey,_id)`) would make every page cost the same.

## Tests

```bash
cd backend && mvn test      # 21 tests
cd frontend && npm test     # 6 tests
```

- `SearchRequestTest`, `SearchResultTest`: normalization, category parsing, page/size bounds, totalPages.
- `ProductSearchApiTest`: full Spring context + MockMvc against a real `mongod`
  (flapdoodle embedded Mongo, so no Docker needed). It covers acceptance cases A3–A8 from the spec.
- `SearchPage.test.jsx`: results/price formatting, debounce (one request for a typed word), an older
  slow response not overwriting newer results, category change resetting to page 0, empty and error states.

Not done (out of time-box): Playwright browser tests. The debounce/stale cases are covered at
component level with a mocked `fetch` instead.

## AI usage

I used Claude Code (Anthropic) as a coding assistant for scaffolding and a first draft of the
backend, frontend and tests. I checked it by:

- running both test suites and the spec's A3–A8 cases with curl against the full 50,007-row seed;
- checking the explain plans by hand, which is where the keys/docs-examined numbers above come from;
- clicking through the UI and watching the network tab to confirm one request per typed word.

One frontend test passed on its own but failed in the full run. The cause was that React Testing Library
wasn't cleaning up between tests (vitest runs without globals here). That's fixed in `setupTests.js`.
