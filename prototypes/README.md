# 机域原型目录

> `prototypes/v2-2/`：未采用方向（决策 D5）· 停止维护 · 勿基于此开发

本目录保存 UI 原型版本，原型与 `app/frontend/apps/web`、`app/frontend/apps/admin` 的正式应用相互独立。

## 版本约定

- `v1/`：历史参考版本。它由旧的独立原型目录原样归档，只读；禁止在其上继续开发或顺手清理重复文件。
- `v2-1/`：方向 A，现有克制清晰风格，作为对照基准保留。
- `v2-2/`：方向 B，白/银/黑科技风，与 v2-1 的**唯一差异是视觉层**。

## 启动方式

两版都使用 Vue 3 + Vite；启动前在对应目录安装已有依赖，不新增第三方依赖。5177 为原型专用端口，启动后可访问 `http://localhost:5177/`。

```powershell
# 历史 v1：仅用于查看，不在此目录继续开发
cd E:\projectfamily\web-project\robotdemo1\prototypes\v1
pnpm install
pnpm dev -- --port 5177

# v2-1：现有克制清晰风格，第二阶段 2-2a 对照基准
cd E:\projectfamily\web-project\robotdemo1\prototypes\v2-1
pnpm install
pnpm dev -- --port 5177

# v2-2：白/银/黑科技风
cd E:\projectfamily\web-project\robotdemo1\prototypes\v2-2
pnpm install
pnpm dev -- --port 5178
```

两版可以同时启动方便对照；结束后用下面的命令确认 5177 与 5178 没有监听残留：

```powershell
netstat -ano | Select-String ':5177|:5178'
```

两版的页面清单、槽位总表、占位资源替换方式和离线约束见 `prototypes/v2-1/README.md` 与 `prototypes/v2-2/README.md`。
