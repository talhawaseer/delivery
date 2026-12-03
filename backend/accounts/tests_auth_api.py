from datetime import timedelta

from django.conf import settings
from django.contrib.auth import get_user_model
from django.contrib.sessions.models import Session
from django.test import override_settings
from django.utils import timezone
from django.urls import reverse
from rest_framework.test import APIClient, APITestCase
from rest_framework.throttling import ScopedRateThrottle

from cart.models import Cart


TEST_REST_FRAMEWORK = {
    **settings.REST_FRAMEWORK,
    "DEFAULT_THROTTLE_RATES": {
        "customer_login": "100/minute",
        "customer_registration": "100/hour",
    },
}


@override_settings(REST_FRAMEWORK=TEST_REST_FRAMEWORK)
class CustomerAuthenticationApiTests(APITestCase):
    def setUp(self):
        ScopedRateThrottle.cache.clear()
        self.client = APIClient(enforce_csrf_checks=True)
        self.csrf_url = reverse("api-v1:auth-csrf")
        self.register_url = reverse("api-v1:auth-register")
        self.login_url = reverse("api-v1:auth-login")
        self.session_url = reverse("api-v1:auth-session")
        self.logout_url = reverse("api-v1:auth-logout")

    def csrf_headers(self):
        response = self.client.get(self.csrf_url)
        self.assertEqual(response.status_code, 200)
        token = self.client.cookies[settings.CSRF_COOKIE_NAME].value
        return {"HTTP_X_CSRFTOKEN": token, "HTTP_ORIGIN": "http://testserver"}

    def register(self, email="customer@example.test", password="Long-Synthetic-Passphrase-2026!", **extra):
        headers = self.csrf_headers()
        return self.client.post(
            self.register_url,
            {"email": email, "password": password, **extra},
            format="json",
            **headers,
        )

    def login_customer(self, email="customer@example.test", password="Long-Synthetic-Passphrase-2026!"):
        headers = self.csrf_headers()
        return self.client.post(
            self.login_url,
            {"email": email, "password": password},
            format="json",
            **headers,
        )

    def test_registration_hashes_password_and_never_creates_staff(self):
        response = self.register(is_staff=True, is_superuser=True, username="attacker-selected")

        self.assertEqual(response.status_code, 201)
        user = get_user_model().objects.get(email="customer@example.test")
        self.assertNotEqual(user.password, "Long-Synthetic-Passphrase-2026!")
        self.assertTrue(user.check_password("Long-Synthetic-Passphrase-2026!"))
        self.assertFalse(user.is_staff)
        self.assertFalse(user.is_superuser)
        self.assertEqual(user.username.startswith("customer-"), True)
        self.assertNotIn("password", response.data)

    def test_duplicate_registration_is_rejected_case_insensitively(self):
        self.assertEqual(self.register().status_code, 201)

        response = self.register(email="CUSTOMER@example.test")

        self.assertEqual(response.status_code, 400)
        self.assertEqual(response.data["error"]["code"], "validation_error")

    def test_registration_applies_django_password_validation(self):
        response = self.register(password="123")

        self.assertEqual(response.status_code, 400)
        self.assertIn("password", response.data["error"]["detail"])
        self.assertFalse(get_user_model().objects.filter(email="customer@example.test").exists())

    def test_registration_requires_csrf(self):
        response = self.client.post(
            self.register_url,
            {"email": "customer@example.test", "password": "Long-Synthetic-Passphrase-2026!"},
            format="json",
        )

        self.assertEqual(response.status_code, 403)
        self.assertEqual(response.data["error"]["code"], "csrf_failed")

    def test_login_rejects_mismatched_csrf_token(self):
        self.client.get(self.csrf_url)

        response = self.client.post(
            self.login_url,
            {"email": "nobody@example.test", "password": "synthetic"},
            format="json",
            HTTP_X_CSRFTOKEN="not-the-cookie-token",
            HTTP_ORIGIN="http://testserver",
        )

        self.assertEqual(response.status_code, 403)
        self.assertEqual(response.data["error"]["code"], "csrf_failed")

    def test_login_sets_persistent_session_cookie_and_restores_session(self):
        self.assertEqual(self.register().status_code, 201)
        pre_login_session = self.client.session
        pre_login_session["pre_auth_value"] = "synthetic"
        pre_login_session.save()
        old_session_key = pre_login_session.session_key

        response = self.login_customer()

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["email"], "customer@example.test")
        self.assertIn(settings.SESSION_COOKIE_NAME, self.client.cookies)
        self.assertTrue(self.client.cookies[settings.SESSION_COOKIE_NAME]["httponly"])
        self.assertNotEqual(self.client.cookies[settings.SESSION_COOKIE_NAME].value, old_session_key)
        self.assertEqual(self.client.get(self.session_url).data["authenticated"], True)

        restored_client = APIClient(enforce_csrf_checks=True)
        for name, morsel in self.client.cookies.items():
            restored_client.cookies[name] = morsel.value
        restored = restored_client.get(self.session_url)
        self.assertEqual(restored.status_code, 200)
        self.assertEqual(restored.data["user"]["email"], "customer@example.test")

    @override_settings(SESSION_COOKIE_SECURE=True, CSRF_COOKIE_SECURE=True)
    def test_secure_cookie_attributes_when_https_settings_are_enabled(self):
        self.assertEqual(self.register().status_code, 201)

        response = self.login_customer()

        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.cookies[settings.SESSION_COOKIE_NAME]["secure"])
        self.assertTrue(response.cookies[settings.SESSION_COOKIE_NAME]["httponly"])
        self.assertEqual(response.cookies[settings.SESSION_COOKIE_NAME]["samesite"], "Lax")
        self.assertTrue(response.cookies[settings.CSRF_COOKIE_NAME]["secure"])

    def test_invalid_password_returns_generic_error_and_creates_no_session(self):
        self.assertEqual(self.register().status_code, 201)

        response = self.login_customer(password="incorrect-synthetic-password")

        self.assertEqual(response.status_code, 401)
        self.assertEqual(response.data["error"]["code"], "invalid_credentials")
        self.assertNotIn(settings.SESSION_COOKIE_NAME, self.client.cookies)
        self.assertNotIn("customer@example.test", str(response.data))

    def test_staff_account_cannot_use_customer_login_endpoint(self):
        get_user_model().objects.create_user(
            username="synthetic-staff",
            email="staff@example.test",
            password="Long-Synthetic-Passphrase-2026!",
            is_staff=True,
        )

        response = self.login_customer("staff@example.test")

        self.assertEqual(response.status_code, 401)
        self.assertEqual(response.data["error"]["code"], "invalid_credentials")

    def test_logout_requires_csrf_and_invalidates_session(self):
        self.assertEqual(self.register().status_code, 201)
        self.assertEqual(self.login_customer().status_code, 200)

        csrf = self.client.cookies[settings.CSRF_COOKIE_NAME].value
        denied = self.client.post(self.logout_url, {}, format="json")
        self.assertEqual(denied.status_code, 403)
        self.assertEqual(denied.data["error"]["code"], "permission_denied")

        response = self.client.post(
            self.logout_url,
            {},
            format="json",
            HTTP_X_CSRFTOKEN=csrf,
            HTTP_ORIGIN="http://testserver",
        )

        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.data["logged_out"])
        self.assertFalse(self.client.get(self.session_url).data["authenticated"])

    def test_expired_database_session_is_unauthenticated(self):
        self.assertEqual(self.register().status_code, 201)
        self.assertEqual(self.login_customer().status_code, 200)
        session_key = self.client.cookies[settings.SESSION_COOKIE_NAME].value
        session = Session.objects.get(session_key=session_key)
        session.expire_date = timezone.now() - timedelta(seconds=1)
        session.save(update_fields=["expire_date"])

        response = self.client.get(self.session_url)

        self.assertEqual(response.status_code, 200)
        self.assertFalse(response.data["authenticated"])

    def test_authenticated_customer_cannot_read_another_customers_cart(self):
        self.assertEqual(self.register().status_code, 201)
        self.assertEqual(self.login_customer().status_code, 200)
        other = get_user_model().objects.create_user(username="other-customer", password="synthetic-pass")
        other_cart = Cart.objects.create(customer=other)

        response = self.client.get(reverse("api-v1:cart-detail"))

        self.assertEqual(response.status_code, 200)
        self.assertNotEqual(response.data["id"], other_cart.id)
        self.assertNotIn("customer", response.data)


