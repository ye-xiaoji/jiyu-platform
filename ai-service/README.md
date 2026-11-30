# Python AI 服务 P0

Python 3.12，使用 uv；默认 echo，无 Java 接入、检索或真实模型调用。

```powershell
cd ai-service
uv sync --frozen
$env:INTERNAL_HMAC_SECRET="local-development-only-change-me"
uv run uvicorn app.main:app --host 127.0.0.1 --port 8000 --no-access-log
uv run pytest
```

环境变量（无前缀）：

- `INTERNAL_HMAC_SECRET`：必填且非空，缺失时启动失败。
- `ALLOWED_CLOCK_SKEW_SECONDS=300`、`AI_ENGINE=echo`（可选 `openai`）。
- `MODEL_BASE_URL`、`MODEL_API_KEY`、`MODEL_NAME`：默认空，仅 openai 使用。
- `REQUEST_TIMEOUT_SECONDS=60`、`MAX_TOKENS=2048`。

`/health`、`/ready` 不调用上游；`modelConfigured` 表示三项模型配置是否齐全，echo 无模型时为 false。
部署示例见 `../deploy/.env.example`；`changeme` 仅为占位值。生产密钥通过环境注入，不提交环境文件。
