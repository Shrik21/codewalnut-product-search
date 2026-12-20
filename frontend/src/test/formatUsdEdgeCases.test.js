import { describe, expect, it } from "vitest";
import { formatUsd } from "../format";

describe("formatUsd edge cases", () => {
  it("pads single-digit cents", () => {
    expect(formatUsd(5)).toBe("$0.05");
    expect(formatUsd(105)).toBe("$1.05");
  });

  it("adds thousands separators", () => {
    expect(formatUsd(123456789)).toBe("$1,234,567.89");
  });

  it("formats negative amounts with a leading minus", () => {
    expect(formatUsd(-1250)).toBe("-$12.50");
  });

  it("accepts numeric strings", () => {
    expect(formatUsd("2500")).toBe("$25.00");
  });
});