class CustomerAuthenticationThrottleTests(APITestCase):
    def test_login_is_rate_limited_by_scoped_anonymous_throttle(self):
        ScopedRateThrottle.cache.clear()
        client = APIClient(enforce_csrf_checks=True)
        csrf_url = reverse("api-v1:auth-csrf")
        login_url = reverse("api-v1:auth-login")
        response = None
        for expected in (*([401] * 5), 429):
            client.get(csrf_url)
            token = client.cookies[settings.CSRF_COOKIE_NAME].value
            response = client.post(
                login_url,
                {"email": "nobody@example.test", "password": "synthetic"},
                format="json",
                HTTP_X_CSRFTOKEN=token,
                HTTP_ORIGIN="http://testserver",
            )
            self.assertEqual(response.status_code, expected)
        self.assertEqual(response.data["error"]["code"], "throttled")

    def test_registration_is_rate_limited(self):
        ScopedRateThrottle.cache.clear()
        client = APIClient(enforce_csrf_checks=True)
        csrf_url = reverse("api-v1:auth-csrf")
        register_url = reverse("api-v1:auth-register")
        for index in range(4):
            client.get(csrf_url)
            token = client.cookies[settings.CSRF_COOKIE_NAME].value
            response = client.post(
                register_url,
                {
                    "email": f"customer-{index}@example.test",
                    "password": "Long-Synthetic-Passphrase-2026!",
                },
                format="json",
                HTTP_X_CSRFTOKEN=token,
                HTTP_ORIGIN="http://testserver",
            )
            self.assertEqual(response.status_code, 201 if index < 3 else 429)
        self.assertEqual(response.data["error"]["code"], "throttled")
