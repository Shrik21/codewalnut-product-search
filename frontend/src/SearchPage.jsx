import { useEffect, useRef, useState } from "react";
import { searchProducts } from "./api/searchProducts";
import { formatUsd } from "./format";

export const SEARCH_DEBOUNCE_MS = 300;
export const PAGE_SIZE = 20;

export default function SearchPage() {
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
      <header className="bg-dark text-white py-3 mb-4">
        <div className="container">
          <h1 className="h3 mb-1">SearchHub</h1>
          <p className="mb-0 text-white-50">Catalog product search</p>
        </div>
      </header>
      <main className="container pb-5">
        <section className="card shadow-sm mb-4">
          <div className="card-body">
            <form role="search" onSubmit={(event) => event.preventDefault()}>
              <div className="row g-3">
                <div className="col-12 col-md-8">
                  <label htmlFor="product-name" className="form-label">
                    Product name
                  </label>
                  <input
                    id="product-name"
                    type="search"
                    className="form-control"
                    value={draftQuery}
                    onChange={(event) => setDraftQuery(event.target.value)}
                    placeholder="Alpha"
                    autoComplete="off"
                    aria-describedby="product-name-help"
                  />
                  <div id="product-name-help" className="form-text">
                    Prefix match on the product name. Search updates shortly after you stop typing.
                  </div>
                </div>
                <div className="col-12 col-md-4">
                  <label htmlFor="category" className="form-label">
                    Category
                  </label>
                  <select
                    id="category"
                    className="form-select"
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
            </form>
          </div>
        </section>

        <section aria-busy={loading}>
          <h2 className="h5">Results</h2>
          <div role="status" aria-live="polite" className="d-flex flex-wrap gap-3 mb-3">
            {loading ? (
              <span>Loading products...</span>
            ) : error ? (
              <span>Unable to load products.</span>
            ) : (
              <>
                <span>
                  {data.total} {data.total === 1 ? "product" : "products"}
                </span>
                <span>
                  {data.totalPages === 0
                    ? "Page 0 of 0"
                    : `Page ${data.page + 1} of ${data.totalPages}`}
                </span>
              </>
            )}
          </div>

          {error && (
            <div role="alert" className="alert alert-danger">
              {error}
            </div>
          )}

          {showEmpty && <p className="text-secondary">No products match your search.</p>}

          {showResults && (
            <div className="table-responsive card shadow-sm">
              <table className="table table-striped align-middle mb-0">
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
                      <td>{item.name}</td>
                      <td>{item.category}</td>
                      <td className="price">{formatUsd(item.priceCents)}</td>
                      <td>{item.id}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          <nav aria-label="Result pages" className="d-flex align-items-center gap-2 mt-3">
            <button
              type="button"
              className="btn btn-outline-secondary"
              onClick={() => setPage((current) => Math.max(0, current - 1))}
              disabled={previousDisabled}
            >
              Previous
            </button>
            <button
              type="button"
              className="btn btn-outline-secondary"
              onClick={() => setPage((current) => current + 1)}
              disabled={nextDisabled}
            >
              Next
            </button>
          </nav>
        </section>
      </main>
    </>
  );
}
