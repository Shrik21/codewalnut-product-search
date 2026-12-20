import { act, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import App from "../App";
import SearchPage, { SEARCH_DEBOUNCE_MS } from "../SearchPage";

const ITEMS = [
  { id: "FIX-001", name: "Alpha Drill", category: "TOOLS", priceCents: 10000 },
  { id: "FIX-007", name: "Alpha Notebook", category: "OFFICE", priceCents: 1250 },
  { id: "FIX-005", name: "A+B Adapter", category: "ELECTRONICS", priceCents: 2500 },
];

function result(overrides = {}) {
  return { items: ITEMS, page: 0, size: 20, total: 3, totalPages: 1, ...overrides };
}

function stubFetch(factory = () => result()) {
  const urls = [];
  vi.stubGlobal(
    "fetch",
    vi.fn((url) => {
      urls.push(String(url));
      return Promise.resolve({ ok: true, status: 200, json: async () => factory(String(url)) });
    }),
  );
  return urls;
}

function paramsOf(url) {
  return new URL(url, "http://localhost").searchParams;
}

async function pastDebounce() {
  await act(async () => {
    await new Promise((resolve) => setTimeout(resolve, SEARCH_DEBOUNCE_MS + 60));
  });
}

describe("SearchPage features", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    window.localStorage.clear();
    document.documentElement.removeAttribute("data-bs-theme");
  });

  it("renders through App with an accessible search form", async () => {
    stubFetch();
    render(<App />);

    expect(screen.getByRole("search")).toBeInTheDocument();
    expect(screen.getByLabelText("Product name")).toBeInTheDocument();
    expect(screen.getByLabelText("Category")).toBeInTheDocument();
    expect(await screen.findByText("Alpha Drill")).toBeInTheDocument();
  });

  it("offers every category plus All in the selector", async () => {
    stubFetch();
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");

    const options = within(screen.getByLabelText("Category"))
      .getAllByRole("option")
      .map((option) => option.textContent);
    expect(options).toEqual(["All", "TOOLS", "OFFICE", "ELECTRONICS"]);
  });

  it("shows cards by default with a category badge and USD price per product", async () => {
    stubFetch();
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");

    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    const cards = screen.getAllByRole("listitem");
    expect(cards).toHaveLength(3);
    expect(within(cards[0]).getByText("TOOLS")).toBeInTheDocument();
    expect(within(cards[0]).getByText("$100.00")).toBeInTheDocument();
    expect(within(cards[0]).getByText("FIX-001")).toBeInTheDocument();
    expect(within(cards[1]).getByText("OFFICE")).toBeInTheDocument();
    expect(within(cards[1]).getByText("$12.50")).toBeInTheDocument();
  });

  it("switches between the card and table layouts without refetching", async () => {
    const user = userEvent.setup({ delay: null });
    const urls = stubFetch();
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");

    expect(screen.getByRole("button", { name: "Cards" })).toHaveAttribute("aria-pressed", "true");
    await user.click(screen.getByRole("button", { name: "Table" }));

    const table = screen.getByRole("table");
    expect(screen.getByRole("button", { name: "Table" })).toHaveAttribute("aria-pressed", "true");
    expect(within(table).getAllByRole("columnheader").map((h) => h.textContent)).toEqual([
      "Name",
      "Category",
      "Price",
      "Id",
    ]);
    expect(within(table).getAllByRole("row")).toHaveLength(4);
    expect(within(table).getByText("$25.00")).toBeInTheDocument();
    expect(screen.queryByRole("listitem")).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Cards" }));
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(screen.getAllByRole("listitem")).toHaveLength(3);
    expect(urls).toHaveLength(1);
  });

  it("shows the visible range and total for the current page", async () => {
    stubFetch(() => result({ page: 1, size: 20, total: 45, totalPages: 3 }));
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");

    expect(screen.getByText(/Showing 21–40 of 45/)).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent("45 products");
  });

  it("caps the range on the last partial page and uses the singular for one product", async () => {
    stubFetch(() => result({ items: [ITEMS[0]], total: 1, totalPages: 1 }));
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");

    expect(screen.getByText(/Showing 1–1 of 1/)).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent("1 product");
    expect(screen.getByRole("status")).not.toHaveTextContent("1 products");
  });

  it("does not show a range or reset link when there are no results", async () => {
    stubFetch(() => result({ items: [], total: 0, totalPages: 0 }));
    render(<SearchPage />);
    await screen.findByText("No products match your search.");

    expect(screen.queryByText(/Showing/)).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Reset filters" })).not.toBeInTheDocument();
  });

  it("clears the search box with the clear button and searches again", async () => {
    const user = userEvent.setup({ delay: null });
    const urls = stubFetch();
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");
    expect(screen.queryByRole("button", { name: "Clear search" })).not.toBeInTheDocument();

    await user.type(screen.getByLabelText("Product name"), "alpha");
    await pastDebounce();
    expect(paramsOf(urls.at(-1)).get("q")).toBe("alpha");

    await user.click(screen.getByRole("button", { name: "Clear search" }));
    expect(screen.getByLabelText("Product name")).toHaveValue("");
    expect(screen.queryByRole("button", { name: "Clear search" })).not.toBeInTheDocument();

    await pastDebounce();
    expect(paramsOf(urls.at(-1)).has("q")).toBe(false);
  });

  it("runs a search when a suggestion chip is clicked", async () => {
    const user = userEvent.setup({ delay: null });
    const urls = stubFetch();
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");

    await user.click(screen.getByRole("button", { name: "A+B" }));
    expect(screen.getByLabelText("Product name")).toHaveValue("A+B");

    await pastDebounce();
    expect(paramsOf(urls.at(-1)).get("q")).toBe("A+B");
    expect(paramsOf(urls.at(-1)).get("page")).toBe("0");
  });

  it("resets query, category and page with Reset filters", async () => {
    const user = userEvent.setup({ delay: null });
    const urls = stubFetch();
    render(<SearchPage />);
    await screen.findByText("Alpha Drill");
    expect(screen.queryByRole("button", { name: "Reset filters" })).not.toBeInTheDocument();

    await user.type(screen.getByLabelText("Product name"), "alpha");
    await user.selectOptions(screen.getByLabelText("Category"), "TOOLS");
    await pastDebounce();
    await screen.findByText("Alpha Drill");
    expect(paramsOf(urls.at(-1)).get("category")).toBe("TOOLS");

    await user.click(await screen.findByRole("button", { name: "Reset filters" }));

    expect(screen.getByLabelText("Product name")).toHaveValue("");
    expect(screen.getByLabelText("Category")).toHaveValue("");
    await waitFor(() => {
      const params = paramsOf(urls.at(-1));
      expect(params.has("q")).toBe(false);
      expect(params.has("category")).toBe(false);
      expect(params.get("page")).toBe("0");
    });
    await waitFor(() =>
      expect(screen.queryByRole("button", { name: "Reset filters" })).not.toBeInTheDocument(),
    );
  });

  it("disables paging while loading and when the only page is shown", async () => {
    stubFetch();
    render(<SearchPage />);

    expect(screen.getByRole("button", { name: /Previous/ })).toBeDisabled();
    expect(screen.getByRole("button", { name: /Next/ })).toBeDisabled();

    await screen.findByText("Alpha Drill");
    expect(screen.getByRole("button", { name: /Previous/ })).toBeDisabled();
    expect(screen.getByRole("button", { name: /Next/ })).toBeDisabled();
  });

  it("hides the results and shows the API message when a search fails", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() =>
        Promise.resolve({
          ok: false,
          status: 400,
          json: async () => ({ message: "category must be one of TOOLS, OFFICE, ELECTRONICS" }),
        }),
      ),
    );
    render(<SearchPage />);

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "category must be one of TOOLS, OFFICE, ELECTRONICS",
    );
    expect(screen.queryByRole("listitem")).not.toBeInTheDocument();
    expect(screen.queryByText(/Showing/)).not.toBeInTheDocument();
  });

  describe("theme", () => {
    it("starts light, toggles to dark and remembers the choice", async () => {
      const user = userEvent.setup({ delay: null });
      stubFetch();
      render(<SearchPage />);
      await screen.findByText("Alpha Drill");

      expect(document.documentElement).toHaveAttribute("data-bs-theme", "light");
      await user.click(screen.getByRole("button", { name: "Switch to dark theme" }));

      expect(document.documentElement).toHaveAttribute("data-bs-theme", "dark");
      expect(window.localStorage.getItem("searchhub-theme")).toBe("dark");
      expect(screen.getByRole("button", { name: "Switch to light theme" })).toBeInTheDocument();

      await user.click(screen.getByRole("button", { name: "Switch to light theme" }));
      expect(document.documentElement).toHaveAttribute("data-bs-theme", "light");
      expect(window.localStorage.getItem("searchhub-theme")).toBe("light");
    });

    it("restores a saved dark theme on load", async () => {
      window.localStorage.setItem("searchhub-theme", "dark");
      stubFetch();
      render(<SearchPage />);
      await screen.findByText("Alpha Drill");

      expect(document.documentElement).toHaveAttribute("data-bs-theme", "dark");
      expect(screen.getByRole("button", { name: "Switch to light theme" })).toBeInTheDocument();
    });

    it("follows the system preference when nothing is saved", async () => {
      vi.stubGlobal(
        "matchMedia",
        vi.fn(() => ({ matches: true, addEventListener() {}, removeEventListener() {} })),
      );
      stubFetch();
      render(<SearchPage />);
      await screen.findByText("Alpha Drill");

      expect(document.documentElement).toHaveAttribute("data-bs-theme", "dark");
      vi.unstubAllGlobals();
    });
  });
});
