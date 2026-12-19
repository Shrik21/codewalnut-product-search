import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import SearchPage, { SEARCH_DEBOUNCE_MS } from "../SearchPage";

function pageResult(overrides = {}) {
  return {
    items: [
      {
        id: "FIX-001",
        name: "Alpha Drill",
        category: "TOOLS",
        priceCents: 10000,
      },
    ],
    page: 0,
    size: 20,
    total: 1,
    totalPages: 1,
    ...overrides,
  };
}

function jsonResponse(body, ok = true, status = 200) {
  return {
    ok,
    status,
    json: async () => body,
  };
}

function paramsOf(url) {
  return new URL(String(url), "http://localhost").searchParams;
}

describe("SearchPage", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it("shows a loading state until results arrive", async () => {
    let resolveFetch;
    vi.stubGlobal(
      "fetch",
      vi.fn(
        () =>
          new Promise((resolve) => {
            resolveFetch = resolve;
          }),
      ),
    );

    render(<SearchPage />);
    expect(screen.getByRole("status")).toHaveTextContent("Loading products...");

    await act(async () => {
      resolveFetch(jsonResponse(pageResult()));
    });

    expect(await screen.findByText("Alpha Drill")).toBeInTheDocument();
    expect(screen.queryByText("Loading products...")).not.toBeInTheDocument();
  });

  it("formats prices in USD", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () =>
        jsonResponse(
          pageResult({
            total: 2,
            items: [
              {
                id: "FIX-001",
                name: "Alpha Drill",
                category: "TOOLS",
                priceCents: 10000,
              },
              {
                id: "FIX-007",
                name: "Alpha Notebook",
                category: "OFFICE",
                priceCents: 1250,
              },
            ],
          }),
        ),
      ),
    );

    render(<SearchPage />);
    expect(await screen.findByText("$100.00")).toBeInTheDocument();
    expect(screen.getByText("$12.50")).toBeInTheDocument();
  });

  it("debounces typing and sends the final prefix once", async () => {
    const user = userEvent.setup({ delay: null });
    const urls = [];
    vi.stubGlobal(
      "fetch",
      vi.fn((url) => {
        urls.push(String(url));
        return Promise.resolve(jsonResponse(pageResult()));
      }),
    );

    render(<SearchPage />);
    expect(await screen.findByText("Alpha Drill")).toBeInTheDocument();
    const afterMount = urls.length;
    expect(afterMount).toBe(1);
    expect(paramsOf(urls[0]).get("q")).toBeNull();
    expect(paramsOf(urls[0]).get("page")).toBe("0");
    expect(paramsOf(urls[0]).get("size")).toBe("20");
    expect(urls[0].startsWith("/api/products/search?")).toBe(true);

    await user.type(screen.getByLabelText("Product name"), "alpha");
    expect(urls).toHaveLength(afterMount);

    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, SEARCH_DEBOUNCE_MS + 40));
    });
    expect(urls).toHaveLength(afterMount + 1);
    expect(paramsOf(urls.at(-1)).get("q")).toBe("alpha");
    expect(paramsOf(urls.at(-1)).get("page")).toBe("0");
  });

  it("drops stale responses after a newer search and aborts the previous request", async () => {
    const user = userEvent.setup({ delay: null });
    const pending = [];
    vi.stubGlobal(
      "fetch",
      vi.fn((url, init = {}) => {
        const entry = { url: String(url), signal: init.signal };
        entry.promise = new Promise((resolve, reject) => {
          entry.resolve = resolve;
          entry.reject = reject;
        });
        pending.push(entry);
        return entry.promise;
      }),
    );

    render(<SearchPage />);
    expect(pending).toHaveLength(1);

    await user.type(screen.getByLabelText("Product name"), "a");
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, SEARCH_DEBOUNCE_MS + 40));
    });
    await user.type(screen.getByLabelText("Product name"), "b");
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, SEARCH_DEBOUNCE_MS + 40));
    });

    const queryOf = (entry) => paramsOf(entry.url).get("q");
    const forA = pending.find((entry) => queryOf(entry) === "a");
    const forAb = pending.find((entry) => queryOf(entry) === "ab");
    expect(forA.signal.aborted).toBe(true);
    expect(forAb.signal.aborted).toBe(false);
    expect(screen.getByRole("status")).toHaveTextContent("Loading products...");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();

    await act(async () => {
      forAb.resolve(
        jsonResponse(
          pageResult({
            items: [
              {
                id: "NEW",
                name: "Newest Match",
                category: "TOOLS",
                priceCents: 10000,
              },
            ],
          }),
        ),
      );
    });

    expect(screen.getByText("Newest Match")).toBeInTheDocument();
    expect(screen.queryByText("Loading products...")).not.toBeInTheDocument();

    await act(async () => {
      forA.resolve(
        jsonResponse(
          pageResult({
            items: [
              {
                id: "OLD",
                name: "Stale Match",
                category: "TOOLS",
                priceCents: 9900,
              },
            ],
          }),
        ),
      );
    });

    expect(screen.queryByText("Stale Match")).not.toBeInTheDocument();
    expect(screen.getByText("Newest Match")).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("resets to the first page when the category changes", async () => {
    const user = userEvent.setup();
    const urls = [];
    vi.stubGlobal(
      "fetch",
      vi.fn(async (url) => {
        urls.push(String(url));
        const page = Number(paramsOf(url).get("page"));
        const category = paramsOf(url).get("category") ?? "all";
        return jsonResponse(
          pageResult({
            page,
            total: 40,
            totalPages: 2,
            items: [
              {
                id: `ROW-${category}-${page}`,
                name: `Row ${category} ${page}`,
                category: "TOOLS",
                priceCents: 2000,
              },
            ],
          }),
        );
      }),
    );

    render(<SearchPage />);
    expect(await screen.findByText("Row all 0")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Next" }));
    expect(await screen.findByText("Row all 1")).toBeInTheDocument();
    expect(paramsOf(urls.at(-1)).get("page")).toBe("1");

    await user.selectOptions(screen.getByLabelText("Category"), "TOOLS");
    expect(await screen.findByText("Row TOOLS 0")).toBeInTheDocument();
    expect(paramsOf(urls.at(-1)).get("page")).toBe("0");
    expect(paramsOf(urls.at(-1)).get("category")).toBe("TOOLS");

    await user.selectOptions(screen.getByLabelText("Category"), "All");
    expect(await screen.findByText("Row all 0")).toBeInTheDocument();
    expect(paramsOf(urls.at(-1)).get("page")).toBe("0");
    expect(paramsOf(urls.at(-1)).get("category")).toBeNull();
  });

  it("resets to the first page when the debounced query changes", async () => {
    const user = userEvent.setup({ delay: null });
    const urls = [];
    vi.stubGlobal(
      "fetch",
      vi.fn(async (url) => {
        urls.push(String(url));
        const page = Number(paramsOf(url).get("page"));
        const q = paramsOf(url).get("q") ?? "all";
        return jsonResponse(
          pageResult({
            page,
            total: 40,
            totalPages: 2,
            items: [
              {
                id: `ROW-${q}-${page}`,
                name: `Row ${q} ${page}`,
                category: "TOOLS",
                priceCents: 2500,
              },
            ],
          }),
        );
      }),
    );

    render(<SearchPage />);
    expect(await screen.findByText("Row all 0")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Next" }));
    expect(await screen.findByText("Row all 1")).toBeInTheDocument();

    await user.type(screen.getByLabelText("Product name"), "ab");
    expect(urls.filter((url) => paramsOf(url).get("q") === "ab")).toHaveLength(0);

    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, SEARCH_DEBOUNCE_MS + 40));
    });
    expect(await screen.findByText("Row ab 0")).toBeInTheDocument();
    expect(paramsOf(urls.at(-1)).get("q")).toBe("ab");
    expect(paramsOf(urls.at(-1)).get("page")).toBe("0");
  });

  it("pages through server results", async () => {
    const user = userEvent.setup();
    const urls = [];
    vi.stubGlobal(
      "fetch",
      vi.fn(async (url) => {
        urls.push(String(url));
        const page = Number(paramsOf(url).get("page"));
        return jsonResponse(
          pageResult({
            page,
            total: 40,
            totalPages: 2,
            items: [
              {
                id: `ID-${page}`,
                name: `Page Item ${page}`,
                category: "OFFICE",
                priceCents: 2000,
              },
            ],
          }),
        );
      }),
    );

    render(<SearchPage />);
    expect(await screen.findByText("Page Item 0")).toBeInTheDocument();
    expect(screen.getByText("$20.00")).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent("40 products");
    expect(screen.getByText("Page 1 of 2")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Previous" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Next" })).toBeEnabled();

    await user.click(screen.getByRole("button", { name: "Next" }));
    expect(await screen.findByText("Page Item 1")).toBeInTheDocument();
    expect(paramsOf(urls.at(-1)).get("page")).toBe("1");
    expect(paramsOf(urls.at(-1)).get("size")).toBe("20");
    expect(screen.getByText("Page 2 of 2")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Previous" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Next" })).toBeDisabled();

    await user.click(screen.getByRole("button", { name: "Previous" }));
    expect(await screen.findByText("Page Item 0")).toBeInTheDocument();
    expect(paramsOf(urls.at(-1)).get("page")).toBe("0");
  });

  it("shows an empty state when nothing matches", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () =>
        jsonResponse(
          pageResult({
            items: [],
            total: 0,
            totalPages: 0,
          }),
        ),
      ),
    );

    render(<SearchPage />);
    expect(await screen.findByText("No products match your search.")).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent("0 products");
    expect(screen.getByText("Page 0 of 0")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next" })).toBeDisabled();
  });

  it("shows an error when the search request fails", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () =>
        jsonResponse(
          { message: "category must be one of TOOLS, OFFICE, ELECTRONICS" },
          false,
          400,
        ),
      ),
    );

    render(<SearchPage />);
    expect(await screen.findByRole("alert")).toHaveTextContent(
      "category must be one of TOOLS, OFFICE, ELECTRONICS",
    );
    expect(screen.getByRole("status")).toHaveTextContent("Unable to load products.");
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });
});
