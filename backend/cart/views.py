from drf_spectacular.utils import extend_schema, extend_schema_view
from rest_framework import status
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import Cart, CartItem
from .permissions import IsAuthenticatedCartOwner
from .serializers import CartItemValidationSerializer, CartItemWriteSerializer, CartMergeSerializer, CartSerializer
from .services import CartMergeConflictError, InsufficientCartStockError, ProductUnavailableError, validate_cart_item


class CartDetailView(APIView):
    permission_classes = [IsAuthenticatedCartOwner]

    @extend_schema(responses=CartSerializer)
    def get(self, request):
        cart, _ = Cart.objects.get_or_create(customer=request.user)
        return Response(CartSerializer(cart).data)

    @extend_schema(responses={204: None})
    def delete(self, request):
        cart, _ = Cart.objects.get_or_create(customer=request.user)
        cart.items.all().delete()
        return Response(status=status.HTTP_204_NO_CONTENT)


class CartItemCreateView(APIView):
    permission_classes = [IsAuthenticatedCartOwner]

    @extend_schema(request=CartItemWriteSerializer, responses={201: CartSerializer})
    def post(self, request):
        serializer = CartItemWriteSerializer(data=request.data, context={"request": request})
        serializer.is_valid(raise_exception=True)
        serializer.save()
        cart = Cart.objects.prefetch_related("items__product").get(customer=request.user)
        return Response(CartSerializer(cart).data, status=status.HTTP_201_CREATED)


class CartItemValidationView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(request=CartItemValidationSerializer, responses={200: dict})
    def post(self, request):
        serializer = CartItemValidationSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            product = validate_cart_item(**serializer.validated_data)
        except (ProductUnavailableError, InsufficientCartStockError) as exc:
            return Response({"error": {"code": "cart_item_unavailable", "detail": str(exc)}}, status=status.HTTP_400_BAD_REQUEST)
        return Response({"valid": True, "product_id": product.pk, "price": product.price})


@extend_schema_view(
    patch=extend_schema(request=CartItemWriteSerializer, responses=CartSerializer),
    delete=extend_schema(responses={204: None}),
)
class CartItemDetailView(APIView):
    permission_classes = [IsAuthenticatedCartOwner]

    def patch(self, request, item_id):
        item = CartItem.objects.filter(pk=item_id, cart__customer=request.user).first()
        if item is None:
            return Response({"error": {"code": "not_found", "detail": "Cart item not found."}}, status=404)
        payload = {"product_id": item.product_id, "quantity": request.data.get("quantity")}
        serializer = CartItemWriteSerializer(data=payload, context={"request": request})
        serializer.is_valid(raise_exception=True)
        serializer.save()
        cart = Cart.objects.prefetch_related("items__product").get(customer=request.user)
        return Response(CartSerializer(cart).data)

    def delete(self, request, item_id):
        deleted, _ = CartItem.objects.filter(pk=item_id, cart__customer=request.user).delete()
        if not deleted:
            return Response({"error": {"code": "not_found", "detail": "Cart item not found."}}, status=404)
        return Response(status=status.HTTP_204_NO_CONTENT)


class CartMergeView(APIView):
    permission_classes = [IsAuthenticatedCartOwner]

    @extend_schema(request=CartMergeSerializer, responses={200: CartSerializer, 409: dict})
    def post(self, request):
        serializer = CartMergeSerializer(data=request.data, context={"request": request})
        serializer.is_valid(raise_exception=True)
        try:
            cart = serializer.save()
        except CartMergeConflictError as exc:
            return Response(
                {"error": {"code": "cart_merge_conflict", "detail": "Review the guest cart conflicts.", "conflicts": exc.conflicts}},
                status=status.HTTP_409_CONFLICT,
            )
        cart = Cart.objects.prefetch_related("items__product").get(pk=cart.pk)
        return Response(CartSerializer(cart).data)
