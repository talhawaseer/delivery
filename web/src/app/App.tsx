import { useEffect, useState } from "react";

import { fetchProducts, type CatalogProduct } from "../lib/api";
import CartPanel from "../features/cart/CartPanel";
import { CartProvider, useCart } from "../features/cart/CartProvider";
import OrdersPage from "../features/admin/OrdersPage";
import SettingsPage from "../features/admin/SettingsPage";
import CheckoutPage from "../features/checkout/CheckoutPage";

export default function App() {
  if (window.location.pathname.startsWith("/admin/orders")) return <OrdersPage />;
  if (window.location.pathname.startsWith("/admin/settings")) return <SettingsPage />;
  const [products, setProducts] = useState<CatalogProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchProducts().then((response) => setProducts(response.results)).catch(() => setError("We could not load the catalogue.")).finally(() => setLoading(false));
  }, []);

  return <CartProvider products={products} authenticated={false}>
    <main className="storefront-shell">
      <section className="storefront-content">
        <header className="storefront-header"><div><p className="eyebrow">Managed local delivery</p><h1>Fresh groceries, simply ordered.</h1><p>Browse the catalogue and build a temporary guest cart. Sign in later to keep it across devices.</p></div><div className="catalogue-badge">PKR pricing</div></header>
        {loading && <p className="status-message">Loading catalogue…</p>}
        {error && <p className="status-message error" role="alert">{error}</p>}
        {!loading && !error && <ProductGrid products={products} />}
      </section>
      {window.location.pathname.startsWith("/checkout") ? <CheckoutPage /> : <CartPanel />}
    </main>
  </CartProvider>;
}

function ProductGrid({ products }: { products: CatalogProduct[] }) {
  const { items, addProduct, error } = useCart();
  if (products.length === 0) return <p className="empty-state">No products are available right now.</p>;
  return <div className="catalogue-grid">{products.map((product) => {
    const quantity = items.find((item) => item.productId === product.id)?.quantity ?? 0;
    return <article className="product-card" key={product.id}>
      <div className="product-image-placeholder" aria-hidden="true">{product.category_name.slice(0, 1)}</div>
      <p className="eyebrow">{product.category_name}</p><h2>{product.name}</h2>
      <p className="product-description">{product.description || "Quality products, managed centrally."}</p>
      <div className="product-card-footer"><strong>{new Intl.NumberFormat("en-PK", { style: "currency", currency: "PKR" }).format(Number(product.price))}</strong><button onClick={() => void addProduct(product)} aria-label={`Add ${product.name} to cart`}>Add{quantity > 0 ? ` (${quantity})` : ""}</button></div>
    </article>;
  })}{error && <p className="status-message error" role="alert">{error}</p>}</div>;
}
