from drf_spectacular.utils import extend_schema
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from deliveries.models import DeliveryFeeRule, DeliverySlot, DeliveryZone
from deliveries.settings_serializers import DeliveryFeeRuleSerializer, DeliverySlotSerializer, DeliveryZoneSerializer
from .models import PlatformSettings
from .settings_serializers import PlatformSettingsSerializer


class ManagePlatformSettingsPermission(permissions.BasePermission):
    def has_permission(self, request, view):
        return bool(request.user.is_authenticated and request.user.is_staff and request.user.has_perm("common.manage_platformsettings"))


class PlatformSettingsView(APIView):
    permission_classes = [ManagePlatformSettingsPermission]

    @extend_schema(responses=PlatformSettingsSerializer)
    def get(self, request):
        settings, _ = PlatformSettings.objects.get_or_create(pk=1)
        return Response(PlatformSettingsSerializer(settings).data)

    @extend_schema(request=PlatformSettingsSerializer, responses=PlatformSettingsSerializer)
    def patch(self, request):
        settings, _ = PlatformSettings.objects.get_or_create(pk=1)
        serializer = PlatformSettingsSerializer(settings, data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        serializer.save()
        return Response(serializer.data)


class DeliveryZoneView(APIView):
    permission_classes = [ManagePlatformSettingsPermission]

    def get_permissions(self):
        return [permissions.AllowAny()] if self.request.method == "GET" else [ManagePlatformSettingsPermission()]

    def get(self, request):
        queryset = DeliveryZone.objects.prefetch_related("fee_rules")
        return Response(DeliveryZoneSerializer(queryset, many=True).data)

    @extend_schema(request=DeliveryZoneSerializer, responses=DeliveryZoneSerializer)
    def post(self, request):
        serializer = DeliveryZoneSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        instance = serializer.save()
        return Response(DeliveryZoneSerializer(instance).data, status=status.HTTP_201_CREATED)


class DeliveryFeeRuleView(APIView):
    permission_classes = [ManagePlatformSettingsPermission]

    @extend_schema(request=DeliveryFeeRuleSerializer, responses=DeliveryFeeRuleSerializer)
    def post(self, request):
        serializer = DeliveryFeeRuleSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        instance = serializer.save()
        return Response(DeliveryFeeRuleSerializer(instance).data, status=status.HTTP_201_CREATED)


class DeliverySlotView(APIView):
    permission_classes = [ManagePlatformSettingsPermission]

    def get_permissions(self):
        return [permissions.AllowAny()] if self.request.method == "GET" else [ManagePlatformSettingsPermission()]

    def get(self, request):
        return Response(DeliverySlotSerializer(DeliverySlot.objects.filter(is_active=True), many=True).data)

    @extend_schema(request=DeliverySlotSerializer, responses=DeliverySlotSerializer)
    def post(self, request):
        serializer = DeliverySlotSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        instance = serializer.save()
        return Response(DeliverySlotSerializer(instance).data, status=status.HTTP_201_CREATED)
