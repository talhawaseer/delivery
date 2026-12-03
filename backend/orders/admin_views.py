from datetime import date

from django.db.models import Prefetch
from rest_framework import status
from rest_framework.decorators import action
from rest_framework.exceptions import ValidationError
from rest_framework.response import Response
from rest_framework.viewsets import ReadOnlyModelViewSet
from drf_spectacular.utils import OpenApiParameter, OpenApiTypes, extend_schema

from deliveries.models import RiderAssignmentHistory

from .admin_permissions import AdminOrderPermission
from .admin_serializers import (
    AdminOrderDetailSerializer,
    AdminOrderListSerializer,
    OrderTransitionSerializer,
    RiderAssignmentSerializer,
    RiderAssignmentWriteSerializer,
)
from .models import Order, OrderStatusHistory
from .services import InvalidOrderStatusTransition, transition_order
from deliveries.services import assign_rider


class AdminOrderViewSet(ReadOnlyModelViewSet):
    permission_classes = (AdminOrderPermission,)
    lookup_field = "public_reference"

    def get_queryset(self):
        queryset = Order.objects.select_related("customer").prefetch_related(
            "items",
            Prefetch("status_history", queryset=OrderStatusHistory.objects.select_related("actor")),
            Prefetch("rider_assignment_history", queryset=RiderAssignmentHistory.objects.select_related("actor")),
            "rider_assignment",
        ).order_by("-created_at", "-id")
        params = self.request.query_params
        if params.get("status"):
            queryset = queryset.filter(status=params["status"])
        if params.get("search"):
            queryset = queryset.filter(public_reference__icontains=params["search"].strip())
        if params.get("payment_method"):
            queryset = queryset.filter(payment_method=params["payment_method"])
        if params.get("created_after"):
            queryset = queryset.filter(created_at__date__gte=self._parse_date(params["created_after"]))
        if params.get("created_before"):
            queryset = queryset.filter(created_at__date__lte=self._parse_date(params["created_before"]))
        return queryset

    @extend_schema(parameters=[
        OpenApiParameter("status", OpenApiTypes.STR, OpenApiParameter.QUERY, description="Filter by order status."),
        OpenApiParameter("search", OpenApiTypes.STR, OpenApiParameter.QUERY, description="Search public order references."),
        OpenApiParameter("payment_method", OpenApiTypes.STR, OpenApiParameter.QUERY, enum=("cod", "bank_transfer")),
        OpenApiParameter("created_after", OpenApiTypes.DATE, OpenApiParameter.QUERY, description="Include orders created on or after this date."),
        OpenApiParameter("created_before", OpenApiTypes.DATE, OpenApiParameter.QUERY, description="Include orders created on or before this date."),
    ])
    def list(self, request, *args, **kwargs):
        return super().list(request, *args, **kwargs)

    @staticmethod
    def _parse_date(value):
        try:
            return date.fromisoformat(value)
        except ValueError:
            raise ValidationError({"detail": f"Invalid date filter: {value}. Use YYYY-MM-DD."})

    def get_serializer_class(self):
        if self.action == "list":
            return AdminOrderListSerializer
        if self.action == "transition":
            return OrderTransitionSerializer
        if self.action == "assign_rider":
            return RiderAssignmentWriteSerializer
        return AdminOrderDetailSerializer

    @action(detail=True, methods=("post",), url_path="transition")
    def transition(self, request, *args, **kwargs):
        order = self.get_object()
        serializer = self.get_serializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            transition_order(
                order_id=order.pk,
                new_status=serializer.validated_data["new_status"],
                actor=request.user,
                reason=serializer.validated_data.get("reason", ""),
            )
        except InvalidOrderStatusTransition as exc:
            return Response({"error": {"code": "invalid_status_transition", "detail": str(exc)}}, status=status.HTTP_400_BAD_REQUEST)
        except PermissionError as exc:
            return Response({"error": {"code": "permission_denied", "detail": str(exc)}}, status=status.HTTP_403_FORBIDDEN)
        order.refresh_from_db()
        return Response(AdminOrderDetailSerializer(order, context={"request": request}).data)

    @action(detail=True, methods=("post",), url_path="assign-rider")
    def assign_rider(self, request, *args, **kwargs):
        order = self.get_object()
        serializer = self.get_serializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        assignment = assign_rider(order=order, actor=request.user, **serializer.validated_data)
        return Response(RiderAssignmentSerializer(assignment).data, status=status.HTTP_200_OK)
