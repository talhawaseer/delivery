from django.conf import settings
from django.core.validators import RegexValidator
from django.db import models

from common.models import TimeStampedModel

phone_validator = RegexValidator(
    regex=r"^[0-9+()\-\s]{7,30}$",
    message="Enter a valid rider contact number.",
)


class RiderAssignment(TimeStampedModel):
    order = models.OneToOneField("orders.Order", on_delete=models.CASCADE, related_name="rider_assignment")
    rider_name = models.CharField(max_length=120)
    rider_phone = models.CharField(max_length=30, validators=[phone_validator])
    assigned_by = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="rider_assignments",
    )
    assigned_at = models.DateTimeField(auto_now=True)

    class Meta:
        permissions = (
            ("assign_rider", "Can assign rider details"),
            ("change_delivery_status", "Can change delivery status"),
        )


class RiderAssignmentHistory(models.Model):
    order = models.ForeignKey("orders.Order", on_delete=models.CASCADE, related_name="rider_assignment_history")
    rider_name = models.CharField(max_length=120)
    rider_phone = models.CharField(max_length=30, validators=[phone_validator])
    actor = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="rider_assignment_changes",
    )
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ("-created_at", "-id")
        indexes = [models.Index(fields=("order", "-created_at"))]
