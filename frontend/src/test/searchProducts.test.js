import { afterEach, describe, expect, it, vi } from "vitest";
import { searchProducts } from "../api/searchProducts";

function mockFetch(response) {
  const fn = vi.fn(() => Promise.resolve(response));
  vi.stubGlobal("fetch", fn);
  return fn;
}

function ok(body) {
  return { ok: true, status: 200, json: async () => body };
}

function failure(status, jsonImpl) {
  return { ok: false, status, json: jsonImpl };
}

function paramsOf(fn) {
  return new URL(String(fn.mock.calls[0][0]), "http://localhost").searchParams;
}

describe("searchProducts", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("calls the relative search endpoint with page and size only by default", async () => {
    const fetchMock = mockFetch(ok({ items: [] }));

    await searchProducts({ q: "", category: "", page: 0, size: 20 });

    const url = String(fetchMock.mock.calls[0][0]);
    expect(url.startsWith("/api/products/search?")).toBe(true);
    const params = paramsOf(fetchMock);
    expect(params.get("page")).toBe("0");
    expect(params.get("size")).toBe("20");
    expect(params.has("q")).toBe(false);
    expect(params.has("category")).toBe(false);
  });

  it("includes q and category when provided", async () => {
    const fetchMock = mockFetch(ok({ items: [] }));

    await searchProducts({ q: "alpha", category: "TOOLS", page: 2, size: 50 });

    const params = paramsOf(fetchMock);
    expect(params.get("q")).toBe("alpha");
    expect(params.get("category")).toBe("TOOLS");
    expect(params.get("page")).toBe("2");
    expect(params.get("size")).toBe("50");
  });

  it("url-encodes regex characters so they reach the API literally", async () => {
    const fetchMock = mockFetch(ok({ items: [] }));

    await searchProducts({ q: "A+B .*", page: 0, size: 20 });

    expect(String(fetchMock.mock.calls[0][0])).toContain("q=A%2BB+.*");
    expect(paramsOf(fetchMock).get("q")).toBe("A+B .*");
  });

  it("passes the abort signal and asks for JSON", async () => {
    const fetchMock = mockFetch(ok({ items: [] }));
    const controller = new AbortController();

    await searchProducts({ page: 0, size: 20, signal: controller.signal });

    const options = fetchMock.mock.calls[0][1];
    expect(options.signal).toBe(controller.signal);
    expect(options.headers.Accept).toBe("application/json");
  });

  it("resolves with the parsed response body", async () => {
    const body = { items: [{ id: "FIX-001" }], page: 0, size: 20, total: 1, totalPages: 1 };
    mockFetch(ok(body));

    await expect(searchProducts({ page: 0, size: 20 })).resolves.toEqual(body);
  });

  it("throws the API error message for a 400 response", async () => {
    mockFetch(failure(400, async () => ({ message: "size must be an integer between 1 and 100" })));

    await expect(searchProducts({ page: 0, size: 0 })).rejects.toThrow(
      "size must be an integer between 1 and 100",
    );
  });

  it("falls back to the status when the error body has no message", async () => {
    mockFetch(failure(500, async () => ({ message: "   " })));

    await expect(searchProducts({ page: 0, size: 20 })).rejects.toThrow("Search failed (500)");
  });

  it("falls back to the status when the error body is not JSON", async () => {
    mockFetch(
      failure(502, async () => {
        throw new SyntaxError("Unexpected token <");
      }),
    );

    await expect(searchProducts({ page: 0, size: 20 })).rejects.toThrow("Search failed (502)");
  });

  it("propagates network failures", async () => {
    vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("Failed to fetch"))));

    await expect(searchProducts({ page: 0, size: 20 })).rejects.toThrow("Failed to fetch");
  });
});
