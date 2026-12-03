import { FormEvent, useEffect, useState } from "react";

import {
  ApiError,
  assignAdminRider,
  fetchAdminOrder,
  fetchAdminOrders,
  verifyPaymentReceipt,
  transitionAdminOrder,
  type AdminOrder,
  type AdminOrderListItem,
} from "../../lib/api";
import { formatPKR, nextOrderStatuses, ORDER_STATUS_LABELS } from "./adminOrderLogic";

function readableError(error: unknown): string {
  if (!(error instanceof ApiError)) return "We could not complete that request. Please try again.";
  if (error.status === 401) return "Your session may have expired. Sign in again before continuing.";
  if (error.status === 403) return "Your account does not have permission to perform this action.";
  if (error.status === 400) {
    const detail = error.payload.error?.detail;
    if (typeof detail === "string") return detail;
    if (detail && typeof detail === "object") {
      const fields = Object.entries(detail).flatMap(([field, messages]) => {
        const values = Array.isArray(messages) ? messages : [messages];
        return values.filter((message): message is string => typeof message === "string").map((message) => `${field}: ${message}`);
      });
      if (fields.length) return fields.join(" ");
    }
    return "The server could not accept these values. Review the form and try again.";
  }
  if (error.status === 404) return "This order could not be found. Refresh the order list and try again.";
  return "The server could not complete that request. Please try again later.";
}

