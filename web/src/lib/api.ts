export type CatalogProduct = {
  id: number;
  name: string;
  description: string;
  price: string;
  image_url: string;
  category_name: string;
};

export type ServerCartItem = {
  id: number;
  product_id: number;
  product_name: string;
  image_url: string;
  quantity: number;
  unit_price: string;
  line_subtotal: string;
  price_changed: boolean;
};

export type ServerCart = {
  id: number;
  items: ServerCartItem[];
  subtotal: string;
  updated_at: string;
};

export type ApiErrorPayload = {
  error?: { code?: string; detail?: unknown; conflicts?: Array<Record<string, unknown>> };
};

export class ApiError extends Error {
  status: number;
  payload: ApiErrorPayload;
  constructor(status: number, payload: ApiErrorPayload) {
    super("The request could not be completed.");
    this.status = status;
    this.payload = payload;
  }
}

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "/api/v1";

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...init,
    credentials: "include",
    headers: { ...(init.body ? { "Content-Type": "application/json" } : {}), ...init.headers },
  });
  const payload = (await response.json().catch(() => ({}))) as T & ApiErrorPayload;
  if (!response.ok) throw new ApiError(response.status, payload);
  return payload as T;
}

export const fetchProducts = () => request<{ results: CatalogProduct[] }>("/products/");
export const fetchCart = () => request<ServerCart>("/cart/");
export const setCartItem = (productId: number, quantity: number) => request<ServerCart>("/cart/items/", { method: "POST", body: JSON.stringify({ product_id: productId, quantity }) });
export const validateCartItem = (productId: number, quantity: number) => request<{ valid: true; product_id: number; price: string }>("/cart/validate-item/", { method: "POST", body: JSON.stringify({ product_id: productId, quantity }) });
export const updateCartItem = (itemId: number, quantity: number) => request<ServerCart>(`/cart/items/${itemId}/`, { method: "PATCH", body: JSON.stringify({ quantity }) });
export const removeCartItem = (itemId: number) => request<void>(`/cart/items/${itemId}/`, { method: "DELETE" });
export const clearCart = () => request<void>("/cart/", { method: "DELETE" });
export const mergeGuestCart = (items: Array<{ product_id: number; quantity: number }>) => request<ServerCart>("/cart/merge/", { method: "POST", body: JSON.stringify({ items }) });
