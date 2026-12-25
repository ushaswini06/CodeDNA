import json
from types import SimpleNamespace
from unittest.mock import MagicMock, patch

import pytest
from fastapi.testclient import TestClient
from google.genai.errors import APIError

from app.core.config import Settings, get_settings
from app.main import app


def make_settings(**overrides) -> Settings:
    defaults = {
        "gemini_api_key": "test-gemini-key-not-real",
        "gemini_model": "gemini-2.5-flash",
        "ai_service_api_key": "test-internal-key",
        "gemini_timeout_seconds": 5.0,
        "gemini_max_output_tokens": 1200,
    }
    defaults.update(overrides)
    return Settings(**defaults)


@pytest.fixture
def client():
    settings = make_settings()
    app.dependency_overrides[get_settings] = lambda: settings
    with TestClient(app) as c:
        yield c
    app.dependency_overrides.clear()


HEADERS = {"X-Internal-API-Key": "test-internal-key"}


def _mock_genai_response(payload: dict | str):
    text = payload if isinstance(payload, str) else json.dumps(payload)
    mock_client = MagicMock()
    mock_client.models.generate_content.return_value = SimpleNamespace(text=text)
    return mock_client


def test_health_endpoint_does_not_expose_keys(client):
    res = client.get("/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "UP"
    assert body["gemini_configured"] is True
    assert "test-gemini-key" not in res.text


def test_auth_missing_or_invalid_key_returns_401(client):
    payload = {
        "question_title": "Two Sum",
        "question_description": "Find two numbers adding to target.",
        "language": "java",
        "current_code": "class Solution {}",
        "hint_level": 1,
    }
    assert client.post("/internal/ai/v1/hints", json=payload).status_code == 401
    assert (
        client.post(
            "/internal/ai/v1/hints",
            json=payload,
            headers={"X-Internal-API-Key": "wrong-key"},
        ).status_code
        == 401
    )


def test_auth_unconfigured_internal_key_returns_503():
    app.dependency_overrides[get_settings] = lambda: make_settings(ai_service_api_key="")
    try:
        with TestClient(app) as c:
            res = c.post(
                "/internal/ai/v1/hints",
                json={
                    "question_title": "Two Sum",
                    "question_description": "Desc",
                    "language": "java",
                    "hint_level": 1,
                },
                headers={"X-Internal-API-Key": "anything"},
            )
            assert res.status_code == 503
    finally:
        app.dependency_overrides.clear()


def test_missing_gemini_api_key_returns_503():
    app.dependency_overrides[get_settings] = lambda: make_settings(gemini_api_key="")
    try:
        with TestClient(app) as c:
            res = c.post(
                "/internal/ai/v1/hints",
                json={
                    "question_title": "Two Sum",
                    "question_description": "Desc",
                    "language": "java",
                    "hint_level": 1,
                },
                headers=HEADERS,
            )
            assert res.status_code == 503
    finally:
        app.dependency_overrides.clear()


def test_hints_endpoint_valid_response(client):
    mock_data = {
        "hint_level": 1,
        "title": "Think about fast lookups",
        "hint": "Can you remember numbers you have already visited in O(1) average time?",
        "focus_area": "Hashing",
        "next_step_question": "What value would you look up for each element x?",
    }
    with patch("app.services.gemini_client.genai.Client", return_value=_mock_genai_response(mock_data)):
        res = client.post(
            "/internal/ai/v1/hints",
            json={
                "question_title": "Two Sum",
                "question_description": "Find two indices summing to target.",
                "language": "python",
                "current_code": "def twoSum(nums, target): pass",
                "hint_level": 1,
            },
            headers=HEADERS,
        )
    assert res.status_code == 200
    assert res.json()["hint_level"] == 1
    assert res.json()["focus_area"] == "Hashing"


def test_code_review_endpoint_valid_response(client):
    mock_data = {
        "correctness_assessment": "Handles standard cases; watch duplicate indices.",
        "time_complexity": "O(n)",
        "space_complexity": "O(n)",
        "readability_score": 8,
        "strengths": ["Single-pass hash map lookup"],
        "edge_case_gaps": ["Empty input guard"],
        "improvement_suggestions": ["Add early return if len(nums) < 2"],
    }
    with patch("app.services.gemini_client.genai.Client", return_value=_mock_genai_response(mock_data)):
        res = client.post(
            "/internal/ai/v1/code-review",
            json={
                "question_title": "Two Sum",
                "question_description": "Find two indices summing to target.",
                "language": "python",
                "source_code": "def twoSum(nums, target):\n    seen = {}\n",
                "verdict": "ACCEPTED",
                "runtime_ms": 45,
            },
            headers=HEADERS,
        )
    assert res.status_code == 200
    assert res.json()["readability_score"] == 8
    assert res.json()["time_complexity"] == "O(n)"


def test_analyze_mistake_endpoint_valid_response(client):
    mock_data = {
        "mistake_code": "OFF_BY_ONE",
        "mistake_name": "Off-by-one loop bound",
        "explanation": "Loop stops at len(nums) - 1, skipping the final element.",
        "evidence": "range(len(nums) - 1) in submitted code with WRONG_ANSWER verdict.",
        "confidence_score": 0.85,
        "remediation_tip": "Iterate over range(len(nums)) when checking every index.",
    }
    with patch("app.services.gemini_client.genai.Client", return_value=_mock_genai_response(mock_data)):
        res = client.post(
            "/internal/ai/v1/analyze-mistake",
            json={
                "question_title": "Two Sum",
                "question_description": "Find two indices summing to target.",
                "topic_slugs": ["arrays-hashing"],
                "language": "python",
                "source_code": "for i in range(len(nums) - 1): pass",
                "verdict": "WRONG_ANSWER",
                "passed_tests": 1,
                "total_tests": 5,
            },
            headers=HEADERS,
        )
    assert res.status_code == 200
    body = res.json()
    assert body["mistake_code"] == "OFF_BY_ONE"
    assert "single submission" in body["single_attempt_disclaimer"].lower()


def test_recommendations_endpoint_valid_response(client):
    mock_data = {
        "summary": "Focus on Two Pointers edge cases next.",
        "recommendations": [
            {
                "topic_slug": "two-pointers",
                "target_difficulty": "MEDIUM",
                "priority": 1,
                "reason": "2 occurrences of OFF_BY_ONE observed.",
                "suggested_focus": "Loop termination conditions (left < right vs left <= right).",
            }
        ],
    }
    with patch("app.services.gemini_client.genai.Client", return_value=_mock_genai_response(mock_data)):
        res = client.post(
            "/internal/ai/v1/recommendations",
            json={
                "target_level": "INTERN_NEW_GRAD",
                "preferred_language": "java",
                "topic_mastery": [
                    {
                        "topic_slug": "two-pointers",
                        "topic_name": "Two Pointers",
                        "solved_count": 1,
                        "total_questions": 4,
                    }
                ],
                "mistake_patterns": [
                    {
                        "mistake_code": "OFF_BY_ONE",
                        "topic_slug": "two-pointers",
                        "occurrence_count": 2,
                        "distinct_questions_count": 2,
                        "status": "EMERGING",
                    }
                ],
            },
            headers=HEADERS,
        )
    assert res.status_code == 200
    assert len(res.json()["recommendations"]) == 1


def test_malformed_gemini_response_returns_502(client):
    with patch(
        "app.services.gemini_client.genai.Client",
        return_value=_mock_genai_response("{not valid json"),
    ):
        res = client.post(
            "/internal/ai/v1/hints",
            json={
                "question_title": "Two Sum",
                "question_description": "Desc",
                "language": "java",
                "hint_level": 1,
            },
            headers=HEADERS,
        )
    assert res.status_code == 502


def test_gemini_timeout_returns_503(client):
    async def raise_timeout(*args, **kwargs):
        raise TimeoutError("timed out")

    with patch("app.services.gemini_client.asyncio.wait_for", side_effect=raise_timeout):
        res = client.post(
            "/internal/ai/v1/hints",
            json={
                "question_title": "Two Sum",
                "question_description": "Desc",
                "language": "java",
                "hint_level": 2,
            },
            headers=HEADERS,
        )
    assert res.status_code == 503


def test_gemini_quota_exhaustion_returns_503(client):
    mock_client = MagicMock()
    mock_client.models.generate_content.side_effect = APIError(429, {"error": {"message": "Quota exceeded"}})
    with patch("app.services.gemini_client.genai.Client", return_value=mock_client):
        res = client.post(
            "/internal/ai/v1/code-review",
            json={
                "question_title": "Two Sum",
                "question_description": "Desc",
                "language": "java",
                "source_code": "class Solution {}",
            },
            headers=HEADERS,
        )
    assert res.status_code == 503
    assert "quota" in res.json()["detail"].lower()


def test_invalid_payloads_return_422(client):
    # Invalid hint level
    res1 = client.post(
        "/internal/ai/v1/hints",
        json={
            "question_title": "Two Sum",
            "question_description": "Desc",
            "language": "java",
            "hint_level": 5,
        },
        headers=HEADERS,
    )
    assert res1.status_code == 422

    # Oversized source code (> 65536 chars)
    res2 = client.post(
        "/internal/ai/v1/code-review",
        json={
            "question_title": "Two Sum",
            "question_description": "Desc",
            "language": "java",
            "source_code": "x" * 70000,
        },
        headers=HEADERS,
    )
    assert res2.status_code == 422


def test_simulate_run_endpoint_valid_response(client):
    mock_data = {
        "simulated": False,
        "disclaimer": "ignored",
        "overall_status": "ACCEPTED",
        "passed_tests": 1,
        "total_tests": 1,
        "estimated_time_complexity": "O(n)",
        "estimated_space_complexity": "O(n)",
        "compile_or_syntax_issues": None,
        "explanation": "Simulated dry-run traces a hash map lookup returning [0, 1].",
        "debugging_notes": [],
        "suggested_fix": None,
        "sample_results": [
            {
                "test_order": 1,
                "status": "PASSED",
                "input": "nums = [2,7,11,15], target = 9",
                "expected_output": "[0, 1]",
                "simulated_output": "[0, 1]",
                "explanation": "2 + 7 == 9 at indices 0 and 1.",
            }
        ],
    }
    with patch("app.services.gemini_client.genai.Client", return_value=_mock_genai_response(mock_data)):
        res = client.post(
            "/internal/ai/v1/simulate-run",
            json={
                "question_title": "Two Sum",
                "question_description": "Find two indices summing to target.",
                "language": "c",
                "source_code": "int* twoSum(int* nums, int numsSize, int target, int* returnSize) { return 0; }",
                "sample_cases": [
                    {
                        "test_order": 1,
                        "input_data": "nums = [2,7,11,15], target = 9",
                        "expected_output": "[0, 1]",
                    }
                ],
            },
            headers=HEADERS,
        )
    assert res.status_code == 200
    body = res.json()
    assert body["simulated"] is True
    assert "simulated" in body["disclaimer"].lower()
    assert body["overall_status"] == "ACCEPTED"
    assert len(body["sample_results"]) == 1


def test_simulate_run_requires_internal_api_key(client):
    res = client.post(
        "/internal/ai/v1/simulate-run",
        json={
            "question_title": "Two Sum",
            "question_description": "Desc",
            "language": "cpp",
            "source_code": "int main() { return 0; }",
        },
    )
    assert res.status_code == 401

