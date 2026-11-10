from rest_framework.viewsets import ReadOnlyModelViewSet
from drf_spectacular.utils import OpenApiParameter, OpenApiTypes, extend_schema, extend_schema_view

from .models import Order
from .permissions import CanViewOrder
from .serializers import OrderReadSerializer


@extend_schema_view(
    retrieve=extend_schema(
        parameters=[OpenApiParameter("public_reference", OpenApiTypes.STR, OpenApiParameter.PATH)]
    )
)
class OrderViewSet(ReadOnlyModelViewSet):
    serializer_class = OrderReadSerializer
    permission_classes = (CanViewOrder,)
    lookup_field = "public_reference"

    def get_queryset(self):
        queryset = Order.objects.prefetch_related("items")
        if self.request.user.is_staff and self.request.user.has_perm("orders.view_order"):
            return queryset
        return queryset.filter(customer=self.request.user)
