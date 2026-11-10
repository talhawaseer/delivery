import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import OrdersPage from "./OrdersPage";

const orderSummary = {
  public_reference: "HD-TEST0000000001",
  customer_name: "Aamir Customer",
  created_at: "2026-11-10T10:00:00Z",
  grand_total: "500.00",
  currency: "PKR",
  payment_method: "cod",
  payment_state: "pending",
  status: "placed",
  rider_assigned: false,
};

const orderDetail = {
  ...orderSummary,
  customer_contact_snapshot: { name: "Aamir Customer", phone: "03000000000" },
  delivery_address_snapshot: { line_1: "Synthetic address", city: "Test City" },
  subtotal: "500.00",
  discount_amount: "0.00",
  delivery_fee: "0.00",
  updated_at: "2026-11-10T10:00:00Z",
  items: [{ product_name_snapshot: "Rice", sku_snapshot: "RICE-001", category_snapshot: "Groceries", unit_price: "500.00", quantity: 1, line_total: "500.00" }],
  status_history: [{ previous_status: null, new_status: "placed", actor_username: null, reason: "", created_at: "2026-11-10T10:00:00Z" }],
  rider_assignment: null,
  rider_assignment_history: [],
};

function response(payload: unknown, ok = true, status = 200) {
  return { ok, status, json: async () => payload } as Response;
}

describe("mounted admin order interactions", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(response({ count: 1, next: null, previous: null, results: [orderSummary] })));
  });

  it("renders loading and then the order list, and submits search filters", async () => {
    render(<OrdersPage />);
    expect(screen.getByText("Loading orders…")).toBeInTheDocument();
    expect(await screen.findByText("HD-TEST0000000001")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Search reference"), { target: { value: "HD-TEST" } });
    fireEvent.submit(screen.getByRole("button", { name: "Search" }).closest("form")!);
    await waitFor(() => expect(fetch).toHaveBeenLastCalledWith(expect.stringContaining("search=HD-TEST"), expect.anything()));
  });

  it("shows empty and permission error states", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(response({ count: 0, next: null, previous: null, results: [] })));
    render(<OrdersPage />);
    expect(await screen.findByText("No orders match the selected filters.")).toBeInTheDocument();

    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(response({ error: { code: "permission_denied" } }, false, 403)));
    fireEvent.change(screen.getByLabelText("Status"), { target: { value: "confirmed" } });
    expect(await screen.findByRole("alert")).toHaveTextContent("server rejected this request");
  });

  it("opens details, performs a status action and submits rider assignment", async () => {
    const refreshed = { ...orderDetail, status: "confirmed", rider_assignment: { rider_name: "Ali Rider", rider_phone: "03001234567", assigned_at: "2026-11-10T11:00:00Z", assigned_by_username: "operator" }, rider_assignment_history: [] };
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(response({ count: 1, next: null, previous: null, results: [orderSummary] }))
      .mockResolvedValueOnce(response(orderDetail))
      .mockResolvedValueOnce(response(refreshed))
      .mockResolvedValueOnce(response({ rider_name: "Ali Rider", rider_phone: "03001234567", assigned_at: "2026-11-10T11:00:00Z", assigned_by_username: "operator" }))
      .mockResolvedValueOnce(response(refreshed));
    vi.stubGlobal("fetch", fetchMock);
    render(<OrdersPage />);
    fireEvent.click(await screen.findByRole("button", { name: "HD-TEST0000000001" }));
    expect(await screen.findByText("Customer and delivery")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Confirmed" }));
    expect(await screen.findByText("Confirmed")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Rider name"), { target: { value: "Ali Rider" } });
    fireEvent.change(screen.getByLabelText("Contact number"), { target: { value: "03001234567" } });
    fireEvent.click(screen.getByRole("button", { name: "Save assignment" }));
    await waitFor(() => expect(fetchMock).toHaveBeenCalledWith(expect.stringContaining("assign-rider"), expect.objectContaining({ method: "POST" })));
    await waitFor(() => expect(screen.getByLabelText("Rider name")).toHaveValue("Ali Rider"));
    fireEvent.click(screen.getByRole("button", { name: "← Back to orders" }));
    expect(await screen.findByRole("heading", { name: "Orders" })).toBeInTheDocument();
  });
});
