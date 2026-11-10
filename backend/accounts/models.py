from django.contrib.auth.models import AbstractUser


class User(AbstractUser):
    """Project user model; authorization is managed by Django groups/permissions."""

    class Meta:
        permissions = (("view_staff_reports", "Can view staff reports"),)
