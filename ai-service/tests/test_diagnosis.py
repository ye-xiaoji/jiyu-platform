"""售后诊断槽位与动作的 10 类场景回归（不调用真实模型）。"""

import pytest

from app.graph import _diagnose


class FakeManuals:
    def detect_models(self, text):
        for model in ("山猫 S10", "Walker C1", "KUAVO5", "G1"):
            if model in text:
                return [model]
        return []


@pytest.mark.parametrize(("message", "context", "action", "safety", "code", "model", "symptom"), [
    ("机器人开不了机", None, "clarify", "low", "", "", "开不了机"),
    ("G1 开不了机", None, "", "low", "", "G1", "开不了机"),
    ("G1 开机没反应", 7, "", "low", "", "G1", "没反应"),
    ("G1 报错 0xA349 怎么排查", 7, "", "low", "0xA349", "G1", "错误码 0xA349"),
    ("电池鼓包还能继续用吗", None, "safety", "high", "", "", "鼓包"),
    ("机器人冒烟并有焦味", 7, "safety", "high", "", "当前主题商品", "冒烟"),
    ("G1 过热怎么办", 7, "", "medium", "", "G1", "过热"),
    ("我的订单发货了吗", None, "", "low", "", "", ""),
    ("推荐故障排查和购物车配件教程", None, "", "low", "", "", "故障"),
    ("这个商品启动故障怎么排查", 7, "", "low", "", "当前主题商品", "故障"),
])
def test_diagnosis_slots(message, context, action, safety, code, model, symptom):
    diagnosis = _diagnose(message, context, FakeManuals())
    assert diagnosis["action"] == action
    assert diagnosis["safety"] == safety
    assert diagnosis["error_code"] == code
    assert diagnosis["model"] == model
    assert diagnosis["symptom"] == symptom
