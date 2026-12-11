import json
from collections.abc import AsyncIterator
from contextlib import aclosing
from dataclasses import dataclass

import httpx

from app.config import Settings
from app.errors import DomainError
from app.schemas import ChatRequest, ChatResponse


@dataclass(frozen=True)
class Delta:
    text: str


@dataclass(frozen=True)
class Usage:
    prompt_tokens: int = 0
    completion_tokens: int = 0


class Engine:
    async def complete(self, request: ChatRequest, system: str | None = None) -> ChatResponse:
        parts = []
        usage = Usage()
        async with aclosing(self.stream(request, system)) as events:
            async for event in events:
                if isinstance(event, Delta):
                    parts.append(event.text)
                else:
                    usage = event
        return ChatResponse(
            content="".join(parts), promptTokens=usage.prompt_tokens,
            completionTokens=usage.completion_tokens,
        )

    async def stream(
        self, request: ChatRequest, system: str | None = None
    ) -> AsyncIterator[Delta | Usage]:
        raise NotImplementedError
        yield  # 异步生成器协议，实际实现由子类提供。


class EchoEngine(Engine):
    async def stream(
        self, request: ChatRequest, system: str | None = None
    ) -> AsyncIterator[Delta | Usage]:
        for offset in range(0, len(request.message), 12):
            yield Delta(request.message[offset:offset + 12])
        yield Usage()


class OpenAICompatibleEngine(Engine):
    def __init__(self, settings: Settings, client: httpx.AsyncClient):
        self.settings = settings
        self.client = client

    async def stream(
        self, request: ChatRequest, system: str | None = None
    ) -> AsyncIterator[Delta | Usage]:
        if not self.settings.model_configured:
            raise DomainError("AI_NOT_CONFIGURED", "Model is not configured")
        messages = []
        if system:
            messages.append({"role": "system", "content": system})
        messages.extend(item.model_dump() for item in request.history)
        messages.append({"role": "user", "content": request.message})
        # 只发送服务端召回的参考资料，不把用户 ID、trace 或商品 ID 发给上游。
        payload = {
            "model": self.settings.model_name, "messages": messages,
            "max_tokens": self.settings.max_tokens, "stream": True,
            "stream_options": {"include_usage": True},
        }
        base = self.settings.model_base_url.rstrip("/")
        url = base + ("/chat/completions" if base.endswith("/v1") else "/v1/chat/completions")
        try:
            async with self.client.stream(
                "POST", url, json=payload,
                headers={"Authorization": "Bearer " + self.settings.model_api_key.get_secret_value()},
                timeout=self.settings.request_timeout_seconds,
            ) as response:
                response.raise_for_status()
                async for line in response.aiter_lines():
                    if not line or line.startswith(":") or not line.startswith("data:"):
                        continue
                    data = line[5:].strip()
                    if data == "[DONE]":
                        return
                    event = json.loads(data)
                    if not isinstance(event, dict) or "error" in event:
                        raise ValueError("invalid upstream event")
                    if event.get("usage") is not None:
                        usage = event["usage"]
                        prompt = usage["prompt_tokens"]
                        completion = usage["completion_tokens"]
                        if type(prompt) is not int or type(completion) is not int or min(prompt, completion) < 0:
                            raise ValueError("invalid usage")
                        yield Usage(prompt, completion)
                    choices = event["choices"]
                    if not isinstance(choices, list):
                        raise ValueError("invalid choices")
                    if choices:
                        delta = choices[0]["delta"]
                        if not isinstance(delta, dict):
                            raise ValueError("invalid delta")
                        content = delta.get("content")
                        if content is not None:
                            if not isinstance(content, str):
                                raise ValueError("invalid content")
                            if content:
                                yield Delta(content)
                # 截断流不能被当成正常完成。
                raise ValueError("missing upstream terminator")
        except (httpx.HTTPError, ValueError, KeyError, TypeError, IndexError) as error:
            raise DomainError() from error


def create_engine(settings: Settings, client: httpx.AsyncClient) -> Engine:
    if settings.engine == "echo":
        return EchoEngine()
    return OpenAICompatibleEngine(settings, client)
