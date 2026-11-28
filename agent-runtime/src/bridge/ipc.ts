import type { Persona } from "../persona/loader.js";
import type { OpenAiCompatibleProvider } from "../providers/openai-compatible.js";
import type { SessionStore } from "../session/store.js";

export interface IpcDeps {
  sessions: SessionStore;
  provider: OpenAiCompatibleProvider;
  persona: Persona;
}

/**
 * 模组 ↔ Runtime IPC 协议桩。
 * 消息形状对齐 `schemas/ipc.schema.json`。
 */
export class IpcBridge {
  constructor(private readonly deps: IpcDeps) {}

  async handleMessage(raw: unknown): Promise<Record<string, unknown>> {
    if (!raw || typeof raw !== "object") {
      return { ok: false, error: "invalid_message" };
    }
    const msg = raw as Record<string, unknown>;
    const type = String(msg.type ?? "");

    switch (type) {
      case "handshake":
        return {
          ok: true,
          type: "handshake_ack",
          milestone: "M1",
          personaId: this.deps.persona.id,
          displayName: this.deps.persona.appearance.display_name,
        };
      case "ping":
        return { ok: true, type: "pong", ts: Date.now() };
      case "chat": {
        const worldId = String(msg.worldId ?? "default");
        const playerUuid = String(msg.playerUuid ?? "unknown");
        const playerName = String(msg.playerName ?? "");
        const text = String(msg.text ?? "").trim();
        if (!text) {
          return { ok: false, type: "error", error: "empty_text", hint: "chat.text is required" };
        }
        const labeled = playerName ? `${playerName}: ${text}` : text;
        this.deps.sessions.append(worldId, playerUuid, { role: "user", content: labeled });
        const completion = await this.deps.provider.complete({
          messages: [
            { role: "system", content: this.deps.persona.systemPrompt },
            { role: "user", content: labeled },
          ],
        });
        this.deps.sessions.append(worldId, playerUuid, {
          role: "assistant",
          content: completion.content,
        });
        return {
          ok: true,
          type: "chat_reply",
          text: completion.content,
          displayName: this.deps.persona.appearance.display_name,
          personaId: this.deps.persona.id,
          stub: completion.stub,
        };
      }
      default:
        return {
          ok: false,
          type: "error",
          error: "unknown_type",
          received: type || null,
          hint: "supported: handshake | ping | chat",
        };
    }
  }
}
