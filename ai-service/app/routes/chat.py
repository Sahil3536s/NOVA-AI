"""
Chat route — handles POST /chat and POST /chat/synthesize requests from Spring Boot backend.
Stage 3: Added support for multi-step tool plans.
"""

import logging
from fastapi import APIRouter, HTTPException

from app.models.chat_models import (
    ChatRequest,
    AgentDecisionResponse,
    ToolCallDTO,
    ToolPlanStepDTO,
    SynthesisRequest,
    ChatResponse,
)
from app.services.llm_service import LLMService

logger = logging.getLogger(__name__)

router = APIRouter()
llm_service = LLMService()


@router.post("/chat", response_model=AgentDecisionResponse)
async def chat(request: ChatRequest) -> AgentDecisionResponse:
    """
    Evaluates user message against available tools.
    Returns direct text_response, single tool_call, OR multi-step tool_plan.
    """
    message = request.message.strip()

    if not message:
        raise HTTPException(status_code=400, detail="Message cannot be empty")

    logger.info("Processing agent decision request (length=%d)", len(message))

    try:
        response_text, tool_info = await llm_service.generate_response(
            message,
            memory_context=request.system_context or request.memory_context
        )

        # Case 1: Multi-step tool plan
        if tool_info and tool_info.get("type") == "tool_plan":
            steps_dtos = [
                ToolPlanStepDTO(tool=step["tool"], arguments=step.get("arguments", {}))
                for step in tool_info.get("steps", [])
            ]
            return AgentDecisionResponse(
                type="tool_plan",
                steps=steps_dtos,
            )

        # Case 2: Single tool call
        if tool_info and tool_info.get("tool"):
            tool_call_dto = ToolCallDTO(
                tool=tool_info["tool"],
                arguments=tool_info.get("arguments", {}),
            )
            return AgentDecisionResponse(
                type="tool_call",
                tool_call=tool_call_dto,
            )

        # Case 3: Direct text response
        return AgentDecisionResponse(
            type="text_response",
            response=response_text,
        )

    except Exception as e:
        error_detail = str(e)
        logger.error("Chat route error: %s", error_detail)
        raise HTTPException(status_code=503, detail=error_detail)


@router.post("/chat/synthesize", response_model=ChatResponse)
async def synthesize(request: SynthesisRequest) -> ChatResponse:
    """
    Generates a natural-language response after Spring Boot executes tool(s).
    """
    try:
        final_text = await llm_service.synthesize_final_response(
            message=request.message,
            tool_name=request.tool,
            args=request.arguments,
            result=request.result,
            sources=request.sources,
        )
        return ChatResponse(response=final_text, tool_used=request.tool)

    except Exception as e:
        logger.error("Synthesize error: %s", str(e))
        raise HTTPException(status_code=500, detail=str(e))
