import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { CartProvider, useCart } from "./CartProvider";
import CartPanel from "./CartPanel";

const product = { id: 1, name: "Rice", description: "", price: "500.00", image_url: "", category_name: "Groceries" };

function CartHarness() {
  const { addProduct } = useCart();
  return <button onClick={() => void addProduct(product)}>Add rice</button>;
}

describe("mounted customer cart interactions", () => {
  it("adds an item through backend validation and removes it", async () => {
    localStorage.clear();
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => ({ valid: true, product_id: 1, price: "500.00" }) }));
    render(<CartProvider products={[product]}><CartHarness /><CartPanel /></CartProvider>);
    fireEvent.click(screen.getByRole("button", { name: "Add rice" }));
    expect(await screen.findByText("Rice")).toBeInTheDocument();
    expect(screen.getByText(/Informational subtotal/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Remove" }));
    expect(await screen.findByText("Your cart is empty. Add something from the catalogue.")).toBeInTheDocument();
  });

  it("shows backend validation errors without changing the cart", async () => {
    localStorage.clear();
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({ ok: false, status: 400, json: async () => ({ error: { detail: "Only 0 units are currently available." } }) }));
    render(<CartProvider products={[product]}><CartHarness /><CartPanel /></CartProvider>);
    fireEvent.click(screen.getByRole("button", { name: "Add rice" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Only 0 units are currently available.");
    await waitFor(() => expect(screen.getByText("Your cart is empty. Add something from the catalogue.")).toBeInTheDocument());
  });
});
