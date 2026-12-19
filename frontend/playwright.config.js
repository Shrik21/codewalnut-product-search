import { defineConfig, devices } from "@playwright/test";

const frontendUrl = process.env.PLAYWRIGHT_BASE_URL ?? "http://127.0.0.1:5173";

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  retries: 0,
  workers: 1,
  reporter: "list",
  timeout: 30_000,
  use: {
    baseURL: frontendUrl,
    trace: "on-first-retry",
  },
  projects: [
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
  webServer: [
    {
      command:
        "CATALOG_GENERATED_COUNT=${CATALOG_GENERATED_COUNT:-200} ./mvnw -q spring-boot:run",
      cwd: "../backend",
      url: "http://127.0.0.1:8080/api/products/search",
      reuseExistingServer: true,
      timeout: 180_000,
    },
    {
      command: "npm run dev -- --host 127.0.0.1 --port 5173",
      url: frontendUrl,
      reuseExistingServer: true,
      timeout: 60_000,
    },
  ],
});
