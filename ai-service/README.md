# CodeDNA AI Service

Stateless internal **Python 3.12 + FastAPI + Google Gemini (`google-genai`)** service for CodeDNA.

* Called **only** by the Spring Boot backend over `/internal/ai/v1/*` with `X-Internal-API-Key`.
* Never connects directly to PostgreSQL or the React browser client.
* Never executes user-submitted code (execution happens exclusively in Judge0).

---

## 1. Installation

```powershell
cd C:\Users\ushas\CodeDNA\ai-service
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade pip
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

---

## 2. Environment Variables

Configure these in your local environment (never commit `.env` or real keys):

| Variable | Required | Default | Description |
| :--- | :--- | :--- | :--- |
| `AI_SERVICE_API_KEY` | Yes | `""` | Shared secret expected in `X-Internal-API-Key` header from Spring Boot |
| `GEMINI_API_KEY` | Yes (live AI) | `""` | Google Gemini API key (kept strictly inside `ai-service`) |
| `GEMINI_MODEL` | No | `gemini-2.5-flash` | Gemini model ID |
| `GEMINI_TIMEOUT_SECONDS` | No | `20.0` | Timeout per Gemini request |
| `GEMINI_MAX_OUTPUT_TOKENS` | No | `1200` | Maximum tokens per structured response |

---

## 3. Running FastAPI

```powershell
cd C:\Users\ushas\CodeDNA\ai-service
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

Health check:
```text
GET http://127.0.0.1:8000/health
-> 200 OK { "service": "codedna-ai-service", "status": "UP", "gemini_configured": true, "model": "gemini-2.5-flash" }
```

---

## 4. Running Tests

All automated tests mock `google.genai.Client` and do not require a live Gemini API key:

```powershell
cd C:\Users\ushas\CodeDNA\ai-service
.\.venv\Scripts\python.exe -m pytest -v
```

---

## 5. Internal API Endpoints

All `/internal/ai/v1/*` endpoints require header `X-Internal-API-Key: <AI_SERVICE_API_KEY>`.

### `POST /internal/ai/v1/hints`
Progressive hints (`hint_level`: `1` conceptual nudge, `2` approach guidance, `3` targeted pseudocode/edge cases).

```json
{
  "question_title": "Two Sum",
  "question_description": "Find two indices summing to target.",
  "language": "python",
  "current_code": "def twoSum(nums, target): pass",
  "hint_level": 1,
  "previous_hints": []
}
```

### `POST /internal/ai/v1/code-review`
Analyzes correctness, time/space complexity, readability (`1-10`), strengths, edge-case gaps, and improvements.

```json
{
  "question_title": "Two Sum",
  "question_description": "Find two indices summing to target.",
  "language": "python",
  "source_code": "def twoSum(nums, target): ...",
  "verdict": "ACCEPTED",
  "runtime_ms": 42,
  "memory_kb": 16000
}
```

### `POST /internal/ai/v1/analyze-mistake`
Classifies a single submission into canonical mistake codes (`OFF_BY_ONE`, `EDGE_CASE_EMPTY`, `NULL_OR_BOUNDS_ERROR`, `TIME_COMPLEXITY_SUBOPTIMAL`, `WRONG_DATA_STRUCTURE`, `LOGIC_ERROR`, `COMPILATION_OR_SYNTAX`, `RUNTIME_EXCEPTION`, `NONE`) with single-submission evidence.

### `POST /internal/ai/v1/recommendations`
Generates up to 5 prioritized practice recommendations from `topic_mastery` and `mistake_patterns` summaries.
