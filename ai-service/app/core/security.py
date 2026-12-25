import secrets
from fastapi import Depends, Header, HTTPException, status
from app.core.config import Settings, get_settings


def verify_internal_api_key(
    x_internal_api_key: str | None = Header(default=None, alias="X-Internal-API-Key"),
    settings: Settings = Depends(get_settings),
) -> None:
    """Enforces shared-secret internal authentication for Spring Boot -> FastAPI calls."""
    if not settings.ai_service_api_key:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Internal AI service authentication key is not configured.",
        )

    if not x_internal_api_key or not secrets.compare_digest(
        x_internal_api_key, settings.ai_service_api_key
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing X-Internal-API-Key.",
        )

