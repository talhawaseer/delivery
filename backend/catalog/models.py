from decimal import Decimal

from django.core.exceptions import ValidationError
from django.core.validators import MinValueValidator
from django.db import models

from common.models import TimeStampedModel

PHASE_ONE_CATEGORY_TYPES = ("grocery", "food")


class Category(TimeStampedModel):
    class CategoryType(models.TextChoices):
        GROCERY = "grocery", "Groceries"
        FOOD = "food", "Food"

    name = models.CharField(max_length=120)
    slug = models.SlugField(max_length=140, unique=True)
    category_type = models.CharField(max_length=20, choices=CategoryType.choices)
    is_active = models.BooleanField(default=True)

    class Meta:
        ordering = ("name",)
        constraints = [
            models.CheckConstraint(
                condition=models.Q(category_type__in=PHASE_ONE_CATEGORY_TYPES),
                name="category_type_phase_one_allowed",
            ),
        ]

    def __str__(self):
        return self.name


class Product(TimeStampedModel):
    category = models.ForeignKey(Category, on_delete=models.PROTECT, related_name="products")
    name = models.CharField(max_length=180)
    sku = models.CharField(max_length=80, unique=True)
    description = models.TextField(blank=True)
    price = models.DecimalField(
        max_digits=12,
        decimal_places=2,
        validators=[MinValueValidator(Decimal("0.00"))],
    )
    is_active = models.BooleanField(default=True)
    image_url = models.URLField(max_length=500, blank=True)

    class Meta:
        ordering = ("name",)
        indexes = [
            models.Index(fields=("category", "is_active")),
            models.Index(fields=("is_active", "name")),
        ]
        constraints = [
            models.CheckConstraint(condition=models.Q(price__gte=0), name="product_price_non_negative"),
        ]

    def clean(self):
        super().clean()
        if self.is_active and self.category_id and not self.category.is_active:
            raise ValidationError({"category": "An active product must belong to an active category."})

    def save(self, *args, **kwargs):
        self.full_clean()
        return super().save(*args, **kwargs)

    def __str__(self):
        return f"{self.name} ({self.sku})"
