from rest_framework.permissions import AllowAny, DjangoModelPermissions
from rest_framework.viewsets import ModelViewSet, ReadOnlyModelViewSet

from .models import Category, Product
from .serializers import (
    AdminCategorySerializer,
    AdminProductSerializer,
    PublicCategorySerializer,
    PublicProductSerializer,
)


class PublicCategoryViewSet(ReadOnlyModelViewSet):
    permission_classes = [AllowAny]
    serializer_class = PublicCategorySerializer
    queryset = Category.objects.filter(is_active=True)


class PublicProductViewSet(ReadOnlyModelViewSet):
    permission_classes = [AllowAny]
    serializer_class = PublicProductSerializer
    queryset = Product.objects.filter(is_active=True, category__is_active=True).select_related("category")


class AdminCategoryViewSet(ModelViewSet):
    permission_classes = [DjangoModelPermissions]
    serializer_class = AdminCategorySerializer
    queryset = Category.objects.all()


class AdminProductViewSet(ModelViewSet):
    permission_classes = [DjangoModelPermissions]
    serializer_class = AdminProductSerializer
    queryset = Product.objects.all().select_related("category")
