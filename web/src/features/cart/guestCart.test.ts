import { beforeEach, describe, expect, it } from "vitest";

import { addGuestItem, clearGuestCart, GUEST_CART_MAX_AGE_MS, loadGuestCart, removeGuestItem, saveGuestCart, setGuestItemQuantity } from "./guestCart";

function memoryStorage() {
  const values = new Map<string, string>();
  return {
    getItem: (key: string) => values.get(key) ?? null,
    setItem: (key: string, value: string) => values.set(key, value),
    removeItem: (key: string) => values.delete(key),
  };
}

describe("guest cart persistence", () => {
  beforeEach(() => {
    Object.defineProperty(globalThis, "window", { value: { localStorage: memoryStorage() }, configurable: true });
  });

  it("supports add, quantity update and removal", () => {
    const initial = loadGuestCart(1000);
    const added = addGuestItem(initial, 4, 2, "100.00");
    saveGuestCart(added);
    const updated = setGuestItemQuantity(loadGuestCart(1000), 4, 3);
    saveGuestCart(updated);

    expect(loadGuestCart(1000).items[0].quantity).toBe(3);
    expect(removeGuestItem(updated, 4).items).toEqual([]);
  });

  it("expires the cart after 30 days and clears local storage", () => {
    const created = { createdAt: 1000, items: [] };
    saveGuestCart(addGuestItem(created, 4, 1, "100.00"));

    const expired = loadGuestCart(1000 + GUEST_CART_MAX_AGE_MS);

    expect(expired.items).toEqual([]);
    expect(loadGuestCart(1000 + GUEST_CART_MAX_AGE_MS).items).toEqual([]);
    clearGuestCart();
  });
});
