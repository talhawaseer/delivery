export const ORDER_STATUS_LABELS: Record<string, string> = {
  placed: "Placed",
  confirmed: "Confirmed",
  preparing: "Preparing",
  ready_for_dispatch: "Ready for Dispatch",
  out_for_delivery: "Out for Delivery",
  delivered: "Delivered",
  rejected: "Rejected",
  cancelled: "Cancelled",
  delivery_failed: "Delivery Failed",
};

const NEXT_STATUSES: Record<string, string[]> = {
  placed: ["confirmed", "rejected"],
  confirmed: ["preparing"],
  preparing: ["ready_for_dispatch"],
  ready_for_dispatch: ["out_for_delivery"],
  out_for_delivery: ["delivered", "delivery_failed"],
};

export function nextOrderStatuses(status: string): string[] {
  return NEXT_STATUSES[status] ?? [];
}

export function formatPKR(value: string): string {
  return new Intl.NumberFormat("en-PK", { style: "currency", currency: "PKR" }).format(Number(value));
}
