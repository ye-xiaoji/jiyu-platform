"""本地 embedding 的稳定输入格式。

入库脚本与在线查询必须使用同一套文本前缀；改动这里后需要重建 ai_chunk。
"""

EMBEDDING_DIM = 512
EMBEDDING_MODEL = "BAAI/bge-small-zh-v1.5"


def embedding_text(item: dict) -> str:
    prefix = " ".join(
        value.strip() for value in (
            str(item.get("vendor", "")), str(item.get("model", "")),
            str(item.get("source_title", "")), str(item.get("section", "")),
        ) if value and str(value).strip()
    )
    return f"{prefix[:80]}\n{item['text']}".strip()
