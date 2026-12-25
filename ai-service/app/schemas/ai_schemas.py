from typing import Literal
from pydantic import BaseModel, Field


class HintRequest(BaseModel):
    question_title: str = Field(..., min_length=1, max_length=250)
    question_description: str = Field(..., min_length=1, max_length=12000)
    language: str = Field(..., min_length=1, max_length=30)
    current_code: str = Field(default="", max_length=65536)
    hint_level: int = Field(..., ge=1, le=3)
    previous_hints: list[str] = Field(default_factory=list, max_length=3)


class HintResponse(BaseModel):
    hint_level: int = Field(..., ge=1, le=3)
    title: str = Field(..., min_length=1, max_length=150)
    hint: str = Field(..., min_length=1, max_length=2000)
    focus_area: str = Field(..., min_length=1, max_length=120)
    next_step_question: str = Field(..., min_length=1, max_length=400)


class CodeReviewRequest(BaseModel):
    question_title: str = Field(..., min_length=1, max_length=250)
    question_description: str = Field(..., min_length=1, max_length=12000)
    language: str = Field(..., min_length=1, max_length=30)
    source_code: str = Field(..., min_length=1, max_length=65536)
    verdict: str | None = Field(default=None, max_length=40)
    runtime_ms: int | None = Field(default=None, ge=0)
    memory_kb: int | None = Field(default=None, ge=0)
    approach_notes: str | None = Field(default=None, max_length=4000)


class CodeReviewResponse(BaseModel):
    correctness_assessment: str = Field(..., min_length=1, max_length=1500)
    time_complexity: str = Field(..., min_length=1, max_length=120)
    space_complexity: str = Field(..., min_length=1, max_length=120)
    readability_score: int = Field(..., ge=1, le=10)
    strengths: list[str] = Field(default_factory=list, max_length=6)
    edge_case_gaps: list[str] = Field(default_factory=list, max_length=6)
    improvement_suggestions: list[str] = Field(default_factory=list, max_length=6)


CanonicalMistakeCode = Literal[
    "OFF_BY_ONE",
    "EDGE_CASE_EMPTY",
    "NULL_OR_BOUNDS_ERROR",
    "TIME_COMPLEXITY_SUBOPTIMAL",
    "WRONG_DATA_STRUCTURE",
    "LOGIC_ERROR",
    "COMPILATION_OR_SYNTAX",
    "RUNTIME_EXCEPTION",
    "NONE",
]


class MistakeAnalysisRequest(BaseModel):
    question_title: str = Field(..., min_length=1, max_length=250)
    question_description: str = Field(..., min_length=1, max_length=12000)
    topic_slugs: list[str] = Field(default_factory=list, max_length=10)
    language: str = Field(..., min_length=1, max_length=30)
    source_code: str = Field(..., min_length=1, max_length=65536)
    verdict: str = Field(..., min_length=1, max_length=40)
    compile_output: str | None = Field(default=None, max_length=8000)
    stderr: str | None = Field(default=None, max_length=8000)
    passed_tests: int | None = Field(default=None, ge=0)
    total_tests: int | None = Field(default=None, ge=0)
    approach_notes: str | None = Field(default=None, max_length=4000)


class MistakeAnalysisResponse(BaseModel):
    mistake_code: CanonicalMistakeCode
    mistake_name: str = Field(..., min_length=1, max_length=120)
    explanation: str = Field(..., min_length=1, max_length=1500)
    evidence: str = Field(..., min_length=1, max_length=1000)
    confidence_score: float = Field(..., ge=0.0, le=1.0)
    remediation_tip: str = Field(..., min_length=1, max_length=800)
    single_attempt_disclaimer: str = Field(
        default="Observed in a single submission; multiple attempts across distinct questions are required before confirming a recurring blind spot."
    )


class TopicMasteryItem(BaseModel):
    topic_slug: str = Field(..., min_length=1, max_length=80)
    topic_name: str = Field(..., min_length=1, max_length=100)
    solved_count: int = Field(..., ge=0)
    total_questions: int = Field(..., ge=0)


class MistakePatternSummary(BaseModel):
    mistake_code: str = Field(..., min_length=1, max_length=60)
    topic_slug: str | None = Field(default=None, max_length=80)
    occurrence_count: int = Field(..., ge=1)
    distinct_questions_count: int = Field(..., ge=1)
    status: str = Field(..., min_length=1, max_length=30)


class RecommendationRequest(BaseModel):
    target_level: str = Field(default="INTERN_NEW_GRAD", max_length=40)
    preferred_language: str = Field(default="java", max_length=30)
    topic_mastery: list[TopicMasteryItem] = Field(default_factory=list, max_length=30)
    mistake_patterns: list[MistakePatternSummary] = Field(default_factory=list, max_length=30)


class RecommendationItem(BaseModel):
    topic_slug: str = Field(..., min_length=1, max_length=80)
    target_difficulty: Literal["EASY", "MEDIUM", "HARD"]
    priority: int = Field(..., ge=1, le=5)
    reason: str = Field(..., min_length=1, max_length=600)
    suggested_focus: str = Field(..., min_length=1, max_length=400)


class RecommendationResponse(BaseModel):
    summary: str = Field(..., min_length=1, max_length=1000)
    recommendations: list[RecommendationItem] = Field(default_factory=list, max_length=5)


SimulatedStatus = Literal[
    "ACCEPTED",
    "WRONG_ANSWER",
    "COMPILATION_ERROR",
    "RUNTIME_ERROR",
    "TIME_LIMIT_EXCEEDED",
]


class SimulateSampleCase(BaseModel):
    test_order: int = Field(..., ge=1, le=20)
    input_data: str = Field(..., max_length=10240)
    expected_output: str | None = Field(default=None, max_length=10240)


class SimulateRunRequest(BaseModel):
    question_title: str = Field(..., min_length=1, max_length=250)
    question_description: str = Field(..., min_length=1, max_length=12000)
    language: str = Field(..., min_length=1, max_length=30)
    source_code: str = Field(..., min_length=1, max_length=65536)
    sample_cases: list[SimulateSampleCase] = Field(default_factory=list, max_length=10)
    custom_input: str | None = Field(default=None, max_length=10240)


class SimulateSampleResult(BaseModel):
    test_order: int = Field(..., ge=1, le=20)
    status: Literal["PASSED", "FAILED", "COMPILATION_ERROR", "RUNTIME_ERROR", "TIME_LIMIT_EXCEEDED"]
    input: str = Field(default="", max_length=10240)
    expected_output: str | None = Field(default=None, max_length=10240)
    simulated_output: str = Field(default="", max_length=10240)
    explanation: str = Field(..., min_length=1, max_length=1000)


class SimulateRunResponse(BaseModel):
    simulated: bool = True
    disclaimer: str = Field(
        default="Gemini-generated simulated execution dry-run (not actual code compilation or runtime execution)."
    )
    overall_status: SimulatedStatus
    passed_tests: int = Field(..., ge=0)
    total_tests: int = Field(..., ge=0)
    estimated_time_complexity: str = Field(..., min_length=1, max_length=120)
    estimated_space_complexity: str = Field(..., min_length=1, max_length=120)
    compile_or_syntax_issues: str | None = Field(default=None, max_length=4000)
    explanation: str = Field(..., min_length=1, max_length=2500)
    debugging_notes: list[str] = Field(default_factory=list, max_length=6)
    suggested_fix: str | None = Field(default=None, max_length=2000)
    sample_results: list[SimulateSampleResult] = Field(default_factory=list, max_length=10)

