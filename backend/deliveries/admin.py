from django.contrib import admin

from .models import DeliveryFeeRule, DeliverySlot, DeliveryZone


@admin.register(DeliveryZone)
class DeliveryZoneAdmin(admin.ModelAdmin):
    list_display = ("name", "code", "is_active")
    list_filter = ("is_active",)


@admin.register(DeliveryFeeRule)
class DeliveryFeeRuleAdmin(admin.ModelAdmin):
    list_display = ("zone", "category_type", "fee")
    list_filter = ("category_type", "zone")


@admin.register(DeliverySlot)
class DeliverySlotAdmin(admin.ModelAdmin):
    list_display = ("delivery_date", "starts_at", "ends_at", "is_active")
    list_filter = ("is_active", "delivery_date")
