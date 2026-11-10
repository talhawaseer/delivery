from django.urls import include, path
from rest_framework.routers import DefaultRouter

from catalog.views import (
    AdminCategoryViewSet,
    AdminProductViewSet,
    PublicCategoryViewSet,
    PublicProductViewSet,
)
from common.views import HealthCheckView
from cart.views import CartDetailView, CartItemCreateView, CartItemDetailView, CartItemValidationView, CartMergeView
from inventory.views import (
    InventoryAdjustmentCreateView,
    InventoryAdjustmentViewSet,
    InventoryStockViewSet,
)
from orders.admin_views import AdminOrderViewSet
from orders.views import OrderViewSet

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
    path("cart/", CartDetailView.as_view(), name="cart-detail"),
    path("cart/items/", CartItemCreateView.as_view(), name="cart-item-create"),
    path("cart/validate-item/", CartItemValidationView.as_view(), name="cart-item-validation"),
    path("cart/items/<int:item_id>/", CartItemDetailView.as_view(), name="cart-item-detail"),
    path("cart/merge/", CartMergeView.as_view(), name="cart-merge"),
    path("admin/inventory/adjust/", InventoryAdjustmentCreateView.as_view(), name="admin-inventory-adjust"),
    path("", include(router.urls)),
]
