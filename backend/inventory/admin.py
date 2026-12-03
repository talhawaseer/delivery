from django.contrib import admin

from .models import InventoryAdjustment, InventoryStock


@admin.register(InventoryStock)
class InventoryStockAdmin(admin.ModelAdmin):
    list_display = ("product", "quantity", "updated_at")
    list_filter = ("product__category__category_type",)
    search_fields = ("product__name", "product__sku")
    readonly_fields = ("product", "quantity", "created_at", "updated_at")

    def has_add_permission(self, request):
        return False

    def has_change_permission(self, request, obj=None):
        return False

    def has_delete_permission(self, request, obj=None):
        return False


@admin.register(InventoryAdjustment)
class InventoryAdjustmentAdmin(admin.ModelAdmin):
    list_display = ("product", "quantity_delta", "quantity_before", "quantity_after", "actor", "created_at")
    list_filter = ("created_at",)
    search_fields = ("product__name", "product__sku", "reason", "actor__username")
    readonly_fields = tuple(field.name for field in InventoryAdjustment._meta.fields)

    def has_add_permission(self, request):
        return False

    def has_change_permission(self, request, obj=None):
        return False

    def has_delete_permission(self, request, obj=None):
        return False
