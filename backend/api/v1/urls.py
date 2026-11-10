from django.urls import path

from common.views import HealthCheckView

app_name = "api-v1"

urlpatterns = [
    path("health/", HealthCheckView.as_view(), name="health"),
]
