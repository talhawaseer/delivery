export const GUEST_CART_STORAGE_KEY = "home-delivery.guest-cart.v1";
export const GUEST_CART_MAX_AGE_MS = 30 * 24 * 60 * 60 * 1000;

export type GuestCartItem = { productId: number; quantity: number; priceAtAddition: string };
export type StoredGuestCart = { createdAt: number; items: GuestCartItem[] };

const emptyCart = (): StoredGuestCart => ({ createdAt: Date.now(), items: [] });
const validItem = (item: unknown): item is GuestCartItem => {
  if (!item || typeof item !== "object") return false;
  const value = item as Partial<GuestCartItem>;
  return Number.isInteger(value.productId) && Number.isInteger(value.quantity) && typeof value.quantity === "number" && value.quantity > 0 && typeof value.priceAtAddition === "string";
};

export function loadGuestCart(now = Date.now()): StoredGuestCart {
  if (typeof window === "undefined") return emptyCart();
  try {
    const raw = window.localStorage.getItem(GUEST_CART_STORAGE_KEY);
    if (!raw) return emptyCart();
    const parsed = JSON.parse(raw) as Partial<StoredGuestCart>;
    if (!Number.isFinite(parsed.createdAt) || now - Number(parsed.createdAt) >= GUEST_CART_MAX_AGE_MS) {
      clearGuestCart();
      return emptyCart();
    }
    return { createdAt: Number(parsed.createdAt), items: Array.isArray(parsed.items) ? parsed.items.filter(validItem) : [] };
  } catch {
    clearGuestCart();
    return emptyCart();
  }
}

export function saveGuestCart(cart: StoredGuestCart) {
  if (typeof window !== "undefined") window.localStorage.setItem(GUEST_CART_STORAGE_KEY, JSON.stringify(cart));
}
export function clearGuestCart() {
  if (typeof window !== "undefined") window.localStorage.removeItem(GUEST_CART_STORAGE_KEY);
}
export function addGuestItem(cart: StoredGuestCart, productId: number, quantity: number, price: string): StoredGuestCart {
  const existing = cart.items.some((item) => item.productId === productId);
  return existing
    ? { ...cart, items: cart.items.map((item) => item.productId === productId ? { ...item, quantity: item.quantity + quantity } : item) }
    : { ...cart, items: [...cart.items, { productId, quantity, priceAtAddition: price }] };
}
export function setGuestItemQuantity(cart: StoredGuestCart, productId: number, quantity: number): StoredGuestCart {
  return { ...cart, items: cart.items.map((item) => item.productId === productId ? { ...item, quantity } : item) };
}
export function removeGuestItem(cart: StoredGuestCart, productId: number): StoredGuestCart {
  return { ...cart, items: cart.items.filter((item) => item.productId !== productId) };
}
