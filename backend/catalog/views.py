from django.db.models import Q
from drf_spectacular.utils import OpenApiParameter, OpenApiTypes, extend_schema
from rest_framework.exceptions import ValidationError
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

    @extend_schema(
        parameters=[
            OpenApiParameter("search", OpenApiTypes.STR, OpenApiParameter.QUERY, description="Case-insensitive search over name, SKU, description and category name."),
            OpenApiParameter("category", OpenApiTypes.STR, OpenApiParameter.QUERY, description="Exact category slug, case-insensitive."),
        ]
    )
    def list(self, request, *args, **kwargs):
        return super().list(request, *args, **kwargs)

    def get_queryset(self):
        queryset = super().get_queryset().order_by("name", "id")
        search = self.request.query_params.get("search", "").strip()
        if len(search) > 100:
            raise ValidationError({"search": "Search text must be 100 characters or fewer."})
        if search:
            queryset = queryset.filter(
                Q(name__icontains=search)
                | Q(sku__icontains=search)
                | Q(description__icontains=search)
                | Q(category__name__icontains=search)
            ).distinct()
        category = self.request.query_params.get("category", "").strip()
        if category:
            queryset = queryset.filter(category__slug__iexact=category)
        return queryset


class AdminCategoryViewSet(ModelViewSet):
    permission_classes = [DjangoModelPermissions]
    serializer_class = AdminCategorySerializer
    queryset = Category.objects.all()


class AdminProductViewSet(ModelViewSet):
    permission_classes = [DjangoModelPermissions]
    serializer_class = AdminProductSerializer
    queryset = Product.objects.all().select_related("category")
