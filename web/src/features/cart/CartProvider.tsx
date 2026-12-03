import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";

import { clearCart as clearServerCart, fetchCart, mergeGuestCart, removeCartItem, setCartItem, updateCartItem, validateCartItem, type ApiError, type CatalogProduct, type ServerCart } from "../../lib/api";
import { addGuestItem, clearGuestCart, loadGuestCart, removeGuestItem, saveGuestCart, setGuestItemQuantity, type GuestCartItem } from "./guestCart";

export type CartDisplayItem = { id?: number; productId: number; name: string; imageUrl: string; quantity: number; unitPrice: string; lineSubtotal: string; priceChanged: boolean; unavailable: boolean };
type CartContextValue = {
  items: CartDisplayItem[];
  subtotal: string;
  loading: boolean;
  error: string | null;
  addProduct: (product: CatalogProduct, quantity?: number) => Promise<void>;
  updateQuantity: (item: CartDisplayItem, quantity: number) => Promise<void>;
  removeProduct: (item: CartDisplayItem) => Promise<void>;
  clear: () => Promise<void>;
  mergeAfterAuthentication: () => Promise<void>;
};

const CartContext = createContext<CartContextValue | null>(null);
const addDecimal = (left: string, right: string) => (Number(left) + Number(right)).toFixed(2);
const cartErrorMessage = (cause: unknown) => {
  const apiError = cause as ApiError;
  return apiError.payload?.error?.detail ? String(apiError.payload.error.detail) : "Cart update failed. Please try again.";
};

export function CartProvider({ children, products, authenticated = false }: { children: ReactNode; products: CatalogProduct[]; authenticated?: boolean }) {
  const [guestCart, setGuestCart] = useState(loadGuestCart);
  const [serverCart, setServerCart] = useState<ServerCart | null>(null);
  const [loading, setLoading] = useState(authenticated);
  const [error, setError] = useState<string | null>(null);
  const productMap = useMemo(() => new Map(products.map((product) => [product.id, product])), [products]);

  useEffect(() => {
    if (!authenticated) { setServerCart(null); setLoading(false); return; }
    setLoading(true);
    fetchCart().then(async (cart) => {
      setServerCart(cart);
      const localCart = loadGuestCart();
      if (localCart.items.length === 0) return;
      try {
        const merged = await mergeGuestCart(localCart.items.map((item) => ({ product_id: item.productId, quantity: item.quantity })));
        setServerCart(merged);
        clearGuestCart();
        setGuestCart(loadGuestCart());
      } catch (cause) {
        const apiError = cause as ApiError;
        setError(apiError.status === 409 ? "Some guest cart items need your review before merging." : "We could not merge your guest cart.");
      }
    }).catch(() => setError("We could not load your saved cart.")).finally(() => setLoading(false));
  }, [authenticated]);

  const runServerMutation = useCallback(async (request: Promise<ServerCart>) => {
    setError(null);
    try { setServerCart(await request); }
    catch (cause) {
      const apiError = cause as ApiError;
      setError(apiError.payload?.error?.detail ? String(apiError.payload.error.detail) : "Cart update failed. Please try again.");
      throw cause;
    }
  }, []);

  const items = useMemo<CartDisplayItem[]>(() => {
    if (authenticated) return (serverCart?.items ?? []).map((item) => ({ id: item.id, productId: item.product_id, name: item.product_name, imageUrl: item.image_url, quantity: item.quantity, unitPrice: item.unit_price, lineSubtotal: item.line_subtotal, priceChanged: item.price_changed, unavailable: false }));
    return guestCart.items.map((item: GuestCartItem) => {
      const product = productMap.get(item.productId);
      const unitPrice = product?.price ?? item.priceAtAddition;
      return { productId: item.productId, name: product?.name ?? "Product no longer available", imageUrl: product?.image_url ?? "", quantity: item.quantity, unitPrice, lineSubtotal: (Number(unitPrice) * item.quantity).toFixed(2), priceChanged: Boolean(product && product.price !== item.priceAtAddition), unavailable: !product };
    });
  }, [authenticated, guestCart.items, productMap, serverCart]);

  const subtotal = authenticated ? serverCart?.subtotal ?? "0.00" : items.reduce((sum, item) => addDecimal(sum, item.lineSubtotal), "0.00");

  const addProduct = useCallback(async (product: CatalogProduct, quantity = 1) => {
    const existing = items.find((item) => item.productId === product.id);
    const nextQuantity = (existing?.quantity ?? 0) + quantity;
    if (authenticated) { await runServerMutation(setCartItem(product.id, nextQuantity)); return; }
    try {
      await validateCartItem(product.id, nextQuantity);
      const next = addGuestItem(guestCart, product.id, quantity, product.price);
      setGuestCart(next); saveGuestCart(next);
    } catch (cause) {
      setError(cartErrorMessage(cause));
    }
  }, [authenticated, guestCart, items, runServerMutation]);

  const updateQuantity = useCallback(async (item: CartDisplayItem, quantity: number) => {
    if (quantity < 1) return;
    if (authenticated && item.id) { await runServerMutation(updateCartItem(item.id, quantity)); return; }
    try {
      await validateCartItem(item.productId, quantity);
      const next = setGuestItemQuantity(guestCart, item.productId, quantity);
      setGuestCart(next); saveGuestCart(next);
    } catch (cause) {
      setError(cartErrorMessage(cause));
    }
  }, [authenticated, guestCart, runServerMutation]);

  const removeProduct = useCallback(async (item: CartDisplayItem) => {
    if (authenticated && item.id) {
      setError(null);
      await removeCartItem(item.id).then(fetchCart).then(setServerCart).catch(() => setError("We could not remove that item."));
      return;
    }
    const next = removeGuestItem(guestCart, item.productId);
    setGuestCart(next); saveGuestCart(next);
  }, [authenticated, guestCart]);

  const clear = useCallback(async () => {
    if (authenticated) { setError(null); await clearServerCart().then(fetchCart).then(setServerCart).catch(() => setError("We could not clear your cart.")); return; }
    clearGuestCart(); setGuestCart(loadGuestCart());
  }, [authenticated]);

  const mergeAfterAuthentication = useCallback(async () => {
    if (!authenticated || guestCart.items.length === 0) return;
    setError(null);
    try {
      const merged = await mergeGuestCart(guestCart.items.map((item) => ({ product_id: item.productId, quantity: item.quantity })));
      setServerCart(merged); clearGuestCart(); setGuestCart(loadGuestCart());
    } catch (cause) {
      const apiError = cause as ApiError;
      setError(apiError.status === 409 ? "Some guest cart items need your review before merging." : "We could not merge your guest cart.");
      throw cause;
    }
  }, [authenticated, guestCart.items]);

  return <CartContext.Provider value={{ items, subtotal, loading, error, addProduct, updateQuantity, removeProduct, clear, mergeAfterAuthentication }}>{children}</CartContext.Provider>;
}

export function useCart(): CartContextValue {
  const value = useContext(CartContext);
  if (!value) throw new Error("useCart must be used inside CartProvider");
  return value;
}
