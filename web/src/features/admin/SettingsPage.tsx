import { FormEvent, useEffect, useState } from "react";

import { ApiError, createDeliveryFee, createDeliverySlot, createDeliveryZone, fetchDeliverySlots, fetchDeliveryZones, fetchPlatformSettings, updatePlatformSettings, type DeliverySlot, type DeliveryZone, type PlatformSettings } from "../../lib/api";

function errorMessage(error: unknown) {
  if (error instanceof ApiError && error.status === 403) return "Your account is not allowed to change application settings.";
  if (error instanceof ApiError && error.status === 401) return "Your session has expired. Sign in again.";
  return "The settings could not be saved. Check the values and try again.";
}

export default function SettingsPage() {
  const [settings, setSettings] = useState<PlatformSettings | null>(null);
  const [zones, setZones] = useState<DeliveryZone[]>([]);
  const [slots, setSlots] = useState<DeliverySlot[]>([]);
  const [minimum, setMinimum] = useState("");
  const [taxRate, setTaxRate] = useState("");
  const [taxEnabled, setTaxEnabled] = useState(false);
  const [emailRequired, setEmailRequired] = useState(false);
  const [cancelBefore, setCancelBefore] = useState<boolean | null>(null);
  const [cancelAfter, setCancelAfter] = useState<boolean | null>(null);
  const [cancelReason, setCancelReason] = useState<boolean | null>(null);
  const [refundAudit, setRefundAudit] = useState<boolean | null>(null);
  const [refundAuthority, setRefundAuthority] = useState("");
  const [bankRefundMethod, setBankRefundMethod] = useState("");
  const [codHandling, setCodHandling] = useState("");
  const [zone, setZone] = useState({ code: "", name: "" });
  const [fee, setFee] = useState({ zone: "", category_type: "food" as "food" | "grocery", fee: "" });
  const [slot, setSlot] = useState({ delivery_date: "", starts_at: "", ends_at: "" });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const load = () => {
    setLoading(true);
    Promise.all([fetchPlatformSettings(), fetchDeliveryZones(), fetchDeliverySlots()]).then(([nextSettings, nextZones, nextSlots]) => {
      setSettings(nextSettings); setZones(nextZones); setSlots(nextSlots); setMinimum(nextSettings.minimum_order_amount ?? ""); setTaxEnabled(nextSettings.tax_enabled === true); setTaxRate(nextSettings.tax_rate_percent ?? ""); setEmailRequired(nextSettings.guest_email_required === true); setCancelBefore(nextSettings.cancellation_before_confirmation); setCancelAfter(nextSettings.cancellation_after_confirmation); setCancelReason(nextSettings.cancellation_reason_required); setRefundAudit(nextSettings.refund_audit_required); setRefundAuthority(nextSettings.refund_approval_authority); setBankRefundMethod(nextSettings.bank_transfer_refund_method); setCodHandling(nextSettings.cod_cancellation_handling);
    }).catch((reason) => setError(errorMessage(reason))).finally(() => setLoading(false));
  };
  useEffect(load, []);

  const saveRequirements = (event: FormEvent) => { event.preventDefault(); setSaving(true); setError(null); setMessage(null); updatePlatformSettings({ minimum_order_amount: minimum || null, tax_enabled: taxEnabled, tax_rate_percent: taxEnabled ? (taxRate || null) : null, guest_email_required: emailRequired, cancellation_before_confirmation: cancelBefore, cancellation_after_confirmation: cancelAfter, cancellation_reason_required: cancelReason, refund_approval_authority: refundAuthority, bank_transfer_refund_method: bankRefundMethod, cod_cancellation_handling: codHandling, refund_audit_required: refundAudit }).then((next) => { setSettings(next); setMessage("Application requirements saved."); }).catch((reason) => setError(errorMessage(reason))).finally(() => setSaving(false)); };
  const setNullableBoolean = (setter: (value: boolean | null) => void, value: string) => setter(value === "unset" ? null : value === "yes");
  const addZone = (event: FormEvent) => { event.preventDefault(); createDeliveryZone({ ...zone, is_active: true }).then(() => { setZone({ code: "", name: "" }); setMessage("Delivery zone added."); load(); }).catch((reason) => setError(errorMessage(reason))); };
  const addFee = (event: FormEvent) => { event.preventDefault(); createDeliveryFee({ ...fee, zone: Number(fee.zone) }).then(() => { setFee({ zone: "", category_type: "food", fee: "" }); setMessage("Delivery fee saved."); load(); }).catch((reason) => setError(errorMessage(reason))); };
  const addSlot = (event: FormEvent) => { event.preventDefault(); createDeliverySlot({ ...slot, is_active: true }).then(() => { setSlot({ delivery_date: "", starts_at: "", ends_at: "" }); setMessage("Delivery slot added."); load(); }).catch((reason) => setError(errorMessage(reason))); };

  if (loading) return <main className="admin-shell"><p className="status-message">Loading application settings…</p></main>;
  return <main className="admin-shell">
    <header className="admin-header"><div><p className="eyebrow">Staff configuration</p><h1>Application settings</h1><p>Manage checkout requirements, fixed delivery fees and manually configured slots.</p></div><span className="catalogue-badge">Server enforced</span></header>
    {error && <p className="status-message error" role="alert">{error}</p>}{message && <p className="status-message" role="status">{message}</p>}
    <section className="admin-card"><h2>Checkout requirements</h2><form className="settings-form" onSubmit={saveRequirements}><label>Minimum order amount (PKR)<input inputMode="decimal" min="0" step="0.01" value={minimum} onChange={(event) => setMinimum(event.target.value)} placeholder="Leave blank to disable" /></label><label className="checkbox-label"><input type="checkbox" checked={taxEnabled} onChange={(event) => setTaxEnabled(event.target.checked)} /> Apply tax at checkout</label><label>Tax rate (%)<input inputMode="decimal" min="0" max="100" step="0.01" disabled={!taxEnabled} value={taxRate} onChange={(event) => setTaxRate(event.target.value)} placeholder="Configure when enabled" /></label><label className="checkbox-label"><input type="checkbox" checked={emailRequired} onChange={(event) => setEmailRequired(event.target.checked)} /> Require email for guest checkout</label><button type="submit" disabled={saving}>{saving ? "Saving…" : "Save requirements"}</button></form><p className="muted">Mixed-category fees are summed and promotions are disabled by approved policy. Inventory reservation and deduction are not configured here.</p></section>
    <section className="admin-card"><h2>Cancellation and refund rules</h2><form className="settings-form" onSubmit={saveRequirements}><label>Customer cancellation before confirmation<select value={cancelBefore === null ? "unset" : cancelBefore ? "yes" : "no"} onChange={(event) => setNullableBoolean(setCancelBefore, event.target.value)}><option value="unset">Not configured</option><option value="yes">Allowed</option><option value="no">Not allowed</option></select></label><label>Customer cancellation after confirmation<select value={cancelAfter === null ? "unset" : cancelAfter ? "yes" : "no"} onChange={(event) => setNullableBoolean(setCancelAfter, event.target.value)}><option value="unset">Not configured</option><option value="yes">Allowed</option><option value="no">Not allowed</option></select></label><label>Cancellation reason required<select value={cancelReason === null ? "unset" : cancelReason ? "yes" : "no"} onChange={(event) => setNullableBoolean(setCancelReason, event.target.value)}><option value="unset">Not configured</option><option value="yes">Yes</option><option value="no">No</option></select></label><label>Refund approval authority<input value={refundAuthority} onChange={(event) => setRefundAuthority(event.target.value)} placeholder="Not configured" /></label><label>Bank-transfer refund method<input value={bankRefundMethod} onChange={(event) => setBankRefundMethod(event.target.value)} placeholder="Not configured" /></label><label>COD cancellation handling<input value={codHandling} onChange={(event) => setCodHandling(event.target.value)} placeholder="Not configured" /></label><label>Refund audit required<select value={refundAudit === null ? "unset" : refundAudit ? "yes" : "no"} onChange={(event) => setNullableBoolean(setRefundAudit, event.target.value)}><option value="unset">Not configured</option><option value="yes">Yes</option><option value="no">No</option></select></label><button type="submit" disabled={saving}>{saving ? "Saving…" : "Save cancellation rules"}</button></form><p className="muted">These values configure policy for future checkout/order operations; they do not implement cancellation or automated refunds.</p></section>
    <section className="admin-card"><h2>Delivery zones and fees</h2><form className="settings-inline-form" onSubmit={addZone}><input required placeholder="Zone code" value={zone.code} onChange={(event) => setZone({ ...zone, code: event.target.value })} /><input required placeholder="Zone name" value={zone.name} onChange={(event) => setZone({ ...zone, name: event.target.value })} /><button type="submit">Add zone</button></form><form className="settings-inline-form" onSubmit={addFee}><select required value={fee.zone} onChange={(event) => setFee({ ...fee, zone: event.target.value })}><option value="">Select zone</option>{zones.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select><select value={fee.category_type} onChange={(event) => setFee({ ...fee, category_type: event.target.value as "food" | "grocery" })}><option value="food">Food</option><option value="grocery">Groceries</option></select><input required min="0" step="0.01" placeholder="Fee in PKR" value={fee.fee} onChange={(event) => setFee({ ...fee, fee: event.target.value })} /><button type="submit">Save fee</button></form>{zones.map((item) => <div className="settings-row" key={item.id}><strong>{item.name}</strong><span>{item.fee_rules.map((rule) => `${rule.category_type}: PKR ${rule.fee}`).join(" · ") || "No fees configured"}</span></div>)}</section>
    <section className="admin-card"><h2>Delivery slots</h2><form className="settings-inline-form" onSubmit={addSlot}><input required type="date" value={slot.delivery_date} onChange={(event) => setSlot({ ...slot, delivery_date: event.target.value })} /><input required type="time" value={slot.starts_at} onChange={(event) => setSlot({ ...slot, starts_at: event.target.value })} /><input required type="time" value={slot.ends_at} onChange={(event) => setSlot({ ...slot, ends_at: event.target.value })} /><button type="submit">Add slot</button></form>{slots.length === 0 ? <p className="muted">No active slots configured.</p> : slots.map((item) => <div className="settings-row" key={item.id}><strong>{item.delivery_date}</strong><span>{item.starts_at}–{item.ends_at}</span></div>)}</section>
  </main>;
}
