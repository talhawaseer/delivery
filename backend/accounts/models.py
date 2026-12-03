from django.contrib.auth.models import AbstractUser
from django.db import models
from django.db.models.functions import Lower


class User(AbstractUser):
    """Project user model; authorization is managed by Django groups/permissions."""

    class Meta:
        permissions = (("view_staff_reports", "Can view staff reports"),)
        constraints = [
            models.UniqueConstraint(
                Lower("email"),
                condition=~models.Q(email=""),
                name="accounts_unique_nonempty_email_ci",
            )
        ]
