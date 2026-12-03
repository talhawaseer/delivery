from django.urls import include, path
from rest_framework.routers import DefaultRouter

from catalog.views import (
    AdminCategoryViewSet,
    AdminProductViewSet,
    PublicCategoryViewSet,
    PublicProductViewSet,
)
from common.views import HealthCheckView
from common.settings_views import DeliveryFeeRuleView, DeliverySlotView, DeliveryZoneView, PlatformSettingsView
from cart.views import CartDetailView, CartItemCreateView, CartItemDetailView, CartItemValidationView, CartMergeView
from inventory.views import (
    InventoryAdjustmentCreateView,
    InventoryAdjustmentViewSet,
    InventoryStockViewSet,
)
from orders.admin_views import AdminOrderViewSet
from orders.views import OrderViewSet
from orders.checkout_views import CheckoutView, GuestOrderLookupView
from payments.views import PaymentVerificationView, ReceiptUploadView
from accounts.views import CustomerCsrfView, CustomerLoginView, CustomerLogoutView, CustomerRegistrationView, CustomerSessionView

app_name = "api-v1"

router = DefaultRouter()
router.register("categories", PublicCategoryViewSet, basename="category")
router.register("products", PublicProductViewSet, basename="product")
router.register("admin/categories", AdminCategoryViewSet, basename="admin-category")
router.register("admin/products", AdminProductViewSet, basename="admin-product")
router.register("admin/inventory", InventoryStockViewSet, basename="admin-inventory")
router.register("admin/inventory-adjustments", InventoryAdjustmentViewSet, basename="admin-inventory-adjustment")
router.register("orders", OrderViewSet, basename="order")
router.register("admin/orders", AdminOrderViewSet, basename="admin-order")

urlpatterns = [
    path("health/", HealthCheckView.as_view(), name="health"),
    path("auth/csrf/", CustomerCsrfView.as_view(), name="auth-csrf"),
    path("auth/register/", CustomerRegistrationView.as_view(), name="auth-register"),
    path("auth/login/", CustomerLoginView.as_view(), name="auth-login"),
    path("auth/session/", CustomerSessionView.as_view(), name="auth-session"),
    path("auth/logout/", CustomerLogoutView.as_view(), name="auth-logout"),
    path("cart/", CartDetailView.as_view(), name="cart-detail"),
    path("cart/items/", CartItemCreateView.as_view(), name="cart-item-create"),
    path("cart/validate-item/", CartItemValidationView.as_view(), name="cart-item-validation"),
    path("cart/items/<int:item_id>/", CartItemDetailView.as_view(), name="cart-item-detail"),
    path("cart/merge/", CartMergeView.as_view(), name="cart-merge"),
    path("admin/inventory/adjust/", InventoryAdjustmentCreateView.as_view(), name="admin-inventory-adjust"),
    path("admin/settings/", PlatformSettingsView.as_view(), name="admin-settings"),
    path("admin/settings/zones/", DeliveryZoneView.as_view(), name="admin-settings-zones"),
    path("admin/settings/fees/", DeliveryFeeRuleView.as_view(), name="admin-settings-fees"),
    path("admin/settings/slots/", DeliverySlotView.as_view(), name="admin-settings-slots"),
    path("orders/checkout/", CheckoutView.as_view(), name="order-checkout"),
    path("orders/guest-lookup/", GuestOrderLookupView.as_view(), name="order-guest-lookup"),
    path("orders/<str:reference>/payment-receipt/", ReceiptUploadView.as_view(), name="payment-receipt-upload"),
    path("admin/payments/<int:receipt_id>/verify/", PaymentVerificationView.as_view(), name="payment-verify"),
    path("", include(router.urls)),
]
