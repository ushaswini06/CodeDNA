from fastapi import FastAPI
from app.api.routes import router

app = FastAPI(
    title="CodeDNA AI Service",
    version="0.1.0",
    description="Stateless internal FastAPI + Google Gemini service for CodeDNA.",
    docs_url=None,
    redoc_url=None,
)

app.include_router(router)

