# MinecraftAi

在 **Fabric 1.21.x 多人服** 上运行的 AI 伙伴：Fake Player 行动/建造 + 人设聊天 + 互动记忆 + 可配置外观。

本仓库为 **Monorepo**。当前里程碑：**M1 — 指令 + 聊天桥**（`/ai status` 真实探测 Runtime；带前缀聊天转发并回执）。

## 仓库结构

```
MinecraftAi/
├── fabric-mod/       # Fabric 模组（Java 21，Minecraft 1.21.11）
├── agent-runtime/    # Agent Runtime（TypeScript / Node）
├── schemas/          # BuildPlan / IPC JSON Schema
├── .env.example      # Runtime API Key 等环境变量样例
└── README.md
```

| 路径 | 说明 |
| --- | --- |
| `fabric-mod/` | mod id `minecraft_ai`；`/ai status`；聊天前缀桥；HTTP IPC；Fake Player 占位 |
| `agent-runtime/` | `GET /health`；人设；会话；OpenAI 兼容 Provider 桩；HTTP/WS IPC |
| `schemas/` | `build-plan.schema.json`、`ipc.schema.json` |

## 环境要求

- **Java 21+**（模组编译与服务端；Loom 钉在 1.13.3）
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
- HTTP IPC：`POST /ipc`
- WebSocket：`ws://127.0.0.1:8787/ws`

```bash
curl -s http://127.0.0.1:8787/health
curl -s -X POST http://127.0.0.1:8787/ipc \
  -H 'content-type: application/json' \
  -d '{"type":"chat","playerUuid":"demo","playerName":"Steve","text":"你好"}'
```

> API Key **只**通过环境变量注入 Runtime。

## 本地运行：Fabric 模组 / 测试服

```bash
cd fabric-mod
./gradlew build
# 可选开发服：
./gradlew runServer
```

构建产物：`fabric-mod/build/libs/minecraft_ai-*.jar`。

### 接入已有 Fabric 服

1. 安装对应版本的 **Fabric Loader** 与 **Fabric API**。
2. 将 `minecraft_ai-*.jar` 放入服务端 `mods/`。
3. **先**启动 Agent Runtime，再启动 Minecraft 服务端。
4. 进服后：
   - `/ai status` — 应显示 `runtime=up`（Runtime 未启动则为 `down` 并提示错误）
   - 聊天发送 `ai: 你好` 或 `@AI 你好` — 收到 `<橡木工匠> …` 回执；连不上时可见错误提示

### 模组配置

首次启动会生成 `config/minecraft_ai.json`：

```json
{
  "runtimeHttpBase": "http://127.0.0.1:8787",
  "httpTimeoutMs": 8000,
  "chatPrefixes": ["ai:", "@AI", "@ai"],
  "broadcastReplies": false
}
```

## 配置速查（Runtime env）

| 变量 | 用途 | 默认 |
| --- | --- | --- |
| `PORT` / `HOST` | Runtime 监听 | `8787` / `127.0.0.1` |
| `OPENAI_API_KEY` 或 `LLM_API_KEY` | LLM 鉴权 | （空则 Provider 标记 missing） |
| `LLM_BASE_URL` | OpenAI 兼容 base URL | `https://api.openai.com/v1` |
| `LLM_MODEL` | 模型名 | `gpt-4o-mini` |
| `PERSONA_ID` | 加载 `persona/<id>.toml` | `default` |

## 里程碑（摘要）

- **M0**：脚手架
- **M1（当前）**：`/ai status` 真实连通性；前缀聊天 → Runtime → 游戏内回执/错误
- **M2+**：Fake Player 在场、走破放、人设/外观、LLM 工具闭环、小木屋、互动记忆等

## 许可

模组脚手架基于 Fabric 生态惯例；仓库许可待补。请勿提交 API Key。
