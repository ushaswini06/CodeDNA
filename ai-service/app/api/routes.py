from fastapi import APIRouter, Depends, HTTPException, status

from app.core.config import Settings, get_settings
from app.core.security import verify_internal_api_key
from app.prompts.templates import (
    SECURITY_SYSTEM_PREAMBLE,
    build_code_review_prompt,
    build_hint_prompt,
    build_mistake_analysis_prompt,
    build_recommendations_prompt,
    build_simulate_run_prompt,
)
from app.schemas.ai_schemas import (
    CodeReviewRequest,
    CodeReviewResponse,
    HintRequest,
    HintResponse,
    MistakeAnalysisRequest,
    MistakeAnalysisResponse,
    RecommendationRequest,
    RecommendationResponse,
    SimulateRunRequest,
    SimulateRunResponse,
)
from app.services.gemini_client import (
    GeminiClient,
    GeminiOutputError,
    GeminiUnavailableError,
)

router = APIRouter()


def get_gemini_client(settings: Settings = Depends(get_settings)) -> GeminiClient:
    return GeminiClient(settings)


@router.get("/health")
def health(settings: Settings = Depends(get_settings)) -> dict:
    return {
        "service": "codedna-ai-service",
        "status": "UP",
        "gemini_configured": bool(settings.gemini_api_key and settings.gemini_api_key.strip()),
        "model": settings.gemini_model,
    }


@router.post(
    "/internal/ai/v1/hints",
    response_model=HintResponse,
    dependencies=[Depends(verify_internal_api_key)],
)
async def generate_hint(
    payload: HintRequest,
    gemini: GeminiClient = Depends(get_gemini_client),
) -> HintResponse:
    try:
        result = await gemini.generate_structured(
            system_instruction=SECURITY_SYSTEM_PREAMBLE,
            prompt=build_hint_prompt(payload),
            response_schema=HintResponse,
        )
        return result.model_copy(update={"hint_level": payload.hint_level})
    except GeminiUnavailableError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc
    except GeminiOutputError as exc:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(exc)) from exc


@router.post(
    "/internal/ai/v1/code-review",
    response_model=CodeReviewResponse,
    dependencies=[Depends(verify_internal_api_key)],
)
async def review_code(
    payload: CodeReviewRequest,
    gemini: GeminiClient = Depends(get_gemini_client),
) -> CodeReviewResponse:
    try:
        return await gemini.generate_structured(
            system_instruction=SECURITY_SYSTEM_PREAMBLE,
            prompt=build_code_review_prompt(payload),
            response_schema=CodeReviewResponse,
        )
    except GeminiUnavailableError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc
    except GeminiOutputError as exc:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(exc)) from exc


@router.post(
    "/internal/ai/v1/analyze-mistake",
    response_model=MistakeAnalysisResponse,
    dependencies=[Depends(verify_internal_api_key)],
)
async def analyze_mistake(
    payload: MistakeAnalysisRequest,
    gemini: GeminiClient = Depends(get_gemini_client),
) -> MistakeAnalysisResponse:
    try:
        return await gemini.generate_structured(
            system_instruction=SECURITY_SYSTEM_PREAMBLE,
            prompt=build_mistake_analysis_prompt(payload),
            response_schema=MistakeAnalysisResponse,
        )
    except GeminiUnavailableError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc
    except GeminiOutputError as exc:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(exc)) from exc


@router.post(
    "/internal/ai/v1/recommendations",
    response_model=RecommendationResponse,
    dependencies=[Depends(verify_internal_api_key)],
)
async def recommend_practice(
    payload: RecommendationRequest,
    gemini: GeminiClient = Depends(get_gemini_client),
) -> RecommendationResponse:
    try:
        return await gemini.generate_structured(
            system_instruction=SECURITY_SYSTEM_PREAMBLE,
            prompt=build_recommendations_prompt(payload),
            response_schema=RecommendationResponse,
        )
    except GeminiUnavailableError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc
    except GeminiOutputError as exc:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(exc)) from exc


@router.post(
    "/internal/ai/v1/simulate-run",
    response_model=SimulateRunResponse,
    dependencies=[Depends(verify_internal_api_key)],
)
async def simulate_run(
    payload: SimulateRunRequest,
    gemini: GeminiClient = Depends(get_gemini_client),
) -> SimulateRunResponse:
    try:
        result = await gemini.generate_structured(
            system_instruction=SECURITY_SYSTEM_PREAMBLE,
            prompt=build_simulate_run_prompt(payload),
            response_schema=SimulateRunResponse,
        )
        return result.model_copy(
            update={
                "simulated": True,
                "disclaimer": (
                    "Gemini-generated simulated execution dry-run "
                    "(not actual code compilation or runtime execution)."
                ),
            }
        )
    except GeminiUnavailableError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc
    except GeminiOutputError as exc:
        raise HTTPException(status_code=status.HTTP_502_BAD_GATEWAY, detail=str(exc)) from exc

