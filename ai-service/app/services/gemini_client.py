import asyncio
import json
import logging
from typing import TypeVar

from google import genai
from google.genai import types
from google.genai.errors import APIError
from pydantic import BaseModel, ValidationError

from app.core.config import Settings

logger = logging.getLogger("codedna.ai.gemini")

T = TypeVar("T", bound=BaseModel)


class GeminiUnavailableError(Exception):
    """Raised when Gemini is unconfigured, timed out, rate-limited, or unreachable."""


class GeminiOutputError(Exception):
    """Raised when Gemini returns empty or schema-invalid output."""


class GeminiClient:
    """Wrapper around the official google-genai SDK with structured JSON output and timeouts."""

    def __init__(self, settings: Settings) -> None:
        self._settings = settings

    async def generate_structured(
        self,
        *,
        system_instruction: str,
        prompt: str,
        response_schema: type[T],
    ) -> T:
        if not self._settings.gemini_api_key or not self._settings.gemini_api_key.strip():
            raise GeminiUnavailableError("Gemini API key is not configured.")

        def _invoke() -> str:
            client = genai.Client(api_key=self._settings.gemini_api_key)
            config = types.GenerateContentConfig(
                system_instruction=system_instruction,
                response_mime_type="application/json",
                response_schema=response_schema,
                max_output_tokens=self._settings.gemini_max_output_tokens,
                temperature=0.2,
            )
            response = client.models.generate_content(
                model=self._settings.gemini_model,
                contents=prompt,
                config=config,
            )
            return response.text or ""

        try:
            raw_text = await asyncio.wait_for(
                asyncio.to_thread(_invoke),
                timeout=self._settings.gemini_timeout_seconds,
            )
        except TimeoutError as exc:
            logger.warning("Gemini request timed out after %.1fs", self._settings.gemini_timeout_seconds)
            raise GeminiUnavailableError("Gemini AI request timed out. Please retry.") from exc
        except APIError as exc:
            code = getattr(exc, "code", None)
            if code == 429:
                logger.warning("Gemini quota or rate limit reached (429)")
                raise GeminiUnavailableError("Gemini AI quota temporarily exhausted. Please retry later.") from exc
            logger.warning("Gemini API error (status=%s)", code)
            raise GeminiUnavailableError("Gemini AI service is temporarily unavailable.") from exc
        except Exception as exc:
            logger.warning("Unexpected Gemini client failure: %s", type(exc).__name__)
            raise GeminiUnavailableError("Gemini AI service is temporarily unavailable.") from exc

        if not raw_text.strip():
            raise GeminiOutputError("Gemini returned an empty response.")

        try:
            parsed = json.loads(raw_text)
            return response_schema.model_validate(parsed)
        except (json.JSONDecodeError, ValidationError) as exc:
            logger.warning("Malformed Gemini structured output: %s", type(exc).__name__)
            raise GeminiOutputError("Gemini returned malformed structured output.") from exc

