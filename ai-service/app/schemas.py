from typing import Literal

from pydantic import BaseModel, Field


class HistoryMessage(BaseModel):
    role: Literal["user", "assistant"]
    content: str


class ChatRequest(BaseModel):
    user_id: int | str
    session_id: int | str
    message: str = Field(min_length=1)
    context_product_id: int | str | None = None
    history: list[HistoryMessage] = Field(default_factory=list)
    trace_id: str | None = None


class ChatResponse(BaseModel):
    content: str
    sources: list = Field(default_factory=list)
    promptTokens: int = 0
    completionTokens: int = 0
