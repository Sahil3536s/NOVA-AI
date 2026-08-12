"""
Application settings loaded from environment variables.
Uses pydantic-settings for validation and type safety.

NEVER log or print llm_api_key.
"""

from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    """Application configuration loaded from environment variables or .env file."""

    # LLM API key — REQUIRED, never hard-coded, never logged
    llm_api_key: str

    # LLM model name (e.g., llama-3.1-8b-instant)
    llm_model: str = "llama-3.1-8b-instant"


    class Config:
        env_file = ".env"
        env_file_encoding = "utf-8"
        # Environment variable names are case-insensitive
        case_sensitive = False


# Singleton settings instance
settings = Settings()
