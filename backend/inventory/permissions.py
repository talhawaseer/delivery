from rest_framework.permissions import BasePermission


class CanManageInventory(BasePermission):
    message = "Inventory management requires the appropriate staff permissions."

    def has_permission(self, request, view):
        user = request.user
        return bool(
            user
            and user.is_authenticated
            and user.is_staff
            and user.has_perm("inventory.change_inventorystock")
            and user.has_perm("inventory.add_inventoryadjustment")
        )
