export async function searchProducts({ q, category, page, size, signal }) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (q != null && q !== "") {
    params.set("q", q);
  }
  if (category) {
    params.set("category", category);
  }

  const response = await fetch(`/api/products/search?${params.toString()}`, {
    signal,
    headers: { Accept: "application/json" },
  });

  if (!response.ok) {
    let message = `Search failed (${response.status})`;
    try {
      const body = await response.json();
      if (body && typeof body.message === "string" && body.message.trim()) {
        message = body.message;
      }
    } catch {
      // The status line is enough when the body is not JSON.
    }
    throw new Error(message);
  }

  return response.json();
}
