import { expect, test } from "@playwright/test";

const SEARCH_DEBOUNCE_MS = 300;

async function waitForResults(page) {
  await expect(page.getByRole("status")).not.toHaveText("Loading products...");
  await expect(page.getByRole("status")).not.toHaveText("Unable to load products.");
}

async function typePrefix(page, value) {
  const input = page.getByLabel("Product name");
  await input.fill(value);
  await page.waitForTimeout(SEARCH_DEBOUNCE_MS + 80);
}

test.describe("SearchHub browser journeys", () => {
  test("filters by prefix and category, shows USD prices, pages, and resets the page", async ({
    page,
  }) => {
    await page.goto("/");
    await waitForResults(page);

    await expect(page.getByRole("heading", { name: "SearchHub" })).toBeVisible();
    await expect(page.getByText(/^\d+ products$/)).toBeVisible();
    await expect(page.getByText(/\$\d+\.\d{2}/).first()).toBeVisible();
    await expect(page.getByText("Page 1 of")).toBeVisible();
    await expect(page.getByRole("button", { name: "Previous" })).toBeDisabled();
    await expect(page.getByRole("button", { name: "Next" })).toBeEnabled();

    const firstPageName = await page.locator(".product-name").first().textContent();
    await page.getByRole("button", { name: "Next" }).click();
    await waitForResults(page);
    await expect(page.getByText("Page 2 of")).toBeVisible();
    await expect(page.getByRole("button", { name: "Previous" })).toBeEnabled();
    const secondPageName = await page.locator(".product-name").first().textContent();
    expect(secondPageName).not.toEqual(firstPageName);

    await page.getByRole("button", { name: "Previous" }).click();
    await waitForResults(page);
    await expect(page.getByText("Page 1 of")).toBeVisible();
    await expect(page.locator(".product-name").first()).toHaveText(firstPageName ?? "");

    await page.getByRole("button", { name: "Next" }).click();
    await waitForResults(page);
    await expect(page.getByText("Page 2 of")).toBeVisible();

    await typePrefix(page, "alpha");
    await waitForResults(page);
    await expect(page.getByText("Page 1 of")).toBeVisible();
    await expect(page.getByText("Alpha Drill").first()).toBeVisible();
    await expect(page.getByText("$100.00")).toBeVisible();
    await expect(page.getByText("$12.50")).toBeVisible();
    await expect(page.getByText("4 products")).toBeVisible();

    await page.getByLabel("Category").selectOption("TOOLS");
    await waitForResults(page);
    await expect(page.getByText("Page 1 of 1")).toBeVisible();
    await expect(page.getByText("3 products")).toBeVisible();
    await expect(page.getByText("FIX-001")).toBeVisible();
    await expect(page.getByText("FIX-002")).toBeVisible();
    await expect(page.getByText("FIX-003")).toBeVisible();
    await expect(page.getByText("FIX-004")).toHaveCount(0);
    await expect(page.getByText("$100.00")).toBeVisible();
    await expect(page.getByText("$120.00")).toBeVisible();
    await expect(page.getByText("$150.00")).toBeVisible();
    await expect(page.getByRole("button", { name: "Next" })).toBeDisabled();

    await page.getByRole("button", { name: "Next" }).click({ force: true });
    await page.getByLabel("Category").selectOption("OFFICE");
    await waitForResults(page);
    await expect(page.getByText("Page 1 of 1")).toBeVisible();
    await expect(page.getByText("1 product")).toBeVisible();
    await expect(page.getByText("Alpha Notebook")).toBeVisible();
    await expect(page.getByText("FIX-007")).toBeVisible();
    await expect(page.getByText("$12.50")).toBeVisible();
  });

  test("shows the empty state for a literal .* prefix and a visible error state", async ({
    page,
  }) => {
    await page.goto("/");
    await waitForResults(page);

    await typePrefix(page, ".*");
    await waitForResults(page);
    await expect(page.getByText("No products match your search.")).toBeVisible();
    await expect(page.getByText("0 products")).toBeVisible();
    await expect(page.getByText("Page 0 of 0")).toBeVisible();
    await expect(page.getByRole("button", { name: "Next" })).toBeDisabled();
    await expect(page.locator(".product-card")).toHaveCount(0);

    await page.route("**/api/products/search**", async (route) => {
      await route.fulfill({
        status: 500,
        contentType: "application/json",
        body: JSON.stringify({ message: "Search backend unavailable" }),
      });
    });
    await page.getByLabel("Product name").fill("alpha");
    await page.waitForTimeout(SEARCH_DEBOUNCE_MS + 80);
    await expect(page.getByRole("alert")).toHaveText("Search backend unavailable");
    await expect(page.getByRole("status")).toHaveText("Unable to load products.");
    await expect(page.getByText("No products match your search.")).toHaveCount(0);
  });

  test("keeps the newest results when an earlier search response is delayed", async ({
    page,
  }) => {
    await page.route("**/api/products/search**", async (route) => {
      const url = new URL(route.request().url());
      const q = url.searchParams.get("q") ?? "";

      if (q === "a") {
        await new Promise((resolve) => setTimeout(resolve, 1500));
        try {
          await route.fulfill({
            status: 200,
            contentType: "application/json",
            body: JSON.stringify({
              items: [
                {
                  id: "STALE",
                  name: "Stale Match",
                  category: "TOOLS",
                  priceCents: 9900,
                },
              ],
              page: 0,
              size: 20,
              total: 1,
              totalPages: 1,
            }),
          });
        } catch {
          // The browser may abort the delayed request after a newer search starts.
        }
        return;
      }

      if (q === "ab") {
        await route.fulfill({
          status: 200,
          contentType: "application/json",
          body: JSON.stringify({
            items: [
              {
                id: "NEW",
                name: "Newest Match",
                category: "TOOLS",
                priceCents: 10000,
              },
            ],
            page: 0,
            size: 20,
            total: 1,
            totalPages: 1,
          }),
        });
        return;
      }

      await route.continue();
    });

    await page.goto("/");
    await waitForResults(page);

    await page.getByLabel("Product name").fill("a");
    await page.waitForTimeout(SEARCH_DEBOUNCE_MS + 80);
    await page.getByLabel("Product name").fill("ab");
    await page.waitForTimeout(SEARCH_DEBOUNCE_MS + 80);

    await expect(page.getByText("Newest Match")).toBeVisible();
    await expect(page.getByText("$100.00")).toBeVisible();
    await page.waitForTimeout(1700);
    await expect(page.getByText("Stale Match")).toHaveCount(0);
    await expect(page.getByText("Newest Match")).toBeVisible();
    await expect(page.getByRole("alert")).toHaveCount(0);
  });
});
