"""
Pydantic models for NOVA chat and tool-calling agent requests/responses.
Stage 3: Added ToolPlanStepDTO and tool_plan support for Multi-Step AI Agent.
"""

from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field, field_validator


class ChatRequest(BaseModel):
    """Incoming chat request from the Spring Boot backend."""

    message: str
    memory_context: Optional[str] = None
    system_context: Optional[str] = None
    confirmed: Optional[bool] = None


    @field_validator("message")
    @classmethod
    def message_must_not_be_empty(cls, value: str) -> str:
        if not value or not value.strip():
            raise ValueError("Message cannot be empty")
        return value.strip()


class ToolCallDTO(BaseModel):
    """Structured single tool call requested by the LLM."""

    tool: str
    arguments: Dict[str, Any] = Field(default_factory=dict)

    @field_validator("arguments", mode="before")
    @classmethod
    def normalize_arguments(cls, value: Any) -> Dict[str, Any]:
        if value is None:
            return {}
        if not isinstance(value, dict):
            raise ValueError("Tool arguments must be a dictionary")
        return value


class ToolPlanStepDTO(BaseModel):
    """Single step in a multi-step tool plan."""

    tool: str
    arguments: Dict[str, Any] = Field(default_factory=dict)

    @field_validator("arguments", mode="before")
    @classmethod
    def normalize_arguments(cls, value: Any) -> Dict[str, Any]:
        if value is None:
            return {}
        if not isinstance(value, dict):
            raise ValueError("Tool arguments must be a dictionary")
        return value


class AgentDecisionResponse(BaseModel):
    """Result of NOVA's initial AI evaluation pass."""

    # "text_response", "tool_call", or "tool_plan"
    type: str

    # Present when type == "text_response"
    response: Optional[str] = None

    # Present when type == "tool_call"
    tool_call: Optional[ToolCallDTO] = None

    # Present when type == "tool_plan" (Stage 3 Multi-Step Agent)
    steps: Optional[List[ToolPlanStepDTO]] = None


class SynthesisRequest(BaseModel):
    """Request to generate NOVA's final natural-language response after tool execution."""

    message: str
    tool: str

    # Tools without arguments use {}
    arguments: Dict[str, Any] = Field(default_factory=dict)

    # Result returned by the executed tool(s)
    result: Any

    # Stage 6: Optional list of search result sources
    sources: Optional[List[Dict[str, str]]] = None

    @field_validator("arguments", mode="before")
    @classmethod
    def normalize_arguments(cls, value: Any) -> Dict[str, Any]:
        if value is None:
            return {}
        if not isinstance(value, dict):
            raise ValueError("Tool arguments must be a dictionary")
        return value


class ChatResponse(BaseModel):
    """AI-generated chat response returned to Spring Boot."""

    response: str
    tool_used: Optional[str] = None