from django.contrib.auth import get_user_model
from django.test import TestCase


class UserModelTests(TestCase):
    def test_user_password_is_hashed(self):
        user = get_user_model().objects.create_user(username="demo", password="safe-password-123")
        self.assertNotEqual(user.password, "safe-password-123")
        self.assertTrue(user.check_password("safe-password-123"))
