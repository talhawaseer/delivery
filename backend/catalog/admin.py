from django.contrib import admin

from .models import Category, Product


@admin.register(Category)
class CategoryAdmin(admin.ModelAdmin):
    list_display = ("name", "slug", "category_type", "is_active", "updated_at")
    list_filter = ("category_type", "is_active")
    search_fields = ("name", "slug")


@admin.register(Product)
class ProductAdmin(admin.ModelAdmin):
    list_display = ("name", "sku", "category", "price", "is_active", "updated_at")
    list_filter = ("is_active", "category__category_type")
    search_fields = ("name", "sku")
