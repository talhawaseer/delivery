from rest_framework.permissions import BasePermission


class IsAuthenticatedCartOwner(BasePermission):
    message = "An authenticated customer is required to access a cart."

    def has_permission(self, request, view):
        return bool(request.user and request.user.is_authenticated)
