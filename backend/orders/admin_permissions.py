from rest_framework.permissions import BasePermission


class AdminOrderPermission(BasePermission):
    message = "You do not have permission to manage orders."

    def has_permission(self, request, view):
        user = request.user
        if not user or not user.is_authenticated or not user.is_staff:
            return False
        if view.action in ("list", "retrieve"):
            return user.has_perm("orders.view_order")
        if view.action == "transition":
            return user.has_perm("orders.change_order") or user.has_perm("deliveries.change_delivery_status")
        if view.action == "assign_rider":
            return user.has_perm("deliveries.assign_rider")
        return False
