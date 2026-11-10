import { FormEvent, useEffect, useState } from "react";

import {
  ApiError,
  assignAdminRider,
  fetchAdminOrder,
  fetchAdminOrders,
  transitionAdminOrder,
  type AdminOrder,
  type AdminOrderListItem,
} from "../../lib/api";
import { formatPKR, nextOrderStatuses, ORDER_STATUS_LABELS } from "./adminOrderLogic";

function readableError(error: unknown): string {
  if (error instanceof ApiError) return "The server rejected this request. Check your staff permissions and input.";
  return "We could not complete that request. Please try again.";
}

export default function OrdersPage() {
  const [orders, setOrders] = useState<AdminOrderListItem[]>([]);
  const [selected, setSelected] = useState<AdminOrder | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [paymentFilter, setPaymentFilter] = useState("");

  const loadOrders = () => {
    setLoading(true);
    setError(null);
    const params = new URLSearchParams();
    if (search.trim()) params.set("search", search.trim());
    if (statusFilter) params.set("status", statusFilter);
    if (paymentFilter) params.set("payment_method", paymentFilter);
    fetchAdminOrders(params.toString() ? `?${params.toString()}` : "")
      .then((response) => setOrders(response.results))
      .catch((reason) => setError(readableError(reason)))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadOrders(); }, [statusFilter, paymentFilter]);

  const openOrder = (reference: string) => {
    setError(null);
    fetchAdminOrder(reference).then(setSelected).catch((reason) => setError(readableError(reason)));
  };

  if (selected) {
    return <OrderDetail order={selected} onBack={() => setSelected(null)} onUpdated={setSelected} onError={setError} error={error} />;
  }

  return <main className="admin-shell">
    <header className="admin-header"><div><p className="eyebrow">Staff operations</p><h1>Orders</h1><p>Review customer orders and manage fulfilment actions.</p></div><span className="catalogue-badge">Backend permissions apply</span></header>
    <form className="admin-filters" onSubmit={(event: FormEvent) => { event.preventDefault(); loadOrders(); }}>
      <label>Search reference<input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="HD-..." /></label>
      <label>Status<select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="">All statuses</option>{Object.entries(ORDER_STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>
      <label>Payment<select value={paymentFilter} onChange={(event) => setPaymentFilter(event.target.value)}><option value="">All methods</option><option value="cod">COD</option><option value="bank_transfer">Bank transfer</option></select></label>
      <button type="submit">Search</button>
    </form>
    {loading && <p className="status-message">Loading orders…</p>}
    {error && <p className="status-message error" role="alert">{error}</p>}
    {!loading && !error && orders.length === 0 && <p className="empty-state">No orders match the selected filters.</p>}
    {!loading && !error && orders.length > 0 && <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Reference</th><th>Customer</th><th>Date</th><th>Total</th><th>Payment</th><th>Status</th><th>Rider</th></tr></thead><tbody>{orders.map((order) => <tr key={order.public_reference} onClick={() => openOrder(order.public_reference)} tabIndex={0} onKeyDown={(event) => { if (event.key === "Enter") openOrder(order.public_reference); }}><td><button className="link-button" type="button">{order.public_reference}</button></td><td>{order.customer_name}</td><td>{new Date(order.created_at).toLocaleString()}</td><td>{formatPKR(order.grand_total)}</td><td>{order.payment_method === "cod" ? "COD" : "Bank transfer"}<small>{order.payment_state}</small></td><td><span className="status-pill">{ORDER_STATUS_LABELS[order.status] ?? order.status}</span></td><td>{order.rider_assigned ? "Assigned" : "Unassigned"}</td></tr>)}</tbody></table></div>}
  </main>;
}

function OrderDetail({ order, onBack, onUpdated, onError, error }: { order: AdminOrder; onBack: () => void; onUpdated: (order: AdminOrder) => void; onError: (error: string | null) => void; error: string | null }) {
  const [actionLoading, setActionLoading] = useState(false);
  const [riderName, setRiderName] = useState(order.rider_assignment?.rider_name ?? "");
  const [riderPhone, setRiderPhone] = useState(order.rider_assignment?.rider_phone ?? "");
  const statuses = nextOrderStatuses(order.status);

  const changeStatus = (newStatus: string) => {
    setActionLoading(true); onError(null);
    transitionAdminOrder(order.public_reference, newStatus).then(onUpdated).catch((reason) => onError(readableError(reason))).finally(() => setActionLoading(false));
  };
  const saveRider = (event: FormEvent) => {
    event.preventDefault(); setActionLoading(true); onError(null);
    assignAdminRider(order.public_reference, riderName, riderPhone).then(() => fetchAdminOrder(order.public_reference)).then(onUpdated).catch((reason) => onError(readableError(reason))).finally(() => setActionLoading(false));
  };

  return <main className="admin-shell"><button className="text-button" onClick={onBack}>← Back to orders</button><header className="admin-detail-header"><div><p className="eyebrow">Order details</p><h1>{order.public_reference}</h1><p>{new Date(order.created_at).toLocaleString()} · <span className="status-pill">{ORDER_STATUS_LABELS[order.status]}</span></p></div><strong>{formatPKR(order.grand_total)}</strong></header>
    {error && <p className="status-message error" role="alert">{error}</p>}
    <div className="admin-detail-grid"><section className="admin-card"><h2>Customer and delivery</h2><dl><dt>Contact</dt><dd>{Object.entries(order.customer_contact_snapshot).map(([key, value]) => <div key={key}>{key}: {value}</div>)}</dd><dt>Address</dt><dd>{Object.entries(order.delivery_address_snapshot).map(([key, value]) => <div key={key}>{key}: {value}</div>)}</dd></dl></section><section className="admin-card"><h2>Payment and totals</h2><dl><dt>Method</dt><dd>{order.payment_method === "cod" ? "Cash on delivery" : "Bank transfer"}</dd><dt>State</dt><dd>{order.payment_state}</dd><dt>Subtotal</dt><dd>{formatPKR(order.subtotal)}</dd><dt>Discount</dt><dd>{formatPKR(order.discount_amount)}</dd><dt>Delivery fee</dt><dd>{formatPKR(order.delivery_fee)}</dd><dt>Total</dt><dd><strong>{formatPKR(order.grand_total)}</strong></dd></dl></section></div>
    <section className="admin-card"><h2>Items</h2><div className="admin-items">{order.items.map((item) => <div className="admin-item" key={`${item.sku_snapshot}-${item.product_name_snapshot}`}><span><strong>{item.product_name_snapshot}</strong><small>{item.sku_snapshot} · {item.quantity} × {formatPKR(item.unit_price)}</small></span><strong>{formatPKR(item.line_total)}</strong></div>)}</div></section>
    <div className="admin-detail-grid"><section className="admin-card"><h2>Status actions</h2>{statuses.length === 0 ? <p className="muted">No further documented transition is available from this status.</p> : <div className="action-list">{statuses.map((status) => <button key={status} disabled={actionLoading} onClick={() => changeStatus(status)}>{actionLoading ? "Saving…" : ORDER_STATUS_LABELS[status]}</button>)}</div>}<h3>History</h3><ol className="history-list">{order.status_history.map((entry, index) => <li key={`${entry.created_at}-${index}`}><strong>{ORDER_STATUS_LABELS[entry.new_status]}</strong><small>{new Date(entry.created_at).toLocaleString()} · {entry.actor_username ?? "System"}{entry.reason ? ` · ${entry.reason}` : ""}</small></li>)}</ol></section><section className="admin-card"><h2>Manual rider assignment</h2><form className="rider-form" onSubmit={saveRider}><label>Rider name<input required maxLength={120} value={riderName} onChange={(event) => setRiderName(event.target.value)} /></label><label>Contact number<input required maxLength={30} value={riderPhone} onChange={(event) => setRiderPhone(event.target.value)} /></label><button disabled={actionLoading} type="submit">{actionLoading ? "Saving…" : "Save assignment"}</button></form>{order.rider_assignment_history.length > 0 && <><h3>Assignment history</h3><ol className="history-list">{order.rider_assignment_history.map((entry, index) => <li key={`${entry.created_at}-${index}`}><strong>{entry.rider_name}</strong><small>{entry.rider_phone} · {new Date(entry.created_at).toLocaleString()} · {entry.actor_username ?? "Unknown staff"}</small></li>)}</ol></>}</section></div>
  </main>;
}
