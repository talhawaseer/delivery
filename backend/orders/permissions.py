from rest_framework.permissions import BasePermission


class CanViewOrder(BasePermission):
    message = "You do not have permission to view this order."

    def has_permission(self, request, view):
        if not request.user or not request.user.is_authenticated:
            return False
        if request.user.is_staff:
            return request.user.has_perm("orders.view_order")
        return True

    def has_object_permission(self, request, view, obj):
        if request.user.is_staff:
            return request.user.has_perm("orders.view_order")
        return obj.customer_id == request.user.pk
