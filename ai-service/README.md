# CodeDNA AI Service

Planned stack: **Python 3.12 (`py -3.12`) + FastAPI + Pydantic + Google Gemini API (`google-genai`)**.

Stateless internal service called **only** by the Spring Boot backend over `/internal/ai/v1` with `X-Internal-API-Key`. Never connects directly to PostgreSQL or the browser.

## Folder Layout
- `app/api/` — Internal FastAPI route handlers.
- `app/core/` — Settings loaded from environment variables and internal API key guard.
- `app/schemas/` — Pydantic request/response validation models.
- `app/prompts/` — Versioned Gemini prompt templates.
- `app/services/` — Gemini client wrapper and output parsing helpers.
- `tests/` — Unit and contract tests.

