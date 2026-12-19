import { describe, expect, it } from "vitest";
import { formatUsd } from "../format";

describe("formatUsd", () => {
  it("formats integer cents as USD", () => {
    expect(formatUsd(10000)).toBe("$100.00");
    expect(formatUsd(12000)).toBe("$120.00");
    expect(formatUsd(1250)).toBe("$12.50");
    expect(formatUsd(2000)).toBe("$20.00");
    expect(formatUsd(99)).toBe("$0.99");
    expect(formatUsd(0)).toBe("$0.00");
    expect(formatUsd(1_000_000)).toBe("$10,000.00");
  });
});
