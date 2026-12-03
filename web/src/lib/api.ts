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

export type AdminOrderListItem = {
  public_reference: string;
  customer_name: string;
  created_at: string;
  grand_total: string;
  currency: string;
  payment_method: string;
  payment_state: string;
  status: string;
  rider_assigned: boolean;
};

export type AdminOrder = AdminOrderListItem & {
  payment_receipt_id: number | null;
  payment_receipt_state: string | null;
  tax_amount: string;
  customer_contact_snapshot: Record<string, string>;
  delivery_address_snapshot: Record<string, string>;
  subtotal: string;
  discount_amount: string;
  delivery_fee: string;
  updated_at: string;
  items: Array<{
    product_name_snapshot: string;
    sku_snapshot: string;
    category_snapshot: string;
    unit_price: string;
    quantity: number;
    line_total: string;
  }>;
  status_history: Array<{
    previous_status: string | null;
    new_status: string;
    actor_username: string | null;
    reason: string;
    created_at: string;
  }>;
  rider_assignment: {
    rider_name: string;
    rider_phone: string;
    assigned_at: string;
    assigned_by_username: string | null;
  } | null;
  rider_assignment_history: Array<{
    rider_name: string;
    rider_phone: string;
    actor_username: string | null;
    created_at: string;
  }>;
};

export type PaginatedAdminOrders = { count: number; next: string | null; previous: string | null; results: AdminOrderListItem[] };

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

function csrfToken(): string | undefined {
  return document.cookie.split("; ").find((cookie) => cookie.startsWith("csrftoken="))?.split("=")[1];
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...init,
    credentials: "include",
    headers: { ...(init.body ? { "Content-Type": "application/json" } : {}), ...(init.method && init.method !== "GET" ? { "X-CSRFToken": csrfToken() ?? "" } : {}), ...init.headers },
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
export const fetchAdminOrders = (query: string) => request<PaginatedAdminOrders>(`/admin/orders/${query}`);
export const fetchAdminOrder = (reference: string) => request<AdminOrder>(`/admin/orders/${encodeURIComponent(reference)}/`);
export const transitionAdminOrder = (reference: string, newStatus: string, reason = "") => request<AdminOrder>(`/admin/orders/${encodeURIComponent(reference)}/transition/`, { method: "POST", body: JSON.stringify({ new_status: newStatus, reason }) });
export const assignAdminRider = (reference: string, riderName: string, riderPhone: string) => request<AdminOrder["rider_assignment"]>(`/admin/orders/${encodeURIComponent(reference)}/assign-rider/`, { method: "POST", body: JSON.stringify({ rider_name: riderName, rider_phone: riderPhone }) });

export type PlatformSettings = {
  minimum_order_amount: string | null;
  tax_enabled: boolean | null;
  tax_rate_percent: string | null;
  guest_email_required: boolean | null;
  cancellation_before_confirmation: boolean | null;
  cancellation_after_confirmation: boolean | null;
  cancellation_reason_required: boolean | null;
  refund_approval_authority: string;
  bank_transfer_refund_method: string;
  cod_cancellation_handling: string;
  refund_audit_required: boolean | null;
  mixed_category_fee_strategy: "sum";
  promotions_enabled: false;
  updated_at: string;
};
export type DeliveryZone = { id: number; code: string; name: string; is_active: boolean; fee_rules: Array<{ id: number; category_type: "food" | "grocery"; fee: string }> };
export type DeliverySlot = { id: number; delivery_date: string; starts_at: string; ends_at: string; is_active: boolean };
export const fetchPlatformSettings = () => request<PlatformSettings>("/admin/settings/");
export const updatePlatformSettings = (data: Partial<Omit<PlatformSettings, "mixed_category_fee_strategy" | "promotions_enabled" | "updated_at">>) => request<PlatformSettings>("/admin/settings/", { method: "PATCH", body: JSON.stringify(data) });
export const fetchDeliveryZones = () => request<DeliveryZone[]>("/admin/settings/zones/");
export const createDeliveryZone = (data: { code: string; name: string; is_active: boolean }) => request<DeliveryZone>("/admin/settings/zones/", { method: "POST", body: JSON.stringify(data) });
export const createDeliveryFee = (data: { zone: number; category_type: "food" | "grocery"; fee: string }) => request<DeliveryZone["fee_rules"][number]>("/admin/settings/fees/", { method: "POST", body: JSON.stringify(data) });
export const fetchDeliverySlots = () => request<DeliverySlot[]>("/admin/settings/slots/");
export const createDeliverySlot = (data: { delivery_date: string; starts_at: string; ends_at: string; is_active: boolean }) => request<DeliverySlot>("/admin/settings/slots/", { method: "POST", body: JSON.stringify(data) });
export type CheckoutOrder = { public_reference: string; status: string; subtotal: string; delivery_fee: string; tax_amount: string; grand_total: string; payment_method: string; payment_state: string };
export const submitCheckout = (data: { items: Array<{ product_id: number; quantity: number }>; full_name: string; phone: string; email?: string; address: string; area: string; zone_id: number; slot_id: number; payment_method: "cod" | "bank_transfer"; idempotency_key: string }) => request<CheckoutOrder>("/orders/checkout/", { method: "POST", body: JSON.stringify(data) });
export const lookupGuestOrder = (public_reference: string, phone: string) => request<CheckoutOrder>("/orders/guest-lookup/", { method: "POST", body: JSON.stringify({ public_reference, phone }) });
export const uploadPaymentReceipt = async (reference: string, phone: string, receipt: File) => {
  const body = new FormData(); body.append("phone", phone); body.append("receipt", receipt);
  const response = await fetch(`${API_BASE}/orders/${encodeURIComponent(reference)}/payment-receipt/`, { method: "POST", credentials: "include", body });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) throw new ApiError(response.status, payload);
  return payload;
};
export const verifyPaymentReceipt = (receiptId: number, state: "verified" | "rejected", rejectionReason = "") => request(`/admin/payments/${receiptId}/verify/`, { method: "POST", body: JSON.stringify({ state, rejection_reason: rejectionReason }) });
