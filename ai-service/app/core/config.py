from functools import lru_cache
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Configuration loaded exclusively from environment variables."""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    gemini_api_key: str = ""
    gemini_model: str = "gemini-2.5-flash"
    ai_service_api_key: str = ""
    gemini_timeout_seconds: float = 20.0
    gemini_max_output_tokens: int = 1200
    max_source_code_chars: int = 65536
    max_text_chars: int = 8000


@lru_cache(maxsize=1)
def get_settings() -> Settings:
    return Settings()

