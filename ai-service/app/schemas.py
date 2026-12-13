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


class ProposedAction(BaseModel):
    type: Literal["add_to_cart", "create_order", "create_purchase_intent", "create_service_ticket"]
    status: Literal["requires_confirmation"]
    payload: dict


class ChatResponse(BaseModel):
    content: str
    sources: list = Field(default_factory=list)
    promptTokens: int = 0
    completionTokens: int = 0
    # 供 Java 落库与对账；旧版客户端可忽略。
    model: str = ""
    promptVersion: str = ""
    proposedAction: ProposedAction | None = None


class AgentRequest(BaseModel):
    user_id: int | str
    session_id: int | str
    message: str = Field(min_length=1, max_length=2000)
    workflow: Literal["auto", "buyer", "support", "creator", "admin", "fallback"] = "auto"
    context_product_id: int | str | None = None
    history: list[HistoryMessage] = Field(default_factory=list)
    trace_id: str | None = None


class AgentToolCall(BaseModel):
    name: Literal[
        "products.search", "products.detail", "cart.summary", "articles.search",
        "admin.overview", "manuals.search",
    ]
    kind: Literal["read"]
    arguments: dict


class AgentResponse(BaseModel):
    workflow: Literal["buyer", "creator", "admin", "fallback"]
    intent: str
    status: Literal["awaiting_tool_results", "unsupported"]
    content: str
    toolCalls: list[AgentToolCall] = Field(default_factory=list)
    sources: list = Field(default_factory=list)
    proposedAction: ProposedAction | None = None
