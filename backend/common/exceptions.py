from rest_framework.views import exception_handler


def api_exception_handler(exc, context):
    response = exception_handler(exc, context)
    if response is None:
        return response

    data = response.data
    if isinstance(data, dict) and "detail" in data and len(data) == 1:
        detail = data["detail"]
        code = getattr(detail, "code", "request_error")
        response.data = {"error": {"code": code, "detail": detail}}
    else:
        response.data = {"error": {"code": "validation_error", "detail": data}}
    return response
