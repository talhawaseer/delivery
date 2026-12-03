import { describe, expect, it } from "vitest";

import { nextOrderStatuses } from "./adminOrderLogic";

describe("admin order status actions", () => {
  it("exposes only documented next statuses", () => {
    expect(nextOrderStatuses("placed")).toEqual(["confirmed", "rejected"]);
    expect(nextOrderStatuses("out_for_delivery")).toEqual(["delivered", "delivery_failed"]);
  });

  it("does not invent transitions for terminal or blocked statuses", () => {
    expect(nextOrderStatuses("delivered")).toEqual([]);
    expect(nextOrderStatuses("cancelled")).toEqual([]);
  });
});
