import { useEffect, useRef, useState } from "react";
import { searchProducts } from "./api/searchProducts";
import { formatUsd } from "./format";

export const SEARCH_DEBOUNCE_MS = 300;
export const PAGE_SIZE = 20;

const CATEGORY_ICON = { TOOLS: "🔧", OFFICE: "📎", ELECTRONICS: "🔌" };

function initialTheme() {
  try {
    const saved = window.localStorage.getItem("searchhub-theme");
    if (saved === "dark" || saved === "light") return saved;
  } catch {
    /* ignore */
  }
  return window.matchMedia?.("(prefers-color-scheme: dark)")?.matches ? "dark" : "light";
}

export default function SearchPage() {
  const [theme, setTheme] = useState(initialTheme);
  const [view, setView] = useState("grid");
  const [draftQuery, setDraftQuery] = useState("");
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const queryRef = useRef(query);
  const requestSeq = useRef(0);

  useEffect(() => {
    document.documentElement.setAttribute("data-bs-theme", theme);
    try {
      window.localStorage.setItem("searchhub-theme", theme);
    } catch {
      /* ignore */
    }
  }, [theme]);

  useEffect(() => {
    const timer = setTimeout(() => {
      if (queryRef.current !== draftQuery) {
        queryRef.current = draftQuery;
        setQuery(draftQuery);
        setPage(0);
      }
    }, SEARCH_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [draftQuery]);

  useEffect(() => {
    const controller = new AbortController();
    const requestId = ++requestSeq.current;
    setLoading(true);
    setError(null);

    searchProducts({
      q: query,
      category,
      page,
      size: PAGE_SIZE,
      signal: controller.signal,
    })
      .then((result) => {
        if (requestId !== requestSeq.current) {
          return;
        }
        setData(result);
        setError(null);
        setLoading(false);
      })
      .catch((caught) => {
        if (caught?.name === "AbortError") {
          return;
        }
        if (requestId !== requestSeq.current) {
          return;
        }
        setData(null);
        setError(caught?.message || "Search failed");
        setLoading(false);
      });

    return () => {
      controller.abort();
    };
  }, [query, category, page]);

  function onCategoryChange(event) {
    setCategory(event.target.value);
    setPage(0);
  }

  const showResults = !loading && !error && data && data.items.length > 0;
  const showEmpty = !loading && !error && data && data.items.length === 0;
  const previousDisabled = loading || page <= 0;
  const nextDisabled = loading || data == null || page + 1 >= data.totalPages;

  return (
    <>
      <header className="hero">
        <div className="container">
          <div className="d-flex align-items-center gap-3">
            <span className="brand-mark" aria-hidden="true">
              <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
                <circle cx="11" cy="11" r="7" />
                <path d="m20 20-3.5-3.5" />
              </svg>
            </span>
            <div>
              <h1 className="h3 mb-0 fw-bold">SearchHub</h1>
              <p className="mb-0 hero-sub">Find any product in the catalog, fast</p>
            </div>
            <button
              type="button"
              className="btn theme-toggle ms-auto"
              onClick={() => setTheme((t) => (t === "dark" ? "light" : "dark"))}
              aria-label={theme === "dark" ? "Switch to light theme" : "Switch to dark theme"}
            >
              <span aria-hidden="true">{theme === "dark" ? "☀️" : "🌙"}</span>
            </button>
          </div>
        </div>
      </header>
      <main className="container pb-5 main-pull">
        <section className="search-bar mb-4" aria-label="Search products">
          <form role="search" onSubmit={(event) => event.preventDefault()}>
            <div className="search-shell">
              <div className="search-field search-field-main">
                <label htmlFor="product-name" className="field-label">
                  Product name
                </label>
                <div className="input-icon">
                  <svg className="input-icon-svg" aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" /></svg>
                  <input
                    id="product-name"
                    type="search"
                    className="search-input"
                    value={draftQuery}
                    onChange={(event) => setDraftQuery(event.target.value)}
                    placeholder="Start typing a product name…"
                    autoComplete="off"
                    aria-describedby="product-name-help"
                  />
                  {draftQuery && (
                    <button
                      type="button"
                      className="input-clear"
                      aria-label="Clear search"
                      onClick={() => setDraftQuery("")}
                    >
                      <span aria-hidden="true">×</span>
                    </button>
                  )}
                </div>
              </div>
              <div className="search-divider" aria-hidden="true"></div>
              <div className="search-field search-field-cat">
                <label htmlFor="category" className="field-label">
                  Category
                </label>
                <select
                  id="category"
                  className="search-select"
                  value={category}
                  onChange={onCategoryChange}
                >
                  <option value="">All</option>
                  <option value="TOOLS">TOOLS</option>
                  <option value="OFFICE">OFFICE</option>
                  <option value="ELECTRONICS">ELECTRONICS</option>
                </select>
              </div>
            </div>
            <div id="product-name-help" className="search-help">
              <span>Prefix match on the product name. Updates shortly after you stop typing.</span>
              <span className="chips">
                <span className="chips-label">Try:</span>
                {["Alpha", "A+B", "Bright"].map((term) => (
                  <button key={term} type="button" className="chip" onClick={() => setDraftQuery(term)}>
                    {term}
                  </button>
                ))}
              </span>
            </div>
          </form>
        </section>

        <section aria-busy={loading}>
          <div className="d-flex align-items-center justify-content-between mb-2">
            <h2 className="h5 fw-semibold mb-0">Results</h2>
            <div className="btn-group view-toggle" role="group" aria-label="Result layout">
              <button
                type="button"
                className={`btn btn-sm ${view === "grid" ? "active" : ""}`}
                aria-pressed={view === "grid"}
                onClick={() => setView("grid")}
              >
                Cards
              </button>
              <button
                type="button"
                className={`btn btn-sm ${view === "list" ? "active" : ""}`}
                aria-pressed={view === "list"}
                onClick={() => setView("list")}
              >
                Table
              </button>
            </div>
          </div>
          <div role="status" aria-live="polite" className="d-flex flex-wrap align-items-center gap-3 mb-3 result-meta">
            {loading ? (
              <span className="d-inline-flex align-items-center gap-2">
                <span className="spinner-border spinner-border-sm text-primary" aria-hidden="true"></span>
                <span>Loading products...</span>
              </span>
            ) : error ? (
              <span>Unable to load products.</span>
            ) : (
              <>
                <span className="count-pill">
                  {data.total} {data.total === 1 ? "product" : "products"}
                </span>
                <span className="text-secondary">
                  {data.totalPages === 0
                    ? "Page 0 of 0"
                    : `Page ${data.page + 1} of ${data.totalPages}`}
                </span>
              </>
            )}
          </div>

          {data && !loading && !error && data.total > 0 && (
            <p className="range-line">
              Showing {data.page * data.size + 1}–{Math.min((data.page + 1) * data.size, data.total)} of {data.total}
              {(query || category) && (
                <button
                  type="button"
                  className="btn btn-link btn-sm p-0 ms-3 align-baseline"
                  onClick={() => {
                    queryRef.current = "";
                    setDraftQuery("");
                    setQuery("");
                    setCategory("");
                    setPage(0);
                  }}
                >
                  Reset filters
                </button>
              )}
            </p>
          )}

          {error && (
            <div role="alert" className="alert alert-danger">
              {error}
            </div>
          )}

          {showEmpty && (
            <div className="empty-state card">
              <div className="card-body text-center py-5">
                <div className="empty-icon" aria-hidden="true">∅</div>
                <p className="mb-1 fw-semibold">No products match your search.</p>
                <p className="mb-0 text-secondary small">Try a shorter prefix or choose another category.</p>
              </div>
            </div>
          )}

          {loading && (
            <div className="card results-card" aria-hidden="true">
              {[0, 1, 2, 3, 4].map((row) => (
                <div key={row} className="skeleton-row">
                  <span className="skeleton" style={{ width: `${40 + ((row * 13) % 30)}%` }}></span>
                </div>
              ))}
            </div>
          )}

          {showResults && view === "grid" && (
            <ul className="product-grid list-unstyled mb-0">
              {data.items.map((item) => (
                <li key={item.id} className="product-card card">
                  <div className="card-body">
                    <div className="d-flex align-items-start justify-content-between mb-3">
                      <span className={`cat-tile cat-${item.category.toLowerCase()}`} aria-hidden="true">
                        {CATEGORY_ICON[item.category] ?? "📦"}
                      </span>
                      <span className="text-secondary item-id">{item.id}</span>
                    </div>
                    <h3 className="h6 fw-semibold mb-2 product-name">{item.name}</h3>
                    <div className="d-flex align-items-center justify-content-between">
                      <span className={`badge cat cat-${item.category.toLowerCase()}`}>{item.category}</span>
                      <span className="product-price">{formatUsd(item.priceCents)}</span>
                    </div>
                  </div>
                </li>
              ))}
            </ul>
          )}

          {showResults && view === "list" && (
            <div className="table-responsive card results-card">
              <table className="table table-hover align-middle mb-0">
                <caption className="visually-hidden">Matching products</caption>
                <thead>
                  <tr>
                    <th scope="col">Name</th>
                    <th scope="col">Category</th>
                    <th scope="col" className="price">
                      Price
                    </th>
                    <th scope="col">Id</th>
                  </tr>
                </thead>
                <tbody>
                  {data.items.map((item) => (
                    <tr key={item.id}>
                      <td className="fw-medium">{item.name}</td>
                      <td>
                        <span className={`badge cat cat-${item.category.toLowerCase()}`}>{item.category}</span>
                      </td>
                      <td className="price fw-semibold">{formatUsd(item.priceCents)}</td>
                      <td className="text-secondary item-id">{item.id}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          <nav aria-label="Result pages" className="pager d-flex align-items-center justify-content-between gap-2 mt-4">
            <button
              type="button"
              className="btn btn-outline-primary px-3"
              onClick={() => setPage((current) => Math.max(0, current - 1))}
              disabled={previousDisabled}
            >
              <span aria-hidden="true">‹ </span>Previous
            </button>
            <button
              type="button"
              className="btn btn-primary px-4"
              onClick={() => setPage((current) => current + 1)}
              disabled={nextDisabled}
            >
              Next<span aria-hidden="true"> ›</span>
            </button>
          </nav>
        </section>
      </main>
      <footer className="site-footer">SearchHub · Spring Boot + MongoDB + React</footer>
    </>
  );
}