export default function OrdersPage() {
  const [orders, setOrders] = useState<AdminOrderListItem[]>([]);
  const [selected, setSelected] = useState<AdminOrder | null>(null);
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [paymentFilter, setPaymentFilter] = useState("");
  const [createdAfter, setCreatedAfter] = useState("");
  const [createdBefore, setCreatedBefore] = useState("");
  const [page, setPage] = useState(1);
  const [count, setCount] = useState(0);
  const [hasNext, setHasNext] = useState(false);
  const [hasPrevious, setHasPrevious] = useState(false);

  const loadOrders = (pageNumber = 1) => {
    setLoading(true);
    setError(null);
    setSelected(null);
    setPage(pageNumber);
    const params = new URLSearchParams({ page: String(pageNumber) });
    if (search.trim()) params.set("search", search.trim());
    if (statusFilter) params.set("status", statusFilter);
    if (paymentFilter) params.set("payment_method", paymentFilter);
    if (createdAfter) params.set("created_after", createdAfter);
    if (createdBefore) params.set("created_before", createdBefore);
    fetchAdminOrders(`?${params.toString()}`)
      .then((result) => {
        setOrders(result.results);
        setCount(result.count);
        setHasNext(Boolean(result.next));
        setHasPrevious(Boolean(result.previous));
      })
      .catch((reason) => setError(readableError(reason)))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadOrders(1); }, []);

  const openOrder = (reference: string) => {
    setError(null);
    setDetailLoading(true);
    fetchAdminOrder(reference)
      .then(setSelected)
      .catch((reason) => setError(readableError(reason)))
      .finally(() => setDetailLoading(false));
  };

  if (selected) {
    return <OrderDetail
      key={selected.public_reference}
      order={selected}
      onBack={() => loadOrders(page)}
      onUpdated={setSelected}
      error={error}
      onError={setError}
    />;
  }

  return <main className="admin-shell">
    <header className="admin-header"><div><p className="eyebrow">Staff operations</p><h1>Orders</h1><p>Review customer orders and manage fulfilment actions.</p></div><span className="catalogue-badge">Staff authorization is enforced by the API</span></header>
    <form className="admin-filters" onSubmit={(event: FormEvent) => { event.preventDefault(); loadOrders(1); }}>
      <label>Search reference<input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="HD-..." /></label>
      <label>Status<select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="">All statuses</option>{Object.entries(ORDER_STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>
      <label>Payment<select value={paymentFilter} onChange={(event) => setPaymentFilter(event.target.value)}><option value="">All methods</option><option value="cod">COD</option><option value="bank_transfer">Bank transfer</option></select></label>
      <label>Created from<input type="date" value={createdAfter} onChange={(event) => setCreatedAfter(event.target.value)} /></label>
      <label>Created through<input type="date" value={createdBefore} onChange={(event) => setCreatedBefore(event.target.value)} /></label>
      <button type="submit">Search</button>
    </form>
    {detailLoading && <p className="status-message" role="status">Loading order details…</p>}
    {loading && <p className="status-message" role="status">Loading orders…</p>}
    {error && <p className="status-message error" role="alert">{error}</p>}
    {!loading && !error && orders.length === 0 && <p className="empty-state">No orders match the selected filters.</p>}
    {!loading && !error && orders.length > 0 && <>
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Reference</th><th>Customer</th><th>Date</th><th>Total</th><th>Payment</th><th>Status</th><th>Rider</th></tr></thead><tbody>{orders.map((order) => <tr key={order.public_reference}><td><button className="link-button" type="button" onClick={() => openOrder(order.public_reference)}>{order.public_reference}</button></td><td>{order.customer_name}</td><td>{new Date(order.created_at).toLocaleString()}</td><td>{formatPKR(order.grand_total)}</td><td>{order.payment_method === "cod" ? "COD" : "Bank transfer"}<small>{order.payment_state}</small></td><td><span className="status-pill">{ORDER_STATUS_LABELS[order.status] ?? order.status}</span></td><td>{order.rider_assigned ? "Assigned" : "Unassigned"}</td></tr>)}</tbody></table></div>
      <nav className="admin-pagination" aria-label="Order pages">
        <span>{count} orders · Page {page}</span>
        <div><button type="button" disabled={!hasPrevious || loading} onClick={() => loadOrders(page - 1)}>Previous</button><button type="button" disabled={!hasNext || loading} onClick={() => loadOrders(page + 1)}>Next</button></div>
      </nav>
    </>}
  </main>;
}

function OrderDetail({ order, onBack, onUpdated, onError, error }: { order: AdminOrder; onBack: () => void; onUpdated: (order: AdminOrder) => void; onError: (error: string | null) => void; error: string | null }) {
  const [actionLoading, setActionLoading] = useState(false);
  const [paymentAction, setPaymentAction] = useState(false);
  const [success, setSuccess] = useState<string | null>(null);
  const [reason, setReason] = useState("");
  const [riderName, setRiderName] = useState(order.rider_assignment?.rider_name ?? "");
  const [riderPhone, setRiderPhone] = useState(order.rider_assignment?.rider_phone ?? "");
  const statuses = nextOrderStatuses(order.status);

  const changeStatus = (newStatus: string) => {
    setActionLoading(true); onError(null); setSuccess(null);
    transitionAdminOrder(order.public_reference, newStatus, reason)
      .then((updated) => { onUpdated(updated); setReason(""); setSuccess(`Order status changed to ${ORDER_STATUS_LABELS[updated.status] ?? updated.status}.`); })
      .catch((failure) => onError(readableError(failure)))
      .finally(() => setActionLoading(false));
  };

  const saveRider = (event: FormEvent) => {
    event.preventDefault(); setActionLoading(true); onError(null); setSuccess(null);
    assignAdminRider(order.public_reference, riderName, riderPhone)
      .then(() => fetchAdminOrder(order.public_reference))
      .then((updated) => { onUpdated(updated); setSuccess("Rider assignment saved."); })
      .catch((failure) => onError(readableError(failure)))
      .finally(() => setActionLoading(false));
  };

  return <main className="admin-shell"><button className="text-button" onClick={onBack}>← Back to orders</button><header className="admin-detail-header"><div><p className="eyebrow">Order details</p><h1>{order.public_reference}</h1><p>{new Date(order.created_at).toLocaleString()} · <span className="status-pill">{ORDER_STATUS_LABELS[order.status]}</span></p></div><strong>{formatPKR(order.grand_total)}</strong></header>
    {error && <p className="status-message error" role="alert">{error}</p>}
    {success && <p className="status-message success" role="status">{success}</p>}
    <div className="admin-detail-grid"><section className="admin-card"><h2>Customer and delivery</h2><dl><dt>Contact</dt><dd>{Object.entries(order.customer_contact_snapshot).map(([key, value]) => <div key={key}>{key}: {value}</div>)}</dd><dt>Address</dt><dd>{Object.entries(order.delivery_address_snapshot).map(([key, value]) => <div key={key}>{key}: {value}</div>)}</dd></dl></section><section className="admin-card"><h2>Payment and totals</h2><dl><dt>Method</dt><dd>{order.payment_method === "cod" ? "Cash on delivery" : "Bank transfer"}</dd><dt>State</dt><dd>{order.payment_state}</dd>{order.payment_method === "bank_transfer" && <><dt>Receipt</dt><dd>{order.payment_receipt_state ?? "Not uploaded"}{order.payment_receipt_id && order.payment_receipt_state === "pending" && <div className="action-list"><button disabled={paymentAction} onClick={() => { setPaymentAction(true); verifyPaymentReceipt(order.payment_receipt_id!, "verified").then(() => fetchAdminOrder(order.public_reference)).then(onUpdated).catch(() => onError("Payment verification failed.")).finally(() => setPaymentAction(false)); }}>Verify receipt</button><button disabled={paymentAction} onClick={() => { setPaymentAction(true); verifyPaymentReceipt(order.payment_receipt_id!, "rejected", "Receipt rejected by staff").then(() => fetchAdminOrder(order.public_reference)).then(onUpdated).catch(() => onError("Payment verification failed.")).finally(() => setPaymentAction(false)); }}>Reject receipt</button></div>}</dd></>}</dl><dl><dt>Subtotal</dt><dd>{formatPKR(order.subtotal)}</dd><dt>Discount</dt><dd>{formatPKR(order.discount_amount)}</dd><dt>Delivery fee</dt><dd>{formatPKR(order.delivery_fee)}</dd><dt>Tax</dt><dd>{formatPKR(order.tax_amount)}</dd><dt>Total</dt><dd><strong>{formatPKR(order.grand_total)}</strong></dd></dl></section></div>
    <section className="admin-card"><h2>Items</h2><div className="admin-items">{order.items.map((item) => <div className="admin-item" key={`${item.sku_snapshot}-${item.product_name_snapshot}`}><span><strong>{item.product_name_snapshot}</strong><small>{item.sku_snapshot} · {item.quantity} × {formatPKR(item.unit_price)}</small></span><strong>{formatPKR(item.line_total)}</strong></div>)}</div></section>
    <div className="admin-detail-grid"><section className="admin-card"><h2>Status actions</h2>{statuses.length === 0 ? <p className="muted">No further documented transition is available from this status.</p> : <><label className="action-reason">Action reason (optional)<textarea maxLength={1000} value={reason} onChange={(event) => setReason(event.target.value)} /></label><div className="action-list">{statuses.map((status) => <button key={status} disabled={actionLoading} onClick={() => changeStatus(status)}>{actionLoading ? "Saving…" : ORDER_STATUS_LABELS[status]}</button>)}</div></>}<h3>History</h3><ol className="history-list">{order.status_history.map((entry, index) => <li key={`${entry.created_at}-${index}`}><strong>{ORDER_STATUS_LABELS[entry.new_status]}</strong><small>{new Date(entry.created_at).toLocaleString()} · {entry.actor_username ?? "System"}{entry.reason ? ` · ${entry.reason}` : ""}</small></li>)}</ol></section><section className="admin-card"><h2>Manual rider assignment</h2><form className="rider-form" onSubmit={saveRider}><label>Rider name<input required maxLength={120} value={riderName} onChange={(event) => setRiderName(event.target.value)} /></label><label>Contact number<input required maxLength={30} value={riderPhone} onChange={(event) => setRiderPhone(event.target.value)} /></label><button disabled={actionLoading} type="submit">{actionLoading ? "Saving…" : order.rider_assignment ? "Update assignment" : "Save assignment"}</button></form>{order.rider_assignment_history.length > 0 && <><h3>Assignment history</h3><ol className="history-list">{order.rider_assignment_history.map((entry, index) => <li key={`${entry.created_at}-${index}`}><strong>{entry.rider_name}</strong><small>{entry.rider_phone} · {new Date(entry.created_at).toLocaleString()} · {entry.actor_username ?? "Unknown staff"}</small></li>)}</ol></>}</section></div>
  </main>;
}
