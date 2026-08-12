"""
NOVA AI Service — FastAPI Application
Stage 1: Text-based conversational AI using an LLM API

This service acts as the AI layer between the Spring Boot backend and the LLM API.
It receives messages and returns AI-generated text responses.
"""

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.routes.chat import router as chat_router

app = FastAPI(
    title="NOVA AI Service",
    description="NOVA AI Personal Operating System — AI Service (Stage 1)",
    version="1.0.0",
)

# CORS: Allow requests only from the Spring Boot backend
# The frontend NEVER calls this service directly
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:8080"],
    allow_methods=["POST", "OPTIONS"],
    allow_headers=["Content-Type"],
)

# Register routes
app.include_router(chat_router)


@app.get("/health")
async def health_check():
    """Simple health check endpoint."""
    return {"status": "ok", "service": "NOVA AI Service"}
