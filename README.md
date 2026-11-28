# MinecraftAi

在 **Fabric 1.21.x 多人服** 上运行的 AI 伙伴：Fake Player 行动/建造 + 人设聊天 + 互动记忆 + 可配置外观。

本仓库为 **Monorepo**（M0 脚手架）。技术方案见项目文档；当前里程碑：**M0 — 模组可加载、Runtime 可启动、IPC 桩就位**。

## 仓库结构

```
MinecraftAi/
├── fabric-mod/       # Fabric 模组（Java 21，Minecraft 1.21.11）
├── agent-runtime/    # Agent Runtime（TypeScript / Node）
├── schemas/          # BuildPlan / IPC JSON Schema 桩
├── .env.example      # Runtime API Key 等环境变量样例
└── README.md
```

| 路径 | 说明 |
| --- | --- |
| `fabric-mod/` | mod id `minecraft_ai`；`/ai status`；Runtime IPC 客户端桩；Fake Player 占位 |
| `agent-runtime/` | `GET /health`；人设加载；会话存根；OpenAI 兼容 Provider 桩；HTTP/WS IPC |
| `schemas/` | `build-plan.schema.json`、`ipc.schema.json` |

## 环境要求

- **Java 21+**（模组编译与服务端；本仓库 Loom 钉在 1.13.3 以支持 Java 21 构建机）
- **Node.js 20+**（Agent Runtime）
- Minecraft **Java Edition 1.21.11** + Fabric Loader **0.20.1+** + Fabric API `0.141.6+1.21.11`

## 本地运行：Agent Runtime

```bash
cd agent-runtime
cp ../.env.example .env   # 按需填写 OPENAI_API_KEY / LLM_*
npm install
npm start
```

默认监听 `http://127.0.0.1:8787`：

- 健康检查：`GET /health`
- HTTP IPC：`POST /ipc`（JSON，见 `schemas/ipc.schema.json`）
- WebSocket：`ws://127.0.0.1:8787/ws`

快速验证：

```bash
curl -s http://127.0.0.1:8787/health
curl -s -X POST http://127.0.0.1:8787/ipc \
  -H 'content-type: application/json' \
  -d '{"type":"handshake","modVersion":"0.1.0-m0"}'
```

> API Key **只**通过环境变量注入 Runtime，不要写进存档或模组配置。

## 本地运行：Fabric 模组 / 测试服

```bash
cd fabric-mod
./gradlew runServer          # 开发用一体化服务端（需能下载 Minecraft 依赖）
# 或仅编译：
./gradlew build
```

构建产物：`fabric-mod/build/libs/minecraft_ai-*.jar`。

### 接入已有 Fabric 服

1. 安装对应版本的 **Fabric Loader** 与 **Fabric API**。
2. 将 `minecraft_ai-*.jar` 放入服务端 `mods/`。
3. 先启动 **Agent Runtime**，再启动 Minecraft 服务端。
4. 进服后执行：`/ai status`  
   M0 预期输出类似：`status=ok milestone=M0 ipc=disconnected(stub) fakePlayer=not_spawned(stub)`。

模组侧 IPC 默认指向 `http://127.0.0.1:8787` / `ws://127.0.0.1:8787/ws`（M0 为桩，真正握手在后续里程碑）。

## 配置速查

| 变量 | 用途 | 默认 |
| --- | --- | --- |
| `PORT` / `HOST` | Runtime 监听 | `8787` / `127.0.0.1` |
| `OPENAI_API_KEY` 或 `LLM_API_KEY` | LLM 鉴权 | （空则 Provider 标记 missing） |
| `LLM_BASE_URL` | OpenAI 兼容 base URL | `https://api.openai.com/v1` |
| `LLM_MODEL` | 模型名 | `gpt-4o-mini` |
| `PERSONA_ID` | 加载 `persona/<id>.toml` | `default` |

人设样例：`agent-runtime/persona/default.toml`（含 `appearance.display_name` / `skin`）。

## 里程碑（摘要）

- **M0（当前）**：脚手架 — 模组可加载、Runtime 可启动、IPC/人设/会话/Provider 桩
- **M1+**：指令与聊天桥、Fake Player 在场、走破放、人设/外观、LLM 工具闭环、小木屋、互动记忆等

## 许可

模组脚手架基于 Fabric 生态惯例；仓库许可待补。请勿提交 API Key。
