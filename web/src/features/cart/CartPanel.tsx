import { useCart, type CartDisplayItem } from "./CartProvider";

const money = new Intl.NumberFormat("en-PK", { style: "currency", currency: "PKR", maximumFractionDigits: 2 });
const formatMoney = (value: string) => money.format(Number(value));

export default function CartPanel() {
  const { items, subtotal, loading, error, updateQuantity, removeProduct, clear } = useCart();
  return <aside className="cart-panel" aria-labelledby="cart-heading">
    <div className="cart-heading-row"><div><p className="eyebrow">Your basket</p><h2 id="cart-heading">Cart</h2></div>{items.length > 0 && <button className="text-button" onClick={() => void clear()}>Clear</button>}</div>
    {loading && <p className="status-message">Loading your saved cart…</p>}
    {error && <p className="status-message error" role="alert">{error}</p>}
    {!loading && items.length === 0 && <p className="empty-state">Your cart is empty. Add something from the catalogue.</p>}
    <div className="cart-items">{items.map((item) => <CartRow key={item.id ?? item.productId} item={item} onUpdate={updateQuantity} onRemove={removeProduct} />)}</div>
    {items.length > 0 && <div className="cart-total"><span>Informational subtotal</span><strong>{formatMoney(subtotal)}</strong><small>Final totals, delivery fees and stock checks are calculated during checkout.</small><a className="checkout-link" href="/checkout">Continue to checkout</a></div>}
  </aside>;
}

function CartRow({ item, onUpdate, onRemove }: { item: CartDisplayItem; onUpdate: (item: CartDisplayItem, quantity: number) => Promise<void>; onRemove: (item: CartDisplayItem) => Promise<void> }) {
  return <article className="cart-row"><div className="cart-row-main"><div><h3>{item.name}</h3>{item.unavailable && <p className="warning">No longer available. Remove it before checkout.</p>}{item.priceChanged && <p className="warning">Price changed. The current backend price is shown.</p>}{!item.unavailable && <p>{formatMoney(item.unitPrice)} each</p>}</div><strong>{formatMoney(item.lineSubtotal)}</strong></div><div className="cart-row-actions"><label><span className="sr-only">Quantity for {item.name}</span><input type="number" min="1" value={item.quantity} disabled={item.unavailable} onChange={(event) => void onUpdate(item, Number(event.target.value))} /></label><button className="text-button" onClick={() => void onRemove(item)}>Remove</button></div></article>;
}
