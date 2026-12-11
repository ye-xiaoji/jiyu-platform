from typing import Literal

from pydantic import AliasChoices, Field, SecretStr, field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="", extra="ignore", populate_by_name=True)

    internal_hmac_secret: SecretStr
    allowed_clock_skew_seconds: int = Field(default=300, ge=0)
    engine: Literal["echo", "openai"] = Field(
        default="echo", validation_alias=AliasChoices("AI_ENGINE", "engine")
    )
    model_base_url: str = ""
    model_api_key: SecretStr = SecretStr("")
    model_name: str = ""
    request_timeout_seconds: float = Field(default=60, gt=0)
    max_tokens: int = Field(default=2048, gt=0)
    # Java 内部只读工具；未配置时检索降级为空（回答不带参考资料）。
    java_internal_base_url: str = ""
    java_internal_secret: SecretStr = SecretStr("")
    tool_timeout_seconds: float = Field(default=3, gt=0)
    max_tool_calls: int = Field(default=3, ge=0)

    @field_validator("internal_hmac_secret")
    @classmethod
    def secret_must_not_be_blank(cls, value: SecretStr) -> SecretStr:
        if not value.get_secret_value().strip():
            raise ValueError("internal_hmac_secret is required")
        return value

    @property
    def model_configured(self) -> bool:
        return bool(
            self.model_base_url.strip()
            and self.model_api_key.get_secret_value().strip()
            and self.model_name.strip()
        )

    @property
    def tools_configured(self) -> bool:
        return bool(
            self.java_internal_base_url.strip()
            and self.java_internal_secret.get_secret_value().strip()
            and self.max_tool_calls > 0
        )
