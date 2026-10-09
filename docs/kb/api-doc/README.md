# API 文档：生成脚本

飞书知识库「API 文档」页由**源码生成**，不是手写维护。改动接口后重跑即可：

```bash
node docs/kb/api-doc/parse-api.mjs        # 扫 app/backend 的 *Controller 与全部 record，产出 api-inventory.json
node docs/kb/api-doc/generate-api-doc.mjs # 依据清单生成 api-doc.xml
lark-cli docs +update --doc <API 文档的 doc token> --command overwrite --doc-format xml --content @<api-doc.xml>
```

脚本里写死了两个路径常量（仓库根目录、临时输出目录），换机器时改这两处即可。

**覆盖范围**：`app/backend/src/main/java/com/jiyu/**/web/*Controller.java` 的全部 91 个端点——方法、路径、鉴权（公开／需登录／需 ADMIN，按 `SecurityConfig` 的公开集合判定）、请求字段与响应字段（取自 `*Dtos` 与其它 record，字段上的 Bean Validation 注解转成「必填／长度／数值范围／取值清单」），枚举字段直接列出全部取值。

**已知口径**：`鉴权` 一栏按 `SecurityConfig` 的 URL 规则推导（GET 公开集合 + 认证流程白名单 + `@PreAuthorize`）；新增接口或改动公开集合后需重跑本脚本。`AgentA` 等非 JSON 响应（媒体读取）单独标注为二进制文件流。
