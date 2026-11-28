# Schemas

JSON Schema 桩，供模组与 Runtime 校验结构化载荷。

| 文件 | 用途 |
| --- | --- |
| `build-plan.schema.json` | LLM 产出的建造计划（M7） |
| `ipc.schema.json` | 模组 ↔ Runtime IPC 消息（handshake / chat 等） |

M0 仅提供 schema 草稿；运行时强制校验在后续里程碑接入。
