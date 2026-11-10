from drf_spectacular.utils import extend_schema
from rest_framework.generics import CreateAPIView
from rest_framework.permissions import DjangoModelPermissions
from rest_framework.viewsets import ReadOnlyModelViewSet

from .models import InventoryAdjustment, InventoryStock
from .permissions import CanManageInventory
from .serializers import InventoryAdjustmentSerializer, InventoryStockSerializer


class InventoryStockViewSet(ReadOnlyModelViewSet):
    permission_classes = [DjangoModelPermissions]
    serializer_class = InventoryStockSerializer
    queryset = InventoryStock.objects.select_related("product")


class InventoryAdjustmentViewSet(ReadOnlyModelViewSet):
    permission_classes = [DjangoModelPermissions]
    serializer_class = InventoryAdjustmentSerializer
    queryset = InventoryAdjustment.objects.select_related("product", "actor")


@extend_schema(
    request=InventoryAdjustmentSerializer,
    responses={201: InventoryAdjustmentSerializer},
)
class InventoryAdjustmentCreateView(CreateAPIView):
    permission_classes = [CanManageInventory]
    serializer_class = InventoryAdjustmentSerializer
